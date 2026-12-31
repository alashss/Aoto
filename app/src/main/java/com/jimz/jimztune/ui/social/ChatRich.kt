package com.jimz.jimztune.ui.social

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.cloud.CloudApi
import com.jimz.jimztune.data.social.RoomApi
import com.jimz.jimztune.data.social.RoomSession
import com.jimz.jimztune.data.social.SocialNav
import com.jimz.jimztune.data.social.SocialPage
import com.jimz.jimztune.player.PlayerViewModel
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Pesan kaya di chat: foto, video, voice note, stiker, dan ajakan room. Semuanya disimpan sebagai teks biasa
 * (`[[jenis:isi]]`) di kolom pesan yang sudah ada, jadi server pesan tidak perlu diubah. File foto/video/voice
 * diunggah ke bucket publik `chat-media` (lihat docs/chat-media.sql).
 */
internal sealed class Rich {
    data class Img(val url: String, val caption: String = "") : Rich()
    data class Vid(val url: String, val caption: String = "") : Rich()
    data class Voice(val url: String, val ms: Long) : Rich()
    data class Sticker(val emoji: String) : Rich()
    data class StickerImg(val url: String) : Rich()
    data class RoomInvite(val id: String, val name: String) : Rich()
}

internal fun parseRich(b: String): Rich? {
    val t = b.trim()
    if (!t.startsWith("[[")) return null
    val kind0 = t.substring(2).substringBefore(':', "")
    if (kind0 == "img" || kind0 == "vid") {
        // Foto/video boleh diikuti keterangan: [[img:URL]]keterangan
        val close = t.indexOf("]]")
        if (close < 0) return null
        val url = t.substring(2, close).substringAfter(':', "")
        if (url.isBlank()) return null
        val cap = t.substring(close + 2).trim()
        return if (kind0 == "img") Rich.Img(url, cap) else Rich.Vid(url, cap)
    }
    if (!t.endsWith("]]")) return null
    val inner = t.substring(2, t.length - 2)
    val kind = inner.substringBefore(':', "")
    val v = inner.substringAfter(':', "")
    if (v.isBlank()) return null
    return when (kind) {
        "vn" -> Rich.Voice(v.substringBefore('|'), v.substringAfter('|', "0").toLongOrNull() ?: 0L)
        "st" -> Rich.Sticker(v)
        "stk" -> Rich.StickerImg(v)
        "room" -> Rich.RoomInvite(v.substringBefore('|'), v.substringAfter('|', "Dengar Bareng"))
        else -> null
    }
}

/** Teks ringkas untuk daftar percakapan / notifikasi. */
internal fun richPreview(b: String): String = when (val r0 = parseRich(b)) {
    is Rich.Img -> "📷 " + r0.caption.ifBlank { "Foto" }
    is Rich.Vid -> "🎬 " + r0.caption.ifBlank { "Video" }
    is Rich.Voice -> "🎤 Pesan suara"
    is Rich.Sticker, is Rich.StickerImg -> "Stiker"
    is Rich.RoomInvite -> "🎧 Ajakan dengar bareng"
    null -> b
}

/** Pesan yang isinya hanya emoji (1–8 buah) ditampilkan besar tanpa gelembung. */
internal fun isEmojiOnly(b: String): Boolean {
    val t = b.trim()
    if (t.isEmpty() || t.codePointCount(0, t.length) > 8) return false
    var i = 0
    while (i < t.length) {
        val cp = t.codePointAt(i)
        val ok = cp >= 0x2190 || cp == 0x200D || cp == 0xFE0F
        if (!ok) return false
        i += Character.charCount(cp)
    }
    return true
}

// ------------------------------------------------------------------ unggah

internal object ChatMedia {
    private const val MAX_VIDEO = 20L * 1024 * 1024

