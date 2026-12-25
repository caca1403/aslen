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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.aslen.app.ui.components.HandFanned3DDeck
import com.aslen.app.ui.components.ProfilePillSelector
import com.aslen.app.ui.components.QuickApiSettingsSheet
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.WarningAmber
import com.aslen.app.ui.theme.tabular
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
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1) Full-bleed Visual Editorial Hero fading seamlessly into Obsidian canvas
        item {
            val bgColor = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(312.dp)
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

        // 3) Smoothly swapped Action Zone + 3D Deck <-> Shimmer Analysis Skeleton (Zero Spinners)
        item {
            AnimatedContent(
                targetState = state.isAnalyzing,
                modifier = Modifier.fillMaxWidth(),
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AslenSpacing.screenHorizontal)
                    ) {
                        AnalysisShimmerSkeleton(
                            stepIndex = state.analyzeStepIndex + 1,
                            stepText = state.analyzeStepText.ifBlank { "Görüntü ve kaynaklar inceleniyor…" }
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        // Primary / Secondary Action Row + Obsidian Query Input Bar inside 3D Spatial Plate
                        val actionShape = RoundedCornerShape(24.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AslenSpacing.screenHorizontal)
                                .spatialDepthRim(
                                    cornerRadius = 24.dp,
                                    rotationX = 1.4f,
                                    topHighlightAlpha = 0.20f
                                )
                                .clip(actionShape)
                                .background(SurfaceCard.copy(alpha = 0.92f))
                                .padding(14.dp)
                        ) {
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
                        }

                        // 4) Tactile 3D Hand-Fanned Discovery Card Deck
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AslenSpacing.screenHorizontal),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "3D KEŞİF DESTESİ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KaggleIceBlue
                                    )
                                    Text(
                                        text = "Elde Tutulan Keşif Destesi",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = ScienceEmerald,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "${samples.size} Kart",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            HandFanned3DDeck(
                                items = samples,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AslenSpacing.screenHorizontal),
                                cardHeight = 300.dp,
                                onCardSelected = onRunSample
                            ) { sample, isFront, dragProgress ->
                                val sampleIndex = remember(samples, sample.id) {
                                    samples.indexOfFirst { it.id == sample.id }.coerceAtLeast(0)
                                }
                                SampleDeckCardFace(
                                    sample = sample,
                                    index = sampleIndex,
                                    totalCount = samples.size,
                                    isFront = isFront,
                                    dragProgress = dragProgress
                                )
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
private fun SampleDeckCardFace(
    sample: SampleScenario,
    index: Int,
    totalCount: Int,
    isFront: Boolean,
    dragProgress: Float
) {
    val drawableRes = when (sample.id) {
        "coffee" -> R.drawable.card_coffee_3d
        "leaf" -> R.drawable.card_plant_3d
        "label" -> R.drawable.card_label_3d
        else -> R.drawable.card_myth_3d
    }
    val cardShape = RoundedCornerShape(24.dp)
    val rimBrush = if (isFront) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.30f + dragProgress * 0.16f).coerceAtMost(0.46f)),
                ScienceEmerald.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    }
    val indexLabel = "${(index + 1).toString().padStart(2, '0')}/${totalCount.coerceAtLeast(1).toString().padStart(2, '0')}"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(cardShape)
            .background(SurfaceCard)
            .border(1.dp, rimBrush, cardShape)
    ) {
        // Full-bleed photographic artwork
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = sample.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top vignette for crisp glass pills
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB809090B),
                            Color(0x4009090B),
                            Color.Transparent
                        )
                    )
                )
        )

        // Deep cinematic Obsidian bottom scrim for high-contrast typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.36f to Color(0x2809090B),
                            0.68f to Color(0xCC09090B),
                            1.0f to Color(0xF809090B)
                        )
                    )
                )
        )

        // Top badges: Domain glass badge (left) & "Analiz Et" / "3D Deste" badge (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xA8121216),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Text(
                    text = sample.domainHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFAFAFA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            if (isFront) {
                Surface(
                    shape = CircleShape,
                    color = ScienceEmerald.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Analiz Et",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF042419),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = null,
                            tint = Color(0xFF042419),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = Color(0xA8121216),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = "3D Deste · $indexLabel",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = Color(0xFFD4D4D8),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Bottom editorial typography
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = sample.title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                color = Color(0xFFFAFAFA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sample.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE4E4E7).copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0x99121216),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Text(
                    text = sample.queryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA1A1AA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

private fun Modifier.spatialDepthRim(
    cornerRadius: Dp = 22.dp,
    rotationX: Float = 0f,
    rotationY: Float = 0f,
    topHighlightAlpha: Float = 0.22f
): Modifier = this
    .graphicsLayer {
        cameraDistance = 14f * density
        this.rotationX = rotationX
        this.rotationY = rotationY
    }
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = topHighlightAlpha),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.02f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )
