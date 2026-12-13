package com.jimz.jimztune.ui.player

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.data.lyrics.Lyrics
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.OptionChip
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import com.jimz.jimztune.util.LyricCard
import com.jimz.jimztune.util.ShareImage
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.asImageBitmap

import com.jimz.jimztune.ui.components.LabeledSlider
import com.jimz.jimztune.ui.tools.pressable
import com.jimz.jimztune.ui.components.LyricLinePicker
private const val MAX_LINES = 8
private enum class CardThemes(
    val label: String, val bg: LyricCard.Bg, val font: LyricCard.Font, val align: LyricCard.Align, val bold: Boolean,
    val ink: LyricCard.Ink, val blur: Float, val dim: Float, val glass: Float, val corner: Float, val shadow: Float,
    val scale: Float, val spacing: Float, val cover: Boolean, val scene: Int = 0
) {
    AURORA("Aurora", LyricCard.Bg.GRADIENT, LyricCard.Font.ROUNDED, LyricCard.Align.LEFT, true, LyricCard.Ink.WHITE, 0.8f, 0.3f, 0.5f, 56f, 0.3f, 1f, 1.14f, true),
    POSTER("Poster", LyricCard.Bg.BLUR, LyricCard.Font.CONDENSED, LyricCard.Align.CENTER, true, LyricCard.Ink.WHITE, 1f, 0.55f, 0.5f, 56f, 0.6f, 1.2f, 1.05f, false),
    KACA("Kaca", LyricCard.Bg.GLASS, LyricCard.Font.DEFAULT, LyricCard.Align.LEFT, true, LyricCard.Ink.AUTO, 0.8f, 0.35f, 0.5f, 56f, 0f, 1f, 1.14f, true),
    MINIMAL("Minimal", LyricCard.Bg.SOLID, LyricCard.Font.DEFAULT, LyricCard.Align.LEFT, false, LyricCard.Ink.WHITE, 0.8f, 0.35f, 0.5f, 56f, 0f, 0.9f, 1.3f, false),
    KERTAS("Kertas", LyricCard.Bg.SOLID, LyricCard.Font.SERIF, LyricCard.Align.CENTER, false, LyricCard.Ink.BLACK, 0.8f, 0.35f, 0.5f, 56f, 0f, 1f, 1.25f, true),
    NEON("Neon", LyricCard.Bg.BLUR, LyricCard.Font.MONO, LyricCard.Align.CENTER, true, LyricCard.Ink.MINT, 1f, 0.7f, 0.5f, 56f, 1f, 1f, 1.2f, false),
    PUISI("Puisi", LyricCard.Bg.GRADIENT, LyricCard.Font.CURSIVE, LyricCard.Align.CENTER, false, LyricCard.Ink.CREAM, 0.8f, 0.35f, 0.5f, 56f, 0.2f, 1.15f, 1.2f, true),
    BLOK("Blok", LyricCard.Bg.GRADIENT, LyricCard.Font.MONO, LyricCard.Align.LEFT, true, LyricCard.Ink.WHITE, 0.8f, 0.3f, 0.5f, 56f, 0.8f, 1f, 1.2f, false, 1),
    LAUT("Laut", LyricCard.Bg.GRADIENT, LyricCard.Font.ROUNDED, LyricCard.Align.CENTER, true, LyricCard.Ink.WHITE, 0.8f, 0.3f, 0.5f, 56f, 0.5f, 1f, 1.18f, false, 2),
    SENJA("Senja", LyricCard.Bg.GRADIENT, LyricCard.Font.SERIF, LyricCard.Align.CENTER, true, LyricCard.Ink.CREAM, 0.8f, 0.3f, 0.5f, 56f, 0.6f, 1.05f, 1.2f, false, 3),
    ANTARIKSA("Antariksa", LyricCard.Bg.GRADIENT, LyricCard.Font.CONDENSED, LyricCard.Align.LEFT, true, LyricCard.Ink.WHITE, 0.8f, 0.3f, 0.5f, 56f, 0.7f, 1.1f, 1.1f, false, 4),
    RETRO("Retro 80an", LyricCard.Bg.GRADIENT, LyricCard.Font.CONDENSED, LyricCard.Align.CENTER, true, LyricCard.Ink.PINK, 0.8f, 0.3f, 0.5f, 56f, 0.9f, 1.1f, 1.1f, false, 5),
    SAKURA("Sakura", LyricCard.Bg.GRADIENT, LyricCard.Font.CURSIVE, LyricCard.Align.CENTER, false, LyricCard.Ink.BLACK, 0.8f, 0.3f, 0.5f, 56f, 0f, 1.1f, 1.25f, false, 6),
    VINIL("Vinil", LyricCard.Bg.GRADIENT, LyricCard.Font.DEFAULT, LyricCard.Align.LEFT, true, LyricCard.Ink.ORANGE, 0.8f, 0.3f, 0.5f, 56f, 0.4f, 1f, 1.15f, false, 7)
}
private enum class Tab(val label: String) { THEME("Tema"), LYRICS("Lirik"), STYLE("Gaya"), TEXT("Teks") }

