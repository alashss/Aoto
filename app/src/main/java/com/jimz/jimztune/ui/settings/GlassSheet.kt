package com.jimz.jimztune.ui.settings

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.ui.components.GlassSlider
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.components.bounceClick
import com.jimz.jimztune.ui.theme.GlassStyle
import com.jimz.jimztune.ui.theme.liquidGlass
import kotlin.math.roundToInt

/** Gaya kaca: pratinjau langsung + lima slider (Blur, Pembiasan, Pantulan, Tepi, Bayangan) masing-masing dengan tombol reset. */
@Composable
fun GlassStyleSheet(onDismiss: () -> Unit) {
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("Gaya kaca", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(
                "Geser untuk mengatur tampilan kaca di seluruh aplikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
            )
            // pratinjau: bola berwarna di belakang kapsul kaca
            Box(
                Modifier.fillMaxWidth().height(130.dp).clip(PackShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF062E3A), Color(0xFF0A2A4A), Color(0xFF1B1146)))),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.align(Alignment.CenterStart).padding(start = 40.dp).size(84.dp).clip(PackCircle)
                        .background(Brush.radialGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                )
                Box(
                    Modifier.align(Alignment.CenterEnd).padding(end = 50.dp).size(46.dp).clip(PackCircle)
                        .background(Brush.radialGradient(listOf(Color(0xFFFF7AD9), Color(0xFF7C3AED))))
                )
                Box(
                    Modifier.width(190.dp).height(62.dp)
                        .liquidGlass(PackCircle, Color(0xFF7FE8FF)).clip(PackCircle),
                    contentAlignment = Alignment.Center
                ) { Text("Liquid Glass", color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(10.dp))
            Param("Blur", GlassStyle.blur, 0f..1f, GlassStyle::updateBlur) { GlassStyle.updateBlur(0.70f) }
            Param("Pembiasan", GlassStyle.refraction, 0f..2f, GlassStyle::updateRefraction) { GlassStyle.updateRefraction(1.20f) }
            Param("Pantulan", GlassStyle.reflection, 0f..1.5f, GlassStyle::updateReflection) { GlassStyle.updateReflection(0.78f) }
            Param("Tepi", GlassStyle.rim, 0f..1.5f, GlassStyle::updateRim) { GlassStyle.updateRim(0.80f) }
            Param("Bayangan", GlassStyle.shadow, 0f..2f, GlassStyle::updateShadow) { GlassStyle.updateShadow(1.10f) }
            Spacer(Modifier.height(14.dp))
            PillTextButton(text = "Kembalikan ke bawaan", onClick = { GlassStyle.reset() }, primary = false, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Param(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, onReset: () -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("${(value * 100).roundToInt()}%", fontSize = 13.sp, color = Color.White.copy(alpha = 0.65f))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(30.dp).clip(PackCircle).bounceClick(0.9f, onReset), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Refresh, "Reset", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            }
        }
        GlassSlider(value = value, onValueChange = onChange, valueRange = range)
    }
}
