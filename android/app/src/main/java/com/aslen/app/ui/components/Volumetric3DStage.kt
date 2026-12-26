package com.aslen.app.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.ScienceEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Normalized handheld device tilt (`x`, `y` in `-1f..1f`) driven by gravity/accelerometer sensors.
 * Defaults to [Offset.Zero] on devices without sensors or during previews.
 */
val LocalSpatialTilt = compositionLocalOf { Offset.Zero }

/**
 * Provides smoothly low-pass-filtered [LocalSpatialTilt] to the entire composable subtree
 * using [Sensor.TYPE_GRAVITY] with automatic fallback to [Sensor.TYPE_ACCELEROMETER].
 * Requires zero runtime permissions and degrades gracefully to [Offset.Zero].
 */
@Composable
fun ProvideSpatialTilt(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    var tilt by remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context) {
        val sensorManager = runCatching {
            context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        }.getOrNull()

        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            onDispose { }
        } else {
            var smoothX = 0f
            var smoothY = 0f
            val alpha = 0.08f

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.values.size < 2) return
                    // Normalize natural portrait handheld orientation into -1f..1f.
                    val targetX = (-event.values[0] / 6.5f).coerceIn(-1f, 1f)
                    val targetY = ((event.values[1] - 4.2f) / 6.5f).coerceIn(-1f, 1f)

                    smoothX += (targetX - smoothX) * alpha
                    smoothY += (targetY - smoothY) * alpha

                    // Avoid redundant state writes when delta is imperceptible.
                    if (kotlin.math.abs(smoothX - tilt.x) > 0.004f ||
                        kotlin.math.abs(smoothY - tilt.y) > 0.004f
                    ) {
                        tilt = Offset(smoothX, smoothY)
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            runCatching {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            }

            onDispose {
                runCatching { sensorManager.unregisterListener(listener) }
            }
        }
    }

    CompositionLocalProvider(LocalSpatialTilt provides tilt) {
        content()
    }
}

private data class DepthParticle(
    val normX: Float,
    val normY: Float,
    val depth: Float,
    val radiusDp: Float,
    val phaseOffset: Float
)

private val StageDepthParticles = listOf(
    // Far layer (depth 0.30f)
    DepthParticle(0.11f, 0.14f, 0.30f, 1.2f, 0.2f),
    DepthParticle(0.32f, 0.22f, 0.30f, 1.1f, 1.4f),
    DepthParticle(0.58f, 0.12f, 0.30f, 1.3f, 2.6f),
    DepthParticle(0.84f, 0.19f, 0.30f, 1.2f, 3.8f),
    DepthParticle(0.21f, 0.48f, 0.30f, 1.0f, 4.9f),
    DepthParticle(0.76f, 0.44f, 0.30f, 1.2f, 5.5f),
    // Mid layer (depth 0.65f)
    DepthParticle(0.16f, 0.31f, 0.65f, 1.6f, 0.9f),
    DepthParticle(0.45f, 0.29f, 0.65f, 1.5f, 2.1f),
    DepthParticle(0.69f, 0.34f, 0.65f, 1.7f, 3.3f),
    DepthParticle(0.91f, 0.39f, 0.65f, 1.5f, 4.4f),
    DepthParticle(0.34f, 0.56f, 0.65f, 1.4f, 5.1f),
    DepthParticle(0.83f, 0.62f, 0.65f, 1.6f, 1.7f),
    // Near layer (depth 1.00f)
    DepthParticle(0.08f, 0.64f, 1.00f, 2.0f, 0.5f),
    DepthParticle(0.27f, 0.72f, 1.00f, 1.9f, 2.4f),
    DepthParticle(0.52f, 0.68f, 1.00f, 2.1f, 3.9f),
    DepthParticle(0.73f, 0.78f, 1.00f, 1.8f, 4.7f),
    DepthParticle(0.92f, 0.71f, 1.00f, 2.0f, 5.8f),
    DepthParticle(0.42f, 0.85f, 1.00f, 1.9f, 1.2f)
)

/**
 * Full-screen 60fps native Compose 3D volumetric obsidian stage rendered behind the app.
 * Combines a tilt-reactive perspective vanishing floor grid, 3 parallax 3D glass/light spheres
 * with specular crescent highlights, and 18 multi-depth parallax micro-particles.
 */
