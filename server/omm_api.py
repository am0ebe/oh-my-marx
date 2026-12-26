#!/usr/bin/env python3
"""omm_api — Oh My Marx community counter (step ① o notes.md § community).

"👥 34× gelesen" on a book page · "Heute 12 × Amen ☭" on Home. Social proof, nothing else.

Privacy by construction (no accounts, no ids, no history):
  - th app sends a random token that changes evy day (+ th page keys it just read)
  - th token is only kept 4 TODAY, 2 count each reader once per page per day
  - at th 1st write o a new day all o yesterday's tokens r deleted ➡ only totals remain
  - IPs r never stored (only held i RAM 4 th rate limit, 1 min)

stdlib only (http.server + sqlite3) ➡ a 50 MB alpine image, nothing 2 patch.

    python3 omm_api.py --db omm.db --port 8000
    POST /v1/read  {"token": "...", "keys": ["p:247", "p:248"]}   ➡ {"ok": true}
    POST /v1/amen  {"token": "..."}                               ➡ {"ok": true}
    GET  /v1/stats?keys=p:247|p:248                               ➡ {"reads": {"p:247": 34}, "amen_today": 12, "readers_today": 30}
    GET  /v1/health                                               ➡ {"ok": true}
"""
from __future__ import annotations

import argparse
import ipaddress
import json
import re
import sqlite3
import threading
import time
from collections import defaultdict, deque
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse
from zoneinfo import ZoneInfo

TZ = ZoneInfo("Europe/Berlin")          # "today" = th server's day, th client can't fake it
TOKEN = re.compile(r"^[A-Za-z0-9_-]{16,64}$")
KEY = re.compile(r"^p:[1-9][0-9]{0,3}$")   # p:247 = MEW page = th only key th app sends · ≤ 9999 rows i `reads` 4ever (night F8: free keys ≈ 3.4 M rows/day/IP) · new key kind ➡ add its exact shape here
MAX_KEYS = 20
MAX_BODY = 4096
RATE = 120                               # writes per client per minute (client = IPv4 addr · IPv6 /64, rate_key)
READ_RATE = 600                          # GET /v1/stats per client per minute (was unlimited · th app: 1 per rest on a page o per 20 pages, adr D-119 · b4: 1 per page turn)
# 🛡️ review_1225 (D-117): a fresh token costs nothing + leaves ≤ 21 `seen` rows til midnight ➡ RATE alone = 3.6 M rows / day / IP
#   on th VPS disk ➡ a day holds this many readers, th nxt new one gets 429 (known tokens go on · totals untouched)
MAX_TOKENS = 50_000
# 🛡️ review_1225: 1 thread per connection + no socket timeout = a client th sends headers + no body holds its thread 4ever
TIMEOUT = 10                             # s per socket read / write


def rate_key(ip: str) -> str:
    """who th rate limit counts: IPv4 = th address · IPv6 = its /64 (1 line = 2^64 addrs ➡ per-address = no limit)
    · v4-mapped = th v4 client · not an IP (junk header) = th txt, cut 2 64 chars"""
    ip = ip.strip()[:64] or "?"
    try:
        a = ipaddress.ip_address(ip)
    except ValueError:
        return ip
    if a.version == 4:
        return str(a)
    if a.ipv4_mapped:
        return str(a.ipv4_mapped)
    return str(ipaddress.ip_address(int(a) >> 64 << 64)) + "/64"

SCHEMA = """
CREATE TABLE IF NOT EXISTS seen  (day TEXT, token TEXT, key TEXT, PRIMARY KEY (day, token, key));
CREATE TABLE IF NOT EXISTS reads (key TEXT PRIMARY KEY, n INTEGER NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS amen  (day TEXT PRIMARY KEY, n INTEGER NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS meta  (k TEXT PRIMARY KEY, v TEXT);
"""


def today() -> str:
    return datetime.now(TZ).date().isoformat()


