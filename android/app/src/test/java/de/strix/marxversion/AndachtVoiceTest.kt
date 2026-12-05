package de.strix.marxversion

import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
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

/** 🔊 D-087: Today's 🕯️ Andacht hs its own 🔊 (id `a:<plan>:<day>`) = AI pack clip only
 *  D-101 (🦠 @1205 "no Android TTS ANYwhere"): no pack on th fon (tst = offline) ➡ no 🔊 at all (was: phone voice) */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class AndachtVoiceTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)

    @Test fun noPack_noListen() {
        val app = ApplicationProvider.getApplicationContext<MarxApp>()
        runBlocking { app.prefs.startPlan("30tage", LocalDate.now().toString(), 2) }
        ActivityScenario.launch(MainActivity::class.java).use {
            repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
            rule.waitUntil(30_000) { rule.onAllNodesWithText("Devotional", substring = true).fetchSemanticsNodes().isNotEmpty() }
            rule.waitForIdle()
            assertTrue("no pack ➡ no 🔊 (no phone voice)",
                rule.onAllNodesWithContentDescription("Listen to devotional").fetchSemanticsNodes().isEmpty())
        }
    }
}
