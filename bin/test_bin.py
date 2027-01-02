"""python3 -m unittest bin/test_bin.py · tsts 4 th bin/ scripts (no android, no LLM, no network: urlopen is mocked)"""
import contextlib
import datetime
import hashlib
import importlib.util
import io
import json
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
import urllib.parse
import zipfile
from unittest import mock

BIN = pathlib.Path(__file__).resolve().parent


def load(name):
    spec = importlib.util.spec_from_file_location(name, BIN / f"{name}.py")
    m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
    return m


check_langs, tf = load("check_langs"), load("translate_full")


def fake_tree(menu, files):
    """tmp repo root w I18n.kt (Lang.menu) + content files {name: json}"""
    d = tempfile.TemporaryDirectory()
    root = pathlib.Path(d.name)
    kt = root / check_langs.I18N_KT; kt.parent.mkdir(parents=True)
    kt.write_text(f"companion object {{ val menu = listOf({', '.join(m.upper() for m in menu)}) }}")
    c = root / check_langs.CONTENT; c.mkdir(parents=True)
    for n, j in files.items():
        (c / n).write_text(json.dumps(j))
    return d, root


class ShipGuard(unittest.TestCase):
    def test_complete_langs_pass(self):
        d, root = fake_tree(["en", "de", "it"], {"i18n_it.json": {"ui": {"a": "b"}}, "full_it.json": {"v": {"1": "x"}, "fn": {}}})
        self.assertEqual(check_langs.problems(root), []); d.cleanup()

    def test_menu_lang_without_book_is_refused(self):
        # the 0.9.0 case: ur listed + UI strings there, book file missing
        d, root = fake_tree(["en", "de", "ur", "hi"], {"i18n_ur.json": {"ui": {"a": "b"}}, "i18n_hi.json": {"ui": {"a": "b"}},
                                                      "full_hi.json": {"v": {}, "fn": {}}})
        p = check_langs.problems(root)
        self.assertEqual(len(p), 2); self.assertIn("full_ur.json", p[0]); self.assertIn("full_hi.json", p[1])
        d.cleanup()

    def test_missing_ui_file_is_refused(self):
        d, root = fake_tree(["en", "bn"], {"full_bn.json": {"v": {"1": "x"}}})
        self.assertEqual(len(check_langs.problems(root)), 1); d.cleanup()

    def test_half_latin_word_is_refused(self):
        # #246: "تrier" i th AR Marx birthday card · zh "的App" = normal (no spaces i zh)
        d, root = fake_tree(["en", "ar", "zh"], {"i18n_ar.json": {"ui": {"a": "ماركس (*1818 في تrier)! Claude Code، MEW"}},
                                                 "full_ar.json": {"v": {"1": "x"}},
                                                 "i18n_zh.json": {"ui": {"a": "的App"}}, "full_zh.json": {"v": {"1": "x"}}})
        p = check_langs.problems(root)
        self.assertEqual(len(p), 1); self.assertIn("ar: 1 txts fell out", p[0]); self.assertIn("تrier", p[0]); d.cleanup()

    def test_slip_i_th_book_o_a_quote_is_refused(self):
        """#769: only UI strings were ckd ➡ 460 slips sat i quotes + book · 1 new one anywhere = red"""
        verses = [{"id": "1,1", "de": "Der Kapitalist kauft die Arbeitskraft.", "en": "The capitalist buys labour-power."}]
        ok = {"verses.json": verses, "i18n_ar.json": {"ui": {"a": "ب"}, "q": {"1,1": "الرأسمالي"}}, "full_ar.json": {"v": {"1,1": "الرأسمالي"}, "fn": {}}}
        for bad in ({"i18n_ar.json": {"ui": {"a": "ب"}, "q": {"1,1": "الرأس资本"}}}, {"full_ar.json": {"v": {"1,1": "рассмотр"}, "fn": {}}}):
            d, root = fake_tree(["en", "ar"], ok | bad)
            with d:
                p = check_langs.problems(root)
                self.assertEqual(1, len(p), p); self.assertIn("ar: 1 txts fell out", p[0])
        d, root = fake_tree(["en", "ar"], ok)
        with d:
            self.assertEqual([], check_langs.problems(root))

    def test_what_counts_as_a_slip(self):
        s = load("slips").slips
        kinds = lambda *a: [x.split(":")[0] for x in s(*a)]
        self.assertEqual(["script"], kinds("bn", "ଡাউনলোড"), "Odia letter i Bengali")
        self.assertEqual(["fused"], kinds("ru", "дух Париcсо"), "Latin look-alike i a Russian word")
        self.assertEqual(["json"], kinds("it", '{"it":"Povero"}'))
        self.assertEqual(["german"], kinds("it", "Neben dem unterliegt die Maschine aber auch einem sozusagen moralischen und sie ist nicht"))
        self.assertEqual(["long"], kinds("es", "x " * 200, "[161]"))
        eng = "it is the interest of every master that they have as much of the work as possible"
        self.assertEqual(["english"], kinds("zh", eng, "Es ist das Interesse jedes Meisters. " * 3))
        # 🦊: a lone Latin word + a copied ⟨German⟩ gloss slipped thru th 1st rule
        self.assertEqual(["stray"], kinds("ar", "من أجل فت acquire هذه السلع", "Um diese Waren zu erwerben", "to get these"))
        self.assertEqual([], kinds("ar", "المرسوم (Edict) الملكي في XVIII قرن", "Das königliche Edikt", "decree"))
        self.assertEqual(["gloss"], kinds("it", "Workhouses ⟨Arbeitshäusern⟩", "Workhouses ⟨Arbeitshäusern⟩"))
        self.assertEqual([], kinds("it", "Workhouses ⟨case di lavoro⟩, ⟨Fahrenheit⟩", "Workhouses ⟨Arbeitshäusern⟩ ⟨Fahrenheit⟩"))
        # Marx's own quotes + formulas stay as they r
        self.assertEqual([], kinds("fr", f"Il dit : « {eng} »", f'Er sagt: "{eng}"'))
        self.assertEqual([], kinds("hi", "मेज़ Κλῖναι है"))
        self.assertEqual([], kinds("zh", "G 变成了 G + ΔG，第Ⅱ卷 ½"))
        self.assertEqual([], kinds("ar", "س وW وfabricant", "W fabricant", "W fabricant"))
        self.assertEqual([], kinds("fr", "Plusieurs des dévideuses, des filatrices, des teinturiers, des ouvriers et des femmes des usines"))

    # 3 ¶ th share nothing · it = a clean translation o each
    DE3 = ["Der Kapitalist kauft die Arbeitskraft zu ihrem Wert und verbraucht sie im Produktionsprozess Tag für Tag.",
           "Die Maschine wird nicht müde, sie frisst Kohle und verlangt nach Händen, die sie ohne Pause bedienen.",
           "Im Dorf standen Webstühle in jeder Hütte, bis die Fabrik kam und die Weber auf die Straße setzte."]
    IT3 = ["Il capitalista compra la forza-lavoro al suo valore e la consuma nel processo di produzione giorno dopo giorno.",
           "La macchina non si stanca, divora carbone e chiede mani che la servano senza alcuna pausa.",
           "Nel villaggio c'erano telai in ogni capanna, finché arrivò la fabbrica e mise i tessitori sulla strada."]

    def test_a_paragraph_that_tells_its_neighbour(self):
        """#775: ~200 ¶ told th nxt ¶ 2 (o only that 1), 32 were cut 2 a stump ➡ readers saw a ¶ twice / nvr"""
        near = load("slips").neighbours
        rows = lambda t: list(zip(("1,1", "1,2", "1,3"), self.DE3, t))
        kinds = lambda r: {k: [x.split(":")[0] for x in v] for k, v in near("it", r).items()}
        a, b, c = self.IT3
        self.assertEqual({}, kinds(rows([a, b, c])))
        self.assertEqual("twice", kinds(rows([a + " " + b, b, c]))["1,1"][0], "own txt + th nxt ¶")
        self.assertEqual({"1,1", "1,2"}, set(kinds(rows([b, b, c]))), "th nxt ¶ instead o its own")
        self.assertIn("1,3", kinds(rows([a, b, a + " " + c])), "2 ¶ further on")
        # Marx says it twice himself · a quote + th editors' translation o it ➡ fine
        d = self.DE3
        self.assertEqual({}, near("it", [("1", d[0], a), ("2", d[0], a)]))
        self.assertEqual({}, near("it", [("1", "It buys labour-power at its value every single day", a), ("2", "⟨" + d[0] + "⟩", a)]))
        # length: th usual 1 = this lang's own, fr th book itself
        many = [(str(i), chr(97 + i % 26) * 300, chr(97 + (i * 7) % 26) * 300) for i in range(25)]
        self.assertEqual({}, near("it", many))
        self.assertEqual(["short"], kinds(many[:-1] + [("x", "q" * 300, "w" * 90)])["x"])
        self.assertEqual(["bloated"], kinds(many[:-1] + [("x", "q" * 300, "w" * 600)])["x"])

    def test_a_shifted_paragraph_is_red_i_ci(self):
        verses = [{"id": f"1,{i + 1}", "de": d} for i, d in enumerate(self.DE3)]
        for t, want in ((self.IT3, 0), ([self.IT3[1], *self.IT3[1:]], 1)):
            d, root = fake_tree(["en", "it"], {"verses.json": verses, "i18n_it.json": {"ui": {"a": "b"}},
                                               "full_it.json": {"v": {f"1,{i + 1}": x for i, x in enumerate(t)}, "fn": {}}})
            with d:
                p = check_langs.problems(root)
                self.assertEqual(want, len(p), p)
                self.assertTrue(not want or "twice" in p[0], p)

    def test_reslip_takes_only_an_answer_that_means_its_own_paragraph(self):
        r = load("reslip")
        words = ("capit", "mac", "fabri")                       # a toy "meaning": which word stands i it
        vec = lambda ts: [[float(w in t.lower()) for w in words] for t in ts]
        src = {("v", f"1,{i + 1}"): (d, "") for i, d in enumerate(self.DE3)} | {("fn", "1:1"): ("l.c.p. 17.", "")}
        src["v", "1,1"] = (src["v", "1,1"][0].replace("Kapit", "Capit"), ""); src["v", "1,2"] = ("Mac " + src["v", "1,2"][0], "")
        m = r.Meaning(src, vec)
        self.assertIsNone(m.wrong(("v", "1,1"), self.IT3[0]))
        self.assertIn("means 1,2", m.wrong(("v", "1,1"), "La macchina non si stanca"))
        self.assertIsNone(m.wrong(("fn", "1:1"), "qualcosa"), "too short 2 mean sth")

    def test_no_script_uses_restorecon(self):
        """🗣️ cali #775: aftr a re-install it gives a pushed file th 1st install's label ➡ "Cannot open database" """
        for f in ("update_data.py", "crash_hunt.py"):
            code = "\n".join(x for x in (ROOT / "bin" / f).read_text().splitlines() if "🚫 restorecon" not in x)
            self.assertNotIn("restorecon", code, f); self.assertIn("chcon", code, f)

    def test_editors_german_labels_get_the_langs_own_word(self):
        """#769: "⟨4. Auflage: …⟩", "14 Pfd.", "Siehe" stood i 11 langs"""
        de = "⟨3. und 4. Auflage: x⟩ ⟨1.-4. Auflage: z⟩ 14 Pfd. = 3 Pfd.St., ⟨Griechisch: a⟩ <Siehe Band 13>"
        self.assertEqual("« oui » «non» “是", tf.editor_words("fr", "„oui“") + " " + tf.editor_words("ru", "„non”") + " " + tf.editor_words("zh", "„是"))
        self.assertEqual("⟨ed. 3–4: x⟩ ⟨ed. 1–4: z⟩ 14 libbre = 3 lire sterline, ⟨greco: a⟩ <vedi MEW 13>", tf.editor_words("it", de))
        self.assertEqual("⟨ed. 3–4: natural⟩", tf.editor_words("es", "⟨3. y 4. Auflage: natural⟩"))
        for lang in tf.LANGS:
            self.assertEqual(["label"], [x.split(":")[0] for x in load("slips").slips(lang, de) if x.startswith("label")])
            self.assertEqual([], load("slips").slips(lang, tf.editor_words(lang, de)), lang)

    def test_reslip_repairs_wo_a_model(self):
        r = load("reslip")
        self.assertEqual('Disse "sì" l\'altro', r.unwrap('{"it": "Disse \\"sì\\" l\\\'altro"}'))
        self.assertEqual("Povero", r.unwrap("Povero"))
        self.assertEqual("Парисо Лиона", r.lookalike("Париcо Лионa"))
        self.assertEqual("мule", r.lookalike("мule"), "no Cyrillic twin 4 u, l ➡ left 4 th model")
        self.assertIn("invented", r.fits("it", "v", "Povero [7]", "Arm", ""))
        self.assertIsNone(r.fits("it", "v", "Povero [7]", "Arm [7]", ""))

    def test_quote_left_in_german_is_refused(self):
        # #248: id echoed Marx's German for 12 quotes · Dante (Italian i th DE src) = fine
        de = "Vor diesen 500 Kubikfuß Luft geht daher der Fabrikgesetzgebung der Atem aus und ist zu Ende."
        dante = "Assai bene è trascorsa d'esta moneta già la lega e'l peso, ma dimmi se tu l'hai nella tua borsa."
        verses = [{"id": "13,257", "qd": de}, {"id": "3,21", "qd": dante}]
        d, root = fake_tree(["en", "id"], {"verses.json": verses, "full_id.json": {"v": {"1": "x"}},
                                           "i18n_id.json": {"ui": {}, "q": {"13,257": de + " ", "3,21": dante}}})
        p = check_langs.problems(root)
        self.assertEqual(len(p), 2); self.assertIn("id: 1 quotes still German (e.g. 13,257)", p[0])
        self.assertIn("id: 1 txts fell out", p[1], "slips.py sees it 2"); d.cleanup()

    def test_hand_ui_wins_and_renames_keep_the_old_translation(self):
        # #679: hand-written UI rows · `=` = EN reworded ➡ old key's translation · broken %s = left out · marked "hand" (nvr re-asked)
        tr = load("translate")
        cache = {("ui", "Found"): {"kind": "ui", "k": "Found", "t": "Fonda"}, ("ui", "Play"): {"kind": "ui", "k": "Play", "t": "LLM"}}
        hand = {"=": {"Start": "Found", "Gone": "nvr cached"}, "it": {"Play": "Riproduci", "Day %d": "Giorno"}, "fr": {"Play": "Lecture"}}
        got = tr.hand_ui("it", cache, hand)
        self.assertEqual({k[1]: v["t"] for k, v in got.items()}, {"Start": "Fonda", "Play": "Riproduci"})
        self.assertTrue(all(v["hand"] for v in got.values()))
        self.assertEqual((cache | got)[("ui", "Play")]["t"], "Riproduci")

    def test_hand_plain_is_shipped(self):
        """D-139: plain words by hand = exactly wh th app shows · evy id hs a source sentence · ur + bn complete"""
        rows = [json.loads(x) for x in (ROOT / "data/plain_hand.jsonl").read_text(encoding="utf-8").splitlines() if x.strip()]
        ids = {r["id"] for r in rows}
        hand = json.loads((ROOT / "data/i18n/hand_plain.json").read_text(encoding="utf-8"))
        for lang, m in hand.items():
            if lang == "_":
                continue
            self.assertEqual(set(m) - ids, set(), lang)
            got = json.loads((ROOT / f"android/app/src/main/assets/content/i18n_{lang}.json").read_text(encoding="utf-8"))["p"]
            self.assertEqual({k: got.get(k) for k in m}, m, lang)
        for lang in ("ur", "bn"):
            self.assertEqual(ids - set(hand[lang]), set(), lang)

    def test_start_plan_intros_arrive_whole(self):
        """D-140: a „word" i th source cut th model's answer (day 25: 3 words left i it · hi · ur) · hand intros + fixes = wh th app shows"""
        root = ROOT / "android/app/src/main/assets/content"
        days = next(p for p in json.loads((root / "plans.json").read_text(encoding="utf-8")) if p["id"] == "30tage")["days"]
        hand = json.loads((ROOT / "data/i18n/hand_intro.json").read_text(encoding="utf-8"))
        for lang in "it es pt fr ru id zh ar hi bn ur".split():
            a = json.loads((root / f"i18n_{lang}.json").read_text(encoding="utf-8"))["a"]
            r = [len(a[f"30tage:{i}"]) / len(d["ae"]) for i, d in enumerate(days)]
            mid = sorted(r)[15]
            self.assertEqual([i + 1 for i, x in enumerate(r) if x < mid * .6], [], f"{lang}: cut off")
            for k, t in hand.get(lang, {}).items(): self.assertEqual(a[k], t)
            for old, new in hand["_fix"].get(lang, []):
                self.assertTrue(any(new in t for t in a.values()), f"{lang}: fix no longer hits: {old}")

    def test_hand_fix_and_dup_tail(self):
        tr = load("translate")
        fx = {"*": [["Atschaft: ", ""]], "ar": [["تrier", "ترير"]]}
        self.assertEqual(tr.hand_fix("ar", "في تrier", fx), "في ترير")
        self.assertEqual(tr.hand_fix("it", "Atschaft: Marx ci mostra.", fx), "Marx ci mostra.")
        self.assertEqual(tr.hand_fix("en", "Body. What now, really?\n\nWhat now, really?", fx), "Body. What now, really?")
        self.assertEqual(tr.hand_fix("en", "Short? Short?", fx), "Short? Short?")   # < 16 chars = maybe on purpose

    def test_cli_exit_code(self):
        d, root = fake_tree(["en", "de", "ur"], {})
        r = subprocess.run([sys.executable, str(BIN / "check_langs.py"), str(root)], capture_output=True, text=True)
        self.assertEqual(r.returncode, 1); self.assertIn("ur", r.stdout); d.cleanup()

    def test_untranslated_ui_string_is_refused(self):
        # qa_1116 #11: a new tr() label w/o its i18n "ui" entry = stays EN i that lang
        d, root = fake_tree(["en", "it"], {"i18n_it.json": {"ui": {"Back": "Indietro"}}, "full_it.json": {"v": {"1": "x"}}})
        kt = root / check_langs.SRC / "X.kt"; kt.parent.mkdir(parents=True, exist_ok=True)
        kt.write_text('Text(tr("Zurück", "Back")); Text(tr("Später", "Later"))\n// tr("Kommentar", "Comment") = ignored\n'
                      'Text(tr("Hallo $n", "Hi $n"))')
        p = check_langs.problems(root)
        self.assertEqual(len(p), 1); self.assertIn("1 UI strings", p[0]); self.assertIn("Later", p[0]); d.cleanup()

    def test_untranslated_plan_day_is_refused(self):
        # @1116: Ludditen "Und heute?" bridges (xd) were EN i all 11 langs · ur missed 1 Andacht
        plans = [{"id": "lud", "days": [{"ad": "A0", "xd": "X0"}, {"ad": "A1"}, {}]}]
        d, root = fake_tree(["en", "it"], {"plans.json": plans, "full_it.json": {"v": {"1": "x"}},
                                           "i18n_it.json": {"ui": {}, "a": {"lud:0": "a"}}})
        p = check_langs.problems(root)
        self.assertEqual(len(p), 2)
        self.assertIn("1 Andachten", p[0]); self.assertIn("lud:1", p[0]); self.assertIn("--only a", p[0])
        self.assertIn("1 bridges", p[1]); self.assertIn("lud:0", p[1]); self.assertIn("--only x", p[1]); d.cleanup()

    def test_translate_py_yields_bridges_w_andacht_keys(self):
        tr = load("translate")
        items = list(tr.src_items({"a", "x"}))
        xs = {k for kind, k, *_ in items if kind == "x"}
        self.assertTrue(xs, "plans.json hs no xd bridges anymore?")
        self.assertEqual(xs, check_langs.day_keys(BIN.parent)["x"])

    def test_real_repo_passes(self):
        self.assertEqual(check_langs.problems(BIN.parent), [])

    def test_ship_sh_calls_guard_b4_bump(self):
        # ship = appkit apptool (D-079): omm names th guard i bin/lib.sh · apptool runs SHIP_GUARD b4 th bump
        self.assertIn("SHIP_GUARD=bin/check_langs.py", (BIN / "lib.sh").read_text())
        self.assertIn("appkit/tool/apptool ship", (BIN / "ship.sh").read_text())
        s = (BIN.parent / "appkit/tool/apptool").read_text()
        self.assertLess(s.index("$SHIP_GUARD || exit 1"), s.index('sed -i -E "s/^val appVersion'))


