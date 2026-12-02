# Shiftrovia 0.4.4 — development delivery

> **Current status — 2 December 2026:** App **Submitted**; commercial Premium IAP **Approved**. The owner authorized submission and separately confirmed the export declaration. Earlier hold/unsubmitted statements below are historical. Production purchase/restore and Amazon-distributed signing remain unverified. See [submission record and remaining work](AMAZON_SUBMISSION.md).

Date: 2 December 2026. **Overall release status: BLOCKED.** Cloudflare production verifier deployed and Amazon paid-item draft saved; no app/IAP submission or publication. Amazon-managed upload signing is selected. See [current production billing/signing evidence](PRODUCTION_BILLING_SIGNING.md). Earlier baseline results below remain historical unless superseded here.

## Latest platform and UI validation — 2 December 2026

WHPX now boots Android 16. Real notification denial/grant exposed a stale warning, now fixed. Real IME geometry exposed a floating dialog extending past the display; Compose UI 1.8.2 plus explicit dialog inset handling fixes it. Observable locale-configuration reads address the new lint findings. Compile/target SDK are now 36; min SDK remains 26.

33 Android 16 + 25 Fire cases pass, plus 3 authentic App Tester restore checks and a separate two-case layout repeat. App JVM 31, Python 36, backend 29 and live HTTPS rejection 4 pass; lint has zero errors, 145 warnings and one information finding. The saved production draft targets 36, its downloaded bytes match, and the API warning is gone.

[Current exact results, native before/after captures, production candidate/draft state and scope](ANDROID16_READINESS.md). App and IAP stay unsubmitted; production paid receipt/restore, Amazon distribution signing, export compliance and publisher/language reviews remain open. Older results below are historical.

## Earlier deletion checkpoint — 29 November 2026

A real Fire deletion defect was reproduced and fixed: posted shift/pay notifications remained after local deletion, and alarm cancellation relied on UI state. The fixed path cancels posted reminders and reads persisted alarm identities before erasing records. All 12 scoped native deletion/reminder/backup/persistence cases pass. App unit tests: 31 executed and passed; unchanged core: 153 passing results reused (UP-TO-DATE). Python 36, backend 29 and four fresh live HTTPS rejection cases pass. Lint has zero errors, 145 warnings and one informational finding. Primary Fire APK/routing/reverse mappings are preserved and isolated packages removed.

Release is still BLOCKED. The owner instruction is **Keep app and IAP unsubmitted**. Production purchase/restore and Amazon distribution signing remain unverified. [Current checklist and specific owner actions](RELEASE_BLOCKERS.md); [raw scoped evidence](../release-blocker-validation/20261129/EVIDENCE.json). Earlier upload/retry checkpoints are historical. Production candidate rebuild/draft replacement status is recorded in the current evidence; no store submission may be inferred from packaging or upload.

## Latest production preparation

184 JVM, 36 Python and 29 backend tests passed. Four isolated Fire access/TLS checks and three authentic SDK restore checks passed. Approved £4.99 one-time SKU, Free/Premium controls and Cloudflare HTTPS configuration are prepared. Existing owner-key signing was tested locally; keys labelled for other apps are not selected for upload. The candidate uses Amazon-managed signing. Production paid receipt, distribution/DRM, final translations, publisher/privacy and remaining accessibility/device reviews still block submission. [Full evidence and commands](PRODUCTION_BILLING_SIGNING.md).

## Earlier verified baseline results

