package com.jimz.jimztune.data.stats

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Kepribadian dengar: ditentukan dari pola dengar setahun. */
class Persona(val name: String, val tagline: String, val traits: List<String>)

class RewindData(
    val year: Int,
    val from: LocalDate,
    val to: LocalDate,
    val totalSec: Int,
    val activeDays: Int,
    val elapsedDays: Int,
    val uniqueSongs: Int,
    val uniqueArtists: Int,
    val songs: List<SongStat>,
    val artists: List<ArtistStat>,
    val monthSec: IntArray,
    val weekdaySec: IntArray,
    val byDay: Map<String, Int>,
    val bestRun: Int,
    val busiestDay: LocalDate?,
    val busiestSec: Int,
    val topArtistShare: Int,
    val persona: Persona
) {
    val minutes: Int get() = totalSec / 60
    val isEmpty: Boolean get() = songs.isEmpty() || totalSec < 600
    val peakMonth: Int get() = monthSec.indices.maxByOrNull { monthSec[it] } ?: 0
    val peakWeekday: Int get() = weekdaySec.indices.maxByOrNull { weekdaySec[it] } ?: 0
}

/**
 * Rewind tahunan. Datanya selalu dihitung dari tanggal 1 Januari tahun berjalan, jadi tepat pukul 00.00 tanggal 1 Januari
 * semua hitungan otomatis mulai dari nol lagi (tahun sebelumnya tetap ada di arsip). Kartu Rewind di Beranda baru
 * muncul mulai tanggal yang diatur user, dan jam [today] dihidupkan ulang tiap lewat tengah malam.
 */
object Rewind {
    private const val PREFS = "jimztune_rewind"
    private lateinit var appContext: Context

    var enabled by mutableStateOf(true); private set
    var startMonth by mutableIntStateOf(12); private set
    var startDay by mutableIntStateOf(1); private set
    /** Dibaca layar supaya ikut berubah saat tahun berganti. */
    var today by mutableStateOf(LocalDate.now()); private set

    fun init(context: Context) {
        appContext = context.applicationContext
        val p = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        enabled = p.getBoolean("on", true)
        startMonth = p.getInt("m", 12).coerceIn(1, 12)
        startDay = p.getInt("d", 1).coerceIn(1, 31)
        today = LocalDate.now()
        scheduleNotification()
    }

    fun updateEnabled(v: Boolean) { enabled = v; save(); scheduleNotification() }
    fun setDate(month: Int, day: Int) {
        startMonth = month.coerceIn(1, 12)
        startDay = day.coerceIn(1, maxDay(startMonth))
        save()
        scheduleNotification()
    }

    private fun save() {
        if (!::appContext.isInitialized) return
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("on", enabled).putInt("m", startMonth).putInt("d", startDay).apply()
    }

    fun maxDay(month: Int): Int = java.time.YearMonth.of(2027, month).lengthOfMonth() // tahun bukan kabisat: aman tiap tahun


    // ------------------------------------------------------------ popup dan notifikasi

