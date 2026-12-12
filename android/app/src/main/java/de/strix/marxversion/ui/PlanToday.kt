package de.strix.marxversion.ui

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.strix.marxversion.R
import de.strix.marxversion.data.DayLog
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.f
import de.strix.marxversion.logic.cardJustFilled
import de.strix.marxversion.logic.cardsDone
import de.strix.marxversion.logic.chain
import de.strix.marxversion.logic.planIndex
import de.strix.marxversion.logic.readingDays
import de.strix.marxversion.logic.stampCard
import de.strix.marxversion.logic.streakGame
import de.strix.marxversion.logic.today
import de.strix.marxversion.ui.ds.PlanAccents
import de.strix.marxversion.ui.ds.Shapes
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// 📚 th active plan's day (🦠 @1205 "mv cur leseplan snippet 2 th 2nd tab, top o plans" ➡ Today = cards + Marxoskop only)
//   Plans tab top = this card · Today = 1 slim link ([PlanLink]) · rewards (☭ ➡ Stempeluhr ➡ T3 ➡ T4) = [RewardDialogs], same on both tabs

private val PlanAccent = PlanAccents[1]  // plan card accent (aubergine = Plans-tab 2nd colour)

/** ❓ C7 teaser 4 tomorrow (D-048 c): plan day's `qd`/`qe` · fallback = 1st sentence o its Andacht ending i "?" · else null (nvr a cut verse) */
private fun teaseOf(d: de.strix.marxversion.data.PlanDay?, lang: Lang): String? {
    d ?: return null
    val q = if (lang == Lang.DE) d.teaseDe else d.teaseEn.ifBlank { d.teaseDe }
    if (q.isNotBlank()) return q
    val a = if (lang == Lang.DE) d.andachtDe else d.andachtEn
    return Regex("[^.!?]*\\?").find(a)?.value?.trim()?.takeIf { it.length in 8..140 }
}

/** 🎉 th reward dialogs' state, 1 per tab (Today: Amen + 🧪 chips · Plans: "Tag geschafft") */
class RewardState {
    var celebrate by mutableStateOf(false)
    var rankUp by mutableStateOf<Int?>(null)
    var moment by mutableStateOf<Int?>(null)      // T3 milestone due (streak count) · null = none
    var nextTeaser by mutableStateOf<String?>(null)
}

/** 🎉 Day complete (queued slot, aftr th ☭) · `celebrate` = direct (🧪 test chip, no queue) · 🏅 T3 Meilenstein · 🎖️ T4 Beförderung
 *  ⏱️ C2 Stempeluhr (D-048) · shown aftr th log landed ➡ `days` = incl today */
@Composable
fun RewardDialogs(vm: AppVm, st: RewardState) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    val fx = LocalCelebrations.current
    val dayDoneDialog: @Composable (() -> Unit) -> Unit = { close ->
        val g = remember(days) { streakGame(days) }
        val tot = readingDays(days)
        StempeluhrPane(stampCard(tot), cardsDone(tot) + 1 - (if (stampCard(tot).filled == 0) 1 else 0), g.streak, g.tier,
            tr(shiftLine()), st.nextTeaser, more = fx?.queued?.isNotEmpty() == true, hooked = s.testMode, onClose = close, level = cardsDone(tot))
    }
    RewardSlot("dayDone") { done -> dayDoneDialog(done) }
    if (st.celebrate) dayDoneDialog { st.celebrate = false }
    // 🏅 T3 Meilenstein (D-046) · ✊ token if earned today
    RewardSlot("milestone") { done ->
        val g = remember(days) { streakGame(days) }
        val n = st.moment ?: g.streak
        MilestoneScreen(n, maxOf(g.tier, de.strix.marxversion.logic.tierOf(n)), best = n >= g.best, chain = chain(days),
            strikeEarned = g.strikeEarnedToday, hooked = s.testMode) { st.moment = null; done() }
    }
    // 🎖️ T4 Beförderung (D-050) · same-day milestone = 2nd line
    RewardSlot("rank") { done ->
        PromotionScreen(st.rankUp ?: 0, readingDays(days), st.moment, s.testMode) { st.rankUp = null; st.moment = null; done() }
    }
}

/** Today's leftover: 1 slim line ➡ th Plans tab (no plan ➡ "pick 1") */
@Composable
fun PlanLink(vm: AppVm, openPlans: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    val plan = s.activePlan?.let { vm.content.plan(it) }
    val label = if (plan == null) tr("📚 Leseplan wählen — Kapital in kleinen Hostien", "📚 Pick a reading plan — Capital in communion-wafer portions")
    else {
        val done = days.filter { it.planId == plan.id }
        val n = plan.daysFor(s.planVer).size
        when (val idx = planIndex(done, n)) {
            null -> "🏁 " + planTitle(plan)
            else -> (if (done.any { it.date == today() }) "✔️ " else "📚 ") + tr("Leseplan · Tag %d von %d", "Reading plan · day %d of %d").f(idx + 1, n) + " ➡"
        }
    }
    de.strix.marxversion.ui.ds.TextBtn(label, openPlans, Modifier.fillMaxWidth().testTag("planLink"))
}

