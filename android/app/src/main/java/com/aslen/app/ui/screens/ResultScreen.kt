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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.QuestionItem
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenStepRow
import com.aslen.app.ui.components.AslenVerdictCard
import com.aslen.app.ui.components.EditorialCard
import com.aslen.app.ui.components.FloatingGlassTtsBar
import com.aslen.app.ui.components.InteractivePinnedPhoto
import com.aslen.app.ui.components.KaggleWorkbenchSection
import com.aslen.app.ui.components.PosterPreviewBottomSheet
import com.aslen.app.ui.components.TubikCircleIconButton
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.VerificationConfidenceBar
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.WarningAmber
import com.aslen.app.ui.theme.parseHexColorSafe
import com.aslen.app.ui.theme.tabular
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private data class ResultViewTab(
    val id: Int,
    val label: String,
    val weight: Float,
    val isKaggle: Boolean = false
)

@Suppress("UNUSED_PARAMETER")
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
                ResultViewTab(id = 0, label = "Analiz", weight = 1f),
                ResultViewTab(id = 1, label = "Ne Yapalım?", weight = 1f)
            )
            UserProfile.ELDER_60 -> listOf(
                ResultViewTab(id = 0, label = "Analiz", weight = 0.95f),
                ResultViewTab(id = 1, label = "Çözüm", weight = 1.0f),
                ResultViewTab(id = 2, label = "Doğru mu?", weight = 1.05f)
            )
            UserProfile.QUICK_20S, UserProfile.DEEP_SCIENCE -> listOf(
                ResultViewTab(id = 0, label = "Analiz", weight = 0.85f),
                ResultViewTab(id = 1, label = "Çözüm", weight = 0.85f),
                ResultViewTab(id = 2, label = "Hurafe", weight = 0.85f),
                ResultViewTab(id = 3, label = "Kaggle Verisi", weight = 1.30f, isKaggle = true)
            )
        }
    }
    val effectiveTab = if (visibleTabs.any { it.id == activeModuleTab }) activeModuleTab else 0

    val density = LocalDensity.current
    val floatingHeaderOffsetPx = WindowInsets.statusBars.getTop(density) +
        with(density) { 68.dp.roundToPx() }

    val dominantColor = remember(result.vision.dominantHex) {
        parseHexColorSafe(result.vision.dominantHex, fallback = TubikSage)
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
            .background(ObsidianBg)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Clearance for floating top header
            item {
                Spacer(
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(66.dp)
                )
            }

            // Modular Age-Adaptive View Pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AslenSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleTabs.forEach { tabSpec ->
                        val selected = effectiveTab == tabSpec.id
                        val bg by animateColorAsState(
                            targetValue = when {
                                selected && tabSpec.isKaggle -> TubikPeriwinkle
                                selected -> TubikIceBlue
                                else -> SurfaceCard
                            },
                            animationSpec = tween(200),
                            label = "tubik_result_tab_bg"
                        )
                        val border by animateColorAsState(
                            targetValue = when {
                                selected && tabSpec.isKaggle -> TubikPeriwinkle
                                selected -> TubikIceBlue
                                else -> Color.White.copy(alpha = 0.08f)
                            },
                            animationSpec = tween(200),
                            label = "tubik_result_tab_border"
                        )
                        val textCol by animateColorAsState(
                            targetValue = when {
                                selected && tabSpec.isKaggle -> Color.White
                                selected -> TubikInk
                                tabSpec.isKaggle -> TubikIceBlue
                                else -> Color(0xFFA1A1AA)
                            },
                            animationSpec = tween(200),
                            label = "tubik_result_tab_text"
                        )

                        Surface(
                            modifier = Modifier
                                .weight(tabSpec.weight)
                                .clip(CircleShape)
                                .pressScaleHaptic { activeModuleTab = tabSpec.id },
                            shape = CircleShape,
                            color = bg,
                            border = BorderStroke(1.dp, border),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tabSpec.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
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

            // Active View Body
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
                    label = "tubik_result_view_body"
                ) { tab ->
                    when (tab) {
                        0 -> MainAnalysisView(
                            result = result,
                            bitmap = bitmap,
                            selectedPinId = selectedPinId,
                            onSelectPin = { selectedPinId = it },
                            adaptiveSummary = adaptiveSummary,
                            dominantColor = dominantColor,
                            isChild = isChild,
                            isElder = isElder,
                            isSpeaking = isSpeaking,
                            showKaggle = showKaggle,
                            onToggleSpeak = onToggleSpeak,
                            onGoToActionSteps = { activeModuleTab = 1 },
                            onJumpToKaggleForQuestion = { qIndex ->
                                selectedMlProjectIndex = qIndex
                                activeModuleTab = 3
                                scope.launch {
                                    listState.animateScrollToItem(
                                        index = 1,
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
                            bitmap = bitmap,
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

        // Top Floating Header with Dark Gradient Scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.96f),
                            ObsidianBg.copy(alpha = 0.78f),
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
                TubikCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri",
                    onClick = onBack,
                    filledWhite = false
                )

                AnimatedContent(
                    targetState = if (effectiveTab == 3) "KAGGLE VERİLERİ" else "ANALİZ",
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "tubik_result_header_title"
                ) { headerTitle ->
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.8.sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }

                TubikCircleIconButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "1080×1350 Poster önizle ve paylaş",
                    onClick = {
                        showPosterSheet = true
                        isGeneratingPoster = true
                        posterFile = null
                        scope.launch {
                            posterFile = onGeneratePosterFile()
                            isGeneratingPoster = false
                        }
                    },
                    filledWhite = true
                )
            }
        }

        // Pinned Bottom Floating Glass TTS Mini-Player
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MainAnalysisView(
    result: AnalysisResult,
    bitmap: Bitmap?,
    selectedPinId: Int?,
    onSelectPin: (Int) -> Unit,
    adaptiveSummary: String,
    dominantColor: Color,
    isChild: Boolean,
    isElder: Boolean,
    isSpeaking: Boolean,
    showKaggle: Boolean,
    onToggleSpeak: () -> Unit,
    onGoToActionSteps: () -> Unit,
    onJumpToKaggleForQuestion: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1) Rounded 24dp Photo Card with Pure White Bottom Pill Badge
        if (bitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp))
            ) {
                InteractivePinnedPhoto(
                    bitmap = bitmap,
                    pins = result.vision.pins,
                    selectedPinId = selectedPinId,
                    onSelectPin = { onSelectPin(it.id) },
                    height = 268.dp
                )
                if (!isChild) {
                    VerdictPill(
                        verdict = result.mythCheck.verdict,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                    )
                }
                // Pure White Bottom Pill Badge showing result.title.uppercase()
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = result.title.uppercase(Locale("tr", "TR")),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = TubikInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // 2) #222224 AI Özet Kartı
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (bitmap == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isChild) {
                            VerdictPill(verdict = result.mythCheck.verdict)
                        }
                        Text(
                            text = result.aiEngineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA1A1AA)
                        )
                    }
                    Text(
                        text = result.title.uppercase(Locale("tr", "TR")),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.2).sp
                        ),
                        color = Color.White
                    )
                }

                AnimatedContent(
                    targetState = adaptiveSummary,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                    label = "tubik_adaptive_summary"
                ) { summaryText ->
                    Text(
                        text = summaryText,
                        style = if (isElder) {
                            MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)
                        } else {
                            MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp)
                        },
                        color = Color(0xFFF4F4F5)
                    )
                }

                // Dark Inline Highlight Pills
                if (!isChild) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DarkHighlightPill("~${result.estimatedMinutesSaved} dk kazanç")
                        DarkHighlightPill("${result.questions.size} Açı")
                        DarkHighlightPill(result.aiEngineLabel)
                        if (bitmap != null) {
                            Surface(
                                shape = CircleShape,
                                color = ObsidianBg,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dominantColor)
                                    )
                                    Text(
                                        text = "%${result.vision.brightnessScore} Işık",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = Color(0xFFD4D4D8)
                                    )
                                }
                            }
                        }
                    }
                }

                // Side-by-side Quick Action Pills: TubikIceBlue "Sesli Dinle"/"Durdur" + TubikSage "Ne Yapmalıyım?"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onToggleSpeak),
                        shape = CircleShape,
                        color = TubikIceBlue,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = TubikInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = if (isSpeaking) "Durdur" else "Sesli Dinle",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TubikInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onGoToActionSteps),
                        shape = CircleShape,
                        color = TubikSage,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isChild) "Ne Yapalım?" else "Ne Yapmalıyım?",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TubikInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = TubikInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3) TubikPeriwinkle (#6A70FA) Container holding 3 Overlapping Stacked Folder Cards
        TubikStackedQuestionsModule(
            resultId = result.id,
            questions = result.questions,
            isElder = isElder,
            showKaggleJump = showKaggle,
            onJumpToKaggle = onJumpToKaggleForQuestion
        )
    }
}

