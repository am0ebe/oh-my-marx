package de.strix.marxversion.logic

import java.text.Normalizer

/**
 * 🔍 #710 search i th book (D-116): th ¶ r alr i memory (1 867 × th shown lang) ➡ a folded copy + a plain scan = 2-5 ms a query
 *   no SQLite FTS · no index file · 0 MB i th APK · works offline + i all 13 langs (zh = no spaces: th phrase scan still hits)
 *   fold  = lower case · ä ➡ a · ß ➡ ss · é ➡ e · Arabic vowel marks out · anything th isn't a letter / digit ➡ 1 space
 *   tiers = 3 th whole phrase · 2 evy word somewhere i th ¶ ("arbeit" hits "Arbeitstag") · inside a tier: book order
 *   typo  = a word (≥ 4 letters) th stands nowhere i th book ➡ th nearest book word (1 edit · 2 fr 8 letters on) ➡ [Result.used]
 *   ref   = "13,105" · "V1,3" ➡ that ¶ on top · "49" / "S. 49" / "p. 49" ➡ th ¶ o MEW page 49
 * build = off th main thread (folds th whole book once, ~40 ms) · [find] too (th UI debounces)
 */
class BookSearch(private val ids: List<String>, private val pages: List<Int?>, texts: List<String>) {
    private val folded: Array<String> = Array(texts.size) { fold(texts[it]) }
    private val byId: Map<String, Int> = ids.withIndex().associate { (i, id) -> id.lowercase() to i }

    /** evy word o th book ➡ how often (built on th 1st typo, not b4: most searches nvr need it) */
    private val vocab: Map<String, Int> by lazy {
        val m = HashMap<String, Int>(1 shl 15)
        for (t in folded) for (w in t.split(' ')) if (w.length >= 4) m[w] = (m[w] ?: 0) + 1
        m
    }

    data class Hit(val index: Int, val id: String, val tier: Int)
    /** [total] = all ¶ th match ([hits] = th 1st `max`) · [used] = th query as searched when a typo was corrected, else null */
    data class Result(val hits: List<Hit>, val total: Int, val used: String?)

    fun find(query: String, max: Int = 200): Result {
        val q = fold(query)
        if (q.length < 2) return Result(emptyList(), 0, null)
        val ref = refHits(query)
        var words = q.split(' ').filter { it.isNotEmpty() }
        var used: String? = null
        // typo: a word th stands nowhere ➡ nearest book word
        val fixed = words.map { w -> if (w.length >= 4 && folded.none { w in it }) nearest(w) ?: w else w }
        if (fixed != words) { words = fixed; used = fixed.joinToString(" ") }
        val phrase = words.joinToString(" ")
        val top = ArrayList<Hit>(); val rest = ArrayList<Hit>()
        for (i in folded.indices) {
            val t = folded[i]
            if (phrase in t) top += Hit(i, ids[i], 3)
            else if (words.size > 1 && words.all { it in t }) rest += Hit(i, ids[i], 2)
        }
        val seen = ref.mapTo(HashSet()) { it.index }
        val all = ref + (top + rest).filter { it.index !in seen }
        return Result(all.take(max), all.size, used)
    }

    /** "13,105" · "v1,3" ➡ that ¶ · a bare number / "S. 49" / "p. 49" ➡ evy ¶ o that MEW page */
    private fun refHits(raw: String): List<Hit> {
        val s = raw.trim().lowercase()
        byId[s.replace(" ", "")]?.let { return listOf(Hit(it, ids[it], 4)) }
        val page = Regex("""^(?:s\.?|p\.?|mew|seite|page)?\s*(\d{1,3})$""").find(s)?.groupValues?.get(1)?.toIntOrNull() ?: return emptyList()
        return pages.indices.filter { pages[it] == page }.map { Hit(it, ids[it], 4) }
    }

    private fun nearest(w: String): String? {
        val lim = if (w.length >= 8) 2 else 1
        var best: String? = null; var bestD = lim + 1; var bestN = 0
        for ((v, n) in vocab) {
            if (kotlin.math.abs(v.length - w.length) > lim) continue
            val d = edits(w, v, lim)
            if (d < bestD || (d == bestD && n > bestN)) { best = v; bestD = d; bestN = n }
        }
        return best?.takeIf { bestD <= lim }
    }

