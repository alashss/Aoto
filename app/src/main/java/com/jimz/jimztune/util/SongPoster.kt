package com.jimz.jimztune.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Poster lagu: 5 gaya (Vinil, Tiket, Polaroid, Neon, Gelombang) dari sampul, judul, artis, dan satu baris lirik opsional. */
object SongPoster {
    enum class Style(val label: String, val scene: Int = 0) {
        VINYL("Vinil"), TICKET("Tiket"), POLAROID("Polaroid"), NEON("Neon"), WAVE("Gelombang"),
        BLOK("Blok piksel", 1), LAUT("Laut", 2), SENJA("Senja", 3), ANTARIKSA("Antariksa", 4), RETRO("Retro 80an", 5), SAKURA("Sakura", 6),
        KODE("Kode QR")
    }

    private fun tint(accent: Int, s: Float, v: Float): Int {
        val h = FloatArray(3); Color.colorToHSV(accent, h); return Color.HSVToColor(floatArrayOf(h[0], s, v))
    }

    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = true, align: Paint.Align = Paint.Align.LEFT, maxW: Float = 0f, spacing: Float = 0f) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size; typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align; letterSpacing = spacing
        }
        var t = s
        // Perkecil dulu sampai 70% supaya judul panjang tetap utuh; baru dipotong dengan "…" kalau masih tak muat.
        if (maxW > 0f && p.measureText(t) > maxW) {
            val fit = maxW / p.measureText(t)
            p.textSize = size * fit.coerceIn(0.7f, 1f)
        }
        if (maxW > 0f && p.measureText(t) > maxW) {
            while (t.length > 1 && p.measureText("$t…") > maxW) t = t.dropLast(1)
            t = t.trimEnd() + "…"
        }
        // Bayangan lembut di bawah teks terang supaya tetap terbaca di atas sampul yang cerah.
        if (Color.alpha(color) > 120 && (Color.red(color) + Color.green(color) + Color.blue(color)) > 600) p.setShadowLayer(size * 0.14f, 0f, size * 0.05f, Color.argb(120, 0, 0, 0))
        c.drawText(t, x, y, p)
    }

    private fun drawCover(c: Canvas, bmp: Bitmap?, rect: RectF, accent: Int, round: Float, circle: Boolean = false) {
        val clip = Path().apply { if (circle) addOval(rect, Path.Direction.CW) else addRoundRect(rect, round, round, Path.Direction.CW) }
        c.save(); c.clipPath(clip)
        if (bmp != null) {
            val s = maxOf(rect.width() / bmp.width, rect.height() / bmp.height)
            val dw = bmp.width * s; val dh = bmp.height * s
            c.drawBitmap(bmp, null, RectF(rect.centerX() - dw / 2, rect.centerY() - dh / 2, rect.centerX() + dw / 2, rect.centerY() + dh / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            c.drawRect(rect, Paint().apply { shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, tint(accent, 0.7f, 0.9f), tint(accent, 0.6f, 0.4f), Shader.TileMode.CLAMP) })
        }
        c.restore()
    }

    private fun background(c: Canvas, w: Int, h: Int, bmp: Bitmap?, accent: Int, dim: Int) {
        if (bmp != null) c.drawBitmap(LyricCard.blurred(bmp, w, h, 0.9f), 0f, 0f, null)
        else c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), tint(accent, 0.6f, 0.5f), tint(accent, 0.6f, 0.1f), Shader.TileMode.CLAMP) })
        c.drawColor(Color.argb(dim, 0, 0, 0))
    }

    fun render(style: Style, accent: Int, title: String, artist: String, lyric: String?, cover: Bitmap?, story: Boolean = false, scale: Float = 1f, qr: Bitmap? = null): Bitmap {
        val w = 1080; val h = if (story) 1920 else 1350
        val bmp = Bitmap.createBitmap((w * scale).toInt(), (h * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.scale(scale, scale)
        val cx = w / 2f
        val oy = if (story) 285f else 0f   // geser isi ke tengah bila format story
        when (style) {
            Style.VINYL -> {
                background(c, w, h, cover, accent, 120)
                // piringan hitam
                val r = 400f; val cy = 520f + oy
                val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(cx, cy, r, intArrayOf(0xFF1A1A1A.toInt(), 0xFF050505.toInt()), null, Shader.TileMode.CLAMP) }
                c.drawCircle(cx + 40f, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 0, 0, 0); maskFilter = android.graphics.BlurMaskFilter(40f, android.graphics.BlurMaskFilter.Blur.NORMAL) })
                c.drawCircle(cx, cy, r, disc)
                val g = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; color = Color.argb(28, 255, 255, 255); strokeWidth = 2f }
                var rr = 140f; while (rr < r - 10f) { c.drawCircle(cx, cy, rr, g); rr += 16f }
                // kilau
                val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = android.graphics.SweepGradient(cx, cy, intArrayOf(0x00FFFFFF, 0x33FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x33FFFFFF, 0x00FFFFFF), floatArrayOf(0f, 0.12f, 0.25f, 0.5f, 0.62f, 0.75f)) }
                c.drawCircle(cx, cy, r, sh)
                drawCover(c, cover, RectF(cx - 140f, cy - 140f, cx + 140f, cy + 140f), accent, 0f, circle = true)
                c.drawCircle(cx, cy, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF111111.toInt() })
                text(c, title, cx, 1120f + oy, 68f, Color.WHITE, align = Paint.Align.CENTER, maxW = 940f)
                text(c, artist, cx, 1186f + oy, 40f, Color.argb(210, 255, 255, 255), false, Paint.Align.CENTER, 900f)
                if (!lyric.isNullOrBlank()) text(c, "“$lyric”", cx, 1262f + oy, 34f, tint(accent, 0.3f, 1f), false, Paint.Align.CENTER, 940f)
            }
            Style.TICKET -> {
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), tint(accent, 0.75f, 0.95f), tint(accent, 0.7f, 0.45f), Shader.TileMode.CLAMP) })
                val tk = RectF(90f, 200f + oy, w - 90f, 1150f + oy)
                val path = Path().apply { addRoundRect(tk, 40f, 40f, Path.Direction.CW) }
                // takik di sisi kiri-kanan pada garis sobekan
                val ny = tk.top + 640f
                path.addCircle(tk.left, ny, 36f, Path.Direction.CCW); path.addCircle(tk.right, ny, 36f, Path.Direction.CCW)
                path.fillType = Path.FillType.EVEN_ODD
                c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 0, 0, 0); maskFilter = android.graphics.BlurMaskFilter(30f, android.graphics.BlurMaskFilter.Blur.NORMAL) })
                c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFAF0.toInt() })
                drawCover(c, cover, RectF(tk.left + 50f, tk.top + 50f, tk.right - 50f, tk.top + 50f + (tk.width() - 100f) * 0.62f), accent, 24f)
                val ty = tk.top + 50f + (tk.width() - 100f) * 0.62f + 80f
                text(c, "ADMIT ONE • AOTO LIVE", tk.left + 56f, ty, 28f, tint(accent, 0.8f, 0.55f), spacing = 0.2f)
                text(c, title, tk.left + 56f, ty + 82f, 66f, 0xFF161616.toInt(), maxW = tk.width() - 112f)
                // garis sobekan
                val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; color = 0x55000000; strokeWidth = 4f; pathEffect = android.graphics.DashPathEffect(floatArrayOf(18f, 14f), 0f) }
                c.drawLine(tk.left + 50f, ny, tk.right - 50f, ny, dash)
                text(c, artist, tk.left + 56f, ny + 90f, 44f, 0xFF3A3A3A.toInt(), false, maxW = tk.width() - 112f)
                if (!lyric.isNullOrBlank()) text(c, lyric, tk.left + 56f, ny + 150f, 32f, 0xFF777777.toInt(), false, maxW = tk.width() - 112f)
                // barcode
                val bp = Paint().apply { color = 0xFF161616.toInt() }
                var bx = tk.left + 56f; var i = 0
                while (bx < tk.right - 56f) { val bw = 4f + (i * 7 % 5) * 3f; c.drawRect(bx, tk.bottom - 120f, bx + bw, tk.bottom - 50f, bp); bx += bw + 7f + (i * 3 % 4) * 3f; i++ }
            }
            Style.POLAROID -> {
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), tint(accent, 0.25f, 1f), tint(accent, 0.45f, 0.85f), Shader.TileMode.CLAMP) })
                // pita
                c.save(); c.rotate(-6f, cx, 200f + oy)
                c.save(); c.rotate(5f, cx, 700f + oy)
                val fr = RectF(150f, 180f + oy, w - 150f, 1130f + oy)
                c.drawRoundRect(fr, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 0, 0, 0); maskFilter = android.graphics.BlurMaskFilter(36f, android.graphics.BlurMaskFilter.Blur.NORMAL) })
                c.drawRoundRect(fr, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                drawCover(c, cover, RectF(fr.left + 44f, fr.top + 44f, fr.right - 44f, fr.top + 44f + fr.width() - 88f), accent, 6f)
                val by = fr.top + 44f + fr.width() - 88f + 96f
                text(c, title, cx, by, 54f, 0xFF222222.toInt(), align = Paint.Align.CENTER, maxW = fr.width() - 90f)
                text(c, artist, cx, by + 56f, 36f, 0xFF666666.toInt(), false, Paint.Align.CENTER, fr.width() - 90f)
                c.restore()
                // selotip
                c.drawRect(cx - 110f, 150f + oy, cx + 110f, 215f + oy, Paint().apply { color = Color.argb(150, 255, 235, 150) })
                c.restore()
                if (!lyric.isNullOrBlank()) text(c, lyric, cx, 1230f + oy, 36f, Color.argb(230, 40, 40, 40), false, Paint.Align.CENTER, 900f)
            }
            Style.NEON -> {
                c.drawColor(0xFF07070D.toInt())
                val neon = tint(accent, 0.55f, 1f)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = RadialGradient(cx, 520f + oy, 760f, Color.argb(90, Color.red(neon), Color.green(neon), Color.blue(neon)), Color.TRANSPARENT, Shader.TileMode.CLAMP) })
                // cincin neon di sekeliling sampul
                val cr = RectF(cx - 280f, 240f + oy, cx + 280f, 800f + oy)
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeWidth = 14f; color = neon; maskFilter = android.graphics.BlurMaskFilter(26f, android.graphics.BlurMaskFilter.Blur.NORMAL) }
                c.drawOval(RectF(cr.left - 24f, cr.top - 24f, cr.right + 24f, cr.bottom + 24f), glow)
                drawCover(c, cover, cr, accent, 0f, circle = true)
                c.drawOval(RectF(cr.left - 24f, cr.top - 24f, cr.right + 24f, cr.bottom + 24f), Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeWidth = 5f; color = Color.WHITE })
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 84f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; color = neon; maskFilter = android.graphics.BlurMaskFilter(18f, android.graphics.BlurMaskFilter.Blur.NORMAL) }
                var t = title; while (t.length > 3 && tp.measureText(t) > 980f) t = t.dropLast(2)
                if (t.length < title.length) t = t.trimEnd() + "…"
                c.drawText(t, cx, 960f + oy, tp)
                text(c, t, cx, 960f + oy, 84f, Color.WHITE, align = Paint.Align.CENTER)
                text(c, artist.uppercase(), cx, 1040f + oy, 38f, neon, false, Paint.Align.CENTER, 900f, 0.25f)
                if (!lyric.isNullOrBlank()) text(c, lyric, cx, 1140f + oy, 34f, Color.argb(190, 255, 255, 255), false, Paint.Align.CENTER, 940f)
            }
            Style.BLOK, Style.LAUT, Style.SENJA, Style.ANTARIKSA, Style.RETRO, Style.SAKURA -> {
                val light = style == Style.SAKURA
                SceneArt.draw(c, style.scene, w.toFloat(), h.toFloat())
                val side = 600f; val top = 190f + oy
                val r = RectF(cx - side / 2, top, cx + side / 2, top + side)
                val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(110, 0, 0, 0); maskFilter = android.graphics.BlurMaskFilter(34f, android.graphics.BlurMaskFilter.Blur.NORMAL) }
                c.drawRoundRect(RectF(r.left + 8f, r.top + 22f, r.right + 8f, r.bottom + 22f), 40f, 40f, sh)
                drawCover(c, cover, r, accent, if (style == Style.BLOK) 6f else 40f)
                c.drawRoundRect(r, if (style == Style.BLOK) 6f else 40f, if (style == Style.BLOK) 6f else 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeWidth = if (style == Style.BLOK) 10f else 5f; color = if (style == Style.BLOK) 0xFF1B1208.toInt() else Color.argb(200, 255, 255, 255) })
                val ink = if (light) 0xFF3A1B2A.toInt() else Color.WHITE
                text(c, title, cx, top + side + 110f, 64f, ink, align = Paint.Align.CENTER, maxW = 940f)
                text(c, artist, cx, top + side + 174f, 38f, Color.argb(215, Color.red(ink), Color.green(ink), Color.blue(ink)), false, Paint.Align.CENTER, 900f)
                if (!lyric.isNullOrBlank()) text(c, "“$lyric”", cx, top + side + 244f, 32f, Color.argb(190, Color.red(ink), Color.green(ink), Color.blue(ink)), false, Paint.Align.CENTER, 940f)
            }
            Style.KODE -> {
                background(c, w, h, cover, accent, 150)
                val card = RectF(cx - 380f, 170f + oy, cx + 380f, 1010f + oy)
                c.drawRoundRect(card, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 0, 0, 0); maskFilter = android.graphics.BlurMaskFilter(40f, android.graphics.BlurMaskFilter.Blur.NORMAL) })
                c.drawRoundRect(card, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint(accent, 0.55f, 0.95f) })
                drawCover(c, cover, RectF(card.left + 50f, card.top + 50f, card.left + 210f, card.top + 210f), accent, 24f)
                text(c, title, card.left + 240f, card.top + 112f, 44f, Color.WHITE, maxW = 440f)
                text(c, artist, card.left + 240f, card.top + 168f, 30f, Color.argb(220, 255, 255, 255), false, maxW = 440f)
                if (qr != null) {
                    val bw = card.width() - 100f
                    val bh = bw * qr.height / qr.width
                    val top = if (qr.width == qr.height) card.top + 250f else card.top + 250f + (card.width() - 100f - bh) / 2f
                    c.drawBitmap(qr, null, RectF(card.left + 50f, top, card.right - 50f, top + bh), Paint(Paint.FILTER_BITMAP_FLAG))
                }
                text(c, "Pindai dengan Aoto untuk memutar", cx, card.bottom - 40f, 28f, Color.argb(230, 255, 255, 255), false, Paint.Align.CENTER, 700f)
            }
            Style.WAVE -> {
                background(c, w, h, cover, accent, 150)
                drawCover(c, cover, RectF(cx - 260f, 150f + oy, cx + 260f, 670f + oy), accent, 56f)
                // batang gelombang suara
                val bars = 40; val bw = 16f; val gap = (w - 160f - bars * bw) / (bars - 1)
                val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeWidth = bw }
                for (i in 0 until bars) {
                    val hh = 30f + abs(sin(i * 0.55f) * 0.6f + cos(i * 0.21f) * 0.4f) * 190f
                    bp.color = if (i < bars * 0.4f) tint(accent, 0.45f, 1f) else Color.argb(110, 255, 255, 255)
                    val x = 80f + i * (bw + gap) + bw / 2
                    c.drawLine(x, 810f + oy - hh, x, 810f + oy + hh, bp)
                }
                text(c, title, cx, 1120f + oy, 64f, Color.WHITE, align = Paint.Align.CENTER, maxW = 940f)
                text(c, artist, cx, 1182f + oy, 38f, Color.argb(200, 255, 255, 255), false, Paint.Align.CENTER, 900f)
                if (!lyric.isNullOrBlank()) text(c, lyric, cx, 1252f + oy, 32f, tint(accent, 0.3f, 1f), false, Paint.Align.CENTER, 940f)
            }
        }
        // tanda tangan Aoto
        val lh = 52f
        val ly = (if (story) h - 150f else h - 64f)
        if (style != Style.POLAROID && style != Style.TICKET) {
            AotoMark.draw(c, cx - 56f, ly, lh, Color.WHITE, accent, 220, ring = true)
            text(c, "AOTO", cx - 16f, ly + 12f, 34f, Color.argb(220, 255, 255, 255), spacing = 0.2f)
        } else {
            AotoMark.draw(c, cx - 56f, ly, lh, 0xFF222222.toInt(), accent, 200, ring = true)
            text(c, "AOTO", cx - 16f, ly + 12f, 34f, Color.argb(200, 30, 30, 30), spacing = 0.2f)
        }
        return bmp
    }
}
