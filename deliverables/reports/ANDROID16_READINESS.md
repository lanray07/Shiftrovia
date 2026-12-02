# Android 16 preparation and native UI validation — 2 December 2026

**Scoped preparation passes; Android 16 runtime compatibility remains BLOCKED. App and IAP remain unsubmitted.** [Evidence and exact tested APKs](../platform-validation/20261202/EVIDENCE.json).

## Completed

Installed the official Android SDK 36 platform (revision 2), build tools 36.0.0, emulator 37.3.10.0 and the default x86_64 API 36 image (revision 2). The existing AGP 8.9.2 meets the minimum stated in [Android's SDK 36 setup guidance](https://developer.android.com/about/versions/16/setup-sdk). No Windows driver or OS feature was changed.

Added the explicit `-Papi36Candidate=true` development option. It compiles and targets API 36. Default builds and the production upload still compile/target API 35 with min SDK 26. Commercial API 36 activation is rejected at Gradle configuration time until Android 16 runtime validation is complete; the actual failure message and BUILD FAILED result are archived. This keeps a validation build from silently enabling untested commercial device support.

A native back-dispatcher test reproduced Help leaving the activity STARTED (backgrounded) instead of returning to More. The root now uses AndroidX BackHandler to close setup/help/planning/comparison detail or return a secondary tab to Home. The existing dialog dismissal mechanisms remain. The same test now passes, preserving the employer and keeping the activity resumed. This checks the Activity dispatcher; an Android 16 predictive gesture was not executed.

The complete deletion UI fixture passed: Cancel retains the employer; Confirm removes it; relaunch still shows the empty state. Combined with the earlier vault/proof/alarm deletion regression, this closes the previously untested confirmation/cancel wiring for the scoped Fire journey. It is not legal/OEM deletion certification.

## Tests and limits

- 20 native cases passed, zero failures/errors/skips: two new full-app UI cases plus deletion cleanup, backup, reminder, persistence and six keyboard/accessibility cases.
- The QA APK is com.shiftrovia.app.sandbox, compile SDK 36 / target SDK 36 / min SDK 26. It ran on the connected KFTRWI **Android API 28**, not on Android 16. Its resource-only configuration contains no billing assets, and the test checks billing is unconfigured before opening Settings.
- 31 app JVM tests passed under the API 36 configuration; 36 Python tests passed. Core/backend results from earlier checkpoints are not presented as fresh runs.
- Lint: zero errors, 145 warnings, one informational finding. Device-credential APIs produce existing deprecation warnings; success with real credentials remains unverified.
- Primary APK, store routing and reverse mappings were preserved; isolated packages were removed. No App Tester fixture, production account lookup, purchase/restore, public draft declaration or OS feature was changed by these tests.
- No visible text/layout/poster journey changed, so localized screenshots were not regenerated. Existing language and screenshot review limitations remain.

## Current production draft

The default production candidate built with target SDK 35 / min SDK 26 and passes public key/pin, approved SKU/HTTPS URL, package/debug/test, sandbox-isolation and ZIP alignment checks. The [candidate APK](../platform-validation/20261202/shiftrovia-0.4.4-navigation-fix-amazon-upload-unsigned.apk) SHA-256 is `0e650545dd171898b95f22d9832180d49057a8faa752d76cee93b95f40f9aff2`.

Amazon retained the replacement after reload and parsed com.shiftrovia.app, 0.4.4 (8), min 26 / target 35. The authenticated draft download matches the local candidate byte for byte. It is still the original unsigned upload, not Amazon distribution-signature evidence. Existing device selections remain 12 Fire tablets, zero Fire TV/Automotive, with the API warning still visible. DRM Applied remains No. Export compliance remains unchecked and the reviewer instruction field remains empty (the previously prepared local copy is retained). No app/IAP submission, price change, tester registration or purchase occurred.

## Emulator result and owner action

The acceleration probe reports no usable hypervisor. The current emulator rejects `-accel off` unless `ANDROID_I_WANT_MY_TCG=yes` is explicitly set for developer testing. With that process-local setting it entered QEMU initialization but never exposed an ADB device. A subsequent run requesting Vulkan disabled ended with Windows status `0xC0000005` (-1073741819) before Android boot. This does not identify the underlying native crash cause, prove that graphics was its cause, or establish that the app ran on Android 16. All task emulator processes are stopped. Raw host logs stay ignored/local; sanitized relevant diagnostics are archived.

After this delivery, the owner can enable **Windows Hypervisor Platform**, ensure firmware virtualization is available/enabled, and restart Windows when convenient; then the emulator can be retried. Alternatively provide an Android 16 test device/environment. Android recommends WHPX on Windows and is retiring AEHD at the end of 2026; no security protections were disabled to install a legacy driver. [Official acceleration requirements and setup](https://developer.android.com/studio/run/emulator-acceleration).

## Remaining engineering sequence

1. Obtain a working Android 16 runtime and repeat actual back/gesture, system-bar/keyboard insets, resizing/orientation/large-text, picker/backup, notification permission and voice-fallback checks.
2. Repeat old-Fire regressions, validate the intended device set and then explicitly promote an API 36 production configuration. The current commercial guard must remain until those results exist.
3. Verify the parsed Amazon candidate/device selections and regenerate screenshots only for affected visible journeys.
4. Keep production paid receipt/restore and Amazon-distributed signing separate. The live-IAP prerequisite is intentionally unmet while the owner keeps the IAP unsubmitted. Export compliance, publisher/privacy and language review remain open.

Reproduce the noncommercial candidate with JDK 17 and SDK 36 installed:

```powershell
./gradlew.bat :app:assembleSandbox :app:assembleSandboxAndroidTest :app:testDebugUnitTest :app:lintDebug -Papi36Candidate=true -PbillingSandboxTests=true '-PbillingSandboxDir=<local resource-only QA directory>' --no-configuration-cache
```

The local QA directory contains the existing sandbox network-security resources and public test CA under res/, with **no assets/**. Never run destructive fixture tests against the primary package. Use the archived QA APKs only for the isolated package; they are not store upload candidates.