@Composable
fun Volumetric3DStage(
    accentColor: Color = ScienceEmerald,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tilt = LocalSpatialTilt.current
    val transition = rememberInfiniteTransition(label = "volumetric_3d_stage")
    val breathPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stage_breath_phase"
    )

    val stageBase = if (isDark) Color(0xFF07080D) else Color(0xFFF3F4F8)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(stageBase)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            val tx = tilt.x
            val ty = tilt.y

            // 1. Subtle overhead volumetric atmosphere wash
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isDark) 0.14f else 0.08f),
                        accentColor.copy(alpha = if (isDark) 0.04f else 0.02f),
                        Color.Transparent
                    ),
                    center = Offset(
                        x = w * (0.5f + tx * 0.12f),
                        y = h * (0.08f + ty * 0.05f)
                    ),
                    radius = w.coerceAtLeast(360f) * 0.95f
                ),
                size = size
            )

            // 2. 3D Perspective Vanishing Floor Grid (bottom 42% of screen)
            drawPerspectiveFloorGrid(
                w = w,
                h = h,
                tx = tx,
                ty = ty,
                accentColor = accentColor,
                isDark = isDark
            )

            // 3. Three Layered 3D Volumetric Glass/Light Spheres (far -> mid -> near)
            val driftA = sin(breathPhase) * 10.dp.toPx()
            val driftB = cos(breathPhase * 0.85f + 1.1f) * 12.dp.toPx()
            val driftC = sin(breathPhase * 1.15f + 2.3f) * 14.dp.toPx()

            // Far sphere (depth 0.30f)
            drawVolumetricGlassSphere(
                center = Offset(
                    x = w * 0.82f + tx * 16.dp.toPx(),
                    y = h * 0.20f + ty * 12.dp.toPx() + driftA * 0.6f
                ),
                radius = w * 0.24f,
                tint = KaggleIceBlue,
                depthAlpha = if (isDark) 0.42f else 0.24f,
                tiltX = tx,
                tiltY = ty,
                isDark = isDark
            )

            // Mid sphere (depth 0.65f)
            drawVolumetricGlassSphere(
                center = Offset(
                    x = w * 0.16f + tx * 34.dp.toPx(),
                    y = h * 0.42f + ty * 24.dp.toPx() + driftB
                ),
                radius = w * 0.20f,
                tint = accentColor,
                depthAlpha = if (isDark) 0.54f else 0.30f,
                tiltX = tx,
                tiltY = ty,
                isDark = isDark
            )

            // Near sphere (depth 1.00f)
            drawVolumetricGlassSphere(
                center = Offset(
                    x = w * 0.78f + tx * 52.dp.toPx(),
                    y = h * 0.74f + ty * 34.dp.toPx() + driftC
                ),
                radius = w * 0.16f,
                tint = accentColor,
                depthAlpha = if (isDark) 0.62f else 0.34f,
                tiltX = tx,
                tiltY = ty,
                isDark = isDark
            )

            // 4. 3-Layer Parallax Depth Particles (18 crisp micro-dots)
            StageDepthParticles.forEach { p ->
                val parallaxX = tx * 32.dp.toPx() * p.depth
                val parallaxY = ty * 22.dp.toPx() * p.depth +
                    sin(breathPhase + p.phaseOffset) * 5.dp.toPx() * p.depth
                val px = (p.normX * w + parallaxX).coerceIn(-10f, w + 10f)
                val py = (p.normY * h + parallaxY).coerceIn(-10f, h + 10f)
                val pulse = 0.65f + 0.35f * sin(breathPhase * 1.5f + p.phaseOffset)
                val dotAlpha = (0.10f + 0.16f * p.depth) * pulse * (if (isDark) 1f else 0.6f)
                val dotColor = if (p.depth >= 0.9f) accentColor else Color.White

                drawCircle(
                    color = dotColor.copy(alpha = dotAlpha.coerceIn(0.03f, 0.34f)),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(px, py)
                )
            }

            // 5. Subtle vignette scrim to guarantee crisp foreground legibility
            if (isDark) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x3807080D),
                            0.45f to Color.Transparent,
                            1.0f to Color(0x6607080D)
                        )
                    ),
                    size = size
                )
            }
        }
    }
}

