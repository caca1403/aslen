package com.aslen.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.R
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.QuestionItem
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.FloatingGlassTtsBar
import com.aslen.app.ui.components.InteractivePinnedPhoto
import com.aslen.app.ui.components.KaggleWorkbenchSection
import com.aslen.app.ui.components.PosterPreviewBottomSheet
import com.aslen.app.ui.components.TubikAtmosphericBackdrop
import com.aslen.app.ui.components.TubikCircleIconButton
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.components.tubikScrollReveal
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikDisplayFont
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.parseHexColorSafe
import com.aslen.app.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.net.URLEncoder
import java.util.Locale

private data class ResultViewTab(
    val id: Int,
    val label: String,
    val weight: Float,
    val isKaggle: Boolean = false
)

private val LeadingIndexRegex = Regex("^\\s*(?:0?\\d+\\s*[·.:\\-–—]\\s*)+")
private val RedundantAnglePrefixRegex = Regex(
    "^\\s*(?:FİZİK\\s*&\\s*MEKANİZMA|FIZIK\\s*&\\s*MEKANIZMA|DAVRANIŞ\\s*&\\s*PRATİK\\s*ETKİ|DAVRANIS\\s*&\\s*PRATIK\\s*ETKI|VERİ,?\\s*ÇEVRE\\s*&\\s*MODEL|VERI,?\\s*CEVRE\\s*&\\s*MODEL|VERİ\\s*&\\s*MODEL|VERI\\s*&\\s*MODEL|MEKANİZMA|MEKANIZMA|ETKİ|ETKI|DERİN\\s*AÇI|DERIN\\s*ACI|FİZİK|PRATİK\\s*ETKİ|ÇEVRE\\s*&\\s*MODEL|GÜNLÜK\\s*ETKİ|BİLİMSEL\\s*AÇI)\\s*[:\\-·]+\\s*",
    RegexOption.IGNORE_CASE
)

