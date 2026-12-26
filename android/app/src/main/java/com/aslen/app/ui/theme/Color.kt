package com.aslen.app.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// tubik #26787072 Dark Color-Blocked Editorial Palette
// ---------------------------------------------------------------------------
val ObsidianBg = Color(0xFF141414)
val SurfaceCard = Color(0xFF222224)
val SurfaceElevated = Color(0xFF2B2B2E)
val SurfaceGlass = Color(0xEE1C1C1E)

val HairlineBorder = Color.White.copy(alpha = 0.08f)
val HairlineBorderStrong = Color.White.copy(alpha = 0.16f)

val TextPrimary = Color(0xFFFAFAFA)
val TextSecondary = Color(0xFFA1A1AA)
val TextTertiary = Color(0xFF71717A)

// tubik #26787072 Signature Color-Blocked Editorial Tokens
val TubikSage = Color(0xFFCBD5CD)
val TubikCoral = Color(0xFFF66353)
val TubikPeriwinkle = Color(0xFF6A70FA)
val TubikYellow = Color(0xFFF8CE65)
val TubikIceBlue = Color(0xFFC5E5EE)
val TubikInk = Color(0xFF141414)

// VibeMove Signature Editorial Colors (preserved for backward compatibility)
val VibeSage = Color(0xFF3D5A49)
val VibeSageDark = Color(0xFF2D4437)
val VibeCobalt = Color(0xFF23467A)
val VibeCoral = Color(0xFFF06449)
val VibeSunYellow = Color(0xFFEBB938)

// Semantic Editorial Accents (Zero M3 default purple)
val ScienceEmerald = Color(0xFF10B981)
val MythCoral = Color(0xFFF06449)
val WarningAmber = Color(0xFFF59E0B)
val KaggleIceBlue = Color(0xFF38BDF8)
val AccentEditorial = Color(0xFFFFFFFF)

// Soft tinted containers on charcoal surfaces
val EmeraldContainerDark = Color(0xFF1A2E25)
val EmeraldOnContainerDark = Color(0xFFA7F3D0)
val AmberContainerDark = Color(0xFF2E2314)
val AmberOnContainerDark = Color(0xFFFDE68A)
val CoralContainerDark = Color(0xFF331B17)
val CoralOnContainerDark = Color(0xFFFECACA)
val IceBlueContainerDark = Color(0xFF16273D)
val IceBlueOnContainerDark = Color(0xFFBAE6FD)

// ---------------------------------------------------------------------------
// Crisp Light-Mode Fallback Palette
// ---------------------------------------------------------------------------
val LightBg = Color(0xFFFAFAFA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFF4F4F5)
val LightSurfaceGlass = Color(0xD9FFFFFF)
val LightBorder = Color(0x1409090B)
val LightBorderStrong = Color(0x2809090B)
val LightTextPrimary = Color(0xFF141414)
val LightTextSecondary = Color(0xFF52525B)
val LightTextTertiary = Color(0xFF71717A)

// High-contrast semantic ink/containers for light fallback
val EmeraldInkLight = Color(0xFF047857)
val EmeraldContainerLight = Color(0xFFD1FAE5)
val EmeraldOnContainerLight = Color(0xFF064E3B)
val AmberInkLight = Color(0xFFB45309)
val AmberContainerLight = Color(0xFFFEF3C7)
val AmberOnContainerLight = Color(0xFF78350F)
val CoralInkLight = Color(0xFFB91C1C)
val CoralContainerLight = Color(0xFFFEE2E2)
val CoralOnContainerLight = Color(0xFF7F1D1D)
val IceBlueInkLight = Color(0xFF0369A1)
val IceBlueContainerLight = Color(0xFFE0F2FE)
val IceBlueOnContainerLight = Color(0xFF0C4A6E)

/**
 * Convenience namespace grouping all Aslen design system color tokens.
 */
object AslenPalette {
    val obsidianBg = ObsidianBg
    val surfaceCard = SurfaceCard
    val surfaceElevated = SurfaceElevated
    val surfaceGlass = SurfaceGlass
    val hairlineBorder = HairlineBorder
    val hairlineBorderStrong = HairlineBorderStrong
    val textPrimary = TextPrimary
    val textSecondary = TextSecondary
    val textTertiary = TextTertiary

    val tubikSage = TubikSage
    val tubikCoral = TubikCoral
    val tubikPeriwinkle = TubikPeriwinkle
    val tubikYellow = TubikYellow
    val tubikIceBlue = TubikIceBlue
    val tubikInk = TubikInk

    val vibeSage = VibeSage
    val vibeSageDark = VibeSageDark
    val vibeCobalt = VibeCobalt
    val vibeCoral = VibeCoral
    val vibeSunYellow = VibeSunYellow

    val scienceEmerald = ScienceEmerald
    val mythCoral = MythCoral
    val warningAmber = WarningAmber
    val kaggleIceBlue = KaggleIceBlue
    val accentEditorial = AccentEditorial

    val lightBg = LightBg
    val lightSurface = LightSurface
    val lightSurfaceElevated = LightSurfaceElevated
    val lightSurfaceGlass = LightSurfaceGlass
    val lightBorder = LightBorder
    val lightBorderStrong = LightBorderStrong
    val lightTextPrimary = LightTextPrimary
    val lightTextSecondary = LightTextSecondary
    val lightTextTertiary = LightTextTertiary
}

/**
 * Safely parses a hex color string (e.g. "#10B981" or "10B981") into a Compose [Color].
 * Falls back to [fallback] on blank or malformed inputs.
 */
fun parseHexColorSafe(
    hex: String,
    fallback: Color = ScienceEmerald
): Color {
    val trimmed = hex.trim()
    if (trimmed.isEmpty()) return fallback
    val normalized = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
    return try {
        Color(AndroidColor.parseColor(normalized))
    } catch (_: IllegalArgumentException) {
        fallback
    }
}
