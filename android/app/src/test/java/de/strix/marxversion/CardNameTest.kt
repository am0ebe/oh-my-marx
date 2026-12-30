package de.strix.marxversion

import android.os.Looper
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ♿ CI 1700 (review_1225): Today's quote card = th Amen button, 355 × 394 dp · its name (th quote) sat on th bitmap inside
 * it, + th bitmap is drawn off th main thread ➡ til it arrived TalkBack met a big button th said nothing (only th slower
 * runner caught it, A11yAuditTest "tappable, says nothing") ➡ th name must sit on th tappable node ITSELF: th unmerged
 * tree shows where a property was set, so this is red th old way no matter how fast th bitmap comes
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class CardNameTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)

    @org.junit.Before fun noAmenYet() = kotlinx.coroutines.runBlocking { uiApp().prefs.setQuoteDay("-"); Unit }   // anoth tst may hv said it (prefs outlive a tst)

    @Test fun todaysCardCarriesItsNameItself() {
        ActivityScenario.launch(MainActivity::class.java).use {
            repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
            rule.waitUntil(30_000) { rule.onAllNodesWithText("Today", substring = true).fetchSemanticsNodes().isNotEmpty() }
            val amenCards = rule.onAllNodes(SemanticsMatcher("a card th is th Amen button") { n ->
                n.config.getOrNull(SemanticsActions.OnClick)?.label == "Say Amen"&& n.config.getOrNull(SemanticsProperties.Role) == Role.Button
            }, useUnmergedTree = true).fetchSemanticsNodes()
            assertTrue("Today shows th day's card as th Amen button", amenCards.isNotEmpty())
            amenCards.forEach { n ->
                val name = n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ").orEmpty()
                assertTrue("th card's own node says th quote (not only th bitmap inside it), got '$name'", name.length > 10)
            }
        }
    }
}
