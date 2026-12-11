#!/usr/bin/env python3
"""book_pack — 🎧 rendered audiobook wavs (audio's `voice batch` state) ➡ 1 zip per chapter + manifest.json 4 th app (D-097).

y: th audiobook = opt-in DL, 1 chapter at a ti (D-097 b) ➡ 1st chapter plays aftr ~2 MB, a cut re-loads 1 chapter, not 138 MB.
wh: per chapter i data/book_jobs/de/index.json ➡ `NN_<kap>.zip` (STORED: index.json + <key>.opus, = quote pack fmt D-085,
    ids `b:<verse>` + `b:<kap>:t` title) ➡ `manifest.json` (per chapter: file · bytes · sha256 · items · sec · missing)
    flagged takes (still bad aftr 3 rolls) + not-yet-rendered verses = left out ➡ app skips them (gap, plain player v1)
    opus cache = audio's state dir `opus<k><tag>/` (same as omm_pack pack) ➡ a rerun only encodes new / re-rolled wavs
    level: evy clip gets 1 static gain 2 -19 LUFS + limiter (🦠 @1206 "voice same" · raw clips spread ~8 LU) · `-n 0` = off

examples:
  bin/book_pack.py                       # all 31 chapters @24 kbps, tone lite (D-101) ➡ priv/book/de/ + manifest.json
  bin/book_pack.py -k 12 -e none         # th old v0 sound (own cache dir per kbps + tone, nothing re-encoded twice)
  bin/book_pack.py --only 1 V1 -o /tmp/b # just Kap 1 + Vorwort 1 (quick tst)
  bin/book_pack.py -l en                 # 🇬🇧 EN pack (omm-en-d) ➡ priv/book/en/ ➡ upload 2 voice/book/en/
upload = rsync priv/book/de/ ➡ vps /srv/www/oh-my-marx/voice/book/de/ (public URL ok'd by 🦠 i D-097 @1130) ➡ deploylog · manifest LAST (app sees no half set)
"""
from __future__ import annotations

import argparse
import concurrent.futures as cf
import datetime as dt
import hashlib
import importlib.util
import json
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JOBS = ROOT / "data" / "book_jobs" / "de"
AUDIO = ROOT.parent / "audio" / "voice"
STATE = AUDIO / "out" / "batch" / "book-scholar-lite_de"
BASE = "https://scagent.de/oh-my-marx/voice/book/de/"
FORMAT = 1


def stamp() -> str:
    """`created` = date + minute: th app re-loads a chapter when th manifest's `created` > its own (string cmp) ·
    date only ➡ 2 packs on 1 day looked equal ➡ fons kept th 1st (#596 🐛) · old date-only installs sort b4 any stamp th same day"""
    return f"{dt.datetime.now():%Y-%m-%dT%H:%M}"


# per book lang: voice (= audio's `voice batch` persona ➡ state dir book-<persona>_<lang>) + label th app shows
# EN = omm-en-d (🦠's pick @1208, rendered 1981/1981 @1210) · app picks th pack by its UI lang (DE ➡ de · EN ➡ en)
LANGS = {"de": dict(persona="scholar-lite", label="KI-Stimme · scholar-lite"),
         "en": dict(persona="omm-en-d", label="AI voice · omm-en-d")}


def paths(lang: str) -> tuple[Path, Path, str]:
    """(jobs dir · audio state dir · public base URL) 4 1 book lang"""
    return (ROOT / "data" / "book_jobs" / lang, AUDIO / "out" / "batch" / f"book-{LANGS[lang]['persona']}_{lang}",
            f"https://scagent.de/oh-my-marx/voice/book/{lang}/")


def _omm_pack():
    """audio's omm_pack.opus (ffmpeg libopus voip, = th quote packs' sound) · read-only import, nvr a copy"""
    spec = importlib.util.spec_from_file_location("omm_pack", AUDIO / "omm_pack.py")
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m


def state(sd: Path) -> tuple[dict, dict]:
    """ids.json + scores (LAST row per key wins = th kept take aftr rerolls)"""
    scores = {}
    for line in (sd / "scores.jsonl").read_text().splitlines():
        if line.strip():
            r = json.loads(line)
            scores[r["key"]] = r
    return json.loads((sd / "ids.json").read_text()), scores


PAD_S = (1.2, 0.9)   # 🦠 @1205 "headings w a good break": silence b4 + aftr a chapter title / section heading (s)


