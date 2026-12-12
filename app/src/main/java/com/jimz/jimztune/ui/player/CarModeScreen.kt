package com.jimz.jimztune.ui.player

import com.jimz.jimztune.util.softBlur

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
import androidx.compose.animation.togetherWith
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import coil.compose.AsyncImage
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import com.jimz.jimztune.ui.components.bounceClick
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
    val ready = player.lyrics as? LyricsState.Ready
    val lyricIdx: Int = remember(ready, st.positionMs / 300) {
        if (ready == null || !ready.lyrics.synced) -1
        else ready.lyrics.lines.indexOfLast { it.timeMs <= st.positionMs && it.text.isNotBlank() }
    }
    val lyricLine: String? = if (ready == null) null else if (ready.lyrics.synced) ready.lyrics.lines.getOrNull(lyricIdx)?.text else "♪  Lirik belum bersinkron"
    val nextLine: String? = if (ready != null && ready.lyrics.synced) ready.lyrics.lines.drop(lyricIdx + 1).firstOrNull { it.text.isNotBlank() }?.text else null
    val fav = song != null && AppGraph.library.isFavorite(song.id)

    com.jimz.jimztune.ui.components.FullDialog(onClose = onClose) { insets ->
        val orb = androidx.compose.animation.core.rememberInfiniteTransition(label = "carorb")
        val drift by orb.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(10000, easing = androidx.compose.animation.core.LinearEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "drift")
        Box(Modifier.fillMaxSize().background(Color(0xFF040408))) {
            if (song?.thumbnailUrl != null) {
                AsyncImage(model = song.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().softBlur(56.dp).graphicsLayer { alpha = 0.5f })
            }
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.88f))))
                val c1 = androidx.compose.ui.geometry.Offset(size.width * (0.1f + 0.7f * drift), size.height * 0.2f)
                drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(accent.copy(alpha = 0.38f), Color.Transparent), c1, size.width * 0.75f), size.width * 0.75f, c1)
            }
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets)) {
            val wide = maxWidth > maxHeight
            Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
                // Bar atas: jam besar dan tombol tutup.
                Row(Modifier.fillMaxWidth().align(Alignment.TopCenter), verticalAlignment = Alignment.CenterVertically) {
                    Text(clock, fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.weight(1f))
                    BigButton(Icons.Rounded.Close, 60.dp, Color.White.copy(alpha = 0.13f), Color.White, "Tutup", onClose)
                }
                if (song == null) {
                    Text("Belum ada lagu yang diputar.\nPilih lagu dulu, lalu buka mode mobil.", fontSize = 22.sp, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center))
                } else if (wide) {
                    Row(Modifier.fillMaxSize().padding(top = 70.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(song.thumbnailUrl, Modifier.fillMaxHeight(0.92f).aspectRatio(1f))
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                            Info(song.title, song.subtitle.substringBefore(" • "), lyricLine, nextLine, lyricIdx, TextAlign.Start)
                            Spacer(Modifier.height(14.dp))
                            Progress(st.positionMs, st.durationMs, accent)
                            Spacer(Modifier.height(18.dp))
                            Controls(player, st.isPlaying, st.shuffle, st.repeat, fav, accent) { AppGraph.library.toggleFavorite(song) }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize().padding(top = 70.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                        Cover(song.thumbnailUrl, Modifier.fillMaxWidth(0.72f).aspectRatio(1f))
                        Info(song.title, song.subtitle.substringBefore(" • "), lyricLine, nextLine, lyricIdx, TextAlign.Center)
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
}

@Composable
private fun Cover(url: String?, modifier: Modifier) {
    val accent = AppTheme.colors.accent
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "cg")
    val g by t.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1600, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "g")
    Box(modifier) {
        Box(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.04f + 0.06f * g; scaleY = 1.04f + 0.06f * g; alpha = 0.30f + 0.25f * g }.softBlur(26.dp).clip(PackShape(32.dp)).background(accent))
        Box(Modifier.fillMaxSize().clip(PackShape(28.dp)).background(Color.White.copy(alpha = 0.13f))) {
            if (url != null) AsyncImage(model = url.hiRes(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun Info(title: String, artist: String, lyric: String?, next: String?, idx: Int, align: TextAlign) {
    val accent = LyricFonts.vivid(com.jimz.jimztune.AppGraph.lyricsPrefs, AppTheme.colors.accent)
    val lyricFont = LyricFonts.family(com.jimz.jimztune.AppGraph.lyricsPrefs.fontId)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (align == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start) {
        Text(title, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = align, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(artist, fontSize = 18.sp, color = Color.White.copy(alpha = 0.7f), textAlign = align, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(14.dp))
        // Kotak lirik tinggi tetap supaya tata letak tidak melompat; baris berganti dengan geser + pudar halus.
        Box(Modifier.fillMaxWidth().height(118.dp).clip(PackShape(20.dp)).background(Color.White.copy(alpha = 0.07f)).padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = if (align == TextAlign.Center) Alignment.Center else Alignment.CenterStart) {
            androidx.compose.animation.AnimatedContent(
                targetState = idx to (lyric ?: ""),
                transitionSpec = { (androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 3 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(380))) togetherWith (androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(260)) { -it / 4 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200))) },
                label = "carlyric"
            ) { (_, line) ->
                Column(horizontalAlignment = if (align == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start, verticalArrangement = Arrangement.Center) {
                    Text(line.ifBlank { "♪" }, fontFamily = lyricFont, fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = align, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(accent.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset.Zero, 22f)))
                    if (!next.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(next, fontSize = 15.sp, color = Color.White.copy(alpha = 0.45f), textAlign = align, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun Progress(pos: Long, dur: Long, accent: Color) {
    val target = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
    val f by androidx.compose.animation.core.animateFloatAsState(target, androidx.compose.animation.core.tween(500, easing = androidx.compose.animation.core.LinearEasing), label = "cpf")
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().height(22.dp), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth().height(12.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.14f)))
            Box(Modifier.fillMaxWidth(f).height(12.dp).clip(PackCircle).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(accent.copy(alpha = 0.6f), accent))))
            Box(Modifier.padding(start = (maxWidth - 22.dp) * f).size(22.dp).clip(PackCircle).background(Color.White))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(formatMs(pos), fontSize = 16.sp, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.weight(1f))
            Text(formatMs(dur), fontSize = 16.sp, color = Color.White.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun Controls(player: PlayerViewModel, playing: Boolean, shuffle: Boolean, repeat: Int, fav: Boolean, accent: Color, onFav: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BigButton(Icons.Rounded.SkipPrevious, 92.dp, Color.White.copy(alpha = 0.13f), Color.White, "Sebelumnya") { player.previous() }
            BigButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 128.dp, accent, Color.Black, if (playing) "Jeda" else "Putar") { player.togglePlay() }
            BigButton(Icons.Rounded.SkipNext, 92.dp, Color.White.copy(alpha = 0.13f), Color.White, "Berikutnya") { player.next() }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BigButton(Icons.Rounded.Shuffle, 64.dp, if (shuffle) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.13f), if (shuffle) accent else Color.White, "Acak") { player.toggleShuffle() }
            BigButton(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, 64.dp, Color.White.copy(alpha = 0.13f), if (fav) Color(0xFFFF4D6D) else Color.White, "Suka", onFav)
            BigButton(
                if (repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, 64.dp,
                if (repeat != Player.REPEAT_MODE_OFF) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.13f),
                if (repeat != Player.REPEAT_MODE_OFF) accent else Color.White, "Ulang"
            ) { player.toggleRepeat() }
        }
    }
}

@Composable
private fun BigButton(icon: ImageVector, size: Dp, bg: Color, tint: Color, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(size).bounceClick(0.9f, onClick).clip(PackCircle).background(bg),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}
