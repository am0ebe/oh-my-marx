package de.strix.marxversion

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.DayLog
import de.strix.marxversion.data.DbRescue
import de.strix.marxversion.data.Mark
import de.strix.marxversion.data.MarxDb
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

/** 💾 #775 (adr D-124) a broken `marx.db` nvr costs a reader their notes · 1 [start] = 1 app process (own MarxDb) */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DbRescueTest {
    private val ctx = ApplicationProvider.getApplicationContext<Application>()
    private val f: File get() = ctx.getDatabasePath("marx.db")
    private val dir: File get() = f.parentFile!!

    @Before @After fun clean() { dir.listFiles()?.forEach { it.delete() }; DbRescue.brokenNow.value = false; DbRescue.midFill = {} }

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
        assertNull(DbRescue.report(ctx)); assertTrue(kept().isEmpty())
        assertFalse(DbRescue.damaged(File(dir, DbRescue.GOOD)))
    }

    /** th whole file = noise · nothing readable ➡ th copy o th last start brings all back */
    @Test fun junkFile_allBackFromTheCopy() {
        seed(); notes()                                    // 2nd start = copy made
        f.writeBytes(ByteArray(20_000) { (it * 31 + 7).toByte() })
        val got = notes()
        assertEquals(120, got.size); assertEquals(note(77), got["1,77"])
        start { d -> assertEquals(2, d.logs().days().first().size); assertEquals(120, d.logs().readIds().first().size) }
        val r = DbRescue.report(ctx)!!
        assertEquals(120 to 2, r.marks to r.days)
        assertEquals("th broken file is kept as it was", 20_000L, File(dir, r.file!!).length())
        assertNotNull(DbRescue.zip(ctx, r)!!.takeIf { it.length() > 0 })
        DbRescue.reportSeen(ctx); assertNull("told once", DbRescue.report(ctx))
        notes(); assertNull("nxt start: quiet", DbRescue.report(ctx))
    }

    /** 1 page broken, no copy: evy oth page's rows r read out o th broken file */
    @Test fun onePageBroken_theRestIsReadFromTheBrokenFile() {
        seed(); File(dir, DbRescue.GOOD).delete()
        val page = SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { it.pageSize }
        val at = f.readBytes().let { b -> note(60).toByteArray().let { n -> (0..b.size - n.size).first { i -> n.indices.all { b[i + it] == n[it] } } } }
        junk(at / page * page, page.toInt())
        assertTrue("th trap is real", DbRescue.damaged(f))
        val got = notes()
        assertTrue("only ${got.size} back", got.size in 90..119)
        got.forEach { (id, n) -> assertEquals(note(id.substringAfter(',').toInt()), n) }
        assertEquals(got.size, DbRescue.report(ctx)!!.marks)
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
        assertEquals(120, notes().size); assertEquals(120, DbRescue.report(ctx)!!.marks)
        assertNull("no file 2 share", DbRescue.report(ctx)!!.file)
        notes(); dir.listFiles()!!.filter { it.name.startsWith("marx.db") }.forEach { it.delete() }
        assertEquals(120, notes().size)
    }

    @Test fun freshInstallSaysNothing() { assertTrue(notes().isEmpty()); assertNull(DbRescue.report(ctx)) }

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
        assertEquals(DbRescue.Log3.OK, DbRescue.logState(wal))
        wal.appendBytes(ByteArray(900) { 3 })                       // th last write cut off half way = normal
        assertEquals(DbRescue.Log3.OK, DbRescue.logState(wal))
        assertEquals(125, notes().size); assertNull(DbRescue.report(ctx))
    }

    /** 🦊: SQLite drops th whole log wo a word, th notes i it r i no copy yet ➡ th reader must hear about it */
    @Test fun writeLogsStartBroken_toldEvenWhenNothingCameBack() {
        for (at in listOf(0, 17)) {                                 // th fixed number · th salts
            clean(); seed(); notes(); killedAfterFiveNotes()
            wal.writeBytes(wal.readBytes().also { it[at] = (it[at] + 1).toByte() })
            assertEquals(DbRescue.Log3.HEAD, DbRescue.logState(wal))
            assertEquals(120, notes().size)
            val r = DbRescue.report(ctx)!!
            assertNotNull("th log can be shared", DbRescue.zip(ctx, r)!!.takeIf { it.length() > 500 })
        }
    }

    /** 🦊: 1 bad piece i th middle = SQLite forgets evything behind it, th file itself looks healthy */
    @Test fun writeLogsMiddleBroken_frontKept_andTold() {
        seed(); notes(); killedAfterFiveNotes()
        val b = wal.readBytes(); val frame = 24 + java.nio.ByteBuffer.wrap(b).getInt(8)
        val at = 32 + frame * ((b.size - 32) / frame / 2) + 200
        wal.writeBytes(b.also { it[at] = (it[at] + 1).toByte() })
        assertEquals(DbRescue.Log3.MIDDLE, DbRescue.logState(wal))
        val got = notes()
        assertTrue("old ones all there, front o th log 2: ${got.size}", got.size in 121..124)
        assertNotNull(DbRescue.report(ctx)!!.file)
    }

    /** however th db got poorer: th copy isn't overwritten by it, its rows come back */
    @Test fun aDbThatLostRowsNeverReplacesTheCopy() {
        seed(); notes()
        start { d -> d.openHelper.writableDatabase.execSQL("DELETE FROM Mark WHERE verseId = '1,5'") }
        assertEquals(note(5), notes()["1,5"]); assertNotNull("told", DbRescue.report(ctx))
    }

    /** a note emptied o a mark taken off by th reader = a row stays ➡ no false alarm, it doesn't come back */
    @Test fun aNoteTheReaderDeletedStaysDeleted() {
        seed(); notes()
        start { d -> d.marks().put(Mark("1,5", updatedAt = 9_999)) }
        assertNull(notes()["1,5"]); assertNull(DbRescue.report(ctx))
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
            assertTrue("reader is told", DbRescue.brokenNow.value)
            assertFalse("not left i place", f.exists())
            assertTrue("not deleted", dir.listFiles()!!.any { ".broken-" in it.name && it.length() > 0 })
        } finally { runCatching { d.close() } }
        assertEquals(120, notes().size); assertEquals(120, DbRescue.report(ctx)!!.marks)
        assertFalse(DbRescue.brokenNow.value)
    }

    /** a fill th fails (full disk) must not cost th copy: th file stays "broken-", th nxt start tries again */
    @Test fun aFailedRescueRunsAgain_andTheCopyStays() {
        seed(); notes()
        f.writeBytes(ByteArray(20_000) { (it * 31 + 7).toByte() })
        DbRescue.midFill = { throw android.database.sqlite.SQLiteFullException("database or disk is full") }
        repeat(2) { assertTrue("app runs on, empty", notes().isEmpty()) }     // 2nd start: a healthy, EMPTY db ➡ must not become th copy
        assertNull("nothing 2 tell yet", DbRescue.report(ctx))
        DbRescue.midFill = {}
        assertEquals(120, notes().size)
        assertTrue(dir.listFiles()!!.none { ".broken-" in it.name })
    }
}
