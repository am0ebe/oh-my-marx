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

    /** review_1225 tst gap: th worker's rule (wh 2 announce · where th mark goes) ran only on a fon */
    @Test fun workerAnnouncesTheNewestMsgOfOthersOnce() {
        fun look(tl: List<Matrix.Event>, seen: Long?, me: String) = de.strix.marxversion.notify.kreisLook(tl, seen, me)
        fun msg(id: String, from: String, ts: Long, type: String = "m.room.message") = Matrix.Event(id, type, from, from, "t$id", ts, null)
        val me = "@me:x"
        val tl = listOf(msg("1", "@a:x", 100), msg("2", me, 200), msg("3", "@b:x", 300), msg("4", "@a:x", 250), msg("5", "@a:x", 400, Matrix.AMEN))
        // 1st look: mark at th newest event, say nothing (no backlog flood)
        look(tl, null, me).let { assertEquals(400L, it.mark); assertEquals(null, it.announce); assertEquals(0, it.more) }
        look(emptyList(), null, me).let { assertEquals("empty Kreis still gets a mark", 1L, it.mark) }
        // later: newest msg o th OTHERS aftr th mark (by time, not list order) · my own + Amen events r not announced
        look(tl, 150, me).let { assertEquals("3", it.announce?.id); assertEquals(1, it.more); assertEquals(400L, it.mark) }
        look(tl, 300, me).let { assertEquals("only an Amen is new: mark moves, nothing said", null, it.announce); assertEquals(400L, it.mark) }
        // nothing new ➡ nothing said, mark untouched · run twice = no 2nd notification
        look(tl, 400, me).let { assertEquals(null, it.announce); assertEquals(null, it.mark) }
        // only my own msg is new
        look(listOf(msg("1", "@a:x", 100), msg("2", me, 200)), 100, me).let { assertEquals(null, it.announce); assertEquals(200L, it.mark) }
    }

    /** 🐛 #618: a photo's Matrix body = "image.jpg" ➡ th notification must say "🖼️ Photo", a txt msg stays as is */
    @Test fun notifPreviewNamesAPhoto() {
        val txt = Matrix.Event("\$1", "m.room.message", "@a:x", "Rosa", "hallo", 1, null)
        val pic = txt.copy(text = "image.jpg", image = "mxc://scagent.de/abc")
        assertEquals("hallo", de.strix.marxversion.notify.kreisPreview(txt, "🖼️ Photo"))
        assertEquals("🖼️ Photo", de.strix.marxversion.notify.kreisPreview(pic, "🖼️ Photo"))
    }
}
