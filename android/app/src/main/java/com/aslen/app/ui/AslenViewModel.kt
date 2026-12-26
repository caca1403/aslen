package com.aslen.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aslen.app.BuildConfig
import com.aslen.app.ai.GeminiFlashClient
import com.aslen.app.audio.TurkishTtsManager
import com.aslen.app.data.KaggleReferenceEngine
import com.aslen.app.data.LocalHistoryStore
import com.aslen.app.export.PosterGenerator
import com.aslen.app.model.*
import com.aslen.app.vision.OnDeviceVisionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class AslenUiState(
    val settings: AppSettings = AppSettings(),
    val activeProfile: UserProfile = UserProfile.QUICK_20S,
    val isAnalyzing: Boolean = false,
    val analyzeStepIndex: Int = 0, // 0..3 şeffaf 4 adım
    val analyzeStepText: String = "",
    val currentResult: AnalysisResult? = null,
    val currentBitmap: Bitmap? = null,
    val history: List<AnalysisResult> = emptyList(),
    val compareBitmapA: Bitmap? = null,
    val compareBitmapB: Bitmap? = null,
    val isComparing: Boolean = false,
    val compareResult: CompareResult? = null,
    val ttsSpeedOverride: Float? = null,
    val snackbarMessage: String? = null
)

class AslenViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val visionEngine = OnDeviceVisionEngine()
    private val kaggleEngine = KaggleReferenceEngine(context)
    private val geminiClient = GeminiFlashClient()
    private val historyStore = LocalHistoryStore(context)
    private val posterGenerator = PosterGenerator(context)
    val ttsManager = TurkishTtsManager(context)

    private val _uiState = MutableStateFlow(AslenUiState())
    val uiState: StateFlow<AslenUiState> = _uiState

    val sampleScenarios = listOf(
        SampleScenario(
            id = "coffee",
            title = "Gece Kahvesi",
            subtitle = "Kafein uykuyu nasıl etkiler?",
            domainHint = "Kahve, Kafein & Uyku",
            queryText = "Gece 22:00'de içilen Türk kahvesi uykuyu gerçekten herkeste aynı oranda mı bozar, ne yapmalıyım?",
            simulatedOcr = "Türk Kahvesi · Orta Kavrulmuş · ~65 mg kafein",
            simulatedLabels = listOf("Coffee (%96)", "Cup (%91)", "Drink (%88)")
        ),
        SampleScenario(
            id = "leaf",
            title = "Bitki Stresi",
            subtitle = "Yaprak uçları neden sararır?",
            domainHint = "Bitki & Doğa",
            queryText = "Evdeki salon bitkisinin alt yaprakları sararıp kenarlardan kuruyor, fazla sulama mı ışık eksikliği mi?",
            simulatedOcr = "",
            simulatedLabels = listOf("Houseplant (%95)", "Leaf (%92)", "Plant (%90)")
        ),
        SampleScenario(
            id = "label",
            title = "Etiket Analizi",
            subtitle = "Şekersiz içecek masum mu?",
            domainHint = "Gıda & Etiket",
            queryText = "Üzerinde 'Şekersiz' yazan gazlı içecek etiketi gerçekten tamamen masum mu?",
            simulatedOcr = "İçindekiler: Su, Karbondioksit, Fosforik Asit (E338), Aspartam, Asesulfam K, Kafein, Aroma Vericiler. Enerji: 0.4 kcal/100ml",
            simulatedLabels = listOf("Beverage (%94)", "Bottle (%89)", "Food Label (%86)")
        ),
        SampleScenario(
            id = "myth",
            title = "Hurafe Testi",
            subtitle = "Limonlu su yağ yakar mı?",
            domainHint = "Gıda & Etiket",
            queryText = "Sabah aç karnına limonlu ılık su içmek vücuttaki yağları doğrudan eritir iddiası doğru mu hurafe mi?",
            simulatedOcr = "Sabah aç karnına 1 bardak ılık limonlu su 7 günde göbek yağlarını eritir!",
            simulatedLabels = listOf("Text Screenshot (%90)", "Food (%78)")
        )
    )

    init {
        val savedSettings = historyStore.loadSettings()
        val savedHistory = historyStore.loadHistory()
        _uiState.update {
            it.copy(
                settings = savedSettings,
                activeProfile = savedSettings.selectedProfile,
                history = savedHistory
            )
        }
    }

    fun selectProfile(profile: UserProfile) {
        val updatedSettings = _uiState.value.settings.copy(selectedProfile = profile)
        historyStore.saveSettings(updatedSettings)
        _uiState.update {
            it.copy(
                activeProfile = profile,
                settings = updatedSettings,
                currentResult = it.currentResult?.copy(profileUsed = profile)
            )
        }
    }

    fun updateSettings(settings: AppSettings) {
        historyStore.saveSettings(settings)
        _uiState.update { it.copy(settings = settings, activeProfile = settings.selectedProfile, snackbarMessage = "Ayarlar kaydedildi") }
    }

    fun completeOnboarding() {
        val updatedSettings = _uiState.value.settings.copy(hasCompletedOnboarding = true)
        historyStore.saveSettings(updatedSettings)
        _uiState.update { it.copy(settings = updatedSettings) }
    }

    fun replayOnboarding() {
        val updatedSettings = _uiState.value.settings.copy(hasCompletedOnboarding = false)
        _uiState.update { it.copy(settings = updatedSettings) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun closeResult() {
        ttsManager.stop()
        _uiState.update { it.copy(currentResult = null) }
    }

    fun openFromHistory(item: AnalysisResult) {
        val bmp = item.imagePath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }
        _uiState.update { it.copy(currentResult = item, currentBitmap = bmp) }
    }

    fun deleteFromHistory(id: String) {
        val updated = historyStore.deleteObservation(id)
        _uiState.update { it.copy(history = updated, snackbarMessage = "Kayıt silindi") }
    }

    fun analyzeImageUri(uri: Uri, query: String) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(uri) }
            if (bitmap == null) {
                _uiState.update { it.copy(snackbarMessage = "Fotoğraf okunamadı") }
                return@launch
            }
            runAnalysisPipeline(bitmap = bitmap, query = query, simulatedVision = null)
        }
    }

    fun analyzeBitmap(bitmap: Bitmap, query: String) {
        viewModelScope.launch {
            runAnalysisPipeline(bitmap = bitmap, query = query, simulatedVision = null)
        }
    }

    fun analyzeTextOnly(query: String) {
        if (query.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Bir soru veya iddia yaz") }
            return
        }
        viewModelScope.launch {
            runAnalysisPipeline(bitmap = null, query = query.trim(), simulatedVision = null)
        }
    }

    fun runSampleScenario(scenario: SampleScenario) {
        viewModelScope.launch {
            val simulated = VisionSummary(
                hasImage = false,
                labels = scenario.simulatedLabels,
                ocrText = scenario.simulatedOcr,
                pins = listOf(
                    DetectedPin(
                        id = 1,
                        label = scenario.title,
                        confidence = 0.94f,
                        normX = 0.50f,
                        normY = 0.45f,
                        detail = "Örnek senaryo odak noktası"
                    )
                ),
                brightnessScore = 62,
                greenRatioPercent = if (scenario.id == "leaf") 41 else 0,
                yellowBrownRatioPercent = if (scenario.id == "leaf") 27 else 0,
                colorNote = if (scenario.id == "leaf") "Yaprak dokusunda %27 sarı-kahverengi stres oranı ölçüldü." else "Örnek senaryo girdisi hazır."
            )
            runAnalysisPipeline(bitmap = null, query = scenario.queryText, simulatedVision = simulated)
        }
    }

    private suspend fun runAnalysisPipeline(
        bitmap: Bitmap?,
        query: String,
        simulatedVision: VisionSummary?
    ) {
        ttsManager.stop()
        val profile = _uiState.value.activeProfile
        val settings = _uiState.value.settings

        _uiState.update {
            it.copy(
                isAnalyzing = true,
                analyzeStepIndex = 0,
                analyzeStepText = "1/4 · Resmin inceleniyor…",
                currentBitmap = bitmap
            )
        }

        val vision = when {
            bitmap != null -> visionEngine.analyze(bitmap)
            simulatedVision != null -> simulatedVision
            else -> VisionSummary(hasImage = false, colorNote = "Metin tabanlı bilimsel analiz.")
        }

        _uiState.update {
            it.copy(
                analyzeStepIndex = 1,
                analyzeStepText = "2/4 · Benzer örneklerle karşılaştırılıyor…"
            )
        }
        delay(220)
        val kaggle = kaggleEngine.matchInsight(query = query, vision = vision)

        _uiState.update {
            it.copy(
                analyzeStepIndex = 2,
                analyzeStepText = "3/4 · Cevap hazırlanıyor…"
            )
        }

        val obsId = UUID.randomUUID().toString().take(8)
        val savedImgPath = bitmap?.let { withContext(Dispatchers.IO) { historyStore.saveThumbnail(it, obsId) } }

        val result = geminiClient.analyze(
            bitmap = bitmap,
            query = query,
            profile = profile,
            vision = vision,
            kaggle = kaggle,
            settings = settings,
            imagePath = savedImgPath
        )

        _uiState.update {
            it.copy(
                analyzeStepIndex = 3,
                analyzeStepText = "4/4 · Sonuç sana uygun şekilde düzenleniyor…"
            )
        }

        val enrichedKaggle = kaggleEngine.matchInsight(
            query = query,
            vision = vision,
            questions = result.questions.map { it.question }
        )
        val mergedKaggle = result.kaggleInsight?.let { aiK ->
            enrichedKaggle.copy(
                domain = aiK.domain.ifBlank { enrichedKaggle.domain },
                slug = aiK.slug.ifBlank { enrichedKaggle.slug },
                url = aiK.url.ifBlank { enrichedKaggle.url },
                metricName = aiK.metricName.ifBlank { enrichedKaggle.metricName },
                interpretation = aiK.interpretation.ifBlank { enrichedKaggle.interpretation },
                datasetOverview = aiK.datasetOverview.ifBlank { enrichedKaggle.datasetOverview },
                keyColumns = aiK.keyColumns.ifEmpty { enrichedKaggle.keyColumns },
                projectTitle = aiK.projectTitle.ifBlank { enrichedKaggle.projectTitle },
                projectRoadmap = aiK.projectRoadmap.ifEmpty { enrichedKaggle.projectRoadmap },
                kaggleQueries = aiK.kaggleQueries.ifEmpty { enrichedKaggle.kaggleQueries },
                questionDatasets = aiK.questionDatasets.ifEmpty { enrichedKaggle.questionDatasets }
            )
        } ?: enrichedKaggle
        val finalResult = result.copy(kaggleInsight = mergedKaggle)
        val updatedHistory = withContext(Dispatchers.IO) { historyStore.saveObservation(finalResult) }

        _uiState.update {
            it.copy(
                isAnalyzing = false,
                currentResult = finalResult,
                history = updatedHistory
            )
        }

        if (profile == UserProfile.ELDER_60 && settings.autoSpeakElder) {
            speakCurrentResult()
        }
    }

    fun cycleTtsSpeed() {
        val nextOverride = when (_uiState.value.ttsSpeedOverride) {
            null -> 1.15f
            1.15f -> 0.85f
            0.85f -> 1.0f
            else -> 1.15f
        }
        _uiState.update { it.copy(ttsSpeedOverride = nextOverride) }
        if (ttsManager.isSpeaking.value) {
            speakCurrentResult()
        }
    }

    fun speakCurrentResult() {
        val res = _uiState.value.currentResult ?: return
        val profile = _uiState.value.activeProfile
        val summary = (res.profileAdaptiveSummary[profile.name] ?: res.oneLineSummary).trim().trimEnd('.')
        val title = res.title.trim().trimEnd('.')
        val steps = res.solution.steps
            .map { it.trim().trimEnd('.') }
            .filter { it.isNotBlank() }
            .take(3)
        val script = buildString {
            if (title.isNotBlank()) {
                append(title)
                append(". ")
            }
            if (summary.isNotBlank()) {
                append(summary)
                append(".")
            }
            if (steps.isNotEmpty()) {
                if (isNotEmpty()) append(" ")
                append("Önerilen adımlar: ")
                append(steps.joinToString(". "))
                append(".")
            }
        }
        val speechStyle = when (profile) {
            UserProfile.ELDER_60 -> "warm, calm, clear, unhurried Turkish narrator"
            UserProfile.CHILD -> "warm, cheerful, friendly Turkish storyteller"
            UserProfile.QUICK_20S -> "crisp, clear, natural Turkish narrator"
            UserProfile.DEEP_SCIENCE -> "warm, articulate, documentary-style Turkish narrator"
        }
        val naturalRate = when (profile) {
            UserProfile.ELDER_60 -> 0.88f
            UserProfile.CHILD -> 0.94f
            else -> 0.98f
        }
        val activeRate = _uiState.value.ttsSpeedOverride ?: naturalRate
        val effectiveKey = _uiState.value.settings.geminiApiKey.trim()
            .ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
        ttsManager.speakNatural(
            text = script,
            rate = activeRate,
            apiKey = effectiveKey,
            style = speechStyle
        )
    }

    fun askFollowUpOnCurrentPhoto(followUpQuery: String) {
        val trimmed = followUpQuery.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Önce devam sorunu yaz") }
            return
        }
        val current = _uiState.value.currentResult
        val bmp = _uiState.value.currentBitmap
        val contextualQuery = "Önceki analiz (${current?.title.orEmpty()}) hakkında devam sorusu: $trimmed"
        viewModelScope.launch {
            runAnalysisPipeline(bitmap = bmp, query = contextualQuery, simulatedVision = null)
        }
    }

    fun sendCurrentPhotoToCompareA(): Boolean {
        val bmp = _uiState.value.currentBitmap ?: return false
        ttsManager.stop()
        _uiState.update {
            it.copy(
                compareBitmapA = bmp,
                compareResult = null,
                currentResult = null,
                snackbarMessage = "Fotoğraf Kıyasla A yuvasına eklendi"
            )
        }
        return true
    }

    fun swapCompareImages() {
        _uiState.update { state ->
            if (state.compareBitmapA == null && state.compareBitmapB == null) {
                state
            } else {
                state.copy(
                    compareBitmapA = state.compareBitmapB,
                    compareBitmapB = state.compareBitmapA,
                    compareResult = if (state.compareBitmapA != null && state.compareBitmapB != null) null else state.compareResult,
                    snackbarMessage = "A ve B yer değiştirildi"
                )
            }
        }
    }

    fun clearCompare() {
        _uiState.update {
            it.copy(
                compareBitmapA = null,
                compareBitmapB = null,
                compareResult = null,
                snackbarMessage = "Kıyaslama sıfırlandı"
            )
        }
    }

    fun setCompareImage(isSlotA: Boolean, uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { decodeBitmapFromUri(uri) }
            if (bmp == null) {
                _uiState.update { it.copy(snackbarMessage = "Fotoğraf yüklenemedi") }
                return@launch
            }
            _uiState.update {
                if (isSlotA) it.copy(compareBitmapA = bmp, compareResult = null)
                else it.copy(compareBitmapB = bmp, compareResult = null)
            }
        }
    }

    fun runCompare(goal: String) {
        val a = _uiState.value.compareBitmapA
        val b = _uiState.value.compareBitmapB
        if (a == null || b == null) {
            _uiState.update { it.copy(snackbarMessage = "Önce A ve B fotoğraflarını seç") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isComparing = true) }
            val vA = visionEngine.analyze(a)
            val vB = visionEngine.analyze(b)
            val res = geminiClient.compare(a, b, vA, vB, goal, _uiState.value.settings)
            _uiState.update { it.copy(isComparing = false, compareResult = res) }
        }
    }

    suspend fun createPosterFile(): File? = withContext(Dispatchers.Default) {
        val res = _uiState.value.currentResult ?: return@withContext null
        posterGenerator.generatePoster(res, _uiState.value.currentBitmap)
    }

    suspend fun createKaggleZipFile(): File? = withContext(Dispatchers.IO) {
        val items = _uiState.value.history
        if (items.isEmpty()) return@withContext null
        kaggleEngine.exportKaggleZip(items)
    }

    private fun decodeBitmapFromUri(uri: Uri): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxDim / sample > 1600) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null

        val rotationDegrees = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        if (rotationDegrees == 0f) raw
        else {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated != raw) raw.recycle()
            rotated
        }
    }.getOrNull()

    override fun onCleared() {
        ttsManager.shutdown()
        super.onCleared()
    }
}
