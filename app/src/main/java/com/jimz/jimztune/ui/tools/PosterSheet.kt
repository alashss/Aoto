package com.jimz.jimztune.ui.tools

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.player.hiRes
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.theme.AppTheme
import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.util.ShareImage
import com.jimz.jimztune.util.SongPoster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Poster Lagu: pilih gaya (Vinil, Tiket, Polaroid, Neon, Gelombang), tambahkan satu baris lirik, lalu bagikan atau simpan. */
@Composable
fun PosterSheet(onDismiss: () -> Unit) {
    val player: PlayerViewModel = viewModel()
    val song = player.ui.current
    val context = LocalContext.current
    val accent = AppTheme.colors.accent
    var style by remember { mutableStateOf(SongPoster.Style.VINYL) }
    var story by remember { mutableStateOf(false) }
    var lyric by remember { mutableStateOf("") }
    var cover by remember { mutableStateOf<Bitmap?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    val thumbs = remember { mutableStateListOf<Bitmap?>(null, null, null, null, null) }
    val title = song?.title ?: "Judul lagu"
    val artist = song?.subtitle?.substringBefore(" • ") ?: "Artis"

    LaunchedEffect(song?.thumbnailUrl) {
        val url = song?.thumbnailUrl ?: return@LaunchedEffect
        try {
            val req = coil.request.ImageRequest.Builder(context).data(url.hiRes()).allowHardware(false).build()
            cover = (coil.Coil.imageLoader(context).execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        } catch (_: Exception) {
        }
    }
    LaunchedEffect(cover) {
        SongPoster.Style.entries.forEachIndexed { i, s ->
            thumbs[i] = withContext(Dispatchers.Default) { SongPoster.render(s, accent.toArgb(), title, artist, null, cover, false, 0.16f) }
        }
    }
    LaunchedEffect(style, story, lyric, cover) {
        kotlinx.coroutines.delay(120)
        preview = withContext(Dispatchers.Default) { SongPoster.render(style, accent.toArgb(), title, artist, lyric.takeIf { it.isNotBlank() }, cover, story, 0.4f) }
    }
    suspend fun full(): Bitmap = withContext(Dispatchers.Default) {
        SongPoster.render(style, accent.toArgb(), title, artist, lyric.takeIf { it.isNotBlank() }, cover, story, 1f)
    }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
            ToolHeader(Icons.Rounded.Image, "Poster lagu", if (song == null) "Putar lagu dulu supaya posternya terisi" else "$title · $artist")
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SongPoster.Style.entries.forEachIndexed { i, s ->
                    val on = s == style
                    Column(
                        Modifier.weight(1f).clip(PackShape(12.dp)).background(if (on) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                            .border(if (on) 2.dp else 0.dp, if (on) accent else Color.Transparent, PackShape(12.dp))
                            .pressable { style = s }.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        thumbs[i]?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(0.8f).clip(PackShape(8.dp)), contentScale = ContentScale.Crop) }
                            ?: Box(Modifier.fillMaxWidth().aspectRatio(0.8f))
                        Text(s.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (on) accent else Color.White.copy(alpha = 0.7f), maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Kotak" to false, "Story" to true).forEach { (l, v) ->
                    Text(
                        l, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        color = if (story == v) Color.Black else Color.White,
                        modifier = Modifier.clip(PackShape(14.dp)).background(if (story == v) accent else Color.White.copy(alpha = 0.1f))
                            .pressable { story = v }.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = lyric, onValueChange = { lyric = it.take(70) }, singleLine = true,
                label = { Text("Satu baris lirik (opsional)") }, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            preview?.let {
                Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().clip(PackShape(18.dp)), contentScale = ContentScale.FillWidth)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Bagikan", fontWeight = FontWeight.Black, color = Color.Black,
                    modifier = Modifier.weight(1f).clip(PackShape(16.dp)).background(accent).pressable { scope.launch2 { ShareImage.share(context, full(), "poster") } }.padding(vertical = 14.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    "Simpan", fontWeight = FontWeight.Black, color = Color.White,
                    modifier = Modifier.weight(1f).clip(PackShape(16.dp)).background(Color.White.copy(alpha = 0.12f)).pressable {
                        scope.launch2 {
                            val ok = ShareImage.saveToGallery(context, full(), "aoto_poster")
                            Toast.makeText(context, if (ok) "Tersimpan di galeri" else "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                        }
                    }.padding(vertical = 14.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            Spacer(Modifier.height(26.dp))
        }
    }
}

private fun kotlinx.coroutines.CoroutineScope.launch2(block: suspend () -> Unit) {
    this.launch { block() }
}
