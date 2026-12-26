package de.strix.marxversion

import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.Kreis
import de.strix.marxversion.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 💥 QA @1223 (#679) crash-path fixes · each tst = red wo its fix */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class CrashPathsTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()

    /** disk full: a DataStore / Room write throws out o a bare launch ➡ wo [bgGuard] it reaches th thread's uncaught handler (= app dead) */
    @Test fun failedBackgroundWriteIsLoggedNotFatal() {
        val old = Thread.getDefaultUncaughtExceptionHandler()
        var fatal: Throwable? = null
        Thread.setDefaultUncaughtExceptionHandler { _, e -> fatal = e }
        try {
            runBlocking {
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined + bgGuard)
                scope.launch { throw java.io.IOException("No space left on device") }.join()
                var after = false
                scope.launch { after = true }.join()
                assertTrue("th scope lives on aftr a failed task", after)
            }
            assertNull("no uncaught exception", fatal)
        } finally { Thread.setDefaultUncaughtExceptionHandler(old) }
    }

    /** #732 0 bytes free: WorkManager threw on its own thread at evy start (real proof = update_test "red space" on an emulator) ·
     *  here: MarxApp hands it a handler + th library's own start is out o th manifest, else MarxApp's config is nvr used */
    @Test fun workManagerFailureIsLoggedNotFatal() {
        val h = MarxApp().workManagerConfiguration.initializationExceptionHandler
        assertNotNull("handler set", h)
        h!!.accept(android.database.sqlite.SQLiteFullException("database or disk is full"))
        val p = ctx.packageManager.getProviderInfo(android.content.ComponentName(ctx, "androidx.startup.InitializationProvider"),
            android.content.pm.PackageManager.GET_META_DATA)
        assertNull("starts by itself again", p.metaData?.getString("androidx.work.WorkManagerInitializer"))
    }

    /** KreisWorker treats "no seen mark" as "1st run, no backlog" ➡ a fresh Kreis needs its mark at founding / joining,
     *  else th 1st msg a friend writes is swallowed · re-adding (rename) keeps th old mark */
    @Test fun newKreisGetsASeenMarkOnce() = runBlocking {
        val p = Prefs(ctx)
        assertNull(p.kreisSeen("!fresh:scagent.de"))
        val t0 = System.currentTimeMillis()
        p.addKreis(Kreis("!fresh:scagent.de", "ABC234", "Küche"))
        val mark = p.kreisSeen("!fresh:scagent.de")
        assertNotNull("founded / joined ➡ marked", mark)
        assertTrue(mark!! >= t0)
        val later = mark + 3_600_000   // a msg read 1 h on (th mark only goes up)
        p.setKreisSeen("!fresh:scagent.de", later)
        p.addKreis(Kreis("!fresh:scagent.de", "ABC234", "Kapital-Küche"))
        assertEquals("a 2nd add must not reset wh was seen", later, p.kreisSeen("!fresh:scagent.de"))
    }

    /** review_1225 tst gap (D-109): a broken settings file threw on EVERY read = crash on evy start til "clear data" ➡ th
     *  app's handler starts fresh · own store file here (th app's store is 1 per process, alr open) w th app's handler */
    @Test fun brokenSettingsFileStartsFresh_andWritesWorkAgain() = runBlocking {
        val f = java.io.File(java.nio.file.Files.createTempDirectory("ds").toFile(), "settings.preferences_pb")
        f.writeBytes(ByteArray(64) { 0xFF.toByte() })   // not a protobuf
        val key = androidx.datastore.preferences.core.stringPreferencesKey("k")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val plain = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = scope) { f }
            assertTrue("th trap is real: no handler = th read throws",
                runCatching { plain.data.first() }.exceptionOrNull() is androidx.datastore.core.CorruptionException)
        } finally { scope.coroutineContext[kotlinx.coroutines.Job]!!.let { it.cancel(); it.join() } }
        f.writeBytes(ByteArray(64) { 0xFF.toByte() })
        val scope2 = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val ours = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(
                corruptionHandler = de.strix.marxversion.data.freshOnCorrupt, scope = scope2) { f }
            assertTrue("fresh, not a crash", ours.data.first().asMap().isEmpty())
            ours.updateData { it.toMutablePreferences().apply { set(key, "v") } }
            assertEquals("v", ours.data.first()[key])
        } finally { scope2.coroutineContext[kotlinx.coroutines.Job]!!.let { it.cancel(); it.join() }; f.parentFile?.deleteRecursively() }
    }

    /** ⚡ review_1225: th reading position sat i `Settings` ➡ evy page turn = a new Settings = evy screen th reads settings
     *  recomposed (th root 1st) + th plan-unlock flow ran again · now: own flow, Settings stays th same object-equal value */
    @Test fun aPageTurnDoesNotChangeSettings() = runBlocking {
        val p = Prefs(ctx)
        val seen = java.util.concurrent.CopyOnWriteArrayList<de.strix.marxversion.data.Settings>()
        val job = CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            p.settings.distinctUntilChanged().collect { seen += it }   // = wh a StateFlow hands 2 th screens
        }
        while (seen.isEmpty()) kotlinx.coroutines.delay(10)
        listOf("1,1", "1,5", "1,9", "13,105").forEach { p.setReadPos(it) }
        assertEquals("13,105", p.readPos.first())
        val was = seen.first().readScale
        try {
            p.setReadScale(was + 0.25f)                               // a real setting still arrives
            kotlinx.coroutines.withTimeout(5_000) { while (seen.size < 2) kotlinx.coroutines.delay(10) }
            job.cancel()
            assertEquals("4 page turns = 0 new Settings · 1 real change = 1", 2, seen.size)
            assertEquals(was + 0.25f, seen.last().readScale)
        } finally { p.setReadScale(was) }                             // prefs outlive th tst method (Robolectric)
    }

    /** review_1225: 1 bad date row (half-written · a backup fr elsewhere) crashed th badge + plan-unlock flows = th app at start */
    @Test fun aBadDateRowIsSkippedNotACrash() {
        val days = listOf("2026-11-01", "not a date", "2026-13-45", "", "2026-11-02").map { de.strix.marxversion.data.DayLog(it, "p", 0) }
        assertEquals(setOf(java.time.LocalDate.of(2026, 11, 1), java.time.LocalDate.of(2026, 11, 2)), de.strix.marxversion.logic.readDates(days))
        assertNull(de.strix.marxversion.logic.dateOrNull(null)); assertNull(de.strix.marxversion.logic.dateOrNull("gestern"))
        assertEquals(2, de.strix.marxversion.logic.streakGame(days, java.time.LocalDate.of(2026, 11, 2)).streak)
    }

    /** review_1225: 2 shares i a row = 2 files (th 2nd rewrote th PNG th 1st target was still reading) · old ones r swept */
    @Test fun everyShareGetsItsOwnFile_oldOnesGo() {
        val dir = java.nio.file.Files.createTempDirectory("share").toFile()
        val a = de.strix.marxversion.ui.shareFile(dir, 1_000_000).apply { writeText("a"); setLastModified(1_000_000) }
        val b = de.strix.marxversion.ui.shareFile(dir, 1_000_000).apply { writeText("b"); setLastModified(1_000_000) }
        assertTrue(a != b && a.exists() && b.exists())
        val later = de.strix.marxversion.ui.shareFile(dir, 1_000_000 + 3_600_001)
        assertTrue("older than 1 h = gone", !a.exists() && !b.exists())
        assertTrue(later.name.endsWith(".png") && later.parentFile == dir)
        dir.deleteRecursively()
    }

    /** review_1225: a Kreis fr b4 that fix, still empty: th worker's 1st look marked it w `newest` = 0, which setKreisSeen
     *  drops (it only raises) ➡ no mark ➡ "1st run" again on its 1st real msg = nvr announced */
    @Test fun emptyOldKreisStillGetsItsMark() = runBlocking {
        val p = Prefs(ctx)
        p.setKreisSeen("!old:scagent.de", 0)
        assertNull("th bug's ground: a 0 mark is no mark", p.kreisSeen("!old:scagent.de"))
        p.setKreisSeen("!old:scagent.de", de.strix.marxversion.notify.firstSeenMark(0))
        assertNotNull(p.kreisSeen("!old:scagent.de"))
        assertEquals(1_700_000_000_000, de.strix.marxversion.notify.firstSeenMark(1_700_000_000_000))   // a real newest stays
    }
}