class BookWeb(unittest.TestCase):
    """#646 <web>/b/: evy ¶ id th app can link (BookLink.kt) hs its txt i th chapter file th page fetches"""
    def test_everyVerseInItsChapterFile(self):
        bw = load("book_web")
        with tempfile.TemporaryDirectory() as d:
            n = bw.build(d)
            out = pathlib.Path(d)
            self.assertTrue((out / "index.html").read_text().count("v/${k}.json"), "page fetches th chapter file")
            verses = json.loads((bw.CONTENT / "verses.json").read_text(encoding="utf-8"))
            self.assertEqual(n, len({v["kap"] for v in verses}))
            for v in verses:
                self.assertEqual(v["id"].split(",")[0], v["kap"], f"page derives kap fr th id: {v['id']}")
                self.assertRegex(v["id"], r"^[A-Za-z]?[0-9]{1,2},[0-9]{1,4}$", "same id shape as BOOK_RX + th page's guard")
            k13 = json.loads((out / "v/13.json").read_text(encoding="utf-8"))
            p, sde, sen, de, en = k13["v"]["13,105"]
            self.assertTrue(de.startswith("Wir betrachteten") and en and p)
            moves = json.loads((out / "v/moves.json").read_text(encoding="utf-8"))
            ids = {v["id"] for v in verses}
            self.assertTrue(all(new in ids for new in moves.values()), "old link ➡ a ¶ th still exists")


class Placeholders(unittest.TestCase):
    """qa_1120 (ar shot): "HERE BEGINS CHAPTER %s" ➡ ar "… ٪s" ➡ shown "s٪" · 26 such UI strings i 8 langs"""
    def test_check_langs_flags_lost_placeholder(self):
        d, root = fake_tree(["en", "ar"], {"i18n_ar.json": {"ui": {"Day %d": "اليوم ٪d", "Hi": "مرحبا"}},
                                           "full_ar.json": {"v": {"1,1": "x"}}})
        with d:
            bad = check_langs.problems(root)
        self.assertTrue(any("broken %s/%d" in b for b in bad), bad)

    def test_translate_normalizes_arabic_percent_and_rejects_lost_ones(self):
        tr = load("translate")
        self.assertEqual("الفصل %s", tr.fix_ph("CHAPTER %s", "الفصل ٪s"))
        self.assertEqual("%d / %d", tr.fix_ph("%d of %d", "%d / %d"))
        self.assertIsNone(tr.fix_ph("Day %d", "Tag"))
        self.assertIsNone(tr.fix_ph("(full text only)", "Capítulo %d"))

    def test_foreign_script_in_ui_is_flagged(self):
        """#761: ar tab "My Capital" = "ك资本 الخاص بك" · emoji, Latin, own script = fine"""
        ui = {"My Capital": "ك资本 الخاص بك", "Read": "اقرأ", "Amen ☭ 📖": "آمين ☭ 📖 Kapital", "Start": "Нاчать"}
        foreign = lambda lang, ui: [en for en, t in ui.items() if load("slips").slips(lang, t, "", en)]
        self.assertEqual(["My Capital", "Start"], foreign("ar", ui))
        self.assertEqual([], foreign("zh", {"My Capital": "我的资本 Marx"}))
        self.assertEqual([], foreign("ur", {"Read": "پڑھیں"}))
        self.assertEqual(["Start plan"], foreign("ar", {"Start plan": "시ء الخطة"}), "Korean")

    def test_swapped_order_is_numbered_not_a_crash(self):
        """#761: zh Plans screen crashed since 1.0.0: right placeholders, oth order"""
        tr = load("translate")
        self.assertEqual("到%2$s还有%1$d天", tr.fix_ph("%d days to %s", "到%s还有%d天"))
        self.assertEqual("到%2$s还有%1$d天", tr.fix_ph("%d days to %s", "到%2$s还有%1$d天"))
        self.assertIsNone(tr.fix_ph("%d of %d in %s", "%s: %d/%d"), "which %d is which? ➡ ask again")
        self.assertEqual(check_langs.placeholders("%d days to %s"), check_langs.placeholders("%2$s %1$d"))
        self.assertNotEqual(check_langs.placeholders("%d days to %s"), check_langs.placeholders("%s %d"))
        d, root = fake_tree(["en", "zh"], {"i18n_zh.json": {"ui": {"Day %d": "%d", "Hi": "x", "%d days to %s": "到%s还有%d天"}},
                                           "full_zh.json": {"v": {"1,1": "x"}}})
        with d:
            self.assertTrue(any("broken %s/%d" in b for b in check_langs.problems(root)))


class TranslateDevice(unittest.TestCase):
    """#444: 2 new UI strings waited 1 h on th GPU line ➡ ≤ SMALL/lang = CPU, more = GPU (2m q)"""
    def test_few_strings_go_cpu_many_go_gpu(self):
        tr = load("translate")
        self.assertTrue(tr.pick_cpu([2, 2, 1]))
        self.assertTrue(tr.pick_cpu([tr.SMALL] * 11))
        self.assertFalse(tr.pick_cpu([1, tr.SMALL + 1]))       # 1 big lang (new lang) ➡ GPU
        self.assertFalse(tr.pick_cpu([0, 0]))                  # nothing 2 do ➡ no CPU load either
        self.assertTrue(tr.pick_cpu([300], force_cpu=True))
        self.assertFalse(tr.pick_cpu([1], force_gpu=True))

    def test_cpu_request_has_no_gpu_layers(self):
        tr = load("translate")
        sent = []

        def fake(req, timeout):
            sent.append(json.loads(req.data))
            return io.BytesIO(json.dumps({"response": json.dumps({"k0": "Ciao"})}).encode())
        orig = tr.urllib.request.urlopen
        tr.urllib.request.urlopen = fake
        try:
            for cpu in (True, False):
                tr.CPU = cpu
                self.assertEqual({"Hi": "Ciao"}, tr.ask("m", "http://x/api", "ui", "it", {"Hi": ("Hallo", "Hi")}))
        finally:
            tr.urllib.request.urlopen, tr.CPU = orig, False
        self.assertEqual(0, sent[0]["options"]["num_gpu"])
        self.assertNotIn("num_gpu", sent[1]["options"])


