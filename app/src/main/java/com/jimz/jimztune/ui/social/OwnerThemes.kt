package com.jimz.jimztune.ui.social

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.pow
import kotlin.math.roundToInt
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Empat set owner (mythic) selain Raja Iblis. Tiap tema: bingkai, plat nama, efek profil (+ adegan pembuka), gelembung.
 *  storm   = Dewa Petir
 *  slayer  = Pembunuh Naga (pedang baja & cahaya suci)
 *  phoenix = Burung Api
 *  void    = Kegelapan (lubang hitam)
 * Semua gerakan memakai kelipatan bulat dari jam 6 detik supaya mulus berulang.
 */
internal val OwnerFx = setOf("fx_storm", "fx_slayer", "fx_phoenix", "fx_void")

private const val OT = (2 * PI).toFloat()
private fun otr(i: Int, k: Int): Float { val x = sin(i * 12.9898 + k * 78.233) * 43758.5453; return (x - floor(x)).toFloat() }
private fun otEase(x: Float): Float { val c = x.coerceIn(0f, 1f); return c * c * (3f - 2f * c) }
private fun otLerp(a: Float, b: Float, f: Float) = a + (b - a) * f

internal fun ownerThemeOf(id: String): String? = when {
    id.endsWith("_storm") -> "storm"
    id.endsWith("_slayer") -> "slayer"
    id.endsWith("_phoenix") -> "phoenix"
    id.endsWith("_void") -> "void"
    else -> null
}

private val StormDark = Color(0xFF040818)
private val StormMid = Color(0xFF1B3FB8)
private val StormHi = Color(0xFF5FA8FF)
private val StormCore = Color(0xFFEAF6FF)
private val Steel0 = Color(0xFF14161D)
private val Steel1 = Color(0xFF3A404F)
private val Steel2 = Color(0xFF9AA4B8)
private val Holy = Color(0xFFFFF4C8)
private val SlayGold = Color(0xFFFFD36A)
private val Fire0 = Color(0xFF1A0300)
private val Fire1 = Color(0xFFD13A00)
private val Fire2 = Color(0xFFFF8A1F)
private val Fire3 = Color(0xFFFFE27A)
private val Void0 = Color(0xFF010004)
private val Void1 = Color(0xFF2B0A55)
private val Void2 = Color(0xFF9B4DFF)
private val Void3 = Color(0xFFE6C6FF)

// ================================================================== alat gambar

private fun otBolt(a: Offset, b: Offset, seed: Int, jag: Float, segs: Int = 8): Path {
    val p = Path()
    p.moveTo(a.x, a.y)
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = max(sqrt(dx * dx + dy * dy), 1f)
    val nx = -dy / len
    val ny = dx / len
    for (k in 1 until segs) {
        val f = k / segs.toFloat()
        val o = (otr(seed, k) - 0.5f) * jag
        p.lineTo(a.x + dx * f + nx * o, a.y + dy * f + ny * o)
    }
    p.lineTo(b.x, b.y)
    return p
}

