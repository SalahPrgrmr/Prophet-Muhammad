package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookmarkEntity
import com.example.data.local.PersonalNoteEntity
import com.example.data.local.UserRecordsDao
import com.example.data.model.BookmarkItemType
import com.example.data.model.HadithBookMeta
import com.example.data.model.HadithItem
import com.example.data.model.HadithNarratorProfile
import com.example.data.model.HadithSectionMeta
import com.example.data.repository.HadithRepository
import com.example.data.seed.HadithSeedData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HadithUiState(
  val books: List<HadithBookMeta> = HadithSeedData.books,
  val narrators: List<HadithNarratorProfile> = HadithSeedData.narrators,
  val activeMainTab: Int = 0, // 0 = 8 Books, 1 = Narrators & Commentaries Comparison
  val selectedCompareLeftId: String = "abu_hurayrah",
  val selectedCompareRightId: String = "aisha",
  val selectedBook: HadithBookMeta? = null,
  val sections: List<HadithSectionMeta> = emptyList(),
  val selectedSection: HadithSectionMeta? = null,
  val hadiths: List<HadithItem> = emptyList(),
  val isGlobalSearchMode: Boolean = false,
  val searchQuery: String = "",
  val gradeFilter: String = "الكل", // الكل, صحيح, حسن
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
)

