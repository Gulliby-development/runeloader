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
# A failed download (the emulator's network drops now and then) opens a message over the app.
dismiss() { if find_text "Got it" >/dev/null; then tap "Got it" 1 2; fi; }
# The list is read and the update check is over.
library_ready() {
  wait_text "Questie" 60
  for _ in $(seq 40); do find_text ".*checking for updates.*" >/dev/null || break; sleep 1; done
  sleep 6
}
start() { adb shell am start -W -n "$pkg/.MainActivity" >/dev/null; sleep 4; }

for s in window_animation_scale transition_animation_scale animator_duration_scale; do
  adb shell settings put global "$s" 0
done
# No "Viewing full screen" hint over the app.
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell "mkdir -p '$addons'"
adb install -r "$apk" >/dev/null
adb shell appops set "$pkg" MANAGE_EXTERNAL_STORAGE allow
adb shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS 2>/dev/null || true
adb shell cmd window user-rotation lock 0 >/dev/null
adb shell wm density 320 >/dev/null
# A wide display is landscape by itself; the rotation of an emulator without a window is not reliable.
adb shell wm size 1920x1080 >/dev/null
start

key KEYCODE_BUTTON_R1
wait_text "Install" 60
sleep 6
shot browse
tap Categories
sleep 2
shot categories
tap Popular

# One addon's page, then a few installs one after the other for the queue.
tap "Questie"
sleep 8
shot details
key KEYCODE_BACK
install_visible() {
  for n in 1 2 3 4; do find_text Install "$n" || true; done | while read -r x y; do
    adb shell input tap "$x" "$y" </dev/null
  done
}
install_visible
adb shell input swipe 1000 900 1000 250 300
sleep 1
install_visible
key KEYCODE_BUTTON_L1
shot queue
if tap "Open the queue" 1 3; then shot queue-sheet; key KEYCODE_BACK; fi
dismiss
for _ in $(seq 60); do find_text ".*(Installing|Downloading|Waiting|Queue).*|Open the queue" >/dev/null || break; dismiss; sleep 2; done
dismiss
sleep 6

# Two installed addons step back a version, so the check has updates to show.
adb pull "$game/_forever_/Interface/wow-addons.json" "$out/state.json" >/dev/null
adb shell am force-stop "$pkg"
python3 - "$out/state.json" <<'PY'
import json, re, sys
data = json.load(open(sys.argv[1]))
left = 2
def older(v): return re.sub(r"\d+$", lambda m: str(max(0, int(m[0]) - 1)), v)
def walk(o):
    global left
    if isinstance(o, list): [walk(x) for x in o]
    elif isinstance(o, dict):
        v = o.get("version")
        if isinstance(v, str) and left and re.search(r"[1-9]\d*$", v) and "+" not in v:
            left -= 1
            for k, x in o.items():
                if isinstance(x, str) and k != "url" and x == v: o[k] = older(v)
        else: [walk(x) for x in o.values()]
walk(data)
json.dump(data, open(sys.argv[1], "w"))
PY
adb push "$out/state.json" "$game/_forever_/Interface/wow-addons.json" >/dev/null
start
library_ready
shot library

# Upright, as on a phone.
adb shell am force-stop "$pkg"
adb shell wm size 1080x2220 >/dev/null
start
library_ready
shot library-portrait
key KEYCODE_BUTTON_R1
wait_text Install 60
sleep 6
shot browse-portrait
key KEYCODE_BUTTON_R1
sleep 1
for _ in 1 2 3 4 5; do
  find_text "Auto-update" >/dev/null && break
  adb shell input swipe 540 1500 540 900 500; sleep 1
done
shot settings-portrait
adb shell wm size reset
adb shell wm density reset
