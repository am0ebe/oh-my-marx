package de.strix.marxversion.data

import android.content.Context
import android.database.Cursor
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.io.RandomAccessFile

/**
 * 💾 #775 (adr D-124): a broken `marx.db` = Android deletes it + puts an empty one there, wo a word ➡ notes · marks · streak gone.
 * Now, b4 th 1st query o evy process:
 *   file ok      ➡ a copy is made ([GOOD]) = th notes as o this start
 *   file broken  ➡ it's set aside (nvr deleted) ➡ fresh file ➡ filled w evy row th's still readable, then w th copy (newer row wins)
 *                ➡ [Report] waits til th reader saw it (popup, MainActivity)
 * th file breaks while th app runs ➡ set aside 2 + [brokenNow] ➡ popup "restart" ➡ th nxt start does th above
 * runs on th thread th opens th db (Room's own, nvr main)
 */
object DbRescue {
    private const val TAG = "omm"
    internal const val GOOD = "marx_good.db"
    private const val REPORT = "marx_rescue.txt"
    private const val BROKEN = ".broken-"        // set aside, rows not brought over yet
    private const val KEPT = ".kept-"            // brought over · stays 4 good
    private val PARTS = listOf("", "-wal", "-shm", "-journal")

    /** wh came back: rows i th db now · file = th damaged one (name i databases/), null = th file was simply gone */
    data class Report(val marks: Int, val days: Int, val file: String?)

    /** th db broke under th running app ➡ its connection is dead til a restart */
    val brokenNow = MutableStateFlow(false)

    private fun dir(ctx: Context): File = ctx.getDatabasePath("x").parentFile!!
    private fun asides(ctx: Context, name: String): List<File> =
        dir(ctx).listFiles { f -> f.name.startsWith(name + BROKEN) }.orEmpty().sortedBy { it.name }

    // ── b4 th open ──

