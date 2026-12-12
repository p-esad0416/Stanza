package com.hannah.eaglyric.data.parser

import com.hannah.eaglyric.model.JumpSection
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.ResolvedSlide

object LyricParser {

    private val headerRegex = Regex(
        pattern = """^\s*[\[(]?\s*(intro|verse(?:\s*\d+)?|v\s*\d+|talata(?:\s*\d+)?|pre[\s-]*chorus(?:\s*\d+)?|chorus(?:\s*\d+)?|koro(?:\s*\d+)?|refrain(?:\s*\d+)?|bridge(?:\s*\d+)?|tulay(?:\s*\d+)?|tag(?:\s*\d+)?|vamp(?:\s*\d+)?|coda|outro|ending)\s*[\])]?\s*:?\s*$""",
        option = RegexOption.IGNORE_CASE
    )

    private val inlineHeaderPrefixRegex = Regex(
        pattern = """^\s*[\[(]\s*(intro|verse(?:\s*\d+)?|talata(?:\s*\d+)?|pre[\s-]*chorus(?:\s*\d+)?|chorus(?:\s*\d+)?|koro(?:\s*\d+)?|refrain(?:\s*\d+)?|bridge(?:\s*\d+)?|tulay(?:\s*\d+)?|tag(?:\s*\d+)?|vamp(?:\s*\d+)?|coda|outro|ending)\s*[\])]\s*:?\s+(.+)$""",
        option = RegexOption.IGNORE_CASE
    )

    fun parsePastedLyrics(rawText: String): List<LyricSlide> {
        val normalized = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()
        if (normalized.isBlank()) return emptyList()

        val rawBlocks = normalized
            .split(Regex("""\n\s*\n+"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val slides = mutableListOf<LyricSlide>()
        var pendingOrphanLabel: String? = null
        var fallbackVerseCounter = 1

        for (block in rawBlocks) {
            val lines = block.lines().map { it.trimEnd() }
            val firstLine = lines.firstOrNull()?.trim().orEmpty()

            val standaloneMatch = headerRegex.matchEntire(firstLine)
            if (standaloneMatch != null) {
                val standardized = standardizeLabel(standaloneMatch.groupValues[1])
                val remainingLines = lines.drop(1)
                    .dropWhile { it.isBlank() }
                    .joinToString("\n")
                    .trim()
                if (remainingLines.isBlank()) {
                    pendingOrphanLabel = standardized
                } else {
                    slides += LyricSlide(
                        id = "slide_${slides.size}",
                        label = standardized,
                        lines = remainingLines
                    )
                    pendingOrphanLabel = null
                }
                continue
            }

            val inlineMatch = inlineHeaderPrefixRegex.matchEntire(firstLine)
            if (inlineMatch != null) {
                val standardized = standardizeLabel(inlineMatch.groupValues[1])
                val firstContent = inlineMatch.groupValues[2].trim()
                val rest = lines.drop(1).joinToString("\n").trim()
                val combined = listOf(firstContent, rest)
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
                if (combined.isNotBlank()) {
                    slides += LyricSlide(
                        id = "slide_${slides.size}",
                        label = standardized,
                        lines = combined
                    )
                }
                pendingOrphanLabel = null
                continue
            }

            val label = pendingOrphanLabel ?: "Verse ${fallbackVerseCounter++}"
            pendingOrphanLabel = null
            slides += LyricSlide(
                id = "slide_${slides.size}",
                label = label,
                lines = lines.joinToString("\n").trim()
            )
        }

        return slides
    }

    fun standardizeLabel(rawTag: String): String {
        val cleaned = rawTag.trim().replace(Regex("""\s+"""), " ").lowercase()
        val numberSuffix = Regex("""(\d+)$""").find(cleaned)?.groupValues?.get(1)
        return when {
            cleaned.startsWith("pre") ->
                if (numberSuffix != null) "Pre-Chorus $numberSuffix" else "Pre-Chorus"
            cleaned.startsWith("chorus") || cleaned.startsWith("koro") || cleaned.startsWith("refrain") ->
                if (numberSuffix != null) "Chorus $numberSuffix" else "Chorus"
            cleaned.startsWith("verse") || cleaned.startsWith("talata") || cleaned.matches(Regex("""^v\s*\d+$""")) ->
                if (numberSuffix != null) "Verse $numberSuffix" else "Verse"
            cleaned.startsWith("bridge") || cleaned.startsWith("tulay") ->
                if (numberSuffix != null) "Bridge $numberSuffix" else "Bridge"
            cleaned.startsWith("intro") -> "Intro"
            cleaned.startsWith("outro") || cleaned.startsWith("ending") || cleaned.startsWith("coda") -> "Outro"
            cleaned.startsWith("tag") -> if (numberSuffix != null) "Tag $numberSuffix" else "Tag"
            cleaned.startsWith("vamp") -> if (numberSuffix != null) "Vamp $numberSuffix" else "Vamp"
            else -> rawTag.trim().replaceFirstChar { it.uppercaseChar() }
        }
    }

    fun extractUniqueJumpSections(slides: List<ResolvedSlide>): List<JumpSection> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<JumpSection>()
        slides.forEachIndexed { index, slide ->
            val key = slide.label.trim().lowercase()
            if (key.isNotEmpty() && seen.add(key)) {
                result += JumpSection(
                    label = slide.label.trim(),
                    firstSlideIndex = index
                )
            }
        }
        return result
    }
}
