package com.aslen.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aslen.app.model.*
import com.aslen.app.ui.components.*
import com.aslen.app.ui.theme.AslenSpacing
import com.aslen.app.ui.theme.AslenThemeTokens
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
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Column {
                        Text(
                            text = result.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeProfile.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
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
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isSpeaking) "Durdur" else "Sesli Dinle"
                        )
                    }
                    IconButton(onClick = onSharePoster) {
                        Icon(Icons.Rounded.Share, contentDescription = "Poster Paylaş")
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
            AslenProfileSelector(
                selectedProfile = activeProfile,
                onSelect = onSelectProfile,
                contentPadding = PaddingValues(
                    horizontal = AslenSpacing.screenHorizontal,
                    vertical = AslenSpacing.sm
                ),
                modifier = Modifier.fillMaxWidth()
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AnimatedContent(
                targetState = activeProfile,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    ((slideInHorizontally(initialOffsetX = { it / 5 * dir }) + fadeIn())
                        togetherWith (slideOutHorizontally(targetOffsetX = { -it / 5 * dir }) + fadeOut()))
                },
                label = "result_profile_switch"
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
                        isSpeaking = isSpeaking,
                        onToggleSpeak = onToggleSpeak,
                        onSharePoster = onSharePoster,
                        onJumpDeepScience = { onSelectProfile(UserProfile.DEEP_SCIENCE) }
                    )
                    UserProfile.CHILD -> ChildResultContent(
                        result = result,
                        bitmap = bitmap,
                        isSpeaking = isSpeaking,
                        onToggleSpeak = onToggleSpeak
                    )
                    UserProfile.DEEP_SCIENCE -> DeepScienceResultContent(
                        result = result,
                        bitmap = bitmap,
                        onSharePoster = onSharePoster
                    )
                }
            }
        }
    }
}

/** 1) 60+ BÜYÜK YAZI: Yüksek kontrast, dev butonlar, jargonsuz net özet. */
@Composable
private fun ElderResultContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onSharePoster: () -> Unit
) {
    val summary = result.profileAdaptiveSummary[UserProfile.ELDER_60.name] ?: result.oneLineSummary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(AslenSpacing.screenHorizontal, AslenSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.lg)
    ) {
        item {
            Button(
                onClick = onToggleSpeak,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (isSpeaking) "Okumayı Durdur" else "Yavaş & Net Sesli Dinle",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .clip(MaterialTheme.shapes.large)
                )
            }
        }

        item {
            AslenSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(AslenSpacing.xl)
            ) {
                Text(
                    text = "Kısa ve Net Özet",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (result.solution.steps.isNotEmpty()) {
            item {
                AslenSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentPadding = PaddingValues(AslenSpacing.xl)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Ne Yapmalısınız?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        result.solution.steps.forEachIndexed { idx, step ->
                            AslenStepRow(number = idx + 1, text = step, large = true)
                        }
                        if (result.solution.avoidMistake.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Dikkat: ${result.solution.avoidMistake}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        item {
            AslenVerdictCard(
                verdict = result.mythCheck.verdict,
                claim = result.mythCheck.claim,
                explanation = result.mythCheck.explanation,
                sources = result.mythCheck.sources,
                large = true
            )
        }

        item {
            OutlinedButton(
                onClick = onSharePoster,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Aileyle Poster Olarak Paylaş", style = MaterialTheme.typography.titleSmall)
            }
        }

        item { Spacer(Modifier.height(AslenSpacing.bottomClearance)) }
    }
}

/** 2) 20 SN HIZLI ÖZET: Etkileşimli pinli fotoğraf, tek bakışta karar & 3 aksiyon. */
@Composable
private fun Quick20sResultContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onSharePoster: () -> Unit,
    onJumpDeepScience: () -> Unit
) {
    val summary = result.profileAdaptiveSummary[UserProfile.QUICK_20S.name] ?: result.oneLineSummary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(AslenSpacing.screenHorizontal, AslenSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.lg)
    ) {
        if (bitmap != null) {
            item {
                AslenPinnedPhoto(bitmap = bitmap, pins = result.vision.pins)
            }
        }

        item {
            AslenSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(AslenSpacing.xl)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "20 Saniyede Sonuç",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        AslenVerdictBadge(verdict = result.mythCheck.verdict, compact = true)
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onToggleSpeak,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSpeaking) "Durdur" else "Dinle (1.15x)")
                        }
                        FilledTonalButton(
                            onClick = onSharePoster,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Poster")
                        }
                    }
                }
            }
        }

        if (result.solution.steps.isNotEmpty()) {
            item {
                AslenSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentPadding = PaddingValues(AslenSpacing.xl)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3 Pratik Adım",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = result.solution.urgency,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        result.solution.steps.forEachIndexed { idx, step ->
                            AslenStepRow(number = idx + 1, text = step)
                        }
                        if (result.solution.avoidMistake.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Kaçınılacak hata: ${result.solution.avoidMistake}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AslenSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = AslenThemeTokens.semantic.kaggleContainer,
                onClick = onJumpDeepScience
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Veri ne diyor? (Derin Bilim)",
                            style = MaterialTheme.typography.titleSmall,
                            color = AslenThemeTokens.semantic.onKaggleContainer
                        )
                        Text(
                            text = "Kaggle dağılım grafiğini, kaynakları ve bilimsel mekanizmayı aç",
                            style = MaterialTheme.typography.bodySmall,
                            color = AslenThemeTokens.semantic.onKaggleContainer
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.NorthEast,
                        contentDescription = null,
                        tint = AslenThemeTokens.semantic.onKaggleContainer
                    )
                }
            }
        }

        item { Spacer(Modifier.height(AslenSpacing.bottomClearance)) }
    }
}

