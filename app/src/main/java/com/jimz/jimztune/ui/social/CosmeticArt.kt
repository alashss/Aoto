package com.jimz.jimztune.ui.social

import com.jimz.jimztune.ui.theme.PackShape

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.data.social.CosmeticsStore
import com.jimz.jimztune.data.social.Equipped
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// ============================================================ warna & util

val GoldLight = Color(0xFFFFE9A0)
val Gold = Color(0xFFE2B007)
val GoldDark = Color(0xFF9A6B00)

fun rarityColor(r: String): Color = when (r) {
    "mythic" -> Color(0xFFFF2D44)
    "legendary" -> Color(0xFFFFC857)
    "epic" -> Color(0xFFC77DFF)
    "rare" -> Color(0xFF4FC3F7)
    else -> Color(0xFF9AA5B1)
}

fun rarityLabel(r: String): String = when (r) {
    "mythic" -> "Owner"
    "legendary" -> "Legendaris"
    "epic" -> "Epik"
    "rare" -> "Langka"
    else -> "Umum"
}

fun kindLabel(k: String): String = when (k) {
    "frame" -> "Bingkai"
    "plate" -> "Plat nama"
    "bubble" -> "Gelembung chat"
    else -> "Efek profil"
}

val CosmeticKinds = listOf("frame", "plate", "effect", "bubble")
val RarityOrder = listOf("mythic", "legendary", "epic", "rare", "common")

private fun rnd(i: Int, k: Int): Float {
    val x = sin(i * 127.1 + k * 311.7) * 43758.5453
    return (x - floor(x)).toFloat()
}

/** Jam animasi 0..1 yang berulang tiap 6 detik. */
@Composable
fun rememberCosmeticClock(): Float {
    val t = rememberInfiniteTransition(label = "cosmetic")
    val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "clock")
    return v
}

private fun DrawScope.star(c: Offset, r: Float, color: Color) {
    val p = Path()
    for (i in 0 until 8) {
        val a = (PI / 4 * i - PI / 2).toFloat()
        val rr = if (i % 2 == 0) r else r * 0.28f
        val x = c.x + cos(a) * rr
        val y = c.y + sin(a) * rr
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color, style = Fill)
}


/** Bintang 4 sudut berkilau dengan halo. */
private fun DrawScope.sparkle(c: Offset, r: Float, color: Color, a: Float = 1f) {
    if (r <= 0.5f || a <= 0.01f) return
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.5f * a), Color.Transparent), c, r * 1.8f), r * 1.8f, c, blendMode = BlendMode.Plus)
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticBezierTo(c.x + r * 0.12f, c.y - r * 0.12f, c.x + r, c.y)
        quadraticBezierTo(c.x + r * 0.12f, c.y + r * 0.12f, c.x, c.y + r)
        quadraticBezierTo(c.x - r * 0.12f, c.y + r * 0.12f, c.x - r, c.y)
        quadraticBezierTo(c.x - r * 0.12f, c.y - r * 0.12f, c.x, c.y - r)
        close()
    }
    drawPath(p, color.copy(alpha = a))
    drawCircle(Color.White.copy(alpha = a), r * 0.16f, c)
}

/** Cincin timbul: bayangan, badan [brush] (boleh berputar sebesar [spin] derajat), kilap tepi atas-kiri dan bayangan sisi dalam. */
private fun DrawScope.glossRing(c: Offset, rr: Float, sw: Float, brush: Brush, spin: Float = 0f) {
    drawCircle(Color.Black.copy(alpha = 0.32f), rr, c, style = Stroke(sw * 1.28f))
    rotate(spin, c) { drawCircle(brush, rr, c, style = Stroke(sw)) }
    val a = Offset(c.x - rr, c.y - rr)
    val b = Offset(c.x + rr, c.y + rr)
    drawCircle(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.85f), Color.Transparent, Color.White.copy(alpha = 0.3f)), a, b), rr + sw * 0.36f, c, style = Stroke(sw * 0.15f))
    drawCircle(Brush.linearGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f)), a, b), rr - sw * 0.36f, c, style = Stroke(sw * 0.2f))
}

/** Permata bulat berkilap. */
private fun DrawScope.gem(c: Offset, r: Float, color: Color) {
    drawCircle(Color.Black.copy(alpha = 0.35f), r * 1.25f, c)
    drawCircle(Brush.radialGradient(listOf(Color.White, color, color.copy(alpha = 0.7f)), Offset(c.x - r * 0.3f, c.y - r * 0.35f), r * 1.4f), r, c)
    drawCircle(Color.White.copy(alpha = 0.85f), r * 0.22f, Offset(c.x - r * 0.35f, c.y - r * 0.38f))
}

/** Bunga sakura 5 kelopak. */
private fun DrawScope.blossom(c: Offset, r: Float, rot: Float, light: Color, dark: Color) {
    for (k in 0 until 5) rotate(rot + k * 72f, c) {
        val p = Path().apply {
            moveTo(c.x, c.y)
            cubicTo(c.x + r * 0.75f, c.y - r * 0.35f, c.x + r * 0.55f, c.y - r * 1.0f, c.x + r * 0.08f, c.y - r)
            lineTo(c.x, c.y - r * 0.86f)
            lineTo(c.x - r * 0.08f, c.y - r)
            cubicTo(c.x - r * 0.55f, c.y - r * 1.0f, c.x - r * 0.75f, c.y - r * 0.35f, c.x, c.y)
            close()
        }
        drawPath(p, Brush.linearGradient(listOf(dark, light), c, Offset(c.x, c.y - r)))
    }
    drawCircle(Color(0xFFFFE066), r * 0.2f, c)
    drawCircle(Color(0xFFFF9F1C), r * 0.08f, Offset(c.x + r * 0.05f, c.y - r * 0.04f))
}

// ============================================================ bingkai foto profil

/**
 * Foto profil dengan bingkai kosmetik. Kalau [userId] diisi, bingkai orang itu dicari otomatis;
 * kalau [equipped] diisi (pratinjau), itu yang dipakai.
 */
@Composable
fun FramedAvatar(size: Dp, userId: String? = null, equipped: Equipped? = null, content: @Composable () -> Unit) {
    if (userId != null && equipped == null) LaunchedEffect(userId) { CosmeticsStore.request(userId) }
    val eq = equipped ?: userId?.let { CosmeticsStore.map[it] }
    val frame = eq?.frame
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        content()
        if (frame != null) {
            val t = rememberCosmeticClock()
            Canvas(Modifier.requiredSize(size * 1.34f).align(Alignment.Center)) { drawFrame(frame, t) }
        }
    }
}

