package com.jimz.jimztune.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState

/** Dynamic Island desktop: jendela pil kecil di tengah-atas layar. Statis, tanpa animasi, hemat RAM. */
internal object Island {
    /** Disembunyikan lewat tombol X; dikembalikan saat toggle di Setelan diubah. */
    var hidden by mutableStateOf(false)
}

/** Panggil di dalam application {}. Hanya menyusun jendela bila ada lagu, pref aktif, dan tidak disembunyikan. */
@Composable
internal fun IslandHost() {
    if (Engine.current != null && Prefs.island && !Island.hidden) IslandWindow()
}

@Composable
private fun IslandWindow() {
    val state = rememberWindowState(position = WindowPosition(Alignment.TopCenter), size = DpSize(340.dp, 56.dp))
    Window(
        onCloseRequest = { Island.hidden = true }, state = state, title = "Aoto Island",
        undecorated = true, transparent = true, alwaysOnTop = true, resizable = false
    ) {
        MaterialTheme(colorScheme = thColorScheme()) {
            val s = Engine.current
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF2070A16)).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (s != null) {
                    Cover(s.thumb, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (Engine.error != null) "Gagal memutar" else s.artist, color = if (Engine.error != null) Bad else Mid, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White).clickable { Engine.toggle() }, contentAlignment = Alignment.Center) {
                        if (Engine.loading) CircularProgressIndicator(Modifier.size(16.dp), color = Color.Black, strokeWidth = 2.dp)
                        else Icon(if (Engine.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (Engine.playing) "Jeda" else "Putar", tint = Color.Black, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.size(32.dp).clip(CircleShape).clickable { Engine.next() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Box(Modifier.size(26.dp).clip(CircleShape).clickable { Island.hidden = true }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, "Sembunyikan", tint = Mid, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
