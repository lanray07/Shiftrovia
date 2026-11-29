# Current 0.4.4 draft image operation

All 88 refreshed screenshots are saved across Amazon's 11 media locales, eight per gallery in canonical order. A fresh draft reload confirmed persistence; downloaded gallery files match all 88 local originals by SHA-256. All 11 media locales and 15 description locales show Complete. This confirms draft field completion, not release approval. No binary upload, submission or publication occurred. See AMAZON_UPLOADS_0.4.4.json for asset IDs and hashes.

## Current 0.4.4 policy draft

Adults 18+ only is saved. All 13 content-rating answers show Complete. Privacy is Saved for review, with all 39 types and 78 collection/transfer answers verified after a reload. No account creation; local data deletion is Yes with direct GitHub instructions. See [saved answers and rationale](AMAZON_POLICY_REVIEW.md) and AMAZON_POLICY_0.4.4.json. Publisher/provider review and commercial release gates remain open. No questionnaire submission, release submission or publication occurred.

The report below describes the previously completed 0.4.3 draft update and is retained as historical evidence.

# Amazon draft and regional localization

Checked 28 November 2026 in the live Developer Console. No binary upload, release submission, publication or distribution agreement acceptance occurred.

## Saved draft fields

App title: Shiftrovia - Shift Planner and Pay Tracker. Category: Productivity / Calendars. User-provided public support email saved in Amazon only. Support URL: https://github.com/lanray07/Shiftrovia/blob/main/SUPPORT.md. Development privacy notice URL: https://github.com/lanray07/Shiftrovia/blob/main/PRIVACY.md. The proposed audience is adults 18+, but the current draft does not show a persisted audience selection; this remains open alongside the unfinished content-rating questionnaire. Optional SKU remains blank. Pricing/availability defaults are provisional, not a commercial launch decision.

## Regional coverage

The live description selector offers 15 locales; all 15 description drafts show Complete. This means required fields are filled, not editorial or legal approval. Metadata includes a localized title, short description, five feature bullets and a factual long description. Keyword candidates remain in GitHub for review; no ranking/search-volume claim is made.

| Listing locale | Description | Media selector |
|---|---|---|
| English (U.S.) | Filled | Offered |
| English (U.K.) | Filled | Offered |
| English (Australia) | Filled | Offered |
| English (India) | Filled | Offered |
| German | Filled | Offered |
| Spanish | Filled | Offered |
| Spanish (Mexico) | Filled | Offered |
| French | Filled | Offered |
| Italian | Filled | Offered |
| Japanese | Filled | Offered |
| Portuguese (Brazil) | Filled | Offered |
| Dutch (Netherlands) | Filled | Not offered in this draft |
| Polish (Poland) | Filled | Not offered in this draft |
| Portuguese (Portugal) | Filled | Not offered in this draft |
| Swedish (Sweden) | Filled | Not offered in this draft |

All 24 preview locale packages are retained in store-assets, including eight actual localized native screenshots per locale. India English and Mexican Spanish have their own native capture sessions, rather than translated text over English UI. Test fixtures deliberately use GBP and a London payroll period; this illustrates a saved record and does not claim local payroll/tax coverage. The draft explicitly says English U.S. media is the fallback where localized media cannot be supplied. Do not assume a locale equals a country or expand supported-device claims from a storefront selection.

