package de.strix.marxversion

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import de.strix.marxversion.data.DayLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** D-135, th real app: 🔁 a finished plan starts again at part 1, old days kept · ✂️ a left-out table says so i th part · 📚 prefaces unticked */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class ReadAgainTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)
    private val app get() = uiApp()
    private val day get() = de.strix.marxversion.logic.Now.date()
    private val plan = "erschoepft"   // 7 parts

    private fun pump() { repeat(3) { shadowOf(Looper.getMainLooper()).idle() }; rule.mainClock.advanceTimeBy(600); rule.waitForIdle() }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun wait(what: String, ok: () -> Boolean) = rule.waitUntil(what, 30_000) { pump(); ok() }
    private fun logs() = runBlocking { app.db.logs().days().first() }

    private fun clear() = runBlocking { (0L..8L).forEach { app.db.logs().undoDay(day.minusDays(it).toString()) } }
    @Before fun b() { clear(); runBlocking {
        app.prefs.ordenShown(de.strix.marxversion.logic.Orden.entries.map { it.name }.toSet() + app.prefs.orden.first().shown.orEmpty())
        app.prefs.setPlanPos(null) } }
    @After fun a() = clear()

    private fun shot(sc: ActivityScenario<MainActivity>, name: String) {
        if (System.getProperty("shots") != "1") return
        sc.onActivity { act ->
            val v = act.window.decorView
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b))
            File(System.getProperty("shotsDir") ?: "build/shots").apply { mkdirs() }.let { d -> File(d, "again_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        }
    }

    @Test fun aFinishedPlanStartsAgain() {
        runBlocking {
            (0..6).forEach { app.db.logs().day(DayLog(day.minusDays(7L - it).toString(), plan, it)) }
            app.prefs.seedPlans(emptySet(), app.contentIds())   // no "new plan!" dialog i th way
            app.prefs.startPlan(plan, day.minusDays(7).toString(), 1)
        }
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            wait("home") { has("Pick a reading plan") }
            rule.onAllNodesWithText("Pick a reading plan").onFirst().performScrollTo().performClick()
            wait("finished card") { has("Plan overfulfilled!") && has("Read it again") }
            shot(sc, "finished")
            rule.onAllNodesWithText("Read it again").onFirst().performClick()
            wait("part 1") { has("Day 1 of 7") }
            shot(sc, "day1")
            assertEquals("th old days r still there", 7, logs().count { it.planId == plan })
            rule.onAllNodesWithText("Day complete!", substring = true).onFirst().performScrollTo().performClick()
            wait("logged") { logs().any { it.date == day.toString() && it.planId == plan && it.planDay == 0 } }
            assertEquals(8, logs().count { it.planId == plan })
        }
    }

    @Test fun aLeftOutTableSaysSo_andPrefacesAreUnticked() {
        runBlocking {
            app.db.logs().day(DayLog(day.minusDays(1).toString(), "30tage", 0))
            app.prefs.startPlan("30tage", day.minusDays(1).toString(), 2)
        }
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            wait("home") { has("Read today's part") }
            rule.onAllNodesWithText("Read today's part").onFirst().performScrollTo().performClick()
            wait("part 2") { rule.onAllNodesWithTag("planToday").fetchSemanticsNodes().isNotEmpty() && has("Day 2 of 30") }
            val line = rule.onAllNodesWithText("The app leaves out a table here.")
            assertEquals("once, aftr 8,23", 1, line.fetchSemanticsNodes().size)
            line.onFirst().performScrollTo(); repeat(3) { pump() }
            shot(sc, "gap")
            rule.onAllNodesWithText("Read").onFirst().performClick()
            wait("book list") { has("chapters done") }
            assertTrue("prefaces don't count as read", has("1 of 26 chapters done"))
            shot(sc, "read")
        }
    }

    private fun MarxApp.contentIds(): Set<String> { content.load(); return content.plans.map { it.id }.toSet() }
}
