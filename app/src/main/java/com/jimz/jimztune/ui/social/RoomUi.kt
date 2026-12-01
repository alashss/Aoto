package com.jimz.jimztune.ui.social

import com.jimz.jimztune.ui.theme.glassLite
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Close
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
            Box(Modifier.size(58.dp).glassLite(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)), Alignment.Center) {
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
    onPlay: () -> Unit, onRequest: () -> Unit, onSkip: () -> Unit, onToggle: () -> Unit,
    onPrev: () -> Unit = {}, onRepeat: () -> Unit = {}, repeatMode: Int = 0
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
                    .border(2.dp, accent.copy(alpha = if (st.playing) glow + 0.3f else 0.2f), RoundedCornerShape(16.dp)).padding(2.dp).glassLite(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))) {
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
            Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(5.dp).glassLite(CircleShape).clip(CircleShape)) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.6f), accent))))
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (owner) {
                    RoundIcon(if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, 38.dp, if (repeatMode == 0) Color.White.copy(alpha = 0.55f) else Color.Black, if (repeatMode == 0) Color.White.copy(alpha = 0.08f) else accent, onRepeat)
                    RoundIcon(Icons.Rounded.SkipPrevious, 42.dp, Color.White, Color.White.copy(alpha = 0.1f), onPrev)
                    Box(Modifier.size(52.dp).clip(CircleShape).background(accent).clickable { onToggle() }, Alignment.Center) {
                        Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(30.dp))
                    }
                    RoundIcon(Icons.Rounded.SkipNext, 42.dp, Color.White, Color.White.copy(alpha = 0.1f), onSkip)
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

@Composable
internal fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, size: androidx.compose.ui.unit.Dp, tint: Color, bg: Color, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(bg).clickable { onClick() }, Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.58f))
    }
}

/** Pengganti mini player saat di dalam room: tampilannya sama, tapi isinya room. Ketuk untuk membuka room. */
@Composable
fun RoomMiniCard(player: PlayerViewModel, modifier: Modifier = Modifier) {
    val id = RoomSession.roomId ?: return
    val st = RoomSession.state
    val accent = LocalCoverTheme.current.accent
    val shape = RoundedCornerShape(22.dp)
    val owner = RoomSession.isOwner
    val ui = player.ui
    val song = st?.song ?: ui.current
    val progress by animateFloatAsState(
        if (ui.durationMs > 0 && ui.current?.id == song?.id) (ui.positionMs.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f,
        tween(600, easing = LinearEasing), label = "rmProg"
    )
    androidx.compose.material3.Surface(
        onClick = { SocialNav.open(SocialPage.Room(id)) },
        modifier = modifier.fillMaxWidth().border(1.dp, accent.copy(alpha = 0.35f), shape),
        shape = shape,
        color = androidx.compose.ui.graphics.lerp(Color(0xFF12152F), accent, 0.28f)
    ) {
        Column {
            Row(Modifier.padding(start = 10.dp, top = 8.dp, end = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.1f)), Alignment.Center) {
                    if (song?.thumbnailUrl != null) AsyncImage(song.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Icon(Icons.Rounded.Headphones, null, tint = Color.White.copy(alpha = 0.8f))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Headphones, null, tint = accent, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(st?.name ?: "Room", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(6.dp))
                        RoomEqualizer(st?.playing == true, accent, bars = 3)
                        Text("  " + (st?.let { "${it.members.count { m -> m.online }} online" } ?: ""), color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, maxLines = 1)
                    }
                    Text(song?.title ?: "Menunggu lagu…", color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song?.subtitle?.substringBefore(" • ") ?: "", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (owner) {
                    androidx.compose.material3.IconButton(onClick = { player.togglePlay() }) {
                        Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    androidx.compose.material3.IconButton(onClick = { RoomSession.skip(player) }) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                } else {
                    Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(end = 10.dp))
                }
            }
            Box(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 9.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(accent))
            }
        }
    }
}