private fun DrawScope.otDrawBolt(path: Path, glow: Color, core: Color, wd: Float, alpha: Float) {
    if (alpha <= 0f) return
    drawPath(path, glow.copy(alpha = 0.16f * alpha), style = Stroke(wd * 7f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Plus)
    drawPath(path, glow.copy(alpha = 0.34f * alpha), style = Stroke(wd * 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Plus)
    drawPath(path, glow.copy(alpha = alpha), style = Stroke(wd * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, core.copy(alpha = alpha), style = Stroke(wd * 0.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Gumpalan cahaya lembut (gradien radial, saling menambah) untuk api, ledakan, kilau. */
private fun DrawScope.otPuff(c: Offset, r: Float, col: Color, a: Float) {
    if (a <= 0.01f || r < 0.5f) return
    drawCircle(Brush.radialGradient(listOf(col.copy(alpha = a.coerceAtMost(1f)), col.copy(alpha = 0f)), c, r), r, c, blendMode = BlendMode.Plus)
}

/** Bulu burung api: pangkal [b], arah [ang] (radian layar), panjang [len], lebar [wd], lengkung [bend]. */
private fun DrawScope.otFeather(b: Offset, ang: Float, len: Float, wd: Float, bend: Float, c0: Color, c1: Color) {
    val dx = cos(ang)
    val dy = sin(ang)
    val nx = -dy
    val ny = dx
    fun P(f: Float, side: Float, bd: Float) = Offset(b.x + dx * len * f + nx * (wd * side + bend * bd), b.y + dy * len * f + ny * (wd * side + bend * bd))
    val path = Path().apply {
        moveTo(b.x, b.y)
        val a1 = P(0.3f, 1.0f, 0.1f); val a2 = P(0.78f, 0.95f, 0.6f); val tip = P(1f, 0f, 1f)
        cubicTo(a1.x, a1.y, a2.x, a2.y, tip.x, tip.y)
        val b1 = P(0.8f, -0.7f, 0.6f); val b2 = P(0.3f, -0.9f, 0.1f)
        cubicTo(b1.x, b1.y, b2.x, b2.y, b.x, b.y)
        close()
    }
    val tip = P(1f, 0f, 1f)
    drawPath(path, Brush.linearGradient(listOf(c0, c1), b, tip))
    drawLine(Color.White.copy(alpha = 0.35f), b, tip, (wd * 0.12f).coerceAtLeast(0.6f), StrokeCap.Round)
}

/** Pedang menunjuk ke arah [ang] (radian) dari pangkal gagang [base]. */
private fun DrawScope.otSword(base: Offset, ang: Float, len: Float, wd: Float, alpha: Float = 1f) {
    rotate(degrees = ang * 180f / PI.toFloat(), pivot = base) {
        val g = base.x + len * 0.2f
        drawLine(SlayGold.copy(alpha = alpha), base, Offset(g, base.y), wd * 0.9f, StrokeCap.Round)
        drawLine(SlayGold.copy(alpha = alpha), Offset(g, base.y - wd * 2.3f), Offset(g, base.y + wd * 2.3f), wd * 0.9f, StrokeCap.Round)
        val blade = Path().apply {
            moveTo(g, base.y - wd * 0.85f)
            lineTo(base.x + len * 0.93f, base.y - wd * 0.7f)
            lineTo(base.x + len, base.y)
            lineTo(base.x + len * 0.93f, base.y + wd * 0.7f)
            lineTo(g, base.y + wd * 0.85f)
            close()
        }
        drawPath(blade, Holy.copy(alpha = 0.28f * alpha), style = Stroke(wd * 2.4f, join = StrokeJoin.Round), blendMode = BlendMode.Plus)
        drawPath(blade, Brush.verticalGradient(listOf(Color.White.copy(alpha = alpha), Steel2.copy(alpha = alpha), Steel1.copy(alpha = alpha)), startY = base.y - wd, endY = base.y + wd))
        drawLine(Color.White.copy(alpha = 0.9f * alpha), Offset(g, base.y - wd * 0.6f), Offset(base.x + len * 0.94f, base.y - wd * 0.5f), wd * 0.12f, StrokeCap.Round)
        drawCircle(Color(0xFF5CC8FF).copy(alpha = alpha), wd * 0.55f, Offset(g, base.y))
        drawCircle(Color.White.copy(alpha = 0.8f * alpha), wd * 0.2f, Offset(g - wd * 0.1f, base.y - wd * 0.1f))
        drawLine(Steel1.copy(alpha = 0.55f * alpha), Offset(g, base.y), Offset(base.x + len * 0.92f, base.y), wd * 0.22f)
        drawCircle(SlayGold.copy(alpha = alpha), wd * 0.75f, base)
    }
}

private fun DrawScope.otStar(c: Offset, r: Float, col: Color) {
    drawLine(col, Offset(c.x - r, c.y), Offset(c.x + r, c.y), r * 0.22f, StrokeCap.Round)
    drawLine(col, Offset(c.x, c.y - r), Offset(c.x, c.y + r), r * 0.22f, StrokeCap.Round)
    drawCircle(col, r * 0.28f, c)
}

/** Siluet satu lidah api: badan bulat di pangkal, melengkung berkelok (S), ujung membulat dan menekuk, bukan runcing lurus. */
private fun otFlamePath(b: Offset, tip: Offset, wd: Float, k: Float, seed: Float): Path {
    val dx = tip.x - b.x
    val dy = tip.y - b.y
    val len = max(sqrt(dx * dx + dy * dy), 1f)
    val nx = -dy / len
    val ny = dx / len
    val bend = sin(seed * 12.9898f) * wd * 1.6f
    val curl = cos(seed * 7.31f) * wd * 1.8f
    val n = 14
    val lx = FloatArray(n + 1); val ly = FloatArray(n + 1); val rx = FloatArray(n + 1); val ry = FloatArray(n + 1)
    for (i in 0..n) {
        val f = i / n.toFloat()
        val off = bend * sin(f * PI.toFloat()) + curl * f * f * f
        val cx = b.x + dx * f + nx * off
        val cy = b.y + dy * f + ny * off
        val w = wd * k * (0.4f + 0.6f * sin(f * PI.toFloat() * 0.85f)) * (1f - f).coerceAtLeast(0f).pow(0.55f)
        val f2 = min(1f, f + 0.02f)
        val o2 = bend * sin(f2 * PI.toFloat()) + curl * f2 * f2 * f2
        val tx = dx * (f2 - f) + nx * (o2 - off)
        val ty = dy * (f2 - f) + ny * (o2 - off)
        val tl = max(sqrt(tx * tx + ty * ty), 1e-4f)
        val px = -ty / tl
        val py = tx / tl
        lx[i] = cx + px * w; ly[i] = cy + py * w
        rx[i] = cx - px * w; ry[i] = cy - py * w
    }
    return Path().apply {
        moveTo(lx[0], ly[0])
        for (i in 1..n) lineTo(lx[i], ly[i])
        for (i in n downTo 0) lineTo(rx[i], ry[i])
        close()
    }
}

/** Lidah api berlapis: halo, badan [outer], tengah campuran, inti terang [inner]; bentuk berkelok dan hidup. */
private fun DrawScope.otFlame(b: Offset, tip: Offset, wd: Float, outer: Color, inner: Color) {
    val seed = b.x * 0.013f + b.y * 0.017f
    val w0 = wd * 1.15f
    val mid = lerp(outer, inner, 0.55f).copy(alpha = outer.alpha)
    fun shrink(f: Float) = Offset(b.x + (tip.x - b.x) * f, b.y + (tip.y - b.y) * f)
    drawPath(otFlamePath(b, tip, w0, 1.35f, seed), Brush.linearGradient(listOf(outer.copy(alpha = outer.alpha * 0.5f), outer.copy(alpha = 0f)), b, tip), blendMode = BlendMode.Plus)
    drawPath(otFlamePath(b, tip, w0, 1.0f, seed), Brush.linearGradient(listOf(outer, outer.copy(alpha = outer.alpha * 0.55f)), b, tip))
    drawPath(otFlamePath(b, shrink(0.88f), w0, 0.62f, seed), Brush.linearGradient(listOf(mid, mid.copy(alpha = mid.alpha * 0.7f)), b, tip))
    val ct = shrink(0.74f)
    drawPath(otFlamePath(b, ct, w0, 0.34f, seed), Brush.linearGradient(listOf(inner, inner.copy(alpha = inner.alpha * 0.6f)), b, ct), blendMode = BlendMode.Plus)
    drawCircle(Brush.radialGradient(listOf(inner.copy(alpha = inner.alpha * 0.6f), Color.Transparent), b, wd * 2.2f), wd * 2.2f, b, blendMode = BlendMode.Plus)
}

// ================================================================== BINGKAI

internal fun DrawScope.drawOwnerFrame(id: String, t: Float, c: Offset, sw: Float, rr: Float) {
    when (ownerThemeOf(id)) {
        "storm" -> stormFrame(t, c, sw, rr)
        "slayer" -> slayerFrame(t, c, sw, rr)
        "phoenix" -> phoenixFrame(t, c, sw, rr)
        "void" -> voidFrame(t, c, sw, rr)
    }
    ownerFrameDetail(id, t, c, sw, rr)
}

private fun DrawScope.stormFrame(t: Float, c: Offset, sw: Float, rr: Float) {
    val tick = floor(t * 14f).toInt()
    val pulse = 0.5f + 0.5f * abs(sin(t * OT * 2f))
    // cincin awan petir: gumpalan gelap bersorot terang di sisi kiri atas, berputar pelan
    for (i in 0 until 18) {
        val a = OT * i / 18f + t * OT
        val p = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
        val pr = sw * (0.85f + 0.35f * ((i * 7) % 5) / 5f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF465680).copy(alpha = 0.95f), Color.Transparent), p, pr * 1.5f), pr * 1.5f, p)
        val hp = Offset(p.x - pr * 0.25f, p.y - pr * 0.3f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF9AB0D8).copy(alpha = 0.55f + 0.25f * pulse), Color.Transparent), hp, pr * 0.9f), pr * 0.9f, hp)
    }
    drawCircle(Color(0xFF78E1FF).copy(alpha = 0.45f + 0.3f * pulse), rr - sw * 0.45f, c, style = Stroke(sw * 0.09f))
    // petir bercabang ke luar, berkedip tiap beberapa frame
    for (i in 0 until 6) {
        val a = OT * i / 6f + 0.35f + (tick % 3) * 0.1f
        val dx = cos(a)
        val dy = sin(a)
        val nx = -dy
        val ny = dx
        val path = Path()
        for (k in 0..7) {
            val f = k / 7f
            val r = rr + sw * 0.2f + sw * 2.2f * f
            val off = if (k == 0 || k == 7) 0f else (otr(i * 13 + k, tick) - 0.5f) * sw * 0.55f
            val x = c.x + dx * r + nx * off
            val y = c.y + dy * r + ny * off
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        otDrawBolt(path, StormHi, StormCore, sw * 0.16f, if (otr(i, tick) > 0.3f) 1f else 0.25f)
    }
    val sa = t * OT
    val sp = Offset(c.x + cos(sa) * rr, c.y + sin(sa) * rr)
    otPuff(sp, sw * 1.1f, StormHi, 0.7f)
    drawCircle(Color.White, sw * 0.3f, sp)
}

private fun DrawScope.slayerFrame(t: Float, c: Offset, sw: Float, rr: Float) {
    // sinar suci berputar di belakang cincin
    rotate(t * 360f, c) {
        for (i in 0 until 24) {
            val a = OT * i / 24f
            val l = rr + sw * (if (i % 2 == 1) 1.9f else 1.4f)
            val r0 = rr + sw * 0.5f
            val w = 0.05f
            val ray = Path().apply {
                moveTo(c.x + cos(a - w) * r0, c.y + sin(a - w) * r0)
                lineTo(c.x + cos(a) * l, c.y + sin(a) * l)
                lineTo(c.x + cos(a + w) * r0, c.y + sin(a + w) * r0)
                close()
            }
            drawPath(ray, Color(0xFFFFECAA).copy(alpha = 0.5f), blendMode = BlendMode.Plus)
        }
    }
    drawCircle(Brush.sweepGradient(listOf(Color(0xFFD2DEEB), Color(0xFF78889E), Color(0xFFE8F0FA), Color(0xFF64748C), Color(0xFFD2DEEB)), center = c), rr, c, style = Stroke(sw * 0.9f))
    drawCircle(SlayGold, rr + sw * 0.5f, c, style = Stroke(sw * 0.1f))
    drawCircle(SlayGold, rr - sw * 0.5f, c, style = Stroke(sw * 0.1f))
    for (i in 0 until 36) {
        val a = OT * i / 36f
        val r0 = rr - sw * 0.38f
        val r1 = rr - sw * (if (i % 3 == 0) 0.05f else 0.2f)
        drawLine(Color(0xFF3C4660).copy(alpha = 0.9f), Offset(c.x + cos(a) * r0, c.y + sin(a) * r0), Offset(c.x + cos(a) * r1, c.y + sin(a) * r1), sw * 0.045f)
    }
    for (i in 0 until 4) {
        val a = OT * i / 4f + OT / 8f
        otSword(Offset(c.x + cos(a) * (rr + sw * 0.5f), c.y + sin(a) * (rr + sw * 0.5f)), a, sw * 2.1f, sw * 0.15f)
    }
    for (i in 0 until 8) {
        val a = OT * i / 8f
        drawCircle(if (i % 2 == 1) Color(0xFF5AC8FF) else SlayGold, sw * 0.14f, Offset(c.x + cos(a) * rr, c.y + sin(a) * rr))
    }
    val pulse = 0.5f + 0.5f * sin(t * OT)
    drawCircle(Holy.copy(alpha = 0.12f + 0.14f * pulse), rr + sw * 1.0f, c, style = Stroke(sw * 0.5f), blendMode = BlendMode.Plus)
    drawArc(Color.White.copy(alpha = 0.7f), t * 360f, 38f, false, Offset(c.x - rr, c.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(sw * 0.4f, cap = StrokeCap.Round))
}

private fun DrawScope.phoenixFrame(t: Float, c: Offset, sw: Float, rr: Float) {
    // sayap kecil berlapis di kiri-kanan cincin
    for (side in 0 until 2) {
        val sg = if (side == 0) -1f else 1f
        for (layer in 0 until 3) {
            val n = intArrayOf(9, 7, 5)[layer]
            val reach = floatArrayOf(3.0f, 2.1f, 1.2f)[layer]
            val c0 = when (layer) { 0 -> Color(0xFF961E0A); 1 -> Color(0xFF5A50BE); else -> Color(0xFFDC9632) }
            val c1 = when (layer) { 0 -> Fire2; 1 -> Color(0xFF3C8CDC); else -> Color(0xFFFFD76E) }
            for (i in 0 until n) {
                val f = i / (n - 1f)
                val deg = 15f + f * 70f
                val rad = deg * PI.toFloat() / 180f
                val ang = (if (sg > 0) -rad else PI.toFloat() + rad) + sin(t * OT + i) * 0.05f
                otFeather(Offset(c.x + sg * rr * 0.92f, c.y + rr * 0.05f), ang, sw * reach * (1f - 0.1f * f), sw * (0.5f - 0.08f * layer) * 0.8f, 0f, c0, c1.copy(alpha = 0.9f))
            }
        }
    }
    rotate(t * 360f, c) {
        drawCircle(Brush.sweepGradient(listOf(Fire1, Fire3, Fire2, Fire0, Fire1), center = c), rr, c, style = Stroke(sw * 0.9f))
    }
    for (pass in 0 until 2) {
        val k = if (pass == 0) 1f else 0.55f
        for (i in 0 until 14) {
            val a = OT * i / 14f
            val dx = cos(a)
            val dy = sin(a)
            val tx = -dy
            val ty = dx
            val flick = 0.5f + 0.5f * sin(t * OT * 2f + i * 1.7f)
            val len = sw * (0.55f + 0.4f * flick) * k
            val sway = sin(t * OT + i) * sw * 0.22f
            val b = Offset(c.x + dx * (rr + sw * 0.1f), c.y + dy * (rr + sw * 0.1f))
            val tip = Offset(c.x + dx * (rr + sw * 0.3f + len) + tx * sway, c.y + dy * (rr + sw * 0.3f + len) + ty * sway)
            otFlame(b, tip, sw * 0.26f, if (pass == 0) Fire2.copy(alpha = 0.85f) else Fire3, Fire3)
        }
    }
    drawCircle(Fire3.copy(alpha = 0.25f + 0.2f * abs(sin(t * OT * 2f))), rr - sw * 0.55f, c, style = Stroke(sw * 0.14f))
}

// ================================================================== LUBANG HITAM (dipakai bingkai, plat, efek, adegan)

/**
 * Lubang hitam bergaya film: bola hitam pekat, cincin foton tipis, cakram akresi miring yang kiri lebih terang (efek Doppler),
 * lengkung cahaya yang dibelokkan di atas dan bawah, dan butir-butir yang mengorbit lebih cepat di bagian dalam.
 * [t] jam 0..1 (6 dtk); semua putaran kelipatan bulat supaya berulang mulus.
 */
internal fun DrawScope.drawBlackHole(c: Offset, R: Float, t: Float, a: Float = 1f, sq: Float = 0.26f, tiltDeg: Float = -12f, rings: Int = 14) {
    if (R < 1f || a <= 0.01f) return
    val hot = Color(0xFFFFF5DC)
    val mid = Color(0xFFFF963C)
    val cool = Color(0xFF7828AA)
    fun dop(col: Color, k: Float) = Brush.sweepGradient(
        0f to col.copy(alpha = 0.08f * a * k), 0.25f to col.copy(alpha = 0.5f * a * k), 0.5f to col.copy(alpha = a * k),
        0.75f to col.copy(alpha = 0.5f * a * k), 1f to col.copy(alpha = 0.08f * a * k), center = c
    )
    drawCircle(Brush.radialGradient(listOf(Void2.copy(alpha = 0.5f * a), Color.Transparent), c, R * 5f), R * 5f, c)
    // lengkung cahaya (cakram belakang yang dibelokkan di sekeliling bola)
    drawCircle(dop(mid, 0.35f), R * 1.3f, c, style = Stroke(R * 0.55f))
    drawCircle(dop(mid, 0.6f), R * 1.28f, c, style = Stroke(R * 0.3f))
    drawCircle(dop(hot, 0.9f), R * 1.2f, c, style = Stroke(R * 0.1f))

    fun disk() {
        rotate(tiltDeg, c) {
            scale(1f, sq, c) {
                for (i in 0 until rings) {
                    val f = i / (rings - 1f)
                    val r = R * (1.4f + 2.1f * f)
                    val col = lerp(lerp(hot, mid, (f / 0.4f).coerceAtMost(1f)), cool, ((f - 0.4f) / 0.6f).coerceAtLeast(0f))
                    drawCircle(dop(col, (1f - f).pow(0.8f)), r, c, style = Stroke(R * 0.2f))
                }
                for (k in 0 until 18) {
                    val f = otr(k, 1)
                    val r = R * (1.45f + 1.9f * f)
                    val n = (6f - 4f * f).roundToInt().coerceAtLeast(1)
                    val ang = (t * n + otr(k, 2)) * 360f
                    val col = lerp(hot, mid, f)
                    drawArc(col.copy(alpha = a * (0.9f - 0.5f * f)), ang, 16f + 34f * otr(k, 3), false, Offset(c.x - r, c.y - r), Size(2f * r, 2f * r), style = Stroke(R * (0.07f + 0.05f * otr(k, 4)), cap = StrokeCap.Round))
                }
            }
        }
    }
    disk()
    // bola hitam + tepi sedikit keunguan
    drawCircle(Color.Black, R, c)
    drawCircle(Brush.radialGradient(listOf(Color.Transparent, Void1.copy(alpha = 0.55f * a)), c, R), R, c)
    // bagian depan cakram melintas di depan bola
    clipRect(top = c.y) { disk() }
    // cincin foton
    drawCircle(Void3.copy(alpha = 0.3f * a), R * 1.04f, c, style = Stroke(R * 0.14f))
    drawCircle(Color.White.copy(alpha = 0.92f * a), R * 1.03f, c, style = Stroke(R * 0.035f))
}


private fun DrawScope.voidFrame(t: Float, c: Offset, sw: Float, rr: Float) {
    drawCircle(Void0, rr, c, style = Stroke(sw * 0.95f))
    // lengkung cahaya berputar pelan
    rotate(t * 360f, c) {
        drawCircle(Brush.sweepGradient(0f to Color.Transparent, 0.3f to Void2.copy(alpha = 0.6f), 0.5f to Color.White.copy(alpha = 0.95f), 0.7f to Void2.copy(alpha = 0.6f), 1f to Color.Transparent, center = c), rr, c, style = Stroke(sw * 0.55f))
    }
    drawCircle(Void3.copy(alpha = 0.55f), rr - sw * 0.46f, c, style = Stroke(sw * 0.07f))
    // cakram miring yang melintas di belakang & depan foto
    rotate(-18f, c) {
        scale(1f, 0.3f, c) {
            drawCircle(Brush.sweepGradient(0f to Void2.copy(alpha = 0.1f), 0.5f to Color(0xFFFFB066).copy(alpha = 0.95f), 1f to Void2.copy(alpha = 0.1f), center = c), rr * 1.32f, c, style = Stroke(sw * 0.9f))
            drawCircle(Brush.sweepGradient(0f to Void2.copy(alpha = 0.05f), 0.5f to Color.White.copy(alpha = 0.9f), 1f to Void2.copy(alpha = 0.05f), center = c), rr * 1.32f, c, style = Stroke(sw * 0.3f))
        }
    }
    // butir yang tertarik masuk dengan ekor
    for (i in 0 until 8) {
        val base = OT * i / 8f
        val ang = base - t * OT * (1 + i % 3)
        val rad = rr + sw * (0.35f + 0.6f * ((i * 0.37f) % 1f))
        val p0 = Offset(c.x + cos(ang) * rad, c.y + sin(ang) * rad)
        val p1 = Offset(c.x + cos(ang + 0.35f) * rad, c.y + sin(ang + 0.35f) * rad)
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Void3), p1, p0), p1, p0, sw * 0.16f, StrokeCap.Round)
        drawCircle(Color.White.copy(alpha = 0.9f), sw * 0.12f, p0)
    }
    for (i in 0 until 6) {
        val an = OT * i / 6f + 0.4f
        val tw = abs(sin((t * 2f + otr(i, 4)) * PI.toFloat()))
        otStar(Offset(c.x + cos(an) * (rr + sw * 1.0f), c.y + sin(an) * (rr + sw * 1.0f)), sw * (0.22f + 0.22f * tw), Void3.copy(alpha = 0.4f + 0.6f * tw))
    }
}

// ================================================================== PLAT NAMA

internal fun DrawScope.drawOwnerPlate(id: String, t: Float) {
    when (ownerThemeOf(id)) {
        "storm" -> stormPlate(t)
        "slayer" -> slayerPlate(t)
        "phoenix" -> phoenixPlate(t)
        "void" -> voidPlate(t)
    }
    ownerPlateDetail(id, t)
}

