#!/usr/bin/env python3
"""translate — app content + UI strings ➡ it/es/pt/zh/ar (local LLM, resumable) ➡ assets/content/i18n_<lang>.json

what gets translated (fr th built assets, so run AFT build.py):
  q     quotes (Vers des Tages, Marxoskop, Mein Kapital)  · fr DE original, EN as reference
  p     th plain sentence under a quote (data/plain_hand.jsonl, D-139)
  a     Andachten (plan days)                             · keep th wink
  x     "Und heute?" bridges (plan days w xd/xe, eg Ludditen: Marx ⬄ KI) · key = "plan:dayIdx" like a
  plan  plan title + description
  chap  chapter + Abschnitt titles
  ui    UI strings: evy T("de", "en") / tr("de", "en") pair i th Kotlin source (key = EN string)
NOT translated: full verse text + footnotes (app falls back 2 EN) — 1.3 M chars/lang, maybe later

cache: data/i18n/<lang>.jsonl · entry reused while its source txt is unchanged

device: ≤ SMALL (5) new UI strings per lang ➡ CPU auto (same M, ~1 min load + ~15 s/lang, no GPU line) · else GPU = 2m q
  (#444: 2 strings waited 1 h behind voice on th GPU line)

usage: translate.py [--langs it es] [--only q a plan chap ui] [--export-only] [-m MODEL] [-c | -g]
examples:
  bin/translate.py --only ui           # new tr() strings ➡ 11 langs · ≤ 5/lang = CPU now · more ➡ wrap i `2m q` (GPU)
  bin/translate.py --only ui -g        # force GPU even 4 a few strings (inside `2m q`)
  bin/translate.py --export-only       # no LLM: cache + data/i18n/hand_fix.json + hand_ui.json ➡ assets i18n_*.json (aftr a hand fix)
hand-written UI strings (a few new tr() ➡ no model run): data/i18n/hand_ui.json {lang: {EN: translation}} · `=` {new EN: old EN} ➡ --export-only
  bin/translate.py --langs ar --only q # 1 lang, quotes only
"""
import argparse, json, pathlib, re, sys, time, urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "bin"))
import jsonl  # noqa: E402  (sibling module: a cut run costs ≤ 1 line)
from check_langs import placeholders  # noqa: E402  (which arg goes where: 1 rule 4 th check + th repair)
from translate_full import editor_words  # noqa: E402
from ktstr import unescape  # noqa: E402  (sibling module: th 1 Kotlin-string decoder)
ASSETS = ROOT / "android" / "app" / "src" / "main" / "assets" / "content"
SRC = ROOT / "android" / "app" / "src" / "main" / "java"
CACHE = ROOT / "data" / "i18n"

LANGS = {
    "it": "Italian",
    "es": "Spanish (neutral, understandable in Spain and Latin America)",
    "pt": "Brazilian Portuguese",
    "zh": "Simplified Chinese (Mandarin, mainland usage)",
    "ar": "Modern Standard Arabic",
    # @1106: + the big ones (≈ top 12 by speakers together w EN/ZH/ES/AR/PT/DE)
    "fr": "French",
    "ru": "Russian",
    "hi": "Hindi (Devanagari script)",
    "bn": "Bengali (Bangla script)",
    "ur": "Urdu (Perso-Arabic script)",
    "id": "Indonesian",
}

STYLE = {
    "q": "These are quotations from Karl Marx, 'Das Kapital' vol. 1 (19th-century prose). Translate faithfully from the "
         "German original (English given only as reference). Keep it a dignified, quotable Marx sentence — no modernising, "
         "no explanations, no added quotation marks. Keep footnote markers (a number in square brackets) if present, never add new ones.",
    "p": "Each item says in plain words what a quotation from Marx' Kapital means, for a reader who never read Marx and left "
         "school early. Keep it exactly that plain: everyday words, short sentences, no jargon, no pathos, nothing added.",
    "a": "These are short tongue-in-cheek 'devotionals' from a playful app that presents Marx' Kapital like a Bible app. "
         "Keep the tone exactly as given: a plain one stays plain (everyday words, short sentences, numbers unchanged), a cheeky one "
         "keeps its dry wink. Add nothing; keep the closing question. Adapt jokes so they work for native readers; keep the length.",
    "x": "These are short 'And today?' notes from a playful Marx-as-Bible app: each links a passage of Marx' Kapital to "
         "today (AI, automation, platform work). Plain, punchy modern prose, a dry wink, no pathos. Keep names and "
         "references (Aristotle, Hephaestus, Luddites …) in their established form in the target language; keep the length.",
    "plan": "These are reading-plan titles and descriptions from a playful Marx-as-Bible app. Keep puns and the wink; "
            "titles stay short.",
    "chap": "These are chapter titles of Marx' 'Das Kapital' vol. 1. Use the established title in the target language if one exists.",
    "sec": "These are section headings inside chapters of Marx' 'Das Kapital' vol. 1 (keep the leading number). "
           "Use the established wording in the target language if one exists.",
    "ui": "These are UI strings of a playful Android app that presents Marx' Kapital like a Bible app (with a wink: Marxist "
          "jokes, Bible-app parody, honest about its own Hooked/habit tricks). Translate from the English, the German is "
          "the original for reference. Keep emojis, keep placeholders like %d %s %02d exactly, keep it short for buttons. "
          "Keep the humour; adapt puns so they work natively.",
}

