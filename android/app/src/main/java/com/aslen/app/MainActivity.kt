package com.aslen.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenViewModel
import com.aslen.app.ui.components.TubikAtmosphericBackdrop
import com.aslen.app.ui.screens.CompareScreen
import com.aslen.app.ui.screens.ExploreScreen
import com.aslen.app.ui.screens.HistoryScreen
import com.aslen.app.ui.screens.OnboardingScreen
import com.aslen.app.ui.screens.ResultScreen
import com.aslen.app.ui.screens.SettingsScreen
import com.aslen.app.ui.theme.AslenTheme
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: AslenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsState()
            val isSpeaking by viewModel.ttsManager.isSpeaking.collectAsState()
            var navIndex by remember { mutableIntStateOf(0) }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.snackbarMessage) {
                state.snackbarMessage?.let {
                    snackbarHostState.showSnackbar(it)
                    viewModel.clearSnackbar()
                }
            }

            AslenTheme(
                darkTheme = state.settings.darkTheme,
                profile = state.activeProfile
            ) {
                AnimatedContent(
                    targetState = state.settings.hasCompletedOnboarding,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg),
                    transitionSpec = {
                        fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                    },
                    label = "aslen_onboarding_gate"
                ) { hasOnboarded ->
                    if (!hasOnboarded) {
                        OnboardingScreen(
                            onComplete = { viewModel.completeOnboarding() }
                        )
                    } else {
                        val activeResult = state.currentResult

                        BackHandler(enabled = activeResult != null) {
                            viewModel.closeResult()
                        }
                        BackHandler(enabled = activeResult == null && navIndex != 0) {
                            navIndex = 0
                        }

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = ObsidianBg,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .padding(
                                            start = 20.dp,
                                            end = 20.dp,
                                            bottom = if (activeResult != null) 92.dp else 98.dp
                                        )
                                ) { data ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = AslenThemeTokens.semantic.hairlineBorderStrong
                                        ),
                                        shadowElevation = 0.dp,
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(TubikCoral)
                                            )
                                            Text(
                                                text = data.visuals.message,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        ) { _ ->
                            AnimatedContent(
                                targetState = activeResult,
                                modifier = Modifier.fillMaxSize(),
                                transitionSpec = {
                                    val slideSpring = spring<IntOffset>(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    val scaleSpring = spring<Float>(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    if (targetState != null) {
                                        (slideInVertically(animationSpec = slideSpring) { it / 7 } +
                                            scaleIn(initialScale = 0.94f, animationSpec = scaleSpring) +
                                            fadeIn(tween(240))) togetherWith
                                            (scaleOut(targetScale = 0.95f, animationSpec = scaleSpring) +
                                                fadeOut(tween(180)))
                                    } else {
                                        (scaleIn(initialScale = 0.95f, animationSpec = scaleSpring) +
                                            fadeIn(tween(220))) togetherWith
                                            (slideOutVertically(animationSpec = slideSpring) { it / 7 } +
                                                scaleOut(targetScale = 0.96f, animationSpec = scaleSpring) +
                                                fadeOut(tween(180)))
                                    }
                                },
                                contentKey = { it != null },
                                label = "aslen_result_transition"
                            ) { currentRes ->
                                if (currentRes != null) {
                                    ResultScreen(
                                        result = currentRes,
                                        bitmap = state.currentBitmap,
                                        activeProfile = state.activeProfile,
                                        isSpeaking = isSpeaking,
                                        onBack = { viewModel.closeResult() },
                                        onSelectProfile = { viewModel.selectProfile(it) },
                                        onToggleSpeak = {
                                            if (isSpeaking) viewModel.ttsManager.stop()
                                            else viewModel.speakCurrentResult()
                                        },
                                        onGeneratePosterFile = { viewModel.createPosterFile() },
                                        onSharePosterFile = { file ->
                                            shareFile(file, "image/png", "Aslen İnfografik Poster")
                                        },
                                        onExportKaggleZip = {
                                            lifecycleScope.launch {
                                                val zip = viewModel.createKaggleZipFile()
                                                if (zip != null) shareFile(zip, "application/zip", "Aslen Kaggle Veri Seti")
                                            }
                                        },
                                        ttsSpeedOverride = state.ttsSpeedOverride,
                                        onCycleTtsSpeed = { viewModel.cycleTtsSpeed() },
                                        onAskFollowUp = { viewModel.askFollowUpOnCurrentPhoto(it) },
                                        onSendToCompare = {
                                            if (viewModel.sendCurrentPhotoToCompareA()) {
                                                navIndex = 1
                                            }
                                        }
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        val backdropDrawable = when (navIndex) {
                                            0 -> R.drawable.aslen_hero_3d
                                            1 -> R.drawable.vibe_compare_stage_3d
                                            2 -> R.drawable.vibe_kaggle_studio_3d
                                            else -> R.drawable.vibe_hero_lens_3d
                                        }
                                        val backdropAccent = when (navIndex) {
                                            0 -> TubikSage
                                            1 -> TubikCoral
                                            2 -> TubikPeriwinkle
                                            else -> TubikSage
                                        }
                                        val backdropSecondary = when (navIndex) {
                                            0 -> TubikIceBlue
                                            1 -> TubikYellow
                                            2 -> TubikIceBlue
                                            else -> TubikYellow
                                        }
                                        val backdropAlpha = when (navIndex) {
                                            0 -> 0.46f
                                            1 -> 0.44f
                                            2 -> 0.42f
                                            else -> 0.40f
                                        }

                                        TubikAtmosphericBackdrop(
                                            drawableRes = backdropDrawable,
                                            accentColor = backdropAccent,
                                            secondaryAccent = backdropSecondary,
                                            imageAlpha = backdropAlpha
                                        )

                                        AnimatedContent(
                                            targetState = navIndex,
                                            modifier = Modifier.fillMaxSize(),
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
                                                (slideInHorizontally(animationSpec = slideSpring) { (it * 0.26f * dir).toInt() } +
                                                    scaleIn(initialScale = 0.94f, animationSpec = scaleSpring) +
                                                    fadeIn(tween(240))) togetherWith
                                                    (slideOutHorizontally(animationSpec = slideSpring) { (-it * 0.18f * dir).toInt() } +
                                                        scaleOut(targetScale = 0.96f, animationSpec = scaleSpring) +
                                                        fadeOut(tween(170)))
                                            },
                                            label = "aslen_main_tab"
                                        ) { tab ->
                                            when (tab) {
                                                0 -> ExploreScreen(
                                                    state = state,
                                                    samples = viewModel.sampleScenarios,
                                                    onSelectProfile = { viewModel.selectProfile(it) },
                                                    onImagePicked = { uri, q -> viewModel.analyzeImageUri(uri, q) },
                                                    onAskText = { viewModel.analyzeTextOnly(it) },
                                                    onRunSample = { viewModel.runSampleScenario(it) },
                                                    onSaveSettings = { viewModel.updateSettings(it) },
                                                    onOpenHistoryItem = { viewModel.openFromHistory(it) }
                                                )
                                                1 -> CompareScreen(
                                                    state = state,
                                                    onPickImage = { isA, uri -> viewModel.setCompareImage(isA, uri) },
                                                    onRunCompare = { viewModel.runCompare(it) },
                                                    onSwapImages = { viewModel.swapCompareImages() },
                                                    onClearCompare = { viewModel.clearCompare() }
                                                )
                                                2 -> HistoryScreen(
                                                    state = state,
                                                    onOpenItem = { viewModel.openFromHistory(it) },
                                                    onDeleteItem = { viewModel.deleteFromHistory(it) },
                                                    onExportKaggleZip = {
                                                        lifecycleScope.launch {
                                                            val zip = viewModel.createKaggleZipFile()
                                                            if (zip != null) shareFile(zip, "application/zip", "Aslen Kaggle Veri Seti")
                                                        }
                                                    }
                                                )
                                                3 -> SettingsScreen(
                                                    settings = state.settings,
                                                    profile = state.activeProfile,
                                                    onSave = { viewModel.updateSettings(it) },
                                                    onReplayOnboarding = { viewModel.replayOnboarding() }
                                                )
                                            }
                                        }

                                        AslenTubikBottomBar(
                                            selectedIndex = navIndex,
                                            profile = state.activeProfile,
                                            onSelect = { navIndex = it },
                                            modifier = Modifier.align(Alignment.BottomCenter)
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

    private fun shareFile(file: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, title))
    }
}

private data class NavDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Tubik-inspired floating capsule bottom dock.
 * #1C1C1E capsule (32dp radius, 1dp White 0.10f border) with 4 minimalist icons;
 * active tab sits inside a soft TubikIceBlue (#C5E5EE) rounded pill with dark #141414 icon.
 */
@Composable
private fun AslenTubikBottomBar(
    selectedIndex: Int,
    profile: UserProfile,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val destinations = remember(profile) {
        val labels = when (profile) {
            UserProfile.CHILD -> listOf("Keşfet", "Kıyasla", "Hafıza", "Ayarlar")
            UserProfile.ELDER_60 -> listOf("Keşfet", "Kıyasla", "Hafıza", "Ayarlar")
            else -> listOf("Keşfet", "Kıyasla", "Hafıza", "Ayarlar")
        }
        listOf(
            NavDestination(labels[0], Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
            NavDestination(labels[1], Icons.Rounded.Compare, Icons.Outlined.Compare),
            NavDestination(labels[2], Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen),
            NavDestination(labels[3], Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    val haptic = LocalHapticFeedback.current
    val dockShape = remember { RoundedCornerShape(32.dp) }
    val activePillShape = remember { RoundedCornerShape(22.dp) }
    val capsuleBg = Color(0xFF1C1C1E)
    val capsuleBorder = Color.White.copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(capsuleBg)
                .border(width = 1.dp, color = capsuleBorder, shape = dockShape)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            val slotWidth = maxWidth / destinations.size
            val pillWidth = (slotWidth - 8.dp).coerceAtLeast(52.dp)
            val indicatorOffsetX by animateDpAsState(
                targetValue = slotWidth * selectedIndex + (slotWidth - pillWidth) / 2f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "tubik_dock_glide_x"
            )

            // Gliding TubikIceBlue pill indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffsetX)
                    .width(pillWidth)
                    .height(44.dp)
                    .clip(activePillShape)
                    .background(TubikIceBlue)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    val selected = selectedIndex == index
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val iconScale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.86f
                            selected -> 1.12f
                            else -> 0.96f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tubik_dock_scale"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) TubikInk else Color(0xFF9A9AA2),
                        animationSpec = tween(220),
                        label = "tubik_dock_icon"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = iconTint,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }
}
