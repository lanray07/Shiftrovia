# Signing and Apple sandbox checks

The unsigned CI builds and StoreKitTest do not establish signing or live sandbox access. No action in this workflow registers an ID, creates a certificate, installs a profile, sends a build or requests review.

## On an authorised development Mac

1. In ios run `xcodegen generate`. Open Shiftrovia.xcodeproj and choose the existing Apple team for the app, widget and tests. Use a registered test device and an Apple Development identity with a matching private key. Keep keys and profiles out of Git.
2. Check the explicit identifiers `com.Shiftrovia.app` and `com.Shiftrovia.app.widgets`. Both signed targets must include `group.com.shiftrovia.ios`. Confirm the device is covered by both development profiles. Resolve missing registrations with the owner before changing their account.
3. Choose the Shiftrovia scheme and a physical device. Set StoreKit Configuration to None under Run and Test. Build locally. Device builds exclude the local StoreKit file. Run `python3 Scripts/signing.py "/path/to/Shiftrovia.app" --mode development` on the built product. Add `--device` followed by the device identifier to verify exact coverage locally. Keep device identifiers out of shared logs.
4. Inspect the installed widget with a fictional shift, turn on app lock, verify widget redaction and end of Live Activity, then background and authenticate. Confirm the app and widget can read the same App Group before testing private records.
5. For a separately authorised signed distribution archive, inspect the embedded app under Products/Applications using `--mode store`. The checker compares the leaf signing certificate for both targets against each iOS profile and requires the same signer. It verifies local signatures and expected profile fields, not portal revocation, distribution agreements or App Review eligibility. Stop before distribution.

## Before building with manual development profiles

On the development Mac, use the two downloaded profiles for the same device and certificate. Keep both files outside Git. From ios, set DEVICE_UDID locally to the registered device identifier shown in Xcode. Run the following command with the app first and widget second.

```sh
python3 Scripts/signing.py --mode development --device "$DEVICE_UDID" \
  --profiles ~/Downloads/Shiftrovia.mobileprovision ~/Downloads/ShiftroviaWidgets.mobileprovision
```

This checks the iOS platform, expiry, explicit identifiers, signing mode, team, App Group, device coverage and common certificate against valid code signing identities in the Mac keychain. It does not export private keys or install profiles. A certificate listed in the developer portal alone cannot sign a build. If the matching key is on another Mac, use that Mac or obtain approval for a new development identity. Do not revoke other certificates. Xcode automatic signing users can go directly to the signed bundle check above.

Run ShiftroviaReaderTests/SandboxTests/testSignedGroupAccess on the device. It writes and removes an isolated probe file in the shared container. The widget still requires a separate visual check.

## Test with Apple's sandbox

Use an authorised Sandbox Apple Account, a development-signed device build, and the Shiftrovia Premium non-consumable `shiftrovia_premium_lifetime`. Do not enter a production purchase. Confirm metadata and the Paid Apps agreement are ready. Use the UK storefront to check £9.99 and a second storefront to check local pricing.

- Run only ShiftroviaReaderTests/SandboxTests/testSandboxProduct on the test device to fetch the product without a purchase. The lookup requires an available storefront and a positive price. A lookup alone cannot prove that a transaction ran in the sandbox.
- On a clean tester, check empty restore and cancel. Verify no access and that retry remains possible. With connectivity disabled, check the retry path. Reconnect and use a sandbox purchase only after the system confirms the test environment.
- Confirm access after relaunch. In the Test scheme set SHIFTROVIA_VERIFY_SANDBOX_PURCHASE to 1 and run testPreviouslyPurchasedSandboxEntitlement on the purchased tester. It requires a verified, unrevoked sandbox transaction. It never initiates a purchase.
- Check explicit restore on another registered device with the same tester, then interruption, pending approval and refund. Check the open paywall after approval, the free path after revocation, and data retention throughout.
- After a confirmed sandbox refund, disable the purchase flag and set SHIFTROVIA_VERIFY_SANDBOX_REFUND to 1 in the Test scheme. Run testRefundedSandboxEntitlement. It requires a verified revoked sandbox transaction and inactive Premium. Clearing purchase history cannot substitute for a refund.
- Record commit, OS, model, storefront, scenario and pass/fail. Exclude account details, transaction identifiers, receipts and user records. A skipped test is outstanding.

[Apple development profiles](https://developer.apple.com/help/account/provisioning-profiles/create-a-development-provisioning-profile/) · [Apple sandbox testing](https://developer.apple.com/documentation/storekit/testing-in-app-purchases-with-sandbox)
