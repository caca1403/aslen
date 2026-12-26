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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AslenEmptyState
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.TubikAtmosphericBackdrop
import com.aslen.app.ui.components.VerdictPill
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TextTertiary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow
import com.aslen.app.ui.theme.tabular
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    history: List<AnalysisResult>,
    activeProfile: UserProfile,
    isExportingZip: Boolean = false,
    onOpenItem: (AnalysisResult) -> Unit,
    onDeleteItem: (String) -> Unit,
    onExportKaggleZip: () -> Unit,
    onStartFirstDiscovery: () -> Unit = {}
) {
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val keyboard = LocalSoftwareKeyboardController.current
    val isChild = activeProfile == UserProfile.CHILD
    val isElder = activeProfile == UserProfile.ELDER_60
    val showKaggleExport = !isChild && !isElder

    var query by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    val dateFmt = remember(trLocale) { SimpleDateFormat("d MMM · HH:mm", trLocale) }

    val filtered = remember(history, query, trLocale) {
        val needle = query.trim().lowercase(trLocale)
        if (needle.isEmpty()) history
        else history.filter { item ->
            item.title.lowercase(trLocale).contains(needle) ||
                item.oneLineSummary.lowercase(trLocale).contains(needle) ||
                item.kaggleInsight?.domain?.lowercase(trLocale)?.contains(needle) == true ||
                item.kaggleInsight?.slug?.lowercase(trLocale)?.contains(needle) == true
        }
    }
    val totalMinutesSaved = remember(history) { history.sumOf { it.estimatedMinutesSaved } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TubikAtmosphericBackdrop(accentColor = TubikYellow)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = AslenSpacing.screenHorizontal,
                end = AslenSpacing.screenHorizontal,
                top = 14.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isChild) "MERAK DEFTERİN" else "ARŞİV & KAYITLAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = TubikYellow
                    )
                    Text(
                        text = if (isChild) "Keşiflerin" else "Geçmiş Analizlerin",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            value = history.size.toString(),
                            label = if (isChild) "KEŞİF" else "KAYIT",
                            accent = TubikSage,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            value = totalMinutesSaved.toString(),
                            label = "DK TASARRUF",
                            accent = TubikIceBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (showKaggleExport) {
                    item {
                        AslenPrimaryButton(
                            text = if (isExportingZip) "ZIP Hazırlanıyor…" else "Kaggle ZIP Dışa Aktar",
                            icon = Icons.Rounded.Download,
                            enabled = !isExportingZip,
                            isLoading = isExportingZip,
                            onClick = onExportKaggleZip
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Başlık veya konu ara…") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary)
                        },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle", tint = TextSecondary)
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TubikYellow,
                            unfocusedBorderColor = HairlineBorderStrong,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (history.isEmpty()) {
                item {
                    AslenEmptyState(
                        icon = Icons.Rounded.History,
                        title = if (isChild) "Henüz keşfin yok" else "Arşivin şimdilik boş",
                        subtitle = if (isChild) {
                            "İlk fotoğrafını çekip merak ettiğin şeyi sorabilirsin."
                        } else {
                            "Yaptığın analizler burada güvenle saklanır ve istediğin zaman tekrar açılır."
                        },
                        actionLabel = "İlk Keşfine Başla",
                        onAction = onStartFirstDiscovery
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    AslenEmptyState(
                        icon = Icons.Rounded.Search,
                        title = "Eşleşme bulunamadı",
                        subtitle = "“$query” aramasıyla eşleşen bir kayıt yok."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    HistoryListRow(
                        item = item,
                        dateText = dateFmt.format(Date(item.timestampMillis)),
                        onOpen = { onOpenItem(item) },
                        onRequestDelete = { pendingDeleteId = item.id }
                    )
                }
            }
        }
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = SurfaceCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Kaydı silmek istiyor musun?") },
            text = { Text("Bu işlem analiz kaydını ve ekli küçük görselini cihazından kalıcı olarak kaldırır.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId = null
                        onDeleteItem(idToDelete)
                    }
                ) {
                    Text("Sil", color = TubikCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Vazgeç", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.tabular(),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryListRow(
    item: AnalysisResult,
    dateText: String,
    onOpen: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleHaptic(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Thumbnail — Coil handles missing/corrupt files off main thread (zero File.exists() on UI thread!)
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceElevated)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(22.dp)
                )
                if (!item.imagePath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(item.imagePath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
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
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VerdictPill(verdict = item.mythCheck.verdict)
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Clean 48dp delete action with confirmation dialog
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pressScaleHaptic(onClick = onRequestDelete)
                    .clip(CircleShape)
                    .semantics {
                        role = Role.Button
                        contentDescription = "${item.title} kaydını sil"
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
