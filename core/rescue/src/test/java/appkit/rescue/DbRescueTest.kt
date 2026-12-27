package appkit.rescue

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteFullException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.RandomAccessFile

/**
 * 💾 a damaged db nvr costs th user their data · a toy travel diary, no Room, schema 2 (schema 1 hd no `stars`):
 *   memo  key = a word · nvr deleted · 2 txts ➡ both kept          trip  auto number · key = code · can be deleted
 *   stop  auto number, no key, hangs on a trip                      photo hangs on a stop, may stand alone
 *   draft th trip being written now ➡ nvr out o th copy
 * 1 [start] = 1 app process
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DbRescueTest {
    private val ctx: Context get() = RuntimeEnvironment.getApplication()
    private val f: File get() = ctx.getDatabasePath("diary.db")
    private val dir: File get() = f.parentFile!!
    private val wal get() = File(f.path + "-wal")
    private var rescue = diary()

    private fun diary() = DbRescue("diary.db", listOf(
        Table("memo", key = listOf("word"), neverDeleted = true,
            clean = { r, _ -> r.takeIf { (it["word"] as? String)?.matches(Regex("w\\d+")) == true } },
            both = { db, old -> if (old["txt"] == null || old["txt"] == db["txt"]) db else db + ("txt" to listOfNotNull(db["txt"], old["txt"]).joinToString(" + ")) }),
        Table("trip", key = listOf("code"), id = "id", clean = { r, v -> if (v < 2) r + ("stars" to 3L) else r }),
        Table("stop", id = "id", refs = mapOf("trip_id" to "trip")),
        Table("photo", id = "id", refs = mapOf("stop_id" to "stop")),
        Table("draft", key = listOf("n"), fromCopy = false),
    ), counts = listOf("SELECT count(*) FROM memo WHERE txt IS NOT NULL", "SELECT count(*) FROM trip"))

    private class Schema(v: Int) : SupportSQLiteOpenHelper.Callback(v) {
        override fun onConfigure(db: SupportSQLiteDatabase) = db.setForeignKeyConstraintsEnabled(true)
        override fun onCreate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE memo (word TEXT NOT NULL PRIMARY KEY, txt TEXT, at INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE trip (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, code TEXT NOT NULL UNIQUE, km REAL NOT NULL" + (if (version > 1) ", stars INTEGER NOT NULL" else "") + ")")
            db.execSQL("CREATE TABLE stop (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, trip_id INTEGER NOT NULL REFERENCES trip(id) ON DELETE CASCADE, n INTEGER NOT NULL, place TEXT NOT NULL)")
            db.execSQL("CREATE TABLE photo (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, stop_id INTEGER REFERENCES stop(id), img BLOB NOT NULL)")
            db.execSQL("CREATE TABLE draft (n INTEGER NOT NULL PRIMARY KEY, json TEXT NOT NULL)")
        }
        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = db.execSQL("ALTER TABLE trip ADD COLUMN stars INTEGER NOT NULL DEFAULT 3")
    }

    private fun open(v: Int = 2, name: String = "diary.db"): SupportSQLiteOpenHelper = rescue.factory(ctx).create(
        SupportSQLiteOpenHelper.Configuration.builder(ctx).name(name).callback(Schema(v)).build()).also { it.setWriteAheadLoggingEnabled(true) }
    private fun <R> start(v: Int = 2, use: (SupportSQLiteDatabase) -> R): R { val h = open(v); return try { use(h.writableDatabase) } finally { h.close() } }
    /** 1 process th Android kills (th normal end on a phone): th write log is not folded i ➡ files taken while it's open */
    private fun killed(use: (SupportSQLiteDatabase) -> Unit) {
        val h = open(); val main: ByteArray; val log: ByteArray
        try { use(h.writableDatabase); main = f.readBytes(); log = if (wal.exists()) wal.readBytes() else ByteArray(0) } finally { h.close() }
        f.writeBytes(main); wal.writeBytes(log); File(f.path + "-shm").delete()
    }

    @Before @After fun clean() { dir.mkdirs(); dir.listFiles()?.forEach { it.delete() }; rescue = diary() }

    private fun memo(d: SupportSQLiteDatabase, i: Int, txt: String?, at: Long = 1000L + i) =
        d.execSQL("INSERT INTO memo VALUES (?, ?, ?) ON CONFLICT(word) DO UPDATE SET txt = excluded.txt, at = excluded.at", arrayOf<Any?>("w$i", txt, at))
    private fun txt(i: Int) = "Memo $i: Straße ☭ " + "unterwegs ".repeat(20)
    /** a trip w `stops` stops, 1 photo on th 1st */
    private fun trip(d: SupportSQLiteDatabase, code: String, stops: Int = 3, km: Double = 1.5): Long {
        val id = d.compileStatement("INSERT INTO trip (code, km, stars) VALUES ('$code', $km, 5)").executeInsert()
        repeat(stops) { n ->
            val s = d.compileStatement("INSERT INTO stop (trip_id, n, place) VALUES ($id, $n, '$code/$n')").executeInsert()
            if (n == 0) d.execSQL("INSERT INTO photo (stop_id, img) VALUES (?, ?)", arrayOf(s, code.toByteArray()))
        }
        return id
    }
    /** enough rows 4 many pages: 1 broken page ≠ all gone */
    private fun seed(n: Int = 120) = start { d -> for (i in 1..n) memo(d, i, txt(i)); trip(d, "rom"); trip(d, "oslo") }
    private fun rows(d: SupportSQLiteDatabase, sql: String) = d.query(sql).use { c -> buildList { while (c.moveToNext()) add((0 until c.columnCount).joinToString("|") { c.getString(it) ?: "-" }) } }
    private fun memos(v: Int = 2) = start(v) { d -> rows(d, "SELECT word, txt FROM memo WHERE txt IS NOT NULL").associate { it.substringBefore('|') to it.substringAfter('|') } }
    /** "rom: rom/0 rom/1 rom/2 · 📷 rom" = trip ➡ its own stops ➡ its own photo */
    private fun trips() = start { d -> rows(d, "SELECT id, code FROM trip ORDER BY code").map { t -> val (id, code) = t.split('|')
        code + ": " + rows(d, "SELECT place FROM stop WHERE trip_id = $id ORDER BY n").joinToString(" ") +
            " · 📷 " + rows(d, "SELECT CAST(img AS TEXT) FROM photo JOIN stop ON stop.id = stop_id WHERE trip_id = $id").joinToString(" ") } }
    private val both = listOf("oslo: oslo/0 oslo/1 oslo/2 · 📷 oslo", "rom: rom/0 rom/1 rom/2 · 📷 rom")

    private fun noise(n: Int) = ByteArray(n) { (it * 31 + 7).toByte() }
    /** th page w memo i ➡ noise */
    private fun breakPageOf(i: Int) {
        val page = SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { it.pageSize }
        val b = f.readBytes(); val t = txt(i).toByteArray()
        val at = (0..b.size - t.size).first { o -> t.indices.all { b[o + it] == t[it] } }
        RandomAccessFile(f, "rw").use { it.seek(at / page * page); it.write(noise(page.toInt())) }
        assertTrue("th trap is real", DbRescue.damaged(f))
    }
    private fun breakLog(at: Int) = wal.writeBytes(wal.readBytes().also { it[at] = (it[at] + 1).toByte() })
    private fun breakLogsMiddle() {
        val b = wal.readBytes(); val frame = 24 + java.nio.ByteBuffer.wrap(b).getInt(8)
        breakLog(32 + frame * ((b.size - 32) / frame / 2) + 200)
        assertEquals(DbRescue.LogState.MIDDLE, DbRescue.logState(wal))
    }
    private fun full() { rescue.midFill = { throw SQLiteFullException("database or disk is full") } }
    private fun report() = rescue.report(ctx)

    // ── th 19 general cases omm hd (its oth 2 = its own id moves) ──

    @Test fun healthyFileIsLeftAlone() {
        seed(); assertEquals(120, memos().size)
        assertNull(report()); assertNull(rescue.pending.value)
        assertTrue(dir.listFiles()!!.none { ".kept-" in it.name })
        assertFalse(DbRescue.damaged(File(dir, rescue.copyName)))
    }

    @Test fun junkFile_allBackFromTheCopy() {
        seed(); memos(); f.writeBytes(noise(20_000))
        val got = memos()
        assertEquals(120, got.size); assertEquals(txt(77), got["w77"]); assertEquals(both, trips())
        val r = report()!!
        assertEquals(DbRescue.Report(listOf(120, 2), r.file), r); assertEquals("popup state", r, rescue.pending.value)
        assertEquals("th broken file is kept as it was", 20_000L, File(dir, r.file!!).length())
        assertTrue(rescue.zip(ctx, r, File(ctx.cacheDir, "share/x.zip"))!!.length() > 0)
        rescue.seen(ctx); assertNull("told once", report()); assertNull(rescue.pending.value)
        memos(); assertNull("nxt start: quiet", report())
    }

    @Test fun onePageBroken_theRestIsReadFromTheBrokenFile() {
        seed(); File(dir, rescue.copyName).delete(); breakPageOf(60)
        val got = memos()
        assertTrue("only ${got.size} back", got.size in 90..119)
        got.forEach { (w, t) -> assertEquals(txt(w.drop(1).toInt()), t) }
        assertEquals(got.size, report()!!.counts[0]); assertEquals(both, trips())
    }

    @Test fun brokenFileAndCopyAreMerged_theFileIsLater() {
        seed(); memos(); start { memo(it, 1, "new since th copy") }; breakPageOf(60)
        val got = memos()
        assertEquals(120, got.size); assertEquals("new since th copy", got["w1"]); assertEquals(txt(60), got["w60"])
        assertEquals("same rows i both files ➡ once", both, trips())
    }

    @Test fun emptyOrMissingFile_backFromTheCopy() {
        seed(); memos(); f.writeBytes(ByteArray(0))
        assertEquals(120, memos().size); assertEquals(120, report()!!.counts[0]); assertNull("no file 2 share", report()!!.file)
        memos(); dir.listFiles()!!.filter { it.name.startsWith("diary.db") }.forEach { it.delete() }
        assertEquals(120, memos().size); assertEquals(both, trips())
    }

    @Test fun freshInstallSaysNothing() { assertTrue(memos().isEmpty()); assertNull(report()) }

    private fun killedAfterFive() = killed { d -> for (i in 201..205) memo(d, i, "neu $i") }

    @Test fun aKilledAppsWriteLogIsFine() {
        seed(); memos(); killedAfterFive()
        assertTrue("th tst stages a log", wal.length() > 10_000); assertEquals(DbRescue.LogState.OK, DbRescue.logState(wal))
        wal.appendBytes(ByteArray(900) { 3 })                       // th last write cut off half way = normal
        assertEquals(DbRescue.LogState.OK, DbRescue.logState(wal))
        assertEquals(125, memos().size); assertNull(report())
    }

    @Test fun writeLogsStartBroken_toldEvenWhenNothingCameBack() {
        for (at in listOf(0, 17)) {                                 // th fixed number · th salts
            clean(); seed(); memos(); killedAfterFive(); breakLog(at)
            assertEquals(DbRescue.LogState.HEAD, DbRescue.logState(wal))
            assertEquals(120, memos().size)
            assertTrue("th log can be shared", rescue.zip(ctx, report()!!, File(ctx.cacheDir, "x.zip"))!!.length() > 500)
        }
    }

    @Test fun writeLogsMiddleBroken_frontKept_andTold() {
        seed(); memos(); killedAfterFive(); breakLogsMiddle()
        assertTrue(memos().size in 121..124); assertNotNull(report()!!.file); assertEquals("nothing doubled", both, trips())
    }

    @Test fun aDbThatLostRowsNeverReplacesTheCopy() {
        seed(); memos(); start { it.execSQL("DELETE FROM memo WHERE word = 'w5'") }
        assertEquals(txt(5), memos()["w5"]); assertNotNull("told", report())
    }

    @Test fun anEmptiedRowStaysEmpty() { seed(); memos(); start { memo(it, 5, null) }; assertNull(memos()["w5"]); assertNull(report()) }

    @Test fun breaksWhileRunning_keptAndBackAfterRestart() {
        seed(); memos()
        val h = open()
        try {
            val raw = h.writableDatabase
            org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any?>(org.robolectric.util.ReflectionHelpers.getField<SQLiteDatabase>(raw, "delegate"), "onCorruption")
            assertTrue("user is told", rescue.brokenNow.value); assertFalse("not left i place", f.exists())
            assertTrue("not deleted", dir.listFiles()!!.any { ".broken-" in it.name && it.length() > 0 })
        } finally { runCatching { h.close() } }
        assertEquals(120, memos().size); assertEquals(120, report()!!.counts[0]); assertFalse(rescue.brokenNow.value)
    }

    @Test fun clockSetBack_theNewestTextStays() {
        start { memo(it, 1, "first", at = 2_000_000) }; memos()
        start { memo(it, 1, "second", at = 1_000_000) }
        assertEquals("second", memos()["w1"]); assertNull("a healthy file, nothing 2 tell", report())
    }

    @Test fun clockSetBack_brokenFileBeatsTheCopy() {
        seed(); memos(); start { memo(it, 1, "second", at = 1) }; breakPageOf(60)
        val got = memos(); assertEquals("second", got["w1"]); assertEquals(txt(60), got["w60"])
    }

    @Test fun brokenLogIsToldOnce_notAtEveryStart() {
        seed(); memos(); killedAfterFive(); breakLogsMiddle()
        killed { }; assertNotNull("told th 1st time", report()); rescue.seen(ctx)
        killed { memo(it, 300, "a new one") }; assertNull("start 2", report())
        killed { }; assertNull("start 3", report())
        assertEquals("1 log copy", 1, dir.listFiles()!!.count { it.name.endsWith("-wal") && it.name != wal.name })
        assertEquals("a new one", memos()["w300"])
    }

    @Test fun brokenLog_anEditOnlyTheCopyHas_theAppDecides() {
        start { memo(it, 1, "first") }; killed { memo(it, 1, "second") }
        killed { }                                                 // start: copy made, w th edit
        breakLog(17); assertEquals("first + second", memos()["w1"])
    }

    @Test fun killedBetweenTheRenames_theLogsRowsSurvive() {
        seed(); memos(); killedAfterFive(); f.renameTo(File(f.path + ".broken-123"))
        assertEquals("th 5 newest sat only i th log", 125, memos().size)
    }

    @Test fun writtenBetweenAFailedAndAGoodRescue_bothStay() {
        seed(); memos(); f.writeBytes(noise(20_000)); full()
        start { memo(it, 5, null); memo(it, 6, "neu") }
        rescue.midFill = {}
        val got = memos(); assertEquals(txt(5), got["w5"]); assertEquals("neu + " + txt(6), got["w6"])
    }

    @Test fun aFailedRescueRunsAgain_andTheCopyStays() {
        seed(); memos(); f.writeBytes(noise(20_000)); full()
        repeat(2) { assertTrue("app runs on, empty", memos().isEmpty()) }     // 2nd start: a healthy, EMPTY db ➡ must not become th copy
        assertNull("nothing 2 tell yet", report()); assertTrue(rescue.due(ctx))
        rescue.midFill = {}
        assertEquals(120, memos().size); assertFalse(rescue.due(ctx)); assertEquals(both, trips())
    }

    // ── wh only an app w auto numbers, children, deletes + migrations needs ──

    /** fresh db aftr a failed rescue numbers fr 1 again: trip 1 = Kyiv now, was Rome ➡ evybody keeps their own stops */
    @Test fun autoNumbersUsedAgain_rowsGetNewOnes_childrenFollow() {
        seed(); memos(); f.writeBytes(noise(20_000)); full()
        start { trip(it, "kyiv", stops = 2) }
        rescue.midFill = {}
        assertEquals(listOf("kyiv: kyiv/0 kyiv/1 · 📷 kyiv") + both, trips()); assertEquals(0, report()!!.lost)
    }

    /** both breaks b4 a rescue came thru: 2 broken files + th copy, each w its own trip 1 */
    @Test fun brokenTwiceBeforeARescue_allThreeLivesComeTogether() {
        seed(); memos(); breakPageOf(60); full()
        start { d -> trip(d, "kyiv", stops = 2); for (i in 301..420) memo(d, i, txt(i)) }
        breakPageOf(350); memos()                                    // aside 2, fill fails again
        start { trip(it, "bern", stops = 1) }
        rescue.midFill = {}
        assertEquals(listOf("bern: bern/0 · 📷 bern", "kyiv: kyiv/0 kyiv/1 · 📷 kyiv") + both, trips())
        assertEquals(txt(60), memos()["w60"])
    }

    /** deleted + saved again = same code, new number ➡ th copy's old version must not hang its stops under th new one */
    @Test fun savedAgainSinceTheCopy_noDoubleChildren() {
        seed(); memos()
        start { d -> d.execSQL("DELETE FROM photo"); d.execSQL("DELETE FROM trip WHERE code = 'rom'"); trip(d, "rom", stops = 2) }
        breakPageOf(60)
        assertEquals(listOf(both[0], "rom: rom/0 rom/1 · 📷 rom"), trips())
    }

    /** same key written anew aftr th break, nothing th db cd hold twice ➡ th new one stays, th popup can say 1 is missing */
    @Test fun sameKeyAfterTheBreak_countedAsLost() {
        seed(); memos(); f.writeBytes(noise(20_000)); full()
        start { trip(it, "rom", stops = 1, km = 99.0) }
        rescue.midFill = {}
        assertEquals(listOf(both[0], "rom: rom/0 · 📷 rom"), trips()); assertEquals(1, report()!!.lost)
    }

    /** th user deletes a trip on a healthy file ➡ no alarm, stays deleted */
    @Test fun aDeletedRowIsNoAlarm() {
        seed(); memos(); start { d -> d.execSQL("DELETE FROM photo"); d.execSQL("DELETE FROM trip WHERE code = 'rom'") }
        assertEquals(1, trips().size); assertNull(report())
    }

    /** … but on a damaged one nobody can tell deleted fr lost ➡ it may come back, whole, once (known limit, [Table.neverDeleted]) */
    @Test fun aDeletedRowCanComeBackAfterDamage() {
        seed(); memos(); start { d -> d.execSQL("DELETE FROM photo"); d.execSQL("DELETE FROM trip WHERE code = 'rom'") }
        breakPageOf(60); assertEquals(both[1], trips()[1]); assertNotNull(report())
    }

    /** a child whose parent sat on th broken page (no copy): must stand under it ➡ lost + counted · may stand alone ➡ kept alone */
    @Test fun parentGone_childLostOrAlone() {
        start { trip(it, "rom", stops = 2) }; File(dir, rescue.copyName).delete()
        // a file th breaks its own rules, as a repaired page can: th trip + stop 1 r gone, their children not
        SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READWRITE).use { it.execSQL("DELETE FROM trip"); it.execSQL("DELETE FROM stop WHERE n = 0") }
        f.renameTo(File(f.path + ".broken-5"))
        start { d -> assertEquals(emptyList<String>(), rows(d, "SELECT * FROM stop")); assertEquals(listOf("-|rom"), rows(d, "SELECT stop_id, CAST(img AS TEXT) FROM photo")) }
        assertEquals(1, report()!!.lost)
    }

    /** app update + th file breaks: th copy still hs schema 1 ➡ `clean` knows its version, th new column gets wh th app says */
    @Test fun copyFromAnOlderSchema() {
        start(v = 1) { d -> d.execSQL("INSERT INTO trip (code, km) VALUES ('rom', 7.25)"); memo(d, 1, "alt") }
        start(v = 1) { }                                            // copy, schema 1
        f.writeBytes(noise(20_000))
        start { d -> assertEquals(listOf("rom|7.25|3"), rows(d, "SELECT code, km, stars FROM trip")); assertEquals(2, d.version) }
        assertEquals("alt", memos()["w1"])
    }

    /** a column nobody knows a value 4 ➡ 0 / "", th row isn't dropped 4 it */
    @Test fun missingColumn_theRowStillComesBack() {
        start(v = 1) { it.execSQL("INSERT INTO trip (code, km) VALUES ('rom', 1)") }; start(v = 1) { }
        f.writeBytes(noise(20_000))
        rescue = DbRescue("diary.db", listOf(Table("trip", key = listOf("code"), id = "id")), listOf("SELECT count(*) FROM trip"))
        start { assertEquals(listOf("rom|0"), rows(it, "SELECT code, stars FROM trip")) }
    }

    /** "being written now" out o a copy = old news ➡ only fr th broken file */
    @Test fun aDraftComesOnlyFromTheBrokenFile() {
        seed(); start { it.execSQL("INSERT INTO draft VALUES (1, 'half a trip')") }; memos()
        f.writeBytes(noise(20_000)); memos()
        start { assertEquals(emptyList<String>(), rows(it, "SELECT * FROM draft")); it.execSQL("INSERT INTO draft VALUES (1, 'now')") }
        breakPageOf(60); memos()
        start { assertEquals(listOf("1|now"), rows(it, "SELECT * FROM draft")) }
    }

    @Test fun anotherDbNameIsLeftAlone() {
        open(name = "tst.db").use { it.writableDatabase }
        assertTrue(dir.listFiles()!!.none { "good" in it.name || "rescue" in it.name })
    }

    /** a wrong table list = red at th app's 1st start, not on a user's bad day */
    @Test fun wrongTableListIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { Table("x") }
        assertThrows(IllegalArgumentException::class.java) { DbRescue("a.db", listOf(Table("stop", id = "id", refs = mapOf("trip_id" to "trip")), Table("trip", id = "id")), emptyList()) }
    }
}
