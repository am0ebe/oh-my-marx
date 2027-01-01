#!/usr/bin/env python3
"""slips — finds spots where th translation model fell out o its language: quotes · Andachten · headings · whole book, 11 langs.

y: "ك资本", "تrier", a ¶ still i German, 10 000 letters under a "[161]" ➡ readers saw them, no tst did (#761 · #769)
wh counts as a slip (th German + English source nxt 2 it decides, so Marx's own Greek / Latin / English quotes pass):
  script    letters o a script th's neither this lang's nor i th source
  fused     Latin letters glued 2 th lang's own i 1 word
  stray     1 Latin word alone i a native sentence, i neither source
  gloss     an editors' ⟨German translation⟩ copied instead o translated ➡ data/i18n_full/gloss.json (reslip.py --gloss)
  german    a stretch o German prose left as it was · english = same, wo th German source quoting it
  label     a short word o th German editors ("4. Auflage" · Siehe · Pfd.) ➡ translate_full.editor_words()
  json      th model's wrapper i th txt
  long      a short source line w a whole ¶ behind it (= th nxt ¶ told twice)
  twice     th txt o a ¶ nxt 2 it stands i this 1 2 (o instead) · whole book + footnotes (#775)
  bloated   far longer / short = far shorter than this lang usually needs 4 that much German (= more told / a part missing)
             · a ¶ th tells only its neighbour, whose own txt is shifted 2 = same letters nowhere ➡ reslip.py --meaning (local model)
used by: check_langs.py (ship + CI refuse on 1) · reslip.py (asks th model again)

usage: slips.py [LANG…]
examples:
  bin/slips.py             # list all, exit 1 on any
  bin/slips.py ar ur       # 2 langs only
"""
import json
import multiprocessing
import pathlib
import re
import sys
import unicodedata

CONTENT = "android/app/src/main/assets/content"
LANGS = ("it", "es", "pt", "zh", "ar", "fr", "ru", "hi", "bn", "ur", "id")
OWN = {"zh": {"CJK"}, "ru": {"CYRILLIC"}, "ar": {"ARABIC"}, "ur": {"ARABIC"}, "hi": {"DEVANAGARI"}, "bn": {"BENGALI"}}
NEUTRAL = {"LATIN", "COMBINING", "MODIFIER", "ZERO", "VARIATION", "FEMININE", "MASCULINE", "MICRO", "DOUBLE-STRUCK", "SCRIPT"}
DE = set("und der die das ist nicht sich mit von auf ein eine einer eines dem den des zu wird werden sie als auch nur oder "
         "durch wie aber daß wenn seine ihre aus bei".split())
EN = set("the and of which that is with was for this are by it as be from have has not they their".split())
WORD = re.compile(r"[^\W\d_]+")
# vowel signs + viramas split a word 4 \w ("রেভো" ➡ 2 pieces, "يُ资本" ➡ 2) ➡ out b4 words are cut
MARKS = re.compile("[" + "".join(chr(c) for c in range(0x300, 0xE00) if unicodedata.category(chr(c)) in ("Mn", "Mc")) + "\u200c\u200d]")
RUN = 12          # words i th window
_script = {}


def script(c):
    if c not in _script:
        _script[c] = unicodedata.name(c, "?").split()[0] if unicodedata.category(c)[0] in "LM" else ""
    return _script[c]


def _prose(t, words, need=5, quoted=""):
    """1st window o RUN words w ≥ need function words o that lang · words th quoted txt hs i th same row o 3 don't count"""
    ws = [w.lower() for w in WORD.findall(t)]
    q = [w.lower() for w in WORD.findall(quoted)]
    known, free = set(zip(q, q[1:], q[2:])), [True] * len(ws)
    for i, tri in enumerate(zip(ws, ws[1:], ws[2:])):
        if tri in known:
            free[i:i + 3] = [False] * 3
    hit = [w in words and f for w, f in zip(ws, free)]
    for i in range(max(1, len(ws) - RUN + 1)):
        if sum(hit[i:i + RUN]) >= need:
            return " ".join(ws[i:i + RUN])
    return None


GLOSS = re.compile(r"[⟨<]([^⟨⟩<>]{3,})[⟩>]")
SAME_GLOSS = {"fahrenheit", "i. i. kaufmann", "batiste", "gummi", "griechisch: tokos"}      # names + words evy lang keeps


def gloss_key(g):
    return g.strip(" \n\"'„“”«».,").lower()


def glosses(t):
    """th editors' ⟨German translation⟩ behind a foreign quote, normalized · only real words"""
    return [k for k in map(gloss_key, GLOSS.findall(t)) if re.search(r"[a-zäöüß]{3}", k)]


