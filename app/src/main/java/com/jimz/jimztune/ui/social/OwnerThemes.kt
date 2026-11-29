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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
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
    drawPath(path, glow.copy(alpha = 0.30f * alpha), style = Stroke(wd * 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, glow.copy(alpha = alpha), style = Stroke(wd * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, core.copy(alpha = alpha), style = Stroke(wd * 0.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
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
        drawPath(blade, Brush.verticalGradient(listOf(Color.White.copy(alpha = alpha), Steel2.copy(alpha = alpha)), startY = base.y - wd, endY = base.y + wd))
        drawLine(Steel1.copy(alpha = 0.55f * alpha), Offset(g, base.y), Offset(base.x + len * 0.92f, base.y), wd * 0.22f)
        drawCircle(SlayGold.copy(alpha = alpha), wd * 0.75f, base)
    }
}

private fun DrawScope.otStar(c: Offset, r: Float, col: Color) {
    drawLine(col, Offset(c.x - r, c.y), Offset(c.x + r, c.y), r * 0.22f, StrokeCap.Round)
    drawLine(col, Offset(c.x, c.y - r), Offset(c.x, c.y + r), r * 0.22f, StrokeCap.Round)
    drawCircle(col, r * 0.28f, c)
}

/** Bulu/lidah api: pangkal di [b], ujung di [tip], melebar [wd]. */
private fun DrawScope.otFlame(b: Offset, tip: Offset, wd: Float, outer: Color, inner: Color) {
    val dx = tip.x - b.x
    val dy = tip.y - b.y
    val len = max(sqrt(dx * dx + dy * dy), 1f)
    val nx = -dy / len
    val ny = dx / len
    fun shape(k: Float): Path = Path().apply {
        val w2 = wd * k
        moveTo(b.x + nx * w2, b.y + ny * w2)
        quadraticBezierTo(b.x + dx * 0.55f + nx * w2 * 1.5f, b.y + dy * 0.55f + ny * w2 * 1.5f, tip.x, tip.y)
        quadraticBezierTo(b.x + dx * 0.55f - nx * w2 * 1.5f, b.y + dy * 0.55f - ny * w2 * 1.5f, b.x - nx * w2, b.y - ny * w2)
        close()
    }
    drawPath(shape(1f), outer)
    val ib = Offset(b.x + dx * 0.1f, b.y + dy * 0.1f)
    val it = Offset(b.x + dx * 0.72f, b.y + dy * 0.72f)
    val idx = it.x - ib.x
    val idy = it.y - ib.y
    val ip = Path().apply {
        val w2 = wd * 0.5f
        moveTo(ib.x + nx * w2, ib.y + ny * w2)
        quadraticBezierTo(ib.x + idx * 0.55f + nx * w2 * 1.4f, ib.y + idy * 0.55f + ny * w2 * 1.4f, it.x, it.y)
        quadraticBezierTo(ib.x + idx * 0.55f - nx * w2 * 1.4f, ib.y + idy * 0.55f - ny * w2 * 1.4f, ib.x - nx * w2, ib.y - ny * w2)
        close()
    }
    drawPath(ip, inner)
}

// ================================================================== BINGKAI

internal fun DrawScope.drawOwnerFrame(id: String, t: Float, c: Offset, sw: Float, rr: Float) {
    when (ownerThemeOf(id)) {
        "storm" -> stormFrame(t, c, sw, rr)
        "slayer" -> slayerFrame(t, c, sw, rr)
        "phoenix" -> phoenixFrame(t, c, sw, rr)
        "void" -> voidFrame(t, c, sw, rr)
    }
}

private fun DrawScope.stormFrame(t: Float, c: Offset, sw: Float, rr: Float) {
    drawCircle(Brush.sweepGradient(listOf(StormDark, StormMid, StormDark, StormMid, StormDark), center = c), rr, c, style = Stroke(sw * 0.9f))
    val pulse = 0.5f + 0.5f * abs(sin(t * OT * 2f))
    drawCircle(StormHi.copy(alpha = 0.25f + 0.35f * pulse), rr - sw * 0.55f, c, style = Stroke(sw * 0.16f))
    drawCircle(StormHi.copy(alpha = 0.18f + 0.25f * pulse), rr + sw * 0.55f, c, style = Stroke(sw * 0.12f))
    val tick = floor(t * 14f).toInt()
    for (i in 0 until 6) {
        val a0 = OT * i / 6f + 0.2f
        val a1 = a0 + 0.55f
        val path = Path()
        val n = 9
        for (k in 0..n) {
            val a = a0 + (a1 - a0) * k / n
            val rj = rr + (otr(i * 13 + k, tick) - 0.5f) * sw * 1.5f
            val x = c.x + cos(a) * rj
            val y = c.y + sin(a) * rj
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        otDrawBolt(path, StormHi, StormCore, sw * 0.2f, if (otr(i, tick) > 0.35f) 1f else 0.2f)
    }
    for (i in 0 until 4) {
        val a = OT * i / 4f + OT / 8f
        val dx = cos(a)
        val dy = sin(a)
        val nx = -dy * sw * 0.3f
        val ny = dx * sw * 0.3f
        val b = Offset(c.x + dx * (rr + sw * 0.35f), c.y + dy * (rr + sw * 0.35f))
        drawPath(Path().apply { moveTo(b.x + nx, b.y + ny); lineTo(b.x + dx * sw * 0.8f, b.y + dy * sw * 0.8f); lineTo(b.x - nx, b.y - ny); close() }, Color(0xFFFFF3A8))
    }
    val sa = t * OT
    val sp = Offset(c.x + cos(sa) * rr, c.y + sin(sa) * rr)
    drawCircle(StormHi.copy(alpha = 0.5f), sw * 0.9f, sp)
    drawCircle(Color.White, sw * 0.32f, sp)
}

private fun DrawScope.slayerFrame(t: Float, c: Offset, sw: Float, rr: Float) {
    drawCircle(Brush.sweepGradient(listOf(Steel1, Steel2, Steel1, Steel0, Steel2, Steel1), center = c), rr, c, style = Stroke(sw * 0.95f))
    drawCircle(SlayGold, rr + sw * 0.5f, c, style = Stroke(sw * 0.12f))
    drawCircle(SlayGold, rr - sw * 0.5f, c, style = Stroke(sw * 0.12f))
    for (i in 0 until 16) {
        val a = OT * (i + 0.5f) / 16f
        drawCircle(SlayGold, sw * 0.1f, Offset(c.x + cos(a) * rr, c.y + sin(a) * rr))
    }
    for (i in 0 until 8) {
        val a = OT * i / 8f
        val base = Offset(c.x + cos(a) * (rr - sw * 0.1f), c.y + sin(a) * (rr - sw * 0.1f))
        otSword(base, a, sw * 1.05f, sw * 0.16f)
    }
    val pulse = 0.5f + 0.5f * sin(t * OT)
    drawCircle(Holy.copy(alpha = 0.10f + 0.12f * pulse), rr + sw * 0.9f, c, style = Stroke(sw * 0.5f))
    drawArc(Color.White.copy(alpha = 0.65f), t * 360f, 38f, false, Offset(c.x - rr, c.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(sw * 0.45f, cap = StrokeCap.Round))
}

private fun DrawScope.phoenixFrame(t: Float, c: Offset, sw: Float, rr: Float) {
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

private fun DrawScope.voidFrame(t: Float, c: Offset, sw: Float, rr: Float) {
    drawCircle(Void0, rr, c, style = Stroke(sw * 0.95f))
    rotate(t * 360f, c) {
        drawCircle(Brush.sweepGradient(listOf(Color.Transparent, Void2, Void3, Void2, Color.Transparent, Color.Transparent), center = c), rr, c, style = Stroke(sw * 0.7f))
    }
    rotate(-20f + t * 360f, c) {
        drawOval(Void2.copy(alpha = 0.55f), Offset(c.x - rr * 1.14f, c.y - rr * 0.34f), Size(rr * 2.28f, rr * 0.68f), style = Stroke(sw * 0.13f))
    }
    for (i in 0 until 6) {
        val a = OT * i / 6f + 0.4f
        val tw = abs(sin((t * 2f + otr(i, 4)) * PI.toFloat()))
        otStar(Offset(c.x + cos(a) * (rr + sw * 0.85f), c.y + sin(a) * (rr + sw * 0.85f)), sw * (0.25f + 0.25f * tw), Void3.copy(alpha = 0.4f + 0.6f * tw))
    }
    val oa = -t * OT * 2f
    drawCircle(Void3, sw * 0.24f, Offset(c.x + cos(oa) * (rr + sw * 0.5f), c.y + sin(oa) * (rr + sw * 0.5f)))
    drawCircle(Void2.copy(alpha = 0.18f + 0.12f * sin(t * OT)), rr - sw * 0.5f, c, style = Stroke(sw * 0.3f))
}

// ================================================================== PLAT NAMA

internal fun DrawScope.drawOwnerPlate(id: String, t: Float) {
    when (ownerThemeOf(id)) {
        "storm" -> stormPlate(t)
        "slayer" -> slayerPlate(t)
        "phoenix" -> phoenixPlate(t)
        "void" -> voidPlate(t)
    }
}

private fun DrawScope.stormPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(StormDark, Color(0xFF0E1E5C), StormMid, Color(0xFF0E1E5C), StormDark)))
    for (i in 0 until 6) {
        val x = ((t + otr(i, 1)) % 1f) * w * 1.4f - w * 0.2f
        val y = h * (0.2f + 0.6f * otr(i, 2))
        for (k in 0 until 3) drawCircle(Color(0xFF0A1236).copy(alpha = 0.35f), h * (0.35f + 0.1f * k), Offset(x + k * h * 0.4f, y + (k % 2) * h * 0.1f))
    }
    for (i in 0 until 26) {
        val y = ((t * 2f + otr(i, 3)) % 1f) * h
        val x = w * otr(i, 4) + y * 0.35f
        drawLine(StormHi.copy(alpha = 0.35f), Offset(x, y), Offset(x - 3f * dp, y - 9f * dp), 1f * dp)
    }
    val tick = floor(t * 10f).toInt()
    if (otr(tick, 5) > 0.78f) {
        val x = w * (0.1f + 0.8f * otr(tick, 6))
        otDrawBolt(otBolt(Offset(x, 0f), Offset(x + (otr(tick, 8) - 0.5f) * w * 0.15f, h), tick, h * 0.5f, 7), StormHi, StormCore, 1.6f * dp, 1f)
        drawRect(Color.White.copy(alpha = 0.10f))
    }
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.4f))))
    drawLine(StormHi.copy(alpha = 0.6f + 0.3f * sin(t * OT * 2f)), Offset(0f, h - 1f * dp), Offset(w, h - 1f * dp), 2f * dp)
    drawRect(Color(0xFFFFF3A8).copy(alpha = 0.85f), Offset(1f * dp, 1f * dp), Size(w - 2f * dp, h - 2f * dp), style = Stroke(1.2f * dp))
}