class Reply(io.BytesIO):
    """urlopen() result: json.load() reads it"""
    def __enter__(self): return self
    def __exit__(self, *a): pass


def llm(response, evals=100):
    return Reply(json.dumps({"response": response, "eval_count": evals}).encode())


class Meter(unittest.TestCase):
    def setUp(self):
        tf.METER.reset()

    def ask(self, reply):
        with mock.patch.object(tf.urllib.request, "urlopen", side_effect=reply if isinstance(reply, Exception) else None,
                               return_value=None if isinstance(reply, Exception) else reply), \
                contextlib.redirect_stdout(io.StringIO()) as out:
            try:
                return tf.ask("m", "http://x", "it", {"a": ("Das Kapital.", "")}), out.getvalue()
            except tf.CallFailed as e:
                return e, out.getvalue()

    def test_ok_call_logs_secs_and_toks(self):
        (res, n), out = self.ask(llm(json.dumps({"k0": " Il capitale. "}), evals=42))
        self.assertEqual((res, n), ({"a": "Il capitale."}, 42))
        self.assertIn("⏱", out); self.assertIn("42 tok", out); self.assertRegex(out, r"\d+\.\d+s")
        self.assertEqual((tf.METER.calls, tf.METER.fails, tf.METER.toks, tf.METER.wasted), (1, 0, 42, 0))

    def test_bad_json_counts_its_toks_as_wasted(self):
        # model ran on + never closed th string ➡ 18 min o GPU, 0 usable ➡ must show up
        e, out = self.ask(llm('{"k0": "Il capi', evals=16000))
        self.assertIsInstance(e, tf.CallFailed); self.assertEqual(e.toks, 16000)
        self.assertIn("WASTED", out); self.assertIn("16000", out)
        self.assertEqual((tf.METER.fails, tf.METER.wasted, tf.METER.toks), (1, 16000, 0))
        self.assertIn("1/1 calls failed = 16000 tok", tf.METER.line())

    def test_timeout_counts_secs_only(self):
        e, out = self.ask(TimeoutError("timed out"))
        self.assertIsInstance(e, tf.CallFailed); self.assertEqual(e.toks, 0)
        self.assertEqual((tf.METER.fails, tf.METER.wasted), (1, 0)); self.assertIn("TimeoutError", out)

    def test_meter_line_empty_when_all_ok(self):
        tf.METER.call(1.0, 10, ok=True)
        self.assertEqual(tf.METER.line(), "")

    def test_run_shows_waste_i_progress_line(self):
        with tempfile.TemporaryDirectory() as t, mock.patch.object(tf, "OUT", pathlib.Path(t)), \
                mock.patch.object(tf, "items", return_value=[("v", "1", "Das Kapital.", "")]), \
                mock.patch.object(tf.urllib.request, "urlopen", side_effect=lambda *a, **k: llm('{"k0": "Il cap', 500)), \
                contextlib.redirect_stdout(io.StringIO()) as out:
            tf.run("it", ["v"], "m", "http://x", 0)
        s = out.getvalue()
        self.assertIn("calls failed", s); self.assertIn("wasted", s)
        self.assertEqual(tf.METER.wasted, 1000)   # batch of 1: try 1 + try 2 (no split, no single retry)


class ShowSamples(unittest.TestCase):
    """🐛 @1121 🦠: `--show 5 --langs it es` looked like DE + EN only ➡ evy lang gets its own flagged row"""

    def show(self, langs, n=5):
        de1, de2 = "Die Ware ist ein Ding.", "Das Geld ist Ware."
        with tempfile.TemporaryDirectory() as t, mock.patch.object(tf, "OUT", pathlib.Path(t)), \
                mock.patch.object(tf, "items", return_value=[("v", "1,1", de1, "A commodity is a thing."),
                                                             ("v", "1,2", de2, "Money is a commodity.")]), \
                contextlib.redirect_stdout(io.StringIO()) as out:
            rows = {"it": [{"kind": "v", "k": "1,1", "src": tf.sha(de1), "t": "La merce è una cosa."},
                           {"kind": "v", "k": "1,2", "src": "old", "t": "Il denaro è merce."}],
                    "es": [{"kind": "v", "k": "1,1", "src": tf.sha(de1), "t": "La mercancía es una cosa."}]}
            for lang, xs in rows.items():
                (pathlib.Path(t) / f"{lang}.jsonl").write_text("".join(json.dumps(x) + "\n" for x in xs))
            tf.show(langs, n, seed=1)
        return out.getvalue()

    def test_every_lang_has_own_row_per_sample(self):
        s = self.show(["it", "es"])
        self.assertEqual(s.count("━━"), 2)                 # same 2 samples 4 both langs, not 1 block per lang
        self.assertEqual(s.count("🇩🇪 de:"), 2)
        self.assertIn("🇮🇹 it: La merce è una cosa.", s)
        self.assertIn("🇪🇸 es: La mercancía es una cosa.", s)
        self.assertIn("🇪🇸 es: ❌ not translated", s)       # es lacks 1,2 ➡ says so, not silently skipped

    def test_stale_src_is_marked(self):
        self.assertIn("🇮🇹 it: ⚠️ stale Il denaro", self.show(["it"]))

    def test_no_translations_says_so(self):
        self.assertIn("no translations yet 4 fr", self.show(["fr"]))

    def test_cut_stops_at_a_word(self):
        self.assertEqual(tf.cut("eins zwei drei", 8), "eins …")


align, build = load("align"), load("build")


class FullExport(unittest.TestCase):
    """#727: full_<lang>.json held 81 rows th app nvr shows (headings, tables) + a bare "[161]" ¶ counted as untranslated"""

    def test_only_shown_rows_and_bare_marks_filled(self):
        with tempfile.TemporaryDirectory() as d:
            root = pathlib.Path(d); data, out = root / "data", root / "data/i18n_full"
            out.mkdir(parents=True); a = root / "android/app/src/main/assets/content"; a.mkdir(parents=True)
            rows = [("1,1", "text", "Die Ware."), ("1,2", "table", "20 Ellen"), ("1,3", "meta", "Karl Marx"),
                    ("1,4", "text", "[161]"), ("1,5", "text", "Neu gesetzt.")]
            (data / "verses.jsonl").write_text("".join(json.dumps({"id": i, "kind": k, "de": t, "en": ""}) + "\n" for i, k, t in rows))
            (data / "notes.jsonl").write_text(json.dumps({"kap": "1", "n": "7", "de": "Note.", "en": ""}) + "\n")
            tr = [("v", "1,1", "Die Ware.", "La merce."), ("v", "1,2", "20 Ellen", "20 braccia"), ("v", "1,3", "Karl Marx", "Karl Marx"),
                  ("v", "1,5", "Alt.", "Vecchio."), ("fn", "1:7", "Note.", "Nota.")]
            (out / "it.jsonl").write_text("".join(json.dumps({"kind": k, "k": i, "src": tf.sha(de), "t": t}) + "\n" for k, i, de, t in tr))
            with mock.patch.multiple(tf, ROOT=root, DATA=data, OUT=out), contextlib.redirect_stdout(io.StringIO()) as o:
                tf.export(["it"])
            j = json.loads((a / "full_it.json").read_text())
        self.assertEqual(j["v"], {"1,1": "La merce.", "1,4": "[161]"})   # table + heading out · stale 1,5 out · bare mark in
        self.assertEqual(j["fn"], {"1:7": "Nota."})
        self.assertIn("stale 1 · not shown 2", o.getvalue())


class PlanVersions(unittest.TestCase):
    """🔢 D-042: build.py versions() ➡ any cut change = new ver · old cuts ride along frozen · same cut = no bump"""
    def setUp(self):
        self.d = tempfile.TemporaryDirectory(); self.f = pathlib.Path(self.d.name) / "pv.json"
        self.b = load("build")

    def tearDown(self): self.d.cleanup()

    def plan(self, *days): return [{"id": "p", "days": [{"v": list(d)} for d in days]}]

    def test_first_build_is_v1_no_old(self):
        P = self.b.versions(self.plan(["1,1"], ["1,2"]), self.f)
        self.assertEqual(1, P[0]["ver"]); self.assertNotIn("old", P[0])

    def test_same_cut_no_bump(self):
        self.b.versions(self.plan(["1,1"], ["1,2"]), self.f)
        with contextlib.redirect_stdout(io.StringIO()):
            P = self.b.versions(self.plan(["1,1"], ["1,2"]), self.f)
        self.assertEqual(1, P[0]["ver"])

    def test_recut_bumps_and_keeps_old_frozen(self):
        self.b.versions(self.plan(["1,1"], ["1,2"]), self.f)
        with contextlib.redirect_stdout(io.StringIO()) as out:
            P = self.b.versions(self.plan(["1,1", "1,2"], ["1,3"]), self.f)
        self.assertEqual(2, P[0]["ver"])
        self.assertEqual([["1,1"], ["1,2"]], [d["v"] for d in P[0]["old"]["1"]])
        self.assertIn("v2", out.getvalue())

    def test_real_archive_matches_plans(self):
        """committed archive = th shipped plans.json (forgot 2 commit plan_versions.json ➡ fails)"""
        arch = json.loads((BIN.parent / "data/plan_versions.json").read_text(encoding="utf-8"))
        for p in json.loads((BIN.parent / "data/plans.json").read_text(encoding="utf-8")):
            self.assertEqual(p.get("ver"), len(arch[p["id"]]), p["id"])
            self.assertEqual([d.get("core", d["v"]) for d in p["days"]], [d["v"] for d in arch[p["id"]][-1]["days"]], p["id"])


class PlanContent(unittest.TestCase):
    """📚 D-056 (R5 re-eval @1119): bibel · 30tage · montag fixes stay fixed · Andachten found by verse ids · hand ones win"""
    @classmethod
    def setUpClass(cls):
        root = BIN.parent
        cls.P = {p["id"]: p for p in json.loads((root / "data/plans.json").read_text(encoding="utf-8"))}
        cls.V = {v["id"]: v for v in json.loads((root / "android/app/src/main/assets/content/verses.json").read_text(encoding="utf-8"))}

    def test_every_plan_day_hs_andacht_or_bridge(self):
        for p in self.P.values():
            if p["id"] == "jahr": continue   # pure reading, by design (andacht.py SKIP)
            bare = [i for i, d in enumerate(p["days"]) if not d.get("ad") and not d.get("xd")]
            self.assertFalse(bare, f"{p['id']}: days w/o Andacht + w/o bridge {bare}")

    def test_evy_plan_day_hs_a_teaser_q(self):
        """❓ C7 (D-048 c · bin/tease.py): Stempeluhr 'Tomorrow: …?' = a question, nvr a cut quote"""
        for p in self.P.values():
            if p["id"] == "jahr": continue
            for i, d in enumerate(p["days"]):
                for k in ("qd", "qe"):
                    self.assertTrue(d.get(k, "").endswith("?"), f"{p['id']} day {i + 1}: {k} = {d.get(k)!r}")

    def test_start_plan_questions_are_by_hand(self):
        """D-142: "Wer zahlt die Mutter der Arbeit?" = nobody can answer ➡ evy day a hand question, short, answered by a ¶ o th same day"""
        rows = [json.loads(x) for x in (BIN.parent / "data/teasers_30tage.jsonl").read_text(encoding="utf-8").splitlines() if x.strip()]
        days = self.P["30tage"]["days"]
        self.assertEqual([d["v"][0] for d in days], [a["from"] for a in rows])
        runs = lambda s: {tuple(w[i:i + 4]) for w in [re.findall(r"\w+", s.lower())] for i in range(len(w) - 3)}
        for d, a in zip(days, rows):
            self.assertEqual((a["de"], a["en"]), (d["qd"], d["qe"]))
            for q, intro in ((a["de"], d["ad"]), (a["en"], d["ae"])):   # 4 words i a row = th intro asks it again
                for s in re.findall(r"[^.!?]*\?", intro): self.assertFalse(runs(q) & runs(s), f"{q} ⬄ {s}")
            self.assertIn(a["a"], d["v"], f"{a['de']}: th answer isn't i that day's text")
            for q in (a["de"], a["en"]):
                self.assertLessEqual(len(q), 75, q); self.assertEqual(q.count("?"), 1, q)

    def test_bibel_evy_day_hs_a_bible_ref(self):
        """v1 = 7/10 days w no Bible at all (score.py 'bib' flag)"""
        bib = re.compile(r"Moses|prophet|Bible|Lamb of God|Christian|Revelation|Gospel|Paradise|Eden|Jehovah|original sin|Holy Ghost")
        for i, d in enumerate(self.P["bibel"]["days"]):
            self.assertRegex(" ".join(self.V[v]["en"] for v in d["v"]), bib, f"bibel day {i + 1}")

    def test_30tage_follows_marx_ladder(self):
        kaps = [self.V[d["v"][0]]["kap"] for d in self.P["30tage"]["days"]]
        self.assertLess(kaps.index("12"), kaps.index("13"))   # coop ➡ manufacture ➡ machines
        self.assertLess(kaps.index("22"), kaps.index("23"))   # surplus value ➡ capital, then its general law

    def test_montag_stays_on_th_working_day(self):
        self.assertFalse([d["v"] for d in self.P["montag"]["days"] if self.V[d["v"][0]]["kap"] in ("1", "2", "3")])

    def test_hand_andachten_beat_llm_cache(self):
        hand = [json.loads(l) for l in (BIN.parent / "data/andachten_hand.jsonl").read_text(encoding="utf-8").splitlines() if l.strip()]
        for a in hand:
            d = next((d for d in self.P[a["plan"]]["days"] if d["v"] == a["v"]), None)
            self.assertIsNotNone(d, f"hand Andacht for {a['plan']} {a['v']} matches no day (re-cut?)")
            self.assertEqual(a["de"], d.get("ad"), f"{a['plan']} {a['v']}: LLM Andacht won over th hand one")

    def test_start_plan_intros_are_by_hand(self):
        """D-140: th AI one said 3 days a MONTH for free (8,15: a week) ➡ evy day o th start plan = a hand intro, short, ends w a question"""
        rows = {a["from"]: a for a in map(json.loads, (BIN.parent / "data/intros_30tage.jsonl").read_text(encoding="utf-8").splitlines())}
        days = self.P["30tage"]["days"]
        self.assertEqual([d["v"][0] for d in days], list(rows))
        for d in days:
            a = rows[d["v"][0]]
            self.assertEqual((a["de"], a["en"]), (d["ad"], d["ae"]))
            self.assertLess(len(a["de"]), 420)
            self.assertNotIn("lädt uns Marx ein", a["de"])
        self.assertIn("Woche", rows["8,15"]["de"]); self.assertIn("week", rows["8,15"]["en"])
        self.assertNotRegex(rows["8,15"]["de"] + rows["8,15"]["en"], "Monat|month")


