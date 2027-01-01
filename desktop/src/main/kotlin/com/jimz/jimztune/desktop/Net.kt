package com.jimz.jimztune.desktop

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class Song(val id: String, val title: String, val artist: String, val thumb: String, val duration: Int) {
    val durationText: String get() = fmtTime(duration)
}

fun fmtTime(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

private class NpDownloader(private val client: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
        val data = request.dataToSend()
        val method = request.httpMethod()
        val body = when {
            data != null -> data.toRequestBody()
            method.equals("POST", ignoreCase = true) -> ByteArray(0).toRequestBody()
            else -> null
        }
        val b = okhttp3.Request.Builder().method(method, body).url(request.url())
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; rv:128.0) Gecko/20100101 Firefox/128.0")
        request.headers().forEach { (n, vs) -> b.removeHeader(n); vs.forEach { b.addHeader(n, it) } }
        client.newCall(b.build()).execute().use { r ->
            if (r.code == 429) throw ReCaptchaException("reCaptcha Challenge requested", request.url())
            return Response(r.code, r.message, r.headers.toMultimap(), r.body?.string(), r.request.url.toString())
        }
    }
}

/** Pencarian dan pengambilan alamat audio: NewPipeExtractor + cadangan Piped/Invidious (lihat Stream.kt). */
object Net {
    val http: OkHttpClient = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    @Volatile private var ready = false

    private class CachedSearch(val list: List<Song>, val at: Long)
    private val searchCache = ConcurrentHashMap<String, CachedSearch>()
    private const val SEARCH_TTL_MS = 10 * 60_000L

    init {
        // Pemanasan NewPipe di thread latar supaya pencarian/pemutaran pertama tidak menunggu.
        val t = Thread {
            try { ensureNewPipe() } catch (_: Throwable) { }
        }
        t.isDaemon = true
        t.name = "aoto-newpipe-warmup"
        t.start()
    }

    /** Cukup dipanggil sekali (mis. dari Engine) untuk memicu pemanasan. */
    fun warmUp() { }

    @Synchronized fun ensureNewPipe() {
        if (ready) return
        NewPipe.init(NpDownloader(http), Localization("id", "ID"), ContentCountry("ID"))
        ready = true
    }

    private fun searchNewPipe(query: String): List<Song> {
        ensureNewPipe()
        val svc = ServiceList.YouTube
        val info = SearchInfo.getInfo(svc, svc.searchQHFactory.fromQuery(query, listOf("videos"), ""))
        return info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { s ->
            val id = s.url.substringAfter("v=", "").substringBefore("&")
            if (id.isEmpty() || s.duration <= 0) null
            else Song(id, s.name, s.uploaderName.orEmpty(), s.thumbnails.lastOrNull()?.url ?: "https://i.ytimg.com/vi/$id/mqdefault.jpg", s.duration.toInt())
        }
    }

    suspend fun search(query: String): List<Song> {
        val q = query.trim()
        val key = q.lowercase()
        val now = System.currentTimeMillis()
        val hit = searchCache[key]
        if (hit != null && now - hit.at < SEARCH_TTL_MS) return hit.list
        var npErr: Exception? = null
        var res: List<Song> = emptyList()
        try {
            res = withContext(Dispatchers.IO) { searchNewPipe(q) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            npErr = e
        }
        var fbErr: Exception? = null
        if (res.isEmpty()) {
            try {
                res = Stream.searchFallback(q)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fbErr = e
            }
        }
        if (res.isEmpty() && npErr != null) {
            throw IOException("Pencarian gagal (${npErr.message ?: npErr.javaClass.simpleName}). Periksa koneksi internet.")
        }
        if (res.isNotEmpty()) {
            if (searchCache.size > 100) searchCache.clear()
            searchCache[key] = CachedSearch(res, System.currentTimeMillis())
        }
        return res
    }

    /** Alamat stream terbaik (mengikuti Setelan kualitas); dipakai Unduhan. Satu percobaan ulang bila gagal. */
    suspend fun audioUrl(id: String): String {
        try {
            return Stream.resolve(id).cands.first().url
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Stream.invalidate(id)
            delay(800)
            return Stream.resolve(id).cands.first().url
        }
    }

    suspend fun imageBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            http.newCall(okhttp3.Request.Builder().url(url).build()).execute().use { if (it.isSuccessful) it.body?.bytes() else null }
        } catch (_: Exception) { null }
    }
}
