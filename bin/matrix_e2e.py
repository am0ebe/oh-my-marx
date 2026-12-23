#!/usr/bin/env python3
"""matrix_e2e — smoke tst vs th LIVE Synapse (scagent.de): th same calls th app makes (data/Matrix.kt), end 2 end.

y: MatrixTest only knows a fake server ➡ this proves th real one (token signup · chapter comments · Lesekreis) works.
wh: makes 2 REAL test accounts `e2e-<MMDD-hhmm>-a/-b` + 1 Lesekreis room "e2e Kreis …" (🦠 ok @1121)
  ① chapter room #omm-kap-<kap>: A comments (w MEW page) ➡ B reads it ➡ A deletes it ➡ B sees it gone
  ② Lesekreis: A creates (code) ➡ B joins by code ➡ members · name · chat both ways · B sends an Amen ➡ A sees it
     🖼️ photo: A uploads ➡ B downloads th same bytes w its token · wo token = refused
  ③ guards: signup wo token / w a wrong token = refused · unknown room = soft fail
  ➡ table (step · ✔️/❌) · exit 1 if any ❌ · th Kreis + accounts STAY so 🦠 can look i Element ➡ then --cleanup
  state (ids + test pws) ➡ priv/matrix_e2e_<MMDD-hhmm>.json (1 per run, git-ignored) · token fr android/omm.properties, nvr printed

--app = th same, but th APP side is th real UI (android MatrixLiveTest, Robolectric, gradle -Plive): 📖 ch 8 Note + 👥 chip
  ➡ B reads it ➡ B replies ➡ 💬 sheet shows it ➡ hold = delete · Circle tab: found ➡ B joins ➡ chat both ways ➡ join B's by code
  state ➡ priv/matrix_e2e_app_<MMDD-hhmm>.json (1 per run)

examples:
  bin/matrix_e2e.py                # API-lvl: run all steps ➡ table + how 2 see it i Element
  bin/matrix_e2e.py --app          # UI-lvl: th app's own taps vs live Synapse (~2 min) ➡ table
  bin/matrix_e2e.py --buddy K7XQ2M # 🦠's fon tst, side 2 = a bot on tow: joins his Kreis, prints + answers live (20 min)
  bin/matrix_e2e.py --login        # print evy test login (user + pw) 2 sign in i Element
  bin/matrix_e2e.py --cleanup      # aftr looking: redact leftovers + leave + drop aliases + deactivate ALL test accounts
  bin/matrix_e2e.py --cleanup 1425 # only th run(s) whose state file name hs "1425"
"""
import argparse, datetime, json, pathlib, secrets, sys, time, urllib.error, urllib.parse, urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
PROPS = ROOT / "android" / "omm.properties"
STATE = ROOT / "priv" / "matrix_e2e.json"
SERVER = "scagent.de"
HS = f"https://{SERVER}/_matrix/client/v3"
CODE_ABC = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"   # = Matrix.newCode (no look-alikes)


REG_LOG = ROOT / "priv" / "matrix_register.log"   # 1 line (epoch s) per POST /register fr this box
REG_MAX, REG_WIN = 14, 600   # vps f2b `matrix-register` (ops CLAUDE.md): 15 POST /register / 10 min ➡ ban ALL ports 1 h
RUN_REGS, BUDDY_REGS = 11, 3   # ≈ POSTs per API run (guards + 2 signups × UIA) · per --buddy (1 signup)


def reg_budget(need, now=None):
    """would `need` more signups trip f2b? ➡ exit w th wait · #454 @1130: 2 runs + 1 buddy i 2 min = tow + 🦠's home IP banned 1 h"""
    now = now or time.time()
    recent = [float(x) for x in (REG_LOG.read_text().split() if REG_LOG.exists() else []) if now - float(x) < REG_WIN]
    if len(recent) + need > REG_MAX:
        wait = int(min(recent) + REG_WIN - now) // 60 + 1
        sys.exit(f"🚫 {len(recent)} signups i th last 10 min + {need} = f2b ban (15/10 min ➡ tow + home IP, all ports, 1 h)"
                 f" ➡ wait {wait} min")


