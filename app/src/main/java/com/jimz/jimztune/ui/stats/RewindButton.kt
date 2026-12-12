package com.jimz.jimztune.ui.stats

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jimz.jimztune.data.stats.Rewind
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.theme.PackCircle
import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.glassLite

/** Lambang Aoto: huruf A dengan garis gelombang, dikelilingi cincin (seperti ikon aplikasi). Digambar dari path vektor, tajam di ukuran apa pun. */
@Composable
fun AotoGlyph(modifier: Modifier, ring: Boolean = true, ink: Color = Color.White, wave: Color = Color(0xFFF97316)) {
    Canvas(modifier) {
        val k = this.size.minDimension / 512f
        scale(k, Offset.Zero) {
            if (ring) {
                drawArc(ink, 0f, 270f, false, Offset(86f, 86f), Size(340f, 340f), style = Stroke(22f, cap = StrokeCap.Round))
                drawArc(ink.copy(alpha = 0.35f), 0f, 270f, false, Offset(120f, 120f), Size(272f, 272f), style = Stroke(4f, cap = StrokeCap.Round))
                val w1 = Path().apply { moveTo(430f, 214f); quadraticBezierTo(448f, 256f, 430f, 298f) }
                val w2 = Path().apply { moveTo(456f, 192f); quadraticBezierTo(488f, 256f, 456f, 320f) }
                drawPath(w1, wave.copy(alpha = 0.9f), style = Stroke(10f, cap = StrokeCap.Round))
                drawPath(w2, wave.copy(alpha = 0.5f), style = Stroke(10f, cap = StrokeCap.Round))
            }
            val a = Path().apply { moveTo(168f, 352f); lineTo(256f, 148f); lineTo(344f, 352f) }
            drawPath(a, ink, style = Stroke(26f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val wv = Path().apply {
                moveTo(195f, 292f); cubicTo(215f, 252f, 235f, 252f, 256f, 292f); cubicTo(277f, 332f, 297f, 332f, 317f, 292f)
            }
            drawPath(wv, wave, style = Stroke(14f, cap = StrokeCap.Round))
        }
    }
}

/**
 * Tombol Rewind di header Beranda (menggantikan banner besar). Muncul sejak Rewind terbuka (atau untuk owner);
 * titik oranye berdenyut selama belum dibuka. Posisinya dilaporkan ke [Rewind.buttonRect] supaya popup bisa menunjuknya.
 */
@Composable
fun RewindButton() {
    val owner = com.jimz.jimztune.AppGraph.account.isOwner
    if (!Rewind.unlocked && !owner) return
    var open by remember { mutableStateOf(false) }
    val t = rememberInfiniteTransition(label = "rwBtn")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    DisposableEffect(Unit) { onDispose { Rewind.buttonRect = null } }
    Box(
        Modifier
            .size(44.dp)
            .onGloballyPositioned { Rewind.buttonRect = it.boundsInWindow() }
            .glassLite(PackCircle)
            .clip(PackCircle)
            .clickable { Rewind.pointerOn = false; open = true },
        contentAlignment = Alignment.Center
    ) {
        AotoGlyph(Modifier.size(26.dp))
        if (Rewind.unlocked) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp).size((8 + 2 * pulse).dp).clip(PackCircle).background(Color(0xFFF97316)))
        }
    }
    if (open) RewindSheet(Rewind.year) { open = false }
}

/**
 * Sorotan yang menunjuk tombol Rewind: layar digelapkan dengan lubang bundar di tombol, cincin berdenyut, dan jari yang
 * menunjuk dari bawah. Ketuk di mana saja untuk menutup; ketuk "Buka" untuk langsung melihat Rewind.
 */
@Composable
fun RewindPointer(onOpen: () -> Unit, onClose: () -> Unit) {
    val r = Rewind.buttonRect ?: run { onClose(); return }
    val density = LocalDensity.current
    val t = rememberInfiniteTransition(label = "ptr")
    val ring by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Restart), label = "ring")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().clickable(onClick = onClose)) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                drawRect(Color.Black.copy(alpha = 0.78f))
                val c = r.center
                val rad = r.width * 0.78f
                drawCircle(Color.Black, rad, c, blendMode = BlendMode.Clear)
                drawCircle(Color(0xFFF97316).copy(alpha = 1f - ring), rad + ring * rad * 0.9f, c, style = Stroke(5f))
                drawCircle(Color.White.copy(alpha = 0.9f), rad, c, style = Stroke(3f))
            }
            val gap = with(density) { 14.dp.toPx() }
            val fingerPx = with(density) { 36.dp.toPx() }
            Text(
                "👆", fontSize = 34.sp,
                modifier = Modifier.offset { IntOffset((r.center.x - fingerPx / 2f).toInt(), (r.bottom + gap + bob * with(density) { 8.dp.toPx() }).toInt()) }
            )
            Column(
                Modifier
                    .offset { IntOffset(0, (r.bottom + gap + with(density) { 56.dp.toPx() }).toInt()) }
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .clip(PackShape(22.dp))
                    .background(Color(0xFF1B1B22))
                    .clickable { }
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Rewind kamu ada di sini", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ketuk tombol berlogo A di pojok atas Beranda kapan saja untuk membuka rangkuman musikmu setahun.",
                    fontSize = 13.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                PillTextButton("Buka sekarang", onOpen, Modifier.fillMaxWidth())
            }
        }
    }
}
