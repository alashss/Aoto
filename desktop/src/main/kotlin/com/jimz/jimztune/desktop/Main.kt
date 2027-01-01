package com.jimz.jimztune.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.imageio.ImageIO

internal enum class Page(val label: String, val icon: ImageVector, val inNav: Boolean = true) {
    HOME("Beranda", Icons.Rounded.Home),
    SEARCH("Cari", Icons.Rounded.Search),
    NOWPLAYING("Sedang diputar", Icons.Rounded.GraphicEq),
    QUEUE("Antrean", Icons.Rounded.QueueMusic),
    STATS("Streak & Rekap", Icons.Rounded.LocalFireDepartment),
    RANKING("Peringkat", Icons.Rounded.EmojiEvents),
    FRIENDS("Teman", Icons.Rounded.People),
    CHAT("Chat global", Icons.Rounded.Forum),
    DOWNLOADS("Unduhan", Icons.Rounded.Download),
    EQ("Equalizer & efek", Icons.Rounded.Equalizer),
    MOOD("Studio", Icons.Rounded.Mood),
    PROFILE("Profil", Icons.Rounded.Person),
    SETTINGS("Setelan", Icons.Rounded.Settings),
    PLAYLIST("Playlist", Icons.Rounded.LibraryMusic, inNav = false)
}

internal object Nav {
    var page by mutableStateOf(Page.HOME)
    var openPlaylist by mutableStateOf<String?>(null)
}

/** Panel bersudut: datar saat tema kaca mati, kaca tembus pandang saat nyala. */
internal fun Modifier.panel(): Modifier {
    val shape = RoundedCornerShape(12.dp)
    return if (Prefs.glass) this.clip(shape).background(Brush.linearGradient(listOf(Color(0x40FFFFFF), Color(0x0FFFFFFF)))).border(1.dp, Color(0x33FFFFFF), shape)
    else this.clip(shape).background(Panel)
}

fun main() = application {
    val appIcon = remember { androidx.compose.ui.graphics.painter.BitmapPainter(androidx.compose.ui.res.useResource("aoto.png") { androidx.compose.ui.res.loadImageBitmap(it) }) }
    Window(onCloseRequest = ::exitApplication, title = "Aoto", icon = appIcon, state = rememberWindowState(width = 1280.dp, height = 780.dp)) {
        MaterialTheme(colorScheme = thColorScheme()) {
            // Pintasan keyboard: Ctrl+Kanan/Kiri = lagu berikutnya/sebelumnya. (Spasi dibiarkan agar kolom teks tetap bisa mengetik.)
            Box(Modifier.fillMaxSize().onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.isCtrlPressed) when (e.key) {
                    Key.DirectionRight -> { Engine.next(); true }
                    Key.DirectionLeft -> { Engine.prev(); true }
                    Key.P -> { Engine.toggle(); true }
                    else -> false
                } else false
            }) { Root() }
        }
    }
    IslandHost()
}

@Composable
private fun Root() {
    LaunchedEffect(Unit) { Listen.start() }
    if (Auth.session == null && !Auth.skipped) LoginPage() else App()
}

@Composable
private fun LoginPage() {
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun go() { if (Auth.busy) return; err = null; scope.launch { err = Auth.signIn(email, pass) } }
    Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
        Column(Modifier.width(360.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Aoto", fontSize = 44.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("Masuk dengan akun yang sama seperti di HP", color = Mid, fontSize = 14.sp)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(email, { email = it }, singleLine = true, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                pass, { pass = it }, singleLine = true, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { go() })
            )
            err?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Bad, fontSize = 13.sp) }
            if (!Cloud.configured) { Spacer(Modifier.height(8.dp)); Text("Build ini belum punya alamat server (CLOUD_URL / CLOUD_KEY). Login tidak akan jalan.", color = Bad, fontSize = 12.sp) }
            Spacer(Modifier.height(16.dp))
            Button(onClick = { go() }, enabled = !Auth.busy, modifier = Modifier.fillMaxWidth()) {
                if (Auth.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White) else Text("Masuk")
            }
            TextButton(onClick = { Auth.skip() }) { Text("Lewati, pakai tanpa akun", color = Mid) }
            Text("Belum punya akun? Daftar lewat app Android dulu.", color = Mid, fontSize = 12.sp)
        }
    }
}

