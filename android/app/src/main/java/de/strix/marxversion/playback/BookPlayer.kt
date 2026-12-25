package de.strix.marxversion.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * 🎧 th app's handle on [BookService] (D-097 plain player): 1 MediaController, connected on th 1st ▶ (not at app start)
 *  [now] = th clip playing (`b:<verse>` · `b:<kap>:t`) ➡ th reader turns 2 its page · [playing] = ▶/⏸ icon
 *  end o a chapter ➡ [next] gives th following chapter's clips (if loaded) ➡ appended, keeps reading on
 */
class BookPlayer(
    private val ctx: Context,
    private val title: (kap: String) -> String,
    private val next: (kap: String) -> List<Pair<String, File>>,
    /** ⏩ speed changed outside th app (lock screen btn) ➡ th app saves it as th pref */
    private val onSpeed: (Float) -> Unit = {},
    /** lock-screen "album" line = th pack's voice label (DE "KI-Stimme · scholar-lite" · EN "AI voice · omm-en-d") */
    private val album: () -> String = { "KI-Stimme · scholar-lite" },
    /** where [next] runs (disk) · th app passes its IO pool · dflt = th caller's thread */
    private val io: java.util.concurrent.Executor = java.util.concurrent.Executor { it.run() },
) {
    private val _now = MutableStateFlow<String?>(null)
    private val _playing = MutableStateFlow(false)
    val now: StateFlow<String?> = _now
    val playing: StateFlow<Boolean> = _playing
    private var c: MediaController? = null
    private var fut: ListenableFuture<MediaController>? = null

    private val _sleep = MutableStateFlow<Int?>(null)
    /** 🌙 minutes th timer was set 2 (null = off) · ends on any pause */
    val sleep: StateFlow<Int?> = _sleep
    /** ⏩ th speed th nxt [play] uses (th app passes th pref) */
    var speed = 1f
        private set

    companion object {
        /** ⏩ bar btn cycle (UX r1 #490 · dflt 1×) · 2× 🦠 #616 · pitch stays (Media3 time-stretch, PlaybackParameters pitch 1)
         *  3× out again (🦠 #618 fon: "breaks th voice") ➡ max 2× · a stored 3× ➡ nxt tap = back 2 1× */
        val SPEEDS = listOf(1f, 1.25f, 1.5f, 2f, 0.8f)
        /** stored speed not i th cycle (3× fr DEV 1212.0352) ➡ 1× */
        fun known(s: Float) = if (SPEEDS.any { kotlin.math.abs(it - s) < 0.01f }) s else 1f
        fun nextSpeed(cur: Float) = SPEEDS.getOrElse(SPEEDS.indexOfFirst { kotlin.math.abs(it - cur) < 0.01f } + 1) { SPEEDS[0] }
        /** 🌙 "am Kapitelende" (🦠 @1205) = this value i [sleep] + th service cmd */
        const val SLEEP_KAP = -1
        /** 🌙 bar btn cycle: off ➡ 15 ➡ 30 ➡ 60 ➡ chapter end ➡ off */
        val SLEEPS = listOf(15, 30, 60, SLEEP_KAP)
        fun nextSleep(cur: Int?) = if (cur == null) SLEEPS[0] else SLEEPS.getOrNull(SLEEPS.indexOf(cur) + 1)
        /** `b:13,5` · `b:13:t` ➡ "13" */
        fun kapOf(id: String) = id.removePrefix("b:").substringBefore(',').substringBefore(':')
        /** `b:13,5` ➡ "13,5" (reader verse id) · title / heading clip ➡ null */
        fun verseOf(id: String) = id.removePrefix("b:").takeIf { ',' in it }
        /** may th nxt chapter (asked 4 while `kap`'s last clip started) still be added? only if th queue still ends w `kap`
         *  + th book reads on (not a Leseplan day) · `last` = th queue's last item id now, null = empty */
        fun appendOk(last: String?, kap: String, follow: Boolean) = follow && last != null && kapOf(last) == kap
        /** queue index 4 ▶ fr verse `from`: its clip, o th title / section heading(s) right b4 it (heard 1st) · null / not there = 0 */
        fun startAt(ids: List<String>, from: String?): Int {
            var i = from?.let { ids.indexOf("b:$it") }?.takeIf { it >= 0 } ?: return 0
            while (i > 0 && verseOf(ids[i - 1]) == null) i--
            return i
        }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { _playing.value = isPlaying }
        override fun onPlaybackParametersChanged(p: androidx.media3.common.PlaybackParameters) {
            if (kotlin.math.abs(p.speed - speed) > 0.01f) { speed = p.speed; onSpeed(p.speed) }
        }
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { if (!playWhenReady) _sleep.value = null }   // = service's rule
        override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
            _now.value = item?.mediaId
            c?.let { mc -> if (follow && mc.currentMediaItemIndex == mc.mediaItemCount - 1) item?.mediaId?.let { append(mc, kapOf(it)) } }
        }
        override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) { _now.value = null; _playing.value = false } }
        /** a clip th won't play (file gone: chapter re-installed while it plays) left th bar up w a dead ▶ (QA @1223)
         *  ➡ go on w th nxt clip · none left ➡ bar goes away */
        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            val mc = c
            if (mc != null && mc.hasNextMediaItem()) { mc.seekToNextMediaItem(); mc.prepare(); mc.play() }
            else { _now.value = null; _playing.value = false }
        }
    }

    /** 🧵 #727 (review_1225): th nxt chapter's queue = disk reads (its index.json · a length() per clip, ~300) + a hash per ¶
     *  ➡ was on th main thread, at th start o evy chapter's last clip ➡ now on [io], back on Main only 2 add th items
     *  · a new ▶ / stop / plan day meanwhile ➡ th queue no longer ends w `kap` ➡ dropped ([appendOk]) */
    private fun append(mc: MediaController, kap: String) {
        io.execute {
            val more = runCatching { next(kap) }.getOrDefault(emptyList())
            if (more.isEmpty()) return@execute
            ContextCompat.getMainExecutor(ctx).execute {
                val last = if (mc.mediaItemCount > 0) mc.getMediaItemAt(mc.mediaItemCount - 1).mediaId else null
                if (c === mc && appendOk(last, kap, follow)) mc.addMediaItems(more.map { item(it) })
            }
        }
    }

    private fun item(p: Pair<String, File>): MediaItem {
        val kap = kapOf(p.first)
        return MediaItem.Builder().setMediaId(p.first).setUri(Uri.fromFile(p.second))
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title(kap)).setArtist("Karl Marx · Das Kapital")
                .setAlbumTitle(album()).build()).build()
    }

    /** connect once, then run `f` on th main thread · a 2nd call while connecting queues behind th same future */
    private fun with(f: (MediaController) -> Unit) {
        c?.let { f(it); return }
        val fu = fut ?: MediaController.Builder(ctx, SessionToken(ctx, ComponentName(ctx, BookService::class.java))).buildAsync().also { fut = it }
        fu.addListener({
            val mc = runCatching { fu.get() }.getOrNull() ?: run { fut = null; return@addListener }
            if (c == null) {
                c = mc; mc.addListener(listener)
                // pick up wh th service alr plays (a new handle on a running service, [attach])
                _now.value = mc.currentMediaItem?.mediaId?.takeIf { mc.playbackState != Player.STATE_IDLE }; _playing.value = mc.isPlaying
            }
            f(mc)
        }, ContextCompat.getMainExecutor(ctx))
    }
    /** th service plays on while th Activity + its ViewModel r gone (back at th root, Android ≤ 11) ➡ th reopened app had no bar,
     *  no ⏸ (QA @1223) · service alive ➡ connect now + show its state · not alive ➡ nothing (still no service at app start) */
    fun attach() { if (BookService.alive) with {} }

    /** false = a Leseplan day (🦠 #618): stop aftr its last ¶, no nxt chapter */
    private var follow = true
    /** play these clips (1 whole chapter) fr `start` on · replaces wh was playing · whole chapter queued ➡ ⏮ works back 2 its 1st ¶
     *  `follow` = at th end, go on w th nxt chapter (book) · false = stop there (Leseplan day) */
    fun play(items: List<Pair<String, File>>, start: Int = 0, follow: Boolean = true) {
        if (items.isEmpty()) return
        this.follow = follow
        with { mc -> mc.setMediaItems(items.map { item(it) }, start.coerceIn(0, items.lastIndex), 0L); mc.setPlaybackSpeed(speed); mc.prepare(); mc.play() }
    }
    fun toggle() = with { if (it.isPlaying) it.pause() else it.play() }
    fun skip() = with { if (it.hasNextMediaItem()) it.seekToNextMediaItem(); focusNow() }
    /** ⏮ (🦠 @1205 "skip back paragraph"): > 3 s into th ¶ ➡ its start · else th ¶ b4 (= lock screen ⏮, Media3 seekToPrevious) */
    fun back() = with { it.seekToPrevious(); focusNow() }
    private val _focus = MutableStateFlow(0)
    /** 🎯 ticks when th reader shd jump 2 th ¶ being read even if [now] didn't change (⏮ restarts th same ¶ · bar label tap, 🦠 @1205) */
    val focus: StateFlow<Int> = _focus
    fun focusNow() { _focus.value++ }
    /** ⏩ now (if connected) + 4 th nxt [play] */
    fun speed(f: Float) { speed = f; c?.setPlaybackSpeed(f) }
    /** 🌙 pause i `min` minutes (null = cancel) · th timer runs i [BookService] ➡ survives th app being swiped away */
    fun sleep(min: Int?) {
        val mc = c ?: return
        _sleep.value = min
        mc.sendCustomCommand(SessionCommand(BookService.SLEEP, Bundle.EMPTY), Bundle().apply { putInt(BookService.MIN, min ?: 0) })
    }
    /** also while still connecting (#727): a ▶ queued behind th connect + a stop right aftr (lang flip · delete) ➡ th stop
     *  queues behind it, was dropped (`c` still null) = th book started anyway */
    fun stop() {
        if (c != null || fut != null) with { it.stop(); it.clearMediaItems() }
        _now.value = null; _playing.value = false; _sleep.value = null
    }
    fun release() { c?.release(); c = null; fut?.let { MediaController.releaseFuture(it) }; fut = null }
}
