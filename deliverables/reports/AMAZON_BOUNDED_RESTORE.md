# Automatic restore recovery — implementation and QA checkpoint

**The callback-loss fix is implemented and passes its focused Fire tests. Final regression QA and technical cleanup remain blocked by USB authorization. Commercial release remains blocked.** This is an incomplete checkpoint, not release approval.

## Verified correction

The old client failed a new genuine-SDK regression when one successful initial history callback was withheld: it timed out and required manual Restore. The corrected client restarts the entire purchase history once after an outstanding page times out. A second missing reply stops with a recoverable error and an enabled Restore action. The budget belongs to the explicit Restore operation, not each page. Each outstanding page retains its 30-second deadline; this is not a guarantee that the whole operation finishes in 60 seconds.

The reset uses a new request, identity authority and verification generation. Expired replies remain ignored; signed receipt validation and cancellation tombstones remain in force. Explicit SDK failures and existing metadata/verification errors do not trigger this automatic retry. No unverified access is granted.

A final ordinary, non-injected cold restore exercised this path naturally. An expired reply at 36.269 seconds was ignored; the reset returned pages of 10, 10 and 2 at roughly 54.4–54.6 seconds and recovered signed access. The sparse older historical failure cannot be uniquely reconstructed, but the concrete missing/late-callback recovery gap is now reproduced and handled.

An earlier cold fault test mistakenly withheld a reply after the natural delay had already consumed the automatic retry, creating two losses. That diagnostic failure remains in cold-natural-discovery. Final cold fault profiles first finish an untouched cold reconciliation, then inject loss in a separate operation. They do not claim that injection occurred on the first post-boot request.

## Actual results

- 15 qualified native invocations pass across fixed-first, cold-first, cold-continuation, cold-twice and cold-normal-01. Four complete final physical reboot profiles pass. Three warm invocations precede added diagnostics/test tracing alignment; twelve use the final aligned artifacts, with identical production billing logic.
- First and continuation losses trigger a complete reset, expired replies cannot alter state, and a second loss ends safely. The real visible Restore action then recovers all fixture records and signed access.
- Default/sandbox builds pass; 180 JVM results, 28 Python checks and 11 verifier checks pass. Lint has zero errors; exact counts and hashes are in EVIDENCE.json. Updated debug and unsigned-release APKs are archived. Production billing remains disabled and private keys remain absent from packaged APKs.
- AndroidX Test invoked forceEnableAppTracing while tracing 1.0.0 was selected. Debug/sandbox now use 1.2.0; release remains unchanged. The four final cold summaries have no exception classes. This corrects an observed instrumentation error without claiming it caused the historical billing delay. Android's [Trace reference](https://developer.android.com/reference/androidx/tracing/Trace) dates that API to 1.1.0. Amazon's [IAP guide](https://www.developer.amazon.com/docs/in-app-purchasing/iap-implement-iap) describes asynchronous UI-thread callbacks; the deadline and retry policy belong to this client.

## Current blocker and exact resume point

On 29 November, the earlier interrupted environment was restored from its retained journal after authorization. The original fictional User 1 and all Default response settings were visually checked before resuming. Three additional complete reboot profiles then passed.

The next cold-normal-02 profile passed its two pre-boot invocations and rebooted with a real continuation held. USB authorization did not return within 900 seconds. Its post-boot native test did not start. The controller stopped and its verifier shut down. A host reconnect and ADB restart restored discovery, but the Fire still reported unauthorized. Neither app data nor the host key was reset. This incomplete profile is excluded from the fifteen qualified passes.

Cleanup is currently pending: the isolated packages and temporary App Tester fixture may remain on the Fire. The original fixture backup and scoped cleanup journal remain local. Do not start a new controller or overwrite that backup until cleanup succeeds. Once the original device is authorized:

```powershell
python tools/run_billing_sandbox.py --recover-sandbox
```

This verifies device identity, primary APK hash and backup digest before restoring the original fixture/routing and removing only the isolated packages. Then visually restore fictional User 1 and Default settings. Four host tests cover wrong-device refusal, changed-backup refusal, scoped success and preserving the journal after interrupted cleanup. Raw SDK logs and device/receipt identifiers remain local.

34 planned native invocations remain: repeat cold-normal-02 and cold-normal-03, then current-source page failures/retries, initial loss, metadata loss, ordering, in-flight empty/cancel races, happy purchase/cache/tamper and three SDK failures. Earlier repository passes do not substitute for these current-source regressions. Final technical restoration must also be verified. Do not report the planned 49 total or six final reboots as completed.

## Amazon and release

The unpublished free test entitlement names one automatic full-history retry and bounded exhaustion recovery. Saved text and Ready to Submit are verified. On 29 November, the draft, audience 18+, rating Complete, privacy Saved for review, existing GitHub URLs and No releases created were rechecked. No customer strings, layouts, screenshots, permissions or privacy data categories changed.

Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, reviewed launch translations, final publisher/privacy and accessibility listening, and broader device approval remain open alongside the current QA blocker. The conditional submission requirement is unmet. No binary upload, submission, publication or production deployment occurred.
