package com.aslen.app.model

import java.util.Locale

/**
 * Kullanıcının Ayarlar ekranından girdiği veya APK'ya gömülen Gemini API anahtarının
 * tek doğrulama kaynağı. Saf Kotlin'dir; Android Framework bağımlılığı yoktur.
 *
 * Anahtar değeri hiçbir log, istisna mesajı veya arayüz metnine yazılmaz.
 */
enum class GeminiKeyProblem {
    MISSING,
    PLACEHOLDER,
    TOO_SHORT,
    TOO_LONG,
    INVALID_CHARACTERS
}

enum class GeminiKeySource {
    NONE,
    SETTINGS,
    BUILD_CONFIG
}

data class GeminiKeyResolution(
    val key: String,
    val source: GeminiKeySource,
    val problem: GeminiKeyProblem?
) {
    val isValid: Boolean get() = key.isNotEmpty()
    val isConfiguredButInvalid: Boolean
        get() = key.isEmpty() && problem != null && problem != GeminiKeyProblem.MISSING
}

object GeminiApiKey {

    /** Geçersiz/eksik anahtar için kullanıcıya gösterilen tek sade Türkçe mesaj. */
    const val REQUIRED_MESSAGE =
        "Bulut analizi için geçerli bir Gemini API anahtarı gerekli. Ayarlar > API anahtarı"

    const val MIN_LENGTH = 20
    const val MAX_LENGTH = 256
    private const val AIZA_MIN_LENGTH = 30

    private val ALLOWED_CHARS = Regex("^[A-Za-z0-9._-]+$")

    private val PLACEHOLDER_PREFIXES = listOf(
        "your", "placeholder", "change_me", "changeme", "change-me", "buraya", "anahtar",
        "api_key", "apikey", "api-key", "example", "dummy", "fake", "test", "xxx", "paste", "girin"
    )

    private val WRAPPING_CHARS = charArrayOf('"', '\'', '`', '“', '”', '‘', '’')

    private val KEY_ASSIGNMENT_PREFIXES = listOf(
        "gemini_api_key=", "gemini-api-key=", "x-goog-api-key:", "x-goog-api-key=", "api_key=", "apikey="
    )

    /**
     * Kopyala-yapıştırla anahtarın içine karışabilen görünmez biçim karakterleri:
     * yumuşak tire, birleştirici eklenti, Arapça harf işareti, Moğolca ayırıcı,
     * sıfır genişlikli boşluklar, yön işaretleri, kelime birleştirici ve varyasyon seçiciler.
     * Bunlar ekranda görünmez ama anahtarı geçersiz kılar.
     */
    private val INVISIBLE_KEY_CHARS = Regex(
        "[\\u00AD\\u034F\\u061C\\u180E\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF]"
    )

    /**
     * Anahtarı kopyala-yapıştır artıklarından arındırır:
     * baştaki/sondaki boşluklar, satır sonları, sekme, BOM, görünmez karakterler,
     * saran tırnak/backtick karakterleri ve `GEMINI_API_KEY=` / `x-goog-api-key:` önekleri.
     * Anahtarın içindeki normal boşluklar bilinçli olarak korunur; böylece düz cümleler anahtar sanılmaz.
     */
    fun normalize(raw: String?): String {
        if (raw == null) return ""
        var s = INVISIBLE_KEY_CHARS.replace(raw, "")
            .replace("\r", "")
            .replace("\n", "")
            .replace("\t", "")
            .trim()
        s = trimWrapping(s)
        val lower = s.lowercase(Locale.ROOT)
        val prefix = KEY_ASSIGNMENT_PREFIXES.firstOrNull { lower.startsWith(it) }
        if (prefix != null) {
            s = trimWrapping(s.substring(prefix.length))
        }
        return s
    }

    private fun trimWrapping(input: String): String {
        var s = input
        while (true) {
            val next = s.trim(*WRAPPING_CHARS).trim()
            if (next == s) return s
            s = next
        }
    }

