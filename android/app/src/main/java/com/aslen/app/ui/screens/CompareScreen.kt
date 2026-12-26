package com.aslen.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aslen.app.R
import com.aslen.app.model.CompareCriterion
import com.aslen.app.model.CompareResult
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenShimmerBlock
import com.aslen.app.ui.components.TubikAtmosphericBackdrop
import com.aslen.app.ui.components.TubikCircleIconButton
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TextTertiary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.tabular
import java.io.File
import java.util.Locale

@Composable
fun CompareScreen(
    bitmapA: Bitmap?,
    bitmapB: Bitmap?,
    goal: String,
    activeProfile: UserProfile,
    isComparing: Boolean,
    compareResult: CompareResult?,
    compareError: String?,
    onGoalChange: (String) -> Unit,
    onPickImage: (isSlotA: Boolean, uri: Uri) -> Unit,
    onRemoveImage: (isSlotA: Boolean) -> Unit,
    onSwapImages: () -> Unit,
    onClearAll: () -> Unit,
    onRunCompare: (String) -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isChild = activeProfile == UserProfile.CHILD
    val hasA = bitmapA != null
    val hasB = bitmapB != null
    val canCompare = hasA && hasB && !isComparing

    var pendingCameraIsA by rememberSaveable { mutableStateOf(true) }
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }

    val galleryA = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(true, uri)
    }
    val galleryB = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(false, uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uriStr = pendingCameraUriStr
        pendingCameraUriStr = null
        if (ok && uriStr != null) {
            onPickImage(pendingCameraIsA, Uri.parse(uriStr))
        } else if (uriStr != null) {
            runCatching { context.contentResolver.delete(Uri.parse(uriStr), null, null) }
        }
    }

    val launchCameraForSlot: (Boolean) -> Unit = { isA ->
        val file = runCatching {
            File.createTempFile("aslen_cmp_", ".jpg", context.cacheDir)
        }.getOrNull()
        if (file == null) {
            onMessage("Kamera dosyası oluşturulamadı")
        } else {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraIsA = isA
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCameraForSlot(pendingCameraIsA)
        else onMessage("Kamera izni verilmedi; galeri ile devam edebilirsin")
    }

    val requestCameraSlot: (Boolean) -> Unit = { isA ->
        pendingCameraIsA = isA
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) launchCameraForSlot(isA)
        else cameraPermLauncher.launch(Manifest.permission.CAMERA)
    }

    val submitCompare = {
        if (canCompare) {
            keyboard?.hide()
            onRunCompare(goal.trim())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TubikAtmosphericBackdrop(
            backdropResId = R.drawable.vibe_compare_stage_3d,
            accentColor = TubikPeriwinkle
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = AslenSpacing.screenHorizontal,
                end = AslenSpacing.screenHorizontal,
                top = 14.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "A / B KARŞILAŞTIRMA",
                            style = MaterialTheme.typography.labelSmall,
                            color = TubikIceBlue
                        )
                        Text(
                            text = if (isChild) "İki Fotoğrafı Kıyasla" else "Hangisi Daha Mantıklı?",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasA || hasB || compareResult != null) {
                        TubikCircleIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "Karşılaştırmayı sıfırla",
                            onClick = onClearAll
                        )
                    }
                }
            }

            // A / ⇄ / B Dedicated Non-Overlapping Gutter Stage
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompareSlotCard(
                        badge = "A",
                        accentColor = TubikSage,
                        bitmap = bitmapA,
                        onPickGallery = {
                            galleryA.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickCamera = { requestCameraSlot(true) },
                        onRemove = { onRemoveImage(true) },
                        modifier = Modifier.weight(1f)
                    )

                    // Dedicated 48dp center swap control — ZERO hitbox stealing over slots!
                    TubikCircleIconButton(
                        icon = Icons.Rounded.SwapHoriz,
                        contentDescription = "A ve B görsellerini yer değiştir",
                        enabled = hasA || hasB,
                        containerColor = TubikPeriwinkle,
                        contentColor = Color.White,
                        borderColor = Color.White.copy(alpha = 0.25f),
                        onClick = onSwapImages
                    )

                    CompareSlotCard(
                        badge = "B",
                        accentColor = TubikYellow,
                        bitmap = bitmapB,
                        onPickGallery = {
                            galleryB.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickCamera = { requestCameraSlot(false) },
                        onRemove = { onRemoveImage(false) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Step 02 Goal Input BEFORE Step 03 Action Button (logical reading order!)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, HairlineBorderStrong)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "02 · Kıyas hedefin (isteğe bağlı)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        OutlinedTextField(
                            value = goal,
                            onValueChange = onGoalChange,
                            placeholder = {
                                Text("Örn: Hangisi daha sağlıklı veya kaliteli?")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitCompare() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TubikIceBlue,
                                unfocusedBorderColor = HairlineBorderStrong,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        AslenPrimaryButton(
                            text = when {
                                isComparing -> "Karşılaştırılıyor…"
                                !hasA || !hasB -> "Önce A ve B Seç"
                                else -> "Kıyasla"
                            },
                            icon = Icons.Rounded.AutoAwesome,
                            enabled = canCompare,
                            isLoading = isComparing,
                            onClick = submitCompare
                        )
                    }
                }
            }

            // Error / Retry Banner
            if (!compareError.isNullOrBlank()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, TubikCoral.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = compareError,
                                style = MaterialTheme.typography.bodySmall,
                                color = TubikCoral,
                                modifier = Modifier.weight(1f)
                            )
                            if (canCompare) {
                                TubikCircleIconButton(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = "Tekrar dene",
                                    containerColor = TubikCoral,
                                    contentColor = TubikInk,
                                    onClick = submitCompare
                                )
                            }
                        }
                    }
                }
            }

            // Animated Result State
            item {
                AnimatedContent(
                    targetState = Triple(isComparing, compareResult != null, compareResult),
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                    label = "compare_result_state"
                ) { (loading, hasResult, res) ->
                    when {
                        loading -> CompareLoadingCard()
                        hasResult && res != null -> HeadToHeadScorecard(result = res)
                        else -> CompareGuideStrip()
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareSlotCard(
    badge: String,
    accentColor: Color,
    bitmap: Bitmap?,
    onPickGallery: () -> Unit,
    onPickCamera: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cachedImg = remember(bitmap) { bitmap?.asImageBitmap() }
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier
            .aspectRatio(4f / 5f)
            .pressScaleHaptic(onClick = onPickGallery),
        shape = shape,
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (cachedImg != null) accentColor.copy(alpha = 0.7f) else HairlineBorderStrong)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (cachedImg != null) {
                Image(
                    bitmap = cachedImg,
                    contentDescription = "Seçenek $badge fotoğrafı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Top-right remove button (48dp hitbox!)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .padding(6.dp)
                        .pressScaleHaptic(onClick = onRemove)
                        .clip(CircleShape)
                        .background(TubikInk.copy(alpha = 0.85f))
                        .semantics {
                            role = Role.Button
                            contentDescription = "Seçenek $badge görselini kaldır"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Fotoğraf $badge",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .pressScaleHaptic(onClick = onPickCamera),
                        shape = CircleShape,
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, HairlineBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Çek",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Crisp corner badge
            Surface(
                shape = CircleShape,
                color = accentColor,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = TubikInk,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun CompareGuideStrip() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "NASIL ÇALIŞIR?",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = "01  A ve B yuvalarına galeri veya kameradan iki seçenek ekle.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = "02  İstersen neye göre kıyaslanacağını yaz.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = "03  Işık, okunabilirlik ve yapay zekâ kriterleriyle net özet al.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun CompareLoadingCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "İki fotoğraf karşılaştırılıyor…",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            AslenShimmerBlock(modifier = Modifier.fillMaxWidth().height(16.dp))
            AslenShimmerBlock(modifier = Modifier.fillMaxWidth(0.85f).height(46.dp))
            AslenShimmerBlock(modifier = Modifier.fillMaxWidth().height(46.dp))
        }
    }
}

private fun normalizeWinner(raw: String): String {
    val clean = raw.trim().uppercase(Locale.forLanguageTag("tr-TR"))
    return when {
        clean == "A" || clean == "SEÇENEK A" || clean.startsWith("A ") -> "A"
        clean == "B" || clean == "SEÇENEK B" || clean.startsWith("B ") -> "B"
        else -> "Eşit"
    }
}

@Composable
private fun HeadToHeadScorecard(result: CompareResult) {
    val winsA = result.criteria.count { normalizeWinner(it.winner) == "A" }
    val winsB = result.criteria.count { normalizeWinner(it.winner) == "B" }
    val totalDecisive = (winsA + winsB).coerceAtLeast(1)

    val statusLabel = when {
        winsA > winsB -> "A ÖNDE"
        winsB > winsA -> "B ÖNDE"
        else -> "BERABERE"
    }
    val statusColor = when {
        winsA > winsB -> TubikSage
        winsB > winsA -> TubikYellow
        else -> SurfaceElevated
    }
    val statusInk = if (winsA == winsB) TextPrimary else TubikInk

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Verdict Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = TubikPeriwinkle,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = statusColor) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = statusInk,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "$winsA — $winsB",
                        style = MaterialTheme.typography.titleLarge.tabular(),
                        color = Color.White
                    )
                }

                // Honest win-split bar (neutral track when 0—0, zero fake 12% floor!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                ) {
                    if (winsA > 0) {
                        Box(
                            modifier = Modifier
                                .weight(winsA.toFloat() / totalDecisive.toFloat())
                                .fillMaxHeight()
                                .background(TubikSage)
                        )
                    }
                    if (winsB > 0) {
                        Box(
                            modifier = Modifier
                                .weight(winsB.toFloat() / totalDecisive.toFloat())
                                .fillMaxHeight()
                                .background(TubikYellow)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = result.labelA,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = result.labelB,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = result.winnerSummary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )

                if (result.recommendation.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = result.recommendation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                    }
                }
            }
        }

        // Criteria Rows (IntrinsicSize.Max + fillMaxHeight for clean equal boxes)
        result.criteria.forEach { criterion ->
            CriterionRow(criterion = criterion)
        }

        // On-device Vision Comparison Strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "CİHAZ İÇİ ÖLÇÜMLER · ${result.aiEngineLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HorizontalDivider(color = HairlineBorder)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "A Işık: %${result.visionA.brightnessScore} · OCR: ${result.visionA.ocrText.length}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "B Işık: %${result.visionB.brightnessScore} · OCR: ${result.visionB.ocrText.length}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = TextPrimary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CriterionRow(criterion: CompareCriterion) {
    val winner = normalizeWinner(criterion.winner)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = criterion.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = when (winner) {
                        "A" -> TubikSage
                        "B" -> TubikYellow
                        else -> SurfaceElevated
                    }
                ) {
                    Text(
                        text = when (winner) {
                            "A" -> "A önde"
                            "B" -> "B önde"
                            else -> "Eşit"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (winner == "Eşit") TextSecondary else TubikInk,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CriterionValueBox(
                    tag = "A",
                    value = criterion.valueA,
                    isWinner = winner == "A",
                    accent = TubikSage,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                CriterionValueBox(
                    tag = "B",
                    value = criterion.valueB,
                    isWinner = winner == "B",
                    accent = TubikYellow,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun CriterionValueBox(
    tag: String,
    value: String,
    isWinner: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isWinner) accent.copy(alpha = 0.14f) else ObsidianBg)
            .border(
                width = 1.dp,
                color = if (isWinner) accent.copy(alpha = 0.55f) else HairlineBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = if (isWinner) accent else TextTertiary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
    }
}
