package de.strix.marxversion.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.strix.marxversion.data.SavedData
import de.strix.marxversion.data.f
import de.strix.marxversion.ui.ds.Ds
import de.strix.marxversion.ui.ds.Space
import de.strix.marxversion.ui.ds.TextBtn
import de.strix.marxversion.ui.ds.asHeading

/** 💾 1 tap ➡ file i Downloads · Android < 10 o no space there ➡ Android's own "save as" · `done(name)` only wh it's really written */
@Composable
fun rememberSaveData(vm: AppVm, done: (String) -> Unit): () -> Unit {
    var asked by rememberSaveable { mutableStateOf("") }   // th name we proposed · outlives a rotate under Android's picker
    val place = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(SavedData.MIME)) { uri ->
        if (uri != null) vm.saveDataTo(uri) { ok -> if (ok) done(asked) }
    }
    return { vm.saveData { name -> if (name != null) done(name) else { asked = SavedData.fileName(); runCatching { place.launch(asked) } } } }
}

/** 📂 pick th saved file ➡ `done(wh came back)` · null = not our file · picker closed = nothing happens */
@Composable
fun rememberBringBack(vm: AppVm, done: (SavedData.Back?) -> Unit): () -> Unit {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.bringBack(uri, done) }
    return { runCatching { pick.launch(arrayOf("*/*")) } }   // phones name a .json differently ➡ no type filter, th app looks inside
}

@Composable
internal fun savedText(name: String) = tr("✔️ Gespeichert: Ordner „Downloads“, Datei %s", "✔️ Saved: folder “Downloads”, file %s").f(name)
@Composable
internal fun backText(b: SavedData.Back?) = if (b == null) tr("Das ist keine Sicherung aus dieser App. Such nach „oh-my-marx-…json“ im Ordner Downloads.",
    "That's not a file saved by this app. Look for “oh-my-marx-…json” in the Downloads folder.")
    else tr("✔️ Wieder da: Notizen und Markierungen: %d · Lesetage: %d", "✔️ Back again: notes and marks: %d · reading days: %d").f(b.marks, b.days)

/** ⚙️ "Your data": save · bring back */
@Composable
fun SavedDataSection(vm: AppVm) {
    var msg by remember { mutableStateOf<(@Composable () -> String)?>(null) }
    val save = rememberSaveData(vm) { name -> msg = { savedText(name) } }
    val back = rememberBringBack(vm) { b -> msg = { backText(b) } }
    Column(Modifier.fillMaxWidth()) {
        Text(tr("Deine Daten", "Your data"), fontWeight = FontWeight.Bold, modifier = Modifier.asHeading())
        Text(tr("Notizen, Markierungen, Lesetage, Abzeichen und Einstellungen als eine Datei.",
            "Notes, marks, reading days, badges and settings as one file."),
            style = MaterialTheme.typography.bodyMedium, color = Ds.inkMuted)
        TextBtn(tr("Meine Daten sichern", "Save my data"), save)
        TextBtn(tr("Zurückholen", "Bring it back"), back)
        msg?.let { Text(it(), style = MaterialTheme.typography.bodyMedium, color = Ds.ink) }
    }
}

/** Today, only on a fresh install wo own data: 1 slim line "had th app before? Bring it back" · gone aftr th 1st read day
 *  th app can't see its old file aftr a re-install ➡ can't K who needs it ➡ on screen 1 4 all (D-139) */
@Composable
fun BringBackCard(vm: AppVm, modifier: Modifier = Modifier) {
    val fresh by vm.fresh.collectAsStateWithLifecycle()
    val asked by vm.freshSeen.collectAsStateWithLifecycle()
    var result by remember { mutableStateOf<(@Composable () -> String)?>(null) }
    val back = rememberBringBack(vm) { b -> result = { backText(b) }; if (b != null) vm.freshAsked() }
    val said = result
    if (said != null) Card(colors = CardDefaults.cardColors(containerColor = Ds.paperHi), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(Space.m)) {
            Text(said(), style = MaterialTheme.typography.bodyMedium, color = Ds.ink)
            TextBtn(tr("Ok", "Ok"), { result = null })
        }
    } else if (fresh && !asked) FlowRow(modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically) {
        Text(tr("Hattest du die App schon?", "Had the app before?"), style = MaterialTheme.typography.bodyMedium, color = Ds.inkMuted)
        TextBtn(tr("Zurückholen", "Bring it back"), back)
    }
}

/** ✔️ DEV: th line th proves an update went thru · tap = gone */
@Composable
fun UpdateWorkedCard(vm: AppVm, modifier: Modifier = Modifier) {
    val from by vm.arrivedFrom.collectAsStateWithLifecycle()
    val old = from ?: return
    Card(onClick = { vm.arrivedSeen() }, colors = CardDefaults.cardColors(containerColor = Ds.paperHi), modifier = modifier.fillMaxWidth()) {
        val now = de.strix.marxversion.BuildConfig.VERSION_NAME
        Text(if (old.isEmpty()) tr("✔️ Update hat geklappt: jetzt %s", "✔️ Update worked: now %s").f(now)
            else tr("✔️ Update hat geklappt: %s ➡ %s", "✔️ Update worked: %s ➡ %s").f(old, now),
            style = MaterialTheme.typography.bodyMedium, color = Ds.ink, modifier = Modifier.padding(Space.m))
    }
}
