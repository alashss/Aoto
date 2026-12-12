package com.jimz.jimztune.data.download

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Notifikasi progres unduhan: satu notifikasi tetap yang naik tiap 1% (dibatasi agar sistem tidak menolak karena terlalu sering),
 * lalu berganti menjadi "selesai" bila semua unduhan beres.
 */
class DownloadNotifier(context: Context) {
    private val app = context.applicationContext
    private var lastPercent = -1
    private var lastAt = 0L

    private fun allowed(): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = app.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(NotificationChannel(CHANNEL, "Unduhan", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        }
    }

    private fun open(): PendingIntent? {
        val i = app.packageManager.getLaunchIntentForPackage(app.packageName) ?: return null
        return PendingIntent.getActivity(app, 0, i.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /** [percent] 0..100 untuk lagu yang sedang berjalan, [remaining] = sisa lagu termasuk yang berjalan. */
    fun progress(title: String, percent: Int, remaining: Int) {
        if (!allowed()) return
        val now = System.currentTimeMillis()
        if (percent == lastPercent || (percent < 100 && now - lastAt < 200)) return
        lastPercent = percent; lastAt = now
        try {
            ensureChannel()
            val n = NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(com.jimz.jimztune.R.drawable.ic_stat_aoto)
                .setContentTitle(if (remaining > 1) "Mengunduh $remaining lagu" else "Mengunduh lagu")
                .setContentText("$title • $percent%")
                .setProgress(100, percent.coerceIn(0, 100), false)
                .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setContentIntent(open())
                .build()
            NotificationManagerCompat.from(app).notify(ID, n)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun finished(count: Int, failed: Int) {
        lastPercent = -1
        if (!allowed()) return
        try {
            ensureChannel()
            val text = if (failed > 0) "$count lagu selesai, $failed gagal" else "$count lagu siap diputar offline"
            val n = NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(com.jimz.jimztune.R.drawable.ic_stat_aoto)
                .setContentTitle("Unduhan selesai").setContentText(text)
                .setAutoCancel(true).setSilent(true).setContentIntent(open())
                .build()
            NotificationManagerCompat.from(app).notify(ID, n)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun clear() {
        lastPercent = -1
        try { NotificationManagerCompat.from(app).cancel(ID) } catch (_: Exception) {}
    }

    private companion object {
        const val CHANNEL = "downloads"
        const val ID = 7301
    }
}
