#!/usr/bin/env bash
# 🧪 test_apptool — apptool against a throw-away app: fake gradle, local folders, no network, no fon (~5 s)
set -uo pipefail
VERSION=1.0
KIT=$(cd "$(dirname "$(readlink -f "$0")")/.." && pwd)
TOOL=$KIT/tool/apptool

usage() {
    cat <<EOF
test_apptool $VERSION — tst apptool (deploy · ship · page · gate · guards) wo a build, a server o a fon

y:   apptool ships evy app ➡ a bug here = no app can deploy · it died silently on th 1st clean-tree deploy
     (page hook ended 1 under set -e) · until now only tstd by hand
wh:  makes a tmp app (git repo + bin/lib.sh + a fake gradlew th writes a fake apk) ➡ runs th real apptool
     against local folders (PUBLISH_HOST="" · WEB=file://…) ➡ exit 0 = all green

usage: tool/test_apptool.sh [-v|--verbose] [-k|--keep] [-o|--only WORD] | -h | -V
  -v, --verbose    print apptool's output 4 evy case
  -k, --keep       keep th tmp app (path printed) 2 look around
  -o, --only WORD  run only cases whose name contains WORD
  -p, --part base|gate   1 half only (dflt: both, side by side) · gate = signing key, live gate, rollback (real apks)
  -h, --help       this help
  -V, --version    print version

run:
  tool/test_apptool.sh             # b4 evy kit commit th touches tool/
  tool/test_apptool.sh -o ship -v  # only th ship cases, w output
EOF
}

verbose=0; keep=0; only=""; part=""
while [ $# -gt 0 ]; do
    case "$1" in
        -h | --help) usage; exit 0 ;;
        -V | --version) echo "test_apptool $VERSION"; exit 0 ;;
        -v | --verbose) verbose=1 ;;
        -k | --keep) keep=1 ;;
        -o | --only) only=${2:-}; shift ;;
        -p | --part) part=${2:-}; shift ;;
        *) usage >&2; exit 1 ;;
    esac
    shift
done

# 2 halves that share nothing (own tmp app each) ➡ side by side: base (~8 s) · gate (real signed apks, ~40 s)
if [ -z "$part" ] && [ "$keep" = 0 ]; then
    a=(); [ "$verbose" = 1 ] && a+=(-v); [ -n "$only" ] && a+=(-o "$only")
    "$0" -p base "${a[@]}" & b=$!
    "$0" -p gate "${a[@]}" & g=$!
    rc=0; wait $b || rc=1; wait $g || rc=1; exit $rc
fi

T=$(mktemp -d)
cleanup() { if [ "$keep" = 1 ]; then echo "tmp app kept: $T"; else rm -rf "$T"; fi; }
trap cleanup EXIT
export STUB_LOG=$T/gradle.log TMPDIR=$T/tmp; mkdir "$TMPDIR"   # apptool's mktemp lands here ➡ a leaked build dir shows
# hermetic: no real SDK / JDK (no adb daemon, no aapt2) · git wo th user's config
export APPKIT_ANDROID_HOME=$T/sdk APPKIT_JAVA_HOME=$T/jdk
export GIT_CONFIG_GLOBAL=/dev/null GIT_CONFIG_SYSTEM=/dev/null
export GIT_AUTHOR_NAME=t GIT_AUTHOR_EMAIL=t@t GIT_COMMITTER_NAME=t GIT_COMMITTER_EMAIL=t@t

