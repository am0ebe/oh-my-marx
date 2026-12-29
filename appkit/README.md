# 🧰 appkit — 1 kit 4 all our Android apps

**What:** everything general fr building our apps, so app #3 starts fr th kit, not fr a copy o app #1. An app = **config** (package · name · page url · key path), no app names inside th kit.
**4 shelves** (pr/appkit D-001): 🔧 [tool/](tool/) ship + deploy · 📄 [templates/](templates/) README + web page · 🪞 [lessons/](lessons/) wh we L'd · 🧩 [core/](core/) shared code (updater · database rescue · chat nxt)
**Status:** active · own git repo `pr/appkit/` since @1122 (#329, lifted fr omm, history kept) · Forgejo `am0/appkit` = origin + apps' subtree src (D-004), private til 🦠 says public · apps vendor it at `<app>/appkit/` (git subtree) ➡ omm ✔️ · cali nxt (#328)
**Stack:** bash (apptool) · Gradle Kotlin DSL · Android lib module (Kotlin, WorkManager, PackageInstaller) · runs on tow (build + upload) + th fon (updater)

## ⚡ adopt it i a new app (5 lines)
1. vendor th kit at `<app>/appkit/`: `git subtree add --prefix appkit ssh://git@git.scagent.de:2222/am0/appkit.git main --squash` (= plain files ➡ public clone + CI build wo extra steps · § 🔄)
2. `android/settings.gradle.kts`: `include(":selfupdate")` + `project(":selfupdate").projectDir = file("../appkit/core/selfupdate")` · catalog: `android-library` plugin (same AGP) · app: `implementation(project(":selfupdate"))`
3. `android/app/build.gradle.kts`: `val appVersion = "0.1.0"` + `extra["appVersion"] = appVersion` + `apply(from = rootProject.file("../appkit/tool/app-version.gradle.kts"))` ➡ `versionCode/versionName = project.extra["appVersionCode"/"appVersionName"]` · `debug { applicationIdSuffix = ".dev" }`
   - `android/gradle.properties`: `org.gradle.daemon.idletimeout=600000` · `org.gradle.jvmargs=-Xmx3g …` · `kotlin.daemon.jvmargs=-Xmx2g -Dkotlin.daemon.options=autoshutdownIdleSeconds=600` ➡ y: idle daemons kept ~8 G 4 hours (dflt 3 h)
4. Kotlin: `class UpdateWorker(c, p) : SelfUpdateWorker(c, p)` · `Update.init(UpdateConfig(web, versionCode, …))` + `scheduleUpdate(this)` i `Application.onCreate` · show `Update.check()` as a banner ➡ ur own dialog (download ➡ `installSession`) · FileProvider `${applicationId}.files` w `<cache-path name="update" path="update/"/>`
5. `bin/lib.sh` = config (`APP FILE PKG WEB DIRS SRC` + optional, § tool) · `bin/deploy.sh` / `bin/ship.sh` = `exec appkit/tool/apptool deploy|ship "$@"` · page + README fr [templates/](templates/) (o ur own `page()`)

Reference app: omm (`bin/lib.sh` · `android/…/notify/UpdateWorker.kt` = its whole config · `ui/UpdateDialog.kt` = its own skin).

---

## 🧩 core/selfupdate — APK self-update (Android lib module `:selfupdate`, pkg `appkit.selfupdate`)
- **wh:** stable app ➡ `<web>/version.json` · DEV app ➡ `<web>/dev/version.json` · on app start + daily (WorkManager) · by installer: browser/adb ➡ notification ➡ th app's dialog ➡ download (sha256) ➡ PackageInstaller (1st update 1 confirm, then silent on 12+ if `auto`) · store ➡ nothing · any oth installer = SELF · in-app updater = th only update path (adr D-007 · D-008)
- **app gives** `UpdateConfig`: `web` · `versionCode/Name` · `dev` · `appName` · `icon` · `worker` (own subclass = own class name, WorkManager keeps finding th job) · `openUpdate/openApp` intents · `de` / `auto` (read th app's settings) · `onReplaced` hook · `prefs/work/sessionName` (🔒 keep once shipped)
- **kit gives** `Update` (check · download · installSession · via · silentOk · devLatest · installError) · `checkAndNotify` · `scheduleUpdate` · `InstallReceiver` + `UpdatedReceiver` + perms (manifest merge)
- **download** (0.4.0, [adr D-009](adr.md#d-009)): retry ×6 + resume (`<apk>.part`, Range) · 404 ➡ current build fr version.json · 1 at a ti · th app's dialog: Install/Retry = `Update.start(ctx, l)` · Later = `Update.stop()` · draw `Update.load` (StateFlow): `Running(dl)` ➡ bar `dl.frac` + `Update.progressText(dl, de)` (MB + ETA) · `Ready(apk)` ➡ `installSession` · `Failed(why)` ➡ `Update.failText(why, de)` + Retry button (+ web page 4 `GONE`/`NO_APK`) · old `download(ctx, l) { frac }` still works (same retry, throws `DownloadFailed`)
- **🔎 a refused install = 1 screenshot** (0.6.0): `Update.details(ctx, latest, apk, err)` = installed ⬄ new version + key (8 chars) · Android's words · show it small + a copy btn · "web page" btn opens `Update.pageWithInstalled(ctx)` ➡ th DEV page compares th keys (`key_note` i ur own `page()`) · ⚙️ shows `Update.key8(ctx)` · **no old offers** (0.6.1): `Activity.onResume` (≥ 30 s apart) + opening th dialog ➡ `latest = Update.refresh(ctx, latest)` (server's answer counts, offline keeps wh u hd) · th DEV page reloads itself when a browser shows an old copy (`key_note`)
- **app keeps** th dialog / banner (its design system) · tsts: kit `UpdateTest` + `DownloadTest` (pure JVM) · app `UpdateWorkerTest` (Robolectric, its config)

## 💾 core/rescue — a damaged database nvr costs th user their data (0.7.0, module `:rescue`, pkg `appkit.rescue`)
- **wh:** Android deletes a damaged SQLite file wo a word ➡ here it's kept, read out, topped up fr a copy o th last start, 1 popup tells ([adr D-013](adr.md#d-013))
- **app gives** `DbRescue("x.db", tables, counts)` = its table list + popup words ➡ **[plug it in: 1 page](core/rescue/README.md)** · tst: `./gradlew :rescue:testDebugUnitTest` fr an app

## 🔧 tool — `apptool` (ship · deploy · page · version)
- `tool/apptool` = CLI (run fr th app root, `-h` evy cmd) · `tool/apptool.sh` = lib (`version_json` · `publish` · `app_version` · `enc` · JAVA_HOME/ANDROID_HOME dflts) · `tool/app-version.gradle.kts` = version scheme (last-shipped `appVersion` · minutes `versionCode` · `-Pdev -PdevBase` names · legacy 1st-entry stamp, harmless)
- **🔢 versions** (0.6.0, [adr D-011](adr.md)): 1 number line · evy DEV build = highest number out + 1 (1.2.0 ➡ 1.2.1 ➡ 1.2.2), no date, no `-dev` · `ship` = th live DEV's number (o `X.Y.Z`) · phones compare `versionCode` only · ⚠️ an app nvr looks 4 `-dev` i its version name ➡ app id ends `.dev`
- **app's `bin/lib.sh`** (sourced): must `APP FILE PKG WEB DIRS SRC` · optional `AUTHOR` · `NOTES` (cmd: notes 4 a version, dflt `bin/notes.py`) · `SHIP_GUARD` (cmd run b4 a bump) · `GH_REPO` (dflt fr SRC) · `GH_REMOTE` (gh) · `MAIN_ACTIVITY` · `ANDROID_DIR` (android) · `MODULE` (app) · `FAVICON` · `TAGLINE FGJ MAIL` (tpl page)
- **optional, dflt = off** (apptool 0.2.0, fr cali #328): `RELEASE_KEY` (.properties outside th repo ➡ `ship -k` makes key + file · ship refuses a debug-signed apk · th app's gradle `signingConfig` reads th same file) · `PUBLIC_GATE=1` (a web dir th is not there yet needs `-y`, ckd b4 th build) · `LOCAL_DIR` + `LOCAL_WEB` (`deploy -p` = a page on this box, tailnet only) · `PUBLISH_HOST` (dflt `vps` · empty = `DIRS` r local folders, 4 tsts) · no git remote `$GH_REMOTE` ➡ ship ends aftr page + tag (no GitHub release)
- **flags** (both cmds): `-n, --dry-run` build + render + list, nothing leaves th box · `-y, --yes-public` · deploy: `-p, --publish` · `-w, --web` · `-s, --status` (= `apptool status`) · `-r -p` = QR o th local page · ship: `-k, --key`
- **🛡️ gate** (0.5.0, [adr D-010](adr.md)) · y: a new signing key nobody noticed = evy phone must uninstall · set i `bin/lib.sh`: `SIGN_KEY` = keystore path · `SIGN_CERT` = its cert's sha256 (`apksigner verify --print-certs <an apk ppl hv>`) · `UPDATE_TEST` = `"python3 appkit/tool/update_test --data <ur script>"` · `UPDATE_OLDER` / `UPDATE_OLDER_DEV` = old apks still online
  - gradle: `val asked = project.findProperty("signKey")?.let { File(it.toString()) }` ➡ missing file = `GradleException`, else `signingConfigs` w it (copy omm's `android/app/build.gradle.kts`)
  - flow: key file there? ➡ build ➡ cert = pinned = live · versionCode > live · app id ➡ `update_test` ➡ upload ➡ look fr outside, red = old page back
  - live DEV hs a wrong key: `deploy --heal <its cert>` (th gate prints it) · nightly: `apptool check`
- **📲 `tool/update_test`**: emulator (AVD `omm35` o `--avd`, a `default` system image = root) · th app's site is faked locally (own CA + hosts entry), old apks run unmodified · `--data CMD` = th app's script `seed|check SERIAL APPID` (0.7.1: it finds th case's name i `$UPDATE_CASE` ➡ can stage sth 4 1 case, cali: a damaged file i `page-apk`, [adr D-014](adr.md#d-014)) · th app opens its update dialog on `--open pop=update` · its red-path texts keep th kit's key words
  - 🚶 0.8.0 ([adr D-015](adr.md#d-015)): + browser ➡ evy version i th app ➡ browser on top · 2nd in-app update still asks · anoth app owns th updates · older copy i a 2nd profile · `--save <file name start>` (app hs btns "Save my data" + "Bring it back") = anoth key ➡ save ➡ uninstall ➡ bring back · `--avd omm372` = Android 17 QPR2
  - app side 0.8.0: `Update.noteVersion(this)` i `Application.onCreate` aft `init` ➡ `arrivedFrom(ctx)` = "updated fr" · refusal: `Update.reportMail(addr, details)` · save: `appkit.rescue.saveToDownloads` (null ➡ `ACTION_CREATE_DOCUMENT`) + `readCapped`
  - 🔒 it takes th box's heavy lock itself (0.6.2, [adr D-012](adr.md#d-012)) ➡ 🚫 nvr `flock /tmp/tow_heavy.lock <deploy>`: it now sees th parent's lock + goes on under it (o stops at once under `flock --close`) · a wait ends red aftr `HEAVY_WAIT_S` (5400 s) · `update_test --lock-only` = only that step
  - its disk-full case also starts th app w 0 bytes free ➡ th app needs a WorkManager error handler, else th library kills it: `Application : Configuration.Provider` w `setInitializationExceptionHandler` + `WorkManagerInitializer` removed i th manifest (copy omm's `MarxApp.kt` + `AndroidManifest.xml`)
- **page hook gets** `$PAGE_URL` = where th page being rendered will live (`$WEB/` · `$WEB/dev/` · `$LOCAL_WEB/`) ➡ links
- **hooks** (optional fns): `page OUT VER APK [dev]` (must call `version_json`, apptool checks) · `publish_dir OUT SUB DIR` · `publish_done OUT SUB` · `tools` (help footer) · a hook must end 0 on evy path (`set -e`) ➡ a cmd th fails prints `🐛 apptool died i <fn>() line N` (0.2.1, D-003)
- **tst:** `tool/test_apptool.sh` (`-v` · `-o WORD` · `-k`) = th real apptool against a throw-away app (fake gradlew · local folders · no network, ~8 s): deploy · ship · page · gate · guards · clean + dirty tree · no tmp leak ➡ run b4 evy commit th touches `tool/`

## bin
_1 row per script: y · wh · `<script> -h` = examples · scripts live i `tool/` (vendored at `appkit/tool/` i evy app)_

| script | y · wh |
|--------|--------|
| `tool/apptool` | 1 ship + deploy 4 all apps · `deploy` DEV build ➡ `<web>/dev/` · `ship` bump ➡ tag ➡ APK + page + version.json · `page` · `version` · bare run = usage |
| `tool/update_test` | a real update on an emulator, old apks ➡ new one, data must survive + red paths · b4 evy upload |
| `tool/apkcert.py` | signing cert's sha256 wo th Android SDK · 4 a CI box |
| `tool/test_apptool.sh` | tst apptool itself, no build / server / fon (~30 s, 2 halves side by side) · `-v, --verbose` · `-o, --only WORD` · `-k, --keep` · run b4 evy commit th touches `tool/` |

## 📄 templates
- [page.sh](templates/page.sh) = dflt download page (`page()`): APK + in-app update · build it yourself · what's new · DEV page
- [README.md](templates/README.md) = app README skeleton, same order · fill `{{…}}`

## 🪞 lessons
- [lessons.md](lessons/lessons.md) = 🔝 8 principles · 🔄 do differently · 📥 inbox (refl ➡ distill: seen i a 2nd app ➡ promote) · [fon_debug.md](lessons/fon_debug.md) = cable-free adb

---

## 📋 wh else is general — in / later / no
| item | shelf | verdict | y |
|---|---|---|---|
| `:selfupdate` (Update · worker · receivers) | 🧩 | ✔️ in | 2nd app (cali) wants it · 🦠 #327: evy app ships w th updater |
| `apptool` deploy · ship · page | 🔧 | ✔️ in | cali copied it @1122 (#326) = 2nd copy |
| `app-version.gradle.kts` | 🔧 | ✔️ in | same copy |
| page tpl · README tpl | 📄 | ✔️ in | 🦠 D-001 · install order = 1 decision 4 all apps |
| lessons (omm app_lessons + cali lessons/fon_debug) | 🪞 | ✔️ in | 🦠 D-001 |
| update dialog UI (Compose) | 🧩 | ⏳ later | needs a skin slot (each app's design system) · logic alr i th kit |
| 💬 **chat (Matrix)** | 🧩 | ⏳ later | big, own step · sketch ⬇ |
| `:testrig` (Robolectric shots harness · prefs reset · design-guard ratchet) | 🧩 | ⏳ later | cali hs its own ShotTest ➡ extract on th 2nd real copy |
| i18n kit (`tr()` + translate `--only ui` + check_langs + hand_fix) | 🧩🔧 | ⏳ later | cali = DE + EN only v1 ➡ no 2nd user yet |
| release notes (`Changelog` `Release(…)` + `notes.py`) | 🔧 | ⏳ later | apptool takes any `NOTES` cmd now · fmt shared when cali ships notes |
| cali's apptool extras: `-n` dry-run · release key (`-k`) · tow page (`deploy -p`) · `-s` status · `-w -y` 1st-public gate | 🔧 | ✔️ in (apptool 0.2.0 @1122, #328) | folded in fr cali · all behind config vars / flags w dflt = off ➡ omm unchanged til it sets them |
| CI (`am0/ci` `app.yml`) | — | ✔️ alr shared | lives i ops |
| matrix_e2e live tst · content pipeline (fetch/split/align/score) · Hooked mode | — | ❌ no | omm-only |

**💬 chat sketch (later, don't extract yet):**
1. `core/matrix` lib module ⬅ omm `data/Matrix.kt` (register w reg token · access token · send/redact/paginate · deactivate + redact-all D-076) + `KreisWorker` poll · app = config (homeserver · reg token · room alias prefix · display-name rules)
2. app keeps UI (Comments sheet · Kreis screen) like th update dialog · tsts: omm `MatrixTest` moves w it, `MatrixLiveTest` stays app (live server)
3. trigger = 2nd app wants chat · open Qs 1st: 1 homeserver 4 all apps? room naming per app · report/mod gate (omm D-073)

## ➕ wh a new extra goes (rule 4 evy app, cali 1st)
_🎯 1 copy o evy general thing · an extra nvr changes wh oth apps do unless they opt in_
- **general** (any app cd want it) ➡ th kit: a flag o subcmd i `tool/apptool` (`-x, --long` on 1 help line) · behaviour behind a `bin/lib.sh` config var whose **dflt = today's behaviour** ➡ apps th don't set it see no change
- **app-only** ➡ th app's `bin/lib.sh`: a hook (`page` · `publish_dir` · `publish_done` · `tools`) · need a new hook point? add `declare -F <hook> >/dev/null && <hook> …` i apptool (no-op 4 oth apps)
- **shared code** ➡ `core/<name>/` lib module, app = 1 config object (like `UpdateConfig`) · app keeps its UI skin
- **lesson** ➡ 1 line i `lessons/lessons.md` § 📥 inbox w src
- cali's extras (#328) ➡ where:
  | extra | goes 2 | config / flag (dflt = no change 4 omm) |
  |---|---|---|
  | dry-run | `apptool ship` + `deploy` | `-n, --dry-run` = build + render, nothing leaves th box |
  | release key | `apptool ship` + app gradle `signingConfig` | `RELEASE_KEY=<jks path>` · empty = debug key (omm today) · `-k, --key` = show/ck it |
  | tow page (tailnet, no adb) | `apptool deploy` | `-p, --publish` ➡ `LOCAL_DIRS` / `LOCAL_WEB` (unset = flag errors) |
  | status | new subcmd `apptool status` (`-s` alias i deploy) | read-only: fon · live versions · local build |
  | public gate (1st upload) | `publish()` | `PUBLIC_GATE=1` ➡ a new web dir needs `-y, --yes-public` once · unset = omm today |
- 🧪 evy kit change: kit tsts (`tool/test_apptool.sh` · `./gradlew :selfupdate:testDebugUnitTest :rescue:testDebugUnitTest` fr an app) + th changing app's full tsts green ➡ push kit ➡ oth apps catch up on their nxt `subtree pull`

## 🔄 kit ⬄ apps (git subtree, src = Forgejo `am0/appkit` · D-004 @1127)
```sh
K=ssh://git@git.scagent.de:2222/am0/appkit.git                   # works on any box w th ssh key
git subtree add  --prefix appkit $K main --squash                 # adopt (once, clean tree)
git subtree pull --prefix appkit $K main --squash                 # get kit updates (kit fix must be pushed 1st)
git subtree push --prefix appkit $K from-<app>                    # fix made inside <app>/appkit/ ➡ a Forgejo branch
cd ~/gopro/go/pr/appkit && git pull origin from-<app> && git push origin main :from-<app>   # ➡ kit main + drop th branch
```
- prefer fixing i `pr/appkit/` 1st ➡ push ➡ `subtree pull` i each app · lift fr omm done @1122 (#329: `git subtree split -P appkit` ➡ `git pull` here ➡ omm `git rm -r appkit` + `subtree add`)

## 🤖 Agents
- **Access:** origin = Forgejo `am0/appkit` (private til 🦠 says public) · apps pull fr it (§ 🔄) · run `./appkit/tool/apptool` fr an app's root (no alias, D-006 · apps' own `bin/` wrappers = th daily path) · `apptool` uploads via `ssh vps` (th app's `DIRS`)
- **Rules:** 0 app names inside th kit (`grep -ri "<app>" core tool templates` = 0) · a change must keep evy vendoring app green · storage names i `UpdateConfig` (prefs · work · worker class) nvr change once an app shipped · push = 🦠 ok-tier like any repo · public = 🦠 1st
- **Truth:** `git log` here · apps: `git log --oneline -- appkit` (last subtree pull) · `appkit/tool/apptool -V` · lookup ➡ [ref.md](ref.md)

## Important places
| what | where |
|------|-------|
| `README.md` | this page — entry point · adopt recipe · extras rule |
| `adr.md` | intent + decisions (D-001 four shelves · D-002 where it lives) |
| `todo_appkit.md` | status board |
| `notes.md` · `ref.md` | working notes · lookup |
| `core/` `tool/` `templates/` `lessons/` | th 4 shelves |
| apps | omm `pr/omm/appkit/` (ref app) · cali `pr/cali/appkit/` (✔️ #328: updater + apptool wrappers, own page hook + own update card) |

## Maintenance
- nothing runs by itself · on us: evy kit change ➡ `subtree pull` i each app + its tsts · lessons inbox ➡ promote when an item shows up i a 2nd app

## Secrets
- none i th kit · signing keys + reg tokens stay i each app's git-ignored files (`~/.android/*.jks` · `android/*.properties`), th kit only reads a path fr config

## More
Part of a personal knowledge base (`go/pr/appkit`). Notes use a compressed shorthand — symbols/abbreviations are explained in `go/pr/kb/abbrev.md`.
