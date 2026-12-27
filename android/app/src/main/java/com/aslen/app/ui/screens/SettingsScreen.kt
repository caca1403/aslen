package com.aslen.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aslen.app.BuildConfig
import com.aslen.app.model.AppSettings
import com.aslen.app.model.GeminiApiKey
import com.aslen.app.model.UserProfile
import com.aslen.app.model.isValidGeminiModelName
import com.aslen.app.model.normalizeGeminiModel
import com.aslen.app.ui.components.AslenPrimaryButton
import com.aslen.app.ui.components.AslenSecondaryButton
import com.aslen.app.ui.components.GeminiConnectionFields
import com.aslen.app.ui.components.ProfilePillSelector
import com.aslen.app.ui.components.TubikAtmosphericBackdrop
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
import com.aslen.app.ui.theme.SurfaceCard
import com.aslen.app.ui.theme.SurfaceElevated
import com.aslen.app.ui.theme.TextPrimary
import com.aslen.app.ui.theme.TextSecondary
import com.aslen.app.ui.theme.TubikInk
import com.aslen.app.ui.theme.TubikSage
import com.aslen.app.ui.theme.TubikYellow

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSaveConnection: (AppSettings) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onDefaultProfileChange: (UserProfile) -> Unit,
    onReplayOnboarding: () -> Unit
) {
    var apiKey by rememberSaveable(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var workerUrl by rememberSaveable(settings.workerUrl) { mutableStateOf(settings.workerUrl) }
    var model by rememberSaveable(settings.geminiModel) { mutableStateOf(settings.geminiModel) }

    val hasBuildConfigRemote = GeminiApiKey.isValid(BuildConfig.GEMINI_API_KEY) || BuildConfig.WORKER_URL.isNotBlank()
    val savedConnected = settings.hasRemoteEngine(BuildConfig.GEMINI_API_KEY, BuildConfig.WORKER_URL)
    val isDirty = GeminiApiKey.normalize(apiKey) != GeminiApiKey.normalize(settings.geminiApiKey) ||
        workerUrl.trim() != settings.workerUrl.trim() ||
        model.trim() != settings.geminiModel.trim()

    val validConnection = (workerUrl.trim().isEmpty() || workerUrl.trim().startsWith("https://", ignoreCase = true)) &&
        (model.trim().isEmpty() || isValidGeminiModelName(model.trim()))

    val commitConnection = {
        if (validConnection) {
            onSaveConnection(
                settings.copy(
                    geminiApiKey = GeminiApiKey.normalize(apiKey),
                    workerUrl = workerUrl.trim(),
                    geminiModel = normalizeGeminiModel(model)
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TubikAtmosphericBackdrop(accentColor = TubikSage)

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "TERCİHLER & MOTOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = TubikSage
                    )
                    Text(
                        text = "Ayarlar",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                }
            }

            // Connection Status Card (always reads SAVED settings + BuildConfig, never unsaved draft!)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, HairlineBorderStrong)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (savedConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (savedConnected) ScienceEmerald else TubikYellow,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (savedConnected) "Gemini Bağlantısı Aktif" else "Çevrimdışı Cihaz İçi Mod",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isDirty) "Kaydedilmemiş değişiklikler var" else if (hasBuildConfigRemote && settings.geminiApiKey.isBlank() && settings.workerUrl.isBlank()) "Yerleşik derleme ayarı kullanılıyor" else "Aktif model: ${settings.geminiModel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDirty) TubikYellow else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isDirty) {
                                Surface(shape = CircleShape, color = TubikYellow) {
                                    Text(
                                        text = "Taslak",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TubikInk,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = HairlineBorder)

                        GeminiConnectionFields(
                            apiKey = apiKey,
                            onApiKeyChange = { apiKey = it },
                            workerUrl = workerUrl,
                            onWorkerUrlChange = { workerUrl = it },
                            model = model,
                            onModelChange = { model = it },
                            onDone = commitConnection
                        )

                        AslenPrimaryButton(
                            text = if (isDirty) "Değişiklikleri Kaydet" else "Kaydet",
                            icon = Icons.Rounded.AutoAwesome,
                            enabled = validConnection,
                            onClick = commitConnection
                        )
                    }
                }
            }

            // Preferences Card (separate per-field callbacks so unsaved API drafts are never touched!)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, HairlineBorderStrong)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Varsayılan Anlatım Modu",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            ProfilePillSelector(
                                selectedProfile = settings.selectedProfile,
                                onSelect = onDefaultProfileChange
                            )
                        }

                        HorizontalDivider(color = HairlineBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Büyük Yazı'da Otomatik Oku",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Sonuç açıldığında özet otomatik seslendirilir",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = settings.autoSpeakElder,
                                onCheckedChange = onAutoSpeakChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = TubikInk,
                                    checkedTrackColor = TubikSage,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = SurfaceElevated
                                )
                            )
                        }

                        HorizontalDivider(color = HairlineBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = TubikSage,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Koyu Editoryal Stüdyo",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Tüm ekranlarda tek kontrastlı tema etkin",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            item {
                AslenSecondaryButton(
                    text = "Tanıtımı Tekrar Göster",
                    icon = Icons.Rounded.Replay,
                    onClick = onReplayOnboarding
                )
            }

            item {
                Text(
                    text = "Aslen v${BuildConfig.VERSION_NAME} · Canlı Kaggle API + Gemini Flash",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
