package com.jimz.jimztune.ui.ranking

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.composed
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
