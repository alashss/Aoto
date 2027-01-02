package com.jimz.jimztune.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

class Resp(val code: Int, val body: String) {
    val ok: Boolean get() = code in 200..299
    val offline: Boolean get() = code == -1
}

/** Klien REST ke server yang sama dengan app Android (Supabase: Auth + PostgREST). */
object Cloud {
    private val JSON = "application/json; charset=utf-8".toMediaType()
    val configured: Boolean get() = AppConfig.CLOUD_URL.isNotBlank() && AppConfig.CLOUD_KEY.isNotBlank()

    suspend fun json(method: String, path: String, body: String? = null, token: String? = null, headers: Map<String, String> = emptyMap()): Resp =
        withContext(Dispatchers.IO) {
            if (!configured) return@withContext Resp(-1, "Server belum dikonfigurasi")
            try {
                val rb: RequestBody? = when {
                    body != null -> body.toRequestBody(JSON)
                    method == "POST" || method == "PUT" || method == "PATCH" -> "".toRequestBody(JSON)
                    else -> null
                }
                val b = okhttp3.Request.Builder().url(AppConfig.CLOUD_URL.trimEnd('/') + path)
                    .header("apikey", AppConfig.CLOUD_KEY).header("Authorization", "Bearer " + (token ?: AppConfig.CLOUD_KEY)).method(method, rb)
                headers.forEach { (k, v) -> b.header(k, v) }
                Net.http.newCall(b.build()).execute().use { Resp(it.code, it.body?.string().orEmpty()) }
            } catch (_: IOException) {
                Resp(-1, "Tidak bisa menghubungi server")
            } catch (_: IllegalArgumentException) {
                Resp(-1, "Alamat server tidak valid")
            }
        }

    fun errorText(r: Resp): String {
        if (r.offline) return "Tidak bisa menghubungi server. Cek internetmu."
        if (r.code >= 500) return "Server sedang bermasalah. Coba lagi sebentar lagi."
        return try {
            val o = JSONObject(r.body)
            val t = listOf("msg", "error_description", "message", "error").firstNotNullOfOrNull { k -> o.optString(k).takeIf { it.isNotBlank() } }
            when {
                t == null -> "Terjadi kesalahan (${r.code})"
                "invalid login credentials" in t.lowercase() -> "Email atau password salah"
                "email not confirmed" in t.lowercase() -> "Email belum diverifikasi. Verifikasi dulu lewat app Android."
                else -> t
            }
        } catch (_: Exception) { "Terjadi kesalahan (${r.code})" }
    }
}

data class Session(val access: String, val refresh: String, val expiresAt: Long, val userId: String, val email: String)

/** Login email + password (akun yang sama dengan app Android). Sesi disimpan di %USERPROFILE%\.aoto\session.json. */
object Auth {
    private val file = File(System.getProperty("user.home"), ".aoto/session.json")
    private val lock = Mutex()
    var session by mutableStateOf<Session?>(null); private set
    var skipped by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set

    init {
        try {
            if (file.exists()) {
                val o = JSONObject(file.readText())
                skipped = false // layar masuk selalu muncul bila belum login
                if (o.has("access")) session = Session(o.getString("access"), o.optString("refresh"), o.optLong("exp"), o.optString("uid"), o.optString("email"))
            }
        } catch (_: Exception) { /* berkas rusak: anggap belum login */ }
    }

    val loggedIn: Boolean get() = session != null

    private fun persist() {
        try {
            file.parentFile?.mkdirs()
            val o = JSONObject().put("skipped", skipped)
            session?.let { o.put("access", it.access).put("refresh", it.refresh).put("exp", it.expiresAt).put("uid", it.userId).put("email", it.email) }
            file.writeText(o.toString())
        } catch (_: Exception) { }
    }

    fun skip() { skipped = true; persist() }

    /** Mengembalikan null kalau berhasil, selain itu pesan error. */
    suspend fun signIn(email: String, password: String): String? {
        if (!email.contains("@") || !email.contains(".")) return "Format email belum benar"
        if (password.isEmpty()) return "Isi passwordnya dulu"
        busy = true
        try {
            val r = Cloud.json("POST", "/auth/v1/token?grant_type=password", JSONObject().put("email", email.trim()).put("password", password).toString())
            if (!r.ok) return Cloud.errorText(r)
            return if (apply(r.body)) null else "Respons login tidak dikenali"
        } finally { busy = false }
    }

