package com.aslen.app

import com.aslen.app.model.AppSettings
import com.aslen.app.model.GeminiApiKey
import com.aslen.app.model.GeminiKeyProblem
import com.aslen.app.model.GeminiKeySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiApiKeyTest {

    private val validKey = "aslen-valid-key-0123456789abcdef"
    private val bundledKey = "aslen-bundled-key-fedcba9876543210"

    @Test
    fun normalizeStripsClipboardArtifactsButKeepsInnerContent() {
        assertEquals(validKey, GeminiApiKey.normalize("  \"$validKey\"  "))
        assertEquals(validKey, GeminiApiKey.normalize("`$validKey`"))
        assertEquals(validKey, GeminiApiKey.normalize("\uFEFF$validKey\r\n"))
        assertEquals(
            validKey,
            GeminiApiKey.normalize("  \"GEMINI_API_KEY=$validKey\" \n")
        )
        assertEquals(
            validKey,
            GeminiApiKey.normalize("x-goog-api-key: $validKey\r\n")
        )
        assertEquals(
            validKey,
            GeminiApiKey.normalize("gemini-api-key='$validKey'")
        )
        assertEquals("", GeminiApiKey.normalize(null))
        assertEquals("", GeminiApiKey.normalize("  \t\n  "))
        // Anahtar içindeki normal boşluk silinmez; böylece düz cümleler anahtar sanılmaz.
        assertEquals("aslen valid key", GeminiApiKey.normalize("  aslen valid key  "))
    }

    @Test
    fun validateRejectsMissingPlaceholderShortLongAndInvalidKeys() {
        assertEquals(GeminiKeyProblem.MISSING, GeminiApiKey.validate(null))
        assertEquals(GeminiKeyProblem.MISSING, GeminiApiKey.validate("   "))
        assertEquals(GeminiKeyProblem.PLACEHOLDER, GeminiApiKey.validate("AIza..."))
        assertEquals(GeminiKeyProblem.PLACEHOLDER, GeminiApiKey.validate("your-api-key-here-0123456789"))
        assertEquals(GeminiKeyProblem.PLACEHOLDER, GeminiApiKey.validate("test-key"))
        assertEquals(GeminiKeyProblem.PLACEHOLDER, GeminiApiKey.validate("dummy-key-0123456789abcdef"))
        assertEquals(GeminiKeyProblem.PLACEHOLDER, GeminiApiKey.validate("changeme-0123456789abcdef"))
        assertEquals(GeminiKeyProblem.PLACEHOLDER, GeminiApiKey.validate("placeholder-0123456789abcdef"))
        assertEquals(GeminiKeyProblem.PLACEHOLDER, GeminiApiKey.validate("Anahtar buraya girin"))
        assertEquals(GeminiKeyProblem.TOO_SHORT, GeminiApiKey.validate("short"))
        // "AIza" önekli ama kesilmiş sahte anahtarlar 30 karakterin altındaysa reddedilir.
        assertEquals(GeminiKeyProblem.TOO_SHORT, GeminiApiKey.validate("AIza" + "A".repeat(24)))
        assertEquals(GeminiKeyProblem.TOO_LONG, GeminiApiKey.validate("a".repeat(257)))
        assertEquals(GeminiKeyProblem.INVALID_CHARACTERS, GeminiApiKey.validate("aslen valid key 0123456789"))
        assertEquals(GeminiKeyProblem.INVALID_CHARACTERS, GeminiApiKey.validate("AIza$" + "A".repeat(35)))

        assertNull(GeminiApiKey.validate(validKey))
        assertNull(GeminiApiKey.validate("AIza" + "A".repeat(35)))
        assertTrue(GeminiApiKey.isValid("  `$validKey`  "))
        assertFalse(GeminiApiKey.isValid("AIza..."))
    }

    @Test
    fun resolvePrefersValidSettingsThenValidBundledKeyAndReportsInvalidConfiguration() {
        val fromSettings = GeminiApiKey.resolve("  \"$validKey\" ", bundledKey)
        assertTrue(fromSettings.isValid)
        assertEquals(validKey, fromSettings.key)
        assertEquals(GeminiKeySource.SETTINGS, fromSettings.source)
        assertNull(fromSettings.problem)
        assertFalse(fromSettings.isConfiguredButInvalid)

        val fallbackToBundled = GeminiApiKey.resolve("test-key", bundledKey)
        assertTrue(fallbackToBundled.isValid)
        assertEquals(bundledKey, fallbackToBundled.key)
        assertEquals(GeminiKeySource.BUILD_CONFIG, fallbackToBundled.source)
        assertNull(fallbackToBundled.problem)

        val invalidSavedOnly = GeminiApiKey.resolve("test-key", "")
        assertFalse(invalidSavedOnly.isValid)
        assertEquals("", invalidSavedOnly.key)
        assertEquals(GeminiKeySource.SETTINGS, invalidSavedOnly.source)
        assertEquals(GeminiKeyProblem.PLACEHOLDER, invalidSavedOnly.problem)
        assertTrue(invalidSavedOnly.isConfiguredButInvalid)

        val nothingConfigured = GeminiApiKey.resolve("", "")
        assertFalse(nothingConfigured.isValid)
        assertEquals(GeminiKeySource.NONE, nothingConfigured.source)
        assertEquals(GeminiKeyProblem.MISSING, nothingConfigured.problem)
        assertFalse(nothingConfigured.isConfiguredButInvalid)

        val invalidBundled = GeminiApiKey.resolve("", "AIza...")
        assertFalse(invalidBundled.isValid)
        assertEquals(GeminiKeySource.BUILD_CONFIG, invalidBundled.source)
        assertEquals(GeminiKeyProblem.PLACEHOLDER, invalidBundled.problem)
        assertTrue(invalidBundled.isConfiguredButInvalid)

        val truncatedSettingsWithValidBundled = GeminiApiKey.resolve("AIza" + "B".repeat(10), bundledKey)
        assertTrue(truncatedSettingsWithValidBundled.isValid)
        assertEquals(bundledKey, truncatedSettingsWithValidBundled.key)
        assertEquals(GeminiKeySource.BUILD_CONFIG, truncatedSettingsWithValidBundled.source)
    }

    @Test
    fun sanitizeSettingsClearsLegacyInvalidKeyAndTrimsOtherFields() {
        val legacy = AppSettings(
            geminiApiKey = "  \"AIza...\"  ",
            workerUrl = "  https://worker.example/  ",
            geminiModel = "gemini-2.5-flash",
            darkTheme = false
        )
        val clean = GeminiApiKey.sanitizeSettings(legacy)
        assertEquals("", clean.geminiApiKey)
        assertEquals("https://worker.example/", clean.workerUrl)
        assertEquals("gemini-3.8-flash", clean.geminiModel)
        assertTrue(clean.darkTheme)

        val wrappedValid = AppSettings(
            geminiApiKey = "\n GEMINI_API_KEY=$validKey \r\n",
            workerUrl = "https://worker.example",
            geminiModel = "gemini-3.8-flash"
        )
        val normalized = GeminiApiKey.sanitizeSettings(wrappedValid)
        assertEquals(validKey, normalized.geminiApiKey)
        assertEquals("https://worker.example", normalized.workerUrl)
        assertNotNull(normalized.geminiModel)
    }

    @Test
    fun normalizeStripsInvisibleCharactersAndAcceptsNewAqKeys() {
        // 28 Mayıs 2026'dan beri AI Studio yeni anahtarları "AQ." önekiyle (auth key) üretiyor.
        val aqKey = "AQ.Ab8RN6" + "Lx9Kp2Qr5St8Uv1Wx4Yz7Ab0Cd3Ef6Gh9Ij2Kl5Mn8"
        assertNull(GeminiApiKey.validate(aqKey))
        assertTrue(GeminiApiKey.isValid("  $aqKey \n"))

        // Kopyala-yapıştırla karışan görünmez karakterler anahtarın her yerinden silinir.
        assertEquals(aqKey, GeminiApiKey.normalize("\u2060$aqKey\u2060"))
        assertEquals(aqKey, GeminiApiKey.normalize("\u200E$aqKey\u200F"))
        assertEquals(aqKey, GeminiApiKey.normalize("AQ.Ab8RN6\u200BLx9Kp2Qr5St8Uv1Wx4Yz7Ab0Cd3Ef6Gh9Ij2Kl5Mn8"))
        assertEquals(aqKey, GeminiApiKey.normalize("AQ.Ab8RN6\u00ADLx9Kp2Qr5St8Uv1Wx4Yz7Ab0Cd3Ef6Gh9Ij2Kl5Mn8"))
        assertEquals(aqKey, GeminiApiKey.normalize("\u202A$aqKey\u202C"))
        assertEquals(aqKey, GeminiApiKey.normalize("\u061C$aqKey\u034F"))
        assertTrue(GeminiApiKey.isValid("\u2060$aqKey\u2060"))

        // Eski "AIza" anahtarı da görünmez karakterlerden arındırılıp kabul edilir.
        val legacyKey = "AIzaSy" + "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC2dF4g"
        assertEquals(legacyKey, GeminiApiKey.normalize("\uFEFF$legacyKey\u2060"))
        assertTrue(GeminiApiKey.isValid("\u2060$legacyKey\u2060"))

        // Temizlik sonrası kısaltılmış, maskeli veya boşluklu anahtar yine reddedilir.
        assertEquals(GeminiKeyProblem.TOO_SHORT, GeminiApiKey.validate("AQ.Ab8R\u2060"))
        assertEquals(GeminiKeyProblem.PLACEHOLDER, GeminiApiKey.validate("AQ.Ab8RN6..."))
        assertEquals(
            GeminiKeyProblem.INVALID_CHARACTERS,
            GeminiApiKey.validate("AQ.Ab8RN6Lx9Kp2Qr5St8 Uv1Wx4Yz7Ab0Cd3Ef6Gh9Ij2Kl5")
        )
    }

    @Test
    fun hasRemoteEngineRequiresUsableKeyOrWorkerAndRespectsOfflineMode() {
        val validKeySettings = AppSettings(geminiApiKey = validKey)
        assertTrue(validKeySettings.hasRemoteEngine())
        assertTrue(validKeySettings.hasRemoteEngine(buildConfigWorker = "https://worker.example"))
        assertFalse(validKeySettings.copy(offlineOnly = true).hasRemoteEngine(buildConfigKey = bundledKey))

        assertFalse(AppSettings(geminiApiKey = "test-key").hasRemoteEngine())
        assertFalse(AppSettings(geminiApiKey = "AIza...").hasRemoteEngine())
        assertFalse(AppSettings().hasRemoteEngine())
        assertTrue(AppSettings().hasRemoteEngine(buildConfigKey = bundledKey))
        assertFalse(AppSettings().hasRemoteEngine(buildConfigKey = "test-key"))
        assertTrue(AppSettings(workerUrl = "https://worker.example").hasRemoteEngine())
    }
}
