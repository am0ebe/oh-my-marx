package de.strix.marxversion.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.delay
import de.strix.marxversion.data.f
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.strix.marxversion.R
import de.strix.marxversion.ui.ds.ActStyle
import de.strix.marxversion.ui.ds.ActionItem
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.NoteCard
import de.strix.marxversion.ui.ds.MoreChip
import de.strix.marxversion.ui.ds.OmmType
import de.strix.marxversion.ui.ds.asHeading
import de.strix.marxversion.ui.ds.Space
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import de.strix.marxversion.data.Chapter
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.Plan
import de.strix.marxversion.data.PlanDay
import de.strix.marxversion.data.Verse
import androidx.compose.foundation.layout.offset
import kotlin.math.roundToInt

/** Literata capHeight / em (OS/2 table: 700 / 1000) · drop caps line up by it */
private const val CAP_H = .70f

// ── content in th current language: DE/EN fr th book, oth langs fr th i18n table, EN as fallback ──

/** "Kapital 8,9 · S. 247" — bible-style citation + MEW page (find it i th paper copy) */
@Composable
fun ref(v: Verse): String {
    val book = tr("Kapital", "Capital")
    val page = v.page?.let { " · " + tr("MEW S.", "MEW p.") + " " + it } ?: ""
    return "$book ${v.id}$page"
}

/** th lang th paragraph is actually shown in · IT/ES/PT/ZH/AR: own LLM translation (full_xx.json, @1106)
 *  ➡ EN while loading o if missing ➡ DE if no EN paragraph either */
@Composable
fun verseLang(v: Verse): Lang {
    val lang = LocalLang.current
    return when {
        lang == Lang.DE -> Lang.DE
        lang != Lang.EN && LocalFull.current?.v?.containsKey(v.id) == true -> lang
        v.en.isNotBlank() -> Lang.EN
        else -> Lang.DE
    }
}

/** full paragraph i th cur lang (see verseLang) */
@Composable
fun verseText(v: Verse): String = when (verseLang(v)) {
    Lang.DE -> v.de
    Lang.EN -> v.en.replace(" ¶ ", "\n\n")
    else -> LocalFull.current?.v?.get(v.id) ?: v.de
}

/** 💬 D-139: th quote i plain words · null = none written / not translated ➡ nothing shown, nvr i anoth lang */
@Composable
fun plainLine(v: Verse): String? = when (LocalLang.current) {
    Lang.DE -> v.plainDe
    Lang.EN -> v.plainEn
    else -> if (v.plainDe.isBlank()) "" else LocalTr.current?.p?.get(v.id).orEmpty()
}.ifBlank { null }

