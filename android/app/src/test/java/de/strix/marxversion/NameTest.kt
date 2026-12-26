package de.strix.marxversion

import de.strix.marxversion.ui.comradeName
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 🐛 #761: "you write as Paul 1968" was anoth name aftr evy app start ➡ 1 name per install */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = ShotsApp::class)
class SuggestedNameTest {
    @Test fun sameNameAfterARestart() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<MarxApp>()
        val names = List(6) { de.strix.marxversion.ui.AppVm(app).suggestedName }   // 6 app starts · by chance equal: 1 i 70^5
        org.junit.Assert.assertEquals(1, names.toSet().size)
        assertTrue(Regex("^\\p{L}+ \\d{4}$").matches(names[0]))
    }
}

/** 🎲 QA r3: default comrade names = "<first> <year>", varied, no regime names (D-014) */
class NameTest {
    @Test fun shape() = repeat(50) { assertTrue(Regex("^\\p{L}+ \\d{4}$").matches(comradeName(Random(it)))) }
    @Test fun varied() = assertTrue((0 until 50).map { comradeName(Random(it)) }.toSet().size > 10)
    @Test fun noRegimeNames() = repeat(200) { val n = comradeName(Random(it)); assertTrue(listOf("Lenin", "Stalin", "Mao").none { n.startsWith(it) }) }
}
