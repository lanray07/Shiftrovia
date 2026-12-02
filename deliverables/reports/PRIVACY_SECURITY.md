# Privacy and security implementation review

Latest checkpoint — 2 December 2026: [Android 16 runtime validation](ANDROID16_READINESS.md). WHPX boots API 36; notification, dialog/IME and dashboard snapshot defects are fixed. 33 Android 16 and 25 Fire checks pass, with 3 fresh authentic SDK sandbox restore checks and a clean layout repeat. Compile/target SDK are now 36 (min 26). The saved Amazon download matches the candidate and its API warning is gone. App and IAP remain unsubmitted. Earlier checkpoints below are historical.

## Current scoped update — 29 November 2026

A reproduced deletion defect is fixed: shift/pay notification cleanup now runs and alarm cancellation reads database identities before erasure. Twelve isolated native deletion/reminder/backup/persistence cases pass, including cleared document files/key and local cached proof. Full confirmation/cancel UI, device credential/lifecycle, provider retention and legal review remain open. No primary records or store purchases were changed. See [current evidence and owner actions](RELEASE_BLOCKERS.md).

Production public keys/SKU and the Cloudflare HTTPS verifier are now configured; four fresh non-granting HTTPS rejection checks pass. Actual production paid receipt, purchase/restore and Amazon distribution signing remain unverified. Earlier statements below about an undeployed server or absent production configuration describe historical checkpoints, not current configuration.

## Historical implementation review

The table and supplements below retain earlier scoped observations. Use the current report above for later configuration and test status.

This is an implementation report, not a legal compliance certification or penetration test.

| Control | Status | Evidence / limits |
|---|---|---|
| Local financial calculations | PASS | Pure deterministic core; no remote payroll/employer/tax dependency. |
| Record persistence | PASS | App-private Room; native close/reopen and exact decimal snapshot tests. Database is not separately encrypted. |
| Attachment encryption | PASS | Android Keystore AES-GCM, fresh IVs, UUID paths, bounded PDF/JPEG/PNG types/magic, temporary atomic writes. Native decrypt/tamper/type tests passed. Hardware-backed keys are not assumed. |
| Portable encrypted backup | PASS | PBKDF2-HMAC-SHA256 / AES-256-GCM; bounds and password checks; native restore rekeys attachments and preserves current data after wrong password. |
| Historical comparisons | PASS | Append-only revision snapshots with transactional numbering; correction cannot overwrite old comparison. |
| CSV escaping | PASS | Formula prefixes/quotes escaped; tested on JVM and Android. Spreadsheet consumers still control how imported data is interpreted. |
| Automatic backup disabled | PASS | Manifest and extraction rules exclude cloud backup/device transfer. OEM behavior requires physical testing. |
| Device credential gate | NOT TESTED | Implemented opt-in lock with hidden semantics while locked. Successful credentials/lifecycle require hardware validation. |
| Private notifications | NOT TESTED | Opt-in, generic text, private visibility, permission checks, inexact alarms. Delivery/reboot/denial require device verification. |
| Receipt proof verification | PASS | RSA-2048+ signed scope/expiry/environment validation and 9 deterministic server tests. This does not establish a live Amazon purchase. |
| Live billing/service | BLOCKED | No approved product/store keys or deployed HTTPS verifier. Server shared secret/private signing key must stay off device and out of Git. |
| Network disclosure | PASS | INTERNET is present for optional receipt verification. No work/payslip records are sent. Speech provider may independently use its network. Cleartext app traffic disabled. |
| Timesheet copied-summary privacy | PASS | Native real-form test confirms the copied summary includes worker/employer and excludes currency/pay amounts by default. |
| Other export/clipboard controls | NOT TESTED | Explicit confirmation implemented; timesheet financial figures default off. Generated files, backups and clipboard are outside app protection. Picker/copy behavior needs device review. |
| Deletion | NOT TESTED | Erases records, documents, document key and cached proof; cancels recorded alarms. It does not cancel Amazon purchases or delete earlier exports. Full UI journey still requires verification. |
| Analytics/remote AI | PASS | No analytics/advertising SDK or external AI configured; no silent record upload path. |
| Legal/store disclosures | BLOCKED | Publisher/contact, retention, verifier operator/hosting, rights process and final store data declarations require owner inputs and review. |

Optional receipt service: request body bounded to 4 KB; allowed SKU and production/test environment verified with Amazon; private receipt values not logged; local bind default. The example process uses an in-memory IP limiter. Production requires reviewed TLS termination, proxy trust and durable abuse controls before enabling the app endpoint. No server was deployed.

