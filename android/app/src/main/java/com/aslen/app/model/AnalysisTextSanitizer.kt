package com.aslen.app.model

/**
 * Eski sürümlerden gelen (geçmişte kayıtlı) ham HTTP/JSON hata metinlerini temizler ve
 * çevrimdışı yanıt başlık/özet/soru metinlerini tek tip güvenli biçimde üretir.
 * Saf Kotlin'dir; Android Framework bağımlılığı yoktur.
 */
object AnalysisTextSanitizer {

    const val FALLBACK_ENGINE_LABEL = GeminiApiErrorMapper.OFFLINE_LABEL
    const val SUMMARY_LEAD = "${GeminiApiKey.REQUIRED_MESSAGE} Cihaz içi inceleme gösteriliyor."
    const val SAFE_FOLLOW_UP_TITLE = "Çevrimdışı İnceleme"

    private val SECRET_TOKEN_REGEX = Regex("AIza[0-9A-Za-z_\\-]{20,}")

    private val RAW_ERROR_PATTERNS = listOf(
        Regex(""""error"\s*:\s*\{"""),
        Regex("""API key not valid|API_KEY_INVALID|invalid api key|API key expired|API key is expired""", RegexOption.IGNORE_CASE),
        Regex("""(?:API|API Kota|Sunucu|Ağ|Yanıt|Analiz) Hatası\s*\(HTTP\s*\d+\)"""),
        Regex("""(?:Bulut analizi (?:başarısız|tamamlanamadı)|Bulut kıyaslaması başarısız|Bağlantı hatası|Hata)\s*\((?:API|Ağ|Sunucu|Yanıt|Analiz)[^)]*\)"""),
        Regex("""HTTP\s+\d{3}\s*:\s*\{"""),
        Regex(""""code"\s*:\s*\d+\s*,\s*"message"\s*:"""),
        Regex(""""status"\s*:\s*"INVALID_ARGUMENT"""")
    )

    private val LEGACY_ENGINE_LABELS = setOf(
        "Ağ Hatası",
        "Yanıt Hatası",
        "Analiz Hatası",
        "API Hatası",
        "API Kota Hatası",
        "Sunucu Hatası"
    )

    fun containsRawApiError(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        if (SECRET_TOKEN_REGEX.containsMatchIn(text)) return true
        return RAW_ERROR_PATTERNS.any { it.containsMatchIn(text) }
    }

    fun redactSecrets(text: String): String = text.replace(SECRET_TOKEN_REGEX, "[gizli-anahtar]")

    fun cleanText(text: String, fallback: String): String =
        if (containsRawApiError(text)) fallback else redactSecrets(text)

    /** "Önceki analiz (...) — özet: ... Devam sorusu: X" biçimindeki takip sorusundan asıl soruyu çıkarır. */
    fun unwrapFollowUpQuery(query: String): String {
        val trimmed = query.trim()
        val marker = "Devam sorusu:"
        val idx = trimmed.indexOf(marker, ignoreCase = true)
        if (idx >= 0) {
            val after = trimmed.substring(idx + marker.length).trim()
            if (after.isNotBlank()) return after
        }
        return trimmed
    }

    /** Başlık/konu için ham hata içermeyen, takip sorusu sarmalından arındırılmış kısa metin. */
    fun cleanSubject(
        query: String,
        vision: VisionSummary = VisionSummary(),
        kaggleDomain: String? = null
    ): String {
        val unwrapped = unwrapFollowUpQuery(query)
        val candidate = unwrapped
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val safe = if (containsRawApiError(candidate)) "" else redactSecrets(candidate)
        if (safe.isNotBlank()) return safe
        return vision.labels.firstOrNull()?.substringBefore(" (")?.trim()?.takeIf { it.isNotBlank() }
            ?: kaggleDomain?.trim()?.takeIf { it.isNotBlank() }
            ?: "Gözlem"
    }

    fun titleFromSubject(subject: String, maxLength: Int = 120): String {
        val collapsed = subject.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isBlank()) return SAFE_FOLLOW_UP_TITLE
        if (collapsed.length <= maxLength) return collapsed
        val cut = collapsed.take(maxLength)
        val lastSpace = cut.lastIndexOf(' ')
        val clean = if (lastSpace > maxLength / 2) cut.substring(0, lastSpace) else cut
        return clean.trimEnd().trimEnd(',', '.', ';', ':', '-', '—') + "…"
    }

    /** Çevrimdışı özetlerde kullanılan ortak başlangıç: tek sade anahtar mesajı + cihaz içi bilgi. */
    fun fallbackSummary(vision: VisionSummary): String {
        val detail = if (vision.hasImage) {
            "Cihaz içi ML Kit ölçümü: parlaklık ${vision.brightnessScore}/100."
        } else {
            "Cihaz içi inceleme sonucu gösteriliyor."
        }
        return "${GeminiApiKey.REQUIRED_MESSAGE} $detail"
    }

