package de.strix.marxversion

import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.impl.WorkManagerImpl
import de.strix.marxversion.notify.msToNext
import de.strix.marxversion.notify.schedule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * ⏰ th daily verse comes at th time i ⚙️ (#826, review_1225 row "drifts 1 h on a clock change")
 * asks WorkManager's own table wh th nxt run is ➡ no guess about its rules · th app's clock = PLAIN_DAY noon (ShotsApp)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = ShotsApp::class)
class ReminderTimeTest {
    private val app get() = ApplicationProvider.getApplicationContext<MarxApp>()
    private val h = 3_600_000L

    @Before fun clean() { WorkManager.getInstance(app).cancelUniqueWork("marx_losung").result.get() }
    @After fun after() = clean()

    private fun row(): WorkInfo = WorkManager.getInstance(app).getWorkInfosForUniqueWork("marx_losung").get().single { !it.state.isFinished }

    /** hours fr now til WorkManager's nxt run */
    private fun plan(hour: Int, minute: Int = 0): Double {
        schedule(app, true, hour, minute)
        WorkManager.getInstance(app).getWorkInfosForUniqueWork("marx_losung").get()   // same queue as th enqueue ➡ it's through
        return (row().nextScheduleTimeMillis - System.currentTimeMillis()) / h.toDouble()
    }

    private fun sql(s: String) = WorkManagerImpl.getInstance(app).workDatabase.openHelper.writableDatabase.execSQL(s)

    @Test fun firstVerseAtTheChosenTime() = assertEquals(7.0, plan(19), .02)

    /** old way: made at 12:00 w "7 h", opened again 5 h later w "2 h" ➡ 12:00 + 2 h = long past = verse at once */
    @Test fun openingTheAppAgainDoesNotPullItForward() {
        plan(19)
        sql("UPDATE workspec SET last_enqueue_time = last_enqueue_time - ${5 * h}")
        assertEquals(7.0, plan(19), .02)
    }

    /** old way: aftr th 1st run only "last run + 24 h" counts ➡ th new time was ignored */
    @Test fun aNewTimeCountsAfterTheFirstVerseToo() {
        plan(8)
        sql("UPDATE workspec SET period_count = 3, last_enqueue_time = ${System.currentTimeMillis() - 4 * h}, next_schedule_time_override = ${Long.MAX_VALUE}")
        assertEquals("th tst really stands aftr a run (+ 24 h rule)", 20.0, (row().nextScheduleTimeMillis - System.currentTimeMillis()) / h.toDouble(), .02)
        assertEquals(6.5, plan(18, 30), .02)
        assertEquals("same row, not a 2nd reminder", 1, WorkManager.getInstance(app).getWorkInfosForUniqueWork("marx_losung").get().count { !it.state.isFinished })
    }

    /** red proof, kept: th old request (first delay + UPDATE) on th same 2 rows ➡ both wrong · green here = th library changed its rule */
    @Test fun theOldWayWasWrongInBothCases() {
        fun old(hours: Long): Double {
            WorkManager.getInstance(app).enqueueUniquePeriodicWork("marx_losung", androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
                androidx.work.PeriodicWorkRequest.Builder(de.strix.marxversion.notify.LosungWorker::class.java, 24, java.util.concurrent.TimeUnit.HOURS)
                    .setInitialDelay(hours, java.util.concurrent.TimeUnit.HOURS).build()).result.get()
            return (row().nextScheduleTimeMillis - System.currentTimeMillis()) / h.toDouble()
        }
        assertEquals("1st plan is fine", 7.0, old(7), .02)
        // 3 h, not more: overdue = WorkManager starts it right here i th tst (= th bug live: verse at once) ➡ row "running", no nxt time
        sql("UPDATE workspec SET last_enqueue_time = last_enqueue_time - ${3 * h}")
        assertEquals("opened again 3 h later, wants + 4 h, gets + 1 h", 1.0, old(4), .02)
        sql("UPDATE workspec SET period_count = 3, last_enqueue_time = ${System.currentTimeMillis() - 4 * h}")
        assertEquals("aftr th 1st verse: wants + 6 h, stays at last run + 24 h", 20.0, old(6), .02)
    }

    @Test fun offMeansOff() {
        plan(19)
        schedule(app, false, 19, 0)
        assertTrue(WorkManager.getInstance(app).getWorkInfosForUniqueWork("marx_losung").get().all { it.state.isFinished })
    }

    @Test fun clockChangeNightsKeepTheWallTime() {
        val berlin = ZoneId.of("Europe/Berlin")
        fun hours(m: Int, d: Int) = msToNext(LocalDateTime.of(2027, m, d, 8, 0, 5), berlin, 8, 0) / 1000.0 / 3600
        assertEquals("plain night", 24.0, hours(3, 10), .01)
        assertEquals("28 Mar 2027: 1 h shorter", 23.0, hours(3, 27), .01)
        assertEquals("31 Oct 2027: 1 h longer", 25.0, hours(10, 30), .01)
        assertEquals("02:30 doesn't exist that night ➡ 03:30", 1.5, msToNext(LocalDateTime.of(2027, 3, 28, 1, 0), berlin, 2, 30) / 1000.0 / 3600, .01)
    }

    @Test fun exactlyNowIsTomorrow_neverAtOnceAgain() {
        val t = LocalDateTime.of(2027, 1, 5, 8, 0)
        assertEquals(24 * h, msToNext(t, ZoneId.of("UTC"), 8, 0))
        assertEquals(1000L, msToNext(t.minusSeconds(1), ZoneId.of("UTC"), 8, 0))
    }
}
