package de.strix.marxversion.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 💾 "Save my data" ➡ 1 file i Downloads ➡ re-install ➡ "Bring it back" (D-128) · th way out wh Android refuses an update (another key)
 *  i it: notes + marks · read passages · reading days · settings, plan, badges ([Prefs.KEEP])
 *  not i it: chat account + circles ([Prefs.SKIP]): th file is plain txt i a folder oth apps may read, a password nvr goes there
 */
@Serializable
class SavedData(
    val kind: String = "", val v: Int = 1, val app: String = "", val savedAt: Long = 0,
    /** th size o assets id_moves.json th app hd applied ➡ renames since then r done on th file's ids too */
    val idMoves: Int = 0,
    val marks: List<M> = emptyList(), val read: List<R> = emptyList(), val days: List<D> = emptyList(),
    val settings: Map<String, String> = emptyMap(),
) {
    @Serializable class M(val id: String, val color: Int? = null, val bookmark: Boolean = false, val note: String? = null, val at: Long = 0)
    @Serializable class R(val id: String, val at: Long = 0)
    @Serializable class D(val date: String, val plan: String, val day: Int)

    /** wh came back ➡ th line th reader sees */
    data class Back(val marks: Int, val days: Int)

    companion object {
        const val KIND = "oh-my-marx-data"
        const val MIME = "application/json"
        const val MAX = 20_000_000
        private val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        private val ID = Regex("V?\\d+,\\d+[a-z]?")
        private val DAY = Regex("\\d{4}-\\d\\d-\\d\\d")

        /** + th minute: a 2nd save th same day = its own name, not Android's silent " (1)" (th screen wd name th wrong file) */
        fun fileName(now: java.time.LocalDateTime = de.strix.marxversion.logic.Now.dateTime()) =
            "oh-my-marx-" + now.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", java.util.Locale.ROOT)) + ".json"

        suspend fun collect(db: MarxDb, prefs: Prefs, app: String, now: Long): SavedData = SavedData(KIND, app = app, savedAt = now, idMoves = prefs.idMovesDone(),
            marks = db.marks().every().map { M(it.verseId, it.highlight, it.bookmark, it.note, it.updatedAt) },
            read = db.logs().everyRead().map { R(it.verseId, it.at) }, days = db.logs().everyDay().map { D(it.date, it.planId, it.planDay) },
            settings = prefs.keep())

        /** nothing o one's own i here (yet) ➡ no "save" 2 offer */
        fun empty(d: SavedData) = d.marks.isEmpty() && d.days.isEmpty() && d.read.isEmpty()

        fun write(d: SavedData): ByteArray = JSON.encodeToString(serializer(), d).toByteArray()

        /** null = not our file · nonsense rows r dropped, not th file */
        fun read(b: ByteArray): SavedData? = runCatching { JSON.decodeFromString(serializer(), b.decodeToString()) }.getOrNull()
            ?.takeIf { it.kind == KIND }?.let { d ->
                SavedData(d.kind, d.v, d.app, d.savedAt, d.idMoves, d.marks.filter { ID.matches(it.id) }, d.read.filter { ID.matches(it.id) },
                    d.days.filter { DAY.matches(it.date) }, d.settings)
            }

        /** th file's rows on top o wh's here: nothing here is lost (2 notes on 1 passage ➡ note under note) · twice = same as once */
        suspend fun bringBack(ctx: Context, db: MarxDb, prefs: Prefs, d: SavedData): Back {
            val moves = IdMoves.load(ctx).let { all -> if (d.idMoves < all.size) all else emptyMap() }
            fun id(old: String) = moves[old] ?: old
            db.withTransaction {
                d.marks.forEach { m ->
                    val old = Mark(id(m.id), m.color?.takeIf { it in 0..20 }, m.bookmark, m.note, m.at)
                    val here = db.marks().get(old.verseId)
                    db.marks().put(if (here == null) old else keepBoth(old, here))
                }
                val have = db.logs().everyRead().associate { it.verseId to it.at }
                db.logs().readAll(d.read.map { ReadLog(id(it.id), it.at) }.filter { it.verseId !in have })
                val done = db.logs().everyDay().map { it.date to it.planId }.toSet()
                d.days.forEach { if ((it.date to it.plan) !in done) db.logs().day(DayLog(it.date, it.plan, it.day)) }
            }
            prefs.bringBack(d.settings)
            return Back(d.marks.count { it.color != null || it.bookmark || it.note != null }, d.days.map { it.date }.distinct().size)
        }
    }
}
