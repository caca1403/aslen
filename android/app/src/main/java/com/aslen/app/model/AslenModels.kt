package com.aslen.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class UserProfile(
    val title: String,
    val subtitle: String,
    val ttsRate: Float,
    val fontScale: Float
) {
    ELDER_60(
        title = "Büyük Yazı",
        subtitle = "Daha büyük yazılar, kısa ve net cümleler, yavaş sesli anlatım",
        ttsRate = 0.90f,
        fontScale = 1.22f
    ),
    QUICK_20S(
        title = "Hızlı Özet",
        subtitle = "Önce net cevap, sonra yapman gereken 3 kısa adım",
        ttsRate = 1.15f,
        fontScale = 1.0f
    ),
    CHILD(
        title = "Çocuklar İçin",
        subtitle = "Küçüklerin anlayacağı sade kelimeler ve hikayeli anlatım",
        ttsRate = 0.95f,
        fontScale = 1.05f
    ),
    DEEP_SCIENCE(
        title = "Derin Bilim",
        subtitle = "Mekanizma, sayısal ölçümler, Kaggle ve akademik kaynak",
        ttsRate = 1.0f,
        fontScale = 1.0f
    )
}

@Serializable
enum class MythVerdict(val label: String) {
    TRUE("Doğru"),
    PARTIAL("Kısmen Doğru / Dikkat"),
    MYTH("Hurafe / Risk"),
    INFO("Bilgilendirme")
}

@Serializable
data class DetectedPin(
    val id: Int,
    val label: String,
    val confidence: Float,
    val normX: Float, // 0f..1f
    val normY: Float, // 0f..1f
    val detail: String
)

@Serializable
data class VisionSummary(
    val hasImage: Boolean = false,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val labels: List<String> = emptyList(),
    val ocrText: String = "",
    val pins: List<DetectedPin> = emptyList(),
    val dominantHex: String = "#1F5E4B",
    val secondaryHex: String = "#C46D22",
    val brightnessScore: Int = 50,
    val greenRatioPercent: Int = 0,
    val yellowBrownRatioPercent: Int = 0,
    val colorNote: String = ""
)

@Serializable
data class QuestionItem(
    val question: String = "",
    val shortAnswer30s: String = "",
    val mediumAnswer: String = "",
    val deepAnswer: String = "",
    val whatIfNot: String = "",
    val sources: List<String> = emptyList()
)

@Serializable
data class SolutionBlock(
    val urgency: String = "Normal",
    val steps: List<String> = emptyList(),
    val avoidMistake: String = ""
)

@Serializable
data class MythCheck(
    val claim: String = "",
    val verdict: MythVerdict = MythVerdict.INFO,
    val explanation: String = "",
    val sources: List<String> = emptyList()
)

@Serializable
data class MlProblemCard(
    val question: String = "",
    val taskType: String = "",
    val target: String = "",
    val features: List<String> = emptyList(),
    val suggestedModel: String = "",
    val evaluationMetric: String = ""
)

@Serializable
data class DataScienceStep(
    val phase: String = "",
    val title: String = "",
    val action: String = "",
    val toolOrMethod: String = ""
)

@Serializable
data class KaggleQueryExample(
    val title: String = "",
    val datasetSlug: String = "",
    val howItIsQueried: String = "",
    val codeSnippet: String = "",
    val kaggleSearchUrl: String = ""
)

@Serializable
data class KaggleColumnNote(
    val name: String = "",
    val description: String = ""
)

@Serializable
data class QuestionKaggleLink(
    val angleLabel: String = "",
    val datasetTitle: String = "",
    val datasetSlug: String = "",
    val datasetUrl: String = "",
    val datasetOverview: String = "",
    val datasetPurpose: String = "",
    val approachNotes: String = "",
    val keyColumns: List<String> = emptyList(),
    val columnNotes: List<KaggleColumnNote> = emptyList(),
    val suggestedModel: String = "",
    val evaluationMetric: String = "",
    val pythonSnippet: String = "",
    val projectNarrative: String = "",
    val stepByStepGuide: List<String> = emptyList(),
    val expectedOutput: String = "",
    val voteCount: Int = 0,
    val downloadCount: Int = 0,
    val kernelCount: Int = 0,
    val usabilityRating: Float = 0f,
    val totalBytes: Long = 0L,
    val licenseName: String = "",
    val files: List<String> = emptyList(),
    val previewColumns: List<String> = emptyList(),
    val previewRows: List<List<String>> = emptyList(),
    val previewNote: String = "",
    val isLiveVerified: Boolean = false
)

