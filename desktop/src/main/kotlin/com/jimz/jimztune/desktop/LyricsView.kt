package com.jimz.jimztune.desktop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private class LyLayoutHolder { var layout: TextLayoutResult? = null }

/** Indeks baris aktif (baris terakhir yang mulainya <= tMs), -1 kalau belum ada. */
private fun lyActiveIndex(lines: List<LyLine>, tMs: Long): Int {
    var lo = 0
    var hi = lines.size - 1
    var ans = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (lines[mid].timeMs <= tMs) {
            ans = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return ans
}

/** Isian 0..1 per karakter: tiap kata terisi dari kiri ke kanan sesuai waktunya. */
private fun lyCharProgress(line: LyLine, tMs: Float): FloatArray {
    val n = line.text.length
    val prog = FloatArray(n)
    val ws = line.words
    if (ws.isEmpty()) {
        for (i in 0 until n) prog[i] = 1f
        return prog
    }
    var cursor = 0
    var lastDone = tMs >= ws[0].startMs
    for (w in ws) {
        val cs = w.charStart.coerceIn(0, n)
        val ce = w.charEnd.coerceIn(cs, n)
        val gv = if (lastDone) 1f else 0f
        var i = cursor
        while (i < cs) {
            prog[i] = gv
            i++
        }
        val dur = (w.endMs - w.startMs).toFloat()
        val f = if (dur <= 0f) (if (tMs >= w.startMs) 1f else 0f) else ((tMs - w.startMs) / dur).coerceIn(0f, 1f)
        val cnt = ce - cs
        var k = 0
        while (k < cnt) {
            prog[cs + k] = (f * cnt - k).coerceIn(0f, 1f)
            k++
        }
        if (ce > cursor) cursor = ce
        lastDone = f >= 1f
    }
    val tail = if (lastDone) 1f else 0f
    var j = cursor
    while (j < n) {
        prog[j] = tail
        j++
    }
    return prog
}

/** Bentuk area yang sudah "tersorot"; persegi karakter bersebelahan digabung supaya tak ada garis halus. */
private fun lyFillPath(layout: TextLayoutResult, line: LyLine, tMs: Float): Path {
    val path = Path()
    val n = min(line.text.length, layout.layoutInput.text.length)
    val prog = lyCharProgress(line, tMs)
    var has = false
    var l = 0f
    var tp = 0f
    var r = 0f
    var b = 0f
    for (i in 0 until n) {
        val p = prog[i]
        if (p <= 0f) continue
        val bx = layout.getBoundingBox(i)
        val rr = bx.left + bx.width * p
        if (has && abs(bx.top - tp) < 0.5f && abs(bx.left - r) < 1f) {
            r = rr
            if (bx.bottom > b) b = bx.bottom
        } else {
            if (has) path.addRect(Rect(l, tp, r, b))
            has = true
            l = bx.left
            tp = bx.top
            r = rr
            b = bx.bottom
        }
    }
    if (has) path.addRect(Rect(l, tp, r, b))
    return path
}

@Composable
fun LyricsView(
    song: Song,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFF6C93FF),
    big: Boolean = true
) {
    var doc by remember(song.id) { mutableStateOf(LyStore.peek(song.id)) }
    var loading by remember(song.id) { mutableStateOf(LyStore.peek(song.id) == null) }
    var attempt by remember(song.id) { mutableIntStateOf(0) }

    LaunchedEffect(song.id, attempt) {
        if (attempt == 0 && doc != null) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val d = try {
            LyStore.load(song, attempt > 0)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        doc = d
        loading = false
    }

    Box(modifier = modifier) {
        val d = doc
        if (d != null) {
            LyBody(d, accent, big)
        } else if (loading) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = accent, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(12.dp))
                Text("Memuat lirik…", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Lirik tidak ditemukan", color = Color.White.copy(alpha = 0.9f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Lagu ini belum punya lirik di sumber yang tersedia.", color = Color(0xFF9EA6C4), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { attempt = attempt + 1 }) {
                    Text("Coba lagi", color = accent)
                }
            }
        }
    }
}

