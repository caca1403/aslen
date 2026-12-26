package com.aslen.app.data

import android.content.Context
import android.graphics.Bitmap
import com.aslen.app.model.AnalysisResult
import com.aslen.app.model.AppSettings
import com.aslen.app.model.normalizeGeminiModel
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

class LocalHistoryStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    private val historyFile = File(context.filesDir, "aslen_history.json")
    private val settingsFile = File(context.filesDir, "aslen_settings.json")
    private val imagesDir = File(context.filesDir, "obs_images").apply { mkdirs() }

    fun loadHistory(): List<AnalysisResult> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<AnalysisResult>>(historyFile.readText())
        }.getOrDefault(emptyList())
    }

    fun saveObservation(item: AnalysisResult): List<AnalysisResult> {
        val current = loadHistory().filterNot { it.id == item.id }
        val updated = (listOf(item) + current).take(60)
        historyFile.writeText(json.encodeToString(updated))
        return updated
    }

    fun deleteObservation(id: String): List<AnalysisResult> {
        val updated = loadHistory().filterNot { it.id == id }
        historyFile.writeText(json.encodeToString(updated))
        return updated
    }

    fun saveThumbnail(bitmap: Bitmap, id: String): String {
        val out = File(imagesDir, "obs_$id.jpg")
        FileOutputStream(out).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
        }
        return out.absolutePath
    }

    fun loadSettings(): AppSettings {
        if (!settingsFile.exists()) return AppSettings()
        val loaded = runCatching {
            json.decodeFromString<AppSettings>(settingsFile.readText())
        }.getOrDefault(AppSettings())
        val normalized = normalizeGeminiModel(loaded.geminiModel)
        return if (normalized != loaded.geminiModel) {
            val migrated = loaded.copy(geminiModel = normalized)
            runCatching { saveSettings(migrated) }
            migrated
        } else {
            loaded
        }
    }

    fun saveSettings(settings: AppSettings) {
        settingsFile.writeText(json.encodeToString(settings))
    }
}
