package com.jimz.jimztune.ui.social

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Penyunting gambar sebelum dikirim: pangkas, putar, keterangan (foto) atau teks di gambar (stiker). */
internal enum class EditMode { Photo, Sticker }

/** Ukuran huruf teks stiker sebagai pecahan lebar gambar; mengecil kalau teksnya panjang. */
internal fun stickerTextFrac(text: String): Float = minOf(0.13f, 0.92f / (0.58f * maxOf(text.length, 1)))

internal object ImageEdit {
    /** Membuka gambar (maks [maxDim] px sisi terpanjang) dan memutarnya sesuai EXIF kamera. */
    fun decode(ctx: Context, uri: Uri, maxDim: Int): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
        val raw = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        if (raw == null) null else {
            val orientation = try {
                ctx.contentResolver.openInputStream(uri)?.use {
                    android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
                } ?: android.media.ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) { android.media.ExifInterface.ORIENTATION_NORMAL }
            val deg = when (orientation) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (deg == 0f) raw else rotate(raw, deg)
        }
    } catch (_: Exception) { null }

    fun rotate(b: Bitmap, deg: Float): Bitmap {
        val m = Matrix().apply { postRotate(deg) }
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
    }

    /** Memotong area ([l],[t],[w],[h]) dari [b] ke bitmap berukuran [outW]x[outH], dengan teks opsional di bawah. */
    fun render(b: Bitmap, l: Float, t: Float, w: Float, h: Float, outW: Int, outH: Int, text: String = ""): Bitmap {
        val li = l.toInt().coerceIn(0, b.width - 1)
        val ti = t.toInt().coerceIn(0, b.height - 1)
        val wi = w.toInt().coerceIn(1, b.width - li)
        val hi = h.toInt().coerceIn(1, b.height - ti)
        val res = Bitmap.createBitmap(outW.coerceAtLeast(1), outH.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(res)
        c.drawBitmap(b, Rect(li, ti, li + wi, ti + hi), Rect(0, 0, res.width, res.height), Paint(Paint.FILTER_BITMAP_FLAG))
        if (text.isNotBlank()) {
            val size = res.width * stickerTextFrac(text)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                strokeJoin = Paint.Join.ROUND
            }
            val x = res.width / 2f
            val y = res.height * 0.93f
            p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.16f; p.color = android.graphics.Color.BLACK
            c.drawText(text, x, y, p)
            p.style = Paint.Style.FILL; p.color = android.graphics.Color.WHITE
            c.drawText(text, x, y, p)
        }
        return res
    }
}

private val CHIPS = listOf("asli" to "Asli", "1:1" to "1:1", "4:5" to "4:5", "5:4" to "5:4", "16:9" to "16:9")

