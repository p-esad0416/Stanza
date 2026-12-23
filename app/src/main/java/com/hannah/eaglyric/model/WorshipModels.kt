package com.hannah.eaglyric.model

import kotlinx.serialization.Serializable

enum class SongMood(val displayName: String) {
    JOYFUL("Joyful"),
    SOLEMN("Solemn")
}

enum class SongLanguage(val displayName: String) {
    TAGALOG("Tagalog"),
    ENGLISH("English");

    fun matchesFilter(filter: LanguageFilter): Boolean = when (filter) {
        LanguageFilter.ALL -> true
        LanguageFilter.TAGALOG -> this == TAGALOG
        LanguageFilter.ENGLISH -> this == ENGLISH
    }
}

enum class MoodFilter(val displayName: String) {
    ALL("All"),
    JOYFUL("Joyful"),
    SOLEMN("Solemn")
}

enum class LanguageFilter(val displayName: String) {
    ALL("All"),
    TAGALOG("Tagalog"),
    ENGLISH("English")
}

enum class SyncStatus {
    /** Published song with local edits waiting to upload (admins only). */
    PENDING,
    /** Matches the published copy in the cloud (or a bundled starter song). */
    SYNCED,
    /** Upload was rejected or failed; retried on the next sync. */
    FAILED,
    /** Personal song that lives only on this device and is never uploaded. */
    LOCAL_ONLY
}

enum class LiveMode(val displayName: String) {
    SLIDE_DECK("Slide Deck"),
    WHOLE_LYRICS("Whole Lyrics")
}

/** creatorUid used by the bundled starter songs. */
const val STARTER_SONG_CREATOR_UID = "starter_seed"

/** Who is signed in for publishing. Regular worship leaders never need to sign in. */
data class AdminSession(
    val uid: String? = null,
    val email: String? = null,
    val isSignedIn: Boolean = false,
    val isAdmin: Boolean = false,
    val isSuperAdmin: Boolean = false
)

object MusicalKeys {
    val ALL: List<String> = listOf(
        "C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"
    )
}

object SectionLabels {
    val PRESETS: List<String> = listOf(
        "Intro",
        "Verse 1",
        "Verse 2",
        "Verse 3",
        "Pre-Chorus",
        "Chorus",
        "Chorus 1",
        "Chorus 2",
        "Bridge",
        "Tag",
        "Outro"
    )
}

@Serializable
data class LyricSlide(
    val id: String,
    val label: String,
    val lines: String
)

@Serializable
data class CustomSlideEntry(
    val instanceId: String,
    val masterSlideId: String,
    val labelOverride: String? = null
)

data class ResolvedSlide(
    val instanceId: String,
    val masterSlideId: String,
    val label: String,
    val lines: String
)

data class SongWithCustomization(
    val id: String,
    val title: String,
    val author: String = "",
    val masterSlides: List<LyricSlide>,
    val resolvedSlides: List<ResolvedSlide>,
    val isUsingCustomOrder: Boolean,
    val language: SongLanguage,
    val mood: SongMood,
    val creatorUid: String,
    val updatedAt: Long,
    val syncStatus: SyncStatus,
    val customKey: String?,
    val customSlideEntries: List<CustomSlideEntry>?,
    val lastLinedUpAt: Long?,
    val linedUpCount: Int,
    val isInActiveLineup: Boolean,
    val addedToLineupAt: Long?,
    val previewLine: String = extractPreviewLine(masterSlides)
) {
    /** True for songs that came from (or are going to) the shared cloud library. */
    val isPublished: Boolean
        get() = syncStatus != SyncStatus.LOCAL_ONLY && creatorUid != STARTER_SONG_CREATOR_UID

    val searchableLyrics: String
        get() = buildSongSearchText(title = title, author = author, slides = masterSlides)
}

private val COLLAPSE_WHITESPACE_REGEX = Regex("\\s+")

fun normalizeSongTitle(title: String): String {
    return title.trim()
        .replace(Regex("\\s+"), " ")
        .replace(Regex("[^\\p{L}\\p{N}\\s]"), "") // strip punctuation
        .trim()
}

