# eos appkit — resume log · newest on TOP
_1 block per /eos · written by /eos § 3 · todo keeps 1 line: `▶ resume ➡ eos.md`_

## 261229 · #804 (omm crew) · 0.8.0: a tapped Install alw asks · update_test walks real paths · save i Downloads
- **at** · [adr D-015](adr.md#d-015) · tag `v0.8.0` · proven fr omm: DEV fr 6 builds on Android 17 QPR2, stable fr all 16 public releases on Android 15 · new: `--save NAME` · `--avd a,b` = side by side · `Update.noteVersion / arrivedFrom / reportMail` · `appkit.rescue.saveToDownloads + readCapped`
- **▶ NEXT** · cali: `subtree pull` ➡ `noteVersion(this)` aftr `init` ➡ btn words "Save my data" + "Bring it back" ➡ `--save <file start>` + `--avd omm35,omm372` i its `UPDATE_TEST`
- **⚠️** · GrapheneOS itself = no emulator image ➡ 1 tap on 🦠's fon = th only proof

## 261227 ~23:00 · #793 (cali crew) · 0.7.1: update_test names its case 4 th data script
- **at** · tag `v0.7.1` on origin · `UPDATE_CASE` i th env o `--data CMD` + th script's last line i th log ([adr D-014](adr.md#d-014)) · test_apptool 234 ✔️ · cali plugged `core/rescue` in (cali adr D-210, 13 tables, its own 15 tsts + emulator) ➡ nothing found i th kit's rescue
- **▶ NEXT** · omm pulls 0.7.1 on its nxt kit pull (nothing 2 change there: a script th ignores th variable works as b4)

## 261227 late · #791 (omm crew) · 0.7.0: core/rescue
- **at** · tag `v0.7.0` on origin · module `:rescue` ([adr D-013](adr.md#d-013) · [plug it in](core/rescue/README.md)) · 31 tsts, run fr omm (`cd ../omm/android && ./gradlew :rescue:testDebugUnitTest`) · test_apptool 234 ✔️ · omm pulled it
- **▶ NEXT** · cali plugs it in (via M8) ➡ wh it finds = fix here 1st
- **⚠️** · file names on phones (`_good.db` · `_rescue.txt` · `.broken-` · `.kept-`) nvr change

## 261211 12:5x · #567 Obtainium out of shipped files ➡ v0.3.0
- **at** · tag `v0.3.0` on origin (apptool 0.3.0, adr D-008) · `grep -rni obtainium core templates tool README.md` = only th `hasnt` page guard · test_apptool 110 ✔️ · cali alr pulled 0.3.0 (0 callers, per cali refl @1211)
- **▶ NEXT** · wait 4 🦠 on dc_1129 Q1-4 · nothing 🤖 i 🔵
- **👤 🦠** · dc Q1-4 · omm still shows Obtainium i `ui/Changelog.kt` + i18n (omm crew's, relayed via M8 #567 report)
- **⚠️** · UpdateTest fixture (`org.example.installer`) not compiled i th kit itself (no gradle host) ➡ 1st app build aftr pull = th proof

## 261210 14:01 · #559 burn round = dry
- **limit cut** · sesh started @1209 ~19:4x, cut aftr 1st cmd (eos re) · limit txt not visible 2 crew · resume msg @1210 14:01: "Your claude.ai usage limit has reset. Continue the task you were working on when the limit was reached; do not repeat work that is already complete."
- **at** · 🔵 = all 🦠-gated (dc_1129 Q1-4) · Obtainium grep clean (only D-007 notes + tst asserts) · `test_apptool.sh` 110 ✔️
- **▶ NEXT** · same: wait 4 🦠 on dc Q1-4
- **#560 @1210 15:xx** · dry again · trigger re-ck = unchanged (todo 🔵) · GPU-wait: 0 items (appkit hs none)

## 261129 18:xx · #420-425 dc_1129 + BL + 🦠 overview
- **at** · `dc_1129.md` = 4 open Qs + § 💬 kit overview (🦠 asked) · D-005 repo private til 🦠 cks · README § bin ➡ cli_lint 0/0 · lessons +2 § 🔄 · 118 ✔️
- **▶ NEXT** · wait 4 🦠 on dc Q1-4 · Q1 ok ➡ M8 order cali (subtree pull fr Forgejo url + tsts) + omm eos line
- **👤 🦠** · dc Q1 cali/omm relay · Q2 `:testrig` · Q3 chat · Q4 dialog skin · reads § 💬 overview, then public y/n (D-005)
- **⚠️** · 🗣️ kb: mksite html checker flags `{{SRC}}` + `build.gradle.kts` i `templates/README.md` (not relayed beyond todo/report) · `git push` = pre-push trivy DB download ➡ no short timeout

## 261128 18:xx · #385 Forgejo subtree src + #414 BL chew
- **at** · apps' subtree src = Forgejo url (D-004, README § 🔄) · alias `2k` = `./appkit/tool/apptool` (dotfiles ca5750d) · all pushed (d070d9a)
- **▶ NEXT** · nothing 🤖 i 🔵 · 1st thing on a fresh order: re-ck later-item triggers (todo 🔵 sub-line)
- **👤 🦠** · `:testrig` extract now o wait 4 app #3 ❓
- **⚠️** · omm `eos.md:62` + cali `README.md:62` still show th local subtree path (their crews) · cali = 2 kit commits behind (auto-update dflt OFF + silent-fail notif)
