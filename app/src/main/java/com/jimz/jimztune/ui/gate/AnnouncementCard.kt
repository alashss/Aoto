package com.jimz.jimztune.ui.gate

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jimz.jimztune.data.remote.AnnouncementDesign
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.theme.PackShape

/** Kartu pengumuman bergaya (dipakai pop-up pengguna dan pratinjau di panel owner). */
@Composable
fun AnnouncementCard(
    title: String,
    message: String,
    design: AnnouncementDesign,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val c1 = Color(design.c1)
    val c2 = Color(design.c2)
    val shape = PackShape(28.dp)
    val t = rememberInfiniteTransition(label = "annc")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val glow by t.animateFloat(0.4f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
    val rain by t.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "rain")
    val bg: Modifier = when (design.style) {
        1 -> Modifier.background(Color(0xFF16161D)).border(1.dp, Color.White.copy(alpha = 0.18f), shape)
        2 -> Modifier.background(Color(0xFF0A0A10)).border(BorderStroke(2.dp, c1.copy(alpha = glow)), shape)
        else -> Modifier.background(Brush.linearGradient(listOf(c1, c2)))
    }
    val accentText = if (design.style == 2) c1 else Color.White
    val poster = design.style == 3
    Box(modifier.fillMaxWidth().clip(shape).then(bg)) {
        if (design.style == 1) Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(c1.copy(alpha = 0.35f), Color.Transparent), radius = 700f)))
        if (design.style == 4) {
            BoxWithConstraints(Modifier.matchParentSize()) {
                val h = with(LocalDensity.current) { maxHeight.toPx() }
                val w = with(LocalDensity.current) { maxWidth.toPx() }
                val icons = listOf(design.emoji, "✨", design.emoji, "🎉", "✨", design.emoji, "🎊")
                icons.forEachIndexed { i, e ->
                    val ph = (rain + i / icons.size.toFloat()) % 1f
                    Text(e, fontSize = (16 + (i % 3) * 6).sp, modifier = Modifier.graphicsLayer {
                        translationX = w * (0.06f + 0.86f * ((i * 37) % 100) / 100f)
                        translationY = -40f + (h + 80f) * ph
                        alpha = 0.85f * (1f - ph * 0.5f)
                        rotationZ = 360f * ph * (if (i % 2 == 0) 1 else -1)
                    })
                }
            }
        }
        Column(Modifier.padding(22.dp), horizontalAlignment = if (poster) Alignment.Start else Alignment.CenterHorizontally) {
            val img = design.img
            if (img != null) {
                AsyncImage(model = img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(PackShape(18.dp)))
                Spacer(Modifier.height(14.dp))
            } else {
                Text(design.emoji, fontSize = if (poster) 84.sp else 52.sp, modifier = Modifier.graphicsLayer { translationY = -8f * bob; rotationZ = (bob - 0.5f) * 8f })
                Spacer(Modifier.height(6.dp))
            }
            Text(
                title.ifBlank { "Pengumuman" }, fontSize = if (poster) 32.sp else 22.sp, lineHeight = if (poster) 36.sp else 27.sp, fontWeight = FontWeight.Black,
                color = accentText, textAlign = if (poster) TextAlign.Start else TextAlign.Center,
                style = if (design.style == 2) androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(c1.copy(alpha = 0.8f), androidx.compose.ui.geometry.Offset.Zero, 24f * glow)) else androidx.compose.ui.text.TextStyle.Default
            )
            Spacer(Modifier.height(8.dp))
            Text(message, fontSize = 14.sp, lineHeight = 21.sp, color = Color.White.copy(alpha = 0.9f), textAlign = if (poster) TextAlign.Start else TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (secondaryLabel != null) PillTextButton(secondaryLabel, onSecondary, Modifier.weight(1f), primary = false, accent = Color.White)
                PillTextButton(primaryLabel, onPrimary, Modifier.weight(1f), primary = true, accent = if (design.style == 2) c1 else Color.White)
            }
        }
    }
}

/** Pembungkus animasi masuk (membal) untuk kartu pengumuman di dalam Dialog. */
@Composable
fun BouncyIn(content: @Composable () -> Unit) {
    val s = remember { Animatable(0.82f) }
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        a.animateTo(1f, tween(220))
    }
    LaunchedEffect(Unit) { s.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    Box(Modifier.graphicsLayer { scaleX = s.value; scaleY = s.value; alpha = a.value }) { content() }
}