private fun cleanFolderQuestion(raw: String): String {
    var s = raw.trim()
    repeat(3) {
        val strippedIdx = s.replaceFirst(LeadingIndexRegex, "").trim()
        val strippedAngle = strippedIdx.replaceFirst(RedundantAnglePrefixRegex, "").trim()
        if (strippedAngle == s) return@repeat
        s = strippedAngle
    }
    return s.ifBlank { raw.trim() }
}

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
    onExportKaggleZip: () -> Unit,
    ttsSpeedOverride: Float? = null,
    onCycleTtsSpeed: () -> Unit = {},
    onAskFollowUp: (String) -> Unit = {},
    onSendToCompare: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var selectedPinId by remember(result.id) { mutableStateOf(result.vision.pins.firstOrNull()?.id) }
    var activeModuleTab by remember(result.id) { mutableIntStateOf(0) }
    var selectedMlProjectIndex by remember(result.id) { mutableIntStateOf(0) }
    var showPosterSheet by remember { mutableStateOf(false) }
    var showModeSheet by remember { mutableStateOf(false) }
    var isGeneratingPoster by remember { mutableStateOf(false) }
    var posterFile by remember(result.id) { mutableStateOf<File?>(null) }

    LaunchedEffect(activeProfile) {
        if (activeProfile == UserProfile.CHILD && activeModuleTab > 1) {
            activeModuleTab = 0
        } else if (activeProfile == UserProfile.ELDER_60 && activeModuleTab == 3) {
            activeModuleTab = 0
        }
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
                ResultViewTab(id = 1, label = "Çözüm", weight = 0.95f),
                ResultViewTab(id = 2, label = "Doğru mu?", weight = 1.1f)
            )
            UserProfile.QUICK_20S, UserProfile.DEEP_SCIENCE -> listOf(
                ResultViewTab(id = 0, label = "Analiz", weight = 1f),
                ResultViewTab(id = 1, label = "Çözüm", weight = 1f),
                ResultViewTab(id = 2, label = "Hurafe", weight = 1f),
                ResultViewTab(id = 3, label = "Kaggle", weight = 1f, isKaggle = true)
            )
        }
    }
    val effectiveTab = if (visibleTabs.any { it.id == activeModuleTab }) activeModuleTab else 0

    val dominantColor = remember(result.vision.dominantHex) {
        parseHexColorSafe(result.vision.dominantHex, fallback = TubikSage)
    }

    val verdictAccent = remember(result.mythCheck.verdict) {
        when (result.mythCheck.verdict) {
            MythVerdict.MYTH -> TubikCoral
            MythVerdict.TRUE -> TubikSage
            MythVerdict.PARTIAL -> TubikYellow
            MythVerdict.INFO -> TubikIceBlue
        }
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

    val backdropDrawable = when (effectiveTab) {
        0 -> R.drawable.aslen_hero_3d
        1 -> R.drawable.vibe_hero_lens_3d
        2 -> R.drawable.card_myth_3d
        else -> R.drawable.vibe_kaggle_studio_3d
    }
    val backdropBitmap = if (effectiveTab == 0 || effectiveTab == 1) bitmap else null
    val backdropAccent = when (effectiveTab) {
        0 -> dominantColor
        1 -> TubikSage
        2 -> verdictAccent
        else -> TubikPeriwinkle
    }
    val backdropSecondary = when (effectiveTab) {
        0 -> TubikSage
        1 -> TubikYellow
        2 -> TubikPeriwinkle
        else -> TubikCoral
    }
    val backdropAlpha = when (effectiveTab) {
        0 -> if (bitmap != null) 0.40f else 0.44f
        1 -> if (bitmap != null) 0.36f else 0.42f
        2 -> 0.44f
        else -> 0.44f
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Adaptive atmospheric image backdrop per tab and per photo
        TubikAtmosphericBackdrop(
            drawableRes = backdropDrawable,
            accentColor = backdropAccent,
            secondaryAccent = backdropSecondary,
            bitmap = backdropBitmap,
            imageAlpha = backdropAlpha
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Pinned translucent glass Top Bar (zero bleed behind status bar / title / buttons)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianBg.copy(alpha = 0.84f),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                        targetState = when (effectiveTab) {
                            1 -> "ÇÖZÜM PLANI"
                            2 -> if (isElder) "DOĞRU MU?" else "HURAFE TESTİ"
                            3 -> "KAGGLE VERİLERİ"
                            else -> "ANALİZ"
                        },
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "tubik_result_header_title"
                    ) { headerTitle ->
                        Text(
                            text = headerTitle,
                            fontFamily = TubikDisplayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp,
                            letterSpacing = 1.1.sp,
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

            // 2. Pinned Segmented Tab Strip inside sleek #1C1C1E capsule
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianBg.copy(alpha = 0.84f),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 11.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1C1C1E))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        visibleTabs.forEach { tabSpec ->
                            val selected = effectiveTab == tabSpec.id
                            val bg by animateColorAsState(
                                targetValue = when {
                                    selected && tabSpec.isKaggle -> TubikPeriwinkle
                                    selected -> TubikIceBlue
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(200),
                                label = "tubik_result_tab_bg"
                            )
                            val textCol by animateColorAsState(
                                targetValue = when {
                                    selected && tabSpec.isKaggle -> Color.White
                                    selected -> TubikInk
                                    tabSpec.isKaggle -> TubikIceBlue
                                    else -> Color(0xFFB4B4BC)
                                },
                                animationSpec = tween(200),
                                label = "tubik_result_tab_text"
                            )

                            Surface(
                                modifier = Modifier
                                    .weight(tabSpec.weight)
                                    .clip(CircleShape)
                                    .pressScaleHaptic {
                                        activeModuleTab = tabSpec.id
                                        scope.launch { listState.animateScrollToItem(0) }
                                    },
                                shape = CircleShape,
                                color = bg,
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tabSpec.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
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
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }
            }

            // 3. Scrollable Content Area + Pinned TTS Mini-Player
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = AslenSpacing.screenHorizontal,
                        end = AslenSpacing.screenHorizontal,
                        top = 12.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "result_active_tab_content") {
                        AnimatedContent(
                            targetState = effectiveTab,
                            modifier = Modifier.fillMaxWidth(),
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                val slideSpring = spring<IntOffset>(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                                val scaleSpring = spring<Float>(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                                (slideInHorizontally(slideSpring) { it / 5 * dir } +
                                    scaleIn(initialScale = 0.96f, animationSpec = scaleSpring) +
                                    fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(slideSpring) { -it / 5 * dir } + fadeOut(tween(140)))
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
                                    activeProfile = activeProfile,
                                    isChild = isChild,
                                    isElder = isElder,
                                    isSpeaking = isSpeaking,
                                    showKaggle = showKaggle,
                                    onToggleSpeak = onToggleSpeak,
                                    onGoToActionSteps = {
                                        activeModuleTab = 1
                                        scope.launch { listState.animateScrollToItem(0) }
                                    },
                                    onOpenModePicker = { showModeSheet = true },
                                    onSendToCompare = onSendToCompare,
                                    onAskFollowUp = onAskFollowUp,
                                    onJumpToKaggleForQuestion = { qIndex ->
                                        selectedMlProjectIndex = qIndex
                                        activeModuleTab = 3
                                        scope.launch { listState.animateScrollToItem(0) }
                                    }
                                )
                                1 -> ActionPlanModule(
                                    result = result,
                                    isElder = isElder
                                )
                                2 -> MythAndSourcesModule(
                                    result = result,
                                    confidencePercent = confidencePercent,
                                    verdictAccent = verdictAccent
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

                    item {
                        Spacer(modifier = Modifier.navigationBarsPadding())
                    }
                }

                // Pinned Bottom Floating Glass TTS Mini-Player with speed cycle
                FloatingGlassTtsBar(
                    title = result.title,
                    isSpeaking = isSpeaking,
                    profile = activeProfile,
                    onToggleSpeak = onToggleSpeak,
                    speedOverride = ttsSpeedOverride,
                    onCycleSpeed = onCycleTtsSpeed,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = AslenSpacing.screenHorizontal, vertical = 12.dp)
                )
            }
        }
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

    if (showModeSheet) {
        ResultModePickerSheet(
            activeProfile = activeProfile,
            onSelect = { next ->
                onSelectProfile(next)
                showModeSheet = false
            },
            onDismiss = { showModeSheet = false }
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
    activeProfile: UserProfile,
    isChild: Boolean,
    isElder: Boolean,
    isSpeaking: Boolean,
    showKaggle: Boolean,
    onToggleSpeak: () -> Unit,
    onGoToActionSteps: () -> Unit,
    onOpenModePicker: () -> Unit,
    onSendToCompare: () -> Unit,
    onAskFollowUp: (String) -> Unit,
    onJumpToKaggleForQuestion: (Int) -> Unit
) {
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var copied by remember(result.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000L)
            copied = false
        }
    }

    val copyPayload = remember(result, adaptiveSummary) {
        buildString {
            appendLine(result.title)
            appendLine()
            appendLine(adaptiveSummary)
            if (result.solution.steps.isNotEmpty()) {
                appendLine()
                appendLine("Önerilen Adımlar:")
                result.solution.steps.forEachIndexed { i, step ->
                    appendLine("${i + 1}. $step")
                }
            }
        }.trim()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1) Clean Rounded 24dp Photo Card (zero collision between pin caption bar and title)
        if (bitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(0)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            ) {
                InteractivePinnedPhoto(
                    bitmap = bitmap,
                    pins = result.vision.pins,
                    selectedPinId = selectedPinId,
                    onSelectPin = { onSelectPin(it.id) },
                    height = 264.dp
                )
                if (!isChild) {
                    VerdictPill(
                        verdict = result.mythCheck.verdict,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    )
                }
                // Sleek top-right brightness & white-ringed dominant color swatch pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = CircleShape,
                    color = ObsidianBg.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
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
                                .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        )
                        Text(
                            text = "%${result.vision.brightnessScore} Işık",
                            style = MaterialTheme.typography.labelSmall.tabular().copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2) Signature TubikSage (#CBD5CD, 26dp) Editorial Hero Summary Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .tubikScrollReveal(1),
            shape = RoundedCornerShape(26.dp),
            color = TubikSage,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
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
                        text = if (bitmap == null && !isChild) "ÖZET ANALİZ · ${result.mythCheck.verdict.name}" else "ÖZET ANALİZ",
                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.0.sp
                        ),
                        color = TubikInk.copy(alpha = 0.65f),
                        maxLines = 1
                    )
                    if (!isChild) {
                        Surface(
                            shape = CircleShape,
                            color = TubikInk,
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = "~${result.estimatedMinutesSaved} dk kazanç",
                                style = MaterialTheme.typography.labelSmall.tabular().copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.5.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = result.title.uppercase(trLocale),
                    fontFamily = TubikDisplayFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isElder) 32.sp else 30.sp,
                    lineHeight = if (isElder) 34.sp else 32.sp,
                    letterSpacing = 0.1.sp,
                    color = TubikInk
                )

                AnimatedContent(
                    targetState = adaptiveSummary,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                    label = "tubik_adaptive_summary"
                ) { summaryText ->
                    Text(
                        text = summaryText,
                        style = if (isElder) {
                            MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 18.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.5.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        color = TubikInk.copy(alpha = 0.88f)
                    )
                }

                // Generous 2-CTA row inside the Sage card (zero edge clipping)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onToggleSpeak),
                        shape = CircleShape,
                        color = TubikInk,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = if (isSpeaking) "Durdur" else "Sesli Dinle",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onGoToActionSteps),
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isChild) "Ne Yapalım?" else "Çözüm",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = TubikInk,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = TubikInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (result.aiEngineLabel.isNotBlank()) {
                    Text(
                        text = "${result.questions.size} Açı · ${result.aiEngineLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = TubikInk.copy(alpha = 0.56f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3) Quick Action Utility Strip: Copy | Live Mode Switch | Send to Compare A
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tubikScrollReveal(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val copyBg by animateColorAsState(
                targetValue = if (copied) TubikSage else SurfaceCard.copy(alpha = 0.86f),
                animationSpec = tween(180),
                label = "copy_pill_bg"
            )
            val copyFg = if (copied) TubikInk else Color.White

            ResultUtilityPill(
                icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                label = if (copied) "Kopyalandı" else "Kopyala",
                containerColor = copyBg,
                contentColor = copyFg,
                borderColor = if (copied) TubikSage else Color.White.copy(alpha = 0.12f),
                modifier = Modifier.weight(1f),
                onClick = {
                    clipboard.setText(AnnotatedString(copyPayload))
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    copied = true
                }
            )

            ResultUtilityPill(
                icon = Icons.Rounded.Tune,
                label = "Mod: ${activeProfile.title}",
                containerColor = SurfaceCard.copy(alpha = 0.86f),
                contentColor = TubikIceBlue,
                borderColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.weight(1.25f),
                onClick = onOpenModePicker
            )

            if (bitmap != null) {
                ResultUtilityPill(
                    icon = Icons.Rounded.CompareArrows,
                    label = "Kıyasla (A)",
                    containerColor = SurfaceCard.copy(alpha = 0.86f),
                    contentColor = TubikYellow,
                    borderColor = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.weight(1f),
                    onClick = onSendToCompare
                )
            }
        }

        // 4) TubikPeriwinkle (#6A70FA) Container holding 3 Overlapping Stacked Folder Cards
        TubikStackedQuestionsModule(
            resultId = result.id,
            questions = result.questions,
            isElder = isElder,
            showKaggleJump = showKaggle,
            onJumpToKaggle = onJumpToKaggleForQuestion,
            modifier = Modifier.tubikScrollReveal(3)
        )

        // 5) Inline Follow-Up Question Card ("DEVAM SORUSU SOR")
        FollowUpQuestionCard(
            activeProfile = activeProfile,
            onAskFollowUp = onAskFollowUp,
            modifier = Modifier.tubikScrollReveal(4)
        )
    }
}

