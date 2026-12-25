package com.aslen.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aslen.app.ui.theme.AslenColors

/**
 * Aslen'in görsel dili: kanıt dosyası, Three.js sahnesinin üzerinde.
 * Kartlar yarı saydam kâğıt yüzeylerdir; arkadaki 3D masa (kağıt,
 * polaroid, büyüteç, damga) kartların arasından görünür. Köşe en
 * fazla 10dp: dosya/defter hissi, hap şablonu hissi vermez.
 */
@Composable
fun GlassAmbientBackdrop(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = if (isDark) AslenColors.DarkBg else AslenColors.PaperBg
    Box(modifier = modifier.fillMaxSize().background(bg)) {
        content()
    }
}

/**
 * Eski adını korur (çağıran ekranlar değişmesin) ama artık cam panel değildir:
 * mat kâğıt yüzey, sabit 1dp mürekkep kenarlık, en fazla 8dp köşe.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    cornerRadius: Dp = 10.dp,
    shape: Shape = RoundedCornerShape(cornerRadius.coerceAtMost(10.dp)),
    content: @Composable BoxScope.() -> Unit
) {
    // Yarı saydam: arkadaki Three.js kanıt masası kartların arasından okunur.
    val fill = if (isDark) AslenColors.DarkSurface.copy(alpha = 0.82f)
    else AslenColors.PaperSurface.copy(alpha = 0.88f)
    val line = if (isDark) AslenColors.DarkLine.copy(alpha = 0.85f)
    else AslenColors.PaperLine.copy(alpha = 0.9f)
    // Çağıran 20-24dp istese bile dosya dili 10dp'yi geçmez.
    val safeShape = RoundedCornerShape(cornerRadius.coerceAtMost(10.dp))

    Box(
        modifier = modifier
            .clip(safeShape)
            .background(fill)
            .border(BorderStroke(1.dp, line), safeShape),
        content = content
    )
}
