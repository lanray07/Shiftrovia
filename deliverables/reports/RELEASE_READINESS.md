# Shiftrovia development delivery — 27 November 2026

**Overall release status: BLOCKED.** Source is pushed to https://github.com/lanray07/Shiftrovia. No app has been published, submitted, commercially activated or production-deployed. The native reconciliation flow is verified; this is not a claim that every master-brief release criterion has passed.

## Verified build and test evidence

| Item | Status | Result |
|---|---|---|
| Native Kotlin / Compose source | PASS | app/ and core/; JDK 17, Gradle 8.13, SDK 35, minSdk 26. |
| JVM financial/planning/persistence tests | PASS | 113 tests, zero failures/errors. Payroll 59; fixed payments 8; workload 3; calendar export 2; reminder cadence 3; rotating/leave planning 7; encrypted backup 6; pay calendar 4; snapshots 8; formatting 6; receipt tokens 7. |
| Receipt verifier unit tests | PASS | 9 Node tests; synthetic receipts and ephemeral signing keys. This does not verify an actual Amazon purchase. |
| Native comparison and persistence | PASS | Run 46058017224 / source 2a319ca39eab73711a1387419cdce03bed016741: 15 tests passed on a booted API 30 emulator. Actual payslip entry/correction, £70 review, preserved history, Room migrations, exact decimal persistence, document tampering, backup restore, fixed-payment/custom-cycle forms, copied timesheet privacy and multilingual PDF rendering. Both CI jobs passed. |
| Debug/release/test APKs | PASS | Real debug, unsigned release and instrumentation APKs under android/. Final package/build logs are retained locally. |
| Debug signature / release alignment | PASS | apksigner verified v2 debug signature; zipalign checked unsigned release with -c -P 16 4. No publisher release signature exists. |
| Android lint | PASS | Zero errors, 120 warnings. Typography, plural candidates, dependency updates, unused resources, typos, KTX/naming and icon configuration require review; warnings are retained. |
| Localization structure | PASS | 318 strings in each of 25 resource configurations, no missing keys/placeholders/duplicate/empty entries. Structural coverage does not certify translations. |
| Actual screenshots | PASS | 176 composed PNGs: eight real native screens for each of 22 preview locales, 2560×1600, localized headlines and hash/source manifest. No invented application UI. |
| Original refined icon | PASS | SVG master, native adaptive/monochrome vectors, 512/1024 brand previews and square 114/512 Amazon export variants. |
| Local Windows emulator | FAIL | QEMU access violation before boot; firmware virtualization disabled. Several emulator versions reproduced it. |
| Hosted emulator workaround | PASS | Linux KVM runner boots the actual app and runs instrumentation/captures. Physical Fire certification remains separate. |

## Implemented application scope

Employer creation/edit/archive; effective-dated job profiles; local records; completed/scheduled/cancelled shifts; duplication/deletion; monthly calendar with day/week selection, status/overtime-configuration/leave filters; work timer and paid/unpaid breaks; explicit elapsed/contractual clock basis; DST offset handling; multiple prioritized daily/weekly/pay-period overtime bands; manual overtime; fixed/hourly/percentage allowances with time/day windows; agreed fixed shift base payments; explicit category rounding choices; scoped reporting dates/currencies; weekly/fortnightly/four-week/monthly pay periods; custom repeating work/rest cycles with preview and preservation of edited/deleted occurrences; leave entitlement/request/approval records; overlap/rest/consecutive-day observations; optional reminders and credential gate; encrypted backup/restore; timesheet PDF/CSV/ICS and copied summaries with optional financial figures; attachment vault and first-page preview; local payroll enquiry drafts and deterministic schedule summaries; opt-in speech navigation and optional spoken feedback; optional signed Amazon entitlement integration.

The reminder cadence is user-entered, not confirmation of an employer payment. Leave approval is user-recorded, not linked to an employer. No automatic completion, payroll entitlement, legal compliance or medical judgement is inferred.

## Required delivery index

