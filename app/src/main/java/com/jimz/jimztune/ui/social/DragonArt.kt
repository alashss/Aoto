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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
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
    val Mid = Color(0xFF1B1620)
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
    fun smoothPath(get: (Int) -> Offset): Path = Path().apply {
        val a = get(0); moveTo(a.x, a.y)
        for (i in 1 until n - 1) { val c = get(i); val m = mix(c, get(i + 1), 0.5f); quadraticBezierTo(c.x, c.y, m.x, m.y) }
        val e = get(n - 1); lineTo(e.x, e.y)
    }
    val lw = (u * 0.09f).coerceAtLeast(0.7f)

    // siluet halus (atas -> ujung -> bawah)
    val ring = List(n) { side(it, 1f) } + List(n) { side(n - 1 - it, -1f) }
    val outline = Path().apply {
        val a = ring[0]; moveTo(a.x, a.y)
        for (i in 1 until ring.size - 1) { val m = mix(ring[i], ring[i + 1], 0.5f); quadraticBezierTo(ring[i].x, ring[i].y, m.x, m.y) }
        close()
    }
    drawPath(outline, Dragon.Glow.copy(alpha = 0.16f), style = Stroke(u * 1.1f, join = StrokeJoin.Round))
    drawPath(outline, Dragon.Dark)
    // pewarnaan tiap ruas: punggung gelap -> sisi merah -> perut terang (arah gradien ikut belitan badan)
    for (i in 0 until n - 1) {
        val a1 = side(i, 1f); val a2 = side(i + 1, 1f); val b1 = side(i + 1, -1f); val b2 = side(i, -1f)
        val seg = Path().apply { moveTo(a1.x, a1.y); lineTo(a2.x, a2.y); lineTo(b1.x, b1.y); lineTo(b2.x, b2.y); close() }
        val br = Brush.linearGradient(listOf(Color(0xFF07070C), Color(0xFF17131B), Color(0xFF2C2128), Color(0xFF8E2A24)), side(i, 1f), side(i, -1f))
        drawPath(seg, br)
        drawPath(seg, br, style = Stroke(0.7f))
    }
    // sisik: busur melengkung ke arah ekor, dua lapis (gelap + kilap) supaya terasa berlapis
    for (i in 1 until n - 1) {
        val c = pts[i] - fwd[i] * (half[i] * 0.55f)
        val a = side(i, 0.92f); val b = side(i, -0.55f)
        val arc = Path().apply { moveTo(a.x, a.y); quadraticBezierTo(c.x, c.y, b.x, b.y) }
        drawPath(arc, Color(0xFF16020A).copy(alpha = 0.42f), style = Stroke(lw, cap = StrokeCap.Round))
        val c2 = c + fwd[i] * (lw * 1.4f)
        val arc2 = Path().apply { val a2 = side(i, 0.8f); moveTo(a2.x, a2.y); quadraticBezierTo(c2.x, c2.y, side(i, -0.45f).x, side(i, -0.45f).y) }
        drawPath(arc2, Color(0xFFFF9A5A).copy(alpha = 0.14f), style = Stroke(lw * 0.8f, cap = StrokeCap.Round))
    }
    // pelat perut
    for (i in 0 until n - 1) {
        drawLine(Color(0xFFFFD8A0).copy(alpha = 0.5f), side(i, -0.95f), side(i, -0.35f), lw * 0.9f, StrokeCap.Round)
    }
    // garis cahaya punggung + kilap tubuh
    val ridge = smoothPath { side(it, 0.8f) }
    drawPath(ridge, Dragon.Glow.copy(alpha = 0.22f), style = Stroke(u * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(ridge, Dragon.Glow.copy(alpha = 0.85f), style = Stroke(u * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(smoothPath { side(it, 0.32f) }, Color.White.copy(alpha = 0.08f), style = Stroke(u * 0.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(outline, Dragon.Dark.copy(alpha = 0.9f), style = Stroke(lw * 0.9f, join = StrokeJoin.Round))

    // sirip punggung melengkung ke belakang, tinggi-rendah bergantian
    for (i in 2 until n - 2) {
        val h = half[i]
        val tall = if (i % 2 == 0) 1f else 0.62f
        val sh = u * (0.45f + 0.85f * (h / (u * 1.25f)).coerceAtMost(1f)) * tall
        val base = pts[i] + up[i] * (h * 0.9f)
        val a = base + fwd[i] * (u * 0.34f)
        val b = base - fwd[i] * (u * 0.34f)
        val tip = base + up[i] * sh - fwd[i] * (u * 0.8f * tall)
        val ca = a + up[i] * (sh * 0.95f)
        val cb = b + up[i] * (sh * 0.3f) - fwd[i] * (u * 0.15f)
        val sp = Path().apply { moveTo(a.x, a.y); quadraticBezierTo(ca.x, ca.y, tip.x, tip.y); quadraticBezierTo(cb.x, cb.y, b.x, b.y); close() }
        drawPath(sp, Brush.linearGradient(listOf(Color(0xFFE0302A), Color(0xFF14070C)), tip, base))
        drawPath(sp, Dragon.Dark.copy(alpha = 0.55f), style = Stroke((u * 0.06f).coerceAtLeast(0.5f), join = StrokeJoin.Round))
    }
    // ujung ekor: bilah berurat
    val c0 = pts[n - 1]
    val tailDir = fwd[n - 1] * -1f
    val ux = up[n - 1]
    val blade = Path().apply {
        moveTo(c0.x, c0.y)
        val a1 = c0 + tailDir * (u * 0.5f) + ux * (u * 1.5f); val a2 = c0 + tailDir * (u * 1.9f) + ux * (u * 0.9f); val tip = c0 + tailDir * (u * 3.2f)
        cubicTo(a1.x, a1.y, a2.x, a2.y, tip.x, tip.y)
        val b1 = c0 + tailDir * (u * 1.9f) - ux * (u * 0.9f); val b2 = c0 + tailDir * (u * 0.5f) - ux * (u * 1.5f)
        cubicTo(b1.x, b1.y, b2.x, b2.y, c0.x, c0.y)
        close()
    }
    drawPath(blade, Brush.linearGradient(listOf(Dragon.Red, Color(0xFF7A1A18)), c0, c0 + tailDir * (u * 3.2f)))
    drawLine(Color(0xFF2A0610).copy(alpha = 0.7f), c0, c0 + tailDir * (u * 3.0f), lw * 0.8f, StrokeCap.Round)
    drawPath(blade, Dragon.Dark.copy(alpha = 0.7f), style = Stroke(lw * 0.8f, join = StrokeJoin.Round))
}

// ------------------------------------------------------------------------------------ kepala

private val HEAD_SKULL = floatArrayOf(0.0f, -1.7f, 0.1f, 2.0f, -1.55f, 0.85f, -0.9f, 1.25f, -0.1f, 1.28f, 2.0f, 0.3f, 1.3f, 0.55f, 1.5f, 0.95f, 1.2f, 2.0f, 1.4f, 0.88f, 1.9f, 0.74f, 2.45f, 0.66f, 2.0f, 2.7f, 0.66f, 2.8f, 0.86f, 3.0f, 0.72f, 2.0f, 3.2f, 0.62f, 3.4f, 0.5f, 3.4f, 0.22f, 2.0f, 3.36f, 0.05f, 3.25f, -0.08f, 3.05f, -0.12f, 2.0f, 2.4f, -0.1f, 1.8f, -0.18f, 1.2f, -0.17f, 2.0f, 0.6f, -0.17f, 0.1f, -0.25f, -0.3f, -0.3f, 2.0f, -0.9f, -0.1f, -1.5f, -0.1f, -1.7f, 0.1f, 4.0f)
private val HEAD_JAW = floatArrayOf(0.0f, -0.3f, -0.3f, 2.0f, 0.5f, -0.28f, 1.6f, -0.28f, 2.95f, -0.2f, 2.0f, 3.12f, -0.3f, 3.1f, -0.52f, 2.9f, -0.6f, 2.0f, 2.0f, -0.78f, 1.0f, -0.98f, -0.2f, -1.02f, 2.0f, -0.8f, -1.02f, -1.25f, -0.82f, -1.45f, -0.5f, 2.0f, -1.05f, -0.42f, -0.6f, -0.32f, -0.3f, -0.3f, 4.0f)
private val HEAD_HORN = floatArrayOf(0.0f, -0.1f, 1.1f, 2.0f, -0.9f, 2.0f, -2.2f, 2.0f, -3.6f, 1.5f, 2.0f, -4.4f, 1.25f, -4.8f, 1.5f, -5.0f, 2.1f, 2.0f, -4.5f, 1.0f, -3.6f, 0.85f, -2.4f, 1.0f, 2.0f, -1.6f, 1.05f, -1.0f, 0.95f, -0.9f, 0.75f, 4.0f)
private val HEAD_HORN2 = floatArrayOf(0.0f, -0.7f, 1.0f, 2.0f, -1.3f, 1.6f, -2.4f, 1.5f, -3.4f, 1.9f, 2.0f, -2.8f, 1.0f, -2.0f, 0.7f, -1.3f, 0.55f, 4.0f)
private val HEAD_EYE = floatArrayOf(0.0f, 0.15f, 0.47f, 2.0f, 0.42f, 0.74f, 0.88f, 0.74f, 1.12f, 0.55f, 2.0f, 0.85f, 0.4f, 0.45f, 0.36f, 0.15f, 0.47f, 4.0f)

/** Bentuk dari data kompak: 0=M(x,y) 1=L(x,y) 2=C(6) 3=Q(4) 4=Z. [f] memetakan koordinat lokal ke layar. */
internal fun pathOf(d: FloatArray, f: (Float, Float) -> Offset): Path {
    val p = Path()
    var i = 0
    while (i < d.size) {
        when (d[i].toInt()) {
            0 -> { val a = f(d[i + 1], d[i + 2]); p.moveTo(a.x, a.y); i += 3 }
            1 -> { val a = f(d[i + 1], d[i + 2]); p.lineTo(a.x, a.y); i += 3 }
            2 -> { val a = f(d[i + 1], d[i + 2]); val b = f(d[i + 3], d[i + 4]); val c = f(d[i + 5], d[i + 6]); p.cubicTo(a.x, a.y, b.x, b.y, c.x, c.y); i += 7 }
            3 -> { val a = f(d[i + 1], d[i + 2]); val b = f(d[i + 3], d[i + 4]); p.quadraticBezierTo(a.x, a.y, b.x, b.y); i += 5 }
            else -> { p.close(); i += 1 }
        }
    }
    return p
}

/**
 * Kepala naga tampak samping: tengkorak bersisik dengan tanduk melengkung, mata menyala bersorot marah, taring,
 * rahang yang membuka sesuai [mouth] (0..1), surai berkibar dan kumis. [eye] = keterbukaan mata (kedip).
 */
internal fun DrawScope.dragonHead(pos: Offset, fwd: Offset, u: Float, mouth: Float, t: Float, sgn: Float = 1f, eye: Float = 1f) {
    val up = dragonBack(fwd, sgn)
    fun F(x: Float, y: Float) = Offset(pos.x + fwd.x * x * u + up.x * y * u, pos.y + fwd.y * x * u + up.y * y * u)
    val th = -mouth * 0.5f
    val ct = cos(th)
    val st = sin(th)
    fun J(x: Float, y: Float): Offset { val dx = x + 0.3f; val dy = y + 0.3f; return F(-0.3f + dx * ct - dy * st, -0.3f + dx * st + dy * ct) }
    fun lw(k: Float) = (k * u / 10f).coerceAtLeast(0.6f)
    val big = u > 6f
    val ember = Color(0xFFFF7A3A)
    val bone = Color(0xFFFFD7B9)

    // surai: duri-duri panjang yang berkibar di belakang kepala
    for (i in 0 until 7) {
        val f = i / 6f
        val bx = -1.3f - 0.1f * i
        val by = 0.5f + 0.45f * f
        val w = sin(t * TAU * 2f - i * 0.7f) * 0.25f
        val tx = bx - 2.0f - 0.5f * f
        val ty = by + 0.5f + 0.9f * f + w
        val sp = Path().apply {
            val a = F(bx, by + 0.2f); moveTo(a.x, a.y)
            val c1 = F(bx - 1.0f, by + 0.55f + w * 0.4f); val e = F(tx, ty); quadraticBezierTo(c1.x, c1.y, e.x, e.y)
            val c2 = F(bx - 1.0f, by); val g = F(bx + 0.05f, by - 0.35f); quadraticBezierTo(c2.x, c2.y, g.x, g.y)
            close()
        }
        drawPath(sp, Brush.linearGradient(listOf(Color(0xFFD4142B), Color(0xFF14070C)), F(tx, ty), F(bx, by)))
    }
    // tanduk belakang (lebih gelap) dan tanduk utama
    drawPath(pathOf(HEAD_HORN2, ::F), Brush.linearGradient(listOf(Color(0xFFBE785A), Color(0xFF28080E)), F(-3.4f, 1.9f), F(-0.7f, 0.8f)))
    drawPath(pathOf(HEAD_HORN, ::F), Brush.linearGradient(listOf(bone, Color(0xFF460F14)), F(-5f, 2f), F(-0.2f, 0.9f)))
    if (big) for (k in 0 until 5) {
        val a = 0.18f + 0.17f * k
        drawLine(Color(0xFF280808).copy(alpha = 0.7f), F(-0.4f - a * 3.2f, 1.0f + a * 1.3f), F(-0.9f - a * 3.2f, 0.75f + a * 1.2f), lw(1.1f), StrokeCap.Round)
    }

    // mulut dalam menyala saat terbuka
    if (mouth > 0.12f) {
        val inner = Path().apply {
            val a = J(-0.3f, -0.3f); moveTo(a.x, a.y)
            val b = F(3.0f, -0.14f); lineTo(b.x, b.y)
            val c = J(2.95f, -0.2f); lineTo(c.x, c.y)
            close()
        }
        drawPath(inner, Brush.linearGradient(listOf(Color(0xFF2A0306), Color(0xFFFF9A3A)), F(-0.3f, -0.3f), F(3.0f, -0.2f)), alpha = (mouth * 1.4f).coerceAtMost(1f))
    }
    // rahang bawah
    val jaw = pathOf(HEAD_JAW, ::J)
    drawPath(jaw, Brush.linearGradient(listOf(Color(0xFF2A1F27), Color(0xFF0B0910)), J(1f, -0.3f), J(1f, -1.0f)))
    drawPath(jaw, ember.copy(alpha = 0.7f), style = Stroke(lw(0.9f), join = StrokeJoin.Round))
    for (fx in floatArrayOf(2.55f, 1.95f, 1.35f)) {
        val fang = Path().apply {
            val a = J(fx, -0.28f); moveTo(a.x, a.y); val b = J(fx + 0.12f, -0.28f); lineTo(b.x, b.y); val c = J(fx + 0.18f, 0.0f); lineTo(c.x, c.y); close()
        }
        drawPath(fang, Color(0xFFFFF0DC))
    }
    // tengkorak
    val skull = pathOf(HEAD_SKULL, ::F)
    drawPath(skull, Brush.linearGradient(listOf(Color(0xFF0B0910), Color(0xFF2B222B)), F(1f, 1.3f), F(1f, -0.2f)))
    // sisi bawah lebih terang (cahaya api dari mulut)
    val belly = Path().apply {
        val a = F(-1.7f, 0.1f); moveTo(a.x, a.y)
        val b1 = F(-1.5f, 0.4f); val b2 = F(-0.9f, 0.55f); val b3 = F(-0.2f, 0.5f); cubicTo(b1.x, b1.y, b2.x, b2.y, b3.x, b3.y)
        val c1 = F(0.8f, 0.35f); val c2 = F(2.0f, 0.25f); val c3 = F(3.2f, 0.1f); cubicTo(c1.x, c1.y, c2.x, c2.y, c3.x, c3.y)
        val d = F(3.05f, -0.12f); lineTo(d.x, d.y)
        val e1 = F(2.4f, -0.1f); val e2 = F(1.8f, -0.18f); val e3 = F(1.2f, -0.17f); cubicTo(e1.x, e1.y, e2.x, e2.y, e3.x, e3.y)
        val g1 = F(0.6f, -0.17f); val g2 = F(0.1f, -0.25f); val g3 = F(-0.3f, -0.3f); cubicTo(g1.x, g1.y, g2.x, g2.y, g3.x, g3.y)
        val h1 = F(-0.9f, -0.1f); val h2 = F(-1.5f, -0.1f); val h3 = F(-1.7f, 0.1f); cubicTo(h1.x, h1.y, h2.x, h2.y, h3.x, h3.y)
        close()
    }
    drawPath(belly, Brush.linearGradient(listOf(Color(0xFFFF7A3C), Color(0xFF96281E)), F(1f, 0.5f), F(1f, -0.3f)), alpha = 0.5f)
    if (big) {
        clipPath(skull) {
            for (r in 0 until 5) for (c in 0 until 9) {
                val x = -1.2f + c * 0.38f + (r % 2) * 0.19f
                val y = 0.9f - r * 0.17f
                if (y > 0.95f && x > 0.3f) continue
                val ch = Path().apply {
                    val a = F(x - 0.1f, y + 0.05f); moveTo(a.x, a.y); val b = F(x, y - 0.04f); lineTo(b.x, b.y); val d = F(x + 0.1f, y + 0.05f); lineTo(d.x, d.y)
                }
                drawPath(ch, Color(0xFF140206).copy(alpha = 0.45f), style = Stroke(lw(0.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
    // garis cahaya di punggung kepala
    val crest = Path().apply {
        val a = F(-1.7f, 0.1f); moveTo(a.x, a.y)
        val b1 = F(-1.55f, 0.85f); val b2 = F(-0.9f, 1.25f); val b3 = F(-0.1f, 1.28f); cubicTo(b1.x, b1.y, b2.x, b2.y, b3.x, b3.y)
        val c1 = F(0.3f, 1.3f); val c2 = F(0.55f, 1.5f); val c3 = F(0.95f, 1.2f); cubicTo(c1.x, c1.y, c2.x, c2.y, c3.x, c3.y)
        val d1 = F(1.4f, 0.88f); val d2 = F(1.9f, 0.74f); val d3 = F(2.45f, 0.66f); cubicTo(d1.x, d1.y, d2.x, d2.y, d3.x, d3.y)
        val e1 = F(2.7f, 0.66f); val e2 = F(2.8f, 0.86f); val e3 = F(3.0f, 0.72f); cubicTo(e1.x, e1.y, e2.x, e2.y, e3.x, e3.y)
        val g1 = F(3.2f, 0.62f); val g2 = F(3.4f, 0.5f); val g3 = F(3.4f, 0.22f); cubicTo(g1.x, g1.y, g2.x, g2.y, g3.x, g3.y)
    }
    drawPath(crest, Color(0xFFFF3B2A).copy(alpha = 0.95f), style = Stroke(lw(1.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(skull, Color(0xFF1E0308).copy(alpha = 0.85f), style = Stroke(lw(0.8f), join = StrokeJoin.Round))
    // taring atas
    for (fx in floatArrayOf(2.8f, 2.25f, 1.7f)) {
        val fang = Path().apply {
            val a = F(fx, -0.12f); moveTo(a.x, a.y); val b = F(fx + 0.14f, -0.12f); lineTo(b.x, b.y); val c = F(fx + 0.07f, -0.42f); lineTo(c.x, c.y); close()
        }
        drawPath(fang, Color(0xFFFFF0DC))
    }
    // lubang hidung + uap panas
    drawLine(Color(0xFF0F0004), F(3.0f, 0.28f), F(3.2f, 0.3f), lw(1.2f), StrokeCap.Round)
    if (big) for (k in 0 until 3) {
        val life = (t * 0.9f + k * 0.33f) % 1f
        val c = F(3.25f + life * 0.9f, 0.34f + life * 0.7f)
        drawCircle(Color(0xFFFFA05A).copy(alpha = 0.35f * (1f - life)), u * (0.08f + 0.16f * life), c)
    }
    // alis marah
    val brow = Path().apply {
        val a = F(0.0f, 0.78f); moveTo(a.x, a.y)
        val b1 = F(0.4f, 0.95f); val b2 = F(0.9f, 0.85f); val b3 = F(1.25f, 0.52f); cubicTo(b1.x, b1.y, b2.x, b2.y, b3.x, b3.y)
        val c1 = F(0.9f, 0.62f); val c2 = F(0.45f, 0.66f); val c3 = F(0.0f, 0.62f); cubicTo(c1.x, c1.y, c2.x, c2.y, c3.x, c3.y)
        close()
    }
    drawPath(brow, Color(0xFF190208))
    // mata
    val eo = eye.coerceIn(0.12f, 1f)
    fun E(x: Float, y: Float) = F(x, 0.55f + (y - 0.55f) * eo)
    val ec = F(0.65f, 0.55f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFF2A2A).copy(alpha = 0.85f * eo), Color.Transparent), ec, u * 0.95f), u * 0.95f, ec, blendMode = BlendMode.Plus)
    val eyeP = pathOf(HEAD_EYE, ::E)
    drawPath(eyeP, Brush.linearGradient(listOf(Color(0xFFFF8A7A), Color(0xFFE0141E)), E(0.15f, 0.7f), E(1.1f, 0.4f)))
    if (eo > 0.4f) drawLine(Color(0xFF0F0000), F(0.66f, 0.73f), F(0.66f, 0.38f), lw(0.8f), StrokeCap.Round)
    // kumis
    if (big) {
        val wh = Path().apply {
            val a = F(2.9f, 0.05f); moveTo(a.x, a.y)
            for (k in 1..24) { val s = k / 24f; val o = F(2.9f - s * 5.5f, 0.0f - 0.4f * s + sin(s * 6f + t * TAU * 2f) * 0.3f * s); lineTo(o.x, o.y) }
        }
        drawPath(wh, ember.copy(alpha = 0.85f), style = Stroke(lw(1.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // duri pipi
    for (i in 0 until 3) {
        val a = -0.5f - 0.35f * i
        val b = -0.55f + 0.12f * i
        val sp = Path().apply {
            val p0 = F(a, b + 0.1f); moveTo(p0.x, p0.y); val p1 = F(a - 0.9f - 0.2f * i, b - 0.5f - 0.1f * i); lineTo(p1.x, p1.y); val p2 = F(a - 0.35f, b - 0.2f); lineTo(p2.x, p2.y); close()
        }
        drawPath(sp, Brush.linearGradient(listOf(bone, Color(0xFF96322A)), F(a, b), F(a - 1f, b - 0.6f)))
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
    drawPath(membrane, Brush.linearGradient(listOf(Color(0xFF08080E).copy(alpha = shade), Color(0xFF6E1020).copy(alpha = shade)), root, tips[1]))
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
    // tiga lapis: selubung merah berasap, tubuh oranye, inti putih-kuning. Gumpalan lembut + lidah api memanjang.
    for (layer in 0 until 3) {
        val count = 30 - layer * 7
        for (j in 0 until count) {
            val life = (t * (2.0f + 0.25f * layer) + rn(j, 1 + layer)) % 1f
            val d = len * life.pow(0.8f) * (1f - 0.1f * layer)
            val swirl = sin(life * 7f + j * 1.7f + t * 5f) * 0.045f * len * life
            val lateral = (rn(j, 4 + layer) - 0.5f) * 2f * spread * life * len * (1f - 0.22f * layer) + swirl
            val c = Offset(origin.x + dir.x * d + side.x * lateral, origin.y + dir.y * d + side.y * lateral - 0.1f * len * life * life)
            val r = len * (0.03f + 0.17f * life) * intensity * (1f - 0.24f * layer)
            val col = when (layer) {
                0 -> if (life > 0.75f) Color(0xFF3A1414) else Color(0xFFE0300F)
                1 -> Color(0xFFFF8A1F)
                else -> if (life < 0.55f) Color(0xFFFFF0B0) else Color(0xFFFFC040)
            }
            val a = ((1f - life).pow(1.2f) * (if (layer == 0) 0.5f else if (layer == 1) 0.66f else 0.9f) * intensity).coerceIn(0f, 1f)
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = a), col.copy(alpha = 0f)), c, r), r, c, blendMode = BlendMode.Plus)
            if (layer == 1 && life < 0.8f) drawLine(col.copy(alpha = a * 0.55f), c, Offset(c.x - dir.x * r * 2.4f, c.y - dir.y * r * 2.4f), r * 0.9f, StrokeCap.Round, blendMode = BlendMode.Plus)
        }
    }
    // percikan terang yang terbang lebih jauh
    for (j in 0 until 12) {
        val life = (t * 2.6f + rn(j, 9)) % 1f
        val d = len * (0.2f + 1.0f * life)
        val c = Offset(origin.x + dir.x * d + side.x * (rn(j, 10) - 0.5f) * spread * len * 1.6f * life, origin.y + dir.y * d + side.y * (rn(j, 10) - 0.5f) * spread * len * 1.6f * life + 0.12f * len * life * life)
        drawCircle(Color(0xFFFFD27A).copy(alpha = (1f - life) * intensity), (len * 0.012f).coerceAtLeast(1f), c, blendMode = BlendMode.Plus)
    }
}

// ------------------------------------------------------------------------------------ naga raksasa (intro profil)

/**
 * Adegan film ±14 detik. 1) naga terbang melintasi layar sambil menyembur api dan keluar layar; 2) gelap, bumi bergemuruh, bara
 * berhamburan ke arah penonton; 3) wajah naga muncul dari kejauhan, membesar sampai memenuhi layar, mengaum; 4) menyembur api ke layar;
 * 5) kaca layar retak lalu pecah berhamburan; 6) naga surut jadi asap.
 */
internal fun DrawScope.drawDragonHero(p: Float) {
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val env = smooth(p / 0.05f) * smooth((0.96f - p) / 0.08f)
    // suasana: tepi layar memerah
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF8A0A1A).copy(alpha = 0.34f * env)), Offset(w / 2f, h / 2f), max(w, h) * 0.75f))
    drawRect(Color.Black.copy(alpha = 0.45f * env * (1f - smooth((p - 0.86f) / 0.1f))))
    dragonFlyPass(p)
    dragonApproach(p)
}

/** Babak 1: naga penuh melintas lalu keluar layar. */
private fun DrawScope.dragonFlyPass(p: Float) {
    val q = (p - 0.06f) / 0.3f
    if (q < -0.02f || q > 1.3f) return
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val uH = 12.5f * dp
    val env = smooth(p / 0.05f)
    val start = Offset(-0.4f * w, 0.78f * h)
    val c1 = Offset(0.12f * w, -0.02f * h)
    val mid = Offset(0.52f * w, 0.26f * h)
    val c2 = Offset(0.92f * w, 0.52f * h)
    val end = Offset(1.4f * w, 0.08f * h)
    val speed = 2900f * dp
    fun bez(a: Offset, b: Offset, c: Offset, s: Float): Offset {
        val k = 1f - s
        return Offset(k * k * a.x + 2f * k * s * b.x + s * s * c.x, k * k * a.y + 2f * k * s * b.y + s * s * c.y)
    }
    fun pos(u: Float): Offset = when {
        u < 0f -> start + nrm(c1 - start) * (u * speed)
        u < 0.5f -> bez(start, c1, mid, u / 0.5f)
        u <= 1f -> bez(mid, c2, end, (u - 0.5f) / 0.5f)
        else -> end + nrm(end - c2) * ((u - 1f) * speed)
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
    val breath = max(win(0.18f, 0.46f), win(0.56f, 0.8f))
    dragonHead(pts[0], fwd, uH, 0.12f + 0.88f * breath, p * 11f)
    if (breath > 0.03f) {
        val mouth = pts[0] + fwd * (uH * 2.5f) + dragonBack(fwd, 1f) * (uH * -0.5f)
        val dir = nrm(fwd + dragonBack(fwd, 1f) * -0.12f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB347).copy(alpha = 0.5f * breath), Color.Transparent), mouth, uH * 5f), uH * 5f, mouth, blendMode = BlendMode.Plus)
        dragonFire(mouth, dir, uH * 19f, 0.2f, breath, p * 11f)
    }
}

/** Babak 2-6: wajah naga datang dari jauh menghadap layar, mengaum, menyembur api, kaca retak dan pecah. */
private fun DrawScope.dragonApproach(p: Float) {
    if (p < 0.34f) return
    val w = size.width
    val h = size.height
    val dp = 1.dp.toPx()
    val R = hypot(w, h)
    val c = Offset(w * 0.5f, h * 0.4f)
    val tt = p * 11f
    // babak 2: gemuruh, bara berhamburan ke arah penonton
    val rumble = smooth((p - 0.34f) / 0.12f) * (1f - smooth((p - 0.78f) / 0.1f))
    for (i in 0 until 60) {
        val life = (p * 5f + rn(i, 1)) % 1f
        val ang = rn(i, 2) * TAU
        val d = life * life * R * 0.7f
        val o = Offset(c.x + cos(ang) * d, c.y + sin(ang) * d)
        val o2 = Offset(c.x + cos(ang) * d * 0.9f, c.y + sin(ang) * d * 0.9f)
        drawLine(Color(0xFFFF9A4A).copy(alpha = life * 0.8f * rumble), o2, o, (1f + 2.5f * life) * dp, StrokeCap.Round, blendMode = BlendMode.Plus)
    }
    // wajah naga: kecil di kejauhan -> memenuhi layar
    val grow = smooth((p - 0.42f) / 0.22f)
    val push = smooth((p - 0.64f) / 0.14f)
    val u = (w * 0.012f + w * 0.2f * grow.pow(3f)) * (1f + 0.22f * push)
    val faceA = smooth((p - 0.42f) / 0.05f) * (1f - smooth((p - 0.8f) / 0.1f))
    val mouth = 0.18f + 0.82f * smooth((p - 0.58f) / 0.07f)
    val fc = Offset(c.x, c.y + h * 0.02f * push)
    // cahaya merah di belakang wajah
    drawCircle(Brush.radialGradient(listOf(Color(0xFFD0102A).copy(alpha = 0.55f * faceA), Color.Transparent), fc, u * 6f), u * 6f, fc, blendMode = BlendMode.Plus)
    dragonFace(fc, u, mouth, tt, faceA)
    // asap hidung
    if (faceA > 0.3f) for (k in 0 until 8) {
        val life = (p * 6f + k * 0.13f) % 1f
        for (sgn in floatArrayOf(-1f, 1f)) {
            val o = Offset(fc.x + sgn * u * (0.33f + 0.3f * life), fc.y + u * (0.7f + 1.3f * life))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFAA64).copy(alpha = 0.25f * (1f - life) * faceA), Color.Transparent), o, u * (0.1f + 0.3f * life)), u * (0.1f + 0.3f * life), o)
        }
    }
    // babak 4: bola api membesar dari mulut ke arah layar
    val mouthP = Offset(fc.x, fc.y + u * 1.55f)
    val fb = smooth((p - 0.69f) / 0.07f) * (1f - smooth((p - 0.82f) / 0.07f))
    if (fb > 0.01f) {
        val core = R * 0.9f * fb
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6C8).copy(alpha = 0.95f * fb), Color(0xFFFFA52E).copy(alpha = 0.7f * fb), Color(0xFFD4142B).copy(alpha = 0.3f * fb), Color.Transparent), mouthP, core + 1f), core + 1f, mouthP, blendMode = BlendMode.Plus)
        for (j in 0 until 70) {
            val life = (p * 7f + rn(j, 3)) % 1f
            val ang = rn(j, 4) * TAU
            val d = R * 0.9f * life * fb
            val o = Offset(mouthP.x + cos(ang) * d, mouthP.y + sin(ang) * d * 0.8f)
            val rad = (u * 0.5f + R * 0.12f * life) * fb
            val col = if (life < 0.35f) Color(0xFFFFE9A0) else if (life < 0.7f) Color(0xFFFF9A2E) else Color(0xFFE0200F)
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = (1f - life) * 0.6f * fb), col.copy(alpha = 0f)), o, rad), rad, o, blendMode = BlendMode.Plus)
        }
    }
    // kilat saat api menghantam kaca
    val hit = (1f - abs(p - 0.755f) / 0.012f).coerceAtLeast(0f)
    if (hit > 0f) drawRect(Color.White.copy(alpha = 0.85f * hit))
    // babak 5: kaca retak lalu pecah
    glassCrack(mouthP, p, R)
}

