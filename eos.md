# eos omm — resume log · newest on TOP
_1 block per /eos · written by /eos § 3 · todo keeps 1 line: `▶ resume ➡ eos.md`_

## 270102 ~18:30 · 🧱 #924 (M8): a walled agent's patch 4 `bin/notes.py` taken
- **at** · short flags `-w` `-l`, unknown flag o no version = exit 2, flag may stand b4 th version · 133 / 133 script tsts · on `main`, `next` gets it wi th merge (patch applies there too)
- **▶ NEXT** · same as th 2 blocks below (waits on 🦠)
- **👤 🦠** · th ❓ on top o th priv/ file (#921) is still open

## 270102 ~16:40 · 🔍 #921 (M8): words on th web draft read as a stranger
- **at** · `priv/review_web_0102.md` (git-ignored, this repo is public) = 10 rows, old -> new · web's repo + omm's app not touched
- **▶ NEXT** · M8 routes th rows 2 web · omm itself: same as th block below (waits on 🦠's tone ok)
- **👤 🦠** · 1 ❓ on top o th priv/ file
- **⚠️** · not read: th oth case stories + texts inside each art piece / game

## 270102 ~15:00 · ❓ #900 (M8): 30 "Morgen: …?" questions by hand ➡ DEV 1.2.12
- **at** · DEV 1.2.12 live 14:54 = #896 intros + questions (app suite 315 · update tst 36 / 36) · public = 1.1.0 · `next` pushed, worktree `~/.cache/omm/next0102` · y ➡ D-142 i `adr.md` on `next`
- **▶ NEXT** · 🦠 ok's th tone ➡ merge `next` ➡ main, aftr `ship.sh 1.2.10` ran o is dropped · then todo 🔵 top: oth plans' AI texts · questions i 11 langs
- **👤 🦠** · tone o intros + questions ❓ · ship 1.2.10 ❓ · 4 new pictures ❓
- **⚠️** · 5 questions (day 2 · 7 · 9 · 16 · 26) reworded aftr th build ➡ only on `next`, no own build 4 them · deploy fr th worktree, nvr fr main til th merge · script tsts 90 s ➡ 58 s: classes split over 4 `unittest` runs fr `bin/`

## 270102 ~12:10 · 🧛 #896 (M8): download page opens w Marx (draft) + 30 intros read as a stranger
- **at** · branch `next` = 97a20fc, pushed (worktree `~/.cache/omm/next0102`) · page tests 6 · ContentTest 12 + FirstDaysTest 3 green, full app suite not run (only text data changed) · y ➡ D-140 + D-141 i `adr.md` on `next`
- **▶ NEXT** · 🦠 ok's th tone ➡ merge `next` ➡ main, aftr `ship.sh 1.2.10` ran o is dropped · then todo 🔵 top: th 30 teaser Qs by hand
- **👤 🦠** · tone o th intros ❓ (his DEV 1.2.11 shows th wording b4 #896) · ship 1.2.10 ❓ · 4 new pictures ❓ (page still shows th old ones w a chat tab) · 👤 web: copy `~/.cache/omm/draft896/omm/` i2 tow:8040
- **⚠️** · `ship.sh 1.2.10` fr main = page wo th vampire · intros i 9 langs = `_fix` pairs on th cached model answer ➡ rewording DE / EN again = change th pair 2 (`data/i18n/hand_intro.json`), `translate.py` nvr re-asks these 30

## 270102 ~05:50 · 💬 #884 (M8): Marx on screen 1 + 30 intros by hand ➡ DEV 1.2.11
- **at** · DEV 1.2.11 live (update tst 36 / 36), built fr branch `next` (pushed, worktree `~/.cache/omm/next0102`) · public = 1.1.0 · main = still exactly 1.2.10 + docs
- **▶ NEXT** · 🦠 ok's th tone ➡ merge `next` ➡ main, but only aftr `ship.sh 1.2.10` ran o is dropped · then todo 🔵: no. 3 (download page), holiday quotes (19, nxt day w one = 14 Feb), teaser Qs
- **👤 🦠** · tone o th intros + plain words ❓ · still open fr #877: ship 1.2.10 ❓ · 4 pictures ❓
- **⚠️** · `bin/deploy.sh` fr main wd push DEV back 2 th old texts (as 1.2.12) ➡ til th merge deploy fr th worktree · 1 heavy-line turn = `flock … bash ~/.cache/omm/look0102c.sh` (quick tst ➡ suite ➡ apk ➡ shots) · source txts w „quotes" cut th local M's answer (tst `test_start_plan_intros_arrive_whole` catches it i th start plan only)

## 270101 ~23:30 · 📦 #877 (M8): stable 1.2.10 ready, NOT published · update tst runs on Android 8 2
- **at** · `bin/ship.sh 1.2.10` = date + bump + update tst (8 · 15 · 17) + upload + tag, never run 4 real yet (tsts i a throw-away repo + candidate apk tested) · appkit 0.8.4 · why + undo ➡ [D-138](adr.md)
- **▶ NEXT** · 🦠's yes ➡ cmd i [todo](todo_omm.md) 👀 top · aftr: deploylog + tell web: new `img/shots/` 4 th case page + ops #834 (chat switch-off date)
- **👤 🦠** · ship yes? · 4 pictures i th public repo ok? (commit 4e779c3, branch `shots877`, local only: nvr delete it b4 his answer)
- **⚠️** · side worktrees `~/.cache/omm/rel1210` (candidate, `app-release.apk`) + `~/.cache/omm/main877` (empty use) = left, no rm tonight ➡ `git worktree remove` later · heavy line = 4-17 min wait per run · a new Android in th update tst: probe w `~/.cache/omm/walk_877/diag26.py` 1st, 1 look instead o 4 runs

## 270101 ~20:10 · ✔️ #867 + #869 (M8): AR + UR book turns right-to-left · long words get a hyphen · hung test fixed · DEV 1.2.10
- **at** · DEV 1.2.10 live 21:15 (update tst 36 / 36) + release page w amoeba home mark live (0a36064, still v1.1.0) · `/dev/` page gets th mark w th nxt DEV build · CI 1852 ✅ · 1854: all jobs ✅, its notify step still waited 4 a runner · deploylog ×2 · full suite + lint green · looked at on th emulator: AR · UR · EN page turn (mid-turn 2), DE at 1.5× · why + undo ➡ [D-137](adr.md)
- **▶ NEXT** · wh 🦠 says aftr using it · stable = his word
- **⚠️** · #869: my new `PageSideTest` hung th suite 5 h inside tow's heavy lock (`runBlocking { prefs… }` i `@After`) ➡ pref writes i a UI tst = `writePrefs(app.prefs) { … }` (EffectRule.kt) · alw `flock /tmp/tow_heavy.lock timeout --kill-after=30s 30m …` · scripts: `~/.cache/omm/gate867.sh full` ~3 min · `look867.sh [walk867de.sh]` ~3 min · `omm372` is ~1920 px high: swipes start above y 1750, else they hit th tab bar · a big-font walk left `omm372` at 1.5× ➡ update tst red ("Bring it back" below th fold), app was fine ➡ `boot.py` sets it back 2 1.0 at its end now

## 270101 ~13:30 · ✔️ #866 (M8): new screens o 1.2.7-1.2.9 looked at ➡ nothing broken, no build
- **at** · live 1.2.9 apk on th emulator (Android 17) · EN + DE + AR × normal + 1.5× font, 14 screens each + "What's new" aftr a real update fr 1.2.6 · finished plan + day 3 = days written i2 th test db
- **▶ NEXT** · wh 🦠 says aftr using it · then todo 🔵 top: AR + UR book pages turn th German way (old) · stable = his word
- **⚠️** · walk again: `~/.cache/omm/walk_0101/` (`walk3.sh <en|de|ar> <font>` ~80 s · `news.sh` · `sheet.sh`), emulator = `walk_1231/boot.py omm372` under flock · `/tmp` quota full ➡ cmds say exit 1 but ran: write output 2 disk, read it there

## 270101 ~06:45 · ✔️ #865 (M8 on 🦠's word): 5 half sentences back i 13 langs · plan day 3 fr th top · DEV 1.2.9 live
- **at** · 8211f3f · CI 1842 ✅ · 310 app + 127 script tsts · update tst 36 / 36 (Android 15 + 17) · deploylog · why + undo ➡ [D-136](adr.md)
- **▶ NEXT** · wh 🦠 says aftr using it · stable = his word
- **⚠️** · changing a ¶'s `de` / `en` = its audiobook clip goes silent (sha) ➡ glue via `LEADS` + `ld` / `le` · same key 2× i a hand json = th 1st is lost wo a word (`gloss_hand.json`, fixed) · new screens not looked at (only data + tsts)

## 270101 ~06:00 · ✔️ #864 (M8 on 🦠's word): prefaces unticked · left-out spots say so · read a plan again · DEV 1.2.8 live
- **at** · 049a265 · CI 1841 ✅ · 309 app + 124 script tsts · update tst 36 / 36 (Android 15 + 17) · deploylog · why + undo ➡ [D-135](adr.md)
- **▶ NEXT** · wh 🦠 says aftr using it · then todo 🔵 "rest o th #861 walk" (5 half sentences) · stable = his word
- **⚠️** · big generated JSON i th diff ➡ 🦊 sees nothing else: commit th JSON 1st, then `critic -H` · bg job + `; echo rc` = alw "exit 0" ➡ `exit $rc` (`~/.cache/omm/gate864.sh` does it: new tsts ➡ full + lint)

## 270101 ~00:45 · ✔️ #861 (M8): new reader's day 1 ➡ 3 walked + 3 fixes · DEV 1.2.7 live
- **at** · 3b1e1ae · CI 1831 ✅ · update tst 36 / 36 (Android 15 + 17) · deploylog · why ➡ [D-134](adr.md) · 🦠 reads [blast_1231.md](blast_1231.md)
- **▶ NEXT** · wh 🦠 says aftr using it · then todo 🔵 "seen on th #861 walk" (lines + tables left out o th book = 1st) · stable = his word
- **⚠️** · `/tmp` quota full ➡ `TMPDIR=~/.cache/omm/tmp` 4 push / deploy / gradle, output ➡ file on disk, "failed" jobs may hv run fine · walk again: `~/.cache/omm/walk_1231/` (`boot.py omm372 walk.sh` under flock, new.apk next 2 it) · `omm372` screen = 320 × 640 ➡ `wm size` 1st

## 261230 ~23:30 · ✔️ #850 + #852 (M8): web audit, our page fixed + live
- **at** · f6f2782 · CI 1821 ✅ · 1.1.0 download page re-rendered (page only, version.json same) ➡ says th chat ends w th nxt version · 13 languages · EN audiobook · link home · deploylog 23:29 · finds = `pr/web/audit_1230/omm.md`
- **▶ NEXT** · nxt DEV build brings "New in this test build" on `/dev/` by itself · nxt stable: new `img/shots/` i th same ship (now they show th Circle tab) + tell web 2 copy them i2 th case · then th block below
- **👤 🦠** · privacy txt 4 th app: publish `datenschutz.md`? (needs th Impressum pick) ❓ · til then th page hs no privacy link, on purpose
- **⚠️** · returning visitors can see th old page ~1 day (no cache rule on `/oh-my-marx/` ➡ ops' row, `audit_1230/ops.md` nr 5) · old page = `priv/bak_page_1217/` (undo i th deploylog) · `$bye` line i `bin/lib.sh` is 1.1.0 only ➡ dead aftr stable, rm it then

## 261230 ~20:00 · ✔️ #840 = #831 finished (M8): DEV 1.2.6 live
- **at** · 6b1629b · CI 1818 ✅ · update tst 18 / 18 on Android 15 + 17 (chat login · notes · 40-day streak · 2nd plan running, `bin/update_data.py`) · deploylog 19:56 · `chat-last` pushed · cali's review [review_831.md](review_831.md): A B C fixed
- **▶ NEXT** · wh 🦠 says aftr using it · then 🔵 "VI." quote · stable = his word
- **👤 🦠** · unlock numbers 7 / 21 ok ❓ · oth plans' parts 1-8 min: keep light (rec) ⬄ fill 2 10 ❓ · read a finished plan again = new feature ❓ · todo 🏔️ chat block ✂️ ok 2 rm ❓ · `chmod +x` line (todo 🔵)
- **👤 ops #834**, nothing off b4 stable wo chat is out: `matrix` (continuwuity) · Draupnir + its MON alerts · Caddy `/_matrix` + `.well-known/matrix` + `matrix_reg` log + f2b jail · `/oh-my-marx/k/` page · backups · `omm-api` STAYS · old accounts can't be told apart aftr th update ➡ switch-off date soon aftr stable
- **⚠️** · tst th launches MainActivity ➡ `uiApp()` 4 db + prefs (androidx keeps th 1st app) · `gradlew … --tests` only right behind th tst task · shots b4 ⬄ aftr = `priv/img/831_*` · old "b4" build = git worktree `w826` i `/tmp/claude-1000/s/357361354469/scratchpad/` ➡ `git worktree prune` aftr a reboot
- **🗣️** · `LangWalkTest`: Greek i a translation passes if th English screen shows th same words (Marx's own, ¶ 8,13) = a rule made wider, 🦠 / M8 can veto

## 261230 · (done, block above) #831 (M8, 🦠's words: "core = read ~10 min a day") + #826 · code written, cut 4 ctx size
- **at** · #826 = c431a75 (scripts) + d0f2e31 (verse time · splash) · #831 = 1b44c27 · y + rules ➡ [D-129 .. D-133](adr.md) · tag `chat-last` = last code w chat (local, push it) · test state = last line o this block
- **done i code** · chat out wholly + wiped fr th fon (`data/ChatGone.kt`) · streak = plan part only, old Amen days count on · ☭ only at day done, over th star · Home = streak ➡ part ➡ quote · 1 plan ➡ 3 ➡ rest · `30tage` parts 8-9.5 min · privacy txt, README, SERVICE
- **▶ NEXT**, i order
  1. tsts: `gate.sh` + `s831.sh` i th scratchpad (`/tmp/claude-1000/s/357361354469/scratchpad/`, gone aftr a reboot) = targeted ➡ full suite + lint + both apks ➡ shots b4 ⬄ aftr · else by hand under `flock /tmp/tow_heavy.lock` · fix reds (likely: `a11y_baseline` · `LangWalkTest` til translated · `ShotsTest`)
  2. 16 UI strings × 11 langs: `mtool q run --need 21 --ollama -- python3 bin/translate.py --only ui` ➡ `check_langs.py` = 0 (it's red now ➡ CI red b4 that)
  3. look at shots: Home + plan end (`app/build/shots/core_*.png` · `today` · w826's = b4) + splash on th emulator (`emu.sh`: films 2 cold starts, nvr ran)
  4. APK size b4 ⬄ aftr (= th proof) ➡ adr D-130
  5. 🦊 `critic` ➡ push + tag ➡ CI ✅ ➡ `bin/deploy.sh` (1.2.6 · runs th update tst w a chat login i it, takes th lock itself) ➡ deploylog · stable = 🦠's word
  6. ops #834 list: `matrix` (continuwuity) · Draupnir + its MON alerts · Caddy `/_matrix` + `.well-known/matrix` + `matrix_reg` log + f2b jail · `/oh-my-marx/k/` page · backups · `omm-api` STAYS · nothing off b4 stable wo chat is out
  7. docs left: `design_system.md` (nav · comments · Circle · fx) · `fon_sesh_1223.md` ③ · `v1_checks.md` 4-6 + 11 · `chat_*.md` · todo 🏔️ "1.1 = public chat" + chat boxes ➡ flag ✂️ · blast top 5
  8. `git worktree remove` th scratchpad's `w826` (= d0f2e31, th "b4" build)
- **👤 🦠** · unlock numbers 7 / 21 ok ❓ · fill th oth plans' parts 2 10 min 2 ❓ (rec: keep light) · `chmod +x` line (todo 🔵) · `android/omm.properties` + 2 `priv/matrix_e2e_*.json` = unused now
- **📱** his DEV: log = 1.2.5 pulled whole 4×, last 1230 08:30 · no device id ➡ likely, not proven
- **⚠️** · tow OOM @1230 16:30: queued jobs got killed, a killed `flock` left its gradle alive ➡ ck `ps` 4 orphans · 🚫 2nd emulator / browser beside th lock (M8) · changelog top = 1.2.6 PENDING

## 261229 · 🔴 #804 (M8, top prio): updates must just work · DEV 1.2.5 = proof build
- **at** · y + evidence ➡ [D-128](adr.md) · code CI 1794 ✅ · kit 0.8.2 (its adr D-015) · update tst: DEV fr 6 builds on Android 17 QPR2 · stable candidate fr 1.0.0 + 1.1.0 (18 / 18, Android 15) + page apk over all 16 public releases (0.4.0 ➡ 1.1.0), data still there · **live @1229**, gate 36 / 36 on Android 15 + 17, deploylog ✔️
- **▶ NEXT** · his tap ➡ worked: stable ship = his word (`bin/ship.sh`, needs a ⏳ entry on top o `Changelog.kt`: there's none) · refused: read th report's reason line 1st
- **👤 🦠** · Install 1× i omm DEV (1.2.5) · which version does cali DEV show ❓ · prefill our mail address i "Send report" ❓ (repo-guard blocks it as a new line)
- **⚠️** · AVD `omm372` = Android 17 QPR2, new · GrapheneOS itself can't be emulated ➡ his tap is th only proof · 1.2.4 on th fon updates w th OLD code: browser-installed ➡ asks = fine · updated itself b4 ➡ page APK on top once

## 261227 late · ✔️ #791 (M8): notes rescue = kit 0.7.0, omm runs on it · no deploy (same behavior)
- **at** · `appkit/core/rescue` (kit tree = ours) · here only `data/NotesRescue.kt` = table list ([D-126](adr.md)) · kit adr D-013 · 1-page how-to: `appkit/core/rescue/README.md`, its example = cali's 13 tables, ran once against its schema 10
- **▶ NEXT** · fon sheet box 19 (🔍 search) · cali plugs it in (M8 sends it) ➡ its finds = kit fixes 1st, then `subtree pull`
- **👤 🦠** · stable = his word · DEV 1.2.4 on th fon ➡ notes still there?
- **⚠️** · new Room table / column ➡ ck `NotesRescue` list + `clean`, a table not listed nvr comes back · kit module i dev: build it inside `omm/appkit/` (gradle's there), mv 2 th kit, then pull

## 261227 evening · ✔️ #775 + #788 (M8): DEV 1.2.4 live · ¶ th told their neighbour = 0 · notes rescue
- **at** · app code b93c33d · CI 1780 ✅ · update tst 11 / 11 · kit 0.6.2 (tree = kit's) · `bin/slips.py` = 0 · why ➡ [D-124](adr.md) + [D-125](adr.md)
- **▶ NEXT** · (done: rescue ➡ kit, block above) · fon sheet box 19 (🔍 search)
- **👤 🦠** · stable = his word · DEV on th fon ➡ notes still there?
- **⚠️** · big translation run ➡ aftr it `reslip.py --meaning -n` (CI can't see chains) · `reslip.py` leaves th 2nd M loaded 5 min ➡ `ollama stop gemma3:27b` · DB entity change = `DbRescue.read` + `fill` must know old + new columns · deploy = no outer flock, update_test takes th lock itself · 🦊 on a diff w translations: cut at 150 k ➡ `critic -H -o … -f <file>` wo a "#N" i th txt

## 261227 ~14:10 · ✔️ #769 (M8): 13 langs cleaned · DEV 1.2.3 live
- **at** · f4693f5 · CI 1771 ✅ · update tst 11 / 11 · deploylog 14:10 · `bin/slips.py` = 0 (was ~900 spots) · `LangWalkTest` 13 langs = 0 findings · 324 unit · why ➡ [D-123](adr.md)
- **▶ NEXT** · todo 🔵: ~170 ¶ th tell th nxt ¶ twice (rule 1st, then `reslip.py`) · broken `marx.db` kept aside · fon sheet box 19 (🔍 search)
- **👤 🦠** · 1.2.2 / 1.2.3 on his fon ➡ stable = his word · native readers 4 ar · hi · bn · ur ❓ (todo 👀)
- **⚠️** · new UI string ➡ row i `data/i18n/hand_ui.json`, else `check_langs` red · `LangWalkTest` red = label torn / English / wrong script, screen + lang i th message · `translate_full.py` keeps its M 30 min i th GPU ➡ `ollama stop <M>` aftr · 1 suite order differs on CI: notes leak betw tsts

## 261226 ~18:35 · ✔️ #761 (M8): DEV 1.2.2 live · crash hunt done · kit v0.6.1
- **at** · 1a88940 · CI 1761 ✅ · deploylog 18:27 · DEV update tst 11 / 11 · hunt: links · death · rotation · files · 🎧 6 / 6 · 13 langs × 5 tabs · monkey = green · why + list o stale paths ➡ [D-122](adr.md)
- **▶ NEXT** · 🦠: DEV on th fon? (recipe ➡ todo ⏳ #747) · then 🔵: 73 foreign-script spots (re-ask via `2m q`) · broken `marx.db` kept aside · fon sheet box 19 (🔍 search)
- **👤 🦠** · stable ship = his word: 1.1.0 crashes i 中文 on Plans + on a full phone
- **⚠️** · emulator: monkey can leave plane mode on (scripts reset it now) · gradle daemons stop aftr 10 min by themselves · 📮 ops: `Cache-Control: no-cache` 4 `/oh-my-marx/` pages + `version.json`

## 261226 ~15:55 · #747 (M8): DEV 1.2.1 live · kit v0.6.0 · 🦠's fon cause = open
- **at** · fbfd203 · CI 1752 ✅ · update tst DEV 11 / 11 + stable 11 / 11 · probe results i [D-121](adr.md) · wrong-key 1224 apk moved 2 `vps:~/omm-wrong-key/`
- **▶ NEXT** · wh 🦠 says his DEV app's version is ➡ recipe i todo ⏳ #747 · cali lifts kit v0.6.0 (M8) · then th #732 block's NEXT
- **⚠️** · DEV names = 1.2.1, 1.2.2 … · changelog's unshipped top entry needs date `PENDING` · stable `ship` = th live DEV's number

## 261226 ~14:00 · ✔️ #732 (M8): update tst green · DEV 1.2.0-dev.1226.1347 live
- **at** · 78301ab · CI 1749 ✅ · DEV 8 / 8 + stable 10 / 10 on th emulator · deploylog 13:53 · th 05:00 block below = done
- **▶ NEXT** · 🦠 installs it on th fon (1212.1217 ➡ new) ➡ fon sheet · then #727 rest: 🎧 emulator walk · crash hunt redo · fon sheet box 19 (🔍 search) not written yet
- **👤 🦠** · stable ship = his word (1.1.0 dies at start on a full phone, fixed only on DEV)
- **⚠️** · emulator crawls wh th host disk is busy + my gradle daemons hold ~10 G ➡ stop them (by pid) b4 a long run · a deploy = th update tst again, ~5 min

## 261226 ~05:00 · 🔴 #730 signing key (M8, b4 all else) cut by th usage limit: gate built + tsted · update tst written, NVR RUN · no deploy
- **at** · pushed f2701b8 (pt1) + 9f43a55 (pt2) · CI 1734 ✅ = pt2 (covers pt1) · blast top 5 rewritten · fon sheet hs a 🛑 (names th wrong-key build) · local: full suite + lint rc 0 · kit tsts 179 ✔️ (gate half = real signed apks)
  - ① ✔️ gradle signs fr `~/.android/omm.keystore` · deploy + ship stop wo it (both proven by dry run) · 🔑 th file is there since 04:39: my builds signed w it = `20b07726…` = th pin
  - ② ✔️ `appkit/tool/gate.sh` i deploy + ship · on th real live channels: stable = pass · DEV = refused (live = `bf4f7628…`), passes only w `--heal bf4f76289db85ac21740760cbb0783b383ed7a9ee8fe22ef80a7f4ca0d69fd98`
  - ③ ⏳ `appkit/tool/update_test` + `bin/update_data.py` = written, **0 runs** (heavy lock hd 6+ crews i line, I left th line at th cut) ➡ expect bugs: hosts / CA mounts · dialog taps · disk-full case
  - ④ ✔️ post-ck + rollback (tsted w local folders) · `bin/live_check.sh` + `omm-live-check.timer` enabled on tow, daily ~04:40 ➡ ntfy (th push itself not tsted) · will be red til th DEV heal deploy
  - ⑤ ✔️ dialog names th reason + Save my notes · 13 langs · not seen on a screen yet
  - ⑥ kit part sits i omm's vendored `appkit/` ➡ still 2 push 2 th kit repo (`git subtree push`, README § 🔄) so cali can lift it · adr D-120 + appkit D-010 ✔️
- **▶ NEXT** · `flock` line ➡ emulator ➡ run it w `--serial emulator-5554` til green: red proof 1st (local apk signed w tow's debug key vs live stable = must fail), then stable + DEV candidates (rebuild: `./gradlew :app:assembleDebug :app:assembleRelease -Pdev -PdevBase=1.2.0 -PsignKey=…`) ➡ M8 / 🦠 confirm "key is there" ➡ `cilog` ✅ ➡ `bin/deploy.sh --heal bf4f…fd98` + `deploylog` ➡ 🦠's DEV 1212.1217 (old key) updates i th app ➡ kit subtree push ➡ 🦊 ➡ report 2 M8 · ship = 🦠's word
  - then back 2 #727: 🦊 run 8 · 🎧 emulator walk · crash hunt
- **⚠️** · nvr deploy w `UPDATE_TEST` taken out o `bin/lib.sh` 2 "get it out" · `deploy -n` runs th update tst too (takes th heavy lock)

## 261225 late · #727 r7 (M8 "full steam") cut by th usage limit aftr pt9 · docs + 🦊 + DEV deploy owed
- **at** · pt9 committed + pushed · local: full suite 303 tsts, 0 failed (19 skipped = `-Pshots` / `-Plive` gates) + lint rc 0 · **its CI run unread** · CI 1715 (pt8) was still running at th cut ➡ read both 1st (`cilog`)
  - pt9 = 🦊 run 4 🔄 points (D-118 said 17 server tsts ➡ 18 · review tools row runs 2-4) · `modeFlipsBeforeStored`: skip ➡ hard assert (5 / 5 CI runs staged it) + `SkipGuardTest` (only shots / live gates may skip) · tst gaps: `Matrix.deleteAccount` (order out o AppVm, 5 tsts) · `DbShippedSchemaTest` 3 (a v1 fon's file opens, rows kept) · i18n + full files decode (found: HI 13,17 + UR 23,182 untranslated · 81 orphan ids / lang) · pack download cap (`PackDownloadCapTest` 6) · 🎧 nxt-chapter queue off Main + handle alw released + old-lang book stops · page-read counter batched (`Community.PageSeen`, 5 tsts) · search snippet ASCII fast path + whole-book tst
- **▶ NEXT** · `cilog` (1715 + pt9 ✅?) ➡ **docs not synced yet**: [review_1225.md](review_1225.md) rows ➡ fixed (pageSeen · snippet · audiobook · download cap · tst gaps · weak tst) + `DownloadTest` / DownloadRange = appkit's ➡ 📮 · [blast_1223.md](blast_1223.md) top 5 + phase log pt9 · todo 🔵 (+ new: HI / UR ¶ + 81 orphans i `full_*.json` ➡ translate export) + 👀 counts ➡ 🦊 `critic -H -b ce3be60 -o "#727 r7 …" -l auto` (run 5) ➡ `bin/deploy.sh` + `deploylog --crew omm …` ➡ sheet box 19 ➡ tick 🤖 boxes ➡ report 2 M8 ≤ 6 lines
  - then: dead code (11 names) · DST re-arm (needs a WorkManager UPDATE ck on th emulator 1st, not done blind) · crash hunt redo (`ulimit -c 0`, scratchpad)
- **⚠️** · page count under a ¶ now shows ~1.5 s aftr th reader rests (was right aftr th turn) = crew default ❓ · audiobook changes = no fon / emulator run yet (only th pure rule `appendOk` is tsted)

## 261225 22:10 · #717 + #727 (M8 blast 6 / 7) ended by /eos: review pt1-8 pushed · 🦊 run 4 + DEV deploy owed
- **at** · all pushed · CI 1713 ✅ = HEAD 8361b31 (pt5-7: `readPos` flow · counter hard cap + `/stats` limit · unzip caps · exact link ids · `kreisLook` · `bin/ktstr.py` · search i th a11y walk) · local b4 it: 278 unit + lint 0 · server 18 · test_bin 101
  - pt8 = th eos commit: 2 weak tsts rewritten (`StreakGameTest` · `ContentTest`), targeted green only ➡ **read its CI run 1st** (`cilog`)
- **▶ NEXT** · `cilog` (eos commit ✅?) ➡ 🦊 `critic -H -b ce3be60 -o "#727 r7 …" -l auto` on a quiet tree (runs 1-3 = 🔄: fixes wo tst · docs missing · limiter claim + docs out o sync ➡ all fixed, docs synced i this commit) ➡ `bin/deploy.sh` + `deploylog --crew omm --what "tow DEV <version>" --rollback "…"` ➡ add box 19 (search) + new DEV line i [fon_sesh_1223.md](fon_sesh_1223.md) ➡ tick th 2 🤖 boxes i todo 👀 (#710 · #717) ➡ report 2 M8
  - then: weak tsts ×2 (`modeFlipsBeforeStored` · `DownloadTest`) · tst gaps (DeleteAccountFlow · DownloadRangeEdgeCases · Db v1 migration) · audiobook rows · crash hunt redo (emulator fr th scratchpad, `ulimit -c 0`, needs free RAM)
- **👤 🦠** · [review_1225.md](review_1225.md) top 5 + 3 ❓ · review file public ⬄ `priv/` ([D-118](adr.md)) · release-key backup (hands-on) · 💭 quote o th day wo repeats
- **⚠️** · counter API fixes = live only aftr ops rebuilds `omm-api` (M8 routes) · DEV on th fon = still 1.2.0-dev.1224.0539 (no search) · `grep -c` w 0 hits = rc 1 ➡ breaks a `&&` commit chain

## 261225 ~09:00 · #717 + #727 (M8 blast 6 / 7) cut by th usage limit: review pt1-4 pushed · pt5 committed, NOT pushed
- **at** · pushed: 001ba35 (counter API) · f724f61 (app) · 44811df (scripts) · 0e3163a (tsts 4 th untested fixes + [review_1225.md](review_1225.md)) · CI 1704 ✅ (pt1-3, 1700's red gone) · **CI 1706 (pt4) = running at write ti, unread**
  - pt5 = local commit only: ⚡ `readPos` out o `Settings` · bad date row · own file per share · note-rotate guard tst · review + todo 🔵 updated · targeted tsts green (`CrashPaths*` · `DesignGuardTest`) · **full suite + lint were running at th cut: verdict unread** ➡ log `…/scratchpad/pt5_full.log` (may be gone) ➡ just re-run
- **▶ NEXT** · full suite + lint (`mtool q run --need 0 --ram 5 --tool gradle -- ./gradlew lintDebug testDebugUnitTest`, expect 266 tsts) ➡ green ➡ `cilog` 1706 ➡ `git push` ➡ CI ✅ ➡ 🦊 `critic -H -o "#717 …"` (run 1 🔄 fixes wo tst ➡ done · run 2 🔄 "backlog + phase log not written" ➡ todo 🔵 done, **blast_1223.md top 5 + phase log still 2 write**) ➡ `bin/deploy.sh` + `deploylog -c omm …` ➡ fon sheet box 19 (search) ➡ tick th #710 👀 box ➡ report 2 M8 ≤ 6 lines
  - then ② build: tst gaps (InstallZipHostile · PrefsCorruptStore · KreisWorker · DeepLinkIntent) · audiobook rows · crash hunt redo (emulator fr th scratchpad, `ulimit -c 0`)
- **👤 🦠** · 3 ❓ on top o [review_1225.md](review_1225.md): privacy txt vs backup · counter cap 50 000 ([D-117](adr.md)) · leave-Kreis offline · + top 1 there = release key backup (hands-on)
- **⚠️** · push guard reads IP-shaped literals i tsts as PII ➡ build addresses fr numbers, no allow rule · `critic` wants docs i th same diff as th code · review file sits i th public repo: rows = fixed / alr i public adr / visible i public code, no abuse recipes (crew default ❓)

## 261225 ~00:30 · #710 (M8 blast 5) cut by /eos at ~40 %: ♿ a11y rest + 🔍 book search pushed · rest open
- **at** · 59636fc (♿) + 4df2e37 (🔍) pushed · local: full unit suite + lint rc 0 · 93 py · check_langs ✔️ · **CI 1699 = queued at write ti, verdict unread** · DEV still 1.2.0-dev.1224.0539 (no deploy this sesh) · report ➡ [blast_1223.md](blast_1223.md) top + § #710
- **▶ NEXT** · `cilog` ➡ 1699 verdict (red ➡ fix 1st, ntfy 🦠) ➡ 🦊 `critic -b f8d7cd3 -o "#710 a11y rest + book search"` ➡ green + ✔️ ➡ `bin/deploy.sh` + `deploylog -c omm …` ➡ fon sheet box 19 (search) · then th order's rest, i th order: 💥 crash hunt redo · ⚡ perf rest (splash · card bitmap cache, `bin/perf_bench.sh` pair) · 🎧 audiobook resume per chapter · nightly proof (1st run aftr ops' rebuild = 261225 03:15 UTC ➡ `cilog`, omm nightly row)
- **👤 🦠** · search on 4 evybody at th nxt stable ⬄ DEV only ([D-116](adr.md)) ❓ · still open fr #693: R8 on stable ([D-113](adr.md)) · hero txt ([D-108](adr.md)) · week row ([D-112](adr.md))
- **⚠️** · 💥 crash hunt = **no verdict**: emulator segfaulted 2× mid-monkey (rc 139, seed 11 both times, ~2 000-5 500 events in) · each left a `core.<pid>` o 8-9 G i th cwd (= th repo, ST-synced) ➡ I rm'd those 2 files (outside scratchpad = a rails slip, named i th report) · redo: start th emulator w `ulimit -c 0` fr th scratchpad dir · b4 monkey: `adb root` + `iptables -I OUTPUT -m owner --uid-owner <app uid> -j REJECT` (+ ip6tables) so it can't post · status bar locked · runner script was scratch only (`monkey.sh`, lost on reboot)
  - /tmp (16 G tmpfs, shared by all crew) hit its quota mid-run ➡ 4 tsts red w "Disk quota exceeded" / Robolectric native lib ➡ re-run w `JAVA_TOOL_OPTIONS=-Djava.io.tmpdir=$PWD/build/tmp-run` = green · 10 G sat i anoth sesh's scratch dir (`/tmp/claude-1000/s/058898486164/scratchpad/st1`, not mine, untouched)
  - nightly: pip-audit step skipped silently 4 omm-api ("no pip i image") = a gap i am0/ci (ops' file)

## 261224 05:5x · #693 (M8 blast 2) done: a11y audit · R8 + profile · code health · SBOM ➡ DEV 1.2.0-dev.1224.0539
- **at** · all pushed (3fcfb22..HEAD) · 231 unit + 93 py + lint 0 · CI 1685 ✅ · DEV live (deploylog 261224 05:39) · report ➡ [blast_1223.md](blast_1223.md) top + § #693
- **▶ NEXT** · 🦠 walks [fon_sesh_1223.md](fon_sesh_1223.md) (18 boxes, 16-18 = a11y) ➡ fix wh breaks ➡ his "ship" ➡ `bin/ship.sh patch` = 1.1.1 (shrunk build, o "ship, no R8" ➡ `isMinifyEnabled` off i build.gradle.kts) ➡ he opens stable 1 min · then 🔵: a11y walk rest (chat · Hooked · dialogs · 🎧 bar) · splash screen · te/ref cmds rows 4 th 3 new scripts
- **👤 🦠** · 3 ❓ i blast_1223 top: R8 on stable ([D-113](adr.md)) · hero small txt 3.4 ⬄ 4.5 ([D-108](adr.md)) · week row look + 130 % label cap ([D-112](adr.md)) · older: D-109 settings reset
- **👤 ops** · nightly red since @1218 = stale live `omm-api` image (busybox CVE) ➡ rebuild on th VPS + fleet trigger 4 fixable CVEs · not omm's 2 fix
- **⚠️** · emulator: README § "Emulator: speed numbers and the baseline profile" (AVD `omm35`, start by hand, `adb -s emulator-5554 emu kill` aftr: it eats 3-7 G ➡ gradle queue waits) · perf numbers only as a back-2-back pair (`bin/perf_bench.sh`) · new baseline profile = `-PnoShrink` build ➡ `bin/baseline_profile.sh --run` ➡ normal build · a11y audit: a walk must visit a screen (CI saw a pre-composed page th dev box didn't, 1676) · new dependency ➡ `bin/sbom.py --write` (test_bin reds else) · 🦊 on a diff w th 480 KB profile gets cut ➡ `-b <prev sha>` per fix commit

## 261224 01:1x · #693 (M8 blast 2) ✂️ cut by usage limit aftr part 3a (superseded by th block above)
- **at** · 1 commit (3fcfb22 🕰️ clock fix) · 234 unit green on 🎄 night · parts 1 · 2 · 4 not started · part 3 = ⅓
- **▶ NEXT** · order = `pr/m8/orders_q_693_omm.txt` · go on i this order:
  - 3 🧹 rest: dead code (candidates, each main = 1 use · tst = 0: `AudioBook.titleId` · `Prefs.setPersona` + `persona` pref · `Daily.TIER_MAX` · `StreakGame.toNext` · `starTier` · `Share.CopyIcon` · `Theme.Paper` · `Theme.QuoteText` · `AppVm.voiceShouldAsk` + `voiceAsked` + `VoicePacks.shouldAsk` / `asked` · keep `MarxDarkScheme` + `DsDark` = planned L6) · 3 kotlin warnings (AppVm:211 `!!` ×2 · BookUi:65 + 253 `Locale(String)`) · 4 real lint warnings (ExifInterface ChatImage.kt:6 · ComposableNaming Stammtisch.kt:89 · IconDuplicatesConfig ic_speed_100 · IconMissingDensityFolder), oth 10 = version nags · `modeFlipsBeforeStored` CI skip = still open (ck 1st if th night badge write was th "earlier queued write")
  - 1 ♿ plan: `A11yAuditTest` walks th ShotsTest journey ➡ per screen: evy clickable hs a spoken name · touch bounds ≥ 48 dp · font scale 2.0 (`RuntimeEnvironment.setFontScale`) no clipped txt + PNGs 2 eyeball · contrast fr rendered pixels · then th 🔵 a11y rest (44 dp head · emoji cell · plan 🔊 40 dp · 🎧 bar at 1.5 · live region Amen / toasts · week row day names)
  - 2 ⚡ plan: b4 numbers on th emulator (b4 APK = rebuild `git stash`-free fr 12d25fa, release = 25 359 579 B) ➡ R8 on release + on `-Pdev` debug (so 🦠's DEV runs th shrunk code b4 stable does) ➡ hand baseline profile `src/main/baseline-prof.txt` (API 35: `pm dump-profiles`) ➡ `decodeFromStream` 4 verses.json ➡ aftr numbers
  - 4 🔵 picks: SBOM CI artifact · 🔍 book search FTS5 step 1 · audiobook resume per chapter
- **👤 ops (not omm's 2 fix)** · nightly red since @1218 = live `omm-api:local` image stale: busybox 1.38.0-r10, CVE-2026-124747 HIGH, fixed r12 · fresh `docker build --no-cache` on tow = r13 (apk upgrade works) · base `python:3.12-alpine` still ships r9 ➡ fleet.py `build` tier nvr rebuilds (trigger = base layers moved only) ➡ fix = 1 rebuild on th VPS + fleet trigger "fixable CVE i a build-tier image ➡ rebuild"
- **⚠️** · 🧰 emulator now on tow (KVM exists, "no emulator" i adr / notes / app_lessons = stale): `~/Android/Sdk/emulator` + `system-images/android-35/default/x86_64` (~2.5 G, shadow install ➡ sys) · AVD `omm35` · start: `ANDROID_AVD_HOME=~/.android/avd ~/Android/Sdk/emulator/emulator -avd omm35 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 3072` · stop: `adb emu kill` · gradle only via `mtool q run --need 0 --ram 5 --tool gradle -- ./gradlew …` (`2m` = alias, not i scripts) · UI tsts run on `PLAIN_DAY` (Tue 2026-11-10 noon): a tst th wants a feast sets `Now.clock` itself

## 261223 18:xx · #679 (M8 holiday blast) done: QA pass + fixes ➡ DEV 1.2.0-dev.1223.1800 + fon sheet
- **at** · all pushed (52d6eac..HEAD) · 266 unit + 84 py + lint green · CI 1665 ✅ · DEV live (deploylog 18:01) · report ➡ [blast_1223.md](blast_1223.md)
- **▶ NEXT** · 🦠 walks [fon_sesh_1223.md](fon_sesh_1223.md) (box 10: he sends a Kreis code ➡ `bin/matrix_e2e.py --buddy CODE --time 20`, aftr ➡ `--cleanup buddy`) ➡ fix wh breaks ➡ his "ship" ➡ `bin/ship.sh patch` = 1.1.1
- **👤 🦠** · th fon sheet (≤ 15 min) · 3 ❓ i blast_1223 top block: ship 1.1.1 · hero scrim 3 : 1 ⬄ 4.5 (D-108) · settings reset on a corrupt file (D-109)
- **⚠️** · new UI strings: `data/i18n/hand_ui.json` + `bin/translate.py --export-only` (D-110), no model run · repo-guard reads a Kotlin fn reference w a 2-letter hex-looking name (2 colons + c d) as IPv6 = PII 🔴 ➡ use a lambda / a longer name · don't quote th token i docs either · gradle waits on th RAM gate when demo's eval runs (10 min, no hang)

## 261223 16:xx · #679 1st half · ✂️ cut by usage limit (superseded by th block above)
- **at** · 5 local commits on main, not pushed · 260 unit + lint green
- **▶ NEXT** · (done)
- **⚠️** · (done: translated b4 push · e2e accts cleaned @1223) · audit findings live only i th sesh transcript + blast_1223 summary

## 261218 00:xx · #641 #646 (M8): v1.1.0 stable shipped + /b/ shared-¶ page live
- **at** · **v1.1.0** stable (tag 62c0b5f · CI 1617 ✅ · deploylog 261217 16:26) · notes = wh stable gets (🙈 = Lesesaal, Stammtisch stays DEV) · `<web>/b/?v=…` live (09dfbb5 · CI 1618 · deploylog 21:21): ¶ txt i any browser + Android open-in-app
- **▶ NEXT** · nothing ordered · 🦠 fon boxes i todo 👀 (#618 + /b/) ➡ fix wh he finds · then 🔵 KreisWorker photo notif txt
- **👤 🦠** · 2 ❓ left i todo 👀: Stammtisch photos (rec not yet) · Stammtisch flip (datenschutz 1st)
- **⚠️** · 🖼️ Kreis photos now on STABLE, still nvr hit th live server · e290af3 (lib.sh warn line) not yet CI-checked · te `cmds_tools.sh` hs web crew's uncommitted `frontlive` row (not ours)

## 261212 12:2x · #616 #618 (M8): 🦠 fon rounds 1+2 on DEV 1.1
- **at** · DEV **1.1.0-dev.1212.1217** live (CI 1583 ✅, deploylog 12:18): what's-new popup aftr update · quote 🔊 + Leseplan fr th book · max 2× · Leseplan = th 1 book player (D-107) · Kreis wo Stempelkarte · Telegram composer (😊 · ➤ · 🖼️ Kreis) · 🔗 ¶ links i chat
- **▶ NEXT** · 🦠's fon boxes i todo 👀 (#618 + #616) ➡ fix wh he finds · then 🔵 KreisWorker photo notif txt
- **👤 🦠** · 3 ❓ i todo 👀: publish `<web>/b/` (bin/book.html, rec yes) · Stammtisch photos (rec not yet) · Stammtisch flip (= datenschutz 1st) · 1.1.0 notes carry a 🙈 chat line ➡ drop at ship if chat stays DEV-only
- **⚠️** · photo upload/download nvr hit th live server (1st real photo = th tst) · deploy builds th working tree ➡ stash unrelated edits · targeted gradle runs: + DesignGuardTest on UI diffs (mem) · guard exceptions = ❓ 🦠 (mem)

## 261211 19:xx · #596 #597 (M8): Matrix chat 🤖 pieces done + appkit 0.4.1 update DL
- **at** · DEV 1.1.0-dev.1211.1801 live (CI 1548 ✅, deploylog 18:02): 🙈 block = Matrix ignore list (D-105) · ⚙️ "Hidden: N" + Show again · buddy bot answers Lesesaal notes · update dialog on kit 0.4.1 (D-106: bar + MB/ETA · Retry resumes) · 17 strings × 11 langs hand-written · report sent 2 M8
- **▶ NEXT** · nothing ordered · aftr 🦠 picks: wire [datenschutz.md](datenschutz.md) ➡ web `/datenschutz` + app ⓘ links (EN + DE) ➡ 🦠 "flip" ➡ ops `omm_chat flip --go` + `PUB_ON = true` + `bin/ship.sh minor`
- **👤 🦠** · 🦠🧪 10-min chat card i todo 🏔️ 1.1 (2 sides, bot = `bin/matrix_e2e.py -b CODE`) · 4 picks w recs: block keep · chat_mod pings · reports ping only · Impressum b (c/o service)
- **⚠️** · datenschutz.md = DRAFT, not wired, not legal advice · register IP log worst ~72 h ⬄ README "48 h" ➡ ops live ck + choice (M8 routes), don't touch README · GPU translate gated by 2m q swap gate (stale swap) ➡ new strings = hand-write + check_langs

## 261211 06:1x · #591 (M8): EN book re-pack live (110 ➡ 15 gaps)
- **at** · audio's re-roll ➡ `book_pack.py -l en` ➡ rsync zips, manifest last ➡ live `voice/book/en/` 312 MB · 28.9 h (deploylog 06:05) · curl manifest ✔️ · DEV 1211.0022 unchanged (app reads manifest, no rebuild)
- **▶ NEXT** · nothing ordered · top 🤖 🔵 = lang-flip tst · then SBOM (CycloneDX)
- **👤 🦠** · 🦠🧪 EN book on fon + 👂 re-rolled headings (2 boxes i todo 👀)
- **⚠️** · 15 gaps = 8 headings + 7 ¶ (tables / long ¶) ➡ skipped by dc (D-101 no system TTS), not a 🐛 · re-pack again = same cmd, `priv/book/en/` = local copy

## 261211 00:2x · #568 (M8): 🇬🇧 EN audiobook live + Obtainium out
- **at** · `book_jobs.py -l en` (lexicon £ s. d. · fractions · i.e. &c.) ➡ 🦠 rendered omm-en-d 1981/1981 ➡ `book_pack.py -l en` ➡ vps `voice/book/en/` 297 MB (deploylog 00:04) · app: 1 `AudioBook` per lang, UI lang picks ([D-104](adr.md)) · appkit 0.3.0 pulled · i18n export ships live ui strings only (830 ➡ 621) · **DEV 1.1.0-dev.1211.0022** (CI 1521 ✅)
- **▶ NEXT** · 🦠🧪 👀 EN book box (todo) · D-104 UI-lang pick ✔️ 🦠 @1211 · 🔵 110 EN gaps re-roll (audio)
- **🦠 3 Qs** · ① iPhone wo App Store = answer only (PWA = th real path, no item) · ② search ➡ 💭 🔍 FTS5 · ③ AI Marx ➡ 💭 Ask Marx (grounded + cited)
- **i18n prune** · dropped keys = old `T()`/`tr()` literals no longer i `android/app/src/main/java` (th only scan src) ➡ no runtime caller can reach them
- **⚠️** · `%1\$s` i tr() = skipped by translate.py's extractor (`$` guard) ➡ use plain `%s %d` · CI ignores `**.md` pushes ➡ a flaked run needs a code commit o Forgejo "Run workflow" · DEV APK 33 MB

## 261206 14:5x · #544 (M8): 🚀 v1.0.0 stable shipped ➡ maintenance mode (D-103)
- **at** · v1.0.0 live (a5cce59 · CI 1467 ✅ · version.json 1.0.0 · GH release · deploylog 14:41) · all dflts kept · chat `PUB_ON = IS_DEV` · [maintenance.md](maintenance.md) = feedback doors + patch path + frozen list · todo 🔵 = bugs/infra only, rest ➡ 💭
- **▶ NEXT** · nothing planned · feedback in ➡ 🐛 🔵 ➡ `bin/ship.sh patch` (maintenance.md § 🩹) · ops #532 live ➡ `PUB_ON = true` ➡ `ship.sh minor` = 1.1.0
- **👤 🦠** · all optional: v1_checks boxes · v1.1 picks (💭) · DE quote pack upload = newly public ❓ (🔵)
- **⚠️** · `ReaderGestureTest.modeFlipsBeforeStored` now Assume-skips when th held write isn't staged i 30 s ➡ CI 1467 SKIPPED it = maybe no CI coverage (local runs it) · 🔵 root cause · ciwait = foreground only (mem)

## 261206 02:3x · #536 🦠 fon lists 1+2: player · klang · headings · leveling · avatar + EN samples
- **at** · DEV 0.15.0-dev.1205.2326 (CI 1444 ✅) = all app items o 🦠's 2 lists · vps book pack live: 24k lite + 89 headings w pause + clips leveled -19 LUFS (e282940 · 287 MB · 29 gaps) · deploylog 261206 02:11
- **▶ NEXT** · 🦠 picks ➡ then build: avatar style (sheet `priv/img/avatar_styles_1206.jpg`, rows = soc-realism · superhero comic · constructivist · woodcut · flat · chibi · cols = Marx · Zetkin · Rosa · invented worker) + EN voice (`audio/voice/out/listen/en_voice_1205/omm-en-{a..d}.wav`) ➡ EN book job (interruptible: `voice batch` resumes per clip · `2m q pause`)
- **👤 🦠** · A/B leveling `audio/voice/out/listen/norm_1206/{A_as_rendered,B_leveled}.opus` · 🧪 fon ck DEV 1205.2326 (v1_checks §⓪) · ❓ "Ware" respell + re-render 356 clips (~4 GPU h) · ❓ DE quote pack upload (newly public) · "ship" word ➡ 1.0.0
- **⚠️** · constructivist row = garbled fake txt i images (drop o prompt "no text") · avatar gen script = `priv/img/avatars_1206/run.sh` (scratch copy) · 💡 drift lever 2 untested: vox prompt-continuation mode A/B on 12 Kap 1 ¶ (~10 min GPU) · I killed #193 (audio crew's 22 G itool, hung 4.7 h, 🦠 ok) + re-queued own #195 w --ram 11 (klein needs ~12 G RAM, not 20)

## 261205 00:4x · #496 (M8): CI cold build fits 3584m · SoundTest midnight 🐛
- df26080 ci.yml lean gradle flags (Xmx1024m · SerialGC · C1 · 1 worker · `-PleanTest`) ➡ CI 1393 ✅ cold (164 executed) · android job 9 min
- eeaca32 SoundTest: exact "Read" tab (greeting "Midnight … Read fast." broke it 00-01)
- ⚠️ no capped (MemoryMax) probes on tow wo 🦠 ok: evy OOM kill = KDE alert · measure uncapped + sample RSS instead
- ▶ NEXT = #490 block below (🦠 fon boxes · tint ❓)

## 261204 11:xx · #490 (M8, 🦠 away): 🎧 UX r1 pieces, behind dflts
- 376cd5d ⏩ speed + 🌙 sleep timer (service-side) i th book bar · dflt 1× + off = as b4 · 👀 todo 🏔️ 🎧 box
- 0d647d2 ¶ tint 4 th ¶ being read · DEV only (`BOOK_TINT`) · 👀 todo 🏔️ 🎧 box ❓
- 851e5eb 📸 shot ¶ tint + bar ➡ `priv/img/book_tint_bar_de.png` · 👀 todo box (PNG instead o DEV)
- ▶ NEXT · ops fixes runner cap ➡ CI green ➡ DEV deploy + deploylog ➡ 🦠 fon boxes · stopped @11:5x = usage limit
- @15:5x (M8 cont.): ops cap ✔️ · 37cbd5f ♿ TalkBack labels · CI 1378 langs red (5 new strings) ➡ c164238 translate via `2m q` #151 ➡ CI 1380 ✅ ➡ **DEV 0.15.0-dev.1204.1552** (deploylog) · 👀 todo 🏔️ 🎧 2 boxes (PNG/tint ❓ · fon speed + 🌙)
- ⚠️ bash_guard now blocks raw `./gradlew` ➡ `2m q run --need 0 --ram 5 --tool gradle -- ./gradlew …` (ops D-078)
- ⚠️ CI 1371 red = infra: app.yml `--memory 5g` > runner cap 3.5 G ➡ android job refused at create · M8 told (ops fix) · no DEV til green · 🚧 push hold 13:15 (③c VPS rebuild) ➡ local only aftr

## 261204 06:2x · #489 (M8): dry · nothing 🤖 left wo 🦠 · CI waits on ops cap (block below = state)

## 261204 06:0x · #487 (M8, 🦠 asleep): CI 1347 red = memcg OOM, not th tsts
- **at** · local 181 unit ✔️ (BookUiTest fix holds) · CI 1347 android = gradle daemon OOM-killed (3 G cap) · repro'd 4/4 on tow, uncapped peak 5.3 G ➡ todo 🔵 top (ops fix, data + tried flags) · icon v1 👀 ➡ ✔️
- **▶ NEXT** · ops raises cap ➡ Forgejo "Run workflow" (dispatch) ➡ green ➡ no DEV needed (1347 = tst-only diff) · rest = prev block
- **⚠️** · until cap fix: CI red on any churn-heavy push (cache miss) · local CI-cap repro = `systemd-run --user --scope -p MemoryMax=3G -p MemorySwapMax=0 ./gradlew --no-daemon <app.yml flags> --rerun-tasks`

## 261204 01:0x · #472 #481 (M8): 🎧 audiobook live on DEV · chat ✔️
- **at** · `bin/book_pack.py` (31 zips + manifest) ➡ vps `voice/book/de/` 139 MB @12 k, best takes (deploylog) · app: `AudioBook.kt` · Media3 `playback/BookService` + `BookPlayer` · reader 🎧 ➡ ask 1st ▶ ➡ mobile = "sure?" + remember (pref `bookMobile`) ➡ load all, this chapter 1st ➡ plays · 📖 + 📜 follow th voice · ⚙️ Mine row · non-DE wish mail · CI 1338 ✅ · **DEV 0.15.0-dev.1204.0043** · chat: 🦠 ⬄ bot ✔️ (Kreis EAWDK5) · D-099 💬 open circles
- **▶ NEXT** · 🦠's 🎧 fon notes ➡ UX round 1 (todo 🔵 candidates) · bitrate pick ➡ if 16: `bin/book_pack.py -b -k 16` + re-upload (manifest last) · D-099 B/C ➡ build open circles
- **👤 🦠** · 🎧 fon tst (todo 🏔️ 🎧 box) · bitrate 12 ⬄ 16 · D-099 timing · friend chat tst · bass A/B/C (quote pack) · D-092 3 ❓
- **⚠️** · CI 1335 hung 3 h ➡ 2 suspects fixed: live manifest fetch (ShotsApp.book offline) + `runBlocking setLang` i BookUiTest @After (= mem's known hang form, rm'd at eos) · root cause unproven ➡ watch nxt CI · ops: job timeout · Robolectric: VM's app ≠ activity's app (static factory) ➡ tsts use th VM's filesDir · tow: no model loads outside `2m q` (M8 @1204) · GPU NVML mismatch til reboot

## 261130 15:1x · #455 ⏸️ HOLD til 🦠 "go" (tok low til Th 14:00) · docs only
- **at** · D-097 Accepted (per-chapter zips + manifest, ask at 1st ▶) · D-098 1 voice, DE + EN dflt, no female · todo 🏔️ = 💬 Matrix v1 + 🎧 audio packs, done line Th 12/03, each w left list · `matrix_e2e.py --buddy CODE` built (bea2251) = side 2 4 🦠's chat tst
- **▶ NEXT** · 🦠 "go" ➡ his chat tst w `--buddy` ➡ audiobook build (plain player 1st) · NO dev b4 "go"
- **👤 🦠** · chat tst · bass A/B/C · bitrate · D-092 3 ❓ · D-098 bundle ❓ · "look ok" = 3 DEV boxes? (unticked til he says)
- **⚠️** · f2b ban: 15 signups/10 min ➡ tow + home IP, all ports (git push too) 1 h · hit @1130 14:48 · `reg_budget` guard now · 1 e2e run / 10 min

## 261130 10:0x · #454 (M8 nudge): 2 🤖 🔵 ✔️
- **at** · CI `paths-ignore **.md` (f82ad67) · translate.py ≤ 5 strings/lang = CPU auto (24dd004) · audio pilot Kap 1 = queued `2m q` #103 (audio's lane) · rest 🔵 = 🦠 / 👤 / 🎨 gated
- **▶ NEXT** · pilot wavs ➡ pack at 🦠's bitrate · ck CI 1310 green
- **👤 🦠** · same as block below (② bitrate · ③ D-097 ❓ · 👀 DEV 3 checks)

## 261129 23:0x · #444 ✔️ + #448 + #450 (M8): sounds live on DEV · DE audiobook planned
- **at** · #444 🔊 D-035 = CI 1297 ✅ · DEV 0.15.0-dev.1129.2258 (deploylog) · #450 ① jobs `data/book_jobs/de` (24.6 h · 16 GPU h) · ② ear page https://claude.ai/artifact/6N6uYJvjqCAFNMgpdANa5b · ③ D-097 💬 · ④ [fable_audiobook_brief.md](fable_audiobook_brief.md) · all pushed
- **▶ NEXT** · audio renders pilot Kap 1 (`07_1.jsonl`, M8 relays) ➡ pack it at 🦠's bitrate ➡ then build waits on ③ ❓ + ④ Fable · todo 🏔️ 🎧 = th list
- **👤 🦠** · ② 1 bitrate · ③ 4 ❓ (D-097) · 🔊 sounds ear (todo 👀) · 🎉 holiday-preview box
- **⚠️** · quote pack = 16 k ➡ if 🦠 picks 12, re-encode (CPU) · 🔵 🤖 left = Feast frames (🎨 taste) · 🔊-hide (#424) now moot? DE-only audio ➡ ck w 🦠

## 261129 20:3x · #435 (M8): push ✔️ · CI 1278 ✅ · DEV 0.15.0-dev.1129.2032 (fractions + icon v1, deploylog ✔️) · ▶ NEXT = 🦠 only (block below § 👤)

## 261129 17:xx · #420 #423 #424 (M8, 🦠 answered dc_1129): own BL + fractions 2½
- **at** · 11 local commits `ab359d9..6aabbd1` (+ eos) · NOT pushed (M8 hold: push = ssh key popup on 🦠 desktop) · 66 py + 163 unit + lint + check_langs green locally · last DEV = 0.15.0-dev.1128.0204 (no icon v1, no fractions yet)
- **▶ NEXT** · M8 says push ok ➡ `git push` ➡ CI green (wait on th LAST run) ➡ DEV deploy + `deploylog` ➡ tick 👀 fractions 🤖 box
- **👤 🦠** · [dc_1129.md](dc_1129.md) items 4-7 · 🦠🧪 Matrix chat tst (recipe § 2) ➡ then D-092 ❓ 5 6 7 · fractions look box (Kap 5 S. 205) · audio's voice pick ➡ 🔵 🔊 hide
- **⚠️** · fractions changed DE txt ➡ data/ + assets regenerated i lockstep (`bin/frac.py --migrate` = 1-time, alr run · rerun only aftr a fresh split.py) · audio: 86 verses' old voice clip shas no longer match ➡ re-render fr new txt · 👀 11 > 5 (pre-existing)

## 261128 02:1x · #390 #400 (M8, 🦠 otg): CI race fixes + 😇 live + icon variants
- **at** · CI 1246 green · DEV 0.15.0-dev.1128.0204 (📖 ⬄ 📜 local state 1st) · stable page + `/k/` = 😇 live (ship -p) · compose tsts all on `effectRule` (StandardTestDispatcher)
- **▶ NEXT** · 🦠's picks 1st (below) ➡ icon pick = new `ic_marx_fg.png` + `bin/favicon.png` fr `priv/icon_polish/mk.sh` (copy th v's fg) ➡ DEV build · else v1 sesh steps (prev block)
- **👤 🦠** · icon v0-v3 (`priv/icon_polish/icons.html`) · ❓ 9 share txts ☭ ➡ 😇 (6 spots i todo 🔵) · 🦠🧪 DEV mode flip · older: ❓ 1 upload · D-092 ❓ 6 7
- **⚠️** · 👀 7 > 5 · 🚫 stable release tonight (M8) · sketches A/B/C ❌ = dead (`priv/marks/` kept as history) · ☭ rule: app ok · public web ❌ · share txts grey

## 261127 21:2x · #381 #378 #386 (M8, 🦠 otg): page emoji 😇 + CI green
- **at** · CI green 1232 + 1235 (reader tsts wait 4 stored DataStore value) · stable page tpl ☭ ➡ `$EMO` (dflt 😇, D-093 💬) · preview `priv/img/page_emoji_1127.png` · nothing shipped
- **▶ NEXT** · 🦠 back ➡ v1 sesh steps 3-6 1st (Matrix 2 words · 4 PNGs · 3 reads · ❓ 2 4 5 8 9) · voice step 1 waits on audio's poly clips (#382)
- **👤 🦠** · ❓ 8 emoji (😇 / 📖 / 🙏) · ❓ 9 in-app share txts ☭ ➡ swap? · ❓ 1 upload · D-092 ❓ 6 7
- **⚠️** · 😇 dflt committed ➡ 🚫 ship b4 ❓ 8 · aftr pick: `/k/` (`bin/kreis.html`) + README h1 still ☭ · CI race never repro'd locally = 2 greens = th proof

## 261127 17:4x · #374 (M8): v1 sesh step 1 = DE eval ➡ "meh", wants poly
- **at** · 3 DE pack clips (`priv/voice_eval/`, git-ignored) heard by 🦠: better than Android, blander than cloned cards · DE fine · wants 1 voice 4 all langs · nothing uploaded · sesh page § ⏱️ logs it · /eos aftr step 1
- **▶ NEXT** · voice = audio's lane: 🦠 hears candidates across langs (poly lab) ➡ pick ➡ audio renders ➡ `bin/voice_up.py <dir>` ➡ ❓ 1 · rest o th 60-min page (step 3-7) still open
- **👤 🦠** · ❓ 1 upload · D-092 ❓ 6 (chat scope) + 7 (token timing) · 👀 4 PNGs + 3 reads (page § 👀) · ❓ 2 4 5
- **⚠️** · CI 1220 red = ReaderGestureTest `holdOpensMenuInBothModes` (new spot) · CI 1229 = queued, unread · local 161 green

## 261127 17:0x · #366 (M8): v1 sesh prep 4 🦠's eve
- **at** · [v1_sesh_1127.md](v1_sesh_1127.md) top = 60-min run (7 steps · min · link) · Matrix live sesh ✂️ ➡ D-077/D-088 = DE PNGs (`MatrixLookShotTest` ➡ `priv/img/mx_*.png`) + fresh `egg_arch_de.png` · § 💬 omm side vs ops A/B/D (ops `dc_1127.md`, rec B, 0 app code) · D-092 💬 · audio's DE pack ✔️ dry (1110 items, not uploaded) · no code change ➡ no DEV
- **▶ NEXT** · 🦠 ❓ 1 "yes" ➡ `bin/voice_up.py ../audio/voice/out/packs_1127/both -u -y` ➡ fon 🔊 (step 7) · his ❓ 6/7 ➡ D-092 Accepted o rewrite · tick 👀 boxes fr his 1-word answers
- **⚠️** · 497 DE txts not i th pack (phone voice) ➡ ask audio if pool cut o gap · `voice_up -u` real ssh path = 1st run tonight

## 261126 23:5x · #352 (M8): D-083 re-confirmed · stable v0.14.0 + DEV · pinch tst
- **at** · D-083 = 🦠's dc (silent stays opt-in, dflt OFF, in-app updater = path) · ⚙️ row txt "not on every phone" · Changelog 0.14.0 · **stable v0.14.0** + **DEV `0.15.0-dev.1126.2355`** (CI 1195 ✅ · deploylog ×2) · `PinchScaleTest` replaces 🦠 fon step 6 · 🐛 tst state leak: a tst ending i 📜 left `readScroll` on ➡ ReaderGestureTest red = same signature as CI 1171 "stuck state" ➡ ReaderGestureTest @Before resets · 160 unit green
- **▶ NEXT** · ReaderGestureTest flake prob. = this leak (order-dependent) ➡ ck nxt CI reds b4 more 🔍 · rest = v1_sesh_1127.md (voice pick ➡ voice_up)
- **👤 🦠** · Was ist neu 0.14.0 read (todo 👀) · sesh page ❓ 1 2 4 5 (❓ 3 done)

## 261126 23:2x · #351 (M8): v1 sesh page + tonight's 🤖
- **at** · [v1_sesh_1127.md](v1_sesh_1127.md) = 🦠's 1 page (order · wh audio needs · 5 ❓) · D-089 voice label i reader's lang · D-090 `bin/voice_up.py` + DEV 10-min manifest recheck · 7 UI strings ➡ 11 langs (ship guard was red) · D-091 CI `langs` job · **DEV `0.14.0-dev.1126.2319`** (deploylog ✔️) · 159 unit + 63 py + lint green
- **▶ NEXT** · aftr 🦠 pick + ❓ 1 yes: audio's out dir ➡ `bin/voice_up.py <dir>` ➡ `-u -y` ➡ 🦠 fon 🔊 (page step 3) · ReaderGestureTest only if red again · CI 1184 ✅ (incl. `langs`)
- **👤 🦠** · page § ❓ 1-5 · fon step 3 · read + tick step 4
- **⚠️** · `voice_up -u` tstd only w `PUBLISH_HOST=` (local dir) · real ssh vps path = 1st run tomorrow · bn/hi/ur strings unread (LLM)

## 261126 19:35 · #350 round 3 (M8): CI flake 🔍 + DEV deploy
- **at** · CI 1171 red = ReaderGestureTest again: all 3 retries failed ➡ stuck state, not a dropped tap · no local repro (1 core · TZ=UTC) ➡ failure dumps bounds + menu + tree, gradle testLogging FULL (bdab37a) · CI 1174 ✅ · **DEV `0.14.0-dev.1126.1931`** = D-087 + D-088 (deploylog ✔️)
- **▶ NEXT** · nxt CI red on that tst ➡ `cilog <run> | grep -A40 "3 right-taps"` ➡ fix th real cause · 🔵 🤖 rest: CI push guard A ⬄ B = ❓ 🦠 · rest 🦠 / 👤 gated
- **👤 🦠** · DEV 1931 on fon: Andacht 🔊 (plan card) + hold a stranger's comment = report · D-088 wording · + blocks below

## 261126 18:4x · #349 round 2 (M8): D-087 Andacht 🔊 · D-088 report a comment
- **at** · Today's 🕯️ Andacht hs its own 🔊 (`a:<plan>:<day>`, AI label per item) · hold a stranger's comment ➡ Matrix `/report` (D-073 gate half 1) · 157 unit + lint green · pushed · DEV unchanged (`0.14.0-dev.1126.1603`)
- **▶ NEXT** · 1 DEV deploy (D-087 + D-088, inform tier) · 🔵 top 🤖 left: CI push guard A ⬄ B ❓ · ReaderGestureTest root cause 🔍 · rest = 🦠 / 👤 gated
- **👤 🦠** · D-088 wording (todo 👀 Matrix list) · 👤 ops: who reads continuwuity's admin room (reports land there) · + all of th block below
- **⚠️** · report not run vs live continuwuity (wd spam th admin room) ➡ Matrix sesh · voice ids now only via `VoicePacks.quoteId` / `andachtId`

## 261126 16:05 · #345 full steam + #346 (M8)
- **at** · D-083 updates ask by dflt (kit `AUTO_DEFAULT` false + refused silent ➡ notif) · CI green again (1156) · D-084 LEVEL 1 "Commodity" (Proposed) · D-085 voice pack client (hidden til a pack exists) · D-086 build pins 91 ➡ 0 · nightly `@v1` · DEV `0.14.0-dev.1126.1603` · 150 unit + 17 kit + lint green · all pushed
- **▶ NEXT** · ck CI 1162 green · 🔵 top: Andacht 🔊 (`a:` clips) · Matrix "Melden" on a comment (D-073 gate)
- **👤 🦠** · stable ship ❓ (D-083 flips nvr-touched users ON ➡ OFF) + Changelog line (todo 👀) · D-084 name + 🧺 badge art · `scagent.de/oh-my-marx/voice/` = newly public ❓ · persona pick (audio) · Android 8-9 = no packs ok?
- **⚠️** · `--write-locks` only rewrites configs a task resolves ➡ run deps + tsts + lint + debug + release (D-086) · kit fix = pr/appkit 1st ➡ subtree pull · cali gets D-083 receiver fix on its nxt pull

## 261122 23:10 · /eos · #335-341 BL sweep (M8)
- **at** · night list closed exc F6 (ops D-065 💬 🦠) · D-080 paging DEV 2238 · D-081 · D-082 lockfile · 135 unit + lint + 6 server green locally · all pushed
- **▶ NEXT** · 🦠 fon step 5 (silent update, todo ⏳) ➡ Mo 11/23 Matrix sesh (📆) · 🤖 aftr ops fixes runner: `cilog` ➡ green ck
- **👤 🦠** · D-076/077/068 👀 boxes · retag log read (unchanged)
- **⚠️** · CI red = runner (todo 🔵 top) · dep bump ➡ re-write lock w full CI cmd + `--write-locks` (D-082) · raw gradle needs `JAVA_HOME=~/.local/opt/jdk21`

## 261122 23:00 · #339 F7 D-081 · #341 F15 · F12 lockfile D-082 (M8)
- **at** · README privacy line = continuwuity facts (4e39dc4) · `android/app/gradle.lockfile` (a0dd241, CI cmd green locally fr clean) · F9 ✔️ ops-proven · night list: only F6 (ops D-065 💬 🦠) + F13 (fine) left
- **🚧 CI red since run 1108** (b4 #335): Robolectric `MavenArtifactFetcher` ➡ ConnectException = runner can't fetch `android-all` jars ➡ 15 Robolectric classes fail, rest green · 👤 ops runner (net o cache) · local = 135 green
- **▶ NEXT** · same as below · 👤 ops: osv on `android/app/gradle.lockfile` · fix runner Robolectric download

## 261122 22:45 · #336 F2 · F5 · F9 (M8)
- **at** · `server/matrix/` rm (8460bcf, SERVICE.md § 2 generic) · comment paging D-080 (ea8c2af) ➡ **DEV `0.14.0-dev.1122.2238`** (deploylog ✔️) · F9 XFF doc (5c1188a) · 135 unit + lint + langs + 6 server green · pushed
- **▶ NEXT** · same as block below · 👤 ops: SERVICE.md changed (§ 1 proxy must replace XFF · § 2 no Synapse) + omm-api rebuild (F8)
- **⚠️** · Kreis timelines still newest 300 only (D-080 scope) · night left: F6 F12 F15 = ops · F7 = 🦠

## 261122 22:35 · #335 BL sweep (M8)
- **at** · `launcherReset` rm (cb37b25, D-066 amended) · night F8 omm_api keys `p:1-9999` only (ff0c68f, 6 server tsts) · appkit 0.2.1 subtree pull (c8d8cf7) ➡ `test_apptool.sh` 118 ✔️ + `deploy.sh -n` ✔️ · todo: apptool ✔️ · tags ✔️ · /triage ⏸️ (0 issues) · kit todo ✔️ (c32610e) · 133 app unit + lint green · DEV unchanged (0 visible change)
- **▶ NEXT** · same as block below (🦠 fon step 5 ➡ Mo Matrix sesh) · 👤 ops: rebuild omm-api (F8 live)
- **⚠️** · gradle needs `JAVA_HOME=~/.local/opt/jdk21 ANDROID_HOME=~/Android/Sdk` i a fresh shell (apptool sets it, raw `./gradlew` doesn't) · task names = `testDebugUnitTest` `lintDebug` (no flavor) · 🔵 left = 🦠 taste / design / gated

## 261122 22:20 · #327-333 in-app updater = main · appkit · v0.13.1 (M8)
- **at** · stable **v0.13.1** live (auto-update dflt ON D-078 · page APK 1st / Obtainium 2nd · updater fr kit) · DEV `0.14.0-dev.1122.2212` · kit = own repo `pr/appkit/` (793b5e7), omm vendors it at `appkit/` (git subtree --squash, D-079) · 151 unit (134 app + 17 kit) + lint + 59 py green · deploylog ×5 rows
- **▶ NEXT** · 🦠 fon: open stable 0.13.0 ➡ 0.13.1 = 1 tap ➡ nxt stable must land silent (todo ⏳ step 5) · then Mo 11/23 Matrix sesh (todo 📆)
- **👤 🦠** · D-076/077 + egg_arch + retag log boxes (👀, unchanged) · KB dup risk: vendored `appkit/adr.md` + `todo_appkit.md` show up twice (pr/appkit + omm) ❓ kb
- **⚠️** · kit fixes go i `pr/appkit` 1st ➡ `git subtree pull --prefix appkit ~/gopro/go/pr/appkit main --squash` (clean tree · stash) ➡ then `./gradlew :selfupdate:clean` (stale Kotlin IC = fake "conflicting declarations") · cali crew commits i pr/appkit too ➡ ck `git log` b4 committing · apptool hs 0 bash tsts

## 261122 16:20 · #311 Matrix fixes + #325 stable v0.13.0 (M8)
- **at** · stable **v0.13.0** live (page · version.json · GH + Forgejo, 90a54e3) · DEV `0.14.0-dev.1122.1615` · D-076 delete acct = redact evy own msg b4 deactivate · D-077 real id aftr oth ppl's names · live `--app` 13/13 vs continuwuity · 148 unit + lint + py green · deploylog row ✔️
- **▶ NEXT** · 🦠 updater tst on fon (0.12.0 browser APK ➡ Today banner ➡ Install) ➡ then Mo 11/23 Matrix sesh = todo 📆 (primer + agenda)
- **👤 🦠** · D-076 dialog wording · D-077 grey id look (both 👀, Proposed but shipped) · F7 `allowBackup` ❓ · F16 chip fit ❓ · ur Changelog line odd ("Marx presented hidden", ollama)
- **⚠️** · Element sign-up w reg token on continuwuity = untstd (fallback `!admin users create-user`) · rollback can't downgrade fons that alr updated · F5/F6/F8 still open (night_1122.md)

## 261122 04:xx · night #308 (M8): review + night data
- **at** · F1 dead-token re-register (D-075) · gpu_night `.py` fix + 2 tsts · retag + translate + build `tw` all committed · 22 drift 🔧 (adr · design_system · SERVICE.md) · 146 unit + 59 py + lint green · pushed · **DEV unchanged** (no deploy rule tonight)
- **▶ NEXT** · 1 DEV deploy (`bin/deploy.sh`) = F1 + i18n + `tw` chips + delete account ➡ tick th 2 🌙 🤖 boxes i todo 👀
- **👤 🦠** · F3 delete-account txt false on continuwuity (fix txt o redact b4 deactivate) · F16 chip quote fit ≈ ½ · F7 `allowBackup` ships mx pw · F2 rm `server/matrix/` ➡ all ❓ i [night_1122.md](night_1122.md) top
- **⚠️** · F3 = don't flip D-072 Accepted on th old rec · ops findings F6 (D-073 worst case) · F15 README privacy line still Synapse-era · night file also on a private artifact (unasked, harmless)

## 261122 00:xx · #305 eval card + auto · #307 "ok all" (M8)
- **at** · `eval.md` card ✔️ · matrix_e2e 1 state file per run (+ tst, 56 py green) · 🔵 owner moji on 21 lines · 12 M8-decide recs applied ➡ D-073 + D-074 Accepted · live e2e `--cleanup` 10/10 (priv/ hs 0 state files) · DEV unchanged
- **▶ NEXT** · aftr 03:00 night runs: same as block below (retag `--stats` ➡ build ➡ unit ➡ commit data ➡ 1 DEV deploy ➡ tick 🌙 boxes)
- **👤 🦠** · Q13 (D-015 ➡ Superseded by D-039, 0 code) · D-072 delete-account wording · D-068 egg_arch png · fon updater tst (⏳)
- **⚠️** · `#omm-kreis-pqv6wu` (1327 API run) = orphan on Synapse, state file lost b4 th fix ➡ only a Synapse admin can drop it · 🔵 = dry 4 🤖 til night data lands

## 261121 20:30 · #299 auto-finish 🔵 sweep (M8)
- **at** · 🔵 31 ➡ 29 · ⏳ 1 (fon-only) · qa_1112 R1-R5 + D1-D10 · qa_1116 #14 · qa_1117 R3/R4 closed w proof (8 commits 40c20a4..6e12f96, pushed) · 0 code behaviour change · DEV unchanged
- **▶ NEXT** · aftr 03:00 night runs: `data/retag_night_1122.log` + `translate_night_1122.log` ➡ `bin/retag.py --stats` ➡ `bin/build.py` ➡ unit green ➡ commit data + assets ➡ `bin/deploy.sh` (1 DEV) ➡ tick 🤖 boxes i todo 👀 🌙
- **👤 🦠** · M8 cd decide now 13 Qs (new Q13: D-015 ➡ Superseded by D-039, 0 code)
- **⚠️** · 🔵 rest = 🦠 taste / Fable design / gated (launcherReset aftr nxt stable · shared code on cali's 2nd copy) ➡ more auto rounds = low yield til night data lands

## 261121 16:30 · #292 cli flags · #297 app_lessons (M8)
- **at** · cli_lint omm 44 ➡ 17 (98d6545, 55 py green) · `app_lessons.md` 4 cali (efe6999) · 🔵 shared-code line i todo
- **▶ NEXT** · unchanged: block below (aftr 03:00 night runs ck retag log + 3 quotes/chip)
- **👤 🦠** · M8: SSOT app_lessons.md ⬄ cali/lessons.md ❓ · lint leftovers = 4 skipped shorts (`--qr` `--html` `--versions` `--stats`) + 14 dflt+w (real writes, D-031 💬)
- **⚠️** · new short flags = additive only · `notes.py -p` only after th version arg

## 261121 15:40 · 👀 diet #290 (M8)
- **at** · todo 👀: 🦠 boxes 6 ➡ 3 · ❓/💬 15 ➡ 0 open 4 🦠 (5 closed superseded · 12 ➡ `### 🐙 M8 cd decide` w rec) · 4f2acb8 pushed
- **▶ NEXT** · aftr 03:00 night runs: same as block below + print 3 quotes/chip i retag log tail (new 🤖 box)
- **👤 🦠** · egg_arch_de.png (D-068) · delete-account txt inline (D-072) · retag log 1 min · M8: "ok all" on th 12 ❓
- **⚠️** · Element cleanup waits on M8 dc (not run) · /eos cut short by usage limit: refl not written

## 261121 14:50 · M8 auto-finish: Matrix in-app e2e · retag · delete account · /eos
- **at** · `bin/matrix_e2e.py --app` = real app UI vs live Synapse 12/12 ✔️ (bc2d1b7 · D-070) · `bin/retag.py` + `tw` chip pool built, data pending (ebbb7bf · D-071) · ⚙️ Delete account (9ba6e75 · D-072 Proposed) · 145 unit + 55 py + lint + check_langs green · pushed · DEV unchanged (`0.13.0-dev.1121.0014`, nothing deployed)
- **▶ NEXT** · aftr 03:00: re `data/translate_night_1122.log` + `data/retag_night_1122.log` ➡ `bin/retag.py --stats` all ✔️ ➡ `bin/build.py` ➡ unit green ➡ commit `data/i18n` + `data/tags.jsonl` + assets ➡ `bin/deploy.sh` (1 DEV = translate + chips + delete account) ➡ tick 🤖 boxes i todo 👀
- **👤 🦠** · Element look: `#omm-kreis-pqv6wu` (API run) + `#omm-kreis-54t8rk` (app run 1427) ➡ `bin/matrix_e2e.py --cleanup` · Matrix v1 ❓ ×4 i todo 👀 (report/mod · spam token · lost fon · E2E) · D-072 wording/place on nxt DEV
- **⚠️** · `at` jobs 62 + 63 both 03:00 (same ollama, interleave = ok) · 6 delete-account strings hand-translated (`"by": "hand @1121"` i data/i18n) · a deleted user's Kreis alias stays on Synapse (by design; e2e test drops its own b4) · 2 dangling e2e aliases (7xs3su · 5h6s6h) only admin can drop

## 261121 13:35 · M8 status brief r1+r2: --show fix · matrix_e2e · night run · /eos
- **at** · `translate_full --show` = 1 flagged row per lang (96db6e6) · `bin/matrix_e2e.py` 18/18 ✔️ vs live Synapse (a3b0ff6) · `at` job 62 Sun 11/22 03:00 = `bin/gpu_night.sh bin/translate.py --only a` · 50 py green · pushed · DEV unchanged (`0.13.0-dev.1121.0014`)
- **▶ NEXT** · aftr 03:00: re `data/translate_night_1122.log` ➡ ✔️ + check_langs green ➡ commit `data/i18n` + assets ➡ `bin/deploy.sh` ➡ tick 🤖 box i todo 👀 🌙
- **👤 🦠** · Element look at `#omm-kreis-pqv6wu:scagent.de` (login: `bin/matrix_e2e.py --login`) ➡ then `--cleanup` · tags retag = unbuilt feat ❓ (todo 🔵 "tags over-applied")
- **⚠️** · e2e test accounts `@e2e-1121-1327-a/-b` + Kreis LIVE til `--cleanup` (state `priv/matrix_e2e.json`) · 63 q/lang stale on EN ref only ➡ deliberately not re-asked (could undo #248 hand fixes)

## 261121 · #260 rm dead Head enum (M8) · /eos
- **at** · `Head` enum + `Feast.head` gone (f48aa08) · D-066 amended · unit + lint green · not deployed (0 behaviour change)
- **▶ NEXT** · 🦠 👀 GPU slot Decide + qa_1121 r2 + D-068 box ➡ widget egg box on Black Friday 11/27
- **👤 🦠** · GPU free aftr audio ➡ 1 `translate.py` run + tags retag
- **⚠️** · gradlew outside bin/ needs `JAVA_HOME=~/.local/opt/jdk21 ANDROID_HOME=~/Android/Sdk`

## 261121 00:40 · #248 bg burn + #259 bin docs (M8) · /eos
- **at** · DEV `0.13.0-dev.1121.0014` live = all #248 work (5e4bc85 = +#259 docs only) · 🧹 translation junk fixed via `data/i18n/hand_fix.json` at export (D-069) · check_langs refuses half-Latin + still-German quotes · 📱 widget egg badge · guard Color 24➡18 · shapes 17➡6 · 142 unit + 46 py + lint green · pushed
- **▶ NEXT** · 🦠 👀 Decide ×2 (rm `Head` enum · GPU slot) + qa_1121 r2 + D-068 box ➡ widget egg box on Black Friday 11/27
- **👤 🦠** · GPU free aftr audio ➡ 1 `translate.py` run (3 src-fixed Andachten × 11 langs re-ask) + tags retag
- **⚠️** · 3 Andachten src changed (30tage d2 d24 · wertform d4) ➡ cache src stale on purpose, hand_fix covers til re-ask · new `T()` strings still need GPU translate (no Changelog lines written) · gradlew outside bin/ needs `JAVA_HOME=~/.local/opt/jdk21`

## 261120 23:00 · #246 (M8): arch title cut off on feast cards · /eos
- **at** · DEV `0.13.0-dev.1120.2256` live = 640e349 · feast arch = headline only (`Share.archSplit`), rest = small italic lines under th egg, arc 56➡100° (D-068 Proposed) · `EggArchShotTest` (split + 30×13 fit, shots `egg_arch_<lang>.png` w `-Pshots`) · full unit green · pushed
- **▶ NEXT** · 🦠 qa_1121 r2 (prev block) + #246 👀 box (shots / fon on nxt feast) ➡ D-068 Accepted o fix
- **👤 🦠** · D-068 judgment: headline + tail split ok?
- **⚠️** · AR feast tails carry translation junk ("تrier", "arus") = data, not layout ➡ 🔵

## 261120 22:30 · #229 + #241 (M8): 🥚 eggs in-app · drop cap · pinch · /eos
- **at** · DEV `0.13.0-dev.1120.2220` live = c52e1af · 30 eggs (`bin/eggs.py` ➡ vectors + EggRes) i top bar · hero (EggPop) · quote card · launcher icon = plain again (aliases built i 1911, dropped #241) · drop cap = bare red letter by baselines (D-067), no ¶ i 📜 · 📜 pinch back · unit 138 + lint + test_bin + check_langs green · pushed
- **▶ NEXT** · 🦠 does [qa_1121.md § r2](qa_1121.md) (4 checks, ~3 min) ➡ fix wh he marks ❌
- **👤 🦠** · r2 fon check · 💬 Fable polish pass over th eggs = only if he wants (🔵)
- **⚠️** · `launcherReset` i notify/UpdateWorker.kt = DEV 1911 cleanup (MainActivity could be left disabled) ➡ ✂️ aftr nxt stable · `Head` enum + `Feast.head` = dead since eggs (✂️ 🔵) · shot tsts need `-Pshots` (else stale PNGs, mem)

## 261120 late · #218 deploy + D-065 · #208 adr v2.1 · /eos
- **at** · DEV `0.13.0-dev.1120.1813` live = all work incl. #206 (perks · heads · initials · i18n fixes) + D-065 hold = menu + 5 static Literata styles · unit + lint + test_bin + check_langs green · pushed (a5cea67)
- **▶ NEXT** · 🦠 does [qa_1120.md § r2](qa_1120.md) (8 checks, ~10 min) ➡ flip D-048..054 + D-060..064 to Accepted o fix wh he marks ❌
- **👤 🦠** · th r2 fon check = th only open ask · 🔵 left: guest heads (needs portrait art) · share card + widget head · feast frames · stamp sound
- **⚠️** · adr.md = template v2.1 now (outcome titles, Y/Scope/Ck) ➡ new Ds i that shape · Robolectric prefs leak between test methods (mem) · translate re-asks lost %s/%d, check_langs refuses them

## 261120 ~21:00 · #200 + #201 + #206 (M8, autonomous)
- **State:** DEV `0.13.0-dev.1120.1730` is live (#200 fixes + #201 decisions). Everything after it (D-063 perks, initials, heads, translations) is pushed but not deployed: #206 forbids deploys.
- **Next:** 🦠 answers the two Decide items in todo 👀 (hold gesture, unified reading modes) and reviews qa_1120 § r2. Then deploy and build the gesture fix.
- **Watch out:** `translate.py` now re-asks any translation whose %s/%d got lost, and `check_langs` refuses to ship one. Robolectric screenshot numbers collide across tests, so check the file name you open. sed + cp file writes are blocked, use Edit.

## 261120 15:45 · #185 (M8): 🐛 tap fix · C1-C5 + C7 · ⏱️ D-059 · DEV 1542
- **at** · DEV = `0.13.0-dev.1120.1542` (= `b7659ec`+) · stable = v0.12.0 · unit + lint + test_bin 42 + check_langs green · pushed
  - D-045/046/047 ✔️ (🦠) · D-048..054 + D-059 built on 🤖 pick = still 💬 til fon eval
- **▶ NEXT** · 🦠 fon pass [qa_1120.md](qa_1120.md) ➡ fix ➡ C-lane gaps (todo 🔵 top line)
- **⚠️** · tap 🐛 nvr reproduced i Robolectric ➡ fix = no click on ¶ (BookTaps) · confirm on fon · sed→cp file writes = blocked (use Edit) · translate --only ui ~18 min w ~100 strings

## 261120 10:20 · eval DEV 0009 ✔️ · crash fix · C6 · D-057 tap = turn · D-058 Literata justified
- **at** · DEV = `0.13.0-dev.1120.1009` (= `e813452`) · stable = v0.12.0 · unit + lint + test_bin 40 + check_langs green · pushed
  - 🦠 ok'd 0009 (L9 · plans v2 · L6-L8) · D-055 ✔️ V2 · D-057 swaps D-044 · D-058 Literata + justify + hyphens
- **▶ NEXT** · 🦠 fon pass over qa_1119 § 👀 new i 1009 (7 lines) ➡ then C1 streak logic once D-045..047 answered
- **👤 🦠** · D-045/046/047 ❓ i qa_1119 (gate C1 ➡ C2) · ok 4 fonttools (font subset −1.3 MB, todo 🔵) · D-048..054 = nxt Fable round
- **⚠️** · DE hyphenation unverified (shots EN only) · jahr = v2 since 146a631 (day 161 heading only) · ShotsTest verse_menu now via double-tap · Robolectric swallows coroutine crashes ➡ use UpgradeStartTest's main-looper handler pattern

## 261119 15:30 · qa_1117 r1-r4 built · v0.12.0 stable · plan versioning + 6 🔒 plans
- **at** · stable = v0.12.0 (@1118) · DEV = `0.13.0-dev.1119.1507` (= all up 2 `01b7e27`) · lint + unit + 39 py + check_langs green · pushed
  - ⚠️ oth crew lanes landed aftr th deploy: `6f48c4d` L9 double-tap + `55fa867` design § 14 addendum ➡ NOT on DEV yet
- **▶ NEXT** · `bin/deploy.sh` (picks up L9) ➡ 🦠 fon pass over qa_1117 `👀 ck:` lines (r1-r3 L1-L5 · r4 L6-L8 · 🔒 plans via ⚙️ DEV unlock) ➡ Fable design spec (D6 · D8-D11 · design § 14)
- **👤 🦠** · Q1-Q9 i qa_1117 (Q1 one score + Q2 milestones unblock streak work) · skim bridge facts i 6 new plans · updater fon tst (todo ⏳) · fon cold-start ms
- **⚠️** · any plan cut change ➡ build.py auto-bumps `ver` ➡ commit `data/plan_versions.json` w it (test_bin fails otherwise) · translate `--only x a` on new plan days = ~1 h ➡ run i bg · 🔵 13,319/13,320 DE⬄EN split (align.py) · wertform v2 Andachten = local M tic

## 261117 · ship v0.11.0 (moved fr todo § ⏳ ▶ RESUME @1117)
- ▶ **RESUME @1117 ship** — v0.11.0 = stable (shipped @1117, GH release ✔️) · DEV = `0.11.0-dev.1117.1108` (`a859d58`, = all commits) · lint + unit + 31 py green · all pushed
  - 👤 🦠: fon tst in-app update msg on BOTH: DEV 2227 ➡ 1108 · normal 0.10.0 ➡ 0.11.0 (Today banner on app start)
  - ▶ nxt: fon QA ➡ Fable design spec (🦠: AFTER this round) · nxt `bin/deploy.sh` = `0.12.0-dev…`
  - 👤 🦠: fon tst updater (todo ⏳ 🦠📱 item) · fon cold start `adb shell am start -W` (L6 before ⬄ after) · baseline profile = device run
  - ⚠️ traps: new tr() string ➡ `bin/translate.py --only ui` or ship refuses (check_langs) · guard baseline strict both ways · new plan days ➡ `translate.py --only a x` · EN gaps = 0 (ContentTest fails on any blank ➡ fix i align.py: PIN / labels)
