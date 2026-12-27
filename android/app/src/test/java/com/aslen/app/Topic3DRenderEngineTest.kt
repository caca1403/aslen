package com.aslen.app

import com.aslen.app.ai.Topic3DRenderEngine
import com.aslen.app.data.AslenSeedExamples
import com.aslen.app.model.AppSettings
import com.aslen.app.model.UserProfile
import com.aslen.app.web.AslenStateJsonSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Topic3DRenderEngineTest {

    @Test
    fun normalizeAndHashAreDeterministicAndUnwrapFollowUps() {
        val a = Topic3DRenderEngine.normalizeTopic("  Bal   neden \"şekerlenir\"?  ")
        val b = Topic3DRenderEngine.normalizeTopic("bal neden şekerlenir?")
        assertEquals(a, b)
        assertEquals(64, Topic3DRenderEngine.sha256Hex(a).length)
        assertEquals(Topic3DRenderEngine.sha256Hex(a), Topic3DRenderEngine.sha256Hex(b))

        val followUp = Topic3DRenderEngine.normalizeTopic("Önceki analiz (Bal) — özet: xyz. Devam sorusu: Avokado")
        assertEquals("avokado", followUp)
    }

    @Test
    fun buildPromptAndGeminiPayloadFollowRestContract() {
        val prompt = Topic3DRenderEngine.buildPrompt("Bal neden şekerlenir?")
        assertTrue(prompt.contains("Photorealistic 3D studio product render of bal neden şekerlenir?"))
        assertTrue(prompt.contains("#08090C"))
        assertTrue(prompt.contains("zero text, zero labels, zero cartoon or emoji look."))

        val bodyWithConfig = Json.parseToJsonElement(
            Topic3DRenderEngine.buildGeminiImageBody(prompt, includeImageConfig = true)
        ).jsonObject
        val genCfg = bodyWithConfig["generationConfig"]!!.jsonObject
        val mods = genCfg["responseModalities"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("TEXT", "IMAGE"), mods)
        assertEquals("1:1", genCfg["imageConfig"]!!.jsonObject["aspectRatio"]!!.jsonPrimitive.content)

        val bodyWithoutConfig = Json.parseToJsonElement(
            Topic3DRenderEngine.buildGeminiImageBody(prompt, includeImageConfig = false)
        ).jsonObject
        assertNull(bodyWithoutConfig["generationConfig"]!!.jsonObject["imageConfig"])
    }

    @Test
    fun parsesBothGeminiInlineDataFormatsAndImagenFallback() {
        val camelJson = """
            {"candidates":[{"content":{"parts":[{"text":"ok"},{"inlineData":{"mimeType":"image/png","data":"QUJDRA=="}}]}}]}
        """.trimIndent()
        assertEquals("QUJDRA==", Topic3DRenderEngine.extractGeminiInlineImageBase64(camelJson))

        val snakeJson = """
            {"candidates":[{"content":{"parts":[{"inline_data":{"mime_type":"image/jpeg","data":"WFlabw=="}}]}}]}
        """.trimIndent()
        assertEquals("WFlabw==", Topic3DRenderEngine.extractGeminiInlineImageBase64(snakeJson))

        val imagenJson = """
            {"predictions":[{"mimeType":"image/jpeg","bytesBase64Encoded":"SU1BR0VO"}]}
        """.trimIndent()
        assertEquals("SU1BR0VO", Topic3DRenderEngine.extractImagenBase64(imagenJson))

        assertNull(Topic3DRenderEngine.extractGeminiInlineImageBase64("""{"candidates":[]}"""))
        assertNull(Topic3DRenderEngine.extractImagenBase64("""{"predictions":[]}"""))
    }

    @Test
    fun localFallbackResolverCoversSixStudioAssets() {
        assertEquals("modelMilkSleep", Topic3DRenderEngine.resolveLocalFallbackAssetKey("süt uyku"))
        assertEquals("modelEspresso", Topic3DRenderEngine.resolveLocalFallbackAssetKey("espresso kavurma"))
        assertEquals("modelOliveOil", Topic3DRenderEngine.resolveLocalFallbackAssetKey("zeytinyağı asitlik"))
        assertEquals("modelSolarLeaf", Topic3DRenderEngine.resolveLocalFallbackAssetKey("monstera yaprak"))
        assertEquals("modelCamera", Topic3DRenderEngine.resolveLocalFallbackAssetKey("kamera lens"))
        assertEquals("modelDataPrism", Topic3DRenderEngine.resolveLocalFallbackAssetKey("antika saat mekanizması"))
    }

    @Test
    fun stateSerializerIncludesTopic3dImageDataUrl() {
        val seed = AslenSeedExamples.buildSeedExamples(nowMillis = 1_766_000_000_000L).first()
            .copy(topic3dImagePath = "/cache/topic_3d_cache/abc.jpg")
        val fakeDataUrl = "data:image/jpeg;base64,/9j/4AAQ"
        val raw = AslenStateJsonSerializer.serializeState(
            activeProfile = UserProfile.QUICK_20S,
            showOnboarding = false,
            isAnalyzing = false,
            analyzeStepIndex = 0,
            analyzeStepText = "",
            isScanningKaggle = false,
            isSpeaking = false,
            isSynthesizing = false,
            currentResult = seed,
            history = listOf(seed, seed.copy(id = "no_render", topic3dImagePath = null)),
            checkedStepsByResult = emptyMap(),
            hasImageA = false,
            hasImageB = false,
            imageADataUrl = null,
            imageBDataUrl = null,
            compareGoal = "",
            isComparing = false,
            compareResult = null,
            compareError = null,
            settings = AppSettings(),
            hasApiKey = false,
            versionName = "2.3.1",
            resolveTopic3dDataUrl = { path -> if (path != null) fakeDataUrl else null }
        )
        val root = Json.parseToJsonElement(raw).jsonObject
        val current = root["currentResult"]!!.jsonObject
        assertEquals(fakeDataUrl, current["topic3dImageDataUrl"]!!.jsonPrimitive.content)
        val history = root["history"]!!.jsonArray
        assertNotNull(history[0].jsonObject["topic3dImageDataUrl"])
        assertEquals(fakeDataUrl, history[0].jsonObject["topic3dImageDataUrl"]!!.jsonPrimitive.content)
        assertEquals(JsonNull, history[1].jsonObject["topic3dImageDataUrl"])
    }
}
