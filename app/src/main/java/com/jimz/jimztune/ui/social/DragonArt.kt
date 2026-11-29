package com.jimz.jimztune.ui.social

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pustaka gambar naga Raja Iblis. Satu naga yang sama dipakai di tiga tempat dengan ukuran berbeda:
 * naga raksasa yang berputar saat profil dibuka, naga kecil yang mengorbit bingkai foto, dan naga yang bertengger
 * di atas gelembung chat. Semuanya digambar dari tulang punggung (daftar titik) sehingga badannya mengalir.
 */
private const val TAU = (2 * PI).toFloat()

internal object Dragon {
    val Dark = Color(0xFF15030A)
    val Mid = Color(0xFF5E0A18)
    val Red = Color(0xFFD4142B)
    val Glow = Color(0xFFFF5A3A)
    val Belly = Color(0xFF9A3A22)
    val Bone = Color(0xFFFFD9BE)
    val Eye = Color(0xFFFFD23F)
}

private fun nrm(o: Offset): Offset {
    val l = sqrt(o.x * o.x + o.y * o.y)
    return if (l < 1e-4f) Offset(1f, 0f) else Offset(o.x / l, o.y / l)
}

private fun mix(a: Offset, b: Offset, k: Float) = Offset(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)
private fun dist(a: Offset, b: Offset): Float { val dx = a.x - b.x; val dy = a.y - b.y; return sqrt(dx * dx + dy * dy) }

private fun rn(i: Int, k: Int): Float {
    val x = sin((i * 12.9898f + k * 78.233f).toDouble()) * 43758.5453
    return (x - floor(x)).toFloat()
}

private fun smooth(x: Float): Float { val c = x.coerceIn(0f, 1f); return c * c * (3f - 2f * c) }

/** Sisi punggung relatif terhadap arah hadap. sgn = 1: punggung di atas saat menghadap kanan; -1: dicerminkan. */
internal fun dragonBack(fwd: Offset, sgn: Float) = Offset(fwd.y * sgn, -fwd.x * sgn)

// ------------------------------------------------------------------------------------ badan

/** [pts] dari leher (indeks 0, dekat kepala) sampai ujung ekor; [half] setengah lebar badan di tiap titik. */
internal fun DrawScope.dragonBody(pts: List<Offset>, half: List<Float>, u: Float, sgn: Float = 1f) {
    val n = pts.size
    if (n < 3) return
    val fwd = List(n) { i -> nrm(pts[max(i - 1, 0)] - pts[min(i + 1, n - 1)]) }
    val up = List(n) { dragonBack(fwd[it], sgn) }
    fun side(i: Int, k: Float) = Offset(pts[i].x + up[i].x * half[i] * k, pts[i].y + up[i].y * half[i] * k)

    val outline = Path().apply {
        val a = side(0, 1f)
        moveTo(a.x, a.y)
        for (i in 1 until n) { val p = side(i, 1f); lineTo(p.x, p.y) }
        for (i in n - 1 downTo 0) { val p = side(i, -1f); lineTo(p.x, p.y) }
        close()
    }
    drawPath(outline, Dragon.Glow.copy(alpha = 0.20f), style = Stroke(u * 0.9f, join = StrokeJoin.Round))
    drawPath(outline, Dragon.Dark)
    // perut berlapis
    for (i in 0 until n - 1) {
        drawLine(Dragon.Belly.copy(alpha = 0.9f), side(i, -0.45f), side(i + 1, -0.45f), (half[i] * 0.8f).coerceAtLeast(1f), StrokeCap.Round)
    }
    for (i in 1 until n - 1 step 2) {
        drawLine(Dragon.Dark.copy(alpha = 0.6f), side(i, -0.95f), side(i, -0.05f), (u * 0.12f).coerceAtLeast(0.8f))
    }
    // punggung menyala
    for (i in 0 until n - 1) {
        drawLine(Dragon.Glow.copy(alpha = 0.75f), side(i, 0.62f), side(i + 1, 0.62f), (u * 0.16f).coerceAtLeast(0.8f), StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.07f), side(i, 0.2f), side(i + 1, 0.2f), (half[i] * 0.35f).coerceAtLeast(0.8f), StrokeCap.Round)
    }
    // duri punggung
    for (i in 2 until n - 2 step 2) {
        val h = half[i]
        val baseC = pts[i] + up[i] * (h * 0.85f)
        val a = baseC + fwd[i] * (u * 0.42f)
        val b = baseC - fwd[i] * (u * 0.42f)
        val tip = pts[i] + up[i] * (h + u * 0.85f * ((0.35f + h / (u * 1.2f)).coerceAtMost(1f))) - fwd[i] * (u * 0.95f)
        val spike = Path().apply { moveTo(a.x, a.y); lineTo(tip.x, tip.y); lineTo(b.x, b.y); close() }
        drawPath(spike, Dragon.Glow.copy(alpha = 0.95f))
        drawPath(spike, Dragon.Dark.copy(alpha = 0.6f), style = Stroke((u * 0.07f).coerceAtLeast(0.6f), join = StrokeJoin.Round))
    }
    // ujung ekor berbentuk tombak
    val c0 = pts[n - 1]
    val tailDir = fwd[n - 1] * -1f
    val ux = up[n - 1]
    val spade = Path().apply {
        moveTo(c0.x, c0.y)
        val c1 = c0 + tailDir * (u * 0.7f) + ux * (u * 1.4f)
        val e = c0 + tailDir * (u * 2.6f)
        quadraticBezierTo(c1.x, c1.y, e.x, e.y)
        val c2 = c0 + tailDir * (u * 0.7f) - ux * (u * 1.4f)
        quadraticBezierTo(c2.x, c2.y, c0.x, c0.y)
        close()
    }
    drawPath(spade, Brush.linearGradient(listOf(Dragon.Red, Dragon.Glow), c0, c0 + tailDir * (u * 2.6f)))
}

// ------------------------------------------------------------------------------------ kepala

