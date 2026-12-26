package com.aslen.app.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Aslen Dark Studio Editorial Palette (WCAG AA+ disciplined system)
// Three-tier obsidian surface ladder + surgical editorial accents.
// ---------------------------------------------------------------------------
val ObsidianBg = Color(0xFF101012)
val SurfaceCard = Color(0xFF1A1A1D)
val SurfaceElevated = Color(0xFF242428)
val SurfaceGlass = Color(0xF018181B)

val HairlineBorder = Color.White.copy(alpha = 0.08f)
val HairlineBorderStrong = Color.White.copy(alpha = 0.16f)

val TextPrimary = Color(0xFFF5F5F7)
val TextSecondary = Color(0xFFA6A6AF)
val TextTertiary = Color(0xFF8C8C96) // >= 4.6:1 on SurfaceCard, 5.3:1 on ObsidianBg

// Signature Editorial Accent Tokens (paired for >= 4.5:1 WCAG AA contrast)
val TubikSage = Color(0xFFCBD5CD)       // Pair with TubikInk (12.6:1)
val TubikCoral = Color(0xFFF26454)      // Pair with TubikInk (6.0:1)
val TubikPeriwinkle = Color(0xFF4349C6) // Darkened indigo — pair with Color.White (6.4:1 AAA-grade)
val TubikYellow = Color(0xFFF5CA61)     // Pair with TubikInk (12.4:1)
val TubikIceBlue = Color(0xFFC5E5EE)    // Pair with TubikInk (14.1:1)
val TubikInk = Color(0xFF101012)

// Semantic Editorial Accents (Zero M3 default purple)
val ScienceEmerald = Color(0xFF10B981)
val MythCoral = Color(0xFFF26454)
val WarningAmber = Color(0xFFF59E0B)
val KaggleIceBlue = Color(0xFF38BDF8)
val AccentEditorial = Color(0xFFFFFFFF)

// Soft tinted containers on charcoal surfaces
val EmeraldContainerDark = Color(0xFF172B23)
val EmeraldOnContainerDark = Color(0xFFA7F3D0)
val AmberContainerDark = Color(0xFF2C2214)
val AmberOnContainerDark = Color(0xFFFDE68A)
val CoralContainerDark = Color(0xFF311B18)
val CoralOnContainerDark = Color(0xFFFECACA)
val IceBlueContainerDark = Color(0xFF16263A)
val IceBlueOnContainerDark = Color(0xFFBAE6FD)

// High-contrast light surfaces used exclusively by light-backed Onboarding & Posters
val LightBg = Color(0xFFFAFAFA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFF4F4F5)
val LightSurfaceGlass = Color(0xE6FFFFFF)
val LightBorder = Color(0x1409090B)
val LightBorderStrong = Color(0x2809090B)
val LightTextPrimary = Color(0xFF101012)
val LightTextSecondary = Color(0xFF52525B)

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
