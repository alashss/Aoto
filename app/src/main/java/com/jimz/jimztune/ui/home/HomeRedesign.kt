package com.jimz.jimztune.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.stats.ListenLevel
import com.jimz.jimztune.ui.ranking.RankAvatar
import com.jimz.jimztune.ui.theme.JimzBlueSoft
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import com.jimz.jimztune.ui.theme.PackCircle
import com.jimz.jimztune.ui.theme.PackShape

/** Header Beranda: avatar + sapaan + nama, lalu tombol peringkat, notifikasi, dan cari. Ringkas, tanpa kartu besar. */
@Composable
internal fun HomeHeader(
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenRanking: () -> Unit,
    showRanking: Boolean
) {
    val profile = AppGraph.profile.profile
    val name = (profile?.displayName ?: "Pengguna").substringBefore("@").ifBlank { "Pengguna" }
    val accent = profile?.accent ?: JimzBlueSoft
    val unread = AppGraph.remote.unreadCount()
    val level = ListenLevel.level(AppGraph.listen.totalSeconds)
    LaunchedEffect(Unit) { AppGraph.listen.refresh() }

    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.clip(PackCircle).clickable(onClick = onOpenProfile)) { RankAvatar(profile?.avatarUrl, name, 44.dp, ring = accent) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(greeting(), fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f), maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Lv $level", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B0B12),
                    modifier = Modifier.clip(PackCircle).background(accent).padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        com.jimz.jimztune.ui.stats.RewindButton()
        if (showRanking) IconButton(onClick = onOpenRanking) { Icon(Icons.Rounded.EmojiEvents, "Peringkat", tint = Color(0xFFFFC857)) }
        IconButton(onClick = onOpenAnnouncements) {
            Box {
                Icon(Icons.Rounded.Notifications, "Pengumuman")
                if (unread > 0) Box(Modifier.size(9.dp).clip(PackCircle).background(Color(0xFFFF4D5E)).align(Alignment.TopEnd))
            }
        }
        IconButton(onClick = onOpenSearch) { Icon(Icons.Rounded.Search, "Cari") }
    }
}

/** Baris chip: Acak semua + suasana. Ketuk suasana = langsung memutar campuran lagunya. */
@Composable
internal fun HomeChips(busy: String?, onPick: (label: String, query: String) -> Unit, onShuffle: () -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val accent = LocalCoverTheme.current.accent
        Row(
            Modifier.clip(PackCircle).background(accent).clickable(onClick = onShuffle).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF0B0B12), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Acak semua", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0B0B12))
        }
        var studio by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        if (studio) com.jimz.jimztune.ui.tools.ToolsHubSheet(onDismiss = { studio = false })
        Row(
            Modifier.clip(PackCircle).background(Color.White.copy(alpha = 0.10f)).clickable { studio = true }.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Studio", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        MOODS.forEach { (label, query) ->
            val loading = busy == label
            Text(
                if (loading) "$label…" else label, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                color = if (loading) JimzBlueSoft else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.clip(PackCircle).background(Color.White.copy(alpha = 0.10f))
                    .clickable(enabled = busy == null) { onPick(label, query) }.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/** Akses cepat ala Spotify: kisi 2 kolom, tiap petak = sampul kecil + judul. Sampai 6 lagu. */
@Composable
internal fun QuickGrid(songs: List<SearchItem>, currentId: String?, onPlay: (List<SearchItem>, Int) -> Unit) {
    val list = songs.take(6)
    val accent = LocalCoverTheme.current.accent
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        list.chunked(2).forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { c, song ->
                    val playing = song.id == currentId
                    Row(
                        Modifier.weight(1f).height(56.dp).clip(PackShape(8.dp))
                            .background(if (playing) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.09f))
                            .clickable { onPlay(list, r * 2 + c) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(song.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp))
                        Text(
                            song.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            color = if (playing) accent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }
                }
                if (row.size < 2) Spacer(Modifier.weight(1f))
            }
        }
    }
}
