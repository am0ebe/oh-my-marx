#!/usr/bin/env python3
"""book_jobs — Kapital Bd. 1 (DE) ➡ `voice batch` job files, 1 per chapter (#450 · D-097): th whole-book audio pack

y: 🦠 @1129 "Lez do German language pack" = whole book i 1 voice (scholar-lite) · omm owns ids + txt, audio renders
   · 1 jsonl per chapter (in book order) ➡ a cut loses ≤ 1 chapter, audio can render + ship chapter by chapter
wh: id `b:<verse id>` (= th reader's verse id ➡ page sync) + `b:<kap>:t` (chapter title, read 1st)
    · `sha` = sha1(raw DE)[:12] = same rule as th quote clips (app spots a stale clip aftr a txt edit)
    · `text` = th read-aloud form: footnote marks gone · abbrevs spelled out (d.h. · z.B. · usw. · Pfd.St. · sh. · d.)
      · fractions as words (2½ ➡ 2 einhalb · ¹⁄₁₅ ➡ 1 Fünfzehntel) · W - G - W ➡ W, G, W · Buch II ➡ Buch 2
    · out: data/book_jobs/de/NN_<kap>.jsonl + index.json (chapter · items · chars · h audio · GPU h)

usage: book_jobs.py (-w | -n) [-o DIR] [-V]   · bare run = this help (writes ➡ vibe++ D-031 A)
examples:
  bin/book_jobs.py -n                  # dry: per-chapter table (items · chars · h · GPU h) + lexicon hit counts
  bin/book_jobs.py -w                  # write th 32 files (31 chapters + index.json)
  bin/book_jobs.py -n --show 1,11      # print 1 verse raw ⬄ read-aloud (lexicon ck)
  bin/book_jobs.py -w -l en            # 🇬🇧 EN pack jobs ➡ data/book_jobs/en/ (same ids as DE)
"""
import argparse, hashlib, json, pathlib, re, sys

VERSION = "0.1.0"
ROOT = pathlib.Path(__file__).resolve().parents[1]
CONTENT = ROOT / "android/app/src/main/assets/content"
OUT = ROOT / "data/book_jobs/de"
CPS, RTF = 16.9, 0.65   # measured @1129 over 1471 voxr scholar-lite DE quote clips (audio scores.jsonl: chars/sec · gen/sec)

DEN = {2: "halb", 3: "Drittel", 4: "Viertel", 5: "Fünftel", 6: "Sechstel", 7: "Siebtel", 8: "Achtel", 9: "Neuntel",
       10: "Zehntel", 11: "Elftel", 12: "Zwölftel", 13: "Dreizehntel", 14: "Vierzehntel", 15: "Fünfzehntel",
       16: "Sechzehntel", 17: "Siebzehntel", 18: "Achtzehntel", 19: "Neunzehntel", 20: "Zwanzigstel",
       24: "Vierundzwanzigstel", 30: "Dreißigstel", 40: "Vierzigstel", 50: "Fünfzigstel", 60: "Sechzigstel",
       100: "Hundertstel"}
VULGAR = {"½": (1, 2), "⅓": (1, 3), "⅔": (2, 3), "¼": (1, 4), "¾": (3, 4), "⅛": (1, 8), "⅜": (3, 8), "⅝": (5, 8), "⅞": (7, 8)}
UNSUP = str.maketrans("⁰¹²³⁴⁵⁶⁷⁸⁹", "0123456789")
UNSUB = str.maketrans("₀₁₂₃₄₅₆₇₈₉", "0123456789")
ROMAN = {"I": 1, "II": 2, "III": 3, "IV": 4, "V": 5, "VI": 6, "VII": 7, "VIII": 8, "IX": 9, "X": 10}
NOLETTER = r"(?<![A-Za-zÄÖÜäöüß])"

