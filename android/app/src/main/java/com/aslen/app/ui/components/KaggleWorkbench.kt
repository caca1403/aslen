package com.aslen.app.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aslen.app.data.KaggleReferenceEngine
import com.aslen.app.model.DataScienceStep
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.QuestionKaggleLink
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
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

private val ConsoleHeaderBg = Color(0xFF1A1D24)
private val ConsoleCanvasBg = Color(0xFF0E1217)

private data class JourneyStep(
    val number: Int,
    val phase: String,
    val title: String,
    val detail: String,
    val focus: String
)

private val LeadingStepPrefixRegex = Regex("^\\s*(?:\\d+[.)\\-:]|[-•*])\\s+")

private fun cleanStepText(raw: String): String =
    raw.trim().replace(LeadingStepPrefixRegex, "").trim()

private fun shortRouteTabLabel(raw: String, index: Int): String {
    val stripped = raw
        .replace(Regex("^\\s*\\d+\\s*[·:\\-–—]\\s*"), "")
        .trim()
    val firstWord = stripped.split(Regex("\\s+")).take(2).joinToString(" ").trim()
    return firstWord.ifBlank { "Soru ${index + 1}" }
}

private fun shortPhaseLabel(raw: String, index: Int): String {
    val clean = raw.trim()
    if (clean.isBlank()) return "Adım ${index + 1}"
    return clean.split(Regex("[\\s/·]+")).firstOrNull()?.take(10).orEmpty().ifBlank { "Adım ${index + 1}" }
}