private fun DrawScope.slayerPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(Steel0, Steel1, Steel2, Steel1, Steel0)))
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent, Color.Black.copy(alpha = 0.4f))))
    var x = h * 1.6f
    while (x < w) {
        drawLine(Color.Black.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, h), 1f * dp)
        drawCircle(SlayGold.copy(alpha = 0.8f), 1.3f * dp, Offset(x - 4f * dp, h * 0.18f))
        drawCircle(SlayGold.copy(alpha = 0.8f), 1.3f * dp, Offset(x - 4f * dp, h * 0.82f))
        x += h * 2.2f
    }
    val L = h * 1.15f
    val th = 0.7f
    val cth = cos(th)
    val sth = sin(th)
    val cxl = h * 0.75f
    val cy = h * 0.5f
    otSword(Offset(cxl - 0.5f * L * cth, cy + 0.5f * L * sth), -th, L, h * 0.075f, 0.95f)
    otSword(Offset(cxl - 0.5f * L * cth, cy - 0.5f * L * sth), th, L, h * 0.075f, 0.95f)
    val cxr = w - h * 0.75f
    otSword(Offset(cxr + 0.5f * L * cth, cy + 0.5f * L * sth), PI.toFloat() + th, L, h * 0.075f, 0.95f)
    otSword(Offset(cxr + 0.5f * L * cth, cy - 0.5f * L * sth), PI.toFloat() - th, L, h * 0.075f, 0.95f)
    for (i in 0 until 8) {
        val y = h * (1.05f - ((t + otr(i, 1)) % 1f) * 1.1f)
        drawCircle(Holy.copy(alpha = 0.7f * (1f - ((t + otr(i, 1)) % 1f))), (0.8f + otr(i, 2)) * dp, Offset(w * otr(i, 3), y))
    }
    val sx = ((t % 1f) * 1.6f - 0.3f) * w
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent), startX = sx - w * 0.12f, endX = sx + w * 0.12f))
    drawRect(SlayGold.copy(alpha = 0.95f), Offset(1.2f * dp, 1.2f * dp), Size(w - 2.4f * dp, h - 2.4f * dp), style = Stroke(1.6f * dp))
    drawRect(Holy.copy(alpha = 0.35f), Offset(3.6f * dp, 3.6f * dp), Size(w - 7.2f * dp, h - 7.2f * dp), style = Stroke(0.7f * dp))
}

