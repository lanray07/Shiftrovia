"""Device-specific App Tester UI driver for the observed KFTRWI 1920x1200 landscape layout.

Only official tester settings and the exact isolated Shiftrovia transaction are changed.
Response settings must start at Default (verified in the captured preflight screen).
"""
import json
import re
import time
import xml.etree.ElementTree as ET
from measure_provider_network import native_run_passed


def transaction_button(root, package, action):
    assert action in ("Cancel", "Delete")
    parents = {child: parent for parent in root.iter() for child in parent}
    matches = [n for n in root.iter("node") if n.get("text") == "com.shiftrovia.premium.sandbox"]
    if len(matches) != 1: raise ValueError("Expected one visible sandbox transaction")
    target = matches[0]
    while target in parents:
        target = parents[target]
        nodes = list(target.iter("node"))
        buttons = [n for n in nodes if n.get("text") == action and n.get("class") == "android.widget.Button"]
        if len(buttons) == 1:
            assert any(n.get("text") == package for n in nodes), "Wrong transaction owner"
            assert sum(n.get("text") == "Sku:" for n in nodes) == 1, "Ambiguous transaction scope"
            assert buttons[0].get("package") == "com.amazon.sdktestclient"
            coords = list(map(int, re.findall(r"\d+", buttons[0].get("bounds"))))
            return ((coords[0]+coords[2])//2, (coords[1]+coords[3])//2)
    raise ValueError("No uniquely scoped Shiftrovia transaction action")


def run(adb, local, package, only=None):
    tester = "com.amazon.sdktestclient"
    output = local / "failure-flows"
    output.mkdir(exist_ok=True)
    touched = set()
    results = []

    def tap(x, y):
        focus = adb("shell", "dumpsys", "window", "windows").stdout
        current = next(line for line in focus.splitlines() if "mCurrentFocus=" in line)
        resumed = adb("shell", "dumpsys", "activity", "activities").stdout
        assert tester in current or ("PopupWindow" in current and re.search(r"mResumedActivity:.*com\.amazon\.sdktestclient/", resumed)), "Never operate production store UI"
        adb("shell", "input", "tap", str(x), str(y))
        time.sleep(.4)

    def menu():
        display = adb("shell", "dumpsys", "input").stdout
        assert "SurfaceOrientation: 3" in display, "Requires observed landscape orientation"
        assert "1200x1920" in adb("shell", "wm", "size").stdout, "Requires observed KFTRWI size"
        adb("shell", "am", "force-stop", tester)
        adb("shell", "am", "start", "-n", tester + "/.MainActivity")
        time.sleep(1)
        # Coordinates come from the observed official App Tester landing/menu screens.
        tap(470, 180)

    def configure(api, value):
        menu(); tap(600, 420)
        row = {"products": 534, "updates": 616, "user": 698, "purchase": 862}[api]
        tap(1785, row)
        # Popup anchors at the row: Default, SUCCESSFUL, FAILED; purchase has two more choices.
        index = {"Default": 0, "FAILED": 2, "INVALID_SKU": 4}[value]
        # Purchase menu fits above the bottom edge and therefore moves upward.
        top = 498 if api == "purchase" else row - 32
        tap(1750, top + 36 + 72 * index)
        touched.add(api)

    def phase(name, label=None):
        label = label or name
        result = adb("shell", "am", "instrument", "-w", "-r", "-e", "class",
            "com.shiftrovia.app.SandboxBillingTest#sdkFailureAndRevocationScenario", "-e", "billingPhase", name,
            package + ".test/androidx.test.runner.AndroidJUnitRunner", check=False)
        (output / f"{label}.txt").write_text(result.stdout + result.stderr, encoding="utf8")
        adb("pull", f"/sdcard/Android/data/{package}/files/billing-evidence/sdk-flow.json", str(output / f"{label}.json"), check=False)
        passed = result.returncode == 0 and native_run_passed(result.stdout, 1)
        results.append({"scenario": label, "passed": passed})
        (output / "results.json").write_text(json.dumps(results, indent=2))
        print(name + (": PASS" if passed else ": FAIL"), flush=True)
        if not passed:
            print(result.stdout[-4500:], flush=True)
        return passed

    def transaction(action):
        menu(); tap(600, 982)
        adb("shell", "input", "swipe", "1700", "1000", "1700", "350", "400")
        time.sleep(1)
        destination = local / "transaction-ui.xml"
        selected = None
        for _ in range(4):
            result = adb("shell", "uiautomator", "dump", "/sdcard/shiftrovia-tester-ui.xml", check=False)
            if "dumped to" in result.stdout:
                adb("pull", "/sdcard/shiftrovia-tester-ui.xml", str(destination))
                try: selected = transaction_button(ET.parse(destination).getroot(), package, action)
                except (ValueError, AssertionError): pass
                break
            time.sleep(.5)
        if selected is None:
            # Some Fire/App Tester screens expose no accessibility root. Require a reviewed,
            # explicitly acknowledged operator action; never guess a transaction coordinate.
            request = output / "transaction-action-request.json"
            done = output / "transaction-action-done.txt"
            done.unlink(missing_ok=True)
            request.write_text(json.dumps({"action":action,"sku":"com.shiftrovia.premium.sandbox","owner":package}))
            print("Scoped App Tester action needs visual review: " + action, flush=True)
            deadline=time.monotonic()+180
            while time.monotonic()<deadline:
                if done.exists() and done.read_text().strip()==action:
                    request.unlink(); done.unlink(); return
                time.sleep(.5)
            raise RuntimeError("No acknowledged scoped transaction action; stopped without guessing")
        tap(*selected)

    try:
        if only == "revocation":
            if not phase("restore-active", "baseline-restore"): return False
            transaction("Cancel")
            if not phase("revoked"): return False
            return phase("revoked-repeat")
        if only == "revoked-repeat": return phase("revoked-repeat")
        if only:
            api = {"product-failed":"products", "user-failed":"user", "updates-failed":"updates", "purchase-failed":"purchase", "invalid-sku":"purchase"}[only]
            configure(api, "INVALID_SKU" if only == "invalid-sku" else "FAILED")
            return phase(only)
        if not phase("restore-active", "baseline-restore"): return False
        for api, scenario in [("products", "product-failed"), ("user", "user-failed"), ("updates", "updates-failed")]:
            configure(api, "FAILED")
            if not phase(scenario): return False
            configure(api, "Default")
        for status, scenario in [("FAILED", "purchase-failed"), ("INVALID_SKU", "invalid-sku")]:
            configure("purchase", status)
            if not phase(scenario): return False
            configure("purchase", "Default")
        if not phase("restore-active", "restore-before-revocation"): return False
        transaction("Cancel")
        if not phase("revoked"): return False
        return phase("revoked-repeat")
    finally:
        for api in sorted(touched): configure(api, "Default")
        (output / "settings-restored.json").write_text(json.dumps({"responseSettingsRestoredToObservedDefault": sorted(touched)}))
