package com.jimz.jimztune.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Gaya kartu tambahan (Material You, Terminal, Hand-drawn, Y2K Chrome, Bauhaus, Pixel Art, Aurora, Vaporwave, Manga). */

private fun DrawScope.pathOf(shape: Shape): Path =
    when (val o = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Rectangle -> Path().apply { addRect(o.rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(o.roundRect) }
        is Outline.Generic -> o.path
    }

internal fun Modifier.materialYouCard(shape: Shape, accent: Color, surface: Color): Modifier =
    this.background(lerp(surface, accent, 0.20f), shape)

internal fun Modifier.terminalCard(shape: Shape): Modifier {
    val green = Color(0xFF39FF14)
    return this
        .background(Color(0xFF020A04), shape)
        .border(1.dp, green.copy(alpha = 0.75f), shape)
        .drawBehind {
            clipPath(pathOf(shape)) {
                val step = 3.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawRect(green.copy(alpha = 0.05f), Offset(0f, y), Size(size.width, 1.dp.toPx()))
                    y += step
                }
            }
        }
}

internal fun Modifier.handDrawnCard(shape: Shape, high: Color): Modifier = this
    .drawBehind {
        translate(4.dp.toPx(), 4.dp.toPx()) { drawPath(pathOf(shape), Color.Black.copy(alpha = 0.6f)) }
    }
    .background(lerp(high, Color.White, 0.06f), shape)
    .border(2.dp, Color.White.copy(alpha = 0.85f), shape)
    .drawBehind {
        // goresan kedua yang sedikit meleset memberi kesan digambar tangan
        translate(1.5.dp.toPx(), (-1).dp.toPx()) {
            drawPath(pathOf(shape), Color.White.copy(alpha = 0.35f), style = Stroke(width = 1.dp.toPx()))
        }
    }

internal fun Modifier.chromeCard(shape: Shape): Modifier = this
    .background(
        Brush.verticalGradient(
            listOf(
                Color(0xFFF2F6FF).copy(alpha = 0.50f),
                Color(0xFF9AA7C0).copy(alpha = 0.20f),
                Color(0xFFFFFFFF).copy(alpha = 0.32f),
                Color(0xFF6B7794).copy(alpha = 0.22f)
            )
        ),
        shape
    )
    .border(
        1.5.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), Color(0xFF8C97B0).copy(alpha = 0.4f), Color.White.copy(alpha = 0.7f))),
        shape
    )
    .drawBehind {
        clipPath(pathOf(shape)) {
            drawRect(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), endY = size.height * 0.5f),
                size = Size(size.width, size.height * 0.5f)
            )
        }
    }

internal fun Modifier.bauhausCard(shape: Shape, high: Color): Modifier = this
    .background(high, shape)
    .border(2.5.dp, Color.White, shape)
    .drawBehind {
        val u = 8.dp.toPx()
        val gap = 5.dp.toPx()
        val right = size.width - 12.dp.toPx()
        val top = 10.dp.toPx()
        // lingkaran merah, kotak kuning, segitiga biru di pojok kanan atas
        drawCircle(Color(0xFFE63946), u / 2f, Offset(right - u / 2f, top + u / 2f))
        drawRect(Color(0xFFF4C430), Offset(right - u * 2 - gap, top), Size(u, u))
        val tri = Path().apply {
            moveTo(right - u * 3 - gap * 2 + u / 2f, top)
            lineTo(right - u * 3 - gap * 2 + u, top + u)
            lineTo(right - u * 3 - gap * 2, top + u)
            close()
        }
        drawPath(tri, Color(0xFF1D4ED8))
    }

internal fun Modifier.pixelCard(shape: Shape, accent: Color, high: Color): Modifier = this
    .drawBehind {
        translate(4.dp.toPx(), 4.dp.toPx()) { drawPath(pathOf(shape), lerp(accent, Color.Black, 0.65f)) }
    }
    .background(high, shape)
    .border(3.dp, accent, shape)
    .drawBehind {
        clipPath(pathOf(shape)) {
            val cell = 4.dp.toPx()
            var y = 0f
            var row = 0
            while (y < size.height) {
                var x = if (row % 2 == 0) 0f else cell
                while (x < size.width) {
                    drawRect(Color.White.copy(alpha = 0.045f), Offset(x, y), Size(cell, cell))
                    x += cell * 2
                }
                y += cell
                row++
            }
        }
    }

internal fun Modifier.auroraCard(shape: Shape): Modifier = this
    .background(
        Brush.linearGradient(
            listOf(
                Color(0xFF00C9A7).copy(alpha = 0.30f),
                Color(0xFF845EC2).copy(alpha = 0.30f),
                Color(0xFF2C73D2).copy(alpha = 0.24f)
            )
        ),
        shape
    )
    .border(1.dp, Color.White.copy(alpha = 0.16f), shape)

internal fun Modifier.vaporCard(shape: Shape): Modifier {
    val pink = Color(0xFFFF71CE)
    val cyan = Color(0xFF01CDFE)
    return this
        .background(
            Brush.linearGradient(listOf(pink.copy(alpha = 0.30f), cyan.copy(alpha = 0.20f), Color(0xFFB967FF).copy(alpha = 0.30f))),
            shape
        )
        .border(1.5.dp, Brush.linearGradient(listOf(pink, cyan)), shape)
        .drawBehind {
            clipPath(pathOf(shape)) {
                val step = 9.dp.toPx()
                var y = size.height * 0.45f
                while (y < size.height) {
                    drawRect(pink.copy(alpha = 0.14f), Offset(0f, y), Size(size.width, 1.dp.toPx()))
                    y += step
                }
                var x = 0f
                while (x < size.width) {
                    drawRect(cyan.copy(alpha = 0.10f), Offset(x, size.height * 0.45f), Size(1.dp.toPx(), size.height * 0.55f))
                    x += step * 1.6f
                }
            }
        }
}

internal fun Modifier.mangaCard(shape: Shape): Modifier = this
    .drawBehind {
        translate(3.dp.toPx(), 3.dp.toPx()) { drawPath(pathOf(shape), Color.White.copy(alpha = 0.9f)) }
    }
    .background(Color(0xFF0B0B0B), shape)
    .border(2.5.dp, Color.White, shape)
    .drawBehind {
        // screentone: titik-titik yang membesar ke pojok kanan atas
        clipPath(pathOf(shape)) {
            val step = 6.dp.toPx()
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    val t = ((x / size.width) + (1f - y / size.height)) / 2f
                    val r = (t - 0.35f).coerceAtLeast(0f) * 4.5.dp.toPx()
                    if (r > 0.3f) drawCircle(Color.White.copy(alpha = 0.22f), r, Offset(x, y))
                    x += step
                }
                y += step
            }
        }
    }
