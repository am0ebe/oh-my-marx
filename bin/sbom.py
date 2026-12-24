#!/usr/bin/env python3
"""sbom — th app's software bill of materials (CycloneDX 1.5 JSON) straight fr th gradle lockfile.

y: a public repo shd say exactly which 3rd-party code ships i th APK, i a format scanners read (trivy · grype · Dependency-
   Track). Th lockfile alr pins evy dependency ➡ th SBOM = a view o it: no gradle plugin, no network, same bytes evy run.

wh: android/app/gradle.lockfile ➡ evy module on `releaseRuntimeClasspath` (= wh th release APK contains, tst + build tools
    left out) ➡ sbom.cdx.json i th repo root · th server (server/omm_api.py) = Python standard library only ➡ no components
    `--check` = is th committed file still th lockfile's view (test_bin runs it: a dependency bump wo a new SBOM = red)

  bin/sbom.py                      this help (a bare run writes nothing)
  bin/sbom.py -w, --write          write sbom.cdx.json
  bin/sbom.py -c, --check          exit 1 if sbom.cdx.json ≠ wh th lockfile gives (read-only)
  bin/sbom.py -p, --print          th JSON 2 stdout (read-only)
  -v, --version-stamp X.Y.Z        put th app version on th root component (4 a release asset · th committed file has none,
                                   so a version bump alone doesn't make it stale)
  -r, --root DIR                   repo root (dflt: th one above bin/ · tsts pass a fake tree)
  -o, --out FILE                   where 2 write (dflt: <root>/sbom.cdx.json)
  -h, --help · -V, --version
examples:
  bin/sbom.py --write                                  # aftr a dependency change, commit th file w th lockfile
  bin/sbom.py --check                                  # CI / test_bin: in sync?
  bin/sbom.py --print --version-stamp 1.2.0 > /tmp/oh-my-marx-1.2.0.cdx.json   # release asset
  trivy sbom sbom.cdx.json                             # scan it
"""
import argparse
import hashlib
import json
import pathlib
import sys
import uuid

VERSION = "1.0"
LOCK = "android/app/gradle.lockfile"
CONF = "releaseRuntimeClasspath"
OUT = "sbom.cdx.json"
REPO = "https://github.com/am0ebe/oh-my-marx"


def components(lock_text):
    """lockfile lines `group:name:version=conf,conf` ➡ CycloneDX library components on th release runtime classpath"""
    out = []
    for line in lock_text.splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        coord, confs = line.split("=", 1)
        if CONF not in confs.split(",") or coord.count(":") != 2:   # `empty=…` · tst / build-tool only
            continue
        group, name, version = coord.split(":")
        purl = f"pkg:maven/{group}/{name}@{version}"
        out.append({"type": "library", "bom-ref": purl, "group": group, "name": name, "version": version,
                    "purl": purl, "scope": "required"})
    return sorted(out, key=lambda c: c["purl"])


def build(lock_text, version=None):
    comps = components(lock_text)
    digest = hashlib.sha256(lock_text.encode()).hexdigest()
    root_ref = "pkg:github/am0ebe/oh-my-marx" + (f"@v{version}" if version else "")
    root = {"type": "application", "bom-ref": root_ref, "name": "oh-my-marx", "purl": root_ref,
            "description": "Oh My Marx — Kapital vol. 1 as an Android app",
            "licenses": [{"license": {"name": "GPL-3.0", "url": REPO + "/blob/main/LICENSE"}}],
            "externalReferences": [{"type": "vcs", "url": REPO}]}
    if version:
        root["version"] = version
    return {
        "bomFormat": "CycloneDX", "specVersion": "1.5",
        # same lockfile (+ same stamp) ➡ same serial: th file only changes when th dependencies do
        "serialNumber": "urn:uuid:" + str(uuid.uuid5(uuid.NAMESPACE_URL, f"{REPO}#{digest}#{version or ''}")),
        "version": 1,
        "metadata": {
            "tools": [{"name": "bin/sbom.py", "version": VERSION}],
            "component": root,
            "properties": [
                {"name": "omm:source", "value": f"{LOCK} · {CONF}"},
                {"name": "omm:lockfile-sha256", "value": digest},
                {"name": "omm:server", "value": "server/omm_api.py = Python standard library only, 0 third-party packages"},
            ],
        },
        "components": comps,
        # flat: th lockfile pins wh is on th classpath, not who pulled it i
        "dependencies": [{"ref": root_ref, "dependsOn": [c["bom-ref"] for c in comps]}],
    }


def dump(bom):
    return json.dumps(bom, indent=1, ensure_ascii=False) + "\n"


def main(argv=None):
    ap = argparse.ArgumentParser(prog="sbom.py", description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-w", "--write", action="store_true")
    ap.add_argument("-c", "--check", action="store_true")
    ap.add_argument("-p", "--print", action="store_true")
    ap.add_argument("-v", "--version-stamp", metavar="X.Y.Z")
    ap.add_argument("-r", "--root", default=str(pathlib.Path(__file__).resolve().parent.parent))
    ap.add_argument("-o", "--out")
    ap.add_argument("-V", "--version", action="version", version=f"sbom.py {VERSION}")
    a = ap.parse_args(argv)
    if not (a.write or a.check or a.print):
        print(__doc__)
        return 0
    root = pathlib.Path(a.root)
    lock = root / LOCK
    if not lock.is_file():
        print(f"❌ no lockfile at {lock} ➡ cd android && ./gradlew :app:dependencies --write-locks", file=sys.stderr)
        return 1
    bom = build(lock.read_text(), a.version_stamp)
    if not bom["components"]:
        print(f"❌ 0 modules on {CONF} i {lock} ➡ lockfile format changed?", file=sys.stderr)
        return 1
    text = dump(bom)
    out = pathlib.Path(a.out) if a.out else root / OUT
    if a.print:
        sys.stdout.write(text)
    if a.check:
        if not out.is_file() or out.read_text() != dump(build(lock.read_text())):
            print(f"❌ {out} is not th lockfile's view (dependency changed?) ➡ bin/sbom.py --write + commit it", file=sys.stderr)
            return 1
        print(f"✔️ sbom: {len(bom['components'])} modules = {LOCK} ({CONF})", file=sys.stderr if a.print else sys.stdout)
    if a.write:
        out.write_text(text)
        print(f"✔️ {out} · {len(bom['components'])} modules · CycloneDX 1.5", file=sys.stderr if a.print else sys.stdout)
    return 0


if __name__ == "__main__":
    sys.exit(main())
