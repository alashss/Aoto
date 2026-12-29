package com.jimz.jimztune.desktop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import javafx.scene.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Equalizer 10 band, kecepatan putar, dan timer tidur (ala Auvalys). Diterapkan ke setiap MediaPlayer baru. */
object Fx {
    val freqs = listOf("32", "64", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    val gains = mutableStateListOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    var eqOn by mutableStateOf(false)
    var preset by mutableStateOf("Datar")
    var speed by mutableFloatStateOf(1f)

    val presets: Map<String, List<Float>> = linkedMapOf(
        "Datar" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Bass kuat" to listOf(8f, 7f, 5f, 3f, 1f, 0f, 0f, 0f, 0f, 0f),
        "Vokal" to listOf(-2f, -2f, -1f, 1f, 4f, 5f, 4f, 2f, 0f, -1f),
        "Treble" to listOf(0f, 0f, 0f, 0f, 0f, 1f, 3f, 5f, 7f, 8f),
        "Akustik" to listOf(4f, 4f, 3f, 1f, 1f, 1f, 3f, 4f, 3f, 2f),
        "Elektronik" to listOf(6f, 5f, 1f, 0f, -2f, 2f, 1f, 3f, 5f, 6f),
        "Santai" to listOf(3f, 2f, 1f, 0f, -1f, -1f, 0f, 1f, 2f, 3f)
    )

    fun applyPreset(name: String) {
        val g = presets[name] ?: return
        preset = name; eqOn = name != "Datar" || eqOn
        g.forEachIndexed { i, v -> gains[i] = v }
        reapply()
    }

    fun setGain(i: Int, v: Float) { gains[i] = v; preset = "Kustom"; eqOn = true; reapply() }
    fun chooseSpeed(v: Float) { speed = v; reapply() }

    private fun reapply() { Engine.applyFx() }

    /** Dipanggil di thread JavaFX. */
    fun apply(p: MediaPlayer) {
        try {
            p.rate = speed.toDouble().coerceIn(0.5, 2.0)
            val eq = p.audioEqualizer
            eq.isEnabled = eqOn
            val bands = eq.bands
            for (i in 0 until minOf(bands.size, gains.size)) bands[i].gain = gains[i].toDouble().coerceIn(-12.0, 12.0)
        } catch (_: Throwable) { }
    }

    // ---- timer tidur
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var sleepJob: Job? = null
    var sleepLeft by mutableIntStateOf(0); private set

    fun sleepIn(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) { sleepLeft = 0; return }
        sleepLeft = minutes * 60
        sleepJob = scope.launch {
            while (sleepLeft > 0) { delay(1000); sleepLeft-- }
            if (Engine.playing) Engine.toggle()
        }
    }
}

@Composable
internal fun EqualizerPage() {
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Title("Equalizer & efek") }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Equalizer", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("10 band, berlaku untuk semua lagu", color = Mid, fontSize = 12.sp)
                }
                Switch(checked = Fx.eqOn, onCheckedChange = { Fx.eqOn = it; Engine.applyFx() })
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (Fx.presets.keys.toList()).take(4).forEach { n -> Chip(n, Fx.preset == n) { Fx.applyPreset(n) } }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (Fx.presets.keys.toList()).drop(4).forEach { n -> Chip(n, Fx.preset == n) { Fx.applyPreset(n) } }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().panel().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Fx.freqs.forEachIndexed { i, f ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("${Fx.gains[i].toInt()}", color = Color.White, fontSize = 11.sp)
                        Box(Modifier.height(170.dp).width(40.dp), contentAlignment = Alignment.Center) {
                            // Slider vertikal: slider horizontal diputar 270 derajat.
                            Slider(
                                value = Fx.gains[i], onValueChange = { Fx.setGain(i, it) }, valueRange = -12f..12f,
                                modifier = Modifier.requiredWidth(170.dp).graphicsLayerRotate(270f)
                            )
                        }
                        Text(f, color = Mid, fontSize = 11.sp)
                    }
                }
            }
        }
        item { Heading("Kecepatan putar") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(0.75f, 1f, 1.25f, 1.5f).forEach { s -> Chip("${s}x", Fx.speed == s) { Fx.chooseSpeed(s) } }
            }
        }
        item { Heading("Timer tidur") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(15, 30, 45, 60).forEach { m -> Chip("$m mnt", false) { Fx.sleepIn(m) } }
                if (Fx.sleepLeft > 0) {
                    Text("Berhenti dalam ${Fx.sleepLeft / 60}:${"%02d".format(Fx.sleepLeft % 60)}", color = Accent, fontSize = 13.sp)
                    TextButton(onClick = { Fx.sleepIn(0) }) { Text("Batal", color = Mid) }
                }
            }
        }
        item { Text("Pintasan: Ctrl+P = putar/jeda, Ctrl+Kanan/Kiri = lagu berikutnya/sebelumnya.", color = Mid, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
    }
}

private fun Modifier.graphicsLayerRotate(deg: Float): Modifier = this.then(Modifier.graphicsLayer { rotationZ = deg })