class AlignEn(unittest.TestCase):
    """big round #1/#4: EN reader gaps · DE section titles · ch.1 TOC as body txt"""
    def test_split_en_spreads_sentences_by_de_length(self):
        en = "One short. Two is a bit longer here. Three closes it all off nicely."
        parts = align.split_en(en, [10, 60])
        self.assertEqual(len(parts), 2); self.assertTrue(all(parts))
        self.assertEqual(" ".join(parts), en)
        self.assertEqual(parts[0], "One short.")

    def test_split_en_prefers_paragraph_breaks_and_keeps_1_sentence_each(self):
        parts = align.split_en("A first para. ¶ B second para.", [5, 5])
        self.assertEqual(parts, ["A first para.", "B second para."])
        self.assertEqual(align.split_en("Only one.", [5, 5]), ["Only one.", ""])

    # qa_1116 #12 (7 EN gaps ➡ 0)
    def test_sentence_ends_aftr_closing_quote_not_aftr_mr(self):
        s = align.sentences("He sums up: “long hours.” The report trusts “a manufacture”. Says Mr. Redgrave, fine.", align.SENT)
        self.assertEqual(s, ["He sums up:", "“long hours.”", "The report trusts “a manufacture”.", "Says Mr. Redgrave, fine."])

    def test_too_few_sentences_cut_at_semicolon_then_longest_absatz_wins(self):
        # 23,215/216: short DE heading + body ⬄ 1 EN sentence ➡ body gets it, not th heading
        self.assertEqual(align.split_en("Not so excessive yet here", [19, 121]), ["", "Not so excessive yet here"])
        # 13,107/109: 2 quotes joined by `;” and` ➡ 1 each
        self.assertEqual(align.split_en("“Co-operation of workpeople;” and on the other hand, as “a vast automaton.”", [248, 297]),
                         ["“Co-operation of workpeople;”", "and on the other hand, as “a vast automaton.”"])
        # tables: old rule (all on th 1st)
        self.assertEqual(align.split_en("A | b | c", [5, 50], first=True), ["A | b | c", ""])

    def test_pin_forces_bead_start(self):
        de = ["Kurz.", "Grotesk erscheint dies in Druckereien.", "Jedes Kind muss vorher die Schule besuchen, sagt das Gesetz."]
        en = ["Short, and also a sentence about grotesque things.", "Horribly grotesque in print works.", "Every child must attend school, says the act."]
        pinned = align.align(de, en, pins={1: "Horribly grotesque"})
        self.assertTrue(any(d and d[0] == 1 and e and e[0] == 1 for d, e in pinned), pinned)   # DE 1 starts a bead at EN 1
        self.assertFalse(any(1 in d and d[0] != 1 for d, _ in pinned), pinned)                 # nvr glued 2 DE 0

    def test_toc_dropped(self):
        body = '<h3>Chapter One</h3><p class="toc">Contents</p><p class="index">A. Elementary</p><h3>SECTION 1</h3><p>The wealth'
        out = align.drop_toc(body)
        self.assertNotIn("Elementary", out); self.assertIn("SECTION 1", out)

    def test_heads_build_de_style_titles(self):
        h = align.Heads()
        h.push(3, "Chapter One: Commodities"); h.push(3, "SECTION 3"); h.push(4, "THE FORM OF VALUE OR EXCHANGE VALUE")
        self.assertEqual(h.cur(), ["Commodities", "3. The Form of Value or Exchange Value"])   # chapter = lvl 2 (DE Kap 4/24)
        h.push(5, "A. Elementary Form"); h.push(7, "(a.) The nature [12] of this form")
        self.assertEqual(h.cur()[-1], "a. The nature of this form")
        self.assertEqual(align.title_case("DAY AND NIGHT WORK. THE RELAY SYSTEM"), "Day and Night Work. The Relay System")

    def test_en_sec_titles_innermost_label_match(self):
        V = [{"kap": "1", "sec": "1.3.A.3", "sec_title": "3. Die Äquivalentform",
              "en_head": ["3. The Form of Value", "A. Elementary", "3. The Equivalent form"]},
             {"kap": "15", "sec": "15.IV", "sec_title": "IV. Gleichzeitige Variationen",
              "en_head": ["4. Simultaneous Variations", "B. Increasing intensity"]},
             {"kap": "24", "sec": "24.1", "sec_title": "1. Das Geheimnis", "en_head": ["The Secret of Primitive Accumulation"]},
             {"kap": "2", "sec": "", "sec_title": "", "en_head": []}]
        t = build.en_sec_titles(V)
        self.assertEqual(t[("1", "1.3.A.3")], "3. The Equivalent form")
        self.assertEqual(t[("15", "15.IV")], "IV. Simultaneous Variations")
        self.assertEqual(t[("24", "24.1")], "1. The Secret of Primitive Accumulation")
        self.assertNotIn(("2", ""), t)


ROOT = BIN.parent


def vkey(v):
    return tuple(int(x) for x in v.split("."))


class Notes(unittest.TestCase):
    """notes.py ⬄ ui/Changelog.kt: release body (ship.sh) + page "What's new" both read th in-app changelog"""
    notes = load("notes")

    def test_versions_newest_first_and_semver(self):
        vs = self.notes.versions()
        self.assertGreater(len(vs), 3)
        for v in vs:
            self.assertRegex(v, r"^\d+\.\d+\.\d+$")
        self.assertEqual(vs, sorted(vs, key=vkey, reverse=True))

    def test_evy_release_has_notes(self):
        for v in self.notes.versions():
            self.assertTrue(self.notes.notes(v), f"Release(\"{v}\") parses 2 0 notes ➡ T(\"de\", \"en\") pairs broken?")

    def test_dev_version_reads_base_and_unknown_is_empty(self):
        v = self.notes.versions()[0]
        self.assertEqual(self.notes.notes(f"{v}-dev.1105.1200"), self.notes.notes(v))
        self.assertEqual(self.notes.notes("0.0.0"), [])

    def test_app_version_has_notes(self):
        ver = subprocess.run(["bash", "-c", "source bin/lib.sh; app_version"], cwd=ROOT, capture_output=True, text=True).stdout.strip()
        self.assertIn(ver.split("-")[0], self.notes.versions(), "appVersion wo Release(…) i Changelog.kt ➡ ship.sh refuses")

    def test_unicode_escapes_decode(self):
        for v in self.notes.versions():
            for n in self.notes.notes(v):
                self.assertNotRegex(n, r"\\u[0-9a-fA-F]{4}|\\n", f"{v}: raw escape left i {n!r}")

    def test_cli_html_plain(self):
        v = self.notes.versions()[0]
        r = subprocess.run([sys.executable, str(BIN / "notes.py"), v, "--html", "--plain"], capture_output=True, text=True)
        self.assertEqual(r.returncode, 0)
        items = re.findall(r"<li>(.*?)</li>", r.stdout)
        self.assertEqual(len(items), len(self.notes.notes(v)))
        for i in items:
            self.assertRegex(i, r"^[\w„“\"(&]", f"--plain left a leading emoji: {i!r}")
            self.assertNotRegex(i, r"<(?!/?\w)", "unescaped <")


class ShipDate(unittest.TestCase):
    """bin/ship.sh: ⏳ entry ➡ today's date, pushed, then apptool · i a throw-away repo w a fake apptool (#877)"""
    KT = "android/app/src/main/java/de/strix/marxversion/ui/Changelog.kt"

    def setUp(self):
        d = tempfile.TemporaryDirectory(); self.addCleanup(d.cleanup)
        self.r = pathlib.Path(d.name) / "r"
        for f, t in ((self.KT, 'Release("1.2.10", PENDING, listOf(\n'), ("appkit/tool/apptool", '#!/bin/sh\necho "apptool $* avds=$OMM_AVDS"\n'),
                     ("bin/ship.sh", (BIN / "ship.sh").read_text())):
            (self.r / f).parent.mkdir(parents=True, exist_ok=True)
            (self.r / f).write_text(t); (self.r / f).chmod(0o755)
        self.git("init", "-q", "-b", "main"); self.git("config", "user.name", "t"); self.git("config", "user.email", "t@example.org")
        self.git("add", "."); self.git("commit", "-qm", "x")
        subprocess.run(["git", "init", "-q", "--bare", "-b", "main", str(self.r.parent / "o.git")], check=True)
        self.git("remote", "add", "origin", str(self.r.parent / "o.git")); self.git("push", "-q", "origin", "main")

    def git(self, *a):
        return subprocess.run(["git", *a], cwd=self.r, check=True, capture_output=True, text=True).stdout.strip()

    def ship(self, *a):
        r = subprocess.run(["bash", "bin/ship.sh", *a], cwd=self.r, capture_output=True, text=True)
        return r.returncode, r.stdout, (self.r / self.KT).read_text()

    def test_date_is_set_and_pushed(self):
        rc, out, kt = self.ship("1.2.10")
        self.assertEqual(rc, 0)
        self.assertRegex(kt, r'Release\("1\.2\.10", "\d{4}-\d\d-\d\d", listOf')
        self.assertEqual(self.git("rev-parse", "HEAD"), self.git("ls-remote", "origin", "refs/heads/main").split()[0])
        self.assertIn("apptool ship 1.2.10 avds=omm26,omm35,omm372", out)
        self.assertEqual(self.ship("1.2.10")[0], 0, "again aftr a red run = ok")

    def test_nothing_written_when_not_a_real_ship(self):
        for a in (["-n", "1.2.10"], ["-p"], ["-h"]):
            rc, out, kt = self.ship(*a)
            self.assertEqual((rc, "PENDING" in kt, "apptool ship" in out), (0, True, True), a)
        for a in ([], ["minor"], ["1.3.0"]):                    # another number than th notes'
            rc, out, kt = self.ship(*a)
            self.assertEqual((rc, "PENDING" in kt, "apptool ship" in out), (1, True, False), a)
        (self.r / "new.txt").write_text("x")                    # dirty tree
        self.assertEqual((self.ship("1.2.10")[0], "PENDING" in self.ship("1.2.10")[2]), (1, True))


