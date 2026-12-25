package com.aslen.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.*
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens

@Composable
fun HistoryScreen(
    state: AslenUiState,
    onOpenItem: (com.aslen.app.model.AnalysisResult) -> Unit,
    onDeleteItem: (String) -> Unit,
    onExportKaggleZip: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(state.history, search) {
        if (search.isBlank()) state.history
        else state.history.filter {
            it.title.contains(search, ignoreCase = true) ||
                it.oneLineSummary.contains(search, ignoreCase = true)
        }
    }
    val totalMinutesSaved = remember(state.history) { state.history.sumOf { it.estimatedMinutesSaved } }
    val mythCount = remember(state.history) { state.history.count { it.mythCheck.verdict == MythVerdict.MYTH } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            horizontal = AslenSpacing.screenHorizontal,
            vertical = AslenSpacing.lg
        ),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.lg)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (state.activeProfile == UserProfile.CHILD) "Sakladıklarım" else "Hafıza",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tüm keşiflerin hesap olmadan yalnızca cihazında saklanır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Before -> After Productivity Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AslenSpacing.sm)
            ) {
                AslenMetricTile(
                    value = "${state.history.size}",
                    label = "Analiz",
                    icon = Icons.Rounded.AutoAwesome,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                AslenMetricTile(
                    value = "~${totalMinutesSaved} dk",
                    label = "Kazanç",
                    icon = Icons.Rounded.Schedule,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                AslenMetricTile(
                    value = "$mythCount",
                    label = "Hurafe",
                    icon = Icons.Rounded.VerifiedUser,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    accentColor = AslenThemeTokens.semantic.verifyMyth,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.activeProfile == UserProfile.DEEP_SCIENCE) {
            item {
                FilledTonalButton(
                    onClick = onExportKaggleZip,
                    enabled = state.history.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AslenThemeTokens.semantic.kaggleContainer,
                        contentColor = AslenThemeTokens.semantic.onKaggleContainer
                    )
                ) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("1 Tık Kaggle Veri Seti ZIP Dışa Aktar", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Kayıtlarda ara…") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }

        if (filtered.isEmpty()) {
            item {
                AslenEmptyState(
                    icon = Icons.Rounded.History,
                    title = if (search.isBlank()) "Henüz kayıt yok" else "Sonuç bulunamadı",
                    message = if (search.isBlank())
                        "Keşfet sekmesinden bir fotoğraf çekerek veya hazır örneklerden birine dokunarak ilk kaydını oluştur."
                    else
                        "“$search” aramasıyla eşleşen bir analiz bulunamadı."
                )
            }
        } else {
            item {
                AslenSectionHeader(title = "Kaydedilen Keşifler (${filtered.size})")
            }
            items(filtered, key = { it.id }) { item ->
                AslenSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = { onOpenItem(item) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AslenVerdictBadge(verdict = item.mythCheck.verdict, compact = true)
                                item.kaggleInsight?.domain?.let { domain ->
                                    Text(
                                        text = domain,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                            Text(
                                text = item.oneLineSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDeleteItem(item.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Kaydı sil",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(AslenSpacing.sm)) }
    }
}
