package com.aslen.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.aslen.app.R
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenViewfinderMark
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.findActivity
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val eyebrow: String,
    val title: String,
    val body: String,
    val tags: List<Pair<String, Color>>
)

private val onboardingPages = listOf(
    OnboardingPage(
        eyebrow = "01 · ANINDA GÖRSEL ANALİZ",
        title = "Fotoğraf çek, gerçeğini sadece öğren.",
        body = "Etiket, bitki, ürün veya iddia — cihaz içi okuma ve Gemini ile 3 farklı açıdan net açıklama ve sesli anlatım al.",
        tags = listOf(
            "Fotoğraf" to TubikCoral,
            "Sesli Anlatım" to TubikYellow,
            "4 Profil" to TubikPeriwinkle
        )
    ),
    OnboardingPage(
        eyebrow = "02 · CANLI KAGGLE VERİSİ",
        title = "Sabit liste yok. Tüm Kaggle canlı aranır.",
        body = "Yapay zekâ her fotoğraf için Kaggle API üzerinden gerçek veri setlerini bulur, dosya ve indirme sayılarını doğrular ve başlangıç kodu üretir.",
        tags = listOf(
            "Canlı Arama" to TubikIceBlue,
            "Doğrulama" to TubikSage,
            "ZIP İndir" to TubikYellow
        )
    ),
    OnboardingPage(
        eyebrow = "03 · A / B KIYASLA & HURAFE TESTİ",
        title = "İki seçeneği yan yana ölç.",
        body = "Kararsız kaldığında A ve B fotoğraflarını karşılaştır; yaygın iddiaların doğru mu hurafe mi olduğunu kaynaklarıyla gör.",
        tags = listOf(
            "A / B Kıyas" to TubikSage,
            "Kaynaklı Kontrol" to TubikPeriwinkle
        )
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    isReplay: Boolean = false,
    onFinish: () -> Unit,
    onDismissReplay: (() -> Unit)? = null
) {
    val view = LocalView.current
    // Switch status bar icons dark over the bright TubikSage top stage, then restore light for dark studio!
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars ?: false
        controller?.isAppearanceLightStatusBars = true
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLight
        }
    }

    if (isReplay && onDismissReplay != null) {
        BackHandler(onBack = onDismissReplay)
    }

    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == onboardingPages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Upper Sage Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f)
                .background(TubikSage)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ASLEN",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = TubikInk
                )
                if (!isLast) {
                    TextButton(
                        onClick = { if (isReplay && onDismissReplay != null) onDismissReplay() else onFinish() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Geç", color = TubikInk, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Swipeable Visual Stage synchronized with text pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp, bottom = 12.dp)
            ) { pageIdx ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when (pageIdx) {
                        0 -> AslenViewfinderMark(
                            modifier = Modifier.size(164.dp),
                            accentColor = TubikInk,
                            secondaryColor = TubikCoral
                        )
                        1 -> Image(
                            painter = painterResource(id = R.drawable.vibe_kaggle_studio_3d),
                            contentDescription = "Canlı Kaggle stüdyosu",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        else -> Image(
                            painter = painterResource(id = R.drawable.vibe_compare_stage_3d),
                            contentDescription = "A ve B karşılaştırma",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    }
                }
            }
        }

        // Lower Obsidian Editorial Sheet (Scrollable on compact 640dp phones — zero overflow!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.54f)
                .background(ObsidianBg)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedContent(
                targetState = pagerState.currentPage,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slideSpec = spring<androidx.compose.ui.unit.IntOffset>(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    (slideInHorizontally(slideSpec) { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(slideSpec) { w -> if (forward) -w / 4 else w / 4 } + fadeOut(tween(150)))
                },
                label = "onboarding_copy_switch",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val page = onboardingPages[pageIndex]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = page.eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = TubikSage
                    )
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = page.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        page.tags.forEach { (label, bg) ->
                            val ink = if (bg == TubikPeriwinkle) Color.White else TubikInk
                            Surface(
                                shape = CircleShape,
                                color = bg
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ink,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Page Dots (48dp touch height) + single strong primary CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(onboardingPages.size) { idx ->
                        val selected = idx == pagerState.currentPage
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 28.dp else 10.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "onboarding_dot_w"
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .padding(horizontal = 6.dp)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "Sayfa ${idx + 1}"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) TubikSage else SurfaceCard)
                            )
                        }
                    }
                }

                AslenPrimaryButton(
                    text = if (isLast) (if (isReplay) "Kapat" else "Başla") else "İleri",
                    icon = if (isLast) null else Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = {
                        if (isLast) {
                            if (isReplay && onDismissReplay != null) onDismissReplay() else onFinish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    modifier = Modifier.width(156.dp)
                )
            }
        }
    }
}
