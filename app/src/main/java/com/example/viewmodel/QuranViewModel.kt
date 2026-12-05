package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.MemorizationProgressEntity
import com.example.data.local.PersonalNoteEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.UserRecordsDao
import com.example.data.model.AyahItem
import com.example.data.model.BookmarkItemType
import com.example.data.model.SurahBenefitBadgeMeta
import com.example.data.model.SurahBenefitsUiData
import com.example.data.repository.QuranRepository
import com.example.data.repository.SurahBenefitsRepository
import com.example.data.seed.QuranMetaSeedData
import com.example.service.QuranAudioPlayer
import com.example.service.QuranPlayerState
import com.example.ui.components.ShareCardGenerator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuranViewMode(val labelAr: String) {
  LIST("قائمة الآيات"),
  MUSHAF_PAGE("صفحة المصحف"),
  REAL_MUSHAF("مصحف حقيقي"),
}

data class QuranReaderUiState(
  val surahNumber: Int = 1,
  val surahNameAr: String = "الفَاتِحَة",
  val revelationType: String = "مكية",
  val ayahCount: Int = 7,
  val ayahs: List<AyahItem> = emptyList(),
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val viewMode: QuranViewMode = QuranViewMode.LIST,
  val selectedPageIndex: Int = 0,
  // Memorization mode
  val memorizationEnabled: Boolean = false,
  val hideFirstWordOnlyTest: Boolean = false,
  val revealedAyahNumbers: Set<Int> = emptySet(),
  val memorizationRepeatCount: Int = 1,
  // Tafsir & Notes sheet
  val activeTafsirAyah: AyahItem? = null,
  val primaryTafsirId: String = "ar-tafsir-ibn-kathir",
  val secondaryTafsirId: String = "ar-tafseer-al-saddi",
  val compareTafsirEnabled: Boolean = false,
  val showAllSchoolsMode: Boolean = false,
  val primaryTafsirText: String? = null,
  val secondaryTafsirText: String? = null,
  val allTafsirsMap: Map<String, String> = emptyMap(),
  val isTafsirLoading: Boolean = false,
  val tafsirError: String? = null,
  val activeAyahNote: String = "",
  // Download progress
  val downloadProgress: Float? = null,
  val downloadStatusMessage: String? = null,
  // Surah Benefits badge meta
  val surahBadgeMeta: SurahBenefitBadgeMeta = SurahBenefitBadgeMeta(1, false, 0, 0),
)

