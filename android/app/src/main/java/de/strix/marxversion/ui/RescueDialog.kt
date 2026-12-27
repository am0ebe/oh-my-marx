package de.strix.marxversion.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import de.strix.marxversion.MarxApp
import de.strix.marxversion.data.DbRescue
import de.strix.marxversion.data.f
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 💾 #775 th notes file was broken at th start ➡ wh happened · wh's back · th damaged file can go out (share sheet) · once */
@Composable
fun RescueDialog(r: DbRescue.Report, onDone: () -> Unit) {
    val ctx = LocalContext.current
    MarxDialog(onDone, title = tr("Deine Notizen-Datei war beschädigt", "Your notes file was damaged"), primary = DialogAction(tr("Ok", "Ok"), onDone),
        defer = if (r.file == null) null else DialogAction(tr("Beschädigte Datei teilen", "Share damaged file")) { shareDamaged(ctx, r) }) {
        Column(Modifier.fillMaxWidth()) {
            Text(tr("Das kann passieren, wenn das Handy mitten im Speichern ausgeht. Wieder da: Notizen und Markierungen: %d · Lesetage: %d. Schau kurz, ob dein letzter Eintrag dabei ist.",
                "This can happen when the phone switches off in the middle of saving. Back again: notes and marks: %d · reading days: %d. Check that the last thing you wrote is there.")
                .f(r.marks, r.days), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** 💾 broke while th app runs ➡ nothing can be saved til a restart (th start brings th rows back) */
@Composable
fun BrokenNowDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    MarxDialog(onDismiss, title = tr("Deine Notizen-Datei ist beschädigt", "Your notes file is damaged"),
        primary = DialogAction(tr("App neu starten", "Restart app")) { restart(ctx) }) {
        Text(tr("Bis zum Neustart kann die App nichts speichern. Danach holt sie zurück, was noch lesbar ist.",
            "Until a restart the app can't save anything. After it, the app brings back everything still readable."),
            style = MaterialTheme.typography.bodyLarge)
    }
}

private fun restart(ctx: Context) {
    val start = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.component ?: return
    ctx.startActivity(Intent.makeRestartActivityTask(start))
    Runtime.getRuntime().exit(0)
}

private fun shareDamaged(ctx: Context, r: DbRescue.Report) {
    val app = ctx.applicationContext as? MarxApp ?: return
    app.scope.launch(Dispatchers.IO) {
        val f = DbRescue.zip(ctx, r) ?: return@launch
        val send = Intent(Intent.ACTION_SEND).setType("application/zip")
            .putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        withContext(Dispatchers.Main) { runCatching { ctx.startActivity(Intent.createChooser(send, null)) } }
    }
}
