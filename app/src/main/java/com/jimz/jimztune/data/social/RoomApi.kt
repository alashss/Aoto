package com.jimz.jimztune.data.social

import com.jimz.jimztune.data.library.toJson
import com.jimz.jimztune.data.library.toSong
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.owner.Res
import org.json.JSONArray
import org.json.JSONObject

data class RoomMember(val id: String, val name: String, val avatar: String?, val muted: Boolean, val online: Boolean)
data class RoomQueueItem(val id: Long, val song: SearchItem, val by: String)
data class RoomRequest(val id: Long, val userId: String, val name: String, val song: SearchItem)
data class RoomMsg(val id: Long, val userId: String, val name: String, val body: String)
data class RoomInvite(val roomId: String, val name: String, val ownerName: String, val ownerAvatar: String?, val members: Int)

data class RoomState(
    val closed: Boolean,
    val id: String = "",
    val name: String = "",
    val ownerId: String = "",
    val muteAll: Boolean = false,
    val meMuted: Boolean = false,
    val song: SearchItem? = null,
    val positionMs: Long = 0,
    val playing: Boolean = false,
    /** Selisih waktu server sejak posisi dicatat (supaya posisi sekarang = positionMs + elapsedMs bila sedang main). */
    val elapsedMs: Long = 0,
    val seq: Long = 0,
    val members: List<RoomMember> = emptyList(),
    val queue: List<RoomQueueItem> = emptyList(),
    val requests: List<RoomRequest> = emptyList(),
    val messages: List<RoomMsg> = emptyList()
) {
    /** Posisi lagu yang seharusnya sedang terdengar. */
    val livePositionMs: Long get() = positionMs + if (playing) elapsedMs else 0L
}

/** Dengar Bareng: room musik bersama (lihat tahap43_room.sql). */
object RoomApi {
    private fun JSONObject.s(k: String): String? = if (isNull(k)) null else optString(k).ifBlank { null }

    private fun parse(o: JSONObject): RoomState {
        if (o.optBoolean("closed")) return RoomState(closed = true)
        fun arr(k: String): List<JSONObject> { val a = o.optJSONArray(k) ?: JSONArray(); return (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
        return RoomState(
            closed = false,
            id = o.optString("id"), name = o.optString("name"), ownerId = o.optString("owner"),
            muteAll = o.optBoolean("mute_all"), meMuted = o.optBoolean("me_muted"),
            song = o.optJSONObject("song")?.let { try { it.toSong() } catch (_: Exception) { null } },
            positionMs = o.optLong("position_ms"), playing = o.optBoolean("playing"),
            elapsedMs = o.optLong("elapsed_ms"), seq = o.optLong("seq"),
            members = arr("members").map { RoomMember(it.optString("id"), it.optString("name"), it.s("avatar"), it.optBoolean("muted"), it.optBoolean("online")) },
            queue = arr("queue").mapNotNull { q -> q.optJSONObject("song")?.let { s -> try { RoomQueueItem(q.optLong("id"), s.toSong(), q.optString("by")) } catch (_: Exception) { null } } },
            requests = arr("requests").mapNotNull { q -> q.optJSONObject("song")?.let { s -> try { RoomRequest(q.optLong("id"), q.optString("user_id"), q.optString("name"), s.toSong()) } catch (_: Exception) { null } } },
            messages = arr("messages").map { RoomMsg(it.optLong("id"), it.optString("user_id"), it.optString("name"), it.optString("body")) }
        )
    }

    suspend fun state(room: String): Res<RoomState> {
        val r = SocialApi.rpc("room_state", JSONObject().put("p_room", room))
        val text = r.value ?: return Res(null, r.error ?: "Gagal memuat room")
        return try { Res(parse(JSONObject(text))) } catch (_: Exception) { Res(null, "Respons tidak dikenali") }
    }

    suspend fun create(name: String): Res<String> {
        val r = SocialApi.rpc("room_create", JSONObject().put("p_name", name))
        val v = r.value?.trim()?.trim('"')
        return if (v != null) Res(v) else Res(null, r.error ?: "Gagal membuat room")
    }

    suspend fun invites(): List<RoomInvite> {
        val text = SocialApi.rpc("room_my_invites").value ?: return emptyList()
        return try {
            val a = JSONArray(text)
            (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map {
                RoomInvite(it.optString("room_id"), it.optString("name"), it.optString("owner_name"), it.s("owner_avatar"), it.optInt("members"))
            }
        } catch (_: Exception) { emptyList() }
    }

    suspend fun invite(room: String, user: String) = SocialApi.rpcDo("room_invite", JSONObject().put("p_room", room).put("p_user", user))
    suspend fun join(room: String) = SocialApi.rpcDo("room_join", JSONObject().put("p_room", room))
    suspend fun decline(room: String) = SocialApi.rpcDo("room_decline", JSONObject().put("p_room", room))
    suspend fun leave(room: String) = SocialApi.rpcDo("room_leave", JSONObject().put("p_room", room))
    suspend fun close(room: String) = SocialApi.rpcDo("room_close", JSONObject().put("p_room", room))
    suspend fun kick(room: String, user: String) = SocialApi.rpcDo("room_kick", JSONObject().put("p_room", room).put("p_user", user))

    suspend fun setPlayback(room: String, song: SearchItem?, positionMs: Long, playing: Boolean) = SocialApi.rpcDo(
        "room_set_playback",
        JSONObject().put("p_room", room).put("p_song", song?.toJson() ?: JSONObject.NULL).put("p_position_ms", positionMs).put("p_playing", playing)
    )

    suspend fun queueAdd(room: String, song: SearchItem) = SocialApi.rpcDo("room_queue_add", JSONObject().put("p_room", room).put("p_song", song.toJson()))
    suspend fun queueRemove(room: String, id: Long) = SocialApi.rpcDo("room_queue_remove", JSONObject().put("p_room", room).put("p_id", id))

    suspend fun queuePop(room: String): SearchItem? {
        val t = SocialApi.rpc("room_queue_pop", JSONObject().put("p_room", room)).value?.trim() ?: return null
        if (t == "null" || t.isEmpty()) return null
        return try { JSONObject(t).toSong() } catch (_: Exception) { null }
    }

    suspend fun request(room: String, song: SearchItem) = SocialApi.rpcDo("room_request", JSONObject().put("p_room", room).put("p_song", song.toJson()))
    suspend fun resolve(room: String, id: Long, accept: Boolean) =
        SocialApi.rpcDo("room_request_resolve", JSONObject().put("p_room", room).put("p_id", id).put("p_accept", accept))
    suspend fun muteAll(room: String, on: Boolean) = SocialApi.rpcDo("room_mute_all", JSONObject().put("p_room", room).put("p_on", on))
    suspend fun muteMember(room: String, user: String, on: Boolean) =
        SocialApi.rpcDo("room_mute_member", JSONObject().put("p_room", room).put("p_user", user).put("p_on", on))
    suspend fun send(room: String, body: String) = SocialApi.rpcDo("room_send", JSONObject().put("p_room", room).put("p_body", body))
}
