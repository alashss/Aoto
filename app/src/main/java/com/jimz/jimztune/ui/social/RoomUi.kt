package com.jimz.jimztune.ui.social

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jimz.jimztune.data.social.RoomSession
import com.jimz.jimztune.data.social.RoomState
import com.jimz.jimztune.data.social.SocialNav
import com.jimz.jimztune.data.social.SocialPage
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.player.LyricsPane
import com.jimz.jimztune.ui.theme.LocalCoverTheme

/** Batang equalizer kecil yang bergoyang saat [playing]. */
@Composable
internal fun RoomEqualizer(playing: Boolean, color: Color, modifier: Modifier = Modifier, bars: Int = 4) {
    val tr = rememberInfiniteTransition(label = "eq")
    Row(modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        repeat(bars) { i ->
            val h by tr.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420 + i * 140, easing = LinearEasing), RepeatMode.Reverse), label = "bar$i")
            val shown by animateFloatAsState(if (playing) h else 0.22f, tween(250), label = "barShown$i")
            Box(Modifier.width(3.dp).fillMaxHeight(shown).clip(CircleShape).background(color))
        }
    }
}

/** Kartu di Beranda saat pengguna sedang berada di room Dengar Bareng. Ketuk untuk kembali ke room. */
@Composable
fun RoomHomeCard(modifier: Modifier = Modifier) {
    val id = RoomSession.roomId ?: return
    val st = RoomSession.state
    val accent = LocalCoverTheme.current.accent
    val tr = rememberInfiniteTransition(label = "roomCard")
    val pulse by tr.animateFloat(0.25f, 0.85f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "pulse")
    val enter = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(enter, modifier, enter = fadeIn(tween(400)) + expandVertically(tween(450)), exit = fadeOut() ) {
        val shape = RoundedCornerShape(22.dp)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(shape)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.40f), Color(0xFF1B2050), Color(0xFF14172F))))
                .border(1.dp, accent.copy(alpha = pulse), shape)
                .clickable { SocialNav.open(SocialPage.Room(id)) }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)), Alignment.Center) {
                val thumb = st?.song?.thumbnailUrl
                if (thumb != null) AsyncImage(thumb, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Icon(Icons.Rounded.Headphones, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF4CD964).copy(alpha = 0.4f + pulse * 0.6f)))
                    Spacer(Modifier.width(6.dp))
                    Text("DENGAR BARENG", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.width(8.dp))
                    RoomEqualizer(st?.playing == true, accent)
                }
                Text(st?.name ?: "Room", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    (st?.song?.let { it.title + " · " + it.subtitle.substringBefore(" • ") } ?: "Menunggu lagu…") + (st?.let { "  ·  ${it.members.count { m -> m.online }} online" } ?: ""),
                    color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.7f))
        }
    }
}

/** Pita kecil di mini player saat dalam room. */
@Composable
fun RoomMiniStrip(modifier: Modifier = Modifier) {
    val id = RoomSession.roomId ?: return
    val st = RoomSession.state
    val accent = LocalCoverTheme.current.accent
    Row(
        modifier.fillMaxWidth().clickable { SocialNav.open(SocialPage.Room(id)) }
            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent)))
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Headphones, null, tint = accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text("Room · " + (st?.name ?: "…") + (st?.let { " · ${it.members.count { m -> m.online }} online" } ?: ""), color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        RoomEqualizer(st?.playing == true, accent, bars = 3)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
    }
}

