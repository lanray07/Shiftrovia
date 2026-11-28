# Amazon audience, content rating and privacy draft — 0.4.4

Checked 28 November 2026 against tested application source `f55b5c55aee4906caa68fafedfce25b2eba3c5cb` and the current unconfigured release BuildConfig. No app code, binaries, screenshots, billing configuration or release state changed. No questionnaire submission, release submission, publication or legal acceptance occurred.

## Saved and verified

- Target audience: restricted, **18+ only**. This is the intended audience for a work/pay record utility; it is separate from Amazon's maturity rating. No age verification or access restriction inside the app is claimed.
- Content questionnaire: **Complete**, all 13 answers reread after reloading. Seven subject-matter categories are None; Academic is No. Personal information is Yes because the app accepts private financial records and optional speech. Advertising, gambling, location detection and public user-generated content/user communication are No. Private notes, attachments and editable enquiries have no publishing feed or user messaging service. No assigned maturity rating is displayed in App Setup, so none is invented.
- User data privacy: **Saved for review**, top-level collection answer Yes. All 39 data types, 78 collection/transfer answers and selected purposes were reread after reloading. This is draft completion, not Amazon approval.
- Account creation: No. Data deletion: Yes, linked to the actual local deletion instructions at [Privacy / Delete your data](https://github.com/lanray07/Shiftrovia/blob/main/PRIVACY.md#delete-your-data). No remote deletion service or account-removal flow is claimed.

## Behaviour and interpretation

The draft discloses on-device information as collection rather than assuming all local data is exempt. Only App functionality is selected for each of the six collected types. The table below is the saved result, not a claim that private financial records are uploaded to the publisher.

| Collected type | Actual use and boundary |
|---|---|
| Other financial info | Manually entered wages, rates, salary, payslip figures and comparisons; app-private Room database. |
| Photos | User-selected JPEG/PNG attachments; encrypted local document vault. No photo-library scan or broad media permission. |
| Voice or sound recordings | Optional utterance delegated to an installed speech-recognition provider after a prominent notice and explicit Start listening. The provider may use a network service. Shiftrovia does not save audio recordings. |
| Other user-generated content | Private labels, notes and assistant requests handled on device; no public feed or remote AI. |
| Files and doc | User-selected PDF/image documents and user-requested encrypted backups; private local processing and explicit document-provider export. |
| Calendar events | Shift/planning dates entered into the app and explicit ICS exports. No reading of the device's system calendar or location service. |

Third-party transfer is No for all types under the user-initiated disclosure exception described in [Amazon's User Data Privacy Policy](https://developer.amazon.com/docs/policy-center/user-data-privacy): dictation starts after provider disclosure, exports require explicit user action, and financial speech requires an offline-capable TTS voice. This does not assert that every independently installed provider stores nothing or has no independent identifiers/telemetry. Provider-specific behaviour must be reviewed on the intended release devices before submitting these declarations.

Other categories are No for the current configuration. No mandatory identity/account fields, contacts, location access, advertising or analytics SDK is implemented. Imported documents can contain personal information, but their contents are not extracted into identity fields or sent to a publisher service. App help search and assistant parsing are local. Store receipt/user IDs and purchase history are excluded from current collection because the delivered release has empty SKU and verifier settings and billing returns before registering its listener when unconfigured. Enabling billing changes the disclosure scope and requires a new review, including service retention and hosting. The presence of INTERNET permission alone does not establish a data transfer.

## Source evidence

- `app/src/main/AndroidManifest.xml`: permissions, cleartext prohibition and automatic-backup exclusion.
- `app/src/main/java/com/shiftrovia/app/Voice.kt`, `ui/AssistantUi.kt`, `ui/Ui.kt`: recognition notice, provider intent, offline financial TTS, local privacy/deletion control.
- `app/src/main/java/com/shiftrovia/app/AppModel.kt`, `data/Database.kt`, `data/DocumentVault.kt`: record erasure, vault/key erasure, receipt-proof clearing and reminder cancellation.
- `app/src/main/java/com/shiftrovia/app/ui/BackupUi.kt`, `ui/Timesheets.kt`: explicit file-provider export/restore and clipboard boundaries.
- `app/src/main/java/com/shiftrovia/app/billing/AmazonBilling.kt`, `app/build.gradle.kts`: guarded receipt verification and disabled default commercial configuration.

The structured saved answers are in `AMAZON_POLICY_0.4.4.json`. Sanitized UI observations are in `amazon-policy-evidence/`. They contain no support email, customer data or authentication material. The current app source and packages remain the previously tested 0.4.4 artifacts; no new native or JVM test run is claimed for this documentation/draft-only update.

## Release checklist

- [x] Save and reload adult target audience.
- [x] Fill and reread all 13 content-rating answers; observe Complete.
- [x] Fill, Save and Close, reopen and reread all 39 privacy types and their purposes; observe Saved for review.
- [x] Save no-account and local-data-deletion answers with direct GitHub instructions.
- [x] Preserve the existing privacy/support links, description/media drafts, pricing and binary state.
- [ ] Publisher review of the privacy notice, controller/contact details, rights/retention process and declarations.
- [ ] Verify independently installed speech providers and bundled SDK behaviour on final target devices; revise labels for any provider collection beyond the reviewed app requests.
- [ ] Reassess receipt identifiers, purchase history, server operator/retention and disclosures if commercial billing is configured.
- [ ] Complete remaining signing, billing sandbox, language, accessibility/listening and release QA gates.
- [ ] Submission/publication: **not authorized and not performed**.

Amazon's [policy/compliance workflow](https://developer.amazon.com/docs/app-submission/add-policy-and-compliance-details), [privacy-label workflow](https://developer.amazon.com/docs/app-submission/appstore-privacy-labels) and [deletion guidance](https://developer.amazon.com/docs/app-submission/user-account-and-data-deletion) were checked for the current form. Save and Close retains draft privacy data for review. No Submit or Continue action was taken.


## Subsequent physical Fire verification

Six isolated provider/privacy tests now pass on the unchanged 0.4.4 app. SDK manifest/startup and inactive-billing boundaries, missing dictation fallback and fictional offline IVONA/Pico/production speech are checked. See PROVIDER_PRIVACY.md for actual evidence and limitations. All 15 description locales now clarify availability and were verified after reload. Provider network payloads/retention, real-store broadcasts and configured billing remain unverified; the publisher/provider approval gates above remain open. The original draft-only verification and its saved answers are retained as historical observations, not relabeled as this native run.


## Subsequent bounded network/store evidence

See PROVIDER_NETWORK_STORE.md for seven native cases, 18 Python checks, bounded provider/store UID observations and the actual receiver permission owner. An unprivileged broadcast rejection is verified; authentic SDK callbacks/DRM and configured billing are still blocked by missing commercial test configuration. All 15 localized descriptions now clarify that offline voices retain provider privacy terms. Privacy labels remain Saved for review and unchanged; no retention or zero-network certification is inferred.