private fun DrawScope.drawFrame(id: String, t: Float) {
    val c = center
    val ar = size.minDimension / 2f / 1.34f      // jari-jari foto
    val sw = ar * 0.17f
    val rr = ar + sw * 0.15f                      // jari-jari tengah cincin
    when (id) {
        "frame_gold" -> {
            val gb = Brush.sweepGradient(0f to GoldLight, 0.25f to Gold, 0.5f to GoldLight, 0.75f to GoldDark, 1f to GoldLight, center = c)
            for (k in 2 downTo 1) drawCircle(Gold.copy(alpha = 0.08f), rr, c, style = Stroke(sw * (1f + k * 0.8f)))
            glossRing(c, rr, sw * 0.9f, gb, t * 360f)
            // untaian mutiara di cincin dalam
            for (i in 0 until 24) {
                val a = (2 * PI * i / 24).toFloat()
                drawCircle(Color.White.copy(alpha = 0.8f), sw * 0.07f, Offset(c.x + cos(a) * (rr - sw * 0.1f), c.y + sin(a) * (rr - sw * 0.1f)))
            }
            for (sg in listOf(-1f, 1f)) gem(Offset(c.x + sg * rr, c.y), sw * 0.3f, Color(0xFF3FA9FF))
            // mahkota
            val w = ar * 0.7f
            val baseY = c.y - rr - sw * 0.1f
            val h = ar * 0.5f
            val crown = Path().apply {
                moveTo(c.x - w / 2, baseY)
                lineTo(c.x - w / 2, baseY - h * 0.6f)
                lineTo(c.x - w / 4, baseY - h * 0.3f)
                lineTo(c.x, baseY - h)
                lineTo(c.x + w / 4, baseY - h * 0.3f)
                lineTo(c.x + w / 2, baseY - h * 0.6f)
                lineTo(c.x + w / 2, baseY)
                close()
            }
            drawPath(crown, Brush.verticalGradient(listOf(GoldLight, Gold, GoldDark), startY = baseY - h, endY = baseY))
            drawPath(crown, GoldDark, style = Stroke(sw * 0.08f, join = StrokeJoin.Round))
            drawLine(Color.White.copy(alpha = 0.5f), Offset(c.x - w * 0.42f, baseY - h * 0.15f), Offset(c.x + w * 0.42f, baseY - h * 0.15f), sw * 0.1f)
            gem(Offset(c.x, baseY - h * 0.5f), ar * 0.07f, Color(0xFFFF3D5E))
            for (sg in listOf(-1f, 1f)) { gem(Offset(c.x + sg * w * 0.5f, baseY - h * 0.6f), ar * 0.04f, Color(0xFF4DE3FF)); gem(Offset(c.x + sg * w * 0.25f, baseY - h * 0.3f), ar * 0.035f, Color(0xFF7CFF9E)) }
            val a = (t * 2 * PI).toFloat()
            sparkle(Offset(c.x + cos(a) * rr, c.y + sin(a) * rr), sw * (0.9f + 0.5f * abs(sin(t * 12f))), Color.White)
        }
        "frame_lace" -> {
            val n = 20
            glossRing(c, rr, sw * 0.5f, Brush.linearGradient(listOf(Color.White, Color(0xFFFFD6E7), Color.White), Offset(c.x - rr, c.y - rr), Offset(c.x + rr, c.y + rr)))
            for (i in 0 until n) {
                val a = (2 * PI * i / n).toFloat()
                val o = Offset(c.x + cos(a) * (rr + sw * 0.4f), c.y + sin(a) * (rr + sw * 0.4f))
                drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFFFE1EE), Color(0xFFF3B8D2)), o, sw * 0.6f), sw * 0.55f, o)
                drawCircle(Color(0xFFF7A9C8).copy(alpha = 0.7f), sw * 0.3f, o, style = Stroke(sw * 0.07f))
                drawCircle(Color(0xFFF7A9C8), sw * 0.07f, o)
            }
            for (i in 0 until n) {
                val a = (2 * PI * i / n + PI / n).toFloat()
                drawCircle(Color(0xFFFFB6D1), sw * 0.13f, Offset(c.x + cos(a) * (rr - sw * 0.05f), c.y + sin(a) * (rr - sw * 0.05f)))
            }
            // pita di atas
            val bw = ar * 0.5f
            val by = c.y - rr - sw * 0.5f
            for (sg in listOf(-1f, 1f)) drawPath(Path().apply { moveTo(c.x, by); cubicTo(c.x + sg * bw * 0.6f, by - bw * 0.7f, c.x + sg * bw, by - bw * 0.3f, c.x + sg * bw * 0.95f, by + bw * 0.25f); cubicTo(c.x + sg * bw * 0.6f, by + bw * 0.05f, c.x + sg * bw * 0.3f, by + bw * 0.1f, c.x, by); close() }, Brush.linearGradient(listOf(Color(0xFFFFB6D1), Color(0xFFFF6FA3)), Offset(c.x, by - bw), Offset(c.x + sg * bw, by + bw * 0.3f)))
            gem(Offset(c.x, by), sw * 0.32f, Color(0xFFFF6FA3))
        }
        "frame_neon" -> {
            val pulse = 0.55f + 0.45f * abs(sin(t * 2 * PI.toFloat()))
            val flick = if (sin(t * 90f) > 0.92f) 0.55f else 1f
            val cy = Color(0xFF29F0FF)
            val mg = Color(0xFFFF2BD6)
            for (k in 4 downTo 1) drawCircle(cy.copy(alpha = 0.09f * pulse * flick), rr, c, style = Stroke(sw * (0.9f + k * 0.75f)))
            drawCircle(Brush.sweepGradient(listOf(Color(0xFF3D7BFF), mg, Color(0xFF3D7BFF), cy, Color(0xFF3D7BFF)), c), rr, c, style = Stroke(sw * 0.7f))
            drawCircle(cy.copy(alpha = (0.65f + 0.35f * pulse) * flick), rr, c, style = Stroke(sw * 0.3f))
            drawCircle(Color.White.copy(alpha = 0.9f * flick), rr, c, style = Stroke(sw * 0.1f))
            for (i in 0 until 4) {
                val a = (PI / 2 * i + t * 2 * PI).toFloat()
                sparkle(Offset(c.x + cos(a) * rr, c.y + sin(a) * rr), sw * 0.55f, if (i % 2 == 0) cy else mg, 0.9f)
            }
        }
        "frame_flame" -> {
            val tau = (2 * PI).toFloat()
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF7A1F).copy(alpha = 0.0f), Color(0xFFFF5A1F).copy(alpha = 0.28f), Color.Transparent), c, rr + sw * 3f), rr + sw * 3f, c)
            glossRing(c, rr, sw * 0.75f, Brush.sweepGradient(0f to Color(0xFFFFD23F), 0.5f to Color(0xFFD63A0A), 1f to Color(0xFFFFD23F), center = c), t * 360f)
            val n = 12
            for (i in 0 until n) {
                val a = tau * i / n
                val flick = 0.65f + 0.35f * sin(t * tau * 3f + i * 1.9f)
                val dx = cos(a); val dy = sin(a)
                val b = Offset(c.x + dx * (rr + sw * 0.1f), c.y + dy * (rr + sw * 0.1f))
                val len = sw * 2.6f * flick * (if (i % 2 == 0) 1f else 0.72f)
                val sway = sin(t * tau * 2f + i) * sw * 0.35f
                otFlame(b, Offset(b.x + dx * len - dy * sway, b.y + dy * len + dx * sway), sw * 0.42f, Color(0xFFFF5A1F).copy(alpha = 0.95f), Color(0xFFFFE27A))
            }
        }
        "frame_frost" -> {
            val tau = (2 * PI).toFloat()
            drawCircle(Color(0xFF9FE3FF).copy(alpha = 0.10f), rr, c, style = Stroke(sw * 3f))
            glossRing(c, rr, sw * 0.7f, Brush.sweepGradient(0f to Color(0xFFE3F7FF), 0.5f to Color(0xFF5BB8F5), 1f to Color(0xFFE3F7FF), center = c))
            val n = 12
            for (i in 0 until n) {
                val a = tau * i / n
                val big = i % 2 == 0
                val len = sw * (if (big) 2.5f else 1.4f)
                val bx = c.x + cos(a) * (rr + sw * 0.25f)
                val by = c.y + sin(a) * (rr + sw * 0.25f)
                val tx = c.x + cos(a) * (rr + sw * 0.25f + len)
                val ty = c.y + sin(a) * (rr + sw * 0.25f + len)
                val nx = -sin(a) * sw * (if (big) 0.5f else 0.38f)
                val ny = cos(a) * sw * (if (big) 0.5f else 0.38f)
                val mx = (bx + tx) / 2f; val my = (by + ty) / 2f
                // kristal 2 sisi: sisi terang & sisi gelap, supaya terlihat bersegi
                drawPath(Path().apply { moveTo(bx + nx, by + ny); lineTo(mx + nx * 1.1f, my + ny * 1.1f); lineTo(tx, ty); lineTo(mx, my); close() }, Brush.linearGradient(listOf(Color.White, Color(0xFFBDEBFF)), Offset(bx, by), Offset(tx, ty)))
                drawPath(Path().apply { moveTo(bx - nx, by - ny); lineTo(mx - nx * 1.1f, my - ny * 1.1f); lineTo(tx, ty); lineTo(mx, my); close() }, Brush.linearGradient(listOf(Color(0xFF8FD3FF), Color(0xFF4A9BE0)), Offset(bx, by), Offset(tx, ty)))
                drawLine(Color.White.copy(alpha = 0.9f), Offset(bx, by), Offset(tx, ty), sw * 0.06f)
            }
            for (k in 0 until 2) {
                val a = ((t + k * 0.5f) * tau)
                sparkle(Offset(c.x + cos(a) * (rr + sw * 0.5f), c.y + sin(a) * (rr + sw * 0.5f)), sw * (0.7f + 0.3f * abs(sin(t * 9f + k))), Color(0xFFBFF0FF))
            }
        }
        "frame_sakura" -> {
            val tau = (2 * PI).toFloat()
            drawCircle(Color(0xFFFF9FC6).copy(alpha = 0.10f), rr, c, style = Stroke(sw * 3f))
            glossRing(c, rr, sw * 0.5f, Brush.sweepGradient(0f to Color(0xFFFFD6E7), 0.5f to Color(0xFFFF9EC4), 1f to Color(0xFFFFD6E7), center = c))
            val n = 7
            for (i in 0 until n) {
                val a = tau * i / n + t * 0.3f
                blossom(Offset(c.x + cos(a) * rr, c.y + sin(a) * rr), sw * (if (i % 2 == 0) 0.95f else 0.7f), (a * 57.3f), Color(0xFFFFE3EE), Color(0xFFFF7FB0))
            }
            // kelopak jatuh
            for (k in 0 until 4) {
                val ph = (t * (0.7f + 0.1f * k) + k / 4f) % 1f
                val a = tau * (k / 4f) + 0.6f
                val o = Offset(c.x + cos(a) * (rr + sw * 0.8f) + sin(ph * 6f) * sw * 0.5f, c.y + sin(a) * (rr + sw * 0.8f) + ph * sw * 2.2f)
                drawOval(Color(0xFFFFB7D5).copy(alpha = 1f - ph), Offset(o.x - sw * 0.22f, o.y - sw * 0.13f), Size(sw * 0.44f, sw * 0.26f))
            }
        }
        "frame_shark" -> {
            val tau = (2 * PI).toFloat()
            for (k in 2 downTo 1) drawCircle(Color(0xFF9B1B30).copy(alpha = 0.10f), rr, c, style = Stroke(sw * (1f + k * 0.9f)))
            glossRing(c, rr, sw * 0.95f, Brush.sweepGradient(0f to Color(0xFF3A0A12), 0.5f to Color(0xFFB02040), 1f to Color(0xFF3A0A12), center = c))
            val n = 18
            val chomp = 0.85f + 0.15f * sin(t * tau * 2f)
            for (i in 0 until n) {
                val a = tau * i / n
                val big = i % 2 == 0
                val o = rr + sw * 0.5f
                val inn = rr - sw * (if (big) 1.2f else 0.8f) * chomp
                val ox = c.x + cos(a) * o; val oy = c.y + sin(a) * o
                val ix = c.x + cos(a) * inn; val iy = c.y + sin(a) * inn
                val nx = -sin(a) * sw * 0.36f; val ny = cos(a) * sw * 0.36f
                val tooth = Path().apply { moveTo(ox + nx, oy + ny); quadraticBezierTo((ox + ix) / 2f + nx * 0.5f, (oy + iy) / 2f + ny * 0.5f, ix, iy); quadraticBezierTo((ox + ix) / 2f - nx * 0.5f, (oy + iy) / 2f - ny * 0.5f, ox - nx, oy - ny); close() }
                drawPath(tooth, Brush.linearGradient(listOf(Color(0xFFD7DCE6), Color.White), Offset(ox, oy), Offset(ix, iy)))
                drawPath(tooth, Color(0xFF3A0A12).copy(alpha = 0.7f), style = Stroke(sw * 0.05f))
            }
            // sirip punggung di atas
            val fb = Offset(c.x, c.y - rr - sw * 0.2f)
            val fin = Path().apply { moveTo(fb.x - sw * 1.1f, fb.y + sw * 0.2f); quadraticBezierTo(fb.x - sw * 0.2f, fb.y - sw * 0.6f, fb.x + sw * 0.15f, fb.y - ar * 0.62f); quadraticBezierTo(fb.x + sw * 0.5f, fb.y - sw * 0.5f, fb.x + sw * 1.3f, fb.y + sw * 0.2f); close() }
            drawPath(fin, Brush.linearGradient(listOf(Color(0xFF6B7488), Color(0xFF232833)), Offset(fb.x, fb.y - ar * 0.6f), Offset(fb.x, fb.y + sw * 0.2f)))
            drawPath(fin, Color.White.copy(alpha = 0.35f), style = Stroke(sw * 0.07f, join = StrokeJoin.Round))
        }
        "frame_demon" -> { drawDemonFrame(t, c, sw, rr); demonFrameExtra(t, c, sw, rr) }
        "frame_storm", "frame_slayer", "frame_phoenix", "frame_void" -> drawOwnerFrame(id, t, c, sw, rr)
        else -> FrameSpecs[id]?.let { drawSpecFrame(it, t, c, ar, sw, rr) }
    }
}

