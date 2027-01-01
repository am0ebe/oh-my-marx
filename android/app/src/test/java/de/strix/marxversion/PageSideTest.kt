package de.strix.marxversion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.lifecycle.ViewModelProvider
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.t
import de.strix.marxversion.ui.AppVm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 🪞 D-137: a book page turns th way its script runs · AR + UR: left = nxt · evy oth lang: right = nxt ·
 *  tap side · swipe · fold corner · both hint lines must agree (they didn't til #867) · real app, all langs */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class PageSideTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>(effectRule)

    private val app get() = rule.activity.application as MarxApp
    private val shots = System.getProperty("shots") == "1"
    @org.junit.Before fun freshReader() = writePrefs(app.prefs) { setReadScroll(false); setReadScale(1f); setLang(Lang.EN) }
    @org.junit.After fun english() = writePrefs(app.prefs) { setLang(Lang.EN) }

    private fun settle() { rule.mainClock.advanceTimeBy(1500); rule.waitForIdle() }
    private fun tap(s: String, exact: Boolean) {
        rule.waitUntil(30_000) { rule.onAllNodesWithText(s, substring = !exact).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(s, substring = !exact).onFirst().performClick()
    }
    private fun book() = rule.onAllNodesWithTag("bookPages").onFirst()
    private fun page() = book().fetchSemanticsNode().config[SemanticsProperties.StateDescription].substringBefore(" /").toInt()
    private fun turns(what: String, by: Int, act: () -> Unit) {
        val p = page(); act(); settle()
        runCatching { rule.waitUntil(5_000) { page() == p + by } }
        assertEquals(what, p + by, page())
    }
    private fun tapAt(x: Float) = book().performTouchInput { click(Offset(width * x, height * .3f)) }
    private fun drag(from: Float, to: Float) = book().performTouchInput {
        swipe(Offset(width * from, height * .4f), Offset(width * to, height * .4f), 400) }

    @Test fun everyLanguageTurnsItsOwnWay() {
        tap("Read", true); tap("p. 49", false); settle()
        val vm = ViewModelProvider(rule.activity)[AppVm::class.java]
        for (l in Lang.menu) {
            rule.runOnUiThread { vm.setLang(l) }
            val table = app.content.tr(l)
            val turn = table.t(l, "Umblättern", "Turn the page")
            val hint = table.t(l, "👆 tippen: links = zurück · rechts = weiter · ✋ Absatz halten = Menü · ↔ wischen · 🤏 Schriftgröße",
                "👆 tap: left = back · right = next · ✋ hold a passage = menu · ↔ swipe · 🤏 pinch = text size")
            val pill = table.t(l, "Buch: tippen = umblättern (links zurück, rechts weiter) · Absatz halten = Menü",
                "Book: tap to turn (left = back, right = next) · hold a passage = menu")
            // Today's card deck: its arrow = th way th finger goes 2 th card b4
            val deck = table.t(l, "⬅ wischen: frühere Losungen · ⬇ ziehen: Orakel · 📳 schütteln: Krise", "⬅ swipe: earlier verses · ⬇ pull: oracle · 📳 shake: crisis")
            assertTrue("$l card arrow: $deck", deck.startsWith(if (l.rtl) "➡" else "⬅"))
            rule.waitUntil(30_000) { settle(); rule.onAllNodesWithText(hint).fetchSemanticsNodes().isNotEmpty() }
            val next = if (l.rtl) .04f else .96f; val prev = 1f - next
            turns("$l tap next side", +1) { tapAt(next) }
            turns("$l tap back side", -1) { tapAt(prev) }
            turns("$l swipe on", +1) { drag(1f - prev * .9f - .05f, 1f - next * .9f - .05f) }
            turns("$l swipe back", -1) { drag(1f - next * .9f - .05f, 1f - prev * .9f - .05f) }
            val fold = rule.onAllNodesWithContentDescription(turn).onFirst()
            val b = fold.fetchSemanticsNode().boundsInRoot; val w = book().fetchSemanticsNode().boundsInRoot
            assertEquals("$l fold sits on th next side", l.rtl, b.center.x < w.center.x)
            turns("$l fold", +1) { fold.performClick() }
            turns("$l back again", -1) { tapAt(prev) }
            if (shots) PageShots.save(rule.activity, "side_$l")
            // th side named 1st = back: AR + UR say "right" 1st
            SIDES[l]?.let { (left, right) -> for (h in listOf(hint, pill)) {
                assertTrue("$l names both sides: $h", left in h && right in h)
                assertEquals("$l hint says th real side: $h", l.rtl, h.indexOf(right) < h.indexOf(left)) } }
        }
    }

    private companion object {
        val SIDES = mapOf(Lang.DE to ("links" to "rechts"), Lang.EN to ("left" to "right"), Lang.AR to ("يسار" to "يمين"), Lang.UR to ("بائیں" to "دائیں"),
            Lang.ES to ("izquierda" to "derecha"), Lang.FR to ("gauche" to "droite"), Lang.ZH to ("左" to "右"))
    }
}

private object PageShots {
    fun save(a: android.app.Activity, name: String) {
        val v = a.window.decorView
        val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(b))
        val f = java.io.File(System.getProperty("shotsDir") ?: "build/shots", "$name.png"); f.parentFile?.mkdirs()
        f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}
