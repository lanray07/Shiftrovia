import unittest
import xml.etree.ElementTree as ET
from billing_failure_scenarios import transaction_button


def row(sku="com.shiftrovia.premium.sandbox", owner="com.shiftrovia.app.sandbox"):
    return f'''<node><node text="Sku:"/><node text="{sku}"/><node text="{owner}"/>
    <node text="Cancel" class="android.widget.Button" package="com.amazon.sdktestclient" bounds="[30,498][255,570]"/>
    <node text="Delete" class="android.widget.Button" package="com.amazon.sdktestclient" bounds="[279,498][504,570]"/></node>'''


class TesterTransactionScopeTest(unittest.TestCase):
    def test_selects_only_the_matching_transaction_action(self):
        root = ET.fromstring("<hierarchy>" + row() + row("other.app.sku", "other.app") + "</hierarchy>")
        self.assertEqual(transaction_button(root, "com.shiftrovia.app.sandbox", "Cancel"), (142, 534))
        self.assertEqual(transaction_button(root, "com.shiftrovia.app.sandbox", "Delete"), (391, 534))

    def test_rejects_wrong_owner_and_bulk_deletion(self):
        root = ET.fromstring("<hierarchy>" + row(owner="other.app") + "</hierarchy>")
        with self.assertRaises(AssertionError): transaction_button(root, "com.shiftrovia.app.sandbox", "Cancel")
        with self.assertRaises(AssertionError): transaction_button(root, "com.shiftrovia.app.sandbox", "Delete All")

    def test_rejects_missing_or_duplicate_matching_transactions(self):
        for xml in [row("other.sku"), row() + row()]:
            with self.assertRaises(ValueError):
                transaction_button(ET.fromstring("<hierarchy>" + xml + "</hierarchy>"), "com.shiftrovia.app.sandbox", "Delete")
