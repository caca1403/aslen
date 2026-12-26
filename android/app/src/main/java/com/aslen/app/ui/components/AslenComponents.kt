package com.aslen.app.ui.components

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aslen.app.model.AppSettings
import com.aslen.app.model.DEFAULT_GEMINI_MODEL
import com.aslen.app.model.DetectedPin
import com.aslen.app.model.GEMINI_MODEL_PRESETS
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.UserProfile
import com.aslen.app.model.normalizeGeminiModel
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.MythCoral
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.VibeCobalt
import com.aslen.app.ui.theme.VibeCoral
import com.aslen.app.ui.theme.VibeSage
import com.aslen.app.ui.theme.VibeSageDark
import com.aslen.app.ui.theme.VibeSunYellow
import com.aslen.app.ui.theme.WarningAmber
import com.aslen.app.ui.theme.accentColor
import com.aslen.app.ui.theme.colors
import com.aslen.app.ui.theme.parseHexColorSafe
import com.aslen.app.ui.theme.tabular
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Tactile Physics & Buttons
// ---------------------------------------------------------------------------

/**
 * Reusable draw-phase scroll-reveal motion modifier for Tubik cards and sections.
 * Staggers up to 6 steps (`index * 45ms`) and smoothly glides + scales (`0.96f -> 1f`,
 * `28px -> 0px`, `alpha 0f -> 1f`) with a low-bouncy spring.
 */
@Composable
fun Modifier.tubikScrollReveal(index: Int = 0): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val staggerMs = (index.coerceAtLeast(0).coerceAtMost(6) * 45).toLong()
        if (staggerMs > 0L) delay(staggerMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 28f
        scaleX = 0.96f + 0.04f * p
        scaleY = 0.96f + 0.04f * p
    }
}

/**
 * Adds Apple-style spring press-scale (`0.96f`) with subtle haptic confirmation.
 * Uses [Modifier.composed] so callers can attach it concisely without ripple clutter.
 */
fun Modifier.pressScaleHaptic(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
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
            indication = null,
            role = Role.Button
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/**
 * Internal tactile 3D press modifier using `graphicsLayer` perspective (`cameraDistance = 14f * density`)
 * with subtle `rotationX` tilt, spring scale, and haptic confirmation.
 */
private fun Modifier.spatialPress3D(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    pressedRotationX: Float = 4f,
    pressedTranslationYDp: Float = 3f,
    onClick: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "spatial_press_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedRotationX else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "spatial_press_tilt"
    )
    val pressOffsetDp by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedTranslationYDp else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "spatial_press_z_travel"
    )
    this
        .graphicsLayer {
            cameraDistance = 14f * density
            rotationX = tiltX
            translationY = pressOffsetDp * density
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/**
 * Draws a crisp `1.25.dp` horizontal specular highlight along the top inner edge
 * whose peak shifts horizontally with [tiltX] (`-1f..1f`) without affecting layout bounds.
 */
private fun Modifier.topSpecularSheen(
    color: Color,
    inset: Dp = 16.dp,
    tiltX: Float = 0f
): Modifier = drawWithContent {
    drawContent()
    val insetPx = inset.toPx().coerceAtMost(size.width * 0.35f)
    val startX = insetPx
    val endX = (size.width - insetPx).coerceAtLeast(startX + 1f)
    val y = 0.85.dp.toPx()
    val peak = (0.5f + tiltX * 0.34f).coerceIn(0.16f, 0.84f)
    val leftShoulder = (peak - 0.24f).coerceAtLeast(0.02f)
    val rightShoulder = (peak + 0.24f).coerceAtMost(0.98f)
    drawLine(
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                leftShoulder to color.copy(alpha = color.alpha * 0.42f),
                peak to color,
                rightShoulder to color.copy(alpha = color.alpha * 0.42f),
                1.0f to Color.Transparent
            ),
            startX = startX,
            endX = endX
        ),
        start = Offset(startX, y),
        end = Offset(endX, y),
        strokeWidth = 1.25.dp.toPx()
    )
}

/**
 * tubik #26787072 full-round white pill primary CTA (`#FFFFFF` fill, `#141414` bold ink,
 * gentle `0.97f` spring press scale + haptic feedback).
 */
@Composable
fun AslenPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    fullWidth: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(50)
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
        isDark -> Color.White
        else -> ObsidianBg
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        isDark -> TubikInk
        else -> Color.White
    }

    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "primary_pill_scale"
    )

    Surface(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = shape,
        color = container,
        border = null,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * tubik #26787072 dark `#222224` full-round pill secondary button with crisp `1.dp` `White 0.14f` border and white text.
 */
@Composable
fun AslenSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(50)
    val container = if (isDark) SurfaceCard else Color(0xFFF0F1F5)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val content = if (enabled) {
        if (isDark) Color.White else ObsidianBg
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }

    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "secondary_pill_scale"
    )

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = shape,
        color = container,
        border = BorderStroke(1.dp, borderCol),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Minimal hairline-bordered pill icon action button (e.g., Settings, Share, Close).
 */
