package com.jimz.jimztune.data.lyrics

import com.jimz.jimztune.data.cloud.CloudApi
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.stream.StreamResolver
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Membuat lirik langsung dari AUDIO lagu: audio diunduh dari sumber pemutaran, dikirim ke Edge Function
 * "transcribe-lyrics" (Whisper), lalu hasilnya (teks + waktu per baris dan per kata) dijadikan [Lyrics].
 * Hanya dipakai kalau tidak ada lirik dari sumber mana pun. Butuh login; server membatasi jumlah per hari.
 */
object AudioTranscriber {
    const val SOURCE = "Transkripsi AI"
    private const val MAX_BYTES = 22L * 1024 * 1024
    private const val MAX_SECONDS = 720

    /** Tahap yang sedang berjalan (untuk teks di layar lirik); null kalau tidak sedang membuat. */
    var phase by mutableStateOf<String?>(null)
        private set

    sealed interface Result {
        class Ok(val lyrics: Lyrics) : Result
        class Fail(val message: String) : Result
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun transcribe(song: SearchItem, durationSec: Int, token: String?): Result {
        phase = "Menyiapkan audio…"
        try { return transcribe0(song, durationSec, token) } finally { phase = null }
    }

    private suspend fun transcribe0(song: SearchItem, durationSec: Int, token: String?): Result = withContext(Dispatchers.IO) {
        if (token == null) return@withContext Result.Fail("Masuk dulu untuk membuat lirik dari audio.")
        if (!CloudApi.configured) return@withContext Result.Fail("Server belum dikonfigurasi.")
        if (durationSec > MAX_SECONDS) return@withContext Result.Fail("Lagu terlalu panjang untuk ditranskripsi.")
        val audio = try { download(song.id) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
            ?: return@withContext Result.Fail("Tidak bisa mengambil audio lagu.")
        phase = "Mentranskripsi di server…"
        val q = "?title=" + URLEncoder.encode(song.title.take(120), "UTF-8") +
            "&artist=" + URLEncoder.encode(song.subtitle.take(120), "UTF-8") + "&ext=" + audio.ext
        val r = CloudApi.bytes("/functions/v1/transcribe-lyrics$q", audio.data, audio.mime, token)
        if (!r.ok) {
            val msg = try { JSONObject(r.body).optString("error") } catch (_: Exception) { "" }
            return@withContext Result.Fail(msg.ifBlank { CloudApi.errorText(r) })
        }
        val lyrics = try {
            val obj = JSONObject(r.body)
            var override: List<String>? = null
            var webCount = obj.optInt("webLines", 0)
            val segs = obj.optJSONArray("segments")
            if (webCount == 0 && segs != null) {
                // Server belum mengoreksi (belum di-deploy / pencarian gagal): cocokkan dengan lirik web langsung dari HP.
                phase = "Mencocokkan dengan lirik web…"
                val texts = List(segs.length()) { segs.getJSONObject(it).optString("text").trim() }
                val fx = try { WebLyricsFixer.fix(texts, song.title, song.subtitle.substringBefore(" • ")) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
                if (fx != null) { override = fx.lines; webCount = fx.matched }
            }
            parse(obj, override, webCount)
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
            ?: return@withContext Result.Fail("Tidak ada suara nyanyian yang bisa ditranskripsi.")
        Result.Ok(lyrics)
    }

    class Quota(val limit: Int, val remaining: Int, val resetAt: Long)

    /** Sisa kesempatan membuat lirik dari audio hari ini; null kalau belum login / gagal. */
    suspend fun quota(token: String?): Quota? {
        if (token == null || !CloudApi.configured) return null
        val r = CloudApi.json("POST", "/functions/v1/transcribe-lyrics?quota=1", "{}", token)
        if (!r.ok) return null
        return try {
            val o = JSONObject(r.body)
            Quota(o.optInt("limit"), o.optInt("remaining"), o.optLong("resetAt"))
        } catch (_: Exception) { null }
    }

    private class Audio(val data: ByteArray, val ext: String, val mime: String)

    private suspend fun download(videoId: String): Audio? {
        val url = StreamResolver.resolve(videoId)
        if (url.startsWith("file:")) {
            val f = File(android.net.Uri.parse(url).path ?: return null)
            if (!f.exists() || f.length() > MAX_BYTES) return null
            val ext = f.extension.ifBlank { "m4a" }
            return Audio(f.readBytes(), ext, "audio/$ext")
        }
        rangedDownload(url)?.let { return it }
        val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body ?: return null
            if (body.contentLength() > MAX_BYTES) return null
            val mime = (resp.header("Content-Type") ?: "").ifBlank { guessMime(url) }
            val bytes = body.byteStream().use { it.readBytes() }
            if (bytes.size > MAX_BYTES || bytes.isEmpty()) return null
            val ext = when {
                mime.contains("webm") -> "webm"
                mime.contains("mp4") || mime.contains("m4a") -> "m4a"
                mime.contains("mpeg") -> "mp3"
                mime.contains("ogg") -> "ogg"
                else -> "m4a"
            }
            return Audio(bytes, ext, mime.ifBlank { "audio/mp4" })
        }
    }

    /** Unduh 4 potongan sekaligus (Range): jauh lebih cepat dari satu sambungan yang dibatasi. null kalau server tidak mendukung. */
    private suspend fun rangedDownload(url: String): Audio? = try { rangedDownload0(url) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }

    private suspend fun rangedDownload0(url: String): Audio? {
        return run {
        val probe = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").header("Range", "bytes=0-0").build()
        val (total, mime0) = client.newCall(probe).execute().use { r ->
            val cr = r.header("Content-Range") ?: return null
            val tot = cr.substringAfter('/').toLongOrNull() ?: return null
            tot to (r.header("Content-Type") ?: "")
        }
        if (total <= 0 || total > MAX_BYTES) return null
        val parts = 4
        val size = (total + parts - 1) / parts
        var done = 0L
        val chunks = coroutineScope {
            (0 until parts).map { i ->
                async(Dispatchers.IO) {
                    val a = i * size
                    val b = minOf(total - 1, a + size - 1)
                    if (a > b) ByteArray(0) else {
                        val rq = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").header("Range", "bytes=$a-$b").build()
                        client.newCall(rq).execute().use { r ->
                            if (r.code != 206 && r.code != 200) throw java.io.IOException("range ${r.code}")
                            val bytes = r.body!!.bytes()
                            synchronized(this@AudioTranscriber) { done += bytes.size; phase = "Mengunduh audio ${(done * 100 / total).toInt()}%" }
                            bytes
                        }
                    }
                }
            }.map { it.await() }
        }
        val all = ByteArray(chunks.sumOf { it.size })
        var off = 0
        for (c in chunks) { System.arraycopy(c, 0, all, off, c.size); off += c.size }
        if (all.size.toLong() != total) null else {
            val mime = mime0.ifBlank { guessMime(url) }
            val ext = when {
                mime.contains("webm") -> "webm"
                mime.contains("mpeg") -> "mp3"
                mime.contains("ogg") -> "ogg"
                else -> "m4a"
            }
            Audio(all, ext, mime.ifBlank { "audio/mp4" })
        }
        }
    }

    private fun guessMime(url: String): String {
        val m = Regex("mime=([^&]+)").find(url)?.groupValues?.get(1) ?: return ""
        return java.net.URLDecoder.decode(m, "UTF-8")
    }

    /** JSON dari server: {segments:[{start,end,text}], words:[{start,end,word}]} (detik). */
    private fun parse(o: JSONObject, override: List<String>? = null, webCount: Int = 0): Lyrics? {
        val segs = o.optJSONArray("segments") ?: return null
        val words = o.optJSONArray("words")
        val lines = ArrayList<LyricLine>()
        var wi = 0
        for (i in 0 until segs.length()) {
            val s = segs.getJSONObject(i)
            val orig = s.optString("text").trim()
            val text = (override?.getOrNull(i) ?: orig).trim()
            val changed = text != orig
            if (text.length < 2 || isNoise(text)) continue
            val start = (s.optDouble("start") * 1000).toLong()
            val end = (s.optDouble("end") * 1000).toLong()
            val ws = ArrayList<LyricWord>()
            if (words != null && !changed) {
                var cursor = 0
                while (wi < words.length()) {
                    val w = words.getJSONObject(wi)
                    val ws0 = (w.optDouble("start") * 1000).toLong()
                    if (ws0 >= end) break
                    val token = w.optString("word").trim()
                    if (ws0 >= start - 80 && token.isNotEmpty()) {
                        val idx = text.indexOf(token, cursor, ignoreCase = true)
                        if (idx >= 0) {
                            ws += LyricWord(ws0, (w.optDouble("end") * 1000).toLong().coerceAtLeast(ws0 + 40), idx, idx + token.length)
                            cursor = idx + token.length
                        }
                    }
                    wi++
                }
            }
            lines += splitLong(start, end, text, if (ws.size >= 2) ws else emptyList())
        }
        if (lines.size < 3) return null
        val web = maxOf(webCount, o.optInt("webLines", 0))
        val src = if (web > 0) "$SOURCE + web ($web/${lines.size} baris)" else "$SOURCE (tanpa rujukan web)"
        return Lyrics(lines, synced = true, source = src)
    }

    /** Kalimat panjang dipecah dua di batas kata (utamakan setelah koma) supaya tampilannya tidak menumpuk. */
    private fun splitLong(start: Long, end: Long, text: String, ws: List<LyricWord>): List<LyricLine> {
        if (text.length <= 44) return listOf(LyricLine(start, text, ws))
        val mid = text.length / 2
        var cut = -1
        var best = Int.MAX_VALUE
        for (i in 1 until text.length - 1) if (text[i] == ' ') {
            val d = kotlin.math.abs(i - mid) + (if (text[i - 1] == ',') -6 else 0)
            if (d < best) { best = d; cut = i }
        }
        if (cut < 8 || text.length - cut < 8) return listOf(LyricLine(start, text, ws))
        val a = text.substring(0, cut).trim()
        val b = text.substring(cut).trim()
        val off = text.indexOf(b, cut)
        val wsA = ws.filter { it.charEnd <= cut }
        val wsB = ws.filter { it.charStart >= off }.map { LyricWord(it.startMs, it.endMs, it.charStart - off, it.charEnd - off) }
        val startB = wsB.firstOrNull()?.startMs ?: (start + (end - start) * cut / text.length)
        return listOf(
            LyricLine(start, a, if (wsA.size >= 2) wsA else emptyList()),
            LyricLine(startB, b, if (wsB.size >= 2) wsB else emptyList())
        )
    }

    /** Halusinasi Whisper yang umum pada bagian instrumental. */
    private fun isNoise(t: String): Boolean {
        val l = t.lowercase()
        return listOf("thanks for watching", "terima kasih telah menonton", "subscribe", "amara.org", "subtitles by", "♪").any { l.contains(it) } && l.length < 40
    }
}
