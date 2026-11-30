package com.jimz.jimztune.ui.social

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/** Keadaan adegan pembuka yang sedang jalan; isi halaman profil ikut bergerak (tersedot, bergetar, dll). */
object HeroScene {
    var effect by mutableStateOf<String?>(null)
    var p by mutableFloatStateOf(1f)
}

private const val TWO_PI = (2 * PI).toFloat()
private fun jit(i: Int, k: Int): Float { val x = sin(i * 12.9898 + k * 78.233) * 43758.5453; return (x - floor(x)).toFloat() * 2f - 1f }
private fun ez(x: Float): Float { val c = x.coerceIn(0f, 1f); return c * c * (3f - 2f * c) }
private fun lerpF(a: Float, b: Float, f: Float) = a + (b - a) * f
private fun burst(p: Float, at: Float, dur: Float, amp: Float): Float {
    if (p < at || p > at + dur) return 0f
    val k = 1f - (p - at) / dur
    return amp * k * k
}

/** Mengubah isi halaman mengikuti adegan owner: lubang hitam menyedot, petir mengguncang, pedang menghantam, api bergelombang. */
fun Modifier.heroWarp(): Modifier = graphicsLayer {
    val e = HeroScene.effect
    val p = HeroScene.p
    if (e == null || p >= 1f) return@graphicsLayer
    val dp = density
    val tick = (p * 90f).toInt()
    val jx = jit(tick, 1)
    val jy = jit(tick, 2)
    transformOrigin = TransformOrigin(0.5f, 0.38f)
    when (e) {
        "fx_void" -> {
            val lean = ez(p / 0.12f)
            val suck = ez((p - 0.12f) / 0.43f)
            val back = ez((p - 0.75f) / 0.13f)
            val gone = (suck * (1f - back)).coerceIn(0f, 1f)
            // sebelum disedot: bergetar halus; saat disedot: mengecil, berputar, memanjang ke pusat lubang
            val s = if (p < 0.75f) 1f - 0.97f * suck.pow(1.5f) else lerpF(0.03f, 1f, back) + 0.08f * sin(back * PI.toFloat())
            scaleX = s * (1f + 0.35f * gone * sin(suck * 9f).coerceAtLeast(0f))
            scaleY = s
            rotationZ = if (p < 0.75f) 600f * suck * suck else -420f * (1f - back)
            alpha = if (p < 0.75f) (1f - suck.pow(3f)).coerceIn(0f, 1f) else back.coerceIn(0f, 1f)
            translationX = (jx * 2.5f * lean * (1f - suck) + 14f * sin(p * 80f) * lean * (1f - suck)) * dp
            translationY = jy * 2.5f * lean * (1f - suck) * dp
        }
        "fx_storm" -> {
            val a = burst(p, 0.20f, 0.08f, 11f) + burst(p, 0.38f, 0.08f, 13f) + burst(p, 0.56f, 0.08f, 15f) + burst(p, 0.72f, 0.12f, 24f)
            val wind = ez(p / 0.1f) * (1f - ez((p - 0.8f) / 0.1f))
            translationX = (jx * a + sin(p * TWO_PI * 6f) * 2f * wind) * dp
            translationY = jy * a * 0.6f * dp
            val sc = 1f - a * 0.0012f
            scaleX = sc; scaleY = sc
        }
        "fx_slayer" -> {
            val land = 0.34f
            val pulse = if (p < land) 0f else exp(-(p - land) * 22f)
            translationX = jx * burst(p, land, 0.16f, 16f) * dp + jx * 1.5f * dp * ez((p - 0.16f) / 0.18f) * (if (p < land) 1f else 0f)
            translationY = (jy * burst(p, land, 0.16f, 10f) + 14f * pulse) * dp
            scaleY = 1f - 0.05f * pulse
            scaleX = 1f + 0.02f * pulse
        }
        "fx_phoenix" -> {
            val heat = ez((p - 0.02f) / 0.12f) * (1f - ez((p - 0.8f) / 0.15f))
            val arrive = burst(p, 0.72f, 0.1f, 9f)
            val pulse = if (p in 0.72f..0.84f) sin((p - 0.72f) / 0.12f * PI.toFloat()) else 0f
            scaleX = 1f + 0.005f * sin(p * TWO_PI * 28f) * heat + 0.035f * pulse
            scaleY = 1f + 0.004f * sin(p * TWO_PI * 22f + 1f) * heat + 0.035f * pulse
            translationY = (sin(p * TWO_PI * 22f) * 1.6f * heat + jy * arrive) * dp
            translationX = jx * arrive * dp
        }
        "fx_demon" -> {
            val rumble = ez((p - 0.34f) / 0.3f) * (1f - ez((p - 0.76f) / 0.1f)) * 5f
            val a = burst(p, 0.10f, 0.08f, 8f) + burst(p, 0.66f, 0.1f, 14f) + burst(p, 0.756f, 0.14f, 30f)
            translationX = jx * (a + rumble + 0.6f) * dp
            translationY = jy * (a + rumble + 0.6f) * 0.7f * dp
            val sc = 1f - burst(p, 0.756f, 0.1f, 0.03f)
            scaleX = sc; scaleY = sc
        }

    }
}