@Composable
fun AslenIconPillButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    tint: Color? = null,
    containerColor: Color? = null,
    borderColor: Color? = null
) {
    val resolvedContainer = containerColor ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val resolvedBorder = borderColor ?: AslenThemeTokens.semantic.hairlineBorder
    val resolvedTint = tint ?: MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .pressScaleHaptic(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = resolvedContainer,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (label != null) 14.dp else 10.dp,
                vertical = 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(18.dp)
            )
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = resolvedTint,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * tubik #26787072 `42.dp` circular icon button: either crisp dark-outlined `#141414` with
 * `1.dp` `White 0.16f` border, or pure white `#FFFFFF` with `#141414` ink, plus optional
 * `TubikCoral` notification dot.
 */
@Composable
fun TubikCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    filledWhite: Boolean = false,
    showDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = when {
        filledWhite -> Color.White
        isDark -> ObsidianBg
        else -> Color.White
    }
    val iconTint = when {
        filledWhite -> TubikInk
        isDark -> Color.White
        else -> TubikInk
    }
    val borderStroke = when {
        filledWhite -> null
        isDark -> BorderStroke(1.dp, HairlineBorderStrong)
        else -> BorderStroke(1.dp, Color.Black.copy(alpha = 0.14f))
    }

    Box(
        modifier = modifier.size(42.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .pressScaleHaptic(onClick = onClick)
                .semantics { this.contentDescription = contentDescription },
            shape = CircleShape,
            color = containerColor,
            border = borderStroke,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(TubikCoral)
                    .border(1.5.dp, if (isDark) ObsidianBg else Color.White, CircleShape)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Surfaces & Atmospheric Backdrop
// ---------------------------------------------------------------------------

/**
 * Clean tubik #26787072 dark slate card (`#222224`, `22.dp` corner radius, `1.dp` `White 0.08f` border,
 * zero heavy shadows). Subtle press-scale haptic feedback when [onClick] is set.
 */
@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    elevated: Boolean = false,
    borderColor: Color = HairlineBorder,
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedContainer = when {
        containerColor != null -> containerColor
        isDark && elevated -> SurfaceElevated
        isDark -> SurfaceCard
        elevated -> Color(0xFFF6F6F9)
        else -> Color.White
    }
    val resolvedBorder = when {
        borderColor == Color.Transparent -> null
        borderColor == HairlineBorder -> BorderStroke(
            width = 1.dp,
            color = if (isDark) HairlineBorder else Color.Black.copy(alpha = 0.08f)
        )
        else -> BorderStroke(width = 1.dp, color = borderColor)
    }

    val interactiveModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .pressScaleHaptic(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = interactiveModifier,
        shape = shape,
        color = resolvedContainer,
        border = resolvedBorder,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Subtle `12%` opacity ambient radial glow at top-center over the obsidian canvas,
 * dynamically tinted by the analyzed image's dominant palette color.
 */
@Composable
fun AmbientGlowBackdrop(
    dominantHex: String?,
    modifier: Modifier = Modifier
) {
    val baseBg = MaterialTheme.colorScheme.background
    val glowColor = remember(dominantHex) {
        parseHexColorSafe(dominantHex.orEmpty(), fallback = ScienceEmerald)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.width.coerceAtLeast(360f) * 0.95f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.12f),
                        glowColor.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = radius
                ),
                size = size
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Shimmer Loading (Zero Spinners)
// ---------------------------------------------------------------------------

/**
 * Smooth infinite linear-gradient shimmer block matching the Bento surface scale.
 */
@Composable
fun AslenShimmerBlock(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp
) {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val transition = rememberInfiniteTransition(label = "aslen_shimmer")
    val progress by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to base,
                        0.5f to highlight,
                        1f to base
                    ),
                    start = Offset(progress * 600f, 0f),
                    end = Offset((progress + 1f) * 600f, 180f)
                )
            )
    )
}

/**
 * Editorial Bento skeleton shown during multi-step vision + Gemini analysis.
 * Replaces blocking spinners with structured layout anticipation.
 */
