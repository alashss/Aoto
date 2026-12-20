package com.jimz.jimztune.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.jimz.jimztune.R
import com.jimz.jimztune.util.CardArt.Style

/**
 * Kartu lagu dengan dua pilihan terpisah: BENTUK (lebar, tegak, kotak, pil, piringan, kaset, tiket, polaroid, stiker,
 * kutipan) dan TEMA (warna + bahan: kaca, blok, neon, vinil, retro, senja, piksel, minimal). Semua kombinasi valid.
 */
object CardThemed {
    enum class Shape(val label: String) {
        LEBAR("Lebar"), TEGAK("Tegak"), KOTAK("Kotak"), PIL("Pil"), PIRINGAN("Piringan"), KASET("Kaset"),
        TIKET("Tiket"), POLAROID("Polaroid"), STIKER("Stiker"), KUTIPAN("Kutipan")
    }

    enum class Theme(val label: String) {
        KACA("Kaca"), BLOK("Blok"), NEON("Neon"), VINIL("Vinil"), RETRO("Retro"), SENJA("Senja"), PIKSEL("Piksel 8-bit"), MINIMAL("Minimal")
    }

    /** Warna dan bahan satu tema. [hi] = warna sorotan (bar, pita, tombol). */
    private class Pal(
        val bgA: Int, val bgB: Int, val strokeCol: Int, val strokeW: Float, val glow: Boolean,
        val text: Int, val sub: Int, val track: Int, val hi: Int, val ctrlBg: Int, val ctrlFg: Int,
        val dark: Boolean, val pixel: Boolean, val corner: Float, val paper: Int, val paperInk: Int
    )

    private fun pal(t: Theme, accent: Int): Pal = when (t) {
        Theme.KACA -> Pal(0xE6232333.toInt(), 0xE60B0B14.toInt(), Color.argb(90, 255, 255, 255), 3f, false,
            Color.WHITE, Color.argb(190, 255, 255, 255), Color.argb(70, 255, 255, 255), Color.WHITE, Color.WHITE, 0xFF111111.toInt(),
            false, false, 1f, 0xFFFAF7F0.toInt(), 0xFF2B2B2B.toInt())
        Theme.BLOK -> Pal(0xFF7A4B22.toInt(), 0xFF4A2D14.toInt(), 0xFF1B1208.toInt(), 10f, false,
            Color.WHITE, 0xFFF5E6C8.toInt(), 0xFF3B2A1A.toInt(), 0xFF7BD34A.toInt(), 0xFF5FA83C.toInt(), Color.WHITE,
            false, true, 0.12f, 0xFFD9B27C.toInt(), 0xFF2B1A0A.toInt())
        Theme.NEON -> Pal(Color.argb(225, 8, 8, 16), Color.argb(225, 8, 8, 16), accent, 5f, true,
            Color.WHITE, accent, Color.argb(60, 255, 255, 255), accent, accent, 0xFF0B0B12.toInt(),
            false, false, 1f, 0xFF14141F.toInt(), Color.WHITE)
        Theme.VINIL -> Pal(0xFF0E0E12.toInt(), 0xFF1C1C24.toInt(), Color.argb(70, 255, 255, 255), 3f, false,
            Color.WHITE, 0xFFB0B0B8.toInt(), Color.argb(60, 255, 255, 255), accent, accent, Color.WHITE,
            false, false, 0.9f, 0xFF1C1C24.toInt(), Color.WHITE)
        Theme.RETRO -> Pal(0xFFF2E2C0.toInt(), 0xFFE9CF9B.toInt(), 0xFF3B2A1A.toInt(), 6f, false,
            0xFF3B2A1A.toInt(), 0xFF8A5A2B.toInt(), Color.argb(50, 59, 42, 26), 0xFFC8553D.toInt(), 0xFFC8553D.toInt(), 0xFFF2E2C0.toInt(),
            true, false, 0.55f, 0xFFF7EBD0.toInt(), 0xFF3B2A1A.toInt())
        Theme.SENJA -> Pal(0xFFFF7E5F.toInt(), 0xFF6A3093.toInt(), 0, 0f, false,
            Color.WHITE, Color.argb(220, 255, 255, 255), Color.argb(80, 255, 255, 255), Color.WHITE, Color.WHITE, 0xFF6A3093.toInt(),
            false, false, 1f, 0xFFFFF1E6.toInt(), 0xFF4A1F63.toInt())
        Theme.PIKSEL -> Pal(0xFF262B44.toInt(), 0xFF262B44.toInt(), 0xFFFFCD75.toInt(), 8f, false,
            0xFFF4F4F4.toInt(), 0xFF73EFF7.toInt(), 0xFF333C57.toInt(), 0xFFFFCD75.toInt(), 0xFFFFCD75.toInt(), 0xFF262B44.toInt(),
            false, true, 0f, 0xFFFFCD75.toInt(), 0xFF262B44.toInt())
        Theme.MINIMAL -> Pal(0xF5FFFFFF.toInt(), 0xF5F1F1F4.toInt(), Color.argb(30, 0, 0, 0), 2f, false,
            0xFF111111.toInt(), 0xFF666666.toInt(), Color.argb(34, 0, 0, 0), 0xFF111111.toInt(), 0xFF111111.toInt(), Color.WHITE,
            true, false, 0.8f, Color.WHITE, 0xFF111111.toInt())
    }

