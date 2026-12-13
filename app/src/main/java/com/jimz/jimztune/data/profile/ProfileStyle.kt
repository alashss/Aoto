package com.jimz.jimztune.data.profile

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.jimz.jimztune.util.Deco

/**
 * Gaya profil tambahan (motif kartu + vibe musik) yang disimpan di ujung bio sebagai penanda kecil `⟦p:motif|vibe,vibe⟧`.
 * Tidak perlu mengubah server: bio memang disimpan apa adanya dan klien lama hanya menampilkan teks pendek itu.
 */
object ProfileStyle {
    class Style(val deco: Int = 0, val tags: List<Int> = emptyList()) {
        val isDefault get() = deco == 0 && tags.isEmpty()
    }

    val DECOS = listOf("Polos", "Blok", "Vinil", "Gelombang", "Bintang", "Retro", "Kelopak", "Berlian")
    val TAGS = listOf(
        "🎧 Pecinta lagu galau", "🔥 Pemburu lagu hits", "🌙 Pendengar tengah malam", "🎸 Rock sejati", "🎤 Tukang karaoke",
        "🎹 Lo-fi vibes", "💃 Mode pesta", "☕ Santai sore", "🏍️ Teman perjalanan", "🇮🇩 Bangga musik Indonesia",
        "🎌 Otaku playlist", "🎮 Gamer soundtrack", "📚 Belajar sambil dengar", "🕺 Anak dangdut", "🎷 Jazz malam", "🥁 Beat addict"
    )

    private val tag = Regex("\\n?⟦p:(\\d)\\|([0-9,]*)(?:\\|\\d)?⟧\\s*$")

    fun split(raw: String): Pair<String, Style> {
        val m = tag.find(raw) ?: return raw to Style()
        val deco = m.groupValues[1].toIntOrNull()?.coerceIn(0, DECOS.size - 1) ?: 0
        val tags = m.groupValues[2].split(',').mapNotNull { it.toIntOrNull() }.filter { it in TAGS.indices }.distinct().take(3)
        return raw.removeRange(m.range).trimEnd() to Style(deco, tags)
    }

    fun text(raw: String) = split(raw).first

    fun suffix(style: Style): String = if (style.isDefault) "" else "\n⟦p:${style.deco}|${style.tags.joinToString(",")}⟧"

    fun join(text: String, style: Style) = text + suffix(style)
}

/** Menggambar motif kartu di atas latar kartu, di bawah isinya. */
fun Modifier.profileDeco(deco: Int, radius: Float = 48f, light: Boolean = false): Modifier =
    if (deco == 0) this else drawWithContent {
        drawIntoCanvas { Deco.draw(it.nativeCanvas, deco, size.width, size.height, radius, light) }
        drawContent()
    }


