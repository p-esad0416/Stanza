package com.hannah.eaglyric.data.remote

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hannah.eaglyric.EaglyricApplication

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? EaglyricApplication ?: return Result.failure()
        val repository = app.container.repository
        val success = repository.syncWithCloud()
        return if (success) Result.success() else Result.retry()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "eaglyric_cloud_sync"
    }
}
