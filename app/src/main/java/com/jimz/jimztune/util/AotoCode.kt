package com.jimz.jimztune.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/**
 * Kode lagu khas Aoto (ala Spotify Code): lambang Aoto di kiri dan deretan batang irama di kanan.
 * Tinggi batang = datanya. Id video YouTube (11 karakter, 6 bit per karakter = 66 bit) disimpan di 22 batang
 * bertingkat 8 (3 bit), ditambah 2 batang pemeriksa dan batang penanda di awal/akhir. Tidak butuh server.
 *
 * Susunan 28 batang: [7,0] + 22 data + 2 pemeriksa + [0,7]. Dua batang awal sekaligus menjadi patokan
 * tinggi terendah/tertinggi, jadi pembacaan tidak bergantung pada ukuran gambar.
 */
object AotoCode {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private const val BARS = 28
    private const val DATA_BARS = 22

    fun supports(id: String) = id.length == 11 && id.all { ALPHABET.indexOf(it) >= 0 }

    private fun levels(id: String): IntArray {
        val syms = id.map { ALPHABET.indexOf(it) }
        val out = IntArray(BARS)
        out[0] = 7; out[1] = 0
        // 66 bit -> 22 tingkat
        val all = BooleanArray(66)
        syms.forEachIndexed { i, s -> for (b in 0 until 6) all[i * 6 + b] = (s shr (5 - b)) and 1 == 1 }
        for (i in 0 until DATA_BARS) {
            var v = 0
            for (b in 0 until 3) v = (v shl 1) or (if (all[i * 3 + b]) 1 else 0)
            out[2 + i] = v
        }
        val chk = crc(syms)
        out[24] = (chk shr 3) and 7
        out[25] = chk and 7
        out[26] = 0; out[27] = 7
        return out
    }

    private fun crc(syms: List<Int>): Int {
        var sum = 0
        syms.forEachIndexed { i, s -> sum += (i + 1) * (s + 1) }
        return sum % 64
    }

    private fun fromLevels(lv: IntArray): String? {
        val all = BooleanArray(66)
        for (i in 0 until DATA_BARS) for (b in 0 until 3) all[i * 3 + b] = (lv[2 + i] shr (2 - b)) and 1 == 1
        val syms = ArrayList<Int>()
        for (i in 0 until 11) {
            var v = 0
            for (b in 0 until 6) v = (v shl 1) or (if (all[i * 6 + b]) 1 else 0)
            syms.add(v)
        }
        val check = (lv[24] shl 3) or lv[25]
        if (check != crc(syms)) return null
        return syms.joinToString("") { ALPHABET[it].toString() }
    }

