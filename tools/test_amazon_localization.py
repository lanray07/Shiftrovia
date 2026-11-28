import unittest
import tempfile
from pathlib import Path
from unittest.mock import patch
import localize
from verify_amazon_localization import audit, decode
from editorial import validate_source
from localize import navigation_commands

class AmazonLocalizationRegressionTest(unittest.TestCase):
    def test_incremental_traditional_chinese_output_keeps_the_traditional_script(self):
        values={key:'总览' for key in localize.NAV_KEYS}
        values.update({key:key for key in localize.COMMANDS['en']})
        values.update(calendar='日历',payslips='工资单')
        with tempfile.TemporaryDirectory() as folder,patch.object(localize,'ROOT',Path(folder)):
            localize.write_resource('zh-rTW',values,localize.COMMANDS['en'])
            output=(Path(folder)/'app/src/main/res/values-zh-rTW/strings.xml').read_text(encoding='utf8')
            self.assertIn('日曆',output);self.assertIn('工資單',output)
            self.assertNotIn('日历',output);self.assertNotIn('工资单',output)
    def test_underpayment_does_not_become_overpayment(self):
        source={'review_guidance':'Not proof of underpayment.'}
        expected={'review_guidance':'給与の不足払いの証拠ではありません。'}
        self.assertEqual([],audit('ja',expected,source,expected))
        errors=audit('ja',{'review_guidance':'過払いの証拠ではありません。'},source,expected)
        self.assertIn('Japanese financial meaning regression',errors)

    def test_gross_pay_does_not_become_global_pay(self):
        self.assertIn('Japanese financial meaning regression',audit('ja',{'payslip_gross':'グローバル賃金'}, {'payslip_gross':'Payslip gross pay'},{}))

    def test_english_leakage_is_detected_but_identifiers_are_allowed(self):
        source={'x':'Use PDF with UTC offset'}
        self.assertEqual([],audit('de',{'x':'PDF mit UTC-Abweichung'},source,{}))
        self.assertIn('English payroll leakage:x',audit('de',{'x':'Payslip Gross'},source,{}))

    def test_damaged_format_placeholder_is_rejected(self):
        errors=audit('fr',{'x':'Version %1$s'}, {'x':'Version %1$d'}, {})
        self.assertIn('placeholder:x',errors)

    def test_changed_correction_and_missing_resource_are_rejected(self):
        errors=audit('es',{'x':'Otro'}, {'x':'One','y':'Two'}, {'x':'Uno'})
        self.assertIn('resource coverage',errors)
        self.assertIn('editorial regression:x',errors)

    def test_android_escaping_is_decoded_without_losing_placeholders(self):
        self.assertEqual("L’heure\n%1$s",decode('L’heure\\n%1$s'))
        self.assertEqual("l'heure",decode("l\\'heure"))

    def test_region_guidance_cannot_reverse_formatting_and_employment_rules(self):
        bad='地域はフォーマットではなく雇用規則に影響します。'
        self.assertIn('Japanese region meaning regression',audit('ja',{'setup_region_note':bad},{'setup_region_note':'Region affects formatting, not employment rules.'},{}))

    def test_repeated_machine_translation_is_rejected(self):
        repeated='Il giorno dopo, il giorno dopo, il giorno dopo, '*8
        self.assertIn('repeated translation:assistant_overnight',audit('it',{'assistant_overnight':repeated},{'assistant_overnight':'End time is next day.'},{}))

    def test_rounding_policies_need_distinct_labels(self):
        values={'round_half_up':'最も近い値','round_half_even':'最も近い値'}
        self.assertIn('indistinguishable rounding choices',audit('ja',values,{'round_half_up':'Half up','round_half_even':'Half even'},{}))

    def test_changed_english_meaning_requires_translation_review(self):
        with self.assertRaisesRegex(ValueError,'English source changed'):
            validate_source({'x':'Automatically prorated'},{'x':'Never automatically prorated'})
        validate_source({'x':'Never automatically prorated'},{'x':'Never automatically prorated'})

    def test_visible_navigation_labels_and_legacy_commands_are_both_accepted(self):
        values={'dashboard':'Dashboard','calendar':'Calendar','earnings':'Earnings','payslips':'Payslips','more':'More',
                'nav_dashboard':'Home','nav_calendar':'Calendar','nav_earnings':'Earnings','nav_payslips':'Payslips','nav_more':'More'}
        commands=navigation_commands(values,['dashboard','calendar','earnings','payslips','more'])
        self.assertEqual(['dashboard','home'],commands[0].split('|'))
        self.assertEqual(5,len(commands))
        self.assertEqual('calendar',commands[1])

    def test_build_version_can_change_without_changing_status_meaning(self):
        validate_source({'version':'Development 0.4.3 pending'},{'version':'Development 0.4.2 pending'})
        with self.assertRaises(ValueError):validate_source({'version':'Approved 0.4.3'},{'version':'Development 0.4.2 pending'})
        with self.assertRaises(ValueError):validate_source({'old':'Text','new':'Unreviewed'},{'old':'Text'})

    def test_iso_input_format_is_not_mistranslated(self):
        self.assertIn('technical format:x:YYYY-MM-DD',audit('ja',{'x':'YYY-MM-DD'},{'x':'Use YYYY-MM-DD'},{}))

if __name__=='__main__':unittest.main()
