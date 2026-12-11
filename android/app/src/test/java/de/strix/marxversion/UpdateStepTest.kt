package de.strix.marxversion

import appkit.selfupdate.Update
import appkit.selfupdate.Update.Load
import de.strix.marxversion.ui.UpStep
import de.strix.marxversion.ui.shownLoad
import de.strix.marxversion.ui.updateStep
import org.junit.Assert.assertEquals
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
