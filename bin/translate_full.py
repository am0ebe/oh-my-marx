#!/usr/bin/env python3
"""translate_full — the FULL Kapital text (paragraphs + Marx's footnotes) ➡ it/es/pt/zh/ar, own LLM translation.

y: th app's reader had no book text i it/es/pt/zh/ar ➡ those readers fell back 2 EN ➡ own local-LLM translation
Experiment (@1104): can a local model give a readable full text, so IT/ES/PT/ZH/AR readers stop falling back to EN?
Source = the German original (data/verses.jsonl + data/notes.jsonl), Moore/Aveling EN given as a reference only.
A per-language glossary pins the standard Marxist terms (Mehrwert = plusvalore / plusvalía / mais-valor / 剩余价值 …).

Output: data/i18n_full/<lang>.jsonl, one line per item ➡ --export ➡ assets/content/full_<lang>.json (th app's reader, @1106)
  {"kind": "v"|"fn", "k": id, "src": sha1(de)[:10], "t": translation, "warn": "..."?}
Resumable: rerun = skips items whose German source is unchanged. Ctrl-C anytime.

  bin/translate_full.py                               # all 5 langs, book then footnotes per lang (~6-9 h total)
  bin/translate_full.py --langs it es --only v        # just the paragraphs for it + es
  bin/translate_full.py --limit 20 --langs it         # quick test run
  bin/translate_full.py --show 5 --langs it           # 🌅 morning check: 5 random DE | EN | IT side by side
  bin/translate_full.py --stats                       # coverage + warnings per lang
  bin/translate_full.py --bad --langs zh              # list items w a length warning (truncated / bloated)
  bin/translate_full.py --redo-bad                    # retranslate those 1 by 1 (fixes below), keep whichever is better
  bin/translate_full.py --export                      # ➡ android assets full_<lang>.json (aft any change, then build th app)

Length-warning causes (@1106): ⇧ bloated = DE⬄EN misaligned (EN para covers several DE paras) ➡ redo w/o EN ·
⇩ truncated = model ended its JSON string at an ASCII quote i th source ➡ redo w „typographic“ quotes.

Overnight:  nohup bin/translate_full.py > data/i18n_full/run.log 2>&1 &     then  tail -f data/i18n_full/run.log
"""
import argparse, functools, hashlib, json, pathlib, random, re, sys, time, urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "bin"))
import jsonl  # noqa: E402  (sibling module: a cut run costs ≤ 1 line)
from build import leads  # noqa: E402
from slips import GLOSS, gloss_key  # noqa: E402
DATA = ROOT / "data"
OUT = DATA / "i18n_full"

LANGS = {
    "it": "Italian",
    "es": "Spanish (neutral, understandable in Spain and Latin America)",
    "pt": "Brazilian Portuguese",
    "zh": "Simplified Chinese (mainland usage)",
    "ar": "Modern Standard Arabic",
    "fr": "French",
    "ru": "Russian",
    "hi": "Hindi (Devanagari script)",
    "bn": "Bengali (Bangla script)",
    "ur": "Urdu (Perso-Arabic script)",
    "id": "Indonesian",
}

# standard terms of the established Kapital translations · German ➡ target (keep consistent across 2 M chars)
TERMS_DE = ["Ware", "Gebrauchswert", "Tauschwert", "Wertform", "Äquivalentform", "Geld", "Kapital", "Mehrwert",
            "Mehrarbeit", "notwendige Arbeit", "Arbeitskraft", "Arbeitstag", "konstantes / variables Kapital",
            "Rate des Mehrwerts", "Akkumulation", "ursprüngliche Akkumulation", "Produktionsmittel",
            "Fetischcharakter der Ware", "industrielle Reservearmee", "Lohnarbeit", "Zirkulation", "Kooperation",
            "Manufaktur", "große Industrie", "abstrakte Arbeit", "gesellschaftlich notwendige Arbeitszeit",
            "absoluter / relativer Mehrwert", "organische Zusammensetzung"]
