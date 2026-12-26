package com.aslen.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.tabular
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private data class HandFanPose(
    val rotationZ: Float,
    val translationXDp: Float,
    val translationYDp: Float,
    val scale: Float,
    val alpha: Float
)

private val HandFanPoses = listOf(
    HandFanPose(rotationZ = 0f, translationXDp = 0f, translationYDp = 0f, scale = 1f, alpha = 1f),
    HandFanPose(rotationZ = 6.5f, translationXDp = 18f, translationYDp = 10f, scale = 0.945f, alpha = 0.88f),
    HandFanPose(rotationZ = -6f, translationXDp = -16f, translationYDp = 20f, scale = 0.89f, alpha = 0.76f),
    HandFanPose(rotationZ = 11f, translationXDp = 26f, translationYDp = 30f, scale = 0.835f, alpha = 0.64f)
)

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/**
 * Tactile 3D hand-fanned card deck inspired by physical cards held in hand.
 * All high-frequency drag/tilt transforms and the diagonal specular sheen execute
 * strictly inside the draw phase ([graphicsLayer] / [drawWithContent]) to avoid
 * layout recomposition during gestures.
 */
@Composable
fun <T> HandFanned3DDeck(
    items: List<T>,
    modifier: Modifier = Modifier,
    cardHeight: Dp = 320.dp,
    onCardSelected: (T) -> Unit,
    cardContent: @Composable BoxScope.(item: T, isFront: Boolean, dragProgress: Float) -> Unit
) {
    if (items.isEmpty()) return

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val itemCount = items.size
    val canCycle = itemCount > 1
    var currentIndex by remember(itemCount) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, itemCount - 1)
    var isAnimatingOut by remember { mutableStateOf(false) }

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }

    val densityPx = density.density
    val thresholdPx = with(density) { 105.dp.toPx() }
    val cardShape = remember { RoundedCornerShape(24.dp) }
    val visibleCount = minOf(HandFanPoses.size, itemCount)

    // Quantized drag progress keeps caller-facing callback responsive without
    // forcing full card subtree recomposition on every sub-pixel pointer sample.
    val quantizedFrontDragProgress by remember(thresholdPx) {
        derivedStateOf {
            val raw = (abs(offsetX.value) / thresholdPx).coerceIn(0f, 1f)
            (raw * 12f).roundToInt() / 12f
        }
    }

    val cycleTo: (Int, Float) -> Unit = { delta, maxWidthPx ->
        if (canCycle && !isAnimatingOut) {
            isAnimatingOut = true
            val flingDirection = if (delta > 0) -1f else 1f
            scope.launch {
                val targetX = flingDirection * (maxWidthPx + with(density) { 180.dp.toPx() })
                val jobX = launch {
                    offsetX.animateTo(
                        targetValue = targetX,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    )
                }
                val jobY = launch {
                    offsetY.animateTo(
                        targetValue = with(density) { 16.dp.toPx() },
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    )
                }
                jobX.join()
                jobY.join()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentIndex = (safeIndex + delta + itemCount) % itemCount
                offsetX.snapTo(0f)
                offsetY.snapTo(0f)
                isAnimatingOut = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val deckWidthHolder = remember { floatArrayOf(with(density) { 360.dp.toPx() }) }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight + 38.dp)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val currentMaxWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
            deckWidthHolder[0] = currentMaxWidthPx

            // Draw back-to-front so depth 0 (active front card) renders on top.
            for (depth in (visibleCount - 1) downTo 0) {
                val itemIndex = (safeIndex + depth) % itemCount
                val item = items[itemIndex]
                val isFront = depth == 0
                val pose = HandFanPoses[depth]
                val forwardPose = HandFanPoses[(depth - 1).coerceAtLeast(0)]

                val cardBaseModifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .zIndex((visibleCount - depth).toFloat())
                    .graphicsLayer {
                        val dx = offsetX.value
                        val dy = offsetY.value
                        val dragProgress = (abs(dx) / thresholdPx).coerceIn(0f, 1f)
                        cameraDistance = 16f * densityPx

                        if (isFront) {
                            translationX = dx
                            translationY = dy * 0.62f
                            rotationY = (dx / 18f).coerceIn(-18f, 18f)
                            rotationX = (-dy / 28f).coerceIn(-10f, 10f)
                            rotationZ = (dx / 26f).coerceIn(-14f, 14f)
                            val liftScale = 1f + dragProgress * 0.018f
                            scaleX = liftScale
                            scaleY = liftScale
                            alpha = (1f - ((abs(dx) - thresholdPx * 1.35f) / (thresholdPx * 2.1f))
                                .coerceIn(0f, 0.35f))
                        } else {
                            val interp = if (canCycle) dragProgress else 0f
                            val txDp = lerpFloat(pose.translationXDp, forwardPose.translationXDp, interp)
                            val tyDp = lerpFloat(pose.translationYDp, forwardPose.translationYDp, interp)
                            val rz = lerpFloat(pose.rotationZ, forwardPose.rotationZ, interp)
                            val sc = lerpFloat(pose.scale, forwardPose.scale, interp)
                            val al = lerpFloat(pose.alpha, forwardPose.alpha, interp)

                            translationX = txDp * densityPx
                            translationY = tyDp * densityPx
                            rotationZ = rz
                            rotationX = lerpFloat(-2.5f, 0f, interp)
                            scaleX = sc
                            scaleY = sc
                            alpha = al
                        }
                    }
                    .shadow(
                        elevation = if (isFront) 16.dp else 10.dp,
                        shape = cardShape,
                        ambientColor = Color.Black,
                        spotColor = Color(0xCC000000),
                        clip = false
                    )
                    .clip(cardShape)
                    .background(
                        if (isFront) {
                            Brush.verticalGradient(
                                listOf(Color(0xFF2B2F40), Color(0xFF1A1D28), Color(0xFF12141D))
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(Color(0xFF232634), Color(0xFF14161F), Color(0xFF0E1017))
                            )
                        }
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = if (isFront) 0.28f else 0.18f),
                                0.48f to Color.White.copy(alpha = if (isFront) 0.08f else 0.05f),
                                1.0f to Color.Black.copy(alpha = 0.50f)
                            )
                        ),
                        shape = cardShape
                    )
                    .let { base ->
                        if (!isFront) {
                            base
                        } else {
                            base
                                .drawWithContent {
                                    drawContent()
                                    // Physical laminated specular light sheen shifting with tilt/drag.
                                    val dx = offsetX.value
                                    val dy = offsetY.value
                                    val dragP = (abs(dx) / thresholdPx).coerceIn(0f, 1f)
                                    val normX = (dx / (currentMaxWidthPx * 0.8f)).coerceIn(-1f, 1f)
                                    val normY = (dy / (size.height.coerceAtLeast(1f) * 0.6f)).coerceIn(-1f, 1f)
                                    val sheenAlpha = lerpFloat(0.08f, 0.17f, dragP)
                                    val startX = size.width * (0.05f + normX * 0.35f)
                                    val startY = size.height * (-0.15f + normY * 0.25f)
                                    val endX = size.width * (0.85f + normX * 0.35f)
                                    val endY = size.height * (0.95f + normY * 0.25f)

                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Transparent,
                                                0.36f to Color.White.copy(alpha = sheenAlpha * 0.22f),
                                                0.50f to Color.White.copy(alpha = sheenAlpha),
                                                0.64f to Color.White.copy(alpha = sheenAlpha * 0.2f),
                                                1.0f to Color.Transparent
                                            ),
                                            start = Offset(startX, startY),
                                            end = Offset(endX, endY)
                                        )
                                    )

                                    // Razor-thin luminous top rim glint for tactile card separation.
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.14f + dragP * 0.06f),
                                                Color.Transparent
                                            ),
                                            startY = 0f,
                                            endY = size.height * 0.06f
                                        )
                                    )
                                }
                                .pointerInput(safeIndex, itemCount) {
                                    detectTapGestures(
                                        onTap = {
                                            if (!isAnimatingOut) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCardSelected(item)
                                            }
                                        }
                                    )
                                }
                                .pointerInput(safeIndex, itemCount, canCycle) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        if (isAnimatingOut) return@awaitEachGesture

                                        var totalDx = 0f
                                        var totalDy = 0f
                                        var lockedHorizontal = false
                                        val slop = viewConfiguration.touchSlop

                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break

                                            if (!change.pressed) {
                                                if (lockedHorizontal) {
                                                    val dxNow = offsetX.value
                                                    if (canCycle && abs(dxNow) > thresholdPx) {
                                                        isAnimatingOut = true
                                                        val dir = if (dxNow >= 0f) 1f else -1f
                                                        val nextDelta = if (dir < 0f) 1 else -1
                                                        scope.launch {
                                                            val targetX = dir * (currentMaxWidthPx + with(density) { 180.dp.toPx() })
                                                            val jobX = launch {
                                                                offsetX.animateTo(
                                                                    targetValue = targetX,
                                                                    animationSpec = tween(
                                                                        durationMillis = 180,
                                                                        easing = FastOutSlowInEasing
                                                                    )
                                                                )
                                                            }
                                                            val jobY = launch {
                                                                offsetY.animateTo(
                                                                    targetValue = offsetY.value * 1.15f,
                                                                    animationSpec = tween(durationMillis = 180)
                                                                )
                                                            }
                                                            jobX.join()
                                                            jobY.join()
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            currentIndex = (safeIndex + nextDelta + itemCount) % itemCount
                                                            offsetX.snapTo(0f)
                                                            offsetY.snapTo(0f)
                                                            isAnimatingOut = false
                                                        }
                                                    } else {
                                                        scope.launch {
                                                            launch {
                                                                offsetX.animateTo(
                                                                    targetValue = 0f,
                                                                    animationSpec = spring(
                                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                        stiffness = Spring.StiffnessMediumLow
                                                                    )
                                                                )
                                                            }
                                                            launch {
                                                                offsetY.animateTo(
                                                                    targetValue = 0f,
                                                                    animationSpec = spring(
                                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                        stiffness = Spring.StiffnessMediumLow
                                                                    )
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                break
                                            }

                                            val delta = change.positionChange()
                                            totalDx += delta.x
                                            totalDy += delta.y

                                            if (!lockedHorizontal) {
                                                // Yield cleanly to parent vertical scrolling when swipe is clearly vertical.
                                                if (abs(totalDy) > slop && abs(totalDy) > abs(totalDx) * 1.25f) {
                                                    break
                                                }
                                                if (abs(totalDx) > slop && abs(totalDx) >= abs(totalDy) * 0.7f) {
                                                    lockedHorizontal = true
                                                }
                                            }

                                            if (lockedHorizontal) {
                                                change.consume()
                                                val resist = if (canCycle) 1f else 0.42f
                                                val targetDx = offsetX.value + delta.x * resist
                                                val targetDy = (offsetY.value + delta.y * 0.55f)
                                                    .coerceIn(-with(density) { 48.dp.toPx() }, with(density) { 48.dp.toPx() })
                                                scope.launch {
                                                    offsetX.snapTo(targetDx)
                                                    offsetY.snapTo(targetDy)
                                                }
                                            }
                                        }
                                    }
                                }
                        }
                    }

                Box(modifier = cardBaseModifier) {
                    cardContent(
                        this,
                        item,
                        isFront,
                        if (isFront) quantizedFrontDragProgress else 0f
                    )
                }
            }
        }

        // Sleek minimal Deck Control Strip
        DeckControlStrip(
            currentIndex = safeIndex,
            totalCount = itemCount,
            canCycle = canCycle && !isAnimatingOut,
            onPrevious = { cycleTo(-1, deckWidthHolder[0]) },
            onNext = { cycleTo(1, deckWidthHolder[0]) }
        )
    }
}

