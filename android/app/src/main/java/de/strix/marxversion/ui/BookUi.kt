package de.strix.marxversion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import de.strix.marxversion.data.BookManifest
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.f
import de.strix.marxversion.playback.BookPlayer
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.HeadChip
import de.strix.marxversion.ui.ds.Space
import de.strix.marxversion.ui.ds.TextBtn
import de.strix.marxversion.ui.ds.switchRow

// ── 🎧 DE audiobook UI (D-097 plain player v1 · Fable's UX pass = later, fable_audiobook_brief.md) ──

enum class BookTap { WISH, PLAY, WAIT, ASK }
/** wh a 🎧 tap does: no book i this lang (not DE / EN, #568) = wish (mail) · chapter on th fon = play · a load is running = wait 4 it · else ask 1st (D-097) */
fun bookTap(lang: Lang, kap: String, b: AppVm.BookUi): BookTap = when {
    lang.code.lowercase() !in de.strix.marxversion.data.AudioBook.LANGS -> BookTap.WISH
    kap in b.loaded -> BookTap.PLAY
    b.loading != null -> BookTap.WAIT
    else -> BookTap.ASK
}
/** Leseplan 🎧 (several chapters): th 1st chapter not on th fon decides · all there = play · same lang rule as [bookTap] (#616) */
fun planTap(lang: Lang, kaps: List<String>, b: AppVm.BookUi): BookTap =
    bookTap(lang, kaps.firstOrNull { it !in b.loaded } ?: kaps.firstOrNull() ?: "", b)

/** 1st 🎧 ▶ wo a loaded chapter ➡ ask (size fr th manifest · once per tap, nothing loads by itself) */
@Composable
fun BookAskDialog(m: BookManifest, onLoad: () -> Unit, onLater: () -> Unit) =
    MarxDialog(onLater, title = tr("🎧 Hörbuch laden?", "🎧 Load the audiobook?"),
        primary = DialogAction(tr("Laden · %d MB", "Load · %d MB").f(mb(m.bytes)), onLoad),
        defer = DialogAction(tr("Später", "Later"), onLater)) {
        // %s = th pack's lang i th UI lang ("Englisch" · "English" · "Deutsch" …) · #568 DE + EN · no `%1$s`: translate.py's extractor skips `\$`
        Text(tr("Das ganze Kapital Band 1 auf %s, %d Stunden, einmal laden, dann offline. Dein Kapitel kommt zuerst. Am besten im WLAN.",
            "All of Capital Volume 1 in %s, %d hours: load it once, then it works offline. Your chapter comes first. Best on Wi-Fi.")
            .f(java.util.Locale.forLanguageTag(m.lang.ifBlank { "de" }).getDisplayLanguage(LocalLang.current.locale), ((m.sec + 1800) / 3600).toInt()),
            style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
        Text(aiVoice(m.label.substringAfterLast('·').trim().ifBlank { m.persona }), style = MaterialTheme.typography.bodySmall,
            color = Ds.inkMuted, modifier = Modifier.padding(top = 6.dp))
    }

/** 📶 D-097 (🦠 #481 "ASK if sure + remember"): not on Wi-Fi ➡ "sure?" · "nicht mehr fragen" = pref bookMobile (⚙️ Mine flips it back) */
@Composable
fun BookMobileDialog(mb: Int, onLoad: (remember: Boolean) -> Unit, onLater: () -> Unit) {
    var remember by remember { mutableStateOf(false) }
    MarxDialog(onLater, title = tr("📶 Über mobile Daten?", "📶 Over mobile data?"),
        primary = DialogAction(tr("Ja, laden · %d MB", "Yes, load · %d MB").f(mb)) { onLoad(remember) },
        defer = DialogAction(tr("Später im WLAN", "Later on Wi-Fi"), onLater)) {
        Text(tr("Du bist gerade nicht im WLAN. Das Hörbuch braucht %d MB von deinem Datenvolumen.",
            "You're not on Wi-Fi right now. The audiobook needs %d MB of your data plan.").f(mb),
            style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp).testTag("bookMobileRemember").switchRow(remember) { remember = it },
            verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Nicht mehr fragen", "Don't ask again"), style = MaterialTheme.typography.bodyMedium, color = Ds.ink,
                modifier = Modifier.weight(1f))
            de.strix.marxversion.ui.ds.DsSwitch(remember, null)
        }
    }
}

