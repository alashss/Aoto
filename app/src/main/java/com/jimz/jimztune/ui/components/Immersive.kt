package com.jimz.jimztune.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private fun Context.activity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

/**
 * Menyembunyikan bilah navigasi HP selama layar ini tampil (karaoke, mode mobil, mode lirik, dst). Bilah muncul sementara
 * kalau pengguna menggesernya dari tepi layar, lalu hilang lagi sendiri, seperti saat menonton video.
 * Bekerja di jendela Dialog maupun jendela Activity.
 */
@Composable
fun ImmersiveEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: view.context.activity()?.window
        if (window == null) return@DisposableEffect onDispose { }
        val c = WindowCompat.getInsetsController(window, view)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(WindowInsetsCompat.Type.navigationBars())
        onDispose { c.show(WindowInsetsCompat.Type.navigationBars()) }
    }
}
