package com.hannah.eaglyric.data.remote

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object UpdateChecker {

    private const val VERSION_JSON_URL =
        "https://raw.githubusercontent.com/p-esad0416/Stanza/main/version.json"

    private val lenientJson = Json { ignoreUnknownKeys = true }

    @Serializable
    data class VersionInfo(
        val versionCode: Int,
        val versionName: String,
        val changelog: String = "",
        val apkUrl: String,
        val mandatory: Boolean = false
    )

    sealed class UpdateResult {
        data object UpToDate : UpdateResult()
        data class UpdateAvailable(val info: VersionInfo) : UpdateResult()
        data class Error(val message: String) : UpdateResult()
    }

    suspend fun checkForUpdate(currentVersionCode: Int): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val json = URL(VERSION_JSON_URL).readText(Charsets.UTF_8)
            val info = lenientJson.decodeFromString<VersionInfo>(json)
            if (info.versionCode > currentVersionCode) {
                UpdateResult.UpdateAvailable(info)
            } else {
                UpdateResult.UpToDate
            }
        } catch (e: Exception) {
            UpdateResult.Error(e.message ?: "Unknown error")
        }
    }

    /**
     * Downloads the APK following redirects (GitHub releases redirect to CDN),
     * writes it to cache, then launches the system installer.
     */
    suspend fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val apkDir = File(context.cacheDir, "apk_downloads").apply { mkdirs() }
            val apkFile = File(apkDir, "stanza-update.apk")
            if (apkFile.exists()) apkFile.delete()

            // Follow redirects manually so we always land on the actual file
            var currentUrl = apkUrl
            var connection: HttpURLConnection
            var redirectCount = 0
            while (true) {
                connection = URL(currentUrl).openConnection() as HttpURLConnection
                connection.connectTimeout = 15_000
                connection.readTimeout = 120_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Accept", "application/octet-stream")
                connection.connect()

                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location") ?: break
                    connection.disconnect()
                    currentUrl = location
                    redirectCount++
                    if (redirectCount > 10) break
                } else {
                    break
                }
            }

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                connection.disconnect()
                return@withContext false
            }

            val totalBytes = connection.contentLength
            var downloadedBytes = 0

            connection.inputStream.use { input ->
                apkFile.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var bytes: Int
                    while (input.read(buffer).also { bytes = it } != -1) {
                        output.write(buffer, 0, bytes)
                        downloadedBytes += bytes
                        if (totalBytes > 0) {
                            onProgress((downloadedBytes * 100 / totalBytes))
                        }
                    }
                }
            }
            connection.disconnect()

            // Sanity check — a valid APK is at minimum a few KB
            if (apkFile.length() < 1024) {
                apkFile.delete()
                return@withContext false
            }

            withContext(Dispatchers.Main) {
                launchInstaller(context, apkFile)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun launchInstaller(context: Context, apkFile: File) {
        if (!apkFile.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}