package com.aslen.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.aslen.app.R
import com.aslen.app.model.CompareCriterion
import com.aslen.app.model.CompareResult
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenShimmerBlock
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.VibeCoral
import com.aslen.app.ui.theme.VibeSage
import com.aslen.app.ui.theme.tabular

private enum class CompareViewState { IDLE, LOADING, RESULT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    state: AslenUiState,
    onPickImage: (Boolean, Uri) -> Unit,
    onRunCompare: (String) -> Unit
) {
    var goal by remember { mutableStateOf("") }

    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(true, uri)
    }
    val pickB = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(false, uri)
    }

    val viewState = when {
        state.isComparing -> CompareViewState.LOADING
        state.compareResult != null -> CompareViewState.RESULT
        else -> CompareViewState.IDLE
    }

    val subtitle = when (state.activeProfile) {
        UserProfile.CHILD -> "İki resmi yan yana koy, hangisi daha iyi bakalım."
        UserProfile.ELDER_60 -> "İki fotoğraf seçin; farklarını sade şekilde gösterelim."
        UserProfile.DEEP_SCIENCE -> "İki örneği yan yana ölç, nesnel karar matrisi çıkar."
        UserProfile.QUICK_20S -> "İki görseli yan yana koy, net farkları saniyeler içinde gör."
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = AslenSpacing.screenHorizontal,
            end = AslenSpacing.screenHorizontal,
            top = AslenSpacing.lg,
            bottom = 124.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.lg)
    ) {
        item(key = "compare_header") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.vibe_compare_stage_3d),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to ObsidianBg.copy(alpha = 0.25f),
                                    0.55f to ObsidianBg.copy(alpha = 0.68f),
                                    1f to ObsidianBg.copy(alpha = 0.94f)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "KARŞILAŞTIRMA",
                            style = MaterialTheme.typography.labelSmall,
                            color = VibeCoral
                        )
                        Text(
                            text = "A vs. B Kıyasla",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFFFAFAFA)
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Clean side-by-side 4:5 photo cards with crisp VibeCoral center VS pill badge
        item(key = "compare_slots") {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ComparePhotoSlot(
                        badge = "A",
                        label = "Fotoğraf A",
                        bitmap = state.compareBitmapA,
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(1f),
                        onClick = {
                            pickA.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    ComparePhotoSlot(
                        badge = "B",
                        label = "Fotoğraf B",
                        bitmap = state.compareBitmapB,
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(1f),
                        onClick = {
                            pickB.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }

                // Crisp VibeCoral center VS pill badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .zIndex(2f),
                    shape = CircleShape,
                    color = VibeCoral,
                    border = BorderStroke(3.dp, ObsidianBg)
                ) {
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFAFAFA),
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // VibeMove search/goal input bar + crisp white pill primary CTA
        item(key = "compare_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(AslenSpacing.md)) {
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Kıyaslama odağı (ör. hangisi daha sağlıklı?)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (goal.isNotEmpty()) {
                            IconButton(onClick = { goal = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Temizle",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceCard,
                        unfocusedContainerColor = SurfaceCard,
                        focusedBorderColor = VibeCoral.copy(alpha = 0.75f),
                        unfocusedBorderColor = AslenThemeTokens.semantic.hairlineBorder,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = VibeCoral
                    )
                )

                AslenPrimaryButton(
                    text = if (state.isComparing) "Kıyaslanıyor…" else "Kıyasla",
                    icon = Icons.Rounded.CompareArrows,
                    enabled = !state.isComparing &&
                        state.compareBitmapA != null &&
                        state.compareBitmapB != null,
                    fullWidth = true,
                    onClick = { onRunCompare(goal.trim()) }
                )
            }
        }

        // Animated loading skeleton / editorial result panel
        item(key = "compare_content") {
            AnimatedContent(
                targetState = viewState,
                transitionSpec = {
                    (fadeIn(
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy)
                    ) + scaleIn(
                        initialScale = 0.98f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy)
                    )) togetherWith fadeOut(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) using SizeTransform(clip = false) { _, _ ->
                        spring(dampingRatio = Spring.DampingRatioNoBouncy)
                    }
                },
                label = "compare_view_state"
            ) { target ->
                when (target) {
                    CompareViewState.LOADING -> CompareLoadingSkeleton()
                    CompareViewState.RESULT -> {
                        val res = state.compareResult
                        if (res != null) {
                            CompareResultContent(result = res)
                        }
                    }
                    CompareViewState.IDLE -> CompareHintStrip(
                        hasA = state.compareBitmapA != null,
                        hasB = state.compareBitmapB != null
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareSurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = SurfaceCard,
    borderColor: Color = AslenThemeTokens.semantic.hairlineBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
private fun ComparePhotoSlot(
    badge: String,
    label: String,
    bitmap: Bitmap?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cardShape = remember { RoundedCornerShape(20.dp) }

    Box(
        modifier = modifier
            .aspectRatio(4f / 5f)
            .clip(cardShape)
            .background(SurfaceCard)
            .border(
                width = 1.dp,
                color = if (bitmap != null) Color.White.copy(alpha = 0.14f)
                else AslenThemeTokens.semantic.hairlineBorder,
                shape = cardShape
            )
            .pressScaleHaptic(onClick = onClick)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                        )
                    )
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                shape = CircleShape,
                color = ObsidianBg.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Text(
                    text = "Değiştir",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFAFAFA),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.dp, AslenThemeTokens.semantic.hairlineBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Seçmek için dokun",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        // Corner A / B badge pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = CircleShape,
            color = if (bitmap != null) ObsidianBg.copy(alpha = 0.86f) else SurfaceElevated,
            border = BorderStroke(
                1.dp,
                if (bitmap != null) Color.White.copy(alpha = 0.20f)
                else AslenThemeTokens.semantic.hairlineBorder
            )
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFAFAFA),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun CompareHintStrip(
    hasA: Boolean,
    hasB: Boolean
) {
    val message = when {
        !hasA && !hasB -> "Başlamak için A ve B kutularına iki fotoğraf ekle."
        !hasB -> "Fotoğraf A hazır — şimdi B için bir görsel seç."
        !hasA -> "Fotoğraf B hazır — şimdi A için bir görsel seç."
        else -> "İki görsel de hazır. Kıyasla düğmesine dokun."
    }
    val ready = hasA && hasB

    CompareSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        borderColor = if (ready) VibeSage.copy(alpha = 0.7f) else AslenThemeTokens.semantic.hairlineBorder,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (ready) VibeSage else VibeCoral)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (ready) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun CompareLoadingSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CompareSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(12.dp),
                cornerRadius = 8.dp
            )
            Spacer(Modifier.height(12.dp))
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(22.dp),
                cornerRadius = 10.dp
            )
            Spacer(Modifier.height(10.dp))
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
                cornerRadius = 8.dp
            )
            Spacer(Modifier.height(6.dp))
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.64f)
                    .height(14.dp),
                cornerRadius = 8.dp
            )
        }

        repeat(3) {
            CompareSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AslenShimmerBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp),
                        cornerRadius = 8.dp
                    )
                    AslenShimmerBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.28f)
                            .height(20.dp),
                        cornerRadius = 10.dp
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AslenShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        cornerRadius = 14.dp
                    )
                    AslenShimmerBlock(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        cornerRadius = 14.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareResultContent(result: CompareResult) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.md)
    ) {
        // Sage Green (VibeSage) winner banner
        CompareSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            containerColor = VibeSage,
            borderColor = Color.White.copy(alpha = 0.14f),
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFFAFAFA),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "KAZANAN ÖZETİ",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "${result.labelA} vs. ${result.labelB}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFFFAFAFA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (result.aiEngineLabel.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = result.aiEngineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFAFAFA),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = result.winnerSummary,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFFAFAFA)
            )

            if (result.recommendation.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFFFAFAFA),
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = result.recommendation,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }

        if (result.criteria.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "KRİTER KARŞILAŞTIRMASI",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${result.criteria.size} ölçüt",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            result.criteria.forEach { criterion ->
                CompareCriterionSplitRow(criterion = criterion)
            }
        }
    }
}

