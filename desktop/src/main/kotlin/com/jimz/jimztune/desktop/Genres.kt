package com.jimz.jimztune.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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

internal class GenreDef(val name: String, val emoji: String, val query: String, val c1: Color, val c2: Color)

internal val GenreList = listOf(
    GenreDef("Pop", "🎤", "lagu pop hits", Color(0xFFE8457C), Color(0xFF8E2DE2)),
    GenreDef("Hip-Hop", "🎧", "hip hop rap hits", Color(0xFFF59E0B), Color(0xFFB45309)),
    GenreDef("Rock", "🎸", "lagu rock terbaik", Color(0xFFDC2626), Color(0xFF7F1D1D)),
    GenreDef("Indie", "🌿", "lagu indie indonesia", Color(0xFF10B981), Color(0xFF047857)),
    GenreDef("R&B", "💜", "r&b soul hits", Color(0xFF8B5CF6), Color(0xFF4C1D95)),
    GenreDef("Dangdut", "🥁", "dangdut terbaru", Color(0xFFEC4899), Color(0xFFBE123C)),
    GenreDef("Jazz", "🎷", "jazz santai", Color(0xFF0EA5E9), Color(0xFF1E3A8A)),
    GenreDef("K-Pop", "⭐", "K-pop hits", Color(0xFFF472B6), Color(0xFF6366F1)),
    GenreDef("EDM", "⚡", "EDM dance hits", Color(0xFF22D3EE), Color(0xFF7C3AED)),
    GenreDef("Santai", "☕", "lagu santai", Color(0xFF34D399), Color(0xFF0F766E)),
    GenreDef("Galau", "🌧", "lagu galau", Color(0xFF64748B), Color(0xFF1E293B)),
    GenreDef("Semangat", "🔥", "lagu semangat", Color(0xFFFB923C), Color(0xFFDC2626)),
    GenreDef("Akustik", "🪕", "lagu akustik", Color(0xFFD97706), Color(0xFF78350F)),
    GenreDef("Lo-Fi", "🌙", "lofi chill beats", Color(0xFF818CF8), Color(0xFF312E81)),
    GenreDef("Metal", "🤘", "metal terbaik", Color(0xFF52525B), Color(0xFF09090B)),
    GenreDef("Reggae", "🌴", "reggae hits", Color(0xFF84CC16), Color(0xFFCA8A04))
)

@Composable
private fun GenreCard(g: GenreDef, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(104.dp).clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(g.c1, g.c2)))
            .glassClick(RoundedCornerShape(22.dp), Color.Transparent, Color(0x22FFFFFF), true, 1.03f, onClick).padding(16.dp)
    ) {
        Text(g.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.TopStart).fillMaxWidth(0.8f))
        Text(g.emoji, fontSize = 38.sp, modifier = Modifier.align(Alignment.BottomEnd))
    }
}

/** Grid kartu genre; jumlah kolom menyesuaikan lebar. */
@Composable
private fun GenreGrid(onPick: (GenreDef) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cols = (maxWidth / 180.dp).toInt().coerceIn(2, 6)
        val rows = GenreList.chunked(cols)
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            item { ThSectionHeader("Jelajahi semua") }
            items(rows.size) { r ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (c in 0 until cols) {
                        val g = rows[r].getOrNull(c)
                        if (g != null) GenreCard(g, Modifier.weight(1f)) { onPick(g) } else Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchPage() {
    var q by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<Song>?>(null) }
    var label by remember { mutableStateOf("") }
    var fromGenre by remember { mutableStateOf(false) }
    var lastQuery by remember { mutableStateOf("") }
    val counter = remember { IntArray(1) }
    val scope = rememberCoroutineScope()

    fun doSearch(query: String, title: String, genre: Boolean) {
        counter[0]++
        val my = counter[0]
        busy = true; err = null; results = null; label = title; fromGenre = genre; lastQuery = query
        scope.launch {
            try {
                val r = Net.search(query)
                if (my == counter[0]) { results = r; if (r.isEmpty()) err = "Tidak ada hasil untuk \"$title\"." }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (my == counter[0]) err = "Gagal mencari: ${e.message ?: e::class.simpleName}"
            } finally {
                if (my == counter[0]) busy = false
            }
        }
    }
    fun reset() { counter[0]++; busy = false; err = null; results = null; fromGenre = false; label = "" }
    fun submit() { val t = q.trim(); if (t.isNotEmpty()) doSearch(t, t, false) }
    LaunchedEffect(Nav.searchQuery) {
        val pending = Nav.searchQuery
        if (pending != null) { Nav.searchQuery = null; q = pending; doSearch(pending.trim(), pending.trim(), false) }
    }

    val showGrid = !busy && err == null && results == null

    Column(Modifier.fillMaxSize()) {
        Title("Cari")
        Spacer(Modifier.height(12.dp))
        ThSearchField(q, { q = it; if (it.isEmpty()) reset() }, "Judul lagu atau artis", { submit() }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        if (fromGenre || results != null || err != null || busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (fromGenre) {
                    Box(Modifier.size(36.dp).glassClick(CircleShape, High, ThHover) { reset() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Text(if (label.isEmpty()) "Hasil" else label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                val rs = results
                if (rs != null && rs.isNotEmpty()) ThButton("Putar semua", { Engine.playList(rs, 0) }, icon = Icons.Rounded.PlayArrow)
            }
            Spacer(Modifier.height(10.dp))
        }
        when {
            busy -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(22.dp), color = Accent, strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text("Mencari...", color = Mid, fontSize = 14.sp)
            }
            err != null -> ThMessageCard(err.orEmpty(), null, "Coba lagi", { doSearch(lastQuery, label, fromGenre) }, isError = results == null && !(err.orEmpty().startsWith("Tidak")))
            results != null -> {
                val list = results.orEmpty()
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(list, key = { i, s -> "$i-${s.id}" }) { i, s ->
                        SongRow(s, playing = Engine.current?.id == s.id, onClick = { Engine.playList(list, i) }) { SongMenu(s) }
                    }
                }
            }
            showGrid -> GenreGrid { g -> q = ""; doSearch(g.query, g.name, true) }
            else -> {}
        }
    }
}