TERMS = {
    "it": ["merce", "valore d'uso", "valore di scambio", "forma di valore", "forma di equivalente", "denaro", "capitale",
           "plusvalore", "pluslavoro", "lavoro necessario", "forza-lavoro", "giornata lavorativa",
           "capitale costante / variabile", "saggio del plusvalore", "accumulazione", "accumulazione originaria",
           "mezzi di produzione", "carattere di feticcio della merce", "esercito industriale di riserva",
           "lavoro salariato", "circolazione", "cooperazione", "manifattura", "grande industria", "lavoro astratto",
           "tempo di lavoro socialmente necessario", "plusvalore assoluto / relativo", "composizione organica"],
    "es": ["mercancía", "valor de uso", "valor de cambio", "forma de valor", "forma de equivalente", "dinero", "capital",
           "plusvalor", "plustrabajo", "trabajo necesario", "fuerza de trabajo", "jornada laboral",
           "capital constante / variable", "tasa de plusvalor", "acumulación", "acumulación originaria",
           "medios de producción", "carácter fetichista de la mercancía", "ejército industrial de reserva",
           "trabajo asalariado", "circulación", "cooperación", "manufactura", "gran industria", "trabajo abstracto",
           "tiempo de trabajo socialmente necesario", "plusvalor absoluto / relativo", "composición orgánica"],
    "pt": ["mercadoria", "valor de uso", "valor de troca", "forma de valor", "forma de equivalente", "dinheiro", "capital",
           "mais-valor", "mais-trabalho", "trabalho necessário", "força de trabalho", "jornada de trabalho",
           "capital constante / variável", "taxa de mais-valor", "acumulação", "acumulação primitiva",
           "meios de produção", "caráter fetichista da mercadoria", "exército industrial de reserva",
           "trabalho assalariado", "circulação", "cooperação", "manufatura", "grande indústria", "trabalho abstrato",
           "tempo de trabalho socialmente necessário", "mais-valor absoluto / relativo", "composição orgânica"],
    "zh": ["商品", "使用价值", "交换价值", "价值形式", "等价形式", "货币", "资本", "剩余价值", "剩余劳动", "必要劳动",
           "劳动力", "工作日", "不变资本 / 可变资本", "剩余价值率", "积累", "原始积累", "生产资料", "商品的拜物教性质",
           "产业后备军", "雇佣劳动", "流通", "协作", "工场手工业", "大工业", "抽象劳动", "社会必要劳动时间",
           "绝对 / 相对剩余价值", "有机构成"],
    "ar": ["السلعة", "القيمة الاستعمالية", "القيمة التبادلية", "شكل القيمة", "الشكل المعادل", "النقد", "رأس المال",
           "فائض القيمة", "العمل الفائض", "العمل الضروري", "قوة العمل", "يوم العمل", "رأس المال الثابت / المتغير",
           "معدل فائض القيمة", "التراكم", "التراكم البدائي", "وسائل الإنتاج", "الطابع الصنمي للسلعة",
           "جيش العمل الصناعي الاحتياطي", "العمل المأجور", "التداول", "التعاون", "المانيفاكتورة", "الصناعة الكبرى",
           "العمل المجرد", "وقت العمل الضروري اجتماعيًا", "فائض القيمة المطلق / النسبي", "التركيب العضوي"],
    # @1106 · fr = Roy/Lefebvre usage · ru = Skvortsov-Stepanov usage · hi/bn/ur/id = best effort ➡ ⚠️ native check
    "fr": ["marchandise", "valeur d'usage", "valeur d'échange", "forme valeur", "forme équivalent", "argent", "capital",
           "plus-value", "surtravail", "travail nécessaire", "force de travail", "journée de travail",
           "capital constant / variable", "taux de plus-value", "accumulation", "accumulation primitive",
           "moyens de production", "caractère fétiche de la marchandise", "armée industrielle de réserve",
           "travail salarié", "circulation", "coopération", "manufacture", "grande industrie", "travail abstrait",
           "temps de travail socialement nécessaire", "plus-value absolue / relative", "composition organique"],
    "ru": ["товар", "потребительная стоимость", "меновая стоимость", "форма стоимости", "эквивалентная форма", "деньги",
           "капитал", "прибавочная стоимость", "прибавочный труд", "необходимый труд", "рабочая сила", "рабочий день",
           "постоянный / переменный капитал", "норма прибавочной стоимости", "накопление", "первоначальное накопление",
           "средства производства", "фетишистский характер товара", "промышленная резервная армия", "наёмный труд",
           "обращение", "кооперация", "мануфактура", "крупная промышленность", "абстрактный труд",
           "общественно необходимое рабочее время", "абсолютная / относительная прибавочная стоимость",
           "органическое строение"],
    "hi": ["माल", "उपयोग-मूल्य", "विनिमय-मूल्य", "मूल्य-रूप", "सममूल्य रूप", "मुद्रा", "पूंजी", "अतिरिक्त मूल्य",
           "अतिरिक्त श्रम", "आवश्यक श्रम", "श्रम-शक्ति", "कार्य-दिवस", "स्थिर / परिवर्ती पूंजी", "अतिरिक्त मूल्य की दर",
           "संचय", "आदिम संचय", "उत्पादन के साधन", "माल की अंधपूजा", "औद्योगिक रिज़र्व सेना", "मज़दूरी-श्रम",
           "परिचलन", "सहकारिता", "मैन्युफ़ैक्चर", "बड़े पैमाने का उद्योग", "अमूर्त श्रम",
           "सामाजिक रूप से आवश्यक श्रम-काल", "निरपेक्ष / सापेक्ष अतिरिक्त मूल्य", "आवयविक संरचना"],
    "bn": ["পণ্য", "ব্যবহার-মূল্য", "বিনিময়-মূল্য", "মূল্যের রূপ", "সমার্ঘ রূপ", "অর্থ", "পুঁজি", "উদ্বৃত্ত মূল্য",
           "উদ্বৃত্ত শ্রম", "আবশ্যিক শ্রম", "শ্রমশক্তি", "শ্রম-দিবস", "স্থির / অস্থির পুঁজি", "উদ্বৃত্ত মূল্যের হার",
           "সঞ্চয়ন", "আদিম সঞ্চয়ন", "উৎপাদনের উপকরণ", "পণ্য-পূজা", "শিল্পের মজুত বাহিনী", "মজুরি-শ্রম", "সঞ্চলন",
           "সহযোগিতা", "ম্যানুফ্যাকচার", "বৃহৎ শিল্প", "বিমূর্ত শ্রম", "সামাজিকভাবে প্রয়োজনীয় শ্রম-সময়",
           "পরম / আপেক্ষিক উদ্বৃত্ত মূল্য", "জৈব গঠন"],
    "ur": ["جنس", "قدرِ استعمال", "قدرِ تبادلہ", "قدر کی شکل", "مساوی شکل", "زر", "سرمایہ", "قدرِ زائد", "زائد محنت",
           "ضروری محنت", "قوتِ محنت", "یومِ کار", "مستقل / متغیر سرمایہ", "شرحِ قدرِ زائد", "ارتکاز", "ابتدائی ارتکاز",
           "ذرائعِ پیداوار", "جنس کی بت پرستی", "صنعتی ریزرو فوج", "اجرتی محنت", "گردش", "تعاون", "مینوفیکچر",
           "بڑی صنعت", "مجرد محنت", "سماجی طور پر ضروری اوقاتِ کار", "مطلق / اضافی قدرِ زائد", "نامیاتی ترکیب"],
    "id": ["komoditas", "nilai guna", "nilai tukar", "bentuk nilai", "bentuk ekuivalen", "uang", "kapital", "nilai lebih",
           "kerja lebih", "kerja yang diperlukan", "tenaga kerja", "hari kerja", "kapital konstan / variabel",
           "tingkat nilai lebih", "akumulasi", "akumulasi primitif", "alat-alat produksi", "sifat fetis komoditas",
           "tentara cadangan industri", "kerja upahan", "sirkulasi", "kooperasi", "manufaktur", "industri besar",
           "kerja abstrak", "waktu kerja yang diperlukan secara sosial", "nilai lebih absolut / relatif",
           "komposisi organik"],
}
# plausible length of a translation relative to the German (chars) ➡ outside = "warn" (truncated / runaway)
RATIO = {"it": (0.6, 1.8), "es": (0.6, 1.8), "pt": (0.6, 1.8), "zh": (0.15, 0.8), "ar": (0.45, 1.6),
         "fr": (0.6, 1.9), "ru": (0.55, 1.7), "hi": (0.55, 1.9), "bn": (0.5, 1.8), "ur": (0.5, 1.8), "id": (0.65, 2.0)}
