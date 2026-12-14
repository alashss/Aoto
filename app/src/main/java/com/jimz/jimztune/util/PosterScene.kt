package com.jimz.jimztune.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/** Satu kartu lagu. x,y = titik tengah (0..1), scale = lebar relatif terhadap 0,8 lebar poster, rot = derajat. */
data class Slot(val x: Float, val y: Float, val scale: Float, val rot: Float)

class PosterCard(val bitmap: Bitmap, val slot: Slot)

/** Semua pengaturan yang menentukan satu poster. Dipakai sama persis oleh pratinjau, PNG akhir, dan video Live. */
class PosterSpec(
    val w: Int, val h: Int,
    val photo: Bitmap?, val cutout: Bitmap?, val bgBlur: Bitmap?,
    val filter: Int, val photoScale: Float, val photoDx: Float, val photoDy: Float,
    val bgMode: Int, val bgDim: Float, val bgColor: Int, val accent: Int,
    val cards: List<PosterCard>, val depth: Int,
    val vignette: Float, val grain: Float, val bloom: Float,
    val text: String, val textX: Float, val textY: Float, val textSize: Float, val textColor: Int,
    val motion: Int
)

/** Tata letak kartu otomatis. */
object PosterLayouts {
    val names = listOf("Orbit", "Tumpuk", "Deret", "Kolom", "Kolase", "Satu besar")

    fun arrange(kind: Int, n: Int): List<Slot> {
        if (n <= 0) return emptyList()
        return when (kind) {
            0 -> List(n) { i ->
                val a = (-90.0 + i * 360.0 / n) * PI / 180.0
                Slot(0.5f + 0.30f * kotlin.math.cos(a).toFloat(), 0.5f + 0.34f * kotlin.math.sin(a).toFloat(), if (n == 1) 0.8f else 0.56f, if (i % 2 == 0) -5f else 5f)
            }
            1 -> List(n) { i -> Slot(0.5f + (if (i % 2 == 0) -0.03f else 0.03f), 0.80f - (n - 1 - i) * 0.075f, 0.8f, if (i % 2 == 0) -2f else 2f) }
            2 -> List(n) { i -> Slot((i + 0.5f) / n, 0.86f, (1.1f / n).coerceAtMost(0.8f), 0f) }
            3 -> List(n) { i -> Slot(0.72f, 0.18f + i * (0.64f / maxOf(1, n - 1)).coerceAtMost(0.2f), 0.5f, 3f) }
            4 -> {
                val base = listOf(Slot(0.3f, 0.2f, 0.52f, -6f), Slot(0.72f, 0.34f, 0.52f, 5f), Slot(0.28f, 0.62f, 0.52f, 4f), Slot(0.7f, 0.8f, 0.52f, -5f))
                List(n) { base[it % 4] }
            }
            else -> List(n) { i -> if (i == 0) Slot(0.5f, 0.76f, 0.95f, 0f) else Slot(0.2f + (i - 1) * 0.3f, 0.12f, 0.3f, 0f) }
        }
    }
}

/** Adegan Poster foto. Satu jalur gambar dipakai pratinjau, PNG akhir, dan video Live. Watermark AOTO selalu ada. */
object PosterScene {
    const val CARD_FRAC = 0.8f
    val motions = listOf("Paralaks", "Orbit", "Denyut")

    class Filter(val label: String, val m: FloatArray?)

    val filters = listOf(
        Filter("Asli", null),
        Filter("Hangat", floatArrayOf(1.1f, 0f, 0f, 0f, 12f, 0f, 1.02f, 0f, 0f, 4f, 0f, 0f, 0.86f, 0f, -6f, 0f, 0f, 0f, 1f, 0f)),
        Filter("Dingin", floatArrayOf(0.9f, 0f, 0f, 0f, -4f, 0f, 1f, 0f, 0f, 2f, 0f, 0f, 1.15f, 0f, 12f, 0f, 0f, 0f, 1f, 0f)),
        Filter("Hitam putih", ColorMatrix().apply { setSaturation(0f) }.array),
        Filter("Sinema", floatArrayOf(1.15f, 0f, 0f, 0f, -14f, 0f, 1.05f, 0.1f, 0f, -8f, 0f, 0.1f, 1.2f, 0f, 6f, 0f, 0f, 0f, 1f, 0f)),
        Filter("Pudar", floatArrayOf(0.85f, 0.05f, 0.05f, 0f, 34f, 0.05f, 0.85f, 0.05f, 0f, 34f, 0.05f, 0.05f, 0.85f, 0f, 34f, 0f, 0f, 0f, 1f, 0f)),
        Filter("Vivid", ColorMatrix().apply { setSaturation(1.7f) }.array)
    )

