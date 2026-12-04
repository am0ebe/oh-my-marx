package de.strix.marxversion

import android.media.AudioManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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
import org.robolectric.shadows.ShadowSoundPool

/** 🔊 D-035: 3 tiny sounds · ⚙️ switch dflt off · follow th ringer · reader turn = rustle */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class SoundTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>(effectRule)

    private val app get() = rule.activity.application as MarxApp
    private fun ringer(mode: Int) { app.getSystemService(AudioManager::class.java).ringerMode = mode }
    private fun shadow(): ShadowSoundPool? = Sounds.poolOrNull()?.let { shadowOf(it) }
    private fun played(s: Snd) = shadow()?.wasResourcePlayed(s.res) == true

    @Before fun fresh() { Sounds.reset(); ringer(AudioManager.RINGER_MODE_NORMAL)
        kotlinx.coroutines.runBlocking { app.prefs.run { setSounds(false); setReadScroll(false); setReadScale(1f) } } }
    // ⚠️ no DataStore write here: runBlocking i @After (rule teardown) hung th JVM 10 min once ➡ @Before resets th pref
    @After fun off() { Sounds.reset() }

    @Test fun gate() {
        assertFalse("dflt off", de.strix.marxversion.data.Settings().sounds)
        assertTrue(Sounds.audible(true, AudioManager.RINGER_MODE_NORMAL))
        assertFalse(Sounds.audible(false, AudioManager.RINGER_MODE_NORMAL))
        assertFalse("vibrate = quiet", Sounds.audible(true, AudioManager.RINGER_MODE_VIBRATE))
        assertFalse("silent = quiet", Sounds.audible(true, AudioManager.RINGER_MODE_SILENT))
    }

    @Test fun offSilent_onPlays_muteSilent() {
        assertFalse(Sounds.play(app, Snd.THUD)); assertFalse("switch off ➡ no sound", played(Snd.THUD))
        Sounds.on = true
        Sounds.play(app, Snd.THUD); assertTrue("switch on ➡ thud", played(Snd.THUD))
        shadow()!!.clearPlayed(); ringer(AudioManager.RINGER_MODE_VIBRATE)
        assertFalse(Sounds.play(app, Snd.CHIME)); assertFalse("fon on vibrate ➡ no sound", played(Snd.CHIME))
    }

    private fun soundsOnViaPref() {
        rule.waitUntil(30_000) { rule.onAllNodesWithText("Today").fetchSemanticsNodes().isNotEmpty() }
        kotlinx.coroutines.runBlocking { app.prefs.setSounds(true) }
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[de.strix.marxversion.ui.AppVm::class.java]
        rule.waitUntil(10_000) { vm.settings.value.sounds }
        rule.waitUntil(10_000) { Sounds.on }
    }

    @Test fun switchMirrorsPref() {
        soundsOnViaPref()
        kotlinx.coroutines.runBlocking { app.prefs.setSounds(false) }
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[de.strix.marxversion.ui.AppVm::class.java]
        rule.waitUntil(10_000) { !vm.settings.value.sounds }
        rule.waitUntil(10_000) { !Sounds.on }
    }

    @Test fun pageTurnRustles_openDoesNot() {
        soundsOnViaPref()
        // sub = false 4 th tab: aftr midnight Today's greeting = "Midnight 🕯️ … Read fast." ➡ substring "Read" hit th greeting (#496 @1205 00:xx)
        val tap = { t: String, sub: Boolean -> rule.waitUntil(30_000) { rule.onAllNodesWithText(t, substring = sub).fetchSemanticsNodes().isNotEmpty() }
            rule.onAllNodesWithText(t, substring = sub).onFirst() }
        tap("Read", false).performClick(); tap("p. 49", true).performClick()
        rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
        assertFalse("opening a chapter = no rustle", played(Snd.RUSTLE))
        val first = "wealth of those societies"
        repeat(3) {
            if (played(Snd.RUSTLE)) return@repeat
            tap(first, true).performTouchInput { click(centerRight - Offset(24f, 0f)) }
            rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
        }
        assertTrue("right tap = turn = rustle", played(Snd.RUSTLE))
        assertEquals(0, listOf(Snd.THUD, Snd.CHIME).count(::played))
    }
}
