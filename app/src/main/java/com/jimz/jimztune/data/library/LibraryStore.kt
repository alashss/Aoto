package com.jimz.jimztune.data.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.model.SearchType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

class PlaylistPerson(val id: String, val name: String, val avatar: String?)

data class Playlist(
    val id: String,
    val name: String,
    val songs: List<SearchItem>,
    /** Warna tema (ARGB). 0 = pakai warna aksen bawaan. */
    val color: Int = 0,
    /** Lokasi gambar sampul pilihan pengguna, atau null kalau pakai kolase cover lagu. */
    val coverPath: String? = null,
    /** Alamat gambar sampul di cloud (penyimpanan cloud). Dipakai kalau file lokal hilang, mis. setelah pasang ulang. */
    val coverUrl: String? = null,
    /** "own" = milikmu, "follow" = salinan hanya-baca dari orang lain, "collab" = kamu kolaborator (boleh ubah lagu). */
    val role: String = ROLE_OWN,
    /** Kode tautan di server (untuk follow/collab selalu ada; untuk milik sendiri ada kalau pernah dibagikan). */
    val sharedCode: String? = null,
    val ownerName: String? = null,
    val ownerAvatar: String? = null,
    val collabs: List<PlaylistPerson> = emptyList(),
    /** Penanda versi terakhir dari server, untuk tahu kapan ada perubahan. */
    val remoteStamp: String? = null
) {
    val canEditSongs: Boolean get() = role != ROLE_FOLLOW
    val canEditMeta: Boolean get() = role == ROLE_OWN
    val isShared: Boolean get() = role != ROLE_OWN || sharedCode != null

    companion object {
        const val ROLE_OWN = "own"
        const val ROLE_FOLLOW = "follow"
        const val ROLE_COLLAB = "collab"
    }
}

/** Favorit dan playlist buatan pengguna, disimpan sebagai satu file JSON di penyimpanan aplikasi. */
class LibraryStore(context: Context) {
    private val file = File(context.filesDir, "library.json")
    private val io = Executors.newSingleThreadExecutor()
    private val appContext = context.applicationContext
    private val coverDir = File(context.filesDir, "playlist_covers").apply { mkdirs() }

    var favorites by mutableStateOf<List<SearchItem>>(emptyList())
        private set
    var playlists by mutableStateOf<List<Playlist>>(emptyList())
        private set

    /** Playlist YouTube Music dari hasil pencarian yang di-"like". Hanya rujukan (judul + sampul), isinya dimuat saat dibuka. */
    var likedPlaylists by mutableStateOf<List<SearchItem>>(emptyList())
    /** Artis dan album yang disimpan (tampil di tab Artis / Album pada Koleksi). */
    var likedArtists by mutableStateOf<List<SearchItem>>(emptyList())
    var likedAlbums by mutableStateOf<List<SearchItem>>(emptyList())
        private set

    init {
        load()
    }

    fun isFavorite(id: String): Boolean = favorites.any { it.id == id }

    fun toggleFavorite(song: SearchItem) {
        favorites = if (isFavorite(song.id)) favorites.filter { it.id != song.id } else listOf(song) + favorites
        save()
    }

    private fun String.plKey() = removePrefix("VL")

    fun isPlaylistLiked(id: String): Boolean = likedPlaylists.any { it.id.plKey() == id.plKey() }

    /** Menyukai / batal menyukai playlist dari pencarian. Mengembalikan status baru (true = disukai). */
    fun togglePlaylistLike(ref: SearchItem): Boolean {
        val liked = isPlaylistLiked(ref.id)
        likedPlaylists = if (liked) {
            likedPlaylists.filter { it.id.plKey() != ref.id.plKey() }
        } else {
            listOf(ref.copy(type = SearchType.PLAYLIST)) + likedPlaylists
        }
        save()
        return !liked
    }

    fun isArtistSaved(id: String): Boolean = likedArtists.any { it.id == id }

    fun toggleArtist(ref: SearchItem): Boolean {
        val had = isArtistSaved(ref.id)
        likedArtists = if (had) likedArtists.filter { it.id != ref.id } else listOf(ref.copy(type = SearchType.ARTIST)) + likedArtists
        save()
        return !had
    }

    fun isAlbumSaved(id: String): Boolean = likedAlbums.any { it.id == id }