# tokens per OUTPUT char (Qwen3 tokenizer, measured @1107 via prompt_eval_count) ➡ output cap i ask()
#   ur 0.67 (de 0.27) · unmeasured langs ➡ 1.0 = generous, still stops a runaway ~3× sooner than th 16k ctx
TPC = {"ur": 0.67}

STYLE = ("You are translating Karl Marx, 'Das Kapital' vol. 1 (4th German edition, 1890) into {lang}, paragraph by "
         "paragraph, for a reading app. Translate faithfully from the GERMAN original; the English (Moore/Aveling 1887) "
         "is only a reference and may be misaligned or missing. Keep Marx's register: precise, ironic, 19th-century but "
         "readable; no modernising, no summarising, no explanations, nothing left out. Rules:\n"
         "- keep footnote markers (a number in square brackets) exactly where they are; never add one that is not in the German\n"
         "- keep Latin/French/English quotations in the original language; text in ⟨…⟩ is an editor's German "
         "translation of such a quote ➡ translate what is inside the ⟨…⟩ into {lang}, keep the brackets\n"
         "- keep numbers, formulas (W - G - W, c + v + m), currency (£, sh., d.) and names of persons as they are\n"
         "- use this glossary of established terms consistently:\n{glossary}")

def sha(s): return hashlib.sha1(s.encode()).hexdigest()[:10]