@Composable
private fun LyBody(doc: LyDoc, accent: Color, big: Boolean) {
    val clock = remember(doc) { mutableFloatStateOf(Engine.position) }

    // Jam halus: posisi pemutar diperhalus antar pembaruan supaya sorotan kata tidak melompat-lompat.
    LaunchedEffect(doc) {
        var lastPos = Engine.position
        var lastNs = 0L
        var running = false
        while (true) {
            if (Engine.playing) {
                androidx.compose.runtime.withFrameNanos { ns ->
                    val p = Engine.position
                    if (p != lastPos || !running) {
                        lastPos = p
                        lastNs = ns
                        running = true
                    }
                    val extra = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.6f)
                    clock.floatValue = p + extra
                }
            } else {
                running = false
                clock.floatValue = Engine.position
                delay(80)
            }
        }
    }

    val active by remember(doc) {
        derivedStateOf {
            if (!doc.synced) -1 else lyActiveIndex(doc.lines, (clock.floatValue * 1000f).toLong())
        }
    }

    val listState = rememberLazyListState()
    var heightPx by remember { mutableIntStateOf(0) }
    var firstScroll by remember(doc) { mutableStateOf(true) }
    val density = LocalDensity.current

    LaunchedEffect(doc, active) {
        if (active >= 0) {
            if (firstScroll) {
                firstScroll = false
                listState.scrollToItem(active)
            } else {
                listState.animateScrollToItem(active)
            }
        }
    }

    val topPad = with(density) { (heightPx * 0.30f).toDp() }
    val bottomPad = with(density) { (heightPx * 0.55f).toDp() }
    val fontSp = if (big) 30f else 20f

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().onSizeChanged { heightPx = it.height },
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = topPad, bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        itemsIndexed(doc.lines) { i, line ->
            LyLineItem(
                line = line,
                active = i == active,
                timed = doc.synced,
                clock = clock,
                fontSp = fontSp,
                accent = accent,
                big = big
            )
        }
        item {
            Text(
                "Sumber: ${doc.source}" + if (doc.synced) "" else " · tanpa sinkron waktu",
                color = Color.White.copy(alpha = 0.3f),
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 24.dp, start = 4.dp)
            )
        }
    }
}

@Composable
private fun LyLineItem(
    line: LyLine,
    active: Boolean,
    timed: Boolean,
    clock: FloatState,
    fontSp: Float,
    accent: Color,
    big: Boolean
) {
    if (line.text.isBlank()) {
        Spacer(Modifier.height(14.dp))
        return
    }
    val fontSize = fontSp.sp
    val scale by animateFloatAsState(if (active || !timed) 1f else 0.82f, tween(280))
    val fade by animateFloatAsState(if (active) 1f else 0f, tween(300))
    val holder = remember { LyLayoutHolder() }
    val source = remember { MutableInteractionSource() }
    val dim = Color.White.copy(alpha = if (timed) 0.34f else 0.85f)
    val sung = lerp(Color.White, accent, 0.18f)

    val clickMod = if (line.timeMs >= 0L) {
        Modifier.clickable(interactionSource = source, indication = null) { Engine.seek(line.timeMs / 1000f) }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickMod)
            .padding(vertical = if (big) 8.dp else 5.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
    ) {
        Text(
            text = line.text,
            color = dim,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = fontSize * 1.2f,
            textAlign = TextAlign.Start,
            onTextLayout = { holder.layout = it }
        )
        if (timed && (active || fade > 0.01f)) {
            Text(
                text = line.text,
                color = sung,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = fontSize * 1.2f,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .graphicsLayer { alpha = fade }
                    .drawWithContent {
                        val lay = holder.layout
                        if (lay == null) return@drawWithContent
                        if (line.words.isEmpty()) {
                            drawContent()
                            return@drawWithContent
                        }
                        val path = lyFillPath(lay, line, clock.floatValue * 1000f)
                        clipPath(path) { this@drawWithContent.drawContent() }
                    }
            )
        }
    }
}
