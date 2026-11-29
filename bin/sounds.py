#!/usr/bin/env python3
"""sounds — th app's 3 tiny sounds (D-035): 📄 page rustle · 🔨 stamp thud · 🏅 badge chime ➡ res/raw/snd_*.ogg

y: D-035 b (🦠 @1114 "sure lez try") = 3 sounds ≤ 300 ms, 1 ⚙️ switch dflt off · no sample library (licence +
   size) ➡ synthesized fr noise + sines w a fixed seed = same bytes evy run, 0 GPU, ~3-6 KB each
wh: numpy ➡ 22.05 kHz mono wav (temp) ➡ ffmpeg libvorbis ➡ android/app/src/main/res/raw/ · tweak a knob ➡ rerun
    ➡ hear it (`-p`) ➡ commit th .ogg

usage: sounds.py (-w | -n) [-o DIR] [-p] [-V]   · bare run = this help (writes ➡ vibe++ D-031 A)
examples:
  bin/sounds.py -w           # write th 3 .ogg into res/raw (overwrites)
  bin/sounds.py -n           # dry: print name · ms · peak, write nothing
  bin/sounds.py -w -p        # write + play each (ffplay) 2 judge th sound
"""
import argparse, pathlib, subprocess, sys, tempfile, wave

import numpy as np

VERSION = "0.1.0"
ROOT = pathlib.Path(__file__).resolve().parent.parent
RAW = ROOT / "android/app/src/main/res/raw"
SR = 22050
MAX_MS = 300     # D-035: ≤ 300 ms each


def _t(ms): return np.arange(int(SR * ms / 1000)) / SR


def _band(x, lo, hi):
    """FFT band-pass (hard mask + soft edges) · enough 4 noise colour"""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    m = np.clip((f - lo * 0.8) / (lo * 0.2 + 1), 0, 1) * np.clip((hi * 1.2 - f) / (hi * 0.2 + 1), 0, 1)
    return np.fft.irfft(np.fft.rfft(x) * m, len(x))


def _fade(x, ms=4):
    n = int(SR * ms / 1000); x[:n] *= np.linspace(0, 1, n); x[-n:] *= np.linspace(1, 0, n); return x


def rustle(rng):
    """📄 page turn: bright paper noise (2-7 kHz) swelling then falling · tiny grains = fibres"""
    t = _t(180)
    x = _band(rng.standard_normal(len(t)), 1800, 7000)
    env = np.sin(np.pi * np.clip(t / 0.18, 0, 1)) ** 1.5 * np.exp(-t / 0.09)
    grain = 0.6 + 0.4 * np.abs(_band(rng.standard_normal(len(t)), 20, 120)) * 3
    return env * np.clip(grain, 0, 1.4) * x


def thud(rng):
    """🔨 rubber stamp on paper: low body (90 ➡ 50 Hz) + a short paper click on top"""
    t = _t(220)
    f = 50 + 40 * np.exp(-t / 0.03)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 0.055)
    click = _band(rng.standard_normal(len(t)), 600, 3500) * np.exp(-t / 0.008) * 0.5
    return body + click


def chime(rng):
    """🏅 badge: E6 + B6 (a 5th) + a soft octave · bell-ish decay"""
    t = _t(MAX_MS)
    x = sum(a * np.sin(2 * np.pi * hz * t) * np.exp(-t / tau)
            for hz, a, tau in ((1318.5, 1.0, 0.12), (1975.5, 0.6, 0.09), (2637.0, 0.25, 0.05)))
    return x * np.clip(t / 0.004, 0, 1)


SOUNDS = {"snd_rustle": (rustle, 0.35), "snd_thud": (thud, 0.8), "snd_chime": (chime, 0.5)}   # name: (fn, peak)


def render(name):
    fn, peak = SOUNDS[name]
    x = fn(np.random.default_rng(1867))   # fixed seed = same bytes evy run
    x = _fade(x / np.max(np.abs(x)) * peak)
    return (x * 32767).astype("<i2")


def write_ogg(pcm, out: pathlib.Path):
    with tempfile.TemporaryDirectory() as d:
        wav = pathlib.Path(d) / "x.wav"
        with wave.open(str(wav), "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())
        subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", str(wav), "-c:a", "libvorbis",
                        "-q:a", "3", "-map_metadata", "-1", "-fflags", "+bitexact", str(out)], check=True)


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-w", "--write", action="store_true", help="write th .ogg files (overwrites)")
    ap.add_argument("-n", "--dry-run", action="store_true", help="print stats only, write nothing")
    ap.add_argument("-o", "--out", type=pathlib.Path, default=RAW, help="target dir (dflt: res/raw)")
    ap.add_argument("-p", "--play", action="store_true", help="w -w: play each aftr writing (ffplay)")
    ap.add_argument("-V", "--version", action="version", version=VERSION)
    argv = sys.argv[1:] if argv is None else argv
    if not argv:
        ap.print_help(); return 0
    a = ap.parse_args(argv)
    if a.write == a.dry_run:
        ap.error("pick 1: -w (write) o -n (dry run)")
    if a.write:
        a.out.mkdir(parents=True, exist_ok=True)
    for name in SOUNDS:
        pcm = render(name)
        ms = len(pcm) * 1000 // SR
        assert ms <= MAX_MS, f"{name} {ms} ms > {MAX_MS}"
        out = a.out / f"{name}.ogg"
        if not a.dry_run:
            write_ogg(pcm, out)
        kb = f"{out.stat().st_size / 1024:.1f} KB" if out.exists() else "—"
        print(f"{'·' if a.dry_run else '✔️'} {name:11} {ms:3} ms · peak {np.max(np.abs(pcm)) / 32767:.2f} · {kb}")
        if a.play and not a.dry_run:
            subprocess.run(["ffplay", "-nodisp", "-autoexit", "-loglevel", "error", str(out)])
    return 0


if __name__ == "__main__":
    sys.exit(main())
