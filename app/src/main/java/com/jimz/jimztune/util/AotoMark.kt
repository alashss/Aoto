package com.jimz.jimztune.util

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

/**
 * Lambang Aoto untuk poster: hanya huruf A dengan garis gelombangnya (tanpa cincin dan tanpa latar), sama dengan yang
 * ada di ikon aplikasi. Koordinat asli ada di kotak 512; [height] adalah tinggi huruf A di kanvas.
 */
object AotoMark {
    const val ORANGE = 0xFFF97316.toInt()

    private val aPath = Path().apply { moveTo(168f, 352f); lineTo(256f, 148f); lineTo(344f, 352f) }
    private val wavePath = Path().apply {
        moveTo(195f, 292f); cubicTo(215f, 252f, 235f, 252f, 256f, 292f); cubicTo(277f, 332f, 297f, 332f, 317f, 292f)
    }

    /** Menggambar tanda dengan titik tengahnya di ([cx], [cy]). [ink] = warna huruf, [wave] = warna garis gelombang. */
    fun draw(c: Canvas, cx: Float, cy: Float, height: Float, ink: Int = 0xFFFFFFFF.toInt(), wave: Int = ORANGE, alpha: Int = 255, ring: Boolean = true) {
        // Tinggi total lambang (termasuk cincin) = height. Tanpa latar: hanya huruf A, gelombang, dan cincin.
        val k = height / (if (ring) 360f else 230f)
        c.save()
        c.translate(cx - 256f * k, cy - (if (ring) 256f else 250f) * k)
        c.scale(k, k)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        if (ring) {
            p.color = ink; p.alpha = alpha; p.strokeWidth = 22f
            c.drawArc(86f, 86f, 426f, 426f, 0f, 270f, false, p)
            p.alpha = (alpha * 0.35f).toInt(); p.strokeWidth = 4f
            c.drawArc(120f, 120f, 392f, 392f, 0f, 270f, false, p)
            p.color = wave; p.alpha = (alpha * 0.9f).toInt(); p.strokeWidth = 10f
            c.drawPath(Path().apply { moveTo(430f, 214f); quadTo(448f, 256f, 430f, 298f) }, p)
            p.alpha = (alpha * 0.5f).toInt()
            c.drawPath(Path().apply { moveTo(456f, 192f); quadTo(488f, 256f, 456f, 320f) }, p)
        }
        p.color = ink; p.alpha = alpha; p.strokeWidth = 26f
        c.drawPath(aPath, p)
        p.color = wave; p.alpha = alpha; p.strokeWidth = 14f
        c.drawPath(wavePath, p)
        c.restore()
    }
}
