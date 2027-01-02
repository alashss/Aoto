package com.jimz.jimztune.desktop

import java.io.File
import java.io.StringReader
import java.net.URLEncoder
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource

// ===================================================================== MODEL

/** Satu kata/suku kata dengan waktu nyanyinya (ms dari awal lagu) dan posisinya di teks baris. */
data class LyWord(val startMs: Long, val endMs: Long, val charStart: Int, val charEnd: Int)

/** Satu baris lirik. [timeMs] = -1 untuk teks polos. [words] kosong = hanya waktu per baris. */
data class LyLine(val timeMs: Long, val endMs: Long, val text: String, val words: List<LyWord>)

class LyDoc(val lines: List<LyLine>, val synced: Boolean, val source: String) {
    val wordSynced: Boolean get() = synced && lines.any { it.words.isNotEmpty() }
}

private class LyQuery(val title: String, val artist: String, val durationSec: Int)

private enum class LyTrust { BY_METADATA, BLIND }

private class LyCand(val doc: LyDoc, val title: String, val artist: String, val durationSec: Int, val trust: LyTrust)

// ===================================================================== PEMBERSIH JUDUL

private val lyNoiseWords =
    "official|video|audio|lyric|lyrics|lirik|mv|m/v|hd|hq|4k|visuali[sz]er|remaster(?:ed)?|music video|clip officiel|full|performance video"
private val lyNoiseInBrackets = Regex(
    "\\s*[\\(\\[\\{][^\\)\\]\\}]*\\b($lyNoiseWords)\\b[^\\)\\]\\}]*[\\)\\]\\}]",
    RegexOption.IGNORE_CASE
)
private val lyTrailingNoise = Regex("\\s*[-–|]\\s*(official|lyrics?|lirik|audio|video).*$", RegexOption.IGNORE_CASE)
private val lyTrailingChannel = Regex("\\s*\\|\\s*[^|]+$")

private fun lyCleanTitle(raw: String): String =
    raw.replace(lyNoiseInBrackets, "").replace(lyTrailingNoise, "").replace(lyTrailingChannel, "")
        .replace(Regex("\\s{2,}"), " ").trim()