/** Mode lirik layar penuh di dalam room. */
@Composable
internal fun RoomLyricMode(player: PlayerViewModel, owner: Boolean, accent: Color, onClose: () -> Unit) {
    val ui = player.ui
    val song = ui.current
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0B0D1E))) {
            AnimatedContent(song?.thumbnailUrl, transitionSpec = { fadeIn(tween(700)) togetherWith fadeOut(tween(700)) }, label = "lmBg", modifier = Modifier.fillMaxSize()) { url ->
                Box(Modifier.fillMaxSize()) {
                    if (url != null) AsyncImage(url, null, contentScale = ContentScale.Crop, alpha = 0.35f, modifier = Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.25f), Color(0xE60B0D1E), Color(0xFF0B0D1E)))))
                }
            }
            Column(Modifier.fillMaxSize().androidx_statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.Rounded.Close, 40.dp, Color.White, Color.White.copy(alpha = 0.12f), onClose)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song?.title ?: "Lirik", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song?.subtitle?.substringBefore(" • ").orEmpty(), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    RoomEqualizer(ui.isPlaying, accent)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { RoomLyrics(player, owner) }
                if (owner) Row(Modifier.fillMaxWidth().padding(bottom = 24.dp, top = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.Rounded.SkipPrevious, 46.dp, Color.White, Color.White.copy(alpha = 0.12f)) { RoomSession.previous(player) }
                    Spacer(Modifier.width(16.dp))
                    Box(Modifier.size(60.dp).clip(CircleShape).background(accent).clickable { player.togglePlay() }, Alignment.Center) {
                        Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    RoundIcon(Icons.Rounded.SkipNext, 46.dp, Color.White, Color.White.copy(alpha = 0.12f)) { RoomSession.skip(player) }
                } else Text("Kamu mendengar bersamaan dengan pemilik room.", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

private fun Modifier.androidx_statusBarsPadding(): Modifier = this.then(Modifier.statusBarsPadding())

/** Kartu "Buat room": hero beranimasi, nama room dengan saran cepat, daftar fitur, tombol besar. */
@Composable
internal fun RoomCreateCard(name: String, onName: (String) -> Unit, busy: Boolean, accent: Color, onCreate: () -> Unit) {
    val tr = rememberInfiniteTransition(label = "create")
    val spin by tr.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "spin")
    val bob by tr.animateFloat(0.94f, 1.06f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "bob")
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(shape)
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.30f), Color(0xFF171A3A))))
            .border(1.dp, accent.copy(alpha = 0.35f), shape).padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(62.dp), Alignment.Center) {
                Box(Modifier.size(62.dp).graphicsLayer { rotationZ = spin }.border(2.dp, Brush.sweepGradient(listOf(accent, Color.Transparent, accent)), CircleShape))
                Box(Modifier.size(44.dp).graphicsLayer { scaleX = bob; scaleY = bob }.clip(CircleShape).background(accent), Alignment.Center) {
                    Icon(Icons.Rounded.Headphones, null, tint = Color.Black, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Buat room baru", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Dengar musik bersama, lirik ikut jalan", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.28f)).border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
            if (name.isEmpty()) Text("Nama room", color = Color.White.copy(alpha = 0.4f), fontSize = 15.sp)
            androidx.compose.foundation.text.BasicTextField(
                value = name, onValueChange = { if (it.length <= 40) onName(it) }, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White), modifier = Modifier.fillMaxWidth()
            )
        }
        Row(Modifier.padding(top = 10.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Malam Santai", "Nostalgia", "Galau Bareng", "Semangat Pagi", "Karaoke").forEach { n ->
                Text(n, color = Color.White, fontSize = 12.sp, modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { onName(n) }.padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        listOf("Kamu memutar lagu & mengatur antrean", "Teman request lagu, kamu yang setujui", "Lirik tersinkron + chat room real-time", "Ulangi, sebelumnya, berikutnya, auto-lanjut").forEach {
            Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(10.dp))
                Text(it, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.7f)))).clickable(enabled = !busy) { onCreate() },
            Alignment.Center
        ) {
            if (busy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), color = Color.Black, strokeWidth = 2.dp)
            else Text("Buat & mulai", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}
