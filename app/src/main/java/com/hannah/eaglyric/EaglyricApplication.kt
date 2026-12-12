package com.hannah.eaglyric

import android.app.Application
import com.hannah.eaglyric.data.local.EaglyricDatabase
import com.hannah.eaglyric.data.local.UserPreferencesRepository
import com.hannah.eaglyric.data.remote.FirestoreSyncDataSource
import com.hannah.eaglyric.data.remote.SyncScheduler
import com.hannah.eaglyric.data.repository.WorshipRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: EaglyricDatabase = EaglyricDatabase.getInstance(application)
    val preferences: UserPreferencesRepository = UserPreferencesRepository(application)
    val remote: FirestoreSyncDataSource = FirestoreSyncDataSource(application)
    val syncScheduler: SyncScheduler = SyncScheduler(application)
    val repository: WorshipRepository = WorshipRepository(
        songDao = database.songDao(),
        prefs = preferences,
        remote = remote,
        syncScheduler = syncScheduler
    )
}

class EaglyricApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.seedStarterSongsIfFirstLaunch()
            container.repository.triggerBackgroundSync()
        }
    }
}