    private val boldFace: android.graphics.Typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)

    /** Blur murah: kecilkan lalu besarkan lagi. [level] makin besar makin kabur. */
    fun blur(src: Bitmap, level: Int = 14): Bitmap {
        val s = Bitmap.createScaledBitmap(src, max(8, src.width / level), max(8, src.height / level), true)
        return Bitmap.createScaledBitmap(s, src.width, src.height, true)
    }

    private val noise: Bitmap by lazy {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val r = java.util.Random(7)
        val px = IntArray(256 * 256) { val v = r.nextInt(256); Color.argb(255, v, v, v) }
        b.setPixels(px, 0, 256, 0, 0, 256, 256)
        b
    }

    private fun layer(c: Canvas, bmp: Bitmap, w: Int, h: Int, scale: Float, dx: Float, dy: Float, p: Paint) {
        val s = max(w.toFloat() / bmp.width, h.toFloat() / bmp.height) * scale
        val m = Matrix().apply { postScale(s, s); postTranslate((w - bmp.width * s) / 2f + dx, (h - bmp.height * s) / 2f + dy) }
        c.drawBitmap(bmp, m, p)
    }

    private const val PAD = 130

    /** Membakar bayangan, cahaya, dan miring 3D ke bitmap kartu (sekali per perubahan), supaya menggambarnya murah dan mulus. */
    fun decorate(card: Bitmap, tilt: Float, shadow: Float, glow: Float, accent: Int, sign: Int): Bitmap {
        val ow = card.width + PAD * 2; val oh = card.height + PAD * 2
        val out = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.translate(ow / 2f, oh / 2f)
        if (kotlin.math.abs(tilt) > 0.5f) {
            val cam = android.graphics.Camera(); val m = Matrix()
            cam.save(); cam.setLocation(0f, 0f, -60f); cam.rotateY(tilt * sign); cam.rotateX(tilt * 0.25f); cam.getMatrix(m); cam.restore()
            c.concat(m)
        }
        val r = RectF(-card.width / 2f, -card.height / 2f, card.width / 2f, card.height / 2f)
        if (glow > 0f) {
            val g = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = (glow * 210).toInt(); maskFilter = android.graphics.BlurMaskFilter(46f, android.graphics.BlurMaskFilter.Blur.NORMAL) }
            c.drawRoundRect(r, 44f, 44f, g)
        }
        if (shadow > 0f) {
            val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; alpha = (shadow * 175).toInt(); maskFilter = android.graphics.BlurMaskFilter(30f, android.graphics.BlurMaskFilter.Blur.NORMAL) }
            c.drawRoundRect(RectF(r.left + 10f, r.top + 26f, r.right - 10f, r.bottom + 26f), 44f, 44f, sh)
        }
        c.drawBitmap(card, r.left, r.top, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** Skala dari bitmap kartu hasil [decorate] ke piksel poster berlebar [w]. */
    fun cardScale(w: Int, slot: Slot): Float = w * CARD_FRAC * slot.scale / CardArt.W

    private fun drawCard(c: Canvas, sp: PosterSpec, cd: PosterCard, i: Int, k: Float, ph: Float?, p: Paint) {
        var dx = 0f; var dy = 0f; var wob = 0f
        if (ph != null) {
            if (sp.motion == 1) { dx = kotlin.math.cos(ph + i * 1.57f) * 42f * k; dy = sin(ph + i * 1.57f) * 30f * k; wob = sin(ph + i) * 2f }
            else { dx = kotlin.math.cos(ph + i * 1.1f) * 10f * k; dy = sin(ph + i * 1.7f) * 16f * k; wob = sin(ph + i) * 1.6f }
        }
        val sc = cardScale(sp.w, cd.slot)
        c.save()
        c.translate(cd.slot.x * sp.w + dx, cd.slot.y * sp.h + dy)
        c.rotate(cd.slot.rot + wob)
        c.scale(sc, sc)
        c.drawBitmap(cd.bitmap, -cd.bitmap.width / 2f, -cd.bitmap.height / 2f, p)
        c.restore()
    }

    fun isBehind(sp: PosterSpec, i: Int) = sp.cutout != null && (sp.depth == 2 || (sp.depth == 0 && i % 2 == 0))

    /** Lapisan 1: latar (foto/gradien/polos) + gelap + cahaya lembut + butiran. */
    fun drawBackground(c: Canvas, sp: PosterSpec, t: Float?) {
        val w = sp.w; val h = sp.h
        val k = w.coerceAtMost(h) / 1080f
        val ph = t?.let { it * 2f * PI.toFloat() }
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val photo = sp.photo
        val fm = filters.getOrNull(sp.filter)?.m
        val bgMove = if (ph != null) sin(ph) * 9f * k else 0f
        val bgZoom = if (ph != null) 1.06f else 1f
        if (photo == null || (sp.cutout != null && sp.bgMode >= 2)) {
            if (sp.bgMode == 3 && photo != null) p.color = sp.bgColor
            else p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), sp.accent, 0xFF0B0B12.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = null; p.color = Color.WHITE
        } else {
            val src = if (sp.cutout != null && sp.bgMode == 1 && sp.bgBlur != null) sp.bgBlur else photo
            if (fm != null) p.colorFilter = ColorMatrixColorFilter(ColorMatrix(fm))
            if (sp.cutout == null) layer(c, src, w, h, sp.photoScale * bgZoom, sp.photoDx * w - bgMove, sp.photoDy * h, p)
            else layer(c, src, w, h, bgZoom, -bgMove, 0f, p)
            p.colorFilter = null
        }
        if (sp.bgDim > 0f) { p.color = Color.BLACK; p.alpha = (sp.bgDim * 255).toInt(); c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.color = Color.WHITE; p.alpha = 255 }
        if (sp.bloom > 0f && photo != null) {
            p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN); p.alpha = (sp.bloom * 110).toInt()
            layer(c, sp.bgBlur ?: photo, w, h, sp.photoScale, sp.photoDx * w, sp.photoDy * h, p)
            p.xfermode = null; p.alpha = 255
        }
        if (sp.grain > 0f) {
            val gp = Paint().apply { shader = android.graphics.BitmapShader(noise, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT); alpha = (sp.grain * 70).toInt(); xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY) }
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), gp)
        }
    }

    /** Lapisan 3: orang hasil potongan (transparan di luar badan). */
    fun drawPerson(c: Canvas, sp: PosterSpec, t: Float?) {
        val cut = sp.cutout ?: return
        val k = sp.w.coerceAtMost(sp.h) / 1080f
        val ph = t?.let { it * 2f * PI.toFloat() }
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val sway = if (ph != null) sin(ph) * 12f * k else 0f
        val pulse = if (ph != null) (if (sp.motion == 2) 1f + 0.03f * sin(ph) else 1f + 0.012f * sin(ph * 2f)) else 1f
        filters.getOrNull(sp.filter)?.m?.let { p.colorFilter = ColorMatrixColorFilter(ColorMatrix(it)) }
        layer(c, cut, sp.w, sp.h, sp.photoScale * pulse, sp.photoDx * sp.w + sway, sp.photoDy * sp.h, p)
    }

    /** Lapisan teratas: vinyet, teks, kilau Live, bayangan bawah, dan watermark AOTO (selalu ada). */
    fun drawOverlay(c: Canvas, sp: PosterSpec, t: Float?) {
        val w = sp.w; val h = sp.h
        val k = w.coerceAtMost(h) / 1080f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (sp.vignette > 0f) {
            p.shader = RadialGradient(w / 2f, h / 2f, maxOf(w, h) * 0.75f, intArrayOf(0x00000000, 0x00000000, ((sp.vignette * 200).toInt() shl 24)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
        }
        if (sp.text.isNotBlank()) {
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sp.textColor; textSize = sp.textSize * k; typeface = boldFace; textAlign = Paint.Align.CENTER
                setShadowLayer(12f * k, 0f, 3f * k, 0x99000000.toInt())
            }
            c.drawText(sp.text.take(40), sp.textX * w, sp.textY * h, tp)
        }
        if (t != null) {
            val ph = t * 2f * PI.toFloat()
            val bx = (t * 1.8f - 0.4f) * w
            p.shader = LinearGradient(bx - 160f * k, 0f, bx + 160f * k, 160f * k, intArrayOf(0x00FFFFFF, 0x33FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
            val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            for (i in 0 until 16) {
                val sx = ((i * 7919) % 1000) / 1000f * w
                val sy = ((i * 104729) % 1000) / 1000f * h * 0.9f
                val tw = (sin(ph * 2f + i * 0.9f) + 1f) / 2f
                val r = (4f + (i % 4) * 3f) * k * tw
                st.alpha = (tw * 220).toInt()
                c.drawRect(sx - r, sy - r * 0.18f, sx + r, sy + r * 0.18f, st)
                c.drawRect(sx - r * 0.18f, sy - r, sx + r * 0.18f, sy + r, st)
            }
        }
        p.shader = LinearGradient(0f, h - 260f * k, 0f, h.toFloat(), 0x00000000, 0xAA000000.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, h - 260f * k, w.toFloat(), h.toFloat(), p); p.shader = null
        watermark(c, w, h)
    }

    /** Menggambar satu bingkai utuh. [t] 0..1 (periodik) untuk Live; null untuk gambar diam. */
    fun draw(c: Canvas, sp: PosterSpec, t: Float?) {
        val k = sp.w.coerceAtMost(sp.h) / 1080f
        val ph = t?.let { it * 2f * PI.toFloat() }
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        drawBackground(c, sp, t)
        sp.cards.forEachIndexed { i, cd -> if (isBehind(sp, i)) drawCard(c, sp, cd, i, k, ph, p) }
        drawPerson(c, sp, t)
        sp.cards.forEachIndexed { i, cd -> if (!isBehind(sp, i)) drawCard(c, sp, cd, i, k, ph, p) }
        drawOverlay(c, sp, t)
    }

    /** Watermark AOTO di tengah bawah. Selalu digambar, tidak bisa dimatikan. */
    fun watermark(c: Canvas, w: Int, h: Int) {
        val k = w.coerceAtMost(h) / 1080f
        AotoMark.draw(c, w / 2f, h - 118f * k, 66f * k, Color.WHITE, AotoMark.ORANGE, 245)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; alpha = 235; textSize = 34f * k; typeface = boldFace; textAlign = Paint.Align.CENTER; letterSpacing = 0.32f
            setShadowLayer(8f * k, 0f, 2f * k, 0x88000000.toInt())
        }
        c.drawText("AOTO", w / 2f, h - 48f * k, tp)
    }

    fun still(sp: PosterSpec): Bitmap {
        val b = Bitmap.createBitmap(sp.w, sp.h, Bitmap.Config.ARGB_8888)
        draw(Canvas(b), sp, null)
        return b
    }

    /** Merekam video MP4 pendek (H.264) yang bisa diulang mulus. [make] membuat spec untuk ukuran video. */
    suspend fun live(context: Context, w: Int, h: Int, make: (Int, Int) -> PosterSpec, onProgress: (Float) -> Unit): File? {
        val fps = 30
        val sp = make(w, h)
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val out = File(dir, "aoto_live_${System.currentTimeMillis()}.mp4")
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var started = false
        try {
            val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = codec.createInputSurface()
            codec.start()
            muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var track = -1
            val info = MediaCodec.BufferInfo()
            fun drain(end: Boolean) {
                val enc = codec ?: return
                while (true) {
                    val idx = enc.dequeueOutputBuffer(info, if (end) 10_000L else 0L)
                    when {
                        idx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!end) return
                        idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { track = muxer!!.addTrack(enc.outputFormat); muxer!!.start(); started = true }
                        idx >= 0 -> {
                            val buf = enc.getOutputBuffer(idx)
                            if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                            if (info.size > 0 && started && buf != null) {
                                buf.position(info.offset); buf.limit(info.offset + info.size)
                                muxer!!.writeSampleData(track, buf, info)
                            }
                            enc.releaseOutputBuffer(idx, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                        }
                    }
                }
            }
            // Waktu gerak mengikuti jam asli (bukan hitungan bingkai), jadi kalau HP lambat gerakannya tetap benar,
            // hanya kurang rapat. Cap waktu Surface = jam sistem, jadi durasi video juga persis.
            val dur = 3200L
            val start = android.os.SystemClock.elapsedRealtime()
            while (true) {
                val t0 = android.os.SystemClock.elapsedRealtime()
                val el = t0 - start
                if (el >= dur) break
                val canvas = surface.lockCanvas(null)
                draw(canvas, sp, el / dur.toFloat())
                surface.unlockCanvasAndPost(canvas)
                drain(false)
                onProgress(el / dur.toFloat())
                val spent = android.os.SystemClock.elapsedRealtime() - t0
                if (spent < 1000L / fps) delay(1000L / fps - spent)
            }
            codec.signalEndOfInputStream()
            drain(true)
            surface.release()
            return if (started) out else null
        } catch (_: Throwable) {
            return null
        } finally {
            try { codec?.stop() } catch (_: Throwable) {}
            try { codec?.release() } catch (_: Throwable) {}
            try { if (started) muxer?.stop() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
        }
    }

    fun shareVideo(context: Context, f: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", f)
            val send = Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, "Bagikan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Tidak bisa membagikan video", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun saveVideo(context: Context, f: File): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val v = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, f.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Aoto")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val r = context.contentResolver
            val uri = r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v) ?: return false
            val os = r.openOutputStream(uri) ?: return false
            os.use { o -> f.inputStream().use { it.copyTo(o) } }
            v.clear(); v.put(MediaStore.Video.Media.IS_PENDING, 0); r.update(uri, v, null, null)
            true
        } catch (_: Exception) { false }
    }
}