def call(method, path, body=None, token=None, base=HS, wait=15):
    """1 HTTP call ➡ (status, json) · never raises on 4xx/5xx (like Matrix.kt's call)"""
    if method == "POST" and path == "/register":
        REG_LOG.parent.mkdir(exist_ok=True)
        with open(REG_LOG, "a") as f:
            f.write(f"{time.time():.0f}\n")
    req = urllib.request.Request(base + path, method=method, data=None if body is None else json.dumps(body).encode(),
                                 headers={"Content-Type": "application/json", "User-Agent": "omm-matrix-e2e"})
    if token:
        req.add_header("Authorization", f"Bearer {token}")
    try:
        with urllib.request.urlopen(req, timeout=wait) as r:
            return r.status, json.loads(r.read() or b"{}")
    except urllib.error.HTTPError as e:
        try:
            return e.code, json.loads(e.read() or b"{}")
        except ValueError:
            return e.code, {}
    except OSError as e:   # 🛟 net blip (TLS handshake timed out mid --cleanup @1223 = traceback, half-cleaned) ➡ HTTP 0, th run goes on
        return 0, {"error": str(e)}


def enc(s): return urllib.parse.quote(s, safe="")


def reg_token():
    if not PROPS.exists():
        sys.exit(f"❌ {PROPS} missing (git-ignored, lives on tow) ➡ no registration token")
    for line in PROPS.read_text().splitlines():
        if line.startswith("omm.regToken="):
            return line.split("=", 1)[1].strip()
    sys.exit("❌ no omm.regToken= i android/omm.properties")


def register(user, pw, token, name):
    """= Matrix.register: UIA 401 ➡ registration_token ➡ dummy · returns (status, json)"""
    body = {"username": user, "password": pw, "initial_device_display_name": "omm e2e"}
    code, r = call("POST", "/register", body)
    for _ in range(3):
        if code != 401:
            break
        done = r.get("completed", [])
        auth = ({"type": "m.login.registration_token", "token": token, "session": r.get("session")}
                if "m.login.registration_token" not in done else {"type": "m.login.dummy", "session": r.get("session")})
        code, r = call("POST", "/register", dict(body, auth=auth))
    if code == 200:
        call("PUT", f"/profile/{enc(r['user_id'])}/displayname", {"displayname": name}, r["access_token"])
    return code, r


def send(tok, room, content, typ="m.room.message"):
    code, r = call("PUT", f"/rooms/{enc(room)}/send/{enc(typ)}/omm{time.time_ns()}", content, tok)
    return r.get("event_id") if code == 200 else None


def messages(tok, room):
    """= Matrix.comments / timeline: last 300, redacted (no body) dropped"""
    code, r = call("GET", f"/rooms/{enc(room)}/messages?dir=b&limit=300", None, tok)
    return [e for e in r.get("chunk", []) if (e.get("type") == "m.room.message" and "body" in e.get("content", {}))
            or e.get("type") == "de.ohmymarx.amen"] if code == 200 else []


class Run:
    def __init__(self):
        self.rows = []

    def step(self, name, ok, note=""):
        self.rows.append((name, bool(ok), note))
        print(f"{'✔️' if ok else '❌'} {name}" + (f" · {note}" if note else ""), flush=True)
        return ok

    def table(self):
        print("\n| # | step | ok | note |\n|---|---|---|---|")
        for i, (n, ok, note) in enumerate(self.rows, 1):
            print(f"| {i} | {n} | {'✔️' if ok else '❌'} | {note} |")
        bad = sum(not ok for _, ok, _ in self.rows)
        print(f"\n{len(self.rows) - bad}/{len(self.rows)} ✔️" + (f" · {bad} ❌" if bad else ""))
        return bad


