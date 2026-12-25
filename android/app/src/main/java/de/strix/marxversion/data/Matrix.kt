package de.strix.marxversion.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom

/**
 * 💬 comments = Matrix (own homeserver on th VPS, contract = server/SERVICE.md § 2) · tiny client-server API subset, no SDK:
 *   register (registration token ➡ dummy) · join #omm-kap-<kap> · send m.text w th MEW page · read /messages
 * 1 room per chapter, comments carry `de.ohmymarx.page` ➡ th app groups them by page.
 * Bonus: any Matrix app (Element …) can join th same rooms 4 long discussions.
 * Evy call fails soft (null / false / empty).
 */
object Matrix {
    private const val HS = "https://scagent.de/_matrix/client/v3"
    const val SERVER = "scagent.de"

    data class Session(val userId: String, val token: String)
    data class Comment(val id: String, val sender: String, val name: String, val text: String, val ts: Long, val page: Int?)

    fun alias(kap: String) = "#omm-kap-${kap.lowercase()}:$SERVER"

    /**
     * 🪪 D-077 (night F4): th shown name = sender-set per msg ➡ anyone can post as "strix" · th server-set user id can't be faked
     * ➡ show it muted next 2 th name: `rosa-ab12` (our server) · `@x:matrix.org` (Element fr elsewhere) · null = name alr IS th id
     */
    fun handle(sender: String, name: String): String? {
        val local = sender.substringAfter('@').substringBefore(':')
        val h = if (sender.endsWith(":$SERVER")) local else sender
        return h.takeIf { name.trim() != h }   // ⚠️ not `!= local`: "strix" fr @strix:matrix.org = th spoof itself
    }

    /** th part o a user id b4 th server: `@rosa-ab12:scagent.de` ➡ `rosa-ab12` */
    private fun local(sender: String) = sender.substringAfter('@').substringBefore(':')

    // bidi marks / overrides / isolates · zero-width space · word joiner + invisible ops · BOM ➡ out (control chars = a space)
    //   ZWJ / ZWNJ (U+200C/D) stay: Persian, Hindi, Bengali + emoji sequences need them
    private val NAME_JUNK = Regex("[\\u200B\\u200E\\u200F\\u202A-\\u202E\\u2060-\\u2069\\u061C\\uFEFF]")
    private val NAME_GAP = Regex("[\\p{Cc}\\s]+")
    const val NAME_MAX = 40

    /**
     * 🪪 a display name as th app shows it (review_1225, same threat as D-077): th name is sender-set per msg ➡ U+202E
     * flips th txt aftr it (= th real id we show next 2 it), a newline / 60 KB name breaks th row ➡ those chars out,
     * 1 line, ≤ [NAME_MAX] · nothing left = th id's local part
     */
    fun cleanName(raw: String, sender: String): String =
        raw.replace(NAME_JUNK, "").replace(NAME_GAP, " ").trim().take(NAME_MAX).trim().ifBlank { local(sender) }

    /** new account: username fr th display name + 4 random hex · pw random (kept on th fon only) */
    suspend fun register(name: String, regToken: String): Pair<Session, String>? = withContext(Dispatchers.IO) {
        runCatching {
            val slug = name.lowercase().replace(Regex("[^a-z0-9]"), "").take(12).ifEmpty { "leser" }
            val user = slug + "-" + hex(2)
            val pw = hex(16)
            val body = JSONObject().put("username", user).put("password", pw).put("initial_device_display_name", "Oh My Marx")
            // UIA: 1st call ➡ 401 + session · then registration_token · then dummy
            var (code, r) = call("POST", "/register", body)
            var stage = 0
            while (code == 401 && stage < 3) {
                val session = r.optString("session")
                val done = r.optJSONArray("completed")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList()
                val auth = if ("m.login.registration_token" !in done)
                    JSONObject().put("type", "m.login.registration_token").put("token", regToken).put("session", session)
                else JSONObject().put("type", "m.login.dummy").put("session", session)
                val res = call("POST", "/register", JSONObject(body.toString()).put("auth", auth))
                code = res.first; r = res.second; stage++
            }
            if (code != 200) return@runCatching null
            val s = Session(r.getString("user_id"), r.getString("access_token"))
            setName(s, name)
            s to pw
        }.getOrNull()
    }

