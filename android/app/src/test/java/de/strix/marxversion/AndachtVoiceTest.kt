package de.strix.marxversion

import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** 📚 🦠 @1205: th active plan's day lives on th Plans tab top (Today = PlanHome: which part + 1 btn, D-132) · 🕯️ Andacht = txt only, no 🔊 ("doesn't need voice") */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class AndachtVoiceTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)

    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun tag(t: String) = rule.onAllNodesWithTag(t).fetchSemanticsNodes().isNotEmpty()

    @Test fun planDayOnPlansTab_andachtWithoutVoice() {
        val app = ApplicationProvider.getApplicationContext<MarxApp>()
        runBlocking { app.prefs.startPlan("30tage", de.strix.marxversion.logic.Now.date().toString(), 2) }
        ActivityScenario.launch(MainActivity::class.java).use {
            repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
            rule.waitUntil(30_000) { tag("planHome") }
            assertTrue("Today = today's part + 1 btn, not th txt", !tag("planToday") && !has("Day complete!") && !has("Devotional"))
            rule.onAllNodesWithText("Plans").onFirst().performClick()
            rule.waitUntil(30_000) { tag("planToday") }
            rule.waitUntil(30_000) { has("Devotional") }
            assertTrue("plan day + its Amen btn on Plans", has("Day complete!"))
            assertTrue("Andacht = no 🔊", rule.onAllNodesWithContentDescription("Listen to devotional").fetchSemanticsNodes().isEmpty())
        }
    }
}
