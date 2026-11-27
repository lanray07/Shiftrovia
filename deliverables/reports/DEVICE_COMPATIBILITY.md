# Device and voice capability report

**No physical Fire tablet or Android device is verified.** Building an APK does not establish device compatibility.

| Configuration | Status | Result |
|---|---|---|
| Android build toolchain | PASS | JDK 17, Gradle 8.13, AGP 8.9.2, compile/target SDK 35, minimum SDK 26; debug/release/test APKs compiled. |
| APK install/launch | NOT TESTED | No usable runtime or connected physical device. |
| Physical Fire tablets, all models | NOT TESTED | No hardware available; none certified. |
| General Android phone/tablet | NOT TESTED | Native code built; device, orientation and lifecycle checks outstanding. |
| API 30 x86_64 emulator with hardware acceleration | FAIL | Emulator reported that the hypervisor driver was not installed. |
| API 30 x86_64 software attempts | FAIL | Emulator 37.2.13 and 35.5.10 attempts exited before a usable boot, including alternate graphics modes. Logs retained. |
| Runtime test execution | BLOCKED | Requires a booted emulator or isolated physical QA device. Instrumentation APK compiles but was not executed. |
| Actual UI screenshots | BLOCKED | No valid native runtime capture exists. |
| Amazon distribution to general Android devices | BLOCKED | Amazon discontinued that Appstore distribution route in 2025; separate distribution validation is required. See product research. |

SDK 26 means Android 8.0 or later at the API level. This is a build target, not a promise for every device or Fire OS generation. Older Fire devices below that API are excluded. No mandatory Google Play Services, Play Billing, background GPS or remote API is used.

## Voice

All proposed device/locale speech combinations have status **NOT TESTED**. No recognition language, accent, offline speech capability or installed TTS voice is certified.

The implementation checks for an installed recognition service and recognition activity. The user reviews provider handling before launching recognition. Only exact localised navigation phrases are accepted; unmatched, cancelled or unavailable recognition leads to touch fallback. It does not parse shift dates, mutate pay data or contact an employer. The installed recognition provider may use its own network service even though the Shiftrovia APK has no network permission.

English, French, Spanish, German and Arabic have explicit navigation phrase dictionaries. Other draft language resources use generated localised navigation labels. Presence of a dictionary is not evidence that a device's speech service supports that language. TTS feedback is optional, checks provider language availability and reports failure through the fallback UI. No microphone/permission-denial or TTS outcome has been verified on a device.

## Required physical test matrix

Record actual model, Fire OS/Android version, API, ABI, RAM, screen dimensions/density, orientation, locale, font scaling, recognizer provider and TTS engine. Test onboarding; saved employer/shift; overtime/break/DST cases; payslip correction/history; encrypted file import/preview; exports; timer restart; offline mode; denied/unavailable voice; RTL; TalkBack or available accessibility service; and Amazon purchasing after integration. Do not substitute emulator results for physical Fire checks.
