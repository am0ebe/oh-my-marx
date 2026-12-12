package de.strix.marxversion.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import android.os.Build
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import de.strix.marxversion.R
import de.strix.marxversion.MarxApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import de.strix.marxversion.data.Lang
import de.strix.marxversion.logic.Feast
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

const val APP_NAME = "Oh My Marx ☭"  // @1103 (was bibleApp = YouVersion's name) · applicationId stays de.strix.marxversion

// ── Spruchkarte: kitsch sunset + Marx quote ➡ png ➡ Android share sheet ──
// drawn w plain android.graphics.Canvas (simpler than capturing a composable) · same bitmap = Losung popup preview

/** 📉 th crisis shout i evy lang (card header + shake flash) · short on purpose: it's 120 px / 56 sp */
fun kriseWord(lang: Lang) = "📉 " + when (lang) {
    Lang.DE -> "KRISE!"; Lang.EN -> "CRISIS!"; Lang.IT -> "CRISI!"; Lang.ES -> "¡CRISIS!"
    Lang.PT -> "CRISE!"; Lang.ZH -> "危机！"; Lang.AR -> "!أزمة"
    Lang.FR -> "CRISE !"; Lang.RU -> "КРИЗИС!"; Lang.HI -> "संकट!"; Lang.BN -> "সংকট!"; Lang.UR -> "!بحران"; Lang.ID -> "KRISIS!"
}

/** 📉 crisis card palette: black ➡ blood ➡ alarm red */
private val KRISE_COLORS = intArrayOf(0xFF000000.toInt(), 0xFF3A0000.toInt(), 0xFF8E0000.toInt(), 0xFFE53935.toInt())

/**
 * feast ≠ null ➡ 🎉 Sondermotiv: its colours + its emoji next 2 th saint · krise ➡ 📉 black/red, crashing chart, no halo
 * evy normal card: 😇 Saint Marx (halo + beard = res/drawable/ic_launcher_fg) on top
 * title ≠ null ➡ set i a gentle arch ABOVE th saint's halo (QA r4 @1113: "Quote of th day" crowns th face · r3 had it under)
 * no sun disc (QA r3: occluded txt · share = exactly wh was seen) · no app-name line (QA r4: name + link ride i th share txt)
 */
