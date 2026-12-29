package appkit.selfupdate

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

/** 🆕 Update glue vs a fake version.json: newer · same · older · garbage · offline (Update.newer = th seam under check()) */
class UpdateTest {
    private fun json(v: String, code: Int) = """{"version":"$v","code":$code}"""

    @org.junit.Before fun cfg() = Update.init(UpdateConfig(web = "https://example.org/app/", versionCode = 1, versionName = "1.0.0",
        dev = false, appName = "App", icon = 0, worker = SelfUpdateWorker::class.java, openUpdate = { Intent() }, openApp = { Intent() }))

    /** omm D-083: toggle dflt OFF · nvr touched (null) ➡ OFF · set ON ➡ stays ON · an app may pick ON */
    @Test fun autoDefaultIsOffButAnOnChoiceStays() {
        assertFalse(Update.AUTO_DEFAULT)
        assertFalse(Update.autoOn(null))
        assertFalse(Update.autoOn(false))
        assertTrue(Update.autoOn(true))
        Update.init(UpdateConfig(web = "https://example.org/app/", versionCode = 1, versionName = "1.0.0", dev = false, appName = "App",
            icon = 0, worker = SelfUpdateWorker::class.java, openUpdate = { Intent() }, openApp = { Intent() }, autoDefault = true))
        assertTrue(Update.autoOn(null))
    }

    @Test fun newerIsReported() =
        assertEquals(Update.Latest("0.9.5", 95), Update.newer(90) { json("0.9.5", 95) })

    @Test fun sameCodeIsNoUpdate() = assertNull(Update.newer(95) { json("0.9.5", 95) })

    @Test fun olderIsNoUpdate() = assertNull(Update.newer(95) { json("0.9.0", 90) })

    @Test fun extraFieldsIgnored() =
        assertEquals("1.0.0", Update.newer(1) { """{"version":"1.0.0","code":100,"date":"x","apk":"y"}""" }?.version)

    @Test fun missingCodeIsZero() {
        assertEquals(Update.Latest("1.0.0", 0), Update.parse("""{"version":"1.0.0"}"""))
        assertNull(Update.newer(0) { """{"version":"1.0.0"}""" })
    }

    @Test fun garbageIsNull() {
        for (g in listOf("", "<html>502 Bad Gateway</html>", "not json", "[]", "{}", """{"code":99}""", """{"version":"1","code":"abc"}"""))
            assertNull("garbage: $g", Update.newer(0) { g })
    }

    @Test fun offlineIsNull() = assertNull(Update.newer(0) { throw IOException("offline") })

    @Test fun parseThrowsOnGarbage() {
        assertThrows(Exception::class.java) { Update.parse("nope") }
    }

    // ── QA r5 self-update ──

    @Test fun apkAndShaParsed() {
        val l = Update.parse("""{"version":"0.9.1","code":5,"apk":"MyApp-0.9.1.apk","sha256":"ABCD","mb":31}""")
        assertEquals("MyApp-0.9.1.apk", l.apk)
        assertEquals("abcd", l.sha256)
    }

    @Test fun apkMissingIsNull() = assertNull(Update.parse("""{"version":"1","code":2}""").apk)

    /** a tampered json must not point th download elsewhere */
    @Test fun apkMustBeAPlainName() {
        for (bad in listOf("../x.apk", "https://evil/x.apk", "/sdcard/x.apk", "x.exe", "a b.apk"))
            assertNull(bad, Update.parse("""{"version":"1","code":2,"apk":"$bad"}""").apk)
        assertEquals("MyApp-0.9.0-dev.1113.0412.apk", Update.parse("""{"version":"1","code":2,"apk":"MyApp-0.9.0-dev.1113.0412.apk"}""").apk)
    }

    @Test fun channels() {
        assertEquals("https://example.org/app/", Update.base(false))
        assertEquals("https://example.org/app/dev/", Update.base(true))
    }

    @Test fun whoBringsTheUpdate() {
        assertEquals(Update.Via.SELF, Update.via("org.example.installer"))                // any non-store installer = we update ourselves
        assertEquals(Update.Via.STORE, Update.via("com.android.vending"))
        assertEquals(Update.Via.STORE, Update.via("org.fdroid.fdroid"))
        assertEquals(Update.Via.SELF, Update.via(null))                                   // adb / unknown
        assertEquals(Update.Via.SELF, Update.via("com.google.android.packageinstaller")) // browser download ➡ tap apk
        assertEquals(Update.Via.SELF, Update.via("org.example.app.dev"))                // our own self-update
    }

    /** silent only once WE installed ourselves, on Android 12+ */
    @Test fun silentRule() {
        val me = "org.example.app.dev"
        assertTrue(Update.silentOk(me, me, 31))
        assertFalse(Update.silentOk(me, me, 30))
        assertFalse(Update.silentOk("com.google.android.packageinstaller", me, 35))
        assertFalse(Update.silentOk(null, me, 35))
        assertFalse(Update.silentOk("org.example.installer", me, 35))
    }

