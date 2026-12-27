package com.aslen.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aslen.app.BuildConfig
import com.aslen.app.ai.GeminiFlashClient
import com.aslen.app.ai.Topic3DRenderEngine
import com.aslen.app.audio.TurkishTtsManager
import com.aslen.app.data.AslenSeedExamples
import com.aslen.app.data.KaggleReferenceEngine
import com.aslen.app.data.LocalHistoryStore
import com.aslen.app.export.PosterGenerator
import com.aslen.app.model.*
import com.aslen.app.update.AppUpdateManager
import com.aslen.app.update.AppUpdateState
import com.aslen.app.vision.OnDeviceVisionEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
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
    val compareGoal: String = "",
    val isComparing: Boolean = false,
    val compareResult: CompareResult? = null,
    val compareError: String? = null,
    val checkedStepsByResult: Map<String, Set<Int>> = emptyMap(),
    val isReplayingOnboarding: Boolean = false,
    val isExportingZip: Boolean = false,
    val isScanningKaggle: Boolean = false,
    val ttsSpeedOverride: Float? = null,
    val isTestingApiKey: Boolean = false,
    val apiKeyTestOk: Boolean? = null,
    val apiKeyTestMessage: String? = null,
    val update: AppUpdateState = AppUpdateState(),
    val snackbarMessage: String? = null
)

class AslenViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val visionEngine = OnDeviceVisionEngine()
    private val kaggleEngine = KaggleReferenceEngine(context)
    private val geminiClient = GeminiFlashClient()
    private val topic3dEngine = Topic3DRenderEngine(context)
    private val historyStore = LocalHistoryStore(context)
    private val posterGenerator = PosterGenerator(context)
    val ttsManager = TurkishTtsManager(context)

    private val _uiState = MutableStateFlow(AslenUiState())
    val uiState: StateFlow<AslenUiState> = _uiState

    /** Bildirim izni gerekirse ekran katmanının izin istemesi için bağlanan geri çağrı. */
    @Volatile
    var onNotificationPermissionNeeded: (() -> Unit)? = null

    private val updateManager: AppUpdateManager by lazy {
        AppUpdateManager(application.applicationContext, BuildConfig.VERSION_NAME) { next ->
            _uiState.update { it.copy(update = next) }
        }.also { mgr ->
            mgr.onNotificationPermissionNeeded = {
                val cb = onNotificationPermissionNeeded
                if (cb != null) Handler(Looper.getMainLooper()).post { cb() }
            }
        }
    }
    private var updateJob: Job? = null

    private var analysisJob: Job? = null
    private var compareJob: Job? = null
    private var kaggleScanJob: Job? = null
    private var topic3dJob: Job? = null
    private var analysisGeneration = 0L
    private var compareGeneration = 0L
    private var apiKeyTestGeneration = 0L

    init {
        viewModelScope.launch {
            val (savedSettings, savedHistory) = withContext(Dispatchers.IO) {
                historyStore.cleanupTempCache()
                val loadedSettings = historyStore.loadSettings()
                val loadedHistory = historyStore.loadHistory()
                val finalHistory = if (!historyStore.hasSeededExamples()) {
                    val seeded = if (loadedHistory.isEmpty()) {
                        runCatching {
                            historyStore.seedInitialHistory(AslenSeedExamples.buildSeedExamples())
                        }.getOrElse { loadedHistory }
                    } else {
                        loadedHistory
                    }
                    historyStore.markSeededExamples()
                    seeded
                } else {
                    loadedHistory
                }
                loadedSettings to finalHistory
            }
            _uiState.update {
                it.copy(
                    settings = savedSettings,
                    activeProfile = savedSettings.selectedProfile,
                    history = savedHistory
                )
            }
        }
        viewModelScope.launch {
            ttsManager.statusMessage.collectLatest { msg ->
                if (!msg.isNullOrBlank()) {
                    _uiState.update { it.copy(snackbarMessage = msg) }
                    ttsManager.consumeStatusMessage()
                }
            }
        }
        // Açılışta sessiz güncelleme denetimi: yeni sürüm varsa bildirim düşer, ayarlardaki kart dolar.
        viewModelScope.launch {
            delay(2500)
            if (updateManager.shouldAutoCheck()) {
                runUpdateCheck(manual = false)
            }
        }
    }

    private suspend fun runUpdateCheck(manual: Boolean) {
        if (_uiState.value.update.status == AppUpdateState.STATUS_DOWNLOADING) return
        updateManager.check(manual)
        val after = updateManager.current()
        if (manual) {
            val msg = when (after.status) {
                AppUpdateState.STATUS_AVAILABLE -> "Yeni sürüm bulundu: v${after.latestVersion}"
                AppUpdateState.STATUS_UP_TO_DATE -> "Aslen güncel: v${after.currentVersion}"
                AppUpdateState.STATUS_ERROR -> after.message.ifBlank { "Güncelleme denetlenemedi" }
                else -> after.message
            }
            _uiState.update { it.copy(snackbarMessage = msg) }
        }
    }

    /** Ayarlar > Güncellemeler: elle sürüm denetimi (sonuç snackbar ve kartta görünür). */
    fun checkForUpdates() {
        if (updateJob?.isActive == true) return
        updateJob = viewModelScope.launch { runUpdateCheck(manual = true) }
    }

    /** Yeni sürümü indirir, doğrular ve kurulum akışını başlatır; hazır dosya varsa doğrudan kurar. */
    fun downloadAndInstallUpdate() {
        if (updateJob?.isActive == true) return
        val status = _uiState.value.update.status
        updateJob = viewModelScope.launch {
            if (status == AppUpdateState.STATUS_READY ||
                status == AppUpdateState.STATUS_PERMISSION_REQUIRED ||
                status == AppUpdateState.STATUS_INSTALLING
            ) {
                withContext(Dispatchers.IO) { updateManager.installReady() }
            } else {
                val file = updateManager.downloadLatest()
                if (file != null) {
                    withContext(Dispatchers.IO) { updateManager.installReady() }
                }
            }
        }
    }

    /** Kurulum izni verildikten sonra indirilen güncellemeyi kurar. */
    fun installUpdate() {
        if (updateJob?.isActive == true) return
        updateJob = viewModelScope.launch {
            withContext(Dispatchers.IO) { updateManager.installReady() }
        }
    }

    fun selectProfile(profile: UserProfile) {
        val prevResult = _uiState.value.currentResult
        val updatedSettings = _uiState.value.settings.copy(selectedProfile = profile)
        viewModelScope.launch(Dispatchers.IO) {
            historyStore.saveSettings(updatedSettings)
        }
        _uiState.update {
            it.copy(
                activeProfile = profile,
                settings = updatedSettings,
                ttsSpeedOverride = null,
                currentResult = it.currentResult?.copy(profileUsed = profile)
            )
        }
        if (profile == UserProfile.DEEP_SCIENCE && prevResult != null && prevResult.kaggleInsight == null) {
            scanKaggleForCurrentResult()
        }
    }

    fun scanKaggleForCurrentResult() {
        val target = _uiState.value.currentResult ?: return
        if (_uiState.value.isScanningKaggle) return
        val targetId = target.id
        kaggleScanJob?.cancel()
        kaggleScanJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanningKaggle = true) }
            try {
                val labelQueries = target.vision.labels
                    .map { it.substringBefore(" (").trim() }
                    .filter { it.length >= 3 }
                    .take(2)
                val titleQuery = target.title
                    .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
                    .trim()
                    .split(Regex("\\s+"))
                    .take(4)
                    .joinToString(" ")
                val inputQuery = target.inputQuery
                    .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
                    .trim()
                    .split(Regex("\\s+"))
                    .take(4)
                    .joinToString(" ")
                val searchQueries = (listOf(titleQuery, inputQuery) + labelQueries)
                    .filter { it.length >= 3 }
                    .distinct()
                    .take(4)

                val settings = _uiState.value.settings
                val effectiveSettings = if (settings.offlineOnly) {
                    settings.copy(geminiApiKey = "", workerUrl = "", kaggleApiToken = "")
                } else {
                    settings
                }
                kaggleEngine.authToken = effectiveSettings.kaggleApiToken
                // Ana analizle aynı canlı keşif + soruya özel rehber hattı; eski genel "indir, böl, model kur" adımları yok.
                val insight = geminiClient.rebuildKaggleInsight(
                    title = target.title,
                    query = target.inputQuery.ifBlank { target.title },
                    profile = _uiState.value.activeProfile,
                    vision = target.vision,
                    questions = target.questions,
                    settings = effectiveSettings,
                    kaggleEngine = kaggleEngine,
                    explicitQueries = searchQueries.ifEmpty { listOf(target.title) }
                )
                if (_uiState.value.currentResult?.id != targetId) return@launch

                val updatedResult = target.copy(kaggleInsight = insight)
                val savedHistory = withContext(Dispatchers.IO) {
                    runCatching { historyStore.saveObservation(updatedResult) }.getOrNull()
                }
                _uiState.update { state ->
                    state.copy(
                        isScanningKaggle = false,
                        currentResult = if (state.currentResult?.id == targetId) updatedResult else state.currentResult,
                        history = savedHistory ?: state.history,
                        snackbarMessage = "Kaggle verileri güncellendi (${insight.questionDatasets.size} eşleşme)"
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (_uiState.value.currentResult?.id == targetId) {
                    _uiState.update {
                        it.copy(
                            isScanningKaggle = false,
                            snackbarMessage = "Kaggle taraması başarısız. Bağlantını kontrol edip tekrar dene."
                        )
                    }
                }
            }
        }
    }

    fun updateSettings(settings: AppSettings) {
        val current = _uiState.value.settings
        val normalizedKey = GeminiApiKey.normalize(settings.geminiApiKey)
        val keyRejected = normalizedKey.isNotEmpty() && !GeminiApiKey.isValid(normalizedKey)
        val sanitized = settings.copy(
            geminiApiKey = when {
                normalizedKey.isEmpty() -> ""
                keyRejected -> current.geminiApiKey
                else -> normalizedKey
            },
            kaggleApiToken = normalizeKaggleTokenInput(settings.kaggleApiToken),
            workerUrl = settings.workerUrl.trim(),
            geminiModel = normalizeGeminiModel(settings.geminiModel)
        )
        kaggleEngine.authToken = sanitized.kaggleApiToken
        // Ayar değişince önceki anahtara ait test sonucu/isteği geçersiz olur.
        apiKeyTestGeneration += 1
        viewModelScope.launch(Dispatchers.IO) {
            historyStore.saveSettings(sanitized)
        }
        _uiState.update {
            it.copy(
                settings = sanitized,
                activeProfile = sanitized.selectedProfile,
                snackbarMessage = if (keyRejected) GeminiApiKey.REQUIRED_MESSAGE else "Ayarlar kaydedildi",
                isTestingApiKey = false,
                apiKeyTestOk = if (keyRejected) false else null,
                apiKeyTestMessage = if (keyRejected) GeminiApiKey.REQUIRED_MESSAGE else null
            )
        }
    }

    /**
     * Ayarlar ekranındaki "Test et": taslak anahtarı (boşsa kayıtlı/derleme anahtarını) Google'a
     * tek küçük istekle doğrular. Sonuç sade Türkçe mesaj olarak snackbar ve durum alanına yazılır.
     */
    fun testApiKey(draftKey: String) {
        val gen = ++apiKeyTestGeneration
        val current = _uiState.value.settings
        val typed = GeminiApiKey.normalize(draftKey)
        val rawToTest = typed.ifEmpty {
            GeminiApiKey.resolve(current.geminiApiKey, BuildConfig.GEMINI_API_KEY).key
        }
        if (GeminiApiKey.validate(rawToTest) != null) {
            val msg = GeminiApiKey.REQUIRED_MESSAGE
            _uiState.update {
                it.copy(
                    isTestingApiKey = false,
                    apiKeyTestOk = false,
                    apiKeyTestMessage = msg,
                    snackbarMessage = msg
                )
            }
            return
        }
        _uiState.update { it.copy(isTestingApiKey = true, apiKeyTestOk = null, apiKeyTestMessage = null) }
        viewModelScope.launch {
            val model = normalizeGeminiModel(current.geminiModel)
            val result = try {
                geminiClient.testApiKey(rawToTest, model)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val info = GeminiApiErrorMapper.classify(t)
                ApiKeyTestResult(
                    ok = false,
                    message = info.userDetail,
                    isInvalidKey = info.isInvalidKey || info.isAuthError,
                    httpCode = info.httpCode
                )
            }
            // Bu arada ayarlar değiştiyse veya yeni bir test başladıysa eski sonucu gösterme.
            if (gen != apiKeyTestGeneration) return@launch
            _uiState.update {
                it.copy(
                    isTestingApiKey = false,
                    apiKeyTestOk = result.ok,
                    apiKeyTestMessage = result.message,
                    snackbarMessage = result.message
                )
            }
        }
    }

    fun updateAutoSpeakElder(enabled: Boolean) {
        val updated = _uiState.value.settings.copy(autoSpeakElder = enabled)
        viewModelScope.launch(Dispatchers.IO) {
            historyStore.saveSettings(updated)
        }
        _uiState.update {
            it.copy(
                settings = updated,
                snackbarMessage = if (enabled) "Otomatik sesli okuma açıldı" else "Otomatik sesli okuma kapatıldı"
            )
        }
    }

    fun updateDefaultProfile(profile: UserProfile) {
        selectProfile(profile)
        _uiState.update { it.copy(snackbarMessage = "Varsayılan mod: ${profile.title}") }
    }

    fun completeOnboarding() {
        val updatedSettings = _uiState.value.settings.copy(hasCompletedOnboarding = true)
        viewModelScope.launch(Dispatchers.IO) {
            historyStore.saveSettings(updatedSettings)
        }
        _uiState.update { it.copy(settings = updatedSettings, isReplayingOnboarding = false) }
    }

    fun replayOnboarding() {
        _uiState.update { it.copy(isReplayingOnboarding = true) }
    }

    fun dismissOnboardingReplay() {
        _uiState.update { it.copy(isReplayingOnboarding = false) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun cancelAnalysis() {
        analysisGeneration += 1
        analysisJob?.cancel()
        analysisJob = null
        _uiState.update {
            it.copy(
                isAnalyzing = false,
                analyzeStepIndex = 0,
                analyzeStepText = "",
                currentBitmap = if (it.currentResult == null) null else it.currentBitmap,
                snackbarMessage = "Analiz iptal edildi"
            )
        }
    }

    fun updateSettingsFromBridge(
        apiKey: String?,
        clearApiKey: Boolean,
        workerUrl: String?,
        offlineOnly: Boolean?,
        selectedProfile: UserProfile?,
        geminiModel: String? = null,
        kaggleToken: String? = null,
        clearKaggleToken: Boolean = false
    ) {
        val current = _uiState.value.settings
        val rawKaggleToken = when {
            clearKaggleToken -> ""
            kaggleToken != null -> normalizeKaggleTokenInput(kaggleToken)
            else -> current.kaggleApiToken
        }
        val nextKaggleToken = if (rawKaggleToken.isEmpty()) "" else rawKaggleToken
        val rawKey = when {
            clearApiKey -> ""
            apiKey != null -> GeminiApiKey.normalize(apiKey)
            else -> current.geminiApiKey
        }
        val keyRejected = rawKey.isNotEmpty() && !GeminiApiKey.isValid(rawKey)
        val nextKey = when {
            rawKey.isEmpty() -> ""
            keyRejected -> current.geminiApiKey
            else -> rawKey
        }
        val nextWorker = workerUrl?.trim() ?: current.workerUrl
        val nextOffline = offlineOnly ?: current.offlineOnly
        val nextProfile = selectedProfile ?: current.selectedProfile
        val nextModel = normalizeGeminiModel(geminiModel ?: current.geminiModel)
        if (keyRejected) {
            // Biçimi bozuk anahtarı kaydetme; diğer ayarları koru ve tek sade mesajı göster.
            apiKeyTestGeneration += 1
            val updated = current.copy(
                workerUrl = nextWorker,
                offlineOnly = nextOffline,
                selectedProfile = nextProfile,
                geminiModel = nextModel,
                kaggleApiToken = nextKaggleToken
            )
            viewModelScope.launch(Dispatchers.IO) {
                historyStore.saveSettings(updated)
            }
            _uiState.update {
                it.copy(
                    settings = updated,
                    activeProfile = updated.selectedProfile,
                    isTestingApiKey = false,
                    apiKeyTestOk = false,
                    apiKeyTestMessage = GeminiApiKey.REQUIRED_MESSAGE,
                    snackbarMessage = GeminiApiKey.REQUIRED_MESSAGE
                )
            }
            return
        }
        updateSettings(
            current.copy(
                geminiApiKey = nextKey,
                workerUrl = nextWorker,
                offlineOnly = nextOffline,
                selectedProfile = nextProfile,
                geminiModel = nextModel,
                kaggleApiToken = nextKaggleToken
            )
        )
    }

    private fun normalizeKaggleTokenInput(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.length < 12 || trimmed.contains("...") || trimmed.contains(' ')) "" else trimmed
    }

    fun clearCurrentResult() {
        closeResult()
    }

    fun openHistoryResult(id: String) {
        val item = _uiState.value.history.firstOrNull { it.id == id } ?: return
        openFromHistory(item)
    }

    fun clearHistory() {
        analysisGeneration += 1
        analysisJob?.cancel()
        analysisJob = null
        kaggleScanJob?.cancel()
        kaggleScanJob = null
        topic3dJob?.cancel()
        topic3dJob = null
        ttsManager.stop()
        viewModelScope.launch {
            val cleared = withContext(Dispatchers.IO) {
                runCatching { historyStore.clearHistory() }
            }
            if (cleared.isFailure) {
                _uiState.update {
                    it.copy(snackbarMessage = "Geçmiş temizlenemedi")
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    history = emptyList(),
                    currentResult = null,
                    currentBitmap = null,
                    checkedStepsByResult = emptyMap(),
                    snackbarMessage = "Geçmiş temizlendi"
                )
            }
        }
    }

    fun closeResult() {
        analysisGeneration += 1
        analysisJob?.cancel()
        analysisJob = null
        kaggleScanJob?.cancel()
        kaggleScanJob = null
        ttsManager.stop()
        _uiState.update {
            it.copy(
                isAnalyzing = false,
                isScanningKaggle = false,
                currentResult = null,
                currentBitmap = null
            )
        }
    }

    fun openFromHistory(item: AnalysisResult) {
        analysisGeneration += 1
        analysisJob?.cancel()
        analysisJob = null
        ttsManager.stop()
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                item.imagePath?.let { path -> decodeBitmapFromFile(File(path)) }
            }
            _uiState.update {
                it.copy(
                    isAnalyzing = false,
                    currentResult = item,
                    currentBitmap = bmp
                )
            }
        }
    }

    fun deleteFromHistory(id: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                runCatching { historyStore.deleteObservation(id) }
            }
            if (updated.isFailure) {
                _uiState.update {
                    it.copy(snackbarMessage = "Kayıt silinemedi: geçmiş dosyası okunamadı")
                }
                return@launch
            }
            val newHistory = updated.getOrThrow()
            _uiState.update { state ->
                state.copy(
                    history = newHistory,
                    currentResult = if (state.currentResult?.id == id) null else state.currentResult,
                    currentBitmap = if (state.currentResult?.id == id) null else state.currentBitmap,
                    checkedStepsByResult = state.checkedStepsByResult - id,
                    snackbarMessage = "Kayıt silindi"
                )
            }
        }
    }

    fun toggleActionStep(resultId: String, stepIndex: Int) {
        _uiState.update { state ->
            val currentSet = state.checkedStepsByResult[resultId].orEmpty()
            val updatedSet = if (stepIndex in currentSet) currentSet - stepIndex else currentSet + stepIndex
            state.copy(checkedStepsByResult = state.checkedStepsByResult + (resultId to updatedSet))
        }
    }

    fun updateCompareGoal(goal: String) {
        _uiState.update { it.copy(compareGoal = goal) }
    }

    fun analyzeImageUri(uri: Uri, query: String) {
        val gen = ++analysisGeneration
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzing = true,
                    analyzeStepIndex = 0,
                    analyzeStepText = "1/4 · Fotoğraf hazırlanıyor…"
                )
            }
            val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(uri) }
            if (gen != analysisGeneration) return@launch
            if (bitmap == null) {
                _uiState.update { it.copy(isAnalyzing = false, snackbarMessage = "Fotoğraf okunamadı") }
                return@launch
            }
            runAnalysisPipeline(gen = gen, bitmap = bitmap, query = query, baseVision = null)
        }
    }

    fun analyzeTextOnly(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Bir soru veya iddia yaz") }
            return
        }
        val gen = ++analysisGeneration
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            runAnalysisPipeline(gen = gen, bitmap = null, query = trimmed, baseVision = null)
        }
    }

    fun askFollowUpOnCurrentPhoto(followUpQuery: String) {
        val trimmed = followUpQuery.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Önce devam sorunu yaz") }
            return
        }
        val current = _uiState.value.currentResult
        val bmp = _uiState.value.currentBitmap
        val safeTitle = current?.title?.trim().orEmpty()
            .let { AnalysisTextSanitizer.cleanText(it, "") }
            .takeIf { it.isNotBlank() }
        val safeSummary = current?.oneLineSummary?.trim().orEmpty()
            .let { AnalysisTextSanitizer.cleanText(it, "") }
            .takeIf { it.isNotBlank() }
        val priorContext = buildString {
            append("Önceki analiz")
            safeTitle?.let { append(" (${it.take(60)})") }
            safeSummary?.let { append(" — özet: ${it.take(180)}") }
            append(". Devam sorusu: ")
            append(trimmed)
        }
        val preservedVision = if (bmp == null) current?.vision else null
        val gen = ++analysisGeneration
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            runAnalysisPipeline(gen = gen, bitmap = bmp, query = priorContext, baseVision = preservedVision)
        }
    }

    private suspend fun runAnalysisPipeline(
        gen: Long,
        bitmap: Bitmap?,
        query: String,
        baseVision: VisionSummary?
    ) {
        ttsManager.stop()
        val profile = _uiState.value.activeProfile
        val settings = _uiState.value.settings

        _uiState.update {
            it.copy(
                isAnalyzing = true,
                analyzeStepIndex = 0,
                analyzeStepText = if (bitmap != null) "1/4 · Fotoğraf inceleniyor…" else "1/4 · Sorun inceleniyor…",
                currentBitmap = bitmap
            )
        }

        try {
            val vision = when {
                bitmap != null -> visionEngine.analyze(bitmap)
                baseVision != null -> baseVision
                else -> VisionSummary(hasImage = false, colorNote = "Metin tabanlı bilimsel analiz.")
            }
            if (gen != analysisGeneration) return

            _uiState.update {
                it.copy(
                    analyzeStepIndex = 1,
                    analyzeStepText = "2/4 · Cevap ve sorular hazırlanıyor…"
                )
            }

            val obsId = UUID.randomUUID().toString().take(8)
            val savedImgPath = bitmap?.let {
                withContext(Dispatchers.IO) { historyStore.saveThumbnail(it, obsId) }
            }

            val effectiveSettings = if (settings.offlineOnly) {
                settings.copy(geminiApiKey = "", workerUrl = "", kaggleApiToken = "")
            } else {
                settings
            }
            // Konu fotoğrafı artık API anahtarı gerektirmez: serbest lisanslı web görseli denenir,
            // bulunamazsa arayüz mevcut yerel stüdyo görsellerine düşer.
            val canGenerateTopic3d = !settings.offlineOnly
            val initialRenderTopic = query
                .takeIf { it.isNotBlank() && !it.contains("Devam sorusu:", ignoreCase = true) }
            val cachedInitialRenderPath = initialRenderTopic?.let { topic3dEngine.getCachedRenderPath(it) }
            val preflightRenderDeferred: Deferred<String?>? = if (
                cachedInitialRenderPath == null &&
                !initialRenderTopic.isNullOrBlank() &&
                canGenerateTopic3d
            ) {
                viewModelScope.async(Dispatchers.IO) {
                    topic3dEngine.getOrGenerateRenderPath(initialRenderTopic, effectiveSettings)
                }
            } else {
                null
            }

            kaggleEngine.authToken = effectiveSettings.kaggleApiToken
            val result = try {
                AnalysisTextSanitizer.sanitizeResult(
                    geminiClient.analyze(
                        obsId = obsId,
                        bitmap = bitmap,
                        query = query,
                        profile = profile,
                        vision = vision,
                        kaggleEngine = kaggleEngine,
                        settings = effectiveSettings,
                        imagePath = savedImgPath,
                        onProgress = { stepIdx, stepText ->
                            if (gen == analysisGeneration) {
                                _uiState.update {
                                    it.copy(
                                        analyzeStepIndex = stepIdx,
                                        analyzeStepText = stepText
                                    )
                                }
                            }
                        }
                    )
                )
            } catch (t: Throwable) {
                preflightRenderDeferred?.cancel()
                throw t
            }
            if (gen != analysisGeneration) {
                preflightRenderDeferred?.cancel()
                return@runAnalysisPipeline
            }

            val renderTopic = chooseRenderTopic(query, result.title)
            val immediateRenderPath = cachedInitialRenderPath
                ?: (if (preflightRenderDeferred?.isCompleted == true) runCatching { preflightRenderDeferred.await() }.getOrNull() else null)
                ?: topic3dEngine.getCachedRenderPath(renderTopic)
            val resultWithRender = if (immediateRenderPath != null) {
                result.copy(topic3dImagePath = immediateRenderPath)
            } else {
                result
            }

            val savedHistory = withContext(Dispatchers.IO) {
                runCatching { historyStore.saveObservation(resultWithRender) }.getOrNull()
            }
            if (gen != analysisGeneration) {
                preflightRenderDeferred?.cancel()
                return@runAnalysisPipeline
            }

            _uiState.update {
                it.copy(
                    isAnalyzing = false,
                    currentResult = resultWithRender,
                    history = savedHistory ?: it.history,
                    snackbarMessage = if (savedHistory == null) {
                        "Sonuç hazır ancak yerel geçmişe kaydedilemedi."
                    } else {
                        it.snackbarMessage
                    }
                )
            }

            if (immediateRenderPath == null && canGenerateTopic3d && renderTopic.isNotBlank()) {
                val targetId = resultWithRender.id
                topic3dJob?.cancel()
                topic3dJob = viewModelScope.launch(Dispatchers.IO) {
                    val generatedPath = when {
                        preflightRenderDeferred != null -> preflightRenderDeferred.await()
                        else -> topic3dEngine.getOrGenerateRenderPath(renderTopic, effectiveSettings)
                    } ?: return@launch

                    val currentState = _uiState.value
                    val stillCurrent = currentState.currentResult?.id == targetId
                    val existingInHistory = currentState.history.firstOrNull { it.id == targetId }
                    if (!stillCurrent && existingInHistory == null) return@launch

                    val baseItem = if (stillCurrent) currentState.currentResult!! else existingInHistory!!
                    val updatedItem = baseItem.copy(topic3dImagePath = generatedPath)
                    val updatedHistory = if (existingInHistory != null) {
                        runCatching { historyStore.saveObservation(updatedItem) }.getOrNull()
                    } else {
                        null
                    }
                    _uiState.update { state ->
                        state.copy(
                            currentResult = if (state.currentResult?.id == targetId) updatedItem else state.currentResult,
                            history = updatedHistory ?: state.history.map {
                                if (it.id == targetId) updatedItem else it
                            }
                        )
                    }
                }
            } else {
                preflightRenderDeferred?.cancel()
            }

            if (profile == UserProfile.ELDER_60 && settings.autoSpeakElder) {
                speakCurrentResult()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            if (gen == analysisGeneration) {
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        snackbarMessage = "Analiz tamamlanamadı. Lütfen tekrar dene."
                    )
                }
            }
        }
    }

    fun cycleTtsSpeed() {
        val currentRate = _uiState.value.ttsSpeedOverride ?: _uiState.value.activeProfile.ttsRate
        val nextOverride = when {
            currentRate < 0.95f -> 1.0f
            currentRate < 1.08f -> 1.15f
            else -> 0.85f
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
        val activeRate = _uiState.value.ttsSpeedOverride ?: profile.ttsRate
        val currentSettings = _uiState.value.settings
        val effectiveKey = if (currentSettings.offlineOnly) {
            ""
        } else {
            GeminiApiKey.resolve(currentSettings.geminiApiKey, BuildConfig.GEMINI_API_KEY).key
        }
        ttsManager.speakNatural(
            text = script,
            rate = activeRate,
            apiKey = effectiveKey,
            style = speechStyle
        )
    }

    fun sendCurrentPhotoToCompareA(): Boolean {
        val bmp = _uiState.value.currentBitmap ?: return false
        analysisGeneration += 1
        analysisJob?.cancel()
        analysisJob = null
        compareGeneration += 1
        compareJob?.cancel()
        compareJob = null
        ttsManager.stop()
        _uiState.update {
            it.copy(
                isAnalyzing = false,
                isComparing = false,
                compareBitmapA = bmp,
                compareResult = null,
                compareError = null,
                currentResult = null,
                currentBitmap = null,
                snackbarMessage = "Fotoğraf Kıyasla A yuvasına eklendi"
            )
        }
        return true
    }

    fun swapCompareImages() {
        compareGeneration += 1
        compareJob?.cancel()
        compareJob = null
        _uiState.update { state ->
            if (state.compareBitmapA == null && state.compareBitmapB == null) {
                state
            } else {
                state.copy(
                    isComparing = false,
                    compareBitmapA = state.compareBitmapB,
                    compareBitmapB = state.compareBitmapA,
                    compareResult = null,
                    compareError = null,
                    snackbarMessage = "A ve B yer değiştirildi"
                )
            }
        }
    }

    fun removeCompareImage(isSlotA: Boolean) {
        compareGeneration += 1
        compareJob?.cancel()
        compareJob = null
        _uiState.update { state ->
            if (isSlotA) {
                state.copy(isComparing = false, compareBitmapA = null, compareResult = null, compareError = null)
            } else {
                state.copy(isComparing = false, compareBitmapB = null, compareResult = null, compareError = null)
            }
        }
    }

    fun clearCompare() {
        compareGeneration += 1
        compareJob?.cancel()
        compareJob = null
        _uiState.update {
            it.copy(
                isComparing = false,
                compareBitmapA = null,
                compareBitmapB = null,
                compareGoal = "",
                compareResult = null,
                compareError = null,
                snackbarMessage = "Kıyaslama sıfırlandı"
            )
        }
    }

    fun setCompareImage(isSlotA: Boolean, uri: Uri) {
        val gen = ++compareGeneration
        compareJob?.cancel()
        compareJob = viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { decodeBitmapFromUri(uri) }
            if (gen != compareGeneration) return@launch
            if (bmp == null) {
                _uiState.update { it.copy(isComparing = false, snackbarMessage = "Fotoğraf yüklenemedi") }
                return@launch
            }
            _uiState.update {
                if (isSlotA) it.copy(isComparing = false, compareBitmapA = bmp, compareResult = null, compareError = null)
                else it.copy(isComparing = false, compareBitmapB = bmp, compareResult = null, compareError = null)
            }
        }
    }

    fun runCompare(goal: String = _uiState.value.compareGoal) {
        val a = _uiState.value.compareBitmapA
        val b = _uiState.value.compareBitmapB
        if (a == null || b == null) {
            _uiState.update { it.copy(snackbarMessage = "Önce A ve B fotoğraflarını seç") }
            return
        }
        val gen = ++compareGeneration
        compareJob?.cancel()
        compareJob = viewModelScope.launch {
            _uiState.update { it.copy(isComparing = true, compareError = null, compareGoal = goal) }
            try {
                val vA = visionEngine.analyze(a)
                val vB = visionEngine.analyze(b)
                if (gen != compareGeneration) return@launch
                val currentSettings = _uiState.value.settings
                val effectiveSettings = if (currentSettings.offlineOnly) {
                    currentSettings.copy(geminiApiKey = "", workerUrl = "")
                } else {
                    currentSettings
                }
                val res = AnalysisTextSanitizer.sanitizeCompare(
                    geminiClient.compare(a, b, vA, vB, goal, effectiveSettings)
                )
                if (gen != compareGeneration) return@launch
                _uiState.update {
                    it.copy(
                        isComparing = false,
                        compareResult = res,
                        compareError = res.errorMessage
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (gen == compareGeneration) {
                    _uiState.update {
                        it.copy(
                            isComparing = false,
                            compareError = "Karşılaştırma tamamlanamadı. Lütfen tekrar dene."
                        )
                    }
                }
            }
        }
    }

    suspend fun createPosterFile(resultId: String? = null): File? = withContext(Dispatchers.Default) {
        val state = _uiState.value
        val target = when {
            !resultId.isNullOrBlank() && state.currentResult?.id == resultId -> state.currentResult
            !resultId.isNullOrBlank() -> state.history.firstOrNull { it.id == resultId }
            else -> state.currentResult
        } ?: return@withContext null
        val bmp = if (state.currentResult?.id == target.id && state.currentBitmap != null) {
            state.currentBitmap
        } else {
            target.imagePath?.let { path -> decodeBitmapFromFile(File(path)) }
        }
        runCatching { posterGenerator.generatePoster(target, bmp) }.getOrNull()
    }

    suspend fun createKaggleZipFile(): File? {
        val items = _uiState.value.history
        if (items.isEmpty() || _uiState.value.isExportingZip) return null
        _uiState.update { it.copy(isExportingZip = true) }
        return try {
            withContext(Dispatchers.IO) {
                runCatching { kaggleEngine.exportKaggleZip(items) }.getOrNull()
            }
        } finally {
            _uiState.update { it.copy(isExportingZip = false) }
        }
    }

    private fun decodeBitmapFromFile(file: File, maxDimTarget: Int = 1600): Bitmap? = runCatching {
        if (!file.exists()) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > maxDimTarget) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        applyExifOrientation(raw, orientation)
    }.getOrNull()

    private fun decodeBitmapFromUri(uri: Uri): Bitmap? {
        val tempFile = File.createTempFile("aslen_pick_", ".img", context.cacheDir)
        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || tempFile.length() <= 0L) null else decodeBitmapFromFile(tempFile)
        } catch (_: Throwable) {
            null
        } finally {
            tempFile.delete()
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
            else -> return bitmap
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed != bitmap) bitmap.recycle()
        return transformed
    }

    private fun chooseRenderTopic(query: String, title: String): String {
        val cleanQuery = query
            .takeIf { it.isNotBlank() && !it.contains("Devam sorusu:", ignoreCase = true) }
            ?.trim()
            ?.let { AnalysisTextSanitizer.cleanText(it, "") }
            .orEmpty()
        val cleanTitle = title.trim().let { AnalysisTextSanitizer.cleanText(it, "") }
        val genericTitles = setOf("Görsel & Bilimsel Analiz", "Görsel Analiz", "Analiz", AnalysisTextSanitizer.FALLBACK_ENGINE_LABEL)
        return when {
            cleanTitle.isNotBlank() && cleanTitle !in genericTitles -> cleanTitle
            cleanQuery.isNotBlank() -> cleanQuery
            else -> cleanTitle
        }
    }

    override fun onCleared() {
        analysisJob?.cancel()
        compareJob?.cancel()
        kaggleScanJob?.cancel()
        topic3dJob?.cancel()
        ttsManager.shutdown()
        visionEngine.close()
        kaggleEngine.close()
        topic3dEngine.close()
        super.onCleared()
    }
}