# (name, pattern, replacement) · order matters (Pfd.St. b4 St. · money b4 d.h.)
LEX = [
    ("footnote", r"\s*\[\d+\]", ""),
    ("ref ⟨siehe⟩", r"\s*⟨siehe[^⟩]*⟩", ""),
    ("⟨⟩ unwrap", r"⟨([^⟩]*)⟩", r"(\1)"),
    ("Pfd.St.", r"Pfd\. ?St\.", "Pfund Sterling"),
    ("sh.", NOLETTER + r"sh\.", "Schilling"),
    ("pence d.", r"(?<=\d) d\.|(?<=[½⅓⅔¼¾⅛⅜⅝⅞]) d\.", " Pence"),
    ("d.h.", NOLETTER + r"d\. ?h\.", "das heißt"),
    ("z.B.", NOLETTER + r"z\. ?B\.", "zum Beispiel"),
    ("usw.", NOLETTER + r"(?:u\. ?s\. ?w\.|usw\.)", "und so weiter"),
    ("etc.", NOLETTER + r"etc\.", "et cetera"),
    ("resp.", NOLETTER + r"resp\.", "respektive"),
    ("vgl.", NOLETTER + r"vgl\.", "vergleiche"),
    ("l.c.", NOLETTER + r"l\. ?c\.", "am angeführten Ort"),
    ("S. n", NOLETTER + r"S\. ?(?=\d)", "Seite "),
    ("p. n", NOLETTER + r"pp?\. ?(?=\d)", "Seite "),
    ("Bd.", NOLETTER + r"Bd\.", "Band"),
    ("Nr.", NOLETTER + r"Nr\.", "Nummer"),
    ("Dr.", NOLETTER + r"Dr\.", "Doktor"),
    ("Ztr.", NOLETTER + r"Ztr\.", "Zentner"),
    ("Qrs.", NOLETTER + r"Qrs\.", "Quarters"),
    ("W - G - W", r"\b([WG]'?) ?[—–-] ?(?=[WG]\b)", r"\1, "),
    ("Buch II", r"\b(Buch|Band|Kapitel|Abschnitt|Teil) (X|IX|VIII|VII|VI|IV|V|III|II|I)\b",
     lambda m: f"{m.group(1)} {ROMAN[m.group(2)]}"),
]

# 🇬🇧 EN (v1.1 EN pack, 🦠 @1207 "lez start english lang pack") · counts = hits over th 1867 `en` verses @1207
NUM_ = r"\d{1,3}(?:,\d{3})*"          # \b b4 it ➡ "1840s" (decade) nvr matches as money
FR_ = r"(?: \d/\d+| ?[½⅓⅔¼¾⅛⅜⅝⅞])?"   # "10 1/2d." · "7¾d." · "1 ½d."
LEX_EN = [
    ("footnote", r"\s*\[\d+\]", ""),                                                       # 1105
    ("⟨⟩ unwrap", r"⟨([^⟩]*)⟩", r"(\1)"),
    ("£ n", r"£\s?(" + NUM_ + r"(?:\.\d+)?" + FR_ + ")", lambda m: m.group(1) + (" pound" if m.group(1) == "1" else " pounds")),  # 329
    ("n s.", r"\b(" + NUM_ + FR_ + r")\s?s\b\.?", lambda m: m.group(1) + (" shilling" if m.group(1) == "1" else " shillings")),    # 175
    ("n d.", r"\b(" + NUM_ + FR_ + r")\s?d\b\.?", lambda m: m.group(1) + (" penny" if m.group(1) == "1" else " pence")),            # 91
    ("¾d.", r"(?<!\d)([½⅓⅔¼¾⅛⅜⅝⅞])\s?([sd])\b\.?", lambda m: m.group(1) + (" pence" if m.group(2) == "d" else " shillings")),
    ("lbs.", r"\blbs\b\.?|\blb\.", "pounds"), ("yds", r"\byds?\b\.?", "yards"), ("ozs.", r"\bozs?\.", "ounces"), ("cwt.", r"\bcwt\.", "hundredweight"),
    ("qrs.", r"\bqrs\.", "quarters"),
    ("i.e.", r"\bi\. ?e\.", "that is"), ("e.g.", r"\be\. ?g\.", "for example"), ("viz.", r"\bviz\.", "namely"),
    ("&c.", r"&c\.?", "et cetera"), ("etc.", r"\betc\.", "et cetera"),
    ("p. n", r"\bpp?\. ?(?=\d)", "page "), ("Vol.", r"\bVol\.", "Volume"), ("ch.", r"\bch\.", "chapter"),
    ("No.", r"\bNo\. ?(?=\d)", "number "), ("Dr.", r"\bDr\.", "Doctor"), ("Mrs.", r"\bMrs\.", "Missus"),
    ("Mr.", r"\bMr\.", "Mister"), ("St.", r"\bSt\.", "Saint"),
    ("C - M - C", r"\b([CM]'?) ?[—–-] ?(?=[CM]'?\b)", r"\1, "),                             # 66
    ("Book II", r"\b(Book|Volume|Chapter|Part|Section) (X|IX|VIII|VII|VI|IV|V|III|II|I)\b",
     lambda m: f"{m.group(1)} {ROMAN[m.group(2)]}"),
]
# "… 8s. 6d. A ton" = abbrev AND full stop ➡ § keeps th sentence end (= DE END_ABBR trick)
END_ABBR_EN = re.compile(r"((?<=[\d½⅓⅔¼¾⅛⅜⅝⅞])\s?[sd]\.|&c\.|etc\.|lbs?\.|viz\.|i\. ?e\.|e\. ?g\.)(?=\s+[A-Z])")
NUM_EN = {1: "One", 2: "Two", 3: "Three", 4: "Four", 5: "Five", 6: "Six", 7: "Seven", 8: "Eight", 9: "Nine", 10: "Ten",
          11: "Eleven", 12: "Twelve", 13: "Thirteen", 14: "Fourteen", 15: "Fifteen"}
