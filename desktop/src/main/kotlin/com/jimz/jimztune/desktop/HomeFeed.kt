package com.jimz.jimztune.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal class HfShelfDef(val key: String, val title: String, val query: String)

/**
 * Isi Beranda yang selalu ada: beberapa rak lagu dari kueri tetap. Disimpan di memori dan di ~/.aoto/home_feed.json
 * supaya saat dibuka lagi langsung tampil, lalu disegarkan di latar (maks 3 pencarian sekaligus).
 */
internal object HomeFeed {
    val defs = listOf(
        HfShelfDef("new", "Rilis terbaru Indonesia", "lagu indonesia terbaru 2026"),
        HfShelfDef("top", "Top hits Indonesia", "top hits indonesia"),
        HfShelfDef("west", "Pop barat populer", "lagu pop barat populer"),
        HfShelfDef("chill", "Santai", "lagu santai"),
        HfShelfDef("sad", "Galau", "lagu galau"),
        HfShelfDef("energy", "Semangat", "lagu semangat"),
        HfShelfDef("dangdut", "Dangdut koplo", "dangdut koplo"),
        HfShelfDef("kpop", "K-Pop hits", "K-pop hits")
    )

    private val file = File(System.getProperty("user.home"), ".aoto/home_feed.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()
    private var updatedAt = 0L

    var data by mutableStateOf<Map<String, List<Song>>>(emptyMap()); private set
    var loading by mutableStateOf(false); private set
    /** true setelah satu putaran muat selesai (berhasil atau tidak). */
    var tried by mutableStateOf(false); private set

    init {
        try {
            if (file.exists()) {
                val o = JSONObject(file.readText())
                updatedAt = o.optLong("time", 0L)
                val sh = o.optJSONObject("shelves")
                val m = LinkedHashMap<String, List<Song>>()
                if (sh != null) for (d in defs) {
                    val arr = sh.optJSONArray(d.key) ?: continue
                    val list = ArrayList<Song>()
                    for (i in 0 until arr.length()) {
                        val a = arr.optJSONObject(i) ?: continue
                        val id = a.optString("id")
                        if (id.isEmpty()) continue
                        list.add(Song(id, a.optString("title"), a.optString("artist"), a.optString("thumb"), a.optInt("duration")))
                    }
                    if (list.isNotEmpty()) m[d.key] = list
                }
                data = m
            }
        } catch (_: Exception) { }
    }

    fun hasMissing(): Boolean = defs.any { data[it.key].isNullOrEmpty() }

    /** Dipanggil saat Beranda dibuka: segarkan bila kosong, ada rak yang hilang, atau cache lebih dari 30 menit. */
    fun ensure() {
        if (loading) return
        if (data.isEmpty() || hasMissing() || System.currentTimeMillis() - updatedAt > 30 * 60_000L) refresh()
    }

    fun refresh() {
        if (loading) return
        loading = true
        scope.launch {
            try {
                val sem = Semaphore(3)
                defs.map { d ->
                    async {
                        sem.withPermit {
                            try {
                                val r = Net.search(d.query).distinctBy { it.id }.take(20)
                                if (r.isNotEmpty()) synchronized(lock) { data = data + (d.key to r) }
                            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { }
                        }
                    }
                }.awaitAll()
                if (data.isNotEmpty()) { updatedAt = System.currentTimeMillis(); save() }
            } catch (_: Exception) {
            } finally {
                tried = true
                loading = false
            }
        }
    }

    private fun save() {
        try {
            val sh = JSONObject()
            val snap = data
            for (d in defs) {
                val list = snap[d.key] ?: continue
                val arr = JSONArray()
                list.forEach { s -> arr.put(JSONObject().put("id", s.id).put("title", s.title).put("artist", s.artist).put("thumb", s.thumb).put("duration", s.duration)) }
                sh.put(d.key, arr)
            }
            file.parentFile?.mkdirs()
            file.writeText(JSONObject().put("time", updatedAt).put("shelves", sh).toString())
        } catch (_: Exception) { }
    }
}
