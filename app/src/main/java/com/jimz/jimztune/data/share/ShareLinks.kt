package com.jimz.jimztune.data.share

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jimz.jimztune.AppConfig
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.cloud.CloudApi
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.model.SearchType
import com.jimz.jimztune.util.shareText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class SharedCreator(val name: String, val username: String?, val avatarUrl: String?, val level: Int)

class SharedPerson(val id: String, val name: String, val username: String?, val avatarUrl: String?)

class SharedPlaylist(
    val code: String,
    val title: String,
    val songs: List<SearchItem>,
    val creator: SharedCreator,
    val views: Int,
    val ownerId: String = "",
    val isOwner: Boolean = false,
    val isCollab: Boolean = false,
    val isPublic: Boolean = true,
    val updatedAt: String = "",
    val collaborators: List<SharedPerson> = emptyList()
)

/**
 * Tautan bagikan. Playlist / lagu disimpan di server (RPC share_playlist) dan dibagikan sebagai tautan.
 * Tautan membuka halaman web bagikan (kalau SHARE_BASE_URL diisi) yang punya tombol "Buka di Aoto",
 * atau langsung membuka aplikasi lewat aoto://p/KODE. Di aplikasi, tautan menampilkan isi dan pembuatnya.
 */
object ShareLinks {
    /** Kode tautan yang baru dibuka dan menunggu ditampilkan (diisi MainActivity, dibaca layar utama). */
    var pending by mutableStateOf<String?>(null)

    /** Token undangan kolaborasi dari tautan (?k=...), kalau ada. */
    var pendingToken by mutableStateOf<String?>(null)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun link(code: String): String {
        val base = AppConfig.SHARE_BASE_URL.trim()
        return if (base.startsWith("http")) base.trimEnd('/') + "/p/" + code else "aoto://p/$code"
    }

    /** Mengambil kode dari tautan yang dibuka (jimztune://p/KODE atau https://host/...?c=KODE), atau null. */
    fun parse(uri: Uri): String? {
        if (!AppConfig.SHARE_ENABLED) return null
        val code = when (uri.scheme) {
            "aoto", "jimztune" -> if (uri.host == "p") uri.pathSegments.firstOrNull() else null
            "https", "http" -> uri.getQueryParameter("c")
                ?: uri.pathSegments.let { seg -> if (seg.size >= 2 && seg[seg.size - 2] == "p") seg.last() else null }
            else -> null
        }
        pendingToken = uri.getQueryParameter("k")?.takeIf { it.matches(Regex("[A-Za-z0-9]{8,32}")) }
        return code?.takeIf { it.matches(Regex("[A-Za-z0-9]{4,16}")) }
    }