pass=0; fail=0; OUT=""; RC=0; name=""; skip=0
# new_app [page-hook-file]: fresh app repo (clean tree, pushed 2 a bare origin) + empty web folder
new_app() {
    rm -rf "$T/app" "$T/origin.git" "$T/www" "$T/local"; : > "$STUB_LOG"
    mkdir -p "$T/app/bin" "$T/app/android/app" "$T/www"
    cd "$T/app" || exit 1
    echo 'val appVersion = "0.1.0"' > android/app/build.gradle.kts
    cat > android/gradlew <<'EOF'
#!/usr/bin/env bash
# fake gradle: writes th apk + metadata apptool reads
echo "$*" >> "$STUB_LOG"
base=0.0.0; kind=""
for a in "$@"; do
    case "$a" in -PdevBase=*) base=${a#-PdevBase=} ;; *assembleDebug) kind=debug ;; *assembleRelease) kind=release ;; esac
done
d=app/build/outputs/apk/$kind; mkdir -p "$d"
ver="$base"
[ "$kind" = debug ] && printf '{"elements":[{"versionName": "%s"}]}\n' "$ver" > "$d/output-metadata.json"
{ [ -n "${STUB_SAME:-}" ] || echo "$ver $kind"; head -c 2048 /dev/zero; } > "$d/app-$kind.apk"
EOF
    chmod +x android/gradlew
    cat > bin/lib.sh <<EOF
APP="demo"; FILE="demo"; PKG=org.example.demo; AUTHOR=me
WEB="file://$T/www"; DIRS="$T/www"; PUBLISH_HOST=""
SRC=https://example.org/me/demo
NOTES=demo_notes
demo_notes() { echo "- a note 4 \$1"; }
EOF
    [ -n "${1:-}" ] && cat "$1" >> bin/lib.sh
    printf 'android/app/build/\n' > .gitignore
    git init -q -b main . && git add -A && git commit -qm init
    git init -q --bare "$T/origin.git" && git remote add origin "$T/origin.git" && git push -q origin main
}
# run NAME WANT_RC cmd… ➡ $OUT · $RC
run() {
    name=$1; local want=$2; shift 2
    case "$name" in *"$only"*) skip=0 ;; *) skip=1; return 0 ;; esac
    OUT=$("$@" 2>&1); RC=$?
    [ "$verbose" = 1 ] && printf '── %s (exit %s)\n%s\n' "$name" "$RC" "$OUT"
    if [ "$RC" = "$want" ]; then ok "exit $want"; else no "exit $RC, want $want"; fi
}
ok() { pass=$((pass + 1)); [ "$verbose" = 1 ] && echo "  ✔️ $name · $1"; return 0; }
no() { fail=$((fail + 1)); echo "  ❌ $name · $1"; [ "$verbose" = 1 ] || printf '%s\n' "$OUT" | tail -5 | sed 's/^/       /'; return 0; }
has() { [ "$skip" = 1 ] && return 0; case "$OUT" in *"$1"*) ok "says '$1'" ;; *) no "does not say '$1'" ;; esac; }
hasnt() { [ "$skip" = 1 ] && return 0; case "$OUT" in *"$1"*) no "says '$1'" ;; *) ok "silent on '$1'" ;; esac; }
is() { [ "$skip" = 1 ] && return 0; if eval "$2"; then ok "$1"; else no "$1"; fi; }

if [ "$part" != gate ]; then
# ── basics ──
new_app
run "help" 0 "$TOOL" -h;                 has "usage: apptool"
run "version flag" 0 "$TOOL" -V;         has "apptool "
run "unknown cmd" 1 "$TOOL" nope
run "deploy help" 0 "$TOOL" deploy -h;   has "--dry-run"
run "ship help" 0 "$TOOL" ship -h;       has "--key"
run "unknown deploy flag" 1 "$TOOL" deploy -z
run "app version" 0 "$TOOL" version;     is "prints 0.1.0" '[ "$OUT" = 0.1.0 ]'
(cd "$T" && run "no lib.sh" 1 "$TOOL" version && has "no bin/lib.sh")
run "missing config" 1 env -u X bash -c 'sed -i "s/^SRC=.*//" bin/lib.sh; exec "$0" version' "$TOOL"; has "SRC not set"

# ── deploy ──
new_app
run "deploy dry, clean tree, kit page" 0 "$TOOL" deploy -n
has "dry run"; has "demo-0.1.1.apk"; has '"version":"0.1.1"'
is "nothing uploaded" '[ -z "$(ls "$T/www")" ]'
is "tmp build dir gone" '[ -z "$(ls "$TMPDIR")" ]'

