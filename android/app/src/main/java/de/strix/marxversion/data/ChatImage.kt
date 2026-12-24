// 🧹 #693 lint "use androidx.exifinterface": we read 1 tag (orientation) fr a JPEG stream, minSdk 26 = platform class is fine
//   th androidx one = a new dep i th APK + lockfile 4 nothing
@file:android.annotation.SuppressLint("ExifInterface")
package de.strix.marxversion.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix as Rot
import android.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * 🖼️ #618 a photo 4 th Kreis chat: rotate upright ➡ ≤ [SIDE] px ➡ JPEG re-encode
 *  🔒 re-encode = a NEW file: no EXIF (GPS · camera · time) survives · th original nvr leaves th fon
 *  caps: source ≤ [MAX_IN] · sent ≤ [MAX_OUT] (quality steps down til it fits)
 */
object ChatImage {
    const val MAX_IN = 25_000_000L
    const val SIDE = 1600
    const val MAX_OUT = 1_000_000
    data class Out(val jpeg: ByteArray, val w: Int, val h: Int)

    /** `open` is called 3× (size probe · EXIF · pixels) · null = not an image / too big */
    fun shrink(open: () -> InputStream?, len: Long): Out? = runCatching {
        if (len > MAX_IN) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        var sample = 1
        while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= SIDE) sample *= 2
        val turn = open()?.use { s -> runCatching { when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90; ExifInterface.ORIENTATION_ROTATE_180 -> 180; ExifInterface.ORIENTATION_ROTATE_270 -> 270; else -> 0 }
        }.getOrDefault(0) } ?: 0
        val raw = open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val scale = minOf(1f, SIDE.toFloat() / maxOf(raw.width, raw.height))
        val m = Rot().apply { postScale(scale, scale); if (turn != 0) postRotate(turn.toFloat()) }
        val bmp = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
        var q = 85
        var bytes: ByteArray
        do { bytes = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.JPEG, q, it) }.toByteArray(); q -= 10 }
        while (bytes.size > MAX_OUT && q >= 35)
        if (bytes.size > MAX_OUT) null else Out(bytes, bmp.width, bmp.height)
    }.getOrNull()
}
