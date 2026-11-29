"""Real App Tester page failures and explicit retry/process-restart checks on Fire."""
import json
import re
import subprocess
import time
from measure_provider_network import native_run_passed


def run(adb, local, package, only=None, boot=False, metadata=None, cold=None, retry=None, startup=None):
    boot_profile=boot or cold is not None or only in ('initial-loss','device-reboot')
    output=local/('startup-flows' if startup else 'retry-flows' if retry else 'cold-flows' if cold else 'metadata-flows' if metadata else 'boot-flows' if boot_profile else 'recovery-flows');output.mkdir(exist_ok=True)
    tester='com.amazon.sdktestclient'
    results=[];audit=[];child=None;touched=False
    def note(event):
        audit.append({'event':event,'monotonic':time.monotonic()})
        (output/'host-order.json').write_text(json.dumps(audit,indent=2))
    def tap(x,y):
        resumed=adb('shell','dumpsys','activity','activities').stdout
        assert re.search(r'mResumedActivity:.*com\.amazon\.sdktestclient/',resumed),'Only official App Tester UI'
        focus=next(line for line in adb('shell','dumpsys','window','windows').stdout.splitlines() if 'mCurrentFocus=' in line)
        assert tester in focus or 'PopupWindow' in focus,'App Tester must own focus'
        assert not re.search(r'mIsShowing=true',adb('shell','dumpsys','window','policy').stdout),'Never tap through a lock screen'
        adb('shell','input','tap',str(x),str(y));time.sleep(.4)
    def menu():
        adb('shell','am','force-stop',tester)
        adb('shell','am','start','-n',tester+'/.MainActivity');time.sleep(.8)
        assert '1200x1920' in adb('shell','wm','size').stdout
        assert 'SurfaceOrientation: 3' in adb('shell','dumpsys','input').stdout
        tap(470,180)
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
        destination=output/(label+'.json')
        destination.unlink(missing_ok=True)
        result=adb('pull',f'/sdcard/Android/data/{package}/files/billing-evidence/sdk-flow.json',str(destination),check=False)
        return result.returncode==0 and destination.is_file()
    def invoke(method,label,extra=(),controlled=False):
        nonlocal child
        sdk_pid=None
        (output/(label+'-sdk-summary.json')).unlink(missing_ok=True)
        (output/(label+'-sdk-private.log')).unlink(missing_ok=True)
        for leaf in ('recovery-state.txt','recovery-command.txt','sdk-flow.json'):
            adb('shell','rm','-f',f'/sdcard/Android/data/{package}/files/billing-evidence/{leaf}')
        args=['shell','am','instrument','-w','-r','-e','class','com.shiftrovia.app.SandboxBillingTest#'+method,*extra,package+'.test/androidx.test.runner.AndroidJUnitRunner']
        with (output/(label+'.txt')).open('w') as log:
            child=subprocess.Popen([str(adb.binary),*args],stdout=log,stderr=log)
            try:
                if cold:
                    time.sleep(.8)
                    candidate=adb('shell','pidof',package,check=False).stdout.strip()
                    if candidate.isdigit():sdk_pid=candidate
                if controlled:
                    wait('first successful page held',lambda:state()=='configure-failed')
                    configure('FAILED');command('failed')
                    wait('native failed page and error retained',lambda:state()=='configure-default')
                    configure('Default');command('default')
                child.wait(timeout=300 if retry or (cold and cold.startswith('retry-')) else 240 if cold else 150)
            except (RuntimeError,TimeoutError,subprocess.TimeoutExpired) as error:
                note('controller-stopped: '+str(error))
            finally:
                if child.poll() is None:child.terminate();child.wait(timeout=10)
                child=None
        if sdk_pid:
            # Raw SDK diagnostics stay ignored/local: they can contain fictional receipt identifiers.
            diagnostic=adb('logcat','-d','-v','brief','--pid='+sdk_pid,check=False)
            (output/(label+'-sdk-private.log')).write_text(diagnostic.stdout)
            kinds=sorted(set(re.findall(r'(?:[A-Za-z_]\w*\.)*[A-Z]\w*(?:Exception|Error)\b',diagnostic.stdout)))
            (output/(label+'-sdk-summary.json')).write_text(json.dumps({'exceptionClasses':kinds,'rawLogExported':False},indent=2))
        text=(output/(label+'.txt')).read_text()
        captured=pull(label)
        passed=native_run_passed(text,1) and captured
        results.append({'scenario':label,'passed':passed,'freshEvidenceCaptured':captured,'sdkLogStoredLocally':sdk_pid is not None})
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
    def device_reboot():
        nonlocal child
        # A pre-resume USB/boot failure must not inherit a previous run's successful artifacts.
        (output/'device-boot.json').unlink(missing_ok=True)
        for stale in output.glob('device-reboot-resumed*'):
            if stale.is_file():stale.unlink()
        def device_hash(path,private=False):
            args=['shell',*(['run-as',package] if private else []),'sha256sum',path]
            digest=adb(*args).stdout.split()[0]
            assert re.fullmatch('[0-9a-f]{64}',digest)
            return digest
        label='device-reboot-interrupted'
        adb('shell','rm','-f',f'/sdcard/Android/data/{package}/files/billing-evidence/recovery-state.txt')
        args=['shell','am','instrument','-w','-r','-e','class','com.shiftrovia.app.SandboxBillingTest#interruptedRestoreScenario','-e','restoreInterruption','pause-reboot',package+'.test/androidx.test.runner.AndroidJUnitRunner']
        before_boot=adb('shell','cat','/proc/sys/kernel/random/boot_id').stdout.strip();assert before_boot
        with (output/(label+'.txt')).open('w') as log:
            child=subprocess.Popen([str(adb.binary),*args],stdout=log,stderr=log)
            try:
                wait('signed cache and actual continuation before device reboot',lambda:state()=='device-reboot-ready')
                pull(label)
                stages=json.loads((output/(label+'.json')).read_text())['stages']
                assert 'signed-cache-flushed-before-device-reboot' in stages
                assert 'real-continuation-held-before-device-reboot' in stages
                cache=device_hash('shared_prefs/verified_entitlements.xml',True)
                fixture=device_hash('/sdcard/amazon.sdktester.json')
                note('signed-cache-flushed-and-real-continuation-held-before-reboot')
                print('Rebooting the Fire with an actual restore continuation held',flush=True)
                adb('reboot')
                try:child.wait(timeout=20)
                except subprocess.TimeoutExpired:child.terminate();child.wait(timeout=10)
            finally:
                if child.poll() is None:child.terminate();child.wait(timeout=10)
                child=None
        # Poll bounded reads rather than an uninterruptible wait-for-device command.
        deadline=time.monotonic()+900;action=output/'boot-action-required.json'
        action.unlink(missing_ok=True)
        while time.monotonic()<deadline:
            status_result=adb('get-state',check=False)
            status=status_result.stdout.strip()
            if status=='device' and adb('shell','getprop','sys.boot_completed',check=False).stdout.strip()=='1':break
            if 'unauthorized' in (status+' '+status_result.stderr).lower() and not action.exists():
                action.write_text(json.dumps({'action':'approve-usb-debugging'}))
                print('Fire requires its USB debugging approval after reboot',flush=True)
            time.sleep(2)
        else:raise TimeoutError('authorized Fire boot completion')
        after_boot=adb('shell','cat','/proc/sys/kernel/random/boot_id').stdout.strip()
        assert after_boot and after_boot!=before_boot,'A real device reboot is required'
        note('new-kernel-boot-and-boot-completed-confirmed')
        adb('shell','setprop','debug.amazon.sandboxmode','debug')
        maps=adb('reverse','--list').stdout.strip()
        if not maps:adb('reverse','--no-rebind','tcp:8443','tcp:8443')
        else:assert len(maps.splitlines())==1 and maps.split()[-2:]==['tcp:8443','tcp:8443'],'Unexpected reverse mapping after reboot'
        assert adb('shell','getprop','debug.amazon.sandboxmode').stdout.strip()=='debug'
        adb('shell','input','keyevent','KEYCODE_WAKEUP')
        adb('shell','wm','dismiss-keyguard',check=False)
        deadline=time.monotonic()+300
        while re.search(r'mIsShowing=true',adb('shell','dumpsys','window','policy').stdout):
            if not action.exists():
                action.write_text(json.dumps({'action':'unlock-fire'}))
                print('Unlock the Fire to continue the post-reboot restore test',flush=True)
            if time.monotonic()>deadline:raise TimeoutError('Fire unlock after reboot')
            time.sleep(2)
        action.unlink(missing_ok=True)
        assert device_hash('shared_prefs/verified_entitlements.xml',True)==cache,'Signed cache changed across reboot'
        assert device_hash('/sdcard/amazon.sdktester.json')==fixture,'Local tester fixture changed across reboot'
        user(3)
        (output/'device-boot.json').write_text(json.dumps({'actualKernelBootChanged':True,'bootCompleted':True,'signedCacheBytesPreserved':True,'testerFixtureBytesPreserved':True,'sandboxRoutingReestablished':True,'localVerifierReverseReestablished':True,'rawBootOrReceiptIdsExported':False},indent=2))
        print('Fire boot complete; persisted cache and local test routing verified',flush=True)
        extra=('-e','restoreInterruption','reboot-resume')
        if cold=='normal' or (cold and cold.startswith('retry-')):
            loss='none' if cold=='normal' else cold.removeprefix('retry-')
            return invoke('callbackRetryScenario','device-reboot-resumed',('-e','callbackLoss',loss,'-e','coldRequired','true'))
        if cold:extra+=('-e','coldDelayPage',str({'normal':-1,'late-first':0,'late-continuation':1}[cold]))
        return invoke('interruptedRestoreScenario','device-reboot-resumed',extra)
    try:
        user(3)
        if not invoke('sdkFailureAndRevocationScenario','baseline',('-e','billingPhase','restore-active')):return False
        if not invoke('realPaginationScenario','pagination-fixture-preflight'):return False
        if startup:return invoke('startupReadinessScenario',startup,('-e','startupLoss',startup))
        if retry:return invoke('callbackRetryScenario',retry,('-e','callbackLoss',retry))
        if metadata:
            for case in ('product','user','both','uncached-both','overlap'):
                if metadata not in ('all',case):continue
                if not invoke('metadataCallbackLossScenario',case,('-e','metadataLoss',case)):return False
            return True
        cases=[('device-reboot',0)] if cold else [('initial-loss',0),('device-reboot',0)] if boot_profile else [('fail-second',1),('fail-final',2),('missing-page',1),('process-restart',1)]
        for case,index in cases:
            if only and only!=case:continue
            if case=='device-reboot':
                if not device_reboot():return False
            elif case=='process-restart':
                if not interrupted():return False
            else:
                extra=('-e','pageFault','timeout' if case in ('missing-page','initial-loss') else 'failed','-e','faultIndex',str(index))
                if not invoke('pageRecoveryScenario',case,extra,case.startswith('fail')):return False
        return True
    finally:
        if touched:configure('Default')
        user(1)
        (output/'tester-restored.json').write_text(json.dumps({'fictionalUserRestored':1,'updatesResponseSetting':'Default' if touched else 'untouched'}))
