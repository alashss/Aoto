@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.jimz.jimztune.ui.player

import com.jimz.jimztune.util.softBlur

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.foundation.border
import com.jimz.jimztune.ui.components.bounceClick
import com.jimz.jimztune.ui.theme.liquidGlass
import com.jimz.jimztune.ui.components.GlassSlider
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.togetherWith
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.jimz.jimztune.data.lyrics.LyricsState
import com.jimz.jimztune.data.lyrics.TranslationState
import com.jimz.jimztune.player.PlayerUiState
import com.jimz.jimztune.player.formatMs
import com.jimz.jimztune.player.hiRes
import com.jimz.jimztune.ui.theme.JimzBackground
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.ui.components.SongMenuButton

private enum class PlayerPane(val label: String) {
    Cover("Cover"),
    Lyrics("Lirik"),
    Queue("Antrean")
}

@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onSkipTo: (Int) -> Unit,
    lyrics: LyricsState,
    queueSourceName: String? = null,
    onRemoveFromQueue: (Int) -> Unit = {},
    onMoveInQueue: (Int, Int) -> Unit = { _, _ -> },
    onRetryLyrics: () -> Unit,
    onTranscribeLyrics: (() -> Unit)? = null,
    transcribeError: String? = null,
    onNextLyricsSource: () -> Unit = {},
    onPickLyricsSource: (Int) -> Unit = {},
    translation: TranslationState = TranslationState.Off,
    onLyricsVisible: (Boolean) -> Unit = {},
    onTranslationSettingsChanged: () -> Unit = {}
) {
    val song = state.current ?: return
    var pane by remember { mutableStateOf(PlayerPane.Cover) }
    var videoMode by remember(song.id) { mutableStateOf(false) }
    val videoUrl by androidx.compose.runtime.produceState<String?>(null, song.id) { value = VideoStreams.find(song.id) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    // Tarik ke bawah untuk menutup: halaman ikut turun dan mengecil, lalu kembali kalau dilepas sebelum cukup jauh.
    val dragY = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val closeThreshold = with(density) { 140.dp.toPx() }
    var paneDrag by remember { mutableStateOf(0f) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    // Getaran halus saat pindah halaman (sampul, lirik, antrean); tidak saat pertama kali dibuka.
    var firstPane by remember { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(pane) {
        if (firstPane) firstPane = false
        else haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
    }

    // Terjemahan hanya diminta ke internet saat halaman lirik penuh terbuka (hemat permintaan).
    DisposableEffect(pane) {
        onLyricsVisible(pane == PlayerPane.Lyrics)
        onDispose { onLyricsVisible(false) }
    }

    val fraction = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val sliderValue = dragging ?: fraction
    val shownPosition = dragging?.let { (it * state.durationMs).toLong() } ?: state.positionMs
    val white70 = Color.White.copy(alpha = 0.7f)
    val cover = LocalCoverTheme.current

    // Pemutar ada di luar Scaffold, jadi warna teks default harus ditentukan sendiri (kalau tidak, hitam).
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = (dragY.value / 1400f).coerceIn(0f, 0.14f)
                    translationY = dragY.value
                    scaleX = 1f - p
                    scaleY = 1f - p
                    shape = RoundedCornerShape((p * 220f).dp)
                    clip = true
                }
                .background(JimzBackground)
                .clipToBounds()
                .pointerInput(Unit) { detectTapGestures { } }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragY.value > closeThreshold) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                onClose()
                            }
                            scope.launch { dragY.animateTo(0f, androidx.compose.animation.core.spring(0.8f, 400f)) }
                        },
                        onDragCancel = { scope.launch { dragY.animateTo(0f) } },
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            scope.launch { dragY.snapTo((dragY.value + amount).coerceAtLeast(0f)) }
                        }
                    )
                }
        ) {
            // Latar sesuai pilihan di Setelan -> Tampilan: sampul diburamkan (bawaan), polos, atau cerah.
            val bgMode = com.jimz.jimztune.ui.theme.AppTheme.playerBg
            if (bgMode != com.jimz.jimztune.ui.theme.PlayerBg.SOLID) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .softBlur(64.dp, BlurredEdgeTreatment.Unbounded)
                )
            }
            val a1: Float
            val a2: Float
            val a3: Float
            when (bgMode) {
                com.jimz.jimztune.ui.theme.PlayerBg.SOLID -> { a1 = 1f; a2 = 1f; a3 = 1f }
                com.jimz.jimztune.ui.theme.PlayerBg.VIVID -> { a1 = 0.5f; a2 = 0.62f; a3 = 0.85f }
                else -> { a1 = 0.72f; a2 = 0.84f; a3 = 0.96f }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (bgMode == com.jimz.jimztune.ui.theme.PlayerBg.SOLID) {
                            Brush.verticalGradient(
                                0f to com.jimz.jimztune.ui.theme.JimzSurfaceHigh,
                                1f to JimzBackground
                            )
                        } else {
                            Brush.verticalGradient(
                                0f to cover.top.copy(alpha = a1),
                                0.5f to cover.mid.copy(alpha = a2),
                                1f to cover.bottom.copy(alpha = a3)
                            )
                        }
                    )
            )

            // Sampul penuh di atas (gaya Apple Music): memudar ke latar di bawahnya. Hanya di tab Sampul.
            if (pane == PlayerPane.Cover && !(videoMode && videoUrl != null)) {
                AsyncImage(
                    model = song.thumbnailUrl?.hiRes(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 56.dp)
                        .aspectRatio(0.9f)
                        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(
                                    0f to Color.Transparent, 0.12f to Color.Black, 0.5f to Color.Black, 0.8f to Color.Black.copy(alpha = 0.45f), 1f to Color.Transparent
                                ),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                            )
                        }
                )
            }

            // Lanskap: tinggi layar sempit, jadi seluruh halaman bisa digulir dan area sampul diberi tinggi tetap.
            val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .then(if (land) Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()) else Modifier)
                    .padding(horizontal = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Tutup pemutar", modifier = Modifier.size(30.dp))
                    }
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                        PlayerPane.entries.forEach { p ->
                            PaneTab(p.label, pane == p) { pane = p }
                        }
                    }
                    IconButton(onClick = { LyricsMode.active = true }) {
                        Icon(Icons.Rounded.FormatQuote, contentDescription = "Mode lirik", modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = { LockMode.active = true }) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Mode kunci layar", modifier = Modifier.size(22.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .then(if (land) Modifier.height(240.dp) else Modifier.weight(1f))
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        // Geser kiri: Sampul -> Lirik (berhenti di sini, supaya mudah kembali). Geser kanan: mundur satu halaman.
                        // Antrean dibuka lewat tab, bukan geser.
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { paneDrag = 0f },
                                onDragEnd = {
                                    val all = PlayerPane.entries
                                    val i = all.indexOf(pane)
                                    if (paneDrag < -90f && pane == PlayerPane.Cover) pane = PlayerPane.Lyrics
                                    else if (paneDrag > 90f && i > 0) pane = all[i - 1]
                                    paneDrag = 0f
                                },
                                onDragCancel = { paneDrag = 0f },
                                onHorizontalDrag = { change, amount ->
                                    change.consume()
                                    paneDrag += amount
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                  androidx.compose.animation.AnimatedContent(
                    targetState = pane,
                    transitionSpec = {
                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(320)) { it / 3 * dir } +
                            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260))) togetherWith
                            (androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(260)) { -it / 3 * dir } +
                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)))
                    },
                    label = "playerPane"
                  ) { shownPane ->
                    when (shownPane) {
                        PlayerPane.Cover -> Box(Modifier.fillMaxSize()) {
                            val vu = videoUrl
                            if (vu != null) {
                                if (videoMode) {
                                    VideoCover(
                                        url = vu,
                                        positionMs = state.positionMs,
                                        playing = state.isPlaying,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .fillMaxWidth()
                                            .clip(PackShape(18.dp))
                                    )
                                }
                                AudioVideoPill(videoMode, { videoMode = it }, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
                            }
                        }
                        PlayerPane.Lyrics -> {
                        LyricsPane(
                            state = lyrics,
                            positionMs = state.positionMs,
                            isPlaying = state.isPlaying,
                            onSeek = onSeek,
                            onRetry = onRetryLyrics,
                            onTranscribe = onTranscribeLyrics,
                            transcribeError = transcribeError,
                            onNextSource = onNextLyricsSource,
                            onPickSource = onPickLyricsSource,
                            songTitle = song.title,
                            songArtist = song.subtitle.substringBefore(" • ").trim(),
                            songCover = song.thumbnailUrl?.hiRes(),
                            translation = translation,
                            onTranslationSettingsChanged = onTranslationSettingsChanged
                        )
                        }
                        PlayerPane.Queue -> QueuePane(
                            queue = state.queue,
                            queueIndex = state.queueIndex,
                            sourceName = queueSourceName,
                            onSkipTo = onSkipTo,
                            onRemove = onRemoveFromQueue,
                            onMove = onMoveInQueue
                        )
                    }
                  }
                }

                // Satu baris lirik yang sedang dinyanyikan, tepat di atas judul (hanya di tab Cover).
                if (pane == PlayerPane.Cover && com.jimz.jimztune.AppGraph.lyricsPrefs.preview != 0) {
                    MiniLyricLine(state = lyrics, positionMs = state.positionMs, onClick = { pane = PlayerPane.Lyrics })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            song.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            song.subtitle.substringBefore(" • "),
                            style = MaterialTheme.typography.bodyLarge,
                            color = white70,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                        )
                    }
                    val favorite = AppGraph.library.isFavorite(song.id)
                    IconButton(onClick = { AppGraph.library.toggleFavorite(song) }) {
                        Icon(
                            imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (favorite) "Hapus dari favorit" else "Tambah ke favorit",
                            tint = if (favorite) MaterialTheme.colorScheme.tertiary else Color.White
                        )
                    }
                    SongMenuButton(song, tint = Color.White, showPlayerControls = true)
                }

                if (state.error != null && !state.isPlaying && !state.isBuffering) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Lagu belum bisa diputar. Ketuk tombol putar untuk mencoba lagi.",
                        style = MaterialTheme.typography.labelSmall,
                        color = white70
                    )
                }

                Spacer(Modifier.height(8.dp))
                GlassSlider(
                    value = sliderValue,
                    onValueChange = { dragging = it },
                    onValueChangeFinished = {
                        dragging?.let { onSeek((it * state.durationMs).toLong()) }
                        dragging = null
                    },
                    tint = Color.White
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMs(shownPosition), style = MaterialTheme.typography.labelMedium, color = white70)
                    Text(formatMs(state.durationMs), style = MaterialTheme.typography.labelMedium, color = white70)
                }

                if (com.jimz.jimztune.AppGraph.remote.featureOn("player_tools")) {
                    SleepTimerButton(modifier = Modifier.padding(top = 10.dp), trailing = { AudioFxButton() })
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onShuffle) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Acak",
                            tint = if (state.shuffle) Color.White else Color.White.copy(alpha = 0.45f)
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Sebelumnya", modifier = Modifier.size(36.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .liquidGlass(PackCircle, com.jimz.jimztune.ui.theme.LocalCoverTheme.current.accent)
                            .clip(PackCircle)
                            .background(com.jimz.jimztune.ui.theme.LocalCoverTheme.current.accent.copy(alpha = 0.28f))
                            .bounceClick(0.92f, onToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isBuffering && !state.isPlaying) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Jeda" else "Putar",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya", modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = onRepeat) {
                        Icon(
                            imageVector = if (state.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Ulangi",
                            tint = if (state.repeat == Player.REPEAT_MODE_OFF) Color.White.copy(alpha = 0.45f) else Color.White
                        )
                    }
                }
                VolumeRow()
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun PaneTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(PackShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = Color.White.copy(alpha = if (selected) 1f else 0.55f)
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(2.dp)
                .clip(PackCircle)
                .background(if (selected) Color.White else Color.Transparent)
        )
    }
}


/** Penggeser volume media (ikut berubah kalau tombol volume fisik ditekan). */
@Composable
private fun VolumeRow() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val am = remember { context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
    val max = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var level by remember { mutableStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() / max) }
    var touching by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(touching) {
        while (!touching) {
            level = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() / max
            kotlinx.coroutines.delay(500)
        }
    }
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            GlassSlider(
                value = level,
                onValueChange = {
                    touching = true
                    level = it
                    am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (it * max).toInt().coerceIn(0, max), 0)
                },
                onValueChangeFinished = { touching = false },
                tint = Color.White
            )
        }
        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}
