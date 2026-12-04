package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SurahBenefitEntry(
  val title: String,
  val description: String,
  val source: String,
)

@Serializable
data class SurahStoryEntry(
  val order: Int = 1,
  val title: String,
  val ayah_range: String = "",
  val full_text: String,
  val lesson: String,
  val source: String,
)

@Serializable
data class AsbabNuzulEntry(
  val ayahs: List<Int> = emptyList(),
  val reason: String,
  val source: String,
)

@Serializable
data class SurahBenefitsBundle(
  val surah_number: Int,
  val surah_name: String,
  val revelation_place: String,
  val revelation_details: String = "",
  val is_complete: Boolean = false,
  val hadith_virtues_note: String = "",
  val benefits: List<SurahBenefitEntry> = emptyList(),
  val stories: List<SurahStoryEntry> = emptyList(),
  val stories_note: String = "",
  val asbab_al_nuzul: List<AsbabNuzulEntry> = emptyList(),
)

data class SurahBenefitBadgeMeta(
  val surahNumber: Int,
  val isComplete: Boolean,
  val storyCount: Int,
  val benefitCount: Int,
)

data class SurahBenefitsUiData(
  val surahNumber: Int = 1,
  val surahNameAr: String = "",
  val revelationPlace: String = "مكية",
  val revelationDetails: String = "",
  val surahIntroAr: String = "",
  val ayahCount: Int = 7,
  val isComplete: Boolean = false,
  val hadithVirtuesNote: String = "",
  val benefits: List<SurahBenefitEntry> = emptyList(),
  val stories: List<SurahStoryEntry> = emptyList(),
  val storiesNote: String = "",
  val asbabAlNuzul: List<AsbabNuzulEntry> = emptyList(),
  val isLoadingNetwork: Boolean = false,
  val isCachedLocally: Boolean = false,
  val networkStatusMessage: String? = null,
)
