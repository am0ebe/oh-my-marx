# 💬 public chat — any reader ⬄ any reader (#515 · D-100 💬)
_🦠 @1205 via M8: public chat 1st, private Kreis = extra · y: few users ➡ chat = discovery + ppl meet + feedback channel (nobody used mail / git issues)_

- 🎯 **wh**: 1 open chat room in th app, evy omm user reads + writes · Kreis (code) stays as is
- 🔑 **cheap**: th chat UI alr exists (Kreis: timeline · Amen · report · grey id) ➡ public = same screen on 1 fixed room · ~1 sesh app + small ops part
- 🦠 **does**: 8 ❓ below, 1 word each (~5 min) ➡ then 🤖 builds · no build b4

## 🧭 wh exists today
- 📖 **Lesesaal** = 31 chapter rooms `#omm-kap-N` · public alr (any usr reads + writes) · but = page comments, async, 1 per chapter ➡ not a chat
- 👥 **Kreis** = private room `#omm-kreis-<code>`, join by 6-char code · real chat (timeline · Amen · hourly poll, no push)
- 🔒 gates alr live: signup f2b 15 / 10 min / IP ➡ ban 1 h (ops D-019) · report a comment ➡ admin room (D-088) · delete account (D-072) · grey id vs name spoof (D-077) · token rotation runbook (ops `matrix.md` § 🔄)
- 🚧 missing 4 strangers: nobody reads reports yet · no mod power in th app · no block · no Datenschutz / Impressum page · reg token = public i th APK

## ❓ 4 🦠 (rec = 1st)
1. **shape** · A **1 room, all langs** · B 1 room per lang · C per chapter (= Lesesaal, exists) · Kreis stays as is next 2 it (= D-092 old ❓1) ❓
   - rec **A**: few users ➡ evy extra room = emptier · per-lang (13) = ghost towns · split later if 1 room gets loud
2. **name** (≠ "Lesesaal", taken by chapter comments) · **Stammtisch** · Versammlung · Internationale · Café ❓
   - rec **Stammtisch**: says "drop in + talk" · Internationale = cute but ☭-adjacent (D-093 ☭ rule: in-app ok) · EN = "The Pub" / "Common room" (translated like evy tr())
3. **feedback** · same room + 🦠 = visible "👑 Gründer" tag (rec) · own "Feedback" room ❓
   - y: 1 room = feedback seen by oth readers ➡ ppl add "+1" · 2nd room = emptier, splits few users
4. **signup gate b4 live** · v1 = f2b (live) + token rotation runbook + mod (5) · per-install token fr omm-api = v1.1 o at th 1st spam wave (rec) ⬄ build token now (~½ d app + ops) ⬄ captcha ❓
   - ⚠️ risk accepted: a script w th APK token makes ≤ 15 accts / 10 min / IP ➡ spam in th room til 🦠 bans / ops rotates
   - captcha ❌ rec: continuwuity's only kind (if any, unverified) = Google reCAPTCHA ➡ Google sees evy signup + WebView flow i th app
5. **mod = 🦠** · 🦠's app account = room mod (Matrix power 50) ➡ hold any msg ➡ "delete (mod)" / "ban from room" · reports ➡ **ntfy on 🦠's fon** (ops bot reads th admin room) (rec) ⬄ 🦠 reads th admin room in Element ❓
   - y: 🦠 nvr opens Element · ntfy = alr on th fon · ban = per room, server-wide deactivate = ops `!admin users deactivate`
6. **block a person** (hide all their msgs 4 me, Matrix ignore list, synced) · build now (rec, ~½ sesh) ⬄ later ❓
   - y: 1st thing a stranger-chat usr reaches 4 · report = admins act, block = I act
7. **notif** · unread dot on th 👥 tab only, no push (rec) ⬄ hourly notif like Kreis ❓
   - y: public room notif = noise · Kreis keeps its notif
8. **Datenschutz + Impressum** (public chat = public service i DE) ❓
   - Datenschutz: 🤖 drafts 1 page fr README § Online bits + Known gaps (name · msgs · 1 IP/device · no E2E · delete i ⚙️ · server i DE) ➡ app ⓘ link + web `/datenschutz` ➡ 🦠 reads ½ min (rec yes)
   - Impressum (DDG § 5): a 🦠's real name + address public · b c/o address svc (~5-10 €/m, common 4 private sites) (rec) · c none, "private + non-commercial" (👎 grey zone once strangers chat) ❓
   - ⚠️ not legal advice ➡ 1 Impressum generator / lawyer ck b4 th public push

## 🛠️ 🤖 build (aftr picks · ~1 sesh + ½ 4 block)
- room alias `#omm-<name>:scagent.de` (ops creates, like `#omm-kap-*`) · app: fixed top row i 👥 "🍺 Stammtisch · alle Leser" ➡ Kreis chat screen on that room (reuse, no new UI)
- 1st open = join (account made on 1st write, as today) · read wo account? = world-readable like Lesesaal (rec)
- mod: `power_levels` ➡ show "delete (mod)" + "ban" on others' msgs only 4 power ≥ 50 · `Matrix.ban()` new · redact alr there
- block: `m.ignored_user_list` account data + filter i timeline + comments
- client throttle: ≤ 1 msg / 5 s · ≤ 500 chars (stops accidents, not attackers)
- tsts: Robolectric `PublicRoomTest` (row · join · mod btns hidden 4 normal usr · block hides) + `matrix_e2e.py --app` step vs live continuwuity (1 run / 10 min, f2b)
- strings ➡ translate.py --only ui + check_langs (CI langs job)

## 👤 ops (M8 routes)
- create room `#omm-<name>` (public · world-readable · not federated · admin = `@ommadmin`) + 🦠's app account = PL 50 · add to `matrix_setup.py`
- report ➡ ntfy bot (admin room ➡ topic on 🦠's fon) (if ❓5 = ntfy)
- 1 real `/report` lands i th admin room (open since #366)
- captcha support in continuwuity: yes/no 1 line (only if ❓4 ≠ rec)
- db growth alert covers th new room (exists: `omm-db-growth`)
- per-install token (v1.1 · D-092 ❓2): omm-api mints 1-use reg tokens ➡ continuwuity has no admin API 4 that ➡ ops picks th path

## 🔁 wh this changes
- D-073 "friends only til report + mod" ➡ D-100 sets th new gate (report ✔️ + mod ❓5 + block ❓6 + Datenschutz ❓8)
- D-092 ❓3 "v1 audience = friends" ➡ overturned by 🦠 @1205 · ❓1 (Kreis as is) + ❓2 (token aftr v1) = still rec
- D-099 open Kreise: public room covers "find ppl" ➡ C (aftr v1) gets easier, not needed 4 v1
