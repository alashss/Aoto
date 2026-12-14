package com.jimz.jimztune.ui.components

import com.jimz.jimztune.ui.theme.PackShape

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.ui.theme.LocalCoverTheme

/** Status internet untuk daftar lagu: kalau offline, lagu yang belum diunduh tampil lebih gelap. Diisi oleh layar Koleksi. */
val LocalOnline = androidx.compose.runtime.compositionLocalOf { true }

/** Baris lagu standar (cover, judul, artis, ikon sudah diunduh, menu ⋮). */
@Composable
fun SongListRow(
    song: SearchItem,
    playing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    extraMenu: List<Pair<String, () -> Unit>> = emptyList()
) {
    val accent = LocalCoverTheme.current.accent
    val thumbShape = PackShape(6.dp)
    val online = LocalOnline.current
    val unavailable = !online && !AppGraph.downloads.isDownloaded(song.id)
    val selected = PosterPick.has(song)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (unavailable) 0.38f else 1f }
            .padding(horizontal = 8.dp, vertical = 0.dp)
            .clip(PackShape(8.dp))
            .background(if (selected) Color(0xFF22C55E).copy(alpha = 0.28f) else if (playing) accent.copy(alpha = 0.10f) else Color.Transparent)
            .bounceClick(0.98f, { PosterPick.toggle(song) }, { if (PosterPick.active) PosterPick.toggle(song) else onClick() })
            .padding(start = 8.dp, end = 0.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(48.dp).clip(thumbShape)) {
            AsyncImage(
                model = song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            val dl = AppGraph.downloads.active[song.id]
            if (dl != null && dl.error == null) {
                DownloadRingOverlay(dl.progress)
            } else if (playing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) { MiniEqualizer(color = accent) }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                song.title,
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 15.sp,
                fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                color = if (playing) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                (if (AppGraph.downloads.isDownloaded(song.id)) "⬇ " else "") + song.subtitle.substringBefore(" • "),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        SongMenuButton(song, extraItems = extraMenu)
    }
}
