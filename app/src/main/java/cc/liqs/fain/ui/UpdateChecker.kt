package cc.liqs.fain.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val latestVersion: String,
    val releaseUrl: String,
    val downloadUrl: String,
    val releaseNotes: String?,
)

object UpdateChecker {
    private const val GITHUB_RELEASES_API = "https://api.github.com/repos/lqsaf/fain-app/releases/latest"
    private const val ATOM_FEED_URL = "https://github.com/lqsaf/fain-app/releases.atom"
    const val GITHUB_RELEASES_WEB = "https://github.com/lqsaf/fain-app/releases"

    suspend fun checkForUpdates(currentVersion: String): UpdateInfo? = withContext(Dispatchers.IO) {
        val apiResult = tryFetchFromApi(currentVersion)
        if (apiResult != null) return@withContext apiResult

        Log.d("UpdateChecker", "API check failed or rate-limited, trying redirect fallback...")
        return@withContext tryFetchFromRedirectFallback(currentVersion)
    }

    private fun tryFetchFromApi(currentVersion: String): UpdateInfo? {
        try {
            val url = URL(GITHUB_RELEASES_API)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "FainApp")
            }
            val code = connection.responseCode
            if (code == 200) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseText)
                val tagName = json.optString("tag_name", "").trim()
                val htmlUrl = json.optString("html_url", GITHUB_RELEASES_WEB)
                val body = json.optString("body", "").trim()

                var downloadUrl = ""
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i)
                        val name = asset?.optString("name", "") ?: ""
                        if (name.endsWith(".apk")) {
                            downloadUrl = asset?.optString("browser_download_url") ?: ""
                            break
                        }
                    }
                }

                if (downloadUrl.isBlank() && tagName.isNotEmpty()) {
                    downloadUrl = "https://github.com/lqsaf/fain-app/releases/download/$tagName/fain-$tagName.apk"
                }

                if (tagName.isNotEmpty() && isNewerVersion(currentVersion, tagName)) {
                    return UpdateInfo(
                        latestVersion = tagName,
                        releaseUrl = htmlUrl,
                        downloadUrl = downloadUrl.ifBlank { htmlUrl },
                        releaseNotes = extractChangelog(body),
                    )
                }
            } else {
                Log.w("UpdateChecker", "GitHub API returned code $code")
            }
        } catch (e: Exception) {
            Log.e("UpdateChecker", "Error checking GitHub API", e)
        }
        return null
    }

    private fun tryFetchFromRedirectFallback(currentVersion: String): UpdateInfo? {
        try {
            val url = URL("https://github.com/lqsaf/fain-app/releases/latest")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "FainApp")
            }
            val redirectUrl = connection.getHeaderField("Location") ?: ""
            if (redirectUrl.contains("/releases/tag/")) {
                val tagName = redirectUrl.substringAfterLast("/tag/").trim()
                if (tagName.isNotEmpty() && isNewerVersion(currentVersion, tagName)) {
                    val directApkUrl = "https://github.com/lqsaf/fain-app/releases/download/$tagName/fain-$tagName.apk"
                    return UpdateInfo(
                        latestVersion = tagName,
                        releaseUrl = redirectUrl,
                        downloadUrl = directApkUrl,
                        releaseNotes = fetchReleaseNotesFromAtom(tagName),
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("UpdateChecker", "Error checking redirect fallback", e)
        }
        return null
    }

    /**
     * Fallback без GitHub API (у анонимного API жёсткий рейтлимит):
     * atom-фид релизов содержит отрендеренный HTML описания, из которого
     * достаётся секция списка изменений.
     */
    private fun fetchReleaseNotesFromAtom(tagName: String): String? {
        try {
            val url = URL(ATOM_FEED_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "FainApp")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                connection.disconnect()
                return null
            }
            val xml = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()

            val entries = Regex("<entry>([\\s\\S]*?)</entry>").findAll(xml)
            for (entry in entries) {
                val block = entry.groupValues[1]
                val title = Regex("<title>([\\s\\S]*?)</title>").find(block)
                    ?.groupValues?.get(1)?.trim() ?: continue
                if (title != tagName) continue
                val content = Regex("<content[^>]*>([\\s\\S]*?)</content>").find(block)
                    ?.groupValues?.get(1) ?: return null
                return extractChangelogFromRenderedHtml(unescapeXml(content))
            }
        } catch (e: Exception) {
            Log.e("UpdateChecker", "Error fetching release notes from atom", e)
        }
        return null
    }

    /** GitHub отдаёт описание уже отрендеренным HTML, без комментариев-маркеров. */
    fun extractChangelogFromRenderedHtml(html: String): String? {
        val headingIndex = html.indexOf("Что изменилось")
        if (headingIndex < 0) return null

        val afterHeading = html.substring(headingIndex)
        val content = afterHeading.substringAfter("</h2>", afterHeading)
        val nextHeading = Regex("<h2[^>]*>", RegexOption.IGNORE_CASE).find(content)?.range?.first
        val section = if (nextHeading != null) content.substring(0, nextHeading) else content
        return renderedHtmlToText(section).ifBlank { null }
    }

    private fun renderedHtmlToText(html: String): String {
        val withBreaks = html
            .replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "\n- ")
            .replace(Regex("</(p|h[1-6]|li|ul|ol|div|blockquote)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        val plain = unescapeXml(withBreaks.replace(Regex("<[^>]*>"), ""))
        return plain.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .trim()
    }

    private fun unescapeXml(text: String): String = text
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    /**
     * Достаёт только список изменений из тела GitHub-релиза.
     *
     * Релизные ноты формирует workflow: логотип и VirusTotal-бейдж сверху,
     * ниже — секция CHANGELOG.md между маркерами
     * `<!-- changelog:start -->` / `<!-- changelog:end -->`.
     * Если маркеров нет (старые релизы), берём секцию `## Что изменилось`
     * до следующего заголовка уровня `##`. Если и её нет — null:
     * диалог покажет обновление без списка изменений.
     */
    fun extractChangelog(body: String): String? {
        val startMarker = "<!-- changelog:start -->"
        val endMarker = "<!-- changelog:end -->"
        if (body.contains(startMarker)) {
            return body.substringAfter(startMarker).substringBefore(endMarker).trim().ifBlank { null }
        }

        val heading = "## Что изменилось"
        if (!body.contains(heading)) return null

        val afterHeading = body.substringAfter(heading)
        val section = afterHeading.substringAfter('\n', afterHeading)
        val nextHeading = section.indexOf("\n## ")
        val changelog = (if (nextHeading >= 0) section.substring(0, nextHeading) else section).trim()
        return changelog.ifBlank { null }
    }

    fun isNewerVersion(current: String, latest: String): Boolean {
        val cleanCurrent = current.trim().lowercase().removePrefix("v")
        val cleanLatest = latest.trim().lowercase().removePrefix("v")

        val currentParts = cleanCurrent.split('.').mapNotNull { it.takeWhile { char -> char.isDigit() }.toIntOrNull() }
        val latestParts = cleanLatest.split('.').mapNotNull { it.takeWhile { char -> char.isDigit() }.toIntOrNull() }

        val maxLen = maxOf(currentParts.size, latestParts.size)
        for (i in 0 until maxLen) {
            val c = currentParts.getOrElse(i) { 0 }
            val l = latestParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    fun getAppVersion(context: Context): String {
        return runCatching {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            packageInfo.versionName ?: "0.0"
        }.getOrNull() ?: "0.0"
    }

    suspend fun downloadApk(
        downloadUrl: String,
        destinationFile: File,
        onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        var currentUrl = downloadUrl
        var redirects = 0
        val maxRedirects = 8
        var connection: HttpURLConnection? = null
        val tempFile = File(destinationFile.parentFile, "${destinationFile.name}.tmp")

        try {
            destinationFile.parentFile?.mkdirs()
            if (destinationFile.exists()) {
                destinationFile.delete()
            }
            if (tempFile.exists()) {
                tempFile.delete()
            }

            var reachedOk = false
            while (redirects < maxRedirects && !reachedOk) {
                val url = URL(currentUrl)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "FainApp")
                    setRequestProperty("Accept", "application/octet-stream, */*")
                }
                when (connection.responseCode) {
                    in 300..399 -> {
                        val newUrl = connection.getHeaderField("Location")
                        connection.disconnect()
                        connection = null
                        if (newUrl.isNullOrBlank()) {
                            return@withContext false
                        }
                        currentUrl = if (newUrl.startsWith("http://") || newUrl.startsWith("https://")) {
                            newUrl
                        } else {
                            URL(url, newUrl).toString()
                        }
                        redirects++
                    }
                    HttpURLConnection.HTTP_OK -> reachedOk = true
                    else -> {
                        connection.disconnect()
                        connection = null
                        return@withContext false
                    }
                }
            }

            if (!reachedOk) {
                Log.w("UpdateChecker", "Too many redirects while downloading APK")
                return@withContext false
            }

            val conn = connection ?: return@withContext false
            val totalBytes = conn.contentLengthLong
            var downloadedBytes = 0L

            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var bytesRead: Int
                    var lastProgressUpdate = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        ensureActive()
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        val now = System.currentTimeMillis()
                        if (now - lastProgressUpdate > 100 || downloadedBytes == totalBytes) {
                            lastProgressUpdate = now
                            onProgress(downloadedBytes, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            if (tempFile.renameTo(destinationFile)) {
                true
            } else {
                tempFile.copyTo(destinationFile, overwrite = true)
                tempFile.delete()
                true
            }
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            Log.e("UpdateChecker", "Download APK error", e)
            tempFile.delete()
            false
        } finally {
            connection?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun installApk(context: Context, apkFile: File) {
        try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("UpdateChecker", "Install APK error", e)
        }
    }
}
