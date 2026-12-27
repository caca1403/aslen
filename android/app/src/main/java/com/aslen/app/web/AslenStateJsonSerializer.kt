package com.aslen.app.web

import com.aslen.app.model.*
import com.aslen.app.update.AppUpdateState
import kotlinx.serialization.json.*
import java.util.Locale
import kotlin.math.roundToInt

/**
 * WebView tarafındaki `window.__aslenReceiveState(json)` sözleşmesine birebir uyan
 * saf Kotlin / kotlinx.serialization JSON üretici. Android Framework bağımlılığı yoktur;
 * JVM birim testlerinde doğrudan doğrulanabilir.
 */
object AslenStateJsonSerializer {

    fun serializeState(
        activeProfile: UserProfile,
        showOnboarding: Boolean,
        isAnalyzing: Boolean,
        analyzeStepIndex: Int,
        analyzeStepText: String,
        isScanningKaggle: Boolean,
        isSpeaking: Boolean,
        isSynthesizing: Boolean,
        currentResult: AnalysisResult?,
        history: List<AnalysisResult>,
        checkedStepsByResult: Map<String, Set<Int>>,
        hasImageA: Boolean,
        hasImageB: Boolean,
        imageADataUrl: String?,
        imageBDataUrl: String?,
        compareGoal: String,
        isComparing: Boolean,
        compareResult: CompareResult?,
        compareError: String?,
        settings: AppSettings,
        hasApiKey: Boolean,
        versionName: String,
        resolveImageDataUrl: (String?) -> String? = { null },
        resolveTopic3dDataUrl: (String?) -> String? = { null },
        isTestingApiKey: Boolean = false,
        apiKeyTestOk: Boolean? = null,
        apiKeyTestMessage: String? = null,
        update: AppUpdateState = AppUpdateState()
    ): String {
        // Eski sürümlerden gelen ham HTTP/JSON hata metinleri arayüze hiçbir yoldan sızmasın.
        val safeCurrentResult = currentResult?.let { AnalysisTextSanitizer.sanitizeResult(it) }
        val safeHistory = history.map { AnalysisTextSanitizer.sanitizeResult(it) }
        val safeCompareResult = compareResult?.let { AnalysisTextSanitizer.sanitizeCompare(it) }
        val safeCompareError = compareError?.let { AnalysisTextSanitizer.cleanText(it, GeminiApiKey.REQUIRED_MESSAGE) }
        val root = buildJsonObject {
            put("activeProfile", activeProfile.name)
            put("showOnboarding", showOnboarding)
            put("isAnalyzing", isAnalyzing)
            put("analyzeStepIndex", analyzeStepIndex)
            put("analyzeStepText", analyzeStepText)
            put("isScanningKaggle", isScanningKaggle)
            put("isSpeaking", isSpeaking)
            put("isSynthesizing", isSynthesizing)
            if (safeCurrentResult != null) {
                put(
                    "currentResult",
                    encodeAnalysisResult(
                        safeCurrentResult,
                        activeProfile,
                        resolveImageDataUrl(safeCurrentResult.imagePath),
                        resolveTopic3dDataUrl(safeCurrentResult.topic3dImagePath)
                    )
                )
            } else {
                put("currentResult", JsonNull)
            }
            put(
                "history",
                buildJsonArray {
                    safeHistory.forEach { item ->
                        add(
                            encodeAnalysisResult(
                                item,
                                activeProfile,
                                resolveImageDataUrl(item.imagePath),
                                resolveTopic3dDataUrl(item.topic3dImagePath)
                            )
                        )
                    }
                }
            )
            put(
                "checkedStepsByResult",
                buildJsonObject {
                    checkedStepsByResult.forEach { (resultId, indices) ->
                        put(
                            resultId,
                            buildJsonArray {
                                indices.sorted().forEach { add(it) }
                            }
                        )
                    }
                }
            )
            put(
                "compare",
                buildJsonObject {
                    put("hasImageA", hasImageA)
                    put("hasImageB", hasImageB)
                    putNullableString("imageADataUrl", imageADataUrl)
                    putNullableString("imageBDataUrl", imageBDataUrl)
                    put("goal", compareGoal)
                    put("isComparing", isComparing)
                    if (safeCompareResult != null) {
                        put("result", encodeCompareResult(safeCompareResult))
                    } else {
                        put("result", JsonNull)
                    }
                    putNullableString("error", safeCompareError)
                }
            )
            put(
                "settings",
                buildJsonObject {
                    put("selectedProfile", settings.selectedProfile.name)
                    put("hasCompletedOnboarding", settings.hasCompletedOnboarding)
                    put("offlineOnly", settings.offlineOnly)
                    put("hasApiKey", hasApiKey)
                    put("hasKaggleToken", settings.kaggleApiToken.isNotBlank())
                    put("isTestingApiKey", isTestingApiKey)
                    if (apiKeyTestOk != null) put("apiKeyTestOk", apiKeyTestOk) else put("apiKeyTestOk", JsonNull)
                    putNullableString("apiKeyTestMessage", apiKeyTestMessage)
                    put("geminiModel", settings.geminiModel)
                    put("workerUrl", settings.workerUrl)
                    put("versionName", versionName)
                }
            )
            put(
                "update",
                buildJsonObject {
                    put("status", update.status)
                    put("currentVersion", update.currentVersion)
                    put("latestVersion", update.latestVersion)
                    put("notes", update.notes)
                    put("releaseUrl", update.releaseUrl)
                    put("progress", update.progress)
                    put("message", update.message)
                    put("apkSize", update.apkSize)
                    put("checkedAt", update.checkedAt)
                }
            )
        }
        return root.toString()
    }

