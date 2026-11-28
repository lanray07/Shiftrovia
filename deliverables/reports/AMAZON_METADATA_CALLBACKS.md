# Product/user metadata callback loss — 28 November 2026

**Scoped metadata result: PASS; commercial release: BLOCKED.** Withholding either genuine product-data or user-data response reproduced an indefinitely busy billing state before correction. The existing restore-page deadline did not cover these separate metadata requests. Independent request-scoped metadata deadlines and a usable Restore retry now close that gap. Exact native logs, the two red reproductions, real RVS outcome summaries, builds and source hashes are in `native-billing-metadata/20261128/EVIDENCE.json`.

## Reproduced failures and correction

Both pre-fix invocations captured actual SUCCESSFUL product and user responses, withheld only the selected response and delivered the healthy counterpart. After more than 40 seconds, busy still did not clear and no recoverable error was reported. These are controlled listener-delivery losses, not fabricated SDK response objects or naturally observed network outages.

Each `load()` request now has its own 30-second deadline and expected SDK request ID. A matching response cancels its deadline. A newer load cancels the earlier jobs; late or superseded responses cannot consume the current request, hide its error or alter the accepted state.

On product timeout, the expired quote/title are removed and purchase cannot proceed without a fresh price. Independently signed access remains active when the SDK user has been confirmed. On user timeout, access becomes inactive and older verification work is invalidated; the stored signed proof is retained so a later authoritative SDK user can revalidate it. No missing callback can invent a proof or grant access.

Restore now retries unhealthy product/user metadata as well as resetting the purchase-history cursor. A newer authoritative user from an accepted store response supersedes an older failed/missing lookup and cancels its obsolete deadline. This prevents an old metadata timeout or delayed callback from undoing a newer verified restore. Product, user and purchase/restore errors remain independently tracked. No new customer-facing strings or screenshot layouts were added; the existing localized error message already directs the user to restore purchases.

## Metadata cases on the Fire

| Case | Verified behavior |
|---|---|
| Product response withheld | Healthy user callback continues; deadline clears busy and quote/title, retains valid signed access and enables Restore. |
| User response withheld | Healthy product callback continues; deadline clears busy and deactivates access while preserving the proof for revalidation. A newer real store user and signed receipt recover access before the held retry user response is delivered. |
| Both responses withheld | Both independent deadlines finish; no quote and no active access remain. |
| Both withheld with no local proof | The proof is explicitly cleared first; timeout cannot grant access or create a proof. Restore obtains a genuine signed entitlement. |
| Overlapping loads | Start a second load after 20 seconds and hold its real responses beyond the first load's deadline. The old deadline cannot fail/finish the newer load. Accept the newer responses, then replay the old ones; accepted state remains unchanged. |

Every timeout case replays expired responses before and during retry and checks that they cannot reinstate price/access or clear errors. The visible Restore button is enabled and actually invoked. Its retry obtains fresh product/user responses and completes real paginated purchase updates with Amazon RVS Cloud Sandbox verification.

Loss is injected on a fresh metadata refresh after a genuine signed baseline. The no-proof case removes that baseline proof before injection. This does not claim loss at the very first listener-registration call, arbitrary account/marketplace transitions or all SDK/transport failure permutations. The cold post-reboot path and earlier billing cases are separately exercised by the regression profiles recorded in the evidence.

The first reboot regression revalidated the signed cache but timed out waiting for history page 1 after page 0 was forwarded. Its cause is unestablished: that run did not record callback timing or whether the request was still current. A diagnostic repeat recorded matching current requests and prompt forwarding for all three pages and passed after a real reboot. Both results are retained. No production deadline or stale-request guard was relaxed, and this repeat does not establish that every cold-start timing is covered.

## Reproduce and isolation

Prepare the ignored sandbox assets and explicit sandbox APKs as described in [AMAZON_BILLING_SANDBOX.md](AMAZON_BILLING_SANDBOX.md), then run:

```powershell
python tools/run_billing_sandbox.py --metadata-loss-flows
```

Use `--metadata-loss-case product`, `user`, `both`, `uncached-both` or `overlap` for one case. These metadata flags do not reboot the device. The separate boot regression explicitly uses the existing boot profile. Tests use the isolated `com.shiftrovia.app.sandbox`, official App Tester, fictional User 3, SDK 3.0.9 and a local pinned TLS verifier calling actual RVS Cloud Sandbox. The original routing/fixture/reverse mappings and fictional User 1 are restored, isolated packages are removed and the primary installed APK remains unchanged. No real payments or real-account lookup are performed. Raw user/receipt/boot identifiers and private keys are excluded from delivery.

Amazon describes asynchronous metadata requests and their corresponding listeners in the [IAP implementation guide](https://www.developer.amazon.com/docs/in-app-purchasing/iap-implement-iap). The 30-second recovery policy is this app's implementation, not a claimed Amazon delivery guarantee.

## Amazon draft and release gate

The unpublished free test entitlement description now explicitly includes product-data and user-data callback loss. Reload confirmed the exact saved wording and Ready to Submit. Main Release Tracks remains No releases created; audience is 18+, rating Complete and privacy Saved for review with the existing GitHub URLs. Privacy answers and consumer media remain unchanged.

Production SKU/pricing/verifier infrastructure and signing, paid live-store/DevTest/DRM, approved launch translations, final publisher/privacy assessment, spoken-output/TalkBack review and broader device approval remain incomplete. The submit-only-if-all-required-jobs-are-complete condition is not met. No binary upload, IAP/app submission, publication or production deployment occurred.
