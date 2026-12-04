package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DailyProgress
import com.example.data.local.DailyWirdEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.UserRecordsDao
import com.example.data.local.UserSettings
import com.example.data.repository.IbadatProgressRepository
import com.example.data.repository.IbadatSummaryStats
import com.example.data.repository.ObligatoryPrayer
import com.example.data.seed.AdhkarCategory
import com.example.data.seed.DhikrItem
import com.example.service.ArabicTtsManager
import com.example.service.IslamicCalendarAndPrayer
import com.example.service.TtsUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class IbadatViewModel(
  private val ibadatProgressRepository: IbadatProgressRepository,
  private val userRecordsDao: UserRecordsDao,
  private val settingsDataStore: SettingsDataStore,
  val ttsManager: ArabicTtsManager,
) : ViewModel() {

  val settings: StateFlow<UserSettings> = settingsDataStore.settingsState
  val ttsState: StateFlow<TtsUiState> = ttsManager.state

  val dashboardStats: StateFlow<IbadatSummaryStats> = ibadatProgressRepository.observeDashboardStats()
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = IbadatSummaryStats(
        today = DailyProgress(dateKey = IslamicCalendarAndPrayer.getTodayDateKey()),
        todayPrayersCompleted = 0,
        weeklyPrayersCompleted = 0,
        weeklyAdhkarTotal = 0,
        weeklyDuasTotal = 0,
        weeklyHadithsTotal = 0,
        monthlyPrayersCompleted = 0,
        monthlyAdhkarTotal = 0,
        monthlyDuasTotal = 0,
        monthlyHadithsTotal = 0,
        streakDays = 0,
        last7Days = emptyList(),
      ),
    )

  fun togglePrayer(prayer: ObligatoryPrayer) {
    viewModelScope.launch {
      ibadatProgressRepository.togglePrayer(prayer)
    }
  }

  fun setPrayerStatus(prayer: ObligatoryPrayer, completed: Boolean) {
    viewModelScope.launch {
      ibadatProgressRepository.setPrayerStatus(prayer, completed)
    }
  }

  fun markDhikrRead(item: DhikrItem) {
    viewModelScope.launch {
      ibadatProgressRepository.incrementAdhkar(1)
      if (item.category == AdhkarCategory.MORNING || item.category == AdhkarCategory.EVENING) {
        val todayKey = IslamicCalendarAndPrayer.getTodayDateKey()
        val cur = userRecordsDao.getAllWirdOnce().firstOrNull { it.dateKey == todayKey }
          ?: DailyWirdEntity(dateKey = todayKey)
        val updated = when (item.category) {
          AdhkarCategory.MORNING -> cur.copy(morningAdhkarDone = true)
          AdhkarCategory.EVENING -> cur.copy(eveningAdhkarDone = true)
          else -> cur
        }
        userRecordsDao.upsertDailyWird(updated)
      }
    }
  }
}
