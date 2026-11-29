"""Validate owner public configuration, check HTTPS readiness and build/verify an owner-signed APK."""
import argparse
import hashlib
import ipaddress
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import urllib.parse
import urllib.request
import zipfile
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa

ROOT=Path(__file__).resolve().parents[1]
KEY_FILES={'AppstoreAuthenticationKey.pem':'amazonPublicKey','receipt-verifier-public.pem':'verifierPublicKey'}
SIGNING_ENV=['SHIFTROVIA_KEYSTORE_FILE','SHIFTROVIA_KEY_ALIAS','SHIFTROVIA_STORE_PASSWORD','SHIFTROVIA_KEY_PASSWORD','SHIFTROVIA_CERT_SHA256']

def public_fingerprint(path):
    try:
        data=Path(path).read_bytes()
        if len(data)>16384 or b'PRIVATE KEY' in data:raise ValueError()
        key=serialization.load_pem_public_key(data)
        if not isinstance(key,rsa.RSAPublicKey) or key.key_size<2048:raise ValueError()
        return hashlib.sha256(key.public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo)).hexdigest()
    except (ValueError,OSError):raise ValueError('Expected an RSA public PEM of at least 2048 bits') from None

def validate_config(path):
    path=Path(path).resolve();config=json.loads(path.read_text(encoding='utf8'))
    required={'schema','ownerApproved','signingMode','sku','verifierUrl','amazonPublicKey','verifierPublicKey','amazonPublicKeySha256','verifierPublicKeySha256'}
    if set(config)!=required or config['schema']!=1 or config['ownerApproved'] is not True:
        raise ValueError('Use schema 1 with exactly the documented public fields and explicit owner approval')
    if config['signingMode'] not in ('amazon-managed','owner'):raise ValueError('Choose Amazon-managed upload or an owner signing key')
    sku=config['sku']
    if not isinstance(sku,str) or not re.fullmatch(r'[A-Za-z0-9_.-]{1,150}',sku) or 'sandbox' in sku.lower() or 'pagination.probe' in sku:
        raise ValueError('Approved commercial entitlement SKU required')
    if not isinstance(config['verifierUrl'],str):raise ValueError('Production HTTPS verifier URL required')
    url=urllib.parse.urlsplit(config['verifierUrl']);host=(url.hostname or '').lower()
    try:ipaddress.ip_address(host);numeric=True
    except ValueError:numeric=False
    forbidden=('localhost','.local','.test','.invalid','.example','example.com','example.org','example.net')
    if url.scheme!='https' or '.' not in host or numeric or url.username or url.password or url.query or url.fragment or url.path!='/verify' or any(host==x or host.endswith(x) for x in forbidden):
        raise ValueError('Use a public production HTTPS /verify endpoint without credentials, query or fragment')
    # Fail malformed ports before any network access.
    if url.port is not None and not 1<=url.port<=65535:raise ValueError('Invalid production HTTPS port')
    for field in KEY_FILES.values():
        if not isinstance(config[field],str):raise ValueError('Public-key paths must be strings')
        public=(path.parent/config[field]).resolve()
        expected=config[field+'Sha256']
        if not isinstance(expected,str) or not re.fullmatch('[0-9a-f]{64}',expected) or public_fingerprint(public)!=expected:
            raise ValueError('Public-key fingerprint differs from approved configuration')
        config[field]=public
    return config

class NoRedirects(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args,**kwargs):raise ValueError('Production readiness redirects are not accepted')