@Composable
private fun DeckControlStrip(
    currentIndex: Int,
    totalCount: Int,
    canCycle: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val counterText = remember(currentIndex, totalCount) {
        val cur = (currentIndex + 1).toString().padStart(2, '0')
        val tot = totalCount.toString().padStart(2, '0')
        "$cur / $tot"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DeckNavMicroButton(
            icon = Icons.Rounded.ChevronLeft,
            contentDescription = "Önceki kart",
            enabled = canCycle,
            onClick = onPrevious
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = counterText,
                style = MaterialTheme.typography.labelMedium.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (totalCount <= 8) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalCount) { idx ->
                        val isActive = idx == currentIndex
                        val pillWidth by animateDpAsState(
                            targetValue = if (isActive) 18.dp else 6.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "deck_dot_w"
                        )
                        val pillColor by animateColorAsState(
                            targetValue = if (isActive) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                            },
                            animationSpec = tween(220),
                            label = "deck_dot_c"
                        )
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(pillColor)
                        )
                    }
                }
            } else {
                val progress = (currentIndex + 1).toFloat() / totalCount.coerceAtLeast(1).toFloat()
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.1f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface)
                    )
                }
            }
        }

        DeckNavMicroButton(
            icon = Icons.Rounded.ChevronRight,
            contentDescription = "Sonraki kart",
            enabled = canCycle,
            onClick = onNext
        )
    }
}

