package com.aslen.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.PlayCircleOutline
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.BuildConfig
import com.aslen.app.R
import com.aslen.app.model.AppSettings
import com.aslen.app.model.DEFAULT_GEMINI_MODEL
import com.aslen.app.model.GEMINI_MODEL_PRESETS
import com.aslen.app.model.UserProfile
import com.aslen.app.model.normalizeGeminiModel
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.ProfilePillSelector
import com.aslen.app.ui.components.pressScaleHaptic
import com.aslen.app.ui.components.tubikScrollReveal
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TubikCoral
import com.aslen.app.ui.theme.TubikIceBlue
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    profile: UserProfile,
    onSave: (AppSettings) -> Unit,
    onReplayOnboarding: () -> Unit = {}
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
        hasWorker && hasApiKey -> "Worker & API hazır"
        hasWorker -> "Worker bağlı"
        hasApiKey -> "API anahtarı hazır"
        hasEmbeddedKey -> "Derleme anahtarı aktif"
        else -> "Yerel yedek mod"
    }
    val statusBg = if (isLiveConnected) TubikSage else TubikYellow

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ObsidianBg,
        unfocusedContainerColor = ObsidianBg,
        focusedBorderColor = TubikIceBlue,
        unfocusedBorderColor = HairlineBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = TubikIceBlue,
        unfocusedLabelColor = TextSecondary,
        focusedPlaceholderColor = TextSecondary,
        unfocusedPlaceholderColor = TextSecondary,
        cursorColor = TubikIceBlue
    )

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
        // Bold uppercase "AYARLAR" header
        item(key = "settings_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(0),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "AYARLAR",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "Aktif profil: ${profile.title} · Tüm ayarlar her profilde yerel olarak düzenlenir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Section 1 — Gemini API Key, Cloudflare Worker URL, and Gemini Model ALWAYS VISIBLE on EVERY profile
        item(key = "settings_ai_connection") {
            SettingsCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(1),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GEMINI API & WORKER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = statusBg
                    ) {
                        AnimatedContent(
                            targetState = statusText,
                            transitionSpec = {
                                fadeIn(spring(dampingRatio = Spring.DampingRatioNoBouncy)) togetherWith
                                    fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                            },
                            label = "connection_status"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = TubikInk,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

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
                            tint = TubikYellow,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showApiKey) "Anahtarı gizle" else "Anahtarı göster",
                                tint = TextSecondary,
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
                            tint = TubikIceBlue,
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
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GEMINI_MODEL_PRESETS, key = { it }) { preset ->
                        val isSelected = model.trim() == preset
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScaleHaptic { model = preset },
                            shape = CircleShape,
                            color = if (isSelected) TubikYellow else SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) TubikYellow else HairlineBorder
                            )
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) TubikInk else TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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
                    placeholder = { Text(DEFAULT_GEMINI_MODEL) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = TubikCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors
                )

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sesli okuma: gemini-3.8-flash-tts · Yedek: gemini-3.8-flash-lite-tts",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.85f)
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Anahtarlar yalnızca bu cihazda saklanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Crisp pure white "Kaydet" CTA
                AslenPrimaryButton(
                    text = "Kaydet",
                    icon = Icons.Rounded.Check,
                    fullWidth = true,
                    onClick = {
                        onSave(
                            settings.copy(
                                geminiApiKey = apiKey.trim(),
                                workerUrl = workerUrl.trim(),
                                geminiModel = normalizeGeminiModel(model),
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
            SettingsCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(2),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(vertical = 18.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                    Text(
                        text = "DENEYİM & SES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Varsayılan Profil",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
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
                    color = HairlineBorder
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
                    color = HairlineBorder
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

        // Subtle "Uygulama Tanıtımını Tekrar Gör" button
        item(key = "settings_replay_onboarding") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tubikScrollReveal(3)
                    .clip(RoundedCornerShape(18.dp))
                    .pressScaleHaptic(onClick = onReplayOnboarding),
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleOutline,
                        contentDescription = null,
                        tint = TubikIceBlue,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "Uygulama Tanıtımını Tekrar Gör",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }
        }

        // Footer with Aslen Brand Logo Mark
        item(key = "settings_footer") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_aslen_logo_mark),
                    contentDescription = "Aslen logosu",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Text(
                    text = "Aslen v${BuildConfig.VERSION_NAME} · Yerel-Öncelikli",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = SurfaceCard.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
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
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (checked) TubikSage.copy(alpha = 0.22f) else SurfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (checked) TubikSage.copy(alpha = 0.75f) else HairlineBorder,
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) TubikSage else TextSecondary,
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
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TubikInk,
                checkedTrackColor = TubikSage,
                checkedBorderColor = TubikSage,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedBorderColor = HairlineBorderStrong
            )
        )
    }
}
