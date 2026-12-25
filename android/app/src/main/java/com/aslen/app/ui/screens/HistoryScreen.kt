package com.aslen.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AslenEmptyState
import com.aslen.app.ui.components.HandFanned3DDeck
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.MythCoral
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.parseHexColorSafe
import com.aslen.app.ui.theme.tabular
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: AslenUiState,
    onOpenItem: (AnalysisResult) -> Unit,
    onDeleteItem: (String) -> Unit,
    onExportKaggleZip: () -> Unit
) {
    var search by remember { mutableStateOf("") }

    val filtered = remember(state.history, search) {
        val q = search.trim()
        if (q.isEmpty()) state.history
        else state.history.filter { item ->
            item.title.contains(q, ignoreCase = true) ||
                item.oneLineSummary.contains(q, ignoreCase = true) ||
                item.kaggleInsight?.domain?.contains(q, ignoreCase = true) == true
        }
    }

    val mythCount = remember(state.history) {
        state.history.count { it.mythCheck.verdict == MythVerdict.MYTH }
    }
    val totalMinutesSaved = remember(state.history) {
        state.history.sumOf { it.estimatedMinutesSaved }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = AslenSpacing.screenHorizontal,
            end = AslenSpacing.screenHorizontal,
            top = AslenSpacing.lg,
            bottom = AslenSpacing.bottomClearance + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.lg)
    ) {
        // Editorial header + one-tap Kaggle ZIP pill
        item(key = "history_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "YEREL ARŞİV",
                        style = MaterialTheme.typography.labelSmall,
                        color = KaggleIceBlue
                    )
                    Text(
                        text = "Keşif Hafızası",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (state.history.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(CircleShape)
                            .pressScaleHaptic(onClick = onExportKaggleZip)
                            .semantics { contentDescription = "Kaggle ZIP ve Notebook dışa aktar" },
                        shape = CircleShape,
                        color = KaggleIceBlue.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    KaggleIceBlue.copy(alpha = 0.65f),
                                    KaggleIceBlue.copy(alpha = 0.25f)
                                )
                            )
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = null,
                                tint = KaggleIceBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Kaggle ZIP",
                                style = MaterialTheme.typography.labelMedium,
                                color = KaggleIceBlue,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 3D Hand-Fanned Discovery Deck when history exists
        if (state.history.isNotEmpty() && filtered.isNotEmpty()) {
            item(key = "history_3d_deck") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ÖNE ÇIKAN KEŞİFLER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${minOf(filtered.size, 6)} kart",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = KaggleIceBlue
                        )
                    }

                    HandFanned3DDeck(
                        items = filtered.take(6),
                        cardHeight = 220.dp,
                        onCardSelected = onOpenItem
                    ) { item, isFront, dragProgress ->
                        HistoryDeckCardFace(
                            item = item,
                            isFront = isFront,
                            dragProgress = dragProgress
                        )
                    }
                }
            }
        }

        // Compact Obsidian search filter input
        item(key = "history_search") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Keşiflerde ara…") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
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
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = ScienceEmerald.copy(alpha = 0.7f),
                    unfocusedBorderColor = AslenThemeTokens.semantic.hairlineBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = ScienceEmerald
                )
            )
        }

        // 3-column Bento stats strip with tabular numerals & specular rim depth
        item(key = "history_stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HistoryStatTile(
                    value = "${state.history.size}",
                    label = "Toplam Keşif",
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                HistoryStatTile(
                    value = "$mythCount",
                    label = "Yakalanan Hurafe",
                    accentColor = if (mythCount > 0) MythCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                HistoryStatTile(
                    value = "$totalMinutesSaved dk",
                    label = "Kazanılan Dakika",
                    accentColor = ScienceEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when {
            state.history.isEmpty() -> {
                item(key = "history_empty") {
                    AslenEmptyState(
                        icon = Icons.Rounded.History,
                        title = "Henüz keşif yok",
                        message = "Keşfet sekmesinden bir fotoğraf çekerek ilk kaydını cihazına ekle."
                    )
                }
            }

            filtered.isEmpty() -> {
                item(key = "history_no_results") {
                    AslenEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "Sonuç bulunamadı",
                        message = "“${search.trim()}” için eşleşen bir kayıt yok."
                    )
                }
            }

            else -> {
                item(key = "history_list_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TÜM KAYITLAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${filtered.size}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(filtered, key = { it.id }) { item ->
                    HistoryEntryCard(
                        item = item,
                        onOpen = { onOpenItem(item) },
                        onDelete = { onDeleteItem(item.id) }
                    )
                }

                item(key = "history_kaggle_export_footer") {
                    HistorySpatialCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScaleHaptic(onClick = onExportKaggleZip),
                        cornerRadius = 22.dp,
                        accentTopBorder = KaggleIceBlue.copy(alpha = 0.50f),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(KaggleIceBlue.copy(alpha = 0.14f))
                                    .border(
                                        1.dp,
                                        KaggleIceBlue.copy(alpha = 0.42f),
                                        RoundedCornerShape(13.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderZip,
                                    contentDescription = null,
                                    tint = KaggleIceBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Kaggle ZIP + Notebook Dışa Aktar",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${state.history.size} kayıt · CSV, JSON ve hazır analiz defteri",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = KaggleIceBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryDeckCardFace(
    item: AnalysisResult,
    isFront: Boolean,
    dragProgress: Float
) {
    val thumbFile = remember(item.imagePath) {
        val path = item.imagePath
        if (path.isNullOrBlank()) null
        else File(path).takeIf { it.exists() }
    }
    val dominantColor = remember(item.vision.dominantHex) {
        parseHexColorSafe(item.vision.dominantHex, fallback = ScienceEmerald)
    }
    val dateLabel = remember(item.timestampMillis) {
        formatHistoryTimestamp(item.timestampMillis)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (thumbFile != null) {
            AsyncImage(
                model = thumbFile,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Moody editorial scrim for crisp typography on top of real photos
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            0.42f to Color(0x9909090B),
                            1f to Color(0xEE09090B)
                        )
                    )
            )
        } else {
            // Rich spatial Obsidian backdrop tinted by the discovery's dominant hue
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                dominantColor.copy(alpha = 0.30f),
                                Color(0xFF14141A),
                                Color(0xFF0C0C10)
                            )
                        )
                    )
            )
        }

        // Specular top rim sheen intensifying smoothly while dragging the front card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isFront) 0.14f + dragProgress * 0.12f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerdictPill(verdict = item.mythCheck.verdict)
                Surface(
                    shape = CircleShape,
                    color = Color(0xAA09090B),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = Color(0xFFFAFAFA),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFAFAFA),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.oneLineSummary.isNotBlank()) {
                    Text(
                        text = item.oneLineSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD4D4D8),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dominantColor)
                        )
                        Text(
                            text = item.kaggleInsight?.domain ?: item.profileUsed.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA1A1AA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isFront) {
                        Text(
                            text = "İncele →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ScienceEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySpatialCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentTopBorder: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val topColor = accentTopBorder ?: Color.White.copy(alpha = 0.22f)
    val rimBrush = remember(topColor) {
        Brush.verticalGradient(
            listOf(
                topColor,
                Color.White.copy(alpha = 0.05f)
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                cameraDistance = 14f * density.density
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .padding(horizontal = 20.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            (accentTopBorder ?: Color.White).copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
private fun HistoryStatTile(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    HistorySpatialCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.tabular(),
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HistoryEntryCard(
    item: AnalysisResult,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbFile = remember(item.imagePath) {
        val path = item.imagePath
        if (path.isNullOrBlank()) null
        else File(path).takeIf { it.exists() }
    }
    val metaLabel = remember(item.timestampMillis, item.profileUsed) {
        "${formatHistoryTimestamp(item.timestampMillis)} · ${item.profileUsed.title}"
    }

    HistorySpatialCard(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleHaptic(onClick = onOpen),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (thumbFile != null) {
                AsyncImage(
                    model = thumbFile,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.20f),
                                    AslenThemeTokens.semantic.hairlineBorder
                                )
                            ),
                            RoundedCornerShape(14.dp)
                        )
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VerdictPill(verdict = item.mythCheck.verdict)
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
                    ) {
                        Text(
                            text = metaLabel,
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.oneLineSummary.isNotBlank()) {
                    Text(
                        text = item.oneLineSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .pressScaleHaptic(onClick = onDelete)
                    .semantics { contentDescription = "Kaydı sil" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

private fun formatHistoryTimestamp(millis: Long): String {
    if (millis <= 0L) return "Yeni"
    val formatter = SimpleDateFormat("d MMM HH:mm", Locale.forLanguageTag("tr-TR"))
    return formatter.format(Date(millis))
}
