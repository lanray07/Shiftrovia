#!/bin/bash
set -euo pipefail
status=0
for family in iPhone iPad; do
  id=$(xcrun simctl list devices available -j | python3 -c 'import json,sys;print(next(d["udid"] for k,v in json.load(sys.stdin)["devices"].items() if "iOS" in k for d in v if d["name"].startswith(sys.argv[1])))' "$family")
  xcrun simctl boot "$id" || true
  xcrun simctl bootstatus "$id" -b
  xcodebuild -scheme Shiftrovia -destination "platform=iOS Simulator,id=$id" -derivedDataPath build -resultBundlePath "$family.xcresult" -parallel-testing-enabled NO test 2>&1 | tee "$family.log" || status=1
  xcrun simctl install "$id" build/Build/Products/Debug-iphonesimulator/Shiftrovia.app
  bash Scripts/capture.sh "$id" en-GB || status=1
  xcrun simctl shutdown "$id" || true
done
exit "$status"
