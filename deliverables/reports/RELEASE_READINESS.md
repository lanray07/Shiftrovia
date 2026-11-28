# Shiftrovia 0.4.4 — development delivery

Date: 28 November 2026. **Overall release status: BLOCKED.** No app-store publication, submission, publisher signing or production deployment occurred. Source and delivery files are pushed to https://github.com/lanray07/Shiftrovia.

## Verified results

| Item | Status | Evidence |
|---|---|---|
| Final source | PASS | f55b5c55aee4906caa68fafedfce25b2eba3c5cb; final local build/native verification passed. GitHub Actions is disabled for the account; no current hosted-emulator pass is claimed. |
| JVM tests | PASS | 180 tests, zero failures/errors. Includes 14 workload-alert, 4 display-preference and 2 pay-zone context cases, 24 salary/assistant cases and exact salary snapshot/continuation persistence, alongside the existing payroll/time/planning/backup/format/receipt suites. |
| Native tests | PASS | 31 discovered: 29 passed, zero failures/errors, two emulator-only display tests skipped. Physical Fire KFTRWI / Android 9 API 28, native landscape, density 240. Raw XML/logs/captures: native-validation/f55b5c5/. Six accessibility/keyboard cases also passed with VoiceView continuously bound in 23 samples; speech listening review remains pending. |
| Real salary journey | PASS | Annual 36,000 / 12 prepares 3,000; salary payslip matches without double-counting hourly base. Changing current salary preserves the saved comparison. |
| Real setup/help/workload journeys | PASS | Create employer/pay period/shift through setup; persist/validate preferences; repeat/skip without inventing records; cross-employer in-app overlap; searchable help with Arabic RTL rendering; generic notification receiver, fresh-data recheck and cancellation. |
| Real assistant journey | PASS | Edited enquiry copied only on request; overnight draft preview creates no record; reviewed Save persists a scheduled shift. |
| Migration and backup | PASS | Room 3→4 retains existing employer/job data. Salary survives encrypted restore; version-3 backup upgrades without inventing salary records. Earlier migrations remain covered. |
| APK packaging | PASS | Debug, unsigned release and instrumentation APKs built for version 0.4.4 (code 8). See android/BUILD_PROVENANCE.json and current build logs. Older 0.1.0/0.2.0/0.3.0/0.4.0/0.4.1/0.4.2 artifacts are historical. |
| Android lint | PASS | Zero errors, 144 warnings and one informational finding. Most are translation spelling/typography/plural candidates, with dependency, unused-resource, KTX/naming and icon suggestions. They are retained, not suppressed or treated as editorial approval. |
| Receipt verifier unit tests | PASS | 9 synthetic Node tests locally; no real Amazon purchase or deployed verifier is implied. |
| Localization regression tests | PASS | 14 Python checks cover all 429 protected keys per Amazon variant, reviewed-source drift, placeholders, technical formats, rounding, repetition and speech aliases. |
| Localization structure | PASS | 429 strings in each of 27 resource configurations; no missing keys, empty/duplicate entries or placeholder failures. Translation/financial terminology approval remains NOT TESTED. |
| Screenshots | PASS | Eight actual native compositions per preview locale, 24 locales / 192 PNGs, 2560×1600, source/hash manifest. 45 additional salary-guidance/editor/setup captures cover all 15 Amazon description locales. Other English salary/assistant/setup/workload and Arabic help QA captures are retained. Actual native captures and scoped tests now run on one physical Fire model; human editorial and broad device approval remain pending. |

## Allowance and command extension

All allowance entries are independently editable, including multiple entries of one type. Labels, filters and IDs persist in current records and immutable source snapshots. Duplication/removal and cancelling unsaved edits are supported. Historical currency is preserved while editing. Rich local commands support explicit paid/unpaid breaks, rates, overtime, time zones and unambiguous employer names, with typed scoped queries. Unsupported options fail validation; normal review and Save remain mandatory. See ALLOWANCES_COMMANDS.md.

## Implemented workload, setup and help scope

Personal saved workload preferences cover overlaps, elapsed rest gaps and consecutive working days, across all employers in the device time zone. Calendar uses its viewing range; Home uses seven days. Cancelled work is excluded, earlier context is retained, overnight/midnight boundaries and DST are tested. These are recorded observations against personal thresholds, not legal or medical limits. An independent optional daily reminder reads current records and uses generic notification text; permission/power/channel settings can prevent or delay delivery. Disable/deletion cancels workload reminders.

