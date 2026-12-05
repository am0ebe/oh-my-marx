# 🤖 chat mod = a bot, not humans (#524 · feeds D-100 ❓5)
_🦠 @1205 via M8: "add 'Genosse bot' as mod · cks evy msg o occasionally scheduled · no human mods now · inform me when ppl actually write · if it takes off: tune th bot + ask friends 2 mod"_

- 🎯 **wh**: 1 bot account = th public room's mod · rules 1st, local M 2nd, 🦠 only gets pinged
- 🔑 **size**: ~10 users ➡ own small bot (~250 py lines, like `matrix_e2e.py`), not Draupnir · ~1 sesh aftr picks
- 🦠 **does**: 8 ❓ below, 1 word each (~4 min) ➡ then 🤖 builds · no build b4

## 🧅 layers (cheap + sure 1st, M last)
1. **rules** (instant, no M) · each = 1 line i `data/mod_rules.yml`
   - rate: > 5 msgs / min / usr ➡ redact th extra + 1 warning
   - flood: same txt ≥ 3× / 10 min ➡ redact dupes
   - new usr (❓5): no links ➡ redact + "Links ab Tag 2" · app also blocks it b4 send (Element usrs = bot catches)
   - mentions ≥ 5 i 1 msg ➡ redact
   - words / regex: short DE + EN slur list + spam patterns (t.me · crypto · shorteners) ➡ redact
   - join wave: > 5 new accts join i 10 min ➡ 🦠 + ops ping (= token leak? ➡ rotation runbook)
2. **reports** (D-088 flow, built) · 1 report ➡ 🦠 ping · ≥ 2 dif reporters on 1 msg ➡ bot redacts + ping (Draupnir "trusted reporters", Reddit "report threshold")
3. **M classifier** (per msg, aftr rules) · label `ok · borderline · spam · abuse` + 1-line reason
   - spam / abuse + sure ➡ redact + note · borderline ➡ stays visible + 🦠 ping (Matrix hs no "hold" ➡ redact = gone, can't undo)
   - ⚠️ Marx app: harsh words about capital / bosses = th point ≠ abuse ➡ prompt says so + eval set 40 msgs (DE + EN, incl. "heated but fine") ➡ must pass b4 live
   - 🧪 shadow mode 1st (❓2): logs labels, redacts nothing ➡ 🦠 reads th digest ➡ then live
4. **🦠 pings** (ntfy, ❓6) · 1st msg o each new usr = instant (= "ppl actually write") · borderline · reports · daily digest (msgs · new usrs · redacts · flags)
   - ntfy buttons "löschen" / "ok" on a flag ➡ bot acts · 🦠 nvr opens Element
5. **appeal** · bot note under a redact: "🤖 Genosse Bot hat 1 Nachricht entfernt (Grund: …). Falsch? Schreib `!einspruch`" ➡ 🦠 ping w th orig txt ➡ 🦠 "ok" = bot reposts it as a quote
   - orig txt o redacts kept 30 d on tow (appeals) ➡ 1 line i Datenschutz (chat_public ❓8)

## 🔍 wh others do ➡ copy ⬄ skip
- **Draupnir / Mjolnir** (Matrix): copy th *protections* list (flood · 1st msg · word list · mention limit · join wave · trusted reporters) · skip running it: Node svc + policy rooms + shared ban lists = 4 many rooms + federation (ours = off) · parts lean on Synapse admin API (continuwuity ≠ Synapse) · Mjolnir = maintenance mode
- **Discord AutoMod**: copy th actions (block + alert a channel = our ntfy · timeout) + keyword / regex / mention rules · skip ML "spam detection" (cloud)
- **Reddit AutoModerator**: copy account-age rules (= new usr) + report threshold + "filter 2 modqueue" (= borderline ping) · skip karma + YAML DSL depth
- **overkill 4 ~10 usrs**: policy rooms · ban-list sharing · mod roles · appeal UI · per-rule exemptions · dashboards

## ❓ 4 🦠 (rec = 1st)
1. **name** · **Genosse Bot** (clear it's a bot) · Ordner (demo steward, says th job) · Engels (cleaned up aftr Marx; 👎 reads like a quote src) ❓
2. **M layer** · shadow mode 2 w, then live (rec) ⬄ live fr day 1 ⬄ rules only, no M ❓
3. **which M** · local via `2m q` (no msg txt leaves our boxes) (rec) ⬄ cheap cloud M (better DE nuance, 👎 msgs go 2 a 3rd party + Datenschutz line) ❓
4. **when** · live, evy msg (rules ms · M ~s, waits i `2m q` on render nights) (rec) ⬄ batch evy 15 min (spam visible ≤ 15 min) ❓
5. **new usr** = 1st 24 h · no links (rec) ⬄ 1st 5 msgs ⬄ no rule ❓
6. **pings** · 1st msg per new usr + flags + daily digest 20:00 (rec) ⬄ evy msg ⬄ digest only ❓
7. **reports** · 1 = ping, ≥ 2 = auto-redact (rec) ⬄ ping only ❓
8. **build** · own bot `bin/modbot.py` (rec) ⬄ Draupnir (ops runs it) ❓

## 🛠️ 🤖 build (aftr picks · ~1 sesh)
- `bin/modbot.py` (stdlib, /sync long-poll · rules · `2m q` call · ntfy · `!einspruch`) + `data/mod_rules.yml` + prompt + `data/mod_eval.jsonl` (40)
- tsts: `test_bin.py ModBot` (each rule · threshold · appeal · shadow = no redact) + eval score printed · 1 live run vs continuwuity (f2b: 1 / 10 min)
- app: house rules at 1st open o th room (5 lines: nice · no ads · links ab Tag 2 · 🤖 moderates · hold = report) + new-usr link block b4 send · tr() ➡ translate + check_langs

## 👤 ops (M8 routes)
- bot acct `@genosse-bot:scagent.de` (o picked name) · pw = box secret, not git · power 50 i th public room (redact · kick · ban), set by `@ommadmin`
- ⚠️ bot nvr joins th continuwuity admin room: members there = server admins (unverified ➡ ops ck) ➡ reports reach th bot via an ops forwarder (admin room ➡ ntfy + bot webhook)
- ntfy topic `omm-mod` (auth'd, 🦠's fon) + action-button callbacks ➡ bot (tailnet only)
- host: tow, systemd user unit + dead-man (bot down = msgs unchecked ➡ digest says so)
- join-wave ping ➡ also 2 ops (token rotation runbook, `matrix.md` § 🔄)
