package com.jimz.jimztune.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.player.fx.AudioFx
import com.jimz.jimztune.player.fx.FxState
import com.jimz.jimztune.ui.components.OptionChip
import com.jimz.jimztune.ui.components.SoftCard
import com.jimz.jimztune.ui.tools.Fader
import com.jimz.jimztune.ui.tools.Stagger

private class StemPreset(val label: String, val f: (FxState) -> FxState)

private val PRESETS = listOf(
    StemPreset("Asli") { it.copy(stemBass = 1f, stemVocal = 1f, stemGuitar = 1f, stemHigh = 1f) },
    StemPreset("Karaoke") { it.copy(stemBass = 1f, stemVocal = 0f, stemGuitar = 1f, stemHigh = 1f) },
    StemPreset("Tanpa bass") { it.copy(stemBass = 0f, stemVocal = 1f, stemGuitar = 1f, stemHigh = 1f) },
    StemPreset("Tanpa gitar") { it.copy(stemBass = 1f, stemVocal = 1f, stemGuitar = 0f, stemHigh = 1f) },
    StemPreset("Fokus vokal") { it.copy(stemBass = 0.6f, stemVocal = 1.4f, stemGuitar = 0.5f, stemHigh = 0.9f) },
    StemPreset("Akustik") { it.copy(stemBass = 0.5f, stemVocal = 1f, stemGuitar = 1.2f, stemHigh = 0.4f) }
)

/** Lab Suara: empat fader untuk mengecilkan atau menghilangkan bass, vokal, gitar/melodi, dan treble. */
@Composable
fun StemLabTab() {
    val s = AudioFx.state
    val playing = androidx.lifecycle.viewmodel.compose.viewModel<com.jimz.jimztune.player.PlayerViewModel>().ui.isPlaying
    Stagger(0) {
        SoftCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                Fader("Bass", Icons.Rounded.Speaker, s.stemBass, Color(0xFFFF7A59), playing, { v -> AudioFx.update { copy(stemBass = v) } })
                Fader("Vokal", Icons.Rounded.Mic, s.stemVocal, Color(0xFF4FD1C5), playing, { v -> AudioFx.update { copy(stemVocal = v) } })
                Fader("Gitar", Icons.Rounded.Piano, s.stemGuitar, Color(0xFFFFC857), playing, { v -> AudioFx.update { copy(stemGuitar = v) } })
                Fader("Treble", Icons.Rounded.MusicNote, s.stemHigh, Color(0xFF8E7CFF), playing, { v -> AudioFx.update { copy(stemHigh = v) } })
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Stagger(1) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PRESETS.forEach { p ->
                val d = p.f(FxState())
                val on = d.stemBass == s.stemBass && d.stemVocal == s.stemVocal && d.stemGuitar == s.stemGuitar && d.stemHigh == s.stemHigh
                OptionChip(p.label, on, { AudioFx.update { p.f(this) } })
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Stagger(2) {
        Text(
            "Pemisahan lewat filter tiga pita (bass di bawah 180 Hz, tengah, treble di atas 6,5 kHz) dan posisi stereo. Vokal: menghapus semua yang ada di tengah mix pada pita tengah, jadi 0% benar-benar menghilangkan suara penyanyi yang di-mix di tengah. Gitar: konten samping pada pita tengah. Sisa gema atau vokal latar yang diletakkan ke samping bisa masih terdengar, dan instrumen lain yang juga di tengah (misalnya snare) ikut mengecil. Hasil paling bersih di lagu stereo.",
            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.55f), modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
