package com.jimz.jimztune.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Rak horizontal kartu lagu dengan panah kiri/kanan (roda mouse tidak menggulir baris horizontal). */
@Composable
internal fun ThShelfRow(title: String, songs: List<Song>, keyPrefix: String) {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Column {
        ThSectionHeader(title) {
            RoundBtn(Icons.Rounded.ChevronLeft, "Geser kiri", { scope.launch { state.animateScrollToItem((state.firstVisibleItemIndex - 3).coerceAtLeast(0)) } }, size = 34.dp)
            Spacer(Modifier.width(4.dp))
            RoundBtn(Icons.Rounded.ChevronRight, "Geser kanan", { scope.launch { state.animateScrollToItem((state.firstVisibleItemIndex + 3).coerceAtMost((songs.size - 1).coerceAtLeast(0))) } }, size = 34.dp)
        }
        Spacer(Modifier.height(6.dp))
        LazyRow(state = state) {
            itemsIndexed(songs, key = { i, s -> "$keyPrefix$i${s.id}" }) { i, s -> ThSongCard(s, { Engine.playList(songs, i) }) }
        }
    }
}

@Composable
private fun HmHero(songs: List<Song>, shelfTitle: String) {
    val s = songs.first()
    val shape = RoundedCornerShape(28.dp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cov = if (maxWidth > 640.dp) 184.dp else 120.dp
        Row(
            Modifier.fillMaxWidth().clip(shape)
                .background(Brush.linearGradient(listOf(Accent.copy(alpha = 0.55f), Color(0x331A1244), Color(0x220F1330))))
                .border(1.dp, Color(0x26FFFFFF), shape).padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Cover(s.thumb, cov, corner = 22.dp)
            Spacer(Modifier.width(24.dp))
            Column(Modifier.weight(1f)) {
                Text("PILIHAN UTAMA  ·  ${shelfTitle.uppercase()}", color = Color(0xFFE3E8FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Text(s.title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(s.artist, color = Color(0xFFD9DEF5), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThButton("Putar", { Engine.shuffle = false; Engine.playList(songs, 0) }, icon = Icons.Rounded.PlayArrow)
                    Spacer(Modifier.width(10.dp))
                    ThButton("Acak", { Engine.shuffle = true; Engine.playList(songs, songs.indices.random()) }, icon = Icons.Rounded.Shuffle, filled = false)
                }
            }
        }
    }
}

@Composable
internal fun HomePage() {
    LaunchedEffect(Unit) { HomeFeed.ensure() }
    val hour = java.time.LocalTime.now().hour
    val greet = when { hour < 11 -> "Selamat pagi"; hour < 15 -> "Selamat siang"; hour < 18 -> "Selamat sore"; else -> "Selamat malam" }
    val name = Auth.session?.email?.substringBefore("@").orEmpty()
    val st = Streak.info()
    val today = LocalDate.now()
    val weekTop = remember(PlayLog.version) { PlayLog.topSongs(today.minusDays(6), today, 8).map { it.toSong() } }
    val feed = HomeFeed.data
    val loading = HomeFeed.loading
    val waiting = loading || !HomeFeed.tried
    val heroDef = HomeFeed.defs.firstOrNull { !feed[it.key].isNullOrEmpty() }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(26.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (name.isEmpty()) greet else "$greet, $name", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Mau dengar apa hari ini?", color = Mid, fontSize = 14.sp)
                }
                Box(Modifier.size(38.dp).clip(CircleShape).thHover(CircleShape, High).clickable(enabled = !loading) { HomeFeed.refresh() }, contentAlignment = Alignment.Center) {
                    if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Accent, strokeWidth = 2.dp)
                    else Icon(Icons.Rounded.Refresh, "Segarkan", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        item {
            if (heroDef != null) HmHero(feed[heroDef.key].orEmpty(), heroDef.title)
            else if (waiting) ThSkeletonBox(Modifier.fillMaxWidth().height(232.dp))
            else ThMessageCard("Gagal memuat rekomendasi", "Periksa koneksi internet, lalu coba lagi.", "Coba lagi", { HomeFeed.refresh() })
        }
        if (st.current > 0 || st.listenedToday) item { StreakCard(st) }
        if (Store.history.isNotEmpty()) item { ThShelfRow("Terakhir diputar", Store.history.take(12).toList(), "h") }
        if (weekTop.isNotEmpty()) item { ThShelfRow("Paling sering minggu ini", weekTop, "w") }
        if (Store.favorites.isNotEmpty()) item { ThShelfRow("Favoritmu", Store.favorites.take(12).toList(), "f") }
        for (d in HomeFeed.defs) {
            val l = feed[d.key]
            if (!l.isNullOrEmpty()) item(key = "feed-${d.key}") { ThShelfRow(d.title, l, "r${d.key}") }
            else if (waiting) item(key = "skel-${d.key}") { ThSkeletonShelf() }
        }
        if (!waiting && feed.isNotEmpty() && HomeFeed.hasMissing()) item {
            ThMessageCard("Beberapa rak gagal dimuat", null, "Coba lagi", { HomeFeed.refresh() })
        }
    }
}
