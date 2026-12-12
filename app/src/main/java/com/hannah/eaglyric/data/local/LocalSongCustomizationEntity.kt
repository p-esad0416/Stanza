package com.hannah.eaglyric.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hannah.eaglyric.model.CustomSlideEntry

@Entity(tableName = "local_song_customizations")
data class LocalSongCustomizationEntity(
    @PrimaryKey
    val songId: String,
    val customKey: String? = null,
    val customSlides: List<CustomSlideEntry>? = null,
    val lastLinedUpAt: Long? = null,
    val linedUpCount: Int = 0,
    val isInActiveLineup: Boolean = false,
    val addedToLineupAt: Long? = null
)
