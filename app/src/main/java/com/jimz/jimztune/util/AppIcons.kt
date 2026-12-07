package com.jimz.jimztune.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Ikon launcher alternatif lewat activity-alias. Mengganti ikon bisa menutup aplikasi sebentar di sebagian launcher. */
object AppIcons {
    class Option(val id: String, val label: String, val start: Long, val end: Long, val ink: Long)

    val options = listOf(
        Option("LauncherDefault", "Biru", 0xFF0A1330, 0xFF0B2A6E, 0xFFFFFFFF),
        Option("LauncherNeon", "Neon", 0xFF111827, 0xFF111827, 0xFFFFFFFF),
        Option("LauncherRuby", "Ruby", 0xFFBE123C, 0xFFBE123C, 0xFFFFFFFF),
        Option("LauncherForest", "Hutan", 0xFF14532D, 0xFF14532D, 0xFFFFFFFF),
        Option("LauncherSenja", "Senja", 0xFFEA580C, 0xFFEA580C, 0xFFFFFFFF),
        Option("LauncherMono", "Mono", 0xFF18181B, 0xFF18181B, 0xFFFAFAFA),
        Option("LauncherSunset", "Sunset", 0xFF86198F, 0xFF86198F, 0xFFFFFFFF),
        Option("LauncherFajar", "Fajar", 0xFFFDBA74, 0xFFFDBA74, 0xFF7C2D12),
        Option("LauncherSamudra", "Samudra", 0xFF0C4A6E, 0xFF0C4A6E, 0xFFFFFFFF),
        Option("LauncherLavender", "Lavender", 0xFFA78BFA, 0xFFA78BFA, 0xFFFFFFFF),
        Option("LauncherSakura", "Sakura", 0xFFFBCFE8, 0xFFFBCFE8, 0xFF831843),
        Option("LauncherLemon", "Lemon", 0xFFFDE047, 0xFFFDE047, 0xFF422006),
        Option("LauncherMint", "Mint", 0xFF6EE7B7, 0xFF6EE7B7, 0xFF064E3B),
        Option("LauncherLangit", "Langit", 0xFF38BDF8, 0xFF38BDF8, 0xFFFFFFFF),
        Option("LauncherMagma", "Magma", 0xFFDC2626, 0xFFDC2626, 0xFFFFFFFF),
        Option("LauncherAurora", "Aurora", 0xFF0F766E, 0xFF0F766E, 0xFFFFFFFF),
        Option("LauncherGalaksi", "Galaksi", 0xFF312E81, 0xFF312E81, 0xFFFFFFFF),
        Option("LauncherKaramel", "Karamel", 0xFFB45309, 0xFFB45309, 0xFFFFFFFF),
        Option("LauncherZaitun", "Zaitun", 0xFF4D7C0F, 0xFF4D7C0F, 0xFFFFFFFF),
        Option("LauncherEs", "Es", 0xFFE0F2FE, 0xFFE0F2FE, 0xFF0C4A6E),
        Option("LauncherSalju", "Salju", 0xFFF8FAFC, 0xFFF8FAFC, 0xFF0F172A),
        Option("LauncherArang", "Arang", 0xFF27272A, 0xFF27272A, 0xFFF4F4F5),
        Option("LauncherEmas", "Emas", 0xFFCA8A04, 0xFFCA8A04, 0xFFFFFFFF),
        Option("LauncherPerak", "Perak", 0xFFCBD5E1, 0xFFCBD5E1, 0xFF0F172A),
        Option("LauncherDarah", "Darah", 0xFF7F1D1D, 0xFF7F1D1D, 0xFFFFFFFF),
        Option("LauncherJingga", "Jingga", 0xFFF97316, 0xFFF97316, 0xFFFFFFFF),
        Option("LauncherToska", "Toska", 0xFF0891B2, 0xFF0891B2, 0xFFFFFFFF),
        Option("LauncherUngu", "Ungu Neon", 0xFF7E22CE, 0xFF7E22CE, 0xFFFFFFFF),
        Option("LauncherPink", "Pink Neon", 0xFFEC4899, 0xFFEC4899, 0xFFFFFFFF),
        Option("LauncherLime", "Hijau Neon", 0xFF84CC16, 0xFF84CC16, 0xFF1A2E05)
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
