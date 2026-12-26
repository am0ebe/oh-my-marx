package de.strix.marxversion.ui

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import appkit.selfupdate.Update
import appkit.selfupdate.Update.Load
import appkit.selfupdate.Update.Refused
import de.strix.marxversion.BuildConfig
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.Mark
import de.strix.marxversion.data.f
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.Space
import de.strix.marxversion.ui.ds.TextBtn
import java.io.File

/**
 * 🆕 update: 1 tap ➡ download (bar + MB + ETA) ➡ Android's install dialog · 1st time Android asks "allow installs fr this app?"
 * ➡ we send th usr there + carry on by ourselves when they come back (resume)
 * ⬇️ appkit 0.4.1 (#597, kit D-009): download runs i th kit's PROCESS scope (`Update.start` ➡ `Update.load`) · retry ×6 + resume ·
 *   fail ➡ th y + "Retry" (resumes) · only GONE / NO_APK / install error ➡ web page
 * look (design_system.md § 10, L5 @1114): reward-dialog pattern = 1 Primary-L (whatever th nxt step is) + Text "Later"
 * stacked · body-m lines + changelog list · 📳 Confirm on th Primary
 */
@Composable
fun UpdateDialog(vm: AppVm, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val l by vm.update.collectAsStateWithLifecycle()
    val kitLoad by Update.load.collectAsStateWithLifecycle()
    var started by remember { mutableStateOf(false) }   // Install / Retry tapped i THIS dialog
    // 🦊 #596: kit state = process-wide ➡ a Ready / Failed left fr an earlier dialog must not act o scold b4 a tap
    val load = shownLoad(kitLoad, started, l?.apk)
    val haptics = rememberHaptics()
    var waitAllow by remember { mutableStateOf(false) }
    var sessionFailed by remember { mutableStateOf(false) }
    // own channel's page (was: alw stable's) + installed version + key behind `#` ➡ th page says if Android will take it
    val openPage = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Update.pageWithInstalled(ctx).toUri())) }; onDismiss() }

    // ❌ session failed (notify/InstallReceiver) ➡ web fallback
    val err by Update.installError.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { Update.installError.value = null }   // fresh dialog = no stale error

    fun install(f: File) {
        if (!Update.canInstall(ctx)) { waitAllow = true; runCatching { ctx.startActivity(Update.allowIntent(ctx)) }; return }
        waitAllow = false
        // session (not ACTION_VIEW) ➡ we become installer o record ➡ nxt updates silent (Android 12+)
        Update.installError.value = null
        if (runCatching { Update.installSession(ctx, f, bg = false) }.isFailure) sessionFailed = true
    }
    // download landed ➡ install wo another tap (once per Ready · only fr a tap i this dialog, else th Install btn)
    val ready = (load as? Load.Ready)?.apk
    LaunchedEffect(ready) { if (started) ready?.let { install(it) } }
    // back fr "allow installs" ➡ go on wo another tap
    LifecycleResumeEffect(waitAllow) {
        if (waitAllow && Update.canInstall(ctx)) ready?.let { install(it) }
        onPauseOrDispose {}
    }

    val u = l
    // 🔴 #730: name y Android said no (was: "internet?" on evy refusal) · usr cancelled / no space ➡ Install again · else ➡ web page
    val no = err?.let { Update.refused(it) } ?: if (sessionFailed) Refused.OTHER else null
    val broken = no != null && no != Refused.ABORTED && no != Refused.SPACE
    // 🔑 anoth signing key = th only way is uninstall ➡ notes out 1st, then th page
    val marks by vm.marks.collectAsStateWithLifecycle()
    var saved by remember { mutableStateOf(false) }
    val notes = if (no == Refused.KEY) notesText(marks) { vm.content.verse(it)?.let { v -> if (vm.settings.value.lang == Lang.DE) v.de else v.en.ifBlank { v.de } } } else ""
    val step = updateStep(hasUpdate = u != null, hasApk = u?.apk != null, load = load, broken = broken, waitAllow = waitAllow)
    /** Primary = 📳 Confirm (§ 8) */
    fun act(label: String, run: () -> Unit) = DialogAction(label) { haptics.confirm(); run() }
    val save = act(tr("Meine Notizen sichern", "Save my notes")) {
        saved = runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, notes), null)) }.isSuccess
    }
    val primary: DialogAction? = when (step) {
        UpStep.NONE, UpStep.LOADING -> null                                   // newest / downloading: th bar is th feedback
        UpStep.WEB -> if (notes.isNotEmpty() && !saved) save else act(tr("Webseite öffnen", "Open web page"), openPage)
        UpStep.ALLOW -> act(tr("Erlauben", "Allow")) { runCatching { ctx.startActivity(Update.allowIntent(ctx)) } }
        UpStep.INSTALL -> act(tr("Installieren", "Install")) { started = true; ready?.let { install(it) } ?: u?.let { Update.start(ctx, it) } }
        UpStep.RETRY -> act(tr("Nochmal", "Retry")) { started = true; u?.let { Update.start(ctx, it) } }
    }
    // "Later" mid-download = stop (th part stays, nxt Install resumes · kit README § selfupdate)
    // #732: "saved" = th share sheet opened, not "sth was saved" (back out o it = nothing) ➡ Save stays as th 2nd btn, th star closes
    val defer = if (saved && step == UpStep.WEB && notes.isNotEmpty()) save
        else if (u != null && (step != UpStep.WEB || no == Refused.KEY)) DialogAction(tr("Später", "Later")) { if (load is Load.Running) Update.stop(); onDismiss() } else null
    val body = MaterialTheme.typography.bodyMedium

    MarxDialog(onDismiss, title = tr("Neue Version", "New version"), primary = primary, defer = defer) {
        Column(Modifier.fillMaxWidth()) {
            when {
                u == null -> Text(tr("Du hast die neueste Version (%s). ✔️", "You have the newest version (%s). ✔️").f(BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                no != null -> {
                    Text(refusedText(no), style = MaterialTheme.typography.bodyLarge)
                    if (no == Refused.KEY) Text(tr("Trotzdem wechseln: erst deine Notizen sichern (Deinstallieren löscht sie), dann deinstallieren und von der Webseite installieren.",
                        "To switch anyway: save your notes first (uninstalling deletes them), then uninstall and install from the web page."),
                        style = body, modifier = Modifier.padding(top = Space.s))
                    // 🔎 #747 small: both versions + keys + Android's own words ➡ 1 screenshot (o Copy) = diagnosis
                    if (no != Refused.ABORTED) {
                        val info = remember(err, u, ready) { Update.details(ctx, u, ready, err) }
                        var copied by remember(info) { mutableStateOf(false) }
                        Text(info, style = MaterialTheme.typography.labelMedium, color = Ds.inkMuted, modifier = Modifier.padding(top = Space.s))
                        TextBtn(if (copied) tr("Kopiert ✓", "Copied ✓") else tr("Details kopieren", "Copy details"), {
                            ctx.getSystemService(android.content.ClipboardManager::class.java)
                                ?.setPrimaryClip(android.content.ClipData.newPlainText("update", info)); copied = true })
                    }
                }
                else -> {
                    Text(tr("Oh My Marx %s ist da · du hast %s", "Oh My Marx %s is out · you have %s").f(u.version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodyLarge)
                    // 📜 what's new, if this build alr knows th release (DEV preview / same version notes)
                    RELEASES.firstOrNull { it.version == u.version.substringBefore("-") }?.items?.take(6)?.let { items ->
                        Column(Modifier.padding(top = Space.s)) { items.forEach { Text("• " + tr(it), style = body) } }
                    }
                    Text(tr("Installiert sich über die alte App — deine Daten bleiben.", "Installs over the old app — your data stays."),
                        style = body, color = Ds.inkMuted, modifier = Modifier.padding(top = Space.s))
                    if (waitAllow) Text(tr("Einmalig: erlaube „Apps aus dieser Quelle installieren“ für Oh My Marx, dann zurück.",
                        "One time: allow “install apps from this source” for Oh My Marx, then come back."),
                        style = body, modifier = Modifier.padding(top = Space.m))
                    when (val s = load) {
                        is Load.Running -> {
                            val f = s.dl.frac
                            if (f < 0f) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = Space.l))
                            else LinearProgressIndicator(progress = { f }, modifier = Modifier.fillMaxWidth().padding(top = Space.l))
                            Text(dlText(s.dl), style = MaterialTheme.typography.labelMedium, color = Ds.inkMuted, modifier = Modifier.padding(top = Space.xs))
                        }
                        is Load.Failed -> Text(failText(s.why), style = body, color = Ds.redDeep, modifier = Modifier.padding(top = Space.m))
                        else -> {}
                    }
                }
            }
        }
    }
}

