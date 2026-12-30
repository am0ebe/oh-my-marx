package de.strix.marxversion

import android.app.Application
import de.strix.marxversion.data.ContentRepo
import de.strix.marxversion.data.MarxDb
import de.strix.marxversion.data.Prefs
import de.strix.marxversion.notify.ensureChannel
import kotlinx.coroutines.launch

/** 💥 QA @1223: a bg write th fails (disk full: DataStore · Room · png) threw out o a bare `launch` = process dead mid page turn
 *  ➡ evy app-owned scope carries this: log + go on (that 1 write is lost, th app + th audiobook stay up) */
val bgGuard = kotlinx.coroutines.CoroutineExceptionHandler { _, e -> android.util.Log.w("omm", "bg task failed: $e") }

/**
 * Application = lives as long as th process · holds th 3 singletons evy screen needs.
 * (= poor man's dependency injection — no Hilt/Koin needed at this size)
 */
open class MarxApp : Application(), androidx.work.Configuration.Provider {  // open: test/ShotsTest's ShotsApp inits WorkManager 1st
    /** 💥 #732: 0 bytes free ➡ WorkManager can't open its own db + threw on its own thread = app dead at evy start (1.1.0 too) ➡ log + go on:
     *  no reminders til there's space, th book opens · needs its startup provider out o th manifest (else this is nvr asked) */
    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder()
            .setInitializationExceptionHandler { android.util.Log.w("omm", "WorkManager not usable: $it") }
            .build()

    val content by lazy { ContentRepo(this) }
    val db by lazy { MarxDb.create(this) }
    val prefs by lazy { Prefs(this) }
    /** 🔊 AI voice packs (D-085) · files/voice/<lang>/ */
    open val voice by lazy { de.strix.marxversion.data.VoicePacks(java.io.File(filesDir, "voice"), dev = BuildConfig.APPLICATION_ID.endsWith(".dev")) }
    /** 🎧 audiobook (D-097) · 1 per book lang (DE · EN #568) · files/book/<lang>/<kap>/ · opt-in DL per chapter */
    open val books by lazy { de.strix.marxversion.data.AudioBook.LANGS.associateWith { l ->
        de.strix.marxversion.data.AudioBook(java.io.File(filesDir, "book/$l"), dev = BuildConfig.APPLICATION_ID.endsWith(".dev"), lang = l) } }
    /** th book 4 a UI lang: DE ➡ de · EN ➡ en · oth ➡ de (their 🎧 = wish mail, this only feeds ⚙️ "delete") */
    fun book(lang: de.strix.marxversion.data.Lang) = books[lang.code.lowercase()] ?: books.getValue("de")
    /** fire-and-forget writes fr non-composable spots (shareCard counts 4 th 🎖️ Orden) */
    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO + bgGuard)

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
        scope.launch { de.strix.marxversion.data.ChatGone.clean(this@MarxApp) }   // 🧹 #831 wh th old chat left on th fon
        appkit.selfupdate.Update.init(de.strix.marxversion.notify.ommUpdate())   // 🆕 appkit updater config (b4 anything checks)
        appkit.selfupdate.Update.noteVersion(this)   // ✔️ th nxt version can say where it came fr (kit D-015)
        appkit.selfupdate.scheduleUpdate(this) // 🆕 ~daily "new version" check (no-op 4 store installs)
    }
}
