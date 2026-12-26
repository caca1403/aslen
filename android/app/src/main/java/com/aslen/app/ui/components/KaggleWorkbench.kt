package com.aslen.app.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aslen.app.data.KaggleReferenceEngine
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.QuestionKaggleLink
import com.aslen.app.ui.theme.HairlineBorder
import com.aslen.app.ui.theme.HairlineBorderStrong
import com.aslen.app.ui.theme.ObsidianBg
import com.aslen.app.ui.theme.ScienceEmerald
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
import kotlinx.coroutines.delay
import java.util.Locale

private val CodeCanvasBg = Color(0xFF111318)
private val CodeHeaderBg = Color(0xFF1A1D24)
private val CodeTextDefault = Color(0xFFE8ECF2)
private val CodeComment = Color(0xFF9CA3AF)
private val CodeLineNum = Color(0xFF8A92A3)
private val ConsoleCanvasBg = Color(0xFF0E1217)

private val PythonKeywords = setOf(
    "import", "from", "as", "def", "return", "for", "in", "if", "else", "elif",
    "with", "class", "True", "False", "None", "and", "or", "not", "try", "except",
    "finally", "lambda", "pass", "while", "break", "continue", "is", "yield",
    "async", "await", "raise", "assert", "del", "global", "nonlocal", "print"
)