/** y Android refused it ➡ 1-2 lines · tr() = 13 langs (kit's refusedText = DE / EN only) */
@Composable
private fun refusedText(r: Refused): String = when (r) {
    Refused.KEY -> tr("Die neue Version ist mit einem anderen Schlüssel signiert, deshalb installiert Android sie nicht über diese. Unser Fehler, nicht dein Internet. Diese App läuft weiter.",
        "The new version is signed with another key, so Android won't put it over this one. Our mistake, not your internet. This app keeps working.")
    Refused.SPACE -> failText(Update.Why.SPACE)
    Refused.ABORTED -> tr("Installation abgebrochen — „Installieren“ fragt nochmal.", "Install cancelled — Install asks again.")
    else -> tr("Android hat die Installation abgelehnt — hol sie auf der Webseite.", "Android refused the install — get it on the web page.")
}

/** 📝 own notes + bookmarks as plain txt, newest 1st, 2 send oneself (#730) · "" = nothing 2 save · pure (UpdateStepTest) */
fun notesText(marks: List<Mark>, text: (String) -> String?): String = marks.filter { it.note != null || it.bookmark || it.highlight != null }
    .sortedByDescending { it.updatedAt }.joinToString("\n\n") { m ->
        val t = text(m.verseId).orEmpty().replace(Regex("\\[\\d+[a-z]?]"), "").trim()
        listOfNotNull("Kapital ${m.verseId}" + (if (m.bookmark) " 🔖" else ""), t.take(160).let { if (t.length > 160) "$it …" else it }.ifBlank { null },
            m.note?.let { "✍️ $it" }).joinToString("\n")
    }

