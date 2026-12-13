package com.jimz.jimztune.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Empat tema ilustrasi penuh: Blok Craft (dunia balok malam hari), Laut Dalam (sinar, gelembung, ikan), Senja
 * (pegunungan berlapis), dan Antariksa (planet bercincin, bintang, nebula). Latar digambar dengan Canvas, tanpa aset gambar.
 */
private fun rnd(seed: Int): Float { val x = sin(seed * 12.9898f) * 43758.547f; return x - Math.floor(x.toDouble()).toFloat() }

// ---------------------------------------------------------------------------------------------- latar halaman

internal fun Modifier.blockBackground(bg: Color, ac: Color): Modifier = this.background(bg).drawBehind {
    val w = size.width; val h = size.height; val px = 6.dp.toPx()
    // Langit malam bertingkat
    listOf(0xFF0B1730, 0xFF10213F, 0xFF16294D).forEachIndexed { i, c -> drawRect(Color(c).copy(alpha = 0.7f), Offset(0f, i * h * 0.12f), Size(w, h * 0.12f)) }
    // Bintang kotak
    repeat(40) { i ->
        val x = (rnd(i) * (w / px)).toInt() * px; val y = (rnd(i + 77) * (h * 0.5f / px)).toInt() * px
        drawRect(Color.White.copy(alpha = 0.25f + 0.5f * rnd(i + 5)), Offset(x, y), Size(px * 0.7f, px * 0.7f))
    }
    // Bulan balok
    val mx = w * 0.78f; val my = h * 0.08f
    drawRect(Color(0xFFF1F1D8).copy(alpha = 0.9f), Offset(mx, my), Size(px * 5, px * 5))
    drawRect(Color(0xFFD5D5B8).copy(alpha = 0.9f), Offset(mx + px * 3, my + px), Size(px, px * 2))
    // Bukit balok berlapis (tinggi per kolom bergelombang)
    fun hills(color: Color, baseFrac: Float, amp: Float, seed: Int) {
        var x = 0f; var i = 0
        while (x < w) {
            val top = h * baseFrac - ((sin(i * 0.35f + seed) * 0.5f + 0.5f) * amp / px).toInt() * px
            drawRect(color, Offset(x, top), Size(px * 2, h - top)); x += px * 2; i++
        }
    }
    hills(Color(0xFF1B4D2E).copy(alpha = 0.55f), 0.80f, h * 0.10f, 2)
    hills(Color(0xFF2E7D32).copy(alpha = 0.55f), 0.88f, h * 0.06f, 9)
    // Pohon balok
    for (k in 0 until 5) {
        val tx = ((rnd(k + 40) * (w / px)).toInt()) * px; val ty = h * 0.86f
        drawRect(Color(0xFF5D3A1A).copy(alpha = 0.8f), Offset(tx, ty - px * 3), Size(px, px * 3))
        drawRect(Color(0xFF3FA34D).copy(alpha = 0.75f), Offset(tx - px, ty - px * 5), Size(px * 3, px * 2))
        drawRect(Color(0xFF3FA34D).copy(alpha = 0.75f), Offset(tx, ty - px * 6), Size(px, px))
    }
    // Lantai rumput + tanah
    drawRect(Color(0xFF5FA83C).copy(alpha = 0.85f), Offset(0f, h - px * 2), Size(w, px))
    drawRect(Color(0xFF8B5A2B).copy(alpha = 0.85f), Offset(0f, h - px), Size(w, px))
}

