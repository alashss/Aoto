package com.jimz.jimztune.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Permukaan kartu sesuai gaya pilihan (Setelan -> Tampilan). Satu-satunya tempat yang menentukan tampilan kartu,
 * jadi mengganti gaya langsung mengubah semua kartu yang memakainya.
 * Urutan pemakaian: `.cardSurface(shape).clip(shape)` (bayangan harus digambar sebelum dipotong).
 */
fun Modifier.cardSurface(shape: Shape, style: UiStyle = AppTheme.uiStyle): Modifier {
    val accent = AppTheme.colors.accent
    val high = AppTheme.colors.surfaceHigh
    val surface = AppTheme.colors.surface
    return when (style) {
        UiStyle.GLASS -> this.realGlass(shape, accent)

        UiStyle.LIQUID -> this.liquidGlass(shape, accent)

        UiStyle.FROSTED -> this
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.05f))),
                shape
            )
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.05f))),
                shape
            )

        UiStyle.FLAT -> this.background(high, shape)

        UiStyle.SOFT -> this
            .shadow(8.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
            .background(Brush.verticalGradient(listOf(lerp(high, Color.White, 0.04f), surface)), shape)
            .border(1.dp, Color.White.copy(alpha = 0.04f), shape)

        UiStyle.OUTLINE -> this
            .border(1.2.dp, accent.copy(alpha = 0.50f), shape)

        UiStyle.NEON -> this
            .shadow(10.dp, shape, clip = false, ambientColor = accent, spotColor = accent)
            .background(accent.copy(alpha = 0.07f), shape)
            .border(1.3.dp, accent.copy(alpha = 0.85f), shape)

        UiStyle.TINT -> this
            .background(
                Brush.linearGradient(listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.05f))),
                shape
            )
            .border(1.dp, accent.copy(alpha = 0.28f), shape)

        UiStyle.MINIMAL -> this
            .background(Color.White.copy(alpha = 0.025f), shape)

        UiStyle.MATERIAL -> this.materialYouCard(shape, accent, surface)
        UiStyle.TERMINAL -> this.terminalCard(shape)
        UiStyle.HAND -> this.handDrawnCard(shape, high)
        UiStyle.CHROME -> this.chromeCard(shape)
        UiStyle.BAUHAUS -> this.bauhausCard(shape, high)
        UiStyle.PIXEL -> this.pixelCard(packShapeFor(UiStyle.PIXEL, 16.dp) ?: shape, accent, high)
        UiStyle.AURORA -> this.auroraCard(shape)
        UiStyle.VAPOR -> this.vaporCard(shape)
        UiStyle.MANGA -> this.mangaCard(packShapeFor(UiStyle.MANGA, 20.dp) ?: shape)
        UiStyle.BLOCK -> this.blockCard(packShapeFor(UiStyle.BLOCK, 16.dp) ?: shape, high)
        UiStyle.DEEPSEA -> this.seaCard(shape)
        UiStyle.DUSK -> this.duskCard(shape)
        UiStyle.SPACE -> this.spaceCard(shape)
    }
}

/**
 * Kaca sungguhan: tebal, bening, dan memantulkan cahaya. Bukan sekadar buram.
 *  - badan tembus pandang dengan sedikit rona aksen dan gradasi diagonal (sisi kena cahaya lebih terang),
 *  - kilap lengkung (specular) di sudut kiri atas dan pantulan lembut di kanan bawah,
 *  - tepi bercahaya: terang di sisi yang menghadap cahaya, redup di sisi lain, plus garis dalam tipis
 *    yang memberi kesan ketebalan kaca.
 */
fun Modifier.realGlass(shape: Shape, accent: Color): Modifier =
    if (Packs.of(AppTheme.uiStyle) != null) this.cardSurface(shape) else this
    .background(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.20f),
            0.45f to lerp(Color.White, accent, 0.25f).copy(alpha = 0.05f),
            1f to Color.White.copy(alpha = 0.12f)
        ),
        shape
    )
    .drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = outlineToPath(outline)
        val w = size.width
        val h = size.height
        val r = maxOf(w, h)
        clipPath(path) {
            // kilap utama di kiri atas
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(w * 0.12f, -h * 0.05f),
                    radius = r * 0.75f
                )
            )
            // pantulan balik di kanan bawah
            drawRect(
                Brush.radialGradient(
                    listOf(lerp(Color.White, accent, 0.4f).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.95f, h * 1.05f),
                    radius = r * 0.6f
                )
            )
            // pita cahaya tipis memotong diagonal
            drawRect(
                Brush.linearGradient(
                    0f to Color.Transparent,
                    0.38f to Color.Transparent,
                    0.47f to Color.White.copy(alpha = 0.07f),
                    0.56f to Color.Transparent,
                    1f to Color.Transparent,
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
            // garis dalam: ketebalan kaca
            drawPath(
                path,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.Transparent, Color.White.copy(alpha = 0.10f)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
            )
        }
    }
    .border(
        1.dp,
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.85f),
            0.35f to Color.White.copy(alpha = 0.14f),
            0.65f to Color.White.copy(alpha = 0.06f),
            1f to Color.White.copy(alpha = 0.50f),
            start = Offset.Zero,
            end = Offset.Infinite
        ),
        shape
    )

