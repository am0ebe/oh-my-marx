package de.strix.marxversion.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.annotation.RawRes
import de.strix.marxversion.R

/**
 * 🔊 D-035 · 3 tiny sounds (≤ 300 ms, `bin/sounds.py` synthesizes th .ogg) · 1 ⚙️ switch, dflt off
 * - follows th ringer: silent / vibrate ➡ nothing · SoundPool = no audio focus ➡ a podcast keeps playing
 * - map: 📄 page turn (📖 mode) = [Snd.RUSTLE] · ✔️ daily Amen stamp = [Snd.THUD] · big reward + new badge = [Snd.CHIME]
 * - haptics stay th main feel (D-034) · sound only adds on top
 */
enum class Snd(@RawRes val res: Int) { RUSTLE(R.raw.snd_rustle), THUD(R.raw.snd_thud), CHIME(R.raw.snd_chime) }

object Sounds {
    /** mirrors Settings.sounds (MainActivity) · plain var: read fr click handlers, no Compose needed */
    @Volatile var on = false
    private var pool: SoundPool? = null
    private val ids = HashMap<Snd, Int>()

    /** switch on AND ringer normal (not silent / vibrate) */
    fun audible(on: Boolean, ringerMode: Int) = on && ringerMode == AudioManager.RINGER_MODE_NORMAL

    /** true = handed 2 th pool · 1st play right aftr th switch may miss (pool still loading) = fine */
    fun play(ctx: Context, s: Snd): Boolean {
        val ringer = ctx.getSystemService(AudioManager::class.java)?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (!audible(on, ringer)) return false
        val id = ids[s] ?: pool(ctx).let { ids[s] } ?: return false
        return runCatching { pool(ctx).play(id, VOL, VOL, 1, 0, 1f) != 0 }.getOrDefault(false)
    }

    /** load th 3 clips (switch on ➡ ready b4 th 1st tap) */
    fun warm(ctx: Context) { pool(ctx) }

    @Synchronized private fun pool(ctx: Context): SoundPool = pool ?: SoundPool.Builder().setMaxStreams(2)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build().also { p -> Snd.entries.forEach { ids[it] = p.load(ctx.applicationContext, it.res, 1) }; pool = p }

    @androidx.annotation.VisibleForTesting fun poolOrNull(): SoundPool? = pool

    /** 🧪 Robolectric: statics outlive a tst ➡ drop th pool (tied 2 an old app) + switch off */
    @androidx.annotation.VisibleForTesting @Synchronized fun reset() { pool?.release(); pool = null; ids.clear(); on = false }

    private const val VOL = 0.6f
}