@Composable
private fun ResultUtilityPill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(42.dp)
            .clip(CircleShape)
            .pressScaleHaptic(onClick = onClick),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FollowUpQuestionCard(
    activeProfile: UserProfile,
    onAskFollowUp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var followUpText by remember { mutableStateOf("") }
    val chips = remember(activeProfile) {
        when (activeProfile) {
            UserProfile.CHILD -> listOf("Daha basit anlat", "İlginç bir bilgi ekle", "Evde ne deneyebilirim?")
            UserProfile.ELDER_60 -> listOf("Daha sade anlat", "Dikkat etmem gereken ne?", "Pratik öneri ver")
            UserProfile.DEEP_SCIENCE -> listOf("Bilimsel detayı aç", "İstatistiksel kanıtı ne?", "Pratik alternatifi ne?")
            UserProfile.QUICK_20S -> listOf("Daha basit anlat", "Pratik alternatifi ne?", "Bilimsel detayı aç")
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard.copy(alpha = 0.88f),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DEVAM SORUSU SOR",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    ),
                    color = TubikIceBlue
                )
                Text(
                    text = "Aynı kare üstünde",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chips, key = { it }) { suggestion ->
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .pressScaleHaptic {
                                followUpText = ""
                                onAskFollowUp(suggestion)
                            },
                        shape = CircleShape,
                        color = ObsidianBg.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = followUpText,
                onValueChange = { followUpText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Bu analizle ilgili başka ne merak ediyorsun?",
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingIcon = {
                    val canSend = followUpText.isNotBlank()
                    Surface(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .pressScaleHaptic(enabled = canSend) {
                                val q = followUpText.trim()
                                followUpText = ""
                                onAskFollowUp(q)
                            }
                            .semantics { contentDescription = "Devam sorusunu gönder" },
                        shape = CircleShape,
                        color = if (canSend) TubikCoral else TubikCoral.copy(alpha = 0.35f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (followUpText.isNotBlank()) {
                            val q = followUpText.trim()
                            followUpText = ""
                            onAskFollowUp(q)
                        }
                    }
                ),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianBg,
                    unfocusedContainerColor = ObsidianBg,
                    focusedBorderColor = TubikCoral,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = TubikCoral
                )
            )
        }
    }
}

