package com.jimz.jimztune.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.jimz.jimztune.R
import com.jimz.jimztune.util.CardArt.Style

/** Kartu lagu berbentuk lain (tegak, kotak, bulat, kaset, ...). Semuanya memuat watermark kecil AOTO. */
internal object CardShapes {
    fun size(style: Style): Pair<Int, Int> = when (style) {
        Style.TEGAK -> 520 to 860
        Style.POLAROID -> 560 to 700
        Style.KOTAK -> 560 to 560
        Style.PIL -> 760 to 150
        Style.PIRINGAN -> 640 to 760
        Style.KASET -> 800 to 520
        Style.TIKET_TEGAK -> 440 to 860
        Style.STIKER -> 560 to 600
        Style.LIRIK -> 760 to 440
        Style.PIKSEL_TEGAK -> 440 to 760
        else -> 520 to 860 // NEON_TEGAK
    }

    internal fun fill(c: Canvas, r: RectF, rad: Float, color: Int) {
        c.drawRoundRect(r, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    internal fun grad(c: Canvas, r: RectF, rad: Float, a: Int, b: Int, vertical: Boolean = false) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = if (vertical) LinearGradient(r.left, r.top, r.left, r.bottom, a, b, Shader.TileMode.CLAMP) else LinearGradient(r.left, r.top, r.right, r.bottom, a, b, Shader.TileMode.CLAMP)
        c.drawRoundRect(r, rad, rad, p)
    }

    internal fun stroke(c: Canvas, r: RectF, rad: Float, color: Int, w: Float) {
        c.drawRoundRect(r, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = w })
    }

