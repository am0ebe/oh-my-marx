# 📱 fon sesh @1223 — 1 sheet · ≤ 19 min · 1 DEV build (#679 + #693)
> 📲 **@1229 1st: DEV 1.2.5 = update proof** · DEV app ➡ banner ➡ Install ➡ Android asks ➡ yes ➡ Heute says "Update hat geklappt" ❓ · refused ➡ "Bericht schicken" (1.2.4 hs only "Details kopieren"), no uninstall
> 🟢 **@1226: go** · DEV build **1.2.4** is live w th right key ➡ DEV app (1212.1217) ➡ Install, no uninstall, data stays (tsted 1212.1217 ➡ new on an emulator, #747 [D-121](adr.md)) · only if 1223 / 1224 is on th fon (⚙️ ➡ Über): uninstall DEV once

_wh: evy open 🦠🧪 box fr [v1_checks.md](v1_checks.md) ⓪ + [todo_omm.md](todo_omm.md) 👀 + 🏔️ chat card, i walking order · + th 4 things this run changed_
_y: 17 boxes i 3 files = nvr done · 1 pass here = v1 off th plate_
_DEV build: **1.2.4** (live · CI 1780 ✅ · deploylog 261227 · = 1.2.3 + #775 notes rescue + ¶ th told th nxt ¶ · replaces 1224.0539: + 🔍 book search + #727 fixes + #730 key, boxes unchanged) · fon lang = Deutsch · th bot = side 2 o th chat (tow)_

- 🔑 tick wh works · sth off ➡ 2 words behind th box, go on · no need 2 finish i 1 go
- 🤖 at box 10: send th Kreis code 2 M8 ("omm buddy K7XQ2M") ➡ omm starts th bot (`bin/matrix_e2e.py --buddy K7XQ2M --time 20`) · done ➡ 🤖 `bin/matrix_e2e.py --cleanup buddy`

## ① install + Today (2 min)
- [ ] 🦠🧪 1 · DEV app ➡ banner / notif ➡ **Install** 1.2.0-dev.1224.0539 ➡ bar shows MB + time left ➡ opens · no "Was ist neu" popup again (seen 4 1.1.0) ❓
- [ ] 🦠🧪 2 · Heute: hero (top card) reads well · tap thru th 5 tabs = snappy, no slow fade (was 0.7 s) ❓
- [ ] 🦠🧪 3 · Heute ➡ quote card 🔊 "Vorlesen" ➡ plays th whole ¶ fr th book · no "KI-Stimme laden?" · "KI-Stimme · …" line under it ❓

## ② 🎧 book (5 min)
- [ ] 🦠🧪 4 · 📖 Kap 1 ➡ 🎧 ➡ "Eins. Die zwei Faktoren …" w a pause · page turns w th voice · turning by hand = smooth ❓
- [ ] 🦠🧪 5 · screen off ~1 min: no lag / wobble · lock screen ⏸ ⏩ (shows th nr) ⏮ · **tap th lock-screen notif ➡ opens th book** (was: jumped 2 Heute) ❓
- [ ] 🦠🧪 6 · swipe omm fr recents while it plays ➡ reopen ➡ 🎧 bar is back, ⏸ works (was: no bar, voice went on) ❓
- [ ] 🦠🧪 7 · 📖 ➡ chip 📜 = instant flip ➡ fling far down = smooth ➡ leave + reopen = same place · mode kept ❓
- [ ] 🦠🧪 8 · Pläne ➡ 🔊 ➡ bottom bar + lock screen show · stops aftr th day's last ¶ ❓
- [ ] 🦠🧪 9 · ⚙️ Sprache English ➡ 📖 Kap 1 🎧 ➡ "Load · 312 MB … in English" (load only if on wifi ➡ "Chapter 1. Commodities") ➡ ⚙️ back 2 Deutsch ➡ voice stops, 🎧 = DE book ❓

## ✂️ ③ 👥 Kreis ⬄ bot = skip, chat is out since 1.2.6 (#831, [D-130](adr.md))
- [ ] 🦠🧪 10 · 👥 ➡ "Kreis gründen" ➡ code ➡ M8 ➡ bot says hello + Amen aftr "Aktualisieren" ➡ write sth ➡ bot answers ❓
- [ ] 🦠🧪 11 · 😊 ➡ panel ➡ ✊ lands i th field · ➤ sends · 🖼️ ➡ a cam photo ➡ shows i th chat · looks ok? ❓
- [ ] 🦠🧪 12 · 📖 a ¶ ➡ menu 🔗 Link ➡ paste i th Kreis ➡ "📖 Kapital …" ➡ tap ➡ same ¶ opens ❓
- [ ] 🦠🧪 13 · 📖 Kap 8 ➡ a ¶ ➡ Notiz w "👥 auch im Lesesaal" ➡ 💬 Lesesaal sheet ➡ bot's note shows ➡ hold it ➡ **🙈 hide everything fr Genosse Testbot** ➡ gone · ⚙️ "🙈 Hidden: 1" ➡ show again ➡ back · keep th feature? (D-105) ❓

## ④ loose ends (2 min)
- [ ] 🦠🧪 14 · Signal / Telegram: tap `scagent.de/oh-my-marx/b/?v=13,105` ➡ passage shows · 📖 btn opens th app at that ¶ ❓
- [ ] 🦠🧪 15 · ⚙️ "Töne" on ➡ 2 page turns + Amen ➡ ok o too loud / cheap? ❓

## ⑤ ♿ a11y (#693 · 4 min)
- [ ] 🦠🧪 16 · Heute, top card: week row = dark discs + white letters now (was light discs, 2.3 : 1) · tap targets i ⚙️ feel th same · looks ok? ❓
- [ ] 🦠🧪 17 · fon ⚙️ ➡ Bedienungshilfen ➡ TalkBack an ➡ Heute: Marx-Kopf sagt "Heute, Schaltfläche" · Wochen-Punkte sagen th day + its state ("Montag, gelesen" · "‹today's weekday›, heute, noch offen") · Lese-Steuerung "Überschriften" springt Titel 2 Titel (Heute · Lesen · ⚙️) ➡ klingt richtig? (TalkBack aus: beide Lautstärke-Tasten 3 s) ❓
- [ ] 🦠🧪 18 · optional, 1 min: fon ⚙️ ➡ Anzeige ➡ Schriftgröße max ➡ Heute + 📖 a chapter ➡ nothing cut off th hurts? (tab labels + action labels stop growing at 130 % on purpose, D-112) ❓

## not on th fon (desk, ½ min each) ➡ [v1_gaps_1223.md](v1_gaps_1223.md) § 🦠 picks
- Impressum b / a / c · read `datenschutz.md` · mod pings · Stammtisch images · D-099 ➡ these gate th public chat, not 1.1.1

## aftr th sheet
- all ✔️ o only taste notes ➡ say "ship" ➡ 🤖 `bin/ship.sh patch` = stable **1.1.1** (outward, waits 4 ur word)
  - ⚡ stable = th shrunk build now (R8, [D-113](adr.md): 25 ➡ 16 MB, ~1/7 faster start) · th DEV app is NOT shrunk ➡ th stable APK's 1st run on a real fon = urs, right aftr "ship": open Heute · Lesen · a chapter · 🎧 10 s (1 min) · broken ➡ 🤖 ships 1.1.2 unshrunk (1 line) · rather not ➡ say "ship, no R8" ❓
- sth broken ➡ 🤖 fixes ➡ new DEV ➡ u re-tst only that box
