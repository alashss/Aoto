package com.jimz.jimztune.ui.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.owner.AdminConfig
import com.jimz.jimztune.data.owner.AdminStats
import com.jimz.jimztune.data.owner.OwnerApi
import com.jimz.jimztune.ui.components.GroupCard
import com.jimz.jimztune.ui.components.JimzDialog
import com.jimz.jimztune.ui.components.PillTextButton
import com.jimz.jimztune.ui.theme.LocalCoverTheme
import kotlinx.coroutines.launch
import org.json.JSONObject

private enum class OwnerPage { Hub, Control, Live, Banners, Announcements, Donate, Update, Users, Stats, Failed, ChatMod, ChatRules, SocialStats, Versions }

/**
 * Panel Owner. Hanya bisa dibuka akun yang didaftarkan di tabel `owners` server.
 * (Pengamanan sebenarnya ada di database: semua tulis/baca data sensitif diperiksa is_owner() di server.)
 */
@Composable
fun OwnerPanelScreen(onBack: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(OwnerPage.Hub) }
    val back = { page = OwnerPage.Hub }
    when (page) {
        OwnerPage.Hub -> HubPage(onBack = onBack, onOpen = { page = it })
        OwnerPage.Control -> ControlPage(onBack = back)
        OwnerPage.Live -> LivePage(onBack = back)
        OwnerPage.Update -> UpdatePage(onBack = back)
        OwnerPage.Banners -> BannersPage(onBack = back)
        OwnerPage.Announcements -> AnnouncementsPage(onBack = back)
        OwnerPage.Donate -> DonatePage(onBack = back)
        OwnerPage.Users -> UsersPage(onBack = back)
        OwnerPage.Stats -> StatsPage(onBack = back)
        OwnerPage.Failed -> FailedPage(onBack = back)
        OwnerPage.ChatMod -> ChatModerationPage(onBack = back)
        OwnerPage.ChatRules -> ChatRulesPage(onBack = back)
        OwnerPage.SocialStats -> SocialOverviewPage(onBack = back)
        OwnerPage.Versions -> VersionsPage(onBack = back, onAnnounce = { page = OwnerPage.Announcements })
    }
}

/** Kelompok saklar fitur: judul, lalu (kunci, nama, keterangan). Kunci yang tidak tersimpan = menyala. */
private val FeatureGroups: List<Pair<String, List<Triple<String, String, String>>>> = listOf(
    "Pemutar & lagu" to listOf(
        Triple("search", "Pencarian", "Tab Cari bisa dipakai"),
        Triple("lyrics", "Lirik", "Lirik & terjemahan di pemutar dan widget"),
        Triple("downloads", "Unduhan offline", "Pengguna bisa mengunduh lagu"),
        Triple("player_tools", "Timer tidur & kontrol suara", "Tombol timer, equalizer, dan efek suara di pemutar"),
        Triple("import_playlist", "Impor playlist", "Impor playlist dari layanan lain"),
        Triple("share", "Bagikan playlist & lagu", "Tautan bagikan playlist dan lagu")
    ),
    "Sosial & peringkat" to listOf(
        Triple("ranking", "Peringkat (semua)", "Layar peringkat dan kartunya di Beranda. Mati = semua peringkat hilang"),
        Triple("top_listeners", "Top pendengar", "Kartu dan tab peringkat waktu mendengar"),
        Triple("top_donors", "Top donatur", "Kartu dan tab peringkat donasi"),
        Triple("profile", "Profil pengguna", "Halaman profil dan ubah profil"),
        Triple("profile_stats", "Statistik di profil", "Statistik mendengar dan riwayat putar di profil"),
        Triple("profile_view", "Lihat profil orang lain", "Ketuk nama di peringkat/chat untuk membuka profil"),
        Triple("friends", "Teman & pesan", "Daftar teman, permintaan, dan chat pribadi"),
        Triple("chat", "Chat global", "Ruang obrolan semua pengguna")
    ),
    "Statistik pribadi" to listOf(
        Triple("streak", "Streak", "Kartu streak di Beranda dan menu Streak di Setelan")
    ),
    "Donasi" to listOf(
        Triple("donate", "Menu & popup donasi", "Tombol Traktir kopi dan popup donasi. Mati = semua tentang donasi hilang")
    ),
    "Akun" to listOf(
        Triple("signup", "Pendaftaran akun baru", "Orang baru bisa membuat akun")
    ),
    "Tampilan tambahan" to listOf(
        Triple("island", "Dynamic Island", "Menu Dynamic Island di Setelan"),
        Triple("widget", "Widget lirik", "Menu Widget lirik di Setelan")
    )
)

