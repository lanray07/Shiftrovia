# Allowance editing and richer local commands

Development extension, 28 November 2026. No store publication, submission, legally binding acceptance or production deployment.

## Allowances

Every existing fixed, per-hour and base-percentage entry can be edited, including multiple entries of the same type. Each has a stable ID, optional bounded label, amount, independent days/time window and overtime choice. Duplicate generates a fresh ID; remove asks for confirmation. Changes remain a shift draft until Save. Cancelling the shift form preserves saved data. Comparison source snapshots retain previous entries and labels. Legacy JSON without labels reads with an empty label; Room schema and backup format remain 4.

Eligibility follows the pay-period zone. Overnight eligibility uses each minute's local calendar day. Fixed allowances apply at the first eligible paid minute, with period-split guards preventing duplication. Percentages use eligible base pay and do not compound on other allowances. Editing a historical shift preserves its recorded currency independently of the current employer default. Calculation trails show saved allowance labels when available.

## Commands and queries

One ISO/local relative date and two 24-hour times can be followed by explicit semicolon-separated clauses. Example: `2026-11-29 22:00 06:00; break=01:00/30/unpaid; rate=18.75; overtime=60/1.5; zone=Europe/London; employer="Night clinic"`.

Multiple breaks are allowed; paid/unpaid is explicit. Rate and overtime are entered values, not inferred entitlement. Quote an employer name matching exactly one active profile. With no employer clause, use the selected profile; the review form shows employer/currency/rate. Unsupported/duplicate clauses, overlapping or out-of-bounds breaks, ambiguous DST, invalid rates/multipliers and overtime beyond paid minutes are rejected. Query commands return selected-scope summary, next shift, rate gaps, recorded workload and saved-comparison difference. Controlled aliases exist for the priority language families; canonical keys are always available. Missing facts remain unknown, not invented zero results.

Preview saves nothing. The complete shift form and explicit Save remain required; completion is not assumed. No delete/send/update-existing command is exposed. Arbitrary prose in the base date/time phrase is not interpreted. Dictation/TTS remain installed-provider features and are not certified for languages or devices.

## Verification

Final executed counts, immutable source/run and APK provenance are recorded in RELEASE_READINESS.md and android/BUILD_PROVENANCE.json after the final checks. JVM coverage includes independent filters, same-kind entries, duplicate IDs, exact label/legacy JSON persistence, structured command validation, multiple breaks, DST, money precision, language query aliases and currency-scoped next shifts. Native scenarios edit/add/duplicate/delete allowances, preserve historical USD currency under a GBP employer default, preserve old estimate snapshots, discard unsaved changes and review/save a richer command for a named USD employer from a GBP scope.

The 18.75 hourly example with 30 unpaid minutes and 60 overtime minutes at 1.5 rounds regular 121.875 to 121.88 and overtime 28.125 to 28.13, totalling 150.01. Existing category rounding policy is retained.

## Remaining gates

Machine translations are previews. Physical Fire, speech providers, OEM permissions/power behavior, editorial review, public policy/publisher disclosures, final SKU/pricing, purchase sandbox and publisher signing remain pending. The assistant is not a general language model or legal/payroll authority. Store drafts are not a release approval.