/** 1 door 4 evy audiobook load (1st ▶ · ⚙️ Rest laden): metered + not allowed ➡ [BookMobileDialog] 1st, else load now */
@Composable
fun rememberBookLoad(vm: AppVm, onStarted: (String) -> Unit = {}): (String) -> Unit {
    val s by vm.settings.collectAsStateWithLifecycle()
    val b by vm.book.collectAsStateWithLifecycle()
    var ask by remember { mutableStateOf<String?>(null) }
    ask?.let { kap ->
        val left = b.manifest?.chapters.orEmpty().filter { it.kap !in b.loaded }.sumOf { it.bytes }
        BookMobileDialog(mb(left), { keep -> if (keep) vm.setBookMobile(true); ask = null; vm.loadBook(kap); onStarted(kap) }) { ask = null }
    }
    return { kap -> if (!s.bookMobile && vm.metered()) ask = kap else { vm.loadBook(kap); onStarted(kap) } }
}

/** 🎧 i a non-DE reader: German only so far ➡ wish = prefilled mail (D-097 v1, 0 server code) */
@Composable
fun BookWishDialog(lang: Lang, onDone: () -> Unit) {
    val ctx = LocalContext.current
    MarxDialog(onDone, title = tr("🎧 Hörbuch", "🎧 Audiobook"),
        primary = DialogAction(tr("Hörbuch auf %s wünschen", "Ask for it in %s").f(lang.native)) {
            runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
                putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf("omm@scagent.de"))
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Hörbuch-Wunsch: ${lang.native} (${lang.code})")
            }) }
            onDone()
        },
        defer = DialogAction(tr("Ok", "Ok"), onDone)) {
        Text(tr("Das Hörbuch gibt es bisher nur auf Deutsch und Englisch. Wenn viele es wollen, machen wir es in deiner Sprache.",
            "The audiobook is only in German and English so far. If enough people ask, we'll make it in your language."),
            style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
    }
}

/** 🎧 chip i th reader's head · only when a book manifest exists (+ Android 10+) */
@Composable
fun BookChip(onClick: () -> Unit, modifier: Modifier = Modifier) =
    HeadChip("🎧", onClick, tr("Hörbuch: diese Seite vorlesen", "Audiobook: read this page aloud"), modifier.testTag("bookChip"))

/** 🎧 UX r1 (#490, fable brief § 3 rec): tint th ¶ being read (📖 + 📜) + 🎧 mark · 🦠 @1205 v1_checks 7 "yes very cool!" ➡ stable */
val BOOK_TINT = true

/** ⏩ "1×" · "1,25×" (th reader's lang decides . o ,) */
fun speedLabel(s: Float, lang: Lang): String =
    java.text.DecimalFormat("0.##", java.text.DecimalFormatSymbols(lang.locale)).format(s.toDouble()) + "×"

/** 🎧 1 door 2 ▶ th book fr (chapter, verse): reader chip · ¶ menu "Vorlesen" · plan verses
 *  loaded = play · loading = queue (plays once it lands, [AppVm.bookWant]) · not loaded = ask (+ 📶 sure?) · non-DE = wish */
val LocalBookListen = androidx.compose.runtime.staticCompositionLocalOf<((String, String?) -> Unit)?> { null }

/** hosts th ask / wish dialogs · MainActivity provides it as [LocalBookListen] (1 per app) */
@Composable
fun rememberBookListen(vm: AppVm): (String, String?) -> Unit {
    val lang = LocalLang.current
    val b by vm.book.collectAsStateWithLifecycle()
    var ask by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var pending by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var wish by remember { mutableStateOf(false) }
    val load = rememberBookLoad(vm) { k -> vm.bookWant.value = k to pending?.takeIf { it.first == k }?.second }
    b.manifest?.let { m -> ask?.let { want -> BookAskDialog(m, { ask = null; pending = want; load(want.first) }) { ask = null } } }
    if (wish) BookWishDialog(lang) { wish = false }
    return { kap, from ->
        when (bookTap(lang, kap, b)) {
            BookTap.WISH -> wish = true
            BookTap.PLAY -> { vm.bookWant.value = null; vm.playBook(kap, from) }
            BookTap.WAIT -> vm.bookWant.value = kap to from
            BookTap.ASK -> ask = kap to from
        }
    }
}