private fun lyCleanArtist(raw: String): String =
    raw.substringBefore(" • ")
        .replace(Regex("\\s*-\\s*Topic$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("VEVO$", RegexOption.IGNORE_CASE), "")
        .trim()

// ===================================================================== PENCOCOKAN

private object LyMatch {
    private val diacritics = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val brackets = Regex("[\\(\\[\\{][^\\)\\]\\}]*[\\)\\]\\}]")
    private val featTail = Regex("\\b(feat|ft|featuring)\\b\\.?.*$")
    private val nonWord = Regex("[^\\p{L}\\p{N}]+")
    private val artistSplit = Regex("\\s*(,|&|;|/|\\bfeat\\b\\.?|\\bft\\b\\.?|\\bx\\b|\\band\\b|\\bdan\\b|•)\\s*", RegexOption.IGNORE_CASE)
    private val trailingEllipsis = Regex("(\\.{2,}|…|\\.\\s\\.\\s\\.)\\s*$")
    private val versionWords = listOf(
        "live", "remix", "acoustic", "akustik", "instrumental", "karaoke", "cover", "demo", "interlude",
        "slowed", "reverb", "nightcore", "sped", "8d", "extended", "radio", "unplugged", "reprise", "intro", "outro"
    )
    private const val ELLIPSIS_TAG = "..."

    fun normalize(s: String): String {
        var t = Normalizer.normalize(s, Normalizer.Form.NFD).replace(diacritics, "").lowercase()
        t = t.replace(brackets, " ")
        t = t.replace(featTail, " ")
        return t.replace(nonWord, " ").trim()
    }

    fun hasEllipsis(title: String): Boolean {
        val t = title.replace(brackets, " ").trim()
        if (trailingEllipsis.containsMatchIn(t)) return true
        return t.endsWith(".") && normalize(t).length <= 6
    }

    fun versionTags(title: String): Set<String> {
        val t = Normalizer.normalize(title, Normalizer.Form.NFD).replace(diacritics, "").lowercase().replace(nonWord, " ")
        val words = t.split(' ').toSet()
        val tags = versionWords.filter { it in words }.toMutableSet()
        if (hasEllipsis(title)) tags.add(ELLIPSIS_TAG)
        return tags
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return prev[b.length]
    }

    fun similarity(a: String, b: String): Double {
        val x = normalize(a)
        val y = normalize(b)
        if (x.isEmpty() || y.isEmpty()) return 0.0
        if (x == y) return 1.0
        val lev = 1.0 - levenshtein(x, y).toDouble() / max(x.length, y.length)
        val tx = x.split(' ').toSet()
        val ty = y.split(' ').toSet()
        val jac = tx.intersect(ty).size.toDouble() / tx.union(ty).size
        return max(lev, jac)
    }

    fun artistSimilarity(a: String, b: String): Double {
        if (a.isBlank() || b.isBlank()) return -1.0
        val xs = a.split(artistSplit).filter { it.isNotBlank() }.ifEmpty { listOf(a) }
        val ys = b.split(artistSplit).filter { it.isNotBlank() }.ifEmpty { listOf(b) }
        var best = 0.0
        for (x in xs) for (y in ys) {
            val nx = normalize(x)
            val ny = normalize(y)
            val sim = when {
                nx.isEmpty() || ny.isEmpty() -> 0.0
                nx == ny -> 1.0
                nx.length >= 4 && (ny.contains(nx) || nx.contains(ny)) -> 0.9
                else -> similarity(x, y)
            }
            best = max(best, sim)
        }
        return best
    }

    fun titleVariants(title: String): List<String> {
        val out = LinkedHashSet<String>()
        out.add(title)
        val parts = title.split(" - ", " – ", " — ").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size >= 2) {
            out.add(parts[0])
            out.add(parts[1])
            out.add(parts.drop(1).joinToString(" - "))
        }
        return out.filter { it.isNotBlank() }
    }

    private fun looksLikeChannel(name: String): Boolean =
        Regex("(?i)(records|music|entertainment|official|label|channel|tv|media|studio|vevo|t-series|production)").containsMatchIn(name)

    /** Memisahkan "Artis - Judul" dari judul video: pasangan (judul, artis). */
    fun splitTitleArtist(title: String, artist: String): Pair<String, String> {
        val parts = title.split(" - ", " – ", " — ", limit = 2).map { it.trim() }
        if (parts.size < 2 || parts[0].isEmpty() || parts[1].isEmpty()) return Pair(title, artist)
        val left = parts[0]
        val right = parts[1]
        return when {
            artist.isBlank() -> Pair(right, left)
            artistSimilarity(left, artist) >= 0.6 -> Pair(right, artist)
            artistSimilarity(right, artist) >= 0.6 -> Pair(left, artist)
            looksLikeChannel(artist) -> Pair(right, left)
            else -> Pair(title, artist)
        }
    }

    fun searchTitle(title: String): String =
        title.replace(Regex("(?i)\\s*[\\(\\[]\\s*(feat|ft|featuring)\\b[^\\)\\]]*[\\)\\]]"), "").trim()

    private fun ellipsisConflict(variants: List<String>, candidateTitle: String): Boolean {
        val similar = variants.filter { similarity(it, candidateTitle) >= 0.75 }
        if (similar.isEmpty()) return false
        val cand = hasEllipsis(candidateTitle)
        return similar.none { hasEllipsis(it) == cand }
    }

    /** Skor kecocokan, atau null kalau hasil jelas bukan lagu yang diputar. */
    fun score(q: LyQuery, title: String, artist: String, candDur: Int, trust: LyTrust): Double? {
        if (trust == LyTrust.BLIND) return if (normalize(q.title).length <= 6) null else 38.0
        val variants = titleVariants(q.title)
        if (variants.isEmpty()) return null
        if (title.isNotBlank() && ellipsisConflict(variants, title)) return null
        val tSim = variants.maxOf { similarity(it, title) }
        if (tSim < 0.82) return null
        val candTags = versionTags(title)
        if (variants.filter { similarity(it, title) >= 0.75 }.none { versionTags(it) == candTags }) return null
        val aSim = artistSimilarity(q.artist, artist)
        val dd = if (q.durationSec > 0 && candDur > 0) abs(q.durationSec - candDur) else -1
        if (dd > 15) return null
        if (normalize(q.title).length <= 6 && dd > 5) return null
        if (dd > 6 && !(tSim >= 0.9 && aSim >= 0.6)) return null
        if (aSim >= 0.0 && aSim <= 0.45 && tSim < 0.97) return null
        if (dd < 0 && aSim < 0.6 && tSim < 0.95) return null
        if (normalize(q.title).length <= 6 && aSim >= 0.0 && aSim <= 0.5) return null
        return tSim * 60 +
            (if (aSim >= 0) aSim * 25 else 10.0) +
            (if (dd >= 0) max(15 - dd, 0).toDouble() else 8.0)
    }

    /** Baris terakhir tidak boleh melewati panjang lagu; lirik yang terlalu pendek untuk lagunya ditolak. */
    fun plausible(doc: LyDoc, durationSec: Int): Boolean {
        if (!doc.synced || durationSec <= 0) return true
        val timed = doc.lines.filter { it.timeMs >= 0 }
        if (timed.isEmpty()) return true
        val last = timed.maxOf { it.timeMs }
        if (last > (durationSec + 5) * 1000L) return false
        if (timed.size >= 8 && last < durationSec * 1000L * 0.35) return false
        return true
    }
}

// ===================================================================== PARSER

private val lyLrcTag = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]")
private val lyEnhTag = Regex("<(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>")

