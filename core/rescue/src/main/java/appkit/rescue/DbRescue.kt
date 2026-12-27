package appkit.rescue

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 1 row as th file holds it: column ➡ null · Long · Double · String · ByteArray */
typealias Row = Map<String, Any?>

/**
 * wh th rescue must know abt 1 table · list parents b4 their children ([refs])
 * @param key columns th make 2 rows th same thing (≠ an auto number) · empty = none: rows r told apart by [id] / all their columns
 * @param id th auto-number column · th same number can be anoth row aftr a fresh start ➡ such a row gets a new number, [refs] follow
 * @param refs column ➡ th table whose [id] it holds
 * @param neverDeleted th app nvr deletes rows here ➡ a row missing = lost, also i a file th looks healthy · false: no alarm 4 a missing row, but
 *   once sth IS damaged a row deleted since th last start can come back (nobody can tell deleted fr lost ➡ 1 too many beats 1 gone)
 * @param fromCopy false = a state th goes stale ("training i flight"): only read out o th damaged file, nvr out o th copy o th last start
 * @param clean a damaged page can hand out nonsense, an older file older columns ➡ row + its file's schema version ➡ repaired row · null = not ours
 *   (a column th file didn't hv yet = th table's own default, else 0 / "" · do it here if that's wrong)
 * @param both a row stands i th db + an older / newer 1 i th rescued file, nobody can tell which is newer ➡ wh stays (dflt: th db's)
 */
class Table(
    val name: String,
    val key: List<String> = emptyList(),
    val id: String? = null,
    val refs: Map<String, String> = emptyMap(),
    val neverDeleted: Boolean = false,
    val fromCopy: Boolean = true,
    val clean: (row: Row, version: Int) -> Row? = { r, _ -> r },
    val both: (db: Row, rescued: Row) -> Row = { db, _ -> db },
) {
    init { require(key.isNotEmpty() || id != null) { "$name: needs a key o an id" } }
}

/**
 * 💾 a damaged database = Android deletes it + puts an empty one there, wo a word. Now, b4 th 1st query o evy process:
 *   file ok      ➡ a copy is made = th data as o this start
 *   file broken  ➡ it's set aside (nvr deleted) ➡ fresh file ➡ filled w evy row th's still readable, then w wh only th copy hs
 *                ➡ [pending] = th popup th app owes its user
 * breaks while th app runs ➡ set aside 2 + [brokenNow] ➡ popup "restart" ([restart]) ➡ th nxt start does th above
 * runs on th thread th opens th db (Room's own, nvr main) · 1 instance per db file · plug it in ➡ ../../README.md i this module
 * @param db file name, as given 2 Room · any oth name thru [factory] = left alone (tsts, in-memory)
 * @param tables parents 1st · a table not listed = not brought back
 * @param counts 1 `SELECT count(*) …` per number th popup shows ➡ [Report.counts], same order
 */
class DbRescue(val db: String, val tables: List<Table>, private val counts: List<String>, private val tag: String = "rescue") {
    /** 🔒 names on users' phones ➡ nvr change */
    val copyName = db.removeSuffix(".db") + "_good.db"
    private val reportName = db.removeSuffix(".db") + "_rescue.txt"

    init {
        val seen = mutableSetOf<String>()
        tables.forEach { t ->
            t.refs.values.forEach { p -> require(p in seen && tables.first { it.name == p }.id != null) { "${t.name}: list $p (w its id) b4 it" } }
            seen += t.name
        }
    }

    /** wh came back: 1 number per [counts], as th db stands now · file = th damaged one, null = it was simply gone · lost = rows read, but
     *  th db cdn't take them (their parent is gone · their key was used again aftr th break) */
    data class Report(val counts: List<Int>, val file: String?, val lost: Int = 0)

    /** not seen yet ➡ th app shows its popup, then [seen] · set once th db is open */
    val pending = MutableStateFlow<Report?>(null)
    /** th db broke under th running app ➡ its connection is dead til a [restart] */
    val brokenNow = MutableStateFlow(false)

    private fun dir(ctx: Context): File = ctx.getDatabasePath(db).parentFile!!
    private fun copy(ctx: Context) = File(dir(ctx), copyName)
    private fun asides(ctx: Context): List<File> = dir(ctx).listFiles { f -> f.name.startsWith(db + BROKEN) }.orEmpty().sortedBy { it.name }

