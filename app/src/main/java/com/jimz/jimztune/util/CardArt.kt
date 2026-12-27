package com.jimz.jimztune.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.jimz.jimztune.R

/**
 * Kartu lagu melayang (900x260) untuk Poster foto. Sembilan gaya: Kaca, Blok piksel, Neon, Vinil, Retro, Senja, Piksel 8-bit,
 * Minimal, dan Tiket. Satu jalur gambar untuk pratinjau di layar, hasil akhir, dan video live.
 */
object CardArt {
    const val W = 900
    const val H = 260

    enum class Style(val label: String) {
        KACA("Kaca"), BLOK("Blok"), NEON("Neon"), VINIL("Vinil"), RETRO("Retro"), SENJA("Senja"), PIKSEL("Piksel 8-bit"), MINIMAL("Minimal"), TIKET("Tiket"),
        // bentuk lain: tegak, kotak, bulat, dll (digambar di CardShapes)
        TEGAK("Pemutar tegak"), POLAROID("Polaroid"), KOTAK("Kotak sampul"), PIL("Pil"), PIRINGAN("Piringan"), KASET("Kaset"),
        TIKET_TEGAK("Tiket tegak"), STIKER("Stiker"), LIRIK("Kutipan"), PIKSEL_TEGAK("Piksel tegak"), NEON_TEGAK("Neon tegak")
    }