| Item | Status | Evidence |
|---|---|---|
| Delivered 0.4.4 app baseline | PASS | f55b5c55aee4906caa68fafedfce25b2eba3c5cb; original full-suite app evidence is retained. New sandbox build/test inputs and backend changes are hashed in native-billing-sandbox/20261128/EVIDENCE.json. GitHub Actions is disabled for the account; no current hosted-emulator pass is claimed. |
| JVM tests | PASS | 180 tests, zero failures/errors. Includes 14 workload-alert, 4 display-preference and 2 pay-zone context cases, 24 salary/assistant cases and exact salary snapshot/continuation persistence, alongside the existing payroll/time/planning/backup/format/receipt suites. |
| Native tests | PASS | 31 discovered: 29 passed, zero failures/errors, two emulator-only display tests skipped. Physical Fire KFTRWI / Android 9 API 28, native landscape, density 240. Raw XML/logs/captures: native-validation/f55b5c5/. Six accessibility/keyboard cases also passed with VoiceView continuously bound in 23 samples; speech listening review remains pending. |
| Real salary journey | PASS | Annual 36,000 / 12 prepares 3,000; salary payslip matches without double-counting hourly base. Changing current salary preserves the saved comparison. |
| Real setup/help/workload journeys | PASS | Create employer/pay period/shift through setup; persist/validate preferences; repeat/skip without inventing records; cross-employer in-app overlap; searchable help with Arabic RTL rendering; generic notification receiver, fresh-data recheck and cancellation. |
| Real assistant journey | PASS | Edited enquiry copied only on request; overnight draft preview creates no record; reviewed Save persists a scheduled shift. |
| Migration and backup | PASS | Room 3→4 retains existing employer/job data. Salary survives encrypted restore; version-3 backup upgrades without inventing salary records. Earlier migrations remain covered. |
| APK packaging | PASS | Debug, unsigned release and instrumentation APKs built for version 0.4.4 (code 8). See android/BUILD_PROVENANCE.json and current build logs. Older 0.1.0/0.2.0/0.3.0/0.4.0/0.4.1/0.4.2 artifacts are historical. |
| Android lint | PASS | Zero errors, 144 warnings and one informational finding. Most are translation spelling/typography/plural candidates, with dependency, unused-resource, KTX/naming and icon suggestions. They are retained, not suppressed or treated as editorial approval. |
| Receipt verifier tests | PASS for scoped sandbox | 11 synthetic Node tests and one real Fire SDK/App Tester workflow with seven checkpoints and three successful Amazon Cloud Sandbox verifications; production-store/DevTest and deployed production verifier remain untested. See AMAZON_BILLING_SANDBOX.md. |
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
4. **Release packaging — PASS:** android/release/Shiftrovia-0.4.4-release-unsigned.apk. Current upload signing uses Amazon-managed signing; optional owner signing requires an application-appropriate verified identity. See PRODUCTION_BILLING_SIGNING.md.
5. **Build — PASS:** ./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:lintDebug --console=plain. JDK 17, Gradle 8.13, SDK 35, minSdk 26; local final log: android/build-logs/accessibility-build.log.
6. **Automated evidence — PASS:** payroll-validation/ has executed JVM JUnit/HTML; native-validation/7d7e1da/ has native JUnit, screenshots and run provenance. node --test backend/receipt-verifier/verify.test.mjs passed in CI.
7. **Fire hardware — PASS for documented scoped tests:** physical KFTRWI / Android 9 API 28 runs are recorded in the native, provider, accessibility and billing reports. Broad device/OS certification remains pending. The earlier Windows software-emulator boot failure is historical.
8. **Hours — PASS:** existing minute/break/overnight/DST/time-zone cases; salary retains separate recorded hours. Full timer/lifecycle/permission hardware review remains NOT TESTED.
9. **Overtime — PASS:** daily/weekly/period/manual rules, priority, context and double-counting guards; salary extras are explicit. Physical rule-editor QA remains NOT TESTED.
10. **Allowances/fixed pay/salary — PASS:** deterministic tested calculations and exact snapshots. No contractual/legal entitlement is inferred.
11. **Payslip engine — PASS:** £70 discrepancy and corrected immutable revisions remain covered, alongside the new matching salary journey. Gross and net remain separate; unknown data is not silently zero-filled.
12. **OCR — NOT TESTED:** not implemented. Manual transcription with explicit confirmation is the supported path.
13. **Voice — NOT TESTED for device/provider compatibility:** availability/fallback, opt-in dictation and offline-capable TTS selection are implemented. No speech language/device/accent combination is certified.
14. **Localization — PASS for structure only:** English GB/US/AU/IN; French FR/CA; Spanish ES/Latin America/MX; German; Italian; Portuguese BR/PT; Dutch; Polish; Swedish; Arabic; Hindi; Japanese; Korean; Turkish; Indonesian; Simplified/Traditional Chinese. Financial/editorial/regional, screen-reader approval and large-text coverage beyond the documented matrix remain NOT TESTED; non-English UI is a preview.
15. **Store assets — PASS for generation:** eight native compositions per preview locale, 24 localized metadata drafts, original icon and hash manifest. Listing approval is NOT TESTED; no submission occurred.
16. **Amazon purchasing — BLOCKED for commercial execution:** an unpublished test entitlement, existing Amazon public key, isolated HTTPS sandbox verifier and actual Fire App Tester purchase/restore flow are verified. Pricing/SKU, protected Cloudflare verifier and feature mapping are now prepared. DevTest/real-store execution and remaining reviews still block submission. See PRODUCTION_BILLING_SIGNING.md. See AMAZON_BILLING_SANDBOX.md.
17. **Assistant — PASS for tested deterministic scope:** summaries and saved-component explanations use the financial engine; editable enquiry, rich command review/save and scoped queries passed natively. Arbitrary natural language and provider speech behavior are NOT TESTED/unsupported as described above.
18. **Privacy/security — PASS for tested controls only:** encrypted documents/backups, tamper/type/password checks, snapshots, receipt validation and explicit clipboard journeys. Full legal, OEM, notification/app-lock/deletion, third-party SDK and physical-device security review remain NOT TESTED. See PRIVACY_SECURITY.md and the development privacy notice.
19. **Remaining dependencies — BLOCKED:** broader Fire compatibility, reviewed launch translations, remaining speech-provider/privacy review, final publisher declarations, production distribution/paid-receipt verification and the remaining reviews above.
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
- [ ] Production-store/DevTest callbacks and DRM remain blocked by live-product/submission and commercial configuration requirements. App Tester sandbox callbacks are now verified in the supplement below.
- [ ] Provider network payloads, identifiers, later activity and retention; final publisher review.