/** [fwd] arah hadap kepala, [mouth] 0..1 seberapa lebar rahangnya terbuka, [t] jam 0..1 (asap hidung, kumis). */
internal fun DrawScope.dragonHead(pos: Offset, fwd: Offset, u: Float, mouth: Float, t: Float, sgn: Float = 1f, eye: Float = 1f) {
    val up = dragonBack(fwd, sgn)
    fun p(x: Float, y: Float) = Offset(pos.x + fwd.x * x * u + up.x * y * u, pos.y + fwd.y * x * u + up.y * y * u)
    fun quad(a: Offset, c: Offset, e: Offset, s: Float): Offset { val k = 1f - s; return Offset(k * k * a.x + 2 * k * s * c.x + s * s * e.x, k * k * a.y + 2 * k * s * c.y + s * s * e.y) }
    val sw = (u * 0.09f).coerceAtLeast(0.7f)
    val rim = Dragon.Glow.copy(alpha = 0.8f)
    val big = u > 6f   // detail halus hanya kalau cukup besar untuk terlihat

    // surai/sirip leher: duri-duri yang berkibar di belakang kepala
    for (i in 0 until 6) {
        val f = i / 5f
        val b = p(-0.75f - 0.28f * i, 0.55f - 0.1f * i)
        val sway = sin(t * TAU * 2f - i * 0.8f) * 0.28f
        val tip = p(-1.5f - 0.5f * i + sway, 1.55f - 0.2f * i + sway * 0.7f)
        val a2 = p(-0.45f - 0.28f * i, 0.75f - 0.1f * i)
        val sp = Path().apply { moveTo(b.x, b.y); quadraticBezierTo(mix(b, tip, 0.5f).x + up.x * u * 0.25f, mix(b, tip, 0.5f).y + up.y * u * 0.25f, tip.x, tip.y); lineTo(a2.x, a2.y); close() }
        drawPath(sp, Brush.linearGradient(listOf(Dragon.Mid, Color(0xFFFFB347).copy(alpha = 0.9f - 0.08f * i)), b, tip))
        if (f < 0.9f) drawPath(sp, rim.copy(alpha = 0.35f), style = Stroke(sw * 0.45f, join = StrokeJoin.Round))
    }

    // kumis berkibar: dua helai panjang + helai pendek, ujungnya berpendar
    for (s in 0 until 3) {
        val path = Path()
        val o = p(1.25f, -0.12f - 0.17f * s)
        path.moveTo(o.x, o.y)
        var last = o
        val n = if (s == 2) 6 else 10
        for (k in 1..n) {
            val x = 1.25f - k * (if (s == 2) 0.5f else 0.62f)
            val y = -0.12f - 0.17f * s - k * 0.15f + sin(k * 0.75f - t * TAU * 3f + s * 1.7f) * (0.2f + 0.045f * k)
            last = p(x, y)
            path.lineTo(last.x, last.y)
        }
        drawPath(path, Dragon.Glow.copy(alpha = 0.22f), style = Stroke(sw * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, Color(0xFFFFB347).copy(alpha = 0.8f - 0.12f * s), style = Stroke(sw * (1.0f - 0.15f * s), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Color(0xFFFFE9A0).copy(alpha = 0.8f), sw * 0.9f, last, blendMode = BlendMode.Plus)
    }

    // tanduk utama beruas, melengkung ke belakang, dengan gurat dan ujung tulang
    run {
        val a = p(0.4f, 0.6f); val c = p(-0.9f, 2.25f); val e = p(-3.4f, 1.75f)
        val ia = p(-0.3f, 0.3f); val ic = p(-1.05f, 1.2f)
        val horn = Path().apply { moveTo(a.x, a.y); quadraticBezierTo(c.x, c.y, e.x, e.y); quadraticBezierTo(ic.x, ic.y, ia.x, ia.y); close() }
        drawPath(horn, Brush.linearGradient(listOf(Dragon.Mid, Color(0xFFB04A3A), Dragon.Bone), p(0.3f, 0.5f), e))
        for (k in 1..5) {
            val s = 0.12f + 0.15f * k
            if (s < 0.95f) {
                val o1 = quad(a, c, e, s)
                val o2 = mix(quad(ia, ic, e, s), o1, 0.0f)
                drawLine(Dragon.Dark.copy(alpha = 0.5f), o1, o2, sw * 0.8f, StrokeCap.Round)
            }
        }
        drawPath(horn, rim, style = Stroke(sw * 0.8f, join = StrokeJoin.Round))
    }
    // tanduk kedua + duri alis kecil
    run {
        val a = p(0.0f, 0.42f); val c = p(-0.8f, 1.3f); val e = p(-2.2f, 0.7f)
        val horn2 = Path().apply { moveTo(a.x, a.y); quadraticBezierTo(c.x, c.y, e.x, e.y); val c2 = p(-0.8f, 0.45f); val e2 = p(-0.2f, 0.05f); quadraticBezierTo(c2.x, c2.y, e2.x, e2.y); close() }
        drawPath(horn2, Brush.linearGradient(listOf(Dragon.Mid, Dragon.Bone), p(0f, 0.3f), e))
        drawPath(horn2, rim.copy(alpha = 0.5f), style = Stroke(sw * 0.6f, join = StrokeJoin.Round))
    }
    val browSpike = Path().apply { val a = p(1.05f, 0.78f); moveTo(a.x, a.y); val b = p(0.55f, 1.35f); lineTo(b.x, b.y); val c = p(0.75f, 0.7f); lineTo(c.x, c.y); close() }
    drawPath(browSpike, Dragon.Bone)

    // duri pipi (dua)
    for (k in 0 until 2) {
        val ch = Path().apply {
            val a = p(0.2f - 0.5f * k, -0.45f - 0.1f * k); moveTo(a.x, a.y)
            val b = p(-1.15f - 0.5f * k, -1.0f - 0.35f * k); lineTo(b.x, b.y)
            val c = p(0.65f - 0.5f * k, -0.75f - 0.1f * k); lineTo(c.x, c.y)
            close()
        }
        drawPath(ch, Dragon.Bone.copy(alpha = 0.9f - 0.2f * k))
    }

    // rahang bawah (turun saat mulut terbuka), bersisik, dengan taring bawah
    val drop = mouth * 1.15f
    val jaw = Path().apply {
        val a = p(-0.5f, -0.05f); moveTo(a.x, a.y)
        val b = p(2.15f, -0.1f - drop); lineTo(b.x, b.y)
        val c = p(2.0f, -0.42f - drop * 1.05f); lineTo(c.x, c.y)
        val c1 = p(1.0f, -0.78f - drop * 0.7f); val d = p(0.2f, -0.74f - drop * 0.4f); quadraticBezierTo(c1.x, c1.y, d.x, d.y)
        close()
    }
    // bagian dalam mulut menyala + lidah (digambar sebelum rahang supaya rahang menutupi tepinya)
    if (mouth > 0.1f) {
        val inner = Path().apply {
            val a = p(0.4f, -0.06f); moveTo(a.x, a.y)
            val b = p(2.3f, -0.06f); lineTo(b.x, b.y)
            val c = p(2.1f, -0.14f - drop); lineTo(c.x, c.y)
            val d = p(0.4f, -0.3f - drop * 0.4f); lineTo(d.x, d.y)
            close()
        }
        val ia = (mouth * 1.4f).coerceAtMost(1f)
        drawPath(inner, Brush.linearGradient(listOf(Color(0xFFFF4A1F).copy(alpha = ia), Color(0xFFFFE08A).copy(alpha = ia)), p(0.5f, -0.1f), p(2.3f, -0.1f - drop)))
        val tg = Path().apply {
            val a = p(0.7f, -0.12f - drop * 0.3f); moveTo(a.x, a.y)
            val c = p(1.5f, -0.2f - drop * 0.5f + sin(t * TAU * 4f) * 0.06f); val e = p(2.15f, -0.18f - drop * 0.78f); quadraticBezierTo(c.x, c.y, e.x, e.y)
            val c2 = p(1.4f, -0.34f - drop * 0.6f); val e2 = p(0.7f, -0.25f - drop * 0.35f); quadraticBezierTo(c2.x, c2.y, e2.x, e2.y)
            close()
        }
        drawPath(tg, Color(0xFFC21A33).copy(alpha = ia))
    }
    drawPath(jaw, Brush.linearGradient(listOf(Dragon.Dark, Color(0xFF7A0E20)), p(0f, -0.75f), p(2f, -0.1f)))
    if (big) for (k in 0 until 4) {
        val x = 0.1f + k * 0.5f
        drawArc(Color.Black.copy(alpha = 0.35f), 200f, 140f, false, p(x, -0.6f - drop * 0.5f), androidx.compose.ui.geometry.Size(u * 0.42f, u * 0.3f), style = Stroke(sw * 0.45f))
    }
    drawPath(jaw, rim.copy(alpha = 0.7f), style = Stroke(sw, join = StrokeJoin.Round))
    // taring bawah
    if (mouth > 0.15f) {
        for (k in 0 until 2) {
            val x = 1.55f + k * 0.4f
            val ft = Path().apply {
                val a = p(x, -0.14f - drop * 0.92f); moveTo(a.x, a.y)
                val b = p(x + 0.16f, -0.14f - drop * 0.95f); lineTo(b.x, b.y)
                val c = p(x + 0.08f, -0.14f - drop * 0.9f + 0.4f * (0.5f + mouth)); lineTo(c.x, c.y)
                close()
            }
            drawPath(ft, Dragon.Bone)
        }
    }

    // kepala atas: moncong, dahi menonjol di atas mata, gundukan hidung
    val skull = Path().apply {
        val a = p(-1.0f, 0.2f); moveTo(a.x, a.y)
        val c1 = p(-0.9f, 1.02f); val e1 = p(0.3f, 0.92f); quadraticBezierTo(c1.x, c1.y, e1.x, e1.y)
        val c2 = p(1.0f, 0.9f); val e2 = p(1.45f, 0.58f); quadraticBezierTo(c2.x, c2.y, e2.x, e2.y)
        val c3 = p(1.9f, 0.52f); val e3 = p(2.3f, 0.5f); quadraticBezierTo(c3.x, c3.y, e3.x, e3.y)
        val c4 = p(2.85f, 0.46f); val e4 = p(2.7f, 0.06f); quadraticBezierTo(c4.x, c4.y, e4.x, e4.y)
        val e5 = p(2.25f, -0.08f); lineTo(e5.x, e5.y)
        val e6 = p(0.4f, -0.1f); lineTo(e6.x, e6.y)
        val e7 = p(-0.7f, -0.15f); lineTo(e7.x, e7.y)
        close()
    }
    drawPath(skull, Brush.linearGradient(listOf(Color(0xFF2A0610), Color(0xFFB0152B), Color(0xFFE0382A)), p(-1f, 0.1f), p(2.7f, 0.4f)))
    // bayangan perut moncong + kilau punggung
    drawPath(skull, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.35f)), startY = p(0f, 0.95f).y.coerceAtMost(p(0f, -0.1f).y), endY = p(0f, 0.95f).y.coerceAtLeast(p(0f, -0.1f).y)))
    if (big) {
        // sisik di pipi & dahi
        for (row in 0 until 3) for (col in 0 until 6) {
            val x = -0.6f + col * 0.42f + (if (row % 2 == 0) 0f else 0.21f)
            val y = 0.12f + row * 0.2f
            drawArc(Color.Black.copy(alpha = 0.3f), 0f, 180f, false, p(x, y + 0.14f), androidx.compose.ui.geometry.Size(u * 0.34f, u * 0.26f), style = Stroke(sw * 0.4f))
        }
        // duri punggung moncong
        for (k in 0 until 6) {
            val x = -0.5f + k * 0.42f
            val h = 0.2f - 0.018f * k + 0.04f * sin(t * TAU * 2f - k)
            val sp = Path().apply { val a = p(x, 0.86f - 0.08f * (k / 5f)); moveTo(a.x, a.y); val b = p(x + 0.12f, 0.86f - 0.08f * (k / 5f) + h * 2f); lineTo(b.x, b.y); val c = p(x + 0.3f, 0.86f - 0.08f * (k / 5f)); lineTo(c.x, c.y); close() }
            drawPath(sp, Dragon.Bone.copy(alpha = 0.75f))
        }
    }
    drawPath(skull, rim, style = Stroke(sw, join = StrokeJoin.Round))
    // taring atas besar + deretan gigi
    if (mouth > 0.12f) {
        for (k in 0 until 5) {
            val x = 0.9f + k * 0.36f
            val big2 = k == 0
            val tooth = Path().apply {
                val a = p(x, -0.08f); moveTo(a.x, a.y)
                val b = p(x + (if (big2) 0.26f else 0.17f), -0.08f); lineTo(b.x, b.y)
                val c = p(x + (if (big2) 0.14f else 0.085f), -0.08f - (if (big2) 0.62f else 0.34f) * (0.5f + mouth)); lineTo(c.x, c.y)
                close()
            }
            drawPath(tooth, Dragon.Bone)
        }
    }

    // mata: rongga gelap, cahaya, iris bergradasi, pupil celah, kilau, alis marah, berkedip
    val eyeC = p(0.85f, 0.46f)
    val brow = Path().apply { val a = p(0.4f, 0.55f); moveTo(a.x, a.y); val c = p(0.9f, 0.95f); val e = p(1.5f, 0.62f); quadraticBezierTo(c.x, c.y, e.x, e.y); val c2 = p(0.95f, 0.72f); quadraticBezierTo(c2.x, c2.y, a.x, a.y); close() }
    drawPath(brow, Color(0xFF14030A))
    if (eye < 0.4f) {
        drawLine(Dragon.Glow.copy(alpha = 0.9f), p(0.55f, 0.44f), p(1.15f, 0.4f), (u * 0.12f).coerceAtLeast(0.7f), StrokeCap.Round)
    } else {
        val blink = if ((t * 3f) % 1f > 0.93f) 0.12f else 1f
        drawCircle(Dragon.Eye.copy(alpha = 0.32f + 0.08f * sin(t * TAU * 2f)), u * 0.75f, eyeC, blendMode = BlendMode.Plus)
        val ey = Path().apply {
            val a = p(0.5f, 0.42f); moveTo(a.x, a.y)
            val c1 = p(0.85f, 0.42f + 0.34f * blink); val e1 = p(1.25f, 0.5f); quadraticBezierTo(c1.x, c1.y, e1.x, e1.y)
            val c2 = p(0.85f, 0.42f - 0.2f * blink); quadraticBezierTo(c2.x, c2.y, a.x, a.y)
            close()
        }
        drawPath(ey, Brush.radialGradient(listOf(Color(0xFFFFF6C8), Dragon.Eye, Color(0xFFFF7A1F)), eyeC, u * 0.5f))
        drawLine(Dragon.Dark, p(0.86f, 0.42f - 0.18f * blink), p(0.86f, 0.42f + 0.3f * blink), (u * 0.09f).coerceAtLeast(0.6f), StrokeCap.Round)
        drawPath(ey, Dragon.Dark, style = Stroke((u * 0.05f).coerceAtLeast(0.5f), join = StrokeJoin.Round))
        if (blink > 0.5f) drawCircle(Color.White.copy(alpha = 0.9f), u * 0.05f, p(0.7f, 0.55f))
    }
    // lubang hidung melebar + asap
    val nos = p(2.38f, 0.28f)
    drawOval(Dragon.Dark, Offset(nos.x - u * 0.12f, nos.y - u * 0.07f), androidx.compose.ui.geometry.Size(u * 0.24f, u * 0.15f))
    drawArc(rim.copy(alpha = 0.6f), 200f, 160f, false, Offset(nos.x - u * 0.16f, nos.y - u * 0.12f), androidx.compose.ui.geometry.Size(u * 0.32f, u * 0.24f), style = Stroke(sw * 0.5f))
    for (k in 0 until 4) {
        val life = (t * 2f + k / 4f) % 1f
        drawCircle(Color(0xFF6A6A78).copy(alpha = 0.32f * (1f - life)), u * (0.12f + 0.34f * life), p(2.5f + life * 1.7f, 0.35f + life * 1.2f + sin(life * 6f + k) * 0.12f))
    }
    // percikan bara kecil dari hidung
    for (k in 0 until 3) {
        val life = (t * 3f + k / 3f) % 1f
        drawCircle(Color(0xFFFFB347).copy(alpha = 0.9f * (1f - life)), u * 0.04f, p(2.55f + life * 0.9f, 0.3f + life * 0.5f + sin(life * 7f + k) * 0.1f), blendMode = BlendMode.Plus)
    }
}

