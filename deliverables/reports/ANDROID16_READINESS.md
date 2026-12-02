# Android 16 runtime validation — 2 December 2026

> **Current status — 2 December 2026:** App **Submitted**; commercial Premium IAP **Approved**. The owner authorized submission and separately confirmed the export declaration. Earlier hold/unsubmitted statements below are historical. Production purchase/restore and Amazon-distributed signing remain unverified. See [submission record and remaining work](AMAZON_SUBMISSION.md).

**The emulator boot blocker is resolved. The commercial release remains BLOCKED; app and IAP stay unsubmitted.** [Exact artifacts, results and source fingerprints](../android16-runtime/20261202/EVIDENCE.json).

## Implemented and reproduced

After the owner-approved Windows restart, WHPX reports installed and usable and the Android 16 AOSP x86_64 emulator boots successfully. The guest reports API 36 / Android 16 / ranchu. The first accelerated cold boot completed in 216 seconds. This supersedes the earlier software-emulator failure; it does not establish physical Alexa-device compatibility. Private BIOS/Windows diagnostic logs remain local.

A real POST_NOTIFICATIONS denial followed by a grant reproduced a stale warning. Enabling reminders now clears the old denial before rescheduling; a fresh scheduling failure can still set the warning. The native regression uses the actual Android permission controller and verifies that microphone permission stays denied.

The employer form's Save control was partly covered by the real IME. Merely setting `decorFitsSystemWindows=false` in Compose 1.7.6 was insufficient: the focused floating window began 48 pixels below the screen origin and extended past the display. Compose BOM 2025.05.01 (UI/Foundation 1.8.2, Material3 1.3.2) together with that dialog property gives the dialog a correctly positioned window and usable insets. The same geometric assertion then passes; the before/after full-screen PNGs are retained. No fixed keyboard-height padding or weakened visibility assertion was added.

A subsequent combined run reproduced an actual dashboard crash while employer records changed: employer selection used one state version while Scaffold subcomposition read a newer delegated state. The root now captures one `AppState` value per composition so selection and page content share it. A focused native case replaces employer records 24 times through the live app model database while Dashboard remains visible. That stress case passes on both the old and fixed APKs, so it is not presented as a deterministic red/green reproduction. The original fatal combined-run trace is retained; the corrected complete run and separate layout repeat pass with the snapshot fix. An initial separate-Room-instance harness timeout is excluded from defect evidence.

The dependency update also surfaced four configuration-read lint errors. Speech controls and the native time-picker configuration now observe `LocalConfiguration`; the localized accessibility fixture does likewise. This keeps those reads attached to Compose configuration updates.

Source references: [AndroidX 1.7.6 source archive](https://dl.google.com/dl/android/maven2/androidx/compose/ui/ui-android/1.7.6/ui-android-1.7.6-sources.jar), [AndroidX 1.8.2 source archive](https://dl.google.com/dl/android/maven2/androidx/compose/ui/ui-android/1.8.2/ui-android-1.8.2-sources.jar), [Compose inset handling](https://developer.android.com/develop/ui/compose/system/insets-ui), [Windows emulator acceleration](https://developer.android.com/studio/run/emulator-acceleration).

## Final verification

- Android 16: **33 passed**, zero failures/errors/skips (32 combined cases plus the separate real notification denial/grant case).
- Physical Fire KFTRWI/API 28: **25 passed**, zero failures/errors/skips. Primary APK hash, SDK routing and reverse mappings are preserved; isolated packages are removed.
- The two emulator layout/rotation cases passed again in a separate run after the combined run: 12 more financial compositions and the unsaved advanced form. These are repeat executions, not two additional unique test cases.
- Actual Amazon SDK 3.0.9 + official App Tester on Fire, with target SDK 36: **3 passed**, zero failures/errors/skips: signed active restore, genuine three-page receipt pagination/duplicate replay, and complete-history recovery without withholding callbacks. Test user, response configuration, SDK routing, original fixture and reverse mapping are restored. These are sandbox restores; no production paid purchase/restore is inferred.
- Fresh app JVM: **31 passed**. The unchanged core's 153 passing results were reused by Gradle in the preceding run, not re-executed. Python: **36 passed**; backend: **29 passed**; live HTTPS rejection checks: **4 passed**.
- Final lint: **zero errors, 145 warnings, one information finding**. Existing warnings and device-credential limitations remain visible.
- Final source snapshot: **b878b2420675f90d8b16cc45ed0372198531b3e1**. APKs were built from the working tree before that commit; normalized source fingerprints match the committed tree. Their embedded build baseline may still identify 7aebff0. Exact APK hashes and source fingerprints are archived.

Native coverage includes full-app Help/Home Back dispatch, real edge gestures, system-bar bounds, IME/Save geometry, first Back hiding the keyboard and second Back canceling the unsaved form, actual document-picker cancellation, permission denial/grant, deletion Cancel/Confirm/relaunch, reminders, encrypted backup, financial persistence, payslip entry/correction/revisions, migrations, keyboard and platform accessibility nodes, and unavailable speech-service fallback. AOSP has no supported recognition service in this fixture; successful recognition or provider network privacy is not inferred from the fallback.

The 200% text matrix covers English GB, German and Arabic, phone/tablet sizes and both actual device rotations (12 financial compositions), plus unsaved advanced-form retention across rotation. API 36 may ignore app orientation restrictions on larger screens, so the fixture rotates the emulator itself. Display overrides and rotation settings are restored by the fixture. Synthetic Premium state is used only inside the emulator's advanced-layout fixture with billing unconfigured; it is not a receipt, persisted purchase or store entitlement test.

Native accessibility cache delivery can trail Compose state changes. Tests now wait for the expected current label/checked state before asserting one unique platform node. Keyboard tests wait for native focus/input readiness and idle events before injecting real key events. Original failed runs remain archived, rather than being relabeled as successes. A Back swipe while the IME is open starts in the unobscured app area, above the keyboard. Android-16-only cases skip other targets without touching their records; display overrides remain restricted to debug emulator installations.

QA uses only the `.sandbox` app and a resource-only configuration with no billing assets. The fixture asserts billing is unconfigured. The primary Fire app is never cleared or uninstalled. Before/after checks record its exact APK hash, SDK routing and ADB reverse mappings, and isolated Fire packages are removed after capture.

## Build, screenshots and draft

Compile/target SDK are now 36; min SDK remains 26 and version remains 0.4.4 (8). The temporary API-36 opt-in/commercial guard has been removed following scoped runtime validation. Production billing still requires the approved explicit SKU, verifier URL, signing route and pinned public-key assets. Upgrading the platform target does not establish live purchase readiness.

The changed dialogs and large-text compositions have fresh native QA captures. The eight normal store screenshot journeys contain no form dialog; their existing 192 compositions / 24 locales pass provenance, dimensions, listing-bound and icon checks. No English UI was substituted into localized screenshots. Final language/editorial approval remains open.

The production [unsigned candidate](../android16-runtime/20261202/shiftrovia-0.4.4-android16-amazon-upload-unsigned.apk) SHA-256 is `47d1e59568220cdf94947210d804840978aabd2d9762d6eb14135fb34d007f96`. Approved SKU/HTTPS URL/public-key pins, release package/debug/test guards and sandbox isolation pass. ZIP alignment and all eight bundled native libraries' PT_LOAD alignment values meet 16 KiB checks; runtime on an actual 16 KiB-page device remains untested. AndroidX adds an app-specific signature receiver permission (protection level 2); it is not a new runtime permission. Amazon's viewer lists the same four application/system permissions.

Amazon retained the replacement after reload and parsed com.shiftrovia.app, 0.4.4 (8), min 26 / target 36. Its authenticated download matches the candidate byte for byte. The API warning disappeared. The exact 12 previous Fire model codes remain selected, with zero Fire TV/Automotive. The six newer Alexa entries remain disabled/unselected under the retained draft setup; their other eligibility rules and physical coverage are not certified here. The console labels ATTQWI as Alexa Tablet 11 / Amazon Kids Tablet 11; this is console metadata, not a physical-device identification.

The release track explicitly reads **Not Submitted**. The GBP 4.99 entitlement still reads **Ready to Submit**, Last Submitted N/A. DRM Applied remains No, export compliance remains unchecked, and no publishing schedule was set. No submission, price change or new tester registration occurred.

A supported DOM fill/blur entered 1,231 reviewer-instruction characters, and native key/Tab and Back-to-Tracks navigation were also tried. Returning through View still shows 0/4000. The [prepared instructions](../android16-runtime/20261202/reviewer-instructions-prepared.txt) are retained. Their persistence remains incomplete; no export acceptance or submission was used to force saving. [Draft verification record](../android16-runtime/20261202/amazon-draft.json).

## Remaining release gates

- Authentic paid production receipt/purchase/restore validation still requires a submitted/live IAP. The owner explicitly keeps that item unsubmitted; no IAP-only exception is assumed.
- The uploaded unsigned APK is an Amazon-managed signing input. Amazon distribution/DRM signature verification requires the actual distributed artifact; a draft download is not that artifact.
- Export attestation, publisher/controller/privacy and retention approval, competent language/financial-terminology review, intended hardware coverage and remaining real screen-reader listening/provider checks remain explicit release gates. See [owner actions and checklist](RELEASE_BLOCKERS.md).
- No app/IAP submission, publishing schedule, live purchase, account registration or legal declaration is performed by this validation.

## Reproduce the isolated checks

With JDK 17, SDK 36 and build tools installed, build the resource-only sandbox:

```powershell
./gradlew.bat :app:assembleSandbox :app:assembleSandboxAndroidTest :app:testDebugUnitTest :app:lintDebug -PbillingSandboxTests=true '-PbillingSandboxDir=<resource-only QA directory>' --no-configuration-cache
```

The QA directory contains the sandbox network-security XML and public test CA under `res/`, with no `assets/`. Start the API 36 AOSP emulator with WHPX, gestural navigation enabled and `show_ime_with_hard_keyboard=1`. Install only the isolated app/test APKs and use `adb -s <device>` for every operation. Reset POST_NOTIFICATIONS permission and its user flags only for `.sandbox` before the denial/grant case. Run the Android16RuntimeTest class only on that API 36 sandbox emulator, and AccessibilityLayoutTest only on the disposable debug emulator. Use a unique validated `captureRunId` to distinguish new images. Never run destructive fixture tests against a user's primary installation.

Earlier preparation and API-28-only evidence remains unchanged under [platform-validation/20261202](../platform-validation/20261202/EVIDENCE.json).
