package de.strix.marxversion

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.DayLog
import appkit.rescue.DbRescue
import de.strix.marxversion.data.Mark
import de.strix.marxversion.data.MarxDb
import de.strix.marxversion.data.NotesRescue
import de.strix.marxversion.data.ReadLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.RandomAccessFile

/** 💾 #775 (adr D-124) a broken `marx.db` nvr costs a reader their notes · 1 [start] = 1 app process (own MarxDb)
 *  · th rescue = th kit's (D-126), its own tst runs on a toy schema · here = th same cases on our real tables + config */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DbRescueTest {
    private val ctx = ApplicationProvider.getApplicationContext<Application>()
    private val f: File get() = ctx.getDatabasePath("marx.db")
    private val dir: File get() = f.parentFile!!

    @Before @After fun clean() { dir.listFiles()?.forEach { it.delete() }; NotesRescue.brokenNow.value = false; NotesRescue.midFill = {} }

    private fun <R> start(use: suspend (MarxDb) -> R): R {
        val d = MarxDb.create(ctx)
        return try { runBlocking { d.openHelper.writableDatabase; use(d) } } finally { d.close() }
    }
    private fun note(i: Int) = "Notiz $i: Ware ☭ " + "Mehrwert ".repeat(20)
    /** enough rows 4 many pages: 1 broken page ≠ all gone */
    private fun seed(n: Int = 120) = start { d ->
        for (i in 1..n) d.marks().put(Mark("1,$i", highlight = i % 4, bookmark = i % 2 == 0, note = note(i), updatedAt = 1000L + i))
        d.logs().readAll((1..n).map { ReadLog("1,$it", 5L) })
        d.logs().day(DayLog("2026-12-01", "kapital", 1)); d.logs().day(DayLog("2026-12-02", "kapital", 2))
    }
    private fun notes() = start { d -> d.marks().all().first().associate { it.verseId to it.note } }
    private fun junk(from: Long, n: Int) = RandomAccessFile(f, "rw").use { it.seek(from); it.write(ByteArray(n) { i -> (i * 31 + 7).toByte() }) }
    private fun kept() = dir.listFiles()!!.filter { ".kept-" in it.name && it.length() > 0 }

    @Test fun healthyFileIsLeftAlone() {
        seed()
        assertEquals(120, notes().size)
        assertNull(NotesRescue.report(ctx)); assertTrue(kept().isEmpty())
        assertFalse(DbRescue.damaged(File(dir, NotesRescue.copyName)))
    }

    /** th whole file = noise · nothing readable ➡ th copy o th last start brings all back */
    @Test fun junkFile_allBackFromTheCopy() {
        seed(); notes()                                    // 2nd start = copy made
        f.writeBytes(ByteArray(20_000) { (it * 31 + 7).toByte() })
        val got = notes()
        assertEquals(120, got.size); assertEquals(note(77), got["1,77"])
        start { d -> assertEquals(2, d.logs().days().first().size); assertEquals(120, d.logs().readIds().first().size) }
        val r = NotesRescue.report(ctx)!!
        assertEquals("notes + marks, reading days", listOf(120, 2), r.counts)
        assertEquals("th broken file is kept as it was", 20_000L, File(dir, r.file!!).length())
        assertNotNull(NotesRescue.zip(ctx, r, File(ctx.cacheDir, "share/x.zip"))!!.takeIf { it.length() > 0 })
        NotesRescue.seen(ctx); assertNull("told once", NotesRescue.report(ctx))
        notes(); assertNull("nxt start: quiet", NotesRescue.report(ctx))
    }

    /** 1 page broken, no copy: evy oth page's rows r read out o th broken file */
    @Test fun onePageBroken_theRestIsReadFromTheBrokenFile() {
        seed(); File(dir, NotesRescue.copyName).delete()
        val page = SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { it.pageSize }
        val at = f.readBytes().let { b -> note(60).toByteArray().let { n -> (0..b.size - n.size).first { i -> n.indices.all { b[i + it] == n[it] } } } }
        junk(at / page * page, page.toInt())
        assertTrue("th trap is real", DbRescue.damaged(f))
        val got = notes()
        assertTrue("only ${got.size} back", got.size in 90..119)
        got.forEach { (id, n) -> assertEquals(note(id.substringAfter(',').toInt()), n) }
        assertEquals(got.size, NotesRescue.report(ctx)!!.counts[0])
    }

    /** both: th broken file hs th newest note, th copy hs th lost page · newer row wins */
    @Test fun brokenFileAndCopyAreMerged_newestWins() {
        seed(); notes()
        start { d -> d.marks().put(Mark("1,1", note = "neu nach der Kopie", updatedAt = 9_999_999)) }     // copy = still th old text
        val page = SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { it.pageSize }
        val at = f.readBytes().let { b -> note(60).toByteArray().let { n -> (0..b.size - n.size).first { i -> n.indices.all { b[i + it] == n[it] } } } }
        junk(at / page * page, page.toInt())
        val got = notes()
        assertEquals(120, got.size); assertEquals("neu nach der Kopie", got["1,1"]); assertEquals(note(60), got["1,60"])
    }

    @Test fun emptyOrMissingFile_backFromTheCopy() {
        seed(); notes()
        f.writeBytes(ByteArray(0))
        assertEquals(120, notes().size); assertEquals(120, NotesRescue.report(ctx)!!.counts[0])
        assertNull("no file 2 share", NotesRescue.report(ctx)!!.file)
        notes(); dir.listFiles()!!.filter { it.name.startsWith("marx.db") }.forEach { it.delete() }
        assertEquals(120, notes().size)
    }

    @Test fun freshInstallSaysNothing() { assertTrue(notes().isEmpty()); assertNull(NotesRescue.report(ctx)) }

    private val wal get() = File(f.path + "-wal")
    /** 5 notes written, app killed: they r only i th write log (closing th db wd fold it i ➡ files taken while it's open) */
    private fun killedAfterFiveNotes() {
        val d = MarxDb.create(ctx)
        val main: ByteArray; val log: ByteArray
        try {
            runBlocking { for (i in 1..5) d.marks().put(Mark("2,$i", note = "neu $i", updatedAt = 5000L + i)) }
            main = f.readBytes(); log = wal.readBytes()
        } finally { d.close() }
        f.writeBytes(main); wal.writeBytes(log); File(f.path + "-shm").delete()
    }

    @Test fun aKilledAppsWriteLogIsFine() {
        seed(); notes(); killedAfterFiveNotes()
        assertTrue("th tst stages a log", wal.length() > 10_000)
        assertEquals(DbRescue.LogState.OK, DbRescue.logState(wal))
        wal.appendBytes(ByteArray(900) { 3 })                       // th last write cut off half way = normal
        assertEquals(DbRescue.LogState.OK, DbRescue.logState(wal))
        assertEquals(125, notes().size); assertNull(NotesRescue.report(ctx))
    }

    /** 🦊: SQLite drops th whole log wo a word, th notes i it r i no copy yet ➡ th reader must hear about it */
    @Test fun writeLogsStartBroken_toldEvenWhenNothingCameBack() {
        for (at in listOf(0, 17)) {                                 // th fixed number · th salts
            clean(); seed(); notes(); killedAfterFiveNotes()
            wal.writeBytes(wal.readBytes().also { it[at] = (it[at] + 1).toByte() })
            assertEquals(DbRescue.LogState.HEAD, DbRescue.logState(wal))
            assertEquals(120, notes().size)
            val r = NotesRescue.report(ctx)!!
            assertNotNull("th log can be shared", NotesRescue.zip(ctx, r, File(ctx.cacheDir, "share/x.zip"))!!.takeIf { it.length() > 500 })
        }
    }

    /** 🦊: 1 bad piece i th middle = SQLite forgets evything behind it, th file itself looks healthy */
    @Test fun writeLogsMiddleBroken_frontKept_andTold() {
        seed(); notes(); killedAfterFiveNotes()
        val b = wal.readBytes(); val frame = 24 + java.nio.ByteBuffer.wrap(b).getInt(8)
        val at = 32 + frame * ((b.size - 32) / frame / 2) + 200
        wal.writeBytes(b.also { it[at] = (it[at] + 1).toByte() })
        assertEquals(DbRescue.LogState.MIDDLE, DbRescue.logState(wal))
        val got = notes()
        assertTrue("old ones all there, front o th log 2: ${got.size}", got.size in 121..124)
        assertNotNull(NotesRescue.report(ctx)!!.file)
    }

    /** however th db got poorer: th copy isn't overwritten by it, its rows come back */
    @Test fun aDbThatLostRowsNeverReplacesTheCopy() {
        seed(); notes()
        start { d -> d.openHelper.writableDatabase.execSQL("DELETE FROM Mark WHERE verseId = '1,5'") }
        assertEquals(note(5), notes()["1,5"]); assertNotNull("told", NotesRescue.report(ctx))
    }

    /** a note emptied o a mark taken off by th reader = a row stays ➡ no false alarm, it doesn't come back */
    @Test fun aNoteTheReaderDeletedStaysDeleted() {
        seed(); notes()
        start { d -> d.marks().put(Mark("1,5", updatedAt = 9_999)) }
        assertNull(notes()["1,5"]); assertNull(NotesRescue.report(ctx))
    }

    /** breaks while th app runs (a query hits it): set aside, not deleted · th nxt start brings th rows back */
    @Test fun breaksWhileRunning_keptAndBackAfterRestart() {
        seed(); notes()
        val d = MarxDb.create(ctx)
        try {
            val raw = d.openHelper.writableDatabase
            d.openHelper.let { raw.path }                               // open · now Android's own handler reports it
            org.robolectric.util.ReflectionHelpers.getField<SQLiteDatabase>(raw, "delegate").let {
                org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any?>(it, "onCorruption") }
            assertTrue("reader is told", NotesRescue.brokenNow.value)
            assertFalse("not left i place", f.exists())
            assertTrue("not deleted", dir.listFiles()!!.any { ".broken-" in it.name && it.length() > 0 })
        } finally { runCatching { d.close() } }
        assertEquals(120, notes().size); assertEquals(120, NotesRescue.report(ctx)!!.counts[0])
        assertFalse(NotesRescue.brokenNow.value)
    }

    // ── cali's review (#787 A-D, pr/cali/review_of_omm_rescue_1227.md) ──

    /** 1 app process th Android kills (th normal end on a phone): th write log is not folded i */
    private fun killed(use: suspend (MarxDb) -> Unit) {
        val d = MarxDb.create(ctx)
        val main: ByteArray; val log: ByteArray
        try {
            runBlocking { d.openHelper.writableDatabase; use(d) }
            main = f.readBytes(); log = if (wal.exists()) wal.readBytes() else ByteArray(0)
        } finally { d.close() }
        f.writeBytes(main); wal.writeBytes(log); File(f.path + "-shm").delete()
    }

    /** A · stamps = phone clock, it can go back ➡ an older stamp is no proof o a loss */
    @Test fun clockSetBack_theNewestTextStays() {
        start { d -> d.marks().put(Mark("1,1", note = "first text", updatedAt = 2_000_000)) }
        notes()
        start { d -> d.marks().put(Mark("1,1", note = "second text", updatedAt = 1_000_000)) }
        assertEquals("second text", notes()["1,1"])
        assertNull("a healthy file, nothing 2 tell", NotesRescue.report(ctx))
    }

    /** A, w a file th really broke: wh stood i th file is later than th copy, wh ever th stamps say */
    @Test fun clockSetBack_brokenFileBeatsTheCopy() {
        seed(); notes()
        start { d -> d.marks().put(Mark("1,1", note = "second text", updatedAt = 1)) }
        val page = SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { it.pageSize }
        val at = f.readBytes().let { b -> note(60).toByteArray().let { n -> (0..b.size - n.size).first { i -> n.indices.all { b[i + it] == n[it] } } } }
        junk(at / page * page, page.toInt())
        val got = notes()
        assertEquals("second text", got["1,1"]); assertEquals(note(60), got["1,60"])
    }

    /** B · th real migrate, called b4 anything opened th db (th race AppVm.init can lose) */
    @Test fun idMove_noteDoesNotComeBackUnderItsOldId() {
        val moves = de.strix.marxversion.data.IdMoves.load(ctx)
        val (old, new) = moves.entries.first { it.value !in moves }
        start { d -> d.marks().put(Mark(old, note = "mine", updatedAt = 1000)) }
        val d = MarxDb.create(ctx)
        val prefs = de.strix.marxversion.data.Prefs(ctx)          // prefs outlive a tst method (Robolectric)
        try { runBlocking { prefs.setIdMovesDone(0); assertTrue(de.strix.marxversion.data.IdMoves.migrate(ctx, d, prefs) > 0) } } finally { d.close() }
        assertEquals(mapOf(new to "mine"), notes())
        assertNull("a healthy file, nothing 2 tell", NotesRescue.report(ctx))
    }

    /** C · a phone kills th app ➡ th log stays ➡ th bad piece must not be found again at evy start */
    @Test fun brokenLogIsToldOnce_notAtEveryStart() {
        seed(); notes(); killedAfterFiveNotes()
        val b = wal.readBytes(); val frame = 24 + java.nio.ByteBuffer.wrap(b).getInt(8)
        val at = 32 + frame * ((b.size - 32) / frame / 2) + 200
        wal.writeBytes(b.also { it[at] = (it[at] + 1).toByte() })
        killed { }
        assertNotNull("told th 1st time", NotesRescue.report(ctx)); NotesRescue.seen(ctx)
        killed { d -> d.marks().put(Mark("3,1", note = "a new note", updatedAt = 9000)) }
        assertNull("start 2", NotesRescue.report(ctx))
        killed { }
        assertNull("start 3", NotesRescue.report(ctx))
        assertEquals("1 log copy", 1, dir.listFiles()!!.count { it.name.endsWith("-wal") && it.name != wal.name })
        assertEquals("a new note", notes()["3,1"])
    }

    /** 🦊: an edit sat only i th log, th copy alr hs it, then th log breaks ➡ th db shows th old txt ➡ both kept, nobody can tell which is newer */
    @Test fun brokenLog_anEditOnlyTheCopyHas() {
        start { d -> d.marks().put(Mark("1,1", note = "erste Fassung", updatedAt = 1)); d.marks().put(Mark("1,2", note = "kurz", updatedAt = 1)) }
        killed { d -> d.marks().put(Mark("1,1", note = "ganz anders", updatedAt = 2)); d.marks().put(Mark("1,2", note = "kurz und mehr", updatedAt = 2)) }
        killed { }                                                 // start: copy made, w th edits
        wal.writeBytes(wal.readBytes().also { it[17] = (it[17] + 1).toByte() })
        assertEquals(DbRescue.LogState.HEAD, DbRescue.logState(wal))
        assertEquals(mapOf("1,1" to "erste Fassung\n\nganz anders", "1,2" to "kurz und mehr"), notes())
    }

    /** 🦊: a rescue still due ➡ th id moves wait (they drop th copy it needs) */
    @Test fun idMovesWaitForADueRescue() {
        seed(); notes()
        f.writeBytes(ByteArray(20_000) { (it * 31 + 7).toByte() })
        NotesRescue.midFill = { throw android.database.sqlite.SQLiteFullException("database or disk is full") }
        val prefs = de.strix.marxversion.data.Prefs(ctx)
        val was = runBlocking { prefs.idMovesDone() }
        runBlocking { prefs.setIdMovesDone(0) }
        try {
            start { d -> assertEquals(0, de.strix.marxversion.data.IdMoves.migrate(ctx, d, prefs)) }
            assertEquals("not ticked off", 0, runBlocking { prefs.idMovesDone() })
        } finally { runBlocking { prefs.setIdMovesDone(was) } }
        NotesRescue.midFill = {}
        assertEquals(120, notes().size)
    }

    /** D · killed when th file was aside + its log not yet */
    @Test fun killedBetweenTheRenames_theLogsNotesSurvive() {
        seed(); notes(); killedAfterFiveNotes()
        f.renameTo(File(f.path + ".broken-123"))
        assertEquals("th 5 newest notes sat only i th log", 125, notes().size)
    }

    /** a rescue failed, th reader goes on i th empty db + marks a ¶ he hd a note on ➡ later both r there */
    @Test fun writtenBetweenAFailedAndAGoodRescue_bothStay() {
        seed(); notes()
        f.writeBytes(ByteArray(20_000) { (it * 31 + 7).toByte() })
        NotesRescue.midFill = { throw android.database.sqlite.SQLiteFullException("database or disk is full") }
        start { d -> d.marks().put(Mark("1,5", bookmark = true, updatedAt = 9_999)); d.marks().put(Mark("1,6", note = "neu", updatedAt = 9_999)) }
        NotesRescue.midFill = {}
        val got = start { d -> d.marks().all().first().associateBy { it.verseId } }
        assertEquals(note(5), got["1,5"]!!.note); assertTrue(got["1,5"]!!.bookmark)
        assertEquals("neu\n\n" + note(6), got["1,6"]!!.note)
    }

    /** 🔒 files DEV 1.2.4 left on a fon b4 th move i2 th kit: a due rescue ("00" = both real) + a popup not seen yet (3 lines) */
    @Test fun filesFromTheBuildBeforeTheKit() {
        assertEquals("marx_good.db", NotesRescue.copyName)
        File(dir.apply { mkdirs() }, "marx_rescue.txt").writeText("12\n3\nmarx.db.kept-5")
        assertEquals(DbRescue.Report(listOf(12, 3), "marx.db.kept-5"), NotesRescue.report(ctx))
        File(dir, "marx_rescue.txt").writeText("12\n3\n")
        assertEquals(DbRescue.Report(listOf(12, 3), null), NotesRescue.report(ctx))
        NotesRescue.seen(ctx)
        seed(); notes(); start { d -> d.marks().put(Mark("1,5", note = "neu", updatedAt = 1)) }
        File(f.path + ".broken-00").createNewFile()
        assertEquals("neu\n\n" + note(5), notes()["1,5"])
    }

    /** a fill th fails (full disk) must not cost th copy: th file stays "broken-", th nxt start tries again */
    @Test fun aFailedRescueRunsAgain_andTheCopyStays() {
        seed(); notes()
        f.writeBytes(ByteArray(20_000) { (it * 31 + 7).toByte() })
        NotesRescue.midFill = { throw android.database.sqlite.SQLiteFullException("database or disk is full") }
        repeat(2) { assertTrue("app runs on, empty", notes().isEmpty()) }     // 2nd start: a healthy, EMPTY db ➡ must not become th copy
        assertNull("nothing 2 tell yet", NotesRescue.report(ctx))
        NotesRescue.midFill = {}
        assertEquals(120, notes().size)
        assertTrue(dir.listFiles()!!.none { ".broken-" in it.name })
    }
}