The public [Amazon localization guide](https://developer.amazon.com/docs/app-submission/distribute-your-app-internationally) currently lists 13 storefront localizations. The live console additionally offers UK English and Mexican Spanish descriptions, while its media dialog offers 11 locales. The console observations above govern this draft. Verify again before release. App interface languages and storefront locales are separate; non-English UI remains a translation preview pending financial/editorial/accessibility review.

## Outstanding declarations and release gates

The 13-field content-rating questionnaire is Complete and the user-data declaration is Saved for review. Installed speech providers, commercial receipt SDK/verifier configuration and export behavior still require final release-specific disclosure review. No child-directed certification was accepted. Public privacy/support documents are development notices and require final publisher review. Commercial SKU/pricing/IAP, reviewed launch languages, Fire hardware/provider compatibility and publisher signing remain pending. No Fire TV compatibility or TV media is declared.

## Asset validation and upload status

Generated and structurally verified 192 screenshots across 24 native locale sessions, including English India and Mexican Spanish. Every composition has source-capture and output hashes tied to source 7d7e1da26410b89b4f8975b4c0d5dddd9950e2b4 / run 46141158015. Original 512px and 114px tablet icons were observed saved in the draft.

The known Japanese gross/underpayment errors and audited English payroll leakage are corrected. All 428 strings have protected AI editorial wording in each of ten variants (4,280 values), plus Mexican Spanish overrides. Native-speaker, financial/editorial, accessibility and device approval remain pending; translation-preview banners remain. See LOCALIZATION_FIXES.md. General Language Support remains English pending final launch-language approval; localized draft descriptions and images do not certify release support.

All 11 offered media locales show Complete and were individually checked to contain eight saved thumbnails (88 total). The 0.4.3 navigation/readability changes affect every composition, so this pass replaced all 88 images in ordered batches of 3, 3 and 2. No old images were retained. Australian English encountered a Server Busy interruption; the existing draft was recovered through the portal/app list, its three persisted images were confirmed, and the remaining five were uploaded without duplication. Final locale-by-locale counts passed. All 15 description locales still show Complete; regenerated factual metadata remained unchanged. AMAZON_UPLOADS.json records the counts and immutable source/run.

Dutch, Polish, Portuguese (Portugal) and Swedish image slots were not offered; their eight-image sets remain in GitHub. All 192 normal-scale compositions were regenerated from the passing source. Native evidence also retains 12 large-text comparison configurations and one rotated-form capture, alongside the 45 localized salary/setup QA captures. See ACCESSIBILITY_LAYOUTS.md. No binary upload, release creation, submission or publication occurred.


## Current provider verification supplement — 28 November 2026

All 15 live description locales now include a localized statement that voice input is not available on every Fire tablet and text input remains available. Each complete description was reread after reload and matched the expected original text plus the new paragraph. See AMAZON_VOICE_DESCRIPTION_UPDATES.json. Six native Fire provider/privacy tests passed; see PROVIDER_PRIVACY.md. Privacy remains Saved for review with the existing conservative categories; the test does not certify provider network/retention behaviour. No binary or questionnaire/release submission or publication occurred.


## Current bounded network/store supplement

All 15 description locales now additionally state that the speech provider's privacy terms apply to offline voices. Complete descriptions were compared after reload and local preview metadata updated; professional editorial review remains pending. See AMAZON_NETWORK_DESCRIPTION_UPDATES.json. Privacy remains Saved for review, with categories retained conservatively. Seven Fire native tests and 18 Python checks passed; accounting and installed-store permission-boundary findings do not establish authentic SDK callback or retention behaviour. See PROVIDER_NETWORK_STORE.md. No submission or publication occurred.


## Unpublished test entitlement and actual SDK sandbox supplement

Created the free test-only entitlement com.shiftrovia.premium.sandbox with English U.S. title/description and original 512px/114px icons. Reload showed Ready to Submit; Submit IAP was not clicked. The existing app public key was downloaded without creating or rotating credentials. App Tester uses a local fixture independent of this unpublished catalog draft.

Actual Fire SDK/App Tester cancellation, purchase, duplicate purchase and restore passed through the production billing code and a local TLS verifier calling real Amazon RVS Cloud Sandbox. Signed-cache reload and tamper rejection also passed. Production commercial billing stays disabled; no production secret was accessed. See AMAZON_BILLING_SANDBOX.md and native-billing-sandbox/20261128/.

The main draft was reread: U.S. description/media Complete, 18+ audience selected, content rating Complete, privacy Saved for review, and existing GitHub URLs retained. Release Tracks explicitly says No releases created. Current General Information language boxes show English and Spanish; no language-support changes were made in this pass and this selection does not replace editorial review. Earlier English-only observations are historical. No store binaries, DevTest, Live App Testing, IAP submission or publication were activated.


## Cancellation/failure draft update

The existing unpublished test entitlement description now covers purchase, restore, cancellation/revocation and SDK failure verification, explicitly says no real payment, and retains the no-public-sale/production-disabled wording. Reload showed Ready to Submit; Submit IAP was not clicked. The sandbox's nine matrix phases and original workflow passed across ten qualified instrumentation invocations; see AMAZON_REFUNDS_FAILURES.md for callback-order and cancellation fixes, raw evidence and explicit limits. An optional empty-receipt-list step was stopped because cancelled rows lacked individual Delete controls; no unrelated tester history was deleted. No production paid refund or live catalog result is implied. Existing privacy/listing declarations remain conservative. No APK/release upload, submission or publication occurred.


## Empty-list and held-verification draft update

The unpublished entitlement description now explicitly includes empty-receipt restore and cancellation during held verification, alongside purchase/restore/SDK failure testing. No real payment/public sale and production-disabled statements remain. Reload confirmed the exact saved text and Ready to Submit. Submit IAP was not clicked; no app binary/release upload or publication occurred. Eight scoped native invocations passed; see AMAZON_EMPTY_INFLIGHT.md for the late-response fix, same-user empty-list race and cancellation race. Consumer language/media/privacy declarations were retained conservatively.


## Pagination and callback-order draft update

The unpublished free test entitlement description now includes purchase-update pagination and reordered SDK callbacks. Exact saved text and Ready to Submit were verified after reload. Main Release Tracks still says No releases created; audience 18+, content rating Complete, privacy Saved for review, collection/transfer Yes, account creation No and data deletion Yes remain saved with GitHub URLs. No privacy answers were changed. See AMAZON_PAGINATION_ORDERING.md and native-billing-pagination/20261128/.

The latest instruction authorizes submission only if all jobs are complete. Production billing/verifier/signing, paid/live-store/DevTest/DRM, approved translations, final publisher/privacy/accessibility and broader device QA remain open. That condition is unmet; no IAP/app submission, binary upload or publication occurred. The billing changes add no screenshot text or layout changes; existing consumer assets are retained.


## Restore-recovery draft update

The unpublished test entitlement description now also names page failures/retries and interrupted restores. Exact text and Ready to Submit were confirmed after reload. Main Release Tracks still says No releases created; audience remains 18+, rating Complete and privacy Saved for review, with existing GitHub support/privacy/deletion URLs. No consumer metadata/privacy answers or images changed. See AMAZON_RESTORE_RECOVERY.md and native-billing-recovery/20261128/ for actual failures, corrections, test limits and new APKs.

Conditional submission is not eligible: production SKU/pricing/verifier/signing, paid live-store/DevTest/DRM, reviewed launch translations, publisher/privacy assessment, accessibility listening and broader device QA remain open. No binary upload, IAP/app submission or publication occurred.


## Initial-callback and device-reboot draft update

The unpublished test entitlement description now includes initial callback loss and device-reboot recovery. The portal returned Server Busy and the first edit did not persist. After recovery, the description was saved again and reread after reload; exact text and Ready to Submit were confirmed. Main Release Tracks remains No releases created; audience 18+, rating Complete and privacy Saved for review remain saved with existing GitHub URLs. No customer-facing metadata/privacy answers or screenshots changed.

See AMAZON_BOOT_RECOVERY.md and native-billing-boot/20261128/EVIDENCE.json. Ten final-source native invocations passed; the earlier successful boot run is archived separately. Production commercial billing/signing, paid/live-store/DevTest/DRM, approved translations, publisher/privacy/accessibility and broader device requirements remain incomplete. Conditional submission is ineligible; no binary upload, IAP/app submission or publication occurred.


## Product-data/user-data callback-loss draft update

The unpublished test entitlement description now explicitly includes product-data and user-data callback loss. Exact saved wording and Ready to Submit were verified after reload. Main Release Tracks remains No releases created; audience 18+, rating Complete and privacy Saved for review remain saved with existing GitHub URLs. Consumer screenshots and privacy answers are unchanged because these changes add no strings, layouts or data collection.

See AMAZON_METADATA_CALLBACKS.md and native-billing-metadata/20261128/EVIDENCE.json. Twenty-nine qualified native invocations passed, with pre-fix metadata failures and a separate intermittent reboot failure retained honestly. Production billing/signing, paid live-store/DevTest/DRM, approved translations, publisher/privacy/accessibility and broader device approval remain incomplete. The conditional submission requirement is unmet. No binary upload, IAP/app submission or publication occurred.


## Repeated cold-start restore investigation

The unpublished free test-entitlement description now includes repeated cold-start restores and late page replies after device reboot. Exact wording and Ready to Submit were confirmed after reload. Release Tracks remains No releases created; audience 18+, rating Complete and privacy Saved for review remain saved with existing GitHub URLs. No consumer assets/privacy answers changed.

See AMAZON_COLD_RESTORE.md and native-billing-cold-start/20261128/EVIDENCE.json. Five hardware reboots and 21 native invocations passed, including two injected expired-reply/visible-retry paths. The original intermittent failure did not recur naturally and its cause remains unproven. Production commercial/signing, paid live-store/DevTest/DRM, approved translations, publisher/privacy/accessibility and broader device gates remain open. No submission, binary upload or publication occurred.


## Automatic restore retry draft — authorization checkpoint

The unpublished free test entitlement now names one automatic full-history retry and bounded retry-exhaustion recovery. Exact wording and Ready to Submit were confirmed after reload; main Release Tracks remains No releases created. Audience 18+, rating Complete, privacy Saved for review and existing GitHub URLs remain saved. Consumer app UI/listing text and images are unchanged.

The implementation passes its warm regression and the first final aligned cold profile. The next reboot lost USB debugging authorization, so its post-boot native test did not start; remaining final QA, cleanup verification, artifact packaging and GitHub delivery are pending. The technical cleanup journal and original fixture backup are retained for recovery on the original authorized Fire. No submission/publication occurred; commercial release gates remain open.


## 29 November — bounded retry checkpoint verification

Saved test-only retry wording and Ready to Submit rechecked. Audience 18+, rating Complete, privacy Saved for review, GitHub URLs and No releases created remain visible. No customer text, image or privacy-answer changes were needed. The implementation has 15 qualified native passes/four complete final reboot profiles; 34 planned regressions and latest technical cleanup remain pending after USB authorization failed on the next reboot. See AMAZON_BOUNDED_RESTORE.md for exact evidence and recovery steps. Commercial release gates remain open and conditional submission is ineligible. No submission, publication or binary upload occurred.


## Bounded automatic restore recovery

The unpublished free test entitlement now includes one automatic full-history retry and bounded retry-exhaustion recovery. Reload confirmed the exact text and Ready to Submit; Release Tracks remains No releases created. Audience 18+, rating Complete, privacy Saved for review and existing GitHub URLs remain saved. No customer-facing text, screenshots, permissions or privacy data categories changed.

See AMAZON_BOUNDED_RESTORE.md and native-billing-reboot-trace/20261128/EVIDENCE.json. The old client fails the new one-loss test; the correction passes warm/cold retry and exhaustion cases. 49 qualified native invocations and six cold reboot profiles pass, with a separately failed initial startup-readiness attempt and diagnostic failures retained. The startup observation remains an open release gate. Production billing/signing, paid-store/DevTest/DRM, approved translations, final publisher/privacy/accessibility and broader device gates remain open. No binary upload, submission or publication occurred.


## 29 November — initial metadata readiness retry

The unpublished free test entitlement now names one bounded initial-metadata retry alongside bounded history recovery. Saved text and Ready to Submit were verified after reload. Main No releases created, audience 18+, rating Complete, privacy Saved for review and existing GitHub URLs remain saved. Consumer metadata, assets and privacy answers are unchanged.

The old client fails the new initial-loss regression; the corrected client passes 61 qualified native invocations and three fixed-build cold profiles. Technical cleanup is complete. See AMAZON_STARTUP_READINESS.md for exact bounds and the retained historical attribution limitation. Commercial and broader device/provider approval remain open; no binary upload, submission or publication occurred.
