package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.CachedSurahBenefitEntity
import com.example.data.local.DailyProgress
import com.example.data.repository.HadithRepository
import com.example.data.repository.IbadatProgressRepository
import com.example.data.repository.SurahBenefitsRepository
import com.example.data.seed.AdhkarCategory
import com.example.data.seed.AdhkarSeedData
import com.example.service.AdhanMuezzinOption
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhaseFeaturesTest {

  private fun hasLatinLetters(text: String): Boolean = text.any { it in 'a'..'z' || it in 'A'..'Z' }

  @Test
  fun `hadith chapters resolve to authentic Arabic without English across all 8 books`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.getInstance(context)
    val repo = HadithRepository(context, db.hadithDao())

    val books = listOf("bukhari", "muslim", "abudawud", "tirmidhi", "nasai", "ibnmajah", "nawawi", "malik")
    books.forEach { bookId ->
      val resolved = repo.resolveSectionTitleAr(bookId, 1, "Book of Faith")
      assertTrue("Expected non-blank Arabic title for $bookId", resolved.isNotBlank())
      assertFalse("Expected no English letters in $bookId title: $resolved", hasLatinLetters(resolved))
    }

    // Even if API returns raw English for an unmapped section number, fallback must stay Arabic
    val fallback = repo.resolveSectionTitleAr("bukhari", 999, "The Book of Something English")
    assertEquals("الباب رقم 999", fallback)
    assertFalse(hasLatinLetters(fallback))
  }

  @Test
  fun `adhkar filter supports categories and essential-only toggle`() {
    val all = AdhkarSeedData.filterAdhkar(AdhkarCategory.ALL, essentialOnly = false)
    val essential = AdhkarSeedData.filterAdhkar(AdhkarCategory.ALL, essentialOnly = true)
    assertTrue(all.isNotEmpty())
    assertTrue(essential.isNotEmpty())
    assertTrue(essential.size <= all.size)
    assertTrue(essential.all { it.isEssential })

    val morning = AdhkarSeedData.filterAdhkar(AdhkarCategory.MORNING, essentialOnly = false)
    assertTrue(morning.isNotEmpty())
    assertTrue(morning.all { it.category == AdhkarCategory.MORNING })

    val popupDhikr = AdhkarSeedData.pickPopupDhikr(essentialOnly = true, seed = 42)
    assertTrue(popupDhikr.isEssential)
  }

  @Test
  fun `ibadat progress counts prayers and streak across consecutive days`() {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val todayKey = sdf.format(cal.time)
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val yesterdayKey = sdf.format(cal.time)
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val twoDaysAgoKey = sdf.format(cal.time)

    val todayProgress = DailyProgress(
      dateKey = todayKey,
      fajrPrayed = true,
      dhuhrPrayed = true,
      asrPrayed = true,
      maghribPrayed = false,
      ishaPrayed = true,
      adhkarCompletedCount = 2,
    )
    assertEquals(4, IbadatProgressRepository.countPrayers(todayProgress))
    assertTrue(IbadatProgressRepository.hasActivity(todayProgress))
    assertFalse(IbadatProgressRepository.hasActivity(DailyProgress(dateKey = todayKey)))

    val map = mapOf(
      todayKey to todayProgress,
      yesterdayKey to DailyProgress(dateKey = yesterdayKey, fajrPrayed = true),
      twoDaysAgoKey to DailyProgress(dateKey = twoDaysAgoKey, hadithsReadCount = 1),
    )
    assertEquals(3, IbadatProgressRepository.computeStreak(map, todayKey))
  }

  @Test
  fun `adhan muezzin lookup resolves bundled and custom options safely`() {
    assertEquals(AdhanMuezzinOption.MAKKAH, AdhanMuezzinOption.fromId("unknown_id"))
    assertEquals(AdhanMuezzinOption.MADINAH, AdhanMuezzinOption.fromId("madinah"))
    assertEquals(AdhanMuezzinOption.CUSTOM, AdhanMuezzinOption.fromId("custom"))
  }

  @Test
  fun `surah benefits mvp bundles parse cleanly and room cache stores and clears entries`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.getInstance(context)
    val repo = SurahBenefitsRepository(context, db.surahBenefitDao())

    val mvpSurahs = listOf(1, 2, 3, 12, 18, 19, 21, 28, 38, 44, 49, 50, 67, 73, 89, 93, 94, 95, 96, 97)
    mvpSurahs.forEach { surahNum ->
      val meta = repo.getBadgeMeta(surahNum)
      assertTrue("Expected MVP surah $surahNum to be marked complete", meta.isComplete)
      val uiData = repo.observeSurahBenefits(surahNum).first()
      assertTrue("Expected non-blank revelation place for $surahNum", uiData.revelationPlace.isNotBlank())
      assertTrue("Expected at least 1 benefit/maqasid entry for $surahNum", uiData.benefits.isNotEmpty())
    }

    val pendingMeta = repo.getBadgeMeta(4)
    assertFalse(pendingMeta.isComplete)
    assertEquals(0, pendingMeta.storyCount)

    val stats = repo.computeCoverageStats()
    assertEquals(114, stats.totalSurahs)
    assertEquals(20, stats.mvpCompleteSurahs)
    assertEquals(94, stats.pendingSurahs)
    assertEquals(10, stats.surahsWithStories)
    assertTrue(stats.surahsWithHadithVirtues >= 10)
    println("SURAH_BENEFITS_STATS total=${stats.totalSurahs} mvp=${stats.mvpCompleteSurahs} stories=${stats.surahsWithStories} hadith=${stats.surahsWithHadithVirtues} pending=${stats.pendingSurahs}")

    // Verify Room v4 SurahBenefitDao roundtrip & cache clearing
    val entity = CachedSurahBenefitEntity(
      surahNumber = 4,
      revelationPlaceAr = "مدنية",
      revelationDetailsAr = "سورة النساء مدنية",
      surahIntroAr = "سورة مدنية تعنى بالأسرة والمواريث.",
      asbabAlNuzulJson = """[{"ayahs":[1],"reason":"نزلت في شأن الناس والرحم","source":"صحيح أسباب النزول"}]""",
      fetchedAt = System.currentTimeMillis(),
    )
    db.surahBenefitDao().upsert(entity)
    val observed = repo.observeSurahBenefits(4).first()
    assertTrue(observed.isCachedLocally)
    assertEquals(1, observed.asbabAlNuzul.size)

    db.cacheAdminDao().clearCachedSurahBenefits()
    val cleared = repo.observeSurahBenefits(4).first()
    assertFalse(cleared.isCachedLocally)
  }
}