# ── sources ──────────────────────────────────────────────────────────────────

def src_items(only):
    """yield (kind, key, de, en)"""
    load = lambda n: json.load(open(ASSETS / n, encoding="utf-8"))
    if "q" in only:
        for v in load("verses.json"):
            if v.get("qd"):
                yield "q", v["id"], v["qd"], v.get("qe", "")
    if "p" in only:
        for v in load("verses.json"):
            if v.get("pd"):
                yield "p", v["id"], v["pd"], v["pe"]
    if {"a", "x", "plan"} & set(only):
        for p in load("plans.json"):
            if "plan" in only:
                yield "plan", p["id"] + ":t", p["tde"], p["ten"]
                yield "plan", p["id"] + ":d", p["dde"], p["den"]
            for i, d in enumerate(p["days"]):
                if "a" in only and d.get("ad"):
                    yield "a", f"{p['id']}:{i}", d["ad"], d.get("ae", "")
                if "x" in only and d.get("xd"):
                    yield "x", f"{p['id']}:{i}", d["xd"], d.get("xe", "")
    if "chap" in only:
        for c in load("chapters.json"):
            yield "chap", c["kap"], c["de"], c["en"]
    if "sec" in only:   # qa_1120 zh/ar shots: section heads stayed English · key = DE heading (always set)
        seen = set()
        for v in load("verses.json"):
            if v.get("st") and v["st"] not in seen:
                seen.add(v["st"]); yield "sec", v["st"], v["st"], v.get("ste") or v["st"]
    if "ui" in only:
        yield from ui_strings()

PAIR = re.compile(r'\b(?:T|tr)\(\s*"((?:[^"\\]|\\.)*)"\s*,\s*"((?:[^"\\]|\\.)*)"\s*,?\s*\)', re.S)
COMMENT = re.compile(r'^\s*(//|\*|/\*\*).*$', re.M)

def ui_strings():
    seen = set()
    for f in sorted(SRC.rglob("*.kt")):
        for m in PAIR.finditer(COMMENT.sub("", f.read_text(encoding="utf-8"))):
            de, en = (unescape(s) for s in m.groups())
            if "$" in en:
                print(f"⚠️  {f.name}: string template i T()/tr() can't be looked up ➡ use %d: {en[:60]}", file=sys.stderr)
                continue
            if en not in seen:
                seen.add(en)
                yield "ui", en, de, en

# ── LLM ──────────────────────────────────────────────────────────────────────

SMALL = 5   # new strings per lang ≤ this ➡ CPU (GPU line = rule fr ops gpu_sched D-057, 1 h queue 4 2 strings = waste)


def pick_cpu(todo_per_lang, force_cpu=False, force_gpu=False):
    """CPU iff forced, o (not forced GPU and) evy lang's todo ≤ SMALL and th run hs any work at all"""
    if force_cpu or force_gpu:
        return force_cpu
    return 0 < max(todo_per_lang, default=0) <= SMALL


CPU = False   # main() sets it · ask() then runs ollama wo GPU layers + unloads soon (22 GB RAM 4 th 30b on CPU)


def ask(model, url, kind, lang, batch):
    """batch: {key: (de, en)} ➡ {key: translation}"""
    keys = list(batch)
    ids = {f"k{i}": k for i, k in enumerate(keys)}  # short ids: keys can be long UI strings
    items = {f"k{i}": {"de": batch[k][0], "en": batch[k][1]} for i, k in enumerate(keys)}
    schema = {"type": "object", "required": list(ids), "properties": {i: {"type": "string"} for i in ids}}
    prompt = (f"{STYLE[kind]}\n\nTranslate each item into {LANGS[lang]}. Return a JSON object mapping each id to its "
              f"translation only.\n\n{json.dumps(items, ensure_ascii=False, indent=1)}")
    body = {"model": model, "prompt": prompt, "format": schema, "stream": False,
            "options": {"temperature": 0.3, "num_ctx": 16384}}
    if CPU:
        body["options"]["num_gpu"] = 0
        body["keep_alive"] = "1m"   # held betw langs, freed soon aftr
    req = urllib.request.Request(url, data=json.dumps(body).encode(), headers={"Content-Type": "application/json"})
    out = json.loads(json.load(urllib.request.urlopen(req, timeout=900))["response"])
    return {ids[i]: out[i].strip() for i in ids if out.get(i, "").strip()}