fun cardBitmap(ctx: Context, quote: String, ref: String, lang: Lang, feast: Feast? = null, krise: Boolean = false, title: String? = null): Bitmap {
    val w = CARD_W; val h = CARD_H
    val bmp = createBitmap(w, h)
    val c = Canvas(bmp)
    // Kalenderspruch-Sonnenuntergang (or th feast's palette / crisis)
    val bg = Paint().apply {
        shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
            if (krise) KRISE_COLORS else feast?.colors ?: intArrayOf(0xFF2B1B4F.toInt(), 0xFFB3261E.toInt(), 0xFFF29E4C.toInt(), 0xFFFFD98E.toInt()),
            floatArrayOf(0f, 0.45f, 0.8f, 1f), Shader.TileMode.CLAMP)
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
    // saint box = 280 px · w/ an arch title it moves down so th arch sits above th halo (halo = y 17..27 o th 108 viewport)
    val saintTop = if (title != null) 85 else 10
    if (krise) {
        // 📉 jagged crash line across th card + "KRISE!" header
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 14f; color = 0x66FFFFFF; strokeJoin = Paint.Join.ROUND }
        val pts = floatArrayOf(0f, 0.30f, 0.12f, 0.26f, 0.22f, 0.34f, 0.33f, 0.29f, 0.45f, 0.45f, 0.55f, 0.40f, 0.66f, 0.62f, 0.78f, 0.57f, 0.9f, 0.85f, 1f, 0.97f)
        val path = android.graphics.Path().apply {
            moveTo(pts[0] * w, pts[1] * h)
            for (i in 2 until pts.size step 2) lineTo(pts[i] * w, pts[i + 1] * h)
        }
        c.drawPath(path, line)
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt(); textSize = 120f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(18f, 0f, 0f, 0xFFFF1744.toInt())
        }
        val t = kriseWord(lang)
        c.drawText(t, w / 2f - head.measureText(t) / 2f, 190f, head)
    } else if (feast != null) {
        // 🥚 D-066: feast ➡ th day's egg as a round badge (♀ on Frauentag, pumpkin on Halloween …) · was: saint + emoji
        //   108 canvas cropped 2 its inner 72 (= launcher look) ➡ drawable bounds 1.5× th 240-px circle, clipped
        de.strix.marxversion.ui.ds.drawEgg(ctx, c, feast, w / 2, saintTop + 150, 120, ring = 0f)
        c.drawCircle(w / 2f, saintTop + 150f, 120f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 6f; color = 0xE6FFFFFF.toInt() })
    } else {
        // 😇 Saint Marx (vector: halo + hair + beard)
        ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_fg)?.apply {
            setBounds(w / 2 - 140, saintTop, w / 2 + 140, saintTop + 280)
            draw(c)
        }
    }

    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        setShadowLayer(8f, 0f, 3f, 0x99000000.toInt())
    }
    // 🌈 title arch: top o a circle (r 600) peaking at y 95 = just above th halo · #246: a feast greeting (≤ 100 chars) overflowed
    //   th fixed 56° ➡ Skia piled th spill-over glyphs at both path ends (looked like symbols cutting th line) ➡ now: arch = only
    //   th greeting's headline · shrink 48 ➡ 30 at 56°, then curve wider (≤ 100°, ends wrap down beside th egg), then ➡ 24, last ➡ "…"
    //   · th rest o th greeting = small lines under th egg (share = exactly wh's seen, punchline included)
    var tailBottom = 0f
    title?.let { t ->
        val (head, tail) = archSplit(t)
        val r = 600f; val peak = 95f; val perDeg = (Math.PI * r / 180).toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFE9A8.toInt(); typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); letterSpacing = 0.14f
            setShadowLayer(10f, 0f, 3f, 0xAA000000.toInt())
        }
        var label = head.uppercase()
        var ts = 48f
        p.textSize = ts
        while (p.measureText(label) > 56f * perDeg && ts > 30f) { ts -= 2f; p.textSize = ts }
        while (p.measureText(label) > ARCH_MAX_SWEEP * perDeg && ts > 24f) { ts -= 2f; p.textSize = ts }
        while (p.measureText(label) > ARCH_MAX_SWEEP * perDeg && label.length > 2) label = label.dropLast(2).trimEnd() + "…"
        val sweep = (p.measureText(label) / perDeg + 4f).coerceIn(56f, ARCH_MAX_SWEEP + 4f)
        val len = sweep * perDeg
        val arc = android.graphics.Path().apply { addArc(android.graphics.RectF(w / 2f - r, peak, w / 2f + r, peak + 2 * r), 270f - sweep / 2, sweep) }
        c.drawTextOnPath(label, arc, ((len - p.measureText(label)) / 2f).coerceAtLeast(0f), 0f, p)
        tail?.let { s ->
            val tq = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFE9A8.toInt(); textSize = 34f; typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                setShadowLayer(8f, 0f, 3f, 0xAA000000.toInt())
            }
            val tl = StaticLayout.Builder.obtain(s, 0, s.length, tq, w - 200).setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.1f).setMaxLines(3).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
            val top = saintTop + 290f
            c.withTranslation(100f, top) { tl.draw(this) }
            tailBottom = top + tl.height + 30f
        }
    }
    // quote room: under th saint (+ th greeting's tail) ➡ above th ref line
    val minTop = maxOf(saintTop + 290f, tailBottom)
    val refY = h - 80f
    val room = refY - 70f - minTop
    val mid = (minTop + refY - 50f) / 2f

    val txt = lang.quote(quote)
    var size = 64f
    var layout: StaticLayout
    do {  // shrink til th quote fits
        tp.textSize = size
        layout = StaticLayout.Builder.obtain(txt, 0, txt.length, tp, w - 160)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0f, 1.15f).build()
        size -= 4f
    } while (layout.height > room && size > 28f)
    if (layout.height > room) {
        // still 2 long at th smallest size (a whole paragraph) ➡ as many lines as fit, then "…"
        val lines = (room / (layout.height.toFloat() / layout.lineCount)).toInt().coerceAtLeast(1)
        layout = StaticLayout.Builder.obtain(txt, 0, txt.length, tp, w - 160)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0f, 1.15f)
            .setMaxLines(lines).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
    }
    c.withTranslation(80f, (mid - layout.height / 2f).coerceAtLeast(minTop)) { layout.draw(this) }

    val small = TextPaint(tp).apply { textSize = 40f; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL) }
    val by = "— Karl Marx, $ref"
    c.drawText(by, w / 2f - small.measureText(by) / 2f, refY, small)
    return bmp
}