def items(only):
    """yield (kind, key, de, en) · v = book paragraph · fn = Marx's footnote"""
    if "v" in only:
        for l in open(DATA / "verses.jsonl", encoding="utf-8"):
            v = json.loads(l)
            if v.get("de", "").strip():
                yield "v", v["id"], v["de"], v.get("en", "")
    if "fn" in only:
        for l in open(DATA / "notes.jsonl", encoding="utf-8"):
            n = json.loads(l)
            if n.get("de", "").strip():
                yield "fn", f"{n['kap']}:{n['n']}", n["de"], n.get("en", "")

class CallFailed(Exception):
    """1 LLM call that gave no usable answer · .toks = what th model generated anyway (0 = no reply, e.g. timeout)"""
    def __init__(self, msg, toks=0, secs=0.0):
        super().__init__(msg); self.toks, self.secs = toks, secs

class Meter:
    """all calls o th process: secs + toks, split ok ⬄ failed (failed toks = pure waste)"""
    def __init__(self): self.reset()
    def reset(self): self.calls = self.fails = self.toks = self.wasted = 0; self.secs = self.wasted_secs = 0.0
    def call(self, secs, toks, ok):
        self.calls += 1; self.secs += secs
        if ok: self.toks += toks
        else: self.fails += 1; self.wasted += toks; self.wasted_secs += secs
    def line(self):
        if not self.fails: return ""
        return f" · ❌ {self.fails}/{self.calls} calls failed = {self.wasted} tok + {self.wasted_secs / 60:.1f} min wasted"

METER = Meter()

def ask(model, url, lang, batch):
    """batch: {key: (de, en)} ➡ {key: translation}"""
    ids = {f"k{i}": k for i, k in enumerate(batch)}
    payload = {i: {"de": batch[k][0], "en": batch[k][1]} for i, k in ids.items()}
    glossary = "\n".join(f"  {d} = {t}" for d, t in zip(TERMS_DE, TERMS[lang]))
    schema = {"type": "object", "required": list(ids), "properties": {i: {"type": "string"} for i in ids}}
    prompt = (STYLE.format(lang=LANGS[lang], glossary=glossary) +
              f"\n\nReturn a JSON object mapping each id to its {LANGS[lang]} translation only.\n\n" +
              json.dumps(payload, ensure_ascii=False, indent=1))
    # 🐛 @1107: no output cap ➡ a runaway (model repeats itself) ran til th 16k ctx was full = 18m43s per call, then
    #   "Unterminated string" + th same again on retry ➡ ~90 % o ur GPU time wasted · cap = th longest sane answer:
    #   de chars × max length ratio × tokens per output char (TPC, measured) × 1.5 slack + JSON keys
    de_chars = sum(len(de) for de, _ in batch.values())
    cap = int(de_chars * RATIO[lang][1] * TPC.get(lang, 1.0) * 1.5) + 64 * len(batch) + 256
    body = {"model": model, "prompt": prompt, "format": schema, "stream": False, "keep_alive": "30m",
            "options": {"temperature": 0.2, "num_ctx": 16384, "num_predict": cap}}
    req = urllib.request.Request(url, data=json.dumps(body).encode(), headers={"Content-Type": "application/json"})
    # 🐛 @1112: runaways were invisible 4 days ➡ evy call logs its secs + toks · a FAILED call (bad JSON = th model ran
    #   on, toks alr spent) is counted i METER.wasted · an exception w/o a reply (timeout) = secs only, toks unknown
    t0, toks, name = time.time(), 0, f"{lang} {len(batch)}×{next(iter(batch))}"
    try:
        r = json.load(urllib.request.urlopen(req, timeout=1800))
        toks = r.get("eval_count", 0)
        out = json.loads(r["response"])
    except Exception as e:
        secs = time.time() - t0
        METER.call(secs, toks, ok=False)
        print(f"    ❌ {name} · {secs:.1f}s · {toks} tok WASTED ({type(e).__name__})", flush=True)
        raise CallFailed(str(e), toks, secs) from e
    secs = time.time() - t0
    METER.call(secs, toks, ok=True)
    print(f"    ⏱ {name} · {secs:.1f}s · {toks} tok · {toks / max(secs, 0.001):.0f} tok/s", flush=True)
    return {ids[i]: out[i].strip() for i in ids if isinstance(out.get(i), str) and out[i].strip()}, toks

