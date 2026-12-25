package com.aslen.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenUiState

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                if (state.activeProfile == UserProfile.CHILD) "İki Resmi Karşılaştır" else "A mı, B mi?",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                when (state.activeProfile) {
                    UserProfile.CHILD -> "İki resmi yan yana koy. Hangisi daha iyi, sana söyleyelim."
                    UserProfile.ELDER_60 -> "İki resmi yan yana koyun. Hangisinin daha iyi olduğunu gösterelim."
                    UserProfile.DEEP_SCIENCE -> "İki ürün etiketi, iki meyve veya iki seçeneği yan yana koy; cihaz içi ölçüm ile karar matrisi çıkarsın."
                    else -> "İki resmi yan yana koy; hangisinin daha iyi olduğunu sana söyleyelim."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompareSlotCard(
                    title = "Fotoğraf A",
                    bitmap = state.compareBitmapA,
                    modifier = Modifier.weight(1f),
                    onClick = { pickA.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
                CompareSlotCard(
                    title = "Fotoğraf B",
                    bitmap = state.compareBitmapB,
                    modifier = Modifier.weight(1f),
                    onClick = { pickB.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
            }
        }

        item {
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Neye göre kıyaslayayım?") },
                placeholder = { Text("Örn: Hangisi daha sağlıklı / daha temiz içerikli?") },
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            Button(
                onClick = { onRunCompare(goal) },
                enabled = !state.isComparing && state.compareBitmapA != null && state.compareBitmapB != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (state.isComparing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Kıyaslanıyor…")
                } else {
                    Icon(Icons.Rounded.Compare, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when (state.activeProfile) {
                            UserProfile.CHILD -> "Karşılaştır ve Göster"
                            UserProfile.DEEP_SCIENCE -> "Karar Matrisi Oluştur"
                            else -> "Hangisi Daha İyi, Göster"
                        }
                    )
                }
            }
        }

        state.compareResult?.let { res ->
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${res.labelA} vs. ${res.labelB}", style = MaterialTheme.typography.titleMedium)
                        Text(res.winnerSummary, style = MaterialTheme.typography.bodyLarge)
                        if (res.recommendation.isNotBlank()) {
                            Text("Öneri: ${res.recommendation}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        if (state.activeProfile == UserProfile.DEEP_SCIENCE) {
                            Text("Motor: ${res.aiEngineLabel}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            items(res.criteria) { crit ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(crit.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("A: ${crit.valueA}  |  B: ${crit.valueB}", style = MaterialTheme.typography.bodySmall)
                        }
                        AssistChip(onClick = {}, label = { Text("Kazanan: ${crit.winner}") })
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareSlotCard(
    title: String,
    bitmap: android.graphics.Bitmap?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(170.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
