"""Non-purchasing HTTPS checks against the approved verifier. Never grants access."""
import argparse
import json
from pathlib import Path
import urllib.request
import urllib.error
from production_release import validate_config,check_readiness,NoRedirects

def check(config):
    check_readiness(config)
    opener=urllib.request.build_opener(NoRedirects())
    results=[]
    cases=[('invalid_receipt',json.dumps({'userId':'shiftrovia-cloud-preflight','receiptId':'invalid-preflight-receipt'}).encode(),'application/json',403,'receipt_not_verified'),
        ('malformed_json',b'{','application/json',400,'invalid_request'),
        ('wrong_media',b'{}','text/plain',415,'json_required'),
        ('oversized',b'x'*4097,'application/json',413,'request_too_large')]
    for name,data,media,status,error in cases:
        request=urllib.request.Request(config['verifierUrl'],data=data,headers={'Content-Type':media,'User-Agent':'ShiftroviaReleasePreflight/1.0'},method='POST')
        try:response=opener.open(request,timeout=15)
        except urllib.error.HTTPError as failure:response=failure
        with response:
            body=json.loads(response.read(4096));actual=response.code
            passed=actual==status and body=={'error':error} and response.headers.get('Cache-Control')=='no-store'
            results.append({'case':name,'status':actual,'error':body.get('error'),'passed':passed})
    return {'httpsReadinessVerified':True,'checks':results,'passed':all(r['passed'] for r in results),'validPaidReceiptVerified':False}

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--config',required=True,type=Path);parser.add_argument('--output',required=True,type=Path);args=parser.parse_args()
    result=check(validate_config(args.config));args.output.parent.mkdir(parents=True,exist_ok=True);args.output.write_text(json.dumps(result,indent=2)+'\n',encoding='utf8')
    print(json.dumps(result,indent=2));raise SystemExit(0 if result['passed'] else 1)
