package com.jimz.jimztune.desktop

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// ===================================================================== GAMBAR SAMPUL

/** Unduh + decode sampul lewat Skia (JPEG/PNG/WebP), cache LRU +-200 entri, dan cadangan URL thumbnail YouTube. */
internal object CoverImages {
    private val cache = object : LinkedHashMap<String, ImageBitmap>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > 200
    }
    private val failedAt = HashMap<String, Long>()
    private val idRegex = Regex("/vi(?:_webp)?/([^/?]+)/")

    fun peek(url: String): ImageBitmap? = synchronized(cache) { cache[url] }

    private fun decode(b: ByteArray): ImageBitmap? = try {
        org.jetbrains.skia.Image.makeFromEncoded(b).toComposeImageBitmap()
    } catch (_: Throwable) { null }

    suspend fun load(url: String): ImageBitmap? {
        if (url.isBlank()) return null
        peek(url)?.let { return it }
        val last = synchronized(failedAt) { failedAt[url] }
        if (last != null && System.currentTimeMillis() - last < 60_000L) return null
        val tries = ArrayList<String>()
        tries.add(url)
        val id = idRegex.find(url)?.groupValues?.get(1)
        if (id != null) {
            for (n in listOf("mqdefault", "hqdefault")) {
                val u = "https://i.ytimg.com/vi/$id/$n.jpg"
                if (u != url) tries.add(u)
            }
        }
        for (u in tries) {
            val bmp = withContext(Dispatchers.IO) { Net.imageBytes(u)?.let { decode(it) } }
            if (bmp != null) { synchronized(cache) { cache[url] = bmp }; return bmp }
        }
        synchronized(failedAt) { failedAt[url] = System.currentTimeMillis() }
        return null
    }
}

/** Kotak sampul dengan bentuk bebas; placeholder gradien + ikon nada sebelum termuat. */
@Composable
internal fun CoverBox(url: String, modifier: Modifier, shape: Shape, iconSize: Dp = 28.dp, placeholder: Boolean = true) {
    val img by produceState<ImageBitmap?>(CoverImages.peek(url), url) { if (value == null) value = CoverImages.load(url) }
    val base = if (placeholder) Modifier.background(Brush.linearGradient(listOf(Color(0xFF2B3676), Color(0xFF131938)))) else Modifier
    Box(modifier.clip(shape).then(base), contentAlignment = Alignment.Center) {
        Crossfade(img, Modifier.fillMaxSize(), tween(260)) { b ->
            if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else if (placeholder) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MusicNote, null, tint = Color(0x66FFFFFF), modifier = Modifier.size(iconSize))
            }
        }
    }
}

@Composable
internal fun Cover(url: String, size: Dp, circle: Boolean = false, corner: Dp = 10.dp) {
    CoverBox(url, Modifier.size(size), if (circle) CircleShape else RoundedCornerShape(corner), iconSize = size * 0.4f, placeholder = !circle)
}

// ===================================================================== TEMA DINAMIS

/** Warna aksen + dua warna gradien latar, diambil dari sampul lagu yang sedang diputar. */
internal object CoverTheme {
    val defaultAccent = Color(0xFF6C93FF)
    val defaultBg1 = Color(0xFF162053)
    val defaultBg2 = Color(0xFF0C1030)

    var accent by mutableStateOf(defaultAccent)
    var bg1 by mutableStateOf(defaultBg1)
    var bg2 by mutableStateOf(defaultBg2)

    private fun hsv(r: Float, g: Float, b: Float): FloatArray {
        val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = mx - mn
        val seg = when {
            d == 0f -> 0f
            mx == r -> ((g - b) / d) % 6f
            mx == g -> (b - r) / d + 2f
            else -> (r - g) / d + 4f
        }
        var h = seg * 60f
        if (h < 0f) h += 360f
        return floatArrayOf(h, if (mx == 0f) 0f else d / mx, mx)
    }

    private fun fromHsv(h: Float, s: Float, v: Float): Color {
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val sector = (h / 60f).toInt().coerceIn(0, 5)
        val rgb = when (sector) {
            0 -> floatArrayOf(c, x, 0f)
            1 -> floatArrayOf(x, c, 0f)
            2 -> floatArrayOf(0f, c, x)
            3 -> floatArrayOf(0f, x, c)
            4 -> floatArrayOf(x, 0f, c)
            else -> floatArrayOf(c, 0f, x)
        }
        return Color(rgb[0] + m, rgb[1] + m, rgb[2] + m)
    }

    /** Hitung (aksen, latar1, latar2) dari bitmap: rata-rata piksel berbobot saturasi. */
    fun compute(bmp: ImageBitmap): Triple<Color, Color, Color> {
        try {
            val w = bmp.width; val h = bmp.height
            if (w <= 0 || h <= 0) return Triple(defaultAccent, defaultBg1, defaultBg2)
            val px = IntArray(w * h)
            bmp.readPixels(px)
            val step = max(1, (w * h) / 5000)
            var sr = 0.0; var sg = 0.0; var sb = 0.0; var sw = 0.0
            var i = 0
            while (i < px.size) {
                val p = px[i]
                i += step
                if ((p ushr 24) < 128) continue
                val r = ((p shr 16) and 255) / 255f
                val g = ((p shr 8) and 255) / 255f
                val b = (p and 255) / 255f
                val mx = max(r, max(g, b)); val mn = min(r, min(g, b))
                val sat = if (mx == 0f) 0f else (mx - mn) / mx
                if (mx < 0.12f) continue
                val wt = (sat * sat + 0.02f).toDouble()
                sr += r * wt; sg += g * wt; sb += b * wt; sw += wt
            }
            if (sw <= 0.0) return Triple(defaultAccent, defaultBg1, defaultBg2)
            val hv = hsv((sr / sw).toFloat(), (sg / sw).toFloat(), (sb / sw).toFloat())
            if (hv[1] < 0.10f) return Triple(Color(0xFFBFC8E6), Color(0xFF232838), Color(0xFF0E111C))
            val s = hv[1].coerceIn(0.40f, 0.85f)
            val acc = fromHsv(hv[0], s, max(0.82f, hv[2]).coerceAtMost(1f))
            val b1 = fromHsv(hv[0], min(0.75f, s + 0.05f), 0.30f)
            val b2 = fromHsv(hv[0], min(0.70f, s), 0.13f)
            return Triple(acc, b1, b2)
        } catch (_: Throwable) {
            return Triple(defaultAccent, defaultBg1, defaultBg2)
        }
    }
}

/** Pasang sekali di akar aplikasi: memantau lagu yang diputar lalu menganimasikan warna tema. */
@Composable
internal fun CoverThemeDriver() {
    val url = Engine.current?.thumb
    val dyn = Prefs.dynamicColor
    LaunchedEffect(url, dyn) {
        var target = Triple(CoverTheme.defaultAccent, CoverTheme.defaultBg1, CoverTheme.defaultBg2)
        if (url != null && dyn) {
            val bmp = CoverImages.load(url)
            if (bmp != null) target = withContext(Dispatchers.Default) { CoverTheme.compute(bmp) }
        }
        val a0 = CoverTheme.accent; val b0 = CoverTheme.bg1; val c0 = CoverTheme.bg2
        animate(0f, 1f, animationSpec = tween(900)) { v, _ ->
            CoverTheme.accent = lerp(a0, target.first, v)
            CoverTheme.bg1 = lerp(b0, target.second, v)
            CoverTheme.bg2 = lerp(c0, target.third, v)
        }
    }
}
