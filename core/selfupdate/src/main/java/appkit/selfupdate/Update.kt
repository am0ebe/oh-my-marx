package appkit.selfupdate

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.work.ListenableWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * ⚙️ evy app-specific bit o th updater · set once i Application.onCreate: `Update.init(UpdateConfig(…))` (b4 schedule())
 *  web        stable channel = `<web>version.json` + th apk next 2 it · DEV app = `<web>dev/` (ends w "/")
 *  dev        this build = th DEV app (applicationId ends ".dev") ➡ own channel
 *  appName    i notifications ("🆕 <appName> 1.2.0 is out")
 *  icon       small notification icon (drawable res of th app)
 *  worker     th app's `class UpdateWorker(c, p) : SelfUpdateWorker(c, p)` · own class name = WorkManager keeps finding it
 *  openUpdate notification tap ➡ th app's update dialog (an Intent 2 its activity) · openApp = aftr a silent update
 *  de / auto  app lang = German? · ⚙️ "update automatically" on? (both: read th app's settings, ≤ 0.5 s)
 *             auto = th STORED toggle, null = usr nvr touched it ➡ autoDefault · app's ⚙️ row: `Update.autoOn(stored)`
 *  autoDefault th toggle's dflt (omm D-083 @1126: OFF, was ON D-078) · a usr who set it ON/OFF keeps it
 *  onReplaced extra work aftr evy self-update (MY_PACKAGE_REPLACED), b4 th "installed ✔️" notification
 *  prefs/work/sessionName = storage names · keep them once shipped (renaming = lost nag state + a 2nd periodic job)
 */
class UpdateConfig(
    val web: String,
    val versionCode: Int,
    val versionName: String,
    val dev: Boolean,
    val appName: String,
    val icon: Int,
    val worker: Class<out ListenableWorker>,
    val openUpdate: (Context) -> Intent,
    val openApp: (Context) -> Intent,
    val de: (Context) -> Boolean = { false },
    val auto: (Context) -> Boolean? = { null },
    val onReplaced: (Context) -> Unit = {},
    val prefs: String = "selfupdate",
    val work: String = "selfupdate",
    val sessionName: String = "update.apk",
    val autoDefault: Boolean = Update.AUTO_DEFAULT,
)

/**
 * 🆕 self-update 4 ppl who installed th APK by hand (outside a store).
 *  1) version.json next 2 th download page (apptool writes it on evy deploy/ship: version · code · apk · sha256)
 *     stable app ➡ <web>/version.json · DEV app (.dev) ➡ <web>/dev/version.json = th channel it came from
 *  2) checked on app start (th app's banner) + ~daily i th background (SelfUpdateWorker)
 *  3) download (sha256 checked) + PackageInstaller
 *     session: 1st ti 1 confirm, then WE r installer o record ➡ Android 12+ installs silently
 *     same signing key ➡ installs over th old app, data stays
 * Skipped when an app store installed us (it updates th app itself).
 * Fails soft evywhere: offline / garbage / 404 = no update, nvr a crash.
 */
object Update {
    private lateinit var cfg: UpdateConfig
    fun init(c: UpdateConfig) { cfg = c }
    val config: UpdateConfig get() = cfg

    /** ⚙️ "update automatically" dflt 4 evy app (omm D-083 @1126: OFF · silent install failed on GrapheneOS, banner ➡ Install = th main path) */
    const val AUTO_DEFAULT = false
    /** stored toggle ➡ effective · null = nvr touched ➡ th app's autoDefault (o AUTO_DEFAULT b4 init) */
    fun autoOn(stored: Boolean?): Boolean = stored ?: if (::cfg.isInitialized) cfg.autoDefault else AUTO_DEFAULT

    val page get() = cfg.web

    /** 🧪 DEV app = own channel (dev builds on <web>/dev/) */
    val DEV get() = cfg.dev

    /** where this app's channel lives (version.json + th apk) */
    fun base(dev: Boolean = DEV) = if (dev) cfg.web + "dev/" else cfg.web

    data class Latest(val version: String, val code: Int, val apk: String? = null, val sha256: String? = null)

    /** app stores th update th app by themselves, nothing 2 do (F-Droid · Neo Store · Droid-ify · Aurora · Play) */
    private val STORES = listOf("org.fdroid.", "com.machiav3lli.fdroid", "com.looker.droidify", "com.aurora.store", "com.android.vending")

    /**
     * who brings th next version:
     *  SELF = browser / file manager / adb / any non-store installer / our own earlier self-update ➡ we download + install (silent once we're installer)
     *  STORE = a store ➡ nothing
     */
    enum class Via { SELF, STORE }

    /** 🧪 seam */
    fun via(installer: String?): Via = when {
        installer == null -> Via.SELF
        STORES.any { installer.startsWith(it) } -> Via.STORE
        else -> Via.SELF
    }

    /** installer o record (null = adb / unknown) */
    fun installer(ctx: Context): String? = runCatching {
        if (Build.VERSION.SDK_INT >= 30) ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName
        else @Suppress("DEPRECATION") ctx.packageManager.getInstallerPackageName(ctx.packageName)
    }.getOrNull()

    fun via(ctx: Context) = via(installer(ctx))

    /** banner / notification makes sense unless a store handles it */
    fun wanted(ctx: Context): Boolean = via(ctx) != Via.STORE

    /** 🤫 Android 12+ installs w/o asking only if WE r th installer o record (= aft our 1st, confirmed self-update) */
    fun silentOk(installer: String?, me: String, sdk: Int) = sdk >= 31 && installer == me
    fun silentOk(ctx: Context) = silentOk(installer(ctx), ctx.packageName, Build.VERSION.SDK_INT)

    /** 🧪 DEV app only: newest build on <web>/dev/ (null = offline / not DEV) · th app can say honestly if it's stale */
    suspend fun devLatest(): Latest? = withContext(Dispatchers.IO) {
        if (!DEV) return@withContext null
        runCatching { parse(fetchText(base(true) + "version.json")) }.getOrNull()
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000; readTimeout = 15000
        setRequestProperty("Cache-Control", "no-cache")
    }

    fun fetchText(url: String): String = open(url).inputStream.bufferedReader().use { it.readText() }

    /** ❌ last install failure (InstallReceiver) ➡ th app's update dialog shows it + th web fallback */
    val installError = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /**
     * y Android refused th install (adr D-010: "internet?" on a wrong signing key sent ppl i2 a loop th can't end)
     *  KEY = th new file is signed w anoth key than th installed app ➡ no retry, no web page helps · SPACE · ABORTED = usr said no ·
     *  BLOCKED = th phone / its policy · BROKEN = not a valid apk · OTHER
     */
    enum class Refused { KEY, SPACE, ABORTED, BLOCKED, BROKEN, OTHER }

    /** 🧪 seam: [installError] ("<Android's text> (<status>)") ➡ y · KEY by Android's text only: status 5 (conflict) hs oth causes
     *  too, + th KEY advice is a big one */
    fun refused(err: String): Refused {
        val st = Regex("""\((-?\d+)\)\s*$""").find(err)?.groupValues?.get(1)?.toIntOrNull()
        return when {
            "UPDATE_INCOMPATIBLE" in err || err.contains("signatures do not match", true) || err.contains("inconsistent certificates", true) -> Refused.KEY
            st == PackageInstaller.STATUS_FAILURE_STORAGE || "INSUFFICIENT_STORAGE" in err -> Refused.SPACE
            st == PackageInstaller.STATUS_FAILURE_ABORTED -> Refused.ABORTED
            st == PackageInstaller.STATUS_FAILURE_BLOCKED -> Refused.BLOCKED
            st == PackageInstaller.STATUS_FAILURE_INVALID -> Refused.BROKEN
            else -> Refused.OTHER
        }
    }

    /** wh happened + wh 2 do · KEY: th old app goes on working w its data ➡ no hurry · an app w sth 2 save puts a save button next 2 it */
    fun refusedText(r: Refused, de: Boolean): String = when (r) {
        Refused.KEY -> if (de) "Die neue Version ist mit einem anderen Schlüssel signiert, deshalb installiert Android sie nicht über diese. Unser Fehler, nicht dein Internet. Diese App läuft weiter. Trotzdem wechseln: erst deine Daten sichern (Deinstallieren löscht sie), dann deinstallieren und von der Webseite installieren."
            else "The new version is signed with another key, so Android won't put it over this one. Our mistake, not your internet. This app keeps working. To switch anyway: save your data first (uninstalling deletes it), then uninstall and install from the web page."
        Refused.SPACE -> failText(Why.SPACE, de)
        Refused.ABORTED -> if (de) "Installation abgebrochen — „Installieren“ fragt nochmal." else "Install cancelled — Install asks again."
        Refused.BLOCKED -> if (de) "Dein Handy hat die Installation blockiert — hol sie auf der Webseite." else "Your phone blocked the install — get it on the web page."
        Refused.BROKEN -> if (de) "Android nimmt die Datei nicht an — hol sie auf der Webseite." else "Android doesn't accept the file — get it on the web page."
        Refused.OTHER -> if (de) "Android hat die Installation abgelehnt — hol sie auf der Webseite." else "Android refused the install — get it on the web page."
    }

    /** 🔑 1st 8 chars o th signing cert's sha256 · no apk = th installed app · null = can't tell (not signed / broken file)
     *  same 8 chars on th download page ➡ 2 numbers side by side say if Android will take th update */
    fun key8(ctx: Context, apk: File? = null): String? = runCatching {
        val pm = ctx.packageManager
        fun info(flag: Int) = if (apk == null) pm.getPackageInfo(ctx.packageName, flag) else pm.getPackageArchiveInfo(apk.path, flag)
        val sig = (if (Build.VERSION.SDK_INT >= 28) info(PackageManager.GET_SIGNING_CERTIFICATES)?.signingInfo?.apkContentsSigners?.firstOrNull() else null)
            ?: @Suppress("DEPRECATION") info(PackageManager.GET_SIGNATURES)?.signatures?.firstOrNull()
        sig?.let { hex(MessageDigest.getInstance("SHA-256").digest(it.toByteArray())).take(8) }
    }.getOrNull()

    /** 🔎 1 screenshot = diagnosis: both versions + keys · Android's own words + code · phone's Android + who installed us
     *  plain technical lines, not translated (4 a bug report) · no names, no ids */
    fun details(ctx: Context, l: Latest?, apk: File?, err: String?): String =
        details(cfg.versionName, cfg.versionCode, key8(ctx), l, apk?.let { key8(ctx, it) }, err, "${Build.VERSION.RELEASE} (${Build.VERSION.SDK_INT}) ${Build.DISPLAY}", installer(ctx),
            "reason ${err?.let { refused(it) } ?: "-"} · ${ctx.packageName} · profile ${android.os.Process.myUid() / 100_000}")   // profile 0 = th owner, else a 2nd user / Private Space

    /** 🧪 seam · `last` = 1 more line (reason code · app id · profile) */
    fun details(version: String, code: Int, key: String?, l: Latest?, newKey: String?, err: String?, android: String, installer: String?, last: String? = null): String = listOfNotNull(
        "installed $version ($code) · key ${key ?: "?"}",
        l?.let { "new ${it.version} (${it.code}) · key ${newKey ?: "?"}" + if (key != null && newKey != null) (if (key == newKey) " = same" else " ≠ other key") else "" },
        err?.trim()?.ifBlank { null },
        "Android $android · installer ${installer ?: "-"}",
        last,
    ).joinToString("\n")

    /** 🌐 th channel's page + wh is installed, behind `#` (a browser nvr sends th part 2 th server) ➡ th page compares th keys */
    fun pageWithInstalled(ctx: Context): String = pageWithInstalled(base(), cfg.versionName, key8(ctx))
    fun pageWithInstalled(page: String, version: String, key: String?): String = page + "#v=" + version + (key?.let { "&k=$it" } ?: "")

    /** 🧪 seam (JVM-testable, kotlinx json: org.json is stubbed in unit tests) · throws on garbage / missing version */
    fun parse(text: String): Latest {
        val o = Json.parseToJsonElement(text).jsonObject
        fun str(k: String) = o[k]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
        return Latest(o.getValue("version").jsonPrimitive.content, o["code"]?.jsonPrimitive?.intOrNull ?: 0,
            str("apk")?.takeIf { safeName(it) }, str("sha256")?.lowercase())
    }

    /** apk = a plain file name next 2 version.json (no path, no scheme) ➡ a tampered json can't point us elsewhere */
    fun safeName(apk: String) = Regex("[A-Za-z0-9._+-]+\\.apk").matches(apk)

    /** 🧪 seam: newer than `installed` ➡ Latest · older / equal / garbage / fetch throws (offline) ➡ null */
    fun newer(installed: Int, get: () -> String): Latest? =
        runCatching { parse(get()).takeIf { it.code > installed } }.getOrNull()

    /** newer than what's installed ➡ Latest, else null · `get` = 🧪 fake version.json i tests */
    suspend fun check(ctx: Context, get: (String) -> String = ::fetchText): Latest? = withContext(Dispatchers.IO) {
        if (!wanted(ctx)) return@withContext null
        newer(cfg.versionCode) { get(base() + "version.json") }
    }

    /** 🔄 app back on screen / update dialog opened ➡ ask again: `known` = th offer shown so far · server answered ➡ its word counts
     *  (a newer build · nothing newer = th offer was taken back) · no answer (offline, garbage) ➡ keep `known` */
    suspend fun refresh(ctx: Context, known: Latest?, get: (String) -> String = ::fetchText): Latest? = withContext(Dispatchers.IO) {
        if (!wanted(ctx)) null else refreshed(cfg.versionCode, known) { get(base() + "version.json") }
    }
    /** 🧪 seam */
    fun refreshed(installed: Int, known: Latest?, get: () -> String): Latest? =
        runCatching { parse(get()) }.fold({ l -> l.takeIf { it.code > installed } }, { known })

    /** 🔔 bg nag rule: a NEW version ➡ notify now · same version still not installed ➡ again evy RENAG days (not daily spam) */
    const val RENAG = 2
    fun shouldNotify(code: Int, lastCode: Int, lastDay: Long, today: Long) = code != lastCode || today - lastDay >= RENAG

    // ── download + install ──

    fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    fun sha256(f: File): String = MessageDigest.getInstance("SHA-256").let { md ->
        f.inputStream().use { s -> val buf = ByteArray(1 shl 16); while (true) { val n = s.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        hex(md.digest())
    }

    // ── ⬇️ download (#597 @1211): 1 plain GET wo retry = a 33 MB apk over a fon link failed on evy net switch / stall /
    //    503 + a cut-short body counted as done ➡ now: retry w backoff + resume (Range) + length ck + 1 at a ti + state 4 th UI

    /** progress: bytes so far · total (-1 = unknown) · eta s (-1 = not known yet) */
    data class Dl(val done: Long, val total: Long, val etaSec: Int = -1) { val frac get() = if (total > 0) done.toFloat() / total else -1f }

    /** y a download failed ➡ `failText` = th line th usr sees */
    enum class Why { OFFLINE, SERVER, GONE, CHECKSUM, SPACE, NO_APK }
    class DownloadFailed(val why: Why, cause: Throwable? = null) : IOException(why.name + (cause?.message?.let { ": $it" } ?: ""), cause)

    /** tries per download · waits betw = backoff: 1 · 2 · 4 · 8 · 15 s ≈ 30 s ➡ a net switch / short dead zone heals inside it */
    const val TRIES = 6
    fun backoff(n: Int): Long = minOf(15_000L, 1000L shl (n - 1).coerceIn(0, 4))

    /** s left at th speed since this try started (`bytes` i `nanos`) · -1 = size unknown o < 1 s measured */
    fun eta(done: Long, total: Long, bytes: Long, nanos: Long): Int =
        if (total <= 0 || bytes <= 0 || nanos < 1_000_000_000L) -1
        else kotlin.math.ceil((total - done).coerceAtLeast(0) / (bytes / (nanos / 1e9))).toInt()

    /** "12 / 33 MB · ~40 s left" (🦠 rule: progress + ETA) · de = German */
    fun progressText(d: Dl, de: Boolean): String {
        fun mb(b: Long) = (b + (1L shl 19)) shr 20
        if (d.total <= 0) return "${mb(d.done)} MB"
        val left = when {
            d.etaSec < 0 -> return "${mb(d.done)} / ${mb(d.total)} MB"
            d.etaSec < 60 -> "~${d.etaSec} s"
            else -> "~${(d.etaSec + 59) / 60} min"
        }
        return "${mb(d.done)} / ${mb(d.total)} MB · " + if (de) "noch $left" else "$left left"
    }

    /** th 1 line th usr sees on a failed download · Retry/Nochmal = th app's retry button (it resumes) */
    fun failText(w: Why, de: Boolean): String = when (w) {
        Why.OFFLINE -> if (de) "Verbindung weg — „Nochmal“ lädt weiter, wo es war." else "Connection lost — Retry picks up where it stopped."
        Why.SERVER -> if (de) "Server hakt gerade — gleich „Nochmal“." else "Server trouble — Retry in a minute."
        Why.CHECKSUM -> if (de) "Datei kam kaputt an — „Nochmal“ lädt sie neu." else "File arrived damaged — Retry loads it fresh."
        Why.SPACE -> if (de) "Handy-Speicher voll — Platz schaffen, dann „Nochmal“." else "Phone storage full — free some space, then Retry."
        Why.GONE -> if (de) "Datei nicht (mehr) auf dem Server — hol sie auf der Webseite." else "File not on the server (any more) — get it on the web page."
        Why.NO_APK -> if (de) "Keine App-Datei für diese Version — hol sie auf der Webseite." else "No app file for this version — get it on the web page."
    }

    /**
     * 🧪 seam (pure JVM): `url` ➡ `part` · resumes fr `part`'s length (Range) · retries a cut / stall / 5xx `tries` times ·
     * 404 = GONE + full disk = SPACE: no retry · `alive` false ➡ CancellationException · th part stays on fail (nxt call resumes)
     */
    fun fetch(url: String, part: File, tries: Int = TRIES, readMs: Int = 30_000, pause: (Long) -> Unit = Thread::sleep,
              alive: () -> Boolean = { true }, clock: () -> Long = System::nanoTime, progress: (Dl) -> Unit = {}) {
        var why = Why.OFFLINE; var last: Throwable? = null
        for (n in 1..tries) {
            if (n > 1) { pause(backoff(n - 1)); if (!alive()) throw CancellationException("download stopped") }
            try { if (once(url, part, readMs, alive, clock, progress)) return; why = Why.OFFLINE; last = null }
            catch (e: DownloadFailed) { if (e.why == Why.GONE || e.why == Why.SPACE) throw e; why = e.why; last = e }
            catch (e: IOException) {
                if (e.message?.let { "ENOSPC" in it || "No space" in it } == true) throw DownloadFailed(Why.SPACE, e)
                why = Why.OFFLINE; last = e
            }
        }
        throw DownloadFailed(why, last)
    }

    /** 1 GET · true = complete · false = short (link closed early) ➡ caller retries + resumes */
    private fun once(url: String, part: File, readMs: Int, alive: () -> Boolean, clock: () -> Long, progress: (Dl) -> Unit): Boolean {
        val have = if (part.exists()) part.length() else 0L
        val c = open(url).apply {
            connectTimeout = 15_000; readTimeout = readMs
            setRequestProperty("Accept-Encoding", "identity")   // sizes + ranges = th file's bytes, not a gzip stream's
            if (have > 0) setRequestProperty("Range", "bytes=$have-")
        }
        try {
            val range = c.getHeaderField("Content-Range")
            val append = when (val code = c.responseCode) {
                200 -> false                                                     // fresh (o th server ignored Range ➡ start over)
                206 -> range == null || range.startsWith("bytes $have-") || run { part.delete(); return false }
                416 -> { part.delete(); return false }                           // part ≥ file (file changed) ➡ fresh
                404, 410 -> throw DownloadFailed(Why.GONE, IOException("HTTP $code"))
                else -> throw DownloadFailed(Why.SERVER, IOException("HTTP $code"))
            }
            val len = c.contentLengthLong
            val total = if (!append) len else range?.substringAfterLast('/')?.toLongOrNull() ?: if (len >= 0) have + len else -1
            var done = if (append) have else 0L
            var got = 0L; val t0 = clock()
            c.inputStream.use { inp ->
                java.io.FileOutputStream(part, append).use { o ->
                    val buf = ByteArray(1 shl 16)
                    while (true) {
                        if (!alive()) throw CancellationException("download stopped")
                        val k = inp.read(buf); if (k < 0) break
                        o.write(buf, 0, k); done += k; got += k
                        progress(Dl(done, total, eta(done, total, got, clock() - t0)))
                    }
                }
            }
            if (total >= 0 && done > total) { part.delete(); return false }
            return total < 0 || done == total
        } finally { c.disconnect() }
    }

    private val dlLock = Mutex()

    /**
     * ⬇️ th apk ➡ cache/update/<apk> · retry + resume (fetch) · 1 at a ti (bg worker + dialog share th dir) · alr there + sha ok ➡ instant
     * 404 = newer deploys pushed this build off th server (apptool keeps 3) ➡ re-read version.json + take th current one, once
     * wrong sha256 ➡ part gone · 1 fresh go if it was a resume, else DownloadFailed(CHECKSUM) · evy fail = DownloadFailed(why)
     */
    suspend fun fetchApk(ctx: Context, l: Latest, progress: (Dl) -> Unit = {}): File = fetchApk(File(ctx.cacheDir, "update"), l, progress)

    /** 🧪 seam: same, into `dir` (no Context) */
    suspend fun fetchApk(dir: File, l: Latest, progress: (Dl) -> Unit = {}): File = withContext(Dispatchers.IO) {
        dlLock.withLock {
            try { get(dir, l, progress) }
            catch (e: DownloadFailed) {
                if (e.why != Why.GONE) throw e
                val now = runCatching { parse(fetchText(base() + "version.json")) }.getOrNull()
                if (now?.apk == null || now.apk == l.apk) throw e
                get(dir, now, progress)
            }
        }
    }

    private suspend fun get(dir: File, l: Latest, progress: (Dl) -> Unit): File {
        val name = l.apk ?: throw DownloadFailed(Why.NO_APK)
        // full phone: Android empties th cache dir + a new folder can't be made ➡ th open below said ENOENT = "connection lost"
        if (!dir.mkdirs() && !dir.isDirectory) throw DownloadFailed(Why.SPACE)
        val out = File(dir, name); val part = File(dir, "$name.part")
        dir.listFiles()?.forEach { if (it != out && it != part) it.delete() }   // older builds out · this one's part stays = resume
        if (out.exists()) { if (l.sha256 == null || sha256(out) == l.sha256) return out; out.delete() }
        val cc = currentCoroutineContext()
        val resumed = part.length() > 0
        fetch(base() + name, part, alive = { cc.isActive }, progress = progress)
        if (l.sha256 != null && sha256(part) != l.sha256) {
            part.delete()
            if (resumed) return get(dir, l, progress)                          // old part = a dif upload ➡ 1 fresh go
            throw DownloadFailed(Why.CHECKSUM)
        }
        if (!part.renameTo(out)) throw DownloadFailed(Why.SPACE)
        return out
    }

    /** ⬇️ old entry (0.3.x apps): progress 0..1 (-1 = size unknown) · same retry + resume · throws DownloadFailed */
    suspend fun download(ctx: Context, l: Latest, progress: (Float) -> Unit = {}): File = fetchApk(ctx, l) { progress(it.frac) }

    /** 🖼️ download state 4 th app's dialog / card: Idle ➡ Running(bar + ETA) ➡ Ready(apk) o Failed(why ➡ failText + Retry) */
    sealed interface Load {
        data object Idle : Load
        data class Running(val dl: Dl) : Load
        data class Ready(val apk: File) : Load
        data class Failed(val why: Why) : Load
    }
    private val _load = MutableStateFlow<Load>(Load.Idle)
    val load: StateFlow<Load> = _load
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    /**
     * Install / Retry tap ➡ download i th PROCESS scope (not th screen's): closing th dialog, rotating, leaving th app
     * don't kill it · alr running ➡ nothing (no 2nd download) · Retry resumes fr th part
     */
    fun start(ctx: Context, l: Latest) = start(File(ctx.applicationContext.cacheDir, "update"), l)

    /** 🧪 seam: same, into `dir` */
    @Synchronized fun start(dir: File, l: Latest) {
        if (job?.isActive == true) return
        _load.value = Load.Running(Dl(0, -1))
        job = scope.launch {
            // stop() cancels under th same lock ➡ a progress tick aftr it can't put Running back over Idle
            fun put(s: Load) = synchronized(this@Update) { if (isActive) _load.value = s }
            put(try { Load.Ready(fetchApk(dir, l) { put(Load.Running(it)) }) }
                catch (e: CancellationException) { throw e }
                catch (e: DownloadFailed) { Load.Failed(e.why) }
                catch (e: Exception) { Load.Failed(Why.OFFLINE) })
        }
    }

    /** "Later" mid-download ➡ stop (th part stays, nxt start resumes) */
    @Synchronized fun stop() { job?.cancel(); job = null; _load.value = Load.Idle }

    /** th usr must allow "install unknown apps" 4 us once (minSdk 26 = alw asked) */
    fun canInstall(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    /** ⚙️ th system page where th usr allows it (comes back 2 th app aft) */
    fun allowIntent(ctx: Context) = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, ("package:" + ctx.packageName).toUri())

    /**
     * 📦 Android's install dialog 4 th downloaded apk · fallback only · needs th app's FileProvider
     * `${applicationId}.files` w `<cache-path name="update" path="update/" />` (README § adopt)
     */
    fun installIntent(ctx: Context, apk: File): Intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", apk), "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * 📦 install via a PackageInstaller session = WE become th installer o record ➡ nxt update can be silent (Android 12+).
     * `bg` = th worker, no screen 2 show a dialog on ➡ asks 4 a silent install (not eligible ➡ notification) · a TAPPED Install ➡ Android
     * alw shows its question (adr D-015): "no question" was asked 4 on evy tap ➡ fr th 2nd in-app update on = th silent path, th 1 a real
     * phone (GrapheneOS, omm D-083) refused, w no 2nd try · result ➡ InstallReceiver
     */
    fun installSession(ctx: Context, apk: File, bg: Boolean) {
        val pi = ctx.packageManager.packageInstaller
        val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(ctx.packageName)
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(userAction(bg))
        }
        val id = pi.createSession(p)
        pi.openSession(id).use { s ->
            s.openWrite(cfg.sessionName, 0, apk.length()).use { o -> apk.inputStream().use { it.copyTo(o) }; s.fsync(o) }
            val i = Intent(ctx, InstallReceiver::class.java).putExtra(EXTRA_BG, bg)
            // MUTABLE: th system adds status + th confirm intent 2 it (explicit intent ➡ safe)
            s.commit(PendingIntent.getBroadcast(ctx, id, i, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT).intentSender)
        }
    }
    const val EXTRA_BG = "bg"

    /** 🧪 seam: a tap = alw w Android's question · th bg worker = wo, if Android lets us */
    fun userAction(bg: Boolean): Int =
        if (bg) PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED else PackageInstaller.SessionParams.USER_ACTION_REQUIRED

    // ── ✔️ "update worked: 1.2.4 ➡ 1.2.5" (adr D-015) ──

    /** app start (Application.onCreate, aftr init): notes which version runs ➡ th nxt one knows where it came fr */
    fun noteVersion(ctx: Context) = runCatching {
        val sp = ctx.getSharedPreferences(cfg.prefs, Context.MODE_PRIVATE)
        val ran = sp.getInt("ran_code", 0)
        if (ran == cfg.versionCode) return@runCatching
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        val from = cameFrom(ran, sp.getString("ran_name", null), info.lastUpdateTime > info.firstInstallTime)
        sp.edit().putInt("ran_code", cfg.versionCode).putString("ran_name", cfg.versionName).apply { if (from == null) remove("came_from") else putString("came_from", from) }.apply()
    }

    /** 🧪 seam: null = fresh install (nothing 2 tell) · "" = updated, but th old build kept no note o its version (kit < 0.8.0) */
    fun cameFrom(ranCode: Int, ranName: String?, updated: Boolean): String? = if (ranCode > 0 && ranName != null) ranName else if (updated) "" else null

    /** th version this install was updated fr, til [arrivedSeen] · null = nothing 2 tell · "" = unknown */
    fun arrivedFrom(ctx: Context): String? = ctx.getSharedPreferences(cfg.prefs, Context.MODE_PRIVATE).getString("came_from", null)
    fun arrivedSeen(ctx: Context) = ctx.getSharedPreferences(cfg.prefs, Context.MODE_PRIVATE).edit().remove("came_from").apply()

    /** 📮 a report wo typing: opens th mail app w everything i it (adr D-015) · th usr sees th txt + sends it themselves, nothing goes by itself */
    fun reportMail(to: String, text: String): Intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(to)).putExtra(Intent.EXTRA_SUBJECT, "${cfg.appName} ${cfg.versionName}: update refused").putExtra(Intent.EXTRA_TEXT, text)
}