@Serializable
data class KaggleInsight(
    val datasetId: String,
    val domain: String,
    val slug: String,
    val url: String,
    val recordCount: Int = 0,
    val metricName: String = "",
    val unit: String = "",
    val observedValue: Double = 0.0,
    val percentile: Int = 0,
    val histogramBins: List<Int> = emptyList(),
    val binLabels: List<String> = emptyList(),
    val highlightBinIndex: Int = 0,
    val interpretation: String = "",
    val mlCards: List<MlProblemCard> = emptyList(),
    val projectTitle: String = "",
    val projectRoadmap: List<DataScienceStep> = emptyList(),
    val kaggleQueries: List<KaggleQueryExample> = emptyList(),
    val datasetOverview: String = "",
    val keyColumns: List<String> = emptyList(),
    val questionDatasets: List<QuestionKaggleLink> = emptyList(),
    val voteCount: Int = 0,
    val downloadCount: Int = 0,
    val kernelCount: Int = 0,
    val usabilityRating: Float = 0f,
    val totalBytes: Long = 0L,
    val licenseName: String = "",
    val files: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val isLiveVerified: Boolean = false
)

@Serializable
data class AnalysisResult(
    val id: String,
    val timestampMillis: Long,
    val title: String,
    val oneLineSummary: String,
    val profileUsed: UserProfile,
    val profileAdaptiveSummary: Map<String, String> = emptyMap(),
    val inputQuery: String = "",
    val imagePath: String? = null,
    val topic3dImagePath: String? = null,
    val vision: VisionSummary = VisionSummary(),
    val questions: List<QuestionItem> = emptyList(),
    val solution: SolutionBlock = SolutionBlock(),
    val mythCheck: MythCheck = MythCheck(),
    val kaggleInsight: KaggleInsight? = null,
    val aiEngineLabel: String = "Gemini Flash",
    val estimatedMinutesSaved: Int = 9,
    val durationMs: Long = 0L
)

@Serializable
data class CompareCriterion(
    val name: String,
    val valueA: String,
    val valueB: String,
    val winner: String // "A", "B", "Eşit"
)

@Serializable
data class CompareResult(
    val labelA: String,
    val labelB: String,
    val winnerSummary: String,
    val recommendation: String,
    val criteria: List<CompareCriterion>,
    val visionA: VisionSummary,
    val visionB: VisionSummary,
    val aiEngineLabel: String,
    val errorMessage: String? = null
)

const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"
const val FALLBACK_GEMINI_MODEL = "gemini-3.5-flash-lite"
const val GEMINI_TTS_PRIMARY_MODEL = "gemini-3.8-flash-tts"
const val GEMINI_TTS_FALLBACK_MODEL = "gemini-3.8-flash-lite-tts"

val GEMINI_MODEL_PRESETS: List<String> = listOf(
    "gemini-3.8-flash",
    "gemini-3.5-flash-lite",
    "gemini-3.6-flash",
    "gemini-helium"
)

private val LEGACY_GEMINI_MODELS: Set<String> = setOf(
    "gemini-2.5-flash",
    "gemini-2.5-pro",
    "gemini-2.5-flash-lite",
    "gemini-2.0-flash",
    "gemini-2.0-flash-lite",
    "gemini-3.5-flash"
)

private val GEMINI_MODEL_NAME_REGEX = Regex("^[a-zA-Z0-9._-]{3,64}$")

fun isValidGeminiModelName(model: String): Boolean {
    return GEMINI_MODEL_NAME_REGEX.matches(model.trim())
}

fun normalizeGeminiModel(raw: String?): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return DEFAULT_GEMINI_MODEL
    if (!isValidGeminiModelName(trimmed)) return DEFAULT_GEMINI_MODEL
    return if (trimmed.lowercase() in LEGACY_GEMINI_MODELS) {
        DEFAULT_GEMINI_MODEL
    } else {
        trimmed
    }
}

@Serializable
data class AppSettings(
    val geminiApiKey: String = "",
    val kaggleApiToken: String = "",
    val workerUrl: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val darkTheme: Boolean = true,
    val autoSpeakElder: Boolean = true,
    val selectedProfile: UserProfile = UserProfile.QUICK_20S,
    val hasCompletedOnboarding: Boolean = false,
    val offlineOnly: Boolean = false
) {
    fun hasRemoteEngine(buildConfigKey: String = "", buildConfigWorker: String = ""): Boolean {
        if (offlineOnly) return false
        return GeminiApiKey.resolve(geminiApiKey, buildConfigKey).isValid ||
            workerUrl.trim().isNotBlank() ||
            buildConfigWorker.trim().isNotBlank()
    }
}

data class SampleScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val domainHint: String,
    val queryText: String,
    val simulatedOcr: String,
    val simulatedLabels: List<String>
)
