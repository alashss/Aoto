package com.jimz.jimztune.data.search

import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.lyrics.LyricsMatch
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.model.SearchResult
import com.jimz.jimztune.data.model.SearchType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Pencarian lagu "pintar" yang dipakai SEMUA tempat (Cari, Dengar Bareng, tambah lagu ke playlist, catatan):
 * - ketikan "<artis> <judul>" / "<judul> <artis>": kartu artis paling atas, lalu lagu yang diminta tepat di bawahnya
 * - judul yang persis sama dengan ketikan ("Nak") didahulukan dari yang mirip ("Nak..")
 * - rilis resmi artisnya didahulukan dari cover / unggahan kanal lain.
 */
object SmartSearch {
    private val repo get() = AppGraph.searchRepository
    private fun n(x: String) = x.lowercase().filter { it.isLetterOrDigit() }

    suspend fun songs(q: String, source: SearchSource = SearchSource.MUSIC): SearchResult {
        if (source == SearchSource.YOUTUBE) return repo.searchSongs(q, source)
        return withArtistOnTop(q.trim())
    }

    /** 0 = judul sama persis, 1 = sama setelah tanda baca dibuang, 2 = lainnya. */
    private fun titleRank(it0: SearchItem, q: String, artistN: String?): Int {
        val t = it0.title.trim().lowercase()
        val qs = q.trim().lowercase()
        val qn = n(q)
        val tn = n(it0.title)
        if (t == qs) return 0
        if (artistN != null && artistN.length >= 3 && qn.contains(artistN)) {
            val rem = qn.replace(artistN, "")
            if (rem.isNotEmpty() && tn == rem) return if (t.any { !it.isLetterOrDigit() && !it.isWhitespace() }) 1 else 0
        }
        return if (tn == qn) 1 else 2
    }

