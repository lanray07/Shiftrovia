# Workload alerts, onboarding and help

Development extension, 28 November 2026. No publication, submission or production deployment.

## Implemented behavior

- Personal saved policy: enabled flag, overlap option, minimum rest gap 0–10080 minutes and maximum consecutive working days 0–31. Zero disables a numeric threshold. No legal, contractual or medical assessment is inferred.
- Home checks today plus six days. Calendar checks its selected range. Both combine scheduled/completed shifts across every employer and currency in the device time zone, exclude cancelled work and retain context before the visible range. Rest is elapsed time between occupied intervals, including DST. Nested overlaps cannot invent additional rest. Overnight work occupies both local dates; a midnight end does not occupy the following date. Consecutive-day observations inspect up to 366 preceding dates, exceeding every selectable threshold; they are bounded recorded-history counts, not a lifetime total.
- Optional daily reminder, independent of shift reminders, at a chosen local hour. The receiver reads current records and thresholds, posts generic private notification text only when seven-day alerts exist, and schedules the next check. App launch, boot, clock/time-zone changes and restore reestablish scheduling. Disabling cancels its alarm and active notification. Data deletion disables workload notifications. No exact-alarm permission, remote service or extra dependency is introduced. System notification permissions/channels, device power policies and force-stop can prevent/delay delivery.
- A five-step, skippable setup uses actual employer, pay-period/time-zone, salary and shift forms. Saved choices/records remain when skipped. Existing populated installations are not forced through onboarding. Repeat setup from More; it is not a mandatory account or purchase funnel.
- Saved formatting region, new-employer currency, ISO/regional date display and device/12/24-hour clock preference. The language chooses translated resources and speech-provider locale; region changes formatting only. Existing financial records/currencies remain unchanged. Date/time pickers and schedule surfaces use preferences; audit identifiers/periods/drafts retain explicit ISO values. Numeric amount input still uses dot notation.
- Searchable, expandable local help for setup, hourly/salary pay, gross/net comparisons, unknown figures, immutable revisions, workload, assistant constraints, voice fallbacks and encrypted backup/privacy. No support message or record is sent.

## Persistence and privacy

Display, setup-completion and workload preferences use app-private device settings; they are not included in record backups. Configured pay zones scope Home, Earnings, assistant and timesheet estimates and seed new comparison forms; editing existing revisions retains their frozen zone. Formatting region and workload viewing zone do not change those pay boundaries. Financial records remain in Room schema 4 and backup format 4. No migration is needed for this extension. Notifications contain no employer, shift time, currency, pay amount or alert count. Recognition/TTS behavior is unchanged and remains provider-dependent.

## Verification

Final source 2189c190d763544333a3aa6d977d9ee5b018fce4 passed 159 JVM tests and all 21 native tests (zero failures/errors) in https://github.com/lanray07/Shiftrovia/actions/runs/46121751920. Raw native results/captures are under native-validation/2189c19; local APK provenance is in android/BUILD_PROVENANCE.json. The configured-zone midnight boundary and comparison default are verified. Pure tests cover threshold validation, opt-out, overlap across employers, cancelled records, nested intervals, zero rest, boundaries, overnight/midnight, display zones, DST and formatting choices. Native scenarios exercise real setup records, preference persistence/validation, in-app alerts, help search, replay/skip and notification receiver delivery/cancellation.

Setup and planning-control test buttons invoke their real accessibility actions to avoid IME animation moving pointer coordinates. All persistence, validation, scope and rendered-content assertions remain in place. This is not physical touch/OEM keyboard certification.

## Limits

Workload observes recorded shifts only; missing work and breaks within an occupied shift are not treated as rest between shifts. No jurisdiction rules, weekly-hour threshold, fatigue diagnosis or guaranteed alarm timing is provided. Custom alert time is hour-granular. Non-English translations are machine previews pending editorial review. Physical Fire, API 33+ permission-denial, OEM alarm/power behavior, speech providers, large text/screen-reader and complete release QA remain unverified. Other master-brief and commercial release gates remain in RELEASE_READINESS.md.
