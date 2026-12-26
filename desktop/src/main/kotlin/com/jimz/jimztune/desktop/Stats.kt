package com.jimz.jimztune.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import kotlin.math.sqrt

data class SongStat(val id: String, val title: String, val artist: String, val art: String?, val seconds: Int, val plays: Int) {
    fun toSong() = Song(id, title, artist, art ?: "https://i.ytimg.com/vi/$id/mqdefault.jpg", 0)
}
data class ArtistStat(val name: String, val seconds: Int, val plays: Int)

/** Catatan dengar per hari per lagu (detik dan jumlah putar), format sama dengan Android supaya bisa disinkron. */
object PlayLog {
    private class Meta(val title: String, val artist: String, val art: String?)
    private val days = HashMap<String, HashMap<String, IntArray>>()
    private val metas = HashMap<String, Meta>()
    private val file = File(System.getProperty("user.home"), ".aoto/playlog.json")
    private var lastSave = 0L
    var version by mutableIntStateOf(0); private set

    init {
        try {
            if (file.exists()) {
                val root = JSONObject(file.readText())
                root.optJSONObject("meta")?.let { m -> m.keys().forEach { id -> val o = m.getJSONObject(id); metas[id] = Meta(o.optString("t"), o.optString("a"), o.optString("i").ifBlank { null }) } }
                root.optJSONObject("days")?.let { d -> d.keys().forEach { day ->
                    val o = d.getJSONObject(day); val map = HashMap<String, IntArray>()
                    o.keys().forEach { id -> val a = o.getJSONArray(id); map[id] = intArrayOf(a.optInt(0), a.optInt(1)) }
                    days[day] = map
                } }
            }
        } catch (_: Exception) { days.clear(); metas.clear() }
    }

    @Synchronized
    fun save() {
        try {
            val m = JSONObject(); metas.forEach { (id, v) -> m.put(id, JSONObject().put("t", v.title).put("a", v.artist).put("i", v.art.orEmpty())) }
            val d = JSONObject(); days.forEach { (day, map) -> val o = JSONObject(); map.forEach { (id, v) -> o.put(id, JSONArray().put(v[0]).put(v[1])) }; d.put(day, o) }
            file.parentFile?.mkdirs(); file.writeText(JSONObject().put("meta", m).put("days", d).toString()); lastSave = System.currentTimeMillis()
        } catch (_: Exception) { }
    }

    @Synchronized
    fun record(s: Song, seconds: Int, newPlay: Boolean) {
        if (s.id.isBlank() || (seconds <= 0 && !newPlay)) return
        val e = days.getOrPut(LocalDate.now().toString()) { HashMap() }.getOrPut(s.id) { IntArray(2) }
        e[0] += seconds; if (newPlay) e[1] += 1
        metas[s.id] = Meta(s.title, s.artist, s.thumb)
        version++
        if (System.currentTimeMillis() - lastSave > 20_000) save()
    }

    @Synchronized
    fun exportDays(daysBack: Int?): JSONObject {
        val limit = if (daysBack == null) "" else LocalDate.now().minusDays(daysBack.toLong()).toString()
        val out = JSONObject()
        days.forEach { (day, map) ->
            if (day < limit) return@forEach
            val o = JSONObject()
            map.forEach { (id, v) ->
                if (v[0] <= 0 && v[1] <= 0) return@forEach
                val m = metas[id]
                o.put(id, JSONObject().put("s", v[0]).put("p", v[1]).put("t", m?.title.orEmpty()).put("a", m?.artist.orEmpty()).put("i", m?.art.orEmpty()))
            }
            if (o.length() > 0) out.put(day, o)
        }
        return out
    }

    /** Gabungkan data cloud: nilai terbesar per lagu per hari (aman diulang). */
    @Synchronized
    fun mergeFrom(cloud: JSONObject?) {
        if (cloud == null || cloud.length() == 0) return
        val keep = LocalDate.now().minusDays(800).toString()
        cloud.keys().forEach { day ->
            if (day < keep) return@forEach
            val o = cloud.optJSONObject(day) ?: return@forEach
            val map = days.getOrPut(day) { HashMap() }
            o.keys().forEach { id ->
                val v = o.optJSONObject(id) ?: return@forEach
                val e = map.getOrPut(id) { IntArray(2) }
                e[0] = maxOf(e[0], v.optInt("s")); e[1] = maxOf(e[1], v.optInt("p"))
                val t = v.optString("t")
                if (t.isNotBlank() && metas[id] == null) metas[id] = Meta(t, v.optString("a"), v.optString("i").ifBlank { null })
            }
        }
        version++; save()
    }

