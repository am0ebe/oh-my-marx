package de.strix.marxversion

import de.strix.marxversion.data.DayLog
import de.strix.marxversion.data.Plan
import de.strix.marxversion.data.PlanDay
import de.strix.marxversion.data.PlanLock
import de.strix.marxversion.logic.NextUnlock
import de.strix.marxversion.logic.OLD_AMEN
import de.strix.marxversion.logic.UnlockStats
import de.strix.marxversion.logic.isOpen
import de.strix.marxversion.logic.nextUnlock
import de.strix.marxversion.logic.planReadDays
import de.strix.marxversion.logic.againMark
import de.strix.marxversion.logic.planIndex
import de.strix.marxversion.logic.plansDone
import de.strix.marxversion.logic.startedPlans
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** 🔢 plan versioning (D-042) + 🔒 1 plan ➡ 3 more ➡ all (D-133): logic/PlanUnlock.kt · data/Content.kt Plan.daysFor */
class PlanUnlockTest {
    private fun day(vararg ids: String) = PlanDay(ids.toList())
    private fun plan(id: String, lock: PlanLock? = null, ver: Int = 1, days: List<PlanDay> = listOf(day("1,1")),
                     old: Map<String, List<PlanDay>> = emptyMap()) = Plan(id, "📕", id, id, "", "", days, ver, old, lock)
    private val next = PlanLock(days = 7)
    private val rest = PlanLock(days = 21, plans = 1)
    private val all = listOf(plan("start")) + listOf("a", "b", "c").map { plan(it, next) } + listOf("x", "y").map { plan(it, rest) }
    private fun open(s: UnlockStats, mine: Set<String> = emptySet()) = all.filter { isOpen(it, s, mine, false) }.map { it.id }.toSet()

    @Test fun daysFor_pinsTheCutUStartedOn() {
        val v1 = listOf(day("1,1"), day("1,2"), day("1,3"))
        val v2 = listOf(day("1,1", "1,2"), day("1,3"))
        val p = plan("wf", ver = 2, days = v2, old = mapOf("1" to v1))
        assertSame(v1, p.daysFor(null))   // started b4 versioning = v1
        assertSame(v1, p.daysFor(1))
        assertSame(v2, p.daysFor(2))
        assertSame(v2, p.daysFor(9))      // unknown ➡ current
    }

    @Test fun one_thenThree_thenAll() {
        assertEquals(setOf("start"), open(UnlockStats()))
        assertEquals(setOf("start"), open(UnlockStats(readDays = 6)))
        assertEquals(setOf("start", "a", "b", "c"), open(UnlockStats(readDays = 7)))
        assertEquals(6, open(UnlockStats(readDays = 21)).size)
        assertEquals("a finished plan opens th rest, th 3 still want their 7 days", setOf("start", "x", "y"), open(UnlockStats(plansDone = 1)))
        assertTrue("DEV switch", all.all { isOpen(it, UnlockStats(), emptySet(), dev = true) })
    }

    @Test fun aPlanUStartedStaysYours() {
        val logs = listOf(DayLog("2026-12-01", "x", 0), DayLog("2026-12-02", OLD_AMEN, 0))
        assertEquals(setOf("x", "b"), startedPlans(logs, "b"))
        assertEquals(setOf("start", "x", "b"), open(UnlockStats(), startedPlans(logs, "b")))
        assertEquals(setOf("x"), startedPlans(logs, null))
    }

    /** an old Amen counts 4 th streak (D-132), not as "really read" */
    @Test fun oldAmenDaysDontUnlock() {
        val logs = (1..9).map { DayLog("2026-12-0$it", if (it <= 6) OLD_AMEN else "start", it) }
        assertEquals(3, planReadDays(logs))
        assertEquals(9, de.strix.marxversion.logic.readingDays(logs))
    }

    @Test fun theOneLineSaysWhatComesNext() {
        fun line(s: UnlockStats) = nextUnlock(all, open(s), s)
        assertEquals(NextUnlock(3, 7, false), line(UnlockStats()))
        assertEquals(NextUnlock(3, 2, false), line(UnlockStats(readDays = 5)))
        assertEquals(NextUnlock(2, 14, true), line(UnlockStats(readDays = 7)))
        assertNull(line(UnlockStats(readDays = 21)))
        assertFalse("nvr '0 more days'", line(UnlockStats(readDays = 20))!!.daysLeft < 1)
    }

    /** 🐛 cali #843: "Start plan" on a finished plan = no part 2 read ➡ th btn shows only if there is 1 */
    @Test fun startBtnOnlyIfAPartIsLeft() {
        for (n in 0..7) {
            val done = (0 until n).map { DayLog("2026-12-0${it + 1}", "x", it) }
            assertEquals("$n of 7 read", de.strix.marxversion.logic.planIndex(done, 7, "2026-12-30") == null,
                de.strix.marxversion.logic.planOver(done.map { it.planDay }.toSet(), 7))
        }
    }

    /** 🔁 D-135: a new round starts at part 1, th old days stay counted · not on th day it was finished (same log row) */
    @Test fun aFinishedPlanCanBeReadAgain() {
        val index = ::planIndex; val mark = ::againMark
        fun log(d: List<DayLog>, a: Set<String>) = de.strix.marxversion.logic.planLog(d, "x", a)
        val round1 = listOf(DayLog("2026-12-01", "x", 0), DayLog("2026-12-02", "x", 1), DayLog("2026-12-02", "y", 0))
        assertNull("half read", mark(log(round1.take(1), emptySet()), "x", 2, "2026-12-09"))
        assertNull("finished today", mark(log(round1, emptySet()), "x", 2, "2026-12-02"))
        val m = mark(log(round1, emptySet()), "x", 2, "2026-12-03")
        assertEquals("x|2026-12-02", m)
        val again = setOf(m!!, "y|2026-12-30", "x|broken", "x|2026-11-01")   // oth plan · nonsense · an older round
        assertEquals("part 1 again, same day as th tap", 0, index(log(round1, again), 2, "2026-12-03"))
        val round2 = round1 + DayLog("2026-12-03", "x", 0)
        assertEquals(1, index(log(round2, again), 2, "2026-12-04"))
        assertEquals("still a finished plan", 1, plansDone(listOf(plan("x", days = listOf(day("a"), day("b")))), mapOf("x" to round2.filter { it.planId == "x" }.map { it.planDay }.distinct().size)))
        val end = round2 + DayLog("2026-12-04", "x", 1)
        assertNull(index(log(end, again), 2, "2026-12-05"))
        assertEquals("+ a 3rd round", "x|2026-12-04", mark(log(end, again), "x", 2, "2026-12-05"))
    }

    @Test fun plansDone_countsAnyCut() {
        val p = plan("wf", ver = 2, days = listOf(day("a"), day("b"), day("c")), old = mapOf("1" to listOf(day("a"), day("b"))))
        assertEquals(1, plansDone(listOf(p), mapOf("wf" to 2)))   // finished v1 (2 days) = done, though v2 hs 3
        assertEquals(0, plansDone(listOf(p), mapOf("wf" to 1)))
    }
}
