"""Bounded, non-root UID accounting around isolated fictional speech tests.

No packet capture, account lookup, device settings mutation or raw netstats export.
Missing accounting sections fail explicitly; absent target histories are recorded.
"""
import argparse
import datetime
import json
from pathlib import Path
import re
import subprocess
import time

PACKAGES = ("com.shiftrovia.app", "com.ivona.tts.oem", "com.svox.pico", "com.amazon.venezia")


def native_run_passed(output, expected):
    # A JUnit OK summary can include ignored/assumption-skipped cases.
    statuses = [int(v) for v in re.findall(r"^INSTRUMENTATION_STATUS_CODE: (-?\d+)$", output, re.MULTILINE)]
    return (re.search(rf"\bOK \({expected} tests?\)", output) is not None and "FAILURES" not in output
            and statuses.count(0) == expected and all(v in (0, 1) for v in statuses))


def parse_uid_history(raw, target_uids):
    if "UID stats:" not in raw or "UID tag stats:" not in raw:
        raise ValueError("Detailed UID accounting unavailable; no zero-traffic inference permitted")
    section = raw.split("UID stats:", 1)[1].split("UID tag stats:", 1)[0]
    result = {uid: {"rxBytes": 0, "txBytes": 0, "historyPresent": False} for uid in target_uids}
    active = None
    for line in section.splitlines():
        header = re.search(r"\buid=(\d+)\b.*\btag=(0x[0-9a-fA-F]+)\b", line)
        if header:
            uid, tag = int(header[1]), int(header[2], 16)
            active = uid if uid in result and tag == 0 else None
            if active is not None:
                result[active]["historyPresent"] = True
        elif active is not None and re.search(r"\bst=\d+\b", line):
            rx, tx = re.search(r"\brb=(\d+)\b", line), re.search(r"\btb=(\d+)\b", line)
            if not rx or not tx:
                raise ValueError("Unknown history bucket format; do not report zero")
            result[active]["rxBytes"] += int(rx[1])
            result[active]["txBytes"] += int(tx[1])
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--control-seconds", type=int, default=20)
    parser.add_argument("--settle-seconds", type=int, default=20)
    parser.add_argument("--test-class", default="com.shiftrovia.app.ProviderPrivacyTest,com.shiftrovia.app.StoreServiceBoundaryTest")
    parser.add_argument("--expected-tests", type=int, default=7)
    args = parser.parse_args()
    if not 5 <= args.control_seconds <= 45:
        parser.error("Control interval must be 5–45 seconds")
    if not 5 <= args.settle_seconds <= 45 or args.expected_tests < 1:
        parser.error("Settle interval must be 5–45 seconds and expected tests must be positive")
    args.output.mkdir(parents=True, exist_ok=True)

    def adb(*command):
        return subprocess.check_output([args.adb, *command], text=True, encoding="utf8", errors="replace", timeout=90)

    packages = {}
    for package in PACKAGES:
        raw = adb("shell", "dumpsys", "package", package)
        uid = re.search(r"\buserId=(\d+)\b", raw)
        if not uid:
            raise RuntimeError(f"Required installed package not found: {package}")
        packages[package] = {"uid": int(uid[1]), "sharedUidDeclared": "sharedUser=" in raw}

    def snapshot():
        adb("shell", "dumpsys", "netstats", "--poll")
        raw = adb("shell", "dumpsys", "netstats", "detail")
        values = parse_uid_history(raw, {p["uid"] for p in packages.values()})
        return {"utc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
                "packages": {pkg: values[info["uid"]] for pkg, info in packages.items()}}

    def delta(before, after):
        values = {}
        for pkg in packages:
            start, end = before["packages"][pkg], after["packages"][pkg]
            rx, tx = end["rxBytes"] - start["rxBytes"], end["txBytes"] - start["txBytes"]
            if rx < 0 or tx < 0:
                raise RuntimeError("Accounting reset during measurement; repeat instead of assuming zero")
            values[pkg] = {"rxBytes": rx, "txBytes": tx,
                           "historyPresentAfter": end["historyPresent"]}
        return values

    before = snapshot()
    time.sleep(args.control_seconds)
    control_end = snapshot()
    started = time.monotonic()
    result = adb("shell", "am", "instrument", "-w", "-r", "-e", "class",
                 args.test_class,
                 "com.shiftrovia.app.test/androidx.test.runner.AndroidJUnitRunner")
    elapsed = time.monotonic() - started
    (args.output / "instrumentation.txt").write_text(result, encoding="utf8")
    after = snapshot()
    time.sleep(args.settle_seconds)
    settled = snapshot()
    report = {"method": "Android netstats UID history, explicit poll followed by detail; tag-zero UID section only",
              "controlSeconds": args.control_seconds, "testSeconds": round(elapsed, 3),
              "settleSeconds": args.settle_seconds, "testClass": args.test_class,
              "expectedTests": args.expected_tests,
              "packageUids": packages, "snapshots": [before, control_end, after, settled],
              "controlDelta": delta(before, control_end), "testDelta": delta(control_end, after),
              "settleDelta": delta(after, settled),
              "nativeTestsPassed": native_run_passed(result, args.expected_tests),
              "limitations": ["Bounded aggregate OS accounting, not packet payloads or destinations",
                              "No causal attribution for shared UIDs, other same-UID work or store IPC",
                              "Zero delta or absent history does not prove no transmission or retention",
                              "System services and deferred traffic outside the window are not covered"]}
    (args.output / "uid-network.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf8")
    if not report["nativeTestsPassed"]:
        raise RuntimeError("Native tests did not pass; inspect the saved instrumentation result")
    print(json.dumps({"nativeTestsPassed": True, "controlDelta": report["controlDelta"],
                      "testDelta": report["testDelta"], "settleDelta": report["settleDelta"]}))


if __name__ == "__main__":
    main()
