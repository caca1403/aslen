package com.aslen.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.AppSettings
import com.aslen.app.model.SampleScenario
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AnalysisShimmerSkeleton
import com.aslen.app.ui.components.QuickApiSettingsSheet
import com.aslen.app.ui.components.TubikCircleIconButton
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.components.tubikScrollReveal
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikDisplayFont
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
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
    onSaveSettings: (AppSettings) -> Unit,
    onOpenHistoryItem: (AnalysisResult) -> Unit = {}
) {
    val context = LocalContext.current
    val queryFocusRequester = remember { FocusRequester() }
    var queryText by remember { mutableStateOf("") }
    var quickIntentHint by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showQuickApiSheet by remember { mutableStateOf(false) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showStatusSheet by remember { mutableStateOf(false) }
    var inspectedHistoryItem by remember { mutableStateOf<AnalysisResult?>(null) }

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

    fun requestCameraCapture() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) launchFullResCamera()
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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
            .background(Color.Transparent),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1) Top Editorial Header Row with Aslen Brand Logo Mark
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(0)
                    .statusBarsPadding()
                    .padding(horizontal = AslenSpacing.screenHorizontal, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_aslen_logo_mark),
                        contentDescription = "Aslen logosu",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = "ASLEN",
                        fontFamily = TubikDisplayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 36.sp,
                        lineHeight = 36.sp,
                        letterSpacing = 0.5.sp,
                        color = Color.White
                    )
                }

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
                                .tubikScrollReveal(1)
                                .clip(CircleShape)
                                .pressScaleHaptic { showModeSheet = true }
                                .semantics { contentDescription = "Aktif modu değiştir" },
                            shape = CircleShape,
                            color = SurfaceCard.copy(alpha = 0.84f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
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

                        // 2B) Centerpiece TubikSage (#CBD5CC) Hero Capture Card (26dp radius)
                        TubikSageHeroCaptureCard(
                            profile = state.activeProfile,
                            onCameraClick = { requestCameraCapture() },
                            onGalleryClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .tubikScrollReveal(2)
                        )

                        // 2C) Clean #222224 AI Soru Çubuğu with circular TubikCoral send button
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tubikScrollReveal(3),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = queryText,
                                onValueChange = {
                                    queryText = it
                                    if (it.isBlank()) quickIntentHint = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(queryFocusRequester),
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
                                                quickIntentHint = null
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
                                        if (queryText.isNotBlank()) {
                                            quickIntentHint = null
                                            onAskText(queryText.trim())
                                        }
                                    }
                                ),
                                shape = RoundedCornerShape(28.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = SurfaceCard.copy(alpha = 0.88f),
                                    unfocusedContainerColor = SurfaceCard.copy(alpha = 0.84f),
                                    focusedBorderColor = TubikCoral.copy(alpha = 0.85f),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = TubikCoral
                                )
                            )

                            AnimatedVisibility(visible = quickIntentHint != null) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = TubikCoral.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, TubikCoral.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = quickIntentHint.orEmpty(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .pressScaleHaptic {
                                                    quickIntentHint = null
                                                    requestCameraCapture()
                                                },
                                            shape = CircleShape,
                                            color = TubikCoral
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CameraAlt,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Çek",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2D) Minimal Stat Pills Row (Age-Adaptive)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tubikScrollReveal(4),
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

                        // 2E) SON KEŞİFLERİN — Real saved discoveries horizontal LazyRow (1-tap open!)
                        if (state.history.isNotEmpty()) {
                            TubikRecentDiscoveriesSection(
                                history = state.history,
                                showKaggleBadge = showKaggleStat,
                                onSelectHistory = { onOpenHistoryItem(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tubikScrollReveal(5)
                            )
                        }

                        // 2F) HIZLI BAŞLAT — TubikPeriwinkle (#6A70FA) editorial quick-intent container
                        TubikQuickStartSection(
                            profile = state.activeProfile,
                            onSelectIntent = { intent ->
                                queryText = intent.prefillQuery
                                quickIntentHint = if (intent.promptCamera) {
                                    "Soru hazır · Kamera ile fotoğraf çek veya Gönder'e bas"
                                } else {
                                    null
                                }
                                runCatching { queryFocusRequester.requestFocus() }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .tubikScrollReveal(if (state.history.isNotEmpty()) 6 else 5)
                        )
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

    val selectedHistory = inspectedHistoryItem
    if (selectedHistory != null) {
        RecentDiscoveryInspectSheet(
            item = selectedHistory,
            showKaggleBadge = showKaggleStat,
            onReanalyze = {
                inspectedHistoryItem = null
                onAskText(selectedHistory.title)
            },
            onLoadIntoQuery = {
                queryText = selectedHistory.title
                inspectedHistoryItem = null
                runCatching { queryFocusRequester.requestFocus() }
            },
            onDismiss = { inspectedHistoryItem = null }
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
        color = Color(0xFFCBD5CC),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Pixel-matched Optical Viewfinder illustration on seamless #CBD5CC
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.tubik_home_viewfinder),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .height(116.dp)
                )
            }

            // Editorial Title + 1-Line Subtitle
            AnimatedContent(
                targetState = profile,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "tubik_hero_copy"
            ) { _ ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = heroTitle,
                        fontFamily = TubikDisplayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 36.sp,
                        lineHeight = 36.sp,
                        letterSpacing = (-0.3).sp,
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
                        maxLines = 1,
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

@Composable
private fun TubikStatPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = SurfaceCard.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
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

private data class QuickStartIntent(
    val title: String,
    val subtitle: String,
    val prefillQuery: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: ImageVector,
    val promptCamera: Boolean = false
)

@Composable
private fun TubikRecentDiscoveriesSection(
    history: List<AnalysisResult>,
    showKaggleBadge: Boolean,
    onSelectHistory: (AnalysisResult) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SON KEŞİFLERİN",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                ),
                color = Color(0xFFD4D4D8)
            )
            Surface(
                shape = CircleShape,
                color = SurfaceCard,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Text(
                    text = "${history.size} kayıt",
                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TubikIceBlue,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(history.take(8), key = { it.id }) { item ->
                val chipLabel = when {
                    showKaggleBadge && item.kaggleInsight != null -> "Kaggle ML"
                    item.questions.isNotEmpty() -> "${item.questions.size} Açı"
                    else -> "~${item.estimatedMinutesSaved} dk"
                }
                Surface(
                    modifier = Modifier
                        .width(218.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .pressScaleHaptic { onSelectHistory(item) },
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceCard.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = TubikIceBlue,
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = TubikInk,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.NorthEast,
                                contentDescription = "İncele",
                                tint = Color(0xFFA1A1AA),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 19.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = item.oneLineSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA1A1AA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TubikQuickStartSection(
    profile: UserProfile,
    onSelectIntent: (QuickStartIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val isElder = profile == UserProfile.ELDER_60
    val intents = remember(profile) {
        when (profile) {
            UserProfile.CHILD -> listOf(
                QuickStartIntent(
                    title = "Neden Böyle?",
                    subtitle = "Merak ettiğin şeyin sırrını eğlenceli hikayeyle öğren",
                    prefillQuery = "Bu şey neden böyle çalışıyor, bana basit ve eğlenceli anlat",
                    containerColor = TubikCoral,
                    contentColor = TubikInk,
                    icon = Icons.Rounded.Lightbulb,
                    promptCamera = true
                ),
                QuickStartIntent(
                    title = "Mini Ev Deneyi",
                    subtitle = "Evde güvenle yapabileceğin şaşırtıcı bir deney bul",
                    prefillQuery = "Bununla ilgili evde güvenle yapabileceğim küçük bir deney öner",
                    containerColor = TubikInk,
                    contentColor = Color.White,
                    icon = Icons.Rounded.Science,
                    promptCamera = false
                ),
                QuickStartIntent(
                    title = "Doğa Keşfi",
                    subtitle = "Yaprak, taş ya da böcek fotoğrafı çekip keşfet",
                    prefillQuery = "Doğada bulduğum bu şeyi bana ilginç bir hikayeyle tanıt",
                    containerColor = TubikYellow,
                    contentColor = TubikInk,
                    icon = Icons.Rounded.AutoAwesome,
                    promptCamera = true
                )
            )
            UserProfile.ELDER_60 -> listOf(
                QuickStartIntent(
                    title = "Bu Nedir?",
                    subtitle = "Fotoğraf çekin, büyük yazı ve sesle sade anlatayım",
                    prefillQuery = "Bu nedir, bana kısa ve sade bir dille açıkla",
                    containerColor = TubikCoral,
                    contentColor = TubikInk,
                    icon = Icons.Rounded.CameraAlt,
                    promptCamera = true
                ),
                QuickStartIntent(
                    title = "Ne Yapmalıyım?",
                    subtitle = "Adım adım güvenli ve pratik öneriler alın",
                    prefillQuery = "Bu durumda ne yapmalıyım, adım adım sade anlat",
                    containerColor = TubikInk,
                    contentColor = Color.White,
                    icon = Icons.Rounded.Lightbulb,
                    promptCamera = false
                ),
                QuickStartIntent(
                    title = "Doğru mu?",
                    subtitle = "Duyduğunuz bilginin aslını güvenle doğrulayın",
                    prefillQuery = "Bu duyduğum bilgi doğru mu, bana sade ve net anlat",
                    containerColor = TubikYellow,
                    contentColor = TubikInk,
                    icon = Icons.Rounded.Verified,
                    promptCamera = false
                )
            )
            UserProfile.QUICK_20S, UserProfile.DEEP_SCIENCE -> listOf(
                QuickStartIntent(
                    title = "Etiket & İçerik Analizi",
                    subtitle = "Kamerayı etikete tut, içerikleri bilimsel olarak çöz",
                    prefillQuery = "Bu ürünün etiketini ve içindekilerini bilimsel olarak analiz et",
                    containerColor = TubikCoral,
                    contentColor = TubikInk,
                    icon = Icons.Rounded.CameraAlt,
                    promptCamera = true
                ),
                QuickStartIntent(
                    title = "Doğru mu, Hurafe mi?",
                    subtitle = "Yaygın iddiaları bilimsel kanıt ve kaynakla doğrula",
                    prefillQuery = "Bu konu hakkındaki en yaygın iddiayı bilimsel kanıtla doğrula",
                    containerColor = TubikInk,
                    contentColor = Color.White,
                    icon = Icons.Rounded.Verified,
                    promptCamera = false
                ),
                QuickStartIntent(
                    title = "Fotoğraftan Kaggle ML Projesi",
                    subtitle = "3 farklı açıdan veri seti, özellik ve model fikri çıkar",
                    prefillQuery = "Bu görselden 3 farklı açıyla veri bilimi ve Kaggle ML projesi çıkar",
                    containerColor = TubikYellow,
                    contentColor = TubikInk,
                    icon = Icons.Rounded.DataObject,
                    promptCamera = true
                )
            )
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = TubikPeriwinkle,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "HIZLI BAŞLAT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp
                        ),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = when (profile) {
                            UserProfile.CHILD -> "BİR MACERA SEÇ"
                            UserProfile.ELDER_60 -> "KOLAY BAŞLANGIÇ"
                            else -> "TEK DOKUNUŞLA SOR"
                        },
                        fontFamily = TubikDisplayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isElder) 26.sp else 24.sp,
                        lineHeight = if (isElder) 28.sp else 26.sp,
                        color = Color.White
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = TubikInk.copy(alpha = 0.24f),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = "3 HAZIR AKIŞ",
                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            AnimatedContent(
                targetState = intents,
                transitionSpec = {
                    val bounce = spring<Float>(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = bounce)) togetherWith
                        fadeOut(tween(140))
                },
                label = "tubik_quick_start_intents"
            ) { currentIntents ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    currentIntents.forEach { intent ->
                        val isDarkCard = intent.containerColor == TubikInk
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .pressScaleHaptic { onSelectIntent(intent) },
                            shape = RoundedCornerShape(20.dp),
                            color = intent.containerColor,
                            border = if (isDarkCard) {
                                BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            } else {
                                null
                            },
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = if (isElder) 16.dp else 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isElder) 42.dp else 38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDarkCard) Color.White.copy(alpha = 0.12f)
                                            else TubikInk.copy(alpha = 0.12f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = intent.icon,
                                        contentDescription = null,
                                        tint = intent.contentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = intent.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = if (isElder) 19.sp else 16.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = intent.contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = intent.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = if (isElder) 14.sp else 12.sp
                                        ),
                                        color = intent.contentColor.copy(alpha = 0.78f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isDarkCard) Color.White else TubikInk),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NorthEast,
                                        contentDescription = null,
                                        tint = if (isDarkCard) TubikInk else Color.White,
                                        modifier = Modifier.size(17.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecentDiscoveryInspectSheet(
    item: AnalysisResult,
    showKaggleBadge: Boolean,
    onReanalyze: () -> Unit,
    onLoadIntoQuery: () -> Unit,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = TubikIceBlue
                ) {
                    Text(
                        text = if (showKaggleBadge && item.kaggleInsight != null) "KAGGLE ML HAZIR" else "KAYITLI KEŞİF",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = TubikInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = item.aiEngineLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA1A1AA)
                )
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = Color.White
            )

            Text(
                text = item.oneLineSummary,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = Color(0xFFE4E4E7)
            )

            if (item.questions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.questions.take(3).forEachIndexed { idx, q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceCard)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "0${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                color = TubikYellow
                            )
                            Text(
                                text = q.question,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .pressScaleHaptic(onClick = onLoadIntoQuery),
                    shape = CircleShape,
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Soruyu Düzenle",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .pressScaleHaptic(onClick = onReanalyze),
                    shape = CircleShape,
                    color = TubikCoral
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Tekrar Analiz Et",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

