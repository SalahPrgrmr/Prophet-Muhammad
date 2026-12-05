package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.CachedSurahBenefitEntity
import com.example.data.local.DailyProgress
import com.example.data.model.AyahItem
import com.example.data.repository.HadithRepository
import com.example.data.repository.IbadatProgressRepository
import com.example.data.repository.QuranRepository
import com.example.data.repository.SurahBenefitsRepository
import com.example.data.seed.AdhkarCategory
import com.example.data.seed.AdhkarSeedData
import com.example.service.AdhanMuezzinOption
import com.example.service.QuranPlayerState
import com.example.ui.components.BasmalahHeader
import com.example.ui.screens.RealMushafPageContent
import com.example.ui.screens.settings.ReciterAudioQualitySection
import com.example.ui.theme.ProphetMuhammadTheme
import com.example.viewmodel.QuranReaderUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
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

  @get:Rule
  val composeTestRule = createComposeRule()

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

  @Test
  fun `compact surah header places basmalah in header without repeating surah name`() {
    composeTestRule.setContent {
      ProphetMuhammadTheme {
        BasmalahHeader(
          revelationType = "مدنية",
          ayahCount = 286,
          showBasmalah = true,
          compact = true,
        )
      }
    }

    composeTestRule.onNodeWithTag("surah_compact_header").assertIsDisplayed()
    composeTestRule.onNodeWithText("مدنية • ٢٨٦ آية").assertIsDisplayed()
    composeTestRule.onNodeWithText("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ").assertIsDisplayed()
    composeTestRule.onNodeWithText("سورة البقرة").assertDoesNotExist()
  }

  @Test
  fun `compact surah header for at-tawbah renders metadata only without basmalah or surah name`() {
    composeTestRule.setContent {
      ProphetMuhammadTheme {
        BasmalahHeader(
          revelationType = "مدنية",
          ayahCount = 129,
          showBasmalah = false,
          compact = true,
        )
      }
    }

    composeTestRule.onNodeWithText("مدنية • ١٢٩ آية").assertIsDisplayed()
    composeTestRule.onNodeWithText("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ").assertDoesNotExist()
    composeTestRule.onNodeWithText("سورة التوبة").assertDoesNotExist()
  }

  @Test
  fun `stripLeadingBasmalahFromAyah1 cuts basmalah from ayah 1 only and preserves surah 1, 9, and 27 ayah 30`() {
    assertEquals(
      "الٓمٓ",
      com.example.util.ArabicTextFormatter.stripLeadingBasmalahFromAyah1(
        surahNumber = 2,
        ayahNumberInSurah = 1,
        rawText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ الٓمٓ",
      ),
    )

    assertEquals(
      "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
      com.example.util.ArabicTextFormatter.stripLeadingBasmalahFromAyah1(
        surahNumber = 1,
        ayahNumberInSurah = 1,
        rawText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
      ),
    )

    assertEquals(
      "بَرَآءَةٌ مِّنَ ٱللَّهِ وَرَسُولِهِۦٓ",
      com.example.util.ArabicTextFormatter.stripLeadingBasmalahFromAyah1(
        surahNumber = 9,
        ayahNumberInSurah = 1,
        rawText = "بَرَآءَةٌ مِّنَ ٱللَّهِ وَرَسُولِهِۦٓ",
      ),
    )

    assertEquals(
      "طسٓ ۚ تِلْكَ ءَايَٰتُ ٱلْقُرْءَانِ",
      com.example.util.ArabicTextFormatter.stripLeadingBasmalahFromAyah1(
        surahNumber = 27,
        ayahNumberInSurah = 1,
        rawText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ طسٓ ۚ تِلْكَ ءَايَٰتُ ٱلْقُرْءَانِ",
      ),
    )

    val naml30 = "إِنَّهُۥ مِن سُلَيْمَٰنَ وَإِنَّهُۥ بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
    assertEquals(
      naml30,
      com.example.util.ArabicTextFormatter.stripLeadingBasmalahFromAyah1(
        surahNumber = 27,
        ayahNumberInSurah = 30,
        rawText = naml30,
      ),
    )
  }

  @Test
  fun `quran audio url resolution honors preferred quality bitrate across reciters`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.getInstance(context)
    val repo = QuranRepository(context, db.quranDao())

    val alafasy64 = repo.getAyahAudioUrlOrPath("ar.alafasy", 1, 1, 1, preferredKbps = 64)
    val alafasy128 = repo.getAyahAudioUrlOrPath("ar.alafasy", 1, 1, 1, preferredKbps = 128)
    assertTrue(alafasy64.contains("Alafasy_64kbps"))
    assertTrue(alafasy128.contains("Alafasy_128kbps"))

    val abdulBasit64 = repo.getAyahAudioUrlOrPath("ar.abdulbasitmurattal", 2, 1, 8, preferredKbps = 64)
    val abdulBasit192 = repo.getAyahAudioUrlOrPath("ar.abdulbasitmurattal", 2, 1, 8, preferredKbps = 192)
    val abdulBasit320 = repo.getAyahAudioUrlOrPath("ar.abdulbasitmurattal", 2, 1, 8, preferredKbps = 320)
    assertTrue(abdulBasit64.contains("Abdul_Basit_Murattal_64kbps"))
    assertTrue(abdulBasit192.contains("Abdul_Basit_Murattal_192kbps"))
    assertTrue(abdulBasit320.contains("Abdul_Basit_Murattal_192kbps"))

    val sudais64 = repo.getAyahAudioUrlOrPath("ar.abdurrahmaansudais", 1, 2, 2, preferredKbps = 64)
    val sudais192 = repo.getAyahAudioUrlOrPath("ar.abdurrahmaansudais", 1, 2, 2, preferredKbps = 192)
    assertTrue(sudais64.contains("Abdurrahmaan_As-Sudais_64kbps"))
    assertTrue(sudais192.contains("Abdurrahmaan_As-Sudais_192kbps"))

    assertFalse(repo.shouldPreferFullSurahForQuality("saad_ghamdi", 64))
    assertTrue(repo.shouldPreferFullSurahForQuality("saad_ghamdi", 128))
    assertTrue(repo.shouldPreferFullSurahForQuality("khalid_jaleel", 64))
  }

  @Test
  fun `real mushaf fits dense page inside viewport and flips next on swipeRight and prev on swipeLeft`() {
    val page1Ayahs = listOf(
      AyahItem(2, 1, 8, "الٓمٓ", "الم", page = 2, juz = 1, hizbQuarter = 1),
      AyahItem(2, 2, 9, "ذَٰلِكَ ٱلْكِتَٰبُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ", "ذلك الكتاب", page = 2, juz = 1, hizbQuarter = 1),
    )
    val page2Ayahs = (3..17).map { num ->
      AyahItem(
        surahNumber = 2,
        ayahNumberInSurah = num,
        globalNumber = 7 + num,
        textUthmani = "وَبِٱلْءَاخِرَةِ هُمْ يُوقِنُونَ أُو۟لَٰٓئِكَ عَلَىٰ هُدًى مِّن رَّبِّهِمْ وَأُو۟لَٰٓئِكَ هُمُ ٱلْمُفْلِحُونَ",
        textSimple = "وبالاخرة هم يوقنون",
        page = 3,
        juz = 1,
        hizbQuarter = 1,
      )
    }
    val allPages = listOf(2 to page1Ayahs, 3 to page2Ayahs)

    composeTestRule.setContent {
      ProphetMuhammadTheme {
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
        HorizontalPager(
          state = pagerState,
          modifier = Modifier
            .fillMaxWidth()
            .height(540.dp)
            .testTag("mushaf_pager_test"),
        ) { idx ->
          val (pgNum, pgAyahs) = allPages[idx]
          RealMushafPageContent(
            surahNameAr = "البقرة",
            revelationType = "مدنية",
            ayahCount = 286,
            surahNumber = 2,
            pageIndex = idx,
            totalPages = 2,
            pageNumber = pgNum,
            pageAyahs = pgAyahs,
            state = QuranReaderUiState(surahNumber = 2, surahNameAr = "البقرة", revelationType = "مدنية", ayahCount = 286),
            playerState = QuranPlayerState(),
            readingMarkerSurah = 0,
            readingMarkerAyah = 0,
            fontFamily = FontFamily.Serif,
            fontSizeSp = 22,
            lineHeightMultiplier = 1.55f,
            goldAccent = Color(0xFFC59B27),
            onTapAyah = {},
            onPrevPage = {},
            onNextPage = {},
            onPrevSurah = {},
            onNextSurah = {},
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("real_mushaf_page_2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mushaf_next_btn").assertIsDisplayed()

    // Swiping left-to-right (swipeRight) turns forward to page 3 in RTL Arabic book reading
    composeTestRule.onNodeWithTag("mushaf_pager_test").performTouchInput { swipeRight() }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("real_mushaf_page_3").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mushaf_prev_btn").assertIsDisplayed()

    // Swiping right-to-left (swipeLeft) returns to previous page 2
    composeTestRule.onNodeWithTag("mushaf_pager_test").performTouchInput { swipeLeft() }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("real_mushaf_page_2").assertIsDisplayed()
  }

  @Test
  fun `audio quality selector renders all internet speed tiers and updates selection`() {
    var selectedQuality = 128
    composeTestRule.setContent {
      ProphetMuhammadTheme {
        var quality by remember { mutableIntStateOf(128) }
        Column {
          ReciterAudioQualitySection(
            selectedQualityKbps = quality,
            onSelectQuality = {
              quality = it
              selectedQuality = it
            },
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("settings_quality_64").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_quality_128").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_quality_192").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_quality_320").assertIsDisplayed()

    composeTestRule.onNodeWithTag("settings_quality_192").performClick()
    composeTestRule.waitForIdle()
    assertEquals(192, selectedQuality)
  }

  @Test
  fun `changing audio quality while playing or buffered preserves exact surah, ayah, repeat iteration, and offset`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val activeNet = cm.activeNetwork
    if (activeNet != null) {
      val caps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
      org.robolectric.Shadows.shadowOf(caps).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
      org.robolectric.Shadows.shadowOf(cm).setNetworkCapabilities(activeNet, caps)
    }

    val db = AppDatabase.getInstance(context)
    val repo = QuranRepository(context, db.quranDao())
    val audioPlayer = com.example.service.QuranAudioPlayer(context, repo)

    try {
      val ayahs = (1..10).map { num ->
        AyahItem(
          surahNumber = 2,
          ayahNumberInSurah = num,
          globalNumber = 7 + num,
          textUthmani = "آية $num",
          textSimple = "آية $num",
          page = 2,
          juz = 1,
          hizbQuarter = 1,
        )
      }

      // Repeat each ayah 2 times and start on Ayah 6 at 128 kbps
      audioPlayer.syncOptions(
        repeatSurah = false,
        autoNextSurah = true,
        ayahRepeatCount = 2,
        playbackSpeed = 1.0f,
        downloadQualityKbps = 128,
      )
      audioPlayer.playSurahFromAyah(
        surahNumber = 2,
        ayahList = ayahs,
        startAyahInSurah = 6,
        reciterId = "ar.alafasy",
      )

      // Pump Main looper & background IO coroutine so ExoPlayer receives the playlist
      val deadlineMs = System.currentTimeMillis() + 5000L
      while (audioPlayer.exoPlayer.mediaItemCount == 0 && System.currentTimeMillis() < deadlineMs) {
        Thread.sleep(20L)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      }

      assertEquals(20, audioPlayer.exoPlayer.mediaItemCount)
      // Index for Ayah 6 (0-based 5 * 2 repeats = 10)
      assertEquals(10, audioPlayer.exoPlayer.currentMediaItemIndex)
      assertEquals(6, audioPlayer.state.value.currentAyahInSurah)
      assertEquals(128, audioPlayer.state.value.qualityKbps)
      val firstUri = audioPlayer.exoPlayer.getMediaItemAt(10).localConfiguration?.uri.toString()
      assertTrue("Expected 128kbps URL, got $firstUri", firstUri.contains("Alafasy_128kbps/002006.mp3"))

      // Advance to the 2nd repeat iteration of Ayah 6 (index 11) and seek to 4250ms inside that ayah
      audioPlayer.exoPlayer.seekTo(11, 4250L)
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      assertEquals(11, audioPlayer.exoPlayer.currentMediaItemIndex)

      // Switch quality from 128 -> 64 kbps mid-recitation
      audioPlayer.syncOptions(
        repeatSurah = false,
        autoNextSurah = true,
        ayahRepeatCount = 2,
        playbackSpeed = 1.0f,
        downloadQualityKbps = 64,
      )

      val switchDeadlineMs = System.currentTimeMillis() + 5000L
      while (System.currentTimeMillis() < switchDeadlineMs) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val itemUri = if (audioPlayer.exoPlayer.mediaItemCount > 11) {
          audioPlayer.exoPlayer.getMediaItemAt(11).localConfiguration?.uri?.toString().orEmpty()
        } else {
          ""
        }
        if (itemUri.contains("Alafasy_64kbps/002006.mp3")) break
        Thread.sleep(20L)
      }

      assertEquals(2, audioPlayer.state.value.surahNumber)
      assertEquals(6, audioPlayer.state.value.currentAyahInSurah)
      assertEquals(2, audioPlayer.state.value.currentAyahRepeatIteration)
      assertEquals(64, audioPlayer.state.value.qualityKbps)
      assertEquals(11, audioPlayer.exoPlayer.currentMediaItemIndex)
      assertEquals(4250L, audioPlayer.state.value.positionMs)
      val switchedUri = audioPlayer.exoPlayer.getMediaItemAt(11).localConfiguration?.uri.toString()
      assertTrue("Expected 64kbps URL at Ayah 6, got $switchedUri", switchedUri.contains("Alafasy_64kbps/002006.mp3"))

      // Rapid second quality switch (64 -> 192 kbps) while still buffering must STILL hold Ayah 6 & repeat 2
      audioPlayer.syncOptions(
        repeatSurah = false,
        autoNextSurah = true,
        ayahRepeatCount = 2,
        playbackSpeed = 1.0f,
        downloadQualityKbps = 192,
      )

      val rapidDeadlineMs = System.currentTimeMillis() + 5000L
      while (System.currentTimeMillis() < rapidDeadlineMs) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val itemUri = if (audioPlayer.exoPlayer.mediaItemCount > 11) {
          audioPlayer.exoPlayer.getMediaItemAt(11).localConfiguration?.uri?.toString().orEmpty()
        } else {
          ""
        }
        if (itemUri.contains("002006.mp3") && audioPlayer.state.value.qualityKbps == 192) break
        Thread.sleep(20L)
      }

      assertEquals(6, audioPlayer.state.value.currentAyahInSurah)
      assertEquals(2, audioPlayer.state.value.currentAyahRepeatIteration)
      assertEquals(192, audioPlayer.state.value.qualityKbps)
      assertEquals(11, audioPlayer.exoPlayer.currentMediaItemIndex)
    } finally {
      audioPlayer.release()
    }
  }
}
