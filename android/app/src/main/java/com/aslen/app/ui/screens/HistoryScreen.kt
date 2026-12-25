package com.aslen.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState

@Composable
fun HistoryScreen(
    state: AslenUiState,
    onOpenItem: (AnalysisResult) -> Unit,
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
    val totalMinutesSaved = state.history.sumOf { it.estimatedMinutesSaved }
    val mythCount = state.history.count { it.mythCheck.verdict == MythVerdict.MYTH }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                if (state.activeProfile == UserProfile.CHILD) "Sakladıklarım" else "Kaydettiklerim",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                if (state.activeProfile == UserProfile.CHILD)
                    "Daha önce baktığın resimler burada saklanır."
                else "Yalnızca telefonunda tutulan geçmişin.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Önce -> Sonra Zaman Tasarrufu & Hurafe Paneli
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("Kayıtlı Analiz", "${state.history.size}", Modifier.weight(1f))
                MetricBox("Zaman Kazancı", "~$totalMinutesSaved dk", Modifier.weight(1f))
                MetricBox("Yanlış Bilinen", "$mythCount", Modifier.weight(1f))
            }
        }

        // Veri dışa aktarma yalnızca Derin Bilim profilindedir; çocuk bunu görmez.
        if (state.activeProfile == UserProfile.DEEP_SCIENCE) {
            item {
                Button(
                    onClick = onExportKaggleZip,
                    enabled = state.history.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("1 Tık Kaggle Veri Seti ZIP Dışa Aktar")
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Hafızada ara") },
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    "Henüz kayıtlı analiz yok. Keşfet ekranından ilk fotoğrafını veya örnek senaryoyu çalıştır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenItem(item) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                item.oneLineSummary,
                                maxLines = 2,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${item.kaggleInsight?.domain ?: "Genel"} · ${item.mythCheck.verdict.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDeleteItem(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Sil")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    com.aslen.app.ui.components.GlassCard(
        isDark = isDark,
        cornerRadius = 16.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
