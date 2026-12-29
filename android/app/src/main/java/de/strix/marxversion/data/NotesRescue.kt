package de.strix.marxversion.data

import appkit.rescue.DbRescue
import appkit.rescue.Row
import appkit.rescue.Table

private val ID = Regex("V?\\d+,\\d+[a-z]?")
private val DAY = Regex("\\d{4}-\\d\\d-\\d\\d")
private fun Row.like(col: String, r: Regex) = (this[col] as? String)?.let(r::matches) == true

/**
 * 💾 a broken `marx.db` nvr costs a reader their notes (D-124) · th rescue itself = th kit's (`appkit/core/rescue`, D-126), here = our 3 tables
 * counts ➡ popup ([de.strix.marxversion.ui.RescueDialog]): notes + marks · reading days
 */
val NotesRescue = DbRescue("marx.db", listOf(
    // th app nvr drops a Mark (an emptied note = a row wo txt) · IdMoves renames them ➡ it calls forgetCopy
    Table("Mark", key = listOf("verseId"), neverDeleted = true,
        clean = { r, _ -> if (!r.like("verseId", ID)) null else r + ("highlight" to (r["highlight"] as? Long)?.takeIf { it in 0..20 }) },
        both = { db, old -> keepBoth(old.mark(), db.mark()).row() }),
    Table("ReadLog", key = listOf("verseId"), clean = { r, _ -> r.takeIf { it.like("verseId", ID) } }),
    Table("DayLog", key = listOf("date", "planId"), clean = { r, _ -> r.takeIf { it.like("date", DAY) } }),
), counts = listOf(
    "SELECT count(*) FROM Mark WHERE highlight IS NOT NULL OR bookmark = 1 OR note IS NOT NULL",
    "SELECT count(DISTINCT date) FROM DayLog"), tag = "omm")

/** nobody can tell which is newer ➡ note under note · 1 holds th oth (it only grew) ➡ th longer 1 */
internal fun keepBoth(old: Mark, now: Mark): Mark = when {
    old.note != null && now.note.orEmpty().contains(old.note) -> IdMoves.merge(old.copy(note = null), now)
    now.note != null && old.note.orEmpty().contains(now.note) -> IdMoves.merge(old, now.copy(note = null))
    else -> IdMoves.merge(old, now)
}
private fun Row.mark() = Mark(this["verseId"] as String, (this["highlight"] as Long?)?.toInt(), this["bookmark"] == 1L, this["note"] as String?, this["updatedAt"] as Long)
private fun Mark.row(): Row = mapOf("verseId" to verseId, "highlight" to highlight?.toLong(), "bookmark" to (if (bookmark) 1L else 0L), "note" to note, "updatedAt" to updatedAt)