/** Retakan menjalar dari titik hantam (0.72-0.76), lalu pecah menjadi serpihan yang jatuh (0.76-0.92). */
private fun DrawScope.glassCrack(o: Offset, p: Float, R: Float) {
    if (p < 0.72f || p > 0.95f) return
    val dp = 1.dp.toPx()
    val crackT = smooth((p - 0.72f) / 0.04f)
    val s = ((p - 0.756f) / 0.16f).coerceIn(0f, 1f)
    val fade = 1f - smooth((p - 0.88f) / 0.07f)
    val glass = Color(0xFFBFE8FF)
    if (p < 0.756f) {
        // retakan: garis radial bercabang + cincin retak
        for (j in 0 until 18) {
            val ang = TAU * (j + 0.4f * (rn(j, 1) - 0.5f)) / 18f
            val len = R * (0.35f + 0.65f * rn(j, 2)) * crackT
            var prev = o
            val n = 7
            for (k in 1..n) {
                val f = k / n.toFloat()
                val jag = (rn(j * 11 + k, 3) - 0.5f) * 0.12f
                val pt = Offset(o.x + cos(ang + jag) * len * f, o.y + sin(ang + jag) * len * f)
                drawLine(Color(0xFFFFB066).copy(alpha = 0.5f * (1f - f * 0.5f)), prev, pt, 4f * dp, StrokeCap.Round, blendMode = BlendMode.Plus)
                drawLine(Color.White.copy(alpha = 0.9f * (1f - f * 0.6f)), prev, pt, 1.3f * dp, StrokeCap.Round)
                prev = pt
            }
        }
        for (k in 1..3) drawCircle(Color.White.copy(alpha = 0.55f * crackT), R * 0.13f * k * crackT, o, style = Stroke(1.2f * dp))
        return
    }
    // pecah: sel-sel melingkar yang berhamburan keluar dan jatuh
    val rings = floatArrayOf(0f, 0.12f, 0.3f, 0.6f, 1.1f)
    val n = 16
    for (ri in 0 until 4) for (ai in 0 until n) {
        val a0 = TAU * (ai + 0.4f * (rn(ai, 1) - 0.5f)) / n
        val a1 = TAU * (ai + 1 + 0.4f * (rn((ai + 1) % n, 1) - 0.5f)) / n
        val r0 = R * rings[ri]
        val r1 = R * rings[ri + 1]
        val cell = ri * 31 + ai
        val am = (a0 + a1) / 2f
        val cen = Offset(o.x + cos(am) * (r0 + r1) / 2f, o.y + sin(am) * (r0 + r1) / 2f)
        val ts = (s * 1.4f - ri * 0.04f).coerceIn(0f, 1f)
        val gx = cos(am) * ts * R * 0.1f * (1f + ri)
        val gy = ts * ts * R * (0.45f + 0.5f * rn(cell, 2)) + sin(am) * ts * R * 0.06f * (1f + ri)
        val rot = (rn(cell, 3) - 0.5f) * ts * 2.2f
        val cr = cos(rot)
        val sr = sin(rot)
        fun tf(x: Float, y: Float): Offset {
            val dx = x - cen.x
            val dy = y - cen.y
            return Offset(cen.x + dx * cr - dy * sr + gx, cen.y + dx * sr + dy * cr + gy)
        }
        val path = Path().apply {
            val p0 = tf(o.x + cos(a0) * r0, o.y + sin(a0) * r0); moveTo(p0.x, p0.y)
            val p1 = tf(o.x + cos(a1) * r0, o.y + sin(a1) * r0); lineTo(p1.x, p1.y)
            val p2 = tf(o.x + cos(a1) * r1, o.y + sin(a1) * r1); lineTo(p2.x, p2.y)
            val p3 = tf(o.x + cos(a0) * r1, o.y + sin(a0) * r1); lineTo(p3.x, p3.y)
            close()
        }
        val al = fade * (1f - 0.6f * ts)
        drawPath(path, Brush.linearGradient(listOf(glass.copy(alpha = 0.28f * al), Color.White.copy(alpha = 0.06f * al)), tf(cen.x - 30f, cen.y - 30f), tf(cen.x + 30f, cen.y + 30f)))
        drawPath(path, Color(0xFFFFB066).copy(alpha = 0.5f * (1f - ts) * fade), style = Stroke(4f * dp), blendMode = BlendMode.Plus)
        drawPath(path, Color.White.copy(alpha = 0.7f * al), style = Stroke(1.2f * dp, join = StrokeJoin.Round))
    }
    // percikan kaca halus
    for (i in 0 until 50) {
        val ang = rn(i, 5) * TAU
        val d = s * R * (0.1f + 0.7f * rn(i, 6))
        val q = Offset(o.x + cos(ang) * d, o.y + sin(ang) * d + s * s * R * 0.3f)
        drawCircle(Color.White.copy(alpha = (1f - s) * 0.8f * fade), (1f + 2f * rn(i, 7)) * dp, q)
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
    val mouth = Offset(cx + u * 3.1f, cy + u * 0.35f)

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
    if (u > 0.5f) {
        // kepala naga tampak samping (desain yang sama dengan di profil), menyemburkan api ke kanan
        val hu = u * 1.25f
        dragonFull(Offset(cx - 0.85f * hu, cy - 0.5f * hu), hu, 0.2f + 0.8f * burn, tt)
    }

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
        for (j in 0 until 70) {
            val life = (tt * 1.4f + rn(j, 1)) % 1f
            val ang = (rn(j, 2) - 0.5f) * 1.9f
            val dist = reach * (0.15f + 0.85f * life) * burn
            val c = Offset(mouth.x + cos(ang) * dist, mouth.y + sin(ang) * dist - life * r * 0.45f)
            val rad = r * (0.1f + 0.34f * life) * (0.5f + 0.5f * burn)
            val col = when {
                life < 0.3f -> Color(0xFFFFE9A0)
                life < 0.6f -> Color(0xFFFF9A2E)
                life < 0.85f -> Color(0xFFE0200F)
                else -> Color(0xFF3A1010)
            }
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = (1f - life) * 0.55f * burn), col.copy(alpha = 0f)), c, rad), rad, c, blendMode = BlendMode.Plus)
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

