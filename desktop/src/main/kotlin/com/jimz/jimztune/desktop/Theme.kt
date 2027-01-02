package com.jimz.jimztune.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// ===================================================================== WARNA

internal val Bg = Color(0xFF0A0D1B)
internal val Panel = Color(0xFF11162B)
/** Permukaan kaca tipis (semi-transparan) untuk chip, avatar, dsb. */
internal val High = Color(0x1FFFFFFF)
/** Aksen mengikuti sampul lagu yang sedang diputar (lihat CoverTheme). */
internal val Accent: Color get() = CoverTheme.accent
internal val Mid = Color(0xFFA3AAC8)
internal val Bad = Color(0xFFE0607E)
internal val ThHover = Color(0x26FFFFFF)
internal val ThAccentSoft: Color get() = CoverTheme.accent.copy(alpha = 0.18f)
internal val ThAccentDeep = Color(0xFF4A72E8)
internal val ThSkeleton = Color(0x14FFFFFF)

internal fun thColorScheme(): ColorScheme = darkColorScheme(
    primary = Accent, onPrimary = Color(0xFF0A0D1B), secondary = Accent,
    background = Bg, onBackground = Color.White,
    surface = Panel, onSurface = Color.White,
    surfaceVariant = Color(0xFF1B2142), onSurfaceVariant = Mid
)

// ===================================================================== MODIFIER

/** Panel kaca: gradien putih tipis + tepi halus, sudut besar. */
internal fun Modifier.panel(radius: Dp = 22.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape)
        .background(Brush.verticalGradient(listOf(Color(0x26FFFFFF), Color(0x0EFFFFFF))))
        .border(1.dp, Color(0x22FFFFFF), shape)
}

/** Latar yang berganti saat kursor di atasnya. Taruh SEBELUM clickable. */
internal fun Modifier.thHover(shape: Shape, base: Color = Color.Transparent, hover: Color = ThHover): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val h by src.collectIsHoveredAsState()
    this.clip(shape).background(if (h) hover else base).hoverable(src)
}

/** Klik dengan efek hover (latar beranimasi, skala naik sedikit) dan tekan (mengecil). Tanpa ripple. */
internal fun Modifier.glassClick(
    shape: Shape, base: Color = Color.Transparent, hover: Color = ThHover, enabled: Boolean = true, hoverScale: Float = 1f, onClick: () -> Unit
): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val h by src.collectIsHoveredAsState()
    val p by src.collectIsPressedAsState()
    val from = if (base == Color.Transparent) hover.copy(alpha = 0f) else base
    val bg by animateColorAsState(if (h && enabled) hover else from, tween(140), label = "gcBg")
    val sc by animateFloatAsState(if (p && enabled) 0.95f else if (h && enabled) hoverScale else 1f, tween(120), label = "gcScale")
    this.graphicsLayer { scaleX = sc; scaleY = sc }
        .clip(shape).background(bg).hoverable(src)
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

// ===================================================================== KOMPONEN

@Composable
internal fun ThSectionHeader(title: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
internal fun ThButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, filled: Boolean = true, enabled: Boolean = true) {
    val fg = if (filled) Color(0xFF0A0D1B) else Color.White
    Row(
        modifier.alpha(if (enabled) 1f else 0.4f)
            .glassClick(CircleShape, if (filled) Color.White else Color(0x1FFFFFFF), if (filled) Color(0xFFE2E6F5) else Color(0x33FFFFFF), enabled, 1.03f, onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Tombol besar bergradien aksen. */
@Composable
internal fun ThGradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: (@Composable () -> Unit)? = null) {
    Box(
        modifier.alpha(if (enabled) 1f else 0.6f).height(50.dp).clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF6C93FF), Color(0xFF9B6CFF))))
            .glassClick(RoundedCornerShape(16.dp), Color.Transparent, Color(0x22FFFFFF), enabled, 1.02f, onClick),
        contentAlignment = Alignment.Center
    ) {
        if (content != null) content() else Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
internal fun ThCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(Color(0x17FFFFFF)).border(1.dp, Color(0x1AFFFFFF), shape).padding(18.dp),
        content = content
    )
}