    fun encodeAnalysisResult(
        result: AnalysisResult,
        activeProfile: UserProfile,
        imageDataUrl: String?,
        topic3dImageDataUrl: String? = null
    ): JsonObject {
        val domain = result.kaggleInsight?.domain?.takeIf { it.isNotBlank() }
            ?: inferDomain(result.title, result.vision.labels)
        val subtitle = result.aiEngineLabel.takeIf { it.isNotBlank() } ?: domain
        val activeSummary = result.profileAdaptiveSummary[activeProfile.name]
            ?.takeIf { it.isNotBlank() }
            ?: result.oneLineSummary
        val deepExplanation = result.profileAdaptiveSummary[UserProfile.DEEP_SCIENCE.name]
            ?.takeIf { it.isNotBlank() }
            ?: result.questions.firstOrNull()?.deepAnswer?.takeIf { it.isNotBlank() }
            ?: result.oneLineSummary
        val childSummary = result.profileAdaptiveSummary[UserProfile.CHILD.name]
            ?.takeIf { it.isNotBlank() }
            ?: result.oneLineSummary
        val elderSummary = result.profileAdaptiveSummary[UserProfile.ELDER_60.name]
            ?.takeIf { it.isNotBlank() }
            ?: result.oneLineSummary

        val confidenceScore = computeConfidenceScore(result)
        val confidenceLabel = when {
            confidenceScore >= 80 -> "Yüksek"
            confidenceScore >= 55 -> "Orta"
            else -> "Bilgilendirme"
        }

        val dominantColors = listOf(result.vision.dominantHex, result.vision.secondaryHex)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        return buildJsonObject {
            put("id", result.id)
            put("timestamp", result.timestampMillis)
            put("title", result.title)
            put("subtitle", subtitle)
            put("domain", domain)
            put("inputQuery", result.inputQuery)
            put("profileUsed", result.profileUsed.name)
            put("hasImage", result.vision.hasImage || imageDataUrl != null)
            putNullableString("imageDataUrl", imageDataUrl)
            putNullableString("topic3dImageDataUrl", topic3dImageDataUrl)
            put("summary", activeSummary)
            put("deepExplanation", deepExplanation)
            put("childSummary", childSummary)
            put("elderSummary", elderSummary)
            put("confidenceScore", confidenceScore)
            put("confidenceLabel", confidenceLabel)
            put(
                "actionSteps",
                buildJsonArray {
                    result.solution.steps.forEach { add(it) }
                }
            )
            put(
                "questions",
                buildJsonArray {
                    result.questions.forEach { add(it.question) }
                }
            )
            put(
                "questionDetails",
                buildJsonArray {
                    result.questions.forEach { q ->
                        add(
                            buildJsonObject {
                                put("question", q.question)
                                put("shortAnswer30s", q.shortAnswer30s)
                                put("mediumAnswer", q.mediumAnswer)
                                put("deepAnswer", q.deepAnswer)
                                put("whatIfNot", q.whatIfNot)
                                put("sources", buildJsonArray { q.sources.forEach { add(it) } })
                            }
                        )
                    }
                }
            )
            put(
                "mythCheck",
                buildJsonObject {
                    put("claim", result.mythCheck.claim)
                    put("verdict", result.mythCheck.verdict.name)
                    put("explanation", result.mythCheck.explanation)
                    put("sources", buildJsonArray { result.mythCheck.sources.forEach { add(it) } })
                }
            )
            put("keyFacts", buildKeyFacts(result))
            put(
                "vision",
                buildJsonObject {
                    put("labels", buildJsonArray { result.vision.labels.forEach { add(it) } })
                    put("dominantColors", buildJsonArray { dominantColors.forEach { add(it) } })
                }
            )
            if (result.kaggleInsight != null) {
                put("kaggleInsight", encodeKaggleInsight(result.kaggleInsight, result.questions))
            } else {
                put("kaggleInsight", JsonNull)
            }
        }
    }