DEN_EN = {2: ("half", "halves"), 3: ("third", "thirds"), 4: ("quarter", "quarters"), 5: ("fifth", "fifths"),
          6: ("sixth", "sixths"), 8: ("eighth", "eighths"), 9: ("ninth", "ninths"), 10: ("tenth", "tenths"),
          12: ("twelfth", "twelfths"), 16: ("sixteenth", "sixteenths"), 20: ("twentieth", "twentieths")}
WORD_EN = {1: "a", 2: "two", 3: "three", 5: "five", 7: "seven"}


def frac_words_en(t: str) -> str:
    def say(whole, n, d):   # 2½ ➡ "2 and a half" · ¾ ➡ "three quarters" · 10 1/2 ➡ "10 and a half"
        one, many = DEN_EN.get(d, (f"{d}th", f"{d}ths"))
        word = f"{WORD_EN.get(n, n)} {one if n == 1 else many}"
        return f"{whole} and {word}" if whole else word
    t = re.sub(r"\b(\d+) (\d)/(\d+)\b", lambda m: say(m.group(1), int(m.group(2)), int(m.group(3))), t)
    # bare 1/4 · 8/10ths ➡ words, only known denominators (80/52 · 1/10950 = math, left as is)
    t = re.sub(r"(?<![\d/])(\d)/(\d{1,2})(?: ?ths)?\b(?!/)",
               lambda m: say("", int(m.group(1)), int(m.group(2))) if int(m.group(2)) in DEN_EN else m.group(), t)
    return re.sub(r"(?:(\d+) ?)?([½⅓⅔¼¾⅛⅜⅝⅞])", lambda m: say(m.group(1) or "", *VULGAR[m.group(2)]), t)


def read_aloud_en(raw: str, hits: dict | None = None) -> str:
    t = END_ABBR_EN.sub(r"\1§", raw)
    for name, pat, rep in LEX_EN:
        t, n = re.subn(pat, rep, t)
        if hits is not None and n: hits[name] = hits.get(name, 0) + n
    f = frac_words_en(t)
    if hits is not None and f != t: hits["fractions"] = hits.get("fractions", 0) + 1
    return re.sub(r"\s+", " ", f.replace("§", ".")).strip()


def den(d: int) -> str:
    return DEN.get(d) or f"{d}stel"


def frac_words(t: str) -> str:
    def sup(m):   # 2¹⁄₁₅ ➡ "2 1 Fünfzehntel"
        whole, num, d = m.group(1), m.group(2).translate(UNSUP), int(m.group(3).translate(UNSUB))
        return (whole + " " if whole else "") + f"{num} {den(d)}"
    t = re.sub(r"(\d*)([⁰¹²³⁴⁵⁶⁷⁸⁹]+)⁄([₀₁₂₃₄₅₆₇₈₉]+)", sup, t)
    def vul(m):   # 2½ ➡ "2 einhalb" · ½ ➡ "ein halb" · 1⅔ ➡ "1 zwei Drittel"
        whole, (n, d) = m.group(1), VULGAR[m.group(2)]
        if d == 2: return f"{whole} einhalb" if whole else "ein halb"
        word = ("ein" if n == 1 else {2: "zwei", 3: "drei", 5: "fünf", 7: "sieben"}[n]) + " " + den(d)
        return f"{whole} {word}" if whole else word
    return re.sub(r"(\d*)([½⅓⅔¼¾⅛⅜⅝⅞])", vul, t)


