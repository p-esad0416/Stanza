// Exact 1:1 ES Module port of com.hannah.eaglyric.data.parser.LyricParser

export const SECTION_PRESETS = [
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
];

const HEADER_REGEX = /^\s*[\[(]?\s*(intro|verse(?:\s*\d+)?|v\s*\d+|talata(?:\s*\d+)?|pre[\s-]*chorus(?:\s*\d+)?|chorus(?:\s*\d+)?|koro(?:\s*\d+)?|refrain(?:\s*\d+)?|bridge(?:\s*\d+)?|tulay(?:\s*\d+)?|tag(?:\s*\d+)?|vamp(?:\s*\d+)?|coda|outro|ending)\s*[\])]?\s*:?\s*$/i;

const INLINE_HEADER_PREFIX_REGEX = /^\s*[\[(]\s*(intro|verse(?:\s*\d+)?|talata(?:\s*\d+)?|pre[\s-]*chorus(?:\s*\d+)?|chorus(?:\s*\d+)?|koro(?:\s*\d+)?|refrain(?:\s*\d+)?|bridge(?:\s*\d+)?|tulay(?:\s*\d+)?|tag(?:\s*\d+)?|vamp(?:\s*\d+)?|coda|outro|ending)\s*[\])]\s*:?\s+(.+)$/i;

export function standardizeLabel(rawTag) {
  const cleaned = String(rawTag || "").trim().replace(/\s+/g, " ").toLowerCase();
  const numMatch = cleaned.match(/(\d+)$/);
  const numberSuffix = numMatch ? numMatch[1] : null;

  if (cleaned.startsWith("pre")) {
    return numberSuffix ? `Pre-Chorus ${numberSuffix}` : "Pre-Chorus";
  }
  if (cleaned.startsWith("chorus") || cleaned.startsWith("koro") || cleaned.startsWith("refrain")) {
    return numberSuffix ? `Chorus ${numberSuffix}` : "Chorus";
  }
  if (cleaned.startsWith("verse") || cleaned.startsWith("talata") || /^v\s*\d+$/.test(cleaned)) {
    return numberSuffix ? `Verse ${numberSuffix}` : "Verse";
  }
  if (cleaned.startsWith("bridge") || cleaned.startsWith("tulay")) {
    return numberSuffix ? `Bridge ${numberSuffix}` : "Bridge";
  }
  if (cleaned.startsWith("intro")) {
    return "Intro";
  }
  if (cleaned.startsWith("outro") || cleaned.startsWith("ending") || cleaned.startsWith("coda")) {
    return "Outro";
  }
  if (cleaned.startsWith("tag")) {
    return numberSuffix ? `Tag ${numberSuffix}` : "Tag";
  }
  if (cleaned.startsWith("vamp")) {
    return numberSuffix ? `Vamp ${numberSuffix}` : "Vamp";
  }

  const trimmed = String(rawTag || "").trim();
  if (!trimmed) return "Verse 1";
  return trimmed.charAt(0).toUpperCase() + trimmed.slice(1);
}

/**
 * Splits raw pasted lyrics into normalized slides matching Stanza Android's LyricParser.
 * @param {string} rawText
 * @param {Record<number, string>} [labelOverrides]
 * @returns {Array<{id: string, label: string, lines: string}>}
 */
export function parsePastedLyrics(rawText, labelOverrides = {}) {
  const normalized = String(rawText || "")
    .replace(/\r\n/g, "\n")
    .replace(/\r/g, "\n")
    .trim();

  if (!normalized) return [];

  const rawBlocks = normalized
    .split(/\n\s*\n+/)
    .map((b) => b.trim())
    .filter((b) => b.length > 0);

  const slides = [];
  let pendingOrphanLabel = null;
  let fallbackVerseCounter = 1;

  for (const block of rawBlocks) {
    const lines = block.split("\n").map((line) => line.replace(/\s+$/, ""));
    const firstLine = (lines[0] || "").trim();

    const standaloneMatch = firstLine.match(HEADER_REGEX);
    if (standaloneMatch) {
      const standardized = standardizeLabel(standaloneMatch[1]);
      const rest = lines.slice(1);
      while (rest.length > 0 && rest[0].trim() === "") {
        rest.shift();
      }
      const remainingLines = rest.join("\n").trim();
      if (!remainingLines) {
        pendingOrphanLabel = standardized;
      } else {
        slides.push({
          id: `slide_${slides.length}`,
          label: standardized,
          lines: remainingLines
        });
        pendingOrphanLabel = null;
      }
      continue;
    }

    const inlineMatch = firstLine.match(INLINE_HEADER_PREFIX_REGEX);
    if (inlineMatch) {
      const standardized = standardizeLabel(inlineMatch[1]);
      const firstContent = inlineMatch[2].trim();
      const rest = lines.slice(1).join("\n").trim();
      const combined = [firstContent, rest].filter((part) => part.length > 0).join("\n");
      if (combined) {
        slides.push({
          id: `slide_${slides.length}`,
          label: standardized,
          lines: combined
        });
      }
      pendingOrphanLabel = null;
      continue;
    }

    const label = pendingOrphanLabel || `Verse ${fallbackVerseCounter++}`;
    pendingOrphanLabel = null;
    slides.push({
      id: `slide_${slides.length}`,
      label,
      lines: lines.join("\n").trim()
    });
  }

  return slides.map((slide, idx) => {
    const override = labelOverrides[idx];
    return override && override.trim() ? { ...slide, label: override.trim() } : slide;
  });
}

/**
 * Reconstructs editable raw text from an existing song's slides array.
 * @param {Array<{id: string, label: string, lines: string}>} slides
 * @returns {string}
 */
export function slidesToEditableText(slides) {
  if (!Array.isArray(slides) || slides.length === 0) return "";
  return slides
    .map((slide) => `[${slide.label || "Verse"}]\n${slide.lines || ""}`)
    .join("\n\n");
}