    /**
     * th 1 door 2 a session · 1 caller at a ti (review_1225): th Kreis tab loads N rooms + evy chat photo at once ➡ on a
     * dead token (D-075) each saw th 401, dropped th session + registered ITS OWN account = N accounts, 1 kept, th rest
     * orphans nobody can delete (+ N signups i a burst = ops' f2b line) · th 2nd caller now waits + finds th fresh session
     * storage = lambdas (th app: Prefs) ➡ th rule runs i a plain JVM tst vs th fake homeserver
     */
    class SessionGate(
        private val stored: suspend () -> Session?,
        private val drop: suspend () -> Unit,
        private val storedName: suspend () -> String?,
        private val save: suspend (Session, String, String) -> Unit,
        private val regToken: String,
    ) {
        private val lock = Mutex()
        private var checked = false

        /** stored session (token checked once per app run) · none + a name ➡ register · none + no name ➡ null (reading nvr makes an account) */
        suspend fun get(name: String? = null): Session? = lock.withLock {
            var dead = false
            stored()?.let { s ->
                if (checked) return@withLock s
                // 🔁 once per app run: does th server still K my token? 401 = homeserver replaced (@1113) / wiped ➡ drop + re-register (D-075)
                when (tokenValid(s)) {
                    true -> { checked = true; return@withLock s }
                    null -> return@withLock s   // offline ➡ ck again nxt call
                    false -> { drop(); dead = true }
                }
            }
            // stored name only aftr a dead token: an account nvr appears on a mere read
            val n = (name ?: if (dead) storedName() else null)?.trim()?.takeIf { it.isNotEmpty() } ?: return@withLock null
            val (s, pw) = register(n, regToken) ?: return@withLock null
            save(s, pw, n)
            checked = true   // fresh fr th server = valid · no whoami round trip 4 th callers th waited
            s
        }
    }

    /** is my access token still known 2 th server? true / false (401) · null = unreachable o oth error (nvr drop a session on a blip) */
    suspend fun tokenValid(s: Session): Boolean? = withContext(Dispatchers.IO) {
        runCatching { call("GET", "/account/whoami", null, s.token).first.let { if (it == 200) true else if (it == 401) false else null } }.getOrNull()
    }

    suspend fun setName(s: Session, name: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { call("PUT", "/profile/${enc(s.userId)}/displayname", JSONObject().put("displayname", name), s.token).first == 200 }.getOrDefault(false)
    }

    /** join by alias (idempotent) ➡ room id */
    suspend fun join(s: Session, alias: String): String? = withContext(Dispatchers.IO) {
        runCatching { call("POST", "/join/${enc(alias)}", JSONObject(), s.token).takeIf { it.first == 200 }?.second?.getString("room_id") }.getOrNull()
    }