private fun DrawScope.phoenixPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(Fire0, Color(0xFF7A1200), Fire1, Color(0xFF7A1200), Fire0)))
    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Fire2.copy(alpha = 0.45f))))
    val flap = sin(t * OT * 2f)
    for (side in 0 until 2) {
        val px = if (side == 0) 0f else w
        val sgn = if (side == 0) 1f else -1f
        for (i in 0 until 7) {
            val ang = -(0.15f + i * 0.2f + flap * 0.07f * (1f + i * 0.2f))
            val len = h * (1.5f - i * 0.12f)
            val tip = Offset(px + sgn * cos(ang) * len, h * 0.95f + sin(ang) * len)
            otFlame(Offset(px, h * 0.95f), tip, h * 0.09f, Fire2.copy(alpha = 0.55f), Fire3.copy(alpha = 0.6f))
        }
    }
    for (i in 0 until 16) {
        val bx = w * (i + 0.5f) / 16f
        val flick = 0.5f + 0.5f * sin(t * OT * 3f + i * 2.1f)
        val tip = Offset(bx + sin(t * OT * 2f + i) * 3f * dp, h * (0.95f - 0.4f * flick))
        otFlame(Offset(bx, h + 2f * dp), tip, w / 16f * 0.42f, Fire2.copy(alpha = 0.8f), Fire3.copy(alpha = 0.9f))
    }
    for (i in 0 until 12) {
        val y = (t * 2f + otr(i, 1)) % 1f
        drawCircle(Fire3.copy(alpha = 0.9f * (1f - y)), (0.9f + otr(i, 2) * 1.4f) * dp, Offset(w * otr(i, 3) + sin((y * 2f + i) * PI.toFloat()) * 5f * dp, h * (1f - y)))
    }
    drawRect(Fire3.copy(alpha = 0.9f), Offset(1.2f * dp, 1.2f * dp), Size(w - 2.4f * dp, h - 2.4f * dp), style = Stroke(1.3f * dp))
}

