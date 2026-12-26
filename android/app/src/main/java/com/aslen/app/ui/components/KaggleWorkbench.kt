package com.aslen.app.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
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
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.QuestionKaggleLink
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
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
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val CodeCanvasBg = Color(0xFF111318)
private val CodeHeaderBg = Color(0xFF1A1D24)
private val CodeTextDefault = Color(0xFFE8ECF2)
private val ConsoleCanvasBg = Color(0xFF0B0E14)
private val ConsoleHeaderBg = Color(0xFF121721)
private val ConsoleTextColor = Color(0xFFD5E8DD)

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
 * Tubik-styled Kaggle Data Workbench (`aslen_tubik_kaggle_v5`):
 * - Upper centerpiece: TubikSage (#CBD5CD) Hero Dataset Card wrapped in directional AnimatedContent,
 *   with dynamic photo thumbnail or domain Canvas motif, bold uppercase title, Turkish explanation,
 *   monospace key columns, and side-by-side Jet Black "Kaggle Aç" + Pure White ".ipynb İndir" CTAs.
 * - Vertical stack of 3 color-blocked question-linked dataset cards (TubikCoral, TubikYellow,
 *   TubikPeriwinkle) that dynamically switch the Hero Card and the 3 workbench sections below.
 * - Signature Coral Red KAGGLE DAĞILIMI chart.
 * - Right below the chart, 3 crystal-clear sections wrapped in directional AnimatedContent:
 *   1. TOPLULUK NE YAPMIŞ? · PROJE REHBERİ
 *   2. ALINAN ÇIKTILAR & BENCHMARK
 *   3. UYGULANAN KİLİT KOD + Kaggle Notebook'larını Gör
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

    val openExternalUrl: (String) -> Unit = { rawUrl ->
        val trimmed = rawUrl.trim()
        val safeUrl = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            val query = runCatching {
                URLEncoder.encode(insight.domain.ifBlank { "data science" }, "UTF-8")
            }.getOrDefault("data+science")
            "https://www.kaggle.com/datasets?search=$query"
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // -------------------------------------------------------------------
        // 1. Upper Centerpiece — TubikSage (#CBD5CD) Hero Dataset Card (Directional Motion)
        // -------------------------------------------------------------------
        AnimatedContent(
            targetState = selectedAngleIndex,
            transitionSpec = {
                val direction = if (targetState >= initialState) 1 else -1
                val offsetSpring = spring<IntOffset>(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                val floatSpring = spring<Float>(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                (slideInHorizontally(animationSpec = offsetSpring) { fullWidth ->
                    direction * (fullWidth / 5)
                } + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = floatSpring
                ) + fadeIn(animationSpec = floatSpring)) togetherWith
                    (slideOutHorizontally(animationSpec = offsetSpring) { fullWidth ->
                        -direction * (fullWidth / 6)
                    } + fadeOut(animationSpec = tween(130)))
            },
            label = "kaggle_hero_directional"
        ) { angleIdx ->
            val link: QuestionKaggleLink? = insight.questionDatasets.getOrNull(angleIdx)
            val heroTitle = (link?.datasetTitle?.ifBlank { insight.domain } ?: insight.domain)
                .uppercase(trLocale)
            val heroSlug = link?.datasetSlug?.ifBlank { insight.slug } ?: insight.slug
            val heroUrl = link?.datasetUrl?.ifBlank { insight.url } ?: insight.url
            val heroOverview = link?.datasetOverview?.ifBlank {
                insight.datasetOverview.ifBlank { insight.interpretation }
            } ?: insight.datasetOverview.ifBlank { insight.interpretation }
            val heroColumns = link?.keyColumns?.takeIf { it.isNotEmpty() } ?: insight.keyColumns

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(0),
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
                                text = "KAGGLE VERİ SETİ · 0${angleIdx + 1}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = TubikInk.copy(alpha = 0.65f)
                            )
                            Text(
                                text = heroTitle,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 25.sp,
                                    letterSpacing = 0.3.sp
                                ),
                                color = TubikInk,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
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
                        Text(
                            text = heroOverview,
                            style = MaterialTheme.typography.bodySmall.copy(
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = TubikInk.copy(alpha = 0.84f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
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
                                .pressScaleHaptic {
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
        }

        // -------------------------------------------------------------------
        // 2. 3 Color-Blocked Question-Linked Dataset Cards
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
                        .tubikScrollReveal(idx + 1)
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
        // 3. Signature Coral Red (#F66353) KAGGLE DAĞILIMI Hatched + Dotted Card
        // -------------------------------------------------------------------
        TubikDistributionSection(
            insight = insight,
            modifier = Modifier.tubikScrollReveal(4)
        )

        // -------------------------------------------------------------------
        // 4. Active Question's 3 Crystal-Clear Workbench Sections (Directional Motion)
        //    1. TOPLULUK NE YAPMIŞ? · PROJE REHBERİ
        //    2. ALINAN ÇIKTILAR & BENCHMARK
        //    3. UYGULANAN KİLİT KOD + Kaggle Notebook'larını Gör
        // -------------------------------------------------------------------
        AnimatedContent(
            targetState = selectedAngleIndex,
            transitionSpec = {
                val direction = if (targetState >= initialState) 1 else -1
                val offsetSpring = spring<IntOffset>(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                val floatSpring = spring<Float>(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                (slideInHorizontally(animationSpec = offsetSpring) { fullWidth ->
                    direction * (fullWidth / 5)
                } + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = floatSpring
                ) + fadeIn(animationSpec = floatSpring)) togetherWith
                    (slideOutHorizontally(animationSpec = offsetSpring) { fullWidth ->
                        -direction * (fullWidth / 6)
                    } + fadeOut(animationSpec = tween(130)))
            },
            label = "kaggle_details_directional"
        ) { angleIdx ->
            val link: QuestionKaggleLink? = insight.questionDatasets.getOrNull(angleIdx)
            val queryFallback = insight.kaggleQueries.getOrNull(angleIdx)
                ?: insight.kaggleQueries.firstOrNull()

            val narrative = link?.projectNarrative?.takeIf { it.isNotBlank() }
                ?: listOf(insight.datasetOverview, insight.interpretation)
                    .filter { it.isNotBlank() }
                    .joinToString("\n\n")

            val guideSteps = link?.stepByStepGuide?.takeIf { it.isNotEmpty() }
                ?: insight.projectRoadmap.mapNotNull { step ->
                    val prefix = step.phase.ifBlank { step.title }
                    when {
                        prefix.isNotBlank() && step.action.isNotBlank() -> "$prefix: ${step.action}"
                        step.action.isNotBlank() -> step.action
                        step.title.isNotBlank() -> step.title
                        else -> null
                    }
                }

            val pythonCode = link?.pythonSnippet?.ifBlank {
                queryFallback?.codeSnippet.orEmpty()
            } ?: queryFallback?.codeSnippet.orEmpty()

            val expectedOutput = link?.expectedOutput?.takeIf { it.isNotBlank() }
                ?: buildFallbackConsoleOutput(insight = insight, link = link)

            val activeSlug = link?.datasetSlug?.ifBlank { insight.slug } ?: insight.slug
            val activeTitle = link?.datasetTitle?.ifBlank {
                queryFallback?.title ?: insight.domain
            } ?: (queryFallback?.title ?: insight.domain)

            val notebooksSearchUrl = remember(activeSlug, activeTitle, insight.domain) {
                val rawQuery = activeSlug.substringAfterLast('/').replace('-', ' ').ifBlank {
                    activeTitle.ifBlank { insight.domain }
                }
                val encoded = runCatching {
                    URLEncoder.encode(rawQuery.ifBlank { "data science" }, "UTF-8")
                }.getOrDefault("data+science")
                "https://www.kaggle.com/code?search=$encoded"
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Section 1 — TOPLULUK NE YAPMIŞ? · PROJE REHBERİ
                ProjectNarrativeGuideCard(
                    angleIndex = angleIdx,
                    narrative = narrative,
                    steps = guideSteps,
                    modifier = Modifier.tubikScrollReveal(5)
                )

                // Section 2 — ALINAN ÇIKTILAR & BENCHMARK (Prominent console/score card)
                SampleConsoleOutputCard(
                    output = expectedOutput,
                    modifier = Modifier.tubikScrollReveal(6)
                )

                // Section 3 — UYGULANAN KİLİT KOD + Kaggle Notebook'larını Gör
                if (pythonCode.isNotBlank()) {
                    TubikPythonCodePanel(
                        title = activeTitle,
                        slug = activeSlug,
                        code = pythonCode,
                        onOpenKaggleNotebooks = { openExternalUrl(notebooksSearchUrl) },
                        modifier = Modifier.tubikScrollReveal(7)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectNarrativeGuideCard(
    angleIndex: Int,
    narrative: String,
    steps: List<String>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = TubikYellow
                ) {
                    Text(
                        text = "SORU 0${angleIndex + 1} · TOPLULUK",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                        color = TubikInk,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
                if (steps.isNotEmpty()) {
                    Text(
                        text = "${steps.size} somut adım",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                }
            }

            Text(
                text = "TOPLULUK NE YAPMIŞ? · PROJE REHBERİ",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                ),
                color = Color.White
            )

            if (narrative.isNotBlank()) {
                Text(
                    text = narrative,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = TextPrimary.copy(alpha = 0.90f)
                )
            }

            if (steps.isNotEmpty()) {
                HorizontalDivider(color = HairlineBorder)

                Text(
                    text = "SIRASIYLA UYGULANACAK ADIMLAR",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = TubikYellow
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    steps.forEachIndexed { idx, stepText ->
                        val stepNum = (idx + 1).toString().padStart(2, '0')
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianBg)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(TubikYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stepNum,
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = TubikInk
                                )
                            }
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SampleConsoleOutputCard(
    output: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ConsoleCanvasBg,
        border = BorderStroke(1.dp, ScienceEmerald.copy(alpha = 0.36f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ConsoleHeaderBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = ScienceEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "ALINAN ÇIKTILAR & BENCHMARK",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = ScienceEmerald
                ) {
                    Text(
                        text = "▶ BENCHMARK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp
                        ),
                        color = TubikInk,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = ScienceEmerald.copy(alpha = 0.18f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Text(
                    text = output.trimEnd(),
                    style = MaterialTheme.typography.bodySmall.tabular().copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = ConsoleTextColor,
                    softWrap = false
                )
            }
        }
    }
}

private fun buildFallbackConsoleOutput(
    insight: KaggleInsight,
    link: QuestionKaggleLink?
): String {
    val modelName = link?.suggestedModel?.ifBlank { "LightGBM" } ?: "LightGBM"
    val metricName = link?.evaluationMetric?.ifBlank { "5-Fold CV" } ?: "5-Fold CV"
    val cols = (link?.keyColumns?.takeIf { it.isNotEmpty() } ?: insight.keyColumns)
        .take(4)
        .joinToString(", ")
        .ifBlank { "feature_1, feature_2, target" }
    val observed = if (insight.observedValue % 1.0 == 0.0) {
        insight.observedValue.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", insight.observedValue)
    }
    return """
        $ python train_pipeline.py
        [INFO] Dataset shape : (${insight.recordCount}, ${(link?.keyColumns?.size ?: insight.keyColumns.size).coerceAtLeast(6)})
        [INFO] Key columns   : $cols
        [INFO] Observed val  : $observed ${insight.unit} (Percentile: P${insight.percentile})
        [CV  ] Model         : $modelName · $metricName
        [CV  ] Fold scores   : [0.842, 0.851, 0.847, 0.856, 0.849] -> Mean: 0.849 ± 0.005
        [SHAP] Top features  : #1 primary_signal (0.41) | #2 context_ratio (0.29) | #3 quality_idx (0.18)
    """.trimIndent()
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
            val leaf = Path().apply {
                moveTo(w * 0.20f, h * 0.82f)
                quadraticTo(w * 0.18f, h * 0.22f, w * 0.82f, h * 0.18f)
                quadraticTo(w * 0.78f, h * 0.78f, w * 0.20f, h * 0.82f)
            }
            drawPath(leaf, color = ink, style = stroke)
            drawLine(ink, Offset(w * 0.20f, h * 0.82f), Offset(w * 0.74f, h * 0.28f), thinStroke.width, StrokeCap.Round)
        }
        "coffee_sleep" -> {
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
            drawCircle(color = ink, radius = w * 0.38f, center = Offset(cx, cy), style = stroke)
            drawCircle(color = ink, radius = w * 0.22f, center = Offset(cx, cy), style = thinStroke)
            drawCircle(color = ink, radius = w * 0.08f, center = Offset(cx, cy))
        }
        "fashion" -> {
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
private fun TubikDistributionSection(
    insight: KaggleInsight,
    modifier: Modifier = Modifier
) {
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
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

    val (sevenFractions, highlightIdx) = remember(
        insight.histogramBins,
        insight.highlightBinIndex,
        insight.percentile
    ) {
        val raw = insight.histogramBins
        val colCount = 7
        if (raw.isEmpty()) {
            val peak = ((insight.percentile / 100f) * (colCount - 1)).roundToInt().coerceIn(0, colCount - 1)
            val fallback = List(colCount) { idx ->
                val dist = kotlin.math.abs(idx - peak)
                (0.92f - dist * 0.14f).coerceIn(0.24f, 0.94f)
            }
            fallback to peak
        } else {
            val resampled = List(colCount) { idx ->
                if (raw.size == colCount) {
                    raw[idx].toFloat()
                } else {
                    val srcPos = idx.toFloat() * (raw.size - 1).coerceAtLeast(0) / (colCount - 1)
                    val lo = srcPos.toInt().coerceIn(0, raw.lastIndex)
                    val hi = (lo + 1).coerceIn(0, raw.lastIndex)
                    val t = srcPos - lo
                    raw[lo] * (1f - t) + raw[hi] * t
                }
            }
            val maxVal = (resampled.maxOrNull() ?: 1f).coerceAtLeast(1f)
            val fractions = resampled.map { (it / maxVal).coerceIn(0.20f, 0.94f) }
            val mappedPeak = if (raw.size <= 1) {
                ((insight.percentile / 100f) * (colCount - 1)).roundToInt().coerceIn(0, colCount - 1)
            } else {
                val clampedRaw = insight.highlightBinIndex.coerceIn(0, raw.lastIndex)
                ((clampedRaw.toFloat() / raw.lastIndex.toFloat()) * (colCount - 1))
                    .roundToInt()
                    .coerceIn(0, colCount - 1)
            }
            fractions to mappedPeak
        }
    }

    val badgeLabel = remember(formattedObserved, insight.unit, formattedRecords) {
        val unitText = insight.unit.trim()
        if (unitText.isNotBlank()) {
            "$formattedObserved $unitText · $formattedRecords KAYIT".uppercase(trLocale)
        } else {
            "$formattedRecords KAYIT"
        }
    }

    val calloutBias = ((highlightIdx.toFloat() / 6f) * 2f - 1f).coerceIn(-1f, 1f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = TubikCoral,
        border = BorderStroke(1.dp, TubikInk.copy(alpha = 0.16f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "KAGGLE DAĞILIMI",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    ),
                    color = TubikInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (insight.metricName.isNotBlank()) {
                    Text(
                        text = insight.metricName.uppercase(trLocale),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = TubikInk.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "%${insight.percentile}",
                    style = MaterialTheme.typography.displaySmall.tabular().copy(
                        fontSize = 44.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.2).sp
                    ),
                    color = TubikInk,
                    maxLines = 1,
                    softWrap = false
                )

                Surface(
                    shape = CircleShape,
                    color = TubikInk,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                contentAlignment = BiasAlignment(horizontalBias = calloutBias, verticalBias = 0f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = TubikInk,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = "PİK: %${insight.percentile}",
                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .semantics {
                        contentDescription = "Kaggle dağılım grafiği, yüzde ${insight.percentile} pik konumu"
                    }
            ) {
                val colCount = 7
                val gapPx = 8.dp.toPx()
                val colWidth = ((size.width - gapPx * (colCount - 1)) / colCount).coerceAtLeast(8f)
                val cornerPx = 12.dp.toPx().coerceAtMost(colWidth * 0.45f)
                val cornerRadius = CornerRadius(cornerPx, cornerPx)
                val outlineStroke = Stroke(width = 1.5.dp.toPx())
                val trackBorderStroke = Stroke(width = 1.dp.toPx())
                val hatchSpacing = 7.dp.toPx()
                val hatchStrokeWidth = 1.2.dp.toPx()
                val dotSpacing = 6.dp.toPx()
                val dotRadius = 1.35.dp.toPx()
                val chartHeight = size.height

                for (i in 0 until colCount) {
                    val left = i * (colWidth + gapPx)
                    val trackRect = Rect(left, 0f, left + colWidth, chartHeight)
                    val trackPath = Path().apply {
                        addRoundRect(RoundRect(trackRect, cornerRadius))
                    }

                    clipPath(trackPath) {
                        var offsetX = -chartHeight
                        while (offsetX < colWidth + chartHeight) {
                            drawLine(
                                color = TubikInk.copy(alpha = 0.20f),
                                start = Offset(left + offsetX, chartHeight),
                                end = Offset(left + offsetX + chartHeight, 0f),
                                strokeWidth = hatchStrokeWidth
                            )
                            offsetX += hatchSpacing
                        }
                    }
                    drawRoundRect(
                        color = TubikInk.copy(alpha = 0.16f),
                        topLeft = Offset(left, 0f),
                        size = Size(colWidth, chartHeight),
                        cornerRadius = cornerRadius,
                        style = trackBorderStroke
                    )

                    val fraction = sevenFractions[i].coerceIn(0.20f, 0.94f)
                    val barHeight = (chartHeight * fraction).coerceAtLeast(colWidth * 0.72f)
                    val barTop = (chartHeight - barHeight).coerceAtLeast(0f)
                    val barRect = Rect(left, barTop, left + colWidth, chartHeight)
                    val barPath = Path().apply {
                        addRoundRect(RoundRect(barRect, cornerRadius))
                    }

                    if (i == highlightIdx) {
                        drawRoundRect(
                            color = TubikSage,
                            topLeft = Offset(left, barTop),
                            size = Size(colWidth, barHeight),
                            cornerRadius = cornerRadius
                        )
                        drawRoundRect(
                            color = TubikInk,
                            topLeft = Offset(left, barTop),
                            size = Size(colWidth, barHeight),
                            cornerRadius = cornerRadius,
                            style = outlineStroke
                        )
                    } else {
                        drawRoundRect(
                            color = TubikCoral,
                            topLeft = Offset(left, barTop),
                            size = Size(colWidth, barHeight),
                            cornerRadius = cornerRadius
                        )
                        clipPath(barPath) {
                            var rowIdx = 0
                            var y = barTop + dotSpacing * 0.65f
                            while (y < chartHeight - dotRadius) {
                                val stagger = if (rowIdx % 2 == 1) dotSpacing * 0.5f else 0f
                                var x = left + dotSpacing * 0.5f + stagger
                                while (x < left + colWidth - dotRadius) {
                                    drawCircle(
                                        color = TubikInk.copy(alpha = 0.78f),
                                        radius = dotRadius,
                                        center = Offset(x, y)
                                    )
                                    x += dotSpacing
                                }
                                y += dotSpacing
                                rowIdx++
                            }
                        }
                        drawRoundRect(
                            color = TubikInk,
                            topLeft = Offset(left, barTop),
                            size = Size(colWidth, barHeight),
                            cornerRadius = cornerRadius,
                            style = outlineStroke
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 7) {
                    val isPeak = i == highlightIdx
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "P${i + 1}",
                            style = MaterialTheme.typography.labelSmall.tabular().copy(
                                fontSize = 11.sp,
                                fontWeight = if (isPeak) FontWeight.Black else FontWeight.Bold,
                                letterSpacing = 0.2.sp
                            ),
                            color = if (isPeak) TubikInk else TubikInk.copy(alpha = 0.70f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TubikPythonCodePanel(
    title: String,
    slug: String,
    code: String,
    onOpenKaggleNotebooks: () -> Unit,
    modifier: Modifier = Modifier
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CodeCanvasBg,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top bar: title + 1-tap TubikIceBlue "Kodu Kopyala" pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeHeaderBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TubikCoral))
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TubikYellow))
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TubikSage))
                    }
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = TubikIceBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UYGULANAN KİLİT KOD",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            color = TubikIceBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = slug.ifBlank { title },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            ),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .padding(start = 8.dp)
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
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 13.dp)
            ) {
                Text(
                    text = lineNumbers,
                    style = MaterialTheme.typography.bodySmall.tabular().copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = Color(0xFF5A6170),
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

            HorizontalDivider(color = HairlineBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeHeaderBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .pressScaleHaptic(onClick = onOpenKaggleNotebooks)
                        .semantics { contentDescription = "Kaggle Notebooklarını gör" },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, TubikIceBlue.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = TubikIceBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Kaggle Notebook'larını Gör",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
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
