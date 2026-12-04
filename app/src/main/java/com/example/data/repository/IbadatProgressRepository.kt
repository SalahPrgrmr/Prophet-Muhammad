package com.example.data.repository

import com.example.data.local.DailyProgress
import com.example.data.local.DailyProgressDao
import com.example.service.IslamicCalendarAndPrayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class ObligatoryPrayer(val key: String, val labelAr: String) {
  FAJR("fajr", "الفجر"),
  DHUHR("dhuhr", "الظهر"),
  ASR("asr", "العصر"),
  MAGHRIB("maghrib", "المغرب"),
  ISHA("isha", "العشاء"),
}

data class IbadatSummaryStats(
  val today: DailyProgress,
  val todayPrayersCompleted: Int,
  val weeklyPrayersCompleted: Int,
  val weeklyAdhkarTotal: Int,
  val weeklyDuasTotal: Int,
  val weeklyHadithsTotal: Int,
  val monthlyPrayersCompleted: Int,
  val monthlyAdhkarTotal: Int,
  val monthlyDuasTotal: Int,
  val monthlyHadithsTotal: Int,
  val streakDays: Int,
  val last7Days: List<DailyProgress>,
)

class IbadatProgressRepository(private val dao: DailyProgressDao) {

  fun observeToday(): Flow<DailyProgress> {
    val todayKey = IslamicCalendarAndPrayer.getTodayDateKey()
    return dao.observeByDate(todayKey).map { it ?: DailyProgress(dateKey = todayKey) }
  }

  fun observeDashboardStats(): Flow<IbadatSummaryStats> {
    return dao.observeAll().map { all ->
      val todayKey = IslamicCalendarAndPrayer.getTodayDateKey()
      val byDate = all.associateBy { it.dateKey }
      val today = byDate[todayKey] ?: DailyProgress(dateKey = todayKey)

      val last7Keys = recentDateKeys(7)
      val last30Keys = recentDateKeys(30)

      val last7List = last7Keys.map { key -> byDate[key] ?: DailyProgress(dateKey = key) }
      val last30List = last30Keys.map { key -> byDate[key] ?: DailyProgress(dateKey = key) }

      IbadatSummaryStats(
        today = today,
        todayPrayersCompleted = countPrayers(today),
        weeklyPrayersCompleted = last7List.sumOf(::countPrayers),
        weeklyAdhkarTotal = last7List.sumOf { it.adhkarCompletedCount },
        weeklyDuasTotal = last7List.sumOf { it.duasReadCount },
        weeklyHadithsTotal = last7List.sumOf { it.hadithsReadCount },
        monthlyPrayersCompleted = last30List.sumOf(::countPrayers),
        monthlyAdhkarTotal = last30List.sumOf { it.adhkarCompletedCount },
        monthlyDuasTotal = last30List.sumOf { it.duasReadCount },
        monthlyHadithsTotal = last30List.sumOf { it.hadithsReadCount },
        streakDays = computeStreak(byDate, todayKey),
        last7Days = last7List,
      )
    }
  }

  suspend fun togglePrayer(prayer: ObligatoryPrayer, dateKey: String = IslamicCalendarAndPrayer.getTodayDateKey()) {
    val cur = dao.getByDateOnce(dateKey) ?: DailyProgress(dateKey = dateKey)
    val updated = when (prayer) {
      ObligatoryPrayer.FAJR -> cur.copy(fajrPrayed = !cur.fajrPrayed)
      ObligatoryPrayer.DHUHR -> cur.copy(dhuhrPrayed = !cur.dhuhrPrayed)
      ObligatoryPrayer.ASR -> cur.copy(asrPrayed = !cur.asrPrayed)
      ObligatoryPrayer.MAGHRIB -> cur.copy(maghribPrayed = !cur.maghribPrayed)
      ObligatoryPrayer.ISHA -> cur.copy(ishaPrayed = !cur.ishaPrayed)
    }.copy(updatedAt = System.currentTimeMillis())
    dao.upsert(updated)
  }

  suspend fun setPrayerStatus(
    prayer: ObligatoryPrayer,
    completed: Boolean,
    dateKey: String = IslamicCalendarAndPrayer.getTodayDateKey(),
  ) {
    val cur = dao.getByDateOnce(dateKey) ?: DailyProgress(dateKey = dateKey)
    val updated = when (prayer) {
      ObligatoryPrayer.FAJR -> cur.copy(fajrPrayed = completed)
      ObligatoryPrayer.DHUHR -> cur.copy(dhuhrPrayed = completed)
      ObligatoryPrayer.ASR -> cur.copy(asrPrayed = completed)
      ObligatoryPrayer.MAGHRIB -> cur.copy(maghribPrayed = completed)
      ObligatoryPrayer.ISHA -> cur.copy(ishaPrayed = completed)
    }.copy(updatedAt = System.currentTimeMillis())
    dao.upsert(updated)
  }

  suspend fun incrementAdhkar(delta: Int = 1, dateKey: String = IslamicCalendarAndPrayer.getTodayDateKey()) {
    val cur = dao.getByDateOnce(dateKey) ?: DailyProgress(dateKey = dateKey)
    dao.upsert(
      cur.copy(
        adhkarCompletedCount = (cur.adhkarCompletedCount + delta).coerceAtLeast(0),
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun incrementDuaRead(delta: Int = 1, dateKey: String = IslamicCalendarAndPrayer.getTodayDateKey()) {
    val cur = dao.getByDateOnce(dateKey) ?: DailyProgress(dateKey = dateKey)
    dao.upsert(
      cur.copy(
        duasReadCount = (cur.duasReadCount + delta).coerceAtLeast(0),
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun incrementHadithRead(delta: Int = 1, dateKey: String = IslamicCalendarAndPrayer.getTodayDateKey()) {
    val cur = dao.getByDateOnce(dateKey) ?: DailyProgress(dateKey = dateKey)
    dao.upsert(
      cur.copy(
        hadithsReadCount = (cur.hadithsReadCount + delta).coerceAtLeast(0),
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  companion object {
    fun countPrayers(p: DailyProgress): Int = listOf(
      p.fajrPrayed,
      p.dhuhrPrayed,
      p.asrPrayed,
      p.maghribPrayed,
      p.ishaPrayed,
    ).count { it }

    fun hasActivity(p: DailyProgress?): Boolean {
      if (p == null) return false
      return countPrayers(p) > 0 || p.adhkarCompletedCount > 0 || p.duasReadCount > 0 || p.hadithsReadCount > 0
    }

    private fun recentDateKeys(days: Int): List<String> {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      val cal = Calendar.getInstance()
      cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
      return buildList {
        repeat(days) {
          add(sdf.format(cal.time))
          cal.add(Calendar.DAY_OF_YEAR, 1)
        }
      }
    }

    internal fun computeStreak(byDate: Map<String, DailyProgress>, todayKey: String): Int {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      val cal = Calendar.getInstance()
      var streak = 0
      // If today has no activity yet, allow streak starting from yesterday so yesterday's streak isn't lost at midnight
      if (!hasActivity(byDate[todayKey])) {
        cal.add(Calendar.DAY_OF_YEAR, -1)
      }
      for (i in 0 until 365) {
        val key = sdf.format(cal.time)
        if (hasActivity(byDate[key])) {
          streak++
          cal.add(Calendar.DAY_OF_YEAR, -1)
        } else {
          break
        }
      }
      return streak
    }
  }
}