    fun toggleAlbum(ref: SearchItem): Boolean {
        val had = isAlbumSaved(ref.id)
        likedAlbums = if (had) likedAlbums.filter { it.id != ref.id } else listOf(ref.copy(type = SearchType.ALBUM)) + likedAlbums
        save()
        return !had
    }

    /** Playlist yang baru diubah / dipakai pindah ke urutan paling atas. */
    fun bump(id: String) {
        val p = playlists.firstOrNull { it.id == id } ?: return
        if (playlists.firstOrNull()?.id == id) return
        playlists = listOf(p) + playlists.filter { it.id != id }
        save()
    }

    fun playlist(id: String?): Playlist? = if (id == null) null else playlists.firstOrNull { it.id == id }

    fun createPlaylist(name: String, first: SearchItem? = null, color: Int = 0): Playlist {
        val p = Playlist(
            UUID.randomUUID().toString(),
            name.trim().ifEmpty { "Playlist baru" },
            listOfNotNull(first),
            color
        )
        playlists = listOf(p) + playlists
        save()
        return p
    }

    /** Membuat playlist baru berisi [songs] sekaligus (hasil impor dari layanan lain). */
    fun importPlaylist(name: String, songs: List<SearchItem>): Playlist {
        val p = Playlist(UUID.randomUUID().toString(), name.trim().ifEmpty { "Playlist impor" }, songs.distinctBy { it.id })
        playlists = listOf(p) + playlists
        save()
        return p
    }

    fun rename(id: String, name: String) {
        if (playlist(id)?.canEditMeta != true) return
        val clean = name.trim().ifEmpty { return }
        playlists = playlists.map { if (it.id == id) it.copy(name = clean) else it }
        save()
    }

    fun update(id: String, name: String, color: Int) {
        if (playlist(id)?.canEditMeta != true) return
        val clean = name.trim().ifEmpty { return }
        playlists = playlists.map { if (it.id == id) it.copy(name = clean, color = color) else it }
        save()
    }

    fun delete(id: String) {
        playlist(id)?.coverPath?.let { File(it).delete() }
        playlists = playlists.filter { it.id != id }
        save()
    }

    /** Menyimpan gambar pilihan pengguna sebagai sampul playlist. uri = null berarti hapus sampul. */
    fun setCover(id: String, uri: Uri?) {
        if (playlist(id)?.canEditMeta != true) return
        io.execute {
            try {
                val old = playlist(id)?.coverPath
                val newPath = if (uri == null) null else (saveCover(id, uri) ?: return@execute)
                // Gambar baru: alamat cloud yang lama tidak berlaku lagi sampai unggahan baru selesai.
                playlists = playlists.map { if (it.id == id) it.copy(coverPath = newPath, coverUrl = null) else it }
                old?.let { File(it).delete() }
                save()
                if (newPath != null) AppGraph.cloud.uploadPlaylistCover(id, File(newPath))
            } catch (_: Exception) {
            }
        }
    }