@Composable
private fun CompareCriterionSplitRow(criterion: CompareCriterion) {
    val winnerNorm = criterion.winner.trim()
    val aWins = winnerNorm.equals("A", ignoreCase = true)
    val bWins = winnerNorm.equals("B", ignoreCase = true)
    val isTie = !aWins && !bWins

    val winnerChipText = when {
        aWins -> "A Önde"
        bWins -> "B Önde"
        winnerNorm.equals("Eşit", ignoreCase = true) || winnerNorm.isBlank() -> "Eşit"
        else -> winnerNorm
    }

    CompareSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = criterion.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = CircleShape,
                color = if (!isTie) VibeSage else SurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (!isTie) Color.White.copy(alpha = 0.14f)
                    else AslenThemeTokens.semantic.hairlineBorder
                )
            ) {
                Text(
                    text = winnerChipText,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = if (!isTie) Color(0xFFFAFAFA) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompareSideCell(
                side = "A",
                value = criterion.valueA,
                isWinner = aWins,
                modifier = Modifier.weight(1f)
            )
            CompareSideCell(
                side = "B",
                value = criterion.valueB,
                isWinner = bWins,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CompareSideCell(
    side: String,
    value: String,
    isWinner: Boolean,
    modifier: Modifier = Modifier
) {
    val container = if (isWinner) VibeSage.copy(alpha = 0.30f) else SurfaceElevated
    val borderColor = if (isWinner) VibeSage else AslenThemeTokens.semantic.hairlineBorder
    val badgeColor = if (isWinner) Color(0xFFD6F0DF) else MaterialTheme.colorScheme.onSurfaceVariant
    val valueColor = if (isWinner) Color(0xFFFAFAFA) else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = side,
                style = MaterialTheme.typography.labelSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
            if (isWinner) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(VibeCoral)
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.tabular(),
            fontWeight = if (isWinner) FontWeight.SemiBold else FontWeight.Normal,
            color = valueColor
        )
    }
}
