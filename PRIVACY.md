# Shiftrovia privacy notice

Updated 2 December 2026. This notice describes Shiftrovia's current implementation and production configuration. The app has been submitted to Amazon for review. Submission does not establish store approval or completion of every production/device validation; see the release checklist for remaining reviews.

## Work records and settings

Shiftrovia stores employer nicknames, jobs, shifts, breaks, rates, allowances, salary periods, payslip entries and comparison history locally in the app's private storage. Core calculations, workload observations, assistant command parsing and help search run on device without a mandatory account or remote AI service. The app does not include an advertising or analytics SDK. The Room database is protected by the operating-system app sandbox; it is not separately encrypted by the app.

Display preferences, setup completion, workload thresholds, notification choices and app-lock choices are device settings. They are not included in financial-record backups. Workload notifications use generic text without employer names or pay figures. Notifications and speech are optional.

## Documents, backups and exports

Imported supported documents are encrypted using a device-bound Android Keystore key. Manual password-encrypted backups include financial records and supported attachments. Keep the backup password separately; removing the app can remove local records and device keys. Restore replaces records after validation.

Timesheet/document exports, clipboard copies and files you share leave the app's protection. Delete all records removes local work records and document keys and disables workload notifications. It does not erase copies you exported, files held by other apps, backups you retained, or any store/provider records.

## Voice and purchases

Recognition is delegated to an installed speech provider only when you choose dictation. That provider may process speech using its own services and privacy terms. Work-record payloads are not attached to recognition requests. Reading a financial summary explicitly supplies its text to an installed offline-capable text-to-speech voice. Provider availability and behavior require device-specific verification; touch and text alternatives remain available.

On the Fire KFTRWI / Android 9 configuration checked on 28 November 2026, no compatible dictation provider was available. The app displayed its text-input fallback. IVONA and Pico completed fictional text-to-speech samples with voices reporting no network requirement. IVONA itself has internet permission: these checks do not establish that a provider never communicates with its services or retains no data. An Alexa service installed on a device does not by itself make it compatible with the app's dictation interface.

Further checks recorded no increase in the app's or tested speech providers' Android UID network counters during short idle, fictional-speech and post-test windows. Some UIDs had no accounting history. These aggregate observations do not inspect network payloads, service-to-service traffic, later activity or retention. Speech-provider privacy terms still apply when using an offline voice.

Optional Amazon purchase/restore support, when commercially configured, uses Amazon and a receipt-verification service hosted on Cloudflare Workers. Amazon approved the £4.99 base-price, one-time Premium entitlement on 2 December 2026. Ordinary development builds keep commercial billing disabled. The production verifier receives the Amazon user and receipt identifiers over HTTPS and sends them to Amazon's Receipt Verification Service. Shift, salary, payslip and document contents are not sent to the verifier.

The verifier returns a signed entitlement assertion containing hashes of those identifiers, product identity, access status and validity times. The app retains verified purchase proofs locally. The verifier has no application receipt database and its code does not log request bodies, identifiers or Amazon verification URLs. Worker observability is disabled. Cloudflare still handles requests and infrastructure metadata under its own service practices; this is not a claim that third parties retain no data. Approximate rate-limit counters use a hash of the Amazon account identifier and apply separately in each Cloudflare location. Amazon, Cloudflare and installed speech providers have their own terms and data practices. Production purchase/restore and final vendor/privacy review remain release requirements.

## Delete your data

You do not need a Shiftrovia account to delete your local records. On each device containing your records:

1. Open Shiftrovia and choose **More**.
2. Scroll to **Privacy** and choose **Delete all local records**.
3. Read the warning, then choose **Delete** to confirm. Choose **Cancel** to keep the records.

This removes the app's employers, jobs, shifts, salary and planning records, payslip comparisons and revisions, timer records, imported encrypted attachments and local purchase proofs. It removes the attachment encryption key and cancels recorded shift/pay reminders and workload notifications. Display preferences, setup completion and app-lock settings remain device settings; use Android's app-storage controls if you also want to clear those settings.

Delete exported reports, calendar files, clipboard copies and password-encrypted backups separately in the apps or storage locations where you saved them. Repeat deletion on other devices with restored copies. Deleting Shiftrovia records does not cancel an Amazon purchase or erase information held independently by Amazon or a speech provider; use that provider's privacy controls or support process.

The publisher cannot remotely erase the private database on your device. For help following these steps, use the private developer support contact shown in the Amazon listing. Do not post personal records or deletion requests containing private information in public GitHub issues.

## Support

Use the developer support contact shown in the Amazon listing, or see [support guidance](SUPPORT.md). GitHub issues are public: do not attach wages, payslips, employer details, passwords, receipts, backups or other private records. This notice describes implementation behavior and does not certify legal compliance or physical-device compatibility.