private fun DrawScope.stormPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(StormDark, Color(0xFF143496), Color(0xFF060E30))))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))))
    // awan petir bergulung di atas
    for (i in 0 until 10) {
        val x = ((t + i / 10f) % 1f) * w * 1.2f - w * 0.1f
        val y = h * (0.1f + 0.15f * ((i * 7) % 4) / 4f)
        for (k in 0 until 4) {
            val cc = Offset(x + k * h * 0.22f, y + (k % 2) * h * 0.07f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF96AFE1).copy(alpha = 0.55f), Color.Transparent), cc, h * 0.3f), h * 0.3f, cc)
        }
    }
    // hujan miring
    for (i in 0 until 38) {
        val y = ((t * 2f + otr(i, 3)) % 1f) * h
        val x = w * otr(i, 4) + y * 0.35f
        drawLine(Color(0xFF8CBEFF).copy(alpha = 0.45f), Offset(x, y), Offset(x - h * 0.035f, y - h * 0.11f), 1.1f * dp)
    }
    // petir menyambar, berkedip
    val tick = floor(t * 10f).toInt()
    val on = tick % 3 != 1
    val bx = w * 0.62f - (tick % 4) * w * 0.015f
    otPuff(Offset(w * 0.58f, h * 0.4f), w * 0.17f, StormHi, if (on) 0.3f else 0.1f)
    otDrawBolt(otBolt(Offset(bx, 0f), Offset(w * 0.55f, h), 3 + tick % 4, h * 0.22f, 8), StormHi, StormCore, 1.8f * dp, if (on) 1f else 0.25f)
    drawLine(StormHi.copy(alpha = 0.8f), Offset(0f, h - 1.5f * dp), Offset(w, h - 1.5f * dp), 2f * dp)
}

private fun DrawScope.slayerPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(Color(0xFF1E222F), Color(0xFF76829A), Color(0xFFBEC8DA), Color(0xFF6E7A92), Color(0xFF1A1E2A))))
    for (i in 0 until 60) {
        val x = i * w / 60f
        drawLine(Color.White.copy(alpha = 0.07f), Offset(x, 0f), Offset(x - h * 0.33f, h), 1f * dp)
    }
    val b = Offset(w * 0.12f, h * 0.88f)
    val tp = Offset(w * 0.9f, h * 0.1f)
    val ang = atan2(tp.y - b.y, tp.x - b.x)
    val len = hypot(tp.x - b.x, tp.y - b.y)
    otSword(b, ang, len, h * 0.075f)
    // kilau menyapu
    val sx = (t % 1f) * w * 1.4f - w * 0.2f
    drawPath(Path().apply { moveTo(sx, 0f); lineTo(sx + h * 0.42f, 0f); lineTo(sx + h * 0.08f, h); lineTo(sx - h * 0.33f, h); close() }, Color.White.copy(alpha = 0.22f))
    // tanda rune tipis
    for (i in 0 until 14) {
        val x = w * (0.2f + 0.04f * i)
        drawLine(SlayGold.copy(alpha = 0.5f), Offset(x, h * 0.5f - 5f * dp), Offset(x, h * 0.5f + 5f * dp), 1.4f * dp)
    }
    // bingkai emas
    drawRect(SlayGold, Offset(0f, 0f), Size(w, 2.5f * dp))
    drawRect(SlayGold, Offset(0f, h - 2.5f * dp), Size(w, 2.5f * dp))
    for (x in floatArrayOf(10f * dp, w - 10f * dp)) for (y in floatArrayOf(8f * dp, h - 8f * dp)) drawCircle(SlayGold, 3.5f * dp, Offset(x, y))
}

private fun DrawScope.phoenixPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(Color(0xFF280604), Color(0xFF962208), Color(0xFF460C12))))
    val gc = Offset(w * 0.5f, h * 1.1f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFF961E).copy(alpha = 0.6f), Color.Transparent), gc, w * 0.55f), w * 0.55f, gc)
    // bulu emas samar di kanan
    for (i in 0 until 7) {
        val a = (200f + i * 10f) * PI.toFloat() / 180f
        val o = Offset(w * 0.9f, h * 0.9f)
        drawPath(Path().apply {
            moveTo(o.x, o.y)
            lineTo(o.x + cos(a) * h * 0.75f - 5f * dp, o.y + sin(a) * h * 0.75f)
            lineTo(o.x + cos(a) * h * 0.75f + 5f * dp, o.y + sin(a) * h * 0.75f)
            close()
        }, Color(0xFFFFD76E).copy(alpha = 0.3f))
    }
    // lidah api naik dari bawah
    for (i in 0 until 22) {
        val x = w * (i + 0.5f) / 22f
        val hh = h * (0.35f + 0.5f * ((i * 37) % 100) / 100f) * (0.75f + 0.25f * sin(t * OT * 2f + i))
        val sw = sin(t * OT + i) * 8f * dp
        otFlame(Offset(x, h), Offset(x + sw, h - hh), h * 0.06f, Fire2.copy(alpha = 0.85f), Fire3.copy(alpha = 0.9f))
    }
    // bara melayang
    for (i in 0 until 40) {
        val ph = (t * 2f + otr(i, 1)) % 1f
        otPuff(Offset(w * otr(i, 2) + sin((ph * 3f + i) * PI.toFloat()) * 8f * dp, h * (1f - ph)), (1.5f + 2.5f * otr(i, 3)) * dp, if (i % 3 == 0) Fire3 else Fire2, (1f - ph) * 0.9f)
    }
    drawRect(Color(0xFFFFD76E).copy(alpha = 0.9f), Offset(0f, 0f), Size(w, 2.4f * dp))
}

private fun DrawScope.voidPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(Void0, Color(0xFF0E0222), Void0)))
    val bh = Offset(w - h * 1.05f, h * 0.5f)
    for (i in 0 until 34) {
        val tw = abs(sin((t * 2f + otr(i, 1)) * PI.toFloat()))
        drawCircle(Color.White.copy(alpha = 0.2f + 0.7f * tw), (0.5f + otr(i, 2) * 1.1f) * dp, Offset(w * otr(i, 3), h * otr(i, 4)))
    }
    clipRect { drawBlackHole(bh, h * 0.24f, t, 0.95f, 0.3f, -10f, 10) }
    // lintasan butir yang tertarik ke lubang
    for (i in 0 until 14) {
        val ph = (t * 2f + otr(i, 5)) % 1f
        val r = (1f - ph).pow(1.4f) * w * 0.55f + h * 0.3f
        val ang = OT * otr(i, 6) + ph * ph * 7f
        val p0 = Offset(bh.x + cos(ang) * r, bh.y + sin(ang) * r * 0.4f)
        val ang1 = ang - 0.12f
        val p1 = Offset(bh.x + cos(ang1) * r * 1.03f, bh.y + sin(ang1) * r * 1.03f * 0.4f)
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Void3.copy(alpha = sin(ph * PI.toFloat()))), p1, p0), p1, p0, 1.3f * dp, StrokeCap.Round)
    }
    val sp = (t * 2f) % 1f
    if (sp < 0.3f) {
        val f = sp / 0.3f
        val s = Offset(w * 0.1f + w * 0.4f * f, h * 0.05f + h * 0.5f * f)
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White), Offset(s.x - 30f * dp, s.y - 12f * dp), s), Offset(s.x - 30f * dp, s.y - 12f * dp), s, 1.3f * dp)
    }
    drawRect(Void2.copy(alpha = 0.8f), Offset(1.2f * dp, 1.2f * dp), Size(w - 2.4f * dp, h - 2.4f * dp), style = Stroke(1.2f * dp))
}

// ================================================================== EFEK PROFIL (partikel)

internal fun DrawScope.drawOwnerFx(id: String, t: Float, dens: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    when (id) {
        "fx_storm" -> {
            drawRect(Brush.verticalGradient(listOf(StormDark.copy(alpha = 0.30f), Color.Transparent), endY = h * 0.5f))
            for (i in 0 until (40 * dens).toInt().coerceAtLeast(4)) {
                val y = ((t * 2f + otr(i, 1)) % 1f) * h
                val x = w * otr(i, 2) + y * 0.3f
                drawLine(StormHi.copy(alpha = 0.45f), Offset(x, y), Offset(x - 5f * dp, y - 16f * dp), 1.2f * dp)
            }
            val tick = floor(t * 8f).toInt()
            if (otr(tick, 3) > 0.82f) {
                val x = w * (0.15f + 0.7f * otr(tick, 4))
                otDrawBolt(otBolt(Offset(x, 0f), Offset(x + (otr(tick, 5) - 0.5f) * w * 0.2f, h * 0.55f), tick, w * 0.12f, 9), StormHi, StormCore, 2.2f * dp, 1f)
                drawRect(Color.White.copy(alpha = 0.07f))
            }
            // riak air di dasar layar + awan gelap melintas di atas
            for (i in 0 until 5) {
                val ph = (t * 2f + otr(i, 11)) % 1f
                val rx = w * otr(i, 12)
                drawOval(StormHi.copy(alpha = 0.35f * (1f - ph)), Offset(rx - ph * 26f * dp, h - 10f * dp - 4f * dp * otr(i, 13)), Size(ph * 52f * dp, ph * 10f * dp), style = Stroke(1f * dp))
            }
            for (i in 0 until 3) {
                val cx = ((t + i / 3f) % 1f) * w * 1.4f - w * 0.2f
                drawCircle(Brush.radialGradient(listOf(Color(0xFF0A1236).copy(alpha = 0.35f), Color.Transparent), Offset(cx, h * 0.05f), h * 0.18f), h * 0.18f, Offset(cx, h * 0.05f))
            }
        }
        "fx_slayer" -> {
            for (k in 0 until 3) {
                val x = w * (0.2f + 0.3f * k)
                val a = 0.05f + 0.04f * sin(t * OT + k * 2f)
                drawPath(Path().apply { moveTo(x - 10f * dp, 0f); lineTo(x + 10f * dp, 0f); lineTo(x + 70f * dp, h * 0.8f); lineTo(x - 40f * dp, h * 0.8f); close() }, Holy.copy(alpha = a))
            }
            for (i in 0 until (22 * dens).toInt().coerceAtLeast(3)) {
                val y = (t + otr(i, 1)) % 1f
                drawCircle(Holy.copy(alpha = 0.8f * sin(y * PI.toFloat())), (1f + 1.8f * otr(i, 2)) * dp, Offset(w * otr(i, 3) + sin((y * 2f + i) * PI.toFloat()) * 8f * dp, h * y))
            }
            for (i in 0 until (5 * dens).toInt().coerceAtLeast(1)) {
                val y = ((t + otr(i, 5)) % 1f)
                otSword(Offset(w * otr(i, 6), h * y), PI.toFloat() * 0.5f + sin((y * 2f + i) * PI.toFloat()) * 0.3f, 16f * dp, 2.2f * dp, 0.9f * sin(y * PI.toFloat()))
            }
            // lingkaran sihir emas samar berputar di dasar
            val mc = Offset(w * 0.5f, h * 0.97f)
            scale(1f, 0.28f, mc) {
                drawCircle(SlayGold.copy(alpha = 0.22f), w * 0.42f, mc, style = Stroke(1.4f * dp))
                drawCircle(SlayGold.copy(alpha = 0.15f), w * 0.34f, mc, style = Stroke(1f * dp))
                rotate(t * 360f, mc) {
                    for (i in 0 until 16) {
                        val a = OT * i / 16f
                        drawLine(SlayGold.copy(alpha = 0.3f), Offset(mc.x + cos(a) * w * 0.34f, mc.y + sin(a) * w * 0.34f), Offset(mc.x + cos(a) * w * 0.42f, mc.y + sin(a) * w * 0.42f), 1.2f * dp)
                    }
                }
            }
        }
        "fx_phoenix" -> {
            for (i in 0 until (26 * dens).toInt().coerceAtLeast(3)) {
                val y = (t * (1 + (i % 2)) + otr(i, 1)) % 1f
                otPuff(Offset(w * otr(i, 3) + sin((y * 3f + i) * PI.toFloat()) * 10f * dp, h * (1f - y)), (3f + 5f * otr(i, 2)) * dp, Fire2, 0.95f * (1f - y))
            }
            for (i in 0 until (7 * dens).toInt().coerceAtLeast(1)) {
                val y = (t + otr(i, 7)) % 1f
                val b = Offset(w * otr(i, 8) + sin((y * 2f + i) * PI.toFloat()) * 18f * dp, h * (1.05f - y))
                otFlame(b, Offset(b.x + 4f * dp, b.y - 20f * dp), 3.5f * dp, Fire2.copy(alpha = 0.8f * (1f - y)), Fire3.copy(alpha = 0.9f * (1f - y)))
            }
            // bulu api melayang naik
            for (i in 0 until (4 * dens).toInt().coerceAtLeast(1)) {
                val y = (t + otr(i, 21)) % 1f
                val b = Offset(w * otr(i, 22) + sin((y * 2f + i) * PI.toFloat()) * 22f * dp, h * (1.02f - y))
                otFeather(b, -PI.toFloat() / 2f + sin((y * 3f + i) * PI.toFloat()) * 0.5f, 22f * dp, 4f * dp, 5f * dp, Fire2.copy(alpha = 0.9f * (1f - y)), Fire3.copy(alpha = 0f))
            }
        }
        "fx_void" -> {
            val bhc = Offset(w * 0.74f, h * 0.34f)
            val R = min(w, h) * 0.14f
            drawBlackHole(bhc, R, t, 0.95f, 0.28f, -14f, 10)
            val maxR = max(w, h) * 0.8f
            for (i in 0 until (30 * dens).toInt().coerceAtLeast(4)) {
                val ph = (t + otr(i, 1)) % 1f
                val r = R * 1.5f + (1f - ph).pow(1.3f) * maxR
                val ang = OT * otr(i, 2) + ph * ph * 8f
                val p0 = Offset(bhc.x + cos(ang) * r, bhc.y + sin(ang) * r * 0.5f)
                val p1 = Offset(bhc.x + cos(ang - 0.18f) * r * 1.03f, bhc.y + sin(ang - 0.18f) * r * 1.03f * 0.5f)
                val al = sin(ph * PI.toFloat())
                drawLine(Brush.linearGradient(listOf(Color.Transparent, Void3.copy(alpha = al)), p1, p0), p1, p0, (1f + 1.4f * otr(i, 3)) * dp, StrokeCap.Round)
            }
            for (i in 0 until (16 * dens).toInt().coerceAtLeast(2)) {
                val tw = abs(sin((t * 2f + otr(i, 7)) * PI.toFloat()))
                drawCircle(Color.White.copy(alpha = 0.15f + 0.6f * tw), (0.6f + otr(i, 8)) * dp, Offset(w * otr(i, 9), h * otr(i, 10)))
            }
        }

    }
}

