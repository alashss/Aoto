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
        if (u.scheme != "aoto" || u.host != "s") return null
        val id = u.pathSegments.firstOrNull()?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{6,20}")) } ?: return null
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

    /** Gambar QR berpoin bulat, dengan lambang Aoto di tengah (koreksi kesalahan tinggi menjaga keterbacaan). */
    fun qr(text: String, size: Int, ink: Int, paper: Int): Bitmap {
        val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H, EncodeHintType.MARGIN to 0)
        val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
        val n = m.width
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(paper)
        val cell = size.toFloat() / n
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        fun inFinder(x: Int, y: Int) = (x < 7 && y < 7) || (x >= n - 7 && y < 7) || (x < 7 && y >= n - 7)
        val mid = n / 2f; val hole = n * 0.11f
        for (y in 0 until n) for (x in 0 until n) {
            if (!m.get(x, y) || inFinder(x, y)) continue
            if (Math.abs(x + 0.5f - mid) < hole && Math.abs(y + 0.5f - mid) < hole) continue
            c.drawRoundRect(RectF(x * cell + cell * 0.06f, y * cell + cell * 0.06f, (x + 1) * cell - cell * 0.06f, (y + 1) * cell - cell * 0.06f), cell * 0.45f, cell * 0.45f, p)
        }
        // Tiga penanda sudut berbentuk kotak membulat
        for ((fx, fy) in listOf(0 to 0, n - 7 to 0, 0 to n - 7)) {
            val l = fx * cell; val t = fy * cell
            c.drawRoundRect(RectF(l, t, l + 7 * cell, t + 7 * cell), cell * 1.8f, cell * 1.8f, p)
            val q = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paper }
            c.drawRoundRect(RectF(l + cell, t + cell, l + 6 * cell, t + 6 * cell), cell * 1.3f, cell * 1.3f, q)
            c.drawRoundRect(RectF(l + 2 * cell, t + 2 * cell, l + 5 * cell, t + 5 * cell), cell * 0.9f, cell * 0.9f, p)
        }
        AotoMark.draw(c, size / 2f, size / 2f, size * 0.17f, ink, ink, 255, ring = false)
        return bmp
    }
}