/**
 * Real stepped physical folder-tab silhouette: a raised left tab sloping smoothly via a C1
 * cubic curve down into the right shoulder with rounded corners on all exterior edges.
 */
@Composable
fun TubikFolderTabShape(
    tabWidthFraction: Float = 0.48f,
    tabHeightDp: Dp = 26.dp,
    cornerRadiusDp: Dp = 20.dp
): GenericShape {
    val density = LocalDensity.current
    return remember(tabWidthFraction, tabHeightDp, cornerRadiusDp, density) {
        val tabHeightPx = with(density) { tabHeightDp.toPx() }
        val cornerPx = with(density) { cornerRadiusDp.toPx() }
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@GenericShape

            val th = tabHeightPx.coerceIn(0f, (h * 0.36f).coerceAtLeast(0f))
            val r = cornerPx.coerceIn(4f, minOf(w * 0.16f, (h - th) * 0.45f).coerceAtLeast(4f))
            val tabEnd = (w * tabWidthFraction.coerceIn(0.30f, 0.70f))
                .coerceIn(r * 1.6f, (w - r * 2.5f).coerceAtLeast(r * 1.6f))
            val slopeW = (th * 1.15f).coerceIn(r * 0.6f, (w - tabEnd - r).coerceAtLeast(r * 0.6f))
            val slopeStartX = (tabEnd - r * 0.35f).coerceAtLeast(r)
            val slopeEndX = (tabEnd + slopeW).coerceAtMost(w - r)

            moveTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            lineTo(slopeStartX, 0f)
            cubicTo(
                x1 = slopeStartX + (slopeEndX - slopeStartX) * 0.48f,
                y1 = 0f,
                x2 = slopeStartX + (slopeEndX - slopeStartX) * 0.52f,
                y2 = th,
                x3 = slopeEndX,
                y3 = th
            )
            lineTo(w - r, th)
            quadraticTo(w, th, w, th + r)
            lineTo(w, h - r)
            quadraticTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticTo(0f, h, 0f, h - r)
            close()
        }
    }
}