    private fun encodeCompareResult(compare: CompareResult): JsonObject = buildJsonObject {
        put("labelA", compare.labelA)
        put("labelB", compare.labelB)
        put("winnerSummary", compare.winnerSummary)
        put("recommendation", compare.recommendation)
        put("aiEngineLabel", compare.aiEngineLabel)
        put(
            "criteria",
            buildJsonArray {
                compare.criteria.forEach { c ->
                    add(
                        buildJsonObject {
                            put("name", c.name)
                            put("valueA", c.valueA)
                            put("valueB", c.valueB)
                            put("winner", c.winner)
                        }
                    )
                }
            }
        )
    }

    private fun encodeKaggleInsight(
        insight: KaggleInsight,
        questions: List<QuestionItem>
    ): JsonObject {
        val searchQueries = buildList {
            insight.kaggleQueries.forEach { q ->
                val candidate = q.howItIsQueried.ifBlank { q.title }.trim()
                if (candidate.isNotBlank()) add(candidate)
            }
            if (isEmpty() && insight.domain.isNotBlank()) {
                add(insight.domain.trim())
            }
        }.distinct()

        val datasetsList = buildList {
            val seenSlugs = mutableSetOf<String>()
            if (insight.slug.isNotBlank() && seenSlugs.add(insight.slug)) {
                add(
                    buildJsonObject {
                        put("slug", insight.slug)
                        put("title", insight.projectTitle.ifBlank { humanizeSlug(insight.slug) })
                        put("url", insight.url.ifBlank { "https://www.kaggle.com/datasets/${insight.slug}" })
                        put("votes", insight.voteCount)
                        put("downloads", insight.downloadCount)
                        put("usabilityRating", insight.usabilityRating.toDouble())
                        put("description", insight.datasetOverview.ifBlank { insight.interpretation })
                        put("tags", buildJsonArray { insight.tags.forEach { add(it) } })
                    }
                )
            }
            insight.questionDatasets.forEach { qds ->
                val slug = qds.datasetSlug.trim()
                if (slug.isNotBlank() && seenSlugs.add(slug)) {
                    add(
                        buildJsonObject {
                            put("slug", slug)
                            put("title", qds.datasetTitle.ifBlank { humanizeSlug(slug) })
                            put("url", qds.datasetUrl.ifBlank { "https://www.kaggle.com/datasets/$slug" })
                            put("votes", qds.voteCount)
                            put("downloads", qds.downloadCount)
                            put("usabilityRating", qds.usabilityRating.toDouble())
                            put("description", qds.datasetOverview.ifBlank { qds.projectNarrative })
                            put("tags", buildJsonArray { insight.tags.forEach { add(it) } })
                        }
                    )
                }
            }
        }

        val journeyCount = maxOf(insight.mlCards.size, insight.questionDatasets.size)
        val datasetJourneys = (0 until journeyCount).map { idx ->
            val card = insight.mlCards.getOrNull(idx)
            val link = insight.questionDatasets.getOrNull(idx)
            val fallbackQuestion = questions.getOrNull(idx)?.question.orEmpty()
            val questionText = card?.question?.takeIf { it.isNotBlank() }
                ?: link?.angleLabel?.takeIf { it.isNotBlank() }
                ?: fallbackQuestion.ifBlank { "Araştırma Sorusu ${idx + 1}" }
            val steps = when {
                !link?.stepByStepGuide.isNullOrEmpty() -> link!!.stepByStepGuide
                insight.projectRoadmap.isNotEmpty() -> insight.projectRoadmap.map {
                    "${it.title}: ${it.action}".trim().trimEnd(':')
                }
                else -> emptyList()
            }
            val nextSuggestion = link?.expectedOutput?.takeIf { it.isNotBlank() }
                ?: link?.projectNarrative?.takeIf { it.isNotBlank() }
                ?: ""

            buildJsonObject {
                put("question", questionText)
                put("taskType", card?.taskType?.ifBlank { "Keşifsel Veri Analizi" } ?: "Keşifsel Veri Analizi")
                put("targetVariable", card?.target.orEmpty())
                put("suggestedModel", card?.suggestedModel?.ifBlank { link?.suggestedModel.orEmpty() } ?: link?.suggestedModel.orEmpty())
                put("evaluationMetric", card?.evaluationMetric?.ifBlank { link?.evaluationMetric.orEmpty() } ?: link?.evaluationMetric.orEmpty())
                put("stepByStepGuide", buildJsonArray { steps.forEach { add(it) } })
                put("nextStepSuggestion", nextSuggestion)
                put("matchedDatasetSlug", link?.datasetSlug?.ifBlank { insight.slug } ?: insight.slug)
                put("matchedDatasetTitle", link?.datasetTitle?.ifBlank { humanizeSlug(insight.slug) } ?: humanizeSlug(insight.slug))
                put("matchedDatasetUrl", link?.datasetUrl?.ifBlank { insight.url } ?: insight.url)
                put("datasetOverview", link?.datasetOverview.orEmpty())
                put("datasetPurpose", link?.datasetPurpose.orEmpty())
                put("approachNotes", link?.approachNotes.orEmpty())
                put("keyColumns", buildJsonArray { (link?.keyColumns ?: emptyList()).forEach { add(it) } })
                put(
                    "columnDescriptions",
                    buildJsonArray {
                        (link?.columnNotes ?: emptyList()).forEach { note ->
                            add(buildJsonObject {
                                put("name", note.name)
                                put("description", note.description)
                            })
                        }
                    }
                )
                put("files", buildJsonArray { (link?.files?.takeIf { it.isNotEmpty() } ?: insight.files).take(12).forEach { add(it) } })
                put("totalBytes", link?.totalBytes?.takeIf { it > 0L } ?: insight.totalBytes)
                put("licenseName", link?.licenseName?.takeIf { it.isNotBlank() } ?: insight.licenseName)
                put("voteCount", link?.voteCount?.takeIf { it > 0 } ?: insight.voteCount)
                put("downloadCount", link?.downloadCount?.takeIf { it > 0 } ?: insight.downloadCount)
                put("kernelCount", link?.kernelCount?.takeIf { it > 0 } ?: insight.kernelCount)
                put("usabilityRating", (link?.usabilityRating?.takeIf { it > 0f } ?: insight.usabilityRating).toDouble())
                put("previewColumns", buildJsonArray { (link?.previewColumns ?: emptyList()).forEach { add(it) } })
                put(
                    "previewRows",
                    buildJsonArray {
                        (link?.previewRows ?: emptyList()).forEach { row ->
                            add(buildJsonArray { row.forEach { add(it) } })
                        }
                    }
                )
                put("previewNote", link?.previewNote.orEmpty())
            }
        }

        val liveStatus = if (insight.isLiveVerified) "VERIFIED" else "SUGGESTED"
        val statusNote = if (insight.isLiveVerified) {
            "Canlı Kaggle API üzerinden doğrulandı (${datasetsList.size} veri seti)."
        } else {
            "Önerilen Kaggle araştırma bağlantıları."
        }

        val matchReason = buildString {
            val overview = insight.interpretation.ifBlank { insight.datasetOverview }.trim()
            if (overview.isNotBlank()) {
                append(overview)
            } else if (searchQueries.isNotEmpty()) {
                append("Arama terimleri (${searchQueries.take(2).joinToString(", ")}) ile Kaggle API üzerinde en yüksek uyumluluk skoruna sahip veri seti eşleştirildi.")
            } else {
                append("Konu alanı (${insight.domain.ifBlank { "Genel Bilim" }}) üzerinden en yakın doğrulanmış Kaggle veri seti seçildi.")
            }
        }

        return buildJsonObject {
            put("domain", insight.domain)
            put("searchQueries", buildJsonArray { searchQueries.forEach { add(it) } })
            put("liveStatus", liveStatus)
            put("statusNote", statusNote)
            put("matchReason", matchReason)
            put("datasets", buildJsonArray { datasetsList.forEach { add(it) } })
            put("datasetJourneys", buildJsonArray { datasetJourneys.forEach { add(it) } })
        }
    }