private fun lyFrac(f: String): Long = when (f.length) {
    0 -> 0L
    1 -> f.toLong() * 100L
    2 -> f.toLong() * 10L
    else -> f.take(3).toLong()
}

private fun lyTagMs(m: MatchResult): Long =
    m.groupValues[1].toLong() * 60_000L + m.groupValues[2].toLong() * 1000L + lyFrac(m.groupValues[3])

/** Merakit satu baris dari potongan teks berwaktu; posisi karakter dihitung terhadap teks yang sudah di-trim. */
private fun lyBuildLine(starts: List<Long>, ends: List<Long>, pieces: List<String>): LyLine? {
    val sb = StringBuilder()
    val spans = ArrayList<LongArray>()
    for (i in pieces.indices) {
        val piece = pieces[i]
        val lead = piece.length - piece.trimStart().length
        val trimmed = piece.trim()
        val offset = sb.length
        sb.append(piece)
        if (trimmed.isNotEmpty()) {
            spans.add(longArrayOf(starts[i], ends[i], (offset + lead).toLong(), (offset + lead + trimmed.length).toLong()))
        }
    }
    val full = sb.toString()
    val shift = full.length - full.trimStart().length
    val text = full.trim()
    if (text.isEmpty() || spans.isEmpty()) return null
    val words = spans.map { LyWord(it[0], it[1], (it[2] - shift).toInt(), (it[3] - shift).toInt()) }
    return LyLine(words[0].startMs, 0L, text, words)
}

/** LRC biasa dan LRC enhanced (`<mm:ss.xx>` per kata). */
private fun lyParseLrc(raw: String): List<LyLine> {
    val out = ArrayList<LyLine>()
    for (line in raw.lineSequence()) {
        val tags = lyLrcTag.findAll(line).toList()
        if (tags.isEmpty()) continue
        val body = line.substring(tags.last().range.last + 1)
        val enh = lyEnhTag.findAll(body).toList()
        if (enh.isNotEmpty() && tags.size == 1) {
            val starts = ArrayList<Long>()
            val ends = ArrayList<Long>()
            val pieces = ArrayList<String>()
            for (i in enh.indices) {
                val st = lyTagMs(enh[i])
                val pieceEnd = if (i + 1 < enh.size) enh[i + 1].range.first else body.length
                val piece = body.substring(enh[i].range.last + 1, pieceEnd)
                if (piece.isBlank() && i == enh.size - 1 && ends.isNotEmpty()) {
                    ends[ends.size - 1] = st
                } else {
                    starts.add(st)
                    ends.add(if (i + 1 < enh.size) lyTagMs(enh[i + 1]) else 0L)
                    pieces.add(piece)
                }
            }
            val built = lyBuildLine(starts, ends, pieces)
            if (built != null) {
                out.add(built)
                continue
            }
        }
        val text = body.replace(lyEnhTag, "").trim()
        for (m in tags) out.add(LyLine(lyTagMs(m), 0L, text, emptyList()))
    }
    return out
}

private fun lyParsePlain(raw: String): List<LyLine> =
    raw.replace("\r", "").lines().map { LyLine(-1L, 0L, it.trim(), emptyList()) }

