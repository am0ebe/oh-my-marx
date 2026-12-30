"""jsonl — read + write th data/*.jsonl files so a cut run (crash · full disk · ctrl-c) costs ≤ 1 line (shared by th bin/ scripts)

y: th resumable tools append 1 line per LLM answer (hours o GPU). Cut mid-line ➡ th nxt start died on that half line,
   and wo a check th nxt append wd glue its row onto it = 1 broken row i th middle. Th rebuild tools (split · frac · align)
   wrote straight over their files: cut there = half a file, o new ids i 1 file + old ones i th nxt (review_1225).

not a cmd · use:
  from jsonl import rows, append, swap, lines
  done = {r["id"] for r in rows(OUT)}                    # missing file = [] · a cut last line is skipped + said
  with append(OUT) as out: out.write(…)                  # drops a cut tail 1st, then opens 4 append
  swap({a: lines(rows_a), b: lines(rows_b)})             # all written aside, only then renamed
"""
import json
import os
import pathlib
import sys


def lines(rs) -> str:
    return "".join(json.dumps(r, ensure_ascii=False) + "\n" for r in rs)


def _tail(raw: bytes):
    """(where th last line starts, is it cut?) · cut = no newline at th end + no JSON · evythg else broken = a real bug, stays loud"""
    if not raw or raw.endswith(b"\n"):
        return len(raw), False
    at = raw.rfind(b"\n") + 1
    try:
        json.loads(raw[at:])
        return at, False
    except ValueError:          # JSONDecodeError + a cut UTF-8 char (UnicodeDecodeError) are both ValueErrors
        return at, True


def rows(p) -> list:
    """evy row · read-only: anoth tool may be mid-write i th same file right now"""
    p = pathlib.Path(p)
    if not p.exists():
        return []
    raw = p.read_bytes()
    at, cut = _tail(raw)
    if cut:
        print(f"⚠️ {p.name}: last line cut off (a run died there) ➡ skipped, gets asked again", file=sys.stderr)
        raw = raw[:at]
    return [json.loads(l) for l in raw.split(b"\n") if l.strip()]


def append(p):
    """open 4 append on a clean line start"""
    p = pathlib.Path(p)
    if p.exists():
        raw = p.read_bytes()
        at, cut = _tail(raw)
        if cut:
            os.truncate(p, at)
        elif raw and not raw.endswith(b"\n"):
            with open(p, "ab") as f:
                f.write(b"\n")
    return open(p, "a", encoding="utf-8")


def swap(files: dict):
    """{path: txt} · all or (nearly) nothing: a crash while writing touches no real file · only th renames at th end r not 1 step"""
    tmps = []
    try:
        for p, txt in files.items():
            p = pathlib.Path(p)
            t = p.with_name(p.name + ".tmp")
            tmps.append((t, p))
            t.write_text(txt, encoding="utf-8")
    except BaseException:
        for t, _ in tmps:
            t.unlink(missing_ok=True)
        raise
    for t, p in tmps:
        t.replace(p)
