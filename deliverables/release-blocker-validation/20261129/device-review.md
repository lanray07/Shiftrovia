# Device compatibility review — 29 November 2026

The six disabled new tablet codes in the draft correspond to Android 16/API 36 devices. Amazon lists ATROWI/ATROUWI for Alexa Tablet 8 and ATSPWI/ATSPUWI for Alexa Tablet 12 Pro; its Alexa Tablet 11 page lists ATTQUWI. The draft additionally displays ATTQWI, which is not individually confirmed by that public page. Do not silently normalize or invent the missing model mapping.

Sources checked on 29 November 2026:
- https://developer.amazon.com/docs/device-specs/device-specifications-alexa-8-models
- https://developer.amazon.com/docs/device-specs/device-specifications-alexa-12-pro-models
- https://developer.amazon.com/docs/device-specs/device-specifications-alexa-11-models
- https://developer.amazon.com/docs/app-submission/device-filtering-and-compatibility
- https://developer.android.com/about/versions/16/behavior-changes-16

The candidate targets API 35. Amazon's compatibility guidance lists target API 36 for Fire OS 16. Together with the actual console warning, this supports an API-target mismatch as the explanation for the new-device exclusions; public specifications alone are not a test of Shiftrovia on those devices.

Changing the target requires Android 16 behavior review: enforced edge-to-edge, predictive-back dispatch changes, and large-screen adaptive layouts. Only SDK 35 is installed locally. The attached KFTRWI is API 28, so its passing tests cannot verify API 36 behavior. Target/min SDK and selected devices were not changed. Fire TV/Automotive remain outside the tested app scope.

Required engineering work before enabling API 36 devices: install a supported SDK/toolchain, build and run an API 36 environment, test navigation/back, portrait/landscape/resizing and large text, notifications/permissions, document pickers/backup, voice fallback and billing, then repeat old-Fire regressions and inspect the console's newly parsed candidate. A target bump without these results does not close this gate.

Owner action: provide access to an Android 16 Alexa tablet or an acceptable test environment if broad launch support is required. Alternatively approve an explicitly limited launch device list after compatibility review; the default 12 selected tablets do not establish 12 tested models. Current no-submission instructions remain in force.