    /** Masuk dengan Google lewat browser (PKCE, balik ke localhost). Null = berhasil, selain itu pesan error. */
    suspend fun signInWithGoogle(): String? {
        if (!Cloud.configured) return "Build ini belum punya alamat server"
        if (busy) return null
        busy = true
        try {
            return withContext(Dispatchers.IO) { googleFlow() }
        } finally { busy = false }
    }

    private suspend fun googleFlow(): String? {
        val raw = ByteArray(48)
        java.security.SecureRandom().nextBytes(raw)
        val enc = java.util.Base64.getUrlEncoder().withoutPadding()
        val verifier = enc.encodeToString(raw)
        val challenge = enc.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))
        val port = 53682
        val server = try {
            java.net.ServerSocket(port, 5, java.net.InetAddress.getByName("127.0.0.1"))
        } catch (_: Exception) {
            return "Port $port dipakai program lain. Tutup program itu lalu coba lagi."
        }
        try {
            val redirect = "http://localhost:$port/callback"
            val url = AppConfig.CLOUD_URL.trimEnd('/') + "/auth/v1/authorize?provider=google&redirect_to=" +
                java.net.URLEncoder.encode(redirect, "UTF-8") + "&code_challenge=" + challenge + "&code_challenge_method=s256"
            try {
                java.awt.Desktop.getDesktop().browse(java.net.URI(url))
            } catch (_: Exception) {
                return "Browser tidak bisa dibuka"
            }
            server.soTimeout = 180_000
            var gotCode: String? = null
            var gotError: String? = null
            var done = false
            val deadline = System.currentTimeMillis() + 180_000
            while (!done && System.currentTimeMillis() < deadline) {
                val sock = try { server.accept() } catch (_: java.net.SocketTimeoutException) { return "Waktu habis. Coba lagi." }
                try {
                    sock.soTimeout = 5_000
                    val line = sock.getInputStream().bufferedReader().readLine().orEmpty()
                    val path = line.split(" ").getOrNull(1).orEmpty()
                    if (path.startsWith("/callback")) {
                        val params = path.substringAfter('?', "").split('&').filter { it.contains('=') }
                            .associate { it.substringBefore('=') to java.net.URLDecoder.decode(it.substringAfter('='), "UTF-8") }
                        gotCode = params["code"]
                        if (gotCode == null) gotError = params["error_description"] ?: params["error"] ?: "Login Google dibatalkan"
                        done = true
                    }
                    val msg = if (done) "<h2>Selesai. Kembali ke aplikasi Aoto.</h2><p>Jendela ini boleh ditutup.</p>" else ""
                    val html = "<html><head><meta charset=\"utf-8\"><title>Aoto</title></head><body style=\"font-family:sans-serif;background:#0C1030;color:#fff;text-align:center;padding-top:80px\">$msg</body></html>"
                    val bytes = html.toByteArray(Charsets.UTF_8)
                    val out = sock.getOutputStream()
                    out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nConnection: close\r\nContent-Length: " + bytes.size + "\r\n\r\n").toByteArray())
                    out.write(bytes)
                    out.flush()
                } catch (_: Exception) {
                } finally {
                    try { sock.close() } catch (_: Exception) {}
                }
            }
            val c = gotCode ?: return gotError ?: "Waktu habis. Coba lagi."
            val r = Cloud.json("POST", "/auth/v1/token?grant_type=pkce", JSONObject().put("auth_code", c).put("code_verifier", verifier).toString())
            if (!r.ok) return Cloud.errorText(r)
            return if (apply(r.body)) null else "Respons login tidak dikenali"
        } finally {
            try { server.close() } catch (_: Exception) {}
        }
    }

    private fun apply(text: String): Boolean {
        val o = try { JSONObject(text) } catch (_: Exception) { return false }
        val access = o.optString("access_token"); if (access.isEmpty()) return false
        val user = o.optJSONObject("user")
        val exp = if (o.has("expires_at")) o.optLong("expires_at") else System.currentTimeMillis() / 1000 + o.optLong("expires_in", 3600)
        val prev = session
        session = Session(access, o.optString("refresh_token"), exp,
            user?.optString("id").orEmpty().ifEmpty { prev?.userId.orEmpty() }, user?.optString("email").orEmpty().ifEmpty { prev?.email.orEmpty() })
        persist()
        return true
    }

    suspend fun validToken(): String? {
        val s = session ?: return null
        if (s.expiresAt - System.currentTimeMillis() / 1000 > 60) return s.access
        return lock.withLock {
            val c = session ?: return@withLock null
            if (c.expiresAt - System.currentTimeMillis() / 1000 > 60) return@withLock c.access
            val r = Cloud.json("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", c.refresh).toString())
            when {
                r.ok -> if (apply(r.body)) session?.access else null
                r.offline || r.code >= 500 -> null
                else -> { session = null; persist(); null }
            }
        }
    }

    /** Keluar: tunggu perubahan yang belum terkirim, lalu hapus sesi dan data lokal akun ini. */
    suspend fun signOut() {
        Sync.flush()
        val t = session?.access
        if (t != null) Cloud.json("POST", "/auth/v1/logout", token = t)
        session = null; skipped = false; persist()
        Store.clearAll(); PlayLog.clear(); Listen.clear(); Downloads.errors.clear()
    }
}

