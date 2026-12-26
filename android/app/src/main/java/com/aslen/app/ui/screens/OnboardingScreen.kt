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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import kotlinx.coroutines.launch

private data class OnboardingTag(
    val label: String,
    val color: Color,
    val darkText: Boolean
)

private data class OnboardingSlide(
    val indexTag: String,
    val eyebrow: String,
    val headline: String,
    val subtitle: String,
    val tags: List<OnboardingTag>
)

private val OnboardingSlides = listOf(
    OnboardingSlide(
        indexTag = "01 / ASLEN",
        eyebrow = "ASLEN",
        headline = "GÖRSEL BİLİM VE\nVERİ MOTORU",
        subtitle = "Kamerayı tut veya bir iddia yaz; optik analiz, kaynaklı gerçekler ve 3 katmanlı net açıklama tek ekranda.",
        tags = listOf(
            OnboardingTag("OPTİK", TubikCoral, darkText = false),
            OnboardingTag("VERİ", TubikPeriwinkle, darkText = false),
            OnboardingTag("ANALİZ", TubikIceBlue, darkText = true)
        )
    ),
    OnboardingSlide(
        indexTag = "02 / YAŞA GÖRE",
        eyebrow = "HER YAŞA UYGUN",
        headline = "DOĞAL SESLİ\nANLATIM",
        subtitle = "Çocuklar için sade hikayeler, büyükler için iri yazı ve yavaş sesli okuma, uzmanlar için derin bilim.",
        tags = listOf(
            OnboardingTag("ÇOCUK", TubikYellow, darkText = true),
            OnboardingTag("BÜYÜK YAZI", TubikCoral, darkText = false),
            OnboardingTag("SESLİ", TubikIceBlue, darkText = true)
        )
    ),
    OnboardingSlide(
        indexTag = "03 / KAGGLE & ML",
        eyebrow = "ÇOK AÇILI",
        headline = "KAGGLE & ML\nPROJELERİ",
        subtitle = "Her fotoğrafı 3 farklı soruya dönüştür, gerçek veri setleriyle kıyasla ve hazır .ipynb + CSV paketi indir.",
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Upper 56% — TubikSage (#CBD5CD) rounded-bottom editorial stage
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.56f),
            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            color = TubikSage,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp)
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

                // Pager for crisp custom vector illustrations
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
                            0 -> OnboardingLensPrismCanvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(236.dp)
                            )
                            1 -> OnboardingWaveformProfileCanvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(236.dp)
                            )
                            else -> OnboardingKaggleCardsCanvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(236.dp)
                            )
                        }
                    }
                }
            }
        }

        // Lower 44% — Deep Obsidian (#141414) Editorial Copy + Tags + White CTA Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.44f)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedContent(
                targetState = currentSlide,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(140))
                },
                label = "onboarding_copy"
            ) { slide ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = slide.eyebrow,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = TubikSage
                    )
                    Text(
                        text = slide.headline,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 27.sp,
                            lineHeight = 31.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White,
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
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            ),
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

/**
 * Slide 1 Vector Illustration:
 * Optical magnifying lens + triangular glass prism + data node constellation.
 */
