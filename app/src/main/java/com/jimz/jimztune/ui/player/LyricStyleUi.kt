package com.jimz.jimztune.ui.player

import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.R
import com.jimz.jimztune.data.lyrics.LyricsPrefs
import com.jimz.jimztune.ui.components.bounceClick
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import com.jimz.jimztune.ui.theme.PackShape

/** Jenis huruf lirik. Berlaku di halaman lirik, Mode Lirik, karaoke, dan mode mobil. */
object LyricFonts {
    class Entry(val name: String, val family: FontFamily?)

    private fun tf(name: String, style: Int = Typeface.BOLD): FontFamily = FontFamily(Typeface.create(name, style))
    private fun res(vararg r: Int): FontFamily = FontFamily(r.map { Font(it, FontWeight.Normal) } + r.map { Font(it, FontWeight.Bold) })

    val ALL: List<Entry> by lazy {
        listOf(
            Entry("Bawaan", null),
            Entry("Serif", FontFamily.Serif),
            Entry("Mono", FontFamily.Monospace),
            Entry("Tulisan", FontFamily.Cursive),
            Entry("Ramping", tf("sans-serif-condensed")),
            Entry("Santai", tf("casual")),
            Entry("Bulat", tf("sans-serif-medium")),
            Entry("Poster", res(R.font.anton)),
            Entry("Tebal", res(R.font.archivo_black)),
            Entry("Komik", res(R.font.comic_regular, R.font.comic_bold)),
            Entry("Pixel", res(R.font.aoto_pixel)),
            Entry("Anon", res(R.font.anon_regular, R.font.anon_bold))
        )
    }

    fun family(id: Int): FontFamily? = ALL.getOrNull(id)?.family

    /** Untuk karaoke dan mode mobil: pilihan pengguna kalau ada, kalau belum memilih pakai warna aksen supaya tetap semarak. */
    fun vivid(prefs: LyricsPrefs, accent: Color): Color =
        if (prefs.customColor == 0 && prefs.highlight == 0) accent else highlight(prefs, accent)

    /** Warna isian lirik: pilihan bebas bila ada, kalau tidak, preset. */
    fun highlight(prefs: LyricsPrefs, accent: Color): Color =
        if (prefs.customColor != 0) Color(prefs.customColor) else when (prefs.highlight) {
            1 -> androidx.compose.ui.graphics.lerp(accent, Color.White, 0.35f)
            2 -> Color(0xFFFFE066)
            3 -> Color(0xFF8CF0C4)
            4 -> Color(0xFFFF8FB8)
            else -> Color.White
        }
}

private val SWATCHES = listOf(
    0xFFFFFFFF, 0xFFFFE066, 0xFF8CF0C4, 0xFFFF8FB8, 0xFF7DD3FC, 0xFFC4B5FD, 0xFFFFB347, 0xFFFF6B6B, 0xFFBEF264
)

/** Pratinjau langsung: baris aktif setengah terisi dengan jenis huruf, ukuran, warna, dan rata teks yang dipilih. */
@Composable
fun LyricPreviewCard(modifier: Modifier = Modifier) {
    val prefs = AppGraph.lyricsPrefs
    val accent = LocalCoverTheme.current.accent
    val hl = LyricFonts.highlight(prefs, accent)
    val fam = LyricFonts.family(prefs.fontId)
    val center = prefs.align == 1
    val ta = if (center) TextAlign.Center else TextAlign.Start
    val sz = 24f * prefs.sizeScale
    Column(
        modifier.fillMaxWidth().clip(PackShape(20.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), Color(0xFF14141C))))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text("Baris sebelumnya", color = Color.White.copy(alpha = 0.35f), fontFamily = fam, fontWeight = FontWeight.Bold, fontSize = (sz * 0.75f).sp, textAlign = ta, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = hl)) { append("Beginilah lirik ") }
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.4f))) { append("akan tampil") }
            },
            fontFamily = fam, fontWeight = FontWeight.Bold, fontSize = sz.sp, lineHeight = (sz * 1.25f).sp, textAlign = ta, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text("Baris berikutnya", color = Color.White.copy(alpha = 0.35f), fontFamily = fam, fontWeight = FontWeight.Bold, fontSize = (sz * 0.75f).sp, textAlign = ta, modifier = Modifier.fillMaxWidth())
    }
}

