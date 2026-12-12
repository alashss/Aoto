package com.jimz.jimztune.ui.player

import com.jimz.jimztune.util.softBlur

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.lyrics.LyricLine
import com.jimz.jimztune.data.lyrics.Lyrics
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.theme.AppTheme
import com.jimz.jimztune.ui.theme.PackCircle
import com.jimz.jimztune.ui.theme.PackShape
import kotlinx.coroutines.isActive
import kotlin.math.max
import kotlin.math.sqrt

private const val KARAOKE_LEAD_MS = 120L

/** Waktu mulai/selesai tiap kata (indeks karakter) untuk satu baris, asli dari sumber atau diperkirakan dari panjang baris. */
private class KLine(val line: LyricLine, val endMs: Long, val ws: IntArray, val we: IntArray, val t0: LongArray, val t1: LongArray)

private fun buildKaraoke(lyrics: Lyrics): List<KLine> {
    val lines = lyrics.lines
    return lines.mapIndexed { i, l ->
        val next = lines.drop(i + 1).firstOrNull { it.text.isNotBlank() }?.timeMs ?: (l.timeMs + 5000)
        if (l.words.isNotEmpty()) {
            KLine(
                l, l.words.last().endMs,
                IntArray(l.words.size) { l.words[it].charStart }, IntArray(l.words.size) { l.words[it].charEnd },
                LongArray(l.words.size) { l.words[it].startMs }, LongArray(l.words.size) { l.words[it].endMs }
            )
        } else {
            val ws = LyricTiming.words(l.text)
            val dur = LyricTiming.sweepMs(l.text, next - l.timeMs)
            val total = max(ws.sumOf { it.weight.toDouble() }.toFloat(), 0.01f)
            var acc = 0f
            val t0 = LongArray(ws.size)
            val t1 = LongArray(ws.size)
            ws.forEachIndexed { k, w ->
                t0[k] = l.timeMs + (dur * acc / total).toLong()
                acc += w.weight
                t1[k] = l.timeMs + (dur * acc / total).toLong()
            }
            KLine(l, l.timeMs + dur, IntArray(ws.size) { ws[it].start }, IntArray(ws.size) { ws[it].end }, t0, t1)
        }
    }
}

/** Banyaknya karakter yang sudah "dinyanyikan" pada posisi [p]. */
private fun sungChars(k: KLine, p: Long): Int {
    var done = 0
    for (i in k.ws.indices) {
        if (p >= k.t1[i]) done = k.we[i]
        else if (p > k.t0[i]) {
            val f = (p - k.t0[i]).toFloat() / max(k.t1[i] - k.t0[i], 1L)
            return k.ws[i] + ((k.we[i] - k.ws[i]) * f).toInt()
        } else return done
    }
    return done
}

/**
 * Mode karaoke: lirik raksasa di tengah dengan isian per kata, pratinjau baris berikutnya, titik hitung mundur saat jeda
 * instrumen. Mikrofon (opsional) hanya mengukur apakah kamu bersuara tepat saat ada lirik; suara vokal asli lagu tidak
 * bisa dihilangkan.
 */