@Composable
internal fun ThSkeletonBox(modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(ThSkeleton))
}

/** Kerangka rak lagu: judul + baris kotak abu-abu. Tanpa animasi supaya hemat. */
@Composable
internal fun ThSkeletonShelf(withTitle: Boolean = true) {
    Column {
        if (withTitle) { ThSkeletonBox(Modifier.width(180.dp).height(20.dp)); Spacer(Modifier.height(12.dp)) }
        LazyRow(userScrollEnabled = false) {
            items(8) {
                Column(Modifier.width(172.dp).padding(6.dp)) {
                    ThSkeletonBox(Modifier.size(160.dp))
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
internal fun ThSongCard(s: Song, onClick: () -> Unit, cover: Dp = 156.dp) {
    val playing = Engine.current?.id == s.id
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.width(cover + 16.dp).padding(horizontal = 2.dp).glassClick(shape, Color.Transparent, Color(0x1FFFFFFF), true, 1.02f, onClick).padding(8.dp)) {
        Cover(s.thumb, cover, corner = 14.dp)
        Spacer(Modifier.height(10.dp))
        Text(s.title, color = if (playing) Accent else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(s.artist, color = Mid, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Saklar bergaya pil dengan gagang bergeser. */
@Composable
internal fun ThToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    val track by animateColorAsState(if (checked) Accent else Color(0x33FFFFFF), tween(180), label = "tgTrack")
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, tween(180), label = "tgX")
    Box(Modifier.width(48.dp).height(28.dp).clip(CircleShape).background(track).clickable { onChange(!checked) }.padding(3.dp)) {
        Box(Modifier.offset(x = x).size(22.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
internal fun ThSwitchRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(hint, color = Mid, fontSize = 12.sp)
        }
        Spacer(Modifier.width(16.dp))
        ThToggle(checked, onChange)
    }
}

/** Slider tipis berwarna aksen (tap = lompat, geser = seek). [max] = nilai maksimum, rentang 0..max. */
@Composable
internal fun ThSlider(value: Float, max: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var w by remember { mutableStateOf(1) }
    val m = max.coerceAtLeast(0.001f)
    val frac = (value / m).coerceIn(0f, 1f)
    val cb by rememberUpdatedState(onChange)
    val mx by rememberUpdatedState(m)
    Box(
        modifier.height(18.dp).onSizeChanged { w = it.width }
            .pointerInput(enabled) { if (enabled) detectTapGestures { o -> cb((o.x / w.coerceAtLeast(1)).coerceIn(0f, 1f) * mx) } }
            .pointerInput(enabled) { if (enabled) detectDragGestures { change, _ -> change.consume(); cb((change.position.x / w.coerceAtLeast(1)).coerceIn(0f, 1f) * mx) } },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color(0x33FFFFFF)))
        Box(Modifier.fillMaxWidth(frac).height(4.dp).clip(CircleShape).background(Accent))
        Box(Modifier.offset { IntOffset((w * frac - 6.dp.toPx()).roundToInt().coerceIn(0, maxOf(0, w - 12.dp.roundToPx())), 0) }.size(12.dp).clip(CircleShape).background(Color.White))
    }
}

/** Kolom isian bergaya kaca dengan ikon. Enter = onGo. */
@Composable
internal fun ThField(value: String, onChange: (String) -> Unit, label: String, icon: ImageVector, modifier: Modifier = Modifier, password: Boolean = false, onGo: () -> Unit = {}) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
        cursorBrush = SolidColor(Accent),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        modifier = modifier.onFocusChanged { focused = it.isFocused }.onPreviewKeyEvent { e ->
            if (e.type == KeyEventType.KeyDown && (e.key == Key.Enter || e.key == Key.NumPadEnter)) { onGo(); true } else false
        },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(shape).background(Color(0x1AFFFFFF))
                    .border(1.dp, if (focused) Accent else Color(0x22FFFFFF), shape).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, tint = if (focused) Accent else Mid, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(label, color = Mid, fontSize = 15.sp, maxLines = 1)
                    inner()
                }
            }
        }
    )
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
            Row(
                Modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(Color(0x1AFFFFFF)).border(1.dp, Color(0x1FFFFFFF), CircleShape).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