/** 🎧 Leseplan voice (🦠 @1205 "a diff audio xp, no lower bar, same voice 4 th leseplan stuff only"):
 *  th book's opus clips 4 th day's verses, 1 aftr th oth, then stop · nvr th book player / its bar · [playing] = verse id */
class PlanVoice(ctx: Context) {
    private val app = ctx.applicationContext
    var playing by mutableStateOf<String?>(null); private set
    private var mp: MediaPlayer? = null
    private val queue = ArrayDeque<Pair<String, File>>()

    fun play(items: List<Pair<String, File>>) {
        stop()
        queue.addAll(items)
        next()
    }

    private fun next() {
        mp?.release(); mp = null
        val (id, f) = queue.removeFirstOrNull() ?: run { playing = null; return }
        val p = MediaPlayer()
        val ok = runCatching {
            p.setDataSource(app, android.net.Uri.fromFile(f))
            p.setOnCompletionListener { next() }
            p.setOnErrorListener { _, _, _ -> next(); true }
            p.prepare(); p.start()
        }.isSuccess
        if (!ok) { p.release(); next(); return }   // bad clip = skip it, not th whole day
        mp = p; playing = id.removePrefix("b:")
    }

    fun stop() { queue.clear(); mp?.run { runCatching { stop() }; release() }; mp = null; playing = null }
}

/** 1 per screen, stops when th screen leaves (a lazy list item wd stop it on scroll) */
@Composable
fun rememberPlanVoice(): PlanVoice {
    val ctx = LocalContext.current
    val v = remember { PlanVoice(ctx) }
    DisposableEffect(Unit) { onDispose { v.stop() } }
    return v
}

