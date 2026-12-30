#!/usr/bin/env python3
"""andacht — 1 short tongue-in-cheek "devotional" per plan day, DE + EN ➡ data/andachten.jsonl (resumable)

y: each plan day in th app ends w a short Andacht ➡ written ahead by a local LLM, not at runtime
reads data/plans.json (fr build.py) · skips th 1-year plan (too many days, pure reading)
a cached Andacht is reused only while th day's verse ids stay th same ➡ re-run build.py aftwards

usage: andacht.py [-m MODEL] [-p|--plans 30tage vampir] [-r|--redo] [-u|--url URL]
examples (ollama on tow = GPU):
  bin/andacht.py                         # fill missing Andachten 4 all plans ➡ then bin/build.py
  bin/andacht.py --plans vampir --redo   # regenerate 1 plan's Andachten (hand ones i andachten_hand.jsonl still win)
"""
import argparse, json, pathlib, sys, time, urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "bin"))
import jsonl  # noqa: E402  (sibling module: a cut run costs ≤ 1 line)
OUT = ROOT / "data" / "andachten.jsonl"
SKIP = {"jahr"}

SCHEMA = {"type": "object", "required": ["de", "en"],
          "properties": {"de": {"type": "string"}, "en": {"type": "string"}}}

PROMPT = """You write the daily "Andacht" (devotional) for a playful app that presents Karl Marx' "Das Kapital" like a Bible app.
Reading plan: "{plan}" — day {day} of {ndays}.

Today's reading (German original, Kapital {ids}):
{de}

Write a short devotional, 60-100 words, in German (de) and the same in English (en):
- 1 sentence of context: what Marx is getting at here, in plain words.
- connect it to modern everyday life (jobs, overtime, rent, delivery apps, streaming, smartphones, gig work, AI).
- wink: parody the tone of a gentle Bible-app devotional ("Heute lädt uns Marx ein …"), but materialist — dry, a bit cheeky, at least one small joke; no pathos, no party jargon, not preachy.
- end with one short reflection question, just the question itself (no "Du:" / "You:" label).
- do not invent quotes; do not cite verse numbers.
Example of the tone (different topic): "Heute lädt uns Marx ein, die Ware mal genau anzuschauen. Ein Tisch, sagt er, ist ein ganz gewöhnliches Ding — bis er zur Ware wird und anfängt, Grillen zu entwickeln. Kennst du das? Dein Sneaker-Drop um 9:00 hat mehr Sozialleben als du. Was würde dein Warenkorb über dich erzählen, wenn er reden könnte?" """

def ask(model, prompt, url):
    body = {"model": model, "prompt": prompt, "format": SCHEMA, "stream": False,
            "options": {"temperature": 0.7, "num_ctx": 8192}}
    req = urllib.request.Request(url, data=json.dumps(body).encode(), headers={"Content-Type": "application/json"})
    return json.loads(json.load(urllib.request.urlopen(req, timeout=600))["response"])

def kept(rows, plans, redo):
    """th rows a run starts from · --redo drops only th chosen plans' rows (no --plans = evy plan's), th rest stays
    review_1225: `--plans vampir --redo` opened th file w "w" ➡ evy OTHER plan's Andachten were gone b4 th 1st new one"""
    if not redo:
        return rows
    return [x for x in rows if plans and x["plan"] not in plans]


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-m", "--model", default="qwen3:30b-a3b-instruct-2507-q4_K_M")
    ap.add_argument("-p", "--plans", nargs="*")
    ap.add_argument("-r", "--redo", action="store_true")
    ap.add_argument("-u", "--url", default="http://localhost:11434/api/generate")
    a = ap.parse_args()
    verses = {json.loads(l)["id"]: json.loads(l) for l in open(ROOT / "data" / "verses.jsonl", encoding="utf-8")}
    plans = json.load(open(ROOT / "data" / "plans.json", encoding="utf-8"))
    for d in (d for p in plans for d in p["days"]):
        d["v"] = d.get("core", d["v"])      # start plan: th picked ¶, not th fill (bin/build.py fill)
    rows = kept(jsonl.rows(OUT), a.plans, a.redo)
    done = {(x["plan"], x["day"]): x for x in rows}
    todo = [(p, i, d) for p in plans if p["id"] not in SKIP and (not a.plans or p["id"] in a.plans)
            for i, d in enumerate(p["days"]) if done.get((p["id"], i), {}).get("v") != d["v"]]
    print(f"{len(todo)} Andachten to write", file=sys.stderr)
    if a.redo:   # th kept rows 1st, as 1 swap (a crash here leaves th old file, not half o it) ➡ then append like any run
        jsonl.swap({OUT: jsonl.lines(rows)})
    with jsonl.append(OUT) as out:
        for n, (p, i, d) in enumerate(todo, 1):
            t = time.time()
            de = "\n\n".join(verses[v]["de"] for v in d["v"])[:5000]
            r = ask(a.model, PROMPT.format(plan=p["tde"], day=i + 1, ndays=len(p["days"]), ids=", ".join(d["v"]), de=de), a.url)
            out.write(json.dumps({"plan": p["id"], "day": i, "v": d["v"], "de": r["de"].strip(), "en": r["en"].strip(),
                                  "model": a.model}, ensure_ascii=False) + "\n"); out.flush()
            print(f"[{n}/{len(todo)}] {p['id']} d{i+1} · {time.time()-t:.1f}s · {r['de'][:80]}", file=sys.stderr)

if __name__ == "__main__":
    main()
