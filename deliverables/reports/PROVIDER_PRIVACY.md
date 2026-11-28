# Fire speech-provider and SDK privacy verification — 28 November 2026

Six new isolated native checks passed on Fire KFTRWI / Android 9 / API 28, with zero failures or skips. They used the installed 0.4.4 debug application, whose SHA-256 matches the delivered APK (`bae64fd30e8cd80384ba556a9a5fe4627980c8ab4de4a7a4ff7e387680cb43b8`). Production application source remains `f55b5c55aee4906caa68fafedfce25b2eba3c5cb`; only instrumentation tests, metadata and documentation changed. The earlier full-suite native, accessibility and screenshot evidence remains separate.

## Actual observations

| Boundary | Observed result | Practical limit |
|---|---|---|
| Recognition | Zero matching RecognitionService services and zero RECOGNIZE_SPEECH activities; production canRecognize is false. | No successful dictation is claimed on this configuration. The configured Alexa voice-interaction service is a different interface. |
| Recognition request | Only language, language model and maximum-result extras; no URI, ClipData or saved work-record payload. | A compatible installed provider could still process the user's utterance using its own service. |
| Fallback | Production VoiceButton showed its provider/privacy notice, then the unavailable-service and text-fallback dialog; no navigation occurred. | Microphone AppOps reported No operations before and after. No real microphone recording was attempted. |
| IVONA | Package com.ivona.tts.oem version 337310; amy / en-GB voice reports networkRequired=false; fictional utterance received DONE. | Provider declares INTERNET permission. Offline voice metadata and a completion callback are not a network/retention audit or a listening-quality review. |
| Pico | Package com.svox.pico version 1.0; requested Pico instance selected en-GB, reports networkRequired=false and received DONE. No INTERNET permission declared. | Additional reported locales were enumerated, not synthesized or language-reviewed. |
| Production financial speech | SpokenFeedback rejected unsupported zz-ZZ, then accepted fictional English speech, selected a non-network voice and received DONE. | The sample contained no private financial records; actual audio pronunciation was not reviewed. |
| Unconfigured billing | load, purchase and restore left configured, busy and active false and the SDK listener unregistered. Immediate app-UID RX/TX counters stayed at zero. | This short counter interval does not inspect TLS, provider UIDs, store IPC, SDK receiver events or server retention. No store transaction was attempted. |

The 119-sample service monitor observed a binding to Pico during the run. It did not observe an IVONA binding through that dumpsys filter; that negative sample is not treated as proof that IVONA was unused. Provider callbacks and actual voice metadata are retained separately. The TextToSpeech defaultEngine property reports the system default even for the explicitly requested Pico instance, so it is not used to identify that instance.

No app database was opened or erased by these tests, no saved work records were read, no microphone permission was granted, and no system display, accessibility, TTS-default or recognition setting was changed. Original native display size 1200×1920, font scale 1.0, accessibility disabled, empty enabled-service list and null explicit TTS default remained unchanged. Test-only JSON was written to the app's external files directory and copied out.

## Bundled SDK and startup review

The exact Maven artifact is `com.amazon.device:amazon-appstore-sdk:3.0.9`, SHA-256 `a179aaeec903d6a871dec732d94f16c67d12691fd0aa076995bd3943dc79ca09`. The release runtime dependency tree and merged manifest are recorded. The merged release permissions contain INTERNET, RECORD_AUDIO, POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED and the app's signature-level receiver permission. No location, contacts or advertising-ID permission was added. There is no Amazon startup provider; the observed AndroidX startup entries are EmojiCompat, ProcessLifecycle and ProfileInstaller, with Room's local invalidation service.

AmazonBilling's configuration guard returned before listener registration on the actual device. The Amazon store response receiver remains declared and protected by `com.amazon.inapp.purchasing.Permission.NOTIFY`. Static receiver inspection shows that it forwards broadcasts into SDK code. Real authorized store broadcasts, DRM/store startup paths, remote SDK behaviour and configured receipt-verification traffic were not exercised. They remain release gates; the billing guard is not generalized into a claim that no SDK path can ever run. No advertising or analytics SDK is declared in the reviewed dependency tree.

## Amazon draft result

All 15 offered description locales now explicitly say that voice input is not available on every Fire tablet and text input remains available. The complete existing descriptions were preserved, with one localized availability paragraph appended, and compared exactly after a fresh reload. AI-translated notes still require professional editorial approval. The local preview metadata packages contain the same notes. Exact before/after descriptions are in `AMAZON_VOICE_DESCRIPTION_UPDATES.json`.

Privacy remains Saved for review, with the previously disclosed six collection categories retained conservatively. The missing recognizer on one Fire does not justify deleting the voice-data disclosure for other configurations. No additional collection was demonstrated by the scoped inactive-billing checks; no identifiers, analytics or retention assurance is inferred from zero immediate byte counters. Adult audience, completed rating, support/privacy/deletion links and media were preserved. No binary, privacy questionnaire or release was submitted or published.

## Reproduce and inspect

`ProviderPrivacyTest.kt` uses an empty ComponentActivity. Unlike the destructive fictional-fixture suites, it does not reset a database. On an authorized device with the matching debug APK, build `:app:assembleDebugAndroidTest`, install the test APK with `adb install -r -t`, then run:

```text
adb shell am instrument -w -r -e class com.shiftrovia.app.ProviderPrivacyTest com.shiftrovia.app.test/androidx.test.runner.AndroidJUnitRunner
```

Current logs, six JSON observations, SDK inventory, dependency tree, monitor, APK/source hashes and the exact instrumentation APK are under `native-privacy-validation/20261128/`. `EVIDENCE.json` records actual outcomes. Capability-dependent methods can report unavailable initialization/voices or skip on other devices: inspect the JSON and skip counts rather than treating a green suite as universal support. No new full-suite or hosted-CI pass is claimed.

## Remaining gates

- [x] Fire provider inventory, unavailable-recognizer notice/fallback and microphone-operation check.
- [x] IVONA/Pico fictional offline synthesis and production financial-speech success/fallback.
- [x] Current SDK artifact, merged manifest, startup inventory and inactive billing boundary.
- [x] Localized Amazon availability notes saved and verified in all 15 description locales.
- [ ] Provider-specific network payloads, identifiers, telemetry and retention; final publisher declarations.
- [ ] Authorized real-store receiver/DRM behaviour, configured billing sandbox and receipt-verifier operator/retention review.
- [ ] Supported recognition providers, languages, other Fire models and speech/listening quality.
- [ ] Existing signing, professional translation and remaining release acceptance gates.

Reference boundaries: Android's [recognition intent](https://developer.android.com/reference/android/speech/RecognizerIntent), [voice network-requirement API](https://developer.android.com/reference/android/speech/tts/Voice#isNetworkConnectionRequired()), Amazon's [SDK integration guide](https://developer.amazon.com/docs/appstore-sdk/integrate-appstore-sdk), [privacy labels](https://developer.amazon.com/docs/app-submission/appstore-privacy-labels) and [device privacy settings](https://digprjsurvey.amazon.co.uk/csad/help/node/GQFYXZHZB2H629WN?theme=light). Device-wide Amazon OS data practices are distinct from the app-UID measurements; no device-wide settings were changed.


## Subsequent bounded network/store check

Seven native cases and 18 Python checks now pass in the separate run documented in PROVIDER_NETWORK_STORE.md. Explicitly polled provider/store UID history showed no increase in the measured windows, with absent histories preserved. Installed-store permission metadata and an unprivileged broadcast rejection were checked. Authentic store callbacks and provider payloads/retention remain unverified. This supplements rather than relabels the original six-case evidence.