def check(lang, de, t):
    """➡ warning string or None"""
    lo, hi = RATIO[lang]
    r = len(t) / max(len(de), 1)
    if len(de) > 80 and not lo <= r <= hi:
        return f"length ratio {r:.2f}"
    if sorted(re.findall(r"\[\d+\]", de)) != sorted(re.findall(r"\[\d+\]", t)):
        return "footnote markers differ"
    return None

def batches(todo, max_chars=2500, max_n=8):
    """long paragraphs go alone, short ones share a call (less overhead, same quality)"""
    b, n = {}, 0
    for k, de, en in todo:
        if b and (n + len(de) > max_chars or len(b) >= max_n):
            yield b; b, n = {}, 0
        b[k] = (de, en); n += len(de)
    if b:
        yield b

def load(lang):
    return {(x["kind"], x["k"]): x for x in jsonl.rows(OUT / f"{lang}.jsonl")}

def run(lang, only, model, url, limit):
    cache = load(lang)
    todo = [(kind, k, de, en) for kind, k, de, en in items(only)
            if cache.get((kind, k), {}).get("src") != sha(de)]
    if limit:
        todo = todo[:limit]
    total = sum(len(de) for _, _, de, _ in todo)
    print(f"── {lang}: {len(todo)} items · {total // 1000}k chars to do", flush=True)
    done_chars, t0, toks = 0, time.time(), 0
    f = jsonl.append(OUT / f"{lang}.jsonl")
    for kind in ("v", "fn"):
        part = [(k, de, en) for kd, k, de, en in todo if kd == kind]
        for b in batches(part):
            for attempt in (1, 2):
                try:
                    res, n = ask(model, url, lang, b); toks += n
                    break
                except Exception as e:  # timeout / bad JSON ➡ retry once, then split into singles
                    print(f"  ⚠️ {lang} {kind} {next(iter(b))}: {e} (try {attempt})", flush=True)
                    res = {}
            if len(res) < len(b) and len(b) > 1:  # missing ids ➡ redo those one by one
                for k in [k for k in b if k not in res]:
                    try:
                        r1, n = ask(model, url, lang, {k: b[k]}); res.update(r1); toks += n
                    except Exception as e:
                        print(f"  ⚠️ {lang} {kind} {k}: {e}", flush=True)
            for k, (de, en) in b.items():
                if k not in res:
                    continue
                x = {"kind": kind, "k": k, "src": sha(de), "t": res[k]}
                if w := check(lang, de, res[k]):
                    x["warn"] = w
                f.write(json.dumps(x, ensure_ascii=False) + "\n"); f.flush()
            done_chars += sum(len(de) for de, _ in b.values())
            el = time.time() - t0
            eta = el / max(done_chars, 1) * (total - done_chars)
            print(f"  [{lang} {kind}] {done_chars * 100 // max(total, 1)}% · {done_chars // 1000}k/{total // 1000}k chars"
                  f" · {toks / max(el, 1):.0f} tok/s · eta {eta / 60:.0f} min{METER.line()}", flush=True)
    f.close()
    print(f"✔️ {lang} done in {(time.time() - t0) / 60:.0f} min · {METER.calls} calls · {METER.toks} tok ok{METER.line()}", flush=True)

def ratio_bad(x):
    return (x.get("warn") or "").startswith("length")

def bad(lang):
    src, c = source(), load(lang)
    xs = [x for x in c.values() if ratio_bad(x)]
    print(f"── {lang}: {len(xs)} length warnings")
    for x in xs:
        de, en = src.get((x["kind"], x["k"]), ("", ""))
        print(f"  {x['kind']} {x['k']:>8} · {x['warn']} · DE {len(de)} / EN {len(en)} · {x['t'][:70]!r}")

