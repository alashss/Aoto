package com.jimz.jimztune.data.lyrics

import com.jimz.jimztune.data.search.Http
import com.jimz.jimztune.data.search.objects
import com.jimz.jimztune.data.search.str
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.math.abs

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

/** Mengambil teks dari alamat; gagal = null (sumber dianggap tidak punya lirik). */
private suspend fun getOrNull(url: String): String? =
    try {
        Http.get(url).takeIf { it.isNotBlank() }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

private fun parseAny(text: String, source: String): Lyrics? =
    if (text.contains("<tt")) TtmlParser.parse(text, source) else LrcParser.parse(text, source)

/** BiniLyrics: lirik TTML (per kata atau per baris) dari katalog lrc.red, dicari lewat judul + artis. */
class BiniLyricsProvider : LyricsProvider {
    override val name = "BiniLyrics"

    override suspend fun fetch(q: LyricsQuery): List<LyricsCandidate> {
        val title = LyricsMatch.searchTitle(q.title)
        val url = "https://lyrics-api.binimum.org/?track=${enc(title)}" + if (q.artist.isNotEmpty()) "&artist=${enc(q.artist)}" else ""
        val root = try {
            JSONObject(Http.get(url))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return emptyList()
        }
        val hits = (root.optJSONArray("results") ?: JSONArray()).objects()
            .filter { q.durationSec <= 0 || abs(it.optInt("duration", 0) - q.durationSec) <= 10 }
            .take(3)
        val out = ArrayList<LyricsCandidate>()
        for (h in hits) {
            val ttml = getOrNull(h.str("lyricsUrl")) ?: continue
            val lyrics = TtmlParser.parse(ttml, name) ?: continue
            out += LyricsCandidate(lyrics, h.str("track_name"), h.str("artist_name"), h.optInt("duration", 0))
        }
        return out
    }
}

/** lrc.red: katalog lirik bersinkron terbuka. Dicari dengan judul + artis, lalu diambil per ISRC. */
class LrcRedProvider : LyricsProvider {
    override val name = "lrc.red"

    override suspend fun fetch(q: LyricsQuery): List<LyricsCandidate> {
        val title = LyricsMatch.searchTitle(q.title)
        val query = (title + " " + q.artist).trim()
        val root = try {
            JSONObject(Http.get("https://lrc.red/search.json?q=${enc(query)}"))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return emptyList()
        }
        val hits = (root.optJSONArray("hits") ?: JSONArray()).objects()
            .filter { q.durationSec <= 0 || abs(it.optDouble("duration", 0.0) - q.durationSec) <= 10.0 }
            .take(3)
        val out = ArrayList<LyricsCandidate>()
        for (h in hits) {
            val isrc = h.str("isrc")
            if (isrc.isEmpty()) continue
            val lyrics = getOrNull("https://lrc.red/s/$isrc.ttml")?.let { TtmlParser.parse(it, name) }
                ?: getOrNull("https://lrc.red/s/$isrc.lrc")?.let { LrcParser.parse(it, name) }
                ?: continue
            out += LyricsCandidate(lyrics, h.str("title"), h.str("artist"), h.optDouble("duration", 0.0).toInt())
        }
        return out
    }
}

/** Unison: lirik komunitas. Bentuk jawabannya dibaca secara longgar (LRC, TTML, atau teks biasa). */
class UnisonProvider : LyricsProvider {
    override val name = "Unison"

    private fun strings(v: Any?, out: MutableList<String>) {
        when (v) {
            is String -> out += v
            is JSONObject -> v.keys().forEach { strings(v.opt(it), out) }
            is JSONArray -> for (i in 0 until v.length()) strings(v.opt(i), out)
        }
    }

    override suspend fun fetch(q: LyricsQuery): List<LyricsCandidate> {
        val title = LyricsMatch.searchTitle(q.title)
        val body = getOrNull("https://unison.boidu.dev/lyrics?song=${enc(title)}&artist=${enc(q.artist)}") ?: return emptyList()
        val root = try {
            JSONObject(body)
        } catch (_: Exception) {
            return emptyList()
        }
        if (root.has("success") && !root.optBoolean("success", true)) return emptyList()
        val all = ArrayList<String>()
        strings(root, all)
        val lrc = Regex("\\[\\d{1,3}:\\d{2}")
        val synced = all.firstOrNull { lrc.containsMatchIn(it) || it.contains("<tt") }
        val lyrics = synced?.let { parseAny(it, name) }
            ?: all.filter { it.count { c -> c == '\n' } >= 3 }.maxByOrNull { it.length }?.let { LrcParser.plain(it, name) }
            ?: return emptyList()
        return listOf(LyricsCandidate(lyrics, q.title, q.artist, 0, Trust.BLIND))
    }
}

/** Teks percakapan (subtitle) video YouTube yang sama persis. Per baris; kalau YouTube menolak, dianggap tidak ada. */
class YouTubeSubtitleProvider : LyricsProvider {
    override val name = "YouTube Subtitle"

    override suspend fun fetch(q: LyricsQuery): List<LyricsCandidate> {
        val client = JSONObject()
            .put("clientName", "ANDROID").put("clientVersion", "20.10.38")
            .put("androidSdkVersion", 30).put("hl", "en").put("gl", "US")
        val body = JSONObject()
            .put("context", JSONObject().put("client", client))
            .put("videoId", q.videoId)
            .put("contentCheckOk", true).put("racyCheckOk", true)
            .toString()
        val player = try {
            JSONObject(
                Http.postJson(
                    "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                    body,
                    mapOf(
                        "User-Agent" to "com.google.android.youtube/20.10.38 (Linux; U; Android 11) gzip",
                        "X-YouTube-Client-Name" to "3",
                        "X-YouTube-Client-Version" to "20.10.38"
                    )
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return emptyList()
        }
        val tracks = player.optJSONObject("captions")?.optJSONObject("playerCaptionsTracklistRenderer")
            ?.optJSONArray("captionTracks")?.objects().orEmpty()
            .filter { it.str("baseUrl").isNotEmpty() }
        val track = tracks.firstOrNull { it.str("kind") != "asr" } ?: tracks.firstOrNull() ?: return emptyList()
        val json = getOrNull(track.str("baseUrl") + "&fmt=json3") ?: return emptyList()
        val events = try {
            JSONObject(json).optJSONArray("events")?.objects().orEmpty()
        } catch (_: Exception) {
            return emptyList()
        }
        val lines = ArrayList<LyricLine>()
        for (e in events) {
            val segs = e.optJSONArray("segs") ?: continue
            val text = (0 until segs.length()).joinToString("") { segs.optJSONObject(it)?.optString("utf8").orEmpty() }
                .replace("\n", " ").trim()
            if (text.isEmpty()) continue
            lines += LyricLine(e.optLong("tStartMs", 0L), text)
        }
        if (lines.size < 4) return emptyList()
        return listOf(LyricsCandidate(Lyrics(lines.sortedBy { it.timeMs }, synced = true, source = name), q.title, q.artist, 0, Trust.EXACT_ID))
    }
}
