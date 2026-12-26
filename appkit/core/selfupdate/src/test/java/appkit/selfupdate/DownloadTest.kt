package appkit.selfupdate

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread
import kotlin.random.Random

/**
 * ⬇️ apk download vs a local server th misbehaves like a real fon link (#597: "DL failed a couple of times, worked once"):
 * cut mid-file (net switch · fon sleep) · stall (dead socket) · 503 · 404 (apk replaced by newer deploys) · server ignores Range.
 * pure JVM: Update.fetch = th seam under Update.download (no Context, no fon) · raw ServerSocket (com.sun httpserver
 * is not on th Android tst classpath) = full control over where th bytes stop
 */
class DownloadTest {
    private val apk = Random(597).nextBytes(1 shl 20)   // 1 MB stand-in 4 a 33 MB apk
    private val hits = AtomicInteger()
    private val ranged = AtomicInteger()   // requests th asked 4 "bytes=N-" w N > 0 = a resume
    private lateinit var part: File
    private val waits = mutableListOf<Long>()
    private lateinit var srv: ServerSocket
    private val routes = mutableMapOf<String, (Socket, Int) -> Unit>()

    /** 1 request per connection ("Connection: close") · handler gets th socket + th Range start */
    @Before fun up() {
        srv = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        thread(isDaemon = true) {
            while (!srv.isClosed) {
                val s = runCatching { srv.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    runCatching {
                        val r = s.getInputStream().bufferedReader()
                        val path = r.readLine().split(" ")[1].removePrefix("/")
                        var range: String? = null
                        while (true) { val h = r.readLine() ?: break; if (h.isEmpty()) break; if (h.startsWith("Range:", true)) range = h.substringAfter(":").trim() }
                        routes.getValue(path)(s, range?.removePrefix("bytes=")?.substringBefore("-")?.toIntOrNull() ?: 0)
                    }
                    runCatching { s.close() }
                }
            }
        }
        part = File.createTempFile("apk", ".part").apply { delete(); deleteOnExit() }
    }

    @After fun down() { Update.stop(); srv.close(); part.delete() }

    private fun url(p: String) = "http://127.0.0.1:${srv.localPort}/$p"

    private fun Socket.head(code: Int, len: Long, vararg extra: String) {
        val msg = mapOf(200 to "OK", 206 to "Partial Content", 404 to "Not Found", 503 to "Service Unavailable")[code] ?: "X"
        val h = buildString {
            append("HTTP/1.1 $code $msg\r\nConnection: close\r\n")
            if (len >= 0) append("Content-Length: $len\r\n")
            extra.forEach { append(it).append("\r\n") }
            append("\r\n")
        }
        getOutputStream().write(h.toByteArray()); getOutputStream().flush()
    }

    /** apk headers fr `from` (206 + Content-Range when > 0) · body up 2 `at` · then th socket closes */
    private fun Socket.send(from: Int, at: Int = apk.size) {
        if (from > 0) head(206, (apk.size - from).toLong(), "Content-Range: bytes $from-${apk.size - 1}/${apk.size}")
        else head(200, apk.size.toLong())
        getOutputStream().write(apk, from, at - from); getOutputStream().flush()
    }

    /** serve th apk · `range` = honour "Range: bytes=N-" · `misbehave(hit, from, sock)` = true ➡ handled (cut / stall / error) */
    private fun route(p: String, range: Boolean = true, misbehave: (Int, Int, Socket) -> Boolean = { _, _, _ -> false }) {
        routes[p] = { s, asked ->
            val n = hits.incrementAndGet()
            val from = if (range) asked else 0
            if (from > 0) ranged.incrementAndGet()
            if (!misbehave(n, from, s)) s.send(from)
        }
    }

    private fun get(p: String, tries: Int = 5) = Update.fetch(url(p), part, tries = tries, readMs = 400, pause = { waits += it })

