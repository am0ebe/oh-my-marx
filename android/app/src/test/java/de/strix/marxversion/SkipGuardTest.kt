package de.strix.marxversion

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 🧪 #727 (review_1225 "weak tsts"): a skipped tst = green + checks nothing, + nobody reads th SKIPPED lines
 * ➡ a tst may skip only behind a switch th caller sets on purpose: `-Pshots` (PNG tsts) · `-Plive` (real Matrix server)
 * found: `modeFlipsBeforeStored` skipped itself wh its race wasn't staged (CI, evy run til #693) · `tierFalls1PerDay`
 * hd its asserts inside an `if` (pt8) — this guard catches th 1st kind, th 2nd = review only
 */
class SkipGuardTest {
    private val root = File("src/test/java/de/strix/marxversion")
    private val skip = Regex("""\b(assumeTrue|assumeFalse|assumeThat|assumeNoException|assumeNotNull)\s*\(|@Ignore\b|@Disabled\b""")
    /** th line itself o th 2 above it name th switch (MatrixLiveTest: 3 assumes i a row, th 1st = `live`) */
    private val switch = Regex("""getProperty\("(shots|live)"\)|\bshots\b""")

    @Test fun onlyTheShotsAndLiveGatesMaySkip() {
        assertTrue("no tst sources at ${root.absolutePath}", root.isDirectory)
        val hits = root.walkTopDown().filter { it.isFile && it.extension == "kt" && it.name != "SkipGuardTest.kt" }.flatMap { f ->
            val lines = f.readLines()
            lines.mapIndexedNotNull { i, l ->
                if (l.trimStart().startsWith("import ") || l.trimStart().startsWith("//") || l.trimStart().startsWith("*")) return@mapIndexedNotNull null
                if (!skip.containsMatchIn(l)) return@mapIndexedNotNull null
                val near = lines.subList(maxOf(0, i - 2), i + 1).joinToString("\n")
                if (switch.containsMatchIn(near)) null else "${f.name}:${i + 1}  ${l.trim().take(100)}"
            }
        }.toList()
        assertTrue("🧪 a tst skips wo th -Pshots / -Plive switch ➡ assert instead (a skip = green, checks nothing):\n" +
            hits.joinToString("\n"), hits.isEmpty())
    }

    /** th guard itself: it must see a bare skip (else an empty hit list proves nothing) */
    @Test fun theGuardSeesABareSkip() {
        assertTrue(skip.containsMatchIn("""        org.junit.Assume.assumeTrue("store busy", staged)"""))
        assertTrue(skip.containsMatchIn("    @Ignore(\"later\") @Test fun x() {}"))
        assertTrue(!switch.containsMatchIn("""        org.junit.Assume.assumeTrue("store busy", staged)"""))
        assertTrue(switch.containsMatchIn("""    @Before fun gate() = assumeTrue("needs -Pshots", System.getProperty("shots") == "1")"""))
    }
}
