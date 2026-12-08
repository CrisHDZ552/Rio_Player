package com.example.rio_player.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.rio_player.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ReleaseChangelogEntry(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val changelog: String,
    val publishedAt: String = ""
)

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val changelog: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String,
    val publishedAt: String = "",
    val includedReleases: List<ReleaseChangelogEntry> = emptyList()
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val release: ReleaseInfo,
        val currentVersion: String
    ) : UpdateCheckResult()

    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String
    ) : UpdateCheckResult()

    data object NotConfigured : UpdateCheckResult()

    data class NetworkBlocked(
        val reason: NetworkBlockReason,
        val message: String
    ) : UpdateCheckResult()

    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdateManager {

    // Cambia estos dos valores por tu usuario y repositorio público de GitHub.
    // También puedes configurarlo en tiempo real desde Ajustes -> Actualizaciones de la App.
    const val DEFAULT_GITHUB_OWNER = "CrisHDZ552"
    const val DEFAULT_GITHUB_REPO = "Rio_Player"

    private const val PREFS_NAME = "rio_player_updates_prefs"
    private const val KEY_GITHUB_REPO_PATH = "github_repo_path"
    private const val KEY_AUTO_CHECK_ENABLED = "auto_check_updates_enabled"
    private const val UPDATES_SUBDIR = "updates"
    private const val MAX_REDIRECTS = 6

    fun getGitHubRepoPath(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_GITHUB_REPO_PATH, null)?.trim()
        if (!saved.isNullOrBlank()) return saved
        return "$DEFAULT_GITHUB_OWNER/$DEFAULT_GITHUB_REPO"
    }

    fun saveGitHubRepoPath(context: Context, rawPath: String) {
        val normalized = normalizeRepoPath(rawPath)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GITHUB_REPO_PATH, normalized).apply()
    }

    fun isAutoCheckEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_CHECK_ENABLED, true)
    }

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_CHECK_ENABLED, enabled).apply()
    }

    private fun normalizeRepoPath(input: String): String {
        val trimmed = input.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        return trimmed
    }

    private fun resolveOwnerAndRepo(context: Context): Pair<String, String>? {
        val normalized = normalizeRepoPath(getGitHubRepoPath(context))
        val parts = normalized.split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0]
        val repo = parts[1]
        if (owner.equals("TU_USUARIO_GITHUB", ignoreCase = true) || owner.isBlank() || repo.isBlank()) {
            return null
        }
        return owner to repo
    }

    fun getInstalledVersionName(context: Context): String {
        return try {
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pInfo.versionName ?: BuildConfig.VERSION_NAME
        } catch (_: Exception) {
            BuildConfig.VERSION_NAME
        }
    }

    fun getInstalledVersionCode(context: Context): Long {
        return try {
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pInfo.longVersionCode
        } catch (_: Exception) {
            1L
        }
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckResult {
        val networkDecision = NetworkUsageManager.checkNetworkAllowed(context)
        if (networkDecision is NetworkAccessDecision.Blocked) {
            return UpdateCheckResult.NetworkBlocked(
                reason = networkDecision.reason,
                message = NetworkUsageManager.getBlockedMessage(context, networkDecision.reason)
            )
        }
        val ownerRepo = resolveOwnerAndRepo(context) ?: return UpdateCheckResult.NotConfigured
        val (owner, repo) = ownerRepo
        val currentVersion = getInstalledVersionName(context)
        val currentCode = getInstalledVersionCode(context)
        return checkForUpdateForRepo(
            owner = owner,
            repo = repo,
            currentVersion = currentVersion,
            currentCode = currentCode,
            context = context
        )
    }

    private data class ParsedGitHubRelease(
        val tagName: String,
        val versionName: String,
        val releaseTitle: String,
        val changelog: String,
        val publishedAt: String,
        val htmlUrl: String,
        val isDraft: Boolean,
        val isPrerelease: Boolean,
        val apkDownloadUrl: String,
        val apkFileName: String,
        val apkSizeBytes: Long,
        val versionCodeFromBody: Long?
    )

    private fun parseGitHubReleaseJson(json: JSONObject, owner: String, repo: String): ParsedGitHubRelease? {
        val tagName = json.optString("tag_name", "").trim()
        if (tagName.isBlank()) return null

        val cleanVersion = tagName.removePrefix("v").removePrefix("V")
        val releaseTitle = json.optString("name", "").trim().ifBlank { "Versión $tagName" }
        val changelog = json.optString("body", "").trim().ifBlank { "Mejoras generales y corrección de errores." }
        val publishedAt = json.optString("published_at", "").trim()
        val htmlUrl = json.optString("html_url", "https://github.com/$owner/$repo/releases")
        val isDraft = json.optBoolean("draft", false)
        val isPrerelease = json.optBoolean("prerelease", false)

        val assets = json.optJSONArray("assets")
        var apkUrl = ""
        var apkName = "${repo.lowercase()}_update.apk"
        var apkSize = 0L

        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val contentType = asset.optString("content_type", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                if (downloadUrl.isNotBlank() &&
                    (name.endsWith(".apk", ignoreCase = true) ||
                        contentType.equals("application/vnd.android.package-archive", ignoreCase = true))
                ) {
                    apkUrl = downloadUrl
                    apkName = name.ifBlank { "${repo.lowercase()}_update.apk" }
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        return ParsedGitHubRelease(
            tagName = tagName,
            versionName = cleanVersion,
            releaseTitle = releaseTitle,
            changelog = changelog,
            publishedAt = publishedAt,
            htmlUrl = htmlUrl,
            isDraft = isDraft,
            isPrerelease = isPrerelease,
            apkDownloadUrl = apkUrl,
            apkFileName = apkName,
            apkSizeBytes = apkSize,
            versionCodeFromBody = extractVersionCodeFromChangelog(changelog)
        )
    }

    private fun isParsedReleaseNewer(
        release: ParsedGitHubRelease,
        currentVersion: String,
        currentCode: Long
    ): Boolean = when {
        release.versionCodeFromBody != null && release.versionCodeFromBody > currentCode -> true
        release.versionCodeFromBody != null && release.versionCodeFromBody < currentCode -> false
        else -> isVersionNewer(remoteVersion = release.versionName, currentVersion = currentVersion)
    }

    suspend fun checkForUpdateForRepo(
        owner: String,
        repo: String,
        currentVersion: String = "0.0.0",
        currentCode: Long = 0L,
        forceAvailableIfFound: Boolean = false,
        context: Context? = null
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val networkDecision = NetworkUsageManager.checkNetworkAllowed(context)
        if (networkDecision is NetworkAccessDecision.Blocked) {
            return@withContext UpdateCheckResult.NetworkBlocked(
                reason = networkDecision.reason,
                message = NetworkUsageManager.getBlockedMessage(context, networkDecision.reason)
            )
        }
        // Fetch up to 30 releases so we can show all accumulated changelogs between the installed version and the latest
        val apiUrl = "https://api.github.com/repos/$owner/$repo/releases?per_page=30"
        var connection: HttpURLConnection? = null
        try {
            connection = openConnectionFollowingRedirects(apiUrl, isJsonApi = true)
            val responseCode = connection.responseCode

            if (responseCode == 404) {
                return@withContext UpdateCheckResult.Error(
                    "No se encontró ninguna actualización publicada disponible."
                )
            }
            if (responseCode == 403) {
                return@withContext UpdateCheckResult.Error(
                    "Se alcanzó temporalmente el límite de consultas del servidor. Intenta de nuevo en unos minutos."
                )
            }
            if (responseCode !in 200..299) {
                return@withContext UpdateCheckResult.Error("Error del servidor de actualizaciones (HTTP $responseCode).")
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(bodyText)
            val allParsed = mutableListOf<ParsedGitHubRelease>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                parseGitHubReleaseJson(obj, owner, repo)?.let { allParsed.add(it) }
            }

            val publishedReleases = allParsed.filter { !it.isDraft && !it.isPrerelease }
                .ifEmpty { allParsed.filter { !it.isDraft } }

            if (publishedReleases.isEmpty()) {
                return@withContext UpdateCheckResult.Error(
                    "No se encontró ninguna actualización publicada disponible."
                )
            }

            // Pick the highest version as the target latest release
            val sortedReleases = publishedReleases.sortedWith { a, b ->
                when {
                    isVersionNewer(a.versionName, b.versionName) -> -1
                    isVersionNewer(b.versionName, a.versionName) -> 1
                    else -> b.publishedAt.compareTo(a.publishedAt)
                }
            }

            val latest = sortedReleases.first()
            if (latest.apkDownloadUrl.isBlank()) {
                return@withContext UpdateCheckResult.Error(
                    "Se encontró la versión ${latest.tagName}, pero no tiene ningún archivo de instalación disponible."
                )
            }

            val isNewer = if (forceAvailableIfFound) {
                true
            } else {
                isParsedReleaseNewer(latest, currentVersion, currentCode)
            }

            if (isNewer) {
                val missedEntries = if (forceAvailableIfFound && currentVersion == "0.0.0") {
                    listOf(
                        ReleaseChangelogEntry(
                            tagName = latest.tagName,
                            versionName = latest.versionName,
                            releaseTitle = latest.releaseTitle,
                            changelog = latest.changelog,
                            publishedAt = latest.publishedAt
                        )
                    )
                } else {
                    sortedReleases
                        .filter { isParsedReleaseNewer(it, currentVersion, currentCode) }
                        .map {
                            ReleaseChangelogEntry(
                                tagName = it.tagName,
                                versionName = it.versionName,
                                releaseTitle = it.releaseTitle,
                                changelog = it.changelog,
                                publishedAt = it.publishedAt
                            )
                        }
                        .ifEmpty {
                            listOf(
                                ReleaseChangelogEntry(
                                    tagName = latest.tagName,
                                    versionName = latest.versionName,
                                    releaseTitle = latest.releaseTitle,
                                    changelog = latest.changelog,
                                    publishedAt = latest.publishedAt
                                )
                            )
                        }
                }

                UpdateCheckResult.UpdateAvailable(
                    release = ReleaseInfo(
                        tagName = latest.tagName,
                        versionName = latest.versionName,
                        releaseTitle = latest.releaseTitle,
                        changelog = latest.changelog,
                        apkDownloadUrl = latest.apkDownloadUrl,
                        apkFileName = latest.apkFileName,
                        apkSizeBytes = latest.apkSizeBytes,
                        htmlUrl = latest.htmlUrl,
                        publishedAt = latest.publishedAt,
                        includedReleases = missedEntries
                    ),
                    currentVersion = currentVersion
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestVersion = latest.versionName
                )
            }
        } catch (e: NetworkPolicyBlockedException) {
            UpdateCheckResult.NetworkBlocked(
                reason = e.reason,
                message = e.message ?: NetworkUsageManager.getBlockedMessage(context, e.reason)
            )
        } catch (e: Exception) {
            val detail = e.localizedMessage ?: "sin conexión a internet"
            UpdateCheckResult.Error("No se pudo conectar con el servidor de actualizaciones ($detail).")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadUpdateApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val networkDecision = NetworkUsageManager.checkNetworkAllowed(context)
        if (networkDecision is NetworkAccessDecision.Blocked) {
            return@withContext Result.failure(
                NetworkPolicyBlockedException(
                    reason = networkDecision.reason,
                    message = NetworkUsageManager.getBlockedMessage(context, networkDecision.reason)
                )
            )
        }
        var connection: HttpURLConnection? = null
        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply {
            if (!exists()) mkdirs()
        }

        // Limpia APKs anteriores en caché antes de descargar el nuevo
        updatesDir.listFiles()?.forEach { oldFile ->
            runCatching { oldFile.delete() }
        }

        val safeFileName = release.apkFileName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
        val targetFile = File(updatesDir, safeFileName)

        try {
            connection = openConnectionFollowingRedirects(release.apkDownloadUrl, isJsonApi = false)
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@withContext Result.failure(Exception("Error al descargar el APK (HTTP $responseCode)."))
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloadedBytes = 0L
            var lastReportedProgress = -1

            BufferedInputStream(connection.inputStream).use { input ->
                val header = ByteArray(4)
                val headerRead = readFully(input, header)
                // Un APK es un archivo ZIP válido: debe iniciar con PK\x03\x04
                if (headerRead < 4 ||
                    header[0] != 0x50.toByte() ||
                    header[1] != 0x4B.toByte() ||
                    header[2] != 0x03.toByte() ||
                    header[3] != 0x04.toByte()
                ) {
                    return@withContext Result.failure(
                        Exception("El archivo descargado no es un APK válido.")
                    )
                }

                FileOutputStream(targetFile).use { output ->
                    output.write(header, 0, headerRead)
                    downloadedBytes += headerRead

                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val bytesRead = input.read(buffer)
                        if (bytesRead == -1) break
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        if (totalBytes > 0L) {
                            val progress = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (progress != lastReportedProgress) {
                                lastReportedProgress = progress
                                withContext(Dispatchers.Main) {
                                    onProgress(progress)
                                }
                            }
                        } else if (lastReportedProgress == -1) {
                            lastReportedProgress = -2
                            withContext(Dispatchers.Main) {
                                onProgress(-1)
                            }
                        }
                    }
                    output.flush()
                }
            }

            withContext(Dispatchers.Main) {
                onProgress(100)
            }
            Result.success(targetFile)
        } catch (e: Exception) {
            runCatching { targetFile.delete() }
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openUnknownSourcesSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun openConnectionFollowingRedirects(
        startUrl: String,
        isJsonApi: Boolean
    ): HttpURLConnection {
        NetworkUsageManager.requireNetworkAllowed()
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS) {
            NetworkUsageManager.requireNetworkAllowed()
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = if (isJsonApi) 15_000 else 60_000
                setRequestProperty("User-Agent", "RioPlayer-Android-Updater")
                if (isJsonApi) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirección HTTP sin destino.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Demasiadas redirecciones al conectar con el servidor.")
    }

    private fun readFully(input: BufferedInputStream, target: ByteArray): Int {
        var offset = 0
        while (offset < target.size) {
            val read = input.read(target, offset, target.size - offset)
            if (read == -1) break
            offset += read
        }
        return offset
    }

    private fun extractVersionCodeFromChangelog(changelog: String): Long? {
        val regex = Regex("""versionCode\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE)
        return regex.find(changelog)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    internal fun isVersionNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteClean = remoteVersion.trim().removePrefix("v").removePrefix("V")
        val currentClean = currentVersion.trim().removePrefix("v").removePrefix("V")
        if (remoteClean.equals(currentClean, ignoreCase = true)) return false

        val remoteParts = parseVersionParts(remoteClean)
        val currentParts = parseVersionParts(currentClean)

        val maxNums = maxOf(remoteParts.numbers.size, currentParts.numbers.size)
        for (i in 0 until maxNums) {
            val r = remoteParts.numbers.getOrElse(i) { 0 }
            val c = currentParts.numbers.getOrElse(i) { 0 }
            if (r != c) return r > c
        }

        // Si los números son iguales (ej. 0.1.0 vs 0.1.0_Alpha), estable > rc > beta > alpha
        return remoteParts.stageRank > currentParts.stageRank
    }

    private data class ParsedVersion(val numbers: List<Int>, val stageRank: Int)

    private fun parseVersionParts(raw: String): ParsedVersion {
        val match = Regex("""^(\d+(?:\.\d+)*)(.*)$""").find(raw)
        val numericSegment = match?.groupValues?.getOrNull(1).orEmpty()
        val suffix = match?.groupValues?.getOrNull(2).orEmpty().lowercase()

        val numbers = numericSegment
            .split(".")
            .mapNotNull { it.toIntOrNull() }
            .ifEmpty { listOf(0) }

        val stageRank = when {
            suffix.isBlank() -> 4
            suffix.contains("rc") -> 3
            suffix.contains("beta") -> 2
            suffix.contains("alpha") -> 1
            else -> 0
        }
        return ParsedVersion(numbers, stageRank)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    /**
     * Converts GitHub ISO-8601 date (e.g. "2026-11-29T18:30:00Z") into a readable Spanish label ("29 nov 2026").
     */
    fun formatReleaseDate(isoDate: String): String {
        val datePart = isoDate.trim().take(10)
        val parts = datePart.split("-")
        if (parts.size != 3) return ""
        val year = parts[0]
        val monthIdx = parts[1].toIntOrNull() ?: return ""
        val day = parts[2].toIntOrNull() ?: return ""
        val months = listOf(
            "ene", "feb", "mar", "abr", "may", "jun",
            "jul", "ago", "sep", "oct", "nov", "dic"
        )
        val monthLabel = months.getOrNull(monthIdx - 1) ?: return ""
        return "$day $monthLabel $year"
    }
}
