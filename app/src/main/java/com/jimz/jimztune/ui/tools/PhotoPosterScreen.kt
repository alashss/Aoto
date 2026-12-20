package com.jimz.jimztune.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewCarousel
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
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
private val TABS = listOf(
    Icons.Rounded.Image to "Foto",
    Icons.Rounded.ViewCarousel to "Kartu",
    Icons.Rounded.Palette to "Latar & efek",
    Icons.Rounded.TextFields to "Teks",
    Icons.Rounded.Videocam to "Gerak"
)
private val BG_COLORS = listOf(0xFF0B0B12.toInt(), 0xFF1E3A8A.toInt(), 0xFF7F1D1D.toInt(), 0xFF14532D.toInt(), 0xFF4C1D95.toInt(), 0xFFF5F0E6.toInt())

/** Poster foto: foto sendiri + kartu lagu melayang. Orang dipotong otomatis supaya kartu bisa berada di belakangnya. */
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
    var cardShape by remember { mutableStateOf(com.jimz.jimztune.util.CardThemed.Shape.LEBAR) }
    var cardTheme by remember { mutableStateOf(com.jimz.jimztune.util.CardThemed.Theme.KACA) }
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
    var cardMul by remember { mutableStateOf(1f) }
    var livePrev by remember { mutableStateOf(false) }
    var covers by remember { mutableStateOf<Map<String, android.graphics.Bitmap>>(emptyMap()) }
    var decorated by remember { mutableStateOf<List<android.graphics.Bitmap>>(emptyList()) }
    var layers by remember { mutableStateOf<Triple<android.graphics.Bitmap, android.graphics.Bitmap, android.graphics.Bitmap>?>(null) }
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
                    val req = coil.request.ImageRequest.Builder(context).data(uri).size(1800, 1800).allowHardware(false).build()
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
        delay(60)
        bgBlur = if (p == null) null else withContext(Dispatchers.Default) { PosterScene.blur(p, (6 + blurLevel * 40).toInt()) }
    }
    LaunchedEffect(list.toList(), layoutKind) { slots.clear(); slots.addAll(PosterLayouts.arrange(layoutKind, list.size)) }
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
    // kartu + bayangan/cahaya/miring dibakar sekali di sini; menggeser kartu tidak perlu menggambar ulang apa pun
    LaunchedEffect(list.toList(), covers, cardShape, cardTheme, tilt, shadow, cardGlow) {
        delay(50)
        val items = list.toList()
        decorated = withContext(Dispatchers.Default) {
            items.mapIndexed { i, it ->
                val base = com.jimz.jimztune.util.CardThemed.render(context, cardShape, cardTheme, it.title, artist(it), covers[it.id], accent.toArgb())
                PosterScene.decorate(base, tilt, shadow, cardGlow, accent.toArgb(), if (i % 2 == 0) 1 else -1)
            }
        }
    }
    fun spec(w: Int, h: Int): PosterSpec = PosterSpec(
        w, h, photo, cutout, bgBlur, filter, pScale, pDx, pDy, bgMode, bgDim, bgColor, accent.toArgb(),
        decorated.mapIndexedNotNull { i, b -> slots.getOrNull(i)?.let { PosterCard(b, it.copy(scale = it.scale * cardMul)) } }, depth,
        vignette, grain, bloom, text, textX, textY, textSize, Color.White.toArgb(), motion
    )
    val (fw, fh) = FORMATS[fmt].second

    FullDialog(onClose = onClose) { insets ->
        Box(
            Modifier.fillMaxSize()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF14101F), Color(0xFF07070C))))
                .padding(insets)
        ) {
            val r = result
            if (r != null) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Poster jadi", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Image(r.asImageBitmap(), "Hasil", Modifier.fillMaxWidth(0.8f).shadow(18.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.FillWidth)
                    Spacer(Modifier.height(16.dp))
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
                                val f = withContext(Dispatchers.Default) { PosterScene.live(context, fw, fh, { w, h -> spec(w, h) }) { liveProgress = it } }
                                liveProgress = null; liveFile = f
                                if (f == null) toast("Perangkat ini gagal membuat video")
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Buat foto Live (gerak)") }
                    } else {
                        Text("Foto Live siap", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = {
                                val mp = PosterScene.motionPhoto(context, r, lf)
                                if (mp != null) PosterScene.shareMotion(context, mp) else toast("Gagal membuat foto Live")
                            }, modifier = Modifier.weight(1f)) { Text("Bagikan foto Live") }
                            OutlinedButton(onClick = {
                                val mp = PosterScene.motionPhoto(context, r, lf)
                                toast(if (mp != null && PosterScene.saveMotion(context, mp)) "Tersimpan di Galeri (buka di Google Foto untuk melihat geraknya)" else "Gagal menyimpan")
                            }, modifier = Modifier.weight(1f)) { Text("Simpan foto Live") }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { PosterScene.shareVideo(context, lf) }, modifier = Modifier.weight(1f)) { Text("Bagikan video") }
                            OutlinedButton(onClick = { toast(if (PosterScene.saveVideo(context, lf)) "Video tersimpan" else "Gagal menyimpan") }, modifier = Modifier.weight(1f)) { Text("Simpan video") }
                        }
                        Text("WhatsApp/Instagram menampilkan foto Live sebagai foto diam. Untuk status/story, bagikan sebagai video.", color = Color.White.copy(0.5f), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { result = null; liveFile = null }, modifier = Modifier.fillMaxWidth()) { Text("Atur ulang") }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Selesai") }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.IconButton(onClick = onClose) { androidx.compose.material3.Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                        Text("Poster foto", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Button(
                            enabled = !busy && decorated.isNotEmpty() && !cutting,
                            onClick = {
                                busy = true
                                scope.launch {
                                    val sp = spec(fw, fh)
                                    result = withContext(Dispatchers.Default) { PosterScene.still(sp) }
                                    liveFile = null; busy = false
                                }
                            }
                        ) { Text(if (busy) "Membuat…" else "Buat poster") }
                    }
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                        val ar = fw.toFloat() / fh
                        val boxW = if (maxWidth / maxHeight > ar) maxHeight * ar else maxWidth
                        val boxH = boxW / ar
                        val dens = LocalDensity.current
                        val pw = with(dens) { boxW.toPx() }
                        val ph = with(dens) { boxH.toPx() }
                        // tiga lapisan (latar, orang, hiasan atas) sebesar layar: tajam, dan hanya digambar ulang saat pengaturan berubah
                        val lk = minOf(1f, 1400f / maxOf(pw, ph))
                        val lw = (pw * lk).toInt().coerceAtLeast(2); val lh = (ph * lk).toInt().coerceAtLeast(2)
                        val layerKey = listOf(photo, cutout, bgBlur, filter, pScale, pDx, pDy, bgMode, bgDim, bgColor, vignette, grain, bloom, text, textX, textY, textSize, fmt, lw, lh, depth)
                        LaunchedEffect(layerKey) {
                            delay(30)
                            val sp = spec(lw, lh)
                            layers = withContext(Dispatchers.Default) {
                                val a = android.graphics.Bitmap.createBitmap(lw, lh, android.graphics.Bitmap.Config.ARGB_8888)
                                PosterScene.drawBackground(android.graphics.Canvas(a), sp, null)
                                val b = android.graphics.Bitmap.createBitmap(lw, lh, android.graphics.Bitmap.Config.ARGB_8888)
                                PosterScene.drawPerson(android.graphics.Canvas(b), sp, null)
                                val c = android.graphics.Bitmap.createBitmap(lw, lh, android.graphics.Bitmap.Config.ARGB_8888)
                                PosterScene.drawOverlay(android.graphics.Canvas(c), sp, null)
                                Triple(a, b, c)
                            }
                        }
                        Box(Modifier.size(boxW, boxH).shadow(16.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Color(0xFF16161F))) {
                            val ly = layers
                            val sp0 = spec(2, 2)
                            val tr = androidx.compose.animation.core.rememberInfiniteTransition(label = "live")
                            val tAnim by tr.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3600, easing = androidx.compose.animation.core.LinearEasing)), label = "t")
                            val lt = if (livePrev) tAnim else null
                            val kp = minOf(pw, ph) / 1080f
                            val mo = if (lt != null) PosterScene.personMotion(motion, lt, kp) else null
                            val gm = if (lt != null) PosterScene.globalMotion(motion, lt, kp) else null
                            @Composable
                            fun CardImg(i: Int) {
                                val bm = decorated.getOrNull(i) ?: return
                                val sl0 = slots.getOrNull(i) ?: return
                                val sl = sl0.copy(scale = sl0.scale * cardMul)
                                val sc = PosterScene.cardScale(pw.toInt(), sl)
                                val wPx = bm.width * sc; val hPx = bm.height * sc
                                val cm = if (lt != null) PosterScene.cardMotion(motion, i, lt, kp) else null
                                Image(
                                    bm.asImageBitmap(), null,
                                    Modifier
                                        .offset { IntOffset((sl.x * pw - wPx / 2f).roundToInt(), (sl.y * ph - hPx / 2f).roundToInt()) }
                                        .size(with(dens) { wPx.toDp() }, with(dens) { hPx.toDp() })
                                        .graphicsLayer { translationX = cm?.get(0) ?: 0f; translationY = cm?.get(1) ?: 0f; rotationZ = sl.rot + (cm?.get(2) ?: 0f) },
                                    contentScale = ContentScale.FillBounds
                                )
                            }
                            Box(Modifier.fillMaxSize().graphicsLayer { if (gm != null) { translationX = gm[0]; translationY = gm[1]; rotationZ = gm[2]; scaleX = gm[3]; scaleY = gm[3] } }) {
                            if (ly != null) Image(
                                ly.first.asImageBitmap(), null,
                                Modifier.fillMaxSize().graphicsLayer { if (mo != null) { translationX = mo.bgDx; translationY = mo.bgDy; scaleX = mo.bgZoom; scaleY = mo.bgZoom } },
                                contentScale = ContentScale.FillBounds
                            )
                            decorated.indices.forEach { i -> if (PosterScene.isBehind(sp0, i)) CardImg(i) }
                            if (ly != null) Image(
                                ly.second.asImageBitmap(), null,
                                Modifier.fillMaxSize().graphicsLayer {
                                    if (mo != null) { translationX = mo.pDx; translationY = mo.pDy; rotationZ = mo.pRot; scaleX = mo.pScale; scaleY = mo.pScale; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.9f) }
                                },
                                contentScale = ContentScale.FillBounds
                            )
                            decorated.indices.forEach { i -> if (!PosterScene.isBehind(sp0, i)) CardImg(i) }
                            }
                            if (ly != null) Image(ly.third.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                            if (lt != null) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                drawIntoCanvas { cv -> PosterScene.drawSweep(cv.nativeCanvas, pw.toInt(), ph.toInt(), lt, kp, PosterScene.sparkleCount(motion)) }
                            }
                            // lapisan sentuh transparan di paling atas: menggeser/mencubit kartu tidak menggambar ulang gambar
                            decorated.indices.forEach { i ->
                                val sl = slots.getOrNull(i) ?: return@forEach
                                val bm = decorated[i]
                                val sc = PosterScene.cardScale(pw.toInt(), sl.copy(scale = sl.scale * cardMul))
                                val wPx = (bm.width - 260) * sc; val hPx = (bm.height - 260) * sc
                                Box(
                                    Modifier
                                        .offset { IntOffset((sl.x * pw - wPx / 2f).roundToInt(), (sl.y * ph - hPx / 2f).roundToInt()) }
                                        .size(with(dens) { wPx.toDp() }, with(dens) { hPx.toDp() })
                                        .pointerInput(i, pw, ph, cardMul) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val c = slots.getOrNull(i) ?: return@detectTransformGestures
                                                slots[i] = c.copy(
                                                    x = (c.x + pan.x / pw).coerceIn(0.03f, 0.97f), y = (c.y + pan.y / ph).coerceIn(0.03f, 0.93f),
                                                    scale = (c.scale * zoom).coerceIn(0.15f, 1.6f)
                                                )
                                            }
                                        }
                                )
                            }
                            if (cutting) Text("Memotong orang…", color = Color.White, modifier = Modifier.align(Alignment.Center).background(Color(0xAA000000), RoundedCornerShape(12.dp)).padding(14.dp))
                            if (photo == null) Text("Mulai dari tab Foto", color = Color.White.copy(0.85f), fontSize = 13.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp))
                        }
                    }
                    // dok tab
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(0.07f)).padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TABS.forEachIndexed { i, (e, l) ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (tab == i) accent.copy(alpha = 0.30f) else Color.Transparent)
                                    .clickable { tab = i }.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                androidx.compose.material3.Icon(e, null, tint = if (tab == i) Color.White else Color.White.copy(0.6f), modifier = Modifier.size(22.dp))
                                Text(l, fontSize = 11.sp, color = if (tab == i) Color.White else Color.White.copy(0.6f), maxLines = 1)
                            }
                        }
                    }
                    Column(Modifier.height(232.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
                        when (tab) {
                            0 -> {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(if (photo == null) "Pilih foto" else "Ganti foto") }
                                    FORMATS.forEachIndexed { i, f -> OptionChip(f.first, fmt == i, { fmt = i }) }
                                }
                                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PosterScene.filters.forEachIndexed { i, f -> OptionChip(f.label, filter == i, { filter = i }) }
                                }
                                Sl("Ukuran", pScale, 0.5f..2f, accent) { pScale = it }
                                Sl("Kiri-kanan", pDx, -0.5f..0.5f, accent) { pDx = it }
                                Sl("Atas-bawah", pDy, -0.5f..0.5f, accent) { pDy = it }
                            }
                            1 -> {
                                SecLabel("Susunan")
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PosterLayouts.names.forEachIndexed { i, n -> OptionChip(n, layoutKind == i, { layoutKind = i; slots.clear(); slots.addAll(PosterLayouts.arrange(i, list.size)) }) }
                                }
                                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OptionChip("Selang-seling", depth == 0, { depth = 0 }); OptionChip("Semua depan", depth == 1, { depth = 1 }); OptionChip("Semua belakang", depth == 2, { depth = 2 })
                                }
                                Text(if (cutout != null) "Seret kartu langsung di gambar, cubit untuk ukuran." else "Pilih foto dulu agar kartu bisa diselipkan di belakang orang.", color = Color.White.copy(0.55f), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    list.toList().forEach { s -> OptionChip(s.title.take(16) + "  ×", true, { if (list.size > 1) list.remove(s) }) }
                                    val cur = player.ui.current
                                    if (list.size < 4 && cur != null && list.none { it.id == cur.id }) OptionChip("+ Lagu diputar", false, { list.add(cur) })
                                }
                                SecLabel("Bentuk kartu")
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    com.jimz.jimztune.util.CardThemed.Shape.entries.forEach { s -> OptionChip(s.label, cardShape == s, { cardShape = s }) }
                                }
                                SecLabel("Tema kartu")
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    com.jimz.jimztune.util.CardThemed.Theme.entries.forEach { s -> OptionChip(s.label, cardTheme == s, { cardTheme = s }) }
                                }
                                Sl("Ukuran kartu", cardMul, 0.4f..1.6f, accent) { cardMul = it }
                                Sl("Miring 3D", tilt, 0f..40f, accent) { tilt = it }
                                Sl("Bayangan", shadow, 0f..1f, accent) { shadow = it }
                                Sl("Cahaya kartu", cardGlow, 0f..1f, accent) { cardGlow = it }
                            }
                            2 -> {
                                SecLabel("Latar")
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OptionChip("Asli", bgMode == 0, { bgMode = 0 }); OptionChip("Kabur", bgMode == 1, { bgMode = 1 })
                                    OptionChip("Gradien", bgMode == 2, { bgMode = 2 }); OptionChip("Polos", bgMode == 3, { bgMode = 3 })
                                }
                                if (cutout == null) Text("Mode latar aktif setelah orang berhasil dipotong.", color = Color.White.copy(0.55f), fontSize = 12.sp)
                                if (bgMode == 3) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BG_COLORS.forEach { cl -> Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(Color(cl)).clickable { bgColor = cl }) }
                                }
                                Sl("Gelap", bgDim, 0f..0.8f, accent) { bgDim = it }
                                Sl("Kabur", blurLevel, 0f..1f, accent) { blurLevel = it }
                                SecLabel("Efek")
                                Sl("Vinyet", vignette, 0f..1f, accent) { vignette = it }
                                Sl("Cahaya lembut", bloom, 0f..1f, accent) { bloom = it }
                                Sl("Butiran film", grain, 0f..1f, accent) { grain = it }
                            }
                            3 -> {
                                androidx.compose.material3.OutlinedTextField(value = text, onValueChange = { text = it.take(40) }, singleLine = true, label = { Text("Teks di poster") }, modifier = Modifier.fillMaxWidth())
                                Sl("Kiri-kanan", textX, 0f..1f, accent) { textX = it }
                                Sl("Atas-bawah", textY, 0.05f..0.95f, accent) { textY = it }
                                Sl("Ukuran", textSize, 40f..200f, accent) { textSize = it }
                            }
                            else -> {
                                SecLabel("Gerak foto Live")
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = { livePrev = !livePrev }) { Text(if (livePrev) "Hentikan pratinjau" else "Putar pratinjau gerak") }
                                    Text(PosterScene.motionInfo.getOrElse(motion) { "" }, color = Color.White.copy(0.6f), fontSize = 11.sp, modifier = Modifier.weight(1f))
                                }
                                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PosterScene.motions.forEachIndexed { i, n -> OptionChip(n, motion == i, { motion = i; livePrev = true }) }
                                }
                                Text("Hasilnya Motion Photo (foto yang bergerak di Google Foto) dan juga video MP4. Buat setelah menekan Buat poster.", color = Color.White.copy(0.5f), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Sl(label: String, value: Float, range: ClosedFloatingPointRange<Float>, accent: Color, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(0.7f), fontSize = 12.sp, modifier = Modifier.width(92.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.weight(1f).height(32.dp)
        )
    }
}

@Composable
private fun SecLabel(text: String) {
    Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
}
