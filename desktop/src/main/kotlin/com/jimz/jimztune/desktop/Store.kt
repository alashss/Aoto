package com.jimz.jimztune.desktop

import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Pl(val id: String, val name: String, val role: String, val songs: List<Song>) {
    val editable: Boolean get() = role != "follow"
}

/** Favorit, riwayat, dan playlist. Salinan lokal di %USERPROFILE%\.aoto\library.json; kalau sudah login sumber utamanya akun (Supabase). */
object Store {
    private val file = File(System.getProperty("user.home"), ".aoto/library.json")
    val favorites = mutableStateListOf<Song>()
    val history = mutableStateListOf<Song>()
    val playlists = mutableStateListOf<Pl>()

    init {
        try {
            if (file.exists()) {
                val o = JSONObject(file.readText())
                read(o.optJSONArray("fav"), favorites)
                read(o.optJSONArray("hist"), history)
                val a = o.optJSONArray("pl")
                if (a != null) for (i in 0 until a.length()) {
                    val p = a.optJSONObject(i) ?: continue
                    val songs = ArrayList<Song>(); read(p.optJSONArray("songs"), songs)
                    playlists.add(Pl(p.optString("id"), p.optString("name"), p.optString("role").ifEmpty { "own" }, songs))
                }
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
            val pl = JSONArray(); playlists.forEach { pl.put(JSONObject().put("id", it.id).put("name", it.name).put("role", it.role).put("songs", write(it.songs))) }
            file.writeText(JSONObject().put("fav", write(favorites)).put("hist", write(history)).put("pl", pl).toString())
        } catch (_: Exception) { /* gagal simpan: data tetap ada di memori */ }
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

    // ---- playlist
    fun createPlaylist(name: String): String {
        val id = java.util.UUID.randomUUID().toString()
        playlists.add(0, Pl(id, name.trim().ifEmpty { "Playlist baru" }, "own", emptyList()))
        save(); Sync.createPlaylist(id, name.trim().ifEmpty { "Playlist baru" })
        return id
    }

    fun renamePlaylist(id: String, name: String) {
        val i = playlists.indexOfFirst { it.id == id }; if (i < 0 || name.isBlank()) return
        playlists[i] = playlists[i].copy(name = name.trim()); save(); Sync.renamePlaylist(id, name.trim())
    }

    fun deletePlaylist(id: String) { playlists.removeAll { it.id == id }; save(); Sync.deletePlaylist(id) }

    fun addToPlaylist(id: String, s: Song) {
        val i = playlists.indexOfFirst { it.id == id }; if (i < 0) return
        val p = playlists[i]
        if (p.songs.none { it.id == s.id }) { playlists[i] = p.copy(songs = p.songs + s); save(); Sync.addToPlaylist(id, s) }
    }

    fun removeFromPlaylist(id: String, songId: String) {
        val i = playlists.indexOfFirst { it.id == id }; if (i < 0) return
        playlists[i] = playlists[i].copy(songs = playlists[i].songs.filter { it.id != songId }); save(); Sync.removeFromPlaylist(id, songId)
    }

    /** Isi dari akun menggantikan isi lokal. */
    fun replaceFromCloud(fav: List<Song>, hist: List<Song>, pls: List<Pl>) {
        favorites.clear(); favorites.addAll(fav); history.clear(); history.addAll(hist.take(50))
        playlists.clear(); playlists.addAll(pls); save()
    }

    /** Dipanggil saat keluar akun: data akun tidak boleh tertinggal di laptop. */
    fun clearAll() { favorites.clear(); history.clear(); playlists.clear(); save() }
}
