package de.strix.marxversion.ui

import de.strix.marxversion.playback.BookPlayer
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import de.strix.marxversion.logic.againMark
import de.strix.marxversion.logic.cardJustFilled
import de.strix.marxversion.logic.cardsDone
import de.strix.marxversion.logic.chain
import de.strix.marxversion.logic.planIndex
import de.strix.marxversion.logic.planLog
import de.strix.marxversion.logic.readingDays
import de.strix.marxversion.logic.stampCard
import de.strix.marxversion.logic.streakGame
import de.strix.marxversion.logic.today
import de.strix.marxversion.ui.ds.PlanAccents
import de.strix.marxversion.ui.ds.Shapes

// 📚 th active plan's day · Plans tab top = this card, th full txt · Today = streak + [PlanHome] on top (D-132)
//   rewards (☭ + Stempeluhr ➡ T3 ➡ T4) = [RewardDialogs], same on both tabs

private val PlanAccent = PlanAccents[1]  // plan card accent (aubergine = Plans-tab 2nd colour)

/** ❓ C7 teaser 4 tomorrow (D-048 c): plan day's `qd`/`qe` · fallback = 1st sentence o its Andacht ending i "?" · else null (nvr a cut verse) */
private fun teaseOf(d: de.strix.marxversion.data.PlanDay?, lang: Lang): String? {
    d ?: return null
    val q = if (lang == Lang.DE) d.teaseDe else d.teaseEn.ifBlank { d.teaseDe }
    if (q.isNotBlank()) return q
    val a = if (lang == Lang.DE) d.andachtDe else d.andachtEn
    return Regex("[^.!?]*\\?").find(a)?.value?.trim()?.takeIf { it.length in 8..140 }
}

/** 🎉 th reward dialogs' state, 1 per tab (Today: 🧪 chips · Plans: "Tag geschafft") */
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
            tr(shiftLine()), st.nextTeaser, more = fx?.queued?.isNotEmpty() == true, hooked = s.testMode, onClose = close, level = cardsDone(tot),
            hitAt = SWOOSH_HIT_MS)
        // ☭ D-131: over th streak star, both at once ➡ th BAM = th star counts up · th only place it plays
        var swoosh by remember { mutableStateOf(true) }
        if (swoosh) SickleSwoosh({ swoosh = false }, fx?.gold == true)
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

/** minutes a plan part takes i th shown lang */
@Composable
internal fun partMinutes(vm: AppVm, d: de.strix.marxversion.data.PlanDay) =
    readMinutes(d.verseIds.mapNotNull { vm.content.verse(it) }.map { verseText(it) }.joinToString(" "))

/** 🎯 Home's main thing, right under th streak (D-132): today's part + 1 big btn · done ➡ quiet ✔️ + tomorrow's Q · reading = Plans tab */
@Composable
fun PlanHome(vm: AppVm, openPlans: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    val lang = LocalLang.current
    val plan = s.activePlan?.let { vm.content.plan(it) }
    val cut = plan?.daysFor(s.planVer).orEmpty()
    val done = plan?.let { planLog(days, it.id, s.plansAgain) }.orEmpty()
    val idx = plan?.let { planIndex(done, cut.size) }
    val read = done.any { it.date == today() }
    de.strix.marxversion.ui.ds.Panel(Modifier.fillMaxWidth().testTag("planHome")) {
        Text(if (plan == null) tr("📚 Noch kein Leseplan", "📚 No reading plan yet") else plan.emoji + "  " + planTitle(plan),
            style = MaterialTheme.typography.titleMedium, color = de.strix.marxversion.ui.ds.Ds.ink)
        if (idx != null) Text(tr("Tag %d von %d", "Day %d of %d").f(idx + 1, cut.size) + " · " + tr("~%d Min.", "~%d min").f(partMinutes(vm, cut[idx])),
            style = MaterialTheme.typography.bodyMedium, color = de.strix.marxversion.ui.ds.Ds.inkMuted)
        // 🚪 D-139: 1st start = 1 sentence o Marx on screen 1, out o th part th btn opens (was: 0 words o him til u scroll) · gone aftr th 1st read day
        val fresh by vm.fresh.collectAsStateWithLifecycle()
        if (fresh && idx != null && !read) cut[idx].verseIds.firstNotNullOfOrNull { id -> vm.content.verse(id)?.takeIf { it.plainDe.isNotBlank() } }?.let { v ->
            Gap(6)
            Text(lang.quote(verseQuote(v)), style = MaterialTheme.typography.titleMedium,fontFamily = FontFamily.Serif,
                color = de.strix.marxversion.ui.ds.Ds.ink, modifier = Modifier.testTag("firstQuote"))
            Text("— " + ref(v),style = MaterialTheme.typography.labelSmall, color = de.strix.marxversion.ui.ds.Ds.inkMuted,
                modifier = Modifier.padding(top = 2.dp))
            Gap(4)
            PlainWords(v)
        }
        Gap(if (fresh) 6 else 10)
        when {
            plan == null || idx == null -> de.strix.marxversion.ui.ds.Primary(tr("Leseplan wählen", "Pick a reading plan"), openPlans)
            read -> Text("✔️ " + tr("Für heute gelesen", "Read for today") + (teaseOf(cut.getOrNull(idx + 1), lang)?.let { "\n" + tr("Morgen: %s", "Tomorrow: %s").f(it) } ?: ""),
                style = MaterialTheme.typography.bodyMedium, color = de.strix.marxversion.ui.ds.Ds.ink)
            else -> de.strix.marxversion.ui.ds.Primary(tr("Heute lesen", "Read today's part"), openPlans)
        }
    }
}

