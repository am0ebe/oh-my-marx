#!/usr/bin/env python3
"""crash_hunt — tries to break th app on an emulator: random taps · killed i th bg · junk links · broken files · th 🎧 player

y:   unit tsts run wh we thought of · a real phone kills th app i th bg, rotates, hands it odd links + half-written files
wh:  parts (all by dflt, o name some):
       monkey   random taps + swipes, --events per --seed · same seed = same taps ➡ a crash can be replayed
       death    evy tab + th reader: Home ➡ Android kills th process ➡ back · + "don't keep activities" · + rotation
       links    junk + odd ohmymarx:// links and intent extras, cold + into th open app
       langs    all 13 languages × evy tab + th reader
       files    settings / db / 🎧 manifest / unpacked chapter broken ➡ app must still start
       audio    🎧 load a chapter ➡ plays ➡ chapter end = nxt chapter ➡ pause / play ➡ app killed fr recents ➡ lang flip stops it
     red = a crash o an "app isn't responding" i Android's own log, o th app is gone · exit 1 + th crash text
     nothing leaves th box: scagent.de = a local copy (appkit/tool/update_test) ➡ no counter, no chat, no live download by th app

usage: crash_hunt.py --apk DEV.apk --serial emulator-5554 [--seeds 1,2,3] [--events 2500] [--shots DIR] [part ...]
  -a, --apk FILE     app 2 break (a DEV build: readable crash text)
  -s, --serial S     a running emulator (never a phone: th app is wiped)
  -e, --events N     monkey events per seed (dflt 2500 ≈ 1.5 min)
  -S, --seeds N,N    dflt 1,2,3
  -d, --shots DIR    screenshots per step
  -h, --help
examples:
  bin/crash_hunt.py -a app-debug.apk -s emulator-5554                       # all parts, ~10 min
  bin/crash_hunt.py -a app-debug.apk -s emulator-5554 --seeds 11 monkey     # replay 1 seed
  bin/crash_hunt.py -a app-debug.apk -s emulator-5554 links files           # ~2 min
"""
import argparse
import importlib.machinery
import importlib.util
import json
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import time
import types
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
LIVE = "https://scagent.de/oh-my-marx/"
BOOK = "/oh-my-marx/voice/book/en/"
CACHE = pathlib.Path.home() / ".cache/omm/crash_hunt"
CHAPTERS = ("V3", "V4")          # 2 short neighbours (1.6 MB): chapter end ➡ nxt chapter wo waiting 40 min
LANGS = ("ZH", "HI", "BN", "UR", "AR", "RU", "FR", "IT", "ES", "PT", "ID", "DE", "EN")   # = data/I18n.kt Lang
TABS = ("Today", "Plans", "Read", "Circle", "My Capital")
LINKS = ["ohmymarx://b/1,1", "ohmymarx://b/", "ohmymarx://b/99999,1", "ohmymarx://b/1", "ohmymarx://b/%00%ff", "ohmymarx://b/../../x", "ohmymarx://b/1,1/2/3?x=y#z",
         "ohmymarx://kreis/", "ohmymarx://kreis/K7M2Q9", "ohmymarx://kreis/%F0%9F%92%A5", "ohmymarx://kreis/" + "A" * 3000, "ohmymarx://nope/1", "ohmymarx:", "ohmymarx://b/V3,1", "ohmymarx://b/V3,4"]
EXTRAS = ["--es pop losung", "--es pop oracle", "--es pop krise", "--es pop kreis", "--es pop update", "--es pop '???'", "--ei pop 7", "--ez losung true", "--es losung x"]


def load_tool():
    sys.dont_write_bytecode = True
    ld = importlib.machinery.SourceFileLoader("update_test", str(ROOT / "appkit/tool/update_test"))
    m = importlib.util.module_from_spec(importlib.util.spec_from_loader("update_test", ld))
    ld.exec_module(m)
    return m


