#!/usr/bin/env bash
# 🌐 live_check — nightly: can a phone still update? both live channels fr outside (json · apk · sha · mime · signing key)
#   y: a DEV build w a wrong signing key was live 2.5 days, th 1st one 2 notice was a person whose update failed (D-120)
#   red ➡ ntfy alert (+ exit 1) · 2 tries 5 min apart (a net blip is no alarm) · green ➡ silent
#   runs by systemd/omm-live-check.timer (tow, daily · missed = on th nxt start)
#   usage: bin/live_check.sh [-q|--quiet-alert] [-h|--help]     -q = no push, just look
#   examples: bin/live_check.sh -q
set -uo pipefail
cd "$(dirname "$0")/.." || exit 1
push=1
case "${1:-}" in -h|--help) sed -n '2,8s/^# *//p' "$0"; exit 0 ;; -q|--quiet-alert) push=0 ;; "") ;; *) sed -n '7p' "$0"; exit 1 ;; esac

if o=$(appkit/tool/apptool check 2>&1); then echo "$o"; exit 0; fi
if [ "$push" = 1 ]; then sleep "${RETRY_WAIT:-300}"; if o=$(appkit/tool/apptool check 2>&1); then echo "$o"; exit 0; fi; fi
echo "$o"
[ "$push" = 1 ] || exit 1
tok=""; f=${NTFY_TOKEN_FILE:-$HOME/.config/ntfy/pub.token}; [ -r "$f" ] && tok=$(<"$f")
curl -sf -m 10 -o /dev/null -H "Title: omm: app update broken for users" -H "Priority: high" -H "Tags: rotating_light" \
    ${tok:+-H "Authorization: Bearer $tok"} --data-binary "$(grep 🛑 <<<"$o" | head -3) · look: bin/live_check.sh -q" \
    "${OMM_NTFY:-http://vps:8093/alerts}" || echo "🚧 ntfy not reached ➡ nobody was told" >&2
exit 1
