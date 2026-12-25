package com.aslen.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aslen.app.BuildConfig
import com.aslen.app.model.AppSettings
import com.aslen.app.model.UserProfile

@Composable
fun SettingsScreen(
    settings: AppSettings,
    profile: UserProfile,
    onSave: (AppSettings) -> Unit
) {
    var apiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var workerUrl by remember(settings.workerUrl) { mutableStateOf(settings.workerUrl) }
    var model by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    var darkTheme by remember(settings.darkTheme) { mutableStateOf(settings.darkTheme) }
    var autoSpeakElder by remember(settings.autoSpeakElder) { mutableStateOf(settings.autoSpeakElder) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                if (profile == UserProfile.DEEP_SCIENCE) "Ayarlar & AI Motoru" else "Ayarlar",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                when (profile) {
                    UserProfile.CHILD -> "Renk ve ses ayarlarını buradan yapabilirsin."
                    UserProfile.ELDER_60 -> "Renk ve ses ayarlarını buradan yapabilirsiniz."
                    UserProfile.DEEP_SCIENCE ->
                        "Tek ana motor: Google Gemini Flash (AI Studio Free Tier) veya ücretsiz Cloudflare Worker URL'i."
                    else -> "Renk ve ses ayarlarını buradan yapabilirsin."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Teknik bağlantı alanları yalnızca Derin Bilim profiline gösterilir.
        if (profile == UserProfile.DEEP_SCIENCE) {
        item {
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = workerUrl,
                        onValueChange = { workerUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Cloudflare Worker URL (Önerilen — Sıfır Anahtar)") },
                        placeholder = { Text("https://aslen-ai.<hesap>.workers.dev") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Veya doğrudan Gemini AI Studio API Key") },
                        placeholder = { Text(if (BuildConfig.GEMINI_API_KEY.isNotBlank()) "Derleme anahtarı gömülü" else "AIza...") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Gemini Model Adı") },
                        placeholder = { Text("gemini-3.5-flash") },
                        singleLine = true
                    )
                }
            }
        }
        } // teknik alanlar yalnızca Derin Bilim'de

        item {
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Koyu arka plan", style = MaterialTheme.typography.titleSmall)
                            Text("Büyük Yazı profilinde yazılar net görünsün diye açık renk kalır", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sesli anlatım", style = MaterialTheme.typography.titleSmall)
                            Text("Sonuç açıldığında özet sesli okunur", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = autoSpeakElder, onCheckedChange = { autoSpeakElder = it })
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSave(
                        settings.copy(
                            geminiApiKey = apiKey.trim(),
                            workerUrl = workerUrl.trim(),
                            geminiModel = model.trim().ifBlank { "gemini-3.5-flash" },
                            darkTheme = darkTheme,
                            autoSpeakElder = autoSpeakElder
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Ayarları Kaydet")
            }
        }
    }
}