private fun DrawScope.voidPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(Void0, Color(0xFF0E0222), Void0)))
    val bh = Offset(w - h * 0.9f, h * 0.5f)
    drawCircle(Brush.radialGradient(listOf(Void2.copy(alpha = 0.55f), Color.Transparent), center = bh, radius = h * 2.6f), h * 2.6f, bh)
    for (i in 0 until 30) {
        val tw = abs(sin((t * 2f + otr(i, 1)) * PI.toFloat()))
        drawCircle(Color.White.copy(alpha = 0.25f + 0.7f * tw), (0.5f + otr(i, 2) * 1.1f) * dp, Offset(w * otr(i, 3), h * otr(i, 4)))
    }
    for (arm in 0 until 3) {
        val path = Path()
        for (k in 0..24) {
            val f = k / 24f
            val r = h * (0.35f + 2.2f * f)
            val a = OT * arm / 3f + f * 3.2f + t * OT
            val x = bh.x + cos(a) * r * 1.5f
            val y = bh.y + sin(a) * r * 0.55f
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Void2.copy(alpha = 0.4f), style = Stroke(1.2f * dp, cap = StrokeCap.Round))
    }
    drawOval(Void3.copy(alpha = 0.8f), Offset(bh.x - h * 0.95f, bh.y - h * 0.2f), Size(h * 1.9f, h * 0.4f), style = Stroke(h * 0.04f))
    drawCircle(Color.Black, h * 0.27f, bh)
    drawCircle(Void3.copy(alpha = 0.9f), h * 0.29f, bh, style = Stroke(1.3f * dp))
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
        }
        "fx_phoenix" -> {
            for (i in 0 until (26 * dens).toInt().coerceAtLeast(3)) {
                val y = (t * (1 + (i % 2)) + otr(i, 1)) % 1f
                drawCircle(Fire2.copy(alpha = 0.95f * (1f - y)), (1.2f + 2.2f * otr(i, 2)) * dp, Offset(w * otr(i, 3) + sin((y * 3f + i) * PI.toFloat()) * 10f * dp, h * (1f - y)))
            }
            for (i in 0 until (7 * dens).toInt().coerceAtLeast(1)) {
                val y = (t + otr(i, 7)) % 1f
                val b = Offset(w * otr(i, 8) + sin((y * 2f + i) * PI.toFloat()) * 18f * dp, h * (1.05f - y))
                otFlame(b, Offset(b.x + 4f * dp, b.y - 20f * dp), 3.5f * dp, Fire2.copy(alpha = 0.8f * (1f - y)), Fire3.copy(alpha = 0.9f * (1f - y)))
            }
        }
        "fx_void" -> {
            val cx = w / 2f
            val cy = h * 0.5f
            val maxR = max(w, h) * 0.65f
            drawRect(Brush.radialGradient(listOf(Color.Transparent, Void1.copy(alpha = 0.22f + 0.08f * sin(t * OT))), center = Offset(cx, cy), radius = maxR))
            for (i in 0 until (34 * dens).toInt().coerceAtLeast(4)) {
                val ph = (t + otr(i, 1)) % 1f
                val r = (1f - ph) * maxR
                val a = OT * otr(i, 2) + ph * 3.5f
                drawCircle(Void3.copy(alpha = 0.9f * sin(ph * PI.toFloat())), (0.8f + 1.6f * otr(i, 3)) * dp, Offset(cx + cos(a) * r, cy + sin(a) * r * 1.25f))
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

private fun DrawScope.stormHero(p: Float, fade: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    drawRect(StormDark.copy(alpha = 0.55f * sin(p * PI.toFloat()) * fade))
    val starts = floatArrayOf(0.10f, 0.32f, 0.54f)
    for (k in 0 until 3) {
        val local = (p - starts[k]) / 0.2f
        if (local < 0f || local > 1f) continue
        val x = w * (0.22f + 0.28f * k)
        val tx = x + (otr(k, 9) - 0.5f) * w * 0.2f
        val ty = h * 0.62f
        val flick = if (floor(local * 9f).toInt() % 2 == 0) 1f else 0.7f
        val a = (if (local < 0.5f) 1f else (1f - local) * 2f) * flick * fade
        val main = otBolt(Offset(x, -10f * dp), Offset(tx, ty), k * 5 + floor(local * 4f).toInt(), w * 0.14f, 11)
        otDrawBolt(main, StormHi, StormCore, 3f * dp, a)
        val br = otBolt(Offset(x + (tx - x) * 0.45f, ty * 0.45f), Offset(tx + w * 0.22f * (if (k % 2 == 0) 1f else -1f), ty * 0.85f), k + 40, w * 0.1f, 6)
        otDrawBolt(br, StormHi, StormCore, 1.6f * dp, a * 0.85f)
        drawRect(Color.White.copy(alpha = (1f - local).coerceIn(0f, 1f) * (1f - local) * 0.35f * fade))
        val rr = local * w * 0.35f
        drawCircle(StormHi.copy(alpha = (1f - local) * 0.8f * fade), rr, Offset(tx, ty), style = Stroke(3f * dp))
        drawCircle(Color(0xFFFFF3A8).copy(alpha = (1f - local) * 0.5f * fade), rr * 0.6f, Offset(tx, ty), style = Stroke(2f * dp))
    }
    if (p > 0.72f) {
        val tick = floor(p * 40f).toInt()
        for (i in 0 until 4) {
            val x = w * otr(tick, i + 20)
            val y0 = h * 0.5f * otr(tick, i + 30)
            if (otr(tick, i + 50) > 0.45f) otDrawBolt(otBolt(Offset(x, y0), Offset(x + (otr(tick, i + 60) - 0.5f) * w * 0.3f, y0 + h * 0.3f), tick + i, w * 0.1f, 6), StormHi, StormCore, 1.4f * dp, 0.8f * fade)
        }
    }
}

private fun DrawScope.slayerHero(p: Float, fade: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val cx = w / 2f
    val land = 0.42f
    val fall = otEase(p / land)
    val len = h * 0.62f
    val impactY = h * 0.60f
    val tipY = otLerp(-h * 0.15f, impactY, fall)
    drawRect(Color.Black.copy(alpha = 0.35f * sin(p * PI.toFloat()) * fade))
    if (p < land) {
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Holy.copy(alpha = 0.55f * fade)), startY = 0f, endY = tipY), Offset(cx - 5f * dp, 0f), Size(10f * dp, max(tipY, 0f)))
    }
    val glow = if (p < land) 0.4f else 0.4f + 0.3f * sin((p - land) * OT * 3f)
    drawCircle(Brush.radialGradient(listOf(Holy.copy(alpha = glow * fade), Color.Transparent), center = Offset(cx, tipY - len * 0.3f), radius = h * 0.55f), h * 0.55f, Offset(cx, tipY - len * 0.3f))
    otSword(Offset(cx, tipY - len), PI.toFloat() / 2f, len, w * 0.02f, fade)
    if (p >= land) {
        val s = ((p - land) / 0.35f).coerceIn(0f, 1f)
        drawRect(Color.White.copy(alpha = (1f - s) * (1f - s) * 0.6f * fade))
        drawCircle(SlayGold.copy(alpha = (1f - s) * fade), s * w * 0.9f, Offset(cx, impactY), style = Stroke(5f * dp * (1f - s) + 1f * dp))
        drawCircle(Holy.copy(alpha = (1f - s) * 0.8f * fade), s * w * 0.6f, Offset(cx, impactY), style = Stroke(3f * dp))
        for (i in 0 until 18) {
            val a = OT * i / 18f
            val r0 = s * w * 0.15f
            val r1 = s * w * (0.35f + 0.4f * otr(i, 1))
            drawLine(Holy.copy(alpha = (1f - s) * fade), Offset(cx + cos(a) * r0, impactY + sin(a) * r0 * 0.55f), Offset(cx + cos(a) * r1, impactY + sin(a) * r1 * 0.55f), 2f * dp, StrokeCap.Round)
        }
        for (i in 0 until 14) {
            val ph = ((p - land) * 1.4f + otr(i, 3)) % 1f
            drawCircle(Holy.copy(alpha = (1f - ph) * 0.9f * fade), (1.2f + otr(i, 4) * 2f) * dp, Offset(cx + (otr(i, 5) - 0.5f) * w * 0.7f, impactY - ph * h * 0.5f))
        }
    }
}

