package com.jimz.jimztune.ui.player

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.theme.LocalCoverTheme

/** Saklar global Mode Lirik: lirik layar penuh, bisa potret atau lanskap. */
object LyricsMode {
    var active by mutableStateOf(false)
    /** 0 = Potret, 1 = Lanskap, 2 = Mobil. */
    var mode by androidx.compose.runtime.mutableIntStateOf(0)
    /** Mode Fokus: hanya lirik, tanpa menu/tombol, layar disematkan supaya notifikasi dan gestur sistem tidak mengganggu. */
    var focus by mutableStateOf(false)
}

@Composable
fun LyricsModeHost(player: PlayerViewModel) {
    AnimatedVisibility(
        visible = LyricsMode.active && player.ui.current != null,
        enter = fadeIn(tween(280)),
        exit = fadeOut(tween(220))
    ) { LyricsModeScreen(player) }
}

@Composable
private fun LyricsModeScreen(player: PlayerViewModel) {
    val ui = player.ui
    val song = ui.current ?: return
    val cover = LocalCoverTheme.current
    val activity = LocalContext.current as? Activity
    val view = LocalView.current
    BackHandler { LyricsMode.active = false }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false; LyricsMode.focus = false }
    }
    LaunchedEffect(song.id) { player.setLyricsVisible(true) }
    DisposableEffect(Unit) { onDispose { player.setLyricsVisible(false) } }
    // Putar layar sesuai pilihan; saat keluar kembalikan ke bebas.
    DisposableEffect(LyricsMode.mode) {
        activity?.requestedOrientation = when (LyricsMode.mode) {
            1 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            2 -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        onDispose { }
    }
    // Mode Mobil: tombol dan lirik raksasa (layar tersendiri).
    if (LyricsMode.mode == 2) {
        CarModeScreen(onClose = { LyricsMode.mode = 0 })
        return
    }
    com.jimz.jimztune.ui.components.ImmersiveEffect()
    DisposableEffect(Unit) { onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED } }

    val accent = cover.accent
    val land = LyricsMode.mode == 1
    if (LyricsMode.focus) { FocusLyrics(player, song.title, song.subtitle, accent); return }
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0A0A0E)).pointerInput(Unit) { detectTapGestures { } }.drawBehind {
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent), Offset(size.width * 0.2f, size.height * 0.15f), size.width * 0.9f), size.width * 0.9f, Offset(size.width * 0.2f, size.height * 0.15f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF6A3DFF).copy(alpha = 0.28f), Color.Transparent), Offset(size.width * 0.9f, size.height * 0.85f), size.width * 0.8f), size.width * 0.8f, Offset(size.width * 0.9f, size.height * 0.85f))
        }
    ) {
        if (!land) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                TopRow(song.title, song.subtitle, Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                ModeSwitch(Modifier.padding(horizontal = 14.dp).padding(bottom = 6.dp))
                ModeLyricsMenu(player, song.title, song.subtitle, song.thumbnailUrl, Modifier.align(Alignment.End).padding(horizontal = 14.dp))
                LyricsFeed(player, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 22.dp), 1.2f)
                Controls(player, Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 14.dp, bottom = 26.dp))
            }
        } else {
            Row(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
                Column(Modifier.width(250.dp).fillMaxHeight(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(song.thumbnailUrl, null, Modifier.fillMaxWidth().aspectRatio(1f).clip(PackShape(20.dp)), contentScale = ContentScale.Crop)
                    Text(song.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 14.dp))
                    Text(song.subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Controls(player, Modifier.fillMaxWidth().padding(top = 10.dp))
                }
                Spacer(Modifier.width(24.dp))
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    LyricsFeed(player, Modifier.fillMaxSize(), 1.35f)
                    Row(Modifier.align(Alignment.TopEnd), verticalAlignment = Alignment.CenterVertically) { TopButtons(showSwitch = true) }
                    ModeLyricsMenu(player, song.title, song.subtitle, song.thumbnailUrl, Modifier.align(Alignment.TopEnd).padding(top = 52.dp))
                }
            }
        }
    }
}

/** Menu lirik (karaoke, poster, sumber lirik, ukuran, terjemahan) yang sama dengan di halaman lirik pemutar. */
@Composable
private fun ModeLyricsMenu(player: PlayerViewModel, title: String, subtitle: String, cover: String?, modifier: Modifier) {
    val st = player.lyrics
    if (st !is com.jimz.jimztune.data.lyrics.LyricsState.Ready) return
    LyricsSettingsButton(
        state = st,
        translation = player.translation,
        positionMs = player.ui.positionMs,
        songTitle = title,
        songArtist = subtitle.substringBefore(" • ").trim(),
        songCover = cover,
        onTranscribe = player::transcribeLyrics,
        onRetry = player::retryLyrics,
        onNextSource = player::nextLyricsSource,
        onPickSource = player::pickLyricsSource,
        onTranslationChanged = player::refreshTranslation,
        modifier = modifier
    )
}

