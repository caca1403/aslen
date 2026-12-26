package com.aslen.app.ui.components

import android.content.Intent
import android.graphics.Bitmap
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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.aslen.app.model.DataScienceStep
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.QuestionKaggleLink
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TextTertiary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.tabular
import java.util.Locale
import kotlinx.coroutines.delay

private val CodeCanvasBg = Color(0xFF141414)
private val CodeHeaderBg = Color(0xFF1C1C1F)
private val CodeTextDefault = Color(0xFFE8E8EC)

private val DefaultAngleLabels = listOf(
    "01 · FİZİK & MEKANİZMA",
    "02 · DAVRANIŞ & ETKİ",
    "03 · VERİ & MODEL"
)

private val PythonKeywords = setOf(
    "import", "from", "as", "def", "return", "for", "in", "if", "else", "elif",
    "with", "class", "True", "False", "None", "and", "or", "not", "try", "except",
    "finally", "lambda", "pass", "while", "break", "continue", "is", "yield",
    "async", "await", "raise", "assert", "del", "global", "nonlocal", "print"
)

/**
 * Tubik-styled Kaggle Data Workbench (`aslen_tubik_kaggle_v4`):
 * - Upper centerpiece: TubikSage (#CBD5CD) Hero Dataset Card with dynamic photo thumbnail or
 *   domain-specific Canvas motif, bold uppercase title, Turkish explanation, monospace key columns,
 *   and side-by-side Jet Black "Kaggle Aç" + Pure White ".ipynb İndir" CTAs.
 * - Vertical stack of 3 color-blocked question-linked dataset cards (TubikCoral, TubikYellow,
 *   TubikPeriwinkle) that dynamically switch the Hero Card and the expandable workbench below.
 * - Expandable Distribution + 4-Stage Interactive Roadmap + Runnable Python Code Studio with
 *   1-tap TubikIceBlue "Kodu Kopyala" button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaggleWorkbenchSection(
    insight: KaggleInsight,
    onExportKaggleZip: () -> Unit,
    initialMlIndex: Int = 0,
    bitmap: Bitmap? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }

    var selectedAngleIndex by remember(insight.datasetId, initialMlIndex) {
        mutableIntStateOf(initialMlIndex.coerceIn(0, 2))
    }
    var detailsExpanded by remember(insight.datasetId) { mutableStateOf(true) }

    // Interactive progressive roadmap state (1/4 .. 4/4) scoped to active dataset angle
    var completedSteps by remember(insight.datasetId, selectedAngleIndex) {
        mutableStateOf(setOf<Int>())
    }
    var activeStepIndex by remember(insight.datasetId, selectedAngleIndex) {
        mutableIntStateOf(0)
    }

    val activeLink: QuestionKaggleLink? = insight.questionDatasets.getOrNull(selectedAngleIndex)
    val activeMlCard = insight.mlCards.getOrNull(selectedAngleIndex) ?: insight.mlCards.firstOrNull()
    val activeQueryFallback = insight.kaggleQueries.getOrNull(selectedAngleIndex)
        ?: insight.kaggleQueries.firstOrNull()

    val heroTitle = (activeLink?.datasetTitle?.ifBlank { insight.domain } ?: insight.domain)
        .uppercase(trLocale)
    val heroSlug = activeLink?.datasetSlug?.ifBlank { insight.slug } ?: insight.slug
    val heroUrl = activeLink?.datasetUrl?.ifBlank { insight.url } ?: insight.url
    val heroOverview = activeLink?.datasetOverview?.ifBlank {
        insight.datasetOverview.ifBlank { insight.interpretation }
    } ?: insight.datasetOverview.ifBlank { insight.interpretation }
    val heroColumns = activeLink?.keyColumns?.takeIf { it.isNotEmpty() } ?: insight.keyColumns

    val activePythonCode = activeLink?.pythonSnippet?.ifBlank {
        activeQueryFallback?.codeSnippet.orEmpty()
    } ?: activeQueryFallback?.codeSnippet.orEmpty()

    val openExternalUrl: (String) -> Unit = { rawUrl ->
        val trimmed = rawUrl.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)))
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // -------------------------------------------------------------------
        // 1. Upper Centerpiece — TubikSage (#CBD5CD) Hero Dataset Card
        // -------------------------------------------------------------------
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = TubikSage,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "KAGGLE VERİ SETİ · 0${selectedAngleIndex + 1}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = TubikInk.copy(alpha = 0.65f)
                        )
                        AnimatedContent(
                            targetState = heroTitle,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "hero_dataset_title"
                        ) { titleText ->
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 25.sp,
                                    letterSpacing = 0.3.sp
                                ),
                                color = TubikInk,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (heroSlug.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TubikInk.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = heroSlug,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    color = TubikInk.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Dynamic Top-Right Visual: Current user photo or domain Canvas motif
                    DynamicHeroVisualBadge(
                        bitmap = bitmap,
                        datasetId = insight.datasetId
                    )
                }

                // Clear 2-3 line dark charcoal Turkish explanation
                if (heroOverview.isNotBlank()) {
                    AnimatedContent(
                        targetState = heroOverview,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "hero_dataset_overview"
                    ) { overviewText ->
                        Text(
                            text = overviewText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = TubikInk.copy(alpha = 0.84f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Crisp dark-outlined monospace keyColumns chips
                if (heroColumns.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        heroColumns.take(6).forEach { column ->
                            Surface(
                                shape = CircleShape,
                                color = TubikInk.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, TubikInk.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = column,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    color = TubikInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Side-by-side pill CTAs: Jet Black "Kaggle Aç" & Pure White ".ipynb İndir"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .pressScaleHaptic(enabled = heroUrl.isNotBlank()) {
                                openExternalUrl(heroUrl)
                            }
                            .semantics { contentDescription = "Kaggle veri setini aç" },
                        shape = CircleShape,
                        color = TubikInk
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Kaggle Aç",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onExportKaggleZip)
                            .semantics { contentDescription = "Notebook ve ZIP indir" },
                        shape = CircleShape,
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = TubikInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = ".ipynb İndir",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TubikInk,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------------
        // 2. 3 Color-Blocked Question-Linked Dataset Cards (v4 vertical stack)
        // -------------------------------------------------------------------
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (idx in 0..2) {
                val link = insight.questionDatasets.getOrNull(idx)
                val mlCard = insight.mlCards.getOrNull(idx)
                val bgColor = when (idx) {
                    0 -> TubikCoral
                    1 -> TubikYellow
                    else -> TubikPeriwinkle
                }
                val isDarkInk = idx != 2
                val primaryTextColor = if (isDarkInk) TubikInk else Color.White
                val angleLabel = link?.angleLabel?.ifBlank { DefaultAngleLabels[idx] }
                    ?: DefaultAngleLabels[idx]
                val cardTitle = link?.datasetTitle?.ifBlank {
                    mlCard?.question ?: insight.domain
                } ?: (mlCard?.question ?: insight.domain)
                val suggestedModel = link?.suggestedModel?.ifBlank {
                    mlCard?.suggestedModel ?: "LightGBM"
                } ?: (mlCard?.suggestedModel ?: "LightGBM")
                val metric = link?.evaluationMetric?.ifBlank {
                    mlCard?.evaluationMetric.orEmpty()
                } ?: mlCard?.evaluationMetric.orEmpty()

                val isSelected = idx == selectedAngleIndex

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .pressScaleHaptic {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedAngleIndex = idx
                        },
                    shape = RoundedCornerShape(22.dp),
                    color = bgColor,
                    border = if (isSelected) {
                        BorderStroke(2.5.dp, Color.White)
                    } else {
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = angleLabel.uppercase(trLocale),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = primaryTextColor.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isDarkInk) TubikInk else Color.White
                                    ) {
                                        Text(
                                            text = "AKTİF",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = if (isDarkInk) Color.White else TubikInk,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = cardTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 19.sp
                                ),
                                color = primaryTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDarkInk) TubikInk else TubikIceBlue
                                ) {
                                    Text(
                                        text = suggestedModel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (isDarkInk) TubikIceBlue else TubikInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                if (metric.isNotBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = primaryTextColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = metric,
                                            style = MaterialTheme.typography.labelSmall.tabular().copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = primaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Circular -> arrow indicator button
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isDarkInk) TubikInk else Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Veri setini seç",
                                tint = if (isDarkInk) Color.White else TubikInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------------
        // 3. Expandable Panel: Dağılım + 4 Aşamalı Yol Haritası + Python Kodu
        // -------------------------------------------------------------------
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { detailsExpanded = !detailsExpanded }
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(TubikIceBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = TubikIceBlue,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "DAĞILIM · YOL HARİTASI · PYTHON",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TubikIceBlue
                            )
                            Text(
                                text = activeMlCard?.taskType?.ifBlank { "Etkileşimli Veri Stüdyosu" }
                                    ?: "Etkileşimli Veri Stüdyosu",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Icon(
                        imageVector = if (detailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (detailsExpanded) "Daralt" else "Genişlet",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                AnimatedVisibility(
                    visible = detailsExpanded,
                    enter = fadeIn(tween(200)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        HorizontalDivider(color = HairlineBorder)

                        // A. Dağılım (Distribution Histogram + Metrics)
                        TubikDistributionSection(insight = insight)

                        // B. 4 Aşamalı Yol Haritası
                        if (insight.projectRoadmap.isNotEmpty()) {
                            HorizontalDivider(color = HairlineBorder)
                            TubikRoadmapSection(
                                steps = insight.projectRoadmap,
                                completedSteps = completedSteps,
                                activeStepIndex = activeStepIndex,
                                onSelectStep = { idx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeStepIndex = idx
                                },
                                onCompleteStep = { idx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val updated = completedSteps + idx
                                    completedSteps = updated
                                    val nextPending = (0 until insight.projectRoadmap.size)
                                        .firstOrNull { it > idx && it !in updated }
                                        ?: (0 until insight.projectRoadmap.size).firstOrNull { it !in updated }
                                    if (nextPending != null) {
                                        activeStepIndex = nextPending
                                    }
                                },
                                onReset = {
                                    completedSteps = emptySet()
                                    activeStepIndex = 0
                                }
                            )
                        }

                        // C. Çalıştırılabilir Python Kodu with 1-tap TubikIceBlue "Kodu Kopyala"
                        if (activePythonCode.isNotBlank()) {
                            HorizontalDivider(color = HairlineBorder)
                            TubikPythonCodePanel(
                                title = activeLink?.datasetTitle?.ifBlank { activeQueryFallback?.title ?: "Başlangıç Python Kodu" }
                                    ?: (activeQueryFallback?.title ?: "Başlangıç Python Kodu"),
                                slug = heroSlug,
                                code = activePythonCode
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DynamicHeroVisualBadge(
    bitmap: Bitmap?,
    datasetId: String
) {
    val frameShape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(frameShape)
            .background(if (bitmap != null) TubikInk else TubikInk.copy(alpha = 0.08f))
            .border(
                width = 1.5.dp,
                color = TubikInk.copy(alpha = if (bitmap != null) 0.90f else 0.35f),
                shape = frameShape
            )
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Analiz edilen fotoğraf",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Tiny data-bar badge at bottom-right
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(TubikInk.copy(alpha = 0.88f))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(TubikCoral)
                )
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(TubikYellow)
                )
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(TubikIceBlue)
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                drawDomainMotif(datasetId = datasetId, ink = TubikInk)
            }
        }
    }
}

private fun DrawScope.drawDomainMotif(datasetId: String, ink: Color) {
    val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thinStroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    when (datasetId.trim().lowercase(Locale.US)) {
        "animals" -> {
            // Paw pad + 4 toe pads
            drawOval(
                color = ink,
                topLeft = Offset(w * 0.28f, h * 0.46f),
                size = Size(w * 0.44f, h * 0.34f),
                style = stroke
            )
            val toes = listOf(
                Offset(w * 0.22f, h * 0.36f),
                Offset(w * 0.40f, h * 0.22f),
                Offset(w * 0.60f, h * 0.22f),
                Offset(w * 0.78f, h * 0.36f)
            )
            toes.forEach { drawCircle(color = ink, radius = w * 0.08f, center = it) }
        }
        "food" -> {
            // Bowl + steam waves
            drawArc(
                color = ink,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.14f, h * 0.34f),
                size = Size(w * 0.72f, h * 0.50f),
                style = stroke
            )
            drawLine(ink, Offset(w * 0.14f, h * 0.59f), Offset(w * 0.86f, h * 0.59f), stroke.width, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.34f, h * 0.44f), Offset(w * 0.34f, h * 0.22f), thinStroke.width, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.16f), thinStroke.width, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.66f, h * 0.44f), Offset(w * 0.66f, h * 0.22f), thinStroke.width, StrokeCap.Round)
        }
        "plant" -> {
            // Leaf silhouette + central vein
            val leaf = Path().apply {
                moveTo(w * 0.20f, h * 0.82f)
                quadraticTo(w * 0.18f, h * 0.22f, w * 0.82f, h * 0.18f)
                quadraticTo(w * 0.78f, h * 0.78f, w * 0.20f, h * 0.82f)
            }
            drawPath(leaf, color = ink, style = stroke)
            drawLine(ink, Offset(w * 0.20f, h * 0.82f), Offset(w * 0.74f, h * 0.28f), thinStroke.width, StrokeCap.Round)
        }
        "coffee_sleep" -> {
            // Cup + handle + saucer
            drawRoundRect(
                color = ink,
                topLeft = Offset(w * 0.18f, h * 0.32f),
                size = Size(w * 0.50f, h * 0.42f),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = stroke
            )
            drawArc(
                color = ink,
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.58f, h * 0.40f),
                size = Size(w * 0.24f, h * 0.24f),
                style = stroke
            )
            drawLine(ink, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.76f, h * 0.84f), stroke.width, StrokeCap.Round)
        }
        "cosmetics" -> {
            // Serum bottle + droplet
            drawRoundRect(
                color = ink,
                topLeft = Offset(w * 0.26f, h * 0.40f),
                size = Size(w * 0.48f, h * 0.46f),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                style = stroke
            )
            drawRect(
                color = ink,
                topLeft = Offset(w * 0.38f, h * 0.24f),
                size = Size(w * 0.24f, h * 0.16f),
                style = thinStroke
            )
            drawCircle(color = ink, radius = w * 0.07f, center = Offset(cx, h * 0.14f))
        }
        "weather" -> {
            // Sun + rays + cloud line
            drawCircle(color = ink, radius = w * 0.18f, center = Offset(w * 0.36f, h * 0.36f), style = stroke)
            drawRoundRect(
                color = ink,
                topLeft = Offset(w * 0.26f, h * 0.52f),
                size = Size(w * 0.58f, h * 0.26f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = stroke
            )
        }
        "tech" -> {
            // Microchip with pins
            drawRoundRect(
                color = ink,
                topLeft = Offset(w * 0.26f, h * 0.26f),
                size = Size(w * 0.48f, h * 0.48f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = stroke
            )
            drawCircle(color = ink, radius = w * 0.08f, center = Offset(cx, cy))
            listOf(0.38f, 0.62f).forEach { frac ->
                drawLine(ink, Offset(w * frac, h * 0.10f), Offset(w * frac, h * 0.26f), thinStroke.width, StrokeCap.Round)
                drawLine(ink, Offset(w * frac, h * 0.74f), Offset(w * frac, h * 0.90f), thinStroke.width, StrokeCap.Round)
                drawLine(ink, Offset(w * 0.10f, h * frac), Offset(w * 0.26f, h * frac), thinStroke.width, StrokeCap.Round)
                drawLine(ink, Offset(w * 0.74f, h * frac), Offset(w * 0.90f, h * frac), thinStroke.width, StrokeCap.Round)
            }
        }
        "vehicles" -> {
            // Speedometer dial + needle
            drawArc(
                color = ink,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(w * 0.14f, h * 0.16f),
                size = Size(w * 0.72f, h * 0.72f),
                style = stroke
            )
            drawLine(ink, Offset(cx, h * 0.54f), Offset(w * 0.72f, h * 0.34f), stroke.width, StrokeCap.Round)
            drawCircle(color = ink, radius = w * 0.07f, center = Offset(cx, h * 0.54f))
        }
        "health" -> {
            // ECG pulse wave
            val ecg = Path().apply {
                moveTo(w * 0.08f, cy)
                lineTo(w * 0.28f, cy)
                lineTo(w * 0.38f, h * 0.22f)
                lineTo(w * 0.50f, h * 0.78f)
                lineTo(w * 0.62f, h * 0.36f)
                lineTo(w * 0.72f, cy)
                lineTo(w * 0.92f, cy)
            }
            drawPath(ecg, color = ink, style = stroke)
        }
        "home_architecture" -> {
            // Pitched house roof + walls
            val house = Path().apply {
                moveTo(w * 0.14f, h * 0.48f)
                lineTo(cx, h * 0.16f)
                lineTo(w * 0.86f, h * 0.48f)
            }
            drawPath(house, color = ink, style = stroke)
            drawRect(
                color = ink,
                topLeft = Offset(w * 0.24f, h * 0.48f),
                size = Size(w * 0.52f, h * 0.36f),
                style = stroke
            )
            drawRect(
                color = ink,
                topLeft = Offset(w * 0.43f, h * 0.62f),
                size = Size(w * 0.14f, h * 0.22f),
                style = thinStroke
            )
        }
        "books_text" -> {
            // Open book
            drawRoundRect(
                color = ink,
                topLeft = Offset(w * 0.14f, h * 0.22f),
                size = Size(w * 0.36f, h * 0.56f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = stroke
            )
            drawRoundRect(
                color = ink,
                topLeft = Offset(w * 0.50f, h * 0.22f),
                size = Size(w * 0.36f, h * 0.56f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = stroke
            )
            drawLine(ink, Offset(w * 0.22f, h * 0.40f), Offset(w * 0.42f, h * 0.40f), thinStroke.width, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.58f, h * 0.40f), Offset(w * 0.78f, h * 0.40f), thinStroke.width, StrokeCap.Round)
        }
        "sports_fitness" -> {
            // Concentric target rings
            drawCircle(color = ink, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
            drawCircle(color = ink, radius = w * 0.22f, center = Offset(cx, cy), style = thinStroke)
            drawCircle(color = ink, radius = w * 0.08f, center = Offset(cx, cy))
        }
        "fashion" -> {
            // Diamond / textile silhouette
            val diamond = Path().apply {
                moveTo(cx, h * 0.14f)
                lineTo(w * 0.84f, cy)
                lineTo(cx, h * 0.86f)
                lineTo(w * 0.16f, cy)
                close()
            }
            drawPath(diamond, color = ink, style = stroke)
            drawCircle(color = ink, radius = w * 0.07f, center = Offset(cx, cy))
        }
        "astronomy" -> {
            // Ringed planet + stars
            drawCircle(color = ink, radius = w * 0.20f, center = Offset(cx, cy), style = stroke)
            drawOval(
                color = ink,
                topLeft = Offset(w * 0.10f, h * 0.40f),
                size = Size(w * 0.80f, h * 0.20f),
                style = thinStroke
            )
            drawCircle(color = ink, radius = w * 0.045f, center = Offset(w * 0.22f, h * 0.20f))
            drawCircle(color = ink, radius = w * 0.045f, center = Offset(w * 0.80f, h * 0.78f))
        }
        else -> {
            // Generic scatter nodes + regression line
            drawLine(ink, Offset(w * 0.14f, h * 0.82f), Offset(w * 0.86f, h * 0.22f), thinStroke.width, StrokeCap.Round)
            val nodes = listOf(
                Offset(w * 0.22f, h * 0.72f),
                Offset(w * 0.38f, h * 0.56f),
                Offset(w * 0.56f, h * 0.48f),
                Offset(w * 0.74f, h * 0.28f),
                Offset(w * 0.66f, h * 0.66f)
            )
            nodes.forEachIndexed { i, pt ->
                drawCircle(color = ink, radius = if (i == 3) w * 0.08f else w * 0.055f, center = pt)
            }
        }
    }
}

@Composable
private fun TubikDistributionSection(insight: KaggleInsight) {
    val formattedObserved = remember(insight.observedValue) {
        if (insight.observedValue % 1.0 == 0.0) {
            insight.observedValue.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", insight.observedValue)
        }
    }
    val formattedRecords = remember(insight.recordCount) {
        formatCompactCount(insight.recordCount)
    }
    val bins = insight.histogramBins
    val maxBin = remember(bins) { (bins.maxOrNull() ?: 1).coerceAtLeast(1) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 3 compact metric pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DistributionStatPill(
                label = insight.unit.ifBlank { "GÖZLENEN" }.uppercase(Locale.forLanguageTag("tr-TR")),
                value = formattedObserved,
                accent = TubikCoral,
                modifier = Modifier.weight(1f)
            )
            DistributionStatPill(
                label = "PERSENTİL",
                value = "%${insight.percentile}",
                accent = TubikYellow,
                modifier = Modifier.weight(1f)
            )
            DistributionStatPill(
                label = "KAYIT",
                value = formattedRecords,
                accent = TubikIceBlue,
                modifier = Modifier.weight(1f)
            )
        }

        if (bins.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianBg)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = insight.metricName.ifBlank { "VERİ DAĞILIMI" }.uppercase(Locale.forLanguageTag("tr-TR")),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Ölçüm Konumu",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TubikCoral
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    bins.forEachIndexed { idx, value ->
                        val fraction = (value.toFloat() / maxBin.toFloat()).coerceIn(0.10f, 1f)
                        val isHighlighted = idx == insight.highlightBinIndex
                        val barColor = if (isHighlighted) TubikCoral else TubikIceBlue.copy(alpha = 0.42f)

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fraction)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }

                if (insight.binLabels.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = insight.binLabels.first(),
                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp),
                            color = TextTertiary
                        )
                        if (insight.binLabels.size >= 3) {
                            Text(
                                text = insight.binLabels[insight.binLabels.size / 2],
                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp),
                                color = TextTertiary
                            )
                        }
                        Text(
                            text = insight.binLabels.last(),
                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp),
                            color = TextTertiary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DistributionStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianBg)
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.tabular(),
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TubikRoadmapSection(
    steps: List<DataScienceStep>,
    completedSteps: Set<Int>,
    activeStepIndex: Int,
    onSelectStep: (Int) -> Unit,
    onCompleteStep: (Int) -> Unit,
    onReset: () -> Unit
) {
    val total = steps.size
    val completedCount = completedSteps.count { it in 0 until total }
    val allDone = completedCount >= total
    val animatedProgress by animateFloatAsState(
        targetValue = if (total > 0) completedCount.toFloat() / total.toFloat() else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tubik_roadmap_progress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "4 AŞAMALI YOL HARİTASI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TubikYellow
                )
                Text(
                    text = if (allDone) "Tüm aşamalar tamamlandı" else "Adım adım veri bilimi planı",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (completedCount > 0) {
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onReset),
                        shape = CircleShape,
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Sıfırla",
                            tint = TextSecondary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(14.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (allDone) TubikSage else TubikYellow
                ) {
                    Text(
                        text = "$completedCount/$total",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.ExtraBold,
                        color = TubikInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(ObsidianBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(TubikCoral, TubikYellow, TubikSage))
                    )
            )
        }

        steps.forEachIndexed { idx, step ->
            val isCompleted = idx in completedSteps
            val isActive = idx == activeStepIndex && !allDone
            val stepNumber = (idx + 1).toString().padStart(2, '0')

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectStep(idx) }
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.width(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCompleted -> TubikSage
                                    isActive -> TubikCoral
                                    else -> SurfaceElevated
                                }
                            )
                            .clickable { onCompleteStep(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Tamamlandı",
                                tint = TubikInk,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Text(
                                text = stepNumber,
                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) TubikInk else TextSecondary
                            )
                        }
                    }
                    if (idx < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .weight(1f)
                                .padding(vertical = 3.dp)
                                .background(
                                    if (isCompleted) TubikSage.copy(alpha = 0.65f) else HairlineBorderStrong
                                )
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (idx < steps.lastIndex) 10.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        fontWeight = FontWeight.SemiBold,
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
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Terminal,
                                    contentDescription = null,
                                    tint = TubikIceBlue,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = step.toolOrMethod,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp
                                    ),
                                    color = CodeTextDefault,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (isActive) {
                        Surface(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(CircleShape)
                                .pressScaleHaptic { onCompleteStep(idx) },
                            shape = CircleShape,
                            color = Color.White
                        ) {
                            Text(
                                text = if (idx == steps.lastIndex) "Aşamayı Tamamla" else "Tamamla & İlerle →",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TubikInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (allDone) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = TubikSage
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = TubikInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Yol haritası hazır! Yukarıdaki .ipynb İndir ile defteri dışa aktarabilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TubikInk
                    )
                }
            }
        }
    }
}

@Composable
private fun TubikPythonCodePanel(
    title: String,
    slug: String,
    code: String
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var copied by remember(code) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000L)
            copied = false
        }
    }

    val trimmedCode = remember(code) { code.trimEnd() }
    val highlighted = remember(trimmedCode) { highlightPythonCode(trimmedCode) }
    val lineNumbers = remember(trimmedCode) {
        val count = trimmedCode.lines().size.coerceAtLeast(1)
        (1..count).joinToString("\n")
    }

    val copyBg by animateColorAsState(
        targetValue = if (copied) TubikSage else TubikIceBlue,
        animationSpec = tween(180),
        label = "code_copy_bg"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = TubikIceBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ÇALIŞTIRILABİLİR PYTHON KODU",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TubikIceBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 1-tap TubikIceBlue "Kodu Kopyala" button
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .pressScaleHaptic {
                        clipboard.setText(AnnotatedString(trimmedCode))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        copied = true
                    }
                    .semantics { contentDescription = "Python kodunu kopyala" },
                shape = CircleShape,
                color = copyBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = TubikInk,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (copied) "Kopyalandı" else "Kodu Kopyala",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TubikInk,
                        maxLines = 1
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CodeCanvasBg)
                .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
        ) {
            // Editor bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeHeaderBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TubikCoral))
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TubikYellow))
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TubikSage))
                }
                Text(
                    text = slug.ifBlank { title },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp
                    ),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = HairlineBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = lineNumbers,
                    style = MaterialTheme.typography.bodySmall.tabular().copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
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
                        text = highlighted,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = CodeTextDefault,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun formatCompactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}

private fun highlightPythonCode(code: String): AnnotatedString = buildAnnotatedString {
    append(code)
    val n = code.length
    var i = 0

    while (i < n) {
        val ch = code[i]

        if (ch == '#') {
            val start = i
            while (i < n && code[i] != '\n') i++
            addStyle(SpanStyle(color = TextTertiary), start, i)
            continue
        }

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
            addStyle(SpanStyle(color = TubikSage), start, i)
            continue
        }

        if (ch.isDigit() && (i == 0 || !(code[i - 1].isLetterOrDigit() || code[i - 1] == '_'))) {
            val start = i
            while (i < n && (code[i].isDigit() || code[i] == '.' || code[i] == '_')) {
                i++
            }
            addStyle(SpanStyle(color = TubikYellow), start, i)
            continue
        }

        if (ch.isLetter() || ch == '_') {
            val start = i
            while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) {
                i++
            }
            val word = code.substring(start, i)
            if (word in PythonKeywords) {
                addStyle(
                    SpanStyle(color = TubikIceBlue, fontWeight = FontWeight.SemiBold),
                    start,
                    i
                )
            }
            continue
        }

        i++
    }
}
