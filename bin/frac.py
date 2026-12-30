#!/usr/bin/env python3
"""frac — MEW fractions `2<SUP>1</SUP>/<FONT>2</FONT>` ➡ "2½" (was "21/2" = 21 halves aftr th tag strip)

y: split.py stripped th <SUP> tags ➡ 2½ Arbeitstage read "21/2", 13⅓ read "131/3" (~200 i txt + notes, audio #1129)
  · th app shows de.jsonl as is ➡ readers saw th OCR-looking numbers
wh: `fix_html()` = th glyph rule (split.py calls it) · `--migrate` = 1-time: carry th new DE txt into evy file
  th keys on it (verses · scores join · tags de_sha · i18n src · i18n_full sha) so no cache goes stale
  · ½ ⅓ ⅔ ¼ ¾ … = 1 glyph · rest = ¹⁄₇ (super ⁄ sub) · letter fractions (m/v) stay plain

usage: frac.py --migrate [--dry]   (aftr bin/split.py, b4 bin/build.py)
examples:
  bin/split.py && bin/frac.py --migrate --dry      # count wh would change, write nothing
  bin/split.py && bin/frac.py --migrate && bin/build.py && bin/translate.py --export-only && bin/translate_full.py --export
  bin/frac.py --test                               # self-ck (glyphs + migration math)
"""
import argparse, hashlib, json, pathlib, re, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "bin"))
import jsonl  # noqa: E402  (sibling module: all files written aside, then renamed)
DATA = ROOT / "data"
# only glyphs Literata hs (⅕ ⅙ ⅐ ⅑ ⅒ … missing ➡ ¹⁄₅ form) · subset keeps U+2150-215F + U+2070-209F (bin/font_subset.sh)
VULGAR = {(1, 2): "½", (1, 3): "⅓", (2, 3): "⅔", (1, 4): "¼", (3, 4): "¾", (1, 8): "⅛", (3, 8): "⅜", (5, 8): "⅝", (7, 8): "⅞"}
SUP, SUB = str.maketrans("0123456789", "⁰¹²³⁴⁵⁶⁷⁸⁹"), str.maketrans("0123456789", "₀₁₂₃₄₅₆₇₈₉")
UNSUP, UNSUB = {v: k for k, v in zip("0123456789", "⁰¹²³⁴⁵⁶⁷⁸⁹")}, {v: k for k, v in zip("0123456789", "₀₁₂₃₄₅₆₇₈₉")}
GLYPH_OCR = {g: f"{a}/{b}" for (a, b), g in VULGAR.items()}
# <SUP>1</FONT></SUP>/<FONT SIZE=2>2  (FONT tags vary: SIZE=2 · "2" · "-1" · none)
RAW = re.compile(r"<SUP>\s*(\d+)\s*(?:</FONT>\s*)?</SUP>\s*/\s*(?:<FONT[^>]*>\s*)?(\d+)", re.I)
TOKEN = re.compile(r"\d*(?:[" + "".join(VULGAR.values()) + r"]|[⁰¹²³⁴⁵⁶⁷⁸⁹]+⁄[₀₁₂₃₄₅₆₇₈₉]+)")

def glyph(a: str, b: str) -> str:
    return VULGAR.get((int(a), int(b))) or a.translate(SUP) + "⁄" + b.translate(SUB)

def fix_html(frag: str) -> str:
    return RAW.sub(lambda m: glyph(m.group(1), m.group(2)), frag)

def ocr(tok: str) -> str:
    """"2½" ➡ "21/2" · "2¹⁄₇" ➡ "21/7" = how th old strip wrote it"""
    if "⁄" in tok:
        num, den = tok.split("⁄")
        whole = "".join(c for c in num if c.isascii())
        return whole + "".join(UNSUP[c] for c in num if not c.isascii()) + "/" + "".join(UNSUB[c] for c in den)
    return tok[:-1] + GLYPH_OCR[tok[-1]]

def pairs(new: str):
    """[(old OCR token, new token)] 4 th fractions i a fixed txt"""
    return [(ocr(t), t) for t in dict.fromkeys(TOKEN.findall(new))]

def carry(txt: str, ps) -> str:
    """apply th pairs 2 an oth copy (quote · translation) · digit-bounded, so "121/2" ≠ "21/2" """
    for o, n in sorted(ps, key=lambda p: -len(p[0])):
        txt = re.sub(r"(?<![\d/,.])" + re.escape(o) + r"(?![\d/])", n, txt)
    return txt

def sha(s, n): return hashlib.sha1(s.encode()).hexdigest()[:n]
def jl(p): return [json.loads(l) for l in open(p, encoding="utf-8")]

def changed(name, key):
    """{key: (old, new)} 4 rows whose DE txt split.py changed (old = git HEAD)"""
    old = {key(r): r["de"] for r in map(json.loads, subprocess.run(["git", "show", f"HEAD:data/{name}"], cwd=ROOT,
           capture_output=True, text=True, check=True).stdout.splitlines())}
    out, bad = {}, []
    for r in jl(DATA / name):
        o = old.get(key(r))
        if o is None or o == r["de"]: continue
        ps = pairs(r["de"])
        (out.__setitem__(key(r), (o, r["de"], ps)) if carry(o, ps) == r["de"] else bad.append(key(r)))
    return out, bad