/** 3) ÇOCUKLAR İÇİN: Hikâyeli sıcak anlatım ve "Ya Olmasaydı?" kartları. */
@Composable
private fun ChildResultContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit
) {
    val story = result.profileAdaptiveSummary[UserProfile.CHILD.name] ?: result.oneLineSummary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(AslenSpacing.screenHorizontal, AslenSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(AslenSpacing.lg)
    ) {
        if (bitmap != null) {
            item {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = result.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .clip(MaterialTheme.shapes.large)
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(AslenSpacing.xl),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Bunun Hikâyesi Ne?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = story,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Button(
                        onClick = onToggleSpeak,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isSpeaking) "Durdur" else "Bana Sesli Anlat!")
                    }
                }
            }
        }

        item {
            AslenSectionHeader(title = "Meraklı Sorular")
        }

        items(result.questions) { q ->
            AslenSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = q.question,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = q.shortAnswer30s,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (q.whatIfNot.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Ya olmasaydı? ${q.whatIfNot}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(AslenSpacing.bottomClearance)) }
    }
}

/** 4) DERİN BİLİM: Native Compose Histogram + isteğe bağlı 3D görünüm + 4 aşamalı yol haritası + SQL/Pandas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeepScienceResultContent(
    result: AnalysisResult,
    bitmap: Bitmap?,
    onSharePoster: () -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    var show3D by remember { mutableStateOf(false) }
    val subTabs = listOf("Veri & Kaggle", "Mekanizma", "ML Kit & Hurafe")

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = subTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            subTabs.forEachIndexed { idx, label ->
                Tab(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AslenSpacing.screenHorizontal, AslenSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AslenSpacing.lg)
        ) {
            when (subTab) {
                0 -> {
                    result.kaggleInsight?.let { insight ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = insight.projectTitle.ifBlank { "${insight.domain} Veri Bilimi Projesi" },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = insight.interpretation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Native Compose Histogram Card + Optional 3D WebGL Toggle
                        item {
                            AslenSurfaceCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentPadding = PaddingValues(AslenSpacing.lg)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        AslenPercentileGauge(percentile = insight.percentile)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = insight.metricName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${insight.slug} · ${insight.recordCount} kayıt",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AslenThemeTokens.semantic.kaggle
                                            )
                                            Text(
                                                text = "Ölçülen: ${insight.observedValue} ${insight.unit}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    AslenHistogramChart(insight = insight)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val enc = URLEncoder.encode(result.title.take(35), "UTF-8")
                                        Button(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(insight.url)))
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Text("Veri Seti", maxLines = 1)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.kaggle.com/search?q=$enc+in%3Anotebooks"))
                                                    )
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Text("Notebooks", maxLines = 1)
                                        }
                                    }

                                    TextButton(
                                        onClick = { show3D = !show3D },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(
                                            imageVector = if (show3D) Icons.Rounded.BarChart else Icons.Rounded.ViewInAr,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (show3D) "3D Görünümü Gizle" else "Etkileşimli 3D Grafik Aç")
                                    }

                                    AnimatedVisibility(visible = show3D) {
                                        com.aslen.app.ui.components.ThreeDDataCanvas(insight = insight)
                                    }
                                }
                            }
                        }

                        if (insight.projectRoadmap.isNotEmpty()) {
                            item {
                                var doneSteps by remember(result.id) { mutableStateOf(setOf(0)) }
                                val pct = (doneSteps.size * 100) / insight.projectRoadmap.size.coerceAtLeast(1)
                                AslenSurfaceCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "4 Aşamalı Veri Bilimi Yol Haritası",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "%$pct",
                                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { pct / 100f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                        )
                                        insight.projectRoadmap.forEachIndexed { idx, step ->
                                            val checked = doneSteps.contains(idx)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(MaterialTheme.shapes.small)
                                                    .clickable { doneSteps = if (checked) doneSteps - idx else doneSteps + idx }
                                                    .padding(vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Surface(
                                                    modifier = Modifier.size(26.dp),
                                                    shape = CircleShape,
                                                    color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        if (checked) {
                                                            Icon(
                                                                Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        } else {
                                                            Text(
                                                                "${idx + 1}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(step.phase, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                                    Text(step.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                                    Text(step.action, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text("Yöntem: ${step.toolOrMethod}", style = MaterialTheme.typography.labelSmall, color = AslenThemeTokens.semantic.kaggle)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (insight.kaggleQueries.isNotEmpty()) {
                            item {
                                AslenSectionHeader(title = "Kaggle Sorgu Örnekleri")
                            }
                            items(insight.kaggleQueries) { qEx ->
                                var copied by remember { mutableStateOf(false) }
                                AslenSurfaceCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Code,
                                                    contentDescription = null,
                                                    tint = AslenThemeTokens.semantic.kaggle,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    qEx.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            TextButton(onClick = {
                                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cb.setPrimaryClip(ClipData.newPlainText("aslen_query", qEx.codeSnippet))
                                                copied = true
                                            }) {
                                                Text(if (copied) "Kopyalandı ✓" else "Kopyala")
                                            }
                                        }
                                        Text(qEx.howItIsQueried, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = MaterialTheme.shapes.small,
                                            color = AslenThemeTokens.semantic.codeSurface
                                        ) {
                                            Text(
                                                text = qEx.codeSnippet,
                                                color = AslenThemeTokens.semantic.onCodeSurface,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                lineHeight = 18.sp,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(qEx.kaggleSearchUrl))) }
                                            }
                                        ) {
                                            Text("Kaggle'da incele (${qEx.datasetSlug})")
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }

                        if (insight.mlCards.isNotEmpty()) {
                            item {
                                AslenSectionHeader(title = "Sorulardan ML Problemine")
                            }
                            items(insight.mlCards) { card ->
                                AslenSurfaceCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(card.question, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            "${card.taskType} · Hedef: ${card.target}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AslenThemeTokens.semantic.kaggle
                                        )
                                        Text(
                                            "Özellikler: ${card.features.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Model: ${card.suggestedModel} · Metrik: ${card.evaluationMetric}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        val deepSummary = result.profileAdaptiveSummary[UserProfile.DEEP_SCIENCE.name] ?: result.oneLineSummary
                        AslenSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Bilimsel Mekanizma",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = deepSummary,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    items(result.questions) { q -> QuestionDepthCard(q) }
                }

                2 -> {
                    if (bitmap != null) {
                        item { AslenPinnedPhoto(bitmap = bitmap, pins = result.vision.pins) }
                    }
                    item {
                        AslenSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Cihaz İçi ML Kit Ölçümleri",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = result.vision.colorNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (result.vision.labels.isNotEmpty()) {
                                    Text(
                                        text = "Etiketler: ${result.vision.labels.joinToString(" · ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (result.vision.ocrText.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        Text(
                                            text = result.vision.ocrText.take(300),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        AslenVerdictCard(
                            verdict = result.mythCheck.verdict,
                            claim = result.mythCheck.claim,
                            explanation = result.mythCheck.explanation,
                            sources = result.mythCheck.sources
                        )
                    }
                    item {
                        Button(
                            onClick = onSharePoster,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("1080×1350 Bilimsel Poster Paylaş")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(AslenSpacing.bottomClearance)) }
        }
    }
}

@Composable
private fun QuestionDepthCard(q: QuestionItem) {
    var depth by remember { mutableIntStateOf(0) }

    AslenSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = q.question,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("30 sn", "Biraz aç", "Derine in").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = depth == idx,
                        onClick = { depth = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
            val answer = when (depth) {
                0 -> q.shortAnswer30s
                1 -> q.mediumAnswer
                else -> q.deepAnswer
            }
            Text(
                text = answer,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (q.whatIfNot.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Ya olmasaydı? ${q.whatIfNot}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            if (q.sources.isNotEmpty()) {
                Text(
                    text = "Kaynak: ${q.sources.joinToString(" · ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
