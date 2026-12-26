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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aslen.app.model.AppSettings
import com.aslen.app.model.SampleScenario
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AnalysisShimmerSkeleton
import com.aslen.app.ui.components.QuickApiSettingsSheet
import com.aslen.app.ui.components.TubikCircleIconButton
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.tabular
import java.io.File

@Suppress("UNUSED_PARAMETER")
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
    var showModeSheet by remember { mutableStateOf(false) }
    var showStatusSheet by remember { mutableStateOf(false) }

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

    val totalDiscoveries = state.history.size
    val kaggleCount = remember(state.history) {
        state.history.count { it.kaggleInsight != null }
    }
    val showKaggleStat = state.activeProfile == UserProfile.QUICK_20S ||
        state.activeProfile == UserProfile.DEEP_SCIENCE

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1) Top Editorial Header Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = AslenSpacing.screenHorizontal, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ASLEN",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        letterSpacing = 2.sp
                    ),
                    color = Color.White
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TubikCircleIconButton(
                        icon = Icons.Rounded.Key,
                        contentDescription = "Gemini API ve Worker ayarları",
                        onClick = { showQuickApiSheet = true },
                        filledWhite = false,
                        showDot = hasRemoteEngine
                    )
                    TubikCircleIconButton(
                        icon = Icons.Rounded.History,
                        contentDescription = "Keşif özeti ve motor durumu",
                        onClick = { showStatusSheet = true },
                        filledWhite = false,
                        showDot = totalDiscoveries > 0
                    )
                }
            }
        }

        // 2) Smooth swap: AnalysisShimmerSkeleton <-> Tubik Home Editorial Stack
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AslenSpacing.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 2A) Full-width #222224 Active Mode Selector Pill
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .pressScaleHaptic { showModeSheet = true }
                                .semantics { contentDescription = "Aktif modu değiştir" },
                            shape = CircleShape,
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(TubikIceBlue)
                                    )
                                    Text(
                                        text = "${state.activeProfile.title} · Aktif Mod",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color(0xFFA1A1AA),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // 2B) Centerpiece TubikSage (#CBD5CD) Hero Capture Card (26dp radius)
                        TubikSageHeroCaptureCard(
                            profile = state.activeProfile,
                            onCameraClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) launchFullResCamera()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            onGalleryClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 2C) Clean #222224 AI Soru Çubuğu with circular TubikCoral send button
                        OutlinedTextField(
                            value = queryText,
                            onValueChange = { queryText = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = when (state.activeProfile) {
                                        UserProfile.CHILD -> "Merak ettiğin bir soru yaz..."
                                        UserProfile.ELDER_60 -> "Sormak istediğiniz soruyu yazın..."
                                        else -> "Bir soru veya iddia yaz..."
                                    },
                                    color = Color(0xFF8E8E93),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = Color(0xFFA1A1AA),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                val canSend = queryText.isNotBlank()
                                Surface(
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .pressScaleHaptic(enabled = canSend) {
                                            onAskText(queryText.trim())
                                        }
                                        .semantics { contentDescription = "Soruyu gönder" },
                                    shape = CircleShape,
                                    color = if (canSend) TubikCoral else TubikCoral.copy(alpha = 0.38f),
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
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
                            shape = RoundedCornerShape(28.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SurfaceCard,
                                unfocusedContainerColor = SurfaceCard,
                                focusedBorderColor = TubikCoral.copy(alpha = 0.80f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.08f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = TubikCoral
                            )
                        )

                        // 2D) Minimal Stat Pills Row (Age-Adaptive)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TubikStatPill(
                                text = "$totalDiscoveries Keşif",
                                accentColor = TubikIceBlue,
                                modifier = if (showKaggleStat) Modifier.weight(1f) else Modifier.fillMaxWidth()
                            )
                            if (showKaggleStat) {
                                TubikStatPill(
                                    text = "$kaggleCount Kaggle Projesi",
                                    accentColor = TubikYellow,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom dock clearance
        item {
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(120.dp)
            )
        }
    }

    if (showQuickApiSheet) {
        QuickApiSettingsSheet(
            settings = state.settings,
            onDismiss = { showQuickApiSheet = false },
            onSave = onSaveSettings
        )
    }

    if (showModeSheet) {
        ProfileModePickerSheet(
            activeProfile = state.activeProfile,
            onSelect = { profile ->
                onSelectProfile(profile)
                showModeSheet = false
            },
            onDismiss = { showModeSheet = false }
        )
    }

    if (showStatusSheet) {
        ExploreQuickStatusSheet(
            discoveryCount = totalDiscoveries,
            kaggleCount = kaggleCount,
            hasRemoteEngine = hasRemoteEngine,
            recentTitles = state.history.take(3).map { it.title },
            onOpenApiSettings = {
                showStatusSheet = false
                showQuickApiSheet = true
            },
            onDismiss = { showStatusSheet = false }
        )
    }
}

@Composable
private fun TubikSageHeroCaptureCard(
    profile: UserProfile,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(26.dp)
    val heroTitle = when (profile) {
        UserProfile.CHILD -> "NE KEŞFEDELİM?"
        UserProfile.ELDER_60 -> "FOTOĞRAF ÇEK"
        UserProfile.QUICK_20S, UserProfile.DEEP_SCIENCE -> "NE GÖRÜYORSUN?"
    }
    val heroSubtitle = when (profile) {
        UserProfile.CHILD -> "Merak ettiğin şeyin fotoğrafını çek, hikayeyle anlatayım."
        UserProfile.ELDER_60 -> "Kamerayı tutun, büyük yazıyla ve sesli anlatayım."
        UserProfile.QUICK_20S -> "Kamerayı tut veya galeriden seç, 20 saniyede net analiz al."
        UserProfile.DEEP_SCIENCE -> "Çok açılı bilimsel analiz, optik bulgular ve Kaggle verisi."
    }

    Surface(
        modifier = modifier,
        shape = cardShape,
        color = TubikSage,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Custom Minimalist Dark-Ink Optical Viewfinder Canvas Illustration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
                contentAlignment = Alignment.Center
            ) {
                OpticalViewfinderCanvas(
                    modifier = Modifier.size(width = 216.dp, height = 136.dp)
                )
            }

            // Editorial Title + Subtitle
            AnimatedContent(
                targetState = profile,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "tubik_hero_copy"
            ) { _ ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = heroTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 27.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        color = TubikInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = heroSubtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = TubikInk.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Side-by-side Pill Buttons: Jet Black #141414 "Kamerayı Aç" + Pure White #FFFFFF "Galeri"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1.15f)
                        .height(54.dp)
                        .clip(CircleShape)
                        .pressScaleHaptic(onClick = onCameraClick),
                    shape = CircleShape,
                    color = TubikInk,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Kamerayı Aç",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(0.85f)
                        .height(54.dp)
                        .clip(CircleShape)
                        .pressScaleHaptic(onClick = onGalleryClick),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = TubikInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Galeri",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = TubikInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom minimalist dark-ink Optical Viewfinder Canvas illustration
 * with TubikCoral crosshair and TubikYellow corner dot.
 */
@Composable
private fun OpticalViewfinderCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = 14.dp.toPx()
        val padY = 10.dp.toPx()
        val bracketLen = 22.dp.toPx()
        val strokeW = 3.dp.toPx()

        val left = padX
        val right = w - padX
        val top = padY
        val bottom = h - padY
        val cx = w / 2f
        val cy = h / 2f

        // 4 Crisp Viewfinder Corner Brackets in TubikInk (#141414)
        val corners = Path().apply {
            // Top-Left
            moveTo(left, top + bracketLen)
            lineTo(left, top)
            lineTo(left + bracketLen, top)
            // Top-Right
            moveTo(right - bracketLen, top)
            lineTo(right, top)
            lineTo(right, top + bracketLen)
            // Bottom-Left
            moveTo(left, bottom - bracketLen)
            lineTo(left, bottom)
            lineTo(left + bracketLen, bottom)
            // Bottom-Right
            moveTo(right - bracketLen, bottom)
            lineTo(right, bottom)
            lineTo(right, bottom - bracketLen)
        }
        drawPath(
            path = corners,
            color = TubikInk,
            style = Stroke(
                width = strokeW,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Subtle outer optical reticle circle
        val outerR = minOf(w, h) * 0.34f
        drawCircle(
            color = TubikInk,
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 2.6.dp.toPx())
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = outerR * 0.62f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // TubikCoral (#F66353) precision crosshair
        val crossLen = outerR * 0.46f
        val gap = 6.dp.toPx()
        drawLine(
            color = TubikCoral,
            start = Offset(cx - crossLen, cy),
            end = Offset(cx - gap, cy),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = TubikCoral,
            start = Offset(cx + gap, cy),
            end = Offset(cx + crossLen, cy),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = TubikCoral,
            start = Offset(cx, cy - crossLen),
            end = Offset(cx, cy - gap),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = TubikCoral,
            start = Offset(cx, cy + gap),
            end = Offset(cx, cy + crossLen),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = TubikCoral,
            radius = 3.5.dp.toPx(),
            center = Offset(cx, cy)
        )

        // TubikYellow (#F8CE65) active sensor corner dot
        val dotCenter = Offset(right - 14.dp.toPx(), top + 14.dp.toPx())
        drawCircle(color = TubikYellow, radius = 7.dp.toPx(), center = dotCenter)
        drawCircle(
            color = TubikInk,
            radius = 7.dp.toPx(),
            center = dotCenter,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun TubikStatPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = SurfaceCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.tabular().copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileModePickerSheet(
    activeProfile: UserProfile,
    onSelect: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1C),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ANLATIM MODU SEÇ",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                ),
                color = TubikIceBlue
            )
            Text(
                text = "İçerik dili, yazı boyutu ve veri derinliği seçtiğin moda göre anında uyarlanır.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA1A1AA)
            )
            Spacer(Modifier.height(4.dp))

            val profiles = listOf(
                Pair(UserProfile.QUICK_20S, Icons.Rounded.Bolt),
                Pair(UserProfile.DEEP_SCIENCE, Icons.Rounded.Science),
                Pair(UserProfile.CHILD, Icons.Rounded.ChildCare),
                Pair(UserProfile.ELDER_60, Icons.Rounded.RecordVoiceOver)
            )
            profiles.forEach { (profile, icon) ->
                ProfileModeOptionRow(
                    profile = profile,
                    icon = icon,
                    selected = profile == activeProfile,
                    onClick = { onSelect(profile) }
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ProfileModeOptionRow(
    profile: UserProfile,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressScaleHaptic(onClick = onClick),
        shape = shape,
        color = if (selected) TubikIceBlue.copy(alpha = 0.14f) else SurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) TubikIceBlue else Color.White.copy(alpha = 0.08f)
        ),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (selected) TubikIceBlue else Color(0xFF2C2C30)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) TubikInk else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = profile.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = profile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA1A1AA),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(TubikIceBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Seçili",
                        tint = TubikInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExploreQuickStatusSheet(
    discoveryCount: Int,
    kaggleCount: Int,
    hasRemoteEngine: Boolean,
    recentTitles: List<String>,
    onOpenApiSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1C),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "MOTOR VE KEŞİF DURUMU",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                ),
                color = TubikSage
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (hasRemoteEngine) "Gemini / Worker Bağlı" else "Yerel Çevrimdışı Motor",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "$discoveryCount kayıtlı keşif · $kaggleCount Kaggle projesi",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color(0xFFA1A1AA)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onOpenApiSettings),
                        shape = CircleShape,
                        color = TubikIceBlue
                    ) {
                        Text(
                            text = "API Ayarla",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TubikInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            if (recentTitles.isNotEmpty()) {
                Text(
                    text = "SON KEŞİFLER",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = Color(0xFFA1A1AA)
                )
                recentTitles.forEachIndexed { idx, title ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceCard)
                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "0${idx + 1}",
                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                            color = TubikYellow
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