class QuranViewModel(
  private val quranRepository: QuranRepository,
  private val surahBenefitsRepository: SurahBenefitsRepository,
  private val userRecordsDao: UserRecordsDao,
  private val settingsDataStore: SettingsDataStore,
  val audioPlayer: QuranAudioPlayer,
) : ViewModel() {

  private var lastAppliedDefaultViewMode: String = settingsDataStore.settingsState.value.defaultQuranViewMode

  private val _uiState = MutableStateFlow(
    QuranReaderUiState(
      viewMode = runCatching { QuranViewMode.valueOf(lastAppliedDefaultViewMode) }
        .getOrDefault(QuranViewMode.LIST),
      surahBadgeMeta = surahBenefitsRepository.getBadgeMeta(1),
    )
  )
  val uiState: StateFlow<QuranReaderUiState> = _uiState.asStateFlow()

  val playerState: StateFlow<QuranPlayerState> = audioPlayer.state

  val downloadedAudio: StateFlow<List<DownloadedAudioEntity>> =
    quranRepository.observeDownloadedAudio()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val bookmarks: StateFlow<List<BookmarkEntity>> =
    userRecordsDao.observeAllBookmarks()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val memorizationProgress: StateFlow<List<MemorizationProgressEntity>> =
    userRecordsDao.observeMemorizationProgress()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val settings = settingsDataStore.settingsState

  private val benefitsLoadingFlow = MutableStateFlow(false)
  private val benefitsStatusFlow = MutableStateFlow<String?>(null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val surahBenefits: StateFlow<SurahBenefitsUiData> = combine(
    _uiState.map { it.surahNumber }.distinctUntilChanged().flatMapLatest { num ->
      surahBenefitsRepository.observeSurahBenefits(num)
    },
    benefitsLoadingFlow,
    benefitsStatusFlow,
  ) { data, isLoadingRemote, statusMsg ->
    data.copy(
      isLoadingNetwork = isLoadingRemote,
      networkStatusMessage = statusMsg,
    )
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    SurahBenefitsUiData(surahNumber = 1, surahNameAr = "الفاتحة", revelationPlace = "مكية"),
  )

  init {
    viewModelScope.launch {
      settingsDataStore.settingsState.collectLatest { s ->
        audioPlayer.syncOptions(
          repeatSurah = s.repeatSurahEnabled,
          autoNextSurah = s.autoPlayNextSurah,
          ayahRepeatCount = s.ayahRepeatCount,
          playbackSpeed = s.playbackSpeed,
          offlinePreferredReciterId = s.offlinePreferredReciterId,
          downloadQualityKbps = s.downloadQualityKbps,
        )
        if (s.defaultQuranViewMode != lastAppliedDefaultViewMode) {
          lastAppliedDefaultViewMode = s.defaultQuranViewMode
          val savedMode = runCatching { QuranViewMode.valueOf(s.defaultQuranViewMode) }.getOrNull()
          if (savedMode != null) {
            _uiState.update { it.copy(viewMode = savedMode) }
          }
        }
      }
    }
  }

  fun loadSurah(surahNumber: Int, targetAyah: Int = 1, respectReadingMarker: Boolean = true) {
    val meta = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1) ?: return
    val badgeMeta = surahBenefitsRepository.getBadgeMeta(surahNumber)
    benefitsStatusFlow.value = null
    _uiState.update {
      it.copy(
        surahNumber = surahNumber,
        surahNameAr = meta.nameAr,
        revelationType = meta.revelationType,
        ayahCount = meta.ayahCount,
        isLoading = true,
        errorMessage = null,
        revealedAyahNumbers = emptySet(),
        surahBadgeMeta = badgeMeta,
      )
    }
    viewModelScope.launch {
      val result = quranRepository.ensureSurahLoaded(surahNumber)
      val currentSettings = settingsDataStore.settingsFlow.first()
      result.fold(
        onSuccess = { ayahs ->
          val effectiveTargetAyah = if (targetAyah > 1) {
            targetAyah
          } else if (respectReadingMarker && currentSettings.readingMarkerSurah == surahNumber && currentSettings.readingMarkerAyah > 1) {
            currentSettings.readingMarkerAyah
          } else {
            1
          }
          val pageForTarget = ayahs.firstOrNull { it.ayahNumberInSurah == effectiveTargetAyah }?.page
            ?: meta.startPage
          val distinctPages = ayahs.map { it.page }.distinct()
          val pageIdx = distinctPages.indexOf(pageForTarget).coerceAtLeast(0)
          _uiState.update {
            it.copy(
              ayahs = ayahs,
              isLoading = false,
              errorMessage = null,
              selectedPageIndex = pageIdx,
            )
          }
          settingsDataStore.updateLastRead(surahNumber, effectiveTargetAyah, pageForTarget)
        },
        onFailure = {
          _uiState.update {
            it.copy(
              isLoading = false,
              errorMessage = "تعذر تحميل السورة. تأكد من الاتصال بالإنترنت ثم أعد المحاولة.",
            )
          }
        },
      )
    }
  }

  fun openAdjacentSurah(next: Boolean) {
    val curState = _uiState.value
    val target = if (next) (curState.surahNumber + 1).coerceAtMost(114) else (curState.surahNumber - 1).coerceAtLeast(1)
    if (target == curState.surahNumber) return
    val wasPlayingSurah = audioPlayer.state.value.surahNumber == curState.surahNumber &&
      (audioPlayer.state.value.isPlaying || audioPlayer.state.value.isBuffering)
    loadSurah(target, targetAyah = 1, respectReadingMarker = false)
    if (wasPlayingSurah) {
      viewModelScope.launch {
        val loaded = quranRepository.ensureSurahLoaded(target).getOrNull()
        val reciterId = settingsDataStore.settingsFlow.first().selectedReciterId
        if (!loaded.isNullOrEmpty()) {
          audioPlayer.playSurahFromAyah(target, loaded, 1, reciterId)
        }
      }
    }
  }

  fun setViewMode(mode: QuranViewMode) {
    lastAppliedDefaultViewMode = mode.name
    _uiState.update { it.copy(viewMode = mode) }
    viewModelScope.launch {
      settingsDataStore.updateDefaultQuranViewMode(mode.name)
    }
  }

  fun selectMushafPageIndex(index: Int) {
    _uiState.update { it.copy(selectedPageIndex = index.coerceAtLeast(0)) }
  }

  fun setReadingMarker(surahNumber: Int, ayahNumberInSurah: Int) {
    viewModelScope.launch {
      settingsDataStore.updateReadingMarker(surahNumber, ayahNumberInSurah)
    }
  }

  fun playFromAyah(ayahNumberInSurah: Int) {
    val s = settingsDataStore.settingsState.value
    val state = _uiState.value
    audioPlayer.playSurahFromAyah(
      surahNumber = state.surahNumber,
      ayahList = state.ayahs,
      startAyahInSurah = ayahNumberInSurah,
      reciterId = s.selectedReciterId,
    )
  }

  fun selectReciter(reciterId: String) {
    viewModelScope.launch {
      settingsDataStore.updateReciter(reciterId)
      val p = audioPlayer.state.value
      val state = _uiState.value
      if ((p.isPlaying || p.isMiniPlayerVisible) && state.ayahs.isNotEmpty()) {
        val currentAyah = p.currentAyahInSurah.takeIf { it > 0 } ?: 1
        audioPlayer.playSurahFromAyah(state.surahNumber, state.ayahs, currentAyah, reciterId)
      }
    }
  }

  fun toggleRepeatSurah() {
    val cur = settingsDataStore.settingsState.value.repeatSurahEnabled
    viewModelScope.launch { settingsDataStore.updateRepeatSurah(!cur) }
  }

  fun toggleAutoNextSurah() {
    val cur = settingsDataStore.settingsState.value.autoPlayNextSurah
    viewModelScope.launch { settingsDataStore.updateAutoNextSurah(!cur) }
  }

  fun setAyahRepeatCount(count: Int) {
    viewModelScope.launch { settingsDataStore.updateAyahRepeatCount(count) }
  }

  fun setPlaybackSpeed(speed: Float) {
    viewModelScope.launch { settingsDataStore.updatePlaybackSpeed(speed) }
  }

  fun setStreamingAudioQuality(kbps: Int) {
    val normalized = if (kbps in listOf(64, 128, 192, 320)) kbps else 128
    val s = settingsDataStore.settingsState.value
    audioPlayer.syncOptions(
      repeatSurah = s.repeatSurahEnabled,
      autoNextSurah = s.autoPlayNextSurah,
      ayahRepeatCount = s.ayahRepeatCount,
      playbackSpeed = s.playbackSpeed,
      offlinePreferredReciterId = s.offlinePreferredReciterId,
      downloadQualityKbps = normalized,
    )
    viewModelScope.launch {
      settingsDataStore.updateDownloadQualityKbps(normalized)
    }
  }

  fun playNextSurah() {
    audioPlayer.playNextSurah()
  }

  fun playPreviousSurah() {
    audioPlayer.playPreviousSurah()
  }

  fun playAdjacentSurahFromReader(next: Boolean) {
    val curSurah = _uiState.value.surahNumber
    val target = if (next) (curSurah + 1).coerceAtMost(114) else (curSurah - 1).coerceAtLeast(1)
    if (target == curSurah) return
    loadSurah(target, targetAyah = 1, respectReadingMarker = false)
    viewModelScope.launch {
      val loaded = quranRepository.ensureSurahLoaded(target).getOrNull()
      val reciterId = settingsDataStore.settingsFlow.first().selectedReciterId
      if (!loaded.isNullOrEmpty()) {
        audioPlayer.playSurahFromAyah(target, loaded, 1, reciterId)
      }
    }
  }

  fun shareAyahWithTafsir(context: Context, ayah: AyahItem) {
    val surahName = QuranMetaSeedData.surahs.getOrNull(ayah.surahNumber - 1)?.nameAr ?: _uiState.value.surahNameAr
    viewModelScope.launch {
      val tafsirIds = listOf(_uiState.value.primaryTafsirId, "ar-tafseer-al-saddi", "ar-tafsir-muyassar")
      var conciseTafsir: String? = null
      for (id in tafsirIds) {
        val loaded = quranRepository.getTafsirForAyah(id, ayah.surahNumber, ayah.ayahNumberInSurah).getOrNull()
        if (!loaded.isNullOrBlank() && !loaded.contains("غير متوفر")) {
          val editionName = QuranMetaSeedData.tafsirs.firstOrNull { it.id == id }?.nameAr ?: "التفسير"
          val trimmed = loaded.replace("\n", " ").trim().take(200).let {
            if (loaded.length > 200) "$it..." else it
          }
          conciseTafsir = "$editionName: $trimmed"
          break
        }
      }
      if (conciseTafsir == null) {
        conciseTafsir = "آية كريمة من سورة $surahName، تدعونا إلى التدبّر والعمل بهدايات القرآن الكريم."
      }
      ShareCardGenerator.shareRichCard(
        context = context,
        title = "سورة $surahName — الآية ${ayah.ayahNumberInSurah}",
        body = "﴿${ayah.textUthmani}﴾",
        tafsirOrExplanation = conciseTafsir,
        reference = "القرآن الكريم • سورة $surahName (${ayah.ayahNumberInSurah})",
      )
    }
  }

  fun shareSurahSummary(context: Context, surahNumber: Int = _uiState.value.surahNumber) {
    val meta = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1) ?: return
    val openingAyah = _uiState.value.ayahs.firstOrNull()?.textUthmani
      ?: QuranMetaSeedData.bundledAyahs[surahNumber]?.firstOrNull()?.textUthmani
      ?: "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
    ShareCardGenerator.shareRichCard(
      context = context,
      title = "سورة ${meta.nameAr}",
      body = "﴿$openingAyah﴾",
      tafsirOrExplanation = "سورة ${meta.revelationType} عدد آياتها ${meta.ayahCount} آية وتبدأ في الجزء ${meta.startJuz} (صفحة ${meta.startPage}).",
      reference = "القرآن الكريم • سورة ${meta.nameAr}",
    )
  }

  fun toggleMemorizationMode() {
    _uiState.update {
      it.copy(
        memorizationEnabled = !it.memorizationEnabled,
        revealedAyahNumbers = emptySet(),
      )
    }
  }

  fun toggleFirstWordTestMode() {
    _uiState.update { it.copy(hideFirstWordOnlyTest = !it.hideFirstWordOnlyTest) }
  }

  fun toggleRevealAyah(ayahNumber: Int) {
    _uiState.update { state ->
      val next = state.revealedAyahNumbers.toMutableSet()
      if (!next.add(ayahNumber)) next.remove(ayahNumber)
      state.copy(revealedAyahNumbers = next)
    }
  }

  fun saveMemorizationMilestone(surahNumber: Int, ayahNumber: Int) {
    viewModelScope.launch {
      val currentCount = memorizationProgress.value.firstOrNull { it.surahNumber == surahNumber }?.totalRepetitions ?: 0
      userRecordsDao.upsertMemorizationProgress(
        MemorizationProgressEntity(
          surahNumber = surahNumber,
          lastAyahMemorized = ayahNumber,
          totalRepetitions = currentCount + 1,
        )
      )
    }
  }

  fun openAyahSheet(ayah: AyahItem) {
    viewModelScope.launch {
      val s = settingsDataStore.settingsFlow.first()
      val note = userRecordsDao.getNote(BookmarkItemType.AYAH.name, "${ayah.surahNumber}:${ayah.ayahNumberInSurah}")
      _uiState.update {
        it.copy(
          activeTafsirAyah = ayah,
          primaryTafsirId = s.selectedTafsirId,
          secondaryTafsirId = s.secondaryTafsirId,
          allTafsirsMap = emptyMap(),
          activeAyahNote = note?.noteText.orEmpty(),
        )
      }
      loadTafsirsForActiveAyah()
    }
  }

  fun closeAyahSheet() {
    _uiState.update { it.copy(activeTafsirAyah = null) }
  }

  fun selectPrimaryTafsir(id: String) {
    _uiState.update { it.copy(primaryTafsirId = id, showAllSchoolsMode = false) }
    viewModelScope.launch {
      settingsDataStore.updateTafsirs(id, _uiState.value.secondaryTafsirId)
      loadTafsirsForActiveAyah()
    }
  }

  fun selectSecondaryTafsir(id: String) {
    _uiState.update { it.copy(secondaryTafsirId = id) }
    viewModelScope.launch {
      settingsDataStore.updateTafsirs(_uiState.value.primaryTafsirId, id)
      loadTafsirsForActiveAyah()
    }
  }

  fun toggleCompareTafsir() {
    _uiState.update { it.copy(compareTafsirEnabled = !it.compareTafsirEnabled, showAllSchoolsMode = false) }
    loadTafsirsForActiveAyah()
  }

  fun loadAllTafsirsForActiveAyah() {
    val ayah = _uiState.value.activeTafsirAyah ?: return
    _uiState.update { it.copy(showAllSchoolsMode = true, isTafsirLoading = true, tafsirError = null) }
    viewModelScope.launch {
      val allMap = quranRepository.getAllTafsirsForAyah(ayah.surahNumber, ayah.ayahNumberInSurah)
      _uiState.update {
        it.copy(
          isTafsirLoading = false,
          allTafsirsMap = allMap,
          tafsirError = if (allMap.isEmpty()) "تعذر جلب التفاسير، تحقق من الاتصال." else null,
        )
      }
    }
  }

  private fun loadTafsirsForActiveAyah() {
    val ayah = _uiState.value.activeTafsirAyah ?: return
    val pId = _uiState.value.primaryTafsirId
    val sId = _uiState.value.secondaryTafsirId
    val compare = _uiState.value.compareTafsirEnabled

    _uiState.update { it.copy(isTafsirLoading = true, tafsirError = null) }
    viewModelScope.launch {
      val pRes = quranRepository.getTafsirForAyah(pId, ayah.surahNumber, ayah.ayahNumberInSurah)
      val sRes = if (compare) {
        quranRepository.getTafsirForAyah(sId, ayah.surahNumber, ayah.ayahNumberInSurah)
      } else null

      _uiState.update {
        it.copy(
          isTafsirLoading = false,
          primaryTafsirText = pRes.getOrNull(),
          secondaryTafsirText = sRes?.getOrNull(),
          tafsirError = if (pRes.isFailure) "تعذر جلب التفسير، تحقق من الاتصال." else null,
        )
      }
    }
  }

  fun saveAyahNote(ayah: AyahItem, noteText: String) {
    viewModelScope.launch {
      val key = "${ayah.surahNumber}:${ayah.ayahNumberInSurah}"
      if (noteText.isBlank()) {
        userRecordsDao.deleteNote(BookmarkItemType.AYAH.name, key)
      } else {
        userRecordsDao.upsertNote(
          PersonalNoteEntity(
            itemType = BookmarkItemType.AYAH.name,
            itemKey = key,
            titleAr = "${_uiState.value.surahNameAr} (${ayah.ayahNumberInSurah})",
            noteText = noteText.trim(),
          )
        )
      }
      _uiState.update { it.copy(activeAyahNote = noteText.trim()) }
    }
  }

  fun toggleBookmarkAyah(ayah: AyahItem, folder: String = "القرآن الكريم") {
    viewModelScope.launch {
      val key = "${ayah.surahNumber}:${ayah.ayahNumberInSurah}"
      val exists = bookmarks.value.any { it.itemType == BookmarkItemType.AYAH.name && it.itemKey == key }
      if (exists) {
        userRecordsDao.deleteBookmarkByKey(BookmarkItemType.AYAH.name, key)
      } else {
        userRecordsDao.insertBookmark(
          BookmarkEntity(
            itemType = BookmarkItemType.AYAH.name,
            itemKey = key,
            folderName = folder,
            titleAr = "${_uiState.value.surahNameAr} — آية ${ayah.ayahNumberInSurah}",
            snippetAr = ayah.textUthmani,
            referenceAr = "سورة ${_uiState.value.surahNameAr}: ${ayah.ayahNumberInSurah}",
          )
        )
      }
    }
  }

  suspend fun estimateDownloadSizeBytes(
    surahNumber: Int,
    reciterCount: Int,
    qualityKbps: Int,
  ): Long = quranRepository.estimateSurahDownloadSizeBytes(surahNumber, reciterCount, qualityKbps)

  fun setDownloadQualityPreference(kbps: Int) {
    viewModelScope.launch { settingsDataStore.updateDownloadQualityKbps(kbps) }
  }

  fun downloadSurahForReciters(
    surahNumber: Int,
    reciterIds: List<String>,
    qualityKbps: Int,
  ) {
    viewModelScope.launch {
      settingsDataStore.updateDownloadQualityKbps(qualityKbps)
      val treeUri = settingsDataStore.settingsState.value.customDownloadTreeUri
      val total = reciterIds.size
      _uiState.update {
        it.copy(
          downloadProgress = 0.02f,
          downloadStatusMessage = if (total > 1) {
            "جاري تنزيل السورة لـ $total قرّاء بجودة ${qualityKbps}kbps..."
          } else {
            "جاري تنزيل السورة بجودة ${qualityKbps}kbps في مجلد Prophet-Mohammed..."
          },
        )
      }
      val res = quranRepository.downloadSurahForReciters(
        surahNumber = surahNumber,
        reciterIds = reciterIds,
        qualityKbps = qualityKbps,
        customTreeUri = treeUri,
      ) { doneCount, totalCount, fraction ->
        _uiState.update {
          it.copy(
            downloadProgress = fraction,
            downloadStatusMessage = if (totalCount > 1) {
              "جاري التنزيل: $doneCount / $totalCount قرّاء (${qualityKbps}kbps)"
            } else {
              "جاري تنزيل السورة (${(fraction * 100).toInt()}%)..."
            },
          )
        }
      }
      _uiState.update {
        it.copy(
          downloadProgress = null,
          downloadStatusMessage = res.fold(
            onSuccess = { okCount ->
              if (total > 1) {
                "تم تنزيل السورة لـ $okCount من أصل $total قارئاً داخل Prophet-Mohammed/${qualityKbps}kbps."
              } else {
                "تم تنزيل السورة للاستماع دون اتصال داخل Prophet-Mohammed/${qualityKbps}kbps."
              }
            },
            onFailure = { "فشل التنزيل، تحقق من الاتصال بالإنترنت ثم أعد المحاولة." },
          ),
        )
      }
    }
  }

  fun downloadCurrentSurahAudio() {
    val surahNumber = _uiState.value.surahNumber
    val s = settingsDataStore.settingsState.value
    downloadSurahForReciters(
      surahNumber = surahNumber,
      reciterIds = listOf(s.selectedReciterId),
      qualityKbps = s.downloadQualityKbps,
    )
  }

  fun deleteDownloadedSurah(surahNumber: Int, reciterId: String) {
    viewModelScope.launch {
      quranRepository.deleteDownloadedSurah(surahNumber, reciterId)
    }
  }

  fun clearDownloadMessage() {
    _uiState.update { it.copy(downloadStatusMessage = null) }
  }

  fun openSurahBenefits(surahNumber: Int = _uiState.value.surahNumber) {
    val current = surahBenefits.value
    if (current.surahNumber == surahNumber && current.isCachedLocally) {
      return
    }
    refreshSurahBenefits(surahNumber = surahNumber, forceRefresh = false)
  }

  fun refreshSurahBenefits(
    surahNumber: Int = _uiState.value.surahNumber,
    forceRefresh: Boolean = true,
  ) {
    viewModelScope.launch {
      benefitsLoadingFlow.value = true
      benefitsStatusFlow.value = null
      val res = surahBenefitsRepository.fetchAndCacheRemoteData(surahNumber, forceRefresh = forceRefresh)
      benefitsLoadingFlow.value = false
      benefitsStatusFlow.value = res.fold(
        onSuccess = {
          if (forceRefresh) "تم تحديث أسباب النزول ومعلومات السورة وحفظها محلياً." else null
        },
        onFailure = { err ->
          err.message ?: "تعذر جلب التحديث من المصادر، يتم عرض المحتوى المحلي المتاح."
        },
      )
    }
  }
}
