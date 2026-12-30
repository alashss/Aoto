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
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.MainActivity
import com.jimz.jimztune.data.social.SocialApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * Notifikasi pesan teman. Dicek tiap ±8 detik selama proses aplikasi hidup (mis. musik berjalan di latar) dan tiap
 * ±15 menit oleh [ChatCheckWorker] walau aplikasi sudah ditutup. Notifikasi tidak muncul saat aplikasi sedang terlihat
 * (di sana sudah ada lencana), dan tiap pesan hanya dinotifikasi sekali.
 */
object ChatNotifier {
    private const val CHANNEL = "chat_messages"
    const val EXTRA_USER = "open_dm_user"
    const val EXTRA_NAME = "open_dm_name"
    const val EXTRA_LAST = "dm_last_text"
    const val EXTRA_AVATAR = "dm_avatar"
    private var job: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun startLoop() {
        if (job?.isActive == true) return
        job = scope.launch {
            while (isActive) {
                try { check(AppGraph.appContext) } catch (_: Exception) { }
                try { PushRegistrar.ensure(AppGraph.appContext) } catch (_: Throwable) { }
                delay(8_000)
            }
        }
    }

    private val lock = kotlinx.coroutines.sync.Mutex()

    suspend fun check(context: Context) = lock.withLock {
        checkLocked(context)
    }

    private suspend fun checkLocked(context: Context) {
        val app = context.applicationContext
        if (!AppGraph.auth.isLoggedIn) return
        val rows = SocialApi.friends().value ?: return
        if (rows.any { it.unread > 0 }) try { SocialApi.dmMarkDelivered() } catch (_: Exception) { }
        val prefs = app.getSharedPreferences("chat_notified", Context.MODE_PRIVATE)
        val seeded = prefs.getBoolean("seeded", false)
        val ed = prefs.edit()
        for (r in rows) {
            val at = r.lastAt ?: continue
            if (r.unread <= 0 || r.lastMine) continue
            if (prefs.getString("u_" + r.userId, null) == at) continue
            ed.putString("u_" + r.userId, at)
            if (seeded && !AppGraph.appVisible) show(app, r.userId, r.name, r.avatar, preview(r.lastBody.orEmpty()), r.unread)
        }
        ed.putBoolean("seeded", true).apply()
    }

    /** Teks pratinjau tanpa penanda kutipan / balasan. */
    private fun preview(b: String): String {
        if (b.startsWith("💬 “") || b.startsWith("↩ “")) {
            val reply = b.substringAfter("”‖", "").substringAfter("‖", "").trim()
            val head = if (b.startsWith("💬")) "Membalas catatan: " else ""
            if (reply.isNotBlank()) return head + reply
            return b.substringAfter("”", "").trim().ifBlank { "Pesan baru" }
        }
        return com.jimz.jimztune.ui.social.richPreview(b).ifBlank { "Pesan baru" }
    }

    /** Dari push FCM. */
    suspend fun showPush(app: Context, userId: String, name: String, avatar: String?, text: String) = show(app, userId, name, avatar, text, 1)

    private val avatarCache = HashMap<String, android.graphics.Bitmap>()