// ============================================================================================ efek suara

/**
 * Efek suara adegan pembuka yang dibuat langsung dari gelombang (tanpa berkas audio): gemuruh, petir, dentang pedang, jeritan api,
 * raungan naga. Diputar sebagai bunyi game yang tidak mengambil fokus audio, jadi musik tidak terhenti.
 */
internal object OwnerSfx {
    private const val SR = 22050
    private val rng = java.util.Random(11)
    private val live = java.util.Collections.synchronizedList(mutableListOf<AudioTrack>())

    private fun mk(sec: Float) = FloatArray((sec * SR).toInt().coerceAtLeast(1))
    private fun noise(n: Int) = FloatArray(n) { rng.nextFloat() * 2f - 1f }
    private fun env(t: Float, atk: Float, pw: Float): Float = if (t < atk) t / atk else (1f - (t - atk) / (1f - atk)).coerceAtLeast(0f).pow(pw)

    private fun boom(sec: Float, f0: Float, f1: Float): FloatArray {
        val x = mk(sec); var ph = 0f
        val nz = noise(x.size); var y = 0f
        for (i in x.indices) {
            val t = i / x.size.toFloat()
            val f = f0 * (f1 / f0).pow(t)
            ph += TWO_PI * f / SR
            y += 0.04f * (nz[i] - y)
            x[i] = (sin(ph) * 0.9f + y * 2.2f) * env(t, 0.01f, 2.4f)
        }
        return x
    }

    private fun whoosh(sec: Float, rising: Boolean): FloatArray {
        val x = mk(sec); val nz = noise(x.size); var y = 0f; var z = 0f
        for (i in x.indices) {
            val t = i / x.size.toFloat()
            val k = if (rising) t else 1f - t
            val a = 0.03f + 0.4f * k * k
            y += a * (nz[i] - y); z += a * 0.6f * (y - z)
            x[i] = (y - z) * 5f * sin(PI.toFloat() * t).pow(1.4f)
        }
        return x
    }

    private fun thunder(sec: Float): FloatArray {
        val x = mk(sec); val nz = noise(x.size); var y = 0f; var z = 0f
        for (i in x.indices) {
            val t = i / x.size.toFloat()
            val a = 0.5f * (1f - t).pow(3f) + 0.02f
            y += a * (nz[i] - y); z += 0.03f * (y - z)
            val crack = if (t < 0.03f) nz[i] * (1f - t / 0.03f) else 0f
            x[i] = (y * 2.6f + z * 4f) * env(t, 0.02f, 1.6f) + crack * 0.9f
        }
        return x
    }

    private fun clang(): FloatArray {
        val x = mk(2.2f); val fr = floatArrayOf(1180f, 1760f, 2610f, 3520f, 4410f)
        val nz = noise(x.size)
        for (i in x.indices) {
            val t = i / SR.toFloat()
            var s = 0f
            for (k in fr.indices) s += sin(TWO_PI * fr[k] * t) * exp(-t * (3f + 2.2f * k)) / (1f + k * 0.4f)
            x[i] = s * 0.8f + (if (t < 0.02f) nz[i] * (1f - t / 0.02f) else 0f)
        }
        return x
    }