    /** no handler: Android's own wd delete th file we r looking at */
    private val handsOff = DatabaseErrorHandler { }
    private fun openToRead(f: File): SQLiteDatabase =
        SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS, handsOff)

    /** only "damaged" counts · anything else (disk full · no access) = not our call, Room says wh it is */
    internal fun damaged(f: File): Boolean = try {
        openToRead(f).use { d -> d.rawQuery("PRAGMA quick_check(1)", null).use { !it.moveToFirst() || it.getString(0) != "ok" } }
    } catch (e: SQLiteDatabaseCorruptException) { true } catch (e: Exception) { Log.w(TAG, "db check: $e"); false }

    /** th write log (= th newest notes, til Android folds it i) starts w a fixed number · else SQLite skips it wo a word */
    internal fun logDamaged(wal: File): Boolean = wal.length() >= 32 &&
        runCatching { RandomAccessFile(wal, "r").use { it.readInt() } and 1.inv() != 0x377f0682 }.getOrDefault(false)

    /** rename = no space needed, works while it's open (th open handle follows th file) */
    internal fun setAside(db: File, parts: List<String> = PARTS): File {
        val to = File(db.path + BROKEN + System.currentTimeMillis())
        parts.forEach { p -> File(db.path + p).takeIf { it.exists() }?.renameTo(File(to.path + p)) }
        Log.w(TAG, "${db.name} damaged ➡ ${to.name}")
        return to
    }

    /** main file + write log ➡ 1 file, put i place i 1 step (a kill half way leaves th old copy) */
    private fun copyGood(ctx: Context, db: File) = runCatching {
        val tmp = File(dir(ctx), "$GOOD.tmp")
        PARTS.forEach { File(tmp.path + it).delete() }
        db.copyTo(tmp)
        File(db.path + "-wal").takeIf { it.exists() }?.copyTo(File(tmp.path + "-wal"))
        SQLiteDatabase.openDatabase(tmp.path, null, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS, handsOff).use { d ->
            d.rawQuery("PRAGMA journal_mode=DELETE", null).use { it.moveToFirst() }
        }
        check(!damaged(tmp)) { "copy is damaged" }
        check(tmp.renameTo(File(dir(ctx), GOOD))) { "rename" }
    }.onFailure { Log.w(TAG, "no copy o th notes: $it"); PARTS.forEach { p -> File(dir(ctx), "$GOOD.tmp$p").delete() } }

    private fun beforeOpen(ctx: Context, name: String) {
        val db = ctx.getDatabasePath(name)
        val wal = File(db.path + "-wal")
        when {
            db.length() == 0L -> if (File(dir(ctx), GOOD).exists() && asides(ctx, name).isEmpty()) {
                setAside(db); File(db.path + BROKEN + "0").createNewFile()   // file gone / cut 2 nothing ➡ a marker, so a failed fill runs again
            }
            damaged(db) -> setAside(db)
            logDamaged(wal) -> setAside(db, listOf("-wal", "-shm"))
            asides(ctx, name).isEmpty() -> copyGood(ctx, db)                 // else th copy is still needed
        }
    }

    // ── aftr th open: rows back ──

    private val ID = Regex("V?\\d+,\\d+[a-z]?")
    private val DAY = Regex("\\d{4}-\\d\\d-\\d\\d")

    private class Rows {
        val marks = HashMap<String, Mark>(); val reads = HashMap<String, Long>(); val days = LinkedHashMap<Pair<String, String>, Int>()
        fun mark(m: Mark) { if ((marks[m.verseId]?.updatedAt ?: Long.MIN_VALUE) < m.updatedAt) marks[m.verseId] = m }
    }

    /** row by row: 1 bad page costs its own rows, not all behind it · a damaged page can hand out nonsense ➡ only rows th look like ours */
    private fun read(f: File, into: Rows) {
        if (f.length() == 0L) return
        val d = runCatching { openToRead(f) }.getOrElse { Log.w(TAG, "${f.name}: nothing readable ($it)"); return }
        fun each(sql: String, table: String, row: (Cursor) -> Unit) {
            val last = runCatching { d.rawQuery("SELECT max(rowid) FROM $table", null).use { it.moveToFirst(); it.getLong(0) } }
                .getOrDefault(5_000L).coerceIn(0, 20_000)
            for (id in 1..last) runCatching {
                d.rawQuery("$sql FROM $table WHERE rowid = $id", null).use { if (it.moveToFirst()) row(it) }
            }
        }
        d.use {
            each("SELECT verseId, highlight, bookmark, note, updatedAt", "Mark") { c ->
                val id = c.getString(0)
                if (id != null && ID.matches(id)) into.mark(Mark(id, if (c.isNull(1)) null else c.getInt(1).takeIf { it in 0..20 }, c.getInt(2) == 1, c.getString(3), c.getLong(4)))
            }
            each("SELECT verseId, at", "ReadLog") { c -> c.getString(0)?.takeIf(ID::matches)?.let { into.reads.putIfAbsent(it, c.getLong(1)) } }
            each("SELECT date, planId, planDay", "DayLog") { c ->
                val day = c.getString(0); val plan = c.getString(1)
                if (day != null && plan != null && DAY.matches(day)) into.days.putIfAbsent(day to plan, c.getInt(2))
            }
        }
    }

    private fun count(db: SupportSQLiteDatabase, sql: String) = db.query(sql).use { it.moveToFirst(); it.getInt(0) }

    /** all i 1 go: a kill / full disk half way ➡ nothing in, th files stay "broken-" ➡ th nxt start tries again */
    private fun fill(ctx: Context, name: String, db: SupportSQLiteDatabase) {
        val todo = asides(ctx, name)
        if (todo.isEmpty()) return
        val mains = todo.filter { f -> PARTS.drop(1).none { f.name.endsWith(it) } }
        val rows = Rows()
        mains.forEach { read(it, rows) }
        read(File(dir(ctx), GOOD), rows)
        var back = 0
        db.beginTransaction()
        try {
            rows.marks.values.forEach { m ->
                val args = arrayOf<Any?>(m.verseId, m.highlight, if (m.bookmark) 1 else 0, m.note, m.updatedAt, m.verseId, m.updatedAt)
                db.compileStatement("INSERT OR REPLACE INTO Mark (verseId, highlight, bookmark, note, updatedAt) SELECT ?, ?, ?, ?, ? " +
                    "WHERE NOT EXISTS (SELECT 1 FROM Mark WHERE verseId = ? AND updatedAt >= ?)").use { s ->
                    args.forEachIndexed { i, a -> when (a) { null -> s.bindNull(i + 1); is String -> s.bindString(i + 1, a); else -> s.bindLong(i + 1, (a as Number).toLong()) } }
                    back += s.executeUpdateDelete()
                }
            }
            rows.reads.forEach { (id, at) -> db.compileStatement("INSERT OR IGNORE INTO ReadLog (verseId, at) VALUES (?, ?)")
                .use { it.bindString(1, id); it.bindLong(2, at); back += it.executeUpdateDelete() } }
            rows.days.forEach { (k, n) -> db.compileStatement("INSERT OR IGNORE INTO DayLog (date, planId, planDay) VALUES (?, ?, ?)")
                .use { it.bindString(1, k.first); it.bindString(2, k.second); it.bindLong(3, n.toLong()); back += it.executeUpdateDelete() } }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        val kept = mains.lastOrNull { it.length() > 0 }
        // only th write log was bad + nothing was missing ➡ nothing 2 tell
        if (mains.isNotEmpty() || back > 0) File(dir(ctx), REPORT).writeText(listOf(
            count(db, "SELECT count(*) FROM Mark WHERE highlight IS NOT NULL OR bookmark = 1 OR note IS NOT NULL"),
            count(db, "SELECT count(DISTINCT date) FROM DayLog"), kept?.name?.replace(BROKEN, KEPT).orEmpty()).joinToString("\n"))
        todo.forEach { f -> if (f.length() == 0L) f.delete() else f.renameTo(File(f.path.replace(BROKEN, KEPT))) }
        Log.w(TAG, "notes rescued: $back rows back")
    }

    // ── 4 th app ──

    /** not seen yet ➡ th popup */
    fun report(ctx: Context): Report? = runCatching {
        val l = File(dir(ctx), REPORT).takeIf { it.exists() }?.readLines() ?: return null
        Report(l[0].toInt(), l[1].toInt(), l.getOrNull(2)?.ifBlank { null })
    }.getOrNull()

    fun reportSeen(ctx: Context) { File(dir(ctx), REPORT).delete() }

    /** th damaged file + its write log as 1 zip i cache/share/ (= wh FileProvider may hand out) */
    fun zip(ctx: Context, r: Report): File? = r.file?.let { name ->
        val out = File(ctx.cacheDir, "share").apply { mkdirs() }.resolve("oh-my-marx-notes-damaged.zip")
        java.util.zip.ZipOutputStream(out.outputStream()).use { z ->
            PARTS.map { File(dir(ctx), name + it) }.filter { it.exists() }.forEach { f ->
                z.putNextEntry(java.util.zip.ZipEntry(f.name)); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
            }
        }
        out
    }

    /** Room's opener w th 2 steps around it */
    fun factory(ctx: Context) = SupportSQLiteOpenHelper.Factory { cfg ->
        val name = cfg.name!!
        val inner = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration(cfg.context, name, KeepBroken(ctx, name, cfg.callback), cfg.useNoBackupDirectory, cfg.allowDataLossOnRecovery))
        object : SupportSQLiteOpenHelper by inner {
            private var ready = false
            @Synchronized private fun <T> first(open: () -> T): T {
                if (!ready) {
                    runCatching { beforeOpen(ctx, name) }.onFailure { Log.w(TAG, "db check failed: $it") }
                    val db = inner.writableDatabase
                    runCatching { fill(ctx, name, db) }.onFailure { Log.w(TAG, "rescue failed, nxt start tries again: $it") }
                    ready = true; brokenNow.value = false          // found bad only by this very open ➡ alr swapped, no restart needed
                }
                return open()
            }
            override val writableDatabase get() = first { inner.writableDatabase }
            override val readableDatabase get() = first { inner.readableDatabase }
        }
    }

    /** a page found bad later on, by a query: Android's dflt deletes th file here */
    private class KeepBroken(val ctx: Context, val name: String, val room: SupportSQLiteOpenHelper.Callback) : SupportSQLiteOpenHelper.Callback(room.version) {
        override fun onConfigure(db: SupportSQLiteDatabase) = room.onConfigure(db)
        override fun onCreate(db: SupportSQLiteDatabase) = room.onCreate(db)
        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = room.onUpgrade(db, oldVersion, newVersion)
        override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = room.onDowngrade(db, oldVersion, newVersion)
        override fun onOpen(db: SupportSQLiteDatabase) = room.onOpen(db)
        override fun onCorruption(db: SupportSQLiteDatabase) {
            setAside(ctx.getDatabasePath(name))
            brokenNow.value = true
            room.onCorruption(db)          // closes it · its delete finds nothing any more
        }
    }
}
