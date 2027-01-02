package com.jimz.jimztune.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File

enum class Quality(val label: String, val hint: String, val maxBitrate: Int) {
    LOW("Hemat", "Sekitar 48-64 kbps, hemat kuota", 70_000),
    MEDIUM("Seimbang", "Sekitar 128 kbps", 140_000),
    HIGH("Terbaik", "Bitrate tertinggi yang tersedia", Int.MAX_VALUE)
}

/** Pengaturan di laptop. Kualitas audio ikut disinkron ke akun (sama dengan Android); tema kaca hanya lokal. */
object Prefs {
    private val file = File(System.getProperty("user.home"), ".aoto/prefs.json")
    var quality by mutableStateOf(Quality.HIGH); private set
    var glass by mutableStateOf(false); private set
    var island by mutableStateOf(true); private set
    var dynamicColor by mutableStateOf(true); private set

    init {
        try {
            if (file.exists()) {
                val o = JSONObject(file.readText())
                quality = Quality.entries.firstOrNull { it.name == o.optString("quality") } ?: Quality.HIGH
                glass = o.optBoolean("glass", false)
                island = o.optBoolean("island", true)
                dynamicColor = o.optBoolean("dynamicColor", true)
            }
        } catch (_: Exception) { }
    }

    private fun save() {
        try { file.parentFile?.mkdirs(); file.writeText(JSONObject().put("quality", quality.name).put("glass", glass).put("island", island).put("dynamicColor", dynamicColor).toString()) } catch (_: Exception) { }
    }

    fun chooseQuality(q: Quality) { quality = q; save(); Sync.setQuality(q.name) }
    fun chooseGlass(v: Boolean) { glass = v; save() }
    fun chooseIsland(v: Boolean) { island = v; save() }
    fun chooseDynamicColor(v: Boolean) { dynamicColor = v; save() }
    fun applyCloudQuality(name: String?) {
        val q = Quality.entries.firstOrNull { it.name == name } ?: return
        if (q != quality) { quality = q; save() }
    }
}