def is_head(rid: str) -> bool:
    """`b:<kap>:t` title · `b:<kap>:s<sec>` heading (= no ',' like a ¶ id)"""
    return "," not in rid


NORM_MAX_DB = 10   # gain cap: a near-silent / broken clip nvr gets pumped up


def loudness(wav: Path) -> float | None:
    """integrated loudness (LUFS, EBU R128) via ffmpeg ebur128 · None = no reading (silence)"""
    r = subprocess.run(["ffmpeg", "-nostats", "-i", str(wav), "-af", "ebur128", "-f", "null", "-"], capture_output=True, text=True)
    lines = [x.split() for x in r.stderr.splitlines() if x.strip().startswith("I:")]
    try:
        return float(lines[-1][1])
    except (IndexError, ValueError):
        return None


def chain(eq_af: str, lufs: float | None, target: float | None, pad: bool) -> str:
    """ffmpeg -af: tone ➡ level 2 target (1 static gain per clip = no pumping, 🦠 @1206 "voice same" · clips spread ~7 LU)
    ➡ limiter (gain up must not clip) ➡ heading silence"""
    gain = 0.0 if lufs is None or target is None else max(-NORM_MAX_DB, min(NORM_MAX_DB, target - lufs))
    parts = [eq_af, f"volume={gain:.1f}dB,alimiter=limit=0.89:level=false" if abs(gain) >= 0.1 else "",
             f"adelay={int(PAD_S[0] * 1000)}:all=1,apad=pad_dur={PAD_S[1]}" if pad else ""]
    return ",".join(x for x in parts if x)


def make_enc(om, eq: str | None, target: float | None = None):
    """real encoder = audio's omm_pack opus settings (libopus voip mono, EQ preset) + level norm + silence round titles / headings"""
    def enc(wav: Path, dst: Path, kbps: int, pad: bool = False) -> float:
        if target is None and not pad:
            return om.opus(wav, dst, kbps, eq)
        if not dst.is_file() or dst.stat().st_mtime < wav.stat().st_mtime:
            tmp = dst.with_suffix(".tmp.opus")
            af = chain(om.EQ[eq] if eq else "", loudness(wav) if target is not None else None, target, pad)
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(wav), "-ac", "1", *(["-af", af] if af else []),
                            "-c:a", "libopus", "-b:a", f"{kbps}k", "-application", "voip", str(tmp)], check=True)
            tmp.replace(dst)
        r = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(dst)],
                           capture_output=True, text=True, check=True)
        return float(r.stdout.strip() or 0)
    return enc


def pack_chapter(ch: dict, rows: list[dict], ids: dict, scores: dict, sd: Path, out: Path, kbps: int,
                 keep_bad: bool, enc, workers: int = 8, eq: str | None = None, lang: str = "de") -> dict:
    """1 chapter ➡ out/<NN_kap>.zip ➡ its manifest row · own opus cache per bitrate + tone (`opus24lite/`)"""
    cache = sd / f"opus{kbps}{eq or ''}"   # eq = cache tag (tone + norm, e.g. `lite` · `liten19`)
    cache.mkdir(exist_ok=True)
    todo, missing = [], []
    name = lambda r, k: f"{k}_p.opus" if is_head(r["id"]) else f"{k}.opus"   # padded = own file (same wav may sit unpadded i a quote pack)
    for r in rows:
        m = ids.get(r["id"])
        s = scores.get(m["key"]) if m else None
        wav = sd / "wav" / f"{m['key']}.wav" if m else None
        if not m or m.get("sha") != r["sha"] or not s or not wav.is_file() or (s.get("bad") and not keep_bad):
            missing.append(r["id"])
            continue
        todo.append((r, m["key"], wav))
    with cf.ThreadPoolExecutor(workers) as ex:   # ffmpeg per clip = CPU-bound child procs ➡ threads r enough
        secs = list(ex.map(lambda t: enc(t[2], cache / name(t[0], t[1]), kbps, pad=is_head(t[0]["id"])), todo))
    items = {r["id"]: dict(f=name(r, k), sec=round(sec, 2), sha=r["sha"]) for (r, k, _), sec in zip(todo, secs)}
    created = stamp()
    index = dict(v=FORMAT, persona=LANGS[lang]["persona"], lang=lang, kap=ch["kap"], kbps=kbps, created=created,
                 label=LANGS[lang]["label"], order=[r["id"] for r in rows], items=items)
    z = out / ch["file"].replace(".jsonl", ".zip")
    tmp = z.with_suffix(".tmp")
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_STORED) as zf:   # opus = alr compressed
        zf.writestr("index.json", json.dumps(index, ensure_ascii=False))
        for f in sorted({i["f"] for i in items.values()}):
            zf.write(cache / f, f)
    tmp.replace(z)
    return dict(n=ch["n"], kap=ch["kap"], title=ch["title"], file=z.name, created=created, bytes=z.stat().st_size,
                sha256=hashlib.sha256(z.read_bytes()).hexdigest(), items=len(items),
                sec=round(sum(i["sec"] for i in items.values())), missing=missing)


