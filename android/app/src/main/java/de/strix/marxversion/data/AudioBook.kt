package de.strix.marxversion.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * 🎧 audiobook (D-096 · D-097 · D-098 · D-104): whole Kapital i th AI voice, opt-in DL, 1 zip per chapter · 1 instance per book lang (DE · EN)
 *  scagent.de/oh-my-marx/voice/book/<lang>/manifest.json (built by bin/book_pack.py -l <lang>) ➡ chapters[] (file · bytes · sha256 · items · sec)
 *  zip = th quote-pack fmt (index.json + <hex>.opus) · ids `b:<verse id>` + `b:<kap>:t` (chapter title, read 1st) · `order` = play order
 *  stale guard = same as quotes: item sha = sha12(verse.de · verse.en 4 EN) ➡ txt changed since th render = that verse is skipped (gap, plain player v1)
 *  APK ships 0 audio bytes · nothing loads by itself (1st 🎧 ▶ asks)
 */
@Serializable data class BookManifest(val v: Int = 0, val lang: String = "", val persona: String = "", val label: String = "",
    val kbps: Int = 0, val base: String = "", val created: String = "", val bytes: Long = 0, val sec: Long = 0,
    val chapters: List<BookChapter> = emptyList())
@Serializable data class BookChapter(val n: Int = 0, val kap: String = "", val title: String = "", val file: String = "",
    val bytes: Long = 0, val sha256: String = "", val items: Int = 0, val sec: Long = 0, val created: String = "")
@Serializable data class BookIndex(val v: Int = 0, val kap: String = "", val created: String = "", val order: List<String> = emptyList(),
    val items: Map<String, PackItem> = emptyMap())

