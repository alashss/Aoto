package com.jimz.jimztune.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/** Lambang Aoto (sama dengan ikon Android): huruf A putih + gelombang oranye + cincin, di kotak gelap membulat. Acuan koordinat 512. */
@Composable
internal fun AotoLogo(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val k = this.size.width / 512f
        val orange = Color(0xFFF97316)
        drawRoundRect(Color(0xFF0A1330), topLeft = Offset.Zero, size = Size(512f * k, 512f * k), cornerRadius = CornerRadius(112f * k, 112f * k))
        val round = { w: Float -> Stroke(width = w * k, cap = StrokeCap.Round, join = StrokeJoin.Round) }
        drawArc(Color.White, 0f, 270f, false, Offset(86f * k, 86f * k), Size(340f * k, 340f * k), style = round(22f))
        drawArc(Color.White.copy(alpha = 0.35f), 0f, 270f, false, Offset(120f * k, 120f * k), Size(272f * k, 272f * k), style = round(4f))
        val arc1 = Path().apply { moveTo(430f * k, 214f * k); quadraticBezierTo(448f * k, 256f * k, 430f * k, 298f * k) }
        drawPath(arc1, orange.copy(alpha = 0.9f), style = round(10f))
        val arc2 = Path().apply { moveTo(456f * k, 192f * k); quadraticBezierTo(488f * k, 256f * k, 456f * k, 320f * k) }
        drawPath(arc2, orange.copy(alpha = 0.5f), style = round(10f))
        val a = Path().apply { moveTo(168f * k, 352f * k); lineTo(256f * k, 148f * k); lineTo(344f * k, 352f * k) }
        drawPath(a, Color.White, style = round(26f))
        val wave = Path().apply {
            moveTo(195f * k, 292f * k)
            cubicTo(215f * k, 252f * k, 235f * k, 252f * k, 256f * k, 292f * k)
            cubicTo(277f * k, 332f * k, 297f * k, 332f * k, 317f * k, 292f * k)
        }
        drawPath(wave, orange, style = round(14f))
    }
}
