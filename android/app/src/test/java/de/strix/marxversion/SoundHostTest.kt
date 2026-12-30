package de.strix.marxversion

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import de.strix.marxversion.ui.CelebrationHost
import de.strix.marxversion.ui.CelebrationQueue
import de.strix.marxversion.ui.Fx
import de.strix.marxversion.ui.NewOrdenDialog
import de.strix.marxversion.ui.SickleSwoosh
import de.strix.marxversion.ui.Snd
import de.strix.marxversion.ui.Sounds
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 🔊 D-035 · 🦊 #444: th map itself, not only Sounds.play · day done ☭ = thud · new badge = chime · quote + krise = quiet */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = android.app.Application::class)
class SoundHostTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectRule)

    private fun played(s: Snd) = Sounds.poolOrNull()?.let { shadowOf(it).wasResourcePlayed(s.res) } == true
    private fun step(ms: Long) { rule.mainClock.advanceTimeBy(ms); rule.waitForIdle() }

    @Before fun on() { Sounds.reset(); Sounds.on = true }
    @After fun off() { Sounds.reset() }

    @Test fun celebrationMap() {
        val q = CelebrationQueue()
        rule.setContent { CelebrationHost(q) }
        rule.runOnUiThread { q.play(Fx.Krise) }; step(3000)
        assertEquals("krise = no sound", 0, Snd.entries.count(::played))
        rule.runOnUiThread { q.play(Fx.Quote) }; step(3000)
        assertEquals("quote hop = no sound", 0, Snd.entries.count(::played))
    }

    @Test fun dayDoneThudsOnTheHit() {
        // "remove animations" off, else th still picture shows + thuds at once (♿ path)
        android.provider.Settings.Global.putFloat(rule.activity.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        assertFalse(de.strix.marxversion.ui.reducedMotion(rule.activity))
        rule.mainClock.autoAdvance = false        // else "idle" = th whole swing is over
        rule.setContent { SickleSwoosh({}) }
        rule.mainClock.advanceTimeBy(200); assertFalse("still swinging", played(Snd.THUD))
        rule.mainClock.advanceTimeBy(de.strix.marxversion.ui.SWOOSH_HIT_MS + 100)
        assertTrue("☭ BAM = thud", played(Snd.THUD)); assertFalse(played(Snd.CHIME))
    }

    @Test fun newBadgeChimes() {
        rule.setContent { NewOrdenDialog(listOf(de.strix.marxversion.logic.Orden.entries.first())) {} }
        step(100)
        assertTrue("new badge = chime", played(Snd.CHIME))
    }
}
