package de.strix.marxversion

import de.strix.marxversion.data.Community
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/**
 * 👥 th counter client (data/Community.kt) vs a fake server on localhost · review_1225: it hd no tst at all, + th UI tsts
 * talked 2 th LIVE one (Mitlesen = on by dflt) ➡ [Community.base] = th seam: here a fake, i UI tsts null = off
 */
class CommunityTest {
    private lateinit var server: ServerSocket
    private val seen = CopyOnWriteArrayList<Pair<String, String>>()   // request line ➡ body
    @Volatile private var answer = "{}"
    private var was: String? = null

    @Before fun up() {
        was = Community.base
        server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        thread(isDaemon = true) { while (!server.isClosed) runCatching { server.accept().use { handle(it) } } }
        Community.base = "http://127.0.0.1:${server.localPort}/v1"
    }

    @After fun down() { Community.base = was; server.close() }

    private fun handle(sock: Socket) {
        val inp = sock.getInputStream().buffered()
        fun line(): String { val sb = StringBuilder(); while (true) { val b = inp.read(); if (b < 0 || b == '\n'.code) break; if (b != '\r'.code) sb.append(b.toChar()) }; return sb.toString() }
        val first = line()
        var len = 0
        while (true) { val l = line(); if (l.isEmpty()) break; if (l.lowercase().startsWith("content-length:")) len = l.substringAfter(':').trim().toInt() }
        val body = ByteArray(len).also { var n = 0; while (n < len) { val r = inp.read(it, n, len - n); if (r < 0) break; n += r } }
        seen += first to String(body)
        val out = answer.toByteArray()
        sock.getOutputStream().apply {
            write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${out.size}\r\nConnection: close\r\n\r\n".toByteArray())
            write(out); flush()
        }
    }

    @Test fun readSendsTheTokenAndAtMost20Keys() {
        assertTrue(runBlocking { Community.read("t".repeat(32), (1..25).map { Community.pageKey(it) }) })
        val (first, body) = seen.single()
        assertEquals("POST /v1/read HTTP/1.1", first)
        val j = JSONObject(body)
        assertEquals("t".repeat(32), j.getString("token"))
        assertEquals(20, j.getJSONArray("keys").length())
        assertEquals("p:1", j.getJSONArray("keys").getString(0))
    }

    @Test fun amenSendsOnlyTheToken() {
        assertTrue(runBlocking { Community.amen("a".repeat(32)) })
        assertEquals("POST /v1/amen HTTP/1.1", seen.single().first)
        assertEquals(listOf("token"), JSONObject(seen.single().second).keys().asSequence().toList())
    }

    @Test fun statsParses_andGarbageIsNullNotACrash() {
        answer = """{"reads":{"p:247":34,"p:248":1},"amen_today":12,"readers_today":30}"""
        val s = runBlocking { Community.stats(listOf("p:247", "p:248")) }!!
        assertEquals(mapOf("p:247" to 34, "p:248" to 1), s.reads)
        assertEquals(12 to 30, s.amenToday to s.readersToday)
        assertEquals("GET /v1/stats?keys=p%3A247%7Cp%3A248 HTTP/1.1", seen.single().first)
        answer = """{"reads":{"p:247":"lots"}}"""          // a count th is no number
        assertNull(runBlocking { Community.stats(listOf("p:247")) })
        answer = "<html>captive portal</html>"
        assertNull(runBlocking { Community.stats() })
        answer = "{}"                                       // no fields = zeros, still an answer
        assertEquals(Community.Stats(emptyMap(), 0, 0), runBlocking { Community.stats() })
    }

    // ── 📦 #727 PageSeen: 1 call pair per rest, not per page turn · th pause = a gate th tst opens (no real time) ──
    private class Gate { val waits = CopyOnWriteArrayList<kotlinx.coroutines.CompletableDeferred<Unit>>()
        val wait: suspend (Long) -> Unit = { kotlinx.coroutines.CompletableDeferred<Unit>().also { waits += it }.await() }
        fun open() = waits.forEach { it.complete(Unit) } }
    private fun keysOf(body: String) = JSONObject(body).getJSONArray("keys").let { a -> List(a.length()) { a.getString(it) } }

