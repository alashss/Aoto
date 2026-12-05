package com.jimz.jimztune.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Ikon launcher alternatif lewat activity-alias. Mengganti ikon bisa menutup aplikasi sebentar di sebagian launcher. */
object AppIcons {
    class Option(val id: String, val label: String, val start: Long, val end: Long)

    val options = listOf(
        Option("LauncherDefault", "Biru", 0xFF0A1330, 0xFF0B2A6E),
        Option("LauncherNeon", "Neon", 0xFF00C2FF, 0xFF7C4DFF),
        Option("LauncherRuby", "Ruby", 0xFFE0607E, 0xFF6E0F2D),
        Option("LauncherForest", "Hutan", 0xFF2E9E6B, 0xFF0B3D2A),
        Option("LauncherSenja", "Senja", 0xFFFF8A3D, 0xFF8E2DE2),
        Option("LauncherMono", "Mono", 0xFF2B2B2B, 0xFF0B0B0B),
        Option("LauncherSunset", "Sunset", 0xFFFF7E5F, 0xFF6A1B9A),
        Option("LauncherFajar", "Fajar", 0xFFFFC371, 0xFFFF5F6D),
        Option("LauncherSamudra", "Samudra", 0xFF0F2027, 0xFF2C5364),
        Option("LauncherLavender", "Lavender", 0xFF8E7CC3, 0xFF4A3F8F),
        Option("LauncherSakura", "Sakura", 0xFFFFB6C8, 0xFFE26A8D),
        Option("LauncherLemon", "Lemon", 0xFFFFE259, 0xFFF5A300),
        Option("LauncherMint", "Mint", 0xFFA8F0D1, 0xFF2FBF9B),
        Option("LauncherLangit", "Langit", 0xFF56CCF2, 0xFF2F80ED),
        Option("LauncherMagma", "Magma", 0xFFF12711, 0xFFF5AF19),
        Option("LauncherAurora", "Aurora", 0xFF00C9A7, 0xFF845EC2),
        Option("LauncherGalaksi", "Galaksi", 0xFF1B0F3B, 0xFF5B2A86),
        Option("LauncherKaramel", "Karamel", 0xFFC79081, 0xFF6B3E2E),
        Option("LauncherZaitun", "Zaitun", 0xFF7A8B3C, 0xFF2F3B12),
        Option("LauncherEs", "Es", 0xFFE0F7FF, 0xFF8EC5FC),
        Option("LauncherSalju", "Salju", 0xFFFFFFFF, 0xFFD7E3FF),
        Option("LauncherArang", "Arang", 0xFF232526, 0xFF414345),
        Option("LauncherEmas", "Emas", 0xFFF7CE68, 0xFFB8860B),
        Option("LauncherPerak", "Perak", 0xFFD7DDE8, 0xFF8D99AE),
        Option("LauncherDarah", "Darah", 0xFF8E0E00, 0xFF1F1C18),
        Option("LauncherJingga", "Jingga", 0xFFFF8008, 0xFFFFC837),
        Option("LauncherToska", "Toska", 0xFF1FA2FF, 0xFF12D8FA),
        Option("LauncherUngu", "Ungu Neon", 0xFF7F00FF, 0xFFE100FF),
        Option("LauncherPink", "Pink Neon", 0xFFFF2E93, 0xFF6A0DAD),
        Option("LauncherLime", "Hijau Neon", 0xFF11998E, 0xFF38EF7D)
    )

    private fun cn(c: Context, id: String) = ComponentName(c.packageName, "com.jimz.jimztune.$id")

    fun current(c: Context): String {
        val pm = c.packageManager
        for (o in options) {
            val st = pm.getComponentEnabledSetting(cn(c, o.id))
            if (st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return o.id
        }
        return options[0].id
    }

    fun set(c: Context, id: String) {
        val pm = c.packageManager
        pm.setComponentEnabledSetting(cn(c, id), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        for (o in options) if (o.id != id) {
            pm.setComponentEnabledSetting(cn(c, o.id), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }
}
