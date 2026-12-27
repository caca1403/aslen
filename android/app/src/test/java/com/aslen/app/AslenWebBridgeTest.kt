package com.aslen.app

import com.aslen.app.data.AslenSeedExamples
import com.aslen.app.model.AppSettings
import com.aslen.app.model.UserProfile
import com.aslen.app.web.AslenStateJsonSerializer
import com.aslen.app.web.WebAppBridge
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AslenWebBridgeTest {

    @Test
    fun seedExamplesContainThreeVerifiedKaggleAnalysesWithFiveStepJourneys() {
        val seeds = AslenSeedExamples.buildSeedExamples(nowMillis = 1_766_000_000_000L)
        assertEquals(3, seeds.size)

        val slugs = seeds.flatMap { seed ->
            seed.kaggleInsight?.questionDatasets.orEmpty().map { it.datasetSlug }
        }.toSet()

        assertTrue("nirmalsankalana/plant-diseases-training-dataset" in slugs)
        assertTrue("abdallahalidev/plantvillage-dataset" in slugs)
        assertTrue("waqi786/worldwide-coffee-habits-dataset" in slugs)
        assertTrue("datalab351/great-american-coffee-taste-test" in slugs)
        assertTrue("chinmayshanbhag/historical-price-data-of-8-edible-oils-commodity" in slugs)
        assertTrue("parasrupani/distribution-of-various-edible-oils-in-the-world" in slugs)

        seeds.forEach { seed ->
            val insight = seed.kaggleInsight
            assertNotNull(insight)
            assertTrue(insight!!.isLiveVerified)
            assertEquals(3, seed.questions.size)
            assertEquals(3, insight.mlCards.size)
            assertEquals(3, insight.questionDatasets.size)
            insight.questionDatasets.forEach { link ->
                assertEquals(5, link.stepByStepGuide.size)
                assertTrue(link.isLiveVerified)
            }
        }
    }

    @Test
    fun stateSerializerMatchesContractAndDoesNotExposeApiKey() {
        val seeds = AslenSeedExamples.buildSeedExamples(nowMillis = 1_766_000_000_000L)
        val raw = AslenStateJsonSerializer.serializeState(
            activeProfile = UserProfile.DEEP_SCIENCE,
            showOnboarding = false,
            isAnalyzing = false,
            analyzeStepIndex = 0,
            analyzeStepText = "",
            isScanningKaggle = false,
            isSpeaking = false,
            isSynthesizing = false,
            currentResult = seeds.first(),
            history = seeds,
            checkedStepsByResult = mapOf("seed_monstera" to setOf(0, 2)),
            hasImageA = false,
            hasImageB = false,
            imageADataUrl = null,
            imageBDataUrl = null,
            compareGoal = "",
            isComparing = false,
            compareResult = null,
            compareError = null,
            settings = AppSettings(
                geminiApiKey = "SECRET_SHOULD_NOT_LEAK",
                kaggleApiToken = "SECRET_KAGGLE_TOKEN_SHOULD_NOT_LEAK",
                workerUrl = "https://worker.example",
                selectedProfile = UserProfile.DEEP_SCIENCE,
                hasCompletedOnboarding = true,
                offlineOnly = false
            ),
            hasApiKey = true,
            versionName = "2.2.0"
        )

        assertFalse(raw.contains("SECRET_SHOULD_NOT_LEAK"))
        assertFalse(raw.contains("SECRET_KAGGLE_TOKEN_SHOULD_NOT_LEAK"))
        val root = Json.parseToJsonElement(raw).jsonObject
        assertEquals("DEEP_SCIENCE", root["activeProfile"]!!.jsonPrimitive.content)
        assertEquals(false, root["showOnboarding"]!!.jsonPrimitive.boolean)
        assertEquals(3, root["history"]!!.jsonArray.size)
        assertEquals(listOf(0, 2), root["checkedStepsByResult"]!!.jsonObject["seed_monstera"]!!.jsonArray.map { it.jsonPrimitive.int })

        val current = root["currentResult"]!!.jsonObject
        assertEquals("seed_monstera", current["id"]!!.jsonPrimitive.content)
        assertEquals(3, current["questions"]!!.jsonArray.size)
        assertEquals(3, current["questionDetails"]!!.jsonArray.size)
        assertNotNull(current["mythCheck"])
        assertNotNull(current["vision"])

        val kaggle = current["kaggleInsight"]!!.jsonObject
        assertEquals("VERIFIED", kaggle["liveStatus"]!!.jsonPrimitive.content)
        assertEquals(2, kaggle["datasets"]!!.jsonArray.size)
        val journeys = kaggle["datasetJourneys"]!!.jsonArray
        assertEquals(3, journeys.size)
        assertEquals(5, journeys[0].jsonObject["stepByStepGuide"]!!.jsonArray.size)
        assertTrue(journeys[0].jsonObject.containsKey("previewColumns"))
        assertTrue(journeys[0].jsonObject.containsKey("previewRows"))
        assertTrue(journeys[0].jsonObject.containsKey("keyColumns"))
        assertTrue(journeys[0].jsonObject.containsKey("datasetPurpose"))
        assertTrue(journeys[0].jsonObject.containsKey("approachNotes"))
        assertTrue(journeys[0].jsonObject.containsKey("columnDescriptions"))

        // Uygulama içi güncelleme durumu arayüz sözleşmesinde yer alır.
        val update = root["update"]!!.jsonObject
        assertEquals("IDLE", update["status"]!!.jsonPrimitive.content)
        assertTrue(update.containsKey("currentVersion"))
        assertTrue(update.containsKey("latestVersion"))
        assertTrue(update.containsKey("progress"))
        assertTrue(update.containsKey("message"))

        val settings = root["settings"]!!.jsonObject
        assertEquals(true, settings["hasApiKey"]!!.jsonPrimitive.boolean)
        assertEquals(true, settings["hasKaggleToken"]!!.jsonPrimitive.boolean)
        assertFalse(settings.containsKey("geminiApiKey"))
        assertFalse(settings.containsKey("kaggleApiToken"))
        assertEquals("2.2.0", settings["versionName"]!!.jsonPrimitive.content)
        assertFalse(settings.containsKey("geminiApiKey"))
        assertFalse(settings.containsKey("apiKey"))
    }

    @Test
    fun externalUrlValidatorAndProfileParserEnforceSafety() {
        assertTrue(WebAppBridge.isAllowedExternalUrl("https://www.kaggle.com/datasets/a/b"))
        assertTrue(WebAppBridge.isAllowedExternalUrl("http://example.com"))
        assertFalse(WebAppBridge.isAllowedExternalUrl("javascript:alert(1)"))
        assertFalse(WebAppBridge.isAllowedExternalUrl("file:///etc/passwd"))
        assertFalse(WebAppBridge.isAllowedExternalUrl("content://com.aslen.app/x"))
        assertFalse(WebAppBridge.isAllowedExternalUrl("intent://foo"))

        assertEquals(UserProfile.CHILD, WebAppBridge.parseProfile("child"))
        assertEquals(UserProfile.QUICK_20S, WebAppBridge.parseProfile("QUICK_20S"))
        assertEquals(UserProfile.DEEP_SCIENCE, WebAppBridge.parseProfile("DEEP_SCIENCE"))
        assertEquals(UserProfile.ELDER_60, WebAppBridge.parseProfile("ELDER_60"))
        assertNull(WebAppBridge.parseProfile("UNKNOWN_MODE"))
    }

    @Test
    fun offlineOnlyDisablesRemoteEngineDetection() {
        val settings = AppSettings(geminiApiKey = "test-key", offlineOnly = true)
        assertFalse(settings.hasRemoteEngine(buildConfigKey = "build-key", buildConfigWorker = "https://w.example"))
    }

    @Test
    fun quoteForJsEscapesControlCharactersAndHtmlBrackets() {
        val quoted = AslenStateJsonSerializer.quoteForJs("a\"b\\c\n<script>\u2028")
        assertEquals("\"a\\\"b\\\\c\\n\\u003Cscript\\u003E\\u2028\"", quoted)
    }
}
