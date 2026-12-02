# Remaining release blockers — 2 December 2026

> **Current status — 2 December 2026:** App **Submitted**; commercial Premium IAP **Approved**. The owner authorized submission and separately confirmed the export declaration. Earlier hold/unsubmitted statements below are historical. Production purchase/restore and Amazon-distributed signing remain unverified. See [submission record and remaining work](AMAZON_SUBMISSION.md).

Latest checkpoint — 2 December 2026: [Android 16 runtime validation](ANDROID16_READINESS.md). WHPX boots API 36; notification, dialog/IME and dashboard snapshot defects are fixed. 33 Android 16 and 25 Fire checks pass, with 3 fresh authentic SDK sandbox restore checks and a clean layout repeat. Compile/target SDK are now 36 (min 26). The saved Amazon download matches the candidate and its API warning is gone. App and IAP remain unsubmitted. Earlier checkpoints below are historical.

**BLOCKED. Keep both app and IAP unsubmitted.** The latest owner instruction is unchanged. This checkpoint resolves scoped Android 16 boot, notification and dialog defects; it does not certify production purchases, Amazon distribution signing, legal declarations or all device/language combinations.

## Earlier deletion checkpoint — 29 November 2026

Deletion previously removed local records, encrypted attachments/key and cached receipt proofs but left posted shift/pay reminders visible. A real isolated Fire regression failed after a 15-second wait for notification removal. The fixed path cancels all three posted reminder kinds and reads persisted shift/pay identities inside the database transaction before erasing them, so alarm cleanup does not depend on a UI flow subscriber.

The final native run passed all 12 cases, with no failures/errors/skips: deletion without a UI collector, workload notification handling, encrypted backup and financial persistence. It checks cleared employers/shifts/timer/attachment metadata, encrypted files/key and cached proof, removed shift/pay/workload notifications and no remaining alarms for the isolated package. Reminder preferences remain device settings. This is a model-level deletion test; the complete confirmation/cancel UI and credential/lifecycle matrix remain separate reviews.

App unit tests: 31 executed and passed. Unchanged core: 153 passing results reused by Gradle (UP-TO-DATE). Python: 36 passed. Backend: 29 passed, no skips. Fresh deployed HTTPS rejection checks: four passed, no paid entitlement granted. Lint: zero errors, 145 warnings, one informational finding. Warnings remain visible and are not editorial approval.

Primary Fire APK SHA-256 remains `bae64fd30e8cd80384ba556a9a5fe4627980c8ab4de4a7a4ff7e387680cb43b8`. Only com.shiftrovia.app.sandbox and its instrumentation package were installed, then removed. Store routing and reverse mappings are unchanged; no App Tester fixture, production purchase, user credential or primary app data was modified. Two initial harness preparation failures (minute precision and alarm-dump matching) are excluded from the valid red/green comparison.

No layout, visible text or screenshot journey changed, so screenshots were not regenerated. The existing screenshot and metadata editorial/device limitations remain.

[Raw results, exact tested APKs/source hashes and evidence](../release-blocker-validation/20261129/EVIDENCE.json). [Android 16/device investigation](../release-blocker-validation/20261129/device-review.md).

## Earlier production candidate and Amazon draft — 29 November 2026

The fixed production candidate built successfully and passes package/debug/test, approved SKU/HTTPS URL, public-key/pin, sandbox-isolation and 16 KB ZIP alignment checks. [Unsigned APK](../release-blocker-validation/20261129/shiftrovia-0.4.4-deletion-fix-amazon-upload-unsigned.apk); SHA-256 `ecc051fb4e650b3461aae91b37da1216c58eb5d1781b33d0231e3c4376abd4f9`.

The draft replacement persisted after reload. Amazon parsed com.shiftrovia.app, 0.4.4 (8), min SDK 26, target SDK 35 and the same four declared permissions. The authenticated console download matches the candidate bytes exactly. It remains unsigned; this verifies upload identity, not Amazon distribution signing. DRM Applied remains No. Existing device selections were retained: 12 Fire tablets, zero Fire TV/Automotive. The API warning remains.

A second reviewer-instruction attempt used native paste (1,036 characters) and blur; no autosave confirmation appeared, and reload returned 0/4000. The [prepared copy](../release-blocker-validation/20261129/reviewer-instructions-prepared.txt) is retained, with persistence still marked incomplete. Export compliance is unchecked. No submission, publishing schedule, IAP modification or purchase occurred.

## Requires the owner's action

| Item | Specific action | Current state |
|---|---|---|
| Export compliance | Review the console's full encryption/import/export declaration and personally confirm it when accurate. | Unchecked; no legal declaration accepted. |
| Publisher/privacy | Confirm legal publisher/controller identity and contact, rights/retention process and final Amazon/Cloudflare/provider disclosures against the prepared notice and draft answers. | Support email and GitHub links already supplied; final approval remains open. |
| Launch-language approval | Arrange competent language/financial-terminology review or identify reviewed launch locales. | Structural/automated checks and AI editorial are evidence, not professional approval. |
| Device coverage | Provide access to intended newer hardware when available, or decide on an explicitly limited launch scope after engineering validation. | One KFTRWI/API 28 tested; the console's default 12 selections are not 12 tested models. |
| Future production-store testing | No action requested to change the hold now. If production-service testing is later authorized, first resolve the live-IAP prerequisite, appropriate owner-controlled DevTest signing identity and tester consent/registration. | App and IAP remain unsubmitted by instruction. No new identity or tester permission granted. |

## Engineering work still open

- Production-service purchase/restore, paid receipt, cancellation/refund and authentic failure behavior. Amazon [DevTest prerequisites](https://developer.amazon.com/docs/app-testing/get-started-appstore-devtest-iap) require a submitted/live IAP; these cannot be completed while the paid item remains a draft. App Tester results remain distinct.
- Obtain and verify an authentic Amazon-distributed signed binary against the recorded account fingerprint. The prior console download is the original unsigned upload, not an Amazon-signed artifact.
- Physical newer-Alexa hardware coverage and final launch-device scope remain open. The compile/target SDK 36 migration now has scoped emulator and old-Fire evidence, and the console API warning is gone. Six newer Alexa entries remain disabled/unselected under the retained setup. The console identifies ATTQWI as Alexa Tablet 11 / Amazon Kids Tablet 11; physical model/firmware validation is separate. The same 12 Fire selections were preserved, not certified as 12 tested models.
- Complete app-lock credentials/lifecycle, physical API 33+ notification permission/denial, screen-reader listening, voice-provider retention/network and broader layout/device reviews from the master checklist. These are not all tasks for the owner; engineering continues when the relevant test environment is available.
- Persist the prepared reviewer instructions through a supported draft-save path. The fresh 1,231-character DOM/native-key attempt still returns 0/4000 after navigation. The current prepared copy is in android16-runtime/20261202; submission or export acceptance must not be used to force saving.

Submission conditions are not met. Do not click Submit IAP or Submit for Review.