/** 🎧 th ¶ o THIS plan day th 1 player reads now (tint + header 🔊 = Stop) · book elsewhere / title clip / idle = null (#618) */
fun planVoiced(now: String?, dayIds: List<String>): String? = now?.let { BookPlayer.verseOf(it) }?.takeIf { it in dayIds }

/** th active plan's card (was Today's "Lesepläne" block) · Plans tab top
 *  🎧 plan day = th 1 book player (🦠 #618 "same ctrls as th audio book", was an own MediaPlayer wo bar, 🦠 @1205) ➡ [AppVm.playPlan] */
@Composable
fun PlanToday(vm: AppVm, st: RewardState, spot: PlanSpot = remember { PlanSpot() }) {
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
    val gameAfter = remember(days) { streakGame(days + DayLog(today(), plan.id, 0)) }
    val done = planLog(days, plan.id, s.plansAgain)
    val planToday = done.firstOrNull { it.date == today() }
    // 🔢 D-042: th cut u started on (a re-cut plan nvr shifts ur days) · pinned = old cut ➡ idx-keyed translations skipped
    val planDays = plan.daysFor(s.planVer)
    val pinned = planDays !== plan.days
    val idx = planIndex(done, planDays.size)
    val accent = PlanAccent
    androidx.compose.runtime.SideEffect { spot.part = if (idx != null && planToday == null) "${plan.id}|$idx" else null }   // 📍 D-134
    if (idx == null) {
        // 🏁 finished: nvr show th last page again
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(2.dp, Gold)) {
            Column(Modifier.padding(16.dp)) {
                Text("🏁 " + tr("Plan übererfüllt!", "Plan overfulfilled!"), fontWeight = FontWeight.Bold, fontSize = 20.sp, fontFamily = FontFamily.Serif)
                Text(planTitle(plan), fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))
                Text(tr("📚 Such dir unten den nächsten Plan aus.", "📚 Pick the next plan below."), style = MaterialTheme.typography.bodyMedium)
                againMark(done, plan.id, planDays.size)?.let { m ->   // 🔁 D-135
                    Gap(10)
                    de.strix.marxversion.ui.ds.Tonal(tr("Nochmal lesen", "Read it again"), { vm.startPlan(plan.id, m) })
                }
            }
        }
        return
    }
    val day = planDays[idx]
    val verses = day.verseIds.mapNotNull { vm.content.verse(it) }
    // 🎧 plan voice + its doors (ask 2 load · wish 4 no book i this lang) · th 1 book player (#618) ➡ bar + lock screen + ⏩ + 🌙
    val bk by vm.book.collectAsStateWithLifecycle()
    val now by vm.bookPlayer.now.collectAsStateWithLifecycle()
    val voiced = planVoiced(now, verses.map { it.id })
    var ask by remember { mutableStateOf<String?>(null) }
    var wish by remember { mutableStateOf(false) }
    val load = rememberBookLoad(vm)
    bk.manifest?.let { m -> ask?.let { k -> BookAskDialog(m, { ask = null; load(k) }) { ask = null } } }
    if (wish) BookWishDialog(lang) { wish = false }
    val listen: (String, String?) -> Unit = { _, from ->
        if (voiced != null && from == null) vm.bookPlayer.stop()   // header 🔊 again = stop · a ¶'s "Vorlesen" = play fr there
        else {
            val rest = verses.dropWhile { from != null && it.id != from }.ifEmpty { verses }
            val missing = rest.map { it.kap }.distinct().firstOrNull { it !in bk.loaded }
            // 🐛 #616: was `lang != DE ➡ wish` ➡ EN reader w th whole EN book on th fon got "Ask for it in English" · same rule as th reader now
            when (planTap(lang, rest.map { it.kap }, bk)) {
                BookTap.WISH -> wish = true
                BookTap.ASK -> ask = missing
                BookTap.WAIT -> {}   // loading ➡ tap again once it's there
                BookTap.PLAY -> vm.playPlan(rest.map { it.id })   // replaces th book queue (1 player = nvr 2 voices)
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
                Text(tr("Tag %d von %d", "Day %d of %d").f(idx + 1, planDays.size) + " · " + tr("~%d Min.", "~%d min").f(partMinutes(vm, day)),
                    fontSize = 12.sp, color = Color(0xFF6B6275))
                Text(tr("noch %d Lesetage bis „%s“", "%d more reading days to “%s”").f(stampCard(readingDays(days)).left, tr(rank(cardsDone(readingDays(days))))),
                    fontSize = 12.sp, color = Color(0xFF6B6275))
            }
            if (bk.manifest != null && verses.isNotEmpty()) {
                val on = voiced != null
                val cd = if (on) tr("Stopp", "Stop") else tr("Plan-Tag vorlesen", "Read the plan day aloud")
                Box(Modifier.size(de.strix.marxversion.ui.ds.Space.tap).clip(CircleShape).clickable(role = Role.Button) { listen(plan.id, null) }   // ♿ 40 ➡ 48 dp
                    .semantics { contentDescription = cd }.testTag("planListen"), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_volume), null, tint = if (on) Red else accent, modifier = Modifier.size(20.dp))
                }
            }
        }
        LinearProgressIndicator(progress = { (idx + if (planToday != null) 1 else 0).toFloat() / planDays.size },
            color = accent, trackColor = accent.copy(alpha = 0.15f), gapSize = 0.dp, drawStopIndicator = {},   // th dot at th end looked like a slider
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(4.dp).clip(Shapes.pill))
        Gap(8)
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
        // qa_1116 r2.1: full txt · ¶ menu "Vorlesen" = th plan voice (this day only, book bar #618) · ¶ being read = tint + 🎧
        CompositionLocalProvider(LocalBookListen provides listen) {
            verses.forEach { Box(spot.mark(it.id)) { VerseView(vm, it, voiced = it.id == voiced) }; Gap(4) }
        }
        // 💡 curated plans (🤖 Ludditen): NEW bridge txt Marx ➡ today, under th original passage (#6)
        val br = bridge(plan.id, idx, day, pinned)
        if (br.isNotBlank()) {
            Gap(4)
            Column(Modifier.fillMaxWidth().clip(Shapes.m).background(Blue.copy(alpha = 0.07f)).padding(12.dp)) {
                Text(tr("💡 Und heute?", "💡 And today?"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Blue)
                Text(br, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 4.dp))
                Text(tr("neuer Text — Marx' Absatz oben ist original", "new text — Marx's paragraph above is the original"),
                    fontSize = 11.sp, color = de.strix.marxversion.ui.ds.Ds.inkMuted, modifier = Modifier.padding(top = 4.dp))   // ♿ was Color.Gray (3 : 1)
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
                // D-049 queue: ☭ + Stempeluhr (1 moment, D-131) ➡ T3 Meilenstein ➡ T4 Beförderung ➡ badges · T3 + T4 same day ➡ T4 only (2nd line)
                if (fx == null) st.celebrate = true else {
                    fx.reward("dayDone")
                    if (st.rankUp != null) fx.reward("rank") else if (st.moment != null) fx.reward("milestone")
                }
                if (voiced != null) vm.bookPlayer.stop()   // this day's voice ends w th day (th book's own playback stays)
                vm.dayDone(plan.id, idx, day.verseIds)   // AFTER th reward ➡ a new badge queues behind th pane
            },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()) { Text(tr("Tag geschafft! ✔️", "Day complete! ✔️"), fontSize = 18.sp) }
        }
      }
    }
}