@Composable
fun KaraokeScreen(lyrics: Lyrics, songId: String, title: String, artist: String, onClose: () -> Unit) {
    val player: PlayerViewModel = viewModel()
    val st = player.ui
    val accent = LyricFonts.vivid(com.jimz.jimztune.AppGraph.lyricsPrefs, AppTheme.colors.accent)
    val lyricFont = LyricFonts.family(com.jimz.jimztune.AppGraph.lyricsPrefs.fontId)
    val ctx = LocalContext.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val ks = remember(lyrics) { buildKaraoke(lyrics) }
    val prefs = AppGraph.lyricsPrefs
    val offset = remember(songId, prefs.offsetVersion) { prefs.offsetMs(songId) }

    // Posisi halus: patokan dari pemutar, diperhalus per frame saat memutar.
    var base by remember { mutableLongStateOf(st.positionMs) }
    var baseAt by remember { mutableLongStateOf(System.nanoTime()) }
    var pos by remember { mutableLongStateOf(st.positionMs) }
    LaunchedEffect(st.positionMs, st.isPlaying) {
        base = st.positionMs; baseAt = System.nanoTime()
    }
    LaunchedEffect(st.isPlaying) {
        while (true) {
            androidx.compose.runtime.withFrameMillis {
                pos = if (st.isPlaying) base + (System.nanoTime() - baseAt) / 1_000_000 else base
            }
        }
    }
    val p = pos + KARAOKE_LEAD_MS + offset
    val active = ks.indexOfLast { it.line.timeMs <= p && it.line.text.isNotBlank() }
    val cur = ks.getOrNull(active)
    val inLine = cur != null && p <= cur.endMs + 600
    val nextIdx = ks.indexOfFirst { it.line.timeMs > p && it.line.text.isNotBlank() }
    val untilNext = if (nextIdx >= 0) ks[nextIdx].line.timeMs - p else Long.MAX_VALUE
    val countdown = !inLine && untilNext in 0..4000

    // ---------------------------------------------------------- mikrofon (opsional)
    var micOn by remember { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(0f) }
    var voiced by remember { mutableStateOf(false) }
    var hit by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { micOn = it }
    fun toggleMic() {
        if (micOn) { micOn = false; return }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) micOn = true
        else launcher.launch(Manifest.permission.RECORD_AUDIO)
    }
    LaunchedEffect(micOn) {
        if (!micOn) { level = 0f; voiced = false; return@LaunchedEffect }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val rate = 16000
            val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (min <= 0) return@withContext
            val rec = try {
                AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, max(min, 4096))
            } catch (_: Exception) { return@withContext }
            if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return@withContext }
            val buf = ShortArray(800)
            var floor = 400f
            try {
                rec.startRecording()
                while (this.isActive) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n <= 0) continue
                    var s = 0.0
                    for (i in 0 until n) s += buf[i].toDouble() * buf[i]
                    val rms = sqrt(s / n).toFloat()
                    // Lantai bising adaptif: turun cepat, naik pelan.
                    floor = if (rms < floor) rms * 0.3f + floor * 0.7f else floor * 0.998f + rms * 0.002f
                    voiced = rms > max(floor * 2.4f, 700f)
                    level = (rms / 6000f).coerceIn(0f, 1f)
                }
            } finally {
                try { rec.stop() } catch (_: Exception) {}
                rec.release()
            }
        }
    }
    LaunchedEffect(micOn, st.isPlaying) {
        while (micOn && st.isPlaying) {
            kotlinx.coroutines.delay(100)
            if (inLineNow(ks, pos + KARAOKE_LEAD_MS + offset)) {
                total++
                if (voiced) hit++
            }
        }
    }
    val score = if (total > 20) (hit * 100 / total).coerceIn(0, 100) else null

    val fx = com.jimz.jimztune.player.fx.AudioFx.state
    val cover = st.current?.thumbnailUrl
    val orb = androidx.compose.animation.core.rememberInfiniteTransition(label = "orb")
    val o1 by orb.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(9000, easing = androidx.compose.animation.core.LinearEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "o1")
    val beat by orb.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "bt")

    com.jimz.jimztune.ui.components.FullDialog(onClose = onClose) { insets ->
        Box(Modifier.fillMaxSize().background(Color(0xFF05050A))) {
            if (cover != null) {
                coil.compose.AsyncImage(
                    model = cover, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().androidx_blur(48).graphicsLayerAlpha(0.55f)
                )
            }
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.78f), Color.Black.copy(alpha = 0.95f))))
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.40f), Color.Transparent), Offset(size.width * (0.15f + 0.6f * o1), size.height * 0.18f), size.width * 0.8f), size.width * 0.8f, Offset(size.width * (0.15f + 0.6f * o1), size.height * 0.18f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF7C4DFF).copy(alpha = 0.28f), Color.Transparent), Offset(size.width * (0.9f - 0.6f * o1), size.height * 0.82f), size.width * 0.8f), size.width * 0.8f, Offset(size.width * (0.9f - 0.6f * o1), size.height * 0.82f))
            }
            Column(Modifier.fillMaxSize().padding(insets).padding(horizontal = 20.dp, vertical = 10.dp)) {
                // Kepala: sampul kecil, judul, skor mikrofon, tombol.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (cover != null) coil.compose.AsyncImage(model = cover, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.size(46.dp).clip(PackShape(12.dp)))
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp, maxLines = 1)
                        Text(artist, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp, maxLines = 1)
                    }
                    if (micOn) {
                        Text(if (score != null) "$score%" else "…", color = accent, fontWeight = FontWeight.Black, fontSize = 24.sp, modifier = Modifier.padding(end = 12.dp))
                    }
                    KBtn(if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff, 44, if (micOn) accent else Color.White.copy(alpha = 0.14f), if (micOn) Color.Black else Color.White) { toggleMic() }
                    Spacer(Modifier.size(8.dp))
                    KBtn(Icons.Rounded.Close, 44, Color.White.copy(alpha = 0.14f), Color.White, onClose)
                }
                if (micOn) {
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.1f))) {
                        Box(Modifier.fillMaxWidth(level.coerceAtLeast(0.02f)).height(5.dp).background(if (voiced) accent else Color.White.copy(alpha = 0.4f)))
                    }
                    Text("Skor = seberapa sering kamu bersuara saat ada lirik, bukan ketepatan nada. Pakai headset supaya suara speaker tidak terhitung.", color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                }

                // Lirik.
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!lyrics.synced) {
                        val plain = remember(lyrics) { lyrics.lines.map { it.text }.filter { it.isNotBlank() } }
                        Text("Lirik belum bersinkron, jadi tidak bisa mengikuti nyanyian. Kamu tetap bisa membacanya:", color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center, fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
                        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(plain.size) { i -> Text(plain[i], fontFamily = lyricFont, color = Color.White.copy(alpha = 0.92f), textAlign = TextAlign.Center, fontSize = 21.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    } else {
                        val prev = ks.getOrNull(active - 1)?.line?.text?.takeIf { active > 0 }
                        Text(prev.orEmpty(), color = Color.White.copy(alpha = 0.26f), fontSize = 18.sp, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.height(54.dp))
                        Spacer(Modifier.height(14.dp))
                        if (countdown) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.height(120.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(3) { d ->
                                    val lit = untilNext < (3 - d) * 1300L
                                    val sz by androidx.compose.animation.core.animateFloatAsState(if (lit) 30f else 18f, androidx.compose.animation.core.spring(0.4f, 500f), label = "dot")
                                    Box(Modifier.size(sz.dp).clip(PackCircle).background(if (lit) accent else Color.White.copy(alpha = 0.2f)))
                                }
                            }
                        } else if (cur != null) {
                            androidx.compose.animation.AnimatedContent(
                                targetState = active,
                                transitionSpec = { (androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(340)) { it / 2 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(340))) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)) },
                                label = "kline"
                            ) { _ ->
                                Text(karaokeText(cur, p, accent), fontFamily = lyricFont, fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                                    style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(accent.copy(alpha = 0.6f), Offset.Zero, 24f)))
                            }
                        } else {
                            Text("♪", color = Color.White.copy(alpha = 0.4f), fontSize = 44.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(ks.getOrNull(nextIdx)?.line?.text.orEmpty(), color = Color.White.copy(alpha = 0.5f), fontSize = 20.sp, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.height(60.dp))
                    }
                }

                // Pengatur vokal asli: 0% = suara penyanyi asli dihapus sepenuhnya dari pita tengah.
                Column(Modifier.fillMaxWidth().clip(PackShape(20.dp)).background(Color.White.copy(alpha = 0.09f)).padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🎤 Vokal asli", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text(if (fx.stemVocal <= 0.01f) "HILANG" else "${(fx.stemVocal * 100).toInt()}%", color = if (fx.stemVocal <= 0.01f) accent else Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }
                    androidx.compose.material3.Slider(
                        value = fx.stemVocal.coerceAtMost(1f), onValueChange = { v -> com.jimz.jimztune.player.fx.AudioFx.update { copy(stemVocal = (v * 20).toInt() / 20f) } }, valueRange = 0f..1f,
                        colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.18f))
                    )
                    Text("Geser ke 0% untuk menghilangkan suara penyanyi yang ada di tengah mix. Paling bersih di lagu stereo.", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    KBtn(Icons.Rounded.SkipPrevious, 52, Color.White.copy(alpha = 0.14f), Color.White) { player.previous() }
                    KBtn(Icons.Rounded.Replay, 52, Color.White.copy(alpha = 0.14f), Color.White) {
                        val t = cur?.line?.timeMs ?: 0L
                        player.seekTo((t - offset - 300).coerceAtLeast(0L))
                    }
                    Box(contentAlignment = Alignment.Center) {
                        if (st.isPlaying) Box(Modifier.size((70 + 16 * beat).dp).graphicsLayer { alpha = 0.35f * (1f - beat) }.clip(PackCircle).background(accent))
                        KBtn(if (st.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 68, accent, Color.Black) { player.togglePlay() }
                    }
                    KBtn(Icons.Rounded.SkipNext, 52, Color.White.copy(alpha = 0.14f), Color.White) { player.next() }
                }
            }
        }
    }
}

private fun inLineNow(ks: List<KLine>, p: Long): Boolean {
    val i = ks.indexOfLast { it.line.timeMs <= p && it.line.text.isNotBlank() }
    if (i < 0) return false
    return p <= ks[i].endMs
}

private fun karaokeText(k: KLine, p: Long, accent: Color): AnnotatedString {
    val text = k.line.text
    val done = sungChars(k, p).coerceIn(0, text.length)
    return buildAnnotatedString {
        withStyle(SpanStyle(color = accent)) { append(text.substring(0, done)) }
        withStyle(SpanStyle(color = Color.White.copy(alpha = 0.9f))) { append(text.substring(done)) }
    }
}

private fun Color.compositeOver(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

@Composable
private fun KBtn(icon: ImageVector, size: Int, bg: Color, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(PackCircle).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size((size * 0.5f).dp)) }
}

private fun Modifier.androidx_blur(r: Int): Modifier = this.then(Modifier.softBlur(r.dp))
private fun Modifier.graphicsLayerAlpha(a: Float): Modifier = this.graphicsLayer { alpha = a }