    /** omm #732: full phone = "storage full", not "connection lost" · 1. th folder can't even be made · 2. a real ENOSPC on write (/dev/full) */
    @Test fun fullDiskIsNamed() = runBlocking {
        val blocked = File.createTempFile("nodir", null).apply { deleteOnExit() }   // a file where th folder shd be ➡ mkdirs fails
        try { Update.fetchApk(File(blocked, "update"), Update.Latest("9.9.9", 9, apk = "a.apk")); fail("no folder, no error") }
        catch (e: Update.DownloadFailed) { assertEquals(Update.Why.SPACE, e.why) }
        route("ok")
        try { Update.fetch(url("ok"), File("/dev/full"), tries = 3, readMs = 400, pause = { waits += it }); fail("wrote 2 a full disk") }
        catch (e: Update.DownloadFailed) { assertEquals(Update.Why.SPACE, e.why) }
        assertEquals("no retry", 1, hits.get())
    }

    @Test fun plainDownloadIsExact() {
        route("ok")
        val seen = mutableListOf<Update.Dl>()
        Update.fetch(url("ok"), part, progress = { seen += it })
        assertArrayEquals(apk, part.readBytes())
        assertEquals(apk.size.toLong(), seen.last().done)
        assertEquals(apk.size.toLong(), seen.last().total)
        assertEquals(1f, seen.last().frac, 0f)
    }

    /** 🐛 #597 main cause: link drops mid-file ➡ old code = 1 try, file cut short ➡ fail. now: retry + resume fr th byte it hd */
    @Test fun cutMidFileResumes() {
        route("cut") { n, from, s -> if (n <= 2) { s.send(from, from + 300_000); true } else false }
        get("cut")
        assertArrayEquals(apk, part.readBytes())
        assertEquals(3, hits.get())
        assertEquals("2nd + 3rd ask resume, not restart", 2, ranged.get())
    }

    /** dead socket (fon sleep, captive wifi): bytes stop, no FIN ➡ read timeout ➡ retry */
    @Test fun stallRetries() {
        route("stall") { n, _, s ->
            if (n == 1) { s.head(200, apk.size.toLong()); s.getOutputStream().write(apk, 0, 1000); s.getOutputStream().flush(); Thread.sleep(1500); true }
            else false
        }
        get("stall")
        assertArrayEquals(apk, part.readBytes())
    }

    @Test fun serverHiccupRetries() {
        route("503") { n, _, s -> if (n == 1) { s.head(503, 0); true } else false }
        get("503")
        assertArrayEquals(apk, part.readBytes())
        assertEquals(1, waits.size)
    }

    /** a server th ignores Range answers 200 + th whole file ➡ start over, nvr glue it behind th old part */
    @Test fun noRangeSupportRestartsClean() {
        route("norange", range = false) { n, from, s -> if (n == 1) { s.send(from, 300_000); true } else false }
        get("norange")
        assertArrayEquals(apk, part.readBytes())
    }

    /** 404 = gone (3 newer deploys pushed it out) ➡ no retry storm, Why.GONE so download() can re-read version.json */
    @Test fun goneIsNotRetried() {
        route("gone") { _, _, s -> s.head(404, 0); true }
        try { get("gone"); fail("404 must throw") } catch (e: Update.DownloadFailed) { assertEquals(Update.Why.GONE, e.why) }
        assertEquals(1, hits.get())
    }

    /** link nvr comes back ➡ gives up aftr `tries`, Why.OFFLINE, th part stays (nxt tap resumes) */
    @Test fun givesUpAsOfflineAndKeepsThePart() {
        route("dead") { _, from, s -> s.send(from, minOf(apk.size - 1, from + 100_000)); true }
        try { get("dead", tries = 3); fail("must give up") } catch (e: Update.DownloadFailed) { assertEquals(Update.Why.OFFLINE, e.why) }
        assertEquals(3, hits.get())
        assertEquals(300_000L, part.length())
        assertEquals(2, waits.size)
        assertTrue("backoff grows", waits[1] > waits[0])
    }

