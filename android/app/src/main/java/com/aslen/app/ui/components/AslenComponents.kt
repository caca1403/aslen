package com.aslen.app.ui.components

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aslen.app.R
import com.aslen.app.model.AppSettings
import com.aslen.app.model.DetectedPin
import com.aslen.app.model.GEMINI_MODEL_PRESETS
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.UserProfile
import com.aslen.app.model.isValidGeminiModelName
import com.aslen.app.model.normalizeGeminiModel
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.SurfaceGlass
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TextTertiary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.colors
import com.aslen.app.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Disciplined, non-blocking editorial entrance reveal.
 * Uses GPU-only graphicsLayer alpha/translation and starts subtly visible so nothing ever feels blank.
 */
fun Modifier.tubikScrollReveal(index: Int = 0): Modifier = composed {
    val progress = remember(index) { Animatable(0f) }
    val slidePx = with(LocalDensity.current) { 18.dp.toPx() }
    LaunchedEffect(index) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 320,
                delayMillis = (index.coerceIn(0, 6) * 40),
                easing = FastOutSlowInEasing
            )
        )
    }
    graphicsLayer {
        val p = progress.value
        alpha = 0.25f + (0.75f * p)
        translationY = slidePx * (1f - p)
    }
}

/**
 * Tactile spring press scale + gentle haptic pulse.
 * Always place BEFORE `.clip()`, `.background()`, and `.border()` so the frame scales together.
 */
fun Modifier.pressScaleHaptic(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

@Composable
fun AslenPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TubikSage,
            contentColor = TubikInk,
            disabledContainerColor = SurfaceElevated,
            disabledContentColor = TextTertiary
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = TubikInk
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AslenSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (enabled) HairlineBorderStrong else HairlineBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SurfaceCard,
            contentColor = TextPrimary,
            disabledContainerColor = SurfaceCard.copy(alpha = 0.5f),
            disabledContentColor = TextTertiary
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AslenIconPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceElevated,
    contentColor: Color = TextPrimary,
    borderColor: Color = HairlineBorderStrong
) {
    Surface(
        modifier = modifier
            .pressScaleHaptic(onClick = onClick)
            .heightIn(min = 48.dp),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TubikCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    containerColor: Color = SurfaceElevated,
    contentColor: Color = TextPrimary,
    borderColor: Color = HairlineBorderStrong,
    showDot: Boolean = false,
    dotColor: Color = TubikCoral
) {
    val a11yDesc = if (showDot) "$contentDescription (dikkat)" else contentDescription
    Box(
        modifier = modifier
            .size(size)
            .pressScaleHaptic(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .background(if (enabled) containerColor else SurfaceCard)
            .border(1.dp, if (enabled) borderColor else HairlineBorder, CircleShape)
            .semantics {
                role = Role.Button
                this.contentDescription = a11yDesc
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) contentColor else TextTertiary,
            modifier = Modifier.size(20.dp)
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, ObsidianBg, CircleShape)
            )
        }
    }
}

/**
 * Pure Compose razor-sharp optical aperture reticle replacing low-res raster PNG.
 */