    private suspend fun put(bytes: ByteArray, mime: String, ext: String): Pair<String?, String?> {
        val me = AppGraph.auth.session?.userId ?: return null to "Masuk dulu"
        val token = AppGraph.auth.validToken() ?: return null to "Sesi habis, masuk lagi ya"
        val path = "$me/${System.currentTimeMillis()}.$ext"
        val r = CloudApi.bytes("/storage/v1/object/chat-media/$path", bytes, mime, token)
        return if (r.ok) CloudApi.publicUrl("chat-media", path) to null
        else null to (if (r.code == 404 || r.body.contains("Bucket not found", true)) "Penyimpanan chat belum dibuat. Owner: jalankan docs/chat-media.sql di Supabase." else CloudApi.errorText(r))
    }

    suspend fun image(ctx: Context, uri: Uri): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2000) sample *= 2
            val bmp = ctx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@withContext null to "Foto tidak bisa dibaca"
            val scale = 1280f / maxOf(bmp.width, bmp.height)
            val out = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
            val bos = ByteArrayOutputStream()
            out.compress(Bitmap.CompressFormat.JPEG, 82, bos)
            put(bos.toByteArray(), "image/jpeg", "jpg")
        } catch (e: Exception) {
            null to "Gagal memproses foto"
        }
    }

    /** Foto hasil sunting (sudah dipangkas): perkecil bila perlu lalu unggah sebagai JPEG. */
    suspend fun bitmap(bmp: Bitmap): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try {
            val scale = 1280f / maxOf(bmp.width, bmp.height)
            val out = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true) else bmp
            val bos = ByteArrayOutputStream()
            out.compress(Bitmap.CompressFormat.JPEG, 85, bos)
            put(bos.toByteArray(), "image/jpeg", "jpg")
        } catch (e: Exception) {
            null to "Gagal memproses foto"
        }
    }

    suspend fun video(ctx: Context, uri: Uri): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try {
            val size = ctx.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            if (size > MAX_VIDEO) return@withContext null to "Video terlalu besar (maks 20 MB)"
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null to "Video tidak bisa dibaca"
            if (bytes.size > MAX_VIDEO) return@withContext null to "Video terlalu besar (maks 20 MB)"
            put(bytes, ctx.contentResolver.getType(uri) ?: "video/mp4", "mp4")
        } catch (e: Exception) {
            null to "Gagal membaca video"
        }
    }

    suspend fun sticker(ctx: Context, f: File): Pair<String?, String?> = withContext(Dispatchers.IO) {
        MyStickers.cachedUrl(ctx, f)?.let { return@withContext it to null }
        try {
            val r = put(f.readBytes(), MyStickers.mime(f), f.extension.ifBlank { "webp" })
            r.first?.let { MyStickers.cacheUrl(ctx, f, it) }
            r
        } catch (e: Exception) { null to "Gagal membaca stiker" }
    }

    suspend fun voice(file: File): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try { put(file.readBytes(), "audio/mp4", "m4a") } catch (e: Exception) { null to "Gagal membaca rekaman" }
    }
}

// ------------------------------------------------------------------ perekam suara

