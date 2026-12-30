# 🔍 review: omm #831 (chat out · streak = plan part) — can an old user lose sth?
_cali 4 M8 #843 @1230 · read at `a973dfa` (+ a look at `499553c`) · omm's code untouched · proof = scratch copy + 3 tsts + 1 emulator run (Android 15)_

- **lose a streak day by updating: no** · **notes: no** · **running plan: no** ➡ wh I ckd = § safe
- **1 way 2 lose a streak aftr it**: he goes on tapping Amen as b4 (A)
- **ship DEV: ok** · A + B + C b4 stable (all small)

## finds, worst 1st

| # | wh a reader sees | when | how bad | proof |
|---|---|---|---|---|
| A | streak breaks though he "did it like alw" | old habit = Amen on th quote only · Amen still there, still hops, says nothing · What's new says "th streak grows w th reading plan", nvr "Amen no longer counts" | 🟠 evy Amen-only reader · 1 rest day a week hides it at 1st, then it breaks | read i code + saw th popup on th emulator |
| B | popup "new reading plans!" w **15 plans** he had b4 | new install ➡ "Bring it back" w a finished plan i th file | 🟡 no loss, wrong news at a touchy moment | tst red: `announced as new: [montag … weihnachten]` |
| C | **dead button**: "Start plan" on a finished plan ➡ "Pick a reading plan" again | reads a plan a 2nd ti | 🟡 old bug, worse now: b4, Amen kept th streak alive · now such a plan earns 0 days | tst red: `no part to read` |
| D | can't get his old chat account deleted | update wipes login + name ➡ privacy txt says "mail us", but his fon no longer K which account ws his | 🟡 privacy, stable users only | read i code |
| E | today's quote card = just "VI." | EN, 30 Dec (¶ 13,305, starred) | 🟢 old, not #831 · found on th emulator shot | shot |

### y + smallest fix
- **A** · `AppVm.amen` writes no day (right, D-132), th old toast "reading day counted" is gone wo a word i its place
  - 🩹 What's new line 2: "The streak grows with the reading plan, an Amen on the quote no longer counts. The days you already have still count" (+ 11 langs)
- **B** · `AppVm.bringBack`: days land i th db 1st ➡ `plansOpen` jumps ➡ `newPlans` fires · `seedPlans(force)` marks them as known only aftr that
  - 🩹 set `plans_seeded = false` b4 th db write (`newPlans` alr waits 4 it), `seedPlans` sets it back · ⚠️ also run `seedPlans` wh th file ws no good, else it stays off til th nxt start
- **C** · `planIndex` = last day done + 1 ➡ past th end = null 4 ever, `startPlan` doesn't change that
  - 🩹 finished ➡ no "Start plan" btn i `PlanDetail` · real re-reading = a new feature ➡ 🦠's call ❓
- **D** · 🩹 none i th app · ops #834: switch-off date o th chat server soon aftr stable = all accounts gone · til then stable's What's new cd say "delete your account first" ❌ too late there, th update alr ran ➡ put it on th download page
- **E** · 🩹 unstar 13,305 o gv it an EN quote · a ck i `bin/build.py`: a starred ¶ needs a quote > ~3 words i DE + EN

## 🧹 leftovers (no harm)
- comments th still name th chat: `SavedData.kt` head ("not i it: chat account + circles") · `BookService.kt` l.89 ("3 Kreis")
- old What's-new lines about circles i `Changelog.kt` = history, ok
- no dead button, no dead screen, no unused picture, no permission too many (all 6 i th manifest r used: notifications · net · buzz · book playback ×2 · wake lock)

## ✔️ safe (ckd)
- **old Amen days** stay i th log + count · Amen i th old version, update th same day ➡ that day is alr i
- **running plan**: `30tage` = same 30 days, all old picks still i th same day, no ¶ twice, old cut (`old["1"]`) grew along · th oth 15 plans: only th lock changed
- **a started plan stays open**: started · active · opened as a gift ➡ `seedPlans` + `startedPlans` · ⚠️ by design (D-133): a plan he nvr started closes again (9 open ➡ 1 + his own)
- **longer parts i 11 langs**: evy ¶ o th 30 parts is i all 11 book files
- **chat wipe** takes only chat keys · job name (`marx_kreis`) + channel (`kreis`) = th old ones · an old circle notification just opens Today
- **updated while standing on th Circle tab**: th nav library crashes if Android hands back a tab th is gone (tst red) · but **real update 1.2.5 ➡ new on Android 15 = no crash**, app i front + i th background both start fresh on Today ➡ no fix needed · not tried: oth Android versions