def requote(s):
    """ASCII "…" ➡ „…“ (German typographic) so th model doesn't end its JSON string at th 1st quote"""
    out, open_ = [], True
    for ch in s:
        if ch == '"':
            out.append("„" if open_ else "“"); open_ = not open_
        else:
            out.append(ch)
    return "".join(out)

def redo_bad(lang, model, url):
    src, c = source(), load(lang)
    xs = [x for x in c.values() if ratio_bad(x)]
    print(f"── {lang}: redo {len(xs)} items singly", flush=True)
    fixed = 0
    for x in xs:
        key = (x["kind"], x["k"])
        de, en = src[key]
        if len(en) > 1.6 * len(de):        # EN para spans more than this DE one ➡ it misleads, drop it
            en = ""
        try:
            res, _ = ask(model, url, lang, {x["k"]: (requote(de), en)})
        except Exception as e:
            print(f"  ⚠️ {x['k']}: {e}", flush=True); continue
        t = res.get(x["k"])
        if not t:
            continue
        w = check(lang, de, t)
        old_r = float(x["warn"].split()[-1]); lo, hi = RATIO[lang]
        new_r = len(t) / max(len(de), 1)
        # keep th new one if it passes, o at least sits closer 2 th allowed window than th old one
        dist = lambda r: max(lo - r, r - hi, 0)
        if w is None or dist(new_r) < dist(old_r):
            c[key] = {"kind": x["kind"], "k": x["k"], "src": x["src"], "t": t, **({"warn": w} if w else {})}
            fixed += w is None
        print(f"  {x['k']:>8} {old_r:.2f} ➡ {new_r:.2f} {'✔️' if w is None else '⚠️'}", flush=True)
    # rewrite th file compact (1 line per item, no superseded duplicates)
    tmp = OUT / f"{lang}.jsonl.tmp"        # tmp + rename ➡ a crash nvr leaves a half file (= hours o GPU)
    with open(tmp, "w", encoding="utf-8") as f:
        for v in c.values():
            f.write(json.dumps(v, ensure_ascii=False) + "\n")
    tmp.replace(OUT / f"{lang}.jsonl")
    print(f"✔️ {lang}: {fixed}/{len(xs)} now pass", flush=True)

def source():
    s = {}
    for kind, k, de, en in items(["v", "fn"]):
        s[(kind, k)] = (de, en)
    return s

def not_shown():
    """book ids th app doesn't ship (build.py keeps kind = "text"): headings / signatures + tables = 81 @1226 (#727)"""
    with open(DATA / "verses.jsonl", encoding="utf-8") as f:
        return {v["id"] for v in map(json.loads, f) if v.get("kind", "text") != "text"}

MARK = re.compile(r"\[\d+[a-z]?\]")   # same as th app's footnote-ref regex (VerseView)

def fix_marks(de, t):
    """footnote refs [N] must match th German (else tap ➡ wrong/no footnote) · ~4 % o paragraphs: model invented
    a ref ([52] fr nowhere) o renumbered one ➡ same count = swap by position · else drop extras + append missing"""
    dm, tm = MARK.findall(de), MARK.findall(t)
    if dm == tm:
        return t
    if len(dm) == len(tm):
        it = iter(dm)
        return MARK.sub(lambda m: next(it), t)
    t = MARK.sub(lambda m: m.group(0) if m.group(0) in dm else "", t)
    t = re.sub(r"[ \t]+([.,;:!?。，；：])", r"\1", t).replace("  ", " ")
    missing = [m for m in dm if m not in MARK.findall(t)]
    return t + (" " + " ".join(missing) if missing else "")

# short German words o th MEW editors th model left standing (#769: 343 × "Pfd." i id) · lang: edition · "goes on" · Greek · see · lb · £
EDITOR = {
    "it": ("ed. {}", "prosegue", "greco", "vedi", "libbre", "lire sterline"),
    "es": ("ed. {}", "continúa", "griego", "véase", "libras", "libras esterlinas"),
    "pt": ("ed. {}", "continua", "grego", "ver", "libras", "libras esterlinas"),
    "zh": ("第{}版", "续", "希腊语", "见", "磅", "英镑"),
    "ar": ("الطبعة {}", "تتابع", "باليونانية", "انظر", "رطل", "جنيه إسترليني"),
    "fr": ("éd. {}", "poursuit", "grec", "voir", "livres", "livres sterling"),
    "ru": ("изд. {}", "далее", "греч.", "см.", "фунтов", "фунтов стерлингов"),
    "hi": ("संस्करण {}", "में आगे", "यूनानी", "देखें", "पाउंड", "पाउंड स्टर्लिंग"),
    "bn": ("সংস্করণ {}", "এর পরে", "গ্রিক", "দেখুন", "পাউন্ড", "পাউন্ড স্টার্লিং"),
    "ur": ("ایڈیشن {}", "میں آگے", "یونانی", "دیکھیں", "پاؤنڈ", "پاؤنڈ سٹرلنگ"),
    "id": ("edisi {}", "berlanjut", "Yunani", "lihat", "pon", "pound sterling"),
}