/**
 * Liquid Glass: lebih bening daripada [realGlass], seperti tetesan kaca yang tebal.
 *  - badan hampir tak berwarna (isi di belakangnya tetap kelihatan),
 *  - lekuk cahaya tebal di separuh atas dan bayangan dalam yang halus di dasar (kesan cembung),
 *  - tepi berpendar: putih di sisi yang kena cahaya, sedikit sian di kanan atas dan magenta di kiri bawah
 *    (pecahan warna seperti kaca sungguhan), plus garis dalam tipis.
 */
fun Modifier.liquidGlass(shape: Shape, accent: Color): Modifier {
    if (Packs.of(AppTheme.uiStyle) != null) return this.cardSurface(shape)
    val refl = GlassStyle.reflection
    val rim = GlassStyle.rim
    val refr = GlassStyle.refraction
    val sh = GlassStyle.shadow
    return this
        .then(
            if (sh > 0.05f) Modifier.shadow(
                (9.dp * sh), shape, clip = false,
                ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.55f)
            ) else Modifier
        )
        .background(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.13f),
                0.5f to Color.White.copy(alpha = 0.05f),
                1f to lerp(Color.White, accent, 0.35f).copy(alpha = 0.10f)
            ),
            shape
        )
        .drawBehind {
            val path = outlineToPath(shape.createOutline(size, layoutDirection, this))
            val w = size.width
            val h = size.height
            clipPath(path) {
                // lekuk cahaya atas (pantulan)
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = (0.30f * refl).coerceAtMost(0.6f)),
                        0.28f to Color.White.copy(alpha = (0.07f * refl).coerceAtMost(0.2f)),
                        0.5f to Color.Transparent,
                        startY = 0f, endY = h
                    )
                )
                // bayangan dalam di dasar
                drawRect(
                    Brush.verticalGradient(
                        0.6f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.18f),
                        startY = 0f, endY = h
                    )
                )
                // kilau titik kiri atas
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = (0.16f * refl).coerceAtMost(0.4f)), Color.Transparent),
                        center = Offset(w * 0.5f, 0f),
                        radius = maxOf(w * 0.6f, h)
                    )
                )
                // pembiasan: pinggiran warna di dalam tepi (sian kanan atas, magenta kiri bawah)
                drawPath(
                    path,
                    Brush.linearGradient(
                        0f to Color.Transparent,
                        0.25f to Color(0xFF7FE8FF).copy(alpha = (0.22f * refr).coerceAtMost(0.55f)),
                        0.5f to Color.Transparent,
                        0.78f to Color(0xFFFF9CEB).copy(alpha = (0.22f * refr).coerceAtMost(0.55f)),
                        1f to Color.Transparent,
                        start = Offset(w, 0f), end = Offset(0f, h)
                    ),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = (3f + 3f * refr).dp.toPx())
                )
            }
        }
        .border(
            (0.8f + 0.6f * rim.coerceAtMost(1.5f)).dp,
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = (0.50f * rim).coerceAtMost(1f)),
                0.5f to Color.White.copy(alpha = (0.14f * rim).coerceAtMost(1f)),
                1f to Color.White.copy(alpha = (0.26f * rim).coerceAtMost(1f))
            ),
            shape
        )
}

