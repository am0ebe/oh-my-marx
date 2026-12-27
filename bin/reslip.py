#!/usr/bin/env python3
"""reslip — asks th local model again 4 evy txt bin/slips.py flags, takes an answer only when it's clean, writes it i th caches.

y: th 1st translation run let ~1 i 70 texts out half i anoth language (#769) · asking th same way again gives th same slip
how, cheapest 1st:
  1 no model: JSON wrapper off · Cyrillic word w a Latin look-alike letter i it
  2 th model again, 1 txt at a ti, warmer each try · th English is left out wh it tells more than th German (= source o th "long" slips)
  3 th 2nd model (--second), same rules
  an answer counts only wh slips.py finds nothing, length + footnote marks fit · else th old txt stays + is listed ➡ hand
hand-written book txts: data/i18n_full/hand.json {lang: {"v 1,2": [[old, new], …]}} = replacements i th cached txt (--hand)

usage: reslip.py [LANG…] [-n | --dry] [--hand] [--tries N]
examples:
  bin/reslip.py -n                                    # wh wd be asked, no model
  mtool q add --need 20 --tool omm-reslip --ollama -- python3 bin/reslip.py     # i th GPU line, all langs, ~1 h
  bin/reslip.py --hand                                # only hand.json ➡ caches ➡ assets
"""
import argparse
import json
import pathlib
import re
import sys
import time
import urllib.request

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import slips  # noqa: E402
import translate as T  # noqa: E402
import translate_full as F  # noqa: E402

ROOT = F.ROOT
URL = "http://localhost:11434/api/generate"
LOOKS = dict(zip("aceopxyABCEHKMOPTXóü", "асеорхуАВСЕНКМОРТХоу"))
CYR = re.compile(r"[A-Za-zÀ-ɏЀ-ӿ]*[Ѐ-ӿ][A-Za-zÀ-ɏЀ-ӿ]*")
RULES = ("Write EVERY word in {lang}. Never leave a German or English sentence standing, never put letters of another "
         "script into a word, never glue Latin letters to a {lang} word: if you do not know a term, describe it in {lang} "
         "or transliterate it completely. Only book titles, personal names and short quotations that Marx himself gives in "
         "a foreign language may stay in Latin letters, as separate words. Translate only the text given, nothing that might "
         "come after it. Return the plain translation in the field \"t\".")


def unwrap(t):
    """'{"it":"…"}' ➡ … (th model put its own JSON i th JSON) · not wrapped = as is"""
    m = re.match(r'\s*\{\s*"[a-z]{2}\d?"\s*:\s*"(.*)', t, re.S)
    if m and '","' not in m[1] and '", "' not in m[1]:
        t = re.sub(r'"?\s*\}?\s*$', "", m[1]).strip()
    return t.replace("\\n", "\n").replace("\\", "")      # th book hs no backslash o its own


def lookalike(t):
    """"Париcсо" w a Latin c ➡ all Cyrillic · only words th r clean aftr it"""
    def one(m):
        w = "".join(LOOKS.get(c, c) for c in m[0])
        return w if not re.search(r"[A-Za-zÀ-ɏ]", w) else m[0]
    return CYR.sub(one, t)


def cheap(lang, t):
    t = unwrap(t)
    return lookalike(t) if lang == "ru" else t


def fits(lang, kind, t, de, en):
    if bad := slips.slips(lang, F.editor_words(lang, t), de, en):      # as th export will ship it
        return "slip: " + bad[0][:70]
    lo, hi = F.RATIO[lang]
    r = len(t) / max(len(de), 1)
    if len(de) > 80 and not lo * .8 <= r <= hi:
        return f"length {r:.2f}"
    if set(F.MARK.findall(t)) - set(F.MARK.findall(de)):
        return "invented footnote mark"
    return None


