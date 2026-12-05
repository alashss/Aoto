package com.jimz.jimztune.ui.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Slider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jimz.jimztune.ui.components.PillTextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Atur posisi foto sebelum dipasang: geser dan cubit (atau slider) untuk memilih bagian yang tampil di bingkai.
 * [circle] = true untuk foto profil (bingkai bulat), false untuk banner (bingkai persegi panjang dengan rasio [aspect]).
 * Hasilnya JPEG hasil potong di cache, dikirim lewat [onApply].
 */
@Composable
fun ImageAdjustDialog(uri: Uri, circle: Boolean, aspect: Float, title: String, onCancel: () -> Unit, onApply: (Uri) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bmp by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(uri) { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(uri) {
        val b = withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 2400 || bounds.outHeight / sample > 2400) sample *= 2
                val o = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            } catch (_: Exception) {
                null
            }
        }
        if (b == null) failed = true else bmp = b
    }

    fun frame(): Size {
        if (area.width == 0) return Size.Zero
        return if (circle) {
            val side = minOf(area.width * 0.82f, area.height * 0.9f)
            Size(side, side)
        } else {
            val w = area.width - 48f
            Size(w, w / aspect)
        }
    }

    fun baseScale(b: Bitmap, f: Size) = maxOf(f.width / b.width, f.height / b.height)

    fun clamp(b: Bitmap, f: Size, z: Float, o: Offset): Offset {
        val s = baseScale(b, f) * z
        val mx = ((b.width * s - f.width) / 2f).coerceAtLeast(0f)
        val my = ((b.height * s - f.height) / 2f).coerceAtLeast(0f)
        return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
    }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF07080F)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Batal", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp, modifier = Modifier.padding(8.dp).clickableSimple(onCancel))
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.padding(horizontal = 24.dp))
            }
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .pointerInput(bmp) {
                        detectTransformGestures { _, pan, z, _ ->
                            val b = bmp ?: return@detectTransformGestures
                            val f = frame()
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
                        val f = frame()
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
                        drawImage(img, dstOffset = dst, dstSize = dstSize, alpha = 0.32f, filterQuality = FilterQuality.Medium)
                        val path = Path().apply {
                            if (circle) addOval(androidx.compose.ui.geometry.Rect(fl, ft, fl + f.width, ft + f.height))
                            else addRoundRect(androidx.compose.ui.geometry.RoundRect(fl, ft, fl + f.width, ft + f.height, 28f, 28f))
                        }
                        clipPath(path) {
                            drawImage(img, dstOffset = dst, dstSize = dstSize, filterQuality = FilterQuality.High)
                            // Garis bantu sepertiga
                            val gl = Color.White.copy(alpha = 0.22f)
                            for (i in 1..2) {
                                drawLine(gl, Offset(fl + f.width * i / 3f, ft), Offset(fl + f.width * i / 3f, ft + f.height), 1.5f)
                                drawLine(gl, Offset(fl, ft + f.height * i / 3f), Offset(fl + f.width, ft + f.height * i / 3f), 1.5f)
                            }
                        }
                        if (circle) drawOval(Color.White, Offset(fl, ft), Size(f.width, f.height), style = Stroke(3f))
                        else drawRoundRect(Color.White, Offset(fl, ft), Size(f.width, f.height), androidx.compose.ui.geometry.CornerRadius(28f, 28f), style = Stroke(3f))
                    }
                }
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text("Geser dan cubit untuk mengatur posisi", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Zoom", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(end = 12.dp))
                    Slider(
                        value = zoom, onValueChange = { z ->
                            zoom = z
                            val b = bmp
                            if (b != null) off = clamp(b, frame(), z, off)
                        }, valueRange = 1f..6f, modifier = Modifier.weight(1f)
                    )
                    Text("${(zoom * 100).toInt()}%", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(start = 12.dp))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    PillTextButton("Atur ulang", onClick = { zoom = 1f; off = Offset.Zero }, modifier = Modifier.weight(1f), primary = false)
                    PillTextButton(if (busy) "Memproses…" else "Terapkan", onClick = {
                        val b = bmp ?: return@PillTextButton
                        if (busy) return@PillTextButton
                        busy = true
                        val f = frame()
                        val s = baseScale(b, f) * zoom
                        val o = clamp(b, f, zoom, off)
                        scope.launch {
                            val out = withContext(Dispatchers.Default) {
                                val outW = if (aspect >= 1.5f) 1500 else 768
                                val outH = (outW / aspect).toInt()
                                val srcW = f.width / s
                                val srcH = f.height / s
                                val srcL = (b.width * s - f.width) / (2f * s) - o.x / s
                                val srcT = (b.height * s - f.height) / (2f * s) - o.y / s
                                val res = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                                val c = android.graphics.Canvas(res)
                                c.drawColor(android.graphics.Color.BLACK)
                                c.drawBitmap(
                                    b,
                                    android.graphics.Rect(srcL.toInt(), srcT.toInt(), (srcL + srcW).toInt(), (srcT + srcH).toInt()),
                                    android.graphics.Rect(0, 0, outW, outH),
                                    android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
                                )
                                val file = File(context.cacheDir, "adjust_${System.currentTimeMillis()}.jpg")
                                file.outputStream().use { res.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                                Uri.fromFile(file)
                            }
                            busy = false
                            onApply(out)
                        }
                    }, modifier = Modifier.weight(1f), enabled = bmp != null && !busy)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

private fun Modifier.clickableSimple(onClick: () -> Unit): Modifier =
    this.then(Modifier.pointerInput(Unit) { detectTapGestures { onClick() } })
