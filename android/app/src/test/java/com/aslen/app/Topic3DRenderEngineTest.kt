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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun extractsKeywordsByDroppingQuestionAndFillerWords() {
        val keywords = Topic3DRenderEngine.extractKeywords(
            "Aloe vera yapraklarındaki hastalık lekeleri görüntüden nasıl ayırt edilir ve hangi veri seti kullanılmalı?"
        )
        assertTrue(keywords.contains("aloe"))
        assertTrue(keywords.contains("vera"))
        assertTrue(keywords.contains("hastalık"))
        assertTrue(keywords.contains("yapraklarındaki"))
        assertTrue(keywords.contains("lekeleri"))
        assertTrue(keywords.size <= 8)
        assertFalse(keywords.contains("nasıl"))
        assertFalse(keywords.contains("hangi"))
        assertFalse(keywords.contains("veri"))
        assertFalse(keywords.contains("seti"))
        assertFalse(keywords.contains("kullanılmalı"))
        assertFalse(keywords.contains("ayırt"))

        val queries = Topic3DRenderEngine.buildKeywordQueries(keywords)
        assertEquals("aloe vera yapraklarındaki", queries[0])
        assertEquals("aloe vera", queries[1])
        assertEquals("aloe", queries[2])

        assertEquals(listOf("aloe", "vera", "yaprak", "hastalığı"), Topic3DRenderEngine.extractKeywords("Aloe Vera Yaprak Hastalığı Tespiti"))
        val titles = Topic3DRenderEngine.buildWikipediaTitleCandidates(listOf("zeytinyağı", "asitlik"))
        assertTrue(titles.contains("Zeytinyağı asitlik"))
        assertTrue(titles.contains("Zeytinyağı"))
        assertTrue(titles.contains("Asitlik"))
        assertTrue(Topic3DRenderEngine.buildWikipediaTitleLookupUrl(titles).contains("titles=Zeytinya%C4%9F%C4%B1+asitlik%7CZeytinya%C4%9F%C4%B1%7CAsitlik"))
    }

    @Test
    fun searchUrlsTargetCommonsAndTurkishWikipediaWithKeywordQueries() {
        val commons = Topic3DRenderEngine.buildCommonsSearchUrl("aloe vera")
        assertTrue(commons.startsWith("https://commons.wikimedia.org/w/api.php?"))
        assertTrue(commons.contains("gsrnamespace=6"))
        assertTrue(commons.contains("filetype%3Abitmap"))
        assertTrue(commons.contains("iiurlwidth=800"))
        assertTrue(commons.contains("aloe+vera"))

        val wiki = Topic3DRenderEngine.buildWikipediaSearchUrl("aloe vera")
        assertTrue(wiki.startsWith("https://tr.wikipedia.org/w/api.php?"))
        assertTrue(wiki.contains("piprop=thumbnail"))
        assertTrue(wiki.contains("pithumbsize=800"))
    }

    @Test
    fun commonsCandidatesAreFilteredAndRankedByWordBagScore() {
        val body = """
            {"query":{"pages":[
              {"title":"File:Aloe vera leaf with brown spots.jpg","imageinfo":[{"mime":"image/jpeg","width":1200,"height":900,
                "thumburl":"https://thumb.wikimedia.org/wikipedia/commons/thumb/a/aloe.jpg/800px-aloe.jpg",
                "descriptionurl":"https://commons.wikimedia.org/wiki/File:Aloe_vera_leaf_with_brown_spots.jpg",
                "extmetadata":{"LicenseShortName":{"value":"CC BY-SA 4.0"},"ImageDescription":{"value":"Brown spots on an aloe vera leaf"}}}]},
              {"title":"File:Flag of Turkey.svg","imageinfo":[{"mime":"image/svg+xml","width":1200,"height":800,
                "thumburl":"https://upload.wikimedia.org/wikipedia/commons/thumb/flag.svg","descriptionurl":"https://commons.wikimedia.org/wiki/File:Flag.svg"}]},
              {"title":"File:Aloe vera shop logo.png","imageinfo":[{"mime":"image/png","width":600,"height":600,
                "thumburl":"https://upload.wikimedia.org/wikipedia/commons/thumb/logo.png","descriptionurl":"https://commons.wikimedia.org/wiki/File:Logo.png"}]},
              {"title":"File:Aloe vera tiny icon.jpg","imageinfo":[{"mime":"image/jpeg","width":80,"height":80,
                "thumburl":"https://upload.wikimedia.org/wikipedia/commons/thumb/tiny.jpg","descriptionurl":"https://commons.wikimedia.org/wiki/File:Tiny.jpg"}]},
              {"title":"File:Red sports car.jpg","imageinfo":[{"mime":"image/jpeg","width":1200,"height":900,
                "thumburl":"https://upload.wikimedia.org/wikipedia/commons/thumb/car.jpg","descriptionurl":"https://commons.wikimedia.org/wiki/File:Car.jpg"}]}
            ]}}
        """.trimIndent()
        val keywords = Topic3DRenderEngine.extractKeywords("Aloe vera yaprak hastalığı")
        val ranked = Topic3DRenderEngine.rankCommonsCandidates(body, keywords)
        assertEquals(1, ranked.size)
        val best = ranked.first()
        assertEquals("Aloe vera leaf with brown spots.jpg", best.title)
        assertTrue(best.imageUrl.startsWith("https://thumb.wikimedia.org/"))
        assertEquals("CC BY-SA 4.0", best.license)
        assertTrue(best.sourcePage.contains("commons.wikimedia.org"))
        assertTrue(best.score > 0)
    }

    @Test
    fun wikipediaCandidatesAreRankedAndImageHostsAreRestricted() {
        val body = """
            {"query":{"pages":[
              {"title":"Otomobil","description":"motorlu taşıt","thumbnail":{"source":"https://upload.wikimedia.org/wikipedia/commons/thumb/car.jpg"}},
              {"title":"Aloe vera","description":"tıbbi bitki","thumbnail":{"source":"https://upload.wikimedia.org/wikipedia/commons/thumb/aloe.jpg"}}
            ]}}
        """.trimIndent()
        val ranked = Topic3DRenderEngine.rankWikipediaCandidates(body, listOf("aloe", "vera"))
        assertEquals(1, ranked.size)
        assertEquals("Aloe vera", ranked.first().title)
        assertEquals("https://upload.wikimedia.org/wikipedia/commons/thumb/aloe.jpg", ranked.first().imageUrl)

        assertTrue(Topic3DRenderEngine.isAllowedImageUrl("https://thumb.wikimedia.org/wikipedia/commons/thumb/a/aloe.jpg"))
        assertTrue(Topic3DRenderEngine.isAllowedImageUrl("https://upload.wikimedia.org/wikipedia/commons/a/aloe.jpg"))
        assertTrue(Topic3DRenderEngine.isAllowedImageUrl("https://upload.wikimedia.org/wikipedia/tr/aloe.jpg"))
        assertFalse(Topic3DRenderEngine.isAllowedImageUrl("https://evil.example.com/aloe.jpg"))
        assertFalse(Topic3DRenderEngine.isAllowedImageUrl("http://upload.wikimedia.org/aloe.jpg"))
        assertFalse(Topic3DRenderEngine.isAllowedImageUrl("not a url"))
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
            versionName = "2.3.8",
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