/** YRC (NetEase): [mulaiBaris,durBaris](mulai,dur,0)kata... waktu absolut ms. */
private fun lyParseYrc(raw: String): List<LyLine> {
    val lineTag = Regex("^\\[(\\d+),(\\d+)\\](.*)$")
    val wordTag = Regex("\\((\\d+),(\\d+),-?\\d+\\)")
    val out = ArrayList<LyLine>()
    for (rawLine in raw.lineSequence()) {
        val m = lineTag.find(rawLine.trim()) ?: continue
        val body = m.groupValues[3]
        val tags = wordTag.findAll(body).toList()
        if (tags.isEmpty()) continue
        val starts = ArrayList<Long>()
        val ends = ArrayList<Long>()
        val pieces = ArrayList<String>()
        for (i in tags.indices) {
            val st = tags[i].groupValues[1].toLong()
            val dur = tags[i].groupValues[2].toLong()
            val textEnd = if (i + 1 < tags.size) tags[i + 1].range.first else body.length
            starts.add(st)
            ends.add(st + dur)
            pieces.add(body.substring(tags[i].range.last + 1, textEnd))
        }
        val built = lyBuildLine(starts, ends, pieces)
        if (built != null) out.add(built)
    }
    return out
}

private fun lyTtmlTime(raw: String?): Long? {
    val t = raw?.trim()?.removeSuffix("s")
    if (t == null || t.isEmpty()) return null
    return try {
        var sec = 0.0
        for (part in t.split(":")) sec = sec * 60 + part.toDouble()
        (sec * 1000).roundToLong()
    } catch (_: NumberFormatException) {
        null
    }
}

private fun lyTtmlCollect(node: Node, sb: StringBuilder, words: MutableList<LyWord>) {
    val spaces = Regex("\\s+")
    val kids = node.childNodes
    for (i in 0 until kids.length) {
        val n = kids.item(i)
        if (n.nodeType == Node.TEXT_NODE) {
            val t = n.textContent.replace(spaces, " ")
            if (t.isBlank()) {
                if (sb.isNotEmpty() && sb[sb.length - 1] != ' ') sb.append(' ')
            } else {
                sb.append(if (sb.isEmpty()) t.trimStart() else t)
            }
        } else if (n.nodeType == Node.ELEMENT_NODE) {
            val el = n as Element
            val role = el.getAttribute("ttm:role")
            if (role == "x-translation" || role == "x-roman") continue
            val begin = lyTtmlTime(el.getAttribute("begin"))
            val end = lyTtmlTime(el.getAttribute("end"))
            val isLeaf = el.tagName == "span" && el.getElementsByTagName("span").length == 0
            if (isLeaf && begin != null && end != null) {
                val rawText = el.textContent.replace(spaces, " ")
                val lead = rawText.length - rawText.trimStart().length
                val trimmed = rawText.trim()
                if (trimmed.isNotEmpty()) {
                    val base = sb.length
                    sb.append(rawText)
                    words.add(LyWord(begin, max(end, begin + 1), base + lead, base + lead + trimmed.length))
                }
            } else {
                lyTtmlCollect(el, sb, words)
            }
        }
    }
}

private fun lyParseTtml(xml: String): List<LyLine> {
    if (xml.isBlank()) return emptyList()
    val doc = try {
        val f = DocumentBuilderFactory.newInstance()
        try { f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) } catch (_: Exception) { }
        f.newDocumentBuilder().parse(InputSource(StringReader(xml)))
    } catch (_: Exception) {
        return emptyList()
    }
    val paragraphs = doc.getElementsByTagName("p")
    val out = ArrayList<LyLine>()
    for (i in 0 until paragraphs.length) {
        val p = paragraphs.item(i) as? Element ?: continue
        val sb = StringBuilder()
        val words = ArrayList<LyWord>()
        lyTtmlCollect(p, sb, words)
        val full = sb.toString()
        val shift = full.length - full.trimStart().length
        val text = full.trim()
        if (text.isEmpty()) continue
        val fixed = words.map { LyWord(it.startMs, it.endMs, it.charStart - shift, it.charEnd - shift) }
            .filter { it.charStart >= 0 && it.charEnd <= text.length && it.charEnd > it.charStart }
        val start = lyTtmlTime(p.getAttribute("begin")) ?: fixed.firstOrNull()?.startMs ?: continue
        out.add(LyLine(start, 0L, text, fixed))
    }
    return out
}