def check_readiness(config,opener=None):
    url=urllib.parse.urlsplit(config['verifierUrl'])
    endpoint=urllib.parse.urlunsplit((url.scheme,url.netloc,'/readyz','',''))
    opener=opener or urllib.request.build_opener(NoRedirects())
    with opener.open(urllib.request.Request(endpoint,headers={'Accept':'application/json','User-Agent':'ShiftroviaReleasePreflight/1.0'}),timeout=10) as response:
        data=response.read(4097)
        if response.status!=200 or len(data)>4096:raise ValueError('Production verifier is not ready')
    body=json.loads(data)
    expected={'ready':True,'appId':'com.shiftrovia.app','environment':'production','sku':config['sku'],'publicKeySha256':config['verifierPublicKeySha256']}
    if body!=expected:raise ValueError('Production readiness identity, environment, SKU or pinned key differs')
    return body

def sdk_tool(name):
    sdk=Path(os.environ['ANDROID_HOME'])
    versions=[p for p in (sdk/'build-tools').iterdir() if re.fullmatch(r'\d+\.\d+\.\d+',p.name)]
    directory=max(versions,key=lambda p:tuple(map(int,p.name.split('.'))))
    return directory/(name+('.bat' if os.name=='nt' and name=='apksigner' else '.exe' if os.name=='nt' else ''))

def inspect_apk(apk,certificate_sha256=None,config=None):
    signed=subprocess.run([str(sdk_tool('apksigner')),'verify','--verbose','--print-certs',str(apk)],capture_output=True,text=True)
    certs=re.findall(r'Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]+)',signed.stdout)
    expected=certificate_sha256.replace(':','').lower() if certificate_sha256 else None
    if expected:
        if signed.returncode or certs!=[expected] or 'Verified using v2 scheme (APK Signature Scheme v2): true' not in signed.stdout:
            raise ValueError('Signed APK certificate or signature scheme differs from the owner configuration')
    elif not signed.returncode or certs or 'Missing META-INF/MANIFEST.MF' not in signed.stderr+signed.stdout:
        raise ValueError('Expected a valid unsigned upload for Amazon-managed distribution signing')
    badging=subprocess.run([str(sdk_tool('aapt')),'dump','badging',str(apk)],capture_output=True,text=True,check=True).stdout
    if "package: name='com.shiftrovia.app'" not in badging or 'application-debuggable' in badging:
        raise ValueError('Expected the non-debuggable main application, never the sandbox package')
    manifest=subprocess.run([str(sdk_tool('aapt')),'dump','xmltree',str(apk),'AndroidManifest.xml'],capture_output=True,text=True,check=True).stdout
    if any('android:testOnly' in line and '0xffffffff' in line for line in manifest.splitlines()):raise ValueError('Test-only APK cannot be an owner release')
    build=(ROOT/'app/build/generated/source/buildConfig/release/com/shiftrovia/app/BuildConfig.java').read_text(encoding='utf8')
    expected_fields={'AMAZON_SKU':json.dumps(config['sku'] if config else ''),'RECEIPT_VERIFIER_URL':json.dumps(config['verifierUrl'] if config else ''),'RECEIPT_SANDBOX':'false'}
    for field,value in expected_fields.items():
        if not re.search(rf'\b{field}\s*=\s*{re.escape(value)};',build):raise ValueError('Release BuildConfig differs from requested configuration')
    with zipfile.ZipFile(apk) as archive:
        names=archive.namelist();pems=sorted(n for n in names if n.endswith('.pem'))
        if config:
            dex=b''.join(archive.read(n) for n in names if re.fullmatch(r'classes\d*\.dex',n))
            if any(config[field].encode('utf8') not in dex for field in ('sku','verifierUrl')):raise ValueError('Production SKU or verifier is absent from packaged bytecode')
        if any(n.lower().endswith(('.jks','.keystore','.p12','.pfx')) for n in names):raise ValueError('Keystores cannot be packaged in the app')
        if pems!=(sorted('assets/'+x for x in KEY_FILES) if config else []):raise ValueError('Unexpected public/private key packaging')
        if any('sandbox_network_security_config' in n or 'sandbox_verifier_ca' in n for n in names):raise ValueError('Sandbox trust is forbidden in a release')
        for name,field in KEY_FILES.items():
            if config and archive.read('assets/'+name)!=config[field].read_bytes():raise ValueError('Packaged public key differs from approved material')
    return {'package':'com.shiftrovia.app','signingMode':'owner' if expected else 'amazon-managed-upload','certificateSha256':expected,'apkSha256':hashlib.sha256(Path(apk).read_bytes()).hexdigest(),'signatureV2Verified':expected is not None,'amazonDistributionSignatureVerified':False,'debuggable':False,'testOnly':False,'billingConfigured':config is not None,'sandboxTrustPresent':False,'productionBillingLiveReceiptVerified':False,'submitted':False}

