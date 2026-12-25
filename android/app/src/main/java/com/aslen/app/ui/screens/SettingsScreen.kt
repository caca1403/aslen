package com.aslen.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aslen.app.BuildConfig
import com.aslen.app.model.AppSettings
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.ProfilePillSelector
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.WarningAmber

private val GeminiModelPresets = listOf("gemini-2.5-flash", "gemini-3.5-flash")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    profile: UserProfile,
    onSave: (AppSettings) -> Unit
) {
    var apiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var workerUrl by remember(settings.workerUrl) { mutableStateOf(settings.workerUrl) }
    var model by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    var selectedProfile by remember(settings.selectedProfile) { mutableStateOf(settings.selectedProfile) }
    var darkTheme by remember(settings.darkTheme) { mutableStateOf(settings.darkTheme) }
    var autoSpeakElder by remember(settings.autoSpeakElder) { mutableStateOf(settings.autoSpeakElder) }
    var showApiKey by remember { mutableStateOf(false) }

    val hasWorker = workerUrl.isNotBlank()
    val hasApiKey = apiKey.isNotBlank()
    val hasEmbeddedKey = BuildConfig.GEMINI_API_KEY.isNotBlank()
    val isLiveConnected = hasWorker || hasApiKey || hasEmbeddedKey

    val statusText = when {
        hasWorker && hasApiKey -> "Worker & API anahtarı hazır"
        hasWorker -> "Worker bağlı"
        hasApiKey -> "Gemini API anahtarı hazır"
        hasEmbeddedKey -> "Derleme anahtarı aktif"
        else -> "Yerel yedek mod"
    }
    val statusColor = if (isLiveConnected) ScienceEmerald else WarningAmber

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        focusedBorderColor = ScienceEmerald.copy(alpha = 0.72f),
        unfocusedBorderColor = AslenThemeTokens.semantic.hairlineBorder,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = ScienceEmerald,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = ScienceEmerald
    )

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
        // Editorial header (references active profile solely for subtle eyebrow context)
        item(key = "settings_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "YAPILANDIRMA · ${profile.title.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ScienceEmerald
                )
                Text(
                    text = "Ayarlar & AI Bağlantısı",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tüm profillerde yerel olarak düzenlenebilir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Section 1 — ALWAYS VISIBLE ON EVERY PROFILE (zero profile gating!)
        item(key = "settings_ai_connection") {
            SettingsSpatialCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                accentTopBorder = if (isLiveConnected) ScienceEmerald.copy(alpha = 0.42f) else WarningAmber.copy(alpha = 0.36f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GEMINI API & WORKER BAĞLANTISI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    statusColor.copy(alpha = 0.56f),
                                    statusColor.copy(alpha = 0.22f)
                                )
                            )
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            AnimatedContent(
                                targetState = statusText,
                                transitionSpec = {
                                    fadeIn(spring(dampingRatio = Spring.DampingRatioLowBouncy)) togetherWith
                                        fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                                },
                                label = "connection_status"
                            ) { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Gemini API Key") },
                    placeholder = {
                        Text(if (hasEmbeddedKey) "Derleme anahtarı gömülü" else "AIza...")
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showApiKey) "Anahtarı gizle" else "Anahtarı göster",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = workerUrl,
                    onValueChange = { workerUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Cloudflare Worker URL (isteğe bağlı)") },
                    placeholder = { Text("https://aslen-ai.<hesap>.workers.dev") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Cloud,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Gemini Model",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GeminiModelPresets, key = { it }) { preset ->
                        val isSelected = model.trim() == preset
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScaleHaptic { model = preset },
                            shape = CircleShape,
                            color = if (isSelected) {
                                ScienceEmerald.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) {
                                    Brush.verticalGradient(
                                        listOf(
                                            ScienceEmerald.copy(alpha = 0.65f),
                                            ScienceEmerald.copy(alpha = 0.25f)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.18f),
                                            AslenThemeTokens.semantic.hairlineBorder
                                        )
                                    )
                                }
                            )
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) ScienceEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Özel Model Adı") },
                    placeholder = { Text("gemini-3.5-flash") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Anahtarlar yalnızca bu cihazda saklanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(16.dp))

                AslenPrimaryButton(
                    text = "Kaydet",
                    icon = Icons.Rounded.Check,
                    fullWidth = true,
                    onClick = {
                        onSave(
                            settings.copy(
                                geminiApiKey = apiKey.trim(),
                                workerUrl = workerUrl.trim(),
                                geminiModel = model.trim().ifBlank { "gemini-3.5-flash" },
                                selectedProfile = selectedProfile,
                                darkTheme = darkTheme,
                                autoSpeakElder = autoSpeakElder
                            )
                        )
                    }
                )
            }
        }

        // Section 2 — Experience & Voice
        item(key = "settings_experience") {
            SettingsSpatialCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(vertical = 18.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                    Text(
                        text = "DENEYİM & SES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Varsayılan Profil",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                }

                ProfilePillSelector(
                    activeProfile = selectedProfile,
                    onSelect = { next ->
                        selectedProfile = next
                        onSave(settings.copy(selectedProfile = next))
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp)
                )

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    color = AslenThemeTokens.semantic.hairlineBorder
                )

                SettingsToggleRow(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = "Otomatik Sesli Okuma",
                    subtitle = "Büyük Yazı modunda otomatik sesli oku",
                    checked = autoSpeakElder,
                    onToggle = {
                        val next = !autoSpeakElder
                        autoSpeakElder = next
                        onSave(settings.copy(autoSpeakElder = next))
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    color = AslenThemeTokens.semantic.hairlineBorder
                )

                SettingsToggleRow(
                    icon = if (darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    title = "Görünüm Teması",
                    subtitle = "Koyu Editoryal Tema — Önerilen",
                    checked = darkTheme,
                    onToggle = {
                        val next = !darkTheme
                        darkTheme = next
                        onSave(settings.copy(darkTheme = next))
                    }
                )
            }
        }

        // Compact version footer
        item(key = "settings_footer") {
            Text(
                text = "Aslen v1.2.0 · Yerel-Öncelikli",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun SettingsSpatialCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentTopBorder: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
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
        // Specular top-edge highlight line for tactile 3D glass rim depth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .padding(horizontal = 24.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            (accentTopBorder ?: Color.White).copy(alpha = 0.30f),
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
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            if (checked) ScienceEmerald.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.16f),
                            AslenThemeTokens.semantic.hairlineBorder
                        )
                    ),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) ScienceEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF042419),
                checkedTrackColor = ScienceEmerald,
                checkedBorderColor = ScienceEmerald,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = AslenThemeTokens.semantic.hairlineBorderStrong
            )
        )
    }
}
