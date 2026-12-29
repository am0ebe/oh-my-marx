package de.strix.marxversion.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// DataStore = async key-value store (replaces SharedPreferences) · 1 file, survives app restarts

// corruptionHandler (QA @1223): a broken file threw on EVERY read = crash on evy start til "clear data" ➡ start fresh instead
internal val freshOnCorrupt = androidx.datastore.core.handlers.ReplaceFileCorruptionHandler { androidx.datastore.preferences.core.emptyPreferences() }
internal val Context.store by preferencesDataStore("settings",   // internal: ReaderGestureTest holds a write 2 prove UI ≠ waits 4 it
    corruptionHandler = freshOnCorrupt)

data class Settings(
    val lang: Lang = Lang.system(),   // never picked ➡ fon lang if we hv it, else EN (@1106: EN 1st, DE 2nd)
    val notifOn: Boolean = true,
    val notifHour: Int = 8,
    val notifMinute: Int = 55,          // Mo 8:55 = 5 min b4 th Arbeitstag starts
    val testMode: Boolean = false,      // 🧪 Testmodus: shows th app's own Hooked tricks + test buttons
    val devUnlock: Boolean = false,     // 🔓 DEV app only (qa_1116 Q6 a): 1 master switch ➡ evy progressive-disclosure gate open
    val sounds: Boolean = false,        // 🔊 D-035: rustle · thud · chime, dflt off (a surprise noise = an uninstall)
    val bookMobile: Boolean = false,    // 🎧 D-097 (🦠 #481): audiobook DL over mobile data w/o asking "sure?" (set fr th ask dialog, ⚙️ Mine flips it back)
    val bookSpeed: Float = 1f,          // ⏩ audiobook speed (UX r1 #490): bar btn 1× ➡ 1.25 ➡ 1.5 ➡ 2 ➡ 0.8 · remembered
    val devPreview: Boolean = false,    // 🎉 DEV app only (#438 · D-095): workbench + feast / time preview · off = looks like th normal app
    val popupSeen: String? = null,      // date th Losung popup was last shown ("2026-10-31")
    val activePlan: String? = null,
    val planStart: String? = null,      // "2026-10-28"
    val planVer: Int? = null,           // 🔢 cut o th active plan at start (Plan.ver · D-042) · null = started b4 versioning = v1
    val plansOpen: Set<String> = emptySet(),   // 🔒 plans opened by a one-off event (🎁 feast gift · lucky draw) ➡ stay open
    val readScale: Float = 1f,          // 🤏 pinch i th reader ➡ font size × this
    val readScroll: Boolean = false,    // 📜 reader mode: false = 📖 book pages · true = endless scroll (qa_1116 Q4/Q7, remembers last)
    // 📍 readPos = NOT here (review_1225): it changes on evy page turn ➡ a new Settings ➡ evy screen reading `settings`
    //   (21 spots, th root 1st) recomposed + th plan-unlock flow ran again, per page · own flow ➡ [Prefs.readPos]
    val community: Boolean = true,      // 👥 Mitlesen: anonymous daily-token counts + comments · always on since QA r5 (D-020, no ⚙️ toggle)
    val autoUpdate: Boolean = appkit.selfupdate.Update.AUTO_DEFAULT,   // 🆕 browser installs: install updates wo asking (Android 12+) · dflt OFF (D-083 @1126, was ON D-078) · set ON = stays ON
)

/** 👥 a Lesekreis = 1 Matrix room, found by its code */
data class Kreis(val room: String, val code: String, val name: String)

class Prefs(private val context: Context) {
    private object K {
        val lang = stringPreferencesKey("lang")
        val notifOn = booleanPreferencesKey("notif_on")
        val notifHour = intPreferencesKey("notif_hour")
        val notifMinute = intPreferencesKey("notif_minute")
        val testMode = booleanPreferencesKey("test_mode")
        val devUnlock = booleanPreferencesKey("dev_unlock")
        val devPreview = booleanPreferencesKey("dev_preview")
        val bookMobile = booleanPreferencesKey("book_mobile")
        val sounds = booleanPreferencesKey("sounds")
        val popupSeen = stringPreferencesKey("popup_seen")
        val activePlan = stringPreferencesKey("active_plan")
        val planStart = stringPreferencesKey("plan_start")
        val planVer = intPreferencesKey("plan_ver")
        val plansOpen = stringSetPreferencesKey("plans_open")
        val readScale = floatPreferencesKey("read_scale")
        val bookSpeed = floatPreferencesKey("book_speed")
        val readScroll = booleanPreferencesKey("read_scroll")
        val readPos = stringPreferencesKey("read_pos")
        val autoUpdate = booleanPreferencesKey("auto_update")
        val commDay = stringPreferencesKey("comm_day")      // th day th token belongs 2
        val commToken = stringPreferencesKey("comm_token")  // random, new evy day
    }

