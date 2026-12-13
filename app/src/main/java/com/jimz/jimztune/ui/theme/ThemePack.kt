package com.jimz.jimztune.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.R
import kotlin.math.hypot

/**
 * Paket gaya: gaya UI bergaya (Pixel, Terminal, dst) mengganti seluruh tampilan sekaligus: warna, font, bentuk sudut,
 * bentuk tombol, dan pola latar. Gaya kaca/flat lama tidak punya paket (null) dan tetap memakai tema pilihan user.
 */
class StylePack(
    val bg: Long, val surface: Long, val high: Long, val accent: Long, val soft: Long,
    val ink: Long, val inkDim: Long,
    /** Skala sudut: 0 = siku-siku. */
    val corner: Float,
    /** Tombol bulat/avatar ikut jadi kotak. */
    val squareCircles: Boolean,
    val head: FontFamily, val body: FontFamily,
    val tracking: Float = 0f
)

private fun single(res: Int): FontFamily = FontFamily(
    listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black)
        .map { Font(res, it) }
)
private val Pixel by lazy { single(R.font.aoto_pixel) }
private val Anon by lazy { FontFamily(Font(R.font.anon_regular, FontWeight.Normal), Font(R.font.anon_regular, FontWeight.Medium), Font(R.font.anon_bold, FontWeight.SemiBold), Font(R.font.anon_bold, FontWeight.Bold), Font(R.font.anon_bold, FontWeight.Black)) }
private val Comic by lazy { FontFamily(Font(R.font.comic_regular, FontWeight.Normal), Font(R.font.comic_regular, FontWeight.Medium), Font(R.font.comic_bold, FontWeight.SemiBold), Font(R.font.comic_bold, FontWeight.Bold), Font(R.font.comic_bold, FontWeight.Black)) }
private val Archivo by lazy { single(R.font.archivo_black) }
private val Anton by lazy { single(R.font.anton) }

object Packs {
    fun of(s: UiStyle): StylePack? = when (s) {
        UiStyle.MATERIAL -> MATERIAL
        UiStyle.TERMINAL -> TERMINAL
        UiStyle.HAND -> HAND
        UiStyle.CHROME -> CHROME
        UiStyle.BAUHAUS -> BAUHAUS
        UiStyle.PIXEL -> PIXEL
        UiStyle.AURORA -> AURORA
        UiStyle.VAPOR -> VAPOR
        UiStyle.MANGA -> MANGA
        UiStyle.BLOCK -> BLOCK
        UiStyle.DEEPSEA -> DEEPSEA
        UiStyle.DUSK -> DUSK
        UiStyle.SPACE -> SPACE
        else -> null
    }