    private suspend fun withArtistOnTop(q: String): SearchResult = coroutineScope {
        val qn = n(q)
        val songsD = async { repo.searchSongs(q, SearchSource.MUSIC) }
        val ytmD = async {
            try { withTimeoutOrNull(3_000) { repo.search(q, SearchType.SONG, fastest = true).items }.orEmpty() }
            catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList() }
        }
        // Kandidat nama artis: seluruh ketikan, 2 kata pertama, kata pertama, kata terakhir, 2 kata terakhir.
        val words = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        val cands = buildList {
            add(q)
            if (words.size >= 2) { add(words.take(2).joinToString(" ")); add(words.first()); add(words.last()) }
            if (words.size >= 3) { add(words.takeLast(2).joinToString(" ")); add(words.take(3).joinToString(" ")) }
        }.distinctBy { n(it) }.filter { n(it).length >= 3 }
        val artistsD = cands.map { c ->
            async {
                try {
                    withTimeoutOrNull(3_000) { repo.search(c, SearchType.ARTIST, quick = true).items.filter { it.type == SearchType.ARTIST } }.orEmpty()
                } catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList() }
            }
        }
        val songs0 = songsD.await()
        val ytm = ytmD.await().filter { it.type == SearchType.SONG }
        val artist = artistsD.flatMap { it.await() }
            .filter { n(it.title).length >= 3 && qn.contains(n(it.title)) }
            .distinctBy { it.id }
            // terpanjang (nama paling spesifik) menang, lalu yang subscriber-nya terbanyak
            .sortedWith(compareByDescending<SearchItem> { n(it.title).length }.thenByDescending { subscribersOf(it.subtitle) })
            .firstOrNull()
        val an = artist?.let { n(it.title) }.orEmpty()

        // Versi lain (remix, slowed, live, ...) yang tidak diminta selalu di belakang rilis asli.
        val qVar = SearchRepository.variantsOf(q)
        fun vp(it0: SearchItem): Int = if ((SearchRepository.variantsOf(it0.title) - qVar).isNotEmpty()) 1 else 0
        val qTokens = q.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 2 }
        fun artistOf(it0: SearchItem) = n(it0.subtitle.substringBefore(" • ").substringBefore(","))
        fun exactArtist(it0: SearchItem): Boolean { val a = artistOf(it0); return a.length >= 4 && qn.contains(a) }
        val official = ytm.filter { it0 -> val hay = n(it0.title + " " + it0.subtitle); qTokens.isNotEmpty() && qTokens.all { tk -> hay.contains(tk) } }
            .sortedWith(compareBy<SearchItem>({ vp(it) }, { titleRank(it, q, an.ifEmpty { null }) }, { if (exactArtist(it)) 0 else 1 }))
        val seen0 = HashSet<String>()
        fun keyOf(it0: SearchItem) = it0.title.trim().lowercase().replace(Regex("\\s+"), " ") + "|" + artistOf(it0)
        val merged0 = (official + songs0.items).filter { seen0.add(it.id) && seen0.add(keyOf(it)) }.filter { it.type == SearchType.SONG }
        val sorted0 = merged0.withIndex().sortedWith(compareBy<IndexedValue<SearchItem>>({ vp(it.value) }, { titleRank(it.value, q, an.ifEmpty { null }) }, { it.index })).map { it.value }
        val base = SearchResult(if (official.isEmpty()) promoteOfficial(sorted0) else sorted0, songs0.source)

        if (artist == null || subscribersOf(artist.subtitle) < 200_000L) return@coroutineScope base
        val top = (try {
            withTimeoutOrNull(3_500) { AppGraph.detail.artist(artist.id).topSongs }.orEmpty()
        } catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList<SearchItem>() }).filter { it.type == SearchType.SONG }
        val rem = qn.replace(an, "")
        val pool = (base.items + top).distinctBy { it.id }
        // lagu yang diminta ("iwan fals nak" -> "Nak") tepat di bawah kartu artis
        val matched = if (rem.isEmpty()) emptyList() else pool
            .filter { n(it.subtitle.substringBefore(" • ")).contains(an) && n(it.title).contains(rem) }
            .withIndex().sortedWith(compareBy<IndexedValue<SearchItem>>({ vp(it.value) }, { titleRank(it.value, q, an) }, { it.index })).map { it.value }
        val (own, other) = base.items.partition { n(it.subtitle.substringBefore(" • ")).contains(an) }
        val seen = HashSet<String>()
        base.copy(items = (listOf(artist) + matched + top + own + other).filter { seen.add(it.id) })
    }

    private suspend fun promoteOfficial(items: List<SearchItem>): List<SearchItem> {
        val top = items.firstOrNull { it.type == SearchType.SONG } ?: return items
        val (title, artist) = LyricsMatch.splitTitleArtist(top.title, top.subtitle.substringBefore(" • "))
        if (artist.isBlank() || title.isBlank()) return items
        val found = try {
            withTimeoutOrNull(2_500) { repo.search("$artist $title", SearchType.SONG, fastest = true).items }
        } catch (e: CancellationException) { throw e } catch (_: Exception) { null } ?: return items
        val official = found.firstOrNull {
            it.type == SearchType.SONG && n(it.title) == n(title) &&
                LyricsMatch.artistSimilarity(artist, it.subtitle.substringBefore(" • ")) >= 0.8
        } ?: return items
        if (official.id == top.id) return items
        return listOf(official) + items.filter { it.id != official.id }
    }

    /** "10,9 rb subscriber" -> 10900; "1,2 jt" -> 1200000; "3.4M" -> 3400000. 0 kalau tidak terbaca. */
    fun subscribersOf(text: String): Long {
        val m = Regex("(?i)([0-9]+(?:[.,][0-9]+)?)\\s*(rb|ribu|k|jt|juta|m|miliar|b)?\\b").find(text.substringAfter("•", text)) ?: return 0L
        val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return 0L
        val mult = when (m.groupValues[2].lowercase()) { "rb", "ribu", "k" -> 1_000.0; "jt", "juta", "m" -> 1_000_000.0; "miliar", "b" -> 1_000_000_000.0; else -> 1.0 }
        return (v * mult).toLong()
    }
}
