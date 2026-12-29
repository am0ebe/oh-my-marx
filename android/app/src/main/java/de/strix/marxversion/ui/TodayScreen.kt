package de.strix.marxversion.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import java.time.format.TextStyle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.height
import de.strix.marxversion.logic.planIndex
import de.strix.marxversion.logic.dailyPool
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.strix.marxversion.R
import de.strix.marxversion.data.DayLog
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.T
import de.strix.marxversion.data.Verse
import de.strix.marxversion.data.f
import de.strix.marxversion.logic.Cell
import de.strix.marxversion.logic.DayTime
import de.strix.marxversion.logic.Feast
import de.strix.marxversion.logic.NERVT
import de.strix.marxversion.logic.cardJustFilled
import de.strix.marxversion.logic.cardsDone
import de.strix.marxversion.logic.chain
import de.strix.marxversion.logic.marxoskop
import de.strix.marxversion.logic.readingDays
import de.strix.marxversion.logic.stampCard
import de.strix.marxversion.logic.streak
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.asHeading
import de.strix.marxversion.ui.ds.PlanAccents
import de.strix.marxversion.ui.ds.Shapes
import de.strix.marxversion.logic.streakInfo
import de.strix.marxversion.logic.streakGame
import de.strix.marxversion.logic.today
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private val NERVT_LABEL = mapOf(
    "chef" to T("Chef", "Boss"), "ueberstunden" to T("Überstunden", "Overtime"), "lohn" to T("Lohn", "Wages"),
    "miete" to T("Miete", "Rent"), "konsum" to T("Konsum", "Shopping"), "ki" to T("KI & Maschinen", "AI & machines"),
    "krise" to T("Krise", "Crisis"),
)

// 🎟️ RANKS + rank() ➡ ui/Moments.kt (C2: Beförderung + My Capital use them too)

/** first n words + "…" (zh: no spaces ➡ chars) */
private fun teaser(s: String, lang: Lang, words: Int = 8) =
    if (lang == Lang.ZH) s.take(words * 2) + "…" else s.split(" ").let { w -> w.take(words).joinToString(" ") + if (w.size > words) " …" else "" }

/** 🎉 / 🌅 — real calendar + clock, or th 🪝 preview (only w Testmodus o th DEV switch, D-095) */
@Composable
private fun feastNow(vm: AppVm): Feast? = AppVm.feastShown(vm.feastPreview.collectAsStateWithLifecycle().value,
    vm.settings.collectAsStateWithLifecycle().value, de.strix.marxversion.logic.Now.date())