See PROVIDER_NETWORK_STORE.md and native-privacy-network/20261128/EVIDENCE.json. No real-account lookup, purchase, privacy-setting change, binary upload or questionnaire/release submission/publication occurred. Earlier six-case/full-suite evidence is retained separately.


## Actual Amazon SDK sandbox purchase and restore

One isolated Fire instrumentation workflow passed all seven checkpoints: actual product/user callbacks, checkout cancellation, Amazon-verified signed purchase, ALREADY_PURCHASED handling, explicit restore, cached proof reload and tampered-signature rejection. Three real RVS Cloud Sandbox requests returned 200 and signed active claims. The first run identified slight device/verifier clock skew; the verifier now permits at most five minutes, with greater future dates rejected. Eleven Node tests and 21 Python checks passed. Default debug/release packaging and JVM/lint results are recorded in native-billing-sandbox/20261128/EVIDENCE.json.

- [x] Free test-only entitlement draft saved, icons uploaded, existing public key downloaded; Ready to Submit verified after reload.
- [x] Actual Amazon SDK/App Tester purchase and restore on Fire, without fabricated callbacks.
- [x] Local HTTPS verifier with generated public assets isolated to com.shiftrovia.app.sandbox; private keys excluded from Git.
- [x] Restore original SDK routing/fixture and reverse mappings; remove isolated test apps; main app APK unchanged.
- [x] Main draft reread: content rating Complete, privacy Saved for review, and Release Tracks says No releases created.
- [ ] Production-store/DevTest, real paid catalog/pricing and DRM scenarios. DevTest requires live IAP products and was not activated under the no-submit instruction.
- [ ] Device refund/revocation, additional provider/SDK failures, production verifier/signing infrastructure and existing release gates.

See AMAZON_BILLING_SANDBOX.md for exact scope, evidence and reproduction. Production billing remains disabled. No binary upload, IAP/app submission, publication or production deployment occurred.


## Sandbox cancellation and SDK failure supplement

Ten qualified Fire instrumentation invocations passed with zero skips: nine matrix phases (baseline and recovery restores, five SDK failure cases, learned cancellation and repeated revoked restore) plus the original purchase/cancel/duplicate/restore/cache/tamper workflow. Two actual regressions were reproduced and fixed: product success hiding a failed user response, and active cloud-sandbox assertions reinstating a cancelled SDK receipt. Cancellation is now receipt-scoped and pending verifications retain busy state until complete. Access remains inactive after cancellation, billing reload and another restore.

