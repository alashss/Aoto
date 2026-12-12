package com.jimz.jimztune.ui.player

import com.jimz.jimztune.ui.theme.PackCircle

import com.jimz.jimztune.ui.theme.glassLite
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.Palette
import com.jimz.jimztune.ui.tools.pressable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.jimz.jimztune.ui.components.ChoiceRow
import com.jimz.jimztune.ui.components.MenuDivider
import com.jimz.jimztune.ui.components.MenuRow
import com.jimz.jimztune.ui.components.OptionChip
import com.jimz.jimztune.ui.components.SectionHeader
import com.jimz.jimztune.ui.components.SheetTitle
import com.jimz.jimztune.ui.components.SoftCard
import com.jimz.jimztune.ui.components.SwitchRow
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.lyrics.LyricsState
import com.jimz.jimztune.data.lyrics.TranslationState
import com.jimz.jimztune.ui.components.JimzBottomSheet
import com.jimz.jimztune.ui.components.SheetAction

/** Tombol kecil di pojok halaman lirik yang membuka pengaturan lirik (ukuran, rata teks, terjemahan, sumber). */
@Composable
fun LyricsSettingsButton(
    state: LyricsState.Ready,
    translation: TranslationState,
    onRetry: () -> Unit,
    onNextSource: () -> Unit,
    onTranslationChanged: () -> Unit,
    modifier: Modifier = Modifier,
    positionMs: Long = 0L,
    songTitle: String = "",
    songArtist: String = "",
    songCover: String? = null,
    onPickSource: (Int) -> Unit = {},
    onStartTapSync: () -> Unit = {},
    onTranscribe: (() -> Unit)? = null
) {
    var open by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var karaoke by remember { mutableStateOf(false) }
    var pickingSource by remember { mutableStateOf(false) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val ctx = androidx.compose.ui.platform.LocalContext.current

    Row(modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TopPill(Icons.Rounded.Mic, "Mode karaoke", enabled = state.lyrics.lines.isNotEmpty()) { karaoke = true }
        TopPill(Icons.Rounded.Palette, "Poster lirik") { sharing = true }
        TopPill(Icons.Rounded.Tune, "Pengaturan lirik") { open = true }
    }

    if (karaoke) {
        KaraokeScreen(state.lyrics, state.songId, songTitle, songArtist, onClose = { karaoke = false })
    }
    if (sharing) {
        LyricShareSheet(state.lyrics, positionMs, songTitle, songArtist, songCover, onDismiss = { sharing = false })
    }
    if (pickingSource) {
        LyricSourceSheet(state, songTitle, onPick = onPickSource, onDismiss = { pickingSource = false })
    }
    if (!open) return
    val prefs = AppGraph.lyricsPrefs
    val sizeNames = listOf("Kecil", "Normal", "Besar", "Sangat besar")

    val names = com.jimz.jimztune.data.lyrics.LyricsPrefs.ANIM_NAMES
    val previews = com.jimz.jimztune.data.lyrics.LyricsPrefs.PREVIEW_NAMES

    JimzBottomSheet(onDismiss = { open = false }) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            SheetTitle(
                Icons.Rounded.Tune,
                "Pengaturan lirik",
                subtitle = songTitle.ifBlank { null },
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // ---------------------------------------------------------- tampilan teks
            SectionHeader("Tampilan teks")
            SoftCard {
                ChoiceRow("Ukuran teks", sizeNames.indices.toList(), prefs.sizeLevel, { sizeNames[it] }) { target ->
                    var guard = 0
                    while (prefs.sizeLevel < target && guard++ < 6) prefs.sizeUp()
                    while (prefs.sizeLevel > target && guard++ < 12) prefs.sizeDown()
                }
                ChoiceRow("Mode lirik", com.jimz.jimztune.data.lyrics.LyricsPrefs.MODE_NAMES.indices.toList(), prefs.mode, { com.jimz.jimztune.data.lyrics.LyricsPrefs.MODE_NAMES.getOrElse(it) { "Daftar" } }) {
                    prefs.updateMode(it)
                }
                ChoiceRow("Warna isian", com.jimz.jimztune.data.lyrics.LyricsPrefs.HIGHLIGHT_NAMES.indices.toList(), prefs.highlight, { com.jimz.jimztune.data.lyrics.LyricsPrefs.HIGHLIGHT_NAMES.getOrElse(it) { "Putih" } }) {
                    prefs.updateHighlight(it)
                }
                ChoiceRow("Rata teks", listOf(0, 1), prefs.align, { if (it == 1) "Tengah" else "Kiri" }) { target ->
                    if (prefs.align != target) prefs.toggleAlign()
                }
                ChoiceRow("Animasi baris", names.indices.toList(), prefs.animStyle, { names.getOrElse(it) { "Karaoke" } }) {
                    prefs.updateAnimStyle(it)
                }
                ChoiceRow("Pratinjau di bawah sampul", previews.indices.toList(), prefs.preview, { previews.getOrElse(it) { "Satu baris" } }) {
                    prefs.updatePreview(it)
                }
                SwitchRow("Buramkan baris lain", "Baris yang belum / sudah lewat dibuat buram", prefs.blurOthers, prefs::updateBlurOthers)
            }

            SectionHeader("Lirik dari audio")
            var quota by remember { mutableStateOf<com.jimz.jimztune.data.lyrics.AudioTranscriber.Quota?>(null) }
            androidx.compose.runtime.LaunchedEffect(open) {
                quota = com.jimz.jimztune.data.lyrics.AudioTranscriber.quota(AppGraph.auth.validToken())
            }
            SoftCard {
                if (onTranscribe != null) {
                    val q = quota
                    val resetText = if (q != null && q.resetAt > 0) java.text.SimpleDateFormat("HH.mm", java.util.Locale.getDefault()).format(java.util.Date(q.resetAt)) else null
                    MenuRow(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Lirik salah? Buat dari audio",
                        subtitle = when {
                            q == null -> "AI mendengarkan lagu dan menulis liriknya dengan waktu per kata"
                            q.remaining <= 0 -> "Kesempatan hari ini habis · reset jam ${resetText ?: "besok"}"
                            else -> "Sisa ${q.remaining} dari ${q.limit} hari ini" + (resetText?.let { " · reset jam $it" } ?: "")
                        },
                        onClick = { open = false; onTranscribe() }
                    )
                    MenuDivider()
                }
                SwitchRow(
                    "Buat otomatis kalau tidak ada",
                    "Lagu tanpa lirik di sumber mana pun didengarkan AI dan diubah jadi teks bersinkron. Butuh login, dibatasi per hari.",
                    prefs.autoTranscribe,
                    prefs::updateAutoTranscribe
                )
            }

            // ---------------------------------------------------------- bahasa
            SectionHeader("Bahasa")
            SoftCard {
                SwitchRow(
                    "Terjemahan ke Indonesia",
                    when {
                        !prefs.translateEnabled -> "Mati"
                        translation is TranslationState.Loading -> "Menerjemahkan…"
                        translation is TranslationState.NotNeeded -> "Tidak perlu, lirik ini sudah berbahasa Indonesia"
                        translation is TranslationState.Failed -> "Gagal menghubungi layanan terjemahan. Matikan lalu nyalakan lagi untuk mencoba"
                        translation is TranslationState.Ready -> "Dari bahasa ${translation.languageName} (mesin, bisa kurang pas)"
                        else -> "Aktif"
                    },
                    prefs.translateEnabled,
                    {
                        prefs.updateTranslateEnabled(it)
                        onTranslationChanged()
                    }
                )
                if (prefs.translateEnabled) {
                    SwitchRow(
                        "Lagu bahasa Inggris juga",
                        "Untuk lagu yang seluruhnya berbahasa Inggris. Bagian Inggris di lagu Indonesia / Jawa selalu diterjemahkan.",
                        prefs.translateEnglish,
                        {
                            prefs.updateTranslateEnglish(it)
                            onTranslationChanged()
                        }
                    )
                }
                SwitchRow(
                    "Romanisasi (huruf Latin)",
                    "Jepang dibaca per kata termasuk kanji (partikel は → wa), Korea, Arab, Rusia, dst. tampil di bawah liriknya",
                    prefs.romanize,
                    prefs::updateRomanize
                )
            }

            // ---------------------------------------------------------- waktu lirik
            if (state.lyrics.synced) {
                SectionHeader("Waktu lirik")
                SoftCard {
                    val off = prefs.offsetMs(state.songId)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                (if (off > 0) "+$off" else "$off") + " ms",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black
                            )
                            Text("Plus = lirik muncul lebih cepat", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                        }
                        IconButton(onClick = { prefs.setOffsetMs(state.songId, (off - 100).coerceAtLeast(-15_000L)) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Lebih lambat")
                        }
                        IconButton(onClick = { prefs.setOffsetMs(state.songId, (off + 100).coerceAtMost(15_000L)) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Lebih cepat")
                        }
                    }
                    Spacer(Modifier.size(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OptionChip("Reset", off == 0L, { prefs.setOffsetMs(state.songId, 0L) })
                        OptionChip("Atur dengan ketuk", false, {
                            open = false
                            onStartTapSync()
                        })
                    }
                }
            }

            // ---------------------------------------------------------- sumber
            SectionHeader("Sumber lirik")
            MenuGroupFlat {
                MenuRow(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Pilih sumber lirik",
                    subtitle = "Sekarang: ${state.lyrics.source} · ${state.sources.count { it.index >= 0 }} dari ${state.sources.size} sumber punya lirik",
                    onClick = { pickingSource = true }
                )
            }

            // ---------------------------------------------------------- aksi
            SectionHeader("Lainnya")
            MenuGroupFlat {
                MenuRow(
                    icon = Icons.Rounded.Mic,
                    label = "Mode karaoke",
                    subtitle = "Lirik raksasa per kata, hitung mundur, skor suara lewat mikrofon",
                    onClick = {
                        open = false
                        karaoke = true
                    }
                )
                MenuDivider()
                MenuRow(
                    icon = Icons.Rounded.Share,
                    label = "Bagikan lirik sebagai gambar",
                    subtitle = "Pilih baris, lalu kirim sebagai kotak atau story",
                    onClick = {
                        open = false
                        sharing = true
                    }
                )
                MenuDivider()
                MenuRow(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Salin semua lirik",
                    subtitle = "Salin seluruh teks lirik ke papan klip",
                    onClick = {
                        val text = state.lyrics.lines.joinToString("\n") { it.text }.trim()
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(text))
                        android.widget.Toast.makeText(ctx, "Lirik disalin", android.widget.Toast.LENGTH_SHORT).show()
                    }
                )
                MenuDivider()
                MenuRow(
                    icon = Icons.Rounded.Refresh,
                    label = "Cari ulang lirik",
                    subtitle = "Abaikan simpanan, ambil lagi dari semua sumber",
                    onClick = {
                        open = false
                        onRetry()
                    }
                )
            }
            Spacer(Modifier.size(20.dp))
        }
    }
}

/** Kelompok baris menu tanpa jarak samping tambahan (sudah berada di dalam kolom ber-padding). */
@Composable
private fun MenuGroupFlat(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    com.jimz.jimztune.ui.components.GroupCard(content = content)
}


@Composable
private fun TopPill(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).glassLite(PackCircle).clip(PackCircle)
            .pressable(enabled, onClick),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = Color.White.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(22.dp))
    }
}