/** 🌈 widest arch (°) · ends wrap down beside th egg/saint, still inside th card */
private const val ARCH_MAX_SWEEP = 100f

/**
 * 🌈 #246: arch title ➡ (headline, rest) · cut at th 1st " — " · ": " · "! " · "? " · ". " (not "14. März") · CJK ！：。—— · Hindi ।
 *   dash + colon + full stop dropped fr th headline, ! ? kept · no cut ➡ (whole, null) · "Quote o th day" stays 1 piece
 */
fun archSplit(t: String): Pair<String, String?> {
    val cuts = listOf(" — " to "", " – " to "", "——" to "", "—" to "", ": " to "", "：" to "", "! " to "!", "！" to "！",
        "? " to "?", "؟ " to "؟", "。" to "", "। " to "", ". " to "")
    val hit = cuts.mapNotNull { (sep, keep) ->
        var i = t.indexOf(sep)
        while (sep == ". " && i > 0 && t[i - 1].isDigit()) i = t.indexOf(sep, i + 1)  // "14. März" · "1. Mai" ≠ sentence end
        if (i <= 0) null else Triple(i, sep, keep)
    }.minByOrNull { it.first } ?: return t to null
    val (i, sep, keep) = hit
    val head = t.substring(0, i).trim() + keep
    val tail = t.substring(i + sep.length).trim()
    return head to tail.ifEmpty { null }
}

/** 🃏 card size · QA r4 @1113: less high (was 1080×1350 w ~320 px empty under th ref) · evy card view uses CARD_RATIO */
const val CARD_W = 1080
const val CARD_H = 1200
const val CARD_RATIO = CARD_W.toFloat() / CARD_H

/** link on evy shared thing (viral loop: card ➡ "what app is that?" ➡ link) */
const val APP_LINK = "https://scagent.de/oh-my-marx/"

/** th receiver 4 th last share sheet · only 1 alive: a cancelled sheet never calls back ➡ drop it on th nxt share */
private var chosenReceiver: BroadcastReceiver? = null

/**
 * 📤 open th share sheet · 🎖️ count (Orden / 1st-share badge) ONLY when th user picks a target
 * Android tells us via createChooser(IntentSender) ➡ cancel = no callback = no count (QA @1112: badge fired w sheet still open)
 * ⚠️ "picked a target" ≠ "sent" (user can still back out inside th target app) — closest Android lets us K
 */
private fun launchChooser(ctx: Context, send: Intent, title: String) {
    val app = ctx.applicationContext
    chosenReceiver?.let { runCatching { app.unregisterReceiver(it) } }
    val action = app.packageName + ".SHARE_CHOSEN"
    val rec = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            runCatching { app.unregisterReceiver(this) }
            if (chosenReceiver === this) chosenReceiver = null
            (app as? MarxApp)?.let { a -> a.scope.launch { a.prefs.shared() } }
        }
    }
    chosenReceiver = rec
    ContextCompat.registerReceiver(app, rec, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
    val pi = PendingIntent.getBroadcast(app, 0, Intent(action).setPackage(app.packageName), flags)
    ctx.startActivity(Intent.createChooser(send, title, pi.intentSender))
}

/**
 * 🐢 QA @1112 "share btn lags": render (StaticLayout 1080×1350) + PNG-compress (~1 MB) ran on th MAIN thread at th tap ➡ frozen UI.
 * Now: both on Dispatchers.Default, only startActivity back on main.
 */
fun shareCard(ctx: Context, make: () -> Bitmap, text: String, chooserTitle: String) {
    val app = ctx.applicationContext as? MarxApp ?: return
    app.scope.launch(Dispatchers.Default) {
        val bmp = make()
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "marx.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, if ("scagent.de" in text) text else "$text · $APP_LINK")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        withContext(Dispatchers.Main) { launchChooser(ctx, send, chooserTitle) }
    }
}

/** same, bitmap alr there (popup) — still compresses off-main */
fun shareCard(ctx: Context, bmp: Bitmap, text: String, chooserTitle: String) = shareCard(ctx, { bmp }, text, chooserTitle)

/** 📤 "share th app" (text + link, no image) · counts like a card share once a target is picked */
fun shareApp(ctx: Context, text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "$text $APP_LINK") }
    launchChooser(ctx, send, chooserTitle)
}

