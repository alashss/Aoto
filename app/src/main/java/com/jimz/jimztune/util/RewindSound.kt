package com.jimz.jimztune.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jimz.jimztune.R
import com.jimz.jimztune.data.stream.StreamResolver
import com.jimz.jimztune.AppGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/**
 * Suara untuk Aoto Rewind: musik latar lembut, efek tiap pindah slide (whoosh, tik hitung, dentuman, kilau, lonceng)
 * dan potongan lagu nomor satu saat slide lagunya tampil. Efek dibuat sendiri (res/raw), bukan sampel berhak cipta.
 */
object RewindSound {
    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()
    private val ready = HashSet<Int>()
    private var bed: MediaPlayer? = null
    private var snip: MediaPlayer? = null
    private var snipFor: String? = null
    private val http = OkHttpClient()
    private var prefs: android.content.SharedPreferences? = null

    var muted by mutableStateOf(false)
        private set

    fun start(ctx: Context) {
        val app = ctx.applicationContext
        prefs = app.getSharedPreferences("jimztune_rewind_sound", Context.MODE_PRIVATE)
        muted = prefs?.getBoolean("muted", false) ?: false
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build().also { sp ->
            sp.setOnLoadCompleteListener { _, id, status -> if (status == 0) synchronized(ready) { ready += id } }
            mapOf(
                "whoosh" to R.raw.rw_whoosh, "tick" to R.raw.rw_tick, "boom" to R.raw.rw_boom, "sparkle" to R.raw.rw_sparkle,
                "chime" to R.raw.rw_chime, "riser" to R.raw.rw_riser, "pop" to R.raw.rw_pop
            ).forEach { (k, r) -> ids[k] = sp.load(app, r, 1) }
        }
        try {
            bed = MediaPlayer.create(app, R.raw.rw_bed)?.apply { isLooping = true; setVolume(0f, 0f); if (!muted) start() }
        } catch (_: Exception) {
        }
        bedVolume(0.38f)
    }

    fun toggleMute() {
        muted = !muted
        prefs?.edit()?.putBoolean("muted", muted)?.apply()
        try { if (muted) { bed?.pause(); snip?.pause() } else { bed?.start(); snip?.start() } } catch (_: Exception) {}
    }

    private fun bedVolume(v: Float) { try { bed?.setVolume(v, v) } catch (_: Exception) {} }

    fun sfx(name: String, vol: Float = 1f) {
        if (muted) return
        val id = ids[name] ?: return
        synchronized(ready) { if (id !in ready) return }
        pool?.play(id, vol, vol, 1, 0, 1f)
    }

    private suspend fun fade(mp: MediaPlayer?, from: Float, to: Float, ms: Int) {
        val steps = 12
        for (i in 1..steps) {
            val v = from + (to - from) * i / steps
            try { mp?.setVolume(v, v) } catch (_: Exception) {}
            delay(ms / steps.toLong())
        }
    }

    fun stopSnippet() {
        try { snip?.stop() } catch (_: Exception) {}
        snip?.release(); snip = null; snipFor = null
        bedVolume(0.38f)
    }

    /** Memutar potongan lagu; bila gagal (offline, dll.) cukup diam dan musik latar tetap jalan. */
    suspend fun snippet(ctx: Context, songId: String) {
        if (snipFor == songId || muted) return
        stopSnippet()
        snipFor = songId
        val file: File? = withContext(Dispatchers.IO) {
            try {
                AppGraph.downloads.localFile(songId) ?: run {
                    val url = StreamResolver.resolve(songId)
                    val out = File(ctx.cacheDir, "rw_snip.bin")
                    val b = Request.Builder().url(url).header("Range", "bytes=0-1900000")
                    StreamResolver.userAgentFor(url)?.let { b.header("User-Agent", it) }
                    http.newCall(b.build()).execute().use { r ->
                        if (!r.isSuccessful) return@run null
                        out.outputStream().use { o -> r.body?.byteStream()?.copyTo(o) }
                    }
                    out.takeIf { it.length() > 50_000 }
                }
            } catch (_: Exception) { null }
        } ?: return
        if (snipFor != songId) return
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            mp.setDataSource(file.absolutePath)
            withContext(Dispatchers.IO) { mp.prepare() }
            if (file.parentFile?.name != ctx.cacheDir.name && mp.duration > 90_000) mp.seekTo(45_000)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.start()
            snip = mp
            bedVolume(0.1f)
            fade(mp, 0f, 0.95f, 900)
        } catch (_: Exception) {
            snip?.release(); snip = null
        }
    }

    /** Dipanggil tiap pindah slide: efek yang cocok untuk slide itu. */
    suspend fun onPage(ctx: Context, page: Int, topSongId: String?) {
        if (page != 4) stopSnippet()
        when (page) {
            0 -> { sfx("riser"); delay(1500); sfx("chime") }
            1 -> { sfx("whoosh"); delay(350); var gap = 130L; repeat(14) { sfx("tick", 0.8f); delay(gap); gap = (gap * 0.92f).toLong().coerceAtLeast(45) }; sfx("pop") }
            4 -> { sfx("whoosh"); delay(500); sfx("boom", 0.8f); if (topSongId != null) snippet(ctx, topSongId) }
            6 -> { sfx("whoosh"); delay(650); sfx("boom") }
            7 -> { sfx("whoosh"); delay(500); sfx("pop") }
            9 -> { sfx("whoosh"); delay(800); sfx("boom"); delay(250); sfx("sparkle") }
            10 -> { sfx("chime"); delay(300); sfx("sparkle") }
            else -> sfx("whoosh")
        }
    }

    fun release() {
        stopSnippet()
        try { bed?.stop() } catch (_: Exception) {}
        bed?.release(); bed = null
        pool?.release(); pool = null
        ids.clear(); synchronized(ready) { ready.clear() }
    }
}
