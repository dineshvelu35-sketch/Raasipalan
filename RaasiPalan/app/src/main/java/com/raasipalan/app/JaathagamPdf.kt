package com.raasipalan.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * "Share as PDF" for a calculated jaathagam: an A4, print-friendly document built with Android's
 * own PdfDocument (no library, no network). Long Tamil/Telugu/Hindi text wraps through
 * StaticLayout, and every block checks the space left on the page first, so nothing is ever cut
 * at a page edge -- it moves whole to the next page instead.
 */
object JaathagamPdf {

    // A4 in PostScript points.
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val M = 42f
    private const val W = PAGE_W - 2 * M
    private const val FOOTER_TOP = PAGE_H - 34f

    private val MAROON = Color.parseColor("#7A1F2B")
    private val GOLD = Color.parseColor("#8F6607")
    private val INK = Color.parseColor("#2A1810")
    private val MUTED = Color.parseColor("#6B5B4A")
    private val TINT = Color.parseColor("#F6EBD7")
    private val LINE = Color.parseColor("#B8A68C")

    private val SERIF_BOLD = Typeface.create(Typeface.SERIF, Typeface.BOLD)

    private fun paint(size: Float, color: Int = INK, bold: Boolean = false, serif: Boolean = false) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size; this.color = color
            typeface = when {
                serif -> SERIF_BOLD
                bold -> Typeface.DEFAULT_BOLD
                else -> Typeface.DEFAULT
            }
        }

    private fun layout(text: String, p: TextPaint, width: Float, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL) =
        StaticLayout.Builder.obtain(text, 0, text.length, p, width.toInt().coerceAtLeast(1))
            .setAlignment(align).setLineSpacing(1f, 1.08f).setIncludePad(false).build()

    /** Page cursor: starts pages on demand and stamps the footer on each one as it closes. */
    private class Pager(val doc: PdfDocument, val appName: String) {
        var page: PdfDocument.Page? = null
        lateinit var c: Canvas
        var y = 0f
        var n = 0

        fun newPage() {
            close()
            n++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, n).create())
            c = page!!.canvas
            c.drawColor(Color.WHITE)
            y = M
        }

        fun need(h: Float) { if (page == null || y + h > FOOTER_TOP - 10f) newPage() }

        fun close() {
            val p = page ?: return
            val fp = paint(8.5f, MUTED)
            c.drawLine(M, FOOTER_TOP, PAGE_W - M, FOOTER_TOP, Paint().apply { color = LINE; strokeWidth = 0.6f })
            c.drawText(appName, M, FOOTER_TOP + 14f, fp)
            val num = n.toString()
            c.drawText(num, PAGE_W - M - fp.measureText(num), FOOTER_TOP + 14f, fp)
            doc.finishPage(p)
            page = null
        }
    }

    private fun Pager.text(s: String, p: TextPaint, x: Float = M, width: Float = W, gapAfter: Float = 4f) {
        val l = layout(s, p, width)
        need(l.height.toFloat())
        c.save(); c.translate(x, y); l.draw(c); c.restore()
        y += l.height + gapAfter
    }

    private fun Pager.heading(s: String) {
        val p = paint(14f, MAROON, serif = true)
        val l = layout(s, p, W)
        need(l.height + 40f) // keep a heading together with at least the start of its content
        y += 10f
        c.save(); c.translate(M, y); l.draw(c); c.restore()
        y += l.height + 4f
        c.drawLine(M, y, M + 60f, y, Paint().apply { color = GOLD; strokeWidth = 1.4f })
        y += 8f
    }

    /** A wrapped table row that advances the cursor. Columns are fractions of W; the tallest cell sets the height. */
    private fun Pager.row(cells: List<String>, cols: FloatArray, p: TextPaint, fill: Int? = null, firstPaint: TextPaint? = null) {
        val pad = 5f
        val layouts = cells.mapIndexed { i, s ->
            layout(s, if (i == 0 && firstPaint != null) firstPaint else p, cols[i] * W - 2 * pad)
        }
        val h = layouts.maxOf { it.height } + 2 * pad
        need(h)
        if (fill != null) c.drawRect(M, y, M + W, y + h, Paint().apply { color = fill })
        var x = M
        layouts.forEachIndexed { i, l ->
            c.save(); c.translate(x + pad, y + pad); l.draw(c); c.restore()
            x += cols[i] * W
        }
        c.drawLine(M, y + h, M + W, y + h, Paint().apply { color = LINE; strokeWidth = 0.4f })
        y += h
    }

    fun fileName(b: Store.Birth) = "Jaathagam_${b.dob}.pdf"

    /** Writes the PDF into the share cache (cacheDir/shared, already exposed by the FileProvider). */
    fun write(ctx: Context, j: Astro.Jaatha, b: Store.Birth, lang: Int, today: LocalDate = LocalDate.now()): File {
        val doc = PdfDocument()
        try {
            val pg = Pager(doc, L.t("app", lang))
            pg.newPage()
            header(pg, lang, ShareCard.logo(ctx))
            birthDetails(pg, b, lang)
            summary(pg, j, lang)
            chart(pg, j, b, lang)
            planets(pg, j, lang)
            dasha(pg, j, lang, today)
            pg.y += 10f
            pg.text(L.t("note", lang), paint(8.5f, MUTED))
            pg.close()

            val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
            val file = File(dir, fileName(b))
            FileOutputStream(file).use { doc.writeTo(it) }
            return file
        } finally {
            doc.close()
        }
    }

    fun share(ctx: Context, file: File, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension.replace('_', ' '))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, chooserTitle).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }

    // ---- sections ---------------------------------------------------------------------------

    private fun header(pg: Pager, lang: Int, logo: Bitmap) {
        val r = 20f
        // ~4x the printed size is plenty sharp and keeps the embedded image (and the PDF) small.
        val small = Bitmap.createScaledBitmap(logo, 160, 160, true)
        ShareCard.drawLogo(pg.c, small, M + r, pg.y + r, r)
        val name = paint(22f, MAROON, serif = true)
        val sub = paint(12f, GOLD, bold = true)
        pg.c.drawText(L.t("app", lang), M + 2 * r + 12f, pg.y + 19f, name)
        pg.c.drawText(L.t("jaathagam", lang), M + 2 * r + 12f, pg.y + 37f, sub)
        pg.y += 2 * r + 12f
        pg.c.drawLine(M, pg.y, M + W, pg.y, Paint().apply { color = GOLD; strokeWidth = 1.2f })
        pg.y += 6f
    }

    private fun birthDetails(pg: Pager, b: Store.Birth, lang: Int) {
        pg.heading(L.t("birthDetails", lang))
        val place = b.city + if (!b.abroad && b.town.isNotBlank()) " (${b.town})" else ""
        val rows = listOf(
            L.t("dob", lang) to b.dob.format(DateTimeFormatter.ofPattern("d MMMM yyyy", L.LOCALES[lang])),
            L.t("tob", lang) to "%02d:%02d".format(b.hh, b.mm),
            L.t("city", lang) to place,
            L.t("lat", lang) + " / " + L.t("lon", lang) to "${b.lat} / ${b.lon}",
            L.t("tz", lang) to "UTC" + (if ((b.tz.toDoubleOrNull() ?: 0.0) >= 0) "+" else "") + b.tz
        )
        val k = paint(10.5f, MUTED); val v = paint(10.5f, INK, bold = true)
        rows.forEach { (label, value) -> pg.row(listOf(label, value), floatArrayOf(0.34f, 0.66f), v, firstPaint = k) }
    }

    private fun summary(pg: Pager, j: Astro.Jaatha, lang: Int) {
        val moonR = Astro.sign(j.pl[Astro.MOON]); val ascR = Astro.sign(j.asc)
        val lines = listOf(
            L.t("raasi", lang) + ": " + L.GLYPH[moonR] + " " + L.RAASI[lang][moonR],
            L.t("nak", lang) + ": " + L.NAK[lang][j.nak] + " (" + L.t("pada", lang) + " " + j.pada + ")",
            L.t("lagnam", lang) + ": " + L.GLYPH[ascR] + " " + L.RAASI[lang][ascR] + "  " + deg(j.asc)
        )
        val p = paint(12f, INK, bold = true)
        val ls = lines.map { layout(it, p, W - 24f) }
        val h = ls.sumOf { it.height + 4 }.toFloat() + 20f
        pg.y += 12f
        pg.need(h)
        pg.c.drawRoundRect(RectF(M, pg.y, M + W, pg.y + h), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TINT })
        pg.c.drawRect(M, pg.y + 8f, M + 3f, pg.y + h - 8f, Paint().apply { color = MAROON })
        var yy = pg.y + 10f
        ls.forEach { l -> pg.c.save(); pg.c.translate(M + 14f, yy); l.draw(pg.c); pg.c.restore(); yy += l.height + 4 }
        pg.y += h
    }

    private fun chart(pg: Pager, j: Astro.Jaatha, b: Store.Birth, lang: Int) {
        val size = 330f
        pg.heading(L.t("chart", lang))
        pg.need(size + 10f)
        val left = M + (W - size) / 2; val top = pg.y; val s = size / 4
        val grid = arrayOf(intArrayOf(11, 0, 1, 2), intArrayOf(10, -1, -1, 3), intArrayOf(9, -1, -1, 4), intArrayOf(8, 7, 6, 5))
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val glyph = paint(8f, GOLD)
        val item = paint(10f, INK, bold = true)
        val lagnaFill = Paint().apply { color = TINT }
        for (row in 0..3) for (col in 0..3) {
            val rs = grid[row][col]
            if (rs < 0) continue
            val x = left + col * s; val y = top + row * s
            val isLagna = Astro.sign(j.asc) == rs
            if (isLagna) pg.c.drawRect(x, y, x + s, y + s, lagnaFill)
            pg.c.drawRect(x, y, x + s, y + s, border)
            pg.c.drawText(L.GLYPH[rs], x + 4f, y + 11f, glyph)
            val items = (0..8).filter { Astro.sign(j.pl[it]) == rs }
                .map { L.ABBR[lang][it] + if (j.retro[it] && it != Astro.RAHU && it != Astro.KETU) "ᴿ" else "" }
                .toMutableList()
            if (isLagna) items.add(0, L.LAGNA_ABBR[lang])
            if (items.isNotEmpty()) {
                val l = layout(items.joinToString(" "), item, s - 8f, Layout.Alignment.ALIGN_CENTER)
                pg.c.save(); pg.c.translate(x + 4f, y + (s - l.height) / 2 + 3f); l.draw(pg.c); pg.c.restore()
            }
        }
        // Centre panel: title and date of birth, like a printed horoscope sheet.
        pg.c.drawRect(left + s, top + s, left + 3 * s, top + 3 * s, border)
        val t = layout(L.t("chart", lang) + "\n" + b.dob.format(DateTimeFormatter.ofPattern("d MMM yyyy", L.LOCALES[lang])),
            paint(11f, MAROON, serif = true), 2 * s - 16f, Layout.Alignment.ALIGN_CENTER)
        pg.c.save(); pg.c.translate(left + s + 8f, top + 2 * s - t.height / 2f); t.draw(pg.c); pg.c.restore()
        pg.y = top + size + 6f
        pg.text(L.f("retroNote", lang, L.RETRO[lang]), paint(8.5f, MUTED))
    }

    private fun planets(pg: Pager, j: Astro.Jaatha, lang: Int) {
        pg.heading(L.t("planets", lang))
        val cols = floatArrayOf(0.30f, 0.36f, 0.34f)
        pg.row(listOf(L.t("planet", lang), L.t("raasi", lang), L.t("nak", lang)), cols, paint(10f, MAROON, bold = true), TINT)
        val p = paint(10f, INK)
        for (i in 0..8) {
            val r = Astro.sign(j.pl[i]); val n = Astro.nakshatra(j.pl[i])
            val retro = if (j.retro[i] && i != Astro.RAHU && i != Astro.KETU) " " + L.RETRO[lang] else ""
            pg.row(listOf(L.PLANET[lang][i] + retro, L.RAASI[lang][r] + "  " + deg(j.pl[i]), L.NAK[lang][n]), cols, p)
        }
    }

    private fun dasha(pg: Pager, j: Astro.Jaatha, lang: Int, today: LocalDate) {
        val df = DateTimeFormatter.ofPattern("MMM yyyy", L.LOCALES[lang])
        val cols = floatArrayOf(0.45f, 0.55f)
        val normal = paint(10f, INK); val bold = paint(10f, INK, bold = true)
        pg.heading(L.t("dasha", lang))
        pg.row(listOf(L.t("planet", lang), L.t("period", lang)), cols, paint(10f, MAROON, bold = true), TINT)
        j.dasha.forEach { d ->
            val cur = !today.isBefore(d.start) && today.isBefore(d.end)
            pg.row(listOf((if (cur) "▶ " else "") + L.PLANET[lang][d.lord], d.start.format(df) + " - " + d.end.format(df)),
                cols, if (cur) bold else normal, if (cur) TINT else null)
        }
        j.dasha.firstOrNull { !today.isBefore(it.start) && today.isBefore(it.end) }?.let { d ->
            pg.heading(L.t("bhukti", lang) + " (" + L.PLANET[lang][d.lord] + ")")
            d.bhukti.filter { it.end.isAfter(d.start) }.forEach { bh ->
                val cur = !today.isBefore(bh.start) && today.isBefore(bh.end)
                pg.row(
                    listOf((if (cur) "▶ " else "") + L.PLANET[lang][d.lord] + " - " + L.PLANET[lang][bh.lord],
                        maxOf(bh.start, d.start).format(df) + " - " + bh.end.format(df)),
                    cols, if (cur) bold else normal, if (cur) TINT else null
                )
            }
        }
    }
}
