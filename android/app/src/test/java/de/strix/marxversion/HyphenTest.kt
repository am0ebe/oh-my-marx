package de.strix.marxversion

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.strix.marxversion.data.Lang
import de.strix.marxversion.ui.MarxTheme
import de.strix.marxversion.ui.ds.OmmType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** ✂️ D-137: big font ➡ a German word wider than its line breaks at a syllable, was "Abonnem|ent" · fon lang = EN here on purpose */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
class HyphenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectRule)

    private fun TextLayoutResult.lines() = (0 until lineCount).map { layoutInput.text.text.substring(getLineStart(it), getLineEnd(it)).trim() }

    @Test fun longWordsBreakAtASyllable() {
        val got = mutableMapOf<String, TextLayoutResult>()
        rule.setContent { MarxTheme(Lang.DE, null) {
            androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) { Column {
                Text("Siebentagewoche", fontSize = 11.sp, modifier = Modifier.width(100.dp), onTextLayout = { got["badge"] = it })
                Text("Abonnement", fontSize = 15.sp, modifier = Modifier.width(100.dp), onTextLayout = { got["abo"] = it })
                Text("Akkumulation", style = OmmType.bookTitle, modifier = Modifier.width(150.dp), onTextLayout = { got["title"] = it })
                Text("Dein Arbeitstag und deine Arbeitszeit", fontSize = 15.sp, modifier = Modifier.width(160.dp), onTextLayout = { got["fits"] = it })
            } }
        } }
        rule.waitForIdle()
        val syl = mapOf("badge" to setOf("Sie", "Sieben", "Siebenta", "Siebentage", "Siebentagewo"), "abo" to setOf("Abon", "Abonne"),
            "title" to setOf("Ak", "Akku", "Akkumu", "Akkumula"))
        for ((k, ok) in syl) {
            val l = got.getValue(k).lines()
            assertTrue("$k is too wide 4 1 line, else this tst proves nothing: $l", l.size > 1)
            assertTrue("$k breaks at a syllable: $l", l.first() in ok)
        }
        val fits = got.getValue("fits").lines()
        assertTrue("words th fit a line stay whole: $fits", fits.flatMap { it.split(" ") } == "Dein Arbeitstag und deine Arbeitszeit".split(" "))
    }

    @Test fun everyTextStyleHyphenatesInTheShownLanguage() {
        val all = mutableListOf<TextStyle>()
        rule.setContent { MarxTheme(Lang.DE, null) { MaterialTheme.typography.run {
            all.clear()
            all += listOf(displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall, titleLarge, titleMedium, titleSmall,
                bodyLarge, bodyMedium, bodySmall, labelLarge, labelMedium, labelSmall, OmmType.bookTitle, OmmType.bookHead, OmmType.primaryL, OmmType.primaryS,
                OmmType.quote, OmmType.bookMeta, OmmType.display)   // `bookBody`: hyphens since D-058, its callers set th lang
        } } }
        rule.waitForIdle()
        assertEquals(22, all.size)
        all.forEachIndexed { i, s ->
            assertEquals("style $i", Hyphens.Auto, s.hyphens)
            assertEquals("style $i", "de", s.localeList?.get(0)?.language)
        }
    }
}
