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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.MythVerdict
import com.aslen.app.ui.AslenUiState
import com.aslen.app.ui.components.AslenEmptyState
import com.aslen.app.ui.components.VerdictPill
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
    val canExport = state.history.isNotEmpty()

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
        // Signature TubikSage (#CBD5CD, 26.dp) Hero Archive Card
        item(key = "history_sage_hero") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(0),
                shape = RoundedCornerShape(26.dp),
                color = TubikSage,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "YEREL HAFIZA",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.9.sp,
                                color = TubikInk.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "KEŞİF ARŞİVİN",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 30.sp,
                                    lineHeight = 33.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.2.sp
                                ),
                                color = TubikInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Cihazındaki tüm analizler tek tıkla Kaggle veri setine dönüşür.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = TubikInk.copy(alpha = 0.80f),
                                maxLines = 2
                            )
                        }
                    }

                    // 3 crisp metric pills (IceBlue Keşif, Coral Hurafe, Yellow Dakika Tasarruf)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        HistoryStatPill(
                            value = "${state.history.size}",
                            label = "KEŞİF",
                            containerColor = TubikIceBlue,
                            modifier = Modifier.weight(1f)
                        )
                        HistoryStatPill(
                            value = "$mythCount",
                            label = "HURAFE",
                            containerColor = TubikCoral,
                            modifier = Modifier.weight(1f)
                        )
                        HistoryStatPill(
                            value = "${totalMinutesSaved} dk",
                            label = "DAKİKA TASARRUF",
                            containerColor = TubikYellow,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Full-width Jet Black #141414 ".ipynb + CSV ZIP İndir" CTA
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .pressScaleHaptic(
                                enabled = canExport,
                                onClick = onExportKaggleZip
                            )
                            .semantics { contentDescription = "Notebook ve CSV ZIP indir" },
                        shape = CircleShape,
                        color = if (canExport) TubikInk else TubikInk.copy(alpha = 0.42f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = if (canExport) 1f else 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = ".ipynb + CSV ZIP İndir",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White.copy(alpha = if (canExport) 1f else 0.72f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Clean #222224 search bar
        item(key = "history_search") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(1),
                placeholder = { Text("Geçmişte ara...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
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
                    focusedBorderColor = TubikIceBlue,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedPlaceholderColor = TextSecondary,
                    unfocusedPlaceholderColor = TextSecondary,
                    cursorColor = TubikIceBlue
                )
            )
        }

        when {
            state.history.isEmpty() -> {
                item(key = "history_empty_editorial") {
                    HistoryEmptyPeriwinkleCard(
                        modifier = Modifier.tubikScrollReveal(2)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .tubikScrollReveal(2),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "KAYITLAR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Text(
                            text = "${filtered.size} kayıt",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = TextSecondary
                        )
                    }
                }

                itemsIndexed(filtered, key = { _, item -> item.id }) { idx, item ->
                    HistoryListRow(
                        item = item,
                        onOpen = { onOpenItem(item) },
                        onDelete = { onDeleteItem(item.id) },
                        modifier = Modifier.tubikScrollReveal(idx + 3)
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryEmptyPeriwinkleCard(
    modifier: Modifier = Modifier
) {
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
                        text = "YEREL-ÖNCELİKLİ ARŞİV",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp,
                        color = TubikInk,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "0 BULUT TAKİBİ",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }

            Text(
                text = "İlk Keşfini Yap, Kendi Veri Setini Kur",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 23.sp
                ),
                color = Color.White
            )

            Text(
                text = "Keşfet sekmesinden bir fotoğraf çektiğinde analizler yalnızca bu cihazda saklanır; tek dokunuşla çalışır Jupyter (.ipynb) + CSV paketine dönüştürülür.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = Color.White.copy(alpha = 0.88f)
            )

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                HistoryEditorialHighlightRow(
                    icon = Icons.Rounded.Lock,
                    accent = TubikIceBlue,
                    title = "Cihaz İçi Gizlilik",
                    description = "Fotoğrafların ve keşif geçmişin harici bir sunucuda arşivlenmez; kontrol tamamen sende."
                )
                HistoryEditorialHighlightRow(
                    icon = Icons.Rounded.Code,
                    accent = TubikYellow,
                    title = "1-Dokunuşta Kaggle .ipynb + CSV",
                    description = "Biriken keşiflerinden otomatik temizlenmiş CSV tablosu ve hazır Python analiz defteri üret."
                )
            }
        }
    }
}

@Composable
private fun HistoryEditorialHighlightRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    description: String
) {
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
                .size(30.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TubikInk,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun HistoryStatPill(
    value: String,
    label: String,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, TubikInk.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.Black,
                color = TubikInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                ),
                color = TubikInk.copy(alpha = 0.74f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryListRow(
    item: AnalysisResult,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbFile = remember(item.imagePath) {
        val path = item.imagePath
        if (path.isNullOrBlank()) null
        else File(path).takeIf { it.exists() }
    }
    val dateText = remember(item.timestampMillis) {
        formatHistoryTimestamp(item.timestampMillis)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .pressScaleHaptic(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, HairlineBorder)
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
                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TubikSage.copy(alpha = 0.18f))
                        .border(1.dp, TubikSage.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TubikSage,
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
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = TextSecondary,
                    maxLines = 1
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
                    color = TubikIceBlue
                ) {
                    Text(
                        text = "Aç",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = TubikInk,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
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
                        tint = TextSecondary.copy(alpha = 0.80f),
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