/** Urutkan, buang baris kosong, lengkapi waktu akhir baris dan kata. */
private fun lyFinalize(raw: List<LyLine>, synced: Boolean, source: String): LyDoc? {
    if (raw.none { it.text.isNotBlank() }) return null
    if (!synced) return LyDoc(raw, false, source)
    val src = raw.filter { it.text.isNotBlank() && it.timeMs >= 0 }.sortedBy { it.timeMs }
    if (src.size < 2) return null
    val out = ArrayList<LyLine>()
    for (i in src.indices) {
        val ln = src[i]
        val nextStart = if (i + 1 < src.size) src[i + 1].timeMs else ln.timeMs + 5000L
        val ws = ln.words
        val fixed = ArrayList<LyWord>()
        for (k in ws.indices) {
            val w = ws[k]
            var e = w.endMs
            if (e <= w.startMs) e = if (k + 1 < ws.size) ws[k + 1].startMs else min(nextStart, w.startMs + 1500L)
            if (e <= w.startMs) e = w.startMs + 200L
            fixed.add(LyWord(w.startMs, e, w.charStart, w.charEnd))
        }
        val end = if (fixed.isEmpty()) max(nextStart, ln.timeMs + 1L) else max(fixed[fixed.size - 1].endMs, ln.timeMs + 1L)
        out.add(LyLine(ln.timeMs, end, ln.text, fixed))
    }
    return LyDoc(out, true, source)
}

// ===================================================================== HTTP

private val lyHttp: OkHttpClient by lazy { Net.http.newBuilder().callTimeout(8, TimeUnit.SECONDS).build() }

private fun lyEnc(s: String): String = URLEncoder.encode(s, "UTF-8")

private fun lyGet(url: String, headers: Map<String, String> = emptyMap()): String? = try {
    val b = okhttp3.Request.Builder().url(url).header("User-Agent", "Aoto/1.1 (personal use)")
    for ((k, v) in headers) b.header(k, v)
    lyHttp.newCall(b.build()).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
} catch (_: Exception) {
    null
}

private fun lyObjs(a: JSONArray?): List<JSONObject> {
    if (a == null) return emptyList()
    val out = ArrayList<JSONObject>()
    for (i in 0 until a.length()) {
        val o = a.optJSONObject(i)
        if (o != null) out.add(o)
    }
    return out
}

private fun lyDocOf(lines: List<LyLine>, synced: Boolean, source: String): LyDoc? = lyFinalize(lines, synced, source)

// ===================================================================== PENYEDIA

private fun lyBetterLyrics(q: LyQuery): List<LyCand> {
    val title = LyMatch.searchTitle(q.title)
    var url = "https://lyrics-api.boidu.dev/getLyrics?s=${lyEnc(title)}&a=${lyEnc(q.artist)}"
    if (q.durationSec > 0) url += "&d=${q.durationSec}"
    val body = lyGet(url) ?: return emptyList()
    val ttml = try {
        val j = JSONObject(body)
        j.optString("ttml").ifEmpty { j.optString("lyrics") }
    } catch (_: Exception) {
        ""
    }
    val doc = lyDocOf(lyParseTtml(ttml), true, "BetterLyrics") ?: return emptyList()
    return listOf(LyCand(doc, q.title, q.artist, 0, LyTrust.BLIND))
}

private fun lyParsePlusRoot(root: JSONObject): LyDoc? {
    val arr = root.optJSONArray("lyrics") ?: return null
    val out = ArrayList<LyLine>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val start = o.optLong("time", -1L)
        val syl = o.optJSONArray("syllabus")
        if (syl != null && syl.length() > 0) {
            val starts = ArrayList<Long>()
            val ends = ArrayList<Long>()
            val pieces = ArrayList<String>()
            for (k in 0 until syl.length()) {
                val s = syl.optJSONObject(k) ?: continue
                val t = s.optLong("time", start)
                starts.add(t)
                ends.add(t + s.optLong("duration", 0L))
                pieces.add(s.optString("text"))
            }
            val built = lyBuildLine(starts, ends, pieces)
            if (built != null) {
                out.add(built)
                continue
            }
        }
        val text = o.optString("text").trim()
        if (text.isNotEmpty() && start >= 0) out.add(LyLine(start, 0L, text, emptyList()))
    }
    return lyDocOf(out, true, "LyricsPlus")
}

