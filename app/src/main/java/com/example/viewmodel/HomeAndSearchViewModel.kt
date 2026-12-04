package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookmarkEntity
import com.example.data.local.DailyWirdEntity
import com.example.data.local.PersonalNoteEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.UserRecordsDao
import com.example.data.local.UserSettings
import com.example.data.model.DuaSituation
import com.example.data.model.HadithItem
import com.example.data.model.SeerahChapter
import com.example.data.repository.HadithRepository
import com.example.data.repository.QuranRepository
import com.example.data.repository.QuranSearchHit
import com.example.data.seed.DuasSeedData
import com.example.data.seed.HadithSeedData
import com.example.data.seed.SeerahSeedData
import com.example.service.ArabicTtsManager
import com.example.service.IslamicCalendarAndPrayer
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ArabicFontChoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class UnifiedSearchUiState(
  val query: String = "",
  val isSearching: Boolean = false,
  val duaResults: List<DuaSituation> = emptyList(),
  val quranResults: List<QuranSearchHit> = emptyList(),
  val hadithResults: List<HadithItem> = emptyList(),
  val seerahResults: List<SeerahChapter> = emptyList(),
)

class HomeAndSearchViewModel(
  private val quranRepository: QuranRepository,
  private val hadithRepository: HadithRepository,
  private val userRecordsDao: UserRecordsDao,
  private val settingsDataStore: SettingsDataStore,
) : ViewModel() {

  private val todayKey = IslamicCalendarAndPrayer.getTodayDateKey()
  private val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

  val dailyDua: DuaSituation = DuasSeedData.allDuas[dayOfYear % DuasSeedData.allDuas.size]
  val dailyHadith: HadithItem = HadithSeedData.bundledHadiths[dayOfYear % HadithSeedData.bundledHadiths.size]
  val dailyAyahBanner: Pair<String, String> = listOf(
    "وَإِذَا سَأَلَكَ عِبَادِى عَنِّى فَإِنِّى قَرِيبٌ ۖ أُجِيبُ دَعْوَةَ ٱلدَّاعِ إِذَا دَعَانِ" to "البقرة: 186",
    "أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ" to "الرعد: 28",
    "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ ٱلْعُسْرِ يُسْرًا" to "الشرح: 5-6",
    "وَمَن يَتَوَكَّلْ عَلَى ٱللَّهِ فَهُوَ حَسْبُهُۥ" to "الطلاق: 3",
  )[dayOfYear % 4]

  val dailyWird: StateFlow<DailyWirdEntity?> = userRecordsDao.observeDailyWird(todayKey)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val allBookmarks: StateFlow<List<BookmarkEntity>> = userRecordsDao.observeAllBookmarks()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allNotes: StateFlow<List<PersonalNoteEntity>> = userRecordsDao.observeAllNotes()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val settings: StateFlow<UserSettings> = settingsDataStore.settingsState

  private val _searchState = MutableStateFlow(UnifiedSearchUiState())
  val searchState: StateFlow<UnifiedSearchUiState> = _searchState.asStateFlow()

  private var searchJob: Job? = null

  fun toggleWirdStep(step: String) {
    viewModelScope.launch {
      val current = dailyWird.value ?: DailyWirdEntity(dateKey = todayKey)
      val updated = when (step) {
        "ayah" -> current.copy(ayahDone = !current.ayahDone)
        "hadith" -> current.copy(hadithDone = !current.hadithDone)
        "dua" -> current.copy(duaDone = !current.duaDone)
        "morning" -> current.copy(morningAdhkarDone = !current.morningAdhkarDone)
        "evening" -> current.copy(eveningAdhkarDone = !current.eveningAdhkarDone)
        "page" -> current.copy(pageReadDone = !current.pageReadDone)
        else -> current
      }
      userRecordsDao.upsertDailyWird(updated)
    }
  }

  fun deleteBookmark(id: Long) {
    viewModelScope.launch {
      userRecordsDao.deleteBookmarkById(id)
    }
  }

  fun deleteNote(itemType: String, itemKey: String) {
    viewModelScope.launch {
      userRecordsDao.deleteNote(itemType, itemKey)
    }
  }

  fun updateSearchQuery(query: String) {
    _searchState.update { it.copy(query = query) }
    searchJob?.cancel()
    val trimmed = query.trim()
    if (trimmed.length < 2) {
      _searchState.update {
        it.copy(
          isSearching = false,
          duaResults = emptyList(),
          quranResults = emptyList(),
          hadithResults = emptyList(),
          seerahResults = emptyList(),
        )
      }
      return
    }
    searchJob = viewModelScope.launch {
      delay(250L)
      _searchState.update { it.copy(isSearching = true) }

      val cleanTip = trimmed.removePrefix("ماذا أدعو عند").replace("؟", "").trim()
      val duas = DuasSeedData.allDuas.filter { dua ->
        dua.titleAr.contains(cleanTip, true) ||
          dua.duaText.contains(cleanTip, true) ||
          dua.description.contains(cleanTip, true) ||
          dua.emotionTags.any { tag -> cleanTip.contains(tag) || tag.contains(cleanTip) }
      }
      val seerah = SeerahSeedData.chapters.filter { ch ->
        ch.titleAr.contains(trimmed, true) ||
          ch.summaryAr.contains(trimmed, true) ||
          ch.fullContentAr.contains(trimmed, true)
      }
      val quran = quranRepository.searchQuran(trimmed)
      val hadiths = hadithRepository.searchHadiths(trimmed)

      _searchState.update {
        it.copy(
          isSearching = false,
          duaResults = duas,
          quranResults = quran,
          hadithResults = hadiths,
          seerahResults = seerah,
        )
      }
    }
  }
}