// ------------------------------------------------------------------------------------ sayap

/**
 * Sayap naga: lengan, empat jari bertulang, selaput bergerigi. [up] menjauhi badan, [trail] ke arah ekor,
 * [phase] sudut kepakan (radian), [amp] 1 = kepakan penuh.
 */
internal fun DrawScope.dragonWing(root: Offset, up: Offset, trail: Offset, span: Float, phase: Float, shade: Float = 1f, amp: Float = 1f) {
    fun at(o: Offset, a: Float, b: Float) = Offset(o.x + trail.x * span * a + up.x * span * b, o.y + trail.y * span * a + up.y * span * b)
    val flap = sin(phase) * amp
    val wrist = at(root, 0.22f, 0.5f + 0.34f * flap)
    val fa = floatArrayOf(0.70f, 1.00f, 0.98f, 0.68f)
    val fb = floatArrayOf(0.35f, 0.02f, -0.32f, -0.58f)
    val fc = floatArrayOf(0.55f, 0.50f, 0.42f, 0.30f)
    val tips = List(4) { k -> at(wrist, fa[k], fb[k] + fc[k] * amp * sin(phase - 0.32f * k)) }
    val membrane = Path().apply {
        moveTo(root.x, root.y)
        lineTo(wrist.x, wrist.y)
        lineTo(tips[0].x, tips[0].y)
        for (k in 1..3) {
            val mid = mix(tips[k - 1], tips[k], 0.5f)
            val ctrl = mix(wrist, mid, 0.72f)
            quadraticBezierTo(ctrl.x, ctrl.y, tips[k].x, tips[k].y)
        }
        val back = at(root, 0.42f, -0.06f)
        val ctrl = mix(tips[3], back, 0.5f)
        quadraticBezierTo(ctrl.x, ctrl.y, back.x, back.y)
        lineTo(root.x, root.y)
        close()
    }
    drawPath(membrane, Brush.linearGradient(listOf(Color(0xFF2A0610).copy(alpha = shade), Color(0xFFC0182E).copy(alpha = shade)), root, tips[1]))
    drawPath(membrane, Brush.radialGradient(listOf(Color(0xFFFF8A3D).copy(alpha = 0.30f * shade), Color.Transparent), mix(wrist, tips[1], 0.5f), span * 0.7f))
    val bw = (span * 0.032f).coerceAtLeast(0.8f)
    drawLine(Dragon.Dark.copy(alpha = shade), root, wrist, bw * 2.2f, StrokeCap.Round)
    drawLine(Dragon.Glow.copy(alpha = 0.9f * shade), root, wrist, bw * 0.8f, StrokeCap.Round)
    for (k in 0..3) {
        drawLine(Dragon.Dark.copy(alpha = shade), wrist, tips[k], bw * 1.7f, StrokeCap.Round)
        drawLine(Dragon.Glow.copy(alpha = 0.9f * shade), wrist, tips[k], bw * 0.65f, StrokeCap.Round)
    }
    drawPath(membrane, Dragon.Glow.copy(alpha = 0.55f * shade), style = Stroke(bw * 0.7f, join = StrokeJoin.Round))
    // cakar di pergelangan
    drawLine(Dragon.Bone.copy(alpha = shade), wrist, wrist + up * (span * 0.13f) + trail * (-span * 0.03f), bw * 1.3f, StrokeCap.Round)
}

// ------------------------------------------------------------------------------------ api

/** Semburan api dari [origin] ke arah [dir]. [intensity] 0..1; [len] panjang maksimum; [spread] kelebaran. */
internal fun DrawScope.dragonFire(origin: Offset, dir: Offset, len: Float, spread: Float, intensity: Float, t: Float) {
    if (intensity <= 0.03f) return
    val side = Offset(dir.y, -dir.x)
    for (j in 0 until 44) {
        val life = (t * 2.4f + rn(j, 1)) % 1f
        val d = len * (0.1f + 0.9f * life)
        val lateral = (rn(j, 2) - 0.5f) * 2f * spread * life * len + sin(life * 9f + j) * 0.035f * len
        val c = origin + dir * d + side * lateral
        val r = len * (0.025f + 0.15f * life) * intensity
        val col = when {
            life < 0.22f -> Color(0xFFFFF3B0)
            life < 0.5f -> Color(0xFFFFA52E)
            life < 0.8f -> Color(0xFFE0200F)
            else -> Color(0xFF3A1010)
        }
        val a = (1f - life) * (if (life > 0.8f) 0.5f else 0.9f) * intensity
        drawCircle(col.copy(alpha = a), r, c, blendMode = BlendMode.Plus)
    }
}

// ------------------------------------------------------------------------------------ naga raksasa (intro profil)

/** [p] 0..1 selama ±9 detik: masuk dari kiri bawah, berputar keliling layar sambil menyemburkan api, lalu melesat pergi. */
internal fun DrawScope.drawDragonHero(p: Float) {
    drawDragonEmblem(p)
    val q = (p - 0.17f) / 0.83f
    if (q < -0.02f) { drawHeroAtmosphere(p); return }
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val uH = 12.5f * dp
    val env = smooth(p / 0.05f) * smooth((1f - p) / 0.07f)

    // suasana neraka: tepi layar memerah, kilatan saat naga mengaum
    drawRect(
        Brush.radialGradient(listOf(Color.Transparent, Color(0xFF8A0A1A).copy(alpha = 0.30f * env)), Offset(w / 2f, h / 2f), max(w, h) * 0.75f)
    )
    val roar = (1f - abs(p - 0.17f) / 0.035f).coerceAtLeast(0f)
    if (roar > 0f) {
        drawRect(Color(0xFFFF6A3D).copy(alpha = 0.22f * roar))
        val rr = ((p - 0.14f) / 0.12f).coerceIn(0f, 1f) * w * 0.9f
        drawCircle(Color(0xFFFFB347).copy(alpha = 0.5f * roar), rr, Offset(w * 0.3f, h * 0.45f), style = Stroke(6f * dp))
    }

    // lintasan kepala
    val start = Offset(-0.42f * w, 0.96f * h)
    val cx = 0.5f * w; val cy = 0.44f * h; val rx = 0.37f * w; val ry = 0.29f * h
    val c0 = Offset(cx - rx, cy)
    val ctrl = Offset(cx - rx, cy + ry * 1.9f)
    val turns = 1.25f
    val thEnd = PI.toFloat() + turns * TAU
    val circEnd = Offset(cx + rx * cos(thEnd), cy + ry * sin(thEnd))
    val exitCtrl = Offset(circEnd.x + 0.45f * w, circEnd.y)
    val exitEnd = Offset(1.55f * w, -0.2f * h)
    val speed = 2900f * dp
    fun bez(a: Offset, b: Offset, c: Offset, s: Float): Offset {
        val k = 1f - s
        return Offset(k * k * a.x + 2f * k * s * b.x + s * s * c.x, k * k * a.y + 2f * k * s * b.y + s * s * c.y)
    }
    fun pos(u: Float): Offset = when {
        u < 0f -> start + nrm(ctrl - start) * (u * speed)
        u < 0.2f -> bez(start, ctrl, c0, u / 0.2f)
        u < 0.8f -> {
            val th = PI.toFloat() + turns * TAU * ((u - 0.2f) / 0.6f)
            Offset(cx + rx * cos(th), cy + ry * sin(th))
        }
        u <= 1f -> bez(circEnd, exitCtrl, exitEnd, (u - 0.8f) / 0.2f)
        else -> exitEnd + nrm(exitEnd - exitCtrl) * ((u - 1f) * speed)
    }

    // tulang punggung: ambil titik dengan jarak tetap menyusuri lintasan ke belakang kepala
    val headU = q * 1.13f
    val n = 46
    val segLen = 0.6f * uH
    val raw = ArrayList<Offset>(n)
    var prev = pos(headU)
    raw += prev
    var acc = 0f
    var uu = headU
    var guard = 0
    while (raw.size < n && guard < 1200) {
        uu -= 0.0004f
        val q = pos(uu)
        acc += dist(prev, q)
        prev = q
        if (acc >= segLen) { raw += q; acc = 0f }
        guard++
    }
    if (raw.size < 12) return
    val m = raw.size
    // geliat badan
    val pts = List(m) { i ->
        val f = nrm(raw[max(i - 1, 0)] - raw[min(i + 1, m - 1)])
        val b = dragonBack(f, 1f)
        val wv = sin(i * 0.5f - p * TAU * 6f) * uH * 0.4f * (i / (m - 1f))
        Offset(raw[i].x + b.x * wv, raw[i].y + b.y * wv)
    }
    val half = List(m) { i ->
        if (i <= 9) uH * (0.62f + 0.06f * i)
        else uH * (1.16f * (1f - (i - 9f) / (m - 9f)).coerceAtLeast(0f).pow(0.85f) + 0.14f)
    }

    // percikan bara jatuh dari badan
    for (k in 0 until 34) {
        val idx = (k * 3 + 2) % m
        val life = (p * 11f * 0.7f + rn(k, 3)) % 1f
        val o = pts[idx]
        drawCircle(
            Color(0xFFFF8A3D).copy(alpha = 0.85f * (1f - life) * env),
            (1.2f + 2.2f * rn(k, 4)) * dp,
            Offset(o.x + (rn(k, 5) - 0.5f) * 30f * dp * life, o.y + life * 70f * dp)
        )
    }

    val shoulder = 8
    val fS = nrm(pts[shoulder - 1] - pts[shoulder + 1])
    val upS = dragonBack(fS, 1f)
    val trail = fS * -1f
    val phase = p * 11f * 1.9f * TAU
    val rootNear = pts[shoulder] + upS * (half[shoulder] * 0.7f)
    // sayap jauh (lebih gelap, miring ke belakang)
    val upFar = nrm(upS * 0.8f + trail * 0.5f)
    dragonWing(pts[shoulder - 1] + upS * (half[shoulder] * 0.6f), upFar, trail, uH * 8.2f, phase + 0.9f, 0.55f)
    dragonBody(pts, half, uH)
    dragonWing(rootNear, upS, trail, uH * 10.5f, phase, 1f)

    // kepala + api
    val fwd = nrm(pts[0] - pts[2])
    val win = { a: Float, b: Float -> smooth((q - a) / 0.03f) * smooth((b - q) / 0.03f) }
    val breath = max(max(win(0.12f, 0.32f), win(0.40f, 0.54f)), win(0.60f, 0.74f))
    dragonHead(pts[0], fwd, uH, 0.12f + 0.88f * breath, p * 11f)
    if (breath > 0.03f) {
        val mouth = pts[0] + fwd * (uH * 2.5f) + dragonBack(fwd, 1f) * (uH * -0.5f)
        val dir = nrm(fwd + dragonBack(fwd, 1f) * -0.12f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB347).copy(alpha = 0.5f * breath), Color.Transparent), mouth, uH * 5f), uH * 5f, mouth, blendMode = BlendMode.Plus)
        dragonFire(mouth, dir, uH * 19f, 0.2f, breath, p * 11f)
    }
}

private fun DrawScope.drawHeroAtmosphere(p: Float) {
    val env = smooth(p / 0.05f) * smooth((1f - p) / 0.07f)
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF8A0A1A).copy(alpha = 0.30f * env)), Offset(size.width / 2f, size.height / 2f), max(size.width, size.height) * 0.75f))
}

