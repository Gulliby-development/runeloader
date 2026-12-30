#!/usr/bin/env bash
# Takes the Android screenshots of README.md on a connected emulator: installs real addons
# from the live index into a sample game folder, then captures each screen.
# Usage: scripts/readme-shots.sh <debug apk> [out dir]   (default out: docs/images/android)
# Only for an emulator: it writes a sample game folder to its storage. The README shots workflow runs it.
set -euo pipefail

apk="${1:?Usage: scripts/readme-shots.sh <debug apk> [out dir]}"
out="${2:-docs/images/android}"
pkg=app.wowforever.addons
game="/sdcard/World of Warcraft"
addons="$game/_forever_/Interface/AddOns"

[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1 ] || { echo "Not an emulator" >&2; exit 1; }
mkdir -p "$out"

dump() { adb exec-out uiautomator dump /dev/tty 2>/dev/null || true; }

# Centre of the n-th element (from 1) whose text or description matches the regular expression.
find_text() {
  dump | python3 -c '
import re, sys, html
want, n = re.compile(sys.argv[1]), int(sys.argv[2])
hits = []
for tag in re.findall(r"<node [^>]*>", sys.stdin.read()):
    a = dict(re.findall(r"([\w-]+)=\"([^\"]*)\"", tag))
    if any(want.fullmatch(html.unescape(a.get(k, ""))) for k in ("text", "content-desc")):
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", a["bounds"]))
        if x2 > x1 and y2 > y1: hits.append(((x1 + x2) // 2, (y1 + y2) // 2))
if len(hits) < n: sys.exit(1)
print(*hits[n - 1])' "$1" "${2:-1}"
}

wait_text() {
  for _ in $(seq "${2:-20}"); do find_text "$1" >/dev/null && return 0; sleep 1; done
  echo "Not on the screen: $1" >&2; dump | grep -o 'text="[^"]\+"' | head -40 >&2; shot "missing"; return 1
}

tap() {
  local at
  wait_text "$1" "${3:-20}"
  at=$(find_text "$1" "${2:-1}")
  # shellcheck disable=SC2086
  adb shell input tap $at
  sleep 1
}

key() { adb shell input keyevent "$1"; sleep 1; }
shot() { adb exec-out screencap -p >"$out/$1.png"; echo "  $out/$1.png"; }
start() { adb shell am start -W -n "$pkg/.MainActivity" >/dev/null; sleep 4; }

for s in window_animation_scale transition_animation_scale animator_duration_scale; do
  adb shell settings put global "$s" 0
done
adb shell "mkdir -p '$addons'"
adb install -r "$apk" >/dev/null
adb shell appops set "$pkg" MANAGE_EXTERNAL_STORAGE allow
adb shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS 2>/dev/null || true
adb shell cmd window user-rotation lock 1 >/dev/null
adb shell wm size 1080x1920 >/dev/null
adb shell wm density 320 >/dev/null
start

key KEYCODE_BUTTON_R1
wait_text "Install" 60
sleep 5
shot browse
tap Categories
sleep 2
shot categories
tap Popular

# The queue: a package and a few popular addons, one after the other.
for _ in 1 2 3; do tap Install; done
key KEYCODE_BUTTON_L1
sleep 1
shot queue
for _ in $(seq 90); do find_text ".*(Installing|Downloading|Waiting).*" >/dev/null || break; sleep 2; done
sleep 4
shot library
dump >"$out/library.xml"
