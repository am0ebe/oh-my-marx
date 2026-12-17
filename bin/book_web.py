#!/usr/bin/env python3
"""book_web — th book as small per-chapter JSON files 4 th book-link landing page <web>/b/ (bin/book.html).

y: a shared ¶ link (<web>/b/?v=13,105) must show th passage i any browser, also wo th app (#646)
   ➡ th page loads only that ¶'s chapter (≤ ~0.6 MB), not th 4 MB book

  reads  android/app/src/main/assets/content/{verses,chapters,id_moves}.json (= wh th app ships)
  writes OUT/v/<kap>.json  {"t": [de, en], "v": {"13,105": [page, sec_de, sec_en, de, en], …}}
         OUT/v/moves.json  old id ➡ new id (#610 re-key) · OUT/index.html = bin/book.html
  bin/lib.sh publish_done rsyncs OUT ➡ <web>/b/ on evy publish (ship · ship -p · deploy)

  -o, --out DIR   where 2 write (dflt: a new temp dir, path printed)
  -h, --help      this txt
examples:
  bin/book_web.py                    # ➡ /tmp/… · prints th dir + file count
  bin/book_web.py --out /tmp/b       # then: python3 -m http.server -d /tmp/b ➡ http://localhost:8000/?v=13,105
"""
import json
import pathlib
import shutil
import sys
import tempfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
CONTENT = ROOT / "android/app/src/main/assets/content"


def build(out, content=CONTENT, page=ROOT / "bin/book.html"):
    """write th chapter files + moves + index.html into out · returns th nr o chapter files"""
    out = pathlib.Path(out)
    (out / "v").mkdir(parents=True, exist_ok=True)
    verses = json.loads((content / "verses.json").read_text(encoding="utf-8"))
    titles = {c["kap"]: [c["de"], c["en"]] for c in json.loads((content / "chapters.json").read_text(encoding="utf-8"))}
    kaps = {}
    for v in verses:
        k = kaps.setdefault(v["kap"], {"t": titles.get(v["kap"], ["", ""]), "v": {}})
        k["v"][v["id"]] = [v.get("p"), v.get("st", ""), v.get("ste", ""), v.get("de", ""), v.get("en", "")]
    for kap, j in kaps.items():
        (out / "v" / f"{kap}.json").write_text(json.dumps(j, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    moves = content / "id_moves.json"
    (out / "v" / "moves.json").write_text(moves.read_text(encoding="utf-8") if moves.exists() else "{}", encoding="utf-8")
    shutil.copyfile(page, out / "index.html")
    return len(kaps)


def main(argv):
    if argv[:1] in (["-h"], ["--help"]):
        print(__doc__); return 0
    out = None
    if argv[:1] in (["-o"], ["--out"]) and len(argv) > 1:
        out = argv[1]
    elif argv:
        print(f"unknown arg {argv[0]} · -h", file=sys.stderr); return 2
    out = out or tempfile.mkdtemp(prefix="omm_b_")
    n = build(out)
    print(f"✔️ {out} · {n} chapters")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