- [x] Actual SDK FAILED product/user/purchase-updates/purchase and INVALID_SKU purchase responses.
- [x] Callback-order regression: a later successful product response retains the failed user state.
- [x] SDK cancellation overrides older active Cloud Sandbox assertions; matching cache removed and repeated restore/reload inactive.
- [x] Other valid receipts preserved; original positive purchase/restore workflow repeated successfully.
- [x] Default debug/unsigned release/instrumentation builds, 180 JVM results, 24 Python and 11 synthetic Node checks; lint zero errors, 144 warnings, one information finding.
- [x] Default billing isolation verified; original routing/JSON/reverse mappings restored; primary APK unchanged; response selectors visually Default.
- [x] Unpublished test entitlement description updated and reread; no binary upload/submission/publication.
- [x] Empty receipt-list device test is now closed by AMAZON_EMPTY_INFLIGHT.md: use a fictional user with no Shiftrovia receipts, then delete only its newly purchased active test entitlement for the same-user in-flight empty case. The earlier cancelled-row Delete limitation was preserved safely; Delete All was never used.
- [ ] Paid production refunds, real-store/DevTest/DRM, cancellation propagation, background reconciliation, broader concurrency/pagination stress and existing release gates.

See AMAZON_REFUNDS_FAILURES.md and native-billing-refunds/20261128/EVIDENCE.json. Eight matrix cases were qualified before an optional driver step stopped, then the repeated-revocation and original-workflow invocations passed separately. No fully green single matrix-controller run is claimed. New 0.4.4 debug/unsigned release builds with billing fixes are archived in that evidence directory; historical app artifacts/provenance remain intact. The primary installed app was not replaced. Production billing is disabled.


## Empty-receipt and in-flight verification supplement

Eight qualified native invocations passed on the Fire: six race-profile invocations, the original purchase/restore/cache/tamper workflow and the forced user-failure ordering case. A late active response after an authoritative empty restore was reproduced, then fixed with proof generations. Invalidated verification work cannot reinstate a proof/access, mark fulfillment or overwrite newer error state. The final empty-race regression keeps the same fictional user selected and deletes only that user's active Shiftrovia test item. Real SDK empty arrays (hasMore=false) and cancellation arrive before held real RVS replies are released; the queue drains with access inactive and proof absent.

- [x] Entirely empty final receipt list, repeated restore and stale-proof removal on Fire.
- [x] Same-user empty restore while real verification is pending; late active response denied.
- [x] SDK cancellation during held real verification; late active responses denied.
- [x] Original positive workflow and user-failure error-ordering regressions after the fix.
- [x] 180 JVM results, 24 Python and 11 verifier checks; final builds pass, lint zero errors/144 warnings/one information finding.
- [x] Test user/settings, routing, original fixture and reverse mappings restored; isolated packages removed; primary APK unchanged.
- [x] Amazon test description saved and reread, Ready to Submit; no submission/publication.
- [ ] Production paid refunds/live store/DevTest/DRM, continuous reconciliation, broad pagination/history stress and existing release gates.

See AMAZON_EMPTY_INFLIGHT.md and native-billing-races/20261128/EVIDENCE.json. The earlier empty-list and deliberately in-flight test gaps are closed for this scoped Fire run. Previous reports retain their historical observations. Test-only response gates and extended sandbox timeout do not change the default production eight-second timeout or enable production billing.


## Purchase-update pagination and callback-order supplement

Scoped status PASS; overall commercial release BLOCKED. Actual SDK pages contained 10/10/2 receipts (22 total, including 21 local free fixture entitlements). Restore remains busy between pages and through interleaved product callbacks; duplicate consumed pages cannot advance the cursor twice. Reverse delivery of unchanged actual SDK responses reproduced an older active response undoing a newer empty restore. The request-ID/operation-generation correction closes that regression.

- [x] Genuine hasMore=true history and continuation via getPurchaseUpdates(false), repeated on Fire.
- [x] All 21 unique fixture SKUs recovered; final signed Premium proof active.
- [x] Controlled out-of-order actual SDK responses; stale active callback ignored after newer empty history.
- [x] Six empty/in-flight profile invocations, original positive checkout/cache/tamper workflow and forced user-failure regression passed against final production code.
- [x] Default debug/unsigned release/instrumentation and explicit sandbox builds pass; 180 JVM results, 24 Python and 11 Node checks pass; lint zero errors/144 warnings/one informational finding.
- [x] Production billing remains disabled; packaging isolation verified, device routing/fixture/reverse maps restored, isolated packages removed, primary APK unchanged.
- [x] Amazon free test draft saved/reread; main audience/rating/privacy status and no releases verified. Consumer screenshots require no change for this billing-only patch.
- [ ] Arbitrary history sizes/orderings, page failure/retry and lifecycle/background reconciliation stress.
- [ ] Production SKU/pricing/verifier infrastructure, publisher signing, paid live-store/DevTest/DRM, reviewed translations, final privacy/accessibility listening and broader device approval.