@Composable
fun AnalysisShimmerSkeleton(
    stepIndex: Int,
    stepText: String,
    modifier: Modifier = Modifier
) {
    val totalSteps = 4
    val clampedStep = stepIndex.coerceIn(1, totalSteps)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EditorialCard(
            elevated = true,
            borderColor = AslenThemeTokens.semantic.hairlineBorderStrong,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PulseDot(color = ScienceEmerald)
                    Text(
                        text = "ANALİZ EDİLİYOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScienceEmerald
                    )
                }
                Text(
                    text = "$clampedStep / $totalSteps",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            AnimatedContent(
                targetState = stepText,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "step_text"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(totalSteps) { idx ->
                    val active = idx < clampedStep
                    val barColor by animateColorAsState(
                        targetValue = if (active) ScienceEmerald else MaterialTheme.colorScheme.surfaceContainerHighest,
                        animationSpec = tween(300),
                        label = "step_bar"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(barColor)
                    )
                }
            }
        }

        // Photo Bento skeleton
        AslenShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(188.dp),
            cornerRadius = 22.dp
        )

        // Headline & summary Bento skeleton
        EditorialCard(contentPadding = PaddingValues(18.dp)) {
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .height(14.dp),
                cornerRadius = 8.dp
            )
            Spacer(Modifier.height(12.dp))
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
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
                    .fillMaxWidth(0.68f)
                    .height(14.dp),
                cornerRadius = 8.dp
            )
        }

        // Dual metric Bento tiles skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AslenShimmerBlock(
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp),
                cornerRadius = 18.dp
            )
            AslenShimmerBlock(
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp),
                cornerRadius = 18.dp
            )
        }
    }
}

@Composable
private fun PulseDot(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "pulse_dot")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

// ---------------------------------------------------------------------------
// Profile Selector
// ---------------------------------------------------------------------------

/**
 * Minimal horizontal pill selector with crisp framed active state, dot indicator, and haptics.
 */