class SettingsViewModel(
  private val appContext: android.content.Context,
  private val settingsDataStore: SettingsDataStore,
  private val ttsManager: ArabicTtsManager,
  private val userRecordsDao: UserRecordsDao,
  private val dailyProgressDao: com.example.data.local.DailyProgressDao,
  private val cacheAdminDao: com.example.data.local.CacheAdminDao,
) : ViewModel() {

  val settings: StateFlow<UserSettings> = settingsDataStore.settingsState
  val ttsState: StateFlow<com.example.service.TtsUiState> = ttsManager.state
  val adhanIsPlaying: StateFlow<Boolean> = com.example.service.AdhanPlaybackService.isPlaying

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { settingsDataStore.updateThemeMode(mode) }
  }

  fun setFontChoice(choice: ArabicFontChoice) {
    viewModelScope.launch { settingsDataStore.updateFontChoice(choice) }
  }

  fun setFontSize(sizeSp: Int) {
    viewModelScope.launch { settingsDataStore.updateFontSize(sizeSp) }
  }

  fun setLineHeight(multiplier: Float) {
    viewModelScope.launch { settingsDataStore.updateLineHeight(multiplier) }
  }

  fun setCompactMode(compact: Boolean) {
    viewModelScope.launch { settingsDataStore.updateCompactMode(compact) }
  }

  fun setKeepScreenOn(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.updateKeepScreenOn(enabled) }
  }

  fun setBlueLightEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.updateBlueLightEnabled(enabled) }
  }

  fun setBlueLightIntensity(intensity: Float) {
    viewModelScope.launch { settingsDataStore.updateBlueLightIntensity(intensity) }
  }

  fun setBlueLightAutoSchedule(autoSchedule: Boolean) {
    viewModelScope.launch { settingsDataStore.updateBlueLightAutoSchedule(autoSchedule) }
  }

  fun setBlueLightFilter(enabled: Boolean, intensity: Float, autoSchedule: Boolean) {
    viewModelScope.launch {
      settingsDataStore.updateBlueLightFilter(enabled, intensity, autoSchedule)
    }
  }

  fun setReciter(reciterId: String) {
    viewModelScope.launch { settingsDataStore.updateReciter(reciterId) }
  }

  fun setOfflinePreferredReciter(reciterId: String) {
    viewModelScope.launch { settingsDataStore.updateOfflinePreferredReciter(reciterId) }
  }

  fun setDownloadQualityKbps(kbps: Int) {
    viewModelScope.launch { settingsDataStore.updateDownloadQualityKbps(kbps) }
  }

  fun setCustomDownloadTreeUri(uri: String) {
    viewModelScope.launch { settingsDataStore.updateCustomDownloadTreeUri(uri) }
  }

  fun markPermissionsPromptShown() {
    viewModelScope.launch { settingsDataStore.updatePermissionsPromptShown(true) }
  }

  fun setDefaultTafsir(tafsirId: String) {
    viewModelScope.launch { settingsDataStore.updateDefaultTafsir(tafsirId) }
  }

  fun setDefaultQuranViewMode(modeName: String) {
    viewModelScope.launch { settingsDataStore.updateDefaultQuranViewMode(modeName) }
  }

  fun setRepeatSurah(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.updateRepeatSurah(enabled) }
  }

  fun setAutoNextSurah(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.updateAutoNextSurah(enabled) }
  }

  fun setAyahRepeatCount(count: Int) {
    viewModelScope.launch { settingsDataStore.updateAyahRepeatCount(count) }
  }

  fun setPlaybackSpeed(speed: Float) {
    viewModelScope.launch { settingsDataStore.updatePlaybackSpeed(speed) }
  }

  fun setPlayerSettings(
    repeatSurah: Boolean,
    autoNextSurah: Boolean,
    ayahRepeatCount: Int,
    playbackSpeed: Float,
  ) {
    viewModelScope.launch {
      settingsDataStore.updatePlayerSettings(repeatSurah, autoNextSurah, ayahRepeatCount, playbackSpeed)
    }
  }

  fun setTtsSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    ttsManager.setSpeed(clamped)
    viewModelScope.launch { settingsDataStore.updateTtsSpeed(clamped) }
  }

  fun setTtsEngineTier(tier: com.example.service.tts.TtsEngineTier) {
    ttsManager.setEngineTier(tier)
    viewModelScope.launch { settingsDataStore.updateTtsEngineTier(tier.id) }
  }

  fun retryPiperEngine() {
    ttsManager.retryPiperInitialization()
  }

  fun switchToSystemTtsEngine(replayLastIfErrored: Boolean = true) {
    ttsManager.switchToSystemEngine(replayLastIfErrored = replayLastIfErrored)
    val resolvedTierId = ttsManager.state.value.selectedEngineTier.id
    viewModelScope.launch {
      settingsDataStore.updateTtsEngineTier(resolvedTierId)
    }
  }

  fun openSystemTtsSettings() {
    ttsManager.openSystemTtsSettings()
  }

  fun setShowDiacriticsInExplanations(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.updateDiacriticsInExplanations(enabled) }
  }

  fun setNeuralVoiceId(voiceId: String) {
    val cur = settings.value
    ttsManager.syncPreferences(cur.ttsSpeed, voiceId, cur.neuralDeepPitchEnabled, cur.ttsEngineTierId)
    viewModelScope.launch { settingsDataStore.updateNeuralVoiceId(voiceId) }
  }

  fun setNeuralDeepPitch(deepPitch: Boolean) {
    val cur = settings.value
    ttsManager.syncPreferences(cur.ttsSpeed, cur.neuralVoiceId, deepPitch, cur.ttsEngineTierId)
    viewModelScope.launch { settingsDataStore.updateNeuralDeepPitch(deepPitch) }
  }

  fun setNeuralVoice(voiceId: String, deepPitch: Boolean) {
    val cur = settings.value
    ttsManager.syncPreferences(cur.ttsSpeed, voiceId, deepPitch, cur.ttsEngineTierId)
    viewModelScope.launch { settingsDataStore.updateNeuralVoice(voiceId, deepPitch) }
  }

  fun testNeuralVoice() {
    val cur = settings.value
    ttsManager.syncPreferences(cur.ttsSpeed, cur.neuralVoiceId, cur.neuralDeepPitchEnabled, cur.ttsEngineTierId)
    ttsManager.speakTestShortDua(cur.ttsSpeed)
  }

  fun setPrayerLocationSettings(cityIndex: Int, useGps: Boolean, methodIndex: Int) {
    viewModelScope.launch {
      settingsDataStore.updatePrayerSettings(cityIndex, useGps, methodIndex)
      com.example.service.PrayerAlarmScheduler.scheduleAll(appContext, settingsDataStore.settingsState.value)
    }
  }

  fun setPrayerMethodIndex(methodIndex: Int) {
    viewModelScope.launch {
      settingsDataStore.updatePrayerMethodIndex(methodIndex)
      com.example.service.PrayerAlarmScheduler.scheduleAll(appContext, settingsDataStore.settingsState.value)
    }
  }

  fun setDailyReminder(enabled: Boolean) {
    viewModelScope.launch {
      val updated = settingsDataStore.updateDailyReminder(enabled)
      com.example.service.ReminderScheduler.scheduleReminders(appContext, updated)
    }
  }

  fun setReminderConfig(
    enabled: Boolean? = null,
    doNotDisturb: Boolean? = null,
    intervalMinutes: Int? = null,
    startHour: Int? = null,
    endHour: Int? = null,
    contentType: String? = null,
  ) {
    viewModelScope.launch {
      val updated = settingsDataStore.updateReminderConfig(
        enabled = enabled,
        doNotDisturb = doNotDisturb,
        intervalMinutes = intervalMinutes,
        startHour = startHour,
        endHour = endHour,
        contentType = contentType,
      )
      com.example.service.ReminderScheduler.scheduleReminders(appContext, updated)
      com.example.service.PrayerAlarmScheduler.scheduleAll(appContext, updated)
    }
  }

  fun setAdhkarPopupConfig(
    enabled: Boolean? = null,
    essentialOnly: Boolean? = null,
    intervalMinutes: Int? = null,
  ) {
    viewModelScope.launch {
      val updated = settingsDataStore.updateAdhkarPopupConfig(enabled, essentialOnly, intervalMinutes)
      com.example.service.PrayerAlarmScheduler.scheduleAll(appContext, updated)
    }
  }

  fun setPrayerAdhanConfig(
    prePrayerAlertEnabled: Boolean? = null,
    prePrayerOffsetMinutes: Int? = null,
    adhanEnabled: Boolean? = null,
    adhanSoundId: String? = null,
    adhanCustomUri: String? = null,
    adhanCustomTitle: String? = null,
    adhanFallbackNotice: String? = null,
  ) {
    viewModelScope.launch {
      val updated = settingsDataStore.updatePrayerAdhanConfig(
        prePrayerAlertEnabled = prePrayerAlertEnabled,
        prePrayerOffsetMinutes = prePrayerOffsetMinutes,
        adhanEnabled = adhanEnabled,
        adhanSoundId = adhanSoundId,
        adhanCustomUri = adhanCustomUri,
        adhanCustomTitle = adhanCustomTitle,
        adhanFallbackNotice = adhanFallbackNotice,
      )
      com.example.service.PrayerAlarmScheduler.scheduleAll(appContext, updated)
    }
  }

  fun clearAdhanFallbackNotice() {
    viewModelScope.launch { settingsDataStore.clearAdhanFallbackNotice() }
  }

  fun previewAdhanSound() {
    val s = settings.value
    com.example.service.AdhanPlaybackService.previewAdhan(appContext, s.adhanSoundId, s.adhanCustomUri)
  }

  fun stopAdhanPreview() {
    com.example.service.AdhanPlaybackService.stopAdhan(appContext)
  }

  fun sendTestReminder() {
    com.example.service.ReminderScheduler.showTestReminder(appContext, settings.value.reminderContentType)
  }

  suspend fun clearNetworkCache() {
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      cacheAdminDao.clearCachedAyahs()
      cacheAdminDao.clearCachedTafsirs()
      cacheAdminDao.clearCachedHadiths()
      cacheAdminDao.clearCachedSurahBenefits()
    }
  }

  suspend fun exportBackupJson(): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val root = org.json.JSONObject()
    root.put("version", 1)
    root.put("exportedAt", System.currentTimeMillis())

    val s = settings.value
    val settingsObj = org.json.JSONObject().apply {
      put("themeMode", s.themeMode.name)
      put("fontChoice", s.fontChoice.name)
      put("fontSizeSp", s.fontSizeSp)
      put("selectedReciterId", s.selectedReciterId)
      put("selectedTafsirId", s.selectedTafsirId)
      put("misbahaTotalCount", s.misbahaTotalCount)
    }
    root.put("settings", settingsObj)

    val bookmarksArr = org.json.JSONArray()
    userRecordsDao.getAllBookmarksOnce().forEach { bm ->
      bookmarksArr.put(
        org.json.JSONObject().apply {
          put("itemType", bm.itemType)
          put("itemKey", bm.itemKey)
          put("folderName", bm.folderName)
          put("titleAr", bm.titleAr)
          put("snippetAr", bm.snippetAr)
          put("referenceAr", bm.referenceAr)
          put("createdAt", bm.createdAt)
        },
      )
    }
    root.put("bookmarks", bookmarksArr)

    val notesArr = org.json.JSONArray()
    userRecordsDao.getAllNotesOnce().forEach { n ->
      notesArr.put(
        org.json.JSONObject().apply {
          put("itemType", n.itemType)
          put("itemKey", n.itemKey)
          put("titleAr", n.titleAr)
          put("noteText", n.noteText)
          put("updatedAt", n.updatedAt)
        },
      )
    }
    root.put("notes", notesArr)

    val progressArr = org.json.JSONArray()
    dailyProgressDao.getAllOnce().forEach { p ->
      progressArr.put(
        org.json.JSONObject().apply {
          put("dateKey", p.dateKey)
          put("fajrPrayed", p.fajrPrayed)
          put("dhuhrPrayed", p.dhuhrPrayed)
          put("asrPrayed", p.asrPrayed)
          put("maghribPrayed", p.maghribPrayed)
          put("ishaPrayed", p.ishaPrayed)
          put("adhkarCompletedCount", p.adhkarCompletedCount)
          put("duasReadCount", p.duasReadCount)
          put("hadithsReadCount", p.hadithsReadCount)
          put("updatedAt", p.updatedAt)
        },
      )
    }
    root.put("dailyProgress", progressArr)

    val wirdArr = org.json.JSONArray()
    userRecordsDao.getAllWirdOnce().forEach { w ->
      wirdArr.put(
        org.json.JSONObject().apply {
          put("dateKey", w.dateKey)
          put("ayahDone", w.ayahDone)
          put("hadithDone", w.hadithDone)
          put("duaDone", w.duaDone)
          put("morningAdhkarDone", w.morningAdhkarDone)
          put("eveningAdhkarDone", w.eveningAdhkarDone)
          put("pageReadDone", w.pageReadDone)
        },
      )
    }
    root.put("dailyWird", wirdArr)
    root.toString(2)
  }

  suspend fun importBackupJson(jsonStr: String): Result<Int> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    return@withContext try {
      val root = org.json.JSONObject(jsonStr)
      var restoredCount = 0

      val bmArr = root.optJSONArray("bookmarks")
      if (bmArr != null) {
        val list = buildList {
          for (i in 0 until bmArr.length()) {
            val o = bmArr.optJSONObject(i) ?: continue
            add(
              BookmarkEntity(
                itemType = o.optString("itemType"),
                itemKey = o.optString("itemKey"),
                folderName = o.optString("folderName", "عام"),
                titleAr = o.optString("titleAr"),
                snippetAr = o.optString("snippetAr"),
                referenceAr = o.optString("referenceAr"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
              ),
            )
          }
        }
        if (list.isNotEmpty()) {
          userRecordsDao.insertBookmarks(list)
          restoredCount += list.size
        }
      }

      val notesArr = root.optJSONArray("notes")
      if (notesArr != null) {
        val list = buildList {
          for (i in 0 until notesArr.length()) {
            val o = notesArr.optJSONObject(i) ?: continue
            add(
              PersonalNoteEntity(
                itemType = o.optString("itemType"),
                itemKey = o.optString("itemKey"),
                titleAr = o.optString("titleAr"),
                noteText = o.optString("noteText"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
              ),
            )
          }
        }
        if (list.isNotEmpty()) {
          userRecordsDao.insertNotes(list)
          restoredCount += list.size
        }
      }

      val progArr = root.optJSONArray("dailyProgress")
      if (progArr != null) {
        val list = buildList {
          for (i in 0 until progArr.length()) {
            val o = progArr.optJSONObject(i) ?: continue
            val key = o.optString("dateKey")
            if (key.isNotBlank()) {
              add(
                com.example.data.local.DailyProgress(
                  dateKey = key,
                  fajrPrayed = o.optBoolean("fajrPrayed"),
                  dhuhrPrayed = o.optBoolean("dhuhrPrayed"),
                  asrPrayed = o.optBoolean("asrPrayed"),
                  maghribPrayed = o.optBoolean("maghribPrayed"),
                  ishaPrayed = o.optBoolean("ishaPrayed"),
                  adhkarCompletedCount = o.optInt("adhkarCompletedCount"),
                  duasReadCount = o.optInt("duasReadCount"),
                  hadithsReadCount = o.optInt("hadithsReadCount"),
                  updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                ),
              )
            }
          }
        }
        if (list.isNotEmpty()) {
          dailyProgressDao.upsertAll(list)
          restoredCount += list.size
        }
      }

      val wirdArr = root.optJSONArray("dailyWird")
      if (wirdArr != null) {
        val list = buildList {
          for (i in 0 until wirdArr.length()) {
            val o = wirdArr.optJSONObject(i) ?: continue
            val key = o.optString("dateKey")
            if (key.isNotBlank()) {
              add(
                DailyWirdEntity(
                  dateKey = key,
                  ayahDone = o.optBoolean("ayahDone"),
                  hadithDone = o.optBoolean("hadithDone"),
                  duaDone = o.optBoolean("duaDone"),
                  morningAdhkarDone = o.optBoolean("morningAdhkarDone"),
                  eveningAdhkarDone = o.optBoolean("eveningAdhkarDone"),
                  pageReadDone = o.optBoolean("pageReadDone"),
                ),
              )
            }
          }
        }
        if (list.isNotEmpty()) {
          userRecordsDao.insertDailyWirds(list)
          restoredCount += list.size
        }
      }

      val settingsObj = root.optJSONObject("settings")
      if (settingsObj != null) {
        settingsObj.optString("themeMode").takeIf { it.isNotBlank() }?.let { name ->
          runCatching { AppThemeMode.valueOf(name) }.getOrNull()?.let { settingsDataStore.updateThemeMode(it) }
        }
        settingsObj.optString("fontChoice").takeIf { it.isNotBlank() }?.let { name ->
          runCatching { ArabicFontChoice.valueOf(name) }.getOrNull()?.let { settingsDataStore.updateFontChoice(it) }
        }
        val fSize = settingsObj.optInt("fontSizeSp", 0)
        if (fSize in 13..28) settingsDataStore.updateFontSize(fSize)
        settingsObj.optString("selectedReciterId").takeIf { it.isNotBlank() }?.let {
          settingsDataStore.updateReciter(it)
        }
        settingsObj.optString("selectedTafsirId").takeIf { it.isNotBlank() }?.let {
          settingsDataStore.updateDefaultTafsir(it)
        }
      }

      Result.success(restoredCount)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun resetAllPreferences() {
    viewModelScope.launch {
      settingsDataStore.resetPreferencesToDefaults()
      ttsManager.syncPreferences(0.80f, "kareem_calm", true, com.example.service.tts.TtsEngineTier.AUTO.id)
      val defaults = UserSettings()
      com.example.service.ReminderScheduler.scheduleReminders(appContext, defaults)
      com.example.service.PrayerAlarmScheduler.scheduleAll(appContext, defaults)
    }
  }

  fun recordMisbahaTap(sessionCount: Int, totalCount: Int) {
    viewModelScope.launch { settingsDataStore.incrementMisbaha(sessionCount, totalCount) }
  }

  fun selectMisbahaPreset(presetIndex: Int) {
    viewModelScope.launch { settingsDataStore.updateMisbahaPreset(presetIndex, resetSession = true) }
  }

  fun setMisbahaTarget(target: Int) {
    viewModelScope.launch { settingsDataStore.updateMisbahaTarget(target) }
  }

  fun resetMisbahaSession() {
    viewModelScope.launch { settingsDataStore.resetMisbahaSession() }
  }
}
