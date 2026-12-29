package com.jimz.jimztune.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.IOException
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

/** Pencarian dan pengambilan alamat audio lewat NewPipeExtractor (pustaka yang sama dengan app Android). */
object Net {
    val http: OkHttpClient = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    @Volatile private var ready = false

    @Synchronized private fun init() {
        if (ready) return
        NewPipe.init(NpDownloader(http), Localization("id", "ID"), ContentCountry("ID"))
        ready = true
    }

    suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        init()
        val svc = ServiceList.YouTube
        val info = SearchInfo.getInfo(svc, svc.searchQHFactory.fromQuery(query, listOf("videos"), ""))
        info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { s ->
            val id = s.url.substringAfter("v=", "").substringBefore("&")
            if (id.isEmpty() || s.duration <= 0) null
            else Song(id, s.name, s.uploaderName.orEmpty(), s.thumbnails.lastOrNull()?.url ?: "https://i.ytimg.com/vi/$id/mqdefault.jpg", s.duration.toInt())
        }
    }

    /** Satu percobaan ulang kalau gagal: gangguan YouTube sering hanya sesaat. */
    suspend fun audioUrl(id: String): String = try { audioUrlOnce(id) } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        kotlinx.coroutines.delay(800)
        audioUrlOnce(id)
    }

    private suspend fun audioUrlOnce(id: String): String = withContext(Dispatchers.IO) {
        init()
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$id")
        val ok = info.audioStreams.filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.isUrl }
        // JavaFX paling andal memutar AAC (M4A); pakai itu dulu.
        // Kualitas mengikuti Setelan (Hemat / Seimbang / Terbaik). Bitrate NewPipe kadang kbps, kadang bps.
        fun bps(v: Int) = if (v in 1..999) v * 1000 else v
        val pool = ok.filter { it.format == MediaFormat.M4A }.ifEmpty { ok }
        val max = Prefs.quality.maxBitrate
        val pick = pool.filter { bps(it.averageBitrate) <= max }.maxByOrNull { it.averageBitrate } ?: pool.minByOrNull { it.averageBitrate }
        pick?.content ?: info.videoStreams
            .filter { !it.isVideoOnly && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.isUrl }
            .minByOrNull { it.height }?.content
            ?: throw IOException("Tidak ada stream yang bisa diputar")
    }

    suspend fun imageBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            http.newCall(okhttp3.Request.Builder().url(url).build()).execute().use { if (it.isSuccessful) it.body?.bytes() else null }
        } catch (_: Exception) { null }
    }
}
