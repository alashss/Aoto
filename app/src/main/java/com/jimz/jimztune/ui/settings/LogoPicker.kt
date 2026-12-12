package com.jimz.jimztune.ui.settings

import com.jimz.jimztune.ui.theme.PackShape

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.util.AppIcons

/** Pilihan logo aplikasi (ikon layar utama). Satu kotak per varian; yang dipilih diberi bingkai. */
@Composable
fun LogoPicker() {
    val ctx = LocalContext.current
    var current by remember { mutableStateOf(AppIcons.current(ctx)) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Pratinjau layar utama: begini ikon akan terlihat di antara aplikasi lain.
        val cur = AppIcons.options.firstOrNull { it.id == current } ?: AppIcons.options[0]
        Row(
            Modifier.fillMaxWidth().clip(PackShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF312E81))))
                .padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Kamera", "Pesan").forEach { n ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(58.dp).clip(PackShape(16.dp)).background(Color.White.copy(alpha = 0.16f)))
                    Text(n, fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(top = 4.dp))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(66.dp).clip(PackShape(18.dp)).background(Brush.linearGradient(listOf(Color(cur.start.toInt()), Color(cur.end.toInt())))),
                    contentAlignment = Alignment.Center
                ) { LogoGlyph(cur) }
                Text("Aoto", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            }
            listOf("Peta", "Foto").forEach { n ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(58.dp).clip(PackShape(16.dp)).background(Color.White.copy(alpha = 0.16f)))
                    Text(n, fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        AppIcons.options.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { o ->
                    val selected = o.id == current
                    val c1 = Color(o.start.toInt())
                    val c2 = Color(o.end.toInt())
                    val light = ((c1.luminance() + c2.luminance()) / 2f) > 0.55f
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(PackShape(16.dp))
                                .background(Brush.linearGradient(listOf(c1, c2)))
                                .then(
                                    if (selected) Modifier.border(BorderStroke(2.5.dp, Color.White), PackShape(16.dp))
                                    else Modifier
                                )
                                .clickable {
                                    if (!selected) {
                                        AppIcons.set(ctx, o.id)
                                        current = o.id
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            LogoGlyph(o)
                        }
                        Text(
                            o.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                // Baris terakhir yang tidak penuh: isi dengan ruang kosong supaya kotak tetap berukuran sama.
                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

/** Lambang asli ikon aplikasi (huruf A + cincin + gelombang), diberi warna sesuai varian. */
@Composable
private fun LogoGlyph(o: AppIcons.Option) {
    val bg = Color(o.start.toInt())
    val orangey = bg.red > 0.8f && bg.green in 0.25f..0.6f && bg.blue < 0.3f
    com.jimz.jimztune.ui.stats.AotoGlyph(
        Modifier.fillMaxSize(0.64f), ring = true, ink = Color(o.ink.toInt()),
        wave = if (orangey) Color.White else Color(0xFFF97316)
    )
}
