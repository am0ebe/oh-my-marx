# 🛡️ appkit gate lib — sourced by apptool.sh · y: @1219 a box lost its key, gradle minted a new one without a word ➡ 2 DEV builds
#   went out th no phone cd install (INSTALL_FAILED_UPDATE_INCOMPATIBLE), th nxt release wd hv cut off evy user · adr D-010
#   b4 upload: sign_ready (key file there) · pin_check (cert = pinned) · live_gate (cert = th live apk's · newer · same app id)
#   aftr upload: live_check (read fr outside like a phone) · red ➡ publish_checked puts th old page + version.json back
#   config (bin/lib.sh): SIGN_KEY = keystore path · SIGN_CERT = sha256 o its cert (64 hex) · unset = no gate, 1 loud line
#   evy "cannot tell" = no (fail closed)
# shellcheck shell=bash

no() { echo "🛑 $*" >&2; return 1; }

# newest build-tools (a glob over 2 versions hands th 2nd one 2 th 1st as an argument)
build_tool() { local b; b=$(ls -d "$ANDROID_HOME"/build-tools/*/ 2>/dev/null | sort -V | tail -1); [ -n "$b" ] && [ -x "$b$1" ] && echo "$b$1"; }

# apk_cert APK ➡ sha256 o its 1 signer · rc 1 = not signed / broken / more than 1 signer
#   no SDK here (a CI runner) ➡ apkcert.py reads th cert out o th signing block: same answer, but doesn't prove th signature
apk_cert() {
    local s c
    if s=$(build_tool apksigner); then
        c=$(PATH="$JAVA_HOME/bin:$PATH" "$s" verify --print-certs "$1" 2>/dev/null) || return 1
        c=$(sed -nE 's/^.*certificate SHA-256 digest: ([0-9a-f]{64})$/\1/p' <<<"$c" | sort -u)
    else c=$(python3 "$APPKIT_TOOL/apkcert.py" "$1") || return 1; fi
    [[ $c =~ ^[0-9a-f]{64}$ ]] && echo "$c"
}
# apk_id APK ➡ "applicationId versionCode"
apk_id() {
    local a o; a=$(build_tool aapt2) || return 1
    o=$("$a" dump badging "$1" 2>/dev/null | sed -nE "1s/^package: name='([^']+)' versionCode='([0-9]+)'.*/\1 \2/p")
    [ -n "$o" ] && echo "$o"
}
json_get() { python3 -c 'import json,sys; v=json.load(open(sys.argv[1])).get(sys.argv[2]); print("" if v is None else v)' "$1" "$2" 2>/dev/null; }

sign_on() { [ -n "${SIGN_CERT:-}" ]; }
# b4 th build: th key file must be there · nvr let gradle make a new one
sign_ready() {
    if ! sign_on; then echo "⚠️ no SIGN_CERT i bin/lib.sh ➡ nobody checks th signing key (README § gate)" >&2; return 0; fi
    [[ $SIGN_CERT =~ ^[0-9a-f]{64}$ ]] || no "SIGN_CERT i bin/lib.sh is not a sha256 (64 small hex)" || return 1
    [ -n "${SIGN_KEY:-}" ] && [ -f "$SIGN_KEY" ] && return 0
    no "signing key missing: ${SIGN_KEY:-SIGN_KEY not set} ➡ put th old key back (th backup) · a new key = evy phone must uninstall, nothing built"
}
# th finished apk carries th pinned cert
pin_check() {
    sign_on || return 0
    local c; c=$(apk_cert "$1") || no "$(basename "$1"): no valid single signature (o no apksigner) ➡ not published" || return 1
    [ "$c" = "$SIGN_CERT" ] || no "wrong signing key: apk ${c:0:16}… ≠ pinned ${SIGN_CERT:0:16}… ➡ no phone cd update · nothing uploaded" || return 1
    echo "🔑 signing key ✔️ ${c:0:16}…"
}

# get URL FILE ➡ rc 0 got it · 3 = nothing there (404 / 410 / no such file) · 1 = cannot tell (net, 5xx) · sets GOT_TYPE
get() {
    local r rc=0
    r=$(curl -sS -L --connect-timeout 10 --max-time 300 -H 'Cache-Control: no-cache' -o "$2" -w '%{http_code} %{content_type}' "$1" 2>/dev/null) || rc=$?
    GOT_TYPE=${r#* }
    [ "$rc" = 37 ] && return 3
    [ "$rc" = 0 ] || return 1
    case "${r%% *}" in 200|000) return 0 ;; 404|410) return 3 ;; *) return 1 ;; esac
}
# live_fetch BASEURL DIR ➡ DIR/version.json + DIR/live.apk · rc like get · 1 also = json there but junk / apk missing / sha wrong
live_fetch() {
    local rc=0 a
    get "$1version.json" "$2/version.json" || rc=$?
    [ "$rc" = 0 ] || return "$rc"
    a=$(json_get "$2/version.json" apk)
    [[ $a =~ ^[A-Za-z0-9._+-]+\.apk$ ]] || return 1
    get "$1$a" "$2/live.apk" || return 1
    LIVE_TYPE=$GOT_TYPE
    [ "$(sha256sum "$2/live.apk" | cut -d' ' -f1)" = "$(json_get "$2/version.json" sha256)" ]
}

