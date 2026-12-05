package com.plainhome.launcher.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import com.plainhome.launcher.R
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Checks public GitHub Releases for newer signed APKs and downloads them into app cache.
 */
class GitHubAppUpdater(context: Context) {

    sealed interface CheckResult {
        data class UpdateAvailable(val release: ReleaseInfo) : CheckResult
        data object UpToDate : CheckResult
        data class Error(val messageResId: Int) : CheckResult
    }

    sealed interface DownloadResult {
        data class Ready(val apkFile: File) : DownloadResult
        data class Error(val messageResId: Int) : DownloadResult
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    @Volatile
    private var isShutdown = false

    fun checkForUpdate(currentVersion: String, callback: (CheckResult) -> Unit) {
        if (isShutdown) return
        executor.execute {
            val result = fetchLatestRelease(currentVersion)
            mainHandler.post {
                if (!isShutdown) {
                    callback(result)
                }
            }
        }
    }

    fun downloadApk(release: ReleaseInfo, callback: (DownloadResult) -> Unit) {
        if (isShutdown) return
        executor.execute {
            val result = performDownload(release)
            mainHandler.post {
                if (!isShutdown) {
                    callback(result)
                }
            }
        }
    }

    fun shutdown() {
        isShutdown = true
        executor.shutdownNow()
    }

    private fun fetchLatestRelease(currentVersion: String): CheckResult {
        var connection: HttpURLConnection? = null
        return try {
            connection = openHttpsConnection(LATEST_RELEASE_API_URL, acceptHeader = "application/vnd.github+json")
            val status = connection.responseCode
            if (status !in 200..299) {
                return CheckResult.Error(R.string.updates_error_network)
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val release = ReleaseParser.parseLatestRelease(body)
                ?: return CheckResult.Error(R.string.updates_error_parse)
            if (ReleaseParser.isNewerVersion(release.tagName, currentVersion)) {
                CheckResult.UpdateAvailable(release)
            } else {
                CheckResult.UpToDate
            }
        } catch (_: IOException) {
            CheckResult.Error(R.string.updates_error_network)
        } finally {
            connection?.disconnect()
        }
    }

    private fun performDownload(release: ReleaseInfo): DownloadResult {
        if (!ReleaseParser.isAllowedDownloadUrl(release.apkDownloadUrl)) {
            return DownloadResult.Error(R.string.updates_error_download)
        }
        val updatesDir = File(appContext.cacheDir, UPDATES_DIR).apply { mkdirs() }
        updatesDir.listFiles()?.forEach { it.delete() }

        val tempFile = File(updatesDir, "plainhome-update.apk.tmp")
        val finalFile = File(updatesDir, "plainhome-update.apk")

        var connection: HttpURLConnection? = null
        return try {
            connection = openConnectionFollowingHttpsRedirects(release.apkDownloadUrl)
            if (connection.responseCode !in 200..299) {
                return DownloadResult.Error(R.string.updates_error_download)
            }
            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output, BUFFER_SIZE)
                }
            }
            if (!tempFile.renameTo(finalFile) || finalFile.length() <= 0L) {
                tempFile.delete()
                return DownloadResult.Error(R.string.updates_error_download)
            }
            DownloadResult.Ready(finalFile)
        } catch (_: IOException) {
            tempFile.delete()
            DownloadResult.Error(R.string.updates_error_download)
        } finally {
            connection?.disconnect()
        }
    }

    private fun openConnectionFollowingHttpsRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        for (hop in 0 until MAX_REDIRECTS) {
            val conn = openHttpsConnection(currentUrl, acceptHeader = "application/octet-stream")
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Missing redirect location")
                }
                val resolved = URL(URL(currentUrl), location).toString()
                if (!ReleaseParser.isAllowedDownloadUrl(resolved)) {
                    throw IOException("Blocked untrusted redirect host")
                }
                currentUrl = resolved
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects")
    }

    private fun openHttpsConnection(urlString: String, acceptHeader: String): HttpURLConnection {
        if (!ReleaseParser.isAllowedDownloadUrl(urlString)) {
            throw IOException("Untrusted update URL")
        }
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", acceptHeader)
            setRequestProperty("User-Agent", "PlainHome-Android")
        }
        return conn
    }

    companion object {
        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/UmangMishra512/Plainhome/releases/latest"

        private const val UPDATES_DIR = "updates"
        private const val BUFFER_SIZE = 8192
        private const val MAX_REDIRECTS = 5
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 30_000

        fun createInstallIntent(context: Context, apkFile: File): Intent {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        fun createUnknownSourcesIntent(context: Context): Intent =
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
            }
    }
}
