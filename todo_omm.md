▶ resume ➡ [🔗 eos.md](eos.md) (top block)
_✂️ rule (🦠 @1113): drop candidate ➡ flag `✂️` on its line, nvr rm wo 🦠 ok · dropped @1113 ➡ [notes.md § 🗃️](notes.md)_

## 🏔️
- ✂️ _whole block below = drop candidate: th chat is out (🦠 #831, [D-130](adr.md)) · 🦠 ok ➡ rm_
- ✂️ 💬 **1.1 = public chat on stable** (no date · gate = ops #532 Draupnir + MON live ✔️ @1206) ➡ `PUB_ON = true` ➡ `bin/ship.sh minor` · all else optional ➡ [maintenance.md](maintenance.md) § ❄️
  - ✔️ 🤖 #596 all app pieces built: 🙈 block ([D-105](adr.md)) · Datenschutz draft [datenschutz.md](datenschutz.md) · buddy bot answers Lesesaal notes · #597 update DL retry + ETA ([D-106](adr.md))
  - [x] 🤖 CI 1548 ✅ · **DEV 1.1.0-dev.1211.1801** live (deploylog 18:02)
  - [ ] 🦠🧪 **chat card ~10 min** (DEV 1.1.0-dev.1211.1801 · side 2 = bot on tow)
    0. ⬇️ fon: banner / ⚙️ ➡ Update ➡ bar shows "N / 33 MB · ~X s left" (#597) · optional: flight mode mid-DL ➡ "Connection lost" + **Retry** ➡ goes on
    1. 👥 ➡ Kreis ➡ Gründen ➡ Einladen ➡ code ➡ tow: `cd ~/gopro/go/pr/omm && bin/matrix_e2e.py -b CODE` (o tell crew th code)
    2. Kreis ➡ „Aktualisieren" ➡ bot's hello + Amen ✔️ · write "hallo" ➡ Aktualisieren ➡ bot's „angekommen" ✔️
    3. Today ☭ Amen ➡ bot terminal prints 🙏
    4. 📖 Kap 8 any page ➡ Note w „👥 auch im Lesesaal" ➡ bot prints 📖 + answers on th same page ➡ 💬 Lesesaal sheet ➡ bot's note ✔️
    5. hold bot's note ➡ dialog ➡ **🙈 Hide everything from Genosse Testbot** ➡ note gone · ⚙️ Settings „🙈 Hidden: 1" ➡ Show again ➡ back ❓ wording ok?
    6. 👥 🍺 Stammtisch ➡ "Can't reach" = expected (room closed til flip)
    7. done ➡ `bin/matrix_e2e.py --cleanup buddy`
  - 🦠 4 open picks b4 th flip (rec = 1st)
    - block (chat_public ❓6) = built as D-105 (Stammtisch + Lesesaal, not Kreise) ➡ keep ⬄ drop ❓
    - chat_mod ❓2 pings = as § 📡 table (1st msg o a new usr · bot acted · report · join wave · > 50/h · 20:00 digest) ⬄ digest only ❓
    - chat_mod ❓3 reports = ping only, 🦠 decides ⬄ ≥ 2 reporters ➡ Draupnir redacts ❓ · + ops Q "Caddy report route live?" = yes (else reports nvr reach ntfy)
    - Datenschutz + Impressum (❓8) = Impressum b c/o address svc (~5-10 €/m) ⬄ a own name + address ⬄ c none ❓ · then read [datenschutz.md](datenschutz.md) ½ min ➡ 🤖 wires web `/datenschutz` + app ⓘ
  - [ ] 🤖 aftr picks: wire Datenschutz ➡ 🦠 "flip" ➡ ops `omm_chat flip --go` + `PUB_ON = true` + `bin/ship.sh minor` = 1.1.0
  - [x] 🦠🧪 @1203 19:55 Kreis EAWDK5 ⬄ bot: 🦠 wrote „Hey testbot, was geht?" ➡ bot got it live + answered ➡ 🦠 saw th reply (🦠: "wrote in kreis. and bot replied") · Amen + 📖 Note w 👥 = not sent (bot saw none) ➡ fold into th friend tst
  - [ ] 🦠🧪 ➡ [v1_checks](v1_checks.md) 11 · **friend tst** (🦠 @1203 "still need to try chat with friend"): 2 real fons · Kreis code ➡ chat both ways · Amen · 📖 Note w 👥 ➡ friend sees it i th Lesesaal
  - ✂️ ~~🦠🧪 chat tst~~ (= v1_checks 11 now · old recipe kept 4 ref): fon DEV ➡ 👥 Kreis ➡ Gründen ➡ Einladen ➡ code 2 omm ➡ `bin/matrix_e2e.py --buddy CODE` = bot = side 2 (joins · hi + Amen · answers evy msg) ➡ tap „Aktualisieren" ➡ write · Amen · 📖 Note w „👥 auch im Lesesaal" ➡ bot prints it live · recipe [dc_1129.md](dc_1129.md) § 2
  - [ ] 🦠 💬 **public chat 1st** (🦠 @1205 #515 · [D-100](adr.md)) ➡ 8 ❓ [chat_public.md](chat_public.md) + mod [chat_mod.md](chat_mod.md) (#524 · ✔️ #528 Draupnir + libertarian + MON + rate limit · 3 ❓ left) ➡ 🤖 build (~2 sesh) + 👤 ops part (Draupnir · forwarder · MON · rate limit)
    - ✔️ 🦠 @1205 direct: "sure go ahead w bot · also add the public matrix room" ➡ recs taken 4 ❓1-3 + 7 (1 room · 🍺 Stammtisch / EN Common room · feedback same room · no notif) · still ❓: block (6) · Datenschutz/Impressum (8) · chat_mod name / pings / reports
    - [x] 🤖 app: 👥 tab top Panel ➡ `ui/Stammtisch.kt` (joins `#omm-stammtisch`, nvr creates · 🛡️ squat guard: room counts only if `@ommadmin` made it · house rules · hold = report / own = delete · 1 msg / 5 s · ≤ 500 chars) · **DEV only** (`PUB_ON = IS_DEV`, stable = aftr th D-100 gate) · `StammtischTest` 6 + `MatrixTest` 2 (creator · `joinPub` leaves a squatted room) · join only on opening th Stammtisch, nvr on th 👥 tab · 193 unit + lint ✔️ · ⏳ CI + DEV deploy = nxt · translate 11 langs ✔️ (check_langs)
    - [ ] 👤 ops (sent 2 M8 @1205): create `#omm-stammtisch` **as `@ommadmin`** (public join, world-readable, not i directory, not federated · ⚠️ soon: any usr cd claim th alias 1st ➡ app's guard says "closed", ops wd then rm th squatter's alias) + Draupnir ➡ [chat_mod.md](chat_mod.md) § 👤 1-5 · til then DEV says "can't reach th common room"
    - [ ] 🤖 stable gate (🦠 @1205 ✔️): ops #532 makes th room public once Draupnir + MON alerts r live ➡ then `PUB_ON = true` + ship · bot = **Genosse Bot** · ❓6 block ✔️ built D-105 · ❓8 Datenschutz/Impressum ➡ picks above (#596)
    - [ ] 🦠🧪 DEV aftr ops' room: 👥 ➡ 🍺 Stammtisch ➡ rules box reads ok? ➡ write "hallo" ➡ shows · 2nd fon (friend tst) sees it + hold = report ❓
  - ✂️ 🦠 D-092 3 ❓ = folded into D-100 (#515): ❓1 ➡ chat_public ❓1 (Kreis + public room) · ❓2 ➡ chat_public ❓4 · ❓3 overturned · old txt: in-app chat = Kreis as is (rec) · per-install signup token = aftr v1, b4 strangers (rec) · v1 audience = friends only, D-073 gate stays (rec)
  - [ ] 🦠 ➡ [v1_checks](v1_checks.md) 4-6 · ½ min × 3 reads (👀 § 💬 Matrix): delete-account dialog txt · grey id PNG · report PNGs ➡ D-072 · D-076 · D-077 · D-088 Accepted
  - [ ] 🤖 fix wh th tst breaks ➡ DEV ➡ 🦠 re-tst only th broken step
  - [ ] 👤 ops: 1 real `/report` lands i th continuwuity admin room + who reads it · signup rate limit / captcha only if audience > friends (D-073)
  - [ ] 👤 ops: 2 orphan test accts `e2e-1130-1446-a/-b` + Kreis `#omm-kreis-7ymqtu` (state lost, needs admin deactivate) · low prio

## 🎯 sprint goal
- 🛠️ **maintenance mode** (🦠 @1206 · #544 "only change once i a while on feedback") ➡ [maintenance.md](maintenance.md) · 🐛 ➡ 🔵 · 💡 ➡ 💭 · old 0.9.x QA rule ✔️ (v1 shipped)

## ⏳
- 🔥 🤖 **#730 signing key** ([D-120](adr.md)) · DEV 1223 / 1224 = wrong key, no fon cd update · ✔️ key pinned · gate + rollback · app says why · nightly ck
  - ✔️ #732 @1226: update tst green (DEV 8 / 8 · stable 10 / 10) ➡ DEV **1.2.0-dev.1226.1347** live w th right key · 💥 full phone = app died at start (1.1.0 too) ➡ fixed
  - ✔️ kit part ➡ `pr/appkit` v0.5.0 (same files as `appkit/` here) ➡ cali can `subtree pull`
  - ✔️ #747 ➡ #804 @1229 ([D-128](adr.md)): y 1226.1347 + 1.2.4 were refused = 1224 (wrong key `bf4f7628`) sat on th fon (download log + 1226 shot, strong guess) · a tap alw asks now (kit 0.8.0) · Save my data / Bring it back · report mail
  - 🦠🧪 proof build DEV **1.2.5**: DEV app ➡ Heute ➡ banner ➡ **Install** ➡ Android asks ➡ Yes ➡ Heute says "Update worked" ❓ · refused ➡ "Send report", nothing else, no uninstall
  - then notes still there? ➡ [fon_sesh_1223.md](fon_sesh_1223.md)
  - 🦠 stable ship = his word only · 1.1.0 readers still hv th full-phone crash til then
- 🔁 maintenance: feedback in ➡ 1 line here (🐛 🔵 top · 💡 💭) ➡ patch path [maintenance.md](maintenance.md) § 🩹
- 🦠📱 **fon tst: updater** (D-038 · steps 1-4 ✔️ @1122) · step 5 silent ❌ GrapheneOS @1123 (🦠) ➡ **D-083: dflt OFF, banner ➡ Install = main** (#345) · silent stays opt-in, a refused silent try now asks (notif "Tap = install")
  6. ✔️ 🤖 #352 ③ `PinchScaleTest` (real app, Robolectric): 📜 Scroll ➡ pinch = txt grows + saved ➡ 📖 Pages = same size ➡ 📜 again = same · mutation (no pinch i 📜) = red · 🦠 fon step dropped
  - ❌ any step ➡ screenshot (auto-lands i `/opt/pix_fon`) + step nr ➡ 🤖
  - 🧮 **updater matrix** (@1116 · @1122: normal APK ✔️ fon) (same code both channels, only th URL differs: `/` ⬄ `/dev/`)
    | | APK (browser) = main (#327) | Obtainium = 2nd |
    |--|--|--|
    | DEV | ✔️ unit tsts · same code as normal (fon ran on stable) | ✔️ fon: Obtainium 1h ck auto-updated (🦠) · app's own notif ➡ obtainium://refresh = unit tst only |
    | normal | ✔️ fon @1122 (🦠): 0.12.0 browser APK ➡ 0.13.0 via in-app updater (notif/banner ➡ Install ➡ confirm) · ❌ silent on GrapheneOS @1123 ➡ opt-in only (D-083) | ✔️ Obtainium follows th page (same as DEV) |
    - 0.9.0 ➡ 0.10.0 APK users: banner ➡ page ➡ install by hand 1× (then 1-tap / silent fr there)

## 👀
- _🦠 boxes below + [v1_checks](v1_checks.md) = optional, not a gate (maintenance @1206 · #544)_
- 🔎 **#864 honest small things** (@270101 · [D-135](adr.md)) · DEV 1.2.8
  - [x] 🤖 309 app + 124 script tsts · CI 1841 ✅ · update tst 36 / 36, live · 4 screens looked at
  - [ ] 🦠 20 s, optional: DEV app ➡ Pläne ➡ Tag 2 ➡ end o ¶ 8,23 „Hier lässt die App eine Tabelle weg." = reads ok?
- 🚪 **#861 a new reader's 1st 3 days** (@1231 · [D-134](adr.md)) · DEV 1.2.7
  - [x] 🤖 305 app + 123 script tsts · CI 1831 ✅ · update tst 36 / 36, live · walked on th emulator DE day 1 ➡ 3, EN day 1
  - [ ] 🦠 1 min: DEV app ➡ Heute lesen ➡ scroll halfway ➡ close th app ➡ open ➡ Heute lesen = same line? · day 1 starts w „Der Kapitalist hat die Arbeitskraft … gekauft" (vampire ¶, ~5 min, 3 less than oth days): good opener ❓
- 🎯 **#831 core = read a part a day** (@1230 · [D-130 .. D-133](adr.md)) · DEV 1.2.6
  - [x] 🤖 CI 1818 ✅ · update tst 18 / 18 on Android 15 + 17 · emulator: 40-day streak ➡ part read ➡ 41
  - [ ] 🦠 DEV app ➡ Install ➡ Home ➡ "Heute lesen" ➡ read ➡ "Tag geschafft" ➡ ☭ hits th star: feels right ❓ (7 / 21 read days ✔️ #864)
- 🌐 **#769 13 langs** (@1227 · [D-123](adr.md)) · ~900 spots i th wrong language fixed · DEV 1.2.3
  - [x] 🤖 `bin/slips.py` = 0 · `LangWalkTest` 0 findings · 324 unit + lint · CI 1771 ✅
  - [ ] 🦠 know sb who reads ar · hi · bn · ur? ➡ send them that lang's rows (~40 short lines, recipe i D-123) · nobody = leave it, labels i these langs stay "as good as th model + me" ❓
- 📱 **all fon boxes = 1 sheet** (#679 @1223) ➡ [fon_sesh_1223.md](fon_sesh_1223.md) · 18 boxes · ≤ 19 min · 1 DEV build (**1.2.0-dev.1224.0539** @1224, + #693) · folds evy 🦠🧪 box below + v1_checks ⓪ + th 🏔️ chat card ➡ tick there, 🤖 syncs th old boxes
  - [x] 🤖 #679 QA pass: 266 unit + 84 py + lint green · CI ✅ · Matrix e2e vs live 22/22 (API, incl. 🖼️ photo) + 13/13 (real app UI) · a11y · crash paths · perf · txt · hero contrast ➡ [blast_1223.md](blast_1223.md)
  - [ ] 🦠🧪 th sheet (≤ 19 min, boxes 16-18 = #693 a11y) ➡ then "ship" = stable 1.1.1 (`bin/ship.sh patch`, outward)
  - [ ] 🦠 3 crew defaults 2 nod o flip: hero scrim 3 : 1 ⬄ 4.5 ([D-108](adr.md)) · broken settings file ➡ fresh one ([D-109](adr.md)) · hand-written UI translations ([D-110](adr.md)) ❓
- ⚡ **#693 perf** (@1224 · [D-113](adr.md)): release = R8 + baseline profile + stream parse · emulator, median o 10, b4 ⬄ aftr back 2 back (`bin/perf_bench.sh`): content on screen 386 ➡ 332 ms (−14 %) · fresh install 460 ➡ 386 ms (−16 %) · APK 25.4 ➡ 15.7 MB (−38 %) · scroll = no change
  - [x] 🤖 R8 APK walked on th emulator: 5 tabs · ⚙️ · lang ➡ ES · Amen ➡ badge · book link ➡ 0 crashes · `ContentDecodeTest` 3 · `test_bin EmulatorScripts` 5 · full suite
  - [x] 🤖 CI 1685 ✅: R8 builds on th runner (1 G heap · job 4 ➡ 14 min, limit 60) · numbers re-measured aftr 🦊 (th 1st write-up said −20 %)
  - [ ] 🦠🧪 right aftr "ship", 1 min: stable app ➡ Today · Read · a chapter · 🎧 play 10 s ➡ all fine? (th DEV app = unshrunk code, so this = th 1st real fon run o R8 · broken ➡ 🤖 ships 1.1.2 unshrunk · o say "ship, no R8") ❓ ➡ sheet § aftr
- 🔍 **#710 book search + ♿ a11y rest** (@1225 · 59636fc + 4df2e37 · [D-116](adr.md)) · field on top o 📚 Read ➡ hits replace th chapters ➡ tap = reader at that ¶ · typo fix · refs · 13 langs · a11y: 26 findings i th screens #693 skipped ➡ fixed ➡ [blast_1223.md](blast_1223.md) § #710
  - [x] 🤖 local: full unit suite + lint rc 0 (`BookSearchTest` 10 · `BookSearchUiTest` 2 · `A11yAuditTest` baseline 6) · 93 py · check_langs ✔️
  - [ ] 🤖 CI ✅ (1713 @1225 · a11y audit walks th search too, 0 findings) · left: DEV deploy + deploylog ➡ sheet box 19
  - [ ] 🦠 search on 4 evybody at th nxt stable ⬄ DEV only (`SEARCH_ON`) ❓
- 🛡️ **#717 + #727 whole-repo review** (@1225-26 · 001ba35 ➡ pt10 · [D-117](adr.md) · [D-118](adr.md) · [D-119](adr.md)) ➡ [review_1225.md](review_1225.md) = top 5 + 4 tables · 40 rows fixed: 36 w a tst 4 th fix · 3 w a tst th stops short (page-turn race: th clamp only · Kreis notification post: fon only · 🎧 player: only its rule, th rest needs 1 emulator walk ➡ 🔵) · 1 wo a tst (dead code, grep only) · gitleaks 0 / 554 commits · trivy 0
  - [x] 🤖 303 unit (0 red · 19 skipped = shots / live gates) + lint 0 · server 18 (ruff · bandit · cov 95 %) · test_bin 101 · check_langs ✔️ · CI 1717 ✅ (pt9)
  - [ ] 🤖 🦊 ✔️ (run log = 1 place: [review_1225.md](review_1225.md) § tools, 🦊 row · code + tsts match th order since run 6, th 🔄s since = doc sync) ➡ DEV deploy + deploylog (same deploy as #710's box)
  - [ ] 🦠 fon, 20 s ([D-119](adr.md)): 📚 Read ➡ any chapter ➡ turn 3 pages fast, rest on th 4th ➡ th small "👥 N×" i th page's head line (left o "MEW p. …") shows ~1.5 s aftr u rest (was right aftr each turn) ➡ fine o too late ❓
  - [ ] 🦠 3 min: top 5 + th 3 ❓ there (privacy txt ⬄ backup · counter cap 50 000 · leave-Kreis offline) · top 1 = release-key backup, hands-on ❓
  - [ ] 🦠 review file i th public repo ok ⬄ move 2 `priv/` ([D-118](adr.md)) ❓
- ♿ **#693 a11y deep pass** (@1224) · audit tst walks th real app (20 screens · 1× + font 200 %): ~110 findings ➡ 6 left i `a11y_baseline.txt` (5 by design · 1 = th hero ❓ above) ➡ [blast_1223.md](blast_1223.md)
  - [x] 🤖 `A11yAuditTest` green (names · 48 dp targets · headings · contrast fr pixels · cuts at 200 %) + 231 unit · lint 0 · check_langs ✔️ · CI 1685 ✅ (1676 red = 1 real finding only th runner saw: page 2's running head cut at 200 % ➡ fixed, audit walks there now)
  - [ ] 🦠 look, 1 min: `o android/app/build/a11y/200_01_today.png` (+ `200_02` · `200_06` · `200_15`) = th app at font 200 % · week row = dark discs + white letters now (was light discs) ➡ ok? ❓
  - [ ] 🦠🧪 TalkBack, 3 min (DEV 1224.0539) ➡ sheet box 17 (+ 16 week-row look · 18 font max) ❓
- 🧪 **#618 fon round 2** (🦠 fon tst DEV 1212.0352) · DEV = see deploylog (aftr CI ✅)
  - [x] 🤖 ① 3× out (max 2×, stored 3× = 1×) · ② Leseplan = th 1 book player ([D-107](adr.md)) · ④ Kreis: Stempelkarte + Amen hint out · ⑤ composer 😊 + ➤ + 🖼️ (Kreis) · ⑥ ¶ menu 🔗 Link ➡ chat "📖 Kapital 1,3" tap = reader there · tsts: BookUi · Stammtisch · ChatImage · Kreis
  - [ ] 🦠🧪 ② Leseplan 🔊 ➡ bottom bar + lock screen show · ⏩ works · stops aftr th day's last ¶
  - [ ] 🦠🧪 ⑤ Kreis chat: 😊 ➡ panel ➡ ✊ into th field · ➤ sends · 🖼️ ➡ pick a cam photo ➡ shows i th chat (both fons) · looks ok? ❓
  - [ ] 🦠🧪 ⑥ 📖 a ¶ ➡ menu 🔗 Link ➡ paste i Kreis ➡ "📖 Kapital …" ➡ tap ➡ same ¶ opens
  - ✔️ 🦠 @1217 #646 book-link landing page `<web>/b/` live: shows th ¶ i any browser (DE/EN · chapter · MEW page · old ids redirect) + Android 📖 open-in-app · `bin/book_web.py` chapter json · 09dfbb5 · CI 1618 ✅ · deploylog 21:21 · headless ck live `?v=13,105` `?v=1,3&l=de` `?v=14,37` ✔️
    - [ ] 🦠🧪 fon: tap a `scagent.de/oh-my-marx/b/?v=13,105` link i Signal/Telegram ➡ passage shows · 📖 btn opens th app at that ¶ · looks ok? ❓
  - ❓ 🦠 🖼️ images i th public Stammtisch too? rec: not yet (Draupnir can't see pictures ➡ 1st a report path 4 images)
  - ❓ 🦠 ③ Stammtisch = closed by design til ur "flip" (ops `omm_chat flip --go`, waits on datenschutz) · open it? 
- 🧪 **#616 fon fixes** (🦠 fon tst DEV 1.1) · DEV **1.1.0-dev.1212.0352** (CI 1571 ✅ · deploylog 03:52)
  - [x] 🤖 ① "What's new" popup aftr update (once per new lines · fresh install silent) + 🐛 1.1.0-dev nvr counted 1.1.0 as pending · 1.1.0 notes × 11 langs · UpdateStepTest ✅
  - [x] 🤖 ② quote card 🔊 = book's ¶ clip (DE + EN) when no quote-pack clip · Leseplan 🎧 EN = plays (was wish mail) · AudioBookTest + BookUiTest ✅
  - [x] 🤖 ③ ⏩ 1 ➡ 1.25 ➡ 1.5 ➡ 2 ➡ 3 ➡ 0.8 · lock-screen icons 2×/3× · BookUiTest ✅
  - [ ] 🦠🧪 ① DEV app ➡ Install 1212.0352 ➡ open ➡ "What's new · v1.1.0" pops once (7 lines) ➡ Ok ➡ reopen = no popup · lines read ok? ❓
  - [ ] 🦠🧪 ② Today ➡ quote card 🔊 "Listen" ➡ plays th whole ¶ fr th book, no "Load th AI voice?" · "AI voice · …" line under it · Leseplan 🎧 i English ➡ plays
  - [x] 🦠🧪 ③ 🎧 ⏩ 2× / 3× · 🦠 @1212: 3× breaks th voice ➡ out (#618), 2× stays
- 🇬🇧 **EN audiobook** (#568 · [D-104](adr.md)) · pack live `voice/book/en/` (297 MB · deploylog 261211 00:04) · app picks DE / EN by UI lang · re-pack #591: 312 MB · 15 gaps (deploylog 06:05)
  - [x] 🤖 `book_pack.py -l en` 31 zips + manifest · curl manifest = en · 31 ch · BookUiTest 16 ✅ · CI 1514 ✅
  - [x] 🤖 DEV **1.1.0-dev.1211.0022** (CI 1521 ✅ · 1519 = JVM flake) + deploylog 261211 00:22
  - [ ] 🦠🧪 fon (~4 min, DEV 1211.0022): ⚙️ lang English ➡ 📖 Kap 1 ➡ 🎧 ➡ "Load · 312 MB … in English" ➡ plays "Chapter 1. Commodities" · lock screen = "AI voice · omm-en-d" · ⚙️ back 2 Deutsch ➡ voice stops, 🎧 = DE book · voice ok 4 1 h? ❓
  - [ ] 🦠 👂 re-rolled short headings (#591, audio's 12): play `~/gopro/go/pr/omm/priv/book/en/` Kap 3 + 13 + 23 heading clips (`*_p.opus` i th zips) ➡ clear? ❓
- 🦠 **v1 gates = 1 page** ➡ [v1_checks.md](v1_checks.md) (12 lines · 15 min sesh + 2 own slots ≈ 31 min · #515 · #524 · #528) · supersedes th v1 boxes below
- 🦠 **all open picks + boxes = 1 page** ➡ [dc_1129.md](dc_1129.md) (7 items · ~22 min · ranked by unblocks most · #420) · @1129 #424: 3 ✔️ · rest open
- 📱 **DEV 0.15.0-dev.1129.2258 = 3 checks, ~2 min** (batched @1130: 🔢 fractions [D-094](adr.md) · 🎉 holiday preview [D-095](adr.md) · 🔊 sounds [D-035](adr.md)) · all 🤖 boxes ✔️ (tsts + CI 1278 · 1284 · 1297 + deploylog) · built details ➡ git `64c8936` `0f69a54` `bc4b4c6`
  - [ ] 🦠 🔢 📖 Kap 5 S. 205 "**2½** Arbeitstage" + Kap 3 S. 114 "¹⁄₁₅ usw. Pfund Gold" ➡ read as fractions? (中文 · ar = bonus) ❓
  - [ ] 🦠 🎉 ⚙️ "Holiday preview (DEV)" off ➡ Today = normal app (no workbench, real day) · on ➡ back · ⚠️ Unlock-all no longer shows th workbench ❓
  - [ ] 🦠 🔊 ⚙️ "Sounds" on ➡ 2 📖 page turns + Amen (+ badge = 2 chimes) ➡ ok o too loud / cheap? ❓
- 🦠🧪 **Matrix chat tst 1st** (🦠 @1129 #424 "test th chat first") ➡ ~10 min, 2 sides · recipe [dc_1129.md](dc_1129.md) § 2 ➡ then ❓ 5 6 7 (D-092)
- 🩹 **📖 ⬄ 📜 = local state 1st** (#400, was 🔵 aftr #386) · ReadScreen `modeTap` (null = stored, set once = local wins, no flicker on 2 fast taps) ➡ chip + list flip at once, DataStore persists aftr · tst `modeFlipsBeforeStored` holds th DataStore write ➡ red wo fix ("chip flipped … b4 th write"), green w · local 163 ✔️ + lint
  - [x] 🤖 CI green: run 1246 ✅ · DEV 0.15.0-dev.1128.0204 live (deploylog)
  - [ ] 🦠🧪 DEV: chip tap = instant flip, mode kept aftr leaving + reopening th reader
### 🌙 night run (#248 · 🦠 ✔️ @1121)
- **🏷️ tags retag scheduled** (M8 @1121 · D-071) `at` job 63 · Sun 11/22 03:00 · `bin/gpu_night.sh bin/retag.py` (1867 Verse, ~1 h) ➡ log `data/retag_night_1122.log` ➡ `data/tags.jsonl`
  - built: `bin/retag.py` (0-2 topics ABOUT, weight 1-3) ➡ build.py `tw` ➡ Marxoskop chip pool = weight ≥ 2 · < 30 ➡ ≥ 1 · no data ➡ old `t` (= today) · `t` + plans untouched (D-042) · tsts: `Retag` 3 py · `marxoskopPoolPrefersAboutTopicsWithGuard`
  - [x] 🤖 `bin/retag.py --stats` all ✔️ (≥ 30/chip) ➡ `bin/build.py` (only `tw` added i verses.json) ➡ unit green ➡ commit `data/tags.jsonl` + assets ➡ deploy DEV (w th translate box above = 1 deploy)
  - [x] 🤖 print 3 quotes per chip (Chef · Miete · …) i th log tail ➡ 🦠 reads there, no fon · `bin/retag.py --peek 3` (f88ebe5)
  - 🌙 #308: retag ✔️ (af467a1) · translate died 644 ➡ wrapper fixed (69ad337) ➡ re-run ✔️ (5825b09) · build `tw` ✔️ (9dab3b6) · 146 unit green · both boxes: only th DEV deploy left
  - [ ] 🦠 1 min: `tail -40 data/retag_night_1122.log` ➡ quotes about their chip? (rec ✔️ if ≥ 2/3 fit · was ≈ random · #308 read ≈ ½, F16)
### 🐙 M8 cd decide
### 🏔️ v1
- **🔊 AI voice packs, app side** (D-085 · #345 ③ · audio contract) · 🔊 on a quote card ➡ "Load · N MB?" ➡ pack clip, else phone voice · ⚙️ Mine row · hidden til a pack exists
  - [x] 🤖 `VoicePackTest` 10 · real dry pack 20/20 sha match · 150 unit + lint + check_langs green
  - [ ] 🦠 aftr th 1st real pack (audio): DEV ➡ Today 🔊 ➡ dialog txt + MB ok? ➡ voice plays + "🔊 KI-Stimme · …" line under th card · same sesh: plan's 🕯️ Andacht 🔊 (header, right) plays its clip + label next 2 it (D-087)
  - [x] 🤖 D-087 Andacht 🔊: `AndachtVoiceTest` · `VoicePackTest.idsMatchTheContract` + `andachtClipFollowsItsText` · 157 unit + lint green
  - [x] 🤖 #351 D-089 label i reader's lang (was German "KI-Stimme" i all 13) · D-090 `bin/voice_up.py` (ck + `-u` upload, 1st = `-y` ❓ newly public) + DEV rechecks manifest evy 10 min · D-091 CI `langs` job · 159 unit + 63 py + lint green · DEV `0.14.0-dev.1126.2319`
- **🧺 start at LEVEL 1 w a name** (🦠 scrap @1126 · D-084 Proposed · #345) · new reader = LEVEL 1 "Ware / Commodity" (Kapital's 1st word) · old 7 ranks = levels 2-8 · perks unchanged (on cards)
  - [x] 🤖 `LevelTest` · `MineLevelTest` (real screen) · `MomentsShotsTest.rank3` = LEVEL 4 · 140 unit + lint + check_langs green
  - [ ] 🦠 ➡ [v1_checks](v1_checks.md) 10 · ½ min, DEV ⚙️ Mine (fresh install o 🧪 Testmodus): "LEVEL 1 · Commodity" ok? name alt: Lehrling / Apprentice · Lohnarbeiter / Wage labourer · badge = faded shovel (rank 2's) ➡ own 🧺 art? (➡ D-084 Accepted)
- **🔄 updater dflt OFF = banner ➡ Install main** (🦠 @1123 · D-083 · #345) · kit `AUTO_DEFAULT = false` · refused silent try (GrapheneOS) ➡ "Tap = install" notif + no retry 4 th version
  - [x] 🤖 `UpdateWorkerTest` nvr touched ➡ NOTIFIED · ON ➡ SILENT · OFF ➡ NOTIFIED · `refusedSilentInstallAsksInstead` · `refusedForegroundInstallPostsNothing` · 137 + 17 unit + lint green
  - [x] 🤖 #352 stable **v0.14.0** shipped (🦠 scrap "ship dev and normal" · D-083 re-confirmed "dflt off") · Changelog 6 lines (Was ist neu) · ⚙️ row txt: ON "not on every phone — then the app asks" · CI 1195 ✅ · deploylog ✔️
  - [ ] 🦠 ½ min, stable o DEV ⚙️ ➡ Was ist neu: 0.14.0 lines read ok? (`python3 bin/notes.py 0.14.0`)
- **💬 Matrix v1 — wh's left** (aftr th in-app tst, 1 list · 🤖 = can build · ❓ = 🦠 picks)
  - ✔️ 🤖 **delete my account** built @1121 (D-072 Proposed): ⚙️ under Name ➡ "Delete account" ➡ confirm ➡ **redact evy own msg (D-076)** ➡ Matrix deactivate ➡ app forgets account + Kreise · DEV `0.13.0-dev.1122.1353`
    - [x] 🤖 `MatrixTest.deactivateErasesWithPasswordAuth` + `redactAllMineWalksEveryRoomAndPage` · `--app` 13/13 vs live continuwuity (step 13 = app's Kreis msg gone 4 B) · check_langs green
    - ✔️ #311 F3 (night: continuwuity ignores `erase`) ➡ app redacts 1st · fail/offline ➡ stops b4 deactivate (D-076)
    - [ ] 🦠 ½ min, read here: dialog **"Delete account?"** "Deletes your comments and circle messages, then your account on scagent.de, and you leave all reading circles. Anyone who already loaded them may have a copy; in circles you left earlier they stay. Your notes, bookmarks and stamps on this phone stay." [Delete] [Keep] ➡ ok? (D-072 + D-076 ➡ Accepted)
  - ✔️ 🤖 **🪪 name spoof** (#311 F4 · D-077 Proposed): oth ppl's comments + Kreis msgs show th real id muted aftr th name: **strix** `strix-ab12 · 3 min ago` · fr Element elsewhere = `@x:matrix.org` · DEV 1353
    - [x] 🤖 `MatrixTest.handleShowsTheUnspoofableId` (caught 1 🐛: "strix" fr matrix.org hid th id) · 148 unit + lint green
    - [ ] 🦠 ½ min, PNG (#366, no live sesh): `o priv/img/mx_ids_de.png` ➡ grey id aftr th name reads ok? (D-077 ➡ Accepted)
  - ✔️ spam · lost fon · no E2E = accepted 4 v1 · report + mod = gate b4 strangers (D-073 · #307)
  - ✔️ 🤖 **🚩 report a comment** (D-088 · #349): hold someone else's comment ➡ "🚩 Report this comment?" ➡ Matrix `/report` ➡ continuwuity admin room · DEV `0.14.0-dev.1126.1931`
    - [x] 🤖 `MatrixTest.reportPostsReasonToTheEvent` · `CommentReportTest` 3 · 155 unit + lint green
    - [ ] 🦠 ½ min, PNG (#366): `o priv/img/mx_report_de.png` + `mx_reported_de.png` · EN txt: dialog "Spam, hate or abuse? The scagent.de admins see the report. The comment stays until they decide." · result "🚩 Reported. Thanks — we'll take a look." · ⓘ "Hold someone else's comment = report." ok?
    - [ ] 👤 ops: 1 real report vs continuwuity (was Matrix sesh, ✂️ #366 ➡ ops: 2 test accts, B reports A via `/report`, o 1st real report) ➡ lands i th admin room? who reads it?
  - 🤖 Kreis = hourly poll, no push (UnifiedPush/ntfy = 🔵 community ideas) · fine 4 v1
  - ✔️ client-IP retention (#341, ops src-read): 1 IP per device, overwritten, no purge ➡ README § Known gaps fixed (F15) · 👤 ops: signing key i bup (`pr/ops/matrix.md`) · night #308 ➡ [night_1122.md](night_1122.md) F2/F3/F6
- **🥚 eggs + drop cap** (merged #290: qa_1121 r2 · #246 D-068 · #248 widget) · DEV `0.13.0-dev.1121.0014`
  - [x] 🤖 qa_1121 r2 ck 1 icon stays plain: manifest hs 0 `activity-alias` = 1 fixed icon · ck 2 in-app egg = r1 ✔️ (🦠) + EggResTest · ck 3 drop cap = shot `07_chapter.png` matches (red T, no box, top = line 1, foot = line 3) · 📜 no ¶ = shot `03_chapter_scroll.png` · pinch ➡ ⏳ fon tst step 6
  - [x] 🤖 `EggArchShotTest` 30 eggs × 13 langs fit · `EggResTest.widgetShowsTheDaysEgg` · unit + lint green · DEV deployed
  - [ ] 🦠 ½ min: `o priv/img/egg_arch_de.png` (fresh @1127 15:30) ➡ headline on th arch + small tail under th egg reads ok? (rec ✔️: all 30 fit · ➡ D-068 Accepted)

## 📆
- 🦠 💬 **Mo 11/23 Matrix sesh w crew** (🦠 #311: "wanna finally mv fwd") · ~45 min · ✂️ @1127 #366: live sesh ➡ dc (ops [dc_1127.md](../ops/dc_1127.md) A/B/D) + omm boxes = PNGs ([v1_sesh_1127.md](v1_sesh_1127.md) § 👀) · primer below stays 4 when u set up ur own acct (B) · 🔑 primer 1st (5 lines):
  - 🔑 account = `@name:scagent.de` + pw · login ➡ server hands th device an **access token** (random string) ➡ evy call sends `Authorization: Bearer <token>` · 1 device = 1 token · logout / deactivate / server swap kills it ➡ 401
  - 📱 omm app = no login screen: 1st comment o Kreis ➡ app registers w th **reg token** baked i th APK (gate vs open signup, 3 UIA steps: token ➡ dummy) ➡ keeps token + random pw on th fon only · lost fon = lost account (D-073) unless Google bup restores it (D-081) · dead token ➡ quietly re-registers (D-075, F1)
  - 💻 ur priv account on tow: Element Desktop / app.element.io ➡ homeserver `scagent.de` ➡ Sign up w th reg token (`android/omm.properties` `omm.regToken`) 🧪 nvr tstd on continuwuity · fallback = ops admin room `!admin users create-user <name>` ➡ pw printed
  - 📱 same account on fon: Element X ➡ **log in** (Element X can't sign up, only log in ⬅ `pr/ops/matrix.md`) ➡ own token per device, same msgs
  - 🛡️ then ops: `!admin users make-admin @<u>:scagent.de` ➡ u can redact / kick i th 31 chapter rooms (= th "Melden" path b4 strangers, D-073)
  - agenda: ① account on tow + fon (above) ② join `#omm-kap-1:scagent.de` i Element ⬄ comment i omm DEV 1353 ➡ both sides see it · F4 grey id (D-077 box 👀) ③ F1 proof: old omm account posts again (D-075 Ck) ④ Delete account txt (D-076 box 👀) ⑤ pick nxt: ✔️ F5 paging (D-080, DEV 2238) · F6 send rate limit (ops) · ✔️ F7 `allowBackup` = keep (D-081)
- 🛍️ Fr 11/27 Black Friday: home-screen widget shows th 🛍️ egg left o "Marx verse" · only if it looks off ➡ screenshot (no box · render = `EggResTest`)

## 🔵
_maintenance @1206 (#544): 🔵 = bugs + infra only · rest moved ➡ `## 💭` (bottom)_
- 🐛 🤖 rest o th #861 walk (th oth 3 = fixed, [D-135](adr.md)):
  - day 3 starts mid-list ("William Wood, 9 years old") wo saying who asks
  - 5 "left out" lines r half sentences, not tables (13,108 · 13,134 · 18,13 · 23,101 · 23,158: `split.py` took them 4 a heading) ➡ glue them 2 th nxt ¶ i DE + re-translate · then no "left out" there
- 🛡️ 👤 ops #834 b4 stable: old chat accounts · aftr th update no fon K which account ws its ➡ "mail us" can't work ➡ switch-off date 4 th chat server soon aftr stable ([review_831.md](review_831.md) D)
- 🐛 🤖 quote o th day i EN = just "VI." on some days (seen @1230): ¶ 13,305 "Streusand drauf!" hs th wrong English ¶ next 2 it (`align.py`), th only 1 o 271 quotes ➡ gv it a `qe` · 🚫 don't rm it fr th pool: its size picks th day's quote, evy day wd change
- 🛡️ 🤖 review_1225 leftovers (#717) ➡ table = SSOT: [review_1225.md](review_1225.md) § 📋 listed (#826 @1230 closed 3: daily-verse time · 🎧 walk · cut files) · left:
  - ⚡ 🦠 exec bit, 5 s (chmod = guarded 4 🤖): `chmod +x ~/gopro/go/pr/omm/bin/translate.py ~/gopro/go/pr/omm/bin/frac.py ~/gopro/go/pr/omm/bin/eggs.py`
  - 🧹 kept on purpose: `andachtId` · ds `HookPostIt` `MarxVoice` `StampRow` `SuggestChip` (design-system catalog) ➡ 🦠: rm th 4 unused ds parts ⬄ keep as catalog ❓
  - 📮 oth crews' rows (ops 5 · appkit 7) = § 📮 there ➡ M8 routes · not ours 2 fix
- 🌍 🤖 ✔️ @1227 (both parts done: #727 · #769) translated full text: 81 ids per lang th book no longer hs (dead weight i th APK) + 2 ¶ untranslated ➡ reader shows EN there (HI `13,17` · UR `23,182`) · found @1226 by `everyTranslatedLangDecodes_noTableEmpty` · fix = `bin/translate.py` export drops ids not i `verses.json` + translate th 2 ¶ (local M, GPU line) ➡ both ratchets i `ContentDecodeTest` ➡ 0
- ⚡ 🤖 perf rest aftr #693 ([D-113](adr.md): R8 + baseline profile + stream parse = built + measured) · ✔️ splash #826 ([D-129](adr.md)) · left: card bitmap cache (1080×1200 re-rendered per swipe) · measure each on th emulator 1st (`bin/baseline_profile.sh` neighbours, [D-114](adr.md)) · ⚠️ DEV = debug build = unshrunk ➡ wh 🦠 feels on DEV ≠ stable
  - ❓ 🦠 DEV as a non-debuggable build (real speed, slower 2 build) ⬄ keep debug ❓ · rec: keep, + R8 on release 1st
- 📜 🤖 `te/ref/cmds_*.sh` rows 4 th 3 scripts o #693 (`sbom.py` · `perf_bench.sh` · `baseline_profile.sh`) · skipped i th blast (te = oth crew's file) ➡ add outside a blast
- 💥 🤖 crash hunt (#710) ✔️ @1226 #761: `bin/crash_hunt.py` = nothing broke (links · process death · rotation · broken files · 🎧 · monkey) · left: API 26-28 image 4 minSdk
- 🌐 🤖 ✔️ @1227 #769 73 foreign-script spots ➡ were ~900 spots i 11 langs ([D-123](adr.md)): re-asked + by hand, `bin/slips.py` = 0, `check_langs` red on a new one · evy screen walked i 13 langs (`LangWalkTest`)
- 🌐 👤 native ck: meaning not ckd by a native reader (ar · ur · hi · bn): 1 friend per lang, recipe ➡ [D-123](adr.md) limits (~10 min) · UI jokes i those langs r often word-by-word
- ♿ 🤖 a11y rest aftr #710 (🎧 bar · Kreis chat · Stammtisch · comments · Hooked · dialogs · moments = walked + fixed @1225): left = 🔍 search hits list not i th walk · ⚙️ "Settings" stands twice (bar + page title) ➡ 🦠 pick: drop th page title ❓
- 🐛 🤖 EN book gaps: 110 ➡ **15** aftr audio's re-roll (#591, live 261211 06:05) · left = 8 headings + 7 ¶ (13,17 · 13,185 · 13,305 · 23,197 · 23,207 · 23,210 · 23,231 = tables / long ¶) ➡ stay gaps (D-101: no system TTS) · optional: respell tables as prose 4 th voice ([audiobook_en.md](audiobook_en.md))
- 🏗️ 🤖 **SBOM rest** (aa #588 DevSecOps showcase) · ✔️ @1224 #693: [`sbom.cdx.json`](sbom.cdx.json) i th repo (158 modules, fr th lockfile · `bin/sbom.py` · drift-tested · [D-115](adr.md)) · left: attach `bin/sbom.py --print --version-stamp X.Y.Z` 2 th GH release = appkit `apptool` extra-assets hook 1st (then subtree pull) + outward ➡ w a ship · ck: `.cdx.json` i release assets · th plugin route below = only if hashes + licenses r wanted
  - #610 scoped: plugin 3.x on th portal (pin by a real gated run, portal pages disagree) · GH release = appkit `apptool` (`gh release create … $apk`) ➡ attach = appkit change 1st (extra assets hook), then subtree pull · apptool builds `--offline` ➡ plugin must be i th gradle cache b4 ship · ⚠️ Android variants: known `cyclonedxBom` resolve errors on androidTest configs ➡ limit 2 `releaseRuntimeClasspath`
- 🔊 🦠 DE quote pack upload = newly public dir (`bin/voice_up.py -u -y`) · 🦠 ok 1st ❓ (stays 🔵, M8 #544)
- 👤 ‼️ 🏗️ **ops: CI android cap 3 G too small** (#487 @1204) · CI 1347 red = "daemon has disappeared" 24 s into testDebugUnitTest = memcg OOM, not a tst · local 181 unit ✔️
  - repro on tow (exact app.yml flags, `systemd-run --scope -p MemoryMax=3G`, `--rerun-tasks`): OOM 4/4 · uncapped memcg peak **5.3 G** · daemon alone 2.2-3.0 G RSS (NMT: heap 1280 + metaspace 475 + code/GC/symbol ~440 + ~500 malloc)
  - ❌ tried, still OOM: `--max-workers=1` · SerialGC + code cache 128m · lint out-of-proc (`android.experimental.runLintInProcess=false`, lint proc = +1.27 G) · Xmx1024m combo
  - y green sometimes (1338): runner build cache hits (lint FROM-CACHE) ➡ churn-heavy pushes (Media3 #472) = red · 1335's 3 h hang prob. same (OOM'd tst fork ➡ gradle waits) ➡ job timeout still needed
  - fix = ops (am0/ci `app.yml`, not omm's file): android `--memory` 3g ➡ ~5g (o lint i its own job) · then drop omm's `-Xmx1280m` override (ci.yml D-030 note) ❓ VPS RAM headroom = ops' call
  - @1204 20:3x #496: ops cap now 3584m (= runner max) · CI 1380 ✅ = cache hits only · capped `--rerun-tasks` at 3584M: full = OOM · `lintDebug` alone = ✔️ · `testDebugUnitTest assembleRelease` = OOM 1 min i ➡ splitting lint out ≠ enough · cold build needs ~5.3 G ➡ nxt churn-heavy push (deps · Media3-size) = red again · ❓ ops: bigger runner o tst job w less (fork heap 512m · `maxParallelForks`) · 🛑 no more capped probes on tow wo 🦠 ok (each OOM = KDE alert at 🦠)
  - ⏳ @1205 #496 omm-side fix (df26080, unpushed til hold lifted): ci.yml daemon Xmx1024m + SerialGC + C1 + 128m code cache · 1 worker · `-PleanTest` fork ➡ uncapped java sum-RSS 4.06 ➡ **3.07 G** · build 1m47 ➡ 3m28
    - ⚠️ sum-RSS ≠ memcg (5.3 G peak above = memcg incl. page cache) ➡ "fits 3584m" = likely, not proven · ❌ "Xmx1024m combo" above = at 3 G, w/o C1 + `-PleanTest`
    - [x] 🤖 aftr hold lifted: push ➡ CI green ➡ 1 cold run = th real proof · ✔️ CI 1393 @1205 00:39: 164 executed / 17 cache (compile · lint · tsts · R8 all ran) at 3584m = green · android job 9m 1s
  - 🐛 eeaca32 SoundTest red aftr midnight (substring "Read" hit Today's "Midnight 🕯️ … Read fast.") ➡ exact tab match · CI evy night 00-01 wd hv hit it
- ✂️ (@1224 #693: likely closed by [D-111](adr.md) — th "stuck state" = a 2nd window: 🎄 / 🦉 dialog · 1220 = Black Friday, a feast · reds stop ➡ drop this line ❓) 🤖🔍 CI 1145 + 1163 + 1171: `tapTurnsDoubleTapOpensMenu` ➡ right-tap aftr menu open + close doesn't turn, all 3 retries (1171) = **stuck state, not a dropped tap** · local green on 1 core + TZ=UTC · #350: failure now dumps page-1 node bounds + menu + tree, gradle log FULL ➡ nxt red: `cilog <run> | grep -A40 "3 right-taps"` = th cause · 🔴 CI 1220 (#366, @1127, aftr #352 leak fix): **oth tst** `holdOpensMenuInBothModes` "📜 hold = menu" (L125) = same class, 1st red since #352 ➡ not th scroll-pref leak alone · suspect: "hold again = menu closes" not settled b4 `tap("Scroll")` ➡ ✔️ #420: tst waits ≤ 3 s 4 th menu 2 close + `why()` dump on both asserts (mutation "no 2nd hold" = red w dump · 5/5 green) · since #386 + #400 CI green (1246-1268) ➡ nxt red = read th dump · 🦠 if a fon ever ignores a tap aftr closing a passage menu ➡ tell

## ✔️
- @1227 🤖 #791 🧰 notes rescue ➡ kit 0.7.0 (`appkit/core/rescue`), omm runs on it, here = `data/NotesRescue.kt` ([D-126](adr.md)) · cali: 1-page how-to i th kit
- @1227 🤖 #775 📖 translated book: ¶ + footnotes th told their neighbour (2, o instead o their own) o were cut 2 a stump: ~455 asked again i 11 langs ➡ 0 left · CI red on a new one ([D-125](adr.md))
- @1227 🤖 #775 💾 broken notes file: kept, read out, topped up fr a copy o th last start, 1 popup says wh came back ([D-124](adr.md)) · 🗣️ cali: `restorecon` out o `update_data.py` + `crash_hunt.py`
- @1224 🤖 #693 🧪 pre-ship steps i th README release cycle: `matrix_e2e.py` + `--app` vs th live server · th shrunk release APK on a device (no CI run does either)
- @1224 🤖 #693 🧹 code health + 🕰️ th "flaky" reader tsts: lint 14 warnings ➡ 0 (baseline 23 ➡ 0) · compiler warnings 7 ➡ 0 · dead code out (Voice.kt + 12 more) · root cause o th flakes = th wall clock (🎄 gift dialog 1224-1226 · 🦉 night badge 00-04 h ate th taps) ➡ 1 clock `logic/Now.kt` + tsts pinned 2 a plain Tuesday (`ClockGuardTest` ratchet) · `modeFlipsBeforeStored` runs on CI again (1674: STARTED + green · was SKIPPED evy run: th staging wait nvr idled th main looper) · ♿ rest o th #679 list: week row spoken · emoji cell + 🔊 btn 48 dp · toasts = TalkBack reads Android toasts itself
- @1223 🤖 #610 **audiobook re-pack reaches fons**: `book_pack.py` `created` = `%Y-%m-%dT%H:%M` · ⚙️ "Update · N MB" when all loaded but `todo()` ≠ empty · header = pack lang (EN UI said "(German)") · tsts `AudioBookTest.repackSameDay_isTodoAgain_thenDone` · `BookUiTest.mineRow_offersUpdateWhenRepacked` · `BookPack` py · ships w nxt DEV
  - [ ] 🤖 nxt EN/DE re-pack + upload (any reason) = th live packs get minute stamps ➡ fons w th 00:04 EN pack get "Update" · til then they keep it (outward ➡ w audio's nxt re-roll, not alone)
  - [ ] 🦠🧪 aftr that upload, ~1 min (DEV rechecks th manifest evy 10 min, D-090 · stable: weekly): DEV w #610 ➡ ⚙️ Mine ➡ "🎧 Audiobook (English) · 31 of 31 chapters" + **Update · N MB** ➡ tap ➡ bar fills ➡ btn gone
- @1223 🤖 #610 Kap 1.2 heading cut off ("…dargestellten Arbei") + "Wert(Wertsubstanz" + "einfache Wertform" (MEW TOC: einfachen) ➡ fixed i `split.py` (whole `<P>` line + `SEC_TYPOS`) ➡ split ➡ align ➡ build · 3 sec keys re-keyed × 11 langs (same translations) · py `SecTitles` · ⚠️ book heading clip 1.3.A.4 still says "einfache" (old render, harmless)
- @1223 superseded @1206 (v1 shipped): 🧪 **QA + iterate 0.9.x b4 anything new** (was 0.7.0, bumped @1112) (🦠 @1106: "test existing feats + iterate a couple o times, else slop") ➡ friends' feedback in ➡ fix ➡ only then 0.8.0
  - 🚦 rule: no version bump / ship / big new feat til th current one had ≥1 QA round on th fon · big side-quests (voice, chat infra) ➡ own pr
- ✔️ @1223 #679 🧪 **holiday blast QA pass** ➡ [blast_1223.md](blast_1223.md) · gap list [v1_gaps_1223.md](v1_gaps_1223.md) · fon sheet [fon_sesh_1223.md](fon_sesh_1223.md)
  - ✔️ 🐛 #618 Kreis notif on a photo said "image.jpg" ➡ "🖼️ Foto" · 1st live photo round-trip = `matrix_e2e.py` 22/22 (upload ➡ authenticated download, same bytes · wo token 401)
  - ✔️ 🧪 tst: UI lang flip DE ⬄ EN (D-104) = th **trigger rule** only: `bookFlips()` + `BookFlipTest` 3 (wh fires th stop · IT / FR don't) · th real `bookPlayer.stop()` + book swap = fon sheet box 9
    - was (#610, 4 gated runs i `BookUiTest`, dropped): `vm.setLang(DE)` fr th tst thread landed only sometimes · a direct `prefs.setLang` on `app.scope` nvr reached `vm.settings` i 30 s ➡ took th 2nd idea: collector ➡ plain fn + unit tst
  - ✔️ ♿ a11y 10 fixes · 💥 crash paths 10 ([D-109](adr.md)) · ⚡ perf 9 · ✍️ txt + page · 🌍 13 strings × 11 langs ([D-110](adr.md)) · 🎨 hero contrast ([D-108](adr.md)) · 🐛 `matrix_e2e.py --app` dead since appkit module
- ✔️ @1217 #641 🚀 **v1.1.0 stable shipped** (🦠 @1217 via M8) · tag 62c0b5f · CI 1615 ✅ (notes) · 1616 = gradle NPE flake ➡ 1617 ✅ (024bc14, comment-only) · APK + page + GH release · deploylog 16:26 · notes 10 lines = wh stable gets (Stammtisch stays DEV ➡ 🙈 line = Lesesaal) · ⚠️ 🖼️ Kreis photos nvr live-tested (#618 👀 ⑤ box still open)
- ✔️ @1206 #544 🚀 **v1.0.0 stable shipped** (🦠 @1206 "app = good enough = done") · a5cce59 · CI 1467 ✅ · APK + page + GH release · deploylog 14:41 · dflts kept (avatar · no "Ware" re-render · no DE quote pack · chat DEV-only) ➡ maintenance [maintenance.md](maintenance.md)
  - was: 🚀 ‼️ **#536 v1 = stable 1.0.0, off 🦠's plate** (🦠 @1205 "finish & pub v1") ➡ [v1_checks](v1_checks.md) = 1 list: ① ~9 min gates ➡ 🦠 "ship" · ② sound picks aftr ship · ③ chat ➡ 1.1 · 🤖 path at its bottom
  - was: ☭ **v1** (roadmap 1/3 now · 🦠 @1120 ➡ [compass § 🗺️](../../dash/compass.md)) — design § 14 C-lanes + **Matrix chat** + **audio** (many langs · how deployed) + feedback loop · v1 = **QY bar**: UX + func + purpose feel ~80-90 % aftr thorough eval/tst (🦠) · done = stable release at th bar ➡ then analytics/Hooked · spin-off: Matrix 4 ourselves (ops)
- @1204 🎨 **icon v1** (#390 ➡ #400 ➡ #424 · 🦠 @1129 a_1129: "evaluated them already ➡ keep v1") · closer crop, ring 5 · swapped: `res/mipmap-xxxhdpi/ic_marx_fg.png` + `bin/favicon.png` = `priv/icon_polish/v1_*` · monochrome (themed) icon unchanged · 163 unit + lint + assembleDebug green · local commit, not pushed
  - [x] 🤖 aftr M8's push ok: CI green ➡ DEV deploy (deploylog) · ✔️ CI 1278 ➡ DEV 0.15.0-dev.1129.2032 (deploys.md @1129 20:32, #487 ck) · page favicon goes live w th nxt `ship -p`
- ✔️ @1130 🎙️ **voice pick** = scholar-lite, 1 voice 4 evy lang, no female ([D-098](adr.md)) · supersedes "voice = poly" (1 voice 4 all langs = done) · DE v1 quotes rendered (audio, 1514 q) · `packs_1127/both` = old, not shipped
- ✔️ @1130 📦 **D-097 Accepted**: audiobook = 1 zip per chapter + manifest, asked at 1st ▶ · `voice/` public URL = part o th yes · Wi-Fi-only dflt + request-by-mail = recs adopted
- ✔️ @1130 #454 🏗️ **CI `paths-ignore: ['**.md']`** (push + PR, f82ad67) · md-only push = no run ➡ stops doc pushes cancelling code runs · mixed push still runs · no md = build/tst input (ck_langs reads .kt/.json)
  - [x] 🤖 md-only push 2a6c96e ➡ `cilog`: no new run, code run 1310 not cancelled
- ✔️ @1130 #454 🔧 **translate.py CPU path** (24dd004): ≤ 5 new strings/lang ➡ CPU auto (ollama `num_gpu 0`, same 30b-a3b M = same qy, `keep_alive 1m` frees 22 GB RAM) · `-c`/`-g` force · measured bn 1 string: 50 s load + 12 s · more ➡ GPU inside `2m q`
  - [x] 🤖 74 py tsts green (+2: device pick · CPU request) · check_langs ok
- ✔️ @1129 #424 🦠 (a_1129): **share txts keep ☭** (not 😇, in-app ☭ ok) ➡ [D-093](adr.md) ❓ 9 closed, 0 code · 6 spots stay as is
- ✔️ @1129 #423 own BL (lint baseline 26 ➡ 24: −3 fixed, +1 new appkit AGP-version note): ⚡ Today card deck reads th pager offset i `graphicsLayer` (was composition ➡ evy card recomposed evy swipe frame) · shots b4 ⬄ aft `01-03_today` = 0 px dif (rest frame, neighbours peek at 0.9 / 0.6) · mid-swipe = same math, no tst drives it · 🧹 `mipmap-anydpi-v26` ➡ `mipmap-anydpi` (minSdk 26) · 📝 notes `--bad` stale · 163 unit + lint green · local commits, not pushed (M8 hold)
- @1127 🟢 **CI red 1237 = tst-env bug, not app** (#390) · AndachtVoiceTest crash "multithreaded access to SnapshotStateObserver" · compose-ui-test 1.10 runs composition effects on `UnconfinedTestDispatcher` ➡ Cards.kt `produceState { withContext(Default) }` (card bitmap) resumes ON th worker ➡ recomposer frame there (prod: AndroidUiDispatcher = alw main) · 2nd signal = `EffectThreadTest` deterministic red (resumed on DefaultDispatcher-worker-1) · fix = `effectRule` (StandardTestDispatcher) i all 15 compose rules ➡ guard green · local 162 ✔️
  - [x] 🤖 CI green w 8ce1d31 i it: run 1240 ✅ (1238 + 1239 cancelled by my own pushes)
  - [x] 🤖 😇 live: `bin/ship.sh -p` @1127 23:30 ➡ `/k/` ☭ 0 · page ☭ 1 = v0.14.0 release notes ("☭ swirl on Amen" = in-app feature, history per [D-093](adr.md)) ➡ deploylog row ✔️
- ✔️ @1127 #386 🟢 **CI green again** (run 1232 · 63f3a0a) · reds 1220 · 1229 · 1230 = all right aftr `tap("Scroll")`: 📖 ⬄ 📜 + pinch scale = DataStore writes on th IO thread, `waitForIdle` blind 2 them ➡ slow runner went on i th old mode / read scale 1.0 while th txt had grown · fix = tsts wait 4 th STORED value (`mode()` helper, fails fast if alr stored) · ❌ MatrixLookShotTest order theory: same class order local = green (also 1 core + CPU hogs) · no local repro o th race ➡ proof = CI only, 2nd run = nxt push
- ✔️ @1126 #351 CI push guard A ⬄ B = ops' ❓ (build_vulns.md · m8 agenda 4), not omm's: omm lock = 0 holes (D-086) ➡ nothing blocks omm pushes · line closed here
- ✔️ @1126 #346 (🦠 "ops yes all 3"): a 🔒 build-tool holes 91 ➡ 0 (D-086, efe6f87) · b nightly `@v1` (4eb574d) · c ReaderGestureTest = alr fixed i 1d4fc85 (run 1156 ✅)
- ✔️ @1126 #345 🟢 **CI green again** (`v1` = 8dbbfe3 · runner Robolectric ✔️ by ops · osv on lockfile = run 1155 ✅) · 1145 = 1 real red: `ReaderGestureTest.tapTurnsDoubleTapOpensMenu` (tap w menu open didn't turn on th runner) ➡ tst closes th menu 1st ➡ run 1156 ✅
- ✔️ @1122 #335 🧪 **apptool bash tst** (kit): cali built `tool/test_apptool.sh` (118 cks, e8836e8) + ERR trap ➡ omm subtree pull (c8d8cf7) ➡ 118 ✔️ + omm `bin/deploy.sh -n` exit 0 (nothing uploaded)
- ✔️ @1122 #335 🤖🔍 **tags over-applied** ("kapitalist" 83 %, root = score.py `maxItems: 4`) ➡ `bin/retag.py` + night run + `tw` chip pool built + deployed · only 🦠 1-min read left (👀 🏷️)
- ✔️ @1122 #335 ✂️ **`launcherReset` rm** (DEV 1911 cleanup, cb37b25) · 🛡️ night F8 omm_api keys = `p:1-9999` only (ff0c68f) · live = 👤 ops rebuild omm-api
- ✔️ @1122 #332 🆕 **D-078 A** (🦠 "A dflt on ok"): ⚙️ "Update automatically" dflt ON, toggle = opt-out · dflt lives i th kit (`UpdateConfig.autoDefault`, pr/appkit 793b5e7) · nvr touched ➡ ON · set OFF ➡ stays OFF · 151 unit (134 + 17) + lint + 59 py green · DEV deployed · stable ➡ nxt release
- ✔️ @1122 #332 🦠📱 **fon ck: kit updater updated itself** (D-079 · 🦠 "Yes omm updater updated itself"): DEV kit build ➡ nxt kit build via th in-app updater
- ✔️ @1122 #329 🧩 **appkit lifted** ➡ own repo `pr/appkit/` (history kept) · omm vendors it at `appkit/` (`git subtree add --squash`, src = `~/gopro/go/pr/appkit` til Forgejo) · update: `git subtree pull --prefix appkit ~/gopro/go/pr/appkit main --squash` · 149 unit + lint + 59 py green · DEV 2149 · later items + extras rule ➡ [appkit/README.md](appkit/README.md)
- ✔️ @1122 #327 🧩 **appkit** (D-079 · was 🔵 #297 shared app code): `appkit/` = 4 shelves (core/selfupdate · tool/apptool + app-version · templates page + README · lessons) · omm consumes it, 0 behavior change (storage names kept, page byte-same) · 149 unit (133 app + 16 kit) + lint + 59 py green · adopt recipe ➡ [appkit/README.md](appkit/README.md)
- ✔️ @1122 #327 📄 install docs: APK + in-app update = 1st path, Obtainium = 2nd "also works" (README · page Release + Dev tab · llms.txt · DEV line) · page live (deploylog) · 💬 D-078 auto-update dflt ➡ 🦠
- ✔️ @1122 #327 🦠 fon tst **updater on a browser-APK install**, steps 1-4 (D-038): stable 0.12.0 browser APK ➡ 0.13.0 via th in-app updater ("Now omm update worked") ➡ matrix normal · APK ✔️ · silent half = ⏳ (needs nxt release)
- @1122 12 Qs applied @1121 (#307, 🦠 via M8 "ok all") ➡ D-073 + D-074 · ✔️ below · left = 1 Q added aftr th batch he saw (#299 19:19):
  - D-015 "Amen only under th snippet" nvr built + D-039 @1116 kept th quote-card Amen (✓ pop) ➡ mark D-015 Superseded by D-039, 0 code (#299) ❓
- @1122 **translate re-ask scheduled** `at` job 62 · Sun 11/22 03:00 · `bin/gpu_night.sh bin/translate.py --only a` (3 src-fixed Andachten × 11 langs, waits if GPU busy, gives up 08:00) ➡ log `data/translate_night_1122.log`
  - [x] 🤖 log ✔️ + check_langs green ➡ commit `data/i18n` + assets ➡ deploy DEV (#311: DEV `0.13.0-dev.1122.1353`)
  - ⚠️ 63 q/lang stale on EN ref only (DE same) ➡ left out, re-ask could undo #248 hand fixes
- ✔️ @1121 #307 M8 cd decide (🦠 via M8 "ok all"): 12 recs applied ➡ D-073 (Matrix v1 risks accepted · report/mod = gate b4 strangers) + D-074 (8 small keeps/drops) · closed: Fable egg pass (drop) · AGPL (keep GPL-3, D-006) · `/omm` deep paths (no) · url on Spruchkarte PNG (no) · share-app prompt ➡ Hooked pass · qa_1117 Q8 + Q9 keep · Element look ➡ cleanup 10/10
- ✔️ @1121 #305 🩹 matrix_e2e state per run: API run ➡ `priv/matrix_e2e_<stamp>.json` (no overwrite) · `--cleanup` / `--login` read all `matrix_e2e*.json` (legacy incl) · 55 py green
- ✔️ @1121 #299 🔵 sweep (closed, not dropped): 🔑 cross-app insights board = done by [app_lessons.md](app_lessons.md) (#297, omm ➡ cali · nxt app adds its own) · 🦠🧪 "fon update banner on Today, 0.11.0" (#125) = superseded by th ⏳ updater fon tst (step 3 = notif + Today banner) · qa_1117 r4 "untriaged" = stale, triaged + built @1119
- @1121 **Matrix e2e vs live Synapse** (#M8 @1121 · 🦠 ✔️ run) · `bin/matrix_e2e.py` = 18/18 ✔️ (token signup · chapter comment + delete · Lesekreis join/chat/Amen · guards) ➡ [status_1121.md § r2](status_1121.md)
  - [x] 🤖 18/18 ✔️ live @1121 13:27
  - [x] 🤖 **in-app path** (M8 @1121 14:27): `bin/matrix_e2e.py --app` = `MatrixLiveTest` drives th REAL app UI (Robolectric) vs live = 11/11 ✔️ ×3 · 12/12 ×2 (+ ⚙️ delete account) · ch 8 Note + 👥 chip ➡ app signs up + posts ➡ B reads (txt · page 245 · name) ➡ B replies ➡ 💬 sheet shows it ➡ hold = delete ➡ gone 4 B · Circle: found ➡ B joins by code ➡ chat both ways (Refresh) ➡ members both ➡ app joins B's Kreis by code
  - [x] 🤖 Element look skipped (D-074 · #307) ➡ `bin/matrix_e2e.py --cleanup` @1121 23:2x = 10/10 ✔️ (run 1427: 2 aliases dropped · 2 accounts deactivated · 2 leftover msgs redacted)
  - ⚠️ th app tst counts 1 anonymous read of p. 245 on th live Mitlesen counter (always on, D-020) · not i CI (needs token + live) ➡ run by hand aftr Matrix changes
- ✔️ @1121 M8 🔵 sweep: ✂️ dropped obsolete "🧔 guest heads (Zetkin · Engels · Jenny)" = moot since eggs (D-066) + `Head` enum rm'd (#260)
- ✔️ @1121 #260: ✂️ dead `Head` enum + `Feast.head` rm'd (🦠 yes · D-066 amended) · unit + lint green
- ✔️ @1121 #248: 🧹 id 12 quotes were still German (model echoed th src) ➡ hand-translated · it/fr Dante gloss 3,22 · check_langs refuses a quote ≈ its German src (Dante = Italian, skipped)
- ✔️ @1121 #248: 🧹 translation junk ar 30 · ur 23 · ru 9 · bn 5 fixed (`data/i18n/hand_fix.json`, D-069) · check_langs refuses half-Latin words · 3 DE/EN Andachten cleaned at src (30tage d2 + d24 · wertform d4) · ✔️ Literata subset = done i 627731e (2 stale lines closed)
- ✔️ @1120 #241: qa_1121 r1 1-3 ticked ➡ D-066 Accepted in-app · launcher egg dropped ("too silly") · drop cap w/o box + no ¶ (D-067 amended)
- ✔️ @1120 #229: qa_1120 r2 passed (🦠 "omm looks good") ➡ D-048..054 + D-059..062 Accepted · 🥚 30 eggs (D-066) · 🔴 drop cap by baselines (D-067) · 🐛 📜 pinch back · DEV 1911
- ✔️ @1120 (M8: 🔵 wo 🦠 answer): 🐛 DEV 1944 startup crash (`newPlans` b4 content load · UpgradeStartTest) · ★ C6 close sheet ([img/close_sheet.png](img/close_sheet.png) ➡ ❓ D-055 i qa_1119) · 🔤 13,319 ⬄ 13,320 DE/EN fixed (split.py: long Part head = meta ➡ jahr auto v2, day 161 only) · 🏗️ plan versioning = D-042 ✔️ @1119 (line moved here)
- ✔️ @1117 bl_triage (🦠 via M8 #139): ❌ in-app analytics (dupe ops 📊) · ❌ persona voices pointer (lives i pr/audio) · ✂️ rule ➡ file header · Matrix public room = yes · `/omm` + Spruchkarte As inline
- ✔️ @1116b-1117: 🔵 sweep (lint warn 35 ➡ 25 · glue tsts · Ludditen bridges ×11 · README · tags 🔍) · qa_1116 Q1-Q9 lanes (☭ back · 📖⬄📜 · DEV unlock · Forgejo icon · stamps total) · D-039/040/041 · DEV 2227 · EN gaps 7 ➡ 0 · fx queue · MatrixTest 13 · R1 plan table · 0.11.0 notes draft
- ✔️ @1116: D-030 CI OOM (gradle 1280m · 2× green) · D-036 = A · ship.sh X.Y.Z + README how-to · **v0.10.0 shipped** · qa_1116 r1+r2 triage · 6 ⚡ lanes (Book · Today · share/★ · settings · i18n 47 strings + guard · startup lazy JSON) · updater BAL fix
- ✔️ @1114: design system L0 (`ui/ds/` + guard + ds_gallery) + lanes L2 Book · L3 Plans/Circle (Leave confirm 🐛) · L5 bars/dialogs/fx queue · D-029..035 picked · updater D-038 · omm-api no pip D-037 · DEV 1114.1620 + .2117
- ✔️ @1113: big round pt 1 (EN data via pipeline · 📜 feed · 🔓 Hooked unlock · 🤖 Ludditen plan) + follow-ups (FÜFNZEHNTES + IdMoves D-028 · 13,120-125 align · UI/plan fan-in 11 langs) · r5 + r5b updater (D-023) · ❌ not deployed
- ✔️ @1112: QA sprint r1-r3 (3 fan-ins: plan continuity · About cleanup · share panel + ★ close · Abzeichen + tone · arch title card · Lesesaal-Name) · adr.md SDD (D-001..016) · qa_1112 triage · r2 test lanes (lint · Update · Matrix · bin)
- ✔️ @1108: **0.9.0 shipped** (13 langs whole book · fr ru hi bn ur id) · Obtainium DEV fixed 4 good · translate_full output cap · Feedback btn · GitHub mirror live
- _older ✔️ (@1028 ➡ @1107) ➡ [notes.md § 🗃️ pruned @1113](notes.md)_

## 💭
_moved fr 🔵 + v1 🏔️ @1206 (#544 maintenance mode) · pull up only on feedback o 🦠 "go" · nothing dropped_
- 🎲 quote o th day wo repeats (@1225, tst found it): today = a fresh random draw per day ➡ a year shows ~199 o 271 quotes, th rest r repeats (same one 2 days running can happen) ➡ shuffle th pool once per cycle, walk it, reshuffle · changes evy reader's daily quote ➡ 🦠 pick
- 🦠 v1.1 picks (@1206): avatar style [sheet](priv/img/avatar_styles_1206.jpg) · EN voice a-d (`audio/voice/out/listen/en_voice_1205/`) · leveling A/B (`…/listen/norm_1206/`) ➡ 🤖 avatar set + EN book job
- 💬 ‼️ **Matrix v1** · done line Th 12/03: chat tst green on 🦠's fon + D-100 Accepted (absorbs D-092 ❓) + public room live + stable release · app side = alr built (Kreis · comments · delete account · grey id · report)
- 🎧 ‼️ **audio packs** ([D-085](adr.md) quotes · [D-096 D-097](adr.md) audiobook · [D-098](adr.md) 1 voice) · done line Th 12/03: DE + EN quote packs live + 🔊 plays on th fon · audiobook Kap 1 plays fr a DL'd chapter, page follows (rest o th book = as th render lands)
  - **quotes (D-085 client = alr built, hidden til a pack exists)**
    - [ ] 🦠 ➡ [v1_checks](v1_checks.md) 1 · bass A / B / C (1 letter, audio's `bass_1130.md`) ➡ audio packs DE v1 (1514 q)
    - [ ] 👤 audio: EN quote render (~1 night GPU) + pack · 28 MB
    - [ ] 🤖 `bin/voice_up.py <dir> -u -y` 1st real upload (DE, then EN) ➡ manifest live ➡ DEV sees it ≤ 10 min
    - [ ] 🦠🧪 fon: Today 🔊 ➡ "laden? 33 MB" ➡ plays + AI label · plan Andacht 🔊 (👀 § 🏔️ v1 box)
    - ✔️ DE + EN packs = DL, not bundled i th APK (D-098)
  - **audiobook (D-097)**
    - [x] 🤖 jobs `data/book_jobs/de` (31 files · 24.6 h · 16 GPU h · ids `b:<verse>`) · ✔️ pilot Kap 1 (audio: 144 verses, 1.6 h, 3 flagged)
    - [ ] 👤 audio: chapter-title 🩹 ("Kapitel 1." misread) ➡ queue `01_V1 … 31_25` (~15 GPU h ≈ 2 nights) · 🦠's "book go" relayed
    - [ ] 🦠 ➡ [v1_checks](v1_checks.md) 2 · bitrate by ear, 1 number: https://claude.ai/artifact/6N6uYJvjqCAFNMgpdANa5b (12 k = 138 MB · 16 k = 193 MB) ❓
    - [x] 🤖 #472 plain player built (local, VPS hold): Media3 BookService + reader 🎧 + 1st-▶ dialog + per-chapter DL (sha256 · resume) + ⚙️ Löschen + non-DE wish mail · `AudioBookTest` 5 · `BookUiTest` 4 · `BookPack` py · deviations (no WorkManager · no Wi-Fi gate · 📜 no follow) ➡ [D-097](adr.md) § Built
    - [x] 🤖 pack per chapter = omm's (`bin/book_pack.py`, audio #473 data) · `priv/book/de/` 31 zips · 138 MB @12 k · 25 flagged = gaps
    - [x] 🤖 @1204: pushed ➡ book live `voice/book/de/` (139 MB, best takes) ➡ CI 1338 ✅ ➡ DEV `0.15.0-dev.1204.0043` (deploylog ×2) · ⚠️ CI 1335 hung 3 h i testDebugUnitTest (prob. live manifest fetch, fixed `312a67d`) ➡ 👤 ops: job timeout i am0/ci · #487: CI 1347 = memcg OOM ➡ 🔵 top "ops: CI android cap"
    - [ ] 🦠🧪 ➡ [v1_checks](v1_checks.md) 8 · fon (DEV, app lang Deutsch): 📖 Kap 1 ➡ 🎧 (head) ➡ "Hörbuch laden? 138 MB" ➡ Laden ➡ bar "lädt Kapitel 1" ➡ plays by itself · screen off = lock-screen ⏸ · page turns w th voice · ⏭ · ✕
    - [x] 🦠 2 ❓ answered @1203 (#481): mobile = ask + remember (built) · no gaps = best takes (live) · 📜 follows (built)
    - ✂️ 🦠 dup o v1_checks 2 · bitrate by ear 12 ⬄ 16 (norms + sizes ➡ [audiobook_de.md](audiobook_de.md) § ②) ❓
  - [ ] 🦠 💬 [D-099](adr.md) open + private reading circles: A / B now / C aftr v1 (rec C) ❓ · #515: not a v1 gate (public room = D-100 covers "find ppl") ➡ v1_checks § 🔵
    - 🔵 🤖 UX round 1 = 🦠's fon notes 1st (🦠 @1204 "audio cd still tk some iter-rounds") · candidates held til then: tint th ¶ being read · resume where u stopped (per chapter) · DL survives app kill (WorkManager, D-097 deviation) · ✔️ #490 speed + sleep timer built (below)
    - [x] 🤖 #490 bar ⏩ 1× ➡ 1.25 ➡ 1.5 ➡ 0.8 (remembered) + 🌙 15/30/60 ➡ off (timer i th service, survives app swipe) · dflt = as b4 · `BookUiTest` 7 · 183 unit + lint ✔️ · D-097 § UX r1
    - [x] 🤖 #490 ¶ tint: th ¶ being read = deeper paper + blue rule left (📖 + 📜, TalkBack "being read aloud") · **DEV only** (`BOOK_TINT = IS_DEV`, stable unchanged til 🦠 picks) · `BookUiTest.voicedParagraph_isMarked` · 184 unit + lint ✔️
    - [x] 🤖 #490 TalkBack labels (⏩ "Tempo" · 🌙 "Schlaf-Timer, aus") + 5 strings ➡ 10 langs (2m q #151) · CI 1380 ✅ ➡ **DEV 0.15.0-dev.1204.1552** (deploylog)
    - [ ] 🦠 ➡ [v1_checks](v1_checks.md) 7 · ½ min, PNG o DEV 1552: `o priv/img/book_tint_bar_de.png` (¶ 1,3 being read + bar `1,25×` `🌙 30`) ➡ ¶ tint ok? ✔️ = `BOOK_TINT = true` (stable gets it) · ❌ = rm ❓
    - [ ] 🦠🧪 ➡ [v1_checks](v1_checks.md) 9 · fon (DEV 1552): 🎧 playing ➡ tap `1×` ➡ `1,25×` = faster voice · 🌙 ➡ `🌙 15` ➡ swipe omm away fr recents ➡ stops ≤ 15 min ❓ keep both i th bar?
    - 🔵 Fable UX pass ([fable_audiobook_brief.md](fable_audiobook_brief.md)) = aftr v1 polish, not a v1 gate
  - ⚠️ Th = tight: audiobook = render 2 nights + build 1-2 sesh, both start only aftr 🦠 "go" · 🚫 no fallback cut: v1 = Matrix + voice, late = ok · voice fails ➡ 🦠 dc's drop then ([D-098](adr.md) § v1 scope)
- 🤖 **🔊 hidden i a lang wo a good voice** (🦠 @1129 a_1129: "a language without a good voice ➡ drop it or hide the speak button for it") · waits on audio's pick (which langs get a pack) · plan: manifest live ➡ lang wo a pack = no 🔊 (card · verse menu · Andacht · ⚙️ row) · no manifest / offline = phone voice as today (no regress b4 packs) · bn + ur = 1st candidates (no voxr) · Android 8-9 = ❓ still open
- 📆 **@1127 v1 sesh = 1 page** ➡ [v1_sesh_1127.md](v1_sesh_1127.md) (order · wh audio needs · ❓ w rec) · #351
- 🤖🎨 **C-lane gaps** (done @1120: rank perks, feast emblems, 11 heads, initials, ¶, rtl / zh shots, gold swoosh · @1120 #229: 🥚 eggs replace heads in top bar, hero, quote card, D-066 · launcher egg dropped #241 · `launcherReset` rm @1122 #335, D-066 amended):
  - 🖼️ Feast frames (design § 14.2.1) · ✔️ 🔊 sounds (D-035) built @1129 #444 ➡ 👀
- 🦠 ‼️ ⭐🧪 **QA @1116** ➡ [qa_1116.md](qa_1116.md) — 14 ⚡ i 6 lanes (L3 share 1st) · 3 🎨 (➡ Fable spec aftr) · 2 🔍 · 💬 Qs ✔️ answered @1116 ➡ lanes built (D-039 · D-040) · Q8 revised = no Werkbank (D-041) · left: D3 joker · fon items (#13 cold-start ms · ✔️ #14 lib baseline profiles alr ship i th APK, #299)
- 🦠 ‼️ ⭐🧪 **QA sprint 0.9.x** — r1-r3 ✔️ · left ➡ [qa_1112.md](qa_1112.md) (🎨 10 design · ✔️ 🔍 5 research closed @1121 #299 · 💬 Qs) · ✔️ streak widget "shd show 2 at start" = superseded by D-045 (hero = streak only, stamps ➡ Stempeluhr) #290
  - later (needs design): 📖 real book look · ⏰ daily verse off-switch · name entry · 🔮 Marxoskop tiles · 🔓 Lesekreis unlock · 🏷️ quotes off-topic ➡ [notes.md § 🗃️](notes.md)
- 🦠 ‼️ 📨⭐ **user feedback** — 1st real users = gold · log (M · M2 · Jan · Mi) ➡ `feedback.md` + [notes.md § 🗃️](notes.md) · phase 1 ✔️ (page mail + GH issue forms + app ⚙️ btn)
  - 🤖🛠️ `/triage` skill (gh issues + Migadu ➡ label · dedupe · draft) · ⏸️ @1122 #335: 0 GH issues ever (labels `needs-triage` + `from-app` ready) ➡ build when issues pile up (≥ ~5), not b4 · 🔵 phase 2 in-app form ➡ `POST /feedback` aft QA rounds
- 🦠📣 ‼️ send **scagent.de/omm** 2 2-3 friends (0.6.0 ppl need 1 manual update, banner only fr ≥0.7.0)
  - 🚧 gate (D-073): beyond friends ➡ ✔️ 🤖 min "Melden" on a comment (D-088 @1126, DEV 1931) + 👤 ops rate limit / captcha on signup + 👤 ops: reports land i continuwuity's admin room ➡ who reads it?
- 👤 ‼️ 🌍 **LLM book qy** — 👤 native QA zh/ar/hi/bn/ur · `bin/translate_full.py --show 5 --langs it es` · alt = existing translations (© check) ➡ [notes.md § 🗃️](notes.md)
- 🦠 ‼️ **P3 habit test 2w** — aft th nxt big version is out, w audio (🦠 @1114) · Hooked ch 8: identify ➡ codify ➡ modify · start = 🦠's 1st day, log it here
- 🦠📚 ‼️ **Matrix + chat: K + tst** — 🦠 re notes § 🏗️ technical + `server/SERVICE.md` § 2 + `pr/ops/matrix.md` · ✔️ `bin/matrix_e2e.py` smoke vs live 18/18 @1121 (👀 above) · ✔️ `Matrix.kt` JVM tst (fake server) @1116: MatrixTest 8 ➡ 13, all calls covered (+ Lesekreis: create · members · name · leave · redact · setName · code)
- 🦠 ‼️ ⭐🧪 **QA @1117** ➡ [qa_1117.md](qa_1117.md) § triage — r1 = qa_1116 again (✔️) · ⚡ L1-L5 built @1117 (🐛 Hooked notes on hero · reader hints · ¶ ref gone · labels) = 👀 ck on DEV · 🎨 D6 streak game · D7 note = comment · D8 holidays · D9 close variants · ✔️ 🔍 R3 Duolingo (➡ D-046/047) · R4 holiday gaps (➡ D-052, 30 feasts) · ✔️ r4 @1118 triaged (qa_1117 § triage r4) + ⚡ built @1119 · left = 🎨 Fable: D6 + rank-up level-up · D8 + Xmas/NY/Valentine/Frauentag · D10 Day complete · D11 holy-book look
  - ✔️ Q1-Q7 answered by Ds (#290: Q1-Q3 D-045..047 · Q4-Q5 D-054 · Q6 D-051/052 + eggs · Q7 D-055) · ✔️ Q8 + Q9 = keep as is (D-074 · #307)
  - ✔️ L1-L5 shipped i **v0.12.0** @1118 (+ DEV `0.12.0-dev.1118.0151`) · r4 ✔️ built @1119 (L6-L8 · plan versioning D-042 · 6 🔒 plans D-043) ➡ ✔️ 🦠 eval @1120 · D-045 to D-047 accepted @1120 (#185) and built (C1) · qa_1119 leftovers + D-048..054 ➡ ✔️ qa_1120 r2 passed @1120 (#229, Accepted)
- 🤖🎨⭐ **design system** — spec ✔️ @1113 ➡ [design_system.md](design_system.md) (tokens · 5 btn kinds · voices · per-screen deltas) · D-029..035 ✔️ @1114 · D-036 = A ✔️ @1116
  - 🤖 lanes: ✔️ L0 · L2 · L3 · L5 @1114 ➡ left L1 Today · L4 Mine/⚙️/Hooked ➡ fan-in ➡ fon QA · L6 later (dark c · font b 🧪 · sounds b)
    - ✔️ @1121 #248 guard `Color(0x` 24 ➡ 18 · `RoundedCornerShape(` 17 ➡ 6 (same-value swaps only, 0 visual change) · rest (`.sp` 80 · 8/10/18dp shapes · M3 btns/chips) = real look changes ➡ need th lanes' b4/aft shots
- 🦠🔑 keystore: ✔️ symlink @1105 · left: KeePass note (`base64 -w0`, notes.md § 🔑) · 1 offline/restic copy · lap same `ln -s` ✔️ IaC @1117 (sys `lap.yml --tags keystore`, applies on lap catch-up · real file i th way = left + warn)
- 🦠🪝⭐ **Hooked/Fogg pass** (aft QA sprint) — raw ➡ `re/boox/hooked/hooked.md` § 📥 @1112
  - + share-app prompt aftr streak / medal (parked here, D-074 · #307)
  - audit: variable rewards · friction removed? · novelty · observable impact (Fogg) · measured impact ➡ A/B · gen txts w persuasion ♟️ (4 share-txt drafts ✔️ [qa_1112 § research](qa_1112.md), A/B needs a share counter) · inspire (Sinek) · AI-Luddites hook
- 🦠📄 **README ⬄ GH ⬄ scagent.de/omm polish** (merged 2 dups) — ✔️ @1116: README mirrors page (Obtainium 1st ➡ APK ➡ build: GH + Forgejo) · badges row (release · license · Android 8+ · Forgejo) · stale `0.8.0` ➡ release badge · lang lists 5 ➡ 11 · iPhone line alr gone
  - left: badges discussion + matrix (✔️ 🦠 @1117: yes Matrix public room · 🦠 1st needs a Matrix 🔍 dive ➡ ops 🌐 personal Matrix item) · lang btn · 😉 fake star-history · stats row · 🔑 T: 1 SSOT ➡ gen both (md + html) = pattern 4 ALL docs (wiki · kb · pr scaffold)
- 🦠💭 small Marx animation (🦠 @1113) — tiny, e.g. Marx reacts 2 Amen / streak · ⬄ halo states i design_system.md § 7 hero · big avatar + xp idea ➡ moved 2 `pr/cali/notes.md` § 🔵
- 🦠💡 app ideas: zuletzt gelesen/angeguckt · who's online (Matrix · Lesekreis) · events/Termine near u (⚠️ location implications) · personalize (Hooked: user invests data · usage analytics) · notif toggle (Android may alr do it)
- 🦠📦 **Ask Marx**: everyday problem (boss, rent, overtime) ➡ Marx answers short + punchy w a Kapital quote + ref (tap ➡ chapter)
  - @1211 (#568 🦠 "chat w ai, 2 tlk to Marx?"): only grounded = answer built fr retrieved verses, evy claim cites a real ¶ (tap ➡ reader) · 🚫 free roleplay (invented "Marx said" quotes) · needs a server LLM (VPS = no GPU, tow = home box) ➡ cost + privacy Q 1st · builds on 🔍 search below
- 📦 🔍 **search i th book** (#568 🦠 "fuzzy search w rag/embed?") · ✔️ step 1 built @1225 #710 (i memory instead o FTS5 ➡ [D-116](adr.md) · 👀) · step 2 only if asked = meaning search: verse vectors precomputed on tow (bge-m3) ➡ query needs an embed M (on-device ~100 MB ✗ slim APK) o omm-api endpoint
  - 🔍 persona prompt + RAG over scored verses (must cite 1) · LLM: on-device Gemma 3 1B (~600 MB 👎) ⬄ ollama on tow/vps ⬄ API · ⚠️ no real legal/medical/money advice, crisis ➡ real help · ironic, not cringe
- 🦠👥 community nxt: QR invite (zxing) · ⚠️ report btn + mod tools b4 strangers join (= gate D-073 on th "send beyond friends" line)
- 🦠💡 community ideas (split @1113): Kreis plan (all same day) · real push (UnifiedPush/ntfy) instead o hourly poll · ④ Salon (forum per Abschnitt) · 💬 on cards · Randnotizen teilen (opt-in per note) · weekly Sitzung = Jitsi link · short invite `scagent.de/omm/k?c=` (ops)
- 🦠 Mitlesen opt-in prompt on 1st start (now dflt on) · ops `user_ips_max_age` ➡ Matrix v1 list (👤 ops line)
- 🦠🤔 QA 10 sample Andachten (tone: wink, not cringe) ➡ tweak `bin/andacht.py` · ⚠️ local M Marx errors + "Heute lädt uns Marx ein" evy day ➡ regen w Claude?
  - 💡 @1119 ([omm D-056 plan re-eval](adr.md)): 11 hand-written ones (bibel + montag) i `data/andachten_hand.jsonl` = sample 4 th tone · win over th LLM cache
- 🦠📦 gestures left: "Morgen"-teaser blurred + locked · shortcut "Weiterlesen" (last-read pref) · 🪝 Hooked notes 4 th new gestures (pull = slot machine · stories · shake = variable reward)
- 🦠📦 "Was nervt?" free-txt + embeddings · Mehrwert-Rechner · Fußnoten-Burns plan (Dunning "300 %" = fn 24:250) · Feiertage 2 (✔️ political + remembrance days = D-052, 30 feasts · left: Marx as Santa · own notif txt · Black Friday ➡ Fetisch-Detox · widget colours) · export "Mein Kapital" (md/json)
- 🤖 aft QA: rm page fotos (boox proc step 8)
