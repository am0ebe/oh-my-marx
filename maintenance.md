# 🛠️ omm maintenance mode (since v1.0.0 @1206 · #544)
_🦠 @1206: "app = good enough = done · prototype-MVP-usable · only change once i a while on feedback" · v1 history ➡ [v1_checks.md](v1_checks.md) · state ➡ [eos.md](eos.md)_

- 🎯 **wh**: no roadmap · change only when a real usr (o 🦠) reports sth · bugs > ideas
- 🔑 **3 rules**: 1 patch = 1 small fix · CI green b4 ship · no new public surface wo 🦠 ok

## 📥 how feedback gets in
- doors (all live, phase 1 · [notes.md § 📨](notes.md)): app ⚙️ Mine ➡ 💬 Feedback (mail) · page footer mail · `omm@scagent.de` · GitHub issue forms 🐛 / 💡 (`.github/ISSUE_TEMPLATE/`)
- 🦠 o M8 drops it as 1 line ➡ [todo_omm.md](todo_omm.md):
  - 🐛 bug ➡ `## 🔵` (top = nxt patch) · repro + version + fon/lang if known
  - 💡 idea / wish ➡ `## 💭` · only pulled up if ≥ 2 ppl ask o 🦠 says so
- GH issue ➡ commit says `Fixes #N` ➡ closes on push · 🔒 private mail ➡ nvr pasted 2 GH (strip names)

## 🩹 how 2 ship a patch (~1 sesh)
1. fix + tst (red wo fix) ➡ `2m q run --need 0 --ram 5 --tool gradle -- ./gradlew :app:testDebugUnitTest` (raw gradlew = bash_guard 🚫)
2. new UI string ➡ `bin/translate.py --only ui` (via `2m q`) + `bin/check_langs.py` b4 push, else CI langs red
3. push ➡ `ciwait main <sha>` green · red ➡ `cilog <run> -f | grep " FAILED"`
4. optional: `bin/deploy.sh` = DEV ➡ 🦠 fon ck only if th fix is fon-visible
5. release note i `ui/Changelog.kt`: top entry, date `PENDING` (⏳) while on DEV ➡ b4 ship: version = th number 2 ship + real date ➡ `bin/notes.py X.Y.Z` prints it (11 langs; ⏳ = prints nothing ➡ ship stops)
6. `bin/ship.sh -n` (dry) ➡ `bin/ship.sh` = th live DEV's number: bump + tag + APK + page + GitHub release · in-app updater picks it up
7. `deploylog -c omm -w "vps omm vX.Y.Z" -r "<undo>"`
- server-only content (voice packs · book pack) = no APK: `bin/voice_up.py -u` · `bin/book_pack.py` ➡ upload (manifest last) ➡ deploylog · apps see it ≤ 10 min

## ❄️ frozen (no change wo 🦠)
- 🎨 look + avatar style · no "Ware" respell / re-render · no new feats
- 🔊 DE quote pack upload = 🔵, 🦠 gate (newly public dir)
- 💬 public chat 🍺 Stammtisch = DEV-only (`PUB_ON = IS_DEV`) til ops' Draupnir + MON live (ops #532) ➡ then `PUB_ON = true` + `bin/ship.sh minor` = 1.1.0
- 🇬🇧 EN audiobook · avatars · same-voice re-render = 1.1 picks ([v1_checks.md](v1_checks.md) § ⓪ 🔵), only on 🦠 "go"
- 🦠 v1_checks boxes = optional, not a gate
