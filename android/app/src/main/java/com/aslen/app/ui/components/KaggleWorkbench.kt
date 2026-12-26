package com.aslen.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.R
import com.aslen.app.model.DataScienceStep
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.KaggleQueryExample
import com.aslen.app.model.MlProblemCard
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TextTertiary
import com.aslen.app.ui.theme.VibeCobalt
import com.aslen.app.ui.theme.VibeCoral
import com.aslen.app.ui.theme.VibeSage
import com.aslen.app.ui.theme.VibeSunYellow
import com.aslen.app.ui.theme.tabular
import java.util.Locale
import kotlinx.coroutines.delay

private val CodeCanvasBg = Color(0xFF161618)
private val CodeHeaderBg = Color(0xFF1D1E24)
private val CodeExplainBg = Color(0xFF1A1B20)
private val CodeTextDefault = Color(0xFFE4E4E7)

private val PythonKeywords = setOf(
    "import", "from", "as", "def", "return", "for", "in", "if", "else", "elif",
    "with", "class", "True", "False", "None", "and", "or", "not", "try", "except",
    "finally", "lambda", "pass", "while", "break", "continue", "is", "yield",
    "async", "await", "raise", "assert", "del", "global", "nonlocal", "print"
)

/**
 * VibeMove-styled Data Science & Kaggle Workbench displaying a signature Deep Cobalt
 * Dataset Overview hero card, 3-column VibeProgressRingCard metrics, distribution
 * histogram, interactive ML project selector + blueprint card, 4-stage interactive
 * roadmap, syntax-highlighted code studio, and 1-tap ZIP/notebook export CTA.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KaggleWorkbenchSection(
    insight: KaggleInsight,
    onExportKaggleZip: () -> Unit,
    initialMlIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var detailMlCard by remember { mutableStateOf<MlProblemCard?>(null) }

    val mlCount = insight.mlCards.size
    val safeInitialMlIndex = if (mlCount > 0) initialMlIndex.coerceIn(0, mlCount - 1) else 0
    var activeMlIndex by remember(insight.datasetId, safeInitialMlIndex, mlCount) {
        mutableIntStateOf(safeInitialMlIndex)
    }
    val activeMlCard = insight.mlCards.getOrNull(activeMlIndex)

    // Interactive progressive roadmap state (1/4 .. 4/4) scoped to active ML project.
    var completedSteps by remember(insight.datasetId, activeMlIndex) {
        mutableStateOf(setOf<Int>())
    }
    var activeStepIndex by remember(insight.datasetId, activeMlIndex) {
        mutableIntStateOf(0)
    }

    val openExternalUrl: (String) -> Unit = { rawUrl ->
        val trimmed = rawUrl.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)))
            }
        }
    }

    val formattedObserved = remember(insight.observedValue) {
        if (insight.observedValue % 1.0 == 0.0) {
            insight.observedValue.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", insight.observedValue)
        }
    }
    val formattedCount = remember(insight.recordCount) {
        formatCompactRecordCount(insight.recordCount)
    }
    val datasetLogicText = remember(insight.datasetOverview, insight.interpretation) {
        insight.datasetOverview.ifBlank { insight.interpretation }
    }
    val percentileFraction = remember(insight.percentile) {
        (insight.percentile / 100f).coerceIn(0.08f, 1f)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // -------------------------------------------------------------------
        // 1. Signature Deep Cobalt (VibeCobalt) Dataset Overview Hero Card
        // -------------------------------------------------------------------
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = VibeCobalt,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.vibe_kaggle_studio_3d),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.48f to VibeCobalt.copy(alpha = 0.35f),
                                    1f to VibeCobalt
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dataset,
                                contentDescription = null,
                                tint = Color(0xFFFAFAFA),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "KAGGLE VERİ STÜDYOSU",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = insight.domain,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color(0xFFFAFAFA),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (insight.url.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScaleHaptic { openExternalUrl(insight.url) }
                                .semantics { contentDescription = "Kaggle veri setini tarayıcıda aç" },
                            shape = CircleShape,
                            color = Color(0xFFFAFAFA)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "Kaggle'da Aç",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ObsidianBg,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                // Full readable dataset slug
                if (insight.slug.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.26f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Text(
                            text = insight.slug,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp
                            ),
                            color = Color(0xFFE2EEFF),
                            maxLines = 2,
                            softWrap = true,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Veri Seti Mantığı
                if (datasetLogicText.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "VERİ SETİ MANTIĞI",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.74f)
                        )
                        Text(
                            text = datasetLogicText,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = Color.White.copy(alpha = 0.94f)
                        )
                    }
                }

                // Monospace keyColumns outlined pills
                if (insight.keyColumns.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = "ANA SÜTUNLAR",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.70f)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            insight.keyColumns.forEach { col ->
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f))
                                ) {
                                    Text(
                                        text = col,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            letterSpacing = 0.sp,
                                            fontSize = 10.5.sp
                                        ),
                                        color = Color(0xFFFAFAFA),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        // Clean 3-column VibeProgressRingCard metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VibeProgressRingCard(
                icon = Icons.Rounded.BarChart,
                value = formattedObserved,
                unit = insight.unit.ifBlank { "Gözlenen" },
                progress = percentileFraction,
                accentColor = VibeCoral,
                modifier = Modifier.weight(1f)
            )
            VibeProgressRingCard(
                icon = Icons.Rounded.AutoAwesome,
                value = "%${insight.percentile}",
                unit = "Persentil",
                progress = percentileFraction,
                accentColor = VibeCobalt,
                modifier = Modifier.weight(1f)
            )
            VibeProgressRingCard(
                icon = Icons.Rounded.Dataset,
                value = formattedCount,
                unit = "Kayıt",
                progress = 0.85f,
                accentColor = VibeSage,
                modifier = Modifier.weight(1f)
            )
        }

        // Distribution histogram card
        KaggleHistogramCard(insight = insight)

        // -------------------------------------------------------------------
        // 2. Interactive ML Project Selector (P1 · P2 · P3) + Active Blueprint
        // -------------------------------------------------------------------
        if (insight.mlCards.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "ML PROJE PLANI",
                            style = MaterialTheme.typography.labelSmall,
                            color = VibeCoral
                        )
                        Text(
                            text = insight.projectTitle.ifBlank { "ML Problem Kartları" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Text(
                            text = "${insight.mlCards.size} Proje",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Interactive P1 · P2 · P3 selector pills in VibeCoral / VibeSage
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(insight.mlCards) { idx, card ->
                        val isSelected = idx == activeMlIndex
                        val pillColor = if (idx % 2 == 0) VibeCoral else VibeSage
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScaleHaptic { activeMlIndex = idx },
                            shape = CircleShape,
                            color = if (isSelected) pillColor else SurfaceCard,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) pillColor else HairlineBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "P${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color(0xFFFAFAFA) else VibeCoral
                                )
                                Text(
                                    text = card.taskType.ifBlank { "Proje" },
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.sp),
                                    color = if (isSelected) Color(0xFFFAFAFA) else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Active Selected ML Project Blueprint Card
                activeMlCard?.let { selected ->
                    ActiveMlProjectPanel(
                        projectIndex = activeMlIndex,
                        totalProjects = insight.mlCards.size,
                        card = selected,
                        onOpenDetail = { detailMlCard = selected }
                    )
                }
            }
        }

        // -------------------------------------------------------------------
        // 3. 4-Stage Interactive Roadmap (1/4 -> 4/4)
        // -------------------------------------------------------------------
        if (insight.projectRoadmap.isNotEmpty()) {
            val roadmapTotal = insight.projectRoadmap.size
            val completedCount = completedSteps.count { it in 0 until roadmapTotal }
            val allDone = completedCount >= roadmapTotal
            val progressTarget = completedCount.toFloat() / roadmapTotal.toFloat()
            val animatedProgress by animateFloatAsState(
                targetValue = progressTarget,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "roadmap_progress"
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "İNTERAKTİF YOL HARİTASI",
                            style = MaterialTheme.typography.labelSmall,
                            color = VibeCoral
                        )
                        Text(
                            text = "Adım Adım ML Projesi",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (allDone) VibeSage else VibeCoral.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (allDone) VibeSage else VibeCoral.copy(alpha = 0.50f)
                        )
                    ) {
                        Text(
                            text = "${completedCount.coerceAtLeast(0)}/$roadmapTotal",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = if (allDone) Color(0xFFFAFAFA) else VibeCoral,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (allDone) VibeSage else HairlineBorder
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        // Live progress meter header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (allDone) {
                                    "TÜM AŞAMALAR TAMAMLANDI"
                                } else {
                                    "AŞAMA ${(activeStepIndex + 1).coerceAtMost(roadmapTotal)}/$roadmapTotal · AKTİF"
                                },
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = if (allDone) Color(0xFF8BE0B0) else VibeCoral
                            )
                            if (completedCount > 0) {
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .pressScaleHaptic {
                                            completedSteps = emptySet()
                                            activeStepIndex = 0
                                        },
                                    shape = CircleShape,
                                    color = SurfaceElevated,
                                    border = BorderStroke(1.dp, HairlineBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Sıfırla",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // VibeCoral -> VibeSage progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(ObsidianBg)
                                .border(0.5.dp, HairlineBorder, CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(VibeCoral, VibeSage)
                                        )
                                    )
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        insight.projectRoadmap.forEachIndexed { idx, step ->
                            val isCompleted = idx in completedSteps
                            val isActive = idx == activeStepIndex && !allDone
                            val matchingQuery = if (insight.kaggleQueries.isNotEmpty()) {
                                insight.kaggleQueries[idx % insight.kaggleQueries.size]
                            } else {
                                null
                            }

                            InteractiveRoadmapStepRow(
                                index = idx,
                                step = step,
                                isActive = isActive,
                                isCompleted = isCompleted,
                                isLast = idx == insight.projectRoadmap.lastIndex,
                                activeStageQuery = if (isActive) matchingQuery else null,
                                onSelectStep = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeStepIndex = idx
                                },
                                onCompleteAndAdvance = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val updated = completedSteps + idx
                                    completedSteps = updated
                                    val nextPending = (0 until roadmapTotal)
                                        .firstOrNull { it > idx && it !in updated }
                                        ?: (0 until roadmapTotal).firstOrNull { it !in updated }
                                    if (nextPending != null) {
                                        activeStepIndex = nextPending
                                    }
                                },
                                onOpenKaggle = { url -> openExternalUrl(url) }
                            )
                        }

                        AnimatedVisibility(
                            visible = allDone,
                            enter = fadeIn(tween(220)) + expandVertically(),
                            exit = fadeOut(tween(150)) + shrinkVertically()
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = VibeSage,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFFFAFAFA),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Proje yol haritası tamamlandı!",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color(0xFFFAFAFA)
                                        )
                                        Text(
                                            text = "Artık CSV, görseller ve başlangıç defterini tek tıkla Kaggle'a aktarabilirsin.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------------
        // 4. Syntax-Highlighted Dark Code Studio (#161618 / #1D1E24)
        // -------------------------------------------------------------------
        if (insight.kaggleQueries.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = VibeCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "KOD STÜDYOSU",
                            style = MaterialTheme.typography.labelSmall,
                            color = VibeCoral
                        )
                        Text(
                            text = "Çalıştırılabilir Python & Kaggle Sorguları",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                insight.kaggleQueries.forEach { query ->
                    KaggleCodeEditorCard(
                        query = query,
                        onOpenKaggle = { openExternalUrl(query.kaggleSearchUrl) }
                    )
                }
            }
        }

        // -------------------------------------------------------------------
        // 5. Crisp White Pill "Kaggle ZIP + Notebook İndir" Export Card
        // -------------------------------------------------------------------
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(VibeCobalt.copy(alpha = 0.35f))
                            .border(1.dp, VibeCobalt, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderZip,
                            contentDescription = null,
                            tint = Color(0xFFD6E6FF),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "DIŞA AKTARIM PAKETİ",
                            style = MaterialTheme.typography.labelSmall,
                            color = VibeCoral
                        )
                        Text(
                            text = "Kaggle & Colab Başlangıç ZIP",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium
                            ),
                            color = TextPrimary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Analiz edilen görseller, etiketler ve çalıştırılmaya hazır Python defteri tek arşivde toplanır. Doğrudan Kaggle veya Google Colab'a yükleyip model eğitmeye başlayabilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(
                        "aslen_starter_notebook.ipynb",
                        "labels.csv",
                        "dataset-metadata.json",
                        "images/"
                    ).forEach { fileName ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CodeCanvasBg,
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Text(
                                text = fileName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.sp,
                                    fontSize = 11.sp
                                ),
                                color = Color(0xFFD6E6FF),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                AslenPrimaryButton(
                    text = "Kaggle ZIP + Notebook İndir",
                    icon = Icons.Rounded.Download,
                    fullWidth = true,
                    onClick = onExportKaggleZip
                )
            }
        }
    }

    detailMlCard?.let { card ->
        MlBlueprintDetailSheet(
            card = card,
            onDismiss = { detailMlCard = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveMlProjectPanel(
    projectIndex: Int,
    totalProjects: Int,
    card: MlProblemCard,
    onOpenDetail: () -> Unit
) {
    val taskColor = remember(card.taskType) { taskTypeAccent(card.taskType) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .pressScaleHaptic(onClick = onOpenDetail),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = taskColor.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, taskColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "PROJE ${projectIndex + 1}/$totalProjects",
                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 9.5.sp),
                            color = Color(0xFFFAFAFA),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = card.taskType,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
                Text(
                    text = "Detay →",
                    style = MaterialTheme.typography.labelSmall,
                    color = VibeCoral
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = card.question,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )

            Spacer(Modifier.height(10.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CodeCanvasBg,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "TARGET",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = VibeCoral
                    )
                    Text(
                        text = card.target,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp
                        ),
                        color = CodeTextDefault,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (card.features.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    card.features.take(5).forEach { feat ->
                        Surface(
                            shape = CircleShape,
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Text(
                                text = feat,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.1.sp,
                                    fontSize = 10.5.sp
                                ),
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkbenchMetricCell(
                    label = "MODEL",
                    value = card.suggestedModel,
                    accentColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                WorkbenchMetricCell(
                    label = "METRİK",
                    value = card.evaluationMetric,
                    accentColor = Color(0xFF8BE0B0),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WorkbenchMetricCell(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CodeCanvasBg,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MlBlueprintDetailSheet(
    card: MlProblemCard,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val taskColor = remember(card.taskType) { taskTypeAccent(card.taskType) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000L)
            copied = false
        }
    }

    val blueprintText = remember(card) {
        buildString {
            appendLine("ML Görevi (${card.taskType}): ${card.question}")
            appendLine("Hedef (Target): ${card.target}")
            appendLine("Öznitelikler: ${card.features.joinToString(", ")}")
            appendLine("Önerilen Model: ${card.suggestedModel}")
            appendLine("Değerlendirme Metriği: ${card.evaluationMetric}")
        }.trim()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        contentColor = TextPrimary,
        scrimColor = AslenThemeTokens.semantic.scrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(TextSecondary.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = taskColor.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, taskColor.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = card.taskType,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFAFAFA),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
                AslenIconPillButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Kapat",
                    onClick = onDismiss
                )
            }

            Text(
                text = card.question,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium
                ),
                color = TextPrimary
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CodeCanvasBg,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "HEDEF DEĞİŞKEN (TARGET)",
                        style = MaterialTheme.typography.labelSmall,
                        color = VibeCoral
                    )
                    Text(
                        text = card.target,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = CodeTextDefault
                    )
                }
            }

            if (card.features.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ÖZNİTELİKLER (${card.features.size})",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = TextTertiary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        card.features.forEach { feat ->
                            Surface(
                                shape = CircleShape,
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = feat,
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.sp),
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WorkbenchMetricCell(
                    label = "MODEL",
                    value = card.suggestedModel,
                    accentColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                WorkbenchMetricCell(
                    label = "METRİK",
                    value = card.evaluationMetric,
                    accentColor = Color(0xFF8BE0B0),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AslenSecondaryButton(
                    text = "Kapat",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                AslenPrimaryButton(
                    text = if (copied) "Kopyalandı" else "Özeti Kopyala",
                    icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    onClick = {
                        clipboard.setText(AnnotatedString(blueprintText))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        copied = true
                    },
                    modifier = Modifier.weight(1.6f)
                )
            }
        }
    }
}

@Composable
private fun InteractiveRoadmapStepRow(
    index: Int,
    step: DataScienceStep,
    isActive: Boolean,
    isCompleted: Boolean,
    isLast: Boolean,
    activeStageQuery: KaggleQueryExample?,
    onSelectStep: () -> Unit,
    onCompleteAndAdvance: () -> Unit,
    onOpenKaggle: (String) -> Unit
) {
    val nodeAccent by animateColorAsState(
        targetValue = when {
            isCompleted -> VibeSage
            isActive -> VibeCoral
            else -> TextSecondary
        },
        animationSpec = tween(220),
        label = "roadmap_accent"
    )
    val stepNumber = (index + 1).toString().padStart(2, '0')

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left timeline spine with interactive circle node
        Column(
            modifier = Modifier.width(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCompleted -> VibeSage
                            isActive -> VibeCoral
                            else -> SurfaceElevated
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = when {
                            isCompleted -> VibeSage
                            isActive -> VibeCoral
                            else -> HairlineBorder
                        },
                        shape = CircleShape
                    )
                    .clickable(onClick = onSelectStep),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Tamamlandı",
                        tint = Color(0xFFFAFAFA),
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) Color(0xFFFAFAFA) else TextSecondary
                    )
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .weight(1f)
                        .padding(vertical = 4.dp)
                        .background(
                            if (isCompleted) VibeSage.copy(alpha = 0.7f)
                            else HairlineBorderStrong
                        )
                )
            }
        }

        // Step interactive body
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 2.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSelectStep)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = step.phase.ifBlank { "AŞAMA $stepNumber" }.uppercase(Locale.forLanguageTag("tr-TR")),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isCompleted) Color(0xFF8BE0B0) else nodeAccent
                    )
                    if (isCompleted) {
                        Text(
                            text = "Tamamlandı",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color(0xFF8BE0B0)
                        )
                    } else if (isActive) {
                        Text(
                            text = "Aktif",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = VibeCoral
                        )
                    }
                }

                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isCompleted) TextSecondary else TextPrimary
                )

                if (step.action.isNotBlank()) {
                    Text(
                        text = step.action,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCompleted) TextTertiary else TextSecondary
                    )
                }

                if (step.toolOrMethod.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CodeCanvasBg,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = if (isCompleted) Color(0xFF8BE0B0) else VibeCoral,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = step.toolOrMethod,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.sp,
                                    fontSize = 10.5.sp
                                ),
                                color = CodeTextDefault,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Expanded active-stage controls + active Python/Kaggle code
            AnimatedVisibility(
                visible = isActive,
                enter = fadeIn(tween(200)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    activeStageQuery?.let { q ->
                        KaggleCodeEditorCard(
                            query = q,
                            onOpenKaggle = { onOpenKaggle(q.kaggleSearchUrl) }
                        )
                    }

                    AslenPrimaryButton(
                        text = if (isLast) "Aşamayı Tamamla" else "Sonraki Aşamaya Geç →",
                        icon = if (isLast) Icons.Rounded.Check else Icons.Rounded.ArrowForward,
                        fullWidth = true,
                        onClick = onCompleteAndAdvance
                    )
                }
            }
        }
    }
}

@Composable
private fun KaggleCodeEditorCard(
    query: KaggleQueryExample,
    onOpenKaggle: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var copied by remember(query.codeSnippet) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000L)
            copied = false
        }
    }

    val highlightedCode = remember(query.codeSnippet) {
        highlightPythonCode(query.codeSnippet.trimEnd())
    }
    val lineNumbers = remember(query.codeSnippet) {
        val count = query.codeSnippet.trimEnd().lines().size.coerceAtLeast(1)
        (1..count).joinToString("\n")
    }

    val copyBg by animateColorAsState(
        targetValue = if (copied) VibeSage else SurfaceElevated,
        animationSpec = tween(200),
        label = "copy_bg"
    )
    val copyBorder by animateColorAsState(
        targetValue = if (copied) VibeSage else HairlineBorder,
        animationSpec = tween(200),
        label = "copy_border"
    )
    val copyTint by animateColorAsState(
        targetValue = Color(0xFFFAFAFA),
        animationSpec = tween(200),
        label = "copy_tint"
    )

    val outerShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(CodeCanvasBg)
            .border(1.dp, HairlineBorder, outerShape)
    ) {
        // Editor Header Bar (#1D1E24)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CodeHeaderBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(VibeCoral.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(VibeSunYellow.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(VibeSage)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = query.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (query.datasetSlug.isNotBlank()) {
                        Text(
                            text = query.datasetSlug,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.sp,
                                fontSize = 10.sp
                            ),
                            color = TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .pressScaleHaptic {
                            clipboard.setText(AnnotatedString(query.codeSnippet))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            copied = true
                        }
                        .semantics { contentDescription = "Kodu kopyala" },
                    shape = CircleShape,
                    color = copyBg,
                    border = BorderStroke(1.dp, copyBorder)
                ) {
                    AnimatedContent(
                        targetState = copied,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                        label = "copy_toggle"
                    ) { isCopied ->
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = copyTint,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isCopied) "Kopyalandı" else "Kopyala",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = copyTint,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (query.kaggleSearchUrl.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onOpenKaggle)
                            .semantics { contentDescription = "Kaggle'da ara" },
                        shape = CircleShape,
                        color = VibeCobalt,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = Color(0xFFFAFAFA),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Explanation line
        if (query.howItIsQueried.isNotBlank()) {
            HorizontalDivider(color = HairlineBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeExplainBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = VibeCoral,
                    modifier = Modifier
                        .size(14.dp)
                        .padding(top = 1.dp)
                )
                Text(
                    text = query.howItIsQueried,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = TextSecondary
                )
            }
        }

        HorizontalDivider(color = HairlineBorder)

        // Horizontally scrollable dark code canvas with gutter line numbers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CodeCanvasBg)
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = lineNumbers,
                style = MaterialTheme.typography.bodySmall.tabular().copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                ),
                color = Color(0xFF5A5A64),
                modifier = Modifier.padding(start = 12.dp, end = 10.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(end = 14.dp)
            ) {
                Text(
                    text = highlightedCode,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    ),
                    color = CodeTextDefault,
                    softWrap = false
                )
            }
        }
    }
}

private fun taskTypeAccent(taskType: String): Color {
    val lower = taskType.lowercase(Locale.forLanguageTag("tr-TR"))
    return when {
        lower.contains("regres") || lower.contains("tahmin") -> VibeSage
        lower.contains("küme") || lower.contains("cluster") || lower.contains("anomali") -> VibeCoral
        else -> VibeCobalt
    }
}

/**
 * Single-pass lightweight Python syntax highlighter producing an [AnnotatedString]
 * tailored for the VibeMove dark code canvas:
 * - Keywords in Ice Blue (`#38BDF8`)
 * - Strings in Emerald (`#10B981`)
 * - Comments in muted gray (`#71717A`)
 * - Numeric literals in Sun Yellow (`#EBB938`)
 */
