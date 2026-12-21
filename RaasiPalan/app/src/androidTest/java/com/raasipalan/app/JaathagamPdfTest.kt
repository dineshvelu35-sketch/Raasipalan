package com.raasipalan.app

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * "Share as PDF": builds the jaathagam PDF for a real birth chart in every UI language, then
 * re-opens it with Android's own PdfRenderer to prove it's a valid document whose pages all draw.
 */
@RunWith(AndroidJUnit4::class)
class JaathagamPdfTest {

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val birth = Store.Birth(
        LocalDate.of(1990, 5, 15), 10, 30, "Chennai, Tamil Nadu", "13.0827", "80.2707", "5.5",
        abroad = false, state = "Tamil Nadu", district = "Chennai",
        // Deliberately long Tamil town text: must wrap, never overflow or crash.
        town = "திருவல்லிக்கேணி பார்த்தசாரதி கோயில் தெரு அருகில் உள்ள பழைய வீடு"
    )
    private val chart = Astro.compute(birth.dob, birth.hh + birth.mm / 60.0, 5.5, 13.0827, 80.2707)

    private fun inkPixels(bmp: Bitmap): Int {
        var n = 0
        val px = IntArray(bmp.width)
        for (y in 0 until bmp.height step 4) {
            bmp.getPixels(px, 0, bmp.width, 0, y, bmp.width, 1)
            for (x in px.indices step 4) if (Color.red(px[x]) < 160) n++
        }
        return n
    }

    @Test
    fun pdf_isValidA4_andEveryPageRenders_inAllLanguages() {
        for (lang in 0..3) {
            val file = JaathagamPdf.write(ctx, chart, birth, lang, today = LocalDate.of(2026, 12, 21))
            assertTrue("PDF file should exist", file.exists())
            assertEquals("Jaathagam_1990-05-15.pdf", file.name)
            assertTrue("PDF should not be tiny (${file.length()} bytes)", file.length() > 2_000)
            assertEquals("%PDF", file.inputStream().use { String(it.readNBytesCompat(4)) })

            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { r ->
                    assertTrue("expected at least 2 pages, got ${r.pageCount}", r.pageCount >= 2)
                    assertTrue("too many pages: ${r.pageCount}", r.pageCount <= 4)
                    for (i in 0 until r.pageCount) {
                        r.openPage(i).use { page ->
                            assertEquals(595, page.width); assertEquals(842, page.height)
                            val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            assertTrue("page ${i + 1} (lang $lang) is blank", inkPixels(bmp) > 200)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun pdf_goesToSharedCache_exposedByFileProvider() {
        val file = JaathagamPdf.write(ctx, chart, birth, 1)
        assertEquals(File(ctx.cacheDir, "shared").canonicalPath, file.parentFile!!.canonicalPath)
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        assertTrue(uri.toString().startsWith("content://"))
    }

    private fun java.io.InputStream.readNBytesCompat(n: Int): ByteArray {
        val b = ByteArray(n); var off = 0
        while (off < n) { val r = read(b, off, n - off); if (r < 0) break; off += r }
        return b
    }
}
