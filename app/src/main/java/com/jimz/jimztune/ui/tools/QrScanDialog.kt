package com.jimz.jimztune.ui.tools

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.jimz.jimztune.ui.components.FullDialog
import com.jimz.jimztune.util.SongCode
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Pemindai kode lagu buatan sendiri (CameraX + zxing): bingkai persegi, garis pindai, senter, dan jalur galeri. */
@Composable
fun QrScanDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) perm.launch(Manifest.permission.CAMERA) }
    var torch by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    LaunchedEffect(torch, camera) { try { camera?.cameraControl?.enableTorch(torch) } catch (_: Exception) { } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val hit = SongCode.decodeImage(context, uri)
            if (hit != null) { SongCode.pending = hit; onClose() }
            else android.widget.Toast.makeText(context, "Tidak ada kode lagu Aoto di gambar itu", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    FullDialog(onClose = onClose) { insets ->
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (granted) {
                ScanCamera(
                    onCode = { raw ->
                        val hit = SongCode.parse(raw)
                        if (hit != null) { SongCode.pending = hit; onClose(); true }
                        else { android.widget.Toast.makeText(context, "Bukan kode lagu Aoto", android.widget.Toast.LENGTH_SHORT).show(); false }
                    },
                    onCamera = { camera = it }
                )
                ScanOverlay()
            } else {
                Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Izin kamera diperlukan untuk memindai kode lagu.", color = Color.White, fontSize = 15.sp)
                    Button(onClick = { perm.launch(Manifest.permission.CAMERA) }, modifier = Modifier.padding(top = 14.dp)) { Text("Izinkan kamera") }
                }
            }
            Column(Modifier.fillMaxSize().padding(insets).padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Pill("Tutup") { onClose() }
                    Box(Modifier.weight(1f))
                    Text("Pindai kode lagu", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Box(Modifier.weight(1f))
                    Pill(if (torch) "Senter: nyala" else "Senter") { torch = !torch }
                }
                Box(Modifier.weight(1f))
                Text(
                    "Arahkan kamera ke kode lagu Aoto", color = Color.White.copy(0.85f), fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.Center) {
                    Pill("Dari galeri / tangkapan layar") { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                }
            }
        }
    }
}

@Composable
private fun Pill(text: String, onClick: () -> Unit) {
    Text(
        text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(0.18f)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun ScanOverlay() {
    val t = rememberInfiniteTransition(label = "scan")
    val line by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse), label = "line")
    Canvas(Modifier.fillMaxSize()) {
        val side = minOf(size.width, size.height) * 0.68f
        val box = Rect(Offset((size.width - side) / 2f, size.height * 0.42f - side / 2f), Size(side, side))
        val r = 28.dp.toPx()
        val scrim = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addRoundRect(RoundRect(box, CornerRadius(r)))
        }
        drawPath(scrim, Color.Black.copy(alpha = 0.62f))
        // empat sudut penanda
        val len = 34.dp.toPx(); val sw = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        val c = Color.White
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            val p = Path().apply { moveTo(x, y + dy * len); lineTo(x, y + dy * r * 0.35f); quadraticBezierTo(x, y, x + dx * r * 0.35f, y); lineTo(x + dx * len, y) }
            drawPath(p, c, style = sw)
        }
        corner(box.left, box.top, 1f, 1f); corner(box.right, box.top, -1f, 1f)
        corner(box.left, box.bottom, 1f, -1f); corner(box.right, box.bottom, -1f, -1f)
        val y = box.top + 16.dp.toPx() + (box.height - 32.dp.toPx()) * line
        drawLine(Color.White.copy(0.9f), Offset(box.left + 18.dp.toPx(), y), Offset(box.right - 18.dp.toPx(), y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun ScanCamera(onCode: (String) -> Boolean, onCamera: (Camera) -> Unit) {
    val context = LocalContext.current
    val owner = remember(context) {
        var c: Context = context
        while (c !is LifecycleOwner && c is ContextWrapper) c = c.baseContext
        c as LifecycleOwner
    }
    val exec = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose { exec.shutdown() } }
    val busy = remember { AtomicBoolean(false) }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val pv = PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
            val fut = ProcessCameraProvider.getInstance(ctx)
            fut.addListener({
                try {
                    val provider = fut.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                    val reader = MultiFormatReader().apply {
                        setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE), DecodeHintType.TRY_HARDER to true))
                    }
                    analysis.setAnalyzer(exec) { img ->
                        try {
                            if (busy.get()) return@setAnalyzer
                            val plane = img.planes[0]
                            val buf = plane.buffer
                            val data = ByteArray(buf.remaining()); buf.get(data)
                            val src = PlanarYUVLuminanceSource(data, plane.rowStride, img.height, 0, 0, img.width, img.height, false)
                            var text = try { reader.decodeWithState(BinaryBitmap(HybridBinarizer(src))).text } catch (_: Exception) { null } finally { reader.reset() }
                            if (text == null) {
                                val id = try { com.jimz.jimztune.util.AotoCode.decodeLuma(data, plane.rowStride, img.width, img.height) } catch (_: Throwable) { null }
                                if (id != null) text = "aoto://s/$id"
                            }
                            val found = text
                            if (found != null && busy.compareAndSet(false, true)) {
                                pv.post {
                                    if (!onCode(found)) pv.postDelayed({ busy.set(false) }, 1500L)
                                }
                            }
                        } finally { img.close() }
                    }
                    provider.unbindAll()
                    onCamera(provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis))
                } catch (_: Exception) {
                    android.widget.Toast.makeText(ctx, "Kamera tidak bisa dibuka", android.widget.Toast.LENGTH_SHORT).show()
                }
            }, ContextCompat.getMainExecutor(ctx))
            pv
        }
    )
}
