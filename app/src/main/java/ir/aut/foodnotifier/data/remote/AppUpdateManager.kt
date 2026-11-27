package ir.aut.foodnotifier.data.remote

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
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

    private val downloadClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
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

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        versionName: String,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { old -> runCatching { old.delete() } }

        val safeVersion = versionName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        val targetFile = File(updatesDir, "aut-assistant-$safeVersion.apk")

        val req = Request.Builder()
            .url(downloadUrl)
            .get()
            .header("User-Agent", "AUT-Assistant-Android")
            .build()

        downloadClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("خطا در دانلود فایل آپدیت (HTTP ${resp.code})")
            }
            val respBody = resp.body ?: throw IOException("فایل آپدیت خالی دریافت شد.")
            val totalBytes = respBody.contentLength()
            var downloaded = 0L
            var lastReported = -1

            respBody.byteStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
        }
        onProgress(100)
        targetFile
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun openUrlInBrowser(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
