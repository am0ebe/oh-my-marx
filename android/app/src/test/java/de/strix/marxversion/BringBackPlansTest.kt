package de.strix.marxversion

import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.SavedData
import de.strix.marxversion.logic.Now
import de.strix.marxversion.ui.AppVm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** 🐛 cali #843 (its probe b): new install ➡ "Bring it back" w a finished plan ➡ popup "new reading plans!" w 15 plans he hd b4 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = ShotsApp::class)
class BringBackPlansTest {
    private val app get() = ApplicationProvider.getApplicationContext<MarxApp>()
    private val day = Now.date()
    private fun until(what: String, ok: () -> Boolean) {
        repeat(5000) { if (ok()) return; shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(2) }
        assertTrue(what, ok())
    }
    @After fun clean() = runBlocking { (1L..30L).forEach { app.db.logs().undoDay(day.minusDays(it).toString()) } }

    private fun back(vm: AppVm, bytes: ByteArray): SavedData.Back? {
        val f = File(app.cacheDir, "back.json").apply { writeBytes(bytes) }
        var got: SavedData.Back? = null; var done = false
        vm.bringBack(Uri.fromFile(f)) { got = it; done = true }
        until("bring back ended") { done }
        repeat(300) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(2) }
        return got
    }

    @Test fun oldPlansAreNoNews() {
        val vm = AppVm(app)
        until("start: seeded") { vm.loaded.value && vm.settings.value.plansSeeded }
        val told = java.util.Collections.synchronizedList(mutableListOf<List<String>>())
        val job = CoroutineScope(Dispatchers.Unconfined).launch { vm.newPlans.collect { l -> if (l.isNotEmpty()) told += l.map { it.id } } }
        val days = (0 until 30).map { SavedData.D(day.minusDays(30L - it).toString(), "30tage", it) }
        assertNotNull(back(vm, SavedData.write(SavedData(SavedData.KIND, app = "tst", savedAt = 1, days = days,
            settings = mapOf("active_plan" to "s:30tage", "plan_start" to "s:" + day.minusDays(30), "plan_ver" to "i:2")))))
        job.cancel()
        assertEquals(30, runBlocking { app.db.logs().days().first() }.count { it.planId == "30tage" })
        assertTrue("announced as new: $told", told.isEmpty())
    }

    /** a file th is none ➡ later news still come */
    @Test fun aBadFileLeavesTheNewsOn() {
        val vm = AppVm(app)
        until("start: seeded") { vm.loaded.value && vm.settings.value.plansSeeded }
        assertNull(back(vm, "no json".toByteArray()))
        until("seeded again") { vm.settings.value.plansSeeded }
    }
}