// ---- bingkai berbasis tabel: mode 0 statis, 1 sapuan berputar, 2 denyut bercahaya, 3 busur putus-putus berputar.
// deco 1 bintang mengorbit, 2 hati mengorbit, 3 petir berkedip, 4 titik mengorbit.
private class FrameSpec(val colors: List<Color>, val mode: Int, val deco: Int = 0)

private val FrameSpecs = mapOf(
    "frame_simple" to FrameSpec(listOf(Color.White, Color(0xFFCFD8E3)), 0),
    "frame_pixel" to FrameSpec(listOf(Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFFFFEA00), Color(0xFFFF4081)), 3),
    "frame_heart" to FrameSpec(listOf(Color(0xFFFF5A8A), Color(0xFFFF2D6F)), 2, 2),
    "frame_ocean" to FrameSpec(listOf(Color(0xFF0B3B7A), Color(0xFF29B6F6), Color(0xFFB3E5FC)), 1, 4),
    "frame_toxic" to FrameSpec(listOf(Color(0xFF76FF03), Color(0xFF00C853)), 2, 4),
    "frame_rainbow" to FrameSpec(listOf(Color(0xFFFF5252), Color(0xFFFFAB40), Color(0xFFFFEE58), Color(0xFF66BB6A), Color(0xFF42A5F5), Color(0xFF7E57C2)), 1),
    "frame_emerald" to FrameSpec(listOf(Color(0xFF00695C), Color(0xFF00E676), Color(0xFFB9F6CA)), 2, 1),
    "frame_thunder" to FrameSpec(listOf(Color(0xFFFFEB3B), Color(0xFFFF9800)), 2, 3),
    "frame_aurora" to FrameSpec(listOf(Color(0xFF00E5A0), Color(0xFF00B8D4), Color(0xFF9C6BFF), Color(0xFFFF6FB5)), 1, 1),
    "frame_ruby" to FrameSpec(listOf(Color(0xFF7F0020), Color(0xFFFF1744), Color(0xFFFF8A9B)), 2, 1),
    "frame_cyber" to FrameSpec(listOf(Color(0xFF00F0FF), Color(0xFFFF2BD6)), 3, 4),
    "frame_galaxy" to FrameSpec(listOf(Color(0xFF1A0B4A), Color(0xFF6A3DFF), Color(0xFFD63DFF), Color(0xFF29B6F6)), 1, 1),
    "frame_royal" to FrameSpec(listOf(Color(0xFF4A148C), Color(0xFFFFD54F), Color(0xFF7B1FA2), Color(0xFFFFE9A0)), 1, 1)
)

/** Bingkai raja iblis: cincin api merah-ungu yang berputar, lidah api berkobar, sepasang tanduk melengkung di atas. */
private fun DrawScope.drawDemonFrame(t: Float, c: Offset, sw: Float, rr: Float) {
    val tau = (2 * PI).toFloat()
    // aura gelap berdenyut
    val pulse = 0.6f + 0.4f * abs(sin(t * tau))
    for (k in 3 downTo 1) drawCircle(Color(0xFFB3001B).copy(alpha = 0.10f * pulse), rr, c, style = Stroke(sw * (1.2f + k * 0.9f)))
    // cincin
    val cols = listOf(Color(0xFF1A0208), Color(0xFFE0102A), Color(0xFF7B1FD1), Color(0xFFFF6A3D), Color(0xFF1A0208))
    val sweep = Brush.sweepGradient(*cols.mapIndexed { i, col -> i / 4f to col }.toTypedArray(), center = c)
    rotate(t * 360f, c) { drawCircle(sweep, rr, c, style = Stroke(sw * 0.95f)) }
    drawCircle(Color.White.copy(alpha = 0.12f), rr - sw * 0.35f, c, style = Stroke(sw * 0.12f))
    // lidah api (lengkung berkelok, bukan runcing)
    run {
        val n = 14
        for (i in 0 until n) {
            val a = tau * i / n + t * tau * 0.15f
            val ux = cos(a); val uy = sin(a)
            val hgt = sw * (1.5f + 1.0f * abs(sin(t * tau * 3f + i * 1.7f)))
            val bx = c.x + ux * (rr + sw * 0.15f); val by = c.y + uy * (rr + sw * 0.15f)
            val sway = sw * 0.4f * sin(t * tau * 2f + i)
            otFlame(Offset(bx, by), Offset(bx + ux * hgt - uy * sway, by + uy * hgt + ux * sway), sw * 0.45f, Color(0xFFE0102A).copy(alpha = 0.95f), Color(0xFFFFB34A))
        }
    }
    // tanduk
    for (sg in listOf(-1f, 1f)) {
        val ang = (Math.toRadians(32.0)).toFloat() * sg
        val bx = c.x + sin(ang) * rr; val by = c.y - cos(ang) * rr
        val tipX = c.x + sg * rr * 0.92f; val tipY = c.y - rr * 1.55f
        val horn = Path().apply {
            moveTo(bx - sg * sw * 0.9f, by + sw * 0.1f)
            quadraticBezierTo(bx + sg * sw * 0.2f, by - rr * 0.55f, tipX, tipY)
            quadraticBezierTo(bx + sg * sw * 1.3f, by - rr * 0.42f, bx + sg * sw * 0.9f, by + sw * 0.35f)
            close()
        }
        drawPath(horn, Brush.linearGradient(listOf(Color(0xFF0B0105), Color(0xFF5E0A18), Color(0xFFFFB199)), Offset(bx, by), Offset(tipX, tipY)))
        drawPath(horn, Color(0xFFFF5A4A).copy(alpha = 0.7f), style = Stroke(sw * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    drawDemonFrameDetail(t, c, sw, rr)
    // naga kecil yang mengepak mengelilingi foto
    drawBabyDragon(c, rr + sw * 0.9f, sw * 0.8f, t)
    // percik bara
    for (k in 0 until 6) {
        val p = (t * (0.6f + 0.1f * k) + k / 6f) % 1f
        val a = tau * (k / 6f) + 1f
        drawCircle(Color(0xFFFFC857).copy(alpha = 1f - p), sw * 0.14f, Offset(c.x + cos(a) * (rr + sw * 1.4f * p + sw), c.y + sin(a) * (rr + sw * 1.4f * p + sw) - p * sw * 2f))
    }
}

private fun DrawScope.heart(c: Offset, r: Float, color: Color) {
    drawCircle(color, r * 0.55f, Offset(c.x - r * 0.5f, c.y - r * 0.25f))
    drawCircle(color, r * 0.55f, Offset(c.x + r * 0.5f, c.y - r * 0.25f))
    drawPath(Path().apply { moveTo(c.x - r * 1.02f, c.y - r * 0.05f); lineTo(c.x, c.y + r * 1.1f); lineTo(c.x + r * 1.02f, c.y - r * 0.05f); close() }, color)
}

private fun DrawScope.drawSpecFrame(spec: FrameSpec, t: Float, c: Offset, ar: Float, sw: Float, rr: Float) {
    val tau = (2 * PI).toFloat()
    val cols = spec.colors + spec.colors.first()
    val stops = cols.mapIndexed { i, col -> i / (cols.size - 1f) to col }.toTypedArray()
    val sweep = Brush.sweepGradient(*stops, center = c)
    val tl = Offset(c.x - rr, c.y - rr)
    val sz = Size(rr * 2, rr * 2)
    val main = spec.colors[spec.colors.size / 2]
    val accent = spec.colors.last()
    val pulse = 0.6f + 0.4f * abs(sin(t * tau))
    // halo lembut di luar cincin
    for (k in 3 downTo 1) drawCircle(main.copy(alpha = (if (spec.mode == 2) 0.15f * pulse else 0.07f)), rr, c, style = Stroke(sw * (1f + k * 0.75f)))
    when (spec.mode) {
        0 -> glossRing(c, rr, sw * 0.85f, sweep)
        1 -> glossRing(c, rr, sw * 0.85f, sweep, t * 360f)
        2 -> glossRing(c, rr, sw * 0.85f, sweep)
        else -> {
            drawCircle(Color.Black.copy(alpha = 0.32f), rr, c, style = Stroke(sw * 1.1f))
            val n = 18
            val seg = 360f / n
            for (i in 0 until n) drawArc(spec.colors[i % spec.colors.size], i * seg + t * 360f, seg * 0.66f, false, tl, sz, style = Stroke(sw * 0.85f))
            drawCircle(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), tl, Offset(c.x + rr, c.y + rr)), rr + sw * 0.4f, c, style = Stroke(sw * 0.12f))
        }
    }
    // permata di empat sudut untuk bingkai bertingkat
    if (spec.colors.size >= 3 && spec.mode != 3) for (i in 0 until 4) {
        val a = (PI / 2 * i + PI / 4).toFloat()
        gem(Offset(c.x + cos(a) * rr, c.y + sin(a) * rr), sw * 0.26f, spec.colors[(i + 1) % spec.colors.size].let { if (it.red + it.green + it.blue < 0.9f) accent else it })
    }
    when (spec.deco) {
        1 -> for (k in 0 until 3) {
            val a = (t + k / 3f) * tau
            sparkle(Offset(c.x + cos(a) * (rr + sw * 0.15f), c.y + sin(a) * (rr + sw * 0.15f)), sw * (0.75f + 0.35f * abs(sin(t * 10f + k * 2f))), if (k == 0) Color.White else accent)
        }
        2 -> for (k in 0 until 4) {
            val a = (t + k / 4f) * tau
            val o = Offset(c.x + cos(a) * (rr + sw * 0.35f), c.y + sin(a) * (rr + sw * 0.35f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF8FB0).copy(alpha = 0.45f), Color.Transparent), o, sw * 1.2f), sw * 1.2f, o)
            heart(o, sw * 0.5f, Color(0xFFFF7FA3))
            drawCircle(Color.White.copy(alpha = 0.8f), sw * 0.1f, Offset(o.x - sw * 0.25f, o.y - sw * 0.28f))
        }
        3 -> if (sin(t * 70f) > -0.15f) for (i in 0 until 6) {
            val a = (2 * PI * i / 6 + 0.4).toFloat()
            val x0 = c.x + cos(a) * rr; val y0 = c.y + sin(a) * rr
            val x1 = c.x + cos(a) * (rr + sw * 1.1f); val y1 = c.y + sin(a) * (rr + sw * 1.1f)
            val x2 = c.x + cos(a + 0.18f) * (rr + sw * 2.1f); val y2 = c.y + sin(a + 0.18f) * (rr + sw * 2.1f)
            val bolt = Path().apply { moveTo(x0, y0); lineTo(x1 + sw * 0.3f, y1 - sw * 0.2f); lineTo(x1 - sw * 0.2f, y1 + sw * 0.2f); lineTo(x2, y2) }
            drawPath(bolt, main.copy(alpha = 0.5f), style = Stroke(sw * 0.5f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Plus)
            drawPath(bolt, Color.White, style = Stroke(sw * 0.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        4 -> for (k in 0 until 3) {
            // komet mengorbit dengan ekor
            val head = (t + k / 3f) * tau
            for (j in 0 until 7) {
                val a = head - j * 0.09f
                val o = Offset(c.x + cos(a) * (rr + sw * 0.05f), c.y + sin(a) * (rr + sw * 0.05f))
                drawCircle((if (j == 0) Color.White else accent).copy(alpha = (1f - j / 7f) * 0.9f), sw * (0.3f - 0.03f * j), o)
            }
        }
    }
}

// ============================================================ plat nama

/** Latar plat nama (seperti banner di daftar anggota). Kalau [plate] null, hanya isi biasa. */
@Composable
fun PlateBox(plate: String?, modifier: Modifier = Modifier, shape: Shape = PackShape(16.dp), content: @Composable BoxScope.() -> Unit) {
    if (plate == null) {
        Box(modifier, content = content)
        return
    }
    val t = rememberCosmeticClock()
    // Latar dipotong mengikuti bentuk, tetapi isinya (bingkai foto, tanduk, sayap) boleh meluber keluar tanpa terpotong.
    Box(
        modifier.drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            val clip = Path().apply {
                when (outline) {
                    is Outline.Rounded -> addRoundRect(outline.roundRect)
                    is Outline.Rectangle -> addRect(outline.rect)
                    is Outline.Generic -> addPath(outline.path)
                }
            }
            clipPath(clip) { drawPlate(plate, t) }
        },
        content = content
    )
}

private fun DrawScope.drawPlate(id: String, t: Float) {
    drawPlateBase(id, t)
    if (id != "plate_demon" && id != "plate_storm" && id != "plate_slayer" && id != "plate_phoenix" && id != "plate_void") plateGloss(t)
}

/** Lapisan kaca di atas plat: kilap atas, bayangan bawah, vignette tepi dan garis tepi terang. */
private fun DrawScope.plateGloss(t: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), 0f, h * 0.55f))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.30f)), h * 0.45f, h))
    drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.22f))))
    drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.3f)), Offset(0f, 0f), Offset(w, h)), style = Stroke(3f))
}

