package com.jimz.jimztune.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Sudut bertangga ala piksel: tiap sudut dipotong dua anak tangga, seperti sprite 8-bit. Tidak ada lengkung halus.
 * [stepDp] = tinggi satu anak tangga.
 */
class PixelShape(private val stepDp: Dp) : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val st = minOf(with(density) { stepDp.toPx() }, minOf(w, h) / 6f).coerceAtLeast(0f)
        if (st < 1f) return Outline.Rectangle(Rect(0f, 0f, w, h))
        val a = st
        val b = st * 2
        val p = Path().apply {
            moveTo(b, 0f); lineTo(w - b, 0f); lineTo(w - b, a); lineTo(w - a, a); lineTo(w - a, b); lineTo(w, b)
            lineTo(w, h - b); lineTo(w - a, h - b); lineTo(w - a, h - a); lineTo(w - b, h - a); lineTo(w - b, h); lineTo(b, h)
            lineTo(b, h - a); lineTo(a, h - a); lineTo(a, h - b); lineTo(0f, h - b)
            lineTo(0f, b); lineTo(a, b); lineTo(a, a); lineTo(b, a)
            close()
        }
        return Outline.Generic(p)
    }
}

/** Bentuk komponen untuk gaya aktif (null = pakai bentuk bulat biasa). [r] = radius dasar. */
internal fun packShapeFor(style: UiStyle, r: Dp): Shape? = when (style) {
    UiStyle.PIXEL, UiStyle.BLOCK -> PixelShape((r.value / 6f).coerceIn(2f, 4f).dp)
    UiStyle.MANGA -> CutCornerShape(topStart = (r.value * 0.55f).dp, topEnd = 0.dp, bottomEnd = (r.value * 0.55f).dp, bottomStart = 0.dp)
    else -> null
}

/** Bentuk untuk komponen Material (harus CornerBasedShape). */
internal fun materialShapeFor(style: UiStyle, r: Dp): androidx.compose.foundation.shape.CornerBasedShape? = when (style) {
    UiStyle.PIXEL, UiStyle.BLOCK -> CutCornerShape(4.dp)
    UiStyle.MANGA -> CutCornerShape(topStart = (r.value * 0.55f).dp, topEnd = 0.dp, bottomEnd = (r.value * 0.55f).dp, bottomStart = 0.dp)
    else -> null
}

/** Bentuk kartu mengikuti pilihan kebulatan user, atau bentuk khas gaya Pixel/Manga. */
fun ThemeShape(base: Dp): Shape = packShapeFor(AppTheme.uiStyle, base) ?: RoundedCornerShape(AppTheme.round(base))