def slips(lang, t, de="", en=""):
    """["kind: th spot", …] 4 1 translated txt"""
    out, src = [], de + en
    ok = OWN.get(lang, set()) | NEUTRAL
    for w in WORD.findall(MARKS.sub("", t)):
        s = {script(c) for c in w if c not in src and c != "Δ"} - ok - {""}      # "" = ½ Ⅱ 〇 · Δ = th formula sign
        if s and not ("GREEK" in s and {script(c) for c in w} <= {"GREEK", "LATIN"}):   # a whole Greek word = Marx quotes Aristotle, "ΔG"
            out.append(f"script: {w}")
    own = OWN.get(lang)
    if own and lang != "zh":                     # zh hs no spaces ➡ "的App" = fine
        for w in WORD.findall(MARKS.sub("", t)):
            lat = re.findall(r"[A-Za-zÀ-ɏ]+", w)
            if not lat or not any(script(c) in own for c in w):
                continue
            # "وW" = "and W", "وII": Arabic writes and / to / as glued to th nxt word ➡ fine 4 formula letters
            #   · "وfabricant" = "and fabricant", a word Marx quotes (i th German + th English) ➡ fine 2
            if lang in ("ar", "ur") and re.fullmatch(r"[وفبلك]?(?:ا?لـ?)?[A-Za-zÀ-ɏ]+", w) and (
                    len(lat[0]) == 1 or (lat[0].isupper() and len(lat[0]) < 6 and lat[0] in src)
                    or (lat[0].lower() in de.lower() and lat[0].lower() in en.lower())):
                continue
            out.append(f"fused: {w}")
        # 1 Latin word alone betw native ones, i neither source ("فت acquire هذه") · i (…) = th original term beside its translation ➡ fine
        ws = [(m[0], m.start()) for m in WORD.finditer(t)]
        for i, (w, at) in list(enumerate(ws))[1:-1]:
            if re.fullmatch(r"[A-Za-zÀ-ɏ]{4,}", w) and not re.fullmatch(r"[IVXLCDM]+", w) and w.lower() not in src.lower() \
                    and t[max(0, at - 1):at] not in ("(", "（", "<", "⟨", '"', "“", "«", "'") \
                    and all(any(script(c) in own for c in x) for x, _ in ws[max(0, i - 1):i] + ws[i + 1:i + 2]):
                out.append(f"stray: {w}")
    if (left := sorted({g for g in glosses(t) if g in set(glosses(de)) and g not in SAME_GLOSS})):
        out.append(f"gloss: {' | '.join(left)}")
    if re.match(r'\s*\{\s*"', t) or re.search(r'"(?:de|en|k\d)"\s*:', t) or "\\" in t:
        out.append(f"json: {t[:40]}")
    if (p := _prose(t, DE - {"des"} if lang == "fr" else DE)):
        out.append(f"german: {p}")
    if (m := re.search(r"\d\.\s*Auflage|\b(?:Griechisch|[Ss]iehe|Pfd)\b|„", t)):
        out.append(f"label: {t[max(0, m.start() - 15):m.end() + 15]}")
    if (p := _prose(t, EN, quoted=de)):
        out.append(f"english: {p}")
    if 0 < len(de) < 80 and len(t) > (1.5 if lang == "zh" else 3) * len(de) + 40:
        out.append(f"long: {len(de)} ➡ {len(t)}")
    return out


# ── ¶ against its neighbours (#775) ──
NOLETTER = re.compile(r"[\W\d_]+")
LATIN = re.compile(r"[a-zß-ɏ]")
NEAR = (-3, -2, -1, 1, 2, 3)


def letters(t):
    return NOLETTER.sub("", t.lower())