/** th dialog's 1 nxt step (pure, UpdateStepTest) · order = wh wins when 2 hold */
enum class UpStep { NONE, WEB, ALLOW, INSTALL, LOADING, RETRY }

fun updateStep(hasUpdate: Boolean, hasApk: Boolean, load: Load, broken: Boolean, waitAllow: Boolean): UpStep = when {
    !hasUpdate -> UpStep.NONE
    broken || !hasApk -> UpStep.WEB
    load is Load.Failed && (load.why == Update.Why.GONE || load.why == Update.Why.NO_APK) -> UpStep.WEB
    waitAllow -> UpStep.ALLOW
    load is Load.Running -> UpStep.LOADING
    load is Load.Failed -> UpStep.RETRY
    else -> UpStep.INSTALL   // Idle = start · Ready = install again (usr closed Android's dialog)
}

/** wh th dialog shows o th kit's process-wide state (pure, UpdateStepTest) · own tap ➡ as is · running ➡ as is (bar) ·
 *  else a leftover Failed = Idle (no scolding b4 a tap) · leftover Ready o anoth version = Idle (kit drops old apks on start) */
fun shownLoad(kit: Load, started: Boolean, apk: String?): Load = when {
    started || kit is Load.Running -> kit
    kit is Load.Failed -> Load.Idle
    kit is Load.Ready && kit.apk.name != apk -> Load.Idle
    else -> kit
}

/** "12 / 33 MB · noch ~40 s" · tr() = 13 langs (kit's progressText = DE/EN only) */
@Composable
private fun dlText(d: Update.Dl): String {
    fun mb(b: Long) = (b + (1L shl 19)) shr 20
    if (d.total <= 0) return tr("lädt … %d MB", "downloading … %d MB").f(mb(d.done))
    if (d.etaSec < 0) return "%d / %d MB".f(mb(d.done), mb(d.total))
    val left = if (d.etaSec < 60) "~${d.etaSec} s" else "~${(d.etaSec + 59) / 60} min"
    return tr("%d / %d MB · noch %s", "%d / %d MB · %s left").f(mb(d.done), mb(d.total), left)
}

/** y it failed ➡ 1 line · Retry resumes (kit) · tr() = 13 langs */
@Composable
private fun failText(w: Update.Why): String = when (w) {
    Update.Why.OFFLINE -> tr("Verbindung weg — „Nochmal“ lädt weiter, wo es war.", "Connection lost — Retry picks up where it stopped.")
    Update.Why.SERVER -> tr("Server hakt gerade — gleich „Nochmal“.", "Server trouble — Retry in a minute.")
    Update.Why.CHECKSUM -> tr("Datei kam kaputt an — „Nochmal“ lädt sie neu.", "File arrived damaged — Retry loads it fresh.")
    Update.Why.SPACE -> tr("Handy-Speicher voll — Platz schaffen, dann „Nochmal“.", "Phone storage full — free some space, then Retry.")
    Update.Why.GONE -> tr("Datei nicht (mehr) auf dem Server — hol sie auf der Webseite.", "File not on the server (any more) — get it on the web page.")
    Update.Why.NO_APK -> tr("Keine App-Datei für diese Version — hol sie auf der Webseite.", "No app file for this version — get it on the web page.")
}
