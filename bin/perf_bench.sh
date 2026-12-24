#!/usr/bin/env bash
# perf_bench.sh — cold start + scroll numbers of one APK on an emulator, to compare two builds (b4 ⬄ aftr)
#
# Why:  "feels faster" is no number. R8, th baseline profile, a startup change: each is judged by th same walk on th
#       same emulator, median of N cold starts. Th numbers of adr D-113 came out of this script.
# What: installs th APK (wipes th app on th emulator), then measures in 2 compile states:
#         verify        = a fresh sideload, nothing compiled yet
#         speed-profile = after Android compiled th baseline profile (wh a fon reaches after install + idle)
#       per state: cold start ➡ Today · cold start ➡ reader via book link (1st frame + "content on screen" =
#       reportFullyDrawn) · janky frames while flinging Today · while turning 14 reader pages
#       ⚠️ relative numbers only: desktop CPU + software GPU, host load moves them by ±100 ms ➡ run th two APKs
#       back to back on a quiet box (`uptime` load < 2), never compare against a number from another day
#
# Examples:
#   bin/perf_bench.sh --run                                        # th release APK in android/app/build/outputs
#   bin/perf_bench.sh --run --apk /tmp/before.apk --label before   # then th same w/ after.apk, back to back
#   bin/perf_bench.sh --run --runs 5 --serial emulator-5556
#
# Needs: a running emulator, 1080 × 2400 (th swipes are positions) · never a real fon (it wipes th app)
#        create + start one ➡ README § "Emulator: speed numbers and the baseline profile"
set -uo pipefail
VERSION=1.0
ROOT=$(cd "$(dirname "$0")/.." && pwd)
APK="$ROOT/android/app/build/outputs/apk/release/app-release.apk"
SERIAL=emulator-5554; RUN=0; N=10; LABEL=""
P=de.strix.marxversion
usage() { sed -n '2,20p' "$0" | sed 's/^# \{0,1\}//'; echo
  echo "Flags:"
  echo "  -r, --run            do it (a bare run = this help: th script uninstalls th app on th emulator)"
  echo "  -a, --apk <file>     APK to measure (default: android/app/build/outputs/apk/release/app-release.apk)"
  echo "  -l, --label <txt>    name in th 1st output line (default: th APK's file name)"
  echo "  -n, --runs <N>       cold starts per number, th median counts (default: 10)"
  echo "  -s, --serial <id>    adb serial, emulators only (default: emulator-5554)"
  echo "  -h, --help           this help    -V, --version   version"; }
while [ $# -gt 0 ]; do case "$1" in
  -r|--run) RUN=1 ;; -a|--apk) APK=$2; shift ;; -l|--label) LABEL=$2; shift ;; -n|--runs) N=$2; shift ;;
  -s|--serial) SERIAL=$2; shift ;;
  -h|--help) usage; exit 0 ;; -V|--version) echo "perf_bench.sh $VERSION"; exit 0 ;;
  *) echo "❌ unknown flag: $1 ➡ bin/perf_bench.sh --help" >&2; exit 2 ;; esac; shift; done
[ "$RUN" = 1 ] || { usage; exit 0; }
case "$SERIAL" in emulator-*) ;; *) echo "❌ $SERIAL is no emulator ➡ this uninstalls th app, never on a real fon" >&2; exit 2 ;; esac
case "$N" in ''|*[!0-9]*|0) echo "❌ --runs wants a number ≥ 1, got: $N" >&2; exit 2 ;; esac
[ -f "$APK" ] || { echo "❌ no APK at $APK ➡ cd android && ./gradlew :app:assembleRelease" >&2; exit 1; }
ADB="${ANDROID_HOME:-$HOME/Android/Sdk}/platform-tools/adb"
A() { "$ADB" -s "$SERIAL" "$@"; }
[ "$(A shell getprop sys.boot_completed 2>/dev/null | command tr -d '\r')" = 1 ] || { echo "❌ $SERIAL not up ➡ start th emulator first: README § \"Emulator: speed numbers and the baseline profile\"" >&2; exit 1; }
[ "$(A shell wm size | command tr -d '\r' | awk '{print $NF}')" = 1080x2400 ] || { echo "❌ screen ≠ 1080x2400 ➡ th swipes wd miss (AVD omm35)" >&2; exit 1; }
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT

med() { sort -n | awk '{a[NR]=$1} END{ if (NR==0) {print "-"; exit}; print (NR%2)? a[(NR+1)/2] : int((a[NR/2]+a[NR/2+1])/2) }'; }
minmax() { sort -n | awk 'NR==1{mn=$1} {mx=$1} END{ if (NR==0) print "-"; else print mn"-"mx }'; }
# "Fully drawn de.strix…/.MainActivity: +1s234ms" ➡ 1234
fully() { A logcat -d -s ActivityTaskManager:I | command tr -d '\r' | grep "Fully drawn $P" | tail -1 | sed -E 's/.*\+//' |
  awk '{s=0; if (match($0,/[0-9]+s/)) s=substr($0,RSTART,RLENGTH-1)*1000; if (match($0,/[0-9]+ms/)) s+=substr($0,RSTART,RLENGTH-2); print s}'; }
