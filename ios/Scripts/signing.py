"""Offline checks only. Never install profiles, change account settings or export keys."""
import argparse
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


def check_pair(items, development, device=None):
    require(len(items) == 2, "Expected an app and a widget")
    teams, prefixes, common = set(), set(), None
    certificates = set()
    for (bundle, signed, profile, certificate), expected in zip(items, [APP, APP+".widgets"]):
        require(isinstance(certificate, bytes) and certificate and
                certificate in profile.get("DeveloperCertificates", []),
                "Signing certificate absent from provisioning profile")
        certificates.add(certificate)
        require("iOS" in profile.get("Platform", []), "Expected iOS provisioning profile")
        require(bundle == expected, "Unexpected bundle identifier")
        require(profile["ExpirationDate"] > dt.datetime.now(dt.timezone.utc).replace(tzinfo=None),
                "Provisioning profile expired")
        team, = profile["TeamIdentifier"]
        prefix, = profile["ApplicationIdentifierPrefix"]
        teams.add(team)
        prefixes.add(prefix)
        for ent in [signed, profile["Entitlements"]]:
            require(ent[TEAM] == team, "Wrong signing team")
            require(ent["application-identifier"] == prefix+"."+expected, "Wrong App ID")
            require(GROUP in ent.get(GROUPS, []), "Shared App Group missing")
            require(ent.get("get-task-allow",False) is development, "Wrong signing mode")
        require(signed[GROUPS] == [GROUP], "Unexpected signed App Groups")
        require(not profile.get("ProvisionsAllDevices"), "Enterprise profile unsupported")
        if development:
            devices = set(profile.get("ProvisionedDevices", []))
            common = devices if common is None else common & devices
        else:
            require("ProvisionedDevices" not in profile, "Ad hoc profile is not an App Store profile")
            require(profile["Entitlements"].get("beta-reports-active") is True, "Expected App Store profile")
    require(len(certificates) == len(teams) == len(prefixes) == 1, "App and widget signing identities differ")
    if development:
        require(common and (not device or device in common), "No matching provisioned device")


def inspect(bundle):
    def command(*args):
        return subprocess.run(args, check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE).stdout
    command("codesign","--verify","--strict",str(bundle))
    ent = plistlib.loads(command("codesign","-d","--entitlements",":-",str(bundle)))
    profile = plistlib.loads(command("security","cms","-D","-i",str(bundle/"embedded.mobileprovision")))
    with tempfile.TemporaryDirectory() as folder:
        prefix = Path(folder) / "signer"
        command("codesign", "-d", f"--extract-certificates={prefix}", str(bundle))
        certificate = (prefix.parent / "signer0").read_bytes()
    identifier = plistlib.loads((bundle/"Info.plist").read_bytes())["CFBundleIdentifier"]
    return identifier, ent, profile, certificate


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("app",type=Path)
    parser.add_argument("--mode",choices=["development","store"],required=True)
    parser.add_argument("--device",help="Optional registered device identifier, checked locally only")
    args = parser.parse_args()
    require(not args.device or args.mode == "development","Device checks require development mode")
    require(not list(args.app.rglob("*.storekit")), "Remove local StoreKit configuration")
    widget = args.app/"PlugIns/ShiftroviaWidgets.appex"
    check_pair([inspect(args.app),inspect(widget)],args.mode=="development",args.device)
    print("Signature and embedded profile checks passed for app and widget:",args.mode)


if __name__ == "__main__":
    main()
