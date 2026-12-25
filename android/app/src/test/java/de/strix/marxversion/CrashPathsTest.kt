package de.strix.marxversion

import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.Kreis
import de.strix.marxversion.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 💥 QA @1223 (#679) crash-path fixes · each tst = red wo its fix */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class CrashPathsTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()

    /** disk full: a DataStore / Room write throws out o a bare launch ➡ wo [bgGuard] it reaches th thread's uncaught handler (= app dead) */
    @Test fun failedBackgroundWriteIsLoggedNotFatal() {
        val old = Thread.getDefaultUncaughtExceptionHandler()
        var fatal: Throwable? = null
        Thread.setDefaultUncaughtExceptionHandler { _, e -> fatal = e }
        try {
            runBlocking {
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined + bgGuard)
                scope.launch { throw java.io.IOException("No space left on device") }.join()
                var after = false
                scope.launch { after = true }.join()
                assertTrue("th scope lives on aftr a failed task", after)
            }
            assertNull("no uncaught exception", fatal)
        } finally { Thread.setDefaultUncaughtExceptionHandler(old) }
    }

    /** KreisWorker treats "no seen mark" as "1st run, no backlog" ➡ a fresh Kreis needs its mark at founding / joining,
     *  else th 1st msg a friend writes is swallowed · re-adding (rename) keeps th old mark */
    @Test fun newKreisGetsASeenMarkOnce() = runBlocking {
        val p = Prefs(ctx)
        assertNull(p.kreisSeen("!fresh:scagent.de"))
        val t0 = System.currentTimeMillis()
        p.addKreis(Kreis("!fresh:scagent.de", "ABC234", "Küche"))
        val mark = p.kreisSeen("!fresh:scagent.de")
        assertNotNull("founded / joined ➡ marked", mark)
        assertTrue(mark!! >= t0)
        val later = mark + 3_600_000   // a msg read 1 h on (th mark only goes up)
        p.setKreisSeen("!fresh:scagent.de", later)
        p.addKreis(Kreis("!fresh:scagent.de", "ABC234", "Kapital-Küche"))
        assertEquals("a 2nd add must not reset wh was seen", later, p.kreisSeen("!fresh:scagent.de"))
    }

    /** review_1225: a Kreis fr b4 that fix, still empty: th worker's 1st look marked it w `newest` = 0, which setKreisSeen
     *  drops (it only raises) ➡ no mark ➡ "1st run" again on its 1st real msg = nvr announced */
    @Test fun emptyOldKreisStillGetsItsMark() = runBlocking {
        val p = Prefs(ctx)
        p.setKreisSeen("!old:scagent.de", 0)
        assertNull("th bug's ground: a 0 mark is no mark", p.kreisSeen("!old:scagent.de"))
        p.setKreisSeen("!old:scagent.de", de.strix.marxversion.notify.firstSeenMark(0))
        assertNotNull(p.kreisSeen("!old:scagent.de"))
        assertEquals(1_700_000_000_000, de.strix.marxversion.notify.firstSeenMark(1_700_000_000_000))   // a real newest stays
    }
}

/** 💥 review_1225 crash paths th need th real app on screen */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class CrashPathsUiTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)
    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
    private fun pump() { repeat(3) { shadowOf(Looper.getMainLooper()).idle() }; rule.mainClock.advanceTimeBy(600); rule.waitForIdle() }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()

    /** a Kreis notification / invite link opens th 👥 tab — once · th counter behind it only went up ➡ evy later activity
     *  re-create (rotate · dark mode · font size) threw u back there fr wherever u were */
    @Test fun kreisLinkOpensTheTabOnce_notAgainOnRotate() {
        val i = Intent(ApplicationProvider.getApplicationContext<android.app.Application>(), MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_POP, "kreis")
        ActivityScenario.launch<MainActivity>(i).use { sc ->
            idle()
            rule.waitUntil(30_000) { pump(); has("Solidarity, not competition") }    // th link did its job
            rule.onAllNodesWithText("Read").onFirst().performClick()
            rule.waitUntil(15_000) { pump(); has("Search the book") }
            sc.recreate()
            idle(); repeat(5) { pump() }
            assertTrue("still on 📚 Read aftr th re-create", has("Search the book"))
            assertTrue("not back on th Kreis tab", !has("Solidarity, not competition"))
        }
    }
}