    /** 👥 today's random token (new day ➡ new token ➡ th server can't link days) */
    suspend fun commToken(day: String): String {
        var t = ""
        context.store.edit { p ->
            t = if (p[K.commDay] == day) p[K.commToken] ?: "" else ""
            if (t.isEmpty()) { t = java.util.UUID.randomUUID().toString().replace("-", ""); p[K.commDay] = day; p[K.commToken] = t }
        }
        return t
    }

    // 💬 Matrix account (made on 1st comment, data/Matrix.kt) · on this fon + its Google bup (allowBackup, D-081 keep)
    private object M {
        val user = stringPreferencesKey("mx_user"); val token = stringPreferencesKey("mx_token")
        val pw = stringPreferencesKey("mx_pw"); val name = stringPreferencesKey("mx_name")
    }
    val mxName: Flow<String?> = context.store.data.map { it[M.name] }
    /** my Matrix user id · null = no account (yet / deleted) */
    val mxUser: Flow<String?> = context.store.data.map { it[M.user] }
    suspend fun mxSession(): Matrix.Session? = context.store.data.first().let { p ->
        val u = p[M.user]; val t = p[M.token]
        if (u != null && t != null) Matrix.Session(u, t) else null
    }
    suspend fun saveMx(s: Matrix.Session, pw: String, name: String) = context.store.edit {
        it[M.user] = s.userId; it[M.token] = s.token; it[M.pw] = pw; it[M.name] = name
    }
    suspend fun setMxName(name: String) = context.store.edit { it[M.name] = name }
    /** th random account pw (only kept here) · MatrixLiveTest hands it 2 `bin/matrix_e2e.py --cleanup` (deactivate needs it) */
    suspend fun mxPw(): String? = context.store.data.first()[M.pw]
    /** account deleted ➡ forget it + my Kreise · th name stays (prefill 4 a new account) */
    /** server forgot me (homeserver replaced @1113 · wiped) ➡ drop th dead session, keep th name 4 a silent re-register (D-075) */
    suspend fun dropMxSession() = context.store.edit { it.remove(M.user); it.remove(M.token); it.remove(M.pw) }
    suspend fun forgetMx() =context.store.edit { it.remove(M.user); it.remove(M.token); it.remove(M.pw); it.remove(kreiseKey) }

    // 👥 my Kreise: "roomId|code|name" (room ids never contain '|')
    private val kreiseKey = stringSetPreferencesKey("kreise")
    val kreise: Flow<List<Kreis>> = context.store.data.map { p ->
        p[kreiseKey].orEmpty().mapNotNull { e -> e.split("|", limit = 3).takeIf { it.size == 3 }?.let { Kreis(it[0], it[1], it[2]) } }.sortedBy { it.name }
    }
    suspend fun addKreis(k: Kreis) = context.store.edit {
        it[kreiseKey] = it[kreiseKey].orEmpty().filterNot { e -> e.startsWith(k.room + "|") }.toSet() + "${k.room}|${k.code}|${k.name}"
        // seen = now (QA @1223): KreisWorker's 1st run on a room wo a mark = "no backlog flood" ➡ it swallowed th 1st msg
        //   a friend wrote i2 a fresh, still empty Kreis · founded / joined now ➡ evything aftr this counts as new
        if (it[seenKey(k.room)] == null) it[seenKey(k.room)] = System.currentTimeMillis()
    }
    // 🔔 KreisWorker bookkeeping: newest msg ts seen per room · day o th last "du fehlst noch" nudge
    private fun seenKey(room: String) = longPreferencesKey("kseen_" + room.hashCode())
    private val nudgeKey = stringPreferencesKey("kreis_nudge_day")
    suspend fun kreisSeen(room: String): Long? = context.store.data.first()[seenKey(room)]
    suspend fun setKreisSeen(room: String, ts: Long) = context.store.edit { p -> if ((p[seenKey(room)] ?: 0) < ts) p[seenKey(room)] = ts }
    suspend fun nudgeDay(): String? = context.store.data.first()[nudgeKey]
    suspend fun setNudgeDay(day: String) = context.store.edit { it[nudgeKey] = day }

    // 📜 #616 "What's new" aftr an update: stamp o th notes this install alr saw (ui/Changelog.kt notesStamp)
    private val notesKey = stringPreferencesKey("notes_seen")
    suspend fun notesSeen(): String? = context.store.data.first()[notesKey]
    suspend fun setNotesSeen(stamp: String) = context.store.edit { it[notesKey] = stamp }