// ================================================================== ADEGAN PEMBUKA (hero) ~6,5 dtk

internal fun DrawScope.drawOwnerHero(id: String, p: Float) {
    val fade = 1f - ((p - 0.86f) / 0.14f).coerceIn(0f, 1f)
    if (fade <= 0f) return
    when (id) {
        "fx_storm" -> stormHero(p, fade)
        "fx_slayer" -> slayerHero(p, fade)
        "fx_phoenix" -> phoenixHero(p, fade)
        "fx_void" -> voidHero(p, fade)
    }
}





private fun DrawScope.voidHero(p: Float, fade: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val c = Offset(w * 0.5f, h * 0.38f)
    val open = otEase(p / 0.12f)
    val suck = otEase((p - 0.12f) / 0.43f)
    val collapse = otEase((p - 0.75f) / 0.07f)
    val r = w * 0.2f * open * (1f - collapse) * (1f + 0.12f * suck)
    drawRect(Color.Black.copy(alpha = 0.8f * open * (1f - 0.85f * otEase((p - 0.78f) / 0.12f)) * fade))
    // nebula berwarna, galaksi spiral di sudut, dan robekan ruang yang melebar jadi lubang
    val nebCols = intArrayOf(0xFF7828AA.toInt(), 0xFFB03CC8.toInt(), 0xFF3C64E0.toInt(), 0xFF7828AA.toInt(), 0xFF3CA0E0.toInt(), 0xFFB03CC8.toInt())
    for (i in 0 until 6) {
        val nc = Offset(w * (0.15f + 0.7f * otr(i, 1)) + sin(p * OT + i) * w * 0.03f, h * (0.1f + 0.7f * otr(i, 2)))
        otPuff(nc, w * (0.3f + 0.2f * otr(i, 3)), Color(nebCols[i]), 0.22f * open * fade)
    }
    val gal = Offset(w * 0.2f, h * 0.78f)
    for (i in 0 until 110) {
        val tt = i / 110f
        val ga = (i % 2) * PI.toFloat() + tt * 5.5f + p * 0.9f
        val gr = tt * w * 0.24f
        drawCircle(Color.White.copy(alpha = (0.9f - 0.6f * tt) * open * fade), (0.6f + otr(i, 4)) * dp, Offset(gal.x + cos(ga) * gr, gal.y + sin(ga) * gr * 0.45f))
    }
    otPuff(gal, w * 0.07f, Color(0xFFFFE0B0), 0.5f * open * fade)
    if (p < 0.16f) {
        val tl = h * 0.55f * otEase(p / 0.06f)
        val tw = w * 0.16f * otEase((p - 0.05f) / 0.09f) + 1.5f * dp
        val tear = Path().apply {
            moveTo(c.x, c.y - tl)
            quadraticBezierTo(c.x + tw, c.y, c.x, c.y + tl)
            quadraticBezierTo(c.x - tw, c.y, c.x, c.y - tl)
            close()
        }
        val ta = (1f - otEase((p - 0.1f) / 0.06f)) * fade
        drawPath(tear, Brush.verticalGradient(listOf(Color.White.copy(alpha = ta), Void3.copy(alpha = ta), Color.White.copy(alpha = ta)), c.y - tl, c.y + tl), blendMode = BlendMode.Plus)
        otPuff(c, tl * 0.8f, Void3, 0.5f * ta)
    }
    // bintang ditarik dan memanjang (lensa gravitasi)
    for (i in 0 until 80) {
        val ph = (p * 1.6f + otr(i, 1)) % 1f
        val rad = (1f - ph).pow(1.5f) * w * 0.9f * open + r * 1.6f
        val ang = OT * otr(i, 2) + ph * ph * 6f
        val p0 = Offset(c.x + cos(ang) * rad, c.y + sin(ang) * rad * 0.8f)
        val p1 = Offset(c.x + cos(ang - 0.22f * ph) * rad * 1.05f, c.y + sin(ang - 0.22f * ph) * rad * 1.05f * 0.8f)
        val al = sin(ph * PI.toFloat()) * 0.9f * fade * open
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Void3.copy(alpha = al)), p1, p0), p1, p0, (0.8f + 1.6f * otr(i, 3)) * dp, StrokeCap.Round)
    }
    // serpihan tampilan profil yang tersedot berputar masuk ke lubang
    if (p > 0.12f && p < 0.66f) for (i in 0 until 52) {
        val q = ((p - 0.12f) / 0.5f - otr(i, 5) * 0.35f).coerceIn(0f, 1f)
        if (q <= 0f || q >= 1f) continue
        val sx = w * otr(i, 6)
        val sy = h * otr(i, 7)
        val ang0 = atan2(sy - c.y, sx - c.x)
        val rad0 = hypot(sx - c.x, sy - c.y)
        val e = q.pow(1.6f)
        val rad = otLerp(rad0, r * 1.25f, e)
        val ang = ang0 + q.pow(1.2f) * 9f
        val pos = Offset(c.x + cos(ang) * rad, c.y + sin(ang) * rad * 0.8f)
        val tx = -sin(ang)
        val ty = cos(ang) * 0.8f
        val len = (6f + 46f * q) * dp
        val sz = (10f * (1f - q) + 2f) * dp
        val col = lerp(if (i % 2 == 0) Color.White else Void3, Color(0xFFFFB066), q)
        drawLine(col.copy(alpha = (0.9f - 0.3f * q) * fade), pos, Offset(pos.x - tx * len, pos.y - ty * len), sz, StrokeCap.Round)
    }
    drawBlackHole(c, r, (p * 6f) % 1f, fade * (1f - collapse), 0.27f, -14f, 16)
    // lubang menyempit lalu meledak: kilat, gelombang kejut, serpihan terlontar keluar
    if (p > 0.78f) {
        val s = ((p - 0.78f) / 0.22f).coerceIn(0f, 1f)
        drawRect(Color.White.copy(alpha = (1f - s * 4f).coerceAtLeast(0f).pow(2f) * 0.6f * fade))
        for (k in 0 until 3) {
            val sk = (s - k * 0.08f).coerceIn(0f, 1f)
            drawCircle(Void3.copy(alpha = (1f - sk) * fade), sk * w * (0.7f + 0.25f * k), c, style = Stroke((5f - 3f * sk) * dp))
        }
        for (i in 0 until 48) {
            val ang = OT * otr(i, 8)
            val rr = s * w * (0.15f + 0.8f * otr(i, 9))
            val o = Offset(c.x + cos(ang) * rr, c.y + sin(ang) * rr * 0.9f)
            otPuff(o, (3f + 4f * otr(i, 10)) * dp, if (i % 2 == 0) Void3 else Color(0xFFFFB066), (1f - s) * fade)
        }
    }
}

private fun DrawScope.stormHero(p: Float, fade: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val dark = otEase(p / 0.12f) * (1f - otEase((p - 0.84f) / 0.14f))
    drawRect(StormDark.copy(alpha = 0.78f * dark * fade))
    // awan badai yang bergeser, sesekali menyala dari dalam
    for (i in 0 until 9) {
        val x = ((otr(i, 1) + p * (0.15f + 0.2f * otr(i, 2))) % 1.3f - 0.15f) * w
        val y = h * (0.02f + 0.16f * otr(i, 3))
        val rr = w * (0.25f + 0.2f * otr(i, 4))
        val c = Offset(x, y)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF10163A).copy(alpha = 0.85f * dark * fade), Color.Transparent), c, rr), rr, c)
        if (otr(i, (p * 30f).toInt()) > 0.92f) otPuff(Offset(x, y + rr * 0.2f), rr * 0.8f, StormHi, 0.4f * dark * fade)
    }
    // hujan deras miring
    for (i in 0 until 90) {
        val ph = (p * 7f * (0.8f + 0.4f * otr(i, 1)) + otr(i, 2)) % 1f
        val x = w * otr(i, 3) + ph * w * 0.08f
        val y = ph * h
        drawLine(StormHi.copy(alpha = 0.35f * dark * fade), Offset(x, y), Offset(x - w * 0.012f, y - h * 0.035f), 1f * dp)
    }
    // pusaran awan badai berputar di sekeliling profil
    val vort = otEase((p - 0.08f) / 0.12f) * (1f - otEase((p - 0.8f) / 0.12f))
    if (vort > 0f) rotate(p * 720f, Offset(w * 0.5f, h * 0.38f)) {
        for (k in 0 until 3) {
            val cc = Offset(w * 0.5f, h * 0.38f)
            drawCircle(Brush.sweepGradient(0f to Color.Transparent, 0.35f to Color(0xFF1B2448).copy(alpha = 0.55f * vort * fade), 0.5f to StormHi.copy(alpha = 0.25f * vort * fade), 0.8f to Color.Transparent, 1f to Color.Transparent, center = cc), w * (0.3f + 0.16f * k), cc, style = Stroke(w * (0.14f - 0.03f * k)))
        }
    }
    // empat sambaran: makin besar, terakhir tepat di profil
    val starts = floatArrayOf(0.20f, 0.38f, 0.56f, 0.72f)
    for (k in 0 until 4) {
        val local = (p - starts[k]) / 0.09f
        if (local < 0f || local > 1f) continue
        val x = w * (0.3f + 0.13f * k)
        val tx = x + (otr(k, 9) - 0.5f) * w * 0.12f
        val ty = h * (0.36f + 0.03f * k)
        val tick = floor(local * 9f).toInt()
        val flick = if (tick % 2 == 0) 1f else 0.7f
        val a = (if (local < 0.5f) 1f else (1f - local) * 2f) * flick * fade
        val big = if (k == 3) 1.7f else 1f
        otDrawBolt(otBolt(Offset(x, -10f * dp), Offset(tx, ty), k * 5 + tick, w * 0.14f, 14), StormHi, StormCore, 3.4f * big * dp, a)
        for (b in 0 until 3) {
            val f = 0.25f + 0.22f * b
            val o = Offset(x + (tx - x) * f, ty * f)
            val sgn = if ((b + k) % 2 == 0) 1f else -1f
            otDrawBolt(otBolt(o, Offset(o.x + sgn * w * (0.12f + 0.06f * b), o.y + h * 0.1f), k * 9 + b + tick, w * 0.07f, 6), StormHi, StormCore, 1.5f * dp, a * 0.8f)
        }
        drawRect(Color.White.copy(alpha = (1f - local).coerceIn(0f, 1f) * (1f - local) * (if (k == 3) 0.75f else 0.4f) * fade))
        val rr = local * w * 0.4f
        drawCircle(StormHi.copy(alpha = (1f - local) * 0.8f * fade), rr, Offset(tx, ty), style = Stroke(3f * dp))
        otPuff(Offset(tx, ty), w * 0.22f, StormHi, (1f - local) * 0.5f * fade)
        // retakan listrik menjalar di layar dari titik sambar
        for (j in 0 until 6) {
            val ang = OT * j / 6f + k
            val len = w * (0.15f + 0.3f * otr(j, k + 3)) * (0.4f + 0.6f * local)
            otDrawBolt(otBolt(Offset(tx, ty), Offset(tx + cos(ang) * len, ty + sin(ang) * len * 0.8f), j * 3 + tick, w * 0.05f, 6), StormHi, StormCore, 1.2f * dp, (1f - local) * 0.9f * fade)
        }
    }
    // awan terbelah: berkas matahari emas turun, badai reda
    val sun = otEase((p - 0.84f) / 0.1f) * (1f - otEase((p - 0.96f) / 0.04f))
    if (sun > 0f) for (k in 0 until 5) {
        val x0 = w * (0.1f + 0.2f * k)
        val ray = Path().apply { moveTo(x0, 0f); lineTo(x0 + w * 0.1f, 0f); lineTo(x0 + w * 0.3f, h); lineTo(x0 - w * 0.05f, h); close() }
        drawPath(ray, Brush.verticalGradient(listOf(Color(0xFFFFE6A0).copy(alpha = 0.35f * sun * fade), Color.Transparent), 0f, h), blendMode = BlendMode.Plus)
    }
    // setelah sambaran terakhir: busur listrik mengitari profil
    if (p > 0.8f) {
        val tick = floor(p * 40f).toInt()
        val al = (1f - otEase((p - 0.82f) / 0.16f)) * fade
        for (i in 0 until 5) {
            if (otr(tick, i + 50) < 0.4f) continue
            val a0 = OT * i / 5f + p * 3f
            val c0 = Offset(w * 0.5f + cos(a0) * w * 0.42f, h * 0.38f + sin(a0) * h * 0.3f)
            val c1 = Offset(w * 0.5f + cos(a0 + 0.5f) * w * 0.42f, h * 0.38f + sin(a0 + 0.5f) * h * 0.3f)
            otDrawBolt(otBolt(c0, c1, tick + i, w * 0.05f, 8), StormHi, StormCore, 1.4f * dp, al)
        }
    }
}