@Composable
private fun TubikStackedQuestionsModule(
    resultId: String,
    questions: List<QuestionItem>,
    isElder: Boolean,
    showKaggleJump: Boolean,
    onJumpToKaggle: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (questions.isEmpty()) return

    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val folderQuestions = remember(questions) { questions.take(3) }
    var expandedIndex by remember(resultId) { mutableIntStateOf(0) }
    val depthByIndex = remember(resultId) { mutableStateMapOf<Int, Int>() }

    val folderTabShape = TubikFolderTabShape(
        tabWidthFraction = 0.48f,
        tabHeightDp = 26.dp,
        cornerRadiusDp = 20.dp
    )

    val folderColors = listOf(
        TubikCoral to TubikInk,
        TubikInk to Color.White,
        TubikYellow to TubikInk
    )
    val folderAngleTags = listOf("01 · MEKANİZMA", "02 · ETKİ", "03 · DERİN AÇI")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = TubikPeriwinkle,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    color = Color.White.copy(alpha = 0.82f)
                )
                Text(
                    text = "${folderQuestions.size} FARKLI AÇIDAN İNCELE",
                    fontFamily = TubikDisplayFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 27.sp,
                    lineHeight = 28.sp,
                    letterSpacing = 0.2.sp,
                    color = Color.White
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy((-22).dp)
            ) {
                folderQuestions.forEachIndexed { idx, q ->
                    val (bgColor, fgColor) = folderColors[idx % folderColors.size]
                    val isDarkFolder = bgColor == TubikInk
                    val isSelected = expandedIndex == idx
                    val tagLabel = folderAngleTags.getOrElse(idx) { "0${idx + 1} · AÇI" }
                    val cleanTitle = remember(q.question) {
                        cleanFolderQuestion(q.question).uppercase(trLocale)
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(folderTabShape)
                            .pressScaleHaptic {
                                expandedIndex = if (expandedIndex == idx) -1 else idx
                            },
                        shape = folderTabShape,
                        color = bgColor,
                        border = if (isSelected) {
                            BorderStroke(1.8.dp, Color.White.copy(alpha = 0.92f))
                        } else {
                            BorderStroke(1.dp, Color.Black.copy(alpha = 0.16f))
                        },
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 6.dp,
                                    bottom = if (idx < folderQuestions.lastIndex) 34.dp else 18.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = TubikInk,
                                    border = if (isDarkFolder) {
                                        BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                                    } else {
                                        null
                                    },
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = tagLabel,
                                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cleanTitle,
                                    fontFamily = TubikDisplayFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (isElder) 24.sp else 22.sp,
                                    lineHeight = if (isElder) 26.sp else 24.sp,
                                    letterSpacing = 0.1.sp,
                                    color = fgColor,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(TubikInk)
                                            .then(
                                                if (isDarkFolder) {
                                                    Modifier.border(1.5.dp, Color.White, CircleShape)
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NorthEast,
                                            contentDescription = "Aktif açı",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expandedIndex in folderQuestions.indices,
                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
            ) {
                val safeIndex = expandedIndex.coerceIn(0, folderQuestions.lastIndex)
                AnimatedContent(
                    targetState = safeIndex,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        val slideSpring = spring<IntOffset>(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        val scaleSpring = spring<Float>(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        (slideInHorizontally(slideSpring) { it / 5 * dir } +
                            scaleIn(initialScale = 0.95f, animationSpec = scaleSpring) +
                            fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(slideSpring) { -it / 5 * dir } + fadeOut(tween(140)))
                    },
                    label = "tubik_folder_question_switch"
                ) { qIdx ->
                    val activeQ = folderQuestions[qIdx]
                    val selectedDepth = depthByIndex[qIdx] ?: 0
                    val depths = listOf("30 sn", "Orta", "Derin")

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AÇI 0${qIdx + 1}",
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.1.sp
                                    ),
                                    color = TubikYellow
                                )

                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SurfaceCard)
                                        .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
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
                                                .pressScaleHaptic { depthByIndex[qIdx] = dIdx },
                                            shape = CircleShape,
                                            color = pillBg,
                                            shadowElevation = 0.dp,
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isDepthSelected) FontWeight.ExtraBold else FontWeight.Medium
                                                ),
                                                color = pillFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = selectedDepth,
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    val slideSpring = spring<IntOffset>(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    val scaleSpring = spring<Float>(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    (slideInHorizontally(slideSpring) { it / 6 * dir } +
                                        scaleIn(initialScale = 0.95f, animationSpec = scaleSpring) +
                                        fadeIn(tween(180))) togetherWith
                                        (slideOutHorizontally(slideSpring) { -it / 6 * dir } + fadeOut(tween(120)))
                                },
                                label = "folder_depth_answer"
                            ) { depth ->
                                val answerText = when (depth) {
                                    0 -> activeQ.shortAnswer30s
                                    1 -> activeQ.mediumAnswer
                                    else -> activeQ.deepAnswer
                                }
                                Text(
                                    text = answerText,
                                    style = if (isElder) {
                                        MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp)
                                    } else {
                                        MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                                    },
                                    color = Color(0xFFF4F4F5)
                                )
                            }

                            if (activeQ.whatIfNot.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = TubikSage.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, TubikSage.copy(alpha = 0.34f))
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
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.8.sp
                                                ),
                                                color = TubikYellow
                                            )
                                            Text(
                                                text = activeQ.whatIfNot,
                                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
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
                                        .pressScaleHaptic { onJumpToKaggle(qIdx) },
                                    shape = CircleShape,
                                    color = TubikIceBlue,
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DataObject,
                                                contentDescription = null,
                                                tint = TubikInk,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Kaggle Verisini İncele",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = TubikInk,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(TubikInk),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = Color.White,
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
        }
    }
}

