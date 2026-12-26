package com.aslen.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.UserProfile

/**
 * Dark-First Editorial semantic color tokens paired for contrast-safe rendering.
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
    onVerifyMyth = Color(0xFF2F080A),
    verifyMythContainer = CoralContainerDark,
    onVerifyMythContainer = CoralOnContainerDark,
    kaggle = KaggleIceBlue,
    onKaggle = Color(0xFF041F30),
    kaggleContainer = IceBlueContainerDark,
    onKaggleContainer = IceBlueOnContainerDark,
    codeSurface = Color(0xFF141414),
    onCodeSurface = Color(0xFFE4E4E7),
    hairlineBorder = HairlineBorder,
    hairlineBorderStrong = HairlineBorderStrong,
    glassSurface = SurfaceGlass,
    scrim = Color(0xB8141414)
)

private val LightSemanticColors = AslenSemanticColors(
    verifyTrue = EmeraldInkLight,
    onVerifyTrue = Color.White,
    verifyTrueContainer = EmeraldContainerLight,
    onVerifyTrueContainer = EmeraldOnContainerLight,
    verifyPartial = AmberInkLight,
    onVerifyPartial = Color.White,
    verifyPartialContainer = AmberContainerLight,
    onVerifyPartialContainer = AmberOnContainerLight,
    verifyMyth = CoralInkLight,
    onVerifyMyth = Color.White,
    verifyMythContainer = CoralContainerLight,
    onVerifyMythContainer = CoralOnContainerLight,
    kaggle = IceBlueInkLight,
    onKaggle = Color.White,
    kaggleContainer = IceBlueContainerLight,
    onKaggleContainer = IceBlueOnContainerLight,
    codeSurface = Color(0xFF141418),
    onCodeSurface = Color(0xFFE4E4E7),
    hairlineBorder = LightBorder,
    hairlineBorderStrong = LightBorderStrong,
    glassSurface = LightSurfaceGlass,
    scrim = Color(0x8009090B)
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
    onError = Color(0xFF2F080A),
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
    surfaceContainerHighest = Color(0xFF323237)
)

private val AslenLightColorScheme = lightColorScheme(
    primary = LightTextPrimary,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceElevated,
    onPrimaryContainer = LightTextPrimary,
    secondary = EmeraldInkLight,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = EmeraldOnContainerLight,
    tertiary = IceBlueInkLight,
    onTertiary = Color.White,
    tertiaryContainer = IceBlueContainerLight,
    onTertiaryContainer = IceBlueOnContainerLight,
    error = CoralInkLight,
    onError = Color.White,
    errorContainer = CoralContainerLight,
    onErrorContainer = CoralOnContainerLight,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightBg,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderStrong,
    outlineVariant = LightBorder,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = Color(0xFFEBEBEE),
    surfaceContainerHighest = Color(0xFFE4E4E7)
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
    val bottomClearance = 96.dp
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Signature Aslen Dark-First Editorial Theme.
 * Uses deep obsidian surfaces with crisp 1.dp hairline borders and zero M3 purple tokens.
 */
@Composable
fun AslenTheme(
    darkTheme: Boolean = true,
    profile: UserProfile = UserProfile.QUICK_20S,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AslenDarkColorScheme else AslenLightColorScheme
    val semantic = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val typography = aslenTypography(profile.fontScale)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalAslenSemanticColors provides semantic
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AslenShapes,
            content = content
        )
    }
}
