package de.strix.marxversion

import de.strix.marxversion.data.Matrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    /** review_1225: was `20 + hash % 1000` = −979..1019 ➡ a Kreis cd sit on th nudge's slot (21) o th update's (30) + wipe it */
    @Test fun notifSlotPerKreisNeverHitsAnotherNotification() {
        val rooms = (0 until 5000).map { "!r$it:scagent.de" } + listOf("", "!x:scagent.de", "\u0000", "Aa", "BB")   // "Aa" / "BB" = same hashCode
        val ids = rooms.map { de.strix.marxversion.notify.kreisNotifId(it) }
        assertTrue(ids.all { it in 1000..100_999 })                    // nvr negative · nvr 1 (Losung) · 21 (nudge) · 30 (update)
        assertTrue("spread, not 1 slot 4 all", ids.toSet().size > 4800)
        assertEquals(de.strix.marxversion.notify.kreisNotifId("!x:scagent.de"), de.strix.marxversion.notify.kreisNotifId("!x:scagent.de"))
        assertTrue("th sample holds negative hashes (th old `%` bug)", rooms.any { it.hashCode() < 0 })
    }

    /** 🐛 #618: a photo's Matrix body = "image.jpg" ➡ th notification must say "🖼️ Photo", a txt msg stays as is */
    @Test fun notifPreviewNamesAPhoto() {
        val txt = Matrix.Event("\$1", "m.room.message", "@a:x", "Rosa", "hallo", 1, null)
        val pic = txt.copy(text = "image.jpg", image = "mxc://scagent.de/abc")
        assertEquals("hallo", de.strix.marxversion.notify.kreisPreview(txt, "🖼️ Photo"))
        assertEquals("🖼️ Photo", de.strix.marxversion.notify.kreisPreview(pic, "🖼️ Photo"))
    }
}