@Composable
private fun TopButtons(showSwitch: Boolean = false) {
    if (showSwitch) { ModeSwitch(); Spacer(Modifier.width(8.dp)) }
    RoundIcon(Icons.Rounded.Lock, "Mode fokus") { LyricsMode.focus = true }
    Spacer(Modifier.width(8.dp))
    RoundIcon(Icons.Rounded.Close, "Tutup") { LyricsMode.active = false }
}

/** Tiga mode: Potret, Lanskap, Mobil. Penanda aksen meluncur ke pilihan. */
@Composable
private fun ModeSwitch(modifier: Modifier = Modifier) {
    val accent = LocalCoverTheme.current.accent
    val names = listOf("Potret", "Lanskap", "Mobil")
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.width(228.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.10f)).padding(3.dp)) {
        val segW = maxWidth / 3
        val x by androidx.compose.animation.core.animateDpAsState(segW * LyricsMode.mode, androidx.compose.animation.core.spring(0.72f, 420f), label = "modeSw")
        Box(Modifier.offset(x = x).width(segW).height(32.dp).clip(PackCircle).background(accent))
        Row(Modifier.fillMaxWidth()) {
            names.forEachIndexed { i, n ->
                Box(Modifier.weight(1f).height(32.dp).clip(PackCircle).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { LyricsMode.mode = i }, Alignment.Center) {
                    Text(n, color = Color.White, fontSize = 12.sp, fontWeight = if (LyricsMode.mode == i) FontWeight.Black else FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun TopRow(title: String, artist: String, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TopButtons()
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onClick), Alignment.Center) {
        Icon(icon, desc, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun Controls(player: PlayerViewModel, modifier: Modifier) {
    val ui = player.ui
    val inRoom = com.jimz.jimztune.data.social.RoomSession.roomId != null
    if (inRoom && !com.jimz.jimztune.data.social.RoomSession.isOwner) {
        Text("Mendengar bersama pemilik room", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = modifier)
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.SkipPrevious, "Sebelumnya", tint = Color.White, modifier = Modifier.size(38.dp).clip(PackCircle).clickable { if (inRoom) com.jimz.jimztune.data.social.RoomSession.previous(player) else player.previous() })
        Box(Modifier.size(58.dp).clip(PackCircle).background(Color.White).clickable { player.togglePlay() }, Alignment.Center) {
            Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar/jeda", tint = Color.Black, modifier = Modifier.size(34.dp))
        }
        Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = Color.White, modifier = Modifier.size(38.dp).clip(PackCircle).clickable { if (inRoom) com.jimz.jimztune.data.social.RoomSession.skip(player) else player.next() })
    }
}


/**
 * Mode Fokus: cuma lirik. Tanpa tombol, tanpa menu ganti mode, status bar dan navigasi disembunyikan, dan layar
 * disematkan (screen pinning) supaya geser dari atas/notifikasi tidak mengganggu. Keluar: tahan layar sebentar,
 * lalu ketuk "Keluar dari mode fokus". Kalau penyematan layar dimatikan di Setelan HP, yang aktif tetap layar penuh.
 */
@Composable
private fun FocusLyrics(player: PlayerViewModel, title: String, artist: String, accent: Color) {
    val activity = LocalContext.current as? Activity
    val view = LocalView.current
    var showExit by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        try { activity?.startLockTask() } catch (_: Exception) { }
        onDispose { try { activity?.stopLockTask() } catch (_: Exception) { } }
    }
    DisposableEffect(view) {
        val w = activity?.window
        if (w == null) return@DisposableEffect onDispose { }
        val c = androidx.core.view.WindowCompat.getInsetsController(w, view)
        c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        onDispose { c.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) }
    }
    BackHandler { showExit = true }
    LaunchedEffect(showExit) { if (showExit) { kotlinx.coroutines.delay(4000); showExit = false } }
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0A0A0E))
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.40f), Color.Transparent), Offset(size.width * 0.25f, size.height * 0.2f), size.width), size.width, Offset(size.width * 0.25f, size.height * 0.2f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF6A3DFF).copy(alpha = 0.25f), Color.Transparent), Offset(size.width * 0.85f, size.height * 0.85f), size.width * 0.8f), size.width * 0.8f, Offset(size.width * 0.85f, size.height * 0.85f))
            }
            .pointerInput(Unit) { detectTapGestures(onLongPress = { showExit = true }) }
    ) {
        LyricsFeed(player, Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 36.dp), 1.3f)
        Text(
            title + " · " + artist.substringBefore(" • "),
            color = Color.White.copy(alpha = 0.35f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp, start = 24.dp, end = 24.dp)
        )
        AnimatedVisibility(showExit, Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp), enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
            Box(
                Modifier.clip(PackCircle).background(Color.White.copy(alpha = 0.18f)).clickable { LyricsMode.focus = false }.padding(horizontal = 22.dp, vertical = 12.dp)
            ) { Text("Keluar dari mode fokus", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
        }
    }
}