@Composable
private fun OnboardingLensPrismCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.50f
        val strokeW = 3.dp.toPx()
        val thinStroke = 2.dp.toPx()

        // Data node constellation lines (subtle ink)
        val n1 = Offset(w * 0.16f, h * 0.24f)
        val n2 = Offset(w * 0.27f, h * 0.14f)
        val n3 = Offset(w * 0.80f, h * 0.20f)
        val n4 = Offset(w * 0.87f, h * 0.42f)
        val n5 = Offset(w * 0.78f, h * 0.78f)
        drawLine(TubikInk.copy(alpha = 0.35f), n1, n2, strokeWidth = thinStroke)
        drawLine(TubikInk.copy(alpha = 0.35f), n2, Offset(cx - w * 0.08f, cy - h * 0.12f), strokeWidth = thinStroke)
        drawLine(TubikInk.copy(alpha = 0.35f), n3, n4, strokeWidth = thinStroke)
        drawLine(TubikInk.copy(alpha = 0.35f), n4, n5, strokeWidth = thinStroke)

        // Constellation nodes
        drawCircle(TubikYellow, radius = 7.dp.toPx(), center = n1)
        drawCircle(TubikInk, radius = 7.dp.toPx(), center = n1, style = Stroke(thinStroke))
        drawCircle(TubikCoral, radius = 5.dp.toPx(), center = n2)
        drawCircle(TubikIceBlue, radius = 8.dp.toPx(), center = n3)
        drawCircle(TubikInk, radius = 8.dp.toPx(), center = n3, style = Stroke(thinStroke))
        drawCircle(TubikPeriwinkle, radius = 6.dp.toPx(), center = n4)
        drawCircle(TubikYellow, radius = 6.dp.toPx(), center = n5)
        drawCircle(TubikInk, radius = 6.dp.toPx(), center = n5, style = Stroke(thinStroke))

        // Triangular glass prism (right-back)
        val prismPath = Path().apply {
            moveTo(cx + w * 0.14f, cy - h * 0.28f)
            lineTo(cx + w * 0.30f, cy + h * 0.20f)
            lineTo(cx - w * 0.02f, cy + h * 0.20f)
            close()
        }
        drawPath(prismPath, color = TubikYellow)
        drawPath(
            prismPath,
            color = TubikInk,
            style = Stroke(width = strokeW, join = StrokeJoin.Round)
        )

        // Refracted spectrum rays out of prism
        drawLine(
            color = TubikCoral,
            start = Offset(cx + w * 0.22f, cy - h * 0.02f),
            end = Offset(w * 0.90f, cy - h * 0.14f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = TubikPeriwinkle,
            start = Offset(cx + w * 0.24f, cy + h * 0.05f),
            end = Offset(w * 0.91f, cy + h * 0.04f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = TubikIceBlue,
            start = Offset(cx + w * 0.26f, cy + h * 0.12f),
            end = Offset(w * 0.88f, cy + h * 0.22f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Magnifying lens handle (bottom-left)
        val lensCenter = Offset(cx - w * 0.10f, cy - h * 0.02f)
        val lensRadius = minOf(w, h) * 0.27f
        val handleStart = Offset(lensCenter.x - lensRadius * 0.70f, lensCenter.y + lensRadius * 0.70f)
        val handleEnd = Offset(lensCenter.x - lensRadius * 1.48f, lensCenter.y + lensRadius * 1.48f)
        drawLine(
            color = TubikInk,
            start = handleStart,
            end = handleEnd,
            strokeWidth = 14.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = TubikCoral,
            start = Offset(
                handleStart.x + (handleEnd.x - handleStart.x) * 0.30f,
                handleStart.y + (handleEnd.y - handleStart.y) * 0.30f
            ),
            end = handleEnd,
            strokeWidth = 8.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Magnifying lens body
        drawCircle(color = TubikIceBlue, radius = lensRadius, center = lensCenter)
        drawCircle(
            color = TubikInk,
            radius = lensRadius,
            center = lensCenter,
            style = Stroke(width = strokeW * 1.25f)
        )
        // Inner optical crosshair + highlight
        drawCircle(
            color = Color.White.copy(alpha = 0.70f),
            radius = lensRadius * 0.68f,
            center = lensCenter,
            style = Stroke(width = 2.dp.toPx())
        )
        drawLine(
            color = TubikCoral,
            start = Offset(lensCenter.x - lensRadius * 0.34f, lensCenter.y),
            end = Offset(lensCenter.x + lensRadius * 0.34f, lensCenter.y),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = TubikCoral,
            start = Offset(lensCenter.x, lensCenter.y - lensRadius * 0.34f),
            end = Offset(lensCenter.x, lensCenter.y + lensRadius * 0.34f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = TubikInk, radius = 4.dp.toPx(), center = lensCenter)
    }
}

/**
 * Slide 2 Vector Illustration:
 * Minimalist sound waveform rings + adaptive profile badges.
 */
@Composable
private fun OnboardingWaveformProfileCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.50f
        val strokeW = 2.8.dp.toPx()

        // Concentric acoustic rings
        drawCircle(
            color = TubikInk.copy(alpha = 0.16f),
            radius = h * 0.42f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = TubikInk.copy(alpha = 0.28f),
            radius = h * 0.30f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )

        // Central voice pill capsule
        val pillW = w * 0.46f
        val pillH = h * 0.34f
        drawRoundRect(
            color = TubikInk,
            topLeft = Offset(cx - pillW / 2f, cy - pillH / 2f),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
        )

        // Crisp sound waveform bars inside capsule
        val barHeights = listOf(0.24f, 0.52f, 0.80f, 0.44f, 0.72f, 0.36f, 0.58f, 0.28f)
        val barColors = listOf(
            TubikIceBlue, TubikCoral, TubikYellow, Color.White,
            TubikIceBlue, TubikCoral, TubikYellow, Color.White
        )
        val barSpacing = (pillW * 0.76f) / (barHeights.size - 1)
        val startX = cx - (pillW * 0.38f)
        barHeights.forEachIndexed { idx, frac ->
            val x = startX + idx * barSpacing
            val halfBar = (pillH * 0.36f) * frac
            drawLine(
                color = barColors[idx],
                start = Offset(x, cy - halfBar),
                end = Offset(x, cy + halfBar),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 4 Adaptive Profile Badge Nodes around the acoustic core
        val badges = listOf(
            Triple(Offset(w * 0.20f, h * 0.22f), TubikCoral, 20.dp.toPx()),
            Triple(Offset(w * 0.80f, h * 0.22f), TubikYellow, 20.dp.toPx()),
            Triple(Offset(w * 0.20f, h * 0.78f), TubikIceBlue, 20.dp.toPx()),
            Triple(Offset(w * 0.80f, h * 0.78f), TubikPeriwinkle, 20.dp.toPx())
        )
        badges.forEach { (center, fill, r) ->
            drawCircle(color = fill, radius = r, center = center)
            drawCircle(color = TubikInk, radius = r, center = center, style = Stroke(strokeW))
            // Minimalist head+shoulders glyph dot inside each badge
            drawCircle(
                color = if (fill == TubikPeriwinkle || fill == TubikCoral) Color.White else TubikInk,
                radius = r * 0.24f,
                center = Offset(center.x, center.y - r * 0.16f)
            )
            drawRoundRect(
                color = if (fill == TubikPeriwinkle || fill == TubikCoral) Color.White else TubikInk,
                topLeft = Offset(center.x - r * 0.38f, center.y + r * 0.16f),
                size = Size(r * 0.76f, r * 0.28f),
                cornerRadius = CornerRadius(r * 0.14f, r * 0.14f)
            )
        }
    }
}

/**
 * Slide 3 Vector Illustration:
 * Interconnected 3-angle dataset cards + bar distribution nodes.
 */
@Composable
private fun OnboardingKaggleCardsCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 2.8.dp.toPx()

        // Left: 3 stacked overlapping angle cards (Coral, Ink, Yellow)
        val cardW = w * 0.42f
        val cardH = h * 0.26f
        val cardX = w * 0.10f

        val cards = listOf(
            Triple(Offset(cardX, h * 0.16f), TubikCoral, Color.White),
            Triple(Offset(cardX + 10.dp.toPx(), h * 0.36f), TubikInk, Color.White),
            Triple(Offset(cardX + 20.dp.toPx(), h * 0.56f), TubikYellow, TubikInk)
        )
        cards.forEach { (pos, fill, lineCol) ->
            drawRoundRect(
                color = fill,
                topLeft = pos,
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            drawRoundRect(
                color = TubikInk,
                topLeft = pos,
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(strokeW)
            )
            // Mini editorial bars inside each card
            drawLine(
                color = lineCol,
                start = Offset(pos.x + 14.dp.toPx(), pos.y + cardH * 0.40f),
                end = Offset(pos.x + cardW * 0.62f, pos.y + cardH * 0.40f),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = lineCol.copy(alpha = 0.65f),
                start = Offset(pos.x + 14.dp.toPx(), pos.y + cardH * 0.66f),
                end = Offset(pos.x + cardW * 0.42f, pos.y + cardH * 0.66f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Connector link to right distribution chart
        val linkStart = Offset(cardX + cardW + 16.dp.toPx(), h * 0.49f)
        val chartLeft = w * 0.64f
        drawLine(
            color = TubikInk,
            start = linkStart,
            end = Offset(chartLeft - 8.dp.toPx(), h * 0.49f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(TubikPeriwinkle, radius = 5.dp.toPx(), center = linkStart)

        // Right: Bar distribution panel
        val chartW = w * 0.28f
        val chartH = h * 0.56f
        val chartTop = h * 0.22f
        drawRoundRect(
            color = TubikIceBlue,
            topLeft = Offset(chartLeft, chartTop),
            size = Size(chartW, chartH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        )
        drawRoundRect(
            color = TubikInk,
            topLeft = Offset(chartLeft, chartTop),
            size = Size(chartW, chartH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(strokeW)
        )

        val bars = listOf(
            Pair(0.32f, TubikInk),
            Pair(0.62f, TubikPeriwinkle),
            Pair(0.84f, TubikCoral),
            Pair(0.48f, TubikYellow)
        )
        val innerPad = 12.dp.toPx()
        val barGap = 6.dp.toPx()
        val barWidth = (chartW - innerPad * 2f - barGap * (bars.size - 1)) / bars.size
        val baseLine = chartTop + chartH - innerPad
        val maxBarH = chartH - innerPad * 2.4f

        bars.forEachIndexed { idx, (ratio, col) ->
            val bh = maxBarH * ratio
            val bx = chartLeft + innerPad + idx * (barWidth + barGap)
            drawRoundRect(
                color = col,
                topLeft = Offset(bx, baseLine - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRoundRect(
                color = TubikInk,
                topLeft = Offset(bx, baseLine - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(1.8.dp.toPx())
            )
        }
    }
}
