#!/usr/bin/env python3
"""update_data — a reader's stuff 4 th update tst: puts it i2 th app, looks aftr th update if it's all still there

y:   an update th installs but loses th notes = th worst kind o "works" (appkit/tool/update_test calls this)
wh:  marks (colour · bookmark · note) + read log + 40-day streak i marx.db · 2nd plan running · place i th book + 3 settings by value + evy oth key th app hd alr stored
     + a chat login + circle, which must be GONE once th version wo chat runs (#831)
     app must be stopped · emulator w root only

usage: update_data.py seed|check SERIAL APPID
  -h, --help
examples:
  bin/update_data.py seed emulator-5554 de.strix.marxversion
  bin/update_data.py check emulator-5554 de.strix.marxversion      # exit 1 + wh is gone
"""
import datetime
import os
import pathlib
import re
import sqlite3
import struct
import subprocess
import sys
import tempfile

ADB = pathlib.Path(os.environ.get("ANDROID_HOME") or pathlib.Path.home() / "Android/Sdk") / "platform-tools/adb"
MARKS = [("1,1", 2, 1, "Ware = Gebrauchswert + Wert ☭ „ä“", 1700000000000), ("13,5", None, 0, "Maschinerie · nochmal lesen", 1700000000001)]
READ = [("1,1", 1700000000002), ("1,2", 1700000000003)]
STREAK, PLAN2 = 40, "erschoepft"  # 2nd plan, running · by th new rules still locked (5 plan days < 21) ➡ must stay his (D-133)


def days(last):
    """a 40-day streak up 2 `last`: 35 old Amen days (losung, D-132) ➡ 3 parts o th start plan ➡ 2 o th 2nd plan"""
    parts = [("losung", 0)] * (STREAK - 5) + [("30tage", n) for n in range(3)] + [(PLAN2, n) for n in range(2)]   # th app counts plan days fr 0
    return [((last - datetime.timedelta(STREAK - 1 - i)).isoformat(), *p) for i, p in enumerate(parts)]


def rows(last):
    return {"Mark": ("verseId, highlight, bookmark, note, updatedAt", MARKS), "ReadLog": ("verseId, at", READ), "DayLog": ("date, planId, planDay", days(last))}


def pb_str(s):
    return b"\x2a" + bytes([len(s)]) + s.encode()


# known settings, put i as real values (🦊 #732: names alone = a reset value wd pass) · none th app changes by itself
SETTINGS = {"read_scale": struct.pack("<Bf", 0x15, 1.25), "book_speed": struct.pack("<Bf", 0x15, 1.5), "notif_hour": b"\x18\x07",
            "active_plan": pb_str(PLAN2), "plan_start": pb_str("2026-12-01"),
            "read_pos": pb_str("8,23")}   # 📍 th place i th book ("Continue reading", #877)



# 🧹 #831: an old install w a chat login + a circle ➡ th 1st version wo chat must wipe it (data/ChatGone.kt), nothing else
CHAT = {"mx_user": pb_str("@tst:example.org"), "mx_token": pb_str("tst-token"), "mx_pw": pb_str("tst-pw"), "mx_name": pb_str("Rosa"),
        "kreise": b"\x32\x12\x0a\x10" + b"!r:x|ABC234|Rosa", "kreis_nudge_day": pb_str("2026-12-03")}
LAST_CHAT = (1, 2, 5)            # th last version w chat · newer = clean


def is_chat(key):
    return key in CHAT or key.startswith(("mx_", "kseen_"))


def varint(b, i):
    n = s = 0
    while True:
        n |= (b[i] & 127) << s
        s, i = s + 7, i + 1
        if b[i - 1] < 128:
            return n, i


def pb_read(b):
    """DataStore preferences_pb ➡ {key: raw value bytes} · map<string, Value>: a key twice = th last one counts"""
    got, i = {}, 0
    while i < len(b):
        if b[i] != 0x0A:
            raise ValueError(f"no preferences file (byte {i})")
        n, i = varint(b, i + 1)
        e, i = b[i:i + n], i + n
        k, j = varint(e, 1)
        key, j = e[j:j + k].decode(), j + k
        v, j = varint(e, j + 1)
        got[key] = e[j:j + v]
    return got


def pb_write(d):
    """all parts here r < 128 bytes ➡ 1-byte lengths"""
    e = [bytes([0x0A, len(k)]) + k.encode() + bytes([0x12, len(v)]) + v for k, v in d.items()]
    return b"".join(bytes([0x0A, len(x)]) + x for x in e)


