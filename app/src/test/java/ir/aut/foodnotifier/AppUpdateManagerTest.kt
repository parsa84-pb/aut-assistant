package ir.aut.foodnotifier

import ir.aut.foodnotifier.data.remote.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun `compares semantic versions accurately`() {
        assertTrue(AppUpdateManager.isNewerVersion("v2.3.1", "2.3.0"))
        assertTrue(AppUpdateManager.isNewerVersion("2.10.0", "2.3.0"))
        assertTrue(AppUpdateManager.isNewerVersion("3.0.0", "2.9.9"))
        assertFalse(AppUpdateManager.isNewerVersion("v2.3.0", "2.3.0"))
        assertFalse(AppUpdateManager.isNewerVersion("2.2.0", "2.3.0"))
    }

    @Test
    fun `parses github latest release json and extracts apk asset`() {
        val json = """
            {
              "tag_name": "v2.3.1",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/Mahbodbe/aut-assistant/releases/tag/v2.3.1",
              "body": "اصلاح باگ و بهبود سرعت",
              "assets": [
                {
                  "name": "checksums.txt",
                  "size": 120,
                  "browser_download_url": "https://example.com/checksums.txt"
                },
                {
                  "name": "aut-assistant-v2.3.1.apk",
                  "size": 25000000,
                  "browser_download_url": "https://github.com/Mahbodbe/aut-assistant/releases/download/v2.3.1/aut-assistant-v2.3.1.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateManager.parseLatestReleaseJson(json)
        assertNotNull(parsed)
        assertEquals("v2.3.1", parsed!!.tagName)
        assertEquals("2.3.1", parsed.versionName)
        assertEquals("اصلاح باگ و بهبود سرعت", parsed.releaseNotes)
        assertEquals(25000000L, parsed.apkSizeBytes)
        assertTrue(parsed.apkDownloadUrl.endsWith(".apk"))

        val draftJson = """{"tag_name":"v9.9.9","draft":true,"assets":[]}"""
        assertNull(AppUpdateManager.parseLatestReleaseJson(draftJson))
    }
}
