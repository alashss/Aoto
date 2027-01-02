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
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class Page(val label: String, val icon: ImageVector, val inNav: Boolean = true) {
    HOME("Beranda", Icons.Rounded.Home),
    SEARCH("Cari", Icons.Rounded.Search),
    LIBRARY("Koleksi", Icons.Rounded.LibraryMusic),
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
    private var cur by mutableStateOf(Page.HOME)
    val backStack = mutableStateListOf<Page>()
    val fwdStack = mutableStateListOf<Page>()
    var page: Page
        get() = cur
        set(v) {
            if (v != cur) {
                backStack.add(cur)
                if (backStack.size > 30) backStack.removeAt(0)
                fwdStack.clear()
                cur = v
            }
        }
    var openPlaylist by mutableStateOf<String?>(null)
    /** Kueri dari kolom cari di bilah atas; dikonsumsi SearchPage. */
    var searchQuery by mutableStateOf<String?>(null)
    /** Tampilkan layar masuk walau mode tanpa akun. */
    var showLogin by mutableStateOf(false)

    fun back() {
        if (backStack.isNotEmpty()) { fwdStack.add(cur); cur = backStack.removeAt(backStack.lastIndex) }
    }
    fun forward() {
        if (fwdStack.isNotEmpty()) { backStack.add(cur); cur = fwdStack.removeAt(fwdStack.lastIndex) }
    }
}

fun main() = application {
    val appIcon = remember { androidx.compose.ui.graphics.painter.BitmapPainter(androidx.compose.ui.res.useResource("aoto.png") { androidx.compose.ui.res.loadImageBitmap(it) }) }
    Window(onCloseRequest = ::exitApplication, title = "Aoto", icon = appIcon, state = rememberWindowState(width = 1280.dp, height = 800.dp)) {
        LaunchedEffect(Unit) { try { window.minimumSize = java.awt.Dimension(900, 600) } catch (_: Throwable) { } }
        MaterialTheme(colorScheme = thColorScheme()) {
            // Pintasan keyboard: Ctrl+Kanan/Kiri = lagu berikutnya/sebelumnya, Ctrl+P = putar/jeda.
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
    CoverThemeDriver()
    if ((Auth.session == null && !Auth.skipped) || (Nav.showLogin && Auth.session == null)) LoginPage() else App()
}

private val navGroups = listOf(
    "JELAJAH" to listOf(Page.HOME, Page.SEARCH, Page.LIBRARY),
    "PEMUTAR" to listOf(Page.NOWPLAYING, Page.QUEUE, Page.DOWNLOADS, Page.EQ, Page.MOOD),
    "KOMUNITAS" to listOf(Page.STATS, Page.RANKING, Page.FRIENDS, Page.CHAT),
    "AKUN" to listOf(Page.PROFILE, Page.SETTINGS)
)

@Composable
private fun NavItem(p: Page) {
    val sel = Nav.page == p
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth()
            .glassClick(shape, if (sel) Accent.copy(alpha = 0.22f) else Color.Transparent, if (sel) Accent.copy(alpha = 0.32f) else ThHover, true, 1f) { Nav.page = p }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(p.icon, null, tint = if (sel) Accent else Mid, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(p.label, color = if (sel) Color.White else Color(0xFFCBD0E6), fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Sidebar(modifier: Modifier) {
    Column(modifier.panel(26.dp).padding(12.dp)) {
        Row(Modifier.padding(start = 6.dp, top = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AotoLogo(40.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Aoto", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("untuk Windows", fontSize = 11.sp, color = Mid)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            navGroups.forEach { (label, pages) ->
                Text(label, color = Mid, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp))
                pages.forEach { NavItem(it) }
            }
        }
        if (Auth.session == null) {
            Spacer(Modifier.height(8.dp))
            ThButton("Masuk", { Nav.showLogin = true }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun UserDot(name: String) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Accent, Color(0xFF9B6CFF)))),
        contentAlignment = Alignment.Center
    ) { Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = Color(0xFF0A0D1B), fontWeight = FontWeight.Black, fontSize = 15.sp) }
}

@Composable
private fun TopBar() {
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    fun go() { val t = q.trim(); if (t.isNotEmpty()) { Nav.searchQuery = t; Nav.page = Page.SEARCH; q = "" } }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth > 840.dp
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            val canBack = Nav.backStack.isNotEmpty()
            val canFwd = Nav.fwdStack.isNotEmpty()
            RoundBtn(Icons.Rounded.ArrowBack, "Kembali", { Nav.back() }, if (canBack) Color.White else Color(0x44FFFFFF), enabled = canBack)
            RoundBtn(Icons.Rounded.ArrowForward, "Maju", { Nav.forward() }, if (canFwd) Color.White else Color(0x44FFFFFF), enabled = canFwd)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) { ThSearchField(q, { q = it }, "Cari lagu atau artis", { go() }, Modifier.widthIn(max = 420.dp).fillMaxWidth()) }
            Spacer(Modifier.width(12.dp))
            val ses = Auth.session
            if (ses != null) {
                if (wide) {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 240.dp)) {
                        Text(ses.email, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (Sync.pending > 0) "Menyimpan..." else Sync.status, color = Mid, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(10.dp))
                }
                UserDot(ses.email)
                Spacer(Modifier.width(10.dp))
                ThButton("Keluar", { scope.launch { Auth.signOut() } }, filled = false)
            } else {
                if (wide) { Text("Mode tanpa akun", color = Mid, fontSize = 12.sp, maxLines = 1); Spacer(Modifier.width(10.dp)) }
                ThButton("Masuk", { Nav.showLogin = true })
            }
        }
    }
}

