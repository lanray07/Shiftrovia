# Purchase-update pagination and callback ordering — 28 November 2026

**Scoped Fire result: PASS; commercial release: BLOCKED.** Actual App Tester history returned three SDK pages containing 10, 10 and 2 receipts. A controlled reverse delivery of two unchanged real SDK responses reproduced an entitlement regression before the fix and passed afterward. No SDK response objects or receipt claims were fabricated. See `native-billing-pagination/20261128/EVIDENCE.json` for exact builds, source hashes, executed checks and remaining gates.

## Reproduced defect and correction

The earlier listener accepted purchase-update callbacks without checking which request was current. The test captured an older active-history response for fictional User 1, then obtained a newer genuinely empty response for fictional User 2. Delivering the empty response first and the older active response second reinstated Premium. The retained before-fix native failure specifically catches that incorrect grant.

The listener now correlates user, product, purchase and update callbacks with the request IDs returned by the SDK. Accepted IDs are consumed before processing; duplicate and superseded responses are ignored. A paginated restore records each continuation's ID and keeps Restore busy through the final page and its outstanding receipt verification. Product callbacks cannot prematurely finish that operation. Errors remain latched independently of successful receipt work. Proof generations invalidate superseded HTTP work, while generation-scoped queue entries let a new restore verify a receipt that an older restore was already checking. Store-user authority follows operation order rather than callback arrival order.

The ordering regression delivers **unchanged genuine SDK objects at the listener boundary in a controlled order**. It does not claim naturally observed Amazon network reordering or coverage of every possible callback permutation. After the fix, the newer empty result removes the proof and the delayed older active callback cannot start new verification or grant access.

## Genuine multi-page history

The controller temporarily merges 21 distinct, free ENTITLED fixture SKUs into the local App Tester JSON. These fixtures belong to isolated `com.shiftrovia.app.sandbox` and fictional User 3; each successful fixture purchase is fulfilled. They are local App Tester records, not products created in the public Amazon catalog. The history also contains that user's actual free Premium entitlement.

The native test requires an actual `hasMore=true` first response and fails if the provider does not paginate. Observed pages were **10 / 10 / 2**, with Premium on the first page and all 21 unique fixture SKUs recovered. Each actual continuation is held while the preceding receipt-verification queue drains. Restore remains busy. A real product/user reload interleaved after the first page also leaves Restore busy. The final page and signed verification complete with active access; replaying the consumed first page neither reopens Restore nor starts another continuation.

Amazon documents asynchronous responses, request IDs and `getPurchaseUpdates(false)` continuation after a reset request in its [IAP implementation guide](https://www.developer.amazon.com/docs/in-app-purchasing/iap-implement-iap). Receipt ordering is not guaranteed, as described in the [IAP FAQs](https://www.developer.amazon.com/docs/in-app-purchasing/iap-faqs). This run proves the specific observed history and controlled ordering cases; it does not certify arbitrary history sizes, pagination failures, process death, background reconciliation or every ordering of pages and cancellations.

## Regressions and isolation

The final production code also passed the six-invocation empty/in-flight profile, the original purchase/cancel/duplicate/restore/signed-cache/tamper workflow, and the forced user-failure case. The same-user empty and cancellation cases hold real Amazon Cloud Sandbox-verified replies until after the authoritative SDK state is observed, then check that drained work cannot reactivate access. An initial checkout regression attempt correctly returned ALREADY_PURCHASED because its test entitlement was already owned; it failed the test's fresh-purchase precondition. After the scoped cancellation profile, the unchanged full checkout test passed with a genuinely new SUCCESSFUL purchase. Both records are retained.

The test controller restores fictional User 1, original sandbox routing, the original JSON byte for byte and reverse mappings, then removes only the isolated app/test packages and stops the loopback TLS verifier. The primary installed APK hash remains unchanged. User 3's test-only ledger is retained for repeat testing; unrelated application records are untouched. Raw receipt/user identifiers, App Tester binaries/disassembly, screenshots containing IDs and private keys are excluded from delivery. Default APKs contain no sandbox trust configuration or billing keys and keep production billing disabled.

## Reproduce

Prepare the ignored sandbox assets and build the explicit sandbox variants as described in [AMAZON_BILLING_SANDBOX.md](AMAZON_BILLING_SANDBOX.md), then run one controller at a time:

```powershell
python tools/run_billing_sandbox.py --pagination-flows
python tools/run_billing_sandbox.py --ordering-flows
python tools/run_billing_sandbox.py --race-flows
```

The device driver targets the observed KFTRWI Android 9 landscape layout and official App Tester. Race-profile per-transaction actions require visual review and local acknowledgement. Use the isolated sandbox package only. The local verifier calls real RVS Cloud Sandbox and signs locally; it is not a production billing deployment.

## Amazon draft and conditional submission

The unpublished free test entitlement description now explicitly includes purchase-update pagination and reordered SDK callbacks. Reload confirmed the exact saved text and **Ready to Submit**. Main Release Tracks still says **No releases created**. No binary was uploaded, and no IAP/app submission or publication occurred. The consumer screenshots remain appropriate: this change adds no new customer-facing text or layout assets.

The user's latest instruction permits submission **if all jobs are completed**. That condition is not met. Production SKU/pricing, receipt-verifier hosting/secrets, publisher signing, live-store/DevTest/DRM and paid-flow verification, approved launch translations, final privacy/publisher review, spoken-output/TalkBack review and broader device QA remain open. Once the privacy section finished loading, it confirmed collection/transfer Yes, Saved for review, account creation No, data deletion Yes and the existing GitHub privacy/deletion URLs. Audience remains 18+ and content rating Complete. No privacy answers were changed. The free test catalog draft's readiness badge does not certify the commercial app.
