# Android migration inventory • fbf4e1a

Read-only baseline on main, identical local and remote HEAD. Preserve Android and ship independently. No store submission. Scope is iPhone and iPad, iOS 17+, native SwiftUI. Prioritise the worker checking a completed period against a confirmed slip.

| Android source | Swift destination and acceptance gate |
|---|---|
| Database, Codec, Jobs, Salaries, PlanningData | Protected local ledger. Map Room employers, shift payloads, patterns, timers, salary and linked payslip revisions by stable ID. Never read private Room storage directly. |
| EarningsEngine, Models, PayCalendar, Salary | Decimal category rounding, elapsed minutes, breaks, fixed and hourly pay, manual and threshold overtime, time windows, bonuses, period allocation. Require evidence for missing rates. |
| ComparisonEngine, CalculationTrail, EnquiryDraft, Reports | Preserve nullable fields, gross direction, reconciliation, dated revisions and supporting rules. Never infer tax or wages owed. |
| Planning, Workload, Reminders, CalendarExport | Calendar, repeating schedules, local reminders, timer, EventKit. Warn on conflicts. |
| DocumentVault, BackupStore, EncryptedBackup | Process ephemeral documents locally. Android encrypted backup requires a versioned adapter and fixtures before import. |
| AssistantCommands, LocalAssistant, Voice | On-device structured queries with touch alternatives. No remote payroll inference. |
| AmazonBilling, verifier, PremiumAccess | Independent verified StoreKit entitlement. No transfer of Amazon purchases. |
| Theme, strings, accessibility and store captures | Navy, ivory, mint and teal. Reuse project translation previews only. Require separate Apple screenshots and review. |
| PayrollTest, PlanningTest, BackupTest, ComparisonUiTest, device tests | Port fixtures to Swift tests. Apple-specific behaviour needs Xcode and devices. |

Initial plan: isolate the calculation and audit trail, test on Windows, wire protected records and comparison review, add Apple services, then validate on macOS. Unsupported rules must be disclosed. Android translation previews, platform-specific billing and Android device captures are not evidence of iOS readiness.
