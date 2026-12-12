package com.jimz.jimztune.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.Dp

/**
 * Deteksi HP berspesifikasi rendah. Di HP seperti ini efek berat (blur, animasi bertumpuk) dikurangi
 * supaya aplikasi tetap lancar. Dihitung sekali saat aplikasi dibuka.
 */
object Perf {
    @Volatile var low: Boolean = false
        private set

    fun init(context: Context) {
        low = try {
            val am = context.getSystemService(ActivityManager::class.java)
            am.isLowRamDevice || am.memoryClass <= 192 || (Build.VERSION.SDK_INT < 29 && Runtime.getRuntime().availableProcessors() <= 4)
        } catch (_: Exception) { false }
    }

    /** Pengali durasi animasi: 1 normal, lebih pendek di HP rendah. */
    val speed: Float get() = if (low) 0.7f else 1f
}

/** Blur yang dilewati di HP rendah (blur besar paling berat bagi GPU lemah). */
fun Modifier.softBlur(radius: Dp, edge: BlurredEdgeTreatment = BlurredEdgeTreatment.Rectangle): Modifier =
    if (Perf.low) this else this.blur(radius, edge)
