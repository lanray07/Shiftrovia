# Cold-start restore investigation — 28 November 2026

**Scoped revalidation: PASS. Original intermittent failure cause: UNPROVEN. Commercial release: BLOCKED.** Five real Fire reboots completed: three ordinary cold restores and two deliberately late-reply restores. The earlier intermittent failure did not recur naturally in these ordinary runs. No production bug was established, so the production billing implementation and its 30-second deadline were left unchanged.

## Evidence and hypotheses

The original failure revalidated the signed cache, forwarded the first page and then waited unsuccessfully for the next page. It did not record request age or whether the forwarded response was still current. The baseline repeat with the existing diagnostic APK passed again. A further two ordinary reboot runs with enhanced request-age diagnostics passed. That sample cannot prove the earlier event is eliminated.

Four hypotheses guide the investigation: a response arrived after its deadline; the test held an on-time response until after its deadline; a response belonged to an obsolete request; or the first page was accepted but its continuation reply was delayed/lost. The historical missing-next-page message alone does not establish that the first page was rejected. New request markers, request-relative callback and handler timestamps, current-request booleans and busy/error state distinguish those paths without exporting raw IDs. Exact observations are in EVIDENCE.json. The ordinary runs show current requests and prompt forwarding; they do not identify the cause of the historical failure.

Controlled tests then held unchanged genuine first-page and continuation-page responses until at least 33 seconds after their requests. Each observed the existing production deadline release busy state with an error. Delivering the expired response left that state unchanged and issued no continuation, reproducing the mechanism that can produce the old missing-next-page symptom. The visible localized Restore button remained enabled. Actually clicking it reset the cursor and recovered all 21 fixture SKUs, with genuine 10/10/2 history pages and RVS sandbox verification. This confirms safe deadline/retry behavior, not the timing or origin of the historical event.

## Changes and checks

The sandbox driver adds `--cold-restore-case normal`, `late-first` and `late-continuation`. Each performs a real reboot with an actual restore continuation held, checks persisted cache and tester-fixture bytes, reestablishes local test routing and revalidates the signed cache against the actual SDK user before explicit restore. The enhanced native test records request-relative timings and tests the late-reply/retry path. The test-controller ceiling is 240 seconds for these multi-attempt scenarios; the production 30-second deadline is unchanged.

Twenty-one native invocations passed without skips: three baseline invocations, twelve across four enhanced cold profiles and six existing page-recovery regressions, including explicit process-stop recovery. Five intentionally interrupted reboot invocations and the process-stop interruption are excluded from passing counts. The historical failure remains archived under native-billing-metadata/20261128/boot-investigation, rather than being rewritten as a pass.

Default and explicit sandbox builds pass. Current-input JVM results total 180 passing tests; Python checks total 24 and verifier checks total 11. Lint has zero errors, 144 warnings and one information finding. The default debug APK hash matches the prior metadata artifact. ZIP-entry comparison shows that only META-INF/version-control-info.textproto differs in the current unsigned release, because Gradle embeds the changed Git revision. Executable/resource entry contents are unchanged. The current unsigned release is archived with that provenance, and the matching debug artifact is referenced. Sandbox keys/trust remain isolated; production billing remains disabled. Source and artifact hashes are in EVIDENCE.json.

No new strings, screenshots, layouts, permissions or data flows were added. Test routing, fixture and reverse mappings were restored, isolated packages removed, original fictional User 1 and Default response settings verified, and the primary installed APK left unchanged. Tests use the official App Tester and RVS Cloud Sandbox; no real payment was made.

## Reproduce and release gate

After preparing the explicit sandbox assets/APKs as in AMAZON_BILLING_SANDBOX.md:

```powershell
python tools/run_billing_sandbox.py --cold-restore-case normal
python tools/run_billing_sandbox.py --cold-restore-case late-first
python tools/run_billing_sandbox.py --cold-restore-case late-continuation
```

Run one controller at a time. A case reboots the connected Fire and removes only the isolated sandbox packages during teardown. It does not test offline/abrupt-power-loss boots, other accounts/devices, unflushed-write interruption or continuous reconciliation. Late delivery is deliberately injected at the listener; no natural provider outage is claimed.

The unpublished free test-entitlement draft now names repeated cold-start restores and late page replies after device reboot. Reload confirmed the saved description and Ready to Submit; main Release Tracks says No releases created. Audience 18+, rating Complete, privacy Saved for review and existing GitHub URLs remain saved. No consumer assets or privacy answers changed.

Further cold-start investigation remains open because the original cause is unproven. Production verifier/SKU/pricing/signing, paid live-store/DevTest/DRM, approved launch translations, final publisher/privacy review, TalkBack/spoken-output listening and broader device approval also remain incomplete. The conditional submission requirement is unmet. No binary upload, app/IAP submission, publication or production deployment occurred.
