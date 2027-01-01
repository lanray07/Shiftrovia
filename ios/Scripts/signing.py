"""Offline checks only. Never install profiles, change account settings or export keys."""
import argparse
import hashlib
import re
import datetime as dt
from pathlib import Path
import plistlib
import subprocess
import tempfile

APP = "com.Shiftrovia.app"
GROUP = "group.com.shiftrovia.ios"
GROUPS = "com.apple.security.application-groups"
TEAM = "com.apple.developer.team-identifier"


def require(ok, reason):
    if not ok:
        raise ValueError(reason)


def validate_profiles(profiles, development, device=None):
    require(len(profiles) == 2, "Expected an app and a widget profile")
    teams, prefixes, common = set(), set(), None
    for profile, expected in zip(profiles, [APP, APP+".widgets"]):
        require("iOS" in profile.get("Platform", []), "Expected iOS provisioning profile")
        require(profile["ExpirationDate"] > dt.datetime.now(dt.timezone.utc).replace(tzinfo=None),
                "Provisioning profile expired")
        team, = profile["TeamIdentifier"]
        prefix, = profile["ApplicationIdentifierPrefix"]
        teams.add(team)
        prefixes.add(prefix)
        ent = profile["Entitlements"]
        require(ent[TEAM] == team, "Wrong signing team")
        require(ent["application-identifier"] == prefix+"."+expected, "Wrong App ID")
        require(GROUP in ent.get(GROUPS, []), "Shared App Group missing")
        require(ent.get("get-task-allow",False) is development, "Wrong signing mode")
        require(not profile.get("ProvisionsAllDevices"), "Enterprise profile unsupported")
        if development:
            devices = set(profile.get("ProvisionedDevices", []))
            common = devices if common is None else common & devices
        else:
            require("ProvisionedDevices" not in profile, "Ad hoc profile is not an App Store profile")
            require(profile["Entitlements"].get("beta-reports-active") is True, "Expected App Store profile")
    require(len(teams) == len(prefixes) == 1, "App and widget signing identities differ")
    if development:
        require(common and (not device or device in common), "No matching provisioned device")


def check_pair(items, development, device=None):
    validate_profiles([item[2] for item in items], development, device)
    certificates = set()
    for (bundle, signed, profile, certificate), expected in zip(items, [APP, APP+".widgets"]):
        require(bundle == expected, "Unexpected bundle identifier")
        require(isinstance(certificate, bytes) and certificate and
                certificate in profile.get("DeveloperCertificates", []),
                "Signing certificate absent from provisioning profile")
        certificates.add(certificate)
        for key in (TEAM, "application-identifier"):
            require(signed[key] == profile["Entitlements"][key], "Unexpected signed identity")
        require(signed.get("get-task-allow", False) is development, "Wrong signed mode")
        require(signed.get(GROUPS) == [GROUP], "Unexpected signed App Groups")
    require(len(certificates) == 1, "App and widget signing identities differ")


def check_local_identity(profiles, device, identities):
    validate_profiles(profiles, True, device)
    shared = set(profiles[0]["DeveloperCertificates"]).intersection(profiles[1]["DeveloperCertificates"])
    require(shared, "The profiles do not share a development certificate")
    # Match the fingerprint format printed by macOS security find-identity.
    local = set(re.findall(r"(?mi)^\s*\d+\)\s+([0-9A-F]{40})\s+", identities.upper()))
    require(any(hashlib.sha1(cert).hexdigest().upper() in local for cert in shared),
            "No valid local signing identity matches both profiles")


def command(*args):
    return subprocess.run(args, check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE).stdout


def decode_profile(path):
    return plistlib.loads(command("security", "cms", "-D", "-i", str(path)))


def inspect(bundle):
    command("codesign","--verify","--strict",str(bundle))
    ent = plistlib.loads(command("codesign","-d","--entitlements",":-",str(bundle)))
    profile = decode_profile(bundle/"embedded.mobileprovision")
    with tempfile.TemporaryDirectory() as folder:
        prefix = Path(folder) / "signer"
        command("codesign", "-d", f"--extract-certificates={prefix}", str(bundle))
        certificate = (prefix.parent / "signer0").read_bytes()
    identifier = plistlib.loads((bundle/"Info.plist").read_bytes())["CFBundleIdentifier"]
    return identifier, ent, profile, certificate


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("app", type=Path, nargs="?")
    parser.add_argument("--profiles", nargs=2, type=Path, metavar=("APP", "WIDGET"),
                        help="Check two development profiles against the local keychain before building")
    parser.add_argument("--mode",choices=["development","store"],required=True)
    parser.add_argument("--device",help="Optional registered device identifier, checked locally only")
    args = parser.parse_args()
    require(not args.device or args.mode == "development","Device checks require development mode")
    if args.profiles:
        if args.app or not args.device or args.mode != "development":
            parser.error("--profiles requires --device and --mode development without an app path")
        profiles = [decode_profile(path) for path in args.profiles]
        identities = command("security", "find-identity", "-v", "-p", "codesigning").decode()
        check_local_identity(profiles, args.device, identities)
        print("Development profiles cover this device and share a valid local signing identity.")
        return
    if not args.app:
        parser.error("Specify a signed app bundle or --profiles")
    require(not list(args.app.rglob("*.storekit")), "Remove local StoreKit configuration")
    widget = args.app/"PlugIns/ShiftroviaWidgets.appex"
    check_pair([inspect(args.app),inspect(widget)],args.mode=="development",args.device)
    print("Signature and embedded profile checks passed for app and widget:",args.mode)


if __name__ == "__main__":
    main()
