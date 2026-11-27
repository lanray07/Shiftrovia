# Privacy and security review

This is an implementation review, not a legal compliance certification or an exhaustive penetration test.

| Area | Status | Evidence / limitation |
|---|---|---|
| Financial floating-point avoidance | PASS | Pure engine uses BigDecimal. Snapshot amounts are decimal strings. See JVM test evidence. |
| Record scope | PASS | Core tests block employer, currency and period mismatches. |
| No automatic financial accusations | PASS | Difference classifications require review; no underpayment classification exists. |
| Runtime storage and deletion | NOT TESTED | Room instrumentation tests exist; no usable device runtime was available. |
| Local document encryption | NOT TESTED | AES-GCM/Keystore implementation and tamper tests exist; device tests have not run. |
| Export confirmation | NOT TESTED | Explicit confirmation UI implemented; device workflow not executed. |
| Voice provider consent/fallback | NOT TESTED | Consent and provider checks implemented; microphone/provider denial not exercised on a device. |
| Secrets | NOT TESTED | No credentials were configured; APK inspection and a complete security audit are separate release tasks. |
| Automatic backup exclusions | NOT TESTED | Manifest, legacy backup and device-transfer rules implemented; actual OEM behaviour unverified. |
| GDPR / UK GDPR assessment | NOT TESTED | No legal assessment, final controller details or published policy exist. |

Important limits: Room records are not separately encrypted. No app-lock or biometric gate is implemented. An unlocked device can expose the app's visible records. Exported files and copied enquiry drafts are outside the vault. Deletion removes app records and encrypted files/keys but does not promise forensic secure erasure from flash, external copies or the clipboard. Encrypted attachments are not portable backups; uninstall/key loss can make them unrecoverable.

The production manifest has no requested location, contacts or storage-wide permission and no mandatory account. Inspect the merged release manifest/APK before relying on a final permission inventory. The installed speech provider may use a network service under its own policy; this app does not supply private shift or payslip records to it.

Before release: test tamper handling, SAF cancellation, oversized and malformed files, clean deletion, process restart, exports, permission denial, package permissions, backups, app data exposure and signing on the intended physical Fire devices. Complete a privacy notice with the actual publisher and support details. Do not collect government identifiers or payroll credentials.
