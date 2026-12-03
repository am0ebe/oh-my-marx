package de.strix.marxversion.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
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
) {
    private val _now = MutableStateFlow<String?>(null)
    private val _playing = MutableStateFlow(false)
    val now: StateFlow<String?> = _now
    val playing: StateFlow<Boolean> = _playing
    private var c: MediaController? = null
    private var fut: ListenableFuture<MediaController>? = null

    companion object {
        /** `b:13,5` · `b:13:t` ➡ "13" */
        fun kapOf(id: String) = id.removePrefix("b:").substringBefore(',').substringBefore(':')
        /** `b:13,5` ➡ "13,5" (reader verse id) · title clip ➡ null */
        fun verseOf(id: String) = id.removePrefix("b:").takeIf { ',' in it }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { _playing.value = isPlaying }
        override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
            _now.value = item?.mediaId
            c?.let { mc -> if (mc.currentMediaItemIndex == mc.mediaItemCount - 1) item?.mediaId?.let { append(mc, kapOf(it)) } }
        }
        override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) { _now.value = null; _playing.value = false } }
    }

    private fun append(mc: MediaController, kap: String) {
        val more = next(kap)
        if (more.isNotEmpty()) mc.addMediaItems(more.map { item(it) })
    }

    private fun item(p: Pair<String, File>): MediaItem {
        val kap = kapOf(p.first)
        return MediaItem.Builder().setMediaId(p.first).setUri(Uri.fromFile(p.second))
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title(kap)).setArtist("Karl Marx · Das Kapital")
                .setAlbumTitle("KI-Stimme · scholar-lite").build()).build()
    }

    /** connect once, then run `f` on th main thread · a 2nd call while connecting queues behind th same future */
    private fun with(f: (MediaController) -> Unit) {
        c?.let { f(it); return }
        val fu = fut ?: MediaController.Builder(ctx, SessionToken(ctx, ComponentName(ctx, BookService::class.java))).buildAsync().also { fut = it }
        fu.addListener({
            val mc = runCatching { fu.get() }.getOrNull() ?: run { fut = null; return@addListener }
            if (c == null) { c = mc; mc.addListener(listener) }
            f(mc)
        }, ContextCompat.getMainExecutor(ctx))
    }

    /** play these clips (1 chapter, fr a verse on) · replaces wh was playing */
    fun play(items: List<Pair<String, File>>) {
        if (items.isEmpty()) return
        with { mc -> mc.setMediaItems(items.map { item(it) }); mc.prepare(); mc.play() }
    }
    fun toggle() = with { if (it.isPlaying) it.pause() else it.play() }
    fun skip() = with { if (it.hasNextMediaItem()) it.seekToNextMediaItem() }
    fun stop() { c?.run { stop(); clearMediaItems() }; _now.value = null; _playing.value = false }
    fun release() { c?.release(); c = null; fut?.let { MediaController.releaseFuture(it) }; fut = null }
}
