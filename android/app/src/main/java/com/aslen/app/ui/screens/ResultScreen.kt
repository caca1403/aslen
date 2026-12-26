package com.aslen.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.QuestionItem
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AmbientGlowBackdrop
import com.aslen.app.ui.components.AslenIconPillButton
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenStepRow
import com.aslen.app.ui.components.AslenVerdictCard
import com.aslen.app.ui.components.EditorialCard
import com.aslen.app.ui.components.FloatingGlassTtsBar
import com.aslen.app.ui.components.HandFanned3DDeck
import com.aslen.app.ui.components.InteractivePinnedPhoto
import com.aslen.app.ui.components.KaggleWorkbenchSection
import com.aslen.app.ui.components.PosterPreviewBottomSheet
import com.aslen.app.ui.components.ProfilePillSelector
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.VerificationConfidenceBar
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.MythCoral
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.WarningAmber
import com.aslen.app.ui.theme.parseHexColorSafe
import com.aslen.app.ui.theme.tabular
import kotlinx.coroutines.launch
import java.io.File

private data class ResultTabSpec(
    val id: Int,
    val label: String,
    val weight: Float,
    val isKaggle: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    result: AnalysisResult,
    bitmap: Bitmap?,
    activeProfile: UserProfile,
    isSpeaking: Boolean,
    onBack: () -> Unit,
    onSelectProfile: (UserProfile) -> Unit,
    onToggleSpeak: () -> Unit,
    onGeneratePosterFile: suspend () -> File?,
    onSharePosterFile: (File) -> Unit,
    onExportKaggleZip: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var selectedPinId by remember(result.id) { mutableStateOf(result.vision.pins.firstOrNull()?.id) }
    var activeModuleTab by remember(result.id) { mutableIntStateOf(0) }
    var selectedMlProjectIndex by remember(result.id) { mutableIntStateOf(0) }
    var showPosterSheet by remember { mutableStateOf(false) }
    var isGeneratingPoster by remember { mutableStateOf(false) }
    var posterFile by remember(result.id) { mutableStateOf<File?>(null) }

    LaunchedEffect(activeProfile) {
        activeModuleTab = 0
    }

    val isChild = activeProfile == UserProfile.CHILD
    val isElder = activeProfile == UserProfile.ELDER_60
    val showKaggle = activeProfile == UserProfile.QUICK_20S || activeProfile == UserProfile.DEEP_SCIENCE

    val visibleTabs = remember(activeProfile) {
        when (activeProfile) {
            UserProfile.CHILD -> listOf(
                ResultTabSpec(id = 0, label = "Merak Ettim", weight = 1f),
                ResultTabSpec(id = 1, label = "Ne Yapalım?", weight = 1f)
            )
            UserProfile.ELDER_60 -> listOf(
                ResultTabSpec(id = 0, label = "Nedir?", weight = 0.95f),
                ResultTabSpec(id = 1, label = "Ne Yapmalı?", weight = 1.15f),
                ResultTabSpec(id = 2, label = "Doğru mu?", weight = 1.05f)
            )
            UserProfile.QUICK_20S, UserProfile.DEEP_SCIENCE -> listOf(
                ResultTabSpec(id = 0, label = "Neden?", weight = 0.90f),
                ResultTabSpec(id = 1, label = "Çözüm", weight = 0.88f),
                ResultTabSpec(id = 2, label = "Hurafe", weight = 0.88f),
                ResultTabSpec(id = 3, label = "Veri & Kaggle", weight = 1.48f, isKaggle = true)
            )
        }
    }
    val effectiveTab = if (visibleTabs.any { it.id == activeModuleTab }) activeModuleTab else 0

    val density = LocalDensity.current
    val floatingHeaderOffsetPx = WindowInsets.statusBars.getTop(density) +
        with(density) { 72.dp.roundToPx() }

    val dominantColor = remember(result.vision.dominantHex) {
        parseHexColorSafe(result.vision.dominantHex, fallback = ScienceEmerald)
    }
    val secondaryColor = remember(result.vision.secondaryHex) {
        parseHexColorSafe(result.vision.secondaryHex, fallback = WarningAmber)
    }

    val confidencePercent = remember(result.mythCheck, result.vision.pins) {
        val base = when (result.mythCheck.verdict) {
            MythVerdict.TRUE -> 88
            MythVerdict.PARTIAL -> 68
            MythVerdict.MYTH -> 86
            MythVerdict.INFO -> 82
        }
        val sourceBonus = (result.mythCheck.sources.size * 2).coerceAtMost(8)
        val pinConfidenceBoost = result.vision.pins.firstOrNull()?.confidence?.let {
            if (it > 0.8f) 3 else 0
        } ?: 0
        (base + sourceBonus + pinConfidenceBoost).coerceIn(55, 97)
    }

    val adaptiveSummary = result.profileAdaptiveSummary[activeProfile.name]
        ?: result.oneLineSummary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // 1) Subtle 14% Ambient Radial Glow letting the live Volumetric3DStage breathe behind cards
        AmbientGlowBackdrop(
            dominantHex = result.vision.dominantHex,
            modifier = Modifier.alpha(0.14f)
        )

        // 2) Scrollable Bento Editorial Content
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Clearance for floating translucent header (statusBarsPadding + 64dp)
            item {
                Spacer(
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(64.dp)
                )
            }

            // Inline Profile Pill Selector (updates tone & font scale live)
            item {
                ProfilePillSelector(
                    activeProfile = activeProfile,
                    onSelect = onSelectProfile,
                    contentPadding = PaddingValues(horizontal = AslenSpacing.screenHorizontal),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 1. Hero Full-Bleed Photo Card / Text-only Editorial Hero
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AslenSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (bitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .spatialDepthRim(
                                    cornerRadius = 24.dp,
                                    rotationX = 1.4f,
                                    topHighlightAlpha = 0.24f
                                )
                                .clip(RoundedCornerShape(24.dp))
                        ) {
                            InteractivePinnedPhoto(
                                bitmap = bitmap,
                                pins = result.vision.pins,
                                selectedPinId = selectedPinId,
                                onSelectPin = { selectedPinId = it.id },
                                height = 272.dp
                            )
                            if (!isChild) {
                                VerdictPill(
                                    verdict = result.mythCheck.verdict,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                )
                            }
                        }
                    }

                    EditorialCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .spatialDepthRim(
                                cornerRadius = 22.dp,
                                topHighlightAlpha = 0.20f,
                                accentTint = if (bitmap == null) dominantColor.copy(alpha = 0.34f) else null
                            ),
                        cornerRadius = 22.dp,
                        borderColor = Color.Transparent,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        if (bitmap == null && !isChild) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VerdictPill(verdict = result.mythCheck.verdict)
                                Text(
                                    text = result.aiEngineLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        Text(
                            text = result.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        AnimatedContent(
                            targetState = adaptiveSummary,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                            label = "adaptive_summary"
                        ) { summaryText ->
                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!isChild) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MetaChip("~${result.estimatedMinutesSaved} dk kazanç")
                                MetaChip("${result.questions.size} soru")
                                if (bitmap != null) {
                                    MetaChip(result.aiEngineLabel)
                                }
                            }
                        }
                    }
                }
            }

            // 2. 2-Column Bento Row: Confidence Score + ML Kit Visual Palette (Hidden for CHILD)
            if (!isChild) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .padding(horizontal = AslenSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left: Hurafe / Doğrulama Güven Skoru
                        EditorialCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .spatialDepthRim(
                                    cornerRadius = 22.dp,
                                    rotationY = 2.4f,
                                    topHighlightAlpha = 0.20f
                                ),
                            cornerRadius = 22.dp,
                            borderColor = Color.Transparent,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            VerificationConfidenceBar(
                                verdict = result.mythCheck.verdict,
                                confidencePercent = confidencePercent
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = result.mythCheck.verdict.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = result.mythCheck.claim.ifBlank {
                                    "Kaynaklarla çapraz kontrol edildi."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Right: ML Kit Renk Paleti & Görsel Bulgu
                        EditorialCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .spatialDepthRim(
                                    cornerRadius = 22.dp,
                                    rotationY = -2.4f,
                                    topHighlightAlpha = 0.20f
                                ),
                            cornerRadius = 22.dp,
                            borderColor = Color.Transparent,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = "GÖRSEL BULGU",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(dominantColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(secondaryColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                )
                                Text(
                                    text = result.vision.dominantHex.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "%${result.vision.brightnessScore}",
                                        style = MaterialTheme.typography.titleMedium.tabular(),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "IŞIK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${result.vision.labels.size}",
                                        style = MaterialTheme.typography.titleMedium.tabular(),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "ETİKET",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2.5) 1-Tap Ice Blue Discovery Strip for Data Science & Kaggle Studio (QUICK_20S & DEEP_SCIENCE only)
            if (showKaggle) {
                item {
                    AnimatedVisibility(
                        visible = effectiveTab != 3,
                        enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                    ) {
                        val studioSubtitle = result.kaggleInsight?.let { insight ->
                            "${insight.domain} · %${insight.percentile} persentil · Kod + .ipynb ZIP"
                        } ?: "Notebook (.ipynb), CSV ve dataset metadata tek tıkla hazır"

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AslenSpacing.screenHorizontal)
                                .spatialDepthRim(
                                    cornerRadius = 18.dp,
                                    rotationX = 1.2f,
                                    topHighlightAlpha = 0.24f,
                                    accentTint = KaggleIceBlue.copy(alpha = 0.44f)
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .pressScaleHaptic {
                                    activeModuleTab = 3
                                    scope.launch {
                                        listState.animateScrollToItem(
                                            index = 5,
                                            scrollOffset = -floatingHeaderOffsetPx
                                        )
                                    }
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = KaggleIceBlue.copy(alpha = 0.11f),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(KaggleIceBlue.copy(alpha = 0.18f))
                                        .border(1.dp, KaggleIceBlue.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DataObject,
                                        contentDescription = null,
                                        tint = KaggleIceBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "Veri & Kaggle Stüdyosunu Aç",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = KaggleIceBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = studioSubtitle,
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = KaggleIceBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Profile-Appropriate Editorial Pill Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AslenSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    visibleTabs.forEach { tabSpec ->
                        val selected = effectiveTab == tabSpec.id
                        val isKaggleTab = tabSpec.isKaggle

                        val bg by animateColorAsState(
                            targetValue = when {
                                selected && isKaggleTab -> KaggleIceBlue.copy(alpha = 0.16f)
                                selected -> MaterialTheme.colorScheme.surfaceContainerHigh
                                else -> Color.Transparent
                            },
                            animationSpec = tween(200),
                            label = "module_tab_bg"
                        )
                        val border by animateColorAsState(
                            targetValue = when {
                                selected && isKaggleTab -> KaggleIceBlue.copy(alpha = 0.55f)
                                selected -> AslenThemeTokens.semantic.hairlineBorderStrong
                                isKaggleTab -> KaggleIceBlue.copy(alpha = 0.24f)
                                else -> AslenThemeTokens.semantic.hairlineBorder
                            },
                            animationSpec = tween(200),
                            label = "module_tab_border"
                        )
                        val textCol by animateColorAsState(
                            targetValue = when {
                                selected && isKaggleTab -> KaggleIceBlue
                                selected -> MaterialTheme.colorScheme.onSurface
                                isKaggleTab -> KaggleIceBlue.copy(alpha = 0.86f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(200),
                            label = "module_tab_text"
                        )

                        Surface(
                            modifier = Modifier
                                .weight(tabSpec.weight)
                                .clip(RoundedCornerShape(14.dp))
                                .pressScaleHaptic { activeModuleTab = tabSpec.id },
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = BorderStroke(1.dp, border),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tabSpec.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = textCol,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Tab Body with spring AnimatedContent
            item {
                AnimatedContent(
                    targetState = effectiveTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AslenSpacing.screenHorizontal),
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        val springSpec = spring<IntOffset>(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        (slideInHorizontally(springSpec) { it / 6 * dir } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(springSpec) { -it / 6 * dir } + fadeOut(tween(140)))
                    },
                    label = "result_module_content"
                ) { tab ->
                    when (tab) {
                        0 -> WhyQuestionsDeckModule(
                            resultId = result.id,
                            questions = result.questions,
                            isElder = isElder,
                            showMlProjectButton = showKaggle,
                            onStartMlProject = { qIndex ->
                                selectedMlProjectIndex = qIndex
                                activeModuleTab = 3
                                scope.launch {
                                    listState.animateScrollToItem(
                                        index = 5,
                                        scrollOffset = -floatingHeaderOffsetPx
                                    )
                                }
                            }
                        )
                        1 -> ActionPlanModule(
                            result = result,
                            isElder = isElder
                        )
                        2 -> MythAndSourcesModule(
                            result = result,
                            confidencePercent = confidencePercent
                        )
                        else -> KaggleStudioTabModule(
                            result = result,
                            initialMlIndex = selectedMlProjectIndex,
                            onExportKaggleZip = onExportKaggleZip
                        )
                    }
                }
            }

            // Navigation bar breathing room below FloatingGlassTtsBar
            item {
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }

        // 3) Minimal Translucent Floating Top Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.95f),
                            ObsidianBg.copy(alpha = 0.75f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AslenIconPillButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri",
                    label = "Geri",
                    containerColor = AslenThemeTokens.semantic.glassSurface,
                    borderColor = AslenThemeTokens.semantic.hairlineBorderStrong,
                    onClick = onBack
                )

                AslenIconPillButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "1080×1350 Poster önizle ve paylaş",
                    label = "Poster",
                    tint = ScienceEmerald,
                    containerColor = AslenThemeTokens.semantic.glassSurface,
                    borderColor = ScienceEmerald.copy(alpha = 0.36f),
                    onClick = {
                        showPosterSheet = true
                        isGeneratingPoster = true
                        posterFile = null
                        scope.launch {
                            posterFile = onGeneratePosterFile()
                            isGeneratingPoster = false
                        }
                    }
                )
            }
        }

        // 4) Pinned Bottom Floating Glass TTS Mini-Player
        FloatingGlassTtsBar(
            title = result.title,
            isSpeaking = isSpeaking,
            profile = activeProfile,
            onToggleSpeak = onToggleSpeak,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = AslenSpacing.screenHorizontal, vertical = 12.dp)
        )
    }

    // 5) Live 1080×1350 Poster Preview ModalBottomSheet
    if (showPosterSheet) {
        PosterPreviewBottomSheet(
            posterFile = posterFile,
            isGenerating = isGeneratingPoster,
            onDismiss = { showPosterSheet = false },
            onShare = { file ->
                showPosterSheet = false
                onSharePosterFile(file)
            }
        )
    }
}

@Composable
private fun WhyQuestionsDeckModule(
    resultId: String,
    questions: List<QuestionItem>,
    isElder: Boolean,
    showMlProjectButton: Boolean,
    onStartMlProject: (Int) -> Unit
) {
    val depthByQuestion = remember(resultId) { mutableStateMapOf<String, Int>() }

    if (questions.isEmpty()) {
        EditorialCard(
            modifier = Modifier
                .fillMaxWidth()
                .spatialDepthRim(cornerRadius = 22.dp, topHighlightAlpha = 0.20f),
            cornerRadius = 22.dp,
            borderColor = Color.Transparent,
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = "MERAK SORULARI",
                style = MaterialTheme.typography.labelSmall,
                color = ScienceEmerald
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Bu inceleme için ek merak sorusu oluşturulmadı.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        HandFanned3DDeck(
            items = questions,
            modifier = Modifier.fillMaxWidth(),
            cardHeight = 396.dp,
            onCardSelected = { q ->
                val current = depthByQuestion[q.question] ?: 0
                depthByQuestion[q.question] = (current + 1) % 3
            }
        ) { q, isFront, dragProgress ->
            val qIndex = remember(questions, q.question) {
                questions.indexOfFirst { it.question == q.question }.coerceAtLeast(0)
            }
            val selectedDepth = depthByQuestion[q.question] ?: 0

            Question3DDeckCardFace(
                q = q,
                index = qIndex,
                totalCount = questions.size,
                selectedDepth = selectedDepth,
                isFront = isFront,
                dragProgress = dragProgress,
                isElder = isElder,
                showMlProjectButton = showMlProjectButton,
                onSelectDepth = { newDepth -> depthByQuestion[q.question] = newDepth },
                onStartMlProject = { onStartMlProject(qIndex) }
            )
        }
    }
}

@Composable
private fun Question3DDeckCardFace(
    q: QuestionItem,
    index: Int,
    totalCount: Int,
    selectedDepth: Int,
    isFront: Boolean,
    dragProgress: Float,
    isElder: Boolean,
    showMlProjectButton: Boolean,
    onSelectDepth: (Int) -> Unit,
    onStartMlProject: () -> Unit
) {
    val depths = listOf("30 sn", "Orta", "Derin")
    val cardShape = RoundedCornerShape(24.dp)
    val indexLabel = "${(index + 1).toString().padStart(2, '0')}/${totalCount.coerceAtLeast(1).toString().padStart(2, '0')}"
    val rimBrush = if (isFront) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.28f + dragProgress * 0.16f).coerceAtMost(0.46f)),
                ScienceEmerald.copy(alpha = (0.36f + dragProgress * 0.22f).coerceAtMost(0.60f)),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.04f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(cardShape)
            .background(SurfaceCard)
            .border(1.dp, rimBrush, cardShape)
    ) {
        // Subtle editorial top emerald tint for active card depth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ScienceEmerald.copy(alpha = if (isFront) 0.14f else 0.04f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            // Top Meta Row: Card index + inline depth hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = ScienceEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ScienceEmerald.copy(alpha = 0.34f))
                ) {
                    Text(
                        text = indexLabel,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = ScienceEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Inline 30 sn · Orta · Derin depth pill switcher
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, AslenThemeTokens.semantic.hairlineBorder, CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    depths.forEachIndexed { idx, label ->
                        val selected = selectedDepth == idx
                        val bg by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            animationSpec = tween(180),
                            label = "card_depth_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(180),
                            label = "card_depth_fg"
                        )
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScaleHaptic { onSelectDepth(idx) },
                            shape = CircleShape,
                            color = bg,
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Bold question title
            Text(
                text = q.question,
                style = if (isElder) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            // Concise readable answer (scrollable for deep answers)
            val answer = when (selectedDepth) {
                0 -> q.shortAnswer30s
                1 -> q.mediumAnswer
                else -> q.deepAnswer
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = answer,
                    transitionSpec = {
                        val bounce = spring<Float>(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        (fadeIn(tween(200)) + scaleIn(initialScale = 0.98f, animationSpec = bounce)) togetherWith
                            fadeOut(tween(140))
                    },
                    label = "deck_depth_answer"
                ) { text ->
                    Text(
                        text = text,
                        style = if (isElder) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                    )
                }
            }

            // Compact "Ya Olmasaydı?" callout box
            if (q.whatIfNot.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ScienceEmerald.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, ScienceEmerald.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = ScienceEmerald,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "YA OLMASAYDI?",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = ScienceEmerald
                            )
                            Text(
                                text = q.whatIfNot,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 1-tap ML Project launcher jumping straight to Veri & Kaggle tab (QUICK_20S & DEEP_SCIENCE only)
            if (showMlProjectButton) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .pressScaleHaptic(onClick = onStartMlProject),
                    shape = RoundedCornerShape(13.dp),
                    color = KaggleIceBlue.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, KaggleIceBlue.copy(alpha = 0.38f)),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DataObject,
                                contentDescription = null,
                                tint = KaggleIceBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Bu Sorudan ML Projesi Başlat",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = KaggleIceBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = KaggleIceBlue,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPlanModule(
    result: AnalysisResult,
    isElder: Boolean
) {
    val urgencyColor = when {
        result.solution.urgency.contains("Acil", ignoreCase = true) ||
            result.solution.urgency.contains("Yüksek", ignoreCase = true) -> MythCoral
        result.solution.urgency.contains("Orta", ignoreCase = true) ||
            result.solution.urgency.contains("Dikkat", ignoreCase = true) -> WarningAmber
        else -> ScienceEmerald
    }

    EditorialCard(
        modifier = Modifier
            .fillMaxWidth()
            .spatialDepthRim(
                cornerRadius = 22.dp,
                topHighlightAlpha = 0.20f,
                accentTint = urgencyColor.copy(alpha = 0.30f)
            ),
        cornerRadius = 22.dp,
        borderColor = Color.Transparent,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "3 Pratik Adım",
                style = if (isElder) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = CircleShape,
                color = urgencyColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, urgencyColor.copy(alpha = 0.35f))
            ) {
                Text(
                    text = result.solution.urgency,
                    style = MaterialTheme.typography.labelSmall,
                    color = urgencyColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (result.solution.steps.isEmpty()) {
            Text(
                text = "Bu konuda acil bir aksiyon adımı gerekmiyor.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                result.solution.steps.forEachIndexed { idx, step ->
                    AslenStepRow(
                        number = idx + 1,
                        text = step,
                        large = isElder
                    )
                }
            }
        }

        if (result.solution.avoidMistake.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MythCoral.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MythCoral.copy(alpha = 0.32f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MythCoral,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "BUNDAN KAÇIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MythCoral
                        )
                        Text(
                            text = result.solution.avoidMistake,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MythAndSourcesModule(
    result: AnalysisResult,
    confidencePercent: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AslenVerdictCard(
            verdict = result.mythCheck.verdict,
            claim = result.mythCheck.claim,
            explanation = result.mythCheck.explanation,
            sources = emptyList()
        )

        EditorialCard(
            modifier = Modifier
                .fillMaxWidth()
                .spatialDepthRim(cornerRadius = 22.dp, topHighlightAlpha = 0.20f),
            cornerRadius = 22.dp,
            borderColor = Color.Transparent,
            contentPadding = PaddingValues(16.dp)
        ) {
            VerificationConfidenceBar(
                verdict = result.mythCheck.verdict,
                confidencePercent = confidencePercent
            )
        }

        if (result.mythCheck.sources.isNotEmpty()) {
            EditorialCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .spatialDepthRim(cornerRadius = 22.dp, topHighlightAlpha = 0.20f),
                cornerRadius = 22.dp,
                borderColor = Color.Transparent,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "DOĞRULANMIŞ KAYNAKLAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    result.mythCheck.sources.forEach { src ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
                        ) {
                            Text(
                                text = src,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (result.vision.labels.isNotEmpty() || result.vision.ocrText.isNotBlank()) {
            EditorialCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .spatialDepthRim(cornerRadius = 22.dp, topHighlightAlpha = 0.20f),
                cornerRadius = 22.dp,
                borderColor = Color.Transparent,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "ML KİT GÖRSEL & METİN OKUMA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (result.vision.colorNote.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = result.vision.colorNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (result.vision.labels.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        result.vision.labels.forEach { label ->
                            MetaChip(label)
                        }
                    }
                }
                if (result.vision.ocrText.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = AslenThemeTokens.semantic.codeSurface,
                        border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
                    ) {
                        Text(
                            text = result.vision.ocrText.take(280),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            color = AslenThemeTokens.semantic.onCodeSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KaggleStudioTabModule(
    result: AnalysisResult,
    initialMlIndex: Int,
    onExportKaggleZip: () -> Unit
) {
    val insight = result.kaggleInsight
    if (insight != null) {
        val safeMlIndex = if (insight.mlCards.isNotEmpty()) {
            initialMlIndex.coerceAtLeast(0) % insight.mlCards.size
        } else {
            0
        }
        KaggleWorkbenchSection(
            insight = insight,
            onExportKaggleZip = onExportKaggleZip,
            initialMlIndex = safeMlIndex,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        EditorialCard(
            modifier = Modifier
                .fillMaxWidth()
                .spatialDepthRim(
                    cornerRadius = 22.dp,
                    topHighlightAlpha = 0.22f,
                    accentTint = KaggleIceBlue.copy(alpha = 0.36f)
                ),
            cornerRadius = 22.dp,
            borderColor = Color.Transparent,
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = "KAGGLE VERİ & NOTEBOOK STÜDYOSU",
                style = MaterialTheme.typography.labelSmall,
                color = KaggleIceBlue
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Bu inceleme için özel dağılım verisi bulunamadı; yine de tüm analiz hafızanı .ipynb + CSV ZIP paketi olarak dışa aktarabilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            AslenPrimaryButton(
                text = "Kaggle ZIP + Notebook İndir",
                icon = Icons.Rounded.Download,
                fullWidth = true,
                onClick = onExportKaggleZip
            )
        }
    }
}

@Composable
private fun MetaChip(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun Modifier.spatialDepthRim(
    cornerRadius: Dp = 22.dp,
    rotationX: Float = 0f,
    rotationY: Float = 0f,
    topHighlightAlpha: Float = 0.22f,
    accentTint: Color? = null
): Modifier = this
    .graphicsLayer {
        cameraDistance = 14f * density
        this.rotationX = rotationX
        this.rotationY = rotationY
    }
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = topHighlightAlpha),
                accentTint ?: Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.02f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )
