package de.strix.marxversion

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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
}
