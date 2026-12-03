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

  val settings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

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
) : ViewModel() {

  val settings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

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

  fun setBlueLightFilter(enabled: Boolean, intensity: Float, autoSchedule: Boolean) {
    viewModelScope.launch {
      settingsDataStore.updateBlueLightFilter(enabled, intensity, autoSchedule)
    }
  }

  fun setReciter(reciterId: String) {
    viewModelScope.launch { settingsDataStore.updateReciter(reciterId) }
  }

  fun setDefaultTafsir(tafsirId: String) {
    val cur = settings.value
    viewModelScope.launch { settingsDataStore.updateTafsirs(tafsirId, cur.secondaryTafsirId) }
  }

  fun setDefaultQuranViewMode(modeName: String) {
    viewModelScope.launch { settingsDataStore.updateDefaultQuranViewMode(modeName) }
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
    ttsManager.setSpeed(speed)
    viewModelScope.launch { settingsDataStore.updateTtsSpeed(speed) }
  }

  fun setShowDiacriticsInExplanations(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.updateDiacriticsInExplanations(enabled) }
  }

  fun setNeuralVoice(voiceId: String, deepPitch: Boolean) {
    val cur = settings.value
    ttsManager.syncPreferences(cur.ttsSpeed, voiceId, deepPitch)
    viewModelScope.launch { settingsDataStore.updateNeuralVoice(voiceId, deepPitch) }
  }

  fun testNeuralVoice() {
    val cur = settings.value
    ttsManager.syncPreferences(cur.ttsSpeed, cur.neuralVoiceId, cur.neuralDeepPitchEnabled)
    ttsManager.speakOrToggle(
      id = "settings_voice_preview",
      text = "عَنْ أَبِي هُرَيْرَةَ رَضِيَ اللَّهُ عَنْهُ قَالَ: قَالَ رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ: كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَٰنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ.",
      speed = cur.ttsSpeed,
      title = "تجربة صوت القارئ الرجولي",
    )
  }

  fun setPrayerLocationSettings(cityIndex: Int, useGps: Boolean, methodIndex: Int) {
    viewModelScope.launch {
      settingsDataStore.updatePrayerSettings(cityIndex, useGps, methodIndex)
    }
  }

  fun setDailyReminder(enabled: Boolean) {
    val cur = settings.value
    setReminderConfig(
      enabled = enabled,
      doNotDisturb = cur.doNotDisturbEnabled,
      intervalMinutes = cur.reminderIntervalMinutes,
      startHour = cur.reminderStartHour,
      endHour = cur.reminderEndHour,
      contentType = cur.reminderContentType,
    )
  }

  fun setReminderConfig(
    enabled: Boolean,
    doNotDisturb: Boolean,
    intervalMinutes: Int,
    startHour: Int,
    endHour: Int,
    contentType: String,
  ) {
    viewModelScope.launch {
      settingsDataStore.updateReminderConfig(
        enabled = enabled,
        doNotDisturb = doNotDisturb,
        intervalMinutes = intervalMinutes,
        startHour = startHour,
        endHour = endHour,
        contentType = contentType,
      )
      val updated = settings.value.copy(
        dailyReminderEnabled = enabled,
        doNotDisturbEnabled = doNotDisturb,
        reminderIntervalMinutes = intervalMinutes,
        reminderStartHour = startHour,
        reminderEndHour = endHour,
        reminderContentType = contentType,
      )
      com.example.service.ReminderScheduler.scheduleReminders(appContext, updated)
    }
  }

  fun sendTestReminder() {
    com.example.service.ReminderScheduler.showTestReminder(appContext, settings.value.reminderContentType)
  }

  fun resetAllPreferences() {
    viewModelScope.launch {
      settingsDataStore.resetPreferencesToDefaults()
      ttsManager.syncPreferences(0.90f, "ar-SA-HamedNeural", true)
      com.example.service.ReminderScheduler.scheduleReminders(appContext, UserSettings())
    }
  }

  fun recordMisbahaTap(sessionCount: Int, totalCount: Int) {
    viewModelScope.launch { settingsDataStore.incrementMisbaha(sessionCount, totalCount) }
  }

  fun selectMisbahaPreset(presetIndex: Int) {
    val current = settings.value
    viewModelScope.launch { settingsDataStore.updateMisbahaOptions(presetIndex, current.misbahaTarget, resetSession = true) }
  }

  fun setMisbahaTarget(target: Int) {
    val current = settings.value
    viewModelScope.launch { settingsDataStore.updateMisbahaOptions(current.misbahaPresetIndex, target, resetSession = false) }
  }

  fun resetMisbahaSession() {
    val current = settings.value
    viewModelScope.launch { settingsDataStore.updateMisbahaOptions(current.misbahaPresetIndex, current.misbahaTarget, resetSession = true) }
  }
}