class HadithViewModel(
  private val hadithRepository: HadithRepository,
  private val userRecordsDao: UserRecordsDao,
  private val settingsDataStore: com.example.data.local.SettingsDataStore,
  private val ibadatProgressRepository: com.example.data.repository.IbadatProgressRepository,
  val ttsManager: com.example.service.ArabicTtsManager,
) : ViewModel() {

  private val _uiState = MutableStateFlow(HadithUiState())
  val uiState: StateFlow<HadithUiState> = _uiState.asStateFlow()
  private val trackedHadithKeys = mutableSetOf<String>()

  val ttsState: StateFlow<com.example.service.TtsUiState> = ttsManager.state
  val settings: StateFlow<com.example.data.local.UserSettings> = settingsDataStore.settingsState

  val bookmarkedKeys: StateFlow<Set<String>> = userRecordsDao.observeAllBookmarks()
    .map { list -> list.filter { it.itemType == BookmarkItemType.HADITH.name }.map { it.itemKey }.toSet() }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

  fun markHadithRead(hadith: HadithItem) {
    val key = "${hadith.bookId}_${hadith.hadithNumber}"
    if (trackedHadithKeys.add(key)) {
      viewModelScope.launch {
        ibadatProgressRepository.incrementHadithRead(1)
      }
    }
  }

  fun speakHadith(hadith: HadithItem) {
    markHadithRead(hadith)
    val key = "hadith_${hadith.bookId}_${hadith.hadithNumber}"
    ttsManager.speakOrToggle(
      id = key,
      text = hadith.textAr,
      speed = settings.value.ttsSpeed,
      title = "${hadith.bookTitleAr} • حديث ${hadith.hadithNumber}",
    )
  }

  fun speakNarratorSample(narrator: HadithNarratorProfile) {
    val key = "narrator_${narrator.id}"
    ttsManager.speakOrToggle(
      id = key,
      text = "${narrator.nameAr}. ${narrator.sampleHadithAr}",
      speed = settings.value.ttsSpeed,
      title = "حديث عن ${narrator.nameAr}",
    )
  }

  fun setMainTab(tab: Int) {
    _uiState.update { it.copy(activeMainTab = tab) }
  }

  fun selectCompareLeft(id: String) {
    _uiState.update { it.copy(selectedCompareLeftId = id) }
  }

  fun selectCompareRight(id: String) {
    _uiState.update { it.copy(selectedCompareRightId = id) }
  }

  fun openBook(book: HadithBookMeta) {
    _uiState.update {
      it.copy(
        selectedBook = book,
        selectedSection = null,
        hadiths = emptyList(),
        isGlobalSearchMode = false,
        isLoading = true,
        errorMessage = null,
      )
    }
    viewModelScope.launch {
      val sectionsRes = hadithRepository.fetchBookSections(book.id)
      sectionsRes.fold(
        onSuccess = { sections ->
          _uiState.update { it.copy(sections = sections, isLoading = false) }
          if (sections.size == 1) {
            openSection(sections.first())
          }
        },
        onFailure = {
          _uiState.update {
            it.copy(isLoading = false, errorMessage = "تعذر تحميل أبواب الكتاب.")
          }
        },
      )
    }
  }

  fun openSection(section: HadithSectionMeta) {
    val book = _uiState.value.selectedBook ?: return
    _uiState.update {
      it.copy(
        selectedSection = section,
        isGlobalSearchMode = false,
        isLoading = true,
        errorMessage = null,
      )
    }
    viewModelScope.launch {
      val res = hadithRepository.fetchSectionHadiths(book.id, section.number, section.titleAr)
      res.fold(
        onSuccess = { list ->
          _uiState.update { it.copy(hadiths = list, isLoading = false) }
        },
        onFailure = {
          _uiState.update {
            it.copy(isLoading = false, errorMessage = "تعذر تحميل الأحاديث، تحقق من الاتصال.")
          }
        },
      )
    }
  }

  fun clearSearchResults() {
    _uiState.update {
      it.copy(
        searchQuery = "",
        isGlobalSearchMode = false,
        hadiths = emptyList(),
      )
    }
  }

  fun backOneLevel(): Boolean {
    val state = _uiState.value
    return when {
      state.isGlobalSearchMode -> {
        _uiState.update { it.copy(isGlobalSearchMode = false, hadiths = emptyList(), searchQuery = "") }
        true
      }
      state.selectedSection != null && state.sections.size > 1 -> {
        _uiState.update { it.copy(selectedSection = null, hadiths = emptyList()) }
        true
      }
      state.selectedBook != null -> {
        _uiState.update {
          it.copy(selectedBook = null, selectedSection = null, sections = emptyList(), hadiths = emptyList())
        }
        true
      }
      else -> false
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun updateGradeFilter(grade: String) {
    _uiState.update { it.copy(gradeFilter = grade) }
  }

  fun searchAcrossAllBooks(query: String) {
    val clean = query.trim()
    _uiState.update { it.copy(searchQuery = query) }
    if (clean.length < 2) return
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, isGlobalSearchMode = true, selectedBook = null, selectedSection = null) }
      val hits = hadithRepository.searchHadiths(clean)
      _uiState.update {
        it.copy(
          hadiths = hits,
          isLoading = false,
          isGlobalSearchMode = true,
        )
      }
    }
  }

  fun toggleBookmark(hadith: HadithItem) {
    viewModelScope.launch {
      val key = "${hadith.bookId}:${hadith.hadithNumber}"
      if (bookmarkedKeys.value.contains(key)) {
        userRecordsDao.deleteBookmarkByKey(BookmarkItemType.HADITH.name, key)
      } else {
        userRecordsDao.insertBookmark(
          BookmarkEntity(
            itemType = BookmarkItemType.HADITH.name,
            itemKey = key,
            folderName = "الأحاديث النبوية",
            titleAr = "${hadith.bookTitleAr} (${hadith.hadithNumber})",
            snippetAr = hadith.textAr.take(240),
            referenceAr = "${hadith.bookTitleAr} — ${hadith.gradeAr}",
          )
        )
      }
    }
  }

  fun saveNote(hadith: HadithItem, noteText: String) {
    viewModelScope.launch {
      val key = "${hadith.bookId}:${hadith.hadithNumber}"
      if (noteText.isBlank()) {
        userRecordsDao.deleteNote(BookmarkItemType.HADITH.name, key)
      } else {
        userRecordsDao.upsertNote(
          PersonalNoteEntity(
            itemType = BookmarkItemType.HADITH.name,
            itemKey = key,
            titleAr = "${hadith.bookTitleAr} #${hadith.hadithNumber}",
            noteText = noteText.trim(),
          )
        )
      }
    }
  }
}