def run(kap):
    token = reg_token()
    reg_budget(RUN_REGS)
    t = Run()
    stamp = datetime.datetime.now().strftime("%m%d-%H%M")
    code, v = call("GET", "/versions", base=f"https://{SERVER}/_matrix/client")
    if not t.step("server answers /versions", code == 200 and v.get("versions"), f"HTTP {code}"):
        return t.table()

    # ③ guards 1st (cheap, mk nothing)
    c0, _ = call("POST", "/register", {"username": f"e2e-{stamp}-x", "password": secrets.token_hex(16)})
    t.step("signup wo token refused", c0 == 401, f"HTTP {c0} (401 = asks 4 auth)")
    cw, _ = register(f"e2e-{stamp}-x", secrets.token_hex(16), "wrong-" + secrets.token_hex(8), "x")
    t.step("signup w wrong token refused", cw in (401, 403), f"HTTP {cw}")

    users = {}
    for who, name in (("a", "e2e Alice"), ("b", "e2e Bob")):
        uid, pw = f"e2e-{stamp}-{who}", secrets.token_hex(16)
        c, r = register(uid, pw, token, name)
        if t.step(f"register {who} w app token", c == 200, r.get("user_id", f"HTTP {c} {r.get('errcode', '')}")):
            users[who] = {"user_id": r["user_id"], "pw": pw, "token": r["access_token"], "name": name}
    st = {"stamp": stamp, "users": users, "rooms": {}}
    save(st)
    if len(users) < 2:
        return t.table()
    A, B = users["a"]["token"], users["b"]["token"]

    c, r = call("GET", f"/profile/{enc(users['a']['user_id'])}/displayname", None, A)
    t.step("display name set", r.get("displayname") == "e2e Alice", r.get("displayname", f"HTTP {c}"))

    # ① chapter comments
    alias = f"#omm-kap-{kap}:{SERVER}"
    c, r = call("POST", f"/join/{enc(alias)}", {}, A)
    room = r.get("room_id")
    t.step(f"A joins {alias}", c == 200, room or f"HTTP {c}")
    if room:
        st["rooms"]["kap"] = room
        txt = f"e2e test comment {stamp} (deleted by th test)"
        ev = send(A, room, {"msgtype": "m.text", "body": txt, "de.ohmymarx.name": "e2e Alice", "de.ohmymarx.page": 49})
        t.step("A comments w MEW page 49", ev, ev or "")
        cb, _ = call("POST", f"/join/{enc(alias)}", {}, B)
        seen = [e for e in messages(B, room) if e["content"].get("body") == txt]
        t.step("B reads it (txt + page + name)", cb == 200 and seen and seen[0]["content"].get("de.ohmymarx.page") == 49
               and seen[0]["content"].get("de.ohmymarx.name") == "e2e Alice")
        if ev:
            cr, _ = call("PUT", f"/rooms/{enc(room)}/redact/{enc(ev)}/omm{time.time_ns()}", {}, A)
            gone = not any(e["content"].get("body") == txt for e in messages(B, room))
            t.step("A deletes it ➡ gone 4 B", cr == 200 and gone, f"redact HTTP {cr}")
        save(st)

    # ② Lesekreis
    code_ = "".join(secrets.choice(CODE_ABC) for _ in range(6))
    kname = f"e2e Kreis {stamp}"
    c, r = call("POST", "/createRoom", {
        "name": kname, "room_alias_name": f"omm-kreis-{code_.lower()}", "visibility": "private", "preset": "public_chat",
        "topic": f"👥 Oh My Marx Lesekreis · Code {code_} · e2e tst", "initial_state": [
            {"type": "m.room.history_visibility", "state_key": "", "content": {"history_visibility": "shared"}}]}, A)
    kroom = r.get("room_id")
    kalias = f"#omm-kreis-{code_.lower()}:{SERVER}"
    if t.step("A creates Lesekreis", c == 200, f"{kalias}" if kroom else f"HTTP {c} {r.get('errcode', '')}"):
        st["rooms"]["kreis"], st["kreis_alias"], st["kreis_code"] = kroom, kalias, code_
        save(st)
        c, r = call("POST", f"/join/{enc(kalias)}", {}, B)
        t.step("B joins by code", c == 200 and r.get("room_id") == kroom, f"code {code_}")
        c, r = call("GET", f"/rooms/{enc(kroom)}/joined_members", None, A)
        names = {v.get("display_name") for v in r.get("joined", {}).values()}
        t.step("members = both, w names", {"e2e Alice", "e2e Bob"} <= names, " · ".join(sorted(n for n in names if n)))
        c, r = call("GET", f"/rooms/{enc(kroom)}/state/m.room.name", None, B)
        t.step("B sees Kreis name", r.get("name") == kname, r.get("name", f"HTTP {c}"))
        ma, mb = f"Hallo Bob, hier Alice ({stamp})", f"Hallo Alice, Bob liest mit ({stamp})"
        send(A, kroom, {"msgtype": "m.text", "body": ma, "de.ohmymarx.name": "e2e Alice"})
        t.step("A ➡ B chat", any(e["content"].get("body") == ma for e in messages(B, kroom)))
        send(B, kroom, {"msgtype": "m.text", "body": mb, "de.ohmymarx.name": "e2e Bob"})
        t.step("B ➡ A chat", any(e["content"].get("body") == mb for e in messages(A, kroom)))
        photo(t, A, B, kroom)
        day = datetime.date.today().isoformat()
        send(B, kroom, {"day": day, "de.ohmymarx.name": "e2e Bob"}, "de.ohmymarx.amen")
        t.step("B Amen ➡ A sees it", any(e["type"] == "de.ohmymarx.amen" and e["content"].get("day") == day
                                          for e in messages(A, kroom)), day)

    c, _ = call("POST", f"/join/{enc('#omm-kreis-nope00:' + SERVER)}", {}, A)
    t.step("unknown Kreis code = soft fail", c == 404, f"HTTP {c}")
    save(st)
    bad = t.table()
    if st.get("kreis_alias"):
        print(f"\n👀 see it i Element (app.element.io · homeserver {SERVER}):\n"
              f"  join {st['kreis_alias']}  (own account, o th test user: bin/matrix_e2e.py --login)\n"
              f"  {alias} shows 1 deleted msg by {users['a']['user_id']}\n"
              f"  done looking ➡ bin/matrix_e2e.py --cleanup")
    return bad


