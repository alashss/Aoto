package com.jimz.jimztune.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

internal val Bad = Color(0xFFE0607E)

@Composable
internal fun Title(t: String) { Text(t, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White) }

@Composable
internal fun Heading(t: String) { Text(t, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) }

@Composable
internal fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label, color = if (on) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(end = 8.dp).clip(CircleShape).background(if (on) Color.White else High).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp)
    )
}

@Composable
internal fun MiniBar(label: String, frac: Float, value: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
        Text(value, color = Mid, fontSize = 10.sp)
        Box(Modifier.width(26.dp).height((90 * frac).coerceAtLeast(4f).dp).clip(RoundedCornerShape(6.dp)).background(Accent))
        Text(label, color = Mid, fontSize = 11.sp)
    }
}

// ===================================================================== MENU LAGU + DIALOG PLAYLIST

@Composable
internal fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) },
        text = { OutlinedTextField(t, { t = it }, singleLine = true, label = { Text("Nama playlist") }) },
        confirmButton = { TextButton(onClick = { if (t.isNotBlank()) onOk(t.trim()) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
internal fun SongMenu(s: Song) {
    var open by remember { mutableStateOf(false) }
    var dlg by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, "Menu", tint = Mid) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Putar berikutnya") }, onClick = { Engine.playNext(s); open = false })
            DropdownMenuItem(text = { Text("Tambah ke antrean") }, onClick = { Engine.enqueue(s); open = false })
            if (!Downloads.has(s.id)) DropdownMenuItem(text = { Text("Unduh") }, onClick = { scope.launch { Downloads.download(s) }; open = false })
            DropdownMenuItem(text = { Text("Playlist baru...") }, onClick = { dlg = true; open = false })
            Store.playlists.filter { it.editable }.forEach { p ->
                DropdownMenuItem(text = { Text("Tambah ke ${p.name}") }, onClick = { Store.addToPlaylist(p.id, s); open = false })
            }
        }
    }
    if (dlg) NameDialog("Playlist baru", "", { dlg = false }) { n -> val id = Store.createPlaylist(n); Store.addToPlaylist(id, s); dlg = false }
}

// ===================================================================== BERANDA