@Composable
private fun CaptionBar(value: String, onChange: (String) -> Unit, hint: String, max: Int, busy: Boolean, canSend: Boolean, onSend: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.1f)).padding(horizontal = 16.dp, vertical = 11.dp)) {
            if (value.isEmpty()) Text(hint, color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
            BasicTextField(
                value = value, onValueChange = { onChange(it.take(max)) }, maxLines = 4,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Box(
            Modifier.padding(start = 10.dp).size(46.dp).clip(CircleShape).background(if (canSend && !busy) Color(0xFF2F7BFF) else Color.White.copy(alpha = 0.15f))
                .clickable(enabled = canSend && !busy, onClick = onSend),
            Alignment.Center
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else Icon(Icons.Rounded.Send, "Kirim", tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun MediaEditorDialog(uri: Uri, mode: EditMode, onCancel: () -> Unit, onDone: suspend (Bitmap, String) -> String?) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val sticker = mode == EditMode.Sticker
    var bmp by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(uri) { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    var aspectKey by remember { mutableStateOf(if (sticker) "1:1" else "asli") }
    var caption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        val b = withContext(Dispatchers.IO) { ImageEdit.decode(ctx, uri, 2000) }
        if (b == null) failed = true else bmp = b
    }

    fun aspectOf(b: Bitmap): Float = when (aspectKey) {
        "1:1" -> 1f
        "4:5" -> 0.8f
        "5:4" -> 1.25f
        "16:9" -> 16f / 9f
        else -> b.width.toFloat() / b.height
    }

    fun frame(b: Bitmap): Size {
        if (area.width == 0 || area.height == 0) return Size.Zero
        val a = aspectOf(b)
        val maxW = area.width - 48f
        val maxH = area.height - 24f
        val w = minOf(maxW, maxH * a)
        return Size(w, w / a)
    }

    fun baseScale(b: Bitmap, f: Size) = maxOf(f.width / b.width, f.height / b.height)

    fun clamp(b: Bitmap, f: Size, z: Float, o: Offset): Offset {
        val s = baseScale(b, f) * z
        val mx = ((b.width * s - f.width) / 2f).coerceAtLeast(0f)
        val my = ((b.height * s - f.height) / 2f).coerceAtLeast(0f)
        return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
    }

    fun submit() {
        val b = bmp ?: return
        if (busy) return
        val f = frame(b)
        if (f.width <= 0f) return
        busy = true; err = null
        val s = baseScale(b, f) * zoom
        val o = clamp(b, f, zoom, off)
        val srcW = f.width / s
        val srcH = f.height / s
        val srcL = (b.width * s - f.width) / (2f * s) - o.x / s
        val srcT = (b.height * s - f.height) / (2f * s) - o.y / s
        val text = if (sticker) caption.trim() else ""
        val note = if (sticker) "" else caption.trim()
        scope.launch {
            val out = withContext(Dispatchers.Default) {
                if (sticker) ImageEdit.render(b, srcL, srcT, srcW, srcH, 512, 512, text)
                else {
                    val sc = minOf(1f, 1280f / maxOf(srcW, srcH))
                    ImageEdit.render(b, srcL, srcT, srcW, srcH, (srcW * sc).toInt(), (srcH * sc).toInt())
                }
            }
            val e = onDone(out, note)
            busy = false
            if (e == null) onCancel() else err = e
        }
    }

    Dialog(onDismissRequest = { if (!busy) onCancel() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF07080F)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Batal", color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = !busy) { onCancel() }.padding(horizontal = 12.dp, vertical = 8.dp))
                Text(
                    if (sticker) "Buat stiker" else "Kirim foto", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text("⟳ Putar", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = bmp != null && !busy) {
                    val b = bmp ?: return@clickable
                    bmp = ImageEdit.rotate(b, 90f); zoom = 1f; off = Offset.Zero
                }.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .pointerInput(bmp, aspectKey) {
                        detectTransformGestures { _, pan, z, _ ->
                            val b = bmp ?: return@detectTransformGestures
                            val f = frame(b)
                            if (f.width == 0f) return@detectTransformGestures
                            zoom = (zoom * z).coerceIn(1f, 6f)
                            off = clamp(b, f, zoom, off + pan)
                        }
                    }
                    .onSizeChanged { area = it },
                contentAlignment = Alignment.Center
            ) {
                val b = bmp
                if (b == null) {
                    Text(if (failed) "Gambar tidak bisa dibuka" else "Memuat…", color = Color.White.copy(alpha = 0.6f))
                } else {
                    val img = remember(b) { b.asImageBitmap() }
                    Canvas(Modifier.fillMaxSize()) {
                        val f = frame(b)
                        if (f.width == 0f) return@Canvas
                        val s = baseScale(b, f) * zoom
                        val o = clamp(b, f, zoom, off)
                        val dw = b.width * s
                        val dh = b.height * s
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dst = IntOffset((cx - dw / 2f + o.x).toInt(), (cy - dh / 2f + o.y).toInt())
                        val dstSize = IntSize(dw.toInt(), dh.toInt())
                        val fl = cx - f.width / 2f
                        val ft = cy - f.height / 2f
                        drawImage(img, dstOffset = dst, dstSize = dstSize, alpha = 0.3f, filterQuality = FilterQuality.Medium)
                        val path = Path().apply {
                            addRoundRect(RoundRect(fl, ft, fl + f.width, ft + f.height, 24f, 24f))
                        }
                        clipPath(path) {
                            drawImage(img, dstOffset = dst, dstSize = dstSize, filterQuality = FilterQuality.High)
                            val gl = Color.White.copy(alpha = 0.22f)
                            for (i in 1..2) {
                                drawLine(gl, Offset(fl + f.width * i / 3f, ft), Offset(fl + f.width * i / 3f, ft + f.height), 1.5f)
                                drawLine(gl, Offset(fl, ft + f.height * i / 3f), Offset(fl + f.width, ft + f.height * i / 3f), 1.5f)
                            }
                        }
                        drawRoundRect(Color.White, Offset(fl, ft), Size(f.width, f.height), CornerRadius(24f, 24f), style = Stroke(3f))
                    }
                    val txt = caption.trim()
                    if (sticker && txt.isNotEmpty()) {
                        val f = frame(b)
                        if (f.width > 0f) with(density) {
                            Box(Modifier.size(f.width.toDp(), f.height.toDp()), Alignment.BottomCenter) {
                                Text(
                                    txt, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false,
                                    fontSize = (f.width * stickerTextFrac(txt)).toSp(),
                                    style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 0f), 10f)),
                                    modifier = Modifier.padding(bottom = (f.height * 0.07f).toDp())
                                )
                            }
                        }
                    }
                }
            }
            if (!sticker) Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CHIPS.forEach { (k, label) ->
                    Text(
                        label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(if (aspectKey == k) Color(0xFF2F7BFF) else Color.White.copy(alpha = 0.1f))
                            .clickable { aspectKey = k; zoom = 1f; off = Offset.Zero }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            } else Text("Geser dan cubit untuk memotong", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
            val e = err
            if (e != null) Text(e, color = Color(0xFFFF7A7A), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp))
            CaptionBar(
                caption, { caption = it },
                if (sticker) "Tulis teks di stiker (opsional)" else "Tambahkan keterangan…",
                if (sticker) 24 else 250, busy, bmp != null, ::submit
            )
        }
    }
}

/** Video belum bisa dipangkas di sini; cukup tambah keterangan lalu kirim. */
@Composable
internal fun VideoSendDialog(onCancel: () -> Unit, onDone: suspend (String) -> String?) {
    val scope = rememberCoroutineScope()
    var caption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = { if (!busy) onCancel() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF07080F)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Batal", color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = !busy) { onCancel() }.padding(horizontal = 12.dp, vertical = 8.dp))
                Text("Kirim video", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.size(64.dp))
            }
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(88.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)), Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, "Video", tint = Color.White, modifier = Modifier.size(54.dp))
                    }
                    Text("Video siap dikirim (maks 20 MB)", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
                }
            }
            val e = err
            if (e != null) Text(e, color = Color(0xFFFF7A7A), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp))
            CaptionBar(caption, { caption = it }, "Tambahkan keterangan…", 250, busy, true) {
                if (!busy) {
                    busy = true; err = null
                    scope.launch {
                        val r = onDone(caption.trim())
                        busy = false
                        if (r == null) onCancel() else err = r
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
