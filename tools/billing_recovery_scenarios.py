"""Real App Tester page failures and explicit retry/process-restart checks on Fire."""
import json
import re
import subprocess
import time
from measure_provider_network import native_run_passed


def run(adb, local, package, only=None):
    output=local/'recovery-flows';output.mkdir(exist_ok=True)
    tester='com.amazon.sdktestclient'
    results=[];audit=[];child=None;touched=False
    def note(event):
        audit.append({'event':event,'monotonic':time.monotonic()})
        (output/'host-order.json').write_text(json.dumps(audit,indent=2))
    def tap(x,y):
        resumed=adb('shell','dumpsys','activity','activities').stdout
        assert re.search(r'mResumedActivity:.*com\.amazon\.sdktestclient/',resumed),'Only official App Tester UI'
        adb('shell','input','tap',str(x),str(y));time.sleep(.4)
    def menu():
        assert '1200x1920' in adb('shell','wm','size').stdout
        assert 'SurfaceOrientation: 3' in adb('shell','dumpsys','input').stdout
        adb('shell','am','force-stop',tester)
        adb('shell','am','start','-n',tester+'/.MainActivity');time.sleep(.8);tap(470,180)
    def user(number):
        assert number in (1,3)
        menu();tap(600,190);tap(95,423+54*(number-1));note('fictional-user-'+str(number))
    def configure(value):
        nonlocal touched
        assert value in ('FAILED','Default')
        menu();tap(600,420);tap(1785,616)
        tap(1750,616-32+36+72*(2 if value=='FAILED' else 0))
        touched=True;note('purchase-updates-setting-'+value)
    def state():
        return adb('shell','cat',f'/sdcard/Android/data/{package}/files/billing-evidence/recovery-state.txt',check=False).stdout.strip()
    def command(value):
        p=output/'command.txt';p.write_text(value)
        adb('push',str(p),f'/sdcard/Android/data/{package}/files/billing-evidence/recovery-command.txt')
    def wait(label,condition,seconds=75):
        deadline=time.monotonic()+seconds
        while time.monotonic()<deadline:
            if condition():return
            if child is not None and child.poll() is not None:raise RuntimeError('Native run ended before '+label)
            time.sleep(.15)
        raise TimeoutError(label)
    def pull(label):
        adb('pull',f'/sdcard/Android/data/{package}/files/billing-evidence/sdk-flow.json',str(output/(label+'.json')),check=False)
    def invoke(method,label,extra=(),controlled=False):
        nonlocal child
        for leaf in ('recovery-state.txt','recovery-command.txt'):
            adb('shell','rm','-f',f'/sdcard/Android/data/{package}/files/billing-evidence/{leaf}')
        args=['shell','am','instrument','-w','-r','-e','class','com.shiftrovia.app.SandboxBillingTest#'+method,*extra,package+'.test/androidx.test.runner.AndroidJUnitRunner']
        with (output/(label+'.txt')).open('w') as log:
            child=subprocess.Popen([str(adb.binary),*args],stdout=log,stderr=log)
            try:
                if controlled:
                    wait('first successful page held',lambda:state()=='configure-failed')
                    configure('FAILED');command('failed')
                    wait('native failed page and error retained',lambda:state()=='configure-default')
                    configure('Default');command('default')
                child.wait(timeout=150)
            except (RuntimeError,TimeoutError,subprocess.TimeoutExpired) as error:
                note('controller-stopped: '+str(error))
            finally:
                if child.poll() is None:child.terminate();child.wait(timeout=10)
                child=None
        text=(output/(label+'.txt')).read_text()
        pull(label)
        passed=native_run_passed(text,1)
        results.append({'scenario':label,'passed':passed})
        (output/'results.json').write_text(json.dumps(results,indent=2))
        print(label+(': PASS' if passed else ': FAIL'),flush=True)
        if not passed:print(text[-3500:],flush=True)
        return passed
    def interrupted():
        nonlocal child
        label='process-interrupted'
        adb('shell','rm','-f',f'/sdcard/Android/data/{package}/files/billing-evidence/recovery-state.txt')
        args=['shell','am','instrument','-w','-r','-e','class','com.shiftrovia.app.SandboxBillingTest#interruptedRestoreScenario','-e','restoreInterruption','pause',package+'.test/androidx.test.runner.AndroidJUnitRunner']
        with (output/(label+'.txt')).open('w') as log:
            child=subprocess.Popen([str(adb.binary),*args],stdout=log,stderr=log)
            try:
                wait('real continuation before force-stop',lambda:state()=='process-stop-ready')
                pull(label)
                assert 'real-continuation-held-before-process-stop' in json.loads((output/(label+'.json')).read_text())['stages']
                pid=adb('shell','pidof',package).stdout.strip();assert pid
                note('real-continuation-held-before-isolated-process-stop')
                adb('shell','am','force-stop',package)
                assert not adb('shell','pidof',package,check=False).stdout.strip()
                note('isolated-process-confirmed-stopped')
                child.wait(timeout=15)
            finally:
                if child.poll() is None:child.terminate();child.wait(timeout=10)
                child=None
        passed=invoke('interruptedRestoreScenario','process-restarted',('-e','restoreInterruption','resume'))
        if passed:note('new-process-explicit-reset-restore-passed')
        return passed
    try:
        user(3)
        if not invoke('sdkFailureAndRevocationScenario','baseline',('-e','billingPhase','restore-active')):return False
        if not invoke('realPaginationScenario','pagination-fixture-preflight'):return False
        for case,index in [('fail-second',1),('fail-final',2),('missing-page',1),('process-restart',1)]:
            if only and only!=case:continue
            if case=='process-restart':
                if not interrupted():return False
            else:
                extra=('-e','pageFault','timeout' if case=='missing-page' else 'failed','-e','faultIndex',str(index))
                if not invoke('pageRecoveryScenario',case,extra,case.startswith('fail')):return False
        return True
    finally:
        if touched:configure('Default')
        user(1)
        (output/'tester-restored.json').write_text(json.dumps({'fictionalUserRestored':1,'updatesResponseSetting':'Default' if touched else 'untouched'}))
