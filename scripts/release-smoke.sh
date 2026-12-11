#!/usr/bin/env bash
# Builds the shrunk release APK, installs it on the running emulator, plays a song through the
# screen and checks that the app stays alive. Shrinking can break code reached only by reflection.
set -euo pipefail
ui=$(mktemp -d)

./gradlew :app:assembleRelease --stacktrace
apk=$(ls app/build/outputs/apk/release/*.apk | head -1)
adb uninstall com.amusic.app >/dev/null 2>&1 || true
adb install -g "$apk"

# A three second tone, named so it can be found on the screen.
python3 - "$ui/smoke_tone.wav" <<'PY'
import math, struct, sys, wave
with wave.open(sys.argv[1], "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(22050)
    w.writeframes(b"".join(struct.pack("<h", int(8000 * math.sin(i * 0.125))) for i in range(22050 * 3)))
PY
adb shell mkdir -p /sdcard/Music
adb push "$ui/smoke_tone.wav" /sdcard/Music/smoke_tone.wav
adb shell content call --uri content://media --method scan_file --arg /sdcard/Music/smoke_tone.wav >/dev/null 2>&1 || true
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Music/smoke_tone.wav >/dev/null 2>&1 || true
sleep 3

fail() {
  echo "$1"
  adb logcat -d -t 400 '*:W'
  exit 1
}

# Taps the first thing on screen whose text or description contains $1.
tap() {
  for _ in $(seq 1 15); do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb pull /sdcard/ui.xml "$ui/ui.xml" >/dev/null 2>&1 || true
    point=$(python3 - "$ui/ui.xml" "$1" <<'PY'
import re, sys
import xml.etree.ElementTree as ET
try:
    nodes = ET.parse(sys.argv[1]).iter("node")
except Exception:
    sys.exit()
for n in nodes:
    if sys.argv[2] in (n.get("text") or "") or sys.argv[2] in (n.get("content-desc") or ""):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
    if [ -n "$point" ]; then adb shell input tap $point; return 0; fi
    sleep 2
  done
  cat "$ui/ui.xml" || true
  fail "Could not find '$1' on the screen"
}

adb logcat -c
adb shell monkey -p com.amusic.app -c android.intent.category.LAUNCHER 1 >/dev/null
sleep 8
tap "Library"
sleep 3
tap "smoke_tone"
sleep 12
adb shell pidof com.amusic.app >/dev/null || fail "The release app stopped after play"
if adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: Process: com.amusic.app"; then
  fail "The release app crashed"
fi
adb exec-out screencap -p > "$ui/after.png" || true
echo "Release app played a song and kept running"