    // 🔁 IdMoves: how many verse-id moves (assets id_moves.json, cumulative) this install alr applied
    private val movesKey = intPreferencesKey("id_moves_done")
    suspend fun idMovesDone(): Int = context.store.data.first()[movesKey] ?: 0
    suspend fun setIdMovesDone(n: Int) = context.store.edit { it[movesKey] = n }

    suspend fun dropKreis(room: String) = context.store.edit { it[kreiseKey] = it[kreiseKey].orEmpty().filterNot { e -> e.startsWith("$room|") }.toSet() }

    val settings: Flow<Settings> = context.store.data.map { p: Preferences ->
        Settings(
            lang = p[K.lang]?.let { runCatching { Lang.valueOf(it) }.getOrNull() } ?: Lang.system(),
            notifOn = p[K.notifOn] ?: true,
            notifHour = p[K.notifHour] ?: 8,
            notifMinute = p[K.notifMinute] ?: 55,
            testMode = p[K.testMode] ?: false,
            devUnlock = p[K.devUnlock] ?: false,
            devPreview = p[K.devPreview] ?: false,
            bookMobile = p[K.bookMobile] ?: false,
            sounds = p[K.sounds] ?: false,
            popupSeen = p[K.popupSeen],
            activePlan = p[K.activePlan],
            planStart = p[K.planStart],
            planVer = p[K.planVer],
            plansOpen = p[K.plansOpen] ?: emptySet(),
            readScale = p[K.readScale] ?: 1f,
            bookSpeed = de.strix.marxversion.playback.BookPlayer.known(p[K.bookSpeed] ?: 1f),   // 3× stored (#618 out) ➡ 1×
            readScroll = p[K.readScroll] ?: false,
            community = true,   // QA r5 (D-020): Mitlesen always on, toggle gone ➡ an old stored "off" no longer counts
            autoUpdate = appkit.selfupdate.Update.autoOn(p[K.autoUpdate]),   // D-083: key absent (nvr touched) ➡ kit dflt OFF · stored ON stays ON
        )
    }

    suspend fun setAutoUpdate(on: Boolean) = context.store.edit { it[K.autoUpdate] = on }
    /** 🧪 back 2 "nvr touched" (key absent ➡ kit dflt, D-083) · tsts only */
    @androidx.annotation.VisibleForTesting suspend fun clearAutoUpdate() = context.store.edit { it.remove(K.autoUpdate) }
    suspend fun setLang(l: Lang) = context.store.edit { it[K.lang] = l.name }
    suspend fun setTestMode(on: Boolean) = context.store.edit { it[K.testMode] = on }
    suspend fun setDevUnlock(on: Boolean) = context.store.edit { it[K.devUnlock] = on }
    suspend fun setBookMobile(on: Boolean) = context.store.edit { it[K.bookMobile] = on }
    suspend fun setDevPreview(on: Boolean) =context.store.edit { it[K.devPreview] = on }
    suspend fun setSounds(on: Boolean) = context.store.edit { it[K.sounds] = on }
    suspend fun setReadScale(s: Float) = context.store.edit { it[K.readScale] = s }
    suspend fun setBookSpeed(s: Float) = context.store.edit { it[K.bookSpeed] = s }
    suspend fun setReadScroll(on: Boolean) = context.store.edit { it[K.readScroll] = on }
    suspend fun setReadPos(id: String) = context.store.edit { it[K.readPos] = id }
    /** 📍 qa_1120: last passage on screen i th reader (📖 page's 1st o 📜 top) ➡ "Continue reading" · same key as b4, own flow */
    val readPos: Flow<String?> = context.store.data.map { it[K.readPos] }.distinctUntilChanged()
    suspend fun popupSeen(date: String?) = context.store.edit { if (date == null) it.remove(K.popupSeen) else it[K.popupSeen] = date }
    suspend fun setNotif(on: Boolean, hour: Int, minute: Int) = context.store.edit {
        it[K.notifOn] = on; it[K.notifHour] = hour; it[K.notifMinute] = minute
    }
    suspend fun startPlan(id: String, date: String, ver: Int) = context.store.edit {
        it[K.activePlan] = id; it[K.planStart] = date; it[K.planVer] = ver
    }
    /** 🔒 ➡ 🔓 for good (feast gift · lucky draw) */
    suspend fun openPlans(ids: Collection<String>) = context.store.edit { it[K.plansOpen] = (it[K.plansOpen] ?: emptySet()) + ids }

