package de.strix.marxversion

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.MarxDb
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * 🗄️ #727 (review_1225 tst gap "Db v1 migration"): th notes · marks · streak o evy reader sit i `marx.db`, schema v1,
 * shipped since v0.7.0 (same hash i v1.0.0 + v1.1.0) · Room refuses 2 open a file whose hash ≠ th code's
 * ("cannot verify the data integrity") o whose version hs no Migration ➡ app start = crash, th way out = wipe = notes gone
 *
 * ➡ this tst builds th file a shipped fon hs (SQL + hash frozen HERE, not read fr `schemas/1.json`: th build rewrites
 * that file wh an entity changes) ➡ opens it w today's `MarxDb.create` ➡ evy row still there
 * red = an @Entity changed ➡ bump `version`, add a Migration, extend this tst (v1 file ➡ new code keeps th rows)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)   // plain app: no MarxApp workers
class DbShippedSchemaTest {
    private val ctx = ApplicationProvider.getApplicationContext<Application>()
    private var db: MarxDb? = null
    @After fun close() { db?.close(); ctx.deleteDatabase("marx.db") }

    private val v1Hash = "b5a3609e05cbd9557fbff011f9cddcf1"
    private val v1 = listOf(
        "CREATE TABLE IF NOT EXISTS `Mark` (`verseId` TEXT NOT NULL, `highlight` INTEGER, `bookmark` INTEGER NOT NULL, `note` TEXT, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`verseId`))",
        "CREATE TABLE IF NOT EXISTS `ReadLog` (`verseId` TEXT NOT NULL, `at` INTEGER NOT NULL, PRIMARY KEY(`verseId`))",
        "CREATE TABLE IF NOT EXISTS `DayLog` (`date` TEXT NOT NULL, `planId` TEXT NOT NULL, `planDay` INTEGER NOT NULL, PRIMARY KEY(`date`, `planId`))",
        "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$v1Hash')",
    )

    /** th file as v0.7.0 … v1.1.0 left it on a fon, w 1 row per table */
    private fun shippedFile(): File {
        val f = ctx.getDatabasePath("marx.db").also { it.parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(f, null).use { s ->
            v1.forEach(s::execSQL)
            s.execSQL("INSERT INTO Mark VALUES ('1,1', 2, 1, 'Ware = Gebrauchswert + Wert', 1700000000000)")
            s.execSQL("INSERT INTO Mark VALUES ('13,5', NULL, 0, NULL, 1700000000001)")
            s.execSQL("INSERT INTO ReadLog VALUES ('1,1', 1700000000002)")
            s.execSQL("INSERT INTO DayLog VALUES ('2026-11-10', 'kapital', 3)")
            s.version = 1
        }
        return f
    }

    @Test fun aShippedFonsFileOpensAndKeepsEveryRow() = runBlocking {
        shippedFile()
        val d = MarxDb.create(ctx).also { db = it }
        val note = d.marks().get("1,1")   // 1st query = Room opens th file + checks th hash (throws here if it can't)
        assertEquals("Ware = Gebrauchswert + Wert", note?.note)
        assertEquals(2, note?.highlight); assertTrue(note!!.bookmark); assertEquals(1700000000000, note.updatedAt)
        assertEquals("a row w nulls reads back too", null, d.marks().get("13,5")?.note)
        assertEquals("streak row", listOf("2026-11-10" to 3), d.logs().days().first().map { it.date to it.planDay })
    }

    /** th frozen copy above = really wh th repo's exported schema says (else th tst above checks a schema nobody shipped) */
    @Test fun frozenCopyIsTheExportedV1() {
        val json = File("schemas/de.strix.marxversion.data.MarxDb/1.json").readText()
        assertTrue("1.json lost th v1 hash ➡ an @Entity changed wo a version bump (Room: 'cannot verify the data integrity' on evy fon)",
            "\"identityHash\": \"$v1Hash\"" in json)
        v1.take(3).forEach { sql ->
            val table = sql.substringAfter("EXISTS `").substringBefore('`')
            val exported = sql.replace("`$table` (", "`\${TABLE_NAME}` (").replace("\"", "\\\"")
            assertTrue("$table: th exported createSql moved", exported in json)
        }
    }

    /** th guard bites: a file w a foreign hash (= wh a changed entity looks like 2 an old fon) must NOT open quietly */
    @Test fun aFileWithAnotherHashIsRefused() {
        val f = shippedFile()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { it.execSQL("UPDATE room_master_table SET identity_hash = 'deadbeef' WHERE id = 42") }
        val d = MarxDb.create(ctx).also { db = it }
        val err = runCatching { runBlocking { d.marks().get("1,1") } }.exceptionOrNull()
        assertTrue("Room opened a file w th wrong hash: $err", err is IllegalStateException)
    }
}
