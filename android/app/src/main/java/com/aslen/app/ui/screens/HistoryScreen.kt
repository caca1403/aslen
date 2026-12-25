package com.aslen.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AslenEmptyState
import com.aslen.app.ui.components.EditorialCard
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.KaggleIceBlue
import com.aslen.app.ui.theme.MythCoral
import com.aslen.app.ui.theme.ScienceEmerald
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
            bottom = AslenSpacing.bottomClearance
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
                            .semantics { contentDescription = "Kaggle ZIP dışa aktar" },
                        shape = CircleShape,
                        color = KaggleIceBlue.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, KaggleIceBlue.copy(alpha = 0.42f))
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

        // 3-column Bento stats strip with tabular numerals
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
                            text = "KAYITLAR",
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
            }
        }
    }
}

@Composable
private fun HistoryStatTile(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    EditorialCard(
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

    EditorialCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onOpen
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
                            AslenThemeTokens.semantic.hairlineBorder,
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
