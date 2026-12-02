# Screen-reader and keyboard development review — 0.4.4

Latest checkpoint — 2 December 2026: [Android 16 runtime validation](ANDROID16_READINESS.md). WHPX boots API 36; notification, dialog/IME and dashboard snapshot defects are fixed. 33 Android 16 and 25 Fire checks pass, with 3 fresh authentic SDK sandbox restore checks and a clean layout repeat. Compile/target SDK are now 36 (min 26). The saved Amazon download matches the candidate and its API warning is gone. App and IAP remain unsubmitted. Earlier checkpoints below are historical.

No submission or publication. This document records scoped engineering evidence, not accessibility certification.

## Implemented

- Wide financial rows expose the component name and all three column names with their values as one meaningful group. The visual text remains available to automation. Stacked financial values keep their label and amount together.
- Missing financial values retain the visual dash, but their accessibility description says a localized “Unknown”. It is distinct from a known zero. The new key is present in all 27 resource sets (429 strings), protected in the ten Amazon editorial variants, and available in each existing language family.
- Checkbox and period-allocation radio controls expose an explicit parent-owned label, role and checked/selected state. Decorative children do not supply a second label or action. Platform-node testing caught a split parent/label hierarchy and led to explicit replacement semantics.
- Repeated allowance Edit/Duplicate/Delete actions include the localized entry number and its name/type. Weekday chips expose full weekday names while retaining short visible labels.
- Custom checkboxes, radio choices and calendar cells show a keyboard focus outline. Custom selection controls accept Space as well as the existing Enter/D-pad activation. Wrapped action groups keep directional focus within the group.
- Forms provide IME Next navigation, localized pane titles and Escape cancellation. Navigation, employer, language, job, currency and rounding menus accept Escape. Page changes expose localized pane titles without forcibly moving accessibility focus.

## Verification status

PASS: immutable tested source **f55b5c55aee4906caa68fafedfce25b2eba3c5cb**, version **0.4.4 / code 8**. Final build/native log: `native-validation/f55b5c5/native-build-and-tests.log`; XML: `native-results.xml`; complete execution metadata: `EVIDENCE.json`.

- JVM: 180 passed, zero failures/errors/skips. Localization: 14 passed, including incremental Traditional Chinese conversion; 429 strings × 27 resource configurations pass structural checks. Synthetic receipt verifier: 9 passed.
- Physical Fire KFTRWI / Android 9 (API 28), density 240: 31 native cases discovered, **29 passed**, zero failures/errors, **2 skipped**. The two skipped cases are the emulator-only display override matrix; they are not counted as passing. The final device run covers actual payslip entry/correction/history, salary/assistant, allowance editing, setup/help/workload, persistence, backup and migration alongside six accessibility/keyboard cases.
- Those same six accessibility/keyboard cases were repeated with built-in **VoiceView 1.0.1121.0_100117810** enabled. All six passed. An external monitor recorded VoiceView continuously bound in **23 samples**, with touch exploration active. Raw instrumentation output and the monitor are retained. This establishes the tested service interaction; it does not audit speech audio or certify all VoiceView journeys.
- Keyboard cases use real key events to open/edit/cancel an employer form without saving, move with Tab/Shift+Tab, activate a checkbox with Space, move/choose calendar dates with arrows/Enter, select and escape the main navigation menu, and select allowance weekdays. Dialog and menu focus returns to the launcher. Platform accessibility actions focus and activate one labeled checkbox. Wide financial descriptions are checked in English GB, German and Arabic, including localized unknown values.
- Native capture: 249 PNGs, including **192 normal store captures / 24 locales**, 45 localized salary/editor/setup captures and the additional workflow/keyboard captures. All 192 RGB 2560×1600 store compositions were regenerated, hash-linked to this physical run and structurally validated. Targeted visual review covered English GB, German, French, Japanese, Traditional Chinese and Arabic comparison compositions; final human editorial review remains pending.
- Android lint: zero errors, 144 warnings and one informational finding. Debug signature and unsigned release alignment/version checks pass. No publisher signing or store binary upload occurred.

GitHub Actions launch is BLOCKED: workflow dispatch returned HTTP 422, “Actions has been disabled for this user.” Earlier API 30 evidence under native-validation/7d7e1da is historical 0.4.3 evidence and must not be relabeled as current-source verification.

## Physical-device incident and containment

The connected Fire model KFTRWI runs Android API 28 with a native 1200×1920 display at density 240. The emulator display-override matrix caused the Fire system UI to fail when switching to a phone-sized window. The run was stopped; original screen size and font scale were restored; the tablet was restarted and USB authorization recovered. The subsequent native-resolution suite and live VoiceView rerun passed. The system UI remained stable throughout those final runs. Display-override tests now have an emulator-hardware guard. Physical runs must use the native resolution. The failed run is not counted as passing evidence. Original accessibility, touch-exploration, font, display-size and animation settings were restored; only fictional data from the newly installed QA app was cleared after its captures were copied.

## Remaining review

Platform accessibility nodes, test-bridge touch exploration and the live-service rerun do not establish TalkBack or VoiceView spoken-output quality. TalkBack itself was unavailable on the connected Fire; real TalkBack traversal, VoiceView listening review, braille/switch-access combinations and additional devices/languages require separate review. No general accessibility or Fire-device certification is claimed.

## References

[Android focus traversal](https://developer.android.com/develop/ui/compose/touch-input/focus/focus-traversal), [Compose accessibility traversal](https://developer.android.com/develop/ui/compose/accessibility/traversal) and [Amazon accessibility objects and events](https://www.developer.amazon.com/docs/fire-tablets/ft-implement-accessibility-fire-os) informed the implementation and platform-node checks.

## Draft image update

All 88 refreshed screenshots are saved across Amazon's 11 media locales, eight per gallery in canonical order. A fresh draft reload confirmed persistence; downloaded gallery files match all 88 local originals by SHA-256. All 11 media locales and 15 description locales show Complete. This confirms draft field completion, not release approval. No binary upload, submission or publication occurred.