    /** Geçerliyse null, değilse nedeni döner. */
    fun validate(raw: String?): GeminiKeyProblem? {
        val s = normalize(raw)
        if (s.isEmpty()) return GeminiKeyProblem.MISSING
        val lower = s.lowercase(Locale.ROOT)
        if (s.contains("...") || s.contains('…')) return GeminiKeyProblem.PLACEHOLDER
        if (PLACEHOLDER_PREFIXES.any { lower.startsWith(it) }) return GeminiKeyProblem.PLACEHOLDER
        if (s.length > MAX_LENGTH) return GeminiKeyProblem.TOO_LONG
        if (s.length < MIN_LENGTH) return GeminiKeyProblem.TOO_SHORT
        if (!ALLOWED_CHARS.matches(s)) return GeminiKeyProblem.INVALID_CHARACTERS
        // Google AI Studio eski anahtarları "AIza" ile başlar (39 karakter), 28 Mayıs 2026'dan
        // beri yeni anahtarlar "AQ." ile başlar (~53 karakter). Kesilmiş "AIza..." değerleriyle
        // boşuna ağ isteği atılmaz.
        if (lower.startsWith("aiza") && s.length < AIZA_MIN_LENGTH) return GeminiKeyProblem.TOO_SHORT
        return null
    }

    fun isValid(raw: String?): Boolean = validate(raw) == null

    /** Diske yazılacak güvenli anahtar: biçimi geçersizse boş dize (eski bozuk ayar temizlenir). */
    fun storedKeyOrEmpty(raw: String?): String = if (isValid(raw)) normalize(raw) else ""

    /**
     * Kayıtlı ayar anahtarı geçerliyse onu, değilse geçerli APK anahtarını kullanır.
     * Kayıtlı anahtar bariz biçimde bozuksa (ör. "AIza...", kısa, boşluklu) ve derleme anahtarı
     * geçerliyse derleme anahtarına düşülür. Hiçbiri yoksa/geçerli değilse [key] boş döner.
     */
    fun resolve(savedKey: String?, bundledKey: String? = ""): GeminiKeyResolution {
        val saved = normalize(savedKey)
        val savedProblem = if (saved.isEmpty()) GeminiKeyProblem.MISSING else validate(saved)
        if (saved.isNotEmpty() && savedProblem == null) {
            return GeminiKeyResolution(saved, GeminiKeySource.SETTINGS, null)
        }
        val bundled = normalize(bundledKey)
        val bundledProblem = if (bundled.isEmpty()) GeminiKeyProblem.MISSING else validate(bundled)
        if (bundled.isNotEmpty() && bundledProblem == null) {
            return GeminiKeyResolution(bundled, GeminiKeySource.BUILD_CONFIG, null)
        }
        if (saved.isNotEmpty()) {
            return GeminiKeyResolution("", GeminiKeySource.SETTINGS, savedProblem)
        }
        if (bundled.isNotEmpty()) {
            return GeminiKeyResolution("", GeminiKeySource.BUILD_CONFIG, bundledProblem)
        }
        return GeminiKeyResolution("", GeminiKeySource.NONE, GeminiKeyProblem.MISSING)
    }

    /** Yüklenen ayarları normalize eder; eski sürümlerden kalan bozuk anahtar/URL/model artıklarını temizler. */
    fun sanitizeSettings(settings: AppSettings): AppSettings {
        val normalizedKey = storedKeyOrEmpty(settings.geminiApiKey)
        val normalizedWorker = settings.workerUrl.trim()
        val normalizedModel = normalizeGeminiModel(settings.geminiModel)
        return if (normalizedKey == settings.geminiApiKey &&
            normalizedWorker == settings.workerUrl &&
            normalizedModel == settings.geminiModel &&
            settings.darkTheme
        ) {
            settings
        } else {
            settings.copy(
                geminiApiKey = normalizedKey,
                workerUrl = normalizedWorker,
                geminiModel = normalizedModel,
                darkTheme = true
            )
        }
    }
}
