package com.jimz.jimztune.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.stats.ArtistPhotos
import com.jimz.jimztune.data.stats.RewindData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin

/**
 * Poster Aoto Rewind 1080x1920: nama akun, kepribadian dengar dengan lambang, angka utama, lagu #1 di atas piringan hitam,
 * dan lima artis teratas dengan foto. Digambar langsung dengan android.graphics supaya bisa dibagikan sebagai gambar.
 */
object RewindPoster {
    private const val W = 1080
    private const val H = 1920

    private class Theme(val a: Int, val b: Int, val emoji: String)

    private fun theme(persona: String): Theme = when (persona) {
        "Si Setia" -> Theme(0xFFFF4D6D.toInt(), 0xFFFFA07A.toInt(), "💖")
        "Sang Penjelajah" -> Theme(0xFF2DD4BF.toInt(), 0xFF3B82F6.toInt(), "🧭")
        "Maraton Nada" -> Theme(0xFFF59E0B.toInt(), 0xFFEF4444.toInt(), "🏃")
        "Si Konsisten" -> Theme(0xFF34D399.toInt(), 0xFF22D3EE.toInt(), "📅")
        "Pecinta Repeat" -> Theme(0xFFA855F7.toInt(), 0xFFEC4899.toInt(), "🔁")
        else -> Theme(0xFF60A5FA.toInt(), 0xFFA78BFA.toInt(), "🌿")
    }

