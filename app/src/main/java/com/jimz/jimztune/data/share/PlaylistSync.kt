package com.jimz.jimztune.data.share

import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.library.Playlist
import com.jimz.jimztune.data.library.PlaylistPerson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Menjaga playlist bersama tetap sama di semua perangkat:
 * - pemilik dan kolaborator yang mengubah lagu otomatis diunggah (ditunda sebentar supaya tidak boros),
 * - semua salinan (pemilik, kolaborator, pengikut) mengambil perubahan terbaru dari server.
 */
object PlaylistSync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val jobs = HashMap<String, Job>()
    private val pending = HashSet<String>()

    private fun codeOf(p: Playlist): String? =
        p.sharedCode ?: if (p.role == Playlist.ROLE_OWN) ShareLinks.codeFor(AppGraph.appContext, p.id) else null

    /** Dipanggil setiap kali lagu di playlist berubah. Tidak melakukan apa-apa kalau playlist tidak dibagikan. */
    fun pushSongs(id: String) {
        val p = AppGraph.library.playlist(id) ?: return
        if (!p.canEditSongs || codeOf(p) == null) return
        pending.add(id)
        jobs[id]?.cancel()
        jobs[id] = scope.launch {
            delay(900)
            flush(id)
        }
    }

    private suspend fun flush(id: String) {
        val p = AppGraph.library.playlist(id) ?: run { pending.remove(id); return }
        val code = codeOf(p) ?: run { pending.remove(id); return }
        val ok = try {
            ShareLinks.pushSongs(AppGraph.appContext, id, code, p.name, p.songs, p.role == Playlist.ROLE_OWN)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        // Gagal (offline): tetap tertunda, dicoba lagi saat sinkron berikutnya.
        if (ok) pending.remove(id)
    }

    /** Ambil isi terbaru dari server untuk satu playlist. */
    suspend fun pull(id: String) {
        val p = AppGraph.library.playlist(id) ?: return
        val code = codeOf(p) ?: return
        if (id in pending) { flush(id); if (id in pending) return }
        val sp = withContext(Dispatchers.IO) { ShareLinks.fetch(code) } ?: return
        val cur = AppGraph.library.playlist(id) ?: return
        val collabs = sp.collaborators.map { PlaylistPerson(it.id, it.name, it.avatarUrl) }
        val role = when {
            cur.role == Playlist.ROLE_OWN -> null
            sp.isCollab -> Playlist.ROLE_COLLAB
            else -> Playlist.ROLE_FOLLOW
        }
        val changed = cur.remoteStamp != sp.updatedAt || cur.collabs.map { it.id } != collabs.map { it.id } || (role != null && role != cur.role)
        if (!changed) return
        // Milik sendiri: hanya ambil lagu kalau ada kolaborator yang mengubah (stempel berbeda dari yang kita unggah).
        AppGraph.library.applyRemote(id, sp.title, sp.songs, sp.creator.name, sp.creator.avatarUrl, collabs, sp.updatedAt, role)
    }

    suspend fun syncAll() {
        AppGraph.library.playlists.filter { it.isShared }.forEach { pull(it.id) }
    }
}
