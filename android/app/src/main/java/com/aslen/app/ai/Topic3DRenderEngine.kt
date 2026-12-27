package com.aslen.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.aslen.app.model.AppSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Her analiz konusu için serbest lisanslı bir konu fotoğrafını Wikimedia Commons'tan (bulunamazsa
 * Türkçe Wikipedia sayfa görselinden) bulur; ortadan kare kırpıp 512 px JPEG olarak cihazda
 * `filesDir/topic_3d_cache/<sha256>.jpg` yoluna kaydeder.
 *
 * - Arama için konu cümlesinden Türkçe/İngilizce dolgu kelimeleri atılıp anahtar kelimeler çıkarılır.
 * - Aday görseller basit kelime torbası (word bagging) puanıyla sıralanır; küçük, logolu, SVG veya
 *   aşırı en-boy oranlı görseller elenir.
 * - Kaynak sayfa, lisans ve görsel bağlantısı aynı klasördeki `<sha256>.credit.txt` yan dosyasına yazılır.
 * - `offlineOnly == true`, internet yoksa veya uygun görsel bulunamazsa null döner; arayüz mevcut
 *   yerel stüdyo görsellerine düşer. Görsel üretme modeli çağrılmaz.
 */
class Topic3DRenderEngine(context: Context) {

    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.filesDir, CACHE_DIR_NAME).apply { mkdirs() }
    private val inFlightTopics = ConcurrentHashMap<String, Boolean>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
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
        settings: AppSettings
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
        if (inFlightTopics.putIfAbsent(cacheKey, true) != null) {
            return@withContext if (cacheFile.exists() && cacheFile.length() > MIN_VALID_CACHE_BYTES) {
                cacheFile.absolutePath
            } else {
                null
            }
        }

        try {
            val savedPath = fetchBestWebPhoto(normalized, cacheFile)
            if (savedPath != null) {
                evictOldCacheEntries()
            }
            savedPath
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Topic photo fetch failed (${t.javaClass.simpleName})")
            null
        } finally {
            inFlightTopics.remove(cacheKey)
        }
    }

    /** Önce Wikimedia Commons, olmazsa Türkçe Wikipedia (arama + doğrudan başlık) denenir. */
    private fun fetchBestWebPhoto(normalizedTopic: String, cacheFile: File): String? {
        val keywords = extractKeywords(normalizedTopic)
        if (keywords.isEmpty()) return null
        val queries = buildKeywordQueries(keywords)
        var commonsFailures = 0
        for (query in queries) {
            val body = runCatching { fetchCommonsBody(buildCommonsSearchUrl(query)) }.getOrNull()
            if (body == null) {
                // Arama arka ucu üst üste yoğun/hatalıysa Commons'ta ısrar etmeden Wikipedia'ya geç.
                commonsFailures++
                if (commonsFailures >= 2) break
                continue
            }
            val commonsCandidates = runCatching { rankCommonsCandidates(body, keywords) }.getOrDefault(emptyList())
            downloadFirstUsable(commonsCandidates, cacheFile)?.let { return it }
        }
        for (query in queries) {
            val wikiCandidates = runCatching {
                val body = httpGetText(buildWikipediaSearchUrl(query)) ?: return@runCatching emptyList()
                rankWikipediaCandidates(body, keywords)
            }.getOrDefault(emptyList())
            downloadFirstUsable(wikiCandidates, cacheFile)?.let { return it }
        }
        // Arama motoru yoğunsa doğrudan sayfa başlığıyla dene (CirrusSearch'e ihtiyaç duymaz).
        val titleCandidates = buildWikipediaTitleCandidates(keywords)
        if (titleCandidates.isNotEmpty()) {
            val lookupCandidates = runCatching {
                val body = httpGetText(buildWikipediaTitleLookupUrl(titleCandidates)) ?: return@runCatching emptyList()
                rankWikipediaCandidates(body, keywords)
            }.getOrDefault(emptyList())
            downloadFirstUsable(lookupCandidates, cacheFile)?.let { return it }
        }
        return null
    }

    /** Commons arama arka ucu ara sıra "cirrussearch-too-busy" döner; kısa bir aradan sonra bir kez tekrar dener. */
    private fun fetchCommonsBody(url: String): String? {
        var body = httpGetText(url) ?: return null
        if (body.contains("cirrussearch-too-busy-error")) {
            Thread.sleep(650)
            body = httpGetText(url) ?: return null
        }
        return if (body.contains("cirrussearch-too-busy-error")) null else body
    }

    private fun downloadFirstUsable(candidates: List<TopicPhotoCandidate>, cacheFile: File): String? {
        for (candidate in candidates.take(MAX_DOWNLOADS_PER_QUERY)) {
            if (!isAllowedImageUrl(candidate.imageUrl)) continue
            val bytes = httpGetBytes(candidate.imageUrl) ?: continue
            val saved = decodeScaleAndCacheJpeg(bytes, cacheFile) ?: continue
            writeCreditSidecar(cacheFile, candidate)
            return saved
        }
        return null
    }

    private fun httpGetText(url: String): String? {
        val bytes = httpGetBytes(url, MAX_API_BYTES) ?: return null
        return runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull()
    }

    private fun httpGetBytes(url: String, maxBytes: Int = MAX_IMAGE_BYTES): ByteArray? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "*/*")
            .get()
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body ?: return@use null
                val declared = body.contentLength()
                if (declared > maxBytes) return@use null
                val input = body.byteStream()
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) return@use null
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    private fun decodeScaleAndCacheJpeg(rawBytes: ByteArray, targetFile: File): String? {
        if (rawBytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        if (bounds.outWidth < MIN_SOURCE_SIDE_PX || bounds.outHeight < MIN_SOURCE_SIDE_PX) return null
        if (bounds.outWidth.toLong() * bounds.outHeight.toLong() > MAX_SOURCE_PIXELS) return null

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
            Log.w(TAG, "Failed writing topic photo cache file (${t.javaClass.simpleName})")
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

    private fun writeCreditSidecar(cacheFile: File, candidate: TopicPhotoCandidate) {
        runCatching {
            val sidecar = File(cacheDir, "${cacheFile.nameWithoutExtension}.credit.txt")
            val text = buildString {
                appendLine("title: ${candidate.title.take(200)}")
                appendLine("source: ${candidate.sourcePage.take(300)}")
                appendLine("license: ${candidate.license.ifBlank { "belirtilmedi" }}")
                appendLine("image: ${candidate.imageUrl.take(300)}")
                append("provider: ${if (candidate.imageUrl.contains("wikimedia.org")) "Wikimedia Commons" else "Wikipedia"}")
            }
            sidecar.writeText(text, Charsets.UTF_8)
        }
    }

    private fun evictOldCacheEntries() {
        runCatching {
            val files = cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".jpg") } ?: return
            if (files.size <= MAX_CACHE_FILES) return
            val removed = files.sortedBy { it.lastModified() }.take(files.size - MAX_CACHE_FILES)
            removed.forEach { old ->
                old.delete()
                File(cacheDir, "${old.nameWithoutExtension}.credit.txt").delete()
            }
        }
    }

    fun close() {
        runCatching { client.dispatcher.executorService.shutdown() }
    }

    companion object {
        private const val TAG = "Topic3DRenderEngine"
        private const val CACHE_DIR_NAME = "topic_3d_cache"
        private const val TARGET_SIZE_PX = 512
        private const val CACHE_JPEG_QUALITY = 85
        private const val MAX_CACHE_FILES = 40
        private const val MIN_VALID_CACHE_BYTES = 512L
        private const val MIN_SOURCE_SIDE_PX = 200
        private const val MAX_SOURCE_PIXELS = 48_000_000L
        private const val MAX_API_BYTES = 1_500_000
        private const val MAX_IMAGE_BYTES = 9_000_000
        private const val MAX_DOWNLOADS_PER_QUERY = 3
        private const val MAX_TOPIC_LENGTH = 96
        private const val USER_AGENT = "AslenAndroidApp/2.3.8 (https://github.com/caca1403/aslen)"

        private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }
        private val trLocale = Locale("tr", "TR")
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val TOKEN_REGEX = Regex("[a-z0-9]+")
        private val WORD_REGEX = Regex("[\\p{L}0-9]+")
        private val ALLOWED_MIME = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
        private val BAD_IMAGE_WORDS = listOf(
            "logo", "icon", "flag", "coat of arms", "emblem", "seal", "map", "diagram", "chart",
            "graph", "screenshot", "poster", "cover", "banner", "symbol", "bayrak", "harita", "amblem"
        )
        private val STOPWORDS = setOf(
            // Türkçe soru ve dolgu kelimeleri
            "nasil", "neden", "nedir", "hangi", "hangisi", "neler", "nelerdir", "kim", "nerede", "ne",
            "kadar", "icin", "ile", "bir", "bu", "su", "o", "mi", "mu", "ise", "ve", "veya", "ama",
            "fakat", "ancak", "cok", "daha", "en", "az", "gibi", "olarak", "olan", "olur", "olabilir",
            "yapilir", "edilir", "kullanilmali", "kullanilir", "gerekir", "sonra", "once", "gore",
            "veri", "verisi", "veriler", "seti", "setin", "setinin", "dataset", "model", "analiz",
            "tespiti", "tespit", "ayirt", "edilir", "edilen", "yontemi", "yontem", "icin", "hakkinda",
            // İngilizce dolgu kelimeleri
            "the", "and", "for", "with", "from", "how", "what", "why", "which", "when", "where",
            "does", "can", "are", "is", "of", "in", "on", "to", "a", "an", "or", "vs", "versus",
            "about", "into", "using", "use", "used", "dataset", "data", "model"
        )

        data class TopicPhotoCandidate(
            val imageUrl: String,
            val title: String,
            val description: String = "",
            val license: String = "",
            val sourcePage: String = "",
            val mime: String = "",
            val width: Int = 0,
            val height: Int = 0,
            val score: Int = 0
        )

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

        /** Türkçe harfleri ASCII karşılığına indirger; kelime torbası karşılaştırması için. */
        fun foldTurkish(text: String): String = buildString {
            for (raw in text.lowercase(trLocale)) {
                append(
                    when (raw) {
                        'ı', 'î' -> 'i'
                        'ş' -> 's'
                        'ç' -> 'c'
                        'ğ' -> 'g'
                        'ü' -> 'u'
                        'ö' -> 'o'
                        'â' -> 'a'
                        else -> raw
                    }
                )
            }
        }

        /** Konu cümlesinden dolgu kelimeleri atıp en fazla [max] anahtar kelime çıkarır (özgün Türkçe yazımı korur). */
        fun extractKeywords(topic: String, max: Int = 8): List<String> {
            val clean = normalizeTopic(topic)
            val seen = LinkedHashSet<String>()
            val out = ArrayList<String>()
            for (token in WORD_REGEX.findAll(clean).map { it.value }) {
                if (token.length < 3) continue
                if (token.all { it.isDigit() }) continue
                val folded = foldTurkish(token)
                if (folded in STOPWORDS) continue
                if (seen.add(folded)) {
                    out.add(token)
                    if (out.size >= max) break
                }
            }
            return out
        }

        /** Anahtar kelimelerden kısa arama sorguları üretir (uzun cümleler Wikimedia'da boş dönebilir). */
        fun buildKeywordQueries(keywords: List<String>): List<String> {
            if (keywords.isEmpty()) return emptyList()
            return listOf(keywords.take(3), keywords.take(2), keywords.take(1))
                .map { it.joinToString(" ") }
                .filter { it.isNotBlank() }
                .distinct()
        }

        /** Wikipedia'da doğrudan aranacak sayfa başlığı adayları (ilk harf büyük, gerisi küçük). */
        fun buildWikipediaTitleCandidates(keywords: List<String>): List<String> {
            if (keywords.isEmpty()) return emptyList()
            fun titleCase(raw: String): String =
                raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(trLocale) else it.toString() }
            val out = LinkedHashSet<String>()
            for (phrase in listOf(keywords.take(3), keywords.take(2), keywords.take(1))) {
                if (phrase.isNotEmpty()) out.add(titleCase(phrase.joinToString(" ")))
            }
            keywords.take(4).forEach { out.add(titleCase(it)) }
            return out.take(6).toList()
        }

        fun buildCommonsSearchUrl(query: String): String {
            val encoded = URLEncoder.encode("$query filetype:bitmap", "UTF-8")
            return "https://commons.wikimedia.org/w/api.php?action=query&format=json&formatversion=2" +
                "&generator=search&gsrnamespace=6&gsrsearch=$encoded&gsrlimit=12" +
                "&prop=imageinfo&iiprop=url%7Csize%7Cmime%7Cextmetadata&iiurlwidth=800&utf8=1"
        }

        fun buildWikipediaSearchUrl(query: String, lang: String = "tr"): String {
            val encoded = URLEncoder.encode(query, "UTF-8")
            return "https://$lang.wikipedia.org/w/api.php?action=query&format=json&formatversion=2" +
                "&generator=search&gsrsearch=$encoded&gsrlimit=6&redirects=1" +
                "&prop=pageimages%7Cdescription&piprop=thumbnail%7Cname&pithumbsize=800&utf8=1"
        }

        fun buildWikipediaTitleLookupUrl(titles: List<String>, lang: String = "tr"): String {
            val encoded = URLEncoder.encode(titles.joinToString("|"), "UTF-8")
            return "https://$lang.wikipedia.org/w/api.php?action=query&format=json&formatversion=2" +
                "&titles=$encoded&redirects=1" +
                "&prop=pageimages%7Cdescription&piprop=thumbnail%7Cname&pithumbsize=800&utf8=1"
        }

        private fun cleanMeta(meta: Map<String, kotlinx.serialization.json.JsonElement>?, key: String): String {
            val raw = meta?.get(key)?.jsonObject?.get("value")?.jsonPrimitive?.content.orEmpty()
            return raw.replace(HTML_TAG_REGEX, " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&nbsp;", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun parseCommonsCandidates(responseBody: String): List<TopicPhotoCandidate> = runCatching {
            val root = jsonParser.parseToJsonElement(responseBody).jsonObject
            val pages = root["query"]?.jsonObject?.get("pages")?.jsonArray ?: return@runCatching emptyList()
            pages.mapNotNull { el ->
                val page = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                val title = page["title"]?.jsonPrimitive?.content.orEmpty().removePrefix("File:")
                val info = page["imageinfo"]?.jsonArray?.firstOrNull()?.let { runCatching { it.jsonObject }.getOrNull() }
                    ?: return@mapNotNull null
                val thumb = info["thumburl"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                    ?: info["url"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val meta = info["extmetadata"]?.let { runCatching { it.jsonObject }.getOrNull() }
                TopicPhotoCandidate(
                    imageUrl = thumb,
                    title = title,
                    description = cleanMeta(meta, "ImageDescription"),
                    license = cleanMeta(meta, "LicenseShortName"),
                    sourcePage = info["descriptionurl"]?.jsonPrimitive?.content.orEmpty(),
                    mime = info["mime"]?.jsonPrimitive?.content.orEmpty().lowercase(Locale.ROOT),
                    width = info["width"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
                    height = info["height"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                )
            }
        }.getOrDefault(emptyList())

        fun parseWikipediaCandidates(responseBody: String): List<TopicPhotoCandidate> = runCatching {
            val root = jsonParser.parseToJsonElement(responseBody).jsonObject
            val pages = root["query"]?.jsonObject?.get("pages")?.jsonArray ?: return@runCatching emptyList()
            pages.mapNotNull { el ->
                val page = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                val source = page["thumbnail"]?.jsonObject?.get("source")?.jsonPrimitive?.content
                    ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                TopicPhotoCandidate(
                    imageUrl = source,
                    title = page["title"]?.jsonPrimitive?.content.orEmpty(),
                    description = page["description"]?.jsonPrimitive?.content.orEmpty(),
                    sourcePage = "https://tr.wikipedia.org/wiki/" +
                        URLEncoder.encode(page["title"]?.jsonPrimitive?.content.orEmpty().replace(' ', '_'), "UTF-8"),
                    mime = "",
                    license = "Wikipedia sayfa görseli"
                )
            }
        }.getOrDefault(emptyList())

        private fun bagOfWordsScore(candidate: TopicPhotoCandidate, keywords: List<String>): Int {
            val text = foldTurkish("${candidate.title} ${candidate.description}")
            val tokens = TOKEN_REGEX.findAll(text).map { it.value }.toSet()
            if (tokens.isEmpty() || keywords.isEmpty()) return 0
            val foldedKeywords = keywords.map { foldTurkish(it) }
            var score = 0
            foldedKeywords.forEachIndexed { idx, kw ->
                val weight = maxOf(1, foldedKeywords.size - idx)
                val exact = kw in tokens
                val stem = !exact && kw.length >= 4 && tokens.any { tok ->
                    tok.length >= 4 && (tok.startsWith(kw.take(5)) || kw.startsWith(tok.take(5)))
                }
                if (exact) score += weight * 2 else if (stem) score += weight
            }
            // İlk iki anahtar kelimeden biri başlıkta geçiyorsa konu çekirdeği eşleşmiş sayılır.
            val titleTokens = TOKEN_REGEX.findAll(foldTurkish(candidate.title)).map { it.value }.toSet()
            if (foldedKeywords.take(2).any { kw -> titleTokens.any { it == kw || (kw.length >= 4 && it.length >= 4 && (it.startsWith(kw.take(5)) || kw.startsWith(it.take(5)))) } }) {
                score += 3
            }
            return score
        }

        private fun isBadImageTitle(title: String): Boolean {
            val folded = foldTurkish(title)
            return BAD_IMAGE_WORDS.any { word -> folded.contains(word) }
        }

        private fun isUsableCommonsCandidate(candidate: TopicPhotoCandidate): Boolean {
            if (candidate.imageUrl.isBlank()) return false
            if (candidate.mime.isNotBlank() && candidate.mime !in ALLOWED_MIME) return false
            if (candidate.width > 0 && candidate.height > 0) {
                if (minOf(candidate.width, candidate.height) < MIN_SOURCE_SIDE_PX) return false
                val ratio = candidate.width.toFloat() / candidate.height.toFloat()
                if (ratio < 0.45f || ratio > 2.2f) return false
            }
            if (isBadImageTitle(candidate.title)) return false
            return true
        }

        /** Commons adaylarını filtreleyip kelime torbası puanına göre yüksekten düşüğe sıralar. */
        fun rankCommonsCandidates(responseBody: String, keywords: List<String>): List<TopicPhotoCandidate> {
            return parseCommonsCandidates(responseBody)
                .filter { isUsableCommonsCandidate(it) }
                .map { it.copy(score = bagOfWordsScore(it, keywords)) }
                .filter { it.score > 0 }
                .sortedByDescending { it.score }
        }

        /** Wikipedia sayfa görsellerini puanlayıp sıralar. */
        fun rankWikipediaCandidates(responseBody: String, keywords: List<String>): List<TopicPhotoCandidate> {
            return parseWikipediaCandidates(responseBody)
                .filter { !isBadImageTitle(it.title) }
                .map { it.copy(score = bagOfWordsScore(it, keywords)) }
                .filter { it.score > 0 }
                .sortedByDescending { it.score }
        }

        fun isAllowedImageUrl(url: String): Boolean {
            if (!url.startsWith("https://", ignoreCase = true)) return false
            val host = runCatching { URI(url).host }.getOrNull()?.lowercase(Locale.ROOT) ?: return false
            return host == "wikimedia.org" || host.endsWith(".wikimedia.org") ||
                host == "wikipedia.org" || host.endsWith(".wikipedia.org")
        }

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