run "deploy 2 a folder" 0 "$TOOL" deploy
is "apk there" '[ -f "$T/www/dev/demo-0.1.1.apk" ]'
is "page there" 'grep -q "Download DEV 0.1.1" "$T/www/dev/index.html"'
is "version.json = th updater contract" 'grep -qE "^\{\"version\":\"0.1.1\",\"code\":[0-9]+,\"apk\":\"demo-0.1.1.apk\",\"sha256\":\"[0-9a-f]{64}\",\"mb\":[0-9]+\}$" "$T/www/dev/version.json"'
is "sha256 = th apk's" '[ "$(sha256sum "$T/www/dev/demo-0.1.1.apk" | cut -d" " -f1)" = "$(sed -E "s/.*\"sha256\":\"([0-9a-f]+)\".*/\1/" "$T/www/dev/version.json")" ]'
is "stable folder untouched" '[ ! -f "$T/www/index.html" ]'

run "status reads th live page" 0 "$TOOL" status; has "web dev: {"; has "0.1.1"

for _ in 2 3 4 5; do "$TOOL" deploy >/dev/null 2>&1; sleep 0.05; done
run "keeps th newest 3 apks" 0 "$TOOL" deploy
is "3 apks left" '[ "$(ls "$T/www/dev"/*.apk | wc -l)" = 3 ]'
is "newest kept" '[ -f "$T/www/dev/demo-0.1.6.apk" ]'

# ── 🔢 1 number line, DEV + stable (adr D-011) ──
run "nxt DEV = last number + 1" 0 "$TOOL" deploy -n
has "demo-0.1.7.apk"; hasnt "-dev"; is "gradle got -PdevBase=0.1.7" 'tail -1 "$STUB_LOG" | grep -q -- "-Pdev -PdevBase=0.1.7"'
vj() { mkdir -p "$T/www/$2"; printf '{"version":"%s","code":1,"apk":"x.apk"}\n' "$1" > "$T/www/$2/version.json"; }
vj 1.2.0-dev.1226.1347 dev
run "old date name live ➡ counts as 1.2.0" 0 "$TOOL" deploy -n; has "demo-1.2.1.apk"
vj 1.2.9 dev
run "1.2.9 ➡ 1.2.10 (numbers, not letters)" 0 "$TOOL" deploy -n; has "demo-1.2.10.apk"
vj 1.3.0 .
run "stable is ahead o DEV" 0 "$TOOL" deploy -n; has "demo-1.3.1.apk"
git -c tag.gpgSign=false tag dev-v1.4.0-b2
run "a DEV tag counts too" 0 "$TOOL" deploy -n; has "demo-1.4.1.apk"
echo '{broken' > "$T/www/dev/version.json"; : > "$STUB_LOG"
run "live number unreadable ➡ no deploy" 1 "$TOOL" deploy; has "can't read a live version.json"; is "nothing built" '[ ! -s "$STUB_LOG" ]'

run "local page needs config" 1 "$TOOL" deploy -p; has "LOCAL_DIR"
new_app; printf 'LOCAL_DIR="%s"; LOCAL_WEB="http://box:1/demo"\n' "$T/local" >> bin/lib.sh; git commit -qam local
run "local page only" 0 "$TOOL" deploy -p
is "local apk + page" '[ -f "$T/local/demo-0.1.1.apk" ] && [ -f "$T/local/index.html" ] && [ -f "$T/local/version.json" ]'
is "web untouched" '[ -z "$(ls "$T/www")" ]'
run "qr link o a http page" 0 bash -c 'qrencode() { :; }; export -f qrencode; exec "$0" deploy -r -p' "$TOOL"; has "http://box:1/demo/"; hasnt "obtainium"

# ── public gate ──
new_app; echo 'PUBLIC_GATE=1' >> bin/lib.sh; git commit -qam gate; rmdir "$T/www"
run "gate: new web dir refused" 2 "$TOOL" deploy
has "does not exist yet"; is "nothing created" '[ ! -e "$T/www" ]'; is "refused b4 th build" '[ ! -s "$STUB_LOG" ]'
run "gate: dry run still allowed" 0 "$TOOL" deploy -n; is "nothing created" '[ ! -e "$T/www" ]'
run "gate: -y creates it" 0 "$TOOL" deploy -y; is "apk there" '[ -f "$T/www/dev/demo-0.1.1.apk" ]'
run "gate: 2nd upload needs no -y" 0 "$TOOL" deploy

