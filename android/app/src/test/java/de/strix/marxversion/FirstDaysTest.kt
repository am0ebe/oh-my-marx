package de.strix.marxversion

import android.Manifest
import android.app.Activity
import android.os.Looper
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 🚪 D-134 a new reader's 1st days, th real app: no question b4 th 1st part is read · a part left halfway opens where u were */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class FirstDaysTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)
    private val app get() = uiApp()
    private val day get() = de.strix.marxversion.logic.Now.date()

    private fun pump() { repeat(3) { shadowOf(Looper.getMainLooper()).idle() }; rule.mainClock.advanceTimeBy(600); rule.waitForIdle() }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun wait(what: String, ok: () -> Boolean) = rule.waitUntil(what, 30_000) { pump(); ok() }
    private fun pos() = runBlocking { app.prefs.planPos() }

    /** a stranger hs nothing yet: marks + days oth test classes left behind = not `fresh` ➡ no 1st quote (full run red, alone green) */
    private fun clear() = runBlocking {
        app.db.logs().everyDay().forEach { app.db.logs().undoDay(it.date) }
        app.db.marks().every().map { it.verseId }.chunked(500).forEach { app.db.marks().drop(it) }
    }
    @Before fun b() { clear(); runBlocking {
        app.prefs.ordenShown(de.strix.marxversion.logic.Orden.entries.map { it.name }.toSet())
        app.prefs.setPlanPos(null); app.prefs.startPlan("30tage", day.toString(), 2) } }
    @After fun a() = clear()

    private fun askedFor(sc: ActivityScenario<MainActivity>): Boolean {
        var hit = false
        sc.onActivity { act: Activity ->
            hit = generateSequence { shadowOf(act).nextStartedActivityForResult }.any {
                it.intent.getStringArrayExtra("androidx.activity.result.contract.extra.PERMISSIONS")?.contains(Manifest.permission.POST_NOTIFICATIONS) == true
            } || shadowOf(act).lastRequestedPermission?.requestedPermissions?.contains(Manifest.permission.POST_NOTIFICATIONS) == true
        }
        return hit
    }

    private fun openPart() {
        wait("home") { has("Read today's part") }
        rule.onAllNodesWithText("Read today's part").onFirst().performScrollTo().performClick()
        wait("plan part") { rule.onAllNodesWithTag("planToday").fetchSemanticsNodes().isNotEmpty() }
        repeat(3) { pump() }
    }
    private fun top() = rule.onNodeWithTag("planToday", useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y

    @Test fun notificationsAreAskedAfterTheFirstReadDay() {
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            wait("home") { has("Read today's part") }
            repeat(4) { pump() }
            assertTrue("nothing asked b4 th 1st part", !askedFor(sc))
            assertTrue("no \"7 to go to 7\" on day 0", !has("to go to"))
            // D-139: a stranger's 1st screen = 1 sentence o Marx + its plain words, wo scrolling
            wait("Marx on screen 1") { rule.onAllNodesWithTag("firstQuote", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            val q = rule.onNodeWithTag("firstQuote", useUnmergedTree = true).fetchSemanticsNode()
            assertTrue("vampire", has("vampire-like") && has("draining the people who work today"))
            assertTrue("above th tab bar: ${q.positionInRoot.y} + ${q.size.height}", q.positionInRoot.y + q.size.height < (891 - 100) * 3)
            openPart()
            rule.onAllNodesWithText("Day complete!", substring = true).onFirst().performScrollTo().performClick()
            wait("reward") { has("in a row") }
            assertTrue("not on top o th reward", !askedFor(sc))
            rule.onAllNodes(hasText("Clock out")).onFirst().performClick()
            wait("asked now") { askedFor(sc) }
        }
    }

    /** #884: th quote pushed "Bring it back" off screen 1 (update tst red on Android 17) ➡ both fit, short screen, EN */
    @Config(qualifiers = "w411dp-h731dp-420dpi")
    @Test fun bringItBackAndTheQuoteFitOnAShortScreen() {
        ActivityScenario.launch(MainActivity::class.java).use {
            wait("home") { has("Read today's part") }
            wait("quote") { rule.onAllNodesWithTag("firstQuote", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            val fold = (731 - 106) * 420 / 160f   // 82 tab bar + 24 status bar (Robolectric hs none), measured on th Android 17 emulator
            for (n in listOf(rule.onNodeWithText("Bring it back"), rule.onNodeWithText("draining the people", substring = true), rule.onNodeWithText("Read today's part"))) {
                val s = n.fetchSemanticsNode()
                assertTrue("off screen 1: ${s.positionInRoot.y} + ${s.size.height} > $fold", s.positionInRoot.y + s.size.height < fold)
            }
        }
    }

    @Test fun aPartLeftHalfwayOpensThere() {
        var left = 0f
        ActivityScenario.launch(MainActivity::class.java).use {
            openPart()
            val start = top()
            repeat(3) { rule.onNodeWithTag("plansList").performTouchInput { swipeUp(durationMillis = 400) }; pump() }
            left = top()
            assertTrue("really scrolled ($start ➡ $left)", start - left > 800)
            wait("spot saved") { pos() != null }
            // oth tab ➡ back
            rule.onAllNodesWithText("Today").onFirst().performClick()
            openPart()
            assertEquals("back aftr a tab switch", left, top(), 60f)
        }
        // a new app start
        ActivityScenario.launch(MainActivity::class.java).use {
            openPart()
            assertEquals("back aftr a restart", left, top(), 60f)
        }
        // anoth day's spot ➡ top
        assertNotNull(pos())
        runBlocking { app.prefs.setPlanPos(pos()!!.replace("30tage|0|", "30tage|7|")) }
        ActivityScenario.launch(MainActivity::class.java).use {
            openPart(); repeat(4) { pump() }
            assertTrue("anoth day starts at th top: ${top()}", top() > 0)
        }
    }
}