    /** Foto profil bulat untuk notifikasi; kalau gagal dimuat, lingkaran berwarna dengan huruf depan nama. */
    private suspend fun avatarBitmap(app: Context, url: String?, name: String): android.graphics.Bitmap {
        val key = url ?: ("n:" + name)
        synchronized(avatarCache) { avatarCache[key] }?.let { return it }
        var bmp: android.graphics.Bitmap? = null
        if (!url.isNullOrBlank()) {
            bmp = try {
                kotlinx.coroutines.withTimeoutOrNull(4_000) {
                    val req = coil.request.ImageRequest.Builder(app).data(url).size(192).allowHardware(false)
                        .transformations(coil.transform.CircleCropTransformation()).build()
                    (coil.Coil.imageLoader(app).execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                }
            } catch (_: Exception) { null }
        }
        val out = bmp ?: initialBitmap(name)
        if (bmp != null) synchronized(avatarCache) { if (avatarCache.size > 30) avatarCache.clear(); avatarCache[key] = out }
        return out
    }

    private fun initialBitmap(name: String): android.graphics.Bitmap {
        val size = 192
        val b = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        val hue = ((name.hashCode() and 0x7fffffff) % 360).toFloat()
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.55f, 0.75f))
        c.drawCircle(size / 2f, size / 2f, size / 2f, p)
        p.color = android.graphics.Color.WHITE
        p.textAlign = android.graphics.Paint.Align.CENTER
        p.textSize = size * 0.5f
        p.isFakeBoldText = true
        val letter = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        c.drawText(letter, size / 2f, size / 2f - (p.descent() + p.ascent()) / 2f, p)
        return b
    }

    const val KEY_REPLY = "reply_text"
    const val ACTION_REPLY = "com.jimz.jimztune.DM_REPLY"
    const val ACTION_READ = "com.jimz.jimztune.DM_READ"

    private suspend fun show(app: Context, userId: String, name: String, avatar: String?, text: String, unread: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        try {
            // Push dan pengecekan berkala bisa membawa pesan yang sama: yang kedua hanya memperbarui isi, tanpa bunyi lagi.
            val sp = app.getSharedPreferences("chat_notified", Context.MODE_PRIVATE)
            val nowMs = System.currentTimeMillis()
            val quiet = nowMs - sp.getLong("shown_$userId", 0L) < 15_000
            sp.edit().putLong("shown_$userId", nowMs).apply()
            post(app, userId, name, avatar, text, unread, quiet, mine = null, error = null)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    /** Dipanggil setelah user membalas dari notifikasi: tampilkan balasannya di percakapan notifikasi (atau pesan gagal). */
    suspend fun afterReply(app: Context, userId: String, name: String, avatar: String?, last: String, mine: String, error: String?) {
        try { post(app, userId, name, avatar, last, 1, true, mine = mine, error = error) } catch (_: Exception) { }
    }

    private suspend fun post(app: Context, userId: String, name: String, avatar: String?, text: String, unread: Int, quiet: Boolean, mine: String?, error: String?) {
        val photo = avatarBitmap(app, avatar, name)
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Pesan teman", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = PendingIntent.getActivity(
            app, userId.hashCode(),
            Intent(app, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_USER, userId).putExtra(EXTRA_NAME, name),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        fun receiverIntent(action: String, code: Int, mutable: Boolean): PendingIntent = PendingIntent.getBroadcast(
            app, userId.hashCode() + code,
            Intent(app, ChatReplyReceiver::class.java).setAction(action)
                .putExtra(EXTRA_USER, userId).putExtra(EXTRA_NAME, name).putExtra(EXTRA_LAST, text).putExtra(EXTRA_AVATAR, avatar),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (mutable && Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE)
        )
        val remote = androidx.core.app.RemoteInput.Builder(KEY_REPLY).setLabel("Balas ke $name").build()
        val replyAction = NotificationCompat.Action.Builder(
            com.jimz.jimztune.R.drawable.ic_stat_aoto, "Balas", receiverIntent(ACTION_REPLY, 1, true)
        ).addRemoteInput(remote).setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY).setAllowGeneratedReplies(true).build()
        val readAction = NotificationCompat.Action.Builder(
            com.jimz.jimztune.R.drawable.ic_stat_aoto, "Tandai dibaca", receiverIntent(ACTION_READ, 2, false)
        ).setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ).build()

        val me = androidx.core.app.Person.Builder().setName("Kamu").build()
        val friend = androidx.core.app.Person.Builder().setName(name).setKey(userId)
            .setIcon(androidx.core.graphics.drawable.IconCompat.createWithBitmap(photo)).build()
        val style = NotificationCompat.MessagingStyle(me)
            .addMessage(text, System.currentTimeMillis() - (if (mine != null) 2000 else 0), friend)
        if (mine != null) style.addMessage(if (error == null) mine else "Gagal terkirim: $error", System.currentTimeMillis(), null as androidx.core.app.Person?)

        val n = NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(com.jimz.jimztune.R.drawable.ic_stat_aoto)
            .setContentTitle(name)
            .setContentText(text)
            .setLargeIcon(photo)
            .setStyle(style)
            .setNumber(unread)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setSilent(quiet)
            .setContentIntent(open)
            .addAction(replyAction)
            .addAction(readAction)
            .apply { if (mine != null && error == null) setTimeoutAfter(12_000) }
            .build()
        NotificationManagerCompat.from(app).notify(("dm:" + userId).hashCode(), n)
    }

    /** Hapus notifikasi percakapan ini (dipanggil saat chat-nya dibuka). */
    fun clear(context: Context, userId: String) {
        try { NotificationManagerCompat.from(context.applicationContext).cancel(("dm:" + userId).hashCode()) } catch (_: Exception) { }
    }
}