# a real JPEG (2×2 px red, 287 bytes = `convert -size 2x2 xc:'#b3261e' -strip -quality 60 jpg:-`) ➡ th 🖼️ round-trip needs no image lib
JPEG_1PX = bytes.fromhex(
    "ffd8ffe000104a46494600010100000100010000ffdb0043000d090a0b0a080d0b0a"
    "0b0e0e0d0f13201513121213271c1e17202e2931302e292d2c333a4a3e333646372c"
    "2d405741464c4e525352323e5a615a50604a51524fffdb0043010e0e0e1311132615"
    "15264f352d354f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f"
    "4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4f4fffc000110800020002030122"
    "00021101031101ffc4001500010100000000000000000000000000000005ffc40014"
    "100100000000000000000000000000000000ffc40015010101000000000000000000"
    "00000000000506ffc40014110100000000000000000000000000000000ffda000c03"
    "010002110311003f008200f54bffd9")


def raw(method, url, data=None, token=None, mime=None, wait=30):
    """1 HTTP call w raw bytes (media) ➡ (status, bytes) · never raises on 4xx/5xx"""
    req = urllib.request.Request(url, method=method, data=data, headers={"User-Agent": "omm-matrix-e2e"})
    if mime:
        req.add_header("Content-Type", mime)
    if token:
        req.add_header("Authorization", f"Bearer {token}")
    try:
        with urllib.request.urlopen(req, timeout=wait) as r:
            return r.status, r.read()
    except urllib.error.HTTPError as e:
        return e.code, e.read()
    except OSError as e:
        return 0, str(e).encode()


def photo(t, A, B, room):
    """🖼️ #618 th app's photo path vs th live server (Matrix.upload · imageContent · media), nvr proven live b4 #679:
    A uploads (media v3) ➡ m.image ➡ B finds it + downloads th same bytes w its token (client v1) · no token = refused"""
    c, r = raw("POST", f"https://{SERVER}/_matrix/media/v3/upload?filename=image.jpg", JPEG_1PX, A, "image/jpeg")
    mxc = (json.loads(r).get("content_uri", "") if c == 200 else "")
    if not t.step("A uploads a photo", mxc.startswith("mxc://"), mxc or f"HTTP {c}"):
        return
    send(A, room, {"msgtype": "m.image", "body": "image.jpg", "url": mxc, "de.ohmymarx.name": "e2e Alice",
                   "info": {"mimetype": "image/jpeg", "w": 2, "h": 2, "size": len(JPEG_1PX)}})
    got = next((e["content"].get("url") for e in messages(B, room) if e["content"].get("msgtype") == "m.image"), None)
    t.step("B sees th photo msg", got == mxc, got or "no m.image i th timeline")
    dl = f"https://{SERVER}/_matrix/client/v1/media/download/{mxc[len('mxc://'):]}"
    c, b = raw("GET", dl, token=B)
    t.step("B downloads th same bytes (w token)", c == 200 and b == JPEG_1PX, f"HTTP {c} · {len(b)} B")
    c, _ = raw("GET", dl)
    t.step("photo wo token = refused", c in (401, 403, 404), f"HTTP {c}")