private val FACE_HORN = floatArrayOf(0.0f, 0.45f, 1.1f, 2.0f, 0.9f, 2.1f, 1.9f, 2.2f, 2.7f, 3.1f, 2.0f, 2.3f, 1.9f, 1.6f, 1.3f, 1.1f, 0.75f, 4.0f)
private val FACE_HORN2 = floatArrayOf(0.0f, 1.0f, 0.9f, 2.0f, 1.7f, 1.5f, 2.7f, 1.5f, 3.3f, 2.0f, 2.0f, 2.7f, 1.2f, 2.1f, 0.9f, 1.5f, 0.5f, 4.0f)
private val FACE_FRILL = floatArrayOf(0.0f, 1.3f, 0.4f, 2.0f, 2.2f, 0.8f, 3.1f, 0.6f, 3.7f, -0.5f, 2.0f, 3.0f, -0.4f, 2.3f, -0.55f, 1.5f, -0.8f, 4.0f)
private val FACE_SKULL = floatArrayOf(0.0f, 0.0f, 1.45f, 2.0f, 0.6f, 1.45f, 1.15f, 1.25f, 1.4f, 0.75f, 2.0f, 1.65f, 0.25f, 1.6f, -0.3f, 1.3f, -0.8f, 2.0f, 1.1f, -1.0f, 0.9f, -1.2f, 0.62f, -1.25f, 1.0f, 0.0f, -1.25f, 4.0f)
private val FACE_SNOUT = floatArrayOf(0.0f, 0.0f, 0.7f, 2.0f, 0.3f, 0.6f, 0.52f, 0.3f, 0.58f, -0.1f, 2.0f, 0.66f, -0.55f, 0.62f, -0.95f, 0.6f, -1.2f, 1.0f, 0.0f, -1.2f, 4.0f)
private val FACE_NOSE = floatArrayOf(0.0f, 0.18f, -0.55f, 2.0f, 0.4f, -0.5f, 0.55f, -0.7f, 0.5f, -0.9f, 2.0f, 0.4f, -0.85f, 0.25f, -0.8f, 0.18f, -0.75f, 4.0f)
private val FACE_JAW = floatArrayOf(0.0f, 1.3f, -0.8f, 2.0f, 1.3f, -1.5f, 0.95f, -2.05f, 0.0f, -2.3f, 1.0f, 0.0f, -1.45f, 2.0f, 0.3f, -1.45f, 0.5f, -1.35f, 0.62f, -1.25f, 1.0f, 1.0f, -1.0f, 4.0f)
private val FACE_EYE = floatArrayOf(0.0f, 0.3f, 0.35f, 2.0f, 0.55f, 0.55f, 1.0f, 0.8f, 1.3f, 0.72f, 2.0f, 1.08f, 0.4f, 0.7f, 0.22f, 0.3f, 0.35f, 4.0f)
private val FACE_BROW = floatArrayOf(0.0f, 0.2f, 0.7f, 2.0f, 0.7f, 1.05f, 1.15f, 1.1f, 1.45f, 0.9f, 2.0f, 1.1f, 0.8f, 0.7f, 0.6f, 0.2f, 0.42f, 4.0f)
private val FACE_CHEEK = floatArrayOf(0.0f, 1.4f, -0.1f, 1.0f, 2.4f, -0.55f, 1.0f, 1.5f, -0.55f, 4.0f)
private val FACE_CHEEK2 = floatArrayOf(0.0f, 1.35f, -0.55f, 1.0f, 2.2f, -1.1f, 1.0f, 1.3f, -1.0f, 4.0f)

