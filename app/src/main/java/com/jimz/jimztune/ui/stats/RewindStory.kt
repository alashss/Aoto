package com.jimz.jimztune.ui.stats

import com.jimz.jimztune.util.softBlur

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.jimz.jimztune.data.stats.ArtistPhotos
import com.jimz.jimztune.data.stats.Rewind
import com.jimz.jimztune.data.stats.RewindData
import com.jimz.jimztune.player.hiRes
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.theme.PackCircle
import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.util.ShareImage
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.ceil
import kotlin.math.sqrt

private val ID = Locale("id", "ID")
private const val SLIDE_MS = 6800
private val Ink = Color(0xFF0B1030)

/** Pasangan warna (atas-kiri, bawah-kanan) tiap slide: pekat dan berani, ala poster. */
private val rwPalettes = listOf(
    Color(0xFF0B1030) to Color(0xFF2F6BFF),
    Color(0xFFE8115B) to Color(0xFFFF8A4C),
    Color(0xFF0F766E) to Color(0xFF34D399),
    Color(0xFF5B21B6) to Color(0xFFEC4899),
    Color(0xFFB45309) to Color(0xFFFBBF24),
    Color(0xFF1D4ED8) to Color(0xFF22D3EE),
    Color(0xFF9D174D) to Color(0xFFF472B6),
    Color(0xFF166534) to Color(0xFFA3E635),
    Color(0xFF4C1D95) to Color(0xFF60A5FA),
    Color(0xFF7C2D12) to Color(0xFFF97316),
    Color(0xFF0B1030) to Color(0xFF6D28D9)
)

private fun num(n: Int): String = NumberFormat.getInstance(ID).format(n)
private fun monthName(m: Int) = Month.of(m + 1).getDisplayName(TextStyle.FULL, ID).replaceFirstChar { it.uppercase() }
private fun dayName(d: Int) = DayOfWeek.of(d + 1).getDisplayName(TextStyle.FULL, ID).replaceFirstChar { it.uppercase() }
private fun dur(min: Int) = if (min >= 60) "${min / 60} jam ${min % 60} menit" else "$min menit"

@Composable
fun RewindSheet(year: Int = Rewind.year, onDismiss: () -> Unit) {
    com.jimz.jimztune.ui.components.FullDialog(onClose = onDismiss, extraBottom = 0.dp) { RewindStory(year, onDismiss) }
}

@Composable
private fun RewindStory(year: Int, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val data = remember(year) { Snapshot.withoutReadObservation { Rewind.load(year) } }
    val pageCount = if (data.isEmpty) 1 else 12
    val pager = rememberPagerState(pageCount = { pageCount })
    var paused by remember { mutableStateOf(false) }
    // Halaman 4 = tebak lagu nomor satu; tidak maju otomatis sebelum dijawab.
    var guess by remember { mutableStateOf<Int?>(if (data.songs.size < 2) 0 else null) }
    var progress by remember { mutableFloatStateOf(0f) }
    val page = pager.currentPage
    val player: com.jimz.jimztune.player.PlayerViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    androidx.compose.runtime.DisposableEffect(Unit) {
        val was = player.ui.isPlaying
        if (was) player.togglePlay()
        com.jimz.jimztune.util.RewindSound.start(context)
        onDispose {
            com.jimz.jimztune.util.RewindSound.release()
            if (was && !player.ui.isPlaying) player.togglePlay()
        }
    }
    LaunchedEffect(page) {
        // Halaman tebakan tidak punya suara sendiri; halaman sesudahnya memakai nomor semula (bergeser satu).
        if (!data.isEmpty && page != 4) com.jimz.jimztune.util.RewindSound.onPage(context, if (page > 4) page - 1 else page, data.songs.firstOrNull()?.id)
    }

    LaunchedEffect(page) { progress = 0f }
    LaunchedEffect(page, paused, pageCount, guess) {
        if (page == 0 || page >= pageCount - 1 || paused || (page == 4 && guess == null)) return@LaunchedEffect
        val start = progress
        animate(start, 1f, animationSpec = tween(((1f - start) * SLIDE_MS).toInt().coerceAtLeast(1), easing = LinearEasing)) { v, _ -> progress = v }
        if (pager.currentPage == page) withContext(NonCancellable) { pager.animateScrollToPage(page + 1, animationSpec = tween(620, easing = FastOutSlowInEasing)) }
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.isScrollInProgress }.collect { scrolling ->
            if (!scrolling && abs(pager.currentPageOffsetFraction) > 0.002f) pager.animateScrollToPage(pager.currentPage)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Ink)
            .pointerInput(pageCount) {
                detectTapGestures(
                    onPress = { paused = true; tryAwaitRelease(); paused = false },
                    onTap = { o ->
                        val cur = pager.currentPage
                        scope.launch {
                            if (o.x < size.width * 0.3f) { if (cur > 0) pager.animateScrollToPage(cur - 1, animationSpec = tween(620, easing = FastOutSlowInEasing)) }
                            else if (cur < pageCount - 1) pager.animateScrollToPage(cur + 1, animationSpec = tween(620, easing = FastOutSlowInEasing))
                        }
                    }
                )
            }
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { i ->
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val signed = (pager.currentPage - i) + pager.currentPageOffsetFraction
                        val off = abs(signed).coerceIn(0f, 1f)
                        // Paralaks: isi slide bergeser lebih lambat dari bingkainya, lalu menyusut dan memudar halus.
                        translationX = signed.coerceIn(-1f, 1f) * size.width * 0.32f
                        alpha = 1f - off * 0.7f
                        scaleX = 1f - off * 0.08f
                        scaleY = 1f - off * 0.08f
                        rotationZ = signed.coerceIn(-1f, 1f) * -1.5f
                    }
            ) {
                if (data.isEmpty) EmptySlide(data) else when (i) {
                    0 -> IntroSlide(data)
                    1 -> TotalSlide(data)
                    2 -> CalendarSlide(data)
                    3 -> MonthsSlide(data)
                    4 -> GuessSlide(data, guess) { guess = it }
                    5 -> TopSongSlide(data)
                    6 -> SongListSlide(data)
                    7 -> TopArtistSlide(data)
                    8 -> ArtistListSlide(data)
                    9 -> WeekSlide(data)
                    10 -> PersonaSlide(data)
                    else -> FinalSlide(data, onClose) {
                        scope.launch {
                            val bmp = com.jimz.jimztune.util.RewindPoster.render(context, data, num(data.minutes))
                            ShareImage.share(context, bmp, "rewind")
                        }
                }
                }
            }
        }

        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (i in 0 until pageCount) {
                    val fill = when {
                        i < page -> 1f
                        i == page -> if (page == 0 || page == pageCount - 1) 1f else progress
                        else -> 0f
                    }
                    Box(Modifier.weight(1f).height(3.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.28f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(Color.White))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Aoto Rewind ${data.year}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(34.dp).clip(PackCircle).background(Color.Black.copy(alpha = 0.25f)).clickable { com.jimz.jimztune.util.RewindSound.toggleMute() },
                    contentAlignment = Alignment.Center
                ) { Text(if (com.jimz.jimztune.util.RewindSound.muted) "🔇" else "🔊", fontSize = 15.sp) }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(34.dp).clip(PackCircle).background(Color.Black.copy(alpha = 0.25f)).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

// ---------------------------------------------------------------- bagian bersama

private class Acc(val a: Color, val b: Color)
private val accs = listOf(
    Acc(Color(0xFF2F6BFF), Color(0xFF6FE7FF)), Acc(Color(0xFFFF2D78), Color(0xFFFF9A3C)), Acc(Color(0xFF00E5B0), Color(0xFF3B82F6)),
    Acc(Color(0xFFA855F7), Color(0xFFEC4899)), Acc(Color(0xFFFFB020), Color(0xFFFF5A36)), Acc(Color(0xFF22D3EE), Color(0xFF6366F1)),
    Acc(Color(0xFFF472B6), Color(0xFFFB7185)), Acc(Color(0xFFA3E635), Color(0xFF22D3EE)), Acc(Color(0xFF60A5FA), Color(0xFFA78BFA)),
    Acc(Color(0xFFF97316), Color(0xFFEC4899)), Acc(Color(0xFF6D28D9), Color(0xFF22D3EE))
)
private fun acc(i: Int) = accs[i % accs.size]
private val TAU = (2 * PI).toFloat()

/** Panggung tiap slide: latar gelap sinematik + cahaya warna bergerak + pita teks kerangka raksasa. */
@Composable
private fun RwFrame(index: Int, back: @Composable () -> Unit = {}, content: @Composable BoxScope.() -> Unit) {
    val ac = acc(index)
    val t = rememberInfiniteTransition(label = "rwBg")
    val drift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift")
    val mq by t.animateFloat(0f, 1f, infiniteRepeatable(tween(26000, easing = LinearEasing)), label = "marquee")
    val tm = rememberTextMeasurer()
    val unit = "REWIND ${Rewind.year}  •  AOTO  •  "
    val style = androidx.compose.ui.text.TextStyle(fontSize = 120.sp, fontWeight = FontWeight.Black, color = ac.a.copy(alpha = 0.20f), drawStyle = Stroke(2f))
    val unitW = remember(unit) { tm.measure(unit, style).size.width.toFloat().coerceAtLeast(100f) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF05060F), Color(0xFF0A0D22), Color(0xFF05060F))))) {
        back()
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            fun glow(cx: Float, cy: Float, r: Float, c: Color) =
                drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
            glow(w * (0.10f + 0.25f * drift), h * (0.12f + 0.06f * drift), w * 0.95f, ac.a.copy(alpha = 0.42f))
            glow(w * (0.95f - 0.30f * drift), h * (0.88f - 0.08f * drift), w * 1.0f, ac.b.copy(alpha = 0.34f))
            glow(w * 0.5f, h * (0.5f + 0.1f * (1f - drift)), w * 0.7f, ac.a.copy(alpha = 0.10f))
            // Motif khas tiap slide supaya tidak ada dua halaman yang terasa sama.
            val stroke = Stroke(2.5f)
            when (index % 4) {
                0 -> for (k in 1..7) drawCircle(ac.b.copy(alpha = 0.16f - k * 0.015f), w * (0.12f + k * 0.11f) * (0.95f + 0.1f * drift), Offset(w * 0.98f, h * 0.30f), style = stroke)
                1 -> for (k in -3..8) {
                    val sx = w * (k * 0.16f) + drift * w * 0.05f
                    drawLine(ac.a.copy(alpha = 0.10f), Offset(sx, h), Offset(sx + w * 0.5f, 0f), 26f)
                }
                2 -> for (gx in 0..9) for (gy in 0..16) drawCircle(ac.b.copy(alpha = 0.12f), 3f + 2f * drift, Offset(w * (gx + 0.5f) / 10f, h * (gy + 0.5f) / 17f))
                else -> for (k in 0 until 7) {
                    val cx = w * (0.1f + 0.14f * k); val cy = h * (0.25f + 0.5f * ((k * 37 % 10) / 10f)) + drift * 30f * (if (k % 2 == 0) 1 else -1)
                    val s2 = 26f + (k % 3) * 14f
                    drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(cx, cy - s2); lineTo(cx + s2, cy + s2); lineTo(cx - s2, cy + s2); close() }, ac.a.copy(alpha = 0.12f), style = stroke)
                }
            }
            // Kilau bintang kecil yang berkelip
            val sparks = if (com.jimz.jimztune.util.Perf.low) 10 else 26
            for (k in 0 until sparks) {
                val sx = ((k * 7919) % 1000) / 1000f * w; val sy = ((k * 104729) % 1000) / 1000f * h
                val tw = 0.5f + 0.5f * kotlin.math.sin((drift + k * 0.13f) * 6.28f)
                drawCircle(Color.White.copy(alpha = 0.08f + 0.35f * tw), 1.5f + 2f * tw, Offset(sx, sy))
            }
            var x = -mq * unitW
            while (x < w) { drawText(tm, unit, Offset(x, h * 0.075f), style, softWrap = false, maxLines = 1); x += unitW }
            x = -unitW + mq * unitW
            while (x < w) { drawText(tm, unit, Offset(x, h * 0.84f), style, softWrap = false, maxLines = 1); x += unitW }
        }
        Box(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(start = 26.dp, end = 26.dp, top = 74.dp, bottom = 40.dp),
            content = content
        )
    }
}

