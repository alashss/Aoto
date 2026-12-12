package com.jimz.jimztune.data.remote

/**
 * Desain pop-up pengumuman buatan owner. Disimpan sebagai penanda kecil di ujung isi pesan, jadi tidak perlu
 * mengubah tabel/SQL: "⟦d:gaya|warna1|warna2|emoji|gambar⟧". Klien lama menampilkannya sebagai teks biasa,
 * klien baru memotongnya dan memakainya untuk menggambar kartu.
 */
data class AnnouncementDesign(
    val style: Int = 0,
    val c1: Long = 0xFF5B21B6,
    val c2: Long = 0xFFE8115B,
    val emoji: String = "📣",
    val img: String? = null
) {
    fun tag(): String = "\n⟦d:$style|${c1.toString(16).padStart(8, '0')}|${c2.toString(16).padStart(8, '0')}|${emoji.replace("|", "").replace("⟧", "")}|${img.orEmpty().replace("|", "").replace("⟧", "")}⟧"

    companion object {
        val STYLES = listOf("Gradien", "Kaca", "Neon", "Poster", "Pesta")
        val PALETTES = listOf(
            0xFF5B21B6 to 0xFFE8115B, 0xFF0EA5E9 to 0xFF6366F1, 0xFF10B981 to 0xFF0EA5E9, 0xFFF97316 to 0xFFEF4444,
            0xFFEC4899 to 0xFF8B5CF6, 0xFFFACC15 to 0xFFF97316, 0xFF111827 to 0xFF374151, 0xFF14B8A6 to 0xFFA3E635
        )
        val EMOJIS = listOf("📣", "🎉", "🚀", "🔥", "🎁", "🛠️", "🎵", "💜", "⭐", "🎧", "🆕", "⚠️")
        private val RE = Regex("\\s*⟦d:(\\d)\\|([0-9a-fA-F]{8})\\|([0-9a-fA-F]{8})\\|([^|⟧]*)\\|([^⟧]*)⟧\\s*$")

        /** Memisah isi pesan dan desainnya. Desain null bila pesan polos. */
        fun split(message: String): Pair<String, AnnouncementDesign?> {
            val m = RE.find(message) ?: return message to null
            val d = try {
                AnnouncementDesign(
                    m.groupValues[1].toInt().coerceIn(0, STYLES.lastIndex), m.groupValues[2].toLong(16), m.groupValues[3].toLong(16),
                    m.groupValues[4].ifBlank { "📣" }.take(8), com.jimz.jimztune.util.SafeUrl.image(m.groupValues[5])
                )
            } catch (_: Exception) { null }
            return message.substring(0, m.range.first).trimEnd() to d
        }
    }
}