/** Latar utama aplikasi sesuai pilihan "Latar aplikasi". [cover] dipakai kalau pilihannya "Ikuti lagu". */
@Composable
fun Modifier.appBackground(cover: CoverTheme): Modifier {
    val c = AppTheme.colors
    currentPack?.let { return this.packBackground(AppTheme.uiStyle) }
    return when (AppTheme.bgFx) {
        BgFx.COVER -> this.background(
            Brush.verticalGradient(
                0f to cover.top,
                0.40f to cover.mid,
                0.75f to cover.bottom,
                1f to c.background
            )
        )

        BgFx.SOLID -> this.background(c.background)

        BgFx.OCEAN -> this.oceanBackground(c.accent)

        BgFx.GRADIENT -> this.background(
            Brush.verticalGradient(
                0f to lerp(c.background, c.accent, 0.28f),
                0.45f to lerp(c.background, c.accent, 0.09f),
                1f to c.background
            )
        )

        BgFx.DUO -> this.background(
            Brush.linearGradient(
                0f to lerp(c.background, c.accent, 0.30f),
                0.55f to c.background,
                1f to lerp(c.background, c.accentSoft, 0.24f)
            )
        )

        BgFx.AURORA ->
            if (AppTheme.saver) this.background(
                Brush.verticalGradient(
                    0f to lerp(c.background, c.accent, 0.20f),
                    0.45f to lerp(c.background, c.accent, 0.06f),
                    1f to c.background
                )
            ) else this.background(c.background).aurora(c.accent, c.accentSoft)
    }
}

/** Dua gumpalan cahaya yang bergerak pelan. Hanya menggambar ulang (tidak menyusun ulang) tiap frame. */
@Composable
private fun Modifier.aurora(a: Color, b: Color): Modifier {
    val t = rememberInfiniteTransition(label = "aurora")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(22_000, easing = LinearEasing), RepeatMode.Restart),
        label = "auroraPhase"
    )
    return this.drawBehind {
        val w = size.width
        val h = size.height
        val r = (w * 0.95f).coerceAtLeast(1f)
        val ang = p * 2f * PI.toFloat()
        val c1 = Offset(w * (0.25f + 0.22f * sin(ang)), h * (0.16f + 0.08f * cos(ang)))
        val c2 = Offset(w * (0.80f - 0.20f * cos(ang)), h * (0.55f + 0.10f * sin(ang)))
        drawCircle(Brush.radialGradient(listOf(a.copy(alpha = 0.38f), Color.Transparent), center = c1, radius = r), radius = r, center = c1)
        drawCircle(Brush.radialGradient(listOf(b.copy(alpha = 0.26f), Color.Transparent), center = c2, radius = r), radius = r, center = c2)
    }
}

/** Latar Samudra: gradasi teal-biru gelap dengan tiga gumpalan cahaya yang melayang pelan (kaca jadi tampak hidup). */
@Composable
fun Modifier.oceanBackground(accent: Color): Modifier {
    val base = Brush.verticalGradient(
        0f to Color(0xFF062E3A),
        0.45f to Color(0xFF0A2A4A),
        1f to Color(0xFF050D1E)
    )
    if (AppTheme.saver) return this.background(base)
    val inf = rememberInfiniteTransition(label = "ocean")
    val t by inf.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart), label = "oceanT")
    return this.background(base).drawBehind {
        val w = size.width; val h = size.height
        fun orb(cx: Float, cy: Float, r: Float, col: Color) = drawRect(
            Brush.radialGradient(listOf(col, Color.Transparent), center = Offset(cx, cy), radius = r)
        )
        orb(w * (0.20f + 0.10f * sin(t)), h * (0.18f + 0.05f * cos(t)), w * 0.75f, Color(0xFF14B8A6).copy(alpha = 0.32f))
        orb(w * (0.85f + 0.08f * cos(t)), h * (0.45f + 0.06f * sin(t)), w * 0.80f, Color(0xFF2563EB).copy(alpha = 0.30f))
        orb(w * (0.30f + 0.12f * sin(t + 2f)), h * (0.86f + 0.04f * cos(t)), w * 0.85f, lerp(Color(0xFF7C3AED), accent, 0.3f).copy(alpha = 0.22f))
    }
}

/** Kaca ringan untuk daftar/gelembung chat (tanpa bayangan, murah digambar): isi bening bergradasi + tepi tipis. [tint] mewarnai kaca. */
fun Modifier.glassLite(shape: Shape, tint: Color? = null): Modifier {
    if (Packs.of(AppTheme.uiStyle) != null) return this.cardSurface(shape)
    val rim = GlassStyle.rim
    return this
        .background(
            Brush.verticalGradient(
                listOf(
                    (tint ?: Color.White).copy(alpha = if (tint != null) 0.30f else 0.12f),
                    (tint ?: Color.White).copy(alpha = if (tint != null) 0.16f else 0.05f)
                )
            ),
            shape
        )
        .border(
            1.dp,
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = (0.40f * rim).coerceAtMost(1f)),
                1f to Color.White.copy(alpha = (0.12f * rim).coerceAtMost(1f))
            ),
            shape
        )
}
