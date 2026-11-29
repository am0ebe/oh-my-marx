# 🎧 audiobook scope — whole Kapital Bd. 1 i th AI voice (#448 · 🦠 @1129 22:3x)
_🦠: "we are TTS only quotes!! This misses listening to the whole book, like audio book … every art has listen button" · scope only: no build, no GPU · decision ➡ [adr.md D-096](adr.md) 💬_

- 🎯 **wh**: DE book = **29 h audio** (39 w notes) · 1 voice · **~220 MB** Opus · **~18 GPU h** (2-3 nights on th line) · all 11 voxr langs ≈ 200 GPU h ≈ 25 nights
- 🔑 **rec**: pilot DE Kap 1 (~2 h audio, ~1.2 GPU h) ➡ 🦠 ear ➡ DE whole ➡ EN ➡ rest on demand · **stream per verse + "⬇️ chapter offline"** · Media3 player = lock screen + bg play
- 🦠 picks = 5 ❓ at th bottom · **🆕 @1129 22:4x: 🦠's 3 options side by side ⬇️** (12 langs × book = out, his words)

## ⚖️ A · B · C (🦠 add-on #448: "drop all audio … its a reading app! Or add 1 lang voice … then wed need the whole book")
_MB = book verses only (no notes) · Opus mono speech, overhead measured at 16 k (7.7 MB/h) · GPU h = voxr scholar-lite RTF 0.62 (audio) · DE 28.6 h audio · EN 29.1 h_

