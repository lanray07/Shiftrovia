import unittest
from verify_amazon_localization import audit, decode

class AmazonLocalizationRegressionTest(unittest.TestCase):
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

if __name__=='__main__':unittest.main()
