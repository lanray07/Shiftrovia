# Initial SDK readiness recovery — 29 November 2026

The initial metadata timeout now has one bounded automatic recovery attempt. The old client failed a genuine-SDK initial-callback regression; the corrected client passes it, three cold reboot profiles and the affected billing matrix. Commercial release remains blocked.

## Investigation and correction

An unchanged-billing cold probe received product/user metadata at about 27.3 seconds and validated its signed cache. Its device clock matched UTC. The earlier sparse startup failure remains preserved in native-billing-reboot-trace/20261128/cold-startup-readiness-failure. That historical event cannot be uniquely attributed to metadata, cache identity or another readiness step from its missing startup states; no retrospective certainty is claimed.

The deterministic regression begins at PremiumPanel's first metadata load. It registers the actual SDK, wraps listener delivery and withholds selected unchanged successful responses. It creates no response objects, user identity, price, receipts or signatures. The old client becomes idle/error with no price or active access at roughly 30.7 seconds and fails `Initial metadata callback loss must recover without manual action`. The same fixed-build test requests fresh metadata and becomes ready/active at roughly 30.8 seconds without a tap. Red and green artifacts remain separate.

The correction gives the initial metadata load one shared retry budget. A matching initial user or product timeout reloads both requests with fresh IDs and identity authority. Successful completion closes this initial window. Explicit SDK failures, purchase/restore actions and existing operation errors prevent an automatic retry; later manual loads do not renew the budget. Individual request deadlines remain 30 seconds. A second loss releases busy state with the existing recoverable error and Restore action. This is a bounded client policy, not a wall-clock guarantee for all vendor operations.

Late initial responses cannot clear a newer error, change accepted state or grant access. Cached access still requires a valid signed token bound to the actual SDK user and receipt. Metadata alone never grants access without a cached proof; the uncached case remains inactive until real signed history verification succeeds. History retry budgets, cancellation tombstones and signed RVS verification remain in force. No customer text, layouts, permissions, privacy data categories or screenshots changed.

## Verification

61 qualified native invocations pass without skips, using one frozen production APK. Twenty-one precede test-only cold fallback assertions and forty use the updated instrumentation APK; both test revisions and their exact source/hash provenance are preserved.

Five startup cases cover product-only, user-only and combined loss, exhausted retry budget with visible Restore recovery, and missing cached proof.

Three actual cold reboots verify changed kernel boot identity, completed boot, preserved signed-cache/fixture bytes, actual SDK cache revalidation and complete signed history. Test-only request-replacement tracing records an initial automatic metadata retry in 0 of these cold profiles: none; the separate diagnostic below captures a natural initial retry.

In the separately retained natural-startup-recovered-history-exhausted diagnostic, the natural trace kept both initial metadata requests pending, recorded replacement request IDs at about 29.6 seconds relative to a tracer started after loading began, and accepted healthy signed-cache state at about 45.3 seconds. This directly captures startup recovery after the initial metadata deadline, without injected loss. The subsequent explicit history restore received no current pages across both history deadlines and correctly ended with an error; the then-overstrict test failed because it expected automatic full-history success. That native failure remains excluded from passing counts.

The cold test now also accepts this precise no-current-pages exhaustion path only after checking both deadlines, preserved valid cached access, closed requests, no metadata failure and an enabled visible Restore action; it then clicks Restore and requires complete signed history. Retry budgets were not increased. Final profiles report any such manual fallback separately from automatic success. The three qualified profiles used visible natural-history fallback in 0 cases: none. Controlled repeated-history-loss cases separately verify the visible manual recovery path.

The cold test readiness wait is now 75 seconds so it can observe both bounded attempts; production request deadlines remain 30 seconds, and the old client's deterministic red test fails on its error state rather than merely on the shorter test wait. A successful cold series does not prove statistical elimination of every startup failure.

Optional SDK-process log sampling missed its PID in cold-fixed-02; mandatory fresh app snapshots and instrumentation results are complete, and no absence of vendor exceptions is claimed for an uncaptured stream.

The matrix also covers later metadata losses and overlapping requests, history first/continuation/repeated loss, page failures, process interruption, initial history loss, reordered callbacks, empty restores, deletion/cancellation during held verification, full checkout/cache/tamper and explicit SDK failures. Scoped fictional transaction changes preserve unrelated apps' entries. Expected interrupted pre-boot instrumentation is excluded from native pass counts.

Default and sandbox builds pass, with 180 JVM results, 28 Python checks and 11 verifier checks. Lint has zero errors; exact remaining counts are in EVIDENCE.json. Updated debug/unsigned-release and explicit local-test APKs are archived. Production billing remains disabled in default builds; private keys are absent and localhost sandbox trust is confined to the explicit sandbox variant.

The original fixture/routing and reverse mappings are restored, isolated packages are removed, and the primary installed APK hash is unchanged. The cleanup journal is absent. Original fictional User 1 and all six Default IAP settings were checked visually. Raw SDK logs, screenshots containing fixture identifiers, host keys and receipt/user/boot IDs remain local.

## Reproduction

After preparing the isolated assets/APKs documented in AMAZON_BILLING_SANDBOX.md, run one controller at a time:

```powershell
python tools/run_billing_sandbox.py --startup-readiness-case both
python tools/run_billing_sandbox.py --startup-readiness-case product
python tools/run_billing_sandbox.py --startup-readiness-case user
python tools/run_billing_sandbox.py --startup-readiness-case twice
python tools/run_billing_sandbox.py --startup-readiness-case uncached-both
python tools/run_billing_sandbox.py --cold-restore-case normal
```

Cold cases perform a real reboot and may need physical unlock/USB authorization. Never clear the primary app or App Tester, delete unrelated transactions or disable debugging authentication. If interrupted, authorize the original Fire and run `--recover-sandbox` before another controller; its journal validates device, primary APK and backup identity before scoped cleanup.

## Amazon and release

The unpublished free test entitlement names the bounded initial-metadata retry. Saved text and Ready to Submit, main No releases created, audience 18+, rating Complete, privacy Saved for review and GitHub URLs were verified. Consumer assets and privacy answers are unchanged. No binary upload, IAP/app submission, publication or production deployment occurred.

This supersedes the earlier startup-readiness checkpoint for the identified missing-initial-metadata recovery gap. The exact older event remains a forensic limitation, and other devices/accounts, offline/abrupt power loss and broader provider/transport/lifecycle behavior require approval. Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, reviewed translations, final publisher/privacy and accessibility listening also remain open. The all-required-jobs submission condition is unmet. See native-billing-startup-readiness/20261129/EVIDENCE.json for exact results, provenance and hashes.