    /** Menanam watermark kecil AOTO di kartu (selalu ada di setiap kartu). */
    internal fun wm(c: Canvas, cx: Float, cy: Float, dark: Boolean, s: Float = 1f) {
        val ink = if (dark) 0xFF161616.toInt() else Color.WHITE
        AotoMark.draw(c, cx - 27f * s, cy, 22f * s, ink, AotoMark.ORANGE, 205)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink; alpha = 205; textSize = 17f * s; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); letterSpacing = 0.28f
        }
        c.drawText("AOTO", cx - 12f * s, cy + 6f * s, p)
    }

    internal fun txt(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, face: Typeface, maxW: Float, glow: Int? = null) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = face }
        var t = s
        if (p.measureText(t) > maxW) p.textSize = size * (maxW / p.measureText(t)).coerceIn(0.72f, 1f)
        if (p.measureText(t) > maxW) {
            while (t.length > 1 && p.measureText("$t…") > maxW) t = t.dropLast(1)
            t = t.trimEnd() + "…"
        }
        if (glow != null) {
            val g = Paint(p).apply { this.color = glow; maskFilter = BlurMaskFilter(10f, BlurMaskFilter.Blur.NORMAL) }
            c.drawText(t, x, y, g)
        }
        c.drawText(t, x, y, p)
    }

    internal fun cover(c: Canvas, bmp: Bitmap?, r: RectF, rad: Float, accent: Int) {
        c.save()
        c.clipPath(Path().apply { addRoundRect(r, rad, rad, Path.Direction.CW) })
        if (bmp != null) {
            val s = maxOf(r.width() / bmp.width, r.height() / bmp.height)
            val dw = bmp.width * s; val dh = bmp.height * s
            c.drawBitmap(bmp, null, RectF(r.centerX() - dw / 2, r.centerY() - dh / 2, r.centerX() + dw / 2, r.centerY() + dh / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        } else c.drawRect(r, Paint().apply { shader = LinearGradient(r.left, r.top, r.right, r.bottom, accent, Color.BLACK, Shader.TileMode.CLAMP) })
        c.restore()
    }

    internal fun progress(c: Canvas, x: Float, y: Float, w: Float, frac: Float, track: Int, fill: Int, thick: Float, round: Boolean = true) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = track
        if (round) c.drawRoundRect(RectF(x, y, x + w, y + thick), thick, thick, p) else c.drawRect(x, y, x + w, y + thick, p)
        p.color = fill
        if (round) c.drawRoundRect(RectF(x, y, x + w * frac, y + thick), thick, thick, p) else c.drawRect(x, y, x + w * frac, y + thick, p)
    }

    internal fun play(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        c.drawPath(Path().apply { moveTo(cx - r * 0.35f, cy - r * 0.55f); lineTo(cx + r * 0.6f, cy); lineTo(cx - r * 0.35f, cy + r * 0.55f); close() }, p)
    }

    fun render(ctx: Context, style: Style, title: String, artist: String, cover: Bitmap?, accent: Int): Bitmap {
        if (style.ordinal >= Style.TEGAK.ordinal) return CardShapes.render(ctx, style, title, artist, cover, accent)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val norm = Typeface.DEFAULT
        val pixel = try { ResourcesCompat.getFont(ctx, R.font.aoto_pixel) ?: bold } catch (_: Throwable) { bold }
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(8f, 8f, W - 8f, H - 8f)
        val cv = RectF(34f, 34f, 34f + 192f, 34f + 192f)
        val tx = 256f; val tw = W - tx - 44f
        when (style) {
            Style.KACA -> {
                p.shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), Color.argb(120, 255, 255, 255), Color.argb(50, 255, 255, 255), Shader.TileMode.CLAMP)
                c.drawRoundRect(rect, 52f, 52f, p); p.shader = null
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = Color.argb(150, 255, 255, 255); c.drawRoundRect(rect, 52f, 52f, p)
                cover(c, cover, cv, 32f, accent)
                txt(c, title, tx, 106f, 46f, Color.WHITE, bold, tw)
                txt(c, artist, tx, 152f, 32f, Color.argb(210, 255, 255, 255), norm, tw)
                progress(c, tx, 188f, tw - 70f, 0.38f, Color.argb(70, 255, 255, 255), Color.WHITE, 8f)
                play(c, W - 62f, 192f, 26f, Color.WHITE)
            }
            Style.BLOK -> {
                p.color = 0xFF1B1208.toInt(); c.drawRect(rect, p)
                p.color = 0xFF7A4B22.toInt(); c.drawRect(rect.left + 8, rect.top + 8, rect.right - 8, rect.bottom - 8, p)
                p.color = 0xFF5FA83C.toInt(); c.drawRect(rect.left + 8, rect.top + 8, rect.right - 8, rect.top + 36, p)
                p.color = 0xFF8BD16B.toInt(); c.drawRect(rect.left + 8, rect.top + 8, rect.right - 8, rect.top + 18, p)
                p.color = 0xFF8B5A2B.toInt()
                for (i in 0 until 14) c.drawRect(rect.left + 14 + i * 60f, rect.top + 40 + (i * 37 % 120), rect.left + 14 + i * 60f + 22, rect.top + 40 + (i * 37 % 120) + 22, p)
                p.color = 0xFF1B1208.toInt(); c.drawRect(cv.left - 6, cv.top - 6 + 12, cv.right + 6, cv.bottom + 6, p)
                cover(c, cover, RectF(cv.left, cv.top + 12, cv.right, cv.bottom - 12), 0f, accent)
                txt(c, title, tx, 112f, 40f, Color.WHITE, pixel, tw)
                txt(c, artist, tx, 156f, 28f, 0xFFF5E6C8.toInt(), pixel, tw)
                progress(c, tx, 192f, tw, 0.4f, 0xFF3B2A1A.toInt(), 0xFF7BD34A.toInt(), 14f, false)
            }
            Style.NEON -> {
                p.color = Color.argb(215, 8, 8, 16); c.drawRoundRect(rect, 40f, 40f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 12f; p.color = accent; p.maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL); c.drawRoundRect(rect, 40f, 40f, p)
                p.maskFilter = null; p.strokeWidth = 4f; p.color = Color.WHITE; c.drawRoundRect(rect, 40f, 40f, p)
                cover(c, cover, cv, 26f, accent)
                txt(c, title, tx, 106f, 46f, Color.WHITE, bold, tw, accent)
                txt(c, artist.uppercase(), tx, 150f, 28f, accent, bold, tw)
                progress(c, tx, 190f, tw, 0.5f, Color.argb(60, 255, 255, 255), accent, 7f)
            }
            Style.VINIL -> {
                p.color = 0xFF14141A.toInt(); c.drawRoundRect(rect, 36f, 36f, p)
                // piringan mengintip dari sisi kanan
                val dc = W - 150f; val dy = H / 2f
                p.color = 0xFF050507.toInt(); c.drawCircle(dc, dy, 118f, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = Color.argb(40, 255, 255, 255)
                var r = 48f; while (r < 116f) { c.drawCircle(dc, dy, r, p); r += 9f }
                p.style = Paint.Style.FILL
                cover(c, cover, RectF(dc - 42, dy - 42, dc + 42, dy + 42), 42f, accent)
                p.color = 0xFF14141A.toInt(); c.drawCircle(dc, dy, 8f, p)
                cover(c, cover, cv, 20f, accent)
                txt(c, title, tx, 110f, 44f, Color.WHITE, bold, 400f)
                txt(c, artist, tx, 154f, 30f, Color.argb(200, 255, 255, 255), norm, 400f)
                progress(c, tx, 190f, 380f, 0.3f, Color.argb(60, 255, 255, 255), 0xFFFF8A4C.toInt(), 7f)
            }
            Style.RETRO -> {
                p.shader = LinearGradient(0f, 0f, W.toFloat(), 0f, 0xFF2B0B4F.toInt(), 0xFFB5179E.toInt(), Shader.TileMode.CLAMP)
                c.drawRoundRect(rect, 26f, 26f, p); p.shader = null
                p.color = Color.argb(60, 255, 213, 77)
                for (i in 0 until 6) c.drawRect(rect.left, rect.top + 150 + i * 16f, rect.right, rect.top + 150 + i * 16f + 3 + i, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0xFFFF5CC8.toInt(); c.drawRoundRect(rect, 26f, 26f, p); p.style = Paint.Style.FILL
                cover(c, cover, cv, 14f, accent)
                txt(c, title, tx, 108f, 46f, 0xFFFFE066.toInt(), bold, tw)
                txt(c, artist, tx, 152f, 30f, 0xFFFFB3F0.toInt(), norm, tw)
                progress(c, tx, 190f, tw, 0.55f, Color.argb(70, 255, 255, 255), 0xFF4FE3FF.toInt(), 8f)
            }
            Style.SENJA -> {
                p.shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), 0xFFFF9A6B.toInt(), 0xFF8E2DE2.toInt(), Shader.TileMode.CLAMP)
                c.drawRoundRect(rect, 62f, 62f, p); p.shader = null
                p.color = Color.argb(90, 255, 233, 184); c.drawCircle(W - 120f, 60f, 70f, p)
                cover(c, cover, cv, 40f, accent)
                txt(c, title, tx, 106f, 46f, 0xFFFFF1E0.toInt(), bold, tw)
                txt(c, artist, tx, 152f, 30f, Color.argb(220, 255, 241, 224), norm, tw)
                progress(c, tx, 190f, tw - 70f, 0.45f, Color.argb(70, 255, 255, 255), 0xFFFFF1E0.toInt(), 8f)
                play(c, W - 62f, 194f, 26f, 0xFFFFF1E0.toInt())
            }
            Style.PIKSEL -> {
                // sudut bertangga 8-bit
                fun step(inset: Float, color: Int) {
                    p.color = color
                    val r = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
                    c.drawRect(r.left + 16, r.top, r.right - 16, r.bottom, p); c.drawRect(r.left, r.top + 16, r.right, r.bottom - 16, p)
                }
                step(0f, 0xFFFFCD75.toInt()); step(8f, 0xFF262B44.toInt())
                cover(c, cover, cv, 0f, accent)
                txt(c, title, tx, 108f, 38f, 0xFFF4F4F4.toInt(), pixel, tw)
                txt(c, artist, tx, 152f, 26f, 0xFF73EFF7.toInt(), pixel, tw)
                progress(c, tx, 190f, tw, 0.5f, 0xFF333C57.toInt(), 0xFFFFCD75.toInt(), 14f, false)
            }
            Style.MINIMAL -> {
                p.color = Color.argb(245, 255, 255, 255); c.drawRoundRect(rect, 36f, 36f, p)
                cover(c, cover, cv, 22f, accent)
                txt(c, title, tx, 108f, 46f, 0xFF161616.toInt(), bold, tw)
                txt(c, artist, tx, 152f, 30f, 0xFF666666.toInt(), norm, tw)
                progress(c, tx, 190f, tw - 70f, 0.4f, 0xFFE0E0E0.toInt(), 0xFF161616.toInt(), 7f)
                play(c, W - 62f, 194f, 26f, 0xFF161616.toInt())
            }
            Style.TIKET -> {
                val path = Path().apply { addRoundRect(rect, 28f, 28f, Path.Direction.CW); addCircle(rect.left + 600f, rect.top, 22f, Path.Direction.CCW); addCircle(rect.left + 600f, rect.bottom, 22f, Path.Direction.CCW); fillType = Path.FillType.EVEN_ODD }
                p.color = 0xFFFFF4DC.toInt(); c.drawPath(path, p)
                cover(c, cover, cv, 14f, accent)
                txt(c, "ADMIT ONE • AOTO", tx, 84f, 22f, 0xFFB5651D.toInt(), bold, 340f)
                txt(c, title, tx, 132f, 42f, 0xFF1B1B1B.toInt(), bold, 330f)
                txt(c, artist, tx, 176f, 28f, 0xFF555555.toInt(), norm, 330f)
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = 0x66000000; p.pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
                c.drawLine(rect.left + 600f, rect.top + 30f, rect.left + 600f, rect.bottom - 30f, p); p.pathEffect = null; p.style = Paint.Style.FILL
                p.color = 0xFF1B1B1B.toInt()
                var bx = rect.left + 640f; var i = 0
                while (bx < rect.right - 40) { val bw = 4f + (i * 7 % 5) * 3f; c.drawRect(bx, rect.top + 60, bx + bw, rect.bottom - 60, p); bx += bw + 6f; i++ }
            }
            else -> {}
        }
        wm(c, W - 100f, 24f, style == Style.MINIMAL || style == Style.TIKET)
        return bmp
    }
}