/** 💥 review_1225 crash paths th need th real app on screen */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = ShotsApp::class)
class CrashPathsUiTest {
    @get:Rule val rule = createEmptyComposeRule(effectRule)
    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
    private fun pump() { repeat(3) { shadowOf(Looper.getMainLooper()).idle() }; rule.mainClock.advanceTimeBy(600); rule.waitForIdle() }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()

    /** a Kreis notification / invite link opens th 👥 tab — once · th counter behind it only went up ➡ evy later activity
     *  re-create (rotate · dark mode · font size) threw u back there fr wherever u were */
    @Test fun kreisLinkOpensTheTabOnce_notAgainOnRotate() {
        val i = Intent(ApplicationProvider.getApplicationContext<android.app.Application>(), MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_POP, "kreis")
        ActivityScenario.launch<MainActivity>(i).use { sc ->
            idle()
            rule.waitUntil(30_000) { pump(); has("Solidarity, not competition") }    // th link did its job
            rule.onAllNodesWithText("Read").onFirst().performClick()
            rule.waitUntil(15_000) { pump(); has("Search the book") }
            sc.recreate()
            idle(); repeat(5) { pump() }
            assertTrue("still on 📚 Read aftr th re-create", has("Search the book"))
            assertTrue("not back on th Kreis tab", !has("Solidarity, not competition"))
        }
    }