/** Kartu "sedang diputar" di dalam room: sampul berdenyut, judul bergeser halus saat lagu ganti, progres mulus. */
@Composable
internal fun RoomNowPlaying(
    st: RoomState, owner: Boolean, player: PlayerViewModel, accent: Color,
    onPlay: () -> Unit, onRequest: () -> Unit, onSkip: () -> Unit, onToggle: () -> Unit
) {
    val song = st.song
    val ui = player.ui
    val tr = rememberInfiniteTransition(label = "np")
    val beat by tr.animateFloat(1f, 1.035f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "beat")
    val glow by tr.animateFloat(0.25f, 0.6f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "glow")
    val scale by animateFloatAsState(if (st.playing) beat else 1f, tween(300), label = "coverScale")
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(shape).background(Color.White.copy(alpha = 0.07f))) {
        AnimatedContent(song?.thumbnailUrl, transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(600)) }, label = "npBg", modifier = Modifier.matchParentSize()) { url ->
            Box(Modifier.fillMaxSize()) {
                if (url != null) AsyncImage(url, null, contentScale = ContentScale.Crop, alpha = 0.28f, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), Color(0xCC12152F)))))
            }
        }
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(74.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                    .border(2.dp, accent.copy(alpha = if (st.playing) glow + 0.3f else 0.2f), RoundedCornerShape(16.dp)).padding(2.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f))) {
                    AsyncImage(song?.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (song == null) "BELUM ADA LAGU" else if (st.playing) "SEDANG DIPUTAR" else "DIJEDA", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(Modifier.width(8.dp))
                        RoomEqualizer(st.playing, accent)
                    }
                    AnimatedContent(
                        song?.id,
                        transitionSpec = { (slideInVertically(tween(380)) { it / 2 } + fadeIn(tween(380))) togetherWith (slideOutVertically(tween(300)) { -it / 2 } + fadeOut(tween(250))) },
                        label = "npTitle"
                    ) {
                        Column {
                            Text(song?.title ?: (if (owner) "Putar lagu pertama untuk membuka sesi" else "Menunggu pemilik memutar lagu"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (song != null) Text(song.subtitle.substringBefore(" • "), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            val target = if (ui.durationMs > 0 && ui.current?.id == song?.id) (ui.positionMs.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f
            val progress by animateFloatAsState(target, tween(700, easing = LinearEasing), label = "npProg")
            Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.6f), accent))))
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (owner) {
                    val press by animateFloatAsState(1f, spring(Spring.DampingRatioMediumBouncy), label = "press")
                    Box(Modifier.size(48.dp).graphicsLayer { scaleX = press; scaleY = press }.clip(CircleShape).background(accent).clickable { onToggle() }, Alignment.Center) {
                        Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(28.dp))
                    }
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { onSkip() }, Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    ActionPill("Putar lagu", true, onPlay)
                } else {
                    Text("Lagu diputar pemilik; kamu mendengar bersamaan.", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    ActionPill("Request lagu", true, onRequest)
                }
            }
        }
    }
}

/** Tab dengan garis penanda yang bergeser lebar/warnanya secara halus. */
@Composable
internal fun RoomTabs(labels: List<String>, selected: Int, accent: Color, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        labels.forEachIndexed { i, l ->
            val on = i == selected
            val w by animateDpAsState(if (on) 30.dp else 8.dp, spring(Spring.DampingRatioMediumBouncy), label = "tabW$i")
            val a by animateFloatAsState(if (on) 1f else 0.5f, tween(250), label = "tabA$i")
            Column(Modifier.weight(1f).clickable { onSelect(i) }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(l, color = Color.White.copy(alpha = a), fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, fontSize = 12.sp, maxLines = 1)
                Box(Modifier.padding(top = 6.dp).height(3.dp).width(w).clip(CircleShape).background(if (on) accent else Color.White.copy(alpha = 0.15f)))
            }
        }
    }
}

/** Lirik tersinkron di dalam room: mengikuti pemutar lokal yang sudah diselaraskan dengan room. */
@Composable
internal fun RoomLyrics(player: PlayerViewModel, owner: Boolean) {
    val ui = player.ui
    val song = ui.current
    LaunchedEffect(song?.id) { player.setLyricsVisible(true) }
    DisposableEffect(Unit) { onDispose { player.setLyricsVisible(false) } }
    if (song == null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Lirik muncul saat lagu diputar.", color = Color.White.copy(alpha = 0.5f)) }
        return
    }
    LyricsPane(
        state = player.lyrics,
        positionMs = ui.positionMs,
        isPlaying = ui.isPlaying,
        onSeek = { if (owner) player.seekTo(it) },
        onRetry = player::retryLyrics,
        onNextSource = player::nextLyricsSource,
        onPickSource = player::pickLyricsSource,
        songTitle = song.title,
        songArtist = song.subtitle.substringBefore(" • ").trim(),
        songCover = song.thumbnailUrl,
        translation = player.translation,
        modifier = Modifier.fillMaxSize()
    )
}

/** Muncul dengan membal kecil. [enabled] false = langsung tampil (mis. pesan lama saat chat baru dibuka). */
@Composable
internal fun PopIn(enabled: Boolean, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(!enabled) }
    LaunchedEffect(Unit) { shown = true }
    val s by animateFloatAsState(if (shown) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), label = "pop")
    Box(Modifier.graphicsLayer {
        val k = 0.8f + 0.2f * s
        scaleX = k; scaleY = k
        alpha = s.coerceIn(0f, 1f)
        translationY = (1f - s) * 36f
    }) { content() }
}