private const val DEFAULT_PLAN = "30tage"
private const val LUDDITES = "ludditen"   // data/plans_extra.json
// 📚 plan card + its accent + tomorrow's teaser ➡ ui/PlanToday.kt (Plans tab top, 🦠 @1205)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(vm: AppVm, askNotif: () -> Unit, openChapter: (String, String) -> Unit, openPlans: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    val reroll by vm.reroll.collectAsStateWithLifecycle()
    val timePrev by vm.timePreview.collectAsStateWithLifecycle()
    val feast = feastNow(vm)
    val dt = timePrev?.takeIf { AppVm.previewOn(s) } ?: DayTime.at(de.strix.marxversion.logic.Now.time().hour)
    val speaker = rememberSpeaker()
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val openHooked = LocalOpenHooked.current
    val vod = remember(today(), reroll, feast) { vm.verseOfDay(reroll, feast) }
    val rw = remember { RewardState() }   // 🎉 Amen + 🧪 chips ➡ th same dialogs as th Plans tab (ui/PlanToday.kt)
    val doneToday = days.any { it.date == today() }
    // 🃏 cards: 🔮 pull down = oracle card · 📳 shake = crisis card (+ red flash) — both land i front i th carousel
    val extras by vm.extraCards.collectAsStateWithLifecycle()
    val jump by vm.homeJump.collectAsStateWithLifecycle()
    // 🎉 fx = th app's 1 celebration queue (Fx.kt, MainActivity host) ➡ nvr on top o a badge dialog · was 4 direct overlays
    val fx = LocalCelebrations.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val roast: () -> Unit = {
        vm.content.verses.filter { it.polemic && it.quoteDe.isNotBlank() }.randomOrNull()?.let {
            vm.addCard(CardItem(it, CardItem.Kind.KRISE)); fx?.play(Fx.Krise)
            if (de.strix.marxversion.logic.Orden.KRISE !in vm.orden.value) vm.flag("krise:" + System.currentTimeMillis())   // 1 flag per shake, stops once earned
 scope.launch { scroll.animateScrollTo(0) }
        }
    }
    val oracleCard: (Verse?) -> Unit = { v -> v?.let { vm.addCard(CardItem(it, CardItem.Kind.ORAKEL)); scope.launch { scroll.animateScrollTo(0) } } }
    val oracleNow: () -> Unit = { oracleCard(dailyPool(vm.content.verses).randomOrNull()) }
    ShakeDetector { roast() }
    // Amen on today's card: 📳 thump + toast · ☭ swoosh · full Stempelkarte ➡ 🎉 confetti
    val total = readingDays(days)
    val fills = !doneToday && cardJustFilled(total + 1)
    val amenMsg = if (fills) tr("🏅 Stempelkarte voll! Neuer Rang: %s", "🏅 Stamp card full! New rank: %s").f(tr(rank(cardsDone(total + 1) - 1)))
        else tr("☭ Lesetag gezählt — 🔥 %d", "☭ Reading day counted — 🔥 %d").f(streak(days) + 1)
    // 🏆 C2: wh today's reading day would bring (computed b4 th log lands) ➡ T3 milestone · T4 Beförderung
    val gameAfter = remember(days) { streakGame(days + DayLog(today(), "losung", 0)) }
    LaunchedEffect(total) { fx?.gold = cardsDone(total) >= 7 }   // 🎖️ level-7 perk: gold ☭ swoosh (D-063)
    val amen: (Verse) -> Unit = { v ->
        Toast.makeText(ctx, amenMsg, Toast.LENGTH_LONG).show()
        buzz(ctx, longArrayOf(0, 40, 60, 90))
        fx?.play(Fx.Check)   // D-039: quote-of-th-day = small ✓ pop only · ☭ swoosh = plan day done
        // D-049: Amen day hits a milestone ➡ ✓ ➡ T3 directly (no pane) · full card ➡ T4 (milestone = its 2nd line)
        if (!doneToday && fx != null) {
            if (fills) { rw.rankUp = cardsDone(total + 1) - 1; rw.moment = gameAfter.milestoneToday; fx.reward("rank") }
            else gameAfter.milestoneToday?.let { rw.moment = it; fx.reward("milestone") }
        }
        vm.amen(v.id)   // AFTER play ➡ a new badge dialog queues behind th fx
    }
    // 🏠 Home tab tap ➡ scroll 2 top (th carousel jumps 2 card 1 itself)
    LaunchedEffect(jump) { if (jump > 0) scroll.animateScrollTo(0) }
    // 📖 evy1 i a plan: nothing chosen yet (once th prefs r really loaded) ➡ dflt = th flagship
    val prefsReady by vm.prefsReady.collectAsStateWithLifecycle()
    LaunchedEffect(prefsReady, s.activePlan, s.planStart) {
        if (prefsReady && s.activePlan == null && s.planStart == null && vm.content.plan(DEFAULT_PLAN) != null) vm.startPlan(DEFAULT_PLAN)
    }
    // 🚀 launcher shortcut "Orakel" / "Krise!"
    val req by vm.popRequest.collectAsStateWithLifecycle()
    LaunchedEffect(req) {
        when (req) { "oracle" -> oracleNow(); "krise" -> roast() }
        if (req != null) vm.popRequest.value = null
    }

    PullToRefreshBox(isRefreshing = false, onRefresh = { oracleNow() }) {
    Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(vertical = 12.dp)) {
        // ── 🆕 newer version ➡ tap = UpdateDialog: download + Android's install dialog (QA r5, was: open th web page) ──
        val upd by vm.update.collectAsStateWithLifecycle()
        upd?.let { u ->
            Card(onClick = { vm.openUpdate() },
                colors = CardDefaults.cardColors(containerColor = Gold.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp)) {
                Text(tr("🆕 Version %s ist da — antippen = installieren (deine Daten bleiben)", "🆕 Version %s is out — tap = install (your data stays)").f(u.version),
                    fontSize = 14.sp, modifier = Modifier.padding(12.dp))
            }
        }
        // ── ✔️ update went thru (DEV) · 💾 fresh install: saved data back? (D-128) ──
        UpdateWorkedCard(vm, Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp))
        BringBackCard(vm, Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp))
        // ── 🔥 streak widget on top (@1112): chain + week + Stempelkarte = th 1st thing u see ──
        // Column, not Box: Hero emits th widget + its 4 HookNotes as siblings ➡ i a Box they stacked ON th hero (qa_1117 r3 🐛 "top hook occludes")
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) { Hero(days, feast, dt, s.testMode) }   // D-036 = A (🦠 @1116)
        // ── 🃏 th cards (Hooked: reward right at th door) ──
        CardCarousel(vm, extras, vod?.let { CardItem(it, CardItem.Kind.TODAY, 0, feast) }, doneToday, speaker, jump, openChapter, amen)
        Column(Modifier.padding(horizontal = 16.dp)) {
            // 👥 Mitlesen: today's crowd (only if switched on + server reachable)
            val crowd by vm.crowd.collectAsStateWithLifecycle()
            LaunchedEffect(s.community) { vm.refreshCrowd() }
            crowd?.let { c ->
                Text(tr("👥 Heute lesen %d mit · %d × Amen ☭", "👥 %d reading along today · %d × Amen ☭").f(c.readersToday, c.amenToday),
                    fontSize = 12.sp, color = Red, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                HookNote(Hook.SOCIAL, s.testMode)
            }
            HookNote(Hook.POPUP, s.testMode)
            HookNote(Hook.TINY, s.testMode)
            HookNote(Hook.VARIABLE, s.testMode)
            HookNote(Hook.SHARE, s.testMode)
        }
        Gap(16)
    Column(Modifier.padding(horizontal = 16.dp)) {
        // ── 🪝 Hooked mode panel: explainer + test buttons ──
        // 🐛 qa_1120: DEV "unlock all" didn't reach th moments ➡ th workbench showed w Testmodus OR DEV unlock
        // #438 · D-095: own DEV switch now (🎉 Vorschau, dflt off) ➡ unlock-all no longer drags th workbench + feast look in
        if (AppVm.previewOn(s)) {
            val soon = tr("🔔 kommt in ein paar Sekunden", "🔔 arriving in a few seconds")
            Card(colors = CardDefaults.cardColors(containerColor = Ds.hook), modifier = Modifier.padding(bottom = 12.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text(tr("🪝 Hooked-Modus — Werkbank", "🪝 Hooked mode — workbench"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(onClick = openHooked, label = { Text(tr("📖 Hooked erklärt", "📖 Hooked explained")) })
                        AssistChip(onClick = { vm.reroll.value++ }, label = { Text(tr("🎲 Neuer Vers", "🎲 New verse")) })
                        AssistChip(onClick = { askNotif(); vm.testNotifNow(); Toast.makeText(ctx, soon, Toast.LENGTH_SHORT).show() },
                            label = { Text(tr("🔔 Benachrichtigung", "🔔 Notification")) })
                        AssistChip(onClick = { vm.forcePopup.value = true }, label = { Text(tr("🌅 Losung-Popup", "🌅 Verse popup")) })
                        // 🧪 C2 moments, 1 chip each (qa_1120): ⏱️ Stempeluhr (+ "Moment ▸" ➡ T3) · 🏅 Meilenstein · 🎖️ Beförderung
                        listOf<Pair<String, () -> Unit>>(
                            tr("⏱️ Stempeluhr", "⏱️ Time clock") to { rw.moment = 14; fx?.reward("dayDone") ?: run { rw.celebrate = true }; fx?.reward("milestone") },
                            tr("🏅 Meilenstein", "🏅 Milestone") to { rw.moment = 14; fx?.reward("milestone") },
                            tr("🎖️ Beförderung", "🎖️ Promotion") to { rw.rankUp = 2; rw.moment = null; fx?.reward("rank") },
                        ).forEach { (label, go) -> AssistChip(onClick = go, label = { Text(label) }) }
                        AssistChip(onClick = { vm.testNextFeast() },
                            label = { Text(tr("🎉 Feiertag: %s", "🎉 Holiday: %s").f(feast?.emoji ?: "—")) })
                        AssistChip(onClick = { vm.testNextTime() }, label = { Text(tr("🌅 Tageszeit", "🌅 Time of day")) })
                        AssistChip(onClick = { vm.testUndoDay() }, label = { Text(tr("↩️ Heute zurücksetzen", "↩️ Reset today")) })
                    }
                }
            }
        }

        Gap(8)

        // ── 📚 Leseplan ➡ Plans tab top (🦠 @1205 "declutter frontpage, mk marxoscope ⬄ quote connection clearer") · here 1 slim link ──
        PlanLink(vm, openPlans)
        Gap(24)

        // ── Marxoskop: "Was nervt?" ──
        Text(tr("🔮 Marxoskop — was nervt dich gerade?", "🔮 Marxoscope — what's bugging you?"), fontWeight = FontWeight.Bold,
            modifier = Modifier.asHeading())
        var kiAsk by remember { mutableStateOf(false) }
        var kiTapped by remember { mutableStateOf(false) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NERVT.keys.forEach { k ->
                // answer = a card, flies 2 th front o th deck up top
                FilterChip(selected = false, onClick = { oracleCard(marxoskop(vm.content.verses, k)); if (k == "ki") kiTapped = true },
                    label = { Text(tr(NERVT_LABEL.getValue(k))) })
            }
        }
        // 🤖 KI chip ➡ link straight 2 th Ludditen plan (#6, QA @1112 "link directly to AI")
        if (kiTapped && s.activePlan != LUDDITES && vm.content.plan(LUDDITES) != null) {
            Card(onClick = { kiAsk = true }, colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(tr("🤖 Mehr davon? 7 Tage „Maschinenstürmer & KI“ — Kapitel 13 + was es heute heißt ➡",
                    "🤖 Want more? 7 days of “Luddites & AI” — chapter 13 + what it means today ➡"),
                    fontSize = 14.sp, modifier = Modifier.padding(12.dp))
            }
        }
        if (kiAsk) MarxDialog({ kiAsk = false }, title = tr("Plan wechseln?", "Switch plan?"), actions = {
            TextButton(onClick = { kiAsk = false }) { Text(tr("Später", "Later")) }
            Button(onClick = { kiAsk = false; kiTapped = false; vm.startPlan(LUDDITES) }) { Text(tr("🤖 Los", "🤖 Start")) }
        }) {
            Text(tr("Dein jetziger Plan bleibt gespeichert — du kannst jederzeit unter „Pläne“ zurück.",
                "Your current plan stays saved — switch back any time under “Plans”."))
        }
        HookNote(Hook.FORER, s.testMode)
        // (pull/shake hint lives only under th cards: down here "pull down" doesn't work ➡ misleading, rm'd @1104)
        Gap(40)
        // (📜 endless feed = th reader's 📜 mode now, qa_1116 Q4/Q7 · Home ends at Marxoskop)

        // 🎉 Stempeluhr · T3 Meilenstein · T4 Beförderung (Amen + 🧪 chips) = same dialogs as th Plans tab ➡ ui/PlanToday.kt
        RewardDialogs(vm, rw)
    }
    }  // inner padded Column
    }  // PullToRefreshBox

}