    /** server closes cleanly but short (no error, just fewer bytes) ➡ caught by th length ck, nvr handed 2 th installer */
    @Test fun shortBodyIsNeverSuccess() {
        route("short") { n, from, s -> if (n == 1) { s.send(from, 500_000); true } else false }
        get("short")
        assertArrayEquals(apk, part.readBytes())
    }

    @Test fun cancelStops() {
        route("ok")
        var calls = 0
        try { Update.fetch(url("ok"), part, alive = { ++calls < 3 }); fail("must stop") }
        catch (e: kotlinx.coroutines.CancellationException) { assertFalse(part.length() >= apk.size) }
    }

    // ── fetchApk: th dir · sha · 404 re-read · 1 at a ti ──

    private val sha = Update.hex(java.security.MessageDigest.getInstance("SHA-256").digest(apk))
    private fun dir() = kotlin.io.path.createTempDirectory("upd").toFile().apply { deleteOnExit() }
    private fun cfg() = Update.init(UpdateConfig(web = url(""), versionCode = 1, versionName = "1", dev = false, appName = "App", icon = 0,
        worker = SelfUpdateWorker::class.java, openUpdate = { android.content.Intent() }, openApp = { android.content.Intent() }))
    private fun text(p: String, body: String) { routes[p] = { s, _ -> val b = body.toByteArray(); s.head(200, b.size.toLong()); s.getOutputStream().write(b) } }
    private fun l(apk: String, sha: String? = this.sha) = Update.Latest("1", 1, apk, sha)

    /** 3 newer deploys pushed our build off th server (apptool keeps 3) ➡ read version.json again, take th current one */
    @Test fun goneReReadsVersionJson() = runBlocking {
        cfg(); route("a-1.apk") { _, _, s -> s.head(404, 0); true }; route("a-2.apk")
        text("version.json", """{"version":"2","code":2,"apk":"a-2.apk","sha256":"$sha"}""")
        val f = Update.fetchApk(dir(), l("a-1.apk"))
        assertEquals("a-2.apk", f.name)
        assertArrayEquals(apk, f.readBytes())
    }

    /** a part left fr an oth upload under th same name ➡ sha fails aftr th resume ➡ 1 fresh go, not an error */
    @Test fun badResumedPartGoesFreshOnce() = runBlocking {
        cfg(); route("a-1.apk")
        val d = dir(); File(d, "a-1.apk.part").writeBytes(Random(1).nextBytes(300_000)); File(d, "old-0.apk").writeText("x")
        val f = Update.fetchApk(d, l("a-1.apk"))
        assertArrayEquals(apk, f.readBytes())
        assertEquals("1 resume + 1 fresh", 2, hits.get())
        assertEquals("older builds + part cleared", listOf("a-1.apk"), d.list()!!.toList())
    }

    @Test fun freshShaMismatchIsChecksum() = runBlocking {
        cfg(); route("a-1.apk"); val d = dir()
        try { Update.fetchApk(d, l("a-1.apk", sha = "00")); fail("must throw") } catch (e: Update.DownloadFailed) { assertEquals(Update.Why.CHECKSUM, e.why) }
        assertEquals("no bad file left", 0, d.list()!!.size)
    }

    /** 2nd tap / bg worker while th dialog downloads ➡ waits, then gets th same file: 1 GET, no clobbered file */
    @Test fun twoAtOnceIsOneDownload() = runBlocking {
        cfg(); route("a-1.apk"); val d = dir()
        val fs = listOf(async(Dispatchers.IO) { Update.fetchApk(d, l("a-1.apk")) }, async(Dispatchers.IO) { Update.fetchApk(d, l("a-1.apk")) }).awaitAll()
        assertEquals(fs[0], fs[1]); assertArrayEquals(apk, fs[0].readBytes())
        assertEquals(1, hits.get())
        Update.fetchApk(d, l("a-1.apk")); assertEquals("alr there ➡ instant", 1, hits.get())
    }

