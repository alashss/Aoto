package com.jimz.jimztune.data.stats

/**
 * Memisahkan nama artis asli dari nama kanal YouTube. Pemutaran dari YouTube sering mencatat nama pengunggah
 * ("XYZ Lyrics", "ABC Records", "Nama - Topic"). Yang jelas kanal dibuang; "Nama - Topic" dan "NamaVEVO"
 * dirapikan menjadi nama artisnya. Nama yang lolos tetap berupa perkiraan, karena YouTube tidak menandai artis dan kanal.
 */
object RealArtist {
    private val channelWords = Regex(
        "(?i)\\b(lyrics?|lirik|records?|recordings?|entertainment|channel|network|media|studios?|productions?|label|karaoke|cover|nightcore|lo-?fi|remix(es)?|tv|radio|ost|soundtrack|playlist|official audio|official video|music video|mv|vibes|nation|compilation|hits|collection|trending|viral)\\b"
    )
    private val labelTail = Regex("(?i)\\bmusic(\\s+(indonesia|id|asia|global|group))?$")

    /** Nama artis yang dirapikan, atau null kalau ini kelihatannya kanal. */
    fun clean(raw: String?): String? {
        var n = raw?.trim().orEmpty()
        if (n.isEmpty()) return null
        n = n.replace(Regex("(?i)\\s*[-–]\\s*topic$"), "").trim()
        n = n.replace(Regex("(?i)\\s*vevo$"), "").trim()
        n = n.replace(Regex("(?i)\\s*\\(?official( channel)?\\)?$"), "").trim()
        if (n.length < 2 || n.contains('|') || n.contains('#') || n.contains("http", ignoreCase = true)) return null
        if (n.all { it.isDigit() || !it.isLetter() }) return null
        if (channelWords.containsMatchIn(n) || labelTail.containsMatchIn(n)) return null
        return n
    }
}