def batches(items, max_chars=3500, max_n=20):
    b, n = {}, 0
    for k, de, en in items:
        if b and (n + len(de) + len(en) > max_chars or len(b) >= max_n):
            yield b; b, n = {}, 0
        b[k] = (de, en); n += len(de) + len(en)
    if b:
        yield b

# ── main ─────────────────────────────────────────────────────────────────────

PH = re.compile(r"%(?:\d+\$)?[-0]?\d*[sdf]")
ARABIC_PCT = re.compile(r"٪(?=(?:\d+\$)?[-0]?\d*[sdf])")


def fix_ph(en, t):
    """%s/%d kept exactly? ar/ur models write th Arabic percent sign (٪s) ➡ normalized · still off = None (re-ask)
    oth word order ("%d days to %s" ➡ zh "%s … %d") = crash on th fon (#761) ➡ numbered: "%2$s … %1$d" """
    t = ARABIC_PCT.sub("%", t)
    if placeholders(en) == placeholders(t):      # (2 × %d swapped can't be seen fr here ➡ hand_ui.json, numbered)
        return t
    a, b = PH.findall(en), PH.findall(t)
    if sorted(a) != sorted(b) or len(set(a)) < len(a):
        return None
    return PH.sub(lambda m: f"%{a.index(m[0]) + 1}${m[0][1:]}", t)


def load_cache(lang):
    """cached translations · one w broken placeholders is dropped here ➡ th run re-asks it (qa_1120 ar/ur ٪s)"""
    c = {}
    for x in jsonl.rows(CACHE / f"{lang}.jsonl"):
        en = x["src"].split("\x00")[-1] if "src" in x else x["k"]
        t = fix_ph(en, x["t"])
        if t is None:
            c.pop((x["kind"], x["k"]), None)
            continue
        c[(x["kind"], x["k"])] = x | {"t": t}
    return c | hand_ui(lang, c)


def hand_ui(lang, cache, hand=None):
    """data/i18n/hand_ui.json = UI strings translated by hand (#679) · key = th EN string · they win over th LLM cache + r nvr
    re-asked ("hand") · `=` {new EN: old EN} = EN reworded, meaning th same ➡ evy lang keeps th old key's translation
    a row w broken %s / %d o a `=` whose old key isn't cached = left out (➡ check_langs says "untranslated")"""
    if hand is None:
        f = CACHE / "hand_ui.json"
        hand = json.loads(f.read_text(encoding="utf-8")) if f.exists() else {}
    rows = {new: cache[("ui", old)]["t"] for new, old in hand.get("=", {}).items() if ("ui", old) in cache}
    rows |= hand.get(lang, {})
    return {("ui", en): {"kind": "ui", "k": en, "t": t, "hand": True}
            for en, t0 in rows.items() if (t := fix_ph(en, t0)) is not None}

# th model sometimes says its last question twice ("…? …?" o "…?\n\n…?") ➡ keep 1 (#246: 30tage d2 · wertform d4)
DUP_TAIL = re.compile(r"(?s)(\S.{15,}?[?.!؟।۔？。！])(\s*\1)+\s*$")

def hand_fix(lang, t, fixes=None):
    """data/i18n/hand_fix.json (lang + '*') substring fixes + dup-tail cut · junk a guard (check_langs) flagged"""
    if fixes is None:
        f = CACHE / "hand_fix.json"
        fixes = json.loads(f.read_text(encoding="utf-8")) if f.exists() else {}
    for old, new in fixes.get("*", []) + fixes.get(lang, []):
        t = t.replace(old, new)
    return DUP_TAIL.sub(r"\1", t.rstrip()) if DUP_TAIL.search(t.rstrip()) else t