/**
 * Live Kaggle AI Workbench — zero fake histograms, zero static 15-dataset pool,
 * strictly grounded in real live Kaggle API metadata verified on every analysis.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaggleWorkbenchSection(
    insight: KaggleInsight,
    onExportKaggleZip: () -> Unit,
    initialMlIndex: Int = 0,
    bitmap: Bitmap? = null,
    onMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val cardCount = insight.questionDatasets.size.coerceAtLeast(1).coerceAtMost(3)

    var selectedAngleIndex by remember(
        insight.slug,
        insight.datasetId,
        insight.downloadCount,
        insight.voteCount,
        initialMlIndex
    ) {
        mutableIntStateOf(initialMlIndex.coerceIn(0, cardCount - 1))
    }

    val openExternalUrl: (String) -> Unit = { rawUrl ->
        val safeUrl = rawUrl.trim().takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: KaggleReferenceEngine.buildSearchUrl(insight.domain)
        val ok = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.isSuccess
        if (!ok) {
            onMessage("Bağlantıyı açacak tarayıcı bulunamadı")
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Hero Dataset Card (Calm Sage Editorial surface)
        AnimatedContent(
            targetState = selectedAngleIndex,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
            },
            label = "kaggle_hero_switch"
        ) { angleIdx ->
            val link: QuestionKaggleLink? = insight.questionDatasets.getOrNull(angleIdx)
            val heroTitle = link?.datasetTitle?.ifBlank { insight.domain } ?: insight.domain
            val heroSlug = link?.datasetSlug?.ifBlank { insight.slug } ?: insight.slug
            val heroUrl = link?.datasetUrl?.ifBlank { insight.url } ?: insight.url
            val heroOverview = link?.datasetOverview?.ifBlank {
                insight.datasetOverview.ifBlank { insight.interpretation }
            } ?: insight.datasetOverview.ifBlank { insight.interpretation }
            val heroFiles = link?.files?.takeIf { it.isNotEmpty() } ?: insight.files
            val heroVerified = link?.isLiveVerified ?: insight.isLiveVerified
            val heroDownloads = link?.downloadCount ?: insight.downloadCount
            val heroVotes = link?.voteCount ?: insight.voteCount
            val heroKernels = link?.kernelCount ?: insight.kernelCount
            val heroUsability = link?.usabilityRating ?: insight.usabilityRating
            val heroBytes = link?.totalBytes ?: insight.totalBytes
            val heroLicense = link?.licenseName?.ifBlank { insight.licenseName } ?: insight.licenseName

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = TubikSage,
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (heroVerified) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "Canlı doğrulandı",
                                            tint = TubikInk,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = if (heroVerified) {
                                            "CANLI KAGGLE · 0${angleIdx + 1}"
                                        } else {
                                            "KAGGLE ARAMA · 0${angleIdx + 1}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = TubikInk.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = heroTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TubikInk,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (heroSlug.isNotBlank() && !heroSlug.startsWith("kaggle/search")) {
                                    Text(
                                        text = heroSlug,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = TubikInk.copy(alpha = 0.76f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            DynamicHeroThumbnail(bitmap = bitmap)
                        }

                        if (heroOverview.isNotBlank()) {
                            Text(
                                text = heroOverview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TubikInk.copy(alpha = 0.88f),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (heroFiles.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                heroFiles.take(5).forEach { fileName ->
                                    Surface(
                                        shape = CircleShape,
                                        color = TubikInk.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, TubikInk.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = fileName,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = TubikInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .pressScaleHaptic { openExternalUrl(heroUrl) }
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Kaggle veri setini aç"
                                    },
                                shape = CircleShape,
                                color = TubikInk
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Kaggle Aç",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .pressScaleHaptic(onClick = onExportKaggleZip)
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Notebook ZIP indir"
                                    },
                                shape = CircleShape,
                                color = Color.White
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = TubikInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "ZIP İndir",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TubikInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Real Live Kaggle Telemetry Strip (Zero fake histogram/percentile!)
                if (heroVerified) {
                    LiveTelemetryCard(
                        downloads = heroDownloads,
                        votes = heroVotes,
                        kernels = heroKernels,
                        usability = heroUsability,
                        totalBytes = heroBytes,
                        licenseName = heroLicense
                    )
                }
            }
        }

        // 3. Question-linked dataset selector cards (dynamic count 1..3)
        if (insight.questionDatasets.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                insight.questionDatasets.take(3).forEachIndexed { idx, link ->
                    val isSelected = idx == selectedAngleIndex
                    val accent = when (idx) {
                        0 -> TubikCoral
                        1 -> TubikYellow
                        else -> TubikPeriwinkle
                    }
                    val onAccent = if (idx == 2) Color.White else TubikInk
                    val containerColor = if (isSelected) accent else SurfaceCard
                    val titleInk = if (isSelected) onAccent else TextPrimary
                    val subInk = if (isSelected) onAccent.copy(alpha = 0.80f) else TextSecondary

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScaleHaptic { selectedAngleIndex = idx }
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            },
                        shape = RoundedCornerShape(18.dp),
                        color = containerColor,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else HairlineBorderStrong
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) onAccent else accent)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = link.angleLabel.ifBlank { "SORU 0${idx + 1}" }.uppercase(trLocale),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = subInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = link.datasetTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = titleInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (link.downloadCount > 0 || link.suggestedModel.isNotBlank()) {
                                    Text(
                                        text = buildString {
                                            if (link.downloadCount > 0) append("${formatCompactCount(link.downloadCount)} indirme")
                                            if (link.suggestedModel.isNotBlank()) {
                                                if (isNotEmpty()) append(" · ")
                                                append(link.suggestedModel)
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = subInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Active Question's Guide, Honest Output Template & Python Starter Code
        val activeLink = insight.questionDatasets.getOrNull(selectedAngleIndex)
        val narrative = activeLink?.projectNarrative?.ifBlank { insight.interpretation } ?: insight.interpretation
        val steps = activeLink?.stepByStepGuide.orEmpty()
        val output = activeLink?.expectedOutput.orEmpty()
        val code = activeLink?.pythonSnippet.orEmpty()
        val activeSlug = activeLink?.datasetSlug?.ifBlank { insight.slug } ?: insight.slug
        val activeNotebooksUrl = if (KaggleReferenceEngine.isSlugShape(activeSlug)) {
            "https://www.kaggle.com/datasets/${KaggleReferenceEngine.normalizeSlug(activeSlug)}/code"
        } else {
            KaggleReferenceEngine.buildSearchUrl(activeLink?.datasetTitle?.ifBlank { insight.domain } ?: insight.domain)
        }

        if (narrative.isNotBlank() || steps.isNotEmpty()) {
            GuideAndRoadmapCard(
                angleIndex = selectedAngleIndex,
                narrative = narrative,
                steps = steps
            )
        }

        if (output.isNotBlank()) {
            HonestOutputCard(output = output)
        }

        if (code.isNotBlank()) {
            PythonCodeCard(
                slug = activeSlug,
                code = code,
                onCopyFeedback = onMessage,
                onOpenNotebooks = { openExternalUrl(activeNotebooksUrl) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveTelemetryCard(
    downloads: Int,
    votes: Int,
    kernels: Int,
    usability: Float,
    totalBytes: Long,
    licenseName: String
) {
    val sizeText = KaggleReferenceEngine.formatBytes(totalBytes)
    val usabilityLabel = if (usability > 0f) {
        String.format(Locale.forLanguageTag("tr-TR"), "%.1f/10", usability * 10f)
    } else "—"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CANLI KAGGLE METRİKLERİ",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (sizeText.isNotBlank()) {
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = TubikIceBlue
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryTile(label = "İndirme", value = formatCompactCount(downloads), modifier = Modifier.weight(1f))
                TelemetryTile(label = "Oy", value = formatCompactCount(votes), modifier = Modifier.weight(1f))
                TelemetryTile(label = "Notebook", value = formatCompactCount(kernels), modifier = Modifier.weight(1f))
                TelemetryTile(label = "Skor", value = usabilityLabel, modifier = Modifier.weight(1f))
            }

            if (licenseName.isNotBlank()) {
                Text(
                    text = "Lisans: $licenseName",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            softWrap = false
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

@Composable
private fun DynamicHeroThumbnail(bitmap: Bitmap?) {
    val img = remember(bitmap) { bitmap?.asImageBitmap() }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(shape)
            .background(TubikInk.copy(alpha = 0.08f))
            .border(1.dp, TubikInk.copy(alpha = 0.25f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = "Analiz edilen fotoğraf",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AslenViewfinderMark(
                modifier = Modifier.size(44.dp),
                accentColor = TubikInk,
                secondaryColor = TubikInk
            )
        }
    }
}

@Composable
private fun GuideAndRoadmapCard(
    angleIndex: Int,
    narrative: String,
    steps: List<String>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "SORU 0${angleIndex + 1} · PROJE REHBERİ",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = TubikYellow
            )
            if (narrative.isNotBlank()) {
                Text(
                    text = narrative,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
            if (steps.isNotEmpty()) {
                HorizontalDivider(color = HairlineBorder)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianBg)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(TubikYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (idx + 1).toString(),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = TubikInk
                                )
                            }
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HonestOutputCard(output: String) {
    val scroll = rememberScrollState()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ConsoleCanvasBg,
        border = BorderStroke(1.dp, ScienceEmerald.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeHeaderBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = ScienceEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ÇIKTI ŞABLONU · ÖRNEK",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = HairlineBorder)
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scroll)
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = output.trimEnd(),
                        style = MaterialTheme.typography.bodySmall.tabular().copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = Color(0xFFD5E8DD),
                        softWrap = false
                    )
                }
                if (scroll.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(width = 24.dp, height = 80.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, ConsoleCanvasBg)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun PythonCodeCard(
    slug: String,
    code: String,
    onCopyFeedback: (String) -> Unit,
    onOpenNotebooks: () -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var copied by remember(code) { mutableStateOf(false) }
    val scroll = rememberScrollState()

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val trimmed = remember(code) { code.trimEnd() }
    val highlighted = remember(trimmed) { highlightPythonCode(trimmed) }
    val lineNumbers = remember(trimmed) { (1..trimmed.lines().size.coerceAtLeast(1)).joinToString("\n") }
    val copyBg by animateColorAsState(if (copied) TubikSage else TubikIceBlue, tween(180), label = "copy_bg")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CodeCanvasBg,
        border = BorderStroke(1.dp, HairlineBorderStrong)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeHeaderBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = TubikIceBlue,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BAŞLANGIÇ PYTHON KODU",
                        style = MaterialTheme.typography.labelSmall,
                        color = TubikIceBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slug,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .pressScaleHaptic {
                            val ok = runCatching { clipboard.setText(AnnotatedString(trimmed)) }.isSuccess
                            if (ok) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                copied = true
                                onCopyFeedback("Python kodu kopyalandı")
                            }
                        },
                    shape = CircleShape,
                    color = copyBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = TubikInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (copied) "Kopyalandı" else "Kopyala",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TubikInk,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = lineNumbers,
                        style = MaterialTheme.typography.bodySmall.tabular().copy(fontFamily = FontFamily.Monospace),
                        color = CodeLineNum,
                        modifier = Modifier.padding(start = 12.dp, end = 10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(scroll)
                            .padding(end = 16.dp)
                    ) {
                        Text(
                            text = highlighted,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = CodeTextDefault,
                            softWrap = false
                        )
                    }
                }
                if (scroll.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(width = 24.dp, height = 140.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, CodeCanvasBg)
                                )
                            )
                    )
                }
            }

            HorizontalDivider(color = HairlineBorder)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeHeaderBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .pressScaleHaptic(onClick = onOpenNotebooks),
                    shape = CircleShape,
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, TubikIceBlue.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = TubikIceBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Kaggle Notebook'larını Aç",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun formatCompactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    count > 0 -> count.toString()
    else -> "—"
}

private fun highlightPythonCode(code: String): AnnotatedString = buildAnnotatedString {
    append(code)
    val n = code.length
    var i = 0
    while (i < n) {
        val ch = code[i]
        if (ch == '#') {
            val start = i
            while (i < n && code[i] != '\n') i++
            addStyle(SpanStyle(color = CodeComment), start, i)
            continue
        }
        if (ch == '"' || ch == '\'') {
            val start = i
            val isTriple = i + 2 < n && code[i + 1] == ch && code[i + 2] == ch
            if (isTriple) {
                i += 3
                while (i + 2 < n && !(code[i] == ch && code[i + 1] == ch && code[i + 2] == ch)) i++
                i = (i + 3).coerceAtMost(n)
            } else {
                i++
                while (i < n && code[i] != ch && code[i] != '\n') {
                    if (code[i] == '\\' && i + 1 < n) i += 2 else i++
                }
                if (i < n && code[i] == ch) i++
            }
            addStyle(SpanStyle(color = TubikSage), start, i)
            continue
        }
        if (ch.isDigit() && (i == 0 || !(code[i - 1].isLetterOrDigit() || code[i - 1] == '_'))) {
            val start = i
            while (i < n && (code[i].isDigit() || code[i] == '.' || code[i] == '_')) i++
            addStyle(SpanStyle(color = TubikYellow), start, i)
            continue
        }
        if (ch.isLetter() || ch == '_') {
            val start = i
            while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) i++
            if (code.substring(start, i) in PythonKeywords) {
                addStyle(SpanStyle(color = TubikIceBlue, fontWeight = FontWeight.SemiBold), start, i)
            }
            continue
        }
        i++
    }
}