@Composable
fun AslenViewfinderMark(
    modifier: Modifier = Modifier,
    accentColor: Color = TubikSage,
    secondaryColor: Color = TubikIceBlue
) {
    val infinite = rememberInfiniteTransition(label = "aperture_pulse")
    val ringScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aperture_scale"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val minDim = minOf(w, h)
        val strokeMain = 2.dp.toPx()
        val strokeThin = 1.2.dp.toPx()

        // Outer corner brackets
        val pad = minDim * 0.08f
        val arm = minDim * 0.16f
        val bracketColor = accentColor.copy(alpha = 0.85f)
        val left = pad
        val right = w - pad
        val top = pad
        val bottom = h - pad
        listOf(
            Offset(left, top) to Pair(Offset(left + arm, top), Offset(left, top + arm)),
            Offset(right, top) to Pair(Offset(right - arm, top), Offset(right, top + arm)),
            Offset(left, bottom) to Pair(Offset(left + arm, bottom), Offset(left, bottom - arm)),
            Offset(right, bottom) to Pair(Offset(right - arm, bottom), Offset(right, bottom - arm))
        ).forEach { (corner, legs) ->
            drawLine(bracketColor, corner, legs.first, strokeMain, StrokeCap.Round)
            drawLine(bracketColor, corner, legs.second, strokeMain, StrokeCap.Round)
        }

        // Precision measurement rings
        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = minDim * 0.34f,
            center = Offset(cx, cy),
            style = Stroke(width = strokeThin)
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.65f),
            radius = minDim * 0.24f * ringScale,
            center = Offset(cx, cy),
            style = Stroke(width = strokeMain)
        )
        drawCircle(
            color = secondaryColor.copy(alpha = 0.85f),
            radius = minDim * 0.06f,
            center = Offset(cx, cy)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(cx - minDim * 0.12f, cy),
            end = Offset(cx - minDim * 0.39f, cy),
            strokeWidth = strokeThin,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(cx + minDim * 0.12f, cy),
            end = Offset(cx + minDim * 0.39f, cy),
            strokeWidth = strokeThin,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun AslenShimmerBlock(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp)
) {
    var widthPx by remember { mutableStateOf(0f) }
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val shift by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = SurfaceElevated
    val highlight = Color.White.copy(alpha = 0.09f)
    val brush = if (widthPx > 0f) {
        Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(widthPx * (shift - 0.5f), 0f),
            end = Offset(widthPx * (shift + 0.5f), 140f)
        )
    } else {
        Brush.linearGradient(colors = listOf(base, base))
    }
    Box(
        modifier = modifier
            .onSizeChanged { widthPx = it.width.toFloat() }
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun AnalysisShimmerSkeleton(
    stepIndex: Int,
    stepText: String,
    onCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cleanStep = stepText.ifBlank { "Analiz hazırlanıyor…" }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.4.dp,
                    color = TubikSage
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = cleanStep,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Cihaz içi görsel okuma + canlı Kaggle + Gemini",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onCancel != null) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("İptal", color = TubikCoral, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 4-segment quiet progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(4) { idx ->
                    val active = idx <= stepIndex.coerceIn(0, 3)
                    val color by animateColorAsState(
                        targetValue = if (active) TubikSage else SurfaceElevated,
                        animationSpec = tween(250),
                        label = "step_dot_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            AslenShimmerBlock(modifier = Modifier.fillMaxWidth().height(110.dp))
            AslenShimmerBlock(modifier = Modifier.fillMaxWidth(0.75f).height(18.dp))
            AslenShimmerBlock(modifier = Modifier.fillMaxWidth().height(14.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePillSelector(
    selectedProfile: UserProfile,
    onSelect: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UserProfile.entries.forEach { profile ->
            val isSelected = profile == selectedProfile
            val bg by animateColorAsState(
                targetValue = if (isSelected) TubikSage else SurfaceElevated,
                animationSpec = tween(180),
                label = "profile_bg"
            )
            val ink = if (isSelected) TubikInk else TextPrimary
            Surface(
                modifier = Modifier
                    .pressScaleHaptic { onSelect(profile) }
                    .heightIn(min = 48.dp)
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                    },
                shape = CircleShape,
                color = bg,
                border = BorderStroke(1.dp, if (isSelected) TubikSage else HairlineBorderStrong)
            ) {
                Text(
                    text = profile.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                )
            }
        }
    }
}

@Composable
fun VerdictPill(
    verdict: MythVerdict,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = verdict.colors()
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Text(
            text = verdict.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

/**
 * Crop-accurate interactive photo viewer with NaN guards, topClearance for overlay pills,
 * and 48.dp touch targets for every ML Kit detected pin.
 */
@Composable
fun InteractivePinnedPhoto(
    bitmap: Bitmap,
    pins: List<DetectedPin>,
    selectedPinId: Int?,
    onSelectPin: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    topClearance: Dp = 52.dp,
    aspectRatioHint: Dp = 264.dp
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val safeBmpW = bitmap.width.coerceAtLeast(1).toFloat()
    val safeBmpH = bitmap.height.coerceAtLeast(1).toFloat()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(aspectRatioHint)
            .clip(RoundedCornerShape(22.dp))
            .background(SurfaceCard)
            .border(1.dp, HairlineBorderStrong, RoundedCornerShape(22.dp))
            .clickable { onSelectPin(null) }
    ) {
        val density = LocalDensity.current
        val boxW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val boxH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val topPadPx = with(density) { topClearance.toPx() }
        val pinTargetPx = with(density) { 48.dp.toPx() }

        Image(
            bitmap = imageBitmap,
            contentDescription = "Analiz edilen fotoğraf",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle editorial top scrim so overlay pills remain high-contrast over bright photos
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.56f), Color.Transparent)
                    )
                )
        )

        // ContentScale.Crop inverse coordinate projection
        val scale = maxOf(boxW / safeBmpW, boxH / safeBmpH)
        val drawnW = safeBmpW * scale
        val drawnH = safeBmpH * scale
        val offsetX = (boxW - drawnW) / 2f
        val offsetY = (boxH - drawnH) / 2f

        pins.take(6).forEach { pin ->
            val nx = if (pin.normX.isFinite()) pin.normX.coerceIn(0.05f, 0.95f) else 0.5f
            val ny = if (pin.normY.isFinite()) pin.normY.coerceIn(0.05f, 0.95f) else 0.5f
            val rawX = offsetX + nx * drawnW
            val rawY = offsetY + ny * drawnH
            val clampedX = rawX.coerceIn(pinTargetPx * 0.5f, (boxW - pinTargetPx * 0.5f).coerceAtLeast(pinTargetPx * 0.5f))
            val clampedY = rawY.coerceIn(
                (topPadPx + pinTargetPx * 0.25f).coerceAtMost(boxH - pinTargetPx * 0.5f),
                (boxH - pinTargetPx * 0.5f).coerceAtLeast(pinTargetPx * 0.5f)
            )
            val isSelected = pin.id == selectedPinId

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (clampedX - pinTargetPx / 2f).roundToInt(),
                            (clampedY - pinTargetPx / 2f).roundToInt()
                        )
                    }
                    .size(48.dp)
                    .clickable { onSelectPin(if (isSelected) null else pin.id) }
                    .semantics {
                        role = Role.Button
                        contentDescription = "Tespit ${pin.id}: ${pin.label}"
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 30.dp else 24.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) TubikYellow else TubikInk.copy(alpha = 0.88f))
                        .border(
                            width = 2.dp,
                            color = if (isSelected) TubikInk else Color.White,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pin.id.toString(),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) TubikInk else Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingGlassTtsBar(
    isSpeaking: Boolean,
    isSynthesizing: Boolean = false,
    activeRate: Float,
    onToggleSpeak: () -> Unit,
    onCycleSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speedLabel = remember(activeRate) {
        val tr = Locale.forLanguageTag("tr-TR")
        val rounded = (activeRate * 20f).roundToInt() / 20f
        val fmt = if (rounded % 1f == 0f) rounded.toInt().toString()
        else String.format(tr, "%.2f", rounded).trimEnd('0').trimEnd(',')
        "${fmt}×"
    }
    Surface(
        modifier = modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceGlass,
        border = BorderStroke(1.dp, HairlineBorderStrong),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pressScaleHaptic(onClick = onToggleSpeak)
                    .clip(CircleShape)
                    .background(if (isSpeaking) TubikCoral else TubikSage)
                    .semantics {
                        role = Role.Button
                        contentDescription = if (isSpeaking) "Sesli okumayı durdur" else "Sesli dinle"
                    },
                contentAlignment = Alignment.Center
            ) {
                when {
                    isSynthesizing -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = TubikInk
                    )
                    isSpeaking -> FiveBarWaveform(color = TubikInk)
                    else -> Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = TubikInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isSynthesizing -> "Ses hazırlanıyor…"
                        isSpeaking -> "Sesli okunuyor"
                        else -> "Sesli anlatım"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isSpeaking) "Durdurmak için dokun" else "Özeti ve adımları dinle",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .pressScaleHaptic(onClick = onCycleSpeed)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Okuma hızını değiştir: $speedLabel"
                    },
                shape = CircleShape,
                color = SurfaceElevated,
                border = BorderStroke(1.dp, HairlineBorderStrong)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = speedLabel,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun FiveBarWaveform(color: Color) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val offsets = listOf(0.0f, 0.2f, 0.45f, 0.65f, 0.85f)
        offsets.forEach { offset ->
            val t = (phase + offset) % 1f
            val scaleY = 0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(t * Math.PI)).toFloat()
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(16.dp)
                    .graphicsLayer {
                        this.scaleY = scaleY
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosterPreviewBottomSheet(
    posterFile: File?,
    onShare: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val fileStamp by produceState(initialValue = 0L to false, key1 = posterFile?.absolutePath) {
        value = withContext(Dispatchers.IO) {
            val f = posterFile
            if (f != null && f.exists()) f.lastModified() to true else 0L to false
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paylaşım Kartı",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = TextSecondary)
                }
            }

            if (posterFile != null && fileStamp.second) {
                val request = remember(posterFile.absolutePath, fileStamp.first) {
                    ImageRequest.Builder(context)
                        .data(posterFile)
                        .memoryCacheKey("${posterFile.absolutePath}_${fileStamp.first}")
                        .diskCacheKey("${posterFile.absolutePath}_${fileStamp.first}")
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = "Üretilen paylaşım posteri",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianBg)
                        .border(1.dp, HairlineBorderStrong, RoundedCornerShape(18.dp))
                )
                AslenPrimaryButton(
                    text = "Poster Paylaş",
                    icon = Icons.Rounded.Share,
                    onClick = { onShare(posterFile) }
                )
            } else {
                Text(
                    text = "Poster hazırlanıyor veya oluşturulamadı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Shared Gemini API / Worker / Model form reused identically in QuickApiSettingsSheet & SettingsScreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiConnectionFields(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    workerUrl: String,
    onWorkerUrlChange: (String) -> Unit,
    model: String,
    onModelChange: (String) -> Unit,
    onDone: (() -> Unit)? = null
) {
    var showKey by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val workerTrimmed = workerUrl.trim()
    val workerInvalid = workerTrimmed.isNotEmpty() && !workerTrimmed.startsWith("https://", ignoreCase = true)
    val modelTrimmed = model.trim()
    val modelInvalid = modelTrimmed.isNotEmpty() && !isValidGeminiModelName(modelTrimmed)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            label = { Text("Gemini API Anahtarı") },
            placeholder = { Text("AIza...") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showKey) "Anahtarı gizle" else "Anahtarı göster",
                        tint = TextSecondary
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TubikSage,
                unfocusedBorderColor = HairlineBorderStrong,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = TubikSage,
                unfocusedLabelColor = TextSecondary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = workerUrl,
            onValueChange = onWorkerUrlChange,
            label = { Text("Cloudflare Worker URL (isteğe bağlı)") },
            placeholder = { Text("https://aslen-worker.alan.workers.dev") },
            singleLine = true,
            isError = workerInvalid,
            supportingText = if (workerInvalid) {
                { Text("Güvenlik için adres https:// ile başlamalı", color = TubikCoral) }
            } else null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TubikSage,
                unfocusedBorderColor = HairlineBorderStrong,
                errorBorderColor = TubikCoral,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = TubikSage,
                unfocusedLabelColor = TextSecondary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (workerTrimmed.isNotEmpty() && apiKey.trim().isEmpty()) {
            Text(
                text = "Not: Sadece Worker kullanıldığında Gemini doğal sesli okuma yerine cihaz sesi devreye girer.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        OutlinedTextField(
            value = model,
            onValueChange = onModelChange,
            label = { Text("Model") },
            placeholder = { Text("gemini-3.8-flash") },
            singleLine = true,
            isError = modelInvalid,
            supportingText = if (modelInvalid) {
                { Text("Yalnız harf, rakam, nokta, tire ve alt çizgi kullanın", color = TubikCoral) }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                keyboard?.hide()
                onDone?.invoke()
            }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TubikSage,
                unfocusedBorderColor = HairlineBorderStrong,
                errorBorderColor = TubikCoral,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = TubikSage,
                unfocusedLabelColor = TextSecondary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GEMINI_MODEL_PRESETS.forEach { preset ->
                val selectedPreset = model.trim().equals(preset, ignoreCase = true)
                Surface(
                    modifier = Modifier
                        .pressScaleHaptic { onModelChange(preset) }
                        .heightIn(min = 48.dp)
                        .semantics {
                            role = Role.RadioButton
                            selected = selectedPreset
                        },
                    shape = CircleShape,
                    color = if (selectedPreset) TubikSage else SurfaceElevated,
                    border = BorderStroke(1.dp, if (selectedPreset) TubikSage else HairlineBorderStrong)
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = if (selectedPreset) TubikInk else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Text(
            text = "Anahtar yalnızca cihazında tutulur; Worker adresi girilirse istekler senin adresinden geçer.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickApiSettingsSheet(
    settings: AppSettings,
    hasBuildConfigRemote: Boolean = false,
    onSave: (AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var apiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var workerUrl by remember(settings.workerUrl) { mutableStateOf(settings.workerUrl) }
    var model by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    val isConnected = settings.hasRemoteEngine() || hasBuildConfigRemote

    val canSave = (workerUrl.trim().isEmpty() || workerUrl.trim().startsWith("https://", ignoreCase = true)) &&
        (model.trim().isEmpty() || isValidGeminiModelName(model.trim()))

    val commitSave = {
        if (canSave) {
            onSave(
                settings.copy(
                    geminiApiKey = com.aslen.app.model.GeminiApiKey.normalize(apiKey),
                    workerUrl = workerUrl.trim(),
                    geminiModel = normalizeGeminiModel(model)
                )
            )
            onDismiss()
        }
    }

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    Icon(
                        imageVector = if (isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (isConnected) ScienceEmerald else TubikYellow,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isConnected) "AI Bağlantısı Aktif" else "AI Bağlantısı Ayarla",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = TextSecondary)
                }
            }

            HorizontalDivider(color = HairlineBorder)

            GeminiConnectionFields(
                apiKey = apiKey,
                onApiKeyChange = { apiKey = it },
                workerUrl = workerUrl,
                onWorkerUrlChange = { workerUrl = it },
                model = model,
                onModelChange = { model = it },
                onDone = commitSave
            )

            AslenPrimaryButton(
                text = "Kaydet",
                enabled = canSave,
                onClick = commitSave
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun AslenEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SurfaceElevated)
                    .border(1.dp, HairlineBorderStrong, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TubikSage,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                AslenPrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.widthIn(max = 260.dp)
                )
            }
        }
    }
}

/**
 * Disciplined, restrained obsidian studio backdrop.
 * Zero blurry stretched photos stealing contrast; subtle ambient lighting keyed cleanly to drawable/bitmap.
 */
@Composable
fun TubikAtmosphericBackdrop(
    backdropResId: Int? = null,
    dynamicBitmap: Bitmap? = null,
    accentColor: Color = TubikSage,
    modifier: Modifier = Modifier
) {
    val cachedBitmap = remember(dynamicBitmap) { dynamicBitmap?.asImageBitmap() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(ObsidianBg)
    ) {
        Crossfade(
            targetState = cachedBitmap ?: backdropResId,
            animationSpec = tween(420),
            label = "editorial_backdrop"
        ) { source ->
            when (source) {
                is androidx.compose.ui.graphics.ImageBitmap -> {
                    Image(
                        bitmap = source,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.14f)
                    )
                }
                is Int -> {
                    Image(
                        painter = androidx.compose.ui.res.painterResource(id = source),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.10f)
                    )
                }
                else -> Unit
            }
        }

        // Restrained directional scrim + subtle studio vignette
        val glowBrush = remember(accentColor) {
            Brush.verticalGradient(
                0f to accentColor.copy(alpha = 0.08f),
                0.35f to ObsidianBg.copy(alpha = 0.88f),
                1f to ObsidianBg
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glowBrush)
        )
    }
}

/**
 * Guarantees every user query/topic maps cleanly to a grounded 3D studio model drawable.
 * Never returns null or 0 — falls back safely to [R.drawable.model_magnifier].
 */
@DrawableRes
fun resolveAslen3DModelRes(
    category: String = "",
    title: String = "",
    question: String = ""
): Int {
    val tr = Locale.forLanguageTag("tr-TR")
    val blob = "$category $title $question".lowercase(tr)
    val scienceKeywords = listOf(
        "botanik", "bitki", "yaprak", "mikro", "biyoloji", "kimya", "bilim",
        "çiçek", "cicek", "mantar", "toprak", "hücre", "hucre", "genetik",
        "molekül", "molekul", "laboratuvar", "bakteri", "klorofil", "fotosentez",
        "plant", "leaf", "micro", "bio", "chem", "science", "botany", "flora",
        "soil", "fungus", "cell", "gene", "lab", "organik"
    )
    val opticsKeywords = listOf(
        "kamera", "optik", "ışık", "isik", "fotoğraf", "fotograf", "mimari",
        "tasarım", "tasarim", "sanat", "lens", "objektif", "stüdyo", "studyo",
        "kompozisyon", "perspektif", "pozlama", "diyafram", "shutter",
        "camera", "optic", "light", "photo", "arch", "design", "art", "studio",
        "aperture", "exposure", "renk teorisi"
    )
    return when {
        scienceKeywords.any { blob.contains(it) } -> R.drawable.model_microscope
        opticsKeywords.any { blob.contains(it) } -> R.drawable.model_camera
        else -> R.drawable.model_magnifier
    }
}

/**
 * Open 3D studio model stage with subtle ambient optical glow pool, hairline ring,
 * breathing vertical drift, and optional scroll-linked 3D tilt parallax.
 */
@Composable
fun Aslen3DModelStage(
    @DrawableRes modelRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp,
    glowColor: Color = TubikSage,
    baseRotationY: Float = -6f,
    baseRotationZ: Float = 0f,
    parallaxOffsetY: Float = 0f,
    floatAmplitudeDp: Dp = 6.dp
) {
    val density = LocalDensity.current
    val floatPx = with(density) { floatAmplitudeDp.toPx() }
    val infinite = rememberInfiniteTransition(label = "aslen_3d_drift")
    val drift by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift_phase"
    )
    val clampedTiltY = baseRotationY + (drift * 2.5f)
    val clampedTiltX = (parallaxOffsetY * 0.02f).coerceIn(-6f, 6f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Soft radial studio light pool (zero hard box)
        Box(
            modifier = Modifier
                .fillMaxSize(0.96f)
                .background(
                    Brush.radialGradient(
                        0f to glowColor.copy(alpha = 0.22f),
                        0.55f to glowColor.copy(alpha = 0.07f),
                        1f to Color.Transparent
                    )
                )
        )

        // Subtle optical hairline reticle ring
        Box(
            modifier = Modifier
                .fillMaxSize(0.84f)
                .border(1.dp, Color.White.copy(alpha = 0.09f), CircleShape)
        )

        Crossfade(
            targetState = modelRes,
            animationSpec = tween(320),
            label = "model_3d_swap"
        ) { resId ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .graphicsLayer {
                        cameraDistance = 12f * density.density
                        rotationY = clampedTiltY
                        rotationX = clampedTiltX
                        rotationZ = baseRotationZ
                        translationY = (drift * floatPx) + (parallaxOffsetY * -0.10f).coerceIn(-28f, 28f)
                    }
            )
        }
    }
}

