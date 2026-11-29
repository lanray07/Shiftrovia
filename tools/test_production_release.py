import io
import json
from pathlib import Path
import tempfile
import unittest
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa
from production_release import validate_config,public_fingerprint,check_readiness

class ProductionReleaseTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        key=rsa.generate_private_key(public_exponent=65537,key_size=2048)
        cls.public=key.public_key().public_bytes(serialization.Encoding.PEM,serialization.PublicFormat.SubjectPublicKeyInfo)
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.addCleanup(self.temp.cleanup);self.root=Path(self.temp.name)
        (self.root/'public.pem').write_bytes(self.public)
        digest=public_fingerprint(self.root/'public.pem')
        self.config={'schema':1,'ownerApproved':True,'signingMode':'amazon-managed','sku':'fixture.premium','verifierUrl':'https://receipts.shiftrovia.com/verify','amazonPublicKey':'public.pem','verifierPublicKey':'public.pem','amazonPublicKeySha256':digest,'verifierPublicKeySha256':digest}
        self.path=self.root/'release.json'
    def load(self,**changes):
        self.path.write_text(json.dumps({**self.config,**changes}),encoding='utf8');return validate_config(self.path)
    def test_valid_configuration_resolves_public_assets(self):self.assertEqual(self.root/'public.pem',self.load()['verifierPublicKey'])
    def test_owner_approval_is_explicit(self):
        with self.assertRaises(ValueError):self.load(ownerApproved=False)
    def test_secret_fields_cannot_be_added_to_public_configuration(self):
        with self.assertRaises(ValueError):self.load(keystorePassword='must-not-be-stored')
    def test_test_skus_are_not_production(self):
        for sku in ['com.shiftrovia.premium.sandbox','com.shiftrovia.pagination.probe.00','invalid sku']:
            with self.assertRaises(ValueError):self.load(sku=sku)
    def test_unapproved_or_local_urls_are_rejected(self):
        for url in ['http://receipts.shiftrovia.com/verify','https://localhost/verify','https://127.0.0.1/verify','https://service.test/verify','https://example.org/verify','https://user:secret@receipts.shiftrovia.com/verify','https://receipts.shiftrovia.com/verify?secret=x']:
            with self.assertRaises(ValueError):self.load(verifierUrl=url)
    def test_wrong_key_fingerprint_is_rejected(self):
        with self.assertRaises(ValueError):self.load(verifierPublicKeySha256='0'*64)
    def test_private_pem_is_not_a_public_asset(self):
        (self.root/'public.pem').write_bytes(b'-----BEGIN PRIVATE KEY-----\nfixture\n-----END PRIVATE KEY-----')
        with self.assertRaises(ValueError):self.load()
    def test_readiness_requires_matching_identity_environment_and_key(self):
        config=self.load();expected={'ready':True,'appId':'com.shiftrovia.app','environment':'production','sku':config['sku'],'publicKeySha256':config['verifierPublicKeySha256']}
        class Response(io.BytesIO):status=200
        class Opener:
            def __init__(self,body):self.body=body
            def open(self,*args,**kwargs):return Response(json.dumps(self.body).encode())
        self.assertEqual(expected,check_readiness(config,Opener(expected)))
        for patch in [{'environment':'sandbox'},{'publicKeySha256':'0'*64},{'sku':'other'},{'appId':'another.app'}]:
            with self.assertRaises(ValueError):check_readiness(config,Opener({**expected,**patch}))

if __name__=='__main__':unittest.main()
