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
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aslen.app.R
import com.aslen.app.model.AppSettings
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.SampleScenario
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AnalysisShimmerSkeleton
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenSecondaryButton
import com.aslen.app.ui.components.QuickApiSettingsSheet
import com.aslen.app.ui.components.VibeCategoryTile
import com.aslen.app.ui.components.VibeProgressRingCard
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.VibeCoral
import com.aslen.app.ui.theme.VibeSage
import com.aslen.app.ui.theme.VibeSageDark
import com.aslen.app.ui.theme.VibeSunYellow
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

    val totalDiscoveries = state.history.size
    val totalMythsCaught = remember(state.history) {
        state.history.count { it.mythCheck.verdict == MythVerdict.MYTH }
    }
    val totalQuestionsLearned = remember(state.history) {
        state.history.sumOf { it.questions.size }
    }
    val totalMinutesSaved = remember(state.history) {
        state.history.sumOf { it.estimatedMinutesSaved }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 1) Top Greeting Row (VibeMove style)
        item {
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(VibeSage)
                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "A",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = VibeSunYellow
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Hoş geldin",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Aslen",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Compact VibeMove discovery streak pill
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF242427),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = VibeCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$totalDiscoveries",
                                style = MaterialTheme.typography.labelMedium.tabular().copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFFAFAFA)
                            )
                        }
                    }

                    // 1-tap API Settings Key Circle with live status dot
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF242427))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                            .pressScaleHaptic { showQuickApiSheet = true }
                            .semantics { contentDescription = "Gemini API ve Worker ayarları" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = Color(0xFFFAFAFA),
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 7.dp, end = 7.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (hasRemoteEngine) ScienceEmerald else WarningAmber)
                        )
                    }
                }
            }
        }

        // 2) Smooth swap: AnalysisShimmerSkeleton <-> VibeMove Hero + Categories + Progress + Carousel + Search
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
                        // 2A) Signature VibeSage (#3D5A49) Editorial Hero Prompt Card
                        VibeSageHeroCard(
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AslenSpacing.screenHorizontal)
                        )

                        // 2B) Modlar (VibeMove Categories 4-tile row)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AslenSpacing.screenHorizontal),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Modlar",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VibeCategoryTile(
                                    label = "Büyük Yazı",
                                    icon = Icons.Rounded.RecordVoiceOver,
                                    selected = state.activeProfile == UserProfile.ELDER_60,
                                    onClick = { onSelectProfile(UserProfile.ELDER_60) },
                                    modifier = Modifier.weight(1f)
                                )
                                VibeCategoryTile(
                                    label = "Hızlı Özet",
                                    icon = Icons.Rounded.Bolt,
                                    selected = state.activeProfile == UserProfile.QUICK_20S,
                                    onClick = { onSelectProfile(UserProfile.QUICK_20S) },
                                    modifier = Modifier.weight(1f)
                                )
                                VibeCategoryTile(
                                    label = "Çocuk",
                                    icon = Icons.Rounded.ChildCare,
                                    selected = state.activeProfile == UserProfile.CHILD,
                                    onClick = { onSelectProfile(UserProfile.CHILD) },
                                    modifier = Modifier.weight(1f)
                                )
                                VibeCategoryTile(
                                    label = "Derin Bilim",
                                    icon = Icons.Rounded.Science,
                                    selected = state.activeProfile == UserProfile.DEEP_SCIENCE,
                                    onClick = { onSelectProfile(UserProfile.DEEP_SCIENCE) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // 2C) Özetin (VibeMove Your progress 3-column ring cards)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AslenSpacing.screenHorizontal),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Özetin",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VibeProgressRingCard(
                                    icon = Icons.Rounded.AutoAwesome,
                                    value = "$totalDiscoveries",
                                    unit = "keşif",
                                    progress = (totalDiscoveries / 10f).coerceIn(0.14f, 1f),
                                    accentColor = VibeCoral,
                                    modifier = Modifier.weight(1f)
                                )
                                if (state.activeProfile == UserProfile.CHILD) {
                                    VibeProgressRingCard(
                                        icon = Icons.Rounded.Lightbulb,
                                        value = "$totalQuestionsLearned",
                                        unit = "merak",
                                        progress = (totalQuestionsLearned / 15f).coerceIn(0.14f, 1f),
                                        accentColor = VibeSunYellow,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    VibeProgressRingCard(
                                        icon = Icons.Rounded.Verified,
                                        value = "$totalMythsCaught",
                                        unit = "hurafe",
                                        progress = (totalMythsCaught / 8f).coerceIn(0.14f, 1f),
                                        accentColor = VibeCoral,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                VibeProgressRingCard(
                                    icon = Icons.Rounded.Schedule,
                                    value = "$totalMinutesSaved",
                                    unit = "dakika",
                                    progress = (totalMinutesSaved / 30f).coerceIn(0.14f, 1f),
                                    accentColor = VibeCoral,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // 2D) Senin için seçtik (VibeMove horizontal photo carousel)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Senin için seçtik",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AslenSpacing.screenHorizontal)
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = AslenSpacing.screenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(samples, key = { it.id }) { sample ->
                                    VibeSampleCarouselCard(
                                        sample = sample,
                                        onClick = { onRunSample(sample) }
                                    )
                                }
                            }
                        }

                        // 2E) Sor veya İddia Yaz (VibeMove Search / Prompt Bar)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AslenSpacing.screenHorizontal),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (state.activeProfile == UserProfile.CHILD) {
                                    "Merak ettiğini sor"
                                } else {
                                    "Sor veya iddia yaz"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )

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
                                        modifier = Modifier.size(20.dp)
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
                                        color = if (canSend) VibeCoral else Color(0xFF2A2A2E)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = if (canSend) ObsidianBg else Color(0xFF8E8E93),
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
                                shape = RoundedCornerShape(22.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = SurfaceCard,
                                    unfocusedContainerColor = SurfaceCard,
                                    focusedBorderColor = VibeCoral.copy(alpha = 0.70f),
                                    unfocusedBorderColor = AslenThemeTokens.semantic.hairlineBorder,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    cursorColor = VibeCoral
                                )
                            )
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
}

