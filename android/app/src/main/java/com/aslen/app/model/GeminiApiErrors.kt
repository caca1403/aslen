package com.aslen.app.model

import java.io.IOException
import java.util.Locale

/**
 * HTTP yanıt gövdesini istisna mesajına koymayan durum hatası.
 * Gövde yalnızca sınıflandırma için ayrı alanda taşınır; log veya kullanıcı metnine yazılmaz.
 */
class HttpStatusException(val code: Int, val responseBody: String) : IllegalStateException("HTTP $code")

enum class ApiErrorKind {
    INVALID_KEY,
    QUOTA,
    SERVER,
    NETWORK,
    BLOCKED,
    BAD_REQUEST,
    NOT_FOUND,
    PARSE,
    UNKNOWN
}

data class ApiErrorInfo(
    val httpCode: Int?,
    /** Sonuç başlığında/rozetinde görünen kısa, teknik olmayan etiket. */
    val userLabel: String,
    /** Kullanıcıya gösterilen tek sade Türkçe cümle; asla ham HTTP/JSON gövdesi içermez. */
    val userDetail: String,
    val isAuthError: Boolean = false,
    val isInvalidKey: Boolean = false,
    val kind: ApiErrorKind = ApiErrorKind.UNKNOWN
)

data class ApiKeyTestResult(
    val ok: Boolean,
    val message: String,
    val isInvalidKey: Boolean = false,
    val httpCode: Int? = null
)

/**
 * Gemini / Worker hatalarını ham gövdeyi sızdırmadan sade Türkçe mesajlara eşler.
 * 400 + "API key not valid" / API_KEY_INVALID, 401 ve 403 kimlik doğrulama hataları
 * tek bir [GeminiApiKey.REQUIRED_MESSAGE] mesajına dönüşür.
 */
object GeminiApiErrorMapper {

    const val OFFLINE_LABEL = "Çevrimdışı İnceleme"

    private val INVALID_KEY_MARKERS = listOf(
        "api_key_invalid",
        "api key not valid",
        "api key is invalid",
        "api key is not valid",
        "api key expired",
        "api key is expired",
        "api_key_expired",
        "api key missing",
        "missing api key",
        "invalid api key",
        "api key not found",
        "x-goog-api-key"
    )

    fun textContainsInvalidKeySignal(text: String?): Boolean {
        val lower = text.orEmpty().lowercase(Locale.ROOT)
        return INVALID_KEY_MARKERS.any { lower.contains(it) }
    }

    fun isInvalidKeyResponse(httpCode: Int?, body: String?): Boolean {
        if (httpCode != 400 && httpCode != 401 && httpCode != 403) return false
        return textContainsInvalidKeySignal(body)
    }

    fun invalidKey(httpCode: Int? = null): ApiErrorInfo = ApiErrorInfo(
        httpCode = httpCode,
        userLabel = OFFLINE_LABEL,
        userDetail = GeminiApiKey.REQUIRED_MESSAGE,
        isAuthError = true,
        isInvalidKey = true,
        kind = ApiErrorKind.INVALID_KEY
    )

    fun fromHttp(code: Int, body: String?): ApiErrorInfo {
        if (code == 400 && isInvalidKeyResponse(code, body)) return invalidKey(400)
        // 401/403: kimlik doğrulama/yetki reddi. Kullanıcı için tek sade anahtar mesajı gösterilir.
        if (code == 401 || code == 403) return invalidKey(code)
        return when (code) {
            400 -> ApiErrorInfo(
                httpCode = 400,
                userLabel = OFFLINE_LABEL,
                userDetail = "Bulut isteği reddedildi. Lütfen tekrar deneyin.",
                kind = ApiErrorKind.BAD_REQUEST
            )
            404 -> ApiErrorInfo(
                httpCode = 404,
                userLabel = OFFLINE_LABEL,
                userDetail = "Seçilen Gemini modeli bulunamadı. Ayarlar'dan farklı bir model seçip tekrar deneyin.",
                kind = ApiErrorKind.NOT_FOUND
            )
            429 -> ApiErrorInfo(
                httpCode = 429,
                userLabel = OFFLINE_LABEL,
                userDetail = "İstek limiti aşıldı. Kısa süre sonra tekrar deneyin.",
                kind = ApiErrorKind.QUOTA
            )
            in 500..599 -> ApiErrorInfo(
                httpCode = code,
                userLabel = OFFLINE_LABEL,
                userDetail = "Bulut yapay zekâ sunucusu geçici hata döndürdü. Kısa süre sonra tekrar deneyin.",
                kind = ApiErrorKind.SERVER
            )
            else -> ApiErrorInfo(
                httpCode = code,
                userLabel = OFFLINE_LABEL,
                userDetail = "Bulut analizi şu an tamamlanamadı. Lütfen tekrar deneyin.",
                kind = ApiErrorKind.UNKNOWN
            )
        }
    }

    fun network(): ApiErrorInfo = ApiErrorInfo(
        httpCode = null,
        userLabel = OFFLINE_LABEL,
        userDetail = "Bulut sunucusuna ulaşılamadı. İnternet bağlantınızı kontrol edip tekrar deneyin.",
        kind = ApiErrorKind.NETWORK
    )

    fun blocked(): ApiErrorInfo = ApiErrorInfo(
        httpCode = null,
        userLabel = OFFLINE_LABEL,
        userDetail = "İçerik güvenlik filtresine takıldığı için bulut yanıtı üretilemedi.",
        kind = ApiErrorKind.BLOCKED
    )

    fun parseFailure(): ApiErrorInfo = ApiErrorInfo(
        httpCode = null,
        userLabel = OFFLINE_LABEL,
        userDetail = "Yapay zekâ yanıtı çözümlenemedi. Lütfen tekrar deneyin.",
        kind = ApiErrorKind.PARSE
    )

    fun unknown(): ApiErrorInfo = ApiErrorInfo(
        httpCode = null,
        userLabel = OFFLINE_LABEL,
        userDetail = "Bulut analizi şu an tamamlanamadı. Lütfen tekrar deneyin.",
        kind = ApiErrorKind.UNKNOWN
    )

    fun classify(t: Throwable?): ApiErrorInfo = when (t) {
        null -> parseFailure()
        is HttpStatusException -> fromHttp(t.code, t.responseBody)
        is IOException -> network()
        else -> {
            val msg = t.message.orEmpty()
            when {
                msg.startsWith("İçerik engellendi") || msg.startsWith("Yanıt güvenlik filtresine") -> blocked()
                textContainsInvalidKeySignal(msg) -> invalidKey()
                else -> unknown()
            }
        }
    }
}
