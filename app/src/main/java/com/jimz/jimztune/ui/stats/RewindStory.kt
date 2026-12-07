package com.jimz.jimztune.ui.stats

import androidx.compose.animation.core.FastOutSlowInEasing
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
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) { RewindStory(year, onDismiss) }
}

@Composable
private fun RewindStory(year: Int, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val data = remember(year) { Snapshot.withoutReadObservation { Rewind.load(year) } }
    val pageCount = if (data.isEmpty) 1 else 11
    val pager = rememberPagerState(pageCount = { pageCount })
    var paused by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val page = pager.currentPage

    LaunchedEffect(page) { progress = 0f }
    LaunchedEffect(page, paused, pageCount) {
        if (page == 0 || page >= pageCount - 1 || paused) return@LaunchedEffect
        val start = progress
        animate(start, 1f, animationSpec = tween(((1f - start) * SLIDE_MS).toInt().coerceAtLeast(1), easing = LinearEasing)) { v, _ -> progress = v }
        if (pager.currentPage == page) withContext(NonCancellable) { pager.animateScrollToPage(page + 1) }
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
                            if (o.x < size.width * 0.3f) { if (cur > 0) pager.animateScrollToPage(cur - 1) }
                            else if (cur < pageCount - 1) pager.animateScrollToPage(cur + 1)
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
                        val off = abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                        alpha = 1f - off * 0.55f
                        scaleX = 1f - off * 0.06f
                        scaleY = 1f - off * 0.06f
                    }
            ) {
                if (data.isEmpty) EmptySlide(data) else when (i) {
                    0 -> IntroSlide(data)
                    1 -> TotalSlide(data)
                    2 -> CalendarSlide(data)
                    3 -> MonthsSlide(data)
                    4 -> TopSongSlide(data)
                    5 -> SongListSlide(data)
                    6 -> TopArtistSlide(data)
                    7 -> ArtistListSlide(data)
                    8 -> WeekSlide(data)
                    9 -> PersonaSlide(data)
                    else -> FinalSlide(data, onClose) {
                        val bmp = ShareImage.render(
                            story = true,
                            accent = rwPalettes[1].second.toArgb(),
                            heading = "Aoto Rewind ${data.year}",
                            big = num(data.minutes),
                            bigCaption = "menit mendengarkan · ${data.persona.name}",
                            sections = listOf(
                                ShareImage.Section("Lagu teratas", data.songs.map { it.title }),
                                ShareImage.Section("Artis teratas", data.artists.map { it.name })
                            )
                        )
                        ShareImage.share(context, bmp, "rewind")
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
                    Modifier.size(34.dp).clip(PackCircle).background(Color.Black.copy(alpha = 0.25f)).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

// ---------------------------------------------------------------- bagian bersama

@Composable
private fun RwFrame(index: Int, content: @Composable BoxScope.() -> Unit) {
    val (c0, c1) = rwPalettes[index % rwPalettes.size]
    val t = rememberInfiniteTransition(label = "rwBg")
    val drift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift")
    val spin by t.animateFloat(0f, 1f, infiniteRepeatable(tween(40000, easing = LinearEasing)), label = "spin")
    val mq by t.animateFloat(0f, 1f, infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "marquee")
    val tm = rememberTextMeasurer()
    val unit = "REWIND ${Rewind.year}  •  AOTO  •  "
    val mqStyle = androidx.compose.ui.text.TextStyle(fontSize = 96.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.07f))
    val unitW = remember(unit) { tm.measure(unit, mqStyle).size.width.toFloat().coerceAtLeast(100f) }
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(c0, lerp(c0, c1, 0.55f), c1)))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            // Pita teks raksasa yang bergulir pelan di belakang isi slide: ke kiri di atas, ke kanan di bawah.
            var mx = -mq * unitW
            while (mx < w) { drawText(tm, unit, Offset(mx, h * 0.10f), mqStyle, softWrap = false, maxLines = 1); mx += unitW }
            mx = -unitW + mq * unitW
            while (mx < w) { drawText(tm, unit, Offset(mx, h * 0.80f), mqStyle, softWrap = false, maxLines = 1); mx += unitW }
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.20f), Color.Transparent), center = Offset(w * (0.95f - 0.12f * drift), h * (0.06f + 0.05f * drift)), radius = w * 0.8f),
                radius = w * 0.8f, center = Offset(w * (0.95f - 0.12f * drift), h * (0.06f + 0.05f * drift))
            )
            // Gelembung kecil yang melayang naik pelan-pelan.
            for (k in 0 until 14) {
                val seed = (k * 7919 + index * 104729) % 1000 / 1000f
                val ph = (spin * (1.5f + (k % 4)) + seed) % 1f
                val x = w * ((k * 0.137f + seed * 0.6f) % 1f)
                val y = h * (1.05f - ph * 1.15f)
                val r = (6f + (k % 5) * 5f) * (0.6f + 0.4f * sqrt(ph))
                drawCircle(Color.White.copy(alpha = 0.10f * (1f - abs(ph - 0.5f) * 1.6f).coerceAtLeast(0f)), r * 2f, Offset(x, y))
            }
        }
        Box(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(start = 28.dp, end = 28.dp, top = 74.dp, bottom = 28.dp),
            content = content
        )
    }
}

