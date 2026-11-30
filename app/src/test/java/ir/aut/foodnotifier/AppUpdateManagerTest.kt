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

    @Test
    fun `parses desktop assets and rejects untrusted download domains`() {
        val json = """
            {
              "tag_name": "v2.5.0",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/Mahbodbe/aut-assistant/releases/tag/v2.5.0",
              "body": "Desktop + Android",
              "assets": [
                {
                  "name": "aut-assistant-v2.5.0.apk",
                  "size": 25000000,
                  "browser_download_url": "https://github.com/Mahbodbe/aut-assistant/releases/download/v2.5.0/aut-assistant-v2.5.0.apk"
                },
                {
                  "name": "aut-assistant-v2.5.0-windows-x64.zip",
                  "size": 45000000,
                  "browser_download_url": "https://github.com/Mahbodbe/aut-assistant/releases/download/v2.5.0/aut-assistant-v2.5.0-windows-x64.zip"
                },
                {
                  "name": "aut-assistant-v2.5.0-linux-x64.tar.gz",
                  "size": 44000000,
                  "browser_download_url": "https://github.com/Mahbodbe/aut-assistant/releases/download/v2.5.0/aut-assistant-v2.5.0-linux-x64.tar.gz"
                },
                {
                  "name": "aut-assistant-v2.5.0-macos.dmg",
                  "size": 46000000,
                  "browser_download_url": "https://github.com/Mahbodbe/aut-assistant/releases/download/v2.5.0/aut-assistant-v2.5.0-macos.dmg"
                },
                {
                  "name": "evil.exe",
                  "size": 1000,
                  "browser_download_url": "https://evil.example.com/payload.exe"
                }
              ]
            }
        """.trimIndent()

        val rel = AppUpdateManager.parseLatestReleaseJson(json)!!
        assertTrue(rel.windowsDownloadUrl.contains("windows-x64"))
        assertTrue(rel.linuxDownloadUrl.contains("linux-x64"))
        assertTrue(rel.macDownloadUrl.endsWith(".dmg"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("https://evil.example.com/payload.exe"))
        assertTrue(AppUpdateManager.isAllowedExternalUrl("https://food.aut.ac.ir"))
        assertTrue(AppUpdateManager.isAllowedExternalUrl("https://food.aut.ac.ir/Reserves"))
        assertFalse(AppUpdateManager.isAllowedExternalUrl("https://food.aut.ac.ir.evil.com"))
    }
}
