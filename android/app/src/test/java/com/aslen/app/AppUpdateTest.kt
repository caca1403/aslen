package com.aslen.app

import com.aslen.app.update.compareVersionNames
import com.aslen.app.update.parseLatestRelease
import com.aslen.app.update.sha256Hex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uygulama içi güncelleme akışının saf parçaları: sürüm karşılaştırma ve GitHub release ayrıştırma. */
class AppUpdateTest {

    @Test
    fun versionComparisonHandlesPrefixAndMissingParts() {
        assertTrue(compareVersionNames("2.3.6", "2.3.5") > 0)
        assertTrue(compareVersionNames("v2.4.0", "2.3.9") > 0)
        assertEquals(0, compareVersionNames("v2.3.5", "2.3.5"))
        assertTrue(compareVersionNames("2.3.10", "2.3.9") > 0)
        assertTrue(compareVersionNames("2.3", "2.3.0") == 0)
        assertTrue(compareVersionNames("2.3.5", "2.3.6") < 0)
        assertTrue(compareVersionNames("3.0.0-beta", "2.9.9") > 0)
    }

    @Test
    fun latestReleaseParsesApkAssetDigestAndNotes() {
        val json = """
            {
              "tag_name": "v2.3.6",
              "html_url": "https://github.com/caca1403/aslen/releases/tag/v2.3.6",
              "body": "Sütun açıklamaları ve uygulama içi güncelleme.",
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://example.test/notes.txt", "size": 10, "digest": null},
                {"name": "Aslen-v2.3.6-debug.apk", "browser_download_url": "https://github.com/caca1403/aslen/releases/download/v2.3.6/Aslen-v2.3.6-debug.apk", "size": 120, "digest": "sha256:AABB"}
              ]
            }
        """.trimIndent()
        val release = parseLatestRelease(json)
        assertEquals("v2.3.6", release.tag)
        assertEquals("2.3.6", release.version)
        assertEquals("Aslen-v2.3.6-debug.apk", release.apkName)
        assertEquals(120L, release.apkSize)
        assertEquals("aabb", release.sha256)
        assertTrue(release.apkUrl.endsWith("Aslen-v2.3.6-debug.apk"))
        assertTrue(release.notes.contains("uygulama içi güncelleme"))

        // APK varlığı olmayan sürüm güncelleme olarak kabul edilmez.
        val noApk = """{"tag_name":"v2.4.0","assets":[{"name":"readme.txt","browser_download_url":"https://example.test/readme.txt"}]}"""
        assertThrows(IllegalArgumentException::class.java) { parseLatestRelease(noApk) }
        assertThrows(IllegalArgumentException::class.java) { parseLatestRelease("""{"assets":[]}""") }
    }

    @Test
    fun sha256HexMatchesKnownDigest() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha256Hex("abc".toByteArray()))
    }
}
