package com.hannah.eaglyric

import com.hannah.eaglyric.model.CustomSlideEntry
import com.hannah.eaglyric.model.LanguageFilter
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.ResolvedSlide
import com.hannah.eaglyric.model.STARTER_SONG_CREATOR_UID
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SongWithCustomization
import com.hannah.eaglyric.model.SyncStatus
import com.hannah.eaglyric.model.buildDuplicateSongKey
import com.hannah.eaglyric.model.buildSongSearchText
import com.hannah.eaglyric.model.isDuplicateSongCandidate
import com.hannah.eaglyric.model.resolveSlides
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorshipModelsTest {

    @Test
    fun `isPublished distinguishes personal, starter, and admin-published songs`() {
        val base = SongWithCustomization(
            id = "song_1",
            title = "Salamat Panginoon",
            author = "Musikatha",
            masterSlides = listOf(LyricSlide("s1", "Verse 1", "Line 1")),
            resolvedSlides = listOf(ResolvedSlide("s1", "s1", "Verse 1", "Line 1")),
            isUsingCustomOrder = false,
            language = SongLanguage.TAGALOG,
            mood = SongMood.JOYFUL,
            creatorUid = "admin_uid_123",
            updatedAt = 1_000L,
            syncStatus = SyncStatus.SYNCED,
            customKey = null,
            customSlideEntries = null,
            lastLinedUpAt = null,
            linedUpCount = 0,
            isInActiveLineup = false,
            addedToLineupAt = null
        )

        assertTrue(base.isPublished)
        assertTrue(base.copy(syncStatus = SyncStatus.PENDING).isPublished)
        assertTrue(base.copy(syncStatus = SyncStatus.FAILED).isPublished)
        assertFalse(base.copy(syncStatus = SyncStatus.LOCAL_ONLY).isPublished)
        assertFalse(base.copy(creatorUid = STARTER_SONG_CREATOR_UID, syncStatus = SyncStatus.SYNCED).isPublished)
    }

    @Test
    fun `duplicate validation blocks same title with same mood and language but allows different mood or language`() {
        // Exact / case / extra-whitespace match with same Mood + same Language -> duplicate
        assertTrue(
            isDuplicateSongCandidate(
                existingId = "song_1",
                existingTitle = "Salamat Panginoon",
                existingMood = SongMood.JOYFUL,
                existingLanguage = SongLanguage.TAGALOG,
                candidateTitle = "  salamat   panginoon ",
                candidateMood = SongMood.JOYFUL,
                candidateLanguage = SongLanguage.TAGALOG
            )
        )

        // Same title, DIFFERENT mood -> allowed (NOT a duplicate)
        assertFalse(
            isDuplicateSongCandidate(
                existingId = "song_1",
                existingTitle = "Salamat Panginoon",
                existingMood = SongMood.JOYFUL,
                existingLanguage = SongLanguage.TAGALOG,
                candidateTitle = "Salamat Panginoon",
                candidateMood = SongMood.SOLEMN,
                candidateLanguage = SongLanguage.TAGALOG
            )
        )
        assertNotEquals(
            buildDuplicateSongKey("Salamat Panginoon", SongMood.JOYFUL, SongLanguage.TAGALOG),
            buildDuplicateSongKey("Salamat Panginoon", SongMood.SOLEMN, SongLanguage.TAGALOG)
        )

        // Same title, DIFFERENT language -> allowed (NOT a duplicate)
        assertFalse(
            isDuplicateSongCandidate(
                existingId = "song_1",
                existingTitle = "Salamat Panginoon",
                existingMood = SongMood.JOYFUL,
                existingLanguage = SongLanguage.TAGALOG,
                candidateTitle = "Salamat Panginoon",
                candidateMood = SongMood.JOYFUL,
                candidateLanguage = SongLanguage.ENGLISH
            )
        )
        assertNotEquals(
            buildDuplicateSongKey("Salamat Panginoon", SongMood.JOYFUL, SongLanguage.TAGALOG),
            buildDuplicateSongKey("Salamat Panginoon", SongMood.JOYFUL, SongLanguage.ENGLISH)
        )

        // Editing the existing song itself -> excluded (NOT a duplicate)
        assertFalse(
            isDuplicateSongCandidate(
                existingId = "song_1",
                existingTitle = "Salamat Panginoon",
                existingMood = SongMood.JOYFUL,
                existingLanguage = SongLanguage.TAGALOG,
                candidateTitle = "Salamat Panginoon",
                candidateMood = SongMood.JOYFUL,
                candidateLanguage = SongLanguage.TAGALOG,
                excludeSongId = "song_1"
            )
        )
    }

    @Test
    fun `buildSongSearchText indexes title, author, and lyrics for 1-letter search without section tag noise`() {
        val searchText = buildSongSearchText(
            title = "Banal Mong Tahanan",
            author = "Musikatha",
            slides = listOf(
                LyricSlide("s1", "Verse 1", "Ang puso ko ay dinudulog sa Iyo")
            )
        )

        // 1-letter search matches title, author, and lyrics immediately
        assertTrue(searchText.contains("b"))
        assertTrue(searchText.contains("m"))
        assertTrue(searchText.contains("musikatha"))
        // Does not index structural tag "Verse 1" ("v") when lyrics/title/author lack 'v'
        assertFalse(searchText.contains("v"))
    }

    @Test
    fun `resolveSlides applies custom reorder, duplication, and relabel`() {
        val master = listOf(
            LyricSlide("s1", "Verse 1", "V1"),
            LyricSlide("s2", "Chorus", "C1"),
            LyricSlide("s3", "Bridge", "B1")
        )
        val custom = listOf(
            CustomSlideEntry("c1", "s2", "Intro Chorus"),
            CustomSlideEntry("c2", "s1"),
            CustomSlideEntry("c3", "s3"),
            CustomSlideEntry("c4", "s2", "Final Chorus")
        )

        val (resolved, isCustom) = resolveSlides(master, custom)

        assertTrue(isCustom)
        assertEquals(4, resolved.size)
        assertEquals("Intro Chorus", resolved[0].label)
        assertEquals("Verse 1", resolved[1].label)
        assertEquals("Bridge", resolved[2].label)
        assertEquals("Final Chorus", resolved[3].label)
    }

    @Test
    fun `resolveSlides falls back to master order when master section is deleted`() {
        val updatedMaster = listOf(
            LyricSlide("s1", "Verse 1", "V1"),
            LyricSlide("s2", "Chorus", "C1")
        )
        val brokenCustom = listOf(
            CustomSlideEntry("c1", "s1"),
            CustomSlideEntry("c2", "s3_deleted")
        )

        val (resolved, isCustom) = resolveSlides(updatedMaster, brokenCustom)

        assertFalse(isCustom)
        assertEquals(2, resolved.size)
        assertEquals(listOf("s1", "s2"), resolved.map { it.masterSlideId })
    }

    @Test
    fun `language filters match exact language or all`() {
        assertTrue(SongLanguage.TAGALOG.matchesFilter(LanguageFilter.ALL))
        assertTrue(SongLanguage.TAGALOG.matchesFilter(LanguageFilter.TAGALOG))
        assertFalse(SongLanguage.TAGALOG.matchesFilter(LanguageFilter.ENGLISH))

        assertTrue(SongLanguage.ENGLISH.matchesFilter(LanguageFilter.ALL))
        assertTrue(SongLanguage.ENGLISH.matchesFilter(LanguageFilter.ENGLISH))
        assertFalse(SongLanguage.ENGLISH.matchesFilter(LanguageFilter.TAGALOG))
    }
}
