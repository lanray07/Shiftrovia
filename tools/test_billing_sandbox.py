import datetime
import tempfile
import unittest
from pathlib import Path

from cryptography import x509
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa
from prepare_billing_sandbox import prepare


class BillingSandboxAssetsTest(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        self.amazon = self.root / "amazon.pem"
        key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
        self.amazon.write_bytes(key.public_key().public_bytes(serialization.Encoding.PEM, serialization.PublicFormat.SubjectPublicKeyInfo))

    def test_assets_contain_public_keys_only_and_short_lived_localhost_certificate(self):
        directory = self.root / "sandbox"
        prepare(directory, self.amazon)
        self.assertEqual((directory / "assets/AppstoreAuthenticationKey.pem").read_bytes(), self.amazon.read_bytes())
        for asset in (directory / "assets").iterdir():
            self.assertNotIn(b"PRIVATE KEY", asset.read_bytes())
        cert = x509.load_pem_x509_certificate((directory / "res/raw/sandbox_verifier_ca.pem").read_bytes())
        names = cert.extensions.get_extension_for_class(x509.SubjectAlternativeName).value
        self.assertEqual(names.get_values_for_type(x509.DNSName), ["localhost"])
        self.assertLessEqual(cert.not_valid_after_utc - cert.not_valid_before_utc, datetime.timedelta(days=7, minutes=5))
        self.assertEqual(cert.public_key().key_size, 2048)

    def test_existing_verifier_key_is_never_overwritten(self):
        directory = self.root / "sandbox"
        prepare(directory, self.amazon)
        original = (directory / "verifier-private.pem").read_bytes()
        with self.assertRaises(ValueError):
            prepare(directory, self.amazon)
        self.assertEqual((directory / "verifier-private.pem").read_bytes(), original)

    def test_private_amazon_key_is_rejected(self):
        self.amazon.write_bytes(rsa.generate_private_key(public_exponent=65537, key_size=2048).private_bytes(
            serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8, serialization.NoEncryption()))
        with self.assertRaises(ValueError):
            prepare(self.root / "sandbox", self.amazon)


if __name__ == "__main__":
    unittest.main()