private fun DrawScope.drawPlateBase(id: String, t: Float) {
    val w = size.width
    val h = size.height
    val tau = (2 * PI).toFloat()
    when (id) {
        "plate_gold" -> {
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF3B2A06), Color(0xFF9A7012), Color(0xFFF2C21A), Color(0xFF9A7012))))
            // ukiran berlian diagonal
            for (i in -4 until 22) {
                val x = i * h * 0.55f
                drawLine(Color(0xFFFFE9A0).copy(alpha = 0.10f), Offset(x, 0f), Offset(x + h, h), 1.5f)
                drawLine(Color(0xFF3B2A06).copy(alpha = 0.18f), Offset(x + h, 0f), Offset(x, h), 1.5f)
            }
            val x = (t * 1.6f - 0.3f) * w
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.40f), Color.Transparent), startX = x - w * 0.12f, endX = x + w * 0.12f))
            for (i in 0 until 5) {
                val a = abs(sin((t * 2f + rnd(i, 1)) * PI.toFloat()))
                sparkle(Offset(w * (0.55f + 0.4f * rnd(i, 2)), h * (0.2f + 0.6f * rnd(i, 3))), h * 0.12f * a, Color(0xFFFFF4C2), a)
            }
        }
        "plate_shark" -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF2B0C16), Color(0xFF6A1226), Color(0xFF14070C))))
            // berkas cahaya dari permukaan
            for (k in 0 until 4) {
                val x0 = w * (0.1f + 0.25f * k) + sin(t * tau + k) * w * 0.03f
                drawPath(Path().apply { moveTo(x0, 0f); lineTo(x0 + w * 0.08f, 0f); lineTo(x0 + w * 0.2f, h); lineTo(x0 + w * 0.05f, h); close() }, Brush.verticalGradient(listOf(Color(0xFFFFB3C0).copy(alpha = 0.16f), Color.Transparent), 0f, h), blendMode = BlendMode.Plus)
            }
            // hiu berenang melintas
            val sx = ((t * 1.3f) % 1.3f - 0.15f) * w
            val sy = h * 0.55f
            val body = Path().apply {
                moveTo(sx + h * 1.3f, sy)
                cubicTo(sx + h * 0.8f, sy - h * 0.34f, sx + h * 0.2f, sy - h * 0.3f, sx - h * 0.5f, sy - h * 0.06f)
                lineTo(sx - h * 0.75f, sy - h * 0.3f)
                lineTo(sx - h * 0.68f, sy + h * 0.02f)
                lineTo(sx - h * 0.8f, sy + h * 0.3f)
                lineTo(sx - h * 0.5f, sy + h * 0.08f)
                cubicTo(sx + h * 0.2f, sy + h * 0.28f, sx + h * 0.8f, sy + h * 0.22f, sx + h * 1.3f, sy)
                close()
            }
            drawPath(body, Brush.verticalGradient(listOf(Color(0xFF59627A), Color(0xFF1C2230), Color(0xFFB8C0D0)), sy - h * 0.34f, sy + h * 0.28f))
            drawPath(Path().apply { moveTo(sx + h * 0.4f, sy - h * 0.27f); lineTo(sx + h * 0.15f, sy - h * 0.55f); lineTo(sx - h * 0.1f, sy - h * 0.2f); close() }, Color(0xFF39414F))
            drawCircle(Color.White, h * 0.025f, Offset(sx + h * 1.0f, sy - h * 0.06f))
            for (i in 0 until 6) {
                val y = ((t * (0.6f + rnd(i, 4)) + rnd(i, 5)) % 1f)
                drawCircle(Color.White.copy(alpha = 0.3f * (1f - y)), radius = h * (0.04f + 0.04f * rnd(i, 6)), center = Offset(w * (0.5f + 0.45f * rnd(i, 7)), h * (1f - y)), style = Stroke(1.5f))
            }
        }
        "plate_night" -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF05071C), Color(0xFF1B1F5C), Color(0xFF4B2A8A))))
            for (i in 0 until 16) {
                val a = 0.3f + 0.7f * abs(sin((t * 2f + rnd(i, 1)) * PI.toFloat()))
                sparkle(Offset(w * rnd(i, 2), h * rnd(i, 3) * 0.8f), h * (0.05f + 0.07f * rnd(i, 4)) * a, Color.White, a)
            }
            // bulan sabit
            val mc = Offset(w * 0.87f, h * 0.42f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6C8).copy(alpha = 0.5f), Color.Transparent), mc, h * 1.0f), h * 1.0f, mc)
            drawCircle(Color(0xFFFFF1B8), h * 0.34f, mc)
            drawCircle(Color(0xFF2A2272), h * 0.3f, Offset(mc.x + h * 0.16f, mc.y - h * 0.06f))
            // bintang jatuh
            val p = (t * 1.5f) % 1f
            if (p < 0.4f) {
                val q = p / 0.4f
                val x = w * (0.1f + 0.5f * q); val y = h * (0.05f + 0.5f * q)
                drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White), Offset(x - w * 0.12f, y - h * 0.3f), Offset(x, y)), Offset(x - w * 0.12f, y - h * 0.3f), Offset(x, y), 2.5f, StrokeCap.Round)
            }
        }
        "plate_wave" -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF4FC3F7), Color(0xFF1E88E5), Color(0xFF0B3B7A))))
            for (k in 0 until 3) {
                val p = Path()
                p.moveTo(0f, h)
                var x = 0f
                val dir = if (k % 2 == 0) 1f else -1f
                while (x <= w + 6f) {
                    p.lineTo(x, h * (0.78f - 0.17f * k) + sin((x / w * (3f + k) + t * 2f * dir) * PI.toFloat()) * h * (0.07f + 0.02f * k))
                    x += 6f
                }
                p.lineTo(w, h); p.close()
                drawPath(p, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f - 0.07f * k), Color(0xFF0B3B7A).copy(alpha = 0.18f)), h * (0.5f - 0.1f * k), h))
            }
            for (i in 0 until 8) {
                val x = w * ((rnd(i, 1) + t * (0.2f + 0.3f * rnd(i, 2))) % 1f)
                drawCircle(Color.White.copy(alpha = 0.7f), h * 0.025f, Offset(x, h * (0.45f + 0.35f * rnd(i, 3))))
            }
        }
        "plate_sunset" -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF3B1E6E), Color(0xFFE5547A), Color(0xFFFFB04A))))
            val sc = Offset(w * 0.78f, h * (0.78f - 0.04f * sin(t * tau)))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9A0).copy(alpha = 0.6f), Color.Transparent), sc, h * 1.6f), h * 1.6f, sc)
            drawCircle(Color(0xFFFFF0B8), h * 0.42f, sc)
            // awan tipis
            for (k in 0 until 3) {
                val x = ((t * (0.3f + 0.1f * k) + k * 0.33f) % 1.3f - 0.15f) * w
                drawOval(Color.White.copy(alpha = 0.22f), Offset(x, h * (0.2f + 0.18f * k)), Size(w * 0.22f, h * 0.1f))
            }
            // siluet bukit
            val hill = Path().apply { moveTo(0f, h); lineTo(0f, h * 0.8f); cubicTo(w * 0.2f, h * 0.6f, w * 0.35f, h * 0.95f, w * 0.55f, h * 0.78f); cubicTo(w * 0.75f, h * 0.62f, w * 0.9f, h * 0.9f, w, h * 0.74f); lineTo(w, h); close() }
            drawPath(hill, Brush.verticalGradient(listOf(Color(0xFF3A1252), Color(0xFF1E0A30)), h * 0.6f, h))
        }
        "plate_demon" -> { drawDemonPlate(t); drawDemonPlateDetail(t); demonPlateExtra(t) }
        "plate_storm", "plate_slayer", "plate_phoenix", "plate_void" -> drawOwnerPlate(id, t)
        else -> PlateSpecs[id]?.let { drawSpecPlate(it, t) }
    }
}

