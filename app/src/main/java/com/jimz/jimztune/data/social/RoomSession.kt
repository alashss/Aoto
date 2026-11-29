package com.jimz.jimztune.data.social

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.player.PlayerViewModel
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

    val isOwner: Boolean get() = state?.ownerId?.isNotBlank() == true && state?.ownerId == AppGraph.auth.session?.userId

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    // pencatatan sisi pemilik
    private var lastSig = ""
    private var lastPubAt = 0L
    private var lastPubPos = 0L
    private var lastPubPlaying = false
    private var endedFor: String? = null

    fun start(player: PlayerViewModel, id: String) {
        if (roomId == id && job?.isActive == true) return
        stop()
        roomId = id
        state = null
        lastSig = ""; lastPubAt = 0L; endedFor = null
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
                    if (st.ownerId == AppGraph.auth.session?.userId) ownerTick(player, st) else player.applyRoom(st.song, st.livePositionMs, st.playing)
                }
                delay(1200)
            }
        }
    }

    private suspend fun ownerTick(player: PlayerViewModel, st: RoomState) {
        val id = roomId ?: return
        val p = player.ui
        val cur = p.current
        val now = System.currentTimeMillis()
        // Lagu habis → ambil dari antrean.
        val ended = cur != null && p.durationMs > 0 && p.positionMs >= p.durationMs - 800 && !p.isPlaying && !p.isBuffering
        if (!ended && endedFor != null && endedFor != cur?.id) endedFor = null
        if (ended && endedFor != cur?.id) {
            endedFor = cur?.id
            val next = withContext(Dispatchers.IO) { try { RoomApi.queuePop(id) } catch (_: Exception) { null } }
            if (next != null) { player.play(listOf(next), 0); lastSig = ""; return }
        }
        val sig = (cur?.id ?: "") + "|" + p.isPlaying
        val expected = lastPubPos + if (lastPubPlaying) now - lastPubAt else 0L
        val jumped = kotlin.math.abs(p.positionMs - expected) > 3000
        if (sig != lastSig || jumped || now - lastPubAt > 4000) {
            lastSig = sig; lastPubAt = now; lastPubPos = p.positionMs; lastPubPlaying = p.isPlaying
            withContext(Dispatchers.IO) { try { RoomApi.setPlayback(id, cur, p.positionMs, p.isPlaying) } catch (_: Exception) { } }
        }
    }

    /** Pemilik: putar lagu sekarang juga dan umumkan. */
    fun playNow(player: PlayerViewModel, song: com.jimz.jimztune.data.model.SearchItem) {
        player.play(listOf(song), 0)
        lastSig = ""
    }

    /** Pemilik: lagu berikutnya dari antrean. */
    fun skip(player: PlayerViewModel) {
        val id = roomId ?: return
        scope.launch {
            val next = withContext(Dispatchers.IO) { try { RoomApi.queuePop(id) } catch (_: Exception) { null } }
            if (next != null) { player.play(listOf(next), 0); lastSig = "" } else notice = "Antrean kosong"
        }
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