    private fun wideStyle(t: Theme): Style = when (t) {
        Theme.KACA -> Style.KACA; Theme.BLOK -> Style.BLOK; Theme.NEON -> Style.NEON; Theme.VINIL -> Style.VINIL
        Theme.RETRO -> Style.RETRO; Theme.SENJA -> Style.SENJA; Theme.PIKSEL -> Style.PIKSEL; Theme.MINIMAL -> Style.MINIMAL
    }

    fun render(ctx: Context, shape: Shape, theme: Theme, title: String, artist: String, cover: Bitmap?, accent: Int): Bitmap {
        if (shape == Shape.LEBAR) return CardArt.render(ctx, wideStyle(theme), title, artist, cover, accent)
        val pl = pal(theme, accent)
        val (w, h) = when (shape) {
            Shape.TEGAK -> 520 to 860
            Shape.KOTAK -> 560 to 560
            Shape.PIL -> 760 to 150
            Shape.PIRINGAN -> 640 to 760
            Shape.KASET -> 800 to 520
            Shape.TIKET -> 440 to 860
            Shape.POLAROID -> 560 to 700
            Shape.STIKER -> 560 to 600
            else -> 760 to 440
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val norm = Typeface.DEFAULT
        val pixel = try { ResourcesCompat.getFont(ctx, R.font.aoto_pixel) ?: bold } catch (_: Throwable) { bold }
        val hand = try { ResourcesCompat.getFont(ctx, R.font.comic_bold) ?: bold } catch (_: Throwable) { bold }
        val head = if (pl.pixel) pixel else bold
        val body = if (pl.pixel) pixel else norm
        val full = RectF(6f, 6f, w - 6f, h - 6f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Latar kartu menurut tema (dipakai bentuk yang berlatar penuh).
        fun panel(r: RectF, rad: Float) {
            val rr = if (pl.pixel) 0f else rad * pl.corner
            CardShapes.grad(c, r, rr, pl.bgA, pl.bgB, true)
            if (pl.glow) {
                p.style = Paint.Style.STROKE; p.strokeWidth = 12f; p.color = pl.strokeCol; p.maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL)
                c.drawRoundRect(r, rr, rr, p); p.maskFilter = null; p.strokeWidth = 4f; p.color = Color.WHITE
                c.drawRoundRect(r, rr, rr, p); p.style = Paint.Style.FILL
            } else if (pl.strokeW > 0f) CardShapes.stroke(c, r, rr, pl.strokeCol, pl.strokeW)
        }
        fun coverRad(r: Float) = if (pl.pixel) 0f else r * pl.corner

        when (shape) {
            Shape.TEGAK -> {
                panel(full, 60f)
                CardArt.cover(c, cover, RectF(40f, 40f, w - 40f, w - 40f), coverRad(40f), accent)
                CardArt.txt(c, title, 44f, 590f, if (pl.pixel) 36f else 44f, pl.text, head, w - 88f)
                CardArt.txt(c, artist, 44f, 638f, if (pl.pixel) 24f else 30f, pl.sub, body, w - 88f)
                CardArt.progress(c, 44f, 676f, w - 88f, 0.4f, pl.track, pl.hi, 8f, !pl.pixel)
                CardShapes.controls(c, w / 2f, 752f, 1f, pl.ctrlFg, pl.ctrlBg)
                CardArt.wm(c, w / 2f, 830f, pl.dark)
            }
            Shape.KOTAK -> {
                CardArt.cover(c, cover, full, coverRad(48f), accent)
                p.shader = android.graphics.LinearGradient(0f, h * 0.5f, 0f, h.toFloat(), 0x00000000, 0xDD000000.toInt(), android.graphics.Shader.TileMode.CLAMP)
                c.save(); c.clipPath(Path().apply { addRoundRect(full, coverRad(48f), coverRad(48f), Path.Direction.CW) })
                c.drawRect(0f, h * 0.5f, w.toFloat(), h.toFloat(), p); c.restore(); p.shader = null
                CardArt.txt(c, title, 36f, 470f, if (pl.pixel) 34f else 42f, Color.WHITE, head, w - 72f)
                CardArt.txt(c, artist, 36f, 512f, if (pl.pixel) 22f else 28f, if (pl.dark) Color.argb(230, 255, 255, 255) else pl.sub, body, w - 72f)
                CardShapes.fill(c, RectF(36f, 530f, 36f + 90f, 536f), 3f, pl.hi)
                if (pl.glow) CardShapes.stroke(c, full, coverRad(48f), pl.strokeCol, 5f)
                else if (pl.strokeW > 0f) CardShapes.stroke(c, full, coverRad(48f), pl.strokeCol, pl.strokeW)
                CardArt.wm(c, w - 90f, 40f, false)
            }
            Shape.PIL -> {
                panel(RectF(6f, 6f, w - 6f, h - 6f), 70f)
                c.save(); c.clipPath(Path().apply { if (pl.pixel) addRect(RectF(20f, 20f, 130f, 130f), Path.Direction.CW) else addCircle(75f, h / 2f, 55f, Path.Direction.CW) })
                CardArt.cover(c, cover, RectF(20f, 20f, 130f, 130f), 0f, accent); c.restore()
                CardArt.txt(c, title, 158f, 70f, if (pl.pixel) 28f else 34f, pl.text, head, 400f)
                CardArt.txt(c, artist, 158f, 110f, if (pl.pixel) 20f else 24f, pl.sub, body, 400f)
                p.color = pl.hi
                for (i in 0 until 8) { val bh = 14f + (i * 37 % 40); c.drawRoundRect(RectF(600f + i * 10f, h / 2f - bh / 2f + 12f, 606f + i * 10f, h / 2f + bh / 2f + 12f), 3f, 3f, p) }
                CardArt.wm(c, w - 90f, 28f, pl.dark, 0.85f)
            }
            Shape.PIRINGAN -> {
                val cx = w / 2f
                p.color = 0xFF08080B.toInt(); c.drawCircle(cx, cx, (w - 40f) / 2f, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f; p.color = Color.argb(45, 255, 255, 255)
                var rr = 140f; while (rr < (w - 40f) / 2f - 6f) { c.drawCircle(cx, cx, rr, p); rr += 10f }
                p.style = Paint.Style.FILL
                p.shader = android.graphics.LinearGradient(20f, 20f, w - 20f, w - 20f, 0x44FFFFFF, 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP)
                c.drawCircle(cx, cx, (w - 40f) / 2f, p); p.shader = null
                p.color = pl.hi; c.drawCircle(cx, cx, 126f, p)
                c.save(); c.clipPath(Path().apply { addCircle(cx, cx, 114f, Path.Direction.CW) })
                CardArt.cover(c, cover, RectF(cx - 114f, cx - 114f, cx + 114f, cx + 114f), 0f, accent); c.restore()
                p.color = 0xFF08080B.toInt(); c.drawCircle(cx, cx, 10f, p)
                val tp = RectF(6f, 648f, w - 6f, h - 6f)
                panel(tp, 36f)
                CardShapes.center(c, title, cx, 700f, if (pl.pixel) 30f else 38f, pl.text, head, w - 60f)
                CardShapes.center(c, artist, cx, 738f, if (pl.pixel) 20f else 26f, pl.sub, body, w - 60f)
                CardArt.wm(c, w - 80f, 36f, false)
            }
            Shape.KASET -> {
                panel(full, 36f)
                val lab = RectF(50f, 46f, w - 50f, 300f)
                CardShapes.grad(c, lab, if (pl.pixel) 0f else 22f, pl.paper, pl.paper, true)
                CardShapes.fill(c, RectF(70f, 66f, w - 70f, 90f), if (pl.pixel) 0f else 6f, pl.hi)
                CardArt.txt(c, title, 76f, 150f, 46f, pl.paperInk, if (pl.pixel) pixel else hand, w - 152f)
                CardArt.txt(c, artist, 76f, 196f, 30f, Color.argb(190, Color.red(pl.paperInk), Color.green(pl.paperInk), Color.blue(pl.paperInk)), if (pl.pixel) pixel else hand, w - 152f)
                p.color = 0x33000000; for (i in 0 until 3) c.drawRect(76f, 232f + i * 18f, w - 76f, 234f + i * 18f, p)
                CardArt.wm(c, w - 130f, 270f, true, 0.8f)
                CardShapes.fill(c, RectF(150f, 340f, w - 150f, 470f), if (pl.pixel) 0f else 60f, 0xFF0E1015.toInt())
                for (cx in listOf(250f, w - 250f)) {
                    p.color = 0xFFEDEDED.toInt(); c.drawCircle(cx, 405f, 44f, p)
                    p.color = 0xFF1D2028.toInt(); c.drawCircle(cx, 405f, 22f, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0xFFEDEDED.toInt()
                    for (a in 0 until 6) { val an = Math.toRadians(a * 60.0); c.drawLine(cx, 405f, cx + 40f * Math.cos(an).toFloat(), 405f + 40f * Math.sin(an).toFloat(), p) }
                    p.style = Paint.Style.FILL
                }
            }
            Shape.TIKET -> {
                val path = Path().apply {
                    addRoundRect(full, if (pl.pixel) 0f else 30f, if (pl.pixel) 0f else 30f, Path.Direction.CW)
                    addCircle(full.left, 520f, 24f, Path.Direction.CCW); addCircle(full.right, 520f, 24f, Path.Direction.CCW)
                    fillType = Path.FillType.EVEN_ODD
                }
                p.color = pl.paper; c.drawPath(path, p)
                if (pl.strokeW > 0f && !pl.glow) { p.style = Paint.Style.STROKE; p.strokeWidth = pl.strokeW; p.color = pl.strokeCol; c.drawPath(path, p); p.style = Paint.Style.FILL }
                CardArt.cover(c, cover, RectF(36f, 36f, w - 36f, w - 36f), coverRad(16f), accent)
                CardArt.txt(c, "ADMIT ONE", 40f, 454f, 22f, pl.hi, bold, w - 80f)
                CardArt.txt(c, title, 40f, 500f, if (pl.pixel) 30f else 40f, pl.paperInk, head, w - 80f)
                CardArt.txt(c, artist, 40f, 540f, if (pl.pixel) 20f else 28f, Color.argb(170, Color.red(pl.paperInk), Color.green(pl.paperInk), Color.blue(pl.paperInk)), body, w - 80f)
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = Color.argb(110, Color.red(pl.paperInk), Color.green(pl.paperInk), Color.blue(pl.paperInk)); p.pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
                c.drawLine(40f, 580f, w - 40f, 580f, p); p.pathEffect = null; p.style = Paint.Style.FILL
                p.color = pl.paperInk
                var bx = 40f; var i = 0
                while (bx < w - 50f) { val bw = 4f + (i * 7 % 5) * 3f; c.drawRect(bx, 610f, bx + bw, 760f, p); bx += bw + 6f; i++ }
                val inkLight = Color.luminance(pl.paper) < 0.4f
                CardArt.wm(c, w / 2f, 810f, !inkLight)
            }
            Shape.POLAROID -> {
                CardShapes.fill(c, RectF(20f, 28f, w - 12f, h - 8f), 14f, 0x55000000)
                CardShapes.fill(c, RectF(8f, 8f, w - 20f, h - 20f), if (pl.pixel) 0f else 10f, pl.paper)
                if (pl.strokeW > 0f && !pl.glow) CardShapes.stroke(c, RectF(8f, 8f, w - 20f, h - 20f), if (pl.pixel) 0f else 10f, pl.strokeCol, pl.strokeW)
                CardArt.cover(c, cover, RectF(36f, 36f, w - 48f, w - 48f), 4f, accent)
                CardShapes.center(c, title, (w - 12f) / 2f, 604f, if (pl.pixel) 28f else 38f, pl.paperInk, if (pl.pixel) pixel else hand, w - 90f)
                CardShapes.center(c, artist, (w - 12f) / 2f, 644f, if (pl.pixel) 20f else 26f, Color.argb(170, Color.red(pl.paperInk), Color.green(pl.paperInk), Color.blue(pl.paperInk)), if (pl.pixel) pixel else hand, w - 90f)
                CardArt.wm(c, (w - 12f) / 2f, 676f, Color.luminance(pl.paper) > 0.4f, 0.8f)
            }
            Shape.STIKER -> {
                val cx = w / 2f; val cy = 270f
                val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000; maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL) }
                c.drawCircle(cx, cy + 10f, 262f, sh)
                p.color = Color.WHITE; c.drawCircle(cx, cy, 262f, p)
                c.save(); c.clipPath(Path().apply { addCircle(cx, cy, 238f, Path.Direction.CW) })
                CardArt.cover(c, cover, RectF(cx - 238f, cy - 238f, cx + 238f, cy + 238f), 0f, accent); c.restore()
                val rb = RectF(30f, 430f, w - 30f, 560f)
                c.save(); c.rotate(-3f, w / 2f, 495f)
                CardShapes.fill(c, RectF(rb.left - 8f, rb.top - 8f, rb.right + 8f, rb.bottom + 8f), if (pl.pixel) 0f else 26f, Color.WHITE)
                CardShapes.grad(c, rb, if (pl.pixel) 0f else 20f, pl.bgA, pl.bgB)
                CardShapes.center(c, title, w / 2f, 484f, if (pl.pixel) 30f else 40f, pl.text, head, w - 100f)
                CardShapes.center(c, artist, w / 2f, 530f, if (pl.pixel) 20f else 28f, pl.sub, body, w - 100f)
                c.restore()
                CardArt.wm(c, w / 2f, 585f, false, 0.8f)
            }
            else -> { // KUTIPAN
                panel(full, 44f)
                p.color = Color.argb(60, Color.red(pl.text), Color.green(pl.text), Color.blue(pl.text)); p.textSize = 300f; p.typeface = bold
                c.drawText("“", 30f, 250f, p)
                CardArt.txt(c, title, 56f, 240f, if (pl.pixel) 40f else 56f, pl.text, head, w - 112f)
                CardArt.txt(c, artist, 56f, 296f, if (pl.pixel) 24f else 34f, pl.sub, body, w - 112f)
                CardShapes.fill(c, RectF(56f, 330f, 180f, 336f), 3f, pl.hi)
                CardArt.wm(c, w - 110f, 392f, pl.dark)
            }
        }
        return bmp
    }
}
