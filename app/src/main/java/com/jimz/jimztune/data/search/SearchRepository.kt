package com.jimz.jimztune.data.search

import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.model.SearchResult
import com.jimz.jimztune.data.model.SearchType
import com.jimz.jimztune.data.model.isLongVersion
import com.jimz.jimztune.data.model.isOfficialSource
import com.jimz.jimztune.data.model.isYoutubeVideo
import com.jimz.jimztune.data.model.queryWantsLongVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import java.net.URLEncoder

class AllProvidersFailedException(val details: List<String>) :
    Exception("Semua sumber gagal: " + details.joinToString("; "))

/** Asal hasil pencarian lagu: MUSIC = rilis lagu biasa (YouTube Music), YOUTUBE = video/unggahan YouTube, ALL = semua. */
enum class SearchSource { ALL, MUSIC, YOUTUBE }

/**
 * Menjalankan pencarian di banyak sumber SEKALIGUS lalu menggabungkan hasilnya (tanpa duplikat),
 * diurutkan dari yang paling cocok dengan kata kunci. Sumber lambat tidak menahan hasil: setelah sumber
 * pertama menjawab, sumber lain hanya ditunggu sebentar. Sumber yang gagal berulang kali diistirahatkan.
 */
class SearchRepository(
    private val innerTube: InnerTubeProvider = InnerTubeProvider(),
    // Urutan = prioritas saat skor kecocokan sama. Rilisan resmi (YouTube Music) selalu di depan.
    private val providers: List<SearchProvider> = listOf(
        innerTube,
        InnerTubeProvider(videosOnly = true),
        YouTubeWebProvider(),
        NewPipeSearchProvider(),
        PipedProvider(),
        PipedProvider(videos = true),
        InvidiousProvider()
    )
) {
    private class Health(var failures: Int = 0, var restUntil: Long = 0L)

    private class Outcome(
        val index: Int,
        val provider: SearchProvider,
        val items: List<SearchItem>?,
        val error: Throwable?
    )

    private val health = providers.associate { it.name to Health() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * [quick] = hanya sumber utama (dipakai rak Beranda supaya tidak menembak semua sumber sekaligus).
     */
    private class Memo(val at: Long, val result: SearchResult)
    private val memo = java.util.concurrent.ConcurrentHashMap<String, Memo>()

    /** Pencarian lagu menurut jenis: "Lagu" (YouTube Music; kalau kosong/gagal jatuh ke semua sumber) atau "YouTube". */
    suspend fun searchSongs(query: String, source: SearchSource): SearchResult =
        if (source == SearchSource.MUSIC) {
            try { search(query, SearchType.SONG, source = SearchSource.MUSIC).takeIf { it.items.isNotEmpty() } ?: search(query, SearchType.SONG) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { search(query, SearchType.SONG) }
        } else search(query, SearchType.SONG, source = source)

    suspend fun search(query: String, type: SearchType, quick: Boolean = false, fastest: Boolean = false, source: SearchSource = SearchSource.ALL): SearchResult {
        // Pencarian yang sama dalam 5 menit langsung dijawab dari ingatan.
        val key = "${type.name}|${quick}|${fastest}|${source.name}|${query.trim().lowercase()}"
        memo[key]?.takeIf { System.currentTimeMillis() - it.at < 5 * 60_000L }?.let { return it.result }
        val r = searchNet(query, type, quick, fastest, source)
        if (r.items.isNotEmpty()) {
            if (memo.size > 60) memo.clear()
            memo[key] = Memo(System.currentTimeMillis(), r)
        }
        return r
    }

    private suspend fun searchNet(query: String, type: SearchType, quick: Boolean, fastest: Boolean, source: SearchSource): SearchResult {
        val now = System.currentTimeMillis()
        // [fastest] = hanya YouTube Music dan langsung kembali begitu ada hasil (tanpa menunggu sumber lain).
        // Dipakai impor playlist: ratusan lagu dicari berturut-turut, jadi menunggu 2 detik per lagu sangat terasa.
        val quick = quick || fastest
        val pool = providers.withIndex().filter {
            when {
                fastest -> it.value.name == FASTEST_SOURCE
                source == SearchSource.MUSIC -> it.value.name == FASTEST_SOURCE
                source == SearchSource.YOUTUBE -> it.value.name != FASTEST_SOURCE
                else -> !quick || it.value.name in QUICK_SOURCES
            }
        }
        // Rak Beranda (quick) mengabaikan masa istirahat: kegagalan sesaat saat aplikasi baru dibuka (jaringan belum siap)
        // tidak boleh membuat sumber utama "dihukum" dan Beranda kosong beberapa menit.
        val active = if (quick) pool else pool
            .filter { health.getValue(it.value.name).restUntil <= now }
            .ifEmpty { pool }

        val channel = Channel<Outcome>(active.size)
        val jobs = active.map { (index, p) ->
            scope.launch {
                val outcome = try {
                    Outcome(index, p, p.search(query, type), null)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Outcome(index, p, null, e)
                }
                channel.trySend(outcome)
            }
        }

        val results = mutableListOf<Outcome>()
        val errors = mutableListOf<String>()
        var anyOk = false
        try {
            val hardEnd = System.currentTimeMillis() + HARD_LIMIT_MS
            var graceEnd = Long.MAX_VALUE
            var pending = active.size
            while (pending > 0) {
                val remaining = minOf(hardEnd, graceEnd) - System.currentTimeMillis()
                if (remaining <= 0) break
                val o = withTimeoutOrNull(remaining) { channel.receive() } ?: break
                pending--
                val h = health.getValue(o.provider.name)
                when {
                    o.items != null -> {
                        anyOk = true
                        h.failures = 0
                        h.restUntil = 0L
                        if (o.items.isNotEmpty()) {
                            results += o
                            if (graceEnd == Long.MAX_VALUE) graceEnd = System.currentTimeMillis() + if (fastest) 0L else GRACE_MS
                        }
                    }
                    o.error is UnsupportedTypeException -> Unit
                    quick -> errors += "${o.provider.name}: ${o.error?.message}"
                    else -> {
                        h.failures++
                        if (h.failures >= 2) h.restUntil = System.currentTimeMillis() + minOf(h.failures, 5) * 60_000L
                        errors += "${o.provider.name}: ${o.error?.message}"
                    }
                }
            }
        } finally {
            jobs.forEach { it.cancel() }
        }

        if (results.isEmpty()) {
            if (anyOk) return SearchResult(emptyList(), providers.first().name)
            throw AllProvidersFailedException(errors)
        }
        val merged = merge(query, type, results.sortedBy { it.index })
        val names = results.sortedBy { it.index }.map { it.provider.name }
        val label = if (names.size <= 2) names.joinToString(" + ") else "${names.first()} +${names.size - 1} sumber"
        return SearchResult(merged, label)
    }

    private fun merge(query: String, type: SearchType, results: List<Outcome>): List<SearchItem> {
        val tokens = tokenize(query)
        val wantsLong = queryWantsLongVersion(query)
        val queryVariants = variantsOf(query)
        class Ranked(val item: SearchItem, val score: Int, val order: Int)

        val seenIds = HashSet<String>()
        val seenKeys = HashSet<String>()
        val ranked = ArrayList<Ranked>()
        for (o in results) {
            o.items.orEmpty().forEachIndexed { i, item ->
                if (!seenIds.add(item.id)) return@forEachIndexed
                val key = item.title.trim().lowercase().replace(Regex("\\s+"), " ") + "|" + norm(item.subtitle.substringBefore(" • "))
                if (!seenKeys.add(key)) return@forEachIndexed

                val titleN = norm(item.title)
                val haystack = norm(item.title + " " + item.subtitle)
                val inTitle = if (tokens.isEmpty()) 0 else tokens.count { titleN.contains(it) }
                val hits = if (tokens.isEmpty()) 0 else tokens.count { haystack.contains(it) }
                // Kata kunci yang ada di JUDUL lebih berharga daripada yang cuma cocok dengan nama artis
                // (cari "december" jangan memenangkan lagu-lagu milik artis bernama December).
                var score = when {
                    tokens.isEmpty() -> 2
                    inTitle == tokens.size -> 3
                    hits == tokens.size -> 2
                    hits * 2 >= tokens.size -> 1
                    else -> 0
                }
                val official = Regex("(?i)(- topic|vevo|official|records|recordings|music)\\s*$").containsMatchIn(item.subtitle.substringBefore(" • ")) ||
                    item.subtitle.contains(" • ")
                // Rilis asli penyanyi sangat diutamakan; video YouTube biasa (kanal non-resmi, cover, karaoke) turun di bawahnya.
                val officialBonus = if ((official || item.isOfficialSource) && score >= 2) 4 else 0
                val videoPenalty = if (type == SearchType.SONG && item.isYoutubeVideo && !wantsLong) 3 else 0
                // judul persis sama dengan ketikan ("Nak") menang atas yang mirip ("Nak.."), lalu yang sama setelah tanda baca dibuang
                val qs = query.trim().lowercase()
                if (type == SearchType.SONG && qs.isNotEmpty()) {
                    if (item.title.trim().lowercase() == qs) score += 3 else if (titleN == norm(query)) score += 1
                }
                var order = o.index * 1000 + i
                // Mix / kumpulan lagu jangan mengalahkan lagu biasa, kecuali kata kuncinya memang meminta itu
                // ("mix", "jam", "loop", "full album", ...).
                if (type == SearchType.SONG && item.isLongVersion && !wantsLong) {
                    score = -1
                    order += 100_000
                }
                // kanal lirik / cover / karaoke / nightcore tidak menang atas rilis aslinya kecuali memang dicari
                val spammy = !wantsLong && !tokens.any { it in spamWords } && spamRegex.containsMatchIn(item.title + " " + item.subtitle)
                // Versi lain (remix, slowed, live, ...) yang TIDAK diminta di ketikan turun jauh di bawah rilis aslinya.
                val variantHit = if (type == SearchType.SONG) (variantsOf(item.title) - queryVariants).size else 0
                ranked += Ranked(item, score * 2 + officialBonus - videoPenalty - (if (spammy) 2 else 0) - (if (variantHit > 0) 12 else 0), order)
            }
        }
        if (type == SearchType.SONG) {
            // Artis yang namanya disebut di ketikan: lagu dari artis aslinya naik; kanal "mirip nama" (Iwan Fals Musica,
            // Iwan Fals Official Fanpage, ...) turun, karena itu hanya akun unggahan, bukan penyanyinya.
            val qn = norm(query)
            val exact = ranked.map { artistKey(it.item) }.filter { it.length >= 4 && (qn == it || qn.contains(it)) }.toSet()
            for (idx in ranked.indices) {
                val r = ranked[idx]
                val a = artistKey(r.item)
                if (a.isEmpty()) continue
                val adj = when {
                    a in exact -> if (qn == a) 2 else 6
                    exact.any { c -> a.startsWith(c) && a != c } ||
                        (qn.length >= 4 && a.startsWith(qn) && a != qn && channelWords.any { a.removePrefix(qn).startsWith(it) }) -> -8
                    else -> 0
                }
                if (adj != 0) ranked[idx] = Ranked(r.item, r.score + adj, r.order)
            }
        }
        return ranked.sortedWith(compareByDescending<Ranked> { it.score }.thenBy { it.order }).map { it.item }
    }

    /** Nama artis utama (tanpa "- Topic"/VEVO, tanpa artis tambahan) dalam bentuk huruf-angka kecil. */
    private fun artistKey(item: SearchItem): String {
        val first = item.subtitle.substringBefore(" • ").split(",", " & ", " feat.", " ft.", " x ").first()
        return norm(first.replace(Regex("(?i)\\s*-\\s*topic\\s*$"), "").replace(Regex("(?i)vevo\\s*$"), ""))
    }

    private fun tokenize(q: String): List<String> =
        q.lowercase().split(Regex("[^a-z0-9\\p{L}]+")).filter { it.length >= 2 }

    private fun norm(s: String): String = s.lowercase().filter { it.isLetterOrDigit() }

    private fun secondsOf(text: String?): Int {
        if (text.isNullOrBlank()) return 0
        return text.trim().split(':', '.').mapNotNull { it.toIntOrNull() }.fold(0) { acc, v -> acc * 60 + v }
    }

    suspend fun suggestions(query: String): List<String> {
        try {
            val result = innerTube.suggestions(query)
            if (result.isNotEmpty()) return result.take(8)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        return try {
            val q = URLEncoder.encode(query, "UTF-8")
            val array = JSONArray(Http.get("https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&q=$q"))
            val list = array.getJSONArray(1)
            (0 until list.length()).map { list.getString(it) }.take(8)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        val channelWords = listOf("musica", "music", "official", "channel", "tv", "lirik", "lyrics", "lyric", "cover", "fanpage", "records", "production", "productions", "archive", "mania", "entertainment", "studio", "media", "story", "unofficial", "fans", "fan")
        val spamWords = setOf("lyric", "lyrics", "lirik", "cover", "karaoke", "nightcore", "slowed", "sped", "reverb", "8d")
        private val variantRegex = Regex("(?i)\\b(remix|mashup|speed(?:ed)? up|sped up|slowed|nightcore|8d|bass boost(?:ed)?|reverb|cover|karaoke|instrumental|acoustic|live|lo-?fi|tiktok|dj|remake|reprise)\\b")

        /** Jenis versi yang disebut di sebuah teks (remix, slowed, live, ...). Dipakai agar versi lain tidak menggantikan lagu asli. */
        fun variantsOf(text: String): Set<String> =
            variantRegex.findAll(text).map { m -> m.value.lowercase().replace(Regex("\\s+"), " ").let { v -> if (v.startsWith("speed")) "sped up" else if (v == "lofi") "lo-fi" else v } }.toSet()

        val spamRegex = Regex("(?i)(lyrics?|lirik|\\bcover\\b|karaoke|nightcore|slowed|sped up|reverb|8d audio)")
        val QUICK_SOURCES = setOf("YouTube Music", "YouTube")
        const val FASTEST_SOURCE = "YouTube Music"
        const val HARD_LIMIT_MS = 6_000L
        const val GRACE_MS = 700L
    }
}
