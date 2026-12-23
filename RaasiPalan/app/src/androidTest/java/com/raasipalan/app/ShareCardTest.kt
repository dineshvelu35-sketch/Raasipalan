package com.raasipalan.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Targeted emulator test for "share as text" / "share as image" with lengthy Tamil content
 * (phase-2 checklist item). Runs on-device because ShareCard.render() draws with real
 * android.graphics.Canvas/StaticLayout, which has no JVM-only stand-in here.
 *
 * Uses real Tamil prediction lines from Gochara.daily() (today, Chennai) rather than invented
 * text, each category's lines repeated several-fold to force long, multi-line wrapped bodies --
 * a genuine worst-case stress of the dynamic-height block layout, not just its normal length.
 */
@RunWith(AndroidJUnit4::class)
class ShareCardTest {

    private val ctx get() = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext

    private fun longReading(): Gochara.Reading {
        val today = Gochara.clamp(LocalDate.now())
        val base = Gochara.daily(today, 5.5).first()
        // Quintuple every category's lines so each section's body text is long enough to wrap
        // across several lines -- the case the dynamic sizing exists to handle correctly.
        val stretched = base.lines.map { category -> List(5) { category }.flatten() }
        return Gochara.Reading(
            raasi = base.raasi, stars = base.stars, lines = stretched, alerts = base.alerts,
            keyPlanet = base.keyPlanet, keyHouse = base.keyHouse, luckyPlanet = base.luckyPlanet, score = base.score
        )
    }

    @Test
    fun shareText_includesEveryLongSectionInFull_noTruncation() {
        val lang = 1 // Tamil
        val reading = longReading()
        val text = buildShareText(lang, reading, "சோதனை தேதி")
        // Every category's every (repeated) line must appear -- nothing silently dropped/truncated.
        val sections = buildShareSections(lang, reading)
        for ((label, lines) in sections) {
            assertTrue("missing section label '$label' in shared text", text.contains(label))
            for (line in lines.distinct()) {
                assertTrue("a '$label' line was truncated/dropped from shared text", text.contains(line))
            }
        }
    }

    @Test
    fun shareBitmap_growsWithContent_andNeverClipsOrShrinks() {
        val lang = 1
        val short = Gochara.daily(Gochara.clamp(LocalDate.now()), 5.5).first()
        val long = longReading()

        val shortBmp = buildShareBitmap(ctx, lang, short, "இன்று")
        val longBmp = buildShareBitmap(ctx, lang, long, "இன்று")

        // Fixed card width regardless of content length.
        assertEquals(1080, shortBmp.width)
        assertEquals(1080, longBmp.width)

        // The whole point of the dynamic-height block renderer: five times the text must
        // produce a visibly taller card, never a fixed/clipped canvas that would crop content.
        assertTrue(
            "long-content card (${longBmp.height}px) should be taller than the short one (${shortBmp.height}px)",
            longBmp.height > shortBmp.height
        )
        // Sanity bound so a layout bug (e.g. StaticLayout mis-measuring Tamil ligatures and
        // looping) would fail the test instead of silently producing a huge/garbage bitmap.
        assertTrue("share card unexpectedly huge: ${longBmp.height}px", longBmp.height < 20_000)
    }

    @Test
    fun shareBitmap_allFourLanguages_renderWithoutError() {
        val reading = longReading()
        for (lang in 0..3) {
            val bmp = buildShareBitmap(ctx, lang, reading, "Test")
            assertTrue(bmp.height > 0)
        }
    }

    @Test
    fun newLogo_isBundledAndDecodes() {
        val logo = ShareCard.logo(ctx)
        assertEquals(512, logo.width)
        assertEquals(512, logo.height)
        // Centre of the artwork is the pale sun disc; a corner is transparent (round crop).
        assertTrue(android.graphics.Color.alpha(logo.getPixel(0, 0)) < 20)
        assertTrue(android.graphics.Color.alpha(logo.getPixel(256, 256)) > 240)
        // Launcher icon resolves to the new adaptive icon.
        assertTrue(ctx.packageManager.getApplicationInfo(ctx.packageName, 0).icon != 0)
    }
}