fun copyText(ctx: Context, text: String) {
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Marx", text))
}

/** 📋 lil copy btn (like on a chat app's code block) · Android 13+ shows its own "copied" bubble ➡ toast only below */
@Composable
fun CopyIcon(text: String, tint: Color = MaterialTheme.colorScheme.secondary) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val done = tr("📋 Kopiert", "📋 Copied")
    IconButton(onClick = {
        copyText(ctx, text)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(ctx, done, Toast.LENGTH_SHORT).show()
    }, modifier = Modifier.size(36.dp)) {
        Icon(painterResource(R.drawable.ic_copy), tr("Kopieren", "Copy"), Modifier.size(18.dp), tint = tint)
    }
}

// ── 🔊 Vorlesen = our own AI voice only (D-101, 🦠 @1205 "no Android TTS ANYwhere") ──
// quote card · Andacht ➡ voice pack clip (D-085) · book ¶ ➡ th audiobook (ui/BookUi.kt) · no clip = no sound (was: system TTS + "personas")
// th persona DSP (logic/Voice.kt: layers + Hall over TTS wavs) is unused since D-101

class Speaker(ctx: Context) {
    private val app = ctx.applicationContext
    var speaking by mutableStateOf(false); private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var player: MediaPlayer? = null

    /** 🔊 AI voice label while a pack clip plays (contract: AI speech is labelled) · null = system TTS / quiet */
    var aiLabel by mutableStateOf<String?>(null); private set
    /** which clip th label belongs 2 (quote card ⬄ Andacht share 1 Speaker) · only read while aiLabel != null */
    var aiId by mutableStateOf<String?>(null); private set
    /** th label, only if th playing clip is `id` */
    fun aiLabelFor(id: String): String? = aiLabel?.takeIf { aiId == id }
    private val packs = (app as? de.strix.marxversion.MarxApp)?.voice

    /** tap again while talking = stop · id (`q:<verse>` · `a:<plan>:<day>`) + installed pack + fresh clip ➡ plays (D-085)
     *  no pack clip ➡ `book` (th audiobook's clip o th whole ¶ + its voice name, #616) · neither / bad file ➡ stays quiet (D-101: no system TTS) */
    fun say(text: String, lang: Lang, id: String, book: Pair<File, String>? = null) {
        if (speaking) { stop(); return }
        val p = packs
        if (p == null && book == null) return
        speaking = true
        job = scope.launch {
            val own = p?.let { runCatching { it.clip(lang.code, id, text) }.getOrNull() }
            val clip = own ?: book?.first
            val label = if (own != null) p?.installed(lang.code)?.let { i -> de.strix.marxversion.data.VoicePacks.voiceName(i.label, i.persona) }
                else book?.second
            withContext(Dispatchers.Main) {
                if (!isActive) return@withContext
                if (clip != null && runCatching { play(clip) }.isSuccess) { aiId = id; aiLabel = label } else speaking = false
            }
        }
    }

    private fun play(f: File) {
        player?.release(); player = null
        val mp = MediaPlayer()
        try {
            mp.setDataSource(f.path)
            mp.setOnCompletionListener { speaking = false; aiLabel = null; it.release(); if (player === it) player = null }
            mp.setOnErrorListener { m, _, _ -> speaking = false; aiLabel = null; m.release(); if (player === m) player = null; true }
            mp.prepare(); mp.start()
        } catch (e: Exception) { mp.release(); throw e }   // caller goes quiet · no leaked player
        player = mp
    }

    /** hold th popup = pause (stories-style) */
    fun pause() { player?.takeIf { it.isPlaying }?.pause() ?: run { if (speaking && player == null) stop() } }
    fun resume() { player?.takeIf { !it.isPlaying && speaking }?.start() }

    fun stop() {
        job?.cancel(); job = null
        player?.run { runCatching { stop() }; release() }; player = null
        speaking = false; aiLabel = null
    }

    fun close() { stop(); scope.cancel() }
}

/** 1 Speaker per screen, freed when th screen leaves (DisposableEffect = cleanup hook) */
@Composable
fun rememberSpeaker(): Speaker {
    val ctx = LocalContext.current
    val s = remember { Speaker(ctx) }
    DisposableEffect(Unit) { onDispose { s.close() } }
    return s
}