private fun lyLyricsPlus(q: LyQuery): List<LyCand> {
    val title = LyMatch.searchTitle(q.title)
    var path = "/v2/lyrics/get?title=${lyEnc(title)}&artist=${lyEnc(q.artist)}"
    if (q.durationSec > 0) path += "&duration=${q.durationSec}"
    val hosts = listOf("https://lyricsplus.prjktla.workers.dev", "https://lyricsplus.binimum.org")
    for (host in hosts) {
        val body = lyGet(host + path) ?: continue
        val doc = try {
            lyParsePlusRoot(JSONObject(body))
        } catch (_: Exception) {
            null
        }
        if (doc != null) return listOf(LyCand(doc, q.title, q.artist, 0, LyTrust.BLIND))
    }
    return emptyList()
}

private fun lyLrcLibCand(o: JSONObject): LyCand? {
    if (o.optBoolean("instrumental", false)) return null
    val synced = o.optString("syncedLyrics")
    var doc: LyDoc? = null
    if (synced.isNotEmpty()) doc = lyDocOf(lyParseLrc(synced), true, "LrcLib")
    if (doc == null) {
        val plain = o.optString("plainLyrics")
        if (plain.isNotEmpty()) doc = lyDocOf(lyParsePlain(plain), false, "LrcLib")
    }
    if (doc == null) return null
    val title = o.optString("trackName").ifEmpty { o.optString("name") }
    return LyCand(doc, title, o.optString("artistName"), o.optDouble("duration", 0.0).toInt(), LyTrust.BY_METADATA)
}

private fun lyLrcLib(q: LyQuery): List<LyCand> {
    val out = ArrayList<LyCand>()
    val title = LyMatch.searchTitle(q.title)
    if (q.artist.isNotEmpty()) {
        var url = "https://lrclib.net/api/get?track_name=${lyEnc(title)}&artist_name=${lyEnc(q.artist)}"
        if (q.durationSec > 0) url += "&duration=${q.durationSec}"
        val body = lyGet(url)
        if (body != null) {
            try {
                val c = lyLrcLibCand(JSONObject(body))
                if (c != null) out.add(c)
            } catch (_: Exception) { }
        }
    }
    val searches = ArrayList<String>()
    if (q.artist.isNotEmpty()) searches.add("https://lrclib.net/api/search?track_name=${lyEnc(title)}&artist_name=${lyEnc(q.artist)}")
    searches.add("https://lrclib.net/api/search?q=${lyEnc((title + " " + q.artist).trim())}")
    for (url in searches) {
        if (out.size >= 6) break
        val body = lyGet(url) ?: continue
        try {
            for (o in lyObjs(JSONArray(body))) {
                val c = lyLrcLibCand(o)
                if (c != null) out.add(c)
            }
        } catch (_: Exception) { }
    }
    return out.take(20)
}

private fun lyNetEaseLyrics(id: Long, h: Map<String, String>): LyDoc? {
    val v1 = lyGet("https://music.163.com/api/song/lyric/v1?id=$id&cp=false&tv=0&lv=0&rv=0&kv=0&yv=0&ytv=0&yrv=0", h)
    if (v1 != null) {
        try {
            val j = JSONObject(v1)
            val yrc = j.optJSONObject("yrc")?.optString("lyric").orEmpty()
            if (yrc.isNotEmpty()) {
                val d = lyDocOf(lyParseYrc(yrc), true, "NetEase")
                if (d != null) return d
            }
            val lrc = j.optJSONObject("lrc")?.optString("lyric").orEmpty()
            if (lrc.isNotEmpty()) {
                val d = lyDocOf(lyParseLrc(lrc), true, "NetEase")
                if (d != null) return d
            }
        } catch (_: Exception) { }
    }
    return null
}