@unittest.skipUnless(shutil.which("qrencode"), "page() needs qrencode")
class Page(unittest.TestCase):
    """lib.sh page() dry-run: fake apk ➡ th 3 files th app + agents read (no build, no upload)"""

    def test_short_text(self):
        """#877: ≤ 250 words b4 th footer (was ~510 + all old notes folded in) · no "still i this version" line"""
        v = Notes.notes.versions()[0]
        h = (self.render(ver=v)[0] / "index.html").read_text()
        self.assertNotIn("still in this version", h)
        self.assertEqual(h.count("<section"), 1)                # only this version's notes
        self.assertIn('/releases">Older versions', h)
        body = re.sub(r"<[^>]+>", " ", h[h.index("<h1>"):h.index("<footer>")])                # th vampire on top (D-141, ~40 words) isn't counted
        self.assertLessEqual(len(body.split()), 250)
        self.assertIn('href="https://scagent.de/"', h)          # way home

    def test_opens_with_marx(self):
        """D-141: th vampire + its plain sentence stand b4 th app's name, word 4 word as i th app · only on th release page"""
        h = (self.render()[0] / "index.html").read_text()
        top = re.sub(r"</?span[^>]*>", "", h[h.index("<header>"):h.index("<h1>")])
        v = next(v for v in json.loads((ROOT / "android/app/src/main/assets/content/verses.json").read_text(encoding="utf-8")) if v["id"] == "8,9")
        self.assertIn(f"<blockquote>{v['qe']}</blockquote>", top)
        self.assertIn(f"</small>{v['pe']}</p>", top)
        self.assertEqual(h.count('<ul class="ft">') * h[h.index('class="ft"'):].split("</ul>")[0].count("<li>"), 4)
        self.assertNotIn("blockquote>", (self.render("dev")[0] / "index.html").read_text())

    def render(self, chan="stable", ver="0.10.0"):
        d = tempfile.TemporaryDirectory(); self.addCleanup(d.cleanup)
        out = pathlib.Path(d.name); apk = f"OhMyMarx-{ver}.apk"
        (out / apk).write_bytes(b"not really an apk")
        r = subprocess.run(["bash", "-c", 'source bin/lib.sh; page "$@"', "_", str(out), ver, apk, chan],
                           cwd=ROOT, capture_output=True, text=True)
        self.assertEqual(r.returncode, 0, r.stderr)
        return out, ver, apk

    def test_version_json_is_what_update_kt_parses(self):
        out, ver, apk = self.render()
        j = json.loads((out / "version.json").read_text())
        self.assertEqual((j["version"], j["apk"]), (ver, apk))
        self.assertIsInstance(j["code"], int)
        self.assertRegex(j["sha256"], r"^[0-9a-f]{64}$")

    def test_stable_page(self):
        out, ver, apk = self.render()
        h = (out / "index.html").read_text()
        self.assertIn(f'href="{apk}"', h)                      # th page links th apk
        self.assertIn("mailto:omm@scagent.de", h)
        self.assertNotIn("obtainium://", h)                     # no ➕ link (old release notes may still say the word)
        self.assertNotIn("Add to Obtainium", h)
        self.assertIn(f"What’s new in {ver}", h)
        self.assertGreaterEqual(h.count("<h2>"), 3)             # build it yourself · what's new · share
        self.assertNotIn("$(", h)                               # unexpanded shell
        ld = json.loads(re.search(r'<script type="application/ld\+json">(.*?)</script>', h, re.S).group(1))
        self.assertEqual((ld["softwareVersion"], ld["downloadUrl"].rsplit("/", 1)[1]), (ver, apk))
        self.assertIn("<svg", h)                                # QR
        self.assertIn(f"Version: {ver}", (out / "llms.txt").read_text())

    def test_home_mark_is_th_first_thing(self):
        """#867: th amoeba mark (link 2 th front page) stands b4 th title, on both pages"""
        for chan in ("stable", "dev"):
            h = (self.render(chan)[0] / "index.html").read_text()
            m = re.search(r'<header><a class="hm" href="https://scagent\.de/"[^>]*><svg [^>]*>.*?</svg><span>scagent</span></a></header>', h, re.S)
            self.assertTrue(m, chan)
            self.assertLess(m.start(), h.index("<h1>"), chan)

    def test_dev_page(self):
        out, ver, apk = self.render("dev")
        h = (out / "index.html").read_text()
        self.assertIn(f'href="{apk}"', h)
        self.assertIn('name="robots" content="noindex"', h)
        self.assertIn("New in this test build", h)              # #850: says wh's dif fr th release
        self.assertFalse((out / "llms.txt").exists())


class Retag(unittest.TestCase):
    """retag.py: LLM answer cleaned · chip pools at weight ≥ 2 · its NERVT = th app's (logic/Daily.kt)"""
    rt = load("retag")

    def test_clean(self):
        c = self.rt.clean
        self.assertEqual(c({"topics": [{"tag": "lohn", "weight": 3}, {"tag": "geld", "weight": 1}, {"tag": "wert", "weight": 2}]}),
                         {"lohn": 3, "geld": 1}, "max 2")
        self.assertEqual(c({"topics": [{"tag": "nope", "weight": 3}, {"tag": "lohn", "weight": 9}]}), {}, "unknown tag / bad weight dropped")
        self.assertEqual(c({"topics": [{"tag": "lohn", "weight": 1}, {"tag": "lohn", "weight": 2}]}), {"lohn": 2})
        self.assertEqual(c({}), {})

    def test_pools(self):
        rows = [{"de_sha": "a", "tw": {"ausbeutung": 2}}, {"de_sha": "b", "tw": {"kapitalist": 1}}, {"de_sha": "c", "tw": {"arbeitszeit": 3}}]
        p = self.rt.pools(rows)
        self.assertEqual((p["chef"], p["ueberstunden"], p["lohn"]), (1, 1, 0))
        self.assertEqual(self.rt.pools(rows, quoted={"c"})["chef"], 0)

    def test_peek_spreads_quoted_and_skips_moved_text(self):
        verses = [{"id": f"8,{i}", "de": f"t{i}"} for i in range(6)]
        rows = [{"id": v["id"], "de_sha": self.rt.de_sha(v["de"]), "tw": {"arbeitszeit": 2}} for v in verses]
        rows[5]["de_sha"] = "moved"                                  # text changed since retag ➡ skip
        scores = [{"id": v["id"], "quote_de": f"q{i}"} for i, v in enumerate(verses)]
        scores[1]["quote_de"] = " "                                  # no quote ➡ app can't show it
        p = self.rt.peek(rows, verses, scores, 2)
        self.assertEqual([vid for vid, _ in p["ueberstunden"]], ["8,0", "8,3"], "pool 0 2 3 4 ➡ spread")
        self.assertEqual(p["chef"], [])

    def test_nervt_matches_app(self):
        kt = (BIN.parent / "android/app/src/main/java/de/strix/marxversion/logic/Daily.kt").read_text()
        block = kt.split("val NERVT = linkedMapOf(", 1)[1].split("\n)", 1)[0]
        app = {k: re.findall(r'"(\w+)"', v) for k, v in re.findall(r'"(\w+)" to listOf\(([^)]*)\)', block)}
        self.assertEqual(app, self.rt.NERVT)
        self.assertTrue(all(t in self.rt.TAGS for ts in app.values() for t in ts))


class PlanParts(unittest.TestCase):
    """🎯 D-133: start plan = ~10 min a day · 1 plan 1st, 3 more, then th rest"""
    @classmethod
    def setUpClass(cls):
        root = BIN.parent
        cls.b = load("build")
        cls.P = json.loads((root / "data/plans.json").read_text(encoding="utf-8"))
        cls.V = {v["id"]: v for v in json.loads((root / "android/app/src/main/assets/content/verses.json").read_text(encoding="utf-8"))}

    def words(self, d): return sum(len(self.V[i]["de"].split()) for i in d["v"])

    def test_start_plan_parts_take_8_to_10_minutes(self):
        s = self.P[0]
        self.assertEqual(s["id"], self.b.START)
        for cut in [s["days"], *s["old"].values()]:
            self.assertEqual([i for i, d in enumerate(cut) if i and not self.b.PART[0] <= self.words(d) <= self.b.PART[1]], [])
            self.assertTrue(5 * self.b.WORDS_MIN <= self.words(cut[0]) <= self.b.PART[1], "day 1 = a short start (D-134)")
            ids = [i for d in cut for i in d["v"]]
            self.assertEqual(len(ids), len(set(ids)), "no ¶ on 2 days")
            for d in cut[1:]:
                self.assertLessEqual(set(d["core"]), set(d["v"]), "th picked ¶ r still there")

    def test_day_1_opens_with_the_vampire(self):
        """D-134: th 1st ¶ a new reader sees · was 8,1 + th A—B lines, whose drawing isn't shown"""
        for cut in [self.P[0]["days"], *self.P[0]["old"].values()]:
            self.assertEqual(cut[0]["v"], ["8,9", "8,10", "8,11", "8,12", "8,13", "8,14"])
            self.assertIn("vampire-like", self.V[cut[0]["v"][0]]["en"])
            self.assertTrue(cut[0]["ad"], "its Andacht is still found")

    def test_day_3_opens_at_the_top_of_its_section(self):
        """D-136: was 8,41 "William Wood, 9 years old", who asks him stands i 8,40"""
        for cut in [self.P[0]["days"], *self.P[0]["old"].values()]:
            self.assertEqual(cut[2]["v"][:4], ["8,38", "8,39", "8,40", "8,41"])
            self.assertTrue(cut[2]["ad"], "its Andacht is still found")

    def test_leads_glued(self):
        r = lambda i, kind, de, en: {"id": i, "kap": i.split(",")[0], "kind": kind, "de": de, "en": en}
        V = [r("13,107", "text", "a", "a"), r("13,108", "meta", "andrerseits als", ""), r("13,109", "text", '"einen', "on th oth hand")]
        with mock.patch.object(self.b, "LEADS", ("13,108",)):
            got = self.b.leads(V)
            self.b.glue(V[2], got["13,109"])
            self.assertEqual((V[2]["de"], V[2]["ld"], V[2]["en"], V[2].get("le")), ('andrerseits als "einen', 16, "on th oth hand", None))
            self.assertEqual(self.b.gaps(V), {})
            V[2]["kind"] = "table"
            with self.assertRaises(SystemExit): self.b.leads(V)

    def test_leads_in_every_language(self):
        lead = self.b.leads([json.loads(l) for l in open(BIN.parent / "data/verses.jsonl", encoding="utf-8")])
        for lang in tf.LANGS:
            full = json.loads((BIN.parent / f"android/app/src/main/assets/content/full_{lang}.json").read_text(encoding="utf-8"))["v"]
            cache = tf.load(lang)
            for k, v in lead.items():
                self.assertTrue(full[k].startswith(cache["v", v["id"]]["t"]), (lang, k, full[k][:60]))

    def test_fill_begin(self):
        T = [{"id": f"1,{i}", "kap": "1", "de": "w " * 100} for i in range(1, 7)]
        got = self.b.fill([{"v": ["1,2", "1,3"]}, {"v": ["1,6"]}], T, part=(400, 500), begin={0: "1,3"})
        self.assertEqual([d["v"] for d in got], [["1,3", "1,4", "1,5"], ["1,6"]])
        self.assertEqual(got[0]["core"], ["1,2", "1,3"])

    def test_gaps_mark_what_the_app_leaves_out(self):
        """D-135: caption + table = 1 table · `=` = a formula · titles + Part heads = nothing left out · EN side empty = no EN mark"""
        r = lambda i, kind, de, en="x": {"id": i, "kap": i.split(",")[0], "kind": kind, "de": de, "en": en}
        V = [r("V1,1", "meta", "Vorwort"), r("V1,2", "text", "a"), r("V1,3", "meta", "London, 1867"),
             r("1,1", "text", "a"), r("1,2", "meta", "Caption"), r("1,3", "table", "1 | 2"),
             r("1,4", "text", "b"), r("1,5", "table", "M= | V", ""),
             r("1,6", "text", "c"), r("1,7", "meta", "Dritter Abschnitt Die Produktion"), r("2,1", "table", "1 | 2")]
        self.assertEqual(self.b.gaps(V), {"1,1": {"gap": "t", "gape": "t"}, "1,4": {"gap": "l", "gape": ""}})

    def test_no_part_of_any_plan_over_10_minutes(self):
        self.assertEqual([(p["id"], i) for p in self.P for i, d in enumerate(p["days"]) if self.words(d) > 10 * self.b.WORDS_MIN], [])

    def test_one_then_three_then_the_rest(self):
        locks = [p.get("lock") for p in self.P]
        self.assertIsNone(locks[0])
        self.assertEqual(locks[1:4], [{"days": 7}] * 3)
        self.assertEqual(locks[4:], [{"days": 21, "plans": 1}] * (len(self.P) - 4))

    def test_fill_stays_in_the_chapter_and_off_other_days(self):
        T = [{"id": f"{k},{i}", "kap": k, "de": "w " * 100} for k in ("1", "2") for i in range(1, 7)]
        got = self.b.fill([{"v": ["1,5"], "ad": "x"}, {"v": ["1,2"]}], T, part=(300, 400))
        self.assertEqual([d["v"] for d in got], [["1,4", "1,5", "1,6"], ["1,1", "1,2", "1,3"]])
        self.assertEqual((got[0]["core"], got[0]["ad"]), (["1,5"], "x"))