/**
 * Poster lirik: pratinjau tetap di atas, tiga tab (Lirik, Gaya, Teks) dengan slider berpersen.
 * Logo Aoto selalu ada di hasil dan tidak bisa dimatikan.
 */
@Composable
fun LyricShareSheet(lyrics: Lyrics, positionMs: Long, title: String, artist: String, coverUrl: String?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val accent = LocalCoverTheme.current.accent
    val lines = remember(lyrics) { lyrics.lines.map { it.text }.withIndex().filter { it.value.isNotBlank() } }
    val texts = remember(lines) { lines.map { it.value } }

    val startPos = remember(lyrics) {
        if (!lyrics.synced) 0 else lines.indexOfLast { lyrics.lines[it.index].timeMs <= positionMs }.coerceAtLeast(0)
    }
    val selected = remember(lyrics) {
        (startPos until minOf(startPos + 3, lines.size)).toList().toMutableStateList()
    }
    var tab by remember { mutableStateOf(Tab.THEME) }
    var theme by remember { mutableStateOf<CardThemes?>(CardThemes.KACA) }
    val thumbs = remember { androidx.compose.runtime.mutableStateMapOf<CardThemes, android.graphics.Bitmap>() }
    var story by remember { mutableStateOf(false) }
    var bg by remember { mutableStateOf(LyricCard.Bg.GLASS) }
    var scene by remember { mutableStateOf(0) }
    var align by remember { mutableStateOf(LyricCard.Align.LEFT) }
    var font by remember { mutableStateOf(LyricCard.Font.DEFAULT) }
    var bold by remember { mutableStateOf(true) }
    var ink by remember { mutableStateOf(LyricCard.Ink.AUTO) }
    var customHue by remember { mutableStateOf<Float?>(null) }
    var showCover by remember { mutableStateOf(true) }
    var blur by remember { mutableStateOf(0.8f) }
    var dim by remember { mutableStateOf(0.35f) }
    var glassOpacity by remember { mutableStateOf(0.5f) }
    var corner by remember { mutableStateOf(56f) }
    var textScale by remember { mutableStateOf(1f) }
    var spacing by remember { mutableStateOf(1.14f) }
    var shadow by remember { mutableStateOf(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var cover by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    androidx.compose.runtime.LaunchedEffect(coverUrl) {
        if (coverUrl != null) {
            try {
                val req = coil.request.ImageRequest.Builder(context).data(coverUrl).allowHardware(false).build()
                val res = coil.Coil.imageLoader(context).execute(req)
                cover = (res.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
            } catch (_: Exception) {
            }
        }
    }
    val options = LyricCard.Options(
        story = story, bg = bg, align = align, font = font, bold = bold, ink = ink, showCover = showCover,
        blur = blur, dim = dim, textScale = textScale, lineSpacing = spacing, glassOpacity = glassOpacity,
        corner = corner, shadow = shadow,
        customInk = customHue?.let { android.graphics.Color.HSVToColor(floatArrayOf(it, 0.55f, 1f)) },
        scene = scene
    )
    androidx.compose.runtime.LaunchedEffect(selected.toList(), options.story, scene, bg, align, font, bold, ink, customHue, showCover, blur, dim, glassOpacity, corner, textScale, spacing, shadow, cover) {
        val picked = selected.sorted().mapNotNull { lines.getOrNull(it)?.value }
        if (picked.isEmpty()) { preview = null; return@LaunchedEffect }
        kotlinx.coroutines.delay(100)
        preview = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            LyricCard.render(options, accent.toArgb(), title, artist, picked, cover, scale = 0.4f)
        }
    }
    fun applyTheme(t: CardThemes) {
        theme = t
        scene = t.scene
        bg = t.bg; font = t.font; align = t.align; bold = t.bold; ink = t.ink; customHue = null
        blur = t.blur; dim = t.dim; glassOpacity = t.glass; corner = t.corner; shadow = t.shadow
        textScale = t.scale; spacing = t.spacing; showCover = t.cover
    }
    androidx.compose.runtime.LaunchedEffect(selected.toList(), cover, story) {
        val picked = selected.sorted().mapNotNull { lines.getOrNull(it)?.value }.ifEmpty { texts.take(2) }
        kotlinx.coroutines.delay(120)
        CardThemes.entries.forEach { t ->
            val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                LyricCard.render(
                    LyricCard.Options(story = story, bg = t.bg, align = t.align, font = t.font, bold = t.bold, ink = t.ink, showCover = t.cover,
                        blur = t.blur, dim = t.dim, textScale = t.scale, lineSpacing = t.spacing, glassOpacity = t.glass, corner = t.corner, shadow = t.shadow, scene = t.scene),
                    accent.toArgb(), title, artist, picked.take(3), cover, scale = 0.18f
                )
            }
            thumbs[t] = bmp
        }
    }
    fun export(action: (android.graphics.Bitmap) -> Unit) {
        val picked = selected.sorted().mapNotNull { lines.getOrNull(it)?.value }
        if (picked.isEmpty() || busy) return
        busy = true
        scope.launch {
            val full = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                LyricCard.render(options, accent.toArgb(), title, artist, picked, cover)
            }
            busy = false
            action(full)
        }
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (startPos - 1).coerceAtLeast(0))
    fun pct(v: Float) = "${(v * 100).toInt()}%"

    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.weight(1f, fill = false).padding(horizontal = 24.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Poster lirik", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    "Atur ulang",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier.clip(PackCircle).clickable {
                        bg = LyricCard.Bg.GLASS; scene = 0; align = LyricCard.Align.LEFT; font = LyricCard.Font.DEFAULT; bold = true
                        ink = LyricCard.Ink.AUTO; customHue = null; blur = 0.8f; dim = 0.35f; glassOpacity = 0.5f
                        corner = 56f; textScale = 1f; spacing = 1.14f; shadow = 0f; showCover = true
                    }.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                val bmp = preview
                if (bmp != null) {
                    androidx.compose.foundation.Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Pratinjau poster lirik",
                        modifier = Modifier.heightIn(max = 190.dp).clip(PackShape(14.dp))
                    )
                } else {
                    Text("Pilih minimal satu baris", color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(PackCircle).background(Color.White.copy(alpha = 0.08f)).padding(3.dp)
            ) {
                Tab.entries.forEach { t ->
                    val on = t == tab
                    Text(
                        if (t == Tab.LYRICS) "${t.label} (${selected.size})" else t.label,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (on) Color.Black else Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.weight(1f).clip(PackCircle)
                            .background(if (on) accent else Color.Transparent)
                            .clickable { tab = t }.padding(vertical = 8.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            androidx.compose.animation.AnimatedContent(
                targetState = tab,
                transitionSpec = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) },
                modifier = Modifier.weight(1f, fill = false),
                label = "lyricTab"
            ) { t ->
                when (t) {
                    Tab.THEME -> Column {
                        Text("Pilih gaya, hasilnya langsung terlihat di pratinjau. Bisa diutak-atik lagi di tab Gaya dan Teks.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.55f), modifier = Modifier.padding(bottom = 10.dp))
                        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CardThemes.entries.forEachIndexed { i, t ->
                                com.jimz.jimztune.ui.tools.Stagger(i) {
                                    val on = theme == t
                                    val border by androidx.compose.animation.animateColorAsState(if (on) accent else Color.White.copy(alpha = 0.12f), label = "tb")
                                    Column(
                                        Modifier.width(112.dp).clip(PackShape(16.dp)).background(Color.White.copy(alpha = 0.06f))
                                            .androidx_border(border, on)
                                            .pressable { applyTheme(t) }.padding(8.dp),
                                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                                    ) {
                                        val tb = thumbs[t]
                                        Box(Modifier.height(112.dp).fillMaxWidth().clip(PackShape(10.dp)), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                            if (tb != null) androidx.compose.foundation.Image(bitmap = tb.asImageBitmap(), contentDescription = t.label, modifier = Modifier.fillMaxWidth())
                                        }
                                        Text(t.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = if (on) accent else Color.White, modifier = Modifier.padding(top = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                    Tab.LYRICS -> Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                            OptionChip("Baris sekarang", false, { selected.clear(); selected.addAll(startPos until minOf(startPos + 3, lines.size)) })
                            OptionChip("Kosongkan", false, { selected.clear() })
                            Text("maks $MAX_LINES baris", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(start = 4.dp).align(androidx.compose.ui.Alignment.CenterVertically))
                        }
                        LyricLinePicker(
                            lines = texts,
                            orderOf = { i -> selected.sorted().indexOf(i) + 1 },
                            onTap = { i -> if (i in selected) selected.remove(i) else if (selected.size < MAX_LINES) selected.add(i) },
                            currentIndex = if (lyrics.synced) startPos else -1,
                            state = listState,
                            modifier = Modifier.heightIn(max = 300.dp)
                        )
                    }
                    Tab.STYLE -> Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipRow("Latar", LyricCard.Bg.entries, bg, { it.label }) { bg = it; scene = 0 }
                        ChipRow("Format", listOf(false, true), story, { if (it) "Story 9:16" else "Kotak" }) { story = it }
                        ChipRow("Sampul", listOf(true, false), showCover, { if (it) "Tampil" else "Sembunyi" }) { showCover = it }
                        if (bg == LyricCard.Bg.BLUR || bg == LyricCard.Bg.GLASS) {
                            LabeledSlider("Keburaman latar", pct(blur), blur, 0f..1f, { blur = it })
                            LabeledSlider("Kegelapan latar", pct(dim), dim, 0f..0.9f, { dim = it })
                        }
                        if (bg == LyricCard.Bg.GLASS) {
                            LabeledSlider("Kepekatan kaca", pct(glassOpacity), glassOpacity, 0f..1f, { glassOpacity = it })
                            LabeledSlider("Lengkung sudut", "${corner.toInt()}", corner, 0f..96f, { corner = it })
                        }
                        Text("Logo Aoto selalu tampil di poster.", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.45f))
                    }
                    Tab.TEXT -> Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipRow("Font", LyricCard.Font.entries, font, { it.label }) { font = it }
                        ChipRow("Tebal", listOf(false, true), bold, { if (it) "Tebal" else "Biasa" }) { bold = it }
                        ChipRow("Rata", LyricCard.Align.entries, align, { it.label }) { align = it }
                        LabeledSlider("Ukuran huruf", pct(textScale), textScale, 0.6f..1.4f, { textScale = it })
                        LabeledSlider("Jarak baris", pct(spacing - 0.14f), spacing, 0.9f..1.6f, { spacing = it })
                        LabeledSlider("Bayangan teks", pct(shadow), shadow, 0f..1f, { shadow = it })
                        ChipRow("Warna", LyricCard.Ink.entries, if (customHue == null) ink else null, { it.label }) { ink = it; customHue = null }
                        LabeledSlider("Warna sendiri", if (customHue == null) "Mati" else "${customHue!!.toInt()}°", customHue ?: 0f, 0f..360f, { customHue = it })
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        export { bmp ->
                            val ok = ShareImage.saveToGallery(context, bmp, "lirik")
                            android.widget.Toast.makeText(
                                context,
                                if (ok) "Tersimpan di galeri (Pictures/Aoto)" else "Gagal menyimpan. Coba Bagikan.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = preview != null && !busy,
                    modifier = Modifier.weight(1f)
                ) { Text(if (busy) "Memproses…" else "Simpan") }
                androidx.compose.material3.Button(
                    onClick = { export { bmp -> ShareImage.share(context, bmp, "lirik") } },
                    enabled = preview != null && !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Bagikan") }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun <T> ChipRow(label: String, items: List<T>, selected: T?, name: (T) -> String, onPick: (T) -> Unit) {
    Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(androidx.compose.foundation.rememberScrollState())
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.55f), modifier = Modifier.width(56.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { OptionChip(name(it), it == selected, { onPick(it) }) }
        }
    }
}

private fun Modifier.androidx_border(color: Color, thick: Boolean): Modifier =
    this.then(Modifier.border(if (thick) 2.dp else 1.dp, color, PackShape(16.dp)))
