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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenViewModel
import com.aslen.app.ui.components.LocalSpatialTilt
import com.aslen.app.ui.components.ProvideSpatialTilt
import com.aslen.app.ui.components.Volumetric3DStage
import com.aslen.app.ui.screens.CompareScreen
import com.aslen.app.ui.screens.ExploreScreen
import com.aslen.app.ui.screens.HistoryScreen
import com.aslen.app.ui.screens.ResultScreen
import com.aslen.app.ui.screens.SettingsScreen
import com.aslen.app.ui.theme.AslenTheme
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.WarningAmber
import com.aslen.app.ui.theme.parseHexColorSafe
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

                val targetStageAccent = if (activeResult != null) {
                    parseHexColorSafe(activeResult.vision.dominantHex, fallback = ScienceEmerald)
                } else {
                    when (navIndex) {
                        0 -> ScienceEmerald
                        1 -> KaggleIceBlue
                        2 -> WarningAmber
                        else -> ScienceEmerald
                    }
                }
                val stageAccent by animateColorAsState(
                    targetValue = targetStageAccent,
                    animationSpec = tween(520),
                    label = "volumetric_stage_accent"
                )

                ProvideSpatialTilt {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Volumetric3DStage(
                            accentColor = stageAccent,
                            modifier = Modifier.fillMaxSize()
                        )

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = Color.Transparent,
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
                                    val snackShape = RoundedCornerShape(16.dp)
                                    Surface(
                                        shape = snackShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = if (state.settings.darkTheme) 0.22f else 0.7f),
                                                    AslenThemeTokens.semantic.hairlineBorderStrong
                                                )
                                            )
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
                        ) { _ ->
                            AnimatedContent(
                                targetState = activeResult,
                                modifier = Modifier.fillMaxSize(),
                                transitionSpec = {
                                    val zSpring = spring<Float>(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    (scaleIn(initialScale = 0.94f, animationSpec = zSpring) + fadeIn(tween(220))) togetherWith
                                        (scaleOut(targetScale = 1.04f, animationSpec = zSpring) + fadeOut(tween(160)))
                                },
                                contentKey = { it != null },
                                label = "aslen_result_z_depth"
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
                                        }
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        AnimatedContent(
                                            targetState = navIndex,
                                            modifier = Modifier.fillMaxSize(),
                                            transitionSpec = {
                                                val zSpring = spring<Float>(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                                (scaleIn(initialScale = 0.94f, animationSpec = zSpring) + fadeIn(tween(220))) togetherWith
                                                    (scaleOut(targetScale = 1.04f, animationSpec = zSpring) + fadeOut(tween(160)))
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

                                        AslenObsidianBottomBar(
                                            selectedIndex = navIndex,
                                            profile = state.activeProfile,
                                            isDark = state.settings.darkTheme,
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
 * Floating 3D Spatial Pill Dock hovering above the system navigation bar.
 * Uses translucent obsidian glass, top specular rim lighting, an Emerald glow dot
 * under the active destination, and tactile 3D spring press-tilt transforms.
 */
@Composable
private fun AslenObsidianBottomBar(
    selectedIndex: Int,
    profile: UserProfile,
    isDark: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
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

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val spatialTilt = LocalSpatialTilt.current
    val dockShape = remember { RoundedCornerShape(28.dp) }
    val pedestalColor = if (isDark) Color(0xFF06070B) else Color(0xFFD1D5DB)
    val glassBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xF0232634),
                    Color(0xEB14161F),
                    Color(0xF00E1017)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xF5FFFFFF),
                    Color(0xECF4F4F6)
                )
            )
        }
    }
    val rimBrush = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.14f),
                if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f),
                if (isDark) Color.Black.copy(alpha = 0.50f) else Color.Black.copy(alpha = 0.10f)
            )
        )
    }
    val sheenCenter = (0.5f + spatialTilt.x * 0.30f).coerceIn(0.14f, 0.86f)
    val sheenBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0f to Color.Transparent,
            (sheenCenter - 0.24f).coerceIn(0f, 1f) to Color.Transparent,
            sheenCenter to Color.White.copy(alpha = if (isDark) 0.44f else 0.85f),
            (sheenCenter + 0.24f).coerceIn(0f, 1f) to Color.Transparent,
            1f to Color.Transparent
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer 3D Extruded Pedestal Ledge (4.dp shaded bottom thickness + ambient drop shadow)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    cameraDistance = 14f * density.density
                    rotationY = spatialTilt.x * 2.2f
                    rotationX = -spatialTilt.y * 1.4f
                }
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    ambientColor = Color.Black,
                    spotColor = Color(0xCC000000),
                    clip = false
                )
                .clip(dockShape)
                .background(pedestalColor)
                .padding(bottom = 4.dp)
        ) {
            // Raised Top Volumetric Glass Face
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(dockShape)
                    .background(glassBrush)
                    .border(width = 1.5.dp, brush = rimBrush, shape = dockShape)
            ) {
                // Live LocalSpatialTilt top specular sheen line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .padding(horizontal = 20.dp)
                        .align(Alignment.TopCenter)
                        .background(sheenBrush)
                )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    val selected = selectedIndex == index
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.93f else if (selected) 1.02f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dock_scale"
                    )
                    val pressTiltX by animateFloatAsState(
                        targetValue = if (isPressed) -9f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dock_tilt_x"
                    )
                    val pressTiltY by animateFloatAsState(
                        targetValue = if (isPressed) {
                            when (index) {
                                0 -> -4f
                                destinations.lastIndex -> 4f
                                else -> 0f
                            }
                        } else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dock_tilt_y"
                    )
                    val liftY by animateFloatAsState(
                        targetValue = if (isPressed) 2f else if (selected) -1.5f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dock_lift_y"
                    )

                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(220),
                        label = "nav_pill_bg"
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
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 14.dp else 4.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav_glow_dot_w"
                    )

                    val itemShape = remember { RoundedCornerShape(22.dp) }
                    val itemBorder = if (selected) {
                        Brush.verticalGradient(
                            listOf(
                                if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.12f),
                                if (isDark) ScienceEmerald.copy(alpha = 0.28f) else ScienceEmerald.copy(alpha = 0.35f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                cameraDistance = 14f * density.density
                                scaleX = pressScale
                                scaleY = pressScale
                                rotationX = pressTiltX
                                rotationY = pressTiltY
                                translationY = liftY * density.density
                            }
                            .clip(itemShape)
                            .background(pillColor)
                            .border(width = 1.dp, brush = itemBorder, shape = itemShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = TextUnit.Unspecified
                                ),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            // Crisp Emerald glow dot under active tab
                            Box(
                                modifier = Modifier.size(width = 24.dp, height = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 24.dp, height = 6.dp)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(
                                                        ScienceEmerald.copy(alpha = 0.55f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(width = dotWidth, height = 3.dp)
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
    }
}