internal class VoiceRec(private val ctx: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder = if (android.os.Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()

    fun start(): Boolean {
        return try {
            val f = File(ctx.cacheDir, "vn_${System.currentTimeMillis()}.m4a")
            val r = newRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(48_000)
            r.setAudioSamplingRate(22_050)
            r.setMaxDuration(120_000)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            rec = r; file = f; startedAt = System.currentTimeMillis()
            true
        } catch (e: Exception) { cancel(); false }
    }

    /** Berhenti dan mengembalikan (file, durasi ms), atau null kalau terlalu singkat/gagal. */
    fun finish(): Pair<File, Long>? {
        val r = rec ?: return null
        val f = file
        val ms = System.currentTimeMillis() - startedAt
        rec = null; file = null
        return try {
            r.stop(); r.release()
            if (f != null && ms >= 800) f to ms else { f?.delete(); null }
        } catch (e: Exception) { try { r.release() } catch (_: Exception) {}; f?.delete(); null }
    }

    fun cancel() {
        try { rec?.stop() } catch (_: Exception) {}
        try { rec?.release() } catch (_: Exception) {}
        rec = null; file?.delete(); file = null
    }
}

// ------------------------------------------------------------------ bilah alat + panel emoji

private fun em(s: String) = s.trim().split(Regex("\\s+"))

private val EMOJI_TABS: List<Pair<String, List<String>>> = listOf(
    "😀" to em("😀 😃 😄 😁 😆 😅 😂 🤣 ☺️ 😊 😇 🙂 🙃 😉 😌 😍 🥰 😘 😗 😙 😚 😋 😛 😝 😜 🤪 🤨 🧐 🤓 😎 🤩 🥳 😏 😒 😞 😔 😟 😕 🙁 ☹️ 😣 😖 😫 😩 🥺 😢 😭 😤 😠 😡 🤬 🤯 😳 🥵 🥶 😱 😨 😰 😥 😓 🤗 🤔 🤭 🤫 🤥 😶 😐 😑 😬 🙄 😯 😦 😧 😮 😲 🥱 😴 🤤 😪 😵 🤐 🥴 🤢 🤮 🤧 😷 🤒 🤕 🤑 🤠 😈 👿 👹 👺 🤡 💩 👻 💀 ☠️ 👽 👾 🤖 🎃 😺 😸 😹 😻 😼 😽 🙀 😿 😾 🙈 🙉 🙊"),
    "👋" to em("👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐 🖖 👋 🤝 🙏 👏 🙌 👐 🤲 💪 🦾 🖕 ✍️ 🤳 💅 👀 👅 👄 👶 🧒 👦 👧 🧑 👨 👩 🧓 👴 👵 🙍 🙎 🙅 🙆 💁 🙋 🙇 🤦 🤷 💃 🕺 👯 🧘 🏃 🚶 👑 🎩 👓 🕶 👔 👕 👖 👗 👟 👠 🎒 💄"),
    "🐶" to em("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🐛 🦋 🐌 🐞 🐜 🐢 🐍 🦎 🐙 🦑 🦐 🦀 🐠 🐟 🐬 🐳 🦈 🐊 🐘 🦒 🦓 🐪 🌵 🌲 🌳 🌴 🌱 🌿 🍀 🍁 🍂 🌺 🌻 🌹 🌷 🌸 💐 🌈 ☀️ 🌙 ⭐ ⚡ ❄️ 🔥 💧 🌊"),
    "🍔" to em("🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🍆 🥕 🌽 🌶 🥔 🍞 🧀 🥚 🍳 🥞 🥓 🍖 🍗 🌭 🍔 🍟 🍕 🌮 🌯 🥗 🍝 🍜 🍲 🍛 🍣 🍱 🍤 🍙 🍚 🍢 🍡 🍦 🍧 🍨 🍩 🍪 🎂 🍰 🧁 🍫 🍬 🍭 🍿 ☕ 🍵 🥤 🍺 🍻 🥂 🍷 🍹 🍼 🥛"),
    "🎶" to em("🎶 🎵 🎧 🎤 🎸 🎹 🥁 🎷 🎺 🎻 📻 🎼 🎉 🎊 🎈 🎁 🏆 🥇 🥈 🥉 ⚽ 🏀 🏈 ⚾ 🎾 🏐 🏓 🏸 🥊 🎯 🎮 🕹 🎲 🧩 🎬 🎨 🎭 🎪 🎰"),
    "🚗" to em("🚗 🚕 🚙 🚌 🚎 🏎 🚓 🚑 🚒 🚚 🚜 🏍 🛵 🚲 🛴 ✈️ 🚀 🛸 🚁 ⛵ 🚤 🚢 🚂 🚇 🏠 🏢 🏫 🏥 🏦 🏨 🏰 🗼 🗽 ⛪ 🕌 🌋 🏝 🏖 ⛰ 🗻 🌅 🌃 🌉 🎡 🎢 📍 🗺 🧭"),
    "💡" to em("📱 💻 ⌨️ 🖥 🖨 📷 📹 🎥 📺 ⏰ ⌚ 💡 🔦 🔋 🔌 💰 💵 💳 💎 🔧 🔨 ⚙️ 🔑 🔒 🔓 🔔 📢 📌 📎 ✂️ 📝 📚 📖 ✏️ 🖊 📦 🛒 🧸 🕯 🔮 🧿 💊"),
    "❤️" to em("❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 💯 ✨ 🌟 💥 💫 💦 💤 ✅ ❌ ❓ ❗ ‼️ ⚠️ 🔞 ♻️ ➕ ➖ ➗ ✔️ ☑️ 🔴 🟠 🟡 🟢 🔵 🟣 ⚫ ⚪ 🔶 🔷 ▶️ ⏸ ⏩ ⏪ 🔀 🔁 🔊 🔇 ➡️ ⬅️ ⬆️ ⬇️ 🆗 🆒 🆕 🔝 🔜 💲")
)

private val STICKERS = listOf(
    "🔥" to 0xFFFF6A3D, "💯" to 0xFFEF4444, "😂" to 0xFFF59E0B, "🥹" to 0xFFEC4899, "😎" to 0xFF3B82F6, "🤩" to 0xFFA855F7,
    "💀" to 0xFF64748B, "👑" to 0xFFEAB308, "🎧" to 0xFF6366F1, "🎶" to 0xFF14B8A6, "🫶" to 0xFFF43F5E, "🙏" to 0xFF22C55E,
    "👏" to 0xFFF97316, "🥳" to 0xFFD946EF, "😭" to 0xFF0EA5E9, "😡" to 0xFFDC2626, "🤯" to 0xFF8B5CF6, "😴" to 0xFF475569,
    "🍿" to 0xFFFB923C, "🌈" to 0xFF06B6D4, "✨" to 0xFFFACC15, "🚀" to 0xFF2563EB, "💔" to 0xFFBE123C, "🤝" to 0xFF10B981
)

@Composable
internal fun StickerTile(emoji: String, size: androidx.compose.ui.unit.Dp, onClick: (() -> Unit)? = null) {
    val c = Color(STICKERS.firstOrNull { it.first == emoji }?.second ?: 0xFF6366F1)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 4))
            .background(Brush.linearGradient(listOf(c.copy(alpha = 0.85f), c.copy(alpha = 0.35f))))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        Alignment.Center
    ) { Text(emoji, fontSize = (size.value * 0.55f).sp) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatEmojiPanel(onEmoji: (String) -> Unit, onMySticker: ((File) -> Unit)? = null) {
    var tab by remember { mutableStateOf(0) }
    val ctx = LocalContext.current
    var mine by remember { mutableStateOf(MyStickers.list(ctx)) }
    var makeUri by remember { mutableStateOf<Uri?>(null) }
    var delFile by remember { mutableStateOf<File?>(null) }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            val n = MyStickers.add(ctx, uris)
            mine = MyStickers.list(ctx)
            Toast.makeText(ctx, if (n > 0) "$n stiker ditambahkan" else "Tidak ada stiker yang bisa ditambahkan (maks 2 MB)", Toast.LENGTH_SHORT).show()
        }
    }
    val makePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) makeUri = uri }
    val accent = LocalCoverTheme.current.accent
    val labels = EMOJI_TABS.map { it.first } + (if (onMySticker != null) listOf("Stikerku") else emptyList())
    makeUri?.let { u ->
        MediaEditorDialog(u, EditMode.Sticker, onCancel = { makeUri = null }) { bmp, _ ->
            val ok = MyStickers.addBitmap(ctx, bmp)
            mine = MyStickers.list(ctx)
            if (ok) null else "Gagal menyimpan stiker"
        }
    }
    delFile?.let { f ->
        AlertDialog(
            onDismissRequest = { delFile = null },
            title = { Text("Hapus stiker?") },
            text = { Text("Stiker ini dihapus dari koleksimu. Pesan yang sudah terkirim tidak berubah.") },
            confirmButton = { TextButton(onClick = { MyStickers.remove(ctx, f); mine = MyStickers.list(ctx); delFile = null }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { delFile = null }) { Text("Batal") } }
        )
    }
    Column(Modifier.fillMaxWidth().height(268.dp).background(Color.Black.copy(alpha = 0.28f))) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            labels.forEachIndexed { i, label ->
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(if (tab == i) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.07f))
                        .clickable { tab = i }.padding(horizontal = 14.dp, vertical = 6.dp)
                ) { Text(label, fontSize = if (i < EMOJI_TABS.size) 18.sp else 13.sp, color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
        }
        if (tab < EMOJI_TABS.size) {
            val list = EMOJI_TABS[tab].second
            LazyVerticalGrid(GridCells.Adaptive(44.dp), Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                items(list) { e -> Box(Modifier.size(44.dp).clickable { onEmoji(e) }, Alignment.Center) { Text(e, fontSize = 26.sp) } }
            }
        } else {
            LazyVerticalGrid(GridCells.Adaptive(76.dp), Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Column(
                        Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(accent.copy(alpha = 0.3f))
                            .clickable { makePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        Arrangement.Center, Alignment.CenterHorizontally
                    ) {
                        Text("✂️", fontSize = 22.sp)
                        Text("Buat", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                item {
                    Column(
                        Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.1f)).clickable { importPicker.launch("image/*") },
                        Arrangement.Center, Alignment.CenterHorizontally
                    ) {
                        Text("📥", fontSize = 22.sp)
                        Text("Impor", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                items(mine) { f ->
                    AsyncImage(
                        f, "Stiker", contentScale = ContentScale.Fit,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = { onMySticker?.invoke(f) }, onLongClick = { delFile = f })
                    )
                }
            }
            if (mine.isEmpty()) Text(
                "Tekan Buat untuk bikin stiker dari fotomu (pangkas + tulis teks). Impor untuk stiker WhatsApp (.webp), atau bagikan stikernya ke Aoto. Tahan stiker untuk menghapus.",
                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/**
 * Baris alat di atas kolom ketik: emoji/stiker, foto, video, dan voice note. [allowMedia] = false untuk chat global
 * (hanya emoji dan stiker). [send] mengirim isi pesan jadi (mis. `[[img:url]]`).
 */
@Composable
internal fun ChatTools(
    allowMedia: Boolean,
    panelOpen: Boolean,
    onPanel: () -> Unit,
    send: (String) -> Unit,
    onError: (String?) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var elapsed by remember { mutableStateOf(0) }
    val recorder = remember { VoiceRec(ctx) }
    DisposableEffect(Unit) { onDispose { recorder.cancel() } }
    LaunchedEffect(recording) {
        elapsed = 0
        while (recording) { delay(1000); elapsed++ }
    }
    fun stopAndSend() {
        recording = false
        val r = recorder.finish() ?: run { onError("Rekaman terlalu singkat"); return }
        scope.launch {
            busy = true
            val (url, err) = ChatMedia.voice(r.first)
            r.first.delete()
            if (url != null) send("[[vn:$url|${r.second}]]") else onError(err)
            busy = false
        }
    }
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { if (recorder.start()) recording = true else onError("Mikrofon tidak bisa dipakai") } else onError("Izin mikrofon ditolak")
    }
    var editUri by remember { mutableStateOf<Uri?>(null) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) editUri = uri }
    val vidPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) videoUri = uri }
    editUri?.let { u ->
        MediaEditorDialog(u, EditMode.Photo, onCancel = { editUri = null }) { bmp, cap ->
            val (url, err) = ChatMedia.bitmap(bmp)
            if (url != null) { send("[[img:$url]]$cap"); null } else (err ?: "Gagal mengunggah foto")
        }
    }
    videoUri?.let { u ->
        VideoSendDialog(onCancel = { videoUri = null }) { cap ->
            val (url, err) = ChatMedia.video(ctx, u)
            if (url != null) { send("[[vid:$url]]$cap"); null } else (err ?: "Gagal mengunggah video")
        }
    }
    if (recording) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF4D4D)))
            Text("  Merekam ${elapsed / 60}:${"%02d".format(elapsed % 60)}", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text("Batal", color = Color.White.copy(alpha = 0.7f), modifier = Modifier.clip(RoundedCornerShape(50)).clickable { recorder.cancel(); recording = false }.padding(horizontal = 14.dp, vertical = 8.dp))
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF2196F3)).clickable { stopAndSend() }, Alignment.Center) {
                Icon(Icons.Rounded.Send, "Kirim rekaman", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        return
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        ToolBtn(Icons.Rounded.EmojiEmotions, "Emoji dan stiker", panelOpen, onPanel)
        if (allowMedia) {
            ToolBtn(Icons.Rounded.Image, "Foto", false) { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            ToolBtn(Icons.Rounded.Videocam, "Video", false) { vidPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }
            ToolBtn(Icons.Rounded.Mic, "Pesan suara", false) {
                if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    if (recorder.start()) recording = true else onError("Mikrofon tidak bisa dipakai")
                } else micPerm.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        if (busy) { Spacer(Modifier.width(8.dp)); CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp); Text("  Mengunggah…", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp) }
    }
}

@Composable
private fun ToolBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(if (on) LocalCoverTheme.current.accent.copy(alpha = 0.3f) else Color.Transparent).clickable(onClick = onClick),
        Alignment.Center
    ) { Icon(icon, desc, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(24.dp)) }
}

