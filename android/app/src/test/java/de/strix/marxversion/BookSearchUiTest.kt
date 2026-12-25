package de.strix.marxversion

import android.os.Looper
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 🔍 #710 search on th 📚 Read tab, th real app (D-116): type ➡ hits replace th chapters ➡ tap = reader at that ¶ ➡
 *  back = th hits r still there ➡ Back / ✕ = chapters again · typo = corrected + said · nothing = says so */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class BookSearchUiTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)

    private fun pump() { repeat(3) { shadowOf(Looper.getMainLooper()).idle() }; rule.mainClock.advanceTimeBy(600); rule.waitForIdle() }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    /** th search runs on a worker thread ➡ wait i real time, pumping th tst clock (debounce) */
    private fun waitFor(t: String) = rule.waitUntil(20_000) { pump(); has(t) }
    private fun type(t: String) { rule.onNode(hasSetTextAction()).performTextReplacement(t); pump() }

    private fun open(sc: ActivityScenario<MainActivity>) {
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
        rule.waitUntil(30_000) { has("Today") }
        rule.onAllNodesWithText("Read").onFirst().performClick(); pump()
        rule.waitUntil(15_000) { has("Search the book") }
    }

    @Test fun typeFindOpenBackClear() {
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            open(sc)
            assertTrue("chapters r there b4 a search", has("Prefaces"))
            rule.onAllNodesWithTag("bookSearchClear").assertCountEquals(0)

            // 1 letter = still th chapters
            type("i"); assertTrue(has("Prefaces")); rule.onAllNodesWithTag("searchCount").assertCountEquals(0)

            type("immense accumulation")
            waitFor("Passages found: ")
            assertTrue("th hit's ref", has("Capital 1,1"))
            assertTrue("a cut o th ¶ w th hit", has("immense accumulation of commodities"))
            assertTrue("chapter list gone while searching", !has("Prefaces"))

            // tap th hit ➡ th reader, at that ¶
            rule.onAllNodesWithText("immense accumulation of commodities", substring = true).onFirst().performClick(); pump()
            rule.waitUntil(15_000) { pump(); has("wealth of those societies") && !has("Passages found") }

            // back ➡ th same hits (not an empty field)
            sc.onActivity { it.onBackPressedDispatcher.onBackPressed() }; pump()
            waitFor("Passages found: ")
            assertTrue(has("immense accumulation of commodities"))

            // Back again = th search ends, th app stays on Read w its chapters
            sc.onActivity { it.onBackPressedDispatcher.onBackPressed() }; pump()
            rule.waitUntil(15_000) { pump(); has("Prefaces") }
            assertTrue(has("Search the book"))
        }
    }

    @Test fun typoIsSaid_nothingIsSaid_clearBringsChaptersBack() {
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            open(sc)
            type("labuor power")
            waitFor("Showing results for “labour power”")
            assertTrue(has("Passages found: "))

            type("xyzzyqwert")
            waitFor("Nothing found")

            rule.onNodeWithTag("bookSearchClear").performClick(); pump()
            rule.waitUntil(15_000) { pump(); has("Prefaces") }
            rule.onAllNodesWithTag("searchCount").assertCountEquals(0)

            // a ref jumps straight there
            type("13,105"); waitFor("Capital 13,105")
        }
    }
}