cold() {   # $@ = am start args ➡ "1st frame M ms (min-max) · content on screen M ms (min-max)"
  : > "$TMP/t"; : > "$TMP/f"
  for _ in $(seq 1 "$N"); do
    A shell am force-stop $P; sleep 1.2; A logcat -c
    A shell am start -W "$@" 2>/dev/null | command tr -d '\r' | awk -F': ' '/TotalTime/{print $2}' | grep -E '^[0-9]+$' >> "$TMP/t"
    sleep 3.5
    fully | grep -E '^[1-9][0-9]*$' >> "$TMP/f"
    printf '.' >&2                                                  # heartbeat: 1 dot per cold start
  done
  echo "1st frame $(med < "$TMP/t") ms ($(minmax < "$TMP/t")) · content on screen $(med < "$TMP/f") ms ($(minmax < "$TMP/f")) · n=$(wc -l < "$TMP/f")"
}
frames() { A shell dumpsys gfxinfo $P | command tr -d '\r' | awk '/Total frames rendered/{t=$4} /Janky frames:/{j=$3" "$4}
  /50th percentile/{a=$3} /90th percentile/{b=$3} /95th percentile/{c=$3} /99th percentile/{d=$3}
  END{print t" frames · janky "j" · p50 "a" · p90 "b" · p95 "c" · p99 "d}'; }
dismiss() { A shell input keyevent 111; sleep .7; A shell input keyevent 111; sleep .7; }   # Esc closes a dialog, never leaves th app
scroll_today() {
  A shell am force-stop $P; sleep 1; A shell am start -W -n $P/.MainActivity >/dev/null; sleep 5; dismiss
  A shell dumpsys gfxinfo $P reset >/dev/null
  for _ in 1 2 3 4 5 6; do A shell input swipe 540 1800 540 700 220; sleep .5; done
  for _ in 1 2 3 4 5 6; do A shell input swipe 540 700 540 1800 220; sleep .5; done
  frames
}
turn_pages() {
  A shell am force-stop $P; sleep 1; A shell am start -W -a android.intent.action.VIEW -d "ohmymarx://b/1,1" $P >/dev/null; sleep 6; dismiss
  A shell dumpsys gfxinfo $P reset >/dev/null
  for _ in $(seq 1 14); do A shell input swipe 900 1300 180 1300 160; sleep .6; done
  frames
}
state() {  # $1 = verify | speed-profile
  A shell cmd package compile -f -m "$1" $P >/dev/null 2>&1
  echo "  [$1] $(A shell dumpsys package dexopt 2>/dev/null | command tr -d '\r' | grep -A3 "\[$P\]" | grep -o 'status=[a-z-]*' | head -1)"
  echo "    cold start ➡ Today        : $(cold -n $P/.MainActivity)"
  echo "    cold start ➡ reader (link): $(cold -a android.intent.action.VIEW -d ohmymarx://b/1,1 $P)"
  echo "    scroll Today (12 flings)  : $(scroll_today)"
  echo "    reader page turns (14)    : $(turn_pages)"
}

echo "== ${LABEL:-$(basename "$APK")} · $(stat -c %s "$APK") B · $SERIAL · $N runs · host load $(cut -d' ' -f1 /proc/loadavg) · $(date '+%F %H:%M')"
A uninstall $P >/dev/null 2>&1
A install -r "$APK" >/dev/null || { echo "❌ install failed ➡ $ADB -s $SERIAL install -r $APK" >&2; exit 1; }
A shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null
A logcat -c -b crash
# warm-up ×2: th 1st run builds th DB + shows th day's dialogs ➡ close them, so th timed runs are plain starts
for _ in 1 2; do A shell am start -W -n $P/.MainActivity >/dev/null; sleep 6; dismiss; dismiss; A shell am force-stop $P; sleep 1; done
state verify
# th baseline profile (if th APK ships one): profileinstaller writes it on request ➡ compile as Android does when idle
A shell am start -W -n $P/.MainActivity >/dev/null; sleep 3
A shell am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE $P/androidx.profileinstaller.ProfileInstallReceiver 2>/dev/null |
  command tr -d '\r' | grep -o 'result=[0-9]*' | sed 's/^/  profileinstaller: /'
sleep 2; A shell am force-stop $P
state speed-profile
C=$(A logcat -d -b crash 2>/dev/null | command tr -d '\r' | grep -c "FATAL EXCEPTION")
echo "  crashes in logcat: $C · host load at th end $(cut -d' ' -f1 /proc/loadavg)"
[ "$C" = 0 ] || { echo "❌ th app crashed during th bench ➡ $ADB -s $SERIAL logcat -d -b crash" >&2; exit 1; }
