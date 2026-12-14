package com.jimz.jimztune.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.components.JimzBottomSheet

private val GREEN = Color(0xFF22C55E)

/**
 * Langkah pertama Poster foto, dibuka dari menu titik tiga sebuah lagu: pilih sampai 4 lagu dari daftar tempat lagu itu
 * berada (playlist/album yang sedang dibuka), lalu lanjut ke editor. Kalau tidak ada daftar, dipakai antrean pemutar.
 */
@Composable
fun PosterSongPicker(first: SearchItem, siblings: List<SearchItem>, onDismiss: () -> Unit) {
    val player: PlayerViewModel = viewModel()
    val pool = remember(siblings, player.ui.queue) {
        (listOf(first) + siblings.ifEmpty { player.ui.queue }).filter { it.id.isNotBlank() }.distinctBy { it.id }
    }
    val picked = remember { mutableStateListOf(first.id) }
    var editor by remember { mutableStateOf(false) }
    if (editor) {
        PhotoPosterScreen(picked.mapNotNull { id -> pool.firstOrNull { it.id == id } }, onClose = { editor = false; onDismiss() })
        return
    }
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("Poster foto", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Pilih sampai 4 lagu untuk kartu di fotomu (${picked.size}/4)", color = Color.White.copy(0.6f), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(pool, key = { it.id }) { s ->
                    val on = s.id in picked
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (on) GREEN.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
                            .clickable {
                                if (on) { if (picked.size > 1) picked.remove(s.id) }
                                else if (picked.size < 4) picked.add(s.id)

                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(s.thumbnailUrl, null, Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                            Text(s.subtitle.substringBefore(" • "), maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White.copy(0.6f), style = MaterialTheme.typography.bodySmall)
                        }
                        Box(
                            Modifier.size(24.dp).clip(RoundedCornerShape(12.dp)).background(if (on) GREEN else Color.White.copy(0.15f)),
                            contentAlignment = Alignment.Center
                        ) { if (on) Text("✓", color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { editor = true }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Lanjut: pilih foto & atur posisi") }
            Spacer(Modifier.height(20.dp))
        }
    }
}
