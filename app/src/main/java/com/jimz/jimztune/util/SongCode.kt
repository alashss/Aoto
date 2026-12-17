package com.jimz.jimztune.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.model.SearchType

/**
 * Kode lagu ala Spotify: tiap lagu punya kode QR `aoto://s/ID?t=judul&a=artis`. Dipindai dari dalam Aoto (atau kamera
 * mana pun yang membuka tautan aoto://), lagunya langsung diputar. Tidak butuh server: id video YouTube sudah cukup.
 */
object SongCode {
    /** Lagu dari hasil pindai yang menunggu diputar; dibaca oleh MainActivity. */
    var pending by mutableStateOf<SearchItem?>(null)

    fun link(song: SearchItem): String =
        "aoto://s/${song.id}?t=${Uri.encode(song.title.take(60))}&a=${Uri.encode(song.subtitle.substringBefore(" • ").take(40))}"

    /** Mengurai tautan kode lagu; null kalau bukan kode Aoto. */
    fun parse(raw: String?): SearchItem? {
        val u = try { Uri.parse(raw ?: return null) } catch (_: Exception) { return null }
        val ytId = when {
            u.host == "youtu.be" -> u.pathSegments.firstOrNull()
            u.host?.endsWith("youtube.com") == true -> u.getQueryParameter("v")
            else -> null
        }?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
        if (ytId != null) return SearchItem(
            id = ytId, type = SearchType.SONG, title = "Lagu dari tautan", subtitle = "",
            thumbnailUrl = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg"
        )
        if (u.scheme != "aoto" || u.host != "s") return null
        val id = u.pathSegments.firstOrNull()?.takeIf { it.matches(Regex("[A-Za-z0-9_.:-]{3,64}")) } ?: return null
        return SearchItem(
            id = id, type = SearchType.SONG,
            title = u.getQueryParameter("t").orEmpty().ifBlank { "Lagu dari kode" }.take(80),
            subtitle = u.getQueryParameter("a").orEmpty().take(60),
            thumbnailUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        )
    }

    /** Memulai pemindai kode (bawaan Google Play Services, tanpa izin kamera). */
    fun scan(context: Context, onResult: (SearchItem?) -> Unit) {
        try {
            com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(
                context,
                com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE).build()
            ).startScan()
                .addOnSuccessListener { onResult(parse(it.rawValue)) }
                .addOnFailureListener { onResult(null) }
        } catch (_: Throwable) {
            onResult(null)
        }
    }

    /**
     * Gambar QR yang dijamin terbaca: modul persegi hitam di atas putih dengan zona tenang 4 modul (wajib oleh standar QR),
     * koreksi kesalahan tinggi, dan lambang Aoto kecil di tengah.
     */
    fun qr(text: String, size: Int, ink: Int, paper: Int): Bitmap {
        val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H, EncodeHintType.MARGIN to 0, EncodeHintType.CHARACTER_SET to "UTF-8")
        val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
        val n = m.width
        val quiet = 4
        val total = n + 2 * quiet
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(paper)
        val cell = size.toFloat() / total
        val p = Paint().apply { color = ink; isAntiAlias = false }
        for (y in 0 until n) for (x in 0 until n) {
            if (!m.get(x, y)) continue
            c.drawRect((x + quiet) * cell, (y + quiet) * cell, (x + quiet + 1) * cell + 0.5f, (y + quiet + 1) * cell + 0.5f, p)
        }
        // Lambang kecil di tengah (maks ~8% luas; koreksi H menutupinya).
        val r = size * 0.06f
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paper }
        c.drawCircle(size / 2f, size / 2f, r * 1.25f, bg)
        AotoMark.draw(c, size / 2f, size / 2f, r, ink, ink, 255, ring = false)
        return bmp
    }

    /** Membaca QR dari gambar (tangkapan layar / foto di galeri), tanpa kamera. */
    fun decodeImage(context: Context, uri: Uri): SearchItem? = try {
        val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / sample > 2000) sample *= 2
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
        }
        if (bmp == null) null else {
            val w = bmp.width; val h = bmp.height
            val px = IntArray(w * h)
            bmp.getPixels(px, 0, w, 0, 0, w, h)
            val src = com.google.zxing.RGBLuminanceSource(w, h, px)
            val reader = com.google.zxing.MultiFormatReader().apply {
                setHints(mapOf(
                    com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    com.google.zxing.DecodeHintType.TRY_HARDER to true
                ))
            }
            fun tryDecode(s: com.google.zxing.LuminanceSource): String? = try {
                reader.decodeWithState(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(s))).text
            } catch (_: Exception) { null } finally { reader.reset() }
            val raw = tryDecode(src) ?: tryDecode(src.invert())
            parse(raw)
        }
    } catch (_: Throwable) { null }

    /** Pindai dengan kamera lalu putar; pesan galat dibedakan (dibatalkan / modul belum siap / bukan kode Aoto). */
    fun scanAndPlay(context: Context, onDone: () -> Unit = {}) {
        fun toast(m: String) = android.widget.Toast.makeText(context, m, android.widget.Toast.LENGTH_LONG).show()
        try {
            com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(
                context,
                com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
            ).startScan()
                .addOnSuccessListener {
                    val hit = parse(it.rawValue)
                    if (hit != null) { pending = hit; onDone() } else toast("Kode terbaca, tapi bukan kode lagu Aoto")
                }
                .addOnCanceledListener { }
                .addOnFailureListener { toast("Pemindai kamera belum siap atau tidak tersedia di HP ini. Coba lagi sebentar, atau pakai \"Dari galeri\".") }
        } catch (_: Throwable) {
            toast("Pemindai kamera tidak tersedia di HP ini. Pakai \"Dari galeri\".")
        }
    }
}