@Composable
private fun Reveal(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val a by animateFloatAsState(if (go) 1f else 0f, tween(560, delayMillis = 120 + index * 140, easing = FastOutSlowInEasing), label = "reveal")
    Box(modifier.graphicsLayer { alpha = a; translationY = (1f - a) * 46f }) { content() }
}

@Composable
private fun Kicker(text: String) =
    Text(text.uppercase(), fontSize = 12.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.78f))

@Composable
private fun Huge(text: String, size: Int = 54, align: TextAlign = TextAlign.Start) =
    Text(text, fontSize = size.sp, lineHeight = (size * 1.02f).sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = align)

@Composable
private fun Body(text: String, align: TextAlign = TextAlign.Start) =
    Text(text, fontSize = 17.sp, lineHeight = 24.sp, color = Color.White.copy(alpha = 0.88f), textAlign = align)

@Composable
private fun rememberProgress(ms: Int = 1500, delay: Int = 300): Float {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val p by animateFloatAsState(if (go) 1f else 0f, tween(ms, delayMillis = delay, easing = FastOutSlowInEasing), label = "rwProg")
    return p
}

@Composable
private fun RwAvatar(name: String, size: Dp) {
    var url by remember(name) { mutableStateOf(ArtistPhotos.cached(name)) }
    LaunchedEffect(name) { if (url == null) url = ArtistPhotos.fetch(name) }
    Box(
        Modifier.size(size).clip(PackCircle).background(Color.White.copy(alpha = 0.22f)),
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

/** Huruf muncul satu per satu dengan pantulan (kinetic type). */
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

/** Cincin yang memancar keluar seperti gelombang suara. */
@Composable
private fun PulseRings(size: Dp, color: Color = Color.White) {
    val t = rememberInfiniteTransition(label = "rings")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "ringP")
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        for (k in 0 until 3) {
            val q = (p + k / 3f) % 1f
            drawCircle(color.copy(alpha = (1f - q) * 0.38f), r * (0.55f + 0.45f * q), center, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
        }
    }
}

private val confettiColors = listOf(Color(0xFFFFD84A), Color(0xFFFF5FA8), Color(0xFF6FE7FF), Color(0xFFA3E635), Color.White, Color(0xFFFF8A4C))

/** Letusan konfeti dari tengah layar. */
@Composable
private fun Confetti(startMs: Long = 0L) {
    var t by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(Unit) {
        delay(startMs)
        animate(0f, 1f, animationSpec = tween(3400, easing = LinearEasing)) { v, _ -> t = v }
    }
    if (t < 0f) return
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        for (i in 0 until 80) {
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

@Composable
private fun IntroSlide(d: RewindData) = RwFrame(0) {
    val t = rememberInfiniteTransition(label = "vinyl")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "rot")
    // Sinar yang berputar pelan dari bawah piringan.
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width * 0.5f, size.height * 0.72f)
        for (k in 0 until 18) {
            val a = (rot / 360f * 2 * PI + k * 2 * PI / 18).toFloat()
            drawLine(Color.White.copy(alpha = 0.06f), c, Offset(c.x + cos(a) * size.height, c.y + sin(a) * size.height), size.width * 0.07f)
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Aoto") }
        Spacer(Modifier.height(8.dp))
        Kinetic("Rewind", 76, startMs = 250)
        Kinetic("${d.year}", 112, Color(0xFF6FE7FF), startMs = 800)
        Spacer(Modifier.height(14.dp))
        Reveal(3) { Body("Tahun musikmu, dalam satu cerita. Ketuk untuk lanjut.") }
        Spacer(Modifier.height(36.dp))
        Reveal(4, Modifier.align(Alignment.CenterHorizontally)) {
            Canvas(Modifier.size(180.dp).graphicsLayer { rotationZ = rot }) {
                val c = center; val r = size.minDimension / 2
                drawCircle(Color(0xFF05070F), r, c)
                for (g in 1..7) drawCircle(Color.White.copy(alpha = 0.07f), r * (0.36f + g * 0.08f), c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
                drawCircle(Brush.sweepGradient(listOf(Color(0xFF2F6BFF), Color(0xFF6FE7FF), Color(0xFF2F6BFF)), c), r * 0.34f, c)
                drawCircle(Color(0xFF05070F), r * 0.06f, c)
                drawArc(Color.White.copy(alpha = 0.14f), -30f, 40f, true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
            }
        }
    }
}

@Composable
private fun TotalSlide(d: RewindData) = RwFrame(1) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val shown by animateIntAsState(if (go) d.minutes else 0, tween(2000, delayMillis = 300, easing = FastOutSlowInEasing), label = "count")
    val films = d.minutes / 120
    val days = d.minutes / 1440f
    Confetti(startMs = 2300)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Tahun ini kamu mendengarkan") }
        Spacer(Modifier.height(6.dp))
        Text(num(shown), fontSize = 84.sp, lineHeight = 84.sp, fontWeight = FontWeight.Black, color = Color.White)
        Reveal(2) { Text("menit musik", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        Spacer(Modifier.height(16.dp))
        Reveal(3) {
            Body(
                if (d.minutes >= 1440) "Itu sekitar ${"%.1f".format(ID, days)} hari nonstop, atau setara $films film berdurasi 2 jam."
                else "Setara kira-kira ${films.coerceAtLeast(1)} film berdurasi 2 jam."
            )
        }
        Spacer(Modifier.height(26.dp))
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
private fun Chip(big: String, small: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(PackShape(18.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(big, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1)
        Text(small, fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f), maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CalendarSlide(d: RewindData) = RwFrame(2) {
    val p = rememberProgress(2200, 500)
    val first = LocalDate.of(d.year, 1, 1)
    val total = first.lengthOfYear()
    val offset = first.dayOfWeek.value - 1
    val cols = ceil((total + offset) / 7.0).toInt()
    val maxSec = (d.byDay.values.maxOrNull() ?: 1).toFloat()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Kebiasaanmu") }
        Spacer(Modifier.height(8.dp))
        Reveal(1) { Huge("${d.activeDays} hari\nbersama musik", 46) }
        Spacer(Modifier.height(24.dp))
        Canvas(Modifier.fillMaxWidth().aspectRatio(cols / 7f)) {
            val cell = size.width / cols
            val pad = cell * 0.14f
            for (i in 0 until total) {
                val col = (i + offset) / 7; val row = (i + offset) % 7
                val key = first.plusDays(i.toLong()).toString()
                val s = d.byDay[key] ?: 0
                val vis = (i.toFloat() / total) < p
                val a = if (!vis) 0f else if (s < 60) 0.10f else 0.30f + 0.70f * sqrt((s / maxSec).coerceIn(0f, 1f))
                drawRoundRect(Color.White.copy(alpha = a), Offset(col * cell + pad, row * cell + pad), Size(cell - pad * 2, cell - pad * 2), CornerRadius(cell * 0.2f))
            }
        }
        Spacer(Modifier.height(22.dp))
        Reveal(3) { Body("Rangkaian terpanjangmu: ${d.bestRun} hari berturut-turut.") }
    }
}

@Composable
private fun MonthsSlide(d: RewindData) = RwFrame(3) {
    val p = rememberProgress(1400, 400)
    val max = (d.monthSec.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
    val peak = d.peakMonth
    val letters = "JFMAMJJASOND"
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Bulan puncakmu") }
        Spacer(Modifier.height(8.dp))
        Reveal(1) { Huge(monthName(peak), 52) }
        Reveal(2) { Body("${dur(d.monthSec[peak] / 60)} musik di bulan ini.") }
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth().height(230.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            for (m in 0 until 12) {
                val h = (d.monthSec[m] / max * p).coerceIn(0f, 1f)
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(0.88f * h + 0.015f).clip(PackShape(8.dp))
                            .background(if (m == peak) Color.White else Color.White.copy(alpha = 0.38f))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("${letters[m]}", fontSize = 12.sp, fontWeight = if (m == peak) FontWeight.Black else FontWeight.Medium, color = Color.White.copy(alpha = if (m == peak) 1f else 0.7f))
                }
            }
        }
    }
}

@Composable
private fun TopSongSlide(d: RewindData) = RwFrame(4) {
    val s = d.songs.first()
    val t = rememberInfiniteTransition(label = "halo")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "haloRot")
    val pop = rememberProgress(800, 200)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Lagu nomor satumu") }
        Spacer(Modifier.height(22.dp))
        Box(Modifier.graphicsLayer { scaleX = 0.7f + 0.3f * pop; scaleY = 0.7f + 0.3f * pop }, contentAlignment = Alignment.Center) {
            PulseRings(380.dp)
            Box(
                Modifier.size(272.dp).graphicsLayer { rotationZ = rot }.clip(PackCircle)
                    .background(Brush.sweepGradient(listOf(Color.White, Color.White.copy(alpha = 0.1f), Color.White)))
            )
            Cover(s.art, 250.dp, 20.dp)
        }
        Spacer(Modifier.height(24.dp))
        Reveal(1) { Text(s.title, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        Reveal(2) { Text(s.artist, fontSize = 17.sp, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Spacer(Modifier.height(14.dp))
        Reveal(3) { Body("Diputar ${num(s.plays)} kali, ${dur(s.seconds / 60)}.", TextAlign.Center) }
    }
}

@Composable
private fun SongListSlide(d: RewindData) = RwFrame(5) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Lima lagu teratas") }
        Spacer(Modifier.height(8.dp))
        Reveal(1) { Huge("Soundtrack\ntahunmu", 44) }
        Spacer(Modifier.height(22.dp))
        d.songs.forEachIndexed { i, s ->
            Reveal(2 + i) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.width(34.dp))
                    Cover(s.art, 50.dp, 10.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(s.artist, fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${num(s.plays)}x", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

@Composable
private fun TopArtistSlide(d: RewindData) = RwFrame(6) {
    val a = d.artists.first()
    val pop = rememberProgress(800, 200)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Artis yang paling menemanimu") }
        Spacer(Modifier.height(22.dp))
        Box(Modifier.graphicsLayer { scaleX = 0.6f + 0.4f * pop; scaleY = 0.6f + 0.4f * pop }, contentAlignment = Alignment.Center) {
            PulseRings(340.dp)
            Box(Modifier.size(236.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.25f)))
            RwAvatar(a.name, 214.dp)
        }
        Spacer(Modifier.height(22.dp))
        Reveal(1) { Text(a.name, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        Spacer(Modifier.height(10.dp))
        Reveal(2) { Body("${d.topArtistShare}% dari seluruh waktu dengarmu. Totalnya ${dur(a.seconds / 60)}.", TextAlign.Center) }
    }
}

@Composable
private fun ArtistListSlide(d: RewindData) = RwFrame(7) {
    val p = rememberProgress(1300, 500)
    val max = d.artists.first().seconds.coerceAtLeast(1).toFloat()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Lima artis teratas") }
        Spacer(Modifier.height(8.dp))
        Reveal(1) { Huge("Suara yang\nkamu pilih", 44) }
        Spacer(Modifier.height(24.dp))
        d.artists.forEachIndexed { i, a ->
            Reveal(2 + i) {
                Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.width(26.dp))
                        Text(a.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(dur(a.seconds / 60), fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.18f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(((a.seconds / max) * p).coerceIn(0.02f, 1f)).clip(PackCircle).background(Color.White))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekSlide(d: RewindData) = RwFrame(8) {
    val p = rememberProgress(1300, 400)
    val max = (d.weekdaySec.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
    val peak = d.peakWeekday
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Hari favoritmu") }
        Spacer(Modifier.height(8.dp))
        Reveal(1) { Huge(dayName(peak), 54) }
        Reveal(2) { Body("Hari paling ramai musikmu sepanjang tahun.") }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth().height(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            for (w in 0 until 7) {
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(0.85f * (d.weekdaySec[w] / max * p).coerceIn(0f, 1f) + 0.02f).clip(PackShape(10.dp))
                            .background(if (w == peak) Color.White else Color.White.copy(alpha = 0.36f))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(dayName(w).take(3), fontSize = 11.sp, color = Color.White.copy(alpha = if (w == peak) 1f else 0.75f), fontWeight = if (w == peak) FontWeight.Black else FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        d.busiestDay?.let { day ->
            Reveal(4) {
                Column(Modifier.fillMaxWidth().clip(PackShape(20.dp)).background(Color.White.copy(alpha = 0.16f)).padding(16.dp)) {
                    Text("Hari tersibukmu", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                    Text("${day.dayOfMonth} ${monthName(day.monthValue - 1)}", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text(dur(d.busiestSec / 60) + " nonstop-ish", fontSize = 14.sp, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

@Composable
private fun PersonaSlide(d: RewindData) = RwFrame(9) {
    val t = rememberInfiniteTransition(label = "badge")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "badgeRot")
    val pop = rememberProgress(900, 300)
    Confetti(startMs = 700)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Kepribadian dengarmu") }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(200.dp).graphicsLayer { scaleX = pop; scaleY = pop }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = rot }) {
                val c = center; val r = size.minDimension / 2
                drawCircle(Brush.sweepGradient(listOf(Color.White, Color(0xFFFFD27A), Color.White, Color(0xFFFF8A4C), Color.White), c), r, c)
            }
            Box(Modifier.size(180.dp).clip(PackCircle).background(rwPalettes[9].first), contentAlignment = Alignment.Center) {
                Text(d.persona.name.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString(""), fontSize = 64.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
        Spacer(Modifier.height(24.dp))
        Reveal(1) { Huge(d.persona.name, 40, TextAlign.Center) }
        Spacer(Modifier.height(10.dp))
        Reveal(2) { Body(d.persona.tagline, TextAlign.Center) }
        Spacer(Modifier.height(20.dp))
        Reveal(3) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                d.persona.traits.forEach {
                    Text(it, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.clip(PackCircle).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 16.dp, vertical = 7.dp))
                }
            }
        }
    }
}

@Composable
private fun FinalSlide(d: RewindData, onClose: () -> Unit, onShare: () -> Unit) = RwFrame(10) {
    Confetti(startMs = 300)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Reveal(0) { Kicker("Rewind ${d.year}") }
        Spacer(Modifier.height(8.dp))
        Reveal(1) { Huge("Terima kasih\nsudah menemani", 40) }
        Spacer(Modifier.height(22.dp))
        Reveal(2) {
            Column(
                Modifier.fillMaxWidth().clip(PackShape(24.dp)).background(Color.White.copy(alpha = 0.14f)).border(1.dp, Color.White.copy(alpha = 0.25f), PackShape(24.dp)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
        Spacer(Modifier.height(16.dp))
        Reveal(3) { Body("Hitunganmu mulai dari nol lagi tepat 1 Januari ${d.year + 1} pukul 00.00. Sampai ketemu di Rewind berikutnya.") }
        Spacer(Modifier.height(22.dp))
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