/** 🎧 bar 4 th whole app (🦠 @1205 "hard 2 find th play btn again aftr leaving th reader") ➡ MainActivity's bottom bar, evy tab */
@Composable
fun BookBarHost(vm: AppVm, readerKap: String? = null, open: (kap: String, verse: String) -> Unit = { _, _ -> }) {
    val bk by vm.book.collectAsStateWithLifecycle()
    val now by vm.bookPlayer.now.collectAsStateWithLifecycle()
    val playing by vm.bookPlayer.playing.collectAsStateWithLifecycle()
    val sleep by vm.bookPlayer.sleep.collectAsStateWithLifecycle()
    val want by vm.bookWant.collectAsStateWithLifecycle()
    val speed = vm.settings.collectAsStateWithLifecycle().value.bookSpeed
    BookBar(now, playing, bk, want?.first, vm.bookPlayer::toggle, vm.bookPlayer::skip, speed, { vm.bookSpeedNext() }, sleep,
        vm::bookSleepNext, onBack = vm.bookPlayer::back,
        // 🎯 "🎧 ¶ 1,3" tap (🦠 @1205) = jump 2 th part being read: same chapter open ➡ reader scrolls/pages · else open it there
        onWhere = { now?.let { id -> val k = BookPlayer.kapOf(id)
            if (k == readerKap) vm.bookPlayer.focusNow() else open(k, BookPlayer.verseOf(id) ?: "") } }) { vm.bookWant.value = null; vm.bookPlayer.stop() }
}

/** bottom bar while th book plays o th wanted chapter loads: ▶/⏸ · where · ⏮ · ⏭ · ⏩ speed · 🌙 sleep timer · ✕
 *  ⏩ + 🌙 = UX r1 (#490, ahead o 🦠's fon notes): dflt 1× + timer off = th bar plays exactly as b4
 *  🌙 tap ➡ a short float above th bar says wh it's set 2 (🦠 @1205) */
@Composable
fun BookBar(now: String?, playing: Boolean, b: AppVm.BookUi, waitingFor: String?, onToggle: () -> Unit, onSkip: () -> Unit,
            speed: Float = 1f, onSpeed: () -> Unit = {}, sleep: Int? = null, onSleep: () -> Unit = {}, onBack: () -> Unit = {},
            onWhere: () -> Unit = {}, onStop: () -> Unit) {
    if (now == null && waitingFor == null && !b.failed) return
    var sleepTaps by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var float by remember { mutableStateOf<String?>(null) }
    val kapEnd = sleep == BookPlayer.SLEEP_KAP
    val setTo = when {
        sleep == null -> tr("🌙 Schlaf-Timer aus", "🌙 Sleep timer off")
        kapEnd -> tr("🌙 Schlaf-Timer: stoppt am Kapitelende", "🌙 Sleep timer: stops at the end of the chapter")
        else -> tr("🌙 Schlaf-Timer: stoppt in %d Min", "🌙 Sleep timer: stops in %d min").f(sleep)
    }
    androidx.compose.runtime.LaunchedEffect(sleepTaps, sleep) {
        if (sleepTaps == 0) return@LaunchedEffect
        float = setTo; kotlinx.coroutines.delay(2200); float = null
    }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().background(Ds.paperDeep).testTag("bookBar")) {
        HorizontalDivider(color = Ds.line)
        val l = b.loading
        if (now == null && l != null) LinearProgressIndicator(progress = { b.progress.coerceIn(0f, 1f) }, color = Ds.gold, trackColor = Ds.page,
            modifier = Modifier.fillMaxWidth())
        // ♿ #710: 6 btns + th "where" label i 1 line · a big font (o a 360 dp fon w speed + timer set) squeezed th label 2 "." ➡
        //   btns = tight 48 dp boxes · th row follows th font scale up 2 130 % · th label shrinks b4 it is cut
        de.strix.marxversion.ui.ds.CompactScale {
        Row(Modifier.fillMaxWidth().heightIn(min = Space.tap).padding(horizontal = Space.s), verticalAlignment = Alignment.CenterVertically) {
            val where = when {
                now != null -> BookPlayer.verseOf(now)?.let { "🎧 ¶ $it" } ?: ("🎧 " + tr("Kapitel %s", "Chapter %s").f(BookPlayer.kapOf(now)))
                b.failed -> tr("⚠️ Laden ging nicht — Internet?", "⚠️ Loading didn't work — internet?")
                l != null -> tr("🎧 lädt Kapitel %s · %d %%", "🎧 loading chapter %s · %d %%").f(l, (b.progress * 100).toInt())
                else -> "🎧 …"
            }
            val whereCd = tr("Zur vorgelesenen Stelle", "Go to the part being read")
            val whereSt = MaterialTheme.typography.bodyMedium
            // "🎧 ¶ 1,3" = 1 line th shrinks 2 fit · loading / failed = a sentence, may take 2 lines
            Text(where, style = whereSt, color = Ds.ink, maxLines = if (now != null) 1 else 2, overflow = TextOverflow.Ellipsis,
                autoSize = if (now != null) de.strix.marxversion.ui.ds.shrinkToFit(whereSt.fontSize) else null,
                modifier = Modifier.weight(1f).testTag("bookWhere")
                    .then(if (now != null) Modifier.clickable(onClickLabel = whereCd,
                        role = androidx.compose.ui.semantics.Role.Button, onClick = onWhere) else Modifier))
            if (now != null) {
                val backCd = tr("Absatz zurück", "Previous paragraph")
                TextBtn("⏮", onBack, Modifier.testTag("bookBack").semantics { contentDescription = backCd }, tight = true)
                // ♿ QA @1223: ▶ ⏸ ⏭ ✕ had no spoken name ("black right-pointing triangle")
                val playCd = if (playing) tr("Pause", "Pause") else tr("Abspielen", "Play")
                TextBtn(if (playing) "⏸" else "▶", onToggle, Modifier.testTag("bookToggle").semantics { contentDescription = playCd }, tight = true)
                val nextCd = tr("Nächster Absatz", "Next paragraph")
                TextBtn("⏭", onSkip, Modifier.testTag("bookSkip").semantics { contentDescription = nextCd }, tight = true)
                // TalkBack: say wh th btn does, not "crescent moon" (stateDescription = th current value)
                val sp = speedLabel(speed, LocalLang.current)
                val spCd = tr("Tempo", "Speed")
                TextBtn(sp, onSpeed, Modifier.testTag("bookSpeed").semantics { contentDescription = spCd; stateDescription = sp }, tight = true)
                val slCd = tr("Schlaf-Timer", "Sleep timer")
                val kapShort = tr("Kap.", "ch.")
                val slSt = if (kapEnd) tr("Kapitelende", "end of chapter") else sleep?.let { tr("%d Min", "%d min").f(it) } ?: tr("aus", "off")
                TextBtn(if (kapEnd) "🌙 $kapShort" else sleep?.let { "🌙 $it" } ?: "🌙", { onSleep(); sleepTaps++ },
                    Modifier.testTag("bookSleep").semantics { contentDescription = slCd; stateDescription = slSt }, tight = true)
            }
            val stopCd = tr("Stopp", "Stop")
            TextBtn("✕", onStop, Modifier.testTag("bookStop").semantics { contentDescription = stopCd }, tight = true)
        }
        }
    }
    // 🌙 float: drawn above th bar (outside its box, no layout jump) · TalkBack hears it as a live region
    float?.let { t ->
        Text(t, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-48).dp)
                .background(MaterialTheme.colorScheme.inverseSurface, de.strix.marxversion.ui.ds.Shapes.pill)   // = toast look, both themes
                .padding(horizontal = 14.dp, vertical = 8.dp).testTag("bookSleepFloat")
                .semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite })
    }
    }
}