Five optional setup steps reuse actual employer, pay-period/time-zone, salary and shift forms, plus reminder/privacy controls. Saved preferences cover language, formatting region, new-employer currency, ISO/regional dates and device/12/24-hour clocks. Setup can be skipped without sample records and repeated from More. Searchable local help covers pay, comparisons, workloads, assistant and backup/privacy. Device preferences remain outside financial-record backups. See WORKLOAD_SETUP.md.

## Implemented salary and assistant scope

Salary records are scoped by employer, currency and exact inclusive period. Users enter a direct gross base or use annual salary and a contractual payment count as a preparation aid. The amount must be confirmed; adjusted annual-derived amounts and signed adjustments require an explanation. Bonuses and adjustments have separate ledger categories. Salary replaces ordinary hourly/fixed-shift base pay. Overtime and allowances are added only when explicitly enabled and use recorded shift rates; no salary-derived hourly rate, proration, tax or leave deduction is invented.

Continuing salary records can require the next period to be prepared; one-off/final periods can opt out. Missing, overlapping or partly matching salary periods prevent reliable comparison. Salary does not bypass pending-work, overlap or weekly-context checks. Prepared salary inputs and choices are frozen in each saved estimate. Editing/deleting current records cannot overwrite earlier comparisons.

The local assistant summarizes period-specific recorded work, workload, missing rates, upcoming shifts and saved comparison components. It prepares editable payroll enquiries and conservative shift drafts. Draft extraction accepts one ISO date or supported unambiguous localized relative word plus two 24-hour times. It shows overnight interpretation and rejects date/DST ambiguity. Explicit validated clauses can specify breaks, rates, overtime, time zones and an unambiguous employer. Arbitrary prose is not interpreted. The ordinary shift form and Save remain mandatory. Optional dictation uses an installed recognition provider after notice; spoken summaries select an offline-capable voice. No remote AI service is needed or configured.

See SALARY_ASSISTANT.md for detailed behavior and limits. Existing employer/jobs, shift calendars, timers/breaks, overtime/allowance rules, fixed payments, rounding choices, repeating cycles, leave, workload observations, reminders, app lock, timesheets, attachment vault and encrypted backup features remain in the source.

## Required delivery index

1. **Features — PASS for the verified scope above.** Other device-only functionality retains separate statuses below.
2. **Source — PASS:** D:/App Projects/Shiftrovia; app/, core/, optional backend/receipt-verifier/; architecture/setup in README and ARCHITECTURE.md.
3. **Debug APK — PASS:** android/debug/Shiftrovia-0.4.4-debug.apk; development signature only.
4. **Release packaging — PASS:** android/release/Shiftrovia-0.4.4-release-unsigned.apk. Publisher signing is BLOCKED on the approved owner-controlled signing process.
5. **Build — PASS:** ./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:lintDebug --console=plain. JDK 17, Gradle 8.13, SDK 35, minSdk 26; local final log: android/build-logs/accessibility-build.log.
6. **Automated evidence — PASS:** payroll-validation/ has executed JVM JUnit/HTML; native-validation/7d7e1da/ has native JUnit, screenshots and run provenance. node --test backend/receipt-verifier/verify.test.mjs passed in CI.
7. **Fire hardware — NOT TESTED:** no physical Fire model/OS certified. Hosted emulator testing is PASS; Windows software QEMU remains FAIL before boot with native access violation and firmware virtualization disabled.
8. **Hours — PASS:** existing minute/break/overnight/DST/time-zone cases; salary retains separate recorded hours. Full timer/lifecycle/permission hardware review remains NOT TESTED.
9. **Overtime — PASS:** daily/weekly/period/manual rules, priority, context and double-counting guards; salary extras are explicit. Physical rule-editor QA remains NOT TESTED.
10. **Allowances/fixed pay/salary — PASS:** deterministic tested calculations and exact snapshots. No contractual/legal entitlement is inferred.
11. **Payslip engine — PASS:** £70 discrepancy and corrected immutable revisions remain covered, alongside the new matching salary journey. Gross and net remain separate; unknown data is not silently zero-filled.
12. **OCR — NOT TESTED:** not implemented. Manual transcription with explicit confirmation is the supported path.
13. **Voice — NOT TESTED for device/provider compatibility:** availability/fallback, opt-in dictation and offline-capable TTS selection are implemented. No speech language/device/accent combination is certified.
14. **Localization — PASS for structure only:** English GB/US/AU/IN; French FR/CA; Spanish ES/Latin America/MX; German; Italian; Portuguese BR/PT; Dutch; Polish; Swedish; Arabic; Hindi; Japanese; Korean; Turkish; Indonesian; Simplified/Traditional Chinese. Financial/editorial/regional, screen-reader approval and large-text coverage beyond the documented matrix remain NOT TESTED; non-English UI is a preview.
15. **Store assets — PASS for generation:** eight native compositions per preview locale, 24 localized metadata drafts, original icon and hash manifest. Listing approval is NOT TESTED; no submission occurred.
16. **Amazon purchasing — BLOCKED for commercial execution:** SDK/receipt boundary and deterministic tests exist; approved product, store keys, HTTPS verifier, Amazon sandbox/device verification and final tier rules remain required. No fabricated price or purchase entitlement.
17. **Assistant — PASS for tested deterministic scope:** summaries and saved-component explanations use the financial engine; editable enquiry, rich command review/save and scoped queries passed natively. Arbitrary natural language and provider speech behavior are NOT TESTED/unsupported as described above.
18. **Privacy/security — PASS for tested controls only:** encrypted documents/backups, tamper/type/password checks, snapshots, receipt validation and explicit clipboard journeys. Full legal, OEM, notification/app-lock/deletion, third-party SDK and physical-device security review remain NOT TESTED. See PRIVACY_SECURITY.md and the development privacy notice.
19. **Remaining dependencies — BLOCKED:** physical Fire hardware, reviewed launch translations, actual speech providers, publisher/support/privacy details, approved billing configuration and signing key/process.
20. **Submission readiness — BLOCKED:** this is a development delivery; do not submit or publish.

