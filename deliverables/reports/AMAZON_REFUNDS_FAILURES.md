# Fire sandbox cancellation and SDK failures — 28 November 2026

**Scoped result: PASS for ten native invocations (nine matrix phases plus the original workflow), with zero skips.** 180 JVM results, 24 Python checks and 11 synthetic verifier tests are green; final builds passed and lint reports zero errors, 144 warnings and one information finding.

Final execution results and source/artifact hashes are recorded in `native-billing-refunds/20261128/EVIDENCE.json`. This report concerns official Amazon App Tester simulations and real Amazon Cloud Sandbox receipt responses, not paid production refunds. Nothing was submitted or published; production billing remains disabled.

## Issues found and fixed

**Callback ordering:** a real FAILED user response followed by another real SUCCESSFUL product response erased the error indication. The billing class now tracks user and product response health independently. Product success retains a failed user state; a successful user response can recover it without hiding a product failure. The device regression requests another product response after the failed user callback, rather than constructing SDK response objects.

**Cancellation versus an older active verification:** App Tester reported a cancelled receipt while RVS Cloud Sandbox still returned that receipt's original signed active assertion. The previous client cleared its proof, then reinstated access from that active response. The client now remembers cancelled receipt IDs within the billing instance and refuses to cache or grant their active assertions. The check also applies when verification for that receipt was already pending. Cancellation clears only a matching stored proof, so an old cancelled receipt does not erase a newer valid purchase. Pending verification work keeps the busy state until its receipt requests finish.

The observed cloud behavior is recorded as a sandbox observation, not a claim about production RVS propagation. The verifier still checks signatures, SKU, user/receipt scope, environment and expiry. No SDK callback alone grants Premium. No production credentials or real customer records were used.

## Device scenarios

The matrix uses the same isolated `com.shiftrovia.app.sandbox` app, SDK 3.0.9, official installed App Tester and local TLS verifier as the earlier [sandbox report](AMAZON_BILLING_SANDBOX.md). Each phase is a separate instrumentation invocation and checks actual callbacks forwarded to the production billing class.

| Scenario | Assertion |
|---|---|
| Baseline restore | Restore a verified active purchase; make a real test purchase if no active transaction remains |
| Product FAILED | Product price absent, error visible, controls no longer busy |
| User FAILED | No active entitlement; later SUCCESSFUL product callback retains the user error |
| Purchase updates FAILED | Error visible, busy cleared; no invented entitlement and valid cached proof preserved |
| Purchase FAILED | Immediate SDK failure grants no access; no checkout dialog is assumed |
| Purchase INVALID_SKU | Actual invalid-SKU callback grants no access and clears busy |
| Restore before cancellation | Recover valid signed access after the failure scenarios |
| Cancellation/revocation | Cancel only the fictional Shiftrovia entitlement; process cancelled SDK receipts without regranting access from active sandbox assertions |
| Repeated revoked restore | Reopen the isolated app and restore cancelled receipts again; no access or proof is recreated |

The cancellation case additionally clears the active proof and reloads billing against fresh SDK user/product responses to check access remains inactive. The original purchase/cancel/duplicate/restore/signed-cache/tamper workflow passed as a separate regression run. Eight matrix cases passed before the optional Delete step stopped; a subsequent focused revoked-repeat invocation supplies the ninth matrix result. A fully green single controller run is not claimed. Exact executed counts and results are in the evidence file; earlier full-suite app results retain their original provenance.

## Test driver and preservation

Run `python tools/run_billing_sandbox.py --failure-flows` after the sandbox build. Individual SDK failures can be selected with `--failure-phase user-failed` and the other documented choices; `--failure-phase revocation` runs the restore/cancel/repeat subset. The default command still selects only the original happy-path workflow. Native result validation rejects skipped/ignored cases as passes.

The device-specific driver targets the observed KFTRWI 1920×1200 landscape layout, checks the resumed App Tester package before taps, changes only the four relevant response selectors, and restores their observed Default values in a finally block. It does not alter DRM, subscription or user/account settings. Transaction actions require an exact SKU and owner match and reject bulk deletion. Unit tests cover wrong owners, duplicate/missing matches and Delete All rejection.

Some Fire/App Tester screens do not expose a fresh accessibility root. In that case, the driver pauses for visual review of the exact Shiftrovia transaction and requires a local acknowledgement file. The agent can perform this reviewed test-device step; unattended automation stops rather than guessing coordinates. Raw transaction trees/screenshots and acknowledgement files remain ignored because they can contain fictional receipt identifiers. Only sanitized status logs enter Git.

The outer controller restores the original sandbox-routing property and original JSON fixture byte for byte, removes its ADB reverse mapping, stops the local verifier, and uninstalls only its isolated packages. It checks the primary app APK hash is unchanged. It never clears or reinstalls the main app or App Tester. Other applications' transactions are retained.

## Amazon draft

The unpublished test entitlement's description now explicitly covers purchase, restore, cancellation/revocation and SDK failure verification, says no real payment, and preserves the production-disabled/no-public-sale statements. It was reread after reload and remained **Ready to Submit**. Submit IAP was not clicked; no APK or release was uploaded. The app's existing privacy declarations and localized consumer listings are not weakened by these developer-only tests.

## Remaining limits

- A paid production refund, customer-money movement, real-store/DevTest callbacks, DRM and production RVS cancellation propagation remain untested. The free sandbox has no real payment to refund.
- No background cancellation notification or continuous server reconciliation is implemented. A refund unknown to the client can retain an otherwise valid cached assertion until a store refresh or its seven-day expiry. This run tests explicit Restore and subsequent reload after cancellation is learned.
- An empty receipt-list restore remains untested on this device: after refresh, App Tester exposed no individual Delete action on cancelled rows. The driver stopped that optional step, preserved other apps' transactions, and a separate revoked-repeat run replaces it in the verified matrix.
- The in-flight cancellation guard is implemented; deliberately delayed/concurrent verification and broad pagination/history stress testing remain separate work.
- Commercial product/pricing, deployed verifier/signing infrastructure, publisher signing and existing privacy/language/accessibility/device gates remain open. Local test trust expires and must not be shipped as production configuration.

Amazon's [App Tester guide](https://developer.amazon.com/docs/in-app-purchasing/iap-app-tester-user-guide) describes response simulation and per-transaction cancellation/deletion. The [RVS Cloud Sandbox guide](https://developer.amazon.com/docs/in-app-purchasing/rvs-cloud-sandbox) describes verification of App Tester receipts. These test services do not establish production-store readiness.


Subsequent scope update: the empty receipt-list and controlled in-flight verification gaps above are now verified on Fire in AMAZON_EMPTY_INFLIGHT.md. That report retains production/pagination and broader release gates; the earlier observations remain historical.