# "… 10½ d. Die Waren" = abbrev AND full stop ➡ mark it (§) b4 spelling out, so th sentence still ends
OPENERS = ("Die|Der|Das|Dies|Diese|Dieser|Dieses|Es|Er|Sie|Wir|Ich|Man|In|Im|Auf|Aber|Und|So|Wenn|Ein|Eine|Als|Mit|"
           "Nach|Von|Zu|Um|Bei|Wie|Was|Daß|Da|Doch|Nun|Hier|Dagegen|Denn|Ja|Nein|Gesetzt|Nehmen|Setzen")
END_ABBR = re.compile(r"(usw\.|u\. ?s\. ?w\.|etc\.|(?<=[\d½⅓⅔¼¾⅛⅜⅝⅞]) d\.|sh\.|Pfd\. ?St\.)(?=\s+(?:" + OPENERS + r")\b)")


def read_aloud(raw: str, hits: dict | None = None) -> str:
    t = END_ABBR.sub(r"\1§", raw)
    for name, pat, rep in LEX:
        t, n = re.subn(pat, rep, t)
        if hits is not None and n: hits[name] = hits.get(name, 0) + n
    f = frac_words(t)
    if hits is not None and f != t: hits["fractions"] = hits.get("fractions", 0) + 1
    return re.sub(r"\s+", " ", f.replace("§", ".")).strip()


NUM = {1: "Eins", 2: "Zwei", 3: "Drei", 4: "Vier", 5: "Fünf", 6: "Sechs", 7: "Sieben", 8: "Acht", 9: "Neun", 10: "Zehn",
       11: "Elf", 12: "Zwölf", 13: "Dreizehn", 14: "Vierzehn", 15: "Fünfzehn"}
HEAD_FIX = [(r"(\w)\(", r"\1 ("), (r"\bArbei$", "Arbeit")]   # mlwerke src: "Wert(Wertsubstanz" · Kap 1.2 cut off ("Arbei") · split.py fixes both since #610 ➡ no-op now, kept 4 old data


def head_aloud(st: str, lang: str = "de") -> str:
    """section title ➡ spoken heading (🦠 @1205 "read th headings w a good break, maybe w th number")
    "1. Die Ware" ➡ "Eins. Die Ware." · "A) Einfache …" ➡ "A. Einfache …." · th pause = pack ti (book_pack.py), not txt"""
    t = st.strip()
    for pat, rep in HEAD_FIX:
        t = re.sub(pat, rep, t)
    nums = NUM_EN if lang == "en" else NUM
    t = re.sub(r"^(\d+)\.\s*", lambda m: f"{nums.get(int(m.group(1)), m.group(1))}. ", t)
    t = re.sub(r"^([A-Za-z])\)\s*", r"\1. ", t)
    t = LANGS[lang]["aloud"](t)
    return t if t[-1:] in ".!?" else t + "."


# per lang: txt field i verses.json · section-title field · chapters.json title field · "Kapitel" word · read-aloud fn
LANGS = {"de": dict(txt="de", lead="ld", st="st", title="de", kap="Kapitel", aloud=read_aloud),
         "en": dict(txt="en", lead="le", st="ste", title="en", kap="Chapter", aloud=read_aloud_en)}


def sha(s: str) -> str:
    """= audio omm_pack.sha: sha1 hex, 1st 12, over th RAW app string"""
    return hashlib.sha1(s.encode()).hexdigest()[:12]


