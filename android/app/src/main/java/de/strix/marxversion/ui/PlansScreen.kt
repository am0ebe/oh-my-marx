package de.strix.marxversion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import de.strix.marxversion.ui.ds.COMPACT_SCALE
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.strix.marxversion.data.Plan
import de.strix.marxversion.data.f
import de.strix.marxversion.ui.ds.AccentPanel
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.Primary
import de.strix.marxversion.ui.ds.Space
import de.strix.marxversion.ui.ds.Tag
import de.strix.marxversion.ui.ds.asHeading
import de.strix.marxversion.ui.ds.planAccent

// 🎨 L3 @1114 (design_system.md § 10 Plans): cards = AccentPanel (4dp stripe · emoji disc · title ink · hairline) · day + active = Tag

/** head o a plan card / plan detail: title ink + "N days" Tag + gold "✔ active" Tag */
@Composable
private fun PlanHead(p: Plan, accent: androidx.compose.ui.graphics.Color, active: Boolean) {
    Text(planTitle(p), style = MaterialTheme.typography.titleMedium, color = Ds.ink)
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), modifier = Modifier.padding(top = Space.xs)) {
        Tag(tr("%d Tage", "%d days").f(p.days.size), accent = accent)
        if (active) Tag(tr("✔ läuft", "✔ active"), gold = true)
    }
}

@Composable
fun PlansScreen(vm: AppVm, openPlan: (String) -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val open by vm.plansOpen.collectAsStateWithLifecycle()
    val nxt by vm.nextUnlock.collectAsStateWithLifecycle()
    val rw = androidx.compose.runtime.remember { RewardState() }
    val shown = vm.content.plans.filter { !it.lockedFor(open) }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val spot = androidx.compose.runtime.remember { PlanSpot() }
    KeepPlanSpot(vm, list, spot)
    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = Space.gutter).testTag("plansList"), state = list,
        verticalArrangement = Arrangement.spacedBy(Space.betwPanels)) {
        // 📚 today's plan day on top (🦠 @1205, was on Today) · th list below = pick / switch
        item { Box(spot.cardMark.padding(top = Space.l)) { PlanToday(vm, rw, spot) } }
        item {
            Column {
                Text(tr("Lesepläne", "Reading plans"), style = MaterialTheme.typography.titleLarge, color = Ds.ink,
                    modifier = Modifier.padding(top = Space.l, bottom = Space.s).asHeading())
                Text(tr("Kleine Häppchen statt 800 Seiten. Das Spannende zuerst, die Wertform zuletzt (Althusser-approved).",
                    "Small bites instead of 800 pages. The exciting bits first, the value-form last (Althusser-approved)."),
                    style = MaterialTheme.typography.bodyMedium, color = Ds.inkMuted)
            }
        }
        // 🎨 @1106 "make colors nicer": evy plan its own accent (stripe + emoji disc + day tag) · active = gold ring
        itemsIndexed(shown) { _, p ->
            val i = vm.content.plans.indexOf(p)   // colour stays th plan's own
            val active = s.activePlan == p.id
            AccentPanel(planAccent(i), p.emoji, active = active, onClick = { openPlan(p.id) },
                head = { PlanHead(p, planAccent(i), active) }) {
                Text(planDesc(p), style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
            }
        }
        // 🔒 D-133: 1 quiet line, no wall o padlocks
        nxt?.let { n -> item { Text(unlockLine(n), style = MaterialTheme.typography.bodyMedium, color = Ds.inkMuted,
            modifier = Modifier.padding(vertical = Space.s).testTag("nextUnlock")) } }
        item { Box(Modifier.padding(bottom = Space.l)) }
    }
    RewardDialogs(vm, rw)
}