# ── page hooks ──
cat > "$T/hook_ok" <<'EOF'
page() {   # app's own page · th stamp line is th one th killed a clean-tree deploy when written as $([ … ] && echo)
    local stamp; version_json "$1" "$2" "$3"
    stamp="commit $(git rev-parse --short HEAD)$([ -z "$(git status --porcelain)" ] || echo ' + uncommitted')"
    echo "<p>$APP $2 · $PAGE_URL · $stamp</p>" > "$1/index.html"
}
EOF
new_app "$T/hook_ok"
run "own page hook, clean tree" 0 "$TOOL" deploy
is "hook's page, w PAGE_URL" 'grep -q "demo 0.1.1 · file://.*/www/dev/ · commit" "$T/www/dev/index.html"'
is "no dirty mark" '! grep -q uncommitted "$T/www/dev/index.html"'
echo x > dirty.txt
run "own page hook, dirty tree" 0 "$TOOL" deploy; is "dirty mark" 'grep -q uncommitted "$T/www/dev/index.html"'

cat > "$T/hook_dies" <<'EOF'
page() { local stamp; version_json "$1" "$2" "$3"; stamp="x$([ -n "$(git status --porcelain)" ] && echo ' + uncommitted')"; echo "$stamp" > "$1/index.html"; }
EOF
new_app "$T/hook_dies"
run "a hook th dies says where" 1 "$TOOL" deploy -n; has "🐛"; has "page"; has "stamp="
is "nothing uploaded" '[ -z "$(ls "$T/www")" ]'

cat > "$T/hook_forgets" <<'EOF'
page() { echo hi > "$1/index.html"; }
EOF
new_app "$T/hook_forgets"
run "a hook wo version.json is refused" 1 "$TOOL" deploy; has "version.json"; is "nothing uploaded" '[ -z "$(ls "$T/www")" ]'

# ── ship ──
new_app
run "ship dry" 0 "$TOOL" ship 0.3.0 -n
has "wd bump 0.1.0 ➡ 0.3.0"; has "no bump · no tag"; is "nothing uploaded" '[ -z "$(ls "$T/www")" ]'
is "no bump" 'grep -q "\"0.1.0\"" android/app/build.gradle.kts'; is "no tag" '[ -z "$(git tag)" ]'

echo x > dirty.txt
run "ship refuses a dirty tree" 1 "$TOOL" ship; has "uncommitted"
rm dirty.txt; git commit -q --allow-empty -m local-only
run "ship refuses unpushed commits" 1 "$TOOL" ship; has "push 1st"
git push -q origin main

run "ship as it stands" 0 "$TOOL" ship
has "shipped v0.1.0"; has "no GitHub release"
is "apk + page + version.json" '[ -f "$T/www/demo-0.1.0.apk" ] && [ -f "$T/www/index.html" ] && grep -q "\"version\":\"0.1.0\"" "$T/www/version.json"'
is "tag pushed" 'git ls-remote --exit-code origin refs/tags/v0.1.0 >/dev/null'
is "notes i th tag" 'git tag -l -n9 v0.1.0 | grep -q "a note 4 0.1.0"'
is "what's new on th page" 'grep -q "<li>a note 4 0.1.0</li>" "$T/www/index.html"'

run "same version twice" 1 "$TOOL" ship; has "alr shipped"
run "older version" 1 "$TOOL" ship 0.0.9; has "≤ last shipped"
run "not a version" 1 "$TOOL" ship 1.2
run "ship patch" 0 "$TOOL" ship patch
has "0.1.0 ➡ 0.1.1"; has "shipped v0.1.1"
is "bump committed + pushed" 'grep -q "\"0.1.1\"" android/app/build.gradle.kts && [ "$(git log -1 --format=%s)" = v0.1.1 ] && [ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ]'
is "tree clean aftr ship" '[ -z "$(git status --porcelain)" ]'
"$TOOL" deploy >/dev/null 2>&1; "$TOOL" deploy >/dev/null 2>&1; sleep 0.05
is "2 DEV builds aftr v0.1.1 = 0.1.3" 'grep -q "\"version\":\"0.1.3\"" "$T/www/dev/version.json"'
run "bare ship = th live DEV's number" 0 "$TOOL" ship; has "0.1.1 ➡ 0.1.3"; has "shipped v0.1.3"
"$TOOL" deploy >/dev/null 2>&1
run "ship minor counts fr th highest out (DEV 0.1.4)" 0 "$TOOL" ship minor -n; has "➡ 0.2.0"
run "ship patch is nvr lower than a DEV build out" 0 "$TOOL" ship patch -n; has "➡ 0.1.5"
run "0.10.0 > 0.9.0 (not string order)" 0 bash -c '"$0" ship 0.9.0 >/dev/null 2>&1 && exec "$0" ship 0.10.0' "$TOOL"; has "shipped v0.10.0"