    internal fun center(c: Canvas, s: String, cx: Float, y: Float, size: Float, color: Int, face: Typeface, maxW: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = face; textAlign = Paint.Align.CENTER }
        var t = s
        if (p.measureText(t) > maxW) {
            while (t.length > 1 && p.measureText("$t…") > maxW) t = t.dropLast(1)
            t = t.trimEnd() + "…"
        }
        c.drawText(t, cx, y, p)
    }

    internal fun controls(c: Canvas, cx: Float, cy: Float, s: Float, color: Int, bg: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = bg; c.drawCircle(cx, cy, 52f * s, p)
        CardArt.play(c, cx, cy, 36f * s, color)
        p.color = color
        for (d in listOf(-1, 1)) {
            val x = cx + d * 130f * s
            val path = Path().apply {
                moveTo(x + d * 18f * s, cy - 20f * s); lineTo(x - d * 14f * s, cy); lineTo(x + d * 18f * s, cy + 20f * s); close()
            }
            c.drawPath(path, p)
            c.drawRect(x - d * 20f * s - 3f * s, cy - 20f * s, x - d * 20f * s + 3f * s, cy + 20f * s, p)
        }
    }

    fun render(ctx: Context, style: Style, title: String, artist: String, cover: Bitmap?, accent: Int): Bitmap {
        val (w, h) = size(style)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val norm = Typeface.DEFAULT
        val pixel = try { ResourcesCompat.getFont(ctx, R.font.aoto_pixel) ?: bold } catch (_: Throwable) { bold }
        val hand = try { ResourcesCompat.getFont(ctx, R.font.comic_bold) ?: bold } catch (_: Throwable) { bold }
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val full = RectF(6f, 6f, w - 6f, h - 6f)
        when (style) {
            Style.TEGAK -> {
                grad(c, full, 60f, 0xE6232333.toInt(), 0xE60B0B14.toInt(), true)
                stroke(c, full, 60f, Color.argb(90, 255, 255, 255), 3f)
                CardArt.cover(c, cover, RectF(40f, 40f, w - 40f, w - 40f), 40f, accent)
                CardArt.txt(c, title, 44f, 590f, 44f, Color.WHITE, bold, w - 88f)
                CardArt.txt(c, artist, 44f, 638f, 30f, Color.argb(190, 255, 255, 255), norm, w - 88f)
                CardArt.progress(c, 44f, 676f, w - 88f, 0.4f, Color.argb(70, 255, 255, 255), Color.WHITE, 8f)
                controls(c, w / 2f, 752f, 1f, 0xFF111111.toInt(), Color.WHITE)
                CardArt.wm(c, w / 2f, 830f, false)
            }
            Style.POLAROID -> {
                c.save(); c.rotate(0f)
                fill(c, RectF(20f, 28f, w - 12f, h - 8f), 14f, 0x55000000)
                fill(c, RectF(8f, 8f, w - 20f, h - 20f), 10f, 0xFFFAF7F0.toInt())
                CardArt.cover(c, cover, RectF(36f, 36f, w - 48f, w - 48f), 4f, accent)
                center(c, title, (w - 12f) / 2f, 604f, 38f, 0xFF2B2B2B.toInt(), hand, w - 90f)
                center(c, artist, (w - 12f) / 2f, 644f, 26f, 0xFF777777.toInt(), hand, w - 90f)
                CardArt.wm(c, (w - 12f) / 2f, 676f, true, 0.8f)
                c.restore()
            }
            Style.KOTAK -> {
                CardArt.cover(c, cover, full, 48f, accent)
                p.shader = LinearGradient(0f, h * 0.5f, 0f, h.toFloat(), 0x00000000, 0xDD000000.toInt(), Shader.TileMode.CLAMP)
                c.save(); c.clipPath(Path().apply { addRoundRect(full, 48f, 48f, Path.Direction.CW) })
                c.drawRect(0f, h * 0.5f, w.toFloat(), h.toFloat(), p); c.restore(); p.shader = null
                CardArt.txt(c, title, 36f, 470f, 42f, Color.WHITE, bold, w - 72f)
                CardArt.txt(c, artist, 36f, 512f, 28f, Color.argb(220, 255, 255, 255), norm, w - 72f)
                CardArt.wm(c, w - 90f, 40f, false)
            }
            Style.PIL -> {
                val r = RectF(6f, 6f, w - 6f, h - 6f)
                grad(c, r, 70f, 0xF0FFFFFF.toInt(), 0xE0E8EEF8.toInt())
                c.save(); c.clipPath(Path().apply { addCircle(75f, h / 2f, 55f, Path.Direction.CW) })
                CardArt.cover(c, cover, RectF(20f, 20f, 130f, 130f), 0f, accent); c.restore()
                CardArt.txt(c, title, 158f, 70f, 34f, 0xFF161616.toInt(), bold, 400f)
                CardArt.txt(c, artist, 158f, 110f, 24f, 0xFF666666.toInt(), norm, 400f)
                p.color = accent
                for (i in 0 until 8) { val bh = 14f + (i * 37 % 40); c.drawRoundRect(RectF(600f + i * 10f, h / 2f - bh / 2f + 12f, 606f + i * 10f, h / 2f + bh / 2f + 12f), 3f, 3f, p) }
                CardArt.wm(c, w - 90f, 28f, true, 0.85f)
            }
            Style.PIRINGAN -> {
                val d = RectF(20f, 20f, w - 20f, w - 20f)
                p.color = 0xFF08080B.toInt(); c.drawCircle(w / 2f, w / 2f, (w - 40f) / 2f, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f; p.color = Color.argb(45, 255, 255, 255)
                var rr = 140f; while (rr < (w - 40f) / 2f - 6f) { c.drawCircle(w / 2f, w / 2f, rr, p); rr += 10f }
                p.style = Paint.Style.FILL
                p.shader = LinearGradient(d.left, d.top, d.right, d.bottom, 0x44FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
                c.drawCircle(w / 2f, w / 2f, (w - 40f) / 2f, p); p.shader = null
                c.save(); c.clipPath(Path().apply { addCircle(w / 2f, w / 2f, 120f, Path.Direction.CW) })
                CardArt.cover(c, cover, RectF(w / 2f - 120f, w / 2f - 120f, w / 2f + 120f, w / 2f + 120f), 0f, accent); c.restore()
                p.color = 0xFF08080B.toInt(); c.drawCircle(w / 2f, w / 2f, 10f, p)
                center(c, title, w / 2f, 686f, 40f, Color.WHITE, bold, w - 40f)
                center(c, artist, w / 2f, 730f, 28f, Color.argb(200, 255, 255, 255), norm, w - 40f)
                CardArt.wm(c, w - 80f, 36f, false)
            }
            Style.KASET -> {
                grad(c, full, 36f, 0xFF3A3F4B.toInt(), 0xFF1D2028.toInt())
                stroke(c, full, 36f, Color.argb(80, 255, 255, 255), 3f)
                val lab = RectF(50f, 46f, w - 50f, 300f)
                grad(c, lab, 22f, 0xFFFFF4DC.toInt(), 0xFFF3DDAE.toInt())
                fill(c, RectF(70f, 66f, w - 70f, 90f), 6f, accent)
                CardArt.txt(c, title, 76f, 150f, 46f, 0xFF1B1B1B.toInt(), hand, w - 152f)
                CardArt.txt(c, artist, 76f, 196f, 30f, 0xFF555555.toInt(), hand, w - 152f)
                p.color = 0x33000000; for (i in 0 until 3) c.drawRect(76f, 232f + i * 18f, w - 76f, 234f + i * 18f, p)
                CardArt.wm(c, w - 130f, 270f, true, 0.8f)
                val win = RectF(150f, 340f, w - 150f, 470f)
                fill(c, win, 60f, 0xFF0E1015.toInt())
                for (cx in listOf(250f, w - 250f)) {
                    p.color = 0xFFEDEDED.toInt(); c.drawCircle(cx, 405f, 44f, p)
                    p.color = 0xFF1D2028.toInt(); c.drawCircle(cx, 405f, 22f, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0xFFEDEDED.toInt()
                    for (a in 0 until 6) { val an = Math.toRadians(a * 60.0); c.drawLine(cx, 405f, cx + 40f * Math.cos(an).toFloat(), 405f + 40f * Math.sin(an).toFloat(), p) }
                    p.style = Paint.Style.FILL
                }
            }
            Style.TIKET_TEGAK -> {
                val path = Path().apply {
                    addRoundRect(full, 30f, 30f, Path.Direction.CW)
                    addCircle(full.left, 520f, 24f, Path.Direction.CCW); addCircle(full.right, 520f, 24f, Path.Direction.CCW)
                    fillType = Path.FillType.EVEN_ODD
                }
                p.color = 0xFFFFF4DC.toInt(); c.drawPath(path, p)
                CardArt.cover(c, cover, RectF(36f, 36f, w - 36f, w - 36f), 16f, accent)
                CardArt.txt(c, "ADMIT ONE", 40f, 454f, 22f, 0xFFB5651D.toInt(), bold, w - 80f)
                CardArt.txt(c, title, 40f, 500f, 40f, 0xFF1B1B1B.toInt(), bold, w - 80f)
                CardArt.txt(c, artist, 40f, 540f, 28f, 0xFF555555.toInt(), norm, w - 80f)
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = 0x66000000; p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(14f, 10f), 0f)
                c.drawLine(40f, 580f, w - 40f, 580f, p); p.pathEffect = null; p.style = Paint.Style.FILL
                p.color = 0xFF1B1B1B.toInt()
                var bx = 40f; var i = 0
                while (bx < w - 50f) { val bw = 4f + (i * 7 % 5) * 3f; c.drawRect(bx, 610f, bx + bw, 760f, p); bx += bw + 6f; i++ }
                CardArt.wm(c, w / 2f, 810f, true)
            }
            Style.STIKER -> {
                val cx = w / 2f; val cy = 270f
                val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000; maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL) }
                c.drawCircle(cx, cy + 10f, 262f, sh)
                p.color = Color.WHITE; c.drawCircle(cx, cy, 262f, p)
                c.save(); c.clipPath(Path().apply { addCircle(cx, cy, 238f, Path.Direction.CW) })
                CardArt.cover(c, cover, RectF(cx - 238f, cy - 238f, cx + 238f, cy + 238f), 0f, accent); c.restore()
                val rb = RectF(30f, 430f, w - 30f, 560f)
                c.save(); c.rotate(-3f, w / 2f, 495f)
                fill(c, RectF(rb.left - 8f, rb.top - 8f, rb.right + 8f, rb.bottom + 8f), 26f, Color.WHITE)
                grad(c, rb, 20f, accent, 0xFF1B1B2B.toInt())
                center(c, title, w / 2f, 484f, 40f, Color.WHITE, bold, w - 100f)
                center(c, artist, w / 2f, 530f, 28f, Color.argb(220, 255, 255, 255), norm, w - 100f)
                c.restore()
                CardArt.wm(c, w / 2f, 585f, false, 0.8f)
            }
            Style.LIRIK -> {
                grad(c, full, 44f, 0xFF1B1B2B.toInt(), accent)
                p.color = Color.argb(60, 255, 255, 255); p.textSize = 300f; p.typeface = bold
                c.drawText("“", 30f, 250f, p)
                CardArt.txt(c, title, 56f, 240f, 56f, Color.WHITE, bold, w - 112f)
                CardArt.txt(c, artist, 56f, 296f, 34f, Color.argb(220, 255, 255, 255), norm, w - 112f)
                p.color = Color.argb(120, 255, 255, 255); c.drawRect(56f, 330f, 180f, 335f, p)
                CardArt.wm(c, w - 110f, 392f, false)
            }
            Style.PIKSEL_TEGAK -> {
                fun step(inset: Float, color: Int) {
                    p.color = color
                    val r = RectF(inset, inset, w - inset, h - inset)
                    c.drawRect(r.left + 16, r.top, r.right - 16, r.bottom, p); c.drawRect(r.left, r.top + 16, r.right, r.bottom - 16, p)
                }
                step(0f, 0xFFFFCD75.toInt()); step(8f, 0xFF262B44.toInt())
                CardArt.cover(c, cover, RectF(40f, 40f, w - 40f, w - 40f), 0f, accent)
                CardArt.txt(c, title, 40f, 520f, 34f, 0xFFF4F4F4.toInt(), pixel, w - 80f)
                CardArt.txt(c, artist, 40f, 566f, 24f, 0xFF73EFF7.toInt(), pixel, w - 80f)
                CardArt.progress(c, 40f, 610f, w - 80f, 0.5f, 0xFF333C57.toInt(), 0xFFFFCD75.toInt(), 14f, false)
                CardArt.wm(c, w / 2f, 700f, false)
            }
            else -> { // NEON_TEGAK
                p.color = Color.argb(225, 8, 8, 16); c.drawRoundRect(full, 44f, 44f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 12f; p.color = accent; p.maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL); c.drawRoundRect(full, 44f, 44f, p)
                p.maskFilter = null; p.strokeWidth = 4f; p.color = Color.WHITE; c.drawRoundRect(full, 44f, 44f, p); p.style = Paint.Style.FILL
                CardArt.cover(c, cover, RectF(44f, 44f, w - 44f, w - 44f), 28f, accent)
                CardArt.txt(c, title, 44f, 590f, 44f, Color.WHITE, bold, w - 88f)
                CardArt.txt(c, artist.uppercase(), 44f, 636f, 28f, accent, bold, w - 88f)
                p.color = accent
                for (i in 0 until 16) { val bh = 20f + (i * 53 % 90); c.drawRoundRect(RectF(44f + i * 27f, 760f - bh, 62f + i * 27f, 760f), 4f, 4f, p) }
                CardArt.wm(c, w / 2f, 800f, false)
            }
        }
        return bmp
    }
}