@Composable
fun PlanDetail(vm: AppVm, id: String, started: () -> Unit) {
    val p = vm.content.plan(id) ?: return
    val s by vm.settings.collectAsStateWithLifecycle()
    val open by vm.plansOpen.collectAsStateWithLifecycle()
    if (p.lockedFor(open)) return   // 🔒 deep link into a locked plan = nothing 2 see yet
    val days by vm.days.collectAsStateWithLifecycle()
    val log = de.strix.marxversion.logic.planLog(days, p.id, s.plansAgain)
    val done = log.map { it.planDay }.toSet()
    val active = s.activePlan == p.id
    val planDays = if (active) p.daysFor(s.planVer) else p.days   // 🔢 running plan = th cut u started on (D-042)
    val accent = planAccent(vm.content.plans.indexOfFirst { it.id == p.id })
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Space.gutter)) {
            item {
                Box(Modifier.padding(top = Space.l, bottom = Space.xl)) {
                    AccentPanel(accent, p.emoji, active = active, head = { PlanHead(p, accent, active) }) {
                        Text(planDesc(p), style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
                    }
                }
                Text(tr("Tage", "Days"), style = MaterialTheme.typography.titleSmall, color = Ds.ink, modifier = Modifier.padding(bottom = Space.s).asHeading())
            }
            itemsIndexed(planDays) { i, d ->
                val ok = i in done
                val first = d.verseIds.firstNotNullOfOrNull { vm.content.verse(it) }
                val dayLabel = tr("Tag %d", "Day %d").f(i + 1)
                val readCd = tr("gelesen", "read")
                // row 56: ✔ / ○ · day + ref · 1-line snippet
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = Space.s)
                    // ♿ QA @1223: was contentDescription "Tag 3 ✔" = hid th row's ref + snippet fr TalkBack, "✔" = "check mark"
                    .semantics(mergeDescendants = true) { if (ok) stateDescription = readCd },
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(if (ok) "✔" else "○", style = MaterialTheme.typography.titleMedium, color = if (ok) Ds.ok else Ds.inkMuted,
                        textAlign = TextAlign.Center, modifier = Modifier.width(Space.xl).clearAndSetSemantics {})
                    Column(Modifier.padding(start = Space.m).weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(dayLabel, style = MaterialTheme.typography.labelLarge, color = Ds.ink)
                            // where it starts + how long · a ~10 min part = ~10 ¶, all their numbers don't fit (D-133)
                            Text("  " + d.verseIds.firstOrNull().orEmpty() + " · " + tr("~%d Min.", "~%d min").f(partMinutes(vm, d)),
                                style = MaterialTheme.typography.labelSmall, color = Ds.inkMuted)
                        }
                        first?.let {
                            // ♿ big font ➡ th whole quote, not 3 words + "…"
                            Text(quoted(verseQuote(it)), style = MaterialTheme.typography.bodyMedium, color = Ds.ink,
                                maxLines = if (LocalDensity.current.fontScale > COMPACT_SCALE) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (i < planDays.lastIndex) HorizontalDivider(color = Ds.line)
            }
            item { Box(Modifier.padding(bottom = Space.l)) }
        }
        // 1 Primary-L pinned at th bottom: start · finished ➡ 🏁 + read it again (D-135, fr th day aftr) · running plan = gold Tag up top, no btn
        val over = de.strix.marxversion.logic.planOver(done, planDays.size)
        if (!active || over) Column(Modifier.fillMaxWidth().padding(horizontal = Space.gutter, vertical = Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            if (over) {
                Text("🏁 " + tr("Plan übererfüllt!", "Plan overfulfilled!"), style = MaterialTheme.typography.titleMedium, color = Ds.ink)
                de.strix.marxversion.logic.againMark(log, p.id, planDays.size)?.let { m ->
                    Primary(tr("Nochmal lesen", "Read it again"), { vm.startPlan(p.id, m); started() })
                }
            } else Primary(tr("Plan starten", "Start plan"), { vm.startPlan(p.id); started() })
        }
    }
}

/** 🔒 th 1 line about wh comes nxt */
@Composable
fun unlockLine(n: de.strix.marxversion.logic.NextUnlock): String =
    if (n.orAPlan) tr("Noch %d Pläne: nach deinem ersten fertigen Plan oder %d weiteren Lesetagen.", "%d more plans: after your first finished plan or %d more reading days.").f(n.plans, n.daysLeft)
    else tr("Noch %d Pläne: nach %d weiteren Lesetagen.", "%d more plans: after %d more reading days.").f(n.plans, n.daysLeft)

/** 🎁 "new reading plan unlocked" = own moment (queued like a badge, MainActivity R_PLAN) */
@Composable
fun PlanUnlockedDialog(plans: List<Plan>, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Confetti {}
    MarxDialog(onDismiss, title = tr("🎁 Neuer Leseplan freigeschaltet!", "🎁 New reading plan unlocked!"),
        primary = DialogAction(tr("Ansehen", "Take a look"), onOpen)) {
        Column {
            plans.forEach { p ->
                Text(p.emoji + "  " + planTitle(p), style = MaterialTheme.typography.titleMedium, color = Ds.ink,
                    modifier = Modifier.padding(top = Space.s))
                Text(planDesc(p), style = MaterialTheme.typography.bodyMedium, color = Ds.inkMuted)
            }
        }
    }
}