/**
 * Wajah naga tampak DEPAN (menghadap penonton): tanduk melengkung, jumbai pipi bertulang, alis marah, mata menyala, permata dahi,
 * moncong dengan taring, rahang bawah yang membuka lebar sesuai [mouth] (0..1), kumis berkibar. [a] = keburaman keseluruhan.
 */
internal fun DrawScope.dragonFace(c: Offset, u: Float, mouth: Float, t: Float, a: Float = 1f) {
    if (a <= 0.01f || u < 1f) return
    fun cc(col: Color) = col.copy(alpha = col.alpha * a)
    fun mk(s: Float): (Float, Float) -> Offset = { x, y -> Offset(c.x + s * x * u, c.y - y * u) }
    fun L(x: Float, y: Float) = Offset(c.x + x * u, c.y - y * u)
    fun lw(k: Float) = (k * u / 12f).coerceAtLeast(0.7f)
    val ember = Color(0xFFFF8250)
    val bone = Color(0xFFFFD7B9)
    val pulse = 0.85f + 0.15f * sin(t * TAU * 2f)
    val blink = if (sin(t * TAU * 0.35f) > 0.985f) 0.15f else 1f
    val cav = 0.9f * mouth

    for (s in floatArrayOf(1f, -1f)) {
        val f = mk(s)
        drawPath(pathOf(FACE_FRILL, f), Brush.linearGradient(listOf(cc(Color(0xFFFF6432)), cc(Color(0xFF3C0612))), f(3.7f, -0.5f), f(1.3f, 0.4f)))
        for (k in 0 until 5) drawLine(cc(Color(0xFF280408).copy(alpha = 0.7f)), f(1.4f, 0.2f - 0.15f * k), f(3.5f - 0.12f * k + 0.1f * sin(t * TAU + k), -0.3f - 0.1f * k), lw(1.3f), StrokeCap.Round)
        drawPath(pathOf(FACE_HORN2, f), Brush.linearGradient(listOf(cc(Color(0xFFBE785A)), cc(Color(0xFF28080E))), f(3.3f, 2f), f(1f, 0.9f)))
        drawPath(pathOf(FACE_HORN, f), Brush.linearGradient(listOf(cc(bone), cc(Color(0xFF460E14))), f(2.7f, 3.1f), f(0.5f, 1f)))
        for (k in 0 until 4) { val q = 0.25f + 0.17f * k; drawLine(cc(Color(0xFF280808).copy(alpha = 0.6f)), f(0.55f + q * 2f, 1.2f + q * 1.9f), f(1.0f + q * 2f, 1.0f + q * 1.9f), lw(1.4f), StrokeCap.Round) }
    }
    // rongga mulut (menyala saat terbuka)
    val cavity = Path().apply {
        val p0 = L(-0.62f, -1.2f); moveTo(p0.x, p0.y)
        val b1 = L(-0.62f, -1.2f - cav * 1.2f); val b2 = L(0.62f, -1.2f - cav * 1.2f); val b3 = L(0.62f, -1.2f); cubicTo(b1.x, b1.y, b2.x, b2.y, b3.x, b3.y)
        close()
    }
    drawPath(cavity, Brush.linearGradient(listOf(cc(Color(0xFFFFAA32)), cc(Color(0xFF46050A))), L(0f, -1.2f), L(0f, -1.2f - cav * 1.2f)))
    for (s in floatArrayOf(1f, -1f)) {
        val f = mk(s)
        drawPath(pathOf(FACE_CHEEK2, f), Brush.linearGradient(listOf(cc(bone), cc(Color(0xFF96322A))), f(2.2f, -1.1f), f(1.3f, -0.6f)))
        drawPath(pathOf(FACE_CHEEK, f), Brush.linearGradient(listOf(cc(bone), cc(Color(0xFF96322A))), f(2.4f, -0.55f), f(1.4f, -0.1f)))
    }
    // rahang bawah turun saat mulut terbuka
    val dy = -cav * 0.9f
    for (s in floatArrayOf(1f, -1f)) {
        val f = mk(s)
        val jw: (Float, Float) -> Offset = { x, y -> f(x, y + dy * ((-0.8f - y) / 0.45f).coerceIn(0f, 1f)) }
        val jaw = pathOf(FACE_JAW, jw)
        drawPath(jaw, Brush.linearGradient(listOf(cc(Color(0xFF2A2029)), cc(Color(0xFF0A0810))), jw(0f, -0.8f), jw(0f, -2.3f)))
        drawPath(jaw, cc(ember.copy(alpha = 0.7f)), style = Stroke(lw(1.4f), join = StrokeJoin.Round))
    }
    // tengkorak
    for (s in floatArrayOf(1f, -1f)) {
        val f = mk(s)
        drawPath(pathOf(FACE_SKULL, f), Brush.linearGradient(listOf(cc(Color(0xFF2E252E)), cc(Color(0xFF090710))), f(0f, 1.45f), f(0f, -1.25f)))
    }
    for (s in floatArrayOf(1f, -1f)) {
        val f = mk(s)
        val rim = Path().apply {
            val a0 = f(0f, 1.45f); moveTo(a0.x, a0.y)
            val b1 = f(0.6f, 1.45f); val b2 = f(1.15f, 1.25f); val b3 = f(1.4f, 0.75f); cubicTo(b1.x, b1.y, b2.x, b2.y, b3.x, b3.y)
            val c1 = f(1.65f, 0.25f); val c2 = f(1.6f, -0.3f); val c3 = f(1.3f, -0.8f); cubicTo(c1.x, c1.y, c2.x, c2.y, c3.x, c3.y)
            val d1 = f(1.1f, -1.0f); val d2 = f(0.9f, -1.2f); val d3 = f(0.62f, -1.25f); cubicTo(d1.x, d1.y, d2.x, d2.y, d3.x, d3.y)
        }
        drawPath(rim, cc(ember.copy(alpha = 0.9f)), style = Stroke(lw(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    for (r in 0 until 8) for (q in -5..5) {
        val x = q * 0.27f + (r % 2) * 0.13f
        val y = 1.3f - r * 0.14f
        if (abs(x) > 1.3f || abs(x) < 0.04f) continue
        val ch = Path().apply { val p0 = L(x - 0.07f, y + 0.04f); moveTo(p0.x, p0.y); val p1 = L(x, y - 0.03f); lineTo(p1.x, p1.y); val p2 = L(x + 0.07f, y + 0.04f); lineTo(p2.x, p2.y) }
        drawPath(ch, cc(Color(0xFF140206).copy(alpha = 0.4f)), style = Stroke(lw(0.9f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // moncong, lubang hidung (membara), kumis
    for (s in floatArrayOf(1f, -1f)) {
        val f = mk(s)
        drawPath(pathOf(FACE_SNOUT, f), Brush.linearGradient(listOf(cc(Color(0xFF3A2F38)), cc(Color(0xFF12101A))), f(0f, 0.7f), f(0f, -1.2f)))
        drawPath(pathOf(FACE_SNOUT, f), cc(Color(0xFF1E0308).copy(alpha = 0.8f)), style = Stroke(lw(1.2f), join = StrokeJoin.Round))
        drawPath(pathOf(FACE_NOSE, f), cc(Color(0xFF1E040A)))
        val nc = f(0.33f, -0.7f)
        drawCircle(Brush.radialGradient(listOf(cc(Color(0xFFFF7828).copy(alpha = 0.7f * pulse)), Color.Transparent), nc, u * 0.3f), u * 0.3f, nc, blendMode = BlendMode.Plus)
        val wh = Path().apply {
            val p0 = f(0.55f, -0.9f); moveTo(p0.x, p0.y)
            for (i in 1 until 24) { val o = f(0.55f + i * 0.12f, -0.9f - 0.15f * i + sin(i * 0.7f + t * TAU * 2f) * 0.15f); lineTo(o.x, o.y) }
        }
        drawPath(wh, cc(ember.copy(alpha = 0.85f)), style = Stroke(lw(1.3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // alis, mata menyala, duri alis
    for (s in floatArrayOf(1f, -1f)) {
        val f = mk(s)
        val ec = f(0.85f, 0.55f)
        drawCircle(Brush.radialGradient(listOf(cc(Color(0xFFFF2A2A).copy(alpha = 0.95f * pulse)), Color.Transparent), ec, u * 0.85f), u * 0.85f, ec, blendMode = BlendMode.Plus)
        drawPath(pathOf(FACE_BROW, f), cc(Color(0xFF190208)))
        val eo = blink
        val eyeP = pathOf(FACE_EYE) { x, y -> f(x, 0.55f + (y - 0.55f) * eo) }
        drawPath(eyeP, Brush.linearGradient(listOf(cc(Color(0xFFFF8A7A)), cc(Color(0xFFE0141E))), f(0.3f, 0.7f), f(1.3f, 0.4f)))
        if (eo > 0.5f) drawLine(cc(Color(0xFF0F0000)), f(0.88f, 0.7f), f(0.84f, 0.34f), lw(1.5f), StrokeCap.Round)
        val sp = Path().apply { val p0 = f(1.15f, 0.95f); moveTo(p0.x, p0.y); val p1 = f(1.6f, 1.45f); lineTo(p1.x, p1.y); val p2 = f(1.45f, 0.85f); lineTo(p2.x, p2.y); close() }
        drawPath(sp, Brush.linearGradient(listOf(cc(bone), cc(Color(0xFF781E1C))), f(1.6f, 1.45f), f(1.2f, 0.9f)))
    }
    // jambul + permata dahi
    val crest = Path().apply { val p0 = L(0f, 1.6f); moveTo(p0.x, p0.y); val p1 = L(0.12f, 1.05f); lineTo(p1.x, p1.y); val p2 = L(0f, 0.5f); lineTo(p2.x, p2.y); val p3 = L(-0.12f, 1.05f); lineTo(p3.x, p3.y); close() }
    drawPath(crest, Brush.linearGradient(listOf(cc(Color(0xFFFF6E3C)), cc(Color(0xFF781419))), L(0f, 1.6f), L(0f, 0.5f)))
    val gc = L(0f, 1.0f)
    drawCircle(Brush.radialGradient(listOf(cc(Color(0xFFFF3C5A).copy(alpha = 0.9f * pulse)), Color.Transparent), gc, u * 0.5f), u * 0.5f, gc, blendMode = BlendMode.Plus)
    val gem = Path().apply { val p0 = L(0f, 1.12f); moveTo(p0.x, p0.y); val p1 = L(0.09f, 0.98f); lineTo(p1.x, p1.y); val p2 = L(0f, 0.82f); lineTo(p2.x, p2.y); val p3 = L(-0.09f, 0.98f); lineTo(p3.x, p3.y); close() }
    drawPath(gem, Brush.linearGradient(listOf(cc(Color(0xFFFF8096)), cc(Color(0xFFC80A32))), L(0f, 1.12f), L(0f, 0.82f)))
    // lidah dan taring
    if (mouth > 0.1f) {
        val tg = Path().apply {
            val p0 = L(-0.3f, -1.2f + dy * 0.9f); moveTo(p0.x, p0.y)
            val b1 = L(-0.2f, -1.5f + dy * 0.9f); val b2 = L(0.2f, -1.5f + dy * 0.9f); val b3 = L(0.3f, -1.2f + dy * 0.9f); cubicTo(b1.x, b1.y, b2.x, b2.y, b3.x, b3.y)
            val c1 = L(0.15f, -1.35f + dy); val c2 = L(-0.15f, -1.35f + dy); val c3 = L(-0.3f, -1.2f + dy * 0.9f); cubicTo(c1.x, c1.y, c2.x, c2.y, c3.x, c3.y)
            close()
        }
        drawPath(tg, Brush.linearGradient(listOf(cc(Color(0xFFDC283C)), cc(Color(0xFF780A1E))), L(0f, -1.2f), L(0f, -1.7f + dy)))
    }
    for (fx in floatArrayOf(-0.5f, -0.32f, -0.15f, 0.15f, 0.32f, 0.5f)) {
        val fang = Path().apply { val p0 = L(fx - 0.07f, -1.18f); moveTo(p0.x, p0.y); val p1 = L(fx + 0.07f, -1.18f); lineTo(p1.x, p1.y); val p2 = L(fx, -1.58f); lineTo(p2.x, p2.y); close() }
        drawPath(fang, cc(Color(0xFFFFF0DC)))
    }
    if (mouth > 0.1f) for (fx in floatArrayOf(-0.45f, -0.25f, 0.25f, 0.45f)) {
        val fang = Path().apply { val y0 = -1.2f + dy * 0.9f; val p0 = L(fx - 0.06f, y0 - 0.02f); moveTo(p0.x, p0.y); val p1 = L(fx + 0.06f, y0 - 0.02f); lineTo(p1.x, p1.y); val p2 = L(fx, y0 + 0.3f); lineTo(p2.x, p2.y); close() }
        drawPath(fang, cc(Color(0xFFFFF0DC)))
    }
}

// ------------------------------------------------------------------------------------ naga utuh (leher, badan, sayap, ekor)

/**
 * Naga utuh menghadap kanan: kepala di [head], leher & badan menjuntai berkelok ke kiri-bawah menyempit jadi ekor,
 * sepasang sayap mengepak dari pundak. Dipakai supaya kepala tidak pernah tampil sendirian.
 */
internal fun DrawScope.dragonFull(head: Offset, u: Float, mouth: Float, t: Float) {
    val n = 26
    val pts = List(n) { i ->
        val k = i / (n - 1f)
        val sx = sin(k * 5.2f - t * TAU * 0.5f) * u * 0.9f * k
        Offset(head.x - u * (0.5f + 5.2f * k) + sx * 0.4f, head.y + u * (0.6f + 7.5f * k * k) + sx)
    }
    val half = List(n) { i ->
        val k = i / (n - 1f)
        u * (0.95f * (1f - k).coerceAtLeast(0f).pow(0.8f) + 0.08f) * (if (k < 0.12f) 0.8f + k * 1.6f else 1f)
    }
    val sh = 6
    val f = nrm(pts[sh - 1] - pts[sh + 1])
    val up = dragonBack(f, 1f)
    val trail = f * -1f
    val phase = t * TAU * 1.5f
    dragonWing(pts[sh - 1] + up * (half[sh] * 0.6f), nrm(up * 0.8f + trail * 0.5f), trail, u * 5.6f, phase + 0.9f, 0.55f)
    dragonBody(pts, half, u)
    dragonWing(pts[sh] + up * (half[sh] * 0.7f), up, trail, u * 7.2f, phase, 1f)
    val fwd = nrm(nrm(pts[0] - pts[2]) * 0.4f + Offset(1f, 0f))
    dragonHead(pts[0] + Offset(u * 0.2f, -u * 0.1f), fwd, u, mouth, t)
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
