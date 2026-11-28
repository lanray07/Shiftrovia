# Restore page failures, retries and interruption — 28 November 2026

**Scoped Fire recovery profile: PASS. Overall commercial release: BLOCKED.** Real App Tester continuation failures, a withheld actual page callback and an isolated process stop were exercised through the production billing handler. Two regressions were reproduced before correction: metadata reload hid an incomplete restore's error, and a missing SDK page callback left Restore busy indefinitely. Exact APKs, native logs, red reproductions, safe RVS summaries and SHA-256 provenance are in `native-billing-recovery/20261128/EVIDENCE.json`.

## Executed recovery cases

| Case | Executed behavior |
|---|---|
| Genuine pagination preflight | Fictional User 3 has 21 free local fixture entitlements and its actual Premium receipt. Unchanged SDK pages contain 10 / 10 / 2 receipts. |
| Second page FAILED | Hold the first actual successful page, configure only App Tester's purchase-updates API to FAILED, then deliver the held page. The production continuation obtains an actual FAILED response with its own request ID. Busy clears and the error survives successful product/user refresh. |
| Final page FAILED | Deliver the first page normally, hold the second page, then obtain an actual FAILED final continuation. The same recovery checks pass. |
| Missing continuation callback | Capture the real successful second page and withhold delivery at the listener boundary. After the production 30-second page deadline, busy clears and an error is exposed. This is controlled callback loss, not a claim of naturally observed network packet loss. |
| Explicit retries | Restore the tester's Default response setting and retry through the production reset=true entry point. Replaying the old failed/late response cannot disrupt the new operation. Every retry recovers all 21 fixture SKUs and the signed Premium proof across 10 / 10 / 2 pages. |
| Process interruption | Capture a real continuation while Restore is busy, record the checkpoint, force-stop only `com.shiftrovia.app.sandbox` and confirm its process is absent. A new instrumentation process loads without stuck busy state; explicit Restore obtains the entire history and valid signed proof. |

The intentionally force-stopped instrumentation run is **not counted as a passing test**. Its native checkpoint plus the host stop audit establish the interruption; the separate restarted test must pass. This verifies explicit recovery after process death, not automatic background reconciliation or a device reboot. SDK response objects and verified receipt claims were not fabricated.

## Corrections

`load()` now refreshes metadata without resetting the independent purchase/restore operation error. A successful product or user response does not establish that a failed history was completed. Starting an explicit purchase or restore retry clears the old operation error; existing user/product failures remain independently tracked.

Each initial restore request and continuation now has a 30-second callback deadline. Accepting the expected response cancels that deadline and gives the next actual request its own deadline. A missing callback expires only its matching request, closes Restore, latches an error and invalidates older in-flight verification work. Late pages are rejected by request ID. A retry always starts a full-history request rather than trusting a partially consumed cursor. Checkout dialogs retain their existing timing; this deadline applies to restore pages.

Existing valid signed access is not automatically revoked merely because a history request failed or timed out. An incomplete history is not presented as a completed restore; the error remains visible, and signature/user/SKU/expiry/cancellation checks still apply. No new customer-facing strings or screenshot layouts were introduced; the existing localized error message explains that verification could not complete and suggests restoring purchases.

## Reproduce and isolation

Prepare ignored sandbox assets and explicit sandbox APKs as described in [AMAZON_BILLING_SANDBOX.md](AMAZON_BILLING_SANDBOX.md), then run:

```powershell
python tools/run_billing_sandbox.py --page-recovery-flows
```

For one case, use `--page-recovery-case fail-second`, `fail-final`, `missing-page` or `process-restart`. The preflight creates/reuses only 21 zero-price local App Tester fixture products; none are added to the public catalog. The driver requires the observed KFTRWI Android 9 landscape layout, official App Tester and an authorized device. It restores fictional User 1, API response Default, original routing/fixture byte for byte and reverse mappings; isolated app/test packages are removed and the primary APK remains unchanged. Other applications' records are untouched. Raw user/receipt IDs and private keys are not exported.

Amazon's [IAP implementation guide](https://developer.amazon.com/docs/in-app-purchasing/iap-implement-iap.html) describes full-history reset requests, continuation requests and duplicate historical receipts. The test verifies the specific device, history and failure cases above. Arbitrary history sizes/orderings, initial callback loss, account changes during retries, device reboot, broader lifecycle/transport failures and continuous reconciliation remain additional work.

## Draft and submission gate

The unpublished free test entitlement description now includes page failures/retries and interrupted restores. Reload confirmed the exact text and Ready to Submit. Main Release Tracks says No releases created; 18+ audience, rating Complete and privacy Saved for review remain saved with the existing GitHub URLs. No binary upload, IAP/app submission, publication or production deployment occurred.

The conditional instruction remains: submit only when all required jobs are complete. Production SKU/pricing and receipt-verifier infrastructure/secrets, publisher signing, paid live-store/DevTest/DRM, professional launch-language review, final publisher/privacy assessment, spoken-output/TalkBack review and broader device approval remain open. The condition is not met.
