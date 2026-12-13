package com.jimz.jimztune.ui.stats

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.jimz.jimztune.data.stats.Rewind
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.theme.PackShape

/**
 * Popup "Rewind telah tiba". Muncul sekali per tahun begitu tanggalnya tiba (termasuk saat app sedang terbuka
 * melewati tengah malam), atau saat notifikasi diketuk, atau saat owner menguji.
 */
@Composable
fun RewindArrivalHost() {
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }
    var story by remember { mutableStateOf(false) }
    var scene by remember { mutableStateOf(false) }

    LaunchedEffect(Rewind.unlocked, Rewind.year) {
        if (Rewind.popupDue()) {
            show = true
            // Pastikan notifikasi juga terkirim bila jadwal 09.00 belum sempat jalan (mis. user mengatur tanggal hari ini).
            if (Rewind.notifyDue()) {
                com.jimz.jimztune.util.RewindNotifier.post(context)
                Rewind.markNotified()
            }
        }
    }
    LaunchedEffect(Rewind.arrivalRequest) {
        if (Rewind.arrivalRequest) { show = true; Rewind.arrivalRequest = false }
    }

    if (show) {
        val t = rememberInfiniteTransition(label = "arrive")
        val drift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "d")
        val close = { show = false; Rewind.markPopupShown() }
        Dialog(onDismissRequest = close) {
            val shape = PackShape(30.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color(0xFF5B21B6), Color(0xFFE8115B), Color(0xFFFF8A4C)), Offset0(drift), Offset1(drift)))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("AOTO REWIND", fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
                Text("${Rewind.year}", fontSize = 76.sp, lineHeight = 78.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("telah tiba!", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color.White)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Rangkuman musikmu setahun sudah siap: lagu, artis, dan kebiasaanmu. Mau lihat sekarang?",
                    fontSize = 14.sp, lineHeight = 20.sp, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillTextButton("Nanti", { close(); if (Rewind.buttonRect != null) Rewind.pointerOn = true }, Modifier.weight(1f), primary = false, accent = Color.White)
                    PillTextButton("Lihat", { close(); scene = true }, Modifier.weight(1f), primary = true, accent = Color.White)
                }
            }
        }
    }
    if (scene) RewindScene(Rewind.year) { scene = false; story = true }
    if (story) RewindSheet(Rewind.year) { story = false }
    if (Rewind.pointerOn && !show && !story && !scene) RewindPointer(onOpen = { Rewind.pointerOn = false; scene = true }, onClose = { Rewind.pointerOn = false })
}

private fun Offset0(d: Float) = androidx.compose.ui.geometry.Offset(0f + 200f * d, 0f)
private fun Offset1(d: Float) = androidx.compose.ui.geometry.Offset(600f - 200f * d, 900f)
