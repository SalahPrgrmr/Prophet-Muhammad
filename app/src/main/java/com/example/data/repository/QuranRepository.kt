package com.example.data.repository

import android.content.Context
import com.example.data.local.CachedAyahEntity
import com.example.data.local.CachedTafsirEntity
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.QuranDao
import com.example.data.model.AyahItem
import com.example.data.remote.NetworkModule
import com.example.data.remote.QuranApiService
import com.example.data.seed.QuranMetaSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToLong

data class QuranSearchHit(
  val surahNumber: Int,
  val surahNameAr: String,
  val ayahNumberInSurah: Int,
  val textAr: String,
)

data class AyahTimingSegment(
  val ayahNumber: Int,
  val startMs: Long,
  val endMs: Long,
)

private data class Mp3QuranMoshafInfo(
  val reciterIdApi: Int,
  val moshafId: Int,
  val moshafName: String,
  val serverBaseUrl: String,
  val surahTotal: Int,
  val availableSurahs: Set<Int>,
)

private data class Mp3QuranReciterEntry(
  val id: Int,
  val rawName: String,
  val normalizedName: String,
  val moshafs: List<Mp3QuranMoshafInfo>,
)

class QuranRepository(
  private val context: Context,
  private val quranDao: QuranDao,
  private val api: QuranApiService = NetworkModule.quranApi,
) {
  @Volatile
  private var cachedMp3QuranReciters: List<Mp3QuranReciterEntry>? = null
  private val resolvedMoshafByReciter = ConcurrentHashMap<String, Mp3QuranMoshafInfo>()
  private val ayatTimingsCache = ConcurrentHashMap<String, List<AyahTimingSegment>>()

  fun observeSurahAyahs(surahNumber: Int): Flow<List<AyahItem>> =
    quranDao.observeSurahAyahs(surahNumber).map { list ->
      if (list.isNotEmpty()) {
        list.map { it.toDomain() }
      } else {
        QuranMetaSeedData.bundledAyahs[surahNumber].orEmpty()
      }
    }

  fun observeDownloadedAudio(): Flow<List<DownloadedAudioEntity>> =
    quranDao.observeDownloadedAudio()

  suspend fun ensureSurahLoaded(surahNumber: Int): Result<List<AyahItem>> =
    withContext(Dispatchers.IO) {
      val cached = quranDao.getSurahAyahsOnce(surahNumber)
      if (cached.isNotEmpty()) {
        return@withContext Result.success(cached.map { it.toDomain() })
      }
      // Check bundled first if offline, but still try network for full 114 surahs
      return@withContext try {
        val uthmaniResp = api.getSurah(surahNumber, "quran-uthmani")
        val simpleResp = runCatching { api.getSurah(surahNumber, "quran-simple-clean") }.getOrNull()
        val simpleByNum = simpleResp?.data?.ayahs?.associateBy { it.numberInSurah }.orEmpty()

        val entities = uthmaniResp.data.ayahs.map { dto ->
          val hasSajdah = dto.sajda == true || (dto.sajda is Map<*, *>)
          CachedAyahEntity(
            surahNumber = surahNumber,
            ayahNumberInSurah = dto.numberInSurah,
            globalNumber = dto.number,
            textUthmani = dto.text,
            textSimple = simpleByNum[dto.numberInSurah]?.text ?: stripArabicDiacritics(dto.text),
            page = dto.page,
            juz = dto.juz,
            hizbQuarter = dto.hizbQuarter,
            hasSajdah = hasSajdah,
          )
        }
        quranDao.insertAyahs(entities)
        Result.success(entities.map { it.toDomain() })
      } catch (e: Exception) {
        val bundled = QuranMetaSeedData.bundledAyahs[surahNumber]
        if (!bundled.isNullOrEmpty()) {
          Result.success(bundled)
        } else {
          Result.failure(e)
        }
      }
    }

  suspend fun getTafsirForAyah(
    editionId: String,
    surahNumber: Int,
    ayahNumberInSurah: Int,
  ): Result<String> = withContext(Dispatchers.IO) {
    val local = quranDao.getAyahTafsir(editionId, surahNumber, ayahNumberInSurah)
    if (local != null) {
      return@withContext Result.success(local.textAr)
    }
    val meta = QuranMetaSeedData.tafsirs.firstOrNull { it.id == editionId }
    return@withContext try {
      val entities = if (meta?.spa5kSlug != null) {
        val url = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@1/tafsir/${meta.spa5kSlug}/$surahNumber.json"
        val req = Request.Builder().url(url).build()
        val jsonStr = NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) error("تعذر جلب التفسير (${resp.code})")
          resp.body?.string() ?: error("استجابة فارغة")
        }
        val arr = org.json.JSONObject(jsonStr).optJSONArray("ayahs")
          ?: error("تنسيق التفسير غير متوقع")
        buildList {
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            add(
              CachedTafsirEntity(
                editionId = editionId,
                surahNumber = surahNumber,
                ayahNumberInSurah = item.optInt("ayah", i + 1),
                textAr = item.optString("text", "").trim(),
              )
            )
          }
        }
      } else {
        val cloudEdition = meta?.alQuranCloudEdition ?: editionId
        val resp = api.getSurah(surahNumber, cloudEdition)
        resp.data.ayahs.map { dto ->
          CachedTafsirEntity(
            editionId = editionId,
            surahNumber = surahNumber,
            ayahNumberInSurah = dto.numberInSurah,
            textAr = dto.text,
          )
        }
      }

      if (entities.isNotEmpty()) {
        quranDao.insertTafsirs(entities)
      }
      val target = entities.firstOrNull { it.ayahNumberInSurah == ayahNumberInSurah }?.textAr
        ?.ifBlank { null }
        ?: "التفسير غير متوفر لهذه الآية في هذه النسخة."
      Result.success(target)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun getAllTafsirsForAyah(
    surahNumber: Int,
    ayahNumberInSurah: Int,
  ): Map<String, String> = withContext(Dispatchers.IO) {
    val results = linkedMapOf<String, String>()
    QuranMetaSeedData.tafsirs.forEach { edition ->
      val text = getTafsirForAyah(edition.id, surahNumber, ayahNumberInSurah).getOrNull()
      if (!text.isNullOrBlank()) {
        results[edition.id] = text
      }
    }
    results
  }

  suspend fun searchQuran(query: String): List<QuranSearchHit> = withContext(Dispatchers.IO) {
    val cleanQuery = stripArabicDiacritics(query.trim())
    if (cleanQuery.length < 2) return@withContext emptyList()

    // Try remote search first, fall back to local Room + bundled search
    val remoteHits = runCatching {
      val resp = api.searchQuran(cleanQuery)
      resp.data?.matches?.take(40)?.map { m ->
        QuranSearchHit(
          surahNumber = m.surah.number,
          surahNameAr = m.surah.name,
          ayahNumberInSurah = m.numberInSurah,
          textAr = m.text,
        )
      }.orEmpty()
    }.getOrNull()

    if (!remoteHits.isNullOrEmpty()) return@withContext remoteHits

    val localHits = quranDao.searchCachedAyahs(cleanQuery).map { entity ->
      val surahName = QuranMetaSeedData.surahs.getOrNull(entity.surahNumber - 1)?.nameAr
        ?: "سورة ${entity.surahNumber}"
      QuranSearchHit(entity.surahNumber, surahName, entity.ayahNumberInSurah, entity.textUthmani)
    }
    if (localHits.isNotEmpty()) return@withContext localHits

    QuranMetaSeedData.bundledAyahs.values.flatten()
      .filter { it.textSimple.contains(cleanQuery) || it.textUthmani.contains(query) }
      .map { ayah ->
        val surahName = QuranMetaSeedData.surahs.getOrNull(ayah.surahNumber - 1)?.nameAr ?: ""
        QuranSearchHit(ayah.surahNumber, surahName, ayah.ayahNumberInSurah, ayah.textUthmani)
      }
  }

  fun getLocalAyahAudioFile(reciterId: String, globalAyahNumber: Int): File {
    val dir = File(context.filesDir, "quran_audio/$reciterId").apply { mkdirs() }
    return File(dir, "$globalAyahNumber.mp3")
  }

  fun getLocalSurahAudioFile(reciterId: String, surahNumber: Int): File {
    val dir = File(context.filesDir, "quran_audio/$reciterId").apply { mkdirs() }
    return File(dir, "surah_$surahNumber.mp3")
  }

  fun getFullSurahAudioUrlOrPath(reciterId: String, surahNumber: Int): String? {
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId } ?: return null
    val localFile = getLocalSurahAudioFile(reciterId, surahNumber)
    if (localFile.exists() && localFile.length() > 1024L) {
      return localFile.toURI().toString()
    }
    resolvedMoshafByReciter[reciterId]?.let { info ->
      if (info.availableSurahs.isEmpty() || surahNumber in info.availableSurahs) {
        val s3 = surahNumber.toString().padStart(3, '0')
        return "${info.serverBaseUrl.trimEnd('/')}/$s3.mp3"
      }
    }
    val slug = reciter.mp3QuranSlug ?: return null
    val s3 = surahNumber.toString().padStart(3, '0')
    return "https://cdn.mp3quran.net/audio/$slug/r1/$s3.mp3"
  }

  suspend fun resolveFullSurahAudioUrl(reciterId: String, surahNumber: Int): String? =
    withContext(Dispatchers.IO) {
      val localFile = getLocalSurahAudioFile(reciterId, surahNumber)
      if (localFile.exists() && localFile.length() > 1024L) {
        return@withContext localFile.toURI().toString()
      }
      val moshaf = resolveMp3QuranMoshaf(reciterId, surahNumber)
      if (moshaf != null && (moshaf.availableSurahs.isEmpty() || surahNumber in moshaf.availableSurahs)) {
        val s3 = surahNumber.toString().padStart(3, '0')
        return@withContext "${moshaf.serverBaseUrl.trimEnd('/')}/$s3.mp3"
      }
      getFullSurahAudioUrlOrPath(reciterId, surahNumber)
    }

  suspend fun getFullSurahAyahTimings(
    reciterId: String,
    surahNumber: Int,
    ayahs: List<AyahItem>,
  ): List<AyahTimingSegment> = withContext(Dispatchers.IO) {
    if (ayahs.isEmpty()) return@withContext emptyList()
    val cacheKey = "$reciterId:$surahNumber"
    ayatTimingsCache[cacheKey]?.let { return@withContext it }

    val moshaf = resolveMp3QuranMoshaf(reciterId, surahNumber) ?: return@withContext emptyList()
    val candidateReadIds = listOf(moshaf.moshafId, moshaf.reciterIdApi).distinct()

    for (readId in candidateReadIds) {
      val parsed = fetchAyatTimingFromApi(surahNumber, readId, ayahs.size)
      if (parsed.isNotEmpty()) {
        ayatTimingsCache[cacheKey] = parsed
        return@withContext parsed
      }
    }
    emptyList()
  }

  fun estimateAyahTimings(
    surahNumber: Int,
    ayahs: List<AyahItem>,
    totalDurationMs: Long,
  ): List<AyahTimingSegment> {
    if (ayahs.isEmpty() || totalDurationMs <= 0L) return emptyList()
    val introOffsetMs = when (surahNumber) {
      1 -> 0L
      9 -> (totalDurationMs * 0.04).toLong().coerceIn(0L, 1200L)
      else -> if (totalDurationMs > 18_000L) {
        3200L
      } else {
        (totalDurationMs * 0.14).toLong().coerceIn(0L, 2600L)
      }
    }.coerceAtMost((totalDurationMs / 3L).coerceAtLeast(0L))

    val weights = ayahs.map { computePhoneticWeight(it.textUthmani) }
    val totalWeight = weights.sum().coerceAtLeast(1.0)
    val availableMs = (totalDurationMs - introOffsetMs).coerceAtLeast(ayahs.size * 300L)

    var cursorMs = 0L
    return ayahs.mapIndexed { idx, ayah ->
      val segmentMs = ((weights[idx] / totalWeight) * availableMs).roundToLong().coerceAtLeast(250L)
      val start = cursorMs
      val end = if (idx == ayahs.lastIndex) {
        totalDurationMs
      } else if (idx == 0) {
        (introOffsetMs + segmentMs).coerceAtMost(totalDurationMs)
      } else {
        (start + segmentMs).coerceAtMost(totalDurationMs)
      }
      cursorMs = end
      AyahTimingSegment(
        ayahNumber = ayah.ayahNumberInSurah,
        startMs = start,
        endMs = end.coerceAtLeast(start + 100L),
      )
    }
  }

  private fun computePhoneticWeight(uthmaniText: String): Double {
    var score = 4.0 // natural end-of-ayah breath pause weight
    uthmaniText.forEach { ch ->
      when {
        ch in '\u0621'..'\u064A' -> score += 1.0
        ch == '\u0653' || ch == '\u0670' || ch == '\u0622' -> score += 0.85 // madd / elongated alif
        ch == '\u0651' -> score += 0.45 // shaddah
        ch in '\u06D6'..'\u06DC' -> score += 2.0 // waqf pause sign
      }
    }
    return score.coerceAtLeast(6.0)
  }

  private fun fetchAyatTimingFromApi(
    surahNumber: Int,
    readId: Int,
    expectedAyahCount: Int,
  ): List<AyahTimingSegment> {
    return runCatching {
      val url = "https://www.mp3quran.net/api/v3/ayat_timing?surah=$surahNumber&read=$readId"
      val req = Request.Builder().url(url).build()
      val bodyStr = NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@runCatching emptyList()
        resp.body?.string().orEmpty()
      }.trim()
      if (bodyStr.isEmpty()) return@runCatching emptyList()

      val arr = when {
        bodyStr.startsWith("[") -> JSONArray(bodyStr)
        bodyStr.startsWith("{") -> {
          val obj = JSONObject(bodyStr)
          obj.optJSONArray("ayat_timing")
            ?: obj.optJSONArray("data")
            ?: obj.optJSONArray("ayahs")
            ?: return@runCatching emptyList()
        }
        else -> return@runCatching emptyList()
      }

      val rawSegments = buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val ayahNum = obj.optInt("ayah", -1)
          val startMs = obj.optLong("start_time", -1L)
          val endMs = obj.optLong("end_time", -1L)
          if (ayahNum >= 0 && startMs >= 0L && endMs > startMs) {
            add(AyahTimingSegment(ayahNum, startMs, endMs))
          }
        }
      }.sortedBy { it.startMs }

      if (rawSegments.isEmpty()) return@runCatching emptyList()

      // Normalize ayah == 0 (Isti'adha/Basmalah segment before Ayah 1) into Ayah 1's start window
      val basmalahIntro = rawSegments.firstOrNull { it.ayahNumber == 0 }
      val positiveSegments = rawSegments.filter { it.ayahNumber >= 1 }.toMutableList()
      if (positiveSegments.size < (expectedAyahCount * 0.5).toInt().coerceAtLeast(1)) {
        return@runCatching emptyList()
      }
      if (basmalahIntro != null && positiveSegments.isNotEmpty() && positiveSegments[0].ayahNumber == 1) {
        positiveSegments[0] = positiveSegments[0].copy(
          startMs = minOf(basmalahIntro.startMs, positiveSegments[0].startMs),
        )
      }
      positiveSegments
    }.getOrDefault(emptyList())
  }

  private fun resolveMp3QuranMoshaf(reciterId: String, surahNumber: Int): Mp3QuranMoshafInfo? {
    resolvedMoshafByReciter[reciterId]?.let { existing ->
      if (existing.availableSurahs.isEmpty() || surahNumber in existing.availableSurahs) {
        return existing
      }
    }
    val reciterMeta = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId } ?: return null
    val allEntries = loadMp3QuranReciters()
    if (allEntries.isEmpty()) return null

    val aliases = reciterSearchAliases(reciterId, reciterMeta.nameAr)
      .map { normalizeArabicForMatching(it) }
      .filter { it.isNotBlank() }

    val wantMujawwad = reciterMeta.styleAr.contains("مجود") || reciterId.contains("mujawwad")
    var bestEntry: Mp3QuranReciterEntry? = null
    var bestScore = -1

    for (entry in allEntries) {
      var score = 0
      for (alias in aliases) {
        if (entry.normalizedName == alias) {
          score = maxOf(score, 100)
        } else if (entry.normalizedName.contains(alias) || alias.contains(entry.normalizedName)) {
          score = maxOf(score, 85)
        } else {
          val aliasTokens = alias.split(" ").filter { it.length >= 3 }
          if (aliasTokens.isNotEmpty() && aliasTokens.all { entry.normalizedName.contains(it) }) {
            score = maxOf(score, 75)
          }
        }
      }
      if (score > bestScore && entry.moshafs.isNotEmpty()) {
        bestScore = score
        bestEntry = entry
      }
    }

    if (bestScore < 70 || bestEntry == null) return null

    val chosenMoshaf = bestEntry.moshafs
      .filter { it.serverBaseUrl.isNotBlank() }
      .sortedWith(
        compareByDescending<Mp3QuranMoshafInfo> {
          if (it.availableSurahs.isEmpty() || surahNumber in it.availableSurahs) 1 else 0
        }.thenByDescending {
          val isMuj = it.moshafName.contains("مجود")
          if (wantMujawwad) {
            if (isMuj) 2 else 0
          } else {
            val isHafsMurattal = it.moshafName.contains("حفص") && it.moshafName.contains("مرتل")
            when {
              isHafsMurattal -> 3
              it.moshafName.contains("حفص") && !isMuj -> 2
              !isMuj -> 1
              else -> 0
            }
          }
        }.thenByDescending { it.surahTotal }
      )
      .firstOrNull() ?: return null

    resolvedMoshafByReciter[reciterId] = chosenMoshaf
    return chosenMoshaf
  }

  private fun loadMp3QuranReciters(): List<Mp3QuranReciterEntry> {
    cachedMp3QuranReciters?.let { if (it.isNotEmpty()) return it }
    val loaded = runCatching {
      val req = Request.Builder()
        .url("https://www.mp3quran.net/api/v3/reciters?language=ar")
        .build()
      val jsonStr = NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@runCatching emptyList()
        resp.body?.string().orEmpty()
      }
      if (jsonStr.isBlank()) return@runCatching emptyList()
      val arr = JSONObject(jsonStr).optJSONArray("reciters") ?: return@runCatching emptyList()
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val recId = obj.optInt("id", -1)
          val name = obj.optString("name", "").trim()
          if (recId <= 0 || name.isBlank()) continue
          val moshafArr = obj.optJSONArray("moshaf") ?: continue
          val moshafs = buildList {
            for (j in 0 until moshafArr.length()) {
              val mObj = moshafArr.optJSONObject(j) ?: continue
              val mId = mObj.optInt("id", recId)
              val mName = mObj.optString("name", "")
              val server = mObj.optString("server", "").trim()
              val surahTotal = mObj.optInt("surah_total", 0)
              val surahListStr = mObj.optString("surah_list", "")
              val surahSet = surahListStr.split(',')
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet()
              if (server.startsWith("http")) {
                add(Mp3QuranMoshafInfo(recId, mId, mName, server, surahTotal, surahSet))
              }
            }
          }
          if (moshafs.isNotEmpty()) {
            add(Mp3QuranReciterEntry(recId, name, normalizeArabicForMatching(name), moshafs))
          }
        }
      }
    }.getOrDefault(emptyList())
    if (loaded.isNotEmpty()) {
      cachedMp3QuranReciters = loaded
    }
    return loaded
  }

  private fun reciterSearchAliases(reciterId: String, nameAr: String): List<String> = when (reciterId) {
    "ar.alafasy" -> listOf("مشاري العفاسي", nameAr)
    "fares_abbad" -> listOf("فارس عباد", nameAr)
    "saad_ghamdi" -> listOf("سعد الغامدي", nameAr)
    "khalid_jaleel" -> listOf("خالد الجليل", nameAr)
    "yasser_dosari" -> listOf("ياسر الدوسري", nameAr)
    "nasser_qatami" -> listOf("ناصر القطامي", nameAr)
    "idrees_abkar" -> listOf("إدريس أبكر", "ادريس ابكر", nameAr)
    "muhammad_ayyoub" -> listOf("محمد أيوب", "محمد ايوب", nameAr)
    "shatri" -> listOf("أبو بكر الشاطري", "شيخ أبو بكر الشاطري", nameAr)
    "hani_rifai" -> listOf("هاني الرفاعي", nameAr)
    "ali_jaber" -> listOf("علي جابر", "علي بن عبد الله جابر", nameAr)
    "basfar" -> listOf("عبد الله بصفر", "عبدالله بصفر", nameAr)
    "khalid_ghamdi" -> listOf("خالد الغامدي", nameAr)
    "ar.mahermuaiqly" -> listOf("ماهر المعيقلي", nameAr)
    "ar.abdurrahmaansudais" -> listOf("عبد الرحمن السديس", "عبدالرحمن السديس", nameAr)
    "ar.saoodshuraym" -> listOf("سعود الشريم", nameAr)
    "ar.husary" -> listOf("محمود خليل الحصري", nameAr)
    "ar.minshawi", "minshawi_mujawwad" -> listOf("محمد صديق المنشاوي", nameAr)
    "ar.abdulbasitmurattal", "abdulbasit_mujawwad" -> listOf("عبد الباسط عبد الصمد", "عبدالباسط عبدالصمد", nameAr)
    "ar.ahmedajamy" -> listOf("أحمد بن علي العجمي", "أحمد العجمي", nameAr)
    "ar.hudhaify" -> listOf("علي الحذيفي", "علي بن عبد الرحمن الحذيفي", nameAr)
    "ar.muhammadjibreel" -> listOf("محمد جبريل", nameAr)
    else -> listOf(nameAr)
  }

  private fun normalizeArabicForMatching(text: String): String {
    return stripArabicDiacritics(text)
      .replace("عبد ", "عبد")
      .replace("ابو ", "ابو")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  fun getAyahAudioUrlOrPath(
    reciterId: String,
    surahNumber: Int,
    ayahNumberInSurah: Int,
    globalAyahNumber: Int,
  ): String {
    val localFile = getLocalAyahAudioFile(reciterId, globalAyahNumber)
    if (localFile.exists() && localFile.length() > 512L) {
      return localFile.toURI().toString()
    }
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId }
    if (reciter?.everyAyahFolder != null) {
      val s3 = surahNumber.toString().padStart(3, '0')
      val a3 = ayahNumberInSurah.toString().padStart(3, '0')
      return "https://everyayah.com/data/${reciter.everyAyahFolder}/$s3$a3.mp3"
    }
    val netId = reciter?.islamicNetworkId
    if (netId != null) {
      val bitrate = reciter.bitrate
      return "https://cdn.islamic.network/quran/audio/$bitrate/$netId/$globalAyahNumber.mp3"
    }
    return getFullSurahAudioUrlOrPath(reciterId, surahNumber)
      ?: "https://everyayah.com/data/Alafasy_128kbps/001001.mp3"
  }

  fun getFallbackAyahAudioUrl(
    reciterId: String,
    surahNumber: Int,
    ayahNumberInSurah: Int,
    globalAyahNumber: Int,
  ): String? {
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId } ?: return null
    val netId = reciter.islamicNetworkId
    if (netId != null) {
      return "https://cdn.islamic.network/quran/audio/${reciter.bitrate}/$netId/$globalAyahNumber.mp3"
    }
    return getFullSurahAudioUrlOrPath(reciterId, surahNumber)
  }

  suspend fun downloadSurahAudio(
    surahNumber: Int,
    reciterId: String,
    onProgress: (Float) -> Unit,
  ): Result<DownloadedAudioEntity> = withContext(Dispatchers.IO) {
    val ayahsResult = ensureSurahLoaded(surahNumber)
    val ayahs = ayahsResult.getOrElse { return@withContext Result.failure(it) }
    val surahMeta = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1)
      ?: return@withContext Result.failure(IllegalArgumentException("سورة غير صالحة"))
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId }
    val reciterName = reciter?.nameAr ?: reciterId

    var totalBytes = 0L
    try {
      if (reciter?.isFullSurahOnly == true) {
        val outFile = getLocalSurahAudioFile(reciterId, surahNumber)
        val url = resolveFullSurahAudioUrl(reciterId, surahNumber) ?: error("لا يوجد رابط")
        if (!outFile.exists() || outFile.length() < 1024L) {
          onProgress(0.25f)
          if (!downloadFile(url, outFile)) error("فشل تحميل السورة")
        }
        totalBytes = outFile.length()
        onProgress(1f)
      } else {
        ayahs.forEachIndexed { idx, ayah ->
          val outFile = getLocalAyahAudioFile(reciterId, ayah.globalNumber)
          if (!outFile.exists() || outFile.length() < 512L) {
            val primaryUrl = getAyahAudioUrlOrPath(reciterId, surahNumber, ayah.ayahNumberInSurah, ayah.globalNumber)
            val fallbackUrl = getFallbackAyahAudioUrl(reciterId, surahNumber, ayah.ayahNumberInSurah, ayah.globalNumber)
            val downloaded = downloadFile(primaryUrl, outFile) ||
              (fallbackUrl != null && downloadFile(fallbackUrl, outFile))
            if (!downloaded) error("فشل تحميل الآية ${ayah.ayahNumberInSurah}")
          }
          totalBytes += outFile.length()
          onProgress((idx + 1).toFloat() / ayahs.size.toFloat())
        }
      }

      val record = DownloadedAudioEntity(
        surahNumber = surahNumber,
        reciterId = reciterId,
        reciterNameAr = reciterName,
        surahNameAr = surahMeta.nameAr,
        totalBytes = totalBytes,
        ayahCount = ayahs.size,
      )
      quranDao.insertDownloadedAudio(record)
      Result.success(record)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun downloadFile(url: String, outFile: File): Boolean {
    return runCatching {
      val req = Request.Builder().url(url).build()
      NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return false
        val body = resp.body ?: return false
        FileOutputStream(outFile).use { fos ->
          body.byteStream().copyTo(fos)
        }
        outFile.length() > 512L
      }
    }.getOrDefault(false)
  }

  suspend fun deleteDownloadedSurah(surahNumber: Int, reciterId: String) = withContext(Dispatchers.IO) {
    val ayahs = quranDao.getSurahAyahsOnce(surahNumber)
    ayahs.forEach { ayah ->
      val file = getLocalAyahAudioFile(reciterId, ayah.globalNumber)
      if (file.exists()) file.delete()
    }
    quranDao.deleteDownloadedAudio(surahNumber, reciterId)
  }

  private fun CachedAyahEntity.toDomain() = AyahItem(
    surahNumber = surahNumber,
    ayahNumberInSurah = ayahNumberInSurah,
    globalNumber = globalNumber,
    textUthmani = textUthmani,
    textSimple = textSimple,
    page = page,
    juz = juz,
    hizbQuarter = hizbQuarter,
    hasSajdah = hasSajdah,
  )

  companion object {
    private val tashkeelRegex = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    fun stripArabicDiacritics(input: String): String =
      input.replace(tashkeelRegex, "")
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ٱ', 'ا')
  }
}