private fun DrawScope.slayerHero(p: Float, fade: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val cx = w / 2f
    val land = 0.34f
    val fall = otEase((p - 0.16f) / (land - 0.16f))
    val len = h * 0.5f
    val impactY = h * 0.52f
    val tipY = otLerp(-h * 0.2f, impactY, fall)
    val dark = otEase(p / 0.1f) * (1f - otEase((p - 0.85f) / 0.13f))
    drawRect(Color.Black.copy(alpha = 0.5f * dark * fade))
    // naga mengamuk di belakang; saat pedang menghantam ia terbelah dua dan terlempar menjauh
    val du = w * 0.1f * (0.6f + 0.4f * otEase(p / 0.1f))
    val dpos = Offset(cx - 0.85f * du, h * 0.3f)
    if (p > 0.03f && p < 0.72f) {
        val sp = otEase((p - land) / 0.3f)
        val mouthO = 0.5f + 0.5f * sin(p * OT * 5f)
        if (p < land) dragonHead(dpos, Offset(1f, 0f), du, mouthO, p * 11f)
        else {
            val sh = 1f + 0.0f
            clipRect(right = cx) { translate(-sp * w * 0.7f, sp * h * 0.25f) { rotate(-18f * sp, Offset(cx, h * 0.3f)) { dragonHead(dpos, Offset(1f, 0f), du, 0.9f, p * 11f) } } }
            clipRect(left = cx) { translate(sp * w * 0.7f, sp * h * 0.15f) { rotate(14f * sp, Offset(cx, h * 0.3f)) { dragonHead(dpos, Offset(1f, 0f), du, 0.9f, p * 11f) } } }
        }
    }
    // berkas cahaya suci dari langit
    for (k in 0 until 4) {
        val x0 = w * (0.2f + 0.2f * k)
        val sway = sin(p * OT * 2f + k) * w * 0.03f
        val ray = Path().apply { moveTo(x0 + sway, 0f); lineTo(x0 + sway + w * 0.12f, 0f); lineTo(x0 + sway + w * 0.5f * (k - 1.5f) * 0.4f + w * 0.1f, h); lineTo(x0 + sway - w * 0.5f * (-(k - 1.5f)) * 0.4f - w * 0.02f, h); close() }
        drawPath(ray, Brush.verticalGradient(listOf(Holy.copy(alpha = 0.18f * dark * fade), Color.Transparent), 0f, h), blendMode = BlendMode.Plus)
    }
    if (p in 0.1f..land) drawRect(Brush.verticalGradient(listOf(Color.Transparent, Holy.copy(alpha = 0.55f * fade)), startY = 0f, endY = tipY.coerceAtLeast(1f)), Offset(cx - 5f * dp, 0f), Size(10f * dp, max(tipY, 0f)))
    val pulse = 0.4f + 0.3f * sin(p * OT * 6f)
    otPuff(Offset(cx, tipY - len * 0.3f), h * 0.5f, Holy, pulse * fade * (if (p < 0.12f) 0f else 1f))
    if (p > 0.1f) otSword(Offset(cx, tipY - len), PI.toFloat() / 2f, len, w * 0.03f, fade)
    if (p >= land) {
        val s = ((p - land) / (1f - land)).coerceIn(0f, 1f)
        drawRect(Color.White.copy(alpha = (1f - s * 7f).coerceAtLeast(0f).pow(2f) * 0.7f * fade))
        drawRect(Color.White.copy(alpha = (1f - s * 5f).coerceAtLeast(0f) * fade), Offset(cx - 3f * dp, 0f), Size(6f * dp, h))
        val impact = Offset(cx, impactY)
        for (k in 0 until 3) {
            val sk = (s * 4f - k * 0.25f).coerceIn(0f, 1f)
            drawCircle((if (k == 1) Holy else SlayGold).copy(alpha = (1f - sk) * fade), sk * w * (0.9f - 0.15f * k), impact, style = Stroke((5f - 2f * k) * dp * (1f - sk) + 1f * dp))
        }
        // retakan emas di "lantai" dan layar
        val crackA = (1f - otEase((s - 0.55f) / 0.4f)) * fade
        for (j in 0 until 9) {
            val ang = OT * j / 9f + 0.3f
            val ln = w * (0.35f + 0.4f * otr(j, 1)) * otEase(s * 6f)
            otDrawBolt(otBolt(impact, Offset(impact.x + cos(ang) * ln, impact.y + sin(ang) * ln * 0.75f), j * 7, w * 0.08f, 9), SlayGold, Color.White, 1.8f * dp, crackA * 0.9f)
        }
        // lingkaran sihir miring di bawah pedang
        val ra = otEase(s * 5f) * (1f - otEase((s - 0.8f) / 0.2f)) * fade
        rotate(0f, impact) {
            scale(1f, 0.3f, impact) {
                drawCircle(SlayGold.copy(alpha = 0.9f * ra), w * 0.38f, impact, style = Stroke(2.2f * dp))
                drawCircle(Holy.copy(alpha = 0.7f * ra), w * 0.3f, impact, style = Stroke(1.2f * dp))
                rotate(s * 360f * 2f, impact) {
                    for (i in 0 until 24) {
                        val a = OT * i / 24f
                        drawLine(SlayGold.copy(alpha = 0.85f * ra), Offset(impact.x + cos(a) * w * 0.3f, impact.y + sin(a) * w * 0.3f), Offset(impact.x + cos(a) * w * (if (i % 3 == 0) 0.38f else 0.34f), impact.y + sin(a) * w * (if (i % 3 == 0) 0.38f else 0.34f)), 1.6f * dp)
                    }
                }
                rotate(-s * 360f * 3f, impact) {
                    val star = Path()
                    for (i in 0..5) { val a = OT * ((i * 2) % 6) / 6f; val x = impact.x + cos(a) * w * 0.28f; val y = impact.y + sin(a) * w * 0.28f; if (i == 0) star.moveTo(x, y) else star.lineTo(x, y) }
                    drawPath(star, Holy.copy(alpha = 0.6f * ra), style = Stroke(1.3f * dp))
                }
            }
        }
        // pilar cahaya naik dari titik hantam
        val pw = w * 0.16f * (0.75f + 0.25f * sin(s * OT * 6f))
        val pa = otEase(s * 8f) * (1f - otEase((s - 0.7f) / 0.3f)) * fade
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Holy.copy(alpha = 0.5f * pa), Color.Transparent), cx - pw, cx + pw), Offset(cx - pw, 0f), Size(pw * 2f, impactY), blendMode = BlendMode.Plus)
        // serpihan cahaya naik
        for (i in 0 until 30) {
            val ph = (s * 3f + otr(i, 3)) % 1f
            otPuff(Offset(cx + (otr(i, 5) - 0.5f) * w * 0.7f, impactY - ph * h * 0.6f), (2.5f + 3f * otr(i, 4)) * dp, if (i % 3 == 0) SlayGold else Holy, (1f - ph) * 0.9f * fade * dark)
        }
    }
}

/** Burung api dari depan: ekor merak panjang bermata, tiga lapis sayap berbulu (jingga, biru-ungu, emas), leher melengkung, jambul api. [ph] = fase goyangan. */
private fun DrawScope.phoenixBird(px: Float, py: Float, s: Float, flap: Float, ph: Float, fade: Float) {
    val c = Offset(px, py)
    val Ember = Color(0xFFFF5A1A)
    val Gold = Color(0xFFFFD36A)
    val Violet = Color(0xFF5B4BB5)
    val Indigo = Color(0xFF2C2A7A)
    val Azure = Color(0xFF3C86D6)
    otPuff(c, s * 2.8f, Fire1, 0.42f * fade)
    otPuff(c, s * 1.5f, Fire3, 0.28f * fade)
    // lidah api mengalir di antara bulu ekor
    for (i in 0 until 7) {
        val f = (i - 3) / 3f
        val sw = sin(ph * OT + i * 1.3f) * s * 0.2f
        otFlame(Offset(px + f * s * 0.12f, py + s * 0.55f), Offset(px + f * s * 0.9f + sw, py + s * (2.6f + 0.35f * (1f - abs(f)))), s * 0.075f, Fire2.copy(alpha = 0.85f * fade), Fire3.copy(alpha = 0.8f * fade))
    }
    // ekor merak: sembilan bulu panjang melengkung dengan mata (ocellus) di ujung
    for (i in 0 until 9) {
        val f = (i - 4) / 4f
        val ang = PI.toFloat() / 2f + f * 0.66f + sin(ph * OT + i * 0.8f) * 0.07f
        val len = s * (3.0f - 0.9f * abs(f)) * (0.92f + 0.08f * sin(ph * OT + i))
        val base = Offset(px + f * s * 0.07f, py + s * 0.45f)
        val sway = sin(ph * OT + i * 0.9f) * s * 0.3f - f * s * 0.45f
        val col0 = if (i % 2 == 0) Violet else Azure
        otFeather(base, ang, len, s * 0.16f, sway, col0.copy(alpha = fade), Indigo.copy(alpha = 0f))
        val tip = Offset(base.x + cos(ang) * len * 0.93f - sin(ang) * sway * 0.93f, base.y + sin(ang) * len * 0.93f + cos(ang) * sway * 0.93f)
        drawCircle(Gold.copy(alpha = 0.95f * fade), s * 0.075f, tip)
        drawCircle(Ember.copy(alpha = fade), s * 0.052f, tip)
        drawCircle(Color(0xFF8A0F18).copy(alpha = fade), s * 0.026f, tip)
    }
    // sayap: tiga lapis, dari bulu utama jingga ke penutup biru-ungu dan bulu emas
    for (side in 0 until 2) {
        val sgn = if (side == 0) -1f else 1f
        val sh = Offset(px + sgn * s * 0.16f, py - s * 0.02f)
        for (layer in 0 until 3) {
            val count = intArrayOf(11, 9, 7)[layer]
            val reach = floatArrayOf(2.9f, 2.0f, 1.15f)[layer]
            for (i in 0 until count) {
                val t = i / (count - 1f)
                val a = (1.0f - t * 1.2f) + flap * 0.28f - layer * 0.04f
                val ang = if (sgn > 0) -a else PI.toFloat() + a
                val len = s * reach * (0.82f + 0.18f * sin(t * 2.6f + 0.9f)) * (1f - 0.12f * t)
                val c0 = when (layer) { 0 -> Color(0xFF9A1B0B); 1 -> Violet; else -> Color(0xFFE0922E) }
                val c1 = when (layer) { 0 -> Fire2; 1 -> Azure; else -> Gold }
                val curl = sgn * -s * 0.30f * (0.25f + 0.12f * i / count * 3f) * (if (flap > 0f) 1f else 0.75f)
                otFeather(sh, ang, len, s * (0.15f - 0.025f * layer), curl, c0.copy(alpha = fade), c1.copy(alpha = 0f))
            }
        }
        // garis tepi emas di sepanjang sayap
        for (i in 0 until 5) {
            val a = 1.35f - i * 0.28f + flap * 0.30f
            val ang = if (sgn > 0) -a else PI.toFloat() + a
            drawLine(Gold.copy(alpha = 0.55f * fade), sh, Offset(sh.x + cos(ang) * s * 1.3f, sh.y + sin(ang) * s * 1.3f), 1.2f * s * 0.02f)
        }
    }
    // badan & leher: ungu di punggung, jingga di dada
    val body = Path().apply {
        moveTo(px, py - s * 0.40f)
        cubicTo(px + s * 0.36f, py - s * 0.25f, px + s * 0.30f, py + s * 0.40f, px, py + s * 0.62f)
        cubicTo(px - s * 0.30f, py + s * 0.40f, px - s * 0.36f, py - s * 0.25f, px, py - s * 0.40f)
        close()
    }
    drawPath(body, Brush.verticalGradient(listOf(Fire3.copy(alpha = fade), Fire2.copy(alpha = fade), Violet.copy(alpha = fade), Indigo.copy(alpha = fade)), py - s * 0.40f, py + s * 0.62f))
    // sisik bulu dada
    for (r in 0 until 5) for (k in 0 until 3 + r) {
        val y = py - s * 0.18f + r * s * 0.1f
        val x = px + (k - (2 + r) / 2f) * s * 0.075f
        drawArc(Gold.copy(alpha = 0.55f * fade), 0f, 180f, false, Offset(x - s * 0.035f, y), Size(s * 0.07f, s * 0.06f), style = Stroke(s * 0.012f))
    }
    drawPath(Path().apply { moveTo(px, py - s * 0.15f); cubicTo(px + s * 0.1f, py, px + s * 0.08f, py + s * 0.3f, px, py + s * 0.4f); cubicTo(px - s * 0.08f, py + s * 0.3f, px - s * 0.1f, py, px, py - s * 0.15f); close() }, Color.White.copy(alpha = 0.28f * fade))
    // kepala
    val hc = Offset(px, py - s * 0.52f)
    drawCircle(Brush.radialGradient(listOf(Fire3.copy(alpha = fade), Fire2.copy(alpha = fade)), hc, s * 0.18f), s * 0.18f, hc)
    drawPath(Path().apply { moveTo(px - s * 0.075f, hc.y + s * 0.02f); quadraticTo(px, hc.y + s * 0.30f, px + s * 0.075f, hc.y + s * 0.02f); close() }, Color(0xFFFFB02E).copy(alpha = fade))
    for (e in intArrayOf(-1, 1)) {
        val ec = Offset(px + e * s * 0.075f, hc.y - s * 0.02f)
        drawCircle(Azure.copy(alpha = fade), s * 0.045f, ec)
        drawCircle(Color.White.copy(alpha = fade), s * 0.028f, ec)
        drawCircle(Color(0xFF0B1A3A).copy(alpha = fade), s * 0.013f, ec)
    }
    // jambul api
    for (i in 0 until 7) {
        val f = (i - 3) / 3f
        otFeather(Offset(px + f * s * 0.05f, hc.y - s * 0.12f), -PI.toFloat() / 2f + f * 0.6f, s * (0.85f - 0.14f * abs(f)), s * 0.07f, f * s * 0.14f + sin(ph * OT + i) * s * 0.05f, Fire2.copy(alpha = fade), Gold.copy(alpha = 0f))
    }
}