See AMAZON_PAGINATION_ORDERING.md and native-billing-pagination/20261128/EVIDENCE.json. The user's latest conditional submission instruction is recorded: submit only when all required jobs are complete. Open gates prevent submission; no IAP/app submission or publication occurred.


## Restore page failures, retries and process interruption

Scoped result PASS; overall commercial release BLOCKED. Seventeen qualified Fire native invocations passed with no skips: six recovery-profile invocations, six earlier race-profile regressions, the original checkout/cache/tamper workflow, two callback-ordering invocations, and forced user-data/purchase-updates failures. A separately recorded force-stop is an intentional interruption, not a passing JUnit case. Two pre-fix failures are retained.

- [x] Actual second and final continuation FAILED responses, error visibility and explicit full-history retries.
- [x] Metadata reload no longer hides a failed restore's error.
- [x] Actual withheld continuation callback expires under the production 30-second page deadline; retry is usable and stale callback replay is ignored.
- [x] Isolated process confirmed stopped mid-restore; fresh process explicitly restores all 22 receipts (21 unique fixture SKUs) across 10/10/2 pages.
- [x] Previous empty/cancellation in-flight protections, checkout/restore/signed cache/tamper, callback ordering and first-page/user-data failures rechecked.
- [x] Default and sandbox builds pass; 180 JVM results, 24 Python and 11 Node checks; lint zero errors, 144 warnings and one information finding.
- [x] Default billing isolation, original routing/fixture/reverse mappings restored, isolated packages removed and primary installed APK unchanged.
- [x] Amazon draft saved/reloaded, rating/privacy status and no releases verified; existing localized error copy and screenshot layouts remain applicable.
- [ ] Initial callback loss, device reboot, arbitrary history sizes/orders and broader transport/account/lifecycle stress; continuous reconciliation.
- [ ] Production verifier/SKU/pricing/signing; paid live-store/DevTest/DRM; approved launch translations, publisher/privacy, TalkBack/listening and broader device approval.

See AMAZON_RESTORE_RECOVERY.md and native-billing-recovery/20261128/EVIDENCE.json. The submit-only-if-all-jobs-complete condition is unmet. No IAP/app submission or publication occurred.


## Initial restore-callback loss and actual Fire reboot

Scoped PASS; commercial release BLOCKED. Ten qualified final-source native invocations passed without skips: four boot-profile invocations and six existing page-recovery regressions. Two interrupted invocations (one device reboot, one process stop) are explicitly excluded from passing counts. A separate initial boot run and a failing test-driver UI probe are retained with their own provenance. The production billing source is unchanged from c1b079c.

- [x] Withheld genuine first purchase-update response: production deadline releases busy state, visible Restore button is enabled and its retry recovers all 22 receipts.
- [x] Late first response ignored; error survives successful metadata refresh; all 21 fixture SKUs recovered across 10/10/2 pages.
- [x] Actual normal Fire reboot proved by changed kernel boot identity and boot completion, with raw identities excluded.
- [x] Flushed signed-cache and tester-fixture bytes preserved; post-reboot cache revalidated with the actual SDK user before full restore.
- [x] Local SDK routing/verifier reverse mapping reestablished after reboot; original routing/fixture restored at teardown, isolated packages removed and primary APK unchanged.
- [x] Second/final-page failures, continuation timeout/retry and explicit process-restart recovery repeated with final test source.
- [x] Default/sandbox builds pass; 180 current-input JVM results verified (tasks up to date), 24 Python and 11 Node checks passed; lint zero errors/144 warnings/one information finding.
- [x] Amazon test draft saved/reloaded, exact new wording/Ready to Submit and main no-release/rating/privacy status verified after portal recovery.
- [ ] Product-data/user-data callback loss, abrupt power loss during unflushed writes/checkout, offline reboot, other accounts/devices and continuous reconciliation.
- [ ] Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, approved translations, final publisher/privacy, TalkBack/spoken-output and broader device approval.

