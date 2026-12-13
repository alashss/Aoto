package com.jimz.jimztune.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.sin

/** Latar ilustrasi untuk poster lirik: Blok, Laut, Senja, Antariksa, Retro, Sakura, Vinil. Digambar penuh di kanvas w x h. */
object SceneArt {
    val NAMES = listOf("Tanpa", "Blok", "Laut", "Senja", "Antariksa", "Retro", "Sakura", "Vinil")

    private fun grad(c: Canvas, w: Float, h: Float, vararg cols: Int) {
        val p = Paint().apply { shader = LinearGradient(0f, 0f, 0f, h, cols, null, Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, w, h, p)
    }

    private fun rnd(i: Int): Float { val x = sin(i * 12.9898f) * 43758.547f; return x - Math.floor(x.toDouble()).toFloat() }

    fun draw(c: Canvas, scene: Int, w: Float, h: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (scene) {
            1 -> { // Blok: langit malam, bintang, bulan kotak, lantai balok
                grad(c, w, h, 0xFF0B1730.toInt(), 0xFF16294D.toInt(), 0xFF1D3560.toInt())
                p.color = Color.WHITE
                for (i in 0 until 50) { p.alpha = (60 + rnd(i + 4) * 190).toInt(); val s = 8f + rnd(i + 9) * 8f; c.drawRect(rnd(i) * w, rnd(i + 70) * h * 0.55f, rnd(i) * w + s, rnd(i + 70) * h * 0.55f + s, p) }
                p.alpha = 255; p.color = 0xFFF1F1D8.toInt(); val m = w * 0.08f
                c.drawRect(w * 0.74f, h * 0.07f, w * 0.74f + m * 2.4f, h * 0.07f + m * 2.4f, p)
                Deco.draw(c, Deco.PIXEL, w, h, 0f)
            }
            2 -> { // Laut
                grad(c, w, h, 0xFF0F6C8C.toInt(), 0xFF073B57.toInt(), 0xFF021726.toInt())
                p.style = Paint.Style.STROKE; p.strokeWidth = 4f
                for (i in 0 until 22) { p.color = Color.argb(70, 255, 255, 255); val r = 10f + rnd(i + 3) * 34f; c.drawCircle(rnd(i) * w, rnd(i + 31) * h, r, p) }
                p.style = Paint.Style.FILL
                for (i in 0 until 6) { // sinar
                    val x0 = w * (0.05f + i * 0.18f)
                    p.shader = LinearGradient(0f, 0f, 0f, h * 0.7f, 0x22AEEFFF, 0x00000000, Shader.TileMode.CLAMP)
                    c.drawPath(Path().apply { moveTo(x0, 0f); lineTo(x0 + w * 0.08f, 0f); lineTo(x0 + w * 0.3f, h * 0.7f); lineTo(x0 + w * 0.1f, h * 0.7f); close() }, p)
                }
                p.shader = null
                Deco.draw(c, Deco.WAVES, w, h, 0f)
            }
            3 -> { // Senja: langit gradasi + matahari + pegunungan berlapis
                grad(c, w, h, 0xFF3A1C71.toInt(), 0xFFB24592.toInt(), 0xFFFF9A6B.toInt())
                p.shader = RadialGradient(w * 0.7f, h * 0.3f, w * 0.5f, 0x66FFD9A0, 0x00FFD9A0, Shader.TileMode.CLAMP); c.drawCircle(w * 0.7f, h * 0.3f, w * 0.5f, p)
                p.shader = null; p.color = 0xFFFFE9B8.toInt(); c.drawCircle(w * 0.7f, h * 0.3f, w * 0.13f, p)
                val cols = intArrayOf(0xFF7B2D8E.toInt(), 0xFF52206E.toInt(), 0xFF2E1450.toInt(), 0xFF1A0B33.toInt())
                val bases = floatArrayOf(0.60f, 0.72f, 0.83f, 0.93f)
                for (k in 0 until 4) {
                    val path = Path().apply {
                        moveTo(0f, h); var x = 0f
                        while (x <= w + 10f) { lineTo(x, h * bases[k] - (sin(x / w * (1.6f + k * 0.4f) * 2f * PI.toFloat() + k * 1.7f) * 0.5f + 0.5f) * h * 0.10f); x += 10f }
                        lineTo(w, h); close()
                    }
                    p.color = cols[k]; c.drawPath(path, p)
                }
            }
            4 -> { // Antariksa
                c.drawColor(0xFF04040C.toInt())
                p.shader = RadialGradient(w * 0.2f, h * 0.15f, w * 0.9f, 0x665B2A86, 0x00000000, Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w, h, p)
                p.shader = RadialGradient(w * 0.9f, h * 0.75f, w * 0.8f, 0x551B4DD1, 0x00000000, Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w, h, p)
                p.shader = null
                Deco.draw(c, Deco.STARS, w, h, 0f)
                val cx = w * 0.82f; val cy = h * 0.16f; val r = w * 0.11f
                p.shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, 0xFFFFB454.toInt(), 0xFFB4452A.toInt(), Shader.TileMode.CLAMP); c.drawCircle(cx, cy, r, p)
                p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 8f; p.color = 0x88A5B4FF.toInt()
                c.drawOval(cx - r * 1.9f, cy - r * 0.35f, cx + r * 1.9f, cy + r * 0.35f, p)
            }
            5 -> { grad(c, w, h, 0xFF2B0B4F.toInt(), 0xFF6A1B7A.toInt(), 0xFF150626.toInt()); Deco.draw(c, Deco.RETRO, w, h, 0f) }
            6 -> { grad(c, w, h, 0xFFFFE6EE.toInt(), 0xFFFFC2D6.toInt()); Deco.draw(c, Deco.PETALS, w, h, 0f, light = true) }
            7 -> { grad(c, w, h, 0xFF1B1B22.toInt(), 0xFF050507.toInt()); Deco.draw(c, Deco.VINYL, w, h, 0f) }
        }
    }
}