def migrate(dry: bool):
    V, bv = changed("de.jsonl", lambda r: r["id"])
    N, bn = changed("notes_de.jsonl", lambda r: f"{r['kap']}:{r['n']}")
    if bv or bn:
        sys.exit(f"❌ not only fractions changed: verses {bv[:5]} notes {bn[:5]} ➡ ck split.py, nothing written")
    by_old = {o: (n, ps) for o, n, ps in V.values()}
    count = {}
    def note(f, n=1): count[f] = count.get(f, 0) + n
    files = {}
    # verses.jsonl (align output) · notes.jsonl: de by id
    rows = jl(DATA / "verses.jsonl")
    for r in rows:
        if r["id"] in V and r["de"] == V[r["id"]][0]: r["de"] = V[r["id"]][1]; note("verses.jsonl")
    files["verses.jsonl"] = rows
    rows = jl(DATA / "notes.jsonl")
    for r in rows:
        k = f"{r['kap']}:{r['n']}"
        if k in N and r["de"] == N[k][0]: r["de"] = N[k][1]; note("notes.jsonl")
    files["notes.jsonl"] = rows
    # scores join = verses_scored_v0 de (old ids) == verses de ➡ both move together · quote_de = verbatim slice
    v0 = jl(DATA / "verses_scored_v0.jsonl"); v0_ps = {}
    for r in v0:
        if r["de"] in by_old: v0_ps[r["id"]] = by_old[r["de"]][1]; r["de"] = by_old[r["de"]][0]; note("verses_scored_v0.jsonl")
    files["verses_scored_v0.jsonl"] = v0
    rows = jl(DATA / "scores.jsonl")
    for r in rows:
        if r["id"] in v0_ps and (q := carry(r.get("quote_de", ""), v0_ps[r["id"]])) != r.get("quote_de", ""):
            r["quote_de"] = q; note("scores.jsonl")
    files["scores.jsonl"] = rows
    # tags: by German-txt hash (retag.de_sha, 12)
    rows = jl(DATA / "tags.jsonl")
    for r in rows:
        if r["id"] in V and r["de_sha"] == sha(V[r["id"]][0], 12): r["de_sha"] = sha(V[r["id"]][1], 12); note("tags.jsonl")
    files["tags.jsonl"] = rows
    # i18n (quotes etc.): src = de \0 en · i18n_full: src = sha10(de) · t = carry th same tokens (LLMs copied "21/2")
    for d, full in (("i18n", False), ("i18n_full", True)):
        for p in sorted((DATA / d).glob("*.jsonl")):
            rows = jl(p)
            for r in rows:
                hit = V.get(r.get("k")) if r.get("kind") in ("q", "v") else N.get(r.get("k")) if r.get("kind") == "fn" else None
                if not hit: continue
                o, n, ps = hit
                if full:
                    if r.get("src") == sha(o, 10): r["src"] = sha(n, 10); note(f"{d}/*.jsonl src")
                elif "src" in r:
                    de, _, en = r["src"].partition("\x00")
                    if (de2 := carry(de, ps)) != de: r["src"] = de2 + "\x00" + en; note(f"{d}/*.jsonl src")
                if "t" in r and (t := carry(r["t"], ps)) != r["t"]: r["t"] = t; note(f"{d}/*.jsonl t")
            files[f"{d}/{p.name}"] = rows
    print(f"🔢 {len(V)} Verse + {len(N)} Fußnoten w fractions fixed ({sum(len(x[2]) for x in V.values())} + "
          f"{sum(len(x[2]) for x in N.values())} tokens)")
    for f, n in count.items(): print(f"  {f}: {n}")
    if dry: print("  --dry: nothing written"); return
    jsonl.swap({DATA / f: jsonl.lines(rows) for f, rows in files.items()})
    print("✔️ written ➡ nxt: bin/build.py && bin/translate.py --export-only && bin/translate_full.py --export")

def test():
    assert fix_html('sind 2<FONT SIZE="-1"><SUP>1</FONT></SUP>/<FONT SIZE=2>2</FONT> Tage') == 'sind 2<FONT SIZE="-1">½</FONT> Tage'   # oth tags = split's strip
    assert fix_html("13<SUP>1</SUP>/3") == "13⅓" and fix_html("<SUP>2</FONT></SUP>/<FONT SIZE=\"2\">7") == "²⁄₇"
    assert fix_html("<SUP>m</FONT></SUP>/<FONT SIZE=2>v") == "<SUP>m</FONT></SUP>/<FONT SIZE=2>v"   # m/v = formula, kept
    assert ocr("2½") == "21/2" and ocr("13⅓") == "131/3" and ocr("2¹¹⁄₁₂") == "211/12" and ocr("½") == "1/2"
    assert carry("2,5 und 21/2 und 121/2 Tage", [("21/2", "2½")]) == "2,5 und 2½ und 121/2 Tage"
    assert carry("1/2 Tag", pairs("½ Tag")) == "½ Tag" and pairs("2½ + 2½ + ⅓") == [("21/2", "2½"), ("1/3", "⅓")]
    print("✔️ frac self-ck")

if __name__ == "__main__":
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-m", "--migrate", action="store_true", help="carry split.py's fixed DE txt into th keyed data files")
    ap.add_argument("-n", "--dry", action="store_true", help="with --migrate: count only, write nothing")
    ap.add_argument("-t", "--test", action="store_true", help="self-ck")
    ap.add_argument("-V", "--version", action="version", version="frac 1")
    a = ap.parse_args()
    if a.test: test()
    elif a.migrate: migrate(a.dry)
    else: ap.print_help()
