package com.jimz.jimztune.data.search

import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.model.SearchType
import com.jimz.jimztune.data.model.isLongVersion
import com.jimz.jimztune.data.model.isNormalSong
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

/**
 * Lagu yang MIRIP dengan satu lagu (genre, suasana, era) untuk mengisi antrean. Memakai "radio" YouTube Music
 * (sama seperti tombol Radio di aplikasi YTM), bukan urutan hasil pencarian yang isinya hampir sama semua.
 */
object SimilarSongs {
    private fun key(i: SearchItem) = i.title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim() + "|" +
        i.subtitle.substringBefore(" • ").lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    /** Radio YouTube Music dari [videoId]; urutan = tingkat kemiripan. */
    suspend fun radio(videoId: String): List<SearchItem> {
        val body = JSONObject()
            .put("context", Ytm.context())
            .put("videoId", videoId)
            .put("playlistId", "RDAMVM$videoId")
            .put("isAudioOnly", true)
            .put("tunerSettingValue", "AUTOMIX_SETTING_NORMAL")
            .toString()
        val json = JSONObject(Http.postJson("${Ytm.BASE}/next?prettyPrint=false", body, Ytm.headers))
        val out = ArrayList<SearchItem>()
        for (r in json.findAll("playlistPanelVideoRenderer")) {
            val id = r.optString("videoId")
            if (id.isEmpty()) continue
            val title = YtmParse.runsText(r.optJSONObject("title"))
            if (title.isBlank()) continue
            val by = r.obj("longBylineText")?.arr("runs")?.objects().orEmpty()
                .map { it.optString("text") }.filter { it.isNotBlank() && it.trim() != "•" }.joinToString(" • ")
            val len = YtmParse.runsText(r.optJSONObject("lengthText")).ifBlank { null }
            out += SearchItem(id, SearchType.SONG, title, by, YtmParse.thumb(r.optJSONObject("thumbnail"), 300), len)
        }
        return out
    }

    /**
     * Antrean untuk [seed]: radio dulu; kalau kosong/gagal, lagu lain dari artis yang sama.
     * Hasil tidak memuat [seed], bebas duplikat, dan hanya lagu biasa (bukan mix/loop panjang).
     */
    suspend fun forSong(seed: SearchItem, exclude: Set<String> = emptySet(), limit: Int = 40): List<SearchItem> {
        var list: List<SearchItem> = try {
            radio(seed.id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        if (list.count { it.id != seed.id } < 5) {
            val artist = seed.subtitle.substringBefore(" • ").trim()
            if (artist.isNotBlank()) {
                val more = try {
                    AppGraph.searchRepository.searchSongs(artist, SearchSource.MUSIC).items
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList()
                }
                list = list + more
            }
        }
        val seen = HashSet<String>().apply { add(key(seed)) }
        return list.asSequence()
            .filter { it.id != seed.id && it.id !in exclude && it.type == SearchType.SONG && !it.isLongVersion }
            .filter { it.durationText == null || it.isNormalSong }
            .filter { seen.add(key(it)) }
            .take(limit)
            .toList()
    }
}
