package com.jimz.jimztune.ui.home

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.social.ChatMessage
import com.jimz.jimztune.data.social.SocialApi
import com.jimz.jimztune.data.social.SocialNav
import com.jimz.jimztune.data.social.SocialPage
import com.jimz.jimztune.ui.components.bounceClick
import com.jimz.jimztune.ui.ranking.RankAvatar
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import kotlinx.coroutines.delay

/** Id pesan global terakhir yang sudah dilihat (disimpan selama aplikasi hidup; 0 = belum diinisialisasi). */
private object GlobalSeen { var id by mutableStateOf(0L) }

/** Kartu Chat Global di Beranda: pil "Global", foto + pesan terbaru, lencana merah pesan baru, tap untuk membuka. */
@Composable
fun GlobalChatHomeCard() {
    if (!AppGraph.auth.isLoggedIn || !AppGraph.remote.featureOn("chat")) return
    val accent = LocalCoverTheme.current.accent
    val me = AppGraph.auth.session?.userId
    var msgs by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var enabled by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (true) {
            val r = SocialApi.chat()
            r.value?.let {
                msgs = it.messages
                enabled = it.info.enabled
                if (GlobalSeen.id == 0L) GlobalSeen.id = it.messages.maxOfOrNull { m -> m.id } ?: 0L
            }
            delay(20_000)
        }
    }
    val last = msgs.maxByOrNull { it.id }
    val unread = msgs.count { it.id > GlobalSeen.id && it.userId != me }
    val shape = PackShape(20.dp)
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
            .bounceClick { GlobalSeen.id = msgs.maxOfOrNull { it.id } ?: GlobalSeen.id; SocialNav.open(SocialPage.GlobalChat) }
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Global", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(PackCircle).background(accent).padding(horizontal = 12.dp, vertical = 6.dp)
        )
        Spacer(Modifier.width(10.dp))
        if (last != null && enabled) {
            RankAvatar(last.avatar, last.name, 34.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                "${last.name}: ${last.body}", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
        } else {
            Text(if (enabled) "Ngobrol bareng semua pengguna" else "Sedang dimatikan", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.weight(1f))
        }
        if (unread > 0) {
            Box(Modifier.padding(start = 8.dp).clip(PackCircle).background(Color(0xFFE5484D)).padding(horizontal = 7.dp, vertical = 2.dp)) {
                Text(if (unread > 99) "99+" else unread.toString(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
    }
}
