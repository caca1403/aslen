package com.aslen.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.model.*
import com.aslen.app.ui.components.GlassCard
import com.aslen.app.ui.components.ThreeDDataCanvas
import com.aslen.app.ui.theme.AslenColors
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    result: AnalysisResult,
    bitmap: Bitmap?,
    activeProfile: UserProfile,
    isSpeaking: Boolean,
    onBack: () -> Unit,
    onSelectProfile: (UserProfile) -> Unit,
    onToggleSpeak: () -> Unit,
    onSharePoster: () -> Unit
) {
    val isDark = activeProfile != UserProfile.ELDER_60 && MaterialTheme.colorScheme.background.red < 0.2f

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column {
                        Text(result.title, maxLines = 1, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(activeProfile.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleSpeak) {
                        Icon(
                            if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Sesli Dinle"
                        )
                    }
                    IconButton(onClick = onSharePoster) {
                        Icon(Icons.Rounded.Share, contentDescription = "PNG Poster Paylaş")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Yaş / Profil Değiştirici (Her profil tamamen farklı ekran açar!)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(UserProfile.entries) { prof ->
                    val active = activeProfile == prof
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (active) AslenColors.EmeraldGlow
                                else if (isDark) Color.White.copy(alpha = 0.08f)
                                else Color.White.copy(alpha = 0.9f)
                            )
                            .border(
                                1.dp,
                                if (active) Color(0xFF6AE2C0) else Color.White.copy(alpha = if (isDark) 0.16f else 0.35f),
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectProfile(prof) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = prof.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color(0xFF051C15) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // 4 PROFİL = 4 TAMAMEN AYRI EKRAN & CEVAP YAPISI
            AnimatedContent(
                targetState = activeProfile,
                transitionSpec = {
                    // Profil değişimi: aynı sonuç, yeni anlatım — yana kayarak geçer
                    val yon = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    ((slideInHorizontally(initialOffsetX = { it / 4 * yon }) + fadeIn())
                        togetherWith (slideOutHorizontally(targetOffsetX = { -it / 4 * yon }) + fadeOut()))
                },
                label = "profile_screen_switch",
                modifier = Modifier.weight(1f)
            ) { profile ->
                when (profile) {
                    UserProfile.ELDER_60 -> ElderResultContent(
                        result = result,
                        bitmap = bitmap,
                        isSpeaking = isSpeaking,
                        onToggleSpeak = onToggleSpeak,
                        onSharePoster = onSharePoster
                    )
                    UserProfile.QUICK_20S -> Quick20sResultContent(
                        result = result,
                        bitmap = bitmap,
                        isDark = isDark,
                        isSpeaking = isSpeaking,
                        onToggleSpeak = onToggleSpeak,
                        onSharePoster = onSharePoster,
                        onJumpDeepScience = { onSelectProfile(UserProfile.DEEP_SCIENCE) }
                    )
                    UserProfile.CHILD -> ChildResultContent(
                        result = result,
                        bitmap = bitmap,
                        isDark = isDark,
                        isSpeaking = isSpeaking,
                        onToggleSpeak = onToggleSpeak
                    )
                    UserProfile.DEEP_SCIENCE -> DeepScienceResultContent(
                        result = result,
                        bitmap = bitmap,
                        isDark = isDark,
                        onSharePoster = onSharePoster
                    )
                }
            }
        }
    }
}

/**
 * 1) 60+ BÜYÜK & SADE EKRANI:
 * Sıfır sekme karmaşası, sıfır kod/jargon. Kocaman Sesli Oku butonu, dev punto, 3 net adım ve büyük Doğru/Yanlış kartı.
 */
@Composable
private fun ElderResultContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onSharePoster: () -> Unit
) {
    val summary = result.profileAdaptiveSummary[UserProfile.ELDER_60.name] ?: result.oneLineSummary
    val verdictColor = verdictColorFor(result.mythCheck.verdict)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Kocaman Sesli Dinle Butonu
        item {
            Button(
                onClick = onToggleSpeak,
                modifier = Modifier.fillMaxWidth().height(68.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AslenColors.Emerald,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    if (isSpeaking) "Okumayı Durdur" else "Yavaş & Net Sesli Dinle",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (bitmap != null) {
            item {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = result.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(20.dp))
                )
            }
        }

        item {
            GlassCard(isDark = false, cornerRadius = 22.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kısa ve Net Özet", style = MaterialTheme.typography.headlineSmall, color = AslenColors.Emerald)
                    Text(summary, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        item {
            GlassCard(isDark = false, cornerRadius = 22.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Ne Yapmalısınız?", style = MaterialTheme.typography.headlineSmall, color = AslenColors.Ink)
                    result.solution.steps.forEachIndexed { idx, step ->
                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                    if (result.solution.avoidMistake.isNotBlank()) {
                        HorizontalDivider()
                        Text(
                            "Dikkat: ${result.solution.avoidMistake}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AslenColors.Amber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = verdictColor.copy(alpha = 0.12f),
                border = androidx.compose.foundation.BorderStroke(2.dp, verdictColor)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Doğru mu, Hurafe mi? · ${result.mythCheck.verdict.label}", style = MaterialTheme.typography.titleMedium, color = verdictColor, fontWeight = FontWeight.Bold)
                    Text(result.mythCheck.explanation, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSharePoster,
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Aileyle Poster Olarak Paylaş", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * 2) 20 SN HIZLI ÇALIŞAN EKRANI:
 * Tek bakışta Karar Kartı: Önce Sonuç -> 3 Aksiyon -> Kaçınılacak Hata -> Hurafe Damgası + Derin Bilim'e tek tık geçiş.
 */
@Composable
private fun Quick20sResultContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    isDark: Boolean,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onSharePoster: () -> Unit,
    onJumpDeepScience: () -> Unit
) {
    val summary = result.profileAdaptiveSummary[UserProfile.QUICK_20S.name] ?: result.oneLineSummary
    val verdictColor = verdictColorFor(result.mythCheck.verdict)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (bitmap != null) {
            item {
                PinnedPhotoBox(bitmap = bitmap, pins = result.vision.pins)
            }
        }

        // 20 sn Karar Özeti
        item {
            GlassCard(isDark = isDark, cornerRadius = 22.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("20 Saniyede Sonuç", style = MaterialTheme.typography.titleMedium, color = AslenColors.EmeraldGlow, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(verdictColor.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(result.mythCheck.verdict.label, style = MaterialTheme.typography.labelSmall, color = verdictColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(summary, style = MaterialTheme.typography.bodyLarge)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onToggleSpeak,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AslenColors.EmeraldGlow, contentColor = Color(0xFF051C15))
                        ) {
                            Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSpeaking) "Durdur" else "1.15x Dinle", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onSharePoster,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Poster")
                        }
                    }
                }
            }
        }

        // 3 Pratik Adım + Tek Hata
        item {
            GlassCard(isDark = isDark, cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3 Pratik Aksiyon · Aciliyet: ${result.solution.urgency}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    result.solution.steps.forEachIndexed { idx, step ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier.size(24.dp).clip(CircleShape).background(AslenColors.EmeraldGlow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${idx + 1}", color = Color(0xFF051C15), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                    if (result.solution.avoidMistake.isNotBlank()) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        Text(
                            "Kaçınılacak Hata: ${result.solution.avoidMistake}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AslenColors.AmberGlow,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Merak edene tek tık 3D Veri Bilimi Stüdyosu köprüsü
        item {
            GlassCard(isDark = isDark, cornerRadius = 18.dp, modifier = Modifier.clickable { onJumpDeepScience() }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daha ayrıntılı bakmak ister misin?", style = MaterialTheme.typography.titleSmall, color = AslenColors.KaggleBlue, fontWeight = FontWeight.Bold)
                        Text(
                            "Verilerin grafiğini ve işin nedenini açar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = AslenColors.KaggleBlue)
                }
            }
        }
    }
}

/**
 * 3) ÇOCUĞA ANLAT EKRANI (10 YAŞ):
 * Sıcak, hikâyeli anlatım, "Biliyor musun?" ve "Ya Olmasaydı?" keşif kartları — sıfır sıkıcı akademik jargon!
 */
@Composable
private fun ChildResultContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    isDark: Boolean,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit
) {
    val story = result.profileAdaptiveSummary[UserProfile.CHILD.name] ?: result.oneLineSummary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (bitmap != null) {
            item {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = result.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(10.dp))
                )
            }
        }

        item {
            GlassCard(isDark = isDark, cornerRadius = 24.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Bunun Hikâyesi Ne?", style = MaterialTheme.typography.headlineSmall, color = AslenColors.AmberGlow)
                    Text(story, style = MaterialTheme.typography.bodyLarge)
                    Button(
                        onClick = onToggleSpeak,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AslenColors.AmberGlow, contentColor = Color(0xFF1F0E02))
                    ) {
                        Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isSpeaking) "Durdur" else "Bana Sesli Anlat!", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text("Meraklı Sorular & Ya Olmasaydı?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(result.questions) { q ->
            GlassCard(isDark = isDark, cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(q.question, style = MaterialTheme.typography.titleSmall, color = AslenColors.EmeraldGlow, fontWeight = FontWeight.Bold)
                    Text(q.shortAnswer30s, style = MaterialTheme.typography.bodyLarge)
                    if (q.whatIfNot.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AslenColors.AmberGlow.copy(alpha = 0.14f))
                                .padding(12.dp)
                        ) {
                            Text("Ya Olmasaydı? ${q.whatIfNot}", style = MaterialTheme.typography.bodyMedium, color = AslenColors.AmberGlow)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4) DERİN BİLİM & 3D KAGGLE VERİ BİLİMİ STÜDYOSU (Üniversite / Veri Bilimi / Jüri):
 * Tam 3 Modlu Three.js 3D Veri Uzayı + 4 Aşamalı İşaretlenebilir DS Yol Haritası + Kopyalanabilir Kaggle Pandas/SQL + 3x3 Derinlik + ML Kit Ölçümleri.
 */
@Composable
private fun DeepScienceResultContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    isDark: Boolean,
    onSharePoster: () -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("3D Veri Bilimi", "Mekanizma & Neden", "ML Kit & Hurafe")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subTabs.withIndex().toList()) { (idx, label) ->
                    val active = subTab == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) Color(0xFF0EA5E9) else Color.White.copy(alpha = 0.08f))
                            .clickable { subTab = idx }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color(0xFF041824) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        when (subTab) {
            0 -> {
                result.kaggleInsight?.let { insight ->
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(insight.projectTitle.ifBlank { "${insight.domain} Veri Bilimi Projesi" }, style = MaterialTheme.typography.headlineSmall)
                            Text(insight.interpretation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // 3 Modlu Gerçek Three.js 3D Stüdyo (Dağılım / Kümeleme / SHAP)
                    item {
                        ThreeDDataCanvas(insight = insight)
                    }

                    // Persentil Yay + Doğrudan Kaggle Datasets & Notebooks
                    item {
                        GlassCard(isDark = isDark, cornerRadius = 20.dp) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    PercentileArcGauge(percentile = insight.percentile)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(insight.metricName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${insight.slug} · ${insight.recordCount} kayıt", style = MaterialTheme.typography.bodySmall, color = AslenColors.KaggleBlue)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val enc = URLEncoder.encode(result.title.take(35), "UTF-8")
                                    Button(
                                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(insight.url))) } },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Veri Setini Aç", style = MaterialTheme.typography.labelMedium)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.kaggle.com/search?q=$enc+in%3Anotebooks")))
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Notebook Ara", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    // İşaretlenebilir 4 Aşamalı Veri Bilimi Proje İlerleme Yönü
                    if (insight.projectRoadmap.isNotEmpty()) {
                        item {
                            var doneSteps by remember(result.id) { mutableStateOf(setOf(0)) }
                            val pct = (doneSteps.size * 100) / insight.projectRoadmap.size.coerceAtLeast(1)
                            GlassCard(isDark = isDark, cornerRadius = 20.dp) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Proje İlerleme Yönü (4 Aşama)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("%$pct", style = MaterialTheme.typography.labelLarge, color = AslenColors.EmeraldGlow)
                                    }
                                    LinearProgressIndicator(
                                        progress = { pct / 100f },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)),
                                        color = AslenColors.EmeraldGlow
                                    )
                                    insight.projectRoadmap.forEachIndexed { idx, step ->
                                        val checked = doneSteps.contains(idx)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { doneSteps = if (checked) doneSteps - idx else doneSteps + idx }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(if (checked) AslenColors.EmeraldGlow else Color.White.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    if (checked) "✓" else "${idx + 1}",
                                                    color = if (checked) Color(0xFF051C15) else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(step.phase, style = MaterialTheme.typography.labelSmall, color = AslenColors.AmberGlow)
                                                Text(step.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(step.action, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("Yöntem: ${step.toolOrMethod}", style = MaterialTheme.typography.labelSmall, color = AslenColors.KaggleBlue)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Kopyalanabilir Kaggle Pandas/SQL Sorguları
                    if (insight.kaggleQueries.isNotEmpty()) {
                        item { Text("Kaggle'da Benzer Sorular Nasıl Sorgulanıyor?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(insight.kaggleQueries) { qEx ->
                            var copied by remember { mutableStateOf(false) }
                            GlassCard(isDark = isDark, cornerRadius = 18.dp) {
                                Column(modifier = Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.Code, contentDescription = null, tint = AslenColors.KaggleBlue, modifier = Modifier.size(18.dp))
                                            Text(qEx.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        TextButton(onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("aslen_query", qEx.codeSnippet))
                                            copied = true
                                        }) {
                                            Text(if (copied) "Kopyalandı ✓" else "Kopyala", style = MaterialTheme.typography.labelSmall, color = AslenColors.EmeraldGlow)
                                        }
                                    }
                                    Text(qEx.howItIsQueried, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Box(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF05080D)).padding(12.dp)
                                    ) {
                                        Text(qEx.codeSnippet, color = Color(0xFFD8F7EE), fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp)
                                    }
                                    TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(qEx.kaggleSearchUrl))) } }) {
                                        Text("Kaggle'da incele (${qEx.datasetSlug})", color = AslenColors.KaggleBlue)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = AslenColors.KaggleBlue, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }

                    // ML Problem Kartları
                    if (insight.mlCards.isNotEmpty()) {
                        item { Text("Sorulardan Makine Öğrenmesi Problemine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(insight.mlCards) { card ->
                            GlassCard(isDark = isDark, cornerRadius = 16.dp) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(card.question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text("${card.taskType} · Hedef: ${card.target}", style = MaterialTheme.typography.bodySmall, color = AslenColors.KaggleBlue)
                                    Text("Özellikler: ${card.features.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Model: ${card.suggestedModel} · Metrik: ${card.evaluationMetric}", style = MaterialTheme.typography.bodySmall, color = AslenColors.EmeraldGlow)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    val deepSummary = result.profileAdaptiveSummary[UserProfile.DEEP_SCIENCE.name] ?: result.oneLineSummary
                    GlassCard(isDark = isDark, cornerRadius = 20.dp) {
                        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bilimsel Mekanizma", style = MaterialTheme.typography.titleMedium, color = AslenColors.EmeraldGlow, fontWeight = FontWeight.Bold)
                            Text(deepSummary, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                items(result.questions) { q -> QuestionDepthCard(q) }
            }

            2 -> {
                if (bitmap != null) {
                    item { PinnedPhotoBox(bitmap = bitmap, pins = result.vision.pins) }
                }
                item {
                    GlassCard(isDark = isDark, cornerRadius = 20.dp) {
                        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Cihaz İçi ML Kit & Doğrulama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(result.vision.colorNote, style = MaterialTheme.typography.bodyMedium)
                            if (result.vision.labels.isNotEmpty()) {
                                Text("Etiketler: ${result.vision.labels.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall, color = AslenColors.EmeraldGlow)
                            }
                            if (result.vision.ocrText.isNotBlank()) {
                                Text("OCR Metin: ${result.vision.ocrText.take(300)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            val vc = verdictColorFor(result.mythCheck.verdict)
                            Text("Hurafe Denetimi: ${result.mythCheck.verdict.label}", style = MaterialTheme.typography.titleSmall, color = vc, fontWeight = FontWeight.Bold)
                            Text(result.mythCheck.explanation, style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = onSharePoster, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("1080×1350 Bilimsel Poster Paylaş")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinnedPhotoBox(bitmap: Bitmap, pins: List<DetectedPin>) {
    var selectedPin by remember { mutableStateOf(pins.firstOrNull()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().height(235.dp).clip(RoundedCornerShape(20.dp))
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            pins.forEach { pin ->
                val xOff = maxWidth * pin.normX - 16.dp
                val yOff = maxHeight * pin.normY - 16.dp
                val isSel = selectedPin?.id == pin.id
                Box(
                    modifier = Modifier
                        .offset(
                            x = xOff.coerceIn(4.dp, maxWidth - 36.dp),
                            y = yOff.coerceIn(4.dp, maxHeight - 36.dp)
                        )
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isSel) AslenColors.EmeraldGlow else AslenColors.AmberGlow)
                        .clickable { selectedPin = pin },
                    contentAlignment = Alignment.Center
                ) {
                    Text("${pin.id}", color = Color(0xFF051C15), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        selectedPin?.let { pin ->
            Text("Pin #${pin.id} · ${pin.label} — ${pin.detail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun verdictColorFor(v: MythVerdict): Color = when (v) {
    MythVerdict.TRUE -> AslenColors.VerifyTrue
    MythVerdict.PARTIAL -> AslenColors.VerifyPartial
    MythVerdict.MYTH -> AslenColors.VerifyMyth
    MythVerdict.INFO -> AslenColors.KaggleBlue
}

@Composable
private fun PercentileArcGauge(percentile: Int) {
    Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            val pad = 6.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
            drawArc(
                color = Color(0xFF233042),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = stroke
            )
            drawArc(
                color = if (percentile >= 70) AslenColors.AmberGlow else AslenColors.EmeraldGlow,
                startAngle = 140f,
                sweepAngle = 260f * (percentile / 100f).coerceIn(0.05f, 1f),
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("%$percentile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Persentil", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
        }
    }
}

@Composable
private fun QuestionDepthCard(q: QuestionItem) {
    var depth by remember { mutableIntStateOf(0) }
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f

    GlassCard(isDark = isDark, cornerRadius = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(q.question, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("30 sn", "Biraz daha aç", "Derine in").forEachIndexed { idx, label ->
                    FilterChip(selected = depth == idx, onClick = { depth = idx }, label = { Text(label) })
                }
            }
            val answer = when (depth) {
                0 -> q.shortAnswer30s
                1 -> q.mediumAnswer
                else -> q.deepAnswer
            }
            Text(answer, style = MaterialTheme.typography.bodyLarge)
            if (q.whatIfNot.isNotBlank()) {
                Text("Ya Olmasaydı?: ${q.whatIfNot}", style = MaterialTheme.typography.bodyMedium, color = AslenColors.EmeraldGlow)
            }
            if (q.sources.isNotEmpty()) {
                Text("Kaynak: ${q.sources.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