// deco 0 kilau saja, 1 bintang, 2 gelembung naik, 3 garis miring, 4 bara naik, 5 kelopak melayang
private class PlateSpec(val colors: List<Color>, val deco: Int = 0)

private val PlateSpecs = mapOf(
    "plate_mono" to PlateSpec(listOf(Color(0xFF23262D), Color(0xFF383C46), Color(0xFF4B505C))),
    "plate_forest" to PlateSpec(listOf(Color(0xFF0B2E22), Color(0xFF1E7B4F), Color(0xFF7BD389)), 5),
    "plate_candy" to PlateSpec(listOf(Color(0xFFFF8FB8), Color(0xFFFFC2A8), Color(0xFFA8F0D8)), 2),
    "plate_rose" to PlateSpec(listOf(Color(0xFF4A0A1E), Color(0xFFB3123F), Color(0xFFFF8FAF)), 5),
    "plate_ice" to PlateSpec(listOf(Color(0xFF0C2D5C), Color(0xFF3F8FE0), Color(0xFFD9F3FF)), 1),
    "plate_lava" to PlateSpec(listOf(Color(0xFF1A0505), Color(0xFFB3200D), Color(0xFFFF9F1A)), 4),
    "plate_aurora" to PlateSpec(listOf(Color(0xFF06222B), Color(0xFF12A88A), Color(0xFF8A5CFF)), 1),
    "plate_cyber" to PlateSpec(listOf(Color(0xFF14082E), Color(0xFFB0189E), Color(0xFF14D6F0)), 3),
    "plate_royal" to PlateSpec(listOf(Color(0xFF2A0A4A), Color(0xFF7B2FBF), Color(0xFFE2B007)), 1),
    "plate_demon" to PlateSpec(listOf(Color(0xFF0A0106), Color(0xFF6E0A1A), Color(0xFFD4142B), Color(0xFF3A0A5E)), 6)
)

private fun DrawScope.drawSpecPlate(spec: PlateSpec, t: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.linearGradient(spec.colors, Offset(0f, 0f), Offset(w, h * 1.4f)))
    // bokeh melayang
    for (i in 0 until 5) {
        val bx = w * ((rnd(i, 11) + t * (0.05f + 0.06f * rnd(i, 12))) % 1f)
        val by = h * (0.2f + 0.6f * rnd(i, 13))
        val br = h * (0.35f + 0.4f * rnd(i, 14))
        drawCircle(Brush.radialGradient(listOf(spec.colors.last().copy(alpha = 0.22f), Color.Transparent), Offset(bx, by), br), br, Offset(bx, by))
    }
    when (spec.deco) {
        1 -> for (i in 0 until 12) {
            val a = 0.3f + 0.7f * abs(sin((t * 2f + rnd(i, 1)) * PI.toFloat()))
            sparkle(Offset(w * rnd(i, 2), h * rnd(i, 3)), h * (0.06f + 0.08f * rnd(i, 4)) * a, Color.White, a)
        }
        2 -> for (i in 0 until 7) {
            val y = (t * (0.5f + rnd(i, 4)) + rnd(i, 5)) % 1f
            drawCircle(Color.White.copy(alpha = 0.4f * (1f - y)), h * (0.06f + 0.07f * rnd(i, 6)), Offset(w * rnd(i, 7), h * (1f - y)), style = Stroke(1.5f))
        }
        3 -> for (i in 0 until 6) {
            val x = ((t + i / 6f) % 1f) * w * 1.4f - w * 0.2f
            drawLine(Color.White.copy(alpha = 0.22f), Offset(x, h), Offset(x + h * 0.7f, 0f), 2.5f)
        }
        4 -> for (i in 0 until 10) {
            val y = (t * (0.5f + rnd(i, 4)) + rnd(i, 5)) % 1f
            drawCircle(Color(0xFFFFC857).copy(alpha = 1f - y), 1.5f + 2.5f * rnd(i, 6), Offset(w * rnd(i, 7), h * (1f - y)))
        }
        6 -> {
            for (i in 0 until 14) {
                val y = (t * (0.5f + rnd(i, 4)) + rnd(i, 5)) % 1f
                drawCircle(Color(0xFFFF8A3D).copy(alpha = 1f - y), 1.4f + 2.4f * rnd(i, 6), Offset(w * rnd(i, 7), h * (1f - y)))
            }
            // retakan petir ungu yang berkedip
            if (sin(t * 55f) > 0.35f) {
                var x = w * (0.2f + 0.6f * ((t * 7f) % 1f))
                var y = 0f
                val path = Path().apply { moveTo(x, y) }
                for (k in 1..5) { x += (rnd(k, 8) - 0.5f) * h * 0.9f; y = h * k / 5f; path.lineTo(x, y) }
                drawPath(path, Color(0xFFC58BFF).copy(alpha = 0.9f), style = Stroke(1.8f, cap = StrokeCap.Round))
            }
        }
        5 -> for (i in 0 until 8) {
            val y = (t * (0.3f + 0.4f * rnd(i, 1)) + rnd(i, 2)) % 1f
            drawOval(Color.White.copy(alpha = 0.5f * (1f - y)), Offset(w * rnd(i, 3) + sin((y * 3f + i) * PI.toFloat()) * 8f, h * y), Size(h * 0.2f, h * 0.12f))
        }
    }
    val x = ((t * 1.4f) % 1.4f - 0.2f) * w
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent), startX = x - w * 0.12f, endX = x + w * 0.12f))
}

// ============================================================ efek profil