    companion object {
        /** verses ➡ an index over `text(v)` (th lang on screen) */
        fun <V> of(verses: List<V>, id: (V) -> String, page: (V) -> Int?, text: (V) -> String) =
            BookSearch(verses.map(id), verses.map(page), verses.map(text))

        private val LATIN_MARKS = '\u0300'..'\u036F'
        private val ARABIC_MARKS = '\u064B'..'\u0652'

        fun fold(s: String): String {
            val n = Normalizer.normalize(s, Normalizer.Form.NFD)
            val b = StringBuilder(n.length)
            var gap = true
            for (ch in n) {
                when {
                    ch in LATIN_MARKS || ch in ARABIC_MARKS || ch == '\u0670' || ch == '\u00AD' -> {}   // marks + soft hyphen: gone, no gap
                    ch == 'ß' -> { b.append("ss"); gap = false }
                    ch.isLetterOrDigit() || Character.getType(ch) == Character.NON_SPACING_MARK.toInt() ||
                        Character.getType(ch) == Character.COMBINING_SPACING_MARK.toInt() -> { b.append(ch.lowercaseChar()); gap = false }
                    else -> if (!gap) { b.append(' '); gap = true }
                }
            }
            return b.trimEnd().toString()
        }

        /** edit distance (insert · delete · swap a letter · 2 neighbours flipped), cut off above `lim` ➡ lim + 1 */
        fun edits(a: String, b: String, lim: Int): Int {
            if (kotlin.math.abs(a.length - b.length) > lim) return lim + 1
            var prev2 = IntArray(b.length + 1); var prev = IntArray(b.length + 1) { it }; var cur = IntArray(b.length + 1)
            for (i in 1..a.length) {
                cur[0] = i; var rowMin = i
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    var d = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d = minOf(d, prev2[j - 2] + 1)
                    cur[j] = d; if (d < rowMin) rowMin = d
                }
                if (rowMin > lim) return lim + 1
                val t = prev2; prev2 = prev; prev = cur; cur = t
            }
            return prev[b.length]
        }

        /** a cut o `text` around th 1st hit + where th hits r inside th cut (4 bold) · no hit i th txt (ref jump) = its start */
        data class Snippet(val text: String, val marks: List<IntRange>)

        fun snippet(text: String, query: String, width: Int = 140): Snippet {
            // fold char by char, remembering where each folded char came fr ➡ hit ranges i th ORIGINAL txt
            val src = IntArray(text.length * 2 + 2); val b = StringBuilder(text.length)
            var gap = true
            for ((i, c0) in text.withIndex()) {
                // ⚡ #727 (review_1225): plain ASCII = most o a DE / EN ¶ ➡ no Normalizer call + 2 Strings per char (same result)
                if (c0 < '\u0080') {
                    if (c0.isLetterOrDigit()) { src[b.length] = i; b.append(c0.lowercaseChar()); gap = false }
                    else if (!gap) { src[b.length] = i; b.append(' '); gap = true }
                    continue
                }
                for (ch in Normalizer.normalize(c0.toString(), Normalizer.Form.NFD)) {
                    val add: String = when {
                        ch in LATIN_MARKS || ch in ARABIC_MARKS || ch == '\u0670' || ch == '\u00AD' -> ""
                        ch == 'ß' -> "ss"
                        ch.isLetterOrDigit() || Character.getType(ch) == Character.NON_SPACING_MARK.toInt() ||
                            Character.getType(ch) == Character.COMBINING_SPACING_MARK.toInt() -> ch.lowercaseChar().toString()
                        else -> if (gap) "" else " "
                    }
                    if (add.isEmpty()) continue
                    gap = add == " "
                    for (a in add) { src[b.length] = i; b.append(a) }
                }
            }
            val f = b.toString()
            val words = fold(query).split(' ').filter { it.isNotEmpty() }
            val phrase = words.joinToString(" ")
            val found = ArrayList<IntRange>()   // i th original txt
            fun mark(needle: String) {
                var at = f.indexOf(needle)
                while (at >= 0 && found.size < 40) { found += src[at]..src[at + needle.length - 1]; at = f.indexOf(needle, at + needle.length) }
            }
            if (phrase.isNotEmpty() && phrase in f) mark(phrase) else words.forEach { if (it.length >= 2) mark(it) }
            found.sortBy { it.first }
            val first = found.firstOrNull()?.first ?: 0
            var from = (first - width / 3).coerceAtLeast(0)
            if (from > 0) from = text.indexOf(' ', from).let { if (it in 0 until first) it + 1 else from }
            var to = (from + width).coerceAtMost(text.length)
            if (to < text.length) to = text.lastIndexOf(' ', to).let { if (it > from + width / 2) it else to }
            val head = if (from > 0) "… " else ""; val tail = if (to < text.length) " …" else ""
            val marks = found.filter { it.first >= from && it.last < to }.map { (it.first - from + head.length)..(it.last - from + head.length) }
            return Snippet(head + text.substring(from, to) + tail, marks)
        }
    }
}