def build_release(output,config=None,amazon_managed=False):
    if config:amazon_managed=config['signingMode']=='amazon-managed'
    if not amazon_managed:
        for name in SIGNING_ENV:
            if not os.environ.get(name):raise ValueError('Missing owner signing environment variable: '+name)
    output=Path(output).resolve()
    if output.exists() or output.with_suffix('.json').exists():raise ValueError('Choose a fresh output path; existing release artifacts are not overwritten')
    if config:check_readiness(config)
    with tempfile.TemporaryDirectory(prefix='shiftrovia-public-release-') as folder:
        args=[str(ROOT/('gradlew.bat' if os.name=='nt' else 'gradlew')),':app:assembleRelease','-PamazonManagedUpload=true' if amazon_managed else '-PsignRelease=true','--no-daemon','--no-configuration-cache','--no-scan','--console=plain']
        if config:
            for name,field in KEY_FILES.items():shutil.copy2(config[field],Path(folder)/name)
            args+=['-PproductionBilling=true','-PamazonSku='+config['sku'],'-PreceiptVerifierUrl='+config['verifierUrl'],'-PproductionAssetsDir='+folder,'-PamazonPublicKeySha256='+config['amazonPublicKeySha256'],'-PreceiptVerifierKeySha256='+config['verifierPublicKeySha256']]
        subprocess.run(args,cwd=ROOT,check=True)
        apk=ROOT/('app/build/outputs/apk/release/app-release-unsigned.apk' if amazon_managed else 'app/build/outputs/apk/release/app-release.apk')
        report=inspect_apk(apk,None if amazon_managed else os.environ['SHIFTROVIA_CERT_SHA256'],config)
        output.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(apk,output)
        output.with_suffix('.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8')
    return report

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action',choices=['validate','preflight','build'])
    parser.add_argument('--config',type=Path)
    parser.add_argument('--sign-only',action='store_true',help='Sign with production billing disabled; does not establish commercial readiness')
    parser.add_argument('--amazon-managed',action='store_true',help='Prepare a billing-disabled unsigned upload for Amazon-managed signing')
    parser.add_argument('--output',type=Path)
    args=parser.parse_args()
    try:
        if args.sign_only and (args.action!='build' or args.config or args.amazon_managed):raise ValueError('Sign-only is an explicit billing-disabled build without a commercial config')
        if args.amazon_managed and (args.action!='build' or args.config):raise ValueError('Use signingMode in an approved config for commercial builds')
        if not args.config and not args.sign_only and not args.amazon_managed:raise ValueError('Owner-approved public configuration required')
        config=validate_config(args.config) if args.config else None
        if args.action=='preflight':check_readiness(config)
        if args.action=='build':
            if not args.output:raise ValueError('A fresh output APK path is required')
            result=build_release(args.output,config,args.amazon_managed)
        else:result={'publicConfigurationValid':True,'httpsReadinessVerified':args.action=='preflight','productionLiveReceiptVerified':False}
        print(json.dumps(result,indent=2))
    except (ValueError,OSError,KeyError,subprocess.SubprocessError):
        # Do not echo server bodies, environment values, key contents or owner certificate subjects.
        parser.exit(1,'Release preparation failed. Check owner configuration, credentials, HTTPS readiness and local build output; no submission performed.\n')
