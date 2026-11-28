"""Run only the isolated Fire/App Tester billing test, restoring shared device state."""
import json
import os
from pathlib import Path
import subprocess
import time
import argparse
from measure_provider_network import native_run_passed

ROOT = Path(__file__).resolve().parents[1]
LOCAL = ROOT / ".tools/billing-sandbox"
ADB = Path(os.environ.get("ANDROID_HOME", str(Path.home() / "AppData/Local/Android/Sdk"))) / "platform-tools/adb.exe"
PACKAGE = "com.shiftrovia.app.sandbox"


def adb(*args, check=True):
    return subprocess.run([str(ADB), *args], capture_output=True, text=True, check=check, timeout=300)


def main():
    adb.binary = ADB
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--failure-flows", action="store_true")
    parser.add_argument("--race-flows", action="store_true")
    parser.add_argument("--ordering-flows", action="store_true")
    parser.add_argument("--pagination-flows", action="store_true")
    parser.add_argument("--page-recovery-flows", action="store_true")
    parser.add_argument("--boot-recovery-flows", action="store_true")
    parser.add_argument("--cold-restore-case", choices=["normal", "late-first", "late-continuation"])
    parser.add_argument("--metadata-loss-flows", action="store_true")
    parser.add_argument("--metadata-loss-case", choices=["product","user","both","uncached-both","overlap"])
    parser.add_argument("--page-recovery-case", choices=["fail-second", "fail-final", "missing-page", "process-restart", "initial-loss", "device-reboot"])
    parser.add_argument("--failure-phase", choices=["product-failed", "user-failed", "updates-failed", "purchase-failed", "invalid-sku", "revocation", "revoked-repeat"])
    args = parser.parse_args()
    LOCAL.mkdir(parents=True, exist_ok=True)
    assert adb("get-state").stdout.strip() == "device", "One authorized Fire device required"
    assert not adb("shell", "pm", "path", PACKAGE, check=False).stdout.strip(), "Do not replace an existing sandbox install"
    assert not adb("shell", "pm", "path", PACKAGE + ".test", check=False).stdout.strip(), "Do not replace an existing sandbox test install"
    assert not adb("reverse", "--list").stdout.strip(), "Existing reverse mappings: configure manually rather than replace"
    original_mode = adb("shell", "getprop", "debug.amazon.sandboxmode").stdout.strip()
    main_apk = adb("shell", "pm", "path", "com.shiftrovia.app").stdout.strip().removeprefix("package:")
    main_hash = adb("shell", "sha256sum", main_apk).stdout.split()[0]
    original = LOCAL / "run-original-amazon.sdktester.json"
    existed = adb("shell", "test", "-f", "/sdcard/amazon.sdktester.json", check=False).returncode == 0
    if existed:
        adb("pull", "/sdcard/amazon.sdktester.json", str(original))
    fixture = json.loads(original.read_text(encoding="utf-8-sig")) if existed else {}
    fixture.update(json.loads((LOCAL / "generated/amazon.sdktester.json").read_text()))
    if args.pagination_flows or args.page_recovery_flows or args.boot_recovery_flows or args.page_recovery_case or args.cold_restore_case or args.metadata_loss_flows or args.metadata_loss_case:
        fixture.update({f"com.shiftrovia.pagination.probe.{i:02d}":{"itemType":"ENTITLED","price":0.0,"title":f"Pagination fixture {i}","description":"Local test only; no real payment."} for i in range(21)})
    merged = LOCAL / "run-merged.json"
    merged.write_text(json.dumps(fixture), encoding="utf8")
    server = None
    installed = False
    test_installed = False
    try:
        adb("shell", "setprop", "debug.amazon.sandboxmode", "debug")
        adb("push", str(merged), "/sdcard/amazon.sdktester.json")
        adb("reverse", "--no-rebind", "tcp:8443", "tcp:8443")
        with (LOCAL / "server.log").open("w") as log:
            server = subprocess.Popen(["node", "backend/receipt-verifier/local-sandbox.mjs", str(LOCAL / "generated")],
                cwd=ROOT, stdout=log, stderr=log, creationflags=subprocess.CREATE_NO_WINDOW if os.name == "nt" else 0)
            time.sleep(2)
            assert server.poll() is None, "Local verifier did not start; inspect ignored server log"
            adb("install", str(ROOT / "app/build/outputs/apk/sandbox/app-sandbox.apk"))
            installed = True
            adb("install", str(ROOT / "app/build/outputs/apk/androidTest/sandbox/app-sandbox-androidTest.apk"))
            test_installed = True
            if args.metadata_loss_flows or args.metadata_loss_case:
                from billing_recovery_scenarios import run
                return 0 if run(adb, LOCAL, PACKAGE, metadata=args.metadata_loss_case or 'all') else 1
            if args.page_recovery_flows or args.boot_recovery_flows or args.page_recovery_case or args.cold_restore_case:
                from billing_recovery_scenarios import run
                return 0 if run(adb, LOCAL, PACKAGE, args.page_recovery_case, args.boot_recovery_flows, cold=args.cold_restore_case) else 1
            if args.ordering_flows or args.pagination_flows:
                from billing_ordering_scenarios import run
                return 0 if run(adb, LOCAL, PACKAGE, args.pagination_flows) else 1
            if args.race_flows:
                from billing_race_scenarios import run
                return 0 if run(adb, LOCAL, PACKAGE) else 1
            if args.failure_flows or args.failure_phase:
                from billing_failure_scenarios import run
                passed = run(adb, LOCAL, PACKAGE, args.failure_phase)
                return 0 if passed else 1
            result = adb("shell", "am", "instrument", "-w", "-r", "-e", "class",
                "com.shiftrovia.app.SandboxBillingTest#sdkPurchaseCancelDuplicateRestoreAndSignedCacheAreRealSandboxFlows", PACKAGE + ".test/androidx.test.runner.AndroidJUnitRunner", check=False)
            (LOCAL / "instrumentation.txt").write_text(result.stdout + result.stderr, encoding="utf8")
            adb("pull", f"/sdcard/Android/data/{PACKAGE}/files/billing-evidence/sdk-flow.json", str(LOCAL / "sdk-flow.json"), check=False)
            passed = result.returncode == 0 and native_run_passed(result.stdout, 1)
            print("Sandbox integration: " + ("PASS" if passed else "FAIL; inspect .tools/billing-sandbox/instrumentation.txt"))
            if not passed:
                print(result.stdout[-7000:])
    finally:
        if test_installed:
            adb("uninstall", PACKAGE + ".test", check=False)
        if installed:
            adb("uninstall", PACKAGE, check=False)
        if server is not None:
            server.terminate()
            server.wait(timeout=10)
        adb("reverse", "--remove", "tcp:8443", check=False)
        if existed:
            adb("push", str(original), "/sdcard/amazon.sdktester.json")
        else:
            adb("shell", "rm", "/sdcard/amazon.sdktester.json")
        # Android shell otherwise drops an empty final argv; quote that value explicitly.
        adb("shell", "setprop", "debug.amazon.sandboxmode", original_mode or "''")
        assert adb("shell", "getprop", "debug.amazon.sandboxmode").stdout.strip() == original_mode
        assert adb("shell", "sha256sum", main_apk).stdout.split()[0] == main_hash, "Main app APK changed"
        if existed:
            restored = LOCAL / "restored-amazon.sdktester.json"
            adb("pull", "/sdcard/amazon.sdktester.json", str(restored))
            assert restored.read_bytes() == original.read_bytes(), "App Tester fixture was not restored exactly"
        print("Restored SDK routing, original App Tester fixture and reverse mapping; isolated apps removed")
        (LOCAL / "restoration.json").write_text(json.dumps({"sdkRoutingRestored": True,
            "appTesterFixtureRestored": True, "mainApkUnchangedSha256": main_hash,
            "reverseMappingsRestored": not adb("reverse", "--list").stdout.strip(),
            "isolatedSandboxRemoved": not adb("shell", "pm", "path", PACKAGE, check=False).stdout.strip()}, indent=2))
    return 0 if passed else 1


if __name__ == "__main__":
    raise SystemExit(main())