    private fun chime(): FloatArray {
        val x = mk(2.6f); val fr = floatArrayOf(1318f, 1760f, 2349f)
        for (i in x.indices) {
            val t = i / SR.toFloat()
            var s = 0f
            for (k in fr.indices) s += sin(TWO_PI * fr[k] * t) * exp(-t * (1.6f + k * 0.5f))
            x[i] = s * 0.35f
        }
        return x
    }

    private fun hum(sec: Float, base: Float): FloatArray {
        val x = mk(sec)
        for (i in x.indices) {
            val t = i / x.size.toFloat(); val s = i / SR.toFloat()
            val trem = 0.75f + 0.25f * sin(TWO_PI * 5f * s)
            x[i] = (sin(TWO_PI * base * s) + 0.6f * sin(TWO_PI * base * 1.5f * s) + 0.4f * sin(TWO_PI * base * 2.01f * s)) * 0.3f * trem * sin(PI.toFloat() * t).pow(0.8f)
        }
        return x
    }

    private fun screech(sec: Float): FloatArray {
        val x = mk(sec); var ph = 0f
        for (i in x.indices) {
            val t = i / x.size.toFloat(); val s = i / SR.toFloat()
            val f = (1400f + 1500f * sin(PI.toFloat() * t)) * (1f + 0.03f * sin(TWO_PI * 18f * s))
            ph += TWO_PI * f / SR
            x[i] = (sin(ph) + 0.5f * sin(2f * ph) + 0.25f * sin(3f * ph)) * 0.35f * env(t, 0.08f, 1.2f)
        }
        return x
    }

    private fun roar(sec: Float): FloatArray {
        val x = mk(sec); var ph = 0f; val nz = noise(x.size); var y = 0f
        for (i in x.indices) {
            val t = i / x.size.toFloat(); val s = i / SR.toFloat()
            val f = 85f - 30f * t + 6f * sin(TWO_PI * 7f * s)
            ph += TWO_PI * f / SR
            val saw = ((ph / TWO_PI) % 1f) * 2f - 1f
            y += 0.18f * (nz[i] - y)
            val am = 0.7f + 0.3f * sin(TWO_PI * 26f * s)
            x[i] = tanh((saw * 1.2f + y * 2.5f) * 2.2f * am) * 0.7f * env(t, 0.1f, 1.1f)
        }
        return x
    }

    private fun glass(): FloatArray {
        val x = mk(3f); val nz = noise(x.size); var y = 0f
        val pings = FloatArray(40) { 2500f + rng.nextFloat() * 5500f }
        val starts = FloatArray(40) { rng.nextFloat() * 1.4f }
        for (i in x.indices) {
            val t = i / SR.toFloat()
            y += 0.7f * (nz[i] - y)
            var s = (nz[i] - y) * exp(-t * 7f) * 1.6f
            for (k in pings.indices) { val d = t - starts[k]; if (d > 0f) s += sin(TWO_PI * pings[k] * d) * exp(-d * 18f) * 0.1f }
            x[i] = s
        }
        return x
    }

    private fun crackle(sec: Float): FloatArray {
        val x = mk(sec); var y = 0f
        for (i in x.indices) {
            val t = i / x.size.toFloat()
            val imp = if (rng.nextFloat() < 0.004f) (rng.nextFloat() * 2f - 1f) * 2f else 0f
            y += 0.5f * (imp - y)
            x[i] = (y + (rng.nextFloat() - 0.5f) * 0.05f) * (1f - t).pow(0.6f)
        }
        return x
    }

    private fun rain(sec: Float): FloatArray {
        val x = mk(sec); val nz = noise(x.size); var y = 0f
        for (i in x.indices) { y += 0.3f * (nz[i] - y); x[i] = (nz[i] - y) * 0.35f * sin(PI.toFloat() * i / x.size).pow(0.5f) }
        return x
    }

    private fun play(x: FloatArray, gain: Float) {
        try {
            val data = ShortArray(x.size) { (x[it].coerceIn(-1f, 1f) * gain * 32000f).toInt().toShort() }
            val at = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SR).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(data.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            at.write(data, 0, data.size)
            live.add(at)
            at.play()
            CoroutineScope(Dispatchers.Default).launch {
                delay(x.size * 1000L / SR + 400L)
                try { at.release() } catch (_: Exception) { }
                live.remove(at)
            }
        } catch (_: Exception) { }
    }

