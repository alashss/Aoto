package com.jimz.jimztune.ui.social

import android.content.Context
import android.net.Uri
import java.io.File

/** Stiker pribadi (mis. dari WhatsApp): disimpan di penyimpanan aplikasi, diunggah ke chat hanya saat dikirim. */
object MyStickers {
    private const val MAX_BYTES = 2L * 1024 * 1024
    private const val MAX_COUNT = 150

    private fun dir(ctx: Context) = File(ctx.filesDir, "stickers").apply { mkdirs() }

    fun list(ctx: Context): List<File> =
        dir(ctx).listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: emptyList()

    /** Menyalin gambar ke koleksi. Mengembalikan jumlah yang berhasil ditambahkan. */
    fun add(ctx: Context, uris: List<Uri>): Int {
        var ok = 0
        for (u in uris) {
            if (list(ctx).size >= MAX_COUNT) break
            try {
                val mime = ctx.contentResolver.getType(u).orEmpty()
                val ext = when {
                    mime.contains("webp") || u.toString().endsWith(".webp", true) -> "webp"
                    mime.contains("png") -> "png"
                    mime.contains("gif") -> "gif"
                    else -> "jpg"
                }
                val bytes = ctx.contentResolver.openInputStream(u)?.use { it.readBytes() } ?: continue
                if (bytes.isEmpty() || bytes.size > MAX_BYTES) continue
                File(dir(ctx), "${System.currentTimeMillis()}_$ok.$ext").writeBytes(bytes)
                ok++
            } catch (_: Exception) { }
        }
        return ok
    }

    /** Menyimpan stiker buatan sendiri (hasil pangkas) sebagai WebP. */
    fun addBitmap(ctx: Context, bmp: android.graphics.Bitmap): Boolean = try {
        if (list(ctx).size >= MAX_COUNT) false else {
            val fmt = if (android.os.Build.VERSION.SDK_INT >= 30) android.graphics.Bitmap.CompressFormat.WEBP_LOSSY
            else @Suppress("DEPRECATION") android.graphics.Bitmap.CompressFormat.WEBP
            File(dir(ctx), "${System.currentTimeMillis()}_mk.webp").outputStream().use { bmp.compress(fmt, 92, it) }
            true
        }
    } catch (_: Exception) { false }

    fun remove(ctx: Context, f: File) {
        f.delete()
        prefs(ctx).edit().remove(f.name).apply()
    }

    fun mime(f: File): String = when (f.extension.lowercase()) {
        "webp" -> "image/webp"; "png" -> "image/png"; "gif" -> "image/gif"; else -> "image/jpeg"
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("sticker_urls", Context.MODE_PRIVATE)
    fun cachedUrl(ctx: Context, f: File): String? = prefs(ctx).getString(f.name, null)
    fun cacheUrl(ctx: Context, f: File, url: String) { prefs(ctx).edit().putString(f.name, url).apply() }
}
