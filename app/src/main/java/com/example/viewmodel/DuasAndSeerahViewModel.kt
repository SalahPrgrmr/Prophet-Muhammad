package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ProphetMuhammadApp
import com.example.data.local.BookmarkEntity
import com.example.data.local.UserRecordsDao
import com.example.data.model.BookmarkItemType
import com.example.data.model.DuaCategory
import com.example.data.model.DuaSituation
import com.example.data.model.SeerahChapter
import com.example.data.seed.DuasSeedData
import com.example.data.seed.SeerahSeedData
import com.example.service.ArabicTtsManager
import com.example.service.TtsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DuasUiState(
  val query: String = "",
  val selectedCategory: DuaCategory = DuaCategory.ALL,
  val filteredDuas: List<DuaSituation> = DuasSeedData.allDuas,
  val selectedDua: DuaSituation? = null,
  val bookmarkedKeys: Set<String> = emptySet(),
  val smartSuggestions: List<String> = listOf(
    "ماذا أدعو عند الحزن؟",
    "دعاء الخوف والقلق",
    "دعاء السفر",
    "دعاء قضاء الدين",
    "دعاء المريض",
    "دعاء الاستخارة",
  ),
)

class DuasViewModel(
  private val userRecordsDao: UserRecordsDao,
  private val settingsDataStore: com.example.data.local.SettingsDataStore,
  private val ibadatProgressRepository: com.example.data.repository.IbadatProgressRepository,
  val ttsManager: ArabicTtsManager,
) : ViewModel() {

  private val queryFlow = MutableStateFlow("")
  private val categoryFlow = MutableStateFlow(DuaCategory.ALL)
  private val selectedDuaFlow = MutableStateFlow<DuaSituation?>(null)
  private val trackedDuasSession = mutableSetOf<String>()

  val ttsState: StateFlow<TtsUiState> = ttsManager.state
  val settings: StateFlow<com.example.data.local.UserSettings> = settingsDataStore.settingsState

  val uiState: StateFlow<DuasUiState> = combine(
    queryFlow,
    categoryFlow,
    selectedDuaFlow,
    userRecordsDao.observeAllBookmarks(),
  ) { q, cat, sel, bookmarks ->
    val trimmed = q.trim()
    val cleanedQuery = trimmed
      .removePrefix("ماذا أدعو عند")
      .removePrefix("دعاء")
      .replace("؟", "")
      .trim()

    val filtered = DuasSeedData.allDuas.filter { dua ->
      val catMatch = cat == DuaCategory.ALL || dua.category == cat
      val qMatch = cleanedQuery.isEmpty() ||
        dua.titleAr.contains(cleanedQuery, ignoreCase = true) ||
        dua.description.contains(cleanedQuery, ignoreCase = true) ||
        dua.duaText.contains(cleanedQuery, ignoreCase = true) ||
        dua.emotionTags.any { tag -> cleanedQuery.contains(tag) || tag.contains(cleanedQuery) }
      catMatch && qMatch
    }
    val duaKeys = bookmarks.filter { it.itemType == BookmarkItemType.DUA.name }.map { it.itemKey }.toSet()
    DuasUiState(
      query = q,
      selectedCategory = cat,
      filteredDuas = filtered,
      selectedDua = sel,
      bookmarkedKeys = duaKeys,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DuasUiState())

  fun updateQuery(q: String) {
    queryFlow.value = q
  }

  fun selectCategory(category: DuaCategory) {
    categoryFlow.value = category
  }

  fun selectDuaById(id: String?) {
    if (id == null) {
      selectedDuaFlow.value = null
    } else {
      val found = DuasSeedData.allDuas.firstOrNull { it.id == id }
      selectDua(found)
    }
  }

  fun selectDua(dua: DuaSituation?) {
    selectedDuaFlow.value = dua
    if (dua != null && trackedDuasSession.add(dua.id)) {
      viewModelScope.launch {
        ibadatProgressRepository.incrementDuaRead(1)
      }
    }
  }

  fun toggleBookmark(dua: DuaSituation, folderName: String = "عام") {
    viewModelScope.launch {
      val exists = uiState.value.bookmarkedKeys.contains(dua.id)
      if (exists) {
        userRecordsDao.deleteBookmarkByKey(BookmarkItemType.DUA.name, dua.id)
      } else {
        userRecordsDao.insertBookmark(
          BookmarkEntity(
            itemType = BookmarkItemType.DUA.name,
            itemKey = dua.id,
            folderName = folderName,
            titleAr = dua.titleAr,
            snippetAr = dua.duaText,
            referenceAr = dua.duaReference,
          )
        )
      }
    }
  }
}

class SeerahViewModel(
  private val userRecordsDao: UserRecordsDao,
  private val settingsDataStore: com.example.data.local.SettingsDataStore,
  val ttsManager: ArabicTtsManager,
) : ViewModel() {

  private val selectedChapterSlug = MutableStateFlow<String?>(null)
  val chapters: List<SeerahChapter> = SeerahSeedData.chapters
  val ttsState: StateFlow<TtsUiState> = ttsManager.state
  val settings: StateFlow<com.example.data.local.UserSettings> = settingsDataStore.settingsState

  val selectedChapter: StateFlow<SeerahChapter?> = selectedChapterSlug.combine(
    userRecordsDao.observeAllBookmarks()
  ) { slug, _ ->
    slug?.let { s -> chapters.firstOrNull { it.slug == s } }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val bookmarkedSlugs: StateFlow<Set<String>> = userRecordsDao.observeAllBookmarks()
    .combine(selectedChapterSlug) { list, _ ->
      list.filter { it.itemType == BookmarkItemType.SEERAH.name }.map { it.itemKey }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

  fun openChapter(slug: String?) {
    selectedChapterSlug.value = slug
  }

  fun toggleBookmark(chapter: SeerahChapter) {
    viewModelScope.launch {
      if (bookmarkedSlugs.value.contains(chapter.slug)) {
        userRecordsDao.deleteBookmarkByKey(BookmarkItemType.SEERAH.name, chapter.slug)
      } else {
        userRecordsDao.insertBookmark(
          BookmarkEntity(
            itemType = BookmarkItemType.SEERAH.name,
            itemKey = chapter.slug,
            folderName = "السيرة النبوية",
            titleAr = chapter.titleAr,
            snippetAr = chapter.summaryAr,
            referenceAr = chapter.sourcesAr,
          )
        )
      }
    }
  }
}

class AppViewModelFactory(private val app: ProphetMuhammadApp) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    return when {
      modelClass.isAssignableFrom(DuasViewModel::class.java) ->
        DuasViewModel(
          userRecordsDao = app.database.userRecordsDao(),
          settingsDataStore = app.settingsDataStore,
          ibadatProgressRepository = app.ibadatProgressRepository,
          ttsManager = app.ttsManager,
        ) as T
      modelClass.isAssignableFrom(SeerahViewModel::class.java) ->
        SeerahViewModel(app.database.userRecordsDao(), app.settingsDataStore, app.ttsManager) as T
      modelClass.isAssignableFrom(QuranViewModel::class.java) ->
        QuranViewModel(
          quranRepository = app.quranRepository,
          surahBenefitsRepository = app.surahBenefitsRepository,
          userRecordsDao = app.database.userRecordsDao(),
          settingsDataStore = app.settingsDataStore,
          audioPlayer = app.quranAudioPlayer,
        ) as T
      modelClass.isAssignableFrom(HadithViewModel::class.java) ->
        HadithViewModel(
          hadithRepository = app.hadithRepository,
          userRecordsDao = app.database.userRecordsDao(),
          settingsDataStore = app.settingsDataStore,
          ibadatProgressRepository = app.ibadatProgressRepository,
          ttsManager = app.ttsManager,
        ) as T
      modelClass.isAssignableFrom(HomeAndSearchViewModel::class.java) ->
        HomeAndSearchViewModel(app.quranRepository, app.hadithRepository, app.database.userRecordsDao(), app.settingsDataStore) as T
      modelClass.isAssignableFrom(IbadatViewModel::class.java) ->
        IbadatViewModel(
          ibadatProgressRepository = app.ibadatProgressRepository,
          userRecordsDao = app.database.userRecordsDao(),
          settingsDataStore = app.settingsDataStore,
          ttsManager = app.ttsManager,
        ) as T
      modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
        SettingsViewModel(
          appContext = app.applicationContext,
          settingsDataStore = app.settingsDataStore,
          ttsManager = app.ttsManager,
          userRecordsDao = app.database.userRecordsDao(),
          dailyProgressDao = app.database.dailyProgressDao(),
          cacheAdminDao = app.database.cacheAdminDao(),
        ) as T
      else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
