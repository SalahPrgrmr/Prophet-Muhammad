package com.example.service.tts

/**
 * Ensures Arabic text passed to any TTS engine is clean and properly diacritized (تشكيل),
 * preserving existing Quranic/Hadith/Dua diacritics while adding standard vocalization to
 * unvocalized Seerah prose and Islamic honorific symbols so Piper / Arabic TTS pronounces
 * words with authentic Fusha harakat (fatḥah, ḍammah, kasrah, sukūn, shaddah).
 */
object ArabicSpeechTextHelper {

  private val DIACRITICS_REGEX = Regex("[\u064B-\u065F\u0670]")
  private val MULTI_SPACE_REGEX = Regex("\\s+")
  private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!؟؛:\\n])\\s+")

  /**
   * High-frequency Islamic, Seerah, grammatical, and prepositional vocabulary
   * vocalized cleanly for Fusha pronunciation when raw narrative text lacks diacritics.
   */
  private val VOCABULARY_TASHKEEL: Map<String, String> = mapOf(
    "في" to "فِي",
    "من" to "مِنْ",
    "على" to "عَلَى",
    "إلى" to "إِلَى",
    "الى" to "إِلَى",
    "عن" to "عَنْ",
    "مع" to "مَعَ",
    "بين" to "بَيْنَ",
    "عند" to "عِنْدَ",
    "بعد" to "بَعْدَ",
    "قبل" to "قَبْلَ",
    "حتى" to "حَتَّى",
    "منذ" to "مُنْذُ",
    "ثم" to "ثُمَّ",
    "أو" to "أَوْ",
    "أن" to "أَنْ",
    "إن" to "إِنَّ",
    "لا" to "لَا",
    "لم" to "لَمْ",
    "لن" to "لَنْ",
    "قد" to "قَدْ",
    "ما" to "مَا",
    "هو" to "هُوَ",
    "هي" to "هِيَ",
    "هم" to "هُمْ",
    "هذا" to "هَذَا",
    "هذه" to "هَذِهِ",
    "ذلك" to "ذَلِكَ",
    "تلك" to "تِلْكَ",
    "الذي" to "الَّذِي",
    "التي" to "الَّتِي",
    "الذين" to "الَّذِينَ",
    "كل" to "كُلِّ",
    "كان" to "كَانَ",
    "كانت" to "كَانَتْ",
    "يكون" to "يَكُونُ",
    "قال" to "قَالَ",
    "قالت" to "قَالَتْ",
    "قالوا" to "قَالُوا",
    "يقول" to "يَقُولُ",
    "الله" to "اللَّهُ",
    "لله" to "لِلَّهِ",
    "بالله" to "بِاللَّهِ",
    "والله" to "وَاللَّهِ",
    "اللهم" to "اللَّهُمَّ",
    "النبي" to "النَّبِيُّ",
    "والنبي" to "وَالنَّبِيُّ",
    "للنبي" to "لِلنَّبِيِّ",
    "رسول" to "رَسُولُ",
    "الرسول" to "الرَّسُولُ",
    "محمد" to "مُحَمَّدٌ",
    "أحمد" to "أَحْمَدُ",
    "الإسلام" to "الإِسْلَامُ",
    "المسلمين" to "المُسْلِمِينَ",
    "المسلمون" to "المُسْلِمُونَ",
    "المؤمنين" to "المُؤْمِنِينَ",
    "الصحابة" to "الصَّحَابَةُ",
    "قريش" to "قُرَيْشٌ",
    "مكة" to "مَكَّةَ",
    "المكرمة" to "المُكَرَّمَةِ",
    "المدينة" to "المَدِينَةِ",
    "المنورة" to "المُنَوَّرَةِ",
    "الكعبة" to "الكَعْبَةِ",
    "المسجد" to "المَسْجِدِ",
    "الحرام" to "الحَرَامِ",
    "النبوي" to "النَّبَوِيِّ",
    "القرآن" to "القُرْآنُ",
    "الكريم" to "الكَرِيمُ",
    "السنة" to "السُّنَّةُ",
    "السيرة" to "السِّيرَةُ",
    "النبوية" to "النَّبَوِيَّةُ",
    "الوحي" to "الوَحْيُ",
    "جبريل" to "جِبْرِيلُ",
    "الهجرة" to "الهِجْرَةُ",
    "الحبشة" to "الحَبَشَةِ",
    "الطائف" to "الطَّائِفِ",
    "بدر" to "بَدْرٍ",
    "أحد" to "أُحُدٍ",
    "الخندق" to "الخَنْدَقِ",
    "الأحزاب" to "الأَحْزَابِ",
    "الحديبية" to "الحُدَيْبِيَةِ",
    "خيبر" to "خَيْبَرَ",
    "حنين" to "حُنَيْنٍ",
    "تبوك" to "تَبُوكَ",
    "الفتح" to "الفَتْحِ",
    "الوداع" to "الوَدَاعِ",
    "غار" to "غَارِ",
    "حراء" to "حِرَاءٍ",
    "ثور" to "ثَوْرٍ",
    "خديجة" to "خَدِيجَةُ",
    "عائشة" to "عَائِشَةُ",
    "فاطمة" to "فَاطِمَةُ",
    "بكر" to "بَكْرٍ",
    "عمر" to "عُمَرُ",
    "عثمان" to "عُثْمَانُ",
    "علي" to "عَلِيٌّ",
    "حمزة" to "حَمْزَةُ",
    "بلال" to "بِلَالٌ",
    "زيد" to "زَيْدٌ",
    "عبد" to "عَبْدُ",
    "المطلب" to "المُطَّلِبِ",
    "طالب" to "طَالِبٍ",
    "جعفر" to "جَعْفَرٌ",
    "الدعاء" to "الدُّعَاءُ",
    "الصلاة" to "الصَّلَاةُ",
    "الزكاة" to "الزَّكَاةُ",
    "الصيام" to "الصِّيَامُ",
    "الحج" to "الحَجُّ",
    "العمرة" to "العُمْرَةُ",
    "رمضان" to "رَمَضَانَ",
    "ربيع" to "رَبِيعٍ",
    "الأول" to "الأَوَّلِ",
    "التوحيد" to "التَّوْحِيدِ",
    "الرحمة" to "الرَّحْمَةُ",
    "الصبر" to "الصَّبْرُ",
    "الشكر" to "الشُّكْرُ",
    "الثبات" to "الثَّبَاتُ",
    "السكينة" to "السَّكِينَةُ",
    "الهداية" to "الهِدَايَةُ",
    "المغفرة" to "المَغْفِرَةُ",
    "الجنة" to "الجَنَّةُ",
    "النار" to "النَّارُ",
    "الدنيا" to "الدُّنْيَا",
    "الآخرة" to "الآخِرَةِ",
    "القلب" to "القَلْبِ",
    "العلم" to "العِلْمِ",
    "الصدق" to "الصِّدْقِ",
    "الأمانة" to "الأَمَانَةِ",
    "الأخلاق" to "الأَخْلَاقِ",
    "العدل" to "العَدْلِ",
    "الحق" to "الحَقِّ",
    "الخير" to "الخَيْرِ",
    "السلام" to "السَّلَامُ",
    "الإيمان" to "الإِيمَانُ",
    "التقوى" to "التَّقْوَى",
    "أهل" to "أَهْلُ",
    "قوم" to "قَوْمٍ",
    "قومه" to "قَوْمِهِ",
    "عام" to "عَامِ",
    "سنة" to "سَنَةِ",
    "يوم" to "يَوْمَ",
    "ليلة" to "لَيْلَةَ",
    "عليه" to "عَلَيْهِ",
    "عليهم" to "عَلَيْهِمْ",
    "لهم" to "لَهُمْ",
    "منهم" to "مِنْهُمْ",
    "فيها" to "فِيهَا",
    "فيهم" to "فِيهِمْ",
  )

  fun prepareForArabicTts(rawText: String): String {
    var cleaned = rawText
      .replace("ﷺ", " صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ ")
      .replace("عز وجل", "عَزَّ وَجَلَّ")
      .replace("سبحانه وتعالى", "سُبْحَانَهُ وَتَعَالَى")
      .replace("عليه السلام", "عَلَيْهِ السَّلَامُ")
      .replace("عليها السلام", "عَلَيْهَا السَّلَامُ")
      .replace("رضي الله عنه", "رَضِيَ اللَّهُ عَنْهُ")
      .replace("رضي الله عنها", "رَضِيَ اللَّهُ عَنْهَا")
      .replace("رضي الله عنهم", "رَضِيَ اللَّهُ عَنْهُمْ")
      .replace("﴿", " ")
      .replace("﴾", " ")
      .replace("«", " ")
      .replace("»", " ")
      .replace("{", " ")
      .replace("}", " ")
      .replace("(", " ")
      .replace(")", " ")
      .replace("[", " ")
      .replace("]", " ")
      .replace("—", "، ")
      .replace("–", "، ")
      .replace("؛", "، ")

    // Add standard vocalization ONLY to tokens that currently lack diacritics
    val tokens = cleaned.split(" ")
    val vocalized = tokens.joinToString(" ") { token ->
      if (token.isBlank() || DIACRITICS_REGEX.containsMatchIn(token)) {
        token
      } else {
        vocalizeBareToken(token)
      }
    }

    return vocalized
      .replace(MULTI_SPACE_REGEX, " ")
      .trim()
  }

  private fun vocalizeBareToken(token: String): String {
    val leadingPunct = token.takeWhile { !it.isLetterOrDigit() }
    val trailingPunct = token.takeLastWhile { !it.isLetterOrDigit() }
    val coreEnd = (token.length - trailingPunct.length).coerceAtLeast(leadingPunct.length)
    val core = token.substring(leadingPunct.length, coreEnd)
    if (core.isEmpty()) return token

    val mapped = VOCABULARY_TASHKEEL[core]
    if (mapped != null) {
      return "$leadingPunct$mapped$trailingPunct"
    }
    return token
  }

  fun splitSentencesForStreaming(preparedText: String, maxChars: Int = 240): List<String> {
    if (preparedText.length <= maxChars) return listOf(preparedText)
    val rawSentences = preparedText.split(SENTENCE_SPLIT_REGEX)
    val result = mutableListOf<String>()
    val current = StringBuilder()

    for (sentence in rawSentences) {
      val s = sentence.trim()
      if (s.isEmpty()) continue
      if (s.length > maxChars) {
        if (current.isNotEmpty()) {
          result.add(current.toString().trim())
          current.clear()
        }
        // Further split on Arabic comma when a sentence is very long
        val subClauses = s.split(Regex("(?<=،)\\s+"))
        val clauseBuf = StringBuilder()
        for (clause in subClauses) {
          if (clauseBuf.isNotEmpty() && clauseBuf.length + clause.length + 1 > maxChars) {
            result.add(clauseBuf.toString().trim())
            clauseBuf.clear()
          }
          if (clauseBuf.isNotEmpty()) clauseBuf.append(' ')
          clauseBuf.append(clause)
        }
        if (clauseBuf.isNotEmpty()) {
          result.add(clauseBuf.toString().trim())
        }
        continue
      }
      if (current.isNotEmpty() && current.length + s.length + 1 > maxChars) {
        result.add(current.toString().trim())
        current.clear()
      }
      if (current.isNotEmpty()) current.append(' ')
      current.append(s)
    }
    if (current.isNotEmpty()) {
      result.add(current.toString().trim())
    }
    return result.ifEmpty { listOf(preparedText) }
  }
}
