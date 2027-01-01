#!/usr/bin/env bash
# 📦 ship = a release 4 friends: APK ➡ scagent.de/oh-my-marx/ (download page + version.json) + GitHub release · -h = all args
#   = appkit apptool ship (appkit/tool/apptool · D-079) · omm config + page = bin/lib.sh
#   + omm only (#877): th ⏳ entry on top o ui/Changelog.kt gets today's date, committed + pushed b4 th build
#     (else th app says "v1.2.10 · ⏳") · update tst runs on Android 8 2, not only 15 + 17
#   bin/ship.sh 1.2.10   ➡ th number o th ⏳ entry = wh ships
#   -h, --help ➡ apptool's (y · args · examples)
set -euo pipefail
cd "$(dirname "$0")/.."
export OMM_AVDS=${OMM_AVDS:-omm26,omm35,omm372}

KT=android/app/src/main/java/de/strix/marxversion/ui/Changelog.kt
want="" real=1
for a in "$@"; do
    case "$a" in
        -n|--dry-run|-p|--page|-k|--key|-h|--help|-\?) real=0 ;;
        [0-9]*.[0-9]*.[0-9]*) want=$a ;;
    esac
done
next=$(sed -nE 's/^ *Release\("([0-9.]+)", PENDING,.*/\1/p' "$KT" | head -1)
if [ "$real" = 1 ] && [ -n "$next" ]; then
    [ "$want" = "$next" ] || { echo "❌ th ⏳ release notes r 4 $next ➡ bin/ship.sh $next"; exit 1; }
    # same 2 cks as apptool, b4 we write anything
    [ -z "$(git status --porcelain)" ] || { echo "❌ uncommitted changes ➡ commit 1st"; exit 1; }
    git fetch -q origin && [ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || { echo "❌ HEAD ≠ origin/main ➡ push 1st"; exit 1; }
    sed -i -E "s/^( *Release\(\"$next\", )PENDING,/\1\"$(date +%F)\",/" "$KT"
    git commit -qm "📅 $next: release date" "$KT" && git push -q origin main
    echo "📅 $next: ⏳ ➡ $(date +%F) (committed + pushed)"
fi
exec appkit/tool/apptool ship "$@"