private fun DrawScope.phoenixHero(p: Float, fade: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val c = Offset(w * 0.5f, h * 0.38f)
    val flap = sin(p * OT * 14f)
    // dinding api naik dari bawah layar
    val wall = otEase(p / 0.25f) * (1f - otEase((p - 0.78f) / 0.18f))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Fire1.copy(alpha = 0.35f * wall * fade)), h * 0.4f, h), blendMode = BlendMode.Plus)
    for (i in 0 until 30) {
        val x = w * (i + 0.5f) / 30f
        val hh = h * (0.12f + 0.2f * otr(i, 1)) * wall * (0.7f + 0.3f * sin(p * OT * 9f + i))
        otFlame(Offset(x, h + 6f * dp), Offset(x + sin(p * OT * 5f + i) * 14f * dp, h - hh), w * 0.03f, Fire2.copy(alpha = 0.7f * fade), Fire3.copy(alpha = 0.8f * fade))
    }
    for (i in 0 until 40) {
        val ph = (p * 2.2f + otr(i, 1)) % 1f
        otPuff(Offset(w * otr(i, 2) + sin((ph * 3f + i) * PI.toFloat()) * 12f * dp, h * (1f - ph)), (3f + 5f * otr(i, 3)) * dp, if (i % 3 == 0) Fire3 else Fire2, (1f - ph) * 0.8f * wall * fade)
    }
    // lintasan terbang: melintas di langit, berputar, lalu menukik ke profil
    when {
        p in 0.04f..0.3f -> {
            // lahir dari bola api: bola berdenyut, retak cahaya, lalu burung mengembang dan terbang ke atas
            val orb = otEase((p - 0.04f) / 0.12f)
            if (p < 0.2f) {
                val rr = w * 0.07f * (0.5f + 0.5f * orb) * (1f + 0.12f * sin(p * OT * 18f))
                otPuff(c, rr * 3.2f, Fire1, 0.6f * orb * fade)
                otPuff(c, rr * 1.6f, Fire3, 0.9f * orb * fade)
                drawCircle(Color(0xFFFFF6D0).copy(alpha = fade), rr * 0.7f, c)
                for (j in 0 until 10) {
                    val an = OT * j / 10f + p * 2f
                    val ln = rr * (1.2f + 2.2f * orb) * (0.7f + 0.3f * sin(p * OT * 9f + j))
                    drawLine(Fire3.copy(alpha = 0.8f * orb * fade), Offset(c.x + cos(an) * rr * 0.8f, c.y + sin(an) * rr * 0.8f), Offset(c.x + cos(an) * ln, c.y + sin(an) * ln), 2f * dp, StrokeCap.Round, blendMode = BlendMode.Plus)
                }
            } else {
                val bq = otEase((p - 0.2f) / 0.06f)
                val up = otEase((p - 0.25f) / 0.05f)
                drawCircle(Fire3.copy(alpha = (1f - bq) * fade), bq * w * 0.6f, c, style = Stroke(5f * dp * (1f - bq) + 1f * dp))
                phoenixBird(c.x, otLerp(c.y, -h * 0.25f, up), w * 0.27f * bq * (1f - 0.55f * up), flap, p * 4f, fade)
            }
        }
        p in 0.3f..0.58f -> {
            val q = otEase((p - 0.3f) / 0.28f)
            val x = otLerp(-w * 0.15f, w * 1.15f, q)
            val y = h * (0.75f - 0.55f * sin(q * PI.toFloat()) )
            val bank = (if (q < 0.5f) -14f else 14f)
            rotate(bank, Offset(x, y)) { phoenixBird(x, y, w * 0.12f, flap, p * 4f, fade) }
        }
        p in 0.58f..0.72f -> {
            val q = otEase((p - 0.58f) / 0.14f)
            val x = otLerp(w * 1.15f, c.x, q) + sin(q * PI.toFloat()) * w * 0.1f
            val y = otLerp(h * 0.2f, c.y, q)
            val s = otLerp(w * 0.12f, w * 0.27f, q)
            phoenixBird(x, y, s, flap, p * 4f, fade)
        }
        p >= 0.72f -> {
            val hover = sin(p * OT * 3f) * w * 0.012f
            phoenixBird(c.x, c.y + hover, w * 0.27f * (1f + 0.04f * sin(p * OT * 6f)), flap * 0.8f, p * 3f, fade)
        }
    }
    // kedatangan: cincin api, kilat, lalu hujan bara
    if (p > 0.72f) {
        val b = ((p - 0.72f) / 0.28f).coerceIn(0f, 1f)
        drawRect(Color(0xFFFFE9B0).copy(alpha = (1f - b * 6f).coerceAtLeast(0f).pow(2f) * 0.5f * fade))
        for (k in 0 until 2) {
            val bk = (b * 2.2f - k * 0.2f).coerceIn(0f, 1f)
            drawCircle(Fire3.copy(alpha = (1f - bk) * fade), bk * w * 0.9f, c, style = Stroke(5f * dp * (1f - bk) + 1f * dp))
        }
        for (i in 0 until 36) {
            val an = OT * i / 36f
            val r = b * w * (0.2f + 0.5f * otr(i, 1))
            otPuff(Offset(c.x + cos(an) * r, c.y + sin(an) * r + b * b * h * 0.2f), (3f + 3f * otr(i, 2)) * dp, Fire3, (1f - b) * fade)
        }
    }
}

// ================================================================== GELEMBUNG CHAT

internal val OwnerBubbleColors: Map<String, List<Color>> = mapOf(
    "bubble_storm" to listOf(StormDark, Color(0xFF0E2A80), StormMid),
    "bubble_slayer" to listOf(Steel0, Steel1, Color(0xFF6B7488)),
    "bubble_phoenix" to listOf(Fire0, Color(0xFF8A1A00), Fire1),
    "bubble_void" to listOf(Void0, Color(0xFF14043A), Void1)
)

private fun bubbleAccent(id: String): Color = when (ownerThemeOf(id)) {
    "storm" -> StormHi
    "slayer" -> SlayGold
    "phoenix" -> Fire3
    else -> Void2
}

@Composable
internal fun OwnerBubble(id: String, shape: Shape, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val t = rememberCosmeticClock()
    Box(
        modifier.clip(shape).drawWithContent {
            drawOwnerBubbleInterior(id, t)
            drawOwnerBubbleDeco(id, t)
            ownerBubbleDetail(id, t)
            drawContent()
            drawOwnerBubbleBorder(id, t, 22.dp.toPx())
        },
        content = content
    )
}

private fun DrawScope.drawOwnerBubbleInterior(id: String, t: Float) {
    val cols = OwnerBubbleColors[id] ?: return
    drawRect(Brush.linearGradient(cols, Offset(0f, 0f), Offset(size.width, size.height)))
    val sx = ((t % 1f) * 1.6f - 0.3f) * size.width
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent), startX = sx - size.width * 0.15f, endX = sx + size.width * 0.15f))
    // kilap kaca: sorot di atas, bayangan lembut di dasar
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.Transparent), 0f, size.height * 0.5f))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)), size.height * 0.55f, size.height))
}

private fun DrawScope.drawOwnerBubbleDeco(id: String, t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    when (ownerThemeOf(id)) {
        "storm" -> {
            for (i in 0 until 5) drawCircle(Color(0xFF0A1236).copy(alpha = 0.25f), h * 0.5f, Offset(((t + otr(i, 1)) % 1f) * w * 1.3f - w * 0.15f, h * otr(i, 2)))
            for (i in 0 until 12) {
                val y = ((t * 2f + otr(i, 7)) % 1f) * h
                val x = w * otr(i, 8) + y * 0.3f
                drawLine(Color(0xFF8CBEFF).copy(alpha = 0.4f), Offset(x, y), Offset(x - 3f * dp, y - 9f * dp), 1f * dp)
            }
            val tick = floor(t * 6f).toInt()
            if (otr(tick, 3) > 0.7f) {
                val x = w * (0.15f + 0.7f * otr(tick, 4))
                otDrawBolt(otBolt(Offset(x, 0f), Offset(x + (otr(tick, 5) - 0.5f) * w * 0.2f, h), tick, h * 0.5f, 6), StormHi, StormCore, 1.2f * dp, 0.9f)
            }
        }
        "slayer" -> {
            var x = 18f * dp
            while (x < w) { drawLine(Color.Black.copy(alpha = 0.18f), Offset(x, 0f), Offset(x, h), 1f * dp); x += 46f * dp }
            otSword(Offset(w - 6f * dp, 6f * dp), PI.toFloat() * 0.75f, min(h * 0.6f, 26f * dp), 1.8f * dp, 0.55f)
            val g = 7f * dp
            for (sx in floatArrayOf(0f, 1f)) for (sy in floatArrayOf(0f, 1f)) {
                val cx = if (sx == 0f) 5f * dp else w - 5f * dp
                val cy = if (sy == 0f) 5f * dp else h - 5f * dp
                val dxs = if (sx == 0f) 1f else -1f
                val dys = if (sy == 0f) 1f else -1f
                drawLine(SlayGold.copy(alpha = 0.85f), Offset(cx, cy), Offset(cx + dxs * g, cy), 1.4f * dp)
                drawLine(SlayGold.copy(alpha = 0.85f), Offset(cx, cy), Offset(cx, cy + dys * g), 1.4f * dp)
                drawCircle(SlayGold, 1.5f * dp, Offset(cx, cy))
            }
            drawCircle(Holy.copy(alpha = 0.06f + 0.05f * sin(t * OT)), h * 0.9f, Offset(w * 0.1f, h * 0.2f))
        }
        "phoenix" -> {
            val gcn = Offset(w * 0.5f, h * 1.15f)
            drawCircle(Brush.radialGradient(listOf(Fire2.copy(alpha = 0.45f), Color.Transparent), gcn, w * 0.6f), w * 0.6f, gcn)
            for (i in 0 until 10) {
                val bx = w * (i + 0.5f) / 10f
                val flick = 0.5f + 0.5f * sin(t * OT * 3f + i * 2.3f)
                otFlame(Offset(bx, h + 2f * dp), Offset(bx + sin(t * OT * 2f + i) * 2f * dp, h - h * 0.28f * flick - 3f * dp), w / 10f * 0.4f, Fire2.copy(alpha = 0.55f), Fire3.copy(alpha = 0.6f))
            }
            for (i in 0 until 6) {
                val y = (t + otr(i, 1)) % 1f
                drawCircle(Fire3.copy(alpha = 0.9f * (1f - y)), 1.2f * dp, Offset(w * otr(i, 2), h * (1f - y)))
            }
        }
        "void" -> {
            drawCircle(Brush.radialGradient(listOf(Color(0xFF7832C8).copy(alpha = 0.45f), Color.Transparent), Offset(w * 0.75f, h * 0.4f), w * 0.4f), w * 0.4f, Offset(w * 0.75f, h * 0.4f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFDC6428).copy(alpha = 0.22f), Color.Transparent), Offset(w * 0.2f, h * 0.9f), w * 0.3f), w * 0.3f, Offset(w * 0.2f, h * 0.9f))
            for (i in 0 until 14) {
                val tw = abs(sin((t * 2f + otr(i, 1)) * PI.toFloat()))
                drawCircle(Color.White.copy(alpha = 0.2f + 0.7f * tw), (0.5f + otr(i, 2)) * dp, Offset(w * otr(i, 3), h * otr(i, 4)))
            }
            rotate(t * 360f, Offset(w * 0.88f, h * 0.5f)) {
                drawOval(Void2.copy(alpha = 0.35f), Offset(w * 0.88f - h * 0.6f, h * 0.5f - h * 0.17f), Size(h * 1.2f, h * 0.34f), style = Stroke(1f * dp))
            }
        }
    }
}

private fun DrawScope.drawOwnerBubbleBorder(id: String, t: Float, radius: Float) {
    val acc = bubbleAccent(id)
    val a = 0.55f + 0.45f * abs(sin(t * OT))
    val w = size.width
    val h = size.height
    drawRoundRect(Brush.linearGradient(listOf(acc.copy(alpha = a), Color.White.copy(alpha = 0.7f * a), acc.copy(alpha = a)), Offset(0f, 0f), Offset(w, h)), cornerRadius = CornerRadius(radius), style = Stroke(1.5.dp.toPx()))
    val per = 2f * (w + h)
    val d = (t % 1f) * per
    val pt = when {
        d < w -> Offset(d, 0f)
        d < w + h -> Offset(w, d - w)
        d < 2f * w + h -> Offset(w - (d - w - h), h)
        else -> Offset(0f, h - (d - 2f * w - h))
    }
    drawCircle(acc.copy(alpha = 0.5f), 4.dp.toPx(), pt)
    drawCircle(Color.White, 1.6.dp.toPx(), pt)
    val ins = 2.5.dp.toPx()
    drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(ins, ins), Size(w - ins * 2f, h - ins * 2f), CornerRadius(maxOf(radius - ins, 0f)), style = Stroke(1.dp.toPx()))
}

