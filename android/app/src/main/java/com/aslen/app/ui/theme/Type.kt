package com.aslen.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aslen.app.R

/**
 * Tall condensed display typeface (Barlow Condensed) matching the approved
 * Tubik editorial mockups for uppercase headings.
 */
val TubikDisplayFont = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold)
)

/**
 * Base tabular-numerals style for metrics, confidence scores, percentages,
 * timestamps, and Kaggle data readouts.
 */
val TabularNumStyle: TextStyle = TextStyle(fontFeatureSettings = "tnum")

/**
 * Applies tabular lining figures (`tnum`) to any [TextStyle] so aligned numbers
 * never jitter horizontally during animation or updates.
 */
fun TextStyle.tabular(): TextStyle = this.copy(fontFeatureSettings = "tnum")

/**
 * High-contrast editorial typography scale with tall condensed display headings,
 * readable sans-serif body line heights, and crisp uppercase-ready micro labels.
 */
fun aslenTypography(scale: Float = 1f): Typography {
    val s = scale.coerceIn(0.85f, 1.45f)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = TubikDisplayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (46f * s).sp,
            lineHeight = (46f * s).sp,
            letterSpacing = (-0.5f * s).sp
        ),
        displayMedium = TextStyle(
            fontFamily = TubikDisplayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (38f * s).sp,
            lineHeight = (40f * s).sp,
            letterSpacing = (-0.4f * s).sp
        ),
        displaySmall = TextStyle(
            fontFamily = TubikDisplayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (32f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = (-0.3f * s).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = TubikDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * s).sp,
            lineHeight = (31f * s).sp,
            letterSpacing = (-0.2f * s).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = TubikDisplayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (26f * s).sp,
            lineHeight = (28f * s).sp,
            letterSpacing = (-0.2f * s).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = TubikDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (22f * s).sp,
            lineHeight = (25f * s).sp,
            letterSpacing = (-0.1f * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = TubikDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15.5f * s).sp,
            lineHeight = (21f * s).sp,
            letterSpacing = (-0.15f * s).sp
        ),
        titleSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * s).sp,
            lineHeight = (19f * s).sp,
            letterSpacing = (-0.05f * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = (15.5f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * s).sp,
            lineHeight = (21f * s).sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = (12.5f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = 0.05.sp
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13.5f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = 0.25.sp
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (10.5f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = 0.85.sp // crisp uppercase tracking
        )
    )
}