/** Penggeser ukuran dengan huruf A kecil dan besar di ujungnya dan titik di tiap tingkat. */
@Composable
fun LyricSizeSlider() {
    val prefs = AppGraph.lyricsPrefs
    val accent = LocalCoverTheme.current.accent
    val n = LyricsPrefs.SIZES.size
    var widthPx by remember { mutableFloatStateOf(1f) }
    fun pick(x: Float) { prefs.setSizeLevel(((x / widthPx) * (n - 1)).let { Math.round(it) }.coerceIn(0, n - 1)) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ukuran teks", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(listOf("Kecil", "Normal", "Besar", "Sangat besar")[prefs.sizeLevel.coerceIn(0, 3)], color = accent, fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("A", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.7f))
            Box(
                Modifier.weight(1f).height(40.dp).padding(horizontal = 14.dp)
                    .pointerInput(Unit) { detectTapGestures { pick(it.x) } }
                    .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> pick(c.position.x) } }
            ) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(40.dp)) {
                    widthPx = size.width
                    val y = size.height / 2
                    drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, y), Offset(size.width, y), 8.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                    val fx = size.width * prefs.sizeLevel / (n - 1).toFloat()
                    drawLine(accent, Offset(0f, y), Offset(fx, y), 8.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                    for (i in 0 until n) drawCircle(Color.White.copy(alpha = if (i <= prefs.sizeLevel) 0.9f else 0.3f), 3.dp.toPx(), Offset(size.width * i / (n - 1).toFloat(), y))
                    drawCircle(Color.White, 12.dp.toPx(), Offset(fx, y))
                    drawCircle(accent, 7.dp.toPx(), Offset(fx, y))
                }
            }
            Text("A", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
        }
    }
}

/** Kartu pilihan jenis huruf: tiap kartu memperlihatkan "Aa" dengan huruf aslinya. */
@Composable
fun LyricFontPicker() {
    val prefs = AppGraph.lyricsPrefs
    val accent = LocalCoverTheme.current.accent
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text("Jenis huruf", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LyricFonts.ALL.forEachIndexed { i, e ->
                val on = prefs.fontId == i
                Column(
                    Modifier.bounceClick { prefs.updateFont(i) }.width(76.dp).clip(PackShape(16.dp))
                        .background(if (on) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f))
                        .border(if (on) 2.dp else 1.dp, if (on) accent else Color.White.copy(alpha = 0.12f), PackShape(16.dp))
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Aa", fontFamily = e.family, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = Color.White)
                    Text(e.name, fontSize = 11.sp, color = Color.White.copy(alpha = if (on) 1f else 0.6f), maxLines = 1)
                }
            }
        }
    }
}

/** Pilihan warna isian: bulatan warna siap pakai ditambah penggeser corak untuk warna bebas. */
@Composable
fun LyricColorPicker() {
    val prefs = AppGraph.lyricsPrefs
    val accent = LocalCoverTheme.current.accent
    var hueW by remember { mutableFloatStateOf(1f) }
    val current = LyricFonts.highlight(prefs, accent)
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text("Warna isian", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Warna aksen mengikuti sampul lagu.
            Swatch(accent, prefs.customColor == 0 && prefs.highlight == 1, label = "Aksen") { prefs.updateCustomColor(0); prefs.updateHighlight(1) }
            SWATCHES.forEach { c ->
                val col = Color(c)
                Swatch(col, prefs.customColor == c.toInt()) { prefs.updateCustomColor(c.toInt()) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().height(28.dp).clip(CircleShape)
                .background(Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 0.65f, 1f) }))
                .pointerInput(Unit) { detectTapGestures { prefs.updateCustomColor(Color.hsv((it.x / hueW).coerceIn(0f, 1f) * 359f, 0.65f, 1f).toArgbInt()) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> prefs.updateCustomColor(Color.hsv((c.position.x / hueW).coerceIn(0f, 1f) * 359f, 0.65f, 1f).toArgbInt()) } }
                .onSizeChanged { hueW = it.width.toFloat().coerceAtLeast(1f) }
        )
        Text("Geser untuk warna bebas", fontSize = 11.sp, color = current.copy(alpha = 0.9f), modifier = Modifier.padding(top = 4.dp))
    }
}

private fun Color.toArgbInt(): Int = this.toArgb()

@Composable
private fun Swatch(c: Color, on: Boolean, label: String? = null, onClick: () -> Unit) {
    Box(
        Modifier.bounceClick { onClick() }.size(38.dp).clip(CircleShape).background(c)
            .border(if (on) 3.dp else 1.dp, if (on) Color.White else Color.White.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) { if (label != null) Text("A", color = Color.Black.copy(alpha = 0.55f), fontWeight = FontWeight.Black, fontSize = 15.sp) }
}
