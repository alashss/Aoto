package com.jimz.jimztune.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import javafx.application.Platform
import javafx.scene.media.Media
import javafx.scene.media.MediaPlayer
import javafx.util.Duration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Pemutar: antrean, acak, ulang, volume, geser posisi. Audio lewat JavaFX MediaPlayer. */
object Engine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    @Volatile private var mp: MediaPlayer? = null
    @Volatile private var gen = 0
    private const val TOTAL_MS = 30_000L
    private const val CANCELLED = "dibatalkan"

    val queue = mutableStateListOf<Song>()
    var index by mutableIntStateOf(-1); private set
    var playing by mutableStateOf(false); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var position by mutableFloatStateOf(0f); private set
    var duration by mutableFloatStateOf(0f); private set
    var volume by mutableFloatStateOf(0.8f); private set
    var shuffle by mutableStateOf(false)
    /** 0 = mati, 1 = ulang semua, 2 = ulang satu lagu */
    var repeat by mutableIntStateOf(0)

    val current: Song? get() = queue.getOrNull(index)

    init { try { Platform.startup { } } catch (_: IllegalStateException) { /* sudah jalan */ } ; Platform.setImplicitExit(false); Net.warmUp() }

    fun playList(list: List<Song>, start: Int) {
        queue.clear(); queue.addAll(list); load(start)
    }

    fun enqueue(s: Song) { if (queue.isEmpty()) playList(listOf(s), 0) else queue.add(s) }
    fun playNext(s: Song) { if (queue.isEmpty()) playList(listOf(s), 0) else queue.add((index + 1).coerceAtMost(queue.size), s) }
    fun jump(i: Int) { if (i in queue.indices) load(i) }
    fun removeAt(i: Int) {
        if (i !in queue.indices) return
        queue.removeAt(i)
        if (i < index) index-- else if (i == index) { if (queue.isEmpty()) stop() else load(index.coerceAtMost(queue.lastIndex)) }
    }

    private fun stop() {
        gen++; job?.cancel()
        Stream.onLoad("")
        disposePlayer()
        index = -1; playing = false; loading = false; position = 0f; duration = 0f
    }

    private fun disposePlayer() {
        Platform.runLater {
            val p = mp
            mp = null
            if (p != null) { try { p.dispose() } catch (_: Exception) { } }
        }
    }

    private fun load(i: Int) {
        val song = queue.getOrNull(i) ?: return
        val g = ++gen
        index = i
        beginLoading(song)
        Store.played(song)
        Listen.newPlay(song)
        startJob(song, g, upcomingId())
    }

    /** Coba lagi lagu yang sedang dipilih (setelah error / macet). */
    fun retry() {
        val song = current ?: return
        val g = ++gen
        beginLoading(song)
        Stream.invalidate(song.id)
        startJob(song, g, upcomingId())
    }

    private fun beginLoading(song: Song) {
        loading = true; error = null; playing = false; position = 0f; duration = song.duration.toFloat()
        disposePlayer()
    }

    /** Id lagu berikutnya yang pasti (tanpa acak) untuk prefetch; kosong bila tidak ada. */
    private fun upcomingId(): String {
        if (shuffle || repeat == 2 || queue.size < 2) return ""
        var n = -1
        if (index + 1 < queue.size) n = index + 1 else if (repeat == 1) n = 0
        if (n < 0) return ""
        return queue.getOrNull(n)?.id.orEmpty()
    }

    private fun startJob(song: Song, g: Int, upId: String) {
        job?.cancel()
        Stream.onLoad(song.id)
        job = scope.launch {
            try {
                play(song, g, upId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (g == gen) {
                    error = "Gagal memuat lagu: ${(e.message ?: e.javaClass.simpleName).take(120)}"
                    loading = false; playing = false
                }
            }
        }
    }

    private fun afterStart(upId: String) {
        if (upId.isNotEmpty() && !Downloads.has(upId)) Stream.prefetch(upId)
    }

    private suspend fun play(song: Song, g: Int, upId: String) {
        var lastErr = "tidak diketahui"
        val offline = Downloads.localUri(song.id)
        if (offline != null) {
            val e = startPlayer(offline, g)
            if (g != gen) return
            if (e == null) { afterStart(upId); return }
            lastErr = e
        }
        val result: Boolean? = withTimeoutOrNull(TOTAL_MS) {
            var ok = false
            val cached = Stream.cachedFile(song.id)
            if (cached != null) {
                val e = startPlayer(cached.toURI().toString(), g)
                if (g != gen) return@withTimeoutOrNull true
                if (e == null) ok = true else { Stream.deleteFile(cached); lastErr = e }
            }
            val skip = HashSet<String>()
            var tries = 0
            while (!ok && tries < 2) {
                if (g != gen) return@withTimeoutOrNull true
                tries++
                try {
                    val res = Stream.resolve(song.id, skip)
                    skip.add(res.provider)
                    val f = Stream.fetchFile(song.id, res.cands.first())
                    val e = startPlayer(f.toURI().toString(), g)
                    if (g != gen) return@withTimeoutOrNull true
                    if (e == null) ok = true else { Stream.deleteFile(f); Stream.invalidate(song.id); lastErr = e }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Stream.invalidate(song.id)
                    lastErr = e.message ?: e.javaClass.simpleName
                }
            }
            ok
        }
        if (g != gen) return
        if (result == true) {
            afterStart(upId)
        } else if (result == null) {
            Stream.cancelDownload(song.id)
            error = "Terlalu lama memuat lagu (lebih dari 30 detik). Periksa koneksi internet lalu coba lagi."
            loading = false; playing = false
        } else {
            error = "Tidak bisa memutar lagu ini (${lastErr.take(120)}). Periksa koneksi internet lalu coba lagi."
            loading = false; playing = false
        }
    }

    /** Buat MediaPlayer di thread FX. Mengembalikan null bila siap, atau pesan galat. Player gagal otomatis dibuang. */
    private suspend fun startPlayer(uri: String, g: Int): String? {
        val ready = CompletableDeferred<String?>()
        val holder = arrayOfNulls<MediaPlayer>(1)
        Platform.runLater {
            if (g != gen) {
                ready.complete(CANCELLED)
                return@runLater
            }
            try {
                val old = mp
                if (old != null) { mp = null; try { old.dispose() } catch (_: Exception) { } }
                val media = Media(uri)
                val p = MediaPlayer(media)
                holder[0] = p
                val fail: (String) -> Unit = { msg ->
                    if (!ready.isCompleted) {
                        ready.complete(msg)
                        Platform.runLater {
                            try { p.dispose() } catch (_: Exception) { }
                            if (mp === p) mp = null
                        }
                    }
                }
                p.volume = volume.toDouble()
                Fx.apply(p)
                media.setOnError { fail("media: " + (media.error?.message ?: "galat")) }
                p.setOnReady {
                    if (g == gen) {
                        val d = p.totalDuration.toSeconds()
                        if (!d.isNaN() && !d.isInfinite() && d > 0.0) duration = d.toFloat()
                        loading = false
                        ready.complete(null)
                    } else {
                        ready.complete(CANCELLED)
                    }
                }
                p.setOnPlaying { if (g == gen) { playing = true; loading = false } }
                p.setOnPaused { if (g == gen) playing = false }
                p.setOnEndOfMedia { if (g == gen) next(auto = true) }
                p.setOnError {
                    val m = p.error?.message ?: "tidak diketahui"
                    if (!ready.isCompleted) {
                        fail(m)
                    } else if (g == gen) {
                        error = "Gagal memutar: $m"
                        loading = false; playing = false
                    }
                }
                p.currentTimeProperty().addListener { _, _, t -> if (g == gen) position = t.toSeconds().toFloat() }
                mp = p
                p.play()
            } catch (e: Exception) {
                ready.complete("gagal membuat pemutar: " + (e.message ?: e.javaClass.simpleName))
            }
        }
        try {
            return ready.await()
        } catch (e: CancellationException) {
            Platform.runLater {
                val p = holder[0]
                if (p != null && !ready.isCompleted) {
                    try { p.dispose() } catch (_: Exception) { }
                    if (mp === p) mp = null
                }
            }
            throw e
        }
    }

    fun applyFx() { val p = mp ?: return; Platform.runLater { Fx.apply(p) } }

    fun toggle() { val p = mp ?: return; Platform.runLater { if (p.status == MediaPlayer.Status.PLAYING) p.pause() else p.play() } }
    fun seek(sec: Float) { val p = mp ?: return; position = sec; Platform.runLater { p.seek(Duration.seconds(sec.toDouble())) } }
    fun changeVolume(v: Float) { volume = v.coerceIn(0f, 1f); val p = mp ?: return; Platform.runLater { p.volume = volume.toDouble() } }

    fun next(auto: Boolean = false) {
        if (queue.isEmpty()) return
        if (auto && repeat == 2) { load(index); return }
        val n = when {
            shuffle && queue.size > 1 -> generateSequence { queue.indices.random() }.first { it != index }
            index + 1 < queue.size -> index + 1
            repeat == 1 || !auto -> 0
            else -> { stopAtEnd(); return }
        }
        load(n)
    }

    private fun stopAtEnd() { playing = false; position = 0f; Platform.runLater { mp?.seek(Duration.ZERO); mp?.pause() } }

    fun prev() {
        if (queue.isEmpty()) return
        if (position > 3f) { seek(0f); return }
        load(if (index > 0) index - 1 else queue.lastIndex)
    }
}
