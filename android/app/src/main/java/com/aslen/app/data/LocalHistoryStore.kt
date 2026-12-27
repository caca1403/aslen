package com.aslen.app.data

import android.content.Context
import android.graphics.Bitmap
import android.util.AtomicFile
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.AnalysisTextSanitizer
import com.aslen.app.model.AppSettings
import com.aslen.app.model.GeminiApiKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

class LocalHistoryStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    private val ioLock = Any()
    private val historyFile = File(context.filesDir, "aslen_history.json")
    private val settingsFile = File(context.filesDir, "aslen_settings.json")
    private val imagesDir = File(context.filesDir, "obs_images").apply { mkdirs() }
    private val metaPrefs by lazy {
        context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun hasSeededExamples(): Boolean = metaPrefs.getBoolean(KEY_HAS_SEEDED_EXAMPLES, false)

    fun markSeededExamples() {
        metaPrefs.edit().putBoolean(KEY_HAS_SEEDED_EXAMPLES, true).apply()
    }

    fun loadHistory(): List<AnalysisResult> = synchronized(ioLock) {
        return loadHistoryOrNullLocked() ?: emptyList()
    }

    fun seedInitialHistory(items: List<AnalysisResult>): List<AnalysisResult> = synchronized(ioLock) {
        val existing = loadHistoryOrNullLocked()
            ?: error("Mevcut geçmiş okunamadığı için örnek kayıtlar eklenemedi.")
        if (existing.isNotEmpty()) return existing
        val updated = items.take(MAX_HISTORY_ITEMS)
        writeAtomicText(historyFile, json.encodeToString(updated))
        updated
    }

    fun clearHistory(): List<AnalysisResult> = synchronized(ioLock) {
        val existing = loadHistoryOrNullLocked().orEmpty()
        writeAtomicText(historyFile, json.encodeToString(emptyList<AnalysisResult>()))
        existing.forEach { deleteImageSafe(it.imagePath) }
        emptyList()
    }

    fun saveObservation(item: AnalysisResult): List<AnalysisResult> = synchronized(ioLock) {
        val existing = loadHistoryOrNullLocked()
            ?: error("Mevcut geçmiş okunamadığı için üzerine yazılmadı.")
        val combined = listOf(item) + existing.filterNot { it.id == item.id }
        val updated = combined.take(MAX_HISTORY_ITEMS)
        val evicted = combined.drop(MAX_HISTORY_ITEMS)
        writeAtomicText(historyFile, json.encodeToString(updated))
        evicted.forEach { deleteImageSafe(it.imagePath) }
        updated
    }

    fun deleteObservation(id: String): List<AnalysisResult> = synchronized(ioLock) {
        val existing = loadHistoryOrNullLocked()
            ?: error("Mevcut geçmiş okunamadığı için silme yapılmadı.")
        val removed = existing.filter { it.id == id }
        val updated = existing.filterNot { it.id == id }
        writeAtomicText(historyFile, json.encodeToString(updated))
        removed.forEach { deleteImageSafe(it.imagePath) }
        updated
    }

    fun saveThumbnail(bitmap: Bitmap, id: String): String? = runCatching {
        if (!imagesDir.exists()) imagesDir.mkdirs()
        val out = File(imagesDir, "obs_$id.jpg")
        val tmp = File(imagesDir, "obs_$id.jpg.tmp")
        try {
            FileOutputStream(tmp).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                fos.flush()
            }
            if (!tmp.renameTo(out)) {
                tmp.copyTo(out, overwrite = true)
                tmp.delete()
            }
            out.absolutePath
        } catch (t: Throwable) {
            tmp.delete()
            throw t
        }
    }.getOrNull()

    fun loadSettings(): AppSettings = synchronized(ioLock) {
        if (!settingsFile.exists()) return AppSettings()
        val loaded = runCatching {
            json.decodeFromString<AppSettings>(AtomicFile(settingsFile).readFully().toString(Charsets.UTF_8))
        }.getOrElse {
            runCatching {
                json.decodeFromString<AppSettings>(settingsFile.readText(Charsets.UTF_8))
            }.getOrDefault(AppSettings())
        }
        // Trim + eski sürümlerden kalan bozuk/placeholder anahtarı temizle (ör. "AIza...", kısa değer).
        val migrated = GeminiApiKey.sanitizeSettings(loaded).let { it.copy(kaggleApiToken = normalizeKaggleToken(it.kaggleApiToken)) }
        if (migrated != loaded) {
            runCatching { writeAtomicText(settingsFile, json.encodeToString(migrated)) }
        }
        migrated
    }

    fun saveSettings(settings: AppSettings) = synchronized(ioLock) {
        writeAtomicText(settingsFile, json.encodeToString(GeminiApiKey.sanitizeSettings(settings).let { it.copy(kaggleApiToken = normalizeKaggleToken(it.kaggleApiToken)) }))
    }

    /** Kaggle API token'ı (KGAT_... bearer) veya "kullanici:anahtar" biçimindeki eski anahtarı temizler. */
    private fun normalizeKaggleToken(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.length < 12 || trimmed.contains("...") || trimmed.contains(' ')) "" else trimmed
    }

    fun cleanupTempCache() {
        runCatching {
            val cache = context.cacheDir ?: return
            val cutoff = System.currentTimeMillis() - TEMP_CACHE_MAX_AGE_MS
            cache.listFiles()?.forEach { file ->
                val name = file.name
                val isTemp = name.startsWith("aslen_cam_") ||
                    name.startsWith("aslen_cmp_") ||
                    name.startsWith("aslen_pick_") ||
                    name.startsWith("aslen-poster-") ||
                    name.startsWith("aslen-kaggle-dataset-") ||
                    name.startsWith("aslen_tts.mp3") ||
                    name.startsWith("aslen_tts.ogg")
                if (isTemp && file.lastModified() < cutoff) {
                    file.delete()
                }
            }
        }
    }

    private fun loadHistoryOrNullLocked(): List<AnalysisResult>? {
        if (!historyFile.exists()) return emptyList()
        val raw = runCatching {
            json.decodeFromString<List<AnalysisResult>>(AtomicFile(historyFile).readFully().toString(Charsets.UTF_8))
        }.getOrElse {
            runCatching {
                json.decodeFromString<List<AnalysisResult>>(historyFile.readText(Charsets.UTF_8))
            }.getOrNull()
        }
        // Eski sürümlerde kaydedilmiş ham HTTP/JSON hata metinlerini kullanıcıya göstermeden önce temizle.
        return raw?.let { AnalysisTextSanitizer.sanitizeResults(it) }
    }

    private fun writeAtomicText(target: File, text: String) {
        val atomic = AtomicFile(target)
        var fos: FileOutputStream? = null
        try {
            fos = atomic.startWrite()
            fos.write(text.toByteArray(Charsets.UTF_8))
            fos.flush()
            atomic.finishWrite(fos)
        } catch (t: Throwable) {
            if (fos != null) atomic.failWrite(fos)
            throw t
        }
    }

    private fun deleteImageSafe(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val f = File(path)
            if (f.canonicalPath.startsWith(imagesDir.canonicalPath) && f.exists()) {
                f.delete()
            }
        }
    }

    companion object {
        private const val MAX_HISTORY_ITEMS = 60
        private const val TEMP_CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1000L
        private const val META_PREFS_NAME = "aslen_store_meta"
        private const val KEY_HAS_SEEDED_EXAMPLES = "has_seeded_examples_v1"
    }
}