    @Synchronized fun clear() { days.clear(); metas.clear(); version++; try { file.delete() } catch (_: Exception) { } }

    @Synchronized fun secondsOn(d: LocalDate): Int = days[d.toString()]?.values?.sumOf { it[0] } ?: 0
    @Synchronized fun listenedDays(): Set<String> = days.filter { e -> e.value.values.sumOf { it[0] } > 0 }.keys.toSet()
    private fun inRange(from: LocalDate, to: LocalDate) = days.filter { it.key >= from.toString() && it.key <= to.toString() }
    @Synchronized fun totalSeconds(from: LocalDate, to: LocalDate): Int = inRange(from, to).values.sumOf { m -> m.values.sumOf { it[0] } }
    @Synchronized fun activeDays(from: LocalDate, to: LocalDate): Int = inRange(from, to).count { e -> e.value.values.sumOf { it[0] } >= 60 }
    @Synchronized fun secondsByDay(from: LocalDate, to: LocalDate): Map<String, Int> = inRange(from, to).mapValues { e -> e.value.values.sumOf { it[0] } }

    @Synchronized
    fun topSongs(from: LocalDate, to: LocalDate, n: Int): List<SongStat> {
        val agg = HashMap<String, IntArray>()
        inRange(from, to).values.forEach { m -> m.forEach { (id, v) -> val a = agg.getOrPut(id) { IntArray(2) }; a[0] += v[0]; a[1] += v[1] } }
        return agg.entries.sortedWith(compareByDescending<Map.Entry<String, IntArray>> { it.value[1] }.thenByDescending { it.value[0] }).take(n).map { (id, v) ->
            val m = metas[id]; SongStat(id, m?.title ?: id, m?.artist.orEmpty(), m?.art, v[0], v[1])
        }
    }

    @Synchronized
    fun topArtists(from: LocalDate, to: LocalDate, n: Int): List<ArtistStat> {
        val agg = HashMap<String, IntArray>()
        inRange(from, to).values.forEach { m -> m.forEach { (id, v) ->
            val name = metas[id]?.artist?.takeIf { it.isNotBlank() } ?: return@forEach
            val a = agg.getOrPut(name) { IntArray(2) }; a[0] += v[0]; a[1] += v[1]
        } }
        return agg.entries.sortedByDescending { it.value[0] }.take(n).map { ArtistStat(it.key, it.value[0], it.value[1]) }
    }
}

data class StreakInfo(val current: Int, val best: Int, val listenedToday: Boolean, val week: Int, val todaySeconds: Int, val hoursLeft: Int, val tier: String, val emoji: String)

object Streak {
    private const val MIN_SECONDS = 60
    @Volatile var recovered: Set<String> = emptySet()
    @Volatile var enabled: Boolean = true

    private fun qualifies(d: LocalDate) = PlayLog.secondsOn(d) >= MIN_SECONDS || d.toString() in recovered

    fun tier(n: Int): Pair<String, String> = when {
        n >= 100 -> "Api biru" to "🔵🔥"
        n >= 30 -> "Berkobar" to "🔥"
        n >= 14 -> "Besar" to "🔥"
        n >= 7 -> "Menyala" to "🔥"
        n >= 3 -> "Kecil" to "🔥"
        n >= 1 -> "Bara" to "✨"
        else -> "Padam" to "🕯️"
    }

    fun info(): StreakInfo {
        @Suppress("UNUSED_VARIABLE") val v = PlayLog.version
        val today = LocalDate.now()
        val listenedToday = qualifies(today)
        var d = if (listenedToday) today else today.minusDays(1)
        var n = 0
        while (qualifies(d)) { n++; d = d.minusDays(1) }
        val all = (PlayLog.listenedDays() + recovered).mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.filter { qualifies(it) }.sorted()
        var best = 0; var run = 0; var prev: LocalDate? = null
        for (x in all) { run = if (prev != null && prev.plusDays(1) == x) run + 1 else 1; best = maxOf(best, run); prev = x }
        best = maxOf(best, n)
        val now = java.time.LocalDateTime.now()
        val hoursLeft = java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).toHours().toInt()
        val week = (0..6).count { qualifies(today.minusDays(it.toLong())) }
        val (name, emoji) = tier(n)
        return StreakInfo(n, best, listenedToday, week, PlayLog.secondsOn(today), hoursLeft, name, emoji)
    }
}

object ListenLevel {
    private const val UNIT = 1800.0
    fun level(total: Long): Int = 1 + sqrt(total.coerceAtLeast(0) / UNIT).toInt()
    fun progress(total: Long): Float {
        val l = level(total); val from = UNIT * (l - 1) * (l - 1); val to = UNIT * l * l
        return (((total - from) / (to - from)).toFloat()).coerceIn(0f, 1f)
    }
}