private val MistyFoldEasing = CubicBezierEasing(0.2f, 0.85f, 0.2f, 1f)

/**
 * Directional misty 3D flap/fold page transition host.
 * Uses GPU graphicsLayer perspective rotation + API 31+ RenderEffect blur + soft mist sheen,
 * gracefully falling back to smooth scrim/alpha/scale below Android 12.
 */
@Composable
fun <T> MistyFoldPageHost(
    targetState: T,
    orderOf: (T) -> Int,
    modifier: Modifier = Modifier,
    durationMillis: Int = 420,
    content: @Composable (T) -> Unit
) {
    val density = LocalDensity.current.density
    var currentState by remember { mutableStateOf(targetState) }
    var previousState by remember { mutableStateOf<T?>(null) }
    var isForward by remember { mutableStateOf(true) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetState) {
        if (targetState != currentState) {
            val prev = currentState
            isForward = orderOf(targetState) >= orderOf(prev)
            previousState = prev
            currentState = targetState
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMillis, easing = MistyFoldEasing)
            )
            previousState = null
        }
    }

    val p = progress.value
    val exiting = previousState

    Box(modifier = modifier.clipToBounds()) {
        // Outgoing folding page
        if (exiting != null && p < 0.995f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        cameraDistance = 14f * density
                        transformOrigin = if (isForward) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)
                        rotationY = (if (isForward) -22f else 22f) * p
                        val s = 1f - (0.06f * p)
                        scaleX = s
                        scaleY = s
                        translationX = (if (isForward) -18f else 18f) * p * density
                        alpha = (1f - (p * 1.08f)).coerceIn(0f, 1f)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val blurPx = 10f * p * density
                            renderEffect = if (blurPx >= 1f) {
                                RenderEffect.createBlurEffect(
                                    blurPx,
                                    blurPx,
                                    Shader.TileMode.CLAMP
                                ).asComposeRenderEffect()
                            } else null
                        }
                    }
            ) {
                key(exiting) {
                    content(exiting)
                }
                // Darkening shadow scrim along the folding edge
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                if (isForward) {
                                    listOf(
                                        Color(0xFF040507).copy(alpha = 0.08f * p),
                                        Color(0xFF040507).copy(alpha = 0.56f * p)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFF040507).copy(alpha = 0.56f * p),
                                        Color(0xFF040507).copy(alpha = 0.08f * p)
                                    )
                                }
                            )
                        )
                )
            }
        }

        // Incoming unfolding page
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (exiting != null && p < 0.999f) {
                        cameraDistance = 14f * density
                        transformOrigin = if (isForward) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
                        rotationY = (if (isForward) 22f else -22f) * (1f - p)
                        val s = 0.95f + (0.05f * p)
                        scaleX = s
                        scaleY = s
                        translationX = (if (isForward) 18f else -18f) * (1f - p) * density
                        alpha = (p * 1.15f).coerceIn(0f, 1f)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val blurPx = 8f * (1f - p) * density
                            renderEffect = if (blurPx >= 1f) {
                                RenderEffect.createBlurEffect(
                                    blurPx,
                                    blurPx,
                                    Shader.TileMode.CLAMP
                                ).asComposeRenderEffect()
                            } else null
                        }
                    } else {
                        rotationY = 0f
                        scaleX = 1f
                        scaleY = 1f
                        translationX = 0f
                        alpha = 1f
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            renderEffect = null
                        }
                    }
                }
        ) {
            key(currentState) {
                content(currentState)
            }
        }

        // Subtle sweeping optical mist sheen across the fold seam
        if (exiting != null && p < 0.995f) {
            val mistAlpha = kotlin.math.sin(p * Math.PI).toFloat().coerceIn(0f, 1f) * 0.16f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val travel = if (isForward) (1f - 2f * p) else (2f * p - 1f)
                        translationX = travel * 160f * density
                    }
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.42f to TubikSage.copy(alpha = mistAlpha),
                            0.50f to Color.White.copy(alpha = mistAlpha * 1.1f),
                            0.58f to TubikIceBlue.copy(alpha = mistAlpha),
                            1f to Color.Transparent
                        )
                    )
            )
        }
    }
}

