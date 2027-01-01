package com.jimz.jimztune.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

private fun httpText(url: String, headers: Map<String, String> = emptyMap()): String? = try {
    val b = okhttp3.Request.Builder().url(url).header("User-Agent", "Aoto/1.1 (personal use)")
    headers.forEach { (k, v) -> b.header(k, v) }
    Net.http.newCall(b.build()).execute().use { if (it.isSuccessful) it.body?.string() else null }
} catch (_: Exception) { null }

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

// ===================================================================== LIRIK (LRCLIB)

data class LyricLine(val timeMs: Long, val text: String)
class LyricsResult(val lines: List<LyricLine>, val synced: Boolean, val source: String)

object Lyrics {
    private val cache = HashMap<String, LyricsResult?>()
    private val tag = Regex("""\[(\d+):(\d+)(?:[.:](\d+))?]""")

    private fun parseLrc(raw: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        raw.lineSequence().forEach { line ->
            val tags = tag.findAll(line).toList()
            if (tags.isEmpty()) return@forEach
            val text = line.substring(tags.last().range.last + 1).trim()
            if (text.isEmpty()) return@forEach
            tags.forEach { m ->
                val frac = m.groupValues[3]
                val ms = if (frac.isEmpty()) 0L else (frac.padEnd(3, '0').take(3)).toLong()
                out.add(LyricLine(m.groupValues[1].toLong() * 60_000 + m.groupValues[2].toLong() * 1000 + ms, text))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    private fun clean(s: String): String = s.replace(Regex("""\s*[\(\[][^\)\]]*[\)\]]"""), "")
        .replace(Regex("""(?i)\b(official|lyrics?|video|audio|mv|hd|4k)\b.*$"""), "").trim()

    private fun candidate(o: JSONObject): LyricsResult? {
        if (o.optBoolean("instrumental", false)) return null
        val synced = o.optString("syncedLyrics")
        if (synced.isNotBlank()) parseLrc(synced).takeIf { it.isNotEmpty() }?.let { return LyricsResult(it, true, "LrcLib") }
        val plain = o.optString("plainLyrics")
        if (plain.isNotBlank()) return LyricsResult(plain.lines().filter { it.isNotBlank() }.map { LyricLine(0, it.trim()) }, false, "LrcLib")
        return null
    }

    private fun fromLrc(raw: String, source: String): LyricsResult? =
        parseLrc(raw).takeIf { it.isNotEmpty() }?.let { LyricsResult(it, true, source) }

    private fun near(durA: Int, durB: Int) = durA <= 0 || durB <= 0 || Math.abs(durA - durB) <= 8

    /** NetEase Cloud Music: koleksi besar, lirik berwaktu. */
    private fun netEase(title: String, artist: String, dur: Int): LyricsResult? {
        val h = mapOf("Referer" to "https://music.163.com/", "Cookie" to "os=pc; appver=2.9.7")
        val search = httpText("https://music.163.com/api/search/get/web?csrf_token=&s=${enc("$title $artist".trim())}&type=1&offset=0&limit=6", h) ?: return null
        val songs = JSONObject(search).optJSONObject("result")?.optJSONArray("songs")?.objs().orEmpty()
        val pick = songs.firstOrNull { near(dur, (it.optLong("duration") / 1000).toInt()) } ?: return null
        val lyric = httpText("https://music.163.com/api/song/lyric?id=${pick.optLong("id")}&lv=1&kv=1&tv=-1", h) ?: return null
        val lrc = JSONObject(lyric).optJSONObject("lrc")?.optString("lyric").orEmpty()
        return if (lrc.isNotBlank()) fromLrc(lrc, "NetEase") else null
    }

    /** QQ Music. */
    private fun qq(title: String, artist: String, dur: Int): LyricsResult? {
        val h = mapOf("Referer" to "https://y.qq.com/")
        val search = httpText("https://c.y.qq.com/soso/fcgi-bin/client_search_cp?w=${enc("$title $artist".trim())}&format=json&p=1&n=6&cr=1&new_json=1&platform=yqq.json", h) ?: return null
        val list = JSONObject(search).optJSONObject("data")?.optJSONObject("song")?.optJSONArray("list")?.objs().orEmpty()
        val pick = list.firstOrNull { near(dur, it.optInt("interval")) } ?: return null
        val mid = pick.optString("mid").ifEmpty { pick.optString("songmid") }
        if (mid.isEmpty()) return null
        val body = httpText("https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=$mid&format=json&nobase64=1", h) ?: return null
        val raw = Regex("&#(\\d+);").replace(JSONObject(body).optString("lyric")) { m -> m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value }
        return if (raw.isNotBlank()) fromLrc(raw, "QQ Music") else null
    }

    suspend fun load(song: Song): LyricsResult? = withContext(Dispatchers.IO) {
        if (cache.containsKey(song.id)) return@withContext cache[song.id]
        var title = clean(song.title); var artist = song.artist.removeSuffix(" - Topic").trim()
        if (" - " in title) { artist = title.substringBefore(" - ").trim(); title = clean(title.substringAfter(" - ")) }
        var res: LyricsResult? = null
        try {
            var url = "https://lrclib.net/api/get?track_name=${enc(title)}&artist_name=${enc(artist)}"
            if (song.duration > 0) url += "&duration=${song.duration}"
            httpText(url)?.let { res = candidate(JSONObject(it)) }
            if (res == null) {
                val list = httpText("https://lrclib.net/api/search?q=${enc("$title $artist".trim())}")?.let { JSONArray(it) }
                if (list != null) {
                    val cands = (0 until list.length()).mapNotNull { list.optJSONObject(it) }
                    // utamakan yang bersinkron dan durasinya paling dekat
                    val best = cands.filter { it.optString("syncedLyrics").isNotBlank() }.minByOrNull { Math.abs(it.optDouble("duration", 0.0) - song.duration) }
                        ?: cands.firstOrNull()
                    best?.let { res = candidate(it) }
                }
            }
        } catch (_: Exception) { }
        // Sumber cadangan: LRCLIB hanya punya berbaris-baris biasa untuk banyak lagu, atau tidak punya sama sekali.
        if (res == null || res?.synced == false) {
            for (src in listOf<() -> LyricsResult?>({ netEase(title, artist, song.duration) }, { qq(title, artist, song.duration) })) {
                val r = try { src() } catch (_: Exception) { null }
                if (r != null) { if (res == null || r.synced) res = r; if (r.synced) break }
            }
        }
        cache[song.id] = res
        res
    }
}

// ===================================================================== PERINGKAT

data class RankRow(val rank: Int, val userId: String?, val name: String, val avatar: String?, val value: Long)
class RankBoard(val rows: List<RankRow>, val meRank: Int?, val meValue: Long?)

fun fmtRupiah(v: Long): String = "Rp " + String.format(java.util.Locale("id", "ID"), "%,d", v)

object Ranking {
    suspend fun load(kind: String, period: String): R<RankBoard> {
        val rpc = if (kind == "donate") "leaderboard_donations" else "leaderboard_listen"
        val r = Cloud.json("POST", "/rest/v1/rpc/$rpc", JSONObject().put("p_period", period).put("p_limit", 50).toString(), Auth.validToken())
        if (!r.ok) return R(null, Cloud.errorText(r))
        return try {
            val o = JSONObject(r.body)
            val a = o.optJSONArray("rows") ?: JSONArray()
            val rows = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map {
                RankRow(it.optInt("rank"), if (it.isNull("user_id")) null else it.optString("user_id"),
                    (if (it.isNull("name")) "Pengguna" else it.optString("name")).substringBefore("@"),
                    if (it.isNull("avatar_url")) null else it.optString("avatar_url").ifBlank { null }, it.optLong("value"))
            }
            val me = o.optJSONObject("me")
            R(RankBoard(rows, me?.optInt("rank"), me?.optLong("value")))
        } catch (_: Exception) { R(null, "Respons server tidak dikenali") }
    }
}

// ===================================================================== PROFIL

class TopSong(val title: String, val artist: String, val plays: Int)
class Profile(
    val id: String, val name: String, val username: String?, val avatar: String?, val bio: String, val joined: String?,
    val seconds: Long, val plays: Int, val level: Int, val weekSeconds: Long, val days: Int, val friends: Int?, val top: List<TopSong>
)

object Profiles {
    suspend fun get(userId: String): R<Profile> {
        val token = Auth.validToken() ?: return R(null, "Masuk dulu")
        val r = Cloud.json("POST", "/rest/v1/rpc/get_user_profile", JSONObject().put("p_user", userId).toString(), token)
        if (!r.ok) return R(null, Cloud.errorText(r))
        return try {
            if (r.body.trim() == "null") return R(null, "Profil tidak ditemukan")
            val o = JSONObject(r.body)
            fun s(k: String): String? = if (o.isNull(k)) null else o.optString(k).ifBlank { null }
            val st = o.optJSONObject("stats")
            val tp = o.optJSONArray("top")
            R(Profile(
                o.optString("id"), o.optString("name"), s("username"), s("avatar"), o.optString("bio"), s("joined"),
                st?.optLong("seconds") ?: 0, st?.optInt("plays") ?: 0, st?.optInt("level", 1) ?: 1, st?.optLong("week_seconds") ?: 0, st?.optInt("days") ?: 0,
                if (o.isNull("friends")) null else o.optInt("friends"),
                (0 until (tp?.length() ?: 0)).mapNotNull { tp?.optJSONObject(it) }.map { TopSong(it.optString("title"), it.optString("artist"), it.optInt("plays")) }
            ))
        } catch (_: Exception) { R(null, "Respons server tidak dikenali") }
    }
}

// ===================================================================== UNDUHAN

class Dl(val song: Song, val path: String)

/** Unduhan: audio disimpan di folder Musik\Aoto dan bisa diputar tanpa internet. */
object Downloads {
    private val dir = File(System.getProperty("user.home"), "Music/Aoto")
    private val index = File(System.getProperty("user.home"), ".aoto/downloads.json")
    val items = mutableStateListOf<Dl>()
    val active = mutableStateMapOf<String, Float>()
    val errors = mutableStateMapOf<String, String>()

    init {
        try {
            if (index.exists()) {
                val a = JSONArray(index.readText())
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val f = File(o.optString("path"))
                    if (f.exists()) items.add(Dl(Song(o.optString("id"), o.optString("t"), o.optString("a"), o.optString("i"), o.optInt("d")), f.path))
                }
            }
        } catch (_: Exception) { }
    }

    private fun save() {
        try {
            index.parentFile?.mkdirs()
            val a = JSONArray(); items.forEach { a.put(JSONObject().put("id", it.song.id).put("t", it.song.title).put("a", it.song.artist).put("i", it.song.thumb).put("d", it.song.duration).put("path", it.path)) }
            index.writeText(a.toString())
        } catch (_: Exception) { }
    }

    fun has(id: String) = items.any { it.song.id == id }
    fun localUri(id: String): String? = items.firstOrNull { it.song.id == id }?.let { File(it.path).takeIf { f -> f.exists() }?.toURI()?.toString() }

    suspend fun download(s: Song) {
        if (has(s.id) || active.containsKey(s.id)) return
        active[s.id] = 0f; errors.remove(s.id)
        try {
            withContext(Dispatchers.IO) {
                val url = Net.audioUrl(s.id)
                dir.mkdirs()
                val safe = s.title.replace(Regex("""[\\/:*?"<>|]"""), "_").take(80)
                val f = File(dir, "$safe [${s.id}].m4a")
                Net.http.newCall(okhttp3.Request.Builder().url(url).header("User-Agent", Stream.UA).header("Range", "bytes=0-").build()).execute().use { r ->
                    if (!r.isSuccessful) throw java.io.IOException("HTTP ${r.code}")
                    val body = r.body ?: throw java.io.IOException("Kosong")
                    val len = body.contentLength()
                    var done = 0L
                    body.byteStream().use { input -> f.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf); if (n < 0) break
                            out.write(buf, 0, n); done += n
                            if (len > 0) active[s.id] = (done.toFloat() / len).coerceIn(0f, 1f)
                        }
                    } }
                }
                items.add(0, Dl(s, f.path)); save()
            }
        } catch (e: Exception) {
            errors[s.id] = "Gagal mengunduh: ${e.message ?: e::class.simpleName}"
        } finally { active.remove(s.id) }
    }

    fun remove(id: String) {
        val i = items.indexOfFirst { it.song.id == id }; if (i < 0) return
        try { File(items[i].path).delete() } catch (_: Exception) { }
        items.removeAt(i); save()
    }

    val folder: String get() = dir.path
}