/** Partikel melayang di atas kartu profil. Tidak menangkap sentuhan. */
@Composable
fun ProfileEffect(effect: String?, modifier: Modifier = Modifier, entrance: Boolean = false) {
    if (effect == null) return
    val t = rememberCosmeticClock()
    // Saat profil orang dibuka: gelombang kejut berwarna dari atas, lalu partikel muncul perlahan.
    val intro = remember(effect, entrance) { androidx.compose.animation.core.Animatable(if (entrance) 0f else 1f) }
    LaunchedEffect(effect, entrance) { if (entrance) intro.animateTo(1f, tween(1700, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    // Umur efek (0 -> 1 selama 6 detik): di awal efek penuh + pinggiran layar berkilau, lalu menipis jadi sisa partikel jarang.
    val age = remember(effect, entrance) { androidx.compose.animation.core.Animatable(if (entrance) 0f else 1f) }
    LaunchedEffect(effect, entrance) { if (entrance) age.animateTo(1f, tween(6000, easing = androidx.compose.animation.core.LinearEasing)) }
    // Adegan pembuka khusus (naga, komet, pemindai, badai) untuk efek legendary & mythic, ~4 detik lalu hilang.
    val hero = remember(effect, entrance) { androidx.compose.animation.core.Animatable(if (entrance && effect in HeroEffects) 0f else 1f) }
    LaunchedEffect(effect, entrance) {
        if (entrance && effect in HeroEffects) {
            val ownerScene = effect == "fx_demon" || effect in OwnerFx
            val ms = if (effect == "fx_demon") 14000 else if (ownerScene) 12000 else 4200
            if (ownerScene) { HeroScene.effect = effect; HeroScene.p = 0f }
            try {
                kotlinx.coroutines.coroutineScope {
                    if (ownerScene) launch { OwnerSfx.run(effect, ms.toLong()) }
                    hero.animateTo(1f, tween(ms, easing = androidx.compose.animation.core.LinearEasing)) { if (ownerScene) HeroScene.p = value }
                }
            } finally {
                if (ownerScene) { HeroScene.effect = null; HeroScene.p = 1f }
            }
        }
    }
    Canvas(modifier.fillMaxSize().graphicsLayer { alpha = (intro.value * 2.5f).coerceIn(0f, 1f) }) {
        val w = size.width
        val h = size.height
        val a01 = age.value
        // kerapatan partikel: 1 di awal, turun mulus ke 0,3 (sisa)
        val dens = if (!entrance) 1f else (1f - 0.7f * ((a01 - 0.35f) / 0.4f).coerceIn(0f, 1f))
        // pinggiran layar menyala sesuai warna efek, lalu hilang
        if (entrance && a01 < 0.7f) {
            val va = (1f - a01 / 0.7f)
            val ec = effectColor(effect)
            drawRect(Brush.radialGradient(listOf(Color.Transparent, ec.copy(alpha = 0.28f * va)), center = Offset(w / 2f, h / 2f), radius = maxOf(w, h) * 0.75f))
            if (effect == "fx_frost") {
                // kristal es merambat dari tepi
                val reach = (a01 / 0.25f).coerceIn(0f, 1f) * 60.dp.toPx() * va
                for (k in 0 until 18) {
                    val x = w * (k + 0.5f) / 18f
                    val l = reach * (0.4f + 0.6f * rnd(k, 31))
                    val tri = Path().apply { moveTo(x - 9.dp.toPx(), 0f); lineTo(x, l); lineTo(x + 9.dp.toPx(), 0f); close() }
                    drawPath(tri, Color(0xFFDFF6FF).copy(alpha = 0.55f * va))
                    val tri2 = Path().apply { moveTo(x - 9.dp.toPx(), h); lineTo(x, h - l); lineTo(x + 9.dp.toPx(), h); close() }
                    drawPath(tri2, Color(0xFFDFF6FF).copy(alpha = 0.45f * va))
                }
                for (k in 0 until 26) {
                    val y = h * (k + 0.5f) / 26f
                    val l = reach * (0.3f + 0.7f * rnd(k, 32))
                    drawPath(Path().apply { moveTo(0f, y - 8.dp.toPx()); lineTo(l, y); lineTo(0f, y + 8.dp.toPx()); close() }, Color(0xFFCFF1FF).copy(alpha = 0.5f * va))
                    drawPath(Path().apply { moveTo(w, y - 8.dp.toPx()); lineTo(w - l, y); lineTo(w, y + 8.dp.toPx()); close() }, Color(0xFFCFF1FF).copy(alpha = 0.5f * va))
                }
            }
        }
        if (entrance && intro.value < 1f) {
            val col = effectColor(effect)
            val p = intro.value
            for (k in 0 until 2) {
                val q = (p - k * 0.12f).coerceIn(0f, 1f)
                drawCircle(col.copy(alpha = (1f - q) * 0.55f), radius = q * w * 0.9f, center = Offset(w / 2f, h * 0.3f), style = Stroke(3.dp.toPx() * (1f - q) + 1f))
            }
        }
        when (effect) {
            "fx_sparkle" -> for (i in 0 until ((22 * dens).toInt().coerceAtLeast(2))) {
                val a = abs(sin((t * 2f + rnd(i, 1)) * PI.toFloat()))
                sparkle(Offset(w * rnd(i, 2), h * rnd(i, 3)), 4.dp.toPx() + 9.dp.toPx() * rnd(i, 4) * a, if (i % 3 == 0) Color.White else Gold, a)
            }
            "fx_bubbles" -> for (i in 0 until ((16 * dens).toInt().coerceAtLeast(2))) {
                val y = (t * (0.5f + rnd(i, 1)) + rnd(i, 2)) % 1f
                val r = 4.dp.toPx() + 10.dp.toPx() * rnd(i, 3)
                val x = w * rnd(i, 4) + sin((y * 6f + i) * PI.toFloat()) * 8.dp.toPx()
                val o = Offset(x, h * (1f - y))
                val al = 1f - y
                drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF9BE7FF).copy(alpha = 0.35f * al)), o, r), r, o)
                drawCircle(Brush.sweepGradient(listOf(Color(0xFF9BE7FF).copy(alpha = 0.8f * al), Color(0xFFFFB3F0).copy(alpha = 0.5f * al), Color(0xFF9BFFD0).copy(alpha = 0.7f * al), Color(0xFF9BE7FF).copy(alpha = 0.8f * al)), o), r, o, style = Stroke(1.5.dp.toPx()))
                drawArc(Color.White.copy(alpha = 0.8f * al), 200f, 60f, false, Offset(o.x - r * 0.65f, o.y - r * 0.65f), Size(r * 1.3f, r * 1.3f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
            }
            "fx_petals" -> for (i in 0 until ((14 * dens).toInt().coerceAtLeast(2))) {
                val y = (t * (0.35f + 0.5f * rnd(i, 1)) + rnd(i, 2)) % 1f
                val x = w * rnd(i, 3) + sin((y * 3f + rnd(i, 5)) * 2f * PI.toFloat()) * 18.dp.toPx()
                val r = 6.dp.toPx() + 4.dp.toPx() * rnd(i, 6)
                val o = Offset(x, h * y)
                rotate(y * 360f * (if (i % 2 == 0) 1f else -1f), o) {
                    val pt = Path().apply {
                        moveTo(o.x, o.y - r)
                        cubicTo(o.x + r * 0.9f, o.y - r * 0.4f, o.x + r * 0.6f, o.y + r * 0.8f, o.x, o.y + r)
                        cubicTo(o.x - r * 0.6f, o.y + r * 0.8f, o.x - r * 0.9f, o.y - r * 0.4f, o.x, o.y - r)
                    }
                    drawPath(pt, Brush.linearGradient(listOf(Color(0xFFFFD6E7), Color(0xFFFF7FB0)), Offset(o.x, o.y - r), Offset(o.x, o.y + r)), alpha = 0.9f)
                    drawLine(Color(0xFFFF5C9A).copy(alpha = 0.5f), Offset(o.x, o.y - r * 0.8f), Offset(o.x, o.y + r * 0.8f), 1.dp.toPx())
                }
            }
            "fx_snow" -> for (i in 0 until ((26 * dens).toInt().coerceAtLeast(2))) {
                val y = (t * (0.25f + 0.5f * rnd(i, 1)) + rnd(i, 2)) % 1f
                val x = w * rnd(i, 3) + sin((y * 3f + i) * PI.toFloat()) * 10.dp.toPx()
                val r = 1.5.dp.toPx() + 3.dp.toPx() * rnd(i, 4)
                val o = Offset(x, h * y)
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0f)), o, r * 1.7f), r * 1.7f, o)
                if (r > 3.dp.toPx()) rotate(y * 180f, o) { for (k in 0 until 3) { val a = (PI * k / 3).toFloat(); drawLine(Color.White.copy(alpha = 0.9f), Offset(o.x - cos(a) * r * 1.5f, o.y - sin(a) * r * 1.5f), Offset(o.x + cos(a) * r * 1.5f, o.y + sin(a) * r * 1.5f), 0.9.dp.toPx(), StrokeCap.Round) } }
            }
            "fx_rain" -> for (i in 0 until ((30 * dens).toInt().coerceAtLeast(2))) {
                val y = (t * (1.6f + 1.2f * rnd(i, 1)) * 2f + rnd(i, 2)) % 1f
                val x = w * rnd(i, 3) + y * 14.dp.toPx()
                val a0 = Offset(x - 5.dp.toPx(), h * y - 18.dp.toPx())
                val a1 = Offset(x, h * y)
                drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(0xFFB5DCFF).copy(alpha = 0.75f)), a0, a1), a0, a1, 1.5.dp.toPx(), StrokeCap.Round)
                if (y > 0.9f) drawOval(Color(0xFFB5DCFF).copy(alpha = (1f - y) * 6f), Offset(x - 6.dp.toPx() * (y - 0.9f) * 10f, h - 2.dp.toPx()), Size(12.dp.toPx() * (y - 0.9f) * 10f, 3.dp.toPx()), style = Stroke(1.dp.toPx()))
            }
            "fx_stars" -> for (i in 0 until ((26 * dens).toInt().coerceAtLeast(2))) {
                val a = abs(sin((t * 2f + rnd(i, 1)) * PI.toFloat()))
                sparkle(Offset(w * rnd(i, 2), h * rnd(i, 3)), (3.dp.toPx() + 7.dp.toPx() * rnd(i, 4)) * (0.4f + 0.6f * a), if (i % 2 == 0) Color.White else Color(0xFFB3D4FF), 0.3f + 0.7f * a)
            }
            "fx_hearts" -> for (i in 0 until ((12 * dens).toInt().coerceAtLeast(2))) {
                val y = (t * (0.3f + 0.5f * rnd(i, 1)) + rnd(i, 2)) % 1f
                val x = w * rnd(i, 3) + sin((y * 3f + i) * PI.toFloat()) * 12.dp.toPx()
                val o = Offset(x, h * (1f - y))
                val r = 4.dp.toPx() + 6.dp.toPx() * rnd(i, 4)
                val al = 1f - y * 0.7f
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFF5A8A).copy(alpha = 0.35f * al), Color.Transparent), o, r * 2.4f), r * 2.4f, o)
                heart(o, r, Color(0xFFFF5A8A).copy(alpha = 0.9f * al))
                drawCircle(Color.White.copy(alpha = 0.75f * al), r * 0.2f, Offset(o.x - r * 0.55f, o.y - r * 0.5f))
            }
            "fx_fireflies" -> for (i in 0 until ((14 * dens).toInt().coerceAtLeast(2))) {
                val a = (t * 2f * PI + rnd(i, 1) * 6.28f).toFloat()
                val x = w * rnd(i, 2) + cos(a * (1 + i % 3)) * 16.dp.toPx()
                val y = h * rnd(i, 3) + sin(a * (1 + (i + 1) % 3)) * 12.dp.toPx()
                val g = 0.35f + 0.65f * abs(sin((t * 3f + rnd(i, 4)) * PI.toFloat()))
                drawCircle(Brush.radialGradient(listOf(Color(0xFFD7FF4D).copy(alpha = 0.7f * g), Color.Transparent), Offset(x, y), 9.dp.toPx()), 9.dp.toPx(), Offset(x, y))
                drawCircle(Color(0xFFF4FFB0).copy(alpha = g), 1.8.dp.toPx(), Offset(x, y))
            }
            "fx_confetti" -> for (i in 0 until ((22 * dens).toInt().coerceAtLeast(2))) {
                val y = (t * (0.4f + 0.6f * rnd(i, 1)) + rnd(i, 2)) % 1f
                val x = w * rnd(i, 3) + sin((y * 4f + i) * PI.toFloat()) * 10.dp.toPx()
                val col = listOf(Color(0xFFFFD23F), Color(0xFFFF5A8A), Color(0xFF4FC3F7), Color(0xFF8CFF6B), Color(0xFFC77DFF))[i % 5]
                val flip = abs(cos((y * 6f + i) * PI.toFloat()))
                val o = Offset(x, h * y)
                rotate(y * 360f + i * 30f, o) {
                    if (i % 4 == 0) drawLine(col, Offset(o.x, o.y - 6.dp.toPx()), Offset(o.x + 3.dp.toPx() * flip, o.y + 6.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                    else drawRect(col.copy(alpha = 0.55f + 0.45f * flip), Offset(o.x - 3.5.dp.toPx(), o.y - 2.5.dp.toPx() * flip), Size(7.dp.toPx(), 5.dp.toPx() * flip + 0.5f))
                }
            }
            "fx_frost" -> {
                // serpihan es jatuh berputar
                for (i in 0 until (30 * dens).toInt().coerceAtLeast(3)) {
                    val y = (t * (0.2f + 0.45f * rnd(i, 1)) + rnd(i, 2)) % 1f
                    val x = w * rnd(i, 3) + sin((y * 2.5f + i) * PI.toFloat()) * 14.dp.toPx()
                    val r = 2.dp.toPx() + 4.5.dp.toPx() * rnd(i, 4)
                    rotate(y * 540f * (if (i % 2 == 0) 1f else -1f), Offset(x, h * y)) {
                        val d = Path().apply { moveTo(x, h * y - r * 1.5f); lineTo(x + r, h * y); lineTo(x, h * y + r * 1.5f); lineTo(x - r, h * y); close() }
                        drawPath(d, Color(0xFFE8F8FF).copy(alpha = 0.85f))
                        drawPath(d, Color(0xFF7FD3FF).copy(alpha = 0.9f), style = Stroke(0.8.dp.toPx()))
                    }
                }
                // kilau biru es
                for (i in 0 until (8 * dens).toInt().coerceAtLeast(2)) {
                    val a = abs(sin((t * 2f + rnd(i, 7)) * PI.toFloat()))
                    star(Offset(w * rnd(i, 8), h * rnd(i, 9)), 3.dp.toPx() + 6.dp.toPx() * a, Color(0xFFB7ECFF).copy(alpha = a * 0.9f))
                }
            }
            "fx_demon" -> {
                demonFxExtra(t, dens)
                // asap gelap naik
                for (i in 0 until ((7 * dens).toInt().coerceAtLeast(2))) {
                    val y = (t * (0.18f + 0.2f * rnd(i, 1)) + rnd(i, 2)) % 1f
                    drawCircle(Color(0xFF2A0A3E).copy(alpha = 0.30f * (1f - y)), 26.dp.toPx() * (0.6f + y), Offset(w * rnd(i, 3) + sin((y * 2f + i) * PI.toFloat()) * 14.dp.toPx(), h * (1.05f - y)))
                }
                // bara
                for (i in 0 until ((24 * dens).toInt().coerceAtLeast(2))) {
                    val y = (t * (0.35f + 0.6f * rnd(i, 4)) + rnd(i, 5)) % 1f
                    val x = w * rnd(i, 6) + sin((y * 3f + i) * PI.toFloat()) * 8.dp.toPx()
                    drawCircle(Color(0xFFFF8A3D).copy(alpha = 0.9f * (1f - y)), 1.2.dp.toPx() + 2.2.dp.toPx() * rnd(i, 7), Offset(x, h * (1f - y)))
                }
                // kilat ungu sesekali
                if (sin(t * 2f * PI.toFloat() * 3f) > 0.93f) {
                    var x = w * (0.25f + 0.5f * ((t * 5f) % 1f))
                    val path = Path().apply { moveTo(x, 0f) }
                    for (k in 1..6) { x += (rnd(k, 9) - 0.5f) * w * 0.18f; path.lineTo(x, h * 0.5f * k / 6f) }
                    drawPath(path, Color(0xFFC58BFF), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            "fx_storm", "fx_slayer", "fx_phoenix", "fx_void" -> drawOwnerFx(effect, t, dens)
            "fx_matrix" -> for (i in 0 until ((16 * dens).toInt().coerceAtLeast(2))) {
                val head = (t * (0.7f + 0.8f * rnd(i, 1)) * 2f + rnd(i, 2)) % 1.4f
                val x = w * (i + 0.5f) / 16f
                for (k in 0 until 11) {
                    val y = (head - k * 0.04f) * h
                    if (y in 0f..h) {
                        val col = if (k == 0) Color(0xFFE8FFEF) else Color(0xFF00FF66)
                        if (k == 0) drawCircle(Brush.radialGradient(listOf(Color(0xFF00FF66).copy(alpha = 0.5f), Color.Transparent), Offset(x + 1.5.dp.toPx(), y), 10.dp.toPx()), 10.dp.toPx(), Offset(x + 1.5.dp.toPx(), y))
                        drawRect(col.copy(alpha = (1f - k / 11f) * 0.9f), Offset(x, y), Size(3.dp.toPx(), 7.dp.toPx()))
                    }
                }
            }
            "fx_embers" -> for (i in 0 until ((20 * dens).toInt().coerceAtLeast(2))) {
                val y = (t * (0.4f + 0.8f * rnd(i, 1)) + rnd(i, 2)) % 1f
                val x = w * rnd(i, 3) + sin((y * 4f + i) * PI.toFloat()) * 10.dp.toPx()
                val o = Offset(x, h * (1f - y))
                val r = 1.5.dp.toPx() + 2.5.dp.toPx() * rnd(i, 4)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFF8A3D).copy(alpha = 0.5f * (1f - y)), Color.Transparent), o, r * 3.5f), r * 3.5f, o, blendMode = BlendMode.Plus)
                drawLine(Brush.linearGradient(listOf(Color(0xFFFF5A1F).copy(alpha = 0.6f * (1f - y)), Color.Transparent), o, Offset(o.x, o.y + r * 5f)), o, Offset(o.x, o.y + r * 5f), r * 0.8f, StrokeCap.Round)
                drawCircle(Color(0xFFFFE9A0).copy(alpha = 1f - y), r * 0.8f, o)
            }
        }
        if (entrance && effect in HeroEffects && hero.value < 1f) drawHeroIntro(effect, hero.value)
    }
}

