package de.strix.marxversion.ui

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.strix.marxversion.data.Matrix
import de.strix.marxversion.data.f
import de.strix.marxversion.ui.ds.Callout
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.DsField
import de.strix.marxversion.ui.ds.MeBubble
import de.strix.marxversion.ui.ds.OtherBubble
import de.strix.marxversion.ui.ds.Panel
import de.strix.marxversion.ui.ds.Primary
import de.strix.marxversion.ui.ds.Space
import de.strix.marxversion.ui.ds.TextBtn
import de.strix.marxversion.ui.ds.Tone
import kotlinx.coroutines.delay

// ── 🍺 Stammtisch (D-100 · chat_public.md): 1 public room, any reader ⬄ any reader · Kreis = th private extra ──
// libertarian start (chat_mod.md, 🦠 #528): evyone posts · hold = report (D-088) · own = delete · 1 msg / 5 s (Matrix.PUB_GAP_MS)

/** 🚦 DEV only til th D-100 gate: ops' room + Draupnir live ✔️ · block ✔️ D-105 · Datenschutz (❓8) · 🦠's `flip --go` ➡ then `true` (stable gets it) */
val PUB_ON = IS_DEV

/** 👥 tab, above th Kreise: 1 Panel ➡ th Stammtisch · last msg as a teaser */
@Composable
fun StammtischEntry(last: Matrix.Event?, onClick: () -> Unit) = Panel(onClick = onClick) {
    Text(tr("🍺 Stammtisch", "🍺 Common room"), style = MaterialTheme.typography.titleMedium, color = Ds.ink)
    Text(tr("Öffentlicher Chat für alle, die Oh My Marx lesen. Feedback zur App auch gern hier.",
        "Public chat for everyone reading Oh My Marx. App feedback welcome here too."),
        style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
    last?.let { Text("💬 ${it.name}: ${it.text}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, color = Ds.inkMuted) }
}

/** screen wrapper: vm state ➡ [StammtischChat] */
@Composable
fun StammtischScreen(vm: AppVm) {
    val all by vm.pub.collectAsStateWithLifecycle()
    val blocked by vm.blocked.collectAsStateWithLifecycle()
    val list = all.filter { it.sender !in blocked }   // 🙈 D-105
    val closed by vm.pubClosed.collectAsStateWithLifecycle()
    val name by vm.mxName.collectAsStateWithLifecycle()
    val me by produceState<String?>(null, list) { value = vm.myUserId() }
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.loadPub() }
    val writer = name ?: vm.suggestedName
    StammtischChat(list, me, writer, draft, { draft = it.take(Matrix.PUB_MAX) }, canSend = vm.commentsAvailable && writer.isNotBlank(),
        busy = busy, failed = failed, closed = closed,
        onSend = { busy = true; failed = false; vm.pubSay(draft, writer) { ok -> busy = false; failed = !ok; if (ok) draft = "" } },
        onDelete = vm::pubDelete, onReport = vm::pubReport, onRefresh = { vm.loadPub() }, onBlock = vm::block)
}

/** 🙈 D-105: inside th hold-a-stranger dialog, under th report txt · hide = only 4 me, they don't K · ⚙️ Mine = show again */
@Composable
internal fun BlockBtn(name: String, onClick: () -> Unit) {
    Text(tr("Oder nur für dich ausblenden — %s merkt nichts davon.", "Or just hide them for you — %s won't know.").f(name),
        style = MaterialTheme.typography.bodyMedium, color = Ds.ink, modifier = Modifier.padding(top = Space.m))
    TextBtn(tr("🙈 Alles von %s ausblenden", "🙈 Hide everything from %s").f(name), onClick)
}

/** result line aftr 🙈 · null = nothing 2 say */
@Composable
internal fun BlockedLine(ok: Boolean?) = ok?.let {
    Text(if (it) tr("🙈 Ausgeblendet. Wieder zeigen: ⚙️ Einstellungen.", "🙈 Hidden. Show again: ⚙️ Settings.")
        else tr("⚠️ Ausblenden ging nicht — Internet? Nochmal lange drücken.", "⚠️ Hiding didn't work — internet? Hold it again."),
        style = MaterialTheme.typography.bodyMedium, color = if (it) Ds.inkMuted else Ds.redDeep, modifier = Modifier.padding(bottom = Space.s))
}

/** stateless (tsts: StammtischTest) · send = cool-down [Matrix.PUB_GAP_MS] aftr each ok send */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StammtischChat(
    list: List<Matrix.Event>, me: String?, writer: String, draft: String, onDraft: (String) -> Unit,
    canSend: Boolean, busy: Boolean, failed: Boolean, closed: Boolean,
    onSend: () -> Unit, onDelete: (String) -> Unit, onReport: (String, (Boolean) -> Unit) -> Unit, onRefresh: () -> Unit,
    onBlock: ((String, (Boolean) -> Unit) -> Unit)? = null,   // 🙈 D-105: user id ➡ done(ok) · null = no hide btn
) {
    var held by remember { mutableStateOf<Matrix.Event?>(null) }
    var hidden by remember { mutableStateOf<Boolean?>(null) }
    var reported by remember { mutableStateOf<Boolean?>(null) }
    var cooling by remember { mutableStateOf(false) }
    var sent by remember { mutableIntStateOf(0) }
    val state = rememberLazyListState()
    LaunchedEffect(list.size) { if (list.isNotEmpty()) state.scrollToItem(list.lastIndex + 1) }
    LaunchedEffect(sent) { if (sent > 0) { cooling = true; delay(Matrix.PUB_GAP_MS); cooling = false } }
    val typo = MaterialTheme.typography

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = Space.gutter).imePadding(), state = state) {
        item {
            Text(tr("Stammtisch", "Common room"), style = typo.titleLarge, color = Ds.ink, modifier = Modifier.padding(top = Space.l))
            // house rules (chat_mod.md § 🛠️): short, always on top · public = said 1st
            Callout(Tone.Gold, lead = "🍺", title = tr("Öffentlich · alle App-Leser:innen lesen mit", "Public · every app reader can read this"),
                modifier = Modifier.padding(vertical = Space.m)) {
                Text(tr("Sei nett. Keine Werbung. Fremde Nachricht lange drücken = melden oder ausblenden, eigene = löschen. Nicht verschlüsselt.",
                    "Be kind. No ads. Hold someone else's message = report or hide, your own = delete. Not encrypted."),
                    style = typo.bodyMedium, color = Ds.ink)
            }
            if (closed) Text(tr("⚠️ Stammtisch nicht erreichbar — Internet? Oder er öffnet gerade erst.",
                "⚠️ Can't reach the common room — internet? Or it's only just opening."),
                style = typo.bodyMedium, color = Ds.redDeep, modifier = Modifier.padding(bottom = Space.s))
            else if (list.isEmpty()) Text(tr("🌱 Noch still hier. Sag Hallo — was liest du gerade?", "🌱 Quiet here. Say hi — what are you reading?"),
                style = typo.bodyMedium, color = Ds.inkMuted)
        }
        items(list, key = { it.id }) { c ->
            val mine = c.sender == me
            val time = DateUtils.getRelativeTimeSpanString(c.ts).toString()
            val hold = Modifier.combinedClickable(onClick = {}, onLongClick = { if (mine) onDelete(c.id) else held = c })
            Box(Modifier.fillMaxWidth().padding(vertical = Space.xs)
                .padding(start = if (mine) Space.xxl else 0.dp, end = if (mine) 0.dp else Space.xxl),
                contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                if (mine) MeBubble(hold) {
                    Text(tr("du", "you") + "  " + time, style = typo.labelSmall, color = Ds.inkMuted)
                    ChatText(c.text)
                } else OtherBubble(c.name, Matrix.handle(c.sender, c.name)?.let { "$it · $time" } ?: time, hold) { ChatText(c.text) }   // D-077
            }
        }
        item {
            WritesAs(writer)
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(vertical = Space.s)) {
                DsField(draft, onDraft, modifier = Modifier.weight(1f), singleLine = false,
                    placeholder = tr("Nachricht an alle …", "Message to everyone …"),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                Primary(tr("Senden", "Send"), { sent++; onSend() }, large = false, loading = busy,
                    enabled = canSend && draft.isNotBlank() && !busy && !cooling, modifier = Modifier.padding(start = Space.s))
            }
            if (failed) Text(tr("⚠️ Ging nicht — Internet? Nochmal versuchen.", "⚠️ Didn't work — internet? Try again."),
                style = typo.bodyMedium, color = Ds.redDeep, modifier = Modifier.padding(bottom = Space.s))
            reported?.let { ok ->
                Text(if (ok) tr("🚩 Gemeldet. Danke — wir schauen es uns an.", "🚩 Reported. Thanks — we'll take a look.")
                    else tr("⚠️ Melden ging nicht — Internet? Nochmal lange drücken.", "⚠️ Report didn't go through — internet? Hold it again."),
                    style = typo.bodyMedium, color = if (ok) Ds.inkMuted else Ds.redDeep, modifier = Modifier.padding(bottom = Space.s))
            }
            BlockedLine(hidden)
            FlowRow(Modifier.fillMaxWidth().padding(bottom = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                TextBtn(tr("Aktualisieren", "Refresh"), onRefresh)
            }
        }
    }
    held?.let { e ->
        MarxDialog({ held = null }, title = tr("🚩 Nachricht melden?", "🚩 Report this message?"),
            primary = DialogAction(tr("Melden", "Report")) { held = null; onReport(e.id) { reported = it } },
            defer = DialogAction(tr("Abbrechen", "Cancel")) { held = null }) {
            Text(tr("Spam, Hass oder Beleidigung? Die Betreiber von scagent.de sehen die Meldung. Die Nachricht bleibt, bis sie entscheiden.",
                "Spam, hate or abuse? The scagent.de admins see the report. The message stays until they decide."),
                style = typo.bodyMedium, color = Ds.ink)
            if (onBlock != null) BlockBtn(e.name) { held = null; onBlock(e.sender) { hidden = it } }
        }
    }
}