@Composable
private fun HubPage(onBack: () -> Unit, onOpen: (OwnerPage) -> Unit) {
    val stats = rememberLoader { OwnerApi.stats() }
    // Ringkasan diperbarui sendiri tiap 30 detik selama halaman terbuka.
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            stats.reload()
        }
    }

    OwnerScaffold(title = "Panel Owner", subtitle = "Kontrol penuh Aoto", onBack = onBack) {
        val s = stats.value
        when {
            s != null -> StatsCard(s)
            stats.error != null -> ErrorRow(stats.error ?: "", stats::reload)
            else -> LoadingRow()
        }

        OwnerSection("Pantau")
        TileGrid(listOf(
            Tile(Icons.Rounded.Insights, "Statistik", "Waktu dengar & jam ramai") { onOpen(OwnerPage.Stats) },
            Tile(Icons.Rounded.Sensors, "Live", "Siapa memutar apa sekarang") { onOpen(OwnerPage.Live) },
            Tile(Icons.Rounded.People, "Pengguna", "Daftar, suspend & ban") { onOpen(OwnerPage.Users) },
            Tile(Icons.Rounded.SystemUpdate, "Versi user", "Yang masih ketinggalan") { onOpen(OwnerPage.Versions) }
        ))

        OwnerSection("Konten")
        TileGrid(listOf(
            Tile(Icons.Rounded.ViewCarousel, "Banner", "Pasang & urutkan") { onOpen(OwnerPage.Banners) },
            Tile(Icons.Rounded.Campaign, "Pengumuman", "Kirim ke semua user") { onOpen(OwnerPage.Announcements) },
            Tile(Icons.Rounded.Coffee, "Donasi", "Teks, tautan, popup") { onOpen(OwnerPage.Donate) }
        ))

        OwnerSection("Komunitas")
        TileGrid(listOf(
            Tile(Icons.Rounded.Forum, "Moderasi chat", "Hapus, bisukan, sematkan") { onOpen(OwnerPage.ChatMod) },
            Tile(Icons.Rounded.Gavel, "Aturan chat", "Kata terlarang & mode lambat") { onOpen(OwnerPage.ChatRules) },
            Tile(Icons.Rounded.Insights, "Ringkasan sosial", "Online, pesan, pertemanan") { onOpen(OwnerPage.SocialStats) }
        ))

        OwnerSection("Sistem")
        TileGrid(listOf(
            Tile(Icons.Rounded.Construction, "Kontrol app", "Maintenance, Rewind, fitur") { onOpen(OwnerPage.Control) },
            Tile(Icons.Rounded.ErrorOutline, "Lagu gagal", "Error pemutaran") { onOpen(OwnerPage.Failed) },
            Tile(Icons.Rounded.SystemUpdate, "Versi & update", "Wajib update, rilis") { onOpen(OwnerPage.Update) }
        ))
    }
}

