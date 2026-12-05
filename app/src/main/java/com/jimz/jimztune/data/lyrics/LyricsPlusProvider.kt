package com.jimz.jimztune.data.lyrics

import com.jimz.jimztune.data.search.Http
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.net.URLEncoder

/**
 * LyricsPlus (YouLy+): lirik per suku kata dari beberapa penyedia. Server mencocokkan lagunya sendiri,
 * jadi hasilnya diperiksa dari panjang lirik. Dicoba ke beberapa alamat cermin; kalau semuanya gagal, dianggap tidak ada.
 */
class LyricsPlusProvider : LyricsProvider {
    override val name = "LyricsPlus"

    private val hosts = listOf(
        "https://lyricsplus.prjktla.workers.dev",
        "https://lyricsplus.binimum.org"
    )

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    override suspend fun fetch(q: LyricsQuery): List<LyricsCandidate> {
        val title = LyricsMatch.searchTitle(q.title)
        var path = "/v2/lyrics/get?title=${enc(title)}&artist=${enc(q.artist)}"
        if (q.durationSec > 0) path += "&duration=${q.durationSec}"
        for (host in hosts) {
            val root = try {
                JSONObject(Http.get(host + path))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                continue
            }
            val lyrics = parse(root) ?: continue
            return listOf(LyricsCandidate(lyrics, q.title, q.artist, 0, Trust.BLIND))
        }
        return emptyList()
    }

    private fun parse(root: JSONObject): Lyrics? {
        val arr = root.optJSONArray("lyrics") ?: return null
        val out = ArrayList<LyricLine>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val start = o.optLong("time", -1L)
            val syl = o.optJSONArray("syllabus")
            if (syl != null && syl.length() > 0) {
                val sb = StringBuilder()
                val spans = ArrayList<LongArray>()
                for (k in 0 until syl.length()) {
                    val s = syl.optJSONObject(k) ?: continue
                    val piece = s.optString("text")
                    val trimmed = piece.trim()
                    val offset = sb.length
                    val lead = piece.length - piece.trimStart().length
                    sb.append(piece)
                    if (trimmed.isNotEmpty()) {
                        val t = s.optLong("time", start)
                        spans += longArrayOf(t, t + s.optLong("duration", 0L), (offset + lead).toLong(), (offset + lead + trimmed.length).toLong())
                    }
                }
                val full = sb.toString()
                val shift = full.length - full.trimStart().length
                val text = full.trim()
                if (text.isNotEmpty() && spans.isNotEmpty()) {
                    val words = spans.map { LyricWord(it[0], it[1], (it[2] - shift).toInt(), (it[3] - shift).toInt()) }
                    out += LyricLine(words.first().startMs, text, words)
                    continue
                }
            }
            val text = o.optString("text").trim()
            if (text.isNotEmpty() && start >= 0) out += LyricLine(start, text)
        }
        if (out.isEmpty()) return null
        return Lyrics(out.sortedBy { it.timeMs }, synced = true, source = name)
    }
}
