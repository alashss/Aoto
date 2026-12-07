package com.jimz.jimztune.ui.settings

import com.jimz.jimztune.ui.theme.PackShape

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
                            Text(
                                "A",
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(o.ink.toInt())
                            )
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
