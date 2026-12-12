package de.strix.marxversion

import de.strix.marxversion.data.Matrix
import org.junit.Assert.assertEquals
import org.junit.Test

/** 👥 Kreis codes · shared Stempelkarte + its tsts out (🦠 #618) */
class KreisTest {
    @Test fun codesAreReadable() {
        repeat(200) {
            val c = Matrix.newCode()
            assertEquals(6, c.length)
            assert(c.none { it in "01OIL" }) { c }
        }
    }
}
