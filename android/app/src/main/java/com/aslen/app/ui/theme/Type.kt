package com.aslen.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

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
 * High-contrast editorial typography scale with tight display tracking,
 * readable body line heights, and crisp uppercase-ready micro labels.
 */
fun aslenTypography(scale: Float = 1f): Typography {
    val s = scale.coerceIn(0.85f, 1.45f)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = (42f * s).sp,
            lineHeight = (46f * s).sp,
            letterSpacing = (-1.26f * s).sp
        ),
        displayMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = (36f * s).sp,
            lineHeight = (40f * s).sp,
            letterSpacing = (-1.08f * s).sp
        ),
        displaySmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (30f * s).sp,
            lineHeight = (35f * s).sp,
            letterSpacing = (-0.9f * s).sp // -0.03em editorial tightness
        ),
        headlineLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (26f * s).sp,
            lineHeight = (31f * s).sp,
            letterSpacing = (-0.65f * s).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (22f * s).sp,
            lineHeight = (27f * s).sp,
            letterSpacing = (-0.5f * s).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (19f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = (-0.3f * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = (-0.25f * s).sp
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