    private fun toJson(songs: List<SearchItem>): JSONArray = JSONArray().also { arr ->
        songs.take(500).forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id).put("title", s.title).put("subtitle", s.subtitle)
                    .put("thumbnail", s.thumbnailUrl ?: JSONObject.NULL)
                    .put("duration", s.durationText ?: JSONObject.NULL)
                    .put("artistId", s.artistId ?: JSONObject.NULL)
                    .put("albumId", s.albumId ?: JSONObject.NULL)
            )
        }
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("jimztune_share", Context.MODE_PRIVATE)

    /** Membuat (atau memperbarui) tautan. Mengembalikan kode, atau null kalau gagal / belum login. */
    private suspend fun create(context: Context, key: String?, title: String, songs: List<SearchItem>): String? {
        if (!CloudApi.configured || !AppGraph.auth.isLoggedIn || songs.isEmpty()) return null
        val token = AppGraph.auth.validToken() ?: return null
        val body = JSONObject().put("p_title", title).put("p_songs", toJson(songs))
        val old = key?.let { prefs(context).getString(it, null) }
        if (old != null) body.put("p_code", old)
        val r = CloudApi.json("POST", "/rest/v1/rpc/share_playlist", body.toString(), token)
        if (!r.ok) return null
        val code = r.body.trim().trim('"').takeIf { it.isNotBlank() } ?: return null
        if (key != null) prefs(context).edit().putString(key, code).apply()
        if (key != null && key.startsWith("pl:")) AppGraph.library.setSharedCode(key.removePrefix("pl:"), code)
        return code
    }

    /** Kode tautan playlist milik sendiri yang pernah dibagikan (atau null). */
    fun codeFor(context: Context, playlistId: String): String? = prefs(context).getString("pl:$playlistId", null)

    /** Memastikan playlist sudah punya tautan di server (membuatnya kalau belum). */
    suspend fun ensureCode(context: Context, playlistId: String, name: String, songs: List<SearchItem>): String? =
        create(context, "pl:$playlistId", name, songs)

    /** Pemilik memperbarui isi tautan; kolaborator memperbarui lewat update_shared_songs. Mengembalikan true kalau berhasil. */
    suspend fun pushSongs(context: Context, playlistId: String, code: String, title: String, songs: List<SearchItem>, owner: Boolean): Boolean {
        if (!CloudApi.configured || !AppGraph.auth.isLoggedIn || songs.isEmpty()) return false
        val token = AppGraph.auth.validToken() ?: return false
        if (owner) return create(context, "pl:$playlistId", title, songs) != null
        val r = CloudApi.json("POST", "/rest/v1/rpc/update_shared_songs", JSONObject().put("p_code", code).put("p_songs", toJson(songs)).toString(), token)
        return r.ok
    }

    /** Pemilik: token undangan kolaborasi (dibuat kalau belum ada). */
    suspend fun inviteToken(code: String, reset: Boolean = false): String? {
        val token = AppGraph.auth.validToken() ?: return null
        val r = CloudApi.json("POST", "/rest/v1/rpc/collab_invite", JSONObject().put("p_code", code).put("p_reset", reset).toString(), token)
        return if (r.ok) r.body.trim().trim('"').takeIf { it.isNotBlank() } else null
    }

    fun inviteLink(code: String, token: String): String = link(code) + "?k=" + token

    suspend fun setPublic(code: String, public: Boolean): Boolean {
        val token = AppGraph.auth.validToken() ?: return false
        return CloudApi.json("POST", "/rest/v1/rpc/set_playlist_public", JSONObject().put("p_code", code).put("p_public", public).toString(), token).ok
    }

    suspend fun joinCollab(code: String, inviteToken: String): Boolean {
        val token = AppGraph.auth.validToken() ?: return false
        val r = CloudApi.json("POST", "/rest/v1/rpc/join_collab", JSONObject().put("p_code", code).put("p_token", inviteToken).toString(), token)
        return r.ok && r.body.trim() == "true"
    }

    suspend fun leaveCollab(code: String, userId: String? = null): Boolean {
        val token = AppGraph.auth.validToken() ?: return false
        val b = JSONObject().put("p_code", code)
        if (userId != null) b.put("p_user", userId)
        return CloudApi.json("POST", "/rest/v1/rpc/leave_collab", b.toString(), token).ok
    }

    private fun message(title: String, count: Int, code: String): String {
        val who = AppGraph.profile.profile?.displayName?.substringBefore("@")?.ifBlank { null }
        return buildString {
            append("🎵 ").append(title).append('\n')
            append(if (count == 1) "Lagu" else "Playlist · $count lagu")
            if (who != null) append(" · dibagikan oleh ").append(who)
            append("\n\n").append(link(code))
        }
    }

    /** Bagikan playlist koleksi sebagai tautan. Gagal / offline: kembali ke daftar teks. */
    fun sharePlaylist(context: Context, playlistId: String, name: String, songs: List<SearchItem>, fallbackText: String) {
        if (!AppConfig.SHARE_ENABLED) return
        if (!com.jimz.jimztune.AppGraph.remote.featureOn("share")) {
            Toast.makeText(context, "Fitur bagikan sedang dimatikan", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(context, "Membuat tautan…", Toast.LENGTH_SHORT).show()
        scope.launch {
            val code = create(context, "pl:$playlistId", name, songs)
            if (code != null) context.shareText(name, message(name, songs.size, code))
            else {
                Toast.makeText(context, "Tautan belum bisa dibuat, dibagikan sebagai teks", Toast.LENGTH_SHORT).show()
                context.shareText(name, fallbackText)
            }
        }
    }

    /** Bagikan playlist hasil pencarian / disukai sebagai tautan Aoto (bukan tautan YouTube Music). */
    fun shareSearchPlaylist(context: Context, ref: SearchItem, fallbackText: String) {
        if (!AppConfig.SHARE_ENABLED) return
        Toast.makeText(context, "Membuat tautan…", Toast.LENGTH_SHORT).show()
        scope.launch {
            val title = ref.title.ifBlank { "Playlist" }
            val songs = try {
                val page = try { AppGraph.detail.playlistAll(ref.id) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { AppGraph.detail.album(ref.id) }
                page.tracks.filter { it.type == SearchType.SONG }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { emptyList() }
            val code = if (songs.isEmpty()) null else create(context, "yt:" + ref.id, title, songs)
            if (code != null) context.shareText(title, message(title, songs.size, code))
            else {
                Toast.makeText(context, "Tautan belum bisa dibuat, dibagikan sebagai teks", Toast.LENGTH_SHORT).show()
                context.shareText(title, fallbackText)
            }
        }
    }

    /** Bagikan satu lagu sebagai tautan. Gagal / offline: kembali ke tautan YouTube Music. */
    fun shareSong(context: Context, song: SearchItem, fallbackText: String) {
        if (!AppConfig.SHARE_ENABLED) return
        scope.launch {
            val code = create(context, null, song.title, listOf(song))
            if (code != null) context.shareText(song.title, message(song.title, 1, code))
            else context.shareText(song.title, fallbackText)
        }
    }

    suspend fun fetch(code: String, inviteToken: String? = null): SharedPlaylist? {
        if (!CloudApi.configured) return null
        val token = AppGraph.auth.validToken()
        val r = CloudApi.json("POST", "/rest/v1/rpc/get_shared_playlist", JSONObject().put("p_code", code).also { if (inviteToken != null) it.put("p_token", inviteToken) }.toString(), token)
        if (!r.ok || r.body.isBlank() || r.body.trim() == "null") return null
        return try {
            val o = JSONObject(r.body)
            val arr = o.getJSONArray("songs")
            fun JSONObject.s(k: String) = if (isNull(k)) null else optString(k).takeIf { it.isNotBlank() }
            val songs = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { x ->
                SearchItem(
                    id = x.optString("id"), type = SearchType.SONG, title = x.optString("title"),
                    subtitle = x.optString("subtitle"), thumbnailUrl = x.s("thumbnail"), durationText = x.s("duration"),
                    artistId = x.s("artistId"), albumId = x.s("albumId")
                )
            }
            val c = o.optJSONObject("creator")
            SharedPlaylist(
                code = o.optString("code"), title = o.optString("title"), songs = songs,
                creator = SharedCreator(
                    name = c?.s("display_name") ?: c?.s("username") ?: "Pengguna Aoto",
                    username = c?.s("username"), avatarUrl = c?.s("avatar_url"), level = c?.optInt("level", 1) ?: 1
                ),
                views = o.optInt("views"),
                ownerId = o.optString("owner_id"),
                isOwner = o.optBoolean("is_owner"),
                isCollab = o.optBoolean("is_collab"),
                isPublic = o.optBoolean("is_public", true),
                updatedAt = o.optString("updated_at"),
                collaborators = o.optJSONArray("collaborators").let { ca ->
                    if (ca == null) emptyList() else (0 until ca.length()).mapNotNull { ca.optJSONObject(it) }.map { x ->
                        SharedPerson(x.optString("id"), x.s("display_name") ?: x.s("username") ?: "Pengguna", x.s("username"), x.s("avatar_url"))
                    }
                }
            )
        } catch (_: Exception) {
            null
        }
    }
}
