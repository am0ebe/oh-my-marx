package de.strix.marxversion

import de.strix.marxversion.data.Chapter
import de.strix.marxversion.data.Note
import de.strix.marxversion.data.Plan
import de.strix.marxversion.data.Verse
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * ⚡ #693: ContentRepo reads th book straight fr th stream (was: whole file ➡ 1 String ➡ parse) · th stream lexer is another
 * code path i kotlinx.serialization (chunked buffer: a multi-byte char o an escape can sit on a chunk border) ➡ on th REAL
 * shipped files both ways must give th very same objects (umlauts · „quotes" · emoji · \n · 4 MB)
 */
@OptIn(ExperimentalSerializationApi::class)
class ContentDecodeTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val dir = File("src/main/assets/content")

    private inline fun <reified T> both(name: String): Pair<T, T> {
        val f = File(dir, name)
        val viaString = json.decodeFromString<T>(f.readText())
        val viaStream = f.inputStream().buffered(64 * 1024).use { json.decodeFromStream<T>(it) }   // = ContentRepo.read
        return viaString to viaStream
    }

    @Test fun versesSameBothWays() {
        val (a, b) = both<List<Verse>>("verses.json")
        assertTrue("th book is there (1867 ¶ @1224)", a.size > 1500)
        assertEquals(a, b)
        assertTrue("non-ASCII survived th chunk borders", b.count { 'ä' in it.de || 'ü' in it.de || '„' in it.de } > 1000)
    }

    @Test fun chaptersPlansNotesSameBothWays() {
        both<List<Chapter>>("chapters.json").let { (a, b) -> assertTrue(a.isNotEmpty()); assertEquals(a, b) }
        both<List<Plan>>("plans.json").let { (a, b) -> assertTrue(a.isNotEmpty()); assertEquals(a, b) }
        both<List<Note>>("notes.json").let { (a, b) -> assertTrue(a.isNotEmpty()); assertEquals(a, b) }
    }

    /** 🌍 #727 (review_1225 tst gap "i18n files nvr decoded i a tst"): `ContentRepo.tr` + `.full` swallow a decode error
     *  (`runCatching … getOrNull` ➡ EN fallback) ➡ a broken shipped table = that language silently turns English, nothing red
     *  ➡ evy translated lang: both files there, decode into th app's own classes (stream = string), no table empty */
    @Test fun everyTranslatedLangDecodes_noTableEmpty() {
        val langs = de.strix.marxversion.data.Lang.entries.filter { it.ordinal > 1 }   // DE + EN live i th code
        assertEquals("11 translated langs @1225", 11, langs.size)
        val book = json.decodeFromString<List<Verse>>(File(dir, "verses.json").readText()).map { it.id }.toSet()
        langs.forEach { l ->
            val (tr, tr2) = both<de.strix.marxversion.data.Tr>(l.file)
            assertEquals("${l.name} ui table: stream ≠ string", tr, tr2)
            mapOf("ui" to tr.ui, "q" to tr.q, "a" to tr.a, "x" to tr.x, "plan" to tr.plan, "chap" to tr.chap, "sec" to tr.sec)
                .forEach { (name, m) -> assertTrue("${l.name}: table `$name` is empty", m.isNotEmpty()) }
            assertTrue("${l.name}: blank UI strings", tr.ui.values.none { it.isBlank() })
            assertTrue("${l.name}: a plan row isn't [title, desc]", tr.plan.values.all { it.size == 2 })
            assertTrue("${l.name}: quote ids th book doesn't hv: ${(tr.q.keys - book).take(3)}", book.containsAll(tr.q.keys))
            val (full, full2) = both<de.strix.marxversion.data.Full>("full_${l.name.lowercase()}.json")
            assertEquals("${l.name} full text: stream ≠ string", full, full2)
            // found by this tst @1225: 2 ¶ wo a translation (th reader shows EN there) · 81 ids per lang th book no longer hs
            //   (¶ moved / merged since th translation = dead weight i th APK, nvr looked up) ➡ both = ratchets, todo 🔵
            val gaps = mapOf("HI" to setOf("13,17"), "UR" to setOf("23,182"))
            assertEquals("${l.name}: ¶ wo a translation", gaps[l.name] ?: emptySet<String>(), book - full.v.keys)
            assertTrue("${l.name}: ${(full.v.keys - book).size} full-text ids th book doesn't hv (ratchet 81)", (full.v.keys - book).size <= 81)
            assertTrue("${l.name}: footnotes", full.fn.isNotEmpty())
        }
    }

    /** a tiny buffer = evy char lands on a border sooner o later ➡ th worst case 4 th stream lexer */
    @Test fun tinyBufferStillSame() {
        val f = File(dir, "plans.json")
        val a = json.decodeFromString<List<Plan>>(f.readText())
        val b = f.inputStream().buffered(7).use { json.decodeFromStream<List<Plan>>(it) }
        assertEquals(a, b)
    }
}
