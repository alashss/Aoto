package com.jimz.jimztune.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.drawBehind

@Composable
internal fun LoginPage() {
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var shown by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { shown = true }
    fun go() {
        if (Auth.busy) return
        err = null
        scope.launch { err = Auth.signIn(email, pass); if (err == null) Nav.showLogin = false }
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF17235C), Color(0xFF0C1030), Color(0xFF070A18))))
            drawRect(Brush.radialGradient(listOf(Color(0x446C93FF), Color.Transparent), Offset(size.width * 0.15f, size.height * 0.1f), size.width * 0.5f))
            drawRect(Brush.radialGradient(listOf(Color(0x33F97316), Color.Transparent), Offset(size.width * 0.9f, size.height * 0.95f), size.width * 0.45f))
        },
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(shown, enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 14 }) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(24.dp).widthIn(max = 420.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AotoLogo(112.dp)
                Spacer(Modifier.height(14.dp))
                Text("Aoto", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("Musikmu, bareng temanmu.", color = Mid, fontSize = 14.sp)
                Spacer(Modifier.height(24.dp))
                val shape = RoundedCornerShape(26.dp)
                Column(
                    Modifier.fillMaxWidth().clip(shape).background(Brush.verticalGradient(listOf(Color(0x2AFFFFFF), Color(0x10FFFFFF)))).border(1.dp, Color(0x26FFFFFF), shape).padding(24.dp)
                ) {
                    Text("Masuk", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Pakai akun yang sama seperti di HP.", color = Mid, fontSize = 13.sp)
                    Spacer(Modifier.height(18.dp))
                    ThField(email, { email = it }, "Email", Icons.Rounded.Email, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    ThField(pass, { pass = it }, "Password", Icons.Rounded.Lock, Modifier.fillMaxWidth(), password = true, onGo = { go() })
                    val e = err
                    if (e != null) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = Bad, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(e, color = Bad, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        }
                    }
                    if (!Cloud.configured) {
                        Spacer(Modifier.height(12.dp))
                        Text("Build ini belum punya alamat server (CLOUD_URL / CLOUD_KEY), jadi masuk tidak akan berhasil.", color = Color(0xFFFBBF24), fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    ThGradientButton("Masuk", { go() }, Modifier.fillMaxWidth(), enabled = !Auth.busy) {
                        if (Auth.busy) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text("Masuk", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(50)).background(Color.White)
                        .clickable(enabled = !Auth.busy) {
                            err = null
                            scope.launch { err = Auth.signInWithGoogle(); if (err == null && Auth.session != null) Nav.showLogin = false }
                        }.padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("G", color = Color(0xFF4285F4), fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(10.dp))
                    Text(if (Auth.busy) "Menunggu Google di browser…" else "Lanjut dengan Google", color = Color(0xFF1F1F1F), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
                err?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Color(0xFFFF7A7A), fontSize = 12.sp, textAlign = TextAlign.Center) }
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = { Auth.skip(); Nav.showLogin = false }) { Text("Lewati, pakai tanpa akun", color = Mid, fontSize = 13.sp) }
                Text("Belum punya akun? Daftar lewat app Android dulu.", color = Mid, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
    }
}
