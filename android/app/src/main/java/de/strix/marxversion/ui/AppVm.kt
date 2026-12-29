package de.strix.marxversion.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import de.strix.marxversion.MarxApp
import de.strix.marxversion.data.Community
import de.strix.marxversion.data.Matrix
import de.strix.marxversion.data.Kreis
import de.strix.marxversion.BuildConfig
import de.strix.marxversion.data.DayLog
import de.strix.marxversion.data.Full
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.Mark
import de.strix.marxversion.data.ReadLog
import de.strix.marxversion.data.Settings
import de.strix.marxversion.logic.DayTime
import de.strix.marxversion.logic.Feast
import de.strix.marxversion.logic.dailyPool
import de.strix.marxversion.notify.refreshWidgets
import de.strix.marxversion.logic.today
import de.strix.marxversion.logic.verseOfDay
import de.strix.marxversion.notify.LosungWorker
import de.strix.marxversion.notify.schedule
import appkit.selfupdate.Update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import de.strix.marxversion.logic.Orden
import de.strix.marxversion.logic.Stats
import de.strix.marxversion.logic.bestStreak
import de.strix.marxversion.logic.streakInfo
import de.strix.marxversion.logic.UnlockStats
import de.strix.marxversion.logic.isOpen
import de.strix.marxversion.logic.eventOpens
import de.strix.marxversion.logic.plansDone
import de.strix.marxversion.logic.readingDays
import de.strix.marxversion.data.Plan
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 🎧 D-104 · when must th book player stop + th oth book load? = evy ti th BOOK lang changes (DE ⬄ EN), not th UI lang:
 * 1st emit = app start ➡ nothing · IT ➡ FR = both DE's book ➡ nothing · DE ➡ EN ➡ "en" · plain fn ➡ tst wo a UI (BookFlipTest)
 */
internal fun <L> bookFlips(langs: kotlinx.coroutines.flow.Flow<L>, bookLang: (L) -> String): kotlinx.coroutines.flow.Flow<String> =
    langs.map(bookLang).distinctUntilChanged().drop(1)

/**
 * ViewModel = survives screen rotation · holds UI state as StateFlows.
 * Screens *observe* (collectAsStateWithLifecycle) and *call* th funs below — never touch db/prefs directly.
 */
class AppVm(app: Application) : AndroidViewModel(app) {
    private val marx = app as MarxApp
    val content = marx.content
    /** viewModelScope + [de.strix.marxversion.bgGuard] · evy launch + stateIn below runs here: a failed write (disk full) = logged,
     *  not a dead process (💥 QA @1223: page turn = Room + DataStore write i a bare launch) */
    private val scope = kotlinx.coroutines.CoroutineScope(viewModelScope.coroutineContext + de.strix.marxversion.bgGuard)

    private val _loaded = MutableStateFlow(content.loaded)
    val loaded: StateFlow<Boolean> = _loaded

