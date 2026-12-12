package com.jimz.jimztune.ui.components

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import com.jimz.jimztune.ui.theme.cardSurface

/**
 * Kontrol yang dipakai di semua sheet pengaturan (tampilan, lirik, suara, streak, dst).
 * Tanda tangan fungsinya tetap, jadi semua layar yang memakainya ikut berganti gaya.
 */

/** Judul bagian kecil berhuruf kapital dengan warna aksen. */
@Composable
fun SectionHeader(text: String) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        letterSpacing = 1.3.sp,
        fontWeight = FontWeight.Bold,
        color = LocalCoverTheme.current.accent,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp, start = 2.dp)
    )
}

/** Kartu lembut untuk mengelompokkan satu pengaturan beserta kontrolnya. */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = com.jimz.jimztune.ui.theme.ThemeShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardSurface(shape)
            .clip(shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        content = content
    )
}

@Composable
fun OptionChip(text: String, selected: Boolean, onClick: () -> Unit, accent: Color = LocalCoverTheme.current.accent) {
    val shape = PackCircle
    val bg by androidx.compose.animation.animateColorAsState(if (selected) accent else Color.White.copy(alpha = 0.07f), androidx.compose.animation.core.tween(220), label = "chipBg")
    Box(
        modifier = Modifier
            .bounceClick(0.93f, onClick)
            .defaultMinSize(minHeight = 36.dp)
            .clip(shape)
            .background(bg)
            .then(if (selected) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.10f), shape))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * Baris pilihan: judul, lalu pilihan. Sampai 4 opsi tampil sebagai kontrol bersegmen dengan penanda yang meluncur;
 * lebih dari itu berupa deretan yang bisa digeser.
 */
@Composable
fun <T> ChoiceRow(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val accent = LocalCoverTheme.current.accent
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.92f))
        Spacer(Modifier.height(8.dp))
        if (options.size in 2..4 && options.all { label(it).length <= 14 }) {
            val idx = options.indexOf(selected).coerceAtLeast(0)
            androidx.compose.foundation.layout.BoxWithConstraints(
                Modifier.fillMaxWidth().clip(PackCircle).background(Color.White.copy(alpha = 0.07f)).padding(3.dp)
            ) {
                val segW = maxWidth / options.size
                val x by androidx.compose.animation.core.animateDpAsState(
                    segW * idx, androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 420f), label = "seg"
                )
                Box(
                    Modifier.offset(x = x).width(segW).height(36.dp).clip(PackCircle)
                        .background(Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.78f))))
                )
                Row(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, o ->
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(PackCircle).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onSelect(o) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label(o), fontSize = 13.sp, maxLines = 1, fontWeight = if (i == idx) FontWeight.Black else FontWeight.Medium, color = if (i == idx) Color.White else Color.White.copy(alpha = 0.72f))
                        }
                    }
                }
            }
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { o -> OptionChip(label(o), o == selected, { onSelect(o) }) }
            }
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    accent: Color = LocalCoverTheme.current.accent
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(PackShape(14.dp))
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.55f))
            }
        }
        Spacer(Modifier.width(12.dp))
        GlassSwitch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.18f)
            )
        )
    }
}

/** Slider bertuliskan: nama di kiri, nilai di kapsul kecil di kanan. */
@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    accent: Color = LocalCoverTheme.current.accent,
    enabled: Boolean = true
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = if (enabled) 0.92f else 0.4f),
                modifier = Modifier.weight(1f)
            )
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = if (enabled) 0.95f else 0.4f),
                modifier = Modifier
                    .clip(PackCircle)
                    .background(accent.copy(alpha = if (enabled) 0.2f else 0.08f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
        GlassSlider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            enabled = enabled,
            tint = accent
        )
    }
}
