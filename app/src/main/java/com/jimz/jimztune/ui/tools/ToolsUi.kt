package com.jimz.jimztune.ui.tools

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.ui.theme.AppTheme
import com.jimz.jimztune.ui.theme.PackShape
import kotlinx.coroutines.delay

/** Tekan = mengecil lalu memantul balik, supaya setiap tombol terasa hidup. */
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    var down by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (down) 0.94f else 1f, spring(dampingRatio = 0.45f, stiffness = 700f), label = "press")
    this.graphicsLayer { scaleX = sc; scaleY = sc }.pointerInput(enabled) {
        detectTapGestures(
            onPress = { if (enabled) { down = true; tryAwaitRelease(); down = false } },
            onTap = { if (enabled) onClick() }
        )
    }
}

/** Muncul bergantian: naik sambil memudar masuk, dengan jeda sesuai [index]. */
@Composable
fun Stagger(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(index * 60L); shown = true }
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(420), label = "sa")
    val y by animateFloatAsState(if (shown) 0f else 34f, spring(0.72f, Spring.StiffnessLow), label = "sy")
    Box(modifier.graphicsLayer { alpha = a; translationY = y }) { content() }
}

/** Kepala lembar: ikon bergradasi dengan cincin cahaya berdenyut. */
@Composable
fun ToolHeader(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier) {
    val accent = AppTheme.colors.accent
    val t = rememberInfiniteTransition(label = "hd")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size((46 + 12 * pulse).dp).graphicsLayer { alpha = 0.35f - 0.25f * pulse }.clip(PackShape(18.dp)).background(accent))
            Box(
                Modifier.size(46.dp).clip(PackShape(16.dp)).background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.55f)))),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = Color.Black, modifier = Modifier.size(26.dp)) }
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
        }
    }
}

/** Angka yang berlari dari nilai sebelumnya ke nilai baru. */
@Composable
fun CountUp(value: Int, modifier: Modifier = Modifier, fontSize: Int = 22, color: Color = Color.White) {
    val v by animateFloatAsState(value.toFloat(), tween(700, easing = FastOutSlowInEasing), label = "cnt")
    Text("${v.toInt()}", modifier = modifier, fontSize = fontSize.sp, fontWeight = FontWeight.Black, color = color)
}

/**
 * Fader vertikal untuk Lab Suara. Nilai 0..1,5 (1 = asli, garis putus-putus). Isian beranimasi pegas dan
 * pita kecil bergoyang selama [live] supaya terasa seperti level meter.
 */
@Composable
fun Fader(label: String, icon: ImageVector, value: Float, color: Color, live: Boolean, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(value, spring(0.6f, 420f), label = "fv")
    val t = rememberInfiniteTransition(label = "fl")
    val wob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(520 + label.length * 37, easing = LinearEasing), RepeatMode.Reverse), label = "w")
    var h by remember { mutableStateOf(1f) }
    fun set(y: Float) {
        var v = 1.5f * (1f - (y / h).coerceIn(0f, 1f))
        if (kotlin.math.abs(v - 1f) < 0.05f) v = 1f
        onChange((v * 20).toInt() / 20f)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (value <= 0.01f) "OFF" else "${(value * 100).toInt()}%", fontWeight = FontWeight.Black, fontSize = 15.sp, color = if (value <= 0.01f) Color(0xFFFF6B6B) else color)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.width(62.dp).height(190.dp).clip(PackShape(22.dp)).background(Color.White.copy(alpha = 0.07f))
                .pointerInput(Unit) { detectTapGestures(onPress = { set(it.y) }) }
                .pointerInput(Unit) { detectVerticalDragGestures(onDragStart = { set(it.y) }, onVerticalDrag = { c, _ -> set(c.position.y) }) }
        ) {
            Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
                h = size.height
                val fillH = size.height * (shown / 1.5f)
                val top = size.height - fillH
                drawRoundRect(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.35f)), top, size.height), Offset(0f, top), Size(size.width, fillH), CornerRadius(28f))
                if (live && shown > 0.02f) {
                    val bars = 5
                    for (i in 0 until bars) {
                        val ph = ((wob + i * 0.23f) % 1f)
                        val bh = fillH * (0.25f + 0.7f * kotlin.math.abs(kotlin.math.sin((ph + i) * 3.1f)))
                        drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(size.width * (0.12f + i * 0.17f), size.height - bh), Size(size.width * 0.1f, bh), CornerRadius(6f))
                    }
                }
                val unity = size.height * (1f - 1f / 1.5f)
                drawLine(Color.White.copy(alpha = 0.75f), Offset(0f, unity), Offset(size.width, unity), 3f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                drawCircle(Color.White, 15f, Offset(size.width / 2, top.coerceIn(15f, size.height - 15f)))
            }
        }
        Spacer(Modifier.height(10.dp))
        Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f))
    }
}
