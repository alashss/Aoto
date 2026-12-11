package com.jimz.jimztune.ui.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.library.MoodStore
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.theme.PackShape

private val MOOD_STYLE = mapOf(
    "Galau" to Pair("😢", Color(0xFF5B7DB1)), "Semangat" to Pair("🔥", Color(0xFFFF7A59)),
    "Fokus" to Pair("🎯", Color(0xFF2EC4B6)), "Santai" to Pair("🌿", Color(0xFF6FCF97)),
    "Pesta" to Pair("🎉", Color(0xFFFF5CA8)), "Romantis" to Pair("💕", Color(0xFFFF6B8B)),
    "Nostalgia" to Pair("📼", Color(0xFFC49A6C))
)

@Composable
private fun MoodCard(mood: String, selected: Boolean, count: Int?, modifier: Modifier, onClick: () -> Unit) {
    val (emoji, color) = MOOD_STYLE[mood] ?: Pair("🎵", Color.Gray)
    val bg by animateColorAsState(if (selected) color else color.copy(alpha = 0.16f), label = "mb")
    val pop by animateFloatAsState(if (selected) 1.04f else 1f, spring(0.4f, 500f), label = "mp")
    val dim = count == 0
    Column(
        modifier.graphicsLayer { scaleX = pop; scaleY = pop; alpha = if (dim) 0.45f else 1f }
            .clip(PackShape(20.dp))
            .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = if (selected) 0.7f else 0.08f))))
            .border(1.dp, color.copy(alpha = if (selected) 0f else 0.5f), PackShape(20.dp))
            .pressable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(emoji, fontSize = 30.sp)
        Spacer(Modifier.height(8.dp))
        Text(mood, fontWeight = FontWeight.Black, fontSize = 16.sp, color = if (selected) Color.Black else Color.White)
        if (count != null) Text(if (count > 0) "$count lagu" else "kosong", fontSize = 12.sp, color = if (selected) Color.Black.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.6f))
    }
}

/** Pilih mood untuk satu lagu. */
@Composable
fun MoodTagSheet(song: SearchItem, onDismiss: () -> Unit) {
    val store = AppGraph.mood
    val tags = store.tagsOf(song.id)
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
            ToolHeader(Icons.Rounded.Mood, "Mood lagu", song.title)
            Spacer(Modifier.height(16.dp))
            MoodStore.MOODS.chunked(2).forEachIndexed { r, row ->
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEachIndexed { c, m ->
                        Stagger(r * 2 + c, Modifier.weight(1f)) { MoodCard(m, m in tags, null, Modifier.fillMaxWidth()) { store.toggle(song, m) } }
                    }
                    if (row.size == 1) Box(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** Daftar mood dengan jumlah lagu; ketuk untuk memutar acak. */
@Composable
fun MoodHubSheet(onDismiss: () -> Unit) {
    val store = AppGraph.mood
    val player: PlayerViewModel = viewModel()
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
            ToolHeader(Icons.Rounded.Mood, "Putar per mood", "Tandai lagu lewat menu titik tiga, lalu putar sesuai suasana")
            Spacer(Modifier.height(16.dp))
            MoodStore.MOODS.chunked(2).forEachIndexed { r, row ->
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEachIndexed { c, m ->
                        val n = store.count(m)
                        Stagger(r * 2 + c, Modifier.weight(1f)) {
                            MoodCard(m, false, n, Modifier.fillMaxWidth()) {
                                if (n > 0) { player.play(store.songsFor(m).shuffled(), 0); onDismiss() }
                            }
                        }
                    }
                    if (row.size == 1) Box(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