@Composable
private fun StatsCard(s: AdminStats) {
    val accent = LocalCoverTheme.current.accent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.12f), Color.White.copy(alpha = 0.05f))))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(OwnerOk))
            Spacer(Modifier.width(8.dp))
            Text("${s.online} online sekarang", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
        Text(s.users.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text("total pengguna", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat("Aktif 24 jam", s.active24h.toString(), Modifier.weight(1f))
            MiniStat("Baru 7 hari", s.new7d.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat("Putar hari ini", s.playsToday.toString(), Modifier.weight(1f))
            MiniStat("Diblokir", s.blocked.toString(), Modifier.weight(1f), if (s.blocked > 0) OwnerDanger else Color.White)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier, valueColor: Color = Color.White) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
    }
}

/** Ubin menu dua kolom: ikon bulat berwarna, judul, dan keterangan singkat. */
@Composable
private fun TileGrid(tiles: List<Tile>) {
    val accent = LocalCoverTheme.current.accent
    tiles.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { t ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .clickable(onClick = t.onClick)
                        .padding(14.dp)
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) { Icon(t.icon, null, tint = accent, modifier = Modifier.size(22.dp)) }
                    Spacer(Modifier.height(12.dp))
                    Text(t.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                    Text(t.sub, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f), maxLines = 2, modifier = Modifier.padding(top = 2.dp))
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

private class Tile(val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val sub: String, val onClick: () -> Unit)

// ============================================================================ KONTROL APLIKASI

@Composable
private fun ControlPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loader = rememberLoader { OwnerApi.config() }
    val cfg = loader.value

    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var offTitle by remember { mutableStateOf("") }
    var offMessage by remember { mutableStateOf("") }
    var confirmOff by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    // Isi kolom teks sekali, begitu data pertama tiba.
    LaunchedEffect(cfg?.let { true }) {
        if (cfg != null) {
            title = cfg.homeMaintenanceTitle
            message = cfg.homeMaintenanceMessage
            offTitle = cfg.disabledTitle
            offMessage = cfg.disabledMessage
        }
    }

    fun patch(changes: JSONObject, okText: String) {
        if (busy) return
        scope.launch {
            busy = true
            val err = OwnerApi.patchConfig(changes)
            toast(context, err ?: okText)
            busy = false
            loader.reload()
        }
    }

    OwnerScaffold(title = "Kontrol aplikasi", subtitle = "Perubahan langsung sampai ke semua pengguna", onBack = onBack) {
        if (cfg == null) {
            if (loader.error != null) ErrorRow(loader.error ?: "", loader::reload) else LoadingRow()
            return@OwnerScaffold
        }

        OwnerSection("Maintenance beranda")
        GroupCard {
            OwnerSwitchRow(
                title = "Beranda sedang diperbaiki",
                subtitle = if (cfg.homeMaintenance) "AKTIF: user hanya melihat playlist, favorit, dan unduhan (banner tetap tampil)"
                else "Mati: beranda tampil normal",
                checked = cfg.homeMaintenance,
                enabled = !busy,
                onChange = { on ->
                    patch(JSONObject().put("home_maintenance", on), if (on) "Mode perbaikan beranda dinyalakan" else "Beranda kembali normal")
                }
            )
        }
        OwnerField(title, { title = it.take(80) }, "Judul yang dilihat user")
        OwnerField(message, { message = it.take(300) }, "Pesan yang dilihat user", singleLine = false, minLines = 3)
        PillTextButton(
            "Simpan teks perbaikan",
            onClick = {
                patch(
                    JSONObject().put("home_maintenance_title", title.trim()).put("home_maintenance_message", message.trim()),
                    "Teks disimpan"
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && title.isNotBlank() && message.isNotBlank()
        )

        OwnerSection("Rewind")
        val released = cfg.features["rewind"] == true
        Text(
            if (released) "Rewind SUDAH dirilis: semua user bisa membukanya."
            else "Rewind BELUM dirilis: hanya kamu yang bisa melihat. User baru melihatnya setelah kamu menekan Munculkan.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        PillTextButton(
            if (released) "Tarik kembali Rewind" else "Munculkan Rewind ke semua user",
            onClick = {
                if (!busy) scope.launch {
                    busy = true
                    val err = OwnerApi.setFeature(cfg.features, "rewind", !released)
                    toast(context, err ?: if (!released) "Rewind dimunculkan" else "Rewind ditarik")
                    busy = false
                    loader.reload()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy
        )

        OwnerSection("Saklar fitur")
        Text(
            "Mati = fitur hilang / tidak bisa dibuka untuk SEMUA pengguna. Kamu sebagai owner tetap bisa memakainya untuk menguji.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FeatureGroups.forEach { (groupTitle, items) ->
            Text(
                groupTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
            )
            GroupCard {
                items.forEachIndexed { i, (key, name, desc) ->
                    if (i > 0) OwnerDivider()
                    val on = cfg.features[key] != false
                    OwnerSwitchRow(
                        title = name,
                        subtitle = if (on) desc else "DIMATIKAN untuk semua pengguna (kamu tetap bisa memakainya)",
                        checked = on,
                        enabled = !busy,
                        onChange = { v ->
                            if (!busy) scope.launch {
                                busy = true
                                val err = OwnerApi.setFeature(cfg.features, key, v)
                                toast(context, err ?: if (v) "$name dinyalakan" else "$name dimatikan")
                                busy = false
                                loader.reload()
                            }
                        }
                    )
                }
            }
        }
        val offCount = FeatureGroups.sumOf { g -> g.second.count { cfg.features[it.first] == false } }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillTextButton(
                "Nyalakan semua" + if (offCount > 0) " ($offCount mati)" else "",
                onClick = {
                    if (!busy) scope.launch {
                        busy = true
                        val err = OwnerApi.setAllFeatures(true)
                        toast(context, err ?: "Semua fitur dinyalakan")
                        busy = false
                        loader.reload()
                    }
                },
                primary = false,
                enabled = !busy && offCount > 0,
                modifier = Modifier.weight(1f)
            )
        }

        OwnerSection("Matikan seluruh aplikasi")
        GroupCard {
            OwnerSwitchRow(
                title = "Aplikasi aktif",
                subtitle = if (cfg.appEnabled) "Semua user bisa memakai aplikasi" else "DIMATIKAN: user melihat layar terkunci (kamu tetap bisa masuk)",
                checked = cfg.appEnabled,
                enabled = !busy,
                onChange = { on ->
                    if (on) patch(JSONObject().put("app_enabled", true), "Aplikasi dinyalakan kembali") else confirmOff = true
                }
            )
        }
        OwnerField(offTitle, { offTitle = it.take(80) }, "Judul layar terkunci")
        OwnerField(offMessage, { offMessage = it.take(300) }, "Pesan layar terkunci", singleLine = false, minLines = 3)
        PillTextButton(
            "Simpan teks layar terkunci",
            onClick = {
                patch(
                    JSONObject().put("disabled_title", offTitle.trim()).put("disabled_message", offMessage.trim()),
                    "Teks disimpan"
                )
            },
            modifier = Modifier.fillMaxWidth(),
            primary = false,
            enabled = !busy && offTitle.isNotBlank() && offMessage.isNotBlank()
        )
    }

    if (confirmOff) {
        JimzDialog(
            onDismiss = { confirmOff = false },
            icon = Icons.Rounded.Construction,
            title = "Matikan aplikasi?",
            message = "Semua pengguna (selain kamu) akan langsung melihat layar terkunci dan musiknya berhenti.",
            confirmLabel = "Matikan",
            destructive = true,
            onConfirm = {
                confirmOff = false
                patch(JSONObject().put("app_enabled", false), "Aplikasi dimatikan")
            }
        )
    }
}
