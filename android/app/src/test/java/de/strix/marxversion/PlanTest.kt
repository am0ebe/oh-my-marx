package de.strix.marxversion

import de.strix.marxversion.data.DayLog
import de.strix.marxversion.logic.planIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 📖 reading plan = continuous: nvr th same day 2× */
class PlanTest {
    private fun log(d: String, day: Int) = DayLog(d, "p", day)

    @Test fun startsAtZero() = assertEquals(0, planIndex(emptyList(), 5, "2026-11-01"))

    @Test fun nextDayAdvances() = assertEquals(1, planIndex(listOf(log("2026-11-01", 0)), 5, "2026-11-02"))

    @Test fun todayStaysAfterDone() = assertEquals(1, planIndex(listOf(log("2026-11-01", 0), log("2026-11-02", 1)), 5, "2026-11-02"))

    @Test fun skippedDaysDontRepeat() =
        assertEquals(3, planIndex(listOf(log("2026-11-01", 0), log("2026-11-02", 1), log("2026-11-03", 2)), 5, "2026-11-09"))

    @Test fun finishedPlanNeverRepeatsLastPage() {
        val all = (0..4).map { log("2026-11-0${it + 1}", it) }
        assertNull(planIndex(all, 5, "2026-11-06"))        // old: showed day 5 again + a 2nd "Tag geschafft"
        assertEquals(4, planIndex(all, 5, "2026-11-05"))   // th day it finished stays visible
    }

    /** review_1225: a plan wo days + a log 4 today = `coerceIn(0, -1)` = IllegalArgumentException on Today */
    @Test fun planWithoutDaysIsFinishedNotACrash() {
        assertNull(planIndex(listOf(log("2026-11-01", 0)), 0, "2026-11-01"))
        assertNull(planIndex(emptyList(), 0, "2026-11-01"))
    }

    /** review_1225: cold Plans tab = open-set still empty ➡ an unlocked plan counted as locked ➡ `lock!!` = NPE */
    @Test fun planWithoutALockIsNeverLocked() {
        fun plan(id: String, lock: de.strix.marxversion.data.PlanLock?) =
            de.strix.marxversion.data.Plan(id, "📖", "t", "t", "d", "d", emptyList(), lock = lock)
        val free = plan("frei", null); val secret = plan("geheim", de.strix.marxversion.data.PlanLock(streak = 7))
        assertEquals(false, free.lockedFor(emptySet()))
        assertEquals(true, secret.lockedFor(emptySet()))
        assertEquals(false, secret.lockedFor(setOf("geheim")))
        assertEquals(true, secret.lockedFor(setOf("frei")))
    }

    /** review_1225: page turn re-checks its bounds aftr th animation (th 🎧 follow may hv moved th page meanwhile) */
    @Test fun pageTurnNeverLeavesTheBook() {
        fun turned(i: Int, by: Int, last: Int) = de.strix.marxversion.ui.turned(i, by, last)
        assertEquals(5, turned(4, +1, 707)); assertEquals(3, turned(4, -1, 707))
        assertEquals("alr on th last page (follow jumped there mid-turn)", 707, turned(707, +1, 707))
        assertEquals(0, turned(0, -1, 707))
        assertEquals("empty book = page 0, not −1", 0, turned(0, +1, -1))
    }

    /** review_1225: time wheel i ASCII digits on evy fon (Arabic-Indic default digits = ٠٧ next 2 a 07:00 row) */
    @Test fun timeWheelDigitsIgnoreTheFonsLocale() {
        val old = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG-u-nu-arab"))
            assertEquals("٠٧", String.format("%02d", 7))   // th trap is real on this JVM, else th nxt line proves nothing
            assertEquals("07", de.strix.marxversion.ui.twoDigits(7)); assertEquals("23", de.strix.marxversion.ui.twoDigits(23))
        } finally { java.util.Locale.setDefault(old) }
    }
}
