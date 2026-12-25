package com.aslen.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.aslen.app.model.CompareCriterion
import com.aslen.app.model.CompareResult
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenShimmerBlock
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.tabular

private enum class CompareViewState { IDLE, LOADING, RESULT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    state: AslenUiState,
    onPickImage: (Boolean, Uri) -> Unit,
    onRunCompare: (String) -> Unit
) {
    var goal by remember { mutableStateOf("") }
    val density = LocalDensity.current

    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(true, uri)
    }
    val pickB = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(false, uri)
    }

    val viewState = when {
        state.isComparing -> CompareViewState.LOADING
        state.compareResult != null -> CompareViewState.RESULT
        else -> CompareViewState.IDLE
    }

    val subtitle = when (state.activeProfile) {
        UserProfile.CHILD -> "İki resmi yan yana koy, hangisi daha iyi bakalım."
        UserProfile.ELDER_60 -> "İki fotoğraf seçin; farklarını sade şekilde gösterelim."
        UserProfile.DEEP_SCIENCE -> "İki örneği yan yana ölç, nesnel karar matrisi çıkar."
        UserProfile.QUICK_20S -> "İki görseli yan yana koy, net farkları saniyeler içinde gör."
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = AslenSpacing.screenHorizontal,
            end = AslenSpacing.screenHorizontal,
            top = AslenSpacing.lg,
            bottom = AslenSpacing.bottomClearance + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.lg)
    ) {
        item(key = "compare_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "KARŞILAŞTIRMA",
                    style = MaterialTheme.typography.labelSmall,
                    color = ScienceEmerald
                )
                Text(
                    text = "A vs. B Kıyaslama",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 3D Perspective Facing Cards (Slot A <-> floating VS medallion <-> Slot B)
        item(key = "compare_slots") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ComparePhotoSlot(
                        badge = "A",
                        label = "Fotoğraf A",
                        bitmap = state.compareBitmapA,
                        baseRotationY = 6f,
                        baseRotationZ = -1.5f,
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(1f),
                        onClick = {
                            pickA.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    ComparePhotoSlot(
                        badge = "B",
                        label = "Fotoğraf B",
                        bitmap = state.compareBitmapB,
                        baseRotationY = -6f,
                        baseRotationZ = 1.5f,
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(1f),
                        onClick = {
                            pickB.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }

                // Floating glass VS medallion suspended between both 3D cards
                val medallionShape = CircleShape
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .zIndex(2f)
                        .graphicsLayer {
                            cameraDistance = 14f * density.density
                            translationY = -2f * density.density
                        }
                        .size(48.dp)
                        .clip(medallionShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xF01C1C22),
                                    Color(0xE6121216)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.34f),
                                    ScienceEmerald.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            ),
                            shape = medallionShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Inner subtle emerald glow ring
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(medallionShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        ScienceEmerald.copy(alpha = 0.16f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFAFAFA)
                    )
                }
            }
        }

        // Compact goal field + single primary CTA
        item(key = "compare_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(AslenSpacing.md)) {
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Kıyaslama odağı (isteğe bağlı)") },
                    placeholder = { Text("Hangisi daha sağlıklı / verimli?") },
                    trailingIcon = {
                        if (goal.isNotEmpty()) {
                            IconButton(onClick = { goal = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Temizle",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = ScienceEmerald.copy(alpha = 0.7f),
                        unfocusedBorderColor = AslenThemeTokens.semantic.hairlineBorder,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedLabelColor = ScienceEmerald,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = ScienceEmerald
                    )
                )

                AslenPrimaryButton(
                    text = if (state.isComparing) "Kıyaslanıyor…" else "Kıyasla",
                    icon = Icons.Rounded.CompareArrows,
                    enabled = !state.isComparing &&
                        state.compareBitmapA != null &&
                        state.compareBitmapB != null,
                    fullWidth = true,
                    onClick = { onRunCompare(goal.trim()) }
                )
            }
        }

        // Animated loading skeleton / editorial result panel
        item(key = "compare_content") {
            AnimatedContent(
                targetState = viewState,
                transitionSpec = {
                    (fadeIn(
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                    ) + scaleIn(
                        initialScale = 0.98f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                    )) togetherWith fadeOut(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) using SizeTransform(clip = false) { _, _ ->
                        spring(dampingRatio = Spring.DampingRatioLowBouncy)
                    }
                },
                label = "compare_view_state"
            ) { target ->
                when (target) {
                    CompareViewState.LOADING -> CompareLoadingSkeleton()
                    CompareViewState.RESULT -> {
                        val res = state.compareResult
                        if (res != null) {
                            CompareResultContent(result = res)
                        }
                    }
                    CompareViewState.IDLE -> CompareHintStrip(
                        hasA = state.compareBitmapA != null,
                        hasB = state.compareBitmapB != null
                    )
                }
            }
        }
    }
}

