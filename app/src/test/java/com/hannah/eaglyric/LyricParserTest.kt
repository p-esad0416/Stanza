package com.hannah.eaglyric

import com.hannah.eaglyric.data.parser.LyricParser
import com.hannah.eaglyric.model.ResolvedSlide
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricParserTest {

    @Test
    fun `parsePastedLyrics splits by blank lines and strips section headers`() {
        val raw = """
            Verse 1:
            Ikaw ay mabuti bawat sandali
            Laging tapat sa bawat pangako Mo

            [Chorus]
            Salamat Panginoon sa kabutihan Mo
            Purihin Ka ng buong puso ko

            Koro:
            Salamat Panginoon

            Bridge
            Karapat-dapat Kang sambahin
        """.trimIndent()

        val slides = LyricParser.parsePastedLyrics(raw)

        assertEquals(4, slides.size)
        assertEquals("Verse 1", slides[0].label)
        assertEquals("Ikaw ay mabuti bawat sandali\nLaging tapat sa bawat pangako Mo", slides[0].lines)

        assertEquals("Chorus", slides[1].label)
        assertEquals("Salamat Panginoon sa kabutihan Mo\nPurihin Ka ng buong puso ko", slides[1].lines)

        assertEquals("Chorus", slides[2].label)
        assertEquals("Salamat Panginoon", slides[2].lines)

        assertEquals("Bridge", slides[3].label)
        assertEquals("Karapat-dapat Kang sambahin", slides[3].lines)
    }

    @Test
    fun `parsePastedLyrics attaches orphan header block to next lyric paragraph`() {
        val raw = """
            [Chorus]

            You turn our mourning into dancing
            Every shadow fades in Your light
        """.trimIndent()

        val slides = LyricParser.parsePastedLyrics(raw)

        assertEquals(1, slides.size)
        assertEquals("Chorus", slides[0].label)
        assertEquals("You turn our mourning into dancing\nEvery shadow fades in Your light", slides[0].lines)
    }

    @Test
    fun `extractUniqueJumpSections keeps first index of each unique label`() {
        val slides = listOf(
            ResolvedSlide("i1", "s1", "Verse 1", "Line 1"),
            ResolvedSlide("i2", "s2", "Chorus", "Line 2"),
            ResolvedSlide("i3", "s3", "Verse 2", "Line 3"),
            ResolvedSlide("i4", "s2", "Chorus", "Line 2"),
            ResolvedSlide("i5", "s4", "Bridge", "Line 4")
        )

        val jumps = LyricParser.extractUniqueJumpSections(slides)

        assertEquals(4, jumps.size)
        assertEquals("Verse 1" to 0, jumps[0].label to jumps[0].firstSlideIndex)
        assertEquals("Chorus" to 1, jumps[1].label to jumps[1].firstSlideIndex)
        assertEquals("Verse 2" to 2, jumps[2].label to jumps[2].firstSlideIndex)
        assertEquals("Bridge" to 4, jumps[3].label to jumps[3].firstSlideIndex)
    }
}