private fun lyNetEase(q: LyQuery): List<LyCand> {
    val h = mapOf("Referer" to "https://music.163.com/", "Cookie" to "os=pc; appver=2.9.7")
    val keyword = lyEnc((LyMatch.searchTitle(q.title) + " " + q.artist).trim())
    val body = lyGet("https://music.163.com/api/search/get/web?csrf_token=&s=$keyword&type=1&offset=0&limit=8", h) ?: return emptyList()
    val songs = try {
        lyObjs(JSONObject(body).optJSONObject("result")?.optJSONArray("songs"))
    } catch (_: Exception) {
        emptyList<JSONObject>()
    }
    class Pick(val o: JSONObject, val score: Double, val artist: String, val dur: Int)
    val picks = ArrayList<Pick>()
    for (s in songs) {
        val artist = lyObjs(s.optJSONArray("artists")).joinToString(", ") { it.optString("name") }
        val dur = (s.optLong("duration") / 1000L).toInt()
        val sc = LyMatch.score(q, s.optString("name"), artist, dur, LyTrust.BY_METADATA) ?: continue
        picks.add(Pick(s, sc, artist, dur))
    }
    val out = ArrayList<LyCand>()
    for (p in picks.sortedByDescending { it.score }.take(2)) {
        val doc = lyNetEaseLyrics(p.o.optLong("id"), h) ?: continue
        out.add(LyCand(doc, p.o.optString("name"), p.artist, p.dur, LyTrust.BY_METADATA))
    }
    return out
}

private fun lyQq(q: LyQuery): List<LyCand> {
    val h = mapOf("Referer" to "https://y.qq.com/")
    val kw = lyEnc((LyMatch.searchTitle(q.title) + " " + q.artist).trim())
    val body = lyGet("https://c.y.qq.com/soso/fcgi-bin/client_search_cp?w=$kw&format=json&p=1&n=6&cr=1&new_json=1&platform=yqq.json", h)
        ?: return emptyList()
    val list = try {
        lyObjs(JSONObject(body).optJSONObject("data")?.optJSONObject("song")?.optJSONArray("list"))
    } catch (_: Exception) {
        emptyList<JSONObject>()
    }
    var bestObj: JSONObject? = null
    var bestScore = -1.0
    var bestArtist = ""
    var bestName = ""
    for (s in list) {
        val name = s.optString("name").ifEmpty { s.optString("title") }
        val artist = lyObjs(s.optJSONArray("singer")).joinToString(", ") { it.optString("name") }
        val sc = LyMatch.score(q, name, artist, s.optInt("interval"), LyTrust.BY_METADATA) ?: continue
        if (sc > bestScore) {
            bestScore = sc
            bestObj = s
            bestArtist = artist
            bestName = name
        }
    }
    val pick = bestObj ?: return emptyList()
    val mid = pick.optString("mid").ifEmpty { pick.optString("songmid") }
    if (mid.isEmpty()) return emptyList()
    val lb = lyGet("https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=$mid&format=json&nobase64=1", h) ?: return emptyList()
    val rawLyric = try {
        JSONObject(lb).optString("lyric")
    } catch (_: Exception) {
        ""
    }
    val decoded = Regex("&#(\\d+);").replace(rawLyric) { m ->
        val code = m.groupValues[1].toIntOrNull()
        if (code != null) code.toChar().toString() else m.value
    }
    if (decoded.isBlank()) return emptyList()
    val doc = lyDocOf(lyParseLrc(decoded), true, "QQ Music") ?: return emptyList()
    return listOf(LyCand(doc, bestName, bestArtist, pick.optInt("interval"), LyTrust.BY_METADATA))
}

// ===================================================================== PENGAMBILAN + CACHE

/** Cache memori + disk (~/.aoto/lyrics/<id>.json) dan lomba antar penyedia. */
object LyStore {
    private val mem = ConcurrentHashMap<String, LyDoc>()
    private val misses = ConcurrentHashMap<String, Long>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dir = File(System.getProperty("user.home"), ".aoto/lyrics")

    fun peek(id: String): LyDoc? = mem[id]