def manifest(rows: list[dict], kbps: int, lang: str = "de") -> dict:
    return dict(v=FORMAT, lang=lang, persona=LANGS[lang]["persona"], label=LANGS[lang]["label"], kbps=kbps, base=paths(lang)[2],
                created=stamp(), bytes=sum(r["bytes"] for r in rows),
                sec=sum(r["sec"] for r in rows), chapters=rows)


def main(argv=None):
    ap = argparse.ArgumentParser(prog="book_pack", description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-k", "--kbps", type=int, default=24, help="opus bitrate (dflt 24 = 🦠's ear @1205, D-101 · was 12)")
    ap.add_argument("-e", "--eq", default="lite", help="tone preset fr audio's omm_pack EQ (dflt lite = bass B, D-101) · 'none' = as rendered")
    ap.add_argument("-l", "--lang", choices=sorted(LANGS), default="de", help="book lang (dflt de · en = omm-en-d)")
    ap.add_argument("-s", "--state", type=Path, help="audio's batch state dir (ids.json · scores.jsonl · wav/) · dflt book-<persona>_<lang>")
    ap.add_argument("-o", "--out", type=Path, help="out dir (dflt priv/book/<lang>, git-ignored)")
    ap.add_argument("--only", nargs="+", metavar="KAP", help="only these chapters (kap names: 1 · 13 · V1) · manifest = only them")
    ap.add_argument("-n", "--norm", type=float, default=-19.0,
                    help="level evy clip 2 this LUFS (dflt -19 = podcast mono · 🦠 @1206 'voice same') · 0 = off (as rendered)")
    ap.add_argument("-b", "--keep-bad", action="store_true", help="keep flagged takes (best roll) instead o a gap")
    ap.add_argument("-V", "--version", action="version", version="book_pack 1")
    a = ap.parse_args(argv)
    jobs, state_dir, _ = paths(a.lang)
    a.state = a.state or state_dir
    a.out = a.out or ROOT / "priv" / "book" / a.lang
    idx = json.loads((jobs / "index.json").read_text())
    chs = [c for c in idx["chapters"] if not a.only or c["kap"] in a.only]
    ids, scores = state(a.state)
    om = _omm_pack()
    eq = None if a.eq == "none" else a.eq
    if eq and eq not in om.EQ:
        ap.error(f"--eq {a.eq}: not i audio's omm_pack EQ ({', '.join(om.EQ)})")
    target = a.norm or None
    enc = make_enc(om, eq, target)
    tag = (eq or "") + (f"n{abs(int(target))}" if target is not None else "")   # own cache dir per tone + norm
    a.out.mkdir(parents=True, exist_ok=True)
    rows = []
    for c in chs:
        jl = [json.loads(x) for x in (jobs / c["file"]).read_text().splitlines() if x.strip()]
        r = pack_chapter(c, jl, ids, scores, a.state, a.out, a.kbps, a.keep_bad, enc, eq=tag or None, lang=a.lang)
        rows.append(r)
        print(f"📦 {r['file']:<12} {r['items']:>4} items · {r['sec']/60:6.1f} min · {r['bytes']/1e6:5.1f} MB"
              + (f" · ⚠️ {len(r['missing'])} gap" if r["missing"] else ""), file=sys.stderr, flush=True)
    m = manifest(rows, a.kbps, a.lang)
    (a.out / "manifest.json").write_text(json.dumps(m, ensure_ascii=False, indent=1))
    gaps = sum(len(r["missing"]) for r in rows)
    print(f"🧾 {a.out / 'manifest.json'} · {len(rows)} chapters · {m['sec']/3600:.1f} h · {m['bytes']/1e6:.0f} MB · "
          f"{gaps} verses left out (flagged o not rendered)", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
