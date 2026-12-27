package com.aslen.app

import com.aslen.app.ai.GeminiFlashClient
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.AnalysisTextSanitizer
import com.aslen.app.model.ApiErrorKind
import com.aslen.app.model.AppSettings
import com.aslen.app.model.CompareResult
import com.aslen.app.model.DataScienceStep
import com.aslen.app.model.GeminiApiErrorMapper
import com.aslen.app.model.GeminiApiKey
import com.aslen.app.model.HttpStatusException
import com.aslen.app.model.KaggleInsight
import com.aslen.app.model.KaggleQueryExample
import com.aslen.app.model.MlProblemCard
import com.aslen.app.model.MythCheck
import com.aslen.app.model.QuestionItem
import com.aslen.app.model.SolutionBlock
import com.aslen.app.model.UserProfile
import com.aslen.app.model.VisionSummary
import com.aslen.app.web.AslenStateJsonSerializer
import com.aslen.app.web.WebAppBridge
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GeminiErrorHandlingTest {

    private val validKey = "aslen-valid-key-0123456789abcdef"

    private val rawInvalidKeyBody =
        """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT","details":[{"@type":"type.googleapis.com/google.rpc.ErrorInfo","reason":"API_KEY_INVALID","domain":"googleapis.com"}]}}"""

    private val secretLookingToken = "AIza" + "A".repeat(35)

    private fun assertNoRawApiText(label: String, text: String?) {
        val value = text.orEmpty()
        listOf(
            "HTTP 400", "HTTP 401", "HTTP 403", "HTTP 429", "HTTP 500",
            "API key not valid", "API_KEY_INVALID", "INVALID_ARGUMENT",
            "API Hatası (HTTP", "\"error\"", "{\"error\"", secretLookingToken, "AIza"
        ).forEach { marker ->
            assertFalse("$label contains raw marker '$marker': $value", value.contains(marker, ignoreCase = true))
        }
    }

    @Test
    fun http400InvalidKeyMapsToRequiredMessageWithoutRawBody() {
        val ex = HttpStatusException(400, rawInvalidKeyBody)
        assertEquals("HTTP 400", ex.message)
        assertEquals(rawInvalidKeyBody, ex.responseBody)
        assertFalse(ex.message!!.contains("{"))
        assertFalse(ex.message!!.contains("API key"))
        assertFalse(ex.message!!.contains("error"))

        val info = GeminiApiErrorMapper.classify(ex)
        assertTrue(info.isInvalidKey)
        assertTrue(info.isAuthError)
        assertEquals(ApiErrorKind.INVALID_KEY, info.kind)
        assertEquals(400, info.httpCode)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, info.userDetail)
        assertEquals(GeminiApiErrorMapper.OFFLINE_LABEL, info.userLabel)
        assertNoRawApiText("classified detail", info.userDetail)
        assertNoRawApiText("classified label", info.userLabel)

        val direct = GeminiApiErrorMapper.fromHttp(400, rawInvalidKeyBody)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, direct.userDetail)
        assertTrue(direct.isInvalidKey)
        assertTrue(GeminiApiErrorMapper.isInvalidKeyResponse(400, rawInvalidKeyBody))
        assertTrue(GeminiApiErrorMapper.isInvalidKeyResponse(400, "API_KEY_INVALID"))
        assertFalse(GeminiApiErrorMapper.isInvalidKeyResponse(400, """{"error":{"message":"Bad request"}}"""))
        assertFalse(GeminiApiErrorMapper.isInvalidKeyResponse(500, rawInvalidKeyBody))
    }

    @Test
    fun authAndOtherErrorsMapToCleanTurkishMessages() {
        listOf(401, 403).forEach { code ->
            val info = GeminiApiErrorMapper.fromHttp(code, rawInvalidKeyBody)
            assertTrue(info.isInvalidKey)
            assertTrue(info.isAuthError)
            assertEquals(code, info.httpCode)
            assertEquals(GeminiApiKey.REQUIRED_MESSAGE, info.userDetail)
            assertNoRawApiText("HTTP $code detail", info.userDetail)
        }

        val badRequest = GeminiApiErrorMapper.fromHttp(400, """{"error":{"message":"Bad request"}}""")
        assertFalse(badRequest.isInvalidKey)
        assertEquals(ApiErrorKind.BAD_REQUEST, badRequest.kind)
        assertNoRawApiText("400 detail", badRequest.userDetail)

        val notFound = GeminiApiErrorMapper.fromHttp(404, rawInvalidKeyBody)
        assertEquals(ApiErrorKind.NOT_FOUND, notFound.kind)
        assertNoRawApiText("404 detail", notFound.userDetail)

        val quota = GeminiApiErrorMapper.fromHttp(429, """{"error":{"message":"Quota exceeded"}}""")
        assertEquals(ApiErrorKind.QUOTA, quota.kind)
        assertTrue(quota.userDetail.contains("limit", ignoreCase = true))
        assertNoRawApiText("429 detail", quota.userDetail)

        val server = GeminiApiErrorMapper.fromHttp(503, rawInvalidKeyBody)
        assertEquals(ApiErrorKind.SERVER, server.kind)
        assertNoRawApiText("503 detail", server.userDetail)

        val network = GeminiApiErrorMapper.classify(IOException("HTTP 400: { raw body }"))
        assertEquals(ApiErrorKind.NETWORK, network.kind)
        assertFalse(network.isAuthError)
        assertNoRawApiText("network detail", network.userDetail)

        val parse = GeminiApiErrorMapper.classify(null)
        assertEquals(ApiErrorKind.PARSE, parse.kind)
        assertNoRawApiText("parse detail", parse.userDetail)

        val unknown = GeminiApiErrorMapper.classify(RuntimeException("""{"error":{"code":500,"message":"internal"}}"""))
        assertEquals(ApiErrorKind.UNKNOWN, unknown.kind)
        assertNoRawApiText("unknown detail", unknown.userDetail)

        val smuggled = GeminiApiErrorMapper.classify(RuntimeException("HTTP 400: $rawInvalidKeyBody"))
        assertTrue(smuggled.isInvalidKey)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, smuggled.userDetail)
    }

    @Test
    fun sanitizerCleansLegacyPollutedResultAndKeepsCleanContent() {
        val polluted = AnalysisResult(
            id = "legacy001",
            timestampMillis = 1_766_000_000_000L,
            title = "Hata (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody",
            oneLineSummary = "Bulut analizi başarısız (API Hatası (HTTP 400)): HTTP 400: { \"error\": { ... } } $secretLookingToken",
            profileUsed = UserProfile.QUICK_20S,
            profileAdaptiveSummary = mapOf(
                "QUICK_20S" to "Hata (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody",
                "ELDER_60" to "Temiz yaşlı özeti"
            ),
            inputQuery = "Bal neden şekerlenir? Hata (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody",
            vision = VisionSummary(
                hasImage = true,
                labels = listOf("Bal (0.92)"),
                ocrText = "Bal",
                brightnessScore = 71
            ),
            questions = listOf(
                QuestionItem(
                    question = "Hata (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody",
                    shortAnswer30s = "Bulut analizi başarısız (API Hatası (HTTP 400)): HTTP 400: { \"error\": { ... } }",
                    mediumAnswer = "Temiz orta cevap",
                    deepAnswer = "Hata (Sunucu Hatası (HTTP 500)): HTTP 500: { \"error\": { ... } }",
                    whatIfNot = "Temiz alternatif",
                    sources = listOf("https://www.kaggle.com/datasets/x/y", "API_KEY_INVALID")
                )
            ),
            solution = SolutionBlock(
                urgency = "Dikkat",
                steps = listOf("Hata (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody", "Temiz adım"),
                avoidMistake = "Hata (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody"
            ),
            mythCheck = MythCheck(
                claim = "Hata (API Hatası (HTTP 400)): HTTP 400: { \"error\": { ... } }",
                explanation = "Bulut doğrulaması yapılamadı (API Hatası (HTTP 400)); iddia henüz doğrulanmadı.",
                sources = listOf("API key not valid", "https://www.kaggle.com/datasets/x/y")
            ),
            kaggleInsight = KaggleInsight(
                datasetId = "kaggle-search",
                domain = "Hata (API Hatası (HTTP 400)): HTTP 400: { \"error\": { ... } }",
                slug = "kaggle/search",
                url = "https://www.kaggle.com/search",
                metricName = "Canlı Kaggle Araması",
                interpretation = "İnternet bağlantısı veya Kaggle API şu an yanıt vermedi (API Hatası (HTTP 400): HTTP 400: $rawInvalidKeyBody).",
                mlCards = listOf(
                    MlProblemCard(
                        question = "Hata (API Hatası (HTTP 400)): HTTP 400: { \"error\": { ... } }",
                        taskType = "API_KEY_INVALID",
                        target = "Temiz hedef",
                        suggestedModel = "Hata (Sunucu Hatası (HTTP 500)): { ... }",
                        evaluationMetric = "Temiz metrik"
                    )
                ),
                projectTitle = "Hata (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody",
                projectRoadmap = listOf(
                    DataScienceStep(title = "Hata (API Hatası (HTTP 400))", action = "Hata (API Hatası (HTTP 400)): HTTP 400: { ... }", toolOrMethod = "Temiz araç")
                ),
                kaggleQueries = listOf(
                    KaggleQueryExample(title = "Hata (API Hatası (HTTP 400))", howItIsQueried = "API_KEY_INVALID", codeSnippet = "Hata (API Hatası (HTTP 400)): { ... }")
                ),
                datasetOverview = "Hata (API Hatası (HTTP 400)): HTTP 400: { \"error\": { ... } }",
                tags = listOf("API_KEY_INVALID", "bal"),
                files = listOf("API key not valid", "data.csv")
            ),
            aiEngineLabel = "API Hatası (HTTP 400)"
        )

        val clean = AnalysisTextSanitizer.sanitizeResult(polluted)
        assertEquals("Bal", clean.title)
        assertNoRawApiText("title", clean.title)
        assertEquals(
            AnalysisTextSanitizer.fallbackSummary(polluted.vision),
            clean.oneLineSummary
        )
        assertTrue(clean.oneLineSummary.contains(GeminiApiKey.REQUIRED_MESSAGE))
        assertEquals("Temiz yaşlı özeti", clean.profileAdaptiveSummary["ELDER_60"])
        assertNoRawApiText("quick summary", clean.profileAdaptiveSummary["QUICK_20S"])
        assertEquals(GeminiApiErrorMapper.OFFLINE_LABEL, clean.aiEngineLabel)

        val q = clean.questions.single()
        assertEquals("Bal için gözlenen temel ipuçları neler?", q.question)
        assertEquals(AnalysisTextSanitizer.fallbackAnswer(polluted.vision), q.shortAnswer30s)
        assertEquals("Temiz orta cevap", q.mediumAnswer)
        assertEquals(AnalysisTextSanitizer.fallbackSummary(polluted.vision), q.deepAnswer)
        assertEquals("Temiz alternatif", q.whatIfNot)
        assertEquals(listOf("https://www.kaggle.com/datasets/x/y"), q.sources)

        assertEquals("Temiz adım", clean.solution.steps[1])
        assertNoRawApiText("solution step", clean.solution.steps[0])
        assertNoRawApiText("avoidMistake", clean.solution.avoidMistake)

        assertEquals("Bal", clean.mythCheck.claim)
        assertEquals(AnalysisTextSanitizer.fallbackSummary(polluted.vision), clean.mythCheck.explanation)
        assertEquals(listOf("https://www.kaggle.com/datasets/x/y"), clean.mythCheck.sources)

        val kaggle = clean.kaggleInsight!!
        assertEquals("Konu", kaggle.domain)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, kaggle.interpretation)
        assertEquals("Konu — Kaggle Araştırması", kaggle.projectTitle)
        assertEquals("", kaggle.mlCards.single().taskType)
        assertEquals("Temiz hedef", kaggle.mlCards.single().target)
        assertEquals("Temiz metrik", kaggle.mlCards.single().evaluationMetric)
        assertEquals("Temiz araç", kaggle.projectRoadmap.single().toolOrMethod)
        assertEquals("Temiz araç", kaggle.projectRoadmap.single().toolOrMethod)
        assertNoRawApiText("roadmap action", kaggle.projectRoadmap.single().action)
        assertNoRawApiText("kaggle query snippet", kaggle.kaggleQueries.single().codeSnippet)
        assertEquals(listOf("bal"), kaggle.tags)
        assertEquals(listOf("data.csv"), kaggle.files)

        val allText = buildString {
            append(clean.title).append(' ').append(clean.oneLineSummary).append(' ').append(clean.inputQuery)
            append(' ').append(clean.aiEngineLabel).append(' ').append(clean.questions.joinToString(" ") { it.toString() })
            append(' ').append(clean.solution).append(' ').append(clean.mythCheck).append(' ').append(kaggle)
            append(' ').append(clean.profileAdaptiveSummary.values.joinToString(" "))
        }
        assertNoRawApiText("all sanitized text", allText)
    }

    @Test
    fun cleanResultIsPreservedAndFollowUpQueryUnwrapsSafely() {
        val clean = AnalysisResult(
            id = "clean1",
            timestampMillis = 1L,
            title = "Sararan Yaprak",
            oneLineSummary = "Aşırı sulama kaynaklı kloroz.",
            profileUsed = UserProfile.QUICK_20S,
            inputQuery = "Yaprak neden sarardı?",
            aiEngineLabel = "Gemini Flash"
        )
        assertEquals(clean, AnalysisTextSanitizer.sanitizeResult(clean))

        val followUp = "Önceki analiz (Hata (API Hatası (HTTP 400)): { \"error\": { ... } }). Devam sorusu: Bal neden şekerlenir?"
        assertEquals("Bal neden şekerlenir?", AnalysisTextSanitizer.cleanSubject(followUp))
        assertEquals("Bal", AnalysisTextSanitizer.cleanSubject("Hata (API Hatası (HTTP 400)): { ... }", VisionSummary(labels = listOf("Bal (0.92)"))))
        assertEquals("Gözlem", AnalysisTextSanitizer.cleanSubject("Hata (API Hatası (HTTP 400)): { ... }"))
        assertEquals("Gemini Flash", AnalysisTextSanitizer.cleanEngineLabel("Gemini Flash"))
        assertEquals(GeminiApiErrorMapper.OFFLINE_LABEL, AnalysisTextSanitizer.cleanEngineLabel("API Hatası (HTTP 400)"))
        assertEquals(GeminiApiErrorMapper.OFFLINE_LABEL, AnalysisTextSanitizer.cleanEngineLabel("Ağ Hatası"))
    }

    @Test
    fun compareSanitizerRemovesRawErrorsEvenWhenOnlyErrorMessageIsPolluted() {
        val polluted = CompareResult(
            labelA = "A",
            labelB = "B",
            winnerSummary = "Bulut kıyaslaması başarısız (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody",
            recommendation = "Bulut kıyaslaması başarısız (API Hatası (HTTP 500)): HTTP 500: { \"error\": { ... } }",
            criteria = emptyList(),
            visionA = VisionSummary(),
            visionB = VisionSummary(),
            aiEngineLabel = "API Hatası (HTTP 400)",
            errorMessage = "API Hatası (HTTP 400): HTTP 400: $rawInvalidKeyBody"
        )
        val clean = AnalysisTextSanitizer.sanitizeCompare(polluted)
        assertTrue(clean.winnerSummary.contains(GeminiApiKey.REQUIRED_MESSAGE))
        assertTrue(clean.winnerSummary.contains("Yalnızca cihaz içi ön ölçümler gösteriliyor."))
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, clean.recommendation)
        assertEquals(GeminiApiErrorMapper.OFFLINE_LABEL, clean.aiEngineLabel)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, clean.errorMessage)
        assertNoRawApiText("compare", "${clean.winnerSummary} ${clean.recommendation} ${clean.aiEngineLabel} ${clean.errorMessage}")

        val cleanCompare = CompareResult(
            labelA = "A",
            labelB = "B",
            winnerSummary = "A daha net ve dengeli görünüyor.",
            recommendation = "A seçeneğini tercih edebilirsin.",
            criteria = emptyList(),
            visionA = VisionSummary(),
            visionB = VisionSummary(),
            aiEngineLabel = "Gemini Flash"
        )
        assertEquals(cleanCompare, AnalysisTextSanitizer.sanitizeCompare(cleanCompare))

        val onlyErrorPolluted = cleanCompare.copy(errorMessage = "HTTP 400: { \"error\": { ... } }")
        val cleanError = AnalysisTextSanitizer.sanitizeCompare(onlyErrorPolluted)
        assertEquals(cleanCompare.winnerSummary, cleanError.winnerSummary)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, cleanError.errorMessage)
        assertNoRawApiText("compare error", cleanError.errorMessage)
    }

    @Test
    fun stateSerializerNeverLeaksKeyAndCleansLegacyResultsAndCompare() {
        val polluted = AnalysisResult(
            id = "legacy002",
            timestampMillis = 5L,
            title = "Hata (API Hatası (HTTP 400)): HTTP 400: $rawInvalidKeyBody",
            oneLineSummary = "Bulut analizi başarısız (API Hatası (HTTP 400)): HTTP 400: { \"error\": { ... } }",
            profileUsed = UserProfile.QUICK_20S,
            inputQuery = "Hata (API Hatası (HTTP 400)): { \"error\": { ... } }",
            vision = VisionSummary(hasImage = true, labels = listOf("Bal (0.92)"), brightnessScore = 64),
            questions = listOf(QuestionItem(question = "Hata (API Hatası (HTTP 400))", shortAnswer30s = "HTTP 400: { \"error\": { ... } }")),
            solution = SolutionBlock(steps = listOf("API key not valid. Please pass a valid API key.")),
            mythCheck = MythCheck(claim = "API_KEY_INVALID", explanation = "HTTP 400: { \"error\": { ... } }"),
            aiEngineLabel = "API Hatası (HTTP 400)"
        )
        val pollutedCompare = CompareResult(
            labelA = "A",
            labelB = "B",
            winnerSummary = "HTTP 400: $rawInvalidKeyBody",
            recommendation = "API anahtarını kontrol et.",
            criteria = emptyList(),
            visionA = VisionSummary(),
            visionB = VisionSummary(),
            aiEngineLabel = "Sunucu Hatası (HTTP 500)",
            errorMessage = "HTTP 400: { \"error\": { ... } }"
        )
        val raw = AslenStateJsonSerializer.serializeState(
            activeProfile = UserProfile.QUICK_20S,
            showOnboarding = false,
            isAnalyzing = false,
            analyzeStepIndex = 0,
            analyzeStepText = "",
            isScanningKaggle = false,
            isSpeaking = false,
            isSynthesizing = false,
            currentResult = polluted,
            history = listOf(polluted),
            checkedStepsByResult = emptyMap(),
            hasImageA = true,
            hasImageB = true,
            imageADataUrl = null,
            imageBDataUrl = null,
            compareGoal = "",
            isComparing = false,
            compareResult = pollutedCompare,
            compareError = "HTTP 400: { \"error\": { ... } }",
            settings = AppSettings(
                geminiApiKey = validKey,
                workerUrl = "https://worker.example",
                geminiModel = "gemini-3.8-flash"
            ),
            hasApiKey = false,
            versionName = "2.3.2",
            isTestingApiKey = true,
            apiKeyTestOk = false,
            apiKeyTestMessage = GeminiApiKey.REQUIRED_MESSAGE
        )

        assertFalse(raw.contains(validKey))
        assertFalse(raw.contains("AIza"))
        assertFalse(raw.contains("HTTP 400"))
        assertFalse(raw.contains("HTTP 500"))
        assertFalse(raw.contains("API key not valid"))
        assertFalse(raw.contains("API_KEY_INVALID"))
        assertFalse(raw.contains("INVALID_ARGUMENT"))

        val root = Json.parseToJsonElement(raw).jsonObject
        val current = root["currentResult"]!!.jsonObject
        assertEquals("Bal", current["title"]!!.jsonPrimitive.content)
        assertEquals(GeminiApiErrorMapper.OFFLINE_LABEL, current["subtitle"]!!.jsonPrimitive.content)
        val history = root["history"]!!.jsonArray
        assertEquals("Bal", history[0].jsonObject["title"]!!.jsonPrimitive.content)
        assertEquals(GeminiApiErrorMapper.OFFLINE_LABEL, history[0].jsonObject["subtitle"]!!.jsonPrimitive.content)

        val compare = root["compare"]!!.jsonObject
        val compareResult = compare["result"]!!.jsonObject
        assertTrue(compareResult["winnerSummary"]!!.jsonPrimitive.content.contains(GeminiApiKey.REQUIRED_MESSAGE))
        assertEquals(GeminiApiErrorMapper.OFFLINE_LABEL, compareResult["aiEngineLabel"]!!.jsonPrimitive.content)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, compare["error"]!!.jsonPrimitive.content)

        val settings = root["settings"]!!.jsonObject
        assertEquals(false, settings["hasApiKey"]!!.jsonPrimitive.boolean)
        assertEquals("https://worker.example", settings["workerUrl"]!!.jsonPrimitive.content)
        assertEquals(true, settings["isTestingApiKey"]!!.jsonPrimitive.boolean)
        assertEquals(false, settings["apiKeyTestOk"]!!.jsonPrimitive.boolean)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, settings["apiKeyTestMessage"]!!.jsonPrimitive.content)
    }

    @Test
    fun stateSerializerSettingsCarryApiKeyTestStateWithoutKey() {
        val raw = AslenStateJsonSerializer.serializeState(
            activeProfile = UserProfile.QUICK_20S,
            showOnboarding = false,
            isAnalyzing = false,
            analyzeStepIndex = 0,
            analyzeStepText = "",
            isScanningKaggle = false,
            isSpeaking = false,
            isSynthesizing = false,
            currentResult = null,
            history = emptyList(),
            checkedStepsByResult = emptyMap(),
            hasImageA = false,
            hasImageB = false,
            imageADataUrl = null,
            imageBDataUrl = null,
            compareGoal = "",
            isComparing = false,
            compareResult = null,
            compareError = null,
            settings = AppSettings(geminiApiKey = validKey, offlineOnly = false),
            hasApiKey = false,
            versionName = "2.3.2",
            isTestingApiKey = true,
            apiKeyTestOk = false,
            apiKeyTestMessage = GeminiApiKey.REQUIRED_MESSAGE
        )
        assertFalse(raw.contains(validKey))
        val settings = Json.parseToJsonElement(raw).jsonObject["settings"]!!.jsonObject
        assertFalse(settings.containsKey("geminiApiKey"))
        assertFalse(settings.containsKey("apiKey"))
        assertEquals(true, settings["isTestingApiKey"]!!.jsonPrimitive.boolean)
        assertEquals(false, settings["apiKeyTestOk"]!!.jsonPrimitive.boolean)
        assertEquals(GeminiApiKey.REQUIRED_MESSAGE, settings["apiKeyTestMessage"]!!.jsonPrimitive.content)
        assertEquals(false, settings["hasApiKey"]!!.jsonPrimitive.boolean)
        assertEquals("gemini-3.8-flash", settings["geminiModel"]!!.jsonPrimitive.content)
        assertEquals("", settings["workerUrl"]!!.jsonPrimitive.content)
    }

    @Test
    fun testApiKeyRejectsBadFormatLocallyWithoutAnyNetworkCall() = runBlocking {
        val client = GeminiFlashClient()
        listOf("", "kisa", "AIza...", "test-key", "aslen valid key 0123456789").forEach { badKey ->
            val result = client.testApiKey(badKey)
            assertFalse(result.ok)
            assertTrue("Expected invalid key for '$badKey'", result.isInvalidKey)
            assertEquals(GeminiApiKey.REQUIRED_MESSAGE, result.message)
            assertEquals(null, result.httpCode)
            assertNoRawApiText("test result", result.message)
        }
    }

    @Test
    fun hasUsableGeminiKeyFollowsSharedPolicy() {
        assertTrue(WebAppBridge.hasUsableGeminiKey(AppSettings(geminiApiKey = validKey), ""))
        assertTrue(WebAppBridge.hasUsableGeminiKey(AppSettings(geminiApiKey = "test-key"), validKey))
        assertFalse(WebAppBridge.hasUsableGeminiKey(AppSettings(geminiApiKey = "test-key"), ""))
        assertFalse(WebAppBridge.hasUsableGeminiKey(AppSettings(), ""))
        assertTrue(WebAppBridge.hasUsableGeminiKey(AppSettings(geminiApiKey = validKey, offlineOnly = true), ""))
    }
}
