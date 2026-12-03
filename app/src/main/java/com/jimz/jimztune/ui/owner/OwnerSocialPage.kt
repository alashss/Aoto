package com.jimz.jimztune.ui.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.mutableStateListOf
import com.jimz.jimztune.data.owner.AdminUser
import com.jimz.jimztune.data.owner.OwnerApi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
import com.jimz.jimztune.data.social.CosmeticItem
import com.jimz.jimztune.data.social.CosmeticsApi
import com.jimz.jimztune.data.social.HolderRow
import com.jimz.jimztune.data.social.SearchRow
import com.jimz.jimztune.data.social.SocialApi
import com.jimz.jimztune.ui.components.GroupCard
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.social.RarityOrder
import com.jimz.jimztune.ui.social.kindLabel
import com.jimz.jimztune.ui.social.rarityColor
import com.jimz.jimztune.ui.social.rarityLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ============================================================================ RINGKASAN SOSIAL

@Composable
internal fun SocialOverviewPage(onBack: () -> Unit) {
    val loader = rememberLoader { CosmeticsApi.socialStats() }
    LaunchedEffect(Unit) { while (true) { delay(10_000); loader.reload() } }
    OwnerScaffold(title = "Ringkasan sosial", subtitle = "Teman, pesan, chat, kosmetik", onBack = onBack) {
        val m = loader.value
        if (m == null) {
            if (loader.error != null) ErrorRow(loader.error ?: "", loader::reload) else LoadingRow()
            return@OwnerScaffold
        }
        val rows = listOf(
            "online" to "Pengguna online sekarang", "friendships" to "Total pertemanan", "pending" to "Permintaan menunggu",
            "dm_today" to "Pesan teman (24 jam)", "chat_today" to "Pesan chat global (24 jam)", "notes" to "Catatan aktif",
            "blocks" to "Total blokir", "cosmetics_given" to "Kosmetik yang di-gift", "equipped" to "Pengguna memakai kosmetik"
        )
        GroupCard {
            rows.forEachIndexed { i, (k, label) ->
                if (i > 0) OwnerDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = Color.White, modifier = Modifier.weight(1f))
                    Text((m[k] ?: 0).toString(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}
