package de.strix.marxversion

import android.content.Intent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import appkit.selfupdate.Update
import de.strix.marxversion.ui.AppVm
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 🔴 #732: anoth signing key ➡ Save my notes 1st · back out o th share sheet = nothing saved ➡ th Save btn must still be there
 *  (it was gone: only "Open web page" left, nxt step = uninstall = notes lost) */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class UpdateRefusedDialogTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>(effectRule)
    private val vm get() = androidx.lifecycle.ViewModelProvider(rule.activity)[AppVm::class.java]

    private fun has(t: String) = rule.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty()
    private fun await(t: String) = rule.waitUntil(30_000) { has(t) }

    @After fun reset() {
        rule.runOnUiThread { vm.showUpdate.value = false; vm.update.value = null; vm.note("1,1", "") }
        Update.installError.value = null
        rule.waitUntil(10_000) { vm.marks.value.none { it.note != null } }
    }

    @Test fun saveNotesStaysAfterTheShareSheetWasOpened() {
        rule.waitUntil(30_000) { vm.loaded.value }
        rule.runOnUiThread { vm.note("1,1", "Ware = Zelle") }
        rule.waitUntil(10_000) { vm.marks.value.any { it.note == "Ware = Zelle" } }
        // th app's own start asks th live server, its "nothing newer" can land any ti aftr ours (#791: red i a fresh fork) + a new dialog
        //   clears an old error ➡ keep putting ours til it shows
        val offer = Update.Latest("9.9.9", 999_999, apk = "omm.apk")
        rule.runOnUiThread { vm.update.value = offer; vm.showUpdate.value = true }
        rule.waitUntil(30_000) { vm.update.value = offer; has("Install") }
        rule.waitUntil(30_000) {
            vm.update.value = offer
            Update.installError.value = "INSTALL_FAILED_UPDATE_INCOMPATIBLE: Existing package signatures do not match newer version; ignoring! (5)"
            has("Save my data")
        }
        assertTrue(has("Later")); assertFalse("data 1st, th page aftr", has("Open web page"))

        // 🔎 #747: installed ⬄ new + Android's words, on screen + i th clipboard
        val info = rule.onAllNodesWithText("installed ${BuildConfig.VERSION_NAME} (", substring = true).fetchSemanticsNodes()
        assertTrue("versions + keys on screen", info.isNotEmpty())
        rule.onAllNodesWithText("Copy details").onFirst().performClick()
        await("Copied ✓")
        val clip = rule.activity.getSystemService(android.content.ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.lines()
        assertTrue(clip.toString(), clip[1].startsWith("new 9.9.9 (999999) · key ") && "UPDATE_INCOMPATIBLE" in clip[2] && clip[3].startsWith("Android "))

        // 📮 th report = share sheet w th txt ready, th reader sends it
        while (shadowOf(rule.activity).nextStartedActivity != null) Unit
        rule.onAllNodesWithText("Send report").onFirst().performClick()
        val chooser = shadowOf(rule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION") val report = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertTrue("reason KEY · ${BuildConfig.APPLICATION_ID} · profile 0" in report.getStringExtra(Intent.EXTRA_TEXT)!!)

        // 💾 no Downloads folder here (Robolectric) = like a phone th can't: Android's "save as" opens · backed out = not saved ➡ Save stays
        //    (th real file i Downloads = emulator, update_test "red key")
        rule.onAllNodesWithText("Save my data").onFirst().performClick()
        rule.waitUntil(10_000) { shadowOf(rule.activity).peekNextStartedActivityForResult()?.intent?.action == Intent.ACTION_CREATE_DOCUMENT || has("Open web page") }
        if (!has("Open web page")) assertTrue("nothing saved ➡ th btn stays", has("Save my data"))
        else assertTrue("saved ➡ says where", rule.onAllNodesWithText("oh-my-marx-", substring = true).fetchSemanticsNodes().isNotEmpty())
    }
}
