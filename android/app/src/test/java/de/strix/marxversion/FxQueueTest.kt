package de.strix.marxversion

import de.strix.marxversion.ui.Celebration
import de.strix.marxversion.ui.CelebrationQueue
import de.strix.marxversion.ui.Fx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 🎉 1 celebration at a ti (D-034 · design_system.md § 8): ui/Fx.kt CelebrationQueue
 * pure logic, no clock: th nxt item starts IN th `done()` call ➡ no fixed waits (was: Orden dialog aft a blind 2600 ms)
 */
class FxQueueTest {
    @Test fun twoRewardsSameTap_shownOneAfterTheOther_noDelay() {
        val q = CelebrationQueue()
        val amen = q.play(Fx.Quote)                      // Amen tap ➡ th small hop
        assertTrue(q.reward("orden"))                     // same tap earns a badge
        assertSame(amen, q.current)                       // fx 1st, badge waits
        assertEquals(1, q.queued.size)
        q.done(amen)                                      // fx ends ➡ badge dialog right now
        val badge = q.current
        assertTrue(badge is Celebration.Reward && badge.key == "orden")
        q.done(badge!!)
        assertNull(q.current)
        assertFalse(q.busy)
    }

    /** D-131: ☭ plays over th day-done pane (holds th queue) ➡ pane closed mid-swing: th badge still waits til ☭ is gone */
    @Test fun planDayDone_paneWithSwoosh_thenBadge() {
        val q = CelebrationQueue()
        assertTrue(q.reward("dayDone"))                   // PlanToday: before vm.dayDone
        val swoosh = q.hold()
        assertTrue(q.reward("orden"))                     // badge earned by th same day
        val pane = q.current
        assertTrue(pane is Celebration.Reward && pane.key == "dayDone")
        q.done(pane!!)
        assertNull("☭ still swinging", q.current)
        swoosh()
        val badge = q.current
        assertTrue(badge is Celebration.Reward && badge.key == "orden")
    }

    /** C2 · D-049: 1 big screen per tap · Stempeluhr ➡ T3 ➡ T4 ➡ badge, each only aftr th one b4 is done */
    @Test fun oneBigScreenPerTap_ladderOrder() {
        val q = CelebrationQueue()
        q.reward("dayDone"); q.reward("milestone"); q.reward("orden")
        listOf("dayDone", "milestone", "orden").forEach { k ->
            val c = q.current
            assertTrue("$k showing alone", c is Celebration.Reward && c.key == k)
            if (k == "dayDone") assertTrue("pane sees more due ➡ 'Wait … ▸'", q.queued.isNotEmpty())
            q.done(c!!)
        }
        assertNull(q.current)
    }

    /** 🦠 #831: ☭ only wh th day's reading is done ➡ exactly 1 call i th app, i th plan's own file */
    @Test fun sickleSwooshHasOneDoor() {
        val calls = java.io.File("src/main/java").walkTopDown().filter { it.extension == "kt" }.flatMap { f ->
            f.readLines().filter { "SickleSwoosh(" in it && "fun SickleSwoosh" !in it && !it.trimStart().startsWith("*") }.map { f.name } }.toList()
        assertEquals(listOf("PlanToday.kt"), calls)
    }

    @Test fun sameRewardKey_queuedOnce() {
        val q = CelebrationQueue()
        assertTrue(q.reward("orden"))
        assertFalse(q.reward("orden"))                    // flow re-emits while showing ➡ no 2nd dialog
        q.play(Fx.Quote)
        assertFalse(q.reward("orden"))
        assertEquals(1, q.queued.size)
    }

    @Test fun twoEffects_areTwoItems_fifo() {
        val q = CelebrationQueue()
        val a = q.play(Fx.Quote); val b = q.play(Fx.Quote)
        assertSame(a, q.current)
        q.done(b)                                         // cancel th waiting one
        q.done(a)
        assertNull(q.current)
    }

    @Test fun directFxHold_blocksQueue_untilReleased() {
        val q = CelebrationQueue()
        val release = q.hold()                            // a direct fx (☭ · confetti) shows
        q.reward("orden")
        assertNull(q.current)
        assertTrue(q.busy)
        release(); release()                              // idempotent
        assertTrue((q.current as? Celebration.Reward)?.key == "orden")
    }

    @Test fun drop_slotLeftScreen_unblocks() {
        val q = CelebrationQueue()
        q.reward("dayDone"); q.play(Fx.Krise)
        q.drop("dayDone")                                 // its RewardSlot left composition
        assertEquals(Fx.Krise,(q.current as Celebration.Effect).fx)
    }

    @Test fun chrome_perRoute() {
        assertEquals(Chrome.Root, chromeFor(null))
        assertEquals(Chrome.Root, chromeFor("today"))
        assertEquals(Chrome.Root, chromeFor("mine"))
        assertEquals(Chrome.Reader, chromeFor("chapter/{kap}?v={v}"))
        assertEquals(Chrome.Sub, chromeFor("plan/{id}"))
        assertEquals(Chrome.Sub, chromeFor("settings"))
        assertEquals(Chrome.Sub, chromeFor("hooked"))
    }
}
