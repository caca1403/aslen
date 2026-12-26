package com.aslen.app.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.aslen.app.BuildConfig
import com.aslen.app.data.KaggleLiveDataset
import com.aslen.app.data.KaggleReferenceEngine
import com.aslen.app.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Serializable
private data class RawMythCheck(
    val claim: String = "",
    val verdict: String = "INFO",
    val explanation: String = "",
    val sources: List<String> = emptyList()
)

@Serializable
private data class GeminiPrimaryPayload(
    val title: String = "Görsel & Bilimsel Analiz",
    val oneLineSummary: String = "",
    val elder60Summary: String = "",
    val quick20sSummary: String = "",
    val childSummary: String = "",
    val deepScienceSummary: String = "",
    val questions: List<QuestionItem> = emptyList(),
    val solution: SolutionBlock = SolutionBlock(),
    val mythCheck: RawMythCheck = RawMythCheck(),
    val kaggleDomain: String = "",
    val kaggleSearchQueries: List<String> = emptyList(),
    val kaggleCandidateSlugs: List<String> = emptyList()
)

@Serializable
private data class GeminiKaggleSelectionItem(
    val angleIndex: Int = 0,
    val ref: String = "",
    val angleLabel: String = "",
    val whyThisDataset: String = "",
    val suggestedModel: String = "",
    val evaluationMetric: String = "",
    val keyColumns: List<String> = emptyList(),
    val projectNarrative: String = "",
    val stepByStepGuide: List<String> = emptyList(),
    val pythonSnippet: String = "",
    val expectedOutput: String = ""
)

@Serializable
private data class GeminiKaggleSelectionPayload(
    val primaryRef: String = "",
    val projectTitle: String = "",
    val metricName: String = "",
    val interpretation: String = "",
    val selections: List<GeminiKaggleSelectionItem> = emptyList()
)

private class HttpStatusException(val code: Int, message: String) : IllegalStateException(message)

