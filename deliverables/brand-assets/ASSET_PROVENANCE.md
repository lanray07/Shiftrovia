# Original assets

`icons/shiftrovia-master.svg`: original programmatic calendar/clock mark; matching native vectors, adaptive foreground, background and monochrome icon are in `app/src/main/res`. Palette is a provisional design choice.

The refined version is `icons/shiftrovia-premium-master.svg`, with premium 512/1024 PNG previews and matching updated Android foreground/monochrome vectors. `icons/shiftrovia-amazon-114.png` and `shiftrovia-amazon-512.png` use square, edge-to-edge backgrounds without baked rounded corners. They are rendered directly at size from original geometry by `tools/render_brand_icon.py`; they are not enlarged thumbnails. The rounded versions are brand previews, not the Amazon upload variants. Current Amazon icon dimensions and edge styling were checked on 27 November 2026 at https://developer.amazon.com/docs/app-submission/add-store-listing-information.

`store-assets/screenshots/` contains compositions around actual native Android captures, not generated UI. Every locale has eight 2560×1600 PNGs with localized headlines, fictional records, a review-preview footer and SHA-256 provenance in `SCREENSHOT_MANIFEST.csv`. Chromium is used only as a static SVG compositor to shape Arabic/Indic/CJK text, not to build an application website. Source captures and native test results remain under `native-validation/`. Financial translation/editorial approval and physical Fire review are pending; these assets have not been submitted.

`lifestyle/onboarding-workers.png`: generated with the built-in image-generation tool using the `imagegen` skill, and copied into `app/src/main/res/drawable-nodpi/onboarding_workers.png`. The illustration is integrated into onboarding. It contains fictional people and no employer branding. It is artwork, not an actual application screenshot.

Final generation prompt:

> Create an original premium onboarding illustration for Shiftrovia, a personal shift planner and payslip comparison Android app. A warm contemporary editorial digital illustration on ivory #FAF8F3 background, two relatable diverse adult workers at a home kitchen table reviewing a simple unbranded calendar and paper payslip together; an adult Black woman healthcare worker in plain teal scrubs with no logos and an adult South Asian man warehouse worker in a navy shirt, empathetic calm confident mood. Stylised geometric shapes, sophisticated restrained midnight navy #172B42 emerald teal #259B85 soft mint and muted amber palette, soft hand drawn texture, crisp harmonious composition, no gradients, no text, no numbers, no logos, no medical or government insignia, no third party branding. Landscape 3:2 composition with generous whitespace. Output an illustration asset, not a phone mockup or app screenshot.

The artwork was visually inspected after generation. Store-specific promotional graphics and the full illustrated feature package remain outstanding. Trademark and marketplace clearance are not implied by asset creation.
