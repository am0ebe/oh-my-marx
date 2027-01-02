# arch — omm ☭ 🧩 (living · hu + agents read it)
_SDD: code says **wh** · th file says **y** · drift = a bug · fmt ➡ `pr/vibe++/adr_tpl.md` · backfilled @1112 fr notes.md "decided" · todo ✔️ · git log · y unknown = "❓ am0"_

## 🎯 intent
- 4 strix + few friends: actually get thru Kapital Bd.1 — habit, not willpower · Hooked L hands-on · L Android (Kotlin + Compose) · fun, honest about its own hooks (notes.md § 🎯 goals)
- good = daily ≤2 min verse + Andacht, streak wo anxiety, whole book readable offline i 13 langs

## 📐 req + constraints
- must: offline-first (whole book i APK) · sideload (no store) · DE + EN UI evywhere, rest via translate.py
- must-not: ❌ PII · keys i public repo (`priv/` git-ignored) · ❌ bump/ship/deploy wo am0's fon QA · ❌ edit VPS/Caddy (ops-owned)
- limits: APK ~30 MB · local LLM 4 translation (ollama) · lone dev + AI crew

## 🧩 arch (current)
- app `android/` (pkg `de.strix.marxversion`): `logic/` (Daily · Feast · Feed · Orden · PlanUnlock · Voice) · `data/` (Prefs · Content · Db · I18n · IdMoves · Update · Community · Matrix) · `ui/` (Compose screens) · `notify/` (Reminder · Widget · KreisWorker · UpdateWorker · LosungTile)
- content pipeline `bin/*.py` (fetch ➡ split ➡ align ➡ score ➡ translate) ➡ `assets/content/*.json` · cache `data/i18n/<lang>.jsonl`
- server (VPS, ops-owned): `server/omm_api.py` counter + Matrix homeserver = continuwuity `matrix` since @1113 (comments · Kreise · was Synapse `omm-matrix`, config SSOT ➡ `pr/ops/matrix.md`) · contract `server/SERVICE.md`
- release: `bin/deploy.sh` (DEV) · `bin/ship.sh` (bump + tag + page + GH release) = 🧰 appkit `apptool` · updater = appkit `core/selfupdate` (D-079) · map ➡ [ref.md](ref.md)
- 🔥 hot files (1 owner at a ti — fan-out lanes nvr split these): `assets/content/i18n_*.json` + `data/i18n/*.jsonl` (translate pass = fan-in only) · `android/app/build.gradle.kts` (version) · `ui/Changelog.kt` · `res/values*/strings.xml` · `TodayScreen.kt` · `MineScreen.kt` · `Share.kt`

## 🧾 decisions (newest on top)
_Template v2.1 since 20 Nov (converted via `pr/vibe++/adr_convert.md`). Field names: Y = why · Ctx = what forced it · Scope = what it covers · Ck = how to check._

### D-142 @270102 · ❓ "Tomorrow: …?" under th start plan = 30 questions by hand · Accepted (M8 #900, 🦠 can veto)
- **ctx**: th local model wrote them: "Wer zahlt die Mutter der Arbeit?" · "Warum ist der Lohn ein Vampir?" · a few w "? ?" ➡ most had no answer i th next day's text
- **dc**: `data/teasers_30tage.jsonl`, 1 row a day, DE + EN ≤ 75 characters, 1 question · `a` = th ¶ th answers it, test cks it is i that day · not th same question as i th intro · wins over `teasers.jsonl`
- **y**: a teaser nobody can answer = a broken promise th next day
- **limits**: th other plans keep th AI ones · 11 langs show th EN question, as b4 (`teaseOf`, `ui/PlanToday.kt`) · day 1's is nvr shown (no day b4 it)
- **undo**: rm th file's use i `build.py`, rebuild
- **ck**: `test_start_plan_questions_are_by_hand` (th ¶ is i th day · whether it answers = a human's call) · by eye (1 min): read `data/teasers_30tage.jsonl` · i th app: start plan, finish day 1 ➡ "Morgen: Wer knabbert an der Mittagspause der Arbeiter?" (DEV 1.2.12 says "Was bringen einem Fabrikherrn zehn Minuten mehr am Tag?" there = ok, it still hs th older wording o day 2 · 7 · 9 · 16 · 26: they nearly repeated th intro's own question, new ones come w th nxt build) under "Tag geschafft" + on th plan card

### D-141 @270102 · 🧛 Download page opens w Marx, then th app · Accepted (M8 #896 on 🦠's word "full steam ahead", draft only)
- **ctx**: page = install steps + facts, 0 sentences o Marx ➡ a stranger met th vampire only aftr th install
- **dc**: (1) top o th release page = th vampire sentence (8,9) + its plain words, label "ours, not Marx's", word 4 word as i th app (2) then name · 1 sentence · pictures · facts · download, as b4 (3) fact line "Reading plans, streaks, badges" out: th pictures right above show all 3 (4) source says "The Working-Day", no number: th app counts it as ch. 8, English editions as 10 (5) `/dev/` page unchanged
- **y**: th core is th text, so show th text b4 th install · **alt**: quote under th app's name (2nd thing u read, not th 1st)
- **limits**: th download btn sits ~7 lines lower on a phone, still 1 scroll · EN only, like th page · goes live only w th nxt stable fr this branch = 🦠's yes
- **undo**: revert th commit, no data touched
- **ck**: `Page.test_opens_with_marx` · `Page.test_short_text` (≤ 250 words b4 th footer, th quote not counted) · by eye (½ min): open `~/.cache/omm/draft896/omm/index.html` (static copy, its download btn is dead) ➡ 1st screen = Marx, plain words, app name · fresh copy: `. bin/lib.sh; page <dir w an apk> 1.2.11 OhMyMarx-1.2.11.apk` + `img/shots/` ➡ `<dir>/shots/`

