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

    /** th switch th UI tsts use (ShotsApp): off = evy call fails soft + not 1 request leaves */
    @Test fun offMeansNoRequestAtAll() {
        Community.base = null
        assertFalse(runBlocking { Community.read("t".repeat(32), listOf("p:1")) })
        assertFalse(runBlocking { Community.amen("t".repeat(32)) })
        assertNull(runBlocking { Community.stats(listOf("p:1")) })
        assertTrue(seen.isEmpty())
    }
}