    private val Def = FontFamily.Default
    private val MATERIAL = StylePack(0xFF141218, 0xFF211F26, 0xFF2B2930, 0xFFD0BCFF, 0xFFCCC2DC, 0xFFE6E0E9, 0xFFCAC4D0, 1.15f, false, Def, Def)
    private val TERMINAL get() = StylePack(0xFF000000, 0xFF03100A, 0xFF0A2216, 0xFF39FF7A, 0xFF1FAA55, 0xFFC8FFD8, 0xFF4FBF77, 0.1f, true, Anon, Anon)
    private val HAND get() = StylePack(0xFF1D1914, 0xFF2A241C, 0xFF3A3228, 0xFFFF8A5C, 0xFFF2D6A2, 0xFFF5E9D0, 0xFFB5A58A, 1.0f, false, Comic, Comic)
    private val CHROME get() = StylePack(0xFF0A0D14, 0xFF171B26, 0xFF262C3A, 0xFFC9D3E6, 0xFF8EA0BD, 0xFFF1F5FF, 0xFF9AA6BD, 1.6f, false, Archivo, Def)
    private val BAUHAUS get() = StylePack(0xFF111111, 0xFF1C1C1C, 0xFF2B2B2B, 0xFFF5C518, 0xFFE63B2E, 0xFFF7F1E1, 0xFFB0AA9A, 0f, false, Archivo, Def)
    // Palet Sweetie-16 (16 warna terindeks, tanpa gradasi): navy gelap, biru-abu, kuning madu, sian, hijau daun.
    private val PIXEL get() = StylePack(0xFF1A1C2C, 0xFF262B44, 0xFF333C57, 0xFFFFCD75, 0xFF73EFF7, 0xFFF4F4F4, 0xFF94B0C2, 0f, true, Pixel, Pixel, 0.3f)
    private val AURORA = StylePack(0xFF06111A, 0xFF0E202C, 0xFF16384A, 0xFF34E8B0, 0xFFA78BFA, 0xFFEAFBF5, 0xFF8FB8AB, 1.4f, false, Def, Def)
    private val VAPOR get() = StylePack(0xFF12062B, 0xFF230B4A, 0xFF3A1170, 0xFFFF5FD2, 0xFF4FE3FF, 0xFFFFE6FA, 0xFFC79BE8, 0.5f, false, Anon, Def)
    // Hitam-putih tinta dengan satu warna aksen merah, ala halaman manga yang dinegatifkan.
    private val BLOCK get() = StylePack(0xFF0B1730, 0xFF2B2118, 0xFF3A2D20, 0xFF7BD34A, 0xFFE0B25C, 0xFFF4F1E6, 0xFFB8AD94, 0f, true, Pixel, Pixel, 0.3f)
    private val DEEPSEA get() = StylePack(0xFF03131F, 0xFF0A2B40, 0xFF0F4C6B, 0xFF34E8D0, 0xFFFFB454, 0xFFE6FBFF, 0xFF8FBFCC, 1.3f, false, Def, Def)
    private val DUSK get() = StylePack(0xFF1B1030, 0xFF2D1752, 0xFF3F2070, 0xFFFFB38A, 0xFFFF6FB5, 0xFFFFF1E6, 0xFFD2B5D8, 1.4f, false, Def, Def)
    private val SPACE get() = StylePack(0xFF04040C, 0xFF0C0F24, 0xFF161B3A, 0xFFA5B4FF, 0xFFFFB454, 0xFFEEF0FF, 0xFF8E95C2, 1.0f, false, Anon, Def, 0.2f)
    private val MANGA get() = StylePack(0xFF0A0A0A, 0xFF141414, 0xFF1F1F1F, 0xFFFF3B3B, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFB5B5B5, 0f, true, Anton, Def, 0.4f)
}

val currentPack: StylePack? get() = Packs.of(AppTheme.uiStyle)

/** Pengganti RoundedCornerShape(n.dp): ikut skala sudut gaya aktif. */
fun PackShape(r: Dp): androidx.compose.ui.graphics.Shape = packShapeFor(AppTheme.uiStyle, r) ?: RoundedCornerShape(currentPack?.let { r * it.corner } ?: r)

/** Pengganti CircleShape: tetap bulat, atau jadi kotak di gaya bersudut (Pixel, Terminal, Manga). */
val PackCircle: androidx.compose.ui.graphics.Shape
    get() = when (AppTheme.uiStyle) {
        UiStyle.PIXEL -> PixelShape(3.dp)
        UiStyle.MANGA -> packShapeFor(UiStyle.MANGA, 20.dp)!!
        else -> currentPack?.takeIf { it.squareCircles }?.let { RoundedCornerShape((it.corner * 20f).dp) } ?: CircleShape
    }

fun packTypography(p: StylePack): Typography = JimzTypography.run {
    val ls = p.tracking.sp
    fun s(t: androidx.compose.ui.text.TextStyle, f: FontFamily) = t.copy(fontFamily = f, letterSpacing = if (p.tracking != 0f) ls else t.letterSpacing)
    copy(
        displayLarge = s(displayLarge, p.head), displayMedium = s(displayMedium, p.head), displaySmall = s(displaySmall, p.head),
        headlineLarge = s(headlineLarge, p.head), headlineMedium = s(headlineMedium, p.head), headlineSmall = s(headlineSmall, p.head),
        titleLarge = s(titleLarge, p.head), titleMedium = s(titleMedium, p.head), titleSmall = s(titleSmall, p.head),
        bodyLarge = s(bodyLarge, p.body), bodyMedium = s(bodyMedium, p.body), bodySmall = s(bodySmall, p.body),
        labelLarge = s(labelLarge, p.head), labelMedium = s(labelMedium, p.body), labelSmall = s(labelSmall, p.body)
    )
}

