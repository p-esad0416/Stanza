package com.hannah.eaglyric.data.local

import androidx.room.TypeConverter
import com.hannah.eaglyric.model.CustomSlideEntry
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SyncStatus
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @TypeConverter
    fun fromLyricSlides(slides: List<LyricSlide>): String = json.encodeToString(slides)

    @TypeConverter
    fun toLyricSlides(raw: String): List<LyricSlide> =
        if (raw.isBlank()) emptyList() else json.decodeFromString(raw)

    @TypeConverter
    fun fromCustomSlideEntries(entries: List<CustomSlideEntry>?): String? =
        entries?.let { json.encodeToString(it) }

    @TypeConverter
    fun toCustomSlideEntries(raw: String?): List<CustomSlideEntry>? =
        raw?.takeIf { it.isNotBlank() }?.let { json.decodeFromString(it) }

    @TypeConverter
    fun fromSongMood(mood: SongMood): String = mood.name

    @TypeConverter
    fun toSongMood(raw: String): SongMood = SongMood.valueOf(raw)

    @TypeConverter
    fun fromSongLanguage(language: SongLanguage): String = language.name

    @TypeConverter
    fun toSongLanguage(raw: String): SongLanguage = when (raw.trim().uppercase()) {
        "TAGALOG", "TAGLISH" -> SongLanguage.TAGALOG
        "ENGLISH" -> SongLanguage.ENGLISH
        else -> SongLanguage.ENGLISH
    }

    @TypeConverter
    fun fromSyncStatus(status: SyncStatus): String = status.name

    @TypeConverter
    fun toSyncStatus(raw: String): SyncStatus = SyncStatus.valueOf(raw)
}
