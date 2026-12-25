package com.aslen.app

import com.aslen.app.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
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
}
