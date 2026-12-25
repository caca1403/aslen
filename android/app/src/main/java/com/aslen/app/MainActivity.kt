package com.aslen.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenViewModel
import com.aslen.app.ui.screens.*
import com.aslen.app.ui.theme.AslenTheme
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
                        onSharePoster = {
                            lifecycleScope.launch {
                                val file = viewModel.createPosterFile()
                                if (file != null) shareFile(file, "image/png", "Aslen İnfografik Poster")
                            }
                        }
                    )
                } else {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            AslenNavigationBar(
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
                                .padding(innerPadding),
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                ((slideInHorizontally(initialOffsetX = { it / 5 * dir }) + fadeIn())
                                    togetherWith (slideOutHorizontally(targetOffsetX = { -it / 5 * dir }) + fadeOut()))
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
                                    onRunSample = { viewModel.runSampleScenario(it) }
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
private fun AslenNavigationBar(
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

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = selectedIndex == index
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(index) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
