package com.jimz.jimztune.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.lyrics.LyricsState
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.player.formatMs
import com.jimz.jimztune.player.hiRes
import com.jimz.jimztune.ui.theme.AppTheme
import com.jimz.jimztune.ui.theme.PackCircle
import com.jimz.jimztune.ui.theme.PackShape
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Mode mobil: layar hitam pekat dengan tombol raksasa dan teks besar, supaya mudah dikenali sekilas dan ditekan
 * tanpa melihat lama. Layar tetap menyala, bilah kemajuan tidak bisa digeser (tidak ada gerakan halus yang berbahaya).
 */
@Composable
fun CarModeScreen(onClose: () -> Unit) {
    val player: PlayerViewModel = viewModel()
    val st = player.ui
    val song = st.current
    val accent = AppTheme.colors.accent
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var clock by remember { mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            kotlinx.coroutines.delay(15_000)
        }
    }
    val lyricLine: String? = remember(player.lyrics, st.positionMs / 400) {
        val ready = player.lyrics as? LyricsState.Ready ?: return@remember null
        if (!ready.lyrics.synced) return@remember null
        ready.lyrics.lines.lastOrNull { it.timeMs <= st.positionMs }?.text?.takeIf { it.isNotBlank() }
    }
    val fav = song != null && AppGraph.library.isFavorite(song.id)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
            val wide = maxWidth > maxHeight
            Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
                // Bar atas: jam besar dan tombol tutup.
                Row(Modifier.fillMaxWidth().align(Alignment.TopCenter), verticalAlignment = Alignment.CenterVertically) {
                    Text(clock, fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.weight(1f))
                    BigButton(Icons.Rounded.Close, 60.dp, Color(0xFF1C1C1E), Color.White, "Tutup", onClose)
                }
                if (song == null) {
                    Text("Belum ada lagu yang diputar.\nPilih lagu dulu, lalu buka mode mobil.", fontSize = 22.sp, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center))
                } else if (wide) {
                    Row(Modifier.fillMaxSize().padding(top = 70.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(song.thumbnailUrl, Modifier.fillMaxHeight(0.92f).aspectRatio(1f))
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                            Info(song.title, song.subtitle.substringBefore(" • "), lyricLine, TextAlign.Start)
                            Spacer(Modifier.height(14.dp))
                            Progress(st.positionMs, st.durationMs, accent)
                            Spacer(Modifier.height(18.dp))
                            Controls(player, st.isPlaying, st.shuffle, st.repeat, fav, accent) { AppGraph.library.toggleFavorite(song) }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize().padding(top = 70.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                        Cover(song.thumbnailUrl, Modifier.fillMaxWidth(0.72f).aspectRatio(1f))
                        Info(song.title, song.subtitle.substringBefore(" • "), lyricLine, TextAlign.Center)
                        Column {
                            Progress(st.positionMs, st.durationMs, accent)
                            Spacer(Modifier.height(18.dp))
                            Controls(player, st.isPlaying, st.shuffle, st.repeat, fav, accent) { AppGraph.library.toggleFavorite(song) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cover(url: String?, modifier: Modifier) {
    Box(modifier.clip(PackShape(28.dp)).background(Color(0xFF1C1C1E))) {
        if (url != null) AsyncImage(model = url.hiRes(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun Info(title: String, artist: String, lyric: String?, align: TextAlign) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (align == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start) {
        Text(title, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = align, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(artist, fontSize = 20.sp, color = Color.White.copy(alpha = 0.7f), textAlign = align, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (lyric != null) {
            Spacer(Modifier.height(12.dp))
            Text(lyric, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF6FE7FF), textAlign = align, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Progress(pos: Long, dur: Long, accent: Color) {
    val f = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
    Column {
        Box(Modifier.fillMaxWidth().height(12.dp).clip(PackCircle).background(Color(0xFF2C2C2E))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(accent))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(formatMs(pos), fontSize = 16.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
            Text(formatMs(dur), fontSize = 16.sp, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun Controls(player: PlayerViewModel, playing: Boolean, shuffle: Boolean, repeat: Int, fav: Boolean, accent: Color, onFav: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BigButton(Icons.Rounded.SkipPrevious, 92.dp, Color(0xFF1C1C1E), Color.White, "Sebelumnya") { player.previous() }
            BigButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 128.dp, accent, Color.Black, if (playing) "Jeda" else "Putar") { player.togglePlay() }
            BigButton(Icons.Rounded.SkipNext, 92.dp, Color(0xFF1C1C1E), Color.White, "Berikutnya") { player.next() }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BigButton(Icons.Rounded.Shuffle, 64.dp, if (shuffle) accent.copy(alpha = 0.35f) else Color(0xFF1C1C1E), if (shuffle) accent else Color.White, "Acak") { player.toggleShuffle() }
            BigButton(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, 64.dp, Color(0xFF1C1C1E), if (fav) Color(0xFFFF4D6D) else Color.White, "Suka", onFav)
            BigButton(
                if (repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, 64.dp,
                if (repeat != Player.REPEAT_MODE_OFF) accent.copy(alpha = 0.35f) else Color(0xFF1C1C1E),
                if (repeat != Player.REPEAT_MODE_OFF) accent else Color.White, "Ulang"
            ) { player.toggleRepeat() }
        }
    }
}

@Composable
private fun BigButton(icon: ImageVector, size: Dp, bg: Color, tint: Color, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(PackCircle).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}