    private fun buildKeyFacts(result: AnalysisResult): JsonArray = buildJsonArray {
        if (result.solution.urgency.isNotBlank()) {
            add(keyFact("Öncelik", result.solution.urgency))
        }
        if (result.estimatedMinutesSaved > 0) {
            add(keyFact("Kazanılan Süre", "~${result.estimatedMinutesSaved} dk"))
        }
        if (result.vision.greenRatioPercent > 0) {
            add(keyFact("Yeşil Oranı", "%${result.vision.greenRatioPercent}"))
        }
        if (result.vision.yellowBrownRatioPercent > 0) {
            add(keyFact("Sarı / Kahve", "%${result.vision.yellowBrownRatioPercent}"))
        }
        val insight = result.kaggleInsight
        if (insight != null) {
            if (insight.voteCount > 0) {
                add(keyFact("Kaggle Oy", "${insight.voteCount}"))
            }
            if (insight.downloadCount > 0) {
                add(keyFact("İndirme", "${insight.downloadCount}"))
            }
            if (insight.usabilityRating > 0f) {
                add(keyFact("Kullanılabilirlik", String.format(Locale.US, "%.3f", insight.usabilityRating)))
            }
        }
    }

    private fun keyFact(label: String, value: String): JsonObject = buildJsonObject {
        put("label", label)
        put("value", value)
    }

