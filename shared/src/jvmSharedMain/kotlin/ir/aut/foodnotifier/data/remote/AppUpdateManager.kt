package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.local.PlatformTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String,
    val windowsDownloadUrl: String = "",
    val windowsSizeBytes: Long = 0L,
    val linuxDownloadUrl: String = "",
    val linuxSizeBytes: Long = 0L,
    val macDownloadUrl: String = "",
    val macSizeBytes: Long = 0L
)

object AppUpdateManager {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/Mahbodbe/aut-assistant/releases/latest"

    private const val REPO_RELEASES_FALLBACK =
        "https://github.com/Mahbodbe/aut-assistant/releases/latest"

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLatestReleaseIfNewer(currentVersion: String): AppReleaseInfo? =
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(LATEST_RELEASE_API)
                .get()
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AUT-Assistant/$currentVersion")
                .build()

            val body = apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("خطا در بررسی نسخه جدید (HTTP ${resp.code})")
                }
                resp.body?.string().orEmpty()
            }

            val release = parseLatestReleaseJson(body) ?: return@withContext null
            if (isNewerVersion(release.versionName, currentVersion)) release else null
        }

    fun parseLatestReleaseJson(jsonText: String): AppReleaseInfo? {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("{")) return null
        val root = JSONObject(trimmed)
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
            return null
        }

        val tagName = root.optString("tag_name").trim()
        val versionName = tagName.removePrefix("v").removePrefix("V").trim()
        if (versionName.isBlank()) return null

        val notes = root.optString("body").trim()
        val rawHtmlUrl = root.optString("html_url").trim()
        val htmlUrl = if (isAllowedGitHubUrl(rawHtmlUrl)) rawHtmlUrl else REPO_RELEASES_FALLBACK

        val assets = root.optJSONArray("assets")
        var apkUrl = ""
        var apkSize = 0L
        var winUrl = ""
        var winSize = 0L
        var winHasMsi = false
        var linuxUrl = ""
        var linuxSize = 0L
        var macUrl = ""
        var macSize = 0L

        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").lowercase()
                val url = asset.optString("browser_download_url").trim()
                val size = asset.optLong("size", 0L)
                if (!isAllowedGitHubUrl(url)) continue

                when {
                    name.endsWith(".apk") && apkUrl.isBlank() -> {
                        apkUrl = url; apkSize = size
                    }
                    name.endsWith(".msi") -> {
                        winUrl = url; winSize = size; winHasMsi = true
                    }
                    (name.endsWith(".exe") || name.contains("windows")) && !winHasMsi && winUrl.isBlank() -> {
                        winUrl = url; winSize = size
                    }
                    (name.endsWith(".deb") || name.endsWith(".appimage") || name.contains("linux")) && linuxUrl.isBlank() -> {
                        linuxUrl = url; linuxSize = size
                    }
                    (name.endsWith(".dmg") || name.contains("macos") || name.contains("mac")) && macUrl.isBlank() -> {
                        macUrl = url; macSize = size
                    }
                }
            }
        }

        return AppReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            releaseNotes = notes,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            htmlUrl = htmlUrl,
            windowsDownloadUrl = winUrl,
            windowsSizeBytes = winSize,
            linuxDownloadUrl = linuxUrl,
            linuxSizeBytes = linuxSize,
            macDownloadUrl = macUrl,
            macSizeBytes = macSize
        )
    }

    fun downloadUrlForPlatform(release: AppReleaseInfo, target: PlatformTarget): String =
        when (target) {
            PlatformTarget.ANDROID -> release.apkDownloadUrl
            PlatformTarget.WINDOWS -> release.windowsDownloadUrl
            PlatformTarget.LINUX -> release.linuxDownloadUrl
            PlatformTarget.MACOS -> release.macDownloadUrl
        }.ifBlank { release.htmlUrl }

    fun downloadSizeForPlatform(release: AppReleaseInfo, target: PlatformTarget): Long =
        when (target) {
            PlatformTarget.ANDROID -> release.apkSizeBytes
            PlatformTarget.WINDOWS -> release.windowsSizeBytes
            PlatformTarget.LINUX -> release.linuxSizeBytes
            PlatformTarget.MACOS -> release.macSizeBytes
        }

    fun isAllowedGitHubUrl(url: String): Boolean {
        if (url.isBlank()) return false
        return url.startsWith("https://github.com/Mahbodbe/aut-assistant/") ||
            url.startsWith("https://objects.githubusercontent.com/") ||
            url.startsWith("https://release-assets.githubusercontent.com/")
    }

    fun isAllowedExternalUrl(url: String): Boolean {
        if (isAllowedGitHubUrl(url)) return true
        val uri = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals("food.aut.ac.ir", ignoreCase = true)
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteVersion)
        val currentParts = parseVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        val clean = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return clean.split('.')
            .mapNotNull { seg -> seg.filter { it.isDigit() }.toIntOrNull() }
    }
}
