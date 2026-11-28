# Fire provider network and installed-store boundary — 28 November 2026

Seven isolated native cases passed on the physical Fire KFTRWI / Android 9, with no failures or skips. Eighteen Python checks passed, including four network/status-parser cases. The actual installed application still matches the delivered 0.4.4 debug APK; production application source and configuration are unchanged. New test code and evidence are separate from the earlier full-suite and six-case provider runs.

## Bounded network observation

`tools/measure_provider_network.py` explicitly polls Android netstats and reads its detailed UID history. It exports only aggregate counters for Shiftrovia, IVONA, Pico and the installed Amazon Appstore. It does not export raw network identities, SSIDs, subscriber identifiers, destinations or payloads. Tag-zero UID totals are used; tagged-history sections are excluded to avoid double counting.

| Window | Duration | Recorded RX/TX increase for each of the four UIDs |
|---|---|---|
| Idle control | 20 seconds, plus snapshot overhead | 0 / 0 bytes |
| Native tests | 22.125 seconds including runner overhead | 0 / 0 bytes |
| Post-test observation | 20 seconds, plus snapshot overhead | 0 / 0 bytes |

The test window included the six earlier provider checks, the new installed-store permission check and an explicit unprivileged notification broadcast that Android rejected. Fictional IVONA/Pico/production speech completed with DONE callbacks. No actual microphone recording or private work record was used. The app's microphone AppOps still reported No operations.

Shiftrovia, IVONA and Pico had no UID history in all four snapshots. Appstore history existed but did not increase. Missing histories are explicitly retained in `uid-network.json`; they are not converted into a claim of complete packet visibility. IVONA declares a shared UID, and package enumeration showed com.ivona.tts.oem as its currently installed member. These are OS accounting observations, not proof of no network transmission. They cannot establish causal attribution, service IPC traffic, payload encryption, later uploads, telemetry contents or server retention. No root access, VPN, interception certificate or device privacy-setting change was used.

## Installed Appstore and SDK receiver

PackageManager identified the installed store as `com.amazon.venezia`, version `release-9.2810.1.3.9711.0_2002796410`. Permission `com.amazon.inapp.purchasing.Permission.NOTIFY` is signature-protected and owned by **android.amazon.perm**. The Appstore holds the permission; Shiftrovia does not. Shiftrovia's exported Amazon ResponseReceiver requires that permission.

An explicit broadcast from unprivileged adb shell was rejected by Android's BroadcastQueue with the matching receiver and required permission. The sender's `Broadcast completed: result=0` alone is not used as proof: the retained, narrowly filtered permission-denial line establishes the delivery rejection. This was deliberately an unauthorized sender test, **not an authentic store callback**. It did not bypass the receiver permission or exercise a receipt, purchase or account lookup.

The native regression verifies actual installed package/permission metadata without asking the SDK for customer identifiers. It does not assert that the Appstore defines the permission; the recorded owner is android.amazon.perm. The earlier inactive-billing test still confirms that current unconfigured load/purchase/restore calls do not register the SDK listener.

## What remains blocked or unverified

Authentic SDK callbacks, DRM/store-triggered startup, real-store receipt handling and configured purchase/restore privacy are **not tested**. The delivered app has no approved SKU, Appstore authentication key or verifier public key/endpoint configured. No commercial configuration was enabled, product created, account identifier fetched or transaction attempted. These flows need the approved test product and matching store/verifier configuration, followed by an authorized sandbox run. A signature-permission check does not replace that run.

Provider payloads, destinations, identifiers and retention remain unverified. This device has no compatible Android dictation provider, so it cannot establish recognition-service network behaviour. Offline synthesis capability and the bounded zero deltas do not remove these limits. Publisher/provider disclosure review remains a release gate.

## Amazon draft and release checklist

All 15 description locales now additionally say that speech-provider privacy terms apply when using an offline voice. Existing descriptions and the earlier Fire-availability note were preserved. Each full description was compared after reloading; exact before/after text is in `AMAZON_NETWORK_DESCRIPTION_UPDATES.json`. AI-translated wording still requires professional editorial approval. Privacy remains Saved for review, with its conservative collection categories unchanged. No binary upload, questionnaire submission, release submission or publication occurred.

- [x] Control/test/post-test UID accounting with explicit unavailable-history flags.
- [x] Seven native tests and 18 Python checks; fictional speech only.
- [x] Installed store's permission grant, actual permission owner and protected receiver verified.
- [x] Unprivileged notification rejection observed without bypassing access controls.
- [x] All 15 localized privacy notes saved and verified after reload.
- [ ] Authentic store callbacks/DRM and approved, configured billing sandbox.
- [ ] Provider payloads, delayed traffic beyond the measured window and retention.
- [ ] Final publisher declarations and existing signing/language/accessibility release gates.

## Reproduce and inspect

The existing ProviderPrivacyTest uses an empty host activity; StoreServiceBoundaryTest reads package/permission metadata only. Neither resets the app database. Build and install the instrumentation APK, then run:

```text
python -m unittest discover -s tools -p "test_*.py"
python tools/measure_provider_network.py --adb <path-to-adb> --output <local-evidence-directory>
```

The sampler fails when required accounting sections are unavailable, bucket formats change or counters reset. Its final native-status validator rejects skipped/ignored cases even when JUnit prints OK. That validation was hardened after sampling; the unchanged captured seven-case result was replayed through the final validator. The measurement procedure was unchanged.

`native-privacy-network/20261128/` contains the four snapshots, scoped denial, installed-store JSON, current provider observations, native/build logs, exact test APK, source/package hashes and draft status. The earlier immediate app-UID counter check is historical; this observation adds provider/store UID windows but still does not inspect network payloads or retention. Production source, screenshots and app binaries remain unchanged.
