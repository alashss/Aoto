package com.jimz.jimztune.ui.tools

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jimz.jimztune.AppGraph
import com.jimz.jimztune.data.model.SearchItem
import com.jimz.jimztune.data.model.SearchType
import com.jimz.jimztune.ui.theme.AppTheme
import com.jimz.jimztune.ui.theme.PackCircle
import com.jimz.jimztune.ui.theme.PackShape

private const val ROUNDS = 10

private class Q(val line: String, val answer: SearchItem, val options: List<SearchItem>)

private fun durSec(t: String?): Int {
    val p = t?.split(":")?.mapNotNull { it.trim().toIntOrNull() } ?: return 0
    return p.fold(0) { a, b -> a * 60 + b }
}

/** Kumpulan lagu milikmu: favorit, riwayat, unduhan, dan isi playlist. */
private fun pool(): List<SearchItem> =
    (AppGraph.library.favorites + AppGraph.history.load() + AppGraph.downloads.songs + AppGraph.library.playlists.flatMap { it.songs })
        .filter { it.type == SearchType.SONG }
        .distinctBy { it.id }

private suspend fun makeQuestion(all: List<SearchItem>, used: MutableSet<String>, allowNet: Boolean): Q? {
    val order = all.filter { it.id !in used }.shuffled()
    // Utamakan lagu yang liriknya sudah tersimpan (instan), baru yang perlu mengunduh.
    val cached = order.filter { AppGraph.lyricsRepo.hasCache(it.id) }
    val tryList = if (allowNet) cached + order.filter { it !in cached }.take(3) else cached
    for (s in tryList.take(6)) {
        val ly = try { AppGraph.lyricsRepo.get(s, durSec(s.durationText)).firstOrNull() } catch (_: Exception) { null } ?: continue
        val lines = ly.lines.map { it.text.trim() }.filter { it.length in 14..70 }
        if (lines.size < 4) continue
        used += s.id
        val wrong = all.filter { it.id != s.id && it.title.lowercase() != s.title.lowercase() }.shuffled().take(3)
        if (wrong.size < 3) return null
        return Q(lines.drop(lines.size / 6).random(), s, (wrong + s).shuffled())
    }
    return null
}