    suspend fun send(s: Session, room: String, text: String, page: Int?, name: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val c = JSONObject().put("msgtype", "m.text").put("body", text).put("de.ohmymarx.name", name)
            page?.let { c.put("de.ohmymarx.page", it) }
            call("PUT", "/rooms/${enc(room)}/send/m.room.message/omm${System.currentTimeMillis()}", c, s.token).first == 200
        }.getOrDefault(false)
    }

    /** 1 page o a chapter room: comments oldest 1st + `older` = token 4 th nxt page back (null = start o th room reached) */
    data class CommentPage(val list: List<Comment>, val older: String?)

    /** latest ~300 msgs o a chapter room, oldest 1st · redacted ones (empty content) dropped */
    suspend fun comments(s: Session, room: String): List<Comment> = commentPage(s, room).list

    /**
     * 📜 night F5: 1 page back fr `from` (null = newest) · a flooder can't hide older real comments 4ever: th sheet pages on
     * `older` = /messages `end` · absent o an empty chunk = no more (spec: `end` omitted at th start o th room)
     */
    suspend fun commentPage(s: Session, room: String, from: String? = null, limit: Int = 300): CommentPage = withContext(Dispatchers.IO) {
        runCatching {
            val (code, r) = call("GET", "/rooms/${enc(room)}/messages?dir=b&limit=$limit" + (from?.let { "&from=${enc(it)}" } ?: ""), null, s.token)
            if (code != 200) return@runCatching CommentPage(emptyList(), from)   // blip ➡ keep th token, try again later
            val chunk = r.getJSONArray("chunk")
            val list = (0 until chunk.length()).map { chunk.getJSONObject(it) }
                .filter { it.optString("type") == "m.room.message" && it.optJSONObject("content")?.has("body") == true }
                .mapNotNull { e -> runCatching {   // 1 odd event (body not a string · no sender) = that 1 dropped, not th whole page
                    val c = e.getJSONObject("content")
                    val sender = e.getString("sender")
                    Comment(e.getString("event_id"), sender, cleanName(c.optString("de.ohmymarx.name"), sender),
                        c.getString("body"), e.optLong("origin_server_ts"), if (c.has("de.ohmymarx.page")) c.optInt("de.ohmymarx.page") else null)
                }.getOrNull() }
                .reversed()
            CommentPage(list, r.optString("end").takeIf { it.isNotEmpty() && chunk.length() > 0 && it != from })
        }.getOrDefault(CommentPage(emptyList(), from))
    }

    /**
     * fresh newest page + wh was alr loaded further back (older pages stay aftr a post / delete refresh) · fresh wins by id
     * `gone` = ids 2 drop (just redacted, may sit i an older page th refresh didn't re-read)
     */
    fun mergeComments(old: List<Comment>, fresh: List<Comment>, gone: Set<String> = emptySet()): List<Comment> {
        val cut = fresh.minOfOrNull { it.ts } ?: Long.MAX_VALUE
        val ids = fresh.mapTo(HashSet()) { it.id }
        return (old.filter { it.ts < cut && it.id !in ids } + fresh).filter { it.id !in gone }
    }

    // ── 👥 Kreise = 1 Matrix room each, joined by a 6-char code (= th room alias #omm-kreis-<code>) ──
    // join rule "public" but NOT i th room directory ➡ only who knows th code finds it (= an invite link)
    // ⚠️ not end-2-end encrypted (th app has no E2E): th server admin could read Kreis chats

    /** timeline item i a Kreis: chat (m.room.message) o an Amen (de.ohmymarx.amen, content.day = "2026-11-04") */
    data class Event(val id: String, val type: String, val sender: String, val name: String, val text: String, val ts: Long, val day: String?,
        /** 🖼️ #618 m.image ➡ its mxc:// (txt = th file name, not shown) */
        val image: String? = null)

    const val AMEN = "de.ohmymarx.amen"
    fun kreisAlias(code: String) = "#omm-kreis-${code.lowercase()}:$SERVER"

    /** 🍺 D-100: 1 public room, any reader ⬄ any reader · made by ops (`matrix_setup.py`, admin owns it) — th app only joins, nvr creates
     *  (a user-made room = that user = its admin) · mod = Draupnir (chat_mod.md) */
    const val STAMMTISCH = "#omm-stammtisch:$SERVER"
    /** ops' admin (matrix_setup.py) = th only legit creator o th Stammtisch · alias claimed by any oth usr ➡ app treats it as closed */
    const val ADMIN = "@ommadmin:$SERVER"
    /** 🍺 join th Stammtisch ➡ room id · 🛡️ squat guard: a usr cd claim th alias b4 ops (Kreise make aliases too)
     *  ➡ only a room made by [ADMIN] counts · else leave again + null (= "closed") */
    suspend fun joinPub(s: Session): String? {
        val r = join(s, STAMMTISCH) ?: return null
        if (roomCreator(s, r) == ADMIN) return r
        leave(s, r); return null
    }

    /** 🛡️ alias squat guard: who created this room (m.room.create sender) · null = can't tell */
    suspend fun roomCreator(s: Session, room: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val (code, r) = callArr("/rooms/${enc(room)}/state", s.token)
            if (code != 200) return@runCatching null
            (0 until r.length()).map { r.getJSONObject(it) }.firstOrNull { it.optString("type") == "m.room.create" }?.optString("sender")
        }.getOrNull()
    }
    /** client throttle (chat_mod.md § 🚦): 1 msg / 5 s = ≤ 12 / min < Draupnir's flood line (15) ➡ app usrs nvr get cut · stops accidents, not scripts */
    const val PUB_GAP_MS = 5_000L
    const val PUB_MAX = 500
    fun pubMayPost(now: Long, last: Long) = now - last >= PUB_GAP_MS

    /** new Kreis ➡ room id · null = failed (eg code taken) */
    suspend fun createKreis(s: Session, name: String, code: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().put("name", name).put("room_alias_name", "omm-kreis-${code.lowercase()}")
                .put("visibility", "private").put("preset", "public_chat")
                .put("topic", "👥 Oh My Marx Lesekreis · Code $code")
                .put("initial_state", org.json.JSONArray().put(JSONObject().put("type", "m.room.history_visibility")
                    .put("state_key", "").put("content", JSONObject().put("history_visibility", "shared"))))
            val (code2, r) = call("POST", "/createRoom", body, s.token)
            if (code2 == 200) r.getString("room_id") else null
        }.getOrNull()
    }

    suspend fun roomName(s: Session, room: String): String? = withContext(Dispatchers.IO) {
        runCatching { call("GET", "/rooms/${enc(room)}/state/m.room.name", null, s.token).takeIf { it.first == 200 }?.second?.optString("name") }.getOrNull()
    }

    /** user id ➡ display name */
    suspend fun members(s: Session, room: String): Map<String, String> = withContext(Dispatchers.IO) {
        runCatching {
            val j = call("GET", "/rooms/${enc(room)}/joined_members", null, s.token).second.getJSONObject("joined")
            j.keys().asSequence().associateWith { uid -> cleanName(j.optJSONObject(uid)?.optString("display_name").orEmpty(), uid) }
        }.getOrDefault(emptyMap())
    }

    suspend fun sendEvent(s: Session, room: String, type: String, content: JSONObject): Boolean = withContext(Dispatchers.IO) {
        runCatching { call("PUT", "/rooms/${enc(room)}/send/${enc(type)}/omm${System.nanoTime()}", content, s.token).first == 200 }.getOrDefault(false)
    }

    /** chat + Amens, oldest 1st (last ~300) · null = couldn't load (offline · non-200 · captive portal) ➡ callers keep wh they show
     *  (QA @1223: was emptyList ➡ 1 net blip aftr a send = th whole chat looked wiped) */
    suspend fun timeline(s: Session, room: String): List<Event>? = withContext(Dispatchers.IO) {
        runCatching {
            val (code, r) = call("GET", "/rooms/${enc(room)}/messages?dir=b&limit=300", null, s.token)
            if (code != 200) return@runCatching null
            val chunk = r.getJSONArray("chunk")
            (0 until chunk.length()).map { chunk.getJSONObject(it) }
                .filter { (it.optString("type") == "m.room.message" && it.optJSONObject("content")?.has("body") == true) || it.optString("type") == AMEN }
                .mapNotNull { e -> runCatching {   // 1 odd event = that 1 dropped, not th whole chat
                    val c = e.optJSONObject("content") ?: JSONObject()
                    val sender = e.getString("sender")
                    Event(e.getString("event_id"), e.getString("type"), sender,
                        cleanName(c.optString("de.ohmymarx.name"), sender),
                        c.optString("body"), e.optLong("origin_server_ts"), c.optString("day").ifBlank { null },
                        image = c.optString("url").takeIf { c.optString("msgtype") == "m.image" && MXC.matches(it) })
                }.getOrNull() }.reversed()
        }.getOrNull()
    }

    suspend fun leave(s: Session, room: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { call("POST", "/rooms/${enc(room)}/leave", JSONObject(), s.token).first == 200 }.getOrDefault(false)
    }

    /** 6 chars, no look-alikes (0/O, 1/I/L) ➡ easy 2 read out loud */
    fun newCode(): String { val a = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"; val r = SecureRandom(); return (1..6).map { a[r.nextInt(a.length)] }.joinToString("") }

    /** delete my own comment (Matrix redact) · txn id = nanoTime + counter: 2 redacts i th same ms must not collapse into 1 (idempotent txn) */
    suspend fun redact(s: Session, room: String, eventId: String): Boolean = withContext(Dispatchers.IO) { redactNow(s, room, eventId) }

    /** 🚩 D-088 (D-073 gate): report a stranger's comment ➡ Matrix `/report` ➡ th server's admin room (ops reads it) · 1 try, no retry */
    suspend fun report(s: Session, room: String, eventId: String, reason: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { call("POST", "/rooms/${enc(room)}/report/${enc(eventId)}", JSONObject().put("reason", reason.take(250)), s.token).first == 200 }
            .getOrDefault(false)
    }

    /** 🙈 D-100 ❓6 block = Matrix ignore list (account data `m.ignored_user_list`) · synced 2 evy device o th account (Element too)
     *  · null = can't tell (offline / error) · 404 = none set yet = empty */
    suspend fun ignored(s: Session): Set<String>? = withContext(Dispatchers.IO) {
        runCatching {
            val (code, r) = call("GET", "/user/${enc(s.userId)}/account_data/$IGNORED", null, s.token)
            when (code) {
                200 -> r.optJSONObject("ignored_users")?.keys()?.asSequence()?.toSet().orEmpty()
                404 -> emptySet()
                else -> null
            }
        }.getOrNull()
    }
    /** write th whole list (Matrix has no add/remove, last write wins) */
    suspend fun setIgnored(s: Session, users: Set<String>): Boolean = withContext(Dispatchers.IO) {
        val m = JSONObject().also { o -> users.forEach { o.put(it, JSONObject()) } }
        runCatching { call("PUT", "/user/${enc(s.userId)}/account_data/$IGNORED", JSONObject().put("ignored_users", m), s.token).first == 200 }
            .getOrDefault(false)
    }
    const val IGNORED = "m.ignored_user_list"

    private val txn = java.util.concurrent.atomic.AtomicInteger()
    /** blocking redact · 429 ➡ wait `retry_after_ms` (≤ 10 s) + retry, 3 tries */
    private fun redactNow(s: Session, room: String, eventId: String): Boolean = runCatching {
        repeat(3) {
            val (code, r) = call("PUT", "/rooms/${enc(room)}/redact/${enc(eventId)}/omm${System.nanoTime()}-${txn.incrementAndGet()}", JSONObject(), s.token)
            if (code == 200) return@runCatching true
            if (code != 429) return@runCatching false
            Thread.sleep(r.optLong("retry_after_ms", 1000).coerceIn(200, 10_000))
        }
        false
    }.getOrDefault(false)

    /**
     * 🧹 D-076: redact evy own msg (comments · Kreis chat · Amens) i evy room I'm still in · continuwuity ignores `erase` (night F3)
     * pages /messages backwards (filter = me, sender re-checked here) · alr redacted (empty content) skipped
     * true = all gone ➡ safe 2 deactivate · false = sth failed ➡ DON'T deactivate (aftr that th token is gone + th rest stays 4ever)
     */
    suspend fun redactAllMine(s: Session): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val (c0, j) = call("GET", "/joined_rooms", null, s.token)
            if (c0 != 200) return@runCatching false
            val rooms = j.getJSONArray("joined_rooms").let { a -> List(a.length()) { a.getString(it) } }
            val types = setOf("m.room.message", AMEN)
            val filter = enc(JSONObject().put("senders", JSONArray().put(s.userId)).put("types", JSONArray(types.toList())).toString())
            rooms.all { room ->
                var from: String? = null
                var pages = 0
                do {
                    val (c, r) = call("GET", "/rooms/${enc(room)}/messages?dir=b&limit=100&filter=$filter" + (from?.let { "&from=${enc(it)}" } ?: ""), null, s.token)
                    if (c != 200) return@all false
                    val chunk = r.optJSONArray("chunk") ?: JSONArray()
                    for (i in 0 until chunk.length()) {
                        val e = chunk.getJSONObject(i)
                        if (e.optString("sender") != s.userId || e.optString("type") !in types || (e.optJSONObject("content")?.length() ?: 0) == 0) continue
                        if (!redactNow(s, room, e.getString("event_id"))) return@all false
                    }
                    from = r.optString("end").ifBlank { null }
                    pages++
                } while (chunk.length() > 0 && from != null && pages < 200)
                true
            }
        }.getOrDefault(false)
    }

    /**
     * 🗑️ delete my account (GDPR Art. 17, D-072): deactivate (+ `erase`, which Synapse honours, continuwuity ignores ➡ redactAllMine 1st, D-076)
     * true = gone (also: token alr unknown = deleted b4) · pw = th random one, only on this fon
     */
    suspend fun deactivate(s: Session, pw: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val auth = JSONObject().put("type", "m.login.password").put("password", pw)
                .put("identifier", JSONObject().put("type", "m.id.user").put("user", s.userId))
            val (code, r) = call("POST", "/account/deactivate", JSONObject().put("erase", true).put("auth", auth), s.token)
            code == 200 || r.optString("errcode") == "M_UNKNOWN_TOKEN"
        }.getOrDefault(false)
    }

    /**
     * 🗑️ th whole delete, i th only safe order (D-072 + D-076) · was inline i AppVm ➡ here = plain JVM tst vs th fake homeserver (#727)
     * token ok ➡ redact evy own msg ➡ blank th name ➡ deactivate · 1 redact fails ➡ stop, account kept ("try again" redacts th rest)
     * token alr dead ➡ nothing left 2 redact w it ➡ deactivate answers M_UNKNOWN_TOKEN = gone
     * offline / server error ➡ false, nvr deactivate wo th redact pass (aftr it th token is gone + th msgs stay 4ever)
     */
    suspend fun deleteAccount(s: Session, pw: String): Boolean {
        when (tokenValid(s)) {
            true -> if (!redactAllMine(s)) return false
            false -> {}
            null -> return false
        }
        setName(s, "")   // best effort: blank th profile name i evy room b4 leaving
        return deactivate(s, pw)
    }

    // ── 🖼️ #618 images i a Kreis: upload (media v3) ➡ m.image · download = authenticated media (client v1, Matrix 1.11) ──
    private const val MEDIA_UP = "https://scagent.de/_matrix/media/v3/upload"
    private const val MEDIA_DL = "https://scagent.de/_matrix/client/v1/media/download/"
    /** mxc://<server>/<id> · both parts = file-name safe ➡ also th cache name
     *  server = a host name: starts w a letter / digit, a dot only b4 one ➡ no `.` / `..` (review_1225: `mxc://../x` matched
     *  ➡ th download URL became `…/media/download/../x` = a GET w my token at whatever th proxy normalises th 2) */
    val MXC = Regex("mxc://([A-Za-z0-9](?:[A-Za-z0-9-]|\\.(?=[A-Za-z0-9])){0,252}(?::[0-9]{1,5})?)/([A-Za-z0-9_-]{1,255})")
    /** cache file 4 an mxc · `+` can't stand i an id, `_` can't i a server ➡ 2 dif mxc nvr share a file (was `:` ➡ `_`: `a:1`/`x` = `a`/`1_x`) */
    fun mediaName(server: String, id: String) = server.replace(':', '+') + "_" + id
    /** biggest image th app downloads (th app sends ≤ [ChatImage.MAX_OUT]) */
    const val MEDIA_MAX = 5_000_000L

    /** bytes ➡ mxc:// · null = failed */
    suspend fun upload(s: Session, bytes: ByteArray, mime: String, name: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val c = (URL("$MEDIA_UP?filename=${enc(name)}").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 8000; readTimeout = 30000; doOutput = true
                setRequestProperty("Content-Type", mime); setRequestProperty("Authorization", "Bearer ${s.token}")
                setFixedLengthStreamingMode(bytes.size)
            }
            c.outputStream.use { it.write(bytes) }
            if (c.responseCode != 200) null
            else JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optString("content_uri").takeIf { MXC.matches(it) }
        }.getOrNull()
    }

    /** m.image content (spec: body · url · info) + our display name */
    fun imageContent(mxc: String, w: Int, h: Int, size: Int, name: String): JSONObject = JSONObject()
        .put("msgtype", "m.image").put("body", "image.jpg").put("url", mxc).put("de.ohmymarx.name", name)
        .put("info", JSONObject().put("mimetype", "image/jpeg").put("w", w).put("h", h).put("size", size))

    /** mxc ➡ local file (cached by id i `dir`) · > [MEDIA_MAX] / not an mxc / offline = null */
    suspend fun media(s: Session, mxc: String, dir: File): File? = withContext(Dispatchers.IO) {
        val (server, id) = MXC.matchEntire(mxc)?.destructured ?: return@withContext null
        val f = File(dir, mediaName(server, id))
        if (f.length() > 0) return@withContext f
        runCatching {
            dir.mkdirs()
            val c = (URL(MEDIA_DL + server + "/" + id).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 30000; setRequestProperty("Authorization", "Bearer ${s.token}") }
            if (c.responseCode != 200 || c.contentLengthLong > MEDIA_MAX) return@runCatching null
            // own part file per call (review_1225: 1 name 4 all ➡ th same photo shown twice = 2 downloads into 1 file)
            //   + gone on evy failure (too big · link cut), not left i th cache
            val tmp = File.createTempFile(f.name.take(40) + "-", ".part", dir)
            try {
                c.inputStream.use { i -> tmp.outputStream().use { o ->
                    val b = ByteArray(1 shl 16); var n = 0L
                    while (true) { val r = i.read(b); if (r < 0) break; n += r; if (n > MEDIA_MAX) throw java.io.IOException("too big"); o.write(b, 0, r) }
                } }
                if (tmp.renameTo(f)) f else null
            } finally { tmp.delete() }
        }.getOrNull()
    }

    private fun call(method: String, path: String, body: JSONObject?, token: String? = null): Pair<Int, JSONObject> {
        val (code, txt) = raw(method, path, body, token)
        return code to runCatching { JSONObject(txt) }.getOrDefault(JSONObject())
    }
    /** GET w a JSON array answer (`/state`) */
    private fun callArr(path: String, token: String): Pair<Int, org.json.JSONArray> {
        val (code, txt) = raw("GET", path, null, token)
        return code to runCatching { org.json.JSONArray(txt) }.getOrDefault(org.json.JSONArray())
    }
    private fun raw(method: String, path: String, body: JSONObject?, token: String?): Pair<Int, String> {
        val c = (URL(HS + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 6000; readTimeout = 8000
            setRequestProperty("Content-Type", "application/json")
            token?.let { setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) { doOutput = true; outputStream.use { it.write(body.toString().toByteArray()) } }
        }
        val code = c.responseCode
        val txt = (if (code >= 400) c.errorStream else c.inputStream)?.bufferedReader()?.use { it.readText() } ?: "{}"
        return code to txt
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    private fun hex(bytes: Int) = ByteArray(bytes).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
}
