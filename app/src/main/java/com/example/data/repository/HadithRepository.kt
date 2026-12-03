package com.example.data.repository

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

class HadithRepository(private val hadithDao: HadithDao) {

  private val ttlMillis = 7L * 24L * 60L * 60L * 1000L // 7-day cache TTL

  fun observeBookHadiths(bookId: String): Flow<List<HadithItem>> =
    hadithDao.observeBookHadiths(bookId).map { list ->
      if (list.isNotEmpty()) {
        list.map { it.toDomain() }
      } else {
        HadithSeedData.bundledHadiths.filter { it.bookId == bookId }
      }
    }

  suspend fun fetchBookSections(bookId: String): Result<List<HadithSectionMeta>> =
    withContext(Dispatchers.IO) {
      val book = HadithSeedData.books.firstOrNull { it.id == bookId }
        ?: return@withContext Result.failure(IllegalArgumentException("كتاب غير معروف"))

      if (book.id == "nawawi") {
        return@withContext Result.success(listOf(HadithSectionMeta(1, "الأربعون النووية")))
      }

      return@withContext try {
        val infoUrl = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/info.json"
        val req = Request.Builder().url(infoUrl).build()
        val jsonStr = NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) error("فشل جلب فهرس الأبواب")
          resp.body?.string() ?: error("استجابة فارغة")
        }
        val root = JSONObject(jsonStr)
        val bookKey = book.editionKey.removePrefix("ara-")
        val sectionsObj = root.optJSONObject(bookKey)?.optJSONObject("metadata")?.optJSONObject("sections")
        val list = mutableListOf<HadithSectionMeta>()
        if (sectionsObj != null) {
          val keys = sectionsObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            val secNum = k.toIntOrNull() ?: continue
            val secName = sectionsObj.optString(k).trim()
            if (secNum > 0 && secName.isNotEmpty()) {
              list.add(HadithSectionMeta(secNum, translateSectionHint(secNum, secName)))
            }
          }
        }
        val sorted = list.sortedBy { it.number }
        if (sorted.isNotEmpty()) {
          Result.success(sorted)
        } else {
          Result.success((1..book.sectionCount).map { HadithSectionMeta(it, "الباب رقم $it") })
        }
      } catch (e: Exception) {
        val fallback = (1..book.sectionCount.coerceAtMost(20)).map {
          HadithSectionMeta(it, "الباب رقم $it")
        }
        Result.success(fallback)
      }
    }

  suspend fun fetchSectionHadiths(
    bookId: String,
    sectionNumber: Int,
    sectionTitle: String,
  ): Result<List<HadithItem>> = withContext(Dispatchers.IO) {
    val book = HadithSeedData.books.firstOrNull { it.id == bookId }
      ?: return@withContext Result.failure(IllegalArgumentException("كتاب غير معروف"))

    val cached = hadithDao.getSectionHadithsOnce(bookId, sectionNumber)
    val now = System.currentTimeMillis()
    if (cached.isNotEmpty() && (now - cached.first().fetchedAt) < ttlMillis) {
      return@withContext Result.success(cached.map { it.toDomain() })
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
          val gradeText = buildString {
            if (gradesArr != null && gradesArr.length() > 0) {
              val g = gradesArr.optJSONObject(0)
              val gradeVal = g?.optString("grade").orEmpty()
              val nameVal = g?.optString("name").orEmpty()
              if (gradeVal.isNotEmpty()) append(gradeVal)
              if (nameVal.isNotEmpty()) append(" ($nameVal)")
            }
          }.ifEmpty { if (bookId == "bukhari" || bookId == "muslim") "صحيح" else "مخرج" }

          parsed.add(
            CachedHadithEntity(
              bookId = bookId,
              bookTitleAr = book.titleAr,
              sectionNumber = sectionNumber,
              sectionTitleAr = sectionTitle,
              hadithNumber = num,
              textAr = text,
              narratorAr = extractNarrator(text),
              gradeAr = gradeText,
              extractedDua = HadithSeedData.extractPropheticDua(text),
              fetchedAt = now,
            )
          )
        }
      }
      if (parsed.isNotEmpty()) {
        hadithDao.insertHadiths(parsed)
        Result.success(parsed.map { it.toDomain() })
      } else if (cached.isNotEmpty()) {
        Result.success(cached.map { it.toDomain() })
      } else {
        Result.success(HadithSeedData.bundledHadiths.filter { it.bookId == bookId })
      }
    } catch (e: Exception) {
      if (cached.isNotEmpty()) {
        Result.success(cached.map { it.toDomain() })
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
      Triple("bukhari", 1, "بدء الوحي والإيمان"),
      Triple("bukhari", 80, "كتاب الدعوات"),
      Triple("muslim", 1, "كتاب الإيمان"),
      Triple("muslim", 48, "كتاب الذكر والدعاء"),
      Triple("abudawud", 8, "كتاب الوتر والدعاء"),
      Triple("tirmidhi", 48, "كتاب الدعوات"),
      Triple("nasai", 49, "كتاب الاستعاذة"),
      Triple("ibnmajah", 34, "كتاب الدعاء"),
      Triple("nawawi", 1, "الأربعون النووية"),
      Triple("malik", 15, "كتاب القرآن والدعاء"),
    )

    val fetchedAll = coroutineScope {
      coreSections.map { (bookId, sec, title) ->
        async {
          runCatching { fetchSectionHadiths(bookId, sec, title).getOrDefault(emptyList()) }
            .getOrDefault(emptyList())
        }
      }.awaitAll().flatten()
    }

    val daoHits = hadithDao.searchHadiths(query.trim()).map { it.toDomain() }
    val allCandidates = (fetchedAll + daoHits + HadithSeedData.bundledHadiths)
      .distinctBy { "${it.bookId}:${it.hadithNumber}" }

    allCandidates.filter { h ->
      stripDiacritics(h.textAr).contains(clean, ignoreCase = true) ||
        stripDiacritics(h.narratorAr).contains(clean, ignoreCase = true) ||
        stripDiacritics(h.bookTitleAr).contains(clean, ignoreCase = true) ||
        stripDiacritics(h.sectionTitleAr).contains(clean, ignoreCase = true)
    }.take(120)
  }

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

  private fun translateSectionHint(num: Int, englishOrRaw: String): String {
    return "باب $num: $englishOrRaw"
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
