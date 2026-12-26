package com.aslen.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.aslen.app.BuildConfig
import com.aslen.app.R
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.AppSettings
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AnalysisShimmerSkeleton
import com.aslen.app.ui.components.Aslen3DModelStage
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.QuickApiSettingsSheet
import com.aslen.app.ui.components.TubikAtmosphericBackdrop
import com.aslen.app.ui.components.TubikCircleIconButton
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.components.tubikScrollReveal
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TextTertiary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    activeProfile: UserProfile,
    settings: AppSettings,
    isAnalyzing: Boolean,
    analyzeStepIndex: Int,
    analyzeStepText: String,
    history: List<AnalysisResult>,
    autoLaunchCameraToken: Int = 0,
    onSelectProfile: (UserProfile) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onAnalyzeImage: (Uri, String) -> Unit,
    onAnalyzeText: (String) -> Unit,
    onCancelAnalysis: () -> Unit,
    onOpenHistoryItem: (AnalysisResult) -> Unit,
    onOpenAllHistory: () -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val isChild = activeProfile == UserProfile.CHILD
    val isElder = activeProfile == UserProfile.ELDER_60
    val heroAccent = if (isChild) TubikYellow else TubikSage

    var queryText by rememberSaveable { mutableStateOf("") }
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var lastHandledCameraToken by rememberSaveable { mutableIntStateOf(autoLaunchCameraToken) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showQuickApiSheet by remember { mutableStateOf(false) }

    val heroScrollParallax by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 280f
        }
    }

    val hasBuildConfigRemote = BuildConfig.GEMINI_API_KEY.isNotBlank() || BuildConfig.WORKER_URL.isNotBlank()
    val isConnected = settings.hasRemoteEngine(BuildConfig.GEMINI_API_KEY, BuildConfig.WORKER_URL)

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val q = queryText.trim()
            queryText = ""
            onAnalyzeImage(uri, q)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uriStr = pendingCameraUriStr
        pendingCameraUriStr = null
        if (ok && uriStr != null) {
            val q = queryText.trim()
            queryText = ""
            onAnalyzeImage(Uri.parse(uriStr), q)
        } else if (uriStr != null) {
            runCatching { context.contentResolver.delete(Uri.parse(uriStr), null, null) }
        }
    }

    val launchCamera: () -> Unit = {
        val tempFile = runCatching {
            File.createTempFile("aslen_cam_", ".jpg", context.cacheDir)
        }.getOrNull()
        if (tempFile == null) {
            onMessage("Kamera dosyası oluşturulamadı")
        } else {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera()
        else onMessage("Kamera izni verilmedi; galeriden fotoğraf seçebilirsin")
    }

    val requestCamera: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(autoLaunchCameraToken) {
        if (autoLaunchCameraToken > lastHandledCameraToken) {
            lastHandledCameraToken = autoLaunchCameraToken
            if (!isAnalyzing) {
                requestCamera()
            }
        }
    }

    // Native Turkish voice-to-text input (zero extra permissions required!)
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
            if (!spoken.isNullOrBlank()) {
                queryText = spoken
                scope.launch { listState.animateScrollToItem(2) }
            }
        }
    }

    val startVoiceInput: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (isChild) "Ne merak ediyorsun?" else "Sorunu Türkçe söyle…")
        }
        val launched = runCatching { voiceLauncher.launch(intent) }.isSuccess
        if (!launched) {
            onMessage("Bu cihazda sesli yazdırma bulunamadı")
        }
    }

    val submitQuery = {
        val q = queryText.trim()
        if (q.isNotBlank() && !isAnalyzing) {
            keyboard?.hide()
            queryText = ""
            onAnalyzeText(q)
        }
    }

    val starterPrompts = remember(isChild, isElder) {
        when {
            isChild -> listOf(
                "Yapraklar neden yeşil?",
                "Kediler neden mırlar?",
                "Bulutlar nasıl yağmur olur?"
            )
            isElder -> listOf(
                "Sabah limonlu su zayıflatır mı?",
                "Tansiyon ilacı aç karnına mı içilir?",
                "Bitki yaprağı sararırsa ne yapılır?"
            )
            else -> listOf(
                "Gece kahvesi uykuyu nasıl bozar?",
                "Şekersiz gazlı içecek gerçekten masum mu?",
                "Ev bitkisinin yaprak uçları neden kurur?"
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TubikAtmosphericBackdrop(
            backdropResId = R.drawable.vibe_hero_lens_3d,
            accentColor = heroAccent
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = AslenSpacing.screenHorizontal,
                end = AslenSpacing.screenHorizontal,
                top = 12.dp,
                bottom = 128.dp
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Top Brand Bar (Open, borderless obsidian studio header)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ASLEN",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text(
                            text = activeProfile.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = heroAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TubikCircleIconButton(
                        icon = if (isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = if (isConnected) "AI bağlantısı aktif" else "AI bağlantısını ayarla",
                        containerColor = Color.Transparent,
                        borderColor = HairlineBorder,
                        contentColor = if (isConnected) ScienceEmerald else TubikYellow,
                        showDot = !isConnected,
                        dotColor = TubikYellow,
                        onClick = { showQuickApiSheet = true }
                    )
                    TubikCircleIconButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Anlatım modunu değiştir",
                        containerColor = Color.Transparent,
                        borderColor = HairlineBorder,
                        onClick = { showModeSheet = true }
                    )
                }
            }

            // Open 3D Optical Hero Stage (floating model_camera on right + strong editorial typography left)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tubikScrollReveal(0),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Right-floating 3D optical camera stage
                        Aslen3DModelStage(
                            modelRes = if (isChild) R.drawable.model_magnifier else R.drawable.model_camera,
                            contentDescription = if (isChild) "Keşif büyüteci" else "Optik analiz kamerası",
                            size = 186.dp,
                            glowColor = heroAccent,
                            baseRotationY = -10f,
                            parallaxOffsetY = heroScrollParallax,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                        )

                        // Left editorial headline overlapping gracefully with soft legibility fade
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .padding(vertical = 8.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        0f to ObsidianBg.copy(alpha = 0.0f),
                                        1f to Color.Transparent
                                    )
                                ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isChild) "MERAK ET · ÇEK · ÖĞREN" else "OPTİK · DOĞRULA · VERİ",
                                style = MaterialTheme.typography.labelSmall,
                                color = heroAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isChild -> "Dünyayı merakla keşfet."
                                    isElder -> "Fotoğraf çekin, sade anlatalım."
                                    else -> "Gerçeğini sadece gör."
                                },
                                style = MaterialTheme.typography.displayMedium,
                                color = TextPrimary,
                                maxLines = 3
                            )
                            Text(
                                text = when {
                                    isChild -> "Bir fotoğraf çek ya da soruyu sesle sor."
                                    isElder -> "Etiket, bitki veya soruyu yazın ya da söyleyin."
                                    else -> "Cihaz içi okuma, kaynaklı doğrulama ve canlı Kaggle akışı."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AslenPrimaryButton(
                            text = "Kamera ile Tara",
                            icon = Icons.Rounded.CameraAlt,
                            enabled = !isAnalyzing,
                            onClick = requestCamera,
                            modifier = Modifier.weight(1.25f)
                        )
                        TextButton(
                            onClick = {
                                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !isAnalyzing,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = heroAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Galeri",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Open Hairline Prompt Composer OR Live Analyzing Skeleton (Zero card-in-card!)
            item {
                AnimatedContent(
                    targetState = isAnalyzing,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "home_input_or_loading"
                ) { loading ->
                    if (loading) {
                        AnalysisShimmerSkeleton(
                            stepIndex = analyzeStepIndex,
                            stepText = analyzeStepText,
                            onCancel = onCancelAnalysis
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tubikScrollReveal(1),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = HairlineBorder)
                            Text(
                                text = if (isChild) "VEYA SORUNU YAZ / SÖYLE" else "SORU VEYA İDDİA SOR",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (queryText.isEmpty()) {
                                        Text(
                                            text = if (isChild) "Örn: Kuşlar nasıl uçar?" else "Örn: Limonlu su yağ yakar mı?",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = TextTertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = queryText,
                                        onValueChange = { queryText = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                                        cursorBrush = SolidColor(heroAccent),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(onSend = { submitQuery() }),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                TubikCircleIconButton(
                                    icon = Icons.Rounded.Mic,
                                    contentDescription = "Sesli soru sor",
                                    containerColor = Color.White.copy(alpha = 0.05f),
                                    borderColor = HairlineBorder,
                                    contentColor = TubikIceBlue,
                                    onClick = startVoiceInput
                                )
                                val canSend = queryText.isNotBlank()
                                TubikCircleIconButton(
                                    icon = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Soruyu gönder",
                                    enabled = canSend,
                                    containerColor = heroAccent,
                                    contentColor = TubikInk,
                                    borderColor = heroAccent,
                                    onClick = submitQuery
                                )
                            }
                            HorizontalDivider(color = HairlineBorderStrong)

                            // Clean hairline-separated prompt lines (zero pill soup)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                starterPrompts.forEachIndexed { idx, prompt ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .pressScaleHaptic(pressedScale = 0.99f) {
                                                onAnalyzeText(prompt)
                                            }
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "→",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextTertiary,
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                    if (idx < starterPrompts.lastIndex) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Discoveries Open Rail
            if (history.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = HairlineBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isChild) "SON KEŞİFLERİN" else "SON ANALİZLER",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            TextButton(
                                onClick = onOpenAllHistory,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Tümünü gör", style = MaterialTheme.typography.labelMedium, color = heroAccent)
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(history.take(8), key = { it.id }) { item ->
                                RecentDiscoveryCard(
                                    item = item,
                                    onClick = { onOpenHistoryItem(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showModeSheet) {
        ProfileModePickerSheet(
            activeProfile = activeProfile,
            onSelect = {
                onSelectProfile(it)
                showModeSheet = false
            },
            onDismiss = { showModeSheet = false }
        )
    }

    if (showQuickApiSheet) {
        QuickApiSettingsSheet(
            settings = settings,
            hasBuildConfigRemote = hasBuildConfigRemote,
            onSave = onSaveSettings,
            onDismiss = { showQuickApiSheet = false }
        )
    }
}

@Composable
private fun RecentDiscoveryCard(
    item: AnalysisResult,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(172.dp)
            .heightIn(min = 148.dp)
            .pressScaleHaptic(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
                .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!item.imagePath.isNullOrBlank()) {
                AsyncImage(
                    model = File(item.imagePath),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to ObsidianBg.copy(alpha = 0.72f)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                VerdictPill(verdict = item.mythCheck.verdict)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.oneLineSummary,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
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
        containerColor = SurfaceCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Anlatım Modu Seç",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            UserProfile.entries.forEach { profile ->
                val isSelected = profile == activeProfile
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScaleHaptic { onSelect(profile) }
                        .semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) TubikSage else SurfaceElevated,
                    border = BorderStroke(1.dp, if (isSelected) TubikSage else HairlineBorderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) TubikInk else TextPrimary
                            )
                            Text(
                                text = profile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) TubikInk.copy(alpha = 0.80f) else TextSecondary
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Seçili", tint = TubikInk)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
