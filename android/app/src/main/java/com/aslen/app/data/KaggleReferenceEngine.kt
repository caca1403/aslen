package com.aslen.app.data

import android.content.Context
import android.util.Log
import com.aslen.app.model.AnalysisResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class KaggleEndpointStatus {
    NOT_CHECKED,
    OK,
    AUTH_REQUIRED,
    NOT_FOUND,
    RATE_LIMITED,
    ERROR
}

data class KaggleLiveKernel(
    val ref: String,
    val title: String,
    val author: String,
    val url: String,
    val totalVotes: Int = 0,
    val language: String = "",
    val kernelType: String = "",
    val lastRunTime: String = "",
    val source: String = "kaggle_kernels_api"
)

data class KaggleKernelsResult(
    val kernels: List<KaggleLiveKernel> = emptyList(),
    val status: KaggleEndpointStatus = KaggleEndpointStatus.NOT_CHECKED,
    val httpCode: Int? = null,
    val message: String = ""
)

data class KaggleLiveDataset(
    val ref: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val voteCount: Int,
    val downloadCount: Int,
    val kernelCount: Int,
    val usabilityRating: Float,
    val totalBytes: Long,
    val licenseName: String,
    val tags: List<String> = emptyList(),
    val files: List<String> = emptyList(),
    val lastUpdated: String = "",
    val isLiveVerified: Boolean = true,
    val description: String = "",
    val viewCount: Int = 0,
    val topicCount: Int = 0,
    val currentVersionNumber: Int = 0,
    val ownerName: String = "",
    val referencedKernelUrls: List<String> = emptyList(),
    val liveKernels: List<KaggleLiveKernel> = emptyList(),
    val kernelScanStatus: KaggleEndpointStatus = KaggleEndpointStatus.NOT_CHECKED,
    val kernelScanNote: String = ""
)

private data class HttpApiResponse(
    val statusCode: Int,
    val body: String?
) {
    val isSuccessful: Boolean get() = statusCode in 200..299
}

/**
 * Canlı Kaggle Veri Keşif & ZIP Dışa Aktarım Motoru.
 * Sabit 15-20 veri setlik JSON kataloğu yoktur; tüm Kaggle kataloğunda
 * doğrudan herkese açık Kaggle API üzerinden gerçek zamanlı arama ve doğrulama yapar.
 */
