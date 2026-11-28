"""Actual SDK empty-receipt and held real-RVS-response scenarios; fictional App Tester users only."""
import json
import re
import subprocess
import time
from measure_provider_network import native_run_passed


def run(adb, local, package):
    output=local/"race-flows"; output.mkdir(exist_ok=True)
    generated=local/"generated"
    tester="com.amazon.sdktestclient"
    results=[]; audit=[]
    child=None

    def note(event):
        audit.append({"event":event,"monotonic":time.monotonic()})
        (output/"host-order.json").write_text(json.dumps(audit,indent=2))

    def wait(label, condition, seconds=75):
        deadline=time.monotonic()+seconds
        while time.monotonic()<deadline:
            if condition(): return
            if child is not None and child.poll() is not None: raise RuntimeError("Native run ended before "+label)
            time.sleep(.15)
        raise TimeoutError(label)

    def tap(x,y):
        resumed=adb("shell","dumpsys","activity","activities").stdout
        assert re.search(r"mResumedActivity:.*com\.amazon\.sdktestclient/",resumed),"Only official App Tester UI"
        adb("shell","input","tap",str(x),str(y)); time.sleep(.4)

    def menu():
        assert "1200x1920" in adb("shell","wm","size").stdout
        assert "SurfaceOrientation: 3" in adb("shell","dumpsys","input").stdout
        adb("shell","am","force-stop",tester)
        adb("shell","am","start","-n",tester+"/.MainActivity")
        time.sleep(.8); tap(470,180)

    def user(number):
        menu(); tap(600,190); tap(95,423+54*(number-1))
        note("fictional-user-"+str(number)+"-selected")

    def clear_gate():
        for name in ("gate-enabled","gate-release","gate-held.json"):
            (generated/name).unlink(missing_ok=True)

    def command(value):
        path=f"/sdcard/Android/data/{package}/files/billing-evidence/race-command.txt"
        source=output/"command.txt"; source.write_text(value)
        adb("push",str(source),path)

    def state():
        return adb("shell","cat",f"/sdcard/Android/data/{package}/files/billing-evidence/race-state.txt",check=False).stdout.strip()

    def phase(name, race=True):
        nonlocal child
        label=f"{len(results)+1:02d}-{name}"
        for leaf in ("race-command.txt","race-state.txt"):
            adb("shell","rm","-f",f"/sdcard/Android/data/{package}/files/billing-evidence/{leaf}")
        method="emptyAndInFlightScenario" if race else "sdkFailureAndRevocationScenario"
        args=["shell","am","instrument","-w","-r","-e","class","com.shiftrovia.app.SandboxBillingTest#"+method,
            "-e","billingRace" if race else "billingPhase",name,package+".test/androidx.test.runner.AndroidJUnitRunner"]
        with (output/(label+".txt")).open("w") as log:
            child=subprocess.Popen([str(adb.binary),*args],stdout=log,stderr=log)
            try:
                if race and name!="empty":
                    wait("actual Amazon response held",lambda:(generated/"gate-held.json").exists())
                    assert json.loads((generated/"gate-held.json").read_text())["realAmazonResponseReady"]
                    note(name+":real-response-held")
                    action="Delete" if name=="empty-inflight" else "Cancel"
                    menu(); tap(600,982)
                    adb("shell","input","swipe","1700","1000","1700","350","400")
                    request=output/"action-request.json"; done=output/"action-done.txt"
                    done.unlink(missing_ok=True)
                    request.write_text(json.dumps({"action":action,"sku":"com.shiftrovia.premium.sandbox","owner":package}))
                    print("Review active Shiftrovia sandbox transaction only: "+action,flush=True)
                    wait("reviewed scoped transaction action",lambda:done.exists() and done.read_text().strip()==action,60)
                    request.unlink(); done.unlink()
                    note(name+":store-state-changed")
                    command("changed")
                    wait("SDK observed new authoritative state",lambda:state()=="store-change-observed")
                    note(name+":SDK-change-observed-before-release")
                    (generated/"gate-release").write_text("release")
                    note(name+":real-response-released")
                    command("released")
                child.wait(timeout=120)
            finally:
                (generated/"gate-release").write_text("release")
                if child.poll() is None:
                    child.terminate(); child.wait(timeout=10)
                child=None
        text=(output/(label+".txt")).read_text()
        passed=native_run_passed(text,1)
        adb("pull",f"/sdcard/Android/data/{package}/files/billing-evidence/sdk-flow.json",str(output/(label+".json")),check=False)
        results.append({"phase":name,"evidence":label,"passed":passed})
        (output/"results.json").write_text(json.dumps(results,indent=2))
        print(name+(": PASS" if passed else ": FAIL"),flush=True)
        if not passed: print(text[-4000:],flush=True)
        return passed

    try:
        user(1); clear_gate()
        if not phase("restore-active",False): return False
        user(2)
        if not phase("empty"): return False
        for name in ("empty-inflight","cancel-inflight"):
            user(2 if name=="empty-inflight" else 1); clear_gate()
            if not phase("restore-active",False): return False
            clear_gate()
            (generated/"gate-enabled").write_text("hold-real-response")
            if not phase(name): return False
        return True
    finally:
        (generated/"gate-release").write_text("release")
        user(1)
        clear_gate()
        (output/"tester-restored.json").write_text(json.dumps({"fictionalUserRestored":1,"otherSettingsUnchanged":True}))
