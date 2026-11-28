# Architecture and operational boundaries

## Deterministic reconciliation

The pure Kotlin `core` module accepts historical shift snapshots and an employer/currency/pay-period scope. It unions unpaid breaks, includes paid breaks, assigns paid minutes to regular or overtime earnings, evaluates allowances and produces a traceable ledger. Each ledger entry retains its shift ID, category, rule ID, paid minutes, applied rate and pre-rounding amount.

All money uses `BigDecimal`; financial persistence uses decimal strings. Category totals are rounded once to currency fraction digits with the explicitly selected rounding mode (HALF_UP by default), then summed to gross. Fixed shift payments are allocated using differences of cumulative paid-minute shares, preserving the exact payment across split periods. Fixed payments cannot also contain hourly base pay or overtime rules. The engine never mixes currencies or fabricates missing rates. Known fixed/hourly allowances can remain in a partial estimate when the hourly rate is missing.

Gross comparison is unavailable for incomplete work estimates or unconfirmed payslip transcription. Employer, currency or period mismatch blocks comparison. Missing breakdown fields remain unknown. Hours and monetary components are reviewed independently, including offsetting differences that leave gross unchanged. Net reconciliation checks only manually recorded gross minus deductions, without estimating tax. A positive difference always means estimate minus payslip gross.

The comparison result and its complete expected ledger, source records, assumptions, engine version and payslip transcription are frozen in an append-only revision table. Creating a corrected revision uses current source records; it does not overwrite historical comparisons. The table has a unique payslip/revision constraint, and revision allocation/insertion runs in a Room transaction.

## Android

Compose uses an adaptive navigation rail on wide displays and bottom navigation on narrower displays. The AndroidViewModel observes Room through Flow. DataStore persists language selection. Localized configuration contexts explicitly retain the host Activity and ActivityResultRegistryOwner for file pickers and credential results. No account or remote service is needed for the calculation path. Actual API 30 emulator instrumentation passes; physical Fire verification remains separate.

Room schema version 1 is exported in `app/schemas`. Employers are referenced with foreign-key constraints. Updates use Upsert rather than REPLACE to avoid deleting referenced parents. No destructive-migration fallback is enabled. Before changing schema version, add and verify a migration; no migration from a previously released product exists yet.

Timer timestamps and unpaid break intervals are persisted. Ending work opens a minute-precision review, and saving the confirmed shift clears the timer in the same database transaction. Whole-minute projection is disclosed in the review flow; it is not a claim of employer-approved payroll rounding.

## Private attachments

Android Storage Access Framework supplies documents. The vault bounds imports to 15 MB, validates an allowlisted MIME type and corresponding file signature, and encrypts into private storage with AES-256-GCM and a fresh IV. Keys are device-bound through Android Keystore; hardware backing is not assumed. Writes use a temporary file and rename. Comparison insertion and attachment metadata are transactional, with cleanup on failure. Authentication failure prevents decryption of tampered ciphertext.

Preview is intentionally limited to the first PDF page. PDF raster size and image decode dimensions are bounded. A private temporary PDF is removed after preview processing. The database is protected by the app sandbox, not separate database encryption. Automatic cloud backup and device transfer are excluded by manifest rules; implementation behaviour on actual OEM devices is not certified.

## Voice and local assistance

Voice is opt-in navigation through an installed Android recognition provider. The provider can use its own service; records are never attached to recognition requests. Exact localised navigation phrases trigger navigation only. Failure or cancellation offers touch navigation. Spoken feedback is optional and checks the installed TTS language. Availability must be tested per device and locale.

Payroll enquiry drafting is a local neutral template copied only at the user's request. It never sends a message. No remote AI integration, AI-based calculation, employer connection or OCR is implemented.

## Operations

GitHub Actions builds APKs, runs JVM/lint and Node receipt tests, and runs isolated native API 30 instrumentation with KVM. Public MediaStore test-only captures survive test-app uninstall and are uploaded with JUnit evidence. No paid monitoring, automatic cloud backup or analytics service is configured. Release signing and publishing remain external, explicitly authorised release steps.

## Planning, protection and billing

Room schema 4 contains patterns, skipped occurrence tombstones, leave/policies, pay settings, effective-dated job profiles and period-specific salary records. Migrations 1→2, 2→3 and 3→4 are explicit. Generated occurrences use stable IDs and IGNORE insertion so later generation preserves edits/deletions. Timer state persists in Room. Reminder options persist locally; inexact alarms are rescheduled after boot, changes and restore. Pay/timesheet reminders follow the user-selected cadence, not employer connectivity.