    // ── b4 th open ──

    /** rows gone fr a file th looks healthy · 🚫 "older" = no proof: a stamp = phone clock, it can go back */
    private fun poorerThanCopy(now: File, copy: File): Boolean = copy.exists() && tables.any { t -> t.neverDeleted && runCatching {
        val cols = t.key.ifEmpty { listOf(t.id!!) }.joinToString { "`$it`" }
        fun keys(f: File) = openToRead(f).use { d -> d.rawQuery("SELECT $cols FROM `${t.name}`", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.row().values.toList()) } } }
        (keys(copy) - keys(now)).isNotEmpty()
    }.getOrDefault(false) }

    /** a rescue is still due (th last fill failed) ➡ anything th [forgetCopy]s o rewrites keys waits */
    fun due(ctx: Context) = asides(ctx).isNotEmpty()
    /** th app itself drops / renames rows o a [Table.neverDeleted] table ➡ open th db 1st (th open makes th copy), then call this, then do it */
    fun forgetCopy(ctx: Context) { copy(ctx).delete() }

    /** rename = no space needed, works while it's open (th open handle follows th file) */
    private fun setAside(f: File, parts: List<String> = PARTS) {
        val to = File(f.path + BROKEN + System.currentTimeMillis())
        parts.forEach { p -> File(f.path + p).takeIf { it.exists() }?.renameTo(File(to.path + p)) }
        Log.w(tag, "${f.name} damaged ➡ ${to.name}")
    }

    /** main file + write log ➡ 1 file, put i place i 1 step (a kill half way leaves th old copy) */
    private fun makeCopy(ctx: Context, f: File) = runCatching {
        val tmp = File(dir(ctx), "$copyName.tmp")
        PARTS.forEach { File(tmp.path + it).delete() }
        f.copyTo(tmp)
        File(f.path + "-wal").takeIf { it.exists() }?.copyTo(File(tmp.path + "-wal"))
        SQLiteDatabase.openDatabase(tmp.path, null, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS, handsOff).use { d ->
            d.rawQuery("PRAGMA journal_mode=DELETE", null).use { it.moveToFirst() }
        }
        check(!damaged(tmp)) { "copy is damaged" }
        check(tmp.renameTo(copy(ctx))) { "rename" }
    }.onFailure { Log.w(tag, "no copy: $it"); PARTS.forEach { p -> File(dir(ctx), "$copyName.tmp$p").delete() } }

    private fun beforeOpen(ctx: Context) {
        val f = ctx.getDatabasePath(db)
        val wal = File(f.path + "-wal")
        // nothing 2 set aside, but a fill is due (+ runs again if it fails)
        fun marker(kind: String) { File(f.path + BROKEN + kind).createNewFile() }
        // killed when setAside hd mvd th file but not its log yet ➡ SQLite wd delete th log nxt 2 a new file
        if (!f.exists()) asides(ctx).lastOrNull { isMain(it) && it.length() > 0 }?.let { m ->
            PARTS.drop(1).forEach { p -> if (!File(m.path + p).exists()) File(f.path + p).renameTo(File(m.path + p)) } }
        val log = logState(wal)
        when {
            f.length() == 0L -> if (copy(ctx).exists() && asides(ctx).isEmpty()) { setAside(f); marker(GONE) }     // file gone / cut 2 nothing
            damaged(f) -> setAside(f)
            log == LogState.HEAD -> { setAside(f, listOf("-wal", "-shm")); marker(LOG) }
            // th good front part o th log stays i use ➡ a copy goes aside · no space 4 it ➡ th marker alone still fills + tells
            log == LogState.MIDDLE -> {
                if (asides(ctx).none { it.name.endsWith("-wal") }) runCatching { wal.copyTo(File(f.path + BROKEN + System.currentTimeMillis() + "-wal")) }
                marker(LOG)
            }
            asides(ctx).isNotEmpty() -> {}                                 // th copy is still needed
            File(f.path + "-journal").length() > 0 -> {}                   // fons wo a write log: killed mid-write, SQLite undoes it at th open ➡ copy nxt ti
            poorerThanCopy(f, copy(ctx)) -> marker(POORER)
            else -> makeCopy(ctx, f)
        }
    }

    // ── aftr th open: rows back ──

    /** 1 file 2 read rows fr · life = which run o th db its auto numbers belong 2 */
    private class Source(val file: File, val life: Int, val isCopy: Boolean)
    private class Column(val name: String, val type: String, val notNull: Boolean, val hasDefault: Boolean)

    /** all i 1 go: a kill / full disk half way ➡ nothing in, th files stay "broken-" ➡ th nxt start tries again */
    private fun fill(ctx: Context, d: SupportSQLiteDatabase) {
        val todo = asides(ctx)
        if (todo.isEmpty()) return
        val mains = todo.filter { isMain(it) && it.length() > 0 }
        fun marked(kind: String) = todo.any { it.name == db + BROKEN + kind }
        // latest file 1st, its row wins · wh is later = th order o th files, nvr a stamp (phone clock)
        // · > 1 damaged file = a fill failed b4 th nxt break ➡ each began empty = numbered its rows afresh = its own life · th copy goes w th oldest
        val oldest = maxOf(mains.size - 1, 0)
        val sources = mains.reversed().mapIndexed { i, f -> Source(f, i, false) } + listOf(copy(ctx)).filter { it.exists() }.map { Source(it, oldest, true) }
        // th db as it stands: began empty (rows i it = written aftr th break) · o still th old one, only its log broke
        val dbLife = if (mains.isEmpty() && !marked(GONE)) oldest else NEW
        // a row i both: th log broke = th db's may be th older 1 (an edit sat only i th log, th copy hs it) · began empty = both r real ➡ app decides
        val unsure = dbLife == NEW || marked(LOG)
        var back = 0; var lost = 0
        d.beginTransaction()
        try {
            midFill()
            val numbers = HashMap<Triple<Int, String, Any?>, Long>()      // (life, table, old number) ➡ its number i th db
            val replaced = HashSet<Triple<Int, String, Any?>>()           // rows a newer 1 stands 4 ➡ their children stay out
            for (t in tables) {
                val cols = columns(d, t.name)
                val mine = HashMap<Long, Int>()                            // rowids put i by this fill ➡ life o their file
                for (s in sources) if (t.fromCopy || !s.isCopy) each(s.file, t) row@{ raw, version ->
                    val old = t.clean(raw, version) ?: return@row
                    val number = t.id?.let { old[it] }
                    if (number != null && Triple(s.life, t.name, number) in numbers) return@row      // a later file hd it
                    val r = fit(old, cols).toMutableMap()
                    for ((c, parent) in t.refs) {
                        val p = r[c] ?: continue
                        if (Triple(s.life, parent, p) in replaced) return@row
                        r[c] = numbers[Triple(s.life, parent, p)] ?: when {
                            s.life == dbLife && has(d, parent, tables.first { it.name == parent }.id!!, p) -> p
                            cols.first { it.name == c }.notNull -> { lost++; return@row }            // its parent is gone
                            else -> null
                        }
                    }
                    val there = when {
                        number != null && s.life == dbLife -> find(d, t.name, mapOf(t.id to number)) ?: byKey(d, t, r)
                        else -> byKey(d, t, r) ?: if (t.key.isEmpty()) find(d, t.name, r - t.id!!)?.takeIf { it.first !in mine } else null
                    }
                    if (there != null) {
                        val (rowid, now) = there
                        if (number != null) {
                            val me = Triple(s.life, t.name, number)
                            // same key, but written anew (deleted + saved again = anoth number · o aftr a fresh start) ➡ that 1 counts, w its own
                            //   children · th old 1's wd stand under it 2 = all twice
                            val sameLife = (mine[rowid] ?: dbLife) == s.life
                            if (if (sameLife) now[t.id] != number else r - t.id != now - t.id) {
                                replaced += me
                                if (rowid !in mine && dbLife == NEW) lost++       // written aftr th break under th same key: 2 real rows, th db takes 1
                                return@row
                            }
                            numbers[me] = now[t.id] as Long
                        }
                        if (rowid in mine || !unsure) return@row
                        val x = (t.both(now, r) - setOfNotNull(t.id)).filter { (c, v) -> c in now && now[c] != v }
                        if (x.isNotEmpty() && put(d, "UPDATE `${t.name}` SET ${x.keys.joinToString { "`$it` = ?" }} WHERE rowid = $rowid", x.values) != null) back++
                        return@row
                    }
                    if (number != null && has(d, t.name, t.id, number)) r.remove(t.id)                // number taken by anoth row ➡ a new one
                    val rowid = put(d, "INSERT INTO `${t.name}` (${r.keys.joinToString { "`$it`" }}) VALUES (${r.keys.joinToString { "?" }})", r.values)
                    if (rowid == null) { lost++; return@row }
                    if (number != null) numbers[Triple(s.life, t.name, number)] = rowid
                    mine[rowid] = s.life; back++
                }
            }
            // damage = alw told, also when nothing came back: sth newer than th copy may be gone, only th user can know
            // b4 th commit: no space 4 this file ➡ nothing is i, th whole fill runs again (else rows i + files still "broken-" = in twice)
            val kept = todo.lastOrNull { it.length() > 0 }?.name?.let { n -> PARTS.drop(1).fold(n) { x, p -> x.removeSuffix(p) } }
            val now = counts.map { q -> d.query(q).use { it.moveToFirst(); it.getInt(0) } }
            File(dir(ctx), reportName).writeText((now + kept?.replace(BROKEN, KEPT).orEmpty() + lost).joinToString("\n"))
            d.setTransactionSuccessful()
        } finally { d.endTransaction() }
        // write log folded i + cut 2 0 ➡ its bad piece isn't found again at evy start (Android kills apps, nobody closes th db)
        runCatching { d.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() } }
        todo.forEach { f -> if (f.length() == 0L) f.delete() else f.renameTo(File(f.path.replace(BROKEN, KEPT))) }
        Log.w(tag, "rescued: $back rows back · $lost lost")
    }

    /** row by row where it must be: 1 bad page costs its own rows, not all behind it */
    private fun each(f: File, t: Table, row: (Row, Int) -> Unit) {
        val d = runCatching { openToRead(f) }.getOrElse { Log.w(tag, "${f.name}: nothing readable ($it)"); return }
        d.use {
            val version = runCatching { d.version }.getOrDefault(0)
            // "no such table" = an older file, not damage
            if (runCatching { d.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(t.name)).use { !it.moveToFirst() } }.getOrDefault(false)) return
            fun read(where: String): List<Pair<Long, Row>>? = runCatching {
                d.rawQuery("SELECT rowid AS $ROWID, * FROM `${t.name}` WHERE $where", null).use { c ->
                    buildList { while (c.moveToNext()) { val r = c.row(); add((r[ROWID] as Long) to (r - ROWID)) } } }
            }.getOrNull()
            var at = Long.MIN_VALUE; var dead = 0
            while (dead < DEAD) {
                val part = read("rowid > $at ORDER BY rowid LIMIT $STEP")
                if (part != null) {
                    if (part.isEmpty()) return
                    dead = 0; part.forEach { row(it.second, version) }; at = part.last().first
                } else {                                                   // a bad page somewhere i these ➡ 1 by 1
                    at = maxOf(at, 0)
                    var any = false
                    for (id in at + 1..at + STEP) read("rowid = $id")?.forEach { any = true; row(it.second, version) }
                    at += STEP; if (any) dead = 0 else dead++
                }
            }
        }
    }

    /** th row i th db's own columns: unknown ones out · a column th file didn't hv ➡ th table's default, else 0 / "" */
    private fun fit(r: Row, cols: List<Column>): Row = buildMap {
        for (c in cols) when {
            c.name in r -> put(c.name, r[c.name])
            c.notNull && !c.hasDefault -> put(c.name, if ("CHAR" in c.type || "TEXT" in c.type || "CLOB" in c.type) "" else 0L)
        }
    }

    private fun columns(d: SupportSQLiteDatabase, table: String): List<Column> = d.query("PRAGMA table_info(`$table`)").use { c ->
        buildList { while (c.moveToNext()) c.row().let { add(Column(it["name"] as String, (it["type"] as String).uppercase(), it["notnull"] == 1L, it["dflt_value"] != null)) } }
    }.also { check(it.isNotEmpty()) { "no table $table" } }

    private fun byKey(d: SupportSQLiteDatabase, t: Table, r: Row) = if (t.key.isEmpty()) null else find(d, t.name, t.key.associateWith { r[it] })
    /** rowid + row */
    private fun find(d: SupportSQLiteDatabase, table: String, what: Map<out String?, Any?>): Pair<Long, Row>? =
        d.query("SELECT rowid AS $ROWID, * FROM `$table` WHERE ${what.keys.joinToString(" AND ") { "`$it` IS ?" }} LIMIT 1", what.values.toTypedArray())
            .use { c -> if (!c.moveToFirst()) null else c.row().let { (it[ROWID] as Long) to (it - ROWID) } }
    private fun has(d: SupportSQLiteDatabase, table: String, col: String, v: Any) = find(d, table, mapOf(col to v)) != null

    /** ➡ rowid (insert) · null = th db says no (a rule o its own: unique, parent) · full disk = thrown ➡ all o nothing */
    private fun put(d: SupportSQLiteDatabase, sql: String, vals: Collection<Any?>): Long? = try {
        d.compileStatement(sql).use { s ->
            vals.forEachIndexed { i, v -> when (v) {
                null -> s.bindNull(i + 1); is String -> s.bindString(i + 1, v); is ByteArray -> s.bindBlob(i + 1, v)
                is Double -> s.bindDouble(i + 1, v); is Boolean -> s.bindLong(i + 1, if (v) 1 else 0); else -> s.bindLong(i + 1, (v as Number).toLong())
            } }
            if (sql.startsWith("INSERT")) s.executeInsert() else s.executeUpdateDelete().toLong()
        }
    } catch (e: SQLiteConstraintException) { Log.w(tag, "a row th db doesn't take: $e"); null }

    // ── 4 th app ──

    /** straight fr th disk ([pending] = th same, live) */
    fun report(ctx: Context): Report? = runCatching {
        val l = File(dir(ctx), reportName).takeIf { it.exists() }?.readLines() ?: return null
        Report(counts.indices.map { l[it].toInt() }, l.getOrNull(counts.size)?.ifBlank { null }, l.getOrNull(counts.size + 1)?.toIntOrNull() ?: 0)
    }.getOrNull()

    /** popup closed · file work ➡ off th main thread */
    fun seen(ctx: Context) { pending.value = null; File(dir(ctx), reportName).delete() }

    /** th damaged file + its write log as 1 zip (put `to` where th app's FileProvider may hand it out) */
    fun zip(ctx: Context, r: Report, to: File): File? = r.file?.let { name ->
        to.parentFile?.mkdirs()
        java.util.zip.ZipOutputStream(to.outputStream()).use { z ->
            PARTS.map { File(dir(ctx), name + it) }.filter { it.exists() }.forEach { f ->
                z.putNextEntry(java.util.zip.ZipEntry(f.name)); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
            }
        }
        to
    }

    /** th [brokenNow] popup's button */
    fun restart(ctx: Context) {
        val start = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.component ?: return
        ctx.startActivity(Intent.makeRestartActivityTask(start))
        Runtime.getRuntime().exit(0)
    }

    /** Room's opener w th 2 steps around it: `Room.databaseBuilder(…).openHelperFactory(rescue.factory(ctx))` */
    fun factory(ctx: Context) = SupportSQLiteOpenHelper.Factory { cfg ->
        if (cfg.name != db) return@Factory FrameworkSQLiteOpenHelperFactory().create(cfg)
        val inner = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration(cfg.context, db, KeepBroken(ctx, cfg.callback), cfg.useNoBackupDirectory, cfg.allowDataLossOnRecovery))
        object : SupportSQLiteOpenHelper by inner {
            private var ready = false
            @Synchronized private fun <T> first(open: () -> T): T {
                if (!ready) {
                    runCatching { beforeOpen(ctx) }.onFailure { Log.w(tag, "db check failed: $it") }
                    val d = inner.writableDatabase
                    runCatching { fill(ctx, d) }.onFailure { Log.w(tag, "rescue failed, nxt start tries again: $it") }
                    ready = true; brokenNow.value = false          // found bad only by this very open ➡ alr swapped, no restart needed
                    pending.value = report(ctx)
                }
                return open()
            }
            override val writableDatabase get() = first { inner.writableDatabase }
            override val readableDatabase get() = first { inner.readableDatabase }
        }
    }

    /** a page found bad later on, by a query: Android's dflt deletes th file here */
    private inner class KeepBroken(val ctx: Context, val app: SupportSQLiteOpenHelper.Callback) : SupportSQLiteOpenHelper.Callback(app.version) {
        override fun onConfigure(db: SupportSQLiteDatabase) = app.onConfigure(db)
        override fun onCreate(db: SupportSQLiteDatabase) = app.onCreate(db)
        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = app.onUpgrade(db, oldVersion, newVersion)
        override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = app.onDowngrade(db, oldVersion, newVersion)
        override fun onOpen(db: SupportSQLiteDatabase) = app.onOpen(db)
        override fun onCorruption(db: SupportSQLiteDatabase) {
            setAside(ctx.getDatabasePath(this@DbRescue.db))
            brokenNow.value = true
            app.onCorruption(db)          // closes it · its delete finds nothing any more
        }
    }

    /** 🧪 tsts only: stands 4 "disk full" halfway thru a fill */
    var midFill: () -> Unit = {}

    companion object {
        private const val BROKEN = ".broken-"        // set aside, rows not brought over yet
        private const val KEPT = ".kept-"            // brought over · stays 4 good
        // empty marker files behind BROKEN: th db was gone / its log broke / it lacks rows th copy hs
        private const val GONE = "00"; private const val LOG = "01"; private const val POORER = "0"
        private val PARTS = listOf("", "-wal", "-shm", "-journal")
        private const val ROWID = "_rescue_rowid"
        private const val STEP = 200; private const val DEAD = 50      // rows per read · 50 × 200 numbers i a row wo 1 readable row = end
        private const val NEW = -1

        private fun isMain(f: File) = PARTS.drop(1).none { f.name.endsWith(it) }
        private fun Cursor.row(): Row = buildMap { for (i in 0 until columnCount) put(getColumnName(i), when (getType(i)) {
            Cursor.FIELD_TYPE_NULL -> null; Cursor.FIELD_TYPE_INTEGER -> getLong(i); Cursor.FIELD_TYPE_FLOAT -> getDouble(i)
            Cursor.FIELD_TYPE_BLOB -> getBlob(i); else -> getString(i) }) }

        /** no handler: Android's own wd delete th file we r looking at */
        private val handsOff = DatabaseErrorHandler { }
        private fun openToRead(f: File): SQLiteDatabase =
            SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS, handsOff)

        /** only "damaged" counts · anything else (disk full · no access) = not our call, Room says wh it is */
        fun damaged(f: File): Boolean = try {
            openToRead(f).use { d -> d.rawQuery("PRAGMA quick_check(1)", null).use { !it.moveToFirst() || it.getString(0) != "ok" } }
        } catch (e: SQLiteDatabaseCorruptException) { true } catch (e: Exception) { Log.w("rescue", "db check: $e"); false }

        /** th write log = th newest rows, til Android folds it i. SQLite stops reading at its 1st bad piece, wo a word ➡ we walk it th same way
         *  (sums over header + frames, sqlite.org/fileformat2.html § 4) · HEAD = nothing o it is read · MIDDLE = saved pages behind th bad piece
         *  r lost · a cut / unfinished LAST write = normal (it was nvr done) = OK */
        fun logState(wal: File): LogState = runCatching {
            if (wal.length() < 32) return LogState.OK
            val b = ByteBuffer.wrap(wal.readBytes())
            val magic = b.getInt(0)
            if (magic and 1.inv() != 0x377f0682) return LogState.HEAD
            val words = b.duplicate().order(if (magic and 1 == 1) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN)
            var s0 = 0; var s1 = 0
            fun sum(from: Int, to: Int) { for (i in from until to step 8) { s0 += words.getInt(i) + s1; s1 += words.getInt(i + 4) + s0 } }
            sum(0, 24)
            if (s0 != b.getInt(24) || s1 != b.getInt(28)) return LogState.HEAD
            val frame = 24 + b.getInt(8).let { if (it == 1) 65536 else it }
            fun ours(at: Int) = b.getLong(at + 8) == b.getLong(16)          // salts · differ = a leftover o an older round
            var bad = false
            for (at in 32..b.capacity() - frame step frame) {
                if (bad) { if (ours(at) && b.getInt(at + 4) != 0) return LogState.MIDDLE; continue }      // a finished write behind th bad piece
                if (!ours(at)) { bad = true; continue }
                sum(at, at + 8); sum(at + 24, at + frame)
                if (s0 != b.getInt(at + 16) || s1 != b.getInt(at + 20)) bad = true
            }
            LogState.OK
        }.getOrDefault(LogState.OK)
    }

    enum class LogState { OK, HEAD, MIDDLE }
}