    /** Gambar kode (rasio 3:1). [bg] = warna papan, [fg] = warna batang dan cakram lambang. */
    fun render(id: String, width: Int = 1200, bg: Int = 0xFF111111.toInt(), fg: Int = 0xFFFFFFFF.toInt()): Bitmap? {
        if (!supports(id)) return null
        val w = width
        val h = width / 3
        val lv = levels(id)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = bg
        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), h * 0.16f, h * 0.16f, p)
        // cakram lambang
        val cy = h / 2f
        val dr = h * 0.30f
        val dx = h * 0.50f
        p.color = fg
        c.drawCircle(dx, cy, dr, p)
        AotoMark.draw(c, dx, cy, dr * 1.15f, bg, AotoMark.ORANGE, 255, ring = false)
        // batang
        val left = h * 0.98f
        val right = w - h * 0.22f
        val pitch = (right - left) / BARS
        val bw = pitch * 0.52f
        val maxH = h * 0.74f
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = bw
        p.color = fg
        for (i in 0 until BARS) {
            val bh = maxH * (0.2f + 0.8f * lv[i] / 7f)
            val x = left + pitch * (i + 0.5f)
            c.drawLine(x, cy - bh / 2f + bw / 2f, x, cy + bh / 2f - bw / 2f, p)
        }
        return bmp
    }

    /** Membaca kode dari kecerahan piksel ([lum] 0..255, baris demi baris). Mengembalikan id lagu, atau null. */
    fun decode(lum: IntArray, w0: Int, h0: Int): String? {
        // perkecil kalau terlalu besar agar cepat
        var w = w0; var h = h0; var px = lum
        var f = 1
        while (maxOf(w0, h0) / f > 900) f++
        if (f > 1) {
            w = w0 / f; h = h0 / f
            px = IntArray(w * h)
            for (y in 0 until h) for (x in 0 until w) px[y * w + x] = lum[(y * f) * w0 + x * f]
        }
        if (w < 40 || h < 20) return null
        val hist = IntArray(256)
        for (v in px) hist[v]++
        val total = px.size
        var sumAll = 0L
        for (i in 0 until 256) sumAll += i.toLong() * hist[i]
        var wB = 0; var sumB = 0L; var best = 0.0; var thr = 128
        for (t in 0 until 256) {
            wB += hist[t]
            if (wB == 0) continue
            val wF = total - wB
            if (wF == 0) break
            sumB += t.toLong() * hist[t]
            val mB = sumB.toDouble() / wB
            val mF = (sumAll - sumB).toDouble() / wF
            val between = wB.toDouble() * wF * (mB - mF) * (mB - mF)
            if (between > best) { best = between; thr = t }
        }
        return scan(px, w, h, thr, true) ?: scan(px, w, h, thr, false)
    }

    private class Box(val x0: Int, val x1: Int, val y0: Int, val y1: Int, val area: Int) {
        val bw get() = x1 - x0 + 1
        val bh get() = y1 - y0 + 1
        val cx get() = (x0 + x1) / 2f
        val cy get() = (y0 + y1) / 2f
    }

    private fun scan(px: IntArray, w: Int, h: Int, thr: Int, brightBars: Boolean): String? {
        val n = w * h
        val seen = BooleanArray(n)
        val stack = IntArray(n)
        val boxes = ArrayList<Box>()
        for (start in 0 until n) {
            if (seen[start]) continue
            val on = if (brightBars) px[start] > thr else px[start] <= thr
            if (!on) { seen[start] = true; continue }
            var sp = 0
            stack[sp++] = start; seen[start] = true
            var x0 = w; var x1 = 0; var y0 = h; var y1 = 0; var area = 0
            while (sp > 0) {
                val i = stack[--sp]
                val x = i % w; val y = i / w
                area++
                if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
                if (x > 0) { val j = i - 1; if (!seen[j]) { seen[j] = true; if (if (brightBars) px[j] > thr else px[j] <= thr) stack[sp++] = j } }
                if (x < w - 1) { val j = i + 1; if (!seen[j]) { seen[j] = true; if (if (brightBars) px[j] > thr else px[j] <= thr) stack[sp++] = j } }
                if (y > 0) { val j = i - w; if (!seen[j]) { seen[j] = true; if (if (brightBars) px[j] > thr else px[j] <= thr) stack[sp++] = j } }
                if (y < h - 1) { val j = i + w; if (!seen[j]) { seen[j] = true; if (if (brightBars) px[j] > thr else px[j] <= thr) stack[sp++] = j } }
            }
            val b = Box(x0, x1, y0, y1, area)
            if (b.bw >= 2 && b.bh >= b.bw * 2 && area >= b.bw * b.bh * 0.55) boxes.add(b)
        }
        if (boxes.size < BARS) return null
        // kelompokkan batang yang sejajar (pusat tegak sama); kode memakai batang sepanjang satu garis tengah
        for (anchor in boxes.map { it.cy }.distinct().take(200)) {
            val tol = maxOf(3f, h * 0.03f)
            val row = boxes.filter { Math.abs(it.cy - anchor) <= tol }.sortedBy { it.cx }
            if (row.size < BARS) continue
            for (s in 0..row.size - BARS) {
                val win = row.subList(s, s + BARS)
                val gaps = (1 until BARS).map { win[it].cx - win[it - 1].cx }
                val avg = gaps.average().toFloat()
                if (avg < 2f || gaps.any { it < avg * 0.6f || it > avg * 1.4f }) continue
                for (order in 0..1) {
                    val seq = if (order == 0) win else win.reversed()
                    val a = seq[0].bh.toFloat(); val b = seq[1].bh.toFloat()
                    if (a - b < a * 0.25f) continue
                    val lv = IntArray(BARS) { i -> Math.round(7f * (seq[i].bh - b) / (a - b)).coerceIn(0, 7) }
                    if (lv[26] != 0 || lv[27] != 7 || lv[0] != 7 || lv[1] != 0) continue
                    fromLevels(lv)?.let { return it }
                }
            }
        }
        return null
    }

    /** Dari bidang Y kamera (rowStride bisa lebih lebar dari lebar gambar). */
    fun decodeLuma(data: ByteArray, rowStride: Int, w: Int, h: Int): String? {
        val px = IntArray(w * h)
        for (y in 0 until h) {
            val o = y * rowStride
            for (x in 0 until w) px[y * w + x] = data[o + x].toInt() and 0xFF
        }
        decode(px, w, h)?.let { return it }
        // Kode bisa terekam miring 90 derajat (kamera potret): putar lalu coba lagi.
        val t = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) t[x * h + y] = px[y * w + x]
        return decode(t, h, w)
    }

    fun decodeBitmap(bmp: Bitmap): String? {
        val w = bmp.width; val h = bmp.height
        val argb = IntArray(w * h)
        bmp.getPixels(argb, 0, w, 0, 0, w, h)
        val lum = IntArray(w * h) {
            val c = argb[it]
            (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
        }
        return decode(lum, w, h)
    }
}