/** Latar halaman khas tiap gaya (menggantikan pilihan "Latar aplikasi" selama gaya ini aktif). */
fun Modifier.packBackground(style: UiStyle): Modifier {
    val p = Packs.of(style) ?: return this
    val bg = Color(p.bg); val ac = Color(p.accent); val sf = Color(p.soft)
    val base = this.background(bg)
    return when (style) {
        UiStyle.MATERIAL -> base.drawBehind {
            drawRect(Brush.radialGradient(listOf(ac.copy(alpha = 0.16f), Color.Transparent), center = Offset(size.width * 0.15f, size.height * 0.05f), radius = size.width))
        }
        UiStyle.TERMINAL -> base.drawBehind {
            drawRect(Brush.radialGradient(listOf(ac.copy(alpha = 0.10f), Color.Transparent), center = Offset(size.width / 2, 0f), radius = size.width))
            val step = 4.dp.toPx(); var y = 0f
            while (y < size.height) { drawRect(ac.copy(alpha = 0.045f), Offset(0f, y), Size(size.width, 1.dp.toPx())); y += step }
        }
        UiStyle.HAND -> base.drawBehind {
            val step = 30.dp.toPx(); var y = step * 1.5f
            while (y < size.height) { drawRect(Color.White.copy(alpha = 0.05f), Offset(0f, y), Size(size.width, 1.dp.toPx())); y += step }
            drawRect(Color(0xFFFF6B6B).copy(alpha = 0.16f), Offset(36.dp.toPx(), 0f), Size(1.5f.dp.toPx(), size.height))
        }
        UiStyle.CHROME -> this.background(Brush.verticalGradient(listOf(Color(0xFF0A0D14), Color(0xFF1B2130), Color(0xFF0A0D14)))).drawBehind {
            val w = size.width; val h = size.height
            val path = Path().apply { moveTo(w * 0.35f, 0f); lineTo(w * 0.62f, 0f); lineTo(w * 0.15f, h); lineTo(w * -0.12f, h); close() }
            drawPath(path, Color.White.copy(alpha = 0.04f))
        }
        UiStyle.BAUHAUS -> base.drawBehind {
            val w = size.width; val h = size.height
            drawCircle(Color(0xFFE63B2E).copy(alpha = 0.20f), radius = w * 0.34f, center = Offset(w * 0.92f, h * 0.10f))
            drawRect(ac.copy(alpha = 0.14f), Offset(-w * 0.05f, h * 0.62f), Size(w * 0.32f, w * 0.32f))
            val tri = Path().apply { moveTo(w * 0.70f, h); lineTo(w * 1.02f, h * 0.70f); lineTo(w * 1.02f, h); close() }
            drawPath(tri, Color(0xFF1E46AA).copy(alpha = 0.28f))
        }
        UiStyle.PIXEL -> base.drawBehind {
            val w = size.width; val h = size.height
            val px = 4.dp.toPx()
            // Langit bertingkat (pita solid, tanpa gradasi halus) dengan baris dither di tiap batas.
            val sky = listOf(0xFF29366F, 0xFF222A58, 0xFF1D2342)
            sky.forEachIndexed { i, c ->
                val y0 = i * 46.dp.toPx(); val hh = 46.dp.toPx()
                drawRect(Color(c).copy(alpha = 0.55f), Offset(0f, y0), Size(w, hh))
                var x = 0f; var k = 0
                while (x < w) { drawRect(Color(c).copy(alpha = 0.55f), Offset(x, y0 + hh), Size(px, px)); if (k % 2 == 0) drawRect(Color(c).copy(alpha = 0.55f), Offset(x + px, y0 + hh + px), Size(px, px)); x += px * 2; k++ }
            }
            // Bintang: titik tunggal dan bentuk plus, posisi tetap.
            var seed = 11L
            fun rnd(): Float { seed = (seed * 1103515245L + 12345L) and 0x7fffffffL; return (seed % 10000L) / 10000f }
            repeat(34) { i ->
                val x = (rnd() * (w / px)).toInt() * px; val y = (rnd() * (h * 0.75f / px)).toInt() * px
                val a = 0.25f + 0.45f * rnd()
                drawRect(Color.White.copy(alpha = a), Offset(x, y), Size(px, px))
                if (i % 4 == 0) {
                    drawRect(Color.White.copy(alpha = a * 0.7f), Offset(x - px, y), Size(px, px)); drawRect(Color.White.copy(alpha = a * 0.7f), Offset(x + px, y), Size(px, px))
                    drawRect(Color.White.copy(alpha = a * 0.7f), Offset(x, y - px), Size(px, px)); drawRect(Color.White.copy(alpha = a * 0.7f), Offset(x, y + px), Size(px, px))
                }
            }
            // Siluet kota di dasar layar.
            var x = 0f
            while (x < w) {
                val bw = (3 + (rnd() * 4).toInt()) * px; val bh = (3 + (rnd() * 9).toInt()) * px
                drawRect(Color(0xFF333C57).copy(alpha = 0.30f), Offset(x, h - bh), Size(bw, bh))
                var wy = h - bh + px * 2
                while (wy < h - px * 2) { if (rnd() > 0.55f) drawRect(ac.copy(alpha = 0.28f), Offset(x + px, wy), Size(px, px)); wy += px * 3 }
                x += bw + px
            }
        }
        UiStyle.AURORA -> base.drawBehind {
            val w = size.width; val h = size.height
            fun blob(c: Offset, r: Float, col: Color) = drawRect(Brush.radialGradient(listOf(col, Color.Transparent), center = c, radius = r))
            blob(Offset(w * 0.2f, h * 0.12f), w * 0.95f, ac.copy(alpha = 0.34f))
            blob(Offset(w * 0.9f, h * 0.45f), w * 0.9f, sf.copy(alpha = 0.30f))
            blob(Offset(w * 0.3f, h * 0.92f), w * 0.95f, Color(0xFF3B82F6).copy(alpha = 0.24f))
        }
        UiStyle.VAPOR -> this.background(Brush.verticalGradient(0f to Color(0xFF12062B), 0.6f to Color(0xFF2A0B52), 1f to Color(0xFF5A1480))).drawBehind {
            val w = size.width; val h = size.height; val hz = h * 0.72f
            drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFE066), Color(0xFFFF5FD2)), startY = hz - w * 0.3f, endY = hz), radius = w * 0.26f, center = Offset(w / 2, hz - w * 0.08f), alpha = 0.30f)
            drawRect(Color(0xFF12062B), Offset(0f, hz), Size(w, h - hz))
            val line = ac.copy(alpha = 0.30f); val st = 1.dp.toPx()
            var k = 1f; var y = hz
            while (y < h) { drawRect(line, Offset(0f, y), Size(w, st)); y += (3.dp.toPx() * k); k *= 1.35f }
            for (i in -8..8) drawLine(sf.copy(alpha = 0.22f), Offset(w / 2 + i * w * 0.02f, hz), Offset(w / 2 + i * w * 0.30f, h), st)
        }
        UiStyle.MANGA -> base.drawBehind {
            val w = size.width; val h = size.height
            // Garis kecepatan memancar dari pojok kanan atas ke seluruh halaman.
            val fx = Offset(w * 0.96f, h * 0.04f)
            var seed = 7L
            fun rnd(): Float { seed = (seed * 1103515245L + 12345L) and 0x7fffffffL; return (seed % 10000L) / 10000f }
            repeat(86) {
                val ang = Math.toRadians(88.0 + rnd() * 120.0)
                val r0 = w * (0.20f + rnd() * 0.25f)
                val r1 = r0 + w * (0.35f + rnd() * 1.2f)
                drawLine(
                    Color.White.copy(alpha = 0.035f + 0.08f * rnd()),
                    Offset(fx.x + (Math.cos(ang) * r0).toFloat(), fx.y + (Math.sin(ang) * r0).toFloat()),
                    Offset(fx.x + (Math.cos(ang) * r1).toFloat(), fx.y + (Math.sin(ang) * r1).toFloat()),
                    (0.6f + rnd() * 1.8f).dp.toPx()
                )
            }
            // Screentone besar di kiri bawah, makin kecil ke tengah.
            val cell = 12.dp.toPx(); val reach = w * 0.8f
            var y = h
            while (y > h * 0.55f) {
                var x = 0f
                while (x < reach) {
                    val d = hypot(x, h - y) / reach
                    val r = (1f - d) * cell * 0.40f
                    if (r > 0.6f) drawCircle(Color.White.copy(alpha = 0.09f), r, Offset(x, y))
                    x += cell
                }
                y -= cell
            }
        }
        UiStyle.BLOCK -> this.blockBackground(bg, ac)
        UiStyle.DEEPSEA -> this.deepSeaBackground(ac)
        UiStyle.DUSK -> this.duskBackground()
        UiStyle.SPACE -> this.spaceBackground(ac, sf)
        else -> base
    }
}