fun normalizeAuthorName(author: String): String =
    author.trim().replace(COLLAPSE_WHITESPACE_REGEX, " ")

/**
 * Canonical key for duplicate detection: normalized lowercase title + Mood + Language.
 * Same title with a different Mood OR different Language produces a distinct key and is allowed.
 */
fun buildDuplicateSongKey(
    title: String,
    mood: SongMood,
    language: SongLanguage
): String = "${normalizeSongTitle(title).lowercase()}|${mood.name}|${language.name}"

fun isDuplicateSongCandidate(
    existingId: String,
    existingTitle: String,
    existingMood: SongMood,
    existingLanguage: SongLanguage,
    candidateTitle: String,
    candidateMood: SongMood,
    candidateLanguage: SongLanguage,
    excludeSongId: String? = null
): Boolean {
    val cleanCandidate = normalizeSongTitle(candidateTitle)
    if (cleanCandidate.isEmpty()) return false
    if (excludeSongId != null && existingId == excludeSongId) return false
    return existingMood == candidateMood &&
        existingLanguage == candidateLanguage &&
        normalizeSongTitle(existingTitle).equals(cleanCandidate, ignoreCase = true)
}

/**
 * Precomputes a lowercase searchable text blob (title + optional author + slide lyrics)
 * so SQLite can execute 1-letter and multi-word substring queries without JSON parsing.
 */
fun buildSongSearchText(
    title: String,
    author: String,
    slides: List<LyricSlide>
): String = buildString {
    val cleanTitle = normalizeSongTitle(title)
    if (cleanTitle.isNotEmpty()) {
        append(cleanTitle.lowercase())
    }
    val cleanAuthor = normalizeAuthorName(author)
    if (cleanAuthor.isNotEmpty()) {
        if (isNotEmpty()) append('\n')
        append(cleanAuthor.lowercase())
    }
    for (slide in slides) {
        val cleanLines = slide.lines.trim()
        if (cleanLines.isNotEmpty()) {
            if (isNotEmpty()) append('\n')
            append(cleanLines.lowercase())
        }
    }
}

fun extractPreviewLine(slides: List<LyricSlide>): String =
    slides.firstOrNull()?.lines
        ?.lineSequence()
        ?.firstOrNull { it.isNotBlank() }
        ?.trim()
        .orEmpty()

data class LineupSongUndoState(
    val songId: String,
    val previousLastLinedUpAt: Long?,
    val previousLinedUpCount: Int,
    val previousAddedToLineupAt: Long?
)

data class LineupCompletionSnapshot(
    val entries: List<LineupSongUndoState>
)

data class JumpSection(
    val label: String,
    val firstSlideIndex: Int
)

fun resolveSlides(
    masterSlides: List<LyricSlide>,
    customEntries: List<CustomSlideEntry>?
): Pair<List<ResolvedSlide>, Boolean> {
    if (customEntries.isNullOrEmpty()) {
        return masterSlides.map {
            ResolvedSlide(
                instanceId = it.id,
                masterSlideId = it.id,
                label = it.label,
                lines = it.lines
            )
        } to false
    }

    val masterById = masterSlides.associateBy { it.id }
    val allValid = customEntries.all { masterById.containsKey(it.masterSlideId) }
    if (!allValid) {
        // Master sections changed and broke custom order -> safely fall back to master order
        return masterSlides.map {
            ResolvedSlide(
                instanceId = it.id,
                masterSlideId = it.id,
                label = it.label,
                lines = it.lines
            )
        } to false
    }

    val resolved = customEntries.mapNotNull { entry ->
        val master = masterById[entry.masterSlideId] ?: return@mapNotNull null
        ResolvedSlide(
            instanceId = entry.instanceId,
            masterSlideId = master.id,
            label = entry.labelOverride?.takeIf { it.isNotBlank() } ?: master.label,
            lines = master.lines
        )
    }
    return resolved to true
}
