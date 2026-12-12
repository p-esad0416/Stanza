package com.hannah.eaglyric.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SyncStatus
import com.hannah.eaglyric.model.buildSongSearchText
import com.hannah.eaglyric.model.normalizeAuthorName
import com.hannah.eaglyric.model.normalizeSongTitle

@Entity(
    tableName = "master_songs",
    indices = [
        Index(
            name = "index_master_songs_active_title",
            value = ["isDeleted", "title"]
        ),
        Index(
            name = "index_master_songs_duplicate_lookup",
            value = ["isDeleted", "mood", "language", "normalizedTitle"]
        ),
        Index(
            name = "index_master_songs_active_author",
            value = ["isDeleted", "author"]
        )
    ]
)
data class MasterSongEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    @ColumnInfo(defaultValue = "")
    val author: String = "",
    val slides: List<LyricSlide>,
    val language: SongLanguage,
    val mood: SongMood,
    val creatorUid: String,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    @ColumnInfo(defaultValue = "")
    val normalizedTitle: String = normalizeSongTitle(title).lowercase(),
    @ColumnInfo(defaultValue = "")
    val searchText: String = buildSongSearchText(title = title, author = author, slides = slides)
) {
    fun withNormalizedSearchFields(): MasterSongEntity {
        val cleanTitle = title.trim()
        val cleanAuthor = normalizeAuthorName(author)
        return copy(
            title = cleanTitle,
            author = cleanAuthor,
            normalizedTitle = normalizeSongTitle(cleanTitle).lowercase(),
            searchText = buildSongSearchText(title = cleanTitle, author = cleanAuthor, slides = slides)
        )
    }
}