// ================================================================== LAPISAN DETAIL (frame / plat / gelembung)

private fun DrawScope.otGlow(c: Offset, r: Float, col: Color, a: Float) {
    if (a <= 0f || r <= 0f) return
    drawCircle(Brush.radialGradient(listOf(col.copy(alpha = a), Color.Transparent), center = c, radius = r), r, c, blendMode = BlendMode.Plus)
}

/** Titik bercahaya dengan ekor di belakangnya (ekor mengikuti sudut mundur). */
private fun DrawScope.otComet(c: Offset, r: Float, ang: Float, dirSign: Float, col: Color, size: Float, a: Float) {
    for (k in 0 until 6) {
        val aa = ang - dirSign * k * 0.07f
        val f = 1f - k / 6f
        drawCircle(col.copy(alpha = a * f * 0.7f), size * (0.35f + 0.65f * f), Offset(c.x + cos(aa) * r, c.y + sin(aa) * r), blendMode = BlendMode.Plus)
    }
    drawCircle(Color.White.copy(alpha = a), size * 0.3f, Offset(c.x + cos(ang) * r, c.y + sin(ang) * r))
}

internal fun DrawScope.ownerFrameDetail(id: String, t: Float, c: Offset, sw: Float, rr: Float) {
    when (ownerThemeOf(id)) {
        "storm" -> {
            val pulse = abs(sin(t * OT * 2f))
            otGlow(c, rr + sw * 1.9f, StormHi, 0.16f + 0.14f * pulse)
            rotate(-t * 360f, c) {
                drawCircle(StormCore.copy(alpha = 0.55f), rr + sw * 0.95f, c, style = Stroke(sw * 0.09f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(sw * 0.6f, sw * 0.9f))))
            }
            rotate(t * 360f, c) {
                drawCircle(StormHi.copy(alpha = 0.45f), rr - sw * 0.95f, c, style = Stroke(sw * 0.07f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(sw * 0.25f, sw * 0.5f))))
            }
            for (i in 0 until 8) {
                val a = OT * i / 8f + OT / 16f
                val pos = Offset(c.x + cos(a) * (rr + sw * 0.02f), c.y + sin(a) * (rr + sw * 0.02f))
                val pl = abs(sin((t * 2f + otr(i, 3)) * PI.toFloat()))
                otGlow(pos, sw * 0.8f, StormHi, 0.15f + 0.45f * pl)
                drawCircle(StormCore, sw * 0.13f, pos)
            }
            otComet(c, rr + sw * 0.05f, t * OT, 1f, StormHi, sw * 0.5f, 1f)
            otComet(c, rr - sw * 0.05f, -t * OT * 2f + 1.3f, -1f, Color(0xFFFFF3A8), sw * 0.38f, 0.9f)
        }
        "slayer" -> {
            otGlow(c, rr + sw * 1.4f, Holy, 0.10f + 0.07f * sin(t * OT))
            rotate(t * 360f, c) {
                for (i in 0 until 12) {
                    val a = OT * i / 12f
                    val r0 = rr + sw * 0.95f
                    val r1 = rr + sw * (1.35f + 0.35f * (i % 2))
                    val n = sw * 0.11f
                    val dx = cos(a)
                    val dy = sin(a)
                    drawPath(Path().apply {
                        moveTo(c.x + dx * r0 - dy * n, c.y + dy * r0 + dx * n)
                        lineTo(c.x + dx * r1, c.y + dy * r1)
                        lineTo(c.x + dx * r0 + dy * n, c.y + dy * r0 - dx * n)
                        close()
                    }, Holy.copy(alpha = 0.55f), blendMode = BlendMode.Plus)
                }
            }
            for (i in 0 until 24) {
                val a = OT * i / 24f
                val on = abs(sin((t * 2f + i / 24f) * PI.toFloat()))
                drawLine(SlayGold.copy(alpha = 0.25f + 0.5f * on), Offset(c.x + cos(a) * (rr - sw * 0.62f), c.y + sin(a) * (rr - sw * 0.62f)), Offset(c.x + cos(a) * (rr - sw * 0.82f), c.y + sin(a) * (rr - sw * 0.82f)), sw * 0.06f)
            }
            for (i in 0 until 4) {
                val a = OT * i / 4f - OT / 4f
                val pos = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
                drawCircle(SlayGold, sw * 0.36f, pos)
                drawCircle(Color(0xFF2F7BFF), sw * 0.26f, pos)
                drawCircle(Color(0xFF9CCBFF), sw * 0.14f, Offset(pos.x - sw * 0.06f, pos.y - sw * 0.06f))
                drawCircle(Color.White.copy(alpha = 0.9f), sw * 0.05f, Offset(pos.x - sw * 0.1f, pos.y - sw * 0.1f))
            }
            for (i in 0 until 4) {
                val a = OT * i / 4f + OT / 8f
                val tw = abs(sin((t * 2f + i * 0.25f) * PI.toFloat()))
                otStar(Offset(c.x + cos(a) * (rr + sw * 1.15f), c.y + sin(a) * (rr + sw * 1.15f)), sw * (0.2f + 0.3f * tw), Holy.copy(alpha = 0.3f + 0.7f * tw))
            }
        }
        "phoenix" -> {
            otGlow(c, rr + sw * 1.8f, Fire2, 0.16f + 0.12f * abs(sin(t * OT * 2f)))
            for (k in 0 until 3) {
                val a = -PI.toFloat() / 2f + (k - 1) * 0.3f
                val sway = sin(t * OT * 2f + k * 1.4f) * sw * 0.3f
                val b = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
                val len = sw * (if (k == 1) 2.7f else 2.0f)
                otFlame(b, Offset(b.x + cos(a) * len + sway, b.y + sin(a) * len), sw * 0.32f, Fire2.copy(alpha = 0.95f), Fire3)
            }
            for (i in 0 until 9) {
                val dir = if (i % 2 == 0) 1f else -1f
                val a = t * OT * (1 + i % 2) * dir + OT * i / 9f
                otComet(c, rr + sw * (0.55f + 0.5f * otr(i, 2)), a, dir, Fire2, sw * 0.28f, 0.9f)
            }
            drawCircle(Fire3.copy(alpha = 0.22f + 0.2f * abs(sin(t * OT * 2f))), rr - sw * 0.75f, c, style = Stroke(sw * 0.12f))
        }
        "void" -> {
            otGlow(c, rr + sw * 2f, Void2, 0.15f + 0.1f * sin(t * OT))
            drawArc(Void3.copy(alpha = 0.55f), t * 360f * 2f, 70f, false, Offset(c.x - rr - sw * 0.9f, c.y - rr - sw * 0.9f), Size((rr + sw * 0.9f) * 2f, (rr + sw * 0.9f) * 2f), style = Stroke(sw * 0.12f, cap = StrokeCap.Round))
            drawArc(Void3.copy(alpha = 0.4f), -t * 360f + 140f, 40f, false, Offset(c.x - rr - sw * 0.9f, c.y - rr - sw * 0.9f), Size((rr + sw * 0.9f) * 2f, (rr + sw * 0.9f) * 2f), style = Stroke(sw * 0.1f, cap = StrokeCap.Round))
            rotate(30f - t * 360f, c) {
                drawOval(Void3.copy(alpha = 0.4f), Offset(c.x - rr * 1.2f, c.y - rr * 0.3f), Size(rr * 2.4f, rr * 0.6f), style = Stroke(sw * 0.08f))
            }
            val pa = -t * OT
            val ox = cos(pa) * rr * 1.2f
            val oy = sin(pa) * rr * 0.3f
            val rotA = (30f - t * 360f) * PI.toFloat() / 180f
            val pp = Offset(c.x + ox * cos(rotA) - oy * sin(rotA), c.y + ox * sin(rotA) + oy * cos(rotA))
            drawCircle(Color(0xFFB9E3FF), sw * 0.2f, pp)
            otGlow(pp, sw * 0.6f, Color(0xFF7FC8FF), 0.4f)
            for (i in 0 until 16) {
                val ph = (t + otr(i, 1)) % 1f
                val a = OT * otr(i, 2) + ph * 4f
                val r = rr + sw * 1.7f * (1f - ph)
                drawCircle(Void3.copy(alpha = 0.9f * sin(ph * PI.toFloat())), sw * 0.07f, Offset(c.x + cos(a) * r, c.y + sin(a) * r))
            }
        }
    }
}

internal fun DrawScope.ownerPlateDetail(id: String, t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    when (ownerThemeOf(id)) {
        "storm" -> {
            val x = ((t * 2f) % 1f) * w
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, StormHi.copy(alpha = 0.85f), Color.Transparent), startX = x - w * 0.12f, endX = x + w * 0.12f), Offset(0f, h - 2.4f * dp), Size(w, 2.4f * dp), blendMode = BlendMode.Plus)
            for (i in 0 until 6) {
                val ph = (t + otr(i, 11)) % 1f
                val p = Offset(w * ph, h * (0.2f + 0.6f * otr(i, 12)))
                otGlow(p, h * 0.5f, StormHi, 0.28f * sin(ph * PI.toFloat()))
            }
            for (cx in listOf(0f, w)) for (cy in listOf(0f, h)) {
                val sx = if (cx == 0f) 1f else -1f
                val sy = if (cy == 0f) 1f else -1f
                val pth = Path().apply { moveTo(cx + sx * 12f * dp, cy + sy * 2.4f * dp); lineTo(cx + sx * 2.4f * dp, cy + sy * 2.4f * dp); lineTo(cx + sx * 2.4f * dp, cy + sy * 12f * dp) }
                drawPath(pth, Color(0xFFFFF3A8), style = Stroke(1.6f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        "slayer" -> {
            val y = h / 2f
            drawLine(SlayGold.copy(alpha = 0.5f), Offset(h * 1.9f, y), Offset(w - h * 1.9f, y), 0.8f * dp)
            for (cx in listOf(h * 1.9f, w - h * 1.9f)) {
                val d = Path().apply { moveTo(cx, y - h * 0.16f); lineTo(cx + h * 0.12f, y); lineTo(cx, y + h * 0.16f); lineTo(cx - h * 0.12f, y); close() }
                drawPath(d, Color(0xFF2F7BFF)); drawPath(d, SlayGold, style = Stroke(1f * dp))
            }
            for (i in 0 until 5) {
                val tw = abs(sin((t * 2f + otr(i, 21)) * PI.toFloat()))
                otStar(Offset(w * (0.2f + 0.6f * otr(i, 22)), if (i % 2 == 0) 1.5f * dp else h - 1.5f * dp), 3.2f * dp * (0.4f + tw), Holy.copy(alpha = 0.3f + 0.7f * tw))
            }
            otGlow(Offset(w * 0.5f, h * 0.5f), w * 0.4f, Holy, 0.05f + 0.04f * sin(t * OT))
        }
        "phoenix" -> {
            otGlow(Offset(w * 0.5f, h * 1.1f), w * 0.5f, Fire2, 0.22f + 0.1f * sin(t * OT * 2f))
            for (side in 0 until 2) {
                val sg = if (side == 0) 1f else -1f
                val ox = if (side == 0) 0f else w
                val sc = Path().apply {
                    moveTo(ox + sg * h * 0.35f, h * 0.15f)
                    cubicTo(ox + sg * h * 1.1f, h * 0.1f, ox + sg * h * 1.2f, h * 0.9f, ox + sg * h * 0.6f, h * 0.85f)
                }
                drawPath(sc, Fire3.copy(alpha = 0.7f), style = Stroke(1.4f * dp, cap = StrokeCap.Round))
            }
            val x = ((t * 1f) % 1f) * w
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Fire3.copy(alpha = 0.75f), Color.Transparent), startX = x - w * 0.1f, endX = x + w * 0.1f), Offset(0f, 0f), Size(w, 2f * dp), blendMode = BlendMode.Plus)
        }
        "void" -> {
            for (i in 0 until 4) {
                val ph = (t + i * 0.25f) % 1f
                otGlow(Offset(w * (0.15f + 0.7f * otr(i, 31)) + sin(ph * OT) * 10f * dp, h * (0.3f + 0.4f * otr(i, 32))), h * 1.1f, if (i % 2 == 0) Void2 else Color(0xFF3F6BFF), 0.12f)
            }
            val pts = List(7) { Offset(w * (0.05f + 0.55f * otr(it, 41)), h * (0.12f + 0.76f * otr(it, 42))) }
            for (i in 0 until pts.size - 1) drawLine(Void3.copy(alpha = 0.18f), pts[i], pts[i + 1], 0.8f * dp)
            for (p in pts) otStar(p, 2.2f * dp, Void3.copy(alpha = 0.8f))
            val x = ((t * 1f) % 1f) * w
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Void2.copy(alpha = 0.8f), Color.Transparent), startX = x - w * 0.1f, endX = x + w * 0.1f), Offset(0f, h - 2f * dp), Size(w, 2f * dp), blendMode = BlendMode.Plus)
        }
    }
}

