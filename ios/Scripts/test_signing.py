import datetime as dt
import unittest
import hashlib
from signing import check_local_identity
from signing import APP, GROUP, GROUPS, TEAM, check_pair


def pair(development=True):
    items = []
    for bundle in (APP,APP+".widgets"):
        ent = {TEAM:"EXAMPLE", "application-identifier":"PREFIX."+bundle,
               GROUPS:[GROUP], "get-task-allow":development}
        profile = {"DeveloperCertificates":[b"test"], "Platform":["iOS"],
                   "TeamIdentifier":["EXAMPLE"],"ApplicationIdentifierPrefix":["PREFIX"],
                   "ExpirationDate":dt.datetime(2099,1,1), "Entitlements":dict(ent)}
        if development:
            profile["ProvisionedDevices"] = ["test-device"]
        else:
            profile["Entitlements"]["beta-reports-active"] = True
        items.append((bundle,ent,profile,b"test"))
    return items


class SigningTests(unittest.TestCase):
    def test_development_and_store(self):
        check_pair(pair(),True,"test-device")
        check_pair(pair(False),False)

    def test_preflight(self):
        profiles = [item[2] for item in pair()]
        identity = '  1) ' + hashlib.sha1(b"test").hexdigest().upper() + ' "Apple Development"'
        profiles[0]["DeveloperCertificates"].insert(0, b"other")
        check_local_identity(profiles, "test-device", identity)
        with self.assertRaisesRegex(ValueError, "device"):
            check_local_identity(profiles, "different", identity)
        with self.assertRaisesRegex(ValueError, "App ID"):
            check_local_identity(profiles[::-1], "test-device", identity)

    def test_preflight_requires_local_key(self):
        profiles = [item[2] for item in pair()]
        for identities in ["0 valid identities found", "1) " + "A"*40 + " unrelated"]:
            with self.assertRaisesRegex(ValueError, "local signing identity"):
                check_local_identity(profiles, "test-device", identities)

    def test_preflight_requires_shared_certificate(self):
        profiles = [item[2] for item in pair()]
        profiles[1]["DeveloperCertificates"] = [b"different"]
        with self.assertRaisesRegex(ValueError, "share a development certificate"):
            check_local_identity(profiles, "test-device", "")

    def test_wrong_signer(self):
        for allowed in ([], [b"other"]):
            fixtures = pair()
            fixtures[1][2]["DeveloperCertificates"] = allowed
            with self.assertRaisesRegex(ValueError, "certificate absent"):
                check_pair(fixtures, True)

    def test_different_authorised_signers(self):
        fixtures = pair(False)
        fixtures[1][2]["DeveloperCertificates"].append(b"other")
        fixtures[1] = (*fixtures[1][:3], b"other")
        with self.assertRaisesRegex(ValueError, "identities differ"):
            check_pair(fixtures, False)

    def test_wrong_platform(self):
        fixtures = pair()
        fixtures[0][2]["Platform"] = ["OSX"]
        with self.assertRaisesRegex(ValueError, "iOS provisioning"):
            check_pair(fixtures, True)

    def test_wrong_device_or_mode(self):
        with self.assertRaises(ValueError):
            check_pair(pair(),True,"other")
        with self.assertRaises(ValueError):
            check_pair(pair(),False)
        fixtures = pair(False)
        fixtures[1][2]["ProvisionedDevices"] = ["test-device"]
        with self.assertRaises(ValueError):
            check_pair(fixtures,False)

    def test_mismatches(self):
        for index, key, value in [(1,GROUPS,[]),(1,TEAM,"OTHER"),(1,"application-identifier",APP),
                                  (2,"ExpirationDate",dt.datetime(2010,1,1)),(2,"ProvisionedDevices",[])]:
            with self.subTest(key=key):
                fixtures = pair()
                fixtures[1][index][key] = value
                with self.assertRaises(ValueError):
                    check_pair(fixtures,True)


if __name__ == "__main__":
    unittest.main()
