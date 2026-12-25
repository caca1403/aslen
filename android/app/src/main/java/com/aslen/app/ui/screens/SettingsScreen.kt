package com.aslen.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.aslen.app.BuildConfig
import com.aslen.app.model.AppSettings
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AslenSectionHeader
import com.aslen.app.ui.components.AslenSurfaceCard
import com.aslen.app.ui.theme.AslenSpacing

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
    var showApiKey by remember { mutableStateOf(false) }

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
                    text = if (profile == UserProfile.DEEP_SCIENCE) "Ayarlar & AI Motoru" else "Ayarlar",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = when (profile) {
                        UserProfile.DEEP_SCIENCE -> "Gemini Flash API, Cloudflare Worker ve görünüm tercihleri."
                        else -> "Görünüm ve sesli anlatım ayarların."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            AslenSectionHeader(title = "Görünüm & Ses")
        }

        item {
            AslenSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                ListItem(
                    modifier = Modifier.clickable(role = Role.Switch) { darkTheme = !darkTheme },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    leadingContent = {
                        Icon(
                            imageVector = if (darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    headlineContent = { Text("Koyu Tema", style = MaterialTheme.typography.titleSmall) },
                    supportingContent = { Text("Büyük Yazı profilinde yüksek kontrast için açık tema korunur") },
                    trailingContent = {
                        Switch(checked = darkTheme, onCheckedChange = null)
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                ListItem(
                    modifier = Modifier.clickable(role = Role.Switch) { autoSpeakElder = !autoSpeakElder },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    headlineContent = { Text("Otomatik Sesli Anlatım", style = MaterialTheme.typography.titleSmall) },
                    supportingContent = { Text("Sonuç açıldığında özet metni Türkçe olarak sesli okunur") },
                    trailingContent = {
                        Switch(checked = autoSpeakElder, onCheckedChange = null)
                    }
                )
            }
        }

        if (profile == UserProfile.DEEP_SCIENCE) {
            item {
                AslenSectionHeader(
                    title = "Yapay Zekâ Bağlantısı",
                    subtitle = "Anahtar yalnızca cihazında saklanır"
                )
            }
            item {
                AslenSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = workerUrl,
                            onValueChange = { workerUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Cloudflare Worker URL") },
                            placeholder = { Text("https://aslen-ai.<hesap>.workers.dev") },
                            leadingIcon = { Icon(Icons.Rounded.Cloud, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Gemini AI Studio API Key") },
                            placeholder = {
                                Text(if (BuildConfig.GEMINI_API_KEY.isNotBlank()) "Derleme anahtarı gömülü" else "AIza...")
                            },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showApiKey) "Gizle" else "Göster"
                                    )
                                }
                            },
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Gemini Model Adı") },
                            placeholder = { Text("gemini-3.5-flash") },
                            leadingIcon = { Icon(Icons.Rounded.Memory, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )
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
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ayarları Kaydet", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(Modifier.height(AslenSpacing.sm)) }
    }
}