def export(lang, cache):
    out = {"q": {}, "p": {}, "a": {}, "x": {}, "plan": {}, "chap": {}, "sec": {}, "ui": {}}
    f = CACHE / "hand_fix.json"
    fixes = json.loads(f.read_text(encoding="utf-8")) if f.exists() else {}
    # by hand, win over th model's: plain words (D-139, {lang: {verse id: txt}}) · intros (D-140, {lang: {"plan:day": txt}} + `_fix` = substrings)
    hp, hi = (json.loads(f.read_text(encoding="utf-8")) if (f := CACHE / n).exists() else {} for n in ("hand_plain.json", "hand_intro.json"))
    by_hand = {("p", k): t for k, t in hp.get(lang, {}).items()} | {("a", k): t for k, t in hi.get(lang, {}).items()}
    intro_fix = {lang: hi.get("_fix", {}).get(lang, [])}
    live = {en for _, en, _, _ in ui_strings()}   # #568: ui = only strings still i th source (cache keeps old ones 4 reuse, assets don't ship them)
    for (kind, k), x in cache.items():
        if kind == "ui" and k not in live:
            continue
        t = hand_fix(lang, x["t"], intro_fix) if kind == "a" else x["t"]
        out[kind][k] = by_hand.get((kind, k)) or editor_words(lang, hand_fix(lang, t, fixes))
    plans = {}
    for k, t in out["plan"].items():
        pid, part = k.rsplit(":", 1)
        plans.setdefault(pid, ["", ""])[0 if part == "t" else 1] = t
    out["plan"] = plans
    f = ASSETS / f"i18n_{lang}.json"
    f.write_text(json.dumps(out, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"✔️ {f.name} {f.stat().st_size // 1024}k · " + " · ".join(f"{k} {len(v)}" for k, v in out.items()), file=sys.stderr)

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--langs", nargs="*", default=list(LANGS))
    ap.add_argument("--only", nargs="*", default=["ui", "chap", "sec", "plan", "x", "p", "a", "q"])
    ap.add_argument("--export-only", action="store_true")
    ap.add_argument("-m", "--model", default="qwen3:30b-a3b-instruct-2507-q4_K_M")
    ap.add_argument("--url", default="http://localhost:11434/api/generate")
    dev = ap.add_mutually_exclusive_group()
    dev.add_argument("-c", "--cpu", action="store_true", help=f"force CPU (dflt: auto, ≤ {SMALL} new strings/lang)")
    dev.add_argument("-g", "--gpu", action="store_true", help="force GPU (run it inside `2m q`)")
    a = ap.parse_args()
    CACHE.mkdir(parents=True, exist_ok=True)
    items = list(src_items(set(a.only)))

    def todo_of(kind, cache):
        return [(k, de, en) for kd, k, de, en in items if kd == kind
                and not cache.get((kind, k), {}).get("hand")   # hand_ui.json: nvr re-asked
                and not (kd == "a" and k.startswith("30tage:") and (kd, k) in cache)   # D-140: hand_intro.json's fixes sit on th cached answer
                and cache.get((kind, k), {}).get("src") != de + "\x00" + en]

    global CPU
    if not a.export_only:
        n = [sum(len(todo_of(kind, c)) for kind in a.only) for c in map(load_cache, a.langs)]
        CPU = pick_cpu(n, a.cpu, a.gpu)
        print(f"── {sum(n)} new (max {max(n, default=0)}/lang) ➡ {'CPU' if CPU else 'GPU'}", file=sys.stderr)
    for lang in a.langs:
        cache = load_cache(lang)
        if not a.export_only:
            for kind in a.only:  # cheap kinds 1st ➡ a half-done run is already useful
                todo = todo_of(kind, cache)
                if not todo:
                    continue
                print(f"── {lang} {kind}: {len(todo)} to translate", file=sys.stderr)
                with jsonl.append(CACHE / f"{lang}.jsonl") as fo:
                    for n, b in enumerate(batches(todo), 1):
                        t = time.time()
                        try:
                            r = ask(a.model, a.url, kind, lang, b)
                        except Exception as e:  # 1 bad batch shouldn't kill an hour-long run ➡ retry 1 by 1
                            print(f"  ⚠️ batch {n}: {e} ➡ 1 by 1", file=sys.stderr)
                            r = {}
                            for k in b:
                                try:
                                    r |= ask(a.model, a.url, kind, lang, {k: b[k]})
                                except Exception as e1:
                                    print(f"  ❌ {k}: {e1}", file=sys.stderr)
                        for k, tr in list(r.items()):
                            fixed = fix_ph(b[k][1], tr)
                            if fixed is None:   # 1 more try alone, then leave it out (EN fallback · check_langs says so)
                                try:
                                    fixed = fix_ph(b[k][1], ask(a.model, a.url, kind, lang, {k: b[k]}).get(k, ""))
                                except Exception:
                                    fixed = None
                            if fixed is None:
                                print(f"  ❌ {k[:50]!r}: %s/%d lost twice ➡ skipped", file=sys.stderr)
                                continue
                            tr = fixed
                            x = {"kind": kind, "k": k, "src": b[k][0] + "\x00" + b[k][1], "t": tr}
                            cache[(kind, k)] = x
                            fo.write(json.dumps(x, ensure_ascii=False) + "\n")
                        fo.flush()
                        print(f"  [{lang} {kind} {n}] {len(r)}/{len(b)} · {time.time() - t:.1f}s · "
                              f"{next(iter(r.values()), '')[:60]}", file=sys.stderr)
        export(lang, cache)

if __name__ == "__main__":
    main()
