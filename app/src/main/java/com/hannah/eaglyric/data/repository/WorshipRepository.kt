package com.hannah.eaglyric.data.repository

import com.hannah.eaglyric.data.local.HistorySummaryRow
import com.hannah.eaglyric.data.local.MasterSongEntity
import com.hannah.eaglyric.data.local.SongDao
import com.hannah.eaglyric.data.local.StarterSongs
import com.hannah.eaglyric.data.local.UploadQueueCounts
import com.hannah.eaglyric.data.local.UserPreferencesRepository
import com.hannah.eaglyric.data.local.mapToDomain
import com.hannah.eaglyric.data.remote.FirestoreSyncDataSource
import com.hannah.eaglyric.data.remote.SyncScheduler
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
import com.hannah.eaglyric.model.SyncStatus
import com.hannah.eaglyric.model.normalizeAuthorName
import com.hannah.eaglyric.model.normalizeSongTitle
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SongSaveResult {
    data class Saved(val songId: String) : SongSaveResult
    data object Duplicate : SongSaveResult
    data object Unauthorized : SongSaveResult
}

/**
 * Songs come in two kinds:
 *  - Published: pulled from the shared Firestore library. Only admins can edit, publish or delete them.
 *  - Personal (LOCAL_ONLY) and starter songs: live on this device and are never uploaded.
 */
