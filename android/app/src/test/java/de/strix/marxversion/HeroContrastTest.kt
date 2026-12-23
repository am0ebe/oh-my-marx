package de.strix.marxversion

import de.strix.marxversion.logic.DayTime
import de.strix.marxversion.logic.Feast
import de.strix.marxversion.logic.HERO_CONTRAST
import de.strix.marxversion.logic.HERO_SCRIM_MIN
import de.strix.marxversion.logic.heroScrim
import de.strix.marxversion.logic.whiteContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 🌅 D-108 (QA @1223): white txt on th Today hero is readable on EVY gradient (30 feasts + 4 times o day), on evy stop */
class HeroContrastTest {
    private val all = Feast.entries.map { it.name to it.colors } + DayTime.entries.map { it.name to it.colors }

    @Test fun everyGradientStopReachesTheTarget() {
        val bad = all.flatMap { (name, colors) ->
            val stops = colors.take(3)
            stops.zip(heroScrim(stops)).filter { (c, a) -> whiteContrast(c, a) < HERO_CONTRAST }.map { "$name #%06x".format(it.first and 0xFFFFFF) }
        }
        assertTrue("white on th hero < $HERO_CONTRAST : 1 ➡ $bad", bad.isEmpty())
    }

    /** th old flat 15 % scrim = red here (th bug): 🐣 yellow · 🇫🇷 white sat at ~1.5 : 1 */
    @Test fun theOldFlatScrimFailedOnLightFeasts() {
        assertTrue(whiteContrast(Feast.OSTERN.colors[2], HERO_SCRIM_MIN) < 2.0)
        assertTrue(whiteContrast(Feast.BASTILLE.colors[2], HERO_SCRIM_MIN) < 2.0)
    }

    /** dark gradients keep th look they hd: scrim = th floor, nothing more */
    @Test fun darkStopsKeepTheOldScrim() {
        assertEquals(listOf(HERO_SCRIM_MIN, HERO_SCRIM_MIN, HERO_SCRIM_MIN), heroScrim(DayTime.NIGHT.colors.take(3)))
        assertEquals(listOf(HERO_SCRIM_MIN, HERO_SCRIM_MIN, HERO_SCRIM_MIN), heroScrim(Feast.WEIHNACHTEN.colors.take(3)))
        // light end only: 🐣 top (dark green) = floor · bottom (yellow) = more
        val e = heroScrim(Feast.OSTERN.colors.take(3))
        assertEquals(HERO_SCRIM_MIN, e[0]); assertTrue(e[2] > 0.3f)
    }
}