    /** Diset true oleh notifikasi yang diketuk, atau tombol uji owner: layar utama langsung menampilkan popup. */
    var arrivalRequest by mutableStateOf(false)
    /** Posisi tombol Rewind di layar (koordinat jendela), diisi oleh tombolnya; null bila tombol tidak terlihat. */
    var buttonRect by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)
    /** Sorotan penunjuk tombol sedang diminta tampil. */
    var pointerOn by mutableStateOf(false)

    private fun prefs() = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Popup "Rewind telah tiba" belum ditampilkan untuk tahun ini. */
    fun popupDue(): Boolean = unlocked && prefs().getInt("popup_year", 0) != year
    fun markPopupShown() { if (::appContext.isInitialized) prefs().edit().putInt("popup_year", year).apply() }

    fun notifyDue(): Boolean = unlocked && prefs().getInt("notif_year", 0) != year
    fun markNotified() { if (::appContext.isInitialized) prefs().edit().putInt("notif_year", year).apply() }

    /** Jadwalkan notifikasi pada pukul 09.00 di tanggal muncul (WorkManager, tetap jalan walau app ditutup atau HP restart). */
    fun scheduleNotification() {
        if (!::appContext.isInitialized) return
        try {
            val wm = androidx.work.WorkManager.getInstance(appContext)
            // Jadwal tanggal tidak dipakai lagi: rilis dikendalikan owner. Pekerjaan lama dibatalkan.
            if (true) { wm.cancelUniqueWork("rewind_notify"); return }
            val now = LocalDateTime.now()
            var target = LocalDate.of(now.year, startMonth, startDay.coerceAtMost(maxDay(startMonth))).atTime(9, 0)
            if (!now.isBefore(target)) target = LocalDate.of(now.year + 1, startMonth, startDay.coerceAtMost(maxDay(startMonth))).atTime(9, 0)
            val delayMs = ChronoUnit.MILLIS.between(now, target).coerceAtLeast(1_000L)
            val req = androidx.work.OneTimeWorkRequestBuilder<com.jimz.jimztune.util.RewindWorker>()
                .setInitialDelay(delayMs, java.util.concurrent.TimeUnit.MILLISECONDS)
                .build()
            wm.enqueueUniqueWork("rewind_notify", androidx.work.ExistingWorkPolicy.REPLACE, req)
        } catch (_: Exception) {
        }
    }

    val year: Int get() = today.year

    /** Tanggal Rewind tahun ini terbuka. */
    val unlockDate: LocalDate get() = LocalDate.of(year, startMonth, startDay.coerceAtMost(maxDay(startMonth)))

    /** Rewind terbuka hanya setelah OWNER merilisnya (saklar "rewind" di server); pengguna biasa tidak mengatur tanggal. */
    val unlocked: Boolean get() = com.jimz.jimztune.AppGraph.remote.rewindReleased

    fun daysToUnlock(): Int = ChronoUnit.DAYS.between(today, unlockDate).toInt().coerceAtLeast(0)

    /** Panggil dari komposisi paling atas: menyegarkan [today] tepat sesudah tengah malam (termasuk malam tahun baru). */
    suspend fun clockLoop() {
        while (true) {
            today = LocalDate.now()
            val next = LocalDateTime.now().toLocalDate().plusDays(1).atStartOfDay()
            val ms = ChronoUnit.MILLIS.between(LocalDateTime.now(), next) + 300
            kotlinx.coroutines.delay(ms.coerceIn(1_000L, 3_600_000L))
        }
    }

    fun load(year: Int): RewindData {
        val now = LocalDate.now()
        val from = LocalDate.of(year, 1, 1)
        val to = if (year >= now.year) now else LocalDate.of(year, 12, 31)
        val songsAll = PlayLog.topSongs(from, to, 100000).map { it.copy(artist = RealArtist.clean(it.artist).orEmpty()) }
        // Gabungkan "X - Topic" dengan "X", dan buang kanal yang bukan artis.
        val artistsAll = PlayLog.topArtists(from, to, 100000)
            .mapNotNull { a -> RealArtist.clean(a.name)?.let { n -> Triple(n, a.seconds, a.plays) } }
            .groupBy { it.first.lowercase() }
            .map { (_, v) -> ArtistStat(v.first().first, v.sumOf { it.second }, v.sumOf { it.third }) }
            .sortedByDescending { it.seconds }
        val byDay = PlayLog.secondsByDay(from, to)
        val total = PlayLog.totalSeconds(from, to)
        val active = PlayLog.activeDays(from, to)
        val month = IntArray(12); val wd = IntArray(7)
        byDay.forEach { (k, s) ->
            val d = LocalDate.parse(k)
            month[d.monthValue - 1] += s
            wd[d.dayOfWeek.value - 1] += s
        }
        var best = 0; var run = 0; var prev: LocalDate? = null
        byDay.filterValues { it >= 60 }.keys.sorted().forEach { k ->
            val d = LocalDate.parse(k)
            run = if (prev != null && prev!!.plusDays(1) == d) run + 1 else 1
            best = maxOf(best, run); prev = d
        }
        val busy = byDay.maxByOrNull { it.value }
        val elapsed = (ChronoUnit.DAYS.between(from, to).toInt() + 1).coerceAtLeast(1)
        val share = if (total > 0 && artistsAll.isNotEmpty()) artistsAll.first().seconds * 100 / total else 0
        val avgActive = if (active > 0) total / 60 / active else 0
        val persona = when {
            share >= 35 -> Persona("Si Setia", "Satu artis memegang hatimu hampir sepanjang tahun.", listOf("Loyal", "Tahu apa yang kamu suka", "Sulit move on"))
            artistsAll.size >= 120 -> Persona("Sang Penjelajah", "Selera luas, kamu selalu mencari suara baru.", listOf("Penasaran", "Terbuka", "Playlist tak ada habisnya"))
            avgActive >= 120 -> Persona("Maraton Nada", "Sekali putar, berjam-jam. Musik adalah latar hidupmu.", listOf("Tahan lama", "Fokus", "Headphone jadi bagian tubuh"))
            active * 100 / elapsed >= 70 -> Persona("Si Konsisten", "Hampir tiap hari ada lagu yang menemanimu.", listOf("Rutin", "Disiplin", "Musik = kebiasaan"))
            songsAll.isNotEmpty() && songsAll.first().plays >= 60 -> Persona("Pecinta Repeat", "Satu lagu bisa kamu ulang sampai hafal tiap napasnya.", listOf("Mendalam", "Setia pada lagu", "Tombol ulang rusak"))
            else -> Persona("Penikmat Santai", "Mendengarkan sesuai suasana, tanpa terburu-buru.", listOf("Santai", "Mengikuti mood", "Bebas"))
        }
        return RewindData(
            year, from, to, total, active, elapsed, songsAll.size, artistsAll.size,
            songsAll.take(5), artistsAll.take(5), month, wd, byDay, best,
            busy?.let { LocalDate.parse(it.key) }, busy?.value ?: 0, share, persona
        )
    }
}
