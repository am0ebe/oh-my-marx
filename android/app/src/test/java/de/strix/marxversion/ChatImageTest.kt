package de.strix.marxversion

import android.graphics.Bitmap
import android.graphics.Color
import de.strix.marxversion.data.ChatImage
import de.strix.marxversion.data.Matrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/** 🖼️ #618 Kreis photos: ≤ 1600 px · ≤ 1 MB · re-encoded (no EXIF left) · caps · m.image content + mxc guard */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class)
class ChatImageTest {
    /** a "camera" JPEG w an EXIF block spliced in after SOI (GPS-ish txt marker) */
    private fun photo(w: Int, h: Int): ByteArray {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            for (y in 0 until h step 7) for (x in 0 until w step 7) setPixel(x, y, Color.rgb(x % 256, y % 256, (x * y) % 256)) }
        val jpg = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 95, it) }.toByteArray()
        val payload = "Exif\u0000\u0000GPS 52.52N 13.40E secret".toByteArray()
        val app1 = byteArrayOf(0xFF.toByte(), 0xE1.toByte(), ((payload.size + 2) shr 8).toByte(), ((payload.size + 2) and 0xFF).toByte()) + payload
        return jpg.copyOfRange(0, 2) + app1 + jpg.copyOfRange(2, jpg.size)
    }
    private fun has(hay: ByteArray, needle: String) = String(hay, Charsets.ISO_8859_1).contains(needle)

    @Test fun bigPhoto_shrunk_andExifGone() {
        val src = photo(3200, 2400)
        assertTrue("fixture carries th marker", has(src, "GPS 52.52N"))
        val out = ChatImage.shrink({ src.inputStream() }, src.size.toLong())!!
        assertEquals(1600 to 1200, out.w to out.h)
        assertTrue(out.jpeg.size <= ChatImage.MAX_OUT)
        assertEquals(0xFF.toByte(), out.jpeg[0]); assertEquals(0xD8.toByte(), out.jpeg[1])
        assertFalse("EXIF / GPS nvr leaves th fon", has(out.jpeg, "GPS 52.52N") || has(out.jpeg, "Exif"))
    }

    @Test fun smallStaysSize_tooBigOrJunkRefused() {
        val small = photo(800, 600)
        assertEquals(800 to 600, ChatImage.shrink({ small.inputStream() }, small.size.toLong())!!.let { it.w to it.h })
        assertNull("source cap", ChatImage.shrink({ small.inputStream() }, ChatImage.MAX_IN + 1))
        assertNull("not an image", ChatImage.shrink({ "hello".byteInputStream() }, 5))
    }

    @Test fun imageEventContent_andMxcGuard() {
        val c = Matrix.imageContent("mxc://scagent.de/AbC_1-2", 1600, 1200, 123, "Rosa")
        assertEquals("m.image", c.getString("msgtype"))
        assertEquals("mxc://scagent.de/AbC_1-2", c.getString("url"))
        assertEquals(1600, c.getJSONObject("info").getInt("w"))
        assertTrue(Matrix.MXC.matches("mxc://scagent.de/AbC_1-2"))
        assertFalse("no path tricks", Matrix.MXC.matches("mxc://scagent.de/../etc"))
        assertFalse(Matrix.MXC.matches("https://evil.example/x"))
    }

    /** review_1225: th server part goes into th download URL + th cache file name as is ➡ it must be a host name */
    @Test fun mxcServerIsAHostName_notAPath() {
        for (bad in listOf("mxc://../x", "mxc://./x", "mxc://.scagent.de/x", "mxc://scagent..de/x", "mxc://scagent.de./x",
            "mxc://-a/x", "mxc:///x", "mxc://a b/x", "mxc://scagent.de/x/y", "mxc://scagent.de/"))
            assertFalse(bad, Matrix.MXC.matches(bad))
        for (ok in listOf("mxc://scagent.de/AbC_1-2", "mxc://matrix.org:8448/abc", "mxc://a/x", "mxc://sub.host-1.example/x", "mxc://9.example/x"))
            assertTrue(ok, Matrix.MXC.matches(ok))
        // 2 dif mxc nvr land i th same cache file (was: `a:1` + `x` = `a` + `1_x`)
        assertEquals("a+1_x", Matrix.mediaName("a:1", "x"))
        assertEquals("a_1_x", Matrix.mediaName("a", "1_x"))
    }
}
