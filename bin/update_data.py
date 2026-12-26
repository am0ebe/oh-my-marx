#!/usr/bin/env python3
"""update_data — a reader's stuff 4 th update tst: puts it i2 th app, looks aftr th update if it's all still there

y:   an update th installs but loses th notes = th worst kind o "works" (appkit/tool/update_test calls this)
wh:  marks (colour · bookmark · note) + read log + streak i marx.db · + evy settings key th app hd alr stored
     app must be stopped · emulator w root only

usage: update_data.py seed|check SERIAL APPID
  -h, --help
examples:
  bin/update_data.py seed emulator-5554 de.strix.marxversion
  bin/update_data.py check emulator-5554 de.strix.marxversion      # exit 1 + wh is gone
"""
import os
import pathlib
import re
import sqlite3
import subprocess
import sys
import tempfile

ADB = pathlib.Path(os.environ.get("ANDROID_HOME") or pathlib.Path.home() / "Android/Sdk") / "platform-tools/adb"
MARKS = [("1,1", 2, 1, "Ware = Gebrauchswert + Wert ☭ „ä“", 1700000000000), ("13,5", None, 0, "Maschinerie · nochmal lesen", 1700000000001)]
READ = [("1,1", 1700000000002), ("1,2", 1700000000003)]
DAYS = [("2026-12-01", "kapital", 1), ("2026-12-02", "kapital", 2), ("2026-12-03", "kapital", 3)]
ROWS = {"Mark": ("verseId, highlight, bookmark, note, updatedAt", MARKS), "ReadLog": ("verseId, at", READ), "DayLog": ("date, planId, planDay", DAYS)}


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

    def keys():
        """names o th stored settings (protobuf map ➡ plain ASCII i th file)"""
        return set(re.findall(r"[a-z][a-z_]{3,}", adb("shell", f"cat {home}/files/datastore/*.preferences_pb | strings")))

    with tempfile.TemporaryDirectory() as d:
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
            adb("shell", f"rm -f {db}-wal {db}-shm; O=$(stat -c %u:%g {home}); chown $O {db}; chmod 660 {db}; restorecon {db}")
            adb("shell", f"cat {home}/files/datastore/*.preferences_pb | strings > {keep}")
            return 0
        gone = []
        for t, (cols, rows) in ROWS.items():
            have = set(c.execute(f"SELECT {cols} FROM {t}").fetchall())  # nosec B608 — names fr ROWS above
            gone += [f"{t} {r}" for r in rows if r not in have]
        lost = set(re.findall(r"[a-z][a-z_]{3,}", adb("shell", f"cat {keep}"))) - keys()
        if gone or lost:
            sys.exit(f"❌ lost aftr th update: {gone} · settings {sorted(lost)}")
        print("✔️ marks · notes · read log · streak · settings still there")
        return 0


if __name__ == "__main__":
    sys.exit(main())
