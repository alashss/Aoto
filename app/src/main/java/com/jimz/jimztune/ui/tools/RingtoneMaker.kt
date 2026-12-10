package com.jimz.jimztune.ui.tools

import android.content.ContentValues
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.OptionChip
import com.jimz.jimztune.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

private const val MAX_SEC = 40f

private enum class Kind(val label: String, val ringtoneType: Int, val folder: String) {
    RING("Dering", RingtoneManager.TYPE_RINGTONE, Environment.DIRECTORY_RINGTONES),
    NOTIF("Notifikasi", RingtoneManager.TYPE_NOTIFICATION, Environment.DIRECTORY_NOTIFICATIONS),
    ALARM("Alarm", RingtoneManager.TYPE_ALARM, Environment.DIRECTORY_ALARMS)
}

/** Potong bagian lagu (maks 40 detik) tanpa mengubah kualitas, lalu simpan sebagai nada dering. Hanya lagu yang sudah diunduh. */
private fun trim(src: File, out: File, startMs: Long, endMs: Long): Boolean {
    val ex = MediaExtractor()
    try {
        ex.setDataSource(src.absolutePath)
        val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return false
        ex.selectTrack(track)
        val fmt = ex.getTrackFormat(track)
        val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
        val container = if (mime.contains("opus") || mime.contains("vorbis")) MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        val mux = MediaMuxer(out.absolutePath, container)
        val idx = mux.addTrack(fmt)
        mux.start()
        ex.seekTo(startMs * 1000, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val buf = ByteBuffer.allocate(1 shl 18)
        val info = android.media.MediaCodec.BufferInfo()
        var first = -1L
        while (true) {
            val n = ex.readSampleData(buf, 0)
            if (n < 0) break
            val t = ex.sampleTime
            if (t > endMs * 1000) break
            if (t >= startMs * 1000 - 50_000) {
                if (first < 0) first = t
                info.set(0, n, (t - first).coerceAtLeast(0), if (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                mux.writeSampleData(idx, buf, info)
            }
            ex.advance()
        }
        mux.stop(); mux.release()
        return first >= 0
    } catch (_: Exception) {
        return false
    } finally {
        ex.release()
    }
}

private fun save(ctx: android.content.Context, file: File, name: String, kind: Kind): Uri? {
    val webm = file.extension == "webm"
    val cv = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, name + if (webm) ".webm" else ".m4a")
        put(MediaStore.Audio.Media.TITLE, name)
        put(MediaStore.Audio.Media.MIME_TYPE, if (webm) "audio/webm" else "audio/mp4")
        put(MediaStore.Audio.Media.RELATIVE_PATH, kind.folder)
        put(MediaStore.Audio.Media.IS_RINGTONE, kind == Kind.RING)
        put(MediaStore.Audio.Media.IS_NOTIFICATION, kind == Kind.NOTIF)
        put(MediaStore.Audio.Media.IS_ALARM, kind == Kind.ALARM)
        put(MediaStore.Audio.Media.IS_MUSIC, false)
    }
    val uri = ctx.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cv) ?: return null
    return try {
        ctx.contentResolver.openOutputStream(uri)?.use { o -> file.inputStream().use { it.copyTo(o) } } ?: return null
        uri
    } catch (_: Exception) {
        ctx.contentResolver.delete(uri, null, null); null
    }
}