fun fmtListen(sec: Long): String {
    val m = sec / 60
    return when { sec < 60 -> "<1m"; m < 60 -> "${m}m"; else -> "${m / 60}j ${m % 60}m" }
}

/** Menghitung lama mendengar saat musik benar-benar diputar, mengirimnya ke server, dan menyinkronkan catatan harian. */
object Listen {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val flushLock = Mutex()
    private val syncLock = Mutex()
    private var started = false
    private var server = 0L
    private var pending = 0L
    private var statsDirty = true
    private var since: String? = null
    private var statsOwner: String? = null
    var total by mutableLongStateOf(0L); private set

    @Synchronized
    fun start() {
        if (started) return
        started = true
        scope.launch {
            var sinceFlush = 0; var sinceSync = 0
            while (true) {
                delay(1000)
                val s = Engine.current
                if (Engine.playing && s != null) {
                    PlayLog.record(s, 1, false)
                    if (Auth.loggedIn) { pending++; total = server + pending; sinceFlush++; statsDirty = true }
                }
                if (Auth.loggedIn) {
                    sinceSync++
                    if (sinceFlush >= 45) { sinceFlush = 0; flush() }
                    if (sinceSync >= 60) { sinceSync = 0; syncStats() }
                }
            }
        }
    }

    fun newPlay(s: Song) { PlayLog.record(s, 0, true); statsDirty = true }

    suspend fun flush() {
        if (!Auth.loggedIn || pending <= 0) return
        flushLock.withLock {
            val token = Auth.validToken() ?: return
            val send = pending.coerceAtMost(3600L); if (send <= 0) return
            val r = Cloud.json("POST", "/rest/v1/rpc/add_listen", JSONObject().put("p_seconds", send.toInt()).toString(), token)
            if (r.ok) { pending = (pending - send).coerceAtLeast(0); r.body.trim().toLongOrNull()?.let { server = it }; total = server + pending }
        }
    }

    /** Dipanggil saat login dan saat tombol Sinkron ditekan. */
    suspend fun refresh() {
        if (!Auth.loggedIn) return
        flush()
        val token = Auth.validToken() ?: return
        val r = Cloud.json("POST", "/rest/v1/rpc/my_listen_total", "{}", token)
        r.body.trim().toLongOrNull()?.takeIf { r.ok }?.let { server = it; total = server + pending }
        syncStats()
    }

    suspend fun syncStats() {
        val ses = Auth.session ?: return
        syncLock.withLock {
            val token = Auth.validToken() ?: return
            val first = statsOwner != ses.userId
            if (!first && !statsDirty) return
            statsDirty = false
            try {
                val payload = PlayLog.exportDays(if (first) null else 21)
                val keys = payload.keys().asSequence().toList().sorted()
                val chunks = keys.chunked(60)
                for (i in 0 until chunks.size - 1) {
                    val part = JSONObject().also { o -> chunks[i].forEach { k -> o.put(k, payload.get(k)) } }
                    val r = Cloud.json("POST", "/rest/v1/rpc/sync_listening", JSONObject().put("p_days", part).put("p_pull", false).toString(), token)
                    if (r.code == 404) return
                    if (!r.ok) { statsDirty = true; return }
                }
                val last = JSONObject().also { o -> chunks.lastOrNull()?.forEach { k -> o.put(k, payload.get(k)) } }
                val body = JSONObject().put("p_days", last).put("p_recovered", JSONArray(Streak.recovered.toList()))
                    .put("p_enabled", Streak.enabled).put("p_pull", true)
                since?.let { body.put("p_since", it) }
                val r = Cloud.json("POST", "/rest/v1/rpc/sync_listening", body.toString(), token)
                if (r.code == 404) return
                if (!r.ok) { statsDirty = true; return }
                val o = JSONObject(r.body)
                PlayLog.mergeFrom(o.optJSONObject("days"))
                o.optJSONArray("recovered")?.let { a -> Streak.recovered = Streak.recovered + (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }
                if (o.has("enabled")) Streak.enabled = o.optBoolean("enabled", true)
                val st = o.optString("server_time")
                since = runCatching { java.time.OffsetDateTime.parse(st).minusSeconds(15).toString() }.getOrNull() ?: since
                statsOwner = ses.userId
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                statsDirty = true
            }
        }
    }

    fun clear() { server = 0; pending = 0; total = 0; since = null; statsOwner = null; statsDirty = true; Streak.recovered = emptySet() }
}
