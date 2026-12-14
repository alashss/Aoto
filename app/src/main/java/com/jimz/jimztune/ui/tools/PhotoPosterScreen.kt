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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.jimz.jimztune.util.Cutout
import com.jimz.jimztune.util.PosterCard
import com.jimz.jimztune.util.PosterLayouts
import com.jimz.jimztune.util.PosterScene
import com.jimz.jimztune.util.PosterSpec
import com.jimz.jimztune.util.ShareImage
import com.jimz.jimztune.util.Slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val FORMATS = listOf("9:16" to (1080 to 1920), "4:5" to (1080 to 1350), "1:1" to (1080 to 1080), "16:9" to (1920 to 1080))
private val TABS = listOf("Foto", "Kartu", "Gaya", "Latar", "Efek", "Teks", "Live")
private val BG_COLORS = listOf(0xFF0B0B12.toInt(), 0xFF1E3A8A.toInt(), 0xFF7F1D1D.toInt(), 0xFF14532D.toInt(), 0xFF4C1D95.toInt(), 0xFFF5F0E6.toInt())

/** Studio Poster AOTO: foto sendiri + kartu lagu melayang, orang dipotong otomatis supaya kartu bisa di belakangnya. */
@Composable
fun PhotoPosterScreen(songs: List<SearchItem>, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = LocalCoverTheme.current.accent
    val player: PlayerViewModel = viewModel()

    val list = remember { mutableStateListOf<SearchItem>().apply { addAll(songs.take(4).ifEmpty { listOfNotNull(player.ui.current) }) } }
    val slots = remember { mutableStateListOf<Slot>() }
    var layoutKind by remember { mutableStateOf(0) }
    var fmt by remember { mutableStateOf(0) }
    var tab by remember { mutableStateOf(0) }
    var photo by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var cutout by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var cutting by remember { mutableStateOf(false) }
    var bgBlur by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var blurLevel by remember { mutableStateOf(0.5f) }
    var filter by remember { mutableStateOf(0) }
    var pScale by remember { mutableStateOf(1f) }
    var pDx by remember { mutableStateOf(0f) }
    var pDy by remember { mutableStateOf(0f) }
    var bgMode by remember { mutableStateOf(1) }
    var bgDim by remember { mutableStateOf(0.15f) }
    var bgColor by remember { mutableStateOf(BG_COLORS[0]) }
    var depth by remember { mutableStateOf(0) }
    var cardStyle by remember { mutableStateOf(CardArt.Style.KACA) }
    var tilt by remember { mutableStateOf(0f) }
    var shadow by remember { mutableStateOf(0.6f) }
    var cardGlow by remember { mutableStateOf(0.25f) }
    var vignette by remember { mutableStateOf(0.4f) }
    var grain by remember { mutableStateOf(0f) }
    var bloom by remember { mutableStateOf(0.3f) }
    var text by remember { mutableStateOf("") }
    var textX by remember { mutableStateOf(0.5f) }
    var textY by remember { mutableStateOf(0.1f) }
    var textSize by remember { mutableStateOf(90f) }
    var motion by remember { mutableStateOf(0) }
    var covers by remember { mutableStateOf<Map<String, android.graphics.Bitmap>>(emptyMap()) }
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var result by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var liveProgress by remember { mutableStateOf<Float?>(null) }
    var liveFile by remember { mutableStateOf<File?>(null) }

    fun toast(s: String) = android.widget.Toast.makeText(context, s, android.widget.Toast.LENGTH_SHORT).show()
    fun artist(s: SearchItem) = s.subtitle.substringBefore(" • ").trim()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val b = withContext(Dispatchers.IO) {
                try {
                    val req = coil.request.ImageRequest.Builder(context).data(uri).size(1280, 1280).allowHardware(false).build()
                    (coil.Coil.imageLoader(context).execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                } catch (_: Throwable) { null }
            }
            photo = b; cutout = null; pScale = 1f; pDx = 0f; pDy = 0f
            if (b != null) {
                cutting = true
                cutout = Cutout.person(b)
                cutting = false
                if (cutout == null) toast("Potong otomatis tidak tersedia, foto dipakai utuh") else bgMode = 1
            }
        }
    }

    LaunchedEffect(photo, blurLevel) {
        val p = photo
        bgBlur = if (p == null) null else withContext(Dispatchers.Default) { PosterScene.blur(p, (6 + blurLevel * 40).toInt()) }
    }
    LaunchedEffect(list.toList(), layoutKind) {
        val n = list.size
        slots.clear(); slots.addAll(PosterLayouts.arrange(layoutKind, n))
    }
    LaunchedEffect(list.toList()) {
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
    val cardBitmaps = remember(list.toList(), covers, cardStyle) {
        list.map { CardArt.render(context, cardStyle, it.title, artist(it), covers[it.id], accent.toArgb()) }
    }
    fun spec(w: Int, h: Int, forLive: Boolean = false): PosterSpec = PosterSpec(
        w, h, photo, cutout, bgBlur, filter, pScale, pDx, pDy, bgMode, bgDim, bgColor, accent.toArgb(),
        cardBitmaps.mapIndexedNotNull { i, b -> slots.getOrNull(i)?.let { PosterCard(b, it) } },
        depth, tilt, shadow, cardGlow, vignette, grain, bloom, text, textX, textY, textSize, Color.White.toArgb(), if (forLive) motion else motion
    )
    val (fw, fh) = FORMATS[fmt].second
    val key = listOf(slots.toList(), cardBitmaps, photo, cutout, bgBlur, filter, pScale, pDx, pDy, bgMode, bgDim, bgColor, depth, tilt, shadow, cardGlow, vignette, grain, bloom, text, textX, textY, textSize, fmt)
    LaunchedEffect(key) {
        delay(40)
        val k = 640f / maxOf(fw, fh)
        val sp = spec((fw * k).toInt(), (fh * k).toInt())
        preview = withContext(Dispatchers.Default) { PosterScene.still(sp) }
    }

    FullDialog(onClose = onClose) { insets ->
        Box(Modifier.fillMaxSize().background(Color(0xFF0B0B12)).padding(insets)) {
            val r = result
            if (r != null) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Hasil poster", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Image(r.asImageBitmap(), "Hasil", Modifier.fillMaxWidth(0.8f).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.FillWidth)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { ShareImage.share(context, r, "aoto_poster") }, modifier = Modifier.weight(1f)) { Text("Bagikan") }
                        OutlinedButton(onClick = { toast(if (ShareImage.saveToGallery(context, r, "aoto_poster")) "Tersimpan di galeri" else "Gagal menyimpan") }, modifier = Modifier.weight(1f)) { Text("Simpan") }
                    }
                    Spacer(Modifier.height(10.dp))
                    val lp = liveProgress; val lf = liveFile
                    if (lp != null) Text("Merekam foto Live… ${(lp * 100).roundToInt()}%", color = Color.White.copy(0.8f))
                    else if (lf == null) {
                        OutlinedButton(onClick = {
                            liveProgress = 0f
                            scope.launch {
                                val lk = 1280f / maxOf(fw, fh)
                                val lw = ((fw * lk).toInt() / 2) * 2; val lh = ((fh * lk).toInt() / 2) * 2
                                val f = withContext(Dispatchers.Default) { PosterScene.live(context, lw, lh, { w, h -> spec(w, h, true) }) { liveProgress = it } }
                                liveProgress = null; liveFile = f
                                if (f == null) toast("Perangkat ini gagal membuat video")
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Buat foto Live (gerak)") }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { PosterScene.shareVideo(context, lf) }, modifier = Modifier.weight(1f)) { Text("Bagikan Live") }
                            OutlinedButton(onClick = { toast(if (PosterScene.saveVideo(context, lf)) "Live tersimpan" else "Gagal menyimpan") }, modifier = Modifier.weight(1f)) { Text("Simpan Live") }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { result = null; liveFile = null }, modifier = Modifier.fillMaxWidth()) { Text("Atur ulang") }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Selesai") }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Studio Poster", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Tutup", color = Color.White.copy(0.7f), modifier = Modifier.clickable { onClose() }.padding(8.dp))
                    }
                    // pratinjau persis hasil akhir; kartu digeser/dicubit lewat lapisan sentuh transparan
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        val ar = fw.toFloat() / fh
                        val boxW = if (maxWidth / maxHeight > ar) maxHeight * ar else maxWidth
                        val boxH = boxW / ar
                        Box(Modifier.size(boxW, boxH).clip(RoundedCornerShape(12.dp)).background(Color(0xFF16161F))) {
                            preview?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                            val pw = with(LocalDensity.current) { boxW.toPx() }
                            val ph = with(LocalDensity.current) { boxH.toPx() }
                            cardBitmaps.forEachIndexed { i, bm ->
                                val s = slots.getOrNull(i) ?: return@forEachIndexed
                                val wPx = pw * PosterScene.CARD_FRAC * s.scale
                                val hPx = wPx * bm.height / bm.width
                                Box(
                                    Modifier
                                        .offset { IntOffset((s.x * pw - wPx / 2f).roundToInt(), (s.y * ph - hPx / 2f).roundToInt()) }
                                        .size(with(LocalDensity.current) { wPx.toDp() }, with(LocalDensity.current) { hPx.toDp() })
                                        .pointerInput(i, pw, ph) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val c = slots.getOrNull(i) ?: return@detectTransformGestures
                                                slots[i] = c.copy(
                                                    x = (c.x + pan.x / pw).coerceIn(0.03f, 0.97f), y = (c.y + pan.y / ph).coerceIn(0.03f, 0.9f),
                                                    scale = (c.scale * zoom).coerceIn(0.2f, 1.3f)
                                                )
                                            }
                                        }
                                )
                            }
                            if (cutting) Text("Memotong orang…", color = Color.White, modifier = Modifier.align(Alignment.Center).background(Color(0xAA000000), RoundedCornerShape(10.dp)).padding(12.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TABS.forEachIndexed { i, t -> OptionChip(t, tab == i, { tab = i }) }
                    }
                    Column(Modifier.height(170.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                        when (tab) {
                            0 -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(if (photo == null) "Pilih foto" else "Ganti foto") }
                                    FORMATS.forEachIndexed { i, f -> OptionChip(f.first, fmt == i, { fmt = i }) }
                                }
                                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PosterScene.filters.forEachIndexed { i, f -> OptionChip(f.label, filter == i, { filter = i }) }
                                }
                                Sl("Ukuran", pScale, 0.5f..2f) { pScale = it }
                                Sl("Geser kiri-kanan", pDx, -0.5f..0.5f) { pDx = it }
                                Sl("Geser atas-bawah", pDy, -0.5f..0.5f) { pDy = it }
                            }
                            1 -> {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PosterLayouts.names.forEachIndexed { i, n -> OptionChip(n, layoutKind == i, { layoutKind = i }) }
                                }
                                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OptionChip("Selang-seling", depth == 0, { depth = 0 }); OptionChip("Semua depan", depth == 1, { depth = 1 }); OptionChip("Semua belakang", depth == 2, { depth = 2 })
                                }
                                Text(if (cutout != null) "Geser kartu di gambar, cubit untuk ukuran." else "Pilih foto agar kartu bisa diselipkan di belakang orang.", color = Color.White.copy(0.55f), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    list.toList().forEach { s -> OptionChip(s.title.take(16) + "  ✕", true, { if (list.size > 1) list.remove(s) }) }
                                    val cur = player.ui.current
                                    if (list.size < 4 && cur != null && list.none { it.id == cur.id }) OptionChip("+ Lagu diputar", false, { list.add(cur) })
                                }
                            }
                            2 -> {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CardArt.Style.entries.forEach { s -> OptionChip(s.label, cardStyle == s, { cardStyle = s }) }
                                }
                                Sl("Miring 3D", tilt, 0f..40f) { tilt = it }
                                Sl("Bayangan", shadow, 0f..1f) { shadow = it }
                                Sl("Cahaya kartu", cardGlow, 0f..1f) { cardGlow = it }
                            }
                            3 -> {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OptionChip("Asli", bgMode == 0, { bgMode = 0 }); OptionChip("Kabur", bgMode == 1, { bgMode = 1 })
                                    OptionChip("Gradien", bgMode == 2, { bgMode = 2 }); OptionChip("Polos", bgMode == 3, { bgMode = 3 })
                                }
                                if (cutout == null) Text("Mode latar bekerja setelah orang berhasil dipotong.", color = Color.White.copy(0.55f), fontSize = 12.sp)
                                if (bgMode == 3) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BG_COLORS.forEach { cl -> Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(Color(cl)).clickable { bgColor = cl }) }
                                }
                                Sl("Gelap", bgDim, 0f..0.8f) { bgDim = it }
                                Sl("Kabur", blurLevel, 0f..1f) { blurLevel = it }
                            }
                            4 -> {
                                Sl("Vinyet", vignette, 0f..1f) { vignette = it }
                                Sl("Cahaya lembut", bloom, 0f..1f) { bloom = it }
                                Sl("Butiran film", grain, 0f..1f) { grain = it }
                            }
                            5 -> {
                                androidx.compose.material3.OutlinedTextField(value = text, onValueChange = { text = it.take(40) }, singleLine = true, label = { Text("Teks di poster") }, modifier = Modifier.fillMaxWidth())
                                Sl("Posisi kiri-kanan", textX, 0f..1f) { textX = it }
                                Sl("Posisi atas-bawah", textY, 0.05f..0.95f) { textY = it }
                                Sl("Ukuran teks", textSize, 40f..200f) { textSize = it }
                            }
                            else -> {
                                Text("Gerak foto Live (video MP4 yang berulang mulus)", color = Color.White.copy(0.7f), fontSize = 12.sp)
                                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PosterScene.motions.forEachIndexed { i, n -> OptionChip(n, motion == i, { motion = i }) }
                                }
                                Text("Paralaks: orang bergoyang, latar bergeser, kartu melayang. Orbit: kartu mengitari. Denyut: orang berdenyut pelan. Semua dengan kilau cahaya.", color = Color.White.copy(0.55f), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                    Button(
                        enabled = !busy && list.isNotEmpty() && !cutting,
                        onClick = {
                            busy = true
                            scope.launch {
                                val sp = spec(fw, fh)
                                result = withContext(Dispatchers.Default) { PosterScene.still(sp) }
                                liveFile = null; busy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).height(50.dp)
                    ) { Text(if (busy) "Membuat…" else "Generate poster") }
                }
            }
        }
    }
}

@Composable
private fun Sl(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(0.7f), fontSize = 12.sp, modifier = Modifier.size(width = 110.dp, height = 20.dp))
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f).height(32.dp))
    }
}
