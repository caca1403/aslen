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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.aslen.app.model.CompareCriterion
import com.aslen.app.model.CompareResult
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AslenShimmerBlock
import com.aslen.app.ui.components.TubikCircleIconButton
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.components.tubikScrollReveal
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikPeriwinkle
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.tabular
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val HexagonShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = size.width / 2f
    val ry = size.height / 2f
    for (i in 0 until 6) {
        val angle = (60.0 * i - 30.0) * PI / 180.0
        val x = cx + rx * cos(angle).toFloat()
        val y = cy + ry * sin(angle).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    state: AslenUiState,
    onPickImage: (Boolean, Uri) -> Unit,
    onRunCompare: (String) -> Unit,
    onSwapImages: () -> Unit = {},
    onClearCompare: () -> Unit = {}
) {
    var goal by remember { mutableStateOf("") }

    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(true, uri)
    }
    val pickB = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(false, uri)
    }

    val hasA = state.compareBitmapA != null
    val hasB = state.compareBitmapB != null
    val canCompare = !state.isComparing && hasA && hasB

    val heroCaption = when {
        state.isComparing -> "A ve B görselleri kriter bazında puanlanıyor…"
        !hasA && !hasB -> "İki fotoğraf seç, hedefini yaz; objektif A/B karar kartın saniyeler içinde hazır olsun."
        !hasB -> "Seçenek A yüklendi. Şimdi B yuvasına ikinci fotoğrafı ekle."
        !hasA -> "Seçenek B yüklendi. Şimdi A yuvasına ilk fotoğrafı ekle."
        else -> "İki görsel de hazır. Aşağıdan kıyaslamayı başlatabilirsin."
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = AslenSpacing.screenHorizontal,
            end = AslenSpacing.screenHorizontal,
            top = AslenSpacing.md,
            bottom = 124.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top row: bold uppercase "KARŞILAŞTIR" + circular refresh/clear button
        item(key = "compare_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "KARŞILAŞTIR",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "A vs B görsel karar kartı",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                TubikCircleIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Kıyaslamayı ve odağı sıfırla",
                    onClick = {
                        goal = ""
                        onClearCompare()
                    }
                )
            }
        }

        // Signature TubikSage (#CBD5CD, 26.dp) Hero Comparison Card
        item(key = "compare_sage_hero") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(1),
                shape = RoundedCornerShape(26.dp),
                color = TubikSage,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GÖRSEL KIYAS STÜDYOSU",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp,
                            color = TubikInk.copy(alpha = 0.68f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = TubikInk.copy(alpha = 0.10f)
                        ) {
                            Text(
                                text = when {
                                    hasA && hasB -> "2/2 HAZIR"
                                    hasA || hasB -> "1/2 SEÇİLDİ"
                                    else -> "0/2 FOTOĞRAF"
                                },
                                style = MaterialTheme.typography.labelSmall.tabular().copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = TubikInk,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Side-by-side 4:5 photo slots (#141414 inner frames) + centered Yellow Hexagonal VS badge
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompareFolderPhotoCard(
                                tabLabel = "A · SEÇENEK",
                                tabColor = TubikCoral,
                                tabTextColor = TubikInk,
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
                            CompareFolderPhotoCard(
                                tabLabel = "B · SEÇENEK",
                                tabColor = TubikPeriwinkle,
                                tabTextColor = Color.White,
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

                        // Centered TubikYellow (#F8CE65) hexagonal VS badge ringed in TubikSage (tap to swap A <-> B)
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .zIndex(3f)
                                .size(54.dp)
                                .clip(HexagonShape)
                                .background(TubikSage)
                                .pressScaleHaptic(enabled = hasA || hasB) {
                                    onSwapImages()
                                }
                                .semantics {
                                    contentDescription = "A ve B görsellerini yer değiştir"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(HexagonShape)
                                    .background(TubikYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "VS",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp,
                                    color = TubikInk
                                )
                            }
                        }
                    }

                    // Compact dark-ink caption
                    Text(
                        text = heroCaption,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = TubikInk.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Full-width Jet Black #141414 "Kıyasla" pill CTA right inside the Sage card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .pressScaleHaptic(enabled = canCompare) {
                                onRunCompare(goal.trim())
                            },
                        shape = CircleShape,
                        color = if (canCompare) TubikInk else TubikInk.copy(alpha = 0.42f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CompareArrows,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = if (canCompare) 1f else 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (state.isComparing) "Kıyaslanıyor…" else "Kıyasla",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White.copy(alpha = if (canCompare) 1f else 0.72f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // #222224 goal input bar below the Sage card
        item(key = "compare_goal_input") {
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(2),
                placeholder = {
                    Text(
                        text = "Kıyaslama odağı... (ör. hangisi daha sağlıklı?)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (goal.isNotEmpty()) {
                        IconButton(onClick = { goal = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Temizle",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceCard.copy(alpha = 0.88f),
                    unfocusedContainerColor = SurfaceCard.copy(alpha = 0.84f),
                    focusedBorderColor = TubikYellow,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedPlaceholderColor = TextSecondary,
                    unfocusedPlaceholderColor = TextSecondary,
                    cursorColor = TubikYellow
                )
            )
        }

        // AnimatedContent(targetState = state.compareResult != null)
        item(key = "compare_content") {
            AnimatedContent(
                targetState = state.compareResult != null,
                transitionSpec = {
                    (fadeIn(spring(dampingRatio = Spring.DampingRatioLowBouncy)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                        )) togetherWith fadeOut(
                        spring(stiffness = Spring.StiffnessMediumLow)
                    ) using SizeTransform(clip = false) { _, _ ->
                        spring(dampingRatio = Spring.DampingRatioNoBouncy)
                    }
                },
                label = "compare_result_state"
            ) { hasResult ->
                if (hasResult) {
                    val res = state.compareResult
                    if (res != null) {
                        HeadToHeadScorecard(
                            result = res,
                            modifier = Modifier.tubikScrollReveal(3)
                        )
                    }
                } else if (state.isComparing) {
                    CompareLoadingSkeleton()
                } else {
                    ComparePeriwinkleGuideCard(
                        hasA = hasA,
                        hasB = hasB,
                        hasGoal = goal.isNotBlank(),
                        modifier = Modifier.tubikScrollReveal(3)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareFolderPhotoCard(
    tabLabel: String,
    tabColor: Color,
    tabTextColor: Color,
    bitmap: Bitmap?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cardShape = remember { RoundedCornerShape(20.dp) }

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(TubikInk)
            .border(
                width = 1.5.dp,
                color = if (bitmap != null) tabColor.copy(alpha = 0.85f) else TubikInk.copy(alpha = 0.85f),
                shape = cardShape
            )
            .pressScaleHaptic(onClick = onClick)
    ) {
        // Color-coded top folder tab
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(tabColor)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = tabLabel,
                style = MaterialTheme.typography.labelSmall.tabular(),
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp,
                color = tabTextColor,
                maxLines = 1
            )
        }

        // 4:5 Photo area (#141414 inner frame)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 5f)
                .background(TubikInk)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = tabLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    shape = CircleShape,
                    color = ObsidianBg.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = "Değiştir",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SurfaceCard)
                            .border(1.dp, HairlineBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = tabColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Fotoğraf Seç",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "Dokun ve ekle",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HeadToHeadScorecard(
    result: CompareResult,
    modifier: Modifier = Modifier
) {
    val winsA = remember(result.criteria) {
        result.criteria.count { it.winner.trim().equals("A", ignoreCase = true) }
    }
    val winsB = remember(result.criteria) {
        result.criteria.count { it.winner.trim().equals("B", ignoreCase = true) }
    }
    val totalDecided = (winsA + winsB).coerceAtLeast(1)
    val aWeight = if (winsA == 0 && winsB == 0) 0.5f else (winsA.toFloat() / totalDecided.toFloat()).coerceIn(0.12f, 0.88f)
    val bWeight = (1f - aWeight).coerceIn(0.12f, 0.88f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sleek #222224 Head-to-Head Scorecard
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCard.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = TubikYellow
                    ) {
                        Text(
                            text = "KAZANAN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            color = TubikInk,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                    }
                    if (result.aiEngineLabel.isNotBlank()) {
                        Text(
                            text = result.aiEngineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }

                // Coral A vs Periwinkle B dual-color split score bar
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(TubikCoral)
                            )
                            Text(
                                text = "A · ${result.labelA}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "$winsA — $winsB",
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            fontWeight = FontWeight.ExtraBold,
                            color = TubikYellow,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${result.labelB} · B",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(TubikPeriwinkle)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(ObsidianBg),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(aWeight)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp))
                                .background(TubikCoral)
                        )
                        Box(
                            modifier = Modifier
                                .weight(bWeight)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topEnd = 50.dp, bottomEnd = 50.dp))
                                .background(TubikPeriwinkle)
                        )
                    }
                }

                // Concise summary
                Text(
                    text = result.winnerSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                if (result.recommendation.isNotBlank()) {
                    HorizontalDivider(color = HairlineBorder)
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = TubikSage,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = result.recommendation,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Compact #222224 criteria rows with Coral/Periwinkle winning dots and tabular() values
        if (result.criteria.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "KRİTER SKORLARI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Text(
                    text = "${result.criteria.size} ölçüt",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = TextSecondary
                )
            }

            result.criteria.forEachIndexed { idx, criterion ->
                CompactCriterionRow(
                    criterion = criterion,
                    modifier = Modifier.tubikScrollReveal(idx + 1)
                )
            }
        }
    }
}

@Composable
private fun CompactCriterionRow(
    criterion: CompareCriterion,
    modifier: Modifier = Modifier
) {
    val winnerNorm = criterion.winner.trim()
    val aWins = winnerNorm.equals("A", ignoreCase = true)
    val bWins = winnerNorm.equals("B", ignoreCase = true)
    val dotColor = when {
        aWins -> TubikCoral
        bWins -> TubikPeriwinkle
        else -> TextSecondary
    }
    val winnerTag = when {
        aWins -> "A"
        bWins -> "B"
        else -> "="
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = criterion.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = dotColor.copy(alpha = 0.20f)
                ) {
                    Text(
                        text = winnerTag,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontWeight = FontWeight.ExtraBold,
                        color = dotColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CriterionValueBox(
                    side = "A",
                    value = criterion.valueA,
                    isWinner = aWins,
                    accent = TubikCoral,
                    modifier = Modifier.weight(1f)
                )
                CriterionValueBox(
                    side = "B",
                    value = criterion.valueB,
                    isWinner = bWins,
                    accent = TubikPeriwinkle,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CriterionValueBox(
    side: String,
    value: String,
    isWinner: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isWinner) accent.copy(alpha = 0.14f) else ObsidianBg)
            .border(
                width = 1.dp,
                color = if (isWinner) accent.copy(alpha = 0.60f) else HairlineBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isWinner) accent else TextSecondary.copy(alpha = 0.45f))
            )
            Text(
                text = side,
                style = MaterialTheme.typography.labelSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = if (isWinner) accent else TextSecondary
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.tabular(),
            fontWeight = if (isWinner) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isWinner) Color.White else TextSecondary
        )
    }
}

@Composable
private fun ComparePeriwinkleGuideCard(
    hasA: Boolean,
    hasB: Boolean,
    hasGoal: Boolean,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        Triple(
            "01 · İki Fotoğraf Seç",
            "Yukarıdaki A ve B yuvalarına kıyaslamak istediğin ürünleri, etiketleri veya seçenekleri yükle.",
            hasA && hasB
        ),
        Triple(
            "02 · Odağı Belirle",
            "Örn. şeker oranı, malzeme kalitesi veya fiyat/performans odağını isteğe bağlı yaz.",
            hasGoal
        ),
        Triple(
            "03 · Objektif Skor Al",
            "Aslen her kriteri A vs B puanlar, kazananı ve gerekçeli önerisini tek kartta sunar.",
            false
        )
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = TubikPeriwinkle,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = TubikYellow
                ) {
                    Text(
                        text = "NASIL ÇALIŞIR?",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp,
                        color = TubikInk,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "3 ADIMDA KARAR",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.forEachIndexed { idx, (title, subtitle, done) ->
                    val badgeBg = when {
                        done -> TubikYellow
                        idx == 0 -> TubikCoral
                        idx == 1 -> TubikIceBlue
                        else -> Color.White
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 13.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Hazır",
                                    tint = TubikInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = "0${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = TubikInk
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareLoadingSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AslenShimmerBlock(
                    modifier = Modifier
                        .fillMaxWidth(0.28f)
                        .height(18.dp),
                    cornerRadius = 9.dp
                )
                AslenShimmerBlock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp),
                    cornerRadius = 6.dp
                )
                AslenShimmerBlock(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(14.dp),
                    cornerRadius = 7.dp
                )
            }
        }
        repeat(2) {
            AslenShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                cornerRadius = 18.dp
            )
        }
    }
}