private fun highlightPythonCode(code: String): AnnotatedString = buildAnnotatedString {
    append(code)
    val n = code.length
    var i = 0

    while (i < n) {
        val ch = code[i]

        // Line comment: # ...
        if (ch == '#') {
            val start = i
            while (i < n && code[i] != '\n') i++
            addStyle(SpanStyle(color = TextTertiary), start, i)
            continue
        }

        // Triple-quoted or single/double-quoted strings
        if (ch == '"' || ch == '\'') {
            val start = i
            val isTriple = i + 2 < n && code[i + 1] == ch && code[i + 2] == ch
            if (isTriple) {
                i += 3
                while (i + 2 < n && !(code[i] == ch && code[i + 1] == ch && code[i + 2] == ch)) {
                    i++
                }
                i = (i + 3).coerceAtMost(n)
            } else {
                i++
                while (i < n && code[i] != ch && code[i] != '\n') {
                    if (code[i] == '\\' && i + 1 < n) i += 2 else i++
                }
                if (i < n && code[i] == ch) i++
            }
            addStyle(SpanStyle(color = ScienceEmerald), start, i)
            continue
        }

        // Numeric literals (skip digits directly attached to an identifier)
        if (ch.isDigit() && (i == 0 || !(code[i - 1].isLetterOrDigit() || code[i - 1] == '_'))) {
            val start = i
            while (i < n && (code[i].isDigit() || code[i] == '.' || code[i] == '_')) {
                i++
            }
            addStyle(SpanStyle(color = VibeSunYellow), start, i)
            continue
        }

        // Identifiers / keywords
        if (ch.isLetter() || ch == '_') {
            val start = i
            while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) {
                i++
            }
            val word = code.substring(start, i)
            if (word in PythonKeywords) {
                addStyle(
                    SpanStyle(color = KaggleIceBlue, fontWeight = FontWeight.SemiBold),
                    start,
                    i
                )
            }
            continue
        }

        i++
    }
}
