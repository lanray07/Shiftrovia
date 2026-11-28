"""Generate short-lived, local-only sandbox keys; never production credentials."""
import argparse
import datetime
import ipaddress
import json
from pathlib import Path
import shutil
from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import rsa
from cryptography.x509.oid import NameOID


def prepare(directory, amazon_public_key):
    directory.mkdir(parents=True, exist_ok=True)
    if (directory / "verifier-private.pem").exists():
        raise ValueError("Existing sandbox keys found; choose a fresh directory rather than replacing keys")
    assets = directory / "assets"; assets.mkdir(exist_ok=True)
    raw = directory / "res/raw"; raw.mkdir(parents=True, exist_ok=True)
    public = serialization.load_pem_public_key(amazon_public_key.read_bytes())
    if not isinstance(public, rsa.RSAPublicKey) or public.key_size < 2048:
        raise ValueError("Expected Amazon RSA public key, at least 2048 bits")
    shutil.copy2(amazon_public_key, assets / "AppstoreAuthenticationKey.pem")
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    private = lambda k: k.private_bytes(serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8, serialization.NoEncryption())
    (directory / "verifier-private.pem").write_bytes(private(key))
    (assets / "receipt-verifier-public.pem").write_bytes(key.public_key().public_bytes(serialization.Encoding.PEM, serialization.PublicFormat.SubjectPublicKeyInfo))
    tls = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    now = datetime.datetime.now(datetime.timezone.utc)
    name = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "Shiftrovia local sandbox only")])
    cert = (x509.CertificateBuilder().subject_name(name).issuer_name(name).public_key(tls.public_key())
            .serial_number(x509.random_serial_number()).not_valid_before(now - datetime.timedelta(minutes=5))
            .not_valid_after(now + datetime.timedelta(days=7))
            .add_extension(x509.BasicConstraints(ca=True, path_length=0), critical=True)
            .add_extension(x509.SubjectAlternativeName([x509.DNSName("localhost"), x509.IPAddress(ipaddress.ip_address("127.0.0.1"))]), critical=False)
            .sign(tls, hashes.SHA256()))
    (directory / "tls-private.pem").write_bytes(private(tls))
    (raw / "sandbox_verifier_ca.pem").write_bytes(cert.public_bytes(serialization.Encoding.PEM))
    item = {"com.shiftrovia.premium.sandbox": {"itemType": "ENTITLED", "price": 0.0,
            "title": "Shiftrovia Premium Sandbox Test", "description": "Unpublished test-only entitlement; no real payment."}}
    (directory / "amazon.sdktester.json").write_text(json.dumps(item, indent=2) + "\n", encoding="utf8")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", type=Path, required=True)
    parser.add_argument("--amazon-public-key", type=Path, required=True)
    args = parser.parse_args()
    prepare(args.directory, args.amazon_public_key)
    print("Prepared isolated sandbox assets and seven-day localhost TLS certificate; private keys remain local")