private fun DrawScope.phoenixHero(p: Float, fade: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val rise = otEase(p / 0.8f)
    val s = w * 0.27f
    val px = w / 2f + sin(p * OT * 2f) * w * 0.04f
    val py = otLerp(h * 1.15f, h * 0.30f, rise)
    drawCircle(Brush.radialGradient(listOf(Fire2.copy(alpha = 0.5f * fade), Color.Transparent), center = Offset(px, py), radius = s * 2.6f), s * 2.6f, Offset(px, py))
    for (i in 0 until 26) {
        val ph = (p * 2f + otr(i, 1)) % 1f
        drawCircle(Fire2.copy(alpha = (1f - ph) * 0.8f * fade), (1.5f + 2.5f * otr(i, 2)) * dp, Offset(px + (otr(i, 3) - 0.5f) * s * 1.2f, py + s * 0.5f + ph * s * 3f))
    }
    val flap = sin(p * OT * 4f)
    for (side in 0 until 2) {
        val sgn = if (side == 0) -1f else 1f
        for (i in 0 until 6) {
            val d = 0.12f + i * 0.2f + (flap * 0.5f + 0.4f)
            val len = s * (1.75f - i * 0.14f)
            val sh = Offset(px + sgn * s * 0.14f, py)
            val tip = Offset(sh.x + sgn * cos(d) * len, sh.y - sin(d) * len + s * 0.25f)
            otFlame(sh, tip, s * 0.13f, Fire2.copy(alpha = fade), Fire3.copy(alpha = fade))
        }
    }
    for (i in 0 until 5) {
        val a = PI.toFloat() / 2f + (i - 2) * 0.2f + sin(p * OT * 3f + i) * 0.1f
        val b = Offset(px, py + s * 0.3f)
        otFlame(b, Offset(b.x + cos(a) * s * (1.6f + 0.2f * (2 - abs(i - 2))), b.y + sin(a) * s * (1.6f + 0.2f * (2 - abs(i - 2)))), s * 0.12f, Fire1.copy(alpha = fade), Fire2.copy(alpha = fade))
    }
    drawOval(Fire2.copy(alpha = fade), Offset(px - s * 0.15f, py - s * 0.33f), Size(s * 0.3f, s * 0.72f))
    drawOval(Fire3.copy(alpha = fade), Offset(px - s * 0.08f, py - s * 0.18f), Size(s * 0.16f, s * 0.45f))
    drawCircle(Fire2.copy(alpha = fade), s * 0.13f, Offset(px, py - s * 0.42f))
    drawPath(Path().apply { moveTo(px - s * 0.05f, py - s * 0.40f); lineTo(px, py - s * 0.28f); lineTo(px + s * 0.05f, py - s * 0.40f); close() }, Fire3.copy(alpha = fade))
    drawCircle(Color.White.copy(alpha = fade), s * 0.03f, Offset(px, py - s * 0.44f))
    for (i in 0 until 3) otFlame(Offset(px + (i - 1) * s * 0.05f, py - s * 0.5f), Offset(px + (i - 1) * s * 0.16f, py - s * 0.85f), s * 0.05f, Fire2.copy(alpha = fade), Fire3.copy(alpha = fade))
    if (p > 0.78f) {
        val b = ((p - 0.78f) / 0.2f).coerceIn(0f, 1f)
        for (i in 0 until 24) {
            val a = OT * i / 24f
            val r = b * s * (1.5f + otr(i, 1) * 2f)
            drawCircle(Fire3.copy(alpha = (1f - b) * fade), 2.5f * dp, Offset(px + cos(a) * r, py + sin(a) * r))
        }
    }
}

