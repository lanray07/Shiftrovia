"""Fail if local sandbox credentials/configuration leak into default debug or release APKs."""
import argparse
import json
from pathlib import Path
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def inspect(variant, apk):
    config = (ROOT / f"app/build/generated/source/buildConfig/{variant}/com/shiftrovia/app/BuildConfig.java").read_text()
    sandbox = variant == "sandbox"
    expected = {"AMAZON_SKU": '"com.shiftrovia.premium.sandbox"' if sandbox else '""',
                "RECEIPT_VERIFIER_URL": '"https://localhost:8443/verify"' if sandbox else '""',
                "RECEIPT_SANDBOX": "true" if sandbox else "false"}
    for key, value in expected.items():
        assert re.search(rf"\b{key}\s*=\s*{re.escape(value)};", config), f"Unexpected {variant} {key}"
    with zipfile.ZipFile(apk) as archive:
        names = archive.namelist()
        pem = [n for n in names if n.endswith(".pem")]
        expected_pem = ["assets/AppstoreAuthenticationKey.pem", "assets/receipt-verifier-public.pem", "res/raw/sandbox_verifier_ca.pem"] if sandbox else []
        assert sorted(pem) == sorted(expected_pem), f"Unexpected {variant} key/certificate packaging"
        for name in pem:
            assert b"PRIVATE KEY" not in archive.read(name), f"Private key in {variant} APK"
        assert ("res/xml/sandbox_network_security_config.xml" in names) == sandbox
    return {"variant": variant, "defaultBillingDisabled": not sandbox, "pemFiles": pem,
            "sandboxTrustConfigurationPresent": sandbox, "privateKeysAbsent": True}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--include-sandbox", action="store_true")
    args = parser.parse_args()
    result = [inspect("debug", ROOT / "app/build/outputs/apk/debug/app-debug.apk"),
              inspect("release", ROOT / "app/build/outputs/apk/release/app-release-unsigned.apk")]
    if args.include_sandbox:
        result.append(inspect("sandbox", ROOT / "app/build/outputs/apk/sandbox/app-sandbox.apk"))
    print(json.dumps(result, indent=2))