/**
 * Open 3D Kaggle Workbench — zero Python starter code, zero nested box-soup,
 * zero vertical border-left stripes. Built around dynamic 3D topic models and
 * an interactive 3-route / 5-step data science progression.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaggleWorkbenchSection(
    insight: KaggleInsight,
    onExportKaggleZip: () -> Unit,
    initialMlIndex: Int = 0,
    bitmap: Bitmap? = null,
    analysisTitle: String = "",
    analysisQuestion: String = "",
    onMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val routeCount = maxOf(insight.mlCards.size, insight.questionDatasets.size, 1).coerceAtMost(3)

    var selectedRouteIndex by remember(
        insight.slug,
        insight.datasetId,
        insight.downloadCount,
        insight.voteCount,
        initialMlIndex
    ) {
        mutableIntStateOf(initialMlIndex.coerceIn(0, routeCount - 1))
    }

    var activeStepIndex by remember(insight.slug, selectedRouteIndex) { mutableIntStateOf(0) }
    var deeperTabIndex by remember(insight.slug, selectedRouteIndex) { mutableIntStateOf(0) }

    val openExternalUrl: (String) -> Unit = { rawUrl ->
        val safeUrl = rawUrl.trim().takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: KaggleReferenceEngine.buildSearchUrl(insight.domain)
        val ok = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.isSuccess
        if (!ok) {
            onMessage("Bağlantıyı açacak tarayıcı bulunamadı")
        }
    }

    val routeAccents = remember { listOf(TubikIceBlue, TubikSage, TubikYellow) }
    val activeAccent = routeAccents.getOrElse(selectedRouteIndex) { TubikIceBlue }

    val activeLink: QuestionKaggleLink? =
        insight.questionDatasets.getOrNull(selectedRouteIndex) ?: insight.questionDatasets.firstOrNull()
    val activeMlCard =
        insight.mlCards.getOrNull(selectedRouteIndex) ?: insight.mlCards.firstOrNull()

    val heroTitle = activeLink?.datasetTitle?.ifBlank { insight.domain } ?: insight.domain
    val heroSlug = activeLink?.datasetSlug?.ifBlank { insight.slug } ?: insight.slug
    val heroUrl = activeLink?.datasetUrl?.ifBlank { insight.url } ?: insight.url
    val heroOverview = activeLink?.datasetOverview?.ifBlank {
        insight.datasetOverview.ifBlank { insight.interpretation }
    } ?: insight.datasetOverview.ifBlank { insight.interpretation }
    val heroFiles = activeLink?.files?.takeIf { it.isNotEmpty() } ?: insight.files
    val heroVerified = activeLink?.isLiveVerified ?: insight.isLiveVerified
    val heroDownloads = activeLink?.downloadCount ?: insight.downloadCount
    val heroVotes = activeLink?.voteCount ?: insight.voteCount
    val heroKernels = activeLink?.kernelCount ?: insight.kernelCount
    val heroUsability = activeLink?.usabilityRating ?: insight.usabilityRating
    val heroBytes = activeLink?.totalBytes ?: insight.totalBytes
    val heroLicense = activeLink?.licenseName?.ifBlank { insight.licenseName } ?: insight.licenseName

    val activeQuestion = activeMlCard?.question?.trim().orEmpty()
    val activeModel = activeLink?.suggestedModel?.ifBlank { activeMlCard?.suggestedModel.orEmpty() }
        ?: activeMlCard?.suggestedModel.orEmpty()
    val activeMetric = activeLink?.evaluationMetric?.ifBlank { activeMlCard?.evaluationMetric.orEmpty() }
        ?: activeMlCard?.evaluationMetric.orEmpty()
    val keyColumns = activeLink?.keyColumns?.takeIf { it.isNotEmpty() } ?: insight.keyColumns
    val narrative = activeLink?.projectNarrative?.ifBlank { insight.interpretation } ?: insight.interpretation
    val output = activeLink?.expectedOutput.orEmpty()

    val activeNotebooksUrl = if (KaggleReferenceEngine.isSlugShape(heroSlug)) {
        "https://www.kaggle.com/datasets/${KaggleReferenceEngine.normalizeSlug(heroSlug)}/code"
    } else {
        KaggleReferenceEngine.buildSearchUrl(heroTitle)
    }

    val modelRes = remember(insight.domain, heroTitle, activeQuestion, analysisTitle, analysisQuestion) {
        resolveAslen3DModelRes(
            category = insight.domain,
            title = "$heroTitle $analysisTitle",
            question = "$activeQuestion $analysisQuestion"
        )
    }

    val journeySteps = remember(
        selectedRouteIndex,
        heroSlug,
        heroTitle,
        activeQuestion,
        activeModel,
        activeMetric,
        keyColumns,
        activeLink?.stepByStepGuide,
        insight.projectRoadmap
    ) {
        buildDataScienceJourneySteps(
            datasetTitle = heroTitle,
            datasetSlug = heroSlug,
            question = activeQuestion,
            keyColumns = keyColumns,
            suggestedModel = activeModel,
            evaluationMetric = activeMetric,
            stepByStepGuide = activeLink?.stepByStepGuide.orEmpty(),
            projectRoadmap = insight.projectRoadmap
        )
    }
    val safeStepIdx = activeStepIndex.coerceIn(0, (journeySteps.size - 1).coerceAtLeast(0))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Open 3D Kaggle Hero (Left editorial headline + Right floating dynamic 3D model)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (heroVerified) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Canlı doğrulandı",
                                tint = activeAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (heroVerified) {
                                "CANLI KAGGLE · 0${selectedRouteIndex + 1}"
                            } else {
                                "KAGGLE ARAMA · 0${selectedRouteIndex + 1}"
                            },
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = activeAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = heroTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (heroSlug.isNotBlank() && !heroSlug.startsWith("kaggle/search")) {
                        Text(
                            text = heroSlug,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Aslen3DModelStage(
                    modelRes = modelRes,
                    contentDescription = "Veri bilimi konu modeli",
                    size = 136.dp,
                    glowColor = activeAccent,
                    baseRotationY = -10f
                )
            }

            if (heroOverview.isNotBlank()) {
                Text(
                    text = heroOverview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (heroFiles.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    heroFiles.take(4).forEach { fileName ->
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScaleHaptic { openExternalUrl(heroUrl) }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Kaggle veri setini aç"
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = TubikSage
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = TubikInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Kaggle Aç",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TubikInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScaleHaptic(onClick = onExportKaggleZip)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Notebook ZIP indir"
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, HairlineBorderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ZIP İndir",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Open 4-column hairline telemetry row (zero nested tiles!)
            if (heroVerified) {
                OpenTelemetryBar(
                    downloads = heroDownloads,
                    votes = heroVotes,
                    kernels = heroKernels,
                    usability = heroUsability,
                    totalBytes = heroBytes,
                    licenseName = heroLicense
                )
            }
        }

        // 2. Interactive 3-Route Horizontal Selector Rail
        if (routeCount > 1) {
            val density = LocalDensity.current
            val gliderColor by animateColorAsState(activeAccent, tween(220), label = "route_glider_color")
            Column(modifier = Modifier.fillMaxWidth()) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                ) {
                    val slotW = maxWidth / routeCount
                    val gliderOffset by animateDpAsState(
                        targetValue = slotW * selectedRouteIndex,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "route_glider_x"
                    )

                    Row(modifier = Modifier.fillMaxWidth()) {
                        repeat(routeCount) { idx ->
                            val isSelected = idx == selectedRouteIndex
                            val linkForIdx = insight.questionDatasets.getOrNull(idx)
                            val cardForIdx = insight.mlCards.getOrNull(idx)
                            val routeAccent = routeAccents.getOrElse(idx) { TubikIceBlue }
                            val rawLabel = linkForIdx?.angleLabel?.ifBlank {
                                cardForIdx?.taskType.orEmpty()
                            }.orEmpty()
                            val shortTitle = shortRouteTabLabel(rawLabel, idx)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .pressScaleHaptic(pressedScale = 0.98f) {
                                        selectedRouteIndex = idx
                                    }
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                        contentDescription = "Rota ${idx + 1}: $shortTitle"
                                    }
                                    .padding(horizontal = 4.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) routeAccent else routeAccent.copy(alpha = 0.4f))
                                    )
                                    Text(
                                        text = "0${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) routeAccent else TextTertiary
                                    )
                                }
                                Text(
                                    text = shortTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(HairlineBorder)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .width(slotW)
                            .height(2.dp)
                            .graphicsLayer {
                                translationX = with(density) { gliderOffset.toPx() }
                            }
                            .clip(CircleShape)
                            .background(gliderColor)
                    )
                }
            }
        }

        // 3. Selected Route Stage: Question + Spec Strip + Interactive 5-Step Flow + "Üstüne Gitmek İstersen"
        AnimatedContent(
            targetState = selectedRouteIndex,
            transitionSpec = {
                val forward = targetState >= initialState
                (slideInHorizontally(tween(260)) { w -> if (forward) w / 6 else -w / 6 } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(180)) { w -> if (forward) -w / 6 else w / 6 } + fadeOut(tween(140)))
            },
            label = "kaggle_route_stage"
        ) { _ ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = activeLink?.angleLabel?.ifBlank { "SORU 0${selectedRouteIndex + 1}" }?.uppercase(trLocale)
                            ?: "SORU 0${selectedRouteIndex + 1} · VERİ BİLİMİ SÜRECİ",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = activeAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = activeQuestion.ifBlank {
                            insight.projectTitle.ifBlank { "$heroTitle üzerine örnek analiz" }
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                }

                // Open 3-column spec strip framed by hairlines
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RouteSpecColumn(
                        label = "Veri Seti",
                        value = heroTitle.take(28),
                        modifier = Modifier.weight(1.15f)
                    )
                    RouteSpecColumn(
                        label = "Model",
                        value = activeModel.ifBlank { "Temel Model" },
                        modifier = Modifier.weight(0.95f)
                    )
                    RouteSpecColumn(
                        label = "Ölçüt",
                        value = activeMetric.ifBlank { "5-Fold CV" },
                        modifier = Modifier.weight(0.85f)
                    )
                }

                HorizontalDivider(color = HairlineBorder)

                // Interactive Horizontal 1 → 2 → 3 → 4 → 5 Step Flow Track
                if (journeySteps.isNotEmpty()) {
                    val activeStep = journeySteps[safeStepIdx]
                    val fillFraction by animateFloatAsState(
                        targetValue = if (journeySteps.size <= 1) 1f
                        else safeStepIdx.toFloat() / (journeySteps.size - 1).toFloat(),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "step_track_progress"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            val trackInset = 24.dp
                            val usableW = (maxWidth - (trackInset * 2)).coerceAtLeast(0.dp)

                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = trackInset)
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .background(HairlineBorderStrong)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = trackInset)
                                    .width(usableW * fillFraction)
                                    .height(2.dp)
                                    .background(activeAccent)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                journeySteps.forEachIndexed { idx, step ->
                                    val isCurrent = idx == safeStepIdx
                                    val isDone = idx < safeStepIdx
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .pressScaleHaptic(pressedScale = 0.9f) {
                                                activeStepIndex = idx
                                            }
                                            .semantics {
                                                role = Role.Tab
                                                selected = isCurrent
                                                contentDescription = "Adım ${step.number}: ${step.title}"
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (isCurrent) 34.dp else 28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isCurrent -> activeAccent
                                                        else -> ObsidianBg
                                                    }
                                                )
                                                .border(
                                                    width = if (isCurrent) 2.dp else 1.3.dp,
                                                    color = when {
                                                        isCurrent || isDone -> activeAccent
                                                        else -> HairlineBorderStrong
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = step.number.toString(),
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    isCurrent -> TubikInk
                                                    isDone -> activeAccent
                                                    else -> TextSecondary
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Soft tonal open focus stage for the active step (zero border-left!)
                        AnimatedContent(
                            targetState = safeStepIdx,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(110)) },
                            label = "active_step_focus"
                        ) { _ ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.035f))
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        append("ADIM 0${activeStep.number}")
                                        if (activeStep.phase.isNotBlank()) {
                                            append(" · ")
                                            append(activeStep.phase.uppercase(trLocale))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = activeAccent
                                )
                                Text(
                                    text = activeStep.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                if (activeStep.detail.isNotBlank()) {
                                    Text(
                                        text = activeStep.detail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                if (activeStep.focus.isNotBlank()) {
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.07f),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                    Text(
                                        text = "Odak / Araç: ${activeStep.focus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = activeAccent
                                    )
                                }
                            }
                        }

                        // Prev / Next inline navigation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { activeStepIndex = (safeStepIdx - 1).coerceAtLeast(0) },
                                enabled = safeStepIdx > 0,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "← Önceki",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (safeStepIdx > 0) TextPrimary else TextTertiary
                                )
                            }
                            Text(
                                text = "${safeStepIdx + 1} / ${journeySteps.size}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = TextTertiary
                            )
                            TextButton(
                                onClick = { activeStepIndex = (safeStepIdx + 1).coerceAtMost(journeySteps.lastIndex) },
                                enabled = safeStepIdx < journeySteps.lastIndex,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Sonraki →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (safeStepIdx < journeySteps.lastIndex) activeAccent else TextTertiary
                                )
                            }
                        }

                        // Compact glance index row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            journeySteps.forEachIndexed { idx, step ->
                                val isCurrent = idx == safeStepIdx
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeStepIndex = idx }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .background(if (isCurrent) activeAccent else Color.Transparent)
                                    )
                                    Text(
                                        text = shortPhaseLabel(step.phase, idx),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrent) TextPrimary else TextTertiary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. "Bu sorunun üstüne gitmek istersen:" interactive strip
                HorizontalDivider(color = HairlineBorder)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bu sorunun üstüne gitmek istersen:",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    val deeperLabels = listOf("Topluluk", "Model & Sütunlar", "Derinleştirme")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        deeperLabels.forEachIndexed { idx, label ->
                            val isSelected = deeperTabIndex == idx
                            Column(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { deeperTabIndex = idx }
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                    }
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) activeAccent else TextTertiary,
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .width(if (isSelected) 32.dp else 0.dp)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(activeAccent)
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = deeperTabIndex,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(100)) },
                        label = "kaggle_deeper_panel"
                    ) { tabIdx ->
                        when (tabIdx) {
                            0 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (heroKernels > 0) {
                                        "Kaggle topluluğu bu veri seti üzerinde ${formatCompactCount(heroKernels)} notebook paylaştı (${formatCompactCount(heroDownloads)} indirme, ${formatCompactCount(heroVotes)} oy)."
                                    } else {
                                        "Bu veri seti için canlı notebook sayısı API'de raporlanmadı; doğrudan Kaggle topluluk sayfasından örnek çalışmaları açabilirsin."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                if (insight.tags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        insight.tags.take(6).forEach { tag ->
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextTertiary
                                            )
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = { openExternalUrl(activeNotebooksUrl) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = activeAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Topluluk notebook'larını aç",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = activeAccent
                                    )
                                }
                            }

                            1 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Önerilen başlangıç yaklaşımı: ${activeModel.ifBlank { "LightGBM / Random Forest" }} · Ölçüt: ${activeMetric.ifBlank { "5-Fold CV" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                if (activeMlCard?.target?.isNotBlank() == true) {
                                    Text(
                                        text = "Hedef değişken: ${activeMlCard.target}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (keyColumns.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        keyColumns.take(6).forEach { col ->
                                            Text(
                                                text = col,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                                color = activeAccent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.White.copy(alpha = 0.045f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (narrative.isNotBlank()) {
                                    Text(
                                        text = narrative,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                insight.kaggleQueries.take(2).forEach { q ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                openExternalUrl(q.kaggleSearchUrl.ifBlank { KaggleReferenceEngine.buildSearchUrl(q.title) })
                                            }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = q.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary
                                            )
                                            if (q.howItIsQueried.isNotBlank()) {
                                                Text(
                                                    text = q.howItIsQueried,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextTertiary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Kaggle aramasını aç",
                                            tint = activeAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Optional output template console (NOT Python code!)
        if (output.isNotBlank()) {
            HonestOutputCard(output = output)
        }
    }
}

@Composable
private fun OpenTelemetryBar(
    downloads: Int,
    votes: Int,
    kernels: Int,
    usability: Float,
    totalBytes: Long,
    licenseName: String
) {
    val sizeText = KaggleReferenceEngine.formatBytes(totalBytes)
    val usabilityLabel = if (usability > 0f) {
        String.format(Locale.forLanguageTag("tr-TR"), "%.1f/10", usability * 10f)
    } else "—"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = HairlineBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OpenMetricColumn("İndirme", formatCompactCount(downloads), Modifier.weight(1f))
            OpenMetricColumn("Oy", formatCompactCount(votes), Modifier.weight(1f))
            OpenMetricColumn("Notebook", formatCompactCount(kernels), Modifier.weight(1f))
            OpenMetricColumn("Skor", usabilityLabel, Modifier.weight(1f))
        }
        if (sizeText.isNotBlank() || licenseName.isNotBlank()) {
            Text(
                text = listOfNotNull(
                    sizeText.takeIf { it.isNotBlank() },
                    licenseName.takeIf { it.isNotBlank() }?.let { "Lisans: $it" }
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        HorizontalDivider(color = HairlineBorder)
    }
}

@Composable
private fun OpenMetricColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.tabular(),
            color = TextPrimary,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RouteSpecColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(Locale.forLanguageTag("tr-TR")),
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun buildDataScienceJourneySteps(
    datasetTitle: String,
    datasetSlug: String,
    question: String,
    keyColumns: List<String>,
    suggestedModel: String,
    evaluationMetric: String,
    stepByStepGuide: List<String>,
    projectRoadmap: List<DataScienceStep>
): List<JourneyStep> {
    val cleanGuide = stepByStepGuide.map(::cleanStepText).filter { it.isNotBlank() }.take(5)
    val cleanRoadmap = projectRoadmap.filter { it.title.isNotBlank() || it.action.isNotBlank() }.take(5)

    if (cleanGuide.isNotEmpty()) {
        val primary = cleanGuide.mapIndexed { idx, detail ->
            val matched = cleanRoadmap.getOrNull(idx)
            val fallbackTitle = matched?.title?.ifBlank { "" }.orEmpty().ifBlank { "Adım ${idx + 1}" }
            JourneyStep(
                number = idx + 1,
                phase = matched?.phase.orEmpty().trim(),
                title = fallbackTitle,
                detail = detail,
                focus = matched?.toolOrMethod.orEmpty().trim()
            )
        }
        val extra = if (primary.size < 5 && cleanRoadmap.size > primary.size) {
            cleanRoadmap.drop(primary.size).take(5 - primary.size).mapIndexed { offset, step ->
                JourneyStep(
                    number = primary.size + offset + 1,
                    phase = step.phase.trim(),
                    title = step.title.trim().ifBlank { "Adım ${primary.size + offset + 1}" },
                    detail = step.action.trim(),
                    focus = step.toolOrMethod.trim()
                )
            }
        } else {
            emptyList()
        }
        return primary + extra
    }

    if (cleanRoadmap.isNotEmpty()) {
        return cleanRoadmap.mapIndexed { idx, step ->
            JourneyStep(
                number = idx + 1,
                phase = step.phase.trim(),
                title = step.title.trim().ifBlank { "Adım ${idx + 1}" },
                detail = step.action.trim(),
                focus = step.toolOrMethod.trim()
            )
        }
    }

    val safeDataset = datasetTitle.ifBlank { datasetSlug.ifBlank { "seçilen veri seti" } }
    val colsNote = keyColumns.take(3).joinToString(", ")
    val modelNote = suggestedModel.ifBlank { "uygun temel bir model" }
    val metricNote = evaluationMetric.ifBlank { "çapraz doğrulama ölçütü" }
    val questionNote = question.ifBlank { "ana araştırma sorusu" }

    return listOf(
        JourneyStep(
            number = 1,
            phase = "Keşif",
            title = "Veri setini tanı",
            detail = "$safeDataset içindeki dosyaları ve satır yapısını incele; eksik veya tutarsız kayıtları işaretle.",
            focus = if (colsNote.isNotBlank()) colsNote else "Veri şeması ve eksik değerler"
        ),
        JourneyStep(
            number = 2,
            phase = "Çerçeve",
            title = "Soruyu ölçülebilir yap",
            detail = "\"$questionNote\" odağıyla hedef çıktıyı ve analiz kapsamını netleştir.",
            focus = "Hedef değişken ve veri bölme"
        ),
        JourneyStep(
            number = 3,
            phase = "Temel",
            title = "İlk kıyas noktasını kur",
            detail = "$modelNote ile sade bir başlangıç analizi yürüt ve başlangıç skorunu kaydet.",
            focus = metricNote
        ),
        JourneyStep(
            number = 4,
            phase = "Özellik",
            title = "Değişkenleri güçlendir",
            detail = "Anlamlı kombinasyonlar ve temizleme adımlarının skoru nasıl etkilediğini ölç.",
            focus = "Özellik seçimi ve ablation"
        ),
        JourneyStep(
            number = 5,
            phase = "Doğrulama",
            title = "Bulguyu sına ve yorumla",
            detail = "Sonuçları farklı alt gruplarda kontrol edip sorunun yanıtını kanıtlarıyla özetle.",
            focus = "Hata analizi ve özet rapor"
        )
    )
}

@Composable
private fun HonestOutputCard(output: String) {
    val scroll = rememberScrollState()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ConsoleCanvasBg,
        border = BorderStroke(1.dp, ScienceEmerald.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ConsoleHeaderBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = ScienceEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ÇIKTI ŞABLONU · ÖRNEK",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = HairlineBorder)
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scroll)
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = output.trimEnd(),
                        style = MaterialTheme.typography.bodySmall.tabular().copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = Color(0xFFD5E8DD),
                        softWrap = false
                    )
                }
                if (scroll.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(width = 24.dp, height = 80.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, ConsoleCanvasBg)
                                )
                            )
                    )
                }
            }
        }
    }
}

private fun formatCompactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    count > 0 -> count.toString()
    else -> "—"
}