See AMAZON_BOOT_RECOVERY.md and native-billing-boot/20261128/EVIDENCE.json. Existing debug APK matches the prior recovery artifact; the current unsigned-release build is archived separately. No screenshots/layouts changed. The submit-only-if-all-required-jobs-are-complete condition is unmet; no submission or publication occurred.


## Product-data and user-data callback loss

Scoped metadata PASS; commercial release BLOCKED. This closes the product-data/user-data callback-loss item in the preceding historical checklist. Twenty-nine qualified native invocations passed on the Fire: seven metadata, six page-recovery, four boot-related (including the earlier initial-loss case), two ordering, six empty/in-flight cancellation, one complete purchase/cache/tamper workflow and three forced SDK failure cases. Expected interrupted runs are excluded. Two pre-fix metadata failures and an additional intermittent reboot history failure are retained. Its diagnostic repeat passed; the original cause remains unestablished and is recorded in the evidence.

- [x] Independent request-scoped product/user deadlines end indefinite busy state; expired quote removed and missing user fails access closed while retaining proof for later validation.
- [x] Actual visible Restore action retries failed metadata and real paginated history; newer authoritative SDK identity supersedes obsolete user lookups.
- [x] Product-only, user-only, both, no-proof and overlapping-load cases pass; late replies cannot alter accepted state or clear current errors.
- [x] Existing page failures/retries, initial loss, hardware reboot, out-of-order callbacks, empty restores, in-flight deletion/cancellation and SDK failures rechecked with the same production implementation.
- [x] Default/sandbox builds pass; 180 JVM results, 24 Python and 11 Node checks; lint zero errors/144 warnings/one information finding. Default billing remains disabled and sandbox trust stays isolated.
- [x] Amazon test draft saved/reloaded and no-release/privacy/rating state verified; original test routing/fixture restored, sandbox removed and primary APK unchanged.
- [ ] Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, approved launch translations, publisher/privacy, TalkBack/spoken-output and broader device approval.
- [ ] Loss on the very first listener-registration calls, arbitrary account/transport transitions, offline/abrupt-power-loss recovery and continuous reconciliation; explain the intermittent reboot deadline failure across further cold runs.

See AMAZON_METADATA_CALLBACKS.md and native-billing-metadata/20261128/EVIDENCE.json for test bounds and actual artifacts. No customer screenshot layouts changed. Submission condition is unmet; no submission/publication occurred.


## Repeated Fire cold-start restore investigation

Scoped revalidation PASS; original intermittent cause UNPROVEN; commercial release BLOCKED. Five real reboots passed: three ordinary cold restores plus first-page and continuation-page replies deliberately held past the unchanged 30-second deadline. Twenty-one native invocations passed with the same production implementation, including six page-recovery regressions. Intentionally interrupted runs are excluded. No production change was justified by these observations.

- [x] Changed kernel boot identity, boot completion, persisted signed-cache/fixture bytes and reestablished local routing verified at every reboot, without exporting raw IDs.
- [x] Request-relative callback/delivery ages and current-request booleans recorded; ordinary enhanced runs accepted every current page.
- [x] Both deliberately expired page replies preserve the recoverable error and cannot start continuation; visible Restore retry recovers all fixture SKUs and signed access.
- [x] Default/sandbox builds pass, 180 JVM results verified, 24 Python/11 verifier checks pass; lint zero errors/144 warnings/one information finding. Debug APK matches the prior artifact; the current unsigned release is archived, with only embedded Git revision entry contents changed.
- [x] Amazon test draft saved/reloaded, privacy/rating/no-release state verified; original test settings/routing restored, sandbox removed and primary APK unchanged.
- [ ] Establish the original intermittent failure's cause; three ordinary successful cold restores do not prove elimination. Offline/abrupt-power-loss, other accounts/devices and broader lifecycle stress remain unverified.
- [ ] Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, approved translations, final publisher/privacy/TalkBack/spoken-output and broader device approval.

See AMAZON_COLD_RESTORE.md and native-billing-cold-start/20261128/EVIDENCE.json. Conditional submission is ineligible; no binary upload, app/IAP submission or publication occurred.


## Automatic restore recovery — device authorization checkpoint

