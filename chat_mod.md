# 🤖 chat mod = a bot, not humans (#524 · #528 · feeds D-100 ❓5)
_🦠 @1205 via M8: "add 'Genosse bot' as mod · no human mods now · inform me when ppl actually write" · #528 picks: Draupnir = try · libertarian start · MON 2 detect · rate limit yes_

- 🎯 **wh**: Draupnir = th public room's mod bot · new usrs post freely · MON pings 🦠 wh it goes off ➡ tighten then
- 🔑 **split**: Draupnir acts (flood · join wave · word list = off til ladder 1) · a small notifier tells 🦠 (1st msgs · signals · digest) · Draupnir hs no "ping me on a new usr's 1st msg"
- 🚦 **public gate** (🦠 @1205 via M8): room goes public only once Draupnir + MON alerts r live · ops #532 flips it ➡ then `PUB_ON = true` (stable) · D-100
- 🦠 **does**: 2 ❓ left (pings · reports, ~1 min) · block a person + Datenschutz/Impressum ➡ M8's brief · ops part ➡ M8 routes

## ✔️ picked (🦠 #528)
- **bot** = Draupnir (Matrix mod bot, Mjolnir's maintained fork) · ops runs it · was rec: own bot ➡ 🦠 "try it"
- **libertarian start** = new usrs CAN post, links too · no new-usr rule · no M classifier · tighten only wh MON fires
- **rate limit** = yes (§ 🚦)
- **MON** = signals ➡ 🦠 ntfy (§ 📡)

## 🚦 rate limit (3 places, cheap 1st)
- app: ≤ 1 msg / 5 s · ≤ 500 chars (🤖 omm, stops accidents, not scripts)
- Draupnir flood protection: N msgs / min / usr ➡ **ban on th Nth msg** (live, ops2 #541 · was spec'd "redact th extra") · N = 15 (generous, libertarian · > app's 12 / min, so app usrs nvr hit it)
- server: continuwuity hs no per-usr send limit · stock Caddy hs no `rate_limit` module (ops D-065 💬) ➡ ops: Caddy w rate_limit on `PUT …/send/` o skip (Draupnir covers it 4 ~10 usrs)

## 📡 MON — wh tells 🦠 "it's going off"
| signal | threshold (start) | ➡ |
|--|--|--|
| 1st msg o a new usr | evy | ntfy (= "ppl actually write") |
| Draupnir acted (flood · words · ban) | evy | ntfy |
| report (D-088) | evy | ntfy |
| new accts | > 5 / 10 min (join wave) | Draupnir sets th room **invite-only** (live, ops2 #541) + ntfy 🦠 + ops (token leak? ➡ rotation runbook) |
| msgs | > 50 / h i th room | ntfy (busy o flood) |
| f2b signup bans | ≥ 1 / d | digest |
| bot down | dead-man | ops alert (room = unmodded) |
- daily digest 20:00: msgs · new usrs · Draupnir actions · reports · "quiet" = no ping
- MON = ops' lane (alr runs ntfy · dead-man · `c_omm` metrics) · omm owns th thresholds (this table)

## 🪜 tighten ladder (only wh MON fires · 1 step at a ti · 🦠 says go)
1. stricter Draupnir: word list (DE + EN) · flood N 15 ➡ 6 (+ app throttle 1 / 10 s) · mention limit
2. new usr 1st 24 h: no links (Draupnir + app hint)
3. per-install signup token (D-092 old ❓2, omm-api + ops)
4. M classifier via `2m q` (local, shadow 1st · Marx-heated ≠ abuse eval set)
5. friends as mods (🦠's big if)

## 🔍 wh others do (kept fr #524)
- **Draupnir / Mjolnir**: protections (flood · word list · mention limit · 1st msg is image · join wave · trusted reporters) · ban lists via policy rooms · management room = its cmd + log room
  - ⚠️ continuwuity ≠ Synapse: parts lean on Synapse admin API (report polling · room shutdown · deactivate) ➡ ops tsts wh works · reports instead via Draupnir's abuse-report proxy (Caddy routes `…/rooms/*/report/*` 2 Draupnir) · unverified
- **Discord AutoMod** · **Reddit AutoModerator**: account-age + report-threshold rules = ladder step 2 + Draupnir trusted reporters

## ❓ 4 🦠 (rec = 1st)
1. ✔️ **name** = **Genosse Bot** (🦠 @1205 via M8)
2. **pings** · as § 📡 table (rec) ⬄ digest only ⬄ evy msg ❓
3. **reports** · ping only, 🦠 decides (rec, libertarian) ⬄ ≥ 2 reporters = Draupnir redacts ❓

## 🛠️ 🤖 omm (aftr ops' Draupnir runs · ~½ sesh)
- app: client rate limit · house rules at 1st open (5 lines: nice · no ads · 🤖 Genosse Bot moderates · hold = report · 🦠 reads flags) · tr() ➡ translate + check_langs
- tst: `matrix_e2e.py` step: 15 msgs / min (raw API, no app throttle) ➡ Draupnir bans on th 15th · 1st msg o a new acct ➡ ntfy (1 run / 10 min, f2b)

## 👤 ops (M8 routes)
1. **Draupnir on continuwuity** · bot acct `@genosse-bot:scagent.de` (o picked name, pw = box secret) · power 50 i th public room (redact · kick · ban) · management room = private (🦠 + bot) · protections on: flood (ban on th 15th msg / min) · join wave (room ➡ invite-only) · 1st tst on staging: wh works vs Synapse-only ➡ 1 line back
   - ⚠️ bot nvr i th continuwuity admin room (members = server admins, unverified ➡ ck)
2. **report forwarder** · Caddy routes `/report` 2 Draupnir's abuse-report proxy (if it works on continuwuity) ⬄ forwarder admin room ➡ ntfy · 1 real report tst (open since #366)
3. **notifier + MON** · § 📡 table ➡ ntfy topic `omm-mod` (auth'd, 🦠's fon) + digest 20:00 · reads th public room (o Draupnir's management room) · dead-man on Draupnir
4. **rate limit** · Caddy rate_limit on `PUT …/send/` (custom build, D-065) o skip 4 now (rec skip: Draupnir flood + app throttle)
5. join wave ➡ also ops (token rotation runbook, `matrix.md` § 🔄)