/** th plain sentence + whose words they r (ours) · under th quote card + on th 1st start's plan card */
@Composable
fun PlainWords(v: Verse, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    val t = plainLine(v) ?: return
    Column(modifier.fillMaxWidth()) {
        Text(t, style = MaterialTheme.typography.bodyLarge, color = Ds.ink, textAlign = align, modifier = Modifier.fillMaxWidth())
        Text(tr("Einfach gesagt · unsere Worte, nicht die von Marx", "In plain words · ours, not Marx's"), style = MaterialTheme.typography.labelSmall,
            color = Ds.inkMuted, textAlign = align, modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
    }
}

/** th LLM-picked line · ~1/5 o all paragraphs have none (dry tables, short bridges — eg 355 i th Jahresplan) ➡ opening sentence */
@Composable
fun verseQuote(v: Verse): String {
    // 🐛 QA r4 (shots): no EN quote ➡ was th DE quote on an EN card · now: opening line o th paragraph i th shown lang; DE only if no EN paragraph
    val en = v.quoteEn.ifBlank { if (v.en.isBlank()) v.quoteDe else "" }
    return when (LocalLang.current) {
        Lang.DE -> v.quoteDe
        Lang.EN -> en
        else -> LocalTr.current?.q?.get(v.id) ?: en
    }.ifBlank { opening(verseText(v)) }
}

/** 1st sentence (≥ 40 chars so "Ad 1." isn't it), max ~220 chars, footnote marks gone */
fun opening(t: String): String {
    val s = t.replace(Regex("\\s*\\[\\d+[a-z]?]"), "").replace(Regex("\\s+"), " ").trim()
    val end = Regex("[.!?;:](\\s|$)").findAll(s).map { it.range.first + 1 }.firstOrNull { it >= 40 } ?: s.length
    return if (end <= 220) s.take(end) else s.take(220).substringBeforeLast(' ') + " …"
}

/**
 * big round #3: Today/feed show a passage as a short snippet + "weiterlesen" (was: 2-3 k char walls) · cut at th last
 * sentence end ≤ max (≥ max/2), else at a word · null = short enough, show it all (≤ max × 1.3: no "more" 4 3 words)
 */
fun snippet(t: String, max: Int = SNIPPET): String? {
    if (t.length <= max * 13 / 10) return null
    val head = t.take(max)
    val end = Regex("[.!?;:][\"“”»«)]?(\\s|$)").findAll(head).map { it.range.first + it.value.trimEnd().length }.lastOrNull { it >= max / 2 }
    return if (end != null) head.take(end).trimEnd() else head.substringBeforeLast(' ').trimEnd(',', ';', ' ') + " …"
}
const val SNIPPET = 320

/** ~reading minutes 4 th "weiterlesen" label (200 words/min, zh: 400 chars/min) */
fun readMinutes(t: String) = maxOf(1, if (t.count { it == ' ' } < t.length / 20) t.length / 400 else (t.count { it == ' ' } + 1) / 200)

@Composable
fun bridge(planId: String, idx: Int, d: PlanDay, pinned: Boolean = false): String = when (LocalLang.current) {
    Lang.DE -> d.bridgeDe
    Lang.EN -> d.bridgeEn
    else -> (if (pinned) null else LocalTr.current?.x?.get("$planId:$idx")) ?: d.bridgeEn   // translate.py kind x · missing ➡ EN
}

/** pinned = an OLD plan cut (Plan.old) ➡ translations r keyed by th CURRENT cut's day idx ➡ skip them, EN fallback */
@Composable
fun andacht(planId: String, idx: Int, d: PlanDay, pinned: Boolean = false): String = when (LocalLang.current) {
    Lang.DE -> d.andachtDe
    Lang.EN -> d.andachtEn
    else -> (if (pinned) null else LocalTr.current?.a?.get("$planId:$idx")) ?: d.andachtEn
}

@Composable
fun planTitle(p: Plan) = when (LocalLang.current) {
    Lang.DE -> p.titleDe
    Lang.EN -> p.titleEn
    else -> LocalTr.current?.plan?.get(p.id)?.getOrNull(0)?.ifBlank { null } ?: p.titleEn
}

@Composable
fun planDesc(p: Plan) = when (LocalLang.current) {
    Lang.DE -> p.descDe
    Lang.EN -> p.descEn
    else -> LocalTr.current?.plan?.get(p.id)?.getOrNull(1)?.ifBlank { null } ?: p.descEn
}

/** section heading: DE ➡ MEW · evy oth lang ➡ th EN (Moore/Aveling) heading · DE only if build.py found none */
@Composable
fun secTitle(v: Verse) = when (LocalLang.current) {
    Lang.DE -> v.secTitle
    Lang.EN -> v.secTitleEn.ifBlank { v.secTitle }
    else -> LocalTr.current?.sec?.get(v.secTitle) ?: v.secTitleEn.ifBlank { v.secTitle }
}

@Composable
fun chapterTitle(c: Chapter) = when (LocalLang.current) {
    Lang.DE -> c.de
    Lang.EN -> c.en
    else -> LocalTr.current?.chap?.get(c.kap) ?: c.en
}

/**
 * ✍️ open note editor ⬄ th root (MainActivity) tap watcher · Compose doesn't blur a text field on a tap elsewhere.
 * QA r5: a tap ANYWHERE while th note is open (outside = "tap away", on th field = "tap it again") does exactly 1 thing:
 * close th editor (save if changed) · th tap is eaten ➡ it can't also toggle th action btns below o open sth else.
 * long-press on th field = cursor/paste, passes thru.
 */
object NoteFocus { var bounds: Rect? = null }

/** root modifier: short tap (not a drag, not a hold) while a note is open ➡ clear focus (= commit) + consume th tap */
fun Modifier.tapOutsideNote(focus: FocusManager, slop: Float): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (NoteFocus.bounds == null) return@awaitEachGesture
        var moved = 0f
        var ev: androidx.compose.ui.input.pointer.PointerEvent
        do {
            ev = awaitPointerEvent(PointerEventPass.Initial)
            moved = maxOf(moved, (ev.changes.first().position - down.position).getDistance())
        } while (ev.changes.any { it.pressed })
        val held = ev.changes.first().uptimeMillis - down.uptimeMillis
        if (moved < slop && held < viewConfiguration.longPressTimeoutMillis) {
            ev.changes.forEach { it.consume() }   // th up is gone ➡ no click underneath
            focus.clearFocus()
        }
    }
}

