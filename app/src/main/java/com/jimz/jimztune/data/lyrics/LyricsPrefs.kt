package com.jimz.jimztune.data.lyrics

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Pengaturan tampilan lirik (rata teks, ukuran) dan penyesuaian per lagu (geseran waktu, sumber pilihan). */
class LyricsPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("jimztune_lyrics", Context.MODE_PRIVATE)

    /** 0 = rata kiri, 1 = tengah. */
    var align by mutableIntStateOf(prefs.getInt("align", 0))
        private set

    /** Indeks ke [SIZES]. */
    var sizeLevel by mutableIntStateOf(prefs.getInt("size", 1))
        private set

    val sizeScale: Float get() = SIZES[sizeLevel.coerceIn(0, SIZES.lastIndex)]

    /** Terjemahan lirik (di bawah tiap baris, hanya di halaman lirik penuh). */
    var translateEnabled by mutableStateOf(prefs.getBoolean("translate", true))
        private set

    /** Lagu berbahasa Inggris ikut diterjemahkan. Matikan kalau mau hemat permintaan. */
    var translateEnglish by mutableStateOf(prefs.getBoolean("translate_en", true))
        private set

    /** Gaya animasi baris aktif: 0 Karaoke, 1 Fade, 2 Glow, 3 Slide. */
    var animStyle by mutableIntStateOf(prefs.getInt("anim", 0))
        private set

    /** Mode tampilan: 0 Daftar (menggulir), 1 Fokus (satu baris besar di tengah). */
    var mode by mutableIntStateOf(prefs.getInt("mode", 0))
        private set

    /** Warna isian baris aktif: 0 Putih, 1 Aksen, 2 Kuning, 3 Mint, 4 Pink. */
    var highlight by mutableIntStateOf(prefs.getInt("hl", 0))
        private set

    /** Warna isian bebas (ARGB). 0 = pakai pilihan preset di [highlight]. */
    var customColor by mutableIntStateOf(prefs.getInt("hl_custom", 0))
        private set

    /** Indeks jenis huruf lirik (lihat LyricFonts). 0 = bawaan aplikasi. */
    var fontId by mutableIntStateOf(prefs.getInt("font", 0))
        private set

    fun updateCustomColor(argb: Int) {
        customColor = argb
        prefs.edit().putInt("hl_custom", argb).apply()
    }

    fun updateFont(id: Int) {
        fontId = id.coerceIn(0, 20)
        prefs.edit().putInt("font", fontId).apply()
    }

    fun setSizeLevel(level: Int) = setSize(level)

    /** Baris yang bukan sedang dinyanyikan diburamkan. */
    var blurOthers by mutableStateOf(prefs.getBoolean("blur", true))
        private set

    /** Tampilkan romanisasi (huruf Latin) di bawah lirik non-Latin. */
    var romanize by mutableStateOf(prefs.getBoolean("roman", false))
        private set

    /** Pratinjau lirik di bawah sampul: 0 mati, 1 satu baris, 2 dua baris. */
    var preview by mutableIntStateOf(prefs.getInt("preview", 1))
        private set

    /** Kalau lirik tidak ditemukan di sumber mana pun, buat otomatis dari audio lagu (butuh login, dibatasi per hari). */
    var autoTranscribe by mutableStateOf(prefs.getBoolean("auto_transcribe", false))
        private set

    fun updateAutoTranscribe(v: Boolean) {
        autoTranscribe = v
        prefs.edit().putBoolean("auto_transcribe", v).apply()
    }

    /** Naik setiap geseran waktu berubah, supaya tampilan lirik ikut menyegarkan. */
    var offsetVersion by mutableIntStateOf(0)
        private set

    fun updateAnimStyle(v: Int) {
        animStyle = v.coerceIn(0, ANIM_NAMES.lastIndex)
        prefs.edit().putInt("anim", animStyle).apply()
    }

    fun updateMode(v: Int) {
        mode = v.coerceIn(0, MODE_NAMES.lastIndex)
        prefs.edit().putInt("mode", mode).apply()
    }

    fun updateHighlight(v: Int) {
        highlight = v.coerceIn(0, HIGHLIGHT_NAMES.lastIndex)
        prefs.edit().putInt("hl", highlight).apply()
    }

    fun updateBlurOthers(v: Boolean) {
        blurOthers = v
        prefs.edit().putBoolean("blur", v).apply()
    }

    fun updateRomanize(v: Boolean) {
        romanize = v
        prefs.edit().putBoolean("roman", v).apply()
    }

    fun updatePreview(v: Int) {
        preview = v.coerceIn(0, 2)
        prefs.edit().putInt("preview", preview).apply()
    }

    fun updateTranslateEnabled(value: Boolean) {
        translateEnabled = value
        prefs.edit().putBoolean("translate", value).apply()
    }

    fun updateTranslateEnglish(value: Boolean) {
        translateEnglish = value
        prefs.edit().putBoolean("translate_en", value).apply()
    }

    fun toggleAlign() {
        align = if (align == 0) 1 else 0
        prefs.edit().putInt("align", align).apply()
    }

    fun sizeUp() = setSize(sizeLevel + 1)
    fun sizeDown() = setSize(sizeLevel - 1)

    private fun setSize(level: Int) {
        sizeLevel = level.coerceIn(0, SIZES.lastIndex)
        prefs.edit().putInt("size", sizeLevel).apply()
    }

    /** Positif = lirik muncul lebih cepat, negatif = lebih lambat. */
    fun offsetMs(songId: String): Long = prefs.getLong("off_$songId", 0L)

    fun setOffsetMs(songId: String, ms: Long) {
        prefs.edit().apply { if (ms == 0L) remove("off_$songId") else putLong("off_$songId", ms) }.apply()
        offsetVersion++
    }

    fun choice(songId: String): Int = prefs.getInt("src_$songId", 0)

    fun setChoice(songId: String, index: Int) {
        prefs.edit().putInt("src_$songId", index).apply()
    }

    companion object {
        val SIZES = floatArrayOf(0.85f, 1f, 1.15f, 1.3f)
        val ANIM_NAMES = listOf("Karaoke", "Fade", "Glow", "Slide")
        val PREVIEW_NAMES = listOf("Mati", "Satu baris", "Dua baris")
        val MODE_NAMES = listOf("Daftar", "Fokus")
        val HIGHLIGHT_NAMES = listOf("Putih", "Aksen", "Kuning", "Mint", "Pink")
    }
}