    private suspend fun load(ctx: Context, loader: ImageLoader, url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        return try {
            val r = loader.execute(ImageRequest.Builder(ctx).data(url).allowHardware(false).size(420).build())
            ((r as? SuccessResult)?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        } catch (_: Exception) { null }
    }

    suspend fun render(ctx: Context, d: RewindData, onlyMinutes: String): Bitmap = coroutineScope {
        val loader = ImageLoader(ctx)
        val prof = AppGraph.profile.profile
        val avatarJob = async { load(ctx, loader, prof?.avatarUrl) }
        val coverJobs = d.songs.take(5).map { s -> async { load(ctx, loader, s.art?.let { it.replace(Regex("=w\\d+-h\\d+"), "=w600-h600") }) } }
        val artistJobs = d.artists.take(5).map { a -> async { load(ctx, loader, ArtistPhotos.cached(a.name) ?: ArtistPhotos.fetch(a.name)) } }
        val avatar = avatarJob.await()
        val covers = coverJobs.map { it.await() }
        val photos = artistJobs.map { it.await() }
        withContext(Dispatchers.Default) { draw(d, onlyMinutes, prof?.displayName?.takeIf { it.isNotBlank() }, prof?.username, avatar, covers, photos) }
    }

    private fun draw(d: RewindData, minutes: String, name: String?, username: String?, avatar: Bitmap?, covers: List<Bitmap?>, photos: List<Bitmap?>): Bitmap {
        val th = theme(d.persona.name)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // ---- Latar: gradasi malam, cahaya berwarna, bintang, garis kecepatan.
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), intArrayOf(blend(th.a, 0xFF0B0720.toInt(), 0.78f), 0xFF0B0720.toInt(), blend(th.b, 0xFF050309.toInt(), 0.86f)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = RadialGradient(W * 0.88f, 230f, 760f, withAlpha(th.a, 120), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = RadialGradient(W * 0.05f, H * 0.62f, 720f, withAlpha(th.b, 95), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = null
        // Hiasan: cincin konsentris di kanan atas, garis diagonal tipis, dan kilau bintang tersebar.
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f
        for (k in 1..8) { p.color = withAlpha(th.b, (70 - k * 7).coerceAtLeast(8)); c.drawCircle(W * 0.96f, 260f, 120f + k * 95f, p) }
        p.strokeWidth = 30f; p.color = withAlpha(th.a, 14)
        for (k in -2..9) c.drawLine(W * k * 0.16f, H.toFloat(), W * k * 0.16f + W * 0.5f, 0f, p)
        p.style = Paint.Style.FILL
        for (k in 0 until 60) {
            val sx = ((k * 7919) % 1000) / 1000f * W; val sy = ((k * 104729) % 1000) / 1000f * H
            p.color = Color.argb(30 + (k * 37 % 120), 255, 255, 255)
            c.drawCircle(sx, sy, 2f + (k % 4), p)
        }
        p.shader = null
        val rnd = Random(d.year.toLong() * 31 + d.persona.name.hashCode())
        repeat(150) {
            p.color = Color.argb(30 + rnd.nextInt(110), 255, 255, 255)
            c.drawCircle(rnd.nextFloat() * W, rnd.nextFloat() * H, 1.2f + rnd.nextFloat() * 2.6f, p)
        }
        p.style = Paint.Style.STROKE
        repeat(34) {
            val ang = Math.toRadians(100.0 + rnd.nextDouble() * 70.0)
            val r0 = 380f + rnd.nextFloat() * 300f
            val r1 = r0 + 260f + rnd.nextFloat() * 760f
            p.strokeWidth = 1.5f + rnd.nextFloat() * 3.5f
            p.color = Color.argb(10 + rnd.nextInt(26), 255, 255, 255)
            c.drawLine(W + (cos(ang) * r0).toFloat() - 60f, 60f + (sin(ang) * r0).toFloat(), W + (cos(ang) * r1).toFloat() - 60f, 60f + (sin(ang) * r1).toFloat(), p)
        }
        p.style = Paint.Style.FILL
        // Kata REWIND besar hanya garis tepi, tegak di tepi kiri.
        val out = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 300f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.argb(26, 255, 255, 255) }
        c.save(); c.rotate(-90f, 0f, 0f); c.drawText("REWIND ${d.year}", -1900f, 270f, out); c.restore()

        val pad = 72f
        // ---- Kepala.
        drawLogo(c, pad + 30f, 126f, 30f, th)
        text(c, "AOTO REWIND", pad + 82f, 100f, 40f, Color.WHITE, true, 800, spacing = 8f)
        text(c, "Setahun bersama musikmu", pad + 82f, 140f, 28f, Color.argb(170, 255, 255, 255), false, 800)
        gradText(c, "${d.year}", pad, 440f, 330f, th.a, th.b)

        // ---- Akun.
        val ay = 520f
        val ar = 84f
        ring(c, pad + ar, ay + ar, ar + 10f, th)
        circleBitmap(c, avatar, pad + ar, ay + ar, ar, Color.argb(60, 255, 255, 255), (name ?: "A").take(1).uppercase())
        text(c, name ?: "Pendengar Aoto", pad + ar * 2 + 40f, ay + 60f, 64f, Color.WHITE, true, 700)
        text(c, if (!username.isNullOrBlank()) "@$username" else "pendengar setia", pad + ar * 2 + 40f, ay + 122f, 34f, Color.argb(180, 255, 255, 255), false, 700)

        // ---- Kartu kepribadian.
        val py = 740f
        val ph = 420f
        glass(c, pad, py, W - pad, py + ph, 56f, th)
        text(c, "KEPRIBADIAN DENGARMU", pad + 48f, py + 78f, 28f, Color.argb(200, 255, 255, 255), true, 600, spacing = 5f)
        gradText(c, d.persona.name, pad + 48f, py + 190f, 96f, th.a, th.b, maxW = 560f)
        paragraph(c, d.persona.tagline, pad + 48f, py + 220f, 36f, Color.argb(225, 255, 255, 255), 560, 3)
        var cx = pad + 48f
        d.persona.traits.take(3).forEach { t ->
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 28f; typeface = Typeface.DEFAULT_BOLD }
            val tw = tp.measureText(t) + 44f
            if (cx + tw <= W - pad - 48f) {
                p.color = withAlpha(th.a, 70); c.drawRoundRect(RectF(cx, py + ph - 92f, cx + tw, py + ph - 38f), 27f, 27f, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = withAlpha(th.a, 200); c.drawRoundRect(RectF(cx, py + ph - 92f, cx + tw, py + ph - 38f), 27f, 27f, p); p.style = Paint.Style.FILL
                tp.color = Color.WHITE; c.drawText(t, cx + 22f, py + ph - 55f, tp)
                cx += tw + 12f
            }
        }
        // Lambang kepribadian di kanan kartu.
        val ex = W - pad - 190f
        val ey = py + 200f
        p.shader = RadialGradient(ex, ey, 200f, withAlpha(th.a, 150), Color.TRANSPARENT, Shader.TileMode.CLAMP); c.drawCircle(ex, ey, 200f, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = withAlpha(th.b, 200); c.drawCircle(ex, ey, 132f, p)
        p.strokeWidth = 2f; p.color = Color.argb(90, 255, 255, 255); c.drawCircle(ex, ey, 160f, p); p.style = Paint.Style.FILL
        val ep = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 150f; textAlign = Paint.Align.CENTER }
        c.drawText(th.emoji, ex, ey + 52f, ep)

        // ---- Angka utama.
        val sy = 1220f
        val stats = listOf(minutes to "menit mendengarkan", "${d.uniqueSongs}" to "lagu berbeda", "${d.uniqueArtists}" to "artis berbeda")
        val colW = (W - pad * 2) / 3f
        stats.forEachIndexed { i, (v, l) ->
            val x = pad + colW * i
            gradText(c, v, x, sy + 90f, if (v.length > 5) 76f else 92f, th.a, th.b, maxW = colW - 14f)
            paragraph(c, l, x, sy + 110f, 28f, Color.argb(190, 255, 255, 255), (colW - 14f).toInt(), 2)
        }
        val facts = listOf("${d.activeDays} hari aktif", "streak ${d.bestRun} hari", d.busiestDay?.let { "terpadat ${it.dayOfMonth}/${it.monthValue}" } ?: "")
        var fx = pad
        facts.filter { it.isNotBlank() }.forEach { t ->
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 28f; typeface = Typeface.DEFAULT_BOLD; color = Color.WHITE }
            val tw = tp.measureText(t) + 40f
            p.color = Color.argb(34, 255, 255, 255); c.drawRoundRect(RectF(fx, sy + 188f, fx + tw, sy + 238f), 25f, 25f, p)
            c.drawText(t, fx + 20f, sy + 222f, tp); fx += tw + 12f
        }

        // ---- Lagu #1 di atas piringan hitam, lalu 4 lagu berikutnya.
        val ty = 1500f
        val cs = 250f
        val vx = pad + cs * 0.62f + cs / 2f
        val vy = ty + cs / 2f
        p.color = 0xFF0C0C10.toInt(); c.drawCircle(vx, vy, cs / 2f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2f
        for (r in 30..120 step 10) { p.color = Color.argb(if (r % 20 == 0) 38 else 20, 255, 255, 255); c.drawCircle(vx, vy, r.toFloat(), p) }
        p.style = Paint.Style.FILL; p.shader = LinearGradient(vx - 40f, vy - 40f, vx + 40f, vy + 40f, th.a, th.b, Shader.TileMode.CLAMP); c.drawCircle(vx, vy, 40f, p); p.shader = null
        p.color = 0xFF0B0720.toInt(); c.drawCircle(vx, vy, 7f, p)
        val coverRect = RectF(pad, ty, pad + cs, ty + cs)
        p.color = Color.argb(60, 255, 255, 255); c.drawRoundRect(RectF(coverRect.left - 4f, coverRect.top - 4f, coverRect.right + 4f, coverRect.bottom + 4f), 34f, 34f, p)
        roundedBitmap(c, covers.getOrNull(0), coverRect, 30f, withAlpha(th.a, 90))
        val s1 = d.songs.firstOrNull()
        val tx = pad + cs + cs * 0.62f + 40f
        val tw2 = (W - pad - tx).toInt()
        text(c, "LAGU #1", tx, ty + 34f, 26f, th.a, true, tw2, spacing = 5f)
        paragraph(c, s1?.title ?: "-", tx, ty + 46f, 44f, Color.WHITE, tw2, 2, bold = true)
        text(c, listOfNotNull(s1?.artist?.takeIf { it.isNotBlank() }, s1?.let { "${it.plays}x diputar" }).joinToString(" · "), tx, ty + 168f, 28f, Color.argb(190, 255, 255, 255), false, tw2)
        d.songs.drop(1).take(3).forEachIndexed { i, s ->
            text(c, "${i + 2}  ${s.title}", tx, ty + 214f + i * 40f, 28f, Color.argb(165, 255, 255, 255), false, tw2)
        }

        // ---- Artis teratas dengan foto.
        val ry = 1790f
        val n = d.artists.take(5).size
        if (n > 0) {
            val r0 = 50f
            val step = (W - pad * 2) / n
            for (i in 0 until n) {
                val x = pad + step * (i + 0.5f)
                val rr = if (i == 0) r0 + 8f else r0 - 2f
                if (i == 0) ring(c, x, ry, rr + 6f, th)
                circleBitmap(c, photos.getOrNull(i), x, ry, rr, Color.argb(60, 255, 255, 255), d.artists[i].name.take(1).uppercase())
                val nm = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 22f; typeface = Typeface.DEFAULT_BOLD; color = Color.WHITE; textAlign = Paint.Align.CENTER }
                c.drawText(TextUtils.ellipsize(d.artists[i].name, nm, r0 * 2f + 10f, TextUtils.TruncateAt.END).toString(), x, ry + rr + 32f, nm)
            }
            text(c, "ARTIS TERATAS", W - pad - 250f, 1706f, 22f, Color.argb(160, 255, 255, 255), true, 250, spacing = 4f, right = true)
        }
        text(c, "aoto · rewind ${d.year}", pad, H - 30f, 24f, Color.argb(120, 255, 255, 255), false, 700)
        return bmp
    }

    // ---------------------------------------------------------------- penolong gambar
    private fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) * (1 - t) + Color.red(b) * t).toInt(), (Color.green(a) * (1 - t) + Color.green(b) * t).toInt(), (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt()
    )
    private fun withAlpha(c: Int, a: Int): Int = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))

    private fun text(c: Canvas, s: String, x: Float, baseline: Float, size: Float, color: Int, bold: Boolean, maxW: Int, spacing: Float = 0f, right: Boolean = false) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT; letterSpacing = spacing / size }
        val w0 = tp.measureText(s)
        if (w0 > maxW) tp.textSize = size * (maxW / w0).coerceIn(0.72f, 1f)
        val t = TextUtils.ellipsize(s, tp, maxW.toFloat(), TextUtils.TruncateAt.END).toString()
        val dx = if (right) x + maxW - tp.measureText(t) else x
        c.drawText(t, dx, baseline, tp)
    }

    private fun gradText(c: Canvas, s: String, x: Float, baseline: Float, size: Float, a: Int, b: Int, maxW: Float = 900f) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        while (tp.measureText(s) > maxW && tp.textSize > 30f) tp.textSize -= 3f
        tp.shader = LinearGradient(x, baseline - size, x + tp.measureText(s), baseline, a, b, Shader.TileMode.CLAMP)
        c.drawText(s, x, baseline, tp)
    }

    private fun paragraph(c: Canvas, s: String, x: Float, top: Float, size: Float, color: Int, width: Int, lines: Int, bold: Boolean = false) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
        val l = StaticLayout.Builder.obtain(s, 0, s.length, tp, width).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.08f).build()
        c.save(); c.translate(x, top); l.draw(c); c.restore()
    }

    private fun glass(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, th: Theme) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(l, t, r, b, withAlpha(th.a, 60), withAlpha(th.b, 28), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(l, t, r, b), rad, rad, p)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = Color.argb(70, 255, 255, 255)
        c.drawRoundRect(RectF(l, t, r, b), rad, rad, p)
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, r: Float, th: Theme) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE; p.strokeWidth = 8f
        p.shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, th.a, th.b, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
    }

    private fun circleBitmap(c: Canvas, bm: Bitmap?, cx: Float, cy: Float, r: Float, fallback: Int, letter: String) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = fallback; c.drawCircle(cx, cy, r, p)
        if (bm == null) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = r * 0.95f; color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
            c.drawText(letter, cx, cy + r * 0.33f, tp); return
        }
        val path = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        c.save(); c.clipPath(path)
        c.drawBitmap(bm, centerCrop(bm), RectF(cx - r, cy - r, cx + r, cy + r), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        c.restore()
    }

    private fun roundedBitmap(c: Canvas, bm: Bitmap?, rect: RectF, rad: Float, fallback: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = fallback; c.drawRoundRect(rect, rad, rad, p)
        if (bm == null) return
        val path = Path().apply { addRoundRect(rect, rad, rad, Path.Direction.CW) }
        c.save(); c.clipPath(path)
        c.drawBitmap(bm, centerCrop(bm), rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        c.restore()
    }

    private fun centerCrop(bm: Bitmap): Rect {
        val s = minOf(bm.width, bm.height)
        val x = (bm.width - s) / 2
        val y = (bm.height - s) / 2
        return Rect(x, y, x + s, y + s)
    }

    private fun drawLogo(c: Canvas, cx: Float, cy: Float, r: Float, th: Theme) {
        // Hanya huruf A + cincin, tanpa lingkaran latar.
        AotoMark.draw(c, cx, cy, r * 2.5f, Color.WHITE, th.b)
    }
}
