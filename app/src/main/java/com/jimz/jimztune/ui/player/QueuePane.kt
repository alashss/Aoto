package com.jimz.jimztune.ui.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import com.jimz.jimztune.player.parseDurationMs
import com.jimz.jimztune.ui.components.SongMenuButton
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.height
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.jimz.jimztune.data.model.SearchItem

private fun formatTotal(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** Satu baris antrean + kunci stabil (lagu yang sama bisa muncul dua kali, jadi id saja tidak cukup). */
private class QueueEntry(val key: String, val item: SearchItem)

private fun List<SearchItem>.toEntries(): List<QueueEntry> {
    val seen = HashMap<String, Int>()
    return map { item ->
        val n = seen.getOrDefault(item.id, 0)
        seen[item.id] = n + 1
        QueueEntry("${item.id}#$n", item)
    }
}

/**
 * Isi tab Antrean.
 * - Ikon garis tiga di kanan: tahan lalu geser untuk memindah posisi lagu.
 * - Geser baris dari kanan ke kiri: hapus lagu dari antrean.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QueuePane(
    queue: List<SearchItem>,
    queueIndex: Int,
    sourceName: String?,
    onSkipTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit
) {
    val white70 = Color.White.copy(alpha = 0.7f)
    val listState = rememberLazyListState()

    // Salinan lokal supaya posisi langsung ikut jari saat menggeser; baru dikirim ke pemutar saat dilepas.
    val local = remember { mutableStateListOf<QueueEntry>().apply { addAll(queue.toEntries()) } }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var fingerDelta by remember { mutableFloatStateOf(0f) }   // gerakan jari sejak mulai menahan
    var scrolled by remember { mutableFloatStateOf(0f) }      // total gulir otomatis sejak mulai menahan
    var pointerY by remember { mutableFloatStateOf(0f) }      // posisi jari di dalam daftar
    var startOffset by remember { mutableFloatStateOf(0f) }   // posisi baris di layar saat mulai ditahan
    var viewportH by remember { mutableFloatStateOf(0f) }
    var ghostEntry by remember { mutableStateOf<QueueEntry?>(null) }
    var itemH by remember { mutableFloatStateOf(0f) }
    // LazyColumn mengikat posisi gulir ke baris kunci pertama yang terlihat; kalau baris itu dipindah, daftar ikut loncat.
    // Posisi gulir dicatat sebelum dipindah lalu dikembalikan.
    var restoreScroll by remember { mutableStateOf<IntArray?>(null) }
    LaunchedEffect(restoreScroll) {
        restoreScroll?.let {
            listState.scrollToItem(it[0], it[1])
            restoreScroll = null
        }
    }
    // Baris tidak dipindah selama digeser: hanya baris yang dipegang mengikuti jari dan baris lain bergeser satu slot.
    // Urutan baru baru diterapkan saat dilepas, jadi tidak ada loncatan atau saling tumpuk.
    val dragTarget = if (draggedKey != null && itemH > 0f && local.isNotEmpty())
        (dragStartIndex + Math.round((fingerDelta + scrolled) / itemH)).coerceIn(0, local.lastIndex) else -1

    // Gulir otomatis saat jari menahan di dekat tepi atas / bawah daftar. Seluruh status ada di sini (bukan di baris),
    // jadi tetap jalan walau baris yang dipegang sudah tergulir keluar layar.
    LaunchedEffect(draggedKey) {
        while (draggedKey != null) {
            val edge = itemH * 0.6f
            val step = when {
                pointerY < edge -> -10f
                viewportH > 0f && pointerY > viewportH - edge -> 10f
                else -> 0f
            }
            if (step != 0f) scrolled += listState.scrollBy(step)
            androidx.compose.runtime.withFrameNanos { }
        }
    }

    LaunchedEffect(queue) {
        if (draggedKey == null) {
            local.clear()
            local.addAll(queue.toEntries())
        }
    }
    // Saat tab Antrean dibuka, langsung gulir ke lagu yang sedang diputar.
    LaunchedEffect(Unit) { listState.scrollToItem(queueIndex.coerceAtLeast(0)) }

    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnRemove by rememberUpdatedState(onRemove)

    Column(modifier = Modifier.fillMaxSize()) {
        val totalSec = local.sumOf { parseDurationMs(it.item.durationText) / 1000 }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Antrean", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                if (sourceName != null) {
                    Text(
                        "Ikut berubah dengan playlist “$sourceName”",
                        style = MaterialTheme.typography.labelSmall, color = white70,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                "${local.size} lagu" + if (totalSec > 0) " • " + formatTotal(totalSec) else "",
                style = MaterialTheme.typography.labelMedium,
                color = white70
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { viewportH = it.height.toFloat() }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            // Hanya bagian kanan baris (pegangan) yang memulai geser urutan.
                            val handleZone = size.width - 56.dp.toPx()
                            val hit = if (offset.x >= handleZone) {
                                listState.layoutInfo.visibleItemsInfo.firstOrNull { offset.y >= it.offset && offset.y < it.offset + it.size }
                            } else null
                            val k = hit?.key as? String
                            val idx = if (k != null) local.indexOfFirst { it.key == k } else -1
                            if (hit != null && idx >= 0) {
                                itemH = hit.size.toFloat()
                                startOffset = hit.offset.toFloat()
                                dragStartIndex = idx
                                fingerDelta = 0f
                                scrolled = 0f
                                pointerY = offset.y
                                ghostEntry = local[idx]
                                draggedKey = k
                            }
                        },
                        onDrag = { change, amount ->
                            if (draggedKey != null) {
                                change.consume()
                                fingerDelta += amount.y
                                pointerY += amount.y
                            }
                        },
                        onDragEnd = {
                            val start = dragStartIndex
                            val end = if (draggedKey != null && itemH > 0f && start >= 0) {
                                (start + Math.round((fingerDelta + scrolled) / itemH)).coerceIn(0, local.lastIndex)
                            } else start
                            val wasDragging = draggedKey != null
                            if (wasDragging && start >= 0 && end >= 0 && start != end) {
                                restoreScroll = intArrayOf(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
                                local.add(end, local.removeAt(start))
                                currentOnMove(start, end)
                            }
                            draggedKey = null
                            ghostEntry = null
                            fingerDelta = 0f
                            scrolled = 0f
                            dragStartIndex = -1
                        },
                        onDragCancel = {
                            draggedKey = null
                            ghostEntry = null
                            fingerDelta = 0f
                            scrolled = 0f
                            dragStartIndex = -1
                        }
                    )
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Transparent, 0.05f to Color.Black, 0.9f to Color.Black, 1f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                itemsIndexed(local, key = { _, e -> e.key }) { index, entry ->
                    val active = index == queueIndex
                    val dragging = entry.key == draggedKey
                    val shiftTarget = when {
                        dragging || dragTarget < 0 -> 0f
                        dragStartIndex < dragTarget && index in (dragStartIndex + 1)..dragTarget -> -itemH
                        dragStartIndex > dragTarget && index in dragTarget until dragStartIndex -> itemH
                        else -> 0f
                    }
                    val shift by androidx.compose.animation.core.animateFloatAsState(
                        shiftTarget,
                        if (draggedKey != null) androidx.compose.animation.core.tween(140) else androidx.compose.animation.core.snap(),
                        label = "queueShift"
                    )

                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                val i = local.indexOfFirst { it.key == entry.key }
                                if (i >= 0) {
                                    local.removeAt(i)
                                    currentOnRemove(i)
                                }
                                true
                            } else false
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = draggedKey == null,
                        modifier = Modifier
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer {
                                alpha = if (dragging) 0f else 1f
                                translationY = if (dragging) 0f else shift
                            },
                        backgroundContent = {
                            if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFB3261E)),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Hapus dari antrean",
                                        tint = Color.White,
                                        modifier = Modifier.padding(end = 20.dp)
                                    )
                                }
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (dragging) Modifier.shadow(8.dp, RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (dragging) Color(0xFF2A2F45) else if (active) Color.White.copy(alpha = 0.09f) else Color.Transparent)
                                .clickable { onSkipTo(local.indexOfFirst { it.key == entry.key }.coerceAtLeast(0)) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                                if (active) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = "Sedang diputar", modifier = Modifier.size(18.dp))
                                } else {
                                    Text(
                                        "%02d".format(index + 1),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            AsyncImage(
                                model = entry.item.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    entry.item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = white70,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val dur = entry.item.durationText.orEmpty()
                            if (dur.isNotBlank()) {
                                Text(dur, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                            }
                            SongMenuButton(
                                song = entry.item,
                                modifier = Modifier.size(36.dp),
                                tint = white70,
                                extraItems = listOf("Hapus dari antrean" to {
                                    val i = local.indexOfFirst { it.key == entry.key }
                                    if (i >= 0) {
                                        local.removeAt(i)
                                        currentOnRemove(i)
                                    }
                                })
                            )
                            // Pegangan geser: tahan lalu seret naik / turun.
                            Icon(
                                Icons.Rounded.DragHandle,
                                contentDescription = "Tahan lalu geser untuk memindah",
                                tint = white70,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(26.dp)
                            )
                        }
                    }
                }
            }

            // Salinan baris yang sedang dipegang: mengikuti jari, di atas daftar.
            val g = ghostEntry
            if (g != null) {
                val maxY = (viewportH - itemH).coerceAtLeast(0f)
                val gy = (startOffset + fingerDelta).coerceIn(0f, maxY)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { androidx.compose.ui.unit.IntOffset(0, gy.roundToInt()) }
                        .height(with(androidx.compose.ui.platform.LocalDensity.current) { itemH.toDp() })
                        .shadow(10.dp, RoundedCornerShape(12.dp))
                        .background(Color(0xFF2A2F45), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "%02d".format((if (dragTarget >= 0) dragTarget else 0) + 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    AsyncImage(
                        model = g.item.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(g.item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(g.item.subtitle, style = MaterialTheme.typography.bodySmall, color = white70, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.DragHandle, contentDescription = null, tint = white70, modifier = Modifier.padding(horizontal = 8.dp).size(26.dp))
                }
            }
        }
    }
}