    // 🎖️ Orden (logic/Orden.kt): th few things th DB doesn't alr know + which medals were alr announced
    private object O {
        val flags = stringSetPreferencesKey("orden_flags")   // "night" · "founder" · "invite" · "krise" · "sabbath"
        val shares = intPreferencesKey("orden_shares")
        val shown = stringSetPreferencesKey("orden_shown")   // announced (so "new medal!" pops once)
        val readSecs = longPreferencesKey("read_secs")       // ⏱️ D-059: active reading time i th 📖 book (page ≥ 10 s, ≤ 5 min per page)
    }
    data class OrdenState(val flags: Set<String>, val shares: Int, val shown: Set<String>?, val readSecs: Long = 0)
    val orden: Flow<OrdenState> = context.store.data.map { OrdenState(it[O.flags].orEmpty(), it[O.shares] ?: 0, it[O.shown], it[O.readSecs] ?: 0) }
    suspend fun addReadSecs(s: Long) = context.store.edit { it[O.readSecs] = (it[O.readSecs] ?: 0) + s }
    suspend fun flag(f: String) = context.store.edit { it[O.flags] = it[O.flags].orEmpty() + f }
    suspend fun shared() = context.store.edit { it[O.shares] = (it[O.shares] ?: 0) + 1 }
    suspend fun ordenShown(ids: Set<String>) = context.store.edit { it[O.shown] = it[O.shown].orEmpty() + ids }

    // ── 💾 SavedData (D-128) ──

    /** th [KEEP] settings th r stored ➡ name ➡ "i:8" (type + value) */
    suspend fun keep(): Map<String, String> = context.store.data.first().asMap().entries.filter { it.key.name in KEEP }.associate { (k, v) ->
        k.name to when (v) {
            is Boolean -> "b:$v"; is Int -> "i:$v"; is Long -> "l:$v"; is Float -> "f:$v"
            is Set<*> -> "S:" + kotlinx.serialization.json.JsonArray(v.map { kotlinx.serialization.json.JsonPrimitive(it.toString()) })
            else -> "s:$v"
        }
    }

    /** th file's settings win · sets + counters only grow · unknown name o broken value = skipped */
    suspend fun bringBack(m: Map<String, String>) = context.store.edit { p ->
        // type ≠ th key's own (a file changed by hand) ➡ skip: stored, it wd crash evy start (DataStore casts on read)
        for ((name, raw) in m) if (KEEP[name] == raw.firstOrNull()) runCatching {
            val v = raw.substring(2)
            when (raw.take(2)) {
                "b:" -> p[booleanPreferencesKey(name)] = v.toBooleanStrict()
                "i:" -> intPreferencesKey(name).let { k -> p[k] = if (name == O.shares.name) maxOf(p[k] ?: 0, v.toInt()) else v.toInt() }
                "l:" -> longPreferencesKey(name).let { k -> p[k] = maxOf(p[k] ?: 0, v.toLong()) }
                "f:" -> p[floatPreferencesKey(name)] = v.toFloat().also { require(it.isFinite()) }
                "S:" -> stringSetPreferencesKey(name).let { k -> p[k] = p[k].orEmpty() +
                    (kotlinx.serialization.json.Json.parseToJsonElement(v) as kotlinx.serialization.json.JsonArray).map { (it as kotlinx.serialization.json.JsonPrimitive).content } }
                "s:" -> p[stringPreferencesKey(name)] = v
            }
        }
        // numbers th app builds a clock / a font size fr ➡ out o range wd crash or hide th app
        p[K.notifHour]?.let { p[K.notifHour] = it.coerceIn(0, 23) }; p[K.notifMinute]?.let { p[K.notifMinute] = it.coerceIn(0, 59) }
        p[K.readScale]?.let { p[K.readScale] = it.coerceIn(0.5f, 3f) }
        p[K.planStart]?.let { d -> if (runCatching { java.time.LocalDate.parse(d) }.isFailure) { p.remove(K.planStart); p.remove(K.activePlan); p.remove(K.planVer) } }
    }

    companion object {
        /** i th saved file · evy key th app stores is i 1 o th 2 lists (SavedDataTest reads this file's source) */
        val KEEP = mapOf("lang" to 's', "notif_on" to 'b', "notif_hour" to 'i', "notif_minute" to 'i', "book_mobile" to 'b', "sounds" to 'b',
            "active_plan" to 's', "plan_start" to 's', "plan_ver" to 'i', "plans_open" to 'S', "read_scale" to 'f', "book_speed" to 'f',
            "read_scroll" to 'b', "read_pos" to 's', "auto_update" to 'b', "orden_flags" to 'S', "orden_shares" to 'i', "orden_shown" to 'S',
            "read_secs" to 'l', "mx_name" to 's')
        /** nvr i it: chat login (a password) + circles, they hang on it · today's tokens + "seen" marks · tst switches · id_moves_done = this install's own */
        val SKIP = setOf("mx_user", "mx_token", "mx_pw", "kreise", "kseen_", "kreis_nudge_day", "comm_day", "comm_token", "popup_seen", "notes_seen",
            "id_moves_done", "test_mode", "dev_unlock", "dev_preview")
    }
}
