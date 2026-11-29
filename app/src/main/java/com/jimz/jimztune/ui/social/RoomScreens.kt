package com.jimz.jimztune.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.model.SearchType
import com.jimz.jimztune.data.social.FriendRow
import com.jimz.jimztune.data.social.RoomApi
import com.jimz.jimztune.data.social.RoomInvite
import com.jimz.jimztune.data.social.RoomSession
import com.jimz.jimztune.data.social.SocialApi
import com.jimz.jimztune.data.social.SocialNav
import com.jimz.jimztune.data.social.SocialPage
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Panel = Color.White.copy(alpha = 0.07f)

private fun toast(msg: String?) { if (msg != null) SocialNav.message = msg }

/** Daftar undangan + buat room baru + kembali ke room yang sedang berjalan. */
@Composable
fun RoomsHomeScreen(onBack: () -> Unit) {
    val accent = LocalCoverTheme.current.accent
    val player: PlayerViewModel = viewModel()
    val scope = rememberCoroutineScope()
    var invites by remember { mutableStateOf<List<RoomInvite>?>(null) }
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            invites = RoomApi.invites()
            delay(4_000)
        }
    }

    SocialScaffold(title = "Dengar Bareng", subtitle = "Dengar musik bersama teman", onBack = onBack) {
        LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
            val active = RoomSession.roomId
            if (active != null) item {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(18.dp)).background(accent.copy(alpha = 0.18f))
                        .clickable { SocialNav.open(SocialPage.Room(active)) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Headphones, null, tint = accent, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Kamu sedang di room", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text(RoomSession.state?.name ?: "…", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    ActionPill("Kembali", true) { SocialNav.open(SocialPage.Room(active)) }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(20.dp)).background(Panel).padding(16.dp)) {
                    Text("Buat room baru", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "Kamu jadi pemilik: memutar lagu, mengatur antrean, dan menerima request dari teman yang kamu undang.",
                        color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                    )
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 14.dp, vertical = 12.dp)) {
                        if (name.isEmpty()) Text("Nama room (mis. Malam Santai)", color = Color.White.copy(alpha = 0.4f), fontSize = 15.sp)
                        BasicTextField(
                            value = name, onValueChange = { if (it.length <= 40) name = it }, singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth(), Alignment.CenterEnd) {
                        if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = accent, strokeWidth = 2.dp)
                        else ActionPill("Buat & mulai", true) {
                            busy = true
                            scope.launch {
                                val r = RoomApi.create(name.ifBlank { "Dengar Bareng" })
                                busy = false
                                val id = r.value
                                if (id == null) toast(r.error) else {
                                    RoomSession.start(player, id)
                                    SocialNav.open(SocialPage.Room(id))
                                }
                            }
                        }
                    }
                }
            }
            item { Text("Undangan untukmu", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp)) }
            val inv = invites
            if (inv == null) item { Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp) } }
            else if (inv.isEmpty()) item { Text("Belum ada undangan.", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
            else items(inv, key = { it.roomId }) { i ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AvatarWithDot(i.ownerAvatar, i.ownerName, 46.dp, null)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(i.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${i.ownerName} · ${i.members} pendengar", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("Tolak", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp, modifier = Modifier.clip(CircleShape).clickable {
                        scope.launch { RoomApi.decline(i.roomId); invites = RoomApi.invites() }
                    }.padding(horizontal = 10.dp, vertical = 8.dp))
                    ActionPill("Gabung", true) {
                        scope.launch {
                            val err = RoomApi.join(i.roomId)
                            if (err != null) toast(err) else { RoomSession.start(player, i.roomId); SocialNav.open(SocialPage.Room(i.roomId)) }
                        }
                    }
                }
            }
        }
    }
}

