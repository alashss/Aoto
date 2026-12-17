package com.jimz.jimztune.ui.home

import com.jimz.jimztune.ui.theme.PackShape
import com.jimz.jimztune.ui.theme.PackCircle

import androidx.compose.foundation.ExperimentalFoundationApi
import com.jimz.jimztune.ui.theme.cardSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jimz.jimztune.data.remote.Banner
import com.jimz.jimztune.util.openUrl
import kotlinx.coroutines.delay

/**
 * Banner di bagian paling atas Beranda. Posisinya tetap (tidak ikut tergulir), isinya bisa digeser ke samping
 * kalau ada lebih dari satu banner, dan berganti sendiri tiap beberapa detik. Ketuk = buka tautan banner (kalau ada).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BannerCarousel(
    banners: List<Banner>,
    modifier: Modifier = Modifier,
    /** Halaman tambahan setelah banner (mis. kartu peringkat). */
    extraPages: List<@Composable () -> Unit> = emptyList()
) {
    val pageCount = banners.size + extraPages.size
    if (pageCount == 0) return
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val shape = PackShape(24.dp)

    // Geser otomatis tiap 5 detik. Efek dimulai ulang hanya saat halaman SUDAH BERHENTI (settledPage), bukan saat
    // currentPage berganti di tengah animasi; kalau tidak, animasinya ikut terbatalkan dan carousel macet di antara dua kartu.
    LaunchedEffect(pageCount, pagerState.settledPage) {
        if (pageCount > 1) {
            delay(5_000)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage((pagerState.settledPage + 1) % pageCount)
            }
        }
    }

    androidx.compose.foundation.layout.Column(modifier = modifier.fillMaxWidth()) {
        // Kartu berikutnya mengintip di tepi; yang aktif sedikit lebih besar.
        HorizontalPager(
            state = pagerState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val off = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).let { kotlin.math.abs(it) }.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.1f)
                    .graphicsLayer { val sc = 1f - 0.05f * off; scaleX = sc; scaleY = sc; alpha = 1f - 0.35f * off }
                    .clip(shape)
                    .cardSurface(shape)
            ) {
                if (page >= banners.size) {
                    extraPages[page - banners.size]()
                } else {
                    val banner = banners[page]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (banner.linkUrl != null) Modifier.clickable { context.openUrl(banner.linkUrl) } else Modifier)
                    ) {
                        AsyncImage(
                            model = banner.imageUrl,
                            contentDescription = banner.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!banner.title.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
                                    .padding(start = 18.dp, end = 18.dp, top = 36.dp, bottom = 14.dp)
                            ) {
                                Text(
                                    banner.title,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        if (pageCount > 1) {
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(pageCount) { i ->
                    val active = i == pagerState.currentPage
                    val w by androidx.compose.animation.core.animateDpAsState(if (active) 18.dp else 6.dp, label = "dot")
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(w)
                            .clip(PackCircle)
                            .background(Color.White.copy(alpha = if (active) 0.95f else 0.35f))
                    )
                }
            }
        }
    }
}
