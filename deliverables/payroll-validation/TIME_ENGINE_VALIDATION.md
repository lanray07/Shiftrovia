# Time and earnings validation

**PASS — executed pure Kotlin cases. NOT TESTED — physical devices, Android process recreation and locale layouts.**

| Scenario | Status | Expected result |
|---|---|---|
| Eight paid hours × 15 GBP | PASS | 120 GBP |
| Eight hours less a 30-minute unpaid break | PASS | 450 paid minutes; 112.50 GBP |
| Forty regular hours plus eight overtime hours × 1.5 | PASS | 600 + 180 = 780 GBP, with no duplicated base pay |
| Fixed allowance | PASS | 120 + 20 = 140 GBP |
| 25% base-pay enhancement | PASS | 120 + 30 = 150 GBP |
| Overlapping unpaid breaks | PASS | Union of intervals deducted once |
| Paid/unpaid overlap | PASS | Unpaid interval takes precedence; paid break remainder remains paid |
| Overnight boundary split | PASS | Work allocated by paid minute, start date or last working date as selected |
| Exact midnight finish | PASS | End-date allocation uses the previous working date |
| Fixed allowance across periods | PASS | Allocated once at the first eligible paid minute |
| UK spring-forward 00:00–08:00 | PASS | 7 elapsed hours; 8 explicitly configured contractual hours |
| UK fall-back 00:00–08:00 | PASS | 9 elapsed hours; 8 explicitly configured contractual hours |
| Weekly threshold context | PASS | Work earlier in the affected week counts even if it precedes the comparison period |
| Allowance time window | PASS | Eligibility split across midnight without charging ineligible hours |
| Effective-dated rates | PASS | Before/after lookup retains the correct historical rate |
| Different currencies | PASS | No automatic combined monetary total; mismatched work requires review |
| Minute-level time / fractional pay | PASS | Category rounding avoids prematurely rounding individual minutes |
| Currency fractions | PASS | JPY zero-decimal and KWD three-decimal engine amounts |
| Rotations and leap years | PASS | Stable occurrence IDs, no overwrite of existing occurrences, leap-day handling |
| Ambiguous generated rota time | PASS | Requires correction instead of silently choosing a DST offset |
| Hourly/partial leave | PASS | Recorded approved leave reduces the user-entered balance; requests are separate |
| Persisted work timer after process restart | NOT TESTED | Android instrumentation exists; runtime unavailable |

Only user-entered arrangements are calculated. There is no built-in employer-specific entitlement, tax rule, automatic holiday calendar or verified attendance claim. Rounding is category-level HALF_UP to the currency's default fraction digits in this build. Native rounding-policy configuration and richer contract arrangements remain outstanding.
