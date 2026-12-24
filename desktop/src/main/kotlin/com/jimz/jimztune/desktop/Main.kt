package com.jimz.jimztune.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

/**
 * Kerangka Aoto untuk Windows. Tahap 1 (kerangka + jalur rilis) sudah jalan; fitur dipindahkan bertahap dari app Android.
 */
fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Aoto") {
        MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF4C8DFF), background = Color(0xFF0B0B0F), surface = Color(0xFF16161C))) {
            Box(Modifier.fillMaxSize().background(Color(0xFF0B0B0F)), contentAlignment = Alignment.Center) {
                Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Aoto", fontSize = 40.sp, color = Color.White)
                    Text("Versi Windows - kerangka tahap 1", fontSize = 14.sp, color = Color(0xB3FFFFFF))
                }
            }
        }
    }
}
