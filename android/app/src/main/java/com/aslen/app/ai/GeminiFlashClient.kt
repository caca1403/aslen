package com.aslen.app.ai

import android.graphics.Bitmap
import android.util.Base64
import com.aslen.app.BuildConfig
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
    val kaggleQueries: List<KaggleQueryExample> = emptyList()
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
        val rawModel = settings.geminiModel.trim().ifBlank { BuildConfig.GEMINI_MODEL.ifBlank { "gemini-3.5-flash" } }
        val effectiveModel = rawModel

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
            callGeminiEndpoint(
                workerUrl = effectiveWorker,
                apiKey = effectiveKey,
                model = effectiveModel,
                prompt = prompt,
                bitmaps = listOfNotNull(bitmap)
            )
        }

        val parsed = rawResult.getOrNull()?.let { extractAndParse(it) }
        val elapsed = System.currentTimeMillis() - start

        if (parsed != null) {
            val engineTag = if (effectiveWorker.isNotBlank()) "Gemini Flash (Edge Worker)" else "Gemini Flash ($effectiveModel)"
            val dynamicKaggle = kaggle.copy(
                projectTitle = parsed.dataScienceProjectTitle.ifBlank { kaggle.projectTitle },
                projectRoadmap = parsed.dataScienceRoadmap.take(4).ifEmpty { kaggle.projectRoadmap },
                kaggleQueries = parsed.kaggleQueries.take(3).map { q ->
                    val safeUrl = if (q.kaggleSearchUrl.startsWith("https://www.kaggle.com/")) q.kaggleSearchUrl
                    else "https://www.kaggle.com/search?q=" + java.net.URLEncoder.encode(q.datasetSlug.ifBlank { parsed.title }, "UTF-8")
                    q.copy(kaggleSearchUrl = safeUrl)
                }.ifEmpty { kaggle.kaggleQueries }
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
        val rawModel = settings.geminiModel.trim().ifBlank { BuildConfig.GEMINI_MODEL.ifBlank { "gemini-3.5-flash" } }
        val effectiveModel = rawModel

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
                winnerSummary = "Cihaz içi kıyaslama tamamlandı. Daha derin içerik ve fiyat/kalite yorumu için Ayarlar'dan ücretsiz Gemini Flash anahtarı ekle.",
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

        val text = runCatching {
            callGeminiEndpoint(effectiveWorker, effectiveKey, effectiveModel, prompt, listOf(bitmapA, bitmapB))
        }.getOrNull()

        if (text != null) {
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
                    aiEngineLabel = if (effectiveWorker.isNotBlank()) "Gemini Flash (Edge Worker)" else "Gemini Flash ($effectiveModel)"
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
                    .put("temperature", 0.3)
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
    ): String = """
        Sen ASLEN uygulamasının Türkçe bilimsel analiz, günlük çözüm ve hurafe doğrulama motorusun.
        KATI KURALLAR:
        - Görmediğin veya emin olmadığın bilgiyi asla uydurma; bilmediğin yerde açıkça belirt.
        - Tıbbi/acil konularda teşhis koyma, uzman yönlendirmesi ekle.
        - Yalnızca geçerli JSON döndür (markdown kod bloğu kullanma).

        KULLANICI GİRDİSİ: "${query.ifBlank { "Fotoğraftaki ana nesneyi/durumu analiz et." }}"
        AKTİF PROFİL: ${profile.title} (${profile.subtitle})
        CİHAZ İÇİ ML KIT ÖLÇÜMÜ:
        - Etiketler: ${vision.labels.joinToString().ifBlank { "Yok (metin sorgusu)" }}
        - Okunan Metin (OCR): ${vision.ocrText.take(500).ifBlank { "Yok" }}
        - Renk/Işık Notu: ${vision.colorNote.ifBlank { "Yok" }}
        - Sayısal CV Metrikleri: parlaklık=${vision.brightnessScore}/100, yeşil=%${vision.greenRatioPercent}, sarı/kahve=%${vision.yellowBrownRatioPercent}
        KAGGLE VERİ BAĞLAMI:
        - Alan: ${kaggle.domain} (${kaggle.slug}, ${kaggle.recordCount} kayıt)
        - Persentil: %${kaggle.percentile} (${kaggle.metricName}: ${kaggle.observedValue} ${kaggle.unit})
        - Referans ML Yaklaşımı: ${kaggle.mlCards.firstOrNull()?.suggestedModel ?: "LightGBM"} | Metrik: ${kaggle.mlCards.firstOrNull()?.evaluationMetric ?: "F1 / RMSE"}

        DÖNDÜRECEĞİN JSON ŞEMASI:
        {
          "title": "Kısa, net başlık (3-6 kelime)",
          "oneLineSummary": "Tek cümlelik net öz",
          "elder60Summary": "60+ kullanıcı için sıfır jargonlu, çok net, kısa cümleli 3 cümle",
          "quick20sSummary": "Çalışan için 20 saniyede okunan direkt sonuç + aksiyon",
          "childSummary": "10 yaşındaki çocuğa günlük benzetmeli sıcak 3 cümle",
          "deepScienceSummary": "Üniversite/jüri için fizik/kimya/biyoloji mekanizması ve veri bağlamı",
          "questions": [
            {
              "question": "Merak uyandıran 1. soru (Neden...?)",
              "shortAnswer30s": "30 saniyelik net cevap",
              "mediumAnswer": "Biraz daha detaylı mekanizma",
              "deepAnswer": "Derin bilimsel açıklama",
              "whatIfNot": "Ya bu mekanizma olmasaydı ne olurdu?",
              "sources": ["Güvenilir kaynak adı 1", "Kaynak adı 2"]
            }
          ],
          "solution": {
            "urgency": "Düşük | Normal | Dikkat",
            "steps": ["1. somut adım", "2. somut adım", "3. somut adım"],
            "avoidMistake": "Yapılmaması gereken en yaygın hata"
          },
          "mythCheck": {
            "claim": "Bu konuyla ilgili halk arasındaki yaygın inanış veya kullanıcının iddiası",
            "verdict": "TRUE | PARTIAL | MYTH | INFO",
            "explanation": "Kısa, kanıtlı doğrulama",
            "sources": ["WHO / EFSA / TÜBİTAK / akademik kaynak"]
          },
          "dataScienceProjectTitle": "Doğrudan bu fotoğraf/soru ve CV metriklerinden doğan, portföylük ve somut Veri Bilimi proje başlığı (jenerik olmasın)",
          "dataScienceRoadmap": [
            {
              "phase": "Aşama 1 · Veri Toplama & EDA",
              "title": "Kısa, net adım başlığı",
              "action": "Kullanılacak Kaggle veri seti, incelenecek gerçek sütun adları, eksik veri/IQR aykırı değer analizi ve gözlenen ${kaggle.observedValue} ${kaggle.unit} değeriyle kıyaslama stratejisi (2-3 somut cümle)",
              "toolOrMethod": "kagglehub · Pandas · Seaborn / IQR"
            }
          ],
          "kaggleQueries": [
            {
              "title": "1. Kaggle Veri Yükleme & EDA (veya 2. Baseline ML + 5-Katlı CV / 3. DuckDB SQL veya OpenCV Özellik Çıkarımı)",
              "datasetSlug": "${kaggle.slug}",
              "howItIsQueried": "Bu betiğin kullanıcının fotoğrafı/sorusuyla doğrudan nasıl eşleştiğini ve hangi hipotezi/metriği test ettiğini açıklayan 1-2 cümle",
              "codeSnippet": "15-25 satırlık GERÇEK, ÇALIŞTIRILABİLİR, çok satırlı Python kodu (JSON içinde \\n ile kaçışlı!). 1-2 satırlık oyuncak/stub kod YASAK. Script 1: kagglehub.dataset_download('${kaggle.slug}') + pandas yükleme + shape, eksik oran, medyan/Q1/Q3/IQR ve gözlenen değer persentil kıyası. Script 2: scikit-learn Pipeline + StratifiedKFold/KFold 5-katlı CV + LightGBM/RandomForest/LogisticRegression + değerlendirme metriği + özellik önemi/SHAP notu. Script 3 (isteğe bağlı, domain'e uygunsa): DuckDB SQL veya OpenCV görsel özellik çıkarımı.",
              "kaggleSearchUrl": "https://www.kaggle.com/datasets/${kaggle.slug}"
            }
          ]
        }
        VERİ BİLİMİ & KAGGLE KALİTE KURALLARI:
        - "questions" dizisinde tam 3 özgün soru üret.
        - "dataScienceRoadmap" dizisinde tam 4 detaylı aşama üret: (1) Aşama 1 · Veri Toplama & EDA, (2) Aşama 2 · Özellik Mühendisliği, (3) Aşama 3 · Modelleme & 5-Katlı CV, (4) Aşama 4 · Açıklanabilirlik (SHAP) & Ürünleştirme.
        - "kaggleQueries" dizisinde tam 2 veya 3 adet, her biri 15-25 satırlık çalıştırılabilir Python betiği üret; tek/iki satırlık örnekler, sahte API'ler veya placeholder '...' bırakma. JSON içinde satır sonlarını \\n ile düzgün kaçışla ve çift tırnak çatışması yaratma.
    """.trimIndent()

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

        return AnalysisResult(
            id = UUID.randomUUID().toString().take(8),
            timestampMillis = System.currentTimeMillis(),
            title = subject.take(42),
            oneLineSummary = baseSummary,
            profileUsed = profile,
            profileAdaptiveSummary = mapOf(
                UserProfile.ELDER_60.name to "Fotoğrafınız cihazınızda incelendi. ${kaggle.domain} konusunda sonuç orta-normal aralıkta görünüyor (yüzde ${kaggle.percentile}).$ocrSnippet Detaylı yapay zekâ yorumu için internet ve Ayarlar'dan ücretsiz Gemini anahtarı ekleyebilirsiniz.",
                UserProfile.QUICK_20S.name to "Özet: $baseSummary$ocrSnippet 3 pratik adımı 'Ne Yapmalıyım?' sekmesinde bulabilirsin.",
                UserProfile.CHILD.name to "Telefonun kamerası bu karedeki ipuçlarını hemen inceledi! ${kaggle.recordCount} gerçek örnekle kıyaslayınca bizim gözlemimiz %${kaggle.percentile} sırasına yerleşti.",
                UserProfile.DEEP_SCIENCE.name to "$baseSummary ${vision.colorNote} Cihaz içi etiketler: ${vision.labels.joinToString().ifBlank { "Metin girişi" }}."
            ),
            inputQuery = query,
            imagePath = imagePath,
            vision = vision,
            questions = listOf(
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
            ),
            solution = SolutionBlock(
                urgency = if (kaggle.percentile >= 75) "Dikkat" else "Normal",
                steps = listOf(
                    "Fotoğraftaki nesne pinlerine ve okunan metne bakarak cihaz içi tespitin doğruluğunu kontrol et.",
                    "Ayarlar'dan ücretsiz Google AI Studio (Gemini Flash) anahtarını ekleyerek canlı bilimsel sentezi aç.",
                    "Gözlemini Hafıza'da saklayıp benzer örneklerle A vs. B kıyaslama veya Kaggle ZIP dışa aktarımı yap."
                ),
                avoidMistake = "Tek bir yüzeysel yoruma veya doğrulanmamış sosyal medya iddiasına bakarak karar verme."
            ),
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