def usual(rows):
    """how many letters this lang needs per German letter (median) · rows = [(de, t)] as letters · None = too few 2 know"""
    r = sorted(len(t) / len(de) for de, t in rows if len(de) > 200 and t)
    return r[len(r) // 2] if len(r) >= 20 else None


def neighbours(lang, rows):
    """rows = [(key, de, t)] i book order, 1 kind ➡ {key: ["twice: …" | "bloated: …" | "short: …"]}
    twice = letters o a near ¶ (cut i2 pieces) stand i this 1 2, + they don't i th German · both o a pair get th mark:
    th letters alone can't say which 1 is wrong (reslip.py asks th local model 4 th meaning)"""
    n = 5 if lang == "zh" else 12
    de, t = [letters(r[1]) for r in rows], [letters(r[2]) for r in rows]
    cut = lambda s, k: [s[i:i + k] for i in range(0, len(s) - k + 1, k)]
    pieces, usually, out = [cut(x, n) for x in t], usual(zip(de, t)), {}
    for i, (key, _, _) in enumerate(rows):
        if not de[i] or not t[i]:
            continue
        r = len(t[i]) / len(de[i]) / usually if usually and len(de[i]) > 120 else 1
        # Latin originals Marx gives i (…) stay ➡ i a dense script (zh) they look like a 2nd ¶ ➡ don't count
        extra = r * len(LATIN.sub("", t[i])) / len(t[i]) if lang in OWN else r
        bad = [f"bloated: {r:.1f} × th usual length"] if extra > 1.75 else [f"short: {r:.2f} × th usual length"] if r < .55 else []
        for o in NEAR:
            j = i + o
            if not 0 <= j < len(rows) or len(pieces[j]) < 3:
                continue
            if abs(o) == 1 and rows[max(i, j)][1].lstrip().startswith("⟨"):
                continue                       # a quote, then th editors' ⟨translation⟩ o it = th same twice, on purpose (Dante, Gladstone)
            hits = [p for p in pieces[j] if p in t[i]]
            part = len(hits) / len(pieces[j])
            # < 5 different pieces = "Reports of Insp. of Fact." twice, a set phrase · unless it's ~all o a short ¶
            if part < .1 or len(set(hits)) < (3 if part > .9 else 5):
                continue
            own = cut(de[j], 12)
            same = sum(p in de[i] for p in own) / len(own) if own else 0
            part -= same
            if same < .4 and (part > .3 or (part > .08 and r > 1.3)):      # same ≥ .4 = Marx quotes himself
                bad.append(f"twice: {part:.0%} o {rows[j][0]}")
        if bad:
            out[key] = bad
    return out


def _json(f):
    try:
        return json.loads(f.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None


def sources(root):
    """{(kind, key): (de, en)} fr th shipped assets · keys = those o i18n_xx / full_xx"""
    d, s = pathlib.Path(root) / CONTENT, {}
    for v in _json(d / "verses.json") or []:
        s["v", v["id"]] = v.get("de") or "", v.get("en") or ""
        if v.get("qd"):
            s["q", v["id"]] = v["qd"], v.get("qe") or ""
        if v.get("pd"):
            s["p", v["id"]] = v["pd"], v.get("pe") or ""
        if v.get("st"):
            s["sec", v["st"]] = v["st"], v.get("ste") or ""
    for n in _json(d / "notes.json") or []:
        s["fn", f"{n['kap']}:{n['n']}"] = n.get("de") or "", n.get("en") or ""
    for p in _json(d / "plans.json") or []:
        s["plan", p["id"]] = p.get("tde", "") + "\n" + p.get("dde", ""), p.get("ten", "") + "\n" + p.get("den", "")
        for i, x in enumerate(p.get("days", [])):
            s["a", f"{p['id']}:{i}"] = x.get("ad") or "", x.get("ae") or ""
            s["x", f"{p['id']}:{i}"] = x.get("xd") or "", x.get("xe") or ""
    for c in _json(d / "chapters.json") or []:
        s["chap", c["kap"]] = c["de"], c["en"]
    return s


def scan(root, src=None, langs=LANGS):
    """yield (lang, kind, key, txt, [slip, …]) 4 evy shipped txt th hs ≥ 1"""
    root = pathlib.Path(root)
    src = sources(root) if src is None else src
    for lang in langs:
        for name in ("i18n", "full"):
            for kind, d in (_json(root / CONTENT / f"{name}_{lang}.json") or {}).items():
                near = neighbours(lang, [(k, de, d[k]) for (kd, k), (de, _) in src.items() if kd == kind and k in d]) if name == "full" else {}
                for k, t in d.items():
                    t = "\n".join(t) if isinstance(t, list) else t
                    de, en = src.get((kind, k), ("", k if kind == "ui" else ""))
                    if (bad := slips(lang, t, de, en) + near.get(k, [])):
                        yield lang, kind, k, t, bad


def _lang(job):
    return list(scan(job[0], langs=[job[1]]))


def main(argv):
    if {"-h", "--help"} & set(argv):
        print(__doc__)
        return 0
    root, n = pathlib.Path(__file__).resolve().parent.parent, 0
    with multiprocessing.Pool(min(6, len(argv or LANGS))) as pool:                    # 14 s ➡ 4 s
        for rows in pool.imap(_lang, [(root, x) for x in argv or LANGS]):
            for lang, kind, k, _, bad in rows:
                n += 1
                print(f"{lang} {kind} {k[:40]} · " + " · ".join(b[:120] for b in bad[:6]))
    print(f"{'❌' if n else '✔️'} {n} txts w a slip")
    return 1 if n else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