    fun fallbackAnswer(vision: VisionSummary): String {
        val ocrSnippet = if (vision.ocrText.isNotBlank()) " Okunan etiket: \"${vision.ocrText.take(120)}\"." else ""
        return if (vision.hasImage) {
            "${GeminiApiKey.REQUIRED_MESSAGE} Cihaz içi ML Kit parlaklık ${vision.brightnessScore}/100 ölçtü.$ocrSnippet"
        } else {
            "${GeminiApiKey.REQUIRED_MESSAGE} Cihaz içi inceleme sonucu gösteriliyor.$ocrSnippet"
        }
    }

    fun cleanEngineLabel(label: String): String {
        val trimmed = label.trim()
        if (trimmed.isEmpty() || containsRawApiError(trimmed) || trimmed in LEGACY_ENGINE_LABELS) {
            return FALLBACK_ENGINE_LABEL
        }
        return redactSecrets(trimmed)
    }

    fun sanitizeResults(items: List<AnalysisResult>): List<AnalysisResult> = items.map { sanitizeResult(it) }

    /** Geçmişte kayıtlı bir sonuçta ham hata/anahtar sızıntısı varsa tüm metin alanlarını güvenli hale getirir. */
    fun sanitizeResult(result: AnalysisResult): AnalysisResult {
        if (!resultHasRawError(result)) return result
        val vision = result.vision
        val subject = cleanSubject(result.inputQuery.ifBlank { result.title }, vision, result.kaggleInsight?.domain)
        val title = if (containsRawApiError(result.title) || result.title.isBlank()) {
            titleFromSubject(subject)
        } else {
            redactSecrets(result.title)
        }
        val summaryLead = fallbackSummary(vision)
        val answerLead = fallbackAnswer(vision)
        val safeQuestions = result.questions.map { q ->
            q.copy(
                question = cleanText(q.question, "$subject için gözlenen temel ipuçları neler?"),
                shortAnswer30s = cleanText(q.shortAnswer30s, answerLead),
                mediumAnswer = cleanText(q.mediumAnswer, summaryLead),
                deepAnswer = cleanText(q.deepAnswer, summaryLead),
                whatIfNot = cleanText(q.whatIfNot, "Tek bir cihaz içi ölçüm tek başına kesin karar için yeterli değildir."),
                sources = q.sources.map { redactSecrets(it) }.filterNot { containsRawApiError(it) }
            )
        }
        val safeSolution = result.solution.copy(
            steps = result.solution.steps.map { cleanText(it, "Ayarlar > API anahtarı bölümünden geçerli bir Gemini API anahtarı girip tekrar dene.") },
            avoidMistake = cleanText(result.solution.avoidMistake, "Cihaz içi ön ölçümü bulut analizinin tamamlanmış hali sanma.")
        )
        val safeMyth = result.mythCheck.copy(
            claim = cleanText(result.mythCheck.claim, subject),
            explanation = cleanText(result.mythCheck.explanation, summaryLead),
            sources = result.mythCheck.sources.map { redactSecrets(it) }.filterNot { containsRawApiError(it) }
        )
        return result.copy(
            title = title,
            oneLineSummary = cleanText(result.oneLineSummary, summaryLead),
            profileAdaptiveSummary = result.profileAdaptiveSummary.mapValues { (_, value) -> cleanText(value, summaryLead) },
            inputQuery = cleanText(result.inputQuery, subject),
            questions = safeQuestions,
            solution = safeSolution,
            mythCheck = safeMyth,
            kaggleInsight = result.kaggleInsight?.let { sanitizeKaggleInsight(it) },
            aiEngineLabel = cleanEngineLabel(result.aiEngineLabel)
        )
    }

    fun sanitizeCompare(compare: CompareResult): CompareResult {
        val hasRaw = containsRawApiError(compare.winnerSummary) ||
            containsRawApiError(compare.recommendation) ||
            containsRawApiError(compare.aiEngineLabel) ||
            containsRawApiError(compare.errorMessage)
        if (!hasRaw) return compare
        return compare.copy(
            winnerSummary = cleanText(
                compare.winnerSummary,
                "$SUMMARY_LEAD Yalnızca cihaz içi ön ölçümler gösteriliyor."
            ),
            recommendation = cleanText(compare.recommendation, GeminiApiKey.REQUIRED_MESSAGE),
            aiEngineLabel = cleanEngineLabel(compare.aiEngineLabel),
            errorMessage = compare.errorMessage?.let { cleanText(it, GeminiApiKey.REQUIRED_MESSAGE) }
        )
    }

