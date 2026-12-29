# 🧰 appkit apptool lib — sourced (by apptool + by th app's bin/lib.sh), defines functions only, no side effects
#   besides 2 env defaults · th app's config + hooks live i th app's bin/lib.sh (README.md § tool)
# shellcheck shell=bash

APPKIT_TOOL=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
APPKIT=$(dirname "$APPKIT_TOOL")
# 🔧 build env (our boxes) · override: APPKIT_JAVA_HOME / APPKIT_ANDROID_HOME
export JAVA_HOME=${APPKIT_JAVA_HOME:-$HOME/.local/opt/jdk21} ANDROID_HOME=${APPKIT_ANDROID_HOME:-$HOME/Android/Sdk}
ADB=$ANDROID_HOME/platform-tools/adb

# th 1 version number: `val appVersion = "x.y.z"` i th app module's build.gradle.kts (tool/app-version.gradle.kts reads it)
app_version() { sed -nE 's/^val appVersion = "([^"]+)".*/\1/p' "${GRADLE_APP:-android/app/build.gradle.kts}"; }

# 🔢 1 number line 4 DEV + stable (adr D-011): evy DEV build = th highest number out + 1 (1.2.0 ➡ 1.2.1 ➡ 1.2.2) · no date, no suffix
#   "out" = appVersion · tags v* + dev-v* · version.json o both live channels (+ th local page) · old names count by their x.y.z
#   top_number [out] ➡ X.Y.Z · "out" = wo appVersion (ship: a bump th failed half way doesn't count twice)
#   rc 1 = a channel can't be read ("can't tell" ≠ "nothing there") ➡ caller stops o warns
top_number() {
    local t rc=0 u r v all; t=$(mktemp)
    all=$([ "${1:-}" = out ] || app_version; echo 0.0.0; git tag -l 'v*' 'dev-v*' | sed -E 's/^(dev-)?v//')
    for u in "$WEB/" "$WEB/dev/"; do
        r=0; get "${u}version.json" "$t" || r=$?
        if [ "$r" = 0 ]; then
            v=$(json_get "$t" version)
            if [[ $v =~ ^[0-9]+\.[0-9]+\.[0-9]+ ]]; then all+=$'\n'$v; else rc=1; fi
        elif [ "$r" != 3 ]; then rc=1; fi
    done
    [ -f "${LOCAL_DIR:-/nonexistent}/version.json" ] && all+=$'\n'$(json_get "$LOCAL_DIR/version.json" version)
    rm -f "$t"
    sed -nE 's/^([0-9]+\.[0-9]+\.[0-9]+).*/\1/p' <<<"$all" | sort -V | tail -1
    return $rc
}
# 🔑 key_note VERSION ➡ html 4 a download page: this build's key (8 chars) · opened fr th app (Update.pageWithInstalled ➡ `#v=…&k=…`,
#   stays i th browser) ➡ installed ⬄ new side by side + wh Android will do · no SIGN_CERT ➡ nothing
key_note() {
    sign_on || return 0
    cat <<EOF
<p id="ky"><small>🔑 This build: $1 · signing key <code>${SIGN_CERT:0:8}</code>. Installed DEV app: ⚙️ ➡ About shows its version and key. Another key there = Android refuses the update: uninstall that app once. Still refused after uninstalling? A copy in another user profile or Private Space counts too, and so does "keep app data".</small></p>
<script>
(function () {
  // an old copy o this page (browser cache, a tab left open) points at an old build ➡ ask th server, reload once per new version
  fetch('version.json', { cache: 'no-store' }).then(function (r) { return r.json(); }).then(function (j) {
    if (j.version === '$1' || sessionStorage.getItem('seen') === j.version) return;
    sessionStorage.setItem('seen', j.version); location.reload();
  }).catch(function () {});
  var h = location.hash, v = (/[#&]v=([\w.+-]{1,40})/.exec(h) || [])[1], k = (/[#&]k=([0-9a-f]{8})(?:&|\$)/.exec(h) || [])[1], mine = '${SIGN_CERT:0:8}';
  if (!v) return;
  document.getElementById('ky').textContent = '🔑 Installed: ' + v + ' · key ' + (k || '?') + ' — this build: $1 · key ' + mine + '. ' +
    (!k ? '' : k === mine ? '✔️ Same key: installs over it, your data stays.'
      : '🛑 Another key: Android refuses it. Save your data in the app first, uninstall the installed app once (in every user profile, without keeping its data), then install this one.');
})();
</script>
EOF
}
# live_number BASEURL ➡ X.Y.Z o wh is live there · rc 1 = nothing / can't tell
live_number() {
    local t v; t=$(mktemp)
    get "${1}version.json" "$t" || { rm -f "$t"; return 1; }
    v=$(json_get "$t" version); rm -f "$t"
    [[ $v =~ ^[0-9]+\.[0-9]+\.[0-9]+ ]] && echo "${BASH_REMATCH[0]}"
}
# bump patch|minor|major X.Y.Z
bump() {
    local ma mi pa; IFS=. read -r ma mi pa <<<"$2"
    case "$1" in major) echo "$((ma + 1)).0.0" ;; minor) echo "$ma.$((mi + 1)).0" ;; *) echo "$ma.$mi.$((pa + 1))" ;; esac
}