@Composable
private fun SongCard(s: Song, onClick: () -> Unit) {
    Column(Modifier.width(150.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(6.dp)) {
        Cover(s.thumb, 138.dp)
        Spacer(Modifier.height(6.dp))
        Text(s.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(s.artist, color = Mid, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun StreakCard(st: StreakInfo) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(High).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(st.emoji, fontSize = 40.sp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("${st.current} hari berturut-turut", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                if (st.listenedToday) "Streak hari ini aman. Api ${st.tier.lowercase()}." else "Dengarkan musik minimal 1 menit sebelum tengah malam (${st.hoursLeft} jam lagi).",
                color = Mid, fontSize = 13.sp
            )
            Text("Terbaik ${st.best} hari  ·  ${st.week}/7 hari minggu ini", color = Mid, fontSize = 12.sp)
        }
    }
}

@Composable
internal fun HomePage() {
    val hour = java.time.LocalTime.now().hour
    val greet = when { hour < 11 -> "Selamat pagi"; hour < 15 -> "Selamat siang"; hour < 18 -> "Selamat sore"; else -> "Selamat malam" }
    val name = Auth.session?.email?.substringBefore("@").orEmpty()
    val st = Streak.info()
    val today = LocalDate.now()
    val weekTop = remember(PlayLog.version) { PlayLog.topSongs(today.minusDays(6), today, 8).map { it.toSong() } }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Title(if (name.isEmpty()) greet else "$greet, $name") }
        item { StreakCard(st) }
        if (Store.history.isNotEmpty()) item {
            Column {
                Heading("Terakhir diputar")
                val h = Store.history.take(12).toList()
                LazyRow { itemsIndexed(h, key = { i, s -> "h$i${s.id}" }) { i, s -> SongCard(s) { Engine.playList(h, i) } } }
            }
        }
        if (weekTop.isNotEmpty()) item {
            Column {
                Heading("Paling sering minggu ini")
                LazyRow { itemsIndexed(weekTop, key = { i, s -> "w$i${s.id}" }) { i, s -> SongCard(s) { Engine.playList(weekTop, i) } } }
            }
        }
        if (Store.favorites.isNotEmpty()) item {
            Column {
                Heading("Favoritmu")
                val f = Store.favorites.take(12).toList()
                LazyRow { itemsIndexed(f, key = { i, s -> "f$i${s.id}" }) { i, s -> SongCard(s) { Engine.playList(f, i) } } }
            }
        }
        if (Store.history.isEmpty() && Store.favorites.isEmpty()) item { Text("Mulai dari menu Cari, lalu putar lagu apa saja.", color = Mid) }
    }
}

// ===================================================================== STREAK & REKAP

@Composable
internal fun StatsPage() {
    var period by remember { mutableStateOf(0) }
    val labels = listOf("7 hari", "30 hari", "Tahun ini", "Semua")
    val today = LocalDate.now()
    val from = when (period) { 0 -> today.minusDays(6); 1 -> today.minusDays(29); 2 -> LocalDate.of(today.year, 1, 1); else -> LocalDate.of(2000, 1, 1) }
    val st = Streak.info()
    val v = PlayLog.version
    val songs = remember(v, period) { PlayLog.topSongs(from, today, 10) }
    val artists = remember(v, period) { PlayLog.topArtists(from, today, 8) }
    val totalSec = remember(v, period) { PlayLog.totalSeconds(from, today) }
    val active = remember(v, period) { PlayLog.activeDays(from, today) }
    val week = remember(v) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val weekSec = remember(v) { PlayLog.secondsByDay(today.minusDays(6), today) }
    val maxSec = (weekSec.values.maxOrNull() ?: 0).coerceAtLeast(1)
    val lvl = ListenLevel.level(Listen.total)
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Title("Streak & Rekap") }
        item { StreakCard(st) }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(High).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Level $lvl", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(if (Auth.loggedIn) "Total mendengar ${fmtListen(Listen.total)}" else "Masuk untuk menghitung total mendengar", color = Mid, fontSize = 13.sp)
                    LinearProgressIndicator(progress = { ListenLevel.progress(Listen.total) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp)).background(High).padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                week.forEach { d ->
                    val sec = weekSec[d.toString()] ?: 0
                    MiniBar(d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale("id", "ID")), sec.toFloat() / maxSec, if (sec >= 60) "${sec / 60}m" else "", Modifier.weight(1f))
                }
            }
        }
        item { Row { labels.forEachIndexed { i, l -> Chip(l, period == i) { period = i } } } }
        item {
            Text("Mendengar ${fmtListen(totalSec.toLong())}  ·  $active hari aktif", color = Mid, fontSize = 13.sp)
        }
        if (songs.isNotEmpty()) {
            item { Heading("Lagu teratas") }
            val sl = songs.map { it.toSong() }
            itemsIndexed(songs, key = { i, s -> "s$i${s.id}" }) { i, s ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { Engine.playList(sl, i) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", color = Mid, modifier = Modifier.width(28.dp), fontWeight = FontWeight.Bold)
                    Cover(s.art ?: "https://i.ytimg.com/vi/${s.id}/mqdefault.jpg", 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                        Text(s.artist, color = Mid, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                    Text("${s.plays}x · ${fmtListen(s.seconds.toLong())}", color = Mid, fontSize = 12.sp)
                }
            }
        }
        if (artists.isNotEmpty()) {
            item { Heading("Artis teratas") }
            itemsIndexed(artists, key = { i, a -> "a$i${a.name}" }) { i, a ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 6.dp)) {
                    Text("${i + 1}", color = Mid, modifier = Modifier.width(28.dp), fontWeight = FontWeight.Bold)
                    Text(a.name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(fmtListen(a.seconds.toLong()), color = Mid, fontSize = 12.sp)
                }
            }
        }
        if (songs.isEmpty()) item { Text("Belum ada catatan pada periode ini. Putar beberapa lagu dulu.", color = Mid) }
    }
}

// ===================================================================== PERINGKAT

