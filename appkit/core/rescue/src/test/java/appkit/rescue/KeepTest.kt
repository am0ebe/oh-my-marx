package appkit.rescue

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** 💾 "saved" is said right b4 an uninstall ➡ it may only be said wh th file is really there, whole */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class KeepTest {
    /** Android's Downloads: 1 file · `cut` = th phone ran full halfway */
    class Downloads : ContentProvider() {
        override fun onCreate() = true
        override fun insert(uri: Uri, values: ContentValues?): Uri? { row = ContentValues(values); return if (no) null else ContentUris.withAppendedId(uri, 1) }
        override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<out String>?): Int { row!!.putAll(values); return 1 }
        override fun delete(uri: Uri, s: String?, a: Array<out String>?): Int { row = null; return 1 }
        override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
        override fun getType(uri: Uri): String? = null
        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            if (cut && "w" !in mode) file.writeBytes(file.readBytes().let { it.copyOf(it.size / 2) })
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
        }
        companion object { var row: ContentValues? = null; var no = false; var cut = false; lateinit var file: File }
    }

    private val ctx: Context get() = RuntimeEnvironment.getApplication()
    private val data = "my notes ☭".toByteArray()

    @Before fun media() {
        Downloads.row = null; Downloads.no = false; Downloads.cut = false; Downloads.file = File.createTempFile("downloads", null, ctx.cacheDir)
        Robolectric.buildContentProvider(Downloads::class.java).create(MediaStore.AUTHORITY)
    }

    @Test fun savedMeansTheWholeFileIsThere() {
        assertNotNull(saveToDownloads(ctx, "a.json", "application/json", data))
        assertArrayEquals(data, Downloads.file.readBytes())
        assertEquals("a.json", Downloads.row!!.getAsString(MediaStore.Downloads.DISPLAY_NAME))
        assertEquals("shown 2 th usr", 0, Downloads.row!!.getAsInteger(MediaStore.Downloads.IS_PENDING))
    }

    @Test fun aHalfFileIsNotSaved() {
        Downloads.cut = true
        assertNull(saveToDownloads(ctx, "a.json", "application/json", data))
        assertNull("th half file is gone", Downloads.row)
    }

    @Test fun noPlaceIsNotSaved() { Downloads.no = true; assertNull(saveToDownloads(ctx, "a.json", "application/json", data)) }

    @Test @Config(sdk = [28]) fun olderAndroidAsksThePicker() = assertNull(saveToDownloads(ctx, "a.json", "application/json", data))

    @Test fun aHugePickIsRefused() {
        val uri = saveToDownloads(ctx, "a.json", "application/json", data)!!
        assertNull(readCapped(ctx, uri, 5)); assertArrayEquals(data, readCapped(ctx, uri, 500)); assertNull(readCapped(ctx, Uri.parse("content://nobody/1"), 500))
    }
}
