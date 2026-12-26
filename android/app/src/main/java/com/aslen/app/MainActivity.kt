package com.aslen.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aslen.app.ui.AslenViewModel
import com.aslen.app.ui.components.MistyFoldPageHost
import com.aslen.app.ui.components.SculptedOpticalDock
import com.aslen.app.ui.screens.CompareScreen
import com.aslen.app.ui.screens.ExploreScreen
import com.aslen.app.ui.screens.HistoryScreen
import com.aslen.app.ui.screens.OnboardingScreen
import com.aslen.app.ui.screens.ResultScreen
import com.aslen.app.ui.screens.SettingsScreen
import com.aslen.app.ui.theme.AslenTheme
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import kotlinx.coroutines.launch
import java.io.File

private enum class TopNavTab {
    EXPLORE,
    COMPARE,
    HISTORY,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AslenAppRoot(
                onShareFile = { file, mimeType -> shareFile(file, mimeType) }
            )
        }
    }

    private fun shareFile(file: File, mimeType: String): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Paylaş"))
        true
    }.getOrDefault(false)
}

@Composable
private fun AslenAppRoot(
    onShareFile: (File, String) -> Boolean,
    vm: AslenViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    val isSpeaking by vm.ttsManager.isSpeaking.collectAsState()
    val isSynthesizing by vm.ttsManager.isSynthesizing.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var navIndex by rememberSaveable { mutableIntStateOf(0) }
    var cameraTriggerToken by rememberSaveable { mutableIntStateOf(0) }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnackbar()
    }

    val safeShareFile: (File, String) -> Unit = { file, mime ->
        if (!onShareFile(file, mime)) {
            vm.showMessage("Paylaşım penceresi açılamadı")
        }
    }

    val exportZipAction: () -> Unit = {
        if (state.history.isEmpty()) {
            vm.showMessage("Dışa aktarılacak kayıt yok")
        } else {
            scope.launch {
                val zip = vm.createKaggleZipFile()
                if (zip != null) {
                    safeShareFile(zip, "application/zip")
                } else {
                    vm.showMessage("ZIP paketi hazırlanamadı")
                }
            }
        }
    }

    AslenTheme(
        profile = state.activeProfile
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            val showOnboarding = !state.settings.hasCompletedOnboarding || state.isReplayingOnboarding
            val activeResult = state.currentResult

            when {
                showOnboarding -> {
                    OnboardingScreen(
                        isReplay = state.isReplayingOnboarding,
                        onFinish = { vm.completeOnboarding() },
                        onDismissReplay = { vm.dismissOnboardingReplay() }
                    )
                }

                activeResult != null -> {
                    ResultScreen(
                        result = activeResult,
                        bitmap = state.currentBitmap,
                        activeProfile = state.activeProfile,
                        isSpeaking = isSpeaking,
                        isSynthesizing = isSynthesizing,
                        isAnalyzing = state.isAnalyzing,
                        isScanningKaggle = state.isScanningKaggle,
                        activeTtsRate = state.ttsSpeedOverride ?: state.activeProfile.ttsRate,
                        checkedSteps = state.checkedStepsByResult[activeResult.id].orEmpty(),
                        onToggleStep = { idx -> vm.toggleActionStep(activeResult.id, idx) },
                        onSelectProfile = { vm.selectProfile(it) },
                        onToggleSpeak = {
                            if (isSpeaking) vm.ttsManager.stop() else vm.speakCurrentResult()
                        },
                        onCycleSpeed = { vm.cycleTtsSpeed() },
                        onFollowUp = { q -> vm.askFollowUpOnCurrentPhoto(q) },
                        onSendToCompare = {
                            if (vm.sendCurrentPhotoToCompareA()) {
                                navIndex = TopNavTab.COMPARE.ordinal
                            }
                        },
                        onGeneratePoster = { vm.createPosterFile() },
                        onShareFile = safeShareFile,
                        onExportKaggleZip = exportZipAction,
                        onScanKaggle = { vm.scanKaggleForCurrentResult() },
                        onBack = { vm.closeResult() },
                        onMessage = { vm.showMessage(it) }
                    )
                }

                else -> {
                    val activeTab = TopNavTab.entries[navIndex.coerceIn(0, TopNavTab.entries.lastIndex)]
                    val dockAccent = when (activeTab) {
                        TopNavTab.EXPLORE -> TubikSage
                        TopNavTab.COMPARE -> TubikPeriwinkle
                        TopNavTab.HISTORY -> TubikYellow
                        TopNavTab.SETTINGS -> TubikIceBlue
                    }

                    MistyFoldPageHost(
                        targetState = activeTab,
                        orderOf = { it.ordinal },
                        modifier = Modifier.fillMaxSize()
                    ) { tab ->
                        when (tab) {
                            TopNavTab.EXPLORE -> ExploreScreen(
                                activeProfile = state.activeProfile,
                                settings = state.settings,
                                isAnalyzing = state.isAnalyzing,
                                analyzeStepIndex = state.analyzeStepIndex,
                                analyzeStepText = state.analyzeStepText,
                                history = state.history,
                                autoLaunchCameraToken = cameraTriggerToken,
                                onSelectProfile = { vm.selectProfile(it) },
                                onSaveSettings = { vm.updateSettings(it) },
                                onAnalyzeImage = { uri, q -> vm.analyzeImageUri(uri, q) },
                                onAnalyzeText = { q -> vm.analyzeTextOnly(q) },
                                onCancelAnalysis = { vm.cancelAnalysis() },
                                onOpenHistoryItem = { vm.openFromHistory(it) },
                                onOpenAllHistory = { navIndex = TopNavTab.HISTORY.ordinal },
                                onMessage = { vm.showMessage(it) }
                            )

                            TopNavTab.COMPARE -> CompareScreen(
                                bitmapA = state.compareBitmapA,
                                bitmapB = state.compareBitmapB,
                                goal = state.compareGoal,
                                activeProfile = state.activeProfile,
                                isComparing = state.isComparing,
                                compareResult = state.compareResult,
                                compareError = state.compareError,
                                onGoalChange = { vm.updateCompareGoal(it) },
                                onPickImage = { isA, uri -> vm.setCompareImage(isA, uri) },
                                onRemoveImage = { isA -> vm.removeCompareImage(isA) },
                                onSwapImages = { vm.swapCompareImages() },
                                onClearAll = { vm.clearCompare() },
                                onRunCompare = { g -> vm.runCompare(g) },
                                onMessage = { vm.showMessage(it) }
                            )

                            TopNavTab.HISTORY -> HistoryScreen(
                                history = state.history,
                                activeProfile = state.activeProfile,
                                isExportingZip = state.isExportingZip,
                                onOpenItem = { vm.openFromHistory(it) },
                                onDeleteItem = { vm.deleteFromHistory(it) },
                                onExportKaggleZip = exportZipAction,
                                onStartFirstDiscovery = { navIndex = TopNavTab.EXPLORE.ordinal }
                            )

                            TopNavTab.SETTINGS -> SettingsScreen(
                                settings = state.settings,
                                onSaveConnection = { vm.updateSettings(it) },
                                onAutoSpeakChange = { vm.updateAutoSpeakElder(it) },
                                onDefaultProfileChange = { vm.updateDefaultProfile(it) },
                                onReplayOnboarding = { vm.replayOnboarding() }
                            )
                        }
                    }

                    // Sculpted Optical Notch Dock — icon-only wings + elevated shutter orb
                    AnimatedVisibility(
                        visible = !imeVisible,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(120)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        SculptedOpticalDock(
                            selectedIndex = activeTab.ordinal,
                            accentColor = dockAccent,
                            onSelect = { navIndex = it },
                            onLensClick = {
                                navIndex = TopNavTab.EXPLORE.ordinal
                                cameraTriggerToken++
                            }
                        )
                    }
                }
            }

            // Snackbar positioned cleanly above sculpted dock or audio bar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (showOnboarding || imeVisible) 16.dp else 104.dp
                    )
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceCard,
                    contentColor = TextPrimary,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    }
}
