# Production store validation retry — 29 November 2026

> **Current status — 2 December 2026:** App **Submitted**; commercial Premium IAP **Approved**. The owner authorized submission and separately confirmed the export declaration. Earlier hold/unsubmitted statements below are historical. Production purchase/restore and Amazon-distributed signing remain unverified. See [submission record and remaining work](AMAZON_SUBMISSION.md).

Latest checkpoint: [release blocker fixes and owner actions](RELEASE_BLOCKERS.md). The deletion fix and candidate replacement status supersede the earlier binary/source checkpoint below. App and IAP remain unsubmitted.

Latest update: [successful draft ingestion](AMAZON_DRAFT_INGESTION.md) supersedes earlier access/upload and IAP-localization blockers. App and IAP remain unsubmitted by explicit owner instruction. Production paid receipt/restore and distribution signing are still unverified. Historical results below are retained.

**BLOCKED; no app or IAP submitted.** This retry did not obtain an Amazon-processed APK or execute a production purchase/restore. Evidence: [production-store-validation/20261129](../production-store-validation/20261129/EVIDENCE.json).

## Amazon draft access

Reloading the release page reached the console shell, but app identity/release controls stayed loading. Following the visible Console link returned the same “Server Busy” page. Read-only inspection of that page found its recovery form action is `/errors_page/validateCaptcha`. It contains challenge fields, not an ordinary service-retry action. Only field names and the action were recorded; no challenge values were exported. The agent did not click or solve the challenge. Owner completion is required in the built-in browser.

No binary upload, tester registration, certificate registration, purchase, refund, IAP submission or app submission occurred. Existing keystores and device records were not changed.

## Independent checks passed

- Original candidate SHA-256 remains `6839ae15b0d414ebc17077c5f34a9aa484aa4080b041f810f5e68de0aa0f3410`.
- Package, production SKU/URL, exact public assets/pins, non-debug/non-test flags and absence of sandbox trust pass the existing release inspector.
- `zipalign -c -P 16 -v 4` passes without modifying the APK. This checks archive alignment, not certification of a device or an Amazon signature. [Android alignment guidance](https://developer.android.com/tools/zipalign).
- HTTPS readiness matches production identity/key; four negative request cases pass: invalid receipt 403, malformed JSON 400, wrong media 415 and oversized body 413. None grants an entitlement.
- Fire remains connected/authorized. Its installed primary APK still hashes to `bae64fd30e8cd80384ba556a9a5fe4627980c8ab4de4a7a4ff7e387680cb43b8`. No test package was installed this retry.

App source is unchanged from `81d5dff`; earlier 184 JVM, 36 Python, 29 backend and seven scoped Fire results remain historical evidence, not newly executed production-store tests.

## Production-test prerequisites

Amazon's current DevTest instructions require certificate information and **IAP items submitted and live**. DevTest registration alone does not promote a draft product. Certificate registration supports ECDSA and shows a P-384 example; local RSA signing evidence is not proof that a DevTest identity has been registered. [Amazon DevTest prerequisites](https://developer.amazon.com/docs/app-testing/get-started-appstore-devtest-iap).

The approved £4.99 entitlement is still an unsubmitted draft. Therefore production-service purchase/restore tests cannot currently pass the documented DevTest prerequisite. The instruction to submit only after every required job is complete is retained: no IAP-only exception is inferred. After console access and draft review, an explicit decision is needed on whether to permit IAP-only submission as a testing prerequisite while keeping the app unsubmitted.

The unsigned upload candidate intentionally has no certificate. Its alignment/public-key/configuration checks do not establish Amazon distribution signing or DRM. Those checks remain pending until an authentic Amazon-processed artifact/test distribution is available. Keep the installed primary app intact; do not remove it to resolve a signature mismatch.

## Remaining sequence

1. Owner completes Amazon's verification challenge and returns control.
2. Upload the verified candidate to the draft and inspect Amazon's manifest/processing result; do not submit the app.
3. Finish item/draft review and resolve the live-IAP prerequisite explicitly before any IAP submission.
4. Register the appropriate DevTest identity/tester under the required authorization, then test production-service product/user callbacks, purchase, signed entitlement, restore and cancellation/revocation. Capture real results and signing/DRM evidence.
5. Submit only after all required release gates pass; existing language, publisher/privacy, accessibility and device reviews still apply.
