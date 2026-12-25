package com.jimz.jimztune.desktop

import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Favorit dan riwayat. Salinan lokal di %USERPROFILE%\.aoto\library.json; kalau sudah login, sumber utamanya akun (Supabase). */
object Store {
    private val file = File(System.getProperty("user.home"), ".aoto/library.json")
    val favorites = mutableStateListOf<Song>()
    val history = mutableStateListOf<Song>()

    init {
        try {
            if (file.exists()) {
                val o = JSONObject(file.readText())
                read(o.optJSONArray("fav"), favorites)
                read(o.optJSONArray("hist"), history)
            }
        } catch (_: Exception) { /* berkas rusak: mulai kosong */ }
    }

    private fun read(a: JSONArray?, into: MutableList<Song>) {
        if (a == null) return
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            into.add(Song(o.getString("id"), o.optString("t"), o.optString("a"), o.optString("i"), o.optInt("d")))
        }
    }

    private fun write(list: List<Song>) = JSONArray().also { a ->
        list.forEach { a.put(JSONObject().put("id", it.id).put("t", it.title).put("a", it.artist).put("i", it.thumb).put("d", it.duration)) }
    }

    private fun save() {
        try {
            file.parentFile?.mkdirs()
            file.writeText(JSONObject().put("fav", write(favorites)).put("hist", write(history)).toString())
        } catch (_: Exception) { /* gagal simpan: abaikan, data tetap ada di memori */ }
    }

    fun isFav(id: String) = favorites.any { it.id == id }
    fun toggleFav(s: Song) {
        val i = favorites.indexOfFirst { it.id == s.id }
        val on = i < 0
        if (on) favorites.add(0, s) else favorites.removeAt(i)
        save(); Sync.setFavorite(s, on)
    }
    fun played(s: Song) {
        history.removeAll { it.id == s.id }; history.add(0, s); while (history.size > 50) history.removeAt(history.lastIndex)
        save(); Sync.addHistory(s)
    }
    fun clearHistory() { history.clear(); save(); Sync.clearHistory() }

    /** Isi dari akun menggantikan isi lokal. */
    fun replaceFromCloud(fav: List<Song>, hist: List<Song>) {
        favorites.clear(); favorites.addAll(fav); history.clear(); history.addAll(hist.take(50)); save()
    }

    /** Dipanggil saat keluar akun: data akun tidak boleh tertinggal di laptop. */
    fun clearAll() { favorites.clear(); history.clear(); save() }
}
