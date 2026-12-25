package com.jimz.jimztune.desktop

import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Favorit dan riwayat, disimpan di %USERPROFILE%\.aoto\library.json. */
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
    fun toggleFav(s: Song) { val i = favorites.indexOfFirst { it.id == s.id }; if (i >= 0) favorites.removeAt(i) else favorites.add(0, s); save() }
    fun played(s: Song) { history.removeAll { it.id == s.id }; history.add(0, s); while (history.size > 200) history.removeAt(history.lastIndex); save() }
    fun clearHistory() { history.clear(); save() }
}
