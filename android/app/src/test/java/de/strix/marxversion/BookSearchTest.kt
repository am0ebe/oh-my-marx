package de.strix.marxversion

import de.strix.marxversion.data.Full
import de.strix.marxversion.data.Verse
import de.strix.marxversion.logic.BookSearch
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 🔍 #710 search i th book (D-116) vs th REAL book: phrase · words · umlauts · typos · refs · langs wo spaces · speed */
class BookSearchTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun asset(name: String) = File("src/main/assets/content/$name").readText()
    private val verses by lazy { json.decodeFromString<List<Verse>>(asset("verses.json")) }
    private val de by lazy { BookSearch.of(verses, { it.id }, { it.page }) { it.de } }
    private val en by lazy { BookSearch.of(verses, { it.id }, { it.page }) { it.en } }
    private fun text(id: String) = verses.first { it.id == id }.de

    @Test fun foldMakesTypingEasy() {
        assertEquals("ubergross strasse", BookSearch.fold("Übergroß  — Straße!"))
        assertEquals("l etat c est moi", BookSearch.fold("L’État, c’est moi"))
        assertEquals("كتاب", BookSearch.fold("كِتَابٌ"))            // Arabic vowel marks out
        assertEquals("हिंदी", BookSearch.fold("हिंदी"))              // Devanagari signs stay (they r th word)
        assertEquals("mehrwert", BookSearch.fold("Mehr\u00ADwert")) // soft hyphen = no gap
    }

    /** th book's most famous line: found by its words, w o wo umlauts / capitals, 1st hit = a phrase hit */
    @Test fun phraseFindsThePassage() {
        val r = de.find("ungeheure Warensammlung")
        assertTrue("≥ 1 hit", r.total >= 1)
        assertEquals(3, r.hits[0].tier)
        assertTrue(text(r.hits[0].id).contains("ungeheure Warensammlung"))
        assertEquals("same hits wo capitals", r.hits.map { it.id }, de.find("UNGEHEURE warensammlung").hits.map { it.id })
        assertNull("no typo fix on a clean query", r.used)
    }

    @Test fun umlautsAndSharpSAreOptional() {
        val a = de.find("Verhältnis").total; val b = de.find("verhaltnis").total
        assertTrue(a > 20); assertEquals(a, b)
        assertEquals(de.find("Größe").total, de.find("grosse").total)
    }

    /** words i any order, anywhere i th ¶ · a word also hits inside a compound ("arbeit" i "Arbeitstag") */
    @Test fun allWordsTier() {
        val r = de.find("Arbeitstag Grenze Vampyr")
        assertTrue("≥ 1 ¶ hs all 3", r.total >= 1)
        r.hits.forEach { h -> val t = BookSearch.fold(text(h.id)); assertTrue(h.id, "arbeitstag" in t && "grenze" in t && "vampyr" in t) }
        assertTrue("compound", de.find("arbeit").total > de.find("arbeitstag").total)
        // phrase hits come b4 word hits, each group i book order
        val mixed = de.find("der Arbeitstag")
        val tiers = mixed.hits.map { it.tier }
        assertEquals("tier 3 b4 tier 2", tiers.sortedDescending(), tiers)
        val top = mixed.hits.filter { it.tier == 3 }.map { it.index }
        assertEquals("book order", top.sorted(), top)
    }

    @Test fun typoIsCorrectedAndSaid() {
        val r = de.find("Merwert")            // h missing
        assertEquals("mehrwert", r.used)
        assertEquals(de.find("Mehrwert").total, r.total)
        assertEquals("fetischcharakter", de.find("Fetischcharackter").used)   // 1 letter too many
        assertEquals("akkumulation", de.find("Akumulaton").used)              // 2 edits, long word
        assertEquals("2 letters flipped", "kapital", de.find("Kapitla").used)
        // nothing near ➡ no hits, no invented word
        val none = de.find("xyzzyqwert")
        assertEquals(0, none.total); assertNull(none.used)
    }

    @Test fun refsJumpStraightThere() {
        assertEquals("13,105", de.find("13,105").hits[0].id)
        assertEquals("V1,3", de.find("v1,3").hits[0].id)
        val p = de.find("S. 49")
        assertTrue(p.total >= 1)
        assertTrue("all on MEW page 49 come 1st", verses.first { it.id == p.hits[0].id }.page == 49)
        assertEquals(p.hits[0].id, de.find("p 49").hits[0].id)
        assertEquals(p.hits[0].id, de.find("49").hits[0].id)
    }

    @Test fun englishAndShortQueries() {
        assertTrue(en.find("immense accumulation of commodities").total >= 1)
        assertEquals("labour", en.find("labuor").used)
        assertEquals("1 letter = no search", 0, en.find("a").total)
        assertEquals("blank", 0, en.find("   ").total)
        assertEquals("only signs", 0, en.find("?!…").total)
    }

    /** zh = no spaces betw words · ar = vowel marks optional · both r 1 o th app's 13 langs (full_xx.json) */
    @Test fun worksWithoutSpacesAndRightToLeft() {
        for (lang in listOf("zh", "ar", "ru", "hi")) {
            val full = json.decodeFromString<Full>(asset("full_$lang.json"))
            val s = BookSearch.of(verses, { it.id }, { it.page }) { full.v[it.id] ?: it.en }
            val sample = full.v.getValue("1,1")
            // a piece fr th middle o ¶ 1,1 (8 chars zh · 2 words else) must find ¶ 1,1
            val q = if (lang == "zh") sample.substring(4, 12) else sample.split(' ').filter { it.length > 2 }.drop(2).take(2).joinToString(" ")
            val r = s.find(q)
            assertTrue("$lang: “$q” finds 1,1 (got ${r.hits.take(3).map { it.id }})", r.hits.any { it.id == "1,1" })
        }
    }

    /** ⚡ #727: th snippet folds th txt itself (2 K where each char came fr) + took a shortcut 4 plain ASCII ➡ on th whole
     *  real book, DE + EN: th bold range o a word fr [BookSearch.fold] must fold back 2 exactly that word (= both folds agree) */
    @Test fun snippetMarksAgreeWithTheFold_onTheWholeBook() {
        var n = 0
        for (v in verses) for (t in listOf(v.de, v.en)) {
            val word = BookSearch.fold(t).split(' ').lastOrNull { it.length >= 5 } ?: continue
            val sn = BookSearch.snippet(t, word, width = t.length + 1)   // whole ¶ ➡ evy hit is inside th cut
            assertTrue("${v.id}: “$word” not marked", sn.marks.isNotEmpty())
            sn.marks.forEach { m -> assertTrue("${v.id}: bold “${sn.text.substring(m.first, m.last + 1)}” ≠ “$word”",
                BookSearch.fold(sn.text.substring(m.first, m.last + 1)) == word) }
            n++
        }
        assertTrue("checked th book ($n texts)", n > 3000)
    }

    @Test fun snippetShowsTheHitInBold() {
        val id = de.find("ungeheure Warensammlung").hits[0].id
        val sn = BookSearch.snippet(text(id), "ungeheure warensammlung")
        assertEquals(1, sn.marks.size)
        assertEquals("ungeheure Warensammlung", sn.text.substring(sn.marks[0].first, sn.marks[0].last + 1))
        // a hit deep i a long ¶: th cut starts near it, on a word, w "…" on th cut side(s)
        val long = verses.filter { it.de.length > 1500 }.first { "kapital" in BookSearch.fold(it.de).substring(900) && "zzz" !in it.de }
        val word = BookSearch.fold(long.de).substring(900).split(' ').first { it.length >= 9 }
        val cut = BookSearch.snippet(long.de, word, width = 140)
        assertTrue(cut.text.length <= 140 + 4)
        assertTrue("hit inside th cut", cut.marks.isNotEmpty())
        assertEquals(word, BookSearch.fold(cut.text.substring(cut.marks[0].first, cut.marks[0].last + 1)))
        // ß ➡ ss doesn't shift th bold range
        val ss = BookSearch.snippet("Die Größe des Werts.", "grosse")
        assertEquals("Größe", ss.text.substring(ss.marks[0].first, ss.marks[0].last + 1))
        // a ref jump hs no word 2 mark ➡ th ¶'s start
        assertFalse(BookSearch.snippet(text("1,1"), "1,1").text.startsWith("…"))
    }

    /** th whole point o "no index": fast enough 2 search while typing (JVM here · a fon ≈ 5-10 × slower, still < 1 frame… a few) */
    @Test fun fastEnoughToSearchWhileTyping() {
        val t0 = System.nanoTime(); de.find("warm up"); val build = (System.nanoTime() - t0) / 1e6
        val qs = listOf("Mehrwert", "der Arbeitstag", "Ware Geld Kapital", "ungeheure Warensammlung", "Merwert", "13,105")
        repeat(3) { qs.forEach { de.find(it) } }
        val t1 = System.nanoTime(); repeat(10) { qs.forEach { de.find(it) } }
        val per = (System.nanoTime() - t1) / 1e6 / (10 * qs.size)
        println("🔍 search: build %.0f ms · %.2f ms / query (JVM, %d ¶)".format(build, per, verses.size))
        assertTrue("build $build ms", build < 2_000)
        assertTrue("query $per ms", per < 25)
    }
}
