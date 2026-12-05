package com.example.util

/**
 * Formatter for Arabic Islamic texts (Tafsir, Hadith, Seerah, Explanations).
 *
 * Rules:
 * - Quranic verses (Mushaf) and Prophetic Hadiths keep their diacritics intact by default
 *   and NEVER have diacritics stripped.
 * - Tafsir commentaries and ordinary explanatory texts obey the user's `showDiacritics` option
 *   and are cleanly segmented into titled sections and well-spaced, readable paragraphs.
 */
object ArabicTextFormatter {

  // Standard Arabic tashkeel (harakat) + Quranic stop/annotation marks, preserving all letters & hamzas.
  private val TASHKEEL_REGEX = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED]")
  private val HTML_LINE_BREAK_REGEX = Regex("<\\s*(br\\s*/?|/p|/div|/li|li)\\s*>", RegexOption.IGNORE_CASE)
  private val HTML_TAG_REGEX = Regex("<[^>]+>")
  private val MULTI_SPACE_REGEX = Regex("[ \\t\\xA0]{2,}")

  // Common Arabic Tafsir transition phrases that signal a logical paragraph/section break
  private val TAFSIR_TRANSITION_REGEX = Regex(
    "(?<=\\S)\\s+(?=(وقوله\\s+تعالى|وقوله\\s*:|قوله\\s+تعالى|قوله\\s*:|والمعنى\\s*:?|المعنى\\s*:|فإن\\s+قيل|والصحيح\\s+|والأظهر\\s+|وأما\\s+قوله|قال\\s+ابن\\s+|قال\\s+مجاهد|قال\\s+قتادة|روي\\s+عن|روى\\s+|أحدهما\\s*:|الثاني\\s*:|الثالث\\s*:|الرابع\\s*:|\\(\\d+\\)|[١-٩]-))",
  )

  private val MATN_BOUNDARY_KEYWORDS = listOf(
    "قال رسول الله",
    "قال النبي",
    "أن رسول الله",
    "أن النبي",
    "سمعت رسول الله",
    "سمعت النبي",
    "عن النبي",
    "عن رسول الله",
  )

  data class StructuredHadith(
    val isnadOrIntro: String?,
    val matnParagraphs: List<String>,
  )

  data class StructuredSection(
    val heading: String? = null,
    val paragraphs: List<String>,
  )

  fun toArabicDigits(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
      if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
  }

  fun stripTashkeelOnly(text: String): String {
    return TASHKEEL_REGEX.replace(text, "")
  }

  fun applyDiacriticsOption(text: String, showDiacritics: Boolean): String {
    return if (showDiacritics) text else stripTashkeelOnly(text)
  }

  /**
   * Cuts the opening Basmalah prefix ONLY from Ayah 1 of Surahs 2..114 (excluding Surah 9 At-Tawbah),
   * because Quran APIs prepend Basmalah onto Ayah 1 while Mushaf displays it in the Surah header.
   * - Surah 1 (Al-Fatihah): Basmalah IS Ayah 1, kept untouched.
   * - Surah 9 (At-Tawbah): Has no Basmalah, kept untouched.
   * - Any Ayah > 1 (e.g. Surah 27 Ayah 30): Kept 100% untouched.
   */
  fun stripLeadingBasmalahFromAyah1(
    surahNumber: Int,
    ayahNumberInSurah: Int,
    rawText: String,
  ): String {
    if (surahNumber == 1 || surahNumber == 9 || ayahNumberInSurah != 1) {
      return rawText
    }
    val trimmed = rawText.trimStart('\uFEFF', ' ', '\t', '\n', '\r', '\u00A0')
    if (trimmed.isEmpty()) return rawText

    val norm = StringBuilder(trimmed.length)
    val endIdxAfterChar = ArrayList<Int>(trimmed.length)
    var lastWasSpace = true

    for (i in trimmed.indices) {
      val ch = trimmed[i]
      if (ch == '\u0640' || TASHKEEL_REGEX.matches(ch.toString())) {
        continue
      }
      if (ch.isWhitespace() || ch == '\u00A0') {
        if (!lastWasSpace) {
          norm.append(' ')
          endIdxAfterChar.add(i + 1)
          lastWasSpace = true
        }
        continue
      }
      lastWasSpace = false
      val mapped = when (ch) {
        'ٱ', 'أ', 'إ', 'آ' -> 'ا'
        else -> ch
      }
      norm.append(mapped)
      endIdxAfterChar.add(i + 1)
    }

    val target = "بسم الله الرحمن الرحيم"
    val normStr = norm.toString()
    if (!normStr.startsWith(target)) {
      return rawText
    }
    var cutIdx = endIdxAfterChar[target.length - 1]
    while (cutIdx < trimmed.length) {
      val ch = trimmed[cutIdx]
      if (ch.isWhitespace() || ch == '\u00A0' || ch == '\u0640' || TASHKEEL_REGEX.matches(ch.toString())) {
        cutIdx++
      } else {
        break
      }
    }
    val remainder = trimmed.substring(cutIdx).trim()
    return if (remainder.isNotEmpty()) remainder else rawText
  }

  fun cleanHtmlAndEntities(raw: String): String {
    if (raw.isBlank()) return ""
    var cleaned = HTML_LINE_BREAK_REGEX.replace(raw, "\n")
    cleaned = HTML_TAG_REGEX.replace(cleaned, "")
    cleaned = cleaned
      .replace("&nbsp;", " ")
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .replace("&laquo;", "«")
      .replace("&raquo;", "»")
      .replace("&#171;", "«")
      .replace("&#187;", "»")
      .replace("\r\n", "\n")
      .replace('\r', '\n')
    return cleaned
      .lines()
      .map { MULTI_SPACE_REGEX.replace(it.trim(), " ") }
      .joinToString("\n")
      .replace(Regex("\n{3,}"), "\n\n")
      .trim()
  }

  fun formatTafsirParagraphs(raw: String, showDiacritics: Boolean): List<String> {
    val cleaned = cleanHtmlAndEntities(raw)
    if (cleaned.isBlank()) return emptyList()

    val preSplit = TAFSIR_TRANSITION_REGEX.replace(cleaned, "\n")
    val rawBlocks = preSplit
      .split('\n')
      .map { it.trim() }
      .filter { it.isNotEmpty() }

    val result = mutableListOf<String>()
    for (block in rawBlocks) {
      val chunks = splitLongArabicBlock(block, maxChunkChars = 200)
      chunks.forEach { chunk ->
        val formatted = applyDiacriticsOption(chunk, showDiacritics).trim()
        if (formatted.isNotEmpty()) result.add(formatted)
      }
    }
    return result
  }

  /**
   * Formats Tafsir commentary into titled sections with readable, spaced paragraphs.
   */
  fun formatTafsirSections(raw: String, showDiacritics: Boolean): List<StructuredSection> {
    val paragraphs = formatTafsirParagraphs(raw, showDiacritics)
    if (paragraphs.isEmpty()) return emptyList()
    if (paragraphs.size == 1) {
      return listOf(StructuredSection(heading = "التفسير والبيان", paragraphs = paragraphs))
    }

    val sections = mutableListOf<StructuredSection>()
    var currentHeading = "المعنى الإجمالي والتفسير"
    val currentParas = mutableListOf<String>()

    fun flushSection() {
      if (currentParas.isNotEmpty()) {
        sections.add(StructuredSection(heading = currentHeading, paragraphs = currentParas.toList()))
        currentParas.clear()
      }
    }

    for ((idx, para) in paragraphs.withIndex()) {
      val detectedHeading = detectTafsirHeading(stripTashkeelOnly(para))
      if (idx > 0 && detectedHeading != null && detectedHeading != currentHeading && currentParas.isNotEmpty()) {
        flushSection()
        currentHeading = detectedHeading
      } else if (idx == 0 && detectedHeading != null) {
        currentHeading = detectedHeading
      }
      currentParas.add(para)
    }
    flushSection()
    return sections
  }

  private fun detectTafsirHeading(normPara: String): String? {
    return when {
      normPara.startsWith("وقوله تعالى") || normPara.startsWith("قوله تعالى") || normPara.startsWith("وقوله:") -> "تفسير الآية وبيان ألفاظها"
      normPara.startsWith("والمعنى") || normPara.startsWith("المعنى") || normPara.startsWith("أي:") -> "بيان المعنى والمراد"
      normPara.startsWith("قال ابن") || normPara.startsWith("قال مجاهد") || normPara.startsWith("قال قتادة") || normPara.startsWith("روي عن") || normPara.startsWith("روى ") -> "أقوال السلف والمفسرين"
      normPara.startsWith("فإن قيل") || normPara.startsWith("والصحيح") || normPara.startsWith("والأظهر") || normPara.startsWith("أحدهما") || normPara.startsWith("الثاني") -> "الوجوه والأقوال العلمية"
      else -> null
    }
  }

  /**
   * Formats Seerah or explanatory prose into titled sections with comfortable paragraphs.
   */
  fun formatSeerahSections(raw: String, showDiacritics: Boolean): List<StructuredSection> {
    val paragraphs = formatStructuredParagraphs(raw, showDiacritics)
    if (paragraphs.isEmpty()) return emptyList()
    if (paragraphs.size <= 2) {
      return listOf(StructuredSection(heading = "سياق الحدث وتفاصيله", paragraphs = paragraphs))
    }

    val sections = mutableListOf<StructuredSection>()
    // Group into clear narrative stages so long Seerah chapters read effortlessly
    val firstStageEnd = 1.coerceAtLeast(paragraphs.size / 3)
    val secondStageEnd = (paragraphs.size * 2) / 3

    sections.add(
      StructuredSection(
        heading = "١. السياق والمقدّمات",
        paragraphs = paragraphs.subList(0, firstStageEnd),
      )
    )
    if (secondStageEnd > firstStageEnd) {
      sections.add(
        StructuredSection(
          heading = "٢. تفاصيل الحدث والموقف النبوي",
          paragraphs = paragraphs.subList(firstStageEnd, secondStageEnd),
        )
      )
    }
    if (secondStageEnd < paragraphs.size) {
      sections.add(
        StructuredSection(
          heading = "٣. الأثر والدروس والعبر",
          paragraphs = paragraphs.subList(secondStageEnd, paragraphs.size),
        )
      )
    }
    return sections
  }

  /**
   * Formats ordinary explanatory text (Seerah, Hadith commentary, Dua context, narrators) into neat paragraphs
   * while honoring `showDiacritics`.
   */
  fun formatStructuredParagraphs(raw: String, showDiacritics: Boolean): List<String> {
    val cleaned = cleanHtmlAndEntities(raw)
    if (cleaned.isBlank()) return emptyList()

    val withBreaks = cleaned
      .replace(Regex("(?<=\\S)\\s+(?=([١-٩]\\.|\\d+\\.|•|-\\s))"), "\n")

    val result = mutableListOf<String>()
    for (line in withBreaks.split('\n')) {
      val trimmed = line.trim()
      if (trimmed.isEmpty()) continue
      val chunks = splitLongArabicBlock(trimmed, maxChunkChars = 210)
      chunks.forEach { chunk ->
        val finalChunk = applyDiacriticsOption(chunk, showDiacritics).trim()
        if (finalChunk.isNotEmpty()) result.add(finalChunk)
      }
    }
    return result
  }

  /**
   * Formats a Prophetic Hadith into an optional Isnad (chain) header and structured Matn paragraphs.
   * NEVER strips diacritics from the Hadith wording!
   */
  fun formatHadith(rawText: String): StructuredHadith {
    val cleaned = cleanHtmlAndEntities(rawText)
    if (cleaned.isBlank()) {
      return StructuredHadith(isnadOrIntro = null, matnParagraphs = emptyList())
    }

    val guillemetIdx = cleaned.indexOf('«')
    if (guillemetIdx in 12..260) {
      val intro = cleaned.substring(0, guillemetIdx).trim().trimEnd(':', '،')
      val matn = cleaned.substring(guillemetIdx).trim()
      if (intro.length >= 12 && matn.isNotEmpty()) {
        return StructuredHadith(
          isnadOrIntro = intro,
          matnParagraphs = splitLongHadithMatn(matn),
        )
      }
    }

    val splitCharIndex = findMatnBoundaryIndex(cleaned)
    if (splitCharIndex != null && splitCharIndex in 12 until cleaned.length - 10) {
      val intro = cleaned.substring(0, splitCharIndex).trim().trimEnd(':', '،')
      val matn = cleaned.substring(splitCharIndex).trim()
      if (intro.isNotEmpty() && matn.isNotEmpty()) {
        return StructuredHadith(
          isnadOrIntro = intro,
          matnParagraphs = splitLongHadithMatn(matn),
        )
      }
    }

    return StructuredHadith(
      isnadOrIntro = null,
      matnParagraphs = splitLongHadithMatn(cleaned),
    )
  }

  private fun splitLongHadithMatn(matn: String): List<String> {
    val lines = matn.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    val out = mutableListOf<String>()
    for (line in lines) {
      out.addAll(splitLongArabicBlock(line, maxChunkChars = 185))
    }
    return out
  }

  private fun splitLongArabicBlock(block: String, maxChunkChars: Int): List<String> {
    if (block.length <= maxChunkChars) return listOf(block)

    val sentenceTokens = block.split(Regex("(?<=[.؟!؛:])\\s+"))
    if (sentenceTokens.size <= 1) return listOf(block)

    val chunks = mutableListOf<String>()
    val current = StringBuilder()
    var sentenceCountInChunk = 0

    for (sentence in sentenceTokens) {
      val cleanSentence = sentence.trim()
      if (cleanSentence.isEmpty()) continue
      val wouldExceed = current.isNotEmpty() &&
        (current.length + cleanSentence.length + 1 > maxChunkChars || sentenceCountInChunk >= 2)
      if (wouldExceed) {
        chunks.add(current.toString().trim())
        current.clear()
        sentenceCountInChunk = 0
      }
      if (current.isNotEmpty()) current.append(' ')
      current.append(cleanSentence)
      sentenceCountInChunk++
    }
    if (current.isNotEmpty()) {
      chunks.add(current.toString().trim())
    }
    return chunks
  }

  private fun findMatnBoundaryIndex(original: String): Int? {
    val normBuilder = StringBuilder(original.length)
    val origIndexMap = ArrayList<Int>(original.length)

    for (i in original.indices) {
      val ch = original[i]
      if (!TASHKEEL_REGEX.matches(ch.toString())) {
        val normalizedCh = when (ch) {
          'أ', 'إ', 'آ' -> 'ا'
          'ى' -> 'ي'
          else -> ch
        }
        normBuilder.append(normalizedCh)
        origIndexMap.add(i)
      }
    }

    val normStr = normBuilder.toString()
    var bestOrigIdx: Int? = null

    for (keyword in MATN_BOUNDARY_KEYWORDS) {
      val normKeyword = keyword
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
      val matchNormIdx = normStr.indexOf(normKeyword)
      if (matchNormIdx >= 10 && matchNormIdx < origIndexMap.size) {
        val candidateOrigIdx = origIndexMap[matchNormIdx]
        if (bestOrigIdx == null || candidateOrigIdx < bestOrigIdx) {
          bestOrigIdx = candidateOrigIdx
        }
      }
    }
    return bestOrigIdx
  }
}