def save(st):
    """1 file per run (matrix_e2e_<stamp>.json) ➡ a newer run nvr overwrites an older run's --cleanup handle"""
    f = STATE.parent / f"matrix_e2e_{st['stamp']}.json"
    f.parent.mkdir(exist_ok=True)
    f.write_text(json.dumps(st, indent=1))
    f.chmod(0o600)


def state_files():
    """evy API run + evy MatrixLiveTest run (--app) + legacy matrix_e2e.json · each = 1 set o test accounts still live"""
    return sorted(STATE.parent.glob("matrix_e2e*.json"))


def load_state():
    fs = state_files()
    if not fs:
        sys.exit(f"no {STATE.parent}/matrix_e2e*.json ➡ nothing 2 do (run bin/matrix_e2e.py [--app] 1st)")
    return [(f, json.loads(f.read_text())) for f in fs]


def own_msgs(u, room):
    """ids o evy msg / Amen this test user sent i room (not yet redacted)"""
    c, r = call("GET", f"/rooms/{enc(room)}/messages?dir=b&limit=300", None, u["token"])
    return [e["event_id"] for e in r.get("chunk", []) if c == 200 and e.get("sender") == u["user_id"]
            and e.get("type") in ("m.room.message", "de.ohmymarx.amen") and e.get("content")]


def cleanup_one(st, t):
    users = st["users"]
    # old shape: 1 Kreis alias made by a · new (--app): [[alias, who], …]
    aliases = st.get("aliases") or ([[st["kreis_alias"], "a"]] if st.get("kreis_alias") else [])
    for alias, who in aliases:
        if who in users:
            c, _ = call("DELETE", f"/directory/room/{enc(alias)}", None, users[who]["token"])
            # 401 = its creator deleted itself (--app step 12) ➡ only a Synapse admin could drop it now
            t.step(f"drop alias {alias}", c in (200, 401, 404), f"HTTP {c}" + (" · creator gone, alias stays" if c == 401 else ""))
    for who, u in users.items():
        c, _ = call("GET", "/account/whoami", None, u["token"])
        if c == 401:   # deleted itself (--app step 12: ⚙️ Delete account) ➡ Synapse alr left its rooms
            t.step(f"{u['user_id']} alr deleted", True, "token dead ➡ nothing 2 leave")
            continue
        for room in st["rooms"].values():
            left = own_msgs(u, room)   # a crashed run can leave a comment i a public chapter room ➡ redact it
            for ev in left:
                call("PUT", f"/rooms/{enc(room)}/redact/{enc(ev)}/omm{time.time_ns()}", {}, u["token"])
            c, _ = call("POST", f"/rooms/{enc(room)}/leave", {}, u["token"])
            # 401 = token died betw th whoami above + here (o whoami blipped): account gone = it alr left
            t.step(f"{who} leaves {room}", c in (200, 401, 403, 404), f"HTTP {c}" + (f" · {len(left)} msg redacted" if left else ""))
        c, _ = call("POST", "/account/deactivate", {"erase": False, "auth": {
            "type": "m.login.password", "identifier": {"type": "m.id.user", "user": u["user_id"]}, "password": u["pw"]}},
            u["token"])
        t.step(f"deactivate {u['user_id']}", c in (200, 401), f"HTTP {c}" + (" (alr gone)" if c == 401 else ""))


def cleanup(only=""):
    bad = 0
    for f, st in load_state():
        if only not in f.name:
            continue
        print(f"── {f.name}")
        t = Run()
        cleanup_one(st, t)
        b = t.table()
        if not b:
            f.unlink()
        bad += b
    return bad


KAPS = [f"v{i}" for i in range(1, 7)] + [str(i) for i in range(1, 26)]   # = data/book_jobs/de: 6 Vorworte + 25 Kapitel


