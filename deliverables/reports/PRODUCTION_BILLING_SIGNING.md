# Production billing and signing — 29 November 2026

> **Current status — 2 December 2026:** App **Submitted**; commercial Premium IAP **Approved**. The owner authorized submission and separately confirmed the export declaration. Earlier hold/unsubmitted statements below are historical. Production purchase/restore and Amazon-distributed signing remain unverified. See [submission record and remaining work](AMAZON_SUBMISSION.md).

Latest checkpoint — 2 December 2026: [Android 16 runtime validation](ANDROID16_READINESS.md). WHPX boots API 36; notification, dialog/IME and dashboard snapshot defects are fixed. 33 Android 16 and 25 Fire checks pass, with 3 fresh authentic SDK sandbox restore checks and a clean layout repeat. Compile/target SDK are now 36 (min 26). The saved Amazon download matches the candidate and its API warning is gone. App and IAP remain unsubmitted. Earlier checkpoints below are historical.

Latest checkpoint: [release blocker fixes and owner actions](RELEASE_BLOCKERS.md). The deletion fix and candidate replacement status supersede the earlier binary/source checkpoint below. App and IAP remain unsubmitted.

Latest update: [successful draft ingestion](AMAZON_DRAFT_INGESTION.md) supersedes earlier access/upload and IAP-localization blockers. App and IAP remain unsubmitted by explicit owner instruction. Production paid receipt/restore and distribution signing are still unverified. Historical results below are retained.

**Submission remains blocked. No app or IAP was submitted or published.** Production infrastructure preparation is complete for the verified scope below; commercial store execution and final release reviews remain separate gates.

## Approved commercial decisions

- £4.99 one-time Premium entitlement, SKU `shiftrovia_premium_lifetime`.
- Master-brief Free/Premium mapping, preserving access to existing records.
- Cloudflare verification in the owner's existing account.
- Existing owner signing identity if suitable; no new Android keystore. Discovery found keys labelled for other applications. These were used for local signing checks only, not selected for the Amazon upload candidate.