@Composable
private fun App() {
    val scope = rememberCoroutineScope()
    LaunchedEffect(Auth.session?.userId) {
        if (Auth.session != null) { launch { Listen.refresh() }; while (true) { Sync.pull(); delay(120_000) } }
    }
    val rootBg = if (Prefs.glass) Modifier.background(Brush.linearGradient(listOf(Color(0xFF0B1030), Color(0xFF1B0F3A), Color(0xFF062A3A)))) else Modifier.background(Bg)
    Column(Modifier.fillMaxSize().then(rootBg).padding(8.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.width(232.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1.25f).fillMaxWidth().panel().padding(10.dp)) {
                    Text("Aoto", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(10.dp, 4.dp, 8.dp, 8.dp))
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Page.entries.filter { it.inNav }.forEach { p ->
                            val sel = Nav.page == p
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (sel) Accent else Color.Transparent)
                                    .thHover(RoundedCornerShape(10.dp), if (sel) Accent else Color.Transparent, if (sel) Accent else ThHover)
                                    .clickable { Nav.page = p }.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(p.icon, null, tint = if (sel) Color.White else Mid, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(p.label, color = if (sel) Color.White else Mid, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                LibraryPanel(Modifier.weight(1f).fillMaxWidth())
            }
            Column(Modifier.weight(1f).fillMaxHeight().panel()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(Nav.page.label, color = Mid, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    val ses = Auth.session
                    if (ses != null) {
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 260.dp)) {
                            Text(ses.email, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (Sync.pending > 0) "Menyimpan..." else Sync.status, color = Mid, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        ThButton("Keluar", { scope.launch { Auth.signOut() } }, filled = false)
                    } else Text("Mode tanpa akun: data tidak disimpan di cloud", color = Mid, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp)) {
                    when (Nav.page) {
                        Page.HOME -> HomePage()
                        Page.SEARCH -> SearchPage()
                        Page.NOWPLAYING -> NowPlayingPage()
                        Page.QUEUE -> QueuePage()
                        Page.STATS -> StatsPage()
                        Page.RANKING -> RankingPage()
                        Page.FRIENDS -> FriendsPage()
                        Page.CHAT -> GlobalChatPage()
                        Page.DOWNLOADS -> DownloadsPage()
                        Page.EQ -> EqualizerPage()
                        Page.MOOD -> MoodPage()
                        Page.PROFILE -> ProfilePage()
                        Page.SETTINGS -> SettingsPage()
                        Page.PLAYLIST -> PlaylistPage()
                    }
                }
            }
        }
        PlayerBar()
    }
}

/** Koleksi: chip Favorit / Playlist / Riwayat. Pilih satu -> chip lain menyusut, tombol X meluncur masuk dari kiri. */
@Composable
private fun LibraryPanel(modifier: Modifier) {
    var filter by remember { mutableStateOf<Int?>(null) }   // 0 = Favorit, 1 = Playlist, 2 = Riwayat, null = semua
    var newDialog by remember { mutableStateOf(false) }
    val labels = listOf("Favorit", "Playlist", "Riwayat")
    val showPlaylists = filter == null || filter == 1
    val songs: List<Song> = when (filter) {
        0 -> Store.favorites.toList()
        2 -> Store.history.toList()
        1 -> emptyList()
        else -> (Store.favorites + Store.history).distinctBy { it.id }
    }
    Column(modifier.panel()) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LibraryMusic, null, tint = Mid, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text("Koleksi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
            if (filter == 2 && Store.history.isNotEmpty()) TextButton(onClick = Store::clearHistory) { Text("Hapus", color = Mid, fontSize = 12.sp) }
            IconButton(onClick = { newDialog = true }) { Icon(Icons.Rounded.Add, "Buat playlist", tint = Mid) }
        }
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(
                visible = filter != null,
                enter = fadeIn(tween(220)) + expandHorizontally(tween(260)) + slideInHorizontally(tween(260)) { -it },
                exit = fadeOut(tween(160)) + shrinkHorizontally(tween(240)) + slideOutHorizontally(tween(240)) { -it }
            ) {
                Box(Modifier.padding(end = 8.dp).size(32.dp).clip(CircleShape).background(High).clickable { filter = null }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, "Hapus filter", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            labels.forEachIndexed { i, l ->
                val on = filter == i
                AnimatedVisibility(
                    visible = filter == null || on,
                    enter = fadeIn(tween(240, delayMillis = 60)) + expandHorizontally(tween(280)),
                    exit = fadeOut(tween(140)) + shrinkHorizontally(tween(260))
                ) { Chip(l, on) { filter = i } }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!showPlaylists && songs.isEmpty()) Text(if (filter == 2) "Belum ada lagu yang diputar." else "Belum ada favorit. Tekan hati di lagu mana pun.", color = Mid, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
        AnimatedContent(
            targetState = filter, modifier = Modifier.weight(1f),
            transitionSpec = { (fadeIn(tween(260, delayMillis = 60)) + slideInVertically(tween(320)) { it / 25 }) togetherWith fadeOut(tween(120)) },
            label = "library"
        ) { _ ->
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                if (showPlaylists) {
                    if (Store.playlists.isEmpty() && filter == 1) item { Text("Belum ada playlist. Tekan + untuk membuat.", color = Mid, fontSize = 13.sp, modifier = Modifier.padding(8.dp)) }
                    itemsIndexed(Store.playlists.toList(), key = { _, p -> "p-" + p.id }) { _, p ->
                        Row(
                            Modifier.fillMaxWidth().thHover(RoundedCornerShape(8.dp)).clickable { Nav.openPlaylist = p.id; Nav.page = Page.PLAYLIST }.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(High), contentAlignment = Alignment.Center) {
                                if (p.songs.isNotEmpty()) Cover(p.songs.first().thumb, 44.dp) else Icon(Icons.Rounded.LibraryMusic, null, tint = Mid)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text("Playlist · ${p.songs.size} lagu", color = Mid, fontSize = 12.sp)
                            }
                        }
                    }
                }
                itemsIndexed(songs, key = { i, s -> "s$i-${s.id}" }) { i, s ->
                    Row(
                        Modifier.fillMaxWidth().thHover(RoundedCornerShape(8.dp)).clickable { Engine.playList(songs, i) }.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Cover(s.thumb, 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, color = if (Engine.current?.id == s.id) Accent else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text(s.artist, color = Mid, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
    if (newDialog) NameDialog("Playlist baru", "", { newDialog = false }) { n -> Store.createPlaylist(n); filter = 1; newDialog = false }
}

@Composable
private fun QueuePage() {
    Column {
        Title("Antrean")
        Spacer(Modifier.height(12.dp))
        if (Engine.queue.isEmpty()) Text("Antrean kosong.", color = Mid)
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(Engine.queue, key = { i, s -> "$i-${s.id}" }) { i, s ->
                SongRow(s, playing = i == Engine.index, onClick = { Engine.jump(i) }) {
                    IconButton(onClick = { Engine.removeAt(i) }) { Icon(Icons.Rounded.Close, "Hapus dari antrean", tint = Mid) }
                }
            }
        }
    }
}

@Composable
internal fun SongRow(s: Song, playing: Boolean, onClick: () -> Unit, extra: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().thHover(RoundedCornerShape(10.dp), if (playing) ThAccentSoft else Color.Transparent)
            .clickable(onClick = onClick).padding(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(s.thumb, 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, color = if (playing) Accent else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text(s.artist, color = Mid, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
        }
        extra()
        if (s.duration > 0) Text(s.durationText, color = Mid, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
        val fav = Store.isFav(s.id)
        IconButton(onClick = { Store.toggleFav(s) }) {
            Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorit", tint = if (fav) Accent else Mid)
        }
    }
}

private val coverCache = HashMap<String, ImageBitmap>()

@Composable
internal fun Cover(url: String, size: Dp, circle: Boolean = false) {
    val img by produceState<ImageBitmap?>(coverCache[url], url) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                Net.imageBytes(url)?.let { b -> try { ImageIO.read(b.inputStream())?.toComposeImageBitmap() } catch (_: Exception) { null } }
            }?.also { coverCache[url] = it }
        }
    }
    Box(Modifier.size(size).clip(if (circle) CircleShape else RoundedCornerShape(8.dp)).background(if (circle) Color.Transparent else High)) {
        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

@Composable
private fun PlayerBar() {
    val s = Engine.current
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).panel().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(enabled = s != null) { Nav.page = Page.NOWPLAYING }, verticalAlignment = Alignment.CenterVertically) {
                if (s != null) {
                    Cover(s.thumb, 56.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(s.artist, color = Mid, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                } else Text("Belum ada lagu diputar", color = Mid, fontSize = 13.sp, maxLines = 1)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1.6f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { Engine.shuffle = !Engine.shuffle }) { Icon(Icons.Rounded.Shuffle, "Acak", tint = if (Engine.shuffle) Accent else Mid) }
                    IconButton(onClick = { Engine.prev() }) { Icon(Icons.Rounded.SkipPrevious, "Sebelumnya", tint = Color.White) }
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White).clickable { Engine.toggle() }, contentAlignment = Alignment.Center) {
                        if (Engine.loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.Black, strokeWidth = 2.dp)
                        else Icon(if (Engine.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (Engine.playing) "Jeda" else "Putar", tint = Color.Black)
                    }
                    IconButton(onClick = { Engine.next() }) { Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = Color.White) }
                    IconButton(onClick = { Engine.repeat = (Engine.repeat + 1) % 3 }) {
                        Icon(if (Engine.repeat == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Ulang", tint = if (Engine.repeat > 0) Accent else Mid)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fmtTime(Engine.position.toInt()), color = Mid, fontSize = 11.sp, modifier = Modifier.width(40.dp))
                    Slider(
                        value = Engine.position.coerceIn(0f, Engine.duration.coerceAtLeast(1f)), onValueChange = { Engine.seek(it) },
                        valueRange = 0f..Engine.duration.coerceAtLeast(1f), enabled = s != null && !Engine.loading, modifier = Modifier.weight(1f)
                    )
                    Text(fmtTime(Engine.duration.toInt()), color = Mid, fontSize = 11.sp, modifier = Modifier.width(40.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Row(Modifier.weight(0.8f).widthIn(max = 200.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeUp, "Volume", tint = Mid, modifier = Modifier.size(20.dp))
                Slider(value = Engine.volume, onValueChange = { Engine.changeVolume(it) }, modifier = Modifier.weight(1f).padding(start = 6.dp))
            }
        }
        val err = Engine.error
        if (err != null) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(err, color = Bad, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            TextButton(onClick = { Engine.retry() }) { Text("Coba lagi", fontSize = 12.sp) }
        }
    }
}
