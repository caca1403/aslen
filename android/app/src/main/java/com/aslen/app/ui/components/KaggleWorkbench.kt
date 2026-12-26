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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.aslen.app.model.KaggleQueryExample
import com.aslen.app.model.MlProblemCard
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.MythCoral
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TextTertiary
import com.aslen.app.ui.theme.WarningAmber
import com.aslen.app.ui.theme.tabular
import java.util.Locale
import kotlinx.coroutines.delay

private val CodeCanvasBg = Color(0xFF0B0D12)
private val CodeHeaderBg = Color(0xFF161822)
private val CodeExplainBg = Color(0xFF10131B)
private val CodeTextDefault = Color(0xFFE4E4E7)

private val PythonKeywords = setOf(
    "import", "from", "as", "def", "return", "for", "in", "if", "else", "elif",
    "with", "class", "True", "False", "None", "and", "or", "not", "try", "except",
    "finally", "lambda", "pass", "while", "break", "continue", "is", "yield",
    "async", "await", "raise", "assert", "del", "global", "nonlocal", "print"
)

/**
 * Full dark-editorial Data Science & Kaggle Workbench displaying live distribution
 * metrics, a 3D hand-fanned ML Project Blueprint deck, an interactive progressive
 * 4-stage roadmap with active-stage runnable Python/Kaggle code, full code studio,
 * and a 1-tap ZIP/notebook export CTA.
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

    // Rotate the 3D deck starting order so jumping from a specific "Neden?" question
    // opens directly on the matching ML blueprint card.
    val deckMlCards = remember(insight.mlCards, safeInitialMlIndex) {
        if (insight.mlCards.isEmpty()) emptyList()
        else insight.mlCards.indices.map { offset ->
            insight.mlCards[(safeInitialMlIndex + offset) % insight.mlCards.size]
        }
    }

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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // -------------------------------------------------------------------
        // 1. Unified Dataset Overview & General Logic Card (Spatial3DCard)
        // -------------------------------------------------------------------
        Spatial3DCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SurfaceCard,
            borderColor = KaggleIceBlue.copy(alpha = 0.30f),
            specularAlpha = 0.28f,
            maxTiltDegrees = 4.5f,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KaggleIceBlue.copy(alpha = 0.14f))
                            .border(1.dp, KaggleIceBlue.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dataset,
                            contentDescription = null,
                            tint = KaggleIceBlue,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "KAGGLE VERİ STÜDYOSU",
                            style = MaterialTheme.typography.labelSmall,
                            color = KaggleIceBlue
                        )
                        Text(
                            text = insight.domain,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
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
                        color = KaggleIceBlue.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, KaggleIceBlue.copy(alpha = 0.38f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Kaggle'da Aç",
                                style = MaterialTheme.typography.labelSmall,
                                color = KaggleIceBlue,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = KaggleIceBlue,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            // Full readable dataset slug (never truncated to openfoodfacts/w...)
            if (insight.slug.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = CodeCanvasBg,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Text(
                        text = insight.slug,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp
                        ),
                        color = KaggleIceBlue.copy(alpha = 0.92f),
                        maxLines = 2,
                        softWrap = true,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }

            // Veri Seti Mantığı (datasetOverview with fallback to interpretation)
            if (datasetLogicText.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "VERİ SETİ MANTIĞI",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = ScienceEmerald
                    )
                    Text(
                        text = datasetLogicText,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = TextSecondary
                    )
                }
            }

            // Monospace keyColumns feature chips
            if (insight.keyColumns.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = "ANA SÜTUNLAR",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextTertiary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        insight.keyColumns.forEach { col ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CodeCanvasBg,
                                border = BorderStroke(1.dp, HairlineBorderStrong)
                            ) {
                                Text(
                                    text = col,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 0.sp,
                                        fontSize = 10.5.sp
                                    ),
                                    color = CodeTextDefault,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 3-column tabular metric strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkbenchMetricCell(
                    label = "GÖZLENEN",
                    value = if (insight.unit.isNotBlank()) "$formattedObserved ${insight.unit}" else formattedObserved,
                    accentColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                WorkbenchMetricCell(
                    label = "PERSENTİL",
                    value = "%${insight.percentile}",
                    accentColor = KaggleIceBlue,
                    modifier = Modifier.weight(1f)
                )
                WorkbenchMetricCell(
                    label = "KAYIT",
                    value = formattedCount,
                    accentColor = ScienceEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Distribution histogram card (zero duplicate headers, 5-label X-axis, compact count badge)
        KaggleHistogramCard(insight = insight)

        // -------------------------------------------------------------------
        // 2. 3D Kaydırılabilir ML Proje Destesi + Aktif Proje Paneli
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
                            text = "ML PROJE DESTESİ",
                            style = MaterialTheme.typography.labelSmall,
                            color = KaggleIceBlue
                        )
                        Text(
                            text = insight.projectTitle.ifBlank { "3D ML Problem Kartları" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = KaggleIceBlue.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, KaggleIceBlue.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "${insight.mlCards.size} Kart",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = KaggleIceBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                key(insight.datasetId, safeInitialMlIndex) {
                    HandFanned3DDeck(
                        items = deckMlCards,
                        cardHeight = 275.dp,
                        onCardSelected = { selected ->
                            val idx = insight.mlCards.indexOf(selected)
                            if (idx >= 0) {
                                activeMlIndex = idx
                            }
                            detailMlCard = selected
                        }
                    ) { card, isFront, _ ->
                        MlBlueprintDeckCard(
                            card = card,
                            isFront = isFront,
                            isActiveProject = card == activeMlCard,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Quick ML Project selector pills synchronized with the active roadmap
                if (insight.mlCards.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(insight.mlCards) { idx, card ->
                            val isSelected = idx == activeMlIndex
                            val chipColor = remember(card.taskType) { taskTypeAccent(card.taskType) }
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .pressScaleHaptic {
                                        activeMlIndex = idx
                                    },
                                shape = CircleShape,
                                color = if (isSelected) chipColor.copy(alpha = 0.18f) else SurfaceCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) chipColor.copy(alpha = 0.52f) else HairlineBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "P${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) chipColor else TextTertiary
                                    )
                                    Text(
                                        text = card.taskType.ifBlank { "Proje" },
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.sp),
                                        color = if (isSelected) TextPrimary else TextSecondary,
                                        maxLines = 1
                                    )
                                }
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
        // 3. İnteraktif İlerlemeli 4 Aşamalı Proje Yol Haritası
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
                            color = ScienceEmerald
                        )
                        Text(
                            text = "Adım Adım ML Projesi",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (allDone) ScienceEmerald.copy(alpha = 0.16f) else KaggleIceBlue.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (allDone) ScienceEmerald.copy(alpha = 0.45f) else KaggleIceBlue.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = "${completedCount.coerceAtLeast(0)}/$roadmapTotal",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = if (allDone) ScienceEmerald else KaggleIceBlue,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                    }
                }

                Spatial3DCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = SurfaceCard,
                    borderColor = if (allDone) ScienceEmerald.copy(alpha = 0.36f) else HairlineBorderStrong,
                    specularAlpha = 0.18f,
                    maxTiltDegrees = 3.5f,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    // Live progress meter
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
                            color = if (allDone) ScienceEmerald else KaggleIceBlue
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
                                color = Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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

                    Spacer(Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(CodeCanvasBg)
                            .border(0.5.dp, HairlineBorder, CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(KaggleIceBlue, ScienceEmerald)
                                    )
                                )
                        )
                    }

                    Spacer(Modifier.height(16.dp))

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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = ScienceEmerald.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ScienceEmerald.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = ScienceEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Proje yol haritası tamamlandı!",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ScienceEmerald
                                        )
                                        Text(
                                            text = "Artık CSV, görseller ve başlangıç defterini tek tıkla Kaggle'a aktarabilirsin.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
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
        // 4. Gerçek Çalıştırılabilir Python / Kaggle Kod Stüdyosu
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
                        tint = KaggleIceBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "KOD STÜDYOSU",
                            style = MaterialTheme.typography.labelSmall,
                            color = KaggleIceBlue
                        )
                        Text(
                            text = "Çalıştırılabilir Python & Kaggle Sorguları",
                            style = MaterialTheme.typography.titleMedium,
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
        // 5. Tek Tık .ipynb + CSV + Görsel ZIP Export Kartı (Spatial3DCard)
        // -------------------------------------------------------------------
        Spatial3DCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SurfaceCard,
            borderColor = ScienceEmerald.copy(alpha = 0.34f),
            specularAlpha = 0.24f,
            maxTiltDegrees = 4.5f,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    KaggleIceBlue.copy(alpha = 0.2f),
                                    ScienceEmerald.copy(alpha = 0.2f)
                                )
                            )
                        )
                        .border(1.dp, KaggleIceBlue.copy(alpha = 0.36f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderZip,
                        contentDescription = null,
                        tint = KaggleIceBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "DIŞA AKTARIM PAKETİ",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScienceEmerald
                    )
                    Text(
                        text = "Kaggle & Colab Başlangıç ZIP",
                        style = MaterialTheme.typography.titleMedium,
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
                        border = BorderStroke(1.dp, HairlineBorderStrong)
                    ) {
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.sp,
                                fontSize = 11.sp
                            ),
                            color = KaggleIceBlue,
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

    Spatial3DCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = Color(0xFF101319),
        borderColor = taskColor.copy(alpha = 0.36f),
        specularAlpha = 0.22f,
        maxTiltDegrees = 4f,
        contentPadding = PaddingValues(16.dp),
        onClick = onOpenDetail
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
                    color = taskColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, taskColor.copy(alpha = 0.42f))
                ) {
                    Text(
                        text = "AKTİF PROJE ${projectIndex + 1}/$totalProjects",
                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 9.5.sp),
                        color = taskColor,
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
                color = KaggleIceBlue
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = card.question,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )

        Spacer(Modifier.height(8.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CodeCanvasBg,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "TARGET",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = KaggleIceBlue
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
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                card.features.take(5).forEach { feat ->
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Text(
                            text = feat,
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.1.sp,
                                fontSize = 10.5.sp
                            ),
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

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
                accentColor = ScienceEmerald,
                modifier = Modifier.weight(1f)
            )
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MlBlueprintDeckCard(
    card: MlProblemCard,
    isFront: Boolean,
    isActiveProject: Boolean,
    modifier: Modifier = Modifier
) {
    val taskColor = remember(card.taskType) { taskTypeAccent(card.taskType) }

    val cardShape = RoundedCornerShape(24.dp)
    val rimBrush = remember(isFront, isActiveProject) {
        val topColor = when {
            isFront && isActiveProject -> ScienceEmerald.copy(alpha = 0.65f)
            isFront -> KaggleIceBlue.copy(alpha = 0.52f)
            else -> Color.White.copy(alpha = 0.18f)
        }
        val midColor = when {
            isFront && isActiveProject -> ScienceEmerald.copy(alpha = 0.24f)
            isFront -> KaggleIceBlue.copy(alpha = 0.18f)
            else -> Color.White.copy(alpha = 0.06f)
        }
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to topColor,
                0.48f to midColor,
                1.0f to Color.Black.copy(alpha = 0.50f)
            )
        )
    }

    Box(
        modifier = modifier
            .background(
                if (isFront) {
                    Brush.verticalGradient(
                        listOf(Color(0xFF2B2F40), Color(0xFF1A1D28), Color(0xFF12141D))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color(0xFF232634), Color(0xFF14161F), Color(0xFF0E1017))
                    )
                }
            )
            .border(
                width = 1.5.dp,
                brush = rimBrush,
                shape = cardShape
            )
    ) {
        // Subtle ambient corner tint to differentiate blueprint cards from prose cards.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            taskColor.copy(alpha = if (isFront) 0.14f else 0.06f),
                            Color.Transparent
                        ),
                        radius = 520f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = taskColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, taskColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = taskColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = card.taskType.ifBlank { "ML Görevi" },
                                style = MaterialTheme.typography.labelSmall,
                                color = taskColor,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = when {
                            isActiveProject && isFront -> "AKTİF PROJE"
                            isFront -> "DETAY"
                            else -> "BLUEPRINT"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = when {
                            isActiveProject && isFront -> ScienceEmerald
                            isFront -> KaggleIceBlue.copy(alpha = 0.9f)
                            else -> TextTertiary
                        }
                    )
                }

                Text(
                    text = card.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                // Target variable strip in monospace
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = CodeCanvasBg,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TARGET",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = KaggleIceBlue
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        maxLines = 2
                    ) {
                        val shown = card.features.take(4)
                        shown.forEach { feat ->
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = feat,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.1.sp,
                                        fontSize = 10.5.sp
                                    ),
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (card.features.size > shown.size) {
                            Surface(
                                shape = CircleShape,
                                color = KaggleIceBlue.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    text = "+${card.features.size - shown.size}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = KaggleIceBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(color = HairlineBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ÖNERİLEN MODEL",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = TextTertiary
                        )
                        Text(
                            text = card.suggestedModel,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(0.9f)) {
                        Text(
                            text = "METRİK",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = TextTertiary
                        )
                        Text(
                            text = card.evaluationMetric,
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = ScienceEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = AslenThemeTokens.semantic.scrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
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
                    color = taskColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, taskColor.copy(alpha = 0.38f))
                ) {
                    Text(
                        text = card.taskType,
                        style = MaterialTheme.typography.labelSmall,
                        color = taskColor,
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
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CodeCanvasBg,
                border = BorderStroke(1.dp, HairlineBorderStrong)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "HEDEF DEĞİŞKEN (TARGET)",
                        style = MaterialTheme.typography.labelSmall,
                        color = KaggleIceBlue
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
                                color = Color.White.copy(alpha = 0.06f),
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
                    accentColor = ScienceEmerald,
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
            isCompleted -> ScienceEmerald
            isActive -> KaggleIceBlue
            index < 2 -> KaggleIceBlue.copy(alpha = 0.65f)
            else -> ScienceEmerald.copy(alpha = 0.65f)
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
                            isCompleted -> ScienceEmerald
                            isActive -> KaggleIceBlue.copy(alpha = 0.22f)
                            else -> nodeAccent.copy(alpha = 0.12f)
                        }
                    )
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isCompleted) ScienceEmerald else nodeAccent.copy(alpha = if (isActive) 0.9f else 0.42f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onSelectStep),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Tamamlandı",
                        tint = Color(0xFF042419),
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = nodeAccent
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
                            Brush.verticalGradient(
                                colors = listOf(
                                    if (isCompleted) ScienceEmerald.copy(alpha = 0.65f) else nodeAccent.copy(alpha = 0.42f),
                                    if (index == 1) ScienceEmerald.copy(alpha = 0.45f) else nodeAccent.copy(alpha = 0.20f)
                                )
                            )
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
                        color = nodeAccent
                    )
                    if (isCompleted) {
                        Text(
                            text = "Tamamlandı",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = ScienceEmerald
                        )
                    } else if (isActive) {
                        Text(
                            text = "Aktif",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = KaggleIceBlue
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
                                tint = nodeAccent,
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
                        text = if (isLast) "Aşamayı Tamamla" else "Aşamayı Tamamla / Sonraki Aşamaya Geç →",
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
        targetValue = if (copied) ScienceEmerald.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
        animationSpec = tween(200),
        label = "copy_bg"
    )
    val copyBorder by animateColorAsState(
        targetValue = if (copied) ScienceEmerald.copy(alpha = 0.5f) else HairlineBorderStrong,
        animationSpec = tween(200),
        label = "copy_border"
    )
    val copyTint by animateColorAsState(
        targetValue = if (copied) ScienceEmerald else TextPrimary,
        animationSpec = tween(200),
        label = "copy_tint"
    )

    val outerShape = RoundedCornerShape(20.dp)
    val codeRimBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.26f),
                0.48f to Color.White.copy(alpha = 0.08f),
                1.0f to Color.Black.copy(alpha = 0.50f)
            )
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = outerShape,
                ambientColor = Color.Black,
                spotColor = Color(0xCC000000),
                clip = false
            )
            .clip(outerShape)
            .background(CodeCanvasBg)
            .border(1.5.dp, codeRimBrush, outerShape)
    ) {
        // Editor Header Bar (#161822)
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
                // Subtle traffic-light terminal dots
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MythCoral.copy(alpha = 0.72f))
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(WarningAmber.copy(alpha = 0.72f))
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ScienceEmerald.copy(alpha = 0.72f))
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
                        color = KaggleIceBlue.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, KaggleIceBlue.copy(alpha = 0.35f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = KaggleIceBlue,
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
                    tint = KaggleIceBlue.copy(alpha = 0.85f),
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
                color = Color(0xFF52525B),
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
        lower.contains("regres") || lower.contains("tahmin") -> ScienceEmerald
        lower.contains("küme") || lower.contains("cluster") || lower.contains("anomali") -> WarningAmber
        else -> KaggleIceBlue
    }
}

/**
 * Single-pass lightweight Python syntax highlighter producing an [AnnotatedString]
 * tailored for the Obsidian code canvas:
 * - Keywords in Ice Blue (`#38BDF8`)
 * - Strings in Emerald (`#10B981`)
 * - Comments in muted gray (`#71717A`)
 * - Numeric literals in Amber (`#F59E0B`)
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
            addStyle(SpanStyle(color = WarningAmber), start, i)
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