rm -f "$T/www/index.html"
run "page only, dry = no upload" 0 "$TOOL" ship -p -n
has "nothing uploaded"; is "no page" '[ ! -e "$T/www/index.html" ]'
run "page only" 0 "$TOOL" page
has "page re-rendered 4 v0.10.0"; is "page back" 'grep -q "Download demo 0.10.0" "$T/www/index.html"'
is "apk not touched" '[ -f "$T/www/demo-0.10.0.apk" ]'

new_app; echo 'SHIP_GUARD=demo_guard; demo_guard() { echo "tsts red"; return 1; }' >> bin/lib.sh; git commit -qam guard; git push -q origin main
run "ship guard stops b4 th bump" 1 "$TOOL" ship minor
has "tsts red"; is "no bump · no build" 'grep -q "\"0.1.0\"" android/app/build.gradle.kts && [ ! -s "$STUB_LOG" ]'

new_app; printf 'NOTES=no_notes; no_notes() { :; }\n' >> bin/lib.sh; git commit -qam nonotes; git push -q origin main
run "no release notes ➡ no ship" 1 "$TOOL" ship minor; has "no release notes"; is "no bump" 'grep -q "\"0.1.0\"" android/app/build.gradle.kts'

new_app; echo "RELEASE_KEY=$T/none.properties" >> bin/lib.sh; git commit -qam key; git push -q origin main
run "release key missing" 1 "$TOOL" ship -n; has "no release key"
touch "$T/none.properties"
run "apk not signed by th release key" 1 "$TOOL" ship -n; has "not th release key"; is "nothing uploaded" '[ -z "$(ls "$T/www")" ]'

# 🔒 update_test + th heavy lock (m8 #780: a deploy started under `flock <lock>` waited 4 its own parent, 4 good)
UT=$KIT/tool/update_test; export HEAVY_LOCK=$T/heavy.lock; : > "$HEAVY_LOCK"
run "lock free ➡ taken" 0 python3 "$UT" --lock-only; has "is ours"
run "lock: started under flock ➡ goes on under th parent's lock, no wait" 0 timeout 20 flock "$HEAVY_LOCK" python3 "$UT" --lock-only; has "thru th parent"; has "wo th outer flock"
run "lock: thru a deploy-like chain o shells too" 0 timeout 20 flock "$HEAVY_LOCK" bash -c 'bash -c "python3 \"\$0\" --lock-only" "$0"' "$UT"; has "thru th parent"
run "lock: under flock --close ➡ stops at once, says y" 1 timeout 20 flock --close "$HEAVY_LOCK" python3 "$UT" --lock-only; has "WITHOUT th outer flock"
flock "$HEAVY_LOCK" sleep 6 & holder=$!; sleep 0.5      # (a kill o flock wd leave its `sleep` holding th lock ➡ wait it out)
run "lock held by anoth job ➡ th wait ends red, not endless" 1 env HEAVY_WAIT_S=2 timeout 20 python3 "$UT" --lock-only; has "waited 2 s"; has "fuser"
run "lock: a wait th gets th lock i time goes on" 0 timeout 20 python3 "$UT" --lock-only; has "is ours"
wait "$holder" 2>/dev/null
run "lock free again ➡ taken" 0 timeout 20 python3 "$UT" --lock-only; has "is ours"
unset HEAVY_LOCK

