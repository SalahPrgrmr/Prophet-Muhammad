package com.example.data.repository

import android.content.Context
import com.example.data.local.CachedSurahBenefitEntity
import com.example.data.local.SurahBenefitDao
import com.example.data.model.AsbabNuzulEntry
import com.example.data.model.SurahBenefitBadgeMeta
import com.example.data.model.SurahBenefitsBundle
import com.example.data.model.SurahBenefitsUiData
import com.example.data.remote.NetworkModule
import com.example.data.seed.QuranMetaSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class SurahBenefitsCoverageStats(
  val totalSurahs: Int,
  val mvpCompleteSurahs: Int,
  val surahsWithStories: Int,
  val surahsWithHadithVirtues: Int,
  val pendingSurahs: Int,
)

class SurahBenefitsRepository(
  private val context: Context,
  private val dao: SurahBenefitDao,
) {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  private val cacheTtlMs = 14L * 24L * 60L * 60L * 1000L
  private val assetCache = ConcurrentHashMap<Int, SurahBenefitsBundle>()
  private val missingAssetSurahs = ConcurrentHashMap.newKeySet<Int>()

  fun loadLocalAssetBundle(surahNumber: Int): SurahBenefitsBundle? {
    assetCache[surahNumber]?.let { return it }
    if (missingAssetSurahs.contains(surahNumber)) {
      return null
    }
    val fileName = "data/surah_benefits/surah_%03d.json".format(surahNumber)
    val parsed = try {
      context.assets.open(fileName).bufferedReader().use { reader ->
        json.decodeFromString<SurahBenefitsBundle>(reader.readText())
      }
    } catch (_: Exception) {
      null
    }
    if (parsed != null) {
      assetCache[surahNumber] = parsed
    } else {
      missingAssetSurahs.add(surahNumber)
    }
    return parsed
  }

  fun getBadgeMeta(surahNumber: Int): SurahBenefitBadgeMeta {
    val bundle = loadLocalAssetBundle(surahNumber)
    return SurahBenefitBadgeMeta(
      surahNumber = surahNumber,
      isComplete = bundle?.is_complete == true,
      storyCount = bundle?.stories?.size ?: 0,
      benefitCount = bundle?.benefits?.size ?: 0,
    )
  }

  fun observeSurahBenefits(surahNumber: Int): Flow<SurahBenefitsUiData> {
    val meta = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1)
    val local = loadLocalAssetBundle(surahNumber)
    return dao.observeBySurah(surahNumber).map { cached ->
      mergeData(
        surahNumber = surahNumber,
        surahNameAr = local?.surah_name ?: meta?.nameAr ?: "سورة $surahNumber",
        defaultRevelation = local?.revelation_place ?: meta?.revelationType ?: "مكية",
        ayahCount = meta?.ayahCount ?: 0,
        local = local,
        cached = cached,
      )
    }
  }

  suspend fun fetchAndCacheRemoteData(
    surahNumber: Int,
    forceRefresh: Boolean = false,
  ): Result<SurahBenefitsUiData> = withContext(Dispatchers.IO) {
    val existing = dao.getBySurahOnce(surahNumber)
    val now = System.currentTimeMillis()
    val local = loadLocalAssetBundle(surahNumber)
    val meta = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1)

    if (!forceRefresh && existing != null && (now - existing.fetchedAt) < cacheTtlMs) {
      return@withContext Result.success(
        mergeData(
          surahNumber = surahNumber,
          surahNameAr = local?.surah_name ?: meta?.nameAr ?: "سورة $surahNumber",
          defaultRevelation = local?.revelation_place ?: meta?.revelationType ?: "مكية",
          ayahCount = meta?.ayahCount ?: 0,
          local = local,
          cached = existing,
        ),
      )
    }

    coroutineScope {
      val nuzulDeferred = async { fetchAsbabAlNuzulFromDataset(surahNumber) }
      val infoDeferred = async { fetchSurahInfoFromQuranpedia(surahNumber) }

      val remoteNuzul = nuzulDeferred.await()
      val remoteInfo = infoDeferred.await()

      if (remoteNuzul == null && remoteInfo == null) {
        return@coroutineScope Result.failure(
          IllegalStateException("تعذر الوصول لمصادر الشبكة حالياً، يتم عرض البيانات المحفوظة محلياً."),
        )
      }

      val nuzulList = remoteNuzul ?: existing?.let { parseAsbabJson(it.asbabAlNuzulJson) }.orEmpty()
      val entity = CachedSurahBenefitEntity(
        surahNumber = surahNumber,
        revelationPlaceAr = remoteInfo?.first?.ifBlank { existing?.revelationPlaceAr.orEmpty() }
          ?: existing?.revelationPlaceAr.orEmpty(),
        revelationDetailsAr = existing?.revelationDetailsAr.orEmpty(),
        surahIntroAr = remoteInfo?.second?.ifBlank { existing?.surahIntroAr.orEmpty() }
          ?: existing?.surahIntroAr.orEmpty(),
        asbabAlNuzulJson = json.encodeToString(nuzulList),
        fetchedAt = now,
      )
      dao.upsert(entity)

      Result.success(
        mergeData(
          surahNumber = surahNumber,
          surahNameAr = local?.surah_name ?: meta?.nameAr ?: "سورة $surahNumber",
          defaultRevelation = local?.revelation_place ?: meta?.revelationType ?: "مكية",
          ayahCount = meta?.ayahCount ?: 0,
          local = local,
          cached = entity,
        ),
      )
    }
  }

  private fun mergeData(
    surahNumber: Int,
    surahNameAr: String,
    defaultRevelation: String,
    ayahCount: Int,
    local: SurahBenefitsBundle?,
    cached: CachedSurahBenefitEntity?,
  ): SurahBenefitsUiData {
    val cachedAsbab = cached?.let { parseAsbabJson(it.asbabAlNuzulJson) }.orEmpty()
    val localAsbab = local?.asbab_al_nuzul.orEmpty()

    // Merge local curated Asbab al-Nuzul + fetched dataset entries without duplicates
    val mergedAsbab = buildList {
      val seen = mutableSetOf<String>()
      (localAsbab + cachedAsbab).forEach { entry ->
        val norm = entry.reason.replace(Regex("\\s+"), " ").trim()
        if (norm.isNotEmpty() && seen.add(norm)) {
          add(entry)
        }
      }
    }

    val revPlace = local?.revelation_place?.takeIf { it.isNotBlank() }
      ?: cached?.revelationPlaceAr?.takeIf { it.isNotBlank() }
      ?: defaultRevelation

    val revDetails = local?.revelation_details?.takeIf { it.isNotBlank() }
      ?: cached?.revelationDetailsAr?.takeIf { it.isNotBlank() }
      ?: if (revPlace.contains("مكية")) {
        "سورة $revPlace نزلت قبل الهجرة النبوية الشريفة، وعدد آياتها $ayahCount آية."
      } else {
        "سورة $revPlace نزلت بعد الهجرة النبوية الشريفة، وعدد آياتها $ayahCount آية."
      }

    return SurahBenefitsUiData(
      surahNumber = surahNumber,
      surahNameAr = surahNameAr,
      revelationPlace = revPlace,
      revelationDetails = revDetails,
      surahIntroAr = cached?.surahIntroAr.orEmpty(),
      ayahCount = ayahCount,
      isComplete = local?.is_complete == true,
      hadithVirtuesNote = local?.hadith_virtues_note.orEmpty(),
      benefits = local?.benefits.orEmpty(),
      stories = local?.stories?.sortedBy { it.order }.orEmpty(),
      storiesNote = local?.stories_note.orEmpty(),
      asbabAlNuzul = mergedAsbab,
      isCachedLocally = cached != null,
    )
  }

  private fun parseAsbabJson(raw: String): List<AsbabNuzulEntry> {
    if (raw.isBlank()) return emptyList()
    return runCatching { json.decodeFromString<List<AsbabNuzulEntry>>(raw) }.getOrDefault(emptyList())
  }

  private fun fetchAsbabAlNuzulFromDataset(surahNumber: Int): List<AsbabNuzulEntry>? {
    return try {
      val padded = "%03d".format(surahNumber)
      val url = "https://raw.githubusercontent.com/mostafaahmed97/asbab-al-nuzul-dataset/main/data/structured/json/$padded.json"
      val req = Request.Builder().url(url).build()
      val body = NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) resp.body?.string() else null
      } ?: return null

      val arr = JSONArray(body)
      val list = mutableListOf<AsbabNuzulEntry>()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val ayahsArr = obj.optJSONArray("ayahs")
        val ayahs = buildList {
          if (ayahsArr != null) {
            for (j in 0 until ayahsArr.length()) {
              val n = ayahsArr.optInt(j, -1)
              if (n > 0) add(n)
            }
          }
        }
        val occasionsArr = obj.optJSONArray("occasions")
        if (occasionsArr != null) {
          for (k in 0 until occasionsArr.length()) {
            val text = cleanText(occasionsArr.optString(k))
            if (text.isNotBlank() && containsArabic(text)) {
              list.add(
                AsbabNuzulEntry(
                  ayahs = ayahs,
                  reason = text,
                  source = "صحيح أسباب النزول — إبراهيم محمد العلي (asbab-al-nuzul-dataset)",
                ),
              )
            }
          }
        }
      }
      list
    } catch (_: Exception) {
      null
    }
  }

  private fun fetchSurahInfoFromQuranpedia(surahNumber: Int): Pair<String, String>? {
    return try {
      val url = "https://api.quranpedia.net/v1/surah/information/$surahNumber"
      val req = Request.Builder().url(url).build()
      val body = NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) resp.body?.string() else null
      } ?: return null

      val root = JSONObject(body)
      val dataObj = root.optJSONObject("data") ?: root
      val revRaw = dataObj.optString("revelation_type", "").trim().lowercase()
      val revAr = when {
        revRaw.contains("meccan") || revRaw.contains("makk") || revRaw.contains("مك") -> "مكية"
        revRaw.contains("medinan") || revRaw.contains("mad") || revRaw.contains("مدن") -> "مدنية"
        else -> ""
      }
      val introObj = dataObj.optJSONObject("introduction")
      val introRaw = introObj?.optString("value").orEmpty().ifBlank {
        dataObj.optString("description", "")
      }
      val cleanedIntro = cleanText(introRaw)
      val introAr = if (containsArabic(cleanedIntro)) cleanedIntro else ""
      if (revAr.isBlank() && introAr.isBlank()) null else revAr to introAr
    } catch (_: Exception) {
      null
    }
  }

  fun computeCoverageStats(): SurahBenefitsCoverageStats {
    var mvpComplete = 0
    var withStories = 0
    var withHadithVirtues = 0
    for (s in 1..114) {
      val b = loadLocalAssetBundle(s)
      if (b?.is_complete == true) {
        mvpComplete++
        if (b.stories.isNotEmpty()) withStories++
        if (b.benefits.any {
            it.source.contains("البخاري") ||
              it.source.contains("مسلم") ||
              it.source.contains("الترمذي") ||
              it.source.contains("أبي داود") ||
              it.source.contains("النسائي") ||
              it.source.contains("أحمد")
          }
        ) {
          withHadithVirtues++
        }
      }
    }
    return SurahBenefitsCoverageStats(
      totalSurahs = 114,
      mvpCompleteSurahs = mvpComplete,
      surahsWithStories = withStories,
      surahsWithHadithVirtues = withHadithVirtues,
      pendingSurahs = 114 - mvpComplete,
    )
  }

  private fun cleanText(raw: String): String {
    return raw
      .replace(Regex("<[^>]*>"), " ")
      .replace("&nbsp;", " ")
      .replace("&quot;", "\"")
      .replace("&amp;", "&")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  private fun containsArabic(s: String): Boolean = s.any { it in '\u0600'..'\u06FF' }
}
