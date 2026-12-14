package com.jimz.jimztune.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.data.model.SearchItem

/**
 * Pilih lagu untuk Poster foto dari daftar mana pun: tahan lama satu lagu (hijau), ketuk lagu lain sampai 4,
 * lalu tombol Poster di bilah bawah membuka editor.
 */
object PosterPick {
    val items = mutableStateListOf<SearchItem>()
    var editor by mutableStateOf(false)
    val active: Boolean get() = items.isNotEmpty()
    fun has(s: SearchItem) = items.any { it.id == s.id }
    fun toggle(s: SearchItem) {
        if (has(s)) items.removeAll { it.id == s.id }
        else if (items.size < 4) items.add(s)
    }
    fun clear() { items.clear(); editor = false }
}

/** Dipasang sekali di tingkat aplikasi: bilah pilihan + editor. */
@Composable
fun PosterPickHost() {
    if (PosterPick.editor && PosterPick.active) {
        com.jimz.jimztune.ui.tools.PhotoPosterScreen(PosterPick.items.toList(), onClose = { PosterPick.clear() })
    }
    if (PosterPick.active && !PosterPick.editor) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 150.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp)).background(Color(0xFF16161F)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("${PosterPick.items.size}/4 dipilih", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 8.dp))
                TextButton(onClick = { PosterPick.clear() }) { Text("Batal") }
                Button(onClick = { PosterPick.editor = true }) { Text("Poster") }
            }
        }
    }
}