def build(hits=None, lang="de"):
    L = LANGS[lang]
    verses = json.loads((CONTENT / "verses.json").read_text(encoding="utf-8"))
    titles = {c["kap"]: c[L["title"]] for c in json.loads((CONTENT / "chapters.json").read_text(encoding="utf-8"))}
    chapters = {}
    for v in verses:
        chapters.setdefault(v["kap"], []).append(v)
    out = []
    for i, (kap, vs) in enumerate(chapters.items()):
        title = titles.get(kap, "")
        spoken = (f"{L['kap']} {kap}. " if kap[0].isdigit() else "") + re.sub(r"^\d+\.\s*", "", title)   # "1. Die Ware" ➡ "Kapitel 1. Die Ware"
        rows = [dict(id=f"b:{kap}:t", text=spoken, lang=lang, sha=sha(title), kind="b", kap=kap)]
        sec = None
        for v in vs:
            # 📑 section heading (`b:<kap>:s<sec>`) right b4 its 1st ¶ · app: ▶ fr that ¶ starts at th heading (BookPlayer.startAt)
            if v.get("sec") and v["sec"] != sec and v.get(L["st"]):
                rows.append(dict(id=f"b:{kap}:s{v['sec']}", text=head_aloud(v[L["st"]], lang), lang=lang, sha=sha(v[L["st"]]), kind="b", kap=kap))
            sec = v.get("sec")
            if t := L["aloud"](v[L["txt"]], hits):   # footnote-only ¶ ("[256]") = nothing 2 say ➡ no job (audio #473: 5 empty)
                # 🧷 D-136: sha = th ¶ wo its glued half sentence (app: Verse.said) ➡ old clips + a new render both stay valid
                rows.append(dict(id=f"b:{v['id']}", text=t, lang=lang, sha=sha(v[L["txt"]][v.get(L["lead"], 0):]), kind="b", kap=kap))
        chars = sum(len(r["text"]) for r in rows)
        out.append(dict(n=i + 1, kap=kap, title=title, file=f"{i + 1:02d}_{kap}.jsonl", items=len(rows), chars=chars,
                        h=round(chars / CPS / 3600, 2), gpu_h=round(chars / CPS / 3600 * RTF, 2), rows=rows))
    return out


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-w", "--write", action="store_true", help="write th job files + index.json")
    ap.add_argument("-n", "--dry-run", action="store_true", help="print th table, write nothing")
    ap.add_argument("-o", "--out", type=pathlib.Path, help="target dir (dflt: data/book_jobs/<lang>)")
    ap.add_argument("-l", "--lang", choices=sorted(LANGS), default="de", help="book lang (dflt de · en = v1.1 EN pack)")
    ap.add_argument("-s", "--show", metavar="ID", help="w -n: print 1 verse raw ⬄ read-aloud")
    ap.add_argument("-V", "--version", action="version", version=VERSION)
    argv = sys.argv[1:] if argv is None else argv
    if not argv:
        ap.print_help(); return 0
    a = ap.parse_args(argv)
    if a.write == a.dry_run:
        ap.error("pick 1: -w (write) o -n (dry run)")
    a.out = a.out or ROOT / "data/book_jobs" / a.lang
    L = LANGS[a.lang]
    hits = {}
    chs = build(hits, a.lang)
    if a.show:
        raw = next(v[L["txt"]] for v in json.loads((CONTENT / "verses.json").read_text(encoding="utf-8")) if v["id"] == a.show)
        print(f"raw:  {raw}\n\nread: {L['aloud'](raw)}"); return 0
    if a.write:
        a.out.mkdir(parents=True, exist_ok=True)
        for c in chs:
            (a.out / c["file"]).write_text("".join(json.dumps({k: r[k] for k in ("id", "text", "lang", "sha", "kind")},
                                           ensure_ascii=False) + "\n" for r in c["rows"]), encoding="utf-8")
        idx = dict(v=1, lang=a.lang, voice="scholar-lite", engine="voxr", cps=CPS, rtf=RTF,
                   chapters=[{k: c[k] for k in ("n", "kap", "title", "file", "items", "chars", "h", "gpu_h")} for c in chs])
        (a.out / "index.json").write_text(json.dumps(idx, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"{'n':>2} {'kap':4} {'items':>5} {'chars':>7} {'h':>5} {'GPU h':>5}  title")
    for c in chs:
        print(f"{c['n']:2} {c['kap']:4} {c['items']:5} {c['chars']:7} {c['h']:5.2f} {c['gpu_h']:5.2f}  {c['title'][:48]}")
    T = lambda k: sum(c[k] for c in chs)
    print(f"   sum  {T('items'):5} {T('chars'):7} {T('h'):5.1f} {T('gpu_h'):5.1f}")
    print("lexicon hits: " + " · ".join(f"{k} {v}" for k, v in hits.items()))
    print(("✔️ wrote " + str(a.out)) if a.write else "· dry run, nothing written")
    return 0


if __name__ == "__main__":
    sys.exit(main())
