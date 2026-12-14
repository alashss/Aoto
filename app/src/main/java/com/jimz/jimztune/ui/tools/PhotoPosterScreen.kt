package com.jimz.jimztune.ui.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.components.FullDialog
import com.jimz.jimztune.ui.components.OptionChip
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import com.jimz.jimztune.util.CardArt
import com.jimz.jimztune.util.PosterCard
import com.jimz.jimztune.util.PosterScene
import com.jimz.jimztune.util.ShareImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt


/** Poster foto: pilih foto, taruh sampai 4 kartu lagu melayang, atur posisi lalu Generate. Ada versi Live (video). */
@Composable
fun PhotoPosterScreen(songs: List<SearchItem>, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = LocalCoverTheme.current.accent
    val player: PlayerViewModel = viewModel()

    val list = remember { mutableStateListOf<SearchItem>().apply { addAll(songs.take(4).ifEmpty { listOfNotNull(player.ui.current) }) } }
    val pos = remember { mutableStateListOf<MutableState3>() }
    var photo by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var glow by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var filter by remember { mutableStateOf(0) }
    var cardStyle by remember { mutableStateOf(CardArt.Style.KACA) }
    var covers by remember { mutableStateOf<Map<String, android.graphics.Bitmap>>(emptyMap()) }
    var result by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var liveProgress by remember { mutableStateOf<Float?>(null) }
    var liveFile by remember { mutableStateOf<File?>(null) }
    var pw by remember { mutableStateOf(1) }
    var ph by remember { mutableStateOf(1) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val b = withContext(Dispatchers.IO) {
                try {
                    val req = coil.request.ImageRequest.Builder(context).data(uri).size(1600, 2000).allowHardware(false).build()
                    (coil.Coil.imageLoader(context).execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                } catch (_: Throwable) { null }
            }
            photo = b
            glow = b?.let { withContext(Dispatchers.Default) { PosterScene.softGlow(it) } }
        }
    }

    LaunchedEffect(list.toList()) {
        // posisi awal tersebar rapi di separuh bawah foto
        while (pos.size < list.size) {
            val i = pos.size
            pos.add(MutableState3(mutableStateOf(0.5f), mutableStateOf(0.62f + i * 0.13f - (list.size - 1) * 0.065f), mutableStateOf(1f), if (i % 2 == 0) -3f else 3f))
        }
        while (pos.size > list.size) pos.removeAt(pos.size - 1)
        list.forEach { s ->
            if (covers[s.id] == null && s.thumbnailUrl != null) {
                try {
                    val req = coil.request.ImageRequest.Builder(context).data(s.thumbnailUrl).allowHardware(false).build()
                    val bm = (coil.Coil.imageLoader(context).execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                    if (bm != null) covers = covers + (s.id to bm)
                } catch (_: Throwable) {}
            }
        }
    }

    fun artist(s: SearchItem) = s.subtitle.substringBefore(" • ").trim()
    val cardBitmaps = remember(list.toList(), covers, cardStyle) {
        list.map { CardArt.render(context, cardStyle, it.title, artist(it), covers[it.id], accent.toArgb()) }
    }
    fun cards(): List<PosterCard> = cardBitmaps.mapIndexedNotNull { i, b ->
        val p = pos.getOrNull(i) ?: return@mapIndexedNotNull null
        PosterCard(b, p.x.value, p.y.value, p.s.value, p.rot)
    }

    FullDialog(onClose = onClose) { insets ->
        Box(Modifier.fillMaxSize().background(Color(0xFF0B0B12)).padding(insets)) {
            val r = result
            if (r != null) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Hasil poster", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Image(r.asImageBitmap(), "Hasil", Modifier.fillMaxWidth(0.82f).aspectRatio(4f / 5f).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Fit)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { ShareImage.share(context, r, "aoto_poster") }, modifier = Modifier.weight(1f)) { Text("Bagikan") }
                        OutlinedButton(onClick = {
                            val ok = ShareImage.saveToGallery(context, r, "aoto_poster")
                            android.widget.Toast.makeText(context, if (ok) "Tersimpan di galeri" else "Gagal menyimpan", android.widget.Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.weight(1f)) { Text("Simpan") }
                    }
                    Spacer(Modifier.height(10.dp))
                    val lp = liveProgress
                    val lf = liveFile
                    if (lp != null) {
                        Text("Merekam versi live… ${(lp * 100).roundToInt()}%", color = Color.White.copy(0.8f))
                    } else if (lf == null) {
                        OutlinedButton(onClick = {
                            liveProgress = 0f
                            scope.launch {
                                val f = withContext(Dispatchers.Default) {
                                    PosterScene.live(context, photo, glow, filter, accent.toArgb(), cards()) { liveProgress = it }
                                }
                                liveProgress = null
                                liveFile = f
                                if (f == null) android.widget.Toast.makeText(context, "Perangkat ini gagal membuat video", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Buat versi Live (video)") }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { PosterScene.shareVideo(context, lf) }, modifier = Modifier.weight(1f)) { Text("Bagikan video") }
                            OutlinedButton(onClick = {
                                val ok = PosterScene.saveVideo(context, lf)
                                android.widget.Toast.makeText(context, if (ok) "Video tersimpan" else "Gagal menyimpan", android.widget.Toast.LENGTH_SHORT).show()
                            }, modifier = Modifier.weight(1f)) { Text("Simpan video") }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { result = null; liveFile = null }, modifier = Modifier.fillMaxWidth()) { Text("Atur ulang posisi") }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Selesai") }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Poster foto", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Tutup", color = Color.White.copy(0.7f), modifier = Modifier.clickable { onClose() }.padding(8.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    // pratinjau 4:5; geser dan cubit kartu untuk mengatur
                    Box(
                        Modifier.fillMaxWidth(0.86f).align(Alignment.CenterHorizontally).aspectRatio(4f / 5f).clip(RoundedCornerShape(14.dp))
                            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(accent, Color(0xFF0B0B12))))
                            .onSizeChanged { pw = it.width.coerceAtLeast(1); ph = it.height.coerceAtLeast(1) }
                    ) {
                        photo?.let {
                            Image(
                                it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                                colorFilter = PosterScene.filters[filter].m?.let { m -> ColorFilter.colorMatrix(ColorMatrix(m)) }
                            )
                        }
                        if (photo == null) Text("Pilih foto dulu (atau pakai latar warna)", color = Color.White.copy(0.8f), modifier = Modifier.align(Alignment.Center).padding(20.dp))
                        cardBitmaps.forEachIndexed { i, bm ->
                            val p = pos.getOrNull(i) ?: return@forEachIndexed
                            val wPx = pw * PosterScene.CARD_FRAC * p.s.value
                            val hPx = wPx * bm.height / bm.width
                            Image(
                                bm.asImageBitmap(), null,
                                Modifier
                                    .offset { IntOffset((p.x.value * pw - wPx / 2f).roundToInt(), (p.y.value * ph - hPx / 2f).roundToInt()) }
                                    .width(with(LocalDensity.current) { wPx.toDp() })
                                    .pointerInput(i) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            p.x.value = (p.x.value + pan.x / pw).coerceIn(0.05f, 0.95f)
                                            p.y.value = (p.y.value + pan.y / ph).coerceIn(0.05f, 0.88f)
                                            p.s.value = (p.s.value * zoom).coerceIn(0.4f, 1.25f)
                                        }
                                    }
                                    .graphicsLayer { rotationZ = p.rot }
                            )
                        }
                        Text("AOTO", color = Color.White.copy(0.9f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Geser kartu untuk memindah, cubit untuk memperbesar.", color = Color.White.copy(0.55f), fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (photo == null) "Pilih foto" else "Ganti foto") }
                    Spacer(Modifier.height(10.dp))
                    Label("Filter")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PosterScene.filters.forEachIndexed { i, f -> OptionChip(f.label, filter == i, { filter = i }) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Label("Gaya kartu")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardArt.Style.entries.forEach { s -> OptionChip(s.label, cardStyle == s, { cardStyle = s }) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Label("Lagu (${list.size}/4)")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        list.toList().forEach { s -> OptionChip(s.title.take(18) + "  ✕", true, { if (list.size > 1) list.remove(s) }) }
                        val cur = player.ui.current
                        if (list.size < 4 && cur != null && list.none { it.id == cur.id }) OptionChip("+ Lagu diputar", false, { list.add(cur) })
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        enabled = !busy && list.isNotEmpty(),
                        onClick = {
                            busy = true
                            scope.launch {
                                val cs = cards()
                                result = withContext(Dispatchers.Default) { PosterScene.still(1080, 1350, photo, glow, filter, accent.toArgb(), cs) }
                                liveFile = null
                                busy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text(if (busy) "Membuat…" else "Generate poster") }
                }
            }
        }
    }
}

private class MutableState3(val xs: androidx.compose.runtime.MutableState<Float>, val ys: androidx.compose.runtime.MutableState<Float>, val ss: androidx.compose.runtime.MutableState<Float>, val rot: Float) {
    val x get() = xs
    val y get() = ys
    val s get() = ss
}

@Composable
private fun Label(t: String) {
    Text(t, color = Color.White.copy(0.55f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
}