internal fun DrawScope.ownerBubbleDetail(id: String, t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val acc = bubbleAccent(id)
    // cahaya tepi dalam yang berdenyut
    drawRoundRect(acc.copy(alpha = 0.10f + 0.08f * abs(sin(t * OT))), cornerRadius = CornerRadius(22.dp.toPx()), style = Stroke(10.dp.toPx()), blendMode = BlendMode.Plus)
    // hiasan sudut
    for (cx in listOf(0f, w)) for (cy in listOf(0f, h)) {
        val sx = if (cx == 0f) 1f else -1f
        val sy = if (cy == 0f) 1f else -1f
        val p = Path().apply { moveTo(cx + sx * 16f * dp, cy + sy * 5f * dp); lineTo(cx + sx * 5f * dp, cy + sy * 5f * dp); lineTo(cx + sx * 5f * dp, cy + sy * 16f * dp) }
        drawPath(p, acc.copy(alpha = 0.85f), style = Stroke(1.3f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Color.White.copy(alpha = 0.9f), 1.4f * dp, Offset(cx + sx * 5f * dp, cy + sy * 5f * dp))
    }
    when (ownerThemeOf(id)) {
        "storm" -> for (i in 0 until 3) otGlow(Offset(w * (0.2f + 0.3f * i), h * 0.5f), h * 0.8f, StormHi, 0.10f * abs(sin((t * 3f + i) * PI.toFloat())))
        "slayer" -> for (i in 0 until 3) {
            val tw = abs(sin((t * 2f + i * 0.33f) * PI.toFloat()))
            otStar(Offset(w * (0.2f + 0.3f * i), if (i % 2 == 0) 4f * dp else h - 4f * dp), 3f * dp * (0.4f + tw), Holy.copy(alpha = 0.3f + 0.7f * tw))
        }
        "phoenix" -> otGlow(Offset(w * 0.5f, h * 1.1f), w * 0.5f, Fire2, 0.2f)
        "void" -> otGlow(Offset(w * (0.5f + 0.35f * sin(t * OT)), h * 0.5f), h * 1.2f, Void2, 0.14f)
    }
}

// ================================================================== RAJA IBLIS: lapisan tambahan

private val DemonBone = Color(0xFFFFD9BE)

private fun DrawScope.demonRune(c: Offset, r: Float, a: Float, col: Color) {
    drawPath(Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r * 0.7f, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r * 0.7f, c.y); close() }, col.copy(alpha = a), style = Stroke(r * 0.22f, join = StrokeJoin.Round))
    drawLine(col.copy(alpha = a), Offset(c.x - r * 0.35f, c.y), Offset(c.x + r * 0.35f, c.y), r * 0.2f, StrokeCap.Round)
    drawLine(col.copy(alpha = a), Offset(c.x, c.y - r * 0.4f), Offset(c.x, c.y + r * 0.4f), r * 0.2f, StrokeCap.Round)
}

internal fun DrawScope.demonFrameExtra(t: Float, c: Offset, sw: Float, rr: Float) {
    val pulse = abs(sin(t * OT * 2f))
    otGlow(c, rr + sw * 2.3f, Dragon.Glow, 0.20f + 0.14f * pulse)
    // lidah api neraka di tepi luar
    for (i in 0 until 20) {
        val a = OT * i / 20f
        val dx = cos(a)
        val dy = sin(a)
        val flick = 0.5f + 0.5f * sin(t * OT * 3f + i * 1.9f)
        val b = Offset(c.x + dx * (rr + sw * 0.4f), c.y + dy * (rr + sw * 0.4f))
        val len = sw * (0.45f + 0.6f * flick)
        val sway = sin(t * OT * 2f + i) * sw * 0.2f
        otFlame(b, Offset(c.x + dx * (rr + sw * 0.4f + len) - dy * sway, c.y + dy * (rr + sw * 0.4f + len) + dx * sway), sw * 0.2f, Dragon.Red.copy(alpha = 0.75f), Color(0xFFFFB347).copy(alpha = 0.9f))
    }
    // empat tanduk tulang di diagonal
    for (i in 0 until 4) {
        val a = OT * i / 4f + OT / 8f
        val dx = cos(a)
        val dy = sin(a)
        val nx = -dy * sw * 0.3f
        val ny = dx * sw * 0.3f
        val b = Offset(c.x + dx * (rr + sw * 0.35f), c.y + dy * (rr + sw * 0.35f))
        val tip = Offset(c.x + dx * (rr + sw * 1.55f) + (-dy) * sw * 0.5f, c.y + dy * (rr + sw * 1.55f) + dx * sw * 0.5f)
        val p = Path().apply { moveTo(b.x + nx, b.y + ny); quadraticBezierTo(b.x + dx * sw * 0.9f + nx * 0.6f, b.y + dy * sw * 0.9f + ny * 0.6f, tip.x, tip.y); lineTo(b.x - nx, b.y - ny); close() }
        drawPath(p, Brush.linearGradient(listOf(Dragon.Mid, DemonBone), b, tip))
        drawPath(p, Dragon.Glow.copy(alpha = 0.6f), style = Stroke(sw * 0.07f, join = StrokeJoin.Round))
    }
    // empat mata iblis (permata merah bercelah)
    for (i in 0 until 4) {
        val a = OT * i / 4f
        val pos = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
        otGlow(pos, sw * 0.95f, Color(0xFFFF3B1F), 0.35f + 0.3f * pulse)
        drawCircle(Color(0xFFFFC857), sw * 0.34f, pos)
        drawCircle(Color(0xFFD4142B), sw * 0.26f, pos)
        drawLine(Color.Black, Offset(pos.x, pos.y - sw * 0.24f), Offset(pos.x, pos.y + sw * 0.24f), sw * 0.07f, StrokeCap.Round)
    }
    // rune terbakar mengorbit
    for (i in 0 until 6) {
        val a = -t * OT + OT * i / 6f + OT / 12f
        val pos = Offset(c.x + cos(a) * (rr + sw * 1.05f), c.y + sin(a) * (rr + sw * 1.05f))
        demonRune(pos, sw * 0.32f, 0.5f + 0.5f * abs(sin((t * 2f + i * 0.17f) * PI.toFloat())), Color(0xFFFFB347))
    }
    rotate(t * 360f, c) {
        drawCircle(Color(0xFFFFE9A0).copy(alpha = 0.5f), rr - sw * 0.9f, c, style = Stroke(sw * 0.08f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(sw * 0.35f, sw * 0.55f))))
    }
    // bara naik
    for (i in 0 until 10) {
        val ph = (t * (1 + i % 2) + otr(i, 5)) % 1f
        val a = OT * otr(i, 6)
        drawCircle(Color(0xFFFFB347).copy(alpha = 0.9f * (1f - ph)), sw * 0.07f, Offset(c.x + cos(a) * (rr + sw * 0.5f), c.y + sin(a) * (rr + sw * 0.5f) - ph * sw * 2.2f), blendMode = BlendMode.Plus)
    }
}

internal fun DrawScope.demonPlateExtra(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    // sungai magma di dasar
    val mp = Path()
    var x = 0f
    mp.moveTo(0f, h)
    while (x <= w) { mp.lineTo(x, h - (2.2f + 1.6f * sin((x / w * 6f + t * 2f) * PI.toFloat())) * dp); x += 5f }
    mp.lineTo(w, h); mp.close()
    drawPath(mp, Brush.verticalGradient(listOf(Color(0xFFFF7A1F).copy(alpha = 0.85f), Color(0xFFFFE08A)), startY = h - 5f * dp, endY = h), blendMode = BlendMode.Plus)
    val sx = ((t * 1f) % 1f) * w
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFFFF3B0).copy(alpha = 0.9f), Color.Transparent), startX = sx - w * 0.1f, endX = sx + w * 0.1f), Offset(0f, h - 3.2f * dp), Size(w, 3.2f * dp), blendMode = BlendMode.Plus)
    // deretan duri tulang di sisi atas
    val n = 14
    for (i in 0 until n) {
        val bx = w * (i + 0.5f) / n
        val hh = h * (0.16f + 0.1f * ((i * 7) % 3) / 2f)
        drawPath(Path().apply { moveTo(bx - 4f * dp, 0f); lineTo(bx, hh); lineTo(bx + 4f * dp, 0f); close() }, DemonBone.copy(alpha = 0.55f))
    }
    // pita panas
    for (k in 0 until 2) {
        val yy = h * (0.3f + 0.4f * ((t + k * 0.5f) % 1f))
        drawRect(Color(0xFFFF7A1F).copy(alpha = 0.06f), Offset(0f, yy), Size(w, 3f * dp), blendMode = BlendMode.Plus)
    }
    // mata iblis di kedua ujung
    for (side in 0 until 2) {
        val ex = if (side == 0) h * 0.55f else w - h * 0.55f
        val ey = h * 0.5f
        val open = if ((t * 3f) % 1f > 0.95f) 0.15f else 1f
        otGlow(Offset(ex, ey), h * 0.7f, Color(0xFFFF3B1F), 0.35f)
        drawOval(Color(0xFFFFC857), Offset(ex - h * 0.2f, ey - h * 0.1f * open), Size(h * 0.4f, h * 0.2f * open))
        drawLine(Color.Black, Offset(ex, ey - h * 0.1f * open), Offset(ex, ey + h * 0.1f * open), h * 0.04f, StrokeCap.Round)
    }
    for (cx in listOf(0f, w)) for (cy in listOf(0f, h)) {
        val sx2 = if (cx == 0f) 1f else -1f
        val sy2 = if (cy == 0f) 1f else -1f
        drawPath(Path().apply { moveTo(cx + sx2 * 14f * dp, cy + sy2 * 2.2f * dp); lineTo(cx + sx2 * 2.2f * dp, cy + sy2 * 2.2f * dp); lineTo(cx + sx2 * 2.2f * dp, cy + sy2 * 14f * dp) }, Color(0xFFFFE9A0), style = Stroke(1.6f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Color(0xFFD4142B), 1.8f * dp, Offset(cx + sx2 * 5f * dp, cy + sy2 * 5f * dp))
    }
}

internal fun DrawScope.demonBubbleExtra(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRoundRect(Color(0xFFFF3B1F).copy(alpha = 0.10f + 0.09f * abs(sin(t * OT * 2f))), cornerRadius = CornerRadius(22.dp.toPx()), style = Stroke(11.dp.toPx()), blendMode = BlendMode.Plus)
    for (i in 0 until 12) {
        val bx = w * (i + 0.5f) / 12f
        val flick = 0.5f + 0.5f * sin(t * OT * 3f + i * 2.1f)
        otFlame(Offset(bx, h + 2f * dp), Offset(bx + sin(t * OT * 2f + i) * 2f * dp, h - (3f + 7f * flick) * dp), w / 12f * 0.38f, Color(0xFFD4142B).copy(alpha = 0.6f), Color(0xFFFFB347).copy(alpha = 0.7f))
    }
    for (side in 0 until 2) {
        val sg = if (side == 0) 1f else -1f
        val ox = if (side == 0) 0f else w
        drawPath(Path().apply { moveTo(ox + sg * 6f * dp, 0f); quadraticBezierTo(ox + sg * 12f * dp, h * 0.25f, ox + sg * 3f * dp, h * 0.45f); lineTo(ox + sg * 14f * dp, 0f); close() }, DemonBone.copy(alpha = 0.6f))
    }
    for (i in 0 until 7) {
        val ph = (t * (1 + i % 2) + otr(i, 7)) % 1f
        drawCircle(Color(0xFFFFB347).copy(alpha = 0.9f * (1f - ph)), (0.9f + otr(i, 8)) * dp, Offset(w * otr(i, 9), h * (1f - ph)), blendMode = BlendMode.Plus)
    }
}

internal fun DrawScope.demonFxExtra(t: Float, dens: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFF3B1F).copy(alpha = 0.14f + 0.06f * sin(t * OT * 2f))), startY = h * 0.55f, endY = h), blendMode = BlendMode.Plus)
    val cols = (7 * dens).toInt().coerceAtLeast(2)
    for (i in 0 until cols) {
        val bx = w * (i + 0.5f) / cols
        val flick = 0.5f + 0.5f * sin(t * OT * 3f + i * 1.7f)
        otFlame(Offset(bx, h + 4f * dp), Offset(bx + sin(t * OT * 2f + i) * 8f * dp, h - h * (0.12f + 0.1f * flick)), w / cols * 0.4f, Color(0xFFD4142B).copy(alpha = 0.35f), Color(0xFFFFB347).copy(alpha = 0.35f))
    }
    for (i in 0 until (5 * dens).toInt().coerceAtLeast(1)) {
        val ph = (t + otr(i, 3)) % 1f
        demonRune(Offset(w * otr(i, 4) + sin((ph * 2f + i) * PI.toFloat()) * 12f * dp, h * (1f - ph)), (7f + 4f * otr(i, 5)) * dp, 0.8f * sin(ph * PI.toFloat()), Color(0xFFFFB347))
    }
    val pr = (t * 2f) % 1f
    drawCircle(Color(0xFFFF5A3A).copy(alpha = 0.35f * (1f - pr)), pr * w * 0.9f, Offset(w / 2f, h * 1.05f), style = Stroke(3f * dp), blendMode = BlendMode.Plus)
}
