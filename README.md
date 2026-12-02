# Shiftrovia

Native Kotlin / Jetpack Compose application for private shift records and evidence-based payslip reconciliation. This is a development build, not a submission-ready product. The initial implementation prioritises the Payslip Comparison Engine.

## Run

Requires JDK 17 and Android SDK platform 36 / build tools 36.0.0. Create `local.properties` containing `sdk.dir=/absolute/path/to/Android/Sdk` (on Windows, forward slashes work). No API keys are required. See `.env.example`.

Source is pushed to https://github.com/lanray07/Shiftrovia. Pushing source does not publish an app or submit it to a store. This workspace filesystem does not record ownership, so Git may require a command-scoped trust setting, for example `git -c safe.directory="D:/App Projects/Shiftrovia" status`. No global Git trust settings were changed.

```powershell
.\gradlew.bat :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:lintDebug --console=plain
node --test backend/receipt-verifier/verify.test.mjs
python tools/validate_localization.py
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Default release builds are **unsigned and billing-disabled**. The approved production configuration uses Amazon-managed upload signing; Amazon applies its distribution signature to uploaded APKs. Optional local owner signing requires a verified release identity outside Git. Never use a debug key or an unrelated application’s key for a commercial upload. See [production billing and signing](deliverables/reports/PRODUCTION_BILLING_SIGNING.md) for the tested process and remaining release gates.

Instrumentation must run only on an isolated QA installation/device: its fictional UI fixture deletes the target app's records. Physical Fire checks and an accelerated Android 16 emulator are now available locally. GitHub Actions is disabled for the account; earlier API 30 CI evidence is historical. See [current platform validation and limits](deliverables/reports/ANDROID16_READINESS.md) for actual results, artifact identities and outstanding release gates.

## Modules

* `core`: framework-independent financial, time and planning models; deterministic decimal arithmetic; immutable results and comparison classifications. JUnit tests run without a device.
* `app`: Compose presentation, AndroidViewModel / Flow, Room records, DataStore language selection, private encrypted document vault, speech-provider navigation, Android PDF / CSV exports.
* `tools`: offline translation generation, controlled payroll terminology and validation.
* `deliverables`: actual assets, test evidence and release-readiness reports. Consult the report rather than assuming every master-brief requirement is implemented.

## Working flow

1. Add an employer, currency and optional rate.
2. Record shifts and explicitly confirm completed work. Enter actual start/end offsets and the named time zone. Scheduled work is never automatically counted as completed.
3. Add overtime minutes or a threshold rule, breaks and allowances as appropriate to your own arrangements.
4. Compare a payslip using the same employer, currency and inclusive date range. Select the allocation of overnight work at period boundaries.
5. Leave unknown payslip amounts blank; enter zero only when confirmed. Confirm the transcription before using the result.
6. Review hours and pay components separately, follow the ledger, and correct records if needed. Saved comparisons are immutable; corrections create another revision.

The difference always means **recorded estimate minus payslip gross**. A discrepancy is not a determination of underpayment. Recorded deductions/net pay are never substituted for gross earnings, and tax is not estimated.

## Financial assumptions

Rates and rules are saved with each shift. Editing an employer's default rate does not recalculate historical shifts. Minutes stay exact until category totals are rounded using the currency's precision; HALF_UP is the default, with explicit HALF_EVEN and towards-zero options. Categories are then summed to gross. Overtime uses the highest-priority matching rule, with a stable ID tie-break; manual overtime overrides threshold rules. No implicit rule stacking is performed. Breaks are unioned and unpaid intervals override overlapping paid breaks. An agreed fixed shift payment replaces hourly base pay and is apportioned by paid minutes across periods; it rejects automatic/manual overtime rather than inventing the contractual treatment.

The default time basis is actual elapsed time. Contractual wall-clock time is an explicit option. End-date allocation uses the last working instant, so an exact midnight finish belongs to the previous date. Fixed allowances are assigned once, at the first eligible paid minute. Weekly calculations require all affected weekly records and explicit confirmation of that context.

## Localisation

Resource generation supports the requested language families, English regional variants, French/Spanish regional fallbacks and Traditional Chinese conversion. Non-English resources are **translation previews**, with a controlled financial glossary. Structural completeness and placeholders are machine-verifiable; professional terminology and device layout review remain separate release gates. Regional adaptation is not certified by sharing a translation.

```powershell
python tools/localize.py
python tools/localize.py --translate --model /path/to/local/m2m100-ctranslate2-model
```

Python dependencies for translation: `ctranslate2`, `sentencepiece`, `opencc-python-reimplemented`. Model files are not bundled in the APK. Translation runs locally, without uploading any app records. Do not run resource generation during an Android resource merge; generate first, then build.

## Privacy

Core records and comparison run offline without an account, advertising or analytics SDK. The app includes network permission for optional, explicitly configured purchase-receipt verification; purchases are disabled without the approved product, public keys and HTTPS verifier. No shift, payslip, employer or tax records are sent to that service. Room stores records in app-private storage; this database is not separately encrypted. PDF/JPEG/PNG attachments (15 MB maximum) use AES-GCM with a device-bound Android Keystore key. Automatic backup is disabled; manual password-encrypted backup is available. Deletion removes local records and document keys. Exports and clipboard copies leave the app's protection, and exports require confirmation. An installed speech provider can use its own network service after the user opts in. Saved records are not attached to recognition requests. Reading a summary explicitly passes its text to the installed TTS provider using an offline-capable voice; provider settings and privacy terms apply.

## Release

See `deliverables/reports/RELEASE_READINESS.md` for verified artifacts, test results, blockers and outstanding product requirements. Amazon distribution, purchasing, translations and physical Fire compatibility must pass their own release gates before submission. No store publication or submission has been performed.

Optional Amazon purchasing uses the [Cloudflare verifier](backend/receipt-verifier/README.md). Production secret keys remain server-side; only approved public keys enter the explicit release variant. Pricing, public configuration and remaining store checks are recorded in [production billing and signing](deliverables/reports/PRODUCTION_BILLING_SIGNING.md). Default builds remain billing-disabled.

Real native captures are under `deliverables/native-validation/`; composed 2560×1600 previews are under `deliverables/store-assets/screenshots/`, with eight images per locale and a hash manifest. Localized listing drafts are under `deliverables/store-assets/metadata/`. Wording and physical-device review remain required. Regeneration scripts never synthesize app UI.

## Salary workflows and local assistant

Open More → Plan, leave and reports. Prepare a salary record for an exact pay period. Enter a direct gross base or use annual gross / contractual payment count as a preparation aid. Confirm the amount; explain any adjustment. Bonuses and signed adjustments are separate ledger components. Salary replaces ordinary hourly/fixed-shift base pay. Recorded overtime and allowances are added only when explicitly enabled; their shift rates remain explicit. Continuing salary records can require the next period to be prepared, preventing an unnoticed return to hourly comparison. No automatic tax, leave deduction or partial-period entitlement is inferred.

Salary records are included in encrypted backups (format 4; formats 2/3 upgrade) and immutable payslip estimate snapshots. Room migrates 3→4 without deleting existing records. Editing current salary records does not rewrite previous comparisons.

The assistant summarizes recorded hours, workload, next shifts and saved comparison components on device. It prepares editable payroll enquiries and conservative shift drafts. Draft extraction accepts one ISO date or a supported unambiguous relative-date word plus two 24-hour times. Explicit validated clauses can specify breaks, pay and an unambiguous employer. Arbitrary instructions are not interpreted; the full shift form must be reviewed and saved. DST ambiguities require manual clarification. Optional dictation uses the installed speech provider after notice; spoken summaries select an offline-capable installed voice. Provider availability and terms remain device-specific. No remote AI account or API key is needed.

## Workload alerts, setup and help

More contains saved personal workload preferences: overlap detection, minimum elapsed rest gap and maximum consecutive working days. The Home seven-day view and Calendar range check scheduled/completed work across every employer, using device-local dates. Cancelled work is excluded. Thresholds are personal preferences, not legal or clinical limits. An optional independent daily reminder reevaluates seven days and uses generic notification text; Android power/permission settings can delay or block delivery.

New empty installations open a five-step optional setup. Repeat it from More to choose language, formatting region, default currency and date/clock display; create an employer; configure the pay period/time zone or salary; record a shift; and review reminders/privacy. Skipping preserves saved choices without creating sample records. Default currency affects new employers only. Searchable local Help covers getting started, hourly/salary pay, comparisons, workload, the assistant and backup/privacy. Device display/alert/notification settings are deliberately separate from encrypted financial-record backups.

Configured pay-period zones apply consistently to Home, Earnings, assistant estimates and timesheets, and seed new payslip comparisons. Editing an existing comparison retains its frozen zone. Workload observations remain explicitly device-zone based across all employers.

## Allowance editing and explicit assistant commands

The shift editor manages every allowance entry independently: optional name, fixed/per-hour/base-percentage type, value, local day/time eligibility and overtime inclusion. Add, edit, duplicate or remove entries, then save the shift. Stable IDs and untouched entries are preserved; saved comparison source snapshots remain immutable. Labels are backward-compatible JSON fields in schema/backup format 4. Editing a historical shift preserves its recorded currency even if the employer default changed.

The local assistant accepts date/time drafts plus explicit semicolon clauses: `break=01:00/30/unpaid`, `rate=18.75`, `overtime=60/1.5`, `zone=Europe/London`, `employer="Night clinic"`. Clause keys and paid/unpaid tokens are canonical, not arbitrary natural-language interpretation. Multiple non-overlapping breaks are allowed; unknown/duplicate options, ambiguous DST and invalid bounds are rejected. An employer name must resolve to exactly one active profile. Preview never persists; review the ordinary shift form and Save explicitly. Query commands include summary, next shift, missing rates, workload and saved comparison, with controlled aliases for the supported language families. All query output remains scoped to the selected employer/currency/period; nothing is sent.

Public implementation notices are [Privacy](PRIVACY.md) and [Support](SUPPORT.md). Commercial/store declarations remain subject to owner review; no store publication or submission has occurred.

Amazon draft localization covers all 15 description locales currently offered by the live console. Its media selector offers 11 locales; other localized screenshot packages remain in GitHub. See [regional draft status](deliverables/reports/AMAZON_DRAFT.md). The screenshot workflow includes 24 actual native locale sessions / 192 compositions, with editorial approval pending. No store binary upload, submission or publication occurred.

## Amazon localization corrections (0.4.2)

Persistent correction tables protect all 428 interface, financial, privacy, shift and help keys in each of ten language variants, with additional Mexican Spanish terminology. India English and Mexican Spanish have explicit Android resource sets. Run `python tools/localize.py --editorial-only`, `python tools/validate_localization.py`, `python tools/verify_amazon_localization.py` and `python -m unittest discover -s tools -p "test_*.py"`. CI runs the resource checks and 13 localization regression tests. Displayed navigation labels remain accepted speech commands alongside legacy aliases. Dialogs retain the manually selected app language independently of device language. These AI editorial corrections retain the translation-preview notice and do not establish professional language, payroll-law or device approval. See [correction scope and evidence](deliverables/reports/LOCALIZATION_FIXES.md).


## Accessible layouts and orientation (0.4.3)

Financial comparisons use labeled stacked values in narrow windows and at larger text sizes. Action groups wrap, navigation exposes full labels in large-text/short-window layouts, and calendar dates keep minimum touch targets with complete date descriptions. Headings, single-target checkboxes/radio choices and polite error semantics improve assistive-service information.

Financial forms keep a fixed title and Close control above their scrolling content. Compose handles orientation, window-size and font-scale changes in place, retaining current unsaved state and refreshing selected-language resources. This does not persist arbitrary drafts across process death or every other configuration change. See [accessibility scope and executed evidence](deliverables/reports/ACCESSIBILITY_LAYOUTS.md) for the native matrix and remaining TalkBack/VoiceView, keyboard and physical-device review.

## Screen-reader and keyboard development review (0.4.4)

Financial accessibility descriptions now carry column names and localized unknown values. Selection controls expose one explicit labeled parent, allowance actions identify their numbered entry, and weekday chips expose full names. Custom controls show keyboard focus and accept Space; forms and selector menus support Escape, IME Next and focus return. Page/form pane titles expose navigation context. See the [executed screen-reader and keyboard report](deliverables/reports/SCREEN_READER_KEYBOARD.md).

Final source f55b5c5 passed 180 JVM, 29 native Fire (31 discovered, two emulator-only cases skipped), 14 localization and nine synthetic receipt tests. Six keyboard/accessibility cases were repeated with built-in VoiceView continuously bound and passed; spoken-output listening review and actual TalkBack testing remain pending. The physical run supplies 192 fresh store captures across 24 locales. GitHub Actions is currently disabled for the account, so no new hosted-emulator pass is claimed. Amazon draft now contains all 88 refreshed images across 11 media locales; all downloaded files match local originals by SHA-256. All 15 description and 11 media locales show Complete. No submission/publication occurred.

Install development Python dependencies with `python -m pip install -r requirements-dev.txt`. Traditional Chinese conversion runs at the resource output boundary, including incremental writes; cryptography supports isolated sandbox test-key generation.


Amazon policy draft: adult 18+ audience saved, all 13 content-rating answers Complete, and 39 privacy categories Saved for review and verified after reload. The [policy review](deliverables/reports/AMAZON_POLICY_REVIEW.md) explains the app's local-data and optional-provider boundaries. Publisher/provider approval and remaining release gates are still open. No submission or publication occurred.


Fire provider privacy checks: six isolated native tests passed on KFTRWI / Android 9. Compatible dictation was unavailable; its notice and text fallback passed. IVONA, Pico and the production financial-speech wrapper completed fictional offline synthesis. Disabled billing did not register its SDK listener. All 15 Amazon description locales now clarify voice availability and were verified after reload. See [scoped provider evidence and remaining privacy gates](deliverables/reports/PROVIDER_PRIVACY.md). No submission or publication occurred.


Further Fire network/store verification: seven native tests and 18 Python checks passed. Bounded UID accounting recorded no byte increase during control, fictional speech/test and post-test windows; absent histories and attribution limits are explicit. The installed store holds the receiver's signature permission, and an unprivileged broadcast was rejected. All 15 draft descriptions now clarify offline-provider privacy terms. [Actual findings and blocked store paths](deliverables/reports/PROVIDER_NETWORK_STORE.md) distinguish these checks from authentic SDK callbacks and retention verification. No submission or publication occurred.


Amazon billing sandbox: a free unpublished test entitlement and the existing app public key are prepared. One actual Fire SDK/App Tester workflow passed purchase, cancellation, duplicate purchase, restore, signed-cache reload and tamper rejection, with three real Amazon RVS Cloud Sandbox verifications. Eleven Node and 21 Python regression checks passed; the bounded clock-skew correction is covered. See [results, isolation and reproduction](deliverables/reports/AMAZON_BILLING_SANDBOX.md). Production billing remains disabled; DevTest/production-store and commercial release gates remain open. Nothing submitted or published.


Fire cancellation/failure review found and fixed callback-error masking and cancelled receipts being reactivated by older active sandbox assertions. Cancellation is scoped to its receipt and clears its proof; other valid receipts are preserved. See [device evidence, reproduction and limits](deliverables/reports/AMAZON_REFUNDS_FAILURES.md). Production billing remains disabled; no app or IAP submission/publication occurred.


Empty-list and in-flight Fire checks now pass. Superseded verification results cannot restore a cleared entitlement after an empty store response or changed user. The same-user empty-list race and SDK cancellation race use real SDK callbacks and held real Amazon Cloud Sandbox responses. See [execution, restoration and remaining gates](deliverables/reports/AMAZON_EMPTY_INFLIGHT.md). Production billing stays disabled; nothing submitted or published to Amazon.


Purchase-update pagination and callback-order checks passed on the Fire. Three real SDK pages (10/10/2 receipts), held continuation pages and a duplicate-page replay are verified. An older active SDK callback reinstating access after a newer empty response was reproduced and fixed using request-ID correlation and operation generations. See [the executed report](deliverables/reports/AMAZON_PAGINATION_ORDERING.md) for regressions, artifacts and remaining gates. Amazon draft updated and verified; conditional submission remains blocked by unfinished commercial release requirements.


Fire restore-recovery checks passed. SDK page errors remain visible through metadata reload, and a missing restore-page callback now releases busy state after 30 seconds so the user can retry. Second/final-page failures, late callbacks and full-history recovery after an isolated process stop passed with genuine App Tester responses. See [the recovery report](deliverables/reports/AMAZON_RESTORE_RECOVERY.md). Production release requirements remain open; nothing submitted or published.


First restore-callback loss and actual Fire reboot recovery now pass. The visible Restore button becomes usable after callback timeout and its retry recovers the complete history. A normal reboot preserves a flushed signed cache, which is revalidated against the SDK user before an explicit full restore. See [the boot recovery report](deliverables/reports/AMAZON_BOOT_RECOVERY.md). Existing production billing logic passed unchanged; test-only reboot orchestration and foreground-specific UI checks were added. Amazon draft saved and verified; commercial release requirements remain open.


Product/user callback loss now recovers on the Fire: independent metadata deadlines release busy state, reject late replies and let Restore retry metadata and signed purchase history. Twenty-nine qualified native invocations passed; a separate intermittent reboot regression failure and its successful diagnostic repeat are retained. See [the metadata callback report](deliverables/reports/AMAZON_METADATA_CALLBACKS.md). Amazon draft saved and verified; production release gates remain open.


Five real Fire reboots now cover three ordinary cold restores and two intentionally late page replies, including visible Restore recovery. Twenty-one native invocations passed. The original intermittent failure did not recur naturally; its cause remains unproven and production deadlines are unchanged. See [the cold restore investigation](deliverables/reports/AMAZON_COLD_RESTORE.md). Amazon test draft updated and verified; release requirements remain open.




Restore recovery now has a tested production fix: one missing SDK history callback automatically restarts the complete history once. Repeated loss ends with a usable error and Restore action. The red regression, natural cold deadline crossing, test-injector correction and final 49 qualified passing native invocations are documented in [the bounded recovery report](deliverables/reports/AMAZON_BOUNDED_RESTORE.md). Six cold profiles pass. A separate initial startup-readiness timeout remains preserved and unresolved; Amazon draft verified. Commercial release requirements remain open.


Initial SDK metadata now gets one bounded automatic retry before the existing error/Restore fallback. A new genuine-SDK regression fails on the old client and passes on the correction; 61 qualified native invocations and three fixed-build cold reboot profiles pass. See [startup readiness recovery](deliverables/reports/AMAZON_STARTUP_READINESS.md). The exact sparse historical event remains unattributed; broader device/provider and commercial release requirements remain open. Test environment restored, Amazon draft verified, no submission occurred.
