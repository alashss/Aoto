package com.jimz.jimztune.ui.owner

import com.jimz.jimztune.ui.theme.PackCircle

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.owner.OwnerApi
import com.jimz.jimztune.data.owner.VersionCount
import com.jimz.jimztune.data.owner.VersionUser
import com.jimz.jimztune.ui.components.GroupCard
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.util.TimeUtil
import kotlinx.coroutines.delay

private fun verKey(v: String): List<Int> = v.split('.', '-', ' ').mapNotNull { it.toIntOrNull() }

private fun verCompare(a: String, b: String): Int {
    val x = verKey(a)
    val y = verKey(b)
    for (i in 0 until maxOf(x.size, y.size)) {
        val c = (x.getOrElse(i) { 0 }).compareTo(y.getOrElse(i) { 0 })
        if (c != 0) return c
    }
    return 0
}

/** Sebaran versi aplikasi: berapa pengguna di tiap versi, siapa saja, dan siapa yang ketinggalan. */
@Composable
internal fun VersionsPage(onBack: () -> Unit, onAnnounce: () -> Unit) {
    val summary = rememberLoader { OwnerApi.versionSummary() }
    var pick by remember { mutableStateOf("") }
    var users by remember { mutableStateOf<List<VersionUser>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(20_000); summary.reload() } }
    LaunchedEffect(pick, tick) {
        users = null
        val r = OwnerApi.versionUsers(pick)
        if (r.ok) { users = r.value.orEmpty(); err = null } else err = r.error ?: "Gagal memuat"
    }

    OwnerScaffold(title = "Versi aplikasi", subtitle = "Pengguna memakai versi berapa", onBack = onBack) {
        val rows = summary.value
        if (rows == null) {
            if (summary.error != null) ErrorRow(summary.error ?: "", summary::reload) else LoadingRow()
            return@OwnerScaffold
        }
        if (rows.isEmpty()) {
            Text("Belum ada data versi. Data terisi saat pengguna membuka aplikasi.", color = Color.White.copy(alpha = 0.7f))
            return@OwnerScaffold
        }
        val sorted = rows.sortedWith { a, b -> verCompare(b.version, a.version) }
        val latest = sorted.first().version
        val total = rows.sumOf { it.users }.coerceAtLeast(1)
        val behind = rows.filter { verCompare(it.version, latest) < 0 }.sumOf { it.users }
        val mine = AppGraph.remote.versionName

        GroupCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Versi terbaru terdeteksi: v$latest", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("$total pengguna · $behind masih di versi lama · kamu di v$mine", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                if (behind > 0) PillTextButton("Buat pengumuman update", onAnnounce)
            }
        }

        OwnerSection("Sebaran")
        GroupCard {
            sorted.forEachIndexed { i, v -> if (i > 0) OwnerDivider(); VersionBar(v, total, v.version == latest, v.version == pick) { pick = if (pick == v.version) "" else v.version } }
        }

        OwnerSection(if (pick.isEmpty()) "Semua pengguna" else "Pengguna di v$pick")
        val l = users
        when {
            l == null -> if (err != null) ErrorRow(err ?: "") { tick++ } else LoadingRow()
            l.isEmpty() -> Text("Tidak ada pengguna.", color = Color.White.copy(alpha = 0.7f))
            else -> GroupCard {
                l.forEachIndexed { i, u -> if (i > 0) OwnerDivider(); VersionUserRow(u, latest) }
            }
        }
    }
}

@Composable
private fun VersionBar(v: VersionCount, total: Int, isLatest: Boolean, selected: Boolean, onClick: () -> Unit) {
    val frac = v.users / total.toFloat()
    val col = if (isLatest) OwnerOk else OwnerWarn
    Column(
        Modifier.fillMaxWidth().then(if (selected) Modifier.background(Color.White.copy(alpha = 0.06f)) else Modifier)
            .clickableNoRipple(onClick).padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("v${v.version}", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (isLatest) { StatusPill("Terbaru", OwnerOk); Spacer(Modifier.width(6.dp)) }
            if (v.online > 0) { StatusPill("${v.online} online", Color(0xFF7FD3FF)); Spacer(Modifier.width(6.dp)) }
            Text("${v.users} (${(frac * 100).toInt()}%)", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.1f))) {
            Box(Modifier.fillMaxWidth(frac.coerceIn(0.02f, 1f)).height(6.dp).clip(PackCircle).background(col))
        }
    }
}

@Composable
private fun VersionUserRow(u: VersionUser, latest: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
            if (u.avatarUrl != null) AsyncImage(u.avatarUrl, null, Modifier.size(38.dp), contentScale = ContentScale.Crop)
            else Text(u.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(u.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                (u.username?.let { "@$it · " } ?: "") + if (u.online) "online sekarang" else (u.lastSeen?.let { TimeUtil.parse(it)?.let { d -> TimeUtil.ago(d) } } ?: "-"),
                color = if (u.online) OwnerOk else Color.White.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        StatusPill("v${u.version}", if (verCompare(u.version, latest) >= 0) OwnerOk else OwnerWarn)
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.then(Modifier.clickable(onClick = onClick))
