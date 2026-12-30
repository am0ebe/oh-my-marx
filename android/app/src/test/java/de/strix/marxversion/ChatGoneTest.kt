package de.strix.marxversion

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.test.core.app.ApplicationProvider
import de.strix.marxversion.data.ChatGone
import de.strix.marxversion.data.Prefs
import de.strix.marxversion.data.store
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 🧹 #831 an old install w a chat login ➡ login, circles, name, pictures gone · all else as it was (+ real update: bin/update_data.py CHAT) */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ChatGoneTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    @Before fun empty() = runBlocking { ctx.store.edit { it.clear() }; Unit }
    @After fun after() = empty()

    @Test fun onlyTheChatGoes() = runBlocking {
        val prefs = Prefs(ctx)
        prefs.startPlan("30tage", "2026-12-01", 2); prefs.flag("night"); prefs.setReadPos("8,9"); prefs.setReadScale(1.25f)
        val before = ctx.store.data.first().asMap()
        ctx.store.edit {
            for (k in listOf("mx_user", "mx_token", "mx_pw", "mx_name", "kreis_nudge_day")) it[stringPreferencesKey(k)] = "geheim"
            it[stringSetPreferencesKey("kreise")] = setOf("!r:x|ABC234|Küche"); it[longPreferencesKey("kseen_-123")] = 5L
        }
        val pic = File(ctx.cacheDir, "mx/a.jpg").apply { parentFile!!.mkdirs(); writeText("x") }
        ChatGone.clean(ctx)
        assertEquals(before, ctx.store.data.first().asMap())
        assertFalse(pic.exists())
        ChatGone.clean(ctx)                                   // evy app start: nothing left = nothing changes
        assertEquals(before, ctx.store.data.first().asMap())
    }

    /** th app itself knows no chat any more: no server address, no permission-like leftovers i th sources */
    @Test fun noChatCodeLeft() {
        val hits = File("src/main/java").walkTopDown().filter { it.extension == "kt" && it.name !in setOf("ChatGone.kt", "Changelog.kt") }
            .filter { f -> Regex("""_matrix|Stammtisch|Lesesaal|Lesekreis|reading circle|OMM_REG_TOKEN""").containsMatchIn(f.readText()) }.map { it.name }.toList()
        assertTrue("$hits", hits.isEmpty())
    }
}