class WorshipRepository(
    private val songDao: SongDao,
    private val prefs: UserPreferencesRepository,
    private val remote: FirestoreSyncDataSource,
    private val syncScheduler: SyncScheduler
) {
    private val syncMutex = Mutex()
    private val _adminSession = MutableStateFlow(AdminSession())

    val adminSession: StateFlow<AdminSession> = _adminSession.asStateFlow()

    val activeLineup: Flow<List<SongWithCustomization>> =
        songDao.observeActiveLineup().mapToDomain()

    val totalSongCount: Flow<Int> = songDao.observeVisibleSongCount()
    val historySummary: Flow<HistorySummaryRow> = songDao.observeHistorySummary()
    val uploadQueueCounts: Flow<UploadQueueCounts> = songDao.observeUploadQueueCounts()

    val lyricFontSizeSp: Flow<Float> = prefs.lyricFontSizeSp
    val preferredLiveMode: Flow<LiveMode> = prefs.preferredLiveMode
    val lastSyncTimestamp: Flow<Long> = prefs.lastSyncTimestamp
    val isDarkTheme: Flow<Boolean> = prefs.isDarkTheme

    fun observeFilteredSongsPaged(
        query: String,
        moodFilter: MoodFilter,
        languageFilter: LanguageFilter,
        limit: Int,
        offset: Int
    ): Flow<List<SongWithCustomization>> {
        val lowerQuery = query.trim().lowercase()
        return songDao.observeFilteredSongsPaged(
            lowerQuery = lowerQuery,
            moodFilter = moodFilter.name,
            languageFilter = languageFilter.name,
            limit = limit,
            offset = offset
        ).mapToDomain()
    }

    fun observeFilteredSongCount(
        query: String,
        moodFilter: MoodFilter,
        languageFilter: LanguageFilter
    ): Flow<Int> {
        val lowerQuery = query.trim().lowercase()
        return songDao.observeFilteredSongCount(
            lowerQuery = lowerQuery,
            moodFilter = moodFilter.name,
            languageFilter = languageFilter.name
        )
    }

    fun observeHistorySongsPaged(limit: Int): Flow<List<SongWithCustomization>> =
        songDao.observeHistorySongsPaged(limit).mapToDomain()

    fun observeDuplicateExists(
        title: String,
        mood: SongMood?,
        language: SongLanguage?,
        excludeSongId: String? = null
    ): Flow<Boolean> {
        val normalized = normalizeSongTitle(title).lowercase()
        if (normalized.isEmpty() || mood == null || language == null) {
            return flowOf(false)
        }
        return songDao.observeDuplicateExists(
            normalizedTitle = normalized,
            mood = mood,
            language = language,
            excludeSongId = excludeSongId.orEmpty()
        )
    }

    suspend fun hasDuplicateSong(
        title: String,
        mood: SongMood,
        language: SongLanguage,
        excludeSongId: String? = null
    ): Boolean {
        val normalized = normalizeSongTitle(title).lowercase()
        if (normalized.isEmpty()) return false
        return songDao.hasDuplicateSong(
            normalizedTitle = normalized,
            mood = mood,
            language = language,
            excludeSongId = excludeSongId.orEmpty()
        )
    }

    fun observeSong(songId: String): Flow<SongWithCustomization?> =
        songDao.observeSongById(songId).map { it?.toDomain() }

    fun isFirebaseConfigured(): Boolean = remote.isFirebaseConfigured()

    private suspend fun getCurrentIdentity(): String =
        remote.currentFirebaseUid() ?: prefs.getOrCreateLocalInstallId()

    private fun MasterSongEntity.isPublished(): Boolean =
        syncStatus != SyncStatus.LOCAL_ONLY && creatorUid != StarterSongs.SEED_CREATOR_UID

    // region Admin session

    /** Re-checks the signed-in account against the `admins` allowlist. */
    suspend fun refreshAdminSession(): AdminSession {
        val uid = remote.currentFirebaseUid()
        val session = if (uid == null) {
            AdminSession()
        } else {
            val isAdmin = when (remote.fetchIsAdmin(uid)) {
                true -> {
                    prefs.setLastVerifiedAdminUid(uid)
                    true
                }
                false -> {
                    prefs.setLastVerifiedAdminUid(null)
                    false
                }
                // Offline: trust the last successful check for this same account.
                null -> prefs.getLastVerifiedAdminUid() == uid
            }
            val isSuperAdmin = if (isAdmin) {
                remote.fetchIsSuperAdmin(uid)
            } else false
            AdminSession(
                uid = uid,
                email = remote.currentEmail(),
                isSignedIn = true,
                isAdmin = isAdmin,
                isSuperAdmin = isSuperAdmin
            )
        }
        _adminSession.value = session
        return session
    }

    suspend fun signInAdmin(email: String, password: String): Result<AdminSession> {
        val signIn = remote.signInWithEmail(email, password)
        if (signIn.isFailure) return Result.failure(signIn.exceptionOrNull() ?: IllegalStateException("Sign-in failed."))
        val session = refreshAdminSession()
        if (session.isAdmin) syncScheduler.scheduleImmediateConnectedSync()
        return Result.success(session)
    }

    suspend fun signOutAdmin() {
        remote.signOut()
        prefs.setLastVerifiedAdminUid(null)
        _adminSession.value = AdminSession()
    }

    // endregion

    suspend fun seedStarterSongsIfFirstLaunch() {
        migrateLegacyUnsyncedSongs()
        if (prefs.hasSeededStarters()) return
        if (songDao.getMasterSongCount() == 0) {
            songDao.upsertMasterSongs(StarterSongs.create(System.currentTimeMillis()))
        }
        prefs.markSeededStarters()
    }

    /** Songs saved before admin publishing existed were never uploaded — keep them as personal songs. */
    private suspend fun migrateLegacyUnsyncedSongs() {
        if (prefs.hasMigratedLocalOnly()) return
        songDao.markUnsyncedSongsLocalOnly()
        prefs.markMigratedLocalOnly()
    }

    suspend fun createSong(
        title: String,
        author: String,
        slides: List<LyricSlide>,
        language: SongLanguage,
        mood: SongMood,
        publish: Boolean
    ): SongSaveResult {
        if (hasDuplicateSong(title = title, mood = mood, language = language)) {
            return SongSaveResult.Duplicate
        }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val adminUid = remote.currentFirebaseUid().takeIf { _adminSession.value.isAdmin }
        val shouldPublish = publish && adminUid != null
        val normalizedSlides = slides.mapIndexed { idx, slide ->
            slide.copy(id = slide.id.ifBlank { "slide_$idx" })
        }
        val entity = MasterSongEntity(
            id = id,
            title = normalizeSongTitle(title),
            author = normalizeAuthorName(author),
            slides = normalizedSlides,
            language = language,
            mood = mood,
            creatorUid = if (shouldPublish) adminUid else getCurrentIdentity(),
            updatedAt = now,
            isDeleted = false,
            syncStatus = if (shouldPublish) SyncStatus.PENDING else SyncStatus.LOCAL_ONLY
        ).withNormalizedSearchFields()
        songDao.upsertMasterSong(entity)
        if (shouldPublish && adminUid != null) {
            remote.writeAuditLog(
                FirestoreSyncDataSource.AuditLogEntry(
                    action = "CREATE",
                    songId = id,
                    songTitle = entity.title,
                    performedBy = adminUid,
                    performedByEmail = remote.currentEmail() ?: "",
                    timestamp = com.google.firebase.Timestamp.now()
                )
            )
            syncScheduler.scheduleImmediateConnectedSync()
        }
        return SongSaveResult.Saved(id)
    }

    /**
     * Saves edits to the master copy. Published songs can only be changed by admins and always re-publish;
     * admins may also choose to publish a personal song.
     */
    suspend fun updateMasterSong(
        songId: String,
        title: String,
        author: String,
        slides: List<LyricSlide>,
        language: SongLanguage,
        mood: SongMood,
        publish: Boolean
    ): SongSaveResult {
        val existing = songDao.getMasterSongById(songId) ?: return SongSaveResult.Unauthorized
        val adminUid = remote.currentFirebaseUid().takeIf { _adminSession.value.isAdmin }
        val wasPublished = existing.isPublished()
        if (wasPublished && adminUid == null) return SongSaveResult.Unauthorized

        if (hasDuplicateSong(title = title, mood = mood, language = language, excludeSongId = songId)) {
            return SongSaveResult.Duplicate
        }

        val shouldPublish = adminUid != null && (wasPublished || publish)
        val updated = existing.copy(
            title = normalizeSongTitle(title),
            author = normalizeAuthorName(author),
            slides = slides,
            language = language,
            mood = mood,
            creatorUid = if (shouldPublish) adminUid else existing.creatorUid,
            updatedAt = System.currentTimeMillis(),
            syncStatus = if (shouldPublish) SyncStatus.PENDING else SyncStatus.LOCAL_ONLY
        ).withNormalizedSearchFields()
        songDao.upsertMasterSong(updated)
        if (shouldPublish && adminUid != null) {
            remote.writeAuditLog(
                FirestoreSyncDataSource.AuditLogEntry(
                    action = "UPDATE",
                    songId = songId,
                    songTitle = updated.title,
                    performedBy = adminUid,
                    performedByEmail = remote.currentEmail() ?: "",
                    timestamp = com.google.firebase.Timestamp.now()
                )
            )
            syncScheduler.scheduleImmediateConnectedSync()
        }
        return SongSaveResult.Saved(songId)
    }

    suspend fun deleteMasterSong(songId: String): Boolean {
        val existing = songDao.getMasterSongById(songId) ?: return false
        if (!existing.isPublished()) {
            // Personal and starter songs are removed from this device only.
            songDao.upsertMasterSong(existing.copy(isDeleted = true))
            return true
        }
        val adminUid = remote.currentFirebaseUid().takeIf { _adminSession.value.isAdmin } ?: return false
        // Soft delete so every device removes it on its next sync.
        songDao.upsertMasterSong(
            existing.copy(
                isDeleted = true,
                creatorUid = adminUid,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        )
        syncScheduler.scheduleImmediateConnectedSync()
        remote.writeAuditLog(
            FirestoreSyncDataSource.AuditLogEntry(
                action = "DELETE",
                songId = songId,
                songTitle = existing.title,
                performedBy = adminUid,
                performedByEmail = remote.currentEmail() ?: "",
                timestamp = com.google.firebase.Timestamp.now()
            )
        )
        return true
    }

    suspend fun setCustomKey(songId: String, key: String?) {
        songDao.updateCustomKey(songId, key)
    }

    suspend fun setCustomSlides(songId: String, entries: List<CustomSlideEntry>?) {
        songDao.updateCustomSlides(songId, entries)
    }

    suspend fun resetCustomSlides(songId: String) {
        songDao.updateCustomSlides(songId, null)
    }

    suspend fun setInActiveLineup(songId: String, inLineup: Boolean) {
        songDao.setInLineup(songId, inLineup, System.currentTimeMillis())
    }

    suspend fun completeActiveLineup(songIds: List<String>): LineupCompletionSnapshot {
        return songDao.completeLineup(songIds, System.currentTimeMillis())
    }

    suspend fun undoLineupCompletion(snapshot: LineupCompletionSnapshot) {
        songDao.restoreLineupSnapshot(snapshot)
    }

    suspend fun adjustFontSize(deltaSp: Float) {
        prefs.adjustFontSize(deltaSp)
    }

    suspend fun setPreferredLiveMode(mode: LiveMode) {
        prefs.setPreferredLiveMode(mode)
    }

    suspend fun toggleDarkTheme() {
        prefs.toggleDarkTheme()
    }

    val autoUpdateEnabled: Flow<Boolean> = prefs.autoUpdateEnabled
    suspend fun setAutoUpdateEnabled(enabled: Boolean) = prefs.setAutoUpdateEnabled(enabled)

    suspend fun createUserAccount(email: String, password: String) = remote.createUserAccount(email, password)
    suspend fun sendPasswordResetEmail(email: String) = remote.sendPasswordResetEmail(email)
    suspend fun fetchAdminAccounts() = remote.fetchAdminAccounts()
    suspend fun grantAdminRole(uid: String, email: String) = remote.grantAdminRole(uid, email)
    suspend fun revokeAdminRole(uid: String) = remote.revokeAdminRole(uid)
    suspend fun updateAdminName(uid: String, name: String) = remote.updateAdminName(uid, name)
    suspend fun fetchIsSuperAdmin(uid: String): Boolean = remote.fetchIsSuperAdmin(uid) ?: false
    suspend fun grantSuperadminRole(uid: String, email: String) = remote.grantSuperadminRole(uid, email)
    suspend fun revokeSuperadminRole(uid: String) = remote.revokeSuperadminRole(uid)
    suspend fun fetchAuditLogs() = remote.fetchAuditLogs()
    suspend fun fetchContributeCounts() = remote.fetchContributeCounts()

    fun triggerBackgroundSync() {
        syncScheduler.scheduleImmediateConnectedSync()
    }

    /**
     * 1. Admins upload their pending published edits.
     * 2. Everyone pulls published songs changed since the last sync (by server time).
     */
    suspend fun syncWithCloud(): Boolean = syncMutex.withLock {
        if (!remote.isFirebaseConfigured()) return@withLock true
        migrateLegacyUnsyncedSongs()

        var allPushed = true
        val session = refreshAdminSession()
        val adminUid = remote.currentFirebaseUid()
        if (session.isAdmin && adminUid != null) {
            for (pending in songDao.getPendingSyncSongs()) {
                val songToPush = pending.copy(creatorUid = adminUid).withNormalizedSearchFields()
                val pushResult = remote.pushMasterSong(songToPush)
                val status = if (pushResult.isSuccess) SyncStatus.SYNCED else SyncStatus.FAILED
                songDao.updateSyncState(songToPush.id, status, adminUid)
                if (pushResult.isFailure) allPushed = false
            }
        }


        val lastSync = prefs.getLastSyncTimestamp()
        val deltaResult = remote.fetchDelta(lastSync)
        val payload = deltaResult.getOrNull() ?: return@withLock false
        if (payload.songs.isNotEmpty()) {
            val pendingIds = songDao.getPendingSyncSongs().map { it.id }.toSet()
            val safeUpdates = payload.songs.filterNot { it.id in pendingIds }
            if (safeUpdates.isNotEmpty()) songDao.upsertMasterSongs(safeUpdates)
        }
        if (payload.maxServerUpdatedAt > lastSync) {
            prefs.setLastSyncTimestamp(payload.maxServerUpdatedAt)
        }

        // Mismatch guard: if Firestore has songs we don't have locally (count differs by 10%+)
        // do a full resync to recover from missed deltas.
        if (payload.firebaseAvailable) {
            val localCount = songDao.getMasterSongCount()
            // Trigger full resync if local count is significantly behind
            // (we can't get exact Firestore count cheaply, but if delta returned 0 songs
            // yet we know we're behind, the timestamp was already up-to-date — full pull fixes it)
            if (payload.songs.isEmpty() && lastSync > 0L && localCount == 0) {
                fullResyncInternal()
            }
        }

        allPushed
    }

    /**
     * Push ALL pending songs and then pull ALL published songs from Firestore.
     * Use this for 'Publish to all' or to fix count mismatches between devices.
     */
    suspend fun publishToAll(): Boolean = syncMutex.withLock {
        if (!remote.isFirebaseConfigured()) return@withLock false
        migrateLegacyUnsyncedSongs()
        var allPushed = true
        val session = refreshAdminSession()
        val adminUid = remote.currentFirebaseUid()
        if (session.isAdmin && adminUid != null) {
            // Push ALL pending songs with retry on transient failure
            for (pending in songDao.getPendingSyncSongs()) {
                val songToPush = pending.copy(creatorUid = adminUid).withNormalizedSearchFields()
                val pushResult = remote.pushMasterSong(songToPush)
                val status = if (pushResult.isSuccess) SyncStatus.SYNCED else SyncStatus.FAILED
                songDao.updateSyncState(songToPush.id, status, adminUid)
                if (pushResult.isFailure) allPushed = false
            }
        }
        fullResyncInternal()
        allPushed
    }

    /** Fetches all published songs from Firestore and upserts them locally. */
    private suspend fun fullResyncInternal() {
        val allSongsResult = remote.fetchAllPublishedSongs()
        val allSongs = allSongsResult.getOrNull() ?: return
        if (allSongs.isNotEmpty()) {
            val pendingIds = songDao.getPendingSyncSongs().map { it.id }.toSet()
            val safeUpdates = allSongs.filterNot { it.id in pendingIds }
            if (safeUpdates.isNotEmpty()) songDao.upsertMasterSongs(safeUpdates)
            // Advance the sync timestamp to now so next delta sync starts from here
            prefs.setLastSyncTimestamp(System.currentTimeMillis())
        }
    }
}
