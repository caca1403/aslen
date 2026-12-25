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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenViewModel
import com.aslen.app.ui.components.FullAppThreeDBackdrop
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
            val isDark = state.activeProfile != UserProfile.ELDER_60 && state.settings.darkTheme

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

                // Sistem geri tuşu / gesture back: uygulamadan çıkmak yerine üst ekrana/Keşfet'e döner
                BackHandler(enabled = activeResult != null) {
                    viewModel.closeResult()
                }
                BackHandler(enabled = activeResult == null && navIndex != 0) {
                    navIndex = 0
                }

                val activeSceneMode = when {
                    activeResult != null -> "result"
                    navIndex == 1 -> "compare"
                    navIndex == 2 -> "history"
                    navIndex == 3 -> "settings"
                    else -> "explore"
                }

                FullAppThreeDBackdrop(
                    sceneMode = activeSceneMode,
                    isDark = isDark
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
                            onSharePoster = {
                                lifecycleScope.launch {
                                    val file = viewModel.createPosterFile()
                                    if (file != null) shareFile(file, "image/png", "Aslen İnfografik Poster")
                                }
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            AnimatedContent(
                                targetState = navIndex,
                                transitionSpec = {
                                    // Menüler arası geçiş: sekmeye doğru kayarak + yumuşayarak
                                    val yon = if (targetState > initialState) 1 else -1
                                    ((slideInHorizontally(initialOffsetX = { it / 3 * yon }) + fadeIn())
                                        togetherWith (slideOutHorizontally(targetOffsetX = { -it / 3 * yon }) + fadeOut()))
                                },
                                label = "tab_transition"
                            ) { tab ->
                                when (tab) {
                                    0 -> ExploreScreen(
                                        state = state,
                                        samples = viewModel.sampleScenarios,
                                        onSelectProfile = { viewModel.selectProfile(it) },
                                        onImagePicked = { uri, q -> viewModel.analyzeImageUri(uri, q) },
                                        onCameraCaptured = { bmp, q -> viewModel.analyzeBitmap(bmp, q) },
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

                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 84.dp)
                            )

                            FileTabBar(
                                selectedIndex = navIndex,
                                isDark = isDark,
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

/**
 * Dosya sekmeli alt bar: yüzen cam hap DEĞİL, tabana yapışık düz bar.
 * Seçim, dolu hapla değil üst kenardaki kısa mürekkep çizgisiyle gösterilir.
 */
@Composable
private fun FileTabBar(
    selectedIndex: Int,
    isDark: Boolean,
    profile: UserProfile,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Menü isimleri profile göre değişir: çocuk teknik kelime görmez.
    val labels = when (profile) {
        UserProfile.CHILD -> listOf("Bak", "İki Resmi Gör", "Sakladıklarım", "Ayarlar")
        UserProfile.ELDER_60 -> listOf("Fotoğraf", "Karşılaştır", "Kayıtlarım", "Ayarlar")
        else -> listOf("İncele", "Kıyasla", "Dosyalarım", "Ayarlar")
    }
    val icons = listOf(
        Icons.Rounded.Explore,
        Icons.Rounded.Compare,
        Icons.Rounded.History,
        Icons.Rounded.Settings
    )
    val items = labels.zip(icons)

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            color = if (isDark) com.aslen.app.ui.theme.AslenColors.DarkLine
            else com.aslen.app.ui.theme.AslenColors.PaperLine,
            thickness = 1.dp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, (label, icon) ->
                FileTabItem(
                    label = label,
                    icon = icon,
                    selected = selectedIndex == idx,
                    isDark = isDark,
                    onClick = { onSelect(idx) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FileTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = when {
        selected -> MaterialTheme.colorScheme.primary
        isDark -> com.aslen.app.ui.theme.AslenColors.DarkMuted
        else -> com.aslen.app.ui.theme.AslenColors.InkMuted
    }

    Column(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(3.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    RoundedCornerShape(2.dp)
                )
        )
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold
            else androidx.compose.ui.text.font.FontWeight.Medium
        )
    }
}
