package com.aslen.app.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.aslen.app.BuildConfig
import com.aslen.app.data.KaggleDatasetPreview
import com.aslen.app.data.KaggleEndpointStatus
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
    val matchVerdict: String = "",
    val taskType: String = "",
    val targetVariable: String = "",
    val datasetGeneral: String = "",
    val datasetPurpose: String = "",
    val datasetFit: String = "",
    val whatToTake: String = "",
    val targetDefinition: String = "",
    val preprocessing: String = "",
    val suitability: String = "",
    val whatElseToDo: String = "",
    val expectedResult: String = "",
    val howToImprove: String = "",
    val approachNotes: String = "",
    val practicalTips: String = "",
    val whyThisDataset: String = "",
    val whatUsersDo: String = "",
    val whatElseCanBeDone: String = "",
    val howToApproach: String = "",
    val bestApproaches: String = "",
    val goDeeperAdvice: String = "",
    val suggestedModel: String = "",
    val evaluationMetric: String = "",
    val keyColumns: List<String> = emptyList(),
    val columnDescriptions: List<KaggleColumnNote> = emptyList(),
    val projectNarrative: String = "",
    val stepByStepGuide: List<String> = emptyList(),
    val pythonSnippet: String = "",
    val expectedOutput: String = ""
)

@Serializable
private data class GeminiKaggleRoadmapStep(
    val phase: String = "",
    val title: String = "",
    val action: String = "",
    val toolOrMethod: String = ""
)