## Remaining master-brief work

Further natural-language grammar beyond explicit clauses, further onboarding illustrations and guidance refinement, plural/editorial refinement, remaining promotional/empty-state artwork and complete screen-reader/keyboard/lifecycle/permission/performance/device QA and layout coverage beyond the tested matrix remain. The known Japanese gross/underpayment errors and audited English payroll leakage are corrected. Native-speaker review of Amazon editorial text, other preview machine text, plurals and regional terminology remains required. See LOCALIZATION_FIXES.md. Optional OCR, remote AI and employer payroll integration are absent. Decimal input still uses canonical dot notation; there is no automatic currency conversion or jurisdiction-specific tax engine.

## Reproduce and inspect

Run the commands above and python tools/validate_localization.py. Native fixtures deliberately erase an isolated QA app database; use only an isolated emulator/device. Capture composition uses tools/render_store_screenshots.py with real native PNGs; verify with tools/verify_store_assets.py. Delivery collection checks source freshness and APK metadata version before copying. DELIVERABLES_MANIFEST.csv records actual bytes/SHA-256; staged Git bytes are checked separately so checkout does not alter artifact hashes. Any following delivery-only commit changes reports/assets/tooling, not the tested application source.

Amazon draft: all 15 offered description locales filled; 11 offered media locales Complete with 88 saved images. See AMAZON_DRAFT.md for actual upload results and console limitations. Audience is saved as 18+ only, all 13 rating answers show Complete, and privacy is Saved for review with all 39 types verified. Publisher/provider review and commercial release gates remain open; see AMAZON_POLICY_REVIEW.md.

Localization correction scope: 4,280 protected AI editorial corrections across 10 language variants, six Mexican Spanish overrides and 13 localization regression tests. The Amazon gate checks 20 default/regional resource sets; professional language approval remains NOT TESTED.

Selected-language consistency: the expanded native capture journey checks localized salary calculator/close controls, 36,000 / 12 = 3,000, cancel without persistence and repeated setup in all 15 Amazon description locales. Financial dialogs/date pickers retain app-language resources independently of the device language. Exact visible navigation labels are accepted alongside legacy voice aliases; actual provider recognition remains NOT TESTED.

Accessibility 0.4.3: 12 comparison captures cover phone/tablet-sized windows, portrait/landscape and 200% system text in English GB, German and Arabic. A thirteenth capture records a rotated unsaved shift after a live 150% font change. Calendar minimum targets, headings, single checkbox actions, error semantics and cancellation are checked. See ACCESSIBILITY_LAYOUTS.md for exact scope and remaining review; no general accessibility or device certification is implied.

## Current accessibility and draft status — 0.4.4

