# Amazon draft ingestion — 29 November 2026

> **Current status — 2 December 2026:** App **Submitted**; commercial Premium IAP **Approved**. The owner authorized submission and separately confirmed the export declaration. Earlier hold/unsubmitted statements below are historical. Production purchase/restore and Amazon-distributed signing remain unverified. See [submission record and remaining work](AMAZON_SUBMISSION.md).

Latest checkpoint — 2 December 2026: [Android 16 runtime validation](ANDROID16_READINESS.md). WHPX boots API 36; notification, dialog/IME and dashboard snapshot defects are fixed. 33 Android 16 and 25 Fire checks pass, with 3 fresh authentic SDK sandbox restore checks and a clean layout repeat. Compile/target SDK are now 36 (min 26). The saved Amazon download matches the candidate and its API warning is gone. App and IAP remain unsubmitted. Earlier checkpoints below are historical.

Latest checkpoint: [release blocker fixes and owner actions](RELEASE_BLOCKERS.md). The deletion fix and candidate replacement status supersede the earlier binary/source checkpoint below. App and IAP remain unsubmitted.

**Draft upload complete; release BLOCKED. App and IAP remain unsubmitted.** The owner explicitly declined IAP-only submission for testing. No purchase, tester/certificate registration, export attestation or submission occurred. [Recorded evidence](../amazon-draft-upload/20261129/EVIDENCE.json).

## Saved and verified

- Amazon accepted the unsigned production candidate; reloading retained APK1. Its manifest reports com.shiftrovia.app, 0.4.4 (8), min SDK 26 and target SDK 35.
- All 12 offered paid-item locales have saved titles/descriptions and both original icons: 24 retained previews, reread after reload at 512×512 and 114×114. Exact text matches the [localized source](../store-metadata/amazon-premium-iap/premium-iap.json). Preview dimensions were checked; remote icon bytes were not all downloaded or hash-verified. Translations remain AI editorial, awaiting language approval.
- The approved GBP 4.99 one-time SKU remains Ready to Submit. That badge establishes draft form completeness, not a live product.
- Four fresh HTTPS rejection checks passed: invalid receipt 403, malformed JSON 400, wrong media 415 and oversized request 413. Readiness matches production. No valid paid receipt was tested. [Results](../amazon-draft-upload/20261129/https.json).

## Signing evidence and limits

The console's account distribution SHA-256 is `8e35b165d5a1dc14c10820cee25ed2c24e9c543ceb2f059b9f5bc93baa672297`; [public certificate record](../../production/amazon-distribution-certificate.json). It is separate from receipt-verifier SPKI pins and any test signing identity.

The console download is byte-identical to the unsigned upload (SHA-256 `6839ae15b0d414ebc17077c5f34a9aa484aa4080b041f810f5e68de0aa0f3410`, 11,102,440 bytes). ZIP alignment passes. apksigner reports Missing META-INF/MANIFEST.MF, expected for this original unsigned file. This download is not an Amazon-resigned distribution artifact and cannot complete distribution-signature validation. Console DRM Applied is No. The primary Fire installation/data were not changed.

## Open checklist

- [x] Owner verification resolved the earlier console challenge.
- [x] Candidate uploaded, parsed and retained after reload.
- [x] All 12 IAP locales and 24 icon previews saved and reread.
- [x] Distribution certificate fingerprint recorded; original download identified correctly.
- [x] Fresh live HTTPS rejection checks pass.
- [ ] Production purchase/restore: blocked by the intentionally unsubmitted IAP. Amazon [DevTest prerequisites](https://developer.amazon.com/docs/app-testing/get-started-appstore-devtest-iap) require submitted/live IAP items. Owner chose to keep both app and IAP unsubmitted; no further exception is assumed.
- [ ] Appropriate DevTest certificate/tester registration and authentic production-service callbacks/paid receipt/failure flows.
- [ ] Actual Amazon-distributed signed binary validation; the original download does not satisfy this gate.
- [ ] Target API/device review. The console selected 12 of 40 Fire tablets, no Fire TV/Automotive devices, and warned that minimum target API requirements exclude devices. Six displayed disabled codes were ATROUWI, ATROWI, ATSPUWI, ATTQUWI, ATSPWI and ATTQWI. No compatibility expansion or target change was inferred from this warning.
- [ ] Owner export-compliance declaration remains unchecked.
- [ ] Reviewer testing instructions persistence. Text was entered but empty after reload; the [prepared copy](../amazon-draft-upload/20261129/reviewer-instructions-prepared.txt) is retained locally. No submission was used to force saving.
- [ ] Final launch-language, publisher/privacy, accessibility and device reviews from the master checklist.

No application code changed in this checkpoint. Earlier JVM, Python, backend and Fire test suites remain historical results. The new checks cover metadata limits, original icon dimensions/mode, public certificate encoding, downloaded APK identity/alignment and deployed verifier rejection behavior. Production purchase/restore and Amazon distribution signing remain unverified. No app or IAP may be submitted under the current owner instruction.
