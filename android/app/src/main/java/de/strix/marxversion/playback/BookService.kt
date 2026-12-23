package de.strix.marxversion.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import de.strix.marxversion.R
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import de.strix.marxversion.MainActivity

/** lock-screen ⏩ label: drawable(-de)-xxhdpi/ic_speed_NNN.png = th label rendered (1× · 1,25× DE / 1.25× rest · DejaVu Sans Bold 30 pt
 *  on 72 px) · 2× = 1 PNG 4 all langs (#616) · unknown speed ➡ 1× */
fun speedIcon(speed: Float): Int = when (kotlin.math.round(speed * 100).toInt()) {
    80 -> R.drawable.ic_speed_080; 125 -> R.drawable.ic_speed_125; 150 -> R.drawable.ic_speed_150
    200 -> R.drawable.ic_speed_200; else -> R.drawable.ic_speed_100 }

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
        /** custom cmd (lock screen ⏩ btn, 🦠 @1205): nxt speed i [BookPlayer.SPEEDS] ➡ th app hears it via onPlaybackParametersChanged */
        const val SPEED = "omm.book.speed"
        /** th service runs i this process right now (same process as th app ➡ a static is th truth) · [BookPlayer.attach] */
        @Volatile var alive = false
            private set
    }
    private var session: MediaSession? = null
    private var lastKap: String? = null
    private val main = Handler(Looper.getMainLooper())
    private val nap = Runnable { session?.player?.pause() }
    /** 🌙 "am Kapitelende" (🦠 @1205): pause when th queue moves on 2 th nxt chapter */
    private var napAtKap = false

    /** min > 0 = pause i min minutes · [BookPlayer.SLEEP_KAP] = at th chapter's end · else off */
    private fun sleep(min: Int) {
        main.removeCallbacks(nap)
        napAtKap = min == BookPlayer.SLEEP_KAP
        if (min > 0) main.postDelayed(nap, min * 60_000L)
    }

    @androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])   // setMediaButtonPreferences (lock-screen btns)
    override fun onCreate() {
        super.onCreate()
        alive = true
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
            .setHandleAudioBecomingNoisy(true)   // headphones out = pause, not loudspeaker Marx on th bus
            // 🐛 🦠 @1205 "screen off ➡ voice slowed, lagging, distorted": no wake lock ➡ th CPU napped betw decode bursts
            //   (worst w ⏩ speed = Sonic resampling on th CPU) · LOCAL = CPU stays up while playing local files (manifest WAKE_LOCK)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        // any pause (⏸ · lock screen · BT · timer itself) ends th timer ➡ nxt ▶ = no surprise stop
        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { if (!playWhenReady) { main.removeCallbacks(nap); napAtKap = false } }
            override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                // 🌙 Kapitelende: th 1st clip o th nxt chapter just started ➡ stop at its very start (▶ = goes on w th new chapter)
                val prev = lastKap
                lastKap = item?.mediaId?.let { BookPlayer.kapOf(it) }
                if (napAtKap && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && prev != null && lastKap != prev) {
                    player.pause(); player.seekTo(0)
                }
            }
            // ⏩ lock-screen btn shows th speed itself ("1,25×"), not a generic icon (🦠 @1205 "weird doubled play btn")
            override fun onPlaybackParametersChanged(p: PlaybackParameters) { session?.setMediaButtonPreferences(buttons(p.speed)) }
        })
        // request code 5, not 0 (QA @1223): 0 = th daily Losung notif (Reminder.kt) · same code + UPDATE_CURRENT = 1 shared intent ➡
        //   lock-screen tap carried EXTRA_LOSUNG (threw th listener 2 Today) · codes: 0 Losung · 1 widget · 2 tile · 3 Kreis · 5 book
        val open = PendingIntent.getActivity(this, 5, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session = MediaSession.Builder(this, player).setId("omm-book").setSessionActivity(open).setCallback(Sleepable())
            .setMediaButtonPreferences(buttons(1f))
            .build()
    }

    /** 🔒 lock screen + notification (🦠 @1205 "add skip fwd/back, speed"): ⏮ ¶ back · ⏭ ¶ fwd · ⏩ speed
     *  ⏮ = Media3 seekToPrevious: > 3 s into th ¶ ➡ its start, else th ¶ b4 */
    @androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
    private fun buttons(speed: Float): ImmutableList<CommandButton> {
        val de = java.util.Locale.getDefault().language == "de"
        val icon = speedIcon(speed)
        return ImmutableList.of(
            CommandButton.Builder(CommandButton.ICON_PREVIOUS).setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS)
                .setDisplayName(if (de) "Absatz zurück" else "Previous paragraph").setSlots(CommandButton.SLOT_BACK).build(),
            CommandButton.Builder(CommandButton.ICON_NEXT).setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT)
                .setDisplayName(if (de) "Nächster Absatz" else "Next paragraph").setSlots(CommandButton.SLOT_FORWARD).build(),
            CommandButton.Builder(CommandButton.ICON_PLAYBACK_SPEED).setCustomIconResId(icon).setSessionCommand(SessionCommand(SPEED, Bundle.EMPTY))
                .setDisplayName(if (de) "Tempo" else "Speed").setSlots(CommandButton.SLOT_OVERFLOW).build(),
        )
    }

    /** 🌙 th custom cmd = Media3's documented pattern (AcceptedResultBuilder · DEFAULT_SESSION_COMMANDS) ➡ marked @UnstableApi
     *  = may change on a media3 bump (compile breaks, not th fon) */
    @androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
    private inner class Sleepable : MediaSession.Callback {
        override fun onConnect(s: MediaSession, c: MediaSession.ControllerInfo): MediaSession.ConnectionResult =
            MediaSession.ConnectionResult.AcceptedResultBuilder(s).setAvailableSessionCommands(
                MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().add(SessionCommand(SLEEP, Bundle.EMPTY))
                    .add(SessionCommand(SPEED, Bundle.EMPTY)).build()).build()
        override fun onCustomCommand(s: MediaSession, c: MediaSession.ControllerInfo, cmd: SessionCommand, args: Bundle): ListenableFuture<SessionResult> {
            when (cmd.customAction) {
                SLEEP -> sleep(args.getInt(MIN, 0))
                SPEED -> s.player.setPlaybackSpeed(BookPlayer.nextSpeed(s.player.playbackParameters.speed))
                else -> return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
            }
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
        alive = false
        main.removeCallbacks(nap)
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }
}
