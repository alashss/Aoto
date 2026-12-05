package com.jimz.jimztune.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Tema "plate": warna dan gaya kartu-kartu di profil publik. [colorHex] null = bawaan (ikut aplikasi). */
class PlateTheme(val colorHex: String?, val style: String) {
    val color: Color?
        get() = colorHex?.let { try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { null } }

    companion object {
        val NONE = PlateTheme(null, "glass")
    }
}

val LocalPlate = compositionLocalOf { PlateTheme.NONE }

/** Menimpa latar kartu dengan warna plate pilihan pemilik profil. Tanpa plate: tidak mengubah apa pun. */
fun Modifier.plate(shape: Shape, theme: PlateTheme): Modifier {
    val c = theme.color ?: return this
    return when (theme.style) {
        "solid" -> this
            .background(lerp(Color(0xFF0E1020), c, 0.6f), shape)
            .border(1.dp, c.copy(alpha = 0.55f), shape)
        "gradient" -> this
            .background(Brush.linearGradient(listOf(c.copy(alpha = 0.7f), lerp(c, Color.Black, 0.65f).copy(alpha = 0.92f))), shape)
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
        else -> this
            .background(c.copy(alpha = 0.2f), shape)
            .border(1.dp, c.copy(alpha = 0.4f), shape)
    }
}
