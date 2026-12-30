package de.strix.marxversion

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.DayLog
import de.strix.marxversion.logic.OLD_AMEN
import de.strix.marxversion.logic.streak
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

/** 🎯 #831 th core, th real app: streak + plan on top · an Amen on th quote = no reading day · th plan part = +1 · old Amen days still count */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class CoreDayTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)
    private val app get() = ApplicationProvider.getApplicationContext<MarxApp>()
    private val day get() = de.strix.marxversion.logic.Now.date()

    private fun pump() { repeat(3) { shadowOf(Looper.getMainLooper()).idle() }; rule.mainClock.advanceTimeBy(600); rule.waitForIdle() }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    /** red ➡ says wh stood on th screen instead */
    private fun wait(what: String, ok: () -> Boolean) = try { rule.waitUntil(what, 30_000) { pump(); ok() } } catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
        fun texts(n: androidx.compose.ui.semantics.SemanticsNode): List<String> =
            n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text.take(60) } + n.children.flatMap(::texts)
        throw AssertionError("$what · on screen: " + rule.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().map { texts(it).take(12) }, e)
    }
    private fun logs() = runBlocking { app.db.logs().days().first() }

    /** marx.db + prefs outlive a tst method ➡ only our own days, + gone again */
    private fun clear() = runBlocking { (0L..2L).forEach { app.db.logs().undoDay(day.minusDays(it).toString()) } }
    @Before fun b() { clear(); runBlocking {
        app.db.logs().day(DayLog(day.minusDays(2).toString(), OLD_AMEN, 0)); app.db.logs().day(DayLog(day.minusDays(1).toString(), OLD_AMEN, 0))
        app.prefs.ordenShown(de.strix.marxversion.logic.Orden.entries.map { it.name }.toSet())   // a "new badge" dialog wd stand 1st i th queue
        app.prefs.setQuoteDay("-"); app.prefs.startPlan("30tage", day.minusDays(2).toString(), 2) } }
    @After fun a() = clear()

    /** `on` = a txt o th dialog 2 shoot (its own window) · null = th app itself */
    private fun shot(sc: ActivityScenario<MainActivity>, name: String, on: String? = null) {
        if (System.getProperty("shots") != "1") return
        val dialog = on?.let { (rule.onAllNodesWithText(it, substring = true).onFirst().fetchSemanticsNode().root as androidx.compose.ui.platform.ViewRootForTest).view.rootView }
        sc.onActivity { act ->
            val v = dialog ?: act.window.decorView
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b))
            File(System.getProperty("shotsDir") ?: "build/shots").apply { mkdirs() }.let { d -> File(d, "core_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        }
    }

    @Test fun quoteIsNoReadingDay_planPartIs() {
        assertEquals("2 old Amen days r a streak o 2", 2, streak(logs()))
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            wait("home") { rule.onAllNodesWithTag("planHome").fetchSemanticsNodes().isNotEmpty() && has("Read today's part") }
            val plan = rule.onAllNodesWithTag("planHome").onFirst().fetchSemanticsNode().boundsInRoot
            val amen = rule.onAllNodesWithText("Say Amen").onFirst().fetchSemanticsNode()
            assertTrue("plan part above th quote", plan.top < amen.positionInRoot.y)
            assertTrue("+ on th 1st screen", plan.bottom < 891 * 3)
            shot(sc, "home")
            rule.onAllNodesWithText("Say Amen").onFirst().performScrollTo().performClick()
            wait("amen noted") { runBlocking { app.prefs.settings.first().quoteDay } == day.toString() }
            repeat(4) { pump() }
            assertEquals("still 2", 2, streak(logs())); assertTrue(logs().none { it.date == day.toString() })
            assertTrue("Amen btn gone 4 today", rule.onAllNodesWithText("Say Amen").fetchSemanticsNodes().isEmpty())

            rule.onAllNodesWithText("Read today's part").onFirst().performScrollTo().performClick()
            wait("plan day") { has("Day complete!") }
            rule.onAllNodesWithText("Day complete!", substring = true).onFirst().performScrollTo().performClick()
            try { wait("time clock") { has("3 days in a row") } } catch (e: AssertionError) {
                var seen = ""; sc.onActivity { seen = "${androidx.lifecycle.ViewModelProvider(it)[de.strix.marxversion.ui.AppVm::class.java].days.value} · same app ${it.application === app}" }
                throw AssertionError("today $day · db ${logs()} · screen's list $seen · ${e.message}", e)
            }
            assertEquals(3, streak(logs())); assertEquals("30tage", logs().first { it.date == day.toString() }.planId)
            repeat(4) { pump() }
            shot(sc, "day_done", on = "3 days in a row")
        }
    }
}