private fun effectColor(id: String): Color = when (id) {
    "fx_sparkle" -> Gold
    "fx_bubbles" -> Color(0xFF9BE7FF)
    "fx_petals" -> Color(0xFFFF9FC6)
    "fx_embers" -> Color(0xFFFF8A3D)
    "fx_snow" -> Color.White
    "fx_rain" -> Color(0xFF6CB4FF)
    "fx_stars" -> Color(0xFFB3D4FF)
    "fx_hearts" -> Color(0xFFFF5A8A)
    "fx_fireflies" -> Color(0xFFD7FF4D)
    "fx_confetti" -> Color(0xFFFFD23F)
    "fx_demon" -> Color(0xFFE0102A)
    "fx_storm" -> Color(0xFF5FA8FF)
    "fx_slayer" -> Color(0xFFFFD36A)
    "fx_phoenix" -> Color(0xFFFF8A1F)
    "fx_void" -> Color(0xFF9B4DFF)
    "fx_frost" -> Color(0xFF9FE3FF)
    else -> Color(0xFF00FF66)
}

// ============================================================ gelembung chat

/** mode: 0 statis, 1 kilau menyapu, 2 tepi berdenyut, 3 gradasi bergeser. */
class BubbleSpec(val colors: List<Color>, val text: Color = Color.White, val border: Color? = null, val anim: Int = 0)

