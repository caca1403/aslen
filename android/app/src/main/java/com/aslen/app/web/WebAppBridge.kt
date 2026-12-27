package com.aslen.app.web

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import com.aslen.app.BuildConfig
import com.aslen.app.model.AppSettings
import com.aslen.app.model.GeminiApiKey
import com.aslen.app.model.UserProfile
import com.aslen.app.ui.AslenViewModel
import org.json.JSONObject

/**
 * WebView içindeki `window.AslenNative` JavaScript köprüsü.
 * Tüm çağrılar arka plan JavaBridge iş parçacığından geldiği için
 * güvenli şekilde main thread'e aktarılır.
 */
class WebAppBridge(
    private val vm: AslenViewModel,
    private val onRequestInitialState: () -> Unit,
    private val onPickImage: (source: String) -> Unit,
    private val onPickCompareImage: (slot: String, source: String) -> Unit,
    private val onSharePoster: (resultId: String) -> Unit,
    private val onExportKaggleZip: () -> Unit,
    private val onOpenExternalUrl: (url: String) -> Unit
) {

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    @JavascriptInterface
    fun requestInitialState() = runOnMain {
        onRequestInitialState()
    }

    @JavascriptInterface
    fun pickImage(source: String) = runOnMain {
        val normalized = source.trim().lowercase()
        onPickImage(if (normalized == "camera") "camera" else "gallery")
    }

    @JavascriptInterface
    fun analyzeText(query: String) = runOnMain {
        vm.analyzeTextOnly(query)
    }

    @JavascriptInterface
    fun pickCompareImage(slot: String, source: String) = runOnMain {
        val normalizedSlot = if (slot.trim().uppercase() == "B") "B" else "A"
        val normalizedSource = if (source.trim().lowercase() == "camera") "camera" else "gallery"
        onPickCompareImage(normalizedSlot, normalizedSource)
    }

    @JavascriptInterface
    fun runCompare(goal: String) = runOnMain {
        vm.runCompare(goal)
    }

    @JavascriptInterface
    fun clearCompare() = runOnMain {
        vm.clearCompare()
    }

    @JavascriptInterface
    fun selectProfile(profileId: String) = runOnMain {
        val profile = parseProfile(profileId) ?: return@runOnMain
        vm.selectProfile(profile)
    }

    @JavascriptInterface
    fun openHistoryItem(id: String) = runOnMain {
        if (id.isNotBlank()) vm.openHistoryResult(id)
    }

    @JavascriptInterface
    fun deleteHistoryItem(id: String) = runOnMain {
        if (id.isNotBlank()) vm.deleteFromHistory(id)
    }

    @JavascriptInterface
    fun clearHistory() = runOnMain {
        vm.clearHistory()
    }

    @JavascriptInterface
    fun closeResult() = runOnMain {
        vm.clearCurrentResult()
    }

    @JavascriptInterface
    fun toggleActionStep(resultId: String, stepIndex: Int) = runOnMain {
        if (resultId.isNotBlank() && stepIndex >= 0) {
            vm.toggleActionStep(resultId, stepIndex)
        }
    }

    @JavascriptInterface
    fun scanKaggle() = runOnMain {
        vm.scanKaggleForCurrentResult()
    }

    @JavascriptInterface
    fun speak(text: String, rate: Float) = runOnMain {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return@runOnMain
        val safeRate = if (rate.isFinite()) rate.coerceIn(0.80f, 1.25f) else vm.uiState.value.activeProfile.ttsRate
        val effectiveKey = if (vm.uiState.value.settings.offlineOnly) {
            ""
        } else {
            GeminiApiKey.resolve(vm.uiState.value.settings.geminiApiKey, BuildConfig.GEMINI_API_KEY).key
        }
        val style = when (vm.uiState.value.activeProfile) {
            UserProfile.ELDER_60 -> "warm, calm, clear, unhurried Turkish narrator"
            UserProfile.CHILD -> "warm, cheerful, friendly Turkish storyteller"
            UserProfile.QUICK_20S -> "crisp, clear, natural Turkish narrator"
            UserProfile.DEEP_SCIENCE -> "warm, articulate, documentary-style Turkish narrator"
        }
        vm.ttsManager.speakNatural(
            text = cleaned,
            rate = safeRate,
            apiKey = effectiveKey,
            style = style
        )
    }

    @JavascriptInterface
    fun stopSpeak() = runOnMain {
        vm.ttsManager.stop()
    }

    @JavascriptInterface
    fun sharePoster(resultId: String) = runOnMain {
        onSharePoster(resultId.trim())
    }

    @JavascriptInterface
    fun exportKaggleZip() = runOnMain {
        onExportKaggleZip()
    }

    @JavascriptInterface
    fun openExternalUrl(url: String) = runOnMain {
        val trimmed = url.trim()
        if (isAllowedExternalUrl(trimmed)) {
            onOpenExternalUrl(trimmed)
        } else {
            vm.showMessage("Güvenli olmayan bağlantı engellendi")
        }
    }

    @JavascriptInterface
    fun completeOnboarding() = runOnMain {
        vm.completeOnboarding()
    }

    @JavascriptInterface
    fun replayOnboarding() = runOnMain {
        vm.replayOnboarding()
    }

    @JavascriptInterface
    fun testApiKey(draftKey: String) = runOnMain {
        vm.testApiKey(draftKey)
    }

    @JavascriptInterface
    fun checkForUpdates() = runOnMain {
        vm.checkForUpdates()
    }

    @JavascriptInterface
    fun downloadAndInstallUpdate() = runOnMain {
        vm.downloadAndInstallUpdate()
    }

    @JavascriptInterface
    fun installUpdate() = runOnMain {
        vm.installUpdate()
    }

    @JavascriptInterface
    fun saveSettings(jsonString: String) = runOnMain {
        val parsed = runCatching { JSONObject(jsonString) }.getOrNull()
        if (parsed == null) {
            vm.showMessage("Ayar verisi okunamadı")
            return@runOnMain
        }
        val clearKey = parsed.optBoolean("clearApiKey", false)
        val apiKey = if (parsed.has("apiKey") && !parsed.isNull("apiKey")) {
            parsed.optString("apiKey", "")
        } else {
            null
        }
        val workerUrl = if (parsed.has("workerUrl") && !parsed.isNull("workerUrl")) {
            parsed.optString("workerUrl", "")
        } else {
            null
        }
        val offlineOnly = if (parsed.has("offlineOnly") && !parsed.isNull("offlineOnly")) {
            parsed.optBoolean("offlineOnly", false)
        } else {
            null
        }
        val selectedProfile = if (parsed.has("selectedProfile") && !parsed.isNull("selectedProfile")) {
            parseProfile(parsed.optString("selectedProfile", ""))
        } else {
            null
        }
        val geminiModel = if (parsed.has("model") && !parsed.isNull("model")) {
            parsed.optString("model", "")
        } else {
            null
        }
        val clearKaggleToken = parsed.optBoolean("clearKaggleToken", false)
        val kaggleToken = if (parsed.has("kaggleToken") && !parsed.isNull("kaggleToken")) {
            parsed.optString("kaggleToken", "")
        } else {
            null
        }
        vm.updateSettingsFromBridge(
            apiKey = apiKey,
            clearApiKey = clearKey,
            workerUrl = workerUrl,
            offlineOnly = offlineOnly,
            selectedProfile = selectedProfile,
            geminiModel = geminiModel,
            kaggleToken = kaggleToken,
            clearKaggleToken = clearKaggleToken
        )
    }

    companion object {
        /** Arayüz durumunda gösterilecek "API anahtarı kullanılabilir mi?" bilgisi (anahtar değeri dışarı verilmez). */
        fun hasUsableGeminiKey(settings: AppSettings, buildConfigKey: String = BuildConfig.GEMINI_API_KEY): Boolean =
            GeminiApiKey.resolve(settings.geminiApiKey, buildConfigKey).isValid

        fun parseProfile(raw: String?): UserProfile? {
            if (raw.isNullOrBlank()) return null
            return UserProfile.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        }

        fun isAllowedExternalUrl(url: String): Boolean {
            val lower = url.trim().lowercase()
            return lower.startsWith("https://") || lower.startsWith("http://")
        }
    }
}
