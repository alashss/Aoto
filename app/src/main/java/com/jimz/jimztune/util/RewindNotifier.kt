package com.jimz.jimztune.util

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
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.jimz.jimztune.MainActivity
import com.jimz.jimztune.data.stats.Rewind

/** Notifikasi "Rewind telah tiba". Diketuk: app terbuka dan popup Rewind langsung tampil. */
object RewindNotifier {
    const val EXTRA_OPEN = "open_rewind"
    private const val CHANNEL = "rewind"

    fun post(context: Context) {
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.createNotificationChannel(NotificationChannel(CHANNEL, "Aoto Rewind", NotificationManager.IMPORTANCE_HIGH))
            }
            val open = PendingIntent.getActivity(
                app, 7,
                Intent(app, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(EXTRA_OPEN, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val year = java.time.LocalDate.now().year
            val text = "Rangkuman musikmu setahun sudah siap. Mau lihat sekarang?"
            val n = NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(com.jimz.jimztune.R.drawable.ic_stat_aoto)
                .setContentTitle("Aoto Rewind $year telah tiba")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            NotificationManagerCompat.from(app).notify(7001, n)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }
}

/** Jalan sekali pada tanggal Rewind terbuka (pukul 09.00), lalu menjadwalkan tahun berikutnya. */
class RewindWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        try {
            Rewind.init(applicationContext)
            if (Rewind.notifyDue()) {
                RewindNotifier.post(applicationContext)
                Rewind.markNotified()
            }
            Rewind.scheduleNotification()
        } catch (_: Exception) {
        }
        return Result.success()
    }
}