@Serializable
private data class GeminiKaggleSelectionPayload(
    val primaryRef: String = "",
    val projectTitle: String = "",
    val metricName: String = "",
    val interpretation: String = "",
    val whatUsersDoSummary: String = "",
    val whatElseSummary: String = "",
    val approachSummary: String = "",
    val bestModelsSummary: String = "",
    val needMoreSearch: List<String> = emptyList(),
    val roadmap: List<GeminiKaggleRoadmapStep> = emptyList(),
    val selections: List<GeminiKaggleSelectionItem> = emptyList()
)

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
        val keyResolution = GeminiApiKey.resolve(settings.geminiApiKey, BuildConfig.GEMINI_API_KEY)
        val effectiveKey = keyResolution.key
        val effectiveModel = normalizeGeminiModel(
            settings.geminiModel.trim().ifBlank { BuildConfig.GEMINI_MODEL }
        )
        // Eski sürümlerden gelen takip sorusu/geçmiş kayıtlarında ham API hata metni varsa temizle.
        val cleanQuery = if (AnalysisTextSanitizer.containsRawApiError(query)) {
            AnalysisTextSanitizer.cleanSubject(query, vision)
        } else {
            query
        }

        if (effectiveWorker.isBlank() && effectiveKey.isEmpty()) {
            // Anahtar yok ya da biçimi bozuk (ör. "AIza...", kısa/boşluklu): Google'a istek atma.
            onProgress(2, "3/4 · Kaggle'da gerçek veri setleri aranıyor…")
            val offlineQueries = buildFallbackSearchQueries(cleanQuery, vision)
            val liveHits = kaggleEngine.discoverLiveDatasets(offlineQueries, maxResults = 6)
            val keyError = GeminiApiErrorMapper.invalidKey()
            val offlineInsight = buildLiveOnlyInsight(
                domain = AnalysisTextSanitizer.cleanSubject(cleanQuery, vision),
                queries = offlineQueries,
                candidates = liveHits,
                questions = emptyList(),
                selectionErrorNote = keyError.userDetail
            )
            return@withContext buildOfflineFallback(
                obsId = obsId,
                query = cleanQuery,
                profile = profile,
                vision = vision,
                kaggle = offlineInsight,
                imagePath = imagePath,
                reason = keyError.userLabel,
                durationMs = System.currentTimeMillis() - start,
                apiError = keyError
            )
        }

        // 1. Aşama: Görsel + soru analizi + AI'ın tüm Kaggle için arama sorguları üretmesi
        onProgress(1, "2/4 · Cevap ve sorular hazırlanıyor…")
        val primaryPrompt = buildPrimaryAnalysisPrompt(cleanQuery, profile, vision)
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
            Log.w(TAG, "Gemini primary analyze failed (${describeError(t)})")
            Result.failure(t)
        }

        val primaryTriple = primaryResult.getOrNull()
        val usedModel = primaryTriple?.second ?: effectiveModel
        val usedWorker = primaryTriple?.third ?: false
        val parsed = primaryTriple?.first?.let { extractPrimary(it) }

        if (parsed == null) {
            val apiError = classifyApiError(primaryResult.exceptionOrNull())
            val fallbackQueries = buildFallbackSearchQueries(cleanQuery, vision)
            val liveHits = kaggleEngine.discoverLiveDatasets(fallbackQueries, maxResults = 6)
            val fallbackInsight = buildLiveOnlyInsight(
                domain = AnalysisTextSanitizer.cleanSubject(cleanQuery, vision),
                queries = fallbackQueries,
                candidates = liveHits,
                questions = emptyList(),
                selectionErrorNote = apiError.userDetail
            )
            return@withContext buildOfflineFallback(
                obsId = obsId,
                query = cleanQuery,
                profile = profile,
                vision = vision,
                kaggle = fallbackInsight,
                imagePath = imagePath,
                reason = apiError.userLabel,
                durationMs = System.currentTimeMillis() - start,
                apiError = apiError
            )
        }

        val resolvedDomain = parsed.kaggleDomain.trim().ifBlank {
            parsed.title.trim().ifBlank { cleanQuery.ifBlank { "Genel Gözlem" } }
        }
        val questionList = parsed.questions.take(3)

        // 2. Aşama: Tüm profillerde gerçek canlı Kaggle veri seti keşfi yapılır.
        // Çocuk & Büyük Yazı profillerinde UI Kaggle sekmesini gizli tutsa da profil geçişinde
        // "Canlı Kaggle Verisi Yok" hatası görünmemesi için hafif canlı arama hazır tutulur.
        val kaggleInsight: KaggleInsight = run {
            val isLightProfile = profile == UserProfile.CHILD || profile == UserProfile.ELDER_60
            if (!isLightProfile) {
                onProgress(2, "3/4 · Kaggle'da canlı veri setleri ve projeler taranıyor…")
            }
            val searchQueries = (parsed.kaggleSearchQueries + buildFallbackSearchQueries(cleanQuery, vision))
                .flatMap { q ->
                    KaggleReferenceEngine.translateTurkishQueryHints(q) + listOf(q)
                }
                .map { it.trim() }
                .filter { it.length >= 2 }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .take(4)

            val liveCandidates = kaggleEngine.discoverLiveDatasets(
                searchQueries = searchQueries,
                candidateSlugs = parsed.kaggleCandidateSlugs,
                maxResults = if (isLightProfile) 6 else 16
            )

            if (isLightProfile) {
                val lightEnriched = if (liveCandidates.isNotEmpty()) {
                    kaggleEngine.enrichCandidates(
                        candidates = liveCandidates,
                        maxToEnrich = 3,
                        includeKernels = false
                    )
                } else emptyList()
                buildLiveOnlyInsight(
                    domain = resolvedDomain,
                    queries = searchQueries,
                    candidates = lightEnriched,
                    questions = questionList
                )
            } else {
                // İlk adayları gerçek /view açıklaması, metadata, dosyalar ve kernels/list denemesiyle zenginleştir.
                // kernels/list anonim erişimde kısıtlıysa diğer adayları tekrar yormadan dürüstçe işaretler.
                val enrichedCandidates = kaggleEngine.enrichCandidates(
                    candidates = liveCandidates,
                    maxToEnrich = 6,
                    includeKernels = true
                )

                if (enrichedCandidates.isNotEmpty()) {
                    onProgress(3, "4/4 · AI veri bilimi rehberini ve en uygun veri setlerini hazırlıyor…")
                    selectAndBuildKaggleInsight(
                        kaggleEngine = kaggleEngine,
                        workerUrl = effectiveWorker,
                        apiKey = effectiveKey,
                        preferredModel = usedModel,
                        domain = resolvedDomain,
                        title = parsed.title,
                        query = cleanQuery,
                        profile = profile,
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
            inputQuery = cleanQuery,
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

    /**
     * "Yeniden Tara" için mevcut bir sonucun Kaggle rehberini tazeler. Ana analizle aynı canlı keşif,
     * zenginleştirme ve soruya özel rehber hattını kullanır; anahtar yoksa uydurma yerine metadata'ya
     * dayalı dürüst bir özet döner.
     */
    suspend fun rebuildKaggleInsight(
        title: String,
        query: String,
        profile: UserProfile,
        vision: VisionSummary,
        questions: List<QuestionItem>,
        settings: AppSettings,
        kaggleEngine: KaggleReferenceEngine,
        explicitQueries: List<String> = emptyList()
    ): KaggleInsight = withContext(Dispatchers.IO) {
        val rawWorker = settings.workerUrl.trim().ifBlank { BuildConfig.WORKER_URL.trim() }
        val effectiveWorker = if (rawWorker.startsWith("https://", ignoreCase = true)) rawWorker else ""
        val effectiveKey = GeminiApiKey.resolve(settings.geminiApiKey, BuildConfig.GEMINI_API_KEY).key
        val effectiveModel = normalizeGeminiModel(
            settings.geminiModel.trim().ifBlank { BuildConfig.GEMINI_MODEL }
        )
        val domain = AnalysisTextSanitizer.cleanSubject(query.ifBlank { title }, vision)
        val searchQueries = (explicitQueries + buildFallbackSearchQueries(query.ifBlank { title }, vision))
            .flatMap { q -> KaggleReferenceEngine.translateTurkishQueryHints(q) + listOf(q) }
            .map { it.trim().replace(Regex("\\s+"), " ").take(64) }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(4)
        val isLightProfile = profile == UserProfile.CHILD || profile == UserProfile.ELDER_60
        val liveCandidates = kaggleEngine.discoverLiveDatasets(
            searchQueries = searchQueries,
            maxResults = if (isLightProfile) 6 else 16
        )
        if (isLightProfile) {
            val lightEnriched = if (liveCandidates.isNotEmpty()) {
                kaggleEngine.enrichCandidates(liveCandidates, maxToEnrich = 3, includeKernels = false)
            } else emptyList()
            return@withContext buildLiveOnlyInsight(
                domain = domain,
                queries = searchQueries,
                candidates = lightEnriched,
                questions = questions
            )
        }
        val enrichedCandidates = if (liveCandidates.isNotEmpty()) {
            kaggleEngine.enrichCandidates(liveCandidates, maxToEnrich = 6, includeKernels = true)
        } else emptyList()
        if (enrichedCandidates.isEmpty()) {
            return@withContext buildLiveOnlyInsight(
                domain = domain,
                queries = searchQueries,
                candidates = emptyList(),
                questions = questions
            )
        }
        if (effectiveWorker.isBlank() && effectiveKey.isEmpty()) {
            return@withContext buildLiveOnlyInsight(
                domain = domain,
                queries = searchQueries,
                candidates = enrichedCandidates,
                questions = questions,
                selectionErrorNote = GeminiApiErrorMapper.invalidKey().userDetail
            )
        }
        try {
            selectAndBuildKaggleInsight(
                kaggleEngine = kaggleEngine,
                workerUrl = effectiveWorker,
                apiKey = effectiveKey,
                preferredModel = effectiveModel,
                domain = domain,
                title = title,
                query = query,
                profile = profile,
                vision = vision,
                questions = questions,
                searchQueries = searchQueries,
                candidates = enrichedCandidates
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            buildLiveOnlyInsight(
                domain = domain,
                queries = searchQueries,
                candidates = enrichedCandidates,
                questions = questions,
                selectionErrorNote = classifyApiError(t).userDetail
            )
        }
    }

    private suspend fun selectAndBuildKaggleInsight(
        kaggleEngine: KaggleReferenceEngine,
        workerUrl: String,
        apiKey: String,
        preferredModel: String,
        domain: String,
        title: String,
        query: String,
        profile: UserProfile,
        vision: VisionSummary,
        questions: List<QuestionItem>,
        searchQueries: List<String>,
        candidates: List<KaggleLiveDataset>
    ): KaggleInsight {
        val questionsBlock = questions.mapIndexed { idx, q ->
            "Soru ${idx + 1}: ${q.question}"
        }.joinToString("\n")
        val deepScience = profile == UserProfile.DEEP_SCIENCE

        suspend fun requestSelection(list: List<KaggleLiveDataset>): Result<GeminiKaggleSelectionPayload?> {
            val catalogText = list.mapIndexed { idx, ds ->
                KaggleGuideComposer.buildCatalogEntry(idx, ds)
            }.joinToString("\n")
            val prompt = KaggleGuideComposer.buildSelectionPrompt(
                title = title,
                domain = domain,
                query = query,
                visionLabels = vision.labels,
                ocrText = vision.ocrText,
                questionsBlock = questionsBlock,
                deepScience = deepScience,
                catalogText = catalogText
            )
            val (text, _, _) = callGeminiWithFallback(
                workerUrl = workerUrl,
                apiKey = apiKey,
                preferredModel = preferredModel,
                prompt = prompt,
                bitmaps = emptyList()
            )
            return Result.success(extractSelection(text))
        }

        var pool = candidates
        var selectionResult = try {
            requestSelection(pool)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Gemini live Kaggle selection failed (${describeError(t)})")
            Result.failure(t)
        }
        var selectedPayload = selectionResult.getOrNull()

        // Çoklu veri seti: adaylar soruyu doğrudan yanıtlamıyorsa modelin istediği sorgularla Kaggle'da
        // ikinci bir canlı arama yapılır, yeni adaylar zenginleştirilir ve seçim en geniş havuzda tekrarlanır.
        if (selectedPayload != null && selectedPayload.needMoreSearch.isNotEmpty()) {
            val extraQueries = (selectedPayload.needMoreSearch + searchQueries)
                .map { it.trim().replace(Regex("\\s+"), " ").take(64) }
                .filter { it.length >= 3 }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .take(6)
            val knownRefs = pool.map { it.ref.lowercase(Locale.ROOT) }.toSet()
            val fresh = runCatching {
                kaggleEngine.discoverLiveDatasets(searchQueries = extraQueries, maxResults = 12)
            }.getOrDefault(emptyList()).filter { it.ref.lowercase(Locale.ROOT) !in knownRefs }
            if (fresh.isNotEmpty()) {
                val enrichedFresh = kaggleEngine.enrichCandidates(
                    candidates = fresh.take(6),
                    maxToEnrich = 6,
                    includeKernels = false
                )
                val merged = (pool + enrichedFresh).distinctBy { it.ref.lowercase(Locale.ROOT) }.take(22)
                if (merged.size > pool.size) {
                    val retry = try {
                        requestSelection(merged)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        Log.w(TAG, "Gemini Kaggle selection retry failed (${describeError(t)})")
                        Result.failure(t)
                    }
                    val secondPayload = retry.getOrNull()
                    if (secondPayload != null) {
                        pool = merged
                        selectionResult = retry
                        selectedPayload = secondPayload
                    }
                }
            }
        }

        if (selectedPayload == null) {
            val errNote = selectionResult.exceptionOrNull()?.let { classifyApiError(it).userDetail }
            return buildLiveOnlyInsight(domain, searchQueries, pool, questions, selectionErrorNote = errNote)
        }
        val payload = selectedPayload
        val candidateMap = pool.associateBy { it.ref.lowercase(Locale.ROOT) }

        val defaultAngles = listOf("01 · MEKANİZMA", "02 · ETKİ & PRATİK", "03 · VERİ & MODEL")
        val resolvedSelectionMeta = mutableListOf<Triple<String, String, QuestionKaggleLink>>()
        val previewCache = mutableMapOf<String, KaggleDatasetPreview>()
        val resolvedLinks = payload.selections
            .take(3)
            .mapIndexedNotNull { idx, item ->
                val live = candidateMap[KaggleReferenceEngine.normalizeSlug(item.ref).lowercase(Locale.ROOT)]
                    ?: pool.getOrNull(idx)
                    ?: return@mapIndexedNotNull null
                val previewKey = live.ref.lowercase(Locale.ROOT)
                val preview = previewCache[previewKey] ?: kaggleEngine
                    .fetchDatasetPreview(live.ref, live.files)
                    .also { previewCache[previewKey] = it }
                val angleIdx = item.angleIndex.coerceIn(0, 2)
                val questionText = questions.getOrNull(idx)?.question.orEmpty()
                val goDeeperLine = ensureGoDeeperPrefix(
                    raw = item.goDeeperAdvice,
                    questionText = questionText,
                    ds = live
                )
                val guide = KaggleGuideComposer.compose(
                    fields = KaggleGuideFields(
                        matchVerdict = item.matchVerdict,
                        datasetGeneral = item.datasetGeneral,
                        datasetFit = item.datasetFit,
                        datasetPurpose = item.datasetPurpose,
                        whatToTake = item.whatToTake,
                        targetDefinition = item.targetDefinition,
                        preprocessing = item.preprocessing,
                        suitability = item.suitability,
                        whatElseToDo = item.whatElseToDo,
                        expectedResult = item.expectedResult,
                        howToImprove = item.howToImprove,
                        approachNotes = item.approachNotes,
                        practicalTips = item.practicalTips,
                        columnDescriptions = item.columnDescriptions,
                        rawSteps = item.stepByStepGuide.map { it.trim() }.filter { it.isNotBlank() }
                    ),
                    ds = live,
                    questionText = questionText,
                    preview = preview
                )
                val groundedColumns = KaggleGuideComposer.sanitizeKeyColumns(item.keyColumns, live, preview)
                val narrativeLead = buildList {
                    item.datasetGeneral.trim().takeIf { it.isNotBlank() }?.let(::add)
                    item.datasetFit.trim().takeIf { it.isNotBlank() }?.let(::add)
                    item.whatToTake.trim().takeIf { it.isNotBlank() }?.let { add("Bu soru için alınacaklar: $it") }
                    item.targetDefinition.trim().takeIf { it.isNotBlank() }?.let { add("Hedef: $it") }
                    item.whatElseToDo.trim().takeIf { it.isNotBlank() }?.let { add("Ne yapmalı: $it") }
                    item.expectedResult.trim().takeIf { it.isNotBlank() }?.let { add("Beklenen sonuç: $it") }
                    item.howToImprove.trim().takeIf { it.isNotBlank() }?.let { add("Geliştirme: $it") }
                }.joinToString("\n\n").ifBlank { item.projectNarrative }
                val structuredNarrative = buildStructuredNarrative(
                    baseNarrative = narrativeLead,
                    whatUsersDo = item.whatUsersDo.ifBlank { payload.whatUsersDoSummary },
                    whatElse = item.whatElseCanBeDone.ifBlank { payload.whatElseSummary },
                    howToApproach = item.howToApproach.ifBlank { payload.approachSummary },
                    bestApproaches = item.bestApproaches.ifBlank { payload.bestModelsSummary },
                    goDeeperAdvice = goDeeperLine,
                    live = live
                )

                val defaultModelForAngle = defaultModelForAngle(idx)
                val defaultMetricForAngle = defaultMetricForAngle(idx)
                val resolvedTask = item.taskType.trim().ifBlank { defaultTaskTypeForAngle(idx) }
                val resolvedTarget = item.targetVariable.trim().ifBlank { payload.metricName.ifBlank { "target" } }
                val link = QuestionKaggleLink(
                    angleLabel = item.angleLabel.trim().ifBlank { defaultAngles.getOrElse(angleIdx) { defaultAngles[idx] } },
                    datasetTitle = live.title,
                    datasetSlug = live.ref,
                    datasetUrl = live.url,
                    datasetOverview = guide.overview.ifBlank {
                        item.whyThisDataset.trim().ifBlank { live.subtitle.ifBlank { live.description.take(220) } }
                    }.take(900),
                    datasetPurpose = guide.purpose.ifBlank { KaggleGuideComposer.fallbackPurpose(live) }.take(420),
                    approachNotes = guide.approach.ifBlank { KaggleGuideComposer.metadataApproach(live) }.take(720),
                    keyColumns = groundedColumns,
                    columnNotes = guide.columnNotes,
                    suggestedModel = item.suggestedModel.trim().ifBlank { defaultModelForAngle },
                    evaluationMetric = item.evaluationMetric.trim().ifBlank { defaultMetricForAngle },
                    pythonSnippet = item.pythonSnippet.trim().ifBlank { buildHonestStarterPython(live) },
                    projectNarrative = structuredNarrative,
                    stepByStepGuide = guide.steps,
                    expectedOutput = guide.expectedOutput,
                    voteCount = live.voteCount,
                    downloadCount = live.downloadCount,
                    kernelCount = live.kernelCount,
                    usabilityRating = live.usabilityRating,
                    totalBytes = live.totalBytes,
                    licenseName = live.licenseName,
                    files = live.files,
                    previewColumns = preview.columns,
                    previewRows = preview.rows,
                    previewNote = preview.note,
                    isLiveVerified = true
                )
                resolvedSelectionMeta.add(Triple(resolvedTask, resolvedTarget, link))
                link
            }

        val finalLinks = if (resolvedLinks.isNotEmpty()) {
            resolvedLinks
        } else {
            buildLiveOnlyInsight(domain, searchQueries, pool, questions).questionDatasets
        }

        val primaryLive = candidateMap[KaggleReferenceEngine.normalizeSlug(payload.primaryRef).lowercase(Locale.ROOT)]
            ?: candidateMap[finalLinks.firstOrNull()?.datasetSlug?.lowercase(Locale.ROOT)]
            ?: pool.first()

        val roadmapSteps = payload.roadmap
            .map {
                DataScienceStep(
                    phase = it.phase.trim(),
                    title = it.title.trim(),
                    action = it.action.trim(),
                    toolOrMethod = it.toolOrMethod.trim()
                )
            }
            .filter { it.title.isNotBlank() || it.action.isNotBlank() }
            .take(6)
            .ifEmpty { buildDefaultRoadmap(primaryLive, finalLinks.firstOrNull()?.suggestedModel ?: defaultModelForAngle(0)) }

        val mlCards = (0 until maxOf(questions.size, finalLinks.size).coerceAtMost(3)).map { idx ->
            val q = questions.getOrNull(idx)
            val meta = resolvedSelectionMeta.getOrNull(idx)
            val link = meta?.third ?: finalLinks.getOrNull(idx) ?: finalLinks.first()
            MlProblemCard(
                question = q?.question?.ifBlank { "${link.angleLabel} · ${link.datasetTitle}" }
                    ?: "${link.angleLabel} · ${link.datasetTitle}",
                taskType = meta?.first ?: defaultTaskTypeForAngle(idx),
                target = meta?.second ?: payload.metricName.ifBlank { "target" },
                features = link.keyColumns,
                suggestedModel = link.suggestedModel,
                evaluationMetric = link.evaluationMetric
            )
        }

        val overviewText = buildEnrichedOverview(
            primary = primaryLive,
            aiSummary = payload.interpretation
        )
        val interpretationWithKernelStatus = buildInterpretationWithKernelNote(
            base = payload.interpretation.trim().ifBlank { primaryLive.subtitle },
            primary = primaryLive
        )

        return KaggleInsight(
            datasetId = primaryLive.ref,
            domain = domain,
            slug = primaryLive.ref,
            url = primaryLive.url,
            metricName = payload.metricName.trim().ifBlank { primaryLive.title },
            interpretation = interpretationWithKernelStatus,
            mlCards = mlCards,
            projectTitle = payload.projectTitle.trim().ifBlank { "$domain — Kaggle Projesi" },
            projectRoadmap = roadmapSteps,
            kaggleQueries = buildRealKaggleQueryExamples(primaryLive, finalLinks),
            datasetOverview = overviewText,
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
        questions: List<QuestionItem>,
        selectionErrorNote: String? = null
    ): KaggleInsight {
        // Hata notu kullanıcıya dönük metne girerken ham HTTP/JSON/anahtar içeremez.
        val safeNote = selectionErrorNote
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { AnalysisTextSanitizer.cleanText(it, GeminiApiKey.REQUIRED_MESSAGE) }
        if (candidates.isEmpty()) {
            val q = queries.firstOrNull() ?: domain
            val errSuffix = safeNote?.let { " Not: $it" }.orEmpty()
            return KaggleInsight(
                datasetId = "kaggle-search",
                domain = domain,
                slug = "kaggle/search",
                url = KaggleReferenceEngine.buildSearchUrl(q),
                metricName = "Canlı Kaggle Araması",
                interpretation = "İnternet bağlantısı veya Kaggle API şu an yanıt vermedi. Bağlantı ile doğrudan Kaggle'da arama açılabilir.$errSuffix",
                projectTitle = "$domain — Kaggle Araştırması",
                datasetOverview = "Sabit veri seti listesi yerine Kaggle'daki güncel tüm veri setlerinde doğrudan arama yapılır.",
                isLiveVerified = false
            )
        }

        val defaultAngles = listOf("01 · KEŞİF & MEKANİZMA", "02 · ETKİ & KARŞILAŞTIRMA", "03 · MODEL & TAHMİN")
        val top3 = candidates.take(3)
        val links = top3.mapIndexed { idx, ds ->
            val qText = questions.getOrNull(idx)?.question.orEmpty()
            val goDeeperLine = ensureGoDeeperPrefix(
                raw = "",
                questionText = qText,
                ds = ds
            )
            val narrative = buildStructuredNarrative(
                baseNarrative = KaggleGuideComposer.fallbackGeneral(ds),
                whatUsersDo = "",
                whatElse = "",
                howToApproach = "",
                bestApproaches = "",
                goDeeperAdvice = goDeeperLine,
                live = ds
            )
            val angleSteps = KaggleGuideComposer.metadataSteps(ds, qText)
            QuestionKaggleLink(
                angleLabel = defaultAngles.getOrElse(idx) { "0${idx + 1} · VERİ" },
                datasetTitle = ds.title,
                datasetSlug = ds.ref,
                datasetUrl = ds.url,
                datasetOverview = buildEnrichedOverview(ds, ds.subtitle),
                datasetPurpose = KaggleGuideComposer.fallbackPurpose(ds),
                approachNotes = KaggleGuideComposer.metadataApproach(ds),
                keyColumns = KaggleGuideComposer.sanitizeKeyColumns(emptyList(), ds),
                columnNotes = KaggleGuideComposer.groundedColumnNotes(
                    rawNotes = emptyList(),
                    keyColumns = KaggleGuideComposer.sanitizeKeyColumns(emptyList(), ds),
                    ds = ds
                ),
                suggestedModel = defaultModelForAngle(idx),
                evaluationMetric = defaultMetricForAngle(idx),
                pythonSnippet = buildHonestStarterPython(ds),
                projectNarrative = narrative,
                stepByStepGuide = angleSteps.take(5),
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
        val baseInterp = buildInterpretationWithKernelNote(
            base = primary.subtitle.ifBlank {
                "Kaggle API üzerinden canlı doğrulandı (${primary.downloadCount} indirme · ${primary.kernelCount} notebook)."
            },
            primary = primary
        )
        val finalInterp = if (!safeNote.isNullOrBlank()) {
            "$baseInterp Not: $safeNote"
        } else {
            baseInterp
        }
        val liveMlCards = (0 until maxOf(questions.size, links.size).coerceAtMost(3)).map { idx ->
            val q = questions.getOrNull(idx)
            val link = links.getOrNull(idx) ?: links.first()
            MlProblemCard(
                question = q?.question?.ifBlank { "${link.angleLabel} · ${link.datasetTitle}" }
                    ?: "${link.angleLabel} · ${link.datasetTitle}",
                taskType = defaultTaskTypeForAngle(idx),
                target = "",
                features = emptyList(),
                suggestedModel = link.suggestedModel,
                evaluationMetric = link.evaluationMetric
            )
        }
        return KaggleInsight(
            datasetId = primary.ref,
            domain = domain,
            slug = primary.ref,
            url = primary.url,
            metricName = primary.title,
            interpretation = finalInterp,
            mlCards = liveMlCards,
            projectTitle = "$domain — Canlı Kaggle Eşleşmesi",
            projectRoadmap = buildDefaultRoadmap(primary, links.first().suggestedModel),
            kaggleQueries = buildRealKaggleQueryExamples(primary, links),
            datasetOverview = buildEnrichedOverview(primary, primary.subtitle),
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

    private fun defaultTaskTypeForAngle(idx: Int): String = when (idx % 3) {
        0 -> "Keşifsel Analiz & Sınıflandırma"
        1 -> "Karşılaştırmalı İstatistik & Etki Analizi"
        else -> "Tahminleme & Model Karşılaştırması"
    }

    private fun defaultModelForAngle(idx: Int): String = when (idx % 3) {
        0 -> "Random Forest / Logistic Regression (Baseline)"
        1 -> "XGBoost / SHAP Etki Analizi"
        else -> "LightGBM / CatBoost (5-Fold CV)"
    }

    private fun defaultMetricForAngle(idx: Int): String = when (idx % 3) {
        0 -> "Macro F1 / Confusion Matrix"
        1 -> "ROC-AUC / Kalibrasyon & SHAP Sırası"
        else -> "5-Fold CV (RMSE veya LogLoss)"
    }

    private fun ensureGoDeeperPrefix(
        raw: String,
        questionText: String,
        ds: KaggleLiveDataset
    ): String {
        val cleaned = raw.trim()
        if (cleaned.isNotBlank()) {
            return if (cleaned.contains("üstüne gitmek istersen", ignoreCase = true)) {
                cleaned
            } else {
                "Bu sorunun üstüne gitmek istersen: $cleaned"
            }
        }
        return KaggleGuideComposer.fallbackGoDeeper(ds)
    }

    private fun buildStructuredNarrative(
        baseNarrative: String,
        whatUsersDo: String,
        whatElse: String,
        howToApproach: String,
        bestApproaches: String,
        goDeeperAdvice: String = "",
        live: KaggleLiveDataset
    ): String {
        val sections = buildList {
            baseNarrative.trim().takeIf { it.isNotBlank() }?.let { add(it) }
            whatUsersDo.trim().takeIf { it.isNotBlank() }?.let { add("Kullanıcıların yaptıkları: $it") }
            whatElse.trim().takeIf { it.isNotBlank() }?.let { add("Başka neler yapılabilir: $it") }
            howToApproach.trim().takeIf { it.isNotBlank() }?.let { add("Yaklaşım: $it") }
            bestApproaches.trim().takeIf { it.isNotBlank() }?.let { add("İyi çalışan yaklaşımlar: $it") }
            goDeeperAdvice.trim().takeIf { it.isNotBlank() }?.let { add(it) }
            if (live.liveKernels.isNotEmpty()) {
                val kernelList = live.liveKernels.take(2).joinToString(", ") { "${it.title} (${it.totalVotes} oy)" }
                add("Canlı doğrulanan projeler: $kernelList")
            } else if (live.referencedKernelUrls.isNotEmpty()) {
                add("Veri seti açıklamasında paylaşılan proje bağlantısı: ${live.referencedKernelUrls.first()}")
            } else if (live.kernelScanStatus == KaggleEndpointStatus.AUTH_REQUIRED) {
                add("Notebooks: Canlı notebook listesi anonim API erişiminde kısıtlı; Kaggle bağlantısından projeleri doğrudan görebilirsin (sahte proje eklenmedi).")
            }
        }
        return sections.joinToString("\n\n")
    }

    private fun buildEnrichedOverview(primary: KaggleLiveDataset, aiSummary: String): String {
        val stats = buildList {
            if (primary.downloadCount > 0) add("${primary.downloadCount} indirme")
            if (primary.voteCount > 0) add("${primary.voteCount} oy")
            if (primary.viewCount > 0) add("${primary.viewCount} görüntüleme")
            if (primary.kernelCount > 0) add("${primary.kernelCount} notebook")
            if (primary.tags.isNotEmpty()) add("etiketler: ${primary.tags.take(4).joinToString(", ")}")
        }.joinToString(" · ")
        val core = aiSummary.trim().ifBlank { primary.subtitle.ifBlank { primary.description.take(220) } }
        return if (stats.isNotBlank()) "$core\nCanlı metadata: $stats" else core
    }

    private fun buildInterpretationWithKernelNote(base: String, primary: KaggleLiveDataset): String {
        return when {
            primary.liveKernels.isNotEmpty() -> {
                "$base Canlı kernels/list ile ${primary.liveKernels.size} gerçek proje doğrulandı."
            }
            primary.referencedKernelUrls.isNotEmpty() -> {
                "$base Veri seti açıklamasında ${primary.referencedKernelUrls.size} gerçek Kaggle proje bağlantısı bulundu."
            }
            primary.kernelScanStatus == KaggleEndpointStatus.AUTH_REQUIRED -> {
                "$base Notebook projelerini Kaggle bağlantısından görüntüleyebilirsin."
            }
            else -> base
        }
    }

    private fun buildDefaultRoadmap(primary: KaggleLiveDataset, suggestedModel: String): List<DataScienceStep> = listOf(
        DataScienceStep("01 · KEŞİF", "Veri & Dosya Kontrolü", "'${primary.ref}' içindeki dosyaları, şemayı ve eksik değer oranlarını incele.", "kagglehub / pandas"),
        DataScienceStep("02 · HAZIRLIK", "Temizlik ve Bölümleme", "Aykırı değerleri temizle; veri sızıntısını önlemek için eğitim/doğrulama ayrımını sabitle.", "train_test_split / StratifiedKFold"),
        DataScienceStep("03 · BASELINE", "İlk Basit Model", "Karmaşık mimarilerden önce hızlı bir referans skor üret.", "Logistic/Ridge / Baseline"),
        DataScienceStep("04 · MODELLEME", "Güçlü Yaklaşım Denemesi", "Veri tipine uygun model ailesiyle özellikleri ve hiperparametreleri karşılaştır.", suggestedModel),
        DataScienceStep("05 · DOĞRULAMA", "Hata Analizi & Yorum", "En çok yanılan örnekleri incele; sınıf dengesini ve pratik etkileri raporla.", "Confusion Matrix / Error Analysis")
    )

    private fun buildRealKaggleQueryExamples(
        primary: KaggleLiveDataset,
        links: List<QuestionKaggleLink>
    ): List<KaggleQueryExample> {
        val list = mutableListOf<KaggleQueryExample>()
        primary.liveKernels.take(2).forEach { k ->
            list.add(
                KaggleQueryExample(
                    title = k.title,
                    datasetSlug = k.ref,
                    howItIsQueried = "Kaggle kernels/list üzerinden canlı doğrulandı (${k.totalVotes} oy · ${k.language.ifBlank { "Python" }})",
                    codeSnippet = "# Proje: ${k.url}",
                    kaggleSearchUrl = k.url
                )
            )
        }
        if (list.isEmpty()) {
            primary.referencedKernelUrls.take(2).forEachIndexed { idx, url ->
                list.add(
                    KaggleQueryExample(
                        title = "Veri seti açıklamasındaki proje ${idx + 1}",
                        datasetSlug = primary.ref,
                        howItIsQueried = "Doğrudan /api/v1/datasets/view/${primary.ref} açıklamasından alındı",
                        codeSnippet = "# Bağlantı: $url",
                        kaggleSearchUrl = url
                    )
                )
            }
        }
        list.add(
            KaggleQueryExample(
                title = "${primary.title} — Canlı Notebook Araması",
                datasetSlug = primary.ref,
                howItIsQueried = if (primary.kernelScanStatus == KaggleEndpointStatus.AUTH_REQUIRED) {
                    "Anonim API erişimi kısıtlı olduğu için projeleri Kaggle bağlantısından doğrudan açabilirsin."
                } else {
                    "Kaggle Code üzerinde gerçek projeleri ara."
                },
                codeSnippet = "import kagglehub\npath = kagglehub.dataset_download(\"${primary.ref}\")",
                kaggleSearchUrl = KaggleReferenceEngine.buildKernelsSearchUrl(links.firstOrNull()?.datasetTitle ?: primary.title)
            )
        )
        return list.take(4)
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
        val kernelStatusLine = when {
            ds.liveKernels.isNotEmpty() -> "${ds.liveKernels.size} canlı proje doğrulandı"
            ds.referencedKernelUrls.isNotEmpty() -> "açıklamada ${ds.referencedKernelUrls.size} proje linki bulundu"
            ds.kernelScanStatus == KaggleEndpointStatus.AUTH_REQUIRED -> "proje listesi için Kaggle bağlantısını aç (anonim API erişimi kısıtlı)"
            else -> "notebook listesi doğrulanamadı"
        }
        return """
            [CANLI KAGGLE VERİSİ] ${ds.ref}
            [İNDİRME / OY]       ${ds.downloadCount} indirme · ${ds.voteCount} oy · ${ds.kernelCount} notebook
            [BOYUT / KULLANIM]   $sizeStr · kullanılabilirlik ${String.format(Locale.US, "%.1f", ds.usabilityRating * 10f)}/10
            [DOSYALAR]           $filesStr
            [PROJE TARAMA]       $kernelStatusLine
            [NOT]                Gerçek CV/model skoru için kodu Kaggle Notebook veya Colab'da çalıştır.
        """.trimIndent()
    }

    private fun buildFallbackSearchQueries(query: String, vision: VisionSummary): List<String> {
        val labels = vision.labels
            .map { it.substringBefore(" (").trim() }
            .filter { it.length >= 3 && !it.equals("Screenshot", ignoreCase = true) }
            .take(2)
        val unwrappedQuery = if (query.contains("Devam sorusu:", ignoreCase = true)) {
            val followUp = query.substringAfter("Devam sorusu:").trim()
            val priorTitle = Regex("""Önceki analiz \(([^)]+)\)""").find(query)?.groupValues?.getOrNull(1).orEmpty()
            "$priorTitle $followUp".trim()
        } else {
            query
        }
        val cleanQuery = unwrappedQuery
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .split(" ")
            .filter { token ->
                val folded = KaggleReferenceEngine.foldTurkishDiacritics(token).lowercase(Locale.ROOT)
                token.length >= 3 && folded !in TR_FALLBACK_STOPWORDS
            }
            .take(4)
            .joinToString(" ")
        val translatedHints = KaggleReferenceEngine.translateTurkishQueryHints(unwrappedQuery)
        return buildList {
            addAll(translatedHints)
            if (labels.isNotEmpty()) add(labels.joinToString(" "))
            if (labels.size >= 2) add(labels.first())
            if (cleanQuery.isNotBlank()) add(cleanQuery)
        }.distinctBy { it.lowercase(Locale.ROOT) }.take(4)
    }

    /**
     * Ayarlar ekranındaki "Test et" akışı: verilen anahtarı (kaydetmeden) Google'a tek küçük
     * bir istekle doğrular. Dönen mesaj asla ham HTTP/JSON gövdesi veya anahtar değeri içermez.
     */
    suspend fun testApiKey(
        rawKey: String,
        preferredModel: String = BuildConfig.GEMINI_MODEL
    ): ApiKeyTestResult = withContext(Dispatchers.IO) {
        val key = GeminiApiKey.normalize(rawKey)
        if (!GeminiApiKey.isValid(key)) {
            return@withContext ApiKeyTestResult(
                ok = false,
                message = GeminiApiKey.REQUIRED_MESSAGE,
                isInvalidKey = true
            )
        }
        val model = normalizeGeminiModel(preferredModel)
        try {
            val text = callGeminiEndpoint(
                workerUrl = "",
                apiKey = key,
                workerToken = "",
                model = model,
                prompt = "Sadece OK yaz.",
                encodedImages = emptyList(),
                useWorker = false
            )
            if (text.isNotBlank()) {
                ApiKeyTestResult(
                    ok = true,
                    message = "API anahtarı geçerli. Bulut analizi kullanılabilir."
                )
            } else {
                ApiKeyTestResult(
                    ok = false,
                    message = GeminiApiErrorMapper.parseFailure().userDetail
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val info = classifyApiError(t)
            val invalid = info.isInvalidKey || info.isAuthError
            ApiKeyTestResult(
                ok = false,
                message = if (invalid) GeminiApiKey.REQUIRED_MESSAGE else info.userDetail,
                isInvalidKey = invalid,
                httpCode = info.httpCode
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
        val rawWorker = settings.workerUrl.trim().ifBlank { BuildConfig.WORKER_URL.trim() }
        val effectiveWorker = if (rawWorker.startsWith("https://", ignoreCase = true)) rawWorker else ""
        val effectiveKey = GeminiApiKey.resolve(settings.geminiApiKey, BuildConfig.GEMINI_API_KEY).key
        val effectiveModel = normalizeGeminiModel(
            settings.geminiModel.trim().ifBlank { BuildConfig.GEMINI_MODEL }
        )
        val cleanGoal = if (AnalysisTextSanitizer.containsRawApiError(userGoal)) {
            AnalysisTextSanitizer.cleanText(userGoal, "")
        } else {
            userGoal
        }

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

        if (effectiveWorker.isBlank() && effectiveKey.isEmpty()) {
            return@withContext CompareResult(
                labelA = visionA.labels.firstOrNull()?.substringBefore(" (") ?: "Seçenek A",
                labelB = visionB.labels.firstOrNull()?.substringBefore(" (") ?: "Seçenek B",
                winnerSummary = "${GeminiApiKey.REQUIRED_MESSAGE} Yalnızca cihaz içi ön ölçümler gösteriliyor.",
                recommendation = "Ayarlar > API anahtarı bölümünden geçerli bir Gemini API anahtarı girip tekrar dene.",
                criteria = localCriteria,
                visionA = visionA,
                visionB = visionB,
                aiEngineLabel = GeminiApiErrorMapper.OFFLINE_LABEL
            )
        }

        val prompt = """
            İki fotoğrafı (A ve B) Türkçe karşılaştır. Kullanıcı hedefi: "${cleanGoal.ifBlank { "Hangisi daha mantıklı ve kaliteli?" }}".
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
            Log.w(TAG, "Gemini compare failed (${describeError(t)})")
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

        val apiError = classifyApiError(responseResult.exceptionOrNull())
        return@withContext CompareResult(
            labelA = visionA.labels.firstOrNull()?.substringBefore(" (") ?: "Seçenek A",
            labelB = visionB.labels.firstOrNull()?.substringBefore(" (") ?: "Seçenek B",
            winnerSummary = "${apiError.userDetail} Yalnızca cihaz içi ön ölçümler gösteriliyor.",
            recommendation = when {
                apiError.isAuthError -> GeminiApiKey.REQUIRED_MESSAGE
                apiError.httpCode != null && apiError.httpCode >= 500 -> "Sunucu veya Worker geçici hata döndürdü; kısa süre sonra tekrar dene."
                apiError.kind == ApiErrorKind.NETWORK -> "İnternet bağlantısını kontrol edip tekrar dene."
                else -> "Biraz sonra tekrar dene; cihaz içi ön ölçümler aşağıda listelendi."
            },
            criteria = localCriteria,
            visionA = visionA,
            visionB = visionB,
            aiEngineLabel = apiError.userLabel,
            errorMessage = apiError.userDetail
        )
    }

    private suspend fun callGeminiWithFallback(
        workerUrl: String,
        apiKey: String,
        preferredModel: String,
        prompt: String,
        bitmaps: List<Bitmap>,
        workerToken: String = ""
    ): Triple<String, String, Boolean> {
        // Retry sırasında aynı bitmap'i tekrar JPEG/Base64 encode etmemek için bir kez hazırla.
        val encodedImages = bitmaps.map { bitmapToBase64Jpeg(it) }
        val resolvedToken = resolveWorkerToken(workerToken)
        var lastError: Throwable? = null

        if (workerUrl.isNotBlank()) {
            val workerPrimaryError = try {
                val text = callGeminiEndpoint(
                    workerUrl = workerUrl,
                    apiKey = apiKey,
                    workerToken = resolvedToken,
                    model = preferredModel,
                    prompt = prompt,
                    encodedImages = encodedImages,
                    useWorker = true
                )
                return Triple(text, preferredModel, true)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
                Log.w(TAG, "Worker primary model '$preferredModel' failed (${describeError(t)})")
                t
            }

            // 401/403 kimlik doğrulama hatalarını gizleme veya sessizce atlama.
            if (isAuthFailure(workerPrimaryError)) {
                throw workerPrimaryError
            }

            if (shouldRetryFallbackModel(workerPrimaryError) && preferredModel != FALLBACK_GEMINI_MODEL) {
                try {
                    val fallbackText = callGeminiEndpoint(
                        workerUrl = workerUrl,
                        apiKey = apiKey,
                        workerToken = resolvedToken,
                        model = FALLBACK_GEMINI_MODEL,
                        prompt = prompt,
                        encodedImages = encodedImages,
                        useWorker = true
                    )
                    return Triple(fallbackText, FALLBACK_GEMINI_MODEL, true)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    lastError = t
                    Log.w(TAG, "Worker fallback model '$FALLBACK_GEMINI_MODEL' failed (${describeError(t)})")
                    if (isAuthFailure(t) || apiKey.isBlank()) throw t
                }
            } else if (apiKey.isBlank()) {
                throw workerPrimaryError
            }
        }

        if (apiKey.isNotBlank()) {
            val primaryAttempt = try {
                val text = callGeminiEndpoint(
                    workerUrl = "",
                    apiKey = apiKey,
                    workerToken = "",
                    model = preferredModel,
                    prompt = prompt,
                    encodedImages = encodedImages,
                    useWorker = false
                )
                return Triple(text, preferredModel, false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
                t
            }

            if (shouldRetryFallbackModel(primaryAttempt) && preferredModel != FALLBACK_GEMINI_MODEL) {
                val fallbackText = callGeminiEndpoint(
                    workerUrl = "",
                    apiKey = apiKey,
                    workerToken = "",
                    model = FALLBACK_GEMINI_MODEL,
                    prompt = prompt,
                    encodedImages = encodedImages,
                    useWorker = false
                )
                return Triple(fallbackText, FALLBACK_GEMINI_MODEL, false)
            }
            throw primaryAttempt
        }

        throw lastError ?: IllegalStateException("Gemini isteği başarısız")
    }

    private fun shouldRetryFallbackModel(t: Throwable): Boolean = when (t) {
        is HttpStatusException -> t.code == 404 || t.code == 429 || t.code >= 500
        is IOException -> true
        else -> false
    }

    private fun isAuthFailure(t: Throwable): Boolean =
        t is HttpStatusException &&
            (t.code == 401 || t.code == 403 || GeminiApiErrorMapper.isInvalidKeyResponse(t.code, t.responseBody))

    /** Loglara yalnızca istisna sınıfı ve HTTP kodu yazılır; yanıt gövdesi/anahtar asla loglanmaz. */
    private fun describeError(t: Throwable): String {
        val code = (t as? HttpStatusException)?.code
        return if (code != null) "${t.javaClass.simpleName} http=$code" else t.javaClass.simpleName
    }

    private fun resolveWorkerToken(explicitToken: String = ""): String {
        explicitToken.trim().takeIf { it.isNotEmpty() }?.let { return it }
        // build.gradle.kts / local.properties içine ASLEN_APP_TOKEN veya WORKER_TOKEN eklendiğinde otomatik okunur.
        return listOf("ASLEN_APP_TOKEN", "WORKER_TOKEN").firstNotNullOfOrNull { fieldName ->
            runCatching {
                BuildConfig::class.java.getField(fieldName).get(null) as? String
            }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        }.orEmpty()
    }

    private suspend fun callGeminiEndpoint(
        workerUrl: String,
        apiKey: String,
        workerToken: String,
        model: String,
        prompt: String,
        encodedImages: List<String>,
        useWorker: Boolean
    ): String {
        val safeModel = if (isValidGeminiModelName(model)) model else DEFAULT_GEMINI_MODEL
        val parts = JSONArray()
        parts.put(JSONObject().put("text", prompt))
        encodedImages.forEach { base64Jpeg ->
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", base64Jpeg)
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
            if (workerToken.isNotBlank()) {
                reqBuilder.header("x-aslen-token", workerToken)
            }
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
                            // Gövde yalnızca hata sınıflandırması için taşınır; istisna mesajına/loga yazılmaz.
                            cont.resumeWithException(HttpStatusException(resp.code, body))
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
                PROFİL DİLİ — ÇOCUKLAR İÇİN (8–12 YAŞ):
                - Fen ve günlük bilim anlatımını 8–12 yaş düzeyine uygun, somut gündelik benzetmelerle, merak uyandıran, kısa ve net cümlelerle yaz.
                - Her paragraf en fazla 2-3 kısa cümle olsun; korkutucu ifadeler, ağır teknik jargon ve İngilizce veri bilimi terimleri yasak.
                - "childSummary" alanını mutlaka sıcak bir açıklama + sonunda "Küçük Bilim İnsanı Notu:" başlığıyla evde güvenle yapılabilecek tek cümlelik bir gözlem/merak notu ile bitir.
            """.trimIndent()
            UserProfile.ELDER_60 -> """
                PROFİL DİLİ — BÜYÜK YAZI / 60+ YAŞ:
                - Tüm alanlarda saygılı, sakin, kısa ve net Türkçe cümleler kullan.
                - Teknik jargon, İngilizce kelimeler ve karmaşık istatistik ifadeleri yasak.
            """.trimIndent()
            UserProfile.QUICK_20S -> """
                PROFİL DİLİ — HIZLI ÖZET:
                - Önce doğrudan net cevap, ardından uygulanabilir 3 adım ver; her adım ne yapılacağını ve nasıl yapılacağını kısaca anlatsın.
            """.trimIndent()
            UserProfile.DEEP_SCIENCE -> """
                PROFİL DİLİ — DERİN BİLİM:
                - Fizik, kimya, biyoloji veya mühendislik mekanizmasını somut, ölçülebilir ve kaynaklı biçimde açıkla.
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
          "childSummary": "8-12 yaş için somut benzetmeli, merak uyandıran kısa açıklama + sonunda 'Küçük Bilim İnsanı Notu:'",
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
            "steps": ["1. somut adım: ne yapılacak + nasıl yapılacak/pratik ipucu (1-2 kısa cümle)", "2. somut adım: ne + nasıl (1-2 kısa cümle)", "3. somut adım: ne + nasıl (1-2 kısa cümle)"],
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
        - "solution.steps": Tam 3 adım; her adım "1. ...", "2. ...", "3. ..." diye numaralı olsun ve 1-2 kısa cümleyle hem ne yapılacağını hem nasıl yapılacağını/pratik ipucunu söylesin. Tek kelimelik veya muğlak ("kontrol et", "dikkat et") adım yazma.
        - "kaggleSearchQueries" alanına sabit bir listeye bağlı kalmadan konunun GERÇEK Kaggle karşılığını bulacak 3-4 net İngilizce arama sorgusu yaz (tüm Kaggle kataloğunda canlı aranacak!).
        - Sorgular yalnızca ana malzeme/nesneyi değil sorunun asıl sonucunu da içersin (örnek: sadece "aloe vera" değil, "aloe vera wound healing"); böylece aynı kelimenin geçtiği alakasız veri setlerine düşülmez. Yine de doğrudan uygun veri seti yoksa katalogdan zorlama eşleşme seçme.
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
        return runCatching { json.decodeFromString<GeminiPrimaryPayload>(cleaned) }
            .onFailure { err -> Log.w(TAG, "Primary JSON parse failed (${err.javaClass.simpleName})") }
            .getOrNull()
    }

    private fun extractSelection(rawText: String): GeminiKaggleSelectionPayload? {
        val cleaned = cleanJsonFences(rawText)
        return runCatching { json.decodeFromString<GeminiKaggleSelectionPayload>(cleaned) }
            .onFailure { err -> Log.w(TAG, "Kaggle selection JSON parse failed (${err.javaClass.simpleName})") }
            .getOrNull()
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

    private fun classifyApiError(t: Throwable?): ApiErrorInfo = GeminiApiErrorMapper.classify(t)

    private fun buildOfflineFallback(
        obsId: String,
        query: String,
        profile: UserProfile,
        vision: VisionSummary,
        kaggle: KaggleInsight?,
        imagePath: String?,
        reason: String,
        durationMs: Long,
        apiError: ApiErrorInfo? = null
    ): AnalysisResult {
        val subject = AnalysisTextSanitizer.cleanSubject(query, vision, kaggle?.domain)
        val safeQuery = AnalysisTextSanitizer.cleanText(query.trim(), subject).ifBlank { subject }
        val title = AnalysisTextSanitizer.titleFromSubject(subject, 120)
        val ocrSnippet = if (vision.ocrText.isNotBlank()) {
            " Okunan etiket: \"${AnalysisTextSanitizer.redactSecrets(vision.ocrText).take(120)}\"."
        } else ""
        // Kullanıcıya gösterilen hata metni daima sade Türkçe özettir; ham HTTP/JSON/anahtar içermez.
        val errorMessage = apiError?.let {
            AnalysisTextSanitizer.cleanText(it.userDetail, GeminiApiKey.REQUIRED_MESSAGE)
        }
        val liveVerifiedNote = kaggle?.takeIf { it.isLiveVerified }?.let {
            "Canlı Kaggle araması '${it.slug}' veri setini buldu."
        }
        val liveNote = liveVerifiedNote ?: errorMessage
            ?: "Tam bilimsel analiz ve AI veri seti seçimi için Ayarlar > API anahtarı bölümünden Gemini anahtarı ekle."
        val oneLine = if (errorMessage != null) {
            "$errorMessage Yalnızca cihaz içi ön ölçüm ve varsa canlı Kaggle eşleşmeleri gösteriliyor."
        } else {
            "$subject için cihaz içi inceleme tamamlandı. $liveNote"
        }

        val fallbackQuestions = when (profile) {
            UserProfile.CHILD -> listOf(
                QuestionItem(
                    question = "$subject neden böyle görünüyor?",
                    shortAnswer30s = if (errorMessage != null) {
                        "$errorMessage Ama kameramız yine de renkleri ve şekilleri fark etti!"
                    } else {
                        "Doğadaki her şeyin kendine özel renkleri ve şekilleri vardır. Kameramız bu ilk ipuçlarını fark etti!"
                    },
                    mediumAnswer = "Tıpkı bir dedektifin büyüteç kullanması gibi ışığa ve renklere baktık.",
                    deepAnswer = "Küçük Bilim İnsanı Notu: Yakından bakıp renklerini bir kâğıda not et; bağlantı gelince birlikte inceleyelim.",
                    whatIfNot = "Bu özellikler olmasaydı çevremizdeki her şey çok farklı görünürdü.",
                    sources = listOf("Aslen Merak Rehberi")
                )
            )
            UserProfile.ELDER_60 -> listOf(
                QuestionItem(
                    question = "$subject hakkında ilk bakışta ne görülüyor?",
                    shortAnswer30s = if (errorMessage != null) {
                        "$errorMessage Sadece telefonun kendi ön ölçümü gösteriliyor.$ocrSnippet"
                    } else {
                        "Fotoğrafınız telefonunuzda incelendi.$ocrSnippet Ayrıntılı açıklama için internet bağlantısı açılabilir."
                    },
                    mediumAnswer = "İyi aydınlatılmış bir ortamda tekrar çekip karşılaştırabilirsiniz.",
                    deepAnswer = "Sağlık veya güvenlik içeren bir konuda mutlaka bir uzmana danışın.",
                    whatIfNot = "Sakin kontrol yapmak acele karardan her zaman daha güvenlidir.",
                    sources = listOf("Aslen Cihaz İçi İnceleme")
                )
            )
            else -> listOf(
                QuestionItem(
                    question = "$subject için gözlenen temel ipuçları neler?",
                    shortAnswer30s = if (errorMessage != null) {
                        "$errorMessage Cihaz içi ML Kit parlaklık ${vision.brightnessScore}/100 ölçtü.$ocrSnippet"
                    } else {
                        "Cihaz içi ML Kit parlaklık ${vision.brightnessScore}/100 ölçtü.$ocrSnippet $liveNote"
                    },
                    mediumAnswer = "Canlı Kaggle API araması ile konuyla ilgili gerçek veri setleri doğrudan taranabilir.",
                    deepAnswer = if (errorMessage != null) {
                        "Geçerli bir Gemini API anahtarı girildiğinde bulut analizi 3 farklı açıdan derin açıklama ve canlı Kaggle veri rehberi üretir."
                    } else {
                        "Gemini bağlantısı kurulduğunda 3 farklı açıdan derin açıklama ve canlı Kaggle veri seçimi üretilir."
                    },
                    whatIfNot = "Tek bir cihaz içi görüntü ölçümü tek başına kesin teşhis veya karar için yeterli değildir.",
                    sources = listOfNotNull("Cihaz İçi Google ML Kit", kaggle?.url)
                )
            )
        }

        val solutionSteps = if (apiError != null) {
            listOf(
                when {
                    apiError.isAuthError -> "Ayarlar > API anahtarı bölümünden geçerli bir Gemini API anahtarı girip Test et ile doğrula."
                    apiError.kind == ApiErrorKind.QUOTA -> "İstek kotası doldu; birkaç dakika bekleyip tekrar dene."
                    apiError.httpCode != null && apiError.httpCode >= 500 -> "Bulut sunucusu veya Worker geçici hata döndürdü; kısa süre sonra tekrar dene."
                    else -> "İnternet bağlantısını kontrol edip analizi yeniden çalıştır."
                },
                "Bu sırada cihaz içi etiket ve OCR okumasının doğruluğunu gözden geçir.",
                "Kaggle bağlantısı açıksa bulunan canlı veri setlerini inceleyebilirsin."
            )
        } else {
            listOf(
                "Fotoğraftaki nesne ve metin okumasının doğruluğunu kontrol et.",
                "Tam bilimsel analiz ve AI veri seti seçimi için Ayarlar'dan Gemini anahtarını bağla.",
                "İstersen benzer iki fotoğrafı Kıyasla sekmesinde yan yana incele."
            )
        }

        return AnalysisResult(
            id = obsId,
            timestampMillis = System.currentTimeMillis(),
            title = title,
            oneLineSummary = oneLine,
            profileUsed = profile,
            profileAdaptiveSummary = mapOf(
                UserProfile.ELDER_60.name to if (errorMessage != null) {
                    "$errorMessage Telefonun kendi ön ölçümü gösteriliyor.$ocrSnippet"
                } else {
                    "Fotoğrafınız telefonunuzda incelendi.$ocrSnippet Daha detaylı Türkçe açıklama için internet bağlantısı açılabilir."
                },
                UserProfile.QUICK_20S.name to if (errorMessage != null) {
                    "$errorMessage ${liveVerifiedNote ?: "Cihaz içi ön ölçüm gösteriliyor."}"
                } else {
                    "Özet: Cihaz içi ölçüm hazır.$ocrSnippet $liveNote"
                },
                UserProfile.CHILD.name to if (errorMessage != null) {
                    "$errorMessage Kameramız '$subject' karesindeki ilk ipuçlarını yakaladı! Küçük Bilim İnsanı Notu: Rengine ve dokusuna yakından bakıp 2 özellik say."
                } else {
                    "Kameramız '$subject' karesindeki ilk ipuçlarını yakaladı! Küçük Bilim İnsanı Notu: En dikkatini çeken rengi ve şekli bir dedektif gibi not al."
                },
                UserProfile.DEEP_SCIENCE.name to buildString {
                    if (errorMessage != null) append(errorMessage).append(' ')
                    append("Etiketler: ${vision.labels.joinToString().ifBlank { "Metin girişi" }}. $liveNote")
                }
            ),
            inputQuery = safeQuery,
            imagePath = imagePath,
            vision = vision,
            questions = fallbackQuestions,
            solution = SolutionBlock(
                urgency = if (apiError?.isAuthError == true || (apiError?.httpCode ?: 0) >= 500) "Dikkat" else "Normal",
                steps = solutionSteps,
                avoidMistake = if (apiError != null) {
                    "Cihaz içi ön ölçümü bulut analizinin tamamlanmış hali sanma; anahtar veya bağlantı düzelince tekrar çalıştır."
                } else {
                    "Çevrimdışı tekil ön ölçümü kesin bilimsel yargı yerine koyma."
                }
            ),
            mythCheck = MythCheck(
                claim = if (safeQuery.isNotBlank()) safeQuery else "$subject hakkında doğrulama",
                verdict = MythVerdict.INFO,
                explanation = if (apiError != null) {
                    "Bulut doğrulaması şu an yapılamadı; iddia henüz doğrulanmadı."
                } else {
                    "Çevrimdışı modda yalnızca cihaz içi ölçüm ve varsa canlı Kaggle arama sonucu gösterilir."
                },
                sources = listOfNotNull(kaggle?.url)
            ),
            kaggleInsight = kaggle,
            aiEngineLabel = AnalysisTextSanitizer.cleanEngineLabel(reason),
            estimatedMinutesSaved = if (apiError != null) 0 else 6,
            durationMs = durationMs
        )
    }

    companion object {
        private const val TAG = "GeminiFlashClient"
        private val TR_FALLBACK_STOPWORDS = setOf(
            "onceki", "analiz", "ozet", "devam", "sorusu", "icin", "nedir", "nasil",
            "neden", "fotograf", "bunun", "hakkinda", "olan", "gibi", "daha", "cok",
            "bir", "ile", "veya", "ama", "sadece", "hangi", "neler", "benim"
        )
    }
}
