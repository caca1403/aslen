package com.aslen.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.aslen.app.BuildConfig
import com.aslen.app.model.AppSettings
import com.aslen.app.model.GeminiApiErrorMapper
import com.aslen.app.model.GeminiApiKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Her yeni analiz konusu için Gemini REST API üzerinden 1:1 gerçekçi obsidian 3D stüdyo render
 * üretir ve cihazın `filesDir/topic_3d_cache/<sha256>.jpg` önbelleğinde (max 512px JPEG) saklar.
 *
 * - `offlineOnly == true`, API anahtarı yok veya ağ/API hatası durumunda null döner;
 *   arayüz otomatik olarak yerel 6 gerçekçi 3D render havuzuna düşer.
 * - API anahtarı hiçbir log, URL veya hata mesajına yazılmaz (`x-goog-api-key` başlığında taşınır).
 */
class Topic3DRenderEngine(context: Context) {

    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.filesDir, CACHE_DIR_NAME).apply { mkdirs() }
    private val inFlightTopics = ConcurrentHashMap<String, Boolean>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun getCachedRenderPath(topic: String): String? {
        val normalized = normalizeTopic(topic)
        if (normalized.isBlank()) return null
        val file = File(cacheDir, "${sha256Hex(normalized)}.jpg")
        return if (file.exists() && file.isFile && file.length() > MIN_VALID_CACHE_BYTES) {
            file.absolutePath
        } else {
            null
        }
    }

    suspend fun getOrGenerateRenderPath(
        topic: String,
        settings: AppSettings,
        buildConfigKey: String = BuildConfig.GEMINI_API_KEY
    ): String? = withContext(Dispatchers.IO) {
        val normalized = normalizeTopic(topic)
        if (normalized.isBlank()) return@withContext null

        val cacheKey = sha256Hex(normalized)
        val cacheFile = File(cacheDir, "$cacheKey.jpg")
        if (cacheFile.exists() && cacheFile.isFile && cacheFile.length() > MIN_VALID_CACHE_BYTES) {
            runCatching { cacheFile.setLastModified(System.currentTimeMillis()) }
            return@withContext cacheFile.absolutePath
        }

        if (settings.offlineOnly) return@withContext null
        // GeminiFlashClient ile aynı anahtar politikası: kayıtlı anahtar geçersiz/boşsa derleme
        // anahtarına düşülür; ikisi de kullanılabilir değilse hiç ağ isteği atılmaz.
        val apiKey = GeminiApiKey.resolve(settings.geminiApiKey, buildConfigKey).key
        if (apiKey.isEmpty()) return@withContext null

        if (inFlightTopics.putIfAbsent(cacheKey, true) != null) {
            return@withContext if (cacheFile.exists() && cacheFile.length() > MIN_VALID_CACHE_BYTES) {
                cacheFile.absolutePath
            } else {
                null
            }
        }

        try {
            val prompt = buildPrompt(normalized)
            val base64Image = requestGeminiFlashImage(prompt, apiKey)
                ?: requestImagenFallback(prompt, apiKey)
                ?: return@withContext null

            val savedPath = decodeScaleAndCacheJpeg(base64Image, cacheFile)
            if (savedPath != null) {
                evictOldCacheEntries()
            }
            savedPath
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            // Yalnızca istisna sınıfı loglanır; yanıt gövdesi veya anahtar asla yazılmaz.
            Log.w(TAG, "Topic 3D render failed (${t.javaClass.simpleName})")
            null
        } finally {
            inFlightTopics.remove(cacheKey)
        }
    }

    private suspend fun requestGeminiFlashImage(prompt: String, apiKey: String): String? {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$PRIMARY_IMAGE_MODEL:generateContent"

        val withImageConfig = buildGeminiImageBody(prompt, includeImageConfig = true)
        val primaryResp = postJson(url, withImageConfig, apiKey)
        if (primaryResp != null) {
            if (primaryResp.first in 200..299) {
                extractGeminiInlineImageBase64(primaryResp.second)?.let { return it }
            } else if (isAuthFailureResponse(primaryResp)) {
                // Geçersiz/eksik anahtar veya yetki reddi: Imagen denemesi de boşuna istek olurdu.
                throw TopicImageAuthException()
            } else if (primaryResp.first == 400 && primaryResp.second.contains("imageConfig", ignoreCase = true)) {
                val retryBody = buildGeminiImageBody(prompt, includeImageConfig = false)
                val retryResp = postJson(url, retryBody, apiKey)
                if (retryResp != null) {
                    if (retryResp.first in 200..299) {
                        extractGeminiInlineImageBase64(retryResp.second)?.let { return it }
                    } else if (isAuthFailureResponse(retryResp)) {
                        throw TopicImageAuthException()
                    }
                }
            } else {
                Log.d(TAG, "$PRIMARY_IMAGE_MODEL returned HTTP ${primaryResp.first}")
            }
        }
        return null
    }

    private fun isAuthFailureResponse(resp: Pair<Int, String>): Boolean {
        val (code, body) = resp
        return code == 401 || code == 403 || GeminiApiErrorMapper.isInvalidKeyResponse(code, body)
    }

    private class TopicImageAuthException : IllegalStateException("Gemini image request rejected (auth)")

    private suspend fun requestImagenFallback(prompt: String, apiKey: String): String? {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$FALLBACK_IMAGE_MODEL:predict"
        val body = buildJsonObject {
            put(
                "instances",
                buildJsonArray {
                    add(buildJsonObject { put("prompt", prompt) })
                }
            )
            put(
                "parameters",
                buildJsonObject {
                    put("sampleCount", 1)
                    put("aspectRatio", "1:1")
                    put("outputMimeType", "image/jpeg")
                }
            )
        }.toString()

        val resp = postJson(url, body, apiKey) ?: return null
        if (resp.first !in 200..299) {
            Log.d(TAG, "$FALLBACK_IMAGE_MODEL returned HTTP ${resp.first}")
            return null
        }
        return extractImagenBase64(resp.second)
    }

    private suspend fun postJson(url: String, jsonBody: String, apiKey: String): Pair<Int, String>? {
        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        val call = client.newCall(request)
        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) {
                        cont.resume(null)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val bodyText = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                        if (cont.isActive) {
                            cont.resume(res.code to bodyText)
                        }
                    }
                }
            })
        }
    }

    private fun decodeScaleAndCacheJpeg(base64Data: String, targetFile: File): String? {
        val cleanBase64 = base64Data.substringAfter("base64,", base64Data).trim()
        val rawBytes = runCatching { Base64.decode(cleanBase64, Base64.DEFAULT) }.getOrNull()
            ?: return null
        if (rawBytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        val maxOrig = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxOrig / (sample * 2) >= TARGET_SIZE_PX) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return null

        val squared = cropAndScaleSquare(decoded, TARGET_SIZE_PX)
        if (squared !== decoded) decoded.recycle()

        if (!cacheDir.exists()) cacheDir.mkdirs()
        val tmpFile = File(cacheDir, "${targetFile.name}.tmp")
        return try {
            FileOutputStream(tmpFile).use { fos ->
                squared.compress(Bitmap.CompressFormat.JPEG, CACHE_JPEG_QUALITY, fos)
                fos.flush()
            }
            if (tmpFile.length() <= MIN_VALID_CACHE_BYTES) {
                tmpFile.delete()
                return null
            }
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            targetFile.absolutePath
        } catch (t: Throwable) {
            tmpFile.delete()
            Log.w(TAG, "Failed writing 3D cache file (${t.javaClass.simpleName})")
            null
        } finally {
            squared.recycle()
        }
    }

    private fun cropAndScaleSquare(src: Bitmap, sizePx: Int): Bitmap {
        val w = src.width
        val h = src.height
        val side = minOf(w, h)
        val x = (w - side) / 2
        val y = (h - side) / 2
        val cropped = if (w != h) Bitmap.createBitmap(src, x, y, side, side) else src
        val scaled = if (cropped.width != sizePx || cropped.height != sizePx) {
            Bitmap.createScaledBitmap(cropped, sizePx, sizePx, true)
        } else {
            cropped
        }
        if (cropped !== src && cropped !== scaled) cropped.recycle()
        return scaled
    }

    private fun evictOldCacheEntries() {
        runCatching {
            val files = cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".jpg") } ?: return
            if (files.size <= MAX_CACHE_FILES) return
            files.sortedBy { it.lastModified() }
                .take(files.size - MAX_CACHE_FILES)
                .forEach { it.delete() }
        }
    }

    fun close() {
        runCatching { client.dispatcher.executorService.shutdown() }
    }

    companion object {
        private const val TAG = "Topic3DRenderEngine"
        private const val CACHE_DIR_NAME = "topic_3d_cache"
        private const val PRIMARY_IMAGE_MODEL = "gemini-2.5-flash-image"
        private const val FALLBACK_IMAGE_MODEL = "imagen-3.0-generate-002"
        private const val TARGET_SIZE_PX = 512
        private const val CACHE_JPEG_QUALITY = 85
        private const val MAX_CACHE_FILES = 40
        private const val MIN_VALID_CACHE_BYTES = 512L
        private const val MAX_TOPIC_LENGTH = 96

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }
        private val trLocale = Locale("tr", "TR")

        fun normalizeTopic(raw: String): String {
            val unwrapped = if (raw.contains("Devam sorusu:", ignoreCase = true)) {
                raw.substringAfter("Devam sorusu:").trim()
            } else {
                raw
            }
            return unwrapped
                .replace(Regex("[\\r\\n\\t]+"), " ")
                .replace(Regex("[\"'`]+"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
                .lowercase(trLocale)
                .take(MAX_TOPIC_LENGTH)
                .trim()
        }

        fun sha256Hex(normalizedTopic: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(normalizedTopic.toByteArray(Charsets.UTF_8))
            return buildString(digest.size * 2) {
                for (b in digest) {
                    val v = b.toInt() and 0xFF
                    append(HEX_CHARS[v ushr 4])
                    append(HEX_CHARS[v and 0x0F])
                }
            }
        }

        fun buildPrompt(topic: String): String {
            val clean = normalizeTopic(topic).ifBlank { "optical science prism" }
            return "Photorealistic 3D studio product render of $clean, isolated on pure matte obsidian black background (#08090C), subtle rim lighting, luxury dark editorial photography, zero text, zero labels, zero cartoon or emoji look."
        }

        fun buildGeminiImageBody(prompt: String, includeImageConfig: Boolean): String {
            val payload = buildJsonObject {
                put(
                    "contents",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("role", "user")
                                put(
                                    "parts",
                                    buildJsonArray {
                                        add(buildJsonObject { put("text", prompt) })
                                    }
                                )
                            }
                        )
                    }
                )
                put(
                    "generationConfig",
                    buildJsonObject {
                        put(
                            "responseModalities",
                            buildJsonArray {
                                add("TEXT")
                                add("IMAGE")
                            }
                        )
                        if (includeImageConfig) {
                            put(
                                "imageConfig",
                                buildJsonObject {
                                    put("aspectRatio", "1:1")
                                }
                            )
                        }
                    }
                )
            }
            return payload.toString()
        }

        fun extractGeminiInlineImageBase64(responseBody: String): String? = runCatching {
            val root = jsonParser.parseToJsonElement(responseBody).jsonObject
            val candidates = root["candidates"]?.jsonArray ?: return@runCatching null
            for (cand in candidates) {
                val parts = cand.jsonObject["content"]?.jsonObject?.get("parts")?.jsonArray ?: continue
                for (part in parts) {
                    val obj = part.jsonObject
                    val inlineObj: JsonObject? = obj["inlineData"]?.jsonObject
                        ?: obj["inline_data"]?.jsonObject
                    val data = inlineObj?.get("data")?.jsonPrimitive?.content?.trim()
                    if (!data.isNullOrBlank()) {
                        return@runCatching data
                    }
                }
            }
            null
        }.getOrNull()

        fun extractImagenBase64(responseBody: String): String? = runCatching {
            val root = jsonParser.parseToJsonElement(responseBody).jsonObject
            val predictions = root["predictions"]?.jsonArray ?: return@runCatching null
            val first = predictions.firstOrNull()?.jsonObject ?: return@runCatching null
            first["bytesBase64Encoded"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotBlank() }
        }.getOrNull()

        fun resolveLocalFallbackAssetKey(topic: String, domain: String = ""): String {
            val q = "$topic $domain".lowercase(trLocale)
            return when {
                listOf("süt", "sut", "milk", "laktoz", "uyku", "sleep", "melatonin", "triptofan", "vitamin").any { it in q } -> "modelMilkSleep"
                listOf("kahve", "espresso", "kafein", "coffee", "latte", "kavurma").any { it in q } -> "modelEspresso"
                listOf("zeytin", "olive", "yağ", "yag", "oil", "sıkım", "polifenol").any { it in q } -> "modelOliveOil"
                listOf("güneş mutfa", "gunes mutfa", "solar", "monstera", "yaprak", "bitki", "botanik", "leaf", "plant", "klorofil", "çiçek", "cicek").any { it in q } -> "modelSolarLeaf"
                listOf("kamera", "lens", "optik", "ışık", "isik", "fotoğraf", "ayna", "lazer", "teleskop").any { it in q } -> "modelCamera"
                else -> "modelDataPrism"
            }
        }

        private const val HEX_CHARS = "0123456789abcdef"
    }
}
