package de.strix.marxversion

import android.content.Intent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import appkit.rescue.DbRescue
import de.strix.marxversion.data.NotesRescue
import de.strix.marxversion.ui.AppVm
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 💾 #775 wh a reader sees aftr th notes file broke (th rescue itself ➡ DbRescueTest) */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class RescueDialogTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>(effectRule)
    private val vm get() = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]
    private val file = "marx.db.kept-1"

    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun await(t: String) = rule.waitUntil(30_000) { has(t) }

    /** back on th dialog's own window (= wh Android calls) */
    @Suppress("DEPRECATION")
    private fun back() = rule.runOnUiThread { org.robolectric.shadows.ShadowDialog.getLatestDialog().onBackPressed() }

    @After fun reset() { NotesRescue.brokenNow.value = false; rule.activity.getDatabasePath(file).delete() }

    @Test fun tellsWhatCameBack_sharesTheFile_closesWithBack() {
        rule.waitUntil(30_000) { vm.loaded.value }
        rule.activity.getDatabasePath(file).apply { parentFile!!.mkdirs() }.writeBytes(ByteArray(100) { 7 })
        rule.runOnUiThread { vm.rescued.value = DbRescue.Report(listOf(12, 34), file) }
        await("Your notes file was damaged")
        assertTrue("counts", has("notes and marks: 12 · reading days: 34"))
        rule.onAllNodesWithText("Share damaged file").onFirst().performClick()
        var sent: Intent? = null
        // th start also asks 4 the notification permission = an intent 2 ➡ skip those
        rule.waitUntil(10_000) { shadowOf(android.os.Looper.getMainLooper()).idle(); sent = shadowOf(rule.activity).nextStartedActivity; sent?.action == Intent.ACTION_CHOOSER }
        @Suppress("DEPRECATION") val zip = sent!!.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals("application/zip", zip.type)
        assertTrue("sharing doesn't close it", has("Your notes file was damaged"))
        back()
        rule.waitUntil(10_000) { !has("Your notes file was damaged") }
        assertNull("told once", vm.rescued.value)
    }

    @Test fun nothingLeftToShare_noShareButton() {
        rule.waitUntil(30_000) { vm.loaded.value }
        rule.runOnUiThread { vm.rescued.value = DbRescue.Report(listOf(1, 1), null) }
        await("Your notes file was damaged")
        assertFalse(has("Share damaged file"))
        rule.onAllNodesWithText("Ok").onFirst().performClick()
        rule.waitUntil(10_000) { !has("Your notes file was damaged") }
    }

    @Test fun brokenWhileRunning_asksForARestart() {
        rule.waitUntil(30_000) { vm.loaded.value }
        rule.runOnUiThread { NotesRescue.brokenNow.value = true }
        await("Your notes file is damaged")
        assertTrue(has("Restart app"))
        back()
        rule.waitUntil(10_000) { !has("Your notes file is damaged") }
    }
}