@Composable
private fun SpatialRimCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color? = null,
    accentTopBorder: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bg = containerColor ?: MaterialTheme.colorScheme.surfaceContainerLow
    val topRimColor = accentTopBorder ?: Color.White.copy(alpha = 0.22f)
    val rimBrush = remember(topRimColor) {
        Brush.verticalGradient(
            listOf(
                topRimColor,
                Color.White.copy(alpha = 0.06f)
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                cameraDistance = 14f * density.density
            }
            .clip(shape)
            .background(bg)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
    ) {
        // Specular top-edge highlight line for tactile 3D glass depth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .padding(horizontal = 20.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            (accentTopBorder ?: Color.White).copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
private fun ComparePhotoSlot(
    badge: String,
    label: String,
    bitmap: Bitmap?,
    baseRotationY: Float,
    baseRotationZ: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animRotY by animateFloatAsState(
        targetValue = if (isPressed) baseRotationY * 0.25f else baseRotationY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slot_rot_y"
    )
    val animRotZ by animateFloatAsState(
        targetValue = if (isPressed) 0f else baseRotationZ,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slot_rot_z"
    )
    val animRotX by animateFloatAsState(
        targetValue = if (isPressed) 4f else 1.5f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slot_rot_x"
    )
    val animScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slot_scale"
    )

    val outerShape = remember { RoundedCornerShape(22.dp) }
    val rimBrush = remember(bitmap != null) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (bitmap != null) 0.30f else 0.22f),
                Color.White.copy(alpha = if (bitmap != null) 0.10f else 0.05f)
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                cameraDistance = 14f * density.density
                rotationY = animRotY
                rotationZ = animRotZ
                rotationX = animRotX
                scaleX = animScale
                scaleY = animScale
            }
            .aspectRatio(4f / 5f)
            .clip(outerShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(width = 1.dp, brush = rimBrush, shape = outerShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle bottom gradient scrim for tap-to-replace chip contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                        )
                    )
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                shape = CircleShape,
                color = Color(0xCC09090B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Text(
                    text = "Değiştir",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFAFAFA),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        } else {
            // Subtle inner glass gradient for empty 3D cards
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.04f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.06f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.05f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Seçmek için dokun",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        // Specular top-edge sheen overlay on both populated and empty 3D facing cards
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (bitmap != null) 0.16f else 0.10f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Corner A / B badge pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = CircleShape,
            color = if (bitmap != null) Color(0xCC09090B) else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                1.dp,
                if (bitmap != null) Color.White.copy(alpha = 0.24f)
                else AslenThemeTokens.semantic.hairlineBorderStrong
            )
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = if (bitmap != null) Color(0xFFFAFAFA) else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun CompareHintStrip(
    hasA: Boolean,
    hasB: Boolean
) {
    val message = when {
        !hasA && !hasB -> "Başlamak için A ve B kutularına iki fotoğraf ekle."
        !hasB -> "Fotoğraf A hazır — şimdi B için bir görsel seç."
        !hasA -> "Fotoğraf B hazır — şimdi A için bir görsel seç."
        else -> "İki görsel de hazır. Kıyasla düğmesine dokun."
    }
    val ready = hasA && hasB

    SpatialRimCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        accentTopBorder = if (ready) ScienceEmerald.copy(alpha = 0.50f) else null,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (ready) ScienceEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (ready) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun CompareLoadingSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SpatialRimCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(12.dp),
                cornerRadius = 8.dp
            )
            Spacer(Modifier.height(12.dp))
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(22.dp),
                cornerRadius = 10.dp
            )
            Spacer(Modifier.height(10.dp))
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
                cornerRadius = 8.dp
            )
            Spacer(Modifier.height(6.dp))
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.64f)
                    .height(14.dp),
                cornerRadius = 8.dp
            )
        }

        repeat(3) {
            SpatialRimCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AslenShimmerBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp),
                        cornerRadius = 8.dp
                    )
                    AslenShimmerBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.28f)
                            .height(20.dp),
                        cornerRadius = 10.dp
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AslenShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        cornerRadius = 14.dp
                    )
                    AslenShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        cornerRadius = 14.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareResultContent(result: CompareResult) {
    val semantic = AslenThemeTokens.semantic

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.md)
    ) {
        // Editorial winner summary Bento card with crisp 3D Emerald specular rim
        SpatialRimCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            containerColor = semantic.verifyTrueContainer,
            accentTopBorder = ScienceEmerald.copy(alpha = 0.62f),
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ScienceEmerald.copy(alpha = 0.18f))
                            .border(1.dp, ScienceEmerald.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = ScienceEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "KAZANAN ÖZETİ",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScienceEmerald
                        )
                        Text(
                            text = "${result.labelA} vs. ${result.labelB}",
                            style = MaterialTheme.typography.titleMedium,
                            color = semantic.onVerifyTrueContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (result.aiEngineLabel.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = ScienceEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ScienceEmerald.copy(alpha = 0.34f))
                    ) {
                        Text(
                            text = result.aiEngineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.onVerifyTrueContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = result.winnerSummary,
                style = MaterialTheme.typography.bodyLarge,
                color = semantic.onVerifyTrueContainer
            )

            if (result.recommendation.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = ScienceEmerald.copy(alpha = 0.22f))
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ScienceEmerald,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = result.recommendation,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = semantic.onVerifyTrueContainer.copy(alpha = 0.94f)
                    )
                }
            }
        }

        if (result.criteria.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "KRİTER KARŞILAŞTIRMASI",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${result.criteria.size} ölçüt",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            result.criteria.forEach { criterion ->
                CompareCriterionSplitRow(criterion = criterion)
            }
        }
    }
}

