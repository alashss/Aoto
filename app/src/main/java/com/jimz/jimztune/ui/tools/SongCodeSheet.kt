package com.jimz.jimztune.ui.tools

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.util.ShareImage
import com.jimz.jimztune.util.SongCode

/** Kode lagu ala Spotify: kode QR sebuah lagu, dan pemindai untuk memutar lagu dari kode orang lain. */
@Composable
fun SongCodeSheet(song: SearchItem? = null, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val player: PlayerViewModel = viewModel()
    val s = song ?: player.ui.current
    val qr = remember(s?.id) { s?.let { SongCode.code(it, 900) } }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val hit = SongCode.decodeImage(context, uri)
            if (hit != null) { SongCode.pending = hit; onDismiss() }
            else android.widget.Toast.makeText(context, "Tidak ada kode lagu Aoto di gambar itu", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    var showScan by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (showScan) QrScanDialog { showScan = false; onDismiss() }
    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Kode lagu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(s?.title ?: "Putar sebuah lagu dulu untuk membuat kodenya.", color = Color.White.copy(alpha = 0.7f), maxLines = 1)
            Spacer(Modifier.height(14.dp))
            if (qr != null) {
                Image(qr.asImageBitmap(), "Kode lagu", Modifier.fillMaxWidth().aspectRatio(qr.width.toFloat() / qr.height).clip(RoundedCornerShape(16.dp)))
                Spacer(Modifier.height(6.dp))
                Text("Pindai kode ini dari Aoto, lagunya langsung main.", color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { showScan = true }, modifier = Modifier.weight(1f)) { Text("Pindai kode") }
                OutlinedButton(enabled = qr != null, onClick = { qr?.let { ShareImage.share(context, it, "aoto_kode") } }, modifier = Modifier.weight(1f)) { Text("Bagikan kode") }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                Text("Dari galeri / tangkapan layar")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