class KaggleReferenceEngine(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    /**
     * Verilen İngilizce/evrensel arama sorguları için Kaggle'da paralel canlı arama yapar.
     * Opsiyonel olarak AI'ın önerdiği aday slug'ları da gerçek `/datasets/view/` çağrısıyla doğrular.
     */
    suspend fun discoverLiveDatasets(
        searchQueries: List<String>,
        candidateSlugs: List<String> = emptyList(),
        maxResults: Int = 18
    ): List<KaggleLiveDataset> = withContext(Dispatchers.IO) {
        val cleanQueries = searchQueries
            .map { it.trim().replace(whitespaceRegex, " ").take(64) }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(4)

        val cleanSlugs = candidateSlugs
            .map { normalizeSlug(it) }
            .filter { isSlugShape(it) }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(4)

        if (cleanQueries.isEmpty() && cleanSlugs.isEmpty()) {
            return@withContext emptyList()
        }

        val (slugHits, queryHits) = coroutineScope {
            val slugDeferred = cleanSlugs.map { slug ->
                async { fetchDatasetMeta(slug) }
            }
            val queryDeferred = cleanQueries.map { q ->
                async { searchDatasets(q, limit = 6) }
            }
            slugDeferred.awaitAll().filterNotNull() to queryDeferred.awaitAll().flatten()
        }

        val deduped = LinkedHashMap<String, KaggleLiveDataset>()
        (slugHits + queryHits).forEach { ds ->
            val key = ds.ref.lowercase(Locale.ROOT)
            if (key.isNotBlank() && key !in deduped) {
                deduped[key] = ds
            }
        }

        deduped.values
            .sortedWith(
                compareByDescending<KaggleLiveDataset> { it.usabilityRating >= 0.7f }
                    .thenByDescending { it.kernelCount > 0 }
                    .thenByDescending { it.downloadCount }
                    .thenByDescending { it.voteCount }
            )
            .take(maxResults)
    }

    suspend fun searchDatasets(query: String, limit: Int = 6): List<KaggleLiveDataset> = withContext(Dispatchers.IO) {
        val trimmed = query.trim().take(64)
        if (trimmed.isBlank()) return@withContext emptyList()
        val encoded = runCatching { URLEncoder.encode(trimmed, "UTF-8") }.getOrElse { return@withContext emptyList() }
        val url = "https://www.kaggle.com/api/v1/datasets/list?search=$encoded&page=1"
        val resp = try {
            executeGetDetailed(url)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Kaggle live search failed for '$trimmed'", t)
            return@withContext emptyList()
        }
        if (!resp.isSuccessful || resp.body.isNullOrBlank()) {
            Log.w(TAG, "Kaggle live search returned HTTP ${resp.statusCode} for '$trimmed'")
            return@withContext emptyList()
        }

        parseDatasetList(resp.body).take(limit)
    }

    /**
     * İlk N canlı aday için `/datasets/view`, dosya listesi ve gerçek proje/notebook taramasını
     * (`/api/v1/kernels/list?dataset=...`) çalıştırır.
     * `kernels/list` anonim erişimde HTTP 401/403 döndürürse sonraki adaylara gereksiz istek atmadan
     * tüm adaylara dürüst AUTH_REQUIRED durumu işler; sahte proje uydurmaz.
     */
    suspend fun enrichCandidates(
        candidates: List<KaggleLiveDataset>,
        maxToEnrich: Int = 6,
        includeKernels: Boolean = true
    ): List<KaggleLiveDataset> = withContext(Dispatchers.IO) {
        if (candidates.isEmpty()) return@withContext emptyList()
        val head = candidates.take(maxToEnrich)
        val tail = candidates.drop(maxToEnrich)

        val metaEnriched = coroutineScope {
            head.map { ds ->
                async {
                    val detailed = fetchDatasetMeta(ds.ref)
                    val merged = if (detailed != null) {
                        detailed.copy(
                            files = detailed.files.ifEmpty { ds.files },
                            tags = detailed.tags.ifEmpty { ds.tags }
                        )
                    } else if (ds.files.isEmpty()) {
                        ds.copy(files = fetchDatasetFiles(ds.ref, limit = 6))
                    } else {
                        ds
                    }
                    merged
                }
            }.awaitAll()
        }

        if (!includeKernels || metaEnriched.isEmpty()) {
            return@withContext metaEnriched + tail
        }

        // Önce ilk adayda gerçek kernels/list uç noktasını dene (401/403 gelirse diğerlerini yorma).
        val firstDs = metaEnriched.first()
        val firstKernelResult = fetchDatasetKernels(firstDs.ref, limit = 5)
        val authBlocked = firstKernelResult.status == KaggleEndpointStatus.AUTH_REQUIRED

        val restWithKernels = if (authBlocked) {
            metaEnriched.drop(1).map { ds ->
                ds.copy(
                    liveKernels = emptyList(),
                    kernelScanStatus = KaggleEndpointStatus.AUTH_REQUIRED,
                    kernelScanNote = firstKernelResult.message
                )
            }
        } else {
            coroutineScope {
                metaEnriched.drop(1).map { ds ->
                    async {
                        val res = fetchDatasetKernels(ds.ref, limit = 5)
                        ds.copy(
                            liveKernels = res.kernels,
                            kernelScanStatus = res.status,
                            kernelScanNote = res.message
                        )
                    }
                }.awaitAll()
            }
        }

        val firstWithKernels = firstDs.copy(
            liveKernels = firstKernelResult.kernels,
            kernelScanStatus = firstKernelResult.status,
            kernelScanNote = firstKernelResult.message
        )

        listOf(firstWithKernels) + restWithKernels + tail
    }

    /**
     * Bir veri setine bağlı gerçek Kaggle projelerini/notebook'larını `/api/v1/kernels/list` ile sorgular.
     * Anonim erişimde 401/403 dönerse uydurma proje üretmez; AUTH_REQUIRED durumunu dürüstçe döndürür.
     */
    suspend fun fetchDatasetKernels(rawSlug: String, limit: Int = 5): KaggleKernelsResult = withContext(Dispatchers.IO) {
        val slug = normalizeSlug(rawSlug)
        if (!isSlugShape(slug)) {
            return@withContext KaggleKernelsResult(
                status = KaggleEndpointStatus.ERROR,
                message = "Geçersiz veri seti slug biçimi."
            )
        }
        val encoded = runCatching { URLEncoder.encode(slug, "UTF-8") }.getOrElse {
            return@withContext KaggleKernelsResult(status = KaggleEndpointStatus.ERROR, message = "Slug kodlanamadı.")
        }
        val url = "https://www.kaggle.com/api/v1/kernels/list?dataset=$encoded&sortBy=voteCount&page=1&pageSize=${limit.coerceIn(1, 20)}"
        queryKernelsEndpoint(url, limit, contextLabel = slug)
    }

    /**
     * Kaggle notebook/proje araması (`/api/v1/kernels/list?search=...`).
     * Anonim erişimde 401/403 dönerse AUTH_REQUIRED durumunu dürüstçe raporlar.
     */
    suspend fun searchKernels(query: String, limit: Int = 5): KaggleKernelsResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim().take(64)
        if (trimmed.isBlank()) {
            return@withContext KaggleKernelsResult(status = KaggleEndpointStatus.ERROR, message = "Boş arama sorgusu.")
        }
        val encoded = runCatching { URLEncoder.encode(trimmed, "UTF-8") }.getOrElse {
            return@withContext KaggleKernelsResult(status = KaggleEndpointStatus.ERROR, message = "Sorgu kodlanamadı.")
        }
        val url = "https://www.kaggle.com/api/v1/kernels/list?search=$encoded&sortBy=voteCount&page=1&pageSize=${limit.coerceIn(1, 20)}"
        queryKernelsEndpoint(url, limit, contextLabel = trimmed)
    }

    private suspend fun queryKernelsEndpoint(url: String, limit: Int, contextLabel: String): KaggleKernelsResult {
        val resp = try {
            executeGetDetailed(url)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Kaggle kernels/list failed for '$contextLabel'", t)
            return KaggleKernelsResult(
                status = KaggleEndpointStatus.ERROR,
                message = "Kaggle notebook API isteği başarısız: ${t.message?.take(80) ?: "ağ hatası"}"
            )
        }

        return when (resp.statusCode) {
            in 200..299 -> {
                val parsed = parseKernelList(resp.body.orEmpty()).take(limit)
                KaggleKernelsResult(
                    kernels = parsed,
                    status = KaggleEndpointStatus.OK,
                    httpCode = resp.statusCode,
                    message = if (parsed.isNotEmpty()) {
                        "${parsed.size} canlı Kaggle projesi/notebook'u doğrulandı."
                    } else {
                        "Kaggle kernels/list boş sonuç döndürdü."
                    }
                )
            }
            401, 403 -> {
                Log.i(TAG, "Kaggle kernels/list requires auth (HTTP ${resp.statusCode}) for '$contextLabel'")
                KaggleKernelsResult(
                    status = KaggleEndpointStatus.AUTH_REQUIRED,
                    httpCode = resp.statusCode,
                    message = "Kaggle proje/notebook listesi (kernels/list) anonim erişimde HTTP ${resp.statusCode} döndürdü; kimlik doğrulama gerekiyor."
                )
            }
            404 -> KaggleKernelsResult(
                status = KaggleEndpointStatus.NOT_FOUND,
                httpCode = 404,
                message = "Kaggle kernels/list bu kayıt için sonuç bulamadı (HTTP 404)."
            )
            429 -> KaggleKernelsResult(
                status = KaggleEndpointStatus.RATE_LIMITED,
                httpCode = 429,
                message = "Kaggle kernels/list hız limitine takıldı (HTTP 429)."
            )
            else -> KaggleKernelsResult(
                status = KaggleEndpointStatus.ERROR,
                httpCode = resp.statusCode,
                message = "Kaggle kernels/list HTTP ${resp.statusCode} hatası döndürdü."
            )
        }
    }

    suspend fun fetchDatasetMeta(rawSlug: String): KaggleLiveDataset? = withContext(Dispatchers.IO) {
        val slug = normalizeSlug(rawSlug)
        if (!isSlugShape(slug)) return@withContext null
        val url = "https://www.kaggle.com/api/v1/datasets/view/$slug"
        val resp = try {
            executeGetDetailed(url)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Kaggle meta check failed for '$slug'", t)
            return@withContext null
        }
        if (!resp.isSuccessful || resp.body.isNullOrBlank()) {
            Log.w(TAG, "Kaggle meta returned HTTP ${resp.statusCode} for '$slug'")
            return@withContext null
        }

        val obj = runCatching { JSONObject(resp.body) }.getOrNull() ?: return@withContext null
        val ref = obj.optString("ref", slug).ifBlank { slug }
        if (!isSlugShape(ref)) return@withContext null
        val title = obj.optString("title", "").ifBlank { obj.optString("titleNullable", ref) }
        val subtitle = obj.optString("subtitle", "").ifBlank { obj.optString("subtitleNullable", "") }
        val rawDescription = obj.optString("description", "").ifBlank { obj.optString("descriptionNullable", "") }
        val referencedKernelUrls = extractKernelUrlsFromDescription(rawDescription)
        val cleanDescription = cleanDescriptionText(rawDescription)
        val rawUrl = obj.optString("url", "").ifBlank { obj.optString("urlNullable", "") }
        val pageUrl = if (rawUrl.startsWith("https://www.kaggle.com/datasets/")) {
            rawUrl
        } else {
            "https://www.kaggle.com/datasets/$ref"
        }
        val files = fetchDatasetFiles(ref)

        KaggleLiveDataset(
            ref = ref,
            title = title,
            subtitle = subtitle,
            url = pageUrl,
            voteCount = obj.optInt("voteCount", 0),
            downloadCount = obj.optInt("downloadCount", 0),
            kernelCount = obj.optInt("kernelCount", 0),
            usabilityRating = obj.optDouble("usabilityRating", obj.optDouble("usabilityRatingNullable", 0.0)).toFloat().coerceIn(0f, 1f),
            totalBytes = obj.optLong("totalBytes", obj.optLong("totalBytesNullable", 0L)).coerceAtLeast(0L),
            licenseName = obj.optString("licenseName", obj.optString("licenseNameNullable", "")),
            tags = parseTags(obj.optJSONArray("tags")),
            files = files,
            lastUpdated = obj.optString("lastUpdated", ""),
            isLiveVerified = true,
            description = cleanDescription,
            viewCount = obj.optInt("viewCount", 0).coerceAtLeast(0),
            topicCount = obj.optInt("topicCount", 0).coerceAtLeast(0),
            currentVersionNumber = obj.optInt("currentVersionNumber", obj.optInt("currentVersionNumberNullable", 0)).coerceAtLeast(0),
            ownerName = obj.optString("ownerName", "").ifBlank {
                obj.optString("ownerNameNullable", "").ifBlank { obj.optString("creatorName", "") }
            },
            referencedKernelUrls = referencedKernelUrls
        )
    }

    suspend fun fetchDatasetFiles(rawSlug: String, limit: Int = 6): List<String> = withContext(Dispatchers.IO) {
        val slug = normalizeSlug(rawSlug)
        if (!isSlugShape(slug)) return@withContext emptyList()
        val url = "https://www.kaggle.com/api/v1/datasets/list/$slug"
        val resp = try {
            executeGetDetailed(url)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Kaggle file list failed for '$slug'", t)
            return@withContext emptyList()
        }
        if (!resp.isSuccessful || resp.body.isNullOrBlank()) {
            Log.w(TAG, "Kaggle file list returned HTTP ${resp.statusCode} for '$slug'")
            return@withContext emptyList()
        }

        runCatching {
            val root = JSONObject(resp.body)
            val arr = root.optJSONArray("datasetFiles") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val f = arr.optJSONObject(i) ?: continue
                    val name = f.optString("name", "").ifBlank { f.optString("nameNullable", "") }.trim()
                    if (name.isNotBlank()) add(name)
                    if (size >= limit) break
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseDatasetList(body: String): List<KaggleLiveDataset> = runCatching {
        val arr = JSONArray(body)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ref = obj.optString("ref", "").trim()
                if (!isSlugShape(ref)) continue
                if (obj.optBoolean("isPrivate", false)) continue
                val title = obj.optString("title", "").ifBlank { obj.optString("titleNullable", ref) }
                val subtitle = obj.optString("subtitle", "").ifBlank { obj.optString("subtitleNullable", "") }
                val rawDescription = obj.optString("description", "").ifBlank { obj.optString("descriptionNullable", "") }
                val rawUrl = obj.optString("url", "").ifBlank { obj.optString("urlNullable", "") }
                val safeUrl = if (rawUrl.startsWith("https://www.kaggle.com/datasets/")) {
                    rawUrl
                } else {
                    "https://www.kaggle.com/datasets/$ref"
                }
                add(
                    KaggleLiveDataset(
                        ref = ref,
                        title = title,
                        subtitle = subtitle,
                        url = safeUrl,
                        voteCount = obj.optInt("voteCount", 0),
                        downloadCount = obj.optInt("downloadCount", 0),
                        kernelCount = obj.optInt("kernelCount", 0),
                        usabilityRating = obj.optDouble("usabilityRating", obj.optDouble("usabilityRatingNullable", 0.0)).toFloat().coerceIn(0f, 1f),
                        totalBytes = obj.optLong("totalBytes", obj.optLong("totalBytesNullable", 0L)).coerceAtLeast(0L),
                        licenseName = obj.optString("licenseName", obj.optString("licenseNameNullable", "")),
                        tags = parseTags(obj.optJSONArray("tags")),
                        lastUpdated = obj.optString("lastUpdated", ""),
                        isLiveVerified = true,
                        description = cleanDescriptionText(rawDescription),
                        viewCount = obj.optInt("viewCount", 0).coerceAtLeast(0),
                        topicCount = obj.optInt("topicCount", 0).coerceAtLeast(0),
                        currentVersionNumber = obj.optInt("currentVersionNumber", obj.optInt("currentVersionNumberNullable", 0)).coerceAtLeast(0),
                        ownerName = obj.optString("ownerName", "").ifBlank {
                            obj.optString("ownerNameNullable", "").ifBlank { obj.optString("creatorName", "") }
                        },
                        referencedKernelUrls = extractKernelUrlsFromDescription(rawDescription)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun parseKernelList(body: String): List<KaggleLiveKernel> = runCatching {
        val arr = JSONArray(body)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("isPrivate", false)) continue
                val ref = obj.optString("ref", "").trim()
                if (!isSlugShape(ref)) continue
                val title = obj.optString("title", "").ifBlank { obj.optString("titleNullable", ref) }.trim()
                val author = obj.optString("author", "").ifBlank { obj.optString("authorNullable", ref.substringBefore('/')) }.trim()
                val safeUrl = "https://www.kaggle.com/code/$ref"
                add(
                    KaggleLiveKernel(
                        ref = ref,
                        title = title,
                        author = author,
                        url = safeUrl,
                        totalVotes = obj.optInt("totalVotes", 0).coerceAtLeast(0),
                        language = obj.optString("language", "").ifBlank { obj.optString("languageNullable", "") }.trim(),
                        kernelType = obj.optString("kernelType", "").ifBlank { obj.optString("kernelTypeNullable", "") }.trim(),
                        lastRunTime = obj.optString("lastRunTime", "").trim(),
                        source = "kaggle_kernels_api"
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun parseTags(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val name = t.optString("name", t.optString("ref", "")).trim()
                if (name.isNotBlank()) add(name)
                if (size >= 8) break
            }
        }
    }

    private fun extractKernelUrlsFromDescription(description: String): List<String> {
        if (description.isBlank()) return emptyList()
        val found = LinkedHashSet<String>()
        kaggleUrlRegex.findAll(description).forEach { match ->
            val raw = match.value.trimEnd('.', ',', ';', ')', ']', '"', '\'')
            val lower = raw.lowercase(Locale.ROOT)
            val path = lower.removePrefix("https://www.kaggle.com/").removePrefix("https://kaggle.com/")
            val firstSegment = path.substringBefore('/')
            val normalized = when {
                firstSegment == "code" -> {
                    val rest = path.removePrefix("code/").trim('/')
                    val parts = rest.split('/').filter { it.isNotBlank() }
                    if (parts.size >= 2) "https://www.kaggle.com/code/${parts[0]}/${parts[1]}" else null
                }
                firstSegment in NON_KERNEL_SEGMENTS -> null
                else -> {
                    val parts = raw.substringAfter("kaggle.com/").trim('/').split('/').filter { it.isNotBlank() }
                    if (parts.size == 2 && !parts[0].equals("kaggle", ignoreCase = true)) {
                        "https://www.kaggle.com/${parts[0]}/${parts[1]}"
                    } else {
                        null
                    }
                }
            }
            if (!normalized.isNullOrBlank()) {
                found.add(normalized)
            }
        }
        return found.take(4)
    }

    private fun cleanDescriptionText(raw: String, maxChars: Int = 900): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("""\[(\d+)\]:\s*https?://\S+"""), "")
            .replace(Regex("""\[([^\]]+)\]\[\d+\]"""), "$1")
            .replace(Regex("""\[([^\]]+)\]\((https?://[^)]+)\)"""), "$1")
            .replace(Regex("""#{1,6}\s*"""), "")
            .replace(Regex("""[ \t]+"""), " ")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
            .take(maxChars)
    }

    private suspend fun executeGetDetailed(url: String): HttpApiResponse {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "AslenAndroid/2.0")
            .get()
            .build()
        val call = httpClient.newCall(request)
        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (cont.isActive) {
                            cont.resume(
                                HttpApiResponse(
                                    statusCode = resp.code,
                                    body = body.takeIf { it.isNotBlank() }
                                )
                            )
                        }
                    }
                }
            })
        }
    }

    fun close() {
        httpClient.dispatcher.cancelAll()
        httpClient.connectionPool.evictAll()
    }

    /**
     * Kaggle Datasets & Notebooks uyumlu gerçek gözlem dışa aktarım paketi (.zip).
     * Hiçbir sabit/uydurma referans veri seti eklemez; yalnızca gerçekten doğrulanmış kayıtları yazar.
     */
    fun exportKaggleZip(history: List<AnalysisResult>): File {
        val outFile = File(context.cacheDir, "aslen-kaggle-dataset-${System.currentTimeMillis()}.zip")
        val metadataJson = JSONObject()
            .put("title", "Aslen Personal Observation & CV Dataset")
            .put("id", "aslen-user/aslen-observations")
            .put("licenses", JSONArray().put(JSONObject().put("name", "CC0-1.0")))
            .put(
                "description",
                "Aslen Android uygulaması ile toplanmış cihaz-içi ML Kit etiketli görsel ve canlı Kaggle referanslı gözlem seti. " +
                    "İçerik: labels.csv, images/, aslen_starter_notebook.ipynb ve README.md."
            )
            .toString(2)

        val csvBuilder = StringBuilder()
        csvBuilder.appendLine("id,timestamp_ms,title,domain,kaggle_ref_slug,kaggle_live_verified,brightness,green_pct,yellow_brown_pct,myth_verdict,image_file")

        val referencedSlugs = history
            .mapNotNull { it.kaggleInsight?.slug?.takeIf { s -> isSlugShape(s) && !s.startsWith("kaggle/search") } }
            .distinct()
        val domains = history
            .map { it.kaggleInsight?.domain?.takeIf(String::isNotBlank) ?: "Genel" }
            .distinct()

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dataset-metadata.json"))
            zos.write(metadataJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            var imageCount = 0
            history.forEachIndexed { idx, item ->
                val imgEntryName = item.imagePath?.let { path ->
                    val f = File(path)
                    if (f.exists()) {
                        val entry = "images/obs_${idx + 1}.jpg"
                        zos.putNextEntry(ZipEntry(entry))
                        f.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                        imageCount += 1
                        entry
                    } else ""
                } ?: ""

                val insight = item.kaggleInsight
                csvBuilder.appendLine(
                    listOf(
                        csvEscape(item.id),
                        item.timestampMillis.toString(),
                        csvEscape(item.title),
                        csvEscape(insight?.domain ?: "Genel"),
                        csvEscape(insight?.slug.orEmpty()),
                        (insight?.isLiveVerified == true).toString(),
                        item.vision.brightnessScore.toString(),
                        item.vision.greenRatioPercent.toString(),
                        item.vision.yellowBrownRatioPercent.toString(),
                        csvEscape(item.mythCheck.verdict.name),
                        csvEscape(imgEntryName)
                    ).joinToString(",")
                )
            }

            zos.putNextEntry(ZipEntry("labels.csv"))
            zos.write(csvBuilder.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            val notebookJson = buildStarterNotebookJson(history, referencedSlugs, domains, imageCount)
            zos.putNextEntry(ZipEntry("aslen_starter_notebook.ipynb"))
            zos.write(notebookJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            val readmeMd = buildReadmeMarkdown(history, referencedSlugs, domains, imageCount)
            zos.putNextEntry(ZipEntry("README.md"))
            zos.write(readmeMd.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return outFile
    }

    private fun csvEscape(raw: String): String {
        val cleaned = raw.replace("\r", " ").replace("\n", " ")
        return "\"" + cleaned.replace("\"", "\"\"") + "\""
    }

    private fun buildStarterNotebookJson(
        history: List<AnalysisResult>,
        referencedSlugs: List<String>,
        domains: List<String>,
        imageCount: Int
    ): String {
        val primarySlug = referencedSlugs.firstOrNull().orEmpty()
        val slugListMarkdown = if (referencedSlugs.isEmpty()) {
            "- Kayıtlarda canlı doğrulanmış Kaggle slug'ı yok; [kaggle.com/datasets](https://www.kaggle.com/datasets) üzerinden konunuza uygun veri seti seçebilirsiniz."
        } else {
            referencedSlugs.joinToString("\n") { "- `$it` (https://www.kaggle.com/datasets/$it)" }
        }
        val domainSummary = if (domains.isEmpty()) "Henüz kayıt yok" else domains.joinToString(", ")

        val cells = JSONArray()
        cells.put(
            makeMarkdownCell(
                id = "aslen-overview",
                text = """
                    # Aslen — Personal Observation & CV Starter Notebook

                    Bu notebook **Aslen** Android uygulaması tarafından dışa aktarılan gözlemleri incelemek ve analiz sırasında canlı olarak bulunan Kaggle veri setleriyle birleştirmek için üretildi.

                    - **Toplam Gözlem:** `${history.size}`
                    - **Görsel Sayısı:** `$imageCount` (`images/obs_*.jpg`)
                    - **Alanlar:** $domainSummary

                    ## Kullanılan Canlı Kaggle Veri Setleri
                    $slugListMarkdown
                """.trimIndent()
            )
        )
        cells.put(
            makeCodeCell(
                id = "aslen-load",
                code = """
                    import pandas as pd
                    import matplotlib.pyplot as plt

                    df = pd.read_csv("labels.csv")
                    print("Gözlem sayısı:", len(df))
                    print(df[["id", "title", "domain", "kaggle_ref_slug", "kaggle_live_verified", "myth_verdict"]].head(15))
                """.trimIndent()
            )
        )
        cells.put(
            makeCodeCell(
                id = "aslen-cv-plot",
                code = """
                    fig, axes = plt.subplots(1, 2, figsize=(11, 4))
                    df["brightness"].plot(kind="hist", bins=10, ax=axes[0], title="Parlaklık Dağılımı")
                    df["domain"].value_counts().head(8).plot(kind="barh", ax=axes[1], title="En Sık Gözlem Alanları")
                    plt.tight_layout()
                    plt.show()
                """.trimIndent()
            )
        )
        if (primarySlug.isNotBlank()) {
            cells.put(
                makeCodeCell(
                    id = "aslen-kagglehub",
                    code = """
                        # !pip install -q kagglehub
                        import glob, kagglehub, pandas as pd

                        path = kagglehub.dataset_download("$primarySlug")
                        print("İndirilen klasör:", path)
                        csv_files = glob.glob(f"{path}/**/*.csv", recursive=True)
                        print("Bulunan CSV dosyaları:", csv_files[:10])
                        if csv_files:
                            ref_df = pd.read_csv(csv_files[0], nrows=20000, low_memory=False)
                            print("Shape:", ref_df.shape)
                            print(ref_df.head(5))
                    """.trimIndent()
                )
            )
        }

        val nb = JSONObject()
            .put("nbformat", 4)
            .put("nbformat_minor", 5)
            .put(
                "metadata",
                JSONObject()
                    .put("kernelspec", JSONObject().put("display_name", "Python 3").put("language", "python").put("name", "python3"))
                    .put("language_info", JSONObject().put("name", "python").put("version", "3.11"))
            )
            .put("cells", cells)
        return nb.toString(2)
    }

    private fun makeMarkdownCell(id: String, text: String): JSONObject = JSONObject()
        .put("cell_type", "markdown")
        .put("id", id)
        .put("metadata", JSONObject())
        .put("source", toNotebookSourceArray(text))

    private fun makeCodeCell(id: String, code: String): JSONObject = JSONObject()
        .put("cell_type", "code")
        .put("id", id)
        .put("execution_count", JSONObject.NULL)
        .put("metadata", JSONObject())
        .put("outputs", JSONArray())
        .put("source", toNotebookSourceArray(code))

    private fun toNotebookSourceArray(content: String): JSONArray {
        val lines = content.split("\n")
        val arr = JSONArray()
        lines.forEachIndexed { idx, line ->
            arr.put(if (idx < lines.lastIndex) "$line\n" else line)
        }
        return arr
    }

    private fun buildReadmeMarkdown(
        history: List<AnalysisResult>,
        referencedSlugs: List<String>,
        domains: List<String>,
        imageCount: Int
    ): String {
        val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).format(Date())
        val slugsBlock = if (referencedSlugs.isEmpty()) {
            "- Canlı doğrulanmış Kaggle slug'ı kayıtlarda yer almıyor."
        } else {
            referencedSlugs.joinToString("\n") { "- `$it` — https://www.kaggle.com/datasets/$it" }
        }
        val domainText = if (domains.isEmpty()) "Genel" else domains.joinToString(", ")
        return """
            # Aslen Personal Observation & CV Dataset

            > Dışa aktarım tarihi: `$exportedAt` · Gözlem: `${history.size}` · Görsel: `$imageCount` · Alanlar: $domainText

            Bu ZIP paketi **Aslen** Android uygulaması tarafından üretildi. Her gözlem için cihaz-içi ML Kit metrikleri, doğrulama kararı ve analiz sırasında canlı Kaggle API'sinden doğrulanan veri seti bağlantıları yer alır.

            ## Dosyalar
            - `dataset-metadata.json` — Kaggle metadata tanımı (CC0-1.0)
            - `labels.csv` — RFC-4180 kaçışlı tablo verisi
            - `images/obs_*.jpg` — Ekli gözlem fotoğrafları (varsa)
            - `aslen_starter_notebook.ipynb` — Hazır başlangıç Jupyter Notebook v4

            ## Canlı Doğrulanmış Referans Veri Setleri
            $slugsBlock
        """.trimIndent()
    }

    companion object {
        private const val TAG = "KaggleLiveEngine"
        private val whitespaceRegex = Regex("\\s+")
        private val slugRegex = Regex("^[a-zA-Z0-9_-]{2,64}/[a-zA-Z0-9._-]{2,128}$")
        private val searchCleanRegex = Regex("[^\\p{L}\\p{N}\\s-]+")
        private val kaggleUrlRegex = Regex("https://(?:www\\.)?kaggle\\.com/[A-Za-z0-9_./-]+")
        private val NON_KERNEL_SEGMENTS = setOf(
            "datasets", "competitions", "discussion", "discussions", "tags",
            "learn", "account", "docs", "organizations", "settings", "models", "c", "search"
        )

        fun normalizeSlug(raw: String): String = raw
            .trim()
            .removePrefix("https://www.kaggle.com/datasets/")
            .removePrefix("http://www.kaggle.com/datasets/")
            .removePrefix("https://kaggle.com/datasets/")
            .removePrefix("http://kaggle.com/datasets/")
            .removePrefix("kaggle.com/datasets/")
            .substringBefore('?')
            .trim('/')

        fun isSlugShape(raw: String): Boolean {
            val s = normalizeSlug(raw)
            return !s.startsWith("kaggle/", ignoreCase = true) && slugRegex.matches(s)
        }

        fun buildSearchUrl(query: String): String {
            val cleaned = cleanSearchTerm(query)
            val encoded = runCatching { URLEncoder.encode(cleaned, "UTF-8") }.getOrDefault("data+science")
            return "https://www.kaggle.com/datasets?search=$encoded"
        }

        fun buildKernelsSearchUrl(query: String): String {
            val cleaned = cleanSearchTerm(query)
            val encoded = runCatching { URLEncoder.encode(cleaned, "UTF-8") }.getOrDefault("data+science")
            return "https://www.kaggle.com/code?search=$encoded"
        }

        private fun cleanSearchTerm(query: String): String = query
            .replace("—", " ")
            .replace("·", " ")
            .replace(searchCleanRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim()
            .take(64)
            .ifBlank { "data science" }

        fun formatBytes(bytes: Long): String = when {
            bytes <= 0L -> ""
            bytes >= 1_073_741_824L -> String.format(Locale.US, "%.1f GB", bytes / 1_073_741_824.0)
            bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
            bytes >= 1_024L -> "${bytes / 1_024L} KB"
            else -> "$bytes B"
        }
    }
}
