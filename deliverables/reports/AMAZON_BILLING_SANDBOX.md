# Amazon billing sandbox verification — 28 November 2026

**Scoped result: PASS on the connected Fire KFTRWI / Android 9 API 28. Commercial release remains BLOCKED. Nothing was submitted or published.**

## Console setup

Created the free, test-only entitlement draft `com.shiftrovia.premium.sandbox`, titled **Shiftrovia Premium Sandbox Test**. Its English U.S. display title, explicit test-only description and original 512px/114px icons are saved. Reload showed **Ready to Submit**; **Submit IAP was not clicked**. This is neither a paid commercial SKU nor a live catalog product. App Tester reads a separate local JSON fixture; its successful product callback does not establish catalog propagation from the draft.

Downloaded the app's existing Amazon **public** authentication key; no credentials were created or rotated. The public key hash is in the run provenance. Generated a local RSA signing key and a seven-day localhost TLS certificate under ignored `.tools/billing-sandbox/`. Private keys, receipt IDs, fake user IDs and unrelated tester fixtures are excluded from delivery and Git. No production shared secret was needed: Amazon permits any nonempty string in RVS Cloud Sandbox.

The main app draft was reread: U.S. description/media Complete, audience restricted to 18+, content rating Complete, privacy Saved for review, and existing GitHub support/privacy/deletion URLs retained. Release Tracks explicitly says **No releases created!**. The language checkboxes currently show English and Spanish; this observation does not certify editorial support. Other locale completion/hash evidence remains in the existing localization reports. No app binary or sandbox APK was uploaded to Amazon.

## Actual execution

Ran `SandboxBillingTest.sdkPurchaseCancelDuplicateRestoreAndSignedCacheAreRealSandboxFlows` against Amazon Appstore SDK **3.0.9**, installed Amazon App Tester **3.0.200459.0_3080810**, and real HTTPS Amazon RVS Cloud Sandbox. One instrumentation test passed, comprising these seven checkpoints:

| Checkpoint | Observed result |
|---|---|
| Product and fictional user | Real SDK `SUCCESSFUL` callbacks; price supplied by App Tester |
| Cancel checkout | App Tester Cancel returned `purchase:FAILED`; no entitlement granted |
| Purchase | App Tester Get Item returned `purchase:SUCCESSFUL`; Premium activated only after Amazon verification and a valid server signature |
| Duplicate purchase | A second test checkout returned `purchase:ALREADY_PURCHASED`; the production callback requested restore |
| Explicit restore | Local proof cleared in the isolated app, then the actual Restore button received `updates:SUCCESSFUL` and recovered verified access |
| Persisted proof | A fresh billing instance revalidated the signed cache against the SDK's user callback |
| Tampered proof | A corrupted local signature was rejected after another successful user callback |

Three real Amazon sandbox receipt requests returned HTTP 200. Each matched the expected receipt, SKU and ENTITLED type; each produced a signed active assertion. The test observes and forwards SDK response objects to the production billing class; it does not construct responses or invoke fabricated callbacks. Purchase and restore use the production Premium panel and billing implementation. Cancellation is represented by Amazon's FAILED status, not an invented cancellation enum.

An initial run exposed a real integration issue: a purchase timestamp slightly ahead of the verifier clock was rejected. The verifier now allows at most five minutes of skew for an otherwise Amazon-verified purchase, matching the client's existing assertion-clock tolerance. Receipt/SKU/type/environment/signature checks remain required; larger future dates and malformed dates are rejected. Eleven synthetic Node tests cover this boundary and existing validation. The sanitized initial rejection is retained alongside the successful run.

## Isolation and restoration

The new Gradle `sandbox` build type uses application ID `com.shiftrovia.app.sandbox`, test-only SKU, `RECEIPT_SANDBOX=true`, and `https://localhost:8443/verify`. Only that variant receives generated public assets and the localhost certificate. Its network security configuration trusts that certificate only for localhost. System trust, TLS validation and production manifest settings are not weakened.