def ask(model, lang, kind, de, en, temp):
    full = kind in ("v", "fn")
    langs = F.LANGS if full else T.LANGS
    style = F.STYLE.format(lang=langs[lang], glossary="\n".join(f"  {d} = {t}" for d, t in zip(F.TERMS_DE, F.TERMS[lang]))) \
        if full else T.STYLE[kind]
    if not en or len(en) > 1.6 * len(de) + 40:
        en = ""
    item = {"de": F.requote(de)} | ({"en": F.requote(en)} if en else {})
    prompt = f"{style}\n\n{RULES.format(lang=langs[lang].split(' (')[0])}\n\n{json.dumps(item, ensure_ascii=False, indent=1)}"
    cap = int(len(de) * F.RATIO[lang][1] * 1.5) + 320
    body = {"model": model, "prompt": prompt, "stream": False, "keep_alive": "5m",
            "format": {"type": "object", "required": ["t"], "properties": {"t": {"type": "string"}}},
            "options": {"temperature": temp, "num_ctx": 16384, "num_predict": cap}}
    req = urllib.request.Request(URL, data=json.dumps(body).encode(), headers={"Content-Type": "application/json"})
    try:
        return json.loads(json.load(urllib.request.urlopen(req, timeout=600))["response"])["t"].strip()
    except (OSError, ValueError, KeyError) as e:
        print(f"    ⚠️ {type(e).__name__}", flush=True)
        return ""


def raw(lang, kind, k, caches):
    """cached txt b4 export's own repairs · None = nvr translated (th "[161]" rows)"""
    x = caches[lang][kind in ("v", "fn")].get((kind, k))
    return x["t"] if x else None


def store(lang, kind, k, t, de, en, dry):
    if dry:
        return
    if kind in ("v", "fn"):
        x, f = {"kind": kind, "k": k, "src": F.sha(F.source()[kind, k][0]), "t": t}, F.OUT / f"{lang}.jsonl"
        if w := F.check(lang, de, t):
            x["warn"] = w
    else:
        x, f = {"kind": kind, "k": k, "src": de + "\x00" + en, "t": t}, T.CACHE / f"{lang}.jsonl"
    with open(f, "a", encoding="utf-8") as o:
        o.write(json.dumps(x, ensure_ascii=False) + "\n")


def hand(langs, dry):
    f = F.OUT / "hand.json"
    todo = json.loads(f.read_text(encoding="utf-8")) if f.exists() else {}
    src = F.source()
    for lang in langs:
        cache = F.load(lang)
        for key, swaps in todo.get(lang, {}).items():
            kind, k = key.split(" ", 1)
            t = old = cache[kind, k]["t"]
            for a, b in swaps:
                t = t.replace(a, b) if a else b                 # "" = th whole txt
            if t != old:
                store(lang, kind, k, t, *src[kind, k], dry)
                print(f"✍️ {lang} {key}")


