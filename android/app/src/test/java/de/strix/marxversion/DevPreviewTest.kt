package de.strix.marxversion

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import de.strix.marxversion.data.Settings
import de.strix.marxversion.logic.Feast
import de.strix.marxversion.ui.AppVm
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** 🎉 #438 · D-095: DEV "Holiday preview" switch, dflt off ➡ DEV app looks like th normal one (bar th blue icon) */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class DevPreviewTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>(effectRule)

    private val noFeast = LocalDate.parse("2026-11-29")   // no feast that day
    private val workbench = "🪝 Hooked mode — workbench"

    @Test fun gate() {
        assertFalse("dflt = normal app", AppVm.previewOn(Settings(), dev = true))
        assertTrue(AppVm.previewOn(Settings(devPreview = true), dev = true))
        assertFalse("stable ignores th DEV switch", AppVm.previewOn(Settings(devPreview = true), dev = false))
        assertTrue("🧪 Testmodus = stable's own way in", AppVm.previewOn(Settings(testMode = true), dev = false))
        assertFalse("unlock-all ≠ preview", AppVm.previewOn(Settings(devUnlock = true), dev = true))
        assertNull("off ➡ a left-over preview is ignored", AppVm.feastShown(Feast.HALLOWEEN, Settings(), noFeast, dev = true))
        assertEquals(Feast.HALLOWEEN, AppVm.feastShown(Feast.HALLOWEEN, Settings(devPreview = true), noFeast, dev = true))
        assertEquals("real calendar stays", Feast.HALLOWEEN, AppVm.feastShown(null, Settings(), LocalDate.parse("2026-10-31"), dev = true))
    }

    private fun prefs() = (rule.activity.application as MarxApp).prefs
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test fun switchOffHidesWorkbenchAndDropsPreview() {
        kotlinx.coroutines.runBlocking { prefs().run { setTestMode(false); setDevUnlock(true); setDevPreview(true) } }
        rule.waitUntil(30_000) { has("Today") }
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]
        rule.runOnUiThread { vm.feastPreview.value = Feast.HALLOWEEN }
        rule.waitUntil(10_000) { has(workbench) }

        rule.runOnUiThread { vm.setDevPreview(false) }
        rule.waitUntil(10_000) { !has(workbench) }   // unlock-all still on ➡ workbench gone anyway
        assertNull("preview dropped", vm.feastPreview.value)
        assertFalse(kotlinx.coroutines.runBlocking { prefs().settings.first().devPreview })
        kotlinx.coroutines.runBlocking { prefs().setDevUnlock(false) }   // Robolectric prefs leak betw tsts
    }
}
