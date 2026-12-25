package com.jimz.jimztune.desktop

import org.json.JSONArray
import org.json.JSONObject

class R<T>(val value: T?, val error: String? = null)

data class Friend(
    val userId: String, val name: String, val username: String?, val avatar: String?, val online: Boolean?,
    val playing: String?, val note: String?, val lastBody: String?, val lastMine: Boolean, val unread: Int
)
data class Person(val requestId: Long, val userId: String, val name: String, val username: String?, val avatar: String?)
class Requests(val incoming: List<Person>, val outgoing: List<Person>)
data class Found(val userId: String, val name: String, val username: String?, val avatar: String?, val relation: String)
data class Dm(val id: Long, val mine: Boolean, val body: String, val createdAt: String, val read: Boolean)
data class ChatMsg(val id: Long, val userId: String, val name: String, val avatar: String?, val body: String, val createdAt: String, val owner: Boolean)
class ChatSnap(val messages: List<ChatMsg>, val pinned: String?, val enabled: Boolean, val slow: Int, val maxLen: Int, val muted: Boolean)

/** Teman, chat teman (DM), dan chat global. Memanggil fungsi server (RPC) yang sama dengan app Android. */
object Social {
    private suspend fun rpc(name: String, body: JSONObject = JSONObject()): R<String> {
        val token = Auth.validToken() ?: return R(null, "Masuk dulu untuk memakai fitur ini")
        val r = Cloud.json("POST", "/rest/v1/rpc/$name", body.toString(), token)
        return if (r.ok) R(r.body.ifBlank { "null" }) else R(null, Cloud.errorText(r))
    }

    private suspend fun rpcDo(name: String, body: JSONObject = JSONObject()): String? = rpc(name, body).error

    private fun JSONObject.s(k: String): String? = if (isNull(k)) null else optString(k).ifEmpty { null }
    private fun JSONArray?.objs(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

    private fun <T> R<String>.parse(f: (String) -> T): R<T> {
        val v = value ?: return R(null, error)
        return try { R(f(v)) } catch (e: Exception) { R(null, "Respons server tidak dikenali") }
    }

    suspend fun friends(): R<List<Friend>> = rpc("friend_list").parse { t ->
        JSONArray(t).objs().map {
            val p = it.optJSONObject("playing")
            Friend(
                it.optString("user_id"), it.optString("name"), it.s("username"), it.s("avatar"),
                if (it.isNull("online")) null else it.optBoolean("online"),
                p?.let { x -> listOf(x.optString("title"), x.optString("artist")).filter { y -> y.isNotBlank() }.joinToString(" - ") }?.ifEmpty { null },
                it.s("note"), it.s("last_body"), it.optBoolean("last_mine"), it.optInt("unread")
            )
        }
    }

    private fun people(a: JSONArray?) = a.objs().map { Person(it.optLong("id"), it.optString("user_id"), it.optString("name"), it.s("username"), it.s("avatar")) }

    suspend fun requests(): R<Requests> = rpc("friend_requests").parse { t ->
        val o = JSONObject(t); Requests(people(o.optJSONArray("incoming")), people(o.optJSONArray("outgoing")))
    }

    suspend fun search(q: String): R<List<Found>> = rpc("user_search", JSONObject().put("p_q", q)).parse { t ->
        JSONArray(t).objs().map { Found(it.optString("user_id"), it.optString("name"), it.s("username"), it.s("avatar"), it.optString("relation", "none")) }
    }

    suspend fun requestFriend(userId: String): R<String> = rpc("friend_request", JSONObject().put("p_user", userId)).parse { it.trim().trim('"') }
    suspend fun respond(requestId: Long, accept: Boolean): String? = rpcDo("friend_respond", JSONObject().put("p_id", requestId).put("p_accept", accept))
    suspend fun removeFriend(userId: String): String? = rpcDo("friend_remove", JSONObject().put("p_user", userId))

    suspend fun dmThread(userId: String): R<List<Dm>> = rpc("dm_thread", JSONObject().put("p_with", userId).put("p_limit", 100)).parse { t ->
        JSONArray(t).objs().map { Dm(it.optLong("id"), it.optBoolean("mine"), it.optString("body"), it.optString("created_at"), it.optBoolean("read")) }.sortedBy { it.id }
    }

    suspend fun dmSend(userId: String, body: String): String? = rpcDo("dm_send", JSONObject().put("p_to", userId).put("p_body", body))
    suspend fun dmMarkRead(userId: String) { rpc("dm_mark_read", JSONObject().put("p_with", userId)) }

    suspend fun chat(): R<ChatSnap> = rpc("chat_global_list", JSONObject().put("p_limit", 60)).parse { t ->
        val o = JSONObject(t)
        val info = o.optJSONObject("info")
        val pin = o.optJSONObject("pinned")
        ChatSnap(
            o.optJSONArray("messages").objs().map {
                ChatMsg(it.optLong("id"), it.optString("user_id"), it.optString("name"), it.s("avatar"), it.optString("body"), it.optString("created_at"), it.optBoolean("owner"))
            }.sortedBy { it.id },
            pin?.let { "${it.optString("name")}: ${it.optString("body")}" },
            info?.optBoolean("enabled", true) ?: true, info?.optInt("slow") ?: 0, info?.optInt("max_len", 300) ?: 300, info?.optBoolean("muted") ?: false
        )
    }

    suspend fun chatSend(body: String): String? = rpcDo("chat_global_send", JSONObject().put("p_body", body))
}
