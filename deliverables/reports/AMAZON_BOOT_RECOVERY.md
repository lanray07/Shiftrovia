# Initial restore-callback loss and Fire reboot — 28 November 2026

**Scoped result: PASS; commercial release: BLOCKED.** The first purchase-update callback can be withheld without permanently disabling Restore. A normal Fire reboot during a paginated restore preserves a known durable signed cache, and a fresh process can explicitly recover the complete history. Existing production timeout/request-ID handling passed these cases; no additional production billing change was necessary. Native tests and the local device driver were extended.

## Actual first-response loss

The test captures the first unchanged, successful SDK `PurchaseUpdatesResponse` and does not deliver it to the production listener. No continuation has yet been processed. The existing 30-second production deadline closes busy state and exposes a recoverable error. The visible Restore button is enabled. A successful metadata refresh retains the error, and pressing Restore starts a new full-history request. Replaying the older first response cannot disrupt that retry. Actual pages of 10 / 10 / 2 receipts recover all 21 unique local fixture SKUs and the signed Premium proof.

This is controlled callback withholding at the listener boundary. It does not claim naturally observed network loss, nor does it cover loss of the separate product-data/user-data callbacks.

## Actual device reboot

The test accepts the first real history page, holds the actual continuation, waits for receipt verification to finish and flushes the isolated signed cache to disk. The host records that checkpoint and requests a normal Android device reboot. A changed kernel boot identity plus `sys.boot_completed=1` prove an actual reboot; raw boot identities are not exported.

Before starting the post-reboot client, the host verifies that the isolated preference file and local tester fixture retain exactly the same bytes. It reestablishes SDK sandbox routing and the local verifier's ADB reverse mapping, which cannot be assumed to survive a reboot. The fresh client revalidates its persisted signed proof against the actual SDK user before an explicit restore. The restore then retrieves 10 / 10 / 2 receipts, with all 21 fixture SKUs, active verified access and no restore error.

The cache is intentionally made durable before reboot. This verifies orderly reboot recovery from an interrupted history operation, not abrupt power loss during an unflushed disk write, an in-flight checkout, an offline reboot or automatic background reconciliation. The instrumentation interrupted by reboot is not counted as a passing JUnit case. Its checkpoint and host boot audit are paired with a separate passing post-reboot invocation.

## Driver correction and regression scope

The added foreground button assertions initially exposed a test-driver problem in the older failure cases: App Tester settings owned the foreground, so Compose could not inspect the stopped client's UI. Button assertions/clicks are now limited to the new initial-loss journey, which keeps the client visible. The existing background failure matrix continues to exercise the production billing handler with actual SDK callbacks. The retained driver failure log distinguishes this test-harness failure from an app billing defect.

The driver now checks the focused App Tester window and lock-screen state before coordinate actions, checks orientation after launching the tester, verifies durable cache/fixture bytes across reboot, and restores the local test route before SDK execution. The existing `--page-recovery-flows` profile does not reboot the device. Only the explicit boot profile or `device-reboot` case does so.

Current qualified native invocations and exact source/build hashes are recorded in `native-billing-boot/20261128/EVIDENCE.json`. The prior page-failure/retry/process-stop profile is rerun against the final test source. The initial successful boot run is retained separately with its earlier test-source/APK hashes; it is not combined with the final profile's passing-test count. Historical purchase/cancellation/SDK-failure evidence remains in the earlier reports.

## Reproduce

Prepare the ignored sandbox assets and explicit sandbox APKs following [AMAZON_BILLING_SANDBOX.md](AMAZON_BILLING_SANDBOX.md). This profile **reboots the connected Fire** and requires its existing USB debugging authorization and an unlocked device:

```powershell
python tools/run_billing_sandbox.py --boot-recovery-flows
```

For one case, use `--page-recovery-case initial-loss` or `--page-recovery-case device-reboot`. Preflight creates/reuses 21 free ENTITLED fixtures in local App Tester for fictional User 3; no public Amazon catalog products are created. Only `com.shiftrovia.app.sandbox` and its instrumentation package are installed/removed. The controller restores fictional User 1, the original sandbox-routing property, original JSON byte for byte and reverse mappings. The primary installed APK hash remains unchanged. Receipt/user IDs, raw boot identities and private keys are excluded from delivery.

Amazon's [IAP implementation guide](https://developer.amazon.com/docs/in-app-purchasing/iap-implement-iap.html) describes full-history reset requests, device-cache effects and duplicate historical receipts. These tests verify the specific Fire/App Tester environment and explicit restore path above; they do not certify commercial live-store behavior or arbitrary device/account/lifecycle combinations.

## Amazon draft and remaining gates

The unpublished free test entitlement description now includes initial callback loss and device-reboot recovery. Amazon briefly returned Server Busy; the first attempted edit was not persisted. After the portal recovered, the text was saved again and verified after reload with Ready to Submit. Main Release Tracks still says No releases created. Audience remains 18+, content rating Complete and privacy Saved for review with the existing GitHub URLs. Consumer screenshots/layouts and privacy answers are unchanged.

Production SKU/pricing/verifier infrastructure and signing, paid live-store/DevTest/DRM, professional launch-language review, final publisher/privacy assessment, spoken-output/TalkBack review and broader device approval remain open. The submit-only-if-all-required-jobs-are-complete condition is not met. No binary upload, IAP/app submission, publication or production deployment occurred.
