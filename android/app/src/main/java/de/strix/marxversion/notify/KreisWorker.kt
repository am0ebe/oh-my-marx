package de.strix.marxversion.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.strix.marxversion.MainActivity
import de.strix.marxversion.MarxApp
import de.strix.marxversion.R
import de.strix.marxversion.data.Lang
import de.strix.marxversion.data.Matrix
import de.strix.marxversion.data.T
import de.strix.marxversion.data.f
import de.strix.marxversion.data.t
import de.strix.marxversion.logic.today
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import java.util.concurrent.TimeUnit

// 🔔 Lesekreis notifications wo a push server: WorkManager polls th circles ~hourly (Android batches it, battery-friendly).
//   1) new chat msgs fr others since last seen ➡ "👥 Kapital-Küche · Rosa: …"
//   2) evening nudge (≥ 19:00, max 1/day): others read today, I didn't ➡ "Rosa + Max haben heute gelesen — du noch nicht ☭"
//      Hooked: social trigger (th tribe, not th app, reminds u) · only if u r i a circle = u asked 4 it

private const val CHANNEL = "kreis"
private const val WORK = "marx_kreis"
private const val NOTIF_NUDGE = 21   // (20 = th old per-Kreis slot, now kreisNotifId)

private val NEW_MSG = T("👥 %s · %s: %s", "👥 %s · %s: %s")
private val MORE = T("(+%d weitere)", "(+%d more)")
private val PHOTO = T("🖼️ Foto", "🖼️ Photo")

/** th "seen up 2 here" mark a Kreis gets on th worker's 1st look · nvr 0 = "no mark yet" */
internal fun firstSeenMark(newest: Long) = maxOf(newest, 1L)

/** 1 notification slot per Kreis, 1000..100 999 · review_1225: was `20 + hash % 1000` = −979..1019 ➡ a room cd land on 21
 *  (evening nudge) o 30 (🆕 update, appkit) + replace that notification, + `%` o a negative hash = a negative id */
internal fun kreisNotifId(room: String) = NOTIF_MSG_BASE + Math.floorMod(room.hashCode(), 100_000)
private const val NOTIF_MSG_BASE = 1000

/** wh th notification says 4 1 chat msg: a photo = [photo] (its Matrix body = th file name "image.jpg", 🐛 #618) */
internal fun kreisPreview(m: Matrix.Event, photo: String) = if (m.image != null) photo else m.text

/** wh 1 look at 1 Kreis decides · [mark] = new "seen up 2 here" (null = leave it) · [announce] = th newest msg fr sb else
 *  since th old mark (null = say nothing) · [more] = how many oth new ones stand behind it */
internal data class KreisLook(val mark: Long?, val announce: Matrix.Event?, val more: Int)

/** th worker's rule, wo Android (review_1225 tst gap: it ran only on a fon):
 *  no mark yet = 1st look ➡ mark, say nothing (no backlog flood) · else th newest msg o th others aftr th mark, once */
internal fun kreisLook(tl: List<Matrix.Event>, seen: Long?, me: String): KreisLook {
    val newest = tl.maxOfOrNull { it.ts } ?: 0
    if (seen == null) return KreisLook(firstSeenMark(newest), null, 0)
    val fresh = tl.filter { it.type == "m.room.message" && it.sender != me && it.ts > seen }
    return KreisLook(newest.takeIf { it > seen }, fresh.maxByOrNull { it.ts }, (fresh.size - 1).coerceAtLeast(0))
}
private val NUDGE_T = T("👥 Dein Lesekreis hat heute gelesen", "👥 Your reading circle read today")
private val NUDGE_X = T("%s — magst du dazukommen? Ein Vers reicht.", "%s — want to join in? One verse is enough.")

class KreisWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as MarxApp
        val s = app.prefs.mxSession() ?: return Result.success()
        val kreise = app.prefs.kreise.first().ifEmpty { return Result.success() }
        val lang = app.prefs.settings.first().lang
        app.content.load()
        val table = app.content.tr(lang)
        val day = today()
        val readOthers = mutableSetOf<String>()
        for (k in kreise) {
            val tl = Matrix.timeline(s, k.room) ?: continue   // couldn't load ➡ nxt hour (nvr mark "seen" on a failed fetch)
            // 1) chat
            // 1st run: no backlog flood · mark ≥ 1 (review_1225): an empty Kreis = newest 0 = a mark th nvr got stored
            //   (setKreisSeen only raises) ➡ "1st run" again on its 1st real msg ➡ that one was nvr announced
            val seen = app.prefs.kreisSeen(k.room)
            val look = kreisLook(tl, seen, s.userId)
            look.announce?.let { m ->
                val more = if (look.more > 0) " " + table.t(lang, MORE.first, MORE.second).f(look.more) else ""
                val txt = kreisPreview(m, table.t(lang, PHOTO.first, PHOTO.second))
                notify(applicationContext, kreisNotifId(k.room),
                    table.t(lang, NEW_MSG.first, NEW_MSG.second).f(k.name, m.name, txt) + more, txt)
            }
            look.mark?.let { app.prefs.setKreisSeen(k.room, it) }
            if (seen == null) continue   // 1st look at this Kreis = only th mark (as b4: no "who read today" fr a backlog)
            // 2) who read today
            tl.filter { it.type == Matrix.AMEN && it.day == day && it.sender != s.userId }.forEach { readOthers += it.name }
        }
        val iRead = app.db.logs().days().first().any { it.date == day }
        if (!iRead && readOthers.isNotEmpty() && de.strix.marxversion.logic.Now.time().hour >= 19 && app.prefs.nudgeDay() != day) {
            app.prefs.setNudgeDay(day)
            notify(applicationContext, NOTIF_NUDGE, table.t(lang, NUDGE_T.first, NUDGE_T.second),
                table.t(lang, NUDGE_X.first, NUDGE_X.second).f(readOthers.take(3).joinToString(" + ")))
        }
        return Result.success()
    }
}

private fun notify(ctx: Context, id: Int, title: String, text: String) {
    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    val ch = NotificationChannel(CHANNEL, "Lesekreise", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Neue Nachrichten + wer heute gelesen hat" }
    ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    val open = PendingIntent.getActivity(ctx, 3, Intent(ctx, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_POP, "kreis"),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val n = NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_launcher_fg)
        .setContentTitle(title).setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(open).setAutoCancel(true).build()
    NotificationManagerCompat.from(ctx).notify(id, n)
}

/** ~hourly, only w network · KEEP = don't reset th timer on evy app start */
fun scheduleKreis(ctx: Context) {
    val req = PeriodicWorkRequestBuilder<KreisWorker>(1, TimeUnit.HOURS)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
    WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
}
