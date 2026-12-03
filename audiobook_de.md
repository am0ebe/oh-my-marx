# 🎧 DE audiobook — plan (#450 · 🦠 @1129 22:5x "Lez do German language pack")
_🦠's pick fr [audiobook_1129.md](audiobook_1129.md) § ⚖️ = 🅱️ · replaces th 11-lang quote plan · Ds ➡ [adr.md](adr.md) D-096 (scope) · D-097 (pack + DL)_

- 🎯 **wh**: whole Kapital Bd. 1 i 1 voice (**scholar-lite**, voxr, 🦠 v1 ok) · DE only · **opt-in DL** (read-only users = slim app) · oth langs only on request
- ⏳ **now**: ① jobs ✔️ (audio renders, M8 relays) · ② kbps page ✔️ (🦠 listens) · ③ D-097 💬 (🦠 ❓) · ④ Fable brief ✔️ (UX = Fable's job, no build here)
- 🦠 = ② listen + pick bitrate · ③ ❓ · ④ nothing til Fable's design

---

## ① render jobs (✔️ @1129, `bin/book_jobs.py`)
- 📂 `data/book_jobs/de/NN_<kap>.jsonl` × 31 (book order: V1-V6 prefaces ➡ Kap 1-25) + `index.json` (items · chars · h · GPU h per chapter)
- 🆔 `b:<verse id>` = th reader's verse id (`b:1,11`) ➡ text ⬄ audio sync = 1 lookup · `b:<kap>:t` = chapter title, read 1st · `sha` = sha1(raw DE)[:12] = th quote-clip rule (`omm_pack.sha`) ➡ app sees a stale clip aftr a txt edit
- 🗣️ `text` = read-aloud form (lexicon i th script, tsts i `test_bin BookJobs`): 1034 footnote marks gone · 286 Pfd.St. · 255 sh. · 116 pence d. · 200 d.h. · 280 z.B. · 393 usw. · 86 fraction verses (2½ ➡ "2 einhalb") · 90 W - G - W ➡ "W, G, W" · ⟨MEW translations⟩ read as (…) · `⟨siehe …⟩` refs dropped · Buch II ➡ Buch 2 · sentence ends kept aftr an abbrev ("… 10 einhalb Pence. Die Waren")
- 💰 **1898 items · 1.49 M chars · 24.6 h audio · 16.0 GPU h** · rates measured on audio's 1471 scholar-lite DE quote clips: **16.9 chars/s · RTF 0.65** (zonos was 14.4 ➡ th 1129 scope said 28.6 h · 220 MB, now lower) · biggest: Kap 13 = 4.4 h audio / 2.8 GPU h · Kap 23 3.3 / 2.2
- 🗺️ **order** (evy chapter = 1 file ➡ a cut loses ≤ 1 chapter · `voice batch` = resumable by id):
  1. 🧪 **pilot `07_1.jsonl` = Kap 1** (144 items · 1.6 h audio · **1.1 GPU h**) ➡ 🦠 hears real book audio (not quotes) on th fon
  2. then book order `01_V1` … `31_25` (Kap 1 skipped, done) · ~15 GPU h ≈ 2 nights on th line
- 👤 **audio's cmd** (their tool, their call on `-o` / chunk): `2m q add --need 12 --tool voice-batch -- bash -c 'cd ~/gopro/go/pr/audio/voice && voice batch scholar-lite ~/gopro/go/pr/omm/data/book_jobs/de/07_1.jsonl --engine voxr -o out/batch/book-scholar-lite_de'` ➡ same `-o` 4 evy chapter
- 🔁 txt changes later (split.py · frac fix) ➡ `bin/book_jobs.py -w` ➡ only changed `sha`s re-render

## ② bitrate ear test (✔️ page @1129)
- 🎧 **1 page, fon-ready** (private claude.ai artifact, nothing public): https://claude.ai/artifact/6N6uYJvjqCAFNMgpdANa5b · 3 passages (4,22 Gott Vater · 7,10 numbers + Schilling · 1,25 long sentence) × 32 / 24 / 16 / 12 / 8 kbps · same spot kept when u switch bitrate · ☑️ blind mode (A-E shuffled)
- src = audio's rendered scholar-lite wavs (48 kHz) ➡ `ffmpeg libopus -application voip` (= `omm_pack.opus` settings) · page built 1-shot i th scratchpad (not a repo tool)
- 📏 measured on th clips:

| Opus | MB/h | whole book 24.6 h | Kap 1 | Kap 13 | median chapter |
|--|--|--|--|--|--|
| 32 k | 15.1 | 372 MB | 24.8 | 66 | 5.7 |
| 24 k | 11.5 | 282 MB | 18.8 | 50 | 4.4 |
| 16 k | 7.8 | 193 MB | 12.8 | 34 | 3.0 |
| **12 k** (rec) | **5.6** | **138 MB** | 9.2 | 24 | 2.1 |
| 8 k | 3.8 | 93 MB | 6.2 | 16 | 1.4 |

- 🏭 **wh's normal 4 speech** (🦠 @1203 ❓): Opus's own guide (opus-codec.org / Wikipedia "Opus" § bitrates): narrowband speech 8-12 k · **wideband speech 16-20 k** · fullband speech 28-40 k · phone call ≈ 12 k Opus · podcasts / Audible = 64 k MP3 / AAC (older codecs need ~3× th bits 4 th same ear) ➡ **12 k = "good phone call"** · **16 k = "clear voice, th usual pick 4 speech"** · 24 k+ = music-grade, no gain 4 1 voice
  - ⚖️ size: 12 k = 139 MB · 16 k = 193 MB (+54 MB, ≈ 1 app + ½) · battery + CPU = same · 16 k re-encode = ~10 min CPU, 0 GPU · ear page (same 3 passages, 12 vs 16 switch, blind mode) = th link above
- 🔑 rec **12 k** = size; ⚠️ I can't hear ➡ 🦠's ear sets th line · quote pack today = 16 k (D-028) ➡ if 12 wins, re-encode th quotes too (CPU only, fr th wavs)
- ❓ 🦠: lowest bitrate u'd listen to 4 1 h = th pack's bitrate ❓

## ③ pack + DL (💬 [adr.md D-097](adr.md))
- 🔒 **slim by dflt** (🦠): APK = 0 audio · 1 entry "🎧 Hörbuch laden (Deutsch · 138 MB)" · nothing loads by itself
- 📦 rec **1 zip per chapter** (median 2 MB · max 24 MB @12 k) + "alle laden" · same fmt as th quote packs (D-085) ➡ code reused · 1st chapter plays aftr ~2 MB
- ⬇️ WorkManager per chapter · Wi-Fi only dflt · sha256 ck · resume = skip done chapters · per-chapter + "alles löschen"
- 🌍 **request ur lang**: non-DE reader ➡ "Hörbuch bisher nur Deutsch · auf <Sprache> wünschen" ➡ v1 = feedback mail w subject "Hörbuch-Wunsch: <lang>" (0 server) + web line ➡ GH issue form · v2 = anonymous counter on omm-api if wishes pile up
- ❓ 4 🦠 i D-097 § Open (unit · newly public dir · Wi-Fi-only · request path)

## ④ UX = Fable job (brief ✔️, no build)
- 📝 [fable_audiobook_brief.md](fable_audiobook_brief.md): whole-book play · stop / continue / remember · page sync (both reader modes) · lock screen + BT · speed + sleep · load states · request-ur-lang · gap rule · 4 ❓
- ⏭️ Fable sesh ➡ 🦠 picks ➡ crew builds (Media3 + MediaSession · D-097 DL) · build waits on ② bitrate + D-097 ❓
