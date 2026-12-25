package de.strix.marxversion

import de.strix.marxversion.data.VoicePacks
import de.strix.marxversion.data.ZIP_MAX_BYTES
import de.strix.marxversion.data.ZIP_MAX_FILES
import de.strix.marxversion.data.installZip
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 📦 review_1225 tst gap: th 1 door evy downloaded audio pack comes through (quote packs · 🎧 book chapters), fed zips
 * a broken o hostile server cd send · rule: any failure = th old pack stays, nothing half-written, nothing outside its dir
 */
class InstallZipHostileTest {
    private lateinit var base: File
    private lateinit var root: File
    private val swap = Any()

    @Before fun up() {
        base = java.nio.file.Files.createTempDirectory("zip").toFile(); root = File(base, "packs")
        File(root, "de").apply { mkdirs(); File(this, "index.json").writeText("OLD") }
    }
    @After fun down() { base.deleteRecursively() }

    private fun zip(vararg entries: Pair<String, ByteArray>): File = File(base, "src.zip").also { f ->
        ZipOutputStream(f.outputStream()).use { z -> entries.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
    }
    private fun install(src: File, sha: String = VoicePacks.sha256(src), ok: (File) -> Boolean = { File(it, "index.json").exists() }): Boolean =
        installZip(root, "de", "https://x/de.zip", sha, { _, to, _ -> src.copyTo(to, overwrite = true) }, {}, swap, ok, {})
    private fun tree() = base.walkTopDown().filter { it.isFile && it.name != "src.zip" }.map { it.relativeTo(base).path }.sorted().toList()
    private fun old() = File(root, "de/index.json").readText()

    @Test fun aGoodPackReplacesTheOldOne_noLeftovers() {
        assertTrue(install(zip("index.json" to "NEW".toByteArray(), "abcdef0123.opus" to ByteArray(10))))
        assertEquals("NEW", old())
        assertEquals(listOf("packs/de/abcdef0123.opus", "packs/de/index.json"), tree())
    }

    @Test fun pathsThatLeaveTheDirAreSkipped() {
        assertTrue(install(zip("index.json" to "NEW".toByteArray(), "../evil.opus" to ByteArray(3), "../../abcdef0123.opus" to ByteArray(3),
            "sub/abcdef0123.opus" to ByteArray(3), "/abs/abcdef0123.opus" to ByteArray(3), "index.json/../../x.opus" to ByteArray(3),
            "run.sh" to ByteArray(3), "abcdef0123.opus\u0000.sh" to ByteArray(3))))
        assertEquals("only th 1 allowed name landed, inside th pack dir", listOf("packs/de/index.json"), tree())
    }

    @Test fun wrongHashKeepsTheOldPack() {
        assertFalse(install(zip("index.json" to "NEW".toByteArray()), sha = "0".repeat(64)))
        assertEquals("OLD", old()); assertEquals(listOf("packs/de/index.json"), tree())
    }

    @Test fun aPackTheAppRejectsKeepsTheOldOne() {
        assertFalse(install(zip("index.json" to "NEW".toByteArray()), ok = { false }))
        assertEquals("OLD", old()); assertEquals(listOf("packs/de/index.json"), tree())
    }

    @Test fun notAZip_orACutDownload_keepsTheOldPack() {
        val junk = File(base, "src.zip").apply { writeText("<html>502 Bad Gateway</html>") }
        assertFalse(install(junk))                                   // 0 entries ➡ no index.json ➡ ok() says no
        assertFalse(installZip(root, "de", "https://x/de.zip", "0".repeat(64), { _, _, _ -> throw java.io.IOException("link cut") }, {}, swap, { true }, {}))
        assertEquals("OLD", old()); assertEquals(listOf("packs/de/index.json"), tree())
    }

    /** th hash pins th zip, not wh it unpacks 2: zeros shrink ~1000 : 1 ➡ a small download cd fill th fon */
    @Test fun aZipBombIsRefused() {
        val big = ByteArray(1 shl 20)
        val bomb = File(base, "src.zip").also { f ->
            ZipOutputStream(f.outputStream()).use { z ->
                z.putNextEntry(ZipEntry("index.json")); z.write("NEW".toByteArray()); z.closeEntry()
                z.putNextEntry(ZipEntry("abcdef0123.opus")); repeat((ZIP_MAX_BYTES / big.size).toInt() + 2) { z.write(big) }; z.closeEntry()
            }
        }
        assertTrue("th bomb itself is small", bomb.length() < 2_000_000)
        assertFalse(install(bomb))
        assertEquals("OLD", old()); assertEquals(listOf("packs/de/index.json"), tree())
    }

    @Test fun tooManyFilesIsRefused() {
        val many = File(base, "src.zip").also { f ->
            ZipOutputStream(f.outputStream()).use { z ->
                z.putNextEntry(ZipEntry("index.json")); z.write("NEW".toByteArray()); z.closeEntry()
                repeat(ZIP_MAX_FILES + 1) { i -> z.putNextEntry(ZipEntry("%08x.opus".format(i))); z.closeEntry() }
            }
        }
        assertFalse(install(many))
        assertEquals("OLD", old()); assertEquals(listOf("packs/de/index.json"), tree())
    }
}
