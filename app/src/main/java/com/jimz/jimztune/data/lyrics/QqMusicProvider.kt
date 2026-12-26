package com.jimz.jimztune.data.lyrics

import com.jimz.jimztune.data.search.Http
import com.jimz.jimztune.data.search.arr
import com.jimz.jimztune.data.search.obj
import com.jimz.jimztune.data.search.objects
import com.jimz.jimztune.data.search.str
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.net.URLEncoder

/** QQ Music: katalog besar (Mandarin, K-pop, J-pop, dan banyak lagu internasional), lirik berbaris dengan waktu. */
class QqMusicProvider : LyricsProvider {
    override val name = "QQ Music"

    private val headers = mapOf(
        "Referer" to "https://y.qq.com/",
        "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"
    )

    private class Pick(val mid: String, val title: String, val artist: String, val dur: Int, val score: Double)

    override suspend fun fetch(q: LyricsQuery): List<LyricsCandidate> {
        val keyword = URLEncoder.encode("${LyricsMatch.searchTitle(q.title)} ${q.artist}".trim(), "UTF-8")
        val search = try {
            JSONObject(Http.get("https://c.y.qq.com/soso/fcgi-bin/client_search_cp?w=$keyword&format=json&p=1&n=8&cr=1&new_json=1&platform=yqq.json", headers))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return emptyList()
        }
        val songs = search.obj("data")?.obj("song")?.arr("list")?.objects().orEmpty()
        val picks = songs.mapNotNull { s ->
            val mid = s.str("mid").ifEmpty { s.str("songmid") }
            if (mid.isEmpty()) return@mapNotNull null
            val title = s.str("name").ifEmpty { s.str("songname") }
            val artist = s.arr("singer").objects().joinToString(", ") { it.str("name") }
            val dur = s.optInt("interval")
            val score = LyricsMatch.score(q, title, artist, dur) ?: return@mapNotNull null
            Pick(mid, title, artist, dur, score)
        }.sortedByDescending { it.score }.take(2)

        val out = ArrayList<LyricsCandidate>()
        for (p in picks) {
            val lyrics = lyricsFor(p.mid) ?: continue
            out += LyricsCandidate(lyrics, p.title, p.artist, p.dur)
        }
        return out
    }

    private suspend fun lyricsFor(mid: String): Lyrics? = try {
        val o = JSONObject(Http.get("https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=$mid&format=json&nobase64=1", headers))
        val raw = unescape(o.str("lyric"))
        if (raw.isNotBlank()) LrcParser.parse(raw, name) else null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /** QQ mengirim teks dengan entitas HTML numerik (&#58; untuk ':' dan seterusnya). */
    private fun unescape(s: String): String =
        Regex("&#(\\d+);").replace(s) { m -> m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value }
            .replace("&amp;", "&").replace("&apos;", "'").replace("&quot;", "\"")
}
