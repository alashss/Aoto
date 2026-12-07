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
        else -> null
    }

    private val Def = FontFamily.Default
    private val MATERIAL = StylePack(0xFF141218, 0xFF211F26, 0xFF2B2930, 0xFFD0BCFF, 0xFFCCC2DC, 0xFFE6E0E9, 0xFFCAC4D0, 1.15f, false, Def, Def)
    private val TERMINAL get() = StylePack(0xFF000000, 0xFF03100A, 0xFF0A2216, 0xFF39FF7A, 0xFF1FAA55, 0xFFC8FFD8, 0xFF4FBF77, 0.1f, true, Anon, Anon)
    private val HAND get() = StylePack(0xFF1D1914, 0xFF2A241C, 0xFF3A3228, 0xFFFF8A5C, 0xFFF2D6A2, 0xFFF5E9D0, 0xFFB5A58A, 1.0f, false, Comic, Comic)
    private val CHROME get() = StylePack(0xFF0A0D14, 0xFF171B26, 0xFF262C3A, 0xFFC9D3E6, 0xFF8EA0BD, 0xFFF1F5FF, 0xFF9AA6BD, 1.6f, false, Archivo, Def)
    private val BAUHAUS get() = StylePack(0xFF111111, 0xFF1C1C1C, 0xFF2B2B2B, 0xFFF5C518, 0xFFE63B2E, 0xFFF7F1E1, 0xFFB0AA9A, 0f, false, Archivo, Def)
    private val PIXEL get() = StylePack(0xFF14102B, 0xFF1F1A3D, 0xFF2E2760, 0xFFFFD84A, 0xFF7CFFB2, 0xFFFFF6D5, 0xFFA9A0D8, 0f, true, Pixel, Pixel, 0.3f)
    private val AURORA = StylePack(0xFF06111A, 0xFF0E202C, 0xFF16384A, 0xFF34E8B0, 0xFFA78BFA, 0xFFEAFBF5, 0xFF8FB8AB, 1.4f, false, Def, Def)
    private val VAPOR get() = StylePack(0xFF12062B, 0xFF230B4A, 0xFF3A1170, 0xFFFF5FD2, 0xFF4FE3FF, 0xFFFFE6FA, 0xFFC79BE8, 0.5f, false, Anon, Def)
    private val MANGA get() = StylePack(0xFF0A0A0A, 0xFF151515, 0xFF242424, 0xFFFFFFFF, 0xFFBBBBBB, 0xFFFFFFFF, 0xFFA8A8A8, 0f, true, Anton, Comic)
}

val currentPack: StylePack? get() = Packs.of(AppTheme.uiStyle)

/** Pengganti RoundedCornerShape(n.dp): ikut skala sudut gaya aktif. */
fun PackShape(r: Dp): RoundedCornerShape = RoundedCornerShape(currentPack?.let { r * it.corner } ?: r)

/** Pengganti CircleShape: tetap bulat, atau jadi kotak di gaya bersudut (Pixel, Terminal, Manga). */
val PackCircle: RoundedCornerShape
    get() = currentPack?.takeIf { it.squareCircles }?.let { RoundedCornerShape((it.corner * 20f).dp) } ?: CircleShape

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
            val cell = 24.dp.toPx(); val d = 4.dp.toPx()
            var y = 0f
            while (y < size.height) {
                var x = 0f
                while (x < size.width) { drawRect(Color.White.copy(alpha = 0.06f), Offset(x, y), Size(d, d)); x += cell }
                y += cell
            }
            drawRect(Brush.verticalGradient(listOf(ac.copy(alpha = 0.10f), Color.Transparent), endY = size.height * 0.3f))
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
            val cell = 11.dp.toPx(); val reach = w * 0.75f
            var y = 0f
            while (y < h * 0.45f) {
                var x = w
                while (x > w - reach) {
                    val d = hypot(w - x, y) / reach
                    val r = (1f - d) * cell * 0.42f
                    if (r > 0.6f) drawCircle(Color.White.copy(alpha = 0.10f), r, Offset(x, y))
                    x -= cell
                }
                y += cell
            }
        }
        else -> base
    }
}