class AudioBook(
    private val root: File,
    private val fetchText: (String) -> String = VoicePacks::httpText,
    private val fetchTo: (String, File, (Float) -> Unit) -> Unit = VoicePacks::httpTo,
    private val dev: Boolean = false,
    /** book lang = th pack (#568): DE (scholar-lite) · EN (omm-en-d) · oth UI langs = wish mail */
    val lang: String = "de",
) {
    companion object {
        const val BASE = "https://scagent.de/oh-my-marx/voice/book/de/"
        const val FORMAT = 1
        /** langs w a book pack online (D-098: DE + EN = th dflt voice · oth = on request) */
        val LANGS = listOf("de", "en")
        fun baseOf(lang: String) = "https://scagent.de/oh-my-marx/voice/book/$lang/"
        private val ZIP_NAME = Regex("[A-Za-z0-9._-]{1,80}\\.zip")
        private val KAP = Regex("[A-Za-z0-9]{1,4}")   // "1" · "13" · "V1" ➡ also th dir name, so no paths
        fun verseId(verse: String) = "b:$verse"
    }

    val base = baseOf(lang)
    private val json = Json { ignoreUnknownKeys = true }
    private val swap = Any()
    private val busy = Any()
    private val cache = HashMap<String, BookIndex?>()
    private val manifestFile get() = File(root, "manifest.json")
    private fun dir(kap: String) = File(root, kap)

    /** cached manifest, refetched aftr a week (DEV: 10 min, D-090) o force · offline / 404 ➡ cached copy o null */
    fun manifest(now: Long, force: Boolean = false): BookManifest? {
        val tried = File(root, "manifest.tried")
        val every = if (dev) VoicePacks.DEV_MS else if (manifestFile.exists()) VoicePacks.RECHECK_MS else VoicePacks.RETRY_MS
        if (force || !tried.exists() || now - tried.lastModified() > every) {
            runCatching { root.mkdirs(); tried.writeText(""); tried.setLastModified(now) }   // disk full ➡ no stamp, no crash
            runCatching { val t = fetchText(base + "manifest.json"); json.decodeFromString<BookManifest>(t); manifestFile.writeText(t) }
                .onFailure { if (VoicePacks.noNet(it)) tried.delete() }
        }
        return runCatching { json.decodeFromString<BookManifest>(manifestFile.readText()) }.getOrNull()
            ?.takeIf { it.v == FORMAT && it.lang == lang }
            ?.let { m -> m.copy(chapters = m.chapters.filter { KAP.matches(it.kap) && ZIP_NAME.matches(it.file) && it.sha256.length == 64 && it.bytes > 0 }) }
    }

    fun chapter(m: BookManifest?, kap: String): BookChapter? = m?.chapters?.firstOrNull { it.kap == kap }

    /** installed chapter (read once, cached) */
    fun installed(kap: String): BookIndex? = synchronized(swap) { cache.getOrPut(kap) {
        if (!KAP.matches(kap)) null
        else runCatching { json.decodeFromString<BookIndex>(File(dir(kap), "index.json").readText()) }.getOrNull()
            ?.takeIf { it.v == FORMAT && it.kap == kap }
    } }

    /** th chapter's play list fr `from` (a verse id; null = title + 1st verse) · (item id, file) i book order
     *  `raw(verseId)` = th app's DE txt ➡ a clip rendered fr an older txt is skipped · missing clip = skipped */
    fun queue(kap: String, from: String?, raw: (String) -> String?): List<Pair<String, File>> {
        val ix = installed(kap) ?: return emptyList()
        val start = from?.let { ix.order.indexOf(verseId(it)) }?.takeIf { it >= 0 } ?: 0
        return ix.order.drop(start).mapNotNull { id ->
            val it = ix.items[id] ?: return@mapNotNull null
            // title `b:<kap>:t` + section headings `b:<kap>:s<sec>` (🦠 @1205) = no ¶ txt 2 ck ➡ fresh · ¶ = sha o today's txt
            val fresh = id.startsWith("b:$kap:") || raw(id.removePrefix("b:"))?.let { t -> VoicePacks.sha12(t) == it.sha } == true
            File(dir(kap), it.f).takeIf { f -> fresh && f.length() > 0 }?.let { f -> id to f }
        }
    }

    /** 1 ¶'s clip (quote card 🔊, #616: whole book on th fon ➡ no "load th quote voice?" ask) · not loaded / stale txt / no clip = null */
    fun clip(kap: String, verse: String, raw: String?): File? {
        val it = installed(kap)?.items?.get(verseId(verse)) ?: return null
        if (raw == null || VoicePacks.sha12(raw) != it.sha) return null   // same stale guard as [queue]
        return File(dir(kap), it.f).takeIf { f -> f.length() > 0 }
    }

    /** th manifest on disk, no fetch (label 4 th 🔊 AI-voice line) */
    fun localManifest(): BookManifest? = runCatching { json.decodeFromString<BookManifest>(manifestFile.readText()) }.getOrNull()

    /** download + check + unzip 1 chapter · failure = nothing changes */
    fun install(c: BookChapter, from: String = base, progress: (Float) -> Unit = {}): Boolean = synchronized(busy) {
        if (!KAP.matches(c.kap) || !ZIP_NAME.matches(c.file)) return false
        installZip(root, c.kap, from.ifBlank { base }.trimEnd('/') + "/" + c.file, c.sha256, fetchTo, progress, swap,
            ok = { d -> runCatching { json.decodeFromString<BookIndex>(File(d, "index.json").readText()) }.getOrNull()
                ?.let { it.v == FORMAT && it.kap == c.kap } == true },
            swapped = { cache.remove(c.kap) })
    }

    /** chapters still to load (missing o older `created` than th manifest = a re-pack, #596), starting at `first`
     *  (then book order, wrapping) ➡ th one u want plays 1st */
    fun todo(m: BookManifest?, first: String? = null): List<BookChapter> {
        val all = m?.chapters.orEmpty().filter { installed(it.kap)?.created?.let { c -> c >= it.created.ifBlank { c } } != true }
        val i = all.indexOfFirst { it.kap == first }.coerceAtLeast(0)
        return all.drop(i) + all.take(i)
    }

    /** any chapter on disk ➡ ⚙️ "Hörbuch löschen" row · no 1st-▶ dialog */
    fun loadedAny(): Boolean = root.listFiles()?.any { it.isDirectory && installed(it.name) != null } == true

    fun delete() = synchronized(swap) {
        root.listFiles()?.filter { it.isDirectory }?.forEach { it.deleteRecursively() }
        cache.clear()
    }
    fun bytes(): Long = root.walkTopDown().filter { it.isFile && it.extension == "opus" }.sumOf { it.length() }
}
