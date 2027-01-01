package com.jimz.jimztune.desktop

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Resolver sumber audio bertingkat + cache file lokal.
 * NewPipe, Piped, dan Invidious berlomba (Piped/Invidious menunggu NewPipe maksimal ~1,5 dtk);
 * pemenang pertama dipakai. Audio diunduh ke ~/.aoto/cache lalu diputar dari file lokal.
 */
object Stream {
    const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    /** Satu kandidat stream. rank: 0 = M4A/MP3, 1 = MP4 gabungan, 2 = WebM/Opus. */
    class Cand(val url: String, val provider: String, val ext: String, val bps: Int, val rank: Int, val sub: Int)

    class Resolved(val cands: List<Cand>, val provider: String)

    private class Cached(val res: Resolved, val until: Long)
    private class Out<T>(val name: String, val value: T?, val err: Throwable?)

    private val piped = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.adminforge.de",
        "https://api.piped.private.coffee",
        "https://pipedapi.leptons.xyz",
        "https://pipedapi.nosebs.ru",
        "https://piped-api.privacy.com.de",
        "https://pipedapi.drgns.space",
        "https://pipedapi.owo.si",
        "https://pipedapi.reallyaweso.me",
        "https://pipedapi.darkness.services",
        "https://api.piped.yt"
    )
    private val invidious = listOf(
        "https://inv.nadeko.net",
        "https://yewtu.be",
        "https://invidious.nerdvpn.de",
        "https://invidious.privacyredirect.com",
        "https://invidious.fdn.fr",
        "https://iv.melmac.space",
        "https://invidious.lunar.icu",
        "https://inv.tux.pizza",
        "https://yt.artemislena.eu"
    )

    private val ALL = listOf("NewPipe", "Piped", "Invidious")
    private const val TTL_MS = 3 * 60 * 60_000L
    private const val RESOLVE_TIMEOUT_MS = 12_000L
    private const val HEAD_START_MS = 1_500L
    private const val MIN_BYTES = 50 * 1024L
    private const val MAX_FILES = 60
    private const val MAX_BYTES = 400L * 1024 * 1024
    private val EXTS = listOf("m4a", "mp3", "mp4", "webm")
    private val expireParam = Regex("[?&]expire=(\\d+)")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = ConcurrentHashMap<String, Cached>()
    private val dls = ConcurrentHashMap<String, Deferred<File>>()
    private val dir = File(System.getProperty("user.home"), ".aoto/cache")

    private val fast: OkHttpClient by lazy { Net.http.newBuilder().callTimeout(6, TimeUnit.SECONDS).build() }
    private val dl: OkHttpClient by lazy {
        Net.http.newBuilder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    }

    @Volatile private var curId: String = ""
    @Volatile private var nextId: String = ""
    @Volatile private var prefetchJob: Job? = null

    init {
        try {
            dir.mkdirs()
            dir.listFiles()?.forEach { if (it.name.endsWith(".part")) it.delete() }
        } catch (_: Exception) { }
    }

    // ---------------------------------------------------------------- lomba generik

    private suspend fun <T : Any> raceFirst(timeoutMs: Long, tasks: List<Pair<String, suspend () -> T>>): T {
        val ch = Channel<Out<T>>(tasks.size + 1)
        val jobs = ArrayList<Job>()
        for (t in tasks) {
            val name = t.first
            val fn = t.second
            jobs.add(scope.launch {
                val o: Out<T> = try {
                    Out(name, fn(), null)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Out<T>(name, null, e)
                }
                ch.trySend(o)
            })
        }
        val errs = ArrayList<String>()
        var pending = tasks.size
        try {
            val end = System.currentTimeMillis() + timeoutMs
            while (pending > 0) {
                val left = end - System.currentTimeMillis()
                if (left <= 0L) break
                val o = withTimeoutOrNull(left) { ch.receive() } ?: break
                pending--
                val v = o.value
                if (v != null) return v
                errs.add(o.name + ": " + (o.err?.message ?: o.err?.javaClass?.simpleName ?: "gagal"))
            }
        } finally {
            for (j in jobs) j.cancel()
        }
        if (pending > 0) errs.add("$pending sumber tidak menjawab dalam ${timeoutMs / 1000} detik")
        throw IOException(errs.joinToString("; ").take(300))
    }

    /** Coba instance publik: 3 sekaligus per gelombang, maksimal 2 gelombang. */
    private suspend fun <T : Any> viaInstances(bases: List<String>, block: (String) -> T): T {
        var last: Exception? = null
        for (batch in bases.shuffled().chunked(3).take(2)) {
            val tasks = batch.map { b ->
                val fn: suspend () -> T = { block(b) }
                Pair(b, fn)
            }
            try {
                return raceFirst(6_000L, tasks)
            } catch (e: IOException) {
                last = e
            }
        }
        throw last ?: IOException("Tidak ada instance yang tersedia")
    }

    private fun httpGet(url: String): String {
        val req = okhttp3.Request.Builder().url(url).header("User-Agent", UA).header("Accept", "application/json").build()
        fast.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            return r.body?.string() ?: throw IOException("Respons kosong")
        }
    }

    // ---------------------------------------------------------------- resolve

    private fun bps(v: Int): Int = if (v in 1..999) v * 1000 else v

    private fun order(items: List<Cand>): List<Cand> {
        val max = Prefs.quality.maxBitrate
        val cmp = compareBy<Cand> { it.rank }
            .thenBy { if (it.bps <= max) 0 else 1 }
            .thenBy { if (it.bps <= max) -it.bps else it.bps }
            .thenBy { it.sub }
        return items.sortedWith(cmp).take(5)
    }

    private fun fromNewPipe(id: String): List<Cand> {
        Net.ensureNewPipe()
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$id")
        val out = ArrayList<Cand>()
        for (a in info.audioStreams) {
            if (a.deliveryMethod != DeliveryMethod.PROGRESSIVE_HTTP || !a.isUrl) continue
            val u = a.content
            if (u.isNullOrEmpty()) continue
            val f = a.format
            val good = f == MediaFormat.M4A || f == MediaFormat.MP3
            val ext = if (f == MediaFormat.M4A) "m4a" else if (f == MediaFormat.MP3) "mp3" else "webm"
            out.add(Cand(u, "NewPipe", ext, bps(a.averageBitrate), if (good) 0 else 2, 0))
        }
        for (v in info.videoStreams) {
            if (v.isVideoOnly || v.deliveryMethod != DeliveryMethod.PROGRESSIVE_HTTP || !v.isUrl) continue
            val u = v.content
            if (u.isNullOrEmpty()) continue
            out.add(Cand(u, "NewPipe", "mp4", 0, 1, v.height))
        }
        if (out.isEmpty()) throw IOException("Tidak ada stream yang bisa diputar")
        return order(out)
    }

    private fun fromPiped(base: String, id: String): List<Cand> {
        val j = JSONObject(httpGet("$base/streams/$id"))
        val arr = j.optJSONArray("audioStreams") ?: throw IOException(j.optString("error", "Tidak ada stream audio"))
        val out = ArrayList<Cand>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val u = o.optString("url")
            if (u.isEmpty()) continue
            val mime = o.optString("mimeType")
            val m4a = mime.contains("mp4") || o.optString("format").equals("M4A", ignoreCase = true)
            out.add(Cand(u, "Piped", if (m4a) "m4a" else "webm", bps(o.optInt("bitrate", 0)), if (m4a) 0 else 2, 0))
        }
        if (out.isEmpty()) throw IOException("Tidak ada stream audio")
        return order(out)
    }

    private fun fromInvidious(base: String, id: String): List<Cand> {
        val j = JSONObject(httpGet("$base/api/v1/videos/$id?local=true"))
        val arr = j.optJSONArray("adaptiveFormats") ?: throw IOException(j.optString("error", "Tidak ada stream audio"))
        val out = ArrayList<Cand>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val type = o.optString("type")
            if (!type.startsWith("audio/")) continue
            var u = o.optString("url")
            if (u.isEmpty()) continue
            if (u.startsWith("/")) u = base + u
            val m4a = type.contains("mp4")
            val br = o.optString("bitrate").toIntOrNull() ?: 0
            out.add(Cand(u, "Invidious", if (m4a) "m4a" else "webm", bps(br), if (m4a) 0 else 2, 0))
        }
        if (out.isEmpty()) throw IOException("Tidak ada stream audio")
        return order(out)
    }

    /** Cari daftar kandidat stream. [skip] = nama sumber yang dilewati (NewPipe/Piped/Invidious). */
    suspend fun resolve(id: String, skip: Set<String> = emptySet()): Resolved {
        if (skip.isEmpty()) {
            val c = cache[id]
            if (c != null && System.currentTimeMillis() < c.until) return c.res
        }
        val names = ALL.filter { it !in skip }.ifEmpty { ALL }
        val npDone = CompletableDeferred<Unit>()
        if ("NewPipe" !in names) npDone.complete(Unit)
        val tasks = ArrayList<Pair<String, suspend () -> Resolved>>()
        if ("NewPipe" in names) {
            val fn: suspend () -> Resolved = {
                try { Resolved(fromNewPipe(id), "NewPipe") } finally { npDone.complete(Unit) }
            }
            tasks.add(Pair("NewPipe", fn))
        }
        if ("Piped" in names) {
            val fn: suspend () -> Resolved = {
                withTimeoutOrNull(HEAD_START_MS) { npDone.await() }
                Resolved(viaInstances(piped) { b -> fromPiped(b, id) }, "Piped")
            }
            tasks.add(Pair("Piped", fn))
        }
        if ("Invidious" in names) {
            val fn: suspend () -> Resolved = {
                withTimeoutOrNull(HEAD_START_MS) { npDone.await() }
                Resolved(viaInstances(invidious) { b -> fromInvidious(b, id) }, "Invidious")
            }
            tasks.add(Pair("Invidious", fn))
        }
        val res = try {
            raceFirst(RESOLVE_TIMEOUT_MS, tasks)
        } catch (e: IOException) {
            throw IOException("Semua sumber audio gagal (${e.message})")
        }
        val now = System.currentTimeMillis()
        val expire = expireParam.find(res.cands.first().url)?.groupValues?.get(1)?.toLongOrNull()?.times(1000)
        val until = if (expire != null) minOf(expire - 10 * 60_000L, now + TTL_MS) else now + TTL_MS
        cache[id] = Cached(res, until)
        return res
    }

    fun invalidate(id: String) { cache.remove(id) }

    fun cancelDownload(id: String) { dls[id]?.cancel() }

    // ---------------------------------------------------------------- file cache

    fun cachedFile(id: String): File? {
        for (e in EXTS) {
            val f = File(dir, "$id.$e")
            if (f.isFile && f.length() > MIN_BYTES) {
                try { f.setLastModified(System.currentTimeMillis()) } catch (_: Exception) { }
                return f
            }
        }
        return null
    }

    fun deleteFile(f: File) { try { f.delete() } catch (_: Exception) { } }

    private fun pinned(): Set<String> = setOf(curId, nextId).filter { it.isNotEmpty() }.toSet()

    private fun evict() {
        try {
            val files = dir.listFiles { f -> f.isFile && !f.name.endsWith(".part") } ?: return
            val keep = pinned()
            var total = 0L
            for (f in files) total += f.length()
            var count = files.size
            for (f in files.sortedBy { it.lastModified() }) {
                if (count <= MAX_FILES && total <= MAX_BYTES) break
                if (keep.any { f.name.startsWith("$it.") }) continue
                val len = f.length()
                if (f.delete()) { count--; total -= len }
            }
        } catch (_: Exception) { }
    }

    /** Dapatkan file lokal untuk lagu (dari cache atau unduh). Unduhan per lagu dibagi bersama (prefetch + pemutaran). */
    suspend fun fetchFile(id: String, cand: Cand): File {
        cachedFile(id)?.let { return it }
        val nd = scope.async(start = CoroutineStart.LAZY) { download(id, cand) }
        val prev = dls.putIfAbsent(id, nd)
        val d: Deferred<File>
        if (prev != null && prev.isActive) {
            nd.cancel()
            d = prev
        } else {
            if (prev != null) dls[id] = nd
            nd.invokeOnCompletion { dls.remove(id, nd) }
            nd.start()
            d = nd
        }
        try {
            return d.await()
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw IOException("Unduhan dibatalkan")
        }
    }

    private suspend fun download(id: String, cand: Cand): File {
        dir.mkdirs()
        val dest = File(dir, "$id.${cand.ext}")
        val part = File(dir, "$id.${cand.ext}.part")
        val ctx = currentCoroutineContext()
        var ok = false
        try {
            val req = okhttp3.Request.Builder().url(cand.url)
                .header("User-Agent", UA)
                .header("Range", "bytes=0-")
                .header("Accept", "*/*")
                .build()
            dl.newCall(req).execute().use { r ->
                if (!r.isSuccessful) throw IOException("Server menolak unduhan (HTTP ${r.code})")
                val body = r.body ?: throw IOException("Respons kosong")
                val ct = r.header("Content-Type").orEmpty()
                if (ct.startsWith("text/") || ct.contains("json")) throw IOException("Respons bukan audio")
                val expected = body.contentLength()
                var done = 0L
                body.byteStream().use { input ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            ctx.ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                        }
                    }
                }
                if (done <= MIN_BYTES) throw IOException("File audio terlalu kecil")
                if (expected > 0 && done < expected) throw IOException("Unduhan terputus")
            }
            Files.move(part.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
            ok = true
        } finally {
            if (!ok) { try { part.delete() } catch (_: Exception) { } }
        }
        evict()
        return dest
    }

    // ---------------------------------------------------------------- prefetch

    /** Dipanggil Engine saat memuat lagu: batalkan prefetch/unduhan lagu lain. Id kosong = batalkan semua. */
    fun onLoad(id: String) {
        curId = id
        val pj = prefetchJob
        if (nextId != id) {
            pj?.cancel(); prefetchJob = null; nextId = ""
        }
        for (e in dls.entries.toList()) {
            if (e.key != id) e.value.cancel()
        }
    }

    /** Resolve + unduh satu lagu ke depan di latar belakang. */
    fun prefetch(id: String) {
        if (id.isEmpty() || id == curId) return
        if (nextId == id && prefetchJob?.isActive == true) return
        prefetchJob?.cancel()
        nextId = id
        if (cachedFile(id) != null) { prefetchJob = null; return }
        prefetchJob = scope.launch {
            try {
                val r = resolve(id)
                val c = r.cands.firstOrNull() ?: return@launch
                fetchFile(id, c)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) { }
        }
    }

    // ---------------------------------------------------------------- pencarian cadangan

    private fun parsePipedSearch(base: String, q: String): List<Song> {
        val j = JSONObject(httpGet("$base/search?q=" + URLEncoder.encode(q, "UTF-8") + "&filter=videos"))
        val arr = j.optJSONArray("items") ?: throw IOException("Tidak ada hasil")
        val out = ArrayList<Song>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("url").substringAfter("v=", "").substringBefore("&")
            val title = o.optString("title")
            val sec = o.optLong("duration", 0L)
            if (id.isEmpty() || title.isEmpty() || sec <= 0L) continue
            val th = o.optString("thumbnail").ifEmpty { "https://i.ytimg.com/vi/$id/mqdefault.jpg" }
            out.add(Song(id, title, o.optString("uploaderName"), th, sec.toInt()))
        }
        if (out.isEmpty()) throw IOException("Tidak ada hasil")
        return out
    }

    private fun parseInvidiousSearch(base: String, q: String): List<Song> {
        val arr = JSONArray(httpGet("$base/api/v1/search?q=" + URLEncoder.encode(q, "UTF-8") + "&type=video&page=1"))
        val out = ArrayList<Song>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("type") != "video") continue
            val id = o.optString("videoId")
            val title = o.optString("title")
            val sec = o.optLong("lengthSeconds", 0L)
            if (id.isEmpty() || title.isEmpty() || sec <= 0L) continue
            out.add(Song(id, title, o.optString("author"), "https://i.ytimg.com/vi/$id/mqdefault.jpg", sec.toInt()))
        }
        if (out.isEmpty()) throw IOException("Tidak ada hasil")
        return out
    }

    /** Pencarian lewat Piped/Invidious (berlomba). Melempar IOException bila semuanya gagal. */
    suspend fun searchFallback(q: String): List<Song> {
        val f1: suspend () -> List<Song> = { viaInstances(piped) { b -> parsePipedSearch(b, q) } }
        val f2: suspend () -> List<Song> = { viaInstances(invidious) { b -> parseInvidiousSearch(b, q) } }
        return raceFirst(11_000L, listOf(Pair("Piped", f1), Pair("Invidious", f2)))
    }
}