fi
if [ "$part" != base ]; then
# ── 🛡️ signing key + live gate ── real apks (aapt2 + apksigner, ~1 s each), 2 throw-away keys, no fakes
SDK=${REAL_SDK:-$HOME/Android/Sdk}; JDK=${REAL_JDK:-$HOME/.local/opt/jdk21}
BT=$(ls -d "$SDK"/build-tools/*/ 2>/dev/null | sort -V | tail -1); JAR=$(ls -d "$SDK"/platforms/*/ 2>/dev/null | sort -V | tail -1)android.jar
if [ ! -x "${BT}apksigner" ] || [ ! -f "$JAR" ] || [ ! -x "$JDK/bin/keytool" ]; then
    skip=0; name="gate"; OUT=""; no "no Android SDK / JDK here ➡ th gate is untested (REAL_SDK · REAL_JDK)"
else
    export APPKIT_ANDROID_HOME=$SDK APPKIT_JAVA_HOME=$JDK CHECK_WAIT=0
    PATH="$JDK/bin:$PATH"
    K=$T/keys; mkdir -p "$K"
    for k in good evil; do keytool -genkeypair -keystore "$K/$k.jks" -storepass android -keypass android -alias a -keyalg RSA -dname "CN=$k" -validity 9999 2>/dev/null; done
    # mk KEY CODE APPID FILE
    mk() {
        local d; d=$(mktemp -d "$K/mk.XXXX")
        printf '<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="%s" android:versionCode="%s" android:versionName="0"><application/></manifest>' "$3" "$2" > "$d/AndroidManifest.xml"
        "${BT}aapt2" link -o "$4" -I "$JAR" --manifest "$d/AndroidManifest.xml" --min-sdk-version 26 --target-sdk-version 35
        [ "$1" = none ] || "${BT}apksigner" sign --ks "$K/$1.jks" --ks-pass pass:android "$4"
    }
    A=org.example.demo
    mk good 5 $A.dev "$K/g5.apk"; mk good 6 $A.dev "$K/g6.apk"; mk evil 5 $A.dev "$K/e5.apk"; mk evil 6 $A.dev "$K/e6.apk"
    mk good 6 org.oth.app.dev "$K/oth.apk"; mk none 6 $A.dev "$K/nosig.apk"; mk good 5 $A "$K/s5.apk"; mk good 6 $A "$K/s6.apk"; mk evil 6 $A "$K/se6.apk"
    cert() { "${BT}apksigner" verify --print-certs "$1" | sed -nE 's/.*SHA-256 digest: //p' | head -1; }
    GOOD=$(cert "$K/g5.apk"); EVIL=$(cert "$K/e5.apk")
    name="cert reader wo SDK = apksigner"; is "same digest" '[ "$(python3 "$KIT/tool/apkcert.py" "$K/g5.apk")" = "$GOOD" ] && ! python3 "$KIT/tool/apkcert.py" "$K/nosig.apk" 2>/dev/null'

    # gated app: gradle stub hands over $STUB_APK · th "server" = a folder
    new_gated() {
        new_app; : > "$K/app.keystore"
        printf 'SIGN_KEY="%s"\nSIGN_CERT=%s\n' "$K/app.keystore" "$GOOD" >> bin/lib.sh
        cat >> android/gradlew <<'EOF'
[ -z "${STUB_APK:-}" ] || cp "$STUB_APK" "$d/app-$kind.apk"
EOF
        git commit -qam gate; git push -q origin main
    }
    # live APK SUB: put it "online" as version 0.0.1
    live() {
        local d="$T/www${2:+/$2}" id; mkdir -p "$d"; cp "$1" "$d/demo-0.0.1.apk"; echo old > "$d/index.html"
        id=$("${BT}aapt2" dump badging "$1" | sed -nE "1s/.*versionCode='([0-9]+)'.*/\1/p")
        printf '{"version":"0.0.1","code":%s,"apk":"demo-0.0.1.apk","sha256":"%s","mb":1}\n' "$id" "$(sha256sum "$1" | cut -d' ' -f1)" > "$d/version.json"
    }
    old_live() { grep -q '"version":"0.0.1"' "$T/www${1:+/$1}/version.json" && [ "$(cat "$T/www${1:+/$1}/index.html")" = old ]; }

    new_gated; live "$K/g5.apk" dev
    run "gate: right key updates" 0 env STUB_APK="$K/g6.apk" "$TOOL" deploy
    has "gate ✔️"; has "versionCode 5 ➡ 6"; has "live ✔️"; is "gradle got th key file" 'grep -q -- "-PsignKey=$K/app.keystore" "$STUB_LOG"'

    is "page names its key" 'grep -q "signing key <code>${GOOD:0:8}</code>" "$T/www/dev/index.html"'
    # th page's script, run w an address like th app opens: same key · anoth key · junk
    pagejs() { node -e 'const s=/<script>([\s\S]*?)<\/script>/.exec(require("fs").readFileSync(process.argv[1],"utf8"))[1]; const e={textContent:"(as is)"}; new Function("location","document",s)({hash:process.argv[2]},{getElementById:()=>e}); console.log(e.textContent)' "$T/www/dev/index.html" "$1"; }
    if command -v node >/dev/null; then
        run "page: same key" 0 pagejs "#v=1.2.0&k=${GOOD:0:8}"; has "Installed: 1.2.0"; has "Same key"; hasnt "refuses"
        run "page: anoth key" 0 pagejs "#v=1.2.0-dev.1224.0539&k=${EVIL:0:8}"; has "Android refuses"; has "${EVIL:0:8}"; hasnt "Same key"
        run "page: key unknown ➡ no verdict" 0 pagejs "#v=1.2.0"; has "key ?"; hasnt "Same key"; hasnt "refuses"
        # old copy o th page i a browser cache: server says anoth version ➡ 1 reload, not a loop · same version ➡ none
        stale() { node -e 'const s=/<script>([\s\S]*?)<\/script>/.exec(require("fs").readFileSync(process.argv[1],"utf8"))[1]; let n=0; const m={}; const st={getItem:k=>m[k]??null,setItem:(k,v)=>{m[k]=v}}; const go=()=>new Function("location","document","fetch","sessionStorage",s)({hash:"",reload(){n++}},{getElementById:()=>({})},async()=>({json:async()=>({version:process.argv[2]})}),st); go(); setTimeout(()=>{go(); setTimeout(()=>console.log("reloads "+n),20)},20)' "$T/www/dev/index.html" "$1"; }
        run "page: old copy reloads once" 0 stale 9.9.9; has "reloads 1"
        run "page: current copy stays" 0 stale "$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["version"])' "$T/www/dev/version.json")"; has "reloads 0"
        run "page: junk ➡ as is" 0 pagejs "#v=<img src=x>&k=zz"; has "(as is)"
    fi

    new_gated; live "$K/g5.apk" dev; rm "$K/app.keystore"
    run "gate: key file gone ➡ no build" 1 env STUB_APK="$K/g6.apk" "$TOOL" deploy
    has "signing key missing"; is "nothing built, nothing uploaded" '[ ! -s "$STUB_LOG" ] && old_live dev'
    run "gate: key file gone ➡ no ship" 1 "$TOOL" ship minor; has "signing key missing"; is "no bump" 'grep -q "\"0.1.0\"" android/app/build.gradle.kts'

    new_gated; live "$K/g5.apk" dev
    for c in "e6:wrong key refused:wrong signing key" "nosig:unsigned refused:no valid single signature" "g5:same versionCode refused:versionCode 5 ≤ live 5" "oth:oth app id refused:app id org.oth.app.dev"; do
        IFS=: read -r f n m <<<"$c"
        run "gate: $n" 1 env STUB_APK="$K/$f.apk" "$TOOL" deploy; has "$m"; is "old page still live, no new apk" 'old_live dev && [ "$(ls "$T/www/dev"/*.apk | wc -l)" = 1 ]'
    done
    run "gate: wrong key also not i a dry run / on th local fon page" 1 env STUB_APK="$K/e6.apk" "$TOOL" deploy -n; has "wrong signing key"

    # th @1219 state: live DEV hs th wrong key, th right one is back
    new_gated; live "$K/e5.apk" dev
    run "gate: live hs anoth key ➡ refused, names --heal" 1 env STUB_APK="$K/g6.apk" "$TOOL" deploy; has "--heal $EVIL"; is "old page still live" 'old_live dev'
    run "gate: --heal w a wrong cert refused" 1 env STUB_APK="$K/g6.apk" "$TOOL" deploy --heal "$GOOD"; is "old page still live" 'old_live dev'
    run "gate: --heal can't let a wrong key out" 1 env STUB_APK="$K/e6.apk" "$TOOL" deploy --heal "$EVIL"; has "wrong signing key"
    run "gate: --heal wo a cert" 1 "$TOOL" deploy --heal; has "64 hex"
    run "gate: --heal w th live cert" 0 env STUB_APK="$K/g6.apk" "$TOOL" deploy --heal "$EVIL"; has "must uninstall once"

    new_gated; live "$K/g5.apk" dev; echo '{broken' > "$T/www/dev/version.json"
    run "gate: live json unreadable = no" 1 env STUB_APK="$K/g6.apk" "$TOOL" deploy; has "can't read a live version.json"
    new_gated; live "$K/g5.apk" dev; echo x >> "$T/www/dev/demo-0.0.1.apk"
    run "gate: live apk ≠ its sha = no" 1 env STUB_APK="$K/g6.apk" "$TOOL" deploy; has "can't read wh is live"
    run "check sees it too" 1 "$TOOL" check; has "don't fit together"
    new_gated
    run "gate: nothing live needs -y" 1 env STUB_APK="$K/g6.apk" "$TOOL" deploy; has "rerun w -y"
    run "gate: 1st upload w -y" 0 env STUB_APK="$K/g6.apk" "$TOOL" deploy -y

    # ship = same gate, no --heal
    new_gated; live "$K/s5.apk"
    run "ship: wrong key refused" 1 env STUB_APK="$K/se6.apk" "$TOOL" ship; has "wrong signing key"; is "no tag, old page" '[ -z "$(git tag)" ] && old_live'
    run "ship: hs no --heal" 1 "$TOOL" ship --heal "$EVIL"
    run "ship: right key" 0 env STUB_APK="$K/s6.apk" "$TOOL" ship; has "shipped v0.1.0"
    run "check: both live channels ok" 0 "$TOOL" check; has "live ✔️"; has "no DEV channel"

    # update tst: a cmd fr lib.sh · red = nothing goes out
    new_gated; live "$K/g5.apk" dev; printf 'UPDATE_TEST=demo_ut; demo_ut() { echo "ut: $*"; return "${UT_RC:-0}"; }\n' >> bin/lib.sh; git commit -qam ut
    run "update tst red ➡ no upload" 1 env UT_RC=1 STUB_APK="$K/g6.apk" "$TOOL" deploy; has "update tst red"; is "old page still live" 'old_live dev'
    run "update tst green ➡ upload" 0 env STUB_APK="$K/g6.apk" "$TOOL" deploy; has "ut: --apk "; has "--app org.example.demo.dev"

    # upload arrives broken ➡ th old page comes back by itself, no tag
    printf 'publish_done() { echo cut > "$T_WWW/$(ls -t "$T_WWW" | grep "\\.apk$" | head -1)"; }\n' > "$T/hook_cut"
    new_gated; live "$K/g5.apk" dev; cat "$T/hook_cut" >> bin/lib.sh; git commit -qam cut
    run "post-ck red ➡ rolled back" 1 env T_WWW="$T/www/dev" STUB_APK="$K/g6.apk" "$TOOL" deploy; has "is back on 0.0.1"; is "old page + json live" 'old_live dev'
    run "…and th channel is healthy again" 0 bash -c '. bin/lib.sh; . "$1"; WEB="$2"; live_check "$WEB/dev/"' _ "$KIT/tool/apptool.sh" "file://$T/www"
    new_gated; live "$K/s5.apk"; cat "$T/hook_cut" >> bin/lib.sh; git commit -qam cut; git push -q origin main
    run "ship: post-ck red ➡ rolled back, no tag" 1 env T_WWW="$T/www" STUB_APK="$K/s6.apk" "$TOOL" ship; has "not tagged"; is "old page + json live, no tag" 'old_live && [ -z "$(git tag)" ]'
fi
fi

name="all cases"; skip=0; OUT=$(ls "$TMPDIR")
is "no tmp dir leaked by any run (good · refused · died)" '[ -z "$OUT" ]'

echo
if [ "$fail" = 0 ]; then echo "✔️ apptool: $pass checks green"; else echo "❌ apptool: $fail red · $pass green"; exit 1; fi
