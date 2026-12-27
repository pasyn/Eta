package io.github.mangi.eta.data.update

import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject

class AppUpdateCheckerTest {

    @Test
    fun newerPatchVersionIsNewer() {
        assertTrue(AppUpdateChecker.isNewer("3.0.7", "3.0.6"))
    }

    @Test
    fun sameVersionIsNotNewer() {
        assertFalse(AppUpdateChecker.isNewer("3.0.6", "3.0.6"))
    }

    @Test
    fun olderVersionIsNotNewer() {
        assertFalse(AppUpdateChecker.isNewer("3.0.5", "3.0.6"))
    }

    @Test
    fun missingSegmentsCountAsZero() {
        assertTrue(AppUpdateChecker.isNewer("3.1", "3.0.9"))
        assertFalse(AppUpdateChecker.isNewer("3.0", "3.0.1"))
    }

    @Test
    fun vPrefixIsIgnored() {
        assertTrue(AppUpdateChecker.isNewer("v3.1.0", "3.0.6"))
        assertFalse(AppUpdateChecker.isNewer("v3.0.6", "3.0.6"))
    }

    @Test
    fun debugSuffixIsIgnored() {
        assertFalse(AppUpdateChecker.isNewer("3.0.6", "3.0.6-debug"))
        assertTrue(AppUpdateChecker.isNewer("3.0.10", "3.0.9-debug"))
    }

    @Test
    fun buildMetadataIsIgnored() {
        assertFalse(AppUpdateChecker.isNewer("3.0.6", "3.0.6+a1b2c3d"))
        assertFalse(AppUpdateChecker.isNewer("3.0.6", "3.0.6-debug+a1b2c3d"))
        assertTrue(AppUpdateChecker.isNewer("3.0.7", "3.0.6+a1b2c3d"))
    }

    @Test
    fun parsesLatestReleaseAndSelectsExpectedApkAsset() {
        val release = AppUpdateChecker.parseLatestRelease(
            JSONObject(
                """
                {
                  "tag_name": "v4.0.3.4",
                  "html_url": "https://github.com/pasyn/Eta/releases/tag/v4.0.3.4",
                  "assets": [
                    {
                      "name": "Eta-v4.0.3.4.apk",
                      "browser_download_url": "https://github.com/pasyn/Eta/releases/download/v4.0.3.4/Eta-v4.0.3.4.apk",
                      "size": 10509681
                    },
                    {
                      "name": "source.zip",
                      "browser_download_url": "https://github.com/pasyn/Eta/releases/download/v4.0.3.4/source.zip",
                      "size": 2048
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )

        assertEquals("4.0.3.4", release.version)
        assertEquals("https://github.com/pasyn/Eta/releases/tag/v4.0.3.4", release.url)
        assertEquals(
            "https://github.com/pasyn/Eta/releases/download/v4.0.3.4/Eta-v4.0.3.4.apk",
            release.apkUrl,
        )
        assertEquals(10509681L, release.apkSize)
    }

    @Test
    fun prefersVersionedApkWhenReleaseContainsMultipleApks() {
        val release = AppUpdateChecker.parseLatestRelease(
            JSONObject(
                """
                {
                  "tag_name": "v4.0.3.4",
                  "html_url": "https://github.com/pasyn/Eta/releases/tag/v4.0.3.4",
                  "assets": [
                    {
                      "name": "other.apk",
                      "browser_download_url": "https://github.com/pasyn/Eta/releases/download/v4.0.3.4/other.apk"
                    },
                    {
                      "name": "Eta-v4.0.3.4.apk",
                      "browser_download_url": "https://github.com/pasyn/Eta/releases/download/v4.0.3.4/Eta-v4.0.3.4.apk"
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )

        assertEquals(
            "https://github.com/pasyn/Eta/releases/download/v4.0.3.4/Eta-v4.0.3.4.apk",
            release.apkUrl,
        )
        assertEquals(-1L, release.apkSize)
    }

    @Test
    fun rejectsReleaseWithoutApkAsset() {
        val json = JSONObject(
            """
            {
              "tag_name": "v4.0.3.4",
              "html_url": "https://github.com/pasyn/Eta/releases/tag/v4.0.3.4",
              "assets": [
                {
                  "name": "source.zip",
                  "browser_download_url": "https://github.com/pasyn/Eta/releases/download/v4.0.3.4/source.zip"
                }
              ]
            }
            """.trimIndent(),
        )

        assertThrows(IOException::class.java) {
            AppUpdateChecker.parseLatestRelease(json)
        }
    }

    @Test
    fun rejectsInsecureApkDownloadUrl() {
        val json = JSONObject(
            """
            {
              "tag_name": "v4.0.3.4",
              "html_url": "https://github.com/pasyn/Eta/releases/tag/v4.0.3.4",
              "assets": [
                {
                  "name": "Eta-v4.0.3.4.apk",
                  "browser_download_url": "http://github.com/pasyn/Eta/releases/download/v4.0.3.4/Eta-v4.0.3.4.apk"
                }
              ]
            }
            """.trimIndent(),
        )

        assertThrows(IOException::class.java) {
            AppUpdateChecker.parseLatestRelease(json)
        }
    }
}
