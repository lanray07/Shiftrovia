import datetime as dt
import unittest
from signing import APP, GROUP, GROUPS, TEAM, check_pair


def pair(development=True):
    items = []
    for bundle in (APP,APP+".widgets"):
        ent = {TEAM:"EXAMPLE", "application-identifier":"PREFIX."+bundle,
               GROUPS:[GROUP], "get-task-allow":development}
        profile = {"TeamIdentifier":["EXAMPLE"],"ApplicationIdentifierPrefix":["PREFIX"],
                   "ExpirationDate":dt.datetime(2099,1,1), "Entitlements":dict(ent)}
        if development:
            profile["ProvisionedDevices"] = ["test-device"]
        else:
            profile["Entitlements"]["beta-reports-active"] = True
        items.append((bundle,ent,profile))
    return items


class SigningTests(unittest.TestCase):
    def test_development_and_store(self):
        check_pair(pair(),True,"test-device")
        check_pair(pair(False),False)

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
