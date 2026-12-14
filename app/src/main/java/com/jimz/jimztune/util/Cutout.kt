package com.jimz.jimztune.util

import android.graphics.Bitmap
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Memotong orang dari foto (segmentasi subjek ML Kit, berjalan di HP lewat Google Play Services). Null kalau gagal. */
object Cutout {
    suspend fun person(src: Bitmap): Bitmap? = suspendCancellableCoroutine { cont ->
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
}
