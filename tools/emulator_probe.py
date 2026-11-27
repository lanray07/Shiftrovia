"""Reproduce native startup failure and assert actual Android readiness, never just process survival."""
import argparse, json, os, subprocess, time
from pathlib import Path
p = argparse.ArgumentParser()
p.add_argument('--emulator', required=True); p.add_argument('--sdk', required=True)
p.add_argument('--avd', default='Shiftrovia_QA_API30'); p.add_argument('--port', default='5584')
p.add_argument('--seconds', type=int, default=45); p.add_argument('--log', default='emulator-probe.log')
a = p.parse_args()
env = dict(os.environ, ANDROID_HOME=a.sdk, ANDROID_SDK_ROOT=a.sdk)
cmd = [a.emulator, '-avd', a.avd, '-no-window', '-no-audio', '-no-boot-anim', '-no-snapshot', '-accel', 'off', '-gpu', 'off', '-port', a.port, '-cores', '1', '-memory', '1536']
adb = str(Path(a.sdk)/'platform-tools/adb.exe')
with open(a.log, 'w', encoding='utf-8') as log:
    proc = subprocess.Popen(cmd, stdout=log, stderr=subprocess.STDOUT, env=env)
    deadline = time.monotonic() + a.seconds
    while time.monotonic() < deadline:
        state = subprocess.run([adb, '-s', 'emulator-'+a.port, 'shell', 'getprop', 'sys.boot_completed'], capture_output=True, text=True, timeout=8)
        if state.returncode == 0 and state.stdout.strip() == '1':
            print(json.dumps({'status':'PASS','boot_completed':True,'pid':proc.pid,'serial':'emulator-'+a.port}), flush=True)
            raise SystemExit(0)
        if proc.poll() is not None:
            print(json.dumps({'status':'FAIL','reason':'native_exit_before_boot','exit_code':proc.returncode,'log':a.log}), flush=True)
            raise SystemExit(1)
        time.sleep(2)
    print(json.dumps({'status':'FAIL','reason':'boot_not_ready_within_window','pid':proc.pid,'log':a.log}), flush=True)
    raise SystemExit(2)
