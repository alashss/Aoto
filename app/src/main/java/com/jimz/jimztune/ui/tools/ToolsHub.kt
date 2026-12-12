package com.jimz.jimztune.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.theme.PackShape

private class Tool(val id: String, val emoji: String, val title: String, val sub: String, val c1: Color, val c2: Color)

private val TOOLS = listOf(
    Tool("fx", "🎚️", "Lab suara", "Kecilkan bass, vokal, gitar", Color(0xFF6D5BFF), Color(0xFF22D3EE)),
    Tool("quiz", "🎯", "Tebak lirik", "10 ronde, ada streak", Color(0xFFFF5C8A), Color(0xFFFF9A3C)),
    Tool("mood", "🌈", "Putar per mood", "Galau sampai pesta", Color(0xFF14B8A6), Color(0xFF84CC16)),
    Tool("ring", "🔔", "Nada dering", "Potong lagu unduhan", Color(0xFFF59E0B), Color(0xFFEF4444)),
    Tool("rewind", "🎞️", "Aoto Rewind", "Rangkuman setahun", Color(0xFF2563EB), Color(0xFFA855F7)),
    Tool("gacha", "🎰", "Gacha lagu", "Undi lagu kejutan", Color(0xFFF59E0B), Color(0xFFDB2777)),
    Tool("car", "🚗", "Mode mobil", "Tombol raksasa", Color(0xFF0EA5E9), Color(0xFF1E293B))
)

/** Pusat semua alat: satu lembar berisi kartu beranimasi untuk tiap fitur. */
@Composable
fun ToolsHubSheet(onDismiss: () -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    when (open) {
        "fx" -> com.jimz.jimztune.ui.player.AudioFxSheet(onDismiss = { open = null })
        "quiz" -> LyricQuizScreen(onClose = { open = null })
        "mood" -> MoodHubSheet(onDismiss = { open = null })
        "ring" -> RingtoneMakerSheet(onDismiss = { open = null })
        "rewind" -> com.jimz.jimztune.ui.stats.RewindSettingsSheet(onDismiss = { open = null })
        "gacha" -> GachaSheet(onDismiss = { open = null })
        "car" -> com.jimz.jimztune.ui.player.CarModeScreen(onClose = { open = null })
    }
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
            ToolHeader(Icons.Rounded.AutoAwesome, "Studio Aoto", "Semua alat seru di satu tempat")
            Spacer(Modifier.height(16.dp))
            TOOLS.chunked(2).forEachIndexed { r, row ->
                Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { c, t ->
                        Stagger(r * 2 + c, Modifier.weight(1f)) {
                            Column(
                                Modifier.fillMaxWidth().heightIn(min = 124.dp).clip(PackShape(22.dp))
                                    .background(Brush.linearGradient(listOf(t.c1, t.c2)))
                                    .pressable { open = t.id }.padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(t.emoji, fontSize = 32.sp)
                                Spacer(Modifier.height(14.dp))
                                Column {
                                    Text(t.title, fontWeight = FontWeight.Black, fontSize = 16.sp, color = Color.White)
                                    Text(t.sub, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                }
            }
            Text("Mode karaoke dan Poster lirik ada di layar pemutar, tab lirik (ikon mikrofon dan palet di pojok kanan atas).", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
            Spacer(Modifier.height(20.dp))
        }
    }
}
