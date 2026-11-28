# Shiftrovia support

For a general software issue, open a [GitHub issue](https://github.com/lanray07/Shiftrovia/issues). Include the app version, device/OS version, selected language and steps to reproduce, using fictional sample values.

GitHub issues are public. Do not include payslips, wages, employer details, private shift schedules, receipts, passwords, encrypted backups, personal identifiers or unredacted screenshots/logs. For private enquiries use the developer support contact in the Amazon listing.

Core records work offline. Speech and notification behavior depends on the installed provider, system permissions and device power settings. Purchases require an approved Amazon product and verifier configuration. The current build is a development delivery; review the [release-readiness report](deliverables/reports/RELEASE_READINESS.md) for tested scope and remaining requirements.

On the tested Fire KFTRWI / Android 9, compatible dictation was unavailable and the text-input fallback passed. IVONA's installed English voice, Pico's English voice and the production financial-speech wrapper completed fictional offline speech. Other voices, speech recognition on other devices, listening quality and provider network/retention practices remain unverified. See the [provider privacy evidence](deliverables/reports/PROVIDER_PRIVACY.md). The tests did not change the default TTS engine or microphone permissions.

## Keyboard and screen-reader use

Use Tab and Shift+Tab to move between controls. Enter activates buttons and menu choices; arrow keys move spatially between calendar dates. Space changes custom checkboxes and calendar/radio selections. Escape closes forms and selector menus. Closing an unsaved form cancels its edits; Save remains explicit. Text fields offer IME Next.

Financial accessibility descriptions include labels and column names. An unknown figure is announced as “Unknown” in the selected app language and remains distinct from zero. Full date and weekday names and contextual allowance actions support screen-reader navigation. See the [screen-reader and keyboard report](deliverables/reports/SCREEN_READER_KEYBOARD.md) for actual tested scope and pending TalkBack/VoiceView review.
