# Amazon submission — 2 December 2026

**App: Submitted. Premium IAP: Approved.** These statuses were observed in the authenticated built-in browser after the final actions; neither an upload nor a click alone is treated as submission evidence. App approval/public availability has not been observed.

The owner's new instruction, “finish up and submit”, supersedes the earlier hold on app and IAP submission. The owner separately confirmed the full import/export/encryption declaration and authorized its acceptance at action time. The release was submitted with the console's 100% full-release option; staged rollout was unavailable below 10,000 users. No publishing date was specified.

## Submitted artifacts

- App: com.shiftrovia.app, 0.4.4, version code 8, compile/target 36, minimum 26.
- Release ID: amzn1.devportal.apprelease.f5a1f0ff226f4d7e95b34c8ed767a782.
- Candidate: `android16-runtime/20261202/shiftrovia-0.4.4-android16-amazon-upload-unsigned.apk`, SHA-256 `47d1e59568220cdf94947210d804840978aabd2d9762d6eb14135fb34d007f96`.
- Retained device scope: 12 Fire tablets; no Fire TV or Automotive selections. This is availability configuration, not certification of all 12 models.
- Commercial entitlement: `shiftrovia_premium_lifetime`, GBP 4.99 base price, Submit to Test and Live, Approved Dec 2, 2026. The separate sandbox item was not submitted.

The final reviewer text explicitly disclosed that production-service purchase/restore and Amazon-distributed signing were unverified. Its 927-character value and a Last saved indicator were visible before submission. Export compliance was checked after owner confirmation. The release-tracks row then changed from Not Submitted to **Submitted**, with a Cancel Release control.

App setup language declarations were aligned with implemented languages offered by the console: Arabic, Chinese, Dutch, English, French, German, Hindi, Italian, Japanese, Korean, Polish, Portuguese and Spanish. The privacy answer was set to Yes and the GitHub PRIVACY.md URL supplied; existing no-account, local-deletion, adult audience and completed content-rating answers were observed. Existing localized screenshot assets were retained. No UI/source change required screenshot regeneration in this checkpoint.

## Validation and remaining work

The submitted binary is unchanged from the [Android 16 validation milestone](ANDROID16_READINESS.md): 33 Android 16 and 25 Fire native checks, three fresh authentic App Tester restore checks, plus two repeated layout cases passed. These are historical results for that exact artifact, not newly executed production purchases. Documentation/configuration checks for this checkpoint are recorded separately in [submission evidence](../amazon-submission/20261202/EVIDENCE.json).

Submission is not a claim that all acceptance criteria are complete. Production paid receipt/restore, cancellation/revocation, authentic Amazon distribution signing, wider hardware coverage, human screen-reader/listening and competent launch-language/privacy review remain open. The live-IAP prerequisite is now resolved. DevTest still requires an appropriate ECDSA signing identity and authorized testers; no new key, certificate registration or tester grant was created. Existing keys labelled for other applications were not reused. The installed primary Fire app/data were not modified.

Owner follow-up for DevTest: approve an owner-controlled EC test-signing identity and its Amazon registration, then identify the Fire's actual Amazon tester account and confirm the tester is 18+, consents to Amazon communications and may have their name/email shared with Amazon. The public support address must not be assumed to be that account. Publisher/controller and final privacy/launch-language reviews also remain outstanding. No additional owner action is needed to repeat the completed submission.

The older reports' unsubmitted/hold statements are historical and superseded by this checkpoint. Do not overwrite their immutable evidence with the new status.