1. **Features — PASS for verified scope above.** Device-only behaviors below retain separate statuses.
2. **Source — PASS:** repository root D:/App Projects/Shiftrovia, modules app/ and core/; optional backend/receipt-verifier/.
3. **Debug APK — PASS:** android/debug/Shiftrovia-0.1.0-debug.apk (development key).
4. **Release packaging — PASS:** android/release/Shiftrovia-0.1.0-release-unsigned.apk. Publisher signing is BLOCKED on the owner-controlled key/process.
5. **Build — PASS:** ./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:lintDebug --console=plain. Node and localization commands are in README. CI uses the corresponding Linux wrapper.
6. **Automated evidence — PASS:** payroll-validation/ contains real JVM JUnit/HTML; native-validation/ contains downloaded native JUnit/screens; final build and package logs are separate from historical failure logs.
7. **Fire configuration — NOT TESTED:** no physical Fire model or OS is certified. Emulator is API 30 x86_64, 1920×1200 at density 240, landscape.
8. **Working hours — PASS:** same/overnight/multi-day, paid/unpaid overlapping breaks, minute precision, zones and DST cases in PayrollTest. Timer lifecycle/permission hardware journeys remain NOT TESTED.
9. **Overtime — PASS:** daily/weekly/pay-period thresholds, manual priority, no double counting, historical rate snapshots and context checks. New editable band controls compile; physical usage still needs validation.
10. **Allowances/fixed pay — PASS:** fixed/hourly/percentage windows, per-period allocation and exact fixed-payment shares tested. Fixed base pay rejects concurrent hourly/automatic overtime assumptions. HALF_UP/HALF_EVEN/DOWN are explicit currency-category policies; recorded minutes are never rounded.
11. **Payslip comparison — PASS:** actual form entry, £2,508 estimate vs £2,438 gross, £70 review, corrected matching revision; separate hours/components; missing/unknown distinction; scope guards; net is not substituted for gross; old snapshots preserved. No difference is automatically classified as underpayment.
12. **OCR — NOT TESTED:** not implemented; manual transcription and explicit confirmation are the functional path. No OCR accuracy or automation claim.
13. **Voice — NOT TESTED:** localized navigation/provider/TTS/fallback code exists. No device/locale speech combination is certified; no voice financial editing or natural-language shift parsing is advertised.
14. **Localization — PASS for structure only:** English GB/US/AU; French FR/CA; Spanish ES/Latin America; German; Italian; Portuguese BR/PT; Dutch; Polish; Swedish; Arabic; Hindi; Japanese; Korean; Turkish; Indonesian; Simplified/Traditional Chinese. Editorial/regional/financial terminology and full accessibility/large-text testing are NOT TESTED. Non-English UI is marked preview.
15. **Store assets — PASS for generation:** eight PNGs per listed preview locale; 22 localized listing drafts and screenshot manifest. All listing approval/editorial/physical Fire review is NOT TESTED. Metadata sizes/feature count are validated against the linked Amazon listing guide; marketplace locale availability still needs confirmation.
16. **Purchasing — BLOCKED for commercial execution:** SDK and signed receipt boundary implemented; token and server tests pass. Approved SKU/product, store authentication public key, deployed HTTPS verifier, public signing key, Amazon sandbox/device tests and final tier rules remain required. No simulated Premium purchase or fabricated price.
17. **Assistant — NOT TESTED for the full brief:** deterministic summaries, workload observations and neutral editable enquiry copy exist. No remote AI, broad natural-language shift conversion or automatic employer contact exists. Calculations never depend on AI.
18. **Privacy/security — PASS for tested controls only:** exact local persistence, encrypted attachments/backups, tamper/type/password checks and receipt token validation. Full privacy review, exported-file journeys, deletion UI, credential/notification behavior, device forensics and third-party SDK production assessment remain NOT TESTED. See PRIVACY_SECURITY.md and the unpublished privacy draft.
19. **Remaining release dependencies — BLOCKED:** physical Fire hardware, real speech providers, reviewed launch translations/store copy, legal/publisher identity, approved billing setup and signing key. No external deployment or submission has been attempted.
20. **Submission readiness — BLOCKED:** do not submit or publish from this development delivery.

## Remaining master-brief work and limits

The complete brief still needs a salary-based arrangement workflow; broader natural-language assistant/shift intake; configurable workload alerts beyond recorded observations; full in-app onboarding/help and plural/editorial refinement; the remaining promotional/empty-state illustration package; and complete accessibility, orientation, lifecycle, permission, performance and physical Fire QA. These are not marked complete. Advanced allowance records beyond the first per-kind editor are preserved but not all are independently editable. Optional OCR, remote AI and employer payroll integrations are absent. No currency conversion or jurisdiction-specific tax engine exists. Decimal input currently uses canonical dot notation; fully locale-aware numeric entry and editorial plural refinement remain outstanding.

Remaining external work: supply an approved Amazon product and owner-controlled public/store keys; configure and review the HTTPS receipt service; execute Amazon App Tester/live-store sandbox scenarios; choose launch markets after translation review; identify publisher/support/privacy operator; test actual Fire devices; sign using the correct publisher key; obtain explicit approval before any submission. See backend/receipt-verifier/README.md for exact configuration. No secrets should be pasted into client source or committed.

## Reproducibility

Run python tools/validate_localization.py, the Gradle tasks above and node --test backend/receipt-verifier/verify.test.mjs. Native QA uses tools/ci-native.sh on an isolated emulator: fixtures deliberately erase QA app records. Generate screenshot compositions only from complete real capture sets with tools/render_store_screenshots.py; listing drafts use tools/generate_store_metadata.py. Run tools/collect_delivery.py only after build completion. DELIVERABLES_MANIFEST.csv records actual files/bytes/SHA-256 values; native/source provenance is separate from artifact hashes.

Final verified CI: https://github.com/lanray07/Shiftrovia/actions/runs/46058017224. The subsequent delivery-only commit contains reports/assets/tooling, not additional application changes.
