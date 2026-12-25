package de.strix.marxversion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.datastore.preferences.core.edit
import de.strix.marxversion.data.store
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 👆 D-057 (🦠 @1120 "swap"): i th 📖 book a passage tap o hold = turn (left half back · right half fwd) ·
 * double-tap = th passage menu · real app (MainActivity), Robolectric
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class ReaderGestureTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>(effectRule)

    /** 🐛 #352: DataStore = process-wide ➡ a tst th ends i 📜 (o w a pinched size) left th reader i scroll mode 4 th nxt one
     *  ➡ "3 right-taps, page 1 stays" (taps don't turn i 📜) · evy tst starts i 📖 at size 1 */
    @org.junit.Before fun freshReader() { kotlinx.coroutines.runBlocking {
        (rule.activity.application as MarxApp).prefs.run { setReadScroll(false); setReadScale(1f) } } }

    private fun has(t: String, exact: Boolean = false) = rule.onAllNodesWithText(t, substring = !exact).fetchSemanticsNodes().isNotEmpty()
    private fun tap(t: String, exact: Boolean = false) {
        rule.waitUntil(30_000) { has(t, exact) }
        rule.onAllNodesWithText(t, substring = !exact).onFirst().performClick()
    }
    private fun settle() { rule.mainClock.advanceTimeBy(1500); rule.waitForIdle() }
    /** 🐛 CI 1220 · 1229 · 1230 (#386): 📖 ⬄ 📜 = vm.setReadScroll ➡ DataStore write on th IO thread · waitForIdle doesn't see IO
     *  ➡ a slow runner went on i th OLD mode (all 3 reds sat right aftr tap("Scroll")) · wait 4 th stored mode, real ti, then settle */
    private fun storedScroll() = kotlinx.coroutines.runBlocking { (rule.activity.application as MarxApp).prefs.settings.first().readScroll }
    private fun mode(label: String, scroll: Boolean) {
        check(storedScroll() != scroll) { "$label: mode alr stored (leak fr an earlier tst?) ➡ th wait wd prove nothing" }
        tap(label)
        rule.waitUntil(10_000) { storedScroll() == scroll }
        settle()
    }
    private val first = "wealth of those societies"
    private fun passage() = rule.onAllNodesWithText(first, substring = true).onFirst()
    /** 👆 right half ➡ page 1 must leave · CI runs 1145 + 1163: th runner sometimes drops th 1st tap aftr opening (local 5/5 fine)
     *  ➡ wait real ti, retry ≤ 2× · a retry only happens while page 1 is still there ➡ nvr 2 turns */
    private fun tapRightTurns() {
        repeat(3) {
            if (!has(first)) return
            passage().performTouchInput { click(centerRight - Offset(24f, 0f)) }; settle()
            if (runCatching { rule.waitUntil(3_000) { !has(first) } }.isSuccess) return
        }
        // 🔍 1171: all 3 retries failed ➡ stuck state, not a dropped tap · can't repro (1 core · TZ=UTC: green) ➡ th CI log says why
        throw AssertionError("📖 3 right-taps, page 1 stays · ${why()}")
    }
    /** where page 1's passage sits (on screen o an off-screen/peek page?) · menu open? · th tree top */
    private fun why(): String {
        val root = runCatching { rule.onRoot().fetchSemanticsNode().boundsInRoot }.getOrElse { "≥ 2 roots (dialog/popup open?)" }
        val hits = rule.onAllNodesWithText(first, substring = true).fetchSemanticsNodes().map { it.boundsInRoot }
        return "root=$root · page-1 nodes=$hits · menu=${has("Note", true)} · tree:\n" +
            runCatching { rule.onRoot().printToString(maxDepth = 6) }.getOrDefault("?").take(3000)
    }

    /** 🐛 DEV 1009 (🦠 @1120): 1st tap on a fresh page = th menu, not a turn · no double-tap b4 (th old tst hid it) */
    @Test fun firstTapTurnsNoMenu() {
        tap("Read", true); tap("p. 49"); settle()
        // 🐛 old: ¶ = combinedClickable ➡ OnClick action + ripple over th whole ¶ on evy tap ("selected" look on th fon)
        assertFalse("📖 passage is not clickable (book detector owns taps)",
            passage().fetchSemanticsNode().config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick))
        passage().performTouchInput { click(centerRight - Offset(24f, 0f)) }; settle()
        assertFalse("1 tap opens no menu", has("Note", true))
        assertFalse("1 tap right = next page", has(first))
    }

    /** ♿ QA @1223: page turn wo gestures (TalkBack actions menu): fwd leaves th page · back returns (was: no way back at all) */
    @Test fun talkBackTurnsPagesByAction() {
        tap("Read", true); tap("p. 49"); settle()
        fun actions() = rule.onAllNodesWithTag("bookPages").onFirst().fetchSemanticsNode().config
            .getOrElse(androidx.compose.ui.semantics.SemanticsActions.CustomActions) { emptyList() }
        fun act(label: String) { val a = actions().first { it.label == label }; rule.runOnUiThread { a.action() }; settle() }
        // pages = th whole book (prefaces sit b4 ch. 1) ➡ both ways r on offer here
        rule.waitUntil(5_000) { has(first) }
        assertEquals(listOf("Turn the page", "Previous page"), actions().map { it.label })
        act("Turn the page")
        rule.waitUntil(5_000) { !has(first) }
        assertEquals(listOf("Turn the page", "Previous page"), actions().map { it.label })
        act("Previous page")
        rule.waitUntil(5_000) { has(first) }
    }

    /** 🐛 qa_1120 #200: 📖 ⬄ 📜 stays on th same page · 📜 can scroll back up (was: batch feed, start = top) · Continue resumes */
    @Test fun modeToggleKeepsPage_scrollGoesBack_continueResumes() {
        tap("Read", true); tap("p. 49"); settle()
        tapRightTurns()
        assertFalse("on page 2", has(first))
        mode("Scroll", true)
        assertFalse("📜 opens at page 2, not th chapter top", has(first))
        // 👆 slow drags (no fling) back up, 1 by 1, til page 1 shows (old feed: nothing above th start ➡ nvr)
        val list = { rule.onAllNodes(androidx.compose.ui.test.hasScrollToIndexAction()).onFirst() }
        val drag = { down: Boolean -> list().performTouchInput {
            val a = Offset(centerX, top + 80f); val b = Offset(centerX, bottom - 80f)
            if (down) swipe(a, b, 900) else swipe(b, a, 900) }; settle() }
        var back = 0
        while (!has(first) && back < 6) { drag(true); back++ }
        assertTrue("📜 scrolls back up 2 page 1", has(first))
        repeat(back + 2) { drag(false) }
        mode("Pages", false)
        assertFalse("📖 lands where 📜 was (not page 1)", has(first))
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }; settle()
        assertTrue("Continue btn on th Read list", has("Continue"))
    }

    /** 🩹 #400: 📖 ⬄ 📜 flips th screen at once, not aftr th DataStore write (was: lag on a slow fon + CI race #386)
     *  ➡ a held write (DataStore = 1 writer at a ti) blocks setReadScroll · th chip + list must flip anyway · release ➡ stored */
    @Test fun modeFlipsBeforeStored() {
        tap("Read", true); tap("p. 49"); settle()
        val app = rule.activity.application as MarxApp
        val hold = kotlinx.coroutines.CompletableDeferred<Unit>()
        val held = kotlinx.coroutines.CompletableDeferred<Unit>()
        val writer = app.scope.launch { app.store.edit { held.complete(Unit); hold.await() } }
        try {
            // ⏰ #536 CI 1427: this tst hung th job ➡ nvr read th store while th write is held (a read can queue behind it =
            //   runBlocking on main waits 4ever, `finally` nvr runs) · held = writer still active · awaits get a timeout
            // ⏰ CI 1437: runBlocking here froze th main looper ➡ an earlier write (resumes on Main) cd block ours ➡ 10 s timeout
            //   ➡ waitUntil = real-ti wait that keeps th looper pumping
            // ⏰ CI 1452 · 1458: held nvr reached i 30 s (an earlier write still queued) ➡ th race isn't staged = no verdict
            //   on th mode flip ➡ skip, not fail (local + most CI runs stage it; root cause 🔵 todo)
            // 🔍 #693 CI 1671 still SKIPPED: th vm's writes (viewModelScope = Main) run their DataStore transform on th MAIN
            //   looper · a slow runner hs one i flight aftr settle() ➡ its transform sits i th paused looper's queue, ours behind it
            //   ➡ idle th looper i th wait (Thread.sleep alone nvr runs it)
            // 🧪 #727: th skip is gone · since th looper fix th race was staged i evy CI run read (1674 · 1685 · 1704 · 1706 · 1713:
            //   STARTED, no SKIPPED line) ➡ a skip here = a green tst th checks nothing ➡ not staged = red, w th reason
            //   (`SkipGuardTest`: only th -Pshots / -Plive gates may skip)
            val staged = runCatching { rule.waitUntil(30_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); held.isCompleted } }.isSuccess
            assertTrue("store busy 30 s ➡ th held write nvr started = race not staged, no verdict on th mode flip " +
                "(an earlier write still queued? ➡ ck wh writes aftr settle())", staged)
            tap("Scroll"); settle()
            assertTrue("write still held", writer.isActive)
            assertTrue("chip flipped 2 📖 Pages b4 th write", has("Pages"))
            assertTrue("📜 list shows", rule.onAllNodes(androidx.compose.ui.test.hasScrollToIndexAction()).fetchSemanticsNodes().isNotEmpty())
        } finally { hold.complete(Unit) }
        rule.waitUntil(30_000) { writer.isCompleted }
        rule.waitUntil(10_000) { storedScroll() }
    }

    @Test fun tapTurnsDoubleTapOpensMenu() {
        tap("Read", true); tap("p. 49"); settle()
        // 👆👆 ➡ menu (Note · Copy …), page stays
        passage().performTouchInput { doubleClick() }; settle()
        assertTrue("double-tap opens th passage menu", has("Note", true))
        assertTrue(has(first))
        // 👆👆 again = menu closes · CI run 1145: a tap w th menu still open didn't turn (local did) ➡ turn only on a bare page
        passage().performTouchInput { doubleClick() }; settle()
        assertFalse("2nd double-tap closes th menu", has("Note", true))
        // 👆 right half ➡ nxt page (page 1 leaves th composition)
        tapRightTurns()
        assertFalse("tap right = next page", has(first))
        // 👆 tap left ➡ back 2 page 1
        rule.onRoot().performTouchInput { click(Offset(60f, centerY)) }; settle()
        assertTrue("tap left = back", has(first))
    }

    /** D-065 (🦠 @1120 via M8 #218): hold a passage = its menu, i 📖 AND 📜 · hold nvr turns */
    @Test fun holdOpensMenuInBothModes() {
        tap("Read", true); tap("p. 49"); settle()
        passage().performTouchInput { longClick(center) }; settle()
        assertTrue("📖 hold = menu", has("Note", true))
        assertTrue("📖 hold doesn't turn", has(first))
        passage().performTouchInput { longClick(center) }; settle()   // hold again = menu closes
        // 🔍 CI 1220: "📜 hold = menu" red ➡ suspect: menu not closed b4 th mode flip ➡ wait 4 it, say why if not
        if (runCatching { rule.waitUntil(3_000) { !has("Note", true) } }.isFailure)
            throw AssertionError("📖 2nd hold, menu stays · ${why()}")
        mode("Scroll", true)
        passage().performTouchInput { longClick(center) }; settle()
        if (!has("Note", true)) throw AssertionError("📜 hold = menu · ${why()}")
        mode("Pages", false)
    }
}
