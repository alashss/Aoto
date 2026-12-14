package com.jimz.jimztune.ui.tools

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.util.ShareImage
import com.jimz.jimztune.util.SongCode

/** Kode lagu ala Spotify: kode QR lagu yang sedang diputar, dan pemindai untuk memutar lagu dari kode orang lain. */
@Composable
fun SongCodeSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val player: PlayerViewModel = viewModel()
    val song = player.ui.current
    val qr = remember(song?.id) {
        song?.let { SongCode.qr(SongCode.link(it), 720, 0xFF111111.toInt(), 0xFFFFFFFF.toInt()) }
    }
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Kode lagu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                if (song != null) song.title else "Putar sebuah lagu dulu untuk membuat kodenya.",
                color = Color.White.copy(alpha = 0.7f), maxLines = 1
            )
            Spacer(Modifier.height(14.dp))
            if (qr != null) {
                Image(qr.asImageBitmap(), "Kode lagu", Modifier.size(230.dp).clip(RoundedCornerShape(20.dp)))
                Spacer(Modifier.height(6.dp))
                Text("Pindai kode ini dari Aoto, lagunya langsung main.", color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    SongCode.scan(context) { s ->
                        if (s != null) { SongCode.pending = s; onDismiss() }
                        else android.widget.Toast.makeText(context, "Bukan kode lagu Aoto", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }, modifier = Modifier.weight(1f)) { Text("Pindai kode") }
                OutlinedButton(enabled = qr != null, onClick = { qr?.let { ShareImage.share(context, it, "aoto_kode") } }, modifier = Modifier.weight(1f)) { Text("Bagikan kode") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
