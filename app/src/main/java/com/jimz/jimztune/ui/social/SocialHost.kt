package com.jimz.jimztune.ui.social

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.jimz.jimztune.ui.theme.oceanBackground
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.jimz.jimztune.data.social.SocialNav
import com.jimz.jimztune.data.social.SocialPage

/**
 * Lapisan halaman sosial di atas seluruh aplikasi. Masuk/keluar dari bawah aplikasi dengan geser + fade + sedikit zoom;
 * perpindahan antarhalaman (mis. Pesan -> Chat teman) geser maju/mundur dengan halaman lama ikut bergeser (paralaks).
 */
@Composable
fun SocialHost(tabs: Boolean = false, bottomPad: androidx.compose.ui.unit.Dp = 0.dp) {
    if (!tabs) LaunchedEffect(Unit) { SocialNav.startBadgePolling() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val msg = SocialNav.message
    LaunchedEffect(msg) {
        if (msg != null && !tabs) {
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            SocialNav.message = null
        }
    }
    // Halaman bertab (Pesan, Teman, Chat global, Ruang) tampil DI BAWAH navbar supaya navbar tetap kelihatan seperti Beranda;
    // halaman lain (chat pribadi, ruang, profil, privasi) menutupi layar penuh.
    val top = if (tabs) SocialNav.stack.lastOrNull { it.isTabPage() } else SocialNav.stack.lastOrNull()?.takeIf { !it.isTabPage() }
    var lastTop by remember { mutableStateOf<SocialPage?>(null) }
    if (top != null) lastTop = top
    val depth = SocialNav.stack.size
    val holder = remember { intArrayOf(0) }
    val forward = depth >= holder[0]
    SideEffect { holder[0] = depth }

    AnimatedVisibility(
        visible = top != null,
        enter = slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { (it * 0.3f).toInt() } + fadeIn(tween(300)) + scaleIn(tween(380, easing = FastOutSlowInEasing), initialScale = 0.94f),
        exit = slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { (it * 0.3f).toInt() } + fadeOut(tween(240)) + scaleOut(tween(300), targetScale = 0.96f)
    ) {
        val shown = lastTop ?: return@AnimatedVisibility
        val imeOpen = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
        Box(Modifier.fillMaxSize().oceanBackground(com.jimz.jimztune.ui.theme.LocalCoverTheme.current.accent).blockTouches()) {
            Box(Modifier.fillMaxSize().padding(bottom = if (tabs && !imeOpen) bottomPad else 0.dp)) {
            AnimatedContent(
                targetState = shown,
                transitionSpec = {
                    if (forward) ContentTransform(
                        slideInHorizontally(tween(360, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(260)),
                        slideOutHorizontally(tween(360, easing = FastOutSlowInEasing)) { -it / 4 } + fadeOut(tween(260)) + scaleOut(tween(360), targetScale = 0.95f),
                        targetContentZIndex = 1f
                    ) else ContentTransform(
                        slideInHorizontally(tween(360, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(260)) + scaleIn(tween(360), initialScale = 0.95f),
                        slideOutHorizontally(tween(360, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(260)),
                        targetContentZIndex = -1f
                    )
                },
                label = "social"
            ) { page ->
                val back = { SocialNav.back() }
                when (page) {
                    is SocialPage.Profile -> ProfileViewScreen(page.userId, back)
                    SocialPage.Inbox -> InboxScreen(back)
                    SocialPage.Friends -> FriendsScreen(back)
                    SocialPage.GlobalChat -> GlobalChatScreen(back)
                    SocialPage.Privacy -> PrivacyScreen(back)
                    SocialPage.Rooms -> RoomsHomeScreen(back)
                    is SocialPage.Room -> RoomScreen(page.roomId, back)
                    is SocialPage.Dm -> DmScreen(page.userId, page.name, page.avatar, back)
                }
            }
            }
        }
    }
}

/** Halaman yang tampil di antara konten dan navbar (navbar tetap terlihat). */
fun SocialPage.isTabPage(): Boolean = this is SocialPage.Inbox || this is SocialPage.Friends || this is SocialPage.GlobalChat || this is SocialPage.Rooms