class Store:
    """1 sqlite file, 1 lock (tiny traffic) · seen = today's dedupe rows only"""

    def __init__(self, path: str, max_tokens: int = MAX_TOKENS):
        self.db = sqlite3.connect(path, check_same_thread=False, isolation_level=None)
        self.db.execute("PRAGMA journal_mode=WAL")
        self.db.executescript(SCHEMA)
        self.lock = threading.Lock()
        self.max_tokens = max_tokens
        # th day th `seen` rows belong 2 + how many readers it holds (= readers_today · th cap) · kept i RAM: counting
        #   them per request = a scan o up 2 a million rows under th lock, on a GET nobody rate-limits
        row = self.db.execute("SELECT v FROM meta WHERE k='day'").fetchone()
        self.day = row[0] if row else None
        self.tokens = self._count(self.day)

    def _count(self, day: str | None) -> int:
        return self.db.execute("SELECT COUNT(*) FROM seen WHERE day = ? AND key = '_any'", (day,)).fetchone()[0] if day else 0

    def _roll(self, day: str) -> None:
        # new day ➡ forget all tokens (privacy: no token outlives its day)
        if self.day != day:
            self.db.execute("DELETE FROM seen WHERE day < ?", (day,))
            self.db.execute("INSERT OR REPLACE INTO meta VALUES ('day', ?)", (day,))

    def _write(self, token: str, rows) -> bool:
        """1 reader's write as 1 transaction · False = th day is full + this token is new (nothing written)
        any error ➡ ROLLBACK + raise: th connection must nvr stay inside a BEGIN (disk full once = evy later write dead)"""
        day = today()
        with self.lock:
            self.db.execute("BEGIN")
            try:
                self._roll(day)
                held = self.tokens if self.day == day else self._count(day)
                new = self.db.execute("INSERT OR IGNORE INTO seen VALUES (?, ?, '_any')", (day, token)).rowcount  # readers_today
                if new and held >= self.max_tokens:
                    self.db.execute("ROLLBACK")
                    return False
                rows(day)
                self.db.execute("COMMIT")
            except BaseException:
                try:
                    self.db.execute("ROLLBACK")
                except sqlite3.Error:
                    pass          # nothing open (BEGIN itself failed) = fine
                raise
            self.day, self.tokens = day, held + new   # only what's committed counts
            return True

    def read(self, token: str, keys: list[str]) -> bool:
        def rows(day: str) -> None:
            for k in keys:
                cur = self.db.execute("INSERT OR IGNORE INTO seen VALUES (?, ?, ?)", (day, token, k))
                if cur.rowcount:  # 1st time this token read this key today
                    self.db.execute("INSERT INTO reads VALUES (?, 1) ON CONFLICT(key) DO UPDATE SET n = n + 1", (k,))
        return self._write(token, rows)

    def amen(self, token: str) -> bool:
        def rows(day: str) -> None:
            cur = self.db.execute("INSERT OR IGNORE INTO seen VALUES (?, ?, '_amen')", (day, token))
            if cur.rowcount:
                self.db.execute("INSERT INTO amen VALUES (?, 1) ON CONFLICT(day) DO UPDATE SET n = n + 1", (day,))
        return self._write(token, rows)

    def stats(self, keys: list[str]) -> dict:
        day = today()
        with self.lock:
            q = ",".join("?" * len(keys))  # f-string below = only "?" placeholders, values bound ➡ B608 false alarm
            reads = dict(self.db.execute(f"SELECT key, n FROM reads WHERE key IN ({q})", keys).fetchall()) if keys else {}  # nosec B608
            amen = (self.db.execute("SELECT n FROM amen WHERE day = ?", (day,)).fetchone() or (0,))[0]
            readers = self.tokens if self.day == day else 0   # no write yet today = nobody yet
        return {"reads": reads, "amen_today": amen, "readers_today": readers}


class Limiter:
    """sliding 60 s window per client (rate_key), RAM only"""

    MAX_IPS = 10_000

    def __init__(self, per_min: int):
        self.per_min = per_min
        self.hits: dict[str, deque] = defaultdict(deque)
        self.lock = threading.Lock()
        self.pruned = float("-inf")

    def ok(self, ip: str) -> bool:
        now = time.monotonic()
        with self.lock:
            # ≤ MAX_IPS clients held, hard (review_1225): table full + a NEW client ➡ 1st forget evy client whose NEWEST
            #   hit is > 60 s old (was "drop empty queues" = only clients th came back ➡ a 1-hit IP stayed 4ever), ≤ 1× / s
            #   · still full (> 10 k live clients i 1 min = a flood, not readers) ➡ th new one waits, known ones go on
            if ip not in self.hits and len(self.hits) >= self.MAX_IPS:
                if now - self.pruned >= 1:
                    self.pruned = now
                    self.hits = defaultdict(deque, {k: v for k, v in self.hits.items() if v and now - v[-1] <= 60})
                if len(self.hits) >= self.MAX_IPS:
                    return False
            q = self.hits[ip]
            while q and now - q[0] > 60:
                q.popleft()
            full = len(q) >= self.per_min
            if not full:
                q.append(now)
            return not full


