@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.jimz.jimztune.ui.player

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import com.jimz.jimztune.ui.theme.liquidGlass
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jimz.jimztune.player.PlayerUiState
import com.jimz.jimztune.ui.theme.LocalCoverTheme

@Composable
fun MiniPlayer(
    state: PlayerUiState,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = state.current ?: return
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val shape = PackShape(22.dp)
    val loading = state.isBuffering && !state.isPlaying
    val cover = LocalCoverTheme.current
    val inRoom = com.jimz.jimztune.data.social.RoomSession.roomId != null
    val lockedByRoom = inRoom && !com.jimz.jimztune.data.social.RoomSession.isOwner

    Surface(
        onClick = onOpen,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (com.jimz.jimztune.ui.theme.AppTheme.uiStyle == com.jimz.jimztune.ui.theme.UiStyle.LIQUID)
                    Modifier.liquidGlass(shape, cover.accent)
                else Modifier.border(1.dp, cover.accent.copy(alpha = 0.22f), shape)
            ),
        shape = shape,
        color = if (com.jimz.jimztune.ui.theme.AppTheme.uiStyle == com.jimz.jimztune.ui.theme.UiStyle.LIQUID) cover.mid.copy(alpha = 0.42f) else when (com.jimz.jimztune.ui.theme.AppTheme.miniBg) {
            com.jimz.jimztune.ui.theme.MiniBg.SOLID -> com.jimz.jimztune.ui.theme.JimzSurfaceHigh
            com.jimz.jimztune.ui.theme.MiniBg.ACCENT ->
                androidx.compose.ui.graphics.lerp(com.jimz.jimztune.ui.theme.JimzSurface, cover.accent, 0.3f)
            else -> cover.mid.copy(alpha = 0.96f)
        }
    ) {
        Column {
            if (inRoom) com.jimz.jimztune.ui.social.RoomMiniStrip()
            Row(
                modifier = Modifier.padding(start = 10.dp, top = 8.dp, end = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(PackShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    )
                    Text(
                        song.subtitle.substringBefore(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    )
                }
                if (lockedByRoom) {
                    val rid = com.jimz.jimztune.data.social.RoomSession.roomId
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = "Buka room",
                        tint = cover.accent,
                        modifier = Modifier.padding(end = 12.dp).size(26.dp).clickable {
                            if (rid != null) com.jimz.jimztune.data.social.SocialNav.open(com.jimz.jimztune.data.social.SocialPage.Room(rid))
                        }
                    )
                }
                if (!lockedByRoom) {
                IconButton(onClick = onToggle) {
                    if (loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) "Jeda" else "Putar",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                IconButton(onClick = onNext) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = "Lagu berikutnya",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                }
            }

            // Progres di dalam kartu (ada jarak dari tepi), ujungnya bulat, dan bergerak halus.
            val shown by animateFloatAsState(progress, tween(600, easing = LinearEasing), label = "miniProgress")
            Box(
                modifier = Modifier
                    .padding(start = 14.dp, end = 14.dp, bottom = 9.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(PackCircle)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(shown)
                        .fillMaxHeight()
                        .clip(PackCircle)
                        .background(cover.accent)
                )
            }
        }
    }
}
