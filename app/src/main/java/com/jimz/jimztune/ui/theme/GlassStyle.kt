package com.jimz.jimztune.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Pengaturan kaca (Setelan -> Gaya kaca). Semua permukaan Liquid Glass membaca nilai ini, jadi geser langsung terlihat di semua layar. */
object GlassStyle {
    private lateinit var prefs: SharedPreferences

    var blur by mutableFloatStateOf(0.70f); private set        // 0..1
    var refraction by mutableFloatStateOf(1.20f); private set  // 0..2
    var reflection by mutableFloatStateOf(0.78f); private set  // 0..1.5
    var rim by mutableFloatStateOf(0.80f); private set         // 0..1.5
    var shadow by mutableFloatStateOf(1.10f); private set      // 0..2

    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        prefs = ctx.applicationContext.getSharedPreferences("jimztune_glass", Context.MODE_PRIVATE)
        blur = prefs.getFloat("blur", 0.70f)
        refraction = prefs.getFloat("refraction", 1.20f)
        reflection = prefs.getFloat("reflection", 0.78f)
        rim = prefs.getFloat("rim", 0.80f)
        shadow = prefs.getFloat("shadow", 1.10f)
    }

    val blurDp: Dp get() = (6f + 34f * blur).dp

    fun updateBlur(v: Float) { blur = v.coerceIn(0f, 1f); put("blur", blur) }
    fun updateRefraction(v: Float) { refraction = v.coerceIn(0f, 2f); put("refraction", refraction) }
    fun updateReflection(v: Float) { reflection = v.coerceIn(0f, 1.5f); put("reflection", reflection) }
    fun updateRim(v: Float) { rim = v.coerceIn(0f, 1.5f); put("rim", rim) }
    fun updateShadow(v: Float) { shadow = v.coerceIn(0f, 2f); put("shadow", shadow) }
    fun reset() { updateBlur(0.70f); updateRefraction(1.20f); updateReflection(0.78f); updateRim(0.80f); updateShadow(1.10f) }

    private fun put(k: String, v: Float) { if (::prefs.isInitialized) prefs.edit().putFloat(k, v).apply() }
}
