package ir.aut.foodnotifier.data.remote

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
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
    val htmlUrl: String
)

object AppUpdateManager {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/Mahbodbe/aut-assistant/releases/latest"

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
                .header("User-Agent", "AUT-Assistant-Android/$currentVersion")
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
        val htmlUrl = root.optString("html_url")
            .ifBlank { "https://github.com/Mahbodbe/aut-assistant/releases/latest" }

        val assets = root.optJSONArray("assets")
        var apkUrl = ""
        var apkSize = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                    apkUrl = url
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        return AppReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            releaseNotes = notes,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            htmlUrl = htmlUrl
        )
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

    fun openUrlInBrowser(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
