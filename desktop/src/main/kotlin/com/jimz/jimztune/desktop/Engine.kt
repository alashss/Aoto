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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Pemutar: antrean, acak, ulang, volume, geser posisi. Audio lewat JavaFX MediaPlayer. */
object Engine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var mp: MediaPlayer? = null
    private var gen = 0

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

    init { try { Platform.startup { } } catch (_: IllegalStateException) { /* sudah jalan */ } ; Platform.setImplicitExit(false) }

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
        Platform.runLater { mp?.dispose(); mp = null }
        index = -1; playing = false; loading = false; position = 0f; duration = 0f
    }

    private fun load(i: Int) {
        val song = queue.getOrNull(i) ?: return
        val g = ++gen
        index = i; loading = true; error = null; playing = false; position = 0f; duration = song.duration.toFloat()
        Store.played(song)
        Listen.newPlay(song)
        job?.cancel()
        job = scope.launch {
            try {
                val url = Downloads.localUri(song.id) ?: Net.audioUrl(song.id)
                Platform.runLater {
                    if (g != gen) return@runLater
                    mp?.dispose()
                    val p = MediaPlayer(Media(url))
                    p.volume = volume.toDouble()
                    Fx.apply(p)
                    p.setOnReady { if (g == gen) { duration = p.totalDuration.toSeconds().toFloat(); loading = false } }
                    p.setOnPlaying { if (g == gen) { playing = true; loading = false } }
                    p.setOnPaused { if (g == gen) playing = false }
                    p.setOnEndOfMedia { if (g == gen) next(auto = true) }
                    p.setOnError { if (g == gen) { error = "Gagal memutar: ${p.error?.message ?: "tidak diketahui"}"; loading = false; playing = false } }
                    p.currentTimeProperty().addListener { _, _, t -> if (g == gen) position = t.toSeconds().toFloat() }
                    mp = p
                    p.play()
                }
            } catch (e: Exception) {
                if (g == gen) { error = "Gagal memuat: ${e.message ?: e::class.simpleName}"; loading = false }
            }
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