private fun DrawScope.voidHero(p: Float, fade: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val cx = w / 2f
    val cy = h * 0.42f
    val open = otEase(p / 0.3f)
    val collapse = ((p - 0.78f) / 0.08f).coerceIn(0f, 1f)
    val r = w * 0.20f * open * (1f - collapse)
    drawRect(Color.Black.copy(alpha = 0.6f * open * (1f - collapse * 0.7f) * fade))
    drawCircle(Brush.radialGradient(listOf(Void2.copy(alpha = 0.55f * fade * (1f - collapse)), Color.Transparent), center = Offset(cx, cy), radius = r * 3.4f + 1f), r * 3.4f + 1f, Offset(cx, cy))
    for (arm in 0 until 5) {
        val path = Path()
        for (k in 0..30) {
            val f = k / 30f
            val rr = r * (1.05f + 2.4f * f)
            val a = OT * arm / 5f + f * 3.6f + p * OT * 3f
            val x = cx + cos(a) * rr
            val y = cy + sin(a) * rr * 0.9f
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Void2.copy(alpha = 0.5f * fade * (1f - collapse)), style = Stroke(2f * dp, cap = StrokeCap.Round))
    }
    for (i in 0 until 40) {
        val ph = (p * 2f + otr(i, 1)) % 1f
        val rr = (1f - ph) * w * 0.7f * open
        val a = OT * otr(i, 2) + ph * 4f
        drawCircle(Void3.copy(alpha = sin(ph * PI.toFloat()) * 0.9f * fade), (0.8f + 1.8f * otr(i, 3)) * dp, Offset(cx + cos(a) * rr, cy + sin(a) * rr * 0.9f))
    }
    rotate(-18f, Offset(cx, cy)) {
        drawOval(Void3.copy(alpha = 0.85f * fade * (1f - collapse)), Offset(cx - r * 1.9f, cy - r * 0.42f), Size(r * 3.8f, r * 0.84f), style = Stroke(max(r * 0.08f, 1f)))
    }
    drawCircle(Color.Black, r, Offset(cx, cy))
    drawCircle(Void3.copy(alpha = fade * (1f - collapse)), r * 1.04f, Offset(cx, cy), style = Stroke(max(r * 0.07f, 1f)))
    if (p > 0.84f) {
        val s = ((p - 0.84f) / 0.16f).coerceIn(0f, 1f)
        drawCircle(Void3.copy(alpha = (1f - s) * fade), s * w * 0.85f, Offset(cx, cy), style = Stroke(4f * dp * (1f - s) + 1f * dp))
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
}

private fun DrawScope.drawOwnerBubbleDeco(id: String, t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    when (ownerThemeOf(id)) {
        "storm" -> {
            for (i in 0 until 5) drawCircle(Color(0xFF0A1236).copy(alpha = 0.25f), h * 0.5f, Offset(((t + otr(i, 1)) % 1f) * w * 1.3f - w * 0.15f, h * otr(i, 2)))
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
            drawCircle(Holy.copy(alpha = 0.06f + 0.05f * sin(t * OT)), h * 0.9f, Offset(w * 0.1f, h * 0.2f))
        }
        "phoenix" -> {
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
}
