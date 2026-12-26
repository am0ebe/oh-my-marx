---
tags: [wiki, reference]
---
# ☭ omm — wiki entry
_Oh My Marx: Kapital Bd.1 as bible-style Android app · Kotlin + Compose · @1106_
_entry page = click-thru start · details live i th linked files · design + decisions ➡ [🔗 notes.md](notes.md) · board ➡ [🔗 todo_omm.md](todo_omm.md) · public (EN) ➡ [🔗 README.md](README.md)_

## 🧩 big picture
- **offline app**: whole book i th APK (`android/app/src/main/assets/content/*.json`) · built by th Python pipeline `bin/` + local ollama
- **2 apps on th fon**, side by side, own data each:
  - **Oh My Marx** (`de.strix.marxversion`) = stable · friends
  - **Oh My Marx DEV** (`….dev`) = evy dev build · QA
- **2 channels on th VPS** (`/srv/www/oh-my-marx`):
  - `scagent.de/oh-my-marx/` = download page + apk + `version.json` · short link `scagent.de/omm`
  - `…/dev/` = small DEV page (1 apk link + version.json)
- **online bits**: update banner (reads `version.json`) · omm_api counter · Matrix (comments + 👥 Kreise) ➡ server side = ops ([🔗 server/SERVICE.md](server/SERVICE.md))