Source permissions include INTERNET, optional microphone declaration, POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED and SDK receiver permissions; no broad file/location permission. Validate the final APK manifest and third-party SDK behavior during release review. No production secrets are bundled. Dependency lint warnings and physical device testing remain open release work.


## Salary and local assistant extension (0.2.0)

Salary records and frozen calculation snapshots remain local app data and are included in encrypted backups. Explicit amount-known flags survive snapshot serialization; unknown pay cannot be displayed as a confirmed zero. The assistant prepares drafts and editable enquiry text locally. Copy is an explicit user action; no enquiry is sent. Optional dictation delegates to the installed recognition provider after notice, and spoken financial summaries require an installed offline-capable voice. Physical-device/provider behavior and legal review remain unverified. Native salary, encrypted-restore, migration and explicit edited-clipboard journeys are recorded in the release-readiness report.


## Workload, onboarding and help extension

Workload alerts inspect local recorded shifts across employers. Optional notifications use generic text without employer names, shift times, amounts or alert counts. Personal thresholds and display/setup preferences stay in app-private device settings and are excluded from record backups. Disabling cancels the workload alarm and notification; record deletion disables workload notifications. Setup and help do not introduce account collection, external support requests, analytics or remote AI. API 33+ permission denial, OEM alarm behavior and physical Fire review remain separate untested release gates.


Allowance labels remain local record/snapshot data. Assistant parsing and employer-name resolution run on-device; queries and previews do not send, delete or save anything. Unknown command clauses and ambiguous employer matches fail validation. Public implementation notices are now in PRIVACY.md and SUPPORT.md; Amazon privacy/age declarations still require owner review. No store submission, store binary upload or legal acceptance is part of this development delivery.


## Amazon policy draft review — 0.4.4

Audience, content-rating and privacy draft answers are now saved and verified; see AMAZON_POLICY_REVIEW.md and AMAZON_POLICY_0.4.4.json. Public PRIVACY.md includes the actual local-record deletion steps and limitations. This does not replace final publisher, installed-provider/SDK or legal review. No privacy questionnaire or app release was submitted.


## Physical provider/SDK supplement

Six isolated Fire provider/privacy tests passed; see PROVIDER_PRIVACY.md. The device has no compatible dictation provider; fictional offline IVONA/Pico synthesis and the production wrapper passed. Current inactive billing did not register the SDK listener. The manifest and artifact identity are recorded. Provider network/retention practices and real-store receiver behaviour remain release gates. No private work records or actual microphone audio were used; system settings are unchanged.


## Bounded provider network/store supplement

Seven native cases and 18 Python checks passed. UID accounting, its absent-history limitations and the installed-store receiver permission boundary are documented in PROVIDER_NETWORK_STORE.md. Authentic SDK callbacks and provider payloads/retention remain unverified. No root/VPN/certificate, device privacy change, real-account lookup or transaction was used. All 15 draft descriptions clarify offline-provider privacy terms; categories remain conservative and Saved for review.


## Developer billing sandbox scope

Actual Fire SDK callbacks and Amazon Cloud Sandbox receipt verification now pass in an isolated test app. Only fictional App Tester identifiers cross the local HTTPS verifier and Amazon sandbox. Local private keys and raw receipts remain ignored; delivery logs contain status flags only. Device routing/fixture restoration and main APK preservation were verified. Production billing remains disabled, no production secret or deployment was used, and live-store/provider retention assessment remains open. See AMAZON_BILLING_SANDBOX.md.


## Cancelled sandbox receipts and failure handling

Real SDK/App Tester failure and cancellation cases were exercised using only fictional tester identifiers. Callback errors are retained across response ordering; cancelled receipts cannot regain access from older active cloud-sandbox assertions. Matching proof deletion and repeated inactive reload/restore passed. Other receipts' proofs are not indiscriminately erased. Response selectors, routing and the original JSON fixture were restored; raw receipt trees/screenshots and local private keys stay ignored. The optional empty-receipt-list step stopped safely and is not claimed tested. No real customer records, production secret or paid refund was used. Provider retention, live-store behavior and commercial release gates remain open. See AMAZON_REFUNDS_FAILURES.md.


## Empty-store and superseded verification work

A real late-response entitlement reactivation after an empty restore was reproduced and fixed. Proof generations invalidate older work when local proofs are cleared, the store reports no receipts or SDK user state changes. The final same-user empty-list race and cancellation during held real cloud verification passed; no cached proof/access survived the late responses. Only fictional App Tester users and scoped Shiftrovia transactions were changed, with original user/settings restored. Real customer account/data, private keys and raw receipt/user identifiers were not exported. No production paid refund or live-store certification is implied. See AMAZON_EMPTY_INFLIGHT.md.