@Composable
private fun DarkHighlightPill(text: String) {
    Surface(
        shape = CircleShape,
        color = ObsidianBg.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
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
    val checkedSteps = remember(result.id) { mutableStateMapOf<Int, Boolean>() }
    val steps = result.solution.steps
    val doneCount = steps.indices.count { checkedSteps[it] == true }

    val urgencyBg = when {
        result.solution.urgency.contains("Acil", ignoreCase = true) ||
            result.solution.urgency.contains("Yüksek", ignoreCase = true) -> TubikCoral
        result.solution.urgency.contains("Orta", ignoreCase = true) ||
            result.solution.urgency.contains("Dikkat", ignoreCase = true) -> TubikYellow
        else -> TubikInk
    }
    val urgencyFg = if (urgencyBg == TubikInk) Color.White else TubikInk

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Hero TubikSage (#CBD5CD) Interactive Checklist Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .tubikScrollReveal(0),
            shape = RoundedCornerShape(26.dp),
            color = TubikSage,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = urgencyBg
                    ) {
                        Text(
                            text = result.solution.urgency.ifBlank { "ÖNERİLEN PLAN" }.uppercase(Locale.forLanguageTag("tr-TR")),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = urgencyFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (steps.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = TubikInk.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "$doneCount/${steps.size} TAMAMLANDI",
                                style = MaterialTheme.typography.labelSmall.tabular().copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = TubikInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (steps.size == 3) "3 ADIMDA ÇÖZÜM" else "UYGULANABİLİR ÇÖZÜM",
                    fontFamily = TubikDisplayFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 31.sp,
                    lineHeight = 32.sp,
                    color = TubikInk
                )

                if (steps.isEmpty()) {
                    Text(
                        text = "Bu konuda acil bir aksiyon adımı gerekmiyor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TubikInk.copy(alpha = 0.80f)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val badgePalette = listOf(TubikYellow, TubikIceBlue, TubikCoral)
                        steps.forEachIndexed { idx, stepText ->
                            val isChecked = checkedSteps[idx] == true
                            val badgeColor by animateColorAsState(
                                targetValue = if (isChecked) ScienceEmerald else badgePalette[idx % badgePalette.size],
                                animationSpec = tween(180),
                                label = "step_badge_color"
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .pressScaleHaptic {
                                        checkedSteps[idx] = !isChecked
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = TubikInk,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isChecked) ScienceEmerald.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isChecked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Tamamlandı",
                                                tint = TubikInk,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "0${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall.tabular().copy(
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 11.sp
                                                ),
                                                color = TubikInk
                                            )
                                        }
                                    }

                                    Text(
                                        text = stepText,
                                        style = (if (isElder) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium).copy(
                                            lineHeight = if (isElder) 25.sp else 21.sp,
                                            textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (isChecked) Color.White.copy(alpha = 0.56f) else Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Uyguladığın adımlara dokunarak işaretleyebilirsin.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TubikInk.copy(alpha = 0.62f)
                    )
                }
            }
        }

        // Bold TubikCoral (#F66353) "BUNDAN KAÇIN" Warning Card
        if (result.solution.avoidMistake.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(1),
                shape = RoundedCornerShape(24.dp),
                color = TubikCoral,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(TubikInk),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = TubikYellow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "BUNDAN KAÇIN",
                            fontFamily = TubikDisplayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            letterSpacing = 0.4.sp,
                            color = TubikInk
                        )
                        Text(
                            text = result.solution.avoidMistake,
                            style = (if (isElder) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium).copy(
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 21.sp
                            ),
                            color = TubikInk.copy(alpha = 0.90f)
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
    confidencePercent: Int,
    verdictAccent: Color
) {
    val context = LocalContext.current
    val verdictTitle = when (result.mythCheck.verdict) {
        MythVerdict.MYTH -> "HURAFE / YANLIŞ"
        MythVerdict.TRUE -> "BİLİMSEL OLARAK DOĞRU"
        MythVerdict.PARTIAL -> "KISMEN DOĞRU"
        MythVerdict.INFO -> "BİLGİ & BAĞLAM"
    }
    val progressFraction by animateFloatAsState(
        targetValue = (confidencePercent / 100f).coerceIn(0.05f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "confidence_bar_fill"
    )

    val openSourceSearch: (String) -> Unit = { sourceLabel ->
        runCatching {
            val encoded = URLEncoder.encode(sourceLabel.trim(), "UTF-8")
            val url = "https://scholar.google.com/scholar?q=$encoded"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Verdict-colored Tubik Hero Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .tubikScrollReveal(0),
            shape = RoundedCornerShape(26.dp),
            color = verdictAccent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = TubikInk
                ) {
                    Text(
                        text = verdictTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                if (result.mythCheck.claim.isNotBlank()) {
                    Text(
                        text = "“${result.mythCheck.claim}”",
                        fontFamily = TubikDisplayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 27.sp,
                        lineHeight = 30.sp,
                        color = TubikInk
                    )
                }

                Text(
                    text = result.mythCheck.explanation,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        lineHeight = 22.sp
                    ),
                    color = TubikInk.copy(alpha = 0.88f)
                )
            }
        }

        // TubikPeriwinkle (#6A70FA) Confidence & Clickable Sources Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .tubikScrollReveal(1),
            shape = RoundedCornerShape(26.dp),
            color = TubikPeriwinkle,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "DOĞRULAMA GÜVENİ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        Text(
                            text = "KAYNAKLI KANIT SKORU",
                            fontFamily = TubikDisplayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp,
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = TubikYellow
                    ) {
                        Text(
                            text = "%$confidencePercent",
                            style = MaterialTheme.typography.titleMedium.tabular().copy(
                                fontWeight = FontWeight.Black
                            ),
                            color = TubikInk,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(TubikInk)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .clip(CircleShape)
                            .background(TubikIceBlue)
                    )
                }

                if (result.mythCheck.sources.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.20f))
                    Text(
                        text = "TIKLANABİLİR BİLİMSEL KAYNAKLAR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        ),
                        color = TubikYellow
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        result.mythCheck.sources.forEach { src ->
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .pressScaleHaptic { openSourceSearch(src) }
                                    .semantics { contentDescription = "$src kaynağında ara" },
                                shape = CircleShape,
                                color = TubikInk.copy(alpha = 0.82f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = src,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = TubikIceBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Translucent Dark Optical / OCR Card
        if (result.vision.labels.isNotEmpty() || result.vision.ocrText.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(2),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "GÖRSEL & METİN OKUMA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        ),
                        color = TextSecondary
                    )
                    if (result.vision.colorNote.isNotBlank()) {
                        Text(
                            text = result.vision.colorNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                    if (result.vision.labels.isNotEmpty()) {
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
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AslenThemeTokens.semantic.codeSurface,
                            border = BorderStroke(1.dp, HairlineBorder)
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
            modifier = Modifier
                .fillMaxWidth()
                .tubikScrollReveal(0)
        )
    } else {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .tubikScrollReveal(0),
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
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
                    color = TextSecondary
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResultModePickerSheet(
    activeProfile: UserProfile,
    onSelect: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1C),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ANLATIM MODUNU DEĞİŞTİR",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                ),
                color = TubikIceBlue
            )
            Text(
                text = "Aynı sonucu seçtiğin yaş veya derinlik moduna göre anında yeniden uyarla.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA1A1AA)
            )
            Spacer(Modifier.height(4.dp))

            val profiles = listOf(
                Pair(UserProfile.QUICK_20S, Icons.Rounded.Bolt),
                Pair(UserProfile.DEEP_SCIENCE, Icons.Rounded.Science),
                Pair(UserProfile.CHILD, Icons.Rounded.ChildCare),
                Pair(UserProfile.ELDER_60, Icons.Rounded.RecordVoiceOver)
            )
            profiles.forEach { (profile, icon) ->
                val selected = profile == activeProfile
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .pressScaleHaptic { onSelect(profile) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) TubikIceBlue.copy(alpha = 0.14f) else SurfaceCard,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) TubikIceBlue else Color.White.copy(alpha = 0.08f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (selected) TubikIceBlue else Color(0xFF2C2C30)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) TubikInk else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = profile.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = profile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA1A1AA),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(TubikIceBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Seçili",
                                    tint = TubikInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