class GpuNight(unittest.TestCase):
    """bin/gpu_night.sh w a stub nvidia-smi (24 GB free) · 1122: translate.py hd git mode 644 ➡ exit 126 i 0 min, log still said 'commit'"""

    def run_job(self, body):
        with tempfile.TemporaryDirectory() as d:
            stub = pathlib.Path(d) / "nvidia-smi"
            stub.write_text('#!/bin/sh\ncase "$*" in *memory.total*) echo 24564;; esac\n'); stub.chmod(0o755)
            job = pathlib.Path(d) / "job.py"; job.write_text(body); job.chmod(0o644)  # no +x, like 1122
            env = {"PATH": f"{d}:/usr/bin:/bin", "GPU_NEED_MB": "1", "HOME": d}
            p = subprocess.run(["bash", str(BIN / "gpu_night.sh"), str(job)], env=env, capture_output=True, text=True, timeout=120)
            return p.returncode, p.stdout

    def test_py_job_wo_exec_bit_runs(self):
        rc, out = self.run_job("print('hello fr job')\n")
        self.assertIn("hello fr job", out)
        self.assertIn("✔️ job exit 0", out)

    def test_failed_job_says_nothing_2_commit(self):
        rc, out = self.run_job("raise SystemExit(3)\n")
        self.assertNotEqual(rc, 0)
        self.assertIn("❌ job exit 3", out)
        self.assertNotIn("commit + deploy", out)
        self.assertIn("nothing new 2 commit", out)

    def test_deadline_alr_past_today_means_tomorrow(self):
        # review_1225: run at 22:00 w GPU_UNTIL 08:00 = "today 08:00" = 14 h ago ➡ gave up at th 1st busy check
        with tempfile.TemporaryDirectory() as d:
            (pathlib.Path(d) / "nvidia-smi").write_text(
                '#!/bin/sh\ncase "$*" in *memory.total*) echo 24564;; *compute-apps*) echo "python, 24000";; esac\n')
            (pathlib.Path(d) / "sleep").write_text('#!/bin/sh\necho "SLEPT $1"\nkill $PPID\n')   # th wait = proof enough, don't sit it out
            for f in ("nvidia-smi", "sleep"):
                (pathlib.Path(d) / f).chmod(0o755)
            job = pathlib.Path(d) / "job.py"; job.write_text("print('ran')\n")
            past = subprocess.run(["date", "-d", "2 minutes ago", "+%H:%M"], capture_output=True, text=True).stdout.strip()
            env = {"PATH": f"{d}:/usr/bin:/bin", "GPU_NEED_MB": "20000", "GPU_UNTIL": past, "HOME": d}
            p = subprocess.run(["bash", str(BIN / "gpu_night.sh"), str(job)], env=env, capture_output=True, text=True, timeout=60)
            self.assertIn("SLEPT 300", p.stdout, p.stdout + p.stderr)
            self.assertNotIn("gave up", p.stdout)
            self.assertNotIn("ran", p.stdout.replace("nothing ran", ""))


class KotlinStrings(unittest.TestCase):
    """bin/ktstr.py · review_1225: th old 1-liner (unicode_escape ➡ latin-1) died on any escape above U+00FF"""

    def test_escapes(self):
        u = load("ktstr").unescape
        self.assertEqual(u(r'Seite %d \u2014 \"Kapital\"'), 'Seite %d — "Kapital"')
        self.assertEqual(u(r"a\nb\tc \\ \$x"), "a\nb\tc \\ $x")
        self.assertEqual(u(r"\uD83D\uDE00 ok"), "😀 ok", "emoji written as 2 halves")
        self.assertEqual(u("ä ☭ plain"), "ä ☭ plain")
        self.assertEqual(u(r"\q"), r"\q", "unknown escape stays as written")
        with self.assertRaises(UnicodeEncodeError):       # th trap th old code sat in
            bytes(r"\u2014", "utf-8").decode("unicode_escape").encode("latin-1")

    def test_check_langs_survives_a_high_escape_in_a_ui_string(self):
        d, root = fake_tree(["de", "en"], {})
        self.addCleanup(d.cleanup)
        kt = root / check_langs.SRC / "X.kt"; kt.parent.mkdir(parents=True, exist_ok=True)
        kt.write_text('val a = tr("Seite \\u2014 %d", "Page \\u2014 %d")\n', encoding="utf-8")
        self.assertIn("Page — %d", check_langs.ui_keys(root))


class PublishHook(unittest.TestCase):
    """lib.sh publish_done w stub ssh / rsync / python3 (nothing leaves th box) · review_1225"""

    def run_hook(self, book_web_ok=True, rsync_b_ok=True):
        d = tempfile.TemporaryDirectory(); self.addCleanup(d.cleanup)
        root = pathlib.Path(d.name); stub = root / "stub"; stub.mkdir(); tmp = root / "tmp"; tmp.mkdir()
        log = root / "calls.log"
        (stub / "ssh").write_text(f'#!/bin/sh\necho "ssh $*" >> {log}\n')
        (stub / "rsync").write_text(f'#!/bin/sh\necho "rsync $*" >> {log}\n'
                                    + ('' if rsync_b_ok else 'case "$*" in */b/) exit 23;; esac\n'))
        (stub / "python3").write_text('#!/bin/sh\n' + ('' if book_web_ok else 'case "$1" in bin/book_web.py) mkdir -p "$3/v"; echo half > "$3/v/1.json"; exit 1;; esac\n')
                                      + f'exec {sys.executable} "$@"\n')
        for f in stub.iterdir():
            f.chmod(0o755)
        env = {"PATH": f"{stub}:/usr/bin:/bin", "TMPDIR": str(tmp), "HOME": str(root)}
        r = subprocess.run(["bash", "-ec", "source bin/lib.sh; publish_done x ''; echo AFTER"], cwd=ROOT, env=env, capture_output=True, text=True)
        return r, (log.read_text() if log.exists() else ""), list(tmp.iterdir())

    def test_all_fine(self):
        r, calls, left = self.run_hook()
        self.assertEqual((r.returncode, r.stderr, left), (0, "", []))
        self.assertRegex(calls, r"rsync -rc .*/b/\n"); self.assertNotIn("/k", calls, "circle page went w th chat (#831)")

    def test_broken_book_build_is_not_uploaded(self):
        r, calls, left = self.run_hook(book_web_ok=False)
        self.assertIn("keeps its old files", r.stderr)
        self.assertNotIn("/b/\n", calls, "th half-written dir must stay here")
        self.assertEqual((r.returncode, left), (0, []), "ship goes on · temp dir gone")

    def test_failed_upload_is_said_and_the_ship_goes_on(self):
        r, calls, left = self.run_hook(rsync_b_ok=False)
        self.assertIn("AFTER", r.stdout, "set -e must not end th ship here: th apk is live alr")
        self.assertIn("not uploaded", r.stderr); self.assertIn("bin/ship.sh -p", r.stderr)
        self.assertEqual(left, [], "temp dir gone (was left behind)")


class CutFiles(unittest.TestCase):
    """bin/jsonl.py · review_1225: a run killed mid-line ➡ th nxt start died on it · a rebuild cut mid-write = half a file"""

    def setUp(self):
        d = tempfile.TemporaryDirectory(); self.addCleanup(d.cleanup)
        self.dir = pathlib.Path(d.name); self.f = self.dir / "x.jsonl"; self.j = load("jsonl")

    def quiet(self, fn, *a):
        with contextlib.redirect_stderr(io.StringIO()) as e:
            return fn(*a), e.getvalue()

    def test_a_cut_last_line_costs_only_itself(self):
        whole = '{"id": "1,1", "t": "ä"}\n'.encode()
        cut = '{"id": "1,2", "t": "für'.encode()[:-2]                       # ends inside th ü
        self.f.write_bytes(whole + cut)
        with self.assertRaises(ValueError):                                 # th old way 2 read it
            [json.loads(l) for l in open(self.f, encoding="utf-8")]
        got, said = self.quiet(self.j.rows, self.f)
        self.assertEqual([r["id"] for r in got], ["1,1"]); self.assertIn("cut off", said)
        self.assertEqual(self.f.read_bytes(), whole + cut, "reading nvr changes th file (anoth tool may be writing it)")
        with self.j.append(self.f) as o:
            o.write('{"id": "1,2"}\n')
        self.assertEqual([r["id"] for r in self.j.rows(self.f)], ["1,1", "1,2"])

    def test_a_whole_last_line_without_newline_is_kept(self):
        self.f.write_text('{"id": 1}\n{"id": 2}')
        with self.j.append(self.f) as o:
            o.write('{"id": 3}\n')
        self.assertEqual([r["id"] for r in self.j.rows(self.f)], [1, 2, 3])

    def test_a_broken_line_in_the_middle_stays_loud(self):
        for txt in ('{"id": 1}\n{"id"\n{"id": 3}\n', '{"id": 1}\n{"id"\n'):
            self.f.write_text(txt)
            with self.assertRaises(ValueError):
                self.j.rows(self.f)

    def test_missing_and_empty(self):
        self.assertEqual(self.j.rows(self.f), [])
        with self.j.append(self.f) as o:
            o.write("")
        self.assertEqual(self.j.rows(self.f), [])

    def test_swap_all_or_nothing(self):
        a, b = self.dir / "a", self.dir / "b"
        a.write_text("old a"); b.write_text("old b")
        with self.assertRaises(UnicodeEncodeError):                         # th 2nd file can't be written (= full disk)
            self.j.swap({a: "new a", b: "\ud800"})
        self.assertEqual((a.read_text(), b.read_text()), ("old a", "old b"))
        self.assertEqual(sorted(p.name for p in self.dir.iterdir()), ["a", "b"], "no .tmp left")
        self.j.swap({a: "new a", b: "new b"})
        self.assertEqual((a.read_text(), b.read_text()), ("new a", "new b"))

    def test_score_goes_on_after_a_cut_run(self):
        s = load("score")
        (self.dir / "data").mkdir()
        (self.dir / "data/verses.jsonl").write_text("".join(json.dumps(
            {"id": i, "kind": "text", "kap": "1", "sec_title": "", "de": "txt", "en": "txt"}) + "\n" for i in ("1,1", "1,2")))
        self.f.write_text('{"id": "1,1"}\n{"id": "1,2", "qu')
        with mock.patch.object(s, "ROOT", self.dir), mock.patch.object(s, "OUT", self.f), mock.patch.object(sys, "argv", ["score.py"]), \
             mock.patch.object(s, "ask", lambda *a: {"quote_de": "txt", "juice": 1, "difficulty": 1, "tags": []}):
            self.quiet(s.main)
        self.assertEqual([json.loads(l)["id"] for l in self.f.read_text().splitlines()], ["1,1", "1,2"])

    def test_split_remap_only_hands_back_text(self):
        """split.main writes it i 1 swap w de.jsonl ➡ a cut can't leave th ids moved i half o th files"""
        sp = load("split")
        (self.dir / "i18n_full").mkdir()
        rank, full = self.dir / "rank.jsonl", self.dir / "i18n_full/it.jsonl"
        rank.write_text('{"group": "1", "star": ["15,40"], "roast": []}\n')
        full.write_text('{"kind": "v", "k": "15,40"}\n{"kind": "fn", "k": "15,40"}\n')
        b4 = rank.read_text(), full.read_text()
        got = sp.remapped({"15,40": "15,1"}, self.dir)
        self.assertEqual((rank.read_text(), full.read_text()), b4)
        self.assertEqual(json.loads(got[rank])["star"], ["15,1"])
        self.assertEqual([json.loads(l)["k"] for l in got[full].splitlines()], ["15,1", "15,40"])


class Andacht(unittest.TestCase):
    """bin/andacht.py · review_1225: `--plans X --redo` wiped evy oth plan's Andachten (hours o GPU) b4 it wrote 1 line"""
    ROWS = [{"plan": "vampir", "day": 0, "v": ["1,1"], "de": "a", "en": "a"},
            {"plan": "30tage", "day": 0, "v": ["1,2"], "de": "b", "en": "b"},
            {"plan": "30tage", "day": 1, "v": ["1,3"], "de": "c", "en": "c"}]

    def test_redo_drops_only_the_chosen_plans(self):
        a = load("andacht")
        self.assertEqual(a.kept(self.ROWS, ["vampir"], redo=True), self.ROWS[1:])
        self.assertEqual(a.kept(self.ROWS, ["vampir", "30tage"], redo=True), [])
        self.assertEqual(a.kept(self.ROWS, None, redo=True), [])            # --redo alone = all o them, as b4
        self.assertEqual(a.kept(self.ROWS, ["vampir"], redo=False), self.ROWS)

    def test_redo_one_plan_end_to_end(self):
        a = load("andacht")
        with tempfile.TemporaryDirectory() as d:
            root = pathlib.Path(d); (root / "data").mkdir()
            (root / "data/verses.jsonl").write_text("".join(json.dumps({"id": i, "de": "txt " + i}) + "\n" for i in ("1,1", "1,2", "1,3")))
            (root / "data/plans.json").write_text(json.dumps([
                {"id": "vampir", "tde": "Vampir", "days": [{"v": ["1,1"]}]},
                {"id": "30tage", "tde": "30 Tage", "days": [{"v": ["1,2"]}, {"v": ["1,3"]}]}]))
            out = root / "data/andachten.jsonl"
            out.write_text("".join(json.dumps(x) + "\n" for x in self.ROWS))
            asked = []
            with mock.patch.object(a, "ROOT", root), mock.patch.object(a, "OUT", out), \
                 mock.patch.object(a, "ask", lambda m, p, u: asked.append(p) or {"de": "NEU", "en": "NEW"}), \
                 mock.patch.object(sys, "argv", ["andacht.py", "--plans", "vampir", "--redo"]), contextlib.redirect_stderr(io.StringIO()):
                a.main()
            got = [json.loads(l) for l in out.read_text().splitlines()]
            self.assertEqual(len(asked), 1, "only th 1 vampir day is written again")
            self.assertEqual([(x["plan"], x["day"], x["de"]) for x in got], [("30tage", 0, "b"), ("30tage", 1, "c"), ("vampir", 0, "NEU")])
            self.assertFalse(out.with_name(out.name + ".tmp").exists())