@Composable
fun RingtoneMakerSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val accent = AppTheme.colors.accent
    val scope = rememberCoroutineScope()
    val songs = AppGraph.downloads.songs
    var song by remember { mutableStateOf<SearchItem?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var durSec by remember { mutableStateOf(0f) }
    var range by remember { mutableStateOf(0f..20f) }
    var kind by remember { mutableStateOf(Kind.RING) }
    var busy by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    fun stop() { try { player?.stop() } catch (_: Exception) {}; player?.release(); player = null }
    DisposableEffect(Unit) { onDispose { stop() } }

    fun choose(s: SearchItem) {
        stop()
        val f = AppGraph.downloads.localFile(s.id) ?: run {
            Toast.makeText(ctx, "File unduhan tidak ditemukan", Toast.LENGTH_SHORT).show(); return
        }
        val d = try {
            MediaMetadataRetriever().use { it.setDataSource(f.absolutePath); (it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000f }
        } catch (_: Exception) { 0f }
        if (d < 3f) { Toast.makeText(ctx, "Tidak bisa membaca lagu ini", Toast.LENGTH_SHORT).show(); return }
        song = s; file = f; durSec = d
        range = 0f..minOf(20f, d)
    }

    fun preview() {
        val f = file ?: return
        stop()
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            mp.setDataSource(f.absolutePath)
            mp.prepare()
            mp.seekTo((range.start * 1000).toInt())
            mp.start()
            player = mp
            scope.launch {
                kotlinx.coroutines.delay(((range.endInclusive - range.start) * 1000).toLong())
                if (player === mp) stop()
            }
        } catch (_: Exception) {
            Toast.makeText(ctx, "Gagal memutar pratinjau", Toast.LENGTH_SHORT).show()
        }
    }

    fun make(apply: Boolean) {
        val f = file ?: return; val s = song ?: return
        if (busy) return
        if (apply && !Settings.System.canWrite(ctx)) {
            Toast.makeText(ctx, "Izinkan Aoto mengubah setelan sistem, lalu ulangi", Toast.LENGTH_LONG).show()
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        busy = true
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                val tmp = File(ctx.cacheDir, "ring_tmp." + if (f.extension == "webm") "webm" else "m4a")
                tmp.delete()
                val ok = trim(f, tmp, (range.start * 1000).toLong(), (range.endInclusive * 1000).toLong())
                val u = if (ok) save(ctx, tmp, "Aoto - " + s.title.take(40).replace(Regex("[^A-Za-z0-9 _-]"), ""), kind) else null
                tmp.delete(); u
            }
            busy = false
            if (uri == null) {
                Toast.makeText(ctx, "Gagal memotong lagu ini", Toast.LENGTH_SHORT).show()
            } else {
                if (apply) {
                    try { RingtoneManager.setActualDefaultRingtoneUri(ctx, kind.ringtoneType, uri) } catch (_: Exception) {}
                }
                Toast.makeText(ctx, if (apply) "Sudah dipasang sebagai nada ${kind.label.lowercase()}" else "Tersimpan di folder ${kind.folder}", Toast.LENGTH_LONG).show()
            }
        }
    }

    JimzBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text("Pembuat nada dering", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Hanya untuk lagu yang sudah diunduh. Potongan maksimal 40 detik.", color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            if (song == null) {
                if (songs.isEmpty()) Text("Belum ada lagu yang diunduh.", color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(vertical = 24.dp))
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(songs, key = { it.id }) { s ->
                        Column(Modifier.fillMaxWidth().clickable { choose(s) }.padding(vertical = 10.dp)) {
                            Text(s.title, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            Text(s.subtitle.substringBefore(" • "), maxLines = 1, color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                Text(song!!.title, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(12.dp))
                RangeSlider(
                    value = range,
                    onValueChange = { v ->
                        var a = v.start; var b = v.endInclusive
                        if (b - a > MAX_SEC) { if (a != range.start) b = a + MAX_SEC else a = b - MAX_SEC }
                        range = a..b
                    },
                    valueRange = 0f..durSec
                )
                Text("${fmt(range.start)} – ${fmt(range.endInclusive)}  (${(range.endInclusive - range.start).toInt()} dtk)", color = accent, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Kind.entries.forEach { k -> OptionChip(k.label, k == kind, { kind = k }) }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.OutlinedButton(onClick = { preview() }, modifier = Modifier.weight(1f)) { Text("Dengar") }
                    androidx.compose.material3.OutlinedButton(onClick = { make(false) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Simpan") }
                    androidx.compose.material3.Button(onClick = { make(true) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text(if (busy) "…" else "Pasang") }
                }
                Text("Ganti lagu", color = accent, modifier = Modifier.padding(top = 12.dp).clickable { stop(); song = null; file = null })
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun fmt(s: Float): String { val t = s.toInt(); return "%d:%02d".format(t / 60, t % 60) }