/**
 * Sculpted dark matte optical notch dock with icon-only side tabs and an elevated
 * double-ring center camera/shutter orb.
 * Tab indices: 0 = Keşfet, 1 = Kıyasla, 2 = Hafıza, 3 = Ayarlar.
 */
@Composable
fun SculptedOpticalDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onLensClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = TubikSage
) {
    val dockItems = remember {
        listOf(
            Icons.Rounded.AutoAwesome to "Keşfet",
            Icons.Rounded.CompareArrows to "Kıyasla",
            Icons.Rounded.History to "Hafıza",
            Icons.Rounded.Settings to "Ayarlar"
        )
    }
    val density = LocalDensity.current
    val orbInteraction = remember { MutableInteractionSource() }
    val orbPressed by orbInteraction.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val orbScale by animateFloatAsState(
        targetValue = if (orbPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "shutter_orb_scale"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .selectableGroup()
    ) {
        val totalW = maxWidth
        val barHeight = 64.dp
        val orbSlotWidth = 76.dp
        val horizontalPad = 8.dp
        val sideSpan = ((totalW - (horizontalPad * 2) - orbSlotWidth) / 2f).coerceAtLeast(96.dp)
        val iconSlotWidth = sideSpan / 2f
        val dotWidth = 14.dp

        val targetDotCenter = when (selectedIndex.coerceIn(0, 3)) {
            0 -> horizontalPad + iconSlotWidth * 0.5f
            1 -> horizontalPad + iconSlotWidth * 1.5f
            2 -> horizontalPad + sideSpan + orbSlotWidth + iconSlotWidth * 0.5f
            else -> horizontalPad + sideSpan + orbSlotWidth + iconSlotWidth * 1.5f
        }
        val dotOffsetX by animateDpAsState(
            targetValue = targetDotCenter - (dotWidth / 2f),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "dock_optic_dot_x"
        )

        // Sculpted notched dark translucent chassis
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(barHeight)
        ) {
            val w = size.width
            val h = size.height
            val r = 24.dp.toPx().coerceAtMost(h * 0.45f)
            val cx = w / 2f
            val notchHalfW = 46.dp.toPx()
            val notchDepth = 20.dp.toPx()

            val bodyPath = Path().apply {
                moveTo(r, 0f)
                lineTo(cx - notchHalfW, 0f)
                cubicTo(
                    cx - notchHalfW * 0.62f, 0f,
                    cx - notchHalfW * 0.56f, notchDepth,
                    cx, notchDepth
                )
                cubicTo(
                    cx + notchHalfW * 0.56f, notchDepth,
                    cx + notchHalfW * 0.62f, 0f,
                    cx + notchHalfW, 0f
                )
                lineTo(w - r, 0f)
                quadraticTo(w, 0f, w, r)
                lineTo(w, h - r)
                quadraticTo(w, h, w - r, h)
                lineTo(r, h)
                quadraticTo(0f, h, 0f, h - r)
                lineTo(0f, r)
                quadraticTo(0f, 0f, r, 0f)
                close()
            }

            drawPath(
                path = bodyPath,
                brush = Brush.verticalGradient(
                    0f to Color(0xEC181B20),
                    1f to Color(0xF60B0D10)
                )
            )

            // Crisp hairline light top rim & sculpted border
            drawPath(
                path = bodyPath,
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.24f),
                    0.5f to Color.White.copy(alpha = 0.08f),
                    1f to Color.White.copy(alpha = 0.05f)
                ),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Active sliding optical indicator pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 8.dp)
                .width(dotWidth)
                .height(2.5.dp)
                .graphicsLayer {
                    translationX = with(density) { dotOffsetX.toPx() }
                }
                .clip(CircleShape)
                .background(accentColor)
        )

        // Icon-only side controls (48dp+ touch targets)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(barHeight)
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left wing: Explore (0), Compare (1)
            Row(modifier = Modifier.width(sideSpan)) {
                DockWingIcon(
                    icon = dockItems[0].first,
                    label = dockItems[0].second,
                    isSelected = selectedIndex == 0,
                    accentColor = accentColor,
                    onClick = { onSelect(0) },
                    modifier = Modifier.weight(1f)
                )
                DockWingIcon(
                    icon = dockItems[1].first,
                    label = dockItems[1].second,
                    isSelected = selectedIndex == 1,
                    accentColor = accentColor,
                    onClick = { onSelect(1) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.width(orbSlotWidth))

            // Right wing: History (2), Settings (3)
            Row(modifier = Modifier.width(sideSpan)) {
                DockWingIcon(
                    icon = dockItems[2].first,
                    label = dockItems[2].second,
                    isSelected = selectedIndex == 2,
                    accentColor = accentColor,
                    onClick = { onSelect(2) },
                    modifier = Modifier.weight(1f)
                )
                DockWingIcon(
                    icon = dockItems[3].first,
                    label = dockItems[3].second,
                    isSelected = selectedIndex == 3,
                    accentColor = accentColor,
                    onClick = { onSelect(3) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Elevated double-ring center optical shutter/camera orb
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .size(62.dp)
                .graphicsLayer {
                    scaleX = orbScale
                    scaleY = orbScale
                }
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFF3A404B),
                            Color(0xFF171A20),
                            Color(0xFF434955),
                            Color(0xFF14171D),
                            Color(0xFF3A404B)
                        )
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                .clickable(
                    interactionSource = orbInteraction,
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onLensClick()
                }
                .semantics {
                    role = Role.Button
                    contentDescription = "Kamera ile hızlı tara"
                },
            contentAlignment = Alignment.Center
        ) {
            // Inner anodized lens ring
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .border(1.dp, accentColor.copy(alpha = 0.65f), CircleShape)
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                // Deep glass core with subtle specular top highlight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                0f to Color(0xFF353B46),
                                0.45f to Color(0xFF15181F),
                                1f to Color(0xFF090B0E)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockWingIcon(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (isSelected) TextPrimary else TextTertiary,
        animationSpec = tween(200),
        label = "dock_icon_tint"
    )
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .pressScaleHaptic(pressedScale = 0.92f, onClick = onClick)
            .semantics {
                role = Role.Tab
                selected = isSelected
                contentDescription = label
            },
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            0f to accentColor.copy(alpha = 0.16f),
                            1f to Color.Transparent
                        )
                    )
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    translationY = if (isSelected) -2.dp.toPx() else 0f
                }
        )
    }
}
