package appkit.rescue

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.IOException

/**
 * 💾 "Save my data" i 1 tap: a file i th phone's Downloads folder (adr D-015) · it outlives an uninstall, th app's own folders don't
 *  Android 10+: no permission, no picker · older ➡ null = th app shows Android's "save as" (ACTION_CREATE_DOCUMENT) instead
 *  bringing it back = ACTION_OPEN_DOCUMENT + [readCapped]: aftr a re-install th app may not read its old file wo th usr picking it
 */
fun saveToDownloads(ctx: Context, name: String, mime: String, bytes: ByteArray): Uri? {
    if (Build.VERSION.SDK_INT < 29) return null
    val cr = ctx.contentResolver
    val row = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, name)
        put(MediaStore.Downloads.MIME_TYPE, mime)
        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        put(MediaStore.Downloads.IS_PENDING, 1)          // nobody sees a half-written file
    }
    val uri = runCatching { cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, row) }.getOrNull() ?: return null
    return try {
        (cr.openOutputStream(uri) ?: throw IOException("no stream")).use { it.write(bytes) }
        cr.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        // "saved" is said right b4 an uninstall ➡ only aftr reading it back
        if (readCapped(ctx, uri, bytes.size)?.contentEquals(bytes) != true) throw IOException("not th same bytes")
        uri
    } catch (e: Exception) {
        android.util.Log.w("rescue", "save failed: $e")
        runCatching { cr.delete(uri, null, null) }
        null
    }
}

/** a picked file ➡ bytes · bigger than `max` o unreadable ➡ null (a wrong pick = a film mustn't fill th memory) */
fun readCapped(ctx: Context, uri: Uri, max: Int): ByteArray? = runCatching {
    ctx.contentResolver.openInputStream(uri)?.use { s ->
        val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(1 shl 16)
        while (true) { val n = s.read(buf); if (n < 0) break; if (out.size() + n > max) return null; out.write(buf, 0, n) }
        out.toByteArray()
    }
}.getOrNull()
