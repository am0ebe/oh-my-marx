package de.strix.marxversion

import de.strix.marxversion.data.VoicePacks
import de.strix.marxversion.data.installZip
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/**
 * 🛡️ #727 (review_1225 "pack download: no size cap"): `VoicePacks.httpTo` = th 1 download evy audio pack + 🎧 chapter takes
 * vs a real local http server th lies about its size o nvr stops · rule: nvr more than th cap on th disk, old pack stays
 */
class PackDownloadCapTest {
    private lateinit var base: File
    private lateinit var server: ServerSocket
    /** per tst: (response head wo th blank line, body chunks · null = endless zeros) */
    private var reply: Pair<String, Sequence<ByteArray>> = "HTTP/1.1 404 X" to emptySequence()
    private val url get() = "http://127.0.0.1:${server.localPort}/de.zip"
    private val cap = 100_000L

    @Before fun up() {
        base = java.nio.file.Files.createTempDirectory("dl").toFile()
        server = ServerSocket(0, 10, InetAddress.getLoopbackAddress())
        thread(isDaemon = true) { while (!server.isClosed) runCatching { server.accept().use { s ->
            val inp = s.getInputStream(); var last4 = 0
            while (last4 != 0x0d0a0d0a) { val b = inp.read(); if (b < 0) break; last4 = (last4 shl 8) or b }   // eat th request head
            val out = s.getOutputStream()
            out.write((reply.first + "\r\nConnection: close\r\n\r\n").toByteArray())
            for (chunk in reply.second) out.write(chunk)   // th client hanging up ends this w an IOException = fine
            out.flush()
        } } }
    }
    @After fun down() { server.close(); base.deleteRecursively() }

    private val endless = generateSequence { ByteArray(8192) }
    private fun fetch(to: File = File(base, "x.dl")): Pair<Throwable?, File> =
        runCatching { VoicePacks.httpTo(url, to, cap) {} }.exceptionOrNull() to to

    @Test fun aFileUnderTheCapArrivesWhole() {
        val body = ByteArray(50_000) { (it % 251).toByte() }
        reply = "HTTP/1.1 200 OK\r\nContent-Length: ${body.size}" to sequenceOf(body)
        var last = 0f
        val to = File(base, "x.dl")
        VoicePacks.httpTo(url, to, cap) { last = it }
        assertArrayEquals(body, to.readBytes())
        assertEquals("progress ends at 1", 1f, last, 0.001f)
    }

    @Test fun aSaidLengthOverTheCapIsRefusedBeforeAByteLands() {
        reply = "HTTP/1.1 200 OK\r\nContent-Length: ${cap + 1}" to endless.take(100)
        val (err, to) = fetch()
        assertTrue("$err", err is IOException && "too big" in err.message!!)
        assertFalse("nothing written", to.exists() && to.length() > 0)
    }

    @Test fun noLengthAndNoEnd_isCutAtTheCap() {
        reply = "HTTP/1.1 200 OK" to endless   // close-delimited body th nvr closes
        val (err, to) = fetch()
        assertTrue("$err", err is IOException && "too big" in err.message!!)
        assertTrue("on disk ≤ cap (${to.length()})", to.length() <= cap)
    }

    @Test fun exactlyTheCapIsFine() {
        reply = "HTTP/1.1 200 OK\r\nContent-Length: $cap" to sequenceOf(ByteArray(cap.toInt()))
        val (err, to) = fetch()
        assertEquals(null, err); assertEquals(cap, to.length())
    }

    @Test fun aServerErrorIsNotAFile() {
        reply = "HTTP/1.1 502 Bad Gateway\r\nContent-Length: 5" to sequenceOf("oops!".toByteArray())
        val (err, to) = fetch()
        assertTrue("$err", err is IOException && "502" in err.message!!)
        assertFalse(to.exists())
    }

    /** through th real door: an endless download ➡ th install says no, th old pack stays, no part file left */
    @Test fun anEndlessDownloadKeepsTheOldPack_noLeftovers() {
        val root = File(base, "packs"); File(root, "de").apply { mkdirs(); File(this, "index.json").writeText("OLD") }
        reply = "HTTP/1.1 200 OK" to endless
        val ok = installZip(root, "de", url, "0".repeat(64), { u, f, p -> VoicePacks.httpTo(u, f, cap, p) }, {}, Any(), { true }, {})
        assertFalse(ok)
        assertEquals("OLD", File(root, "de/index.json").readText())
        assertEquals(listOf("packs/de/index.json"), base.walkTopDown().filter { it.isFile }.map { it.relativeTo(base).path }.toList())
    }
}