/**
 * Tek ana AI motoru: Google Gemini Flash API (veya isteğe bağlı HTTPS Cloudflare Worker URL'i).
 * - Sabit 15-20 veri setlik JSON kataloğu yoktur!
 * - Önce görsel/soru analizi + İngilizce Kaggle arama sorguları üretir.
 * - Ardından tüm Kaggle'da canlı arama + doğrulama yapıp gerçek adayları Gemini'ye sunar.
 * - Gemini yalnızca canlı doğrulanmış gerçek Kaggle veri setleri arasından seçim ve kod üretir.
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
        obsId: String = UUID.randomUUID().toString().take(8),
        bitmap: Bitmap?,
        query: String,
        profile: UserProfile,
        vision: VisionSummary,
        kaggleEngine: KaggleReferenceEngine,
        settings: AppSettings,
        imagePath: String?,
        onProgress: (stepIndex: Int, stepText: String) -> Unit = { _, _ -> }
    ): AnalysisResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val rawWorker = settings.workerUrl.trim().ifBlank { BuildConfig.WORKER_URL.trim() }
        val effectiveWorker = if (rawWorker.startsWith("https://", ignoreCase = true)) rawWorker else ""
        val effectiveKey = settings.geminiApiKey.trim().ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
        val effectiveModel = normalizeGeminiModel(
            settings.geminiModel.trim().ifBlank { BuildConfig.GEMINI_MODEL }
        )

        if (effectiveWorker.isBlank() && effectiveKey.isBlank()) {
            onProgress(2, "3/4 · Kaggle'da gerçek veri setleri aranıyor…")
            val offlineQueries = buildFallbackSearchQueries(query, vision)
            val liveHits = kaggleEngine.discoverLiveDatasets(offlineQueries, maxResults = 6)
            val offlineInsight = buildLiveOnlyInsight(
                domain = query.ifBlank { vision.labels.firstOrNull()?.substringBefore(" (") ?: "Genel Gözlem" },
                queries = offlineQueries,
                candidates = liveHits,
                questions = emptyList()
            )
            return@withContext buildOfflineFallback(
                obsId = obsId,
                query = query,
                profile = profile,
                vision = vision,
                kaggle = offlineInsight,
                imagePath = imagePath,
                reason = "Çevrimdışı İnceleme (Ayarlar'dan Gemini anahtarı eklenebilir)",
                durationMs = System.currentTimeMillis() - start
            )
        }

        // 1. Aşama: Görsel + soru analizi + AI'ın tüm Kaggle için arama sorguları üretmesi
        onProgress(1, "2/4 · Cevap ve sorular hazırlanıyor…")
        val primaryPrompt = buildPrimaryAnalysisPrompt(query, profile, vision)
        val primaryResult = try {
            Result.success(
                callGeminiWithFallback(
                    workerUrl = effectiveWorker,
                    apiKey = effectiveKey,
                    preferredModel = effectiveModel,
                    prompt = primaryPrompt,
                    bitmaps = listOfNotNull(bitmap)
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Gemini primary analyze failed", t)
            Result.failure(t)
        }

        val primaryTriple = primaryResult.getOrNull()
        val usedModel = primaryTriple?.second ?: effectiveModel
        val usedWorker = primaryTriple?.third ?: false
        val parsed = primaryTriple?.first?.let { extractPrimary(it) }

        if (parsed == null) {
            val fallbackQueries = buildFallbackSearchQueries(query, vision)
            val liveHits = kaggleEngine.discoverLiveDatasets(fallbackQueries, maxResults = 6)
            val fallbackInsight = buildLiveOnlyInsight(
                domain = query.ifBlank { vision.labels.firstOrNull()?.substringBefore(" (") ?: "Genel Gözlem" },
                queries = fallbackQueries,
                candidates = liveHits,
                questions = emptyList()
            )
            val errMsg = primaryResult.exceptionOrNull()?.message?.take(80) ?: "Yanıt çözümlenemedi"
            return@withContext buildOfflineFallback(
                obsId = obsId,
                query = query,
                profile = profile,
                vision = vision,
                kaggle = fallbackInsight,
                imagePath = imagePath,
                reason = "Yerel Yedek ($errMsg)",
                durationMs = System.currentTimeMillis() - start
            )
        }

        val resolvedDomain = parsed.kaggleDomain.trim().ifBlank {
            parsed.title.trim().ifBlank { query.ifBlank { "Genel Gözlem" } }
        }
        val questionList = parsed.questions.take(3)

        // 2. Aşama: Çocuk & Büyük Yazı profillerinde Kaggle stüdyosu gösterilmediği için hızlı dön
        val kaggleInsight: KaggleInsight? = if (profile == UserProfile.CHILD || profile == UserProfile.ELDER_60) {
            null
        } else {
            onProgress(2, "3/4 · Kaggle'da canlı veri setleri aranıyor…")
            val searchQueries = (parsed.kaggleSearchQueries + buildFallbackSearchQueries(query, vision))
                .map { it.trim() }
                .filter { it.length >= 2 }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .take(4)

            val liveCandidates = kaggleEngine.discoverLiveDatasets(
                searchQueries = searchQueries,
                candidateSlugs = parsed.kaggleCandidateSlugs,
                maxResults = 16
            )

            // İlk 3 adayın gerçek dosya adlarını çek (henüz çekilmemişse paralel)
            val enrichedCandidates = liveCandidates.mapIndexed { idx, ds ->
                if (ds.files.isEmpty() && idx < 6) {
                    val files = kaggleEngine.fetchDatasetFiles(ds.ref, limit = 6)
                    ds.copy(files = files)
                } else {
                    ds
                }
            }

            if (enrichedCandidates.isNotEmpty()) {
                onProgress(3, "4/4 · AI en uygun veri setlerini seçiyor…")
                selectAndBuildKaggleInsight(
                    workerUrl = effectiveWorker,
                    apiKey = effectiveKey,
                    preferredModel = usedModel,
                    domain = resolvedDomain,
                    title = parsed.title,
                    query = query,
                    vision = vision,
                    questions = questionList,
                    searchQueries = searchQueries,
                    candidates = enrichedCandidates
                )
            } else {
                buildLiveOnlyInsight(
                    domain = resolvedDomain,
                    queries = searchQueries,
                    candidates = emptyList(),
                    questions = questionList
                )
            }
        }

        val engineTag = if (usedWorker) "Gemini (Edge Worker)" else "Gemini ($usedModel)"
        val elapsed = System.currentTimeMillis() - start

        AnalysisResult(
            id = obsId,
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
            questions = questionList,
            solution = parsed.solution,
            mythCheck = MythCheck(
                claim = parsed.mythCheck.claim,
                verdict = parseVerdict(parsed.mythCheck.verdict),
                explanation = parsed.mythCheck.explanation,
                sources = parsed.mythCheck.sources
            ),
            kaggleInsight = kaggleInsight,
            aiEngineLabel = engineTag,
            estimatedMinutesSaved = 9,
            durationMs = elapsed
        )
    }

    private suspend fun selectAndBuildKaggleInsight(
        workerUrl: String,
        apiKey: String,
        preferredModel: String,
        domain: String,
        title: String,
        query: String,
        vision: VisionSummary,
        questions: List<QuestionItem>,
        searchQueries: List<String>,
        candidates: List<KaggleLiveDataset>
    ): KaggleInsight {
        val candidateMap = candidates.associateBy { it.ref.lowercase(Locale.ROOT) }
        val catalogText = candidates.mapIndexed { idx, ds ->
            val usability = String.format(Locale.US, "%.1f/10", ds.usabilityRating * 10f)
            val sizeLabel = KaggleReferenceEngine.formatBytes(ds.totalBytes).ifBlank { "?" }
            val filesStr = ds.files.take(5).joinToString(", ").ifBlank { "belirtilmedi" }
            val tagsStr = ds.tags.take(5).joinToString(", ").ifBlank { "-" }
            "${idx + 1}. ref=\"${ds.ref}\" | title=\"${ds.title}\" | subtitle=\"${ds.subtitle.take(140)}\" | " +
                "downloads=${ds.downloadCount}, votes=${ds.voteCount}, notebooks=${ds.kernelCount}, " +
                "usability=$usability, size=$sizeLabel, license=\"${ds.licenseName}\", files=[$filesStr], tags=[$tagsStr]"
        }.joinToString("\n")

        val questionsBlock = questions.mapIndexed { idx, q ->
            "Soru ${idx + 1}: ${q.question}"
        }.joinToString("\n")

        val prompt = """
            Sen Aslen'in veri bilimi uzmanısın. Aşağıda Kaggle canlı API'sinden AZ ÖNCE çekilmiş, GERÇEK ve varlığı doğrulanmış aday veri setleri var.
            KONU: $title ($domain)
            KULLANICI SORUSU: "${query.ifBlank { "Fotoğraf analizi" }}"
            CİHAZ İÇİ ETİKETLER: ${vision.labels.joinToString().ifBlank { "Yok" }}
            OCR: ${vision.ocrText.take(240).ifBlank { "Yok" }}
            3 SORU:
            $questionsBlock

            CANLI KAGGLE ADAYLARI (YALNIZCA bu listedeki gerçek "ref" değerlerini seç; listede olmayan slug UYDURMA!):
            $catalogText

            GÖREV:
            - Konu ve her bir soru için listeden EN ALAKALI ve mümkünse BİRBİRİNDEN FARKLI 3 gerçek veri seti seç (3 farklı alakalı aday varsa aynı ref'i tekrarlama).
            - Her seçim için Türkçe açıklama, gerçek dosya adlarıyla uyumlu 15-22 satırlık çalıştırılabilir Python başlangıç kodu (kagglehub.dataset_download("<ref>")), 4-5 somut proje adımı ve dürüst çıktı notu yaz.
            - Kesinlikle sahte/uydurma CV skoru veya "şu notebook 0.99 aldı" gibi doğrulanmamış kesin skor UYDURMA! "expectedOutput" alanında gerçek dosya yapısı + çalıştırıldığında beklenecek sütun/çıktı şablonunu açıkça "Şablon:" diyerek yaz.
            - Sadece geçerli JSON döndür:
            {
              "primaryRef": "listeden en iyi tek ref",
              "projectTitle": "Konuya özel veri bilimi proje başlığı (Türkçe)",
              "metricName": "Bu konuda incelenecek ana ölçüm/hedef (Türkçe)",
              "interpretation": "Seçilen veri setinin bu fotoğraf/soruyla neden en doğru eşleşme olduğunu anlatan 2 net Türkçe cümle",
              "selections": [
                {
                  "angleIndex": 0,
                  "ref": "listeden gerçek ref",
                  "angleLabel": "01 · MEKANİZMA",
                  "whyThisDataset": "Bu veri setinin 1. soruyla nasıl örtüştüğünü anlatan 2 net Türkçe cümle",
                  "suggestedModel": "LightGBM / Random Forest / EfficientNet vb.",
                  "evaluationMetric": "Macro F1 / RMSE / ROC-AUC vb.",
                  "keyColumns": ["olası_veya_gerçek_sutun_1", "sutun_2", "sutun_3"],
                  "projectNarrative": "Veri setinin yapısı ve Kaggle'da tipik yaklaşım özeti (2-3 Türkçe cümle, uydurma skor yok)",
                  "stepByStepGuide": ["1. Veri yükleme...", "2. EDA...", "3. Özellik...", "4. Modelleme...", "5. Değerlendirme..."],
                  "pythonSnippet": "15-22 satırlık kagglehub.dataset_download('<ref>') Python kodu (\\n ile kaçışlı)",
                  "expectedOutput": "Şablon: Çalıştırıldığında görülmesi beklenen veri şekli, metrik ve bulgu çıktısı (uydurma kesin skor yazma)"
                }
              ]
            }
        """.trimIndent()

        val selectedPayload = try {
            val (text, _, _) = callGeminiWithFallback(
                workerUrl = workerUrl,
                apiKey = apiKey,
                preferredModel = preferredModel,
                prompt = prompt,
                bitmaps = emptyList()
            )
            extractSelection(text)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Gemini live Kaggle selection failed, using top live candidates directly", t)
            null
        }

        if (selectedPayload == null) {
            return buildLiveOnlyInsight(domain, searchQueries, candidates, questions)
        }

        val defaultAngles = listOf("01 · MEKANİZMA", "02 · ETKİ & PRATİK", "03 · VERİ & MODEL")
        val resolvedLinks = selectedPayload.selections
            .take(3)
            .mapIndexedNotNull { idx, item ->
                val live = candidateMap[KaggleReferenceEngine.normalizeSlug(item.ref).lowercase(Locale.ROOT)]
                    ?: candidates.getOrNull(idx)
                    ?: return@mapIndexedNotNull null
                val angleIdx = item.angleIndex.coerceIn(0, 2)
                QuestionKaggleLink(
                    angleLabel = item.angleLabel.trim().ifBlank { defaultAngles.getOrElse(angleIdx) { defaultAngles[idx] } },
                    datasetTitle = live.title,
                    datasetSlug = live.ref,
                    datasetUrl = live.url,
                    datasetOverview = item.whyThisDataset.trim().ifBlank { live.subtitle },
                    keyColumns = item.keyColumns.map { it.trim() }.filter { it.isNotBlank() }.take(6),
                    suggestedModel = item.suggestedModel.trim().ifBlank { "LightGBM / Random Forest" },
                    evaluationMetric = item.evaluationMetric.trim().ifBlank { "Macro F1 / RMSE" },
                    pythonSnippet = item.pythonSnippet.trim().ifBlank { buildHonestStarterPython(live) },
                    projectNarrative = item.projectNarrative.trim().ifBlank { live.subtitle },
                    stepByStepGuide = item.stepByStepGuide.map { it.trim() }.filter { it.isNotBlank() }.take(5),
                    expectedOutput = item.expectedOutput.trim().ifBlank { buildHonestOutputTemplate(live) },
                    voteCount = live.voteCount,
                    downloadCount = live.downloadCount,
                    kernelCount = live.kernelCount,
                    usabilityRating = live.usabilityRating,
                    totalBytes = live.totalBytes,
                    licenseName = live.licenseName,
                    files = live.files,
                    isLiveVerified = true
                )
            }

        val finalLinks = if (resolvedLinks.isNotEmpty()) {
            resolvedLinks
        } else {
            buildLiveOnlyInsight(domain, searchQueries, candidates, questions).questionDatasets
        }

        val primaryLive = candidateMap[KaggleReferenceEngine.normalizeSlug(selectedPayload.primaryRef).lowercase(Locale.ROOT)]
            ?: candidateMap[finalLinks.firstOrNull()?.datasetSlug?.lowercase(Locale.ROOT)]
            ?: candidates.first()

        val mlCards = questions.mapIndexed { idx, q ->
            val link = finalLinks.getOrNull(idx) ?: finalLinks.firstOrNull()
            MlProblemCard(
                question = q.question,
                taskType = "Veri Bilimi Modellemesi",
                target = selectedPayload.metricName.ifBlank { "target" },
                features = link?.keyColumns.orEmpty(),
                suggestedModel = link?.suggestedModel ?: "LightGBM / Random Forest",
                evaluationMetric = link?.evaluationMetric ?: "Macro F1 / RMSE"
            )
        }

        return KaggleInsight(
            datasetId = primaryLive.ref,
            domain = domain,
            slug = primaryLive.ref,
            url = primaryLive.url,
            metricName = selectedPayload.metricName.trim().ifBlank { primaryLive.title },
            interpretation = selectedPayload.interpretation.trim().ifBlank { primaryLive.subtitle },
            mlCards = mlCards,
            projectTitle = selectedPayload.projectTitle.trim().ifBlank { "$domain — Kaggle Projesi" },
            datasetOverview = primaryLive.subtitle.ifBlank { selectedPayload.interpretation },
            keyColumns = finalLinks.firstOrNull()?.keyColumns.orEmpty(),
            questionDatasets = finalLinks,
            voteCount = primaryLive.voteCount,
            downloadCount = primaryLive.downloadCount,
            kernelCount = primaryLive.kernelCount,
            usabilityRating = primaryLive.usabilityRating,
            totalBytes = primaryLive.totalBytes,
            licenseName = primaryLive.licenseName,
            files = primaryLive.files,
            tags = primaryLive.tags,
            isLiveVerified = true
        )
    }

    private fun buildLiveOnlyInsight(
        domain: String,
        queries: List<String>,
        candidates: List<KaggleLiveDataset>,
        questions: List<QuestionItem>
    ): KaggleInsight {
        if (candidates.isEmpty()) {
            val q = queries.firstOrNull() ?: domain
            return KaggleInsight(
                datasetId = "kaggle-search",
                domain = domain,
                slug = "kaggle/search",
                url = KaggleReferenceEngine.buildSearchUrl(q),
                metricName = "Canlı Kaggle Araması",
                interpretation = "İnternet bağlantısı veya Kaggle API şu an yanıt vermedi. Bağlantı ile doğrudan Kaggle'da arama açılabilir.",
                projectTitle = "$domain — Kaggle Araştırması",
                datasetOverview = "Sabit veri seti listesi yerine Kaggle'daki güncel tüm veri setlerinde doğrudan arama yapılır.",
                isLiveVerified = false
            )
        }

        val defaultAngles = listOf("01 · BİRİNCİL VERİ", "02 · ALTERNATİF SET", "03 · EK KAYNAK")
        val top3 = candidates.take(3)
        val links = top3.mapIndexed { idx, ds ->
            QuestionKaggleLink(
                angleLabel = defaultAngles.getOrElse(idx) { "0${idx + 1} · VERİ" },
                datasetTitle = ds.title,
                datasetSlug = ds.ref,
                datasetUrl = ds.url,
                datasetOverview = ds.subtitle.ifBlank { "Kaggle canlı API'sinden doğrulandı." },
                keyColumns = emptyList(),
                suggestedModel = "LightGBM / Random Forest",
                evaluationMetric = "5-Fold CV",
                pythonSnippet = buildHonestStarterPython(ds),
                projectNarrative = ds.subtitle.ifBlank {
                    "Bu veri seti Kaggle API'si üzerinden canlı bulundu (${ds.downloadCount} indirme, ${ds.voteCount} oy)."
                },
                stepByStepGuide = listOf(
                    "1. kagglehub ile '${ds.ref}' veri setini indir ve dosyaları incele.",
                    "2. Eksik değerleri, hedef değişkeni ve temel dağılımı kontrol et.",
                    "3. Basit bir baseline modelle 5-katlı çapraz doğrulama kur.",
                    "4. Özellik mühendisliği sonrası sonuçları karşılaştır."
                ),
                expectedOutput = buildHonestOutputTemplate(ds),
                voteCount = ds.voteCount,
                downloadCount = ds.downloadCount,
                kernelCount = ds.kernelCount,
                usabilityRating = ds.usabilityRating,
                totalBytes = ds.totalBytes,
                licenseName = ds.licenseName,
                files = ds.files,
                isLiveVerified = true
            )
        }

        val primary = top3.first()
        return KaggleInsight(
            datasetId = primary.ref,
            domain = domain,
            slug = primary.ref,
            url = primary.url,
            metricName = primary.title,
            interpretation = primary.subtitle.ifBlank {
                "Kaggle API üzerinden canlı doğrulandı (${primary.downloadCount} indirme · ${primary.kernelCount} notebook)."
            },
            mlCards = questions.mapIndexed { idx, q ->
                MlProblemCard(
                    question = q.question,
                    taskType = "Keşifsel Analiz",
                    target = "",
                    features = emptyList(),
                    suggestedModel = "LightGBM / Random Forest",
                    evaluationMetric = "5-Fold CV"
                )
            },
            projectTitle = "$domain — Canlı Kaggle Eşleşmesi",
            datasetOverview = primary.subtitle,
            questionDatasets = links,
            voteCount = primary.voteCount,
            downloadCount = primary.downloadCount,
            kernelCount = primary.kernelCount,
            usabilityRating = primary.usabilityRating,
            totalBytes = primary.totalBytes,
            licenseName = primary.licenseName,
            files = primary.files,
            tags = primary.tags,
            isLiveVerified = true
        )
    }

    private fun buildHonestStarterPython(ds: KaggleLiveDataset): String {
        val fileHint = ds.files.firstOrNull { it.endsWith(".csv", ignoreCase = true) }
        val fileComment = if (fileHint != null) "# Örnek dosya: $fileHint" else "# İndirilen ilk CSV dosyasını otomatik bulur"
        return """
            # !pip install -q kagglehub pandas scikit-learn
            import glob, kagglehub, pandas as pd

            path = kagglehub.dataset_download("${ds.ref}")
            $fileComment
            csv_files = glob.glob(f"{path}/**/*.csv", recursive=True)
            print("Dosyalar:", csv_files[:10])
            if csv_files:
                df = pd.read_csv(csv_files[0], nrows=20000, low_memory=False)
                print("Boyut:", df.shape)
                print("Sütunlar:", list(df.columns))
                print("Eksik oran (%):")
                print((df.isna().mean() * 100).round(1).sort_values(ascending=False).head(8))
                print(df.head(3))
        """.trimIndent()
    }

    private fun buildHonestOutputTemplate(ds: KaggleLiveDataset): String {
        val sizeStr = KaggleReferenceEngine.formatBytes(ds.totalBytes).ifBlank { "bilinmiyor" }
        val filesStr = ds.files.take(4).joinToString(", ").ifBlank { "notebook içinde listelenecek" }
        return """
            [CANLI KAGGLE VERİSİ] ${ds.ref}
            [İNDİRME / OY]       ${ds.downloadCount} indirme · ${ds.voteCount} oy · ${ds.kernelCount} notebook
            [BOYUT / KULLANIM]   $sizeStr · kullanılabilirlik ${String.format(Locale.US, "%.1f", ds.usabilityRating * 10f)}/10
            [DOSYALAR]           $filesStr
            [NOT]                Gerçek CV/model skoru için kodu Kaggle Notebook veya Colab'da çalıştır.
        """.trimIndent()
    }

    private fun buildFallbackSearchQueries(query: String, vision: VisionSummary): List<String> {
        val labels = vision.labels
            .map { it.substringBefore(" (").trim() }
            .filter { it.length >= 3 && !it.equals("Screenshot", ignoreCase = true) }
            .take(2)
        val cleanQuery = query
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .split(" ")
            .filter { it.length >= 3 }
            .take(4)
            .joinToString(" ")
        return buildList {
            if (labels.isNotEmpty()) add(labels.joinToString(" "))
            if (labels.size >= 2) add(labels.first())
            if (cleanQuery.isNotBlank()) add(cleanQuery)
        }.distinctBy { it.lowercase(Locale.ROOT) }.take(3)
    }

    suspend fun compare(
        bitmapA: Bitmap,
        bitmapB: Bitmap,
        visionA: VisionSummary,
        visionB: VisionSummary,
        userGoal: String,
        settings: AppSettings
    ): CompareResult = withContext(Dispatchers.IO) {
        val rawWorker = settings.workerUrl.trim().ifBlank { BuildConfig.WORKER_URL.trim() }
        val effectiveWorker = if (rawWorker.startsWith("https://", ignoreCase = true)) rawWorker else ""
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
                winnerSummary = "Cihaz içi kıyaslama tamamlandı. İçerik ve kalite yorumu için Ayarlar'dan Gemini bağlantısı ekle.",
                recommendation = "A ve B görsellerinin ışık, metin ve nesne farkları aşağıda listelendi.",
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

        val responseResult = try {
            Result.success(
                callGeminiWithFallback(effectiveWorker, effectiveKey, effectiveModel, prompt, listOf(bitmapA, bitmapB))
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Gemini compare failed", t)
            Result.failure(t)
        }

        val responseTriple = responseResult.getOrNull()
        if (responseTriple != null) {
            val (text, usedModel, usedWorker) = responseTriple
            val parsedCompare = runCatching {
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

                CompareResult(
                    labelA = obj["labelA"]?.jsonPrimitive?.content?.ifBlank { "Seçenek A" } ?: "Seçenek A",
                    labelB = obj["labelB"]?.jsonPrimitive?.content?.ifBlank { "Seçenek B" } ?: "Seçenek B",
                    winnerSummary = obj["winnerSummary"]?.jsonPrimitive?.content?.ifBlank { "Karşılaştırma tamamlandı." } ?: "Karşılaştırma tamamlandı.",
                    recommendation = obj["recommendation"]?.jsonPrimitive?.content ?: "",
                    criteria = critList.ifEmpty { localCriteria },
                    visionA = visionA,
                    visionB = visionB,
                    aiEngineLabel = if (usedWorker) "Gemini (Edge Worker)" else "Gemini ($usedModel)"
                )
            }.getOrNull()
            if (parsedCompare != null) return@withContext parsedCompare
        }

        val failureReason = responseResult.exceptionOrNull()?.message?.take(120)
            ?: "Yapay zekâ yanıtı okunamadı"
        CompareResult(
            labelA = visionA.labels.firstOrNull()?.substringBefore(" (") ?: "Seçenek A",
            labelB = visionB.labels.firstOrNull()?.substringBefore(" (") ?: "Seçenek B",
            winnerSummary = "Cihaz içi görsel ölçüm tamamlandı; bulut yapay zekâ yanıt veremedi.",
            recommendation = "İnternet bağlantısını veya API ayarını kontrol edip tekrar deneyebilirsin.",
            criteria = localCriteria,
            visionA = visionA,
            visionB = visionB,
            aiEngineLabel = "Yerel ML Kit Yedek",
            errorMessage = failureReason
        )
    }

    private suspend fun callGeminiWithFallback(
        workerUrl: String,
        apiKey: String,
        preferredModel: String,
        prompt: String,
        bitmaps: List<Bitmap>
    ): Triple<String, String, Boolean> {
        var lastError: Throwable? = null

        if (workerUrl.isNotBlank()) {
            try {
                val text = callGeminiEndpoint(workerUrl, apiKey, preferredModel, prompt, bitmaps, useWorker = true)
                return Triple(text, preferredModel, true)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
                Log.w(TAG, "Worker endpoint failed, checking direct fallback", t)
                if (apiKey.isBlank()) throw t
            }
        }

        if (apiKey.isNotBlank()) {
            val primaryAttempt = try {
                val text = callGeminiEndpoint("", apiKey, preferredModel, prompt, bitmaps, useWorker = false)
                return Triple(text, preferredModel, false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
                t
            }

            val shouldRetryFallback = when (primaryAttempt) {
                is HttpStatusException -> primaryAttempt.code == 404 || primaryAttempt.code == 429 || primaryAttempt.code >= 500
                is IOException -> true
                else -> false
            }
            if (shouldRetryFallback && preferredModel != FALLBACK_GEMINI_MODEL) {
                val fallbackText = callGeminiEndpoint("", apiKey, FALLBACK_GEMINI_MODEL, prompt, bitmaps, useWorker = false)
                return Triple(fallbackText, FALLBACK_GEMINI_MODEL, false)
            }
            throw primaryAttempt
        }

        throw lastError ?: IllegalStateException("Gemini isteği başarısız")
    }

    private suspend fun callGeminiEndpoint(
        workerUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
        bitmaps: List<Bitmap>,
        useWorker: Boolean
    ): String {
        val safeModel = if (isValidGeminiModelName(model)) model else DEFAULT_GEMINI_MODEL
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
                JSONObject().put("responseMimeType", "application/json")
            )

        val url = if (useWorker) {
            workerUrl
        } else {
            "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent"
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        if (useWorker) {
            reqBuilder.header("x-aslen-model", safeModel)
        } else if (apiKey.isNotBlank()) {
            reqBuilder.header("x-goog-api-key", apiKey)
        }

        val call = client.newCall(reqBuilder.build())
        val respBody = executeCancellable(call)
        val root = json.parseToJsonElement(respBody).jsonObject

        val promptBlock = root["promptFeedback"]?.jsonObject?.get("blockReason")?.jsonPrimitive?.content
        if (!promptBlock.isNullOrBlank()) {
            throw IllegalStateException("İçerik engellendi: $promptBlock")
        }

        val firstCandidate = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
        val finishReason = firstCandidate?.get("finishReason")?.jsonPrimitive?.content.orEmpty()
        if (finishReason in setOf("SAFETY", "RECITATION", "PROHIBITED_CONTENT", "BLOCKLIST")) {
            throw IllegalStateException("Yanıt güvenlik filtresine takıldı ($finishReason)")
        }

        val partsArr = firstCandidate
            ?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray
        val textPart = partsArr
            ?.mapNotNull { it.jsonObject }
            ?.lastOrNull { part ->
                val isThought = part["thought"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() == true
                !isThought && part["text"] != null
            }
            ?.get("text")?.jsonPrimitive?.content
        return textPart ?: throw IllegalStateException("Boş Gemini yanıtı ($finishReason)")
    }

    private suspend fun executeCancellable(call: Call): String = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        if (cont.isActive) {
                            cont.resumeWithException(HttpStatusException(resp.code, "HTTP ${resp.code}: ${body.take(140)}"))
                        }
                    } else {
                        if (cont.isActive) cont.resume(body)
                    }
                }
            }
        })
    }

    private fun buildPrimaryAnalysisPrompt(
        query: String,
        profile: UserProfile,
        vision: VisionSummary
    ): String {
        val profileDirective = when (profile) {
            UserProfile.CHILD -> """
                PROFİL DİLİ — ÇOCUKLAR İÇİN (7–12 YAŞ):
                - Tüm alanları meraklı bir çocuğun anlayacağı sıcak, sade, eğlenceli günlük benzetmelerle yaz.
                - Teknik jargon, İngilizce veri bilimi terimleri ve korkutucu ifadeler yasak.
            """.trimIndent()
            UserProfile.ELDER_60 -> """
                PROFİL DİLİ — BÜYÜK YAZI / 60+ YAŞ:
                - Tüm alanlarda saygılı, sakin, kısa ve net Türkçe cümleler kullan.
                - Teknik jargon, İngilizce kelimeler ve karmaşık istatistik ifadeleri yasak.
            """.trimIndent()
            UserProfile.QUICK_20S -> """
                PROFİL DİLİ — HIZLI ÖZET:
                - Önce doğrudan net cevap, ardından uygulanabilir 3 kısa adım ver.
            """.trimIndent()
            UserProfile.DEEP_SCIENCE -> """
                PROFİL DİLİ — DERİN BİLİM:
                - Fizik, kimya, biyoloji veya mühendislik mekanizmasını somut ve kaynaklı biçimde açıkla.
            """.trimIndent()
        }

        return """
        Sen ASLEN uygulamasının Türkçe bilimsel analiz, günlük çözüm ve doğrulama motorusun.
        KATI KURALLAR:
        - Görmediğin veya emin olmadığın bilgiyi uydurma.
        - Tıbbi/acil konularda teşhis koyma, uzman yönlendirmesi ekle.
        - Yalnızca geçerli JSON döndür (markdown kod bloğu yok).

        $profileDirective

        KULLANICI GİRDİSİ: "${query.ifBlank { "Fotoğraftaki ana nesneyi/durumu analiz et." }}"
        CİHAZ İÇİ ÖLÇÜMLER:
        - Etiketler: ${vision.labels.joinToString().ifBlank { "Yok (metin sorgusu)" }}
        - Okunan Metin (OCR): ${vision.ocrText.take(500).ifBlank { "Yok" }}
        - Renk/Işık: parlaklık=${vision.brightnessScore}/100, yeşil=%${vision.greenRatioPercent}, sarı/kahve=%${vision.yellowBrownRatioPercent}

        DÖNDÜRECEĞİN JSON ŞEMASI:
        {
          "title": "Kısa, net başlık (3-6 kelime)",
          "oneLineSummary": "Tek cümlelik net öz",
          "elder60Summary": "60+ için sıfır jargonlu kısa 3 cümle",
          "quick20sSummary": "20 saniyede okunan direkt sonuç + aksiyon",
          "childSummary": "7-12 yaş için sıcak, eğlenceli 3 cümle",
          "deepScienceSummary": "Mekanizma ve kanıt düzeyi özeti",
          "questions": [
            {
              "question": "Farklı bir açıdan özgün soru",
              "shortAnswer30s": "Kısa net cevap",
              "mediumAnswer": "Orta detay",
              "deepAnswer": "Kapsamlı açıklama",
              "whatIfNot": "Bu olmasaydı ne olurdu?",
              "sources": ["Güvenilir kaynak adı 1", "Kaynak adı 2"]
            }
          ],
          "solution": {
            "urgency": "Düşük | Normal | Dikkat",
            "steps": ["1. somut adım", "2. somut adım", "3. somut adım"],
            "avoidMistake": "En yaygın hata"
          },
          "mythCheck": {
            "claim": "Yaygın inanış veya iddia",
            "verdict": "TRUE | PARTIAL | MYTH | INFO",
            "explanation": "Kısa, kanıtlı açıklama",
            "sources": ["WHO / EFSA / TÜBİTAK / akademik kaynak"]
          },
          "kaggleDomain": "Gerçek Türkçe konu alanı (örn. 'Evcil Hayvanlar', 'Otomotiv', 'Gıda', 'Müzik')",
          "kaggleSearchQueries": [
            "konuyu tüm Kaggle'da bulacak net 2-4 kelimelik İngilizce arama 1",
            "1. soru açısı için farklı İngilizce Kaggle arama 2",
            "2. soru açısı için farklı İngilizce Kaggle arama 3",
            "3. soru açısı için farklı İngilizce Kaggle arama 4"
          ],
          "kaggleCandidateSlugs": ["gerçekten bildiğin ve varlığından emin olduğun varsa 1-3 sahip/veri-seti slug'ı; emin değilsen boş bırak"]
        }
        - "questions" dizisinde birbirinden farklı 3 açıdan tam 3 özgün soru üret.
        - "kaggleSearchQueries" alanına sabit bir listeye bağlı kalmadan konunun GERÇEK Kaggle karşılığını bulacak 3-4 net İngilizce arama sorgusu yaz (tüm Kaggle kataloğunda canlı aranacak!).
        """.trimIndent()
    }

    private fun parseVerdict(raw: String): MythVerdict {
        val v = raw.trim().uppercase(Locale.ROOT)
        return when {
            v.contains("MYTH") || v.contains("HURAFE") || v.contains("YANLIŞ") || v.contains("FALSE") -> MythVerdict.MYTH
            v.contains("PARTIAL") || v.contains("KISMEN") || v.contains("DİKKAT") -> MythVerdict.PARTIAL
            v.contains("TRUE") || v.contains("DOĞRU") -> MythVerdict.TRUE
            else -> MythVerdict.INFO
        }
    }

    private fun extractPrimary(rawText: String): GeminiPrimaryPayload? {
        val cleaned = cleanJsonFences(rawText)
        return runCatching { json.decodeFromString<GeminiPrimaryPayload>(cleaned) }.getOrNull()
    }

    private fun extractSelection(rawText: String): GeminiKaggleSelectionPayload? {
        val cleaned = cleanJsonFences(rawText)
        return runCatching { json.decodeFromString<GeminiKaggleSelectionPayload>(cleaned) }.getOrNull()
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
        obsId: String,
        query: String,
        profile: UserProfile,
        vision: VisionSummary,
        kaggle: KaggleInsight?,
        imagePath: String?,
        reason: String,
        durationMs: Long
    ): AnalysisResult {
        val subject = query.ifBlank {
            vision.labels.firstOrNull()?.substringBefore(" (") ?: kaggle?.domain ?: "Gözlem"
        }
        val ocrSnippet = if (vision.ocrText.isNotBlank()) " Okunan etiket: \"${vision.ocrText.take(120)}\"." else ""
        val liveNote = if (kaggle?.isLiveVerified == true) {
            "Canlı Kaggle araması '${kaggle.slug}' veri setini buldu."
        } else {
            "Tam bilimsel analiz ve AI veri seti seçimi için Ayarlar'dan Gemini anahtarı eklenebilir."
        }

        val fallbackQuestions = when (profile) {
            UserProfile.CHILD -> listOf(
                QuestionItem(
                    question = "$subject neden böyle görünüyor?",
                    shortAnswer30s = "Doğadaki her şeyin kendine özel renkleri ve şekilleri vardır. Kameramız bu ilk ipuçlarını fark etti!",
                    mediumAnswer = "Tıpkı bir dedektifin büyüteç kullanması gibi ışığa ve renklere baktık.",
                    deepAnswer = "İnternet ve yapay zekâ bağlantısı açıldığında bunun hikâyesini birlikte keşfedebiliriz.",
                    whatIfNot = "Bu özellikler olmasaydı çevremizdeki her şey çok farklı görünürdü.",
                    sources = listOf("Aslen Merak Rehberi")
                )
            )
            UserProfile.ELDER_60 -> listOf(
                QuestionItem(
                    question = "$subject hakkında ilk bakışta ne görülüyor?",
                    shortAnswer30s = "Fotoğrafınız telefonunuzda incelendi.$ocrSnippet Ayrıntılı açıklama için internet bağlantısı açılabilir.",
                    mediumAnswer = "İyi aydınlatılmış bir ortamda tekrar çekip karşılaştırabilirsiniz.",
                    deepAnswer = "Sağlık veya güvenlik içeren bir konuda mutlaka bir uzmana danışın.",
                    whatIfNot = "Sakin kontrol yapmak acele karardan her zaman daha güvenlidir.",
                    sources = listOf("Aslen Cihaz İçi İnceleme")
                )
            )
            else -> listOf(
                QuestionItem(
                    question = "$subject için gözlenen temel ipuçları neler?",
                    shortAnswer30s = "Cihaz içi ML Kit parlaklık ${vision.brightnessScore}/100 ölçtü.$ocrSnippet $liveNote",
                    mediumAnswer = "Canlı Kaggle API araması ile konuyla ilgili gerçek veri setleri doğrudan taranabilir.",
                    deepAnswer = "Gemini bağlantısı kurulduğunda 3 farklı açıdan derin açıklama ve canlı Kaggle veri seçimi üretilir.",
                    whatIfNot = "Tek bir cihaz içi görüntü ölçümü tek başına kesin teşhis veya karar için yeterli değildir.",
                    sources = listOfNotNull("Cihaz İçi Google ML Kit", kaggle?.url)
                )
            )
        }

        return AnalysisResult(
            id = obsId,
            timestampMillis = System.currentTimeMillis(),
            title = subject.take(42),
            oneLineSummary = "$subject için cihaz içi inceleme tamamlandı. $liveNote",
            profileUsed = profile,
            profileAdaptiveSummary = mapOf(
                UserProfile.ELDER_60.name to "Fotoğrafınız telefonunuzda incelendi.$ocrSnippet Daha detaylı Türkçe açıklama için internet bağlantısı açılabilir.",
                UserProfile.QUICK_20S.name to "Özet: Cihaz içi ölçüm hazır.$ocrSnippet $liveNote",
                UserProfile.CHILD.name to "Kameramız bu karedeki ilk ipuçlarını yakaladı! Gel, '$subject' hakkında merakla bakalım.",
                UserProfile.DEEP_SCIENCE.name to "Etiketler: ${vision.labels.joinToString().ifBlank { "Metin girişi" }}. $liveNote"
            ),
            inputQuery = query,
            imagePath = imagePath,
            vision = vision,
            questions = fallbackQuestions,
            solution = SolutionBlock(
                urgency = "Normal",
                steps = listOf(
                    "Fotoğraftaki nesne ve metin okumasının doğruluğunu kontrol et.",
                    "Tam bilimsel analiz ve AI veri seti seçimi için Ayarlar'dan Gemini anahtarını bağla.",
                    "İstersen benzer iki fotoğrafı Kıyasla sekmesinde yan yana incele."
                ),
                avoidMistake = "Çevrimdışı tekil ön ölçümü kesin bilimsel yargı yerine koyma."
            ),
            mythCheck = MythCheck(
                claim = if (query.isNotBlank()) query else "$subject hakkında doğrulama",
                verdict = MythVerdict.INFO,
                explanation = "Çevrimdışı modda yalnızca cihaz içi ölçüm ve varsa canlı Kaggle arama sonucu gösterilir.",
                sources = listOfNotNull(kaggle?.url)
            ),
            kaggleInsight = if (profile == UserProfile.CHILD || profile == UserProfile.ELDER_60) null else kaggle,
            aiEngineLabel = reason,
            estimatedMinutesSaved = 6,
            durationMs = durationMs
        )
    }

    companion object {
        private const val TAG = "GeminiFlashClient"
    }
}
