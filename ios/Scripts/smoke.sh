#!/bin/bash
set -euo pipefail
status=0
for family in iPhone iPad; do
  id=$(python3 Scripts/device.py "$family")
  xcrun simctl boot "$id" || true
  xcrun simctl bootstatus "$id" -b
  xcodebuild -scheme Shiftrovia -destination "platform=iOS Simulator,id=$id" -derivedDataPath build -resultBundlePath "$family.xcresult" -parallel-testing-enabled NO test 2>&1 | tee "$family.log" || status=1
  xcrun simctl install "$id" build/Build/Products/Debug-iphonesimulator/Shiftrovia.app
  bash Scripts/capture.sh "$id" en-GB || status=1
  xcrun simctl shutdown "$id" || true
done
exit "$status"
