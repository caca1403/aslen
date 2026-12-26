package com.aslen.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AslenEmptyState
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.VibeProgressRingCard
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.VibeCobalt
import com.aslen.app.ui.theme.VibeCoral
import com.aslen.app.ui.theme.VibeSage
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

    val discoveryProgress = remember(state.history.size) {
        if (state.history.isEmpty()) 0f else (state.history.size / 12f).coerceIn(0.10f, 1f)
    }
    val mythProgress = remember(mythCount, state.history.size) {
        if (state.history.isEmpty() || mythCount == 0) 0f
        else (mythCount.toFloat() / state.history.size.coerceAtLeast(1)).coerceIn(0.12f, 1f)
    }
    val minutesProgress = remember(totalMinutesSaved) {
        if (totalMinutesSaved <= 0) 0f else (totalMinutesSaved / 60f).coerceIn(0.10f, 1f)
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
        // Editorial Serif header + compact VibeCobalt Kaggle ZIP pill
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
                        color = VibeCoral
                    )
                    Text(
                        text = "Keşif Hafızası",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium
                        ),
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
                        color = VibeCobalt,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = null,
                                tint = Color(0xFFFAFAFA),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Kaggle ZIP",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFAFAFA),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 3-column VibeProgressRingCard stats strip with VibeCoral rings
        item(key = "history_stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VibeProgressRingCard(
                    icon = Icons.Rounded.AutoAwesome,
                    value = "${state.history.size}",
                    unit = "Toplam Keşif",
                    progress = discoveryProgress,
                    accentColor = VibeCoral,
                    modifier = Modifier.weight(1f)
                )
                VibeProgressRingCard(
                    icon = Icons.Rounded.Shield,
                    value = "$mythCount",
                    unit = "Hurafe",
                    progress = mythProgress,
                    accentColor = VibeCoral,
                    modifier = Modifier.weight(1f)
                )
                VibeProgressRingCard(
                    icon = Icons.Rounded.Schedule,
                    value = "$totalMinutesSaved",
                    unit = "Dakika",
                    progress = minutesProgress,
                    accentColor = VibeCoral,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Clean #212124 search bar
        item(key = "history_search") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Geçmişte ara...") },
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
                            text = "${filtered.size} kayıt",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(filtered, key = { it.id }) { item ->
                    HistoryClassListRow(
                        item = item,
                        onOpen = { onOpenItem(item) },
                        onDelete = { onDeleteItem(item.id) }
                    )
                }

                item(key = "history_kaggle_export_footer") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .pressScaleHaptic(onClick = onExportKaggleZip),
                        shape = RoundedCornerShape(20.dp),
                        color = VibeCobalt,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderZip,
                                    contentDescription = null,
                                    tint = Color(0xFFFAFAFA),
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
                                    color = Color(0xFFFAFAFA),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${state.history.size} kayıt · CSV, JSON ve hazır analiz defteri",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFFFAFAFA),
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
private fun HistoryClassListRow(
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

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressScaleHaptic(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (thumbFile != null) {
                AsyncImage(
                    model = thumbFile,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, AslenThemeTokens.semantic.hairlineBorder, RoundedCornerShape(14.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(VibeSage.copy(alpha = 0.28f))
                        .border(1.dp, VibeSage.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFD6F0DF),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = metaLabel,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                VerdictPill(verdict = item.mythCheck.verdict)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .pressScaleHaptic(onClick = onOpen),
                    shape = CircleShape,
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, AslenThemeTokens.semantic.hairlineBorder)
                ) {
                    Text(
                        text = "Aç",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFAFAFA),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .pressScaleHaptic(onClick = onDelete)
                        .semantics { contentDescription = "Kaydı sil" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun formatHistoryTimestamp(millis: Long): String {
    if (millis <= 0L) return "Yeni"
    val formatter = SimpleDateFormat("d MMM HH:mm", Locale.forLanguageTag("tr-TR"))
    return formatter.format(Date(millis))
}