private fun DrawScope.drawPerspectiveFloorGrid(
    w: Float,
    h: Float,
    tx: Float,
    ty: Float,
    accentColor: Color,
    isDark: Boolean
) {
    val horizonY = (h * 0.58f + ty * 18.dp.toPx()).coerceIn(h * 0.50f, h * 0.66f)
    val vpX = w * 0.5f + tx * w * 0.16f
    val floorHeight = (h - horizonY).coerceAtLeast(1f)

    // Subtle horizon glow line
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                accentColor.copy(alpha = if (isDark) 0.08f else 0.05f),
                Color.Transparent
            ),
            startY = horizonY - 24.dp.toPx(),
            endY = horizonY + 34.dp.toPx()
        ),
        topLeft = Offset(0f, horizonY - 24.dp.toPx()),
        size = Size(w, 58.dp.toPx())
    )

    val gridStroke = 0.85.dp.toPx()
    val radialCount = 12
    for (i in -radialCount / 2..radialCount / 2) {
        val norm = i.toFloat() / (radialCount / 2f)
        val bottomX = vpX + norm * w * 1.45f
        val lineAlpha = (1f - kotlin.math.abs(norm) * 0.55f) * (if (isDark) 0.14f else 0.10f)
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accentColor.copy(alpha = lineAlpha * 0.7f),
                    Color.White.copy(alpha = lineAlpha)
                ),
                start = Offset(vpX, horizonY),
                end = Offset(bottomX, h)
            ),
            start = Offset(vpX, horizonY),
            end = Offset(bottomX, h),
            strokeWidth = gridStroke
        )
    }

    // Quadratically-spaced horizontal depth lines (perspective foreshortening)
    val horizontalLines = 8
    for (step in 1..horizontalLines) {
        val t = step.toFloat() / horizontalLines.toFloat()
        val y = horizonY + floorHeight * (t * t)
        val alpha = (0.04f + 0.14f * t) * (if (isDark) 1f else 0.65f)
        drawLine(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.22f to Color.White.copy(alpha = alpha * 0.65f),
                    0.50f to accentColor.copy(alpha = alpha),
                    0.78f to Color.White.copy(alpha = alpha * 0.65f),
                    1.0f to Color.Transparent
                )
            ),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = gridStroke
        )
    }
}

private fun DrawScope.drawVolumetricGlassSphere(
    center: Offset,
    radius: Float,
    tint: Color,
    depthAlpha: Float,
    tiltX: Float,
    tiltY: Float,
    isDark: Boolean
) {
    // Soft ambient halo behind sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                tint.copy(alpha = depthAlpha * 0.24f),
                tint.copy(alpha = depthAlpha * 0.06f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.65f
        ),
        radius = radius * 1.65f,
        center = center
    )

    // Off-center specular radial body gradient for 3D spherical volume
    val specCenter = Offset(
        x = center.x - radius * (0.30f - tiltX * 0.12f),
        y = center.y - radius * (0.32f - tiltY * 0.12f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = depthAlpha * (if (isDark) 0.24f else 0.36f)),
                0.28f to tint.copy(alpha = depthAlpha * 0.22f),
                0.68f to (if (isDark) Color(0xFF141824) else Color(0xFFDDE3EE)).copy(alpha = depthAlpha * 0.34f),
                1.0f to Color.Transparent
            ),
            center = specCenter,
            radius = radius * 1.15f
        ),
        radius = radius,
        center = center
    )

    // Crisp top-left crescent specular rim highlight
    val arcInset = radius * 0.03f
    val arcSize = Size((radius - arcInset) * 2f, (radius - arcInset) * 2f)
    val arcTopLeft = Offset(center.x - radius + arcInset, center.y - radius + arcInset)
    drawArc(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = depthAlpha * 0.55f),
                tint.copy(alpha = depthAlpha * 0.28f),
                Color.Transparent
            ),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius * 0.4f, center.y + radius * 0.4f)
        ),
        startAngle = 195f + tiltX * 14f,
        sweepAngle = 105f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    )
}
