package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.example.data.local.CachedAyahEntity
import com.example.data.local.CachedTafsirEntity
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.QuranDao
import com.example.data.model.AyahItem
import com.example.data.remote.NetworkModule
import com.example.data.remote.QuranApiService
import com.example.data.seed.QuranMetaSeedData
import com.example.util.ArabicTextFormatter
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

data class OfflinePlaybackResolution(
  val reciterId: String,
  val isLocalPlayback: Boolean,
  val isFullSurahLocal: Boolean,
  val localFullSurahFile: File? = null,
  val isOfflineFallback: Boolean = false,
  val errorMessage: String? = null,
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

  fun isDeviceOnline(): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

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
      return@withContext try {
        val uthmaniResp = api.getSurah(surahNumber, "quran-uthmani")
        val simpleResp = runCatching { api.getSurah(surahNumber, "quran-simple-clean") }.getOrNull()
        val simpleByNum = simpleResp?.data?.ayahs?.associateBy { it.numberInSurah }.orEmpty()

        val entities = uthmaniResp.data.ayahs.map { dto ->
          val hasSajdah = dto.sajda == true || (dto.sajda is Map<*, *>)
          val cleanUthmani = ArabicTextFormatter.stripLeadingBasmalahFromAyah1(
            surahNumber = surahNumber,
            ayahNumberInSurah = dto.numberInSurah,
            rawText = dto.text,
          )
          val rawSimple = simpleByNum[dto.numberInSurah]?.text ?: stripArabicDiacritics(cleanUthmani)
          val cleanSimple = ArabicTextFormatter.stripLeadingBasmalahFromAyah1(
            surahNumber = surahNumber,
            ayahNumberInSurah = dto.numberInSurah,
            rawText = rawSimple,
          )
          CachedAyahEntity(
            surahNumber = surahNumber,
            ayahNumberInSurah = dto.numberInSurah,
            globalNumber = dto.number,
            textUthmani = cleanUthmani,
            textSimple = cleanSimple,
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
        val arr = JSONObject(jsonStr).optJSONArray("ayahs")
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

  fun reciterFolderName(reciterId: String): String = when (reciterId) {
    "ar.alafasy" -> "Mishary_Alafasy"
    "fares_abbad" -> "Fares_Abbad"
    "saad_ghamdi" -> "Saad_AlGhamdi"
    "khalid_jaleel" -> "Khalid_AlJaleel"
    "yasser_dosari" -> "Yasser_AlDosari"
    "nasser_qatami" -> "Nasser_AlQatami"
    "idrees_abkar" -> "Idrees_Abkar"
    "muhammad_ayyoub" -> "Muhammad_Ayyoub"
    "shatri" -> "AbuBakr_AlShatri"
    "hani_rifai" -> "Hani_AlRifai"
    "ali_jaber" -> "Ali_Jaber"
    "basfar" -> "Abdullah_Basfar"
    "khalid_ghamdi" -> "Khalid_AlGhamdi"
    "ar.mahermuaiqly" -> "Maher_AlMuaiqly"
    "ar.abdurrahmaansudais" -> "Abdurrahman_AsSudais"
    "ar.saoodshuraym" -> "Saud_AlShuraim"
    "ar.husary" -> "Mahmoud_AlHusary"
    "ar.minshawi" -> "AlMinshawi_Murattal"
    "minshawi_mujawwad" -> "AlMinshawi_Mujawwad"
    "ar.abdulbasitmurattal" -> "AbdulBasit_Murattal"
    "abdulbasit_mujawwad" -> "AbdulBasit_Mujawwad"
    "ar.ahmedajamy" -> "Ahmed_AlAjamy"
    "ar.hudhaify" -> "Ali_AlHudhaify"
    "ar.muhammadjibreel" -> "Muhammad_Jibreel"
    else -> reciterId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
  }

  fun getAppAudioBaseDir(): File {
    val root = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
    return File(root, "Prophet-Mohammed").apply { mkdirs() }
  }

  fun getSurahRelativePath(reciterId: String, qualityKbps: Int): String {
    return "Prophet-Mohammed/${reciterFolderName(reciterId)}/${qualityKbps}kbps"
  }

  fun getLocalAyahAudioFile(
    reciterId: String,
    surahNumber: Int,
    globalAyahNumber: Int,
    qualityKbps: Int = 128,
  ): File {
    val s3 = surahNumber.toString().padStart(3, '0')
    val dir = File(
      getAppAudioBaseDir(),
      "${reciterFolderName(reciterId)}/${qualityKbps}kbps/surah_$s3",
    ).apply { mkdirs() }
    return File(dir, "$globalAyahNumber.mp3")
  }

  fun getLocalSurahAudioFile(
    reciterId: String,
    surahNumber: Int,
    qualityKbps: Int = 128,
  ): File {
    val s3 = surahNumber.toString().padStart(3, '0')
    val dir = File(
      getAppAudioBaseDir(),
      "${reciterFolderName(reciterId)}/${qualityKbps}kbps",
    ).apply { mkdirs() }
    return File(dir, "surah_$s3.mp3")
  }

  private fun getLegacyLocalAyahFile(reciterId: String, globalAyahNumber: Int): File {
    val dir = File(context.filesDir, "quran_audio/$reciterId")
    return File(dir, "$globalAyahNumber.mp3")
  }

  private fun getLegacyLocalSurahFile(reciterId: String, surahNumber: Int): File {
    val dir = File(context.filesDir, "quran_audio/$reciterId")
    return File(dir, "surah_$surahNumber.mp3")
  }

  fun findLocalSurahFile(reciterId: String, surahNumber: Int, preferredKbps: Int = 128): File? {
    val s3 = surahNumber.toString().padStart(3, '0')
    val reciterRoot = File(getAppAudioBaseDir(), reciterFolderName(reciterId))
    val candidateQualities = listOf(preferredKbps, 320, 192, 128, 64, 40).distinct()
    for (q in candidateQualities) {
      val file = File(reciterRoot, "${q}kbps/surah_$s3.mp3")
      if (file.exists() && file.length() > 1024L) return file
    }
    reciterRoot.listFiles()?.filter { it.isDirectory }?.forEach { qDir ->
      val file = File(qDir, "surah_$s3.mp3")
      if (file.exists() && file.length() > 1024L) return file
    }
    val legacy = getLegacyLocalSurahFile(reciterId, surahNumber)
    if (legacy.exists() && legacy.length() > 1024L) return legacy
    return null
  }

  fun findLocalAyahFile(
    reciterId: String,
    surahNumber: Int,
    globalAyahNumber: Int,
    preferredKbps: Int = 128,
  ): File? {
    val s3 = surahNumber.toString().padStart(3, '0')
    val reciterRoot = File(getAppAudioBaseDir(), reciterFolderName(reciterId))
    val candidateQualities = listOf(preferredKbps, 320, 192, 128, 64, 40).distinct()
    for (q in candidateQualities) {
      val file = File(reciterRoot, "${q}kbps/surah_$s3/$globalAyahNumber.mp3")
      if (file.exists() && file.length() > 512L) return file
    }
    reciterRoot.listFiles()?.filter { it.isDirectory }?.forEach { qDir ->
      val file = File(qDir, "surah_$s3/$globalAyahNumber.mp3")
      if (file.exists() && file.length() > 512L) return file
    }
    val legacy = getLegacyLocalAyahFile(reciterId, globalAyahNumber)
    if (legacy.exists() && legacy.length() > 512L) return legacy
    return null
  }

  private fun hasAnyLocalAyahAudio(reciterId: String, surahNumber: Int, firstAyahGlobal: Int?): Boolean {
    if (findLocalSurahFile(reciterId, surahNumber) != null) return true
    val s3 = surahNumber.toString().padStart(3, '0')
    val reciterRoot = File(getAppAudioBaseDir(), reciterFolderName(reciterId))
    val hasInQualityDir = reciterRoot.listFiles()?.any { qDir ->
      val surahDir = File(qDir, "surah_$s3")
      surahDir.isDirectory && (surahDir.listFiles()?.any { it.length() > 512L } == true)
    } == true
    if (hasInQualityDir) return true
    if (firstAyahGlobal != null) {
      val legacy = getLegacyLocalAyahFile(reciterId, firstAyahGlobal)
      if (legacy.exists() && legacy.length() > 512L) return true
    }
    return false
  }

  suspend fun resolvePlaybackForSurah(
    requestedReciterId: String,
    offlinePreferredReciterId: String,
    surahNumber: Int,
    ayahs: List<AyahItem>,
    preferredKbps: Int = 128,
  ): OfflinePlaybackResolution = withContext(Dispatchers.IO) {
    val firstGlobal = ayahs.firstOrNull()?.globalNumber

    val reqFullLocal = findLocalSurahFile(requestedReciterId, surahNumber, preferredKbps)
    if (reqFullLocal != null) {
      return@withContext OfflinePlaybackResolution(
        reciterId = requestedReciterId,
        isLocalPlayback = true,
        isFullSurahLocal = true,
        localFullSurahFile = reqFullLocal,
      )
    }
    if (hasAnyLocalAyahAudio(requestedReciterId, surahNumber, firstGlobal)) {
      return@withContext OfflinePlaybackResolution(
        reciterId = requestedReciterId,
        isLocalPlayback = true,
        isFullSurahLocal = false,
      )
    }

    if (isDeviceOnline()) {
      return@withContext OfflinePlaybackResolution(
        reciterId = requestedReciterId,
        isLocalPlayback = false,
        isFullSurahLocal = false,
      )
    }

    // Device is OFFLINE: search preferred offline reciter first, then any downloaded reciter for this Surah
    val downloadedRecords = quranDao.getDownloadedForSurah(surahNumber)
    val candidateIds = buildList {
      if (offlinePreferredReciterId.isNotBlank()) add(offlinePreferredReciterId)
      downloadedRecords.forEach { add(it.reciterId) }
    }.distinct()

    for (candId in candidateIds) {
      val fullFile = findLocalSurahFile(candId, surahNumber, preferredKbps)
      if (fullFile != null) {
        return@withContext OfflinePlaybackResolution(
          reciterId = candId,
          isLocalPlayback = true,
          isFullSurahLocal = true,
          localFullSurahFile = fullFile,
          isOfflineFallback = candId != requestedReciterId,
        )
      }
      if (hasAnyLocalAyahAudio(candId, surahNumber, firstGlobal)) {
        return@withContext OfflinePlaybackResolution(
          reciterId = candId,
          isLocalPlayback = true,
          isFullSurahLocal = false,
          isOfflineFallback = candId != requestedReciterId,
        )
      }
    }

    OfflinePlaybackResolution(
      reciterId = requestedReciterId,
      isLocalPlayback = false,
      isFullSurahLocal = false,
      errorMessage = "أنت في وضع عدم الاتصال ولم يتم تنزيل هذه السورة بعد. نزّلها أولاً للاستماع دون إنترنت.",
    )
  }

  fun getFullSurahAudioUrlOrPath(reciterId: String, surahNumber: Int): String? {
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId } ?: return null
    val localFile = findLocalSurahFile(reciterId, surahNumber)
    if (localFile != null) {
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
      val localFile = findLocalSurahFile(reciterId, surahNumber)
      if (localFile != null) {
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
    var score = 4.0
    uthmaniText.forEach { ch ->
      when {
        ch in '\u0621'..'\u064A' -> score += 1.0
        ch == '\u0653' || ch == '\u0670' || ch == '\u0622' -> score += 0.85
        ch == '\u0651' -> score += 0.45
        ch in '\u06D6'..'\u06DC' -> score += 2.0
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

  fun shouldPreferFullSurahForQuality(reciterId: String, preferredKbps: Int): Boolean {
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId } ?: return false
    return reciter.isFullSurahOnly ||
      (preferredKbps >= 128 && reciter.mp3QuranSlug != null && reciter.bitrate < 128)
  }

  fun getAyahAudioUrlOrPath(
    reciterId: String,
    surahNumber: Int,
    ayahNumberInSurah: Int,
    globalAyahNumber: Int,
    preferredKbps: Int = 128,
  ): String {
    val localFile = findLocalAyahFile(reciterId, surahNumber, globalAyahNumber, preferredKbps)
    if (localFile != null) {
      return localFile.toURI().toString()
    }
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId }
    if (reciter?.everyAyahFolder != null) {
      val selectedFolder = everyAyahQualityVariant(reciterId, preferredKbps) ?: reciter.everyAyahFolder
      val s3 = surahNumber.toString().padStart(3, '0')
      val a3 = ayahNumberInSurah.toString().padStart(3, '0')
      return "https://everyayah.com/data/$selectedFolder/$s3$a3.mp3"
    }
    val netId = reciter?.islamicNetworkId
    if (netId != null) {
      val bitrate = if (preferredKbps <= 64) 64 else 128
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
    if (reciter.everyAyahFolder != null) {
      val s3 = surahNumber.toString().padStart(3, '0')
      val a3 = ayahNumberInSurah.toString().padStart(3, '0')
      return "https://everyayah.com/data/${reciter.everyAyahFolder}/$s3$a3.mp3"
    }
    return getFullSurahAudioUrlOrPath(reciterId, surahNumber)
  }

  private fun buildCandidateAyahUrls(
    reciterId: String,
    surahNumber: Int,
    ayahNumberInSurah: Int,
    globalAyahNumber: Int,
    qualityKbps: Int,
  ): List<String> {
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId }
    val s3 = surahNumber.toString().padStart(3, '0')
    val a3 = ayahNumberInSurah.toString().padStart(3, '0')
    val netBitrate = when {
      qualityKbps >= 192 && reciterId in setOf("ar.abdulbasitmurattal", "ar.abdurrahmaansudais") -> 192
      qualityKbps >= 128 -> 128
      else -> 64
    }
    return buildList {
      val folder = reciter?.everyAyahFolder
      if (folder != null) {
        val altFolder = everyAyahQualityVariant(reciterId, qualityKbps)
        if (altFolder != null) {
          add("https://everyayah.com/data/$altFolder/$s3$a3.mp3")
        }
        if (altFolder != folder) {
          add("https://everyayah.com/data/$folder/$s3$a3.mp3")
        }
      }
      val netId = reciter?.islamicNetworkId
      if (netId != null) {
        add("https://cdn.islamic.network/quran/audio/$netBitrate/$netId/$globalAyahNumber.mp3")
        add("https://cdn.islamic.network/quran/audio/${reciter.bitrate}/$netId/$globalAyahNumber.mp3")
      }
    }.distinct()
  }

  private fun everyAyahQualityVariant(reciterId: String, qualityKbps: Int): String? = when (reciterId) {
    "ar.alafasy" -> if (qualityKbps <= 64) "Alafasy_64kbps" else "Alafasy_128kbps"
    "ar.husary" -> if (qualityKbps <= 64) "Husary_64kbps" else "Husary_128kbps"
    "ar.abdulbasitmurattal" -> if (qualityKbps <= 64) "Abdul_Basit_Murattal_64kbps" else "Abdul_Basit_Murattal_192kbps"
    "ar.abdurrahmaansudais" -> if (qualityKbps <= 64) "Abdurrahmaan_As-Sudais_64kbps" else "Abdurrahmaan_As-Sudais_192kbps"
    "ar.saoodshuraym" -> if (qualityKbps <= 64) "Saood_ash-Shuraym_64kbps" else "Saood_ash-Shuraym_128kbps"
    "ar.mahermuaiqly" -> if (qualityKbps <= 64) "Maher_AlMuaiqly_64kbps" else "MaherAlMuaiqly128kbps"
    "ar.hudhaify" -> if (qualityKbps <= 64) "Hudhaify_64kbps" else "Hudhaify_128kbps"
    "ar.ahmedajamy" -> if (qualityKbps <= 64) "Ahmed_ibn_Ali_al-Ajamy_64kbps_QuranExplorer.Com" else "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net"
    "ar.muhammadjibreel" -> if (qualityKbps <= 64) "Muhammad_Jibreel_64kbps" else "Muhammad_Jibreel_128kbps"
    "muhammad_ayyoub" -> if (qualityKbps <= 64) "Muhammad_Ayyoub_64kbps" else "Muhammad_Ayyoub_128kbps"
    "shatri" -> if (qualityKbps <= 64) "Abu_Bakr_Ash-Shaatree_64kbps" else "Abu_Bakr_Ash-Shaatree_128kbps"
    "hani_rifai" -> if (qualityKbps <= 64) "Hani_Rifai_64kbps" else "Hani_Rifai_192kbps"
    "basfar" -> if (qualityKbps <= 64) "Abdullah_Basfar_64kbps" else "Abdullah_Basfar_192kbps"
    "minshawi_mujawwad" -> if (qualityKbps <= 64) "Minshawy_Mujawwad_64kbps" else "Minshawy_Mujawwad_192kbps"
    else -> null
  }

  suspend fun estimateSurahDownloadSizeBytes(
    surahNumber: Int,
    reciterCount: Int,
    qualityKbps: Int,
  ): Long = withContext(Dispatchers.IO) {
    val cachedAyahs = quranDao.getSurahAyahsOnce(surahNumber)
    val ayahs = cachedAyahs.map { it.toDomain() }
      .ifEmpty { QuranMetaSeedData.bundledAyahs[surahNumber].orEmpty() }
    val estimatedSeconds = if (ayahs.isNotEmpty()) {
      val wordCount = ayahs.sumOf { it.textSimple.split(' ').count { w -> w.isNotBlank() } }
      (wordCount * 1.12) + (ayahs.size * 1.65)
    } else {
      val ayahCount = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1)?.ayahCount ?: 10
      ayahCount * 14.5
    }
    val bytesPerSecond = (qualityKbps.coerceIn(40, 320) * 1000.0) / 8.0
    (estimatedSeconds * bytesPerSecond * reciterCount.coerceAtLeast(1)).roundToLong().coerceAtLeast(45_000L)
  }

  suspend fun downloadSurahForReciters(
    surahNumber: Int,
    reciterIds: List<String>,
    qualityKbps: Int,
    customTreeUri: String = "",
    onProgress: (completedReciters: Int, totalReciters: Int, overallFraction: Float) -> Unit,
  ): Result<Int> = withContext(Dispatchers.IO) {
    if (reciterIds.isEmpty()) return@withContext Result.failure(IllegalArgumentException("لم يتم تحديد قراء"))
    var successCount = 0
    val total = reciterIds.size
    var lastError: Throwable? = null

    reciterIds.forEachIndexed { idx, rId ->
      val res = downloadSurahAudio(
        surahNumber = surahNumber,
        reciterId = rId,
        qualityKbps = qualityKbps,
        customTreeUri = customTreeUri,
        onProgress = { singleProgress ->
          val overall = (idx.toFloat() + singleProgress) / total.toFloat()
          onProgress(successCount, total, overall.coerceIn(0f, 1f))
        },
      )
      if (res.isSuccess) {
        successCount++
      } else {
        lastError = res.exceptionOrNull()
      }
      onProgress(successCount, total, (idx + 1).toFloat() / total.toFloat())
    }

    if (successCount > 0) {
      Result.success(successCount)
    } else {
      Result.failure(lastError ?: IllegalStateException("تعذر التحميل"))
    }
  }

  suspend fun downloadSurahAudio(
    surahNumber: Int,
    reciterId: String,
    qualityKbps: Int = 128,
    customTreeUri: String = "",
    onProgress: (Float) -> Unit,
  ): Result<DownloadedAudioEntity> = withContext(Dispatchers.IO) {
    val ayahsResult = ensureSurahLoaded(surahNumber)
    val ayahs = ayahsResult.getOrElse { return@withContext Result.failure(it) }
    val surahMeta = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1)
      ?: return@withContext Result.failure(IllegalArgumentException("سورة غير صالحة"))
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId }
    val reciterName = reciter?.nameAr ?: reciterId
    val normalizedQuality = if (qualityKbps in listOf(64, 128, 192, 320)) qualityKbps else 128
    val s3 = surahNumber.toString().padStart(3, '0')
    val reciterSubPath = getSurahRelativePath(reciterId, normalizedQuality)

    var totalBytes = 0L
    try {
      if (reciter?.isFullSurahOnly == true) {
        val outFile = getLocalSurahAudioFile(reciterId, surahNumber, normalizedQuality)
        val url = resolveFullSurahAudioUrl(reciterId, surahNumber) ?: error("لا يوجد رابط")
        if (!outFile.exists() || outFile.length() < 1024L) {
          onProgress(0.25f)
          if (!downloadFile(url, outFile)) error("فشل تحميل السورة")
        }
        mirrorMp3ToPublicAndSaf(
          sourceFile = outFile,
          relativeSubdir = reciterSubPath,
          displayFileName = "surah_$s3.mp3",
          customTreeUri = customTreeUri,
        )
        totalBytes = outFile.length()
        onProgress(1f)
      } else {
        ayahs.forEachIndexed { idx, ayah ->
          val outFile = getLocalAyahAudioFile(reciterId, surahNumber, ayah.globalNumber, normalizedQuality)
          if (!outFile.exists() || outFile.length() < 512L) {
            val candidates = buildCandidateAyahUrls(
              reciterId = reciterId,
              surahNumber = surahNumber,
              ayahNumberInSurah = ayah.ayahNumberInSurah,
              globalAyahNumber = ayah.globalNumber,
              qualityKbps = normalizedQuality,
            )
            val downloaded = candidates.any { url -> downloadFile(url, outFile) }
            if (!downloaded) error("فشل تحميل الآية ${ayah.ayahNumberInSurah}")
          }
          mirrorMp3ToPublicAndSaf(
            sourceFile = outFile,
            relativeSubdir = "$reciterSubPath/surah_$s3",
            displayFileName = "${ayah.globalNumber}.mp3",
            customTreeUri = customTreeUri,
          )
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
        qualityKbps = normalizedQuality,
        storagePath = reciterSubPath,
      )
      quranDao.insertDownloadedAudio(record)
      Result.success(record)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun mirrorMp3ToPublicAndSaf(
    sourceFile: File,
    relativeSubdir: String,
    displayFileName: String,
    customTreeUri: String,
  ) {
    if (!sourceFile.exists() || sourceFile.length() <= 512L) return

    // Mirror into shared Music/Prophet-Mohammed/<Reciter>/<Quality>kbps/ on Android 10+ (zero storage permission needed)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      runCatching {
        val resolver = context.contentResolver
        val relPath = "${Environment.DIRECTORY_MUSIC}/$relativeSubdir"
        val existingSelection = "${MediaStore.Audio.Media.RELATIVE_PATH}=? AND ${MediaStore.Audio.Media.DISPLAY_NAME}=?"
        val alreadyExists = resolver.query(
          MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
          arrayOf(MediaStore.Audio.Media._ID),
          existingSelection,
          arrayOf("$relPath/", displayFileName),
          null,
        )?.use { c -> c.count > 0 } ?: false

        if (!alreadyExists) {
          val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, displayFileName)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
            put(MediaStore.Audio.Media.RELATIVE_PATH, relPath)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
          }
          val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
          if (uri != null) {
            resolver.openOutputStream(uri)?.use { out ->
              sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
          }
        }
      }
    }

    // Also mirror to user-selected SAF directory if configured
    if (customTreeUri.isNotBlank()) {
      runCatching {
        val treeUri = Uri.parse(customTreeUri)
        writeFileToSafTree(treeUri, relativeSubdir.split('/'), displayFileName, sourceFile)
      }
    }
  }

  private fun writeFileToSafTree(
    treeUri: Uri,
    segments: List<String>,
    fileName: String,
    sourceFile: File,
  ) {
    val resolver = context.contentResolver
    var parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
    for (segment in segments) {
      val cleanSegment = segment.trim()
      if (cleanSegment.isEmpty()) continue
      val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
      val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
      var foundDocId: String? = null
      resolver.query(
        childrenUri,
        arrayOf(
          DocumentsContract.Document.COLUMN_DOCUMENT_ID,
          DocumentsContract.Document.COLUMN_DISPLAY_NAME,
          DocumentsContract.Document.COLUMN_MIME_TYPE,
        ),
        null,
        null,
        null,
      )?.use { cursor ->
        val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        while (cursor.moveToNext()) {
          val name = cursor.getString(nameIdx)
          val mime = cursor.getString(mimeIdx)
          if (name == cleanSegment && mime == DocumentsContract.Document.MIME_TYPE_DIR) {
            foundDocId = cursor.getString(idIdx)
            break
          }
        }
      }
      parentDocId = foundDocId ?: run {
        val created = DocumentsContract.createDocument(
          resolver,
          parentUri,
          DocumentsContract.Document.MIME_TYPE_DIR,
          cleanSegment,
        ) ?: return
        DocumentsContract.getDocumentId(created)
      }
    }

    val targetChildrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    var existingFileDocId: String? = null
    resolver.query(
      targetChildrenUri,
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      ),
      null,
      null,
      null,
    )?.use { cursor ->
      val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
      val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
      while (cursor.moveToNext()) {
        if (cursor.getString(nameIdx) == fileName) {
          existingFileDocId = cursor.getString(idIdx)
          break
        }
      }
    }
    if (existingFileDocId != null) return

    val targetDirUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
    val docUri = DocumentsContract.createDocument(resolver, targetDirUri, "audio/mpeg", fileName) ?: return
    resolver.openOutputStream(docUri)?.use { out ->
      sourceFile.inputStream().use { input -> input.copyTo(out) }
    }
  }

  private fun downloadFile(url: String, outFile: File): Boolean {
    return runCatching {
      val req = Request.Builder().url(url).build()
      NetworkModule.okHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return false
        val body = resp.body ?: return false
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
          body.byteStream().copyTo(fos)
        }
        outFile.length() > 512L
      }
    }.getOrDefault(false)
  }

  suspend fun deleteDownloadedSurah(surahNumber: Int, reciterId: String) = withContext(Dispatchers.IO) {
    val s3 = surahNumber.toString().padStart(3, '0')
    val reciterRoot = File(getAppAudioBaseDir(), reciterFolderName(reciterId))
    reciterRoot.listFiles()?.forEach { qDir ->
      if (qDir.isDirectory) {
        val surahMp3 = File(qDir, "surah_$s3.mp3")
        if (surahMp3.exists()) surahMp3.delete()
        val surahDir = File(qDir, "surah_$s3")
        if (surahDir.exists()) surahDir.deleteRecursively()
      }
    }

    val ayahs = quranDao.getSurahAyahsOnce(surahNumber)
    ayahs.forEach { ayah ->
      val legacyFile = getLegacyLocalAyahFile(reciterId, ayah.globalNumber)
      if (legacyFile.exists()) legacyFile.delete()
    }
    val legacySurah = getLegacyLocalSurahFile(reciterId, surahNumber)
    if (legacySurah.exists()) legacySurah.delete()

    quranDao.deleteDownloadedAudio(surahNumber, reciterId)
  }

  private fun CachedAyahEntity.toDomain() = AyahItem(
    surahNumber = surahNumber,
    ayahNumberInSurah = ayahNumberInSurah,
    globalNumber = globalNumber,
    textUthmani = ArabicTextFormatter.stripLeadingBasmalahFromAyah1(surahNumber, ayahNumberInSurah, textUthmani),
    textSimple = ArabicTextFormatter.stripLeadingBasmalahFromAyah1(surahNumber, ayahNumberInSurah, textSimple),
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