def book():
    """{path: bytes} = a manifest cut down 2 2 short chapters + their zips (fetched once fr th live page, then cached)"""
    CACHE.mkdir(parents=True, exist_ok=True)

    def get(name):
        f = CACHE / name
        if not f.exists():
            with urllib.request.urlopen(LIVE + "voice/book/en/" + name, timeout=60) as r:
                f.write_bytes(r.read())
        return f.read_bytes()
    m = json.loads(get("manifest.json"))
    m["chapters"] = [c for c in m["chapters"] if c["kap"] in CHAPTERS]
    m["bytes"], m["sec"] = sum(c["bytes"] for c in m["chapters"]), sum(c["sec"] for c in m["chapters"])
    return {BOOK + "manifest.json": json.dumps(m).encode(), **{BOOK + c["file"]: get(c["file"]) for c in m["chapters"]}}


class Hunt:
    def __init__(self, ut, run, ph, a):
        self.ut, self.r, self.ph, self.a, self.app, self.bad = ut, run, ph, a, run.a.app, []

    def crashed(self):
        c = self.ph.crash(self.app)
        anr = self.ph.sh(f"logcat -d -b events | grep am_anr | grep {self.app}", check=False).strip()
        return c or (f"not responding: {anr[-300:]}" if anr else "")

    def step(self, name, f):
        """1 thing ➡ then: no crash i Android's log · th app is there"""
        self.ph.sh("logcat -c; logcat -b crash -c; logcat -b events -c", check=False)
        t = time.time()
        try:
            f()
            time.sleep(1)
            why = self.crashed() or ("" if self.ph.sh(f"pidof {self.app}", check=False).strip() else "app is gone")
        except self.ut.Red as e:
            why = f"{e} {self.crashed()}"
        self.ph.shot(self.a.shots, name[:60])
        if why:
            self.bad.append(name)
            if self.a.shots:
                log = self.ph.sh("logcat -d -t 3000", check=False)
                (pathlib.Path(self.a.shots) / (re.sub(r"\W+", "_", name)[:60] + ".log")).write_text(log)
        self.ut.say(f"{'❌' if why else '✔️'} {name} · {time.time() - t:.0f} s{' · ' + why[:1500] if why else ''}")

    def open(self, extra=""):
        self.ph.sh(f"am start -W -f 0x20000000 -n {self.app}/{self.r.main} {extra}")

    def tap(self, *want, secs=20):
        self.ph.wait(list(want), secs, tap=True)

    def tab(self, name):
        """th bar is hidden i th reader / a sub-screen ➡ back til it's there"""
        for _ in range(4):
            if any(t == "My Capital" for t, _, _ in self.ph.nodes()):
                break
            self.ph.sh("input keyevent BACK")
            time.sleep(1)
            self.open()                   # 1 back too many = home screen ➡ in again
        self.tap(rf"^{name}$")
        time.sleep(1)

    # ── parts ──
    def monkey(self):
        self.ph.sh("cmd statusbar send-disable-flag statusbar-expansion")   # it pulled down quick settings + switched on plane mode
        try:
            self.seeds()
        finally:
            self.ph.sh("cmd statusbar send-disable-flag none; cmd connectivity airplane-mode disable; cmd notification set_dnd off", check=False)

    def seeds(self):
        for seed in self.a.seeds:
            def go(seed=seed):
                self.open()
                out = self.ph.sh(f"monkey -p {self.app} -s {seed} --throttle 30 --pct-syskeys 0 --pct-anyevent 0 --pct-rotation 2 --pct-appswitch 4 "
                                 f"--ignore-security-exceptions -v {self.a.events}", check=False, timeout=420)
                n = re.search(r"Events injected: (\d+)", out)
                if not n or int(n[1]) < self.a.events:
                    raise self.ut.Red(f"stopped at event {n[1] if n else '?'}: " + " ".join(re.findall(r"// (?:CRASH|NOT RESPONDING|Short Msg|Long Msg).*", out))[:400])
            self.step(f"monkey seed {seed}", go)
            self.ph.sh(f"am force-stop {self.app}; settings put system user_rotation 0", check=False)

    def death(self):
        def kill_and_back():
            pid = self.ph.sh(f"pidof {self.app}", check=False).strip()
            self.ph.sh("input keyevent HOME")
            time.sleep(2)
            self.ph.sh(f"am kill {self.app}")            # like Android when memory is short: state saved, process gone
            time.sleep(1)
            if self.ph.sh(f"pidof {self.app}", check=False).strip() == pid:
                raise self.ut.Red("process was not killed ➡ this step proves nothing")
            self.ph.sh(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {self.app}/{self.r.main}")
            time.sleep(3)
        for t in TABS:
            self.step(f"death on {t}", lambda t=t: (self.open(), self.tab(t), kill_and_back()))
        self.step("death in the reader", lambda: (self.open("-a android.intent.action.VIEW -d ohmymarx://b/1,3"), time.sleep(2), kill_and_back()))
        self.step("death in settings", lambda: (self.open(), self.tab("Today"), self.tap("^Settings$"), kill_and_back()))
        self.ph.sh("settings put global always_finish_activities 1")
        try:
            self.step("don't keep activities", lambda: [(self.open(), self.ph.sh("input keyevent HOME"), time.sleep(1)) for _ in range(4)] and self.open())
        finally:
            self.ph.sh("settings put global always_finish_activities 0")

        def rotate():
            self.ph.sh("settings put system accelerometer_rotation 0")
            for v in (1, 2, 3, 0):
                self.ph.sh(f"settings put system user_rotation {v}")
                time.sleep(1)
        for t in ("Today", "Read", "My Capital"):
            self.step(f"rotate on {t}", lambda t=t: (self.open(), self.ph.sh("settings put system user_rotation 0"), self.tab(t), rotate()))

    def links(self):
        def view(u):
            q = u.replace("'", "")
            self.ph.sh(f"am start -W -a android.intent.action.VIEW -d '{q}' -n {self.app}/{self.r.main}", check=False)
            time.sleep(1)

        def cold(u):
            self.ph.sh(f"am force-stop {self.app}")
            view(u)
        self.step("links into the open app", lambda: (self.open(), [view(u) for u in LINKS]))
        for u in LINKS[:1] + LINKS[4:6] + LINKS[9:12]:
            self.step(f"cold link {u[:40]}", lambda u=u: cold(u))
        self.step("odd extras", lambda: [(self.open(x), time.sleep(1)) for x in EXTRAS])

    def langs(self):
        """evy lang × evy tab + settings + reader, scrolled · found by luck once: zh Plans crashed since 1.0.0 (#761)"""
        spec = importlib.util.spec_from_file_location("update_data", ROOT / "bin/update_data.py")
        ud = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(ud)
        pb = f"/data/data/{self.app}/files/datastore/settings.preferences_pb"
        w, h = map(int, re.search(r"(\d+)x(\d+)", self.ph.sh("wm size"))[0].split("x"))
        for lang in LANGS:
            def go(lang=lang):
                self.ph.sh(f"am force-stop {self.app}")
                with tempfile.TemporaryDirectory() as d:
                    f = pathlib.Path(d) / "s.pb"
                    self.ph.adb("pull", pb, f)
                    f.write_bytes(f.read_bytes() + ud.pb_write({"lang": b"\x2a" + bytes([len(lang)]) + lang.encode()}))
                    self.ph.adb("push", f, pb)
                home = f"/data/data/{self.app}"      # label = th app folder's own, 🚫 restorecon (y ➡ update_data.py)
                self.ph.sh(f"O=$(stat -c %u:%g {home}); L=$(stat -c %C {home}); chown $O {pb}; chmod 600 {pb}; chcon $L {pb}")
                self.open()
                time.sleep(4)
                shown = " ".join(t for t, _, _ in self.ph.nodes())
                if lang not in ("EN",) and "My Capital" in shown:
                    raise self.ut.Red("still English ➡ this step proves nothing")
                for i in range(5):                                       # bar by place: its words differ per lang
                    self.ph.sh(f"input tap {w * (2 * i + 1) // 10} {h * 91 // 100}; sleep 1; input swipe {w // 2} {h * 3 // 4} {w // 2} {h // 4} 200; sleep 0.5")
                    self.ph.shot(self.a.shots, f"lang {lang} tab {i}")
                    if why := self.crashed():
                        raise self.ut.Red(f"tab {i + 1}: {why[:900]}")
                self.open("-a android.intent.action.VIEW -d ohmymarx://b/1,3")
                time.sleep(2)
            self.step(f"language {lang}", go)

    def files(self):
        home = f"/data/data/{self.app}"

        def broken(cmd):
            self.ph.sh(f"am force-stop {self.app}")
            self.ph.sh(f"set -e; O=$(stat -c %u:%g {home}); L=$(stat -c %C {home}); {cmd}; chown -R $O {home}/files {home}/databases; "
                       f"chcon -R $L {home}/files {home}/databases")
            self.open()
            time.sleep(4)
        pb, db = f"{home}/files/datastore/settings.preferences_pb", f"{home}/databases/marx.db"
        self.step("settings = junk", lambda: broken(f"head -c 300 /dev/urandom > {pb}"))
        self.step("settings = empty", lambda: broken(f": > {pb}"))
        self.step("settings = cut in half", lambda: broken(f"S=$(stat -c %s {pb}); truncate -s $((S / 2)) {pb}"))
        self.step("🎧 manifest = junk", lambda: broken(f"mkdir -p {home}/files/book/en; echo '{{\"v\":1,' > {home}/files/book/en/manifest.json"))
        self.step("🎧 chapter index = junk", lambda: broken(f"mkdir -p {home}/files/book/en/V3; echo x > {home}/files/book/en/V3/index.json"))
        self.step("db write log = junk", lambda: broken(f"head -c 5000 /dev/urandom > {db}-wal"))

        def notes(what):
            r = subprocess.run([sys.executable, str(ROOT / "bin/update_data.py"), what, self.a.serial, self.app], capture_output=True, text=True, timeout=120)
            if r.returncode:
                raise self.ut.Red(f"notes {what}: {(r.stderr or r.stdout).strip()[-300:]}")

        def notes_survive(cmd, name):
            """#775: notes i ➡ 1 start (makes th copy) ➡ file broken ➡ start ➡ popup + evy note there (D-124)"""
            self.ph.sh(f"am force-stop {self.app}")
            notes("seed")
            broken("true")
            broken(cmd)
            for _ in range(4):               # popups come 1 aft anoth: th seeded days also earn a badge, either can be 1st
                shown = " ".join(t for t, _, _ in self.ph.nodes())
                if "Your notes file was damaged" in shown or "New badge" not in shown:
                    break
                self.tap("Close")
                time.sleep(2)
            self.ph.shot(self.a.shots, name)
            if "Your notes file was damaged" not in shown:
                raise self.ut.Red(f"no popup, on screen: {shown[:300]}")
            self.ph.sh(f"am force-stop {self.app}")
            notes("check")
            self.open()                      # step() wants th app alive at its end
            time.sleep(3)
        self.step("db = junk ➡ notes back", lambda: notes_survive(f"rm -f {db}-wal {db}-shm; head -c 20000 /dev/urandom > {db}", "notes junk"))
        self.step("db = empty ➡ notes back", lambda: notes_survive(f"rm -f {db}-wal {db}-shm; : > {db}", "notes empty"))

    def audio(self):
        ph = self.ph

        def state():
            s = ph.sh(f"dumpsys media_session | grep -A25 'package={self.app}'", check=False)
            m = re.search(r"state=(?:PlaybackState \{state=)?(\w+)", s)
            t = re.search(r"description=(.*)", s)
            return (m[1] if m else "NONE"), (t[1].strip() if t else "")

        def until(ok, secs, what):
            end = time.time() + secs
            while time.time() < end:
                s = state()
                if ok(s):
                    return s
                time.sleep(1)
            raise self.ut.Red(f"{secs} s, not {what}: {state()} · screen {[t[:50] for t, _, _ in ph.nodes()][:12]}")

        def playing(s):
            return "PLAYING" in s[0] or s[0] == "3"

        def start():
            self.open("-a android.intent.action.VIEW -d ohmymarx://b/V3,4")      # th chapter's 1st ¶
            ph.wait([r"^3\. |Preface|French"], 20)                              # popups o th day closed, reader is up
            self.tap(r"^Audiobook: read this page aloud$|^🎧$")
            if ph.wait([r"^Load · ", r"^Yes, load", r"^Pause$"], 20) < 2:
                self.tap(r"^Load · |^Yes, load")
                if ph.wait([r"^Yes, load", r"^Pause$", r"loading chapter"], 20) == 0:
                    self.tap(r"^Yes, load")
            until(playing, 60, "playing")
        self.step("🎧 load + play", start)

        def chapter_end():
            for _ in range(40):          # skip on ¶ by ¶ til th nxt chapter
                ph.sh("cmd media_session dispatch next")
                time.sleep(0.7)
                if any(re.search(r"¶ V4,|[Cc]hapter V4", t) for t, _, _ in ph.nodes()):
                    until(playing, 20, "playing th nxt chapter")
                    return
            raise self.ut.Red(f"nvr got 2 V4: {state()} · {[t[:50] for t, _, _ in ph.nodes()][:12]}")
        self.step("🎧 chapter end ➡ next chapter", chapter_end)

        def pause_play():
            ph.sh("cmd media_session dispatch pause")
            until(lambda s: not playing(s), 10, "paused")
            ph.sh("cmd media_session dispatch play")
            until(playing, 15, "playing again")
        self.step("🎧 pause / play (headset keys)", pause_play)
        self.step("🎧 screen off keeps playing", lambda: (ph.sh("input keyevent SLEEP"), time.sleep(8), until(playing, 5, "playing w th screen off"),
                                                         ph.sh("input keyevent WAKEUP; wm dismiss-keyguard")))

        def swiped_away():
            """out o recents while it reads ➡ keeps reading (BookService.onTaskRemoved) ➡ app opened again finds its player"""
            task = re.search(rf"taskId=(\d+): {re.escape(self.app)}/", ph.sh("am stack list"))
            if not task:
                raise self.ut.Red("no task 2 swipe away")
            ph.sh(f"am stack remove {task[1]}", check=False)
            time.sleep(4)
            if f"taskId={task[1]}:" in ph.sh("am stack list"):
                raise self.ut.Red("task is still there ➡ this step proves nothing")
            until(playing, 5, "still reading aftr th swipe")
            self.open("-a android.intent.action.VIEW -d ohmymarx://b/V4,2")
            ph.wait([r"^🎧 ¶"], 20)
        self.step("🎧 app swiped away ➡ keeps reading, bar is back", swiped_away)

        def lang_flip():
            self.open()
            self.tab("Today")
            self.tap(r"^EN$|^Language")
            self.tap(r"^Deutsch")
            until(lambda s: not playing(s), 15, "stopped aftr th lang flip")
        self.step("🎧 language flip stops the voice", lang_flip)


def main():
    ap = argparse.ArgumentParser(add_help=False)
    ap.add_argument("-a", "--apk", required=True)
    ap.add_argument("-s", "--serial", required=True)
    ap.add_argument("-e", "--events", type=int, default=2500)
    ap.add_argument("-S", "--seeds", type=lambda s: [int(x) for x in s.split(",")], default=[1, 2, 3])
    ap.add_argument("-d", "--shots")
    ap.add_argument("parts", nargs="*")
    if len(sys.argv) == 1 or {"-h", "--help"} & set(sys.argv):
        print(__doc__)
        return 0
    a = ap.parse_args()
    all_parts = ("links", "langs", "death", "files", "audio", "monkey")
    if bad := set(a.parts) - set(all_parts):
        sys.exit(f"❌ no part {sorted(bad)} · there is: {' '.join(all_parts)}")
    ut = load_tool()
    work = pathlib.Path(tempfile.mkdtemp(prefix="crash_hunt_"))
    try:
        if a.shots:
            pathlib.Path(a.shots).mkdir(parents=True, exist_ok=True)
        app = ut.ident(a.apk)[0]
        ph, files = ut.Phone(a.serial), book()
        site = ut.Site(work, LIVE + "dev/")
        site.more = files.get
        ph.root()
        ph.fake_site(site)
        run = ut.Run(types.SimpleNamespace(app=app, main=None, data=None, open="pop=update", shots=None, only=None), ph, site, work)
        h = Hunt(ut, run, ph, a)
        for p in a.parts or all_parts:
            run.fresh(a.apk)
            getattr(h, p)()
        ph.adb("uninstall", app, check=False)
        ut.say(f"❌ {len(h.bad)} red: " + " · ".join(h.bad) if h.bad else "✔️ nothing broke")
        return 1 if h.bad else 0
    except (ut.Red, OSError) as e:
        ut.say(f"❌ cd not run: {e}")
        return 2
    finally:
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    sys.exit(main())
