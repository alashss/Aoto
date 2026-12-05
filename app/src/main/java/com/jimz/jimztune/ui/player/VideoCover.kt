package com.jimz.jimztune.ui.player

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.jimz.jimztune.data.stream.NewPipeStreamProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import kotlin.math.abs

/** Mencari stream video (tanpa suara) untuk sebuah video YouTube. Hasilnya disimpan sementara. Null = tidak ada video. */
object VideoStreams {
    private class Entry(val url: String?, val at: Long)

    private val cache = HashMap<String, Entry>()
    private const val TTL_MS = 90L * 60_000L

    suspend fun find(videoId: String): String? {
        synchronized(cache) {
            val e = cache[videoId]
            if (e != null && System.currentTimeMillis() - e.at < TTL_MS) return e.url
        }
        val url = withContext(Dispatchers.IO) {
            try {
                NewPipeStreamProvider.ensureInit()
                val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
                val all = info.videoStreams.filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.isUrl }
                // Video murni (tanpa suara) dulu: tidak perlu menyetel apa pun, suara tetap dari pemutar utama.
                val only = all.filter { it.isVideoOnly }.sortedBy { it.height }
                val pick = only.lastOrNull { it.height in 1..480 } ?: only.firstOrNull() ?: all.minByOrNull { it.height }
                pick?.content
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
        synchronized(cache) {
            if (cache.size > 80) cache.clear()
            cache[videoId] = Entry(url, System.currentTimeMillis())
        }
        return url
    }

    fun forget(videoId: String) {
        synchronized(cache) { cache.remove(videoId) }
    }
}

/** Video klip yang diputar tanpa suara, mengikuti posisi dan jeda pemutar musik utama. */
@Composable
fun VideoCover(url: String, positionMs: Long, playing: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var ratio by remember { mutableFloatStateOf(16f / 9f) }
    val player = remember(url) {
        ExoPlayer.Builder(context).build().also { p ->
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .build()
            p.volume = 0f
            p.repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
            p.setMediaItem(MediaItem.fromUri(url))
            p.prepare()
        }
    }
    DisposableEffect(player) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(player, playing) { player.playWhenReady = playing }
    LaunchedEffect(player, positionMs) {
        if (abs(player.currentPosition - positionMs) > 1500L) player.seekTo(positionMs)
    }
    AndroidView(
        factory = { ctx -> TextureView(ctx).also { player.setVideoTextureView(it) } },
        modifier = modifier.aspectRatio(ratio.coerceIn(0.5f, 2.4f))
    )
}

/** Tombol dua pilihan "Audio | Video" di bawah sampul. */
@Composable
fun AudioVideoPill(video: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .padding(3.dp)
    ) {
        PillSegment("Audio", !video) { onChange(false) }
        PillSegment("Video", video) { onChange(true) }
    }
}

@Composable
private fun PillSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White.copy(alpha = 0.3f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = Color.White.copy(alpha = if (selected) 1f else 0.7f)
        )
    }
}
