package com.example.data.repository

import android.content.Context
import com.example.data.local.CachedHadithEntity
import com.example.data.local.HadithDao
import com.example.data.model.HadithItem
import com.example.data.model.HadithSectionMeta
import com.example.data.remote.NetworkModule
import com.example.data.seed.HadithSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

class HadithRepository(
  private val context: Context,
  private val hadithDao: HadithDao,
) {

  private val ttlMillis = 7L * 24L * 60L * 60L * 1000L // 7-day cache TTL

  private val arabicSectionsByBook: Map<String, Map<Int, String>> by lazy {
    loadScholarlySectionsFromAssets()
  }

  private fun loadScholarlySectionsFromAssets(): Map<String, Map<Int, String>> {
    return try {
      val jsonStr = context.assets.open("hadith_sections_ar.json").bufferedReader().use { it.readText() }
      val root = JSONObject(jsonStr)
      val out = mutableMapOf<String, Map<Int, String>>()
      val books = root.keys()
      while (books.hasNext()) {
        val bookId = books.next()
        val obj = root.optJSONObject(bookId) ?: continue
        val map = mutableMapOf<Int, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val num = k.toIntOrNull() ?: continue
          val title = obj.optString(k).trim()
          if (title.isNotEmpty()) map[num] = title
        }
        out[bookId] = map
      }
      out
    } catch (_: Exception) {
      emptyMap()
    }
  }

  fun resolveSectionTitleAr(bookId: String, sectionNumber: Int, rawApiOrCachedTitle: String = ""): String {
    val curated = arabicSectionsByBook[bookId]?.get(sectionNumber)
    if (!curated.isNullOrBlank()) return curated

    val cleaned = rawApiOrCachedTitle
      .removePrefix("باب $sectionNumber:")
      .trim()
    if (cleaned.isNotBlank() && containsArabic(cleaned) && !containsLatinLetters(cleaned)) {
      return cleaned
    }
    return if (bookId == "nawawi") "الأربعون النووية (جوامع الكلم)" else "الباب رقم $sectionNumber"
  }

  fun observeBookHadiths(bookId: String): Flow<List<HadithItem>> =
    hadithDao.observeBookHadiths(bookId).map { list ->
      if (list.isNotEmpty()) {
        list.map { entity ->
          entity.toDomain().copy(
            sectionTitleAr = resolveSectionTitleAr(entity.bookId, entity.sectionNumber, entity.sectionTitleAr),
          )
        }
      } else {
        HadithSeedData.bundledHadiths.filter { it.bookId == bookId }
      }
    }

  suspend fun fetchBookSections(bookId: String): Result<List<HadithSectionMeta>> =
    withContext(Dispatchers.IO) {
      val book = HadithSeedData.books.firstOrNull { it.id == bookId }
        ?: return@withContext Result.failure(IllegalArgumentException("كتاب غير معروف"))

      if (book.id == "nawawi") {
        return@withContext Result.success(
          listOf(HadithSectionMeta(1, resolveSectionTitleAr("nawawi", 1))),
        )
      }

      val curatedMap = arabicSectionsByBook[bookId].orEmpty()
      val merged = linkedMapOf<Int, String>()
      curatedMap.toSortedMap().forEach { (num, title) ->
        merged[num] = title
      }

      // Optionally enrich missing section numbers from Arabic edition metadata, strictly filtering out non-Arabic strings
      try {
        val infoUrl = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/info.json"
        val req = Request.Builder().url(infoUrl).build()
        val jsonStr = NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
          if (resp.isSuccessful) resp.body?.string() else null
        }
        if (!jsonStr.isNullOrBlank()) {
          val root = JSONObject(jsonStr)
          val bookKey = book.editionKey.removePrefix("ara-")
          val sectionsObj = root.optJSONObject(bookKey)?.optJSONObject("metadata")?.optJSONObject("sections")
          if (sectionsObj != null) {
            val keys = sectionsObj.keys()
            while (keys.hasNext()) {
              val k = keys.next()
              val secNum = k.toIntOrNull() ?: continue
              if (secNum <= 0) continue
              val rawTitle = sectionsObj.optString(k).trim()
              if (!merged.containsKey(secNum)) {
                merged[secNum] = resolveSectionTitleAr(bookId, secNum, rawTitle)
              }
            }
          }
        }
      } catch (_: Exception) {
        // Offline or network issue: curated local Arabic catalog covers all 8 books cleanly
      }

      val result = if (merged.isNotEmpty()) {
        merged.entries.sortedBy { it.key }.map { HadithSectionMeta(it.key, it.value) }
      } else {
        (1..book.sectionCount).map { HadithSectionMeta(it, "الباب رقم $it") }
      }
      Result.success(result)
    }

  suspend fun fetchSectionHadiths(
    bookId: String,
    sectionNumber: Int,
    sectionTitle: String,
  ): Result<List<HadithItem>> = withContext(Dispatchers.IO) {
    val book = HadithSeedData.books.firstOrNull { it.id == bookId }
      ?: return@withContext Result.failure(IllegalArgumentException("كتاب غير معروف"))

    val resolvedTitleAr = resolveSectionTitleAr(bookId, sectionNumber, sectionTitle)
    val cached = hadithDao.getSectionHadithsOnce(bookId, sectionNumber)
    val now = System.currentTimeMillis()
    if (cached.isNotEmpty() && (now - cached.first().fetchedAt) < ttlMillis) {
      return@withContext Result.success(
        cached.map { entity ->
          entity.toDomain().copy(
            sectionTitleAr = resolveSectionTitleAr(entity.bookId, entity.sectionNumber, entity.sectionTitleAr),
            gradeAr = normalizeArabicGrade(entity.gradeAr, bookId),
          )
        },
      )
    }

    return@withContext try {
      val url = if (book.id == "nawawi") {
        "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-nawawi.min.json"
      } else {
        "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/${book.editionKey}/sections/$sectionNumber.min.json"
      }
      val req = Request.Builder().url(url).build()
      val jsonStr = NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) error("تعذر جلب الأحاديث (${resp.code})")
        resp.body?.string() ?: error("بيانات فارغة")
      }
      val root = JSONObject(jsonStr)
      val arr = root.optJSONArray("hadiths")
      val parsed = mutableListOf<CachedHadithEntity>()
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val num = obj.optInt("hadithnumber", i + 1)
          val text = obj.optString("text", "").trim()
          if (text.isEmpty()) continue
          val gradesArr = obj.optJSONArray("grades")
          val rawGrade = buildString {
            if (gradesArr != null && gradesArr.length() > 0) {
              val g = gradesArr.optJSONObject(0)
              val gradeVal = g?.optString("grade").orEmpty()
              val nameVal = g?.optString("name").orEmpty()
              if (gradeVal.isNotEmpty()) append(gradeVal)
              if (nameVal.isNotEmpty()) append(" ($nameVal)")
            }
          }
          val gradeText = normalizeArabicGrade(rawGrade, bookId)

          parsed.add(
            CachedHadithEntity(
              bookId = bookId,
              bookTitleAr = book.titleAr,
              sectionNumber = sectionNumber,
              sectionTitleAr = resolvedTitleAr,
              hadithNumber = num,
              textAr = text,
              narratorAr = extractNarrator(text),
              gradeAr = gradeText,
              extractedDua = HadithSeedData.extractPropheticDua(text),
              fetchedAt = now,
            ),
          )
        }
      }
      if (parsed.isNotEmpty()) {
        hadithDao.insertHadiths(parsed)
        Result.success(parsed.map { it.toDomain() })
      } else if (cached.isNotEmpty()) {
        Result.success(cached.map { it.toDomain().copy(sectionTitleAr = resolvedTitleAr) })
      } else {
        Result.success(HadithSeedData.bundledHadiths.filter { it.bookId == bookId })
      }
    } catch (e: Exception) {
      if (cached.isNotEmpty()) {
        Result.success(cached.map { it.toDomain().copy(sectionTitleAr = resolvedTitleAr) })
      } else {
        val bundled = HadithSeedData.bundledHadiths.filter { it.bookId == bookId }
        if (bundled.isNotEmpty()) Result.success(bundled) else Result.failure(e)
      }
    }
  }

  /**
   * Searches across ALL 8 Hadith books:
   * 1. Pre-warms foundational sections from all 8 books into Room if not cached yet.
   * 2. Matches ignoring Arabic diacritics (Tashkeel) and Hamzas.
   */
  suspend fun searchHadiths(query: String): List<HadithItem> = withContext(Dispatchers.IO) {
    val clean = stripDiacritics(query.trim())
    if (clean.length < 2) return@withContext emptyList()

    val coreSections = listOf(
      Triple("bukhari", 1, resolveSectionTitleAr("bukhari", 1)),
      Triple("bukhari", 80, resolveSectionTitleAr("bukhari", 80)),
      Triple("muslim", 1, resolveSectionTitleAr("muslim", 1)),
      Triple("muslim", 48, resolveSectionTitleAr("muslim", 48)),
      Triple("abudawud", 8, resolveSectionTitleAr("abudawud", 8)),
      Triple("tirmidhi", 48, resolveSectionTitleAr("tirmidhi", 48)),
      Triple("nasai", 50, resolveSectionTitleAr("nasai", 50)),
      Triple("ibnmajah", 35, resolveSectionTitleAr("ibnmajah", 35)),
      Triple("nawawi", 1, resolveSectionTitleAr("nawawi", 1)),
      Triple("malik", 15, resolveSectionTitleAr("malik", 15)),
    )

    val fetchedAll = coroutineScope {
      coreSections.map { (bookId, sec, title) ->
        async {
          runCatching { fetchSectionHadiths(bookId, sec, title).getOrDefault(emptyList()) }
            .getOrDefault(emptyList())
        }
      }.awaitAll().flatten()
    }

    val daoHits = hadithDao.searchHadiths(query.trim()).map { entity ->
      entity.toDomain().copy(
        sectionTitleAr = resolveSectionTitleAr(entity.bookId, entity.sectionNumber, entity.sectionTitleAr),
      )
    }
    val allCandidates = (fetchedAll + daoHits + HadithSeedData.bundledHadiths)
      .distinctBy { "${it.bookId}:${it.hadithNumber}" }

    allCandidates.filter { h ->
      stripDiacritics(h.textAr).contains(clean, ignoreCase = true) ||
        stripDiacritics(h.narratorAr).contains(clean, ignoreCase = true) ||
        stripDiacritics(h.bookTitleAr).contains(clean, ignoreCase = true) ||
        stripDiacritics(h.sectionTitleAr).contains(clean, ignoreCase = true)
    }.take(120)
  }

  private fun normalizeArabicGrade(rawGrade: String, bookId: String): String {
    val trimmed = rawGrade.trim()
    if (trimmed.isEmpty()) {
      return if (bookId == "bukhari" || bookId == "muslim") "صحيح" else "مخرج في السنن"
    }
    if (containsArabic(trimmed) && !containsLatinLetters(trimmed)) return trimmed
    val lower = trimmed.lowercase()
    return when {
      lower.contains("sahih") && lower.contains("hasan") -> "حسن صحيح"
      lower.contains("sahih") -> "صحيح"
      lower.contains("hasan") -> "حسن"
      lower.contains("daif") || lower.contains("da'if") || lower.contains("weak") -> "ضعيف"
      lower.contains("mawdu") || lower.contains("fabricated") -> "موضوع"
      else -> if (bookId == "bukhari" || bookId == "muslim") "صحيح" else "مخرج"
    }
  }

  private fun containsArabic(text: String): Boolean =
    text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }

  private fun containsLatinLetters(text: String): Boolean =
    text.any { it in 'a'..'z' || it in 'A'..'Z' }

  private fun stripDiacritics(input: String): String {
    return input
      .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
      .replace('أ', 'ا')
      .replace('إ', 'ا')
      .replace('آ', 'ا')
      .replace('ة', 'ه')
      .replace('ى', 'ي')
  }

  private fun extractNarrator(text: String): String {
    val idx = text.indexOf("عن ")
    if (idx in 0..80) {
      val slice = text.substring(idx).take(55)
      val stop = slice.findAnyOf(listOf("،", "؛", ":", "أَنَّ", "قَالَ"))?.first ?: -1
      if (stop > 6) return slice.substring(0, stop).trim()
    }
    return "سند متصل"
  }

  private fun CachedHadithEntity.toDomain() = HadithItem(
    bookId = bookId,
    bookTitleAr = bookTitleAr,
    sectionNumber = sectionNumber,
    sectionTitleAr = sectionTitleAr,
    hadithNumber = hadithNumber,
    textAr = textAr,
    narratorAr = narratorAr,
    gradeAr = gradeAr,
    extractedDua = extractedDua,
  )
}
