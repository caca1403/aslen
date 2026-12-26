package com.aslen.app.ai

import android.graphics.Bitmap
import android.util.Base64
import com.aslen.app.BuildConfig
import com.aslen.app.data.KaggleReferenceEngine
import com.aslen.app.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
private data class RawMythCheck(
    val claim: String = "",
    val verdict: String = "INFO",
    val explanation: String = "",
    val sources: List<String> = emptyList()
)

@Serializable
private data class GeminiStructuredPayload(
    val title: String = "Görsel & Bilimsel Analiz",
    val oneLineSummary: String = "",
    val elder60Summary: String = "",
    val quick20sSummary: String = "",
    val childSummary: String = "",
    val deepScienceSummary: String = "",
    val questions: List<QuestionItem> = emptyList(),
    val solution: SolutionBlock = SolutionBlock(),
    val mythCheck: RawMythCheck = RawMythCheck(),
    val dataScienceProjectTitle: String = "",
    val dataScienceRoadmap: List<DataScienceStep> = emptyList(),
    val kaggleQueries: List<KaggleQueryExample> = emptyList(),
    val kaggleDomain: String = "",
    val kaggleDatasetSlug: String = "",
    val kaggleDatasetOverview: String = "",
    val kaggleKeyColumns: List<String> = emptyList(),
    val kaggleMetricName: String = "",
    val questionDatasets: List<QuestionKaggleLink> = emptyList()
)

/**
 * Tek ana AI motoru: Google Gemini Flash API (veya isteğe bağlı Cloudflare Worker URL'i).
 * - Önce cihaz-içi ML Kit + Kaggle verisini bağlam olarak alır (saf LLM wrapper değildir).
 * - Katı JSON şeması ister; ağ veya anahtar yoksa cihaz-içi ML Kit + Kaggle ile güvenli özet döner.
 */
class GeminiFlashClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(65, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun analyze(
        bitmap: Bitmap?,
        query: String,
        profile: UserProfile,
        vision: VisionSummary,
        kaggle: KaggleInsight,
        settings: AppSettings,
        imagePath: String?
    ): AnalysisResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val effectiveWorker = settings.workerUrl.trim().ifBlank { BuildConfig.WORKER_URL.trim() }
        val effectiveKey = settings.geminiApiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
        val effectiveModel = normalizeGeminiModel(
            settings.geminiModel.trim().ifBlank { BuildConfig.GEMINI_MODEL }
        )

        val prompt = buildAnalysisPrompt(query, profile, vision, kaggle)

        if (effectiveWorker.isBlank() && effectiveKey.isBlank()) {
            return@withContext buildOfflineFallback(
                query = query,
                profile = profile,
                vision = vision,
                kaggle = kaggle,
                imagePath = imagePath,
                reason = "Çevrimdışı CV + Kaggle Modu (Ayarlar'dan ücretsiz Gemini anahtarı ekleyebilirsin)",
                durationMs = System.currentTimeMillis() - start
            )
        }

        val rawResult = runCatching {
            callGeminiWithFallback(
                workerUrl = effectiveWorker,
                apiKey = effectiveKey,
                preferredModel = effectiveModel,
                prompt = prompt,
                bitmaps = listOfNotNull(bitmap)
            )
        }

        val responsePair = rawResult.getOrNull()
        val usedModel = responsePair?.second ?: effectiveModel
        val parsed = responsePair?.first?.let { extractAndParse(it) }
        val elapsed = System.currentTimeMillis() - start

        if (parsed != null) {
            val engineTag = if (effectiveWorker.isNotBlank()) "Gemini (Edge Worker)" else "Gemini ($usedModel)"
            val cleanSlug = parsed.kaggleDatasetSlug
                .trim()
                .removePrefix("https://www.kaggle.com/datasets/")
                .removePrefix("http://www.kaggle.com/datasets/")
                .removePrefix("kaggle.com/datasets/")
                .trim('/')
            val verifiedSlugs = KaggleReferenceEngine.VERIFIED_KAGGLE_SLUGS
            val resolvedDomain = parsed.kaggleDomain.trim().ifBlank { kaggle.domain }
            val resolvedSlug = cleanSlug.ifBlank { kaggle.slug }
            val resolvedUrl = KaggleReferenceEngine.resolveSafeKaggleUrl(
                slug = resolvedSlug,
                fallbackQuery = resolvedDomain,
                verifiedSlugs = verifiedSlugs
            )
            val resolvedOverview = parsed.kaggleDatasetOverview.trim().ifBlank { kaggle.datasetOverview }
            val resolvedKeyColumns = parsed.kaggleKeyColumns
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(8)
                .ifEmpty { kaggle.keyColumns }
            val resolvedMetricName = parsed.kaggleMetricName.trim().ifBlank { kaggle.metricName }
            val resolvedInterpretation = if (cleanSlug.isNotBlank() && cleanSlug != kaggle.slug) {
                "$resolvedDomain konusu '$resolvedSlug' Kaggle veri setiyle eşleştirildi; gözlem ($resolvedMetricName) %${kaggle.percentile}. persentil bandında değerlendiriliyor."
            } else {
                kaggle.interpretation
            }

            val defaultAngles = listOf(
                "01 · FİZİK & MEKANİZMA",
                "02 · DAVRANIŞ & PRATİK ETKİ",
                "03 · VERİ, ÇEVRE & MODEL"
            )
            val parsedLinks = parsed.questionDatasets.take(3).mapIndexed { idx, link ->
                val fallbackLink = kaggle.questionDatasets.getOrNull(idx)
                val cleanedLinkSlug = link.datasetSlug
                    .trim()
                    .removePrefix("https://www.kaggle.com/datasets/")
                    .removePrefix("http://www.kaggle.com/datasets/")
                    .removePrefix("kaggle.com/datasets/")
                    .trim('/')
                    .ifBlank { fallbackLink?.datasetSlug ?: resolvedSlug }
                val resolvedTitle = link.datasetTitle.trim()
                    .ifBlank { fallbackLink?.datasetTitle ?: "$resolvedDomain Veri Seti ${idx + 1}" }
                val safeLinkUrl = KaggleReferenceEngine.resolveSafeKaggleUrl(
                    slug = cleanedLinkSlug,
                    fallbackQuery = resolvedTitle.ifBlank { resolvedDomain },
                    verifiedSlugs = verifiedSlugs
                )
                val rawPy = link.pythonSnippet.trim()
                val resolvedPy = if (rawPy.lines().count { it.isNotBlank() } >= 10) {
                    rawPy
                } else {
                    fallbackLink?.pythonSnippet?.ifBlank { rawPy } ?: rawPy
                }
                link.copy(
                    angleLabel = link.angleLabel.trim().ifBlank { fallbackLink?.angleLabel ?: defaultAngles[idx] },
                    datasetTitle = resolvedTitle,
                    datasetSlug = cleanedLinkSlug,
                    datasetUrl = safeLinkUrl,
                    datasetOverview = link.datasetOverview.trim().ifBlank { fallbackLink?.datasetOverview ?: resolvedOverview },
                    keyColumns = link.keyColumns.map { it.trim() }.filter { it.isNotBlank() }.take(6)
                        .ifEmpty { fallbackLink?.keyColumns ?: resolvedKeyColumns },
                    suggestedModel = link.suggestedModel.trim().ifBlank { fallbackLink?.suggestedModel ?: "LightGBM / Random Forest" },
                    evaluationMetric = link.evaluationMetric.trim().ifBlank { fallbackLink?.evaluationMetric ?: "Macro F1 / RMSE" },
                    pythonSnippet = resolvedPy,
                    projectNarrative = link.projectNarrative.trim()
                        .ifBlank { fallbackLink?.projectNarrative.orEmpty() },
                    stepByStepGuide = link.stepByStepGuide
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .take(5)
                        .ifEmpty { fallbackLink?.stepByStepGuide.orEmpty() },
                    expectedOutput = link.expectedOutput.trim()
                        .ifBlank { fallbackLink?.expectedOutput.orEmpty() }
                )
            }
            val resolvedQuestionDatasets = if (parsedLinks.size >= 3) {
                parsedLinks
            } else {
                (parsedLinks + kaggle.questionDatasets.drop(parsedLinks.size)).take(3)
            }

            val dynamicKaggle = kaggle.copy(
                domain = resolvedDomain,
                slug = resolvedSlug,
                url = resolvedUrl,
                metricName = resolvedMetricName,
                interpretation = resolvedInterpretation,
                datasetOverview = resolvedOverview,
                keyColumns = resolvedKeyColumns,
                projectTitle = parsed.dataScienceProjectTitle.ifBlank { "$resolvedDomain — Uçtan Uca Veri Bilimi Projesi" },
                projectRoadmap = parsed.dataScienceRoadmap.take(4).ifEmpty { kaggle.projectRoadmap },
                kaggleQueries = parsed.kaggleQueries.take(3).map { q ->
                    val qSlug = q.datasetSlug.ifBlank { resolvedSlug }
                    val safeUrl = KaggleReferenceEngine.resolveSafeKaggleUrl(
                        slug = qSlug,
                        fallbackQuery = q.title.ifBlank { resolvedDomain },
                        verifiedSlugs = verifiedSlugs
                    )
                    q.copy(
                        datasetSlug = qSlug,
                        kaggleSearchUrl = safeUrl
                    )
                }.ifEmpty { kaggle.kaggleQueries },
                questionDatasets = resolvedQuestionDatasets
            )
            AnalysisResult(
                id = UUID.randomUUID().toString().take(8),
                timestampMillis = System.currentTimeMillis(),
                title = parsed.title.ifBlank { "Aslen Analizi" },
                oneLineSummary = parsed.oneLineSummary.ifBlank { parsed.quick20sSummary },
                profileUsed = profile,
                profileAdaptiveSummary = mapOf(
                    UserProfile.ELDER_60.name to parsed.elder60Summary.ifBlank { parsed.oneLineSummary },
                    UserProfile.QUICK_20S.name to parsed.quick20sSummary.ifBlank { parsed.oneLineSummary },
                    UserProfile.CHILD.name to parsed.childSummary.ifBlank { parsed.oneLineSummary },
                    UserProfile.DEEP_SCIENCE.name to parsed.deepScienceSummary.ifBlank { parsed.oneLineSummary }
                ),
                inputQuery = query,
                imagePath = imagePath,
                vision = vision,
                questions = parsed.questions.take(3),
                solution = parsed.solution,
                mythCheck = MythCheck(
                    claim = parsed.mythCheck.claim,
                    verdict = parseVerdict(parsed.mythCheck.verdict),
                    explanation = parsed.mythCheck.explanation,
                    sources = parsed.mythCheck.sources
                ),
                kaggleInsight = dynamicKaggle,
                aiEngineLabel = engineTag,
                estimatedMinutesSaved = 9,
                durationMs = elapsed
            )
        } else {
            val errMsg = rawResult.exceptionOrNull()?.message?.take(80) ?: "Bağlantı yanıtı çözümlenemedi"
            buildOfflineFallback(
                query = query,
                profile = profile,
                vision = vision,
                kaggle = kaggle,
                imagePath = imagePath,
                reason = "Yerel CV + Kaggle Yedeği ($errMsg)",
                durationMs = elapsed
            )
        }
    }

    suspend fun compare(
        bitmapA: Bitmap,
        bitmapB: Bitmap,
        visionA: VisionSummary,
        visionB: VisionSummary,
        userGoal: String,
        settings: AppSettings
    ): CompareResult = withContext(Dispatchers.IO) {
        val effectiveWorker = settings.workerUrl.trim().ifBlank { BuildConfig.WORKER_URL.trim() }
        val effectiveKey = settings.geminiApiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
        val effectiveModel = normalizeGeminiModel(
            settings.geminiModel.trim().ifBlank { BuildConfig.GEMINI_MODEL }
        )

        val localCriteria = listOf(
            CompareCriterion(
                name = "Aydınlatma / Netlik",
                valueA = "${visionA.brightnessScore}/100",
                valueB = "${visionB.brightnessScore}/100",
                winner = when {
                    kotlin.math.abs(visionA.brightnessScore - 58) < kotlin.math.abs(visionB.brightnessScore - 58) -> "A"
                    kotlin.math.abs(visionB.brightnessScore - 58) < kotlin.math.abs(visionA.brightnessScore - 58) -> "B"
                    else -> "Eşit"
                }
            ),
            CompareCriterion(
                name = "Etiket / Metin Okunabilirliği",
                valueA = "${visionA.ocrText.length} karakter",
                valueB = "${visionB.ocrText.length} karakter",
                winner = when {
                    visionA.ocrText.length > visionB.ocrText.length + 10 -> "A"
                    visionB.ocrText.length > visionA.ocrText.length + 10 -> "B"
                    else -> "Eşit"
                }
            ),
            CompareCriterion(
                name = "Tespit Edilen Nesne",
                valueA = visionA.labels.firstOrNull()?.substringBefore(" (") ?: "Genel",
                valueB = visionB.labels.firstOrNull()?.substringBefore(" (") ?: "Genel",
                winner = "Eşit"
            )
        )

        if (effectiveWorker.isBlank() && effectiveKey.isBlank()) {
            return@withContext CompareResult(
                labelA = visionA.labels.firstOrNull()?.substringBefore(" (") ?: "Seçenek A",
                labelB = visionB.labels.firstOrNull()?.substringBefore(" (") ?: "Seçenek B",
                winnerSummary = "Cihaz içi kıyaslama tamamlandı. Daha derin içerik ve fiyat/kalite yorumu için Ayarlar'dan ücretsiz Gemini anahtarı ekle.",
                recommendation = "A ve B görsellerinin ışık, metin ve renk farkları tabloda listelendi.",
                criteria = localCriteria,
                visionA = visionA,
                visionB = visionB,
                aiEngineLabel = "Yerel ML Kit Kıyas"
            )
        }

        val prompt = """
            İki fotoğrafı (A ve B) Türkçe karşılaştır. Kullanıcı hedefi: "${userGoal.ifBlank { "Hangisi daha mantıklı ve kaliteli?" }}".
            A cihaz içi etiketler: ${visionA.labels.joinToString()}, OCR: ${visionA.ocrText.take(300)}
            B cihaz içi etiketler: ${visionB.labels.joinToString()}, OCR: ${visionB.ocrText.take(300)}
            Sadece geçerli JSON döndür:
            {"labelA":"kısa ad","labelB":"kısa ad","winnerSummary":"2 cümle net kazanan özeti","recommendation":"pratik karar önerisi","criteria":[{"name":"kriter","valueA":"...","valueB":"...","winner":"A|B|Eşit"}]}
            Görmediğin bilgiyi uydurma.
        """.trimIndent()

        val responsePair = runCatching {
            callGeminiWithFallback(effectiveWorker, effectiveKey, effectiveModel, prompt, listOf(bitmapA, bitmapB))
        }.getOrNull()

        if (responsePair != null) {
            val (text, usedModel) = responsePair
            runCatching {
                val cleaned = cleanJsonFences(text)
                val obj = json.parseToJsonElement(cleaned).jsonObject
                val critList = obj["criteria"]?.jsonArray?.mapNotNull { el ->
                    val o = el.jsonObject
                    CompareCriterion(
                        name = o["name"]?.jsonPrimitive?.content ?: return@mapNotNull null,
                        valueA = o["valueA"]?.jsonPrimitive?.content ?: "-",
                        valueB = o["valueB"]?.jsonPrimitive?.content ?: "-",
                        winner = o["winner"]?.jsonPrimitive?.content ?: "Eşit"
                    )
                }?.take(5).orEmpty()

                return@withContext CompareResult(
                    labelA = obj["labelA"]?.jsonPrimitive?.content ?: "Seçenek A",
                    labelB = obj["labelB"]?.jsonPrimitive?.content ?: "Seçenek B",
                    winnerSummary = obj["winnerSummary"]?.jsonPrimitive?.content ?: "Karşılaştırma tamamlandı.",
                    recommendation = obj["recommendation"]?.jsonPrimitive?.content ?: "",
                    criteria = critList.ifEmpty { localCriteria },
                    visionA = visionA,
                    visionB = visionB,
                    aiEngineLabel = if (effectiveWorker.isNotBlank()) "Gemini (Edge Worker)" else "Gemini ($usedModel)"
                )
            }
        }

        CompareResult(
            labelA = "Seçenek A",
            labelB = "Seçenek B",
            winnerSummary = "Cihaz içi görsel kıyaslama tamamlandı (bulut AI yanıt veremedi).",
            recommendation = "Yukarıdaki cihaz içi metriklerle iki seçeneği karşılaştırabilirsin.",
            criteria = localCriteria,
            visionA = visionA,
            visionB = visionB,
            aiEngineLabel = "Yerel ML Kit Yedek"
        )
    }

    private fun callGeminiWithFallback(
        workerUrl: String,
        apiKey: String,
        preferredModel: String,
        prompt: String,
        bitmaps: List<Bitmap>
    ): Pair<String, String> {
        val primary = runCatching {
            callGeminiEndpoint(workerUrl, apiKey, preferredModel, prompt, bitmaps)
        }
        if (primary.isSuccess) {
            return primary.getOrThrow() to preferredModel
        }
        if (workerUrl.isBlank() && preferredModel != FALLBACK_GEMINI_MODEL) {
            val fallbackText = callGeminiEndpoint(workerUrl, apiKey, FALLBACK_GEMINI_MODEL, prompt, bitmaps)
            return fallbackText to FALLBACK_GEMINI_MODEL
        }
        throw primary.exceptionOrNull() ?: IllegalStateException("Gemini isteği başarısız")
    }

    private fun callGeminiEndpoint(
        workerUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
        bitmaps: List<Bitmap>
    ): String {
        val parts = JSONArray()
        parts.put(JSONObject().put("text", prompt))
        bitmaps.forEach { bmp ->
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", bitmapToBase64Jpeg(bmp))
                )
            )
        }

        val bodyJson = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", parts)
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
            )

        val url = if (workerUrl.isNotBlank()) {
            workerUrl
        } else {
            "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (workerUrl.isBlank() && apiKey.isNotBlank()) {
            reqBuilder.header("x-goog-api-key", apiKey)
        }
        val req = reqBuilder.build()

        client.newCall(req).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${respBody.take(140)}")
            }
            val root = json.parseToJsonElement(respBody).jsonObject
            val candidates = root["candidates"]?.jsonArray
            val partsArr = candidates?.firstOrNull()
                ?.jsonObject?.get("content")
                ?.jsonObject?.get("parts")
                ?.jsonArray
            val textPart = partsArr
                ?.mapNotNull { it.jsonObject }
                ?.lastOrNull { part ->
                    val isThought = part["thought"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() == true
                    !isThought && part["text"] != null
                }
                ?.get("text")?.jsonPrimitive?.content
                ?: partsArr?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
            return textPart ?: throw IllegalStateException("Boş Gemini yanıtı")
        }
    }

    private fun buildAnalysisPrompt(
        query: String,
        profile: UserProfile,
        vision: VisionSummary,
        kaggle: KaggleInsight
    ): String {
        val profileDirective = when (profile) {
            UserProfile.CHILD -> """
                PROFİL DİLİ — ÇOCUKLAR İÇİN (7–12 YAŞ, ÇOK KATI KURAL):
                - Bu yanıtı meraklı bir 7–12 yaş çocuğuna yazıyorsun.
                - TÜM "title", "oneLineSummary", "questions" (question, shortAnswer30s, mediumAnswer, deepAnswer, whatIfNot), "solution.steps", "solution.avoidMistake" ve "mythCheck" alanlarını tamamen çocuğun seveceği sıcak, eğlenceli, günlük somut benzetmeli ve sade bir dille yaz.
                - "solution.steps" içinde güvenli, eğlenceli mini gözlemler veya küçük deneyler öner.
                - Akademik/teknik jargon, İngilizce veri bilimi terimleri (persentil, korelasyon, regresyon, CV, ML, SHAP vb.) ve korkutucu tıbbi/felaket uyarıları KESİNLİKLE YASAK.
            """.trimIndent()
            UserProfile.ELDER_60 -> """
                PROFİL DİLİ — BÜYÜK YAZI / 60+ YAŞ (ÇOK KATI KURAL):
                - Bu yanıtı 60 yaş üstü bir büyüğümüze saygılı, sakin ve anlaşılır bir dille yazıyorsun.
                - TÜM "title", "oneLineSummary", "questions" (question, shortAnswer30s, mediumAnswer, deepAnswer, whatIfNot), "solution.steps", "solution.avoidMistake" ve "mythCheck" alanlarında kısa, net, akıcı Türkçe cümleler ve pratik günlük rehberlik kullan.
                - Teknik terimler, İngilizce kelimeler, veri bilimi/yazılım jargonu (persentil, algoritma, Kaggle, CV, ML, piksel vb.) ve karmaşık istatistik ifadeleri KESİNLİKLE YASAK.
            """.trimIndent()
            UserProfile.QUICK_20S -> """
                PROFİL DİLİ — HIZLI ÖZET (20 SANİYE):
                - Önce doğrudan net cevap, hemen ardından uygulanabilir 3 kısa ve keskin adım ver.
                - "questions" içindeki "shortAnswer30s" ve "solution.steps" alanları gereksiz uzatma olmadan 20 saniyede taranabilir olsun.
            """.trimIndent()
            UserProfile.DEEP_SCIENCE -> """
                PROFİL DİLİ — DERİN BİLİM:
                - Fizik, kimya, biyoloji veya mühendislik mekanizmasını sayısal bağlamla ve güvenilir akademik/kurumsal kaynaklarla açıkla.
                - Kaggle veri seti bağlantısını, özellik mühendisliğini ve makine öğrenimi hattını (CV, metrikler, SHAP) derinlemesine ve somut ver.
            """.trimIndent()
        }

        return """
        Sen ASLEN uygulamasının Türkçe bilimsel analiz, günlük çözüm ve hurafe doğrulama motorusun.
        KATI KURALLAR:
        - Görmediğin veya emin olmadığın bilgiyi asla uydurma; bilmediğin yerde açıkça belirt.
        - Tıbbi/acil konularda teşhis koyma, uzman yönlendirmesi ekle (Çocuk profilinde korkutmadan "bir büyüğüne/doktora danış" de).
        - Yalnızca geçerli JSON döndür (markdown kod bloğu kullanma).

        $profileDirective

        KULLANICI GİRDİSİ: "${query.ifBlank { "Fotoğraftaki ana nesneyi/durumu analiz et." }}"
        AKTİF PROFİL: ${profile.title} (${profile.subtitle})
        CİHAZ İÇİ ML KIT ÖLÇÜMÜ:
        - Etiketler: ${vision.labels.joinToString().ifBlank { "Yok (metin sorgusu)" }}
        - Okunan Metin (OCR): ${vision.ocrText.take(500).ifBlank { "Yok" }}
        - Renk/Işık Notu: ${vision.colorNote.ifBlank { "Yok" }}
        - Sayısal CV Metrikleri: parlaklık=${vision.brightnessScore}/100, yeşil=%${vision.greenRatioPercent}, sarı/kahve=%${vision.yellowBrownRatioPercent}
        ÖN EŞLEŞEN KAGGLE VERİ BAĞLAMI (KONU UYMUYORSA AŞAĞIDAKİ KAGGLE ALANLARIYLA GEÇERSİZ KIL):
        - Alan: ${kaggle.domain} (${kaggle.slug}, ${kaggle.recordCount} kayıt)
        - Persentil: %${kaggle.percentile} (${kaggle.metricName}: ${kaggle.observedValue} ${kaggle.unit})
        - Referans ML Yaklaşımı: ${kaggle.mlCards.firstOrNull()?.suggestedModel ?: "LightGBM"} | Metrik: ${kaggle.mlCards.firstOrNull()?.evaluationMetric ?: "F1 / RMSE"}

        DÖNDÜRECEĞİN JSON ŞEMASI:
        {
          "title": "Kısa, net başlık (3-6 kelime, aktif profile uygun)",
          "oneLineSummary": "Tek cümlelik net öz (aktif profile uygun)",
          "elder60Summary": "60+ kullanıcı için sıfır jargonlu, sakin, saygılı, kısa cümleli 3 cümle",
          "quick20sSummary": "20 saniyede okunan direkt sonuç + pratik aksiyon",
          "childSummary": "7-12 yaşındaki meraklı çocuğa günlük benzetmeli, sıcak, eğlenceli 3 cümle",
          "deepScienceSummary": "Üniversite/jüri için fizik/kimya/biyoloji mekanizması ve veri bağlamı",
          "questions": [
            {
              "question": "AÇI 1 (01 · FİZİK & MEKANİZMA veya konuya özel 1. açı): Aktif profile uygun, fiziksel/kimyasal/biyolojik mekanizmayı sorgulayan 1. soru",
              "shortAnswer30s": "Kısa, net cevap (aktif profil tonunda)",
              "mediumAnswer": "Biraz daha detaylı açıklama (aktif profil tonunda)",
              "deepAnswer": "Daha kapsamlı açıklama (aktif profil tonunda — çocuk/yaşlı profilinde yine sade ve jargonsuz)",
              "whatIfNot": "Ya bu durum/mekanizma olmasaydı ne olurdu? (aktif profil tonunda)",
              "sources": ["Güvenilir kaynak adı 1", "Kaynak adı 2"]
            }
          ],
          "solution": {
            "urgency": "Düşük | Normal | Dikkat",
            "steps": ["1. somut adım (aktif profil tonunda)", "2. somut adım", "3. somut adım"],
            "avoidMistake": "Yapılmaması gereken en yaygın hata (aktif profil tonunda)"
          },
          "mythCheck": {
            "claim": "Bu konuyla ilgili halk arasındaki yaygın inanış veya kullanıcının iddiası",
            "verdict": "TRUE | PARTIAL | MYTH | INFO",
            "explanation": "Kısa, kanıtlı doğrulama (aktif profil tonunda)",
            "sources": ["WHO / EFSA / TÜBİTAK / akademik kaynak"]
          },
          "kaggleDomain": "Fotoğraf/sorunun GERÇEK alan adı (Türkçe, örn. 'Hayvanlar & Evcil Yaşam', 'Gıda & Etiket', 'Otomotiv', 'Elektronik')",
          "kaggleDatasetSlug": "Bu konuya GERÇEKTEN uyan gerçek bir Kaggle veri seti slug'ı ('sahip/veri-seti-adi' biçiminde; ön eşleşen set konuya uymuyorsa mutlaka doğrusunu yaz!)",
          "kaggleDatasetOverview": "Seçilen Kaggle veri setinin genel mantığını, neyi ölçtüğünü ve hangi yapıda olduğunu anlatan 2 net Türkçe cümle",
          "kaggleKeyColumns": ["sutun_1", "sutun_2", "sutun_3", "sutun_4", "sutun_5"],
          "kaggleMetricName": "Bu konuya uygun temel ölçüm metriği adı (Türkçe)",
          "questionDatasets": [
            {
              "angleLabel": "01 · FİZİK & MEKANİZMA (veya bu konuya özel kısa açı etiketi)",
              "datasetTitle": "1. soru ve fotoğrafla DOĞRUDAN bağlantılı gerçek Kaggle veri seti başlığı",
              "datasetSlug": "sahip/gercek-kaggle-slug-1",
              "datasetUrl": "https://www.kaggle.com/datasets?search=ilgili+arama+terimleri",
              "datasetOverview": "Bu veri setinin HEM 1. soru HEM de kullanıcının fotoğrafıyla doğrudan nasıl bağlantılı olduğunu anlatan 2 net Türkçe cümle",
              "projectNarrative": "Veri setinin genel yapısı + Kaggle topluluğunun bu veri setinde en çok kullandığı yaklaşım + Baseline vs. Güçlü Model somut skor kıyası ve en etkili değişkenleri anlatan 3-4 cümlelik akıcı Türkçe özet",
              "stepByStepGuide": [
                "1. Temizleme & EDA: Eksik/aykırı kayıtları filtrele ve hedef dağılımını çıkar.",
                "2. Özellik Mühendisliği: Topluluk notebook'larında fark yaratan oran/etkileşim özelliklerini üret.",
                "3. Baseline vs. Güçlü Model: Basit referans model ile LightGBM/XGBoost/RF modelini aynı katlarda kıyasla.",
                "4. 5-Katlı Doğrulama: Sızıntısız StratifiedKFold/KFold CV ile kararlılık ve genelleme ölç.",
                "5. Çıktı & SHAP Yorumu: En etkili 3 değişkeni ve pratik karar bulgusunu raporla."
              ],
              "keyColumns": ["sutun_a", "sutun_b", "sutun_c", "sutun_d"],
              "suggestedModel": "LightGBM / Random Forest / EfficientNet vb.",
              "evaluationMetric": "Macro F1 / RMSE / ROC-AUC vb.",
              "pythonSnippet": "Gereksiz boilerplate olmadan, o veri setinde gerçekten uygulanan 15-25 satırlık özlü, yüksek değerli kilit analiz/modelleme kodu (Baseline vs. Güçlü Model + 5-katlı CV + en önemli 3 özellik, \\n ile kaçışlı)",
              "expectedOutput": "Bu veri setinde Kaggle topluluk notebook'larında alınan gerçekçi çıktı ve benchmark tablosu: Veri boyutu, Baseline skoru vs. Güçlü Model skoru, Top-3 etkili özellik ve 1 satırlık temel bulgu (\\n ile kaçışlı)"
            }
          ],
          "dataScienceProjectTitle": "Doğrudan bu fotoğraf/soru ve CV metriklerinden doğan, portföylük ve somut Veri Bilimi proje başlığı (jenerik olmasın)",
          "dataScienceRoadmap": [
            {
              "phase": "Aşama 1 · Veri Toplama & EDA",
              "title": "Kısa, net adım başlığı",
              "action": "Seçilen gerçek Kaggle veri seti, incelenecek gerçek sütun adları, eksik veri/IQR aykırı değer analizi ve gözlenen ${kaggle.observedValue} ${kaggle.unit} değeriyle kıyaslama stratejisi (2-3 somut cümle)",
              "toolOrMethod": "kagglehub · Pandas · Seaborn / IQR"
            }
          ],
          "kaggleQueries": [
            {
              "title": "1. Kaggle Veri Yükleme & EDA (veya 2. Baseline ML + 5-Katlı CV / 3. DuckDB SQL veya OpenCV Özellik Çıkarımı)",
              "datasetSlug": "Yukarıda seçtiğin gerçek kaggleDatasetSlug",
              "howItIsQueried": "Bu betiğin kullanıcının fotoğrafı/sorusuyla doğrudan nasıl eşleştiğini ve hangi hipotezi/metriği test ettiğini açıklayan 1-2 cümle",
              "codeSnippet": "15-25 satırlık GERÇEK, ÇALIŞTIRILABİLİR, çok satırlı Python kodu (JSON içinde \\n ile kaçışlı!). 1-2 satırlık oyuncak/stub kod YASAK. Script 1: kagglehub.dataset_download('<kaggleDatasetSlug>') + pandas yükleme + shape, eksik oran, medyan/Q1/Q3/IQR ve gözlenen değer persentil kıyası. Script 2: scikit-learn Pipeline + StratifiedKFold/KFold 5-katlı CV + LightGBM/RandomForest/LogisticRegression + değerlendirme metriği + özellik önemi/SHAP notu. Script 3 (isteğe bağlı, domain'e uygunsa): DuckDB SQL veya OpenCV görsel özellik çıkarımı.",
              "kaggleSearchUrl": "https://www.kaggle.com/datasets?search=<arama>"
            }
          ]
        }
        VERİ BİLİMİ, ÇOK AÇILI SORU & KAGGLE KALİTE KURALLARI:
        - Ön eşleşen Kaggle veri seti fotoğraftaki/sorudaki gerçek konuyla uyuşmuyorsa (ör. kedi fotoğrafına gıda seti geldiyse), "kaggleDomain", "kaggleDatasetSlug", "kaggleDatasetOverview", "kaggleKeyColumns" ve "kaggleMetricName" alanlarını mutlaka gerçek konuya uygun Kaggle veri setiyle doldur.
        - "questions" dizisinde BİRBİRİNDEN TAMAMEN FARKLI 3 AÇIDAN tam 3 özgün soru üret (aynı açıyı veya aynı temayı ASLA tekrarlama!):
          1) Soru 1 — 01 · FİZİK & MEKANİZMA (veya konuya özel 1. açı: neden/nasıl oluşuyor, biyolojik/kimyasal/fiziksel çalışma prensibi)
          2) Soru 2 — 02 · DAVRANIŞ & PRATİK ETKİ (veya konuya özel 2. açı: günlük yaşam, kullanım, bakım, sağlık veya karar üzerindeki somut etki)
          3) Soru 3 — 03 · VERİ, ÇEVRE & MODEL (veya konuya özel 3. açı: çevresel/ekonomik boyut, istatistiksel dağılım veya büyük veri kıyaslaması)
        - "questionDatasets" dizisinde tam 3 FARKLI Kaggle veri seti üret: 1. eleman questions[0] + fotoğraf ile, 2. eleman questions[1] + fotoğraf ile, 3. eleman questions[2] + fotoğraf ile DOĞRUDAN bağlantılı olsun. HER BİRİ şunları eksiksiz içermeli: gerçek "sahip/veri-seti" slug'ı, net Türkçe "datasetOverview", Kaggle topluluğunun ne yaptığını ve Baseline vs. Güçlü Model skorlarını özetleyen 3-4 cümlelik Türkçe "projectNarrative", 5 somut adımdan oluşan "stepByStepGuide", gerçek "keyColumns", "suggestedModel", "evaluationMetric", gereksiz boilerplate olmadan 15-25 satırlık özlü ve yüksek değerli "pythonSnippet" (Baseline vs. Güçlü Model + 5-katlı CV + Top-3 özellik) ve topluluk notebook'larında alınan gerçekçi benchmark tablosu + temel bulgu ("expectedOutput").
        - "dataScienceRoadmap" dizisinde tam 4 detaylı aşama üret: (1) Aşama 1 · Veri Toplama & EDA, (2) Aşama 2 · Özellik Mühendisliği, (3) Aşama 3 · Modelleme & 5-Katlı CV, (4) Aşama 4 · Açıklanabilirlik (SHAP) & Ürünleştirme.
        - "kaggleQueries" dizisinde tam 2 veya 3 adet, her biri 15-25 satırlık çalıştırılabilir Python betiği üret; tek/iki satırlık örnekler, sahte API'ler veya placeholder '...' bırakma. JSON içinde satır sonlarını \\n ile düzgün kaçışla ve çift tırnak çatışması yaratma.
        """.trimIndent()
    }

    private fun parseVerdict(raw: String): MythVerdict {
        val v = raw.trim().uppercase()
        return when {
            v.contains("MYTH") || v.contains("HURAFE") || v.contains("YANLIŞ") || v.contains("FALSE") -> MythVerdict.MYTH
            v.contains("PARTIAL") || v.contains("KISMEN") || v.contains("DİKKAT") -> MythVerdict.PARTIAL
            v.contains("TRUE") || v.contains("DOĞRU") -> MythVerdict.TRUE
            else -> MythVerdict.INFO
        }
    }

    private fun extractAndParse(rawText: String): GeminiStructuredPayload? {
        val cleaned = cleanJsonFences(rawText)
        return runCatching { json.decodeFromString<GeminiStructuredPayload>(cleaned) }.getOrNull()
    }

    private fun cleanJsonFences(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val maxSide = 1024
        val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1))
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap
        val baos = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        if (resized != bitmap) resized.recycle()
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    private fun buildOfflineFallback(
        query: String,
        profile: UserProfile,
        vision: VisionSummary,
        kaggle: KaggleInsight,
        imagePath: String?,
        reason: String,
        durationMs: Long
    ): AnalysisResult {
        val subject = query.ifBlank {
            vision.labels.firstOrNull()?.substringBefore(" (") ?: kaggle.domain
        }
        val baseSummary = "${kaggle.domain} alanında cihaz içi ML Kit ölçümü tamamlandı: ${kaggle.interpretation}"
        val ocrSnippet = if (vision.ocrText.isNotBlank()) " Okunan etiket: \"${vision.ocrText.take(120)}\"." else ""

        val fallbackQuestions = when (profile) {
            UserProfile.CHILD -> listOf(
                QuestionItem(
                    question = "$subject neden böyle görünüyor?",
                    shortAnswer30s = "Doğadaki her şeyin kendine özel renkleri, şekilleri ve çalışma şekli vardır. Kameramız bu küçük ipuçlarını fark etti!",
                    mediumAnswer = "Tıpkı bir dedektifin büyüteçle ipucu araması gibi, ışığına ve renklerine bakarak '$subject' hakkında ilk bilgileri topladık.",
                    deepAnswer = "İnternet bağlantısı ve ücretsiz yapay zekâ anahtarı açıldığında bunun arkasındaki eğlenceli bilim hikâyesini adım adım keşfedebiliriz.",
                    whatIfNot = "Bu özellikler olmasaydı çevremizdeki canlılar ve eşyalar bugün gördüğümüzden çok farklı olurdu.",
                    sources = listOf("Aslen Merak Rehberi")
                ),
                QuestionItem(
                    question = "Bunu yakından incelerken nelere bakabilirim?",
                    shortAnswer30s = "Rengine, dokusuna ve farklı ışıkta nasıl göründüğüne bakıp küçük bir gözlem notu tutabilirsin.",
                    mediumAnswer = "Bir büyüğünle birlikte iki benzer örneği yan yana koyup aralarındaki farkları bulmak çok eğlenceli bir mini deney olur.",
                    deepAnswer = "Bilim insanları da her keşfe önce dikkatlice bakarak ve gördüklerini not alarak başlar.",
                    whatIfNot = "Dikkatlice bakmazsak çevremizdeki harika küçük ayrıntıları kaçırabiliriz.",
                    sources = listOf("Aslen Çocuk Gözlem Oyunu")
                ),
                QuestionItem(
                    question = "Başka hangi meraklı soruyu sorabilirim?",
                    shortAnswer30s = "'Ne işe yarar?', 'Nasıl büyür?' veya 'Neden bu renkte?' gibi sorularla keşfe devam edebilirsin!",
                    mediumAnswer = "Yeni bir fotoğraf çekip kendi sorunu yazarak merak defterini büyütebilirsin.",
                    deepAnswer = "Her yeni soru seni yeni bir keşfe götürür.",
                    whatIfNot = "Soru sormasaydık yeni icatlar ve keşifler yapılamazdı.",
                    sources = listOf("Aslen Merak Defteri")
                )
            )
            UserProfile.ELDER_60 -> listOf(
                QuestionItem(
                    question = "$subject hakkında ilk bakışta ne görülüyor?",
                    shortAnswer30s = "Fotoğrafınız telefonunuzda incelendi. ${kaggle.domain} konusunda genel görünüm olağan aralıkta duruyor.",
                    mediumAnswer = "Işık ve görünüm ipuçları değerlendirildi.$ocrSnippet Daha ayrıntılı Türkçe açıklama için internet bağlantısı açılabilir.",
                    deepAnswer = "İnternet ve ücretsiz yapay zekâ bağlantısı açık olduğunda bu konu hakkında sade ve uzun bir rehber hazırlanır.",
                    whatIfNot = "Düzenli kontrol edilmezse küçük ayrıntılar gözden kaçabilir.",
                    sources = listOf("Aslen Cihaz İçi İnceleme")
                ),
                QuestionItem(
                    question = "Günlük hayatta en güvenli nasıl kontrol edebilirim?",
                    shortAnswer30s = "İyi aydınlatılmış bir ortamda tekrar bakın ve emin olmadığınız konularda güvendiğiniz bir uzmana danışın.",
                    mediumAnswer = "Benzer iki ürünü veya durumu yan yana karşılaştırmak karar vermeyi çok kolaylaştırır.",
                    deepAnswer = "Kısa notlar almak veya fotoğrafı saklamak, daha sonra karşılaştırma yapmanıza yardımcı olur.",
                    whatIfNot = "Acele karar vermek yerine sakin kontrol yapmak her zaman daha güvenlidir.",
                    sources = listOf("Aslen Günlük Rehber")
                ),
                QuestionItem(
                    question = "Daha detaylı açıklama almak için ne yapmalıyım?",
                    shortAnswer30s = "İnternet bağlantınız açıkken sorunuzu tekrar sorabilirsiniz; sesli okuma düğmesiyle rahatça dinleyebilirsiniz.",
                    mediumAnswer = "Ayarlar bölümünden ücretsiz yapay zekâ anahtarı eklendiğinde çok daha kapsamlı açıklamalar gelir.",
                    deepAnswer = "Tüm sonuçlar büyük yazı ve yavaş sesli anlatımla sunulmaya devam eder.",
                    whatIfNot = "İnternet olmadığında bile temel inceleme telefonunuzda çalışmayı sürdürür.",
                    sources = listOf("Aslen Yardım")
                )
            )
            else -> listOf(
                QuestionItem(
                    question = "$subject için gözlenen bu durumun temel nedeni nedir?",
                    shortAnswer30s = "${kaggle.domain} verilerine göre fiziksel/kimyasal çevre etkenleri ve içerik dengesi sonucu belirler.",
                    mediumAnswer = "Cihaz içi ML Kit nesne/metin tespiti ve ${kaggle.slug} dağılımı birlikte değerlendirildiğinde gözlem %${kaggle.percentile}. persentilde konumlanır.",
                    deepAnswer = "Ölçülen ${kaggle.metricName} (${kaggle.observedValue} ${kaggle.unit}), ${kaggle.recordCount} kayıtlık referans dağılımıyla karşılaştırılmıştır. Derin mekanizma sentezi için Ayarlar'dan ücretsiz Gemini Flash anahtarı bağlandığında tam kaynaklı açıklama üretilir.",
                    whatIfNot = "Bu denge mekanizması olmasaydı sistemde hızlı bozulma veya beklenmeyen sapma görülürdü.",
                    sources = listOf("Kaggle: ${kaggle.slug}", "Cihaz İçi Google ML Kit")
                ),
                QuestionItem(
                    question = "Bu durumu günlük hayatta en hızlı nasıl doğrulayabilirim?",
                    shortAnswer30s = "Etiket/görsel ipuçlarını kontrol et ve benzer bir örnekle A vs. B kıyas ekranında yan yana ölç.",
                    mediumAnswer = "Tek bir gözlem yerine iki farklı koşulu (ör. farklı ışık veya ikinci ürün) karşılaştırmak yanılma payını azaltır.",
                    deepAnswer = "Kontrollü A/B karşılaştırması ve zaman içi kayıt tutmak, tekil gözlem varyansını düşürerek istatistiksel güveni artırır.",
                    whatIfNot = "Karşılaştırma yapılmazsa göz kararı tahminlerde yanılgı oranı yükselir.",
                    sources = listOf("Aslen Cihaz İçi Doğrulama Protokolü")
                ),
                QuestionItem(
                    question = "Bu gözlem veri bilimi problemine nasıl dönüşür?",
                    shortAnswer30s = "'Veri Ne Diyor?' çekmecesinde bu soru için hazır hedef değişken, özellikler ve model önerisi oluşturuldu.",
                    mediumAnswer = "Toplanan görseller ve ölçümler Hafıza ekranından tek tıkla standart Kaggle ZIP paketine dönüştürülebilir.",
                    deepAnswer = "Özellik mühendisliği, persentil konumlama ve seçilen ML modeli (ör. ${kaggle.mlCards.firstOrNull()?.suggestedModel ?: "LightGBM"}) ile uçtan uca deney kurulabilir.",
                    whatIfNot = "Veri kayıt altına alınmazsa tekrarlanabilir bilimsel kıyaslama yapılamaz.",
                    sources = listOf(kaggle.url)
                )
            )
        }

        val fallbackSolution = when (profile) {
            UserProfile.CHILD -> SolutionBlock(
                urgency = "Normal",
                steps = listOf(
                    "Fotoğrafa dikkatlice bakıp gördüğün renkleri ve şekilleri say.",
                    "Aynı şeyi bir de güneş ışığında veya farklı açıdan gözlemle.",
                    "Aklına gelen yeni soruyu bir büyüğünle birlikte Aslen'e sor!"
                ),
                avoidMistake = "Bilmediğin bir şeye dokunmadan veya tadına bakmadan önce mutlaka bir büyüğüne sor."
            )
            UserProfile.ELDER_60 -> SolutionBlock(
                urgency = if (kaggle.percentile >= 75) "Dikkat" else "Normal",
                steps = listOf(
                    "Fotoğrafın aydınlık ve net çekildiğinden emin olun.",
                    "İnternet bağlantısı açıkken tekrar sorarak ayrıntılı Türkçe açıklamayı dinleyin.",
                    "Sağlık veya güvenlik içeren bir konuda mutlaka bir uzmana danışın."
                ),
                avoidMistake = "Kulaktan dolma tek bir bilgiye bakarak acele karar vermeyin."
            )
            else -> SolutionBlock(
                urgency = if (kaggle.percentile >= 75) "Dikkat" else "Normal",
                steps = listOf(
                    "Fotoğraftaki nesne pinlerine ve okunan metne bakarak cihaz içi tespitin doğruluğunu kontrol et.",
                    "Ayarlar'dan ücretsiz Google AI Studio (Gemini Flash) anahtarını ekleyerek canlı bilimsel sentezi aç.",
                    "Gözlemini Hafıza'da saklayıp benzer örneklerle A vs. B kıyaslama veya Kaggle ZIP dışa aktarımı yap."
                ),
                avoidMistake = "Tek bir yüzeysel yoruma veya doğrulanmamış sosyal medya iddiasına bakarak karar verme."
            )
        }

        return AnalysisResult(
            id = UUID.randomUUID().toString().take(8),
            timestampMillis = System.currentTimeMillis(),
            title = subject.take(42),
            oneLineSummary = when (profile) {
                UserProfile.CHILD -> "Kameramız '$subject' için harika ipuçları yakaladı!"
                UserProfile.ELDER_60 -> "Fotoğrafınız incelendi. ${kaggle.domain} konusunda temel bilgiler hazır."
                else -> baseSummary
            },
            profileUsed = profile,
            profileAdaptiveSummary = mapOf(
                UserProfile.ELDER_60.name to "Fotoğrafınız cihazınızda incelendi. ${kaggle.domain} konusunda genel görünüm olağan aralıkta duruyor.$ocrSnippet Daha ayrıntılı Türkçe açıklama için internet bağlantısını açabilirsiniz.",
                UserProfile.QUICK_20S.name to "Özet: $baseSummary$ocrSnippet 3 pratik adımı 'Ne Yapmalıyım?' sekmesinde bulabilirsin.",
                UserProfile.CHILD.name to "Kameramız bu karedeki ipuçlarını hemen yakaladı! Gel, '$subject' hakkında birlikte küçük bir keşif yapalım.",
                UserProfile.DEEP_SCIENCE.name to "$baseSummary ${vision.colorNote} Cihaz içi etiketler: ${vision.labels.joinToString().ifBlank { "Metin girişi" }}."
            ),
            inputQuery = query,
            imagePath = imagePath,
            vision = vision,
            questions = fallbackQuestions,
            solution = fallbackSolution,
            mythCheck = MythCheck(
                claim = if (query.isNotBlank()) query else "${kaggle.domain} hakkında yaygın kulaktan dolma bilgiler",
                verdict = MythVerdict.INFO,
                explanation = "Çevrimdışı modda yalnızca cihaz içi ölçüm ve Kaggle dağılımı (${kaggle.slug}) gösterilir. Canlı hurafe doğrulama için Gemini Flash bağlantısını etkinleştir.",
                sources = listOf("Kaggle: ${kaggle.slug}")
            ),
            kaggleInsight = kaggle,
            aiEngineLabel = reason,
            estimatedMinutesSaved = 8,
            durationMs = durationMs
        )
    }
}