/**
 * Lambang kepala naga yang menghadap LANGSUNG ke layar di dalam lingkaran sihir. Surai api menyala di belakang kepala,
 * kumis berkibar, lalu naga menghembuskan bola api besar ke arah penonton (bukan memenuhi layar) disertai gelombang
 * kejut dan percikan bara. Mereda saat naga raksasa masuk.
 */
private fun DrawScope.drawDragonEmblem(p: Float) {
    val dp = 1.dp.toPx()
    val a = smooth(p / 0.035f) * (1f - smooth((p - 0.15f) / 0.05f))
    val burn = smooth((p - 0.03f) / 0.09f) * (1f - smooth((p - 0.16f) / 0.06f))
    if (a <= 0f && burn <= 0f) return
    val cx = size.width * 0.5f
    val cy = size.height * 0.4f
    val center = Offset(cx, cy)
    val r0 = min(size.width * 0.42f, 170f * dp)
    val pop = 1f - (1f - smooth(p / 0.06f)).pow(3)
    val r = r0 * (0.5f + 0.5f * pop)
    val shrink = 1f - smooth((p - 0.15f) / 0.05f)
    val tt = p * 11f
    val u = r * 0.3f * shrink * (1f + 0.025f * sin(tt * 6f))
    val mouth = Offset(cx, cy + u * 1.9f)

    if (a > 0f) {
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB3001B).copy(alpha = 0.5f * a), Color.Transparent), center, r * 1.5f), r * 1.5f, center)
        drawCircle(Dragon.Glow.copy(alpha = 0.8f * a), r, center, style = Stroke(2.5f * dp))
        drawCircle(Dragon.Red.copy(alpha = 0.55f * a), r * 0.92f, center, style = Stroke(1.2f * dp))
        rotate(p * 200f, center) {
            for (i in 0 until 48) {
                val ang = TAU * i / 48f
                val r1 = r * 1.02f
                val r2 = r1 + (if (i % 4 == 0) 13f else 6f) * dp
                drawLine(Dragon.Glow.copy(alpha = 0.75f * a), Offset(cx + cos(ang) * r1, cy + sin(ang) * r1), Offset(cx + cos(ang) * r2, cy + sin(ang) * r2), 1.6f * dp)
            }
        }
        rotate(-p * 110f, center) {
            val star = Path()
            for (i in 0..7) {
                val idx = (i * 3) % 7
                val ang = TAU * idx / 7f - PI.toFloat() / 2f
                val x = cx + cos(ang) * r * 0.86f
                val y = cy + sin(ang) * r * 0.86f
                if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
            }
            drawPath(star, Dragon.Glow.copy(alpha = 0.45f * a), style = Stroke(1.4f * dp, join = StrokeJoin.Round))
        }
    }
    if (u > 0.5f) dragonFrontHead(center, u, 0.2f + 0.8f * burn, tt, a)

    if (burn > 0f) {
        val reach = r * 2.6f
        // gelombang kejut
        for (k in 0 until 2) {
            val life = ((p - 0.06f - k * 0.035f) / 0.09f).coerceIn(0f, 1f)
            if (life > 0f && life < 1f) drawCircle(Color(0xFFFFB347).copy(alpha = 0.5f * (1f - life) * burn), reach * life, mouth, style = Stroke((5f - 3f * life) * dp))
        }
        // inti bola api: bercahaya putih-kuning di mulut lalu melebar
        val core = r * (0.35f + 1.25f * burn)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6C8).copy(alpha = 0.95f * burn), Color(0xFFFFA52E).copy(alpha = 0.6f * burn), Color(0xFFD4142B).copy(alpha = 0.25f * burn), Color.Transparent), mouth, core), core, mouth, blendMode = BlendMode.Plus)
        // lidah api bergolak yang naik dan membesar
        for (j in 0 until 46) {
            val life = (tt * 1.4f + rn(j, 1)) % 1f
            val ang = -PI.toFloat() / 2f + (rn(j, 2) - 0.5f) * 3.6f
            val dist = reach * (0.15f + 0.85f * life) * burn
            val c = Offset(mouth.x + cos(ang) * dist, mouth.y + sin(ang) * dist - life * r * 0.45f)
            val rad = r * (0.1f + 0.34f * life) * (0.5f + 0.5f * burn)
            val col = when {
                life < 0.3f -> Color(0xFFFFE9A0)
                life < 0.6f -> Color(0xFFFF9A2E)
                life < 0.85f -> Color(0xFFE0200F)
                else -> Color(0xFF3A1010)
            }
            drawCircle(col.copy(alpha = (1f - life) * 0.4f * burn), rad, c, blendMode = BlendMode.Plus)
        }
        // bara yang terlontar jauh
        for (j in 0 until 32) {
            val life = (tt * 0.9f + rn(j, 6)) % 1f
            val ang = rn(j, 7) * TAU
            val dist = reach * (0.3f + 1.4f * life) * burn
            drawCircle(Color(0xFFFFC857).copy(alpha = (1f - life) * 0.9f * burn), (1f + 2.2f * rn(j, 8)) * dp, Offset(mouth.x + cos(ang) * dist, mouth.y + sin(ang) * dist * 0.9f - life * 20f * dp))
        }
        // semburat hangat tipis di seluruh layar
        drawRect(Color(0xFFFF5A1F).copy(alpha = 0.07f * burn), blendMode = BlendMode.Plus)
    }
}

/**
 * Kepala naga tampak depan: surai api, kumis berkibar, sirip telinga, tanduk beruas, sisik dahi, mata menyala dengan
 * pupil celah, moncong dengan lubang hidung berasap, dan rahang yang terbuka-tutup. [alpha] mengatur kemunculan.
 */
