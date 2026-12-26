package de.strix.marxversion.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 👥 "Mitlesen" = th community counter (server/omm_api.py on th VPS, behind Caddy).
 * Alw on since QA r5 (D-020: th ⚙️ switch is gone · this line said "switch off anytime" til #727). Sends: a random token that changes daily + page keys.
 * Evy call fails soft (null / false) ➡ offline o server down = th counters just don't show.
 * HttpURLConnection = no extra library 4 3 tiny JSON calls.
 */
object Community {
    const val BASE = "https://scagent.de/omm/api/v1"
    /** where th calls go · null = off: evy call fails soft wo touching th net · th app nvr sets it
     *  review_1225: UI tsts ran w Mitlesen on (th dflt) ➡ evy local + CI run posted page reads 2 th LIVE counter ➡ ShotsApp sets null */
    @Volatile var base: String? = BASE

    data class Stats(val reads: Map<String, Int>, val amenToday: Int, val readersToday: Int)

    /** key 4 a MEW page (book reader) */
    fun pageKey(page: Int) = "p:$page"

    suspend fun read(token: String, keys: List<String>): Boolean =
        post("/read", JSONObject().put("token", token).put("keys", JSONArray(keys.take(20))))

    suspend fun amen(token: String): Boolean = post("/amen", JSONObject().put("token", token))

    suspend fun stats(keys: List<String> = emptyList()): Stats? = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode(keys.take(20).joinToString("|"), "UTF-8")
            val c = open("/stats?keys=$q")
            c.inputStream.bufferedReader().use { r ->
                val o = JSONObject(r.readText())
                val reads = o.optJSONObject("reads")
                Stats(
                    reads = reads?.keys()?.asSequence()?.associateWith { reads.getInt(it) } ?: emptyMap(),
                    amenToday = o.optInt("amen_today"), readersToday = o.optInt("readers_today"),
                )
            }
        }.getOrNull()
    }

    /**
     * 📦 #727 (review_1225 "2 HTTPS calls per page turn, no debounce"): leafing through 30 pages = 60 calls, each its own
     * TLS handshake on mobile data ➡ pages collect til th reader rests on one ([quietMs]) o [MAX] wait ➡ 1 `/read` + 1 `/stats`
     * 4 all o them (th API takes 20 keys a call) · a page turn while a batch is on th wire nvr cancels it (its counts still land)
     * `wait` = th pause (tsts hand in their own, no real time) · `got(page ➡ count, stats)` runs on th scope's thread
     */
    class PageSeen(
        private val scope: kotlinx.coroutines.CoroutineScope,
        private val token: suspend () -> String,
        private val got: (Map<Int, Int>, Stats) -> Unit,
        private val quietMs: Long = 1500,
        private val wait: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
    ) {
        companion object { const val MAX = 20 }
        private val pending = LinkedHashSet<Int>()
        private var timer: kotlinx.coroutines.Job? = null

        /** th job th sends this page's batch (o th one th replaced it) */
        fun seen(page: Int): kotlinx.coroutines.Job = synchronized(pending) {
            pending += page
            val full = pending.size >= MAX
            timer?.cancel()   // only its pause can be cancelled, th send below can't
            scope.launch {
                if (!full) wait(quietMs)
                withContext(kotlinx.coroutines.NonCancellable) { while (flush()) { /* > MAX pages waited ➡ th rest right aftr */ } }
            }.also { timer = it }
        }

        /** sends ≤ MAX waiting pages · true = more r still waiting */
        private suspend fun flush(): Boolean {
            val (batch, more) = synchronized(pending) { pending.take(MAX).also { pending.removeAll(it.toSet()) } to pending.isNotEmpty() }
            if (batch.isEmpty()) return false
            val keys = batch.map { pageKey(it) }
            read(token(), keys)
            stats(keys)?.let { s -> got(batch.associateWith { s.reads[pageKey(it)] ?: 0 }, s) }
            return more
        }
    }

    private suspend fun post(path: String, body: JSONObject): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val c = open(path).apply {
                requestMethod = "POST"; doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            c.responseCode == 200
        }.getOrDefault(false)
    }

    private fun open(path: String) = (URL((base ?: throw java.io.IOException("community off")) + path).openConnection() as HttpURLConnection).apply {
        connectTimeout = 4000; readTimeout = 4000
    }
}