### D-140 @270102 · ✍️ Th start plan's 30 intros = written by hand · Accepted (M8 #884 no. 2, 🦠 can veto th tone)
- **ctx**: th local model wrote them: day 2 "drei Tage im Monat umsonst" (8,15 says 3 a **week**) · day 3 "nur noch ein bisschen weniger Kinder" · "Heute lädt uns Marx ein" over + over
- **dc**: `data/intros_30tage.jsonl`, 1 row a day, DE + EN, keyed by th day's 1st ¶, each from its own ¶¶ only: wh u read today · 1 number o scene · 1 question ≤ 420 characters · wins over `andachten*.jsonl`, in th older cut o th plan too · 11 langs = local model fr th hand txt, then `data/i18n/hand_intro.json` on top: ur + bn all 30 by hand, hi 8 days, it 1, single words i th rest (nobody native read them)
- **y**: intro = th 1st thing a reader sees evy day, a wrong fact there costs trust i all th rest
- **2nd read, as somebody who nvr read Marx** (#896): 10 days stumbled i DE + EN o 1 o them, 4 more i EN only ➡ day 1 strength o 3 **days** (read like 3 people) · 2 says 6-day week · 3 + 17 a question one can answer · 8 wh a fetish is · 11 who Adam Smith is · 12 m² i DE · 19 wh W + G / C + M stand 4 · 23 18 % o **wh** · all facts ck'd against th book again, 0 wrong · same i 11 langs by hand (`_fix`) + a few old model errors there · `translate.py` nvr re-asks these 30
- **limits**: th oth 63 AI intros (oth plans) stay as they r · th day-b4 teaser Qs (`teasers.jsonl`) r still AI, some odd
- **undo**: rm th file's use i `build.py`, rebuild
- **ck**: `test_start_plan_intros_are_by_hand` · `test_start_plan_intros_arrive_whole` · `test_hand_andachten_beat_llm_cache` · by eye (tone, 1 min): DEV app ➡ Pläne ➡ Kapital in 30 Tagen ➡ intro o day 2, 3 + 18 · #896's rewording isn't i DEV 1.2.11 yet ➡ read day 2, 3, 8, 19, 23 i `data/intros_30tage.jsonl`

### D-139 @270102 · 💬 Marx on screen 1 + what he means i plain words · Accepted (M8 #884 on 🦠's word "Goon nudge all", 🦠 can veto)
- **ctx**: fresh start = 0 words o Marx b4 a scroll · quote o th day = random out o 271, many make no sense alone ("20 Ellen Leinwand = 2 Röcke") · a reader wo school Marx gets nothing fr most
- **dc**: (1) `data/plain_hand.jsonl` = 101 quotes th stand alone, each w 1-2 plain sentences DE + EN by hand, ck'd against th ¶ around it (2) those 101 = th pool (3) shuffled deck, 1 a day, no repeat til all were shown (4) under th card, labelled "ours, not Marx's" (5) fresh install: th plan card shows today's part's 1st such quote (day 1 = vampire) + its plain words, gone aftr th 1st read day (6) 11 langs = local model fr th hand txt, missing = nothing shown · ur + bn by hand (`data/i18n/hand_plain.json`), th model got too many wrong (7) "Had the app before? Bring it back" = 1 slim line **above** th plan card (was a 2-button card under it, D-134): th quote pushed it off screen 1, update tst red on Android 17 · th app can't see its old file aftr a re-install ➡ can't show it only 2 those who need it (8) day 0 wo th joke line i th blue card, til th 1st read day: th read btn needs th room
- **y**: th core = read th part ➡ th sentence is out o th part th btn opens, not a 2nd thing · by hand: th local model gets Marx wrong (andacht day 2)
- **alt**: LLM txt 4 all 271 (wrong sometimes, nobody cks) · quote card above th plan (D-132 says plan 1st)
- **limits**: past days i th card deck show oth quotes than they did · holiday quotes outside th 101 = no plain words yet · lives on branch `next` til 1.2.10 is shipped o dropped (main = wh `ship.sh 1.2.10` builds)
- **undo**: don't merge `next` · aftr a merge: revert, no data touched
- **ck**: `ContentTest.everyQuoteOfTheDayHasItsPlainSentence` · `verseOfDayChangesWithTheDay_notWithTheCall` · `FirstDaysTest` (+ `bringItBackAndTheQuoteFitOnAShortScreen`) · `check_langs` · `test_hand_plain_is_shipped` · by eye: fresh DEV install ➡ Heute = vampire sentence, plain words, "Zurückholen" wo scrolling

### D-138 @270101 · 📦 nxt stable = 1 cmd, tested on th oldest Android 2 · short changelog + page · Accepted (M8 #877 on 🦠's word "full steam ahead", 🦠 can veto · th ship itself = his yes)
- **ctx**: stable 1.1.0, DEV 1.2.10 · th page sold a chat th nxt version drops, ~520 words + all old notes · th update tst nvr ran on Android 8, th oldest we promise · "⏳ = ship stops" i maintenance.md was wrong: `notes.py` looks 4 a quoted "⏳", th file says `PENDING` ➡ it wd hv shipped w "v1.2.10 · ⏳" on screen
- **dc**: (1) `bin/ship.sh X.Y.Z` puts today's date i2 th ⏳ entry, commits + pushes, then apptool · another number than th notes' = stop, nothing written (2) `ship.sh` runs th update tst on Android 8 · 15 · 17, DEV deploys stay on 15 + 17 (3) changelog ≤ 5 lines, wh a reader feels (4) page: 1 sentence · 5 facts · 3 install steps · only this version's notes, older = GitHub releases (5) `read_pos` is i th update tst data
- **y**: date by hand = forgotten once = wrong 4 good · 3 Androids only where real readers get it, a DEV round stays short
- **alt**: date = day o th build, set now (wrong if his yes comes later) · keep old notes folded (1100 words nobody opens, GitHub hs them)
- **limits**: th date commit is pushed b4 th build ➡ a red update tst leaves a dated entry i main, harmless, same cmd again goes on
- **undo**: revert th #877 commits, no data touched
- **ck**: `test_bin.py` `ShipDate` · `Page.test_short_text`

### D-137 @270101 · 🪞 Arabic + Urdu book pages turn right-to-left · long words get a real hyphen · Accepted (M8 #867 on 🦠's word "goon all", 🦠 can veto)
- **ctx**: seen on th #866 walk · AR + UR: layout was mirrored (fold bottom-left), but tap · swipe · page flip ran th German way · Today's hint said "⬅ swipe" while its card deck alr ran mirrored · big font: only `bookBody` had hyphens ➡ a word wider than its line broke anywhere ("Abonnem|ent", "Siebentage|woche")
- **dc**: (1) UI lang is rtl ➡ th whole book is mirrored: spine + hinge right · tap left half / drag ➡ = nxt · fold drawn facing left (2) th 3 hint lines say th real side i AR + UR: only their translation differs (`hand_ui.json`), no extra string (3) `inLang(lang)` puts auto hyphens + th shown lang's rules on evy text style (M3 slots + `OmmType`)
- **y**: 1 book = 1 direction, th script's · hyphens i th theme, not per screen ➡ a new label can't forget them · th lang is set by hand cuz th fon's lang can be anoth one
- **alt**: smaller font steps (a big-font reader wants it big) · soft hyphens i th txts (13 langs by hand) · `LineBreak.Paragraph` evywhere (hyphenates short UI lines 2, restless)
- **limits**: hyphen rules come w Android ➡ a lang it has none 4 breaks as b4 · 1½ shown as ½1 i AR / UR = left, needs a native reader
- **undo**: revert th #867 commit, no data touched
- **ck**: `PageSideTest` (evy menu lang: tap · swipe · fold · Today's arrow · side words i th 2 page hints: DE EN AR UR ES FR ZH) · `HyphenTest`

### D-136 @270101 · 🧷 5 half sentences r back i th book · plan day 3 starts at th top o its section · Accepted (M8 #865 on 🦠's word "decide urself if ux, secu, art", 🦠 can veto)
- **ctx**: 5 o D-135's "left out" lines weren't tables: Marx's half sentence b4 a quote ("andrerseits als …"), `split.py` took it 4 a heading ¶ · day 3 opened w 8,41 "Wilhelm Wood, neunjährig": who asks him stands i 8,40
- **dc**: (1) `build.py` `LEADS` glues each onto th ¶ right aftr it, DE + EN · `translate_full.py --export` does th same i 11 langs (both halves were translated alr, 20 seams fixed by hand, `hand.json`) · no "left out" line there (2) `BEGIN` day 3 = 8,38, top o 8.3, same ~10 min, ends 8,59 (was 8,63)
- **y**: glued at build, aftr scores · quotes · plan cuts ➡ no ¶ nr, plan or note shifts · `ld` / `le` = length o th glued bit ➡ audiobook clip still matches its ¶ (`Verse.said`), else these 5 wd be silent
- **alt**: fix `split.py` (all ¶ nrs aftr it move, scores + 11 langs asked again) · each half sentence = own ¶ (nobody wants 2 mark o share "andrerseits als")
- **limits**: th 🎧 audiobook doesn't say th half sentences til these chapters r rendered again (as b4) · whoever is i day 3 right now sees 3 more ¶ on top
- **undo**: revert th #865 commits, no data touched
- **ck**: `ContentTest.halfSentencesAreShown` · `test_bin` `test_leads_*` · `test_day_3_opens_at_the_top_of_its_section`

### D-135 @270101 · 🔎 Honest small things: a ✔ only on wh u read · left-out places say so · a finished plan can be read again · Accepted (M8 #864 on 🦠's word "Decide [urself] if ux, secu, art, etc", 🦠 can veto)
- **ctx**: open ❓ fr #861 + #843 · 6 prefaces ticked on day 1, nobody read them · "export coming" stood i My Capital, it's long there · 37 places where th book goes on w a table / line th app hasn't got, wo a word ("we have 3 other lines:" ➡ nothing) · finished plan = dead end
- **dc**: (1) prefaces unticked, each ticks by itself, all 6 = 1 chapter i th count · ch. 8 stays ticked: its row says y ("already lived") (2) "export coming" out (3) `build.py gaps()` marks th ¶ b4 a left-out spot ➡ 1 quiet line there: table ⬄ short bit (line / formula) · not 4 titles, dates, signatures · EN own mark: its ¶ sometimes hold th table (4) finished plan ➡ "Read it again" ➡ part 1, old days stay i th log (streak · badges · unlocks) · mark = `plans_again` "plan|last day o th round b4" (5) D-133's numbers = confirmed: 3 plans aftr 7 read days, rest aftr 21 (o 1 finished plan)
- **y**: a ✔ u didn't earn + a colon wo wh follows = th app looks broken o lying · a mark i prefs, not a round nr i th db ➡ no schema change, notes safe
- **alt**: show th tables (needs a real table layout + 11 langs, 🔵) · delete old days on a new round (streak gone)
- **limits**: "again" shows fr th day aftr finishing (1 log row per plan + day: part 1 wd overwrite th last part) · older app + "Bring it back" ➡ ignores th mark, plan = finished there
- **undo**: revert th #864 code commit · `plans_again` is then just ignored, no data touched
- **ck**: `ReadAgainTest` (2, real app) · `PlanUnlockTest.aFinishedPlanCanBeReadAgain` · `ContentTest.leftOutPlacesAreMarked` + `endowedProgress` · `test_bin` `test_gaps_mark_what_the_app_leaves_out`

### D-134 @1231 · 🚪 A new reader's 1st 3 days: th vampire 1st · th part remembers ur place · no question b4 th 1st read day · Accepted (M8 #861 "fresh-eyes walk … fix th top 3, simplify", 🦠 can veto)
- **ctx**: DEV 1.2.6 walked on th emulator as a new reader, day 1 ➡ 3, EN (+ day 1 DE) · th fixed build again: DE day 1 ➡ 3, EN day 1
  - day 1 opened w 8,1-8,6 = Marx's A—B line sums, "we have 3 other lines:" + th lines weren't there (8,3-8,5 = kind `meta`, nvr shown) · th plan promises "exciting bits first" · cause = `fill()` grows a part backwards wh forwards is taken
  - part read halfway ➡ oth tab o app killed ➡ top again, 9 min o scrolling lost
  - very 1st screen = Android's notification question, behind it "Had the app before?", then "7 to go to 7"
- **dc**: (1) `build.py` `BEGIN = {0: "8,9"}`: day 1 = 8,9 ➡ 8,14, 1st ¶ holds "Capital is dead labour, that, vampire-like …" · ~6 min i place o 9 · both cuts · same index ➡ no new version (D-042) · (2) `ui/PlanSpot.kt`: "plan|day|¶|how far into it", saved wh a scroll stops, only while today's part is open (3) notification question aftr th 1st read day, once its rewards r closed · "had th app before?" under today's part · no milestone bar on day 0
- **y**: day 1 decides if sb comes back · 1,083 words < th 8 min rule (D-133) on purpose: 8,15 on = day 2 · ¶ + share, not px: holds aftr a font o language change
- **alt**: show th 3 lines (still algebra as page 1) · a "Continue" btn (1 more thing on Home) · ask i ⚙️ only (nobody finds it ➡ no reminder)
- **limits**: who nvr finishes a part is nvr asked (⚙️ still hs th switch) · th spot isn't i "Save my data"
- **ck**: `FirstDaysTest` (2, real app) · `test_bin` `PlanParts` (`test_day_1_opens_with_the_vampire` · `test_fill_begin`)

### D-133 @1230 · 🔒 1 reading plan at th start, 3 more aftr 7 read days, th rest aftr 1 finished plan o 21 read days · a part = ~10 min · Accepted (🦠 via M8 #831 "maybe just 1 at first … cuz THEN we K user is committed" · numbers ✔️ D-135)
- **ctx**: 9 plans open + 7 padlocks on day 1 · measured (200 words / min, th app's own number): `30tage` = 217 words a day = **1-2 min**, longest part o any plan = 1,652 ➡ nothing 2 cut, th start plan was far too short
- **dc**: start = `30tage` · each part = its 2 picked ¶ + th ¶ th follow i th book ➡ 1,605-1,899 words = **8-9.5 min** · nxt 3 = Montagmorgen · Vampir · Maschinenstürmer & KI · rest = 12
  - "read day" = a day w a plan part read (`planReadDays`) · an old quote Amen isn't 1
  - a plan u started, picked o got opened b4 = stays open (`seedPlans`, once) · no "new plan!" popup 4 those
  - locked = 1 quiet line under th list, no padlocks · old rules (badges · streak · level · luck · Christmas) = removed
  - same 30 days, same picks per day ➡ who is mid-plan keeps th day, th parts just get longer (no new cut, D-042)
- **y**: core = "read 10 min a day" · more choice only once sb really reads · **alt**: `jahr` (whole book) as start = 312 days, day 1 = prefaces · cut anew at 10 min = a new plan 2 write
- **open**: th oth plans' parts r still 1-8 min, shown honestly ("~2 min") ❓ 🦠 fill them th same way ⬄ keep as light ones
  - "bring it back" ➡ his old plans r no news either (`unseedPlans` ➡ days in ➡ `seedPlans`) · finished plan = 🏁 line, no "Start plan" btn (it led 2 no part) · read a plan a 2nd ti ➡ built, D-135 (both: review #843)
- **ck**: `PlanUnlockTest` 7 · `BringBackPlansTest` 2 · `test_bin PlanParts` 4 · `bin/build.py` `LOCKS` · `PART`

### D-132 @1230 · 🔥 Th streak grows only by reading th plan's part · old days all still count · Accepted (🦠 via M8 #831)
- **dc**: an Amen on th quote writes no reading day any more · th old ones (`losung` rows) stay i th log + count as b4 ➡ nobody loses a day, no switch date needed · Home: streak ➡ today's part w 1 big btn ➡ th quote below, smaller, a small "Amen"
- **y**: th streak shd say "I read", not "I tapped" · supersedes: 1 verse = a reading day (Fogg) · **alt**: a cut-off date per install (more state, same result)
- **limit**: who only tapped Amen til now: th streak breaks unless they read (that's th point) ➡ What's new says it i plain words (cali's review #843, [review_831.md](review_831.md) A)
- **ck**: `CoreDayTest` (real app: 2 old Amen days ➡ Amen = still 2 ➡ part read = 3) · update tst: a `losung` day must survive

### D-131 @1230 · ☭ Hammer + sickle only wh th day's part is read, right over th streak star · th quote gets its own small hop · Accepted (🦠 via M8 #831 "not th quote … just a gimmick") · supersedes D-034 + D-039
- **dc**: "Day complete" opens th time clock, ☭ swings over it, th BAM = th moment th star counts up (`SWOOSH_HIT_MS`) + 🔊 thud · quote Amen = 2 quote marks hop + nod, 0.8 s, 1 light tick, no sound (`QuoteHop`)
- **ck**: `FxQueueTest.sickleSwooshHasOneDoor` (exactly 1 call i th app) · `SoundHostTest`

### D-130 @1230 · 💬❌ Th chat is gone: comments, reading circles, common room, photos, name · Accepted (🦠 via M8 #831 "not necessary 4 th app. nice 2 see it works")
- **dc**: removed wholly, no hidden switch · code = git tag `chat-last` · supersedes D-020 (name) · D-072 · D-073 · D-076 · D-077 · D-080 · D-081 (login i th backup) · D-088 · D-100 · D-105 · also gone: 3 chat badges, th hourly check, invite links, `bin/matrix_e2e.py`
- **on th fon**: evy start removes login + password · circles · name · chat pictures · notification channel (`data/ChatGone.kt`) · notes · plans · streak · settings untouched
- **server**: not touched ➡ ops #834 decides wh nobody needs it · stable users still chat til 🦠 ships
- **limit**: old accounts + msgs stay on th server til then, th app can't delete them any more ➡ privacy txt says so (mail us) · stays: th anonymous reader count (no chat, no account)
- **ck**: `ChatGoneTest` 2 · update tst: an old install w a chat login must come out wo it (`bin/update_data.py` CHAT)

### D-129 @1230 · ⏰ Th daily verse is planned by th wall clock · 🎬 th start shows th launcher icon · Accepted (M8 #826, review_1225 leftovers)
- **ctx, verse**: listed as "1 h off aftr a clock change" · WorkManager's own rule read (2.10.5 bytecode) ➡ 2 more: th first delay counts fr th day th work was made (app opened again b4 th 1st verse ➡ verse too early) · aftr th 1st verse only "last run + 24 h" counts (**a new time i ⚙️ did nothing**, a late run stayed late)
- **dc, verse**: `schedule()` sets th exact nxt slot (`setNextScheduleTimeOverride`), zone-aware · th worker sets tomorrow's slot itself aftr each run · **y**: 1 rule 4 all 3 · **alt**: a `TIMEZONE_CHANGED` receiver (nvr fires on a clock change) · exact alarms (extra permission, a daily nudge needs no minute)
- **limit**: app opened betw th slot + a late run ➡ that day's nudge is skipped (he's i th app alr) · travel: right aftr th nxt run o app start
- **ctx, splash**: ~120 ms bare spinner betw Android's own splash (launcher icon) + Today = a flicker
- **dc, splash**: `ui/ds/Splash.kt` = same icon, size, spot, on paper · spinner joins only aftr 0.7 s · **y**: th hand-over isn't seen, no new library · **alt**: `core-splashscreen` (holds Android's splash; + a dep, + a theme swap) · Android 8-11 hs no own splash ➡ paper, then th icon
- **ck**: `ReminderTimeTest` (7, asks WorkManager's table · 1 = th old way, proven wrong) · `SplashTest` (2)

### D-128 @1229 · 📲 Y 🦠's updates got refused · a tap alw asks · save + bring back = 1 file · Proposed (🦠 via M8 #804 "deal breaker … updates just work out of the box")
- **ctx**: 🦠 hd 2 uninstall omm + cali, in-app + page apk both refused
- **found, omm = th signing key, twice** (download log, times UTC · it hs no client id ➡ phone ⬄ tow told apart by speed + a browser's 3 parallel parts = a strong guess, no proof):
  - 12-26 01:47 in-app + 03:01 browser: 1224 (wrong key) over his good build ➡ refused = his screenshot 04:02 (`UPDATE_INCOMPATIBLE`)
  - 04:03 browser takes 1224 again = uninstall + fresh install ➡ **from here th wrong key sits on his phone**
  - 12-26 13:36 (1226.1347) + 12-27 21:43 (1.2.4), good builds ➡ refused over 1224 · 14 s later th *stable* page opens: only builds b4 1.2.1 do that ➡ 1224 was still on it
  - ➡ our healing deploy cost him th 2nd uninstall · nobody told him i th app: 1224 is too old 2 name th reason
- **found, cali**: 12-20 = key (cali D-190) · since then 3 in-app downloads (0.2.1 · 0.2.4-b2 · 0.2.8), no browser download aftr any · no phone-like download o 0.2.9 ➡ "cali refused again" is **not proven**, ask his version
- **found, a trap i our code** (cali's find F1): evy tapped Install asked Android 4 "no question" ➡ fr th 2nd in-app update on = th silent path = th 1 his GrapheneOS refused @1123 (D-083) · whether it hit him since = can't tell
- **ruled out**: GrapheneOS fs-verity rule (system apps only, its release notes) · GrapheneOS bug #9505 (Android 17 QPR2, 12-04 ➡ 12-26: needs a v4 signature, ours = v2, + it stops fresh installs too) · Google's developer verification (so far BR · ID · SG · TH only, GrapheneOS prob unaffected) · sdk · ABI · version code (all builds read w `aapt2`)
- **dc**: (1) kit 0.8.0: a tap alw shows Android's question, only th bg worker tries silent (kit D-015) · (2) "Save my data" = 1 tap, 1 file i Downloads · "Bring it back" = pick it (Today on a fresh install + ⚙️) · chat login + circles stay out (`Prefs.SKIP`: plain file, a password nvr goes there) · (3) refusal screen: reason · save · 4 steps · "Send report" = share sheet w th txt ready (no address i it: repo-guard stops a new line w our public mail address ➡ prefilled mail = 🦠's call ❓) · (4) DEV: "Update worked: old ➡ new" on Today
- **y**: Android nvr lets anoth key over an app ➡ th only help is a way out th loses nothing · notes as shared txt (#730) cd not come back i
- **alt**: kit's `_good.db` as th file (needs th same schema, hs no settings) · Google backup (GrapheneOS = Seedvault, off by dflt) · key rotation v3 (needs both keys + helps only Android 9+ w a lineage signed by th wrong key)
- **ck**: `SavedDataTest` (7) · `UpdateRefusedDialogTest` · `UpdateTest.aTappedInstallAlwaysAsks` · `update_test --save` on Android 15 + 17 QPR2

### D-127 @1227 · 🧪 On CI th unit tsts get a fresh process evy 15 classes · Accepted (M8 #791, CI 1781)
- **ctx**: CI 1781 died "daemon disappeared" = killed at th runner's 3.5 G cap · measured on tow, CI's flags, no cap: peak 4.0 G b4 #791, 3.9 G w it ➡ not th new module, evy run scraped along th cap · 1 tst process ran all 336 tsts + grew 2 1.8-2.2 G nxt 2 th build's own 2 G · its small code cache can run out 2 = tsts red by chance (11 i 1 local run)
- **dc**: `forkEvery = 15` only w `-PleanTest` (CI) ➡ tst half peaks 2.8 G (was 3.4), 3 min instead o 2.5
- **y**: bounds both w 1 line · **alt**: 2 gradle calls i `ci.yml` (helps memory, not th code cache) · bigger cap (3.5 G = runner's max)
- **found by it**: `UpdateRefusedDialogTest` raced th live server's answer ➡ holds its own state now
- **ck**: `cilog <run>` android ✅ · measure again: CI's gradle line wo a cap + `ps` RSS evy 2 s (🚫 no capped run on tow: alert popups on 🦠's desktop)

### D-126 @1227 · 💾 Th notes rescue lives i th kit, here = only our 3 tables · Accepted (M8 #791)
- **ctx**: cali needs th same rescue 4 its trainings (a damaged file = gone wo a word) · 2 copies wd drift
- **dc**: `appkit/core/rescue` (kit 0.7.0, its adr D-013) does it all · omm = `data/NotesRescue.kt`: table list · wh a nonsense row looks like · 2 notes, nobody knows which is newer ➡ note under note · popup counts · `ui/RescueDialog.kt` = our look + words
- **y**: same behavior (D-124 holds) · file names on phones unchanged, DEV 1.2.4's leftovers r understood
- **ck**: `DbRescueTest` (22, our real tables) · `RescueDialogTest` (3) · kit `:rescue:testDebugUnitTest` (31, toy schema, runs i our CI 2)

### D-125 @1227 · 📖 A ¶ th tells its neighbour is found by letters (CI) + by meaning (local model) · Accepted (M8 #775)
- **ctx**: 🦊 #769 saw ~170 ¶ w th nxt ¶'s txt i them · a closer look: 3 kinds: own + nxt ¶ · **only** th nxt ¶ (own txt gone) · cut 2 a stump (ur `17,8`: 3000 letters ➡ 60) · footnotes 2 · cause: th English ¶ handed over as a help holds anoth stretch o th book than th German 1
- **dc**: (1) `slips.neighbours`: ¶ cut i2 12-letter pieces (zh 5), how many stand i a ¶ ≤ 3 away, minus th German's own share ➡ `twice` · length vs wh this lang usually needs ➡ `bloated` / `short` · `check_langs` uses it ➡ CI + ship red (2) `reslip.py` asks those wo th English, takes an answer only wh bge-m3 (on tow) finds its own German closest + length .62-1.5 (3) `reslip.py --meaning` = th whole book ckd by meaning ➡ also finds chains (¶ 1 tells 2, 2 tells 3: no shared letters)
- **y**: letters r free + run i CI · meaning needs a GPU ➡ a hand-started ck aftr a big translation run
- **alt**: length only (a swapped ¶ hs a normal length) · meaning only (CI hs no GPU) · re-translate evything (~9 h, new slips)
- **numbers**: old txt: 424 marked by letters (innocent half o a pair incl.) · ~455 asked (letters + meaning, innocent half out) · ¶ > 2500 letters r asked i parts (th model stops early else: 5500 ➡ 900 letters)
- **limits**: a new chain = not seen by CI, only by `--meaning` · a quote + th editors' ⟨translation⟩ o it = same twice on purpose, skipped
- **ck**: `bin/slips.py` = 0 · `mtool q run --need 21 --ollama -- python3 bin/reslip.py --meaning -n` · `test_bin` `test_a_paragraph_that_tells_its_neighbour` + `test_a_shifted_paragraph_is_red_i_ci`

### D-124 @1227 · 💾 A broken notes file is kept, read out + topped up fr a copy · Accepted (M8 #775 "user must nvr lose notes")
- **ctx**: `marx.db` = notes · marks · read ¶ · streak · file damaged (power cut mid-write, bad storage) ➡ Android's dflt deletes it + starts empty, wo a word
- **dc** (code since D-126: kit `appkit/core/rescue` + `data/NotesRescue.kt`; around Room's opener, not on th main thread): evy start, b4 th 1st query, SQLite's `quick_check` ➡ ok = 1 copy `marx_good.db` · broken / empty / gone ➡ file set aside (renamed, nvr deleted) ➡ fresh file ➡ evy row still readable (row by row, so 1 bad page costs only its rows) + wh only th copy hs ➡ 1 popup: wh happened · how many notes + days r back · "Share damaged file" (zip)
- **write log** (`-wal` = th newest notes, til Android folds it i): SQLite stops at its 1st bad piece wo a word, th db still "looks" healthy ➡ we walk its checksums · start bad ➡ set aside · middle bad ➡ front kept, a copy aside · alw told, even if nothing came back (🦊) · a cut last write = normal, quiet
- **th copy is nvr replaced by a poorer db**: a note th copy hs + th db lacks = lost ➡ fill + tell (th app itself nvr drops a row, a deleted note stays as an empty row)
- **wh is newer = th order o events** (db > broken file > copy), nvr `updatedAt`: that's th phone's clock, it can go back ➡ an edit snapped back 2 its old txt on a healthy file · can't tell (th log broke, o written betw a failed + a good rescue) ➡ both kept, note under note
- **review by cali** (#787, `pr/cali/review_of_omm_rescue_1227.md`): A clock back · B id moves vs copy (open 1st, then drop it) · C popup evy start (write log folded i aftr a fill) · D killed betw 2 renames ➡ each red on th 1st version, fixed b4 any release
- **breaks while th app runs**: file set aside, popup "Restart app" ➡ th nxt start brings th rows back · til then nothing can be saved (Room keeps th dead connection)
- **can he get them back?** yes: evything up 2 th last app start (copy) + wh is still readable o th rest · lost only: rows written since th last start **and** on th damaged page / behind th damaged piece o th log
- **y**: a damaged file is mostly readable · th copy covers "all noise" · rename needs no free space
- **alt**: only keep it aside + say so (then th reader has a file he can't open) · Google backup (≥ 1 day old, off on many fons) · ask him 2 export (nobody does)
- **limits**: file broken: a read-mark / day undone since th last start can come back · a future schema 2: copy + kept files still hv th old columns ➡ `read` must know both · kept files r nvr cleaned up (small)
- **ck**: `DbRescueTest` (21) · `RescueDialogTest` (3) · `bin/crash_hunt.py … files` ("db = junk" steps)

### D-123 @1227 · 🌐 1 rule finds a txt th fell out o its language, 4 UI + quotes + whole book · evy screen walked i 13 langs · Accepted (M8 #769)
- **ctx**: 73 spots w a foreign script were known (#761) · a wider look found ~460 i ~430 txts: JSON wrappers on screen (96) · whole ¶ left i German · 7 zh quotes i English · "[161]" w th nxt ¶'s 10 000 letters behind it, i all 11 langs · words half Latin · only UI strings were ckd · 🦊 then found 2 kinds th 1st rule missed: + ~500 hits (German ⟨glosses⟩ copied, lone Latin words)
- **dc**: (1) `bin/slips.py` = th 1 rule (script · fused · stray · gloss · german / english · label · json · long), reads th German + English source nxt 2 th txt, so Marx's own Greek / French / English quotes pass · `check_langs.py` uses it ➡ CI + ship red on 1 new slip (2) `bin/reslip.py` re-asks only those, 1 at a ti, takes an answer only wh th rule finds nothing + length + footnotes fit · th rest by hand: `data/i18n_full/hand.json` · glosses = 1 table per lang (`gloss.json`, model, `--gloss`), 60 phrases corrected i `gloss_hand.json` (wins) (3) editors' German words ("4. Auflage" · Pfd. · Siehe · „ “) get th lang's own at export (`editor_words`) (4) `LangWalkTest` walks th real app i 13 langs: cut · torn mid-word · wrong script · still English, spoken labels 2
- **found by th walk**: TalkBack said star, ★ close, ribbon, seal + strike days i English / German i evy lang · Urdu week row = "M T W" (Unicode's own data) · ru + fr share btns cut · hi "MEW p." = nonsense
- **y**: th same model repeats th same slip ➡ a rule th judges th answer, not a better prompt · th source must sit nxt 2 it, else evy quote is a false alarm
- **alt**: list o allowed words per lang (nvr done) · re-translate th whole book (~9 h, new slips) · only script ranges (misses German, JSON, long)
- **limits**: finds language, not meaning · hi / bn / ur / ar hand fixes = no native reader looked ➡ recipe: a friend per lang reads that lang's rows i `data/i18n_full/hand.json` + `gloss_hand.json` + `data/i18n/hand_ui.json` (~40 short lines, 10 min), wrong ones ➡ edit there, `bin/reslip.py --hand`
- **ck**: `bin/slips.py` = 0 · `test_bin` `test_slip_i_th_book_o_a_quote_is_refused` + `test_what_counts_as_a_slip` · `LangWalkTest`

### D-122 @1226 · 🔄 An old build can't linger on screen · crash hunt = a script · gradle daemons go home aftr 10 min · Accepted (M8 #761)
- **ctx**: 🦠's fon may hv been offered an old build · idle daemons held ~7 G on tow · th crash hunt's runner was lost twice
- **dc**: (1) app back on screen (≥ 30 s apart) o dialog opened ➡ asks th server, its answer replaces th offer, also "taken back" (kit `Update.refresh`) · DEV page asks `version.json` past th cache + reloads itself once when it's old · (2) `bin/crash_hunt.py`: links · process death · rotation · broken files · 🎧 walk · monkey, against a local copy o th site · (3) `android/gradle.properties`: 10 min idle, 3 G + 2 G caps
- **where an old build can still show** (not ours 2 fix): an app older than 1.2.2 left open ➡ close it fully · an apk alr i Downloads · a page copy fr b4 1.2.2 i a browser cache (server sends no `Cache-Control` ➡ 📮 ops) · ruled out: th app's own apk cache (name + sha256), notifications (Android drops them on update)
- **found by th walk**: suggested reader name was anoth one aftr evy start ➡ 1 per install · 🎧 marker covered th ¶'s 1st line ➡ i th gap above
- 💥 **found by random taps** (seed 12): i 中文 th whole Plans screen crashed, **stable too since 1.0.0** · y: translation says "%s … %d" 4 "%d … %s", th check compared only which slots, not their order ➡ slots numbered (`%2$s … %1$d`), check + repair compare arg by arg, `.f()` nvr throws · + 9 strings w 2 numbers th wrong way round (zh · hi · bn · ur) ➡ by hand · `crash_hunt.py langs` = evy tab i 13 langs
- **also**: 1st look at th book offline hid 🎧 til tomorrow (no net was stamped like "server hs none") ➡ only an answer is stamped
- ~~**open**: a broken `marx.db` is replaced by an empty one wo a word (Android's dflt)~~ ➡ fixed, D-124
- **ck**: kit `refreshReplacesAnOldOffer` · `update_test` "left open" (banner + dialog) · `test_apptool.sh` "old copy reloads once" · `SuggestedNameTest` · `ContentDecodeTest.everyUiStringFormatsInEveryLang` · `VoicePackTest.offlineIsNotAnAnswer` · `bin/crash_hunt.py -h`

### D-121 @1226 · 🔎 A refused install = 1 screenshot tells why · DEV + stable share 1 plain number line · Accepted (🦠 via M8 #747)
- **ctx**: 🦠's fon refused DEV 1226.1347 · nobody cd say fr afar which build + key he hd · "no need 4 th date string"
- **dc**: (1) refusal shows installed ⬄ new version + key (8 chars) + Android's words + Android version, w "Copy details" · DEV ⚙️ shows th key · "web page" opens th own channel's page (was: stable's, also fr DEV) w version + key behind `#` (nvr sent) ➡ th page compares · (2) opening th update dialog alw asks th server (was: only while nothing was known ➡ an app left open offered an old build) · (3) DEV = last number + 1, stable = th live DEV's number (kit adr D-011) · changelog: th unshipped top entry is marked `PENDING`, not found by its number any more
- **proof** (emulator, real builds): 1226.1347 is refused w UPDATE_INCOMPATIBLE when 1224 is installed · when 1224 is only left i a 2nd user profile · aftr an uninstall th kept its data · works: aftr a clean uninstall · over 1212 · w Obtainium as installer · 1212 left open keeps offering 1224
- **y**: a key mismatch can't be seen on a fon wo tools · names wo dates can be read out + remembered
- **alt**: check th keys b4 asking Android (our guess instead o its answer) · version + key i th page's address (lands i server logs)
- **ck**: `UpdateRefusedDialogTest` · `UpdateStepTest.whatsNewNotesAndWhenToShow` · kit `UpdateTest.detailsNameBothKeys` / `plainNumbersReachOldBuilds` · `update_test` "left open" · `test_apptool.sh` (page script + numbers)

### D-120 @1226 · 🔴 Signing key is pinned · no upload wo cert gate + a real update on th emulator · a refusal says why · Accepted (🦠 #730 "we need 2 test this wh changing anything i updater, o whatever causes it")
- **post-mortem**:
  1. @1219 tow was rebuilt (dr_tow), `~/.android` was not i th restore ➡ th key evy install is signed w was gone fr th box
  2. gradle saw no debug key + made a new one (20:27), wo a word ➡ DEV 1223.1800 + 1224.0539 went out w cert `bf4f7628…` instead o `20b07726…`
  3. Android refuses such an update (INSTALL_FAILED_UPDATE_INCOMPATIBLE), i th app + fr th page · th app said "internet?" · found by 🦠's own fon, 2.5 days later
  4. nothing looked at a cert: tsts, lint, 🦊, CI all green, since no line o updater code hd changed · stable 1.1.0 was safe only cuz nobody shipped: th nxt "ship" fr tow wd hv cut off evy user
  5. fix = this D · th old key is back (🦠 @1226)
- **dc**: (1) `bin/lib.sh` names th key file (`SIGN_KEY` = `~/.android/omm.keystore`) + pins its cert (`SIGN_CERT`, full sha256) · gradle signs fr that file, `-PsignKey` + no file = stop · tsts, CI, a clone may use any key: their apk can't get out · (2) kit gate b4 evy upload, fail closed, on th finished apk: cert = pinned = th live apk's · versionCode > live · app id same · "can't tell" = no · (3) `update_test` b4 EVY upload: live apk + older ones ➡ data in ➡ update i th app (local copy o th site, own CA, old apks unmodified) + w th page's apk ➡ data still there · red paths · (4) aftr upload `live_check` fr outside, red ➡ old page + `version.json` go back by themselves, no tag · nightly th same (`systemd/omm-live-check.timer` ➡ ntfy) · (5) th update dialog names Android's reason · anoth key ➡ "our mistake, this app keeps working" + **Save my notes** (share as txt) b4 any uninstall
- **y**: a wrong key costs evy reader their notes + streak, + they leave · th check must sit on th finished file, not on a config we believe · Android itself is th only judge o an update ➡ ask it b4 each upload
- **alt**: only refuse when `debug.keystore` is missing (cali D-190: misses a wrong file put back) · fake `INSTALL_FAILED…` i a unit tst (proves our guess, not Android) · a tst build w anoth web address (then th apk ppl hv is not wh we tst) · a silent `--force` (➡ `--heal <cert>`: names th bad cert, DEV only, th new apk still needs th pinned one)
- **1st real run** (#732 @1226): red proof = an apk signed w `bf4f7628…` fails both green paths ("internet?" i 1.1.0) · found: Save my notes vanished once th share sheet hd opened, saved o not ➡ stays as 2nd btn (`UpdateRefusedDialogTest`) · tool: closes popups o th day, dialog shot, settings ckd by value
  - **disk full** (2 real bugs, 1.1.0 crashes too): WorkManager can't open its db ➡ `SQLiteFullException` kills th app at evy start ➡ `MarxApp` = `Configuration.Provider` w an error handler, its auto-start out o th manifest (`workManagerFailureIsLoggedNotFatal`) · th download folder can't be made = said "connection lost" ➡ `SPACE` (kit `fullDiskIsNamed`) · 1 tst bug: th phone shell's 32-bit sums emptied th "full" disk again
- **cost**: a deploy = + ~5 min + th emulator · whoever installed DEV 1223 / 1224 fresh uninstalls once (said on th DEV page) · th key is still 1 file on 1 box + 🦠's backup
- **ck**: `appkit/tool/test_apptool.sh` (gate half = real signed apks) · `apptool check` · `bin/live_check.sh -q` · `UpdateTest.refusedNamesTheReason` · `UpdateStepTest.notesTextHoldsEveryNote` · kit: appkit adr D-010

### D-119 @1226 · 📦 Page reads go out batched · a tst may skip only behind `-Pshots` / `-Plive` · a shipped fon's db file is a frozen tst input · Proposed (crew default ❓ · #727 pt9-10)
- **ctx**: review_1225 leftovers: `pageSeen` = 2 HTTPS calls per page turn (leafing 30 pages = 60 calls) · `modeFlipsBeforeStored` skipped itself wh its race wasn't staged (green, checks nothing) · `marx.db` (notes · marks · streak) hd no tst th an old fon's file still opens · pack download hd no size cap · delete-account order lived inline i `AppVm`, run only i `-Plive`
- **dc**: `Community.PageSeen` collects pages til th reader rests 1.5 s (o 20 wait) ➡ 1 `/read` + 1 `/stats` 4 all · a send on th wire is nvr cancelled by th nxt turn · `SkipGuardTest`: an `assume…` / `@Ignore` wo th shots / live switch = red · th one skip left became a hard assert (staged i 5 / 5 CI runs read) · `DbShippedSchemaTest` builds th v1 file fr SQL + hash frozen i th tst (not fr `schemas/1.json`, th build rewrites that) · `VoicePacks.httpTo` refuses > 256 MB (said length = b4 a byte lands · no / lying length = cut at th cap) · `Matrix.deleteAccount` = th order (token ck ➡ redact ➡ blank name ➡ deactivate) as 1 fn
- **y**: th count under a page is social proof, not a live meter ➡ 1.5 s later costs nothing, th radio wakes once per rest · a skipped tst reads as green 2 evybody (🦠 · CI · 🦊) · a changed `@Entity` wo a Migration = crash at app start, th only way out wipes th reader's notes ➡ th most expensive bug th app can ship
- **alt**: debounce only, no batch (rejected: still 2 calls per rest per page aftr a slow leaf) · remember sent pages per day on th fon (rejected: th server alr counts once / day, + a day flip mid-run) · fail CI on any SKIPPED line (rejected: 19 shot / live tsts skip by design) · Room `MigrationTestHelper` (needs an instrumented run = no CI here) · exact manifest `bytes` as th download cap (better, th fetch fn doesn't get th manifest row ➡ later)
- **ck**: `CommunityTest` 9 (5 new: 1 pair 4 3 pages · full batch at once · 45-page burst = 20 + 20 + 5 · a turn mid-send loses nothing · offline quiet) · `SkipGuardTest` 2 · `DbShippedSchemaTest` 3 (incl. a foreign hash is refused) · `PackDownloadCapTest` 6 (real local http server) · `MatrixTest` deleteAccount ×5 · 🦠 (todo 👀 box): "👥 N×" i th page's head line shows ~1.5 s aftr u rest on a page (was right aftr th turn) ok ❓ · not tsted: th 🎧 player's threading + release (rule `appendOk` only ➡ 1 emulator walk, todo 🔵)

### D-118 @1225 · 🛡️ Whole-repo review lives i th public repo · audio packs unpack 2 ≤ 256 MB / 10 000 files · link doors take exact ids only · Proposed (crew default ❓ · #717 / #727)
- **ctx**: #717 asked 4 `review_1225.md` (top 5 + tables) · th repo is public · th review also found 3 doors wo a cap o an exact check: pack unzip (hash pins th zip, not its unpacked size) · `ohmymarx://kreis/<code>` (any script's letters, empty code = a card w a Join btn) · `ohmymarx://b/<id>` (th front o th path matched)
- **dc**: th review file is committed like evy oth doc: rows = fixed · alr said i public adr / notes · o visible i th public code — no step-by-step abuse · `installZip` refuses a pack over `ZIP_MAX_BYTES` 256 MB o `ZIP_MAX_FILES` 10 000, old pack stays · `inviteCode` = A-Z 0-9, 4-8 chars, else no card · `bookId` = th whole path part is an id · counter API: limiter table capped hard (full o live clients ➡ a new one waits), own errors = JSON w th status phrase only, `Server: omm/1`
- **y**: an open list o wh's weak beats a hidden one 4 a hobby app w public code (th finder reads th code anyway) · caps sit ≥ 4× above th biggest real pack (55 MB · 321 clips, live manifests @1225) so no real download ever meets them
- **alt**: review ➡ git-ignored `priv/` (rejected: M8 + oth crews route fr it, `priv/` is not theirs 2 read) · per-entry cap only (rejected: 10 000 small files = same full disk) · manifest-declared unpacked size (better, needs audio crew's pack format ➡ later)
- **ck**: `InstallZipHostileTest` 7 · `CrashPathsUiTest` 5 (real app: invite link · book link · 9 junk links · Kreis rotate · note rotate) · `test_omm_api.py` 18 · 🦠: review i th public repo ok ⬄ move it 2 `priv/` ❓ (1 `git mv` + ignore, history keeps th old copy)

### D-117 @1225 · 🛡️ Counter API holds ≤ 50 000 readers a day + counts IPv6 per /64 · Proposed (crew default ❓ · #717 review)
- **ctx**: review_1225 · a token is free 2 make + leaves ≤ 21 `seen` rows til midnight ➡ th rate limit alone (120 writes / min / IP) = 3.6 M rows a day per IP on th VPS disk, + 1 home line owns a whole IPv6 /64 ➡ "per IP" = no limit
- **dc**: `server/omm_api.py` · `MAX_TOKENS = 50_000` distinct tokens a day ➡ th nxt NEW token gets `429 {"error":"full today"}`, known ones go on, totals untouched · rate-limit key = IPv4 address o IPv6 /64 (`rate_key`) · same pass, no design choice: limiter forgets idle clients (it nvr did) · 10 s socket timeout · bad `Content-Length` / deep JSON / sqlite error = an answer (400 / 503) + ROLLBACK, nvr a dead thread o a store stuck i `BEGIN`
- **y**: th counter = social proof (README), so "stops counting new readers on a flooded day" costs nothing real · th disk is shared w evy oth service on th box · today's real readers = dozens, 50 000 = far above
- **alt**: per-IP token cap (rejected: needs IPs kept 4 a day = against th privacy promise) · proof-o-work / signed tokens (rejected: 200 lines 4 a vanity number) · no cap + ops disk alert only (rejected: th alert comes aftr th disk is full)
- **ck**: `test_omm_api.py` 15 (9 new: cap · cap aftr restart · stalled body · bad length · deep JSON · failed write · limiter prune · /64) · ruff + bandit + cov 95 % local · ⚠️ a flooder can spend th day's 50 000 ➡ real new readers uncounted til midnight (accepted) · live only aftr ops rebuilds `omm-api` (👤 ops)
  - 🦠 keep 50 000 · lower it · no cap ❓ — th number 2 judge by: `curl -s https://scagent.de/omm/api/v1/stats` ➡ `readers_today` (@1225 07:5x = 3) · 50 000 = ~1.05 M `seen` rows worst case ≈ 60 MB til midnight · change = 1 const (`MAX_TOKENS`) + ops rebuild

### D-116 @1225 · 🔍 Book search runs i memory on a folded copy o th shown lang's txt, no FTS index · Proposed (crew default ❓ · #710)
- **ctx**: 💭 item (#568 🦠 "fuzzy search") planned step 1 = SQLite FTS5 trigram · th book alr sits i memory as JSON (`verses.json` + `full_<xx>.json`), th DB holds only user state · 13 langs, 1 o them wo spaces (zh)
- **dc**: `logic/BookSearch.kt` folds evy ¶ once (lowercase · accents / umlauts / harakat off · ß ➡ ss · non-letters ➡ 1 space) ➡ substring match · rank: ref jump ("13,105" · "S. 49") > phrase > all words, book order inside a rank · typo: a word ≥ 4 letters found nowhere ➡ nearest word o th book (edit distance 1, 2 fr 8 letters) + th UI says "Showing results for …" · index built off th main thread while th field hs txt, dropped when empty · UI = field on top o 📚 Read, hits replace th chapters (`ui/BookSearchUi.kt`) · `SEARCH_ON = true`
- **y**: no index file, no DB migration, 0 MB · same code 4 all 13 langs (substring works wo a tokenizer) · th cost = a 2nd copy o 1 lang's txt, only while searching
- **alt**: FTS5 trigram table per lang (rejected 4 now: index files + migration + a 2nd home 4 th book txt · its ranking wd be better on long queries — not measured) · meaning search w vectors (step 2 o th 💭 item, only if asked)
- **ck**: `BookSearchTest` 10 (real book: DE · EN · zh · ar · ru · hi · typos · refs · speed) · `BookSearchUiTest` 2 (real app) · ⚠️ open: `SEARCH_ON = true` ➡ ships w th nxt stable unless 🦠 says DEV only ❓ · hits list not i th `A11yAuditTest` walk yet · fold logic stands twice (`fold()` + `snippet()`) · 🦊 not run yet

### D-115 @1224 · 🧾 SBOM = a view o th gradle lockfile (`bin/sbom.py` ➡ `sbom.cdx.json`), committed + drift-tested · Proposed (crew default ❓ · #693)
- **ctx**: 🔵 "SBOM 4 th public repo" (aa #588 showcase) · #610 scoped th gradle plugin route: `org.cyclonedx.bom` 3.x = a new plugin i a locked graph, must sit i th offline gradle cache b4 a ship, known Android-variant quirks · th lockfile alr pins evy module (trivy + osv scan it on evy push)
- **dc**: `bin/sbom.py` reads `android/app/gradle.lockfile`, keeps `releaseRuntimeClasspath` (= wh th APK contains) ➡ CycloneDX 1.5 JSON, 158 components w `pkg:maven` purls · no timestamp, serial = hash o th lockfile ➡ same bytes evy run · committed as `sbom.cdx.json` · `--check` i `test_bin.py` (a dependency bump wo a new SBOM = CI red) · root component carries no version (a ship's version bump must not make it stale) · `--version-stamp` 4 a release asset
- **y**: 0 new build deps · th SBOM can't disagree w wh we lock + scan · readable by trivy (`trivy sbom` ✔️ 0 vulns) · grype · Dependency-Track
- **alt**: cyclonedx gradle plugin (rejected 4 now: see ctx · wd add hashes + licenses + th dependency tree) · generate only i CI as an artifact (rejected: th shared am0/ci workflow = ops' file · a committed file is wh a repo visitor sees)
- **ck**: `test_bin.py Sbom` (4) · ⚠️ less than th plugin gives: no hashes, no per-module licenses, flat dependency list · server = stdlib only (noted as a property) · left: attach `oh-my-marx-<ver>.cdx.json` 2 th GitHub release = appkit `apptool` hook + outward ➡ 🔵

### D-114 @1224 · 📱 tow runs an Android emulator 4 numbers + smoke, tsts stay Robolectric · Proposed (crew default ❓ · #693)
- **ctx**: #693 asked 4 cold-start + jank numbers b4 ⬄ aftr · our docs said "no KVM on tow ➡ no emulator" (D-019 era) · `/dev/kvm` is there now · 🦠's fon = his private screen, not a bench
- **dc**: AVD `omm35` (API 35 `default` x86_64 image, no Play) under `~/Android/Sdk` · used 4: perf numbers (`bin/perf_bench.sh`: `am start -W` + "Fully drawn" + `gfxinfo`, median o N) · capturing th baseline profile (`bin/baseline_profile.sh`) · a crash-watch walk o a release build · create + start + stop cmds ➡ README § "Emulator: speed numbers and the baseline profile" · started by hand, headless, nvr left running (3-7 GB RAM = th gradle queue starves)
- **y**: R8 + a baseline profile can't be judged on th JVM · an emulator on th dev box costs no 🦠 minute
- **alt**: Macrobenchmark module + baselineprofile plugin (rejected 4 now: 2 new plugins + a module i a locked dep graph 4 3 numbers) · 🦠's fon (rejected: his time + private screen) · CI emulator (rejected: no KVM on th runner)
- **ck**: `bin/baseline_profile.sh --run` ends w ✔️ + rule count · ⚠️ numbers = relative only (desktop CPU, software GPU, host load moves them ±100 ms ➡ compare back 2 back) · ❓ 🦠 / sys: th SDK emulator + image (~2.5 G) = a shadow install on tow ➡ ansible ❓

### D-113 @1224 · ⚡ Release = R8 (shrink + optimize, names kept) + th app's own baseline profile + book parsed fr th stream · Proposed (crew default ❓ · #693)
- **ctx**: release hd `isMinifyEnabled = false` (25.4 MB, evy lib class shipped) · only th libs' baseline profiles, none 4 our code · `verses.json` (4 MB) read into 1 String b4 parsing · numbers = `bin/perf_bench.sh` on th emulator, b4 APK then aftr APK back 2 back (@1224 05:10 + 05:15, host load 2.7-6), median o 10 cold starts ➡ Today:
  - content on screen ("Fully drawn"), fresh install: 460 ➡ **386 ms** (−16 %) · aftr th profile is compiled: 386 ➡ **332 ms** (−14 %) · 1st frame 313 ➡ 276 ms · reader via link 396 ➡ 333 ms
  - ⚠️ how firm: th box was not quiet (load 2.7-6: th emulator + oth crews' jobs; th script asks 4 < 2) ➡ th direction holds (th 10-run ranges don't touch: w profile 380-430 ⬄ 316-354 ms · fresh 437-508 ⬄ 365-424 ms), th size o th gain = ± ~20 ms ➡ read "−14 %" as "roughly a seventh", not as a measured constant · a fon will differ
  - APK 25 359 463 ➡ **15 733 659 B** (−38 %) · scroll / page-turn frames: no change (5 % ⬄ 5 % · 7 % ⬄ 8 % janky = noise on a software GPU)
  - ⚠️ th 1st write-up said 421 ➡ 338 ms (−20 %): that run's profile was captured b4 th stream-parse change (it named th String parser, 🦊 caught it) + its b4 number sat 35 ms higher on a busier host ➡ profile re-captured on th final code, both APKs re-measured, th numbers above replace it · b4 numbers move ±40 ms between sessions ➡ only a back-2-back pair counts
- **dc**: `release { isMinifyEnabled = true · isShrinkResources = true }` + `proguard-rules.pro` = `-dontobfuscate` + line numbers, no keep rules o our own (0 reflection · 0 `getIdentifier`) · `src/main/baseline-prof.txt` (5 204 rules, generated by `bin/baseline_profile.sh`: our code + kotlin + kotlinx · captured on th unshrunk build `-PnoShrink`: th file names source classes + methods, R8 rewrites it 4 th shrunk APK · th script refuses a shrunk APK) · `ContentRepo.read` = `decodeFromStream` · `ReportDrawnWhen { loaded }` = th "content is up" mark (logcat · ART)
- **y**: th stable APK friends sideload = 10 MB less 2 pull + ~1/7 faster 2 th 1st verse (emulator) · names kept: public repo, a pasted stack trace reads as th source
- **alt**: obfuscate too (rejected: ~0.3 MB 4 unreadable traces) · R8 on DEV (debug) builds as well (rejected: 1.5 min per DEV build + debug stays debuggable · ⚠️ cost: 🦠's DEV fon tst doesn't run th shrunk code ➡ th stable APK needs its own smoke, see ck) · baselineprofile gradle plugin (rejected: D-114 alt)
- **ck**: `ContentDecodeTest` (stream ⬄ string = same objects on th shipped files · 7-byte buffer) · emulator walk o th R8 APK: 5 tabs · ⚙️ · reader · lang switch · Amen ➡ 0 crashes · ⚠️ R8 warns "error parsing kotlin metadata" ×59 (Kotlin 2.4 > th R8 i AGP 8.13: metadata o those classes isn't rewritten ➡ only kotlin-reflect wd care, we don't use it) · ❓ 🦠: b4 "ship", install th stable APK once + open Today · Read · 🎧 (30 s) — o say "no R8" ➡ 1 line back ❓

### D-112 @1224 · ♿ a11y = an audit tst th walks th real app + a baseline o known findings, not a checklist · Proposed (crew default ❓ · #693)
- **ctx**: #679 fixed 10 a11y spots found by reading code · nobody cd say wh was left · no fon 4 TalkBack runs · Accessibility Test Framework = a new dep i a locked graph + it can't see Compose-only facts (heading · merged names)
- **dc**: `A11yAuditTest` (Robolectric, real `MainActivity`, 20 screens, 1× + font scale 200 %) reports per screen: `name` (tappable says nothing) · `target` (a small target's 48 dp box runs into th nxt target's) · `heading` (≥ 1) · `contrast` (fr th rendered pixels: 4.5, o 3.0 fr 18 sp / 14 sp bold = Android's own rule) · `clip` / `dots@200%` · ratchet: new finding = red · known ones live i `src/test/resources/a11y_baseline.txt` w a reason each · helpers i `ui/ds/A11y.kt`: `asHeading()` · `minRow()` · `CompactScale` (compact labels follow th font up 2 130 %, then stop) · `NavLabel`
- **y**: a walk finds wh a reader o th code doesn't (0 headings on evy screen · th Marx head btn hd no name · settings rows 32 dp) + stops th nxt UI change fr bringing them back
- **alt**: ATF / Espresso `AccessibilityChecks` (rejected: dep + View-based) · "box < 48 dp = finding" (rejected: flags Material's own 40 dp icon btn, Compose widens th hit area) · no baseline, fix all (rejected: 5 r by design, 1 is D-108's open ❓)
- **ck**: `A11yAuditTest` prints "♿ a11y audit: 6 findings (0 new)" · 🐛 CI 1676 red on its 1st run: th runner saw 1 finding th dev box didn't (page 2's running head, cut at 200 %) — th pager pre-composes th nxt page only when a frame hs idle time ➡ th audit sees wh happens 2 b composed · fix: head gets "…" + th walk turns 2 page 2 itself (`turnPage`) · rule: a walk must visit a screen, nvr rely on wh sits off-screen · ⚠️ not covered: real TalkBack speech + focus order (🦠🧪 i todo) · screens not walked yet (chat · Hooked · dialogs · playing 🎧 bar = 🔵) · CompactScale = a cap on purpose: nav + action labels + week letters stop at 130 % ❓ 🦠 ok

### D-111 @1224 · 🕰️ 1 clock (`logic/Now`) · UI tsts run on a pinned plain Tuesday noon · Proposed (crew default ❓ · #693)
- **ctx**: "flaky" reader tsts (CI 1145 · 1163 · 1171 · 1220 · local 2/2 red @1224 00:26) = not flaky: th app asks th wall clock i 24 places · on a feast (🎄 1224-1226: gift-plan dialog) o at night (00-04 h: 🦉 badge dialog) a 2nd window opened + ate th tst's taps ➡ evy push til @1226 + evy night push wd hv been red
- **dc**: `object Now { var clock: Clock? }` · evy `LocalDate/LocalTime/LocalDateTime.now()` i main ➡ `Now.date()/time()/dateTime()` · tsts: `ShotsApp.onCreate` sets `Now.clock = PLAIN_DAY` (Tue 2026-11-10 12:00, no feast, no night) · `ClockGuardTest.mainAsksOnlyNow` = ratchet at 0 direct `.now(` i main
- **y**: a tst th depends on today's date is a time bomb · 1 seam = feasts + night + streak rollover become testable on purpose (`xmasGiftOpensOnlyOnTheFeast`)
- **alt**: dismiss dialogs i evy tst (rejected: th nxt date-driven surprise breaks them again) · inject a Clock through evy constructor (rejected: 24 call sites, composables + workers hv no ctor we own) · Robolectric `SystemClock` (rejected: `java.time.*.now()` reads th JVM clock, not Android's)
- **ck**: `ClockGuardTest` (5) · CI 1671 + 1674 ✅ · `modeFlipsBeforeStored` runs on CI again (1674: STARTED, was SKIPPED evy run — its staging wait nvr idled th main looper)

### D-110 @1223 · 🌍 A few new UI strings = translated by hand i `data/i18n/hand_ui.json`, no model run · Proposed (crew default ❓ · #679)
- **ctx**: #679 added 13 strings (a11y labels · txt fixes) · th LLM route = GPU queue + `2m q` 4 13 words · 5 were pure EN rewordings ("Found a circle" ➡ "Start a circle") whose translations alr existed
- **dc**: `hand_ui.json` = `{lang: {EN: translation}}` + `=` `{new EN: old EN}` (keep th old key's translation) · `translate.py load_cache` merges it over th cache, rows = `hand` ➡ nvr re-asked · `--export-only` writes th assets
- **y**: a label like "Play" needs no model · a rewording must not cost 11 re-translations · stays reviewable i 1 file
- **alt**: append rows 2 `<lang>.jsonl` by hand (rejected: 11 files, `src` hash 2 fake) · run th model (rejected: queue 4 13 words)
- **ck**: `test_bin.py test_hand_ui_wins_and_renames_keep_the_old_translation` · `bin/check_langs.py` ✔️

### D-109 @1223 · 💥 A failed background write is logged, never a dead app · broken settings file ➡ fresh one · Proposed (crew default ❓ · #679 crash audit)
- **ctx**: audit: `viewModelScope` / app scope / widget scope hd no exception handler ➡ 1 failed Room / DataStore write (disk full) i `launch` = process dead mid page turn · a corrupt `settings` DataStore = crash on evy start, only fix = clear app data
- **dc**: `bgGuard` (CoroutineExceptionHandler, logs) on evy app-owned scope (`AppVm.scope` · `MarxApp.scope` · widget) · `preferencesDataStore(corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() })` · `Matrix.timeline` = null on failure (≠ empty list) ➡ th UI keeps wh it shows
- **y**: a reading app must nvr die on a write it can retry · a fresh settings file loses lang + streak prefs + Matrix login, but th app opens (read log + notes = Room, untouched)
- **alt**: try/catch per call site (rejected: ~60 launches, th nxt one forgets) · corrupt file ➡ crash + "clear data" (rejected: same loss, by hand)
- **ck**: `CrashPathsTest` (2) · `MatrixTest` (timeline null) · ❓ 🦠: settings reset on corruption ok ⬄ rather keep th file + show an error ❓

### D-108 @1223 · 🌅 Today hero: black scrim per gradient stop so white txt reaches 3 : 1 evywhere · Proposed (crew default ❓ · #679 a11y)
- **ctx**: hero = white txt on a 3-stop gradient + 1 flat 15 % scrim · measured: light bottom stops = 1.4–1.7 : 1 on 🐣 Easter · 🇫🇷 Bastille · ☮️ · 🧒 · ☀️ longest day (week row + milestone bar unreadable) · evy-day morning / day / evening = 3.0
- **dc**: `heroScrim(stops)` = per stop th least alpha ≥ 15 % th reaches `HERO_CONTRAST = 3.0` ➡ drawn as a 2nd vertical gradient · dark stops (night · Xmas · most feasts) = unchanged
- **y**: fixes th unreadable days wo touching th look 🦠 picked (D-036 = A) on normal days (scrim 15 ➡ 16–19 %)
- **alt**: 4.5 : 1 (AA small txt) = evy morning / day / evening bottom ~35 % darker (rejected 4 now: changes th daily look ➡ 🦠's call) · dark txt on light feasts (rejected: 2 txt colours i 1 card) · re-pick 6 feast palettes (rejected: th egg art matches them)
- **ck**: `HeroContrastTest` (all 30 feasts + 4 day times ≥ 3.0 · dark stops keep 15 %) · shots `-Pshots` `04_egg_today_ostern.png` · `05_egg_today_bastille.png` · ❓ 🦠: 3.0 ok ⬄ 4.5 (darker daily) ❓

### D-107 @1212 · 🎧 Leseplan audio = th 1 book player (bar · lock screen · ⏩ · 🌙), stops aftr th day's last ¶ · Accepted (🦠 via M8 #618: "leseplan: play audio shd use the 1 player. Same ctrls as the audio book one")
- **ctx**: 🦠 @1205 wanted "a diff audio xp, no lower bar" 4 th plan ➡ own `PlanVoice` (MediaPlayer, per screen) · fon tst 1212: 2 independent players, no ctrls 4 th plan
- **dc**: `AppVm.playPlan` = `BookPlayer.play(clips, follow = false)` ➡ same bar + notif + ⏩ + 🌙 · end o th day = stop (no nxt chapter) · header 🔊 again = stop · ¶ "Vorlesen" = play fr there · PlanVoice gone
- **y**: 1 player = 1 set o ctrls, nvr 2 voices · reverses th @1205 "no bar" choice by 🦠's newer word
- **alt**: keep PlanVoice + add its own bar (rejected: 2 bars, 2 notifs)
- **ck**: `BookUiTest.tapRule` (planVoiced) · 🦠🧪 Leseplan 🔊 ➡ bottom bar + lock screen show · ends aftr th day

### D-106 @1211 · ⬇️ In-app update download = appkit 0.4.1 (retry + resume + Retry btn + MB/ETA) · Accepted (🦠 via M8 #597 add-on: "pull kit 0.4.1 … wire Retry + progress/ETA")
- **ctx**: 🦠's fons: in-app update DL failed (cali + omm) · old kit = 1 plain GET, no retry · cut file = sha fail · 404 when th server dropped th old apk ➡ dialog jumped 2 "Open web page"
- **dc**: UpdateDialog draws `Update.load` (kit process scope, not th screen's) · Install = `Update.start` · Running = bar + "12 / 33 MB · ~40 s left" · Failed OFFLINE / SERVER / CHECKSUM / SPACE = th y + **Retry** (resumes) · GONE / NO_APK / install-session error = web page · Later mid-DL = `Update.stop()` (part kept) · Ready ➡ install wo a tap
- **y**: kit = th fix (appkit D-009) · omm keeps only its skin · txts = omm `tr()` (13 langs), not th kit's DE/EN `failText`
- **alt**: kit's `progressText`/`failText` (rejected: DE/EN only)
- **ck**: `UpdateStepTest` 4 (Retry vs web) · kit `DownloadTest` · 🦠🧪 nxt DEV update on th fon: bar + ETA · flight mode mid-DL ➡ "Connection lost" + Retry ➡ resumes

### D-105 @1211 · 🙈 Block = Matrix ignore list, hides a person i Stammtisch + Lesesaal (not i Kreise) · Proposed (D-100 ❓6, rec "build now" · #596 M8 "Matrix chat 2 done")
- **ctx**: public chat 4 strangers (D-100) · report (D-088) = admins act · usr had no "I act" btn
- **dc**: hold a stranger's msg / comment ➡ th report dialog also offers "🙈 Hide everything from X" ➡ user id added 2 account data `m.ignored_user_list` (synced 2 Element + oth devices) ➡ app filters them out · ⚙️ Mine "🙈 N people hidden · Show again" = clear all · Kreise unfiltered (friends by code, shared days count evy member)
- **y**: Matrix-native = 0 server work · user id, not name (names r spoofable, D-077) · read list b4 write (no blind PUT ➡ offline = refuse, else th synced list gets wiped)
- **alt**: own local-only list (rejected: lost on reinstall, not synced) · per-person unhide list (rejected: a handful o hides, 1 btn enough) · also i Kreise (rejected: friends; leave th Kreis instead)
- **ck**: `MatrixTest.ignoreListReadsAndWritesAccountData` · `StammtischTest.holdStrangerCanHideThem` + `hideFailureSaysSo` · `CommentReportTest.holdStrangerCanHideThem` · 🦠🧪 buddy bot's Lesesaal reply ➡ hold ➡ hide ➡ gone

### D-104 @1211 · 🇬🇧 EN audiobook = 2nd book pack, picked by UI lang · Accepted (🦠 @1210 via M8 #568: "is voice finished? then we can add English lang pack to omm")
- **ctx**: D-098 = DE + EN th dflt voice · EN render done (omm-en-d, 1981/1981, 🦠's voice pick) · app + pack were DE-hardcoded
- **dc**: UI lang DE ➡ `voice/book/de/` · EN ➡ `voice/book/en/` · oth langs ➡ wish mail (as b4) · 1 `AudioBook` per lang (`files/book/<lang>/`) · lang flip = player stops + oth manifest loads · stale guard = sha12 o th `en` ¶ · flagged takes = gaps (110 EN: 35 headings + 75 ¶, garbled tables / noise) same rule as DE
- **y**: same ids as DE ➡ page sync, bar, plan voice all reuse · UI lang = wh th reader shows (EN fallback 4 oth langs is text only, no voice pick asked)
- **alt**: ⚙️ book-lang picker (rejected: 1 more setting, nobody asked) · EN 4 all non-DE langs (rejected: oth-lang readers keep th wish path, D-097)
- **ck**: `curl scagent.de/oh-my-marx/voice/book/en/manifest.json` = lang en · 31 chapters · BookUiTest `english_ownBook_asks` (EN manifest present ➡ chip ➡ ask "in English") · `english_noChipWithGermanPackOnly` · ⚠️ lang flip ➡ player stop + oth manifest = no tst (Robolectric lang-flip race, see BookUiTest.tapRule) ➡ 🦠🧪 box covers it
- ✔️ 🦠 @1211 (via M8): "auto-pick ok" ➡ book by UI lang, no ⚙️ picker

### D-103 @1206 · 🛠️ v1.0.0 = done ➡ maintenance mode: change only on feedback · Accepted (🦠 @1206 via M8 #544: "get it off my back · app = good enough = done · prototype-MVP-usable · only change once i a while on feedback")
- **ctx**: v1 gates (v1_checks ①) passed on 🦠's fon @1205-06 · open: v1.1 picks (avatars · EN voice · leveling A/B) · "Ware" re-render · DE quote pack upload · public chat (waits ops #532)
- **dc**: ship 1.0.0 fr th DEV line w all current dflts · no roadmap aftr · 🐛 ➡ 🔵 ➡ patch · 💡 ➡ 💭, pulled up only on repeated asks o 🦠 · frozen list + patch path ➡ [maintenance.md](maintenance.md) · public chat = 1.1 once ops #532 lands (`PUB_ON = true`) · 🦠 v1_checks boxes = optional
- **y**: 🦠's attention = th bottleneck · app is usable · more polish wo usrs = guessing
- **alt**: finish v1.1 picks 1st (rejected: days o GPU + 🦠 picks, no usr asked)
- **ck**: `git tag` = v1.0.0 · https://scagent.de/oh-my-marx/version.json = 1.0.0 · todo `## 🔵` = bugs/infra + th DE quote pack gate (M8 kept it 🔵)

### D-102 @1205 · Obtainium dropped, in-app updater only · Accepted (🦠 @1205: "direct in-app uploader suffices and simplifies")
- **ctx**: #327 had 🦠 order "APK + in-app update 1st, Obtainium 2nd"; Obtainium needed a regex link (`oblink`), a 1st-KiB guard in `deploy`, `Via.OBTAINIUM` + "Update in Obtainium" button/notif, and page + README sections
- **dc**: download pages (stable + 🧪 DEV tab) + README = APK + in-app update only · kit `Via` = SELF/STORE (kit D-007): an Obtainium-installed app updates itself like a hand install · `oblink`, deploy guard, Obtainium UI strings removed · stays: 1st-entry APK stamp (harmless, comment reworded) · old Changelog entries = history, untouched
- **y**: 1 update path = less to test + explain
- **alt**: keep Obtainium quiet as "also works" (rejected: still tested + explained)
- **ck**: `python3 -m unittest bin.test_bin` (page has no "Obtainium") · `UpdateWorkerTest.anyOtherInstallerUpdatesItself` · `grep -rni obtainium bin README.md android/app/src/main/java` = Changelog history only

### D-101 @1205 · 🎧 Audiobook v1 = 24 kbps · tone B · our own voice only, no Android TTS anywhere · Accepted (🦠 @1205 fon notes)
- **ctx**: 🦠 listened on th fon: 12 k muffled · 16 k noisy · 24 k clear · 32 k no diff · bass A boomy · B sweet spot · C tinny · system TTS (quotes · Andacht · ¶ "Vorlesen") sounds inferior next 2 th book voice
- **dc**: 1 bitrate = 24 kbps opus (no picker: "dc 4 them") · tone B (`-e lite`) · system TTS removed: 🔊 only where an AI clip exists, ¶ "Vorlesen" plays th book voice fr that ¶
- **y**: wavs r kept at 48 kHz ➡ any bitrate = re-encode, no GPU · 24 k ≈ 285 MB whole book (measured on 120 clips), but DL = per chapter (~9 MB avg) ➡ size is not th wall it looks · 2 options (24 + 12) = a choice most users can't judge
- **alt**: 16 k (195 MB, still noisy) · 24 + 12 picker (🦠 ok'd as fallback, kept 4 if users complain) · keep TTS as fallback (❌ 🦠 "no Android TTS ANYwhere")
- **cost**: no 🔊 4 langs wo an AI pack (EN until 1.1) · voice personas (holy · Lesesaal … = TTS layers, D-0xx) gone
- **ck**: `bin/book_pack.py -k 24 -e lite` · `grep -r TextToSpeech android/app/src/main` = 0

### D-100 @1205 · 💬 One public chat room every app user can read and write; the private circles stay as an extra · 💬 Open (🦠 @1205 via M8 #515: "public chat = any user ⬄ any user 1st")
- **Ctx:** v1 has few users ➡ a chat open to all = discovery + ppl meet + feedback channel (nobody used mail / git issues) · overturns D-092 ❓3 (v1 = friends) + moves D-073's gate · Kreis UI alr = a chat (timeline · Amen · report · grey id) ➡ public room = same screen on 1 fixed alias.
- **Options:** A 1 room all langs (rec) · B 1 per lang · C per chapter (= Lesesaal comments, exist) · 8 ❓ (shape · name · feedback · signup gate · mod · block · notif · Datenschutz/Impressum) ➡ [chat_public.md](chat_public.md)
- **Rec:** A "Stammtisch" · gate b4 live = report ✔️ + mod bot (Draupnir, #528) + MON + block + Datenschutz page · per-install token = v1.1 o 1st spam wave · no captcha (reCAPTCHA = Google)
- **🦠 @1205 (M8 #524):** mod = a bot, no human mods now ("inform me when ppl actually write") ➡ ❓5 = [chat_mod.md](chat_mod.md): rules ➡ reports ➡ local M (shadow 1st) ➡ 🦠 ntfy pings + digest · own `bin/modbot.py` (rec), not Draupnir · 8 ❓ incl. name
- **🦠 @1205 (M8 #528) picks:** Draupnir = try (ops runs it on continuwuity, overrides th own-bot rec) · **libertarian start**: new usrs post freely, no new-usr / M rules ➡ MON (signals ➡ 🦠 ntfy) detects trouble ➡ tighten ladder 1 step at a ti · rate limit = yes (app throttle + Draupnir flood N 15 / min · Caddy rate_limit = ops' call) ➡ [chat_mod.md](chat_mod.md) · left ❓: name · pings · reports
- **🦠 @1205 direct:** "sure go ahead w bot · also add the public matrix room" ➡ recs taken 4 ❓1-3 + 7 · app built: `#omm-stammtisch` (`Matrix.STAMMTISCH`), app only joins (a usr-made room = that usr = its admin) ➡ ops creates it · DE "Stammtisch" / EN "Common room" · house rules box · hold = report (D-088 reason "Stammtisch") / own = delete · 1 msg / 5 s + ≤ 500 chars · no Amen, no notif · 🛡️ squat guard: joined room counts only if its `m.room.create` sender = `@ommadmin` (else leave + "closed") · **DEV only** (`PUB_ON = IS_DEV`) til room + Draupnir live + 🦠 on block / Datenschutz · open: block (❓6) · Datenschutz/Impressum (❓8) · chat_mod 3 ❓
- **🦠 @1205 (M8):** bot name = **Genosse Bot** ✔️ · room goes public once Draupnir + MON alerts r live (ops #532 flips it) ➡ then `PUB_ON = true` (stable) · ❓6 block + ❓8 Datenschutz/Impressum ➡ M8's brief 4 🦠 · open still: chat_mod pings + reports
- **Ck (aftr dc):** `StammtischTest` 6 (rules · grey id · report / delete · cool-down 5 s · closed · empty) + `MatrixTest.roomCreatorIsTheCreateEventsSender` · 2 fons, no shared code: both see + write th room · 16 msgs / min ➡ Draupnir redacts th 16th · 1st msg o a new usr = ntfy on 🦠's fon · blocked usr's msgs gone 4 me only · Datenschutz linked fr ⓘ

### D-099 @1203 · 👥 Reading circles: private (invite code) AND open (any app user can find + join) · 💬 Open (🦠 @1203, M8 #481 scrap_1203b: "are all the LK private and only work with invite? Or can they b open so any user of app can join? I WD like both.")
- **Ctx:** today evy Lesekreis = private: Matrix room `#omm-kreis-<code>`, join = 6-char code (Einladen) · th OPEN layer alr exists = chapter rooms `#omm-kap-N` ("👥 auch im Lesesaal", any app usr reads + writes) · v1 audience = friends (D-073 gate · D-092 ❓ 3) · no per-install signup token yet (D-092 ❓ 2) ➡ anyone w th APK can sign up.
- **Options:**
  - **A** keep private only + point "open" at th Lesesaal (0 code) · 👎 no "find a group 2 read with"
  - **B** "🌍 Offen" switch at Gründen ➡ room joinable by all + listed i a new "Offene Lesekreise" list (Matrix public room directory, server-side search by `omm-kreis-` prefix) · private = as now · ~1 sesh app + ops: directory on, rate limit · 👎 strangers ➡ spam + moderation (report flow D-088 covers msgs, not rooms: owner kick/ban needed) · 👍 = wh 🦠 asked
  - **C** B but only aftr th per-install token (D-092 ❓ 2) + owner kick ➡ v1.1, not v1
- **Rec:** **C** = build B right aftr v1 · v1 keeps private + Lesesaal (open per chapter today) · y: open rooms = th 1st place strangers meet ➡ D-073 says report + moderation gate any wider sharing · owner kick + token r small, but not today's done line
- **🦠 @1204 (M8 goon):** "still need to try chat with friend. and add public chats" ➡ A ❌ (he wants open circles) · B now ⬄ C aftr v1 = still ❓
- **Open:** B now / C ❓ · open circle = owner can kick/ban (rec yes) ❓ · list sorted by members o by last activity (rec activity) ❓
- **Ck (aftr dc):** 2nd fon: ⚙️ Kreis ➡ "Offene Lesekreise" shows th open one ➡ join wo code · private one nvr listed · kicked usr can't rejoin

### D-098 @1130 · 🎙️ 1 voice (scholar-lite) 4 evy lang, no 2nd (female) voice · DE + EN = th default voice, any oth lang = a DL lang pack · Accepted (🦠 @1130 15:0x, M8 #455: "not worth 2 avatars × 12 languages, overkill")
- **Ctx:** audio rendered 2 voices (scholar-lite ✔️ DE v1 · erzaehlerin-fein on hold since #449) · 2 × 12 langs = 24 renders (~75 min GPU each) + 2× th QA by ear · D-096 alr = 1 voice 4 th audiobook.
- **Dc:** 1 avatar = scholar-lite (voxr) · erzaehlerin-fein dropped (72 wavs stay i audio's out/, no re-queue) · DE + EN = th 2 default packs (rendered + hosted by us) · oth langs = same voice, own DL pack (D-085 flow: 1st 🔊 ➡ "laden?") · lang wo a pack = phone voice (🔊-hide item = still open).
- **Y:** 1 voice = 1 brand ("Marx spricht") + half th GPU + half th ear-QA · DE = Marx's own txt · EN = most readers.
- **Alt:** ❌ 2 voices (👩 + 🧔) = choice nobody asked 4, 2× cost · ❌ phone voice only = 🦠's eval @1127: AI voice "way better".
- **Dc @1130 (M8 #465):** DE + EN packs = **DL, not bundled** i th APK · y: **DE 33 MB · EN 28 MB** quote packs vs release APK **22.6 MB** ➡ bundling 1 = APK ×2.5, breaks th ~30 MB limit + D-097's "slim APK" · DL = 1 tap (ask at 1st ▶)
- **v1 scope @1130 (🦠, M8 #465: "if we take longer it is what it is. if voice doesn't work we can dc drop it. but lez try getting that."):** v1 = Matrix + voice (quote packs + audiobook) · **no fallback cut** to "Matrix only" for th Th target · late = ok · voice fails ➡ 🦠 dc's drop then, not b4
- **Ck:** audio todo shows 0 female renders queued · app ⚙️ shows 1 voice name · DE + EN packs live b4 v1 · oth lang 🔊 ➡ "laden?" o phone voice, nvr a 2nd voice.

### D-097 @1129 · 📦 DE audiobook = opt-in download, 1 file per chapter, oth langs only on request · Accepted @1130 = b + manifest, asked at 1st ▶ (🦠 @1130 15:0x, M8 #455: "yes do the audio dl w manifest and ask at first play. and depending how big voicepack goes we can consider adding 1 or 2 for english or german") · was 💬 (🦠 @1129 22:5x, M8 #450: "Lez do German language pack … DL only if user wants to use it so read-only users get slim app … user who wishes for specific language cd request it! I'll note on web and in app. Only if demand we wd do it for other languages")
- **Ctx:** 🅱️ picked (D-096) · book = 24.6 h · 138 MB @12 k (193 @16 k) · 31 chapters, median 2 MB, Kap 13 24 MB · quote packs (D-085) = 1 zip/lang + manifest, app ckd sha256 + sha12 · jobs ✔️ (`bin/book_jobs.py`, ids `b:<verse id>`).
- **Opt-in (fixed by 🦠):** APK ships 0 audio · nothing loads by itself · 1 entry: "🎧 Hörbuch laden (Deutsch · 138 MB)" ➡ only then.
- **Options (unit):** a) 1 zip (138 MB) · b) **1 zip per chapter (rec)** + "alle laden" = queue all 31 · c) stream only, no files.
  - 👍 b: 1st chapter plays aftr ~2 MB · a cut = re-load 1 chapter, not 138 MB · fix 1 chapter = 1 upload · per-chapter delete (storage) · same zip + index fmt as D-085 (`b:` ids) ➡ VoicePack code reused · 👎 31 files + 1 manifest 2 keep i sync (sha256 per entry)
  - a: simplest code, 👎 all-or-nothing on a flaky fon link · c: 👎 no offline (bed · train = th use case) + traffic per listen
- **Rec DL mechanism:** `voice/book/de/manifest.json` (per chapter: file · bytes · sha256 · items · sec) ➡ WorkManager job per chapter (Wi-Fi only dflt, ⚙️ "auch mobil" opt) ➡ sha256 ck ➡ unzip i `files/book/de/<kap>/` · progress + free-space ck b4 start · resume = skip chapters alr ✔️ · "Hörbuch löschen" frees all · reading never waits on it.
- **Request ur language (🦠's note in app + web):** reader / ⚙️ row in a non-DE lang ➡ "🎧 Hörbuch gibt es bisher nur auf Deutsch · auf <Sprache> wünschen" ➡ **v1 = existing feedback mail** (omm@scagent.de, subject prefilled "Hörbuch-Wunsch: <lang>", 0 server code) + web page line ➡ GH issue form `audiobook.yml` (labels ready) · v2 if mail piles up = anonymous count on omm-api (`POST /wish {lang}`, no id) ❓
- **Dc @1130:** **b** = 1 zip per chapter + `manifest.json` · **ask at 1st ▶** = no separate "laden" row needed: 1st 🎧 tap ➡ dialog "Hörbuch laden? Deutsch · <MB from manifest> · einmalig" [Laden] [Später] (same pattern as th quote pack dialog, D-085) · ⚙️ Mine keeps "Hörbuch löschen" · "yes do" = th rec bundle ➡ `voice/book/` public URL ok (static zips · AI-labelled · no PII) · Wi-Fi-only dflt + request path v1 mail = recs adopted, 🦠 can still flip either
- **Built @1203 (M8 #472, plain player 1st):** `bin/book_pack.py` = 31 chapter zips + `manifest.json` (138 MB @12 k, 24.7 h, `order` = book order) · app: `data/AudioBook.kt` (install = shared `installZip` w VoicePacks) · `playback/BookService` = Media3 ExoPlayer + MediaSessionService (lock screen · BT · unplug = pause) · reader 🎧 chip (only if a manifest exists, Android 10+) ➡ `bookTap`: non-DE = wish mail · loaded = play fr th page's 1st ¶ · else ask ➡ load ALL, this chapter 1st ➡ plays when it lands · page follows th voice i 📖 · ⚙️ Mine row = n/31 · MB · Rest laden · Löschen · release APK 22.6 ➡ 25.3 MB (Media3)
  - **deviations fr th rec above (y):** DL = app-scope coroutine, not WorkManager (plain 1st; killed mid-way ➡ nxt tap resumes at th 1st missing chapter) · no Wi-Fi-only gate: th dialog says "am besten im WLAN" + shows MB = user's call per tap · gaps (25 flagged takes) = skipped, no phone-TTS fill · 📜 scroll mode doesn't follow th voice yet · all ➡ Fable UX pass / v1.1 if 🦠 wants
    - ✔️ 🦠 @1203 (M8 #481, scrap_1203b): "cant it just ASK? … remember prefs" ➡ no hard gate · metered network ➡ `BookMobileDialog` "Über mobile Daten? N MB" + "Nicht mehr fragen" ➡ pref `bookMobile` · ⚙️ Mine switch "Auch über mobile Daten laden" flips it back · same door 4 1st ▶ + "Rest laden"
    - ✔️ 🦠 @1203 "no gaps" ➡ `book_pack -b` = best take 4 th 25 flagged · uploaded 139 MB, 0 left out
    - ✔️ 🦠 @1203 "scroll mode shd follow audio" ➡ `ScrollBook(follow)` scrolls th read ¶ 2 th top once it's off screen
  - footnote-only ¶ (`[256]`, 5 of them) = no job, nothing 2 say (audio #473)
  - **UX r1 @1204 (M8 #490, ahead o 🦠's fon notes · order: "rec option, dflt unchanged"):** bar ⏩ speed 1× ➡ 1.25 ➡ 1.5 ➡ 0.8 (pref `bookSpeed`, dflt 1×) + 🌙 sleep 15/30/60 ➡ off · y these 2: th standard audiobook pair, additive, dflt = plays as b4 · 🌙 timer runs i `BookService` (Media3 custom cmd), not th app: swipe th app away while playing ➡ VM gone, timer still pauses · any pause ends th timer (nxt ▶ = no surprise stop) · alt: timer i BookPlayer ❌ (dies w th VM) · ¶ tint (fable brief § 3 rec) = built **DEV only** (`BOOK_TINT = IS_DEV`) = 🦠 sees it on DEV, stable unchanged til he picks · WorkManager DL = still held (playing = FGS keeps th process + th DL alive · killed ➡ nxt tap resumes)
    - Ck: `BookUiTest.speedAndSleepCycles` + `bar_speedAndSleepButtons` · timer + lock screen = 🦠🧪 fon (Robolectric can't run a MediaSessionService ⬄ controller pair)
  - **Ck @1203:** no audio i `assets/` (only DL'd to files/) · "Später" writes 0 opus (`BookUiTest`) · `./gradlew :app:assembleRelease` on tow = 25 291 075 B (last stable 22.6 MB ➡ +2.7 MB, mostly Media3, < 30 MB) · upload aftr VPS hold = todo 🏔️ 🎧 · sha mismatch + resume = `AudioBookTest` · fon recipe = todo 🏔️ 🎧 `🦠🧪` box (Kap 1 ▶ ➡ "laden?" ➡ plays · lock screen · page follows · ✕)
- **Open:** bitrate 12 k (138 MB) ⬄ 16 k (193 MB) ❓ (ear page) · extra EN/DE packs "depending how big" ➡ [D-098](#d-098) ❓ · flagged 25 = gap (now) ⬄ `book_pack -b` keep best take ❓
- **Ck:** fresh install = 0 audio bytes (APK grows only by th player code, see Ck @1203) · "laden" ➡ Kap 1 plays ≤ 1 min on Wi-Fi · kill mid-DL ➡ nxt 🎧 tap / "Rest laden" resumes at th 1st missing chapter · sha mismatch ➡ chapter refused + retried · non-DE ➡ wish row present, no DL btn.

### D-096 @1129 · 🎧 Whole book in th AI voice (audiobook), not only quotes · Accepted = 🅱️ 1 voice, DE only (🦠 @1129 22:5x, M8 #450: "Lez do German language pack … Only if demand we wd do it for other languages") · ship options below = superseded by D-097 (opt-in DL per chapter; stream-only dropped: 🦠 wants a DL) (🦠 @1129 22:3x, M8 #448: "we are TTS only quotes!! This misses listening to the whole book, like audio book")
- **Ctx:** AI clips cover ~1500 quotes + Andachten (D-085/087) · evy oth verse = phone TTS · DE book = 1.48 M chars = 28.6 h audio (14.4 chars/s measured) · 220 MB Opus 16 k · 17.7 GPU h (voxr scholar-lite RTF 0.62) · 11 voxr langs ≈ 195 GPU h · scope + table ➡ [audiobook_1129.md](audiobook_1129.md).
- **Options (ship):** a) **stream per verse** (static .opus + manifest) + "⬇️ chapter offline" = cache pin (rec: 1st sound < 1 s, fix 1 verse = 1 file) · b) zip per chapter (Kap 13 = 39 MB b4 ▶) · c) 1 zip per lang (220 MB b4 ▶).
- **Options (order):** pilot DE Kap 1 (1.2 GPU h) ➡ 🦠 ear ➡ DE whole ➡ EN ➡ rest on demand (rec) · o all langs at once (~25 nights on a shared line).
- **Rec:** a + pilot 1st · app = Media3 + MediaSessionService (bg · lock screen) + ▶▶ "Kapitel hören" · txt lexicon b4 render (873 abbrevs · 268 money · 57 formulas i DE).
- **🦠 @1129 22:4x (#448 add-on):** "we can't have 12 languages with 2 voices for the whole book … either drop all audio fr omm. its a reading app! Or add 1 lang voice (& DL lang pack) > then wed need the whole book" ➡ options narrowed: **A** drop audio (0 GPU, quote packs shelved) · **B** 1 voice DE whole book (165 MB @12k, 18 GPU h, DE quote clips kept + bundled) · **C** DE + EN (333 MB, 39 GPU h) · rec **B @12 kbps**, pilot Kap 1 1st · table ➡ audiobook_1129.md § ⚖️.
- **Open:** 7 ❓ i audiobook_1129.md § ❓ (A/B/C · bitrate by ear · voice · newly public dir · ship · gap rule · pilot timing).
- **Ck:** aftr dc ➡ pilot Kap 1 plays on fon (stream, lock screen, page follows) · whisper ck flags < 2 % · `voice/book/` manifest sha = files.

### D-095 @1129 · 🎉 DEV app gets its own "Holiday preview" switch (dflt off) ➡ off = looks like th normal app, bar th blue icon · Accepted (🦠 @1129 20:4x, M8 #438: "dev build cdnt deact the dev-view of holiday specials. i want to toggle them off in preferences so app looks just like normal app (except for blue icon)")
- **Ctx:** th 🪝 workbench on Today (🎉 holiday cycle · 🌅 time o day · moments) showed w Testmodus OR DEV "Unlock everything" (qa_1120) · th 🎉 chip cycles 30 feasts ➡ back 2 real only aftr th 31st tap · Testmodus off left th preview i place (in-memory `feastPreview`, until app restart).
- **Dc:** DEV-only ⚙️ row "🎉 Holiday preview (DEV)" (`devPreview`, dflt false) · `AppVm.previewOn` = Testmodus ‖ (DEV && devPreview) gates th workbench + feast + time preview (Today · top-bar head) · switch off drops both previews · "Unlock everything" = unlocks only (plans · badges · Hooked), no longer th workbench.
- **Y:** 1 switch = 1 job · a stale preview can't outlive its switch · stable unchanged (Testmodus = its way in).
- **Alt:** a "reset" chip i th workbench (still on screen = not th normal app) · reuse "Unlock everything" (he may want unlocks w/o th feast look).
- **Ck:** `DevPreviewTest` (gate table + live: unlock on, preview off ➡ workbench gone, preview null, pref false; red w/o th gate) · ShotsTest zEgg flips th switch · 165 unit + lint + check_langs green · 🦠 👀 todo box.

### D-094 @1129 · 🔢 The book shows MEW's fractions as real fractions (2½, 13⅓), fixed at the split and carried into every file that keys on the German text · Proposed (crew @1129, #424; 🦠 ✔️ "tell omm about the 21/2 scan errors")
- **Ctx:** audio's voice rejects (#1128) found "21/2" = 2½ · "131/3" = 13⅓ · th MEW html writes `2<SUP>1</SUP>/<FONT>2</FONT>`, `split.py` stripped th tags ➡ 88 Verse + 35 footnotes (197 + 51 fractions) read like 21 halves · readers saw them, LLM translations copied them.
- **Dc:** `bin/frac.py fix_html` runs inside `split.clean` · ½ ⅓ ⅔ ¼ ¾ ⅛ ⅜ ⅝ ⅞ = 1 glyph, rest = `¹⁄₇` (super ⁄ sub; Literata lacks ⅕ ⅙ ⅐ ⅑ ⅒) · letter ratios (`m/v`) stay plain · 1-time `--migrate` moves th new DE txt into verses · v0 scores join · scores `quote_de` · tags `de_sha` · i18n `src` · i18n_full `src` sha, and swaps th same tokens inside translations (722 full-book + 69 quote rows) · font subset + U+2070-209F + U+2150-215F (+~2 KB per style).
- **Y:** fixing only th display (build.py) = a 2nd truth beside de.jsonl · fixing only de.jsonl = 1353 full-book rows + 165 quote rows go stale (sha ≠) ➡ fall back / re-translate on th GPU, scores + tags lose their join · lockstep = 0 stale, 0 GPU.
- **Alt:** "2 1/2" w a space (no font change, still reads like a date i some langs) · ⁄ fraction slash only (`21⁄2`, many fonts don't compose it ➡ still "21/2" on screen) · re-translate th 88 Verse (~1 GPU night, no gain: LLMs mostly wrote 2,5 / 2½ already).
- **Ck:** `python3 -m unittest bin/test_bin.py` `Fractions` (split.clean · data hs ≥ 200 glyphs · mutation: no fix_html = red) · asset item counts b4 ⬄ aft equal (verses 1867 · notes 1103 · full_* · i18n_*) · plans.json unchanged · 5,44 keeps score + quote + tags · Literata cmap covers evy glyph used · 86 o th 88 are i th app (23,163 + 23,253 = stat tables, not shown) · 🦠 👀 look = todo ✔️ line box · ⚠️ voice packs (audio's): th 86 changed Verse no longer match an old clip's sha ➡ phone voice til audio renders fr th new txt (no pack is live yet).

### D-093 @1127 · 😇 Public pages show 😇 instead of ☭; the app keeps ☭ inside · Accepted (🦠 @1127 23:1x, M8 #390: "omm moji: 😇 (the others are cool too)")
- **Ctx:** 🦠: "omm needs diff symbol as favicon emoji. i like hammer-sickle but its too political dangerous today to publicly put it there. its enough im pub a kapital app. dont need to show it so big on every page." · the favicon itself = app icon (Marx + halo PNG, no ☭) · ☭ sat in the download page's tab title, h1, OG title, share texts + footer, the `/k/` invite page, README h1.
- **Dc:** 1 var `EMO` i `bin/lib.sh` (dflt 😇) feeds the stable page · 😇 = the icon's halo = the "like the Bible" joke, 0 politics · favicon PNG unchanged · ☭ stays in the app (stamps, Amen, ✊ fx) + old release notes (history) + private KB tab.
- **Alt:** 📖 (neutral, but generic) · 🙏 (Amen mechanic; reads more "religious") · an SVG emoji favicon (con: loses the icon = brand recognition on the tab).
- **Open:** in-app share texts that leave the phone (invite · streak · promoted · share app = "Oh My Marx ☭") ➡ public once sent ❓ (still 🦠's word) · `/k/` page (title · line · btn, + favicon it lacked) + README h1 ➡ 😇 @1127 (#390) · a custom 😇-Marx mark (SVG) ➡ sketches 1st, no swap b4 🦠 sees them.
- **🦠 @1128 (#390):** ☭ rule = "some hammersickle is allright. just dont wanna expose it on not OMM stuff outside it too much. in app its fine to some extend" ➡ app ✔️ · public web ❌ · share texts = th grey zone (❓ 9 still open) · own mark: SVG sketches A/B/C ❌ ("look too much like god") ➡ keep th real b/w Marx photo + halo icon, polish it (🔵).
- **🦠 @1129 (#424, a_1129):** "share texts keep ☭ (not 😇) · in-app ☭ is ok" ➡ ❓ 9 closed: th 6 outbound txts stay "Oh My Marx ☭", 0 code · 😇 = public web pages only · icon polish = **v1** (closer crop, ring 5; "evaluated them already") ➡ launcher fg + page favicon swapped.
- **Ck:** preview = `priv/img/page_emoji_1127.png` (real `page()` rendered locally, 3 headers · recipe i `bin/lib.sh`) · aftr accept: CI green ➡ `bin/ship.sh -p` ➡ live page (tab · h1 · og:title) + `/k/` show 😇, no ☭ (`curl -s <web>/ <web>/k/ | grep -c ☭` = 0, bar release notes) · ✔️ @1127 23:30 (#390, CI 1240): `/k/` 0 · page 1 = v0.14.0 notes "☭ swirl on Amen" (history, stays).

### D-092 @1127 · 💬 Whatever Matrix shape ops picks, omm keeps its server and rooms; in-app chat for v1 = the reading circles as they are · 💬 Open (🦠 @1127 eve, v1 sesh ❓ 6 · 7, M8 #366)
- **Ctx:** 🦠 to ops (#364): "i dont use matrix yet … need infra so i can use it privately, host groups for others and host groups or mk chat possible in omm app!!" ➡ ops dc page (`../ops/dc_1127.md`, ops D-071): A 1 server · **B** 2 servers (rec) · D private on matrix.org. The app hard-codes `scagent.de` (`Matrix.HS` · `SERVER`) and the room aliases `#omm-kap-*` / `#omm-kreis-*`.
- **Dc (rec, open):** omm stays on `scagent.de` with the same aliases under every option (a move = new APK + every account, comment and circle lost again, like @1113) ➡ 0 app code for A, B or D · v1 chat = Lesekreis (group room, 6-char code) + chapter comments as built · per-install signup token fr omm-api (ops' 🩹, replaces the APK token) = after v1, before strangers (2nd half of the D-073 gate).
- **Alt:** v1 + push (UnifiedPush/ntfy; con: new dep + ops gateway) · v1 + DMs (con: new UI + E2E expectation) · token swap now (con: ~½ d app + ops server work, nothing gates friends).
- **🦠 @1129 (#424, a_1129):** ops shape = B ✔️ (ops D-071) · omm side: "wants to test the chat first" ➡ ❓ 5 6 7 wait 4 his chat tst (recipe [dc_1129.md](dc_1129.md) § 2), then 1 word each.
- **🦠 @1205 (M8 #515):** public chat 1st ➡ ❓3 (v1 = friends) overturned · ❓1 + 2 folded into D-100 ([chat_public.md](chat_public.md) ❓1 · ❓4) ➡ D-092 closes w D-100's dc (Superseded in part).
- **Ck:** 🦠's 1 word on ❓ 6 + 7 (v1_sesh_1127.md § 💬) ➡ Accepted o rewritten · D-077 / D-088 / D-076 hold under B (foreign ids already shown in full, reports land in omm's own admin room).

### D-091 @1126 · 🌐 CI checks on every push that each language has all app texts · Accepted (crew @1126, M8 #351)
- **Ctx:** D-087 + D-088 added 7 `tr()` strings ➡ 11 langs showed them i English on DEV · CI stayed green (am0/ci runs gradle + server/ only) · `check_langs` ran only i `bin/ship.sh` ➡ th stable ship wd hv been refused on th day.
- **Dc:** own `langs` job i `.forgejo/workflows/ci.yml` (runner `docker`, stdlib python): `bin/check_langs.py` + `bin/test_bin.py` (rsync tst skips wo rsync) · red ➡ `bin/translate.py --only ui` on tow ➡ commit.
- **Alt:** a gradle JVM tst th re-implements check_langs (con: 2 copies o 1 rule) · ask ops 4 an app.yml input (con: shared workflow, slower; can move there later).
- **Ck:** CI run 1184 ✅: `langs` job = check_langs ✔️ + 63 py OK (4 skipped: no rsync o GPU stub deps on th runner) · local same.

### D-090 @1126 · 🔊 Voice packs go live with one checked command, and the DEV app sees a new pack within 10 minutes · Accepted (crew @1126, M8 #351 · 1st upload = newly public ❓ 🦠)
- **Ctx:** 🦠 picks th voice @1127 ➡ audio renders ➡ pack must reach th fon i th same sesh. 2 gaps: nobody owned th upload (contract: "rsync by 🦠 o th release script") · th app stamps evy manifest try ➡ aftr today's 404 th DEV app wd look again only tomorrow (cached manifest: 1 w), `force` was nvr called.
- **Dc:** `bin/voice_up.py [PACKS]` = ck audio's out dir w th app's rules (manifest v + base · sha256 + bytes · zip = index.json + `<hex>.opus` only · ids q:/a: · 1 pack per lang · fresh % vs today's txt) · `-u` = rsync zips 1st, manifest last (an app nvr sees a manifest pointing at a missing zip) · dir missing = newly public ➡ 🛑 til `-y` · old zips stay (rm = data) · DEV build (`.dev` app id) rechecks th manifest evy 10 min (`VoicePacks(dev = true)`) · stable unchanged (1 d aftr a 404, 1 w aftr).
- **Alt:** audio uploads (con: their crew, our URL + our app rules) · `apptool` subcmd (con: voice = omm-only, kit = shared) · a "ck now" btn i ⚙️ (con: row is hidden til a pack exists, + UI).
- **Ck:** `bin/test_bin.py VoiceUp` 4 (good pack · sha256 + zip-slip · stale warn · 🛑 wo -y, then files there) · `VoicePackTest.devBuildRechecksEvery10Min` · audio's dry pack `packs_dry` = ✔️ (20 items, 100 % fresh).

### D-089 @1126 · 🔊 The AI-voice label is shown in the reader's language; the pack only supplies the voice's name · Accepted (crew @1126, M8 #351)
- **Ctx:** audio's `omm_pack.py` writes `label = "KI-Stimme · <persona>"` into evy pack, all 13 langs ➡ app showed it raw ➡ a French reader wd see German "🔊 KI-Stimme · marx-scholar" under th card + i th dialog + ⚙️ row.
- **Dc:** `VoicePacks.voiceName(label, persona)` = text aftr th last `·` (blank ➡ persona) · UI `aiVoice(name)` = th app's translated "🔊 AI voice" + " · " + name (string alr i all 11 i18n files) · used on th quote card, th Andacht header, th load dialog · ⚙️ row = name · MB (its header alr says AI voice).
- **Alt:** ask audio 4 1 label per lang (con: 13 strings i their pipeline, app alr hs th translation) · show th label raw (con: German i 12 langs).
- **Ck:** `VoicePackTest.voiceNameDropsThePacksGermanPrefix` (prefix cut · no `·` · blank ➡ persona · evy LLM lang hs a non-German "🔊 AI voice").

### D-088 @1126 · 🚩 Hold someone else's comment to report it to the scagent.de admins · Accepted (crew @1126, M8 #349 · wording = 🦠 👀)
- **Ctx:** D-073 gates "send scagent.de/omm beyond friends" on a minimal "Melden" on a comment. Comments had hold-own = delete only.
- **Dc:** hold a stranger's comment ➡ MarxDialog "🚩 Report this comment?" (Report · Cancel · outside tap / Esc = Cancel) ➡ `Matrix.report` = `POST /rooms/<room>/report/<event>` w a fixed reason (`omm app: … (chapter <kap>)`, ≤ 250 chars) ➡ continuwuity posts it in th admin room (ops reads it) · result line under th list ("Reported." / "didn't go through") · comment stays (admins decide) · 1 try, no retry · no free-txt reason (nothing new 2 moderate) · ⓘ dialog gets th "hold = report" line.
- **Alt:** free-txt reason (con: 1 more field, spam vector) · hide th reported comment locally (con: hides it 4 me only, users think it's gone) · report = auto-redact by server bot (con: ops work, abuse lever).
- **Ck:** MatrixTest `reportPostsReasonToTheEvent` (path · auth · 250 cut · 404 ➡ false) · CommentReportTest 3 (report · cancel + own = delete · failed line) · live: not run vs continuwuity (wd post a real report in th admin room) ➡ 1st real report = ops sees it 👤 · ops rate limit / captcha = still th 2nd half o th D-073 gate.

### D-087 @1126 · 🔊 Today's Andacht has its own listen button, played from the voice pack when it has that day · Accepted (crew @1126, M8 #349)
- **Ctx:** D-085 wired only the quote card (`q:<verse>`). The contract also renders `a:<plan>:<day>` (DE `PlanDay.ad` · EN `ae` · rest `Tr.a`), so packs would ship Andacht clips nobody can play.
- **Dc:** 🔊 icon in the 🕯️ Andacht header on Today ➡ `Speaker.say(ad, lang, persona, "a:<plan>:<idx>")` · same Speaker as th quote card + verses (tap again = stop) · AI label shows next to th header only while ITS clip plays (`Speaker.aiLabelFor(id)`, was 1 shared label ➡ quote card wd say "🔊 <voice>" while th Andacht plays) · no ask dialog here (quote card asks; ⚙️ Mine loads) · pinned old cut / missing translation = raw txt ≠ rendered ➡ sha guard ➡ phone voice.
- **Alt:** reuse th quote card's ask dialog (con: 2nd ask spot, 1×/week rule gets messy) · 1 "listen to all" btn (con: Today hs 3 txt kinds, verses alr hv 🔊).
- **Ck:** `AndachtVoiceTest` (plan started ➡ "Listen to devotional" on Today ➡ tap, no crash) · `VoicePackTest.idsMatchTheContract` (ids = contract examples, day 0-based) + `andachtClipFollowsItsText` (sha guard on an `a:` item) · ids built in 1 place (`VoicePacks.quoteId` / `andachtId`) · real clip = once a pack exists (👤 audio, todo 👀 🔊 box).

### D-086 @1126 · 🔒 Build and test tools use fixed versions of 6 libraries with known holes, so the lock file scans clean · Accepted (🦠 @1126 via M8 #346, "ops yes all 3")
- **Ctx:** ops' scan ([build_vulns.md](../ops/build_vulns.md)): 91 holes in 20 libraries of `android/app/gradle.lockfile`, 0 in the APK (`releaseRuntimeClasspath`). They run on the CI runner (host Docker socket) and on tow during builds. cali fixed the same set (cali D-068, 45 ➡ 0, same AGP 8.13.2 + Robolectric 4.16).
- **Dc:** cali's `pinned` map + `resolutionStrategy` copied into `app/build.gradle.kts` (guava 33.8.0 · bcprov 1.87 · protobuf 3.25.9 · netty 4.1.x ➡ 4.1.141) + omm's own `org.json` 20260719 (Robolectric's 20240303, GHSA-ghc9-756g-vrcv) · lock re-written over deps + tsts + lint + debug + release (`--write-locks` only rewrites what a task resolves) · a tool bump th brings fixed versions ➡ drop th line.
- **Alt:** `.trivyignore` / scanner allow-list (con: hides, doesn't fix) · wait 4 AGP/Robolectric bumps (con: months).
- **Ck:** osv-scanner 2.2.4 (am0/ci's pinned binary + sha256) on th new lock = "No issues found" (was 91) · 147 unit + lint + assembleRelease green @1126.

### D-085 @1126 · 🔊 The app can load an AI voice pack per language and plays the daily quotes with it; without one, the phone's voice reads as before · Accepted (crew @1126, M8 #345 ③ · contract = audio crew's)
- **Ctx:** v1 this w = audio (🦠 @1123). Audio crew's contract ([omm_contract.md](../audio/voice/omm_contract.md), voice D-028) fixes format + URLs: `scagent.de/oh-my-marx/voice/manifest.json` + 1 zip per persona·lang (index.json + opus), item ids `q:<verse>` / `a:<plan>:<day>`, sha12 stale guard. No real pack exists yet (🦠's persona pick).
- **Dc:** `data/VoicePack.kt` (manifest cached, refetch ≥ 7 d · sha256 ckd · unzip only `index.json` + `<hex>.opus`, no paths · swap in whole o not at all · lookup by id + sha12) · 🔊 on a quote card: pack offered + not loaded ➡ dialog "Load · N MB" / Later (1× per app run) ➡ plays th clip, else system TTS · "🔊 <label>" under th card while a clip plays (contract: AI speech labelled) · ⚙️ Mine: AI voice row (Load · MB · Delete · New version), hidden while no pack exists.
- **Y:** contract = done by audio, app side = th only missing piece · shipping it b4 th packs = 0 change 4 users (manifest 404 ➡ nothing shown) and th day a pack lands it works wo an app update.
- **Alt:** wait 4 real packs (con: then th app is th blocker) · packs i th APK (contract: never, 30-40 MB/lang).
- **Guards (critic @1126):** manifest TRY stamped ➡ 404 / offline = 1 GET per day, not per open · "Later" = 1 week per lang · download outside th lookup lock (🔊 nvr waits 4 it) · 1 download at a ti · Ogg-Opus = MediaPlayer on Android 10+ only ➡ Android 8-9: no offer, phone voice · UI tsts nvr hit scagent.de (ShotsApp fakes it).
- **Scope out (🔵):** Andacht 🔊 (`a:` ids: th app hs no Andacht 🔊 btn yet) · reader full txt stays system TTS (not i packs, contract).
- **Ck:** `VoicePackTest` 10 (+ 404 1×/day · Later = week · lookup ≠ blocked by a download) · was 7 (no manifest · install + play by id · stale txt · wrong sha256 keeps old · zip-slip · weekly recheck + update · garbage manifest · sha12 = python) · audio's real dry pack `marx-scholar_de.zip`: 20/20 item sha = app's raw `qd` · 147 unit + lint + check_langs green @1126.

### D-084 @1126 · 🧺 Every reader starts at level 1, "Commodity", instead of level 0 with no rank · Proposed (crew @1126, 🦠 scrap via M8 #345; name = 🦠's taste)
- **Ctx:** 🦠 scrap @1126: "start w lvl1. It shd also have a name." ⚙️ Mine showed **LEVEL 0 · "No rank yet"** until the 1st full Stempelkarte (D-061 row). LEVEL 0 + "no rank" = a new reader starts with nothing.
- **Dc:** shown level = full cards + 1 (`ui/Moments.kt` `level()` · `levelName()`) · level 1 = **🧺 Ware / Commodity**, Kapital's first word ("die einzelne Ware als seine Elementarform") · the 7 old rank names keep their order and sit at levels 2-8 · Mine, Promotion pill ("LEVEL N ▲") and the plan lock hint ("at level N") all shift +1 · perks + unlocks stay on cards (D-050 numbers = cards, now shown 1 higher) · i18n 11 langs (it + hi hand-fixed: Merce · माल).
- **Y:** a name from the 1st minute = identity from day 1 (Hooked: investment) · Commodity fits the rank path (Kapital's own history of capitalism) and is where the book starts.
- **Alt:** "📕 Lehrling / Apprentice" (generic, off the Kapital path) · "🧑‍🏭 Lohnarbeiter / Wage labourer" (heavier, the reader = labour power) · keep 0, only add a name (con: "level 0" still reads as nothing).
- **Open:** level 1 shows th faded rank_1 badge (shovel = Primitive accumulation, "not yet" look) · own 🧺 badge art = 🦠 ❓ · D-050 / D-063 perk numbers = cards (shown level = +1, top = 8).
- **Ck:** `LevelTest` (new reader = 1 + Commodity · 1st card = 2 + Primitive accumulation · 7 = 8) · `MineLevelTest` (real Mine screen: no LEVEL 0 / "No rank yet") · `MomentsShotsTest.rank3` = LEVEL 4 · 140 unit + lint + check_langs green @1126.

### D-083 @1126 · 🔄 Updates ask by default: the banner's Install button is the main path, silent auto-update is opt-in again · Accepted (🦠 @1123 via M8 #345 · re-confirmed 🦠 @1126 via M8 #352)
- **Ctx:** 🦠 @1123: silent auto-update failed on GrapheneOS · in-app banner ➡ Install worked ➡ "banner = main path 4 all users, silent auto = OFF by dflt · Obtainium stays 2nd" (1 non-tech user gave up on Obtainium). D-078 had flipped the default to ON 1 day earlier.
- **Dc:** kit `Update.AUTO_DEFAULT = false` (pr/appkit) · omm passes no own `autoDefault` ➡ kit dflt · key `auto_update` absent ➡ OFF · ⚙️ "Update automatically" row stays = opt-in (as D-038) · silent path code unchanged (a usr who turns it ON still gets it; a failed silent try already falls back 2 asking).
- **Y:** the 1 path proven on a real phone (banner ➡ Install ➡ confirm) beats a path th fails quietly on some ROMs; a usr who wants silent can still pick it.
- **Alt:** keep ON + detect GrapheneOS (fragile, unknown root cause, oth ROMs may fail th same way) · drop silent code (con: works on stock 12+, cheap 2 keep).
- **Existing installs:** nvr touched ➡ OFF from th build th carries D-083 on (DEV @1126 · stable v0.14.0 @1126, 🦠 "ship dev and normal" #352) · set ON by hand ➡ stays ON · set OFF ➡ stays OFF · cali alr passed `autoDefault = false` ➡ 0 change there.
- **Confirmed @1126 (#352):** 🦠 aftr th in-app updater worked on his fon: "updater works! D038 > keep android auto-update. maybe it works in future. but dflt off. we use our own auto-update" ➡ 0 logic chg: silent path stays (opt-in, may work on more ROMs later) · th in-app updater (banner / notif ➡ Install) = th path · ⚙️ row txt now says ON doesn't work on evy phone + then it asks (was "install without asking" = false on GrapheneOS) · 0.14.0 Changelog says updates ask again.
- **Prev:** D-078 (default ON ➡ superseded) · D-038 (OFF default, back).
- **Ck:** kit `UpdateTest.autoDefaultIsOffButAnOnChoiceStays` · omm `UpdateWorkerTest.autoDefaultOffAndOnChoiceStays` (nvr touched ➡ OFF · ON ➡ SILENT · OFF ➡ NOTIFIED) · 135 + 17 unit + lint green @1126.

### D-082 @1122 · 🔒 The app's exact dependency versions sit in a Gradle lockfile, so ops' scanner can check them · Accepted (crew @1122, M8 #341 · night F12)
- **Ctx:** ops' nightly osv-scanner reads lockfiles, not `gradle/libs.versions.toml` (ranges + no transitive deps) ➡ the app's ~380 resolved libraries were never scanned.
- **Scope:** `:app` only: `dependencyLocking { lockAllConfigurations() }` ➡ `android/app/gradle.lockfile` (+ an empty `settings-gradle.lockfile`) · `:selfupdate`'s deps are inside the app's classpaths ➡ no file in the vendored kit · `kotlin-stdlib-common` ignored (Kotlin 2.x resolves this empty compat jar in or out depending on task order ➡ flaky lock; `kotlin-stdlib` stays locked) · a dependency bump must re-write the lock: `./gradlew :app:dependencies lintDebug testDebugUnitTest assembleRelease --write-locks` (the plain `dependencies` task misses configurations the build resolves).
- **Alt:** lock only `releaseRuntimeClasspath` (what ships; rejected: test + lint deps would go unscanned) · a scanner that reads the version catalog (ops' pick, not ours) · lock the kit module too (rejected: a file in the vendored subtree = merge noise on every pull).
- **Ck:** CI cmd from `.forgejo/workflows/ci.yml` green from `clean` without `--write-locks` · `bin/deploy.sh -n` green (DEV = `assembleDebug -Pdev`).

### D-081 @1122 · ☁️ The comment login stays in Android's backup, so a new phone keeps your account · Accepted (🦠 @1122 via M8 #339, "keep")
- **Ctx:** night F7: `android:allowBackup="true"` with no extraction rules ➡ Android's Google backup and device-to-device transfer also copy the DataStore prefs, including `mx_user` · `mx_token` · `mx_pw`.
- **Scope:** keep as is, 0 code change · on a restore the app finds the old login: the token may be dead (new device) ➡ D-075 re-registers, or the password logs back in later · amends D-073's "lost phone = lost account": that is now true only without a Google backup.
- **Cost:** the comment login (random password + token) sits off the device in the user's Google backup (encrypted with the screen lock on Android 9+). Someone holding that backup can post as that reader. The account carries only comments and circles, no real name or mail.
- **Alt:** exclude `mx_*` via `dataExtractionRules` / `fullBackupContent` (rejected for now: a new phone = a new account, old comments can't be deleted from it any more) · `allowBackup="false"` (rejected: also drops notes, bookmarks and streak from the backup).
- **Ck:** `AndroidManifest.xml` `allowBackup="true"`, no extraction rules · `data/Prefs.kt` comment matches.

### D-080 @1122 · 📜 The comment sheet can load older comments, so a flood of new messages can't hide the real ones · Accepted (🦠 @1122 via M8 #336 "sure" on night F5 · 🤖 built)
- **Ctx:** night F5: the app read only the newest 300 messages of a chapter room. One account posting 300 times buried every older comment in that chapter, on every page.
- **Scope:** `Matrix.commentPage(from)` pages `/messages` backwards with the `end` token (no `end`, or an empty page = start of the room) · the sheet shows "↑ Load older comments" on top while the room has more · each tap = 300 messages further back, added above · a refresh after posting or deleting keeps the older pages already loaded (newest page wins, the deleted id is dropped) · Kreis timelines still read the newest 300 (private rooms, small).
- **Alt:** auto-load until the page has comments (rejected: a flood = many silent calls, and the sheet can't tell "no comments" from "not loaded yet") · Matrix filter by page (rejected: filters can't match our custom `de.ohmymarx.page` key) · only rate-limit on the server (ops F6, still wanted, but it doesn't help with what is already posted).
- **Ck:** `MatrixTest.commentPageFollowsEndTokenToTheStart` + `mergeKeepsOlderPagesDropsGone` · DEV: a chapter with > 300 messages shows the button.

### D-079 @1122 · 🧩 The updater, ship/deploy tool, version script, templates and lessons live in one kit folder, appkit/, that every app vendors; omm only holds config · Accepted (🤖, routine · 🦠 order via M8 #327 "u pick where, D w y" + add-ons "own dir", "4 shelves")
- **Y:** One folder with no omm names lifts out to `pr/appkit/` as is (🦠: "their OWN dir = an app platform project"), and every app carries it at the same path `<app>/appkit/`, so code paths (`../appkit/core/selfupdate`, `appkit/tool/apptool`) never change. A vendored copy (git subtree) keeps a public clone and CI building from one checkout.
- **Scope:** 4 shelves (pr/appkit D-001): `core/selfupdate` (Android lib, `UpdateConfig` = the app part) · `tool/` (`apptool` deploy · ship · page · oblink, `apptool.sh` lib, `app-version.gradle.kts`) · `templates/` (page · README) · `lessons/` (omm app_lessons + cali general items). omm keeps: `notify/UpdateWorker.kt` (its config · `launcherReset` gone @1122, D-066) · `ui/UpdateDialog.kt` (its design system) · `bin/lib.sh` (config + page + publish hooks) · `bin/deploy.sh` / `ship.sh` = 1-line wrappers. List in / later / no + chat sketch: [appkit/README.md](appkit/README.md).
- **No behavior change:** WorkManager stores the worker's class name, so `de.strix.marxversion.notify.UpdateWorker` stays as a subclass; prefs `omm_update`, work `marx_update`, session `omm.apk` and stamp key `ommBuild` keep their names (`UpdateWorkerTest.ommConfigKeepsUrlsAndStorageNames`). Page + version.json render byte-same as before. Receivers move to the kit manifest (merged).
- **Cost:** a kit bug breaks every app; a kit change needs each app's tests green. The kit code becomes public through omm's repo even if `pr/appkit` stays private.
- **Alt:** git submodule (rejected: every clone and CI needs `--recursive`) · sibling path `../../appkit` (rejected: the public omm clone would not build) · publish to a maven repo (rejected: infra for 2 apps) · keep copying per app (rejected: pr/appkit D-001).
- **Prev:** #297 (extract on the 2nd copy: cali copied apptool + app-version @1122, #326).
- **Lift:** @1122 #329 the kit moved to its own repo `pr/appkit/` (history via `git subtree split`, its D-002 points here); omm vendors it back at `appkit/` with `git subtree add --squash`. Kit fixes go there first, then `git subtree pull` (`appkit/README.md` § 🔄).
- **Ck:** kit `UpdateTest` 16 + app 133 = 149 unit green (148 + 1 new guard) · lint green · `bin/test_bin.py` 59 · `appkit/tool/apptool -h` · `grep -ri "marx\|omm" appkit/core appkit/tool appkit/templates` = 0.

### D-078 @1122 · 🆕 Browser installs update themselves by default; the ⚙️ toggle stays as an opt-out · Accepted (🦠 @1122 via M8 #332, "A dflt on ok"); Superseded by D-083
- **Ctx:** You @1122 (via M8, #327): "omm had always ship with auto-updater. Its not an option. lets shift to this update mechanism as default and main instead of obtainium". The in-app updater is now the main install path (README + page: APK first, Obtainium second). D-038 (@1114, your words then: "should ask user … or they select autoupdate in settings") set ⚙️ "Update automatically" to **OFF** by default. "Not an option" can mean two things: (1) the updater always ships: already true since D-021, every build has it, nothing to change · (2) silent install is not opt-in any more: that is this D.
- **What Android allows (any option):** the **first install** from the browser always needs "allow from this source" + 1 Install tap, no app can skip it. Silent updates need Android 12+ **and** our app as installer of record: after a browser install the installer is Chrome, so the **first in-app update** needs 1 confirm tap, then we are the installer and later ones can go silent. Android 8-11: every update = 1 tap, always. Obtainium / store installs: their job, unchanged.
- **Options:**
  - **A) toggle stays, default ON** (rec): new + existing browser installs update silently from the 2nd update on (12+), a notification "✔️ installed" says so · ⚙️ row stays as the opt-out (data saver, "don't touch my app") · 1 default flip + 1 migration (an OFF that was never set by hand counts as ON) · fits "default and main" and keeps D-038's consent as an escape hatch
  - **B) no toggle, always auto:** same behaviour as A, minus the ⚙️ row · simplest UI · con: no way out for a user who doesn't want 21 MB on mobile data or a surprise new version (only uninstall), and a bad release reaches everyone at once with no one holding back
  - **C) as is (D-038):** OFF = every update asks (notification ➡ tap ➡ confirm) · con: contradicts "not an option"; most friends never open ⚙️, so they stay on manual
- **Y (rec A):** your "default and main" = the default is what matters, and A gives it; the opt-out costs nothing (already built + tested) and keeps one brake for a bad release.
- **Scope (built @1122, #332):** the default lives in the kit so every app gets it: `appkit` `UpdateConfig.autoDefault` (= `Update.AUTO_DEFAULT` = true) · the app passes the **stored** toggle, `null` = never touched ➡ default (`Update.autoOn`) · omm `Prefs`: key `auto_update` absent ➡ ON · Settings row text unchanged.
- **Existing installs** (the default is app code, so a phone flips on the update that carries it: DEV now, stable with the next release):
  - **never touched the toggle** (no `auto_update` key stored): counts as ON from that build on · that update itself still asks (notification ➡ Install ➡ confirm; after a browser install Chrome is the installer) · from the next one: silent on Android 12+ with a quiet "✔️ installed" notification · Android 8-11: still 1 tap each
  - **set it OFF by hand** (key stored `false`): stays OFF, every update asks as before · ⚙️ ON any time
  - set it ON by hand: unchanged · Obtainium / store installs: no toggle, their job, unchanged
- **Prev:** D-038 (default amended: OFF ➡ ON) · D-023 (silent path) · D-021 (updater).
- **Ck:** kit `UpdateTest.autoDefaultIsOnButAnOffChoiceStays` · `UpdateWorkerTest.autoDefaultOnAndOffChoiceStays` (OFF ➡ NOTIFIED, ON ➡ SILENT via omm Prefs) · fon: next stable on a 0.13.0 browser install ➡ the update after it is quiet with ⚙️ untouched (⏳ todo step 5).

### D-077 @1122 · 🪪 Next to someone's name the app shows their real account id, so a copied name can't pass as another reader · Proposed (🤖 built · 🦠 judges the look, #311)
- **Y:** The name above a comment or circle message travels inside the message (`de.ohmymarx.name`), set by whoever sends it. Anyone with the app's token, or with Element, could post as "strix" and readers could not tell (night F4). The account id is set by the server and cannot be faked.
- **Scope:** others' comments + circle chat: muted `rosa-ab12 · 3 min ago` after the name (our server = the part before `:scagent.de`; another server = the full `@x:matrix.org`) · hidden when the name already is the id (no doubling) · your own messages unchanged (they say "you") · the name itself stays sender-set (history keeps the name used at the time).
- **Alt:** show the server profile name instead (rejected: also user-set, same spoof) · warn when name and id differ (rejected: they always differ, the id carries 4 random hex) · verified badge for the founder (rejected: needs a trust list; later if strangers come, D-073 gate).
- **Ck:** `MatrixTest.handleShowsTheUnspoofableId` · 🦠 on the DEV: a comment by someone else shows the grey id after the name.

### D-076 @1122 · 🗑️ Delete account first deletes every message you sent, because our server ignores the erase flag; the dialog promises only that · Proposed (🤖 built, 🦠 dc #311 "fix + deploy" · 🦠 judges the wording)
- **Ctx:** D-072 relied on `erase: true`, which Synapse honours. The live server is continuwuity (@1113), whose deactivate never reads `erase` (upstream source: `// TODO: Redact all messages`). The dialog said "new readers no longer see your comments", which was false (night F3).
- **Scope:** before deactivating, the app lists the rooms you are in (`/joined_rooms`), pages each one backwards (filter = you) and redacts every own comment, circle message and Amen · `429` ➡ wait as told + retry · any failure or offline ➡ stop before deactivating (account kept, "try again" redacts the rest; deactivating first would lose the token and leave the rest forever) · then the profile name is blanked and the account deactivated · new dialog text says what this cannot reach: copies others already loaded, and circles you left earlier (you can't redact in a room you're no longer in) · 1 new UI string hand-translated into 11 langs (`"by": "hand @1122"`).
- **Alt:** only fix the text (rejected: GDPR Art. 17 wants the content gone, and the app can do it) · ask ops for an admin purge per request (rejected: needs a contact path; manual).
- **Prev:** D-072 (place + flow unchanged; its "Synapse hides your messages" line no longer holds on continuwuity).
- **Ck:** `MatrixTest.redactAllMineWalksEveryRoomAndPage` (2 rooms, 2 pages, 429 retry, others' + already-redacted untouched, unique txn ids, 1 refusal = false) · `check_langs` green · live: `bin/matrix_e2e.py --app` step 12 on the next run.

### D-075 @1122 · 🔁 When the server no longer knows the phone's comment account, the app quietly makes a new one with the same name · Accepted (🤖, bug fix · night #308)
- **Ctx:** ops swapped the homeserver Synapse ➡ continuwuity @1113 (fresh database, `pr/ops/matrix.md`). Every account made before that still sits on the phone with a token the new server never issued ➡ every comment / circle call got 401 and the app only said "failed", forever. The fix was written @1112 on branch `matrix-reregister` (befc620) and never merged.
- **Scope:** once per app run the first Matrix call asks `GET /account/whoami` · 200 ➡ go on · 401 ➡ drop user + token + password (name stays) ➡ register again with that name · no answer / other error ➡ keep the session, ask again next call (a proxy blip never deletes an account) · the stored name is used only after a dead token, so a reader who never commented still gets no account by just reading · circles saved on the phone stay listed (their rooms died with the old server; leaving them is a 🔵).
- **Alt:** branch as written (rejected: it also re-registered from the stored name on a plain read, which would make accounts for people who only typed a name in ⚙️) · tell the user to use ⚙️ Delete account (rejected: not deployed, and nobody would guess it).
- **Ck:** `MatrixTest.tokenValidTellsDeadFromOffline` (200 / 401 / 502) · full unit green · live proof = next DEV on a phone with an old account: a comment posts again.

### D-074 @1121 · 🧹 Eight small open questions are settled by keeping what exists or dropping the extra work · Accepted (🦠 @1121 via M8 "ok all", #307)
- **Ctx:** The 👀 board held 12 reversible questions with a recommendation each (#290). You accepted all of them as written. The four Matrix ones are D-073; the rest are here.
- **Scope:** Element look at the test rooms skipped (`--app` already checks what B reads) ➡ `bin/matrix_e2e.py --cleanup` run · no deep `/omm/dev` · `/omm/src` redirects (bare `/omm` already redirects, Obtainium uses the full URL) · licence stays GPL-3 for app and server (D-006; the server is a tiny counter API, AGPL adds nothing) · no URL printed on the Spruchkarte PNG (the link rides in the share text) · the share-app prompt after a streak/medal is parked in the 🪝 Hooked pass · qa_1117 Q8 gesture line under every page stays (D-065 hints) · qa_1117 Q9 licence icon stays a gavel · no Fable polish pass over the 30 eggs (gallery passed, all arches fit, D-068).
- **Alt:** answer each one separately on the phone (rejected: each was a keep or a drop, and every one is reversible).
- **Ck:** todo 🔵 has no AGPL, Spruchkarte-URL, `/omm` deep-path or Fable-egg line · Hooked pass line names the share prompt · `priv/` has no `matrix_e2e*.json` left.

### D-073 @1121 · 💬 Matrix v1 accepts spam risk, phone-bound accounts and no encryption at friends scale; report + moderation gate any wider sharing · Accepted (🦠 @1121 via M8 "ok all", #307)
- **Y:** v1 is for you and a few friends. Each of these risks is real only with strangers, and each fix is large (rust-sdk for E2E, account recovery, a mod queue). Shipping v1 without them is fine if the step to strangers is blocked until they exist.
- **Scope:** spam: the registration token sits in the public APK, accepted (rate limit / captcha = ops, before a public push) · lost phone = lost account, accepted (rejoin a circle by its code) · no E2E, accepted (the app already says so) · report + moderation: not for friends · before strangers a minimal "Melden" on a comment ➡ Matrix `/report` ➡ ops = 🚧 gate on "send scagent.de/omm beyond friends".
- **Alt:** build E2E / recovery / mod tools first (rejected: months of work for a friends-only test) · keep Matrix off until then (rejected: chat is a v1 goal).
- **Ck:** todo 🔵 "send scagent.de/omm" carries the 🚧 gate line · todo 🏔️ v1 Matrix list has no open ❓.

### D-072 @1121 · 🗑️ You can delete your comment account in ⚙️; it is deactivated and erased on the server, your phone data stays · Proposed (🤖 built · 🦠 judges wording + place)
- **Y:** The app makes a Matrix account with your first comment or circle, but there was no way to remove it: comments and name stayed on scagent.de forever (GDPR Art. 17 right to erasure). Found while listing what Matrix v1 still lacks.
- **Scope:** ⚙️ under the Name field, only once an account exists · danger text button "Delete account" ➡ confirm dialog (Delete / Keep, like "Leave circle") ➡ `Matrix.deactivate` (`erase: true`, password auth with the random pw kept on the phone) ➡ Synapse leaves every room and hides your messages from new joiners ➡ the app forgets the account + its circles · name, notes, bookmarks, stamps stay · next comment = a new account · a circle you founded keeps its code (friends still use it).
- **Alt:** delete only comments, keep the account (rejected: the name + circles stay) · ask ops to delete by hand (rejected: needs an email, not GDPR-friendly).
- **Ck:** `MatrixTest.deactivateErasesWithPasswordAuth` · `bin/matrix_e2e.py --app` step 12 (token dead + left the circle) · 6 UI strings hand-translated into 11 langs (`"by": "hand @1121"` in `data/i18n/*.jsonl`), `check_langs` green.

### D-071 @1121 · 🏷️ The "What bugs you?" chips draw from a second, narrow tag pass; the old tags keep cutting the plans · Accepted (🤖, routine · M8 🔵 sweep)
- **Y:** `score.py` let the model pad every quote to 4 tags, so "Boss" matched 1233 of 1511 quotes and the chip felt random (🔍 @1116).
- **Scope:** `bin/retag.py` = 0-2 topics a paragraph is ABOUT, weight 1-3 ➡ `data/tags.jsonl` (keyed by a hash of the German text) ➡ `build.py` adds `tw` · `marxoskopPool`: weight ≥ 2 · fewer than 30 ➡ weight ≥ 1 · still fewer / no data ➡ the old `t` · `t` itself is untouched, because the plans are cut by it and a re-cut would move days under readers (D-042).
- **Alt:** re-run `score.py` with `maxItems: 2` (rejected: rewrites quotes + juice too and re-cuts plans) · hide chips below 30 (rejected: a chip vanishing reads as a bug).
- **Ck:** `test_bin` `Retag` (3) · `ContentTest.marxoskopPoolPrefersAboutTopicsWithGuard` · after the night run `bin/retag.py --stats` all ✔️.

### D-070 @1121 · 💬 The in-app Matrix path is tested by driving the real app against the live server, run by hand, not in CI · Accepted (🤖, routine · M8 v1 Matrix)
- **Y:** You asked for the taps you would do on the phone (comment ➡ shows on the server ➡ circle found/join ➡ chat both ways) to run without you. `MatrixTest` only knew a fake server, `matrix_e2e.py` only the raw API: neither proved the app's own buttons reach Synapse.
- **Scope:** `MatrixLiveTest` (Robolectric, real `MainActivity`) = app side · the other person = plain HTTP in the test (independent of `Matrix.kt`) · skipped without `-Plive` · `bin/matrix_e2e.py --app` runs it and prints the table · each run's accounts + rooms ➡ `priv/matrix_e2e_app_<stamp>.json` ➡ `--cleanup [MATCH]` (also redacts what a crashed run left in a public chapter room).
- **Alt:** emulator + Espresso (rejected: no KVM on tow) · in CI (rejected: needs the reg token + makes real accounts on every push) · fake server only (rejected: that's what we had).
- **Ck:** `bin/matrix_e2e.py --app` = 11/11 ✔️ (12/12 since D-072 step 12) · `test_bin` `MatrixCleanup` (2 tests, no network · 3 since #305).

### D-069 @1121 · 🧹 Translation junk is fixed by hand in a small fix table, applied when the translations are exported · Accepted (🤖, routine · M8 #248)
- **Y:** The local model sometimes gives up mid-word ("تrier", "колophonе", "keranے") or says its last question twice. Re-running it needs the GPU and may produce new junk, so a hand fix is faster and stays put.
- **Scope:** `data/i18n/hand_fix.json` = per-lang substring fixes (lang `*` = all) · `translate.py export()` applies them + cuts a repeated last sentence · the cache stays raw (a re-translation without the junk = the fix no-ops) · `check_langs` refuses a Latin letter glued to Arabic/Cyrillic/Devanagari/Bengali letters (zh skipped: no spaces) · source junk (DE/EN Andachten) is fixed at the source.
- **Alt:** re-ask the LLM (rejected: GPU, and no guarantee) · edit the cache lines (rejected: lost on the next re-run, no record of what was fixed).
- **Ck:** `test_bin` `test_half_latin_word_is_refused` + `test_hand_fix_and_dup_tail` · `bin/check_langs.py` green.

### D-068 @1120 · 🌈 On a feast day the card's arch holds only the greeting's headline; the rest sits in small lines under the egg · Proposed (🦠 via M8 #246)
- **Y:** You saw the arched title cut off left and right. The full greeting (up to ~100 chars) overflowed the fixed 56° arc, and the spill-over glyphs piled up at both ends like symbols.
- **Scope:** headline = text before the 1st ` — ` · `:` · `!` · `?` · `.` (a date dot like "14. März" does not count) · the arc widens 56° ➡ 100° (ends wrap down beside the egg) and the text shrinks 48 ➡ 24 px · last resort "…" · "Quote of the day" is unchanged · the shared card = the same picture.
- **Alt:** shorter greetings in the data (rejected: 13 langs × 30 feasts to rewrite, and the punchline would go) · arch text only, rest dropped (rejected: loses the joke).
- **Ck:** `Share.archSplit` + `cardBitmap` · `EggArchShotTest` (`everyHeadFits` = all 30 × 13 langs fit · shots `egg_arch_<lang>.png` with `-Pshots`)

### D-067 @1120 · 🔴 A drop cap is placed by baselines: ink top = line 1's cap height, foot = line N's baseline · Accepted (🦠 via M8 #229)
- **Y:** You saw the red letter too small and sitting low. It was centred in a 3-line box, and Literata's tall ascender (1.18 em) pushed the ink down.
- **Scope:** classic rule for both sizes: top flush with line 1's capitals, foot on the last line's baseline (2-line section initial · 3-line chapter initial) · Literata capHeight .70 em is a constant (`CAP_H`, from the font's OS/2 table).
- **Amended @1120 (🦠 #241):** the chapter initial lost its gold box ("rm th bounding box") ➡ a bare red letter like the section ones · the small red ¶ at each 📜 paragraph start is gone too (D-053 b).
- **Prev:** D-053 b (initials) · D-064 (no cap in ar/ur/hi/bn) unchanged.
- **Ck:** `VerseView.DropCapText` · shot `chapter` (ShotsTest, `-Pshots`)

### D-066 @1120 · 🥚 On a feast day Marx turns into the day's egg inside the app: top bar, Today hero and the quote card · Accepted (🦠 qa_1121 1-3), launcher part dropped (🦠 #241 "too silly")
- **Y:** You said colours plus a line are not an Easter egg; "the icon should change". A visible costume change is the surprise people screenshot (Hooked ch7, YouVersion's Christmas push).
- **Ctx:** D-051's small props on the photo head were hard to see at 44 dp.
- **Scope:**
  - 30 cartoon eggs, one per feast, all drawn in `bin/eggs.py` (one source ➡ Android vectors + SVG previews + `img/eggs/gallery.png` + `EggRes.kt`). Playful days get a comic Marx (Todestag = X eyes + tongue out, Halloween = pumpkin with his beard, Christmas = Santa, Manifest = the spectre as a bearded ghost …). The 6 death days of others stay quiet: a symbol, no joke (carnation, candle, rose, hard hat + ribbon, flag over a broken chain, Peterloo banner). Women's Day = ♀ with a red fist.
  - In the app: top-bar head (`MarxHead` ➡ `EggBadge`) · Today hero (`EggPop`: pops in, wiggles, tap = wiggle) · quote card / share PNG (egg replaces the saint + emoji).
  - The launcher icon stays the plain Marx, every day.
- **Amended @1120 (🦠 #241):** DEV 1911 also swapped the launcher icon (30 `activity-alias` entries, switched at 00:01 and when the app left the screen, ⚙️ off-switch). It worked on your phone (qa_1121 2-3 ticked) but you found it "too silly" ➡ aliases, `EggIcon`, the ⚙️ toggle and the 30 adaptive icons are gone, `MainActivity` is the launcher activity again. `launcherReset` in the update receiver re-enables it once, because 1911 could leave it disabled (✂️ after the next stable). Android limits we had found: icons must ship in the APK · launchers redraw after 1-10 s · switching while the app is on screen can close its task.
- **Alt:** a) keep props on the photo (D-051, too small) · b) redraw the photo per feast (raster, 30 × ~80 KB, no comic range) · c) Fable design pass on top of this set (🔵, only if you want more polish) · d) launcher egg too (built, dropped: too silly).
- **Prev:** D-051 (superseded) · D-052 (the 30 days) unchanged.
- **Amended @1121 (🦠 #260 "rm dead Head enum"):** D-051's `Head` enum + `Feast.head` were unused since the eggs ➡ removed from `logic/Feast.kt`. The eggs are the only feast heads now.
- **Amended @1122 (crew, #335):** `launcherReset` removed. Condition met: 2 stables (0.13.0 · 0.13.1) and ~5 DEV builds shipped after 1911, and every self-update ran the reset ➡ no 1911 state is left. Undo = `git revert`.
- **Ck:** `EggResTest` (30 eggs inflate) · `FeastSheetTest.sheet` + `eggCards` · `ShotsTest.zEgg` · [img/eggs/gallery.png](img/eggs/gallery.png)

### D-065 @1120 · ✋ Holding a passage opens its menu, and pages and scroll share every gesture · Accepted (🦠 @1120 via M8 #218)
- **Y:** You found that hold was often read as a tap, and wanted both reading modes to behave the same. Turning is the only thing a tap does; the menu is hold (or double-tap) everywhere.
- **Scope:** 📖 tap = turn (left back, right forward) · hold or double-tap a passage = its menu with a buzz · 📜 the same, except a tap does nothing · no passage is clickable in the reader in either mode, so no ripple. The top bar was already the same in both modes.
- **Prev:** D-057 (hold = turn). D-057 stays for tap = turn.
- **Ck:** `ReaderGestureTest.holdOpensMenuInBothModes` · `tapTurnsDoubleTapOpensMenu`

### D-064 @1120 · Arabic, Urdu, Hindi and Bengali get no drop cap; Chinese keeps its initial box · Accepted (crew @1120)
- **Y:** The Arabic screenshot showed a cut-off, unjoined first letter: these scripts join or stack letters, so pulling one out breaks the word. Chinese characters stand alone, so the box works there.
- **Scope:** Chapter and section initials only. Headpiece, incipit, seal and ribbon stay in every language. Decided by crew during M8 #206.
- **Prev:** design § 14.3 said "hi · bn = initial box with first glyph"; that breaks conjuncts the same way.
- **Ck:** `ShotsTest.zLangs` (chapter_ar · chapter_zh) · `VerseView.kt DropCapText` `splitBreaks`

### D-063 @1120 · 🎖️ All 7 rank perks exist, so the promotion screen shows its perk line · Accepted (crew @1120)
- **Y:** The perks table in D-050 was a promise with no code behind it. Hiding the line was honest but empty; building the perks keeps the promise.
- **Scope:** Each level gives: 1 gold rim on the hero · 2 stamp card turns blue cloth · 3 opens the "Marx Basics" plan (new lock source `rank`, D-043) · 4 your rank title next to "you" in Circles (your screen only, nothing is sent) · 5 gear rim around the star · 6 your name in the book's colophon · 7 the star turns gold. Level 7 also turns the ☭ swoosh gold (`CelebrationQueue.gold`, added later on 20 Nov). Built during M8 #206 (autonomous).
- **Ck:** `PlanUnlockTest.rankPerk_opensAtLevel3` · `MomentsShotsTest.rank3` · `Moments.kt PERKS_LIVE`

### D-062 @1120 · ⏱️ Reading time counts only while you touch the reader; a long sitting counts in full · Accepted (🦠 qa_1120 r2 via M8 #229)
- **Y:** You said "a long session should count, but only if really reading; no input = nothing happening". Input is the honest signal, a per-page cap is not.
- **Options:**
  - **a) 15 s ticks while the reader is open and was touched ≤ 90 s ago, no cap, plus 🌙 Überstunden badge = 1 sitting with ≥ 60 active minutes** (rec, built by crew)
  - b) keep D-059 (≥ 10 s, ≤ 5 min per page)
  - c) a only, no sitting badge
- **Cost:** A slow reader who doesn't touch the screen for more than 90 s on one page loses that time.
- **Prev:** D-059 (page cap rule).
- **Ck:** `OrdenTest.readingTimeMedals` (`activeSecs`) · ChapterScreen tick loop (`repeatOnLifecycle(RESUMED)`) · `Orden.LONGSHIFT`

### D-061 @1120 · My Capital shows a level with its badge, not a second stamp card · Accepted (🦠 qa_1120 r2 via M8 #229)
- **Y:** You said "rank isn't another stamp card, too much: a rank with a nice symbol, maybe a level". Stamps already live in the Stempeluhr pane.
- **Options:**
  - **a) badge 56 + "LEVEL N" + rank name + 1 thin gold bar + "N days to level N+1"** (rec, built by crew)
  - b) badge and name only
  - c) keep the stamp row
- **Ck:** `MineScreen` stamp-card block · your eye on the phone

### D-060 @1120 · Promotion pops a gold "LEVEL N ▲" with an XP bar; the red GENEHMIGT stamp is gone · Accepted (🦠 qa_1120 r2 via M8 #229)
- **Y:** You said "GENEHMIGT feels bureaucratic, make it more level-up, gamify". A level number and a filling bar are the game language people know.
- **Options:**
  - **a) gold LEVEL N ▲ pill (overshoot pop) + XP bar from old to new level, "RANK N/7" line dropped** (rec, built by crew)
  - b) keep the stamp, say "BEFÖRDERT!"
  - c) arcade "RANK UP!" banner across the screen
- **Prev:** D-050 (the GENEHMIGT seal).
- **Ck:** `MomentsShotsTest.rank3` (LEVEL 3, no GENEHMIGT) · shot `moment_rank_3`

### D-059 @1120 · ⏱️ The "long in the app" award measures time in the book, not time the app is open · Accepted (🦠 qa_1120 r2 via M8 #229), time rule superseded by D-062
- **Y:** The chapter 8 frame (the 8-hour day had to be fought for) is a wink and honest. Counting total time, not one sitting, avoids binge pressure; counting book time, not app time, can't be farmed by leaving the app open.
- **Ctx:** You asked for an award "for staying in the app a long time" (via M8 #185). D-014 earned-only · D-004 no anxiety · Hooked ch. 6 (facilitator, not dealer).
- **Options:**
  - a) 1 long session (≥ N minutes at once): rejected, rewards bingeing
  - **b) total active reading time in the 📖 book, 2 tiers** (rec, built by crew)
  - c) daily minutes streak: rejected, a second streak = anxiety
  - d) skip: rejected, you asked for it
- **Scope:** ⏱️ **Normalarbeitstag** = 8 h total · 🏭 **Arbeitswoche** = 40 h total · group READ. The original rule (a page counts ≥ 10 s, capped at 5 min, a paused app stops the clock) was replaced by D-062.
- **Ck:** `OrdenTest.readingTimeMedals` · `Prefs.readSecs` · ChapterScreen timer
- **Note:** @1120 (M8 #185): D-048, 049, 050, 051, 052, 053 and 054 were built on the crew's pick (lanes C2-C5 + C7) and stay Proposed until you evaluate them on the phone. Gaps at that time (🔵 todo): perk effects · 12 heads still emoji tokens · Share/Widget head · illuminated + section initials · 📜 pilcrow (most closed later, see D-063).

### D-058 @1120 · 🖨️ Book text is set in Literata, justified, with automatic hyphenation · Accepted (🦠 @1120 via M8)
- **Y:** You wanted text that looks like a printed book ("block-justified like a printed book + a good book font, hyphenation DE/EN so justify doesn't gap"). Literata is made for long reading on screens (large x-height, sturdy at 17sp), and hyphenation in the text's own language keeps justified lines from leaving rivers on a 360dp column.
- **Scope:** All serif text (`BookSerif`): body justified, auto hyphens, paragraph line breaker, hyphenation follows the shown language. Literata covers Latin, Cyrillic (ru) and Greek; Chinese, Arabic, Hindi, Bengali and Urdu fall back to the system font glyph by glyph. Drop cap: the 3-line block clips the whole paragraph, so line 3 stays justified and keeps its hyphen. Licence (OFL 1.1) in `assets/licenses/Literata-OFL.txt`.
- **Cost:** First +1.86 MB APK (2 variable TTFs, not subset). Since @1120 #218 (you OK'd fonttools): 5 static styles, Latin + Greek + Cyrillic = 1.07 MB (−748 KB, not −1.3 MB, because 5 styles are kept) · `bin/font_subset.sh`.
- **Alt:** EB Garamond (small x-height, thin at 17sp on a phone; more "old" but less readable) · Source Serif 4 · system Noto Serif (the old look, D-033 a).
- **Prev:** D-033 b (you said "try b" @1114: Literata vs. EB Garamond, never built).
- **Ck:** shot `chapter` (justified, "im-" | "mense" at the drop cap) · `OmmType.book*` uses `BookSerif`

### D-057 @1120 · 📖 In the book, a tap turns the page and double-tap opens the passage menu · Accepted (🦠 @1120 via M8), hold part superseded by D-065
- **Y:** Turning pages is 90 % of what you do there, so it gets the cheapest gesture, like other e-readers. The menu is rare, so a double-tap is fine.
- **Ctx:** D-044 had double-tap = turn and tap = menu. In your evaluation of DEV 0009 you said: swap.
- **Scope:** Book view only: tap or hold anywhere (passage or paper) turns, the side comes from the finger position, the whole half counts (the edge-quarter rule is gone). Double-tap a passage = menu with a buzz. Scroll view and Today have no page turn, so tap and hold still open the menu there. The hints (folio line + 📖 chip pill) describe this. Hold was changed to "menu" by D-065.
- **Alt:** Hold opens the menu (rejected at the time: you said "single tap / hold = turn").
- **Prev:** D-044.
- **Ck:** `ReaderGestureTest` (double-tap = "Note" · tap right = next page) · `ShotsTest` verse_menu via double-tap

### D-056 @1119 · Plans with a promise are hand-picked, and each Andacht is found by its verse ids · Accepted (🦠 qa_1117 r1 via M8 #155)
- **Y:** A generated pick is fine for "juicy verse per day" plans, but wrong for a plan with a promise (the Bible plan). Re-ordered days keep their Andachten, and hand-written Andachten survive `andacht.py --redo`.
- **Ctx:** You asked in r1 "do the plans build on each other?". The re-evaluation found: bibel used the score.py `bib` flag, so 7 of 10 days had no Bible at all · 30tage had chapter 13 before 10-12 and 23 before 22 (Marx's ladder backwards) · montag day 1 was 1,27 (coat and linen, not Monday).
- **Scope:** bibel v2 = 10 hand-picked references (Lamb of God, Revelation, Bible for linen, Paradise, Eden, Jehovah, Moses, original sin, Holy Ghost) · 30tage v2 and montag v2 (no chapters 1-3) · all via D-042 · Andacht lookup = (plan, verse ids), not the day index · `data/andachten_hand.jsonl` beats andacht.py's LLM cache.
- **Alt:** Tune the `bib` regex (rejected: "Gott" and "heilig" hit everywhere) · LLM Andachten for new bibel days (rejected: quality, todo "Heute lädt uns Marx ein").
- **Ck:** `test_bin.py PlanContent` (5 · 6 @1122) · translate `--only a` re-run (Andacht translations are keyed plan:idx)

### D-055 @1119 · ★ The close button is a bare star (V2) · Accepted (🦠 @1120 via M8)
- **Y:** You said in r1 "many versions, different contexts", so the crew rendered the options instead of arguing, and you picked by eye.
- **Options:**
  - V1 the old one (★ in a tinted circle)
  - **V2 bare ★** (picked, now the `CloseStar` default)
  - V3 mono ✕: rejected, it loses ★ = close (§ 1)
  - V4 ★ with a ✕ cut-out (crew's eye-guess: brand + new users read "close")
  - V5 inverted red disc · V6 outline ★ · V7 wax seal · V8 V1 + spin on press
- **Ck:** `close_sheet.png` (8 variants × 3 contexts + dark) · lane C6, no gate
- **Note:** D-045 to D-055 (@1119) are the design addendum (qa_1117 D6-D11 + r4), all decided by you with the crew's pick marked. Spec, mockups and lanes C1-C7: [design_system.md](design_system.md) § 14 (§ 14.0 = the same list as a table).

### D-054 @1119 · ✍️ A note is a margin-comment card, one component for notes and comments · Accepted (🦠 qa_1120 r2 via M8 #229)
- **Y:** Comment cards are what other apps do (your r2 note), and one card can serve both notes and comments.
- **Ctx:** qa D7 · Q4.
- **Options:**
  - a) yellow sticky + 📌: rejected, yellow is the Hooked voice (§ 7)
  - **b) comment card: paperHi + blue ruler + tail to the verse + initial disc + name/time + ✎** (rec, built by crew in C5)
  - c) keep the ruler, new background only: too close to "a blue quote", which you disliked
- **Ck:** shots `note_card` `note_edit` `comments` (C5) · no ★ in the editor · tap away = save, menu stays

### D-053 @1119 · 📜 The book gets the old-book devices that are worth their effort · Accepted (🦠 qa_1120 r2 via M8 #229)
- **Y:** Option b gives the most "worthy old book" per effort, and everything is drawn (no raster images).
- **Ctx:** qa D11.
- **Options:**
  - a) ⚡ set only (section initials · red ¶ · incipit · headpiece · running head · catchword · colophon)
  - **b) ⚡ + 🟡 (illuminated initial · tailpiece + chapter seal · ribbon bookmark · gilt edge)** (rec, built by crew in C4)
  - c) + 🧪 paper grain and margin glosses: rejected, costs performance and clashes with notes
- **Scope:** No margin ¶ numbers (r3 removed the ¶ reference line). The catchword was removed after your r1 note ("why? confusing"). @1120 #241: the illuminated initial's gold box and the red ¶ before each 📜 paragraph are gone too (see D-067).
- **Ck:** shots `chapter` `chapter_scroll` `chapter_end_seal` `bookmark_ribbon` + rtl + zh (C4)

### D-052 @1119 · 🎉 The feast calendar gets 18 more days, so no gap is longer than about a month · Accepted (🦠 qa_1120 r2 via M8 #229)
- **Y:** 5 May to 14 September had 4 months with nothing. With all 18 the longest gap is about 4 weeks. Fun days are a variable reward (your r3 note); quiet († days) get no confetti.
- **Ctx:** R4 gaps.
- **Options:**
  - **a) all 18** (labour history + 3 fun days, § 14.2.3) (rec, built by crew in C3)
  - b) history only
  - c) you pick on the sheet
- **Ck:** `Feast.on()` test per date · `feast_sheet.png` (C3)

### D-051 @1119 · 🧔 The holiday Marx is one base head plus overlay props · Superseded by D-066 (props too small 4 a "wow", 🦠 @1120)
- **Y:** One style, cheap per feast, no drift. Option c was "half-baked" (your r3 note).
- **Ctx:** qa D8 · Q6.
- **Options:**
  - **a) 1 base head + overlay layers** (rec, built by crew in C3)
  - b) a full redraw per feast, only for 🎄 Santa-Marx · 🎃 pumpkin-Marx · 🎂
  - c) emoji next to the head (the old way)
- **Ck:** `ui/ds/MarxHead.kt` = the only place that picks a head · top bar + share card + widget call it

### D-050 @1119 · 🎖️ A rank-up is a fullscreen "Beförderung", like a game level-up · Accepted (🦠 qa_1120 r2 via M8 #229), seal part superseded by D-060
- **Y:** You asked for "promotion · hero upgrade · MMORPG level-up" (r4). It happens about every 10 reading days, rare enough for a big moment (D-034). Perks are cosmetic, which keeps it honest (D-004).
- **Options:**
  - **a) badge flies in · Marx seals "GENEHMIGT" · rays · 1 perk line · share** (rec, built by crew in C2; the seal was replaced by D-060)
  - b) bigger dialog only
  - plus: cosmetic perks per rank · rank 3 as a new D-043 unlock source (both built, D-063)
- **Ck:** shot `moment_rank_3` · rays stop at 2300 ms · reduced motion = end frame (C2)

### D-049 @1119 · Celebrations form one ladder and show one big screen per tap · Accepted (🦠 qa_1120 r2 via M8 #229)
- **Y:** Your r4 note: "Amen, then award, then ☭, in series". Size follows rarity (D-034), and there are no walls of dialogs.
- **Scope:** T0 press · T1 ✓ · T2 ☭ + Stempeluhr · T2b chapter seal · T3 milestone · T4 Beförderung · T5 reward dialogs · the queue follows that order · 2 or more due = "Moment … ▸" · more than 2 dialogs = "+N" chip. Built as written; you accept or change it.
- **Ck:** `FxQueueTest`: 1 big screen per tap (C2)

### D-048 @1119 · ⏱️ "Day complete" is the Stempeluhr: a stamp, one line and a teasing question · Accepted (🦠 qa_1120 r2 via M8 #229)
- **Y:** Your r4 note: "bland · text-stuffed · Moses? · not teasing". So: image + motion + 1 line + 1 question, and "Losung kommt um" goes (Settings already has it).
- **Ctx:** qa D10 · Q11.
- **Options:**
  - **a) stamp thump + star count** (rec)
  - **b) 1 punchy line from a pool** (rec)
  - **c) a teasing question for tomorrow (new `qd`/`qe`)** (rec; a + b + c built by crew in C2 + C7)
  - d) Marx head reacts (🧪 after C3)
- **Ck:** shots `moment_shift` `moment_shift_full` (C2) · all plans exc. `jahr` have `qd` + `qe` (C7 · `test_bin` skips jahr)

### D-047 @1119 · 📉 After a break the star tier falls one step per missed day ("Abschreibung") · Accepted (🦠 @1120 via M8 #185)
- **Y:** Fixed capital depreciates, it doesn't vanish: kind, but there are still stakes.
- **Options:**
  - a) back to 0: rejected, anxiety (D-004)
  - b) best ever: rejected, no stakes
  - **c) 1 tier down per missed day** (picked)
- **Ck:** `StreakGameTest`: tier falls 1 per day (C1) · built in `logic/Daily.kt streakGame` (forward replay of the DayLog, no Prefs state)

### D-046 @1119 · ✊ Streak milestones earn a Streiktag, and the Sabbath joker stays · Accepted (🦠 @1120 via M8 #185)
- **Y:** The Duolingo set (R3) plus 200 (to close the 100 to 365 gap). Earned only, no shop (D-014). The Sabbath is the weekly grace; a Streiktag is an earned buffer, used after the Sabbath.
- **Options:**
  - steps 7 · 14 · 30 · 50 · 100 · 200 · 365 · then every +100 · 1 freeze per step, max 2 (picked)
  - name: a) ❄️ Freeze · **b) ✊ Streiktag** (picked) · c) 🛟
  - Sabbath: **keep** (picked) or fold in
- **Scope:** Built in C1 (@1120): ✊ is earned only on milestone days from 2026-11-20 on (no retro bridges). Lazy Sabbath: a second 1-day gap in a week uses a ✊ if one is held, otherwise the break moves to the earlier gap (the same result as the old backward walk; checked on 300 random histories in `oldStreaksUnchanged`).
- **Ck:** `StreakGameTest`: earn · cap 2 · use order (C1)

### D-045 @1119 · The hero shows only the streak; stamps and rank move to the Stempeluhr and My Capital · Accepted (🦠 @1120 via M8 #185)
- **Y:** Two worlds, two places: the streak is the hero; the career (total days, then ranks) is the stamp card. Hero size and look stay as D-036 A; only the stamp row leaves.
- **Ctx:** qa Q1 ("1 score").
- **Options:**
  - a) drop the gift stamps
  - b) caption each counter (tried @1116, still confusing in r3)
  - **c) hero = streak only (star + week + next-milestone bar), stamps + rank go to the Stempeluhr pane and My Capital** (picked)
- **Prev:** D-036 A (amended).
- **Ck:** shot `hero_tiers` · stamp card in `mine` (C2 · amended by D-061: mine = LEVEL + bar, stamps i th Stempeluhr)

### D-044 @1119 · 📖 Double-tap turned the page by side (left back, right forward) · Superseded by D-057
- **Y:** It matched the one-tap edge zones (left back, right forward), so one mental model. No always-on peek (the D-022 pill was removed @1116 as distracting).
- **Ctx:** You said "read book: add hint, double tap = next/prev page". D-022 had double-tap = always forward. Accepted by you @1119 (scrap).
- **Scope:** The side came from the x of the double-tap (paper) or from the last finger-down on the book (passage; VerseView has no position). Hint = folio line + 📖 chip pill. Swapped @1120 by D-057 (tap = turn, double-tap = menu).
- **Alt:** Double-tap always forward + left-quarter tap for back (rejected: you asked for previous too) · hint pill on every chapter open (rejected: distracting).
- **Prev:** D-022 (amended).
- **Ck:** 👀 qa_1117 L9

### D-043 @1118 · 🔒 New reading plans unlock step by step, as bonus levels, not a paywall · Accepted (🦠 qa_1117 Q10 and Q12)
- **Y:** Hooked variable reward plus progress gates (ch. 4). Using the best-ever streak means a broken chain never re-locks a plan (D-014 kindness); feast and lucky unlocks are stored and never taken back.
- **Ctx:** r4: "more plans, unlocked later (+ DEV)". Q12, your words: "timeline: 3 awards or 1-3-5 plans or streak 20 · like a bonus easter egg = random reward · + 1 holiday/xmas present".
- **Scope:** `Plan.lock` = any one of {plans · orden · streak (best ever) · feast gift · lucky 1-in-5 per Amen day after N days} (rank was added by D-063). A locked plan is a 🔒 mystery card at the end (no title, only how it opens). Opening it shows a 🎁 dialog in the reward queue. The DEV switch opens all, without fanfare.
  - 6 plans: 💰 reich (1 plan) · 🎓 grundkurs (3 badges) · 🏛️ faschismus (3 plans, bridges only — Vol. 1 never names it) · 🛵 gig (🎲 lucky after 10 days) · 🌍 erde (streak 20) · 🎁 weihnachten (Christmas gift, 3 days)
- **Alt:** All open (rejected: no discovery) · fixed path (rejected: less surprise) · paid unlock (never).
- **Ck:** `logic/PlanUnlock.kt` · `PlanUnlockTest` · `data/plans_extra.json` `lock`

### D-042 @1118 · 🏛️ Each reader stays on the plan cut they started; every shipped cut is archived · Accepted (🦠 qa_1117 "do the plan versioning")
- **Y:** Bumping automatically means nobody can forget it, and people in the middle of a plan never see a different day.
- **Ctx:** DayLog stores plan days by index, so any re-cut (R1 🟡 wertform) would have shifted everyone mid-plan.
- **Scope:** `data/plan_versions.json` = every cut ever shipped (frozen days incl. Andacht) · build.py bumps `ver` automatically when a plan's verse ids change · plans.json ships the `old` cuts · `Prefs.planVer` is set at start (null = v1) · an old cut skips index-keyed translations (EN fallback).
  - First use: wertform v2 = cut at Marx's sub-section heads (8 days, none starts mid-argument) · jahr text "~10 min" became "~5 min" (text only, no re-cut).
- **Alt:** Migrate DayLogs by verse id (rejected: fragile) · freeze plans forever (rejected: no fixes).
- **Effects:** Plans can be fixed and re-cut freely. Every change to a plan's verse ids must commit `data/plan_versions.json` with it (test_bin fails otherwise).
- **Lock-in:** Readers' progress is stored as (plan, version, day index); dropping the archive would move people to the wrong day.
- **Ck:** `bin/build.py versions()` · `test_bin.PlanVersions` (incl. archive vs. plans.json) · `PlanUnlockTest.daysFor`

### D-041 @1116 · There is no Werkbank tab: Circles stays, and the Hooked entry stays in the top bar · Accepted (🦠 qa_1116 Q8 revised)
- **Y:** 6 tabs are too many (Material 3 maximum is 5). Circles comes alive once Matrix is tested (later). A 🪝 at the top is a bit odd, but accepted.
- **Ctx:** qa_1116 D5 proposed a "Werkbank" bottom tab (Hooked notes + tools). Your first Q8 answer was b (replace Circle); you revised it the same day.
- **Scope:** 5 tabs stay (Today · Plans · Read · Circle · My Capital).
- **Alt:** Werkbank replaces Circle (rejected: Circles has a future) · a 6th tab (rejected: crowded).

### D-040 @1116 · 📖📜 The reader has two modes, pages and endless scroll, and the feed left Home · Accepted (🦠 qa_1116 Q4 and Q7)
- **Y:** You want both tried before picking one design (Fable spec after that round).
- **Ctx:** The endless feed lived at the end of Home (D-024), which fought the "daily ≤ 2 min" goal. Your r2: Read = 2 modes, Home ends at the Marxoskop.
- **Scope:** Toggle chip in the chapter's slim head (D-031 b) · remembers the last mode (Prefs `read_scroll`) · Home has no feed tail.
- **Alt:** A Settings toggle · a choice on first open (rejected, Q7 a).
- **Ck:** `ShotsTest.zFeed` (`chapter_scroll`) · `ReadScreen.kt` ChapterScreen
- **Note:** 📜 was `ReadOnFeed` from the current page; since @1120 (#200) it is `ScrollBook`, a lazy list over the whole book that scrolls both ways and keeps the page when you switch modes.

### D-039 @1116 · ☭ The swoosh marks a finished plan day; the quote Amen gets a small ✓ pop · Accepted (🦠 Q9 b)
- **Y:** The plan day is the real effort, so it gets the big reward; the quote tap is cheap, so it stays small.
- **Ctx:** D-034 b (swoosh = rare) plus QA r2 `4708ab7` turned "Day complete!" into a ✓ pop, so the hammer and sickle never showed (a bug). Your words: "finish the day's read plan, then boom".
- **Scope:** "Day complete!" = ☭ swoosh (full stamp card = confetti instead) · quote-of-the-day Amen = ✓ pop (full card = confetti).
- **Prev:** D-034 (amended).
- **Ck:** `TodayScreen.kt` `amen` + plan Button

### D-038 @1114 · 🆕 Updates are announced at once; browser installs ask first, with an opt-in to auto-install · Accepted (🦠 @1114); default OFF superseded by D-078 (ON, @1122), back 2 OFF by D-083 (@1126)
- **Y:** You see the update and decide (consent). Obtainium users: their own background update may still win, and then our ping is moot (same version, no re-nag).
- **Ctx:** You deployed 1114 and DEV (1113, Obtainium) showed nothing ("app doesnt show UPDATE popup"). The Obtainium path waited 8 h (GRACE_H) and the worker ran about daily, so nothing was visible for hours.
- **Scope:** Your words "do notification immediately": GRACE_H dropped, plus one OneTime check on every app start (WorkManager, network) next to the daily one. Your words "browser apk selfupdate should ask user … or they select autoupdate in settings": `Settings.autoUpdate` default OFF = notification, tap = UpdateDialog (1 confirm) · ON (Settings row, browser installs only) + Android 12+ + we are the installer = silent (D-023 path).
- **Alt:** Keep the grace period (rejected: you couldn't see it work) · silent by default (rejected: you want to be asked first).
- **Prev:** D-023 (amended).
- **Ck:** `UpdateWorkerTest` (obtainiumNotifiesAtOnce · autoOffAsksEvenIfWeCouldGoSilent · weInstalledOurselvesIsSilent with auto) · phone: deploy B, notification within about 1 min of opening the app

### D-037 @1114 · The omm-api image ships without pip · Accepted (@1114)
- **Y:** No pip means nothing to patch, for good. The app is stdlib only and never calls pip.
- **Ctx:** The first nightly live sweep (run 935, 03:15) failed: trivy = 0, the red one was **pip-audit**. The base `python:3.12-alpine` bundles pip 25.0.1 with 6 advisories (PYSEC-2026-1795 · 1796 · 2875 · 2876 · 196 · 3721, fixed in ≤ 26.2).
- **Scope:** `server/Dockerfile` uninstalls pip, removes `ensurepip` (the same pip as a wheel) and has a build-time guard (`! import pip`). The nightly caller keeps `pip: true` (the template skips with a warning when there is no pip, so the audit comes back by itself if dependencies ever land).
- **Alt:** `pip install -U pip` (rejected: needs PyPI at build time and goes red again on the next pip advisory) · `pip: false` in nightly.yml (rejected: hides the finding, pip stays in the image).
- **Ck:** local build: `pip` not found · `/v1/health` ok · trivy 0.72.0 (CI flags) exit 0 · CI canary green · live after ops rebuilds `/srv/omm-api` (ops-owned, SERVICE.md)

### D-036 @1113 · Today keeps its original hero (version A) · Accepted (🦠 @1116, A)
- **Y:** You chose "A (smaller)" after trying A and B on one DEV build.
- **Ctx:** You said "landing should fit verse + streak widget + read-plan button"; the hero (star 92 + week row + stamp row + rank) plus the card pushed the plan entry below the fold. @1114 you asked "which is which? show me" (mockups `d036_all.png` a · b · c). @1115 (via M8): "as it was before, or bigger", so compact (a) and collapse (c) were out, and A/B went on one DEV APK for friends (⚙️ "🧪 Today hero", DEV only: A = pre-ds hero, pixel-same · B = bigger: star 124, headline 30, week + stamps fill the width; shots `priv/img/d036/hero_ab.png`).
- **Options:**
  - a) compact hero 120dp (star 48 + 7 day dots + Tag "☭ 3/10"), full stamp card in My Capital (crew's first pick: the only one that fits both screen sizes by budget, 412×915: 599 of 730 · 360×760: 542 of 592, and keeps the card big)
  - b) keep the hero, shrink the quote card (rejected: a smaller quote = worse share image match)
  - c) hero collapses on scroll (rejected: nothing fits before the first scroll)
  - **A** = the pre-ds hero (picked @1116 via M8 after #101)
- **Scope:** A is the only hero; the toggle, B, Prefs `hero_ab` and `ShotsTest.hero` were dropped (git: 384cbab). L1 Today unblocked.
- **Ck:** `ShotsTest.hero` (hero_a + hero_b, removed after the pick) · Prefs key `hero_ab` (old abc picks don't leak)
- **Note:** D-029 to D-036 (@1113) are the design system (you decide, crew pick = first option). Spec: [design_system.md](design_system.md) § 0 has the same list as a table. @1114: D-029 + D-030 accepted, so L0 was built (`ui/ds/`) · D-031 to D-035 accepted by you @1114 · D-036 = A by you @1116.

### D-035 @1113 · 🔊 Three tiny sounds exist, off by default · Accepted (🦠 @1114, b, "sure lez try", lane L6) · built @1129 (#444, crew BL)
- **Y:** Haptics come first: 90 % of the feel for zero assets. Sound is opt-in (reading in bed or on a train); a surprise noise means an uninstall.
- **Ctx:** qa R1: "Duolingo-satisfying".
- **Options:**
  - a) none, haptics only
  - **b) page rustle · stamp thud · badge chime (≤ 300 ms), 1 Settings switch, default off, follows the ringer** (picked, later lane L6)
  - c) on by default (rejected: surprise noise)
- **Ck:** Settings switch · no audio focus taken · APK grows < 100 KB
- **Built @1129 (#444):** `bin/sounds.py` synthesizes all 3 (numpy noise + sines, seed 1867 ➡ same bytes; no sample library = no licence Q) ➡ `res/raw/snd_{rustle,thud,chime}.ogg` (Vorbis 22 kHz mono, ~4 KB each, 12 KB total) · `ui/Sound.kt` = SoundPool (sonification, no focus) · plays only w ⚙️ "🔊 Sounds" on (`Settings.sounds`, dflt false) AND ringer normal · map: 📖 page turn (not open, not 📜) = rustle · daily Amen `Fx.Check` = thud · `Fx.Big` + new badge dialog = chime · Ck: `SoundTest` 4 (gate table · off = silent · vibrate = silent · pref mirror · real turn = rustle, open = none) + `SoundHostTest` 2 (th map: Check = thud · Big + NewOrdenDialog = chime · Krise quiet) + `test_bin Sounds` (3 files · < 100 KB · ≤ 300 ms · stable bytes) · 🦠 ear = todo 👀.

### D-034 @1113 · The daily Amen gets a ✓ pop; the sickle swoosh is rare · Accepted (🦠 @1114, b)
- **Y:** A variable reward (Hooked) needs rare to differ from daily. D-004 calm. Your QA: you want it satisfying, not slow.
- **Ctx:** The 2.3 s swoosh every day plus the Orden dialog after a fixed 2600 ms wait made the daily tap feel long, and rewards collided.
- **Options:**
  - a) as it was
  - **b) daily = CheckPop 1.2 s + 📳 · swoosh + confetti only on rank-up, full stamp card or plan done · 1 celebration at a time (queue)** (picked)
- **Scope:** Your words @1114: "lez try b. not everyday (variable reward!!!), add to hooked mode". So there is one HookNote (Hooked mode on) at the rare swoosh: "this one is rare on purpose = variable reward (Hooked ch 4)". Lanes L5 (Fx queue) + L1 (Hooks.kt).
- **Ck:** `Fx.kt` queue · test: 2 rewards in the same tap are shown one after the other, no fixed delay

### D-033 @1113 · The book font was the system serif, with a bundled face as a later trial · Superseded by D-058
- **Y:** 13 languages incl. ar · hi · bn · ur · zh: a bundled face covers 3-4 of them and the rest falls back, which gives 2 looks. The APK was already 29.7 of about 30 MB. Option b was a trial for after the system font landed (a 1-token swap).
- **Options:**
  - **a) system serif (Noto Serif)** (crew pick)
  - b) bundle Literata or EB Garamond (OFL, +0.3-1 MB, Latin + Cyrillic only)
- **Scope:** Your words @1114: "try b! maybe ab-test / compare". Plan: L6 bundles one face (Literata vs EB Garamond), side-by-side shots `chapter` ×3 (system · Literata · Garamond) for you to pick, then maybe a Settings toggle as a self A/B; non-Latin languages keep the system serif. Accepted as b 🧪 @1114; built as Literata in D-058.
- **Ck:** (at the time) no `res/font` · `OmmType.book*` = `FontFamily.Serif`

### D-032 @1113 · 🌙 A dark theme "Nachtschicht" exists as tokens, follows the system, with a Settings toggle · Accepted (🦠 @1114, c "C!") · wiring not built yet (L6: `MarxDarkScheme` unused @1122)
- **Y:** Night readers are real (a NIGHT hero already exists). Tokens cost nothing now and keep hard-coded colours out (guard). Wiring needs its own QA round (shots ×2), so not in the first pass.
- **Options:**
  - a) light only
  - b) follow the system (crew pick, L6)
  - **c) b + Settings toggle (light · dark · system), default system** (picked, lane L6)
- **Ck:** `Tokens.kt` has both schemes · `Theme.kt` uses light until L6

### D-031 @1113 · 📖 In a chapter the reader has a slim paper head and no bottom navigation · Accepted (🦠 @1114, b as a trial)
- **Y:** About 100dp more page, the page becomes the screen, and the exit stays visible.
- **Ctx:** qa D2 "book look: old · worthy · holy". The red top bar and lavender navigation framed the page as an app, not a book. Your words @1114: "not sure which is which · try b · but immersive maybe", so b was built in L2, c stays 🧪 (mockups `d031_all.png` a · b · c), re-ask after phone QA.
- **Options:**
  - a) as it was
  - **b) slim paper head (back · chapter · 💬 N), bottom navigation hidden, status bar = page colour** (picked)
  - c) full immersive, tap = toggle chrome (rejected: tap is taken by the verse menu and the double-tap turn of D-022, and the exit would hide)
- **Ck:** shot `chapter`: no NavigationBar · back works from a deep link

### D-030 @1113 · There are 5 button kinds, tonal pills with a press edge on the one big button · Accepted (🦠 @1114, A+)
- **Y:** Round means tappable. The press edge + 📳 makes the daily tap satisfying (qa R1) without making every button loud.
- **Ctx:** You called the old buttons "clunky-generic-microsoft98style" and wanted 2-3 mockups. r4 sweep #7: 7 button looks mixed. You picked by eye from the rendered gallery (`62be257`: now · A · A+ · B · C).
- **Options:** (mockups in design_system.md § 5)
  - **A+ = A pill tonal + B's 4dp press edge on Primary-L only** (picked; crew pick)
  - A pure (calm, but the one daily button felt flat)
  - B letterpress everywhere (loud, and r8 breaks round = tappable)
  - C rubric (text + red rule; rejected: weak affordance for the daily Amen)
- **Scope:** Primary (red pill, L 52 / S 40, max 1 per view) · Tonal (blueTint pill) · Text · ActionItem (icon + label, Circle / Bare) · Chip (Choice / Suggest) + singletons (★ · Switch · MoreChip · CountChip · DogEar) · no outlined buttons, no emoji in labels.
- **Ck:** L0 @1114: `ui/ds/Buttons.kt` (Primary L/S · Tonal · TextBtn · ActionItem · singletons) + `Chips.kt` · `ds_gallery` shot · `DesignGuardTest`: M3 `Button(` / `OutlinedButton(` / `TextButton(` / `AssistChip(` / `FilterChip(` outside `ui/ds/` = baseline, down to 0 by fan-in

### D-029 @1113 · 🎨 The design system has one source of truth, tokens in ui/ds/, and a ratchet guard · Accepted (🦠 @1114, as written)
- **Y:** Every rule answers a QA line (qa D2 book look · D6 voices · D7 buttons · r4 #7) or a measured failure (gold text contrast 1.6 · 5 of 9 plan accents < 4.5 · `Color.Gray` 3.1).
- **Ctx:** M8 order (from you): one spec for buttons · navigation · type · colour · space · components · motion. Before: 21 text sizes · about 60 hard-coded colours · 9 radii · `Theme.kt` filled 8 M3 roles (the rest = lavender defaults).
- **Scope:** Spec = [design_system.md](design_system.md). Rules: 3 materials (paper · ink · cloth-blue) + red = act · gold = earned · round = tappable, rectangle = container · serif = Marx, sans = app + people · chrome = vector icons, emoji = content · flat (only the quote card lifts) · 9 text sizes, sentences ≥ 14sp · 4dp grid · 5 radii · 5 voices (**my bubbles are blue, not gold**) · plan accents = stripe / disc / tag only, titles ink. The guard also counts `TextButton(` (the spec listed 4 M3 buttons; `TextButton` is the same drift, ds `TextBtn` replaces it); the ratchet is strict both ways: a lower count must lower the baseline in the same commit.
- **Alt:** Restyle screen by screen without tokens (rejected: it drifts again, which is how we got here) · a ready M3 theme builder palette (rejected: loses paper + rubric).
- **Ck:** `DesignGuardTest` baseline only goes down (L0 start @1114: `Color(0x` 48 · `.sp` 174 · `RoundedCornerShape(` 33 · buttons/chips 48) · lanes L0-L5 in design_system.md § 12 · ⚠️ overlaps D-015 (Amen to snippet bottom, unbuilt) = lane L1

### D-028 @1113 · 🏛️ Verse ids may move; a recorded map moves pipeline data and users' marks with them · Accepted (@1113)
- **Y:** Fix the data at its source, not with a display hack. The German text is the stable identity across splits.
- **Ctx:** M8 follow-up (you said "Go"): a typo in the German source ("FÜFNZEHNTES KAPITEL") put the opening of chapter 15 into chapter 14 (14,37-39), and chapter 15 ids ran on from 15,40. Fixing it moves 30 ids, and users' 🔖 ✍️ and progress must not break.
- **Scope:** split.py `TYPOS` alias + guard (a section anchor with a new chapter resets the paragraph count) · moves = same German text, unique, so `data/id_moves.json` is cumulative (chains composed) · the same run renames ids in rank · andachten · i18n q · i18n_full v (no LLM re-run) · build.py copies `id_moves.json` to assets · the app's `data/IdMoves.kt`: on AppVm start, if moves.size > Prefs `id_moves_done`, one Room transaction renames Mark + ReadLog (collision = merge) · DayLog holds plan indices, so it is untouched.
- **Alt:** Keep the wrong ids forever (rejected: chapter 15 would start at "15,40…", wrong footnotes) · an alias table in the app only (rejected: two id systems).
- **Effects:** Re-splitting the book is safe; marks and reading progress follow the text.
- **Lock-in:** Shipped apps migrate from `id_moves.json`; the file must stay cumulative forever, or older installs lose their marks.
- **Ck:** `IdMovesTest` (Robolectric + in-memory Room + the real asset map: 4 tests: map dead to live ids · marks/reads follow · merge · runs once) · `bin/test_bin.py` · 1868 verses, 92 Andachten + ⭐288 kept (@1113 · 1867 / 93 @1122)
- **Note:** (about D-024) v1 `drop_toc` cut "toc to next heading", which ate chapter 17's 3-paragraph intro; now only contiguous toc/index lines are dropped. align: name anchors (EN mid-sentence capitals vs. DE text + cited footnotes) + length may match text+footnotes (Moore/Aveling inline long footnotes), so 13,120-125 are exact. Churn: 34 verses, sampled = fixes (V3 · 8 · 14 · 22 · 23).

### D-027 @1113 · 🤖 Curated plans live in data/plans_extra.json; "Ludditen & KI" pairs chapter 13 with new "Und heute?" bridge texts · Accepted (@1113)
- **Y:** A bridge is its own field, not an Andacht (an Andacht is an LLM devotional, a bridge is an authored argument). The Kapital text stays untouched by construction.
- **Ctx:** QA @1112: "add a luddites read plan and link directly to AI · explaining text new, bible text original" (R4) · big round #6.
- **Scope:** build.py `extra_plans()` appends hand-curated plans (verse ids only; an unknown id fails the build) right after the flagship · PlanDay `xd`/`xe` = the Today box "💡 Und heute?" + "new text — Marx's paragraph above is the original" · 7 days: 13,73 Aristoteles · 13,62 · 13,110 · 13,124-125 Ludditen · 13,127+130 · 13,165 "an sich vs. kapitalistisch angewandt" · 13,144 · Marxoskop "KI & Maschinen" leads to a card, a confirm, then `startPlan("ludditen")`.
- **Alt:** LLM bridges via andacht.py (rejected: the local model makes Marx errors) · only a new Marxoskop card (rejected: one-shot, no habit).
- **Ck:** `BigRoundTest.ludditesPlanIsKap13WithBridges` · other languages showed the EN bridge until translate.py learned xd/xe (fan-in)

### D-026 @1113 · 🔓 Hooked mode unlocks after 7 reading days or the first finished plan, with its own badge and animation · Accepted (@1113)
- **Y:** Total days, not streak (D-004 no anxiety). The dialog names its own trick (honest Hooked). The Settings bar is a goal gradient.
- **Ctx:** QA @1112: "hooked mode only after 7 days or first read plan, animation/award 'unlocked!'" · big round #5.
- **Scope:** `Orden.HOOKED` 🪝 "Hinter den Kulissen" (`hookedUnlocked`: dates ≥ 7 or plansDone ≥ 1) · MainActivity: HOOKED new = `HookedUnlockDialog` first (padlock wiggle, shackle opens, 🪝 drops + 📳 + confetti, button "Einschalten" = testMode on) · Settings: locked row + days left + bar until earned · already on = stays on.
- **Alt:** Hide the row until unlocked (rejected: no curiosity) · a 7-day streak (rejected: anxiety).
- **Ck:** `BigRoundTest.hookedUnlocksAfter7DaysOrFirstPlan` · shot `settings_2` = 🔒 row

### D-025 @1113 · 📜 After today's snippet comes an endless feed in book order, loading by itself · Accepted (@1113, v1)
- **Y:** Book order gives context (plans jump around). Break cards keep D-014's honest tone. The Marxoskop stays above it, reachable.
- **Ctx:** QA @1112: "after finishing the snippet, continue for the motivated, endless feed, hooked". You answered Q3: auto-scroll like Instagram. r4 #6: plan verses were text walls · big round #3 + #4.
- **Scope:** `VerseView(preview = true)` with `snippet()` cut at a sentence end ≤ 320 chars + pill "weiterlesen ▾ · noch ~N Min." (🔊 reads all) · Today: plan verses + feed use it · after "Tag geschafft", `ReadOnFeed` at the tail of Home: passages right after today's last one in BOOK order, 3 per load when ≤ about 1800 px are left (no tap) · chapter % bar · "⬇ gleich: »…«" teaser · ☕ break card every 10 · scrolled past = `vm.read` (Read % + badges), NOT plan days (D-011).
- **Alt:** LazyColumn rewrite of Today (rejected: big hot-file churn) · a "weiter" button (rejected: your Q3) · the plan's next day (rejected: breaks D-011 continuity).
- **Ck:** `BigRoundTest` snippet/feedStart · shots `feed` `feed_2` · ⚠️ (v1) it loads a bit ahead, so "read" marks passages before they are fully seen
- **Note:** The feed moved into the reader's 📜 mode (D-040) and was replaced by `ScrollBook` @1120 (#200).

### D-024 @1113 · English reader data comes from the pipeline: align.py drops the chapter TOC, splits merged paragraphs and takes section titles from marxists.org · Accepted (@1113)
- **Y:** No hand edits. Plans and scores stay unchanged (German text identical, plans.json byte-equal); full_xx is untouched.
- **Ctx:** r4 sweep #3 (German section titles in EN + "no English paragraph here") and #4 (chapter 1 page 1 = TOC as body text) · big round #1 #2.
- **Scope:** `drop_toc` (`<p class="toc">` to the next heading; also fixed the first verses of chapters 3 · 13 · 15 · 23) · `split_en`: a k-1 bead is cut into EN sentences by DE length share (199 down to 11 verses without EN) · a `Heads` stack per EN paragraph gives verse `en_head`, then build.py `en_sec_titles` (innermost label match 'a)' = 'a.' · 'IV' = '4', else the EN chapter title for DE chapters 4/24) writes verses.json `ste`, which `secTitle()` uses (DE = st, else ste).
  - @1117 (11, then 7, then 0 gaps): a sentence can end after a closing quote · `Mr.`/`Dr.`… don't end one · `PIN` (DE id to EN opening) for DP mis-beads (13,58 · 20,13) = the only hand-given hints · 🏷️ labels (`[95]` · ch. 23 "12. Worcestershire.") are their own EN and never eat the body's first sentence · too few sentences = cuts at ; / : then the longest paragraph · tables keep "all on the first".
- **Alt:** LLM-translate the DE titles (rejected: the Moore/Aveling wording exists) · an override table (rejected: drifts).
- **Ck:** `bin/test_bin.py AlignEn` · `ContentTest.englishReaderData` (0 blanks; all 90 DE titles have EN) · ⚠️ known: 13,122-125 EN shifted about 1 paragraph (pre-existing DP slip) · the DE split typo "FÜFNZEHNTES" put chapter 15's opening into chapter 14 (fixed later by D-028)

### D-023 @1113 · 🆕 The updater acts by installer: Obtainium gets poked, self-installs go silent after the first · Accepted (@1113), phone test pending
- **Y:** Friends need 0 taps from the second update on. Obtainium keeps its job: we don't install over it (it declares ENFORCE_UPDATE_OWNERSHIP, which would add prompts).
- **Ctx:** You had Obtainium background updates on, but always beat its 6 h interval (deploy, reload, update by hand = the same friction as the website). Your words: "use Obtainium if it's there, else the website apk". A 6 h delay is fine for users.
- **Scope:** `Update.Via` from the installer of record: OBTAINIUM = notify only after `GRACE_H` 8 h on the same version, tap = `obtainium://refresh?id=<pkg>` (Obtainium wiki deep link; no link can INSTALL) · SELF = PackageInstaller session (not ACTION_VIEW), so WE become the installer of record, then Android 12+ + `UPDATE_PACKAGES_WITHOUT_USER_ACTION` lets the worker install silently and `UpdatedReceiver` posts "✔️ X installed" · the first self-update or < 12 = 1 confirm · STORE = nothing.
- **Alt:** Install over Obtainium installs ourselves (rejected: ownership prompt + 2 updaters fighting) · Shizuku (rejected: setup for friends) · a daily nag for Obtainium too (rejected: noise, its background update mostly wins).
- **Prev:** D-021 (amended). D-038 later dropped the grace period.
- **Ck:** `UpdateWorkerTest` 8 (9 since D-038 · per installer · grace · silent · fallback) · `UpdateTest` via/silentRule · DEV Settings "🧪 bg update check now · installer: X"

### D-022 @1113 · 📖 Double-tap turned the page, the dog-ear turns it, and the first chapters showed a hint · Superseded by D-044
- **Y:** Three cues (motion · object · words) without a tutorial screen. Outside the book (Today) there is no double-tap, so a tap reacts at once.
- **Ctx:** QA r5: you found page turning by accident ("NICE"), so it needed discovery. Your words: "double tap = turn page, drop bookmark-via-double-tap".
- **Scope:** `LocalPageTurn` (ChapterScreen) fed by VerseView `onDoubleClick` + paper `detectTapGestures` · `DogEar` bottom-right (tap = turn) · until 3 own turns (`omm_ui` SharedPrefs "turns"): the page lifted 2× + pill "swipe or double-tap" for about 6 s · 🔖 = verse menu only. Amended by D-044, swapped by D-057, hold changed by D-065.
- **Alt:** HorizontalPager with dots (rejected: loses the spine-hinged turn) · persistent ‹ › buttons (rejected: clutter on the "pure Marx" page).
- **Ck:** (at the time) `ui/ReadScreen.kt` TURN_HINT · DogEar · VerseView `onDoubleClick` = turnPage

### D-021 @1113 · 🆕 Hand-installed APKs update themselves: a daily check, a notification, then download and install · Accepted (@1113), amended by D-023
- **Y:** The same debug key installs over the old app, so data stays. If the installer is Obtainium, F-Droid or Play, skip (they update themselves). lib.sh already writes the apk + sha256.
- **Ctx:** QA r5 🔑: friends install the APK directly and must never sit on a stale version. Audit: only `Update.check` on app start, then a Today banner that opened the web page (manual download). DEV: a Changelog line "Obtainium" only. No background check, no notification.
- **Scope:** `notify/UpdateWorker.kt` WorkManager, daily (network): `Update.check` on the app's own channel (`.dev` = `<web>/dev/version.json`, else `<web>/version.json`), notification "🆕 X is out" (a new version at once, the same one again every 2 days), tap or Today banner opens `UpdateDialog`: download the `apk` from version.json (plain name only, sha256 checked), `ACTION_VIEW` the apk via FileProvider (`REQUEST_INSTALL_PACKAGES`; first time: the "allow this source" page, which resumes by itself) · on failure: the web page.
- **Alt:** PackageInstaller session API (rejected at the time: more code, same system dialog) · in-app silent install (impossible without device owner) · Obtainium for all (rejected: friends won't).
- **Ck:** `UpdateTest` (parse · channel · nag · sha · installer) + `UpdateWorkerTest` (Robolectric, fake version.json: notification, no repeat, older = silent) · manifest REQUEST_INSTALL_PACKAGES

### D-020 @1113 · 👥 Mitlesen is always on, and the name lives only in Settings, labelled "Name" · Accepted (@1113)
- **Y:** Your call: one place to change identity. It is still an anonymous daily token (D-005); the UI just says nothing about it now.
- **Ctx:** QA r5: "remove the Mitlesen/read-along option and its text (always on)" · "label just 'Name'" · sweep #8: name field on Settings + Kreis (+ comments sheet).
- **Scope:** `Settings.community = true` (an old stored "off" is ignored) · Settings Name field (D-016 prefill + save on blur stay) · Kreis + comments: `WritesAs` line "you write as X · change: ⚙️".
- **Alt:** Keep the switch (rejected by you) · a name field everywhere (rejected: 3 fields drift).
- **Prev:** D-005 (the switch) · D-016 (the label).
- **Ck:** no `vm.setCommunity(` caller in ui/ (th VM fn `AppVm.setCommunity` itself is left, dead) · `nameLabel()` = "Name"
- **Note:** (about D-017) QA r5 amended the note editor: no ★ (only the app-wide close elsewhere) · ANY short tap while open = close (save if changed, blank = gone), and the tap is eaten (it can't toggle the action row) · the 👥 chip is exempt · look = `NoteBubble` (side ruler · ✍️ icon · blue tint · sans), later replaced by the D-054 card.

### D-019 @1113 · 📸 Screenshots are made headless with Robolectric native graphics · Accepted (@1113)
- **Y:** The real app, real Compose, 20 s, no device. It catches overlaps and stale copy before your phone does.
- **Ctx:** Your r4: "design keeps slipping through, compare screens side by side". No /dev/kvm on tow, so no emulator; phone screencaps are private (memory).
- **Scope:** `test/…/ShotsTest.kt` drives the real MainActivity (tabs · chapter · verse menu · note · settings · In book) + cardBitmap variants into `app/build/shots/*.png`; skipped in a normal `testDebugUnitTest`.
- **Alt:** Emulator (no KVM) · Paparazzi (library modules only) · Roborazzi (extra plugin, same engine).
- **Ck:** `./gradlew testDebugUnitTest --tests '*ShotsTest*' -Pshots` · ⚠️ Robolectric fonts: newer emoji (🪝) render as tofu, ignore

### D-018 @1113 · The reader has no share: the verse menu is listen, bookmark, note and copy · Accepted (@1113)
- **Y:** Read stays pure Marx; sharing lives on the Today card (Karte teilen · App teilen).
- **Ctx:** QA r1: "2 boxes in each other look weird · drop sharing here?" · r4: "remove share from the Read page" · r4: "Listen on the LEFT".
- **Scope:** Removed the verse-menu Teilen (also on Today's plan verses, which use the same menu) and r3's 2 pills at the page end · `CardDialog` + `LosungPopup` deleted (dead) · 🔊 first in every action row.
- **Alt:** Keep verse share on Today plans only (rejected: 2 different menus) · 💬 you may want it back.
- **Ck:** grep `CardDialog` = 0 · VerseView action order

### D-017 @1113 · ✍️ Writing on the book is one pattern: a passage's ✍️ Notiz, inline, with a 👥 chip to also post it · Accepted (@1113)
- **Y:** One entry, one composer, privacy = one toggle, and the comment keeps its passage reference.
- **Ctx:** r4: the upper "Notiz" and the lower "comment on this page" were the same function with 2 looks, so merge. Note editor: tap outside = save, empty = cancel, small X, no Save/Cancel words.
- **Scope:** Removed the page-end "Mitreden" button · inline editor: tap outside (root watcher `tapOutsideNote`) = commit · ★ (CloseButton, app-wide close) = discard · blank = no note / note gone · with Mitlesen on, the chip "👥 auch im Lesesaal posten — als <name>" posts "¶ <id> — text" to the page's room · reading others = 💬 N in the running head, which opens the sheet.
- **Alt:** 2 buttons side by side in the menu (Notiz · Kommentar) · a Matrix field for the verse id (later, if threads per passage are wanted).
- **Ck:** VerseView `NoteFocus` · ReadScreen has no OutlinedButton · ★ not ✕ = the r1 rule "red star closes" — 💬 you said "small X"

### D-016 @1112 · The public name is prefilled with a random comrade name and saves on blur · Accepted (@1112), label superseded by D-020
- **Y:** Your r3 ask. The label fit D-014's reading-room theme. No Lenin, Stalin or Mao (D-014: a lens, not a regime).
- **Ctx:** QA r3: the "Your name" label was dull, an empty field is friction, a Save button is an extra step.
- **Scope:** Label was "Lesesaal-Name / Reading-room name" (now "Name", D-020) · prefill = a socialist thinker's first name + a movement year (Rosa 1871 …), 1 per app run · the Settings field saves on blur/Done only if changed.
- **Alt:** Genoss:in (gendered, party-ish) · Kampfname (militant) · Name / Username (generic): you could pick if you preferred.
- **Ck:** `nameLabel()` + `comradeName()` in `ui/Comments.kt` · `NameTest.kt`

### D-015 @1112 · The streak action is the easy Amen, placed under the reading snippet · Accepted (@1112), not built
- **Y:** Your words @1112: "its not the quote … its the actual book" and "Amen counts for the streak, keep it an easy action · investment = reading a bit".
- **Ctx:** The streak counted the quote Amen; the plan "done" looked meagre next to it (Mi). Options were a any day · b plan days · c hybrid. Amended @1112.
- **Scope:** Amen = the streak action and stays easy (1 tap, no read-gate or timer) · one place: the bottom of the reading snippet (remove the card + hover duplicate), so the investment (Hooked/IKEA) is actually reading a bit.
- **Alt:** a/b/c chip (rejected) · gate Amen on scroll or time read (rejected: friction).
- **Ck:** (after the build) Amen only in the read snippet · Amen button in `Cards.kt` = 0 · streak test

### D-014 @1112 · 🎖️ Orden became Abzeichen (badges), with a reading-room look in blue and gold · Accepted (@1112)
- **Y:** User feedback (Mi) via you: Orden felt too real-socialist and authoritarian, with ☭ everywhere.
- **Scope:** Rename + re-theme (reading-room look), positive reframes ("missed a day" tone out), the stamp gift = ☭, Marx = a lens, not a utopia. Amended @1112 (you): tone = positive and friendly, **nudging allowed** (a miss gets a kind nudge, e.g. a sad Marx) · no guilt, shame or loss threats.
- **Alt:** Keep Orden (rejected: alienates non-hardcore users).
- **Ck:** `grep -rn "Orden" ui/` = only enum/code names, UI text says Abzeichen/badges · `OrdenTest.kt` · nudge strings carry no blame ("verpasst" / "verloren")

### D-013 @1112 · 📉 The crisis badge needs 15 shakes · Accepted (@1112)
- **Y:** Mi: "needs more shakes".
- **Ctx:** The crisis medal was too easy.
- **Scope:** `KRISE_SHAKES = 15`.
- **Ck:** `logic/Orden.kt` KRISE_SHAKES

### D-012 @1112 · 🔊 There is one sober voice only · Accepted (@1112)
- **Y:** Mi and you agree the holy voices (Gottvater, Gott, Pfarrer…) are cringe.
- **Scope:** `Persona.picker = [NORMAL]`; the rest is hidden in code, not deleted · an old stored default becomes sober.
- **Alt:** Keep them as opt-in (rejected: clutter).
- **Ck:** `Persona.picker` in `ui/Share.kt` · `VoiceTest.kt`

### D-011 @1112 · 📖 A reading plan continues day by day, never repeats, and everyone starts in a default plan · Accepted (@1112)
- **Y:** Mi's feedback.
- **Ctx:** A real-user bug: the same page twice. The plan didn't train regular reading.
- **Scope:** `planIndex` continuity, a finished plan doesn't repeat, a default plan for all.
- **Ck:** `PlanTest.kt`

### D-010 @1031 · UI strings are written inline in German and English in the code; other languages come from translate.py · Accepted (@1031)
- **Y:** Your call: 13 languages and a lone developer.
- **Scope:** `T("de","en")` / `tr(..)` pairs in Kotlin (key = EN) are translated by `bin/translate.py --only ui` into i18n_xx.json · not translate_full for UI · one pass at fan-in.
- **Alt:** strings.xml per language (rejected: 13× by hand).
- **Ck:** `bin/translate.py --only ui` finds 0 new · only launcher/shortcut/tile names live in `res/values*`

### D-009 @1108 · Releases go to GitHub, Forgejo is the origin, and gh only fetches · Accepted (@1108)
- **Y:** The mirror carries tags to GitHub; ship.sh waits up to 120 s.
- **Ck:** `git remote -v` · `bin/ship.sh`

### D-008 @1107 · The DEV build stamps its version into the APK's first zip entry, so Obtainium sees updates · Accepted (@1107)
- **Y:** The root cause was measured.
- **Ctx:** Obtainium's default pseudo-version hashes the first 1 KiB, which was identical across builds, so it never updated.
- **Scope:** ommStamp + a deploy guard.
- **Ck:** `ref.md` (the trap is documented) · `bin/deploy.sh`

### D-007 @1107 · There is one dialog style (MarxDialog), and ☭ only closes · Accepted (@1107)
- **Y:** Your words: "windows look weird — frame colour, no frames, ☭ at odd spots".
- **Ck:** `ui/MarxDialog.kt` · no raw AlertDialog elsewhere

### D-006 @1105 · The repo is public under GPL-3.0, with priv/ git-ignored · Accepted (@1105)
- **Y:** ❓ am0 (no reason recorded). Accepted risk: GitHub keeps old SHAs reachable.
- **Ctx:** Friends need to build it themselves.
- **Scope:** Public GitHub am0ebe/oh-my-marx; the Hooked OCR is out of the tree and out of history.
- **Ck:** `.gitignore` priv/ · LICENSE

### D-005 @1103 · 👥 Community reading (Mitlesen) uses an anonymous daily token, on by default · Accepted (@1103), switch superseded by D-020
- **Y:** ❓ am0 (on by default was your call). Social proof (Hooked tribe) weighed against privacy.
- **Scope:** Counter + Matrix comments/Kreise, a switch-off in Settings (gone since D-020), not end-to-end encrypted (the UI says so).
- **Ck:** `data/Community.kt` · `Prefs.community` · 💬 the toggle's fate was an open question

### D-004 @1101 · 🔥 The streak has a 🕊️ Sabbath joker, and the stamp card counts total days · Accepted (@1101)
- **Y:** Streak anxiety: one miss leads to rage-quitting (notes.md § judgment).
- **Alt:** A plain streak (rejected).
- **Ck:** Prefs flag "sabbath" · `logic/Daily.kt` · `OrdenTest.kt`

### D-003 @1028 · 🏛️ The app is native Android (Kotlin + Compose), offline, with an optional server · Accepted (@1028)
- **Y:** It is a learning project, and friends sideload it.
- **Ctx:** One developer plus AI crew; friends get the APK directly, no store.
- **Scope:** Offline-first, the whole book in the APK. A server was added @1103, opt-in.
- **Alt:** none recorded.
- **Effects:** Everything works without a network; online parts (counter, Matrix, updates) degrade gracefully.
- **Lock-in:** All UI, logic and tests are Kotlin/Compose; a cross-platform rewrite would start from scratch.
- **Ck:** `android/` · the INTERNET permission is only for Community/Update

### D-002 @1028 · 📕 The book source is MEW 23 (German, public domain) and Moore/Aveling 1887 (English, public domain) · Accepted (@1028)
- **Y:** You own MEW 23, so page references match.
- **Alt:** DTA 1867 (rejected: CC BY-NC, different structure).
- **Ck:** `bin/fetch.py` · `ContentTest.kt`

### D-001 @1031 · 🌍 The UI languages are German and English, English by default (phone language if supported), German second · Accepted (@1031)
- **Y:** ❓ am0 (no reason recorded).
- **Ck:** `data/I18n.kt`

## ❓ open Qs
- ✔️ closed @1121 (#290 👀 diet): streak a/b/c ➡ D-015 Amen + D-045..047 · Mitlesen toggle ➡ D-020 (always on) · ☭ close btn ➡ D-007 + D-055 (★ V2) · streak widget "2 at start" ➡ D-045 (hero = streak only)
- ✔️ "share app" prompt aft streak/medal ➡ parked i th Hooked pass (D-074)
- later: Read = real book look + page flip · daily verse can't be turned off · Lesekreis progressive disclosure

## 🔍 drift (checked @1122, night #308 ➡ [night_1122.md](night_1122.md) § drift)
- @1122: Ck counts + spec § 14.3 fixed · open = 🦠 rows i night_1122 (D-025 status · D-053 shots · § 5 chips/btns · widget colors.xml) · @1112: none vs ✔️ Ds · note: Changelog.kt old release lines still say "Heilige Stimmen"/"Orden" = history, ok
