package com.jimz.jimztune.ui.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.stats.PlayLog
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.theme.PackShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private class Rarity(val name: String, val emoji: String, val hint: String, val color: Color)

private val COMMON = Rarity("Biasa", "🎵", "Lagu yang sering kamu putar", Color(0xFF94A3B8))
private val RARE = Rarity("Langka", "💎", "Jarang kamu putar belakangan ini", Color(0xFF38BDF8))
private val EPIC = Rarity("Epik", "🔮", "Baru sekali dua kali kamu putar", Color(0xFFA855F7))
private val LEGEND = Rarity("Harta Karun", "👑", "Belum pernah kamu putar sama sekali!", Color(0xFFFBBF24))

/**
 * Gacha Lagu: mesin putar yang mengundi satu lagu dari favorit dan playlistmu. Makin jarang kamu mendengarnya,
 * makin langka hasilnya, jadi ini cara seru menemukan lagu yang sudah lama terlupakan.
 */
@Composable
fun GachaSheet(onDismiss: () -> Unit) {
    val player: PlayerViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val pool: List<SearchItem> = remember {
        (AppGraph.library.favorites + AppGraph.library.playlists.flatMap { it.songs }).distinctBy { it.id }
    }
    val plays: Map<String, Int> = remember {
        try { PlayLog.topSongs(LocalDate.of(2000, 1, 1), LocalDate.now(), 5000).associate { it.id to it.plays } } catch (_: Exception) { emptyMap() }
    }
    fun rarityOf(s: SearchItem): Rarity = when (plays[s.id] ?: 0) { 0 -> LEGEND; in 1..2 -> EPIC; in 3..8 -> RARE; else -> COMMON }

    var shown by remember { mutableStateOf<SearchItem?>(null) }
    var result by remember { mutableStateOf<SearchItem?>(null) }
    var spinning by remember { mutableStateOf(false) }
    val pop = remember { Animatable(1f) }

    fun spin() {
        if (spinning || pool.isEmpty()) return
        spinning = true; result = null
        scope.launch {
            // Pilihan berbobot: lagu yang jarang diputar punya peluang sedikit lebih besar supaya hadiahnya terasa.
            val weights = pool.map { 1.0 + 1.5 / (1 + (plays[it.id] ?: 0)) }
            var r = Math.random() * weights.sum()
            var win = pool.last()
            for (i in pool.indices) { r -= weights[i]; if (r <= 0) { win = pool[i]; break } }
            var wait = 40L
            repeat(26) { shown = pool.random(); delay(wait); wait += 9L }
            shown = win; result = win; spinning = false
            pop.snapTo(0.8f); pop.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessLow))
        }
    }

    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 22.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            ToolHeader(Icons.Rounded.Casino, "Gacha Lagu", "Putar mesin, dapatkan lagu kejutan")
            Spacer(Modifier.height(18.dp))
            if (pool.isEmpty()) {
                Text("Belum ada lagu di favorit atau playlist. Tambahkan beberapa lagu dulu, lalu kembali ke sini.", fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                return@Column
            }
            val rar = result?.let { rarityOf(it) }
            val frame = rar?.color ?: Color.White.copy(alpha = 0.2f)
            Box(
                Modifier.fillMaxWidth(0.72f).aspectRatio(1f)
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .clip(PackShape(26.dp)).background(Color.White.copy(alpha = 0.08f))
                    .border(if (rar != null) 4.dp else 1.dp, frame, PackShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                val s = shown
                if (s?.thumbnailUrl != null) AsyncImage(model = s.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (spinning) 0.7f else 1f })
                else Text("🎰", fontSize = 72.sp)
            }
            Spacer(Modifier.height(16.dp))
            val r = result
            if (r != null && rar != null) {
                Text("${rar.emoji} ${rar.name.uppercase()}", fontSize = 15.sp, fontWeight = FontWeight.Black, color = rar.color, letterSpacing = 2.sp)
                Text(r.title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center, maxLines = 2)
                Text(r.subtitle.substringBefore(" • "), fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Text(rar.hint, fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillTextButton("Putar lagi", { spin() }, Modifier.weight(1f), primary = false)
                    PillTextButton("Putar lagu ini", { player.play(listOf(r), 0); onDismiss() }, Modifier.weight(1f))
                }
            } else {
                Text(if (spinning) "Mengundi…" else "Siap mengundi dari ${pool.size} lagu", fontSize = 15.sp, color = Color.White.copy(alpha = 0.8f))
                Spacer(Modifier.height(16.dp))
                PillTextButton(if (spinning) "Berputar…" else "Putar mesin", { spin() }, Modifier.fillMaxWidth(), enabled = !spinning)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
