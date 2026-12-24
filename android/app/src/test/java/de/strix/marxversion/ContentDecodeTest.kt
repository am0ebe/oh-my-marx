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

    /** a tiny buffer = evy char lands on a border sooner o later ➡ th worst case 4 th stream lexer */
    @Test fun tinyBufferStillSame() {
        val f = File(dir, "plans.json")
        val a = json.decodeFromString<List<Plan>>(f.readText())
        val b = f.inputStream().buffered(7).use { json.decodeFromStream<List<Plan>>(it) }
        assertEquals(a, b)
    }
}
