package com.hannah.eaglyric.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.app.DownloadManager
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URL

/**
 * Checks for app updates hosted on GitHub Releases.
 *
 * Place a version.json file at the raw URL below in your GitHub repo:
 *   https://raw.githubusercontent.com/p-esad0416/Stanza/main/version.json
 *
 * version.json format:
 * {
 *   "versionCode": 2,
 *   "versionName": "1.1",
 *   "changelog": "Bug fixes and performance improvements.",
 *   "apkUrl": "https://github.com/p-esad0416/Stanza/releases/download/v1.1/stanza-v1.1.apk",
 *   "mandatory": false
 * }
 */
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
     * Downloads the APK using DownloadManager (shows system notification).
     * Call [launchInstaller] separately once the download completes.
     *
     * Returns the DownloadManager download ID so the caller can track completion
     * via ACTION_DOWNLOAD_COMPLETE broadcast or DownloadManager query.
     */
    fun downloadApk(context: Context, apkUrl: String): Long {
        val apkDir = File(context.cacheDir, "apk_downloads").apply { mkdirs() }
        val apkFile = File(apkDir, "stanza-update.apk")
        // Remove stale partial download if present
        if (apkFile.exists()) apkFile.delete()

        val request = DownloadManager.Request(Uri.parse(apkUrl))
            .setTitle("Stanza Update")
            .setDescription("Downloading update…")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationUri(Uri.fromFile(apkFile))
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return dm.enqueue(request)
    }

    /**
     * Returns the expected APK file path in cache for use after download completes.
     */
    fun getApkFile(context: Context): File =
        File(File(context.cacheDir, "apk_downloads"), "stanza-update.apk")

    fun launchInstaller(context: Context, apkFile: File) {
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
