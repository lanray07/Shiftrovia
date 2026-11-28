import unittest
from measure_provider_network import native_run_passed, parse_uid_history


class ProviderNetworkParserTest(unittest.TestCase):
    def test_skipped_native_case_cannot_be_called_passed(self):
        self.assertTrue(native_run_passed("INSTRUMENTATION_STATUS_CODE: 1\nINSTRUMENTATION_STATUS_CODE: 0\nOK (1 test)", 1))
        self.assertFalse(native_run_passed("INSTRUMENTATION_STATUS_CODE: 1\nINSTRUMENTATION_STATUS_CODE: -3\nOK (1 test)", 1))

    def test_uid_section_sums_sets_but_not_tag_section_or_other_uids(self):
        raw = """UID stats:
 ident=[private network omitted] uid=12 set=DEFAULT tag=0x0
 st=1 rb=11 rp=1 tb=7 tp=1 op=0
 ident=[private network omitted] uid=12 set=FOREGROUND tag=0x0
 st=1 rb=3 rp=1 tb=2 tp=1 op=0
 ident=[private network omitted] uid=99 set=DEFAULT tag=0x0
 st=1 rb=999 rp=1 tb=999 tp=1 op=0
UID tag stats:
 ident=[] uid=12 set=DEFAULT tag=0x1
 st=1 rb=11 rp=1 tb=7 tp=1 op=0
"""
        self.assertEqual({12: {"rxBytes": 14, "txBytes": 9, "historyPresent": True},
                          13: {"rxBytes": 0, "txBytes": 0, "historyPresent": False}},
                         parse_uid_history(raw, {12, 13}))

    def test_missing_accounting_is_not_reported_as_zero(self):
        with self.assertRaises(ValueError):
            parse_uid_history("Permission denied", {12})

    def test_unknown_bucket_format_fails(self):
        with self.assertRaises(ValueError):
            parse_uid_history("UID stats:\nuid=12 set=DEFAULT tag=0x0\nst=1 unexpected=5\nUID tag stats:", {12})
