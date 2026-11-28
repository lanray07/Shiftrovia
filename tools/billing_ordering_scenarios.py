"""Reorder unchanged real App Tester callbacks on the isolated Fire app."""
import re
import subprocess
import time
from measure_provider_network import native_run_passed


def run(adb,local,package,pagination=False):
    output=local/"ordering-flows"; output.mkdir(exist_ok=True)
    tester="com.amazon.sdktestclient"
    def user(number):
        assert number in (1,2,3), "Fictional App Tester users only"
        assert "1200x1920" in adb("shell","wm","size").stdout
        assert "SurfaceOrientation: 3" in adb("shell","dumpsys","input").stdout
        adb("shell","am","force-stop",tester)
        adb("shell","am","start","-n",tester+"/.MainActivity"); time.sleep(.8)
        for x,y in [(470,180),(600,190),(95,423+54*(number-1))]:
            assert re.search(r"mResumedActivity:.*com\.amazon\.sdktestclient/",adb("shell","dumpsys","activity","activities").stdout), "Only official App Tester UI"
            adb("shell","input","tap",str(x),str(y)); time.sleep(.4)
    def invoke(method,label):
        result=adb("shell","am","instrument","-w","-r","-e","class","com.shiftrovia.app.SandboxBillingTest#"+method,
            "-e","billingPhase","restore-active",package+".test/androidx.test.runner.AndroidJUnitRunner",check=False)
        (output/(label+".txt")).write_text(result.stdout+result.stderr)
        return native_run_passed(result.stdout,1)
    try:
        user(3 if pagination else 1)
        if not invoke("sdkFailureAndRevocationScenario","baseline"):return False
        if pagination:
            passed=invoke("realPaginationScenario","pagination")
            adb("pull",f"/sdcard/Android/data/{package}/files/billing-evidence/sdk-flow.json",str(output/"pagination.json"),check=False)
            print("Real App Tester pagination: "+("PASS" if passed else "FAIL"),flush=True)
            if not passed:print((output/"pagination.txt").read_text()[-4000:],flush=True)
            return passed
        user(1)
        for leaf in ("race-state.txt","race-command.txt"):
            adb("shell","rm","-f",f"/sdcard/Android/data/{package}/files/billing-evidence/{leaf}")
        with (output/"out-of-order.txt").open('w') as log:
            child=subprocess.Popen([str(adb.binary),"shell","am","instrument","-w","-r","-e","class",
                "com.shiftrovia.app.SandboxBillingTest#outOfOrderUpdatesScenario",package+".test/androidx.test.runner.AndroidJUnitRunner"],stdout=log,stderr=log)
            try:
                deadline=time.monotonic()+70
                while time.monotonic()<deadline:
                    state=adb("shell","cat",f"/sdcard/Android/data/{package}/files/billing-evidence/race-state.txt",check=False).stdout.strip()
                    if state=="old-active-held":break
                    if child.poll() is not None:raise RuntimeError("Native run ended before first callback was held")
                    time.sleep(.15)
                else:raise TimeoutError("callback hold")
                user(2)
                command=output/"command.txt"; command.write_text("changed")
                adb("push",str(command),f"/sdcard/Android/data/{package}/files/billing-evidence/race-command.txt")
                child.wait(timeout=100)
            finally:
                if child.poll() is None:child.terminate();child.wait(timeout=10)
        adb("pull",f"/sdcard/Android/data/{package}/files/billing-evidence/sdk-flow.json",str(output/"out-of-order.json"),check=False)
        passed=native_run_passed((output/"out-of-order.txt").read_text(),1)
        print("Unchanged real SDK callbacks reordered: "+("PASS" if passed else "FAIL"),flush=True)
        if not passed:print((output/"out-of-order.txt").read_text()[-3500:],flush=True)
        return passed
    finally:user(1)