## 🔢 versions — how th number works
- **1 number**: `val appVersion = "x.y.z"` i `android/app/build.gradle.kts` = th **last shipped** release
- 🚫 nvr bump by hand: `bin/ship.sh` = th number o th live DEV build (th one 🦠 ok-ed) · `X.Y.Z` = exactly that one · `minor` / `major` = a bigger step, fr th highest number out ➡ commits + pushes + ships
- dev build = last number out + 1, automatic (#747, kit D-011): 1.2.0 ➡ 1.2.1 ➡ 1.2.2 · no date, no `-dev`
  - 1 number line 4 both ➡ stable hs gaps (1.1.0 ➡ 1.2.4) = normal
- `versionCode` = minutes since 2026-01-01 ➡ evy build counts as newer · dev ⬄ stable nvr a downgrade err
- 🆕 updater (`data/Update.kt` + `notify/UpdateWorker.kt`, D-021/023) Obtainium dropped @1205 (D-102), only th in-app updater: browser/adb/any non-store installer ➡ notif ➡ DL + 1 confirm, then WE r installer ➡ Android 12+ silent · stores ➡ nothing · DEV app reads `dev/version.json` · DEV ⚙️ "🧪 bg update check now · installer: X" = tst hook

## 🌊 release wflo
1. code ➡ `bin/deploy.sh` (`-a` = + wireless adb now) ➡ fon: DEV app ➡ notification / banner ➡ **Install**
2. QA on th fon ➡ [🔗 notes.md § 🧪 QA checklist](notes.md) ➡ fix ➡ back 2 step 1
3. new/changed UI strings? ➡ `bin/translate.py --only ui` (~1 min)
4. `Release("0.9.0", …)` on top o `ui/Changelog.kt` (= in-app + GitHub + page notes via `bin/notes.py`)
5. commit + push ➡ CI ✅ ➡ `bin/ship.sh minor` ➡ bump + tag + page + GitHub release
   - ⚠️ th bump commit's own CI runs AFTR th ship ➡ `ciwait main <sha>` · red flake ➡ fj token can't dispatch (401) ➡ comment-only `.kt` commit re-runs it (#641)
6. 📣 friends: `scagent.de/omm`

## 🌐 download page (`bin/lib.sh` `page()`)
- APK + in-app update only (Obtainium dropped @1205) · APK tabs **Stable | 🧪 Dev** (Dev tab reads `dev/version.json` live) · build-it-urself tabs GitHub | Forgejo (brand icons, `bin/icons/` = Simple Icons CC0, inline)
- 📣 share = 1 btn ➡ panel (`<dialog>`, fon + PC): Fediverse (Share₂Fedi) · Bluesky · Telegram · Reddit · mail · WhatsApp (last) · copy link · QR (`qrencode` at render) · "More apps…" = native sheet, touch only (Signal/Matrix go thru it, no web share URL)
- what's new = newest version open + "Older versions" fold · no emoji · same i th app (⚙️)
- 🃏 link preview = `bin/og.png` (1200×630, OG + Twitter tags) ➡ th card Signal / Telegram / Mastodon show = th real viral lever
- 🤖 agents: `llms.txt` + JSON-LD `MobileApplication` + `version.json` · static, no JS needed 4 content
- `/dev/` = small page 4 th DEV app (1 apk link)
- `/k/?c=CODE` = Kreis invite (`bin/kreis.html`) · `/b/?v=13,105` = shared ¶, readable wo th app (`bin/book.html` + `bin/book_web.py` chapter json, #646) · both re-uploaded by `lib.sh publish_done` on evy publish (ship · `ship.sh -p` · deploy)
- 😇 page emoji = `EMO` i `bin/lib.sh` (was ☭, D-093 💬 🦠 pick) · favicon = app icon PNG · ⚠️ `ship.sh -p` = LIVE · preview = local `page()` (recipe i lib.sh)
- 🕰️ **history (Obtainium dropped @1205, kit D-007; `oblink` + deploy guard removed, stamp stays, harmless)** · **Obtainium trap — solved @1107**: pasting th bare URL ➡ HTML source w/o version regex ➡ "version" = hash o th APK's **1st 1024 bytes** (Obtainium src `checkPartialDownloadHash`) = AGP's app-metadata entry + library dex ➡ was identical evy build ➡ nvr an update
  - fix 1 (any entry, even defaults): `ommStamp` i `app/build.gradle.kts` writes version into that 1st zip entry ➡ CRC i th zip header changes per build · `deploy.sh` fails if th 1st KiB = live (guard)
  - fix 2 (real versions): th page's ➕ buttons carry regex `OhMyMarx-(.+)\.apk` + `$1` (`oblink` i `bin/lib.sh`) · ➕ re-import = same id ➡ **overwrites** th old entry (no delete needed) · `deploy.sh --qr` = QR o /dev/ + raw link
  - deeplinks (Obtainium `home.dart`): `obtainium://app/<json>` import · `obtainium://refresh?id=PKG` = check now

## ⭐ most important parts
| part | Y it matters | doc |
|---|---|---|
| signing key (`~/.android/omm.keystore`, cert pinned i `bin/lib.sh`, [D-120](adr.md)) | lose it ➡ friends can't update (uninstall = data gone) | [🔗 notes.md § 🔑 keystore](notes.md) |
| `appVersion` + Changelog.kt | th banner only sees a NEW version | ⬆ § 🔢 |
| content pipeline `bin/` | th book itself · re-run order matters | [🔗 notes.md § 🔄 pipeline](notes.md) |
| `ship.sh` guards | tag = exactly th shipped code | `bin/ship.sh -h` |

## 🔑 passwords · tokens
- 🔐 **hu-held**: keystore ➡ symlink ➡ `~/dotfiles/secrets/android/omm.keystore` (ST, git-ignored) + key-mg copy · `gh` auth (GitHub releases)
- 🤖 **box-minted**: Matrix registration token ➡ `android/omm.properties` (git-ignored) ➡ BuildConfig · missing = comments off

## ⌨️ most important cmds
```sh
bin/deploy.sh -a                          # 🧪 dev build ➡ /dev + install over wireless adb
bin/ship.sh                               # 📦 release (clean + pushed tree, new version)
bin/ship.sh -p                            # re-render only th download page
bin/translate.py --only ui                # new UI strings ➡ it es pt zh ar
bin/translate_full.py --stats             # whole-book translation coverage
bin/translate_full.py --export            # ➡ assets full_<lang>.json (aft any re-translation)
(cd android && ./gradlew testDebugUnitTest)
```

## 🔧 scripts
- full list w 1 line each ➡ `bin/deploy.sh -h` (bottom) · pipeline order ➡ [🔗 notes.md § 🔄 pipeline](notes.md)

## 🧹 maintenance
- auto: `deploy.sh`/`ship.sh` keep th newest 3 apks per dir on th VPS · GitHub releases keep evy version
- on u: QA b4 ship · triage feedback (in-app ➡ priv inbox · `omm@scagent.de` · GitHub issues) ➡ [🔗 notes.md § feedback](notes.md)

## 🛠️ install · restore
- build fr src ➡ [🔗 README § Build it yourself](README.md#build-it-yourself)
- new box: JDK 21 at `~/.local/opt/jdk21` · Android SDK `~/Android/Sdk` (paths i `bin/lib.sh`) · keystore symlink (⬆ 🔑) · `ssh vps` works · `gh auth login`

## 📚 deep docs
| wh | file |
|---|---|
| concept · decisions · research | [🔗 notes.md](notes.md) |
| raw idea | [🔗 plan.md](plan.md) |
| lessons 4 th nxt app (reuse · do differently · shared-code candidates) | [🔗 app_lessons.md](app_lessons.md) |
| chapter map (MEW pages) | [🔗 kapital_toc.md](kapital_toc.md) |
| server side | [🔗 server/README.md](server/README.md) · [🔗 server/SERVICE.md](server/SERVICE.md) |
