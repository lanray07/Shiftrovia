# Bounded restore recovery — investigation and correction

**The callback-loss recovery work is complete for the tested scope. Commercial release remains BLOCKED.** The client now retries the full purchase history once after an outstanding page times out. A second missing reply stops with a recoverable error and an enabled Restore action. The per-page deadline remains 30 seconds; this is not a 60-second guarantee for the entire history operation.

## Findings and correction

The old build failed the new genuine-SDK regression after one successful first-page callback was deliberately withheld: it ended with an error and needed manual action. The fixed build passed that same warm scenario, observed a fresh reset request, ignored expired replies and recovered all 21 fixture SKUs with signed RVS sandbox access.

Tracing then captured a natural cold-start deadline crossing. No current reply was accepted before the first deadline; a current reply at 36.372 seconds already had the automatic retry budget consumed. The initial test injector withheld that retry response as though it were the original response, creating two losses and correctly exhausting the budget. That diagnostic failure is retained under cold-natural-discovery. The final tests separate the untouched cold reconciliation from fault injection in a later operation, so genuine cold timing and synthetic loss cannot be silently conflated.

Production recovery uses one budget per explicit Restore operation, shared across all pages. Timeout invalidates older verification work and restarts from reset=true with a fresh SDK request and identity authority. It never continues an uncertain partial cursor. Request-ID guards, signed receipt validation and cancellation tombstones remain in force. Explicit SDK failures and existing metadata/verification errors are not silently cleared or automatically retried. No new unverified access is granted.

A final ordinary, non-injected cold restore also exercised the path naturally: an expired SDK reply arrived at about 36 seconds, was ignored, and the automatic reset recovered the full history and signed access. The exact cause of the older historical event cannot be uniquely reconstructed from its sparse trace. This work establishes and handles the concrete cold callback-loss/deadline path, rather than claiming to recover missing historical observations.

## Separate initial startup-readiness failure

One additional ordinary cold attempt failed its initial healthy-user/signed-cache precondition after about 45 seconds, before the history-retry operation started. Its post-boot snapshot had no useful startup states. The actual failure and successful technical cleanup are preserved under cold-startup-readiness-failure, excluded from the 49 qualified passes. Test-only startup-state tracing was added without changing billing logic or deadlines. The repeat received product/user metadata after about 26.5 seconds, revalidated its cache and passed the full cold restore. This supports investigating provider startup latency but does not prove the earlier failure's unique cause. That initial-readiness observation remains an open release gate; it is not erased by a successful repeat. Six successful cold profiles therefore coexist with one additional failed startup attempt.

## Test infrastructure correction

A USB-authorization interruption stopped one reboot before its post-boot native test. The retained cleanup journal restored the original fixture, routing and isolated-package state after approval; guards require the original device, unchanged primary APK and original backup digest. Four recovery tests cover wrong-device, changed-backup, successful scoped cleanup and interrupted-cleanup safety. Interrupted boot artifacts are explicitly excluded from passing counts.

Native snapshots now record live state, handling and whether continuation was issued, and are written by synchronized atomic replacement. The controller deletes obsolete evidence before pulling, requires fresh native evidence for a pass, and keeps raw SDK logs local. Ordinary cold callbacks are forwarded immediately to the real handler; only explicit fault scenarios withhold replies.

A separate test-runtime mismatch was found: AndroidX Test invoked forceEnableAppTracing while consistent resolution selected tracing 1.0.0 in the tested app. Debug and sandbox now explicitly use tracing 1.2.0; the release dependency is unchanged. The missing-method error is absent from the final cold SDK summaries. This fixes the observed instrumentation error; it does not establish that the tracing error caused the old billing delay. Android's [Trace API reference](https://developer.android.com/reference/androidx/tracing/Trace) identifies the method as available since 1.1.0. Amazon's [IAP guide](https://www.developer.amazon.com/docs/in-app-purchasing/iap-implement-iap) describes asynchronous UI-thread callbacks; the app's retry budget and deadline are client policy.

## Verification

49 qualified native invocations passed with identical production billing logic, without skips. Three warm invocations precede tracing alignment; 46 use tracing 1.2.0. Eighteen precede the extra startup-state diagnostics and the final 31 use the latest test APK. Per-profile input hashes preserve these instrumentation revisions. Six successful cold reboot profiles cover first, continuation and repeated callback loss after an untouched cold restore, plus three ordinary cold restores. Existing second/final-page failures, first-page and continuation loss exhaustion, process restart, metadata loss, reordered callbacks, empty restores, in-flight deletion/cancellation, full checkout/cache/tamper and SDK failure flows were rechecked. Expected interrupted runs are excluded from pass counts. The earlier red, injector diagnostic and separate initial startup-readiness failures remain intact; the latter is an unresolved release gate.

Default and explicit sandbox builds pass; 180 JVM results, 28 Python checks and 11 verifier checks pass. Lint has zero errors; exact warning/information counts are in EVIDENCE.json. Updated default debug and unsigned-release APKs are archived. Default billing remains disabled, private keys remain absent from APKs, and sandbox trust stays confined to the explicit sandbox build. Original routing, fixture and reverse mappings were restored; isolated packages were removed and the primary installed APK is unchanged. Original fictional User 1 and Default response settings were verified visually.

Reproduction, after preparing the explicit sandbox assets/APKs in AMAZON_BILLING_SANDBOX.md:

```powershell
python tools/run_billing_sandbox.py --restore-retry-case first
python tools/run_billing_sandbox.py --cold-restore-case normal
python tools/run_billing_sandbox.py --cold-restore-case retry-first
python tools/run_billing_sandbox.py --cold-restore-case retry-continuation
python tools/run_billing_sandbox.py --cold-restore-case retry-twice
```

Run one controller at a time. Cold cases perform a real reboot. Faults withhold unchanged SDK response objects at listener delivery; no fabricated receipts or naturally observed vendor outage are claimed. Arbitrary histories, offline/abrupt-power-loss boots, other devices/accounts and all transport permutations remain outside this evidence.

## Amazon draft and release gate

The unpublished free test entitlement now names one automatic full-history retry and bounded retry-exhaustion recovery. Reload confirmed the saved wording and Ready to Submit. Main Release Tracks says No releases created; audience 18+, rating Complete and privacy Saved for review remain saved with existing GitHub URLs. Consumer app UI/listing text, screenshots, permissions and privacy data categories are unchanged.

The separately observed initial startup-readiness failure, production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, approved launch translations, final publisher/privacy and accessibility listening, and broader device approval remain incomplete. Conditional submission is ineligible. No binary upload, app/IAP submission, publication or production deployment occurred. See native-billing-reboot-trace/20261128/EVIDENCE.json for exact provenance, results and hashes.