// ------------------------------------------------------------------ tampilan pesan kaya

private fun openUrl(ctx: Context, url: String, mime: String? = null) {
    try {
        val i = Intent(Intent.ACTION_VIEW).apply {
            if (mime != null) setDataAndType(Uri.parse(url), mime) else data = Uri.parse(url)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(i)
    } catch (_: Exception) { Toast.makeText(ctx, "Tidak ada aplikasi untuk membuka ini", Toast.LENGTH_SHORT).show() }
}

@Composable
internal fun RichBody(r: Rich, mine: Boolean) {
    val ctx = LocalContext.current
    when (r) {
        is Rich.Img -> MediaWithCaption(r.caption, mine) { shape ->
            var ratio by remember(r.url) { mutableStateOf(0.85f) }
            AsyncImage(
                r.url, "Foto", contentScale = ContentScale.Crop,
                onSuccess = { st ->
                    val d = st.result.drawable
                    if (d.intrinsicHeight > 0) ratio = (d.intrinsicWidth.toFloat() / d.intrinsicHeight).coerceIn(0.6f, 1.8f)
                },
                modifier = Modifier.width(230.dp).aspectRatio(ratio).clip(shape).background(Color.White.copy(alpha = 0.08f)).clickable { openUrl(ctx, r.url, "image/*") }
            )
        }
        is Rich.Vid -> MediaWithCaption(r.caption, mine) { shape ->
            Box(
                Modifier.size(width = 230.dp, height = 140.dp).clip(shape).background(Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF111827))))
                    .clickable { openUrl(ctx, r.url, "video/*") },
                Alignment.Center
            ) {
                Box(Modifier.size(54.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, "Putar video", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Text("Video", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
            }
        }
        is Rich.Voice -> VoiceBubble(r, mine)
        is Rich.Sticker -> StickerTile(r.emoji, 118.dp)
        is Rich.StickerImg -> AsyncImage(r.url, "Stiker", contentScale = ContentScale.Fit, modifier = Modifier.size(132.dp))
        is Rich.RoomInvite -> RoomInviteCard(r, mine)
    }
}

/** Foto/video dengan keterangan: dibungkus gelembung seperti WhatsApp; tanpa keterangan tampil polos. */
@Composable
private fun MediaWithCaption(caption: String, mine: Boolean, media: @Composable (androidx.compose.ui.graphics.Shape) -> Unit) {
    if (caption.isBlank()) { media(RoundedCornerShape(20.dp)); return }
    Column(
        Modifier.width(238.dp).clip(RoundedCornerShape(22.dp))
            .background(if (mine) Brush.linearGradient(listOf(Color(0xFF6C5CFF), Color(0xFF3D7BFF))) else Brush.linearGradient(listOf(Color(0xFF2A2F3F), Color(0xFF2A2F3F))))
            .padding(4.dp)
    ) {
        media(RoundedCornerShape(18.dp))
        Text(caption, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp))
    }
}