    /** adr D-010: Android's own words ➡ y · texts = real ones (Android 15 emulator + fon @1226) */
    @Test fun refusedNamesTheReason() {
        assertEquals(Update.Refused.KEY, Update.refused("INSTALL_FAILED_UPDATE_INCOMPATIBLE: Existing package org.example.app signatures do not match newer version; ignoring! (5)"))
        assertEquals("status 5 alone hs oth causes ➡ no 'uninstall' advice", Update.Refused.OTHER, Update.refused("INSTALL_FAILED_CONFLICTING_PROVIDER (5)"))
        assertEquals(Update.Refused.SPACE, Update.refused("INSTALL_FAILED_INSUFFICIENT_STORAGE (6)"))
        assertEquals(Update.Refused.ABORTED, Update.refused("INSTALL_FAILED_ABORTED: User rejected permissions (3)"))
        assertEquals(Update.Refused.BLOCKED, Update.refused(" (2)"))
        assertEquals(Update.Refused.BROKEN, Update.refused("INSTALL_PARSE_FAILED_NOT_APK (4)"))
        assertEquals(Update.Refused.OTHER, Update.refused(""))
        for (r in Update.Refused.entries) for (de in listOf(true, false)) assertTrue(r.name, Update.refusedText(r, de).length > 20)
        for (de in listOf(true, false)) assertFalse("a refusal is nvr blamed on th net", Regex("Internet\\?|internet\\?|online").containsMatchIn(Update.refusedText(Update.Refused.KEY, de)))
    }

    /** 1 screenshot = diagnosis: both versions + keys + Android's words · unknown key = "?", nvr a wrong "same" */
    @Test fun detailsNameBothKeys() {
        val l = Update.Latest("1.2.1", 517900, apk = "a.apk")
        val e = "INSTALL_FAILED_UPDATE_INCOMPATIBLE: x (5)"
        assertEquals(listOf("installed 1.2.0-dev.1224.0539 (514359) · key bf4f7628", "new 1.2.1 (517900) · key 20b07726 ≠ other key", e, "Android 15 (35) · installer -"),
            Update.details("1.2.0-dev.1224.0539", 514359, "bf4f7628", l, "20b07726", e, "15 (35)", null).lines())
        assertTrue(Update.details("1", 1, "20b07726", l, "20b07726", e, "15", "x").contains("key 20b07726 = same"))
        val unknown = Update.details("1", 1, null, l, "20b07726", null, "15", "x")
        assertTrue(unknown.contains("key ?")); assertFalse(unknown.contains("same") || unknown.contains("other key"))
        assertEquals("https://example.org/app/dev/#v=1.2.0&k=bf4f7628", Update.pageWithInstalled("https://example.org/app/dev/", "1.2.0", "bf4f7628"))
        assertEquals("https://example.org/app/#v=1.2.0", Update.pageWithInstalled("https://example.org/app/", "1.2.0", null))
    }

    /** adr D-015: a tap nvr takes th silent path (refused on a real phone fr th 2nd in-app update on) · only th worker may */
    @Test fun aTappedInstallAlwaysAsks() {
        assertEquals(android.content.pm.PackageInstaller.SessionParams.USER_ACTION_REQUIRED, Update.userAction(bg = false))
        assertEquals(android.content.pm.PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED, Update.userAction(bg = true))
    }

    @Test fun cameFromNamesTheOldVersion() {
        assertEquals("1.2.4", Update.cameFrom(519574, "1.2.4", updated = true))
        assertEquals("an old build wo th note", "", Update.cameFrom(0, null, updated = true))
        assertNull("fresh install", Update.cameFrom(0, null, updated = false))
    }

    /** 🔢 adr D-011: names went fr 1.2.0-dev.1226.1347 2 1.2.1 · only versionCode counts ➡ evy old fon sees it · a lower / odd name changes nothing */
    @Test fun plainNumbersReachOldBuilds() {
        val json = """{"version":"1.2.1","code":517900,"apk":"App-1.2.1.apk","sha256":"${"0".repeat(64)}","mb":33}"""
        for (installed in listOf(497477, 514359, 517727)) assertEquals("1.2.1", Update.newer(installed) { json }?.version)
        assertEquals("same build", null, Update.newer(517900) { json })
        assertEquals("stable 1.2.1 aftr DEV 1.2.9: th code decides", "1.2.1", Update.newer(517899) { json }?.version)
    }

    /** an app left open ➡ th server's answer replaces th old offer · taken back ➡ gone · offline ➡ kept */
    @Test fun refreshReplacesAnOldOffer() {
        fun j(v: String, code: Int) = """{"version":"$v","code":$code,"apk":"App-$v.apk"}"""
        val old = Update.Latest("1.2.1", 200, apk = "App-1.2.1.apk")
        assertEquals("1.2.2", Update.refreshed(100, old) { j("1.2.2", 300) }?.version)
        assertEquals("1.2.2", Update.refreshed(100, null) { j("1.2.2", 300) }?.version)
        assertEquals("taken back: th installed one is th newest again", null, Update.refreshed(100, old) { j("1.2.0", 100) })
        assertEquals("offline", old, Update.refreshed(100, old) { throw java.io.IOException("offline") })
        assertEquals("garbage", old, Update.refreshed(100, old) { "<html>login</html>" })
    }

    @Test fun nagRule() {
        assertTrue(Update.shouldNotify(9, 0, Long.MIN_VALUE / 2, 100))   // nvr notified
        assertTrue(Update.shouldNotify(9, 8, 100, 100))                  // newer version, same day
        assertFalse(Update.shouldNotify(9, 9, 100, 101))                 // same version, 1 day later
        assertTrue(Update.shouldNotify(9, 9, 100, 100L + Update.RENAG))   // still not installed ➡ again
    }

    @Test fun sha256OfFile() {
        val f = File.createTempFile("app", ".apk").apply { writeText("abc"); deleteOnExit() }
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Update.sha256(f))
    }
}