internal fun JSONArray.objs(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

internal fun songJson(s: Song) = JSONObject().put("id", s.id).put("title", s.title).put("subtitle", s.artist).put("thumb", s.thumb)
    .put("dur", s.durationText).put("aid", "").put("alb", "")

internal fun parseDur(t: String): Int = try { t.split(":").map { it.toInt() }.fold(0) { a, v -> a * 60 + v } } catch (_: Exception) { 0 }

internal fun parseSong(o: JSONObject): Song? {
    val id = o.optString("id"); if (id.isEmpty()) return null
    return Song(id, o.optString("title"), o.optString("subtitle"), o.optString("thumb").ifEmpty { "https://i.ytimg.com/vi/$id/mqdefault.jpg" }, parseDur(o.optString("dur")))
}

/**
 * Sinkron favorit dan riwayat ke tabel `user_data` (format sama dengan Android).
 * Setiap perubahan: ambil baris terbaru dari server, ubah HANYA favorit atau riwayat, kirim balik.
 * Playlist, artis/album yang disukai, pencarian, dan pengaturan dari HP dibawa apa adanya, jadi tidak tertimpa.
 */
object Sync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    var pending by mutableIntStateOf(0); private set
    var status by mutableStateOf(""); private set

    fun setFavorite(s: Song, on: Boolean) = enqueue { b ->
        val lib = b.getJSONObject("library")
        val rest = (lib.optJSONArray("favorites") ?: JSONArray()).objs().filter { it.optString("id") != s.id }
        val out = JSONArray(); if (on) out.put(songJson(s)); rest.forEach { out.put(it) }
        lib.put("favorites", out)
    }

    fun addHistory(s: Song) = enqueue { b ->
        val rest = (b.optJSONArray("history") ?: JSONArray()).objs().filter { it.optString("id") != s.id }
        val out = JSONArray(); out.put(songJson(s)); rest.take(49).forEach { out.put(it) }
        b.put("history", out)
    }

    fun clearHistory() = enqueue { b -> b.put("history", JSONArray()) }

    // ---- playlist dan pengaturan
    private fun lib(b: JSONObject): JSONObject = b.getJSONObject("library")

    private fun editPlaylist(b: JSONObject, id: String, f: (JSONObject) -> Unit) {
        val l = lib(b); val arr = l.optJSONArray("playlists") ?: JSONArray()
        arr.objs().firstOrNull { it.optString("id") == id }?.let(f)
        l.put("playlists", arr)
    }

    fun createPlaylist(id: String, name: String) = enqueue { b ->
        val l = lib(b); val out = JSONArray()
        out.put(JSONObject().put("id", id).put("name", name).put("color", 0).put("cover_url", "").put("role", "own").put("songs", JSONArray()))
        (l.optJSONArray("playlists") ?: JSONArray()).objs().forEach { out.put(it) }
        l.put("playlists", out)
    }

    fun renamePlaylist(id: String, name: String) = enqueue { b -> editPlaylist(b, id) { it.put("name", name) } }

    fun deletePlaylist(id: String) = enqueue { b ->
        val l = lib(b); val out = JSONArray()
        (l.optJSONArray("playlists") ?: JSONArray()).objs().filter { it.optString("id") != id }.forEach { out.put(it) }
        l.put("playlists", out)
    }

    fun addToPlaylist(id: String, s: Song) = enqueue { b ->
        editPlaylist(b, id) { p ->
            val songs = p.optJSONArray("songs") ?: JSONArray()
            if (songs.objs().none { it.optString("id") == s.id }) songs.put(songJson(s))
            p.put("songs", songs)
        }
    }

    fun removeFromPlaylist(id: String, songId: String) = enqueue { b ->
        editPlaylist(b, id) { p ->
            val out = JSONArray(); (p.optJSONArray("songs") ?: JSONArray()).objs().filter { it.optString("id") != songId }.forEach { out.put(it) }
            p.put("songs", out)
        }
    }

    fun setQuality(name: String) = enqueue { b -> b.getJSONObject("settings").put("quality", name) }

    private fun enqueue(op: (JSONObject) -> Unit) {
        if (!Auth.loggedIn) return
        pending++
        scope.launch { try { mutex.withLock { push(op) } } finally { pending-- } }
    }

    suspend fun flush() { while (pending > 0) kotlinx.coroutines.delay(100) }

    private suspend fun fetch(token: String, uid: String): JSONObject? {
        val r = Cloud.json("GET", "/rest/v1/user_data?user_id=eq.$uid&select=*", token = token)
        if (!r.ok) throw IOException(Cloud.errorText(r))
        return JSONArray(r.body).optJSONObject(0)
    }

    private suspend fun push(op: (JSONObject) -> Unit) {
        val s = Auth.session ?: return
        val token = Auth.validToken() ?: run { status = "Sesi habis, masuk lagi"; return }
        try {
            val row = fetch(token, s.userId)
            val body = JSONObject().put("user_id", s.userId)
                .put("library", row?.optJSONObject("library") ?: JSONObject())
                .put("history", row?.optJSONArray("history") ?: JSONArray())
                .put("search_history", row?.optJSONArray("search_history") ?: JSONArray())
                .put("settings", row?.optJSONObject("settings") ?: JSONObject())
            op(body)
            val r = Cloud.json("POST", "/rest/v1/user_data?on_conflict=user_id", body.toString(), token,
                mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"))
            status = if (r.ok) "Tersinkron" else Cloud.errorText(r)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            status = "Gagal sinkron: ${e.message ?: e::class.simpleName}"
        }
    }

    /** Ambil favorit dan riwayat dari akun. Dilewati kalau masih ada perubahan lokal yang belum terkirim. */
    suspend fun pull() {
        val s = Auth.session ?: return
        if (pending > 0) return
        val token = Auth.validToken() ?: return
        mutex.withLock {
            try {
                val row = fetch(token, s.userId)
                val fav = row?.optJSONObject("library")?.optJSONArray("favorites")?.objs()?.mapNotNull(::parseSong).orEmpty()
                val hist = row?.optJSONArray("history")?.objs()?.mapNotNull(::parseSong).orEmpty()
                val pls = row?.optJSONObject("library")?.optJSONArray("playlists")?.objs()?.map { p ->
                    Pl(p.optString("id"), p.optString("name"), p.optString("role").ifEmpty { "own" }, p.optJSONArray("songs")?.objs()?.mapNotNull(::parseSong).orEmpty())
                }.orEmpty()
                Prefs.applyCloudQuality(row?.optJSONObject("settings")?.optString("quality"))
                Store.replaceFromCloud(fav, hist, pls)
                status = "Tersinkron"
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                status = "Gagal sinkron: ${e.message ?: e::class.simpleName}"
            }
        }
    }
}
