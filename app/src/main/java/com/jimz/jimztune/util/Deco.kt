package com.jimz.jimztune.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hiasan ilustrasi untuk latar widget dan Dynamic Island: blok piksel ala game kotak, piringan vinil, gelombang suara,
 * bintang, matahari retro, kelopak, dan motif berlian. Digambar di dalam sudut membulat, tanpa gambar tambahan.
 */
object Deco {
    const val NONE = 0; const val PIXEL = 1; const val VINYL = 2; const val WAVES = 3; const val STARS = 4
    const val RETRO = 5; const val PETALS = 6; const val DIAMONDS = 7

    private fun rnd(i: Int): Float { val x = sin(i * 12.9898f) * 43758.547f; return x - Math.floor(x.toDouble()).toFloat() }

    fun draw(c: Canvas, kind: Int, w: Float, h: Float, radius: Float, light: Boolean = false) {
        if (kind == NONE) return
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val ink = if (light) Color.BLACK else Color.WHITE
        when (kind) {
            PIXEL -> {
                // Tanah ala dunia balok: rumput di atas, tanah dan batu di bawah, awan kotak di langit.
                val b = h / 7f
                val rows = 2
                for (r in 0 until rows) {
                    var x = 0f; var i = 0
                    while (x < w) {
                        val y = h - (r + 1) * b
                        p.color = if (r == 1) (if ((i + r) % 2 == 0) 0xFF5FA83C.toInt() else 0xFF4E9330.toInt()) else (if (rnd(i * 3 + r) > 0.5f) 0xFF8B5A2B.toInt() else 0xFF7A4B22.toInt())
                        c.drawRect(x, y, x + b, y + b, p)
                        p.color = Color.argb(40, 0, 0, 0); p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f
                        c.drawRect(x, y, x + b, y + b, p); p.style = Paint.Style.FILL
                        x += b; i++
                    }
                }
                p.color = Color.argb(if (light) 90 else 70, 255, 255, 255)
                var cx = w * 0.12f
                for (k in 0 until 2) { c.drawRect(cx, h * 0.12f, cx + b * 2.4f, h * 0.12f + b * 0.8f, p); c.drawRect(cx + b * 0.6f, h * 0.12f - b * 0.5f, cx + b * 1.8f, h * 0.12f, p); cx += w * 0.5f }
            }
            VINYL -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f
                val cx = w * 0.88f; val cy = h * 0.5f
                var r = h * 0.2f; var i = 0
                while (r < w * 0.9f) { p.color = Color.argb(if (i % 4 == 0) 46 else 22, Color.red(ink), Color.green(ink), Color.blue(ink)); c.drawCircle(cx, cy, r, p); r += h * 0.07f; i++ }
                p.style = Paint.Style.FILL; p.color = Color.argb(34, 255, 255, 255); c.drawCircle(cx, cy, h * 0.14f, p)
            }
            WAVES -> {
                p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
                for (k in 0 until 4) {
                    p.strokeWidth = h * 0.02f + k * 1.2f
                    p.color = Color.argb(60 - k * 11, Color.red(ink), Color.green(ink), Color.blue(ink))
                    val path = Path(); val base = h * (0.35f + 0.16f * k)
                    path.moveTo(0f, base)
                    var x = 0f
                    while (x <= w) { path.lineTo(x, base + sin(x / w * 2f * PI.toFloat() * (1.5f + k * 0.4f) + k) * h * 0.11f); x += w / 60f }
                    c.drawPath(path, p)
                }
            }
            STARS -> {
                for (i in 0 until 26) {
                    val x = rnd(i) * w; val y = rnd(i + 99) * h; val s = 1.2f + rnd(i + 7) * 3.2f
                    p.color = Color.argb((90 + rnd(i + 3) * 150).toInt(), 255, 255, 255)
                    if (i % 5 == 0) { // bintang berkilau 4 sudut
                        val q = Path().apply { moveTo(x, y - s * 3); quadTo(x, y, x + s * 3, y); quadTo(x, y, x, y + s * 3); quadTo(x, y, x - s * 3, y); quadTo(x, y, x, y - s * 3) }
                        c.drawPath(q, p)
                    } else c.drawCircle(x, y, s, p)
                }
            }
            RETRO -> {
                // Matahari bergaris di atas kisi perspektif
                val sc = w * 0.78f; val sr = h * 0.42f
                p.shader = LinearGradient(0f, h * 0.1f, 0f, h * 0.7f, 0xCCFFD34D.toInt(), 0xCCFF3D8B.toInt(), Shader.TileMode.CLAMP)
                c.drawCircle(sc, h * 0.52f, sr, p); p.shader = null
                p.color = Color.argb(215, 24, 6, 48)
                for (i in 0 until 4) c.drawRect(sc - sr, h * (0.5f + i * 0.09f), sc + sr, h * (0.5f + i * 0.09f) + h * 0.016f * (i + 1), p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = Color.argb(90, 255, 110, 220)
                val hz = h * 0.72f
                var y = hz; var step = h * 0.03f
                while (y < h) { c.drawLine(0f, y, w, y, p); y += step; step *= 1.35f }
                for (i in -8..8) c.drawLine(w / 2f + i * w * 0.02f, hz, w / 2f + i * w * 0.2f, h, p)
            }
            PETALS -> {
                for (i in 0 until 14) {
                    val x = rnd(i + 5) * w; val y = rnd(i + 55) * h; val s = h * (0.05f + rnd(i) * 0.08f)
                    p.color = Color.argb(if (light) 120 else 70, 255, 170, 200)
                    c.save(); c.rotate(rnd(i + 20) * 360f, x, y)
                    c.drawOval(RectF(x - s, y - s * 0.55f, x + s, y + s * 0.55f), p)
                    c.restore()
                }
            }
            DIAMONDS -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f
                p.color = Color.argb(if (light) 36 else 30, Color.red(ink), Color.green(ink), Color.blue(ink))
                val s = h * 0.5f
                var x = -s
                while (x < w + s) {
                    c.drawLine(x, 0f, x + s, h, p); c.drawLine(x + s, 0f, x, h, p)
                    x += s
                }
            }
        }
        c.restore()
    }
}
