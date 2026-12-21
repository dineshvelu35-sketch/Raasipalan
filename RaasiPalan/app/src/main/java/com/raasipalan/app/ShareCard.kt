package com.raasipalan.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Builds the "share as image" card and the "share as text" message for a single raasi's reading,
 * and hands either off to the system share sheet. The image is a plain android.graphics Bitmap
 * (not a captured Compose frame) so its height can be measured block-by-block first and the
 * canvas sized to exactly fit the content -- no clipped text, no fixed-height overlap, and the
 * footer always gets its own reserved, un-clipped strip at the bottom.
 */
object ShareCard {

    private const val WIDTH = 1080
    private const val PAD = 56f
    private const val GAP = 30f

    private val MAROON = Color.parseColor("#7A1F2B")
    private val GOLD = Color.parseColor("#C9962C")
    private val INK = Color.parseColor("#2A1810")
    private val MUTED = Color.parseColor("#6B5B52")
    private val PAPER = Color.parseColor("#FFFBF2")
    private val CARD = Color.parseColor("#FFF6E6")

    private class Block(val height: Float, val draw: (Canvas, Float) -> Unit)

    private fun textLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.08f)
            .setIncludePad(false)
            .build()

    /** Draws the same 12-spoke chakra mark used for the launcher icon, at an arbitrary size. */
    fun drawMark(c: Canvas, cx: Float, cy: Float, r: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MAROON; style = Paint.Style.FILL }
        c.drawCircle(cx, cy, r, fill)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; style = Paint.Style.STROKE; strokeWidth = r * 0.035f }
        c.drawCircle(cx, cy, r * 0.84f, ring)
        val spoke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD; style = Paint.Style.STROKE; strokeWidth = r * 0.075f; strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 12) {
            val a = Math.toRadians((i * 30 - 90).toDouble())
            val x1 = cx + (r * 0.34f) * Math.cos(a).toFloat(); val y1 = cy + (r * 0.34f) * Math.sin(a).toFloat()
            val x2 = cx + (r * 0.78f) * Math.cos(a).toFloat(); val y2 = cy + (r * 0.78f) * Math.sin(a).toFloat()
            c.drawLine(x1, y1, x2, y2, spoke)
        }
        val bindu = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; style = Paint.Style.FILL }
        c.drawCircle(cx, cy, r * 0.14f, bindu)
    }

    /**
     * Renders the card for one raasi's reading. [sections] is (label, bodyLines) for
     * General/Career/Finance/Love/Health, already localised.
     */
    fun render(
        raasiLabel: String, glyph: String, dateLabel: String, stars: String,
        alerts: List<String>, sections: List<Pair<String, List<String>>>,
        luckyNumLabel: String, luckyNum: String, luckyColLabel: String, luckyCol: String,
        footer: String
    ): Bitmap {
        val innerW = (WIDTH - 2 * PAD).toInt()
        val blocks = ArrayList<Block>()

        // Header: mark + app name + date
        val headerH = 96f
        blocks.add(Block(headerH) { c, y ->
            drawMark(c, PAD + 44f, y + headerH / 2f, 44f)
            val name = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = MAROON; textSize = 40f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
            c.drawText("Raasi Palan", PAD + 104f, y + headerH / 2f - 6f, name)
            val date = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 26f }
            c.drawText(dateLabel, PAD + 104f, y + headerH / 2f + 34f, date)
        })

        // Raasi title row: glyph + name + stars
        val titleH = 110f
        blocks.add(Block(titleH) { c, y ->
            val gp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 84f }
            c.drawText(glyph, PAD, y + 78f, gp)
            val np = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 54f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
            c.drawText(raasiLabel, PAD + 96f, y + 58f, np)
            val sp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; textSize = 34f }
            c.drawText(stars, PAD + 96f, y + 98f, sp)
        })

        // Alerts (optional)
        if (alerts.isNotEmpty()) {
            val ap = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8A2E12"); textSize = 28f }
            val text = alerts.joinToString("   •   ")
            val layout = textLayout(text, ap, innerW)
            val h = layout.height.toFloat() + 24f
            blocks.add(Block(h) { c, y ->
                val r = RectF(PAD - 16f, y, WIDTH - PAD + 16f, y + h - 8f)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBEBD9") }
                c.drawRoundRect(r, 16f, 16f, bg)
                c.save(); c.translate(PAD, y + 12f); layout.draw(c); c.restore()
            })
        }

        // Each prediction section: bold label + wrapped lines
        for ((label, lines) in sections) {
            val head = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = MAROON; textSize = 32f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 29f }
            val bodyText = lines.joinToString("  ")
            val layout = textLayout(bodyText, body, innerW - 32)
            val cardH = 56f + layout.height + 28f
            blocks.add(Block(cardH) { c, y ->
                val r = RectF(PAD, y, WIDTH - PAD, y + cardH - GAP + 10f)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CARD }
                c.drawRoundRect(r, 20f, 20f, bg)
                c.drawText(label, PAD + 20f, y + 40f, head)
                c.save(); c.translate(PAD + 20f, y + 56f); layout.draw(c); c.restore()
            })
        }

        // Lucky number / colour row
        val luckyH = 100f
        blocks.add(Block(luckyH) { c, y ->
            val r = RectF(PAD, y, WIDTH - PAD, y + luckyH - GAP + 10f)
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CARD }
            c.drawRoundRect(r, 20f, 20f, bg)
            val labelP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 24f }
            val valP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 34f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            c.drawText(luckyNumLabel, PAD + 24f, y + 36f, labelP)
            c.drawText(luckyNum, PAD + 24f, y + 72f, valP)
            val colX = WIDTH / 2f + 20f
            c.drawText(luckyColLabel, colX, y + 36f, labelP)
            c.drawText(luckyCol, colX, y + 72f, valP)
        })

        // Footer -- always gets its own reserved strip so it can never collide with the content above
        val footP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 24f; textAlign = Paint.Align.CENTER }
        val footerH = 70f
        blocks.add(Block(footerH) { c, y ->
            c.drawText(footer, WIDTH / 2f, y + footerH / 2f + 8f, footP)
        })

        val totalH = (PAD * 2 + blocks.sumOf { it.height.toDouble() }).toInt()
        val bmp = Bitmap.createBitmap(WIDTH, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(PAPER)
        var cursor = PAD
        for (b in blocks) { b.draw(canvas, cursor); cursor += b.height }
        return bmp
    }

    fun shareImage(ctx: Context, bmp: Bitmap, chooserTitle: String) {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "raasi_palan_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, chooserTitle).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }

    fun shareText(ctx: Context, text: String, chooserTitle: String) {
        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
        ctx.startActivity(Intent.createChooser(send, chooserTitle).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}
