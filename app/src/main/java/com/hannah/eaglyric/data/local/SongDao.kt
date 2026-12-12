package com.hannah.eaglyric.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.hannah.eaglyric.model.CustomSlideEntry
import com.hannah.eaglyric.model.LineupCompletionSnapshot
import com.hannah.eaglyric.model.LineupSongUndoState
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SongWithCustomization
import com.hannah.eaglyric.model.SyncStatus
import com.hannah.eaglyric.model.resolveSlides
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SongWithCustomizationRow(
    @Embedded val master: MasterSongEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "songId"
    )
    val customization: LocalSongCustomizationEntity?
) {
    fun toDomain(): SongWithCustomization {
        val (resolved, isCustomOrder) = resolveSlides(master.slides, customization?.customSlides)
        return SongWithCustomization(
            id = master.id,
            title = master.title,
            author = master.author,
            masterSlides = master.slides,
            resolvedSlides = resolved,
            isUsingCustomOrder = isCustomOrder,
            language = master.language,
            mood = master.mood,
            creatorUid = master.creatorUid,
            updatedAt = master.updatedAt,
            syncStatus = master.syncStatus,
            customKey = customization?.customKey,
            customSlideEntries = customization?.customSlides,
            lastLinedUpAt = customization?.lastLinedUpAt,
            linedUpCount = customization?.linedUpCount ?: 0,
            isInActiveLineup = customization?.isInActiveLineup ?: false,
            addedToLineupAt = customization?.addedToLineupAt
        )
    }
}

data class HistorySummaryRow(
    val songCount: Int,
    val totalLeads: Int
)

data class UploadQueueCounts(
    val pendingCount: Int,
    val failedCount: Int
)

@Dao
interface SongDao {

    @Transaction
    @Query(
        """
        SELECT m.* FROM master_songs m
        WHERE m.isDeleted = 0
          AND (:moodFilter = 'ALL' OR m.mood = :moodFilter)
          AND (:languageFilter = 'ALL' OR m.language = :languageFilter)
          AND (:lowerQuery = '' OR INSTR(m.searchText, :lowerQuery) > 0)
        ORDER BY
          CASE
              WHEN :lowerQuery = '' THEN 0
              WHEN SUBSTR(m.normalizedTitle, 1, LENGTH(:lowerQuery)) = :lowerQuery THEN 0
              WHEN INSTR(m.normalizedTitle, :lowerQuery) > 0 THEN 1
              WHEN INSTR(LOWER(m.author), :lowerQuery) > 0 THEN 2
              ELSE 3
          END ASC,
          m.title COLLATE NOCASE ASC
        LIMIT :limit OFFSET :offset
        """
    )
    fun observeFilteredSongsPaged(
        lowerQuery: String,
        moodFilter: String,
        languageFilter: String,
        limit: Int,
        offset: Int
    ): Flow<List<SongWithCustomizationRow>>