/** Tebak lagu dari satu baris lirik, 10 ronde, pilihan ganda dari lagu-lagu di perpustakaanmu. */
@Composable
fun LyricQuizScreen(onClose: () -> Unit) {
    val accent = AppTheme.colors.accent
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sp = remember { ctx.getSharedPreferences("jimztune_quiz", Context.MODE_PRIVATE) }
    val all = remember { pool() }
    val used = remember { mutableSetOf<String>() }
    var q by remember { mutableStateOf<Q?>(null) }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(sp.getInt("best", 0)) }
    var picked by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(tick) {
        if (round >= ROUNDS) return@LaunchedEffect
        loading = true; picked = null
        val n = makeQuestion(all, used, allowNet = true)
        if (n == null) { if (q == null) failed = true else round = ROUNDS } else q = n
        loading = false
    }
    val done = round >= ROUNDS
    LaunchedEffect(done) {
        if (done && score > best) { best = score; sp.edit().putInt("best", score).apply() }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xFF08080C)).statusBarsPadding().navigationBarsPadding()) {
            Column(Modifier.fillMaxSize().padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tebak Lirik", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Skor ", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                            CountUp(score, fontSize = 13, color = accent)
                            Text("  ·  Streak ", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                            CountUp(streak, fontSize = 13, color = if (streak >= 3) Color(0xFFFFB020) else Color.White)
                            Text(if (streak >= 3) " 🔥" else "", fontSize = 12.sp)
                            Text("  ·  Rekor $best", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                    }
                    Box(Modifier.size(42.dp).clip(PackCircle).background(Color(0xFF1C1C1E)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, null, tint = Color.White)
                    }
                }
                Spacer(Modifier.height(12.dp))
                val prog by androidx.compose.animation.core.animateFloatAsState(round / ROUNDS.toFloat(), androidx.compose.animation.core.tween(500), label = "qp")
                Box(Modifier.fillMaxWidth().height(5.dp).clip(PackCircle).background(Color.White.copy(alpha = 0.1f))) {
                    Box(Modifier.fillMaxWidth(prog.coerceAtLeast(0.01f)).height(5.dp).background(Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.5f)))))
                }
                Spacer(Modifier.height(18.dp))
                when {
                    all.size < 4 -> Msg("Butuh minimal 4 lagu di favorit, riwayat, unduhan, atau playlist.")
                    failed && q == null -> Msg("Belum ada lagu dengan lirik yang bisa dipakai. Putar beberapa lagu dulu supaya liriknya tersimpan, lalu coba lagi.")
                    done -> Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                        val ring by androidx.compose.animation.core.animateFloatAsState(score / ROUNDS.toFloat(), androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "qr")
                        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                drawArc(Color.White.copy(alpha = 0.1f), -90f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(18f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                                drawArc(accent, -90f, 360f * ring, false, style = androidx.compose.ui.graphics.drawscope.Stroke(18f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                            }
                            Row(verticalAlignment = Alignment.Bottom) {
                                CountUp(score, fontSize = 56, color = accent)
                                Text(" / $ROUNDS", color = Color.White.copy(alpha = 0.6f), fontSize = 20.sp, modifier = Modifier.padding(bottom = 8.dp))
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            when { score >= best && score > 0 -> "Rekor baru! 🏆"; score >= 8 -> "Hafal banget 🔥"; score >= 5 -> "Lumayan, telingamu tajam"; else -> "Ayo dengar lebih banyak lagi" },
                            color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(24.dp))
                        Btn("Main lagi", accent, Color.Black) {
                            used.clear(); round = 0; score = 0; streak = 0; failed = false; q = null; tick++
                        }
                    }
                    loading || q == null -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Menyiapkan soal…", color = Color.White.copy(alpha = 0.6f))
                    }
                    else -> {
                        val cur = q!!
                        Text("Ronde ${round + 1} dari $ROUNDS", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Text("“${cur.line}”", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black, lineHeight = 34.sp)
                        Spacer(Modifier.height(24.dp))
                        androidx.compose.runtime.key(round) {
                            cur.options.forEachIndexed { oi, o ->
                                val state = when {
                                    picked == null -> 0
                                    o.id == cur.answer.id -> 1
                                    o.id == picked -> 2
                                    else -> 3
                                }
                                Stagger(oi) { QuizOption(o, state, accent) {
                                    picked = o.id
                                    if (o.id == cur.answer.id) { score++; streak++ } else streak = 0
                                } }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (picked != null) Btn(if (round + 1 >= ROUNDS) "Lihat skor" else "Lanjut", accent, Color.Black) { round++; tick++ }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizOption(o: SearchItem, state: Int, accent: Color, onClick: () -> Unit) {
    val bg by androidx.compose.animation.animateColorAsState(
        when (state) { 1 -> Color(0xFF1F8F4E); 2 -> Color(0xFFB3261E); else -> Color(0xFF1C1C1E) }, androidx.compose.animation.core.tween(280), label = "qb"
    )
    val shake = remember { androidx.compose.animation.core.Animatable(0f) }
    val pop by androidx.compose.animation.core.animateFloatAsState(if (state == 1) 1.04f else 1f, androidx.compose.animation.core.spring(0.35f, 500f), label = "qs")
    LaunchedEffect(state) {
        if (state == 2) {
            for (x in listOf(-16f, 14f, -10f, 8f, -4f, 0f)) shake.animateTo(x, androidx.compose.animation.core.tween(55))
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp)
            .graphicsLayer { translationX = shake.value * density; scaleX = pop; scaleY = pop }
            .clip(PackShape(16.dp)).background(bg).pressable(enabled = state == 0, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(o.title, color = Color.White.copy(alpha = if (state == 3) 0.4f else 1f), fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(o.subtitle.substringBefore(" • "), color = Color.White.copy(alpha = if (state == 3) 0.25f else 0.6f), fontSize = 12.sp, maxLines = 1)
        }
        if (state == 1) Text("✓", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
        if (state == 2) Text("✗", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
    }
}

@Composable
private fun Msg(t: String) {
    Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
        Text(t, color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center, fontSize = 15.sp)
    }
}

@Composable
private fun Btn(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(PackCircle).background(bg).clickable(onClick = onClick).padding(vertical = 15.dp), contentAlignment = Alignment.Center) {
        Text(label, color = fg, fontWeight = FontWeight.Bold)
    }
}
