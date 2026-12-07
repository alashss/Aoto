package com.jimz.jimztune.ui.components

import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SliderColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.ui.theme.liquidGlass

private val GlassGreen = Color(0xFF34D27B)

/** Saklar kaca: lintasan kaca yang menyala hijau, tombol putih berbentuk kapsul yang meregang saat ditekan. */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") colors: SwitchColors? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val thumbW by animateDpAsState(if (pressed) 34.dp else 28.dp, spring(0.6f, Spring.StiffnessMedium), label = "tw")
    val trackW = 56.dp
    val pad = 3.dp
    val x by animateDpAsState(
        if (checked) trackW - thumbW - pad else pad,
        spring(0.62f, Spring.StiffnessMediumLow), label = "tx"
    )
    val track by animateColorAsState(if (checked) GlassGreen.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f), label = "tc")
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .size(trackW, 32.dp)
            .clip(PackCircle)
            .background(track)
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))), PackCircle)
            .toggleable(
                value = checked, enabled = enabled && onCheckedChange != null, role = Role.Switch,
                interactionSource = interaction, indication = null,
                onValueChange = { onCheckedChange?.invoke(it) }
            )
    ) {
        Box(
            Modifier
                .offset(x = x, y = 3.dp)
                .size(thumbW, 26.dp)
                .shadow(4.dp, PackCircle, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(PackCircle)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE3EEF5))))
        )
    }
}

/** Slider kaca: lintasan kaca tebal, bagian aktif berwarna, tombol putih besar berbentuk kapsul. */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    tint: Color = GlassGreen,
    @Suppress("UNUSED_PARAMETER") colors: SliderColors? = null
) {
    val onChange by rememberUpdatedState(onValueChange)
    val onDone by rememberUpdatedState(onValueChangeFinished)
    val range by rememberUpdatedState(valueRange)
    val frac = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val thumb = 34.dp.toPx()
                    val span = (size.width - thumb).coerceAtLeast(1f)
                    fun at(x: Float): Float {
                        val f = ((x - thumb / 2f) / span).coerceIn(0f, 1f)
                        return range.start + f * (range.endInclusive - range.start)
                    }
                    onChange(at(down.position.x))
                    horizontalDrag(down.id) { ch -> ch.consume(); onChange(at(ch.position.x)) }
                    onDone?.invoke()
                }
            }
    ) {
        val thumbW = 34.dp
        val span = maxWidth - thumbW
        Box(
            Modifier.align(Alignment.CenterStart).fillMaxWidth().height(14.dp).clip(PackCircle)
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.05f))), PackCircle)
        )
        Box(
            Modifier.align(Alignment.CenterStart).width(thumbW / 2 + span * frac).height(14.dp).clip(PackCircle)
                .background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.55f), tint.copy(alpha = 0.95f))))
        )
        Box(
            Modifier.align(Alignment.CenterStart).offset(x = span * frac).size(thumbW, 24.dp)
                .shadow(5.dp, PackCircle, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(PackCircle)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFDCE8F0))))
        )
    }
}
