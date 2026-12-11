# 🇬🇧 EN audiobook pack — 🦠 runbook (@1207 "lez start english lang pack")
_same pipeline as [audiobook_de.md](audiobook_de.md) · ✔️ @1211 (#568, D-104): render omm-en-d 1981/1981 ➡ `book_pack.py -l en` (297 MB · 27.6 h · 110 gaps) ➡ live `voice/book/en/` (deploylog) ➡ app picks DE / EN by UI lang_
- ✔️ #591 @1211 06:05: audio re-rolled ➡ re-pack 312 MB · 28.9 h · **15 gaps** left (8 headings + 7 ¶ = tables / long ¶) ➡ stay gaps (D-101) · redo: `nice python3 bin/book_pack.py -l en` ➡ `rsync priv/book/en/*.zip` then `manifest.json` ➡ `vps:/srv/www/oh-my-marx/voice/book/en/` ➡ deploylog

- ✔️ **jobs**: `data/book_jobs/en/NN_<kap>.jsonl` × 31 · **1981 items · 1.52 M chars · ~25 h audio · ~16 GPU h** (DE rates, EN unmeasured)
  - ids = DE ids (`b:<verse>`) ➡ page sync works as-is · txt = `en` field · headings = `ste`
  - lexicon (`read_aloud_en`): £ / s. / d. ➡ pounds / shillings / pence · fractions ➡ words · i.e. · &c. · lbs · C—M—C ➡ "C, M, C" · footnote marks gone
  - ⚠️ left as is: math ratios (`80/52` · `153 11/13%`) · `=` (voice decides)

## 🦠 steps
1. 🎧 **pick voice**: listen `~/gopro/go/pr/audio/voice/out/listen/en_voice_1205/omm-en-{a..d}.wav` ➡ a = raspy lecturer · b = husky professor · c = hoarse storyteller · d = raspy lecturer 2
2. 🧪 **pilot Kap 1** (~1.1 GPU h):
   ```
   V=omm-en-a   # ur pick
   2m q add --need 12 --tool voice-batch -- bash -c "cd ~/gopro/go/pr/audio/voice && ./voice batch $V ~/gopro/go/pr/omm/data/book_jobs/en/07_1.jsonl --engine voxr -o out/batch/book-${V}_en"
   ```
   - watch: `2m q` · `tail -f ~/gopro/go/pr/audio/voice/out/batch/book-${V}_en.log` (if it logs there)
   - listen: wavs i `~/gopro/go/pr/audio/voice/out/batch/book-${V}_en/wav/`
3. 🚀 **rest o th book** (~15 GPU h · resumable per clip · same `-o` = Kap 1 skipped):
   ```
   for f in ~/gopro/go/pr/omm/data/book_jobs/en/*.jsonl; do
     2m q add --need 12 --tool voice-batch -- bash -c "cd ~/gopro/go/pr/audio/voice && ./voice batch $V $f --engine voxr -o out/batch/book-${V}_en"
   done
   ```
   - need GPU back: `2m q pause` · `2m q resume`
4. 🤖 **then crew sesh** (not yet built):
   - `book_pack.py --lang en` (JOBS · BASE · out · persona · label = DE-hardcoded now)
   - app: `AudioBook.LANG = "de"` + `files/book/de` hardcoded ➡ pick pack by app lang · "Audiobook (English · ~280 MB)"
   - upload `voice/book/en/` (manifest last) ➡ deploylog ➡ DEV ➡ 🦠🧪
