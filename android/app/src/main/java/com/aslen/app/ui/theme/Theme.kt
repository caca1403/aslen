package com.aslen.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.UserProfile

/**
 * Cohesive Dark Studio Editorial semantic color tokens paired for WCAG AA+ contrast.
 * Zero default Material 3 purple anywhere in this theme.
 */
@Immutable
data class AslenSemanticColors(
    val verifyTrue: Color,
    val onVerifyTrue: Color,
    val verifyTrueContainer: Color,
    val onVerifyTrueContainer: Color,
    val verifyPartial: Color,
    val onVerifyPartial: Color,
    val verifyPartialContainer: Color,
    val onVerifyPartialContainer: Color,
    val verifyMyth: Color,
    val onVerifyMyth: Color,
    val verifyMythContainer: Color,
    val onVerifyMythContainer: Color,
    val kaggle: Color,
    val onKaggle: Color,
    val kaggleContainer: Color,
    val onKaggleContainer: Color,
    val codeSurface: Color,
    val onCodeSurface: Color,
    val hairlineBorder: Color,
    val hairlineBorderStrong: Color,
    val glassSurface: Color,
    val scrim: Color
)

private val DarkSemanticColors = AslenSemanticColors(
    verifyTrue = ScienceEmerald,
    onVerifyTrue = Color(0xFF042419),
    verifyTrueContainer = EmeraldContainerDark,
    onVerifyTrueContainer = EmeraldOnContainerDark,
    verifyPartial = WarningAmber,
    onVerifyPartial = Color(0xFF2B1900),
    verifyPartialContainer = AmberContainerDark,
    onVerifyPartialContainer = AmberOnContainerDark,
    verifyMyth = MythCoral,
    onVerifyMyth = Color(0xFF260906),
    verifyMythContainer = CoralContainerDark,
    onVerifyMythContainer = CoralOnContainerDark,
    kaggle = KaggleIceBlue,
    onKaggle = Color(0xFF041F30),
    kaggleContainer = IceBlueContainerDark,
    onKaggleContainer = IceBlueOnContainerDark,
    codeSurface = Color(0xFF121318),
    onCodeSurface = Color(0xFFE4E4E7),
    hairlineBorder = HairlineBorder,
    hairlineBorderStrong = HairlineBorderStrong,
    glassSurface = SurfaceGlass,
    scrim = Color(0xCC101012)
)

val LocalAslenSemanticColors = staticCompositionLocalOf { DarkSemanticColors }

object AslenThemeTokens {
    val semantic: AslenSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAslenSemanticColors.current
}

/** Convenience container + ink pair for any [MythVerdict]. */
@Composable
fun MythVerdict.colors(): Pair<Color, Color> {
    val s = AslenThemeTokens.semantic
    return when (this) {
        MythVerdict.TRUE -> s.verifyTrueContainer to s.onVerifyTrueContainer
        MythVerdict.PARTIAL -> s.verifyPartialContainer to s.onVerifyPartialContainer
        MythVerdict.MYTH -> s.verifyMythContainer to s.onVerifyMythContainer
        MythVerdict.INFO -> s.kaggleContainer to s.onKaggleContainer
    }
}

@Composable
fun MythVerdict.accentColor(): Color {
    val s = AslenThemeTokens.semantic
    return when (this) {
        MythVerdict.TRUE -> s.verifyTrue
        MythVerdict.PARTIAL -> s.verifyPartial
        MythVerdict.MYTH -> s.verifyMyth
        MythVerdict.INFO -> s.kaggle
    }
}

private val AslenDarkColorScheme = darkColorScheme(
    primary = AccentEditorial,
    onPrimary = ObsidianBg,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = ScienceEmerald,
    onSecondary = Color(0xFF042419),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldOnContainerDark,
    tertiary = KaggleIceBlue,
    onTertiary = Color(0xFF041F30),
    tertiaryContainer = IceBlueContainerDark,
    onTertiaryContainer = IceBlueOnContainerDark,
    error = MythCoral,
    onError = Color(0xFF260906),
    errorContainer = CoralContainerDark,
    onErrorContainer = CoralOnContainerDark,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianBg,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorderStrong,
    outlineVariant = HairlineBorder,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = Color(0xFF2E2E34)
)

/**
 * Concentric corner geometry: outer containers use 22..24.dp, nested controls 12..16.dp.
 */
val AslenShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object AslenSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
    val screenHorizontal = 20.dp
    val bottomClearance = 104.dp
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Locked Dark Studio Editorial Theme.
 * Keeps system chrome icons crisp light across all obsidian surfaces (individual
 * light-backed flows like Onboarding override status bar icon appearance safely).
 */
@Composable
fun AslenTheme(
    profile: UserProfile = UserProfile.QUICK_20S,
    content: @Composable () -> Unit
) {
    // Balance system fontScale with ELDER_60 profile boost to prevent double-scaling overflow.
    val systemFontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val effectiveScale = if (profile == UserProfile.ELDER_60 && systemFontScale > 1.05f) {
        (1.32f / systemFontScale).coerceIn(1.0f, profile.fontScale)
    } else {
        profile.fontScale
    }
    val typography = aslenTypography(effectiveScale)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    CompositionLocalProvider(
        LocalAslenSemanticColors provides DarkSemanticColors
    ) {
        MaterialTheme(
            colorScheme = AslenDarkColorScheme,
            typography = typography,
            shapes = AslenShapes,
            content = content
        )
    }
}
