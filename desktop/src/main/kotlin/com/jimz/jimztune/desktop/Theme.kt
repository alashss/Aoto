package com.jimz.jimztune.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ===================================================================== WARNA

internal val Bg = Color(0xFF0A0D1B)
internal val Panel = Color(0xFF11162B)
internal val High = Color(0xFF1B2142)
internal val Accent = Color(0xFF6C93FF)
internal val Mid = Color(0xFF9EA6C4)
internal val Bad = Color(0xFFE0607E)
internal val ThHover = Color(0xFF252C57)
internal val ThAccentSoft = Color(0x336C93FF)
internal val ThAccentDeep = Color(0xFF4A72E8)
internal val ThSkeleton = Color(0xFF1C2243)

internal fun thColorScheme(): ColorScheme = darkColorScheme(
    primary = Accent, onPrimary = Color.White, secondary = Accent,
    background = Bg, onBackground = Color.White,
    surface = Panel, onSurface = Color.White,
    surfaceVariant = High, onSurfaceVariant = Mid
)

// ===================================================================== MODIFIER

/** Latar yang berganti saat kursor di atasnya. Taruh SEBELUM clickable. */
internal fun Modifier.thHover(shape: Shape, base: Color = Color.Transparent, hover: Color = ThHover): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val h by src.collectIsHoveredAsState()
    this.clip(shape).background(if (h) hover else base).hoverable(src)
}

// ===================================================================== KOMPONEN

@Composable
internal fun ThSectionHeader(title: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
internal fun ThButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, filled: Boolean = true, enabled: Boolean = true) {
    val fg = if (filled) Color.Black else Color.White
    Row(
        modifier.alpha(if (enabled) 1f else 0.4f).clip(CircleShape).background(if (filled) Color.White else High)
            .thHover(CircleShape, Color.Transparent, if (filled) Color(0x22000000) else ThHover)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
internal fun ThCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(High).padding(16.dp), content = content)
}

@Composable
internal fun ThSkeletonBox(modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(ThSkeleton))
}

/** Kerangka rak lagu: judul + baris kotak abu-abu. Tanpa animasi supaya hemat. */
@Composable
internal fun ThSkeletonShelf(withTitle: Boolean = true) {
    Column {
        if (withTitle) { ThSkeletonBox(Modifier.width(180.dp).height(20.dp)); Spacer(Modifier.height(12.dp)) }
        LazyRow(userScrollEnabled = false) {
            items(8) {
                Column(Modifier.width(160.dp).padding(6.dp)) {
                    ThSkeletonBox(Modifier.size(148.dp))
                    Spacer(Modifier.height(8.dp))
                    ThSkeletonBox(Modifier.width(120.dp).height(12.dp))
                    Spacer(Modifier.height(6.dp))
                    ThSkeletonBox(Modifier.width(80.dp).height(10.dp))
                }
            }
        }
    }
}

/** Kartu pesan (gagal / kosong) dengan tombol aksi opsional. */
@Composable
internal fun ThMessageCard(title: String, detail: String? = null, actionLabel: String? = null, onAction: () -> Unit = {}, isError: Boolean = true) {
    ThCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Search, null, tint = if (isError) Bad else Mid, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (detail != null) Text(detail, color = Mid, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (actionLabel != null) { Spacer(Modifier.width(12.dp)); ThButton(actionLabel, onAction) }
        }
    }
}

@Composable
internal fun ThSongCard(s: Song, onClick: () -> Unit, cover: Dp = 148.dp) {
    val playing = Engine.current?.id == s.id
    Column(Modifier.width(cover + 12.dp).thHover(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(6.dp)) {
        Cover(s.thumb, cover)
        Spacer(Modifier.height(8.dp))
        Text(s.title, color = if (playing) Accent else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(s.artist, color = Mid, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ThSwitchRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(hint, color = Mid, fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Kolom cari bergaya pil. Enter = cari, tombol X = hapus teks. */
@Composable
internal fun ThSearchField(value: String, onChange: (String) -> Unit, placeholder: String, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
        cursorBrush = SolidColor(Accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = modifier.onPreviewKeyEvent { e ->
            if (e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.NumPadEnter)) { onSearch(); true } else false
        },
        decorationBox = { inner ->
            Row(Modifier.fillMaxWidth().height(42.dp).clip(CircleShape).background(High).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, tint = Mid, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, color = Mid, fontSize = 14.sp, maxLines = 1)
                    inner()
                }
                if (value.isNotEmpty()) {
                    Box(Modifier.size(24.dp).clip(CircleShape).clickable { onChange("") }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, "Hapus teks", tint = Mid, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    )
}
