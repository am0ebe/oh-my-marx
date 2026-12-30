package de.strix.marxversion

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.MarxSplash
import de.strix.marxversion.ui.ds.SPLASH_PATIENCE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 🎬 #826: th start shows th launcher icon, not a bare spinner · th spinner joins only on a slow start, Marx stays put */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class SplashTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectRule)
    private fun spinners() = rule.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).fetchSemanticsNodes().size

    private fun shot(name: String): Bitmap {
        val v = rule.activity.window.decorView
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(Canvas(b)) }
        if (System.getProperty("shots") == "1") {
            val dir = File(System.getProperty("shotsDir") ?: "build/shots").apply { mkdirs() }
            File(dir, "splash_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        return b
    }

    @Test fun iconFirst_spinnerOnlyWhenSlow() {
        rule.mainClock.autoAdvance = false       // th spinner turns 4ever ➡ "idle" wd nvr come
        rule.setContent { MarxSplash("Oh My Marx ☭", dev = false) }
        rule.mainClock.advanceTimeByFrame()
        val marx = rule.onNodeWithContentDescription("Oh My Marx ☭").assertIsDisplayed()
        val spot = marx.fetchSemanticsNode().boundsInRoot
        assertEquals("fast start = no spinner", 0, spinners())
        val b = shot("fast")
        assertEquals("paper around", Ds.paper.toArgb(), b.getPixel(20, b.height / 2))
        assertEquals("red disc, as th launcher icon", Ds.red.toArgb(), b.getPixel(spot.left.toInt() + 12, spot.center.y.toInt()))
        assertEquals("i th middle, where Android's own splash hs it", b.width / 2f, spot.center.x, 2f)

        rule.mainClock.advanceTimeBy(SPLASH_PATIENCE + 100L)
        assertEquals(1, spinners())
        assertEquals("Marx doesn't jump", spot, marx.fetchSemanticsNode().boundsInRoot)
        shot("slow")
    }

    @Test fun devIsBlue() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MarxSplash("x", dev = true) }
        rule.mainClock.advanceTimeByFrame()
        val spot = rule.onNodeWithContentDescription("x").fetchSemanticsNode().boundsInRoot
        assertEquals(Ds.dev.toArgb(), shot("dev").getPixel(spot.left.toInt() + 12, spot.center.y.toInt()))
    }
}
