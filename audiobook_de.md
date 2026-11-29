# 🎧 DE audiobook — plan (#450 · 🦠 @1129 22:5x "Lez do German language pack")
_🦠's pick fr [audiobook_1129.md](audiobook_1129.md) § ⚖️ = 🅱️ · replaces th 11-lang quote plan · Ds ➡ [adr.md](adr.md) D-096 (scope) · D-097 (pack + DL)_

- 🎯 **wh**: whole Kapital Bd. 1 i 1 voice (**scholar-lite**, voxr, 🦠 v1 ok) · DE only · **opt-in DL** (read-only users = slim app) · oth langs only on request
- ⏳ **now**: ① jobs ✔️ (audio renders, M8 relays) · ② kbps page · ③ D-097 pack + DL · ④ Fable brief (UX = Fable's job, no build here)
- 🦠 = ② listen + pick bitrate · ③ ❓ · ④ nothing til Fable's design

---

## ① render jobs (✔️ @1129, `bin/book_jobs.py`)
- 📂 `data/book_jobs/de/NN_<kap>.jsonl` × 31 (book order: V1-V6 prefaces ➡ Kap 1-25) + `index.json` (items · chars · h · GPU h per chapter)
- 🆔 `b:<verse id>` = th reader's verse id (`b:1,11`) ➡ text ⬄ audio sync = 1 lookup · `b:<kap>:t` = chapter title, read 1st · `sha` = sha1(raw DE)[:12] = th quote-clip rule (`omm_pack.sha`) ➡ app sees a stale clip aftr a txt edit
- 🗣️ `text` = read-aloud form (lexicon i th script, tsts i `test_bin BookJobs`): 1034 footnote marks gone · 286 Pfd.St. · 255 sh. · 116 pence d. · 200 d.h. · 280 z.B. · 393 usw. · 86 fraction verses (2½ ➡ "2 einhalb") · 90 W - G - W ➡ "W, G, W" · ⟨MEW translations⟩ read as (…) · `⟨siehe …⟩` refs dropped · Buch II ➡ Buch 2 · sentence ends kept aftr an abbrev ("… 10 einhalb Pence. Die Waren")
- 💰 **1898 items · 1.49 M chars · 28.8 h audio · 17.8 GPU h** (RTF 0.62) · biggest: Kap 13 = 3.2 GPU h · Kap 23 2.4 · Kap 8 1.6
- 🗺️ **order** (evy chapter = 1 file ➡ a cut loses ≤ 1 chapter · `voice batch` = resumable by id):
  1. 🧪 **pilot `07_1.jsonl` = Kap 1** (144 items · 1.9 h audio · **1.2 GPU h**) ➡ ② kbps page uses 3 passages fr it ➡ 🦠 ear
  2. then book order `01_V1` … `31_25` (Kap 1 skipped, done) · ~17 GPU h ≈ 2-3 nights on th line
- 👤 **audio's cmd** (their tool, their call on `-o` / chunk): `2m q add --need 12 --tool voice-batch -- bash -c 'cd ~/gopro/go/pr/audio/voice && voice batch scholar-lite ~/gopro/go/pr/omm/data/book_jobs/de/07_1.jsonl --engine voxr -o out/batch/book-scholar-lite_de'` ➡ same `-o` 4 evy chapter
- 🔁 txt changes later (split.py · frac fix) ➡ `bin/book_jobs.py -w` ➡ only changed `sha`s re-render
