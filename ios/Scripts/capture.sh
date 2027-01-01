#!/bin/bash
# Use a dedicated simulator with the debug app already installed.
set -euo pipefail
id="${1:?dedicated simulator UDID required}"
locale="${2:-en-GB}"
out="captures/$id/$locale"
mkdir -p "$out"
# Keep status indicators consistent across all language sets on the dedicated simulator.
xcrun simctl status_bar "$id" override --time "9:41" --batteryState charged --batteryLevel 100 --wifiBars 3
trap 'xcrun simctl status_bar "$id" clear' EXIT
dir="$(xcrun simctl get_app_container "$id" com.Shiftrovia.app data)/Documents"
mkdir -p "$dir"
printf 'idle' > "$dir/capture-request"
: > "$dir/capture-ready"
xcrun simctl launch --terminate-running-process "$id" com.Shiftrovia.app -fictionalPayroll -capture batch -AppleLanguages "($locale)" -AppleLocale "${locale//-/_}" -language "$locale"
for screen in home calendar earnings overtime payslips comparison upcoming voice; do
    printf '%s' "$screen" > "$dir/capture-request"
    for ((attempt=0; attempt<100; attempt++)); do
        [[ "$(cat "$dir/capture-ready")" == "$screen" ]] && break
        sleep 0.5
    done
    [[ "$(cat "$dir/capture-ready")" == "$screen" ]] || { echo "Missing screen $screen"; exit 1; }
    sleep 1
    xcrun simctl io "$id" screenshot "$out/$screen.png"
done
python3 - "$out" "$locale" "$id" <<'PY'
import json,sys,struct,hashlib,subprocess
from pathlib import Path
folder=Path(sys.argv[1])
devices=json.loads(subprocess.check_output(['xcrun','simctl','list','devices','-j']))['devices']
runtime,model=next((r,d['name']) for r,ds in devices.items() for d in ds if d['udid']==sys.argv[3])
manifest=[]
for p in folder.glob('*.png'):
    data=p.read_bytes()
    width,height=struct.unpack('>II',data[16:24])
    manifest.append(dict(name=p.name,width=width,height=height,locale=sys.argv[2],model=model,runtime=runtime,revision=subprocess.check_output(['git','rev-parse','HEAD']).decode().strip(),sha256=hashlib.sha256(data).hexdigest(),review='NOT TESTED'))
assert len(manifest)==8 and len(set(m['sha256'] for m in manifest))==8
(folder/'manifest.json').write_text(json.dumps(manifest,indent=2))
PY
