#!/usr/bin/env python3
"""update_data — a reader's stuff 4 th update tst: puts it i2 th app, looks aftr th update if it's all still there

y:   an update th installs but loses th notes = th worst kind o "works" (appkit/tool/update_test calls this)
wh:  marks (colour · bookmark · note) + read log + streak i marx.db · 3 settings by value + evy oth key th app hd alr stored
     app must be stopped · emulator w root only

usage: update_data.py seed|check SERIAL APPID
  -h, --help
examples:
  bin/update_data.py seed emulator-5554 de.strix.marxversion
  bin/update_data.py check emulator-5554 de.strix.marxversion      # exit 1 + wh is gone
"""
import os
import pathlib
import sqlite3
import struct
import subprocess
import sys
import tempfile

ADB = pathlib.Path(os.environ.get("ANDROID_HOME") or pathlib.Path.home() / "Android/Sdk") / "platform-tools/adb"
MARKS = [("1,1", 2, 1, "Ware = Gebrauchswert + Wert ☭ „ä“", 1700000000000), ("13,5", None, 0, "Maschinerie · nochmal lesen", 1700000000001)]
READ = [("1,1", 1700000000002), ("1,2", 1700000000003)]
DAYS = [("2026-12-01", "kapital", 1), ("2026-12-02", "kapital", 2), ("2026-12-03", "kapital", 3)]
ROWS = {"Mark": ("verseId, highlight, bookmark, note, updatedAt", MARKS), "ReadLog": ("verseId, at", READ), "DayLog": ("date, planId, planDay", DAYS)}


# known settings, put i as real values (🦊 #732: names alone = a reset value wd pass) · none th app changes by itself
SETTINGS = {"read_scale": struct.pack("<Bf", 0x15, 1.25), "book_speed": struct.pack("<Bf", 0x15, 1.5), "notif_hour": b"\x18\x07"}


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
    db, keep = f"{home}/databases/marx.db", f"/data/local/tmp/ut_{app}_keys"
    prefs = f"{home}/files/datastore/settings.preferences_pb"

    with tempfile.TemporaryDirectory() as d:
        pb = pathlib.Path(d) / "settings.pb"

        def settings():
            # b4 0.10.0 th 1st start wrote no settings file (all 16 public releases r tsted, #804)
            if what == "seed" and not adb("shell", f"ls {prefs} 2>/dev/null || true").strip():
                adb("shell", f"D={home}/files/datastore; mkdir -p $D; chown $(stat -c %u:%g {home}) {home}/files $D; chcon $(stat -c %C {home}) {home}/files $D")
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
            for t, (cols, rows) in ROWS.items():
                c.executemany(f"INSERT OR REPLACE INTO {t} ({cols}) VALUES ({', '.join('?' * len(rows[0]))})", rows)  # nosec B608 — names fr ROWS above
            c.commit()
            c.close()
            adb("push", str(f), db)
            # owner + label = th app folder's own · 🚫 restorecon (🗣️ cali, #775): aftr a re-install (new uid) it gives th file th
            #   FIRST install's category (c148 on a c149 app) ➡ "Cannot open database" at th nxt start
            own = f"O=$(stat -c %u:%g {home}); L=$(stat -c %C {home}); chown $O"
            adb("shell", f"rm -f {db}-wal {db}-shm; {own} {db}; chmod 660 {db}; chcon $L {db}")
            pb.write_bytes(settings() + pb_write(SETTINGS))      # appended = wins over th app's own value
            adb("push", str(pb), prefs)
            adb("push", str(pb), keep)
            adb("shell", f"{own} {prefs}; chmod 600 {prefs}; chcon $L {prefs}")
            return 0
        gone = []
        for t, (cols, rows) in ROWS.items():
            have = set(c.execute(f"SELECT {cols} FROM {t}").fetchall())  # nosec B608 — names fr ROWS above
            gone += [f"{t} {r}" for r in rows if r not in have]
        now = pb_read(settings())
        adb("pull", keep, str(pb))
        # th way back (another key ➡ uninstall ➡ bring back, D-128): login + tokens r left out on purpose ➡ only th values we put i count
        names = set() if "way back" in os.environ.get("UPDATE_CASE", "") else set(pb_read(pb.read_bytes()))
        lost = names - set(now) |{k for k, v in SETTINGS.items() if now.get(k) != v}
        if gone or lost:
            sys.exit(f"❌ lost aftr th update: {gone} · settings {sorted(lost)}")
        print("✔️ marks · notes · read log · streak · settings still there")
        return 0


if __name__ == "__main__":
    sys.exit(main())