def make_handler(store: Store, limiter: Limiter):
    reads = Limiter(READ_RATE)

    class H(BaseHTTPRequestHandler):
        server_version = "omm/1"
        sys_version = ""            # `Server:` said "omm/1 Python/3.x.y" = th exact runtime 2 anyone (review_1225)

        def version_string(self):
            return self.server_version
        timeout = TIMEOUT           # socket timeout (StreamRequestHandler.setup) · a stalled client frees its thread

        def send_error(self, code, message=None, explain=None):
            # http.server's own errors (unknown method · broken request line) = an HTML page th echoes th request
            #   ➡ same JSON as th rest, th status phrase only (nothing o th client's input comes back)
            self.close_connection = True
            try:
                self._send(code, {"error": self.responses.get(code, ("error",))[0].lower()})
            except OSError:
                pass

        def log_message(self, *a):  # no access log = no IPs on disk
            pass

        def _send(self, code: int, obj: dict) -> None:
            body = json.dumps(obj).encode()
            self.send_response(code)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            self.wfile.write(body)

        def _ip(self) -> str:
            # behind Caddy: th real client = X-Forwarded-For's 1st hop
            # ⚠️ night F9: trusts XFF blindly ➡ only safe behind a proxy th REPLACES a client-sent XFF (Caddy ≥ 2.5 does,
            #    untrusted XFF dropped) · port reachable wo th proxy ➡ anyone picks their own rate-limit key (SERVICE.md § 1)
            return rate_key((self.headers.get("X-Forwarded-For") or self.client_address[0]).split(",")[0])

        def do_GET(self):
            u = urlparse(self.path)
            if u.path == "/v1/health":
                return self._send(200, {"ok": True})
            if u.path == "/v1/stats":
                if not reads.ok(self._ip()):
                    return self._send(429, {"error": "slow down"})
                # | separated (keys may contain commas: v:8,9)
                keys = [k for k in parse_qs(u.query).get("keys", [""])[0].split("|") if k][:MAX_KEYS]
                if not all(KEY.match(k) for k in keys):
                    return self._send(400, {"error": "bad key"})
                try:
                    return self._send(200, store.stats(keys))
                except sqlite3.Error:
                    return self._send(503, {"error": "store"})
            self._send(404, {"error": "not found"})

        def do_POST(self):
            if not limiter.ok(self._ip()):
                return self._send(429, {"error": "slow down"})
            # evy bad input below = an answer, nvr an exception: an uncaught one kills th thread wo a reply + socketserver
            #   prints a traceback w th peer address (review_1225: "Content-Length: abc" did)
            try:
                n = int(self.headers.get("Content-Length") or 0)
            except ValueError:
                return self._send(400, {"error": "body"})
            if n <= 0 or n > MAX_BODY:
                return self._send(413 if n > MAX_BODY else 400, {"error": "body"})
            try:
                raw = self.rfile.read(n)
            except OSError:                     # body nvr came (TIMEOUT) / link cut ➡ just hang up
                self.close_connection = True
                return
            try:
                data = json.loads(raw)
            except (ValueError, UnicodeDecodeError, RecursionError):   # "[[[[…" deeper than th interpreter's stack
                return self._send(400, {"error": "json"})
            token = data.get("token") if isinstance(data, dict) else None
            if not isinstance(token, str) or not TOKEN.match(token):
                return self._send(400, {"error": "token"})
            path = urlparse(self.path).path
            try:
                if path == "/v1/read":
                    keys = data.get("keys")
                    if not isinstance(keys, list) or not 0 < len(keys) <= MAX_KEYS or not all(isinstance(k, str) and KEY.match(k) for k in keys):
                        return self._send(400, {"error": "keys"})
                    ok = store.read(token, keys)
                elif path == "/v1/amen":
                    ok = store.amen(token)
                else:
                    return self._send(404, {"error": "not found"})
            except sqlite3.Error:               # disk full · locked · … ➡ say so, th nxt write starts clean (Store._write)
                return self._send(503, {"error": "store"})
            self._send(200, {"ok": True}) if ok else self._send(429, {"error": "full today"})

    H.store, H.limiter, H.reads = store, limiter, reads         # 🧪 seam: tsts reach th live objects
    return H


def serve(db: str, host: str, port: int) -> ThreadingHTTPServer:
    srv = ThreadingHTTPServer((host, port), make_handler(Store(db), Limiter(RATE)))
    srv.daemon_threads = True
    return srv


if __name__ == "__main__":
    ap = argparse.ArgumentParser(description="Oh My Marx community counter")
    ap.add_argument("--db", default="omm.db")
    # 0.0.0.0 = container port, Caddy fronts it (B104)
    ap.add_argument("--host", default="0.0.0.0")  # nosec B104
    ap.add_argument("--port", type=int, default=8000)
    a = ap.parse_args()
    print(f"omm_api on {a.host}:{a.port} · db {a.db}", flush=True)
    serve(a.db, a.host, a.port).serve_forever()
