# Amazon localization corrections — 0.4.2

28 November 2026. Development delivery only; do not publish or submit.

## Corrected scope

All 428 interface strings are protected by AI editorial corrections in each of ten non-English Amazon variants: German, French, Spanish, Italian, Dutch, Polish, Brazilian Portuguese, European Portuguese, Swedish and Japanese (4,280 values). Six additional Mexican Spanish overrides distinguish payslips and allowances. French/Spanish regional resources inherit the corrected wording. Explicit English GB/US/AU/IN resources complete coverage of the 15 description locales offered by Amazon.

This pass extends the earlier comparison terminology corrections to salary preparation, contractual payment counts, workload preferences, onboarding, help, privacy, backups, billing, errors, timers, voice instructions and all remaining labels. Japanese formatting-region guidance no longer reverses employment rules and display formatting. Japanese gross/underpayment wording, annual salary versus bank-account payments, unpaid breaks and distinct half-up/half-even rounding labels are protected. ISO input tokens retain YYYY-MM-DD and HH:MM. Long repeated allowance instructions are replaced with concise eligibility guidance. Brazilian contracheque, Portuguese recibo de vencimento and Mexican recibo de nómina remain distinct.

Tables live outside the machine cache and are reapplied after localization generation. Every reviewed source string is recorded in amazon-editorial-source.json: new keys or changed English wording require an editorial update. A numeric build-version change is permitted while changes to its release-status meaning still fail validation. Composed help uses corrected reusable paragraphs. Canonical technical identifiers and explicit command-option syntax are retained.

## App-language consistency

Displayed navigation labels are accepted as exact speech commands alongside existing aliases. This fixes cases such as French Paie and Dutch Inkomsten without dropping older commands. It does not establish recognition-provider compatibility.

The multilingual salary test exposed a popup-language mismatch: a French page could open a device-English salary dialog. The app now retains a dedicated selected-language context for its text and regional formatting, and explicitly supplies it inside financial forms and date pickers. The native checks retain localized calculator/close assertions and verify 36,000 / 12 = 3,000 without saving a salary record.

## Verification and limitations

27 resource configurations each contain 428 strings with valid placeholders. The Amazon gate checks 20 default/regional configurations. Thirteen regression tests cover financial meaning, English payroll leakage, exact protected values, source drift/new keys, version meaning, Android escaping, placeholders, ISO format tokens, repetition, distinct rounding choices and backward-compatible navigation aliases.

Final native source/run, executed test totals, build logs and screenshot provenance are recorded in RELEASE_READINESS.md. The capture test exercises salary preparation and repeated setup in all 15 Amazon description locales, retaining three extra QA images per locale alongside the eight store captures.

These are AI editorial corrections, not professional linguistic approval. Native-speaker financial/regional review, plural and grammatical review, speech providers, accessibility/font scaling and physical devices remain unapproved. Non-Amazon preview languages retain machine-generated text requiring further review. Translation-preview banners remain visible. No tax calculation, employment-law entitlement or universal device compatibility is implied.

## Screenshots and Amazon draft

Regenerate from passing native source only. SCREENSHOT_MANIFEST.csv records every source image, composition hash and CI run. Fictional GBP/London fixtures illustrate recorded work, not local tax support. AMAZON_UPLOADS.json records the observed draft replacement and retained-image counts.

Amazon offers 15 description locales and 11 media locales in this draft. Dutch, Polish, European Portuguese and Swedish packages remain in GitHub where the portal has no media slot. Required-field Complete badges are not release approval. No binary upload, release submission, publication, content-rating certification or privacy declaration is authorized by this work.

Historical 0.4.2 result: 180 JVM, 23 native, 9 receipt-verifier and 13 localization regression tests passed. Lint has zero errors, 144 warnings and one informational finding. All 192 compositions passed asset checks. The Amazon draft retains 88 saved images across all 11 offered media locales, with 64 replaced and 24 byte-identical images retained; all 15 description locales show Complete. No publication or submission occurred.

Subsequent 0.4.3 accessibility delivery: all 25 native tests pass on source 7d7e1da26410b89b4f8975b4c0d5dddd9950e2b4 / run 46141158015. The complete 192-image normal-scale package was regenerated and all 88 offered Amazon media images were replaced. The editorial wording remains protected; professional language approval is still pending. See ACCESSIBILITY_LAYOUTS.md and the current AMAZON_UPLOADS.json.
