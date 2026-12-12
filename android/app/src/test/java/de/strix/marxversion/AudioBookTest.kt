package de.strix.marxversion

import de.strix.marxversion.data.AudioBook
import de.strix.marxversion.data.VoicePacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** 🎧 D-097: audiobook = 1 zip per chapter + manifest (bin/book_pack.py fmt) · fake server, real zips */
class AudioBookTest {
    @get:Rule val tmp = TemporaryFolder()

    private val txt = mapOf("1,1" to "Der Reichtum der Gesellschaften …", "1,2" to "Die Ware ist zunächst ein äußerer Gegenstand …",
        "1,3" to "Jedes nützliche Ding …")
    private fun sha256(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }
    private fun zip(entries: Map<String, ByteArray>): ByteArray = java.io.ByteArrayOutputStream().also { bo ->
        ZipOutputStream(bo).use { z -> entries.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
    }.toByteArray()
    private val opus = ByteArray(200) { 3 }

    /** Kap 1: title + 1,1 + 1,2 (1,3 = flagged ➡ not i th zip, still i `order`) */
    private fun kap1(sha2: String = VoicePacks.sha12(txt.getValue("1,2")), created: String = "2026-12-03") = zip(mapOf(
        "index.json" to """{"v":1,"kap":"1","created":"$created","order":["b:1:t","b:1,1","b:1,2","b:1,3"],"items":{
            "b:1:t":{"f":"aaaaaaaa00000001.opus","sec":2.0,"sha":"x"},
            "b:1,1":{"f":"aaaaaaaa00000002.opus","sec":9.0,"sha":"${VoicePacks.sha12(txt.getValue("1,1"))}"},
            "b:1,2":{"f":"aaaaaaaa00000003.opus","sec":7.0,"sha":"$sha2"}}}""".toByteArray(),
        "aaaaaaaa00000001.opus" to opus, "aaaaaaaa00000002.opus" to opus, "aaaaaaaa00000003.opus" to opus,
        "../evil.opus" to opus))

    private class Server { val files = HashMap<String, ByteArray>(); var gets = 0 }
    private fun book(s: Server) = AudioBook(tmp.root,
        fetchText = { u -> s.gets++; s.files[u.substringAfterLast('/')]?.decodeToString() ?: throw IOException("404 $u") },
        fetchTo = { u, out, _ -> out.writeBytes(s.files[u.substringAfterLast('/')] ?: throw IOException("404 $u")) })
    private fun serve(s: Server, z: ByteArray, sha: String = sha256(z), created: String = "2026-12-03") {
        s.files["07_1.zip"] = z
        s.files["manifest.json"] = """{"v":1,"lang":"de","kbps":12,"chapters":[
            {"n":1,"kap":"V1","title":"Vorwort","file":"01_V1.zip","bytes":100,"sha256":"${"0".repeat(64)}","items":15,"sec":540},
            {"n":7,"kap":"1","title":"Die Ware","file":"07_1.zip","bytes":${z.size},"sha256":"$sha","items":3,"sec":18,"created":"$created"},
            {"n":8,"kap":"../x","title":"evil","file":"x.zip","bytes":1,"sha256":"${"0".repeat(64)}"}]}""".toByteArray()
    }

    @Test fun noManifest_nothingOffered() {
        val b = book(Server())
        assertNull(b.manifest(0L))
        assertTrue(b.queue("1", null) { txt[it] }.isEmpty())
        assertFalse(b.loadedAny())
    }

    @Test fun installChapterThenQueueInBookOrder_skippingMissingAndStale() {
        val s = Server(); serve(s, kap1(sha2 = "stale0000000"))
        val b = book(s)
        val m = b.manifest(0L)!!
        assertEquals("bad kap name dropped (no paths)", listOf("V1", "1"), m.chapters.map { it.kap })
        assertTrue(b.install(b.chapter(m, "1")!!))
        assertTrue(b.loadedAny())
        assertFalse("no ../ written", tmp.root.resolve("evil.opus").exists())
        // 1,2 = rendered fr an older txt ➡ skipped · 1,3 = flagged (not i zip) ➡ skipped
        assertEquals(listOf("b:1:t", "b:1,1"), b.queue("1", null) { txt[it] }.map { it.first })
        assertEquals("start mid-chapter", listOf("b:1,1"), b.queue("1", "1,1") { txt[it] }.map { it.first })
        assertEquals(600L, b.bytes())
    }

    /** #616 quote card 🔊: 1 ¶'s clip fr th installed chapter · same stale guard as th queue */
    @Test fun clipForOneVerse() {
        val s = Server(); serve(s, kap1(sha2 = "stale0000000"))
        val b = book(s)
        assertNull("not loaded yet", b.clip("1", "1,1", txt["1,1"]))
        assertTrue(b.install(b.chapter(b.manifest(0L), "1")!!))
        assertEquals("aaaaaaaa00000002.opus", b.clip("1", "1,1", txt["1,1"])?.name)
        assertNull("txt changed since th render", b.clip("1", "1,1", "Der Reichtum, neu"))
        assertNull("stale clip", b.clip("1", "1,2", txt["1,2"]))
        assertNull("flagged ¶ = no clip", b.clip("1", "1,3", txt["1,3"]))
        assertNull("no txt", b.clip("1", "1,1", null))
        assertNull("bad kap", b.clip("../1", "1,1", txt["1,1"]))
        assertEquals("de", b.localManifest()?.lang)
    }

    @Test fun shaMismatch_refused_andOldChapterStays() {
        val s = Server(); serve(s, kap1())
        val b = book(s)
        assertTrue(b.install(b.chapter(b.manifest(0L), "1")!!))
        serve(s, kap1(), sha = "f".repeat(64))
        assertFalse(b.install(b.chapter(b.manifest(0L, force = true), "1")!!))
        assertEquals(3, b.queue("1", null) { txt[it] }.size)
    }

    @Test fun todoStartsAtTheWantedChapterAndSkipsLoaded() {
        val s = Server(); serve(s, kap1())
        val b = book(s)
        val m = b.manifest(0L)
        assertEquals(listOf("1", "V1"), b.todo(m, "1").map { it.kap })
        b.install(b.chapter(m, "1")!!)
        assertEquals(listOf("V1"), b.todo(m, "1").map { it.kap })
    }

    /** #596 🐛: 2 packs on 1 day (EN 00:04 + 06:05) both said "2026-12-11" ➡ fons kept th 1st · minute stamp ➡ re-load */
    @Test fun repackSameDay_isTodoAgain_thenDone() {
        val s = Server(); serve(s, kap1())
        val b = book(s)
        assertTrue(b.install(b.chapter(b.manifest(0L), "1")!!))   // old date-only pack on th fon
        val z = kap1(created = "2026-12-03T06:05"); serve(s, z, created = "2026-12-03T06:05")
        val m = b.manifest(0L, force = true)
        assertEquals("same day, later stamp ➡ load again", listOf("1", "V1"), b.todo(m, "1").map { it.kap })
        assertTrue(b.install(b.chapter(m, "1")!!))
        assertEquals(listOf("V1"), b.todo(m, "1").map { it.kap })
        serve(s, z, created = "2026-12-03")   // manifest older than th fon's copy ➡ nvr a downgrade loop
        assertEquals(listOf("V1"), b.todo(b.manifest(0L, force = true), "1").map { it.kap })
    }

    @Test fun manifestFetchedAtMostOncePerWeek_andDeleteFreesAll() {
        val s = Server(); serve(s, kap1())
        val b = book(s)
        b.manifest(0L); b.manifest(1000L)
        assertEquals(1, s.gets)
        b.install(b.chapter(b.manifest(0L), "1")!!)
        b.delete()
        assertEquals(0L, b.bytes()); assertFalse(b.loadedAny())
        assertTrue(b.queue("1", null) { txt[it] }.isEmpty())
    }
}
