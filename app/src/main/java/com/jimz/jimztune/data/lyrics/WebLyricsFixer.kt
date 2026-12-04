package com.jimz.jimztune.data.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.util.concurrent.TimeUnit

/**
 * Membetulkan hasil dengar AI memakai lirik asli dari web, langsung dari HP (tidak bergantung pada server):
 * cari halaman lirik, pilih yang paling cocok dengan hasil dengar, lalu tiap baris yang mirip diganti teks webnya.
 * Baris yang sangat berbeda dari semua sumber dibiarkan apa adanya.
 */
object WebLyricsFixer {
    class Result(val lines: List<String>, val matched: Int, val pages: Int)

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS).readTimeout(6, TimeUnit.SECONDS).callTimeout(9, TimeUnit.SECONDS).build()
    private val BAD = listOf("youtube.com", "facebook.com", "instagram.com", "tiktok.com", "spotify.com", "apple.com", "wikipedia.org", "pinterest.com", "bing.com", "duckduckgo.com", "microsoft.com", "google.com")
    private const val UA = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"

    private fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun bigrams(t: String): HashMap<String, Int> {
        val m = HashMap<String, Int>()
        for (i in 0 until t.length - 1) { val g = t.substring(i, i + 2); m[g] = (m[g] ?: 0) + 1 }
        return m
    }

    private class Prep(val text: String, val norm: String, val bg: HashMap<String, Int>)
    private fun prep(s: String): Prep { val n = norm(s); return Prep(s, n, bigrams(n)) }

    private fun sim(a: Prep, b: Prep): Double {
        if (a.norm.isEmpty() || b.norm.isEmpty()) return 0.0
        if (a.norm == b.norm) return 1.0
        if (a.norm.length < 2 || b.norm.length < 2) return 0.0
        var inter = 0
        for ((g, c) in a.bg) inter += minOf(c, b.bg[g] ?: 0)
        return 2.0 * inter / ((a.norm.length - 1) + (b.norm.length - 1))
    }

    private fun htmlLines(html: String): List<String> {
        val t = html.replace(Regex("(?is)<script.*?</script>"), " ").replace(Regex("(?is)<style.*?</style>"), " ")
            .replace(Regex("(?i)<br\\s*/?>"), "\n").replace(Regex("(?i)</(p|div|li|h\\d|tr)>"), "\n").replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&").replace("&#39;", "'").replace("&apos;", "'").replace("&quot;", "\"").replace("&nbsp;", " ")
        return t.split('\n').map { it.replace(Regex("[ \\t]+"), " ").trim() }.filter { it.length in 4..120 }
    }

    private fun get(url: String, ua: String = UA): String? = try {
        client.newCall(Request.Builder().url(url).header("User-Agent", ua).header("Accept-Language", "id,en;q=0.8").build()).execute().use { r ->
            if (r.isSuccessful) r.body?.string() else null
        }
    } catch (_: Exception) { null }

    private fun searchUrls(query: String): List<String> {
        val q = URLEncoder.encode(query, "UTF-8")
        val urls = LinkedHashSet<String>()
        fun add(u: String) {
            val host = try { java.net.URI(u).host ?: return } catch (_: Exception) { return }
            if (BAD.none { host.endsWith(it) }) urls += u
        }
        get("https://html.duckduckgo.com/html/?q=$q")?.let { html ->
            Regex("uddg=([^&\"']+)").findAll(html).forEach { try { add(java.net.URLDecoder.decode(it.groupValues[1], "UTF-8")) } catch (_: Exception) {} }
        }
        if (urls.size < 3) get("https://www.bing.com/search?q=$q&setlang=id")?.let { html ->
            Regex("<h2[^>]*><a[^>]+href=\"(https?://[^\"]+)\"").findAll(html).forEach { add(it.groupValues[1].replace("&amp;", "&")) }
        }
        return urls.take(5)
    }

    suspend fun fix(whisper: List<String>, title: String, artist: String): Result? = withContext(Dispatchers.IO) {
        if (whisper.size < 3 || title.isBlank()) return@withContext null
        val queries = listOf("$artist $title lirik", "$title $artist lyrics")
        val sources = ArrayList<List<String>>()   // tiap sumber = daftar baris
        val seen = HashSet<String>()
        suspend fun load(urls: List<String>) = coroutineScope {
            urls.filter { seen.add(it) }.map { u -> async { get(u)?.let { htmlLines(it) } } }.awaitAll().filterNotNull().filter { it.size >= 8 }.forEach { sources += it }
        }
        coroutineScope {
            val ovh = async {
                get("https://api.lyrics.ovh/v1/${URLEncoder.encode(artist, "UTF-8").replace("+", "%20")}/${URLEncoder.encode(title, "UTF-8").replace("+", "%20")}")?.let {
                    try { JSONObject(it).optString("lyrics").split('\n').map { l -> l.trim() }.filter { l -> l.length in 3..120 } } catch (_: Exception) { null }
                }
            }
            load(searchUrls(queries[0]))
            ovh.await()?.takeIf { it.size >= 8 }?.let { sources += it }
        }
        val w = whisper.map { prep(it) }
        fun bestCover(): Double = sources.maxOfOrNull { coverage(w, it.map(::prep)) } ?: 0.0
        if (sources.isEmpty() || bestCover() < 0.7) load(searchUrls(queries[1]))
        if (sources.isEmpty()) return@withContext null

        val scored = sources.map { src -> val p = src.map(::prep); Triple(src, p, coverage(w, p)) }
            .filter { it.third >= 0.35 }.sortedByDescending { it.third }
        if (scored.isEmpty()) return@withContext null
        val out = whisper.toMutableList()
        val done = BooleanArray(whisper.size)
        for ((_, p, _) in scored.take(3)) {
            val al = align(w, p)
            al.forEachIndexed { i, t -> if (t != null && !done[i]) { out[i] = t; done[i] = true } }
            if (done.all { it }) break
        }
        val n = done.count { it }
        if (n == 0) null else Result(out, n, scored.size)
    }

    private fun coverage(w: List<Prep>, web: List<Prep>): Double {
        if (w.isEmpty() || web.isEmpty()) return 0.0
        var ok = 0
        for (x in w) { var best = 0.0; for (l in web) best = maxOf(best, sim(x, l)); if (best >= 0.55) ok++ }
        return ok.toDouble() / w.size
    }

    /** Padankan tiap baris hasil dengar dengan 1-3 baris berurutan dari lirik web; null kalau tidak cukup mirip. */
    private fun align(w: List<Prep>, web: List<Prep>): List<String?> {
        val out = ArrayList<String?>()
        var ptr = 0
        for (x in w) {
            var best = 0.0
            var bestText: String? = null
            var bestEnd = ptr
            for (j in maxOf(0, ptr - 3) until minOf(web.size, ptr + 12)) {
                for (len in 1..3) {
                    if (j + len > web.size) break
                    val cand = if (len == 1) web[j] else prep(web.subList(j, j + len).joinToString(" ") { it.text })
                    val sc = sim(x, cand) - (len - 1) * 0.04 - Math.abs(j - ptr) * 0.005
                    if (sc > best) { best = sc; bestText = cand.text; bestEnd = j + len }
                }
            }
            if (bestText != null && best >= 0.45) { out += bestText; ptr = bestEnd } else out += null
        }
        return out
    }
}