/** th active plan's card (was Today's "Lesepläne" block) · Plans tab top */
@Composable
fun PlanToday(vm: AppVm, st: RewardState, voice: PlanVoice) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    val lang = LocalLang.current
    val fx = LocalCelebrations.current
    val plan = s.activePlan?.let { vm.content.plan(it) } ?: run {
        Text(tr("📚 Noch kein Leseplan — such dir unten einen aus.", "📚 No reading plan yet — pick one below."),
            style = MaterialTheme.typography.bodyMedium, color = PlanAccent)
        return
    }
    val doneToday = days.any { it.date == today() }
    val gameAfter = remember(days) { streakGame(days + DayLog(today(), "losung", 0)) }
    val done = days.filter { it.planId == plan.id }
    val planToday = done.firstOrNull { it.date == today() }
    // 🔢 D-042: th cut u started on (a re-cut plan nvr shifts ur days) · pinned = old cut ➡ idx-keyed translations skipped
    val planDays = plan.daysFor(s.planVer)
    val pinned = planDays !== plan.days
    val idx = planIndex(done, planDays.size)
    val accent = PlanAccent
    if (idx == null) {
        // 🏁 finished: nvr show th last page again
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(2.dp, Gold)) {
            Column(Modifier.padding(16.dp)) {
                Text("🏁 " + tr("Plan übererfüllt!", "Plan overfulfilled!"), fontWeight = FontWeight.Bold, fontSize = 20.sp, fontFamily = FontFamily.Serif)
                Text(planTitle(plan), fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))
                Text(tr("📚 Such dir unten den nächsten Plan aus.", "📚 Pick the next plan below."), style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }
    val day = planDays[idx]
    val verses = day.verseIds.mapNotNull { vm.content.verse(it) }
    // 🎧 plan voice + its doors (ask 2 load · wish 4 non-DE) · own player ([rememberPlanVoice], per screen), th book bar stays out o it
    val bk by vm.book.collectAsStateWithLifecycle()
    var ask by remember { mutableStateOf<String?>(null) }
    var wish by remember { mutableStateOf(false) }
    val load = rememberBookLoad(vm)
    bk.manifest?.let { m -> ask?.let { k -> BookAskDialog(m, { ask = null; load(k) }) { ask = null } } }
    if (wish) BookWishDialog(lang) { wish = false }
    val listen: (String, String?) -> Unit = { _, from ->
        if (voice.playing != null) voice.stop()
        else {
            val rest = verses.dropWhile { from != null && it.id != from }.ifEmpty { verses }
            val missing = rest.map { it.kap }.distinct().firstOrNull { it !in bk.loaded }
            // 🐛 #616: was `lang != DE ➡ wish` ➡ EN reader w th whole EN book on th fon got "Ask for it in English" · same rule as th reader now
            when (planTap(lang, rest.map { it.kap }, bk)) {
                BookTap.WISH -> wish = true
                BookTap.ASK -> ask = missing
                BookTap.WAIT -> {}   // loading ➡ tap again once it's there
                BookTap.PLAY -> {
                    if (vm.bookPlayer.playing.value) vm.bookPlayer.toggle()   // book ⏸, not 2 voices at once
                    voice.play(vm.planClips(rest.map { it.id }))
                }
            }
        }
    }
    Card(Modifier.fillMaxWidth().testTag("planToday"), colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)) {
      Column(Modifier.padding(16.dp)) {
        // header: emoji disc · title · "Tag x von N" · progress bar · 🔊 whole day
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Text(plan.emoji, fontSize = 20.sp)
            }
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(planTitle(plan), fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = FontFamily.Serif, color = accent)
                Text(tr("Tag %d von %d", "Day %d of %d").f(idx + 1, planDays.size), fontSize = 12.sp, color = Color(0xFF6B6275))
                Text(tr("noch %d Lesetage bis „%s“", "%d more reading days to “%s”").f(stampCard(readingDays(days)).left, tr(rank(cardsDone(readingDays(days))))),
                    fontSize = 12.sp, color = Color(0xFF6B6275))
            }
            if (bk.manifest != null && verses.isNotEmpty()) {
                val on = voice.playing != null
                val cd = if (on) tr("Stopp", "Stop") else tr("Plan-Tag vorlesen", "Read the plan day aloud")
                Box(Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button) { listen(plan.id, null) }
                    .semantics { contentDescription = cd }.testTag("planListen"), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_volume), null, tint = if (on) Red else accent, modifier = Modifier.size(20.dp))
                }
            }
        }
        LinearProgressIndicator(progress = { (idx + if (planToday != null) 1 else 0).toFloat() / planDays.size },
            color = accent, trackColor = accent.copy(alpha = 0.15f),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(4.dp).clip(Shapes.pill))
        Gap(8)
        // Hooked ch7: day-1 missed ➡ suggest a less challenging plan
        val started = s.planStart?.let { LocalDate.parse(it) }
        if (done.isEmpty() && started != null && ChronoUnit.DAYS.between(started, LocalDate.now()) >= 2 && plan.id != "erschoepft") {
            Card(Modifier.padding(vertical = 8.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(tr("Zu viel Mehrarbeit? Versuch doch erst „Marx für Erschöpfte“ 😴",
                        "Too much surplus labour? Try “Marx for the Exhausted” first 😴"))
                    TextButton(onClick = { vm.startPlan("erschoepft") }) { Text(tr("Wechseln", "Switch")) }
                }
            }
        }
        // 🕯️ Andacht = th plan day's own words · 🦠 @1205 "doesn't need voice at all" ➡ txt only
        val ad = andacht(plan.id, idx, day, pinned)
        if (ad.isNotBlank()) {
            Gap(8)
            Column(Modifier.fillMaxWidth().clip(Shapes.m).background(accent.copy(alpha = 0.07f)).padding(12.dp)) {
                Text(tr("🕯️ Andacht", "🕯️ Devotional"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
                Text(ad, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Gap(8)
        // qa_1116 r2.1: full txt · ¶ menu "Vorlesen" = th plan voice (this day only, no bar) · ¶ being read = tint + 🎧
        CompositionLocalProvider(LocalBookListen provides listen) {
            verses.forEach { VerseView(vm, it, voiced = it.id == voice.playing); Gap(4) }
        }
        // 💡 curated plans (🤖 Ludditen): NEW bridge txt Marx ➡ today, under th original passage (#6)
        val br = bridge(plan.id, idx, day, pinned)
        if (br.isNotBlank()) {
            Gap(4)
            Column(Modifier.fillMaxWidth().clip(Shapes.m).background(Blue.copy(alpha = 0.07f)).padding(12.dp)) {
                Text(tr("💡 Und heute?", "💡 And today?"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Blue)
                Text(br, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 4.dp))
                Text(tr("neuer Text — Marx' Absatz oben ist original", "new text — Marx's paragraph above is the original"),
                    fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Gap()
        // Hooked ch5: investment loads th nxt trigger ➡ tease tomorrow's reading · C2 Stempeluhr: tomorrow = a teasing Q (C7)
        st.nextTeaser = teaseOf(planDays.getOrNull(idx + 1), lang)
        if (planToday == null) {
            Button(onClick = {
                val total = readingDays(days)
                if (!doneToday && cardJustFilled(total + 1)) st.rankUp = cardsDone(total + 1) - 1
                st.moment = if (!doneToday) gameAfter.milestoneToday else null
                // 🐛 @1116: ☭ got lost i 4708ab7 (✓ pop only) ➡ back (D-039) · C2: confetti moved 2 th Beförderung screen
                fx?.play(Fx.Swoosh)
                // D-049 queue: ☭ ➡ Stempeluhr ➡ T3 Meilenstein ➡ T4 Beförderung ➡ badges · T3 + T4 same day ➡ T4 only (2nd line)
                if (fx == null) st.celebrate = true else {
                    fx.reward("dayDone")
                    if (st.rankUp != null) fx.reward("rank") else if (st.moment != null) fx.reward("milestone")
                }
                voice.stop()
                vm.dayDone(plan.id, idx, day.verseIds)   // AFTER th reward ➡ a new badge queues behind th pane
            },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()) { Text(tr("Tag geschafft! ✔️", "Day complete! ✔️"), fontSize = 18.sp) }
        }
      }
    }
}
