package com.jimz.jimztune.data.social

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.data.model.SearchItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Sesi Dengar Bareng yang tetap hidup walau layar room ditutup:
 * - member: pemutar lokal mengikuti keadaan room (lagu, posisi, putar/jeda);
 * - pemilik: keadaan pemutarnya dipublikasikan ke room, dan lagu berikutnya diambil dari antrean saat lagu habis.
 */
object RoomSession {
    var roomId by mutableStateOf<String?>(null)
        private set
    var state by mutableStateOf<RoomState?>(null)
        private set
    var notice by mutableStateOf<String?>(null)

    /** Ulangi (khusus pemilik): 0 = mati, 1 = semua lagu dari atas ke bawah, 2 = satu lagu. */
    var repeat by mutableStateOf(0)
        private set

    // Lagu yang sudah diputar di sesi ini, berurutan: dipakai tombol sebelumnya & ulangi semua.
    private val played = mutableListOf<SearchItem>()
    private var idx = -1

    val isOwner: Boolean get() = state?.ownerId?.isNotBlank() == true && state?.ownerId == AppGraph.auth.session?.userId

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    // pencatatan sisi pemilik
    private var lastSig = ""
    private var lastPubAt = 0L
    private var lastPubPos = 0L
    private var lastPubPlaying = false
    private var endedFor: String? = null
    private var lastAdvanceFail = 0L

    fun start(player: PlayerViewModel, id: String) {
        if (roomId == id && job?.isActive == true) return
        stop()
        roomId = id
        state = null
        lastSig = ""; lastPubAt = 0L; endedFor = null
        played.clear(); idx = -1; repeat = 0
        job = scope.launch {
            var fails = 0
            while (isActive) {
                val res = withContext(Dispatchers.IO) { try { RoomApi.state(id) } catch (_: Exception) { null } }
                val st = res?.value
                if (st == null) {
                    fails++
                    if (fails >= 8) { notice = "Koneksi ke room terputus"; stop(); return@launch }
                } else {
                    fails = 0
                    if (st.closed) { notice = "Room sudah ditutup"; stop(); return@launch }
                    state = st
                    player.roomIsolate()
                    if (st.ownerId == AppGraph.auth.session?.userId) ownerTick(player, st) else player.applyRoom(st.song, st.livePositionMs, st.playing)
                }
                delay(if (st?.ownerId == AppGraph.auth.session?.userId) 350 else 450)
            }
        }
    }

    private suspend fun ownerTick(player: PlayerViewModel, st: RoomState) {
        val id = roomId ?: return
        val p = player.ui
        val cur = p.current
        val now = System.currentTimeMillis()
        if (cur != null) noteStarted(cur)
        // Lagu habis → ulangi / lanjut ke berikutnya.
        val ended = cur != null && (p.ended || (p.durationMs > 0 && p.positionMs >= p.durationMs - 800 && !p.isPlaying && !p.isBuffering))
        if (!ended && endedFor != null && endedFor != cur?.id) endedFor = null
        if (ended && (endedFor != cur?.id || (st.queue.isNotEmpty() && now - lastAdvanceFail > 2500))) {
            endedFor = cur?.id
            if (repeat == 2) { player.play(listOf(cur!!), 0); lastSig = ""; endedFor = null; return }
            if (advance(player, id, quiet = true)) { lastSig = ""; return }
            lastAdvanceFail = now
        }
        // Siapkan lagu antrean teratas lebih awal supaya perpindahan tanpa jeda.
        st.queue.firstOrNull()?.let { com.jimz.jimztune.data.stream.StreamResolver.prefetch(it.song.id) }
        val sig = (cur?.id ?: "") + "|" + p.isPlaying
        val expected = lastPubPos + if (lastPubPlaying) now - lastPubAt else 0L
        val jumped = kotlin.math.abs(p.positionMs - expected) > 700
        if (sig != lastSig || jumped || now - lastPubAt > 1500) {
            lastSig = sig; lastPubAt = now; lastPubPos = p.positionMs; lastPubPlaying = p.isPlaying
            withContext(Dispatchers.IO) { try { RoomApi.setPlayback(id, cur, p.positionMs, p.isPlaying) } catch (_: Exception) { } }
        }
    }

    /** Mencatat lagu yang sedang diputar ke riwayat sesi (kecuali kalau kita sedang menelusuri riwayat). */
    private fun noteStarted(cur: SearchItem) {
        if (played.getOrNull(idx)?.id == cur.id) return
        played.add(cur)
        idx = played.lastIndex
    }

    /** Lagu berikutnya: riwayat di depan dulu, lalu antrean, lalu (ulangi semua) kembali ke lagu pertama. */
    private suspend fun advance(player: PlayerViewModel, id: String, quiet: Boolean): Boolean {
        if (idx in 0 until played.lastIndex) { idx++; player.play(listOf(played[idx]), 0); return true }
        val next = withContext(Dispatchers.IO) { try { RoomApi.queuePop(id) } catch (_: Exception) { null } }
        if (next != null) { player.play(listOf(next), 0); return true }
        // Cadangan: kalau RPC pop gagal/tidak terbaca, ambil langsung dari antrean yang sudah kita punya dan hapus di server.
        val head = state?.queue?.firstOrNull()
        if (head != null) {
            withContext(Dispatchers.IO) { try { RoomApi.queueRemove(id, head.id) } catch (_: Exception) { } }
            player.play(listOf(head.song), 0)
            return true
        }
        if (repeat == 1 && played.size > 1) { idx = 0; player.play(listOf(played[0]), 0); return true }
        if (repeat == 1 && played.size == 1) { player.play(listOf(played[0]), 0); return true }
        if (!quiet) notice = "Antrean kosong"
        return false
    }

    fun cycleRepeat() { repeat = (repeat + 1) % 3 }

    /** Pemilik: lagu sebelumnya (kalau sudah lewat 3 detik, ulang dari awal). */
    fun previous(player: PlayerViewModel) {
        if (player.ui.positionMs > 3000 || idx <= 0) { player.seekTo(0); return }
        idx--
        player.play(listOf(played[idx]), 0)
        lastSig = ""
    }

    /** Pemilik: putar lagu sekarang juga dan umumkan. */
    fun playNow(player: PlayerViewModel, song: com.jimz.jimztune.data.model.SearchItem) {
        player.play(listOf(song), 0)
        lastSig = ""
    }

    /** Pemilik: lagu berikutnya. */
    fun skip(player: PlayerViewModel) {
        val id = roomId ?: return
        scope.launch { if (advance(player, id, quiet = false)) lastSig = "" }
    }

    /** Keluar room (pemilik = menutup room). */
    fun leave() {
        val id = roomId
        stop()
        if (id != null) CoroutineScope(Dispatchers.IO).launch { try { RoomApi.leave(id) } catch (_: Exception) { } }
    }

    fun stop() {
        job?.cancel(); job = null
        roomId = null
        state = null
    }
}
