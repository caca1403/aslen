package com.aslen.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.R
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikDisplayFont
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikYellow
import kotlinx.coroutines.launch

private data class OnboardingTag(
    val label: String,
    val color: Color,
    val darkText: Boolean
)

private data class OnboardingSlide(
    val indexTag: String,
    val displayTitle: String,
    val headline: String,
    val subtitle: String,
    val stageColor: Color,
    val tags: List<OnboardingTag>
)

private val OnboardingSlides = listOf(
    OnboardingSlide(
        indexTag = "01 / ASLEN",
        displayTitle = "ASLEN",
        headline = "GÖRSEL BİLİM VE VERİ MOTORU",
        subtitle = "Kamerayı tut veya bir iddia yaz; optik analiz, kaynaklı gerçekler ve 3 katmanlı net açıklama tek ekranda.",
        stageColor = Color(0xFFCAD4CC),
        tags = listOf(
            OnboardingTag("OPTİK", TubikCoral, darkText = false),
            OnboardingTag("VERİ", TubikPeriwinkle, darkText = false),
            OnboardingTag("ANALİZ", TubikIceBlue, darkText = true)
        )
    ),
    OnboardingSlide(
        indexTag = "02 / YAŞA GÖRE",
        displayTitle = "HER YAŞA",
        headline = "DOĞAL SESLİ ANLATIM",
        subtitle = "Çocuklar için sade hikayeler, büyükler için iri yazı ve yavaş sesli okuma, uzmanlar için derin bilim.",
        stageColor = Color(0xFFCBD5CC),
        tags = listOf(
            OnboardingTag("ÇOCUK", TubikYellow, darkText = true),
            OnboardingTag("BÜYÜK YAZI", TubikCoral, darkText = false),
            OnboardingTag("SESLİ", TubikIceBlue, darkText = true)
        )
    ),
    OnboardingSlide(
        indexTag = "03 / KAGGLE & ML",
        displayTitle = "KAGGLE & ML",
        headline = "ÇOK AÇILI VERİ PROJELERİ",
        subtitle = "Her fotoğrafı 3 farklı soruya dönüştür, gerçek veri setleriyle kıyasla ve hazır .ipynb + CSV paketi indir.",
        stageColor = Color(0xFFCAD4CC),
        tags = listOf(
            OnboardingTag("3 AÇI", TubikCoral, darkText = false),
            OnboardingTag("KAGGLE", TubikPeriwinkle, darkText = false),
            OnboardingTag("ML & ZIP", TubikYellow, darkText = true)
        )
    )
)

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { OnboardingSlides.size })
    val scope = rememberCoroutineScope()
    val currentSlide = OnboardingSlides[pagerState.currentPage]
    val isLastPage = pagerState.currentPage == OnboardingSlides.lastIndex
    val stageBgColor by animateColorAsState(
        targetValue = currentSlide.stageColor,
        animationSpec = tween(220),
        label = "onboarding_stage_color"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Upper rounded Sage canvas matching the approved tubik_onboard_lens & viewfinder assets seamlessly
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.49f),
            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            color = stageBgColor,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                // Top Row: Index Tag + Skip button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = currentSlide.indexTag,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "onboarding_index_tag"
                    ) { tag ->
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            ),
                            color = TubikInk.copy(alpha = 0.65f)
                        )
                    }

                    Text(
                        text = "Geç",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TubikInk.copy(alpha = 0.78f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onComplete)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Pager for high-resolution pixel-matched illustrations
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        when (page) {
                            0 -> Image(
                                painter = painterResource(R.drawable.tubik_onboard_lens),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .heightIn(max = 260.dp)
                            )
                            1 -> Image(
                                painter = painterResource(R.drawable.tubik_home_viewfinder),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .heightIn(max = 190.dp)
                            )
                            else -> Image(
                                painter = painterResource(R.drawable.vibe_kaggle_studio_3d),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(22.dp))
                            )
                        }
                    }
                }
            }
        }

        // Lower Deep Obsidian (#141414) Editorial Copy + Pills + Pagination + Pure White CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.51f)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedContent(
                targetState = currentSlide,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(140))
                },
                label = "onboarding_copy"
            ) { slide ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = slide.displayTitle,
                        fontFamily = TubikDisplayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 56.sp,
                        lineHeight = 54.sp,
                        letterSpacing = (-0.5).sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slide.headline,
                        fontFamily = TubikDisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        lineHeight = 28.sp,
                        letterSpacing = 0.2.sp,
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = 20.sp
                        ),
                        color = Color(0xFFA1A1AA),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(2.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        slide.tags.forEach { tag ->
                            Surface(
                                shape = CircleShape,
                                color = tag.color,
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = tag.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = if (tag.darkText) TubikInk else Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Pagination Dots + Pure White Pill CTA Button
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(OnboardingSlides.size) { idx ->
                        val active = pagerState.currentPage == idx
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 26.dp else 8.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "onboarding_dot_width"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                            animationSpec = tween(200),
                            label = "onboarding_dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                // Pure White #FFFFFF Pill CTA with #141414 Circular Arrow on Right
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(CircleShape)
                        .pressScaleHaptic {
                            if (isLastPage) {
                                onComplete()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = pagerState.currentPage + 1,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        },
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 26.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isLastPage) "BAŞLA" else "DEVAM ET",
                            fontFamily = TubikDisplayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp,
                            color = TubikInk
                        )
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(TubikInk),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = if (isLastPage) "Başla" else "Devam et",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