@Composable
private fun CompareCriterionSplitRow(criterion: CompareCriterion) {
    val winnerNorm = criterion.winner.trim()
    val aWins = winnerNorm.equals("A", ignoreCase = true)
    val bWins = winnerNorm.equals("B", ignoreCase = true)
    val isTie = !aWins && !bWins

    val winnerChipText = when {
        aWins -> "A Önde"
        bWins -> "B Önde"
        winnerNorm.equals("Eşit", ignoreCase = true) || winnerNorm.isBlank() -> "Eşit"
        else -> winnerNorm
    }

    SpatialRimCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        accentTopBorder = if (!isTie) ScienceEmerald.copy(alpha = 0.36f) else null,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = criterion.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = CircleShape,
                color = if (!isTie) ScienceEmerald.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (!isTie) ScienceEmerald.copy(alpha = 0.42f)
                    else AslenThemeTokens.semantic.hairlineBorder
                )
            ) {
                Text(
                    text = winnerChipText,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = if (!isTie) ScienceEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompareSideCell(
                side = "A",
                value = criterion.valueA,
                isWinner = aWins,
                modifier = Modifier.weight(1f)
            )
            CompareSideCell(
                side = "B",
                value = criterion.valueB,
                isWinner = bWins,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CompareSideCell(
    side: String,
    value: String,
    isWinner: Boolean,
    modifier: Modifier = Modifier
) {
    val semantic = AslenThemeTokens.semantic
    val container = if (isWinner) semantic.verifyTrueContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val borderBrush = Brush.verticalGradient(
        listOf(
            if (isWinner) ScienceEmerald.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.16f),
            if (isWinner) ScienceEmerald.copy(alpha = 0.18f) else semantic.hairlineBorder
        )
    )
    val badgeColor = if (isWinner) ScienceEmerald else MaterialTheme.colorScheme.onSurfaceVariant
    val valueColor = if (isWinner) semantic.onVerifyTrueContainer else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .border(1.dp, borderBrush, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = side,
                style = MaterialTheme.typography.labelSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
            if (isWinner) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(ScienceEmerald)
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.tabular(),
            fontWeight = if (isWinner) FontWeight.SemiBold else FontWeight.Normal,
            color = valueColor
        )
    }
}
