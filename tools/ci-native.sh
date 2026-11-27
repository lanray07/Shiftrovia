#!/usr/bin/env bash
set -euo pipefail
collect() {
  adb pull /sdcard/Android/data/com.shiftrovia.app/files/qa native-captures || true
  adb logcat -d -t 500 > native-logcat.txt || true
}
trap collect EXIT
adb shell wm size 1920x1200
adb shell wm density 240
./gradlew :app:connectedDebugAndroidTest --console=plain
