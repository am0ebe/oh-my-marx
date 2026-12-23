① new: omm QA'd end 2 end + fixed (a11y · crash paths · perf · txt · hero contrast) ➡ **DEV 1.2.0-dev.1223.1800** live · 266 tsts + CI 1665 ✅ · chat e2e vs live 22/22 + 13/13
② look: [fon_sesh_1223.md](fon_sesh_1223.md) [🌲](http://tow:8020/pr/omm/fon_sesh_1223.html) = th 1 fon sheet (15 boxes)
③ ⏱ 🦠: ≤ 15 min fon sheet · + 1 word ("ship") 4 stable 1.1.1
④ ship stable **1.1.1** aftr th sheet (`bin/ship.sh patch` = outward: page + GitHub release) ❓
④ Today hero scrim: 3 : 1 as built (normal days look th same) ⬄ 4.5 : 1 (evy day's card bottom darker) · D-108 ❓
④ broken settings file ➡ app starts w fresh settings (lang · login reset, read log kept) ⬄ show an error · D-109 ❓
⑤ nxt: 🦠 walks th sheet ➡ 🤖 fixes wh breaks ➡ "ship" · public chat still waits on Impressum + Datenschutz picks ([v1_gaps_1223.md](v1_gaps_1223.md) § 🦠 picks)

## #693 blast 2 @1224 · ✂️ cut by usage limit aftr part 3a (resume ➡ [eos.md](eos.md) top block)
- ① new: th "flaky" reader tsts = th calendar (🎄 gift dialog 1224-1226 · 🦉 night badge 00-04 h) ➡ 1 clock, pinned i tsts · 3fcfb22 · 234 unit green on 🎄 night
- ② nightly red since @1218 = ops': live omm-api image stale (busybox r10, fix r12 · fresh build = r13 · fleet rebuilds only when th base tag mvs) ➡ 1 rebuild on th VPS + fleet trigger
- ③ not started: ♿ a11y deep pass · ⚡ perf numbers (emulator now on tow, ready) · 🔵 v1.2 items · 🧹 rest (dead code · 7 warnings)
- ⑤ nxt: `go on` ➡ 🧹 rest ➡ ♿ ➡ ⚡ ➡ 🔵 · no new ❓ 4 🦠

## phase log
- 1 🔍 gap list · 52d6eac · — · 🦊 w phase 3
- 2 🧪 QA: baseline 255 unit + 82 py ✔️ · lint 0 new · Matrix e2e vs live 18/18 · 4 audits: a11y 18 · crash 11 · txt 26 · perf 15 findings (perf = static, no emulator on tow)
- 3a 🐛 Kreis photo notif "image.jpg" ➡ "🖼️ Foto" · 2e5ea91 · KreisTest
- 3b ♿ a11y 10 fixes (🎧 bar names · TalkBack page turn · switch rows · targets) · 185fca8 · BookUi + ReaderGesture + DesignGuard
- 3c 💥 crash paths 10 fixes (bgGuard · settings corruption · lock-screen intent · backup quota) · 4014d07 · CrashPathsTest 2 + MatrixTest
- 3d ⚡ perf 9 fixes (tab fade 700 ➡ 180 ms · page turn i draw phase · scroll batches writes) · 734ea8f · full 260
- 3e ✍️ txt + page (dup badge · "Start a circle" · audiobook DE + EN · /k/ invite EN / DE) · 788671a · full run + lint
- 3f 🌍 13 strings × 11 langs by hand (`hand_ui.json`, D-110) · 93b8ee5 · test_bin 83 + check_langs · CI 1661 ✅ · 🦊 🔄 "report file stale" (no code finding) ➡ this rewrite
- 4 🎨 Today hero readable on evy gradient (D-108) · a61252c · HeroContrastTest 3 + shots
- 5a 🧪 lang-flip trigger rule · 98e59dc · BookFlipTest 3
- 5b 🧪 e2e: 🖼️ live photo round-trip 22/22 · `--app` revived 13/13 (dead since appkit module) · cleanup survives a net blip · 94f154b · test_bin 84
- 6 📝 fon sheet + adr D-108..110 + todo sync · 76ebdab · CI 1665 ✅ · DEV 1.2.0-dev.1223.1800 (deploylog 18:01) · 🦊 🔄 3 doc nits (DEVVER placeholder · orphan todo line · tst claim too wide) ➡ fixed i th nxt commit

## not done / honest gaps
- ⚡ perf = code-read only, nothing measured (no emulator, no fon on adb) ➡ sheet box 2 · 4 · 7 = th real check · R8 + baseline profile + stream-parse verses.json = 🔵 (need a fon smoke tst)
- 🧪 lang flip: only th trigger rule is unit-tested · real player stop + book swap = sheet box 9
- 🧪 `ReaderGestureTest.modeFlipsBeforeStored` = SKIPPED on CI again (run 1661) ➡ covered only locally · root cause still open (🔵)
- ♿ a11y rest (low) ➡ 🔵 · ✍️ txt: Changelog 1.1.0 "quote card" wording left (shipped notes, wd need 11 re-translations)
- 🗣️ repo-guard read a Kotlin fn reference (2 colons + a 2-letter hex-looking name) i a tst as an IPv6 address (PII 🔴) ➡ push blocked · I renamed th fn + rewrote th unpushed commit as th guard advises (no allow rule) · 4 shas changed
- 🗣️ DEV version jumped 2 **1.2.0**-dev (apptool: 1.1.0 shipped ➡ nxt minor) · stable patch wd still be 1.1.1
- 🗣️ a DEV deploy also refreshes th public /k/ invite page (EN dflt now) — it's i `publish_done`, noted i deploylog w undo
- 🧹 today's 6 e2e test accounts + 3 test Kreise = cleaned (`--cleanup 1223`) · 2 older state files (1130 · 1203-buddy) untouched
