# Amazon localization corrections — 0.4.1

28 November 2026. Development delivery only; do not publish or submit.

## Corrected scope

166 protected keys per variant across German, French, Spanish, Italian, Dutch, Polish, Brazilian Portuguese, European Portuguese, Swedish and Japanese: 1,660 AI editorial corrections. Six additional Mexican Spanish terms distinguish the payslip and allowances. French/Spanish regional resources inherit corrected wording; India English now has an explicit resource set. The 15 Amazon description locales are covered by these families and English GB/US/AU/IN.

The corrected text covers comparison headings and directions, gross versus net, unknown values versus zero, the underpayment warning, immutable revisions, currency/rate history, shift planning versus completed work, fixed payments, salary extras, rounding, local speech privacy, destructive deletion, backup/restore, help and allowance/assistant editing. Japanese no longer describes the gross amount as global wages or changes an underpayment warning to overpayment. Audited English payroll terms are absent from all 428 strings in each Amazon non-English resource variant. Brazilian contracheque, Portuguese recibo de vencimento and Mexican recibo de nómina terminology are distinct.

The correction tables live outside the machine cache and are applied after every localization generation. Composed help uses corrected reusable paragraphs and dedicated localized instructions. Canonical technical identifiers (UTC, ISO, PDF, CSV and command option syntax) are deliberately retained.

## Verification and limitations

27 resource configurations each contain 428 strings with valid placeholders. The Amazon regression gate checks 20 default/regional resource sets, protected text and English leakage. Six mutation tests check the historical Japanese meaning errors, English leakage, damaged placeholders, missing/changed resources and Android escaping. These checks run in CI alongside JVM, native and receipt-verifier tests. See RELEASE_READINESS.md and native evidence for the final immutable source/run and counts.

This is a targeted editorial correction, not a claim that all 428 strings have professional linguistic approval. Uncorrected machine-generated text, plural forms, speech providers, accessibility/font scaling and regional payroll interpretation still require native-speaker and device review. Translation-preview banners remain visible. No jurisdiction-specific tax, labour-law entitlement or universal device compatibility is implied.

## Screenshots and Amazon draft

Regenerated all 24 native locale sessions / 192 compositions from passing final source 4c5d249b8f37674f7be4ea50340137d159f82704, CI run 46128401791. Never relabel older images as current. The screenshot manifest records exact source captures, output hashes and CI run. Fictional GBP/London fixtures illustrate existing records, not local tax support.

Amazon offered 15 description locales but only 11 media locales when checked. Retain Dutch, Polish, European Portuguese and Swedish packages in GitHub even where the portal has no media slot. AMAZON_DRAFT.md records the final observed upload results. No release track, binary upload, content-rating certification, privacy declaration or submission is authorized by this work.

Final result: 180 JVM tests, 23 native tests, 9 receipt-verifier tests and 6 localization mutation tests passed. All 192 compositions passed asset checks. All 11 offered Amazon media locales have eight saved images each (88 total); all 15 description locales show Complete. See AMAZON_UPLOADS.json. No publication or submission occurred.
