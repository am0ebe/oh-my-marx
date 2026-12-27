package de.strix.marxversion

import appkit.selfupdate.Update
import appkit.selfupdate.Update.Load
import de.strix.marxversion.ui.PENDING
import de.strix.marxversion.ui.Release
import de.strix.marxversion.ui.UpStep
import de.strix.marxversion.ui.notesFor
import de.strix.marxversion.ui.notesStamp
import de.strix.marxversion.ui.pendingRelease
import de.strix.marxversion.ui.shownLoad
import de.strix.marxversion.ui.updateStep
import de.strix.marxversion.ui.whatsNewShow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 🆕 #597 kit 0.4.1: th dialog's 1 nxt step · a resumable fail = Retry (was: web page on any fail) · only GONE / NO_APK / install error = web */
class UpdateStepTest {
    private fun step(load: Load = Load.Idle, has: Boolean = true, apk: Boolean = true, broken: Boolean = false, allow: Boolean = false) =
        updateStep(has, apk, load, broken, allow)

    @Test fun idleInstalls_runningShowsBar_readyInstallsAgain() {
        assertEquals(UpStep.NONE, step(has = false))
        assertEquals(UpStep.INSTALL, step())
        assertEquals(UpStep.LOADING, step(Load.Running(Update.Dl(5, 33))))
        assertEquals(UpStep.INSTALL, step(Load.Ready(File("x.apk"))))
    }

    @Test fun resumableFailsRetry() {
        for (w in listOf(Update.Why.OFFLINE, Update.Why.SERVER, Update.Why.CHECKSUM, Update.Why.SPACE))
            assertEquals(w.name, UpStep.RETRY, step(Load.Failed(w)))
    }

    @Test fun goneOrNoApkOrInstallErrorGoWeb() {
        assertEquals(UpStep.WEB, step(Load.Failed(Update.Why.GONE)))
        assertEquals(UpStep.WEB, step(Load.Failed(Update.Why.NO_APK)))
        assertEquals(UpStep.WEB, step(apk = false))
        assertEquals(UpStep.WEB, step(Load.Ready(File("x.apk")), broken = true))
    }

    /** 🔴 #730: "save my notes" b4 an uninstall = evy note + bookmark + colour, readable wo th app · nothing marked = no button */
    @Test fun notesTextHoldsEveryNote() {
        val m = { id: String, n: String?, b: Boolean, h: Int?, at: Long -> de.strix.marxversion.data.Mark(id, h, b, n, at) }
        val t = de.strix.marxversion.ui.notesText(listOf(m("1,1", "Ware ☭", false, null, 1), m("13,5", null, true, null, 3), m("2,1", null, false, 1, 2), m("3,1", null, false, null, 9))) {
            if (it == "1,1") "Der Reichtum[1] der Gesellschaften " + "x".repeat(200) else "kurz" }
        assertEquals(listOf("Kapital 13,5 🔖", "Kapital 2,1", "Kapital 1,1"), t.split("\n\n").map { it.lines()[0] })
        assertTrue(t.endsWith("…\n✍️ Ware ☭")); assertFalse("footnote marks out", "[1]" in t)
        assertEquals("", de.strix.marxversion.ui.notesText(emptyList()) { "" })
    }

    /** #769: th emoji goes, th quote mark right behind it stays (fr said "Lire à voix haute »") */
    @Test fun plainKeepsTheOpeningQuote() {
        assertEquals("« Lire » sur la carte", de.strix.marxversion.ui.plain("🔊 « Lire » sur la carte"))
        assertEquals("“Listen” on the card", de.strix.marxversion.ui.plain("🔊 “Listen” on the card"))
        assertEquals("2× faster", de.strix.marxversion.ui.plain("⏩ 2× faster"))
    }

    /** 📜 #616 "What's new" aftr an update: DEV = th ⏳ entry, whatever number it's at (#747: 1.2.1, 1.2.2 …) · stable = its own entry · no lines = nothing */
    @Test fun whatsNewNotesAndWhenToShow() {
        val rel = listOf(Release("1.2.0", PENDING, listOf("a" to "A")), Release("1.0.0", "d", listOf("b" to "B")))
        for (mine in listOf("1.2.0", "1.2.1", "1.2.14")) assertEquals(mine, "1.2.0", notesFor(mine, true, rel)?.version)
        assertEquals("1.0.0", notesFor("1.0.0", false, rel)?.version)
        assertEquals("DEV wo nxt notes written yet", null, notesFor("1.0.1", true, rel.drop(1)))
        assertEquals("stable patch wo notes", null, notesFor("1.0.1", false, rel))
        assertEquals("⚙️ shows th DEV block", "1.2.0", pendingRelease(true, rel)?.version)
        assertEquals("stable nvr shows wh's not shipped", null, pendingRelease(false, rel))
        assertTrue("only th top entry may be ⏳", de.strix.marxversion.ui.RELEASES.drop(1).none { it.date == PENDING })
        val s = notesStamp(rel[0])
        assertTrue("1st start aftr an update", whatsNewShow(s, null, updated = true))
        assertTrue("DEV ➡ DEV w new lines", whatsNewShow(s, notesStamp(Release("1.1.0", "d", emptyList())), updated = true))
        assertFalse("seen", whatsNewShow(s, s, updated = true))
        assertFalse("fresh install", whatsNewShow(s, null, updated = false))
        assertNotEquals("1 new line = new stamp", s, notesStamp(Release("1.1.0", "d", listOf("a" to "A", "c" to "C"))))
    }

    /** 🦊 #596: kit state outlives th dialog ➡ reopened dialog shows Install, not a stale Retry / auto-install o an old apk */
    @Test fun leftoversFromAnEarlierDialogDontAct() {
        val ready = Load.Ready(File("OhMyMarx-1.1.0.apk"))
        assertEquals(Load.Idle, shownLoad(Load.Failed(Update.Why.OFFLINE), started = false, apk = "OhMyMarx-1.1.0.apk"))
        assertEquals(Load.Idle, shownLoad(Load.Ready(File("OhMyMarx-1.0.0.apk")), started = false, apk = "OhMyMarx-1.1.0.apk"))
        assertEquals(ready, shownLoad(ready, started = false, apk = "OhMyMarx-1.1.0.apk"))   // same build ➡ Install btn (no auto: needs `started`)
        val run = Load.Running(Update.Dl(1, 2))
        assertEquals(run, shownLoad(run, started = false, apk = null))                       // DL alive fr before ➡ bar
        assertEquals(Load.Failed(Update.Why.OFFLINE), shownLoad(Load.Failed(Update.Why.OFFLINE), started = true, apk = null))
    }

    @Test fun allowWinsOverReady() {
        assertEquals(UpStep.ALLOW, step(Load.Ready(File("x.apk")), allow = true))
    }
}
