package com.jimz.jimztune.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import com.jimz.jimztune.ui.components.bounceClick
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.ui.ranking.RankAvatar
import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

/** Permintaan lintas bagian di layar Koleksi (mis. tombol + di header membuka dialog buat playlist). */
object LibraryUi {
    var requestCreate by mutableStateOf(false)
}

/** Header Koleksi ala Spotify: avatar, judul besar, tombol tambah. */
@Composable
internal fun LibraryHeader(onAdd: () -> Unit) {
    val profile = AppGraph.profile.profile
    val name = (profile?.displayName ?: "Pengguna").substringBefore("@").ifBlank { "Pengguna" }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (AppGraph.auth.isLoggedIn) {
            RankAvatar(profile?.avatarUrl, name, 36.dp, ring = profile?.accent ?: Color.White.copy(alpha = 0.3f))
            Spacer(Modifier.width(12.dp))
        }
        Text("Koleksi", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, modifier = Modifier.weight(1f))
        IconButton(onClick = onAdd) { Icon(Icons.Rounded.Add, contentDescription = "Buat playlist", modifier = Modifier.size(28.dp)) }
    }
}

/**
 * Chip filter ala Spotify. Awalnya semua chip tampil. Saat satu dipilih, chip lain menyusut dan memudar ke kiri,
 * tombol X meluncur masuk dari kiri, dan chip terpilih berpindah ke ujung kiri. Ketuk X untuk mengembalikan semuanya.
 * [selected] = null berarti belum ada filter. [order] = urutan tampil (indeks ke [labels]).
 */
@Composable
internal fun LibraryChips(labels: List<String>, order: List<Int>, selected: Int?, onSelect: (Int) -> Unit, onClear: () -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = selected != null,
            enter = fadeIn(tween(220)) + expandHorizontally(tween(260)) + slideInHorizontally(tween(260)) { -it },
            exit = fadeOut(tween(160)) + shrinkHorizontally(tween(240)) + slideOutHorizontally(tween(240)) { -it }
        ) {
            Box(
                Modifier.padding(end = 8.dp).size(36.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.10f)).clickable(onClick = onClear),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Close, contentDescription = "Hapus filter", modifier = Modifier.size(20.dp)) }
        }
        order.forEach { i ->
            val on = i == selected
            AnimatedVisibility(
                visible = selected == null || on,
                enter = fadeIn(tween(240, delayMillis = 60)) + expandHorizontally(tween(280)),
                exit = fadeOut(tween(140)) + shrinkHorizontally(tween(260))
            ) {
                val chipBg by animateColorAsState(if (on) Color.White else Color.White.copy(alpha = 0.10f), tween(220), label = "chipBg")
                val chipFg by animateColorAsState(if (on) Color(0xFF0B0B12) else MaterialTheme.colorScheme.onSurface, tween(220), label = "chipFg")
                Text(
                    labels[i],
                    fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    color = chipFg,
                    modifier = Modifier.padding(end = 8.dp).clip(PackCircle)
                        .background(chipBg)
                        .bounceClick(0.94f) { onSelect(i) }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}

/** Baris datar ala Spotify: sampul di kiri, judul + keterangan, tanpa kartu atau tanda panah. */
@Composable
internal fun SpotRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    cover: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().bounceClick(0.98f, onClick).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cover()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

/** Kotak sampul 58dp bergradasi dengan ikon di tengah (untuk Lagu disukai, Buat playlist, Playlist cerdas). */
@Composable
internal fun IconCover(icon: ImageVector, colors: List<Color>, tint: Color = Color.White) {
    Box(
        Modifier.size(58.dp).clip(PackShape(12.dp)).background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp)) }
}

@Composable
internal fun LikedPinnedRow(count: Int, onClick: () -> Unit) {
    SpotRow("Lagu yang disukai", "Playlist • $count lagu", onClick = onClick) {
        IconCover(Icons.Rounded.Favorite, listOf(Color(0xFF6D4AFF), Color(0xFF2FA4FF)))
    }
}

@Composable
internal fun ActionRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    SpotRow(title, "", onClick = onClick) {
        IconCover(icon, listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.06f)))
    }
}