internal fun Modifier.deepSeaBackground(ac: Color): Modifier =
    this.background(Brush.verticalGradient(listOf(Color(0xFF052B45), Color(0xFF03131F), Color(0xFF01070D)))).drawBehind {
        val w = size.width; val h = size.height
        // Sinar cahaya dari permukaan
        for (i in 0 until 5) {
            val x0 = w * (0.05f + i * 0.22f)
            drawPath(Path().apply { moveTo(x0, 0f); lineTo(x0 + w * 0.10f, 0f); lineTo(x0 + w * 0.34f, h * 0.7f); lineTo(x0 + w * 0.12f, h * 0.7f); close() }, Brush.verticalGradient(listOf(ac.copy(alpha = 0.12f), Color.Transparent), 0f, h * 0.7f))
        }
        // Gelembung
        repeat(26) { i ->
            val x = rnd(i + 3) * w; val y = rnd(i + 31) * h; val r = (2f + rnd(i + 9) * 7f).dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.10f), r, Offset(x, y), style = Stroke(1.2.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.18f), r * 0.2f, Offset(x - r * 0.3f, y - r * 0.3f))
        }
        // Ikan kecil (badan lonjong + ekor segitiga)
        repeat(7) { i ->
            val x = rnd(i + 60) * w; val y = h * (0.2f + rnd(i + 70) * 0.55f); val s = (7f + rnd(i) * 9f).dp.toPx()
            val c = if (i % 2 == 0) Color(0xFF34E8B0) else Color(0xFFFFB454)
            drawOval(c.copy(alpha = 0.28f), Offset(x, y - s * 0.4f), Size(s * 2f, s * 0.8f))
            drawPath(Path().apply { moveTo(x, y); lineTo(x - s * 0.8f, y - s * 0.5f); lineTo(x - s * 0.8f, y + s * 0.5f); close() }, c.copy(alpha = 0.28f))
        }
        // Rumput laut bergoyang di dasar
        for (i in 0 until 14) {
            val x = w * i / 13f; val hh = h * (0.06f + rnd(i + 4) * 0.08f)
            drawPath(Path().apply {
                moveTo(x, h); cubicTo(x - 14f, h - hh * 0.4f, x + 14f, h - hh * 0.7f, x, h - hh)
            }, Color(0xFF1FA67A).copy(alpha = 0.35f), style = Stroke(4.dp.toPx()))
        }
    }

internal fun Modifier.duskBackground(): Modifier =
    this.background(Brush.verticalGradient(listOf(Color(0xFF3A1C71), Color(0xFFB24592), Color(0xFFFF9A6B), Color(0xFF2A1450)), 0f, 1800f)).drawBehind {
        val w = size.width; val h = size.height
        drawCircle(Color(0xFFFFE9B8).copy(alpha = 0.85f), w * 0.13f, Offset(w * 0.7f, h * 0.30f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC38A).copy(alpha = 0.4f), Color.Transparent), Offset(w * 0.7f, h * 0.30f), w * 0.5f), w * 0.5f, Offset(w * 0.7f, h * 0.30f))
        fun ridge(color: Color, base: Float, amp: Float, freq: Float, ph: Float) {
            val p = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 8f) { lineTo(x, h * base - (sin(x / w * freq * 2f * PI.toFloat() + ph) * 0.5f + 0.5f) * amp - sin(x / w * freq * 5f + ph) * amp * 0.2f); x += 8f }
                lineTo(w, h); close()
            }
            drawPath(p, color)
        }
        ridge(Color(0xFF7B2D8E).copy(alpha = 0.75f), 0.58f, h * 0.10f, 1.6f, 0.4f)
        ridge(Color(0xFF52206E).copy(alpha = 0.85f), 0.70f, h * 0.12f, 1.2f, 2.1f)
        ridge(Color(0xFF2E1450).copy(alpha = 0.95f), 0.82f, h * 0.10f, 1.9f, 4.0f)
        ridge(Color(0xFF1A0B33), 0.93f, h * 0.06f, 2.4f, 1.0f)
    }