    private fun fileFor(id: String): File = File(dir, id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json")

    private fun toJson(d: LyDoc): JSONObject {
        val arr = JSONArray()
        for (l in d.lines) {
            val o = JSONObject()
            o.put("t", l.timeMs)
            o.put("e", l.endMs)
            o.put("x", l.text)
            if (l.words.isNotEmpty()) {
                val ws = JSONArray()
                for (w in l.words) {
                    val a = JSONArray()
                    a.put(w.startMs)
                    a.put(w.endMs)
                    a.put(w.charStart)
                    a.put(w.charEnd)
                    ws.put(a)
                }
                o.put("w", ws)
            }
            arr.put(o)
        }
        val root = JSONObject()
        root.put("source", d.source)
        root.put("synced", d.synced)
        root.put("lines", arr)
        return root
    }

    private fun fromJson(root: JSONObject): LyDoc? {
        val arr = root.optJSONArray("lines") ?: return null
        val lines = ArrayList<LyLine>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val words = ArrayList<LyWord>()
            val ws = o.optJSONArray("w")
            if (ws != null) {
                for (k in 0 until ws.length()) {
                    val a = ws.optJSONArray(k) ?: continue
                    words.add(LyWord(a.optLong(0), a.optLong(1), a.optInt(2), a.optInt(3)))
                }
            }
            lines.add(LyLine(o.optLong("t", -1L), o.optLong("e", 0L), o.optString("x"), words))
        }
        if (lines.isEmpty()) return null
        return LyDoc(lines, root.optBoolean("synced", false), root.optString("source"))
    }

    private fun readDisk(id: String): LyDoc? = try {
        val f = fileFor(id)
        if (f.isFile) fromJson(JSONObject(f.readText())) else null
    } catch (_: Exception) {
        null
    }

    private fun writeDisk(id: String, d: LyDoc) {
        try {
            dir.mkdirs()
            fileFor(id).writeText(toJson(d).toString())
        } catch (_: Exception) { }
    }

    private fun pick(q: LyQuery, cands: List<LyCand>): LyCand? {
        var best: LyCand? = null
        var bestKey = -1.0
        for (c in cands) {
            val s = LyMatch.score(q, c.title, c.artist, c.durationSec, c.trust) ?: continue
            if (!LyMatch.plausible(c.doc, q.durationSec)) continue
            val tier = if (c.doc.wordSynced) 2 else if (c.doc.synced) 1 else 0
            val key = tier * 1000.0 + s
            if (key > bestKey) {
                bestKey = key
                best = c
            }
        }
        return best
    }

    private suspend fun race(q: LyQuery): LyDoc? {
        val providers = listOf<(LyQuery) -> List<LyCand>>(
            { x -> lyBetterLyrics(x) },
            { x -> lyLyricsPlus(x) },
            { x -> lyNetEase(x) },
            { x -> lyLrcLib(x) },
            { x -> lyQq(x) }
        )
        val ch = Channel<List<LyCand>>(Channel.UNLIMITED)
        val jobs = ArrayList<Job>()
        for (p in providers) {
            jobs.add(scope.launch {
                val r = try {
                    p(q)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList<LyCand>()
                }
                ch.trySend(r)
            })
        }
        val all = ArrayList<LyCand>()
        try {
            val deadline = System.currentTimeMillis() + 8000L
            var got = 0
            while (got < providers.size) {
                val left = deadline - System.currentTimeMillis()
                if (left <= 0L) break
                val r = withTimeoutOrNull(left) { ch.receive() } ?: break
                got++
                all.addAll(r)
                val b = pick(q, all)
                if (b != null && b.doc.wordSynced) return b.doc
            }
        } finally {
            for (j in jobs) j.cancel()
        }
        return pick(q, all)?.doc
    }

    /** Ambil lirik sebuah lagu; null kalau tidak ditemukan. Hasil "tidak ada" diingat 2 menit kecuali [force]. */
    suspend fun load(song: Song, force: Boolean = false): LyDoc? {
        if (!force) {
            val m = mem[song.id]
            if (m != null) return m
        }
        return withContext(Dispatchers.IO) {
            if (!force) {
                val d = readDisk(song.id)
                if (d != null) {
                    mem[song.id] = d
                    return@withContext d
                }
                val t = misses[song.id]
                if (t != null && System.currentTimeMillis() - t < 120_000L) return@withContext null
            }
            var title = lyCleanTitle(song.title)
            var artist = lyCleanArtist(song.artist)
            val split = LyMatch.splitTitleArtist(title, artist)
            title = lyCleanTitle(split.first)
            artist = split.second
            if (title.isBlank()) title = song.title
            val doc = race(LyQuery(title, artist, song.duration))
            if (doc != null) {
                mem[song.id] = doc
                misses.remove(song.id)
                writeDisk(song.id, doc)
            } else {
                misses[song.id] = System.currentTimeMillis()
            }
            doc
        }
    }
}