The [Amazon Premium draft](https://developer.amazon.com/apps-and-games/console/app/amzn1.devportal.mobileapp.ad21ad4c983e4dccbbe540eff91ce065/iap/entitlement/amzn1.dex.title.c4666d057a2545b0931faf1382412c67/detail) visibly saved the approved SKU and price, and shows **Ready to Submit**. That badge indicates form completeness. Submit IAP was not clicked. Amazon-calculated draft prices: CAD 9.31; EUR 5.98 in DE/ES/IT/FR; INR 607.35; JPY 1043; AUD 9.83; USD 6.54; MXN 128.49; GBP 4.99; BRL 36.33. Final localized paid-item metadata and commercial review remain pending.

## Capability policy

Free keeps one new employer, ordinary calendar/manual shifts, repeated work/rest cycles, hours and gross estimates, manual overtime, reminders, basic voice navigation and payslip comparison. Premium permits additional employers, mixed/custom rotations, automatic overtime bands, new custom allowances, detailed trails/analytics, new document attachments, local assistant/draft tools, new leave-entitlement planning, PDF/CSV timesheets and creation of encrypted backups.

Existing employers stay editable even when several already exist. Saved shift allowance/rule identities can be corrected or removed; copying them to a new shift requires Premium. Historical comparison trails and attachments remain readable. Previously detailed comparisons retain exports; new free comparisons record their tier in the immutable JSON snapshot. Basic comparison values and warnings remain visible. Backup restore, text/calendar portability and deletion remain available. Model-level checks protect financial mutations alongside UI controls. Default builds are non-commercial; an explicit SKU enables commercial policy even if store metadata is unavailable.

The purchase action explicitly says **one-time purchase** across all 27 resource configurations, maintained in the source/cache/editorial table. Structural checks pass; these remain AI editorial translations awaiting professional review.

## Verifier and signing

Public configuration: [production/release.json](../../production/release.json). Service: `https://shiftrovia-receipts.lanraybanks.workers.dev/verify`. `/readyz` matches production, the approved SKU and SPKI SHA-256 `6dac7e8790abed2b98b0e1119b3633584816264c6300df7c07ecef000ef5771a`. The dedicated private signer stays in current-user DPAPI storage outside Git and Cloudflare secrets. The existing Amazon account secret was transferred through stdin, never placed in an APK or plaintext repository file. A direct invalid-receipt production RVS request returned 400 rather than invalid-secret 496. This does not establish a valid paid receipt or store readiness.

Production requires explicit environment/product, RSA >=2048 and matching private/public fingerprints. Readiness exposes public configuration only. HTTPS body/media limits and approximate account rate limits are active. There is no application receipt database or logging; Cloudflare infrastructure metadata and vendor/capacity review remain relevant. See [backend setup](../../backend/receipt-verifier/README.md) and [privacy](../../PRIVACY.md).

The release helper validates public assets/pins, HTTPS readiness, packaged SKU/URL, sandbox isolation, package/debug/test flags and signatures as appropriate. Public assets attach only to the explicit release source set. Owner-signing passwords use environment variables and configuration caching is disabled. Wrong-certificate, missing-credential and configuration-cache guards passed with a disposable fixture; its private key was deleted. Existing owner-key local V2 signing also passed but is not the selected upload identity.

The chosen route is **unsigned for Amazon-managed signing**. Amazon applies its own signature to both signed and unsigned uploads. A local signature cannot certify the eventual Amazon-distributed binary. [Amazon signing](https://developer.amazon.com/docs/in-app-purchasing/iap-get-started), [Android signing](https://developer.android.com/studio/publish/app-signing).

## Tests and runtime defect

Evidence: [production-billing/20261129](../production-billing/20261129/EVIDENCE.json). Verified scope: 184 JVM, 36 Python and 29 backend tests, including two real workerd cases; four isolated Fire access/TLS checks; three authentic SDK baseline/pagination-fixture/initial-restore-loss checks. The authentic restored proof also saved two employer profiles and a shift with automatic overtime and a custom allowance through the real AppModel guards. No paid transaction was fabricated. The installed primary APK stayed at SHA-256 `bae64fd30e8cd80384ba556a9a5fe4627980c8ab4de4a7a4ff7e387680cb43b8`. SDK routing, original App Tester fixture, fictional user and reverse mappings were restored; isolated apps were removed.

The first Fire HTTPS check failed: an invalid receipt returned 503. The minimized HTTPS loop reproduced it. Boundary error codes isolated outbound fetch. Local workerd reproduced the exact exception using fictional credentials: its redirect initializer accepts `follow` or `manual`, not Node's `error`. Node/mock-upstream tests had missed that boundary. The new regression uses real workerd outbound fetch with a controlled upstream: old code fails 503 versus expected 403; fixed code passes. Manual redirects are explicitly rejected after one request. Temporary diagnostics were removed. Live HTTPS and Fire now return the expected non-granting 403.

## Reproduce

```powershell
cd backend/receipt-verifier
npm ci --ignore-scripts
npm test
npm run check:worker
cd ../..
python tools/production_release.py preflight --config production/release.json
python tools/check_production_verifier.py --config production/release.json --output .tools/https-checks.json
python tools/production_release.py build --config production/release.json --output .tools/review/shiftrovia.apk
```

Set `JAVA_HOME` to JDK17 and `ANDROID_HOME` to the SDK. The build uses Amazon-managed signing and needs no local private key. An approved application-appropriate owner identity can instead use `signingMode: owner` with documented environment variables or `tools/build_owner_release.ps1` and existing DPAPI metadata. No helper creates an Android key. Retain an owner-controlled recoverable backup; Windows-bound DPAPI alone is not a portable disaster-recovery backup.

Amazon draft binary upload was attempted through the existing console workflow, but the release page returned **Server Busy** on navigation and retry. No binary upload occurred. The verified unsigned candidate is retained for the next successful draft session.

## Required before submission

1. Verify Amazon-distributed signature/DRM and production SDK identity, DevTest/live-store callbacks, an authentic paid receipt, cancellation/refund and restore in the relevant production test distribution. App Tester evidence cannot replace these checks.
2. Complete paid-item localization, reviewed launch translations, publisher declarations, vendor/privacy review, outstanding VoiceView listening/TalkBack and broader device checks from RELEASE_READINESS.md.
3. Review capacity/abuse controls and recoverable secret ownership. No paid Cloudflare plan was created; quotas are shared across the owner's Workers. Approximate per-account limits are not a strict global abuse cap.
4. Review the exact Amazon-processed candidate and matching assets/metadata. Submit only after every required gate passes.


## Subsequent draft retry

The next retry identified the Server Busy recovery form as an Amazon CAPTCHA, not merely a service outage. Candidate alignment and four live HTTPS rejection checks pass. Production purchase/restore and Amazon signing remain blocked by console access and the DevTest live-IAP prerequisite. See [retry evidence and required sequence](PRODUCTION_STORE_VALIDATION.md). No submission occurred.