    @Test fun noApkIsClear() = runBlocking {
        cfg()
        try { Update.fetchApk(dir(), Update.Latest("1", 1)); fail("must throw") } catch (e: Update.DownloadFailed) { assertEquals(Update.Why.NO_APK, e.why) }
    }

    // ── start / stop / load = wh th app's dialog draws ──

    /** apk in 64 KB bits, 20 ms apart (~0.3 s) ➡ time 2 stop it mid-way */
    private fun slow(p: String) { routes[p] = { s, _ -> hits.incrementAndGet(); s.head(200, apk.size.toLong())
        for (i in apk.indices step 65_536) { s.getOutputStream().write(apk, i, minOf(65_536, apk.size - i)); s.getOutputStream().flush(); Thread.sleep(20) } } }
    private fun until(what: String, ok: () -> Boolean) { val end = System.currentTimeMillis() + 5000
        while (!ok()) { if (System.currentTimeMillis() > end) fail("timeout: $what, load = ${Update.load.value}"); Thread.sleep(5) } }

    @Test fun startEndsReady() {
        cfg(); slow("a-1.apk"); val d = dir()
        Update.start(d, l("a-1.apk")); Update.start(d, l("a-1.apk"))   // 2nd tap while running = nothing
        until("ready") { Update.load.value is Update.Load.Ready }
        assertArrayEquals(apk, (Update.load.value as Update.Load.Ready).apk.readBytes())
        assertEquals(1, hits.get())
    }

    /** 🦊 race: "Later" mid-read ➡ th nxt progress tick must not put Running back (frozen bar) */
    @Test fun stopMidwayStaysIdle() {
        cfg(); slow("a-1.apk")
        Update.start(dir(), l("a-1.apk"))
        until("bytes flowing") { (Update.load.value as? Update.Load.Running)?.dl?.done ?: 0 > 0 }
        Update.stop()
        Thread.sleep(500)   // th server keeps sending ~0.3 s ➡ ticks would land i here
        assertEquals(Update.Load.Idle, Update.load.value)
    }

    @Test fun failureEndsFailedWithWhy() {
        cfg(); route("a-1.apk") { _, _, s -> s.head(404, 0); true }
        text("version.json", """{"version":"1","code":1,"apk":"a-1.apk","sha256":"$sha"}""")   // re-read = same build ➡ still gone
        Update.start(dir(), l("a-1.apk"))
        until("failed") { Update.load.value is Update.Load.Failed }
        assertEquals(Update.Load.Failed(Update.Why.GONE), Update.load.value)
    }

    // ── wh th usr sees ──

    @Test fun etaFromSpeed() {
        assertEquals(-1, Update.eta(done = 0, total = 100, bytes = 0, nanos = 0))                                       // no speed yet
        assertEquals(10, Update.eta(done = 10_000_000, total = 20_000_000, bytes = 2_000_000, nanos = 2_000_000_000))  // 1 MB/s, 10 MB left
        assertEquals(-1, Update.eta(done = 5, total = -1, bytes = 5, nanos = 2_000_000_000))                           // size unknown
    }

    @Test fun progressLine() {
        assertEquals("12 / 33 MB · ~40 s left", Update.progressText(Update.Dl(12L shl 20, 33L shl 20, 40), de = false))
        assertEquals("12 / 33 MB · noch ~2 min", Update.progressText(Update.Dl(12L shl 20, 33L shl 20, 100), de = true))
        assertEquals("12 MB", Update.progressText(Update.Dl(12L shl 20, -1, -1), de = false))
        assertEquals("12 / 33 MB", Update.progressText(Update.Dl(12L shl 20, 33L shl 20, -1), de = false))
    }

    @Test fun everyFailureHasAClearLine() {
        for (w in Update.Why.entries) for (de in listOf(true, false)) assertTrue("$w $de", Update.failText(w, de).isNotBlank())
        assertTrue(Update.failText(Update.Why.OFFLINE, de = false).contains("Retry"))
    }
}