/** footnote marks i th book txt: "[12]" · "[12a]" */
private val FN_RX = Regex("\\[(\\d+[a-z]?)]")

/**
 * 🗒️ "this is MY note, not Marx" at a glance (QA r5) = th ds "me" voice (design_system.md § 7):
 * MeBubble = 3dp blue ruler · blueTint · r12 end corners · ✍ icon 16 · body-m blue · indent 12 under its verse
 */
@Composable
private fun NoteBubble(modifier: Modifier = Modifier, at: Long? = null, onEdit: (() -> Unit)? = null, content: @Composable () -> Unit) {
    // C5 · D-054 b: margin note = comment card (paperHi + hairline + blue ruler + tail up 2 th verse + initial disc) · was MeBubble
    val lang = LocalLang.current
    val day = at?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        .format(java.time.format.DateTimeFormatter.ofPattern("d. MMM", lang.locale)) }
    NoteCard(tr("Du", "You"), listOfNotNull(tr("Notiz", "Note"), day).joinToString(" · "),
        modifier.fillMaxWidth().padding(start = Space.m, top = Space.xxs), tail = true, onEdit = onEdit,
        editLabel = tr("Notiz bearbeiten", "Edit note")) { content() }
}

/**
 * 🔴 drop cap on a chapter's 1st passage (§ 10 "holy book"): 1st letter serif bold red, 3 lines tall ·
 * th txt beside it = th lines th fit i th narrower column (measured, same width ➡ same breaks) · rest flows full width below
 * not a letter (quote mark, "[") ➡ plain txt
 */
@Composable
private fun DropCapText(t: AnnotatedString, style: TextStyle, lines: Int = 3) {
    // C4 (D-053 b): 3 lines = chapter initial · 2 lines = section initial · both bare red, no box (🦠 #241)
    val first = t.text.indexOfFirst { !it.isWhitespace() }
    // qa_1120 ar shot: splitting th 1st letter breaks shaping i joined scripts (ar · ur) + Indic conjuncts (hi · bn) ➡ plain ¶
    val lang = LocalLang.current
    val splitBreaks = lang.rtl || lang == de.strix.marxversion.data.Lang.HI || lang == de.strix.marxversion.data.Lang.BN
    if (splitBreaks || first < 0 || !t.text[first].isLetter() || t.length < first + 2) { Text(t, style = style); return }
    val cap = t.text[first].toString()
    val rest = t.subSequence(first + 1, t.length)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // D-067 · 🦠 @1120 "bigger + higher": placed by baselines now (was: centred i a 3-line box ➡ Literata's tall ascender 1.18 em pushed th
    //   ink down) · classic rule: cap ink top = line 1's cap height · cap baseline = line N's baseline · Literata capHeight = .70 em
    //   🦠 #241: no gold box any more (chapter cap = same bare red letter, just 3 lines tall)
    val lhPx = with(density) { style.lineHeight.toPx() }
    val base1 = remember(style) { measurer.measure("X", style).firstBaseline }
    val ink = (lines - 1) * lhPx + CAP_H * with(density) { style.fontSize.toPx() }
    val capFs = ink / CAP_H; val capBase = base1 + (lines - 1) * lhPx
    val capStyle = style.copy(color = Ds.red, fontWeight = FontWeight.Bold, fontSize = with(density) { capFs.toSp() },
        lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified, lineHeightStyle = null)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val capLayout = remember(cap, capStyle) { measurer.measure(cap, capStyle) }
        val capDy = (capBase - capLayout.firstBaseline).roundToInt()
        val capW = capLayout.size.width + with(density) { Space.s.roundToPx() }
        val narrow = (constraints.maxWidth - capW).coerceAtLeast(1)
        val split = remember(rest, style, narrow) {
            val l = measurer.measure(rest, style, constraints = Constraints(maxWidth = narrow))
            if (l.lineCount <= lines) rest.length else l.getLineEnd(lines - 1)
        }
        val head = rest.subSequence(0, split)
        val tailStart = (split until rest.length).firstOrNull { !rest.text[it].isWhitespace() } ?: rest.length
        Column {
            // TalkBack: 1 word, not "T · he wealth"
            Row(Modifier.clearAndSetSemantics { text = AnnotatedString(cap + head.text) }) {
                // box = exactly 3 lines (glyph may overhang) ➡ line 4 follows at th normal leading, no gap
                Text(cap, style = capStyle, textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                    modifier = Modifier.width(with(density) { capW.toDp() })
                    .height(with(density) { (style.lineHeight * lines).toDp() })
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .offset { androidx.compose.ui.unit.IntOffset(0, capDy) })
                // D-058 justify: th WHOLE ¶ clipped 2 3 lines (not `head`) ➡ line 3 isn't a last line ➡ stays justified +
                //   keeps its hyphen ("im-" | "mense" below) · same style + width as th measure ➡ same breaks
                Text(rest, style = style, maxLines = lines, overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                    modifier = Modifier.weight(1f))
            }
            if (tailStart < rest.length) Text(rest.subSequence(tailStart, rest.length), style = style)
        }
    }
}

