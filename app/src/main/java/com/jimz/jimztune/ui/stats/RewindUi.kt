package com.jimz.jimztune.ui.stats

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.data.stats.Rewind
import com.jimz.jimztune.ui.components.GlassSwitch
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.theme.PackCircle
import com.jimz.jimztune.ui.theme.PackShape
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private val IDN = Locale("id", "ID")

/** Kartu Rewind di Beranda: hanya tampil sejak tanggal yang diatur sampai pergantian tahun (lalu hilang dan hitungan mulai dari nol). */
/** Banner besar di Beranda sudah diganti tombol kecil [RewindButton] di header; fungsi ini dibiarkan kosong agar pemanggil lama aman. */
@Composable
fun RewindHomeCard() {}

/** Pengaturan Rewind: nyala/mati, tanggal muncul, dan pratinjau. */
@Composable
fun RewindSettingsSheet(onDismiss: () -> Unit) {
    var story by remember { mutableStateOf<Int?>(null) }
    val past = remember { com.jimz.jimztune.data.stats.Rewind.load(Rewind.year - 1) }
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("Aoto Rewind", fontSize = 24.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(4.dp))
            Text(
                "Ringkasan musikmu setahun penuh, ala cerita. Dihitung dari 1 Januari ${Rewind.year}, dan otomatis mulai dari nol lagi tepat 1 Januari pukul 00.00.",
                fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tampilkan tombol di Beranda", fontWeight = FontWeight.SemiBold)
                    Text("Tombol berlogo A muncul di header Beranda mulai tanggal di bawah", fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f))
                }
                GlassSwitch(checked = Rewind.enabled, onCheckedChange = { Rewind.updateEnabled(it) })
            }
            Spacer(Modifier.height(16.dp))
            Text("Muncul mulai tanggal", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Stepper(
                    label = Month.of(Rewind.startMonth).getDisplayName(TextStyle.FULL, IDN).replaceFirstChar { it.uppercase() },
                    onPrev = { Rewind.setDate(if (Rewind.startMonth == 1) 12 else Rewind.startMonth - 1, Rewind.startDay) },
                    onNext = { Rewind.setDate(if (Rewind.startMonth == 12) 1 else Rewind.startMonth + 1, Rewind.startDay) },
                    modifier = Modifier.weight(1.6f)
                )
                Stepper(
                    label = "${Rewind.startDay}",
                    onPrev = { Rewind.setDate(Rewind.startMonth, if (Rewind.startDay <= 1) Rewind.maxDay(Rewind.startMonth) else Rewind.startDay - 1) },
                    onNext = { Rewind.setDate(Rewind.startMonth, if (Rewind.startDay >= Rewind.maxDay(Rewind.startMonth)) 1 else Rewind.startDay + 1) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            val d = Rewind.unlockDate
            Text(
                when {
                    !Rewind.enabled -> "Kartu Rewind dimatikan."
                    Rewind.unlocked -> "Rewind ${Rewind.year} sudah terbuka di Beranda sampai pergantian tahun."
                    else -> "Terbuka ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.FULL, IDN)} ${d.year}, ${Rewind.daysToUnlock()} hari lagi."
                },
                fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(18.dp))
            val owner = com.jimz.jimztune.AppGraph.account.isOwner
            if (owner) {
                PillTextButton("Lihat Rewind ${Rewind.year} sekarang (owner)", { story = Rewind.year }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                val ctx = androidx.compose.ui.platform.LocalContext.current
                PillTextButton("Uji popup dan notifikasi", {
                    com.jimz.jimztune.util.RewindNotifier.post(ctx)
                    Rewind.arrivalRequest = true
                    onDismiss()
                }, Modifier.fillMaxWidth(), primary = false)
            }
            if (!past.isEmpty) {
                Spacer(Modifier.height(8.dp))
                PillTextButton("Arsip Rewind ${Rewind.year - 1}", { story = Rewind.year - 1 }, Modifier.fillMaxWidth(), primary = false)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    story?.let { RewindSheet(it) { story = null } }
}

@Composable
private fun Stepper(label: String, onPrev: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(PackShape(16.dp)).background(Color.White.copy(alpha = 0.10f)).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("‹", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(PackCircle).clickable(onClick = onPrev).padding(horizontal = 14.dp))
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text("›", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(PackCircle).clickable(onClick = onNext).padding(horizontal = 14.dp))
    }
}