@Composable
private fun DeckNavMicroButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val rimBrush = if (isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (enabled) 0.28f else 0.10f),
                0.5f to Color.White.copy(alpha = if (enabled) 0.08f else 0.03f),
                1.0f to Color.Black.copy(alpha = 0.50f)
            )
        )
    } else {
        val borderCol = if (enabled) {
            AslenThemeTokens.semantic.hairlineBorderStrong
        } else {
            AslenThemeTokens.semantic.hairlineBorder
        }
        Brush.verticalGradient(listOf(borderCol, borderCol))
    }
    val fillBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF282C3C), Color(0xFF171923), Color(0xFF101219))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFFF0F1F5))
        )
    }
    val tintCol = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    }

    Surface(
        modifier = Modifier
            .size(38.dp)
            .shadow(
                elevation = if (enabled && isDark) 8.dp else 0.dp,
                shape = CircleShape,
                ambientColor = Color.Black,
                spotColor = Color(0xCC000000),
                clip = false
            )
            .clip(CircleShape)
            .pressScaleHaptic(enabled = enabled, onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            },
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.25.dp, rimBrush)
    ) {
        Box(
            modifier = Modifier.background(fillBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintCol,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Reusable Obsidian 3D sculpted spatial card with ambient drop shadow, 3-stop top-lit
 * volumetric gradient, 1.5dp beveled rim border, subtle press/touch-reactive perspective tilt
 * (`cameraDistance = 14f * density`), and a luminous top-edge specular highlight.
 * All rapid tilt transforms execute strictly in the draw phase via [graphicsLayer].
 */
@Composable
fun Spatial3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = SurfaceCard,
    borderColor: Color = HairlineBorderStrong,
    specularAlpha: Float = 0.20f,
    maxTiltDegrees: Float = 6.5f,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val densityPx = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val spatialTilt = LocalSpatialTilt.current

    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }
    val pressScale = remember { Animatable(1f) }
    val pressTravelDp = remember { Animatable(0f) }

    val bodyBrush = remember(containerColor, isDark) {
        when {
            containerColor == SurfaceCard && isDark -> Brush.verticalGradient(
                listOf(Color(0xFF232634), Color(0xFF14161F), Color(0xFF0E1017))
            )
            isDark -> Brush.verticalGradient(
                listOf(
                    lerp(containerColor, Color.White, 0.11f),
                    containerColor,
                    lerp(containerColor, Color.Black, 0.30f)
                )
            )
            else -> Brush.verticalGradient(
                listOf(
                    lerp(containerColor, Color.White, 0.28f),
                    containerColor,
                    lerp(containerColor, Color.Black, 0.05f)
                )
            )
        }
    }

    val pedestalColor = remember(containerColor, isDark) {
        when {
            containerColor == SurfaceCard && isDark -> Color(0xFF06070C)
            isDark -> lerp(containerColor, Color.Black, 0.58f)
            else -> Color(0xFFD5D8E4)
        }
    }

    val rimBrush = remember(borderColor, specularAlpha, isDark) {
        val topRim = when {
            borderColor == HairlineBorder || borderColor == HairlineBorderStrong ->
                Color.White.copy(alpha = specularAlpha.coerceAtLeast(0.28f))
            else -> lerp(borderColor, Color.White, 0.34f).copy(
                alpha = (borderColor.alpha * 1.15f).coerceIn(0.28f, 0.78f)
            )
        }
        val midRim = when {
            borderColor == HairlineBorder || borderColor == HairlineBorderStrong ->
                Color.White.copy(alpha = 0.08f)
            else -> borderColor.copy(alpha = (borderColor.alpha * 0.72f).coerceAtLeast(0.08f))
        }
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to topRim,
                0.48f to midRim,
                1.0f to Color.Black.copy(alpha = if (isDark) 0.50f else 0.16f)
            )
        )
    }

    Box(
        modifier = modifier,
        propagateMinConstraints = true
    ) {
        // 4.dp physical 3D extruded bottom pedestal wall + deep cast shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .shadow(
                    elevation = if (isDark) 14.dp else 8.dp,
                    shape = shape,
                    ambientColor = if (isDark) Color.Black else Color.Black.copy(alpha = 0.22f),
                    spotColor = if (isDark) Color(0xCC000000) else Color.Black.copy(alpha = 0.28f),
                    clip = false
                )
                .clip(shape)
                .background(pedestalColor)
                .border(
                    width = 1.dp,
                    color = if (isDark) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.14f),
                    shape = shape
                )
        )

        // Raised top face with live spatial tilt sheen & +3.dp press travel into pedestal
        Box(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .graphicsLayer {
                    cameraDistance = 14f * densityPx
                    rotationX = tiltX.value - spatialTilt.y * 1.2f
                    rotationY = tiltY.value + spatialTilt.x * 1.4f
                    translationY = pressTravelDp.value * densityPx
                    scaleX = pressScale.value
                    scaleY = pressScale.value
                }
                .clip(shape)
                .background(bodyBrush)
                .border(width = 1.5.dp, brush = rimBrush, shape = shape)
                .drawWithContent {
                    drawContent()
                    // Crisp top-edge specular highlight line shifting horizontally with phone tilt.
                    val lineHeightPx = 1.35.dp.toPx()
                    val peak = (0.50f + spatialTilt.x * 0.34f).coerceIn(0.16f, 0.84f)
                    val leftStop = (peak - 0.28f).coerceAtLeast(0.02f)
                    val rightStop = (peak + 0.28f).coerceAtMost(0.98f)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                leftStop to Color.White.copy(alpha = specularAlpha * 0.65f),
                                peak to Color.White.copy(alpha = (specularAlpha * 1.35f).coerceAtMost(0.65f)),
                                rightStop to Color.White.copy(alpha = specularAlpha * 0.65f),
                                1.0f to Color.Transparent
                            )
                        ),
                        topLeft = Offset(0f, 0f),
                        size = androidx.compose.ui.geometry.Size(size.width, lineHeightPx)
                    )
                }
                .pointerInput(onClick, maxTiltDegrees) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        val slop = viewConfiguration.touchSlop
                        var movedBeyondSlop = false

                        fun applyTilt(pos: Offset) {
                            val nx = ((pos.x / w) * 2f - 1f).coerceIn(-1f, 1f)
                            val ny = ((pos.y / h) * 2f - 1f).coerceIn(-1f, 1f)
                            scope.launch {
                                tiltY.snapTo(nx * maxTiltDegrees)
                                tiltX.snapTo(-ny * maxTiltDegrees)
                            }
                        }

                        applyTilt(down.position)
                        scope.launch {
                            launch {
                                pressScale.animateTo(
                                    targetValue = 0.982f,
                                    animationSpec = tween(durationMillis = 90)
                                )
                            }
                            launch {
                                pressTravelDp.animateTo(
                                    targetValue = 3f,
                                    animationSpec = tween(durationMillis = 90)
                                )
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break

                            val dist = (change.position - down.position).getDistance()
                            if (dist > slop) {
                                movedBeyondSlop = true
                            }

                            if (!change.pressed) {
                                val shouldTriggerClick = !movedBeyondSlop &&
                                    !change.isConsumed &&
                                    onClick != null &&
                                    change.position.x in 0f..w &&
                                    change.position.y in 0f..h

                                scope.launch {
                                    launch {
                                        tiltX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                    launch {
                                        tiltY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                    launch {
                                        pressScale.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                    launch {
                                        pressTravelDp.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                }

                                if (shouldTriggerClick) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClick.invoke()
                                }
                                break
                            } else if (!movedBeyondSlop) {
                                applyTilt(change.position)
                            }
                        }
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

