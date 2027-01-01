# todo appkit
▶ resume ➡ [🔗 eos.md](eos.md) (top block)

## 🏔️

## ⏳

## 👀
- 🩹 #597 @1211 apk download survives a bad link ([adr D-009](adr.md#d-009)) · kit `v0.4.1` (0.4.0 = w/o th stop race fix, skip it) · apps wire `Update.start/load/failText/progressText` (Retry + bar + ETA) = omm + cali crews via M8
    - [x] 🤖 `DownloadTest` 20 + `UpdateTest` 17 green · cali 371 + omm 229 unit tsts green on th new kit (scratch clones)
    - [ ] 🦠 DEV app aftr its pull: Install ➡ at ~30 % wifi off (mobile data on) ➡ bar keeps going o "Connection lost — Retry" ➡ Retry = goes on fr ~30 %, not 0

## 🔵
- ⏳ later items (README § 📋): update-dialog UI skin slot · 💬 chat `core/matrix` (sketch) · `:testrig` · i18n kit · release-notes fmt
    - trigger re-ck @1210: unchanged (cali: 0 `values-*` · 0 release notes · omm chat = 1.1, still 1 app)
    - trigger ck @1128: i18n + release notes = cali still hs none (no 2nd user) · chat = open Qs 4 🦠 · dialog = skin slot = design call · `:testrig` = omm `ShotsTest` + cali `ShotTest` both exist, shared part = ~10-line `shot()` ➡ extract now o wait 4 app #3 ❓
    - 🦠 Qs (testrig · chat · dialog · public · cali relay) ➡ [dc_1129.md](dc_1129.md) @1129

## ✔️
- ✔️ @270101 #877 (omm crew) · 📲 0.8.4: `update_test` runs on Android 8 too (`--avd omm26`): no `nsenter` · other cert label · "INSTALL" i caps · SAVE screen · all omm cases green there · cali: its `--data` script uses `stat -c %C` = "?" on Android 8 ➡ copy omm's `label` line (`bin/update_data.py`) b4 using omm26
- ✔️ @270101 #877 (omm crew) · 🩹 0.8.3: `update_test` sets font size back 2 1.0 itself · side by side only w 5 GB free per emulator (3 Androids now) · `apptool ship -p -n` = really dry (uploaded b4) · test_apptool green
- ✔️ @1227 #793 (cali crew) · 📲 `update_test` 0.7.1: th app's data script finds th running case i `$UPDATE_CASE` + its last line shows i th log ([adr D-014](adr.md#d-014)) · cali: page-apk cases = update + damaged file at once · test_apptool 234 ✔️
- ✔️ @1227 #791 (omm crew) · 💾 `core/rescue` 0.7.0: a damaged database is kept, read out, topped up ([adr D-013](adr.md#d-013)) · 31 tsts on a toy schema · omm runs on it · cali: [plug it in](core/rescue/README.md) via M8
- ✔️ @1204 #487 · 🩹 `templates/README.md` 2 links kb's html checker flagged (`{{SRC}}/releases` · `build.gradle.kts`) ➡ bare url (GitHub/Forgejo autolink it aftr fill) + code span · 0 local md links left i th tpl
- ✔️ @1203 · 🔧 [adr D-006](adr.md#d-006) apptool: no shell alias (`2k` ➡ kb ktool) · README refs (2f88b90) · dotfiles line removed, commit = sys roll
- ✔️ @1129 #423 · 📜 README § bin + apptool dflt-ok ➡ cli_lint 0/0 (8103311) · 🪞 lessons distill: 2 promoted ➡ § 🔄 (df6f565) · 118 ✔️ · local only (M8: no push)
    - 🗣️ 4 kb: mksite html checker flags `{{SRC}}/releases` + `build.gradle.kts` i `templates/README.md` (chklinks skips `{`, html check doesn't) ➡ skip `{{` hrefs o th templates/ dir · 🗣️ 4 vibe++: `cli_lint -c appkit` = 0 scripts (kit scripts live i `tool/`, not `bin/`)
- ✔️ @1129 #420 · 🩹 `templates/README.md` dead md link (kb mksite list) ➡ `<…>` dest, renders same · chklinks 0 4 appkit (7d9763e) · 🦠 Qs ➡ dc_1129.md
- ✔️ @1128 moji 🧰 = appkit i `pr/kb/bin/tags.py:19` (kb, 🦠 pick @1123) ➡ stale 🔵 line closed
- ✔️ @1127 #385 · **apps' subtree src = Forgejo url** ([adr D-004](adr.md#d-004)) · README § 🔄 + § adopt · ✔️ `subtree pull` fr url i a scratch cali clone · **alias `2k`** = `./appkit/tool/apptool` (dotfiles `.common.sh`, run fr an app's root ➡ `apptool 0.2.1`)
    - [x] 🤖 `ta 2k` = not found b4 · scratch cali clone: `git subtree pull --prefix appkit ssh://…/am0/appkit.git main --squash` ✔️ + `2k -V` = `apptool 0.2.1` · dotfiles ca5750d (sys roll) · `grep -rn "gopro/go/pr/appkit main"` = 0 i kit
    - [x] 🤖 `git ls-remote origin main` = local main (aftr push)
- ✔️ @1122 #335 (omm crew) · **apps on apptool 0.2.1**: cali ✔️ · omm subtree pull (omm c8d8cf7) ➡ `test_apptool.sh` 118 ✔️ + omm `bin/deploy.sh -n` exit 0 · Forgejo `am0/appkit` = origin, main pushed (ls-remote = e8836e8)
- ✔️ @1122 #335 (cali crew) · **apptool hs a tst + nvr dies silently** ([adr D-003](adr.md#d-003)): `tool/test_apptool.sh` (fake gradlew · local folders · 8 s) · `ERR` trap ➡ `🐛 apptool died i <fn>() line N` · apptool 0.2.1 · 3 lessons ➡ `lessons/lessons.md` § 📥
    - [x] 🤖 `tool/test_apptool.sh` green (118) · case "a hook th dies says where" red wo th trap · omm read-only: `bash -n` + its `bin/lib.sh` hooks read 4 cmds th end ≠ 0
- ✔️ @1122 #328 · cali adopted: in-app updater + shared ship / deploy (apptool 0.2.0 = cali's extras, dflt off) ➡ cali adr D-048
- ✔️ @1122 #329 lift fr `pr/omm/appkit/` ➡ this repo (`git init`, history kept via `subtree split`) · omm vendors it (`subtree add`), 149 unit + lint + py green · D-002 (= omm D-079)
- ✔️ @1122 #327 4 shelves (D-001) laid out: 🔧 `tool/` apptool + app-version · 📄 `templates/` page + README · 🪞 `lessons/` (⬅ omm app_lessons + cali lessons + fon_debug · `pr/cali/app_kit.md` didn't exist) · 🧩 `core/selfupdate` · in / later / no list ➡ README § 📋
