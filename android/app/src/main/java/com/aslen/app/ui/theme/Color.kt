package com.aslen.app.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Dark-First Editorial Palette (Deep Obsidian Canvas — never pure #000000)
// ---------------------------------------------------------------------------
val ObsidianBg = Color(0xFF09090B)
val SurfaceCard = Color(0xFF121216)
val SurfaceElevated = Color(0xFF1A1A20)
val SurfaceGlass = Color(0xCC121216)

val HairlineBorder = Color.White.copy(alpha = 0.08f)
val HairlineBorderStrong = Color.White.copy(alpha = 0.16f)

val TextPrimary = Color(0xFFFAFAFA)
val TextSecondary = Color(0xFFA1A1AA)
val TextTertiary = Color(0xFF71717A)

// Semantic Editorial Accents (Zero M3 default purple)
val ScienceEmerald = Color(0xFF10B981)
val MythCoral = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)
val KaggleIceBlue = Color(0xFF38BDF8)
val AccentEditorial = Color(0xFFF4F4F5)

// Soft tinted containers on obsidian surfaces
val EmeraldContainerDark = Color(0xFF0B2920)
val EmeraldOnContainerDark = Color(0xFFA7F3D0)
val AmberContainerDark = Color(0xFF2B200B)
val AmberOnContainerDark = Color(0xFFFDE68A)
val CoralContainerDark = Color(0xFF2E1214)
val CoralOnContainerDark = Color(0xFFFECACA)
val IceBlueContainerDark = Color(0xFF0B2433)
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
val LightTextPrimary = Color(0xFF09090B)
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
