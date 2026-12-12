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
    fun draw(c: Canvas, cx: Float, cy: Float, height: Float, ink: Int = 0xFFFFFFFF.toInt(), wave: Int = ORANGE, alpha: Int = 255) {
        val k = height / 230f
        c.save()
        c.translate(cx - 256f * k, cy - 250f * k)
        c.scale(k, k)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        p.color = ink; p.alpha = alpha; p.strokeWidth = 26f
        c.drawPath(aPath, p)
        p.color = wave; p.alpha = alpha; p.strokeWidth = 14f
        c.drawPath(wavePath, p)
        c.restore()
    }
}
