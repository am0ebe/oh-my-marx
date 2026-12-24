#!/usr/bin/env bash
# baseline_profile.sh — capture th app's baseline profile on an emulator ➡ android/app/src/main/baseline-prof.txt
#
# Why:  a fresh install runs th app's code interpreted until Android has watched it for days. A baseline profile ships th
#       list of classes + methods th startup and th main screens need, so they r compiled right after install
#       (cold start + 1st scroll = as fast as after a week of use). Compose & co. ship their own list — ours was missing.
# What: installs an UNSHRUNK release APK (th profile must name th source's classes + methods, R8 inlines + merges
#       them away ➡ build it w -PnoShrink; a shrunk APK is refused), clears its profile, walks th app (cold starts ·
#       5 tabs · settings · reader + page turns), asks ART for wh it saw, keeps our own code + th libs th ship no
#       profile (de.strix · appkit · kotlin · kotlinx), writes th file. Re-run after a new screen o startup path.
#
# Examples:
#   (cd android && ./gradlew :app:assembleRelease -PnoShrink)    # 1. th unshrunk APK
#   bin/baseline_profile.sh --run                                 # 2. ➡ emulator-5554 ➡ write th file
#   (cd android && ./gradlew :app:assembleRelease)                # 3. th real release, w th new profile i it
#   bin/baseline_profile.sh --run --apk /tmp/unshrunk.apk --serial emulator-5556 --out /tmp/prof.txt
#
# Needs: a running emulator w/ th `default` system image, API 33+ (`pm dump-profiles`), 1080 × 2400 · never a real fon
#        (it wipes th app) · create + start one ➡ README § "Emulator: speed numbers and the baseline profile"
set -euo pipefail
VERSION=1.1
ROOT=$(cd "$(dirname "$0")/.." && pwd)
APK="$ROOT/android/app/build/outputs/apk/release/app-release.apk"
OUT="$ROOT/android/app/src/main/baseline-prof.txt"
SERIAL=emulator-5554; RUN=0
P=de.strix.marxversion
usage() { sed -n '2,19p' "$0" | sed 's/^# \{0,1\}//'; echo
  echo "Flags:"
  echo "  -r, --run            do it (a bare run = this help: th script uninstalls th app on th emulator + writes a file)"
  echo "  -a, --apk <file>     release APK built w -PnoShrink (default: android/app/build/outputs/apk/release/app-release.apk)"
  echo "  -s, --serial <id>    adb serial, emulators only (default: emulator-5554)"
  echo "  -o, --out <file>     where to write (default: android/app/src/main/baseline-prof.txt)"
  echo "  -h, --help           this help    -V, --version   version"; }
while [ $# -gt 0 ]; do case "$1" in
  -r|--run) RUN=1 ;; -a|--apk) APK=$2; shift ;; -s|--serial) SERIAL=$2; shift ;; -o|--out) OUT=$2; shift ;;
  -h|--help) usage; exit 0 ;; -V|--version) echo "baseline_profile.sh $VERSION"; exit 0 ;;
  *) echo "❌ unknown flag: $1 ➡ bin/baseline_profile.sh --help" >&2; exit 2 ;; esac; shift; done
[ "$RUN" = 1 ] || { usage; exit 0; }
case "$SERIAL" in emulator-*) ;; *) echo "❌ $SERIAL is no emulator ➡ this uninstalls th app, never on a real fon" >&2; exit 2 ;; esac
[ -f "$APK" ] || { echo "❌ no APK at $APK ➡ cd android && ./gradlew :app:assembleRelease -PnoShrink" >&2; exit 1; }
# R8 stamps its dex files w a `~~R8{…}` marker (D8 = `~~D8{`) ➡ a shrunk APK = wrong names i th profile, refuse b4 th walk
#   (count, not `grep -q`: -q quits early ➡ unzip dies on th closed pipe ➡ pipefail wd read that as "no marker")
if [ "$(unzip -p "$APK" classes.dex 2>/dev/null | grep -a -c '~~R8{' || true)" != 0 ]; then
  echo "❌ $APK is shrunk by R8 ➡ th profile wd name merged + inlined code · build th unshrunk one:" >&2
  echo "   cd android && ./gradlew :app:assembleRelease -PnoShrink" >&2; exit 1
