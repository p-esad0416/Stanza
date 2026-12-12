package com.hannah.eaglyric.data.local

import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.STARTER_SONG_CREATOR_UID
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SyncStatus

object StarterSongs {
    const val SEED_CREATOR_UID = STARTER_SONG_CREATOR_UID

    fun create(now: Long): List<MasterSongEntity> = listOf(
        MasterSongEntity(
            id = "seed_salamat_panginoon",
            title = "Salamat Panginoon",
            language = SongLanguage.TAGALOG,
            mood = SongMood.JOYFUL,
            creatorUid = SEED_CREATOR_UID,
            updatedAt = now,
            isDeleted = false,
            syncStatus = SyncStatus.SYNCED,
            slides = listOf(
                LyricSlide(
                    id = "s1",
                    label = "Verse 1",
                    lines = "Ikaw ay mabuti bawat sandali\nSa habang buhay ay mananatili\nHindi nagbabago ang Iyong pag-ibig\nLaging tapat sa bawat pangako Mo"
                ),
                LyricSlide(
                    id = "s2",
                    label = "Chorus",
                    lines = "Salamat Panginoon sa kabutihan Mo\nPurihin Ka ng buong puso ko\nWalang hanggang pasasalamat\nSa ngalan Mo Hesus itataas"
                ),
                LyricSlide(
                    id = "s3",
                    label = "Bridge",
                    lines = "Karapat-dapat Kang sambahin\nNgayon at magpakailanman\nAng ngalan Mo'y dakilain"
                )
            )
        ),
        MasterSongEntity(
            id = "seed_tapat_kailanman",
            title = "Tapat Kailanman",
            language = SongLanguage.TAGALOG,
            mood = SongMood.SOLEMN,
            creatorUid = SEED_CREATOR_UID,
            updatedAt = now,
            isDeleted = false,
            syncStatus = SyncStatus.SYNCED,
            slides = listOf(
                LyricSlide(
                    id = "s1",
                    label = "Verse 1",
                    lines = "Sa gitna ng bagyo at kadiliman\nIkaw ang ilaw na nagbibigay daan\nAng puso ko'y payapa sa piling Mo\nPagkat hawak Mo ang buhay kong ito"
                ),
                LyricSlide(
                    id = "s2",
                    label = "Chorus",
                    lines = "Tapat Ka kailanman, Panginoon\nHindi Mo ako iniwan noon at ngayon\nSa Iyong bisig may kapahingahan\nIkaw lamang ang aking kanlungan"
                ),
                LyricSlide(
                    id = "s3",
                    label = "Outro",
                    lines = "Sa Iyong presensya, ako'y magpapahinga\nTapat Ka magpakailanman"
                )
            )
        ),
        MasterSongEntity(
            id = "seed_goodness_and_mercy",
            title = "All My Days",
            language = SongLanguage.ENGLISH,
            mood = SongMood.JOYFUL,
            creatorUid = SEED_CREATOR_UID,
            updatedAt = now,
            isDeleted = false,
            syncStatus = SyncStatus.SYNCED,
            slides = listOf(
                LyricSlide(
                    id = "s1",
                    label = "Verse 1",
                    lines = "Morning breaks with mercies new\nEvery breath belongs to You\nHands lifted high in gratitude\nFor all You've done and all You do"
                ),
                LyricSlide(
                    id = "s2",
                    label = "Pre-Chorus",
                    lines = "You turn our mourning into dancing\nEvery shadow fades in Your light"
                ),
                LyricSlide(
                    id = "s3",
                    label = "Chorus",
                    lines = "We will sing of Your goodness all our days\nHeart and soul overflowing with Your praise\nForever faithful, forever true\nOur joy is found in You"
                ),
                LyricSlide(
                    id = "s4",
                    label = "Bridge",
                    lines = "Hallelujah, our God reigns\nAbove the earth, above all names"
                )
            )
        ),
        MasterSongEntity(
            id = "seed_ikaw_ang_ilaw",
            title = "Ikaw Ang Ilaw (Lead Me Home)",
            language = SongLanguage.TAGALOG,
            mood = SongMood.SOLEMN,
            creatorUid = SEED_CREATOR_UID,
            updatedAt = now,
            isDeleted = false,
            syncStatus = SyncStatus.SYNCED,
            slides = listOf(
                LyricSlide(
                    id = "s1",
                    label = "Verse 1",
                    lines = "When the noise fades and my heart is still\nI surrender to Your perfect will\nSa katahimikan naririnig Kita\nNaghihintay sa Iyong salita"
                ),
                LyricSlide(
                    id = "s2",
                    label = "Chorus",
                    lines = "Ikaw ang ilaw sa bawat hakbang\nYou are the anchor when my strength is gone\nLead me home into Your grace\nDito sa piling Mo, O Diyos"
                ),
                LyricSlide(
                    id = "s3",
                    label = "Bridge",
                    lines = "Hold me close, never let me go\nSa'Yo lamang ang puso ko"
                )
            )
        )
    )
}
