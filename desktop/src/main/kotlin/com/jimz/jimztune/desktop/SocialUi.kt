package com.jimz.jimztune.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun timeOf(iso: String): String = try {
    java.time.OffsetDateTime.parse(iso).atZoneSameInstant(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
} catch (_: Exception) { "" }

@Composable
private fun NeedLogin() {
    Text("Masuk dulu dengan akunmu untuk memakai fitur ini.", color = Mid)
}

/** Lingkaran avatar: foto kalau bisa dimuat, kalau tidak huruf pertama nama. */
@Composable
private fun Avatar(url: String?, name: String, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(High), contentAlignment = Alignment.Center) {
        Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.4f).sp)
        if (!url.isNullOrBlank()) Cover(url, size, circle = true)
    }
}

// ================================================================= TEMAN + DM

@Composable
internal fun FriendsPage() {
    if (!Auth.loggedIn) { NeedLogin(); return }
    var open by remember { mutableStateOf<Friend?>(null) }
    val o = open
    if (o != null) DmScreen(o, onBack = { open = null }) else FriendList(onOpen = { open = it })
}

@Composable
private fun FriendList(onOpen: (Friend) -> Unit) {
    var friends by remember { mutableStateOf<List<Friend>>(emptyList()) }
    var reqs by remember { mutableStateOf<Requests?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<Found>?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun reload() {
        val f = Social.friends(); val r = Social.requests()
        f.value?.let { friends = it }; r.value?.let { reqs = it }
        err = f.error ?: r.error; loaded = true
    }
    LaunchedEffect(Unit) { while (true) { reload(); delay(8000) } }

    Column(Modifier.fillMaxSize()) {
        Text("Teman", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                q, { q = it }, singleLine = true, modifier = Modifier.weight(1f), placeholder = { Text("Cari pengguna untuk ditambah") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (q.trim().length >= 2) scope.launch { val r = Social.search(q.trim()); found = r.value; info = r.error } })
            )
            TextButton(onClick = { if (q.trim().length >= 2) scope.launch { val r = Social.search(q.trim()); found = r.value; info = r.error } }) { Text("Cari") }
        }
        info?.let { Text(it, color = Color(0xFFE0607E), fontSize = 12.sp) }
        err?.let { Text(it, color = Color(0xFFE0607E), fontSize = 12.sp) }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            found?.let { list ->
                item { Text("Hasil pencarian", color = Mid, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp)) }
                if (list.isEmpty()) item { Text("Tidak ada pengguna ditemukan.", color = Mid, fontSize = 13.sp) }
                items(list, key = { "f-" + it.userId }) { u ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(u.avatar, u.name, 40.dp); Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(u.name, color = Color.White, fontWeight = FontWeight.Medium)
                            u.username?.let { Text("@$it", color = Mid, fontSize = 12.sp) }
                        }
                        when (u.relation) {
                            "friend" -> Text("Teman", color = Mid, fontSize = 13.sp)
                            "pending", "outgoing" -> Text("Menunggu", color = Mid, fontSize = 13.sp)
                            else -> Button(onClick = { scope.launch { val r = Social.requestFriend(u.userId); info = r.error ?: "Permintaan terkirim"; found = Social.search(q.trim()).value; reload() } }) { Text("Tambah") }
                        }
                    }
                }
            }
            val inc = reqs?.incoming.orEmpty()
            if (inc.isNotEmpty()) {
                item { Text("Permintaan masuk", color = Mid, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp)) }
                items(inc, key = { "r-" + it.requestId }) { p ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.avatar, p.name, 40.dp); Spacer(Modifier.size(12.dp))
                        Text(p.name, color = Color.White, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        TextButton(onClick = { scope.launch { Social.respond(p.requestId, false); reload() } }) { Text("Tolak", color = Mid) }
                        Button(onClick = { scope.launch { Social.respond(p.requestId, true); reload() } }) { Text("Terima") }
                    }
                }
            }
            item { Text("Teman (${friends.size})", color = Mid, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp)) }
            if (!loaded) item { CircularProgressIndicator(Modifier.size(24.dp)) }
            else if (friends.isEmpty()) item { Text("Belum ada teman. Cari pengguna di atas lalu tekan Tambah.", color = Mid, fontSize = 13.sp) }
            items(friends, key = { "t-" + it.userId }) { f ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onOpen(f) }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Avatar(f.avatar, f.name, 46.dp)
                        if (f.online == true) Box(Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name, color = Color.White, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val sub = f.playing?.let { "Memutar: $it" } ?: f.lastBody?.let { (if (f.lastMine) "Kamu: " else "") + it } ?: f.note.orEmpty()
                        if (sub.isNotEmpty()) Text(sub, color = Mid, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (f.unread > 0) Text(f.unread.toString(), color = Color.White, fontSize = 12.sp, modifier = Modifier.clip(CircleShape).background(Accent).padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun DmScreen(friend: Friend, onBack: () -> Unit) {
    var msgs by remember { mutableStateOf<List<Dm>>(emptyList()) }
    var text by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    suspend fun reload() {
        val r = Social.dmThread(friend.userId)
        r.value?.let { msgs = it }; err = r.error
        if (r.value?.any { !it.mine && !it.read } == true) Social.dmMarkRead(friend.userId)
    }
    LaunchedEffect(friend.userId) { while (true) { reload(); delay(3000) } }
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) state.scrollToItem(msgs.lastIndex) }
    fun send() {
        val t = text.trim(); if (t.isEmpty()) return
        text = ""
        scope.launch { err = Social.dmSend(friend.userId, t); reload() }
    }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
            Avatar(friend.avatar, friend.name, 36.dp); Spacer(Modifier.size(10.dp))
            Column {
                Text(friend.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(if (friend.online == true) "Online" else "", color = Color(0xFF4ADE80), fontSize = 12.sp)
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = state, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(msgs, key = { it.id }) { m -> Bubble(m.body, m.mine, timeOf(m.createdAt) + if (m.mine && m.read) " · dibaca" else "") }
        }
        err?.let { Text(it, color = Color(0xFFE0607E), fontSize = 12.sp) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                text, { text = it }, singleLine = true, modifier = Modifier.weight(1f), placeholder = { Text("Tulis pesan") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() })
            )
            IconButton(onClick = { send() }) { Icon(Icons.Rounded.Send, "Kirim", tint = Accent) }
        }
    }
}

