package com.jimz.jimztune.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.data.lyrics.LyricsState
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.SheetTitle

/**
 * Daftar semua sumber lirik. Sumber yang punya lirik untuk lagu ini bisa dipilih; yang tidak ada tampil pudar
 * dan tidak bisa ditekan. "Otomatis" kembali ke pilihan terbaik.
 */
@Composable
fun LyricSourceSheet(
    state: LyricsState.Ready,
    songTitle: String,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            SheetTitle(Icons.Rounded.AutoAwesome, "Sumber lirik", subtitle = songTitle.ifBlank { null }, modifier = Modifier.padding(horizontal = 4.dp))

            SourceRow(
                title = "Otomatis",
                subtitle = "Sekarang: " + (state.sources.firstOrNull { it.index == state.optionIndex }?.name ?: state.lyrics.source),
                selected = false,
                enabled = true,
                auto = true,
                onClick = {
                    onPick(0)
                    onDismiss()
                }
            )
            // Hanya sumber yang benar-benar punya lirik untuk lagu ini; yang kosong disembunyikan.
            state.sources.filter { it.index >= 0 }.forEach { s ->
                val ok = true
                SourceRow(
                    title = s.name,
                    subtitle = s.kind,
                    selected = ok && s.index == state.optionIndex,
                    enabled = ok,
                    auto = false,
                    onClick = {
                        onPick(s.index)
                        onDismiss()
                    }
                )
            }
            Spacer(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun SourceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    auto: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected || auto) FontWeight.Bold else FontWeight.Medium,
                color = Color.White
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
        }
        Spacer(Modifier.width(12.dp))
        if (selected) Icon(Icons.Rounded.Check, contentDescription = "Dipakai", tint = Color.White, modifier = Modifier.size(22.dp))
    }
}