@Composable
fun ProfilePillSelector(
    activeProfile: UserProfile,
    onSelect: (UserProfile) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(UserProfile.entries, key = { it.name }) { profile ->
            val selected = profile == activeProfile
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val borderCol by animateColorAsState(
                targetValue = if (selected) {
                    AslenThemeTokens.semantic.hairlineBorderStrong
                } else {
                    AslenThemeTokens.semantic.hairlineBorder
                },
                animationSpec = tween(220),
                label = "profile_border"
            )
            val textCol by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(220),
                label = "profile_text"
            )
            val dotColor = when (profile) {
                UserProfile.QUICK_20S -> ScienceEmerald
                UserProfile.ELDER_60 -> WarningAmber
                UserProfile.CHILD -> KaggleIceBlue
                UserProfile.DEEP_SCIENCE -> MaterialTheme.colorScheme.onSurface
            }
            val pillBg by animateColorAsState(
                targetValue = when {
                    selected && isDark -> VibeSage
                    selected -> ObsidianBg
                    isDark -> SurfaceCard
                    else -> Color.White
                },
                animationSpec = tween(220),
                label = "profile_bg"
            )
            val resolvedTextCol = when {
                selected -> Color.White
                else -> textCol
            }
            val resolvedBorderCol = when {
                selected && isDark -> Color.White.copy(alpha = 0.16f)
                selected -> ObsidianBg
                else -> borderCol
            }

            Surface(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(CircleShape)
                    .pressScaleHaptic { onSelect(profile) },
                shape = CircleShape,
                color = pillBg,
                border = BorderStroke(1.dp, resolvedBorderCol),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (selected) VibeCoral else dotColor.copy(alpha = 0.45f))
                    )
                    Text(
                        text = profile.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = resolvedTextCol,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Interactive Pinned Photo
// ---------------------------------------------------------------------------

/**
 * Full-bleed rounded photo canvas with numbered editorial pins and a dark translucent
 * overlay caption chip synchronized to [selectedPinId].
 */
@Composable
fun InteractivePinnedPhoto(
    bitmap: Bitmap?,
    pins: List<DetectedPin>,
    selectedPinId: Int?,
    onSelectPin: (DetectedPin) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 264.dp
) {
    val activePin = remember(pins, selectedPinId) {
        pins.firstOrNull { it.id == selectedPinId } ?: pins.firstOrNull()
    }
    val outerShape = RoundedCornerShape(22.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(outerShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, AslenThemeTokens.semantic.hairlineBorder, outerShape)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "İncelenen fotoğraf",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle bottom scrim for translucent overlay caption legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                        )
                    )
            )
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Görsel önizlemesi yok",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        pins.forEach { pin ->
            val isSelected = activePin?.id == pin.id
            val pinSize by animateDpAsState(
                targetValue = if (isSelected) 34.dp else 28.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "pin_size"
            )
            val pinBg by animateColorAsState(
                targetValue = if (isSelected) Color(0xFFFAFAFA) else Color(0xCC09090B),
                animationSpec = tween(200),
                label = "pin_bg"
            )
            val pinFg by animateColorAsState(
                targetValue = if (isSelected) Color(0xFF09090B) else Color(0xFFFAFAFA),
                animationSpec = tween(200),
                label = "pin_fg"
            )
            val borderCol by animateColorAsState(
                targetValue = if (isSelected) ScienceEmerald else Color.White.copy(alpha = 0.36f),
                animationSpec = tween(200),
                label = "pin_ring"
            )
            val xOff = maxWidth * pin.normX.coerceIn(0.06f, 0.94f) - pinSize / 2
            val bottomClearance = if (activePin != null) 78.dp else 12.dp
            val yOff = maxHeight * pin.normY.coerceIn(0.08f, 0.92f) - pinSize / 2

            Box(
                modifier = Modifier
                    .offset(
                        x = xOff.coerceIn(10.dp, (maxWidth - pinSize - 10.dp).coerceAtLeast(10.dp)),
                        y = yOff.coerceIn(10.dp, (maxHeight - pinSize - bottomClearance).coerceAtLeast(10.dp))
                    )
                    .size(pinSize)
                    .clip(CircleShape)
                    .background(pinBg)
                    .border(if (isSelected) 2.dp else 1.dp, borderCol, CircleShape)
                    .pressScaleHaptic { onSelectPin(pin) }
                    .semantics { contentDescription = "Etiket ${pin.id}: ${pin.label}" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${pin.id}",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = pinFg
                )
            }
        }

        // Translucent overlay caption chip
        if (activePin != null) {
            AnimatedContent(
                targetState = activePin,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                label = "pin_caption"
            ) { pin ->
                val chipShape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(chipShape)
                        .background(Color(0xCC121216))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), chipShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(ScienceEmerald.copy(alpha = 0.18f))
                            .border(1.dp, ScienceEmerald.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${pin.id}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = ScienceEmerald
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pin.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFAFAFA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (pin.detail.isNotBlank()) {
                            Text(
                                text = pin.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA1A1AA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (pin.confidence > 0f) {
                        Text(
                            text = "%${(pin.confidence * 100f).toInt().coerceIn(0, 100)}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = Color(0xFFD4D4D8)
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Semantic Verdict & Confidence
// ---------------------------------------------------------------------------

/**
 * Crisp editorial pill badge representing a [MythVerdict].
 */
@Composable
fun VerdictPill(
    verdict: MythVerdict,
    modifier: Modifier = Modifier
) {
    val accent = verdict.accentColor()
    val (container, _) = verdict.colors()
    val icon = when (verdict) {
        MythVerdict.TRUE -> Icons.Rounded.Verified
        MythVerdict.PARTIAL -> Icons.Rounded.WarningAmber
        MythVerdict.MYTH -> Icons.Rounded.ErrorOutline
        MythVerdict.INFO -> Icons.Rounded.Info
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = verdict.label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}

/**
 * Semantic animated verification confidence bar with tabular percentage readout.
 */
@Composable
fun VerificationConfidenceBar(
    verdict: MythVerdict,
    confidencePercent: Int,
    modifier: Modifier = Modifier
) {
    val clamped = confidencePercent.coerceIn(0, 100)
    val animatedFraction by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "confidence_bar"
    )
    val accent = when (verdict) {
        MythVerdict.TRUE -> ScienceEmerald
        MythVerdict.PARTIAL -> WarningAmber
        MythVerdict.MYTH -> MythCoral
        MythVerdict.INFO -> KaggleIceBlue
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Doğrulama güveni yüzde $clamped" },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GÜVEN DÜZEYİ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "%$clamped",
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceAtLeast(0.02f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = 0.72f), accent)
                        )
                    )
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Kaggle Data Science Card
// ---------------------------------------------------------------------------

internal fun formatCompactRecordCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}

/**
 * Bento card showcasing a [KaggleInsight] distribution with Ice Blue `#38BDF8` highlight bar
 * and single-line compact tabular numeric readouts.
 */
@Composable
fun KaggleHistogramCard(
    insight: KaggleInsight,
    modifier: Modifier = Modifier
) {
    val formattedValue = remember(insight.observedValue) {
        if (insight.observedValue % 1.0 == 0.0) {
            insight.observedValue.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", insight.observedValue)
        }
    }
    val compactRecordLabel = remember(insight.recordCount) {
        "${formatCompactRecordCount(insight.recordCount)} kayıt"
    }

    EditorialCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        elevated = false,
        borderColor = KaggleIceBlue.copy(alpha = 0.24f),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KaggleIceBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = KaggleIceBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CANLI DAĞILIM",
                        style = MaterialTheme.typography.labelSmall,
                        color = KaggleIceBlue
                    )
                    Text(
                        text = insight.metricName.ifBlank { insight.domain },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = KaggleIceBlue.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, KaggleIceBlue.copy(alpha = 0.3f))
            ) {
                Text(
                    text = "%${insight.percentile} dilim",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = KaggleIceBlue,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = formattedValue,
                    style = MaterialTheme.typography.headlineMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline()
                )
                if (insight.unit.isNotBlank()) {
                    Text(
                        text = insight.unit,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
            ) {
                Text(
                    text = compactRecordLabel,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (insight.histogramBins.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            AslenHistogramChart(insight = insight)
        }

        if (insight.interpretation.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = insight.interpretation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Floating Glass TTS Mini-Player
// ---------------------------------------------------------------------------

/**
 * tubik #26787072 floating `#1C1C1E` TTS capsule (`28.dp` radius, `1.dp` `White 0.10f` border)
 * with a `TubikIceBlue` (`#C5E5EE`) play/stop circle (`#141414` icon) and a 5-bar minimal
 * animated waveform when [isSpeaking] is true.
 */
@Composable
fun FloatingGlassTtsBar(
    title: String,
    isSpeaking: Boolean,
    profile: UserProfile,
    onToggleSpeak: () -> Unit,
    modifier: Modifier = Modifier,
    speedOverride: Float? = null,
    onCycleSpeed: (() -> Unit)? = null
) {
    val activeRate = speedOverride ?: profile.ttsRate
    val rateLabel = remember(activeRate) {
        String.format(Locale.US, "%.2gx", activeRate)
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassShape = RoundedCornerShape(28.dp)
    val capsuleBg = if (isDark) Color(0xEC1C1C1E) else Color(0xF5FFFFFF)
    val capsuleBorder = if (isSpeaking) {
        TubikIceBlue.copy(alpha = 0.45f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.10f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        shape = glassShape,
        color = capsuleBg,
        border = BorderStroke(1.dp, capsuleBorder),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FiveBarWaveform(
                isAnimating = isSpeaking,
                activeColor = TubikIceBlue,
                idleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSpeaking) "SESLİ ANLATILIYOR" else "SESLİ DİNLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSpeaking) TubikIceBlue else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = title.ifBlank { profile.title },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .pressScaleHaptic(enabled = onCycleSpeed != null) {
                        onCycleSpeed?.invoke()
                    }
                    .semantics {
                        contentDescription = "Sesli okuma hızını değiştir"
                    },
                shape = CircleShape,
                color = if (speedOverride != null) {
                    TubikIceBlue.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (speedOverride != null) {
                        TubikIceBlue.copy(alpha = 0.65f)
                    } else {
                        AslenThemeTokens.semantic.hairlineBorder
                    }
                )
            ) {
                Text(
                    text = rateLabel,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    fontWeight = if (speedOverride != null) FontWeight.Bold else FontWeight.Medium,
                    color = if (speedOverride != null) TubikIceBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(TubikIceBlue)
                    .pressScaleHaptic(onClick = onToggleSpeak)
                    .semantics {
                        contentDescription = if (isSpeaking) "Sesli anlatımı durdur" else "Sesli anlatımı başlat"
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = TubikInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FiveBarWaveform(
    isAnimating: Boolean,
    activeColor: Color,
    idleColor: Color,
    modifier: Modifier = Modifier
) {
    val phase = if (isAnimating) {
        val transition = rememberInfiniteTransition(label = "tts_wave")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "tts_phase"
        )
        value
    } else {
        0f
    }

    val restHeights = listOf(0.32f, 0.58f, 0.42f, 0.68f, 0.28f)
    Row(
        modifier = modifier
            .width(26.dp)
            .height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        restHeights.forEachIndexed { idx, baseFraction ->
            val fraction = if (isAnimating) {
                val wave = (sin(phase + idx * 1.1f) + 1f) * 0.5f
                (0.24f + wave * 0.72f).coerceIn(0.22f, 0.98f)
            } else {
                baseFraction
            }
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(20.dp * fraction)
                    .clip(CircleShape)
                    .background(if (isAnimating) activeColor else idleColor)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Bottom Sheets (Poster Preview & Quick API Settings)
// ---------------------------------------------------------------------------

/**
 * Magazine-quality live preview sheet for the generated 1080×1350 (4:5) PNG infographic poster.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosterPreviewBottomSheet(
    posterFile: File?,
    isGenerating: Boolean,
    onDismiss: () -> Unit,
    onShare: (File) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = AslenThemeTokens.semantic.scrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "POSTER ÖNİZLEME",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScienceEmerald
                    )
                    Text(
                        text = "1080 × 1350 · İnfografik Kart",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                AslenIconPillButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Kapat",
                    onClick = onDismiss
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, AslenThemeTokens.semantic.hairlineBorderStrong, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isGenerating -> {
                        AslenShimmerBlock(
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 18.dp
                        )
                        Surface(
                            shape = CircleShape,
                            color = AslenThemeTokens.semantic.glassSurface,
                            border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorderStrong)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PulseDot(color = ScienceEmerald)
                                Text(
                                    text = "Poster hazırlanıyor…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    posterFile != null && posterFile.exists() -> {
                        AsyncImage(
                            model = posterFile,
                            contentDescription = "Aslen infografik poster önizlemesi",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Poster oluşturulamadı",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AslenSecondaryButton(
                    text = "Kapat",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                AslenPrimaryButton(
                    text = "Paylaş",
                    icon = Icons.Rounded.Share,
                    enabled = !isGenerating && posterFile != null && posterFile.exists(),
                    onClick = { posterFile?.let(onShare) },
                    modifier = Modifier.weight(1.6f)
                )
            }
        }
    }
}

/**
 * 1-tap API & model configuration bottom sheet accessible from every profile on the main screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickApiSettingsSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var apiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var workerUrl by remember(settings.workerUrl) { mutableStateOf(settings.workerUrl) }
    var modelName by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    var showApiKey by remember { mutableStateOf(false) }

    val modelPresets = GEMINI_MODEL_PRESETS
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        focusedBorderColor = ScienceEmerald.copy(alpha = 0.7f),
        unfocusedBorderColor = AslenThemeTokens.semantic.hairlineBorder,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = ScienceEmerald,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = ScienceEmerald
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = AslenThemeTokens.semantic.scrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "HIZLI API AYARLARI",
                        style = MaterialTheme.typography.labelSmall,
                        color = KaggleIceBlue
                    )
                    Text(
                        text = "Gemini & Worker Bağlantısı",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                AslenIconPillButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Kapat",
                    onClick = onDismiss
                )
            }

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("Gemini API Anahtarı") },
                placeholder = { Text("AIza...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showApiKey) "Gizle" else "Göster",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = workerUrl,
                onValueChange = { workerUrl = it },
                label = { Text("Worker URL (İsteğe Bağlı)") },
                placeholder = { Text("https://aslen-worker.example.workers.dev") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Cloud,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = modelName,
                onValueChange = { modelName = it },
                label = { Text("Gemini Modeli") },
                placeholder = { Text(DEFAULT_GEMINI_MODEL) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(modelPresets) { preset ->
                    val selected = modelName.trim() == preset
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .pressScaleHaptic { modelName = preset },
                        shape = CircleShape,
                        color = if (selected) {
                            ScienceEmerald.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) ScienceEmerald.copy(alpha = 0.48f)
                            else AslenThemeTokens.semantic.hairlineBorder
                        )
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ScienceEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = AslenThemeTokens.semantic.hairlineBorder)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Anahtarların yalnızca bu cihazda saklanır, dışarı gönderilmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AslenSecondaryButton(
                    text = "İptal",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                AslenPrimaryButton(
                    text = "Kaydet",
                    onClick = {
                        onSave(
                            settings.copy(
                                geminiApiKey = apiKey.trim(),
                                workerUrl = workerUrl.trim(),
                                geminiModel = normalizeGeminiModel(modelName)
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1.5f)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Upgraded Shared Components (Backward-compatible with existing screens)
// ---------------------------------------------------------------------------

@Composable
fun AslenSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    border: BorderStroke? = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder),
    contentPadding: PaddingValues = PaddingValues(AslenSpacing.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedBorder = when {
        border == null -> Color.Transparent
        border.brush is androidx.compose.ui.graphics.SolidColor -> (border.brush as androidx.compose.ui.graphics.SolidColor).value
        else -> AslenThemeTokens.semantic.hairlineBorder
    }
    EditorialCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        borderColor = resolvedBorder,
        containerColor = containerColor,
        contentPadding = contentPadding,
        onClick = onClick,
        content = content
    )
}

@Composable
fun AslenSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { heading() },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun AslenVerdictBadge(
    verdict: MythVerdict,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    VerdictPill(
        verdict = verdict,
        modifier = modifier
    )
}

@Composable
fun AslenProfileSelector(
    selectedProfile: UserProfile,
    onSelect: (UserProfile) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    ProfilePillSelector(
        activeProfile = selectedProfile,
        onSelect = onSelect,
        modifier = modifier,
        contentPadding = contentPadding
    )
}

@Composable
fun AslenStepRow(
    number: Int,
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = ScienceEmerald,
    large: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AslenSpacing.md),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            modifier = Modifier.size(if (large) 32.dp else 26.dp),
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorderStrong)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$number",
                    style = (if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium).tabular(),
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
        }
        Text(
            text = text,
            style = if (large) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp)
        )
    }
}

@Composable
fun AslenMetricTile(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    accentColor: Color = ScienceEmerald
) {
    EditorialCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        containerColor = containerColor,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.tabular(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AslenEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    EditorialCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            action?.let {
                Spacer(Modifier.height(4.dp))
                it()
            }
        }
    }
}

@Composable
fun AslenPinnedPhoto(
    bitmap: Bitmap,
    pins: List<DetectedPin>,
    modifier: Modifier = Modifier,
    height: Dp = 248.dp
) {
    var selectedPinId by remember(pins) { mutableStateOf(pins.firstOrNull()?.id) }
    InteractivePinnedPhoto(
        bitmap = bitmap,
        pins = pins,
        selectedPinId = selectedPinId,
        onSelectPin = { selectedPinId = it.id },
        modifier = modifier,
        height = height
    )
}

@Composable
fun AslenPercentileGauge(
    percentile: Int,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = if (percentile >= 70) WarningAmber else KaggleIceBlue

    Box(
        modifier = modifier
            .size(84.dp)
            .semantics { contentDescription = "Yüzde $percentile persentil" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 7.dp.toPx()
            val pad = strokeWidth / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = 140f,
                sweepAngle = 260f * (percentile / 100f).coerceIn(0.05f, 1f),
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "%$percentile",
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "DİLİM",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Crisp native Compose histogram chart with VibeCoral `#F06449` highlight bar. */
@Composable
fun AslenHistogramChart(
    insight: KaggleInsight,
    modifier: Modifier = Modifier
) {
    val bins = insight.histogramBins
    if (bins.isEmpty()) return
    val maxVal = (bins.maxOfOrNull { it.coerceAtLeast(1) } ?: 1).toFloat()
    val normalBar = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeBar = VibeCoral

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .semantics { contentDescription = "${insight.metricName} dağılım grafiği" }
        ) {
            val count = bins.size
            val gap = 8.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(8.dp.toPx())
            val maxBarHeight = size.height - 6.dp.toPx()

            bins.forEachIndexed { idx, value ->
                val frac = (value / maxVal).coerceIn(0.08f, 1f)
                val h = maxBarHeight * frac
                val x = idx * (barWidth + gap)
                val y = size.height - h
                drawRoundRect(
                    color = if (idx == insight.highlightBinIndex) activeBar else normalBar,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        val labels = insight.binLabels.take(bins.size)
        if (labels.isNotEmpty()) {
            val labelIndices = remember(labels.size) {
                val size = labels.size
                if (size <= 5) {
                    labels.indices.toList()
                } else {
                    listOf(
                        0,
                        size / 4,
                        size / 2,
                        (3 * size) / 4,
                        size - 1
                    ).distinct().sorted()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labelIndices.forEach { idx ->
                    val isUser = idx == insight.highlightBinIndex
                    Text(
                        text = labels[idx],
                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp),
                        fontWeight = if (isUser) FontWeight.Bold else FontWeight.Medium,
                        color = if (isUser) activeBar else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
fun AslenVerdictCard(
    verdict: MythVerdict,
    claim: String,
    explanation: String,
    sources: List<String>,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    val (container, content) = verdict.colors()
    val accent = verdict.accentColor()

    EditorialCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        containerColor = container,
        borderColor = accent.copy(alpha = 0.28f),
        contentPadding = PaddingValues(if (large) 20.dp else 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VerdictPill(verdict = verdict)
            Text(
                text = "DOĞRU MU, HURAFE Mİ?",
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.8f)
            )
        }
        if (claim.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "“$claim”",
                style = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                color = content
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = explanation,
            style = if (large) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            color = content.copy(alpha = 0.92f)
        )
        if (sources.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Kaynak: ${sources.joinToString(" · ")}",
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.72f)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// VibeMove Signature Components
// ---------------------------------------------------------------------------

/**
 * VibeMove category rounded-square tile (`#212124` idle, `VibeSage` fill + crisp highlight
 * border when selected) with centered icon and clean label underneath.
 */
@Composable
fun VibeCategoryTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(18.dp)
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> VibeSage
            isDark -> SurfaceCard
            else -> Color.White
        },
        animationSpec = tween(220),
        label = "vibe_cat_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> VibeCoral.copy(alpha = 0.72f)
            isDark -> HairlineBorder
            else -> Color.Black.copy(alpha = 0.08f)
        },
        animationSpec = tween(220),
        label = "vibe_cat_border"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected -> Color.White
            isDark -> Color.White.copy(alpha = 0.88f)
            else -> ObsidianBg
        },
        animationSpec = tween(220),
        label = "vibe_cat_fg"
    )

    Surface(
        modifier = modifier
            .clip(shape)
            .pressScaleHaptic(onClick = onClick)
            .semantics { contentDescription = label },
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.sp),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * VibeMove 3-column progress ring card (`#212124`, `18.dp` radius):
 * top-left animated circular progress ring with centered icon, bold white tabular metric below,
 * and muted gray unit label.
 */
@Composable
fun VibeProgressRingCard(
    icon: ImageVector,
    value: String,
    unit: String,
    progress: Float,
    accentColor: Color = VibeCoral,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "vibe_ring_progress"
    )
    val shape = RoundedCornerShape(18.dp)
    val cardBg = if (isDark) SurfaceCard else Color.White
    val borderCol = if (isDark) HairlineBorder else Color.Black.copy(alpha = 0.08f)
    val trackCol = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)

    Surface(
        modifier = modifier,
        shape = shape,
        color = cardBg,
        border = BorderStroke(1.dp, borderCol),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 3.2.dp.toPx()
                    val pad = stroke / 2f
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    drawArc(
                        color = trackCol,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress.coerceAtLeast(0.06f),
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * VibeMove warm yellow (`#EBB938`) minimal line-art sun/lens mascot rendered in pure Compose [Canvas].
 */
@Composable
fun VibeMascotSunLens(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(64.dp)
            .semantics { contentDescription = "Aslen güneş mercek maskotu" }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val bodyRadius = minOf(w, h) * 0.27f
        val rayInner = bodyRadius * 1.32f
        val rayOuter = minOf(w, h) * 0.46f
        val strokeWidth = (minOf(w, h) * 0.042f).coerceAtLeast(1.8.dp.toPx())

        // 8 crisp minimal sun rays
        for (i in 0 until 8) {
            val angle = (i * 45.0) * (PI / 180.0)
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            val outer = if (i % 2 == 0) rayOuter else rayInner + (rayOuter - rayInner) * 0.72f
            drawLine(
                color = VibeSunYellow,
                start = Offset(cx + cosA * rayInner, cy + sinA * rayInner),
                end = Offset(cx + cosA * outer, cy + sinA * outer),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }

        // Soft warm yellow lens body + crisp outline ring
        drawCircle(
            color = VibeSunYellow.copy(alpha = 0.22f),
            radius = bodyRadius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = VibeSunYellow,
            radius = bodyRadius,
            center = Offset(cx, cy),
            style = Stroke(width = strokeWidth)
        )

        // Friendly minimal eyes + calm smile inside the lens
        val eyeRadius = (bodyRadius * 0.12f).coerceAtLeast(1.6.dp.toPx())
        val eyeOffsetX = bodyRadius * 0.34f
        val eyeY = cy - bodyRadius * 0.12f
        drawCircle(
            color = VibeSunYellow,
            radius = eyeRadius,
            center = Offset(cx - eyeOffsetX, eyeY)
        )
        drawCircle(
            color = VibeSunYellow,
            radius = eyeRadius,
            center = Offset(cx + eyeOffsetX, eyeY)
        )
        val smileWidth = bodyRadius * 0.66f
        val smileHeight = bodyRadius * 0.48f
        drawArc(
            color = VibeSunYellow,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - smileWidth / 2f, cy - smileHeight * 0.15f),
            size = Size(smileWidth, smileHeight),
            style = Stroke(width = strokeWidth * 0.85f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Adaptive atmospheric image backdrop inspired by `ozeldemirweb`'s opening hero:
 * - Upper 68% artwork or user photo with slow breathing zoom and smooth crossfade
 * - Dual vertical + subtle edge cinematic scrim melting seamlessly into `ObsidianBg`
 * - Breathing dual-accent radial glow + ultra-subtle editorial micro-grid
 */
@Composable
fun TubikAtmosphericBackdrop(
    @DrawableRes drawableRes: Int?,
    accentColor: Color,
    secondaryAccent: Color = TubikSage,
    bitmap: Bitmap? = null,
    imageAlpha: Float = 0.44f,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tubik_backdrop_motion")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tubik_backdrop_zoom"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tubik_backdrop_glow"
    )

    val animatedPrimary by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 520),
        label = "tubik_backdrop_primary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryAccent,
        animationSpec = tween(durationMillis = 520),
        label = "tubik_backdrop_secondary"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Layer 2: Upper 68% artwork or captured photo with smooth Crossfade
        Crossfade(
            targetState = Triple(drawableRes, bitmap, accentColor),
            animationSpec = tween(durationMillis = 520),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.68f)
                .align(Alignment.TopCenter),
            label = "tubik_backdrop_crossfade"
        ) { (resId, bmp, _) ->
            when {
                bmp != null -> Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = breathScale
                            scaleY = breathScale
                            alpha = imageAlpha
                        }
                )
                resId != null -> Image(
                    painter = painterResource(resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = breathScale
                            scaleY = breathScale
                            alpha = imageAlpha
                        }
                )
            }
        }

        // Layer 3: hero-shade cinematic vertical scrim + subtle radial edge vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to ObsidianBg.copy(alpha = 0.68f),
                            0.18f to ObsidianBg.copy(alpha = 0.24f),
                            0.46f to ObsidianBg.copy(alpha = 0.56f),
                            0.74f to ObsidianBg.copy(alpha = 0.94f),
                            1.00f to ObsidianBg
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to ObsidianBg.copy(alpha = 0.36f),
                            0.20f to Color.Transparent,
                            0.80f to Color.Transparent,
                            1.00f to ObsidianBg.copy(alpha = 0.36f)
                        )
                    )
                )
        )

        // Layer 4: hero-glow breathing dual radial aura + ultra-subtle upper editorial micro-grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle upper editorial micro-grid (1px lines fading downward)
            val stepPx = 42.dp.toPx()
            val gridHeight = h * 0.54f
            var x = stepPx
            while (x < w) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.032f), Color.Transparent),
                        startY = 0f,
                        endY = gridHeight
                    ),
                    start = Offset(x, 0f),
                    end = Offset(x, gridHeight),
                    strokeWidth = 1f
                )
                x += stepPx
            }
            var y = stepPx
            while (y < gridHeight) {
                val fade = (1f - y / gridHeight).coerceIn(0f, 1f)
                drawLine(
                    color = Color.White.copy(alpha = 0.025f * fade),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
                y += stepPx
            }

            // Primary upper-left/center palette aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.24f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.24f, h * 0.20f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.24f, h * 0.20f)
            )

            // Secondary lower-right ambient aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedSecondary.copy(alpha = 0.14f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.84f, h * 0.52f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.84f, h * 0.52f)
            )
        }
    }
}


