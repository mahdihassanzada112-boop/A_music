#!/usr/bin/env bash
# Builds the shrunk release APK, installs it on the running emulator and checks that the app
# starts and stays alive. Shrinking can break code that is only reached by reflection.
set -euo pipefail

./gradlew :app:assembleRelease --stacktrace
apk=$(ls app/build/outputs/apk/release/*.apk | head -1)
adb uninstall com.amusic.app >/dev/null 2>&1 || true
adb uninstall com.amusic.app.test >/dev/null 2>&1 || true
adb install -g "$apk"
adb logcat -c
adb shell monkey -p com.amusic.app -c android.intent.category.LAUNCHER 1 >/dev/null
sleep 20
if ! adb shell pidof com.amusic.app >/dev/null; then
  echo "The release app is not running"
  adb logcat -d -t 300 '*:W'
  exit 1
fi
if adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: Process: com.amusic.app"; then
  adb logcat -d -t 300 '*:W'
  exit 1
fi
echo "Release app started and kept running"