    /** false til DataStore delivered th real settings (dflt Settings() would flash th daily popup) */
    val prefsReady = MutableStateFlow(false)
    val settings: StateFlow<Settings> = marx.prefs.settings.onEach { prefsReady.value = true }
        .stateIn(scope, SharingStarted.Eagerly, Settings())
    val marks: StateFlow<List<Mark>> = marx.db.marks().all().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val readIds: StateFlow<Set<String>> = marx.db.logs().readIds().map { it.toSet() }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())
    val days: StateFlow<List<DayLog>> = marx.db.logs().days().stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** 🧪 test mode: "🎲 neuer Vers" bumps this ➡ verse-o-day re-rolls (in memory only, gone aft restart) */
    val reroll = MutableStateFlow(0)
    /** popup opened by tapping th Losung (or 🪝 test chip) · normal: once a day, see MainActivity */
    val forcePopup = MutableStateFlow(false)
    /** 🚀 shortcut asked 4 a card on Today: "oracle" | "krise" · TodayScreen shows it + clears */
    val popRequest = MutableStateFlow<String?>(null)
    /** 🃏 pulled / shaken-in cards, newest 1st (max 10) · sit i front o today's Losung i th Home carousel */
    val extraCards = MutableStateFlow<List<CardItem>>(emptyList())
    fun addCard(c: CardItem) { extraCards.value = (listOf(c) + extraCards.value).take(10) }
    /** ++ ➡ Home carousel jumps back 2 th 1st card (home btn, notif tap) */
    val homeJump = MutableStateFlow(0)
    // ── 👥 Mitlesen (alw on since QA r5, D-020: no ⚙️ switch · data/Community.kt) ──
    /** today's crowd: readers + Amen · null = off / offline */
    val crowd = MutableStateFlow<Community.Stats?>(null)
    /** MEW page ➡ "N× gelesen" (filled as pages r shown) */
    val pageReads = MutableStateFlow<Map<Int, Int>>(emptyMap())
    private val on get() = settings.value.community

    fun refreshCrowd() = scope.launch { if (on) Community.stats()?.let { crowd.value = it } }
    /** book page shown ➡ count me (once/day, server-side) ➡ fetch its total · batched: 1 call pair per rest, not per turn (#727) */
    private val seenPages = Community.PageSeen(scope, token = { marx.prefs.commToken(today()) },
        got = { counts, s -> if (on) { pageReads.value = pageReads.value + counts; crowd.value = s } })
    fun pageSeen(page: Int?) { if (on && page != null) seenPages.seen(page) }

    // ── 💬 comments per book page (Matrix, data/Matrix.kt) · needs Mitlesen ON + a token i th build ──
    val commentsAvailable get() = BuildConfig.OMM_REG_TOKEN.isNotBlank()
    val mxName: StateFlow<String?> = marx.prefs.mxName.stateIn(scope, SharingStarted.Eagerly, null)
    /** chapter ➡ its comments (oldest 1st) */
    val comments = MutableStateFlow<Map<String, List<Matrix.Comment>>>(emptyMap())
    /** chapter ➡ token 4 th nxt page back (null = all loaded) · night F5: sheet's "older" btn */
    val commentsOlder = MutableStateFlow<Map<String, String?>>(emptyMap())
    private val paged = mutableSetOf<String>()   // chapters th user paged back i ➡ a refresh keeps th deepest token
    private val rooms = mutableMapOf<String, String>()   // chapter ➡ room id · + [PUB] = th Stammtisch
    private val PUB = "_stammtisch"   // nvr a chapter key (those r "1" · "V1" · "25" …)

    /** newest page ➡ merged w older pages alr loaded · `gone` = just redacted */
    private suspend fun refreshComments(s: Matrix.Session, r: String, kap: String, gone: Set<String> = emptySet()) {
        val p = Matrix.commentPage(s, r)
        comments.value = comments.value + (kap to Matrix.mergeComments(comments.value[kap].orEmpty(), p.list, gone))
        // a failed load = empty page w/o a token ➡ must not rm th "older" btn (QA @1223) · a real empty room hs none 2 lose
        if (kap !in paged && (p.list.isNotEmpty() || kap !in commentsOlder.value)) commentsOlder.value = commentsOlder.value + (kap to p.older)
    }

    /** 📜 1 page further back (300 msgs) · prepended, dupes dropped */
    fun loadOlderComments(kap: String) = scope.launch {
        val from = commentsOlder.value[kap] ?: return@launch
        val s = session() ?: return@launch
        val r = room(s, kap) ?: return@launch
        val p = Matrix.commentPage(s, r, from)
        val have = comments.value[kap].orEmpty()
        val ids = have.mapTo(HashSet()) { it.id }
        paged += kap
        comments.value = comments.value + (kap to p.list.filter { it.id !in ids } + have)
        commentsOlder.value = commentsOlder.value + (kap to p.older)
    }

    /** existing account · o (name given) make one now */
    /** th rule (1 caller at a ti · dead token ➡ 1 new account, not N) lives i [Matrix.SessionGate] + its tst (MatrixTest) */
    private val gate = Matrix.SessionGate(
        stored = { marx.prefs.mxSession() },
        drop = { marx.prefs.dropMxSession(); rooms.clear() },
        storedName = { marx.prefs.mxName.first() },
        save = { s, pw, n -> marx.prefs.saveMx(s, pw, n) },
        regToken = BuildConfig.OMM_REG_TOKEN,
    )
    private suspend fun session(name: String? = null): Matrix.Session? = gate.get(name)
    private suspend fun room(s: Matrix.Session, kap: String) = rooms[kap] ?: Matrix.join(s, Matrix.alias(kap))?.also { rooms[kap] = it }

    fun loadComments(kap: String) = scope.launch {
        if (!on || !commentsAvailable) return@launch
        val s = session() ?: return@launch
        loadBlocked(s)
        val r = room(s, kap) ?: return@launch
        refreshComments(s, r, kap)
    }

    // ── 🙈 block (D-100 ❓6 · D-105): Matrix ignore list, synced 2 th account · hides i Stammtisch + Lesesaal, not i Kreise (friends by code) ──
    /** user ids I hid · filtered at th screens (server may still send them: continuwuity's /messages = unverified) */
    val blocked = MutableStateFlow<Set<String>>(emptySet())
    private var blockedLoaded = false
    /** once per app run · offline = stays unloaded ➡ [block] refuses (else a blind write wd wipe th synced list) */
    private suspend fun loadBlocked(s: Matrix.Session) {
        if (blockedLoaded) return
        Matrix.ignored(s)?.let { blocked.value = it; blockedLoaded = true }
    }
    /** hide all o [user]'s msgs 4 me ➡ done(ok) · no account = nothing 2 hide fr (a stranger's msg needs a read ➡ needs an account) */
    fun block(user: String, done: (Boolean) -> Unit) = scope.launch {
        val s = session() ?: return@launch done(false)
        loadBlocked(s)
        if (!blockedLoaded || user == s.userId) return@launch done(false)
        val want = blocked.value + user
        val ok = Matrix.setIgnored(s, want)
        if (ok) blocked.value = want
        done(ok)
    }
    /** ⚙️ "show again" = clear th whole list (1 btn, no per-person list 4 a handful o hides) */
    fun unblockAll(done: (Boolean) -> Unit) = scope.launch {
        val s = session() ?: return@launch done(false)
        val ok = Matrix.setIgnored(s, emptySet())
        if (ok) { blocked.value = emptySet(); blockedLoaded = true }
        done(ok)
    }

    /** post ➡ done(ok) · 1st post w a name ➡ makes th account */
    fun postComment(kap: String, page: Int?, text: String, name: String?, done: (Boolean) -> Unit) = scope.launch {
        val s = session(name)
        val r = s?.let { room(it, kap) }
        val ok = s != null && r != null && Matrix.send(s, r, text.trim(), page, mxName.value ?: name ?: "")
        if (ok) refreshComments(s, r, kap)
        done(ok)
    }

    fun deleteComment(kap: String, id: String) = scope.launch {
        val s = session() ?: return@launch
        val r = room(s, kap) ?: return@launch
        if (Matrix.redact(s, r, id)) refreshComments(s, r, kap, gone = setOf(id))
    }

    /** 🚩 D-088: report a stranger's comment ➡ server admins · done(ok) · fixed reason (no free txt = nothing new 2 moderate) */
    fun reportComment(kap: String, id: String, done: (Boolean) -> Unit) = scope.launch {
        val s = session()
        val r = s?.let { room(it, kap) }
        done(s != null && r != null && Matrix.report(s, r, id, "omm app: comment reported by a reader (chapter $kap)"))
    }

    /** 1 random comrade name per install = th prefill evywhere a name is asked (⚙️ · comments · Kreise)
     *  🐛 #761 emulator walk: was 1 per app RUN ➡ "you write as Paul 1968" was Walter 1848 aftr a restart */
    val suggestedName = getApplication<Application>().getSharedPreferences("name", android.content.Context.MODE_PRIVATE).let { sp ->
        sp.getString("suggested", null) ?: comradeName().also { sp.edit().putString("suggested", it).apply() } }

    fun rename(name: String) = scope.launch {
        val n = name.trim().takeIf { it.isNotEmpty() } ?: return@launch
        marx.prefs.setMxName(n); session()?.let { Matrix.setName(it, n) }
    }
    suspend fun myUserId() = marx.prefs.mxSession()?.userId
    val mxUser: StateFlow<String?> = marx.prefs.mxUser.stateIn(scope, SharingStarted.Eagerly, null)

    /** 🗑️ D-072: delete my Matrix account (comments + Kreise) ➡ done(ok) · local notes stay · no account = ok */
    fun deleteAccount(done: (Boolean) -> Unit) = scope.launch {
        val s = marx.prefs.mxSession() ?: return@launch done(true)
        val pw = marx.prefs.mxPw() ?: return@launch done(false)
        // server side = Matrix.deleteAccount (redact ➡ blank name ➡ deactivate, D-076) · false ➡ account + local session kept
        if (!Matrix.deleteAccount(s, pw)) return@launch done(false)
        marx.prefs.forgetMx()
        rooms.clear(); comments.value = emptyMap(); commentsOlder.value = emptyMap(); paged.clear(); kreisMembers.value = emptyMap(); kreisTimeline.value = emptyMap()
        pub.value = emptyList(); blocked.value = emptySet(); blockedLoaded = false
        done(true)
    }

    // ── 👥 Kreise (Matrix rooms joined by code, data/Matrix.kt) ──
    /** invite link opened ➡ th code waiting 4 "Beitreten" */
    val pendingKreis = MutableStateFlow<String?>(null)
    /** 🔗 #618 book link fr outside (ohmymarx://b/<id>) ➡ MainActivity opens th reader there */
    val pendingVerse = MutableStateFlow<String?>(null)
    /** ++ ➡ MainActivity switches 2 th Kreis tab */
    val openKreise = MutableStateFlow(0)
    /** opened a Kreis ➡ its newest msg counts as seen (KreisWorker won't notify it) */
    fun kreisSeen(room: String, ts: Long) = scope.launch { marx.prefs.setKreisSeen(room, ts) }
    val kreise: StateFlow<List<Kreis>> = marx.prefs.kreise.stateIn(scope, SharingStarted.Eagerly, emptyList())
    /** room ➡ members (user id ➡ name) */
    val kreisMembers = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    /** room ➡ chat + Amens, oldest 1st */
    val kreisTimeline = MutableStateFlow<Map<String, List<Matrix.Event>>>(emptyMap())

    /** found a Kreis ➡ done(code) · null = failed · new code if th random one is taken */
    fun createKreis(name: String, myName: String?, done: (String?) -> Unit) = scope.launch {
        val s = session(myName) ?: return@launch done(null)
        repeat(3) {
            val code = Matrix.newCode()
            Matrix.createKreis(s, name.trim(), code)?.let { room ->
                marx.prefs.addKreis(Kreis(room, code, name.trim())); marx.prefs.flag("founder"); loadKreis(room); return@launch done(code)
            }
        }
        done(null)
    }

    fun joinKreis(code: String, myName: String?, done: (Boolean) -> Unit) = scope.launch {
        val c = code.trim().uppercase().replace(" ", "")
        val s = session(myName) ?: return@launch done(false)
        val room = Matrix.join(s, Matrix.kreisAlias(c)) ?: return@launch done(false)
        marx.prefs.addKreis(Kreis(room, c, Matrix.roomName(s, room) ?: c))
        loadKreis(room); done(true)
    }

    fun leaveKreis(k: Kreis) = scope.launch {
        session()?.let { Matrix.leave(it, k.room) }
        marx.prefs.dropKreis(k.room)
    }

    fun loadKreis(room: String) = scope.launch {
        val s = session() ?: return@launch
        kreisMembers.value = kreisMembers.value + (room to Matrix.members(s, room))
        Matrix.timeline(s, room)?.let { kreisTimeline.value = kreisTimeline.value + (room to it) }   // null = net blip ➡ keep th old list
    }

    fun kreisSay(room: String, text: String, done: (Boolean) -> Unit) = scope.launch {
        val s = session() ?: return@launch done(false)
        val ok = Matrix.sendEvent(s, room, "m.room.message", org.json.JSONObject().put("msgtype", "m.text").put("body", text.trim())
            .put("de.ohmymarx.name", mxName.value ?: ""))
        if (ok) loadKreis(room)
        done(ok)
    }
    /** 🖼️ #618 photo ➡ Kreis: shrink + EXIF gone (data/ChatImage.kt) ➡ upload ➡ m.image · false = too big / not an image / offline */
    fun kreisImage(room: String, uri: android.net.Uri, done: (Boolean) -> Unit) = scope.launch {
        val s = session() ?: return@launch done(false)
        val cr = getApplication<Application>().contentResolver
        val out = withContext(Dispatchers.IO) {
            val len = runCatching { cr.openAssetFileDescriptor(uri, "r")?.use { it.length } }.getOrNull() ?: -1L
            de.strix.marxversion.data.ChatImage.shrink({ cr.openInputStream(uri) }, len)
        } ?: return@launch done(false)
        val mxc = Matrix.upload(s, out.jpeg, "image/jpeg", "image.jpg") ?: return@launch done(false)
        val ok = Matrix.sendEvent(s, room, "m.room.message", Matrix.imageContent(mxc, out.w, out.h, out.jpeg.size, mxName.value ?: ""))
        if (ok) loadKreis(room)
        done(ok)
    }
    /** 🖼️ a chat image's local file (cache/mx, downloaded once) · null = not yet / failed */
    suspend fun chatMedia(mxc: String): java.io.File? {
        val s = session() ?: return null
        return Matrix.media(s, mxc, java.io.File(getApplication<Application>().cacheDir, "mx"))
    }

    // ── 🍺 Stammtisch (D-100): 1 public room, any reader ⬄ any reader · no Amen, no notif (chat_public.md ❓7) ──
    /** chat msgs, oldest 1st · empty until loaded */
    val pub = MutableStateFlow<List<Matrix.Event>>(emptyList())
    /** true = join failed (room not made yet by ops · o offline) */
    val pubClosed = MutableStateFlow(false)
    private var pubLast = 0L
    /** join only when th usr opens th Stammtisch (nvr on th 👥 tab alone) · squat guard ➡ Matrix.joinPub */
    private suspend fun pubRoom(s: Matrix.Session): String? = rooms[PUB] ?: Matrix.joinPub(s)?.also { rooms[PUB] = it }

    /** no account yet = nothing 2 load (an account nvr appears on a mere read) ➡ th 1st send makes it */
    fun loadPub() = scope.launch {
        val s = session() ?: return@launch
        loadBlocked(s)
        val r = pubRoom(s)
        pubClosed.value = r == null
        if (r != null) Matrix.timeline(s, r)?.let { tl -> pub.value = tl.filter { it.type == "m.room.message" } }
    }

    /** send ➡ done(ok) · throttled (Matrix.PUB_GAP_MS) + cut 2 PUB_MAX · 1st send w a name ➡ makes th account */
    fun pubSay(text: String, myName: String?, done: (Boolean) -> Unit) = scope.launch {
        val now = System.currentTimeMillis()
        if (!Matrix.pubMayPost(now, pubLast)) return@launch done(false)
        val s = session(myName) ?: return@launch done(false)
        val r = pubRoom(s) ?: run { pubClosed.value = true; return@launch done(false) }
        pubLast = now
        val ok = Matrix.sendEvent(s, r, "m.room.message", org.json.JSONObject().put("msgtype", "m.text")
            .put("body", text.trim().take(Matrix.PUB_MAX)).put("de.ohmymarx.name", mxName.value ?: myName ?: ""))
        if (ok) Matrix.timeline(s, r)?.let { tl -> pub.value = tl.filter { it.type == "m.room.message" } }
        done(ok)
    }

    /** hold ur own msg = delete (redact) */
    fun pubDelete(id: String) = scope.launch {
        val s = session() ?: return@launch
        val r = pubRoom(s) ?: return@launch
        if (Matrix.redact(s, r, id)) pub.value = pub.value.filter { it.id != id }
    }

    /** 🚩 D-088 flow, same fixed reason style ➡ admin room / Draupnir's report proxy (chat_mod.md § 👤 2) */
    fun pubReport(id: String, done: (Boolean) -> Unit) = scope.launch {
        val s = session()
        val r = s?.let { pubRoom(it) }
        done(s != null && r != null && Matrix.report(s, r, id, "omm app: Stammtisch message reported by a reader"))
    }

    /** my Amen ➡ evy Kreis gets a ☭ (th others see "Rosa ✔️ heute") */
    private suspend fun amenToKreise() {
        val s = marx.prefs.mxSession() ?: return
        kreise.value.forEach { k ->
            Matrix.sendEvent(s, k.room, Matrix.AMEN, org.json.JSONObject().put("day", today()).put("de.ohmymarx.name", mxName.value ?: ""))
        }
    }

    /** 🪝 preview a feast / time o day (null = real calendar + clock) · only counts while [previewOn] (D-095) */
    val feastPreview = MutableStateFlow<Feast?>(null)
    val timePreview = MutableStateFlow<DayTime?>(null)

    /** 🆕 newer version on th download page (data/Update.kt) · checked once per app start (+ bg ~daily: notify/UpdateWorker.kt) */
    val update = MutableStateFlow<Update.Latest?>(null)
    /** 🆕 UpdateDialog open (Today banner o update notification tap) */
    val showUpdate = MutableStateFlow(false)
    fun openUpdate() {
        showUpdate.value = true
        refreshUpdate(force = true)
    }
    private var updateAsked = android.os.SystemClock.elapsedRealtime()   // app start asks by itself (init)
    /** 🐛 #747 / #761: asked only at app start ➡ an app left open (days i recents) showed + offered a build th was replaced since ➡ ask
     *  whenever it comes back on screen (≥ 30 s apart) + when th dialog opens · offline = keep wh we K */
    fun refreshUpdate(force: Boolean = false) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (!force && now - updateAsked < 30_000) return
        updateAsked = now
        scope.launch { update.value = Update.refresh(getApplication(), update.value) }
    }

    /** 💾 #775 th notes file was broken ➡ wh came back · null = nothing 2 tell */
    val rescued = de.strix.marxversion.data.NotesRescue.pending
    fun rescueSeen() { rescued.value = null; scope.launch(Dispatchers.IO) { de.strix.marxversion.data.NotesRescue.seen(getApplication()) } }

    /** 💾 D-128 saved ➡ th file's name i Downloads · null = no (older Android / no space) ➡ th screen asks Android's "save as" instead */
    fun saveData(done: (String?) -> Unit) = scope.launch {
        val name = de.strix.marxversion.data.SavedData.fileName()
        val ok = withContext(Dispatchers.IO) {
            runCatching { appkit.rescue.saveToDownloads(getApplication(), name, de.strix.marxversion.data.SavedData.MIME, dataBytes()) }.getOrNull() != null
        }
        done(if (ok) name else null)
    }
    private suspend fun dataBytes(): ByteArray = de.strix.marxversion.data.SavedData.run {
        write(collect(marx.db, marx.prefs, BuildConfig.APPLICATION_ID + " " + BuildConfig.VERSION_NAME, System.currentTimeMillis()))
    }
    /** Android's "save as" gave us a place */
    fun saveDataTo(uri: android.net.Uri, done: (Boolean) -> Unit) = scope.launch {
        done(withContext(Dispatchers.IO) { runCatching {
            val all = dataBytes()                        // 1st th data, then open (= empty) th file
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use { it.write(all) } ?: error("no stream") }.isSuccess })
    }
    /** picked file ➡ back i th app · null = not our file / unreadable, nothing changed */
    fun bringBack(uri: android.net.Uri, done: (de.strix.marxversion.data.SavedData.Back?) -> Unit) = scope.launch {
        val back = withContext(Dispatchers.IO) { runCatching {
            appkit.rescue.readCapped(getApplication(), uri, de.strix.marxversion.data.SavedData.MAX)?.let(de.strix.marxversion.data.SavedData::read)
                ?.let { de.strix.marxversion.data.SavedData.bringBack(getApplication(), marx.db, marx.prefs, it) }
        }.getOrNull() }
        if (back != null) marx.prefs.settings.first().let { s ->
            loadFull(s.lang); schedule(getApplication(), s.notifOn, s.notifHour, s.notifMinute); widgets()
        }
        done(back)
    }
    /** a fresh install w nothing o one's own yet ➡ Today offers "bring it back" (an updated app hs its data) */
    val fresh: StateFlow<Boolean> = combine(marks, days) { m, d -> m.isEmpty() && d.isEmpty() && !updatedInstall() }.stateIn(scope, SharingStarted.Eagerly, false)
    val freshSeen = MutableStateFlow(app.getSharedPreferences("saved_data", android.content.Context.MODE_PRIVATE).getBoolean("asked", false))
    fun freshAsked() { freshSeen.value = true
        getApplication<Application>().getSharedPreferences("saved_data", android.content.Context.MODE_PRIVATE).edit().putBoolean("asked", true).apply() }

    /** ✔️ "update worked: 1.2.4 ➡ 1.2.5" (DEV) · null = nothing 2 tell · "" = th old build kept no note */
    val arrivedFrom = MutableStateFlow(if (IS_DEV) runCatching { Update.arrivedFrom(app) }.getOrNull() else null)
    fun arrivedSeen() { arrivedFrom.value = null; Update.arrivedSeen(getApplication()) }

    /** 📜 #616 "What's new" aftr an update (DEV ➡ DEV too): th notes this build carries, once per new set o lines · MainActivity queues th popup */
    val whatsNew = MutableStateFlow<Release?>(null)
    fun whatsNewSeen() {
        val r = whatsNew.value ?: return
        whatsNew.value = null
        scope.launch { marx.prefs.setNotesSeen(notesStamp(r)) }
    }
    /** installed over an older build (≠ fresh install) */
    private fun updatedInstall(): Boolean = runCatching {
        val a = getApplication<Application>()
        a.packageManager.getPackageInfo(a.packageName, 0).let { it.lastUpdateTime > it.firstInstallTime }
    }.getOrDefault(false)
    private suspend fun checkWhatsNew() {
        val r = notesFor(de.strix.marxversion.BuildConfig.VERSION_NAME, IS_DEV) ?: return
        val stamp = notesStamp(r); val seen = marx.prefs.notesSeen()
        if (whatsNewShow(stamp, seen, updatedInstall())) whatsNew.value = r
        else if (seen != stamp) marx.prefs.setNotesSeen(stamp)   // fresh install: these lines r not "new" 2 u
    }

    /** 📖 whole book i th LLM langs, paired w its lang (MainActivity only passes it on if th lang matches) · Full null = DE/EN
     *  🐛 @1107 was: lang switch ➡ old book dropped ➡ EN shown while th new 2-5 MB parsed ➡ "switches 2 EN 1st"
     *  now setLang loads th new book 1st, then flips th lang ➡ 1 jump straight 2 th picked lang */
    private val _full = MutableStateFlow<Pair<Lang, Full?>?>(null)
    val full: StateFlow<Pair<Lang, Full?>?> = _full
    private suspend fun loadFull(l: Lang) {
        if (_full.value?.first != l) _full.value = l to withContext(Dispatchers.IO) {
            content.tr(l)   // ⚡ L6: this lang's UI table parsed here (IO), b4 th UI flips ➡ MainActivity's tr() = cache hit
            content.full(l)
        }
    }

    init {
        // parsing ~6 MB JSON on th main thread would freeze th UI ➡ IO dispatcher
        scope.launch(Dispatchers.IO) {
            content.load()
            content.tr(marx.prefs.settings.first().lang)   // ⚡ L6: saved lang's table b4 `loaded` ➡ 1st frame nvr parses on main
            _loaded.value = true; refreshWidgets(app)
            planEvents(amenDay = false)                    // 🎁 feast gift plan (eg Christmas) on any app open
            content.warm()                                // footnotes, aftr th 1st screen is up
        }
        // 🔁 pipeline renamed verse ids (FÜFNZEHNTES fix @1113) ➡ marks + read log follow, once (data/IdMoves.kt)
        scope.launch(Dispatchers.IO) { de.strix.marxversion.data.IdMoves.migrate(app, marx.db, marx.prefs) }
        // app start (+ any lang change not via setLang) ➡ load th book 4 th saved lang · no-op if setLang alr did
        scope.launch {
            settings.map { it.lang }.distinctUntilChanged().collectLatest { l -> loadFull(l) }
        }
        // 🎧 #568 DE ⬄ EN book: lang flip ➡ th oth lang's voice stops + its manifest loads (1st emit = app start, no stop)
        scope.launch {
            bookFlips(settings.map { it.lang }) { bookOf(it).lang }.collect {
                // #727 (review_1225): was only "if th manifest is loaded" ➡ a book picked up fr a running service (attach) while
                //   th manifest wasn't there (offline start) kept reading th old lang · stop wo a handle = a no-op
                bookPlayer.stop(); bookWant.value = null; refreshBook() }
        }
        scope.launch { update.value = Update.check(app) }
        scope.launch(Dispatchers.IO) { checkWhatsNew() }
        // 💾 #775 open th db = check + rescue ➡ sets `rescued` if there's sth 2 tell
        scope.launch(Dispatchers.IO) { marx.db.openHelper.writableDatabase }
    }

    private val pool by lazy { dailyPool(content.verses) }

    /** 🎉 feast verse wins (unless re-rolled), else th date-seeded ⭐ verse */
    fun verseOfDay(r: Int, feast: Feast?) =
        feast?.takeIf { r == 0 }?.let { content.verse(it.verse) } ?: verseOfDay(pool, today(), r)

    /** th Losung any day had (popup stories: tap left = go back in time) · same rule as th real day: feast verse 1st */
    fun losungOn(d: java.time.LocalDate) =
        Feast.on(d)?.let { content.verse(it.verse) } ?: verseOfDay(pool, d.toString(), 0)

    private fun widgets() = scope.launch(Dispatchers.IO) { refreshWidgets(getApplication()) }

    fun mark(id: String) = marx.db.marks().one(id)

    private fun edit(id: String, f: (Mark) -> Mark) = scope.launch {
        val dao = marx.db.marks()
        dao.put(f(dao.get(id) ?: Mark(id)).copy(updatedAt = System.currentTimeMillis()))
    }

    fun highlight(id: String, color: Int?) = edit(id) { it.copy(highlight = if (it.highlight == color) null else color) }
    fun bookmark(id: String) = edit(id) { it.copy(bookmark = !it.bookmark) }
    fun note(id: String, text: String) = edit(id) { it.copy(note = text.ifBlank { null }) }

    /** 1 transaction 4 th batch (was 1 per ¶: a 📜 fling over 300 ¶ = 300 commits, QA @1223) */
    fun read(ids: List<String>) = scope.launch { if (ids.isNotEmpty()) marx.db.logs().readAll(ids.map { ReadLog(it) }) }

    /** "Tag geschafft! ☭" */
    fun dayDone(planId: String, planDay: Int, verseIds: List<String>) = scope.launch {
        nightCheck()
        marx.db.logs().day(DayLog(today(), planId, planDay))
        read(verseIds)
        widgets()
        planEvents(amenDay = true)   // 🎲 lucky plan draw
    }

    // ── 🎖️ Orden (logic/Orden.kt): recomputed whenever reading/marks/circles/counters change ──
    val orden: StateFlow<Set<Orden>> = combine(combine(days, _loaded) { d, _ -> d }, readIds, marks, kreise, marx.prefs.orden) { d, read, m, k, o ->
        if (!content.loaded) return@combine emptySet()
        val dates = de.strix.marxversion.logic.readDates(d)
        val (st, rest) = streakInfo(d)
        val chapters = content.chapters.map { it.kap }.filter { kap -> content.chapter(kap).let { v -> v.isNotEmpty() && v.all { it.id in read } } }.toSet()
        val plansDone = plansDone(content.plans, planDays(d))
        Orden.earned(Stats(
            dates = dates, streak = st, best = maxOf(st, bestStreak(dates)),
            chaptersDone = chapters, bookDone = content.verses.all { it.id in read }, plansDone = plansDone,
            marks = m.count { it.highlight != null || it.note != null || it.bookmark }, shares = o.shares, kreise = k.size,
            flags = o.flags + if (rest.isNotEmpty()) setOf("sabbath") else emptySet(),
            readMinutes = o.readSecs / 60,
        ))
    }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.Eagerly, emptySet())

    /** earned but not announced yet ➡ "Neuer Orden!" dialog (MainActivity) */
    val newOrden: StateFlow<List<Orden>> = combine(orden, marx.prefs.orden) { e, o -> e.filter { it.name !in o.shown.orEmpty() } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())
    fun ordenSeen(o: List<Orden>) = scope.launch { marx.prefs.ordenShown(o.map { it.name }.toSet()) }

    // ── 🔒 plan unlocks (logic/PlanUnlock.kt · D-043) ──
    private fun planDays(d: List<DayLog>) = d.groupBy { it.planId }.mapValues { (_, l) -> l.map { it.planDay }.distinct().size }
    /** ids o all plans u can open now */
    val plansOpen: StateFlow<Set<String>> = combine(combine(days, _loaded) { d, _ -> d }, orden, settings) { d, o, s ->
        if (!content.loaded) return@combine emptySet()
        val dates = de.strix.marxversion.logic.readDates(d)
        val stats = UnlockStats(plansDone(content.plans, planDays(d)), o.size, maxOf(streakInfo(d).first, bestStreak(dates)),
            rank = de.strix.marxversion.logic.cardsDone(dates.size))   // 🎖️ rank 3 perk (D-050)
        content.plans.filter { isOpen(it, stats, s.plansOpen, IS_DEV && s.devUnlock) }.map { it.id }.toSet()
    }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.Eagerly, emptySet())
    /** 🎁 locked plans th just opened, not announced yet (DEV switch = no fanfare, it opens all) */
    //   🐛 @1120 startup crash (DEV 1119.1944): fired b4 th lazy content load ➡ content.plans lateinit ➡ guard like plansOpen
    //   (plansOpen re-emits once _loaded flips ➡ this re-runs) · tst: UpgradeStartTest
    val newPlans: StateFlow<List<Plan>> = combine(plansOpen, marx.prefs.orden, settings) { open, o, s ->
        if (!content.loaded || (IS_DEV && s.devUnlock)) emptyList()
        else content.plans.filter { it.lock != null && it.id in open && "plan:${it.id}" !in o.shown.orEmpty() }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())
    fun plansSeen(ids: List<String>) = scope.launch { marx.prefs.ordenShown(ids.map { "plan:$it" }.toSet()) }
    /** 🎁 feast gift (any app open) · 🎲 lucky draw (Amen days only) ➡ persisted */
    fun planEvents(amenDay: Boolean) = scope.launch {
        if (!content.loaded) return@launch
        val s = marx.prefs.settings.first()
        val ids = eventOpens(content.plans, de.strix.marxversion.logic.Now.date(), readingDays(days.value) + if (amenDay) 1 else 0, s.plansOpen, amenDay)
        if (ids.isNotEmpty()) marx.prefs.openPlans(ids)
    }
    fun flag(f: String) = scope.launch { marx.prefs.flag(f) }
    /** ⏱️ D-062: + active reading secs (ChapterScreen ticks, only while touched ≤ 90 s ago) */
    fun addReadSecs(s: Long) { if (s > 0) scope.launch { marx.prefs.addReadSecs(s) } }
    private suspend fun nightCheck() { if (de.strix.marxversion.logic.Now.time().hour < 4) marx.prefs.flag("night") }

    /** "Amen ☭" on th Losung = th tiny habit: 1 verse read counts as a reading day (Fogg: ability > motivation) */
    fun amen(verseId: String) = scope.launch {
        nightCheck()
        marx.db.logs().day(DayLog(today(), "losung", 0))
        read(listOf(verseId))
        popupDone()
        widgets()
        planEvents(amenDay = true)   // 🎲 lucky plan draw
        if (on) { Community.amen(marx.prefs.commToken(today())); refreshCrowd() }  // 👥 "Heute N × Amen"
        amenToKreise()  // 👥 Kreise see it (explicit membership = consent, independent o Mitlesen)
    }

    fun startPlan(id: String) = scope.launch { marx.prefs.startPlan(id, today(), content.plan(id)?.ver ?: 1) }   // 🔢 pin th cut (D-042)
    fun setLang(l: Lang) = scope.launch { loadFull(l); marx.prefs.setLang(l); widgets() }
    fun setTestMode(on: Boolean) = scope.launch { marx.prefs.setTestMode(on) }
    fun setDevUnlock(on: Boolean) = scope.launch { marx.prefs.setDevUnlock(on) }
    fun setSounds(on: Boolean) = scope.launch { marx.prefs.setSounds(on) }
    /** 🎉 #438 · D-095: off ➡ previews dropped too (so turning it back on starts fr th real day) */
    fun setDevPreview(on: Boolean) = scope.launch {
        if (!on) { feastPreview.value = null; timePreview.value = null }
        marx.prefs.setDevPreview(on)
    }
    fun setAutoUpdate(on: Boolean) = scope.launch { marx.prefs.setAutoUpdate(on) }

    // ── 🔊 AI voice packs (D-085) · manifest 1×/week · no manifest = no 🔊 on cards + Andacht (D-101: no system TTS) ──
    data class VoiceUi(val lang: String = "", val offer: de.strix.marxversion.data.PackInfo? = null,
        val have: de.strix.marxversion.data.PackIndex? = null, val update: de.strix.marxversion.data.PackInfo? = null,
        val bytes: Long = 0, val progress: Float? = null, val failed: Boolean = false) {
        /** 🔊 btn shows: a pack is on th fon o on offer 4 this lang (offer ➡ tap asks 2 load it) */
        fun canSpeak(l: Lang) = lang == l.code && (have != null || offer != null)
    }
    val voice = MutableStateFlow(VoiceUi())
    private var voiceBase = de.strix.marxversion.data.VoicePacks.BASE
    private val voiceLoading = java.util.concurrent.atomic.AtomicBoolean(false)
    fun refreshVoice(lang: Lang, force: Boolean = false) = scope.launch(Dispatchers.IO) {
        val p = marx.voice
        val m = p.manifest(System.currentTimeMillis(), force)
        m?.base?.takeIf { it.startsWith("https://") }?.let { voiceBase = it }
        // Ogg-Opus plays only on Android 10+ (MediaPlayer) ➡ older fons: no offer, system TTS as b4
        val offer = p.offer(m, lang.code).takeIf { android.os.Build.VERSION.SDK_INT >= 29 }
        val have = p.installed(lang.code); val upd = p.update(m, lang.code); val bytes = p.bytes(lang.code)
        voice.update { cur -> val same = cur.lang == lang.code   // a running download + its error survive a refresh
            VoiceUi(lang.code, offer, have, upd, bytes, progress = cur.progress.takeIf { same }, failed = same && cur.failed) }
    }
    fun loadVoice(pack: de.strix.marxversion.data.PackInfo) = scope.launch(Dispatchers.IO) {
        if (!voiceLoading.compareAndSet(false, true)) return@launch   // double tap = 1 download
        try {
            voice.update { it.copy(progress = 0f, failed = false) }
            var pc = -1
            val ok = marx.voice.install(pack, voiceBase) { f -> val p = (f * 100).toInt(); if (p != pc) { pc = p; voice.update { it.copy(progress = f) } } }
            voice.update { it.copy(progress = null, failed = !ok) }
        } finally { voiceLoading.set(false) }
        Lang.entries.firstOrNull { it.code == pack.lang }?.let { refreshVoice(it).join() }
    }
    // ── 🎧 DE audiobook (D-097 · plain player v1) · no manifest = no 🎧 anywhere · Android < 10 = no Ogg-Opus ➡ hidden too ──
    data class BookUi(val manifest: de.strix.marxversion.data.BookManifest? = null, val loaded: Set<String> = emptySet(),
        val bytes: Long = 0, val loading: String? = null, val progress: Float = 0f, val failed: Boolean = false,
        /** chapters to (re)load: missing + re-packed (#596) · ⚙️ "Rest laden" / "Update · N MB" */
        val todo: Int = 0, val todoBytes: Long = 0)
    val book = MutableStateFlow(BookUi())
    /** 🎧 ▶ asked 4 (chapter, verse) whose chapter is still loading ➡ plays th moment it lands · bar shows "lädt" meanwhile */
    val bookWant = MutableStateFlow<Pair<String, String?>?>(null)
    private val bookLoading = java.util.concurrent.atomic.AtomicBoolean(false)
    /** chapters i book order (V1 … V6, 1 … 25) ➡ "nxt chapter" 4 th player */
    private fun kapAfter(kap: String) = content.chapters.map { it.kap }.let { ks -> ks.getOrNull(ks.indexOf(kap) + 1) }
    /** 🎧 th book 4 th cur UI lang (DE · EN #568 · oth = DE, their 🎧 = wish) */
    private fun bookOf(l: Lang) = marx.book(l)
    private val bk get() = bookOf(settings.value.lang)
    /** stale guard: clip sha = sha12 o th txt it was rendered fr (DE ¶ 4 de · EN ¶ 4 en) */
    private fun bookQueue(kap: String, from: String?) = bk.let { b ->
        b.queue(kap, from) { id -> content.verse(id)?.let { v -> if (b.lang == "en") v.en else v.de } } }
    /** 🔊 quote card (#616): th book's clip 4 this ¶ i th card's lang (DE · EN), w th voice name · no book i that lang / not loaded = null
     *  IO (reads th chapter index once) ➡ call off Main */
    fun bookClip(verse: String, l: Lang): Pair<java.io.File, String>? {
        val code = l.code.lowercase()
        if (code !in de.strix.marxversion.data.AudioBook.LANGS) return null
        val b = marx.books[code] ?: return null
        val v = content.verse(verse) ?: return null
        val f = b.clip(v.kap, verse, if (code == "en") v.en else v.de) ?: return null
        val m = b.localManifest()
        return f to de.strix.marxversion.data.VoicePacks.voiceName(m?.label.orEmpty(), m?.persona.orEmpty())
    }
    /** 🎧 Leseplan voice (🦠 @1205, ui/PlanToday.kt): th book clips 4 exactly these verses, i order · not on th fon / stale = left out */
    fun planClips(ids: List<String>): List<Pair<String, java.io.File>> {
        val byKap = ids.mapNotNull { content.verse(it)?.kap }.distinct().associateWith { k -> bookQueue(k, null).toMap() }
        return ids.mapNotNull { id -> content.verse(id)?.kap?.let { k -> byKap[k]?.get("b:$id")?.let { "b:$id" to it } } }
    }
    val bookPlayer by lazy {
        de.strix.marxversion.playback.BookPlayer(getApplication(),
            title = { k -> content.chapters.firstOrNull { it.kap == k }?.let { c -> if (bk.lang == "en") c.en else c.de } ?: k },
            album = { book.value.manifest?.label ?: "KI-Stimme · scholar-lite" },
            next = { k -> kapAfter(k)?.let { bookQueue(it, null) }.orEmpty() },
            onSpeed = { s -> scope.launch { marx.prefs.setBookSpeed(s) } },   // 🔒 lock-screen ⏩ ➡ same pref as th bar
            io = Dispatchers.IO.asExecutor())
    }
    // 🎧 th book still plays fr b4 this ViewModel (Activity was finished, service lived on) ➡ show its bar again (QA @1223)
    init { if (de.strix.marxversion.playback.BookService.alive) bookPlayer.attach() }
    fun refreshBook(force: Boolean = false) = scope.launch(Dispatchers.IO) {
        val b = bk
        val m = b.manifest(System.currentTimeMillis(), force)?.takeIf { android.os.Build.VERSION.SDK_INT >= 29 }
        val loaded = m?.chapters.orEmpty().filter { b.installed(it.kap) != null }.map { it.kap }.toSet()
        val todo = b.todo(m)
        book.update { it.copy(manifest = m, loaded = loaded, bytes = b.bytes(), todo = todo.size, todoBytes = todo.sumOf { c -> c.bytes }) }
    }
    /** "Laden" = all chapters, `first` 1st (th one u wanted 2 hear) · app scope: leaving th reader doesn't stop it ·
     *  killed mid-way ➡ nxt "Laden" skips th done ones (resume per chapter) · 1 failure = stop + "nochmal" */
    fun loadBook(first: String) = marx.scope.launch {
        if (!bookLoading.compareAndSet(false, true)) return@launch
        try {
            val m = book.value.manifest ?: return@launch
            val ab = bk.takeIf { it.lang == m.lang } ?: return@launch   // lang flipped since th manifest loaded ➡ nothing
            book.update { it.copy(failed = false) }
            for (c in ab.todo(m, first)) {
                if (bk !== ab) break   // lang flip mid-load ➡ stop, th oth lang's state is showing now
                book.update { it.copy(loading = c.kap, progress = 0f) }
                // whole % only (QA @1223): evy buffer read emitted ➡ th root (bar host) recomposed non-stop 4 th minutes a book loads
                var pc = -1
                val ok = ab.install(c, m.base.takeIf { b -> b.startsWith("https://") } ?: ab.base) { f ->
                    val p = (f * 100).toInt(); if (p != pc) { pc = p; book.update { it.copy(progress = f) } } }
                if (!ok) { book.update { it.copy(failed = true) }; break }
                book.update { it.copy(loaded = it.loaded + c.kap, bytes = ab.bytes(), todo = (it.todo - 1).coerceAtLeast(0),
                    todoBytes = (it.todoBytes - c.bytes).coerceAtLeast(0)) }
                bookWant.value?.takeIf { it.first == c.kap }?.let { w -> bookWant.value = null; playBook(w.first, w.second) }
            }
        } finally { bookLoading.set(false); book.update { it.copy(loading = null) } }
    }
    fun setBookMobile(on: Boolean) = scope.launch { marx.prefs.setBookMobile(on) }
    /** on mobile data / a metered hotspot ➡ th audiobook asks "sure?" 1st (🦠 #481: ask, no hard gate) */
    fun metered(): Boolean = runCatching {
        getApplication<Application>().getSystemService(android.net.ConnectivityManager::class.java).isActiveNetworkMetered
    }.getOrDefault(false)
    /** ▶ fr a verse (th page's 1st · a ¶'s "Vorlesen") · null = chapter start (title 1st) · whole chapter queued ➡ ⏮ reaches back */
    fun playBook(kap: String, from: String?) = scope.launch(Dispatchers.IO) {
        val q = bookQueue(kap, null)
        val at = de.strix.marxversion.playback.BookPlayer.startAt(q.map { it.first }, from)
        kotlinx.coroutines.withContext(Dispatchers.Main) { bookPlayer.speed(settings.value.bookSpeed); bookPlayer.play(q, at) }
    }
    /** 🎧 Leseplan day (🦠 #618 "1 player, same ctrls"): th book player (bar · lock screen · ⏩ · 🌙) w th day's clips · stops aftr th last */
    fun playPlan(ids: List<String>) = scope.launch(Dispatchers.IO) {
        val q = planClips(ids)
        kotlinx.coroutines.withContext(Dispatchers.Main) { bookWant.value = null; bookPlayer.speed(settings.value.bookSpeed); bookPlayer.play(q, 0, follow = false) }
    }
    /** ⏩ bar btn: nxt speed, now + remembered (dflt 1× = as b4) */
    fun bookSpeedNext() = scope.launch {
        val s = de.strix.marxversion.playback.BookPlayer.nextSpeed(settings.value.bookSpeed)
        bookPlayer.speed(s); marx.prefs.setBookSpeed(s)
    }
    /** 🌙 bar btn: off ➡ 15 ➡ 30 ➡ 60 ➡ off */
    fun bookSleepNext() = bookPlayer.sleep(de.strix.marxversion.playback.BookPlayer.nextSleep(bookPlayer.sleep.value))
    fun deleteBook() = scope.launch(Dispatchers.IO) {
        kotlinx.coroutines.withContext(Dispatchers.Main) { bookPlayer.stop() }
        bk.delete(); refreshBook().join()
    }
    /** alw (#727, review_1225): was only "if th manifest is loaded" ➡ an attached handle wo a manifest (offline start) leaked */
    override fun onCleared() { bookPlayer.release(); super.onCleared() }
    fun deleteVoice(lang: Lang) =scope.launch(Dispatchers.IO) { marx.voice.delete(lang.code); refreshVoice(lang).join() }
    fun setReadScale(s: Float) = scope.launch { marx.prefs.setReadScale(s.coerceIn(0.7f, 2f)) }
    fun setReadScroll(on: Boolean) = scope.launch { marx.prefs.setReadScroll(on) }
    fun setReadPos(id: String) = scope.launch { marx.prefs.setReadPos(id) }
    /** 📍 where th reader was last · own flow, not i `settings` (a page turn must not wake evy screen) */
    val readPos: StateFlow<String?> = marx.prefs.readPos.stateIn(scope, SharingStarted.Eagerly, null)
    fun popupDone() = scope.launch { forcePopup.value = false; marx.prefs.popupSeen(today()) }
    fun setNotif(on: Boolean, h: Int, m: Int) = scope.launch {
        marx.prefs.setNotif(on, h, m)
        schedule(getApplication(), on, h, m)
    }

    // ── 🧪 test mode ──
    fun testNotifNow() = WorkManager.getInstance(getApplication()).enqueue(OneTimeWorkRequestBuilder<LosungWorker>().build())
    fun testUndoDay() = scope.launch { marx.db.logs().undoDay(today()); widgets() }
    /** cycle: real ➡ each feast ➡ real */
    fun testNextFeast() { feastPreview.value = Feast.entries.getOrNull((feastPreview.value?.ordinal ?: -1) + 1) }
    fun testNextTime() { timePreview.value = DayTime.entries.getOrNull((timePreview.value?.ordinal ?: -1) + 1) }

    companion object {
        /** 🎉 #438 · D-095: workbench + feast / time preview show only w 🧪 Testmodus o th DEV switch · both off = th normal app */
        fun previewOn(s: Settings, dev: Boolean = IS_DEV) = s.testMode || (dev && s.devPreview)
        /** th feast th app shows: preview (if [previewOn]) ➡ else th real calendar */
        fun feastShown(preview: Feast?, s: Settings, day: java.time.LocalDate, dev: Boolean = IS_DEV): Feast? =
            preview?.takeIf { previewOn(s, dev) } ?: Feast.on(day)
    }
}