/** Satu baris lagu (daftar antrean / request / hasil cari). */
@Composable
private fun SongRow(song: SearchItem, sub: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(song.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.08f)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub ?: song.subtitle.substringBefore(" • "), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** Pencari lagu layar penuh. [onPick] dipanggil tiap lagu diketuk; kalau [closeOnPick] layar langsung menutup. */
@Composable
private fun RoomSongPicker(title: String, hint: String, closeOnPick: Boolean, onPick: suspend (SearchItem) -> String?, onDismiss: () -> Unit) {
    val accent = LocalCoverTheme.current.accent
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchItem>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(setOf<String>()) }
    var source by remember { mutableStateOf(com.jimz.jimztune.data.search.SearchSource.MUSIC) }

    LaunchedEffect(query, source) {
        val q = query.trim()
        if (q.length < 2) { results = null; return@LaunchedEffect }
        delay(450)
        loading = true
        results = try { AppGraph.searchRepository.searchSongs(q, source).items.filter { it.type == SearchType.SONG } } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { emptyList() }
        loading = false
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0B0E1F)).systemBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(hint, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
                Text("Selesai", color = Color.Black, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(CircleShape).background(accent).clickable(onClick = onDismiss).padding(horizontal = 18.dp, vertical = 10.dp))
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.09f)).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Cari lagu atau artis", color = Color.White.copy(alpha = 0.4f), fontSize = 15.sp)
                    BasicTextField(value = query, onValueChange = { query = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                }
            }
            com.jimz.jimztune.ui.components.SourceToggle(
                selected = source, onSelect = { source = it }, accent = accent, textColor = Color.White,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val r = results
                when {
                    loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = accent) }
                    r == null -> Text("Ketik minimal 2 huruf untuk mencari.", color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(24.dp))
                    r.isEmpty() -> Text("Tidak ditemukan.", color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(24.dp))
                    else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(r, key = { it.id }) { s ->
                            SongRow(s, onClick = {
                                scope.launch {
                                    val err = onPick(s)
                                    if (err != null) toast(err) else { done = done + s.id; if (closeOnPick) onDismiss() }
                                }
                            }) {
                                if (s.id in done) Icon(Icons.Rounded.Check, null, tint = accent, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoomScreen(roomId: String, onBack: () -> Unit) {
    val accent = LocalCoverTheme.current.accent
    val player: PlayerViewModel = viewModel()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(roomId) { RoomSession.start(player, roomId); started = true }
    // Room ditutup / terputus → kembali.
    LaunchedEffect(RoomSession.roomId, started) { if (started && RoomSession.roomId == null) onBack() }
    LaunchedEffect(RoomSession.notice) {
        val n = RoomSession.notice
        if (n != null) { toast(n); RoomSession.notice = null }
    }

    val st = RoomSession.state
    val meId = AppGraph.auth.session?.userId
    val owner = st != null && st.ownerId == meId
    var tab by remember { mutableIntStateOf(0) }
    var picker by remember { mutableStateOf<String?>(null) }   // "play" | "queue" | "request"
    var inviting by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    SocialScaffold(
        title = st?.name ?: "Dengar Bareng",
        subtitle = st?.let { "${it.members.count { m -> m.online }} online · ${it.members.size} pendengar" },
        onBack = onBack
    ) {
        if (st == null) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = Color.White) }
            return@SocialScaffold
        }
        // ---- Sedang diputar ----
        val song = st.song
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(22.dp)).background(Panel).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f))) {
                    AsyncImage(song?.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (song == null) "Belum ada lagu" else if (st.playing) "SEDANG DIPUTAR" else "DIJEDA", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(song?.title ?: (if (owner) "Putar lagu pertama untuk membuka sesi" else "Menunggu pemilik memutar lagu"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (song != null) Text(song.subtitle.substringBefore(" • "), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val ui = player.ui
            val progress = if (ui.durationMs > 0 && ui.current?.id == song?.id) (ui.positionMs.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxSize().clip(CircleShape).background(accent))
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (owner) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(accent).clickable { player.togglePlay() }, Alignment.Center) {
                        Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(28.dp))
                    }
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { RoomSession.skip(player) }, Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    ActionPill("Putar lagu", true) { picker = "play" }
                } else {
                    Text("Lagu diputar pemilik; kamu mendengar bersamaan.", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    ActionPill("Request lagu", true) { picker = "request" }
                }
            }
        }
        // ---- Tab ----
        val labels = listOf("Antrean", if (owner && st.requests.isNotEmpty()) "Request (${st.requests.size})" else "Request", "Anggota", "Chat")
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
            labels.forEachIndexed { i, l ->
                Column(Modifier.weight(1f).clickable { tab = i }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(l, color = if (tab == i) Color.White else Color.White.copy(alpha = 0.5f), fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp, maxLines = 1)
                    Box(Modifier.padding(top = 6.dp).height(3.dp).width(26.dp).clip(CircleShape).background(if (tab == i) accent else Color.Transparent))
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    if (owner) item { Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), Alignment.CenterEnd) { ActionPill("+ Tambah ke antrean", false) { picker = "queue" } } }
                    if (st.queue.isEmpty()) item { Text("Antrean kosong.", color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(20.dp)) }
                    items(st.queue, key = { it.id }) { q ->
                        SongRow(q.song, sub = q.song.subtitle.substringBefore(" • ") + if (q.by.isNotBlank()) "  ·  oleh ${q.by}" else "",
                            onClick = if (owner) ({ RoomSession.playNow(player, q.song); scope.launch { RoomApi.queueRemove(roomId, q.id) } }) else null) {
                            if (owner) Icon(Icons.Rounded.Close, "Hapus", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(34.dp).clip(CircleShape).clickable { scope.launch { RoomApi.queueRemove(roomId, q.id) } }.padding(7.dp))
                        }
                    }
                }
                1 -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    if (st.requests.isEmpty()) item {
                        Text(if (owner) "Belum ada request dari anggota." else "Belum ada requestmu. Ketuk \"Request lagu\" di atas.", color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(20.dp))
                    }
                    items(st.requests, key = { it.id }) { r ->
                        SongRow(r.song, sub = "diminta ${r.name}") {
                            if (owner) {
                                Icon(Icons.Rounded.Check, "Terima", tint = Color(0xFF4CD964), modifier = Modifier.size(38.dp).clip(CircleShape).clickable { scope.launch { RoomApi.resolve(roomId, r.id, true) } }.padding(8.dp))
                                Icon(Icons.Rounded.Close, "Tolak", tint = Color(0xFFFF6B6B), modifier = Modifier.size(38.dp).clip(CircleShape).clickable { scope.launch { RoomApi.resolve(roomId, r.id, false) } }.padding(8.dp))
                            } else Text("Menunggu", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                        }
                    }
                }
                2 -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    if (owner) item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(18.dp)).background(Panel).padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (st.muteAll) Icons.Rounded.MicOff else Icons.Rounded.Mic, null, tint = if (st.muteAll) Color(0xFFFF6B6B) else Color.White, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Mute semua", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Anggota tidak bisa chat/bicara supaya fokus mendengar", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                                }
                                Switch(checked = st.muteAll, onCheckedChange = { on -> scope.launch { toast(RoomApi.muteAll(roomId, on)) } })
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(Modifier.fillMaxWidth(), Alignment.CenterEnd) { ActionPill("Undang teman", true) { inviting = true } }
                        }
                    }
                    items(st.members, key = { it.id }) { m ->
                        val isOwnerRow = m.id == st.ownerId
                        PersonLine(m.name + if (isOwnerRow) "  👑" else "", null, m.avatar, m.online,
                            sub = if (isOwnerRow) "Pemilik room" else if (m.muted) "Dimute" else if (m.online) "Mendengarkan" else "Tidak aktif",
                            userId = m.id, onClick = { SocialNav.open(SocialPage.Profile(m.id)) }) {
                            if (owner && !isOwnerRow) {
                                Icon(if (m.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic, "Mute", tint = if (m.muted) Color(0xFFFF6B6B) else Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable { scope.launch { RoomApi.muteMember(roomId, m.id, !m.muted) } }.padding(8.dp))
                                Icon(Icons.Rounded.Close, "Keluarkan", tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable { scope.launch { RoomApi.kick(roomId, m.id) } }.padding(8.dp))
                            }
                        }
                    }
                    item {
                        Text(
                            "Suara/mic (seperti panggilan) menyusul di pembaruan berikutnya. Sekarang: dengar bareng, antrean, request, dan chat room.",
                            color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(20.dp)
                        )
                    }
                }
                else -> RoomChat(roomId, owner, st.muteAll || st.meMuted, st.messages, meId, accent)
            }
        }
        // ---- Keluar / tutup ----
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Alignment.Center) {
            Text(if (owner) "Tutup room" else "Keluar dari room", color = Color(0xFFFF6B6B), fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                modifier = Modifier.clip(CircleShape).clickable { confirmLeave = true }.padding(horizontal = 20.dp, vertical = 8.dp))
        }
    }

    if (confirmLeave) Dialog(onDismissRequest = { confirmLeave = false }) {
        Column(Modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xFF1B2050)).padding(20.dp)) {
            Text(if (owner) "Tutup room?" else "Keluar dari room?", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(if (owner) "Semua anggota akan terputus dan sesi berakhir." else "Kamu bisa gabung lagi kalau diundang.", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text("Batal", color = Color.White.copy(alpha = 0.7f), modifier = Modifier.clip(CircleShape).clickable { confirmLeave = false }.padding(horizontal = 14.dp, vertical = 10.dp))
                ActionPill(if (owner) "Tutup" else "Keluar", true) { confirmLeave = false; RoomSession.leave(); onBack() }
            }
        }
    }
    when (picker) {
        "play" -> RoomSongPicker("Putar lagu", "Lagu langsung diputar untuk semua pendengar", true, { s -> RoomSession.playNow(player, s); null }) { picker = null }
        "queue" -> RoomSongPicker("Tambah ke antrean", "Ketuk lagu untuk menambahkan; bisa memilih beberapa", false, { s -> RoomApi.queueAdd(roomId, s) }) { picker = null }
        "request" -> RoomSongPicker("Request lagu", "Pemilik room yang memutuskan akan diputar atau tidak", false, { s -> RoomApi.request(roomId, s) }) { picker = null }
    }
    if (inviting) InviteSheet(roomId, st?.members?.map { it.id }.orEmpty()) { inviting = false }
}

