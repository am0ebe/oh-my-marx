"""ktstr — th body o a Kotlin string literal ➡ th txt it stands 4 (shared by check_langs.py · translate.py · notes.py)

y: th 3 scripts read UI strings out o th .kt sources w a regex + each decoded escapes w th same 1-liner
   (`unicode_escape` ➡ latin-1 ➡ utf-8). That trick dies on any escape above U+00FF: 1 `\\u2014` i a tr() string
   = UnicodeEncodeError = th CI langs job red w a traceback instead o a msg (review_1225). 1 real decoder, 1 place.

not a cmd · use:
  from ktstr import unescape
  unescape(r'Seite %d \\u2014 \\"Kapital\\"')   # ➡ Seite %d — "Kapital"
"""
import re

_ESC = re.compile(r"\\(u[0-9a-fA-F]{4}|.)", re.S)
_ONE = {"n": "\n", "t": "\t", "r": "\r", "b": "\b", '"': '"', "'": "'", "\\": "\\", "$": "$"}


def unescape(s: str) -> str:
    def one(m):
        e = m.group(1)
        return chr(int(e[1:], 16)) if len(e) == 5 else _ONE.get(e, "\\" + e)   # unknown escape stays as written

    out = _ESC.sub(one, s)
    # \uD83D\uDE00 = 1 emoji written as 2 halves ➡ join them
    return out.encode("utf-16", "surrogatepass").decode("utf-16", "replace") if re.search(r"[\ud800-\udfff]", out) else out
