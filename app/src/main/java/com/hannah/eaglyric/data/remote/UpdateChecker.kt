package com.hannah.eaglyric.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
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
     * Downloads the APK on the IO dispatcher then immediately launches
     * the system package installer. Call this from a coroutine scope.
     * Returns true on success, false on failure.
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

            val connection = URL(apkUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            connection.connect()

            val totalBytes = connection.contentLength
            var downloadedBytes = 0

            connection.inputStream.use { input ->
                apkFile.outputStream().use { output ->
                    val buffer = ByteArray(8 * 1024)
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