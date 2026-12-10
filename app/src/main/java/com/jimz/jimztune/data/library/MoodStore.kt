package com.jimz.jimztune.data.library

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.jimz.jimztune.data.model.SearchItem
import org.json.JSONArray
import org.json.JSONObject

/** Tag suasana per lagu (disimpan lokal). Satu lagu boleh punya beberapa mood. */
class MoodStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("jimztune_mood", Context.MODE_PRIVATE)
    private val tags = HashMap<String, MutableSet<String>>()
    private val songs = LinkedHashMap<String, SearchItem>()

    /** Naik tiap ada perubahan, supaya UI yang membaca ikut diperbarui. */
    var version by mutableIntStateOf(0)
        private set

    init {
        try {
            val root = JSONObject(prefs.getString("data", "{}") ?: "{}")
            root.keys().forEach { id ->
                val o = root.getJSONObject(id)
                val a = o.getJSONArray("t")
                tags[id] = (0 until a.length()).map { a.getString(it) }.toMutableSet()
                songs[id] = o.getJSONObject("s").toSong()
            }
        } catch (_: Exception) {
        }
    }

    fun tagsOf(id: String): Set<String> { version; return tags[id] ?: emptySet() }

    fun toggle(song: SearchItem, mood: String) {
        val set = tags.getOrPut(song.id) { mutableSetOf() }
        if (!set.add(mood)) set.remove(mood)
        if (set.isEmpty()) { tags.remove(song.id); songs.remove(song.id) } else songs[song.id] = song
        save()
    }

    fun songsFor(mood: String): List<SearchItem> { version; return tags.filterValues { mood in it }.keys.mapNotNull { songs[it] } }

    fun count(mood: String): Int { version; return tags.values.count { mood in it } }

    private fun save() {
        val root = JSONObject()
        tags.forEach { (id, set) ->
            val s = songs[id] ?: return@forEach
            root.put(id, JSONObject().put("t", JSONArray(set.toList())).put("s", s.toJson()))
        }
        prefs.edit().putString("data", root.toString()).apply()
        version++
    }

    companion object {
        val MOODS = listOf("Galau", "Semangat", "Fokus", "Santai", "Pesta", "Romantis", "Nostalgia")
    }
}