fi
ADB="${ANDROID_HOME:-$HOME/Android/Sdk}/platform-tools/adb"
A() { "$ADB" -s "$SERIAL" "$@"; }
[ "$(A shell getprop sys.boot_completed 2>/dev/null | command tr -d '\r')" = 1 ] || { echo "❌ $SERIAL not up ➡ start th emulator first: README § \"Emulator: speed numbers and the baseline profile\"" >&2; exit 1; }
say() { echo "📡 $(date +%H:%M:%S) $*"; }
tap() { A shell input tap "$1" "$2"; sleep "${3:-1.5}"; }
fling() { A shell input swipe 540 "$1" 540 "$2" 220; sleep .7; }
# th walk taps by position ➡ needs th 1080 × 2400 screen th numbers were taken on
[ "$(A shell wm size | command tr -d '\r' | awk '{print $NF}')" = 1080x2400 ] || { echo "❌ screen ≠ 1080x2400 ➡ th taps wd miss (AVD omm35)" >&2; exit 1; }

say "install $(basename "$APK") ($(stat -c %s "$APK") B) on $SERIAL"
A uninstall $P >/dev/null 2>&1 || true
A install -r "$APK" >/dev/null
A shell pm grant $P android.permission.POST_NOTIFICATIONS 2>/dev/null || true
A shell cmd package compile -f -m verify $P >/dev/null          # interpreted + JIT = th state th profile saver watches
A shell pm art clear-app-profiles $P >/dev/null 2>&1 || true
A logcat -c -b crash

walk() {
  A shell am force-stop $P; sleep 1; A shell am start -W -n $P/.MainActivity >/dev/null; sleep 4
  A shell input keyevent 111; sleep .5                            # Esc: a feast / what's-new dialog, never leaves th app
  for _ in 1 2 3; do fling 1800 700; done; for _ in 1 2 3; do fling 700 1800; done
  tap 324 2300 2; fling 1800 700                                  # Plans
  tap 540 2300 2; fling 1800 700                                  # Read
  tap 756 2300 2                                                  # Circle
  tap 972 2300 2; fling 1800 700                                  # My Capital
  tap 108 2300 2                                                  # Today
  tap 1000 150 2; fling 1800 700; A shell input keyevent 4; sleep 1   # ⚙️ + back
  A shell am start -W -a android.intent.action.VIEW -d "ohmymarx://b/1,1" $P >/dev/null; sleep 5   # reader via book link
  for _ in 1 2 3 4 5 6; do A shell input swipe 900 1300 180 1300 160; sleep .7; done               # page turns
  A shell input keyevent 4; sleep 1
}
for i in 1 2; do say "walk $i/2 (tabs · settings · reader, ~50 s)"; walk; done
for i in 1 2 3; do say "cold start $i/3"; A shell am force-stop $P; sleep 1; A shell am start -W -n $P/.MainActivity >/dev/null; sleep 5; done
[ "$(A logcat -d -b crash | grep -c 'FATAL EXCEPTION' || true)" = 0 ] || { echo "❌ th app crashed during th walk ➡ $ADB -s $SERIAL logcat -d -b crash" >&2; exit 1; }

say "ask ART for th profile"
A shell am broadcast -a androidx.profileinstaller.action.SAVE_PROFILE $P/androidx.profileinstaller.ProfileInstallReceiver >/dev/null
sleep 6
A shell pm dump-profiles --dump-classes-and-methods $P >/dev/null
TMP=$(mktemp); trap 'rm -f "$TMP"' EXIT
A shell cat /data/misc/profman/$P-primary.prof.txt | command tr -d '\r' > "$TMP"
ALL=$(wc -l < "$TMP")
[ "$ALL" -gt 1000 ] || { echo "❌ profile has only $ALL lines ➡ th walk saw nothing (dialogs i th way? emulator too slow?)" >&2; exit 1; }
{
  echo "# baseline profile — generated by bin/baseline_profile.sh, don't edit by hand (re-run it)"
  echo "# kept: our own code + libs th ship no profile o their own (kotlin · kotlinx) · Compose / androidx bring theirs"
  grep -E '^[HSP]*\[*L(de/strix/|appkit/|kotlinx/|kotlin/)' "$TMP" | LC_ALL=C sort -u
} > "$OUT"
KEPT=$(grep -vc '^#' "$OUT")
OWN=$(grep -c 'Lde/strix/' "$OUT" || true)
[ "$OWN" -gt 300 ] || { echo "❌ only $OWN lines o our own code ➡ minified APK? (names must be th source's)" >&2; exit 1; }
say "✔️ $OUT · $KEPT rules ($OWN = de.strix) out o $ALL seen ➡ rebuild th real release: cd android && ./gradlew :app:assembleRelease ➡ numbers: bin/perf_bench.sh --run"
