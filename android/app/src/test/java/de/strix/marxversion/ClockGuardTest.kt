package de.strix.marxversion

import de.strix.marxversion.logic.Feast
import de.strix.marxversion.logic.Now
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 🕰️ #693: th app asks 1 clock (logic/Now.kt) ➡ UI tsts pin th day (ShotsApp.PLAIN_DAY) + can't go red by th calendar
 * found @1224 00:26: `ReaderGestureTest.tapTurnsDoubleTapOpensMenu` red 2/2 on a clean tree = 🎄 gift-plan dialog (any app open
 * 1224-1226) + 🦉 night badge dialog (a read 00-04 h) = a 2nd window ➡ "2 roots" / taps land on th dialog
 * (same class as SoundTest's "Midnight … Read fast." @1205 · th CI reds 1145 · 1163 · 1171 · 1220 fit: night pushes, Black Friday)
 */
class ClockGuardTest {
    @After fun back() { Now.clock = null }

    private fun at(y: Int, m: Int, d: Int, h: Int = 12): Clock = ZoneId.systemDefault().let { z ->
        Clock.fixed(LocalDateTime.of(y, m, d, h, 0).atZone(z).toInstant(), z) }

    /** ratchet at 0: a direct `.now()` i main = a screen th tsts can't pin */
    @Test fun mainAsksOnlyNow() {
        val root = File("src/main/java/de/strix/marxversion")
        val re = Regex("""\b(LocalDate|LocalTime|LocalDateTime|ZonedDateTime|OffsetDateTime|Year|YearMonth|MonthDay)\.now\(""")
        val hits = root.walkTopDown().filter { it.isFile && it.extension == "kt" && it.name != "Now.kt" }.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, l -> if (re.containsMatchIn(l)) "${f.relativeTo(root)}:${i + 1}  ${l.trim().take(90)}" else null }
        }.toList()
        assertTrue("no sources found at ${root.absolutePath}", root.isDirectory)
        assertTrue("🕰️ wall clock read outside logic/Now.kt ➡ use Now.date() / Now.time() / Now.dateTime():\n" + hits.joinToString("\n"), hits.isEmpty())
    }

    @Test fun pinnedClockDrivesDayHourAndFeast() {
        Now.clock = at(2026, 12, 24, 0)
        assertEquals(LocalDate.of(2026, 12, 24), Now.date())
        assertEquals("th hour th night badge asks (< 4)", 0, Now.time().hour)
        assertEquals(Feast.WEIHNACHTEN, Feast.on(Now.date()))
        assertEquals(LocalDateTime.of(2026, 12, 24, 0, 0), Now.dateTime())
        assertEquals("today() = th DayLog key follows th same clock", "2026-12-24", de.strix.marxversion.logic.today())
    }

    /** th day evy UI tst runs on: no feast · noon (DAY greeting, no night badge) */
    @Test fun plainDayIsPlain() {
        Now.clock = PLAIN_DAY
        assertNull("PLAIN_DAY is a feast ➡ pick anoth day", Feast.on(Now.date()))
        assertEquals(12, Now.time().hour)
        assertEquals(de.strix.marxversion.logic.DayTime.DAY, de.strix.marxversion.logic.DayTime.at(Now.time().hour))
    }

    /** th 🎄 gift = wh popped th dialog on 1224: only on th feast, once (opened ➡ not again) */
    @Test fun xmasGiftOpensOnlyOnTheFeast() {
        val lock = de.strix.marxversion.data.PlanLock(feast = "WEIHNACHTEN")
        val gift = de.strix.marxversion.data.Plan("weihnachten", "🎄", "", "", "", "", emptyList(), lock = lock)
        fun opens(c: Clock, opened: Set<String> = emptySet()): List<String> {
            Now.clock = c
            return de.strix.marxversion.logic.eventOpens(listOf(gift), Now.date(), 0, opened, amenDay = false)
        }
        assertEquals(listOf("weihnachten"), opens(at(2026, 12, 24)))
        assertEquals(listOf("weihnachten"), opens(at(2026, 12, 26)))
        assertEquals(emptyList<String>(), opens(at(2026, 12, 24), setOf("weihnachten")))
        assertEquals(emptyList<String>(), opens(PLAIN_DAY))
    }

    @Test fun noClockMeansSystemClock() {
        Now.clock = null
        val before = LocalDateTime.now().minusSeconds(2)
        assertTrue("system clock, read fresh", !Now.dateTime().isBefore(before) && !Now.dateTime().isAfter(LocalDateTime.now().plusSeconds(2)))
    }
}
