package com.jimz.jimztune.ui.library

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.library.Playlist
import com.jimz.jimztune.data.share.ShareLinks
import com.jimz.jimztune.data.share.SharedPlaylist
import com.jimz.jimztune.ui.auth.ProfileAvatar
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import com.jimz.jimztune.util.shareText
import kotlinx.coroutines.launch

/**
 * Pengaturan playlist bersama: Publik/Privat, daftar kolaborator (keluarkan), undang, dan setel ulang tautan undangan.
 * Untuk playlist orang lain (hanya-baca / kolaborator) hanya menampilkan pemilik dan kolaborator.
 */
@Composable
fun PlaylistSettingsSheet(p: Playlist, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = LocalCoverTheme.current.accent
    val owner = p.role == Playlist.ROLE_OWN
    var code by remember { mutableStateOf(p.sharedCode ?: ShareLinks.codeFor(context, p.id)) }
    var info by remember { mutableStateOf<SharedPlaylist?>(null) }
    var busy by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(code, refresh) {
        val c = code ?: return@LaunchedEffect
        info = try { ShareLinks.fetch(c) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
    }
    fun toast(m: String) = Toast.makeText(context, m, Toast.LENGTH_SHORT).show()
    suspend fun ensure(): String? {
        code?.let { return it }
        val c = ShareLinks.ensureCode(context, p.id, p.name, p.songs)
        code = c
        return c
    }

    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text("Pengaturan playlist", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(p.name, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(14.dp))

            if (owner) {
                val isPublic = info?.isPublic ?: true
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isPublic) "Publik" else "Privat", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(
                            if (isPublic) "Siapa pun dengan tautan bisa melihat dan menyimpan playlist ini."
                            else "Hanya kamu dan kolaborator yang bisa membuka. Salinan orang lain berhenti diperbarui.",
                            fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                    Switch(
                        checked = isPublic,
                        enabled = !busy && p.songs.isNotEmpty(),
                        onCheckedChange = { want ->
                            scope.launch {
                                busy = true
                                val c = ensure()
                                if (c == null) toast("Gagal. Cek koneksi dan login.")
                                else if (!ShareLinks.setPublic(c, want)) toast("Gagal mengubah. Sudah menjalankan SQL tahap 49?")
                                else { toast(if (want) "Playlist jadi publik" else "Playlist jadi privat"); refresh++ }
                                busy = false
                            }
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            val ow = info
            Text("Orang di playlist ini", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = accent)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val name = if (owner) "Kamu (pemilik)" else (p.ownerName ?: ow?.creator?.name ?: "Pemilik")
                val avatar = if (owner) AppGraph.profile.profile?.avatarUrl else (p.ownerAvatar ?: ow?.creator?.avatarUrl)
                ProfileAvatar(url = avatar, name = name, size = 38.dp, accent = accent)
                Text(name, modifier = Modifier.weight(1f).padding(start = 12.dp), fontWeight = FontWeight.Medium)
                Text("Pemilik", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
            }
            val collabs = ow?.collaborators ?: emptyList()
            if (collabs.isEmpty()) {
                Text(
                    if (code == null) "Belum dibagikan. Undang seseorang untuk mulai berkolaborasi." else "Belum ada kolaborator.",
                    fontSize = 13.sp, color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            collabs.forEach { c ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatar(url = c.avatarUrl, name = c.name, size = 38.dp, accent = accent)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(c.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (c.username != null) Text("@${c.username}", fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f))
                    }
                    if (owner) Text(
                        "Keluarkan", color = Color(0xFFFF6B7A), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(8.dp)
                            .let { m -> m }
                            .clickableNoRipple {
                                val c0 = code ?: return@clickableNoRipple
                                scope.launch {
                                    if (ShareLinks.leaveCollab(c0, c.id)) { toast("${c.name} dikeluarkan"); refresh++ } else toast("Gagal mengeluarkan")
                                }
                            }
                    )
                }
            }

            if (owner) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillTextButton("Undang kolaborator", onClick = {
                        if (busy) return@PillTextButton
                        scope.launch {
                            busy = true
                            val c = ensure()
                            val tk = if (c != null) ShareLinks.inviteToken(c) else null
                            if (c != null && tk != null) context.shareText(p.name, "🎵 Ayo kolaborasi di playlist \"${p.name}\" di Aoto\n\n" + ShareLinks.inviteLink(c, tk))
                            else toast("Gagal membuat undangan. Sudah menjalankan SQL tahap 48 dan login?")
                            busy = false
                        }
                    }, modifier = Modifier.weight(1f))
                    PillTextButton("Setel ulang undangan", onClick = {
                        val c = code ?: return@PillTextButton toast("Belum ada undangan")
                        scope.launch {
                            if (ShareLinks.inviteToken(c, reset = true) != null) { toast("Tautan undangan lama mati, semua kolaborator dikeluarkan"); refresh++ }
                            else toast("Gagal")
                        }
                    }, modifier = Modifier.weight(1f), primary = false)
                }
                Text(
                    "Setel ulang mematikan tautan undangan lama dan mengeluarkan semua kolaborator.",
                    fontSize = 11.sp, color = Color.White.copy(alpha = 0.45f), modifier = Modifier.padding(top = 6.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.then(
    Modifier.clickable(
        interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(),
        indication = null,
        onClick = onClick
    )
)