internal fun Modifier.spaceBackground(ac: Color, sf: Color): Modifier = this.background(Color(0xFF04040C)).drawBehind {
    val w = size.width; val h = size.height
    fun neb(c: Offset, r: Float, col: Color) = drawRect(Brush.radialGradient(listOf(col, Color.Transparent), c, r))
    neb(Offset(w * 0.2f, h * 0.15f), w * 0.9f, Color(0xFF5B2A86).copy(alpha = 0.40f))
    neb(Offset(w * 0.9f, h * 0.7f), w * 0.8f, Color(0xFF1B4DD1).copy(alpha = 0.30f))
    repeat(70) { i ->
        val x = rnd(i) * w; val y = rnd(i + 200) * h; val s = (0.6f + rnd(i + 9) * 1.6f).dp.toPx()
        drawCircle(Color.White.copy(alpha = 0.2f + 0.6f * rnd(i + 3)), s, Offset(x, y))
    }
    // Planet bercincin
    val pc = Offset(w * 0.82f, h * 0.17f); val pr = w * 0.12f
    drawCircle(Brush.linearGradient(listOf(Color(0xFFFFB454), Color(0xFFB4452A)), Offset(pc.x - pr, pc.y - pr), Offset(pc.x + pr, pc.y + pr)), pr, pc)
    drawOval(ac.copy(alpha = 0.55f), Offset(pc.x - pr * 1.9f, pc.y - pr * 0.35f), Size(pr * 3.8f, pr * 0.7f), style = Stroke(3.dp.toPx()))
    // Planet kecil + bulan
    drawCircle(Color(0xFF3D6BFF).copy(alpha = 0.6f), w * 0.045f, Offset(w * 0.12f, h * 0.78f))
    drawCircle(Color(0xFFDDE6FF).copy(alpha = 0.5f), w * 0.015f, Offset(w * 0.17f, h * 0.755f))
}

// ---------------------------------------------------------------------------------------------- kartu

internal fun Modifier.blockCard(shape: Shape, high: Color): Modifier = this
    .drawBehind { drawRect(Color.Black.copy(alpha = 0.45f), Offset(4.dp.toPx(), 4.dp.toPx()), size) }
    .background(high, shape)
    .drawBehind {
        val b = 3.dp.toPx()
        // Pita rumput di atas, bevel tanah di sisi
        drawRect(Color(0xFF5FA83C), Offset(0f, 0f), Size(size.width, 5.dp.toPx()))
        drawRect(Color(0xFF8BD16B), Offset(0f, 0f), Size(size.width, 2.dp.toPx()))
        drawRect(Color.White.copy(alpha = 0.12f), Offset(0f, 5.dp.toPx()), Size(b, size.height - 5.dp.toPx()))
        drawRect(Color.Black.copy(alpha = 0.35f), Offset(size.width - b, 5.dp.toPx()), Size(b, size.height - 5.dp.toPx()))
        drawRect(Color.Black.copy(alpha = 0.35f), Offset(0f, size.height - b), Size(size.width, b))
    }
    .border(2.dp, Color(0xFF1B1208), shape)

internal fun Modifier.seaCard(shape: Shape): Modifier = this
    .background(Brush.verticalGradient(listOf(Color(0xFF0F4C6B).copy(alpha = 0.55f), Color(0xFF062A3E).copy(alpha = 0.55f))), shape)
    .border(1.dp, Brush.verticalGradient(listOf(Color(0xFF7FE8FF).copy(alpha = 0.55f), Color(0xFF7FE8FF).copy(alpha = 0.08f))), shape)

internal fun Modifier.duskCard(shape: Shape): Modifier = this
    .background(Brush.linearGradient(listOf(Color(0xFF6A2A8C).copy(alpha = 0.55f), Color(0xFF2A1450).copy(alpha = 0.70f))), shape)
    .border(1.dp, Brush.linearGradient(listOf(Color(0xFFFFB38A).copy(alpha = 0.6f), Color(0xFFB24592).copy(alpha = 0.2f))), shape)

internal fun Modifier.spaceCard(shape: Shape): Modifier = this
    .background(Color(0xFF0C0F24).copy(alpha = 0.78f), shape)
    .border(1.dp, Brush.linearGradient(listOf(Color(0xFF8AA6FF).copy(alpha = 0.6f), Color(0xFFB57CFF).copy(alpha = 0.15f))), shape)
