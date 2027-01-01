package de.strix.marxversion.ui

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import de.strix.marxversion.R
import de.strix.marxversion.ui.ds.ActStyle
import de.strix.marxversion.ui.ds.Shapes
import de.strix.marxversion.ui.ds.ActionItem
import de.strix.marxversion.data.Verse
import de.strix.marxversion.data.f
import de.strix.marxversion.logic.Feast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.abs
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// ── 🃏 Home = th cards. Quote cards r 1st-class: open th app ➡ they're right there, swipe thru them ──

/** 1 card i th Home carousel · TODAY = th Losung · DAY = an earlier day's Losung · ORAKEL / KRISE = pulled / shaken in */
data class CardItem(val v: Verse, val kind: Kind, val back: Int = 0, val feast: Feast? = null, val n: Long = System.nanoTime()) {
    enum class Kind { TODAY, DAY, ORAKEL, KRISE }
    // n: th same verse can be pulled twice ➡ pager keys must still differ (dup key = crash)
    val key get() = if (kind == Kind.ORAKEL || kind == Kind.KRISE) "$kind:${v.id}:$n" else "$kind:${v.id}:$back"
}

private const val HISTORY = 60  // swipe back 2 months o Losungen

/**
 * Pager: [extras (oracle / crisis, newest 1st)] + today + yesterday … 60 days ago.
 * Under th card: 🔊 · 📋 · 📖 · Teilen · a small Amen (today only, once) · smaller than th plan part above it (D-132).
 * jump changes ➡ back 2 th 1st card (home btn, notif tap, new extra card).
 */
@Composable
fun CardCarousel(
    vm: AppVm, extras: List<CardItem>, today: CardItem?, amenToday: Boolean, speaker: Speaker,
    jump: Int, openChapter: (String, String) -> Unit, onAmen: (Verse) -> Unit,
) {
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val amen = tr("Amen sagen", "Say Amen")
    val count = extras.size + (if (today != null) 1 else 0) + HISTORY
    val pager = rememberPagerState { count }
    fun item(i: Int): CardItem? = when {
        i < extras.size -> extras[i]
        today != null && i == extras.size -> today
        else -> {
            val back = i - extras.size + (if (today != null) 0 else 1)
            vm.losungOn(de.strix.marxversion.logic.Now.date().minusDays(back.toLong()))?.let { CardItem(it, CardItem.Kind.DAY, back, Feast.on(de.strix.marxversion.logic.Now.date().minusDays(back.toLong()))) }
        }
    }
    LaunchedEffect(jump, extras.firstOrNull()?.key) { pager.animateScrollToPage(0) }

    HorizontalPager(
        pager, contentPadding = PaddingValues(horizontal = 64.dp), pageSpacing = 12.dp,
        modifier = Modifier.fillMaxWidth(), key = { item(it)?.key ?: "x$it" },
    ) { i ->
        val it = item(i) ?: return@HorizontalPager
        val q = verseQuote(it.v)
        val r = ref(it.v)
        // card bitmap off th main thread (StaticLayout + CARD_W×CARD_H px) ➡ swiping stays smooth
        val arch = archTitle(it)
        val bmp by produceState<ImageBitmap?>(null, it.key, lang, q, arch) {
            value = withContext(Dispatchers.Default) { cardBitmap(ctx, q, r, lang, it.feast, it.kind == CardItem.Kind.KRISE, arch).asImageBitmap() }
        }
        // neighbours shrink + fade a bit = "deck o cards" feel
        //   offset read INSIDE graphicsLayer = layer phase only (was: read i composition ➡ evy card recomposed evy swipe frame, lint FrequentlyChangingValue)
        Column(Modifier.graphicsLayer {
                val off = abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                scaleX = lerp(1f, 0.9f, off); scaleY = scaleX; alpha = lerp(1f, 0.6f, off) },
            horizontalAlignment = Alignment.CenterHorizontally) {
            // today: th title lives i th card's arch (QA r3) ➡ no line above · oth cards keep their label
            if (arch == null) Text(label(it), fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                color = if (it.kind == CardItem.Kind.KRISE) Red else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(bottom = 6.dp))
            // 🙏 today's card itself = th Amen btn (@1106) · th pulsing "☭ Tap = Amen" pill on it rm'd @1113 (QA r4 shots: it sat
            //   on th ref line o th shorter card · r1: "amen 2 times") ➡ th 1 visible Amen = th txt btn under th actions
            val amenHere = it.kind == CardItem.Kind.TODAY && !amenToday
            Box(Modifier.fillMaxWidth().aspectRatio(CARD_RATIO).shadow(10.dp, Shapes.l).clip(Shapes.l)
                .background(Brush.verticalGradient(listOf(Color(0xFF2B1B4F), Color(0xFFB3261E), Color(0xFFF29E4C))))
                .then(if (amenHere) Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = amen) { onAmen(it.v) }
                      else Modifier)
                // ♿ th quote = th card's name, on th card itself (CI 1700: it sat on th bitmap, which is drawn off th main
                //   thread ➡ til it arrived a screen reader met a big tappable "button" th said nothing · slow fon = seconds)
                .semantics { contentDescription = q }) {
                bmp?.let { b -> Image(b, contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(CARD_RATIO)) }
            }
        }
    }

    // actions 4 th card i front
    val cur = item(pager.currentPage) ?: return
    PlainWords(cur.v, Modifier.padding(horizontal = 32.dp).padding(top = 12.dp), TextAlign.Center)   // 💬 D-139
    val q = verseQuote(cur.v)
    val r = ref(cur.v)
    // 1 row o equal pills (icon + tiny label) · Teilen = 1 o them, not th loud 1 (feedback @1104) · Amen = same shape, red
    val haptic = LocalHapticFeedback.current
    val copied = tr("📋 Kopiert", "📋 Copied")
    val shareTitle = tr("Spruchkarte teilen", "Share verse card")
    val curArch = archTitle(cur)
    var sharePanel by remember { mutableStateOf(false) }
    val voiceUi by vm.voice.collectAsStateWithLifecycle()
    var askVoice by remember { mutableStateOf<de.strix.marxversion.data.PackInfo?>(null) }
    LaunchedEffect(lang) { vm.refreshVoice(lang) }
    // 🎧 #616: th audiobook (DE · EN) on th fon hs this ¶ ➡ 🔊 reads it fr there, no "load th quote voice?" ask
    val bookBar by vm.book.collectAsStateWithLifecycle()
    val bookClip by produceState<Pair<java.io.File, String>?>(null, cur.v.id, lang, bookBar.loaded) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { vm.bookClip(cur.v.id, lang) } }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
        // 🔊 D-101: AI voice only ➡ no pack on th fon o on offer 4 this lang + no book clip = no btn
        if (voiceUi.canSpeak(lang) || bookClip != null) CardAction(R.drawable.ic_volume, tr("Vorlesen", "Listen"), if (speaker.speaking) Red else Blue) {
            // 🔊 D-085: AI voice pack offered + not loaded + no book clip ➡ ask (MB shown) · else pack clip (th quote) ➡ book clip (th whole ¶)
            val o = voiceUi.offer.takeIf { voiceUi.have == null && voiceUi.progress == null && bookClip == null }
            if (o != null && !speaker.speaking) askVoice = o
            else speaker.say(q, lang, de.strix.marxversion.data.VoicePacks.quoteId(cur.v.id), bookClip)
        }
        CardAction(R.drawable.ic_copy, tr("Kopieren", "Copy"), Blue) {
            copyText(ctx, "${lang.quote(q)}\n— Karl Marx, $r")
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(ctx, copied, Toast.LENGTH_SHORT).show()
        }
        CardAction(R.drawable.ic_book, tr("Im Buch", "In book"), Blue) { openChapter(cur.v.kap, cur.v.id) }
        // label says WHAT (QA @1112: "share wh?") · render + PNG off th main thread (was th lag)
        // share = exactly th card u see (same arch title, no sun)
        CardAction(R.drawable.ic_share, tr("Karte teilen", "Share card"), Blue) {
            shareCard(ctx, { cardBitmap(ctx, q, r, lang, cur.feast, cur.kind == CardItem.Kind.KRISE, curArch) },
                "${lang.quote(q)} — Karl Marx, $r\n$APP_NAME", shareTitle)
        }
        // 📤 share th app = same pill, right next 2 it (QA r3: streamline, was a loose txt btn aft Amen)
        CardAction(R.drawable.ic_send, tr("App teilen", "Share app"), Blue) { sharePanel = true }
    }
    if (sharePanel) ShareAppPanel(appShareMsg()) { sharePanel = false }
    // 🔊 contract: AI speech is labelled while it plays
    speaker.aiLabelFor(de.strix.marxversion.data.VoicePacks.quoteId(cur.v.id))?.let { Text(aiVoice(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) }
    askVoice?.let { p ->
        VoiceAskDialog(p, onLoad = { askVoice = null; vm.loadVoice(p) }, onLater = { askVoice = null })   // nothing 2 play til it lands (no TTS)
    }
    // small on purpose (D-131 · D-132): th 1 big btn on Home = "read today's part" · was big + red + "read today"
    if (cur.kind == CardItem.Kind.TODAY && !amenToday)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { de.strix.marxversion.ui.ds.TextBtn(amen, { onAmen(cur.v) }) }
    Text(
        tr("⬅ wischen: frühere Losungen · ⬇ ziehen: Orakel · 📳 schütteln: Krise", "⬅ swipe: earlier verses · ⬇ pull: oracle · 📳 shake: crisis"),
        fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
    )
}