def buddy(code, minutes):
    """🦠's chat tst wo a 2nd fon: 1 test account = side 2 · joins his Kreis by code + evy chapter room tht exists
    ➡ prints wh he writes (Kreis msg · Amen · chapter comment) live + answers each Kreis msg ➡ he taps „Aktualisieren"
    ➡ th account stays 4 --cleanup (same as a normal run)"""
    token = reg_token()
    reg_budget(BUDDY_REGS)
    stamp = datetime.datetime.now().strftime("%m%d-%H%M") + "-buddy"   # own state file, nvr a same-minute run's
    uid, pw = f"e2e-{stamp}", secrets.token_hex(16)
    c, r = register(uid, pw, token, "Genosse Testbot")
    if c != 200:
        sys.exit(f"❌ register HTTP {c} {r.get('errcode', '')}")
    me = {"user_id": r["user_id"], "pw": pw, "token": r["access_token"], "name": "Genosse Testbot"}
    st = {"stamp": stamp, "users": {"buddy": me}, "rooms": {}}
    save(st)
    T = me["token"]
    c, r = call("POST", f"/join/{enc(f'#omm-kreis-{code.lower()}:{SERVER}')}", {}, T)
    if c != 200:
        sys.exit(f"❌ Kreis code {code}: HTTP {c} {r.get('errcode', '')} ➡ typo? (6 chars, fr Einladen) · account stays ➡ --cleanup")
    kroom = st["rooms"]["kreis"] = r["room_id"]
    names = {v.get("display_name") for v in call("GET", f"/rooms/{enc(kroom)}/joined_members", None, T)[1].get("joined", {}).values()}
    print(f"✔️ joined Kreis {code} · members: {' · '.join(sorted(n for n in names if n))}")
    for k in KAPS:   # only rooms someone alr commented i exist ➡ rest = 404, skipped
        c, r = call("POST", f"/join/{enc(f'#omm-kap-{k}:{SERVER}')}", {}, T)
        if c == 200:
            st["rooms"][f"kap{k}"] = r["room_id"]
    save(st)
    kap_of = {v: k[3:] for k, v in st["rooms"].items() if k.startswith("kap")}
    print(f"👀 watching {len(kap_of)} chapter rooms: {' '.join(sorted(kap_of.values()))} (a new one = not seen, tell me the chapter)")
    send(T, kroom, {"msgtype": "m.text", "body": f"🤖 Testbot ist da ({stamp}) · schreib was, ich antworte",
                    "de.ohmymarx.name": "Genosse Testbot"})
    send(T, kroom, {"day": datetime.date.today().isoformat(), "de.ohmymarx.name": "Genosse Testbot"}, "de.ohmymarx.amen")
    print("➡ fon: 👥 Kreis ➡ „Aktualisieren“ ➡ my hello + Amen shd show · then write · Amen · chapter Note w 👥\n", flush=True)

    c, r = call("GET", "/sync?timeout=0&filter=" + enc(json.dumps({"room": {"timeline": {"limit": 0}}})), None, T)
    since, end = r.get("next_batch"), time.time() + minutes * 60
    while time.time() < end and since:
        try:
            c, r = call("GET", f"/sync?timeout=20000&since={enc(since)}", None, T, wait=40)   # long poll, real-ti
        except OSError as ex:   # net hiccup / proxy cut ➡ same `since` again, nothing lost
            c, r = 0, {"err": str(ex)}
        if c != 200:
            time.sleep(5)
            continue
        since = r.get("next_batch", since)
        for room, data in r.get("rooms", {}).get("join", {}).items():
            for e in data.get("timeline", {}).get("events", []):
                if e.get("sender") == me["user_id"] or e.get("type") not in ("m.room.message", "de.ohmymarx.amen"):
                    continue
                who = e.get("content", {}).get("de.ohmymarx.name") or e.get("sender")
                at = datetime.datetime.now().strftime("%H:%M:%S")
                if e["type"] == "de.ohmymarx.amen":
                    print(f"{at} 🙏 Amen fr {who} · day {e['content'].get('day')}", flush=True)
                elif room == kroom:
                    body = e["content"].get("body", "")
                    print(f"{at} 💬 Kreis · {who}: {body}", flush=True)
                    send(T, kroom, {"msgtype": "m.text", "body": f"🤖 angekommen ({at}): „{body[:80]}\"",
                                    "de.ohmymarx.name": "Genosse Testbot"})
                else:
                    p = e["content"].get("de.ohmymarx.page")
                    print(f"{at} 📖 Kap {kap_of.get(room, '?')}" + (f" S. {p}" if p else "") +
                          f" · {who}: {e['content'].get('body', '')}", flush=True)
                    # #596: answer on th same page ➡ 🦠 sees a stranger's Note i th Lesesaal ➡ hold ➡ 🙈 hide (D-105) = it's gone
                    reply = {"msgtype": "m.text", "body": f"🤖 gelesen ({at}) · halt mich gedrückt ➡ 🙈 ausblenden",
                             "de.ohmymarx.name": "Genosse Testbot"}
                    if p is not None:
                        reply["de.ohmymarx.page"] = p
                    send(T, room, reply)
    print(f"\n⏱️ {minutes} min up · account {me['user_id']} stays ➡ bin/matrix_e2e.py --cleanup {stamp}")
    return 0


