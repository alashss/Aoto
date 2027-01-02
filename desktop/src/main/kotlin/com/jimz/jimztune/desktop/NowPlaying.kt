package com.jimz.jimztune.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Layar penuh ala Android: sampul besar + kontrol di kiri, lirik per kata di kanan (vertikal bila jendela sempit). */
@Composable
internal fun NowPlayingPage() {
    val s = Engine.current
    if (s == null) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AotoLogo(88.dp)
            Spacer(Modifier.height(14.dp))
            Text("Belum ada lagu diputar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Pilih lagu dari Beranda atau Cari.", color = Mid, fontSize = 13.sp)
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 820.dp
        if (wide) {
            val cov: Dp = minOf(380.dp, maxHeight - 250.dp, maxWidth * 0.4f).coerceAtLeast(150.dp)
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Column(Modifier.width(cov).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    NpInfo(s, cov)
                }
                LyricsPanel(s, Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            val cov: Dp = minOf(200.dp, maxHeight * 0.3f, maxWidth).coerceAtLeast(110.dp)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.shadow(16.dp, RoundedCornerShape(22.dp))) { Cover(s.thumb, cov, corner = 22.dp) }
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(s.artist, color = Mid, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                        FavMenuRow(s)
                        Spacer(Modifier.height(4.dp))
                        TransportRow(46.dp)
                    }
                }
                SeekRow(Modifier.fillMaxWidth().padding(top = 8.dp))
                Spacer(Modifier.height(10.dp))
                LyricsPanel(s, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FavMenuRow(s: Song) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val fav = Store.isFav(s.id)
        RoundBtn(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorit", { Store.toggleFav(s) }, if (fav) Accent else Mid)
        SongMenu(s)
    }
}

@Composable
private fun NpInfo(s: Song, cov: Dp) {
    Box(Modifier.shadow(24.dp, RoundedCornerShape(28.dp))) { Cover(s.thumb, cov, corner = 28.dp) }
    Spacer(Modifier.height(18.dp))
    Text(s.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
    Text(s.artist, color = Mid, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(4.dp))
    FavMenuRow(s)
    SeekRow(Modifier.fillMaxWidth())
    Spacer(Modifier.height(4.dp))
    TransportRow(52.dp)
}

@Composable
private fun LyricsPanel(s: Song, modifier: Modifier) {
    Box(modifier.panel(24.dp).padding(horizontal = 20.dp, vertical = 12.dp)) {
        LyricsView(s, Modifier.fillMaxSize(), accent = Accent, big = true)
    }
}
