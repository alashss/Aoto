package com.jimz.jimztune.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** Memotong orang dari foto (segmentasi subjek ML Kit, berjalan di HP lewat Google Play Services). Null kalau gagal. */
object Cutout {
    suspend fun person(src: Bitmap): Bitmap? {
        val raw = detect(src) ?: return null
        return withContext(Dispatchers.Default) { try { refine(raw) } catch (_: Throwable) { raw } }
    }

    private suspend fun detect(src: Bitmap): Bitmap? = suspendCancellableCoroutine { cont ->
        try {
            val seg = com.google.mlkit.vision.segmentation.subject.SubjectSegmentation.getClient(
                com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions.Builder().enableForegroundBitmap().build()
            )
            seg.process(com.google.mlkit.vision.common.InputImage.fromBitmap(src, 0))
                .addOnSuccessListener { if (cont.isActive) cont.resume(it.foregroundBitmap) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        } catch (_: Throwable) {
            if (cont.isActive) cont.resume(null)
        }
    }

    /**
     * Merapikan tepi potongan: tepi bergerigi dihaluskan (blur alfa), lalu dikontraskan dan sedikit digeser ke dalam
     * supaya tidak ada pinggiran latar yang terbawa. Hasilnya tepi lembut dan bersih.
     */
    private fun refine(cut: Bitmap): Bitmap {
        val w = cut.width; val h = cut.height
        val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(mask).drawBitmap(cut.extractAlpha(), 0f, 0f, Paint().apply { color = 0xFFFFFFFF.toInt() })
        val small = Bitmap.createScaledBitmap(mask, maxOf(8, w / 5), maxOf(8, h / 5), true)
        val soft = Bitmap.createScaledBitmap(small, w, h, true)
        val tight = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cm = ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 2.6f, -0.95f))
        Canvas(tight).drawBitmap(soft, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) })
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawBitmap(cut, 0f, 0f, null)
        c.drawBitmap(tight, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        return out
    }
}
