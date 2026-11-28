# Accessibility and adaptive layouts — 0.4.3

Historical 0.4.3 evidence. The current 0.4.4 keyboard/VoiceView work is documented in [SCREEN_READER_KEYBOARD.md](SCREEN_READER_KEYBOARD.md); its emulator-only resize matrix was not rerun because GitHub Actions is disabled. No store submission or publication.

## Implemented changes

- Financial label/value pairs stack on narrow windows or above 130% text. The comparison switches from columns to labeled expected, payslip and difference values below 600dp or above 130% text. Values keep locale formatting and the requested font scale; they are not ellipsized or reduced to fit.
- Main navigation uses a full-label menu above 115% text or in short landscape windows, and the rail requires sufficient vertical space. Normal rail labels can wrap. Calendar month text reserves space for both navigation buttons; action groups wrap rather than pushing adjacent controls outside the window.
- Financial dialogs fit the available safe area and keyboard insets, retain a fixed title/Close header and scroll the form body independently. Orientation, window-size and font-size changes are handled in place by Compose; selected-language resources are rebuilt from the current configuration. Open form state remains in memory through these changes.
- Main page titles and financial section/column labels expose heading semantics. Label/value rows and wide comparison rows form meaningful accessibility groups. Individually tagged financial values retain their label in their accessibility description. Checkboxes have one labeled toggleable parent and a decorative child; allocation choices use one radio target per option. Validation errors expose error semantics and a polite live region.
- Calendar dates expose their complete localized date and recorded-work status. Real date cells have a minimum 48dp width and 56dp height. The grid scrolls horizontally when the window cannot accommodate seven targets.

## Native verification

PASS: source 7d7e1da26410b89b4f8975b4c0d5dddd9950e2b4; [CI run 46141158015](https://github.com/lanray07/Shiftrovia/actions/runs/46141158015). All 25 native tests passed with zero failures/errors/skips. JVM: 180 passed; localization regressions: 13; receipt verifier: 9. Lint: zero errors, 144 warnings and one informational finding. The new instrumented cases exercise a real Room comparison and unsaved financial form; they do not substitute preview-only screens.

The matrix requests 540×960 and 1920×1200 emulator displays at density 240, actual system font scale 2.0, portrait and landscape, for English GB, German and Arabic. Checks cover the actual TextLayoutResult overflow flag and rendering density for financial values, heading semantics, full calendar labels and minimum target dimensions. A second journey edits a shift rate, toggles completion, validates and adds an allowance, rotates, changes system font scale to 1.5, and checks the unsaved values survive. Calendar target dimensions are measured in landscape for each size/language; comparison rendering is checked in both orientations. It verifies the Close action remains visible and cancellation creates no shift. The isolated emulator settings and English locale are restored afterward.

Twelve large-text comparison captures and one rotated-form capture supplement the normal localized store sessions. The existing salary/setup, allowance, payslip correction and immutable-history journeys remain in the full native suite.

## Scope and remaining review

These tests establish the executed emulator configurations and semantics only. TalkBack/Fire VoiceView traversal and spoken output, switch access, keyboard/IME workflows, physical Fire models, Android versions beyond the hosted API, unusual display zoom, all font scales/locales, all dialogs and process-death recovery remain unverified. Other configuration changes can still recreate the activity; this change does not persist arbitrary unsaved financial forms across process death. Arabic retains machine-preview terminology outside the protected Amazon storefront set; this matrix establishes rendering and semantics, not translation approval. No general WCAG or accessibility certification is claimed. Store screenshots continue to use normal-scale fictional GBP/London data and do not establish device compatibility.

Implementation references: [Android accessibility defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) explains parent-owned selection controls and minimum touch targets. [Android configuration handling](https://developer.android.com/guide/topics/resources/runtime-changes) describes Compose configuration observation and in-place size-change handling.

The strict text-layout checks initially caught clipped stacked money; values now receive their full available width. The target checks also caught unnecessary horizontal-scroll semantics intercepting vertical bring-into-view; horizontal scrolling is now exposed only for grids that need it. The final run retains both assertions unchanged. Financial and immutable-history tests were not removed or disabled.