    private fun resultHasRawError(result: AnalysisResult): Boolean {
        if (containsRawApiError(result.title) ||
            containsRawApiError(result.oneLineSummary) ||
            containsRawApiError(result.aiEngineLabel) ||
            containsRawApiError(result.inputQuery)
        ) return true
        if (result.profileAdaptiveSummary.values.any { containsRawApiError(it) }) return true
        if (result.questions.any { q ->
                containsRawApiError(q.question) ||
                    containsRawApiError(q.shortAnswer30s) ||
                    containsRawApiError(q.mediumAnswer) ||
                    containsRawApiError(q.deepAnswer) ||
                    containsRawApiError(q.whatIfNot) ||
                    q.sources.any { containsRawApiError(it) }
            }
        ) return true
        if (result.solution.steps.any { containsRawApiError(it) } || containsRawApiError(result.solution.avoidMistake)) return true
        if (containsRawApiError(result.mythCheck.claim) ||
            containsRawApiError(result.mythCheck.explanation) ||
            result.mythCheck.sources.any { containsRawApiError(it) }
        ) return true
        val kaggle = result.kaggleInsight ?: return false
        return kaggleHasRawError(kaggle)
    }

    private fun kaggleHasRawError(insight: KaggleInsight): Boolean {
        if (containsRawApiError(insight.domain) ||
            containsRawApiError(insight.metricName) ||
            containsRawApiError(insight.interpretation) ||
            containsRawApiError(insight.projectTitle) ||
            containsRawApiError(insight.datasetOverview)
        ) return true
        if (insight.mlCards.any { card ->
                containsRawApiError(card.question) || containsRawApiError(card.taskType) ||
                    containsRawApiError(card.suggestedModel) || containsRawApiError(card.evaluationMetric)
            }
        ) return true
        if (insight.projectRoadmap.any { step -> containsRawApiError(step.title) || containsRawApiError(step.action) }) return true
        if (insight.kaggleQueries.any { q -> containsRawApiError(q.title) || containsRawApiError(q.howItIsQueried) || containsRawApiError(q.codeSnippet) }) return true
        if (insight.questionDatasets.any { link ->
                containsRawApiError(link.datasetOverview) || containsRawApiError(link.projectNarrative) ||
                    containsRawApiError(link.expectedOutput) || link.stepByStepGuide.any { containsRawApiError(it) }
            }
        ) return true
        if (insight.tags.any { containsRawApiError(it) }) return true
        return false
    }

    private fun sanitizeKaggleInsight(insight: KaggleInsight): KaggleInsight {
        val lead = GeminiApiKey.REQUIRED_MESSAGE
        val safeDomain = cleanText(insight.domain, "Konu")
        return insight.copy(
            domain = safeDomain,
            slug = cleanText(insight.slug, "kaggle/search"),
            metricName = cleanText(insight.metricName, safeDomain),
            unit = cleanText(insight.unit, ""),
            binLabels = insight.binLabels.map { cleanText(it, "") },
            keyColumns = insight.keyColumns.map { cleanText(it, "") },
            interpretation = cleanText(insight.interpretation, lead),
            mlCards = insight.mlCards.map { card ->
                card.copy(
                    question = cleanText(card.question, "Bu konu hangi veri setleriyle incelenebilir?"),
                    taskType = cleanText(card.taskType, ""),
                    target = cleanText(card.target, ""),
                    features = card.features.map { cleanText(it, "") },
                    suggestedModel = cleanText(card.suggestedModel, ""),
                    evaluationMetric = cleanText(card.evaluationMetric, "")
                )
            },
            projectTitle = cleanText(insight.projectTitle, "$safeDomain — Kaggle Araştırması"),
            projectRoadmap = insight.projectRoadmap.map { step ->
                step.copy(
                    title = cleanText(step.title, ""),
                    action = cleanText(step.action, "Veri setini incele, temel dağılımları kontrol et."),
                    toolOrMethod = cleanText(step.toolOrMethod, "")
                )
            },
            kaggleQueries = insight.kaggleQueries.map { q ->
                q.copy(
                    title = cleanText(q.title, ""),
                    howItIsQueried = cleanText(q.howItIsQueried, "Kaggle araması"),
                    codeSnippet = cleanText(q.codeSnippet, "")
                )
            },
            datasetOverview = cleanText(insight.datasetOverview, "Canlı Kaggle veri seti özeti."),
            questionDatasets = insight.questionDatasets.map { link ->
                link.copy(
                    angleLabel = cleanText(link.angleLabel, ""),
                    datasetTitle = cleanText(link.datasetTitle, "Kaggle veri seti"),
                    datasetOverview = cleanText(link.datasetOverview, "Canlı Kaggle veri seti özeti."),
                    projectNarrative = cleanText(link.projectNarrative, lead),
                    stepByStepGuide = link.stepByStepGuide.map {
                        cleanText(it, "Veri setini inceleyip temel dağılımları kontrol et.")
                    },
                    expectedOutput = cleanText(link.expectedOutput, "Beklenen çıktı: temel veri özeti ve model doğrulama tablosu.")
                )
            },
            tags = insight.tags.map { redactSecrets(it) }.filterNot { containsRawApiError(it) },
            files = insight.files.map { cleanText(it, "") }.filter { it.isNotBlank() }
        )
    }
}
