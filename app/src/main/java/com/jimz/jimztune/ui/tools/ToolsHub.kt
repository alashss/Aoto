package com.jimz.jimztune.ui.tools

import androidx.compose.foundation.background
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.jimz.jimztune.ui.theme.PackCircle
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
    Tool("rewind", "🎞️", "Aoto Rewind", "Rangkuman setahun", Color(0xFF2563EB), Color(0xFFA855F7)),
    Tool("gacha", "🎰", "Gacha lagu", "Undi lagu kejutan", Color(0xFFF59E0B), Color(0xFFDB2777)),
    Tool("car", "🚗", "Mode mobil", "Tombol raksasa", Color(0xFF0EA5E9), Color(0xFF1E293B)),
    Tool("photo", "🖼️", "Poster foto", "Kartu lagu di fotomu, ada versi live", Color(0xFFEC4899), Color(0xFF8B5CF6)),
    Tool("scan", "📷", "Kode lagu", "Pindai QR untuk putar, atau buat kodemu", Color(0xFF10B981), Color(0xFF0EA5E9))
)

/**
 * Studio Aoto: halaman penuh (bukan lembar kecil) dengan kepala beranimasi, kartu unggulan Lab suara, dan kartu alat
 * yang masuk bergantian. Dibuka dari tombol di Beranda atau dari Setelan.
 */
@Composable
fun ToolsHubSheet(onDismiss: () -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    when (open) {
        "fx" -> com.jimz.jimztune.ui.player.AudioFxSheet(onDismiss = { open = null })
        "quiz" -> LyricQuizScreen(onClose = { open = null })
        "mood" -> MoodHubSheet(onDismiss = { open = null })
        "rewind" -> com.jimz.jimztune.ui.stats.RewindSettingsSheet(onDismiss = { open = null })
        "gacha" -> GachaSheet(onDismiss = { open = null })
        "car" -> com.jimz.jimztune.ui.player.CarModeScreen(onClose = { open = null })
        "photo" -> PhotoPosterScreen(emptyList(), onClose = { open = null })
        "scan" -> SongCodeSheet(onDismiss = { open = null })
    }
    com.jimz.jimztune.ui.components.FullDialog(onClose = onDismiss, extraBottom = 8.dp) { pad ->
        Box(Modifier.fillMaxSize().background(Color(0xFF0B0A14))) {
            StudioBackdrop()
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(pad).padding(horizontal = 18.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.1f)).pressable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                }
                Spacer(Modifier.height(18.dp))
                Stagger(0) {
                    Column {
                        Text("STUDIO", fontSize = 13.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFB020))
                        Text("Aoto", fontSize = 64.sp, lineHeight = 64.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Text("Mainan musik: utak-atik suara, tebak, undi, dan bikin poster.", fontSize = 14.sp, color = Color.White.copy(alpha = 0.65f))
                    }
                }
                Spacer(Modifier.height(20.dp))
                // Kartu unggulan lebar
                val feat = TOOLS.first()
                Stagger(1) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 140.dp).clip(PackShape(26.dp))
                            .background(Brush.linearGradient(listOf(feat.c1, feat.c2)))
                            .pressable { open = feat.id }.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("UNGGULAN", fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f))
                            Text(feat.title, fontWeight = FontWeight.Black, fontSize = 26.sp, color = Color.White)
                            Text(feat.sub + ". Vokal 0% membuang suara penyanyi dari tengah campuran.", fontSize = 13.sp, color = Color.White.copy(alpha = 0.88f))
                        }
                        Text(feat.emoji, fontSize = 56.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                TOOLS.drop(1).chunked(2).forEachIndexed { r, row ->
                    Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEachIndexed { c, t ->
                            Stagger(2 + r * 2 + c, Modifier.weight(1f)) {
                                Column(
                                    Modifier.fillMaxWidth().heightIn(min = 130.dp).clip(PackShape(22.dp))
                                        .background(Brush.linearGradient(listOf(t.c1, t.c2)))
                                        .pressable { open = t.id }.padding(16.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(t.emoji, fontSize = 34.sp)
                                    Spacer(Modifier.height(14.dp))
                                    Column {
                                        Text(t.title, fontWeight = FontWeight.Black, fontSize = 16.sp, color = Color.White)
                                        Text(t.sub, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                                    }
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Text("Mode karaoke dan Poster lirik ada di layar pemutar, tab lirik (ikon mikrofon dan palet di pojok kanan atas).", fontSize = 12.sp, color = Color.White.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 8.dp))
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/** Latar Studio: tiga gumpalan cahaya yang melayang pelan dan lambang Aoto yang berputar samar. */
@Composable
private fun StudioBackdrop() {
    val t = rememberInfiniteTransition(label = "studio")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart), label = "a")
    Canvas(Modifier.fillMaxSize()) {
        val tau = (2 * Math.PI).toFloat()
        fun blob(color: Color, fx: Float, fy: Float, ph: Float, r: Float) {
            val cx = size.width * (fx + 0.12f * kotlin.math.sin(a * tau + ph))
            val cy = size.height * (fy + 0.08f * kotlin.math.cos(a * tau + ph))
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.40f), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
        }
        blob(Color(0xFF6D5BFF), 0.15f, 0.12f, 0f, size.minDimension * 0.7f)
        blob(Color(0xFFEC4899), 0.9f, 0.4f, 2f, size.minDimension * 0.6f)
        blob(Color(0xFF22D3EE), 0.3f, 0.85f, 4f, size.minDimension * 0.65f)
        rotate(a * 360f, Offset(size.width * 0.82f, size.height * 0.1f)) {
            drawIntoCanvas { c ->
                com.jimz.jimztune.util.AotoMark.draw(c.nativeCanvas, size.width * 0.82f, size.height * 0.1f, size.minDimension * 0.5f, 0x22FFFFFF, 0x22F97316, 255, true)
            }
        }
    }
}
