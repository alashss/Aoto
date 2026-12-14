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

/** Satu kartu lagu di atas foto. x,y = titik tengah (0..1 dari lebar/tinggi), scale = lebar kartu relatif 0,8 lebar poster. */
data class PosterCard(val bitmap: Bitmap, val x: Float, val y: Float, val scale: Float, val rot: Float)

/** Adegan Poster foto. Satu jalur gambar dipakai pratinjau hasil, PNG akhir, dan video live. Watermark AOTO selalu ada. */
object PosterScene {
    const val CARD_FRAC = 0.8f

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

    private val star = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    /** Versi blur murah: kecilkan lalu besarkan lagi. */
    fun softGlow(src: Bitmap): Bitmap {
        val s = Bitmap.createScaledBitmap(src, max(8, src.width / 14), max(8, src.height / 14), true)
        return Bitmap.createScaledBitmap(s, src.width, src.height, true)
    }

    /**
     * Menggambar satu bingkai. [t] 0..1 untuk video (gerak kamera pelan, kartu melayang, kilau); null untuk gambar diam.
     */
    fun draw(
        c: Canvas, w: Int, h: Int, photo: Bitmap?, glow: Bitmap?, filter: Int, accent: Int,
        cards: List<PosterCard>, t: Float?
    ) {
        val k = w / 1080f
        val zoom = if (t != null) 1.04f + 0.07f * t else 1f
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (photo == null) {
            p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), accent, 0xFF0B0B12.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
        } else {
            val s = max(w.toFloat() / photo.width, h.toFloat() / photo.height) * zoom
            val m = Matrix().apply { postScale(s, s); postTranslate((w - photo.width * s) / 2f, (h - photo.height * s) / 2f) }
            filters.getOrNull(filter)?.m?.let { p.colorFilter = ColorMatrixColorFilter(ColorMatrix(it)) }
            c.drawBitmap(photo, m, p)
            p.colorFilter = null
            if (glow != null) {
                p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN); p.alpha = 70
                c.drawBitmap(glow, m, p)
                p.xfermode = null; p.alpha = 255
            }
        }
        // vinyet
        p.shader = RadialGradient(w / 2f, h / 2f, h * 0.75f, intArrayOf(0x00000000, 0x00000000, 0x88000000.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
        // bayangan bawah untuk watermark
        p.shader = LinearGradient(0f, h - 260f * k, 0f, h.toFloat(), 0x00000000, 0xAA000000.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, h - 260f * k, w.toFloat(), h.toFloat(), p); p.shader = null

        // kartu melayang
        cards.forEachIndexed { i, cd ->
            val ph = (t ?: 0.25f) * 2f * PI.toFloat()
            val bob = if (t != null) sin(ph + i * 1.7f) * 9f * k else 0f
            val wob = if (t != null) sin(ph * 1f + i) * 1.1f else 0f
            val tw = w * CARD_FRAC * cd.scale
            val sc = tw / cd.bitmap.width
            val th = cd.bitmap.height * sc
            c.save()
            c.translate(cd.x * w, cd.y * h + bob)
            c.rotate(cd.rot + wob)
            // bayangan lembut
            val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000; maskFilter = android.graphics.BlurMaskFilter(26f * k, android.graphics.BlurMaskFilter.Blur.NORMAL) }
            c.drawRoundRect(RectF(-tw / 2f + 8f * k, -th / 2f + 22f * k, tw / 2f - 8f * k, th / 2f + 22f * k), 40f * k, 40f * k, sh)
            c.scale(sc, sc)
            c.drawBitmap(cd.bitmap, -cd.bitmap.width / 2f, -cd.bitmap.height / 2f, p)
            c.restore()
        }
        // kilau
        if (t != null) {
            for (i in 0 until 16) {
                val sx = ((i * 7919) % 1000) / 1000f * w
                val sy = ((i * 104729) % 1000) / 1000f * h * 0.85f
                val tw = (sin((t * 2f + i * 0.37f) * 2f * PI.toFloat()) + 1f) / 2f
                val r = (4f + (i % 4) * 3f) * k * tw
                star.alpha = (tw * 220).toInt()
                c.drawRect(sx - r, sy - r * 0.18f, sx + r, sy + r * 0.18f, star)
                c.drawRect(sx - r * 0.18f, sy - r, sx + r * 0.18f, sy + r, star)
            }
        }
        watermark(c, w, h)
    }

    /** Watermark AOTO di tengah bawah. Selalu digambar, tidak bisa dimatikan. */
    fun watermark(c: Canvas, w: Int, h: Int) {
        val k = w / 1080f
        AotoMark.draw(c, w / 2f, h - 118f * k, 66f * k, Color.WHITE, AotoMark.ORANGE, 245)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; alpha = 235; textSize = 34f * k; typeface = boldFace; textAlign = Paint.Align.CENTER; letterSpacing = 0.32f
            setShadowLayer(8f * k, 0f, 2f * k, 0x88000000.toInt())
        }
        c.drawText("AOTO", w / 2f, h - 48f * k, tp)
    }

    private val boldFace: android.graphics.Typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)

    fun still(w: Int, h: Int, photo: Bitmap?, glow: Bitmap?, filter: Int, accent: Int, cards: List<PosterCard>): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        draw(Canvas(b), w, h, photo, glow, filter, accent, cards, null)
        return b
    }

    /** Merekam video MP4 pendek (H.264). Bingkai digambar real-time ke Surface encoder. Mengembalikan berkas atau null. */
    suspend fun live(
        context: Context, photo: Bitmap?, glow: Bitmap?, filter: Int, accent: Int, cards: List<PosterCard>,
        onProgress: (Float) -> Unit
    ): File? {
        val w = 720; val h = 900; val fps = 30; val frames = 96
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val out = File(dir, "aoto_live_${System.currentTimeMillis()}.mp4")
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var started = false
        try {
            val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 5_000_000)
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
            for (f in 0 until frames) {
                val canvas = surface.lockCanvas(null)
                // putaran mulus: t naik lalu turun supaya video bisa diulang tanpa lompatan
                val u = f / (frames - 1f)
                val t = if (u < 0.5f) u * 2f else (1f - u) * 2f
                draw(canvas, w, h, photo, glow, filter, accent, cards, t)
                surface.unlockCanvasAndPost(canvas)
                drain(false)
                onProgress(f / frames.toFloat())
                delay(1000L / fps)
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