class VoiceUp(unittest.TestCase):
    """bin/voice_up.py (D-090): audio's packs ckd w th app's own rules b4 upload · local 'host' (PUBLISH_HOST empty)"""

    def setUp(self):
        self.vu = load("voice_up")
        self.d = tempfile.TemporaryDirectory(); root = pathlib.Path(self.d.name)
        self.content = root / "content"; self.content.mkdir()
        (self.content / "verses.json").write_text(json.dumps([{"id": "8,9", "qd": "Die Ware."}, {"id": "V1,2", "qd": "Vorwort."}]))
        (self.content / "plans.json").write_text(json.dumps([{"id": "30tage", "days": [{"ad": "Heute: Ware."}]}]))
        self.packs = root / "packs"; self.packs.mkdir()

    def tearDown(self):
        self.d.cleanup()

    def pack(self, entries=None, sha=None, text="Die Ware."):
        import hashlib, zipfile
        items = {"q:8,9": {"f": "0123456789abcdef.opus", "sec": 2.0, "sha": self.vu.sha12(text)},
                 "a:30tage:0": {"f": "0123456789abcdef.opus", "sec": 3.0, "sha": self.vu.sha12("Heute: Ware.")}}
        z = self.packs / "omm_de.zip"
        with zipfile.ZipFile(z, "w", zipfile.ZIP_STORED) as zf:
            zf.writestr("index.json", json.dumps({"v": 1, "persona": "omm", "lang": "de", "items": items}))
            for n, b in (entries or {"0123456789abcdef.opus": b"op"}).items():
                zf.writestr(n, b)
        b = z.read_bytes()
        (self.packs / "manifest.json").write_text(json.dumps({"v": 1, "base": self.vu.BASE, "packs": [
            {"persona": "omm", "lang": "de", "file": z.name, "bytes": len(b), "sha256": sha or hashlib.sha256(b).hexdigest()}]}))

    def test_good_pack_passes_and_names_th_missing_langs(self):
        self.pack()
        err, warn, rows = self.vu.check(self.packs, self.content)
        self.assertEqual(err, [])
        self.assertEqual(len(rows), 1); self.assertIn("100% fresh", rows[0])
        self.assertTrue(any("no pack 4 en" in w for w in warn))

    def test_sha256_mismatch_and_zip_slip_are_errors(self):
        self.pack(sha="0" * 64)
        self.assertTrue(any("sha256" in e for e in self.vu.check(self.packs, self.content)[0]))
        self.pack(entries={"0123456789abcdef.opus": b"op", "../evil.opus": b"x"})
        self.assertTrue(any("odd entries" in e for e in self.vu.check(self.packs, self.content)[0]))

    def test_stale_txt_warns(self):
        self.pack(text="old cut")
        err, warn, rows = self.vu.check(self.packs, self.content)
        self.assertEqual(err, [])
        self.assertTrue(any("1/2 clips match" in w for w in warn))

    @unittest.skipUnless(shutil.which("rsync"), "no rsync (CI image)")
    def test_upload_needs_yes_4_a_new_public_dir_and_puts_manifest(self):
        self.pack()
        web = pathlib.Path(self.d.name) / "web" / "voice"
        with contextlib.redirect_stderr(io.StringIO()), contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(self.vu.upload(self.packs, "", str(web), yes=False), 2)
            self.assertFalse(web.exists())
            self.assertEqual(self.vu.upload(self.packs, "", str(web), yes=True), 0)
        self.assertEqual(sorted(p.name for p in web.iterdir()), ["manifest.json", "omm_de.zip"])


class Fractions(unittest.TestCase):
    """#424: MEW `2<SUP>1</SUP>/2` = 2½ · th old tag strip wrote "21/2" (audio found it i th voice rejects)"""
    def test_self_check(self):
        with contextlib.redirect_stdout(io.StringIO()): load("frac").test()

    def test_split_clean_keeps_the_fraction(self):
        split = load("split")
        raw = 'In ihnen sind 2<FONT SIZE="-1"><SUP>1</FONT></SUP>/<FONT SIZE=2>2</FONT> Arbeitstage, 13<SUP>1</SUP>/3 Stunden'
        self.assertEqual(split.clean(raw), "In ihnen sind 2½ Arbeitstage, 13⅓ Stunden")

    def test_data_has_no_ocr_fractions_left(self):
        """evy <SUP>n</SUP>/d i th raw html shows as a glyph i de.jsonl (none fell back 2 "21/2")"""
        frac = load("frac")
        raw = sum(len(frac.RAW.findall(p.read_text(encoding="utf-8"))) for p in (ROOT / "data" / "raw" / "de").glob("me23_*.htm"))
        if not raw: self.skipTest("no raw html")
        de = (ROOT / "data" / "de.jsonl").read_text(encoding="utf-8") + (ROOT / "data" / "notes_de.jsonl").read_text(encoding="utf-8")
        self.assertGreater(len(frac.TOKEN.findall(de)), 200)
        self.assertNotIn("21/2 Arbeitstage", de)


class SecTitles(unittest.TestCase):
    """#610 (v1_checks ⓪): mlwerke closes </A> 1 char early i Kap 1.2 ("…Arbei</A>t") + 2 src typos ➡ split.py fixes at th src"""
    def test_data_titles_whole(self):
        de = ROOT / "data" / "de.jsonl"
        if not de.exists(): self.skipTest("no data")
        titles = {json.loads(l)["sec_title"] for l in de.read_text(encoding="utf-8").splitlines() if l.strip()}
        for want in ("2. Doppelcharakter der in den Waren dargestellten Arbeit",
                     "1. Die zwei Faktoren der Ware: Gebrauchswert und Wert (Wertsubstanz, Wertgröße)",
                     "4. Das Ganze der einfachen Wertform"):
            self.assertIn(want, titles)
        self.assertFalse([t for t in titles if t.endswith(" Arbei")])


class BookJobs(unittest.TestCase):
    """#450 · D-097: whole-book DE jobs 4 audio · read-aloud lexicon · ids = reader verse ids · sha = quote-clip rule"""
    def test_read_aloud(self):
        b = load("book_jobs")
        for raw, want in [
            ("gleich 3 Pfd.St. 17 sh. 10½ d. Die Waren", "gleich 3 Pfund Sterling 17 Schilling 10 einhalb Pence. Die Waren"),
            ("an ¹⁄₁₅ usw. Pfund Gold", "an 1 Fünfzehntel und so weiter Pfund Gold"),
            ("d.h. die Ware [12] ist z. B. 2⅔ Ellen", "das heißt die Ware ist zum Beispiel 2 zwei Drittel Ellen"),
            ("W - G - W. G - W - G' ist", "W, G, W. G, W, G' ist"),
            ("narratur! ⟨Über dich⟩ (Buch II)", "narratur! (Über dich) (Buch 2)"),
            ("Text ⟨siehe Band 13, S. 8-10⟩, weiter", "Text, weiter"),
        ]:
            self.assertEqual(b.read_aloud(raw), want)

    def test_read_aloud_en(self):
        b = load("book_jobs")
        for raw, want in [
            ("worth £3 17s. 10 1/2d. In this way", "worth 3 pounds 17 shillings 10 and a half pence. In this way"),
            ("from 1 ½d. to ¾d., i.e. 10 lbs tea &c. [12]", "from 1 and a half pence to three quarters pence, that is 10 pounds tea et cetera"),
            ("8/10ths of 20 yds; 80/52 = 153 11/13%", "8 tenths of 20 yards; 80/52 = 153 11/13%"),   # odd denominators = math, left
            ("C—M—C. M — C — M' in Book II, the 1840s", "C, M, C. M, C, M' in Book 2, the 1840s"),
        ]:
            self.assertEqual(b.read_aloud_en(raw), want)

    def test_jobs_en(self):
        b = load("book_jobs")
        chs = b.build(None, "en")
        rows = [r for c in chs for r in c["rows"]]
        self.assertEqual(len(chs), 31)
        self.assertEqual({r["lang"] for r in rows}, {"en"})
        self.assertEqual(rows[0]["text"], "Preface to the First German Edition")
        self.assertIn("Chapter 1. Commodities", [r["text"] for r in rows])
        de_ids = [r["id"] for c in b.build() for r in c["rows"]]
        self.assertEqual(len([i for i in (r["id"] for r in rows) if i not in de_ids]), 0, "EN ids ⊂ DE ids (same reader verses)")
        txt = "".join(r["text"] for r in rows)
        for bad in ("[1", "£", "½", "&c", "i.e.", "Mr.", " lbs"):
            self.assertNotIn(bad, txt, bad)

    def test_jobs_cover_the_book(self):
        b = load("book_jobs")
        chs = b.build()
        verses = json.loads((ROOT / "android/app/src/main/assets/content/verses.json").read_text(encoding="utf-8"))
        ids = [r["id"] for c in chs for r in c["rows"] if "," in r["id"]]
        spoken = [v for v in verses if b.read_aloud(v["de"])]
        self.assertEqual(ids, [f"b:{v['id']}" for v in spoken], "1 job per reader verse, book order")
        self.assertEqual(len(verses) - len(spoken), 5, "footnote-only ¶ (13,214 '[256]' …) = no job (audio #473)")
        self.assertNotIn("", [r["text"] for c in chs for r in c["rows"]])
        self.assertEqual(len(chs), 31)
        first = next(r for r in chs[0]["rows"] if r["id"] == f"b:{verses[0]['id']}")
        self.assertEqual(first["sha"], hashlib.sha1(verses[0]["de"].encode()).hexdigest()[:12])
        txt = "".join(r["text"] for c in chs for r in c["rows"])
        for bad in ("[1]", "⟨", "Pfd.St.", " sh.", "d.h.", "z.B.", "usw.", "½", "⁄"):
            self.assertNotIn(bad, txt, bad)

    def test_section_headings(self):
        """🦠 @1205: headings read aloud w their number · 1 per section, right b4 its 1st ¶"""
        b = load("book_jobs")
        self.assertEqual(b.head_aloud("1. Die zwei Faktoren der Ware: Gebrauchswert und Wert(Wertsubstanz, Wertgröße)"),
                         "Eins. Die zwei Faktoren der Ware: Gebrauchswert und Wert (Wertsubstanz, Wertgröße).")
        self.assertEqual(b.head_aloud("2. Doppelcharakter der in den Waren dargestellten Arbei"),
                         "Zwei. Doppelcharakter der in den Waren dargestellten Arbeit.")
        self.assertEqual(b.head_aloud("a) Gehalt der relativen Wertform"), "a. Gehalt der relativen Wertform.")
        rows = b.build()[6]["rows"]   # Kap 1
        ids = [r["id"] for r in rows]
        self.assertEqual(ids[:3], ["b:1:t", "b:1:s1.1", "b:1,1"])
        heads = [r for c in b.build() for r in c["rows"] if ":s" in r["id"]]
        self.assertGreater(len(heads), 80)
        self.assertEqual(len(heads), len({r["id"] for r in heads}), "1 heading per section")


class BookPack(unittest.TestCase):
    """D-097: rendered wavs ➡ 1 zip per chapter (quote-pack fmt) + manifest · flagged / stale / missing = gap, nvr a wrong clip"""
    def test_chapter_zip_and_manifest(self):
        bp = load("book_pack")
        with tempfile.TemporaryDirectory() as d:
            d = pathlib.Path(d); sd = d / "state"; (sd / "wav").mkdir(parents=True); out = d / "out"; out.mkdir()
            rows = [dict(id=f"b:1,{i}", sha=f"sha{i}") for i in range(1, 5)] + [dict(id="b:1:t", sha="t")]
            ids = {"b:1,1": dict(key="k1", sha="sha1"), "b:1,2": dict(key="k2", sha="sha2"),
                   "b:1,3": dict(key="k3", sha="OLD"), "b:1:t": dict(key="kt", sha="t")}   # 1,3 stale · 1,4 not rendered
            for k in ("k1", "k2", "k3", "kt"):
                (sd / "wav" / f"{k}.wav").write_bytes(b"w")
            scores = {"k1": dict(bad=False), "k2": dict(bad=True), "k3": dict(bad=False), "kt": dict(bad=False)}

            def enc(wav, dst, kbps, pad=False):
                dst.write_bytes(b"opus" + wav.stem.encode() + (b"+pad" if pad else b"")); return 2.5
            ch = dict(n=7, kap="1", title="Die Ware", file="07_1.jsonl")
            r = bp.pack_chapter(ch, rows, ids, scores, sd, out, 12, False, enc, workers=2)
            self.assertEqual(r["missing"], ["b:1,2", "b:1,3", "b:1,4"], "flagged · stale · not rendered")
            self.assertEqual(r["items"], 2)
            with zipfile.ZipFile(out / "07_1.zip") as z:
                ix = json.loads(z.read("index.json"))
                self.assertEqual(sorted(z.namelist()), ["index.json", "k1.opus", "kt_p.opus"], "title = padded clip (🦠 @1205 break)")
                self.assertEqual(z.read("kt_p.opus"), b"opuskt+pad")
                self.assertEqual(z.read("k1.opus"), b"opusk1", "¶ = no pad")
            self.assertEqual(ix["order"], [x["id"] for x in rows], "order = book order, gaps incl.")
            self.assertEqual(ix["kap"], "1")
            self.assertEqual(r["sha256"], hashlib.sha256((out / "07_1.zip").read_bytes()).hexdigest())
            r2 = bp.pack_chapter(ch, rows, ids, scores, sd, out, 12, True, enc, workers=2)
            self.assertEqual(r2["items"], 3, "--keep-bad fills th flagged one, nvr th stale one")
            m = bp.manifest([r], 12)
            self.assertEqual((m["v"], m["lang"], m["bytes"]), (1, "de", r["bytes"]))
            # #596: 2 packs on 1 day must differ ➡ minute stamp, same i zip + manifest row · sorts aftr a date-only install
            self.assertRegex(r["created"], r"^\d{4}-\d\d-\d\dT\d\d:\d\d$")
            self.assertEqual(ix["created"], r["created"])
            self.assertGreater(r["created"], r["created"][:10])

    def test_norm_chain(self):
        """🦠 @1206 'voice same': 1 static gain per clip 2 target · capped · limiter only when gain · pad last"""
        bp = load("book_pack")
        self.assertEqual(bp.chain("eq", -23.0, -19.0, False), "eq,volume=4.0dB,alimiter=limit=0.89:level=false")
        self.assertIn("volume=-10.0dB", bp.chain("", 0.0, -19.0, False), "capped at NORM_MAX_DB")
        self.assertEqual(bp.chain("eq", None, -19.0, False), "eq", "no reading = no gain")
        self.assertEqual(bp.chain("", -19.0, None, False), "", "norm off")
        self.assertTrue(bp.chain("", -20.0, -19.0, True).endswith("apad=pad_dur=0.9"), "heading silence after level")