def gloss(langs, model):
    """⟨German⟩ glosses still standing ➡ asked 12 at a ti w wh stands b4 them ➡ data/i18n_full/gloss.json (kept = nvr asked again)"""
    f = F.OUT / "gloss.json"
    table = json.loads(f.read_text(encoding="utf-8")) if f.exists() else {}
    src = slips.sources(ROOT)
    for lang in langs:
        todo = {}
        for _, kind, k, _, bad in slips.scan(ROOT, src, [lang]):
            de = src[kind, k][0]
            for b in bad:
                if b.startswith("gloss: "):
                    for m in slips.GLOSS.finditer(de):
                        if slips.gloss_key(m[1]) in b[7:].split(" | "):
                            todo[slips.gloss_key(m[1])] = {"text": m[1], "stands_behind": de[max(0, m.start() - 90):m.start()].strip()}
        have = table.setdefault(lang, {})
        keys = [k for k in todo if k not in have]
        name = F.LANGS[lang].split(" (")[0]
        for temp in (.1, .4, .7):
            left = [k for k in keys if k not in have]
            for i in range(0, len(left), 12):
                part = left[i:i + 12]
                ids = [f"g{n}" for n in range(len(part))]
                prompt = (f"In Marx's 'Das Kapital' the editors put a short German translation in brackets behind foreign words. "
                          f"Translate each \"text\" into {name}, in the sense it has there (\"stands_behind\" = what comes before it, "
                          f"only for context). Every word in {name}, same length, no notes, no brackets, no German left.\n\n"
                          + json.dumps({n: todo[k] for n, k in zip(ids, part)}, ensure_ascii=False, indent=1))
                body = {"model": model, "prompt": prompt, "stream": False, "keep_alive": "2m",
                        "format": {"type": "object", "required": ids, "properties": {n: {"type": "string"} for n in ids}},
                        "options": {"temperature": temp, "num_ctx": 8192, "num_predict": 2500}}
                req = urllib.request.Request(URL, data=json.dumps(body).encode(), headers={"Content-Type": "application/json"})
                try:
                    out = json.loads(json.load(urllib.request.urlopen(req, timeout=300))["response"])
                except (OSError, ValueError, KeyError) as e:
                    print(f"  ⚠️ {type(e).__name__}", flush=True)
                    continue
                for n, k in zip(ids, part):
                    t = out.get(n, "").strip(" ⟨⟩<>\n").strip('"„“”«»')
                    if t and slips.gloss_key(t) != k and len(t) < 3 * len(k) + 25 and not slips.slips(lang, t, "x" * 99, todo[k]["stands_behind"]):
                        have[k] = t
        print(f"{lang}: {len(keys)} glosses asked · left: {[k for k in keys if k not in have]}", flush=True)
        f.write_text(json.dumps(table, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("langs", nargs="*", help="dflt: all 11")
    ap.add_argument("-n", "--dry", action="store_true", help="list, ask + write nothing")
    ap.add_argument("-H", "--hand", action="store_true", help="only data/i18n_full/hand.json")
    ap.add_argument("-g", "--gloss", action="store_true", help="only th ⟨German⟩ glosses ➡ data/i18n_full/gloss.json (GPU line)")
    ap.add_argument("-t", "--tries", type=int, default=3, help="asks per model")
    ap.add_argument("-m", "--model", default="qwen3:30b-a3b-instruct-2507-q4_K_M")
    ap.add_argument("-s", "--second", default="gemma3:27b", help="asked wh th 1st model can't")
    a = ap.parse_args()
    langs = a.langs or list(slips.LANGS)
    if a.gloss:
        gloss(langs, a.model)
        F.gloss_table.cache_clear()
    elif a.hand:
        hand(langs, a.dry)
    else:
        src = {(kd, k): (de, en) for kd, k, de, en in T.src_items({"q", "a", "x", "chap", "sec", "ui"})}
        book = F.source()
        caches = {x: (T.load_cache(x), F.load(x)) for x in langs}
        rows = []
        for lang, kind, k, _, bad in slips.scan(ROOT, langs=langs):
            de, en = book.get((kind, k)) or src.get((kind, k)) or ("", "")
            if de and not F.MARK.fullmatch(de.strip()) and kind != "plan":       # "[161]" ➡ export does it
                rows.append((lang, kind, k, de, en, bad))
        print(f"── {len(rows)} txts", flush=True)
        left, t0 = [], time.time()
        for model in (a.model, a.second):        # all o 1 model 1st ➡ 1 swap o th GPU's memory
            again = []
            for n, (lang, kind, k, de, en, bad) in enumerate(rows, 1):
                got = why = None
                if model == a.model and (old := raw(lang, kind, k, caches)):
                    t = cheap(lang, old)
                    why = fits(lang, kind, t, de, en)
                    got = t if t != old and why is None else None
                for i in range(0 if got or a.dry else a.tries):
                    t = cheap(lang, ask(model, lang, kind, de, en, .2 + .3 * i))
                    why = fits(lang, kind, t, de, en) if t else "no answer"
                    if t and why is None and (kind != "ui" or T.fix_ph(en, t)):
                        got = t
                        break
                if got:
                    store(lang, kind, k, got, de, en, a.dry)
                else:
                    again.append((lang, kind, k, de, en, bad))
                print(f"[{n}/{len(rows)} {time.time() - t0:.0f}s] {'✔️' if got else '❌'} {lang} {kind} {k[:30]} · "
                      f"{(got or f'{why}')[:80]!r}", flush=True)
            rows = left = again
            if a.dry or not rows:
                break
        for lang, kind, k, *_, bad in left:
            print(f"✍️ hand: {lang} {kind} {k[:40]} · {' · '.join(b[:80] for b in bad[:4])}")
    if not a.dry:
        for lang in langs:
            T.export(lang, T.load_cache(lang))
        F.export(langs)


if __name__ == "__main__":
    main()