private fun DrawScope.dragonFrontHead(c: Offset, u: Float, mouth: Float, t: Float, alpha: Float) {
    fun p(x: Float, y: Float) = Offset(c.x + x * u, c.y + y * u)
    val sw = (u * 0.08f).coerceAtLeast(1f)
    fun mirror(block: (Float) -> Unit) { block(1f); block(-1f) }
    val al = alpha.coerceIn(0f, 1f)
    if (al <= 0f) return
    val dark = Dragon.Dark.copy(alpha = al)
    val glow = Dragon.Glow.copy(alpha = 0.85f * al)

    // surai api di belakang kepala
    for (i in 0 until 18) {
        val f = i / 17f
        val ang = PI.toFloat() * (1.05f + 0.9f * f)         // busur atas, dari kiri ke kanan
        val flick = 0.7f + 0.3f * sin(t * 5f + i * 1.7f)
        val len = u * (2.4f + 1.9f * sin(f * PI.toFloat())) * flick
        val bx = c.x + cos(ang) * u * 2.2f
        val by = c.y - u * 0.2f + sin(ang) * u * 2.2f
        val tip = Offset(c.x + cos(ang) * (u * 2.2f + len) + sin(t * 4f + i) * u * 0.25f, c.y - u * 0.2f + sin(ang) * (u * 2.2f + len))
        val nx = -sin(ang); val ny = cos(ang)
        val bw = u * 0.42f
        val fl = Path().apply {
            moveTo(bx - nx * bw, by - ny * bw)
            quadraticBezierTo(bx - nx * bw * 0.4f + cos(ang) * len * 0.55f, by - ny * bw * 0.4f + sin(ang) * len * 0.55f, tip.x, tip.y)
            quadraticBezierTo(bx + nx * bw * 0.4f + cos(ang) * len * 0.55f, by + ny * bw * 0.4f + sin(ang) * len * 0.55f, bx + nx * bw, by + ny * bw)
            close()
        }
        drawPath(fl, Brush.linearGradient(listOf(Color(0xFFFFB347).copy(alpha = 0.9f * al), Color(0xFFE0200F).copy(alpha = 0.75f * al), Color(0xFF5E0A18).copy(alpha = 0f)), Offset(bx, by), tip), blendMode = BlendMode.Plus)
    }
    // kumis berkibar
    mirror { sg ->
        for (k in 0 until 2) {
            val path = Path()
            val o = p(sg * 0.9f, 1.0f + 0.3f * k)
            path.moveTo(o.x, o.y)
            for (m in 1..14) {
                val x = 0.9f + m * 0.42f
                val y = 1.0f + 0.3f * k + m * 0.06f + sin(m * 0.7f - t * 6f + k * 1.5f) * (0.15f + 0.04f * m)
                val q = p(sg * x, y)
                path.lineTo(q.x, q.y)
            }
            drawPath(path, glow, style = Stroke(sw * (1.5f - 0.4f * k), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    // sirip telinga
    mirror { sg ->
        val fin = Path().apply {
            val a0 = p(sg * 1.5f, -0.9f); moveTo(a0.x, a0.y)
            val a1 = p(sg * 4.0f, -2.1f); lineTo(a1.x, a1.y)
            val c2 = p(sg * 3.0f, -1.3f); val a2 = p(sg * 3.2f, -0.9f); quadraticBezierTo(c2.x, c2.y, a2.x, a2.y)
            val a3 = p(sg * 4.4f, -0.5f); lineTo(a3.x, a3.y)
            val c4 = p(sg * 3.1f, -0.1f); val a4 = p(sg * 3.0f, 0.2f); quadraticBezierTo(c4.x, c4.y, a4.x, a4.y)
            val a5 = p(sg * 3.7f, 1.0f); lineTo(a5.x, a5.y)
            val c6 = p(sg * 2.4f, 0.6f); val a6 = p(sg * 1.9f, 0.8f); quadraticBezierTo(c6.x, c6.y, a6.x, a6.y)
            close()
        }
        drawPath(fin, Brush.linearGradient(listOf(Color(0xFF2A0610).copy(alpha = al), Color(0xFFE0182E).copy(alpha = al)), p(sg * 1.5f, 0f), p(sg * 4.4f, -0.6f)))
        for (k in 0 until 3) drawLine(glow, p(sg * 1.8f, -0.4f + 0.2f * k), p(sg * (3.4f + 0.2f * k), -1.2f + 0.7f * k), sw * 0.7f, StrokeCap.Round)
        drawPath(fin, glow, style = Stroke(sw, join = StrokeJoin.Round))
    }
    // tanduk beruas, melengkung keluar
    mirror { sg ->
        fun outer(s: Float): Offset { val k = 1f - s; val a0 = p(sg * 0.8f, -1.8f); val c0 = p(sg * 3.0f, -2.2f); val e0 = p(sg * 3.6f, -5.2f); return Offset(k * k * a0.x + 2 * k * s * c0.x + s * s * e0.x, k * k * a0.y + 2 * k * s * c0.y + s * s * e0.y) }
        fun inner(s: Float): Offset { val k = 1f - s; val a0 = p(sg * 1.6f, -1.2f); val c0 = p(sg * 2.0f, -3.3f); val e0 = p(sg * 3.6f, -5.2f); return Offset(k * k * a0.x + 2 * k * s * c0.x + s * s * e0.x, k * k * a0.y + 2 * k * s * c0.y + s * s * e0.y) }
        val horn = Path().apply {
            val a0 = outer(0f); moveTo(a0.x, a0.y)
            val c1 = p(sg * 3.0f, -2.2f); val e1 = outer(1f); quadraticBezierTo(c1.x, c1.y, e1.x, e1.y)
            val c2 = p(sg * 2.0f, -3.3f); val e2 = inner(0f); quadraticBezierTo(c2.x, c2.y, e2.x, e2.y)
            close()
        }
        drawPath(horn, Brush.linearGradient(listOf(Dragon.Mid.copy(alpha = al), Color(0xFFB04A3A).copy(alpha = al), Dragon.Bone.copy(alpha = al)), p(sg * 1.1f, -1.4f), p(sg * 3.6f, -5.2f)))
        for (k in 1..4) { val s = 0.14f + 0.18f * k; if (s < 0.95f) drawLine(Dragon.Dark.copy(alpha = 0.55f * al), outer(s), inner(s), sw * 0.9f, StrokeCap.Round) }
        drawPath(horn, glow, style = Stroke(sw * 0.8f, join = StrokeJoin.Round))
    }
    // tengkorak (kurva halus)
    val skull = Path().apply {
        val a0 = p(0f, -2.6f); moveTo(a0.x, a0.y)
        val e1 = p(2.3f, -0.6f); cubicTo(1.3f * u + c.x, -2.7f * u + c.y, 2.5f * u + c.x, -1.9f * u + c.y, e1.x, e1.y)
        val e2 = p(1.25f, 2.35f); cubicTo(2.1f * u + c.x, 0.4f * u + c.y, 1.9f * u + c.x, 1.7f * u + c.y, e2.x, e2.y)
        val e3 = p(0f, 2.75f); quadraticBezierTo(0.7f * u + c.x, 2.8f * u + c.y, e3.x, e3.y)
        val e4 = p(-1.25f, 2.35f); quadraticBezierTo(-0.7f * u + c.x, 2.8f * u + c.y, e4.x, e4.y)
        val e5 = p(-2.3f, -0.6f); cubicTo(-1.9f * u + c.x, 1.7f * u + c.y, -2.1f * u + c.x, 0.4f * u + c.y, e5.x, e5.y)
        cubicTo(-2.5f * u + c.x, -1.9f * u + c.y, -1.3f * u + c.x, -2.7f * u + c.y, a0.x, a0.y)
        close()
    }
    drawPath(skull, Brush.radialGradient(listOf(Color(0xFFC0182E).copy(alpha = al), Color(0xFF4A0914).copy(alpha = al), Color(0xFF14030A).copy(alpha = al)), p(-0.5f, -0.9f), u * 3.4f))
    // sisik dahi & pipi
    for (row in 0 until 4) for (col in -2..2) {
        val x = col * 0.5f + (if (row % 2 == 0) 0f else 0.25f)
        val y = -2.0f + row * 0.42f
        if (kotlin.math.abs(x) < 1.5f - row * 0.15f) drawArc(Color.Black.copy(alpha = 0.35f * al), 0f, 180f, false, p(x - 0.25f, y - 0.2f), androidx.compose.ui.geometry.Size(u * 0.5f, u * 0.4f), style = Stroke(sw * 0.7f))
    }
    drawOval(Color.White.copy(alpha = 0.07f * al), p(-1.9f, -1.9f), androidx.compose.ui.geometry.Size(u * 1.8f, u * 1.1f))
    drawPath(skull, glow, style = Stroke(sw * 1.2f, join = StrokeJoin.Round))
    drawLine(glow, p(0f, -2.5f), p(0f, 0.1f), sw * 1.3f, StrokeCap.Round)
    // alis & mata
    val flicker = 0.85f + 0.15f * sin(t * 9f)
    mirror { sg ->
        val brow = Path().apply {
            val a0 = p(sg * 0.3f, -0.95f); moveTo(a0.x, a0.y)
            val c1 = p(sg * 1.2f, -1.7f); val e1 = p(sg * 2.1f, -1.35f); quadraticBezierTo(c1.x, c1.y, e1.x, e1.y)
            val c2 = p(sg * 1.5f, -0.9f); val e2 = p(sg * 0.6f, -0.4f); quadraticBezierTo(c2.x, c2.y, e2.x, e2.y)
            close()
        }
        drawPath(brow, dark)
        val eye = Path().apply {
            val a0 = p(sg * 0.5f, -0.3f); moveTo(a0.x, a0.y)
            val c1 = p(sg * 1.2f, -1.05f); val e1 = p(sg * 2.0f, -0.8f); quadraticBezierTo(c1.x, c1.y, e1.x, e1.y)
            val c2 = p(sg * 1.3f, 0.0f); quadraticBezierTo(c2.x, c2.y, a0.x, a0.y)
            close()
        }
        val ec = p(sg * 1.25f, -0.55f)
        drawCircle(Dragon.Eye.copy(alpha = 0.45f * al * flicker), u * 1.0f, ec, blendMode = BlendMode.Plus)
        drawPath(eye, Brush.radialGradient(listOf(Color(0xFFFFF6C8).copy(alpha = al), Dragon.Eye.copy(alpha = al), Color(0xFFFF8A1F).copy(alpha = al)), ec, u * 0.95f))
        drawPath(eye, dark, style = Stroke(sw * 0.8f, join = StrokeJoin.Round))
        drawLine(dark, p(sg * 1.25f, -0.95f), p(sg * 1.25f, -0.18f), sw * 1.0f, StrokeCap.Round)
        drawCircle(Color.White.copy(alpha = 0.9f * al), u * 0.07f, p(sg * 1.05f, -0.72f))
    }
    // moncong, hidung, asap
    val snout = Path().apply {
        val a0 = p(-1.0f, 0.1f); moveTo(a0.x, a0.y)
        val c1 = p(0f, -0.35f); val e1 = p(1.0f, 0.1f); quadraticBezierTo(c1.x, c1.y, e1.x, e1.y)
        val c2 = p(1.15f, 0.8f); val e2 = p(0.85f, 1.2f); quadraticBezierTo(c2.x, c2.y, e2.x, e2.y)
        val e3 = p(-0.85f, 1.2f); lineTo(e3.x, e3.y)
        val c4 = p(-1.15f, 0.8f); quadraticBezierTo(c4.x, c4.y, a0.x, a0.y)
        close()
    }
    drawPath(snout, Brush.verticalGradient(listOf(Color(0xFF8A1024).copy(alpha = al), Color(0xFF2A0610).copy(alpha = al)), startY = p(0f, 0f).y, endY = p(0f, 1.25f).y))
    drawLine(Color.White.copy(alpha = 0.12f * al), p(0f, -0.1f), p(0f, 0.95f), sw * 2f, StrokeCap.Round)
    drawPath(snout, glow, style = Stroke(sw, join = StrokeJoin.Round))
    mirror { sg ->
        val n = p(sg * 0.42f, 0.6f)
        drawOval(dark, Offset(n.x - u * 0.16f, n.y - u * 0.1f), androidx.compose.ui.geometry.Size(u * 0.32f, u * 0.22f))
        for (k in 0 until 2) {
            val life = (t * 1.6f + k * 0.5f) % 1f
            drawCircle(Color(0xFF8A8A98).copy(alpha = 0.3f * (1f - life) * al), u * (0.15f + 0.32f * life), p(sg * (0.45f + life * 0.6f), 0.5f - life * 1.3f))
        }
    }
    // mulut: rahang bawah turun saat menyembur, bagian dalam menyala
    val open = 0.3f + 1.0f * mouth
    val inner = Path().apply {
        val a0 = p(-0.85f, 1.2f); moveTo(a0.x, a0.y)
        val c1 = p(-1.2f, 1.2f + open * 0.9f); val e1 = p(0f, 1.25f + open * 1.15f); quadraticBezierTo(c1.x, c1.y, e1.x, e1.y)
        val c2 = p(1.2f, 1.2f + open * 0.9f); val e2 = p(0.85f, 1.2f); quadraticBezierTo(c2.x, c2.y, e2.x, e2.y)
        close()
    }
    drawPath(inner, Brush.verticalGradient(listOf(Color(0xFFFFF0B0).copy(alpha = al), Color(0xFFFF7A1F).copy(alpha = al), Color(0xFF7A0A1A).copy(alpha = al)), startY = p(0f, 1.2f).y, endY = p(0f, 1.25f + open * 1.15f).y))
    // lidah
    drawOval(Color(0xFFB3122A).copy(alpha = 0.85f * al), p(-0.45f, 1.25f + open * 0.62f), androidx.compose.ui.geometry.Size(u * 0.9f, u * (0.3f + 0.3f * open)))
    // gigi: deretan kecil + taring besar
    for (k in -3..3) {
        if (k == 0) continue
        val x = k * 0.2f + (if (k > 0) 0.4f else -0.4f)
        val tri = Path().apply {
            val a0 = p(x - 0.1f, 1.2f); moveTo(a0.x, a0.y)
            val b0 = p(x + 0.1f, 1.2f); lineTo(b0.x, b0.y)
            val c0 = p(x, 1.2f + 0.32f); lineTo(c0.x, c0.y)
            close()
        }
        drawPath(tri, Dragon.Bone.copy(alpha = al))
    }
    mirror { sg ->
        val fang = Path().apply {
            val a0 = p(sg * 0.2f, 1.2f); moveTo(a0.x, a0.y)
            val b0 = p(sg * 0.62f, 1.2f); lineTo(b0.x, b0.y)
            val c0 = p(sg * 0.46f, 1.2f + 0.85f); lineTo(c0.x, c0.y)
            close()
        }
        drawPath(fang, Dragon.Bone.copy(alpha = al))
        val fangL = Path().apply {
            val yb = 1.25f + open * 1.1f
            val a0 = p(sg * 0.35f, yb); moveTo(a0.x, a0.y)
            val b0 = p(sg * 0.78f, yb - 0.05f); lineTo(b0.x, b0.y)
            val c0 = p(sg * 0.58f, yb - 0.7f); lineTo(c0.x, c0.y)
            close()
        }
        drawPath(fangL, Dragon.Bone.copy(alpha = al))
    }
    // dagu
    val yb = 1.25f + open * 1.15f
    val chin = Path().apply {
        val a0 = p(-1.05f, yb - 0.05f); moveTo(a0.x, a0.y)
        val c1 = p(0f, yb + 1.0f); val e1 = p(1.05f, yb - 0.05f); quadraticBezierTo(c1.x, c1.y, e1.x, e1.y)
        close()
    }
    drawPath(chin, Brush.verticalGradient(listOf(Color(0xFF4A0914).copy(alpha = al), Dragon.Dark.copy(alpha = al)), startY = p(0f, yb).y, endY = p(0f, yb + 0.9f).y))
    drawPath(chin, glow, style = Stroke(sw, join = StrokeJoin.Round))
    // ---- detail tambahan: permata dahi, duri sepanjang batang hidung, sisik pipi, kelopak berkedip, janggut
    val gp = 0.6f + 0.4f * sin(t * 4f)
    val gem = Path().apply { val a = p(0f, -2.15f); moveTo(a.x, a.y); val b = p(0.28f, -1.8f); lineTo(b.x, b.y); val d = p(0f, -1.4f); lineTo(d.x, d.y); val e = p(-0.28f, -1.8f); lineTo(e.x, e.y); close() }
    drawCircle(Color(0xFFFFB347).copy(alpha = 0.45f * gp * al), u * 0.7f, p(0f, -1.8f), blendMode = BlendMode.Plus)
    drawPath(gem, Brush.verticalGradient(listOf(Color(0xFFFFF3B0).copy(alpha = al), Color(0xFFFF3B1F).copy(alpha = al)), startY = p(0f, -2.15f).y, endY = p(0f, -1.4f).y))
    drawPath(gem, Dragon.Bone.copy(alpha = 0.8f * al), style = Stroke(sw * 0.5f, join = StrokeJoin.Round))
    for (k in 0 until 5) {
        val y = -1.2f + k * 0.26f
        val sz = 0.16f - 0.015f * k
        val sp = Path().apply { val a = p(-sz, y + 0.12f); moveTo(a.x, a.y); val b = p(0f, y - 0.14f); lineTo(b.x, b.y); val d = p(sz, y + 0.12f); lineTo(d.x, d.y); close() }
        drawPath(sp, Dragon.Bone.copy(alpha = 0.8f * al))
    }
    mirror { sg ->
        for (k in 0 until 3) {
            val q = p(sg * (1.35f + 0.17f * k), 0.9f + 0.28f * k)
            val tri = Path().apply { moveTo(q.x, q.y); val b = p(sg * (1.65f + 0.17f * k), 0.78f + 0.28f * k); lineTo(b.x, b.y); val d = p(sg * (1.5f + 0.17f * k), 1.15f + 0.28f * k); lineTo(d.x, d.y); close() }
            drawPath(tri, Dragon.Bone.copy(alpha = (0.85f - 0.15f * k) * al))
        }
        val ec = p(sg * 1.25f, -0.55f)
        if ((t * 0.5f) % 1f > 0.96f) drawOval(Color(0xFF2A0610).copy(alpha = al), Offset(ec.x - u * 0.8f, ec.y - u * 0.5f), androidx.compose.ui.geometry.Size(u * 1.6f, u * 0.95f))
        val jg = Path().apply { val a = p(sg * 0.4f, 2.4f); moveTo(a.x, a.y); val c = p(sg * 0.2f, 3.4f + 0.2f * sin(t * 3f)); val e = p(0f, 3.8f); quadraticBezierTo(c.x, c.y, e.x, e.y) }
        drawPath(jg, glow, style = Stroke(sw * 0.9f, cap = StrokeCap.Round))
    }
}

// ------------------------------------------------------------------------------------ naga kecil mengorbit foto profil

/** Naga mungil yang terbang melingkari bingkai foto sambil mengepak. [t] jam 0..1 (6 detik = 1 putaran). */
internal fun DrawScope.drawBabyDragon(c: Offset, orbit: Float, u: Float, t: Float) {
    val n = 18
    val segLen = 0.55f * u
    val step = segLen / orbit
    val head = t * TAU
    val pts = List(n) { i ->
        val a = head - i * step
        val r = orbit + sin(i * 0.7f - t * TAU * 8f) * u * 0.3f
        Offset(c.x + cos(a) * r, c.y + sin(a) * r)
    }
    val half = List(n) { i ->
        if (i < 4) u * (0.45f + 0.08f * i) else u * (0.77f * (1f - (i - 4f) / (n - 4f)).coerceAtLeast(0f).pow(0.9f) + 0.1f)
    }
    val sh = 4
    val f = nrm(pts[sh - 1] - pts[sh + 1])
    val up = dragonBack(f, 1f)
    val trail = f * -1f
    val phase = t * 8f * TAU
    dragonWing(pts[sh - 1] + up * (half[sh] * 0.5f), nrm(up * 0.85f + trail * 0.45f), trail, u * 3.4f, phase + 0.8f, 0.55f)
    dragonBody(pts, half, u)
    dragonWing(pts[sh] + up * (half[sh] * 0.6f), up, trail, u * 4.4f, phase, 1f)
    val fwd = nrm(pts[0] - pts[2])
    val burst = ((sin(t * TAU * 2f + 0.5f) - 0.55f) / 0.45f).coerceAtLeast(0f)
    dragonHead(pts[0], fwd, u * 0.95f, 0.1f + 0.7f * burst, t)
    if (burst > 0.03f) {
        val mouth = pts[0] + fwd * (u * 2.4f)
        dragonFire(mouth, fwd, u * 6.5f, 0.22f, burst, t)
    }
}

// ------------------------------------------------------------------------------------ naga rebahan di atas gelembung chat

/**
 * Naga yang rebahan memanjang di tepi atas gelembung (menghadap kiri), kepala bersandar di kaki depan, sayap terlipat,
 * dada naik-turun mendengkur, sesekali mendengus api kecil dan menghembuskan "z".
 * [left] sisi kiri badan, [length] panjang badan sampai pangkal ekor, [topY] garis tepi atas gelembung.
 */
internal fun DrawScope.drawLyingDragon(left: Float, topY: Float, length: Float, u: Float, t: Float) {
    val n = 34
    val breath = sin(t * TAU * 2f)
    val pts = List(n) { i ->
        val k = i / (n - 1f)
        var x = left + length * k
        var lift = 0.85f + 0.5f * sin(k * PI.toFloat()) + 0.1f * breath * sin(k * PI.toFloat())
        if (k > 0.86f) { val d = (k - 0.86f) / 0.14f; lift -= d * d * 3.6f; x += d * 0.6f * u }
        val sway = sin(t * TAU * 2f - k * 5f) * 0.18f * u * k
        Offset(x, topY - u * lift + sway)
    }
    val half = List(n) { i ->
        val k = i / (n - 1f)
        if (k < 0.45f) u * (0.55f + 0.6f * sin(min(k / 0.45f, 1f) * PI.toFloat() / 2f))
        else u * (1.15f * (1f - (k - 0.45f) / 0.55f).coerceAtLeast(0f).pow(0.9f) + 0.1f)
    }
    val sgn = -1f
    val wi = (n * 0.3f).toInt()
    val fW = nrm(pts[wi - 1] - pts[wi + 1])
    val upW = dragonBack(fW, sgn)
    val trailW = fW * -1f
    val phase = t * TAU * 2f
    // sayap lipat: yang jauh lebih gelap
    dragonWing(pts[wi - 1] + upW * (half[wi] * 0.5f), nrm(upW + trailW * 0.5f), trailW, u * 5.2f, phase + 0.5f, 0.5f, 0.16f)
    // kaki belakang (paha) & kaki depan
    val hip = pts[(n * 0.7f).toInt()]
    drawCircle(Color(0xFF2A0610), u * 1.25f, Offset(hip.x, hip.y + u * 0.15f))
    drawCircle(Dragon.Glow.copy(alpha = 0.6f), u * 1.25f, Offset(hip.x, hip.y + u * 0.15f), style = Stroke(u * 0.1f))
    drawLine(Dragon.Dark, Offset(hip.x, hip.y + u * 0.3f), Offset(hip.x - u * 1.5f, topY + u * 0.1f), u * 0.85f, StrokeCap.Round)
    dragonBody(pts, half, u, sgn)
    dragonWing(pts[wi] + upW * (half[wi] * 0.65f), upW, trailW, u * 6.4f, phase, 1f, 0.18f)
    val shoulder = pts[3]
    val paw = Offset(shoulder.x - u * 1.7f, topY + u * 0.1f)
    drawLine(Dragon.Dark, Offset(shoulder.x, shoulder.y + u * 0.3f), paw, u * 0.9f, StrokeCap.Round)
    drawLine(Dragon.Glow.copy(alpha = 0.55f), Offset(shoulder.x, shoulder.y + u * 0.3f), paw, u * 0.12f, StrokeCap.Round)
    for (c in 0..2) drawLine(Dragon.Bone, paw + Offset(-u * 0.25f, (c - 1) * u * 0.2f), paw + Offset(-u * 0.95f, (c - 1) * u * 0.28f + u * 0.1f), (u * 0.14f).coerceAtLeast(0.7f), StrokeCap.Round)
    // kepala bersandar menghadap kiri
    val fwd = nrm(Offset(-1f, 0.1f))
    val head = pts[0] + Offset(-u * 0.2f, u * 0.1f)
    dragonHead(head, fwd, u * 0.95f, 0.04f, t, sgn, 0.1f)
    val nostril = head + fwd * (u * 2.4f) + dragonBack(fwd, sgn) * (u * 0.3f)
    val snort = smooth((sin(t * TAU * 2f - 1.0f) - 0.72f) / 0.28f)
    if (snort > 0.03f) dragonFire(nostril, nrm(Offset(-1f, -0.5f)), u * 5.5f, 0.25f, snort * 0.8f, t)
    // "z z z" mengambang
    for (k in 0 until 3) {
        val life = (t * 2f / 1f + k / 3f) % 1f
        val zx = nostril.x - u * (1.2f + life * 3.4f)
        val zy = nostril.y - u * (1.6f + life * 3.8f)
        val zs = u * (0.45f + 0.25f * k + 0.2f * life)
        val a = (1f - life) * 0.85f * smooth(life / 0.15f)
        val z = Path().apply {
            moveTo(zx - zs, zy - zs); lineTo(zx + zs, zy - zs); lineTo(zx - zs, zy + zs); lineTo(zx + zs, zy + zs)
        }
        drawPath(z, Color(0xFFFFD9BE).copy(alpha = a), style = Stroke((u * 0.16f).coerceAtLeast(0.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}


// ------------------------------------------------------------------------------------ pelat nama Raja Iblis

/**
 * Pelat nama Raja Iblis: obsidian bersisik dengan retakan lava yang berdenyut, sepasang sayap naga yang mengepak pelan
 * di kedua ujung, lidah api di dasar, bingkai emas bergerigi dengan kilau yang melintas dan bara yang naik.
 */
internal fun DrawScope.drawDemonPlate(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val pulse = 0.55f + 0.45f * abs(sin(t * TAU * 2f))
    drawRect(Brush.horizontalGradient(listOf(Color(0xFF07010A), Color(0xFF3A0714), Color(0xFF8E0C1E), Color(0xFF3A0714), Color(0xFF07010A))))
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.45f))))
    // sisik naga
    val sc = max(h * 0.24f, 8f * dp)
    var row = 0
    var y = 0f
    while (y < h + sc) {
        var x = if (row % 2 == 0) 0f else sc / 2f
        while (x < w + sc) {
            drawArc(Color.Black.copy(alpha = 0.35f), 0f, 180f, false, Offset(x - sc / 2f, y - sc / 2f), androidx.compose.ui.geometry.Size(sc, sc), style = Stroke(1.1f * dp))
            drawArc(Dragon.Glow.copy(alpha = 0.08f), 180f, 90f, false, Offset(x - sc / 2f, y - sc / 2f), androidx.compose.ui.geometry.Size(sc, sc), style = Stroke(0.8f * dp))
            x += sc
        }
        y += sc * 0.5f
        row++
    }
    // sayap di kedua ujung (dibelakang retakan lava)
    val ph = t * TAU * 2f
    dragonWing(Offset(w * 0.995f, h * 1.02f), Offset(0f, -1f), Offset(-1f, 0f), h * 1.5f, ph, 0.7f, 0.5f)
    dragonWing(Offset(w * 0.005f, h * 1.02f), Offset(0f, -1f), Offset(1f, 0f), h * 1.5f, ph + 0.4f, 0.7f, 0.5f)
    // retakan lava
    for (c in 0 until 6) {
        var x = w * (0.12f + 0.15f * c + 0.04f * rn(c, 1))
        var yy = if (c % 2 == 0) 0f else h
        val dir = if (c % 2 == 0) 1f else -1f
        val path = Path().apply { moveTo(x, yy) }
        for (k in 1..5) {
            x += (rn(c * 7 + k, 2) - 0.5f) * h * 0.9f
            yy += dir * h / 5f
            path.lineTo(x, yy)
        }
        drawPath(path, Color(0xFFFF3B1F).copy(alpha = 0.25f * pulse), style = Stroke(5f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, Color(0xFFFFB347).copy(alpha = 0.85f * pulse), style = Stroke(1.3f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // lidah api di dasar
    val nf = max((w / (h * 0.7f)).toInt(), 6)
    for (i in 0 until nf) {
        val x = w * (i + 0.5f) / nf
        val fl = 0.5f + 0.5f * abs(sin(t * TAU * 3f + i * 1.9f))
        val ht = h * 0.55f * fl * (0.6f + 0.4f * rn(i, 3))
        val bw = w / nf * 0.42f
        val fire = Path().apply {
            moveTo(x - bw, h)
            quadraticBezierTo(x - bw * 0.3f, h - ht * 0.6f, x + sin(t * TAU * 4f + i) * bw * 0.5f, h - ht)
            quadraticBezierTo(x + bw * 0.3f, h - ht * 0.6f, x + bw, h)
            close()
        }
        drawPath(fire, Brush.verticalGradient(listOf(Color(0xFFFFE08A).copy(alpha = 0.0f), Color(0xFFFF7A2E).copy(alpha = 0.55f), Color(0xFFD4142B).copy(alpha = 0.8f)), startY = h - ht, endY = h))
    }
    // bara naik
    for (i in 0 until 10) {
        val life = (t * (0.8f + rn(i, 4)) * 2f + rn(i, 5)) % 1f
        drawCircle(Color(0xFFFFB347).copy(alpha = (1f - life) * 0.9f), (0.8f + 1.4f * rn(i, 6)) * dp, Offset(w * rn(i, 7) + sin(life * 6f + i) * 4f * dp, h * (1f - life)))
    }
    // kilau melintas
    val sx = ((t * 1.4f) % 1.4f - 0.2f) * w
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent), startX = sx - w * 0.12f, endX = sx + w * 0.12f))
    // bingkai emas bergerigi di atas & bawah
    val gold = Brush.horizontalGradient(listOf(Color(0xFFC9951A), Color(0xFFFFE9A0), Color(0xFFC9951A), Color(0xFFFFE9A0), Color(0xFFC9951A)))
    drawRect(gold, Offset(0f, 0f), androidx.compose.ui.geometry.Size(w, 2f * dp))
    drawRect(gold, Offset(0f, h - 2f * dp), androidx.compose.ui.geometry.Size(w, 2f * dp))
    val teeth = (w / (7f * dp)).toInt()
    for (i in 0 until teeth) {
        val x = w * (i + 0.5f) / teeth
        val tri = Path().apply { moveTo(x - 2.5f * dp, 2f * dp); lineTo(x, 5.5f * dp); lineTo(x + 2.5f * dp, 2f * dp); close() }
        drawPath(tri, Color(0xFFFFE9A0).copy(alpha = 0.75f))
    }
    // tanduk di sudut
    for (sg in listOf(0f, 1f)) {
        val bx = if (sg == 0f) 0f else w
        val dir = if (sg == 0f) 1f else -1f
        val horn = Path().apply {
            moveTo(bx, 0f); lineTo(bx + dir * h * 0.55f, 0f); quadraticBezierTo(bx + dir * h * 0.2f, h * 0.15f, bx, h * 0.62f); close()
        }
        drawPath(horn, Brush.linearGradient(listOf(Color(0xFF14030A), Color(0xFFFFD9BE)), Offset(bx, h * 0.6f), Offset(bx + dir * h * 0.5f, 0f)))
    }
}


// ------------------------------------------------------------------------------------ isi gelembung Raja Iblis

/** Latar dalam gelembung: obsidian bersisik, urat lava berdenyut, bara naik, cahaya api di dasar, kilau melintas. */
internal fun DrawScope.drawDemonBubbleInterior(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val pulse = 0.55f + 0.45f * abs(sin(t * TAU * 2f))
    drawRect(Brush.linearGradient(listOf(Color(0xFF0B0106), Color(0xFF3A0714), Color(0xFF8E0C1E)), Offset(0f, 0f), Offset(w, h)))
    // sisik
    val sc = 11f * dp
    var row = 0
    var y = 0f
    while (y < h + sc) {
        var x = if (row % 2 == 0) 0f else sc / 2f
        while (x < w + sc) {
            drawArc(Color.Black.copy(alpha = 0.32f), 0f, 180f, false, Offset(x - sc / 2f, y - sc / 2f), androidx.compose.ui.geometry.Size(sc, sc), style = Stroke(1f * dp))
            drawArc(Dragon.Glow.copy(alpha = 0.07f), 180f, 90f, false, Offset(x - sc / 2f, y - sc / 2f), androidx.compose.ui.geometry.Size(sc, sc), style = Stroke(0.7f * dp))
            x += sc
        }
        y += sc * 0.5f
        row++
    }
    // urat lava
    val veins = (w / (70f * dp)).toInt().coerceIn(2, 6)
    for (c in 0 until veins) {
        var x = w * (c + 0.5f) / veins + (rn(c, 1) - 0.5f) * 20f * dp
        var yy = 0f
        val path = Path().apply { moveTo(x, yy) }
        for (k in 1..4) {
            x += (rn(c * 5 + k, 2) - 0.5f) * 26f * dp
            yy += h / 4f
            path.lineTo(x, yy)
        }
        drawPath(path, Color(0xFFFF3B1F).copy(alpha = 0.22f * pulse), style = Stroke(4f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, Color(0xFFFFB347).copy(alpha = 0.75f * pulse), style = Stroke(1.1f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // cahaya api dari dasar
    val fl = 0.8f + 0.2f * sin(t * TAU * 6f)
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFF6A1F).copy(alpha = 0.30f * fl), Color(0xFFFFB347).copy(alpha = 0.45f * fl)), startY = h * 0.45f, endY = h))
    val nf = (w / (14f * dp)).toInt().coerceIn(4, 30)
    for (i in 0 until nf) {
        val x = w * (i + 0.5f) / nf
        val ht = h * 0.22f * (0.5f + 0.5f * abs(sin(t * TAU * 3f + i * 1.7f))) * (0.6f + 0.4f * rn(i, 3))
        val bw = w / nf * 0.45f
        val tongue = Path().apply {
            moveTo(x - bw, h)
            quadraticBezierTo(x - bw * 0.2f, h - ht * 0.6f, x + sin(t * TAU * 4f + i) * bw * 0.4f, h - ht)
            quadraticBezierTo(x + bw * 0.2f, h - ht * 0.6f, x + bw, h)
            close()
        }
        drawPath(tongue, Brush.verticalGradient(listOf(Color(0xFFFFE08A).copy(alpha = 0f), Color(0xFFFF7A2E).copy(alpha = 0.6f), Color(0xFFD4142B).copy(alpha = 0.85f)), startY = h - ht, endY = h))
    }
    // bara naik
    for (i in 0 until 8) {
        val life = (t * (0.9f + rn(i, 4)) * 2f + rn(i, 5)) % 1f
        drawCircle(Color(0xFFFFB347).copy(alpha = (1f - life) * 0.9f), (0.7f + 1.2f * rn(i, 6)) * dp, Offset(w * rn(i, 7) + sin(life * 6f + i) * 4f * dp, h * (1f - life)))
    }
    // kilau melintas
    val sx = ((t * 1.5f) % 1.5f - 0.25f) * w
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.20f), Color.Transparent), startX = sx - w * 0.14f, endX = sx + w * 0.14f))
}

/** Bingkai gelembung Raja Iblis: emas ke merah, dengan titik cahaya yang menyusuri tepinya dan jepitan emas di sudut. */
internal fun DrawScope.drawDemonBubbleBorder(t: Float, radius: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val pulse = 0.65f + 0.35f * abs(sin(t * TAU * 2f))
    drawRoundRect(
        Brush.linearGradient(listOf(Color(0xFFFFE9A0), Color(0xFFD4142B), Color(0xFFC9951A), Color(0xFFD4142B), Color(0xFFFFE9A0)), Offset(0f, 0f), Offset(w, h)),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(1.8f * dp)
    )
    drawRoundRect(Color(0xFFFF3B30).copy(alpha = 0.25f * pulse), cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(4f * dp))
    // titik cahaya menyusuri tepi atas-kanan-bawah-kiri (persegi kasar)
    val per = 2f * (w + h)
    for (k in 0 until 4) {
        var d = (((t * 2f - k * 0.01f) % 1f) + 1f) % 1f * per
        val o = when {
            d < w -> Offset(d, 1f * dp)
            d - w < h -> Offset(w - 1f * dp, d - w)
            d - w - h < w -> Offset(w - (d - w - h), h - 1f * dp)
            else -> Offset(1f * dp, h - (d - 2f * w - h))
        }
        drawCircle(Color.White.copy(alpha = 0.9f - k * 0.2f), (2.2f - 0.4f * k) * dp, o)
    }
    // jepitan emas di sudut
    for (cx in listOf(0f, w)) for (cy in listOf(0f, h)) {
        val sx = if (cx == 0f) 1f else -1f
        val sy = if (cy == 0f) 1f else -1f
        val clip = Path().apply {
            moveTo(cx, cy + sy * 10f * dp)
            lineTo(cx, cy)
            lineTo(cx + sx * 10f * dp, cy)
            lineTo(cx + sx * 5f * dp, cy + sy * 5f * dp)
            close()
        }
        drawPath(clip, Color(0xFFFFE9A0).copy(alpha = 0.9f))
    }
}


// ------------------------------------------------------------------------------------ lapisan detail Raja Iblis

private fun Path.mv(o: Offset) = moveTo(o.x, o.y)
private fun Path.ln(o: Offset) = lineTo(o.x, o.y)

/** Rune kecil yang bersinar (salib / segitiga / berlian / chevron) berpusat di [p]. */
private fun DrawScope.runeAt(p: Offset, s: Float, kind: Int, col: Color, sw: Float) {
    val path = Path()
    when (((kind % 4) + 4) % 4) {
        0 -> { path.mv(Offset(p.x - s, p.y)); path.ln(Offset(p.x + s, p.y)); path.mv(Offset(p.x, p.y - s * 0.8f)); path.ln(Offset(p.x, p.y + s * 0.8f)); path.mv(Offset(p.x - s * 0.55f, p.y - s * 0.55f)); path.ln(Offset(p.x + s * 0.55f, p.y + s * 0.55f)) }
        1 -> { path.mv(Offset(p.x, p.y - s)); path.ln(Offset(p.x + s * 0.9f, p.y + s * 0.7f)); path.ln(Offset(p.x - s * 0.9f, p.y + s * 0.7f)); path.close(); path.mv(Offset(p.x, p.y - s * 0.2f)); path.ln(Offset(p.x, p.y + s * 0.35f)) }
        2 -> { path.mv(Offset(p.x, p.y - s)); path.ln(Offset(p.x + s * 0.7f, p.y)); path.ln(Offset(p.x, p.y + s)); path.ln(Offset(p.x - s * 0.7f, p.y)); path.close(); path.mv(Offset(p.x - s * 0.3f, p.y)); path.ln(Offset(p.x + s * 0.3f, p.y)) }
        else -> { path.mv(Offset(p.x - s * 0.8f, p.y - s * 0.6f)); path.ln(Offset(p.x, p.y)); path.ln(Offset(p.x - s * 0.8f, p.y + s * 0.6f)); path.mv(Offset(p.x + s * 0.1f, p.y - s * 0.6f)); path.ln(Offset(p.x + s * 0.9f, p.y)); path.ln(Offset(p.x + s * 0.1f, p.y + s * 0.6f)) }
    }
    drawPath(path, col.copy(alpha = col.alpha * 0.35f), style = Stroke(sw * 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, col, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Titik di tepi persegi (searah jarum jam) untuk jarak [d] dari sudut kiri-atas, dengan inset. */
private fun rectEdge(d0: Float, w: Float, h: Float, inset: Float): Offset {
    val per = 2f * (w - 2f * inset + h - 2f * inset)
    var d = ((d0 % per) + per) % per
    val iw = w - 2f * inset; val ih = h - 2f * inset
    return when {
        d < iw -> Offset(inset + d, inset)
        d - iw < ih -> Offset(inset + iw, inset + d - iw)
        d - iw - ih < iw -> Offset(inset + iw - (d - iw - ih), inset + ih)
        else -> Offset(inset, inset + ih - (d - 2f * iw - ih))
    }
}

/** Detail tambahan isi gelembung: pita magma mengalir, asap hitam naik, rune berdenyut, bayangan tepi untuk kedalaman. */
internal fun DrawScope.drawDemonBubbleDetail(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val pulse = 0.55f + 0.45f * abs(sin(t * TAU * 2f))
    // pita magma yang mengalir pelan melintang
    for (k in 0 until 3) {
        val y0 = h * (0.26f + 0.24f * k)
        val amp = h * (0.05f + 0.015f * k)
        val path = Path()
        val steps = 14
        for (i in 0..steps) {
            val x = w * i / steps
            val y = y0 + sin(i * 0.9f + t * TAU * (1 + k % 2) + k * 2f) * amp
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Color(0xFFFF3B1F).copy(alpha = 0.10f * pulse), style = Stroke(7f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, Color(0xFFFF8A3D).copy(alpha = 0.30f), style = Stroke(1.1f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // asap hitam yang naik dan memudar
    for (i in 0 until 6) {
        val life = (t + i / 6f) % 1f
        val cx = w * (0.1f + 0.8f * rn(i, 9)) + sin(life * 5f + i) * 9f * dp
        val cy = h * (0.9f - life * 0.9f)
        val a = 0.20f * (1f - life) * sin(life * PI.toFloat())
        drawCircle(Color.Black.copy(alpha = a), (7f + 16f * life) * dp, Offset(cx, cy))
    }
    // rune yang berdenyut bergantian
    val count = (w / (46f * dp)).toInt().coerceIn(2, 7)
    for (i in 0 until count) {
        val x = w * (i + 0.5f) / count
        val y = h * (0.3f + 0.4f * rn(i, 11))
        val glow = abs(sin(t * TAU * 2f + i * 1.3f))
        runeAt(Offset(x, y), 3.4f * dp, i + (rn(i, 12) * 4f).toInt(), Color(0xFFFFB347).copy(alpha = 0.10f + 0.45f * glow), 0.9f * dp)
    }
    // bayangan tepi: isi terasa cekung
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)), center = Offset(w / 2f, h / 2f), radius = max(w, h) * 0.78f))
}

/** Detail plat nama: garis filigran emas, berlian hiasan, komet cahaya menyusuri tepi, rune di kedua ujung, asap. */
internal fun DrawScope.drawDemonPlateDetail(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val inset = 4.5f * dp
    val gold = Color(0xFFFFE9A0)
    // garis filigran
    drawRoundRect(
        gold.copy(alpha = 0.32f), Offset(inset, inset), androidx.compose.ui.geometry.Size(w - 2f * inset, h - 2f * inset),
        androidx.compose.ui.geometry.CornerRadius(3f * dp), style = Stroke(0.8f * dp)
    )
    // berlian hiasan di sepanjang garis atas & bawah
    val n = (w / (46f * dp)).toInt().coerceAtLeast(3)
    for (i in 0 until n) {
        val x = w * (i + 0.5f) / n
        for (yy in listOf(inset, h - inset)) {
            val s = 2.4f * dp
            val d = Path().apply { moveTo(x, yy - s); lineTo(x + s * 1.2f, yy); lineTo(x, yy + s); lineTo(x - s * 1.2f, yy); close() }
            drawPath(d, gold.copy(alpha = 0.75f))
            drawPath(d, Color(0xFFD4142B).copy(alpha = 0.55f), style = Stroke(0.6f * dp))
        }
    }
    // komet cahaya menyusuri tepi dalam
    val per = 2f * (w - 2f * inset + h - 2f * inset)
    for (k in 0 until 7) {
        val d = ((t * 1f - k * 0.006f) % 1f + 1f) % 1f * per
        val p = rectEdge(d, w, h, inset)
        drawCircle(Color(0xFFFFB347).copy(alpha = 0.18f * (1f - k / 7f)), (4.5f - 0.4f * k) * dp, p)
        drawCircle(Color.White.copy(alpha = 0.95f - k * 0.13f), (1.9f - 0.2f * k).coerceAtLeast(0.5f) * dp, p)
    }
    // rune di kedua ujung (area di luar tulisan nama)
    val rs = h * 0.17f
    for (i in 0 until 3) {
        val glow = abs(sin(t * TAU * 2f + i * 1.1f))
        val col = Color(0xFFFFB347).copy(alpha = 0.18f + 0.6f * glow)
        runeAt(Offset(w * (0.05f + 0.035f * i), h * 0.5f), rs, i, col, 0.9f * dp)
        runeAt(Offset(w * (0.95f - 0.035f * i), h * 0.5f), rs, i + 2, col, 0.9f * dp)
    }
    // asap tipis di bagian atas
    for (i in 0 until 4) {
        val life = (t + i / 4f) % 1f
        drawCircle(Color.Black.copy(alpha = 0.14f * (1f - life) * sin(life * PI.toFloat())), (h * (0.25f + 0.35f * life)), Offset(w * (0.18f + 0.64f * rn(i, 13)) + sin(life * 4f + i) * 8f * dp, h * (0.55f - 0.55f * life)))
    }
}

/** Permata rubi di tengah tiap sisi gelembung + pantulan cahaya yang berdenyut. Dipanggil setelah bingkai. */
internal fun DrawScope.drawDemonBubbleGems(t: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val glow = 0.55f + 0.45f * abs(sin(t * TAU * 2f))
    val spots = listOf(Offset(w * 0.5f, 1.2f * dp), Offset(w * 0.5f, h - 1.2f * dp), Offset(1.2f * dp, h * 0.5f), Offset(w - 1.2f * dp, h * 0.5f))
    spots.forEachIndexed { i, p ->
        val r = (if (i < 2) 3.2f else 2.6f) * dp
        drawCircle(Color(0xFFFF2D3F).copy(alpha = 0.30f * glow), r * 2.2f, p)
        drawCircle(Color(0xFF7A0412), r, p)
        drawCircle(Color(0xFFFF4D5E), r * 0.7f, p)
        drawCircle(Color.White.copy(alpha = 0.85f), r * 0.26f, Offset(p.x - r * 0.25f, p.y - r * 0.28f))
        drawCircle(Color(0xFFFFE9A0), r * 1.05f, p, style = Stroke(0.7f * dp))
    }
}

/** Detail bingkai foto: cincin tanda emas yang berputar, cincin rune berlawanan arah, dan gelombang kejut jantung naga. */
internal fun DrawScope.drawDemonFrameDetail(t: Float, c: Offset, sw: Float, rr: Float) {
    val gold = Color(0xFFFFE9A0)
    // gelombang kejut: mengembang dari pinggir foto lalu memudar (satu denyut per putaran)
    for (k in 0 until 2) {
        val life = (t * 2f + k * 0.5f) % 1f
        drawCircle(Color(0xFFFF4D3A).copy(alpha = 0.40f * (1f - life)), rr + sw * (0.2f + 2.4f * life), c, style = Stroke(sw * 0.16f * (1f - life * 0.6f)))
    }
    // tanda-tanda emas yang berputar pelan
    val ticks = 36
    rotate(t * 360f, c) {
        for (i in 0 until ticks) {
            val a = TAU * i / ticks
            val long = i % 3 == 0
            val r0 = rr - sw * 0.52f
            val r1 = r0 - sw * (if (long) 0.34f else 0.18f)
            drawLine(gold.copy(alpha = if (long) 0.85f else 0.45f), Offset(c.x + cos(a) * r0, c.y + sin(a) * r0), Offset(c.x + cos(a) * r1, c.y + sin(a) * r1), strokeWidth = sw * 0.06f, cap = StrokeCap.Round)
        }
    }
    // rune di cincin, berputar berlawanan arah dan berkedip bergantian
    val runes = 10
    for (i in 0 until runes) {
        val a = TAU * i / runes - t * TAU
        val glow = abs(sin(t * TAU * 2f + i * 0.9f))
        runeAt(Offset(c.x + cos(a) * rr, c.y + sin(a) * rr), sw * 0.2f, i, Color(0xFFFFD27A).copy(alpha = 0.25f + 0.65f * glow), sw * 0.05f)
    }
    // lapis api kedua: lidah kecil di sela lidah utama
    val n = 20
    for (i in 0 until n) {
        val a = TAU * (i + 0.5f) / n + t * TAU * 0.15f
        val ux = cos(a); val uy = sin(a)
        val tx = -uy; val ty = ux
        val hgt = sw * (0.7f + 0.8f * abs(sin(t * TAU * 4f + i * 2.3f)))
        val bx = c.x + ux * (rr + sw * 0.15f); val by = c.y + uy * (rr + sw * 0.15f)
        val half = sw * 0.2f
        val tipX = bx + ux * hgt + tx * sw * 0.2f * sin(t * TAU * 5f + i)
        val tipY = by + uy * hgt + ty * sw * 0.2f * sin(t * TAU * 5f + i)
        val path = Path().apply {
            moveTo(bx - tx * half, by - ty * half)
            quadraticBezierTo(bx + ux * hgt * 0.5f, by + uy * hgt * 0.5f, tipX, tipY)
            quadraticBezierTo(bx + ux * hgt * 0.5f + tx * half, by + uy * hgt * 0.5f + ty * half, bx + tx * half, by + ty * half)
            close()
        }
        drawPath(path, Brush.linearGradient(listOf(Color(0xFFFFE08A).copy(alpha = 0.9f), Color(0xFFFF7A2E).copy(alpha = 0.0f)), Offset(bx, by), Offset(tipX, tipY)), blendMode = BlendMode.Plus)
    }
}