class Sounds(unittest.TestCase):
    """D-035: 3 tiny sounds · ≤ 300 ms · APK + < 100 KB · same bytes evy run (fixed seed)"""
    RAW = ROOT / "android/app/src/main/res/raw"

    def test_files_small(self):
        files = sorted(self.RAW.glob("snd_*.ogg"))
        self.assertEqual([f.stem for f in files], ["snd_chime", "snd_rustle", "snd_thud"])
        self.assertLess(sum(f.stat().st_size for f in files), 100 * 1024)
        for f in files: self.assertEqual(f.read_bytes()[:4], b"OggS", f.name)

    def test_render_short_and_stable(self):
        try: import numpy  # noqa: F401  (CI = stdlib only ➡ skip)
        except ImportError: self.skipTest("no numpy")
        snd = load("sounds")
        for name in snd.SOUNDS:
            a, b = snd.render(name), snd.render(name)
            self.assertLessEqual(len(a) * 1000 // snd.SR, snd.MAX_MS, name)
            self.assertEqual(a.tobytes(), b.tobytes(), f"{name}: seed must fix th bytes")
            self.assertLess(abs(a).max(), 32767 * 0.9, f"{name}: headroom")


class EmulatorScripts(unittest.TestCase):
    """#693: baseline_profile.sh + perf_bench.sh wipe th app on their target ➡ th guards run b4 any adb call"""

    def run_sh(self, name, *args):
        r = subprocess.run(["bash", str(BIN / name), *args], capture_output=True, text=True, timeout=30,
                           env={"PATH": "/usr/bin:/bin", "HOME": "/nonexistent", "ANDROID_HOME": "/nonexistent"})
        return r.returncode, r.stdout + r.stderr

    def test_bare_run_is_help_and_flags_are_documented(self):
        for name in ("baseline_profile.sh", "perf_bench.sh"):
            rc, out = self.run_sh(name)
            self.assertEqual(rc, 0, name)
            for flag in ("-r, --run", "-a, --apk", "-s, --serial", "-h, --help", "-V, --version", "Why:", "Examples:"):
                self.assertIn(flag, out, f"{name}: {flag}")
            self.assertEqual(self.run_sh(name, "--help")[1], out, f"{name}: bare run = --help")
            self.assertRegex(self.run_sh(name, "--version")[1], rf"^{re.escape(name)} \d+\.\d+\n$")
            self.assertEqual(self.run_sh(name, "--nope")[0], 2, f"{name}: unknown flag")

    def test_a_real_phone_is_refused(self):
        for name in ("baseline_profile.sh", "perf_bench.sh"):
            rc, out = self.run_sh(name, "--run", "--serial", "R58M12345")
            self.assertEqual(rc, 2, name)
            self.assertIn("is no emulator", out, name)

    def test_profile_refuses_a_shrunk_apk(self):
        """R8 stamps classes.dex w `~~R8{` (D8: `~~D8{`) · a profile fr a shrunk build names merged + inlined code"""
        with tempfile.TemporaryDirectory() as d:
            def apk(name, marker):
                p = pathlib.Path(d) / name
                # marker early + 8 MB o lines behind it = a real dex's shape: a `grep -q` guard quits at th hit, unzip
                #   dies on th closed pipe + pipefail reads that as "no marker" (th 1st version did, on th real APK)
                with zipfile.ZipFile(p, "w", zipfile.ZIP_DEFLATED) as z:
                    z.writestr("classes.dex", b"dex\n035\0" + marker + b"\n" + (b"x" * 99 + b"\n") * 80_000)
                return str(p)
            rc, out = self.run_sh("baseline_profile.sh", "--run", "--apk", apk("r8.apk", b'~~R8{"backend":"dex"}'))
            self.assertEqual(rc, 1); self.assertIn("shrunk by R8", out); self.assertIn("-PnoShrink", out)
            rc, out = self.run_sh("baseline_profile.sh", "--run", "--apk", apk("d8.apk", b'~~D8{"backend":"dex"}'))
            self.assertNotIn("shrunk by R8", out, "th unshrunk build passes th guard")
            self.assertIn("not up", out, "… + stops at th nxt one: no emulator here")
            rc, out = self.run_sh("baseline_profile.sh", "--run", "--apk", str(pathlib.Path(d) / "none.apk"))
            self.assertEqual(rc, 1); self.assertIn("no APK", out)

    def test_bench_runs_must_be_a_number(self):
        for bad in ("x", "0", ""):
            rc, out = self.run_sh("perf_bench.sh", "--run", "--runs", bad)
            self.assertEqual(rc, 2, bad); self.assertIn("--runs wants a number", out)

    def test_release_build_has_the_unshrunk_switch(self):
        """th script's recipe (-PnoShrink) must exist i th build file, else it builds a shrunk APK + th guard refuses it"""
        g = (ROOT / "android/app/build.gradle.kts").read_text()
        self.assertIn('hasProperty("noShrink")', g)
        self.assertRegex(g, r"isMinifyEnabled = shrink\s+isShrinkResources = shrink")
        readme = (ROOT / "README.md").read_text()
        self.assertIn("Emulator: speed numbers and the baseline profile", readme, "both scripts point there")
        for cmd in ("avdmanager create avd -n omm35", "emulator -avd omm35", "-PnoShrink", "bin/perf_bench.sh --run"):
            self.assertIn(cmd, readme, cmd)


class Sbom(unittest.TestCase):
    """#693: sbom.cdx.json = th lockfile's view (CycloneDX 1.5) · only wh ships i th release APK · same bytes evy run"""
    LOCK = ("# This is a Gradle generated file for dependency locking.\n"
            "androidx.room:room-runtime:2.7.2=debugRuntimeClasspath,releaseCompileClasspath,releaseRuntimeClasspath\n"
            "org.jetbrains.kotlin:kotlin-stdlib:2.4.21=releaseRuntimeClasspath\n"
            "org.robolectric:robolectric:4.16=debugUnitTestRuntimeClasspath,releaseUnitTestRuntimeClasspath\n"
            "com.android.tools.lint:lint-gradle:31.13.2=lintClassPath\n"
            "empty=_agp_internal_javaPreCompileDebug_kspClasspath,releaseRuntimeClasspath\n")

    def setUp(self):
        self.sbom = load("sbom")

    def test_only_what_ships(self):
        bom = self.sbom.build(self.LOCK)
        self.assertEqual([c["purl"] for c in bom["components"]],
                         ["pkg:maven/androidx.room/room-runtime@2.7.2", "pkg:maven/org.jetbrains.kotlin/kotlin-stdlib@2.4.21"],
                         "tst (robolectric) + build tools (lint) + th `empty=` line stay out · sorted")
        c = bom["components"][0]
        self.assertEqual((c["type"], c["group"], c["name"], c["version"]), ("library", "androidx.room", "room-runtime", "2.7.2"))
        self.assertEqual((bom["bomFormat"], bom["specVersion"]), ("CycloneDX", "1.5"))
        self.assertEqual(bom["dependencies"][0]["dependsOn"], [x["bom-ref"] for x in bom["components"]])

    def test_same_lockfile_same_bytes_and_stamp(self):
        a, b = self.sbom.dump(self.sbom.build(self.LOCK)), self.sbom.dump(self.sbom.build(self.LOCK))
        self.assertEqual(a, b, "no timestamp · no random serial")
        plain, stamped = self.sbom.build(self.LOCK), self.sbom.build(self.LOCK, "1.2.0")
        self.assertNotIn("version", plain["metadata"]["component"], "committed file: a version bump alone can't make it stale")
        self.assertEqual(stamped["metadata"]["component"]["version"], "1.2.0")
        self.assertTrue(stamped["metadata"]["component"]["purl"].endswith("@v1.2.0"))
        self.assertNotEqual(plain["serialNumber"], stamped["serialNumber"])
        self.assertNotEqual(plain["serialNumber"], self.sbom.build(self.LOCK + "a:b:1=releaseRuntimeClasspath\n")["serialNumber"])

    def test_check_write_and_drift(self):
        with tempfile.TemporaryDirectory() as d:
            root = pathlib.Path(d); lock = root / self.sbom.LOCK; lock.parent.mkdir(parents=True); lock.write_text(self.LOCK)
            quiet = contextlib.redirect_stderr(io.StringIO()), contextlib.redirect_stdout(io.StringIO())
            with quiet[0], quiet[1]:
                self.assertEqual(self.sbom.main(["--check", "--root", d]), 1, "no file yet")
                self.assertEqual(self.sbom.main(["--root", d]), 0, "bare run = help")
                self.assertFalse((root / self.sbom.OUT).exists(), "th bare run wrote nothing")
                self.assertEqual(self.sbom.main(["--write", "--root", d]), 0)
                self.assertEqual(self.sbom.main(["--check", "--root", d]), 0)
                lock.write_text(self.LOCK + "androidx.media3:media3-common:1.9.0=releaseRuntimeClasspath\n")
                self.assertEqual(self.sbom.main(["--check", "--root", d]), 1, "dependency added, SBOM not regenerated = red")
                lock.unlink()
                self.assertEqual(self.sbom.main(["--check", "--root", d]), 1, "no lockfile = loud, not an empty SBOM")

    def test_the_committed_file_is_in_sync(self):
        with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(self.sbom.main(["--check"]), 0, "dependency changed ➡ bin/sbom.py --write + commit sbom.cdx.json")
        bom = json.loads((ROOT / self.sbom.OUT).read_text())
        self.assertGreater(len(bom["components"]), 100)
        self.assertTrue(any(c["group"] == "androidx.compose.ui" for c in bom["components"]))
        self.assertFalse(any("robolectric" in c["purl"] or "junit" in c["purl"] for c in bom["components"]), "tst deps don't ship")


class UpdateData(unittest.TestCase):
    """📲 #732: th update tst compares setting VALUES, not only names (🦊: a reset value passed)"""
    def setUp(self):
        self.m = load("update_data")

    def test_settings_file_round_trip(self):
        self.assertEqual(self.m.pb_read(self.m.pb_write(self.m.SETTINGS)), self.m.SETTINGS)
        self.assertEqual(self.m.pb_read(b""), {})
        self.assertEqual(self.m.pb_read(self.m.pb_write(self.m.CHAT)), self.m.CHAT)
        self.assertEqual(len(self.m.CHAT["kreise"]), 2 + self.m.CHAT["kreise"][1])      # set entry: its own length byte fits
        self.assertTrue(all(map(self.m.is_chat, [*self.m.CHAT, "kseen_123"])))
        self.assertFalse(any(map(self.m.is_chat, [*self.m.SETTINGS, "orden_shown", "plans_open"])))

    def test_streak_is_40_days_in_a_row(self):
        last = datetime.date(2026, 12, 29)
        d = self.m.days(last)
        self.assertEqual([x[0] for x in d], [(last - datetime.timedelta(n)).isoformat() for n in range(39, -1, -1)])
        plans = {p["id"]: p for p in json.loads((ROOT / "android/app/src/main/assets/content/plans.json").read_text())}
        self.assertTrue({x[1] for x in d} - {"losung"} <= set(plans))
        self.assertLess(sum(x[1] != "losung" for x in d), plans[self.m.PLAN2]["lock"]["days"])   # else th rule opens it anyway

    def test_appended_value_wins(self):
        old = self.m.pb_write({"read_scale": b"\x15\x00\x00\x80\x3f", "lang": b"\x2a\x02DE"})
        got = self.m.pb_read(old + self.m.pb_write(self.m.SETTINGS))
        self.assertEqual(got["read_scale"], self.m.SETTINGS["read_scale"])
        self.assertEqual(got["lang"], b"\x2a\x02DE")

    def test_long_value_and_garbage(self):
        v = b"\x2a\xc8\x01" + b"x" * 200                                 # a 200 char string ➡ 2-byte lengths
        entry = b"\x0a\x04lang\x12\xcb\x01" + v
        self.assertEqual(self.m.pb_read(b"\x0a\xd4\x01" + entry), {"lang": v})
        self.assertRaises(ValueError, self.m.pb_read, b"cat: no such file")


if __name__ == "__main__":
    unittest.main()