# live_gate APK BASEURL APPID ➡ may this apk replace wh is live there?
#   HEAL_CERT = th live apk's own (wrong) cert, typed out by a human ➡ th 1 way past "live hs anoth key" · th new apk
#   still needs th pinned one · phones th hv th wrong build must uninstall once, evybody older updates
live_gate() {
    sign_on || return 0
    local d rc=0 c lc id lid; d=$(mktemp -d)
    c=$(apk_cert "$1") && id=$(apk_id "$1") || { rm -rf "$d"; no "can't read th new apk (signature o manifest)"; return 1; }
    [ "${id% *}" = "$3" ] || { rm -rf "$d"; no "app id ${id% *} ≠ $3 ➡ wd install as anoth app"; return 1; }
    live_fetch "$2" "$d" || rc=$?
    if [ "$rc" = 3 ]; then rm -rf "$d"
        [ "${YES_PUBLIC:-}" = 1 ] && { echo "ℹ️ nothing live at $2 yet ➡ 1st upload (-y)"; return 0; }
        no "nothing live at $2 2 compare w ➡ really th 1st upload? rerun w -y"; return 1
    fi
    [ "$rc" = 0 ] || { rm -rf "$d"; no "can't read wh is live at $2 (net · broken version.json · sha) ➡ not published"; return 1; }
    if ! lc=$(apk_cert "$d/live.apk") || ! lid=$(apk_id "$d/live.apk"); then rm -rf "$d"; no "can't read th live apk's signature"; return 1; fi
    rm -rf "$d"
    [ "${lid% *}" = "$3" ] || { no "live app id ${lid% *} ≠ $3"; return 1; }
    [ "${id#* }" -gt "${lid#* }" ] || { no "versionCode ${id#* } ≤ live ${lid#* } ➡ no phone wd take it"; return 1; }
    if [ "$c" != "$lc" ]; then
        if [ "$c" = "$SIGN_CERT" ] && [ "${HEAL_CERT:-}" = "$lc" ]; then
            echo "🩹 live build hs a wrong key (${lc:0:16}…), this one hs th right key ➡ whoever installed th live one must uninstall once"
        else no "live apk hs anoth signing key (${lc:0:16}… ⬄ new ${c:0:16}…) ➡ update wd fail on evy phone w th live build · th live one is th wrong one? ➡ --heal $lc"; return 1; fi
    fi
    echo "🛡️ gate ✔️ key · app id · versionCode ${lid#* } ➡ ${id#* }"
}

# live_check BASEURL [EXPECTED_VERSION] ➡ look at a channel like a phone does: version.json · apk · sha · mime · cert · code
live_check() {
    local d rc=0 c id bad="" v
    d=$(mktemp -d); LIVE_TYPE=""
    live_fetch "$1" "$d" || rc=$?
    if [ "$rc" != 0 ]; then rm -rf "$d"; no "$1 ➡ $([ "$rc" = 3 ] && echo "no version.json" || echo "version.json / apk / sha256 don't fit together")"; return 1; fi
    v=$(json_get "$d/version.json" version)
    [ -z "${2:-}" ] || [ "$v" = "$2" ] || bad+=" · version $v, expected $2"
    case "$1" in http*) [ "$LIVE_TYPE" = application/vnd.android.package-archive ] || bad+=" · mime '$LIVE_TYPE'" ;; esac
    if sign_on; then
        c=$(apk_cert "$d/live.apk") || c=none
        [ "$c" = "$SIGN_CERT" ] || bad+=" · signing key ${c:0:16}… ≠ pinned ${SIGN_CERT:0:16}…"
    fi
    if build_tool aapt2 >/dev/null; then
        id=$(apk_id "$d/live.apk") || id="? ?"
        [ "${id#* }" = "$(json_get "$d/version.json" code)" ] || bad+=" · versionCode ${id#* } ≠ version.json"
    fi
    local size; size=$(stat -c %s "$d/live.apk"); rm -rf "$d"
    [ -z "$bad" ] || { no "$1 $v$bad"; return 1; }
    echo "🌐 live ✔️ $1 ➡ $v · $((size / 1048576)) MB · sha · key"
}

# publish_checked OUT SUB VERSION: publish ➡ live_check · red ➡ old index.html + version.json back (th old apk is still there,
#   publish keeps 3) ➡ rc 1 · th caller must not tag / announce
publish_checked() {
    local out=$1 sub=${2:-} ver=$3 url old d n f
    url="$WEB/${sub:+$sub/}"; old=$(mktemp -d)
    for f in version.json index.html; do get "$url$f" "$old/$f" || rm -f "$old/$f"; done
    publish "$out" "$sub"
    for n in 1 2 3; do
        if live_check "$url" "$ver"; then rm -rf "$old"; return 0; fi
        [ "$n" = 3 ] || sleep "${CHECK_WAIT:-3}"
    done
    if [ -s "$old/version.json" ] && [ -s "$old/index.html" ]; then
        for d in $DIRS; do rsync -tc --chmod=F644 "$old/version.json" "$old/index.html" "$(far_path "$d${sub:+/$sub}")/"; done
        echo "↩️ $url is back on $(json_get "$old/version.json" version) ➡ phones see no update · th broken apk stays there unlinked" >&2
    else echo "🔥 $url is broken + there was no old version.json 2 put back ➡ fix by hand now" >&2; fi
    rm -rf "$old"
    return 1
}