@Composable
private fun VoiceBubble(r: Rich.Voice, mine: Boolean) {
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    var pos by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    DisposableEffect(r.url) { onDispose { try { player?.release() } catch (_: Exception) {}; player = null } }
    LaunchedEffect(playing) {
        while (playing) { pos = try { player?.currentPosition ?: 0 } catch (_: Exception) { 0 }; delay(120) }
    }
    val total = r.ms.toInt().coerceAtLeast(1000)
    Row(
        Modifier.width(230.dp).clip(RoundedCornerShape(22.dp))
            .background(if (mine) Brush.linearGradient(listOf(Color(0xFF6C5CFF), Color(0xFF3D7BFF))) else Brush.linearGradient(listOf(Color(0xFF2A2F3F), Color(0xFF2A2F3F))))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).clickable {
                val p = player
                if (p != null && playing) { p.pause(); playing = false }
                else if (p != null) { p.start(); playing = true }
                else {
                    loading = true
                    val mp = MediaPlayer()
                    try {
                        mp.setDataSource(r.url)
                        mp.setOnPreparedListener { loading = false; it.start(); playing = true; player = it }
                        mp.setOnCompletionListener { playing = false; pos = 0; player = null; try { it.release() } catch (_: Exception) {} }
                        mp.setOnErrorListener { m, _, _ -> loading = false; playing = false; player = null; try { m.release() } catch (_: Exception) {}; true }
                        mp.prepareAsync()
                    } catch (_: Exception) { loading = false; try { mp.release() } catch (_: Exception) {} }
                }
            },
            Alignment.Center
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            else Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Jeda" else "Putar", tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f))) {
                Box(Modifier.fillMaxWidth((pos.toFloat() / total).coerceIn(0f, 1f)).height(4.dp).background(Color.White))
            }
            val shown = if (playing || pos > 0) pos / 1000 else total / 1000
            Text("${shown / 60}:${"%02d".format(shown % 60)}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun RoomInviteCard(r: Rich.RoomInvite, mine: Boolean) {
    val ctx = LocalContext.current
    val player: PlayerViewModel = viewModel()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    Column(
        Modifier.width(240.dp).clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF9333EA)))).padding(14.dp)
    ) {
        Text("🎧 Ajakan Dengar Bareng", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(r.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(Color.White).clickable(enabled = !busy) {
                busy = true
                scope.launch {
                    val err = RoomApi.join(r.id)
                    busy = false
                    if (err != null) Toast.makeText(ctx, err, Toast.LENGTH_SHORT).show()
                    else { RoomSession.start(player, r.id); SocialNav.open(SocialPage.Room(r.id)) }
                }
            }.padding(horizontal = 22.dp, vertical = 9.dp)
        ) { Text(if (busy) "Menggabung…" else if (mine) "Buka room" else "Gabung", color = Color(0xFF4F46E5), fontWeight = FontWeight.Bold, fontSize = 14.sp) }
    }
}