@Composable
private fun Reveal(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val a by animateFloatAsState(if (go) 1f else 0f, tween(620, delayMillis = 120 + index * 140, easing = FastOutSlowInEasing), label = "reveal")
    Box(modifier.graphicsLayer { alpha = a; translationY = (1f - a) * 50f }) { content() }
}

/** Muncul dari samping dengan pantulan pegas. */
@Composable
private fun Slide(index: Int, fromLeft: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(180L + index * 120L); go = true }
    val p by animateFloatAsState(if (go) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 180f), label = "slide")
    Box(modifier.graphicsLayer { translationX = (1f - p) * (if (fromLeft) -900f else 900f); alpha = p.coerceIn(0f, 1f) }) { content() }
}

@Composable
private fun Kicker(text: String, color: Color = Color.White.copy(alpha = 0.78f)) =
    Text(text.uppercase(), fontSize = 12.sp, letterSpacing = 2.2.sp, fontWeight = FontWeight.Bold, color = color)

@Composable
private fun Huge(text: String, size: Int = 54, align: TextAlign = TextAlign.Start, color: Color = Color.White) =
    Text(text, fontSize = size.sp, lineHeight = (size * 1.02f).sp, fontWeight = FontWeight.Black, color = color, textAlign = align)

@Composable
private fun Body(text: String, align: TextAlign = TextAlign.Start) =
    Text(text, fontSize = 16.sp, lineHeight = 23.sp, color = Color.White.copy(alpha = 0.86f), textAlign = align)

@Composable
private fun rememberProgress(ms: Int = 1500, delay: Int = 300): Float {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val p by animateFloatAsState(if (go) 1f else 0f, tween(ms, delayMillis = delay, easing = FastOutSlowInEasing), label = "rwProg")
    return p
}

@Composable
private fun loopT(ms: Int): Float {
    val t = rememberInfiniteTransition(label = "loop")
    val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing)), label = "loopV")
    return v
}

