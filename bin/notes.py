#!/usr/bin/env python3
"""notes — release notes of one version, read from the in-app changelog (ui/Changelog.kt = the single source).

y: in-app changelog · GitHub release · download page must say th same ➡ 1 source, this prints it per target

  bin/notes.py 0.7.0           # markdown bullets (EN) ➡ GitHub release body (bin/ship.sh)
  bin/notes.py 0.7.0 --html --plain   # th download page's "What's new" (bin/lib.sh)
  bin/notes.py 0.7.0-dev.1105  # dev versions ➡ notes of their base version (0.7.0)

  -w, --html      <li> items instead of markdown
  -p, --plain     w/o th leading emoji
  -l, --versions  all versions in the changelog, newest first (page: "Older versions")
  -h, --help      this text
Unknown version ➡ prints an empty line (exit 0). Unknown flag o no version ➡ 1 line on stderr + exit 2.
"""
import html, pathlib, re, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from ktstr import unescape  # noqa: E402  (sibling module: th 1 Kotlin-string decoder)

KT = pathlib.Path(__file__).resolve().parent.parent / "android/app/src/main/java/de/strix/marxversion/ui/Changelog.kt"
PAIR = re.compile(r'T\(\s*"((?:[^"\\]|\\.)*)"\s*,\s*"((?:[^"\\]|\\.)*)"\s*\)')

def versions():
    """all versions i th changelog, newest 1st"""
    return re.findall(r'\bRelease\(\s*"([^"]+)"', KT.read_text(encoding="utf-8"))

def notes(version):
    base = version.split("-")[0]
    src = KT.read_text(encoding="utf-8")
    blocks = re.split(r'\bRelease\(', src)[1:]
    for b in blocks:
        m = re.match(r'\s*"([^"]+)"', b)
        if m and m.group(1) == base:
            return [unescape(en) for _, en in PAIR.findall(b)]
    return []

if __name__ == "__main__":
    args = sys.argv[1:]
    if not args or args[0] in ("-h", "--help"):
        print(__doc__); sys.exit(0)
    known = {"-h", "--help", "-w", "--html", "-l", "--versions", "-p", "--plain"}
    for a in args:
        if a.startswith("-") and a not in known:  # typo like --htlm must not silently print th wrong format
            print(f"notes.py: unknown flag {a} ➡ notes.py --help", file=sys.stderr); sys.exit(2)
    if args[0] in ("-l", "--versions"):
        print("\n".join(versions())); sys.exit(0)
    version = next((a for a in args if not a.startswith("-")), None)  # flags may stand b4 it
    if version is None:
        print("notes.py: no version given ➡ notes.py --help", file=sys.stderr); sys.exit(2)
    items = notes(version)
    if {"-p", "--plain"} & set(args):  # download page (strix @1106: "drop th icons, 2 much") ➡ cut leading emoji
        items = [re.sub(r"^[^\w„“\"(]+", "", i) for i in items]
    if {"-w", "--html"} & set(args):
        print("".join(f"<li>{html.escape(i)}</li>" for i in items))
    else:
        print("\n".join(f"- {i}" for i in items))
