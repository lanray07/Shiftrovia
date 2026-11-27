# Shiftrovia 0.1.0 — delivery and release readiness

Date: 27 November 2026. **Overall release status: BLOCKED.** This is a compiled native development implementation focused on payslip comparison. The complete master brief is not finished and the application is not approved for store submission.

## Verified delivery

| Item | Status | Evidence |
|---|---|---|
| Native Android source | PASS | `app/`, `core/`, Gradle wrapper and exported Room schema; compilation succeeded. |
| Debug APK build | PASS | `android/debug/Shiftrovia-0.1.0-debug.apk`; installation/runtime not verified. |
| Release APK packaging | PASS | `android/release/Shiftrovia-0.1.0-release-unsigned.apk`; unsigned, not a distributable signed release. |
| Instrumentation APK build | PASS | `android/tests/Shiftrovia-0.1.0-androidTest.apk`; execution has not passed. |
| Calculation tests | PASS | 59 payroll/time/comparison tests and 7 planning tests. |
| Financial snapshot tests | PASS | 6 JVM tests covering exact decimal-string persistence, nullable figures, comparison rows, immutable snapshots and CSV escaping. |
| Currency display tests | PASS | 6 JVM tests cover KWD three-decimal display, JPY whole amounts, German separators, signed differences, unknown values and precise hourly rates. |
| Android lint | PASS | No errors; 67 warnings in the initial full verification report. Warnings remain for translation typography/typos, pinned dependency versions, future bundle locale delivery, icon-resource configuration and an optional KTX suggestion. See copied lint report. |
| Resource structure | PASS | 177 strings in each of 25 resource configurations; zero missing keys, duplicate entries, empty strings or placeholder failures. |
| Debug APK signature | PASS | Android apksigner verified a debug v2 signature. This is not a publisher release signature. |
| Unsigned release ZIP alignment | PASS | Android zipalign checked 16 KB native-library packaging alignment. This is not a device compatibility test. |
| APK permission inspection | PASS | Requested microphone and app-private dynamic receiver permission; no INTERNET, location or storage-wide permission in inspected APKs. |
| Original assets | PASS | SVG master icon, 512/1024 PNG icons, native adaptive/monochrome assets and generated onboarding worker illustration exist. Full promotional asset suite remains unfinished. |

The final artifact sizes and SHA-256 values are recorded in `DELIVERABLES_MANIFEST.csv`. Core and snapshot HTML/JUnit reports are under `payroll-validation/`. Final build logs are under `android/build-logs/`.

## Final-report requirement matrix

