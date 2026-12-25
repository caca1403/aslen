package com.aslen.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.aslen.app.model.UserProfile

/**
 * Renk kimliği: basılı kanıt dosyası.
 * Kâğıt + mürekkep + tek bir yeşil damga rengi + tuğla vurgu.
 * Neon "glow" tonları bilinçli olarak kaldırıldı; koyu tema da
 * mavi-siyah cam değil, sıcak mürekkep kahvesidir.
 */
object AslenColors {
    val PaperBg = Color(0xFFF5F0E6)
    val PaperSurface = Color(0xFFFFFCF4)
    val PaperSurfaceVariant = Color(0xFFE9E2D0)
    val PaperLine = Color(0xFFD8CFBB)
    val Ink = Color(0xFF1C1811)
    val InkMuted = Color(0xFF6B6353)

    val Emerald = Color(0xFF215C46)
    val EmeraldGlow = Color(0xFF7FB69E)
    val EmeraldContainer = Color(0xFFDFEBE2)
    val Amber = Color(0xFFB05A26)
    val AmberGlow = Color(0xFFD99A5B)
    val AmberContainer = Color(0xFFF3E3CF)

    val DarkBg = Color(0xFF171411)
    val DarkSurface = Color(0xFF211C16)
    val DarkSurfaceVariant = Color(0xFF2C261D)
    val DarkLine = Color(0xFF453B2C)
    val DarkText = Color(0xFFF1EAD9)
    val DarkMuted = Color(0xFFB4A88F)

    val VerifyTrue = Color(0xFF2E7D52)
    val VerifyPartial = Color(0xFFB7791F)
    val VerifyMyth = Color(0xFFB3402E)
    val KaggleBlue = Color(0xFF4A6FA5)
    val KaggleBlueDark = Color(0xFF27436B)
    val KaggleBlueBg = Color(0xFFE3EAF3)
}

private val LightScheme = lightColorScheme(
    primary = AslenColors.Emerald,
    onPrimary = Color.White,
    primaryContainer = AslenColors.EmeraldContainer,
    onPrimaryContainer = AslenColors.Emerald,
    secondary = AslenColors.Amber,
    onSecondary = Color.White,
    secondaryContainer = AslenColors.AmberContainer,
    onSecondaryContainer = AslenColors.Amber,
    background = AslenColors.PaperBg,
    onBackground = AslenColors.Ink,
    surface = AslenColors.PaperSurface,
    onSurface = AslenColors.Ink,
    surfaceVariant = AslenColors.PaperSurfaceVariant,
    onSurfaceVariant = AslenColors.InkMuted
)

private val DarkScheme = darkColorScheme(
    primary = AslenColors.EmeraldGlow,
    onPrimary = Color(0xFF052018),
    primaryContainer = Color(0xFF13362C),
    onPrimaryContainer = Color(0xFFD8F7EE),
    secondary = AslenColors.AmberGlow,
    onSecondary = Color(0xFF241202),
    secondaryContainer = Color(0xFF3A230D),
    onSecondaryContainer = Color(0xFFFFE6CC),
    background = AslenColors.DarkBg,
    onBackground = AslenColors.DarkText,
    surface = AslenColors.DarkSurface,
    onSurface = AslenColors.DarkText,
    surfaceVariant = AslenColors.DarkSurfaceVariant,
    onSurfaceVariant = AslenColors.DarkMuted
)

private val EditorialTypography = Typography(
    // Başlıklar gazete/kitap serif'i: "AI startup" değil "dosya raporu" hissi.
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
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
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun AslenTheme(
    darkTheme: Boolean,
    profile: UserProfile,
    content: @Composable () -> Unit
) {
    val useDark = if (profile == UserProfile.ELDER_60) false else darkTheme
    val scheme = if (useDark) DarkScheme else LightScheme
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * profile.fontScale
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = scheme,
            typography = EditorialTypography
        ) {
            // KRİTİK: Koyu cam zeminlerde tüm Text bileşenleri otomatik yüksek kontrastlı onBackground alır
            CompositionLocalProvider(
                LocalContentColor provides scheme.onBackground,
                content = content
            )
        }
    }
}