def main():
    if len(sys.argv) != 4 or sys.argv[1] not in ("seed", "check"):
        print(__doc__)
        return 0 if {"-h", "--help"} & set(sys.argv) or len(sys.argv) == 1 else 1
    what, serial, app = sys.argv[1:]
    if not serial.startswith("emulator-"):
        sys.exit("❌ emulator only")

    def adb(*a):
        r = subprocess.run([str(ADB), "-s", serial, *a], capture_output=True, text=True, timeout=60)
        if r.returncode:
            sys.exit(f"❌ adb {' '.join(a)[:100]}: {(r.stderr or r.stdout).strip()[-200:]}")
        return r.stdout

    home = f"/data/data/{app}"
    label = f"ls -dZ {home} | grep -o 'u:object_r:[^ ]*'"       # not `stat -c %C`: Android 8 says "?" ➡ th app can't read its own files
    db, keep = f"{home}/databases/marx.db", f"/data/local/tmp/ut_{app}_keys"
    day = f"/data/local/tmp/ut_{app}_day"
    prefs = f"{home}/files/datastore/settings.preferences_pb"

    with tempfile.TemporaryDirectory() as d:
        pb = pathlib.Path(d) / "settings.pb"

        def settings():
            # b4 0.10.0 th 1st start wrote no settings file (all 16 public releases r tsted, #804)
            if what == "seed" and not adb("shell", f"ls {prefs} 2>/dev/null || true").strip():
                adb("shell", f"D={home}/files/datastore; mkdir -p $D; chown $(stat -c %u:%g {home}) {home}/files $D; chcon $({label}) {home}/files $D")
                return b""
            adb("pull", prefs, str(pb))
            return pb.read_bytes()

        f = pathlib.Path(d) / "marx.db"
        for ext in ("", "-wal", "-shm"):
            if ext == "" or adb("shell", f"ls {db}{ext} 2>/dev/null || true").strip():
                adb("pull", db + ext, str(f) + ext)
        c = sqlite3.connect(f)
        if what == "seed":
            c.execute("PRAGMA journal_mode=DELETE")
            last = datetime.date.today() - datetime.timedelta(1)
            adb("shell", f"echo {last} > {day}")                        # check may run aftr midnight ➡ same days
            for t, (cols, put) in rows(last).items():
                c.executemany(f"INSERT OR REPLACE INTO {t} ({cols}) VALUES ({', '.join('?' * len(put[0]))})", put)  # nosec B608 — names fr rows() above
            c.commit()
            c.close()
            adb("push", str(f), db)
            # owner + label = th app folder's own · 🚫 restorecon (🗣️ cali, #775): aftr a re-install (new uid) it gives th file th
            #   FIRST install's category (c148 on a c149 app) ➡ "Cannot open database" at th nxt start
            own = f"O=$(stat -c %u:%g {home}); L=$({label}); chown $O"
            adb("shell", f"rm -f {db}-wal {db}-shm; {own} {db}; chmod 660 {db}; chcon $L {db}")
            pb.write_bytes(settings() + pb_write(SETTINGS | CHAT))      # appended = wins over th app's own value
            adb("push", str(pb), prefs)
            adb("push", str(pb), keep)
            adb("shell", f"{own} {prefs}; chmod 600 {prefs}; chcon $L {prefs}")
            return 0
        gone = []
        for t, (cols, put) in rows(datetime.date.fromisoformat(adb("shell", f"cat {day}").strip())).items():
            have = set(c.execute(f"SELECT {cols} FROM {t}").fetchall())  # nosec B608 — names fr rows() above
            gone += [f"{t} {r}" for r in put if r not in have]
        now = pb_read(settings())
        adb("pull", keep, str(pb))
        # th way back (another key ➡ uninstall ➡ bring back, D-128): login + tokens r left out on purpose ➡ only th values we put i count
        names = set() if "way back" in os.environ.get("UPDATE_CASE", "") else set(pb_read(pb.read_bytes()))
        lost = {k for k in names - set(now) if not is_chat(k)} | {k for k, v in SETTINGS.items() if now.get(k) != v}
        if gone or lost:
            sys.exit(f"❌ lost aftr th update: {gone} · settings {sorted(lost)}")
        ver = re.search(r"versionName=([\d.]+)", adb("shell", f"dumpsys package {app}"))
        if ver and tuple(int(x) for x in ver[1].strip(".").split(".")) > LAST_CHAT and (left := sorted(filter(is_chat, now))):
            sys.exit(f"❌ chat login / circles still on th fon in {ver[1]}: {left}")
        print(f"✔️ marks · notes · read log · {STREAK}-day streak · 2nd plan · place i th book · settings still there" + (" · chat gone" if names and not any(map(is_chat, now)) else ""))
        return 0


if __name__ == "__main__":
    sys.exit(main())
