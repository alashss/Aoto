package com.jimz.jimztune.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.library.MoodStore
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.OptionChip

/** Pilih mood untuk satu lagu. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodTagSheet(song: SearchItem, onDismiss: () -> Unit) {
    val store = AppGraph.mood
    val tags = store.tagsOf(song.id)
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).verticalScroll(rememberScrollState())) {
            Text("Mood lagu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(song.title, color = Color.White.copy(alpha = 0.6f), maxLines = 1, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(14.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MoodStore.MOODS.forEach { m -> OptionChip(m, m in tags, { store.toggle(song, m) }) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Daftar mood dengan jumlah lagu; ketuk untuk memutar acak. */
@Composable
fun MoodHubSheet(onDismiss: () -> Unit) {
    val store = AppGraph.mood
    val player: PlayerViewModel = viewModel()
    val ctx = LocalContext.current
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).verticalScroll(rememberScrollState())) {
            Text("Putar per mood", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Tandai lagu lewat menu titik tiga, Tandai mood.", color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            MoodStore.MOODS.forEach { m ->
                val n = store.count(m)
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = n > 0) {
                        player.play(store.songsFor(m).shuffled(), 0)
                        onDismiss()
                    }.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(m, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), color = if (n > 0) Color.White else Color.White.copy(alpha = 0.35f))
                    Text(if (n > 0) "$n lagu · putar acak" else "kosong", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.55f))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
