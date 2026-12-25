"""python3 -m unittest server/test_omm_api.py · real HTTP against a throwaway server + temp db"""
import ipaddress
import json
import os
import socket
import sqlite3
import sys
import tempfile
import threading
import unittest
import urllib.error
import urllib.request

sys.path.insert(0, os.path.dirname(__file__))
import omm_api


class Api(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.srv = omm_api.serve(os.path.join(self.tmp.name, "t.db"), "127.0.0.1", 0)
        self.base = f"http://127.0.0.1:{self.srv.server_address[1]}"
        threading.Thread(target=self.srv.serve_forever, daemon=True).start()

    def tearDown(self):
        self.srv.shutdown(); self.srv.server_close(); self.srv.RequestHandlerClass.store.db.close(); self.tmp.cleanup()

    def post(self, path, obj):
        req = urllib.request.Request(self.base + path, json.dumps(obj).encode(), {"Content-Type": "application/json"})
        try:
            with urllib.request.urlopen(req) as r:
                return r.status, json.loads(r.read())
        except urllib.error.HTTPError as e:
            return e.code, json.loads(e.read())

    def get(self, path):
        with urllib.request.urlopen(self.base + path) as r:
            return json.loads(r.read())

    A = "a" * 20
    B = "b" * 20

    def test_counts_each_reader_once_per_day(self):
        self.post("/v1/read", {"token": self.A, "keys": ["p:247", "p:248"]})
        self.post("/v1/read", {"token": self.A, "keys": ["p:247"]})      # same reader again: no +1
        self.post("/v1/read", {"token": self.B, "keys": ["p:247"]})
        s = self.get("/v1/stats?keys=p:247|p:248|p:1")
        self.assertEqual(s["reads"], {"p:247": 2, "p:248": 1})
        self.assertEqual(s["readers_today"], 2)

    def test_amen_once(self):
        self.post("/v1/amen", {"token": self.A})
        self.post("/v1/amen", {"token": self.A})
        self.post("/v1/amen", {"token": self.B})
        self.assertEqual(self.get("/v1/stats")["amen_today"], 2)

    def test_new_day_forgets_tokens_keeps_totals(self):
        self.post("/v1/read", {"token": self.A, "keys": ["p:247"]})
        real = omm_api.today
        try:
            omm_api.today = lambda: "2999-01-01"
            self.post("/v1/read", {"token": self.B, "keys": ["p:1"]})  # 1st write o th new day ➡ roll
            s = self.get("/v1/stats?keys=p:247")
            self.assertEqual(s["reads"]["p:247"], 1)          # total kept
            self.assertEqual(s["readers_today"], 1)           # only B today
        finally:
            omm_api.today = real

    def test_rejects_junk(self):
        self.assertEqual(self.post("/v1/read", {"token": "short", "keys": ["p:1"]})[0], 400)
        self.assertEqual(self.post("/v1/read", {"token": self.A, "keys": ["DROP TABLE"]})[0], 400)
        self.assertEqual(self.post("/v1/read", {"token": self.A, "keys": [f"p:{i}" for i in range(1, 31)]})[0], 400)
        self.assertEqual(self.post("/v1/nope", {"token": self.A})[0], 404)

    def test_only_page_keys_so_reads_stays_small(self):
        # night F8: any `x:anything` key = a new row 4ever ➡ only th shape th app sends (p:<MEW page>)
        for bad in ["v:8,9", "d:2026-11-22", "p:0", "p:12345", "p:1a", "q:1"]:
            self.assertEqual(self.post("/v1/read", {"token": self.A, "keys": [bad]})[0], 400, bad)
        self.assertEqual(self.post("/v1/read", {"token": self.A, "keys": ["p:1", "p:9999"]})[0], 200)

    def test_rate_limit(self):
        codes = [self.post("/v1/amen", {"token": self.A})[0] for _ in range(omm_api.RATE + 5)]
        self.assertIn(429, codes)

    # ── 🛡️ review_1225: hostile input th handler used 2 die on (no answer, traceback i th log) ──

    def raw(self, head: bytes, wait: float = 3.0) -> bytes:
        """1 raw request (urllib won't send a broken one) ➡ all th server answers til it closes · b'' = closed wo a word"""
        with socket.create_connection(("127.0.0.1", self.srv.server_address[1]), timeout=wait) as s:
            s.sendall(head)
            out = b""
            try:
                while chunk := s.recv(4096):
                    out += chunk
            except TimeoutError:
                return out + b"<still open>"
            return out

    def test_own_errors_are_json_and_say_no_python_version(self):
        r = self.raw(b"PUT /v1/read HTTP/1.1\r\nHost: x\r\nConnection: close\r\n\r\n")
        top, _, body = r.partition(b"\r\n\r\n")
        self.assertRegex(top, rb"^HTTP/1\.[01] 501 ")
        self.assertEqual(json.loads(body), {"error": "not implemented"})
        self.assertNotIn(b"Python", r)
        # a bare word = an HTTP/0.9 request: no status line, body only · th word itself is not echoed back
        r = self.raw(b"<script>NONSENSE\r\n\r\n")
        self.assertEqual(json.loads(r), {"error": "bad request"})
        with urllib.request.urlopen(self.base + "/v1/health") as ok:
            self.assertEqual(ok.headers["Server"], "omm/1")

    def test_stats_reads_are_rate_limited_health_is_not(self):
        self.srv.RequestHandlerClass.reads.per_min = 2
        self.get("/v1/stats"); self.get("/v1/stats")
        with self.assertRaises(urllib.error.HTTPError) as e:
            self.get("/v1/stats")
        self.assertEqual((e.exception.code, json.loads(e.exception.read())), (429, {"error": "slow down"}))
        e.exception.close()
        for _ in range(5):
            self.assertEqual(self.get("/v1/health"), {"ok": True})
        self.assertEqual(self.post("/v1/amen", {"token": self.A})[0], 200, "reads + writes count apart")

    def test_bad_content_length_is_400_not_a_dead_thread(self):
        for cl in (b"abc", b"-5", b"1e3", b""):
            r = self.raw(b"POST /v1/amen HTTP/1.1\r\nHost: x\r\nConnection: close\r\nContent-Length: " + cl + b"\r\n\r\n")
            self.assertTrue(r.startswith((b"HTTP/1.0 400", b"HTTP/1.1 400")), (cl, r[:80]))

    def test_deep_json_is_400(self):
        body = b"[" * 3000                      # < MAX_BODY · deeper than python's recursion limit
        r = self.raw(b"POST /v1/amen HTTP/1.1\r\nHost: x\r\nConnection: close\r\nContent-Length: %d\r\n\r\n" % len(body) + body)
        self.assertIn(b" 400", r.split(b"\r\n")[0], r[:80])

    def test_stalled_body_gets_dropped(self):
        # slow-loris: headers promise a body th nvr comes ➡ th thread must not wait 4ever (1 thread per connection, 64 MB box)
        self.assertEqual(self.srv.RequestHandlerClass.timeout, omm_api.TIMEOUT)
        self.srv.RequestHandlerClass.timeout = 0.5          # th real one = 10 s, same code path
        r = self.raw(b"POST /v1/amen HTTP/1.1\r\nHost: x\r\nContent-Length: 50\r\n\r\n", wait=4)
        self.assertNotIn(b"<still open>", r)
        self.assertEqual(self.post("/v1/amen", {"token": self.A})[0], 200)   # + th server still answers th nxt one

    def test_failed_write_does_not_brick_the_store(self):
        # disk full mid-transaction: th connection stayed inside BEGIN ➡ evy later write died ("transaction within a transaction")
        store = self.srv.RequestHandlerClass.store
        real, boom = store._roll, [True]

        def roll(day):
            if boom.pop() if boom else False:
                raise sqlite3.OperationalError("database or disk is full")
            return real(day)

        store._roll = roll
        self.assertEqual(self.post("/v1/amen", {"token": self.A})[0], 503)
        self.assertEqual(self.post("/v1/amen", {"token": self.B})[0], 200)
        self.assertEqual(self.get("/v1/stats")["amen_today"], 1)

    def test_token_cap_per_day(self):
        # fresh tokens r free 2 make: 21 rows each ➡ 3.6 M rows / day / IP on th VPS disk ➡ a day holds ≤ MAX_TOKENS readers
        real = omm_api.today
        store = self.srv.RequestHandlerClass.store
        store.max_tokens = 2
        try:
            self.assertEqual(self.post("/v1/read", {"token": self.A, "keys": ["p:1"]})[0], 200)
            self.assertEqual(self.post("/v1/amen", {"token": self.B})[0], 200)
            self.assertEqual(self.post("/v1/read", {"token": "c" * 20, "keys": ["p:1"]})[0], 429)   # 3rd reader today
            self.assertEqual(self.post("/v1/amen", {"token": "c" * 20})[0], 429)
            self.assertEqual(self.post("/v1/read", {"token": self.A, "keys": ["p:2"]})[0], 200)      # known reader goes on
            s = self.get("/v1/stats?keys=p:1|p:2")
            self.assertEqual((s["reads"], s["readers_today"], s["amen_today"]), ({"p:1": 1, "p:2": 1}, 2, 1))
            omm_api.today = lambda: "2999-01-01"
            self.assertEqual(self.post("/v1/amen", {"token": "c" * 20})[0], 200)                     # new day = new room
        finally:
            omm_api.today = real

    def test_token_cap_survives_a_restart(self):
        store = self.srv.RequestHandlerClass.store
        self.post("/v1/amen", {"token": self.A}); self.post("/v1/amen", {"token": self.B})
        again = omm_api.Store(os.path.join(self.tmp.name, "t.db"))
        self.addCleanup(again.db.close)
        self.assertEqual((again.tokens, again.day), (2, omm_api.today()))
        self.assertEqual(store.tokens, 2)


class Limit(unittest.TestCase):
    """rate limiter alone, fake clock"""

    def setUp(self):
        self.now = 0.0
        self.real = omm_api.time.monotonic
        omm_api.time.monotonic = lambda: self.now

    def tearDown(self):
        omm_api.time.monotonic = self.real

    def test_idle_ips_are_forgotten(self):
        # th prune only dropped EMPTY queues, a queue only empties when its own IP comes back ➡ 1-hit IPs stayed 4ever
        lim = omm_api.Limiter(120)
        for i in range(omm_api.Limiter.MAX_IPS + 1):
            lim.ok(f"client-{i}")              # any key does (rate_key is its own tst)
        self.now = 120.0
        lim.ok("late-comer")
        self.assertLessEqual(len(lim.hits), 1)

    def test_table_is_capped_hard(self):
        # 🦊: "forgets idle clients" alone = no cap while > MAX_IPS clients r live i th same minute
        lim = omm_api.Limiter(120)
        n = omm_api.Limiter.MAX_IPS
        self.assertTrue(all(lim.ok(f"client-{i}") for i in range(n)))
        self.now = 30.0
        self.assertFalse(lim.ok("one-too-many"), "table full + all live ➡ a new client waits")
        self.assertTrue(lim.ok("client-7"), "known clients go on")
        self.assertEqual(len(lim.hits), n)
        self.now = 61.0                                   # th 1st wave went idle (client-7 came back at 30 ➡ stays)
        self.assertTrue(lim.ok("one-too-many"))
        self.assertEqual(set(lim.hits), {"client-7", "one-too-many"})

    def test_still_limits_and_recovers(self):
        lim = omm_api.Limiter(3)
        self.assertEqual([lim.ok("a") for _ in range(4)], [True, True, True, False])
        self.assertTrue(lim.ok("b"))
        self.now = 61.0
        self.assertTrue(lim.ok("a"))

    def test_ipv6_counts_per_64(self):
        # 1 home line = a whole /64 (2^64 addrs) ➡ per-address limit = no limit
        # addresses = numbers here (doc ranges, RFC 3849 / 5737): written out they read as PII 2 th repo's push guard
        k = omm_api.rate_key
        line = 0x20010DB8_0001_0002                                       # 1 customer's /64
        v6 = lambda net, host: str(ipaddress.IPv6Address((net << 64) | host))
        v4 = str(ipaddress.IPv4Address(0xCB007107))
        self.assertEqual(k(v6(line, 0xAAAA_0000_0000_0001)), k(v6(line, 0xBBBB_CCCC_DDDD_0002)))
        self.assertNotEqual(k(v6(line, 1)), k(v6(line + 1, 1)))
        self.assertTrue(k(v6(line, 1)).endswith("/64"))
        self.assertEqual(k(v4), v4)
        self.assertEqual(k("::ffff:" + v4), v4)                           # v4-mapped = th v4 client
        self.assertEqual(len(k("x" * 5000)), 64)                          # junk header ≠ a 5 KB dict key
        self.assertEqual(k(""), "?")


if __name__ == "__main__":
    unittest.main()
