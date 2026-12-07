package com.jimz.jimztune.ui.profile

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun hexToHsv(hex: String?): FloatArray {
    val hsv = FloatArray(3)
    try { android.graphics.Color.colorToHSV(android.graphics.Color.parseColor(hex ?: "#6C93FF"), hsv) } catch (_: Exception) { hsv[0] = 220f; hsv[1] = 0.58f; hsv[2] = 1f }
    return hsv
}

private fun hsvToHex(h: Float, s: Float, v: Float): String =
    String.format("#%06X", 0xFFFFFF and android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))

/**
 * Pemilih warna: deretan warna siap pakai, plus slider Rona / Kejenuhan / Kecerahan untuk warna sendiri.
 * [hex] null berarti "bawaan" (hanya kalau [allowNone]).
 */
@Composable
fun ColorPickerPanel(
    hex: String?,
    presets: List<String>,
    onChange: (String?) -> Unit,
    allowNone: Boolean = false,
    noneLabel: String = "Bawaan"
) {
    val hsv = remember(hex) { hexToHsv(hex) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (allowNone) {
                Box(
                    Modifier.size(38.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.1f))
                        .border(if (hex == null) 3.dp else 1.dp, if (hex == null) Color.White else Color.White.copy(alpha = 0.3f), PackCircle)
                        .clickable { onChange(null) },
                    contentAlignment = Alignment.Center
                ) { Text("∅", color = Color.White, fontSize = 16.sp) }
            }
            Box(Modifier.weight(1f).height(38.dp).clip(PackShape(12.dp)).background(
                if (hex == null) Color.White.copy(alpha = 0.08f) else (try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { Color.Gray })
            ), contentAlignment = Alignment.Center) {
                Text(hex ?: noneLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.chunked(5).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { p ->
                        val c = Color(android.graphics.Color.parseColor(p))
                        val on = p.equals(hex, ignoreCase = true)
                        Box(
                            Modifier.size(40.dp).clip(PackCircle).background(c)
                                .border(if (on) 3.dp else 0.dp, Color.White, PackCircle)
                                .clickable { onChange(p) }
                        )
                    }
                }
            }
        }
        SliderRow("Rona", "${hsv[0].toInt()}°", hsv[0], 0f..359f) { onChange(hsvToHex(it, hsv[1].coerceAtLeast(0.05f), hsv[2].coerceAtLeast(0.15f))) }
        SliderRow("Kejenuhan", "${(hsv[1] * 100).toInt()}%", hsv[1], 0f..1f) { onChange(hsvToHex(hsv[0], it, hsv[2].coerceAtLeast(0.15f))) }
        SliderRow("Kecerahan", "${(hsv[2] * 100).toInt()}%", hsv[2], 0.15f..1f) { onChange(hsvToHex(hsv[0], hsv[1], it)) }
    }
}

@Composable
private fun SliderRow(label: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.width(78.dp))
        Slider(value = v.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
        Text(value, fontSize = 12.sp, color = Color.White, modifier = Modifier.width(44.dp).padding(start = 6.dp))
    }
}