@Composable
private fun TubikStackedQuestionsModule(
    resultId: String,
    questions: List<QuestionItem>,
    isElder: Boolean,
    showKaggleJump: Boolean,
    onJumpToKaggle: (Int) -> Unit
) {
    if (questions.isEmpty()) return

    val folderQuestions = remember(questions) { questions.take(3) }
    var expandedIndex by remember(resultId) { mutableIntStateOf(0) }
    val depthByIndex = remember(resultId) { mutableStateMapOf<Int, Int>() }

    val folderSpecs = listOf(
        Triple(TubikCoral, Color.White, false),
        Triple(TubikInk, Color.White, false),
        Triple(TubikYellow, TubikInk, true)
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = TubikPeriwinkle,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "ÇOK AÇILI ANALİZ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = Color.White.copy(alpha = 0.80f)
                )
                Text(
                    text = "${folderQuestions.size} FARKLI AÇIDAN İNCELE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.3.sp
                    ),
                    color = Color.White
                )
            }

            // 3 Overlapping Stacked Folder Cards
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    folderQuestions.forEachIndexed { idx, q ->
                        val (bgColor, fgColor, showArrowCircle) = folderSpecs[idx % folderSpecs.size]
                        val isSelected = expandedIndex == idx
                        val topOverlap = if (idx == 0) 0.dp else (-12).dp
                        val numberTag = "0${idx + 1}"

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = topOverlap)
                                .clip(RoundedCornerShape(22.dp))
                                .pressScaleHaptic {
                                    expandedIndex = if (expandedIndex == idx) -1 else idx
                                },
                            shape = RoundedCornerShape(22.dp),
                            color = bgColor,
                            border = if (isSelected) {
                                BorderStroke(2.dp, Color.White.copy(alpha = 0.88f))
                            } else {
                                BorderStroke(1.dp, Color.Black.copy(alpha = 0.14f))
                            },
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 18.dp,
                                        end = 14.dp,
                                        top = 16.dp,
                                        bottom = if (idx < folderQuestions.lastIndex) 24.dp else 16.dp
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$numberTag · ${q.question}",
                                    style = if (isElder) {
                                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    } else {
                                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    },
                                    color = fgColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                if (showArrowCircle) {
                                    Spacer(Modifier.width(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(TubikInk),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "Açıyı aç",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Expanded 3-Depth Answer Panel right below the stacked folders
            AnimatedVisibility(
                visible = expandedIndex in folderQuestions.indices,
                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
            ) {
                if (expandedIndex in folderQuestions.indices) {
                    val activeQ = folderQuestions[expandedIndex]
                    val selectedDepth = depthByIndex[expandedIndex] ?: 0
                    val depths = listOf("30 sn", "Orta", "Derin")
                    val answerText = when (selectedDepth) {
                        0 -> activeQ.shortAnswer30s
                        1 -> activeQ.mediumAnswer
                        else -> activeQ.deepAnswer
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top row: active angle badge + 30 sn · Orta · Derin depth switcher
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AÇI 0${expandedIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = TubikYellow
                                )

                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SurfaceCard)
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    depths.forEachIndexed { dIdx, label ->
                                        val isDepthSelected = selectedDepth == dIdx
                                        val pillBg by animateColorAsState(
                                            targetValue = if (isDepthSelected) TubikIceBlue else Color.Transparent,
                                            animationSpec = tween(180),
                                            label = "folder_depth_bg"
                                        )
                                        val pillFg by animateColorAsState(
                                            targetValue = if (isDepthSelected) TubikInk else Color(0xFFA1A1AA),
                                            animationSpec = tween(180),
                                            label = "folder_depth_fg"
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .pressScaleHaptic { depthByIndex[expandedIndex] = dIdx },
                                            shape = CircleShape,
                                            color = pillBg,
                                            shadowElevation = 0.dp,
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isDepthSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = pillFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = answerText,
                                transitionSpec = {
                                    val bounce = spring<Float>(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.98f, animationSpec = bounce)) togetherWith
                                        fadeOut(tween(120))
                                },
                                label = "folder_depth_answer"
                            ) { text ->
                                Text(
                                    text = text,
                                    style = if (isElder) {
                                        MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp)
                                    } else {
                                        MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp)
                                    },
                                    color = Color(0xFFF4F4F5)
                                )
                            }

                            if (activeQ.whatIfNot.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = TubikSage.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, TubikSage.copy(alpha = 0.32f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = null,
                                            tint = TubikYellow,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(16.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "YA OLMASAYDI?",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.8.sp
                                                ),
                                                color = TubikYellow
                                            )
                                            Text(
                                                text = activeQ.whatIfNot,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFE4E4E7)
                                            )
                                        }
                                    }
                                }
                            }

                            if (showKaggleJump) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .pressScaleHaptic { onJumpToKaggle(expandedIndex) },
                                    shape = CircleShape,
                                    color = TubikIceBlue,
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DataObject,
                                                contentDescription = null,
                                                tint = TubikInk,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = "Bu Sorunun Kaggle Verisine Git →",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = TubikInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkHighlightPill(text: String) {
    Surface(
        shape = CircleShape,
        color = ObsidianBg,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = Color(0xFFD4D4D8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ActionPlanModule(
    result: AnalysisResult,
    isElder: Boolean
) {
    val urgencyColor = when {
        result.solution.urgency.contains("Acil", ignoreCase = true) ||
            result.solution.urgency.contains("Yüksek", ignoreCase = true) -> TubikCoral
        result.solution.urgency.contains("Orta", ignoreCase = true) ||
            result.solution.urgency.contains("Dikkat", ignoreCase = true) -> WarningAmber
        else -> ScienceEmerald
    }

    EditorialCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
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
                fontWeight = FontWeight.Bold,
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
                color = TubikCoral.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, TubikCoral.copy(alpha = 0.32f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = TubikCoral,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "BUNDAN KAÇIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = TubikCoral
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
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            VerificationConfidenceBar(
                verdict = result.mythCheck.verdict,
                confidencePercent = confidencePercent
            )
        }

        if (result.mythCheck.sources.isNotEmpty()) {
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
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
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f))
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
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "GÖRSEL & METİN OKUMA",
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
                            DarkHighlightPill(label)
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
    bitmap: Bitmap?,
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
            bitmap = bitmap,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        EditorialCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = "KAGGLE VERİ & NOTEBOOK STÜDYOSU",
                style = MaterialTheme.typography.labelSmall,
                color = TubikIceBlue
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
