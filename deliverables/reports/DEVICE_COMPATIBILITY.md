# Device and voice capability report

Date: 28 November 2026. No physical Fire model is certified.

| Configuration | Status | Evidence |

|---|---|---|

| Native API 30 Android emulator — historical 0.4.3 | PASS for that source | GitHub Actions run 46141158015, commit 7d7e1da; all 25 instrumented tests passed. KVM, x86_64 google_apis image, tablet window 1920×1200, density 240. Native Compose captures exclude system chrome. |

| Payslip entry and correction | PASS | Actual manual form entry, £70 review, corrected match, immutable prior revision. |

| Room, documents, restore | PASS | Native persistence, decimal serialization, migrations 1→2 and 2→3, AES-GCM tamper rejection, wrong-password preservation and attachment rekeying. |

| Local Windows emulator | FAIL | CPU firmware virtualization disabled; software QEMU versions 37.2.13, 35.5.10 and 34.x exit with access violation 0xC0000005 before boot. tools/emulator_probe.py reproduces failure. No BIOS changes made. |

| Testing alternative | PASS | Hosted Linux KVM runner boots and executes the actual app. It resolves the native-testing blocker, not the local firmware condition. |

| Physical Fire KFTRWI / Android 9 API 28 | PASS for tested scope | 29 native cases passed, two emulator-only display cases skipped; all 24 normal capture locales completed. Native landscape app window 1920×1092 at density 240. This is not broad physical-device certification. |

| Other Android APIs/devices | NOT TESTED | minSdk 26 / target 35 are build settings, not a compatibility promise. |

| Orientation and large text — historical 0.4.3 | PASS for that tested matrix | Phone/tablet-sized API 30 windows, portrait/landscape, 200% text in English GB/German/Arabic; strict monetary text-layout checks, landscape calendar targets and rotation/live 150% font-change form retention. See ACCESSIBILITY_LAYOUTS.md. |

| Built-in Fire VoiceView | PASS for scoped interaction | Version 1.0.1121.0_100117810 continuously bound in 23 monitored samples while all six accessibility/keyboard cases passed. Raw output retained. Spoken audio was not audited. |

| TalkBack / additional accessibility combinations | NOT TESTED | Actual TalkBack, speech listening, braille and switch-access review remain required. |

| Amazon purchase sandbox | BLOCKED | Approved SKU, store authentication public key, signed-verifier deployment/key and App Tester/device setup required. |

## Voice

All device/locale recognition and TTS combinations remain NOT TESTED. The app checks installed recognition service/activity availability and TTS language availability. Opt-in voice navigation accepts localized exact phrases; cancelled, unmatched and unavailable recognition offers touch fallback. It can prepare conservative assistant date/time drafts for review; it cannot save them automatically or send enquiries. Spoken feedback is optional. Recognition may use the installed provider's own network service; app records are never supplied to it.

English, French, Spanish, German and Arabic have explicit command dictionaries. Other preview locales use localized navigation labels. Structural dictionary validation does not establish language/accent/provider support. Validate real recognizer launch, denial, cancellation, service absence, provider data use and TTS behavior for each proposed launch locale.

## Physical release test matrix

Record model, Fire OS/API, ABI, RAM, screen density, orientation, locale/font scaling, accessibility service, recognizer and TTS provider. Exercise onboarding, jobs/rates, timers across restart, scheduled/cancelled work, overtime/DST/breaks, fixed payments, payslip correction/history, PDF import/preview/export, encrypted backup/restore/deletion, app lock/backgrounding, notification denial/reboot, offline core use and purchase/restore/cancellation. Hosted emulator evidence cannot certify physical Fire support.

Salary/assistant extension: the exact-period salary comparison, edited enquiry copy, reviewed overnight draft, schema 3→4 migration and legacy backup upgrade passed on the emulator. Dictation and offline-capable TTS selection compile but remain NOT TESTED on physical providers/devices.


Workload/setup extension: configured policy and display choices, real employer/pay-period/time-zone/shift creation, empty-install skip, repeated setup, local help search, Arabic RTL help, cross-employer in-app alerts, explicit notification receiver delivery and cancellation are exercised by the hosted native suite. These checks do not establish API 33+ permission-denial, force-stop/Doze, reboot delivery or physical Fire behavior. Workload scheduling is restored on launch/boot/clock/time-zone changes in source; OEM delivery remains unverified.

Allowance/command extension: full independent allowance editing, duplication/removal, cancelling unsaved edits, historical currency preservation and richer reviewed command saving are covered by the hosted native suite. Store captures now include English India and Mexican Spanish locale sessions; these remain preview assets, not local tax or physical-device certification.

Localization 0.4.3: the hosted native suite passed after the Amazon language corrections and captured all 24 locale sessions. This provides emulator rendering evidence; native-speaker, screen-reader, large-font and physical Fire review remain pending.

The 0.4.3 capture journey also checks the localized salary dialog, annual/payment-count calculation and cancellation, plus repeated setup, in every one of the 15 Amazon description locales. This caught and verifies the selected-app-language/device-language dialog boundary. It retains 45 additional QA images. Exact visible navigation labels are structurally accepted as speech aliases; installed speech-provider behavior remains NOT TESTED.

Accessibility 0.4.3: 12 comparison captures cover phone/tablet-sized windows, portrait/landscape and 200% system text in English GB, German and Arabic. A thirteenth capture records a rotated unsaved shift after a live 150% font change. Calendar minimum targets, headings, single checkbox actions, error semantics and cancellation are checked. See ACCESSIBILITY_LAYOUTS.md for exact scope and remaining review; no general accessibility or device certification is implied.

## 0.4.4 execution limits

Source f55b5c5: current physical evidence is under native-validation/f55b5c5. GitHub Actions dispatch returned “Actions has been disabled for this user”; no current API 30 rerun is claimed. The prior 0.4.3 large-text/orientation matrix remains historical evidence. Applying phone-size display overrides destabilized the Fire system UI; the run was stopped and the tablet restarted after restoring its original size/font settings. Current display-override tests skip physical hardware. Native-resolution verification subsequently passed. Original display, font, accessibility/touch exploration and animation settings were restored, and only fictional records from this newly installed QA app were cleared after capture import.
