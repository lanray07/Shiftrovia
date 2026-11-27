# Salary workflows and local assistant — development 0.2.0

## Implemented behavior

- Prepare a period-specific gross salary base directly or calculate a preparation amount from annual salary and an explicit contractual payment count. The helper rounds to currency precision; it does not allocate annual rounding remainders or infer partial-period pay.
- Confirm the base amount and extras arrangement. Adjusted annual-derived amounts and signed adjustments require an explanation. Bonuses and adjustments remain distinct ledger components.
- Salary replaces ordinary hourly/fixed-shift base pay; recorded hours remain separate. Additional overtime and allowances require explicit opt-in and recorded rates. Missing required rates, pending work, overlapping work and incomplete weekly context still prevent a reliable comparison.
- Exact employer/currency/period scoping is required. Overlapping or partly matching salary periods are not silently combined or prorated. Continuing records can require preparation of the next salary period; a missing month cannot silently become a valid hourly comparison. One-off/final records can opt out.
- New comparisons freeze the salary record, annual inputs, notes, bonus/adjustment amounts, continuation and extras choices. Changes to current records do not overwrite previous comparison snapshots.
- Room schema 4 adds salary records through migration 3→4. Backup format 4 includes salary; formats 2/3 upgrade with an empty salary collection. Older app binaries should not be used to open a migrated database.

## Local assistant

The assistant uses the deterministic pay engine and saved comparison records. It summarizes completed/scheduled work, recorded hours, missing rates, overlaps and the next scheduled shift for a selected scope. It displays monetary component differences and their sign without inventing contractual causes or underpayment findings. Payroll enquiry text is editable before a separate copy action; no message is sent.

Shift extraction is deliberately constrained: one ISO date or supported unambiguous relative-date word, plus exactly two 24-hour times. It accepts localized relative words, including locale-aware Turkish case folding and Arabic diacritic normalization. Ambiguous dates, multiple dates, equal times and ambiguous/nonexistent DST offsets require clarification. An overnight interpretation is shown explicitly. The request remains visible and all other instructions are unparsed. Employer, rate, breaks and completion status must be reviewed in the normal shift form. Preview never saves a shift; Save is a separate action.

Optional dictation is delegated to an installed recognition provider only after notice. Spoken summaries require an offline-capable installed TTS voice. Provider availability/settings remain device-specific; touch/text workflows are available. There is no remote AI account, inference call or new cloud service.

## Verification

Final 0.2.0 source ce6678ca2f9e6e3343c5f600c6c2028b459cccb2 passed 139 JVM tests and all 18 native tests on the isolated API 30 emulator. Both CI jobs passed: https://github.com/lanray07/Shiftrovia/actions/runs/46070687613. APK provenance is in android/BUILD_PROVENANCE.json. These results do not certify physical Fire hardware or a speech provider.

Unknown monetary lines retain their recorded hours with an explicit amount-known flag. Preview, saved comparison and exports leave unknown figures blank or show an em dash; they cannot become a zero-valued match. Snapshot serialization preserves that flag.

Native coverage includes annual salary preparation through real forms, a matching salary payslip without double-counted hourly base, preservation of the saved salary snapshot after a correction, edited enquiry copying, draft preview without persistence, and saving an overnight scheduled shift. The following unprepared salary month is checked in both preview and saved comparison: gross and monetary expected rows remain unknown and the result stays incomplete. Migration and encrypted backup tests cover salary retention and upgrading a version-3 backup without inventing salary records.

## Limits and release gates

This is not a general language model or a payroll/employment-law authority. It does not infer arbitrary request details, tax, leave deductions, proration policy, contractual overtime eligibility, or future salary amounts. Canonical dot decimal input remains a known UI limitation. All new translations are previews pending terminology/editorial review. Recognition/TTS on physical Fire devices, accessibility/large-font review, Amazon purchase sandbox verification, publisher signing and remaining master-brief release requirements remain open. No publication, submission or production service deployment is authorized or performed.
