# 🎨 Fable brief — audiobook UX (#450 ④ · 🦠 @1129 22:5x)
_🦠: "ux for audio need rework (fable job) it need play whole book (not single art) so u can close eyes and listen. Also need stop/continue/remember and sync w pages u at etc..." · crew wrote this brief, **no build** · Ds: [adr.md](adr.md) D-096 (scope) · D-097 (pack + DL) · plan: [audiobook_de.md](audiobook_de.md)_

- 🎯 **job**: design how omm *plays th whole book* — eyes closed, phone in pocket — and how it hands back 2 reading at th same spot
- 📦 **deliver**: screens + states + flows (Fable's usual fmt) on top o [design_system.md](design_system.md) · 🚫 code · crew builds aftr 🦠 picks
- 🦠 = picks fr Fable's variants · crew = answers "can th app do X" Qs

---

## 👤 who + when
- reads Marx like a holy book (daily verse · plans · streak = Hooked) ➡ **listening = th same habit, other channel**: commute · dishes · bed · walk
- DE only 4 now (Marx's own words, 1 AI voice "scholar-lite") · oth langs = "request ur language" (D-097)
- most users nvr load audio ➡ th reading app must stay calm + slim 4 them (no player chrome unless audio is loaded)

## 🧱 wh exists (don't redesign, connect)
- 📖 reader: book mode (page turns, tap left/right) ⬄ 📜 scroll mode · verse ids `kap,n` · resume pos (`readPos`)
- verse menu "Vorlesen" = 1 verse, phone voice o AI clip · quote cards on Today: 🔊 = AI clip of th quote (D-085)
- ⚙️ Settings: voice pack row (load / size) · 🔊 Sounds switch (D-035, tiny fx)
- haptics map + 1 celebration queue (Fx.kt) · Hooked notes (Testmodus)
- data th player gets: per verse `b:<kap,n>` clip + its length (s) · chapter title clip · so verse-level sync is free

## ✅ must
1. ▶ **play whole book**: start anywhere (current page · a chapter row · "weiter hören") ➡ runs on, verse aftr verse, chapter aftr chapter
2. ⏯️ **stop · continue · remember**: pause anywhere · app killed / fon restarted ➡ "weiter bei Kap 7 · S. 203" · 1 position per user, shared w reading (o 2 positions? ❓ Fable proposes)
3. 🔄 **page sync**: reader open while playing ➡ current verse highlighted, page follows (book mode turns, scroll mode scrolls) · user scrolls away ➡ no fight (a "zurück zur Stimme" chip) · tap a verse ➡ jump there
4. 🔒 **eyes closed**: lock screen + notif controls (play/pause · ±30 s o ±1 verse ❓ · next chapter) · BT headset btns · keeps playing w screen off
5. ⏱️ speed (0.8-2×) · 😴 sleep timer (15 · 30 · 60 · end o chapter)
6. ⬇️ **load / not loaded**: wh a non-loader sees (1 quiet entry, not a nag) · DL progress per chapter · play while th rest loads · storage + delete
7. 🌍 non-DE reader: "Hörbuch nur Deutsch · wünschen" (D-097) ➡ where + how loud
8. 🪦 gaps: a verse wo clip (stale txt) ➡ phone voice fills in o skip ❓ ➡ how th voice switch is shown

## 💡 may (Fable's call)
- mini-player bar across tabs while playing · full player sheet (chapter list · progress · speed)
- Hooked tie-in: listened verse = read (streak · Stempel) · "🎧 1 h gehört" badge · Andacht of th day as a 2-min listen
- chapter "Hörzeit" on th chapter list (median chapter ~23 min · Kap 13 4.4 h)
- car / Android Auto = free via MediaSession, no own UI

## 🚫 not
- no 2nd voice · no oth langs · no streaming-only mode (offline = th use case) · no autoplay on app start · no notif nag 2 load audio

## 📏 limits Fable shd K
- Material 3 + omm ds tokens (§ 2 colour · § 5 btns: 5 kinds only · § 8 motion/haptics/sound) · light "Papier" + dark "Nachtschicht"
- every popup / sheet closes on outside tap + Esc (crew rule) · reduced motion · TalkBack labels · RTL (ar · ur) even if DE-only now
- reader = 2 modes ➡ sync must work in both · small fons (360 dp)
- Android: background audio = a foreground media notification (system look, Fable picks icon + actions, not layout)

## ❓ 4 Fable (+ 🦠)
- ❓ 1 shared position (read = listen) o 2 (u read on th train, listen in bed)?
- ❓ where does "▶ Hörbuch" live: reader top bar · chapter list · Today card · all 3?
- ❓ skip unit on lock screen: ±30 s (podcast habit) o ±1 verse (book habit)?
- ❓ gap rule: phone voice fills in (voice jumps) o skip silently?