    /** Memperkecil (maks 1024 px) dan memotong persegi dari tengah, lalu menyimpannya sebagai JPEG. */
    private fun saveCover(id: String, uri: Uri): String? {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
        val decode = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decode) } ?: return null
        val side = minOf(bmp.width, bmp.height)
        val square = Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
        val out = File(coverDir, "${id}_${System.currentTimeMillis()}.jpg")
        out.outputStream().use { square.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        return out.absolutePath
    }

    /** Mengembalikan false kalau lagu sudah ada di playlist itu. */
    fun addToPlaylist(id: String, song: SearchItem): Boolean {
        val target = playlist(id) ?: return false
        if (!target.canEditSongs) return false
        if (target.songs.any { it.id == song.id }) return false
        playlists = playlists.map { if (it.id == id) it.copy(songs = it.songs + song) else it }
        bump(id)
        save()
        com.jimz.jimztune.data.share.PlaylistSync.pushSongs(id)
        return true
    }

    /** Menyimpan urutan baru lagu di playlist. Lagu yang tidak ada di [ordered] (mis. baru ditambah) tetap dipertahankan di akhir. */
    fun reorderPlaylist(id: String, ordered: List<SearchItem>) {
        val cur = playlist(id) ?: return
        if (!cur.canEditSongs) return
        val ids = cur.songs.map { it.id }.toSet()
        val kept = ordered.filter { it.id in ids }.distinctBy { it.id }
        val rest = cur.songs.filter { s -> kept.none { it.id == s.id } }
        playlists = playlists.map { if (it.id == id) it.copy(songs = kept + rest) else it }
        bump(id)
        save()
        com.jimz.jimztune.data.share.PlaylistSync.pushSongs(id)
    }

    /** Membuang lagu kembar (id sama) di playlist. Mengembalikan jumlah yang dibuang. */
    fun dedupePlaylist(id: String): Int {
        val p = playlist(id) ?: return 0
        if (!p.canEditSongs) return 0
        val unique = p.songs.distinctBy { it.id }
        val removed = p.songs.size - unique.size
        if (removed > 0) {
            playlists = playlists.map { if (it.id == id) it.copy(songs = unique) else it }
            save()
            com.jimz.jimztune.data.share.PlaylistSync.pushSongs(id)
        }
        return removed
    }

    /** Menambahkan lagu dari [sourceId] yang belum ada ke [targetId]; [sourceId] tidak diubah. Mengembalikan jumlah yang ditambah. */
    fun mergeInto(targetId: String, sourceId: String): Int {
        val t = playlist(targetId) ?: return 0
        if (!t.canEditSongs) return 0
        val s = playlist(sourceId) ?: return 0
        if (targetId == sourceId) return 0
        val have = t.songs.map { it.id }.toSet()
        val add = s.songs.filter { it.id !in have }.distinctBy { it.id }
        if (add.isNotEmpty()) {
            playlists = playlists.map { if (it.id == targetId) it.copy(songs = it.songs + add) else it }
            bump(targetId)
            save()
            com.jimz.jimztune.data.share.PlaylistSync.pushSongs(targetId)
        }
        return add.size
    }

    fun removeFromPlaylist(id: String, songId: String) {
        if (playlist(id)?.canEditSongs != true) return
        playlists = playlists.map { if (it.id == id) it.copy(songs = it.songs.filter { s -> s.id != songId }) else it }
        bump(id)
        save()
        com.jimz.jimztune.data.share.PlaylistSync.pushSongs(id)
    }

    // ------------------------------------------------------------------ playlist bersama

    fun setSharedCode(id: String, code: String) {
        val p = playlist(id) ?: return
        if (p.sharedCode == code) return
        playlists = playlists.map { if (it.id == id) it.copy(sharedCode = code) else it }
        save()
    }

    /** Sudah punya salinan playlist bersama dengan kode ini? */
    fun playlistByCode(code: String): Playlist? = playlists.firstOrNull { it.sharedCode == code && it.role != Playlist.ROLE_OWN }

    /** Menyimpan playlist orang lain: hanya-baca (follow) atau sebagai kolaborator (collab). Mengikuti perubahan pemiliknya. */
    fun followShared(sp: com.jimz.jimztune.data.share.SharedPlaylist, collab: Boolean): Playlist {
        playlistByCode(sp.code)?.let { existing ->
            if (collab && existing.role == Playlist.ROLE_FOLLOW) {
                playlists = playlists.map { if (it.id == existing.id) it.copy(role = Playlist.ROLE_COLLAB) else it }
                save()
            }
            return playlist(existing.id)!!
        }
        val p = Playlist(
            id = UUID.randomUUID().toString(), name = sp.title.ifBlank { "Playlist" }, songs = sp.songs.distinctBy { it.id },
            role = if (collab) Playlist.ROLE_COLLAB else Playlist.ROLE_FOLLOW, sharedCode = sp.code,
            ownerName = sp.creator.name, ownerAvatar = sp.creator.avatarUrl,
            collabs = sp.collaborators.map { PlaylistPerson(it.id, it.name, it.avatarUrl) },
            remoteStamp = sp.updatedAt
        )
        playlists = listOf(p) + playlists
        save()
        return p
    }

    /** Menerapkan isi terbaru dari server ke salinan lokal (tidak memicu unggah balik). */
    fun applyRemote(id: String, title: String, songs: List<SearchItem>, ownerName: String?, ownerAvatar: String?, collabs: List<PlaylistPerson>, stamp: String, role: String? = null) {
        val cur = playlist(id) ?: return
        val keepTitle = cur.role == Playlist.ROLE_OWN
        playlists = playlists.map {
            if (it.id != id) it else it.copy(
                name = if (keepTitle) it.name else title.ifBlank { it.name },
                songs = if (songs.isEmpty()) it.songs else songs,
                ownerName = ownerName ?: it.ownerName, ownerAvatar = ownerAvatar ?: it.ownerAvatar,
                collabs = collabs, remoteStamp = stamp, role = role ?: it.role
            )
        }
        save()
    }


    // ------------------------------------------------------------------ sinkronisasi cloud

    /** Isi koleksi dalam bentuk JSON untuk disimpan ke cloud (tanpa path file lokal). */
    fun exportCloud(): JSONObject = JSONObject()
        .put("favorites", JSONArray().also { a -> favorites.forEach { a.put(it.toJson()) } })
        .put("liked_playlists", JSONArray().also { a -> likedPlaylists.forEach { a.put(it.toJson()) } })
        .put("liked_artists", JSONArray().also { a -> likedArtists.forEach { a.put(it.toJson()) } })
        .put("liked_albums", JSONArray().also { a -> likedAlbums.forEach { a.put(it.toJson()) } })
        .put("playlists", JSONArray().also { a ->
            playlists.forEach { p ->
                a.put(
                    JSONObject().put("id", p.id).put("name", p.name).put("color", p.color)
                        .put("cover_url", p.coverUrl ?: "")
                        .putMeta(p)
                        .put("songs", JSONArray().also { s -> p.songs.forEach { s.put(it.toJson()) } })
                )
            }
        })

    /**
     * Menerapkan data dari cloud. merge = true: gabungkan dengan isi lokal (tidak ada yang hilang).
     * merge = false: cloud menang penuh (perangkat lain sudah mengubahnya).
     */
    fun applyCloud(root: JSONObject, merge: Boolean) {
        val cloudFav = root.optJSONArray("favorites").songs()
        val arr = root.optJSONArray("playlists") ?: JSONArray()
        val cloudPls = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.mapNotNull {
            try {
                Playlist(
                    id = it.getString("id"),
                    name = it.optString("name"),
                    songs = it.optJSONArray("songs").songs(),
                    color = it.optInt("color", 0),
                    coverPath = null,
                    coverUrl = it.optString("cover_url").ifEmpty { null }
                ).readMeta(it)
            } catch (_: Exception) {
                null
            }
        }
        val localPls = playlists
        val mergedPls = if (merge) {
            val result = cloudPls.map { c ->
                val l = localPls.firstOrNull { it.id == c.id }
                if (l == null) c else c.copy(
                    songs = (l.songs + c.songs).distinctBy { it.id },
                    coverPath = l.coverPath,
                    coverUrl = l.coverUrl ?: c.coverUrl
                )
            }
            result + localPls.filter { l -> cloudPls.none { it.id == l.id } }
        } else {
            cloudPls.map { c ->
                val l = localPls.firstOrNull { it.id == c.id }
                // File lokal dipertahankan kalau sampulnya memang sama dengan yang di cloud.
                if (l != null && l.coverUrl == c.coverUrl) c.copy(coverPath = l.coverPath) else c
            }
        }
        favorites = if (merge) (favorites + cloudFav).distinctBy { it.id } else cloudFav
        // Data cloud lama belum punya kunci ini: jangan sampai menghapus playlist yang sudah disukai di perangkat ini.
        if (root.has("liked_playlists")) {
            val cloudLiked = root.optJSONArray("liked_playlists").playlistRefs()
            likedPlaylists = if (merge) (likedPlaylists + cloudLiked).distinctBy { it.id.plKey() } else cloudLiked
        }
        if (root.has("liked_artists")) {
            val c = root.optJSONArray("liked_artists").refs(SearchType.ARTIST)
            likedArtists = if (merge) (likedArtists + c).distinctBy { it.id } else c
        }
        if (root.has("liked_albums")) {
            val c = root.optJSONArray("liked_albums").refs(SearchType.ALBUM)
            likedAlbums = if (merge) (likedAlbums + c).distinctBy { it.id } else c
        }
        playlists = mergedPls
        save()
    }

    fun setCoverUrl(id: String, url: String?) {
        playlists = playlists.map { if (it.id == id) it.copy(coverUrl = url) else it }
        save()
    }

    /** Menghapus semua isi koleksi (dipakai saat keluar akun). */
    fun clearAll() {
        playlists.forEach { p -> p.coverPath?.let { File(it).delete() } }
        favorites = emptyList()
        playlists = emptyList()
        likedPlaylists = emptyList()
        likedArtists = emptyList()
        likedAlbums = emptyList()
        save()
    }

    private fun load() {
        try {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            favorites = root.optJSONArray("favorites").songs()
            likedPlaylists = root.optJSONArray("likedPlaylists").playlistRefs()
            likedArtists = root.optJSONArray("likedArtists").refs(SearchType.ARTIST)
            likedAlbums = root.optJSONArray("likedAlbums").refs(SearchType.ALBUM)
            val arr = root.optJSONArray("playlists") ?: JSONArray()
            playlists = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map {
                val cover = it.optString("cover").takeIf { path -> path.isNotEmpty() && File(path).exists() }
                Playlist(
                    it.getString("id"),
                    it.optString("name"),
                    it.optJSONArray("songs").songs(),
                    it.optInt("color", 0),
                    cover,
                    it.optString("coverUrl").ifEmpty { null }
                ).readMeta(it)
            }
        } catch (_: Exception) {
            // File rusak: mulai dari kosong daripada crash.
        }
    }

    private fun JSONObject.putMeta(p: Playlist): JSONObject = put("role", p.role)
        .put("sharedCode", p.sharedCode ?: "").put("ownerName", p.ownerName ?: "").put("ownerAvatar", p.ownerAvatar ?: "")
        .put("remoteStamp", p.remoteStamp ?: "")
        .put("collabs", JSONArray().also { a -> p.collabs.forEach { c -> a.put(JSONObject().put("id", c.id).put("name", c.name).put("avatar", c.avatar ?: "")) } })

    private fun Playlist.readMeta(o: JSONObject): Playlist {
        val ca = o.optJSONArray("collabs")
        return copy(
            role = o.optString("role").ifEmpty { Playlist.ROLE_OWN },
            sharedCode = o.optString("sharedCode").ifEmpty { null },
            ownerName = o.optString("ownerName").ifEmpty { null },
            ownerAvatar = o.optString("ownerAvatar").ifEmpty { null },
            remoteStamp = o.optString("remoteStamp").ifEmpty { null },
            collabs = if (ca == null) emptyList() else (0 until ca.length()).mapNotNull { ca.optJSONObject(it) }.map { c ->
                PlaylistPerson(c.optString("id"), c.optString("name"), c.optString("avatar").ifEmpty { null })
            }
        )
    }

    private fun JSONArray?.songs(): List<SearchItem> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optJSONObject(it) }.mapNotNull {
            try { it.toSong() } catch (_: Exception) { null }
        }
    }

    private fun JSONArray?.refs(type: SearchType): List<SearchItem> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optJSONObject(it) }.mapNotNull {
            try { it.toRef(type) } catch (_: Exception) { null }
        }
    }

    private fun JSONArray?.playlistRefs(): List<SearchItem> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optJSONObject(it) }.mapNotNull {
            try { it.toPlaylistRef() } catch (_: Exception) { null }
        }
    }

    private fun save() {
        val fav = favorites
        val pls = playlists
        val liked = likedPlaylists
        val likedAr = likedArtists
        val likedAl = likedAlbums
        AppGraph.cloud.markDirty()
        io.execute {
            try {
                val root = JSONObject()
                    .put("favorites", JSONArray().also { a -> fav.forEach { a.put(it.toJson()) } })
                    .put("likedPlaylists", JSONArray().also { a -> liked.forEach { a.put(it.toJson()) } })
                    .put("likedArtists", JSONArray().also { a -> likedAr.forEach { a.put(it.toJson()) } })
                    .put("likedAlbums", JSONArray().also { a -> likedAl.forEach { a.put(it.toJson()) } })
                    .put("playlists", JSONArray().also { a ->
                        pls.forEach { p ->
                            a.put(
                                JSONObject().put("id", p.id).put("name", p.name)
                                    .put("color", p.color).put("cover", p.coverPath ?: "")
                                    .put("coverUrl", p.coverUrl ?: "")
                                    .putMeta(p)
                                    .put("songs", JSONArray().also { s -> p.songs.forEach { s.put(it.toJson()) } })
                            )
                        }
                    })
                val tmp = File(file.parentFile, "library.json.tmp")
                tmp.writeText(root.toString())
                tmp.renameTo(file)
            } catch (_: Exception) {
            }
        }
    }
}