    @Test fun leafingThroughPagesSendsOnePairOfCalls() = runBlocking {
        answer = """{"reads":{"p:10":3,"p:12":7},"amen_today":1,"readers_today":9}"""
        val gate = Gate(); val got = CopyOnWriteArrayList<Map<Int, Int>>()
        val ps = Community.PageSeen(this, { "t".repeat(32) }, { counts, _ -> got += counts }, wait = gate.wait)
        val jobs = listOf(10, 11, 12, 11).map { ps.seen(it) }
        kotlinx.coroutines.yield()
        assertTrue("still leafing ➡ nothing on th wire", seen.isEmpty())
        gate.open(); jobs.forEach { it.join() }
        assertEquals("1 write + 1 read 4 3 pages (was 8 calls)", listOf("POST /v1/read HTTP/1.1", "GET /v1/stats?keys=p%3A10%7Cp%3A11%7Cp%3A12 HTTP/1.1"), seen.map { it.first })
        assertEquals("evy page once, i th order seen", listOf("p:10", "p:11", "p:12"), keysOf(seen[0].second))
        assertEquals("evy page gets its count, unknown = 0", listOf(mapOf(10 to 3, 11 to 0, 12 to 7)), got.toList())
        assertEquals("th 3 replaced pauses were cancelled, th last one sent", listOf(true, true, true, false), jobs.map { it.isCancelled })
    }

    @Test fun aFullBatchGoesAtOnce_theRestWaits() = runBlocking {
        val gate = Gate()
        val ps = Community.PageSeen(this, { "t".repeat(32) }, { _, _ -> }, wait = gate.wait)
        fun posts() = seen.filter { it.first.startsWith("POST") }.map { keysOf(it.second) }
        (1..Community.PageSeen.MAX).map { ps.seen(it) }.last().join()   // th 20th page = full ➡ sent wo th pause
        assertTrue("nobody waited", gate.waits.isEmpty())
        assertEquals(listOf((1..20).map { "p:$it" }), posts())
        val late = listOf(21, 22).map { ps.seen(it) }
        kotlinx.coroutines.yield()
        assertEquals("th nxt 2 wait 4 a rest again", 1, posts().size)
        gate.open(); late.forEach { it.join() }
        assertEquals(listOf("p:21", "p:22"), posts()[1])
    }

    /** 45 pages i 1 burst (a fling through th book): evy page counted once, none left waiting wo a timer */
    @Test fun aBurstOverTheBatchSizeLosesNoPage() = runBlocking {
        val gate = Gate()
        val ps = Community.PageSeen(this, { "t".repeat(32) }, { _, _ -> }, wait = gate.wait)
        val jobs = (1..45).map { ps.seen(it) }
        jobs.forEach { it.join() }
        val posts = seen.filter { it.first.startsWith("POST") }.map { keysOf(it.second) }
        assertEquals("no page lost, none twice", (1..45).map { "p:$it" }, posts.flatten())
        assertEquals("3 writes (20 + 20 + 5), was 45", listOf(20, 20, 5), posts.map { it.size })
    }

    /** a page turn while a batch is on th wire must not cancel it (else: counted on th server, its number nvr shown) */
    @Test fun aTurnDuringTheSendDoesNotLoseTheBatch() = runBlocking {
        answer = """{"reads":{"p:1":5}}"""
        val gate = Gate(); val got = CopyOnWriteArrayList<Map<Int, Int>>()
        val onWire = kotlinx.coroutines.CompletableDeferred<Unit>(); val go = kotlinx.coroutines.CompletableDeferred<Unit>()
        val ps = Community.PageSeen(this, { onWire.complete(Unit); go.await(); "t".repeat(32) }, { counts, _ -> got += counts }, wait = gate.wait)
        val first = ps.seen(1)
        kotlinx.coroutines.yield(); gate.open()
        onWire.await()                 // batch [1] taken, th send hs begun
        val second = ps.seen(2)        // cancels `first`, mid-send
        go.complete(Unit); first.join()
        assertEquals("page 1's count landed anyway", listOf(mapOf(1 to 5)), got.toList())
        kotlinx.coroutines.yield(); gate.open(); second.join()
        assertEquals(listOf(listOf("p:1"), listOf("p:2")), seen.filter { it.first.startsWith("POST") }.map { keysOf(it.second) })
    }

    @Test fun offlineIsQuiet_noCrash_noCounts() = runBlocking {
        Community.base = null
        val gate = Gate(); val got = CopyOnWriteArrayList<Map<Int, Int>>()
        val ps = Community.PageSeen(this, { "t".repeat(32) }, { counts, _ -> got += counts }, wait = gate.wait)
        val j = ps.seen(1); kotlinx.coroutines.yield(); gate.open(); j.join()
        assertTrue(got.isEmpty() && seen.isEmpty())
    }

    /** th switch th UI tsts use (ShotsApp): off = evy call fails soft + not 1 request leaves */
    @Test fun offMeansNoRequestAtAll() {
        Community.base = null
        assertFalse(runBlocking { Community.read("t".repeat(32), listOf("p:1")) })
        assertFalse(runBlocking { Community.amen("t".repeat(32)) })
        assertNull(runBlocking { Community.stats(listOf("p:1")) })
        assertTrue(seen.isEmpty())
    }
}