@functools.cache
def gloss_table():
    """data/i18n_full/gloss.json {lang: {German gloss: translation}} · 158 phrases th model copied i ~530 places (#769)"""
    f, h = OUT / "gloss.json", OUT / "gloss_hand.json"
    table = json.loads(f.read_text(encoding="utf-8")) if f.exists() else {}
    for de, by_lang in (json.loads(h.read_text(encoding="utf-8")) if h.exists() else {}).items():     # by hand = wins
        for lang, t in (by_lang.items() if isinstance(by_lang, dict) else ()):
            table.setdefault(lang, {})[de] = t
    return {lang: {de: t.strip() for de, t in d.items()} for lang, d in table.items()}


def editor_words(lang, t):
    """"⟨3. und 4. Auflage: …⟩" ➡ "⟨ed. 3–4: …⟩" · Griechisch · Siehe · Pfd. · Pfd.St. ➡ th lang's own"""
    ed, on, greek, see, lb, pound = EDITOR[lang]
    known = gloss_table().get(lang, {})
    t = GLOSS.sub(lambda m: m[0][0] + known.get(gloss_key(m[1]), m[1]) + m[0][-1], t)
    # „German quote marks“ ➡ th lang's own (same pairs as Lang.open / close i I18n.kt) · 1 wo its end = th opener only
    a, b = {"fr": ("« ", " »")}.get(lang) or (("«", "»") if lang in ("it", "es", "ar", "ru") else ("“", "”"))
    t = re.sub(r"„([^„“”]*)[“”]", lambda m: a + m[1].strip() + b, t).replace("„", a)

    def edition(m):
        return ed.format(m[1] + ("–" + m[2] if m[2] else "")) + (f" {on}" if m[3] else "")
    t = re.sub(r"(\d)\.(?:\s*(?:[^\W\d]{1,4}|u\.|-|–|—)\s*(\d)\.)?\s*Auflage( folgt)?\b", edition, t)
    t = re.sub(r"\b([Ss]iehe) Band (?=\d)", r"\1 MEW ", t)      # th editors' "Band 13" = o th Marx-Engels-Werke
    t = re.sub(r"\bPfd\.?\s?St(?:erl)?\b\.?", pound, t)
    t = re.sub(r"\bPfd\b\.?", lb, t)
    return re.sub(r"\b[Ss]iehe\b", see, re.sub(r"\bGriechisch\b", greek, t))


