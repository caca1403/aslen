package com.aslen.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.QuestionItem
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AmbientGlowBackdrop
import com.aslen.app.ui.components.AslenIconPillButton
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenSecondaryButton
import com.aslen.app.ui.components.AslenStepRow
import com.aslen.app.ui.components.AslenVerdictCard
import com.aslen.app.ui.components.EditorialCard
import com.aslen.app.ui.components.FloatingGlassTtsBar
import com.aslen.app.ui.components.InteractivePinnedPhoto
import com.aslen.app.ui.components.KaggleHistogramCard
import com.aslen.app.ui.components.PosterPreviewBottomSheet
import com.aslen.app.ui.components.ProfilePillSelector
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.VerificationConfidenceBar
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.MythCoral
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.WarningAmber
import com.aslen.app.ui.theme.parseHexColorSafe
import com.aslen.app.ui.theme.tabular
import kotlinx.coroutines.launch
import java.io.File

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPinId by remember(result.id) { mutableStateOf(result.vision.pins.firstOrNull()?.id) }
    var activeModuleTab by remember(result.id) { mutableIntStateOf(0) }
    var showPosterSheet by remember { mutableStateOf(false) }
    var isGeneratingPoster by remember { mutableStateOf(false) }
    var posterFile by remember(result.id) { mutableStateOf<File?>(null) }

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

    Box(modifier = Modifier.fillMaxSize()) {
        // 1) Dynamic 12% Ambient Radial Glow tinted by analyzed photo's dominant hex
        AmbientGlowBackdrop(dominantHex = result.vision.dominantHex)

        // 2) Scrollable Bento Editorial Content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Clearance for floating translucent header
            item {
                Spacer(
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(62.dp)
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
                        Box(modifier = Modifier.fillMaxWidth()) {
                            InteractivePinnedPhoto(
                                bitmap = bitmap,
                                pins = result.vision.pins,
                                selectedPinId = selectedPinId,
                                onSelectPin = { selectedPinId = it.id },
                                height = 272.dp
                            )
                            VerdictPill(
                                verdict = result.mythCheck.verdict,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                        }
                    }

                    EditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        borderColor = if (bitmap == null) {
                            dominantColor.copy(alpha = 0.28f)
                        } else {
                            AslenThemeTokens.semantic.hairlineBorder
                        },
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        if (bitmap == null) {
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

            // 2. 2-Column Bento Row: Confidence Score + ML Kit Visual Palette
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
                            .fillMaxHeight(),
                        cornerRadius = 22.dp,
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
                            .fillMaxHeight(),
                        cornerRadius = 22.dp,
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

            // 3. Modüler Keşif Sekmeleri (compact pill switcher)
            item {
                val tabs = listOf("Neden?", "Ne Yapmalıyım?", "Hurafe & Kaynak")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AslenSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = activeModuleTab == idx
                        val bg by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(200),
                            label = "module_tab_bg"
                        )
                        val border by animateColorAsState(
                            targetValue = if (selected) {
                                AslenThemeTokens.semantic.hairlineBorderStrong
                            } else {
                                AslenThemeTokens.semantic.hairlineBorder
                            },
                            animationSpec = tween(200),
                            label = "module_tab_border"
                        )
                        val textCol by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(200),
                            label = "module_tab_text"
                        )

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .pressScaleHaptic { activeModuleTab = idx },
                            shape = RoundedCornerShape(14.dp),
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
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = textCol,
                                    maxLines = 1,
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
                    targetState = activeModuleTab,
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
                        0 -> WhyQuestionsModule(
                            questions = result.questions,
                            isElder = activeProfile == UserProfile.ELDER_60
                        )
                        1 -> ActionPlanModule(
                            result = result,
                            isElder = activeProfile == UserProfile.ELDER_60
                        )
                        else -> MythAndSourcesModule(result = result)
                    }
                }
            }

            // 4. Alt Bölüm — Kaggle Veri Seti Köprüsü & Tek Tık ZIP Export
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AslenSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val insight = result.kaggleInsight
                    if (insight != null) {
                        KaggleBridgeSection(
                            insight = insight,
                            isDeepScience = activeProfile == UserProfile.DEEP_SCIENCE,
                            onOpenUrl = { url ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                            onCopyCode = { code ->
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("aslen_kaggle_code", code))
                            },
                            onExportKaggleZip = onExportKaggleZip
                        )
                    } else {
                        EditorialCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = KaggleIceBlue.copy(alpha = 0.28f),
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Text(
                                text = "KAGGLE VERİ SETİ KÖPRÜSÜ",
                                style = MaterialTheme.typography.labelSmall,
                                color = KaggleIceBlue
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Tüm analiz hafızanı tek tıkla Kaggle uyumlu ZIP paketi olarak dışa aktar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            AslenPrimaryButton(
                                text = "Kaggle ZIP Dışa Aktar",
                                icon = Icons.Rounded.Download,
                                fullWidth = true,
                                onClick = onExportKaggleZip
                            )
                        }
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
                            MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = AslenSpacing.screenHorizontal, vertical = 10.dp),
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
private fun WhyQuestionsModule(
    questions: List<QuestionItem>,
    isElder: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (questions.isEmpty()) {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Bu inceleme için ek merak sorusu oluşturulmadı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            questions.forEach { q ->
                EditorialQuestionDepthCard(q = q, isElder = isElder)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialQuestionDepthCard(
    q: QuestionItem,
    isElder: Boolean
) {
    var depth by remember(q.question) { mutableIntStateOf(0) }
    val depths = listOf("30 sn", "Orta", "Derin")

    EditorialCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = q.question,
            style = if (isElder) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))

        // Compact 30sn / Orta / Derin pill switcher
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, AslenThemeTokens.semantic.hairlineBorder, CircleShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            depths.forEachIndexed { idx, label ->
                val selected = depth == idx
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(200),
                    label = "depth_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "depth_fg"
                )
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .pressScaleHaptic { depth = idx },
                    shape = CircleShape,
                    color = bg,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        val answer = when (depth) {
            0 -> q.shortAnswer30s
            1 -> q.mediumAnswer
            else -> q.deepAnswer
        }
        AnimatedContent(
            targetState = answer,
            transitionSpec = {
                val bounce = spring<Float>(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
                (fadeIn(tween(220)) + androidx.compose.animation.scaleIn(initialScale = 0.98f, animationSpec = bounce)) togetherWith
                    fadeOut(tween(150))
            },
            label = "depth_answer"
        ) { text ->
            Text(
                text = text,
                style = if (isElder) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (q.whatIfNot.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ScienceEmerald.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, ScienceEmerald.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = ScienceEmerald,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "YA OLMASAYDI?",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScienceEmerald
                        )
                        Text(
                            text = q.whatIfNot,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (q.sources.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                q.sources.forEach { src ->
                    MetaChip(src)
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
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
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
private fun MythAndSourcesModule(result: AnalysisResult) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AslenVerdictCard(
            verdict = result.mythCheck.verdict,
            claim = result.mythCheck.claim,
            explanation = result.mythCheck.explanation,
            sources = emptyList()
        )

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
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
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
private fun KaggleBridgeSection(
    insight: KaggleInsight,
    isDeepScience: Boolean,
    onOpenUrl: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    onExportKaggleZip: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Native Ice Blue Kaggle Histogram Card
        KaggleHistogramCard(insight = insight)

        // One-tap Dataset Link & Kaggle ZIP Export Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AslenSecondaryButton(
                text = "Veri Seti",
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                onClick = { onOpenUrl(insight.url) },
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .pressScaleHaptic(onClick = onExportKaggleZip),
                shape = RoundedCornerShape(16.dp),
                color = KaggleIceBlue.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, KaggleIceBlue.copy(alpha = 0.45f)),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = KaggleIceBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Kaggle ZIP Export",
                        style = MaterialTheme.typography.labelLarge,
                        color = KaggleIceBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ML Problem Card Preview
        insight.mlCards.firstOrNull()?.let { card ->
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = KaggleIceBlue.copy(alpha = 0.2f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = KaggleIceBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "ML PROBLEM KARTI",
                        style = MaterialTheme.typography.labelSmall,
                        color = KaggleIceBlue
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = card.question,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${card.taskType} · Hedef: ${card.target}",
                    style = MaterialTheme.typography.bodySmall,
                    color = KaggleIceBlue
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Model: ${card.suggestedModel} · Metrik: ${card.evaluationMetric}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Extra code snippet for Deep Science profile
        if (isDeepScience) {
            insight.kaggleQueries.firstOrNull()?.let { qEx ->
                var copied by remember(qEx.codeSnippet) { mutableStateOf(false) }
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    borderColor = AslenThemeTokens.semantic.hairlineBorder,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = KaggleIceBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = qEx.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScaleHaptic {
                                    onCopyCode(qEx.codeSnippet)
                                    copied = true
                                },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = if (copied) ScienceEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (copied) "Kopyalandı" else "Kopyala",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (copied) ScienceEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = AslenThemeTokens.semantic.codeSurface
                    ) {
                        Text(
                            text = qEx.codeSnippet,
                            color = AslenThemeTokens.semantic.onCodeSurface,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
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
