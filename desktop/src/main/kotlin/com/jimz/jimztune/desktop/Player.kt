package com.jimz.jimztune.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tombol bulat kecil dengan efek hover/tekan. */
@Composable
internal fun RoundBtn(icon: ImageVector, desc: String, onClick: () -> Unit, tint: Color = Color.White, size: Dp = 38.dp, iconSize: Dp = 22.dp, enabled: Boolean = true) {
    Box(Modifier.size(size).glassClick(CircleShape, Color.Transparent, Color(0x26FFFFFF), enabled, 1.06f, onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Tombol putar/jeda bulat putih. */
@Composable
internal fun PlayBtn(size: Dp = 46.dp) {
    Box(Modifier.size(size).glassClick(CircleShape, Color.White, Color(0xFFE2E6F5), true, 1.06f) { Engine.toggle() }, contentAlignment = Alignment.Center) {
        if (Engine.loading) CircularProgressIndicator(Modifier.size(size * 0.5f), color = Color(0xFF0A0D1B), strokeWidth = 2.dp)
        else Icon(if (Engine.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (Engine.playing) "Jeda" else "Putar", tint = Color(0xFF0A0D1B), modifier = Modifier.size(size * 0.58f))
    }
}

/** Acak, sebelumnya, putar, berikutnya, ulang. */
@Composable
internal fun TransportRow(playSize: Dp = 46.dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        RoundBtn(Icons.Rounded.Shuffle, "Acak", { Engine.shuffle = !Engine.shuffle }, if (Engine.shuffle) Accent else Mid)
        RoundBtn(Icons.Rounded.SkipPrevious, "Sebelumnya", { Engine.prev() }, iconSize = 26.dp)
        PlayBtn(playSize)
        RoundBtn(Icons.Rounded.SkipNext, "Berikutnya", { Engine.next() }, iconSize = 26.dp)
        RoundBtn(if (Engine.repeat == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Ulang", { Engine.repeat = (Engine.repeat + 1) % 3 }, if (Engine.repeat > 0) Accent else Mid)
    }
}

/** Slider posisi + waktu. */
@Composable
internal fun SeekRow(modifier: Modifier = Modifier) {
    val on = Engine.current != null && !Engine.loading
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(fmtTime(Engine.position.toInt()), color = Mid, fontSize = 11.sp, modifier = Modifier.width(42.dp))
        ThSlider(Engine.position, Engine.duration, { Engine.seek(it) }, Modifier.weight(1f), enabled = on)
        Text(fmtTime(Engine.duration.toInt()), color = Mid, fontSize = 11.sp, modifier = Modifier.width(42.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

private fun toggleNowPlaying() { if (Nav.page == Page.NOWPLAYING) Nav.back() else Nav.page = Page.NOWPLAYING }

/** Mini-player melayang ala Android: sampul, judul, kontrol bulat, slider tipis, volume, antrean, lirik. */
@Composable
internal fun PlayerBar() {
    val s = Engine.current
    Column(Modifier.fillMaxWidth().panel(24.dp).padding(horizontal = 16.dp, vertical = 10.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 1000.dp
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).glassClick(RoundedCornerShape(16.dp), Color.Transparent, Color(0x1AFFFFFF), s != null, 1f) { toggleNowPlaying() }.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (s != null) {
                        Cover(s.thumb, 56.dp, corner = 12.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(s.artist, color = Mid, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        }
                    } else {
                        Box(Modifier.size(56.dp).panel(12.dp), contentAlignment = Alignment.Center) { AotoLogo(32.dp) }
                        Spacer(Modifier.width(12.dp))
                        Text("Belum ada lagu diputar", color = Mid, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1.7f), horizontalAlignment = Alignment.CenterHorizontally) {
                    TransportRow(44.dp)
                    SeekRow(Modifier.fillMaxWidth())
                }
                Spacer(Modifier.width(12.dp))
                Row(Modifier.width(if (compact) 120.dp else 230.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                    RoundBtn(Icons.Rounded.QueueMusic, "Antrean", { Nav.page = Page.QUEUE }, if (Nav.page == Page.QUEUE) Accent else Mid)
                    Text(
                        "Lirik", color = if (Nav.page == Page.NOWPLAYING) Color(0xFF0A0D1B) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp)
                            .glassClick(CircleShape, if (Nav.page == Page.NOWPLAYING) Accent else Color(0x1FFFFFFF), Color(0x33FFFFFF), s != null, 1.04f) { toggleNowPlaying() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    if (!compact) {
                        Spacer(Modifier.width(6.dp))
                        Icon(if (Engine.volume <= 0.01f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Volume", tint = Mid, modifier = Modifier.size(20.dp))
                        ThSlider(Engine.volume, 1f, { Engine.changeVolume(it) }, Modifier.width(80.dp).padding(start = 6.dp))
                    }
                }
            }
        }
        val err = Engine.error
        if (err != null) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(err, color = Bad, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            TextButton(onClick = { Engine.retry() }) { Text("Coba lagi", fontSize = 12.sp) }
        }
    }
}
