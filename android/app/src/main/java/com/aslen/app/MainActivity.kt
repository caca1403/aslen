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
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenViewModel
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.screens.CompareScreen
import com.aslen.app.ui.screens.ExploreScreen
import com.aslen.app.ui.screens.HistoryScreen
import com.aslen.app.ui.screens.ResultScreen
import com.aslen.app.ui.screens.SettingsScreen
import com.aslen.app.ui.theme.AslenTheme
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ScienceEmerald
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
                val activeResult = state.currentResult

                BackHandler(enabled = activeResult != null) {
                    viewModel.closeResult()
                }
                BackHandler(enabled = activeResult == null && navIndex != 0) {
                    navIndex = 0
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    if (activeResult != null) {
                        ResultScreen(
                            result = activeResult,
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
                            }
                        )
                    } else {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                AslenObsidianBottomBar(
                                    selectedIndex = navIndex,
                                    profile = state.activeProfile,
                                    onSelect = { navIndex = it }
                                )
                            }
                        ) { innerPadding ->
                            AnimatedContent(
                                targetState = navIndex,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = innerPadding.calculateBottomPadding()),
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    val springSpec = spring<androidx.compose.ui.unit.IntOffset>(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    (slideInHorizontally(springSpec) { it / 6 * dir } + fadeIn(tween(220))) togetherWith
                                        (slideOutHorizontally(springSpec) { -it / 6 * dir } + fadeOut(tween(150)))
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
                                        onSaveSettings = { viewModel.updateSettings(it) }
                                    )
                                    1 -> CompareScreen(
                                        state = state,
                                        onPickImage = { isA, uri -> viewModel.setCompareImage(isA, uri) },
                                        onRunCompare = { viewModel.runCompare(it) }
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
                                        onSave = { viewModel.updateSettings(it) }
                                    )
                                }
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = if (activeResult != null) 88.dp else 80.dp
                            )
                    ) { data ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorderStrong),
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
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(ScienceEmerald)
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

@Composable
private fun AslenObsidianBottomBar(
    selectedIndex: Int,
    profile: UserProfile,
    onSelect: (Int) -> Unit
) {
    val destinations = remember(profile) {
        val labels = when (profile) {
            UserProfile.CHILD -> listOf("Keşfet", "Kıyasla", "Kayıtlar", "Ayarlar")
            UserProfile.ELDER_60 -> listOf("Fotoğraf", "Kıyasla", "Kayıtlar", "Ayarlar")
            else -> listOf("Keşfet", "Kıyasla", "Hafıza", "Ayarlar")
        }
        listOf(
            NavDestination(labels[0], Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
            NavDestination(labels[1], Icons.Rounded.Compare, Icons.Outlined.Compare),
            NavDestination(labels[2], Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen),
            NavDestination(labels[3], Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = AslenThemeTokens.semantic.hairlineBorder
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    val selected = selectedIndex == index
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(220),
                        label = "nav_pill_bg"
                    )
                    val borderCol by animateColorAsState(
                        targetValue = if (selected) {
                            AslenThemeTokens.semantic.hairlineBorder
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(220),
                        label = "nav_pill_border"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(220),
                        label = "nav_tint"
                    )

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .pressScaleHaptic { onSelect(index) },
                        shape = RoundedCornerShape(14.dp),
                        color = pillColor,
                        border = BorderStroke(1.dp, borderCol),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = androidx.compose.ui.unit.TextUnit.Unspecified
                                ),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = if (selected) 12.dp else 4.dp, height = 2.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) ScienceEmerald else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
    }
}