@Composable
internal fun RankingPage() {
    var kind by remember { mutableStateOf("listen") }
    var period by remember { mutableStateOf("all") }
    var board by remember { mutableStateOf<RankBoard?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(kind, period) {
        loading = true
        while (true) { val r = Ranking.load(kind, period); r.value?.let { board = it }; err = r.error; loading = false; delay(30_000) }
    }
    fun fmt(v: Long) = if (kind == "donate") fmtRupiah(v) else fmtListen(v)
    Column(Modifier.fillMaxSize()) {
        Title("Peringkat")
        Spacer(Modifier.height(10.dp))
        Row { Chip("Mendengar", kind == "listen") { board = null; kind = "listen" }; Chip("Donasi", kind == "donate") { board = null; kind = "donate" } }
        Spacer(Modifier.height(6.dp))
        Row { listOf("all" to "Semua waktu", "30d" to "30 hari", "7d" to "7 hari").forEach { (k, l) -> Chip(l, period == k) { board = null; period = k } } }
        err?.let { Text(it, color = Bad, fontSize = 12.sp) }
        val b = board
        if (b == null) { if (loading) CircularProgressIndicator(Modifier.size(24.dp)) }
        else {
            if (b.meRank != null) Text("Peringkatmu: #${b.meRank}  ·  ${fmt(b.meValue ?: 0)}", color = Accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
            LazyColumn(Modifier.fillMaxSize()) {
                items(b.rows, key = { "${it.rank}-${it.userId}" }) { r ->
                    val me = r.userId != null && r.userId == Auth.session?.userId
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (me) Color(0x226C93FF) else Color.Transparent).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${r.rank}", color = if (r.rank <= 3) Color(0xFFFBBF24) else Mid, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), fontSize = 16.sp)
                        Box(Modifier.size(38.dp).clip(CircleShape).background(High), contentAlignment = Alignment.Center) {
                            Text(r.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                            if (!r.avatar.isNullOrBlank()) Cover(r.avatar, 38.dp, circle = true)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(r.name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(fmt(r.value), color = Mid, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ===================================================================== PROFIL

@Composable
internal fun ProfilePage() {
    val ses = Auth.session
    if (ses == null) { Text("Masuk dulu dengan akunmu untuk melihat profil.", color = Mid); return }
    var p by remember { mutableStateOf<Profile?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(ses.userId) { val r = Profiles.get(ses.userId); p = r.value; err = r.error }
    val pr = p
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Title("Profil") }
        err?.let { e -> item { Text(e, color = Bad) } }
        if (pr == null) { if (err == null) item { CircularProgressIndicator(Modifier.size(24.dp)) } }
        else {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(84.dp).clip(CircleShape).background(High), contentAlignment = Alignment.Center) {
                        Text(pr.name.take(1).uppercase(), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        if (!pr.avatar.isNullOrBlank()) Cover(pr.avatar, 84.dp, circle = true)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(pr.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        pr.username?.let { Text("@$it", color = Mid) }
                        if (pr.bio.isNotBlank()) Text(pr.bio, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(High).padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("Level" to "${pr.level}", "Mendengar" to fmtListen(pr.seconds), "Diputar" to "${pr.plays}x", "Hari aktif" to "${pr.days}", "Teman" to (pr.friends?.toString() ?: "-")).forEach { (l, v) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(v, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp); Text(l, color = Mid, fontSize = 11.sp) }
                    }
                }
            }
            if (pr.top.isNotEmpty()) {
                item { Heading("Lagu teratas") }
                itemsIndexed(pr.top, key = { i, t -> "t$i${t.title}" }) { i, t ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("${i + 1}", color = Mid, modifier = Modifier.width(28.dp), fontWeight = FontWeight.Bold)
                        Column(Modifier.weight(1f)) { Text(t.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(t.artist, color = Mid, fontSize = 12.sp) }
                        Text("${t.plays}x", color = Mid, fontSize = 12.sp)
                    }
                }
            }
            item { Text("Ubah foto, bio, dan warna profil lewat app Android.", color = Mid, fontSize = 12.sp) }
        }
    }
}

// ===================================================================== PLAYLIST

@Composable
internal fun PlaylistPage() {
    val id = Nav.openPlaylist
    val pl = Store.playlists.firstOrNull { it.id == id }
    var rename by remember { mutableStateOf(false) }
    if (pl == null) { Text("Playlist tidak ditemukan.", color = Mid); return }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { Nav.openPlaylist = null; Nav.page = Page.HOME }) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Title(pl.name)
                Text("${pl.songs.size} lagu" + if (pl.role == "follow") "  ·  hanya baca" else "", color = Mid, fontSize = 13.sp)
            }
            if (pl.editable) {
                IconButton(onClick = { rename = true }) { Icon(Icons.Rounded.Edit, "Ubah nama", tint = Mid) }
                IconButton(onClick = { Store.deletePlaylist(pl.id); Nav.openPlaylist = null; Nav.page = Page.HOME }) { Icon(Icons.Rounded.Delete, "Hapus playlist", tint = Mid) }
            }
        }
        Row(Modifier.padding(vertical = 8.dp)) {
            Button(onClick = { if (pl.songs.isNotEmpty()) { Engine.shuffle = false; Engine.playList(pl.songs, 0) } }, enabled = pl.songs.isNotEmpty()) { Text("Putar semua") }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = { if (pl.songs.isNotEmpty()) { Engine.shuffle = true; Engine.playList(pl.songs, pl.songs.indices.random()) } }) { Text("Acak") }
        }
        if (pl.songs.isEmpty()) Text("Playlist masih kosong. Tambahkan lagu lewat menu ⋮ pada lagu mana pun.", color = Mid)
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(pl.songs, key = { i, s -> "$i-${s.id}" }) { i, s ->
                SongRow(s, playing = Engine.current?.id == s.id, onClick = { Engine.playList(pl.songs, i) }) {
                    if (pl.editable) IconButton(onClick = { Store.removeFromPlaylist(pl.id, s.id) }) { Icon(Icons.Rounded.Close, "Keluarkan", tint = Mid) }
                    SongMenu(s)
                }
            }
        }
    }
    if (rename) NameDialog("Ubah nama playlist", pl.name, { rename = false }) { n -> Store.renamePlaylist(pl.id, n); rename = false }
}

// ===================================================================== SEDANG DIPUTAR + LIRIK

@Composable
internal fun NowPlayingPage() {
    val s = Engine.current
    if (s == null) { Text("Belum ada lagu diputar.", color = Mid); return }
    var lyrics by remember(s.id) { mutableStateOf<LyricsResult?>(null) }
    var loaded by remember(s.id) { mutableStateOf(false) }
    LaunchedEffect(s.id) { lyrics = Lyrics.load(s); loaded = true }
    val lines = lyrics?.lines.orEmpty()
    val synced = lyrics?.synced == true
    val idx = if (synced) lines.indexOfLast { it.timeMs <= (Engine.position * 1000).toLong() }.coerceAtLeast(0) else -1
    val ls = rememberLazyListState()
    LaunchedEffect(idx) { if (idx >= 0) ls.animateScrollToItem((idx - 3).coerceAtLeast(0)) }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(320.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Cover(s.thumb, 300.dp)
            Spacer(Modifier.height(14.dp))
            Text(s.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(s.artist, color = Mid, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.padding(top = 8.dp)) {
                val fav = Store.isFav(s.id)
                IconButton(onClick = { Store.toggleFav(s) }) { Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorit", tint = if (fav) Accent else Mid) }
                SongMenu(s)
            }
        }
        Spacer(Modifier.width(24.dp))
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when {
                !loaded -> CircularProgressIndicator(Modifier.size(28.dp))
                lines.isEmpty() -> Text("Lirik untuk lagu ini belum ditemukan.", color = Mid)
                else -> LazyColumn(Modifier.fillMaxSize(), state = ls) {
                    itemsIndexed(lines, key = { i, _ -> i }) { i, l ->
                        Text(
                            l.text, fontSize = if (i == idx) 26.sp else 20.sp, fontWeight = FontWeight.Bold,
                            color = if (!synced || i == idx) Color.White else if (i < idx) Color(0x66FFFFFF) else Color(0x99FFFFFF),
                            modifier = Modifier.fillMaxWidth().clickable(enabled = synced) { Engine.seek(l.timeMs / 1000f) }.padding(vertical = 8.dp)
                        )
                    }
                    item { Text("Sumber: ${lyrics?.source}", color = Mid, fontSize = 11.sp, modifier = Modifier.padding(top = 16.dp)) }
                }
            }
        }
    }
}

// ===================================================================== UNDUHAN

@Composable
internal fun DownloadsPage() {
    Column(Modifier.fillMaxSize()) {
        Title("Unduhan")
        Text("Tersimpan di ${Downloads.folder}", color = Mid, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        Downloads.errors.values.firstOrNull()?.let { Text(it, color = Bad, fontSize = 12.sp) }
        Downloads.active.forEach { (id, p) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Mengunduh $id", color = Mid, fontSize = 12.sp, modifier = Modifier.width(180.dp), maxLines = 1)
                LinearProgressIndicator(progress = { p }, modifier = Modifier.weight(1f))
            }
        }
        if (Downloads.items.isEmpty() && Downloads.active.isEmpty()) Text("Belum ada unduhan. Pakai menu ⋮ pada lagu lalu pilih Unduh.", color = Mid)
        val list = Downloads.items.map { it.song }
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(list, key = { i, s -> "$i-${s.id}" }) { i, s ->
                SongRow(s, playing = Engine.current?.id == s.id, onClick = { Engine.playList(list, i) }) {
                    IconButton(onClick = { Downloads.remove(s.id) }) { Icon(Icons.Rounded.Delete, "Hapus unduhan", tint = Mid) }
                }
            }
        }
    }
}

// ===================================================================== STUDIO (mood)

@Composable
internal fun MoodPage() {
    val moods = listOf("Galau" to "lagu galau", "Semangat" to "lagu semangat", "Santai" to "lagu santai", "Pesta" to "lagu pesta dance", "Fokus" to "musik fokus belajar", "Romantis" to "lagu romantis", "Tidur" to "musik tidur", "Olahraga" to "lagu olahraga workout")
    var sel by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<Song>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Title("Studio")
        Text("Putar lagu sesuai suasana hati.", color = Mid, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            moods.forEach { (label, q) ->
                Chip(label, sel == label) {
                    sel = label; busy = true; err = null
                    scope.launch {
                        try { results = Net.search(q); if (results.isEmpty()) err = "Tidak ada hasil." } catch (e: Exception) { err = "Gagal mencari: ${e.message ?: e::class.simpleName}" }
                        busy = false
                    }
                }
            }
        }
        if (busy) CircularProgressIndicator(Modifier.size(24.dp).padding(top = 8.dp))
        err?.let { Text(it, color = Bad, fontSize = 12.sp) }
        if (results.isNotEmpty()) {
            Button(onClick = { Engine.shuffle = true; Engine.playList(results, results.indices.random()) }, modifier = Modifier.padding(vertical = 8.dp)) { Text("Putar acak") }
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(results, key = { i, s -> "$i-${s.id}" }) { i, s -> SongRow(s, playing = Engine.current?.id == s.id, onClick = { Engine.playList(results, i) }) { SongMenu(s) } }
            }
        }
    }
}