val BubbleSpecs = mapOf(
    "bubble_mono" to BubbleSpec(listOf(Color(0xFF3A3F4A), Color(0xFF2B2F38)), border = Color.White.copy(alpha = 0.14f)),
    "bubble_ocean" to BubbleSpec(listOf(Color(0xFF1565C0), Color(0xFF29B6F6))),
    "bubble_mint" to BubbleSpec(listOf(Color(0xFF00897B), Color(0xFF4DD0A1))),
    "bubble_sunset" to BubbleSpec(listOf(Color(0xFFFF6B6B), Color(0xFFFFA45B))),
    "bubble_candy" to BubbleSpec(listOf(Color(0xFFFF7EB6), Color(0xFFB388FF))),
    "bubble_midnight" to BubbleSpec(listOf(Color(0xFF141E30), Color(0xFF243B55)), border = Color(0x5586A8FF)),
    "bubble_sakura" to BubbleSpec(listOf(Color(0xFFFFC2DA), Color(0xFFFF9EC4)), text = Color(0xFF4A1530)),
    "bubble_neon" to BubbleSpec(listOf(Color(0xFF0A0F2A), Color(0xFF14153D)), border = Color(0xFF29F0FF), anim = 2),
    "bubble_lava" to BubbleSpec(listOf(Color(0xFF7A0F0F), Color(0xFFFF5A1F)), anim = 1),
    "bubble_aurora" to BubbleSpec(listOf(Color(0xFF00C9A7), Color(0xFF845EC2), Color(0xFFFF6F91)), anim = 3),
    "bubble_galaxy" to BubbleSpec(listOf(Color(0xFF0B0C2A), Color(0xFF4B2A9A), Color(0xFFB5179E)), border = Color(0x66FFFFFF), anim = 3),
    "bubble_demon" to BubbleSpec(listOf(Color(0xFF14020A), Color(0xFF7A0A1E), Color(0xFFD4142B)), text = Color(0xFFFFE3D0), border = Color(0xFFFF3B30), anim = 5),
    "bubble_storm" to BubbleSpec(OwnerBubbleColors.getValue("bubble_storm"), text = Color(0xFFEAF6FF), anim = 6),
    "bubble_slayer" to BubbleSpec(OwnerBubbleColors.getValue("bubble_slayer"), text = Color(0xFFFFF8E0), anim = 6),
    "bubble_phoenix" to BubbleSpec(OwnerBubbleColors.getValue("bubble_phoenix"), text = Color(0xFFFFF1D0), anim = 6),
    "bubble_void" to BubbleSpec(OwnerBubbleColors.getValue("bubble_void"), text = Color(0xFFF1E4FF), anim = 6),
    "bubble_gold" to BubbleSpec(listOf(Color(0xFF8A6410), Color(0xFFE2B007), Color(0xFFFFE9A0)), text = Color(0xFF2B1D00), anim = 1)
)

/** Latar gelembung chat kosmetik. [id] null / tidak dikenal: pakai [fallback] biasa. */
@Composable
fun CosmeticBubble(id: String?, shape: Shape, modifier: Modifier = Modifier, fallback: Brush? = null, content: @Composable BoxScope.() -> Unit) {
    val spec = id?.let { BubbleSpecs[it] }
    if (spec != null && spec.anim == 5) { DemonBubble(shape, modifier, spec, content); return }
    if (spec != null && spec.anim == 6 && id != null) { OwnerBubble(id, shape, modifier, content); return }
    if (spec == null) {
        Box(modifier.clip(shape).then(if (fallback != null) Modifier.background(fallback) else Modifier), content = content)
        return
    }
    val t = if (spec.anim != 0) rememberCosmeticClock() else 0f
    Box(
        modifier.clip(shape).drawWithContent {
            val w = size.width
            val h = size.height
            val brush = if (spec.anim == 3)
                Brush.linearGradient(spec.colors + spec.colors.first(), Offset(w * (t * 2f - 1f), 0f), Offset(w * (t * 2f), h), androidx.compose.ui.graphics.TileMode.Mirror)
            else Brush.linearGradient(spec.colors, Offset(0f, 0f), Offset(w, h))
            drawRect(brush)
            // kilap kaca: terang di atas, gelap di bawah
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.04f), Color.Transparent), 0f, h * 0.6f))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)), h * 0.5f, h))
            bubbleDeco(id, t, w, h)
            if (spec.anim == 1 || spec.anim == 5) {
                val x = ((t * 1.6f) % 1.6f - 0.3f) * w
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.30f), Color.Transparent), startX = x - w * 0.15f, endX = x + w * 0.15f))
            }
            drawContent()
            val b = spec.border
            if (b == null) {
                val rr0 = (shape as? RoundedCornerShape)?.let { 22.dp.toPx() } ?: 16.dp.toPx()
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.08f))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(rr0), style = Stroke(1.dp.toPx()))
            }
            if (b != null) {
                val a = if (spec.anim == 2 || spec.anim == 5) 0.45f + 0.55f * abs(sin(t * 2 * PI.toFloat())) else 1f
                val r = (shape as? RoundedCornerShape)?.let { 22.dp.toPx() } ?: 16.dp.toPx()
                drawRoundRect(b.copy(alpha = b.alpha * a), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r), style = Stroke(1.4.dp.toPx()))
            }
        },
        content = content
    )
}

/** Hiasan kecil di dalam gelembung chat sesuai temanya. */
private fun DrawScope.bubbleDeco(id: String?, t: Float, w: Float, h: Float) {
    val dp = 1.dp.toPx()
    when (id) {
        "bubble_sakura" -> {
            blossom(Offset(w - 14 * dp, 13 * dp), 9 * dp, 20f + t * 40f, Color(0xFFFFF0F6), Color(0xFFFF7FB0))
            blossom(Offset(w - 32 * dp, h - 10 * dp), 6 * dp, -15f, Color(0xFFFFF0F6), Color(0xFFFF7FB0))
        }
        "bubble_ocean" -> for (i in 0 until 4) {
            val y = (t * (0.4f + 0.2f * i) + i * 0.25f) % 1f
            drawCircle(Color.White.copy(alpha = 0.5f * (1f - y)), (2f + i) * dp, Offset(w * (0.15f + 0.22f * i), h * (1f - y)), style = Stroke(1.dp.toPx()))
        }
        "bubble_mint" -> for (i in 0 until 3) {
            drawOval(Color.White.copy(alpha = 0.18f), Offset(w - (20 + 18 * i) * dp, h * 0.1f + 6 * i * dp), Size(14 * dp, 7 * dp))
        }
        "bubble_sunset" -> {
            val sc = Offset(w - 16 * dp, h - 4 * dp)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9A0).copy(alpha = 0.6f), Color.Transparent), sc, 40 * dp), 40 * dp, sc)
        }
        "bubble_candy" -> for (i in 0 until 8) {
            val c = listOf(Color(0xFFFFF176), Color(0xFF80F0FF), Color(0xFFFFFFFF), Color(0xFFFFB3D9))[i % 4]
            drawCircle(c.copy(alpha = 0.75f), 2 * dp, Offset(w * rnd(i, 1), h * rnd(i, 2)))
        }
        "bubble_midnight", "bubble_galaxy" -> for (i in 0 until 8) {
            val a = abs(sin((t * 2f + rnd(i, 1)) * PI.toFloat()))
            sparkle(Offset(w * rnd(i, 2), h * rnd(i, 3)), 4 * dp * a, Color.White, a)
        }
        "bubble_lava" -> for (i in 0 until 6) {
            val y = (t * (0.5f + rnd(i, 4)) + rnd(i, 5)) % 1f
            drawCircle(Color(0xFFFFC857).copy(alpha = 1f - y), (1f + 1.5f * rnd(i, 6)) * dp, Offset(w * rnd(i, 7), h * (1f - y)))
        }
        "bubble_gold" -> {
            for (i in -4 until 24) drawLine(Color.White.copy(alpha = 0.08f), Offset(i * 14 * dp, 0f), Offset(i * 14 * dp + h, h), 1f)
            val a = abs(sin(t * PI.toFloat() * 2f))
            sparkle(Offset(w - 14 * dp, 12 * dp), 6 * dp * a, Color.White, a)
        }
        "bubble_neon" -> drawRoundRect(Color(0xFF29F0FF).copy(alpha = 0.12f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(22 * dp), style = Stroke(6 * dp))
    }
}

fun bubbleTextColor(id: String?): Color? = id?.let { BubbleSpecs[it]?.text }

// ============================================================ nama

/** Nama dengan gradasi emas kalau pemiliknya memakai kosmetik emas. */
@Composable
fun CosmeticName(
    text: String, eq: Equipped?, modifier: Modifier = Modifier, color: Color = Color.White,
    fontSize: TextUnit = 14.sp, fontWeight: FontWeight = FontWeight.SemiBold, maxLines: Int = 1
) {
    val style = if (eq?.gold == true)
        TextStyle(brush = Brush.horizontalGradient(listOf(GoldLight, Gold, GoldLight)), fontSize = fontSize, fontWeight = FontWeight.Bold)
    else TextStyle(color = color, fontSize = fontSize, fontWeight = fontWeight)
    Text(text, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier)
}


/**
 * Gelembung Raja Iblis: gelembung merah-hitam berurat api, dan seekor naga bertengger di tepi atasnya
 * (ekornya menjuntai & berayun, sesekali menyemburkan api kecil). Ruang di atas gelembung disediakan untuk naga.
 */
@Composable
private fun DemonBubble(shape: Shape, modifier: Modifier, spec: BubbleSpec, content: @Composable BoxScope.() -> Unit) {
    val t = rememberCosmeticClock()
    val perch = 30.dp
    Box(
        modifier.drawWithContent {
            drawContent()
            val u = 5.2.dp.toPx()
            // panjang naga dibatasi: bubble panjang tidak membuat naganya ikut memanjang
            val len = (size.width * 0.9f).coerceIn(70.dp.toPx(), 150.dp.toPx())
            drawLyingDragon(size.width * 0.04f + 3f * u, perch.toPx(), len - 3f * u, u, t)
        }
    ) {
        Box(
            Modifier.padding(top = perch).clip(shape).drawWithContent {
                drawDemonBubbleInterior(t)
                drawDemonBubbleDetail(t)
                demonBubbleExtra(t)
                drawContent()
                drawDemonBubbleBorder(t, 22.dp.toPx())
                drawDemonBubbleGems(t)
            },
            content = content
        )
    }
}
