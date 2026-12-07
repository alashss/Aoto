package com.jimz.jimztune.ui.components

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.ui.theme.LocalCoverTheme

/**
 * Pemilih baris lirik bersama (poster lirik dan catatan lagu): kolom cari, penanda baris yang sedang diputar,
 * dan nomor urut pada baris yang dipilih. Pemanggil menentukan aturan pilih lewat [orderOf] dan [onTap].
 *
 * [orderOf] mengembalikan nomor urut (1, 2, ...) kalau baris terpilih, atau 0 kalau tidak.
 */
@Composable
fun LyricLinePicker(
    lines: List<String>,
    orderOf: (Int) -> Int,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    currentIndex: Int = -1,
    state: LazyListState = rememberLazyListState(),
    accent: Color = LocalCoverTheme.current.accent
) {
    var query by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current
    val shown = remember(lines, query) {
        val q = query.trim().lowercase()
        lines.withIndex().filter { q.isEmpty() || it.value.lowercase().contains(q) }
    }
    androidx.compose.foundation.layout.Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .clip(PackShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
            Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                if (query.isEmpty()) Text("Cari kata di lirik", color = Color.White.copy(alpha = 0.4f), fontSize = 14.sp)
                BasicTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(accent), modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) Icon(
                Icons.Rounded.Close, "Hapus", tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp).clickable { query = "" }
            )
        }
        if (shown.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                Text("Tidak ada baris yang cocok", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
            }
        }
        LazyColumn(state = state, modifier = Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
            itemsIndexed(shown, key = { _, e -> e.index }) { _, e ->
                val order = orderOf(e.index)
                val on = order > 0
                val bg by animateColorAsState(if (on) accent.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.05f), tween(180), label = "llp")
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(PackShape(14.dp))
                        .background(bg)
                        .clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onTap(e.index) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(22.dp).clip(PackCircle).background(if (on) accent else Color.White.copy(alpha = 0.12f)),
                        Alignment.Center
                    ) {
                        if (on) Text("$order", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        e.value, color = Color.White, fontSize = 15.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f).padding(start = 12.dp)
                    )
                    if (e.index == currentIndex) Text("sekarang", color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