// ===================================================================== SETELAN

@Composable
internal fun SettingsPage() {
    val scope = rememberCoroutineScope()
    var syncing by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Title("Setelan") }
        item { Heading("Kualitas audio") }
        items(Quality.entries.toList(), key = { it.name }) { q ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { Prefs.chooseQuality(q) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = Prefs.quality == q, onClick = { Prefs.chooseQuality(q) })
                Column { Text(q.label, color = Color.White, fontWeight = FontWeight.Medium); Text(q.hint, color = Mid, fontSize = 12.sp) }
            }
        }
        item { Heading("Tampilan") }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tema kaca futuristik", color = Color.White, fontWeight = FontWeight.Medium)
                    Text("Mati: gelap datar ala Spotify. Nyala: panel berlapis kaca.", color = Mid, fontSize = 12.sp)
                }
                Switch(checked = Prefs.glass, onCheckedChange = { Prefs.chooseGlass(it) })
            }
        }
        item { Heading("Akun dan sinkron") }
        item {
            val ses = Auth.session
            if (ses == null) Text("Belum masuk. Keluar dari mode tanpa akun lewat tombol di bawah.", color = Mid, fontSize = 13.sp)
            else {
                Text(ses.email, color = Color.White)
                Text(if (Sync.pending > 0) "Menyimpan perubahan..." else Sync.status.ifEmpty { "Belum disinkron" }, color = Mid, fontSize = 12.sp)
                Row(Modifier.padding(top = 8.dp)) {
                    Button(onClick = { syncing = true; scope.launch { Sync.pull(); Listen.refresh(); syncing = false } }, enabled = !syncing) { Text(if (syncing) "Menyinkron..." else "Sinkron sekarang") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { scope.launch { Auth.signOut() } }) { Text("Keluar") }
                }
            }
            if (ses == null) OutlinedButton(onClick = { scope.launch { Auth.signOut() } }, modifier = Modifier.padding(top = 8.dp)) { Text("Ke layar masuk") }
        }
        item { Heading("Tentang") }
        item { Text("Aoto untuk Windows. Data akun tersimpan di folder .aoto pada profil Windows-mu; unduhan di ${Downloads.folder}.", color = Mid, fontSize = 12.sp) }
    }
}