@Composable
private fun VibeSageHeroCard(
    profile: UserProfile,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(24.dp)
    val heroBrush = remember {
        Brush.verticalGradient(
            colors = listOf(VibeSage, VibeSageDark)
        )
    }

    Box(
        modifier = modifier
            .clip(cardShape)
            .background(heroBrush)
            .border(1.dp, Color.White.copy(alpha = 0.12f), cardShape)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                AnimatedContent(
                    targetState = profile,
                    modifier = Modifier.weight(1f),
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                    label = "vibe_hero_headline"
                ) { active ->
                    val headline = buildAnnotatedString {
                        when (active) {
                            UserProfile.CHILD -> {
                                append("Bugün etrafında ")
                                withStyle(SpanStyle(fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium)) {
                                    append("neyi")
                                }
                                append("\nkeşfedelim?")
                            }
                            UserProfile.ELDER_60 -> {
                                append("Merak ettiğini ")
                                withStyle(SpanStyle(fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium)) {
                                    append("çek")
                                }
                                append(",\nsesli anlatayım.")
                            }
                            UserProfile.QUICK_20S, UserProfile.DEEP_SCIENCE -> {
                                append("Bugün neyin ")
                                withStyle(SpanStyle(fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium)) {
                                    append("aslını")
                                }
                                append("\nöğrenmek istersin?")
                            }
                        }
                    }

                    val subtitle = when (active) {
                        UserProfile.CHILD -> "Merak ettiğin bir şeyin fotoğrafını çek veya sor, senin için hikayeyle anlatayım."
                        UserProfile.ELDER_60 -> "Yazı yazmadan kamerayı tut, sade ve büyük yazıyla dinle."
                        UserProfile.QUICK_20S -> "Fotoğraf çek veya sor, 20 saniyede net cevabı ve adımları al."
                        UserProfile.DEEP_SCIENCE -> "Bilimsel mekanizma, gerçek Kaggle verisi ve kaynaklı analiz."
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                lineHeight = 32.sp
                            ),
                            color = Color(0xFFFAFAFA)
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE4ECE7),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(VibeSageDark.copy(alpha = 0.45f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.vibe_hero_lens_3d),
                        contentDescription = "Aslen 3D optik mercek",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AslenPrimaryButton(
                    text = if (profile == UserProfile.CHILD) "Resim Çek" else "Fotoğraf Çek",
                    icon = Icons.Rounded.CameraAlt,
                    fullWidth = true,
                    onClick = onCameraClick
                )
                AslenSecondaryButton(
                    text = "Galeri",
                    icon = Icons.Rounded.PhotoLibrary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onGalleryClick
                )
            }
        }
    }
}

@Composable
private fun VibeSampleCarouselCard(
    sample: SampleScenario,
    onClick: () -> Unit
) {
    val drawableRes = when (sample.id) {
        "coffee" -> R.drawable.card_coffee_3d
        "leaf" -> R.drawable.card_plant_3d
        "label" -> R.drawable.card_label_3d
        else -> R.drawable.card_myth_3d
    }
    val cardShape = RoundedCornerShape(22.dp)
    val imageShape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .width(264.dp)
            .clip(cardShape)
            .background(SurfaceCard)
            .border(1.dp, AslenThemeTokens.semantic.hairlineBorder, cardShape)
            .pressScaleHaptic(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(imageShape)
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = sample.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle top-right circular action badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC161618))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NorthEast,
                    contentDescription = null,
                    tint = Color(0xFFFAFAFA),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = sample.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sample.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VibeTagPill(text = sample.domainHint)
                VibeTagPill(text = "Keşfet")
            }
        }
    }
}

@Composable
private fun VibeTagPill(text: String) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorderStrong),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
