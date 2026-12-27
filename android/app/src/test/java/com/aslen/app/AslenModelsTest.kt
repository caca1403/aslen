package com.aslen.app

import com.aslen.app.audio.TurkishTtsManager
import com.aslen.app.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AslenModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun elderProfileUsesLargerFontAndSlowerTts() {
        assertTrue(UserProfile.ELDER_60.fontScale >= 1.20f)
        assertTrue(UserProfile.ELDER_60.ttsRate < 1.0f)
        assertTrue(UserProfile.QUICK_20S.ttsRate > 1.0f)
    }

    @Test
    fun analysisResultRoundTripSerialization() {
        val sample = AnalysisResult(
            id = "test0001",
            timestampMillis = 1_766_000_000_000L,
            title = "Sararan Yaprak",
            oneLineSummary = "Aşırı sulama kaynaklı kloroz.",
            profileUsed = UserProfile.QUICK_20S,
            mythCheck = MythCheck(
                claim = "Her gün sulamak bitkiyi canlandırır",
                verdict = MythVerdict.MYTH,
                explanation = "Kök çürümesine yol açar."
            )
        )
        val encoded = json.encodeToString(sample)
        val decoded = json.decodeFromString<AnalysisResult>(encoded)
        assertEquals(sample.id, decoded.id)
        assertEquals(MythVerdict.MYTH, decoded.mythCheck.verdict)
    }

    @Test
    fun defaultSettingsUseGemini38Flash() {
        assertEquals("gemini-3.8-flash", AppSettings().geminiModel)
    }

    @Test
    fun legacyModelsAutoMigrateToGemini38Flash() {
        assertEquals("gemini-3.8-flash", normalizeGeminiModel(""))
        assertEquals("gemini-3.8-flash", normalizeGeminiModel("   "))
        assertEquals("gemini-3.8-flash", normalizeGeminiModel("gemini-2.5-flash"))
        assertEquals("gemini-3.8-flash", normalizeGeminiModel("gemini-2.5-pro"))
        assertEquals("gemini-3.8-flash", normalizeGeminiModel("gemini-3.5-flash"))
        assertEquals("gemini-3.5-flash-lite", normalizeGeminiModel("gemini-3.5-flash-lite"))
        assertEquals("gemini-3.6-flash", normalizeGeminiModel("gemini-3.6-flash"))
        assertEquals("gemini-helium", normalizeGeminiModel("gemini-helium"))
    }

    @Test
    fun wavContainerDetectionDistinguishesRiffFromRawPcm() {
        val wavHeader = ByteArray(44)
        "RIFF".toByteArray(Charsets.US_ASCII).copyInto(wavHeader, 0)
        "WAVE".toByteArray(Charsets.US_ASCII).copyInto(wavHeader, 8)
        assertTrue(TurkishTtsManager.isWavContainer(wavHeader))

        val rawPcm = ByteArray(44) { 0x12 }
        assertFalse(TurkishTtsManager.isWavContainer(rawPcm))

        val shortBytes = ByteArray(8)
        assertFalse(TurkishTtsManager.isWavContainer(shortBytes))
    }

    @Test
    fun modelValidationRejectsPathInjectionAndChecksRemoteEngine() {
        assertTrue(isValidGeminiModelName("gemini-3.8-flash"))
        assertTrue(isValidGeminiModelName("gemini-helium"))
        assertFalse(isValidGeminiModelName("../secret"))
        assertFalse(isValidGeminiModelName("bad model!"))
        assertEquals("gemini-3.8-flash", normalizeGeminiModel("../../evil"))

        assertFalse(AppSettings().hasRemoteEngine())
        assertTrue(AppSettings(geminiApiKey = "aslen-valid-key-0123456789abcdef").hasRemoteEngine())
        assertFalse(AppSettings(geminiApiKey = "test-key").hasRemoteEngine())
        assertFalse(AppSettings(geminiApiKey = "AIza...").hasRemoteEngine())
        assertTrue(AppSettings().hasRemoteEngine(buildConfigWorker = "https://worker.example"))
    }

    @Test
    fun kaggleLiveFieldsDeserializeWithSafeDefaults() {
        val raw = """{"datasetId":"x/y","domain":"Test","slug":"x/y","url":"https://www.kaggle.com/datasets/x/y"}"""
        val decoded = json.decodeFromString<KaggleInsight>(raw)
        assertEquals("x/y", decoded.slug)
        assertFalse(decoded.isLiveVerified)
        assertEquals(0, decoded.downloadCount)
        assertTrue(decoded.histogramBins.isEmpty())
    }
}
