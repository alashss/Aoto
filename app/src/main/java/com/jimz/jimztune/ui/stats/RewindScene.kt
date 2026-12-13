package com.jimz.jimztune.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.ui.components.FullDialog
import com.jimz.jimztune.util.AotoMark
import com.jimz.jimztune.util.Perf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Adegan pembuka Rewind layar penuh (±4,6 detik): lambang Aoto menyala dari titik, gelombang kejut memancar,
 * "AOTO REWIND" menyapu masuk, tahun berputar naik seperti mesin slot, lalu warna membanjiri layar dan langsung
 * membuka Rewind. Ketuk untuk melompat.
 */
@Composable
fun RewindScene(year: Int, onDone: () -> Unit) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        com.jimz.jimztune.util.RewindSound.sfx("riser", 0.8f)
        t.animateTo(1f, tween(if (Perf.low) 3400 else 4600, easing = LinearEasing))
        onDone()
    }
    val measurer = rememberTextMeasurer()
    FullDialog(onClose = onDone, extraBottom = 0.dp) { _ ->
        Box(Modifier.fillMaxSize().background(Color(0xFF07040F)).pointerInput(Unit) { detectTapGestures { onDone() } }) {
            Canvas(Modifier.fillMaxSize()) {
                val p = t.value
                val cx = size.width / 2; val cy = size.height * 0.42f
                fun ph(a: Float, b: Float) = ((p - a) / (b - a)).coerceIn(0f, 1f)
                fun ease(x: Float) = 1f - (1f - x) * (1f - x) * (1f - x)

                // Cahaya latar berdenyut
                val glow = ease(ph(0f, 0.3f))
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFFE8115B).copy(alpha = 0.55f * glow), Color(0xFF5B21B6).copy(alpha = 0.25f * glow), Color.Transparent), Offset(cx, cy), size.minDimension * (0.45f + 0.35f * glow)),
                    size.minDimension, Offset(cx, cy)
                )

                // Partikel memancar dari lambang
                val n = if (Perf.low) 18 else 42
                val burst = ph(0.12f, 0.62f)
                for (i in 0 until n) {
                    val a = i * 2f * PI.toFloat() / n + i * 0.37f
                    val speed = 0.35f + (i % 7) * 0.09f
                    val r = size.minDimension * speed * ease(burst) * 1.1f
                    val al = (1f - burst) * 0.9f
                    if (burst > 0f && burst < 1f) drawCircle(
                        if (i % 3 == 0) Color(0xFFFFB020) else if (i % 3 == 1) Color(0xFFEC4899) else Color.White,
                        2f + (i % 4) * 1.6f, Offset(cx + cos(a) * r, cy + sin(a) * r), alpha = al
                    )
                }

                // Gelombang kejut
                for (k in 0..2) {
                    val w = ph(0.15f + k * 0.07f, 0.55f + k * 0.07f)
                    if (w > 0f && w < 1f) drawCircle(Color.White.copy(alpha = (1f - w) * 0.6f), size.minDimension * 0.7f * ease(w), Offset(cx, cy), style = Stroke(3f + 5f * (1f - w)))
                }

                // Lambang: muncul membesar dengan sedikit membal, lalu bernapas
                val m = ph(0.02f, 0.3f)
                val pop = if (m < 1f) ease(m) * 1.08f else 1f + 0.03f * sin((p - 0.3f) * 18f)
                val logoH = size.minDimension * 0.46f * pop
                if (m > 0f) drawContext.canvas.nativeCanvas.let { c ->
                    AotoMark.draw(c, cx, cy, logoH, alpha = (255 * ease(m)).toInt())
                }

                // Teks "AOTO REWIND" menyapu masuk huruf demi huruf
                val tx = ph(0.34f, 0.56f)
                if (tx > 0f) {
                    val word = "AOTO REWIND"
                    val shown = (word.length * ease(tx)).toInt().coerceAtLeast(1)
                    val r = measurer.measure(
                        word.take(shown),
                        TextStyle(color = Color.White.copy(alpha = ease(tx)), fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 7.sp)
                    )
                    drawText(r, topLeft = Offset(cx - r.size.width / 2f, cy + logoH * 0.62f))
                }

                // Tahun berputar seperti mesin slot lalu terkunci
                val ty = ph(0.5f, 0.82f)
                if (ty > 0f) {
                    val locked = ty >= 1f
                    val shown = if (locked) year else (year - 9 + (9 * ease(ty)).toInt()) .coerceAtMost(year)
                    val txt = "$shown"
                    val sc = if (locked) 1f + 0.12f * (1f - ph(0.82f, 0.9f)) else 1f
                    val r = measurer.measure(txt, TextStyle(color = Color.White, fontSize = (size.minDimension * 0.2f / density * sc).sp, fontWeight = FontWeight.Black))
                    drawText(r, topLeft = Offset(cx - r.size.width / 2f, cy + logoH * 0.62f + 56f))
                }

                // Banjir warna menutup adegan → membuka Rewind
                val f = ph(0.86f, 1f)
                if (f > 0f) drawCircle(
                    Brush.linearGradient(listOf(Color(0xFF5B21B6), Color(0xFFE8115B), Color(0xFFFF8A4C))),
                    size.maxDimension * 1.2f * ease(f), Offset(cx, cy)
                )
            }
        }
    }
}
