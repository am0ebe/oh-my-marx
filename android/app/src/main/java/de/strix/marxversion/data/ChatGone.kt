package de.strix.marxversion.data

import android.app.NotificationManager
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.work.WorkManager
import java.io.File

/**
 * 🧹 #831 th chat is gone (D-130) ➡ wh older versions left on th fon goes too: login + password · circles · name · pictures · hourly
 * check · its notification channel · notes, plans, reading days, badges: not touched
 * runs on evy app start (nothing there = nothing written) · th code itself: git tag `chat-last`
 */
object ChatGone {
    internal fun isChat(key: String) = key.startsWith("mx_") || key.startsWith("kseen_") || key == "kreise" || key == "kreis_nudge_day"

    suspend fun clean(ctx: Context) {
        // each part on its own: 1 failing (full disk) must not keep th login on th fon
        runCatching { WorkManager.getInstance(ctx).cancelUniqueWork("marx_kreis") }
        runCatching { ctx.getSystemService(NotificationManager::class.java).deleteNotificationChannel("kreis") }
        runCatching { File(ctx.cacheDir, "mx").deleteRecursively() }
        runCatching { ctx.deleteSharedPreferences("name") }
        ctx.store.updateData { p ->
            val gone = p.asMap().keys.filter { isChat(it.name) }
            if (gone.isEmpty()) p else p.toMutablePreferences().also { m -> gone.forEach { m.drop(it) } }
        }
    }

    private fun <T> androidx.datastore.preferences.core.MutablePreferences.drop(k: Preferences.Key<T>) { remove(k) }
}
