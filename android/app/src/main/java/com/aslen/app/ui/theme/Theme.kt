package com.aslen.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.UserProfile

/**
 * Aslen Design System — Warm Editorial Material 3 (Tonal Surface Hierarchy).
 *
 * Principles (material-3 + compose-expert + android-design):
 * - Tonal surface steps (`surfaceContainerLowest..Highest`) replace heavy borders and shadows.
 * - Zero raw hex literals inside screen code; all UI reads semantic `X` / `onX` role pairs.
 * - Consistent 8dp spacing grid and disciplined M3 shape scale.
 * - Automatic high-contrast light mode + 1.22x font scale for `ELDER_60`.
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
    val scrim: Color
)

private val LightSemanticColors = AslenSemanticColors(
    verifyTrue = Color(0xFF166534),
    onVerifyTrue = Color(0xFFFFFFFF),
    verifyTrueContainer = Color(0xFFDDF3E5),
    onVerifyTrueContainer = Color(0xFF0A381B),
    verifyPartial = Color(0xFF9A5207),
    onVerifyPartial = Color(0xFFFFFFFF),
    verifyPartialContainer = Color(0xFFFCEDD2),
    onVerifyPartialContainer = Color(0xFF3E1F00),
    verifyMyth = Color(0xFFA92B20),
    onVerifyMyth = Color(0xFFFFFFFF),
    verifyMythContainer = Color(0xFFFCE4E1),
    onVerifyMythContainer = Color(0xFF470B06),
    kaggle = Color(0xFF1E4A7D),
    onKaggle = Color(0xFFFFFFFF),
    kaggleContainer = Color(0xFFE0ECFB),
    onKaggleContainer = Color(0xFF0D2746),
    codeSurface = Color(0xFF161A20),
    onCodeSurface = Color(0xFFD8F3E5),
    scrim = Color(0x99121417)
)

private val DarkSemanticColors = AslenSemanticColors(
    verifyTrue = Color(0xFF6DD49A),
    onVerifyTrue = Color(0xFF06391D),
    verifyTrueContainer = Color(0xFF144229),
    onVerifyTrueContainer = Color(0xFFC5F5DA),
    verifyPartial = Color(0xFFF2BE6B),
    onVerifyPartial = Color(0xFF412600),
    verifyPartialContainer = Color(0xFF4E3411),
    onVerifyPartialContainer = Color(0xFFFFE5BC),
    verifyMyth = Color(0xFFF5958A),
    onVerifyMyth = Color(0xFF56110B),
    verifyMythContainer = Color(0xFF5C1B14),
    onVerifyMythContainer = Color(0xFFFFDBD6),
    kaggle = Color(0xFF9CC5FA),
    onKaggle = Color(0xFF0A2E57),
    kaggleContainer = Color(0xFF1A3A61),
    onKaggleContainer = Color(0xFFD6E7FF),
    codeSurface = Color(0xFF0E1116),
    onCodeSurface = Color(0xFFD8F3E5),
    scrim = Color(0xB3080A0D)
)

val LocalAslenSemanticColors = staticCompositionLocalOf { LightSemanticColors }

object AslenThemeTokens {
    val semantic: AslenSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAslenSemanticColors.current
}

/** Convenience container + ink pair for any MythVerdict. */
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

private val AslenLightColorScheme = lightColorScheme(
    primary = Color(0xFF1B5E48),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4EDE2),
    onPrimaryContainer = Color(0xFF072F22),
    secondary = Color(0xFFA9551E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE6D2),
    onSecondaryContainer = Color(0xFF3A1A03),
    tertiary = Color(0xFF1E4A7D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0ECFB),
    onTertiaryContainer = Color(0xFF0D2746),
    error = Color(0xFFA92B20),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE4E1),
    onErrorContainer = Color(0xFF470B06),
    background = Color(0xFFF6F2EA),
    onBackground = Color(0xFF1A1814),
    surface = Color(0xFFF6F2EA),
    onSurface = Color(0xFF1A1814),
    surfaceVariant = Color(0xFFE7E0D3),
    onSurfaceVariant = Color(0xFF544E43),
    outline = Color(0xFF837B6D),
    outlineVariant = Color(0xFFD6CEC0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF8F2),
    surfaceContainer = Color(0xFFF1ECE2),
    surfaceContainerHigh = Color(0xFFEBE4D8),
    surfaceContainerHighest = Color(0xFFE3DBCC)
)

private val AslenDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7FD1AE),
    onPrimary = Color(0xFF043022),
    primaryContainer = Color(0xFF144736),
    onPrimaryContainer = Color(0xFFCFF6E5),
    secondary = Color(0xFFF0AE72),
    onSecondary = Color(0xFF432004),
    secondaryContainer = Color(0xFF542D0C),
    onSecondaryContainer = Color(0xFFFFE5CC),
    tertiary = Color(0xFF9CC5FA),
    onTertiary = Color(0xFF0A2E57),
    tertiaryContainer = Color(0xFF1A3A61),
    onTertiaryContainer = Color(0xFFD6E7FF),
    error = Color(0xFFF5958A),
    onError = Color(0xFF56110B),
    errorContainer = Color(0xFF5C1B14),
    onErrorContainer = Color(0xFFFFDBD6),
    background = Color(0xFF13110F),
    onBackground = Color(0xFFEDE7DC),
    surface = Color(0xFF13110F),
    onSurface = Color(0xFFEDE7DC),
    surfaceVariant = Color(0xFF2B2620),
    onSurfaceVariant = Color(0xFFC2B9AA),
    outline = Color(0xFF8B8274),
    outlineVariant = Color(0xFF3E382F),
    surfaceContainerLowest = Color(0xFF0E0C0A),
    surfaceContainerLow = Color(0xFF1A1714),
    surfaceContainer = Color(0xFF1F1C18),
    surfaceContainerHigh = Color(0xFF29251F),
    surfaceContainerHighest = Color(0xFF342F28)
)

val AslenShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val AslenTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

object AslenSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
    val screenHorizontal = 20.dp
    val bottomClearance = 24.dp
}

@Composable
fun AslenTheme(
    darkTheme: Boolean,
    profile: UserProfile,
    content: @Composable () -> Unit
) {
    // 60+ Büyük Yazı modu maksimum okunabilirlik için yüksek kontrastlı açık temayı korur.
    val useDark = if (profile == UserProfile.ELDER_60) false else darkTheme
    val colorScheme = if (useDark) AslenDarkColorScheme else AslenLightColorScheme
    val semantic = if (useDark) DarkSemanticColors else LightSemanticColors

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * profile.fontScale
    )

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalAslenSemanticColors provides semantic
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AslenTypography,
            shapes = AslenShapes,
            content = content
        )
    }
}