| | 🅰️ drop audio | 🅱️ 1 voice · DE whole book | 🅲 1 voice · DE + EN whole book |
|--|--|--|--|
| **24 kbps** whole · per chapter (med · max) | — | 331 MB · 5.1 · 59 MB | 667 MB (1 lang on th fon = 331) |
| **16 kbps** | — | 220 MB · 3.4 · 39 MB | 445 MB (1 lang = 224) |
| **12 kbps** (rec) | — | **165 MB · 2.5 · 29 MB** | 333 MB (1 lang = 168) |
| 8 kbps (floor: phone-call sound) | — | 110 MB · 1.7 · 20 MB | 222 MB |
| 🧪 pilot Kap 1 | — | 11 MB @12k · 1.2 GPU h | same + EN Kap 1 |
| **GPU h** | 0 | **~18** (2-3 nights) | ~39 (DE 18 + EN 18 + EN quotes 3) |
| 🎙️ quote packs alr rendered (DE 1514 q scholar-lite ✔️ 🦠 ok · 93 Andachten = `2m q` #99 running) | **shelved** on tow (0 upload) · app's pack client stays hidden (no manifest = no AI btn, D-085) · audio's "1 lang per night" plan stops | **kept**: same voice as th book ➡ bundled i th DE pack (+~5 h ≈ +32 MB @12k) · quote card ▶ = quote clip · reader ▶▶ = verse clips | DE as 🅱️ · EN quotes not rendered yet (+3 GPU h) |
| 📱 phone TTS "Vorlesen" (exists, free) | stays (0 cost) o rm ❓ | stays as fallback (other 9 langs) | same |
| 🛠️ app work | 0 · maybe rm voice code later | 🆕 feature: player + MediaSession + stream/cache + "⬇️ Kapitel" + UX design pass (🧠 plan sesh) | same as 🅱️ + 1 lang switch |
| 👍 | 0 cost, focus = reading | Marx's own words (no LLM translation read aloud) · 1 voice 🦠 alr ok'd · friends = DE | EN = app's dflt lang · bigger audience |
| 👎 | "every art hs listen btn" gap stays | EN users get phone voice | 2× GPU · EN txt = Moore/Aveling (fine) but 2× ear QA |

- 🤏 **how small**: Opus 12 k mono = clear speech (voip mode) · 8 k = still clear words, "phone line" sound · below = 🚫 · pick by ear i th pilot: same Kap 1 at 16 + 12 + 8 ➡ 🦠 hears 3, 1 min each ❓
- 📦 **ship** (both 🅱️ 🅲): stream per verse + "⬇️ Kapitel offline" (med chapter 2.5 MB @12k = instant) · whole-book DL = optional btn (165 MB) · fon gets only its lang
- 🔑 **rec = 🅱️ @12 kbps**, pilot Kap 1 1st (1.2 GPU h, 11 MB) · EN (🅲) = revisit w users (o in 6 mo w better Ms, ur words) · 🅰️ only if th UX design pass says "too much 4 v1"

---

## 📏 numbers (measured @1129)
_src: `assets/content/verses.json` + `full_<xx>.json` + `notes.json` · speech rate **14.4 chars/s measured** fr th DE quote pack (1509 clips, zonos) · zh 4.6 (audio's poly_pick) · Opus 16 kbps speech = **7.7 MB/h measured** (42 MB / 5.46 h DE pack) · GPU h = audio h × RTF 0.62 (voxr scholar-lite + whisper ck, audio [poly_pick.md](../audio/voice/poly_pick.md))_

| lang | M chars | h audio | + notes h | MB | + notes MB | GPU h (scholar-lite) |
|--|--|--|--|--|--|--|
| de | 1.48 | **28.6** | 38.9 | **220** | 299 | **17.7** |
| en | 1.51 | 29.1 | 38.0 | 224 | 293 | 18.0 |
| fr | 1.62 | 31.2 | 42.0 | 240 | 323 | 19.3 |
| es | 1.57 | 30.4 | 40.9 | 234 | 315 | 18.8 |
| it | 1.56 | 30.2 | 40.6 | 232 | 313 | 18.7 |
| pt | 1.52 | 29.3 | 39.4 | 226 | 304 | 18.2 |
| ru | 1.47 | 28.4 | 38.3 | 219 | 295 | 17.6 |
| id | 1.56 | 30.2 | 40.6 | 232 | 313 | 18.7 |
| hi | 1.39 | 26.8 | 36.3 | 206 | 280 | 16.6 |
| ar | 1.16 | 22.4 | 30.5 | 173 | 235 | 13.9 |
| zh | 0.44 | 26.8 | 37.0 | 207 | 285 | 16.6 |
| bn · ur | 1.30 · 1.30 | 25.1 · 25.1 | 34 · 34 | 194 · 193 | 265 · 262 | ❌ no voxr (phone voice o zonos fill) |
| **11 voxr** | | **313** | 422 | **2410** | 3255 | **≈ 195** |

- 👩 erzaehlerin-fein = RTF 1.08 ➡ DE **31 GPU h** (1.75× scholar-lite) · 2 voices alternating = same total, but 1 narrator reads better 4 a book
- 📖 chapters: median ~26 min · biggest = Kap 13 **5.1 h** · Kap 23 3.9 h · Kap 8 2.6 h · Kap 1 = 115 min
- 🧱 verses: median 571 chars · p95 2246 · max 9648 · 249 > 1500 ➡ TTS needs sentence chunks + 1 joined file per verse

## 🚚 ship: stream ⬄ chapter packs
| | 🌊 stream per verse (rec) | 📦 zip per chapter | 📦 1 zip per lang |
|--|--|--|--|
| 1st sound | < 1 s | Kap 13 = 39 MB b4 ▶ | 220 MB b4 ▶ |
| offline | only wh's cached | ✔️ | ✔️ |
| server | static `voice/book/<voice>/<lang>/<id>.opus` + 1 manifest (sha · sec) · nginx, 0 code | same + zips | same |
| fix 1 verse | re-upload 1 file | re-zip th chapter | 220 MB again |
| app | Media3 ExoPlayer + `SimpleCache` (LRU ~300 MB) | unzip + local files | same |
- 🔑 rec = **stream + "⬇️ Kapitel offline"** (= pre-fill th cache 4 1 chapter, pinned) · best o both, 1 code path
- 💸 traffic: 1 full DE listen ≈ 220 MB · 10 friends × 1 book = 2.2 GB ➡ fine on th vps · beyond friends ➡ watch it (ops)
- 🔒 `voice/book/` = **newly public** ➡ 🦠 ❓ (same Q as quote packs' ❓ 1)

## 📱 app UX
_today: evy verse alr hs **Vorlesen** (verse menu) = phone TTS · AI clip only 4 th ~1500 quotes + Andachten (D-085/087)_
- ▶ **per verse** stays (menu) ➡ AI clip if streamed, else phone TTS (as now)
- ▶▶ **"Kapitel hören"** i th reader bar = continuous fr th current verse ➡ page turns along · verse highlight follows · tap a verse = jump
- 🔒 **bg + lock screen**: `MediaSessionService` (foreground svc, `mediaPlayback` type) ➡ notif controls · BT/headset btns · Android Auto free · ⚠️ new manifest perms (FOREGROUND_SERVICE_MEDIA_PLAYBACK)
- ⏱️ speed 0.8-2× · sleep timer (15/30/60 · end o chapter) · resume = last verse + offset (per lang)
- 🪝 Hooked tie-in: a listened verse = read (counts 4 streak + Stempel) · "🎧 3 h gehört" badge (later)
- 🕳️ gap rule: verse wo clip ➡ phone TTS 4 that verse (voice jumps!) o skip ❓
- 🎧 notes: off by dflt (+36 % cost) ➡ v2 "Fußnote vorlesen" tap

## 🚧 hidden cost: book txt ≠ quote txt
_TTS reads wh's written · counted i DE verses:_
- 873 abbrevs (`d.h.` `z.B.` `usw.` `Bd.` `S.`) · 268 money (`£` `sh.` `Pfd. St.`) · 238 fractions (`2½` — fresh fr D-094 ✔️) · 57 formulas (`W — G — W`, `G — W — G'`) · 81 roman numerals · Greek/Latin/English quotes inside th DE · stat tables (23,163 + 23,253 not shown = skip)
- ➡ 1 `bin/tts_text.py` lexicon (per lang) b4 render + audio's whisper ck flags th rest · pilot Kap 1 = 59 value equations (`20 Ellen Leinwand = 1 Rock`, 27 verses) ➡ a hard chapter 1st · `W — G — W` formulas = Kap 3 + 4 (28 verses)
- 🤖 LLM-translated langs: same pass, their own abbrevs

## 🗺️ rec order
1. 🤖 `bin/tts_text.py` DE lexicon + jobs fr verses (omm) · 0 GPU
2. 🧪 **pilot DE Kap 1** (~115 min audio · ~1.2 GPU h · ~15 MB) via `2m q` (audio renders) ➡ upload ➡ 🦠 listens 10 min on fon
3. 🤖 app v0: stream + ▶▶ Kapitel hören + MediaSession + cache (DEV only, behind th pilot files)
4. DE whole (~18 GPU h ≈ 2-3 nights) ➡ EN (18) ➡ rest by 🦠 / user demand (~14-19 each)
5. later: notes · chapter offline btn polish · listened = read Hooked tie-in

## ❓ 4 🦠
- ❓ **🅰️ drop · 🅱️ DE (rec) · 🅲 DE + EN** ❓
- ❓ bitrate by ear: pilot Kap 1 at 16 / 12 / 8 kbps ➡ pick (rec 12) ❓
- ❓ 1 voice 4 th book: **scholar-lite** (m, 18 GPU h DE, rec) o erzaehlerin-fein (f, 31 h) ❓
- ❓ `scagent.de/oh-my-marx/voice/book/` newly public ok ❓
- ❓ ship = stream + "chapter offline" (rec) o chapter zips ❓
- ❓ verse wo clip: phone TTS (voice jumps) o skip ❓
- ❓ pilot Kap 1 now (1.2 GPU h, ⬄ audio's line: book OCR + voice packs) o aftr th quote packs ❓
