package com.aslen.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aslen.app.R
import com.aslen.app.model.AppSettings
import com.aslen.app.model.SampleScenario
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AnalysisShimmerSkeleton
import com.aslen.app.ui.components.AslenIconPillButton
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenSecondaryButton
import com.aslen.app.ui.components.ProfilePillSelector
import com.aslen.app.ui.components.QuickApiSettingsSheet
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.WarningAmber
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    state: AslenUiState,
    samples: List<SampleScenario>,
    onSelectProfile: (UserProfile) -> Unit,
    onImagePicked: (Uri, String) -> Unit,
    onAskText: (String) -> Unit,
    onRunSample: (SampleScenario) -> Unit,
    onSaveSettings: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    var queryText by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showQuickApiSheet by remember { mutableStateOf(false) }

    val hasRemoteEngine = remember(state.settings.geminiApiKey, state.settings.workerUrl) {
        state.settings.geminiApiKey.isNotBlank() || state.settings.workerUrl.isNotBlank()
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImagePicked(uri, queryText)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onImagePicked(uri, queryText)
        }
    }

    fun launchFullResCamera() {
        runCatching {
            val photoFile = File(context.cacheDir, "aslen_cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchFullResCamera()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1) Full-bleed Visual Editorial Hero fading seamlessly into Obsidian canvas
        item {
            val bgColor = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(316.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.aslen_hero_3d),
                    contentDescription = "Aslen görsel keşif kapağı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Top scrim for crisp wordmark + status bar legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.68f),
                                    Color.Black.copy(alpha = 0.24f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // Bottom editorial fade into exact background surface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.48f to bgColor.copy(alpha = 0.72f),
                                    1f to bgColor
                                )
                            )
                        )
                )

                // Minimal Top Overlay Row (Zero bulky TopAppBar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = AslenSpacing.screenHorizontal, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ASLEN",
                            style = MaterialTheme.typography.titleMedium.copy(
                                letterSpacing = 3.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFAFAFA)
                        )
                        // Subtle live engine indicator (1 tap opens QuickApiSettingsSheet)
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScaleHaptic { showQuickApiSheet = true },
                            shape = CircleShape,
                            color = Color(0x99121216),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (hasRemoteEngine) ScienceEmerald else WarningAmber)
                                )
                                Text(
                                    text = if (hasRemoteEngine) "Gemini API" else "Yerel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFFFAFAFA).copy(alpha = 0.92f),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    AslenIconPillButton(
                        icon = Icons.Rounded.Key,
                        contentDescription = "Gemini API ve Worker ayarları",
                        onClick = { showQuickApiSheet = true },
                        tint = Color(0xFFFAFAFA),
                        containerColor = Color(0x99121216),
                        borderColor = Color.White.copy(alpha = 0.16f)
                    )
                }

                // Bottom Editorial Title Overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = AslenSpacing.screenHorizontal)
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "GÖRSEL BİLİM & DOĞRULAMA",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScienceEmerald
                    )
                    Text(
                        text = "Her şeyin aslı,\ntek karede.",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    AnimatedContent(
                        targetState = state.activeProfile,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        label = "hero_subtitle"
                    ) { profile ->
                        Text(
                            text = when (profile) {
                                UserProfile.CHILD -> "Bir resim çek veya merakını yaz; hikâye gibi anlatalım."
                                UserProfile.ELDER_60 -> "Fotoğraf çekin ya da sorunuzu yazın; büyük ve sesli okuyalım."
                                UserProfile.QUICK_20S -> "Fotoğraf veya iddia ver; 20 saniyede net özet al."
                                UserProfile.DEEP_SCIENCE -> "Cihaz içi ölçüm, Kaggle dağılımı ve kaynaklı mekanizma."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2) Horizontal Minimal Profile Pill Selector
        item {
            ProfilePillSelector(
                activeProfile = state.activeProfile,
                onSelect = onSelectProfile,
                contentPadding = PaddingValues(horizontal = AslenSpacing.screenHorizontal),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 3) Smoothly swapped Action Zone <-> Shimmer Analysis Skeleton (Zero Spinners)
        item {
            AnimatedContent(
                targetState = state.isAnalyzing,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AslenSpacing.screenHorizontal),
                transitionSpec = {
                    val bounce = spring<Float>(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = bounce)) togetherWith
                        fadeOut(tween(180))
                },
                label = "explore_analysis_state"
            ) { analyzing ->
                if (analyzing) {
                    AnalysisShimmerSkeleton(
                        stepIndex = state.analyzeStepIndex + 1,
                        stepText = state.analyzeStepText.ifBlank { "Görüntü ve kaynaklar inceleniyor…" }
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        // Primary / Secondary Action Row
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AslenPrimaryButton(
                                    text = if (state.activeProfile == UserProfile.CHILD) "Resim Çek" else "Fotoğraf Çek",
                                    icon = Icons.Rounded.CameraAlt,
                                    onClick = {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) launchFullResCamera()
                                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    modifier = Modifier.weight(1.38f)
                                )
                                AslenSecondaryButton(
                                    text = "Galeri",
                                    icon = Icons.Rounded.PhotoLibrary,
                                    onClick = {
                                        galleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Sleek Obsidian Claim / Question Input Bar
                            OutlinedTextField(
                                value = queryText,
                                onValueChange = { queryText = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Text(
                                        text = when (state.activeProfile) {
                                            UserProfile.CHILD -> "Merak ettiğin bir soru yaz…"
                                            UserProfile.ELDER_60 -> "Sormak istediğiniz soruyu yazın…"
                                            else -> "İddia, etiket veya soru yaz…"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                trailingIcon = {
                                    val canSend = queryText.isNotBlank()
                                    Surface(
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .pressScaleHaptic(enabled = canSend) {
                                                onAskText(queryText.trim())
                                            }
                                            .semantics { contentDescription = "Soruyu incele" },
                                        shape = CircleShape,
                                        color = if (canSend) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = if (canSend) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (queryText.isNotBlank()) onAskText(queryText.trim())
                                    }
                                ),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    focusedBorderColor = ScienceEmerald.copy(alpha = 0.65f),
                                    unfocusedBorderColor = AslenThemeTokens.semantic.hairlineBorder,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    cursorColor = ScienceEmerald
                                )
                            )
                        }

                        // 4) Curated Visual Editorial Sample Bento Grid (2x2)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "ÖRNEK KEŞİFLER",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = when (state.activeProfile) {
                                            UserProfile.CHILD -> "Deneme resimleri"
                                            UserProfile.ELDER_60 -> "Hazır örnekler"
                                            else -> "Dokun ve canlı gör"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }

                            val pairs = remember(samples) { samples.chunked(2) }
                            pairs.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { scenario ->
                                        EditorialSampleBentoCard(
                                            scenario = scenario,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onRunSample(scenario) }
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickApiSheet) {
        QuickApiSettingsSheet(
            settings = state.settings,
            onDismiss = { showQuickApiSheet = false },
            onSave = onSaveSettings
        )
    }
}

@Composable
private fun EditorialSampleBentoCard(
    scenario: SampleScenario,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val drawableRes = when (scenario.id) {
        "coffee" -> R.drawable.card_coffee_3d
        "leaf" -> R.drawable.card_plant_3d
        "label" -> R.drawable.card_label_3d
        else -> R.drawable.card_myth_3d
    }
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .aspectRatio(0.88f)
            .clip(shape)
            .pressScaleHaptic(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = scenario.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.16f),
                                0.45f to Color.Transparent,
                                1f to Color(0xEE09090B)
                            )
                        )
                    )
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(28.dp),
                shape = CircleShape,
                color = Color(0x99121216),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.NorthEast,
                        contentDescription = null,
                        tint = Color(0xFFFAFAFA),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFFAFAFA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = scenario.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD4D4D8),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
