#!/usr/bin/env python3
"""apkcert — print th sha256 o an apk's signing cert, python stdlib only

y:   th nightly live check runs on a CI runner wo Android SDK (no apksigner) but must still see "wrong key"
wh:  reads th first cert o th APK Signing Block (scheme v2 / v3) · doesn't prove th signature itself: `apksigner verify` does
     (th gate b4 an upload alw uses apksigner)

usage: apkcert.py APK
  -h, --help
examples:
  apkcert.py OhMyApp-1.0.0.apk      # 64 hex · exit 1 = no v2 / v3 signature, o > 1 signer
"""
import hashlib
import struct
import sys

V2, V3 = 0x7109871A, 0xF05368C0


def u32(b, at):
    return struct.unpack_from("<I", b, at)[0]


def chunks(b):
    """length-prefixed (u32) items"""
    at = 0
    while at < len(b):
        n = u32(b, at)
        if at + 4 + n > len(b):
            raise ValueError("cut signing block")
        yield b[at + 4:at + 4 + n]
        at += 4 + n


def cert(data):
    eocd = data.rfind(b"PK\x05\x06")
    if eocd < 0:
        raise ValueError("not a zip")
    cd = u32(data, eocd + 16)
    if data[cd - 16:cd] != b"APK Sig Block 42":
        raise ValueError("no signing block")
    size = struct.unpack_from("<Q", data, cd - 24)[0]
    at, end = cd - size, cd - 24
    found = {}
    while at < end:
        n = struct.unpack_from("<Q", data, at)[0]
        found[u32(data, at + 8)] = data[at + 12:at + 8 + n]
        at += 8 + n
    got = set()
    for key in (V2, V3):
        if key not in found:
            continue
        signers = list(chunks(next(chunks(found[key]))))
        if len(signers) != 1:
            raise ValueError(f"{len(signers)} signers")
        signed = next(chunks(signers[0]))             # signer = [signed data, …] · signed data = [digests, certs, …]
        parts = chunks(signed)
        next(parts)
        got.add(hashlib.sha256(next(chunks(next(parts)))).hexdigest())
    if len(got) != 1:
        raise ValueError("no v2 / v3 cert" if not got else "v2 and v3 name different certs")
    return got.pop()


if __name__ == "__main__":
    if len(sys.argv) != 2 or sys.argv[1] in ("-h", "--help"):
        print(__doc__)
        sys.exit(0 if len(sys.argv) == 2 else 1)
    try:
        with open(sys.argv[1], "rb") as f:
            print(cert(f.read()))
    except (OSError, ValueError, struct.error, StopIteration) as e:
        sys.exit(f"❌ {sys.argv[1]}: {e or type(e).__name__}")