    private fun computeConfidenceScore(result: AnalysisResult): Int {
        val pinAvg = result.vision.pins
            .takeIf { it.isNotEmpty() }
            ?.map { (it.confidence * 100f).coerceIn(0f, 100f) }
            ?.average()
        if (pinAvg != null && pinAvg > 0.0) return pinAvg.roundToInt()
        val insight = result.kaggleInsight
        if (insight != null && insight.isLiveVerified && insight.usabilityRating > 0f) {
            return (insight.usabilityRating * 100f).roundToInt().coerceIn(55, 98)
        }
        return if (result.mythCheck.verdict == MythVerdict.INFO) 74 else 82
    }

    private fun inferDomain(title: String, labels: List<String>): String {
        val haystack = (title + " " + labels.joinToString(" ")).lowercase(Locale("tr", "TR"))
        return when {
            listOf("yaprak", "bitki", "monstera", "kök", "botanik", "flora", "leaf", "plant").any { it in haystack } -> "Botanik"
            listOf("kahve", "espresso", "kavurma", "zeytinyağ", "gıda", "besin", "coffee", "oil").any { it in haystack } -> "Gıda & Bilim"
            listOf("kamera", "lens", "ışık", "foto", "mimari", "tasarım").any { it in haystack } -> "Optik & Tasarım"
            else -> "Bilimsel Gözlem"
        }
    }

    private fun humanizeSlug(slug: String): String {
        val name = slug.substringAfter('/').ifBlank { slug }
        return name.split('-', '_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString() }
            }
    }

    private fun JsonObjectBuilder.putNullableString(key: String, value: String?) {
        if (value == null) put(key, JsonNull) else put(key, value)
    }

    fun quoteForJs(value: String): String = buildString(value.length + 16) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\u2028' -> append("\\u2028")
                '\u2029' -> append("\\u2029")
                '<' -> append("\\u003C")
                '>' -> append("\\u003E")
                else -> {
                    if (ch.code < 0x20) {
                        append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }
}