Implemented and locally validated: one automatic full-history reset after an outstanding page timeout, with an operation-wide one-retry budget. The old client failed the new genuine-SDK one-loss regression; the corrected warm test and first final aligned cold profile pass. A naturally consumed cold retry exposed a fault-injector precondition error; untouched cold reconciliation and later controlled losses are now separate operations. Debug/sandbox tracing is aligned to 1.2.0, removing the observed AndroidX Test missing-method error; release tracing remains 1.0.0.

- [x] Default/sandbox builds, 180 JVM results, 28 Python checks and 11 verifier checks pass.
- [x] First final aligned cold profile passes; resumed SDK summary has no exception classes. Earlier red/diagnostic failures are retained separately.
- [x] Unpublished Amazon test draft saved/reloaded with bounded automatic-retry scope; rating/privacy/no-release status verified.
- [ ] Remaining 43 planned final native invocations, final artifact/manifest verification and GitHub push. The next reboot lost USB authorization before its post-boot native test started.
- [ ] Restore the interrupted technical environment from the retained cleanup journal once the original Fire is authorized; review fictional User 1 and Default App Tester settings before resuming.
- [ ] Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, reviewed translations, publisher/privacy/accessibility and broader device approval.

This is an incomplete QA checkpoint, not release approval. Raw SDK logs stay ignored/local. The original fixture backup is preserved and cleanup is explicitly pending. No app/IAP submission, publication or binary upload occurred. The all-required-jobs submission condition is unmet.


## 29 November — resumed restore recovery checkpoint

The preceding authorization checkpoint is superseded by this actual progress: the original interrupted environment was restored and User 1/Default settings checked, followed by successful continuation-loss, repeated-loss/manual-retry and ordinary cold recovery profiles. The ordinary run naturally ignored an expired reply and recovered automatically.

- [x] Production bounded retry implemented; 15 qualified native invocations and four final complete reboot profiles pass. Builds, 180 JVM, 28 Python and 11 verifier checks pass; lint zero errors.
- [x] Scoped cleanup journal and four safety tests added; original prior interruption successfully recovered on 29 November.
- [x] Amazon draft, saved privacy/rating/URLs and No releases created rechecked.
- [ ] Latest cold-normal-02 interrupted before its post-boot native invocation by persistent USB authorization failure. Latest cleanup remains pending; original backup/journal preserved locally.
- [ ] 34 planned current-source native invocations remain, including repeat cold-normal-02 and cold-normal-03 and the remaining page, metadata, ordering, race, purchase and SDK failure matrix. Partial runs are excluded from qualified passing counts.
- [ ] Production commercial/signing, paid-store/DevTest/DRM, reviewed translations, publisher/privacy, accessibility listening and broader device approval remain open.

See AMAZON_BOUNDED_RESTORE.md and native-billing-reboot-trace/20261128/EVIDENCE.json. This checkpoint does not certify completion or successful latest cleanup. No binary upload, submission or publication occurred.


## Bounded restore recovery completed

This supersedes the earlier authorization checkpoints: all 34 remaining planned invocations now have qualified passing runs, and final technical cleanup is complete. The separate initial startup-readiness failure below remains unresolved.

The tested callback-loss recovery gap is closed. One outstanding page timeout restarts the entire history once with a fresh request and verification generation; a second loss ends with a recoverable error. The retry budget belongs to the explicit Restore operation and cannot reset at every page. Each outstanding request retains its 30-second deadline.

- [x] Red genuine-SDK test recorded against the old client; the corrected client automatically recovers all fixture records and signed access.
- [x] Natural cold deadline crossing captured; a test-injector error that stacked a synthetic loss on an already-used retry is corrected by separating cold reconciliation and controlled fault operations.
- [x] Six cold reboot profiles and 49 qualified native invocations pass; first/continuation loss, exhausted budget and visible manual recovery, initial/continuation page exhaustion, failures, metadata, ordering, empty/in-flight cancellation and full purchase/cache/tamper regressions pass.
- [x] AndroidX Test missing-method mismatch fixed in debug/sandbox tracing, release dependency unchanged; fresh atomic native evidence required and raw SDK logs kept local.
- [x] Builds, 180 JVM results, 28 Python and 11 verifier checks pass; lint zero errors. Updated debug/unsigned-release artifacts and isolation evidence archived.
- [x] Amazon test draft saved/reloaded, no-release/rating/privacy state verified; original test settings/routing restored, sandbox removed and primary APK unchanged.
- [ ] Investigate the separately retained initial startup-readiness failure: one post-boot healthy-user/cache precondition timed out; a diagnostic repeat passed with metadata arriving at about 26.5 seconds. Its unique cause remains unresolved.
- [ ] Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, approved translations, final publisher/privacy/TalkBack/spoken-output review and broader device approval.