    private fun view(uri: String) = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(uri),
        ApplicationProvider.getApplicationContext<android.app.Application>(), MainActivity::class.java)

    /** review_1225 tst gap: th 2 link doors any app on th fon can knock on (`ohmymarx://kreis/…` · `ohmymarx://b/…`) */
    @Test fun inviteLinkShowsACleanCode_andOnlyAsks() {
        assertEquals("K7M2Q9", inviteCode("k7m2q9")); assertEquals("K7M2Q9BX", inviteCode("k7m2-q9<b>xyz12345"))
        listOf(null, "", "%00", "---", "abc", "кружок", "ⅯⅯⅯⅯⅯⅯ").forEach { assertNull("$it", inviteCode(it)) }
        ActivityScenario.launch<MainActivity>(view("ohmymarx://kreis/k7m2-q9<b>xyz12345")).use {
            idle()
            rule.waitUntil(30_000) { pump(); has("Invitation to a reading circle") }
            assertTrue("th cleaned code, nothing else o th link", has("K7M2Q9BX") && !has("xyz") && !has("<b>"))
            assertTrue("it asks, it does not join", has("Join") && has("Not now"))
        }
    }

    @Test fun bookLinkOpensThatPassage() {
        ActivityScenario.launch<MainActivity>(view("ohmymarx://b/1,1")).use {
            idle()
            rule.waitUntil(30_000) { pump(); has("wealth of those societies") }
        }
    }

    @Test fun junkLinksOpenTheAppAndNothingElse() {
        for (u in listOf("ohmymarx://b/../../etc/passwd", "ohmymarx://b/99,9999", "ohmymarx://b/", "ohmymarx://b/1,1%00x",
            "ohmymarx://b/" + "9".repeat(5000), "ohmymarx://kreis/", "ohmymarx://kreis/%00%0A", "ohmymarx://kreis/-", "ohmymarx://nope/x"))
            ActivityScenario.launch<MainActivity>(view(u)).use {
                idle()
                // th app is up on its start screen (a crash = launch throws) · th tab bar = not inside th reader
                val up = runCatching { rule.waitUntil(20_000) { pump(); has("Read") && has("Plans") } }.isSuccess
                repeat(3) { pump() }
                assertTrue("${u.take(40)} ➡ start screen", up)
                assertTrue(u.take(40), !has("Invitation to a reading circle") && !has("wealth of those societies"))
            }
        assertEquals("13,105", de.strix.marxversion.ui.bookId("13,105")); assertEquals("V1,2", de.strix.marxversion.ui.bookId("V1,2"))
        listOf(null, "", "1,1\u0000x", "1,1/../x", " 1,1", "999,1", "1,99999", "passwd").forEach { assertNull("$it", de.strix.marxversion.ui.bookId(it)) }
    }

    /** review_1225: th note editor's state was plain `remember` ➡ rotate / dark-mode flip while typing = th words gone */
    @Test fun noteDraftSurvivesARotate() {
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            idle()
            rule.waitUntil(30_000) { pump(); has("Read") }
            rule.onAllNodesWithText("Read").onFirst().performClick()
            rule.waitUntil(15_000) { pump(); has("p. 49") }
            rule.onAllNodesWithText("p. 49", substring = true).onFirst().performClick()
            rule.waitUntil(15_000) { pump(); has("wealth of those societies") }
            rule.onAllNodesWithText("wealth of those societies", substring = true).onFirst().performTouchInput { doubleClick() }
            rule.waitUntil(15_000) { pump(); rule.onAllNodesWithText("Note").fetchSemanticsNodes().isNotEmpty() }
            rule.onAllNodesWithText("Note").onFirst().performClick()
            rule.waitUntil(15_000) { pump(); rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
            rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Mehrwert, merken")
            pump()
            sc.recreate()
            idle(); repeat(5) { pump() }
            assertTrue("th words r still there (i th editor o saved as th note)", has("Mehrwert, merken"))
        }
    }
}