Portable backups use PBKDF2-HMAC-SHA256 (310,000 iterations), random salt and AES-256-GCM with authenticated headers. Restore validates bounded records/attachments, rekeys document ciphertext, then replaces records transactionally. Incorrect passwords preserve current records. Device credential locking is optional; OS credential availability and lifecycle behavior require physical-device checks.

The optional Amazon SDK adapter requests store products, handles purchase/restore callbacks and requires RSA-signed entitlement proofs from an HTTPS verifier. Claims bind the app, SKU, user/receipt hashes, test environment and expiry. Production builds reject sandbox proofs. The undeployed Node service verifies receipt status with Amazon before signing. Store secrets/private keys never belong in the APK. Without approved SKU, HTTPS endpoint and both public-key assets, purchasing remains disabled. Sandbox and commercial activation are blocked on those external inputs.

## Salary and assistant extension

PayEngine scopes salary payments by employer, currency and exact inclusive period, then delegates minute calculation to EarningsEngine 1.2.1. Salary replaces hourly/fixed-shift base; overtime/allowances are opt-in, with explicitly recorded rates. Bonuses and explained signed adjustments have distinct ledger categories. Overlap, partial-period and missing continuing-salary records prevent a reliable comparison. Annual conversion uses a user-entered payment count, rounds a preparation amount to currency precision and never invents a proration policy or annual remainder allocation.

Estimate.salary freezes the complete prepared period (annual inputs, base, bonus, adjustment, confirmation, extras, continuation choice and notes). Codec keeps decimal strings and accepts older estimates without salary. Room schema 4 adds an employer-indexed salary payload table with an explicit 3→4 migration. Backup format 4 includes it; older formats add an empty salary table during validation.

LocalAssistant returns typed deterministic facts and conservative date/time drafts. All drafts require the standard shift form and Save; ambiguous dates/offsets fail closed. It is a constrained extractor, not a general language model. Enquiry text is editable before a separate clipboard action; nothing is sent to an employer. Recognition is optional and provider-dependent. Financial spoken summaries require selection of an offline-capable TTS voice and an explicit user action; no remote AI is configured.

Unknown monetary ledger lines use an explicit amountKnown flag. Estimates expose nullable display totals/gross while retaining recorded minutes; comparison, preview, ledger and export surfaces preserve that distinction. Missing continuing salary, conflicting salary periods and missing rates cannot create a confirmed zero or hourly fallback. Snapshot Codec preserves the flag and accepts legacy known lines.


## Workload and guided setup extension

WorkloadPolicy and workloadAlerts are deterministic core functions independent of payroll totals. They merge recorded occupied context for rest gaps, count device-zone occupied dates with difference events, and combine employers/currencies without converting money. The UI observes app-private preferences and Room state for live Home/Calendar alerts. WorkloadReminderReceiver reads current records at each optional daily check, emits generic private-channel notification text and schedules the next inexact alarm. Boot/time/time-zone changes, app launch and restore reestablish alarms; deletion disables them.

DisplayPreferences is a tested value object for formatting region, default new-employer currency, ISO/regional dates and device/12/24-hour clocks. Translation resource language remains independent of formatting region. Setup completion and device preferences use SharedPreferences, outside the encrypted financial backup format. Five setup steps reuse ordinary record forms; Help is local, translated and searchable. Room schema and backup format stay at 4. Existing audit dates and frozen financial calculations remain explicit.

AppState.payZone centralizes employer-scoped pay-zone defaults for estimate callers and new comparison forms. Dashboard and timesheet memoization include this zone, so configuration changes invalidate estimates. Existing comparison edits keep the zone in their frozen estimate; workload checks remain device-zone based.


## Allowance editing and explicit command extension

AllowanceControls owns a shift-draft list, editing one immutable allowance at a time. IDs survive edits; cloning creates a new ID. Every entry retains independent type/value/day/window/overtime filters. An optional bounded label is added to existing JSON payloads with an empty legacy default, without a Room/backup format migration. Frozen comparison source JSON remains authoritative for trail labels. ShiftDialog retains an existing record's currency rather than replacing it with an edited employer default.

AssistantCommands parses typed local queries or bounded explicit clauses layered over LocalAssistant's conservative date/time draft. It validates duplicate/unknown keys, monetary values, break placement/overlap/DST and overtime bounds. The UI resolves a quoted employer to exactly one active profile, constructs a scheduled candidate and displays the details. Preview is pure; the existing ShiftDialog and model Save remain the persistence boundary. Query results use the selected-scope deterministic facts and saved snapshots. Canonical option tokens are independent of translation; controlled query aliases cover the priority language families.
