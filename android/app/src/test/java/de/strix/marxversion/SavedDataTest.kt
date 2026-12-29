package de.strix.marxversion

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import de.strix.marxversion.data.DayLog
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.Mark
import de.strix.marxversion.data.MarxDb
import de.strix.marxversion.data.Matrix
import de.strix.marxversion.data.Prefs
import de.strix.marxversion.data.ReadLog
import de.strix.marxversion.data.SavedData
import de.strix.marxversion.data.store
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** 💾 D-128: save ➡ uninstall ➡ bring back · th real tables + th real settings store */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class SavedDataTest {
    private val ctx: Context get() = RuntimeEnvironment.getApplication()
    private lateinit var db: MarxDb
    private lateinit var prefs: Prefs

    private fun newDb() = Room.inMemoryDatabaseBuilder(ctx, MarxDb::class.java).allowMainThreadQueries().build()

    @Before fun open() = runBlocking { db = newDb(); prefs = Prefs(ctx); ctx.store.edit { it.clear() }; Unit }
    @After fun close() = runBlocking { db.close(); ctx.store.edit { it.clear() }; Unit }

    private suspend fun fill() {
        db.marks().put(Mark("1,1", 2, true, "Ware ☭ „ä“ \"q\"\nzwei", 1000)); db.marks().put(Mark("13,5", null, true, null, 2000))
        db.logs().readAll(listOf(ReadLog("1,1", 5), ReadLog("1,2", 6)))
        db.logs().day(DayLog("2026-12-01", "kapital", 1)); db.logs().day(DayLog("2026-12-02", "kapital", 2))
        prefs.setLang(Lang.FR); prefs.setNotif(true, 7, 5); prefs.startPlan("kapital", "2026-12-01", 1); prefs.setReadScale(1.25f)
        prefs.flag("night"); prefs.shared(); prefs.addReadSecs(90); prefs.openPlans(listOf("krise"))
        prefs.saveMx(Matrix.Session("@rosa:example.org", "geheimtoken"), "geheimpasswort", "Rosa")
    }
    private suspend fun file() = SavedData.write(SavedData.collect(db, prefs, "tst 1", 42))
    private suspend fun uninstall() { db.close(); db = newDb(); ctx.store.edit { it.clear() } }

    @Test fun everythingIsBackAfterAnUninstall() = runBlocking {
        fill()
        val marks = db.marks().every(); val read = db.logs().everyRead(); val days = db.logs().everyDay(); val set = prefs.settings.first(); val orden = prefs.orden.first()
        val f = file()
        uninstall()
        assertEquals(SavedData.Back(2, 2), SavedData.bringBack(ctx, db, prefs, SavedData.read(f)!!))
        assertEquals(marks, db.marks().every()); assertEquals(read, db.logs().everyRead()); assertEquals(days.toSet(), db.logs().everyDay().toSet())
        assertEquals(set, prefs.settings.first()); assertEquals(orden, prefs.orden.first()); assertEquals("Rosa", prefs.mxName.first())
        SavedData.bringBack(ctx, db, prefs, SavedData.read(f)!!)                      // 2nd ti changes nothing
        assertEquals(marks, db.marks().every()); assertEquals(orden, prefs.orden.first())
    }

    @Test fun noLoginInTheFile() = runBlocking {
        fill()
        val t = file().decodeToString()
        for (secret in listOf("geheimtoken", "geheimpasswort", "@rosa")) assertFalse(secret, secret in t)
    }

    /** a note written b4 th file is brought back stays, + th file's comes 2 it */
    @Test fun nothingHereIsLost() = runBlocking {
        fill(); val f = file(); uninstall()
        db.marks().put(Mark("1,1", null, false, "neu", 9000)); db.logs().day(DayLog("2026-12-29", "kapital", 1))
        SavedData.bringBack(ctx, db, prefs, SavedData.read(f)!!)
        val m = db.marks().get("1,1")!!
        assertTrue(m.note!!, "neu" in m.note!! && "Ware" in m.note!!); assertEquals(3, db.logs().everyDay().size)
    }

    @Test fun aWrongFileChangesNothing() {
        for (g in listOf("", "hallo", "[]", "{}", """{"kind":"cali"}""", """{"kind":"oh-my-marx-data","marks":7}""", "\u0000\u0001"))
            assertNull(g, SavedData.read(g.toByteArray()))
        val d = SavedData.read("""{"kind":"oh-my-marx-data","marks":[{"id":"../x"},{"id":"1,1","note":"a"}],"days":[{"date":"x","plan":"p","day":1}],"new":1}""".toByteArray())
        assertNotNull(d); assertEquals(listOf("1,1"), d!!.marks.map { it.id }); assertEquals(0, d.days.size)
    }

    /** a value o th wrong type, stored, crashes evy start (DataStore casts) · a login smuggled i must not land either */
    @Test fun brokenSettingsAreSkipped() = runBlocking {
        prefs.bringBack(mapOf("notif_hour" to "s:abc", "notif_minute" to "i:99", "lang" to "i:3", "read_scale" to "f:NaN", "plans_open" to "S:kaputt",
            "sounds" to "b:maybe", "book_speed" to "", "plan_start" to "s:gestern", "active_plan" to "s:kapital", "mx_pw" to "s:x", "zzz" to "b:true"))
        val s = prefs.settings.first()
        assertEquals(8, s.notifHour); assertEquals(59, s.notifMinute); assertEquals(1f, s.readScale); assertFalse(s.sounds)
        assertNull(s.planStart); assertNull(s.activePlan); assertNull(prefs.mxPw()); prefs.keep(); prefs.orden.first(); Unit
    }

    /** an older file: verse ids renamed since then follow */
    @Test fun oldIdsFollowTheRename() = runBlocking {
        val (from, to) = de.strix.marxversion.data.IdMoves.load(ctx).entries.first()
        SavedData.bringBack(ctx, db, prefs, SavedData(idMoves = 0, marks = listOf(SavedData.M(from, note = "alt")), read = listOf(SavedData.R(from, 1))))
        assertEquals("alt", db.marks().get(to)?.note); assertNull(db.marks().get(from)); assertEquals(listOf(to), db.logs().everyRead().map { it.verseId })
    }

    /** a new setting ➡ decide: i th file o not (else it's lost wo a word at a re-install) */
    @Test fun everyStoredKeyIsDecided() {
        val src = File("src/main/java/de/strix/marxversion/data/Prefs.kt").readText().substringBefore("// ── 💾 SavedData")
        val keys = Regex("""PreferencesKey\("([a-z_]+)"""").findAll(src).map { it.groupValues[1] }.toSet()
        assertTrue("found $keys", keys.size > 25)
        assertEquals(emptySet<String>(), keys - Prefs.KEEP.keys - Prefs.SKIP)
        assertEquals(emptySet<String>(), Prefs.KEEP.keys intersect Prefs.SKIP)
    }
}