    @Query(
        """
        SELECT COUNT(*) FROM master_songs m
        WHERE m.isDeleted = 0
          AND (:moodFilter = 'ALL' OR m.mood = :moodFilter)
          AND (:languageFilter = 'ALL' OR m.language = :languageFilter)
          AND (:lowerQuery = '' OR INSTR(m.searchText, :lowerQuery) > 0)
        """
    )
    fun observeFilteredSongCount(
        lowerQuery: String,
        moodFilter: String,
        languageFilter: String
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM master_songs WHERE isDeleted = 0")
    fun observeVisibleSongCount(): Flow<Int>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM master_songs
            WHERE isDeleted = 0
              AND mood = :mood
              AND language = :language
              AND normalizedTitle = :normalizedTitle
              AND id != :excludeSongId
        )
        """
    )
    fun observeDuplicateExists(
        normalizedTitle: String,
        mood: SongMood,
        language: SongLanguage,
        excludeSongId: String = ""
    ): Flow<Boolean>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM master_songs
            WHERE isDeleted = 0
              AND mood = :mood
              AND language = :language
              AND normalizedTitle = :normalizedTitle
              AND id != :excludeSongId
        )
        """
    )
    suspend fun hasDuplicateSong(
        normalizedTitle: String,
        mood: SongMood,
        language: SongLanguage,
        excludeSongId: String = ""
    ): Boolean

    @Transaction
    @Query(
        """
        SELECT m.* FROM master_songs m
        INNER JOIN local_song_customizations c ON m.id = c.songId
        WHERE m.isDeleted = 0 AND COALESCE(c.lastLinedUpAt, 0) > 0 AND c.linedUpCount > 0
        ORDER BY c.lastLinedUpAt DESC, c.linedUpCount DESC, m.title COLLATE NOCASE ASC
        LIMIT :limit
        """
    )
    fun observeHistorySongsPaged(limit: Int): Flow<List<SongWithCustomizationRow>>

    @Query(
        """
        SELECT COUNT(*) AS songCount, COALESCE(SUM(c.linedUpCount), 0) AS totalLeads
        FROM master_songs m
        INNER JOIN local_song_customizations c ON m.id = c.songId
        WHERE m.isDeleted = 0 AND COALESCE(c.lastLinedUpAt, 0) > 0 AND c.linedUpCount > 0
        """
    )
    fun observeHistorySummary(): Flow<HistorySummaryRow>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN syncStatus IN ('PENDING', 'FAILED') THEN 1 ELSE 0 END), 0) AS pendingCount,
            COALESCE(SUM(CASE WHEN syncStatus = 'FAILED' THEN 1 ELSE 0 END), 0) AS failedCount
        FROM master_songs
        """
    )
    fun observeUploadQueueCounts(): Flow<UploadQueueCounts>

    @Transaction
    @Query("SELECT * FROM master_songs WHERE id = :songId LIMIT 1")
    fun observeSongById(songId: String): Flow<SongWithCustomizationRow?>

    @Transaction
    @Query(
        """
        SELECT m.* FROM master_songs m
        INNER JOIN local_song_customizations c ON m.id = c.songId
        WHERE m.isDeleted = 0 AND c.isInActiveLineup = 1
        ORDER BY CASE WHEN m.mood = 'JOYFUL' THEN 0 ELSE 1 END ASC, m.title COLLATE NOCASE ASC
        """
    )
    fun observeActiveLineup(): Flow<List<SongWithCustomizationRow>>

    @Query("SELECT * FROM master_songs WHERE id = :songId LIMIT 1")
    suspend fun getMasterSongById(songId: String): MasterSongEntity?

    @Query("SELECT * FROM master_songs WHERE syncStatus IN ('PENDING', 'FAILED')")
    suspend fun getPendingSyncSongs(): List<MasterSongEntity>

    /** One-time migration: songs saved before admin publishing existed were never uploaded, so keep them personal. */
    @Query("UPDATE master_songs SET syncStatus = 'LOCAL_ONLY' WHERE syncStatus IN ('PENDING', 'FAILED')")
    suspend fun markUnsyncedSongsLocalOnly()

    @Query("SELECT COUNT(*) FROM master_songs")
    suspend fun getMasterSongCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMasterSong(song: MasterSongEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMasterSongs(songs: List<MasterSongEntity>)

    @Query("UPDATE master_songs SET syncStatus = :status, creatorUid = :creatorUid WHERE id = :songId")
    suspend fun updateSyncState(songId: String, status: SyncStatus, creatorUid: String)

    @Query("SELECT * FROM local_song_customizations WHERE songId = :songId LIMIT 1")
    suspend fun getCustomizationById(songId: String): LocalSongCustomizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomization(entity: LocalSongCustomizationEntity)

    @Transaction
    suspend fun updateCustomKey(songId: String, key: String?) {
        val current = getCustomizationById(songId) ?: LocalSongCustomizationEntity(songId = songId)
        upsertCustomization(current.copy(customKey = key))
    }

    @Transaction
    suspend fun updateCustomSlides(songId: String, customSlides: List<CustomSlideEntry>?) {
        val current = getCustomizationById(songId) ?: LocalSongCustomizationEntity(songId = songId)
        upsertCustomization(current.copy(customSlides = customSlides))
    }

    @Transaction
    suspend fun setInLineup(songId: String, inLineup: Boolean, timestamp: Long) {
        val current = getCustomizationById(songId) ?: LocalSongCustomizationEntity(songId = songId)
        upsertCustomization(
            current.copy(
                isInActiveLineup = inLineup,
                addedToLineupAt = if (inLineup) timestamp else null
            )
        )
    }

    @Transaction
    suspend fun completeLineup(songIds: List<String>, completedAt: Long): LineupCompletionSnapshot {
        val undoEntries = mutableListOf<LineupSongUndoState>()
        for (songId in songIds) {
            val current = getCustomizationById(songId) ?: LocalSongCustomizationEntity(songId = songId)
            undoEntries += LineupSongUndoState(
                songId = songId,
                previousLastLinedUpAt = current.lastLinedUpAt,
                previousLinedUpCount = current.linedUpCount,
                previousAddedToLineupAt = current.addedToLineupAt
            )
            upsertCustomization(
                current.copy(
                    lastLinedUpAt = completedAt,
                    linedUpCount = current.linedUpCount + 1,
                    isInActiveLineup = false,
                    addedToLineupAt = null
                )
            )
        }
        return LineupCompletionSnapshot(entries = undoEntries)
    }

    @Transaction
    suspend fun restoreLineupSnapshot(snapshot: LineupCompletionSnapshot) {
        for (entry in snapshot.entries) {
            val current = getCustomizationById(entry.songId)
                ?: LocalSongCustomizationEntity(songId = entry.songId)
            upsertCustomization(
                current.copy(
                    lastLinedUpAt = entry.previousLastLinedUpAt,
                    linedUpCount = entry.previousLinedUpCount,
                    isInActiveLineup = true,
                    addedToLineupAt = entry.previousAddedToLineupAt
                )
            )
        }
    }
}

fun Flow<List<SongWithCustomizationRow>>.mapToDomain(): Flow<List<SongWithCustomization>> =
    map { rows -> rows.map { it.toDomain() } }