See SCREEN_READER_KEYBOARD.md for the exact tested scope, skipped emulator-only cases, the earlier Fire system-UI display-override incident, original-setting restoration, native VoiceView monitor evidence and remaining TalkBack/listening review. Debug/unsigned-release/instrumentation packages and all 192 regenerated compositions are current-source artifacts. Traditional Chinese script regression is fixed and covered by an additional localization test.

All 88 refreshed screenshots are saved across Amazon's 11 media locales, eight per gallery in canonical order. A fresh draft reload confirmed persistence; downloaded gallery files match all 88 local originals by SHA-256. All 11 media locales and 15 description locales show Complete. This confirms draft field completion, not release approval. No binary upload, submission or publication occurred. Audience is saved as 18+ only, all 13 rating answers show Complete, and privacy is Saved for review with all 39 types verified. Publisher/provider review and commercial release gates remain open; see AMAZON_POLICY_REVIEW.md.


## Amazon policy draft checklist — 28 November 2026

- [x] Adult 18+ intended audience saved and verified after reload.
- [x] All 13 content-rating responses saved and reread; Complete.
- [x] All 39 privacy types / 78 collection-transfer responses and purposes saved and reread; Saved for review.
- [x] No-account and local-data-deletion responses saved, with GitHub deletion instructions.
- [ ] Publisher approval and final installed-provider/SDK disclosure review.
- [ ] Reassess declarations before configuring commercial billing or changing data flows.
- [ ] Existing signing, billing sandbox, professional language and remaining device/accessibility release gates.

See AMAZON_POLICY_REVIEW.md for exact behaviour, interpretation and evidence. No app-source change or new app test pass is claimed. No questionnaire submission, store binary upload, release submission or publication occurred.


## Fire provider privacy verification — 28 November 2026

Six additional isolated ProviderPrivacyTest cases passed (zero skips/failures) against the unchanged delivered 0.4.4 application. This is a targeted run, separate from the earlier full-suite and VoiceView results. Default IVONA and explicit Pico voices and the production offline financial wrapper completed fictional English synthesis. No compatible dictation provider exists on the tested Fire; notice/text fallback and unsupported-language handling passed. No microphone operation was recorded. The inactive SDK listener and immediate app-UID counter checks passed; SDK/provider remote privacy behaviour is not thereby certified.

- [x] Inventory installed providers, permission declarations and current SDK artifact/startup components.
- [x] Test unavailable recognition, fictional offline synthesis and production speech fallback without reading/erasing user work records.
- [x] Verify inactive purchase/restore paths do not register the SDK listener.
- [x] Save and reload the availability clarification in all 15 Amazon description locales.
- [ ] Verify provider network payloads, telemetry/identifiers and retention, real-store receiver/DRM paths and configured billing.
- [ ] Verify other devices/providers/languages and audio listening quality; obtain final publisher/privacy approval.

See PROVIDER_PRIVACY.md and native-privacy-validation/20261128/EVIDENCE.json. Production source, screenshots, version and APKs are unchanged; the new instrumentation APK is retained separately. No full-suite rerun, hosted-CI run, binary upload, privacy questionnaire submission, release submission or publication is claimed.


## Provider network and installed-store boundary supplement

Seven isolated native cases passed on the unchanged 0.4.4 app, with zero failures/skips; 18 Python checks passed. Explicitly polled UID history recorded no RX/TX increase for the app, IVONA, Pico or Appstore in 20-second control, 22.125-second test and 20-second post-test windows. Three UIDs had no history; this is not packet/retention verification. The Appstore holds the signature-protected notification permission owned by android.amazon.perm, and Android rejected an unprivileged broadcast to the SDK receiver. All 15 localized offline-provider privacy notes were saved and reread after reload. Privacy remains Saved for review.

- [x] Scoped UID accounting, native provider regressions, installed-store permission metadata and rejected unprivileged broadcast.
- [x] Preserve and verify descriptions, privacy review status and conservative categories.
- [ ] Authentic store callbacks/DRM and configured billing: blocked by missing approved product and store/verifier configuration.
- [ ] Provider network payloads, identifiers, later activity and retention; final publisher review.

See PROVIDER_NETWORK_STORE.md and native-privacy-network/20261128/EVIDENCE.json. No real-account lookup, purchase, privacy-setting change, binary upload or questionnaire/release submission/publication occurred. Earlier six-case/full-suite evidence is retained separately.