@Composable
private fun App() {
    LaunchedEffect(Auth.session?.userId) {
        if (Auth.session != null) { launch { Listen.refresh() }; while (true) { Sync.pull(); delay(120_000) } }
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(Brush.verticalGradient(listOf(CoverTheme.bg1, CoverTheme.bg2, Bg)))
            drawRect(Brush.radialGradient(listOf(CoverTheme.accent.copy(alpha = 0.20f), Color.Transparent), Offset(this.size.width * 0.8f, 0f), this.size.width * 0.55f))
        }
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
            val sideW = if (maxWidth < 1150.dp) 208.dp else 244.dp
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Sidebar(Modifier.width(sideW).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f).fillMaxWidth().panel(26.dp)) {
                        TopBar()
                        AnimatedContent(
                            targetState = Nav.page, modifier = Modifier.weight(1f).fillMaxWidth(),
                            transitionSpec = { (fadeIn(tween(280, delayMillis = 60)) + slideInVertically(tween(320)) { it / 28 }) togetherWith fadeOut(tween(120)) },
                            label = "page"
                        ) { pg ->
                            Box(Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = 4.dp, bottom = 16.dp)) {
                                when (pg) {
                                    Page.HOME -> HomePage()
                                    Page.SEARCH -> SearchPage()
                                    Page.LIBRARY -> LibraryPanel(Modifier.fillMaxSize())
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
        }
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
    Column(modifier) {
        Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Koleksi", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, maxLines = 1, modifier = Modifier.weight(1f))
            if (filter == 2 && Store.history.isNotEmpty()) TextButton(onClick = Store::clearHistory) { Text("Hapus", color = Mid, fontSize = 12.sp) }
            RoundBtn(Icons.Rounded.Add, "Buat playlist", { newDialog = true })
        }
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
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
            LazyColumn(Modifier.fillMaxSize()) {
                if (showPlaylists) {
                    if (Store.playlists.isEmpty() && filter == 1) item { Text("Belum ada playlist. Tekan + untuk membuat.", color = Mid, fontSize = 13.sp, modifier = Modifier.padding(8.dp)) }
                    itemsIndexed(Store.playlists.toList(), key = { _, p -> "p-" + p.id }) { _, p ->
                        Row(
                            Modifier.fillMaxWidth().thHover(RoundedCornerShape(14.dp)).clickable { Nav.openPlaylist = p.id; Nav.page = Page.PLAYLIST }.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(High), contentAlignment = Alignment.Center) {
                                if (p.songs.isNotEmpty()) Cover(p.songs.first().thumb, 52.dp, corner = 12.dp) else Icon(Icons.Rounded.LibraryMusic, null, tint = Mid)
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
                        Modifier.fillMaxWidth().thHover(RoundedCornerShape(14.dp)).clickable { Engine.playList(songs, i) }.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Cover(s.thumb, 52.dp, corner = 12.dp)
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
        Modifier.fillMaxWidth().thHover(RoundedCornerShape(16.dp), if (playing) ThAccentSoft else Color.Transparent)
            .clickable(onClick = onClick).padding(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(s.thumb, 50.dp, corner = 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, color = if (playing) Accent else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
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