/** ⚙️ Mine: loaded chapters · MB · Löschen · loading bar · nothing when no manifest */
@Composable
fun BookRow(vm: AppVm, b: AppVm.BookUi) {
    val m = b.manifest ?: return
    if (b.loaded.isEmpty() && b.loading == null) return   // nothing on th fon ➡ th reader's 🎧 is th only door (ask at 1st ▶)
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        // pack lang i th UI lang (#568: EN UI = EN book ➡ was "(German)" there)
        Text(tr("🎧 Hörbuch", "🎧 Audiobook") + " (" + java.util.Locale.forLanguageTag(m.lang.ifBlank { "de" }).getDisplayLanguage(LocalLang.current.locale) + ")")
        if (b.loading != null) LinearProgressIndicator(progress = { b.progress.coerceIn(0f, 1f) }, color = Ds.gold, trackColor = Ds.paperDeep,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("%d von %d Kapiteln · %d MB", "%d of %d chapters · %d MB").f(b.loaded.size, m.chapters.size, mb(b.bytes)),
                style = MaterialTheme.typography.bodySmall, color = Ds.inkMuted, modifier = Modifier.weight(1f))
            val load = rememberBookLoad(vm)
            // missing ➡ "Rest laden" · all there but re-packed (newer `created`, #596) ➡ "Update · N MB" · both via todo()
            if (b.loading == null && b.todo > 0) TextBtn(
                if (b.loaded.size < m.chapters.size) tr("Rest laden", "Load the rest")
                else tr("Update · %d MB", "Update · %d MB").f(mb(b.todoBytes)), { load(m.chapters.first().kap) },
                Modifier.testTag("bookTodo"))
            TextBtn(tr("Löschen", "Delete"), { vm.deleteBook() }, danger = true)
        }
        val s by vm.settings.collectAsStateWithLifecycle()
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.switchRow(s.bookMobile) { vm.setBookMobile(it) }) {
            Text(tr("Auch über mobile Daten laden", "Also load over mobile data"), style = MaterialTheme.typography.bodySmall,
                color = Ds.inkMuted, modifier = Modifier.weight(1f))
            de.strix.marxversion.ui.ds.DsSwitch(s.bookMobile, null)
        }
    }
}