enc() { python3 -c 'import sys, urllib.parse; print(urllib.parse.quote(sys.argv[1], safe=""))' "$1"; }

# 🆕 version.json = th updater's contract (core/selfupdate Update.parse): version · code · apk · sha256 · mb
#   version_json OUTDIR VERSION APKNAME   (apk must sit i OUTDIR)
version_json() {
    local out=$1 ver=$2 apk=$3 mb sha code
    mb=$(command du -m "$out/$apk" | cut -f1); sha=$(sha256sum "$out/$apk" | cut -d' ' -f1)
    code=$(apk_id "$out/$apk") || true; code=${code#* }
    printf '{"version":"%s","code":%s,"apk":"%s","sha256":"%s","mb":%s}\n' "$ver" "${code:-0}" "$apk" "$sha" "$mb" > "$out/version.json"
}

# ⬆️ upload 2 evy page dir (+ SUBDIR): apk 1st (if any), page 2nd (page nvr points at a missing file) · keep newest 3 apks
#   hooks (optional, th app's): publish_dir OUTDIR SUBDIR DIR (extra files per dir) · publish_done OUTDIR SUBDIR
#   publish OUTDIR [dev]
#   config: PUBLISH_HOST (dflt vps · "" = DIRS r folders on this box, 4 tsts) · PUBLIC_GATE=1 ➡ a web dir th does not
#   exist yet is only created w YES_PUBLIC=1 (apptool -y): a file there = public th same second
publish() {
    local out=$1 sub=${2:-} d fav=${FAVICON:-bin/favicon.png}
    for d in $DIRS; do
        d="$d${sub:+/$sub}"
        gate_check "$sub"
        far "mkdir -p $d" || { echo "🚧 can't create $d on ${PUBLISH_HOST-vps} (parent owned by root? once: sudo install -d -o \$USER $d)" >&2; exit 1; }
        ls "$out"/*.apk >/dev/null 2>&1 && rsync -t --chmod=F644 "$out"/*.apk "$(far_path "$d")/"
        # -c: compare content · by size + second a new version.json (alw th same length) can look unchanged ➡ skipped
        rsync -tc --chmod=F644 "$out/index.html" "$out/version.json" "$(far_path "$d")/"
        [ -f "$fav" ] && rsync -t --chmod=F644 "$fav" "$(far_path "$d")/"   # an app w an inline favicon hs no file
        declare -F publish_dir >/dev/null && publish_dir "$out" "$sub" "$d"
        far "cd $d && ls -t *.apk | tail -n +4 | xargs -r rm --"
    done
    if declare -F publish_done >/dev/null; then publish_done "$out" "$sub"; fi
}
# 🛑 gate_check [SUBDIR]: PUBLIC_GATE=1 + a web dir th is not there + no -y ➡ stop (exit 2) · apptool calls it b4 th build too
gate_check() {
    [ "${PUBLIC_GATE:-}" = 1 ] && [ "${YES_PUBLIC:-}" != 1 ] || return 0
    local d
    for d in $DIRS; do
        d="$d${1:+/$1}"
        far "test -d $d" || { echo "🛑 $d does not exist yet: th 1st upload makes a public page ➡ owner's ok 1st, then rerun w -y · look 1st: -n" >&2; exit 2; }
    done
}
# where th pages live: PUBLISH_HOST unset = vps (as alw) · set empty = this box (tsts, dry setups)
far() { if [ -n "${PUBLISH_HOST-vps}" ]; then ssh -o BatchMode=yes -o ConnectTimeout=10 "${PUBLISH_HOST-vps}" "$1"; else sh -c "$1"; fi; }
far_path() { if [ -n "${PUBLISH_HOST-vps}" ]; then echo "${PUBLISH_HOST-vps}:$1"; else echo "$1"; fi; }

# 🛡️ signing key + live gate (SIGN_KEY · SIGN_CERT): pin_check · live_gate · live_check · publish_checked
. "$APPKIT_TOOL/gate.sh"

# 🔑 release key (optional): RELEASE_KEY = a .properties file outside th repo (storeFile · storePassword · keyAlias ·
#   keyPassword) th th app's gradle signingConfig reads · unset = th app signs releases its own way (debug key)
#   key_make = create keystore + properties if missing · key_check APK = th apk must carry that key, nvr th debug key
key_make() {
    [ -n "${RELEASE_KEY:-}" ] || { echo "ℹ️ no RELEASE_KEY i bin/lib.sh ➡ releases use th debug key (~/.android/debug.keystore) · lose it = evy install must uninstall"; return 0; }
    if [ -f "$RELEASE_KEY" ]; then echo "🔑 release key: $(sed -nE 's/^storeFile=//p' "$RELEASE_KEY") · settings $RELEASE_KEY · ⚠️ bup both (lost = evy install must uninstall)"; return 0; fi
    local store="${RELEASE_KEY%.properties}.jks" pass alias=${FILE,,}
    pass=$(openssl rand -hex 24)
    mkdir -p "$(dirname "$RELEASE_KEY")"
    KIT_PASS="$pass" "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$store" -storetype PKCS12 -alias "$alias" -keyalg RSA -keysize 4096 \
        -validity 10950 -dname "CN=$FILE, O=${AUTHOR:-appkit}" -storepass:env KIT_PASS -keypass:env KIT_PASS >/dev/null 2>&1
    ( umask 077; printf 'storeFile=%s\nstorePassword=%s\nkeyAlias=%s\nkeyPassword=%s\n' "$store" "$pass" "$alias" "$pass" > "$RELEASE_KEY" )
    chmod 600 "$store" "$RELEASE_KEY"
    echo "🔑 new release key: $store · settings (password) $RELEASE_KEY · ⚠️ not i any bup yet ➡ copy both 2 th password safe"
}
apk_signer() {
    local s; s=$(find "$ANDROID_HOME/build-tools" -name apksigner | sort -V | tail -1)
    PATH="$JAVA_HOME/bin:$PATH" "$s" verify --print-certs "$1" 2>/dev/null | sed -nE 's/^Signer #1 certificate DN: //p' | head -1
}
key_check() {
    [ -n "${RELEASE_KEY:-}" ] || return 0
    local who; who=$(apk_signer "$1")
    case "$who" in ""|*"Android Debug"*) echo "❌ release apk signed by '${who:-nobody}', not th release key ($RELEASE_KEY) ➡ apptool ship -k · gradle signingConfig" >&2; return 1 ;; esac
    echo "🔑 signer: $who"
}