@Composable
private fun RwAvatar(name: String, size: Dp, ring: Color? = null) {
    var url by remember(name) { mutableStateOf(ArtistPhotos.cached(name)) }
    LaunchedEffect(name) { if (url == null) url = ArtistPhotos.fetch(name) }
    Box(
        Modifier.size(size).clip(PackCircle).background(Color.White.copy(alpha = 0.20f))
            .then(if (ring != null) Modifier.border(3.dp, ring, PackCircle) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(name.trim().take(1).uppercase(), fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.9f))
        if (url != null) AsyncImage(model = url, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun Cover(art: String?, size: Dp, radius: Dp = 18.dp) {
    Box(Modifier.size(size).clip(PackShape(radius)).background(Color.White.copy(alpha = 0.2f))) {
        if (art != null) AsyncImage(model = art.hiRes(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun Kinetic(text: String, size: Int, color: Color = Color.White, startMs: Long = 0L) {
    Row {
        text.forEachIndexed { i, ch ->
            var go by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { delay(startMs + i * 70L); go = true }
            val sc by animateFloatAsState(if (go) 1f else 0f, spring(dampingRatio = 0.42f, stiffness = 260f), label = "kin")
            Text(
                ch.toString(), fontSize = size.sp, lineHeight = (size * 1.04f).sp, fontWeight = FontWeight.Black, color = color,
                modifier = Modifier.graphicsLayer { scaleX = sc; scaleY = sc; translationY = (1f - sc) * 70f; alpha = sc.coerceIn(0f, 1f) }
            )
        }
    }
}

@Composable
private fun PulseRings(size: Dp, color: Color = Color.White) {
    val p = loopT(3200)
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        for (k in 0 until 3) {
            val q = (p + k / 3f) % 1f
            drawCircle(color.copy(alpha = (1f - q) * 0.40f), r * (0.55f + 0.45f * q), center, style = Stroke(3f))
        }
    }
}

private val confettiColors = listOf(Color(0xFFFFD84A), Color(0xFFFF5FA8), Color(0xFF6FE7FF), Color(0xFFA3E635), Color.White, Color(0xFFFF8A4C))

@Composable
private fun Confetti(startMs: Long = 0L) {
    var t by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(Unit) {
        delay(startMs)
        animate(0f, 1f, animationSpec = tween(3600, easing = LinearEasing)) { v, _ -> t = v }
    }
    if (t < 0f) return
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        for (i in 0 until 90) {
            val s1 = ((i * 7919) % 1000) / 1000f
            val s2 = ((i * 104729) % 997) / 997f
            val ang = (-PI / 2 + (s1 - 0.5f) * PI * 1.25).toFloat()
            val speed = w * (0.55f + s2 * 1.05f)
            val x = w / 2 + cos(ang) * speed * t
            val y = h * 0.42f + sin(ang) * speed * t + 0.5f * h * 1.7f * t * t
            val a = (1f - t).coerceIn(0f, 1f)
            val sz = 9f + (i % 4) * 4f
            rotate(degrees = i * 37f + t * 540f * (if (i % 2 == 0) 1 else -1), pivot = Offset(x, y)) {
                drawRect(confettiColors[i % confettiColors.size].copy(alpha = a), Offset(x - sz / 2, y - sz / 3), Size(sz, sz * 0.6f))
            }
        }
    }
}

@Composable
private fun Chip(big: String, small: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(PackShape(18.dp)).background(Color.White.copy(alpha = 0.10f)).border(1.dp, Color.White.copy(alpha = 0.18f), PackShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(big, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1)
        Text(small, fontSize = 11.sp, color = Color.White.copy(alpha = 0.78f), maxLines = 1, textAlign = TextAlign.Center)
    }
}

/** Tiga batang equalizer kecil. */
@Composable
private fun MiniEq(color: Color) {
    val p = loopT(900)
    Canvas(Modifier.size(22.dp, 18.dp)) {
        for (i in 0 until 3) {
            val h = size.height * (0.3f + 0.7f * abs(sin((p + i * 0.3f) * TAU)))
            drawRoundRect(color, Offset(i * size.width / 3f, size.height - h), Size(size.width / 3f - 3f, h), CornerRadius(3f))
        }
    }
}

// ---------------------------------------------------------------- slide

@Composable
private fun EmptySlide(d: RewindData) = RwFrame(0) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Aoto Rewind ${d.year}") }
        Spacer(Modifier.height(10.dp))
        Reveal(1) { Huge("Belum\ncukup data", 52) }
        Spacer(Modifier.height(14.dp))
        Reveal(2) { Body("Dengarkan lebih banyak lagu tahun ini, lalu buka lagi. Rewind dihitung dari 1 Januari ${d.year}.") }
    }
}

/** Logo AOTO yang tergambar sendiri, goresan demi goresan. */
private fun DrawScope.drawLogo(p: Float, ac: Acc) {
    val s = size.minDimension / 512f
    val brush = Brush.linearGradient(listOf(ac.a, ac.b))
    val ring = (p / 0.55f).coerceIn(0f, 1f)
    drawArc(brush, 0f, 270f * ring, false, Offset(86f * s, 86f * s), Size(340f * s, 340f * s), style = Stroke(22f * s, cap = StrokeCap.Round))
    drawArc(ac.a.copy(alpha = 0.35f * ring), 0f, 270f * ring, false, Offset(120f * s, 120f * s), Size(272f * s, 272f * s), style = Stroke(4f * s, cap = StrokeCap.Round))
    val pa = ((p - 0.30f) / 0.40f).coerceIn(0f, 1f)
    if (pa > 0f) {
        val a0 = Offset(168f * s, 352f * s); val a1 = Offset(256f * s, 148f * s); val a2 = Offset(344f * s, 352f * s)
        val first = (pa * 2f).coerceIn(0f, 1f)
        drawLine(Color.White, a0, Offset(a0.x + (a1.x - a0.x) * first, a0.y + (a1.y - a0.y) * first), 26f * s, StrokeCap.Round)
        if (pa > 0.5f) {
            val q = (pa - 0.5f) * 2f
            drawLine(Color.White, a1, Offset(a1.x + (a2.x - a1.x) * q, a1.y + (a2.y - a1.y) * q), 26f * s, StrokeCap.Round)
        }
    }
    val pw = ((p - 0.65f) / 0.35f).coerceIn(0f, 1f)
    if (pw > 0f) {
        val wave = Path().apply {
            moveTo(195f * s, 292f * s)
            cubicTo(215f * s, 252f * s, 235f * s, 252f * s, 256f * s, 292f * s)
            cubicTo(277f * s, 332f * s, 297f * s, 332f * s, 317f * s, 292f * s)
        }
        drawPath(wave, ac.b.copy(alpha = pw), style = Stroke(14f * s, cap = StrokeCap.Round))
        val side = Path().apply { moveTo(430f * s, 214f * s); quadraticBezierTo(448f * s, 256f * s, 430f * s, 298f * s) }
        drawPath(side, ac.b.copy(alpha = 0.9f * pw), style = Stroke(10f * s, cap = StrokeCap.Round))
        val side2 = Path().apply { moveTo(456f * s, 192f * s); quadraticBezierTo(488f * s, 256f * s, 456f * s, 320f * s) }
        drawPath(side2, ac.b.copy(alpha = 0.5f * pw), style = Stroke(10f * s, cap = StrokeCap.Round))
    }
}

@Composable
private fun IntroSlide(d: RewindData) = RwFrame(0) {
    val ac = acc(0)
    val fly = loopT(7000)
    val draw = rememberProgress(2400, 300)
    val blink = loopT(1600)
    // Medan bintang yang melesat keluar dari tengah.
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2, size.height * 0.36f)
        val maxD = size.height * 0.75f
        for (k in 0 until 110) {
            val a = k * 2.3999632f
            val z = (fly + ((k * 37) % 100) / 100f) % 1f
            val dist = z * z * maxD
            val sz = 1f + z * 3.2f
            drawCircle(Color.White.copy(alpha = z * 0.9f), sz, Offset(c.x + cos(a) * dist, c.y + sin(a) * dist))
        }
        drawCircle(Brush.radialGradient(listOf(ac.b.copy(alpha = 0.35f), Color.Transparent), c, size.width * 0.55f), size.width * 0.55f, c)
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Canvas(Modifier.size(210.dp)) { drawLogo(draw, ac) }
        Spacer(Modifier.height(26.dp))
        Reveal(2) { Kicker("Aoto presents", ac.b) }
        Spacer(Modifier.height(6.dp))
        Kinetic("REWIND", 62, startMs = 1100)
        Text(
            "${d.year}",
            style = androidx.compose.ui.text.TextStyle(brush = Brush.linearGradient(listOf(ac.b, Color.White, ac.a)), fontSize = 124.sp, fontWeight = FontWeight.Black, lineHeight = 120.sp)
        )
        Spacer(Modifier.height(10.dp))
        Reveal(6) { Body("Tahun musikmu, dalam satu cerita.", TextAlign.Center) }
        Spacer(Modifier.height(34.dp))
        Text("Ketuk untuk mulai", fontSize = 13.sp, color = Color.White.copy(alpha = 0.35f + 0.5f * abs(sin(blink * TAU))), letterSpacing = 1.5.sp)
    }
}

@Composable
private fun TotalSlide(d: RewindData) = RwFrame(1) {
    val ac = acc(1)
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val shown by animateIntAsState(if (go) d.minutes else 0, tween(2200, delayMillis = 300, easing = FastOutSlowInEasing), label = "count")
    val spec = loopT(2400)
    val grow = rememberProgress(1200, 200)
    val films = d.minutes / 120
    val days = d.minutes / 1440f
    Confetti(startMs = 2500)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Tahun ini kamu mendengarkan", ac.b) }
        Spacer(Modifier.height(18.dp))
        Box(Modifier.size(320.dp), contentAlignment = Alignment.Center) {
            // Spektrum melingkar: 72 batang yang menari.
            Canvas(Modifier.fillMaxSize()) {
                val n = 72
                val c = center
                val r0 = size.minDimension * 0.33f
                val maxLen = size.minDimension * 0.16f
                for (i in 0 until n) {
                    val a = i * TAU / n - PI.toFloat() / 2
                    val amp = 0.45f + 0.55f * abs(sin(spec * TAU * 2 + i * 0.55f) * sin(spec * TAU * 3 - i * 0.31f))
                    val len = maxLen * amp * grow
                    val col = lerp(ac.a, ac.b, i / n.toFloat())
                    drawLine(col, Offset(c.x + cos(a) * r0, c.y + sin(a) * r0), Offset(c.x + cos(a) * (r0 + len), c.y + sin(a) * (r0 + len)), 7f, StrokeCap.Round)
                }
                drawCircle(Brush.radialGradient(listOf(ac.a.copy(alpha = 0.30f), Color.Transparent), c, r0), r0, c)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(num(shown), fontSize = 46.sp, lineHeight = 48.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1)
                Text("menit musik", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ac.b)
            }
        }
        Spacer(Modifier.height(16.dp))
        Reveal(3) {
            Body(
                if (d.minutes >= 1440) "Sekitar ${"%.1f".format(ID, days)} hari nonstop, atau setara $films film berdurasi 2 jam."
                else "Setara kira-kira ${films.coerceAtLeast(1)} film berdurasi 2 jam.",
                TextAlign.Center
            )
        }
        Spacer(Modifier.height(22.dp))
        Reveal(4) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("${d.activeDays}", "hari aktif", Modifier.weight(1f))
                Chip(num(d.uniqueSongs), "lagu berbeda", Modifier.weight(1f))
                Chip(num(d.uniqueArtists), "artis", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CalendarSlide(d: RewindData) = RwFrame(2) {
    val ac = acc(2)
    val p = rememberProgress(2600, 500)
    val pulse = loopT(2200)
    val first = LocalDate.of(d.year, 1, 1)
    val total = first.lengthOfYear()
    val offset = first.dayOfWeek.value - 1
    val cols = ceil((total + offset) / 7.0).toInt()
    val maxSec = (d.byDay.values.maxOrNull() ?: 1).toFloat()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Kebiasaanmu", ac.a) }
        Spacer(Modifier.height(8.dp))
        Reveal(1) { Huge("${d.activeDays} hari\nbersama musik", 44) }
        Spacer(Modifier.height(22.dp))
        Canvas(Modifier.fillMaxWidth().aspectRatio(cols / 7f)) {
            val cell = size.width / cols
            val pad = cell * 0.13f
            for (i in 0 until total) {
                val col = (i + offset) / 7; val row = (i + offset) % 7
                val s = d.byDay[first.plusDays(i.toLong()).toString()] ?: 0
                // Gelombang diagonal dari kiri atas ke kanan bawah.
                val reach = col / cols.toFloat() * 0.85f + row / 7f * 0.15f
                val vis = ((p * 1.2f - reach) * 6f).coerceIn(0f, 1f)
                val k = if (s < 60) 0f else sqrt((s / maxSec).coerceIn(0f, 1f))
                val base = if (s < 60) Color.White.copy(alpha = 0.08f * vis) else lerp(ac.a, ac.b, k).copy(alpha = (0.35f + 0.65f * k) * vis)
                val tl = Offset(col * cell + pad, row * cell + pad)
                val sz = Size(cell - pad * 2, cell - pad * 2)
                if (s >= 60 && k > 0.8f && vis > 0.9f) drawCircle(ac.b.copy(alpha = 0.18f * (0.5f + 0.5f * abs(sin((pulse + col * 0.07f) * TAU)))), cell * 1.1f, Offset(tl.x + sz.width / 2, tl.y + sz.height / 2))
                drawRoundRect(base, tl, sz, CornerRadius(cell * 0.22f))
            }
        }
        Spacer(Modifier.height(24.dp))
        Reveal(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Chip("${d.bestRun}", "streak terpanjang", Modifier.weight(1f))
                Chip("${d.activeDays * 100 / d.elapsedDays}%", "hari kamu dengar", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MonthsSlide(d: RewindData) = RwFrame(3) {
    val ac = acc(3)
    val p = rememberProgress(2200, 500)
    val pulse = loopT(1800)
    val max = (d.monthSec.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
    val peak = d.peakMonth
    val letters = "JFMAMJJASOND"
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Bulan puncakmu", ac.b) }
        Spacer(Modifier.height(6.dp))
        Kinetic(monthName(peak).uppercase(), 46, startMs = 300)
        Reveal(3) { Body("${dur(d.monthSec[peak] / 60)} musik di bulan ini.") }
        Spacer(Modifier.height(26.dp))
        Canvas(Modifier.fillMaxWidth().height(260.dp)) {
            val w = size.width; val h = size.height
            val xs = FloatArray(12) { w * (0.03f + 0.94f * it / 11f) }
            val ys = FloatArray(12) { h * 0.08f + (h * 0.84f) * (1f - d.monthSec[it] / max) }
            val line = Path().apply {
                moveTo(xs[0], ys[0])
                for (i in 1 until 12) { val mx = (xs[i - 1] + xs[i]) / 2; cubicTo(mx, ys[i - 1], mx, ys[i], xs[i], ys[i]) }
            }
            val fill = Path().apply { addPath(line); lineTo(xs[11], h); lineTo(xs[0], h); close() }
            for (g in 0..3) drawLine(Color.White.copy(alpha = 0.07f), Offset(0f, h * g / 3f), Offset(w, h * g / 3f), 2f)
            clipRect(left = 0f, top = 0f, right = w * p, bottom = h) {
                drawPath(fill, Brush.verticalGradient(listOf(ac.a.copy(alpha = 0.55f), Color.Transparent)))
                drawPath(line, ac.a.copy(alpha = 0.35f), style = Stroke(16f, cap = StrokeCap.Round))
                drawPath(line, Brush.horizontalGradient(listOf(ac.a, ac.b)), style = Stroke(6f, cap = StrokeCap.Round))
            }
            if (p > 0.92f) {
                val k = ((p - 0.92f) / 0.08f).coerceIn(0f, 1f)
                val c = Offset(xs[peak], ys[peak])
                drawCircle(ac.b.copy(alpha = 0.35f * (1f - pulse)), 14f + 40f * pulse, c)
                drawCircle(Color.White, 11f * k, c)
                drawCircle(ac.b, 6f * k, c)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            for (m in 0 until 12) Text("${letters[m]}", Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, fontWeight = if (m == peak) FontWeight.Black else FontWeight.Medium, color = if (m == peak) Color.White else Color.White.copy(alpha = 0.55f))
        }
    }
}

/** Tebak dulu: pilih lagu yang paling sering diputar; jawabannya terungkap dengan konfeti kalau benar. */
@Composable
private fun GuessSlide(d: RewindData, guess: Int?, onGuess: (Int) -> Unit) = RwFrame(4) {
    val ac = acc(4)
    val top = d.songs.first()
    val options = remember(d) { d.songs.take(4).shuffled(kotlin.random.Random(d.year * 31 + d.songs.size)) }
    val correct = options.indexOfFirst { it.id == top.id }
    val answered = guess != null
    val ok = answered && guess == correct
    if (answered && ok) Confetti(0L)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Reveal(0) { Kicker("Tebak dulu!", ac.a) }
        Spacer(Modifier.height(8.dp))
        Reveal(1) { Huge("Lagu mana yang paling sering kamu putar?", 30, TextAlign.Center) }
        Spacer(Modifier.height(18.dp))
        options.forEachIndexed { i, s ->
            Reveal(2 + i) {
                val bg = when {
                    !answered -> Color.White.copy(alpha = 0.13f)
                    i == correct -> Color(0xFF22C55E).copy(alpha = 0.55f)
                    i == guess -> Color(0xFFEF4444).copy(alpha = 0.5f)
                    else -> Color.White.copy(alpha = 0.06f)
                }
                Row(
                    Modifier.padding(vertical = 5.dp).fillMaxWidth().clip(PackShape(18.dp)).background(bg)
                        .clickable(enabled = !answered) {
                            onGuess(i)
                            com.jimz.jimztune.util.RewindSound.sfx(if (i == correct) "sparkle" else "boom", 0.9f)
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Cover(s.art, 50.dp, 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(s.artist, fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (answered && i == correct) Text("✓", fontSize = 22.sp, color = Color.White, fontWeight = FontWeight.Black)
                    if (answered && i == guess && i != correct) Text("✗", fontSize = 22.sp, color = Color.White, fontWeight = FontWeight.Black)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (answered) {
            Reveal(0) {
                Text(
                    if (ok) "Benar! Kamu hafal selera sendiri 🎉" else "Hampir! Jawabannya ${top.title}",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(4.dp))
            Text("Ketuk layar untuk lanjut", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
        } else {
            Text("Ketuk salah satu jawaban", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun TopSongSlide(d: RewindData) {
    val s = d.songs.first()
    val ac = acc(4)
    RwFrame(4, back = {
        if (s.art != null) {
            AsyncImage(model = s.art.hiRes(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().softBlur(46.dp).graphicsLayer { alpha = 0.42f })
        }
    }) {
        val spin = loopT(5200)
        val arm = rememberProgress(1600, 500)
        val pop = rememberProgress(900, 150)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Reveal(0) { Kicker("Lagu nomor satumu", ac.a) }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.size(330.dp).graphicsLayer { scaleX = 0.6f + 0.4f * pop; scaleY = 0.6f + 0.4f * pop }, contentAlignment = Alignment.Center) {
                PulseRings(330.dp, ac.a)
                // Piringan hitam dengan sampul sebagai label tengahnya.
                Box(Modifier.size(280.dp).graphicsLayer { rotationZ = spin * 360f }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val c = center; val r = size.minDimension / 2
                        drawCircle(Color(0xFF07080F), r, c)
                        for (g in 1..9) drawCircle(Color.White.copy(alpha = 0.05f), r * (0.40f + g * 0.058f), c, style = Stroke(1.5f))
                        drawArc(Color.White.copy(alpha = 0.10f), -35f, 50f, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
                        drawArc(Color.White.copy(alpha = 0.06f), 145f, 50f, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
                    }
                    Box(Modifier.size(128.dp).clip(PackCircle).background(ac.a.copy(alpha = 0.4f))) {
                        if (s.art != null) AsyncImage(model = s.art.hiRes(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Box(Modifier.size(14.dp).clip(PackCircle).background(Color(0xFF07080F)))
                }
                // Jarum pemutar turun ke piringan.
                Canvas(Modifier.fillMaxSize()) {
                    val pivot = Offset(size.width * 0.94f, size.height * 0.04f)
                    rotate(degrees = -34f + 30f * arm, pivot = pivot) {
                        drawLine(Color.White.copy(alpha = 0.9f), pivot, Offset(pivot.x, pivot.y + size.height * 0.62f), 9f, StrokeCap.Round)
                        drawRoundRect(Color.White, Offset(pivot.x - 13f, pivot.y + size.height * 0.60f), Size(26f, 44f), CornerRadius(6f))
                    }
                    drawCircle(Color.White.copy(alpha = 0.95f), 20f, pivot)
                }
            }
            Spacer(Modifier.height(14.dp))
            Reveal(1) { Text(s.title, fontSize = 28.sp, lineHeight = 31.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            Reveal(2) { Text(s.artist, fontSize = 16.sp, color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Spacer(Modifier.height(14.dp))
            Reveal(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Chip("${num(s.plays)}x", "diputar", Modifier.width(130.dp))
                    Chip("${s.seconds / 60}", "menit", Modifier.width(130.dp))
                }
            }
        }
    }
}

@Composable
private fun SongListSlide(d: RewindData) = RwFrame(5) {
    val ac = acc(5)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Lima lagu teratas", ac.a) }
        Spacer(Modifier.height(6.dp))
        Reveal(1) { Huge("Soundtrack\ntahunmu", 42) }
        Spacer(Modifier.height(18.dp))
        d.songs.forEachIndexed { i, s ->
            Slide(i, fromLeft = i % 2 == 0, modifier = Modifier.padding(vertical = 5.dp)) {
                val top = i == 0
                Row(
                    Modifier.fillMaxWidth().clip(PackShape(20.dp))
                        .background(if (top) Brush.horizontalGradient(listOf(ac.a.copy(alpha = 0.55f), ac.b.copy(alpha = 0.35f))) else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.05f))))
                        .border(1.dp, Color.White.copy(alpha = if (top) 0.35f else 0.14f), PackShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = if (top) 12.dp else 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${i + 1}", fontSize = if (top) 38.sp else 28.sp, fontWeight = FontWeight.Black, color = if (top) Color.White else ac.b, modifier = Modifier.width(36.dp))
                    Cover(s.art, if (top) 62.dp else 50.dp, 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(s.artist, fontSize = 12.sp, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        MiniEq(if (top) Color.White else ac.b)
                        Text("${num(s.plays)}x", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopArtistSlide(d: RewindData) = RwFrame(6) {
    val a = d.artists.first()
    val ac = acc(6)
    val sway = loopT(7000)
    val spin = loopT(9000)
    val share = rememberProgress(1800, 700)
    val pop = rememberProgress(1000, 200)
    // Sorot lampu panggung yang bergoyang pelan.
    Canvas(Modifier.fillMaxSize()) {
        val top = Offset(size.width / 2 + sin(sway * TAU) * size.width * 0.08f, -40f)
        val cone = Path().apply { moveTo(top.x - 30f, top.y); lineTo(top.x + 30f, top.y); lineTo(size.width * 0.95f, size.height * 0.80f); lineTo(size.width * 0.05f, size.height * 0.80f); close() }
        drawPath(cone, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.0f)), 0f, size.height * 0.8f))
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Artis yang paling menemanimu", ac.a) }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.graphicsLayer { scaleX = 0.5f + 0.5f * pop; scaleY = 0.5f + 0.5f * pop; alpha = pop }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(290.dp).graphicsLayer { rotationZ = spin * 360f }) {
                drawCircle(Brush.sweepGradient(listOf(ac.a, ac.b, Color.White, ac.a), center), size.minDimension / 2, center)
            }
            Box(Modifier.size(272.dp).clip(PackCircle).background(Color(0xFF05060F)))
            RwAvatar(a.name, 258.dp)
        }
        Spacer(Modifier.height(16.dp))
        Reveal(1) { Text(a.name, fontSize = 34.sp, lineHeight = 36.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(Color.White.copy(alpha = 0.15f), 0f, 360f, false, style = Stroke(10f))
                    drawArc(Brush.sweepGradient(listOf(ac.a, ac.b, ac.a), center), -90f, 360f * share * d.topArtistShare / 100f, false, style = Stroke(10f, cap = StrokeCap.Round))
                }
                Text("${(d.topArtistShare * share).toInt()}%", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
            Column {
                Text("dari seluruh waktu", fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f))
                Text("dengarmu", fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f))
                Text(dur(a.seconds / 60), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ac.b)
            }
        }
    }
}

@Composable
private fun ArtistListSlide(d: RewindData) = RwFrame(7) {
    val ac = acc(7)
    val bob = loopT(4200)
    val max = d.artists.first().seconds.coerceAtLeast(1).toFloat()
    // Posisi gelembung (pusat, dalam pecahan lebar dan tinggi area).
    val spots = listOf(0.50f to 0.40f, 0.17f to 0.15f, 0.84f to 0.17f, 0.20f to 0.82f, 0.80f to 0.80f)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Lima artis teratas", ac.a) }
        Spacer(Modifier.height(6.dp))
        Reveal(1) { Huge("Suara yang\nkamu pilih", 42) }
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().height(430.dp)) {
            val w = maxWidth; val h = maxHeight
            d.artists.forEachIndexed { i, a ->
                var go by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(300L + i * 160L); go = true }
                val sc by animateFloatAsState(if (go) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 200f), label = "bubble")
                val r = if (i == 0) 66.dp else (36 + 22 * (a.seconds / max)).dp
                val (fx, fy) = spots[i]
                val wob = sin((bob + i * 0.2f) * TAU) * 7f
                Box(
                    Modifier.offset(w * fx - r, h * fy - r + wob.dp).size(r * 2).graphicsLayer { scaleX = sc; scaleY = sc },
                    contentAlignment = Alignment.Center
                ) {
                    RwAvatar(a.name, r * 2, ring = if (i == 0) ac.b else Color.White.copy(alpha = 0.5f))
                    Box(Modifier.align(Alignment.BottomCenter).offset(y = 10.dp).clip(PackCircle).background(Color(0xFF05060F).copy(alpha = 0.85f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text("${i + 1}. ${a.name}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(r * 1.5f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekSlide(d: RewindData) = RwFrame(8) {
    val ac = acc(8)
    val p = rememberProgress(1700, 400)
    val spin = loopT(30000)
    val max = (d.weekdaySec.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
    val peak = d.peakWeekday
    val tm = rememberTextMeasurer()
    val lblStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Hari favoritmu", ac.b) }
        Spacer(Modifier.height(4.dp))
        Kinetic(dayName(peak).uppercase(), 50, startMs = 300)
        Spacer(Modifier.height(10.dp))
        Canvas(Modifier.size(310.dp)) {
            val c = center; val r0 = size.minDimension * 0.17f; val maxLen = size.minDimension * 0.27f
            drawCircle(Color.White.copy(alpha = 0.06f), r0 + maxLen, c, style = Stroke(1.5f))
            drawCircle(Color.White.copy(alpha = 0.06f), r0 + maxLen * 0.5f, c, style = Stroke(1.5f))
            rotate(degrees = spin * 360f, pivot = c) {
                drawCircle(Brush.sweepGradient(listOf(ac.a, ac.b, ac.a), c), r0 * 0.8f, c)
            }
            for (i in 0 until 7) {
                val ang = i * TAU / 7 - PI.toFloat() / 2
                val len = maxLen * (0.12f + 0.88f * d.weekdaySec[i] / max * p)
                val col = if (i == peak) Color.White else ac.a.copy(alpha = 0.75f)
                val from = Offset(c.x + cos(ang) * (r0 + 10f), c.y + sin(ang) * (r0 + 10f))
                val to = Offset(c.x + cos(ang) * (r0 + 10f + len), c.y + sin(ang) * (r0 + 10f + len))
                if (i == peak) drawLine(ac.b.copy(alpha = 0.35f), from, to, 38f, StrokeCap.Round)
                drawLine(col, from, to, 24f, StrokeCap.Round)
                val label = dayName(i).take(3)
                val m = tm.measure(label, lblStyle)
                val lp = Offset(c.x + cos(ang) * (r0 + maxLen + 26f) - m.size.width / 2f, c.y + sin(ang) * (r0 + maxLen + 26f) - m.size.height / 2f)
                drawText(tm, label, lp, lblStyle.copy(color = if (i == peak) Color.White else Color.White.copy(alpha = 0.6f)))
            }
        }
        Spacer(Modifier.height(14.dp))
        d.busiestDay?.let { day ->
            Reveal(4) {
                Row(
                    Modifier.fillMaxWidth().clip(PackShape(22.dp)).background(Brush.horizontalGradient(listOf(ac.a.copy(alpha = 0.45f), ac.b.copy(alpha = 0.25f))))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), PackShape(22.dp)).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("HARI TERSIBUKMU", fontSize = 11.sp, letterSpacing = 1.6.sp, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
                        Text("${day.dayOfMonth} ${monthName(day.monthValue - 1)}", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                    Text(dur(d.busiestSec / 60), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.End)
                }
            }
        }
    }
}

// ---- ilustrasi kepribadian: pemandangan animasi yang digambar langsung ----

private fun personaKind(name: String) = when (name) {
    "Sang Penjelajah" -> 0; "Si Setia" -> 1; "Maraton Nada" -> 2; "Si Konsisten" -> 3; "Pecinta Repeat" -> 4; else -> 5
}

private fun heartPath(cx: Float, cy: Float, sz: Float): Path = Path().apply {
    for (i in 0..60) {
        val th = i / 60f * TAU
        val x = 16f * sin(th) * sin(th) * sin(th)
        val y = 13f * cos(th) - 5f * cos(2 * th) - 2f * cos(3 * th) - cos(4 * th)
        if (i == 0) moveTo(cx + sz * x / 17f, cy - sz * y / 17f) else lineTo(cx + sz * x / 17f, cy - sz * y / 17f)
    }
    close()
}

private fun DrawScope.waves(y: Float, amp: Float, freq: Float, ph: Float, col: Color) {
    val p = Path().apply {
        moveTo(0f, y + amp * sin(ph))
        var x = 0f
        while (x <= size.width) { lineTo(x, y + amp * sin(x / size.width * TAU * freq + ph)); x += 8f }
        lineTo(size.width, size.height); lineTo(0f, size.height); close()
    }
    drawPath(p, col)
}

private fun DrawScope.personaScene(kind: Int, t: Float) {
    val w = size.width; val h = size.height; val ph = t * TAU
    val sky = when (kind) {
        0 -> listOf(Color(0xFF1B2A6B), Color(0xFFFF8A4C)); 1 -> listOf(Color(0xFF4A0D2E), Color(0xFFE8115B))
        2 -> listOf(Color(0xFF0B1030), Color(0xFF6D28D9)); 3 -> listOf(Color(0xFF052E2B), Color(0xFF14B8A6))
        4 -> listOf(Color(0xFF3B0764), Color(0xFFEC4899)); else -> listOf(Color(0xFF1E1B4B), Color(0xFFF97316))
    }
    drawRect(Brush.verticalGradient(sky))
    for (k in 0 until 26) {
        val sx = w * (((k * 53) % 100) / 100f); val sy = h * 0.5f * (((k * 29) % 100) / 100f)
        drawCircle(Color.White.copy(alpha = 0.25f + 0.55f * abs(sin(ph + k))), 1.6f + (k % 3), Offset(sx, sy))
    }
    when (kind) {
        0 -> { // penjelajah: gunung, matahari, bendera, kompas, jejak
            val sunY = h * (0.52f - 0.04f * sin(ph))
            drawCircle(Color(0xFFFFE08A).copy(alpha = 0.25f), w * 0.26f, Offset(w * 0.5f, sunY))
            drawCircle(Color(0xFFFFE08A), w * 0.15f, Offset(w * 0.5f, sunY))
            val back = Path().apply { moveTo(0f, h * 0.72f); lineTo(w * 0.28f, h * 0.42f); lineTo(w * 0.5f, h * 0.68f); lineTo(w * 0.74f, h * 0.36f); lineTo(w, h * 0.70f); lineTo(w, h); lineTo(0f, h); close() }
            drawPath(back, Color(0xFF2A2F6E).copy(alpha = 0.95f))
            val front = Path().apply { moveTo(0f, h * 0.86f); lineTo(w * 0.35f, h * 0.58f); lineTo(w * 0.62f, h * 0.82f); lineTo(w * 0.86f, h * 0.62f); lineTo(w, h * 0.86f); lineTo(w, h); lineTo(0f, h); close() }
            drawPath(front, Color(0xFF111846))
            val fx = w * 0.74f; val fy = h * 0.36f
            drawLine(Color.White, Offset(fx, fy), Offset(fx, fy - 44f), 4f, StrokeCap.Round)
            val flag = Path().apply { moveTo(fx, fy - 44f); lineTo(fx + 30f + 5f * sin(ph * 3), fy - 36f); lineTo(fx, fy - 26f); close() }
            drawPath(flag, Color(0xFFFF4D6D))
            val trail = Path().apply { moveTo(w * 0.5f, h * 0.95f); cubicTo(w * 0.3f, h * 0.8f, w * 0.7f, h * 0.7f, w * 0.52f, h * 0.58f); cubicTo(w * 0.45f, h * 0.5f, w * 0.7f, h * 0.45f, fx, fy) }
            drawPath(trail, Color.White.copy(alpha = 0.7f), style = Stroke(3.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), -ph * 22f)))
            val cc = Offset(w * 0.5f, h * 0.80f); val cr = w * 0.15f
            drawCircle(Color(0xFF0B1030), cr, cc); drawCircle(Color.White, cr, cc, style = Stroke(5f))
            rotate(degrees = 40f * sin(ph * 2), pivot = cc) {
                val n = Path().apply { moveTo(cc.x, cc.y - cr * 0.8f); lineTo(cc.x + 11f, cc.y); lineTo(cc.x - 11f, cc.y); close() }
                drawPath(n, Color(0xFFFF4D6D))
                val s = Path().apply { moveTo(cc.x, cc.y + cr * 0.8f); lineTo(cc.x + 11f, cc.y); lineTo(cc.x - 11f, cc.y); close() }
                drawPath(s, Color.White)
            }
        }
        1 -> { // setia: piringan + hati berdenyut
            val c = Offset(w / 2, h * 0.5f); val r = w * 0.36f
            drawCircle(Color(0xFF14040C), r, c)
            for (g in 1..6) drawCircle(Color.White.copy(alpha = 0.07f), r * (0.35f + g * 0.1f), c, style = Stroke(1.5f))
            drawArc(Color.White.copy(alpha = 0.12f), ph * 57.3f, 50f, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
            val beat = 1f + 0.10f * sin(ph * 3) + 0.04f * sin(ph * 9)
            drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.25f), w * 0.30f * beat, c)
            drawPath(heartPath(c.x, c.y, w * 0.30f * beat), Brush.verticalGradient(listOf(Color(0xFFFFB3C7), Color(0xFFFF2D78)), c.y - w * 0.2f, c.y + w * 0.2f))
            for (k in 0 until 7) {
                val q = (t * 1.0f + k / 7f) % 1f
                drawPath(heartPath(w * (0.12f + 0.76f * (((k * 37) % 100) / 100f)), h * (1.05f - q * 1.1f), 10f + (k % 3) * 5f), Color.White.copy(alpha = (1f - q) * 0.8f))
            }
        }
        2 -> { // maraton: headphone + equalizer
            val c = Offset(w / 2, h * 0.44f + 6f * sin(ph * 2)); val r = w * 0.27f
            drawCircle(Color.White.copy(alpha = 0.10f), w * 0.40f, c, style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 14f), ph * 40f)))
            drawArc(Color.White, 180f, 180f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(w * 0.045f, cap = StrokeCap.Round))
            for (side in listOf(-1f, 1f)) {
                drawRoundRect(Color(0xFF6FE7FF), Offset(c.x + side * r - w * 0.065f, c.y - w * 0.02f), Size(w * 0.13f, w * 0.24f), CornerRadius(w * 0.05f))
                drawRoundRect(Color(0xFF0B1030), Offset(c.x + side * r - w * 0.035f, c.y + w * 0.02f), Size(w * 0.07f, w * 0.16f), CornerRadius(w * 0.03f))
            }
            for (i in 0 until 15) {
                val bh = h * 0.25f * (0.25f + 0.75f * abs(sin(ph * 2 + i * 0.6f) * sin(ph * 3 - i * 0.37f)))
                drawRoundRect(Color(0xFF6FE7FF).copy(alpha = 0.85f), Offset(w * (0.06f + i * 0.062f), h - bh - 10f), Size(w * 0.04f, bh), CornerRadius(8f))
            }
        }
        3 -> { // konsisten: kalender dan centang beruntun + api
            drawRoundRect(Color.White.copy(alpha = 0.96f), Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.52f), CornerRadius(28f))
            drawRoundRect(Color(0xFF0F766E), Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.11f), CornerRadius(28f))
            val done = (t * 29).toInt()
            for (i in 0 until 28) {
                val col = i % 7; val row = i / 7
                val cx = w * (0.21f + col * 0.095f); val cy = h * (0.43f + row * 0.075f)
                drawCircle(if (i < done) Color(0xFF14B8A6) else Color(0xFFD1D5DB), 11f, Offset(cx, cy))
            }
            val fl = Offset(w * 0.8f, h * 0.2f); val fs = 34f + 4f * sin(ph * 6)
            val flame = Path().apply { moveTo(fl.x, fl.y - fs); cubicTo(fl.x + fs, fl.y - fs * 0.2f, fl.x + fs * 0.7f, fl.y + fs, fl.x, fl.y + fs); cubicTo(fl.x - fs * 0.7f, fl.y + fs, fl.x - fs, fl.y - fs * 0.2f, fl.x, fl.y - fs) }
            drawPath(flame, Brush.verticalGradient(listOf(Color(0xFFFFD84A), Color(0xFFFF5A36)), fl.y - fs, fl.y + fs))
        }
        4 -> { // repeat: dua panah memutar mengelilingi tombol play
            val c = Offset(w / 2, h * 0.5f); val r = w * 0.28f
            val tri = Path().apply { moveTo(c.x - 26f, c.y - 38f); lineTo(c.x + 40f, c.y); lineTo(c.x - 26f, c.y + 38f); close() }
            drawPath(tri, Color.White)
            for (k in 0..1) {
                val a0 = ph * 57.3f + k * 180f
                drawArc(Color.White.copy(alpha = 0.9f), a0, 120f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(14f, cap = StrokeCap.Round))
                val ea = (a0 + 120f) / 57.3f
                val e = Offset(c.x + cos(ea) * r, c.y + sin(ea) * r)
                rotate(degrees = a0 + 120f + 90f, pivot = e) {
                    drawPath(Path().apply { moveTo(e.x, e.y - 22f); lineTo(e.x + 20f, e.y + 12f); lineTo(e.x - 20f, e.y + 12f); close() }, Color.White)
                }
            }
            drawCircle(Color.White.copy(alpha = 0.10f), r * 1.35f, c, style = Stroke(2f))
        }
        else -> { // santai: senja di laut
            drawCircle(Color(0xFFFFD27A).copy(alpha = 0.3f), w * 0.30f, Offset(w * 0.5f, h * 0.60f))
            drawCircle(Color(0xFFFFD27A), w * 0.17f, Offset(w * 0.5f, h * 0.60f))
            waves(h * 0.62f, 7f, 3f, ph, Color(0xFFEA580C).copy(alpha = 0.85f))
            waves(h * 0.70f, 9f, 2.5f, -ph * 1.0f + 1f, Color(0xFF9A3412).copy(alpha = 0.95f))
            waves(h * 0.80f, 10f, 2f, ph + 2f, Color(0xFF431407))
            for (k in 0 until 4) {
                val q = (t + k / 4f) % 1f
                val nx = w * (0.15f + 0.7f * q); val ny = h * (0.38f - 0.12f * sin(q * TAU + k))
                drawCircle(Color.White.copy(alpha = 0.9f * sin(q * PI.toFloat())), 9f, Offset(nx, ny))
                drawLine(Color.White.copy(alpha = 0.9f * sin(q * PI.toFloat())), Offset(nx + 8f, ny), Offset(nx + 8f, ny - 30f), 3f, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun PersonaSlide(d: RewindData) = RwFrame(9) {
    val ac = acc(9)
    val t = loopT(9000)
    val orbit = loopT(16000)
    val pop = rememberProgress(1100, 250)
    val kind = personaKind(d.persona.name)
    Confetti(startMs = 900)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Kepribadian dengarmu", ac.b) }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.size(width = 320.dp, height = 372.dp).graphicsLayer { scaleX = 0.6f + 0.4f * pop; scaleY = 0.6f + 0.4f * pop; alpha = pop }, contentAlignment = Alignment.Center) {
            // Bingkai lengkung: ilustrasi hidup di dalamnya, foto artis mengorbit di sekelilingnya.
            Box(
                Modifier.size(width = 262.dp, height = 320.dp)
                    .clip(RoundedCornerShape(topStart = 131.dp, topEnd = 131.dp, bottomStart = 26.dp, bottomEnd = 26.dp))
                    .border(3.dp, Brush.linearGradient(listOf(ac.a, ac.b)), RoundedCornerShape(topStart = 131.dp, topEnd = 131.dp, bottomStart = 26.dp, bottomEnd = 26.dp))
            ) { Canvas(Modifier.fillMaxSize()) { personaScene(kind, t) } }
            d.artists.take(4).forEachIndexed { i, a ->
                val ang = (orbit + i / 4f) * TAU
                val ox = cos(ang) * 140f; val oy = sin(ang) * 168f
                Box(Modifier.offset(ox.dp, oy.dp)) { RwAvatar(a.name, 54.dp, ring = ac.b) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Kinetic(d.persona.name.uppercase(), if (d.persona.name.length > 12) 24 else 32, startMs = 700)
        Spacer(Modifier.height(6.dp))
        Reveal(3) { Body(d.persona.tagline, TextAlign.Center) }
        Spacer(Modifier.height(12.dp))
        Reveal(4) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                d.persona.traits.forEach {
                    Text(it, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White, textAlign = TextAlign.Center, maxLines = 2,
                        modifier = Modifier.weight(1f).clip(PackShape(14.dp)).background(Color.White.copy(alpha = 0.12f)).border(1.dp, Color.White.copy(alpha = 0.2f), PackShape(14.dp)).padding(horizontal = 8.dp, vertical = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun FinalSlide(d: RewindData, onClose: () -> Unit, onShare: () -> Unit) = RwFrame(10) {
    val ac = acc(10)
    val tilt = listOf(-16f, -8f, 0f, 8f, 16f)
    val dx = listOf(-118f, -59f, 0f, 59f, 118f)
    val order = listOf(0, 4, 1, 3, 2)
    val float = loopT(5000)
    Confetti(startMs = 300)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Rewind ${d.year}", ac.b) }
        Spacer(Modifier.height(4.dp))
        Kinetic("SAMPAI JUMPA", 30, startMs = 200)
        Spacer(Modifier.height(14.dp))
        // Kipas lima sampul teratas.
        Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
            for (z in order) {
                val s = d.songs.getOrNull(z) ?: continue
                var go by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(250L + z * 130L); go = true }
                val sc by animateFloatAsState(if (go) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 170f), label = "fan")
                Box(Modifier.offset(dx[z].dp, (6f * sin((float + z * 0.15f) * TAU)).dp).graphicsLayer { rotationZ = tilt[z] * sc; scaleX = sc; scaleY = sc; translationY = (1f - sc) * 300f }) {
                    Cover(s.art, if (z == 2) 150.dp else 128.dp, 16.dp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Reveal(2) {
            Column(
                Modifier.fillMaxWidth().clip(PackShape(24.dp)).background(Brush.linearGradient(listOf(ac.a.copy(alpha = 0.35f), ac.b.copy(alpha = 0.18f)))).border(1.dp, Color.White.copy(alpha = 0.25f), PackShape(24.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Chip(num(d.minutes), "menit", Modifier.weight(1f))
                    Chip("${d.activeDays}", "hari aktif", Modifier.weight(1f))
                    Chip("${d.bestRun}", "streak terbaik", Modifier.weight(1f))
                }
                d.songs.firstOrNull()?.let { Line("Lagu #1", it.title) }
                d.artists.firstOrNull()?.let { Line("Artis #1", it.name) }
                Line("Kepribadian", d.persona.name)
            }
        }
        Spacer(Modifier.height(12.dp))
        Reveal(3) { Body("Hitunganmu mulai dari nol lagi tepat 1 Januari ${d.year + 1} pukul 00.00.", TextAlign.Center) }
        Spacer(Modifier.height(16.dp))
        Reveal(4) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillTextButton("Bagikan", onShare, Modifier.weight(1f), primary = true, accent = Color.White)
                PillTextButton("Tutup", onClose, Modifier.weight(1f), primary = false, accent = Color.White)
            }
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.width(96.dp))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