/**
 * 🌅 hero (à la Insight Timer's streak widget, @1106): gradient by time o day (or 🎉 feast) · nudge title
 * ("Save your chain!") · this week Mo–Su (✓ read · red ! = today still open · 🕊 Sabbat) · streak nr i a red star ·
 * 🎟️ Stempelkarte (🎁 gifts · ☭ earned · red ! = today's stamp waiting) + "N more days to <rank>".
 * ✔️ D-036 = A (🦠 @1116): this hero as it was b4 th ds work · B (bigger) + compact + collapse ❌ · git: 384cbab
 */
@Composable
private fun Hero(days: List<DayLog>, feast: Feast?, dt: DayTime, hooked: Boolean) {
    val white = Color.White
    // C2 · D-045 c: hero = streak world only (★ tier + ✊ + week + nxt-milestone bar) · stamps + rank ➡ Stempeluhr + My Capital
    val g = remember(days) { streakGame(days) }
    val st = g.streak; val rest = g.rest
    val today = de.strix.marxversion.logic.Now.date()
    val read = days.map { it.date }.toSet()
    val doneToday = today.toString() in read
    val level = cardsDone(read.size)   // 🎖️ perks (D-050): 1 gold rim · 5 gear rim · 7 gold star
    val heroShape = RoundedCornerShape(18.dp)
    val stops = remember(feast, dt) { (feast?.colors ?: dt.colors).take(3) }
    // scrim per stop (D-108): white txt stays readable on light stops · was a flat 15 % = 1.4 : 1 on 🐣 yellow / 🇫🇷 white
    val scrim = remember(stops) { de.strix.marxversion.logic.heroScrim(stops).map { Color.Black.copy(alpha = it) } }
    Column(
        Modifier.fillMaxWidth().clip(heroShape)
            .then(if (level >= 1) Modifier.border(2.dp, de.strix.marxversion.ui.ds.Ds.gold, heroShape) else Modifier)
            .background(Brush.verticalGradient(stops.map { Color(it) }))
            .background(Brush.verticalGradient(scrim))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 🥚 D-066: feast ➡ th day's egg pops in left o th title (same art as th launcher icon)
            if (feast != null) de.strix.marxversion.ui.ds.EggPop(feast, Modifier.padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (st == 1) tr("1 Tag Lesekapital akkumuliert", "1 day of reading capital accumulated")   // qa_1117: was "1 days"
                    else if (st > 0) tr("%d Tage Lesekapital akkumuliert", "%d days of reading capital accumulated").f(st)
                    else tr("Schön, dass du da bist", "Good to see you"), color = white, fontSize = 13.sp)   // ♿ small txt on th hero = full white (was 90 % = 4.4 : 1)
                Text(when {
                    doneToday -> tr("Schicht erledigt", "Shift done")   // ✓ lives i th week row · "akkumuliert" only once (@1107)
                    st > 0 -> tr("Weiter geht's!", "Keep it rolling!")
                    else -> tr("Fang heute an!", "Start today!")
                }, color = white, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, lineHeight = 28.sp,
                    modifier = Modifier.asHeading())
                Gap(4)
                Text(feast?.let { it.emoji + "  " + tr(it.greet) } ?: tr(dt.greetOn(today)), color = white,
                    fontSize = 13.sp, lineHeight = 17.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                de.strix.marxversion.ui.ds.StreakStar(st, g.tier, level = level, feast = feast)
                if (g.strikes > 0 || st >= 7) de.strix.marxversion.ui.ds.StrikeSlots(g.strikes, Modifier.padding(top = 2.dp))
            }
        }
        Gap(12)
        // this week, Mo ➡ Su (Insight Timer: ✓ · ! · letters)
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val lang = LocalLang.current
        // ♿ #693: open days = dark disc + full-white letter (was a white-tinted disc + 70 % white letter = 2.3 : 1 · th disc
        //   lightened th very ground th letter sat on) ➡ ≥ 3 : 1 on evy gradient (D-108 holds white-on-hero ≥ 3, a dark disc
        //   only adds) · each disc says its day + state (TalkBack read "M, T, W…") · CompactScale: th letter fits its disc at 200 %
        // Unicode's own 1-letter days 4 Urdu = "M T W" (#769) ➡ 1st letter o th short name (پیر ➡ پ)
        fun letter(d: LocalDate) = if (lang == Lang.UR) d.dayOfWeek.getDisplayName(TextStyle.SHORT, lang.locale).take(1)
            else d.dayOfWeek.getDisplayName(TextStyle.NARROW, lang.locale)
        val sRead = tr("gelesen", "read"); val sRest = tr("Ruhetag", "rest day"); val sStrike = tr("Streiktag", "strike day")
        val sOpen = tr("heute, noch offen", "today, still open"); val sMissed = tr("nicht gelesen", "not read")
        de.strix.marxversion.ui.ds.CompactScale { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0L..6L).map { monday.plusDays(it) }.forEach { d ->
                val isRead = d.toString() in read
                val (bg, fg, txt) = when {
                    isRead -> Triple(white, Color(0xFF1D1230), "✓")
                    d in rest -> Triple(de.strix.marxversion.ui.ds.Ds.blue, white, "🕊")   // qa_1120: white dove on blue (was on white = invisible)
                    d in g.struck -> Triple(de.strix.marxversion.ui.ds.Ds.red, white, "✊")   // ✊ Streiktag: red, white fist
                    d == today -> Triple(Color.Black.copy(alpha = 0.28f), white, letter(d))   // open today = letter, no "!"
                    else -> Triple(Color.Black.copy(alpha = if (d.isAfter(today)) 0.10f else 0.18f), white, letter(d))
                }
                val state = when { isRead -> sRead; d in rest -> sRest; d in g.struck -> sStrike; d == today -> sOpen; d.isBefore(today) -> sMissed; else -> "" }
                val spoken = d.dayOfWeek.getDisplayName(TextStyle.FULL, lang.locale) + if (state.isEmpty()) "" else ", $state"
                Box(Modifier.size(34.dp).clip(CircleShape).background(bg)
                    .then(if (d == today) Modifier.border(2.5.dp, white, CircleShape) else Modifier)   // today = ring
                    .semantics(mergeDescendants = true) { contentDescription = spoken }, contentAlignment = Alignment.Center) {
                    Text(txt, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        } }
        if (rest.isNotEmpty()) Text(tr("🕊️ Sabbat-Joker eingelöst — 1 Ruhetag pro Woche bricht die Kette nicht.",
            "🕊️ Sabbath joker used — 1 rest day per week doesn't break the chain."), color = white, fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp))
        g.strikeUsedLast?.takeIf { it in g.struck && !it.isBefore(today.minusDays(6)) }?.let {
            Text(tr("✊ Streiktag eingelöst — die Kette hält.", "✊ Strike day used — the chain holds."),
                color = white, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 2.dp))
        }
        // 📉 D-047 Abschreibung: tier above th streak's own = capital writing itself off · copy 1× = only th day aftr a missed day
        val y = today.minusDays(1)
        val missedYesterday = y.toString() !in read && y !in rest && y !in g.struck
        if (g.depreciating && missedYesterday) Text(tr("Dein Lesekapital schreibt sich ab — langsam. Ein Tag reicht, um es zu stoppen.",
            "Your reading capital is depreciating — slowly. One day is enough to stop it."),
            color = white, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 2.dp))
        Gap(12)
        // 🎯 nxt milestone bar (D-045 c · goal gradient) · stamp row + rank ➡ Stempeluhr pane + My Capital
        MilestoneBar(st, g.next, Modifier.fillMaxWidth())
    }
    HookNote(Hook.STREAK, hooked)
    HookNote(Hook.MILESTONE, hooked)
    HookNote(Hook.SABBATH, hooked)
    HookNote(if (feast != null) Hook.FEAST else Hook.DAYTIME, hooked)
}

// ★ StreakStar (tier ornaments + ✊ slots) ➡ ui/ds/Emblem.kt (C2)

// 🌅 CardDialog + LosungPopup (fullscreen daily card · verse-share preview) rm'd @1113 (QA r4): cards live on Home since @1106,
//    verse share gone fr th reader ➡ both were dead · git: d0ea734