def app_run():
    """MatrixLiveTest = th real app UI (Robolectric) vs live Synapse ➡ gradle -Plive ➡ its rows as a table"""
    import os, subprocess
    env = dict(os.environ, JAVA_HOME=str(pathlib.Path.home() / ".local/opt/jdk21"), ANDROID_HOME=str(pathlib.Path.home() / "Android/Sdk"))
    t0 = time.time()
    print("🤖 gradle MatrixLiveTest -Plive (real app UI ➡ scagent.de, ~2 min) …", flush=True)
    # :app: only (🐛 QA @1223: bare `testDebugUnitTest --tests` also asks appkit's :selfupdate ➡ "No tests found" ➡ --app died b4 step 1)
    p = subprocess.run(["./gradlew", "--offline", "-q", ":app:testDebugUnitTest", "--tests", "*MatrixLiveTest*", "-Plive", "--rerun"],
                       cwd=ROOT / "android", env=env, capture_output=True, text=True)
    new = [f for f in STATE.parent.glob("matrix_e2e_app_*.json") if f.stat().st_mtime >= t0]
    if not new:
        print(p.stdout[-3000:], p.stderr[-3000:], sep="\n")
        sys.exit("❌ no state written ➡ test skipped o crashed b4 step 1 (see gradle output above)")
    st = json.loads(max(new, key=lambda f: f.stat().st_mtime).read_text())
    t = Run()
    t.rows = [(n, ok, note) for n, ok, note in st["rows"]]
    bad = t.table()
    if p.returncode and not bad:   # crash aftr th last row (eg a UI node not found)
        print(p.stderr[-2000:])
        bad = 1
        print("❌ gradle failed aftr th last ✔️ row ➡ app/build/reports/tests/testDebugUnitTest/index.html")
    print("\n➡ accounts + Kreise stay 4 a look i Element · done ➡ bin/matrix_e2e.py --cleanup")
    return bad


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-k", "--kap", default="8", help="chapter room 4 th comment step (dflt 8 = #omm-kap-8)")
    ap.add_argument("-l", "--login", action="store_true", help="print th e2e-a login 4 Element")
    ap.add_argument("-a", "--app", action="store_true", help="th REAL app UI (MatrixLiveTest, Robolectric) vs live Synapse")
    ap.add_argument("-c", "--cleanup", nargs="?", const="", metavar="MATCH",
                    help="redact leftovers · leave · drop aliases · deactivate test accounts (all, o only state files whose name hs MATCH)")
    ap.add_argument("-b", "--buddy", metavar="CODE", help="side 2 4 🦠's fon tst: join his Kreis (6-char code) + answer live")
    ap.add_argument("-t", "--time", type=int, default=20, metavar="MIN", help="--buddy: how long it listens (dflt 20 min)")
    a = ap.parse_args()
    if a.buddy:
        return buddy(a.buddy.strip(), a.time)
    if a.login:
        for f, st in load_state():
            for who, u in st["users"].items():
                print(f"{f.name} · {who} · homeserver {SERVER} · user {u['user_id']} · pw {u['pw']}")
        return 0
    return 1 if (cleanup(a.cleanup) if a.cleanup is not None else app_run() if a.app else run(a.kap.lower())) else 0


if __name__ == "__main__":
    sys.exit(main())