def export(langs):
    """data/i18n_full/<lang>.jsonl ➡ assets/content/full_<lang>.json = {"v": {id: txt}, "fn": {"kap:n": txt}}
    stale (German source changed since translation) ➡ left out ➡ app falls back 2 EN"""
    assets = ROOT / "android/app/src/main/assets/content"
    src = source()
    hidden = not_shown()
    lead_of = leads(list(jsonl.rows(DATA / "verses.jsonl")))
    for lang in langs:
        out, stale, fixed, skip = {"v": {}, "fn": {}}, 0, 0, 0
        cache = load(lang)
        for (kind, k), x in cache.items():
            de = src.get((kind, k), ("", ""))[0]
            if kind == "v" and k in hidden:
                skip += 1; continue
            if not de or x.get("src") != sha(de):
                stale += 1; continue
            t = fix_marks(de, x["t"]); fixed += t != x["t"]
            t = editor_words(lang, t)
            out[kind][k] = t
        # a ¶ th is only a footnote mark ("[161]") = th same i evy lang ➡ nothing 2 translate (UR hd a gap there)
        for (kind, k), (de, _) in src.items():
            if k not in hidden and MARK.fullmatch(de.strip()):
                out[kind][k] = de.strip()      # · th model put th whole nxt ¶ behind "[161]" i 11 langs (#769)
        for k, v in lead_of.items():           # 🧷 D-136 half sentence b4 its ¶ (both alr translated)
            x = cache.get(("v", v["id"]))
            if k in out["v"] and x and x.get("src") == sha(v["de"]):
                out["v"][k] = editor_words(lang, x["t"]).strip() + ("" if lang == "zh" else " ") + out["v"][k]
        f = assets / f"full_{lang}.json"
        f.write_text(json.dumps(out, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        print(f"{lang}: book {len(out['v'])} · footnotes {len(out['fn'])} · 🩹 refs fixed {fixed} · stale {stale} · not shown {skip}"
              f" ➡ {f.name} {f.stat().st_size // 1024}k")

FLAG = {"it": "🇮🇹", "es": "🇪🇸", "pt": "🇧🇷", "zh": "🇨🇳", "ar": "🇸🇦", "fr": "🇫🇷", "ru": "🇷🇺",
        "hi": "🇮🇳", "bn": "🇧🇩", "ur": "🇵🇰", "id": "🇮🇩"}

def cut(s, n=600):
    """≤ n chars, cut at a word ➡ "…" (was: mid-word slice)"""
    return s if len(s) <= n else s[:n].rsplit(" ", 1)[0] + " …"

def show(langs, n, seed=None):
    """🐛 @1121 (🦠: "only DE + EN, no it/es"): was 1 lang per block, its line = an unflagged "➡ it:" under 2×600
    chars o DE/EN ➡ easy 2 miss · now: th SAME N samples 4 all --langs, evy lang = own flagged row (❌ = missing ·
    ⚠️ stale = German src changed since)"""
    src = source()
    cs = {lang: load(lang) for lang in langs}
    have = sorted(k for k in src if any(k in c for c in cs.values()))
    if not have:
        print(f"no translations yet 4 {' '.join(langs)} ➡ {OUT}"); return
    for key in random.Random(seed).sample(have, min(n, len(have))):
        de, en = src[key]
        print(f"\n━━ {'book' if key[0] == 'v' else 'footnote'} {key[1]}")
        print(f"🇩🇪 de: {cut(de)}\n🇬🇧 en: {cut(en)}")
        for lang in langs:
            x = cs[lang].get(key)
            tag = f"{FLAG.get(lang, '🏳️')} {lang}:"
            if not x:
                print(f"{tag} ❌ not translated"); continue
            flags = (" ⚠️ stale" if x.get("src") != sha(de) else "") + (f" ⚠️ {x['warn']}" if x.get("warn") else "")
            print(f"{tag}{flags} {cut(x['t'])}")

def stats(langs):
    src = source()
    nv = sum(1 for k in src if k[0] == "v"); nf = len(src) - nv
    for lang in langs:
        c = load(lang)
        v = sum(1 for k in c if k[0] == "v"); fn = len(c) - v
        w = [x for x in c.values() if x.get("warn")]
        print(f"{lang}: book {v}/{nv} · footnotes {fn}/{nf} · ⚠️ {len(w)}"
              + ("" if not w else " (e.g. " + ", ".join(f"{x['k']}: {x['warn']}" for x in w[:3]) + ")"))

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-l", "--langs", nargs="*", default=list(LANGS))
    ap.add_argument("-o", "--only", nargs="*", default=["v", "fn"], help="v = book paragraphs · fn = footnotes")
    ap.add_argument("-n", "--limit", type=int, default=0, help="max items per lang (test runs)")
    ap.add_argument("-s", "--show", type=int, default=0, help="print N random samples side by side, translate nothing")
    ap.add_argument("--stats", action="store_true")
    ap.add_argument("-b", "--bad", action="store_true", help="list length-warned items")
    ap.add_argument("-r", "--redo-bad", action="store_true", help="retranslate length-warned items 1 by 1")
    ap.add_argument("-e", "--export", action="store_true", help="➡ android assets full_<lang>.json")
    ap.add_argument("-m", "--model", default="qwen3:30b-a3b-instruct-2507-q4_K_M")
    ap.add_argument("-u", "--url", default="http://localhost:11434/api/generate")
    a = ap.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    if a.stats:
        return stats(a.langs)
    if a.export:
        return export(a.langs)
    if a.bad:
        for lang in a.langs:
            bad(lang)
        return
    if a.redo_bad:
        for lang in a.langs:
            redo_bad(lang, a.model, a.url)
        return
    if a.show:
        return show(a.langs, a.show)
    for lang in a.langs:
        run(lang, a.only, a.model, a.url, a.limit)

if __name__ == "__main__":
    main()