/** 📤 1 "share th app" txt 4 evy entry (Today pill · Read page · About) · ShareAppPanel adds th link */
@Composable
fun appShareMsg() = tr("Ich lese Das Kapital jeden Tag ein Stück — mit Oh My Marx ☭", "I read Das Kapital a bit every day — with Oh My Marx ☭")

/** 🔘 1 card action ➡ thin wrapper over ds `ActionItem` Circle (L0 @1114, call sites untouched) · whole item tappable (sweep r4) */
@Composable
fun CardAction(icon: Int?, label: String, tint: Color, glyph: String? = null, onClick: () -> Unit) =
    ActionItem(icon, label, onClick, style = ActStyle.Circle, tint = tint, glyph = glyph)

/** 🌈 title set i th card's arch (above th saint): today only (feast ➡ its greeting) · null = no arch · QA r4: no "Marx" (he's on it) */
@Composable
fun archTitle(c: CardItem): String? =
    if (c.kind != CardItem.Kind.TODAY) null else c.feast?.let { tr(it.greet) } ?: tr("Zitat des Tages", "Quote of the day")

@Composable
private fun label(c: CardItem): String = when (c.kind) {
    CardItem.Kind.TODAY -> c.feast?.let { it.emoji + " " + tr(it.greet) } ?: tr("✨ Deine Marx-Losung für heute", "✨ Your Marx verse for today")
    CardItem.Kind.DAY -> "📜 " + if (c.back == 1) tr("gestern", "yesterday") else tr("vor %d Tagen", "%d days ago").f(c.back)
    CardItem.Kind.ORAKEL -> tr("🔮 Marxoskop sagt:", "🔮 Marxoscope says:")
    CardItem.Kind.KRISE -> tr("📉 Krise! Marx teilt aus:", "📉 Crisis! Marx lets rip:")
}
