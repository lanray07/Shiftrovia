# Shiftrovia for iPhone and iPad

Development branch for iOS 17 and later. Start with fictional records. No production signing, uploads or submissions.

## Build and verify

From a checkout containing ios and app/src/main/res, on macOS with Xcode, an iOS simulator runtime and XcodeGen installed:

```sh
cd ios
swift test
python3 Scripts/catalog.py --check
xcodegen generate
xcodebuild -configuration Debug -scheme Shiftrovia -destination 'generic/platform=iOS Simulator' -derivedDataPath build CODE_SIGNING_ALLOWED=NO build
bash Scripts/smoke.sh
open Shiftrovia.xcodeproj
```

The generated project is reproducible from project.yml. Swift Package Manager builds the Foundation ledger and XCTest suite on Windows and macOS. Only Xcode validates application and extension targets. GitHub Actions runs the unsigned job in ../.github/workflows/ios.yml. Keep signing material out of the repository. No environment variables, account or API credentials are needed for the ledger. Configuration/Shiftrovia.storekit is local test data only. Select it manually under Run → Options in a development scheme. App Store Connect identifies version 1.0 as com.Shiftrovia.app. The product ID, £9.99 proposal, widget identifier and App Group are provisional. Activate the shared group for both targets before device validation.

## Reconcile a period

Create an employer and choose the currency. Record completed shifts with actual times and unpaid minutes. Use the last part of the paid shift for manual overtime. Enter the hourly rate or fixed payment that applied on that date. A fixed payment replaces base pay and cannot be combined with overtime. The hourly premium stacks on all eligible paid minutes, with an optional local weekday/time window. When using this window, specify the unpaid break offset in elapsed minutes. One contiguous unpaid block is supported. Additional adjustments can be negative.

Choose the inclusive dates in Payslips. Allocate the whole shift by start or final worked instant. For automatic overtime, select the shift, local day, Monday week or period threshold. Confirm weekly history before relying on that calculation. Check the ledger, including the employer and currency, before comparing. Read a photo or file, or scan on supported devices. Review the page and source line. For a single page, rotate or trim the top and bottom and read again if needed. Check column headings and year-to-date totals carefully. Only applied values can retain their page and confidence. Private notes are opt-in for evidence exports. Suggestions are unconfirmed. Copy only current-period numbers you can verify. Enter gross separately from net. Empty fields mean unknown. A zero is a statement that the figure was zero. Check the confirmation switch and save. Review any differences and supporting calculations before sharing a report. Corrections save a separate snapshot for the same employer and period.

The simulator-only Debug argument -fictionalPayroll opens a separate temporary fixture with ten completed shifts, £1,600 regular pay, £30 overtime and £220 allowances. Enter £1,790 gross to see a positive £60 difference. No customer data is used.

## Architecture and boundaries

* Sources/Ledger holds pure Decimal calculations, schedule generation, comparison, timer, candidate recognition and limited import. Minutes stay integral through category accumulation. Choose the rounding policy in period options. Missing rates, unresolved past work and overlaps suppress the gross estimate.
* App holds the SwiftUI shell and local protected Codable file. This version uses atomic snapshots with complete file protection and backup exclusion. It does not use a hosted database. A large ledger will need profiling and potentially indexed storage.
* Widgets and Shared contain ActivityKit, WidgetKit, the date-only shared cache and translations. The extension receives no employer name or pay amount.
* Backups use authenticated AES-GCM envelopes and a password-derived key. Save the password separately. Restore replaces the book after confirmation. Android SHFTBK02 import accepts a restricted subset of schema versions 2–4. The importer accepts active UUID employers, elapsed shifts with at most one unpaid interval, a single compatible threshold or manual overtime, flat fixed and hourly allowances, and timed hourly premiums. It supports confirmed stand-alone salary periods in the receiving device’s time zone with no separate bonus or adjustment. Annual planning fields do not transfer. Confirm the time zone before importing. Confirmed Android comparison revisions appear under Payslips as read-only history and retain the original source JSON in encrypted exports. Other populated tables (including job roles, configurations, attachments, leave and timers), unsupported rules and ambiguous conversions block the whole restore. No billing information migrates. Keep the original Android backup.

* More → Voice accepts typed commands and on-device dictation where available. A timer command opens controls for manual confirmation. Optional spoken feedback is off by default. Payroll figures require a separate read-aloud action. Before release, test permission prompts, interruptions, VoiceOver navigation, speech and Dynamic Type with real hardware and review translations. The Java-generated encrypted test vector uses fictional data. A physical Android-to-iOS transfer still needs verification.
* The listing generator uses baseline fbf4e1a, including its original multilingual text. Run python3 Scripts/store.py from a clone with that commit. Drafts need native review. The calendar/clock mark was rendered edge-to-edge from the original tools/render_brand_icon.py geometry. Workers artwork comes from this project's drawable-nodpi/onboarding_workers.png. See deliverables/brand-assets/ASSET_PROVENANCE.md on main.
* No external AI service, analytics, advertising, remote payroll upload or automatic employer communication. The local command parser opens tabs. Only a user-selected export or interaction with a platform service should leave the app. Review all permissions, backup behaviour and privacy manifests on devices.

## Localised QA images

The simulator-only Debug capture route selects screens in a single launch per locale. The standard checks capture en-GB. A commit containing [locale-qa] also requests all other preview languages after the Swift package checks. These jobs run on dedicated simulators with fictional data. A PNG and a hash are evidence of a capture, not linguistic sign-off.

To produce editable local marketing drafts, install Python Playwright with Chromium and run `python3 Studio/render.py captures posters --channel ""` from ios. For an installed Microsoft Edge browser omit the channel argument. Input folders must contain the original manifest and eight PNG files each. Keep the source captures alongside the exported compositions. Review every image for translation quality, OS overlays, clipping, readability, local currency and accurate feature claims before use. The fictional employer is UK-based across locales.

See Reports/Parity.md and Reports/Release.md for scope and release gates.