@Composable
private fun Bubble(body: String, mine: Boolean, meta: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            Text(
                body, color = Color.White, modifier = Modifier.widthIn(max = 420.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (mine) Color(0xFF3A5BC7) else High).padding(horizontal = 12.dp, vertical = 8.dp)
            )
            if (meta.isNotEmpty()) Text(meta, color = Mid, fontSize = 10.sp)
        }
    }
}

// ================================================================= CHAT GLOBAL

@Composable
internal fun GlobalChatPage() {
    if (!Auth.loggedIn) { NeedLogin(); return }
    var snap by remember { mutableStateOf<ChatSnap?>(null) }
    var text by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    suspend fun reload() { val r = Social.chat(); r.value?.let { snap = it }; err = r.error }
    LaunchedEffect(Unit) { while (true) { reload(); delay(4000) } }
    val n = snap?.messages?.size ?: 0
    LaunchedEffect(n) { if (n > 0) state.scrollToItem(n - 1) }
    fun send() {
        val t = text.trim(); if (t.isEmpty()) return
        text = ""
        scope.launch { err = Social.chatSend(t); reload() }
    }
    Column(Modifier.fillMaxSize()) {
        Text("Chat global", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
        snap?.pinned?.let { Text("Disematkan - $it", color = Accent, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp)) }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = state, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(snap?.messages.orEmpty(), key = { it.id }) { m ->
                val mine = m.userId == Auth.session?.userId
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Avatar(m.avatar, m.name, 32.dp); Spacer(Modifier.size(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.name, color = if (m.owner) Color(0xFFFBBF24) else if (mine) Accent else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("  " + timeOf(m.createdAt), color = Mid, fontSize = 11.sp)
                        }
                        Text(m.body, color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }
        err?.let { Text(it, color = Color(0xFFE0607E), fontSize = 12.sp) }
        val s = snap
        if (s != null && (!s.enabled || s.muted)) {
            Text(if (!s.enabled) "Chat global sedang ditutup." else "Kamu sedang dibisukan.", color = Mid, fontSize = 13.sp)
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                text, { if (it.length <= (s?.maxLen ?: 300)) text = it }, singleLine = true, modifier = Modifier.weight(1f), placeholder = { Text("Tulis pesan untuk semua") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() })
            )
            IconButton(onClick = { send() }) { Icon(Icons.Rounded.Send, "Kirim", tint = Accent) }
        }
    }
}
