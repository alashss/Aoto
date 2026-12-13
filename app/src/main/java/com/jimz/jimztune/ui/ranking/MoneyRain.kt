package com.jimz.jimztune.ui.ranking

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.composed
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import com.jimz.jimztune.util.Perf
import kotlin.math.PI
import kotlin.math.sin

/**
 * Hujan uang: lembaran uang hijau melayang jatuh perlahan sambil berayun dan berputar. Dipakai di dalam kartu
 * Top Donatur (beranda) dan kolom The Big 3 donatur (peringkat); digambar di belakang isi, terpotong di tepi kartu.
 */
fun Modifier.moneyRain(enabled: Boolean = true, count: Int = 14): Modifier =
    if (!enabled) this else composed {
        val n = if (Perf.low) count / 2 else count
        val t by rememberInfiniteTransition(label = "money").animateFloat(
            0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart), label = "t"
        )
        drawBehind {
            val d = density
            for (i in 0 until n) {
                val seed = i * 0.6180339f
                val frac = seed - seed.toInt()
                val speed = 1 + (i % 3)                       // 1..3 putaran per siklus, jadi jatuh pelan tapi tidak serempak
                val s = (11f + (i % 4) * 4f) * d
                val prog = ((frac + t * speed) % 1f)
                val y = prog * (size.height + 2 * s) - s
                val x = ((i * 37 % 100) / 100f) * size.width + sin((t * 2f * PI.toFloat() * (1 + i % 2)) + i) * 14f * d
                val rot = sin(t * 2f * PI.toFloat() + i * 1.7f) * 35f + i * 11f
                val a = (if (prog < 0.12f) prog / 0.12f else if (prog > 0.85f) (1f - prog) / 0.15f else 1f) * 0.55f
                rotate(rot, Offset(x, y)) {
                    val w = s * 1.7f; val h = s
                    val tl = Offset(x - w / 2, y - h / 2)
                    drawRoundRect(Color(0xFF2FA84F).copy(alpha = a), tl, Size(w, h), CornerRadius(3f * d))
                    drawRoundRect(Color(0xFFB8F5C4).copy(alpha = a * 0.8f), Offset(tl.x + 2f * d, tl.y + 2f * d), Size(w - 4f * d, h - 4f * d), CornerRadius(2f * d), style = Stroke(1f * d))
                    drawCircle(Color(0xFFB8F5C4).copy(alpha = a), h * 0.24f, Offset(x, y))
                }
            }
        }
    }

/**
 * Efek Top Dengar: not musik (♪ ♫) melayang naik pelan dari bawah sambil berayun dan memudar, dengan denyut cahaya
 * di dasar kartu seperti equalizer.
 */
fun Modifier.noteRain(enabled: Boolean = true, count: Int = 12): Modifier =
    if (!enabled) this else composed {
        val n = if (Perf.low) count / 2 else count
        val t by rememberInfiniteTransition(label = "notes").animateFloat(
            0f, 1f, infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart), label = "t"
        )
        val paint = androidx.compose.runtime.remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
        drawBehind {
            val d = density
            // Denyut equalizer di dasar
            val bars = 18
            val bw = size.width / bars
            for (b in 0 until bars) {
                val h = (0.35f + 0.65f * kotlin.math.abs(sin(t * 2f * PI.toFloat() * (3 + b % 4) + b))) * size.height * 0.16f
                drawRect(Color(0xFF7DD3FC).copy(alpha = 0.10f), Offset(b * bw + bw * 0.2f, size.height - h), Size(bw * 0.6f, h))
            }
            drawIntoCanvas { c ->
                val nc = c.nativeCanvas
                for (i in 0 until n) {
                    val seed = i * 0.6180339f
                    val frac = seed - seed.toInt()
                    val speed = 1 + (i % 3)
                    val sz = (16f + (i % 4) * 5f) * d
                    val prog = (frac + t * speed) % 1f
                    val y = size.height + sz - prog * (size.height + 2 * sz)
                    val x = ((i * 41 % 100) / 100f) * size.width + sin(t * 2f * PI.toFloat() * (1 + i % 2) + i) * 12f * d
                    val a = (if (prog < 0.15f) prog / 0.15f else if (prog > 0.7f) (1f - prog) / 0.3f else 1f) * 0.5f
                    paint.textSize = sz
                    paint.color = if (i % 2 == 0) 0xFFB3E5FC.toInt() else 0xFFFDE68A.toInt()
                    paint.alpha = (a * 255).toInt()
                    nc.save(); nc.rotate(sin(t * 6f + i) * 14f, x, y)
                    nc.drawText(if (i % 3 == 0) "♫" else "♪", x, y, paint)
                    nc.restore()
                }
            }
        }
    }

/** Bara api: percikan kecil bercahaya naik dari bawah kartu, melengkung ke samping, lalu padam. Dipakai di kartu streak. */
fun Modifier.embers(color: Color, enabled: Boolean = true, count: Int = 18): Modifier =
    if (!enabled) this else composed {
        val n = if (Perf.low) count / 2 else count
        val t by rememberInfiniteTransition(label = "embers").animateFloat(
            0f, 1f, infiniteRepeatable(tween(7_000, easing = LinearEasing), RepeatMode.Restart), label = "t"
        )
        drawBehind {
            val d = density
            for (i in 0 until n) {
                val seed = i * 0.6180339f
                val frac = seed - seed.toInt()
                val prog = (frac + t * (1 + i % 3)) % 1f
                val x = ((i * 53 % 100) / 100f) * size.width + sin(prog * 6f + i) * 18f * d
                val y = size.height * (1.02f - prog * 1.05f)
                val r = (1.5f + (i % 3) * 1.2f) * d * (1f - prog * 0.6f)
                val a = (1f - prog) * 0.8f
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = a), Color.Transparent), Offset(x, y), r * 3f), r * 3f, Offset(x, y))
                drawCircle(Color.White.copy(alpha = a * 0.8f), r * 0.55f, Offset(x, y))
            }
        }
    }
