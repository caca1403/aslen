package com.aslen.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aslen.app.ui.AslenViewModel
import com.aslen.app.ui.screens.CompareScreen
import com.aslen.app.ui.screens.ExploreScreen
import com.aslen.app.ui.screens.HistoryScreen
import com.aslen.app.ui.screens.OnboardingScreen
import com.aslen.app.ui.screens.ResultScreen
import com.aslen.app.ui.screens.SettingsScreen
import com.aslen.app.ui.theme.AslenTheme
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceGlass
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikSage
import kotlinx.coroutines.launch
import java.io.File

private enum class TopNavTab(val label: String, val icon: ImageVector) {
    EXPLORE("Keşfet", Icons.Rounded.AutoAwesome),
    COMPARE("Kıyasla", Icons.Rounded.CompareArrows),
    HISTORY("Hafıza", Icons.Rounded.History),
    SETTINGS("Ayarlar", Icons.Rounded.Settings)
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
        darkTheme = true,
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
                        onBack = { vm.closeResult() },
                        onMessage = { vm.showMessage(it) }
                    )
                }

                else -> {
                    val activeTab = TopNavTab.entries[navIndex.coerceIn(0, TopNavTab.entries.lastIndex)]
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(110)) },
                        label = "root_tab_switch"
                    ) { tab ->
                        when (tab) {
                            TopNavTab.EXPLORE -> ExploreScreen(
                                activeProfile = state.activeProfile,
                                settings = state.settings,
                                isAnalyzing = state.isAnalyzing,
                                analyzeStepIndex = state.analyzeStepIndex,
                                analyzeStepText = state.analyzeStepText,
                                history = state.history,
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

                    // Bottom Floating Dock — hides gracefully while keyboard is open
                    AnimatedVisibility(
                        visible = !imeVisible,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(120)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        AslenTubikBottomBar(
                            selectedIndex = activeTab.ordinal,
                            onSelect = { navIndex = it }
                        )
                    }
                }
            }

            // Snackbar positioned cleanly above floating dock or audio bar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (showOnboarding || imeVisible) 16.dp else 88.dp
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

@Composable
private fun AslenTubikBottomBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val tabs = TopNavTab.entries
    val density = LocalDensity.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceGlass,
        border = BorderStroke(1.dp, HairlineBorderStrong),
        shadowElevation = 8.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .selectableGroup()
        ) {
            val slotWidth = maxWidth / tabs.size
            val pillWidth = (slotWidth - 4.dp).coerceAtLeast(48.dp)
            val targetOffsetX = slotWidth * selectedIndex + (slotWidth - pillWidth) / 2f
            val indicatorOffset by animateDpAsState(
                targetValue = targetOffsetX,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dock_pill_offset"
            )

            // Smooth sliding GPU-translated active indicator pill
            Box(
                modifier = Modifier
                    .width(pillWidth)
                    .height(48.dp)
                    .graphicsLayer {
                        translationX = with(density) { indicatorOffset.toPx() }
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(TubikSage)
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, tab ->
                    val isSelected = idx == selectedIndex
                    val ink = if (isSelected) TubikInk else TextSecondary
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelect(idx) }
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            },
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(19.dp)
                        )
                        if (isSelected) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ink,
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
