"""One registered device, manual signing, no Apple uploads. Run on a disposable Mac runner."""
import base64
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile

from signing import APP, check_local_identity, check_pair, decode_profile, inspect, require


def run(label, *args):
    print(label, flush=True)
    result = subprocess.run(args, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    if result.returncode:
        # Keep keychain output, profile data and device identifiers out of public logs.
        if label == "Import identity":
            for reason in ["MAC verification failed", "unknown format", "Unable to decode",
                           "User interaction is not allowed", "already exists", "could not be found"]:
                if reason.lower() in result.stdout.decode(errors="replace").lower():
                    print(reason)
        if label == "Compile":
            for line in result.stdout.decode(errors="replace").splitlines():
                if "error:" in line:
                    print(re.sub(r"[a-zA-Z0-9-]{10,}", "[redacted]", line[:240]))
        raise SystemExit(f"{label} failed ({result.returncode})")
    return result.stdout


def build(tmp, keychain, installed):
    inputs = {name: base64.b64decode(os.environ.pop(name), validate=True)
              for name in ("APP_PROFILE", "WIDGET_PROFILE", "DEV_P12", "IPA_RECEIVER")}
    password = os.environ.pop("P12_PASSWORD")
    for name, data in inputs.items():
        (tmp/name).write_bytes(data)
    profiles = [decode_profile(tmp/name) for name in ("APP_PROFILE", "WIDGET_PROFILE")]
    device, = profiles[0]["ProvisionedDevices"]
    require(profiles[1]["ProvisionedDevices"] == [device], "Expected one shared device")
    unlock = secrets.token_hex(32)
    run("Temporary keychain", "security", "create-keychain", "-p", unlock, keychain)
    run("Unlock", "security", "unlock-keychain", "-p", unlock, keychain)
    p12 = tmp/"development.p12"
    (tmp/"DEV_P12").rename(p12)
    run("Import identity", "security", "import", p12, "-f", "pkcs12", "-P", password,
        "-k", keychain, "-T", "/usr/bin/codesign")
    run("Signing access", "security", "set-key-partition-list", "-S", "apple-tool:,apple:,codesign:",
        "-s", "-k", unlock, keychain)
    run("Search path", "security", "list-keychains", "-d", "user", "-s", keychain,
        Path.home()/"Library/Keychains/login.keychain-db")
    identities = run("Identity check", "security", "find-identity", "-v", "-p", "codesigning", keychain)
    check_local_identity(profiles, device, identities.decode())
    spec = Path("project.yml").read_text()
    dest = Path.home()/"Library/Developer/Xcode/UserData/Provisioning Profiles"
    dest.mkdir(parents=True, exist_ok=True)
    for profile, suffix, src in zip(profiles, ("", ".widgets"), ("APP_PROFILE", "WIDGET_PROFILE")):
        uuid = profile["UUID"]
        team, = profile["TeamIdentifier"]
        require(re.fullmatch(r"[A-Fa-f0-9-]{36}", uuid) and re.fullmatch(r"[A-Z0-9]{10}", team),
                "Invalid profile metadata")
        path = dest/(uuid+".mobileprovision")
        with path.open("xb") as fp:
            installed.append(path)
            fp.write(inputs[src])
        identifier = "        PRODUCT_BUNDLE_IDENTIFIER: " + APP + suffix + "\n"
        require(spec.count(identifier) == 1, "Missing target")
        spec = spec.replace(identifier, identifier + "        CODE_SIGN_STYLE: Manual\n"
                            "        CODE_SIGN_IDENTITY: Apple Development\n"
                            f"        DEVELOPMENT_TEAM: {team}\n        PROVISIONING_PROFILE: {uuid}\n")
    specfile = Path("ipad.generated.yml")
    specfile.write_text(spec)
    run("Generate", "xcodegen", "generate", "--spec", specfile)
    run("Compile", "xcodebuild", "-quiet", "-scheme", "Shiftrovia", "-configuration", "Release",
        "CURRENT_PROJECT_VERSION=2", "SWIFT_ACTIVE_COMPILATION_CONDITIONS=$(inherited) SHIFTROVIA_DEVICE_CHECKS",
        "-destination", "generic/platform=iOS", "-derivedDataPath", tmp/"build", "build")
    app = tmp/"build/Build/Products/Release-iphoneos/Shiftrovia.app"
    widget = app/"PlugIns/ShiftroviaWidgets.appex"
    run("Release resources", sys.executable, "-B", "Scripts/check_release.py", app)
    print("Checking signed app and extension", flush=True)
    check_pair([inspect(app), inspect(widget)], True, device)
    for bundle, src in zip((app, widget), ("APP_PROFILE", "WIDGET_PROFILE")):
        require((bundle/"embedded.mobileprovision").read_bytes() == inputs[src], "Profile mismatch")
    (tmp/"Payload").mkdir()
    shutil.move(app, tmp/"Payload"/app.name)
    run("Package", "ditto", "-c", "-k", "--norsrc", "--keepParent", tmp/"Payload", tmp/"app.ipa")
    run("Encrypt", os.environ["CMS_OPENSSL"], "cms", "-encrypt", "-binary",
        "-aes-256-gcm", "-in", tmp/"app.ipa", "-outform", "DER", "-out", "Shiftrovia.ipa.cms",
        tmp/"IPA_RECEIVER")


if __name__ == "__main__":
    require(os.environ.get("BUILD_HOST") == "github-hosted", "Disposable runners only")
    os.umask(0o077)
    with tempfile.TemporaryDirectory(dir=os.environ["RUNNER_TEMP"]) as root:
        keychain = Path(root)/"test.keychain-db"
        installed = []
        try:
            build(Path(root), keychain, installed)
        finally:
            for path in installed:
                path.unlink(missing_ok=True)
            if keychain.exists():
                subprocess.run(["security", "delete-keychain", keychain], check=True)
            Path("ipad.generated.yml").unlink(missing_ok=True)
