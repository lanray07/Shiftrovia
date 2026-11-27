# Payslip comparison validation

**PASS — pure engine and decimal snapshot tests. NOT TESTED — native end-to-end journey.** Full executed case names and results are in `CALCULATION_TESTS.md` and `junit/`.

The required example is implemented as a golden test: estimated gross 2,508 GBP minus manually recorded payslip gross 2,438 GBP equals +70 GBP. The result is `REVIEW`, never a confirmed underpayment claim.

| Safeguard | Status | Tested behaviour |
|---|---|---|
| Gross compared with gross | PASS | Missing gross never falls back to net. |
| Sign convention | PASS | A payslip above the estimate produces a negative difference. |
| Scope | PASS | Wrong employer, currency or pay-period boundary blocks the comparison. |
| Missing work/rate | PASS | An incomplete estimate cannot produce an authoritative gross difference or match. Known allowances remain visible as a partial subtotal. |
| Confirmation | PASS | An unconfirmed transcription is incomplete. |
| Blank fields | PASS | Unknown component/hour fields prevent a full match; blank does not become zero. |
| Hours | PASS | Hour differences are identified even when gross pay matches. |
| Components | PASS | Offset basic-pay and allowance differences still require review. |
| Bonus/adjustment | PASS | Entered bonuses or signed adjustments explain differences without being invented as expected entitlements. |
| Internal payslip consistency | PASS | A declared complete component sum is checked against gross; recorded gross minus deductions is checked against recorded net. |
| Determinism | PASS | Repeated comparison of the same inputs produces the same result. |
| Decimal persistence | PASS | Fractional rates and pre-rounding amounts are serialized as strings and round-trip without JSON floating-point conversion. |
| Frozen history | PASS | A serialized snapshot remains unchanged after creating a corrected calculation with another rate. |
| Room revision history | NOT TESTED | Instrumentation checks exist but require a usable Android runtime. |
| Attachment import/tamper handling | NOT TESTED | Keystore instrumentation checks exist but have not executed. |
| Native entry/correction/PDF/CSV/clipboard | NOT TESTED | Implemented and compiled; device workflow remains a release gate. |

No synthetic test figure represents a real worker's earnings. The instrumentation-only fictional fixture contains 19 eight-hour work records: 128 regular hours at 15 GBP, 24 overtime hours at 1.5× and 48 GBP of recorded allowance, producing 2,508 GBP. Its entered payslip has 1,920 GBP basic pay, 510 GBP overtime and 8 GBP allowance, producing 2,438 GBP. The 30 GBP overtime and 40 GBP allowance differences total 70 GBP. This fixture is never preloaded into the production application and has not produced a valid screenshot yet.
