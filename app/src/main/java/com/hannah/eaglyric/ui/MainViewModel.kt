package com.hannah.eaglyric.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hannah.eaglyric.BuildConfig
import com.hannah.eaglyric.data.local.HistorySummaryRow
import com.hannah.eaglyric.data.local.UploadQueueCounts
import com.hannah.eaglyric.data.local.UserPreferencesRepository
import com.hannah.eaglyric.data.remote.UpdateChecker
import com.hannah.eaglyric.data.repository.SongSaveResult
import com.hannah.eaglyric.data.repository.WorshipRepository
import com.hannah.eaglyric.model.AdminSession
import com.hannah.eaglyric.model.CustomSlideEntry
import com.hannah.eaglyric.model.LanguageFilter
import com.hannah.eaglyric.model.LineupCompletionSnapshot
import com.hannah.eaglyric.model.LiveMode
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.MoodFilter
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SongWithCustomization
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val activeLineup: List<SongWithCustomization> = emptyList(),
    val filteredSongs: List<SongWithCustomization> = emptyList(),
    val filteredSongCount: Int = 0,
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val pageSize: Int = MainViewModel.PAGE_SIZE,
    val historySongs: List<SongWithCustomization> = emptyList(),
    val historySongCount: Int = 0,
    val historyTotalLeads: Int = 0,
    val hasMoreHistory: Boolean = false,
    val totalSongCount: Int = 0,
    val searchQuery: String = "",
    val moodFilter: MoodFilter = MoodFilter.ALL,
    val languageFilter: LanguageFilter = LanguageFilter.ALL,
    val preferredLiveMode: LiveMode = LiveMode.SLIDE_DECK,
    val isSyncing: Boolean = false,
    val pendingUploadCount: Int = 0,
    val failedUploadCount: Int = 0,
    val firebaseConfigured: Boolean = false,
    val adminSession: AdminSession = AdminSession(),
    val showUndoBanner: Boolean = false,
    val isDarkTheme: Boolean = false,
    val updateInfo: UpdateChecker.VersionInfo? = null,
    val isSuperAdmin: Boolean = false,
    val autoUpdateEnabled: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: WorshipRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val moodFilter = MutableStateFlow(MoodFilter.ALL)
    private val languageFilter = MutableStateFlow(LanguageFilter.ALL)
    private val currentPage = MutableStateFlow(1)
    private val historyLimit = MutableStateFlow(HISTORY_PAGE_SIZE)

    private val isSyncing = MutableStateFlow(false)
    private val _updateInfo = MutableStateFlow<UpdateChecker.VersionInfo?>(null)
    private val pendingUndoSnapshot = MutableStateFlow<LineupCompletionSnapshot?>(null)
    private val _adminAuthBusy = MutableStateFlow(false)
    private val _adminAuthError = MutableStateFlow<String?>(null)
    private var undoTimerJob: Job? = null

    val adminSession: StateFlow<AdminSession> = repository.adminSession
    val adminAuthBusy: StateFlow<Boolean> = _adminAuthBusy.asStateFlow()
    val adminAuthError: StateFlow<String?> = _adminAuthError.asStateFlow()

    val updateInfo: StateFlow<UpdateChecker.VersionInfo?> = _updateInfo.asStateFlow()

    val lyricFontSizeSp: StateFlow<Float> = repository.lyricFontSizeSp
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferencesRepository.DEFAULT_FONT_SIZE_SP
        )

    val preferredLiveMode: StateFlow<LiveMode> = repository.preferredLiveMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LiveMode.SLIDE_DECK
        )

    val activeLineup: StateFlow<List<SongWithCustomization>> = repository.activeLineup
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val isDarkTheme: StateFlow<Boolean> = repository.isDarkTheme
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    private data class LibraryFilterCriteria(
        val query: String,
        val mood: MoodFilter,
        val language: LanguageFilter
    )

    private data class LibraryQuerySpec(
        val criteria: LibraryFilterCriteria,
        val page: Int
    )

    private data class LibraryPageResult(
        val criteria: LibraryFilterCriteria,
        val songs: List<SongWithCustomization>,
        val matchingCount: Int,
        val currentPage: Int,
        val totalPages: Int
    )

    private data class HistoryPageResult(
        val songs: List<SongWithCustomization>,
        val summary: HistorySummaryRow
    )

    private data class CountsMeta(
        val totalSongCount: Int,
        val uploadCounts: UploadQueueCounts,
        val liveMode: LiveMode
    )

    private data class ExtraUiMeta(
        val syncing: Boolean,
        val undoSnapshot: LineupCompletionSnapshot?,
        val darkTheme: Boolean,
        val adminSession: AdminSession,
        val autoUpdateEnabled: Boolean
    )

    private val filterCriteriaFlow = combine(
        searchQuery,
        moodFilter,
        languageFilter
    ) { query, mood, language ->
        LibraryFilterCriteria(
            query = query,
            mood = mood,
            language = language
        )
    }.distinctUntilChanged()

    // Zero-debounce SQL-backed reactive stream: 15 songs per page, instant 1-letter search including author
    private val pagedLibraryFlow: Flow<LibraryPageResult> = combine(
        filterCriteriaFlow,
        currentPage
    ) { criteria, page ->
        LibraryQuerySpec(criteria = criteria, page = page.coerceAtLeast(1))
    }
        .distinctUntilChanged()
        .flatMapLatest { spec ->
            val c = spec.criteria
            val offset = (spec.page - 1) * PAGE_SIZE
            combine(
                repository.observeFilteredSongsPaged(
                    query = c.query,
                    moodFilter = c.mood,
                    languageFilter = c.language,
                    limit = PAGE_SIZE,
                    offset = offset
                ),
                repository.observeFilteredSongCount(
                    query = c.query,
                    moodFilter = c.mood,
                    languageFilter = c.language
                )
            ) { songs, matchingCount ->
                val totalPages = ((matchingCount + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
                if (songs.isEmpty() && matchingCount > 0 && spec.page > totalPages) {
                    currentPage.value = totalPages
                }
                LibraryPageResult(
                    criteria = c,
                    songs = songs,
                    matchingCount = matchingCount,
                    currentPage = spec.page.coerceIn(1, totalPages),
                    totalPages = totalPages
                )
            }
        }

    private val pagedHistoryFlow: Flow<HistoryPageResult> = historyLimit
        .flatMapLatest { limit ->
            combine(
                repository.observeHistorySongsPaged(limit),
                repository.historySummary
            ) { songs, summary ->
                HistoryPageResult(songs = songs, summary = summary)
            }
        }

    private val countsFlow = combine(
        repository.totalSongCount,
        repository.uploadQueueCounts,
        repository.preferredLiveMode
    ) { totalCount, uploads, liveMode ->
        CountsMeta(
            totalSongCount = totalCount,
            uploadCounts = uploads,
            liveMode = liveMode
        )
    }

    private val extraUiMeta = combine(
        isSyncing,
        pendingUndoSnapshot,
        repository.isDarkTheme,
        repository.adminSession,
        repository.autoUpdateEnabled
    ) { syncing, undo, darkTheme, session, autoUpdate ->
        ExtraUiMeta(
            syncing = syncing,
            undoSnapshot = undo,
            darkTheme = darkTheme,
            adminSession = session,
            autoUpdateEnabled = autoUpdate
        )
    }

    val homeUiState: StateFlow<HomeUiState> = combine(
        pagedLibraryFlow,
        pagedHistoryFlow,
        repository.activeLineup,
        countsFlow,
        extraUiMeta
    ) { libraryPage, historyPage, lineup, countsMeta, meta ->
        val pendingUploads = if (meta.adminSession.isAdmin) countsMeta.uploadCounts.pendingCount else 0
        val failedUploads = if (meta.adminSession.isAdmin) countsMeta.uploadCounts.failedCount else 0

        HomeUiState(
            activeLineup = lineup,
            filteredSongs = libraryPage.songs,
            filteredSongCount = libraryPage.matchingCount,
            currentPage = libraryPage.currentPage,
            totalPages = libraryPage.totalPages,
            pageSize = PAGE_SIZE,
            historySongs = historyPage.songs,
            historySongCount = historyPage.summary.songCount,
            historyTotalLeads = historyPage.summary.totalLeads,
            hasMoreHistory = historyPage.songs.size < historyPage.summary.songCount,
            totalSongCount = countsMeta.totalSongCount,
            searchQuery = libraryPage.criteria.query,
            moodFilter = libraryPage.criteria.mood,
            languageFilter = libraryPage.criteria.language,
            preferredLiveMode = countsMeta.liveMode,
            isSyncing = meta.syncing,
            pendingUploadCount = pendingUploads,
            failedUploadCount = failedUploads,
            firebaseConfigured = repository.isFirebaseConfigured(),
            adminSession = meta.adminSession,
            showUndoBanner = meta.undoSnapshot != null,
            isDarkTheme = meta.darkTheme,
            updateInfo = _updateInfo.value,
            isSuperAdmin = meta.adminSession.isSuperAdmin,
            autoUpdateEnabled = meta.autoUpdateEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(firebaseConfigured = repository.isFirebaseConfigured())
    )

    init {
        viewModelScope.launch {
            repository.seedStarterSongsIfFirstLaunch()
            repository.refreshAdminSession()
            refreshFromCloud()
        }
        viewModelScope.launch {
            val shouldCheck = repository.autoUpdateEnabled.first()
            if (shouldCheck) checkForUpdate()
        }
    }

    fun observeSong(songId: String): Flow<SongWithCustomization?> =
        repository.observeSong(songId)

    fun observeDuplicateExists(
        title: String,
        mood: SongMood?,
        language: SongLanguage?,
        excludeSongId: String? = null
    ): Flow<Boolean> = repository.observeDuplicateExists(
        title = title,
        mood = mood,
        language = language,
        excludeSongId = excludeSongId
    )

    fun getCachedSong(songId: String): SongWithCustomization? =
        homeUiState.value.filteredSongs.firstOrNull { it.id == songId }
            ?: activeLineup.value.firstOrNull { it.id == songId }
            ?: homeUiState.value.historySongs.firstOrNull { it.id == songId }

    /**
     * Personal and starter songs can always be edited on this device;
     * published songs can only be modified or deleted by a verified admin.
     */
    fun canEditMaster(song: SongWithCustomization, session: AdminSession = adminSession.value): Boolean {
        return !song.isPublished || session.isAdmin
    }

    fun setSearchQuery(query: String) {
        if (searchQuery.value != query) {
            currentPage.value = 1
            searchQuery.value = query
        }
    }

    fun setMoodFilter(filter: MoodFilter) {
        if (moodFilter.value != filter) {
            currentPage.value = 1
            moodFilter.value = filter
        }
    }

    fun setLanguageFilter(filter: LanguageFilter) {
        if (languageFilter.value != filter) {
            currentPage.value = 1
            languageFilter.value = filter
        }
    }

    fun setLibraryPage(page: Int) {
        val total = homeUiState.value.totalPages.coerceAtLeast(1)
        val target = page.coerceIn(1, total)
        if (currentPage.value != target) {
            currentPage.value = target
        }
    }

    fun loadMoreHistory() {
        val state = homeUiState.value
        if (state.hasMoreHistory && historyLimit.value <= state.historySongs.size) {
            historyLimit.value = (state.historySongs.size + HISTORY_PAGE_SIZE).coerceAtMost(
                state.historySongCount.coerceAtLeast(HISTORY_PAGE_SIZE)
            )
        }
    }

    fun clearAdminAuthError() {
        _adminAuthError.value = null
    }

    fun signInAdmin(email: String, password: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || password.isBlank()) {
            _adminAuthError.value = "Enter both your admin email and password."
            return
        }
        if (_adminAuthBusy.value) return
        viewModelScope.launch {
            _adminAuthBusy.value = true
            _adminAuthError.value = null
            try {
                val result = repository.signInAdmin(trimmedEmail, password)
                if (result.isFailure) {
                    _adminAuthError.value = result.exceptionOrNull()?.message ?: "Sign-in failed. Try again."
                } else {
                    refreshFromCloud()
                }
            } finally {
                _adminAuthBusy.value = false
            }
        }
    }

    fun recheckAdminRole() {
        if (_adminAuthBusy.value) return
        viewModelScope.launch {
            _adminAuthBusy.value = true
            _adminAuthError.value = null
            try {
                val session = repository.refreshAdminSession()
                if (session.isAdmin) {
                    refreshFromCloud()
                }
            } finally {
                _adminAuthBusy.value = false
            }
        }
    }

    fun signOutAdmin() {
        viewModelScope.launch {
            _adminAuthError.value = null
            repository.signOutAdmin()
        }
    }

    fun publishToAll() {
        if (!repository.isFirebaseConfigured() || isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            try {
                repository.publishToAll()
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun refreshFromCloud() {
        if (!repository.isFirebaseConfigured() || isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            try {
                repository.syncWithCloud()
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun createSong(
        title: String,
        author: String,
        slides: List<LyricSlide>,
        language: SongLanguage,
        mood: SongMood,
        publish: Boolean,
        onResult: (SongSaveResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createSong(
                title = title,
                author = author,
                slides = slides,
                language = language,
                mood = mood,
                publish = publish
            )
            if (result is SongSaveResult.Saved && publish) {
                refreshFromCloud()
            }
            onResult(result)
        }
    }

    fun updateMasterSong(
        songId: String,
        title: String,
        author: String,
        slides: List<LyricSlide>,
        language: SongLanguage,
        mood: SongMood,
        publish: Boolean,
        onResult: (SongSaveResult) -> Unit
    ) {
        viewModelScope.launch {
            val existingPublished = getCachedSong(songId)?.isPublished == true
            val result = repository.updateMasterSong(
                songId = songId,
                title = title,
                author = author,
                slides = slides,
                language = language,
                mood = mood,
                publish = publish
            )
            if (result is SongSaveResult.Saved && (publish || existingPublished)) {
                refreshFromCloud()
            }
            onResult(result)
        }
    }

    fun deleteMasterSong(songId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            val wasPublished = getCachedSong(songId)?.isPublished == true
            if (repository.deleteMasterSong(songId)) {
                if (wasPublished) {
                    refreshFromCloud()
                }
                onDeleted()
            }
        }
    }

    fun setCustomKey(songId: String, key: String?) {
        viewModelScope.launch {
            repository.setCustomKey(songId, key)
        }
    }

    fun setCustomSlides(songId: String, entries: List<CustomSlideEntry>?) {
        viewModelScope.launch {
            repository.setCustomSlides(songId, entries)
        }
    }

    fun resetCustomSlides(songId: String) {
        viewModelScope.launch {
            repository.resetCustomSlides(songId)
        }
    }

    fun toggleLineupMembership(song: SongWithCustomization) {
        viewModelScope.launch {
            repository.setInActiveLineup(song.id, !song.isInActiveLineup)
        }
    }

    fun removeFromLineup(songId: String) {
        viewModelScope.launch {
            repository.setInActiveLineup(songId, false)
        }
    }

    fun adjustFontSize(deltaSp: Float) {
        viewModelScope.launch {
            repository.adjustFontSize(deltaSp)
        }
    }

    fun setPreferredLiveMode(mode: LiveMode) {
        viewModelScope.launch {
            repository.setPreferredLiveMode(mode)
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            repository.toggleDarkTheme()
        }
    }

    fun completeActiveLineup(undoDurationMillis: Long = 8_000L, onCompleted: () -> Unit) {
        val currentIds = activeLineup.value.map { it.id }
        if (currentIds.isEmpty()) {
            onCompleted()
            return
        }
        viewModelScope.launch {
            val snapshot = repository.completeActiveLineup(currentIds)
            pendingUndoSnapshot.value = snapshot
            undoTimerJob?.cancel()
            if (undoDurationMillis > 0L) {
                undoTimerJob = viewModelScope.launch {
                    delay(undoDurationMillis)
                    pendingUndoSnapshot.value = null
                }
            }
            onCompleted()
        }
    }

    fun undoLineupCompletion() {
        val snapshot = pendingUndoSnapshot.value ?: return
        undoTimerJob?.cancel()
        pendingUndoSnapshot.value = null
        viewModelScope.launch {
            repository.undoLineupCompletion(snapshot)
        }
    }

    fun dismissUndoBanner() {
        undoTimerJob?.cancel()
        pendingUndoSnapshot.value = null
    }

    fun dismissUpdate() {
        _updateInfo.value = null
    }

    private fun checkForUpdate() {
        viewModelScope.launch {
            try {
                val result = UpdateChecker.checkForUpdate(BuildConfig.VERSION_CODE)
                if (result is UpdateChecker.UpdateResult.UpdateAvailable) {
                    _updateInfo.value = result.info
                }
            } catch (_: Exception) { }
        }
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoUpdateEnabled(enabled) }
    }

    fun createUserAccount(email: String, password: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch { onResult(repository.createUserAccount(email, password)) }
    }

    fun sendPasswordResetEmail(email: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onResult(repository.sendPasswordResetEmail(email)) }
    }

    fun grantAdminRole(uid: String, email: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onResult(repository.grantAdminRole(uid, email)) }
    }

    fun revokeAdminRole(uid: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onResult(repository.revokeAdminRole(uid)) }
    }

    suspend fun fetchAdminAccounts() = repository.fetchAdminAccounts()
    suspend fun fetchAuditLogs() = repository.fetchAuditLogs()
    suspend fun fetchContributeCounts() = repository.fetchContributeCounts()

    class Factory(private val repository: WorshipRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }

    companion object {
        const val PAGE_SIZE = 15
        const val HISTORY_PAGE_SIZE = 40
    }
}