@Composable
private fun RoomChat(roomId: String, owner: Boolean, muted: Boolean, msgs: List<com.jimz.jimztune.data.social.RoomMsg>, meId: String?, accent: Color) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    val locked = muted && !owner
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (msgs.isEmpty()) item { Text("Belum ada pesan. Sapa yang lain!", color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(12.dp)) }
            items(msgs.reversed(), key = { it.id }) { m ->
                val uid = m.userId; val name = m.name; val body = m.body
                val mine = uid == meId
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                    if (!mine) Text(name, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 2.dp))
                    Text(body, color = Color.White, fontSize = 14.sp,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (mine) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.1f)).padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
        }
        if (locked) Text("Chat dimatikan oleh pemilik room (mute).", color = Color(0xFFFF6B6B), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(10.dp))
        else Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.09f)).padding(horizontal = 16.dp, vertical = 11.dp)) {
                if (text.isEmpty()) Text("Tulis pesan", color = Color.White.copy(alpha = 0.4f), fontSize = 15.sp)
                BasicTextField(value = text, onValueChange = { if (it.length <= 300) text = it }, textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White), maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.width(8.dp))
            ActionPill("Kirim", text.isNotBlank()) {
                val t = text.trim()
                if (t.isNotEmpty()) { text = ""; scope.launch { toast(RoomApi.send(roomId, t)) } }
            }
        }
    }
}

@Composable
private fun InviteSheet(roomId: String, already: List<String>, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var friends by remember { mutableStateOf<List<FriendRow>?>(null) }
    var sent by remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(Unit) { friends = SocialApi.friends().value ?: emptyList() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0B0E1F)).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Undang teman", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
                ActionPill("Selesai", true, onDismiss)
            }
            val f = friends
            if (f == null) Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = Color.White) }
            else LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                val list = f.sortedWith(compareByDescending<FriendRow> { it.online == true }.thenBy { it.name.lowercase() })
                items(list, key = { it.userId }) { fr ->
                    val inRoom = fr.userId in already
                    PersonLine(fr.name, fr.username, fr.avatar, fr.online, sub = if (fr.online == true) "Online" else null, userId = fr.userId, onClick = {}) {
                        when {
                            inRoom -> Text("Di room", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                            fr.userId in sent -> Text("Terkirim ✓", color = Color(0xFF4CD964), fontSize = 12.sp)
                            else -> ActionPill("Undang", true) {
                                scope.launch {
                                    val err = RoomApi.invite(roomId, fr.userId)
                                    if (err != null) toast(err) else sent = sent + fr.userId
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