/**
 * 1 Vers. Tap it ➡ action bar (like th bible app): listen · bookmark · note · copy (QA r4: 🔊 left like evywhere, no share i th reader).
 * ✍️ Notiz = th 1 way 2 write on a passage: private, stays on th fon
 * Footnote refs [52] r clickable ➡ dialog w th note (Marx' footnotes = where th roasts live).
 * flash = "Im Buch" landed here ➡ scroll into view + pulse 2× so th eye finds it (QA r4)
 * showRef = "Capital 1,1 · MEW p. 49" over th passage · reader = off (qa_1117 r3: "metadata, usr no need" ➡ page head hs th MEW
 *   page) · Today plan = on (passages fr all over th book)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VerseView(
    vm: AppVm, v: Verse, showActions: Boolean = true, flash: Boolean = false, preview: Boolean = false,
    dropCap: Boolean = false, showRef: Boolean = true,
    sectionCap: Boolean = false,   // C4: section's 1st passage = 2-line red initial
    voiced: Boolean = false,       // 🎧 UX r1 #490: th audiobook reads THIS ¶ now ➡ deeper paper + blue rule left ([BOOK_TINT])

) {
    // remember (QA @1223): vm.mark() = a NEW cold Room flow per call ➡ evy recomposition (each pinch frame) cancelled th
    //   collector + re-ran th SELECT 4 evy visible ¶
    val markFlow = remember(v.id) { vm.mark(v.id) }
    val mark by markFlow.collectAsStateWithLifecycle(null)
    val settings by vm.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var footnote by remember { mutableStateOf<String?>(null) }
    var editNote by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    val lang = LocalLang.current
    val glow = remember { Animatable(0f) }
    val into = remember { BringIntoViewRequester() }
    LaunchedEffect(flash) {
        if (!flash) return@LaunchedEffect
        delay(300)  // page laid out 1st
        into.bringIntoView(Rect(0f, 0f, 1f, 1e5f))   // taller than th page ➡ scroll aligns th passage's TOP 2 th top (dflt = just peek in at th bottom)
        repeat(2) { glow.animateTo(1f, tween(320)); glow.animateTo(0.3f, tween(320)) }
        glow.animateTo(0f, tween(1200))
    }
    val fullTxt = verseText(v)
    // preview (Today plan + feed, big round #3): snippet + "weiterlesen" · 🔊 still reads th whole passage
    var expanded by remember(v.id) { mutableStateOf(false) }
    val cut = if (preview && !expanded) snippet(fullTxt) else null
    val txt = cut ?: fullTxt
    val r = ref(v)
    val textLang = verseLang(v)   // 🔊 voice reads th lang th text is in
    val fallbackNote = when {
        textLang == lang -> ""
        lang == Lang.EN -> tr("(hier kein englischer Absatz — deutsches Original:)", "(no English paragraph here — German original:)")
        textLang == Lang.EN -> tr("(dieser Absatz noch nicht übersetzt — hier: Englisch)", "(this paragraph isn't translated yet — showing English)")
        else -> tr("(dieser Absatz noch nicht übersetzt — hier: Deutsch)", "(this paragraph isn't translated yet — showing German)")
    }
    // 📋 copy feedback = 📳 + inline "Copied" on th control 1.2 s (§ 7: ❌ Toast)
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(1200); copied = false } }
    var linked by remember { mutableStateOf(false) }
    LaunchedEffect(linked) { if (linked) { delay(1200); linked = false } }

    // ✨ anything th usr did (🔖 · ✍️ · old highlight) ➡ goldTint + 1.5dp gold frame r6 = "this one is mine" at a glance
    //   open (menu showing) = 1dp outline frame · flash = red pulse (§ 7 notes)
    val marked = mark?.bookmark == true || mark?.note != null || mark?.highlight != null
    val bg = if (marked) Ds.goldTint else Color.Transparent
    val r6 = MaterialTheme.shapes.extraSmall
    val frame = when {
        glow.value > 0f -> Modifier.border(2.dp, Ds.red.copy(alpha = glow.value), r6)
        open -> Modifier.border(1.dp, Ds.outline, r6)
        marked -> Modifier.border(1.5.dp, Ds.gold, r6)
        else -> Modifier
    }
    val scale = LocalReadScale.current
    val haptic = LocalHapticFeedback.current
    // D-057 (🦠 @1120, swaps D-044): i th 📖 book tap o hold = turn th page (side = finger x) · double-tap = this passage's
    //   menu · outside th book (Today · 📜 scroll) no turn ➡ tap = menu at once, hold = menu + buzz (as b4)
    //   📖: th book's 1 detector does all (🐛 1009: a clickable ¶ = ripple "selection" + 300 ms wait) ➡ here only
    //   report th box + react 2 a double-tap request · TalkBack: custom action "menu" (no click = no ripple)
    val book = LocalBook.current
    if (book != null && showActions) {
        val req = book.menu
        // only requests made AFTER this passage appeared (a re-composed ¶ — page back, 📖 ⬄ 📜 — must not replay th old one)
        val before = remember { req }
        LaunchedEffect(req) { if (req != before && req?.first == v.id) open = !open }
        DisposableEffect(book, v.id) { onDispose { book.boxes.remove(v.id) } }
    }
    val menuLabel = tr("Absatz-Menü", "Passage menu")
    val voicedLabel = tr("wird gerade vorgelesen", "being read aloud")
    val rule = Ds.blue
    Box {
    Column(
        Modifier.fillMaxWidth().bringIntoViewRequester(into).clip(r6).background(bg)
            .then(if (voiced) Modifier.background(Ds.paperDeep).drawBehind { drawRect(rule, size = Size(3.dp.toPx(), size.height)) }
                .semantics { stateDescription = voicedLabel } else Modifier)
            .background(Ds.gold.copy(alpha = 0.45f * glow.value)).then(frame)
            .then(if (showActions && book != null) Modifier
                .onGloballyPositioned { book.boxes[v.id] = it.boundsInWindow() }
                .semantics { customActions = listOf(CustomAccessibilityAction(menuLabel) { open = !open; true }) }
            else if (showActions) Modifier.combinedClickable(
                onClick = { open = !open },
                onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); open = true },
            ) else Modifier)
            .padding(6.dp),
    ) {
        // ref = quiet margin (label-s inkMuted, was bold blue) · 🔖 = gold-deep "kept" mark
        if (showRef || mark?.bookmark == true) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (showRef) r else "", style = MaterialTheme.typography.labelSmall, color = Ds.inkMuted, modifier = Modifier.weight(1f))
            if (mark?.bookmark == true) Icon(painterResource(R.drawable.ic_bookmark), tr("Lesezeichen", "Bookmarked"),
                Modifier.size(16.dp), tint = Ds.goldDeep)
        }
        if (fallbackNote.isNotBlank()) Text(fallbackNote, style = MaterialTheme.typography.bodyMedium, color = Ds.inkMuted)
        val capped = (dropCap || sectionCap) && cut == null
        // remember(txt): was a regex compile + a rebuild o up 2 9 KB o txt on evy recomposition (pinch = per frame)
        val annotated = remember(txt) { buildAnnotatedString {
            var last = 0
            FN_RX.findAll(txt).forEach { m ->
                append(txt.substring(last, m.range.first))
                val n = m.groupValues[1]
                withLink(LinkAnnotation.Clickable("fn$n", TextLinkStyles(SpanStyle(color = Ds.red, fontWeight = FontWeight.Bold))) {
                    footnote = n
                }) { append("[$n]") }
                last = m.range.last + 1
            }
            append(txt.substring(last))
        } }
        // Marx voice: book-body 17/26 serif × readScale (pinch)
        //   + localeList = shown lang ➡ hyphens follow DE / EN / … rules, not th fon's (D-058)
        val body = OmmType.bookBody.let { it.copy(color = Ds.ink, fontSize = it.fontSize * scale, lineHeight = it.lineHeight * scale,
            localeList = androidx.compose.ui.text.intl.LocaleList(LocalLang.current.locale.toLanguageTag())) }
        if (capped) DropCapText(annotated, body, if (dropCap) 3 else 2) else Text(annotated, style = body)
        if (cut != null) MoreChip(tr("weiterlesen · noch ~%d Min.", "read more · ~%d min left").f(readMinutes(fullTxt.drop(cut.length))),
            { expanded = true }, Modifier.padding(top = Space.xs))
        // ✂️ D-135: th book goes on w a table / formula th app hasn't got ➡ say so, right where it was
        else when (if (textLang == Lang.EN) v.gapEn else v.gap) {
            "t" -> tr("Hier lässt die App eine Tabelle weg.", "The app leaves out a table here.")
            "l" -> tr("Hier lässt die App eine kurze Stelle weg (Zeile oder Formel).", "The app leaves out a short bit here (a line or a formula).")
            else -> null
        }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Ds.inkMuted, modifier = Modifier.padding(top = Space.xs)) }
        // ✍️ margin note: shown inline as a NoteBubble · tap it (or Notiz) = edit right here, same bubble, no popup
        // QA r4: no Save/Cancel words · QA r5: no ★ either · any tap (away o on th field) = close · changed ➡ saved · blank ➡ note gone
        if (editNote) {
            var draft by remember { mutableStateOf(mark?.note ?: "") }
            var hadFocus by remember { mutableStateOf(false) }
            var closed by remember { mutableStateOf(false) }
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            // ⌨️ qa_1116 r2.5: keyboard up ➡ scroll th whole editor above it, not just th caret line
            val noteInto = remember { BringIntoViewRequester() }
            val ime = WindowInsets.ime.getBottom(LocalDensity.current)
            LaunchedEffect(ime) { if (ime > 0) { delay(80); noteInto.bringIntoView() } }
            DisposableEffect(Unit) { onDispose { NoteFocus.bounds = null } }
            val commit = {
                if (!closed) {
                    closed = true
                    val t = draft.trim()
                    if (t != (mark?.note ?: "")) vm.note(v.id, t)   // blank ➡ vm drops th note
                    editNote = false
                }
            }
            Column(Modifier.fillMaxWidth().bringIntoViewRequester(noteInto).onGloballyPositioned { NoteFocus.bounds = it.boundsInRoot() }) {
                NoteBubble {
                    val style = MaterialTheme.typography.bodyMedium.copy(color = Ds.blue)
                    androidx.compose.foundation.text.BasicTextField(draft, { draft = it }, textStyle = style, minLines = 2,
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Ds.blue),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged {
                            if (it.isFocused) hadFocus = true else if (hadFocus) commit()
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        decorationBox = { inner ->
                            if (draft.isEmpty()) Text(tr("Deine Randnotiz …", "Your margin note …"), style = style.copy(color = Ds.inkMuted))
                            inner()
                        })
                }
            }
        } else mark?.note?.let {
            NoteBubble(if (showActions) Modifier.clickable { editNote = true } else Modifier, at = mark?.updatedAt,
                onEdit = if (showActions) ({ editNote = true }) else null) { Text(it) }
        }

        // verse menu = ActionItem Bare ×5 on a paperHi strip r12 under th verse (§ 10 · D-018: 🔊 · 🔖 · ✍️ · 📋 · 🔗 #618)
        if (showActions && open) {
            val listen = LocalBookListen.current
            val hasBook = vm.book.collectAsStateWithLifecycle().value.manifest != null
            val reading = vm.bookPlayer.now.collectAsStateWithLifecycle().value == "b:${v.id}"
            val strip = MaterialTheme.shapes.medium
            Row(Modifier.fillMaxWidth().padding(top = Space.s).clip(strip).background(Ds.paperHi).border(1.dp, Ds.line, strip)
                .padding(vertical = Space.xs)) {
                // 🔊 D-101 (🦠 @1205 "Vorlesen triggers Android TTS ➡ th voice shd play fr there"): th audiobook fr THIS ¶
                //   (not loaded ➡ th same ask / wish as th reader's 🎧) · being read ➡ Stopp · no book manifest ➡ no btn
                if (listen != null && hasBook) Action(R.drawable.ic_volume, if (reading) tr("Stopp", "Stop") else tr("Vorlesen", "Listen"),
                    if (reading) Ds.red else Ds.blue) {
                    if (reading) vm.bookPlayer.stop() else listen(v.kap, v.id)
                }
                Action(if (mark?.bookmark == true) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border,
                    tr("Lesezeichen", "Bookmarx"), if (mark?.bookmark == true) Ds.goldDeep else Ds.blue) { vm.bookmark(v.id) }
                Action(R.drawable.ic_note, tr("Notiz", "Note"), if (mark?.note != null) Ds.goldDeep else Ds.blue) { editNote = !editNote }
                Action(R.drawable.ic_copy, if (copied) tr("Kopiert ✓", "Copied ✓") else tr("Kopieren", "Copy")) {
                    copyText(ctx, "${lang.quote(txt)}\n— Karl Marx, $r")
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    copied = true
                }
                // 🔗 #618: link 2 THIS ¶ ➡ paste i a chat ➡ th oth reader taps ➡ same place
                Action(R.drawable.ic_link, if (linked) tr("Link kopiert ✓", "Link copied ✓") else tr("Link", "Link")) {
                    copyText(ctx, "$r\n${bookLink(v.id)}")
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    linked = true
                }
            }
        }
        if (showActions && marked) HookNote(Hook.INVESTMENT, settings.testMode)
    }
    // 🎧 🦠 @1205: small headphones on th ¶ being read (+ th tint) ➡ spot th voice at a glance
    //   #761: i th gap above th ¶, not on its 1st line (it covered th last letters)
    if (voiced) Text("🎧", style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.TopEnd).offset(y = (-12).dp).clearAndSetSemantics {})
    }

    footnote?.let { n ->
        val note = vm.content.note(v.kap, n)
        val own = LocalFull.current?.fn?.get("${v.kap}:$n")
        val body = when {
            note == null -> "?"
            own != null -> own
            lang != Lang.DE && note.en.isNotBlank() -> note.en
            else -> note.de
        }
        MarxDialog({ footnote = null }, title = tr("Fußnote", "Footnote") + " $n") {
            Text(body, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif), color = Ds.ink)
        }
    }
}

/** icon + label below ➡ thin wrapper over ds `ActionItem` Bare (L0 @1114: label 10 ➡ 12sp, label-m) · 48 target */
@Composable
private fun RowScope.Action(icon: Int, label: String, tint: Color = Ds.blue, onClick: () -> Unit) =
    ActionItem(icon, label, onClick, Modifier.weight(1f).heightIn(min = Space.tap), style = ActStyle.Bare, tint = tint, labelColor = Ds.blue)

/** section heading inside a chapter (+ feed) = book-head serif red rubric */
@Composable
fun SectionTitle(text: String) = Text(
    text, style = OmmType.bookHead, color = Ds.red,
    modifier = Modifier.padding(top = Space.l, bottom = Space.xs).asHeading(),
)

@Composable
fun Gap(dp: Int = 12) = androidx.compose.foundation.layout.Spacer(Modifier.padding(top = dp.dp))