The controller temporarily set `debug.amazon.sandboxmode=debug`, merged the new SKU with the original App Tester JSON, and created one ADB reverse mapping to a TLS listener bound to PC loopback. Its finally block restored the exact original JSON bytes and routing property, removed the mapping, stopped the listener and removed the isolated app/test packages. The main app APK hash was unchanged. No command cleared or reinstalled the main app or App Tester, and unrelated tester transactions were retained. The newly created fictional Shiftrovia transaction remains in App Tester; repeat a fresh-purchase run only after deleting that specific sandbox transaction in Manage Transactions, never Delete All.

The isolated app sent only App Tester's fictional user/receipt IDs to the local verifier; that verifier sent those IDs to Amazon's cloud sandbox. No shift, salary, payslip, employer or attachment records were used or transmitted. Provider payload/retention findings from earlier reports remain unchanged. Production privacy declarations were not weakened because a test passed.

## Reproduce

Use one authorized Fire device and an installed official Amazon App Tester. Obtain the existing app public key through Amazon's console. Keep all generated material under ignored `.tools/`.

```powershell
python -m pip install -r requirements-dev.txt
python tools/prepare_billing_sandbox.py --directory .tools/billing-sandbox/generated --amazon-public-key .tools/billing-sandbox/AppstoreAuthenticationKey.pem
./gradlew.bat :app:assembleSandbox :app:assembleSandboxAndroidTest '-PbillingSandboxDir=D:/App Projects/Shiftrovia/.tools/billing-sandbox/generated' -PbillingSandboxTests=true --console=plain
python tools/run_billing_sandbox.py
```

Use a fresh directory to replace expired test certificates; the generator refuses to overwrite an existing signing key. The controller is a Windows/ADB developer tool and refuses preexisting sandbox installs/reverse mappings. It requires a fresh transaction state for this SKU, App Tester overlay permission and network access to Amazon. It never selects a production checkout. Default debug instrumentation remains the default unless the explicit sandbox test property is supplied.

## Evidence and remaining gates

`native-billing-sandbox/20261128/` contains sanitized SDK events, RVS outcomes, instrumentation/build logs, restoration proof, exact isolated APKs, console status excerpts and SHA-256 provenance. These APKs are local test builds with expiring local trust; do not upload them as store releases. Existing 0.4.4 production/development artifact provenance and screenshots are retained separately; no customer-facing UI changed in this pass. The default debug APK is byte-identical to the delivered APK. The newly built unsigned release differs from the historical artifact only in META-INF/version-control-info.textproto (Git source metadata); the historical artifact is preserved. Default JVM results remain 180 passing, and lint reports zero errors, 144 warnings and one information finding.

- [x] Unpublished test entitlement and existing public key obtained.
- [x] Actual App Tester SDK product/user/purchase/restore callbacks and real cloud sandbox verification.
- [x] Cancel, duplicate purchase, restore, cached proof and tamper rejection on Fire.
- [x] Default debug/release isolation and local regression checks; see run provenance.
- [ ] Production-store/DevTest callbacks, DRM and live catalog behavior remain untested.
- [x] Scoped App Tester cancellation/revocation and SDK FAILED/INVALID_SKU cases are now verified in AMAZON_REFUNDS_FAILURES.md. Paid production refunds, broader concurrency/pagination stress and live-store behavior remain open; the empty-list and controlled verification races are now covered in AMAZON_EMPTY_INFLIGHT.md; existing verifier units cover cancellation and HTTP 410.
- [ ] Paid commercial product/pricing, production shared secret/signing infrastructure, deployed HTTPS verifier, fulfillment dashboard review and publisher signing remain open.
- [ ] Existing professional localization, accessibility listening review, provider privacy and broader compatibility gates remain open.

Amazon documents that [App Tester intercepts SDK calls](https://developer.amazon.com/docs/in-app-purchasing/iap-testing-overview) and [RVS Cloud Sandbox verifies its test receipts](https://developer.amazon.com/docs/in-app-purchasing/rvs-cloud-sandbox). [DevTest requires submitted, live IAP products](https://developer.amazon.com/docs/app-testing/get-started-appstore-devtest-iap). That requirement conflicts with the instruction not to submit, so DevTest was not activated. This result is authentic **sandbox SDK behavior**, not production-store certification.
