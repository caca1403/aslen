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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
                            enabled = !isComparing,
                            onClick = onClearAll
                        )
                    }
                }
            }

            // A / ⇄ / B Open 3D Perspective Duel Stage (rotationY = 8f / -8f)
            item {
                val density = LocalDensity.current.density
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompareSlotCard(
                        badge = "A",
                        accentColor = TubikSage,
                        bitmap = bitmapA,
                        enabled = !isComparing,
                        onPickGallery = {
                            galleryA.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickCamera = { requestCameraSlot(true) },
                        onRemove = { onRemoveImage(true) },
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                transformOrigin = TransformOrigin(1f, 0.5f)
                                rotationY = 8f
                            }
                    )

                    // Vertical optical duel axis + dedicated 48dp swap orb
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(HairlineBorderStrong)
                        )
                        TubikCircleIconButton(
                            icon = Icons.Rounded.SwapHoriz,
                            contentDescription = "A ve B görsellerini yer değiştir",
                            enabled = (hasA || hasB) && !isComparing,
                            containerColor = Color(0xFF14161B),
                            contentColor = TextPrimary,
                            borderColor = HairlineBorderStrong,
                            onClick = onSwapImages
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(HairlineBorderStrong)
                        )
                    }

                    CompareSlotCard(
                        badge = "B",
                        accentColor = TubikYellow,
                        bitmap = bitmapB,
                        enabled = !isComparing,
                        onPickGallery = {
                            galleryB.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickCamera = { requestCameraSlot(false) },
                        onRemove = { onRemoveImage(false) },
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                rotationY = -8f
                            }
                    )
                }
            }

            // Open Goal Underline Input + Single Action Button (Zero card-in-card!)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = HairlineBorder)
                    Text(
                        text = "02 · KIYAS HEDEFİN (İSTEĞE BAĞLI)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (goal.isEmpty()) {
                            Text(
                                text = "Örn: Hangisi daha sağlıklı veya kaliteli?",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = goal,
                            onValueChange = onGoalChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                            cursorBrush = SolidColor(TubikIceBlue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitCompare() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(color = HairlineBorderStrong)

                    AslenPrimaryButton(
                        text = when {
                            isComparing -> "Karşılaştırılıyor…"
                            !hasA || !hasB -> "Önce A ve B Seç"
                            else -> "Kıyasla"
                        },
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = canCompare,
                        isLoading = isComparing,
                        onClick = submitCompare,
                        modifier = Modifier.padding(top = 4.dp)
                    )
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
    enabled: Boolean = true,
    onPickGallery: () -> Unit,
    onPickCamera: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cachedImg = remember(bitmap) { bitmap?.asImageBitmap() }
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier
            .aspectRatio(0.74f)
            .pressScaleHaptic(enabled = enabled, onClick = onPickGallery),
        shape = shape,
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (cachedImg != null) accentColor.copy(alpha = 0.7f) else HairlineBorderStrong)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isNarrow = maxWidth < 138.dp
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
                        .pressScaleHaptic(enabled = enabled, onClick = onRemove)
                        .clip(CircleShape)
                        .background(TubikInk.copy(alpha = if (enabled) 0.85f else 0.45f))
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
                        .padding(
                            start = if (isNarrow) 8.dp else 12.dp,
                            end = if (isNarrow) 8.dp else 12.dp,
                            top = 34.dp,
                            bottom = 8.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = if (enabled) accentColor else TextTertiary,
                        modifier = Modifier.size(if (isNarrow) 26.dp else 30.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isNarrow) "Seçenek $badge" else "Fotoğraf $badge",
                        style = if (isNarrow) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                        color = if (enabled) TextPrimary else TextTertiary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(min = 64.dp)
                            .pressScaleHaptic(enabled = enabled, onClick = onPickCamera),
                        shape = CircleShape,
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, HairlineBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (isNarrow) 10.dp else 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = if (enabled) TextSecondary else TextTertiary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Çek",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (enabled) TextPrimary else TextTertiary,
                                maxLines = 1,
                                softWrap = false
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
                    .padding(if (isNarrow) 8.dp else 10.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = TubikInk,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun CompareGuideStrip() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(color = HairlineBorder)
        Text(
            text = "NASIL ÇALIŞIR?",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = "01  A ve B yuvalarına galeri veya kameradan iki seçenek ekle.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = "02  İstersen neye göre kıyaslanacağını yaz.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = "03  Işık, okunabilirlik ve yapay zekâ kriterleriyle net özet al.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = HairlineBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = criterion.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = when (winner) {
                    "A" -> "A önde"
                    "B" -> "B önde"
                    else -> "Eşit"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = when (winner) {
                    "A" -> TubikSage
                    "B" -> TubikYellow
                    else -> TextSecondary
                }
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (winner == "A") TubikSage.copy(alpha = 0.12f)
                        else Color.White.copy(alpha = 0.03f)
                    )
                    .padding(12.dp)
            ) {
                Text(
                    text = criterion.valueA,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (winner == "A") TextPrimary else TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (winner == "B") TubikYellow.copy(alpha = 0.12f)
                        else Color.White.copy(alpha = 0.03f)
                    )
                    .padding(12.dp)
            ) {
                Text(
                    text = criterion.valueB,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (winner == "B") TextPrimary else TextSecondary
                )
            }
        }
    }
}