    private class Cue(val at: Float, val gain: Float, val make: () -> FloatArray)

    private fun cues(effect: String): List<Cue> = when (effect) {
        "fx_void" -> listOf(
            Cue(0.00f, 0.5f) { hum(3.5f, 55f) }, Cue(0.11f, 0.8f) { whoosh(5.5f, true) }, Cue(0.12f, 0.5f) { hum(5f, 72f) },
            Cue(0.55f, 0.5f) { hum(3f, 40f) }, Cue(0.74f, 1.0f) { boom(1.6f, 90f, 35f) }, Cue(0.75f, 0.6f) { whoosh(1.2f, false) }, Cue(0.80f, 0.9f) { boom(2.4f, 70f, 28f) }
        )
        "fx_storm" -> listOf(
            Cue(0.02f, 0.3f) { rain(9f) }, Cue(0.20f, 0.9f) { thunder(2.6f) }, Cue(0.38f, 0.95f) { thunder(3f) },
            Cue(0.56f, 1.0f) { thunder(3.2f) }, Cue(0.72f, 1.0f) { thunder(4.2f) }, Cue(0.72f, 0.6f) { boom(1.8f, 80f, 35f) }
        )
        "fx_slayer" -> listOf(
            Cue(0.15f, 0.6f) { whoosh(1.6f, true) }, Cue(0.34f, 1.0f) { clang() }, Cue(0.34f, 1.0f) { boom(1.4f, 110f, 40f) },
            Cue(0.40f, 0.6f) { chime() }, Cue(0.62f, 0.5f) { chime() }
        )
        "fx_phoenix" -> listOf(
            Cue(0.02f, 0.5f) { whoosh(3.5f, true) }, Cue(0.03f, 0.5f) { crackle(4f) }, Cue(0.22f, 0.7f) { screech(1.6f) },
            Cue(0.50f, 0.7f) { screech(1.8f) }, Cue(0.60f, 0.6f) { whoosh(1.6f, false) }, Cue(0.72f, 0.9f) { boom(1.4f, 100f, 40f) },
            Cue(0.72f, 0.6f) { crackle(3.5f) }, Cue(0.74f, 0.7f) { screech(2.2f) }
        )
        "fx_demon" -> listOf(
            Cue(0.07f, 0.9f) { roar(2.4f) }, Cue(0.09f, 0.5f) { whoosh(3.5f, true) }, Cue(0.12f, 0.4f) { crackle(3f) },
            Cue(0.34f, 0.7f) { hum(5f, 38f) }, Cue(0.42f, 0.7f) { whoosh(4f, true) },
            Cue(0.60f, 1.0f) { roar(3f) }, Cue(0.62f, 0.8f) { boom(1.8f, 85f, 30f) },
            Cue(0.69f, 0.7f) { whoosh(1.8f, true) }, Cue(0.70f, 0.6f) { crackle(3.5f) },
            Cue(0.745f, 1.0f) { boom(2.2f, 95f, 28f) }, Cue(0.755f, 1.0f) { glass() }, Cue(0.80f, 0.6f) { whoosh(2f, false) }
        )
        else -> emptyList()
    }

    /** Jalankan semua isyarat suara sesuai garis waktu adegan; berhenti rapi kalau dibatalkan. */
    suspend fun run(effect: String, durationMs: Long) {
        val list = cues(effect)
        if (list.isEmpty()) return
        val t0 = System.currentTimeMillis()
        try {
            for (c in list.sortedBy { it.at }) {
                val wait = (c.at * durationMs).toLong() - (System.currentTimeMillis() - t0)
                if (wait > 0) delay(wait)
                val data = withContext(Dispatchers.Default) { c.make() }
                play(data, c.gain * 0.55f)
            }
            delay(5000L)
        } finally {
            withContext(NonCancellable) { stopAll() }
        }
    }

    fun stopAll() {
        synchronized(live) { live.toList() }.forEach { try { it.stop(); it.release() } catch (_: Exception) { } }
        live.clear()
    }
}
