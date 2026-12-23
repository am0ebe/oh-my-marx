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

    /** 🐛 #618: a photo's Matrix body = "image.jpg" ➡ th notification must say "🖼️ Photo", a txt msg stays as is */
    @Test fun notifPreviewNamesAPhoto() {
        val txt = Matrix.Event("\$1", "m.room.message", "@a:x", "Rosa", "hallo", 1, null)
        val pic = txt.copy(text = "image.jpg", image = "mxc://scagent.de/abc")
        assertEquals("hallo", de.strix.marxversion.notify.kreisPreview(txt, "🖼️ Photo"))
        assertEquals("🖼️ Photo", de.strix.marxversion.notify.kreisPreview(pic, "🖼️ Photo"))
    }
}
