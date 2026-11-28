# Empty receipts and in-flight verification — 28 November 2026

**Scoped result: PASS.** Six Fire race-profile invocations, the original purchase/restore/cache/tamper workflow, and the forced user-failure ordering regression passed: eight native invocations, no skips. The final default builds passed; JVM results remain 180 passing, Python checks 24, verifier unit tests 11. Lint reports zero errors, 144 warnings and one information finding. Production billing remains disabled; nothing was uploaded, submitted or published to Amazon.

## Actual device checks

All tests use the isolated `com.shiftrovia.app.sandbox` app, the installed official Amazon App Tester, SDK 3.0.9 and real HTTPS Amazon RVS Cloud Sandbox replies. No SDK response objects or active receipt claims are fabricated. The local test verifier can hold an already verified response until an explicit local release file exists.

| Invocation | Executed result |
|---|---|
| 01 Restore baseline | Fictional User 1 has actual signed active access |
| 02 Empty restore | Fictional User 2 returns an entirely empty receipt array and `hasMore=false`; two consecutive restores remove stale proof and leave access inactive |
| 03 Restore/purchase baseline | User 2 obtains its own free, real App Tester entitlement and signed proof |
| 04 Empty while verification is pending | Keep User 2 selected, hold its actual verified active response, delete only its active Shiftrovia test transaction, obtain an empty final SDK page, then release the older response; access/proof stay absent after the queue drains |
| 05 Restore baseline | User 1 recovers actual signed access |
| 06 Cancellation while verification is pending | Hold real verified responses, cancel only User 1's active Shiftrovia test entitlement, observe the cancelled SDK receipt, then release the older active replies; access/proof stay absent after the queue drains |

The separate original workflow passed checkout cancellation, purchase, ALREADY_PURCHASED handling, restore, signed-cache reload and tamper rejection. A real user FAILED callback followed by product SUCCESSFUL still retains its error indication after the new change.

`native-billing-races/20261128/` contains exact APKs, native logs/status events, real RVS outcome summaries, a monotonic host audit, restoration checks and SHA-256 provenance. The audit orders **real response held → scoped store action → SDK state observed → response released**. Instrumentation waits for the production verification queue to become empty before asserting the final entitlement and cache state; it does not merely check before a delayed response arrives. Raw test user/receipt identifiers and screenshots remain ignored and are not in the delivery.

## Reproduced defect and fix

The initial empty-in-flight reproduction failed: after an authoritative empty restore cleared the proof, an older verification coroutine could save its active assertion and re-enable access. That reproduction also changed fictional users. The final regression keeps the same fictional user selected throughout, proving that empty-list handling itself supersedes the older work.

Each verification now captures a proof generation. Explicit proof clearing, an authoritative empty restore, a changed SDK user, or a failed user lookup invalidates older work. Superseded results cannot save a proof, grant access, mark fulfillment or overwrite the newer error state. Pending bookkeeping still drains, and the final busy state clears. Existing signature, receipt/user/SKU scope, environment and expiry checks remain required. Receipt-scoped SDK cancellation protection from the previous pass is retained.

The controlled test listener waits at most 90 seconds; the explicit sandbox client allows a 120-second read timeout so the reviewed device action can occur while the request remains open. Default debug and release builds retain the production eight-second timeout, blank billing configuration and no sandbox certificate/public assets. The gate is local file control on a loopback-only test server, not a deployed service or remotely exposed control API.

## Reproduce and restore

Prepare local sandbox keys/assets and build as described in [the sandbox setup](AMAZON_BILLING_SANDBOX.md), then run:

```powershell
python tools/run_billing_sandbox.py --race-flows
```

This driver targets the observed KFTRWI 1920×1200 landscape layout. It uses only App Tester's fictional users, retains the original Logged In/US settings, and restores fictional User 1 in its finally block. It creates/deletes only its own User 2 entitlement and cancels only its own User 1 entitlement. Other applications' histories and pending transactions are untouched; Delete All is never selected. Per-transaction actions pause for visual review and a local acknowledgement, which an agent can perform against the test device. Without review the bounded test stops safely.

The outer controller restores the original sandbox-routing property and JSON fixture byte for byte, removes its ADB reverse mapping, stops the verifier and removes only the isolated app/test packages. The primary app APK hash is unchanged. The final fictional User 1 selection, Logged In, US marketplace/country and UNAVAILABLE profile-access consent were visually checked against the initial screen. No real Amazon customer account was switched or queried.

The unpublished test entitlement description now mentions empty-receipt restore and cancellation during held verification. Reload confirmed the exact saved description and **Ready to Submit**. Submit IAP was not clicked. Consumer metadata, conservative privacy declarations and existing screenshot assets were retained; no customer-facing strings/layouts changed.

## Remaining release gates

These checks close the previously untested empty-list and controlled in-flight cancellation scenarios on this one Fire device. Production paid refunds, live-store/DevTest/DRM, background cancellation reconciliation, broad pagination/history stress, other devices and existing signing/privacy/editorial/accessibility gates remain open. No fully certified commercial release is claimed.

Amazon's [App Tester guide](https://developer.amazon.com/docs/in-app-purchasing/iap-app-tester-user-guide) documents its fictional users and per-transaction test controls. [Cloud Sandbox](https://developer.amazon.com/docs/in-app-purchasing/rvs-cloud-sandbox) verifies App Tester receipts; these results do not establish production RVS cancellation propagation.
