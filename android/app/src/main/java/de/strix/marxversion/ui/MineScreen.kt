package de.strix.marxversion.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.strix.marxversion.BuildConfig
import de.strix.marxversion.R
import de.strix.marxversion.data.f
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.TextBtn
import de.strix.marxversion.ui.ds.switchRow
import de.strix.marxversion.ui.ds.asHeading
import de.strix.marxversion.ui.ds.minRow
import androidx.compose.ui.semantics.Role

/** ⚖️ licence text (Forgejo = th home repo, GitHub = mirror) */
private const val REPO_URL = "https://git.scagent.de/am0/oh-my-marx"
private const val LICENSE_URL = "$REPO_URL/src/branch/main/LICENSE"

/** 🔖 th bookmark mark = th same vector as i th reader's margin (gold-deep "kept"), nvr th 🔖 emoji (qa_1116 r2.6) */
@Composable
private fun BookmarkMark(size: androidx.compose.ui.unit.Dp) =
    androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_bookmark), null,
        Modifier.size(size), tint = de.strix.marxversion.ui.ds.Ds.goldDeep)

/** "Mein Kapital" — evy highlight/note/bookmark = th usr's accumulated (reading) capital */
@Composable
fun MineScreen(vm: AppVm, openChapter: (String, String) -> Unit) {
    val marks by vm.marks.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        item {
            Text(tr("Mein Kapital", "My Capital"), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp).asHeading())
            // sweep r4: highlighter is gone fr th verse menu ➡ count only wh u can still make (old highlights still tint their verse)
            Text(tr("%d Notizen · %d Lesezeichen", "%d notes · %d bookmarx")   // 🔖 EN = "Bookmarx" evywhere (🦠 qa_1117 r4 pun · a11y descs stay "Bookmark")
                .f(marks.count { it.note != null }, marks.count { it.bookmark }), fontSize = 13.sp)
            Text(tr("Deine vergegenständlichte Lesearbeit. Unveräußerlich — Export kommt noch.",
                "Your objectified reading labour. Inalienable — export coming."), fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
            HookNote(Hook.INVESTMENT, s.testMode)
            // 🎟️ C2 · D-045 c: career world = stamp card + rank (left th hero) · counts ALL reading days, nvr resets
            val logDays by vm.days.collectAsStateWithLifecycle()
            val total = de.strix.marxversion.logic.readingDays(logDays)
            val card = de.strix.marxversion.logic.stampCard(total)
            val ranks = de.strix.marxversion.logic.cardsDone(total)
            val doneToday = logDays.any { it.date == de.strix.marxversion.logic.today() }
            Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(de.strix.marxversion.ui.ds.Shapes.l)
                .background(de.strix.marxversion.ui.ds.Ds.paperHi).padding(12.dp)) {
                // D-061 (qa_1120 "rank ≠ another stamp card"): LEVEL N + badge + name + 1 thin bar 2 th nxt level (stamps live i th Stempeluhr)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(rankArt((ranks - 1).coerceAtLeast(0))), null,
                        Modifier.size(56.dp).padding(end = 12.dp).then(if (ranks == 0) Modifier.alpha(.3f) else Modifier))
                    Column(Modifier.weight(1f)) {
                        // D-084: start = LEVEL 1 "Ware", not LEVEL 0 "No rank yet"
                        Text(tr("LEVEL %d", "LEVEL %d").f(shownLevel(ranks)), style = de.strix.marxversion.ui.ds.OmmType.bookMeta,
                            color = de.strix.marxversion.ui.ds.Ds.goldDeep)
                        Text(tr(levelName(ranks)).substringAfter(' '),
                            style = MaterialTheme.typography.titleSmall)
                    }
                }
                if (ranks < RANKS.size) {
                    androidx.compose.material3.LinearProgressIndicator(progress = { (de.strix.marxversion.logic.CARD - card.left).toFloat() / de.strix.marxversion.logic.CARD },
                        color = de.strix.marxversion.ui.ds.Ds.gold, trackColor = de.strix.marxversion.ui.ds.Ds.paperDeep, gapSize = 0.dp, drawStopIndicator = {},
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp).height(6.dp))
                    Text(tr("noch %d Lesetage bis Level %d · %s", "%d more reading days to level %d · %s").f(card.left, shownLevel(ranks + 1), tr(levelName(ranks + 1)).substringAfter(' ')),
                        style = MaterialTheme.typography.bodySmall, color = de.strix.marxversion.ui.ds.Ds.inkMuted)
                }
                HookNote(Hook.STAMPS, s.testMode)
            }
            val orden by vm.orden.collectAsStateWithLifecycle()
            // 🔓 DEV unlock = medals preview: all shown as earned (display only, nothing stored)
            OrdenSection(if (IS_DEV && s.devUnlock) de.strix.marxversion.logic.Orden.entries.toSet() else orden, s.testMode)
            Gap(10)
            if (marks.isEmpty()) Text("\n" + tr("Noch nichts akkumuliert. Tipp auf einen Absatz ➡ Lesezeichen oder Notiz — ursprüngliche Akkumulation beginnt klein.",
                "Nothing accumulated yet. Tap a passage ➡ Bookmarx or Note — primitive accumulation starts small."))
        }
        if (marks.any { it.bookmark }) item {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BookmarkMark(20.dp)
                Text(tr("Lesezeichen", "Bookmarx"), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp).asHeading())
            }
        }
        items(marks, key = { it.verseId }) { m ->
            vm.content.verse(m.verseId)?.let { v ->
                Column(Modifier.fillMaxWidth().clickable { openChapter(v.kap, v.id) }.padding(vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (m.bookmark) BookmarkMark(14.dp)
                        Text(ref(v), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(start = if (m.bookmark) 4.dp else 0.dp))
                    }
                    Text(quoted(verseQuote(v).ifBlank { verseText(v).take(160) }), fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
                    // ✍️ qa_1120 "where's th note card?" ➡ same NoteCard as under th passage (C5 · D-054)
                    m.note?.let { de.strix.marxversion.ui.ds.NoteCard(tr("Du", "You"), tr("Notiz", "Note"), Modifier.padding(top = 4.dp)) { Text(it) } }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: AppVm, askNotifPermission: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    var pickTime by remember { mutableStateOf(false) }
    // 🐛 qa_1116 L4 #8: name field stayed focused (keyboard + cursor) aft a tap ➡ any tap on th page outside a control = done
    val focusMgr = androidx.compose.ui.platform.LocalFocusManager.current
    Column(Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures(onTap = { focusMgr.clearFocus() }) }
        .verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(tr("Einstellungen", "Settings"), fontSize = 22.sp, fontWeight = FontWeight.Bold)   // no asHeading: th bar above = th heading (said once)
        Gap()

        // ── daily verse + time (time row greyed out + locked when off) ──
        // ♿ evy switch row below = Modifier.switchRow: th whole row toggles + TalkBack reads its label (QA @1223) · ≥ 48 dp high
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.switchRow(s.notifOn) { on -> if (on) askNotifPermission(); vm.setNotif(on, s.notifHour, s.notifMinute) }) {
            Text(tr("Tägliche Marx-Losung", "Daily Marx verse"), Modifier.weight(1f))
            Switch(s.notifOn, null)
        }
        Row(
            Modifier.fillMaxWidth().alpha(if (s.notifOn) 1f else 0.35f)
                .then(if (s.notifOn) Modifier.clickable(role = Role.Button) { pickTime = true } else Modifier).minRow().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("Uhrzeit", "Time"), Modifier.weight(1f))
            Text("%02d:%02d".f(s.notifHour, s.notifMinute), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        HookNote(Hook.TRIGGER, s.testMode)
        HorizontalDivider()

        // ── 🔊 D-035: 3 tiny sounds, dflt off · follows th ringer ──
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("sounds").switchRow(s.sounds) { vm.setSounds(it) }.padding(vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr("🔊 Klänge", "🔊 Sounds"))
                Text(tr("Blättern, Stempel, Abzeichen — ganz kurz. Still, wenn das Handy stumm ist.",
                    "Page turn, stamp, badge — very short. Silent when your phone is on mute."),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            de.strix.marxversion.ui.ds.DsSwitch(s.sounds, null)
        }
        HorizontalDivider()

        // ── 🔊 AI voice pack (D-085) · only when th manifest offers one 4 this lang ──
        run {
            val lang = LocalLang.current
            val vu by vm.voice.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(lang) { vm.refreshVoice(lang) }
            VoicePackRow(vm, lang, vu)
            // 🎧 audiobook (D-097): only once sth is on th fon ➡ Löschen · Rest laden
            val bk by vm.book.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(Unit) { vm.refreshBook() }
            BookRow(vm, bk)
        }

        // ── voice persona picker: gone w th system TTS it shaped (D-101) ──

        // ── 📱 widget hint ──
        Gap(8)
        Text(tr("📱 Widget", "📱 Widget"))
        Text(tr("Homescreen lang drücken ➡ Widgets ➡ Oh My Marx",
            "Long-press the home screen ➡ Widgets ➡ Oh My Marx"),
            fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
        HookNote(Hook.WIDGET, s.testMode)
        Gap(8)
        HorizontalDivider()

        // ── 🆕 updates: browser install = ask by dflt (banner ➡ Install, D-083 @1126, kit dflt) · ON = silent (opt-in) · store = its job ──
        run {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val via = remember { appkit.selfupdate.Update.via(ctx) }
            if (via == appkit.selfupdate.Update.Via.SELF) Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.switchRow(s.autoUpdate) { vm.setAutoUpdate(it) }.padding(vertical = 8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(tr("🆕 Automatisch aktualisieren", "🆕 Update automatically"))
                    Text(tr("Neue Versionen installieren sich ohne Nachfrage (Android 12+, nicht auf jedem Handy — dann fragt die App wie sonst). Aus = du bekommst eine Nachricht und tippst.",
                        "New versions install without asking (Android 12+, not on every phone — then the app asks as usual). Off = you get a notification and tap."),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                de.strix.marxversion.ui.ds.DsSwitch(s.autoUpdate, null)
            }
            HorizontalDivider()
        }

        // ── 👤 name ── QA r5: Mitlesen toggle + its txt gone = always on (D-020) · 1 field, label just "Name", only here (#8)
        // 💬 name = what others see i comments + Kreise (account is made w ur 1st post, lives only on this fon)
        Gap(8)
        run {
            val mx by vm.mxName.collectAsStateWithLifecycle()
            // QA r3: always editable · prefilled w a random comrade name · saves on blur / Done only if changed (no Save btn)
            val start = mx ?: vm.suggestedName
            var draft by remember(start) { mutableStateOf(start) }
            var focused by remember { mutableStateOf(false) }
            val focus = androidx.compose.ui.platform.LocalFocusManager.current
            fun commit() { val n = draft.trim(); if (n.isNotEmpty() && n != mx && (mx != null || n != vm.suggestedName)) vm.rename(n) else if (n.isEmpty()) draft = start }
            OutlinedTextField(draft, { draft = it }, singleLine = true, modifier = Modifier.fillMaxWidth()
                .onFocusChanged { f -> if (focused && !f.isFocused) commit(); focused = f.isFocused },
                label = { Text(nameLabel()) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
        }
        // 🙈 D-105: only while someone is hidden · 1 btn = show all again (a handful o hides ➡ no per-person list)
        run {
            val blocked by vm.blocked.collectAsStateWithLifecycle()
            var msg by remember { mutableStateOf<String?>(null) }
            val failed = tr("⚠️ Ging nicht — Internet? Nochmal versuchen.", "⚠️ Didn't work — internet? Try again.")
            if (blocked.isNotEmpty()) {
                Text(tr("🙈 Ausgeblendet: %d", "🙈 Hidden: %d").f(blocked.size), style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
                TextBtn(tr("Wieder zeigen", "Show again"), { vm.unblockAll { ok -> msg = if (ok) null else failed } })
            }
            msg?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Ds.redDeep) }
        }
        // 🗑️ D-072 (GDPR): only once an account exists (made w th 1st comment / Kreis) · danger TextBtn ➡ confirm, like "Leave circle"
        run {
            val user by vm.mxUser.collectAsStateWithLifecycle()
            var ask by remember { mutableStateOf(false) }
            var busy by remember { mutableStateOf(false) }
            var msg by remember { mutableStateOf<String?>(null) }
            val gone = tr("✔️ Konto gelöscht. Dein nächster Kommentar legt ein neues an.", "✔️ Account deleted. Your next comment makes a new one.")
            val failed = tr("⚠️ Ging nicht — Internet? Nochmal versuchen.", "⚠️ Didn't work — internet? Try again.")
            if (user != null) TextBtn(tr("Konto löschen", "Delete account"), { ask = true }, danger = true, enabled = !busy)
            msg?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = if (it.startsWith("✔️")) Ds.ink else Ds.redDeep) }
            if (ask) MarxDialog(onDismiss = { ask = false }, title = tr("Konto löschen?", "Delete account?"),
                primary = DialogAction(tr("Löschen", "Delete")) {
                    ask = false; busy = true; msg = null
                    vm.deleteAccount { ok -> busy = false; msg = if (ok) gone else failed }
                },
                defer = DialogAction(tr("Behalten", "Keep")) { ask = false }) {
                // D-076: say only wh th app itself does (redact + deactivate) · copies + left Kreise = honest limits
                Text(tr("Löscht deine Kommentare und Kreis-Nachrichten, dann dein Konto auf scagent.de, und du verlässt alle Lesekreise. Wer sie schon geladen hat, kann eine Kopie haben; in Kreisen, die du früher verlassen hast, bleiben sie. Deine Notizen, Lesezeichen und Stempel auf diesem Handy bleiben.",
                    "Deletes your comments and circle messages, then your account on scagent.de, and you leave all reading circles. Anyone who already loaded them may have a copy; in circles you left earlier they stay. Your notes, bookmarks and stamps on this phone stay."),
                    style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
            }
        }
        HookNote(Hook.SOCIAL, s.testMode)
        HorizontalDivider()

        // ── 🪝 Hooked mode (= explainer + 🪝 notes everywhere + test buttons) ──
        val openHooked = LocalOpenHooked.current
        // 🔓 progressive disclosure (big round #5 · D-025): locked til 7 reading days / 1st finished plan · alr on = stays
        val earned by vm.orden.collectAsStateWithLifecycle()
        val logDays by vm.days.collectAsStateWithLifecycle()
        if (de.strix.marxversion.logic.Orden.HOOKED !in earned && !s.testMode && !(IS_DEV && s.devUnlock)) Column(Modifier.padding(vertical = 8.dp)) {
            val left = de.strix.marxversion.logic.hookedDaysLeft(de.strix.marxversion.logic.readingDays(logDays))
            // ♿ was Color.Gray = 2.9 : 1 on paper · locked ≠ unreadable: inkMuted = 5.7 : 1, th 🔒 + th bar say "not yet"
            Text(tr("🔒 Hooked-Modus", "🔒 Hooked mode"), color = Ds.inkMuted)
            Text(tr("Ein Blick hinter die Kulissen der App — schaltet sich frei nach 7 Lesetagen oder deinem ersten fertigen Leseplan. Noch %d Tage.",
                "A look behind the app's scenes — unlocks after 7 reading days or your first finished reading plan. %d days to go.").f(left),
                fontSize = 12.sp, color = Ds.inkMuted)
            androidx.compose.material3.LinearProgressIndicator(progress = { (de.strix.marxversion.logic.HOOKED_DAYS - left) / de.strix.marxversion.logic.HOOKED_DAYS.toFloat() },
                color = Gold, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        } else Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.switchRow(s.testMode) { vm.setTestMode(it) }.padding(vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr("🪝 Hooked-Modus", "🪝 Hooked mode"))
                Text(tr("Die App erklärt, wie sie dich anfixt: gelbe 🪝-Zettel an jedem Trick, eine Lernseite zu Nir Eyals „Hooked“ + Test-Knöpfe auf „Heute“.",
                    "The app explains how it hooks you: yellow 🪝 notes on every trick, a lesson page on Nir Eyal's “Hooked” + test buttons on “Today”."), fontSize = 12.sp)
            }
            Switch(s.testMode, null)
        }
        if (s.testMode) TextButton(onClick = openHooked) { Text(tr("📖 Hooked erklärt ➡", "📖 Hooked explained ➡")) }
        HorizontalDivider()

        // ── 🔓 DEV only (qa_1116 #10 · Q6 a): 1 master switch 4 testing ➡ Hooked unlocked + all badges previewed · nvr i stable ──
        if (IS_DEV) {
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.switchRow(s.devUnlock) { vm.setDevUnlock(it) }.padding(vertical = 8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(tr("🔓 Alles freischalten (DEV)", "🔓 Unlock everything (DEV)"))
                    Text(tr("Zum Testen: Hooked-Modus frei, alle Abzeichen als Vorschau. Nur in der DEV-App.",
                        "For testing: Hooked mode unlocked, all badges as preview. DEV app only."),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                de.strix.marxversion.ui.ds.DsSwitch(s.devUnlock, null)
            }
            // 🎉 #438 · D-095 (🦠 @1129 "toggle them off … looks just like normal app, except for blue icon") · dflt off
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("devPreview").switchRow(s.devPreview) { vm.setDevPreview(it) }.padding(vertical = 8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(tr("🎉 Feiertags-Vorschau (DEV)", "🎉 Holiday preview (DEV)"))
                    Text(tr("Werkbank auf Heute: Feiertage, Tageszeit, Momente durchprobieren. Aus = sieht aus wie die normale App.",
                        "Workbench on Today: try holidays, time of day, moments. Off = looks like the normal app."),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                de.strix.marxversion.ui.ds.DsSwitch(s.devPreview, null)
            }
            HorizontalDivider()
        }

        // ── 💾 save my data · bring it back (ui/SavedDataUi.kt, D-128) ──
        Gap(8)
        SavedDataSection(vm)
        HorizontalDivider()

        // ── 📜 release notes (ui/Changelog.kt) ──
        Gap(8)
        ReleaseNotes()
        Gap(8)
        HorizontalDivider()

        // ── about ──
        Gap()
        Text(tr("Über", "About"), fontWeight = FontWeight.Bold, modifier = Modifier.asHeading())
        // QA r5: GPL sat alone under th btns ➡ now part o th identity line (wh it is · which version · which licence)
        // 🔑 #747 DEV: + th signing key's 1st 8 chars, same as on th /dev/ page ➡ "will Android take th update?" = 1 look
        val aboutCtx = androidx.compose.ui.platform.LocalContext.current
        val key = remember { if (IS_DEV) appkit.selfupdate.Update.key8(aboutCtx)?.let { " · 🔑 $it" }.orEmpty() else "" }
        Text("$APP_NAME · " + tr("Version %s", "Version %s").f(BuildConfig.VERSION_NAME) + key + " · " + tr("freie Software (GPL-3.0)", "free software (GPL-3.0)"),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
        Gap(6)
        Text(tr("🤖 Stolz vibe-gecodet mit Claude Opus + Sonnet. Entfremdete Arbeit, vollautomatisiert. Die Produktionsmittel gehören trotzdem uns.",
            "🤖 Proudly vibe-coded with Claude Opus + Sonnet. Alienated labour, fully automated. The means of production are still ours."), fontSize = 13.sp)
        val ctx = androidx.compose.ui.platform.LocalContext.current
        // 🔘 QA r5: 3 bare emoji = unclear ➡ labelled pills, same CardAction system as Today (🌐 page · 📤 share · 💬 feedback mail)
        val pageUrl = appkit.selfupdate.Update.page
        val shareTxt = tr("Marx lesen wie die Bibel — Oh My Marx ☭", "Read Marx like the Bible — Oh My Marx ☭")   // ShareAppPanel adds APP_LINK
        var sharePanel by remember { mutableStateOf(false) }
        if (sharePanel) ShareAppPanel(shareTxt) { sharePanel = false }
        val ver = BuildConfig.VERSION_NAME
        val mailBody = tr("Was ist passiert / was wünschst du dir?\n\n\n(Version %s — ein Screenshot hilft)", "What happened / what would you like?\n\n\n(version %s — a screenshot helps)").f(ver)
        Gap(10)
        // 5 icons × 64dp: fixed 20dp gaps overflow a 360dp fon ➡ equal gaps (SpaceEvenly), all same size (qa_1116 Q5)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            CardAction(R.drawable.ic_public, tr("Webseite", "Website"), Blue) { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, pageUrl.toUri())) } }
            CardAction(R.drawable.ic_send, tr("App teilen", "Share app"), Blue) { sharePanel = true }
            // 💻 qa_1116 Q5 ✔️ (🦠 @1116: reverses r1's "can b seen on web") ➡ th code on Forgejo (home repo, GitHub = mirror)
            // qa_1117 r2 "low 3 btns unclear" ➡ labels say wh (Quellcode · Lizenz, not "Code" · "GPL-3.0") + caption below
            CardAction(R.drawable.ic_forgejo, tr("Quellcode", "Source"), Blue) { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, REPO_URL.toUri())) } }
            // ⚖️ qa_1116 L4 #9: GPL as an icon ➡ th LICENSE file i th Forgejo repo
            CardAction(R.drawable.ic_license, tr("Lizenz", "Licence"), Blue) { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, LICENSE_URL.toUri())) } }
            CardAction(R.drawable.ic_feedback, tr("Feedback", "Feedback"), Red) { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
                putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf("omm@scagent.de"))
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Oh My Marx $ver")
                putExtra(android.content.Intent.EXTRA_TEXT, mailBody)
            }) } }
        }
        Text(tr("Quellcode + Lizenz (GPL-3.0) = offen auf Forgejo · Feedback = Mail an uns: Bug, Idee, Lob",
            "Source + licence (GPL-3.0) = open on Forgejo · Feedback = mail to us: bug, idea, praise"),
            fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
    }

    if (pickTime) TimeWheelDialog(s.notifHour, s.notifMinute, onDismiss = { pickTime = false }) { h, m ->
        vm.setNotif(s.notifOn, h, m); pickTime = false
    }
}
