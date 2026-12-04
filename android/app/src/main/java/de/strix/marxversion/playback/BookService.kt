package de.strix.marxversion.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import de.strix.marxversion.MainActivity

/**
 * 🎧 audiobook playback (D-097, plain player v1): ExoPlayer inside a MediaSessionService
 *  ➡ plays on w th screen off · lock screen + notification controls · BT / headset keys · unplug = pause
 *  th app talks 2 it only via a MediaController (ui/BookPlayer.kt) · th queue = verse clips (mediaId = `b:<verse>`)
 *  🌙 sleep timer (UX r1 #490) lives HERE, not i th app: app swiped away while playing ➡ timer still pauses
 */
class BookService : MediaSessionService() {
    companion object {
        /** custom cmd: args `min` > 0 = pause i `min` minutes · 0 / absent = cancel */
        const val SLEEP = "omm.book.sleep"
        const val MIN = "min"
    }
    private var session: MediaSession? = null
    private val main = Handler(Looper.getMainLooper())
    private val nap = Runnable { session?.player?.pause() }

    private fun sleep(min: Int) {
        main.removeCallbacks(nap)
        if (min > 0) main.postDelayed(nap, min * 60_000L)
    }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
            .setHandleAudioBecomingNoisy(true)   // headphones out = pause, not loudspeaker Marx on th bus
            .build()
        // any pause (⏸ · lock screen · BT · timer itself) ends th timer ➡ nxt ▶ = no surprise stop
        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { if (!playWhenReady) main.removeCallbacks(nap) }
        })
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session = MediaSession.Builder(this, player).setId("omm-book").setSessionActivity(open).setCallback(Sleepable())
            .build()
    }

    /** 🌙 th custom cmd = Media3's documented pattern (AcceptedResultBuilder · DEFAULT_SESSION_COMMANDS) ➡ marked @UnstableApi
     *  = may change on a media3 bump (compile breaks, not th fon) */
    @androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
    private inner class Sleepable : MediaSession.Callback {
        override fun onConnect(s: MediaSession, c: MediaSession.ControllerInfo): MediaSession.ConnectionResult =
            MediaSession.ConnectionResult.AcceptedResultBuilder(s).setAvailableSessionCommands(
                MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().add(SessionCommand(SLEEP, Bundle.EMPTY)).build()).build()
        override fun onCustomCommand(s: MediaSession, c: MediaSession.ControllerInfo, cmd: SessionCommand, args: Bundle): ListenableFuture<SessionResult> {
            if (cmd.customAction != SLEEP) return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
            sleep(args.getInt(MIN, 0))
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** app swiped away while paused ➡ go (playing = keep reading aloud, like any audiobook app) */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        main.removeCallbacks(nap)
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }
}