The unique cause of the sparse historical event remains a forensic limitation; it is not presented as proven. Current missing-callback behavior is now explicitly handled and tested. Offline/abrupt-power-loss, arbitrary histories and broader account/transport/lifecycle stress remain unverified. See AMAZON_BOUNDED_RESTORE.md and native-billing-reboot-trace/20261128/EVIDENCE.json. The all-required-jobs submission condition remains unmet; no submission or publication occurred.


## 29 November — bounded initial SDK readiness recovery

This supersedes the earlier startup-readiness checkpoint for the identified initial metadata timeout gap; the sparse historical event is retained without claiming a unique attribution.

- [x] Genuine initial SDK callback regression fails on old billing and passes with one bounded, shared initial metadata reload. Fresh request IDs and expired-response guards verified.
- [x] Product/user/both loss, exhausted budget with visible Restore, and uncached proof behavior pass; metadata alone cannot grant access. Later manual loads and explicit SDK failures do not gain automatic retry loops.
- [x] 61 qualified native invocations and three actual fixed-build cold profiles pass with a frozen production APK and recorded instrumentation revisions. Later metadata/history, page failures, ordering, process interruption, in-flight cancellation/deletion, purchase/cache/tamper and SDK failure regressions pass.
- [x] Builds, 180 JVM, 28 Python and 11 verifier checks pass; lint zero errors and packaging isolation verified. Scoped technical cleanup complete; User 1/Default settings visually checked and primary APK unchanged.
- [x] Unpublished Amazon test draft saved/reloaded with bounded initial-metadata scope; rating/privacy/GitHub URLs and no-release status verified.
- [ ] Broader device/account/provider/transport/lifecycle approval, including the uniquely unattributed sparse historical startup failure and offline/abrupt-power-loss cases.
- [ ] Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, reviewed translations, final publisher/privacy and TalkBack/spoken-output listening.

See AMAZON_STARTUP_READINESS.md and native-billing-startup-readiness/20261129/EVIDENCE.json. The all-required-jobs condition remains unmet. No upload, submission or publication occurred.


## Production preparation — 29 November 2026

- [x] Approved one-time £4.99 SKU and Amazon-calculated regional draft prices saved; IAP remains unsubmitted.
- [x] Free/Premium controls implemented, with existing-record access preserved; core and isolated Fire policy tests pass.
- [x] Dedicated Cloudflare signer, protected credentials, matching HTTPS public identity, bounded requests and native rate limiter deployed.
- [x] Actual workerd outbound-fetch failure reproduced and fixed; redirect targets are never followed. Live HTTPS and Fire negative verification pass.
- [x] Existing owner-key signing tested locally; unrelated app keys excluded from upload selection. Amazon-managed candidate verified, with no sandbox trust or private keys packaged.
- [x] 184 JVM, 36 Python, 29 backend and seven scoped Fire checks pass. Lint: zero errors, 145 warnings, one information finding. The additional warning is an available tracing update, not a changed dependency.
- [ ] Amazon draft binary upload: release page returned Server Busy on navigation and retry. No binary upload or submission occurred.
- [ ] Amazon distribution signature/DRM, authentic production paid receipt and production-test purchase/restore/refund flows.
- [ ] Final paid-item localization, reviewed launch translations, publisher/privacy, accessibility listening and broader device review.

See PRODUCTION_BILLING_SIGNING.md and production-billing/20261129/EVIDENCE.json. Submission conditions remain unmet.


## Production store retry — 29 November 2026

- [x] Rechecked candidate identity/public pins and ZIP alignment without changing it; four live HTTPS rejection checks pass.
- [x] Identified the Server Busy recovery as an Amazon CAPTCHA; recorded no challenge secrets.
- [ ] Owner verification required before draft upload can continue.
- [ ] DevTest live-IAP prerequisite: paid item remains unsubmitted; no IAP-only submission exception assumed.
- [ ] Production purchase/restore, Amazon signing/DRM and remaining final release reviews.

See PRODUCTION_STORE_VALIDATION.md. No app/IAP submission or production transaction occurred.