1. **Implemented features — PASS for compilation only:** adaptive Compose navigation; employer creation/edit/archive; shift create/edit/duplicate/delete; month calendar; explicit scheduled/completed work; persisted timer/break records and confirmation into a shift; deterministic hourly, overtime and allowance calculations; payslip input; component/hour/gross comparison; review findings; immutable revisions; encrypted attachment import/preview; comparison PDF/CSV generation; local payroll enquiry draft; language selection, draft translations, light/dark themes and voice-provider navigation. Full native journeys are **NOT TESTED**.
2. **Source location — PASS:** project root `D:/App Projects/Shiftrovia`; source is in `app/src` and `core/src`. Setup is in `README.md`; architecture is in `reports/ARCHITECTURE.md`.
3. **Debug APK — PASS:** `D:/App Projects/Shiftrovia/deliverables/android/debug/Shiftrovia-0.1.0-debug.apk`.
4. **Release artifact — PASS for unsigned packaging:** `D:/App Projects/Shiftrovia/deliverables/android/release/Shiftrovia-0.1.0-release-unsigned.apk`. Publisher signing is **BLOCKED** until an authorised release identity/key is provided and the release gates pass.
5. **Build commands — PASS:** `gradlew.bat :app:assembleDebug :app:assembleRelease :app:assembleDebugAndroidTest :app:testDebugUnitTest :core:test :app:lintDebug --console=plain`. An offline incremental verification used the same task set with `--offline`. See logs for exact execution and timing.
6. **Automated JVM tests — PASS:** 78 executed, zero failures/errors/skips. Device instrumentation is **BLOCKED**, not passed.
7. **Fire configurations — NOT TESTED:** no physical Fire tablet was connected; no Fire model is certified. Minimum SDK is 26; build/target SDK is 35. No mandatory Google Play Services dependency exists.
8. **Working-hours validation — PASS:** paid/unpaid and overlapping breaks, overnight/boundary work, minute precision, DST forward/backward elapsed and contractual modes tested in the pure engine. Timer process-restart behaviour is **NOT TESTED** on Android.
9. **Overtime validation — PASS:** manual overtime, daily/weekly/period threshold priority, prior-week context and duplicate-rule prevention tested. Native rule-editing journeys are **NOT TESTED**.
10. **Allowance validation — PASS:** fixed, hourly/time-window and percentage calculations, overtime exclusion, known allowance preservation with missing base rate and boundary allocation tested. The UI exposes fixed and percentage entries; advanced rule editing remains limited.
11. **Payslip comparison — PASS at engine/snapshot level:** £2,508 versus £2,438 yields a £70 review difference; gross never substitutes net; unknown fields remain unknown; wrong scope blocks comparison; offsetting component and hours differences still require review; saved snapshots round-trip exactly. End-to-end native entry/correction/export is **NOT TESTED**.
12. **OCR — NOT TESTED:** not implemented. Manual entry is implemented; no OCR-derived figure is silently confirmed.
13. **Voice — NOT TESTED:** provider availability checks, consent, exact navigation phrases, optional TTS and touch fallback are implemented. No device/locale speech-recognition or TTS combination is certified. No date-changing or financial-editing voice command is supported.
14. **Localisation — PASS for structural coverage only:** resources cover English GB/US/AU; French FR/CA; Spanish ES/Latin America; German; Italian; Portuguese BR/PT; Dutch; Polish; Swedish; Arabic; Hindi; Japanese; Korean; Indonesian; Turkish; Simplified and Traditional Chinese. Shared-language regional resources and machine translations require editorial adaptation. Professional terminology, RTL interaction, screen readers, long text and device layout are **NOT TESTED**. Non-English UI is labelled as a preview.
15. **Store screenshots — BLOCKED:** zero actual app screenshots exist for every locale. The emulator never reached a usable runtime. No generated artwork is represented as an app screenshot; the requested eight-per-approved-listing-locale package remains outstanding.
16. **Amazon purchasing — NOT TESTED:** SDK integration, entitlement validation and restore are not implemented. No real purchase is simulated. Product registration, supported receipt-validation configuration and sandbox/Fire testing remain dependencies. Price, SKU and tier limits remain provisional.
17. **AI — NOT TESTED:** a neutral local enquiry template is implemented and compiles, but its native interaction has not been executed. No remote AI, automatic employer contact, OCR model or AI calculation exists. Broader schedule-assistance features remain absent.
18. **Privacy/security — NOT TESTED for release certification:** the permission inventory and decimal serialization are verified; encryption/SAF/deletion/backup/device testing remains outstanding. Room is not separately encrypted. See `reports/PRIVACY_SECURITY.md` and the unpublished policy draft.
19. **Remaining blockers — BLOCKED:** a usable Android test runtime, physical Fire devices, approved release signing, reviewed launch locales/assets and verified Amazon commercial configuration are needed for release. The emulator's hardware-accelerated launch reported no hypervisor driver, and subsequent software-mode attempts exited before boot. No OS/hypervisor configuration was changed.
20. **Release readiness — BLOCKED:** never submitted or published. Internal product work listed below is also unfinished; external dependencies are not the sole cause of incomplete scope.

## Internal product work still outstanding

**NOT TESTED:** persistent rotating-pattern builder and annual-leave screens (only pure primitives are tested); job profiles and salary/fixed-shift arrangements; richer break/rate/allowance editors; configurable employer pay frequencies and dashboard period selection; native date/time pickers; reminders/notifications; professional shift timesheets/ICS; backup/restore and app lock; broader local assistance; approved monetisation; complete illustrations and promotional graphics; reviewed localised store metadata; store captures; accessibility, performance and physical-device testing.

Current limitations also include first-page-only PDF preview, no attachment OCR, no currency conversion, no jurisdiction-specific tax calculations, no employer payroll integration and no verified trademark or commercial demand. Advanced rules exist in the calculation model but are not all configurable in the native UI. The comparison export is not a full shift-timesheet exporter.

## Precise next release steps

1. Use a working Android emulator or isolated test device. Install the debug and instrumentation APKs, then run instrumentation. **The UI fixture deletes the target app's records; use only an isolated QA installation/device.**
2. Exercise empty onboarding through employer, completed shift, payslip, saved comparison, correction, attachment and export. Verify the £70 fixture and preservation of previous revisions.
3. Test actual supported Fire tablets in portrait/landscape, offline mode, restart, permission denial, unavailable voice providers and large-text/RTL configurations. Record exact device/OS/locale results.
4. Finish the internal product work above and review all launch translations. Capture the actual translated UI and produce the approved store asset package.
5. Integrate Amazon purchasing after confirming product, receipt verification and marketplace setup; test success, failure, cancellation, duplicate callbacks and restore in Amazon's supported environment.
6. Review publisher identity, trademark, privacy/support notices, dependency updates and signing. Rebuild and retest, sign with the approved release key and reverify. Obtain explicit approval before any external submission.
