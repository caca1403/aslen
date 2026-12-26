package com.aslen.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aslen.app.R
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.QuestionItem
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.Aslen3DModelStage
import com.aslen.app.ui.components.AslenEmptyState
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.FloatingGlassTtsBar
import com.aslen.app.ui.components.InteractivePinnedPhoto
import com.aslen.app.ui.components.KaggleWorkbenchSection
import com.aslen.app.ui.components.MistyFoldPageHost
import com.aslen.app.ui.components.PosterPreviewBottomSheet
import com.aslen.app.ui.components.TubikAtmosphericBackdrop
import com.aslen.app.ui.components.TubikCircleIconButton
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.components.resolveAslen3DModelRes
import com.aslen.app.ui.components.tubikScrollReveal
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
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
import com.aslen.app.ui.theme.accentColor
import com.aslen.app.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.net.URLEncoder
import java.util.Locale

private enum class ResultTab(val shortLabel: String) {
    SUMMARY("Özet"),
    ACTION("Ne Yapayım?"),
    MYTH("Doğrula"),
    KAGGLE("Veri")
}

@Composable
fun ResultScreen(
    result: AnalysisResult,
    bitmap: Bitmap?,
    activeProfile: UserProfile,
    isSpeaking: Boolean,
    isSynthesizing: Boolean = false,
    isAnalyzing: Boolean = false,
    isScanningKaggle: Boolean = false,
    activeTtsRate: Float,
    checkedSteps: Set<Int> = emptySet(),
    onToggleStep: (Int) -> Unit = {},
    onSelectProfile: (UserProfile) -> Unit,
    onToggleSpeak: () -> Unit,
    onCycleSpeed: () -> Unit,
    onFollowUp: (String) -> Unit,
    onSendToCompare: () -> Unit,
    onGeneratePoster: suspend () -> File?,
    onShareFile: (File, String) -> Unit,
    onExportKaggleZip: () -> Unit,
    onScanKaggle: () -> Unit = {},
    onBack: () -> Unit,
    onMessage: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val isChild = activeProfile == UserProfile.CHILD
    val isElder = activeProfile == UserProfile.ELDER_60
    val availableTabs = remember(activeProfile) {
        when (activeProfile) {
            UserProfile.CHILD -> listOf(ResultTab.SUMMARY, ResultTab.ACTION)
            UserProfile.ELDER_60 -> listOf(ResultTab.SUMMARY, ResultTab.ACTION, ResultTab.MYTH)
            else -> ResultTab.entries
        }
    }

    var selectedTab by rememberSaveable(result.id) { mutableStateOf(ResultTab.SUMMARY) }
    val safeTab = if (selectedTab in availableTabs) selectedTab else availableTabs.first()

    var selectedPinId by remember(result.id) { mutableStateOf<Int?>(null) }
    var activeKaggleMlIndex by remember(result.id) { mutableIntStateOf(0) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showPosterSheet by remember { mutableStateOf(false) }
    var posterFile by remember(result.id) { mutableStateOf<File?>(null) }
    var isBuildingPoster by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val accent = when {
        isChild -> TubikYellow
        safeTab == ResultTab.SUMMARY -> TubikSage
        safeTab == ResultTab.ACTION -> TubikYellow
        safeTab == ResultTab.MYTH -> TubikPeriwinkle
        else -> TubikIceBlue
    }
    val topicModelRes = remember(result.id, result.kaggleInsight?.domain, result.title, result.inputQuery, isChild) {
        if (isChild) {
            R.drawable.model_magnifier
        } else {
            resolveAslen3DModelRes(
                category = result.kaggleInsight?.domain.orEmpty(),
                title = result.title,
                question = result.inputQuery
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TubikAtmosphericBackdrop(
            backdropResId = if (bitmap == null) R.drawable.aslen_hero_3d else null,
            dynamicBitmap = bitmap,
            accentColor = accent
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Top Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AslenSpacing.screenHorizontal, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TubikCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri dön",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isChild) "KEŞİF SONUCU" else "ANALİZ SONUCU",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = result.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TubikCircleIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Anlatım modunu değiştir",
                    onClick = { showModeSheet = true }
                )
            }

            // Open Hairline Underlined Tab Strip with spring-sliding indicator line
            val safeTabIndex = availableTabs.indexOf(safeTab).coerceAtLeast(0)
            val activeLineColor by animateColorAsState(
                targetValue = accent,
                animationSpec = tween(220),
                label = "result_tab_line_color"
            )
            val density = LocalDensity.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AslenSpacing.screenHorizontal)
                    .padding(bottom = 10.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                ) {
                    val tabWidth = maxWidth / availableTabs.size.coerceAtLeast(1)
                    val targetOffset by animateDpAsState(
                        targetValue = tabWidth * safeTabIndex,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "result_tab_line_offset"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        availableTabs.forEach { tab ->
                            val isSelected = tab == safeTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .pressScaleHaptic { selectedTab = tab }
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isChild && tab == ResultTab.ACTION) "Ne Yapalım?" else tab.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) TextPrimary else TextTertiary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    softWrap = true,
                                    overflow = TextOverflow.Clip,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Hairline track + glowing spring-sliding underline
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
                            .width(tabWidth)
                            .height(2.dp)
                            .graphicsLayer {
                                translationX = with(density) { targetOffset.toPx() }
                            }
                            .clip(CircleShape)
                            .background(activeLineColor)
                    )
                }
            }

            // Content Area with directional misty 3D flap transition
            Box(modifier = Modifier.weight(1f)) {
                MistyFoldPageHost(
                    targetState = safeTab,
                    orderOf = { it.ordinal },
                    modifier = Modifier.fillMaxSize()
                ) { tab ->
                    when (tab) {
                        ResultTab.SUMMARY -> SummaryTabContent(
                            result = result,
                            bitmap = bitmap,
                            modelRes = topicModelRes,
                            activeProfile = activeProfile,
                            selectedPinId = selectedPinId,
                            onSelectPin = { selectedPinId = it },
                            isSpeaking = isSpeaking,
                            isAnalyzing = isAnalyzing,
                            isBuildingPoster = isBuildingPoster,
                            onToggleSpeak = onToggleSpeak,
                            onGoToAction = { selectedTab = ResultTab.ACTION },
                            onOpenPoster = {
                                if (isBuildingPoster) return@SummaryTabContent
                                val currentId = result.id
                                isBuildingPoster = true
                                scope.launch {
                                    try {
                                        val file = onGeneratePoster()
                                        if (result.id == currentId && file != null) {
                                            posterFile = file
                                            showPosterSheet = true
                                        } else if (file == null) {
                                            onMessage("Poster hazırlanamadı")
                                        }
                                    } finally {
                                        isBuildingPoster = false
                                    }
                                }
                            },
                            onSendToCompare = onSendToCompare,
                            onFollowUp = onFollowUp,
                            onJumpToKaggle = if (!isChild && !isElder && result.kaggleInsight != null) {
                                { angleIdx ->
                                    activeKaggleMlIndex = angleIdx
                                    selectedTab = ResultTab.KAGGLE
                                }
                            } else null,
                            onMessage = onMessage
                        )

                        ResultTab.ACTION -> ActionPlanTabContent(
                            result = result,
                            activeProfile = activeProfile,
                            checkedSteps = checkedSteps,
                            onToggleStep = onToggleStep
                        )

                        ResultTab.MYTH -> MythAndSourcesTabContent(
                            result = result,
                            isElder = isElder,
                            onMessage = onMessage
                        )

                        ResultTab.KAGGLE -> KaggleTabContent(
                            result = result,
                            bitmap = bitmap,
                            initialAngleIndex = activeKaggleMlIndex,
                            isScanningKaggle = isScanningKaggle,
                            onScanKaggle = onScanKaggle,
                            onExportKaggleZip = onExportKaggleZip,
                            onMessage = onMessage
                        )
                    }
                }

                // Floating Glass Audio Dock — automatically hides while keyboard is up
                androidx.compose.animation.AnimatedVisibility(
                    visible = !imeVisible,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = AslenSpacing.screenHorizontal, vertical = 14.dp)
                ) {
                    FloatingGlassTtsBar(
                        isSpeaking = isSpeaking,
                        isSynthesizing = isSynthesizing,
                        activeRate = activeTtsRate,
                        onToggleSpeak = onToggleSpeak,
                        onCycleSpeed = onCycleSpeed
                    )
                }
            }
        }
    }

    if (showModeSheet) {
        ResultModePickerSheet(
            activeProfile = activeProfile,
            onSelect = {
                onSelectProfile(it)
                showModeSheet = false
            },
            onDismiss = { showModeSheet = false }
        )
    }

    if (showPosterSheet) {
        PosterPreviewBottomSheet(
            posterFile = posterFile,
            onShare = { file -> onShareFile(file, "image/png") },
            onDismiss = { showPosterSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryTabContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    modelRes: Int,
    activeProfile: UserProfile,
    selectedPinId: Int?,
    onSelectPin: (Int?) -> Unit,
    isSpeaking: Boolean,
    isAnalyzing: Boolean,
    isBuildingPoster: Boolean,
    onToggleSpeak: () -> Unit,
    onGoToAction: () -> Unit,
    onOpenPoster: () -> Unit,
    onSendToCompare: () -> Unit,
    onFollowUp: (String) -> Unit,
    onJumpToKaggle: ((Int) -> Unit)?,
    onMessage: (String) -> Unit
) {
    val isChild = activeProfile == UserProfile.CHILD
    val isElder = activeProfile == UserProfile.ELDER_60
    val stageAccent = if (isChild) TubikYellow else TubikSage
    val adaptiveSummary = (result.profileAdaptiveSummary[activeProfile.name] ?: result.oneLineSummary).trim()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copiedSummary by remember(result.id) { mutableStateOf(false) }

    LaunchedEffect(copiedSummary) {
        if (copiedSummary) {
            delay(1800L)
            copiedSummary = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AslenSpacing.screenHorizontal,
            end = AslenSpacing.screenHorizontal,
            top = 4.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Photo with crop-accurate pins OR restrained text header
        if (bitmap != null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().tubikScrollReveal(0)) {
                    InteractivePinnedPhoto(
                        bitmap = bitmap,
                        pins = result.vision.pins,
                        selectedPinId = selectedPinId,
                        onSelectPin = onSelectPin,
                        topClearance = 56.dp,
                        aspectRatioHint = 256.dp
                    )
                    // Non-colliding overlay badge row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VerdictPill(
                            verdict = result.mythCheck.verdict,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = TubikInk.copy(alpha = 0.84f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Text(
                                text = "%${result.vision.brightnessScore} ışık",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    // Subtle dynamic 3D optical object anchored at bottom-end (never steals pin taps)
                    Aslen3DModelStage(
                        modelRes = modelRes,
                        contentDescription = null,
                        size = 108.dp,
                        glowColor = stageAccent,
                        baseRotationY = -12f,
                        baseRotationZ = if (isChild) -10f else 0f,
                        floatAmplitudeDp = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 2.dp)
                    )
                }
            }
            val activePin = result.vision.pins.firstOrNull { it.id == selectedPinId }
            if (activePin != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "#${activePin.id}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = TubikYellow,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${activePin.label} — ${activePin.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Open 3D Editorial Hero Summary (Zero heavy card wrapper, warm magnifier stage in CHILD mode)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(1),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (bitmap == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VerdictPill(verdict = result.mythCheck.verdict)
                                if (isChild) {
                                    Text(
                                        text = "MERAK REHBERİ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TubikYellow,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                } else if (!isElder && result.aiEngineLabel.isNotBlank()) {
                                    Text(
                                        text = result.aiEngineLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                }
                            }
                            Text(
                                text = result.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary
                            )
                        }
                        Aslen3DModelStage(
                            modelRes = modelRes,
                            contentDescription = if (isChild) "Merak büyüteci" else "Konu 3D modeli",
                            size = if (isChild) 120.dp else 112.dp,
                            glowColor = stageAccent,
                            baseRotationY = -10f,
                            baseRotationZ = if (isChild) -8f else 0f
                        )
                    }
                } else {
                    if (isChild) {
                        Text(
                            text = "ÇOCUK MODU · HAYDİ BİRLİKTE BAKALIM",
                            style = MaterialTheme.typography.labelSmall,
                            color = TubikYellow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = result.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                }

                // Warm tonal narrative surface in CHILD mode, crisp open editorial copy otherwise (zero border-left)
                if (isChild) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(TubikYellow.copy(alpha = 0.08f))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "KISACA NE OLUYOR?",
                            style = MaterialTheme.typography.labelSmall,
                            color = TubikYellow,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = adaptiveSummary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                    }
                } else {
                    Text(
                        text = adaptiveSummary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary.copy(alpha = 0.92f)
                    )
                }

                if (!isChild && !isElder && bitmap != null && result.aiEngineLabel.isNotBlank()) {
                    Text(
                        text = result.aiEngineLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Responsive Hero CTAs (stack cleanly on narrow ELDER_60 screens)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackVertically = isElder || maxWidth < 330.dp
                    if (stackVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroActionButton(
                                text = if (isSpeaking) "Durdur" else "Sesli Dinle",
                                icon = Icons.Rounded.GraphicEq,
                                isPrimary = true,
                                onClick = onToggleSpeak,
                                modifier = Modifier.fillMaxWidth()
                            )
                            HeroActionButton(
                                text = if (isChild) "Ne Yapalım?" else "Adımlara Geç",
                                icon = Icons.Rounded.PlayArrow,
                                isPrimary = false,
                                onClick = onGoToAction,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeroActionButton(
                                text = if (isSpeaking) "Durdur" else "Sesli Dinle",
                                icon = Icons.Rounded.GraphicEq,
                                isPrimary = true,
                                onClick = onToggleSpeak,
                                modifier = Modifier.weight(1f)
                            )
                            HeroActionButton(
                                text = if (isChild) "Ne Yapalım?" else "Adımlara Geç",
                                icon = Icons.Rounded.PlayArrow,
                                isPrimary = false,
                                onClick = onGoToAction,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Quick Utility Pills (FlowRow — zero truncation on 360dp!)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UtilityChip(
                        label = if (copiedSummary) "Kopyalandı" else "Kopyala",
                        icon = if (copiedSummary) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        onClick = {
                            val text = "${result.title}\n\n$adaptiveSummary"
                            if (runCatching { clipboard.setText(AnnotatedString(text)) }.isSuccess) {
                                copiedSummary = true
                                onMessage("Özet kopyalandı")
                            }
                        }
                    )
                    UtilityChip(
                        label = if (isBuildingPoster) "Hazırlanıyor…" else "Poster",
                        icon = Icons.Rounded.Share,
                        enabled = !isBuildingPoster,
                        onClick = onOpenPoster
                    )
                    if (bitmap != null) {
                        UtilityChip(
                            label = "Kıyasla",
                            icon = Icons.Rounded.CompareArrows,
                            onClick = onSendToCompare
                        )
                    }
                }
            }
        }

        // Completely Rebuilt Editorial Folder Deck (Zero negative overlap, zero hitbox theft, zero 4dp cracks!)
        if (result.questions.isNotEmpty()) {
            item {
                EditorialQuestionDeck(
                    resultId = result.id,
                    questions = result.questions.take(3),
                    isChild = isChild,
                    isElder = isElder,
                    onJumpToKaggle = onJumpToKaggle
                )
            }
        }

        // Follow-up Question Input
        item {
            FollowUpQuestionCard(
                resultId = result.id,
                isAnalyzing = isAnalyzing,
                isChild = isChild,
                onSend = onFollowUp
            )
        }
    }
}

@Composable
private fun HeroActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 50.dp)
            .pressScaleHaptic(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isPrimary) TubikSage else SurfaceElevated,
        border = BorderStroke(1.dp, if (isPrimary) TubikSage else HairlineBorderStrong)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPrimary) TubikInk else TextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isPrimary) TubikInk else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UtilityChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScaleHaptic(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = ObsidianBg,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) TextSecondary else TextTertiary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) TextPrimary else TextTertiary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Handcrafted Editorial Folder Accordion Deck.
 * - Zero negative overlap, zero shoulder hitbox stealing, zero cracks between cards.
 * - Crisp non-truncated tab labels ("01 · NEDEN", "02 · ETKİ", "03 · DERİN").
 * - Attached answer panel with matching accent stripe and stable depth pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialQuestionDeck(
    resultId: String,
    questions: List<QuestionItem>,
    isChild: Boolean,
    isElder: Boolean,
    onJumpToKaggle: ((Int) -> Unit)?
) {
    var expandedIndex by rememberSaveable(resultId) { mutableIntStateOf(0) }
    val depthByIndex = remember(resultId) { mutableStateMapOf<Int, Int>() }
    val accents = listOf(TubikCoral, TubikIceBlue, TubikYellow)
    val angleLabels = if (isChild) {
        listOf("01 · MERAK", "02 · DENE", "03 · DEVAM")
    } else {
        listOf("01 · NEDEN", "02 · ETKİ", "03 · DERİN")
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (isChild) "MERAK DOSYALARI" else "DERİNLEMESİNE ${questions.size} AÇI",
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        questions.forEachIndexed { idx, item ->
            val accent = accents.getOrElse(idx) { TubikSage }
            val isExpanded = expandedIndex == idx
            val chevronRotation by animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = tween(220),
                label = "folder_chevron_$idx"
            )
            val cleanQuestion = remember(item.question) { cleanFolderQuestion(item.question) }
            val depth = depthByIndex[idx] ?: if (isElder) 0 else 0
            val answerText = when (depth) {
                1 -> item.mediumAnswer.ifBlank { item.shortAnswer30s }
                2 -> item.deepAnswer.ifBlank { item.mediumAnswer.ifBlank { item.shortAnswer30s } }
                else -> item.shortAnswer30s.ifBlank { item.mediumAnswer }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = HairlineBorder)
                // Open Hairline Accordion Row (zero box stack, zero border-left stripe)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable {
                            expandedIndex = if (isExpanded) -1 else idx
                        }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = angleLabels.getOrElse(idx) { "0${idx + 1}" },
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = cleanQuestion,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = if (isExpanded) 4 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) "Kapat" else "Aç",
                        tint = if (isExpanded) accent else TextTertiary,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(chevronRotation)
                    )
                }

                // Open Attached Answer Drawer
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Inline Depth Selector (zero heavy pills)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val depthLabels = if (isChild) listOf("Kısa", "Anlat", "Merak") else listOf("Kısa", "Orta", "Derin")
                            depthLabels.forEachIndexed { dIdx, dLabel ->
                                val selectedDepth = depth == dIdx
                                Column(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .pressScaleHaptic { depthByIndex[idx] = dIdx }
                                        .semantics {
                                            role = Role.RadioButton
                                            selected = selectedDepth
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = dLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selectedDepth) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedDepth) TextPrimary else TextTertiary,
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(if (selectedDepth) 28.dp else 0.dp)
                                            .height(2.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                }
                            }
                        }

                        Text(
                            text = answerText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary.copy(alpha = 0.94f)
                        )

                        if (item.whatIfNot.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.035f))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "PEKİ YA OLMASAYDI?",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                Text(
                                    text = item.whatIfNot,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        if (onJumpToKaggle != null) {
                            TextButton(
                                onClick = { onJumpToKaggle(idx) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Dataset,
                                    contentDescription = null,
                                    tint = TubikIceBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Bu sorunun Kaggle verisini aç",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TubikIceBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun cleanFolderQuestion(raw: String): String {
    return raw
        .replace(Regex("^\\s*(AÇI\\s*\\d+|SORU\\s*\\d+)\\s*[:·—–-]\\s*", RegexOption.IGNORE_CASE), "")
        .replace(Regex("^\\s*\\([^)]{0,32}\\)\\s*[:·]?\\s*"), "")
        .trim()
        .ifBlank { raw.trim() }
}

@Composable
private fun FollowUpQuestionCard(
    resultId: String,
    isAnalyzing: Boolean,
    isChild: Boolean,
    onSend: (String) -> Unit
) {
    var followUpText by rememberSaveable(resultId) { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val canSend = followUpText.isNotBlank() && !isAnalyzing

    val submit = {
        if (canSend) {
            keyboard?.hide()
            val q = followUpText.trim()
            followUpText = ""
            onSend(q)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isChild) "Başka ne merak ettin?" else "Bu analiz hakkında devam sorusu sor",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = followUpText,
                    onValueChange = { followUpText = it },
                    placeholder = {
                        Text(if (isChild) "Örn: Neden böyle renkli?" else "Örn: Günlük ne kadar olmalı?")
                    },
                    enabled = !isAnalyzing,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TubikSage,
                        unfocusedBorderColor = HairlineBorderStrong,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .pressScaleHaptic(enabled = canSend, onClick = submit)
                        .clip(CircleShape)
                        .background(if (canSend) TubikSage else SurfaceElevated)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Devam sorusunu gönder"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TextSecondary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = if (canSend) TubikInk else TextTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPlanTabContent(
    result: AnalysisResult,
    activeProfile: UserProfile,
    checkedSteps: Set<Int>,
    onToggleStep: (Int) -> Unit
) {
    val isChild = activeProfile == UserProfile.CHILD
    val urgencyRaw = result.solution.urgency.trim().lowercase(Locale.forLanguageTag("tr-TR"))
    val urgencyColor = when {
        urgencyRaw.contains("dikkat") || urgencyRaw.contains("kritik") || urgencyRaw.contains("hemen") || urgencyRaw.contains("yüksek") -> TubikCoral
        urgencyRaw.contains("düşük") -> TubikSage
        else -> TubikYellow
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AslenSpacing.screenHorizontal,
            end = AslenSpacing.screenHorizontal,
            top = 4.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().tubikScrollReveal(0),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorderStrong)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isChild) "KÜÇÜK GÖREVLER" else "UYGULANABİLİR ADIMLAR",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = urgencyColor
                        ) {
                            Text(
                                text = result.solution.urgency.ifBlank { "Normal" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TubikInk,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                            )
                        }
                    }

                    result.solution.steps.forEachIndexed { idx, step ->
                        val isDone = idx in checkedSteps
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = isDone,
                                    role = Role.Checkbox,
                                    onValueChange = { onToggleStep(idx) }
                                ),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDone) ObsidianBg else SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isDone) ScienceEmerald.copy(alpha = 0.55f) else HairlineBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isDone) ScienceEmerald else TextTertiary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isDone) TextSecondary else TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (result.solution.avoidMistake.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().tubikScrollReveal(1),
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, TubikCoral.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = TubikCoral,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isChild) "Dikkat Edelim" else "Kaçınılması Gereken Hata",
                                style = MaterialTheme.typography.titleSmall,
                                color = TubikCoral
                            )
                            Text(
                                text = result.solution.avoidMistake,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MythAndSourcesTabContent(
    result: AnalysisResult,
    isElder: Boolean,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var expandOcr by remember(result.id) { mutableStateOf(false) }

    val externalSources = remember(result.mythCheck.sources, result.questions) {
        (result.mythCheck.sources + result.questions.flatMap { it.sources })
            .map { it.trim() }
            .filter { it.length >= 3 && !it.startsWith("Aslen", ignoreCase = true) }
            .distinct()
            .take(8)
    }

    val openSource: (String) -> Unit = { raw ->
        val safeUrl = if (raw.startsWith("https://", ignoreCase = true) || raw.startsWith("http://", ignoreCase = true)) {
            raw
        } else {
            val encoded = runCatching { URLEncoder.encode(raw, "UTF-8") }.getOrDefault("")
            "https://scholar.google.com/scholar?q=$encoded"
        }
        val ok = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
        if (!ok) onMessage("Bağlantı açılamadı")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AslenSpacing.screenHorizontal,
            end = AslenSpacing.screenHorizontal,
            top = 4.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // High-contrast Periwinkle #4349C6 card with crisp White text (6.4:1 contrast!)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().tubikScrollReveal(0),
                shape = RoundedCornerShape(22.dp),
                color = TubikPeriwinkle,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isElder) "BİLGİ KONTROLÜ" else "HURAFE & İDDİA KONTROLÜ",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.White
                        ) {
                            Text(
                                text = result.mythCheck.verdict.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TubikInk,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (result.mythCheck.claim.isNotBlank()) {
                        Text(
                            text = "“${result.mythCheck.claim}”",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Text(
                        text = result.mythCheck.explanation,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.96f)
                    )
                }
            }
        }

        // Honest source count card (zero fake %88 confidence bar!)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().tubikScrollReveal(1),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorderStrong)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAYANAK & KAYNAKLAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "${externalSources.size} kaynak",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = if (externalSources.isNotEmpty()) ScienceEmerald else TextTertiary
                        )
                    }

                    if (externalSources.isEmpty()) {
                        Text(
                            text = "Bu yanıt için harici kaynak bağlantısı belirtilmedi; tıbbi veya kritik kararlarda uzmana danışın.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            externalSources.forEach { src ->
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .pressScaleHaptic { openSource(src) },
                                    shape = CircleShape,
                                    color = SurfaceElevated,
                                    border = BorderStroke(1.dp, HairlineBorderStrong)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = src.removePrefix("https://").removePrefix("http://").take(42),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInNew,
                                            contentDescription = "Kaynağı aç",
                                            tint = TubikIceBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (result.vision.ocrText.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().tubikScrollReveal(2),
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "FOTOĞRAFTA OKUNAN METİN",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = result.vision.ocrText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = TextPrimary,
                            maxLines = if (expandOcr) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (result.vision.ocrText.length > 160) {
                            TextButton(
                                onClick = { expandOcr = !expandOcr },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (expandOcr) "Daralt" else "Tamamını göster", color = TubikIceBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KaggleTabContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    initialAngleIndex: Int,
    isScanningKaggle: Boolean,
    onScanKaggle: () -> Unit,
    onExportKaggleZip: () -> Unit,
    onMessage: (String) -> Unit
) {
    val insight = result.kaggleInsight
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AslenSpacing.screenHorizontal,
            end = AslenSpacing.screenHorizontal,
            top = 4.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (insight == null) {
            item {
                if (isScanningKaggle) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, HairlineBorderStrong)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                                color = TubikIceBlue
                            )
                            Text(
                                text = "Kaggle Verileri Taranıyor…",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Canlı Kaggle API üzerinden ilgili veri setleri ve metrikler getiriliyor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    AslenEmptyState(
                        icon = Icons.Rounded.Dataset,
                        title = "Canlı Kaggle Verisi Henüz Yok",
                        subtitle = "Bu sonuç başka bir anlatım modunda oluşturulduğu için Kaggle araması yapılmadı. Şimdi canlı olarak tarayabilirsin.",
                        actionLabel = "Kaggle Verilerini Tara",
                        onAction = onScanKaggle
                    )
                }
            }
        } else {
            item {
                KaggleWorkbenchSection(
                    insight = insight,
                    onExportKaggleZip = onExportKaggleZip,
                    initialMlIndex = initialAngleIndex,
                    bitmap = bitmap,
                    analysisTitle = result.title,
                    analysisQuestion = result.inputQuery,
                    onMessage = onMessage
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
        containerColor = SurfaceCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Anlatım Modu",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            UserProfile.entries.forEach { profile ->
                val isSelected = profile == activeProfile
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScaleHaptic { onSelect(profile) }
                        .semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) TubikSage else SurfaceElevated,
                    border = BorderStroke(1.dp, if (isSelected) TubikSage else HairlineBorderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) TubikInk else TextPrimary
                            )
                            Text(
                                text = profile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) TubikInk.copy(alpha = 0.80f) else TextSecondary
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Seçili",
                                tint = TubikInk
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
