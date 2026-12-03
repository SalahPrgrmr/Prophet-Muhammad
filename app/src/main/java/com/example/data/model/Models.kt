package com.example.data.model

enum class DuaCategory(val labelAr: String) {
  ALL("الكل"),
  EMOTIONS("المشاعر"),
  WORSHIP("العبادات"),
  DAILY_LIFE("الحياة اليومية"),
  CRISES("الأزمات"),
  OCCASIONS("المناسبات"),
  STEADFASTNESS("الثبات والحماية"),
}

data class DuaSituation(
  val id: String,
  val titleAr: String,
  val category: DuaCategory,
  val emotionTags: List<String>,
  val description: String,
  val duaText: String,
  val duaReference: String,
  val seerahSlug: String?,
  val relatedAyahs: List<String>, // "surah:ayah"
  val relatedHadiths: List<String>,
)

data class SurahMeta(
  val number: Int,
  val nameAr: String,
  val revelationType: String,
  val ayahCount: Int,
  val startPage: Int,
  val startJuz: Int,
)

data class AyahItem(
  val surahNumber: Int,
  val ayahNumberInSurah: Int,
  val globalNumber: Int,
  val textUthmani: String,
  val textSimple: String,
  val page: Int,
  val juz: Int,
  val hizbQuarter: Int,
  val hasSajdah: Boolean = false,
)

data class ReciterEdition(
  val id: String,
  val nameAr: String,
  val styleAr: String,
  val bitrate: Int = 128,
  val everyAyahFolder: String? = null,
  val islamicNetworkId: String? = id,
  val mp3QuranSlug: String? = null,
) {
  val isFullSurahOnly: Boolean
    get() = everyAyahFolder == null && islamicNetworkId == null && mp3QuranSlug != null
}

data class TafsirEdition(
  val id: String,
  val nameAr: String,
  val authorAr: String,
  val schoolAr: String,
  val methodologySummaryAr: String,
  val spa5kSlug: String? = null,
  val alQuranCloudEdition: String? = null,
)

data class HadithNarratorProfile(
  val id: String,
  val nameAr: String,
  val titleAr: String,
  val eraAr: String,
  val narrationCount: Int,
  val transmissionChainAr: String,
  val commentaryAndMethodAr: String,
  val famousBooksOrStudentsAr: String,
  val sampleHadithAr: String,
  val reliabilityGradeAr: String,
)

data class HadithBookMeta(
  val id: String,
  val titleAr: String,
  val authorAr: String,
  val editionKey: String,
  val sectionCount: Int,
  val descriptionAr: String,
)

data class HadithSectionMeta(
  val number: Int,
  val titleAr: String,
)

data class HadithItem(
  val bookId: String,
  val bookTitleAr: String,
  val sectionNumber: Int,
  val sectionTitleAr: String,
  val hadithNumber: Int,
  val textAr: String,
  val narratorAr: String,
  val gradeAr: String,
  val extractedDua: String? = null,
)

data class SeerahChapter(
  val slug: String,
  val orderIndex: Int,
  val titleAr: String,
  val periodLabel: String,
  val yearLabel: String,
  val summaryAr: String,
  val fullContentAr: String,
  val sourcesAr: String,
  val linkedDuaIds: List<String>,
)

data class KidsStoryItem(
  val id: String,
  val titleAr: String,
  val prophetOrTheme: String,
  val storyAr: String,
  val lessonAr: String,
  val duaText: String,
)

data class ManasikStep(
  val order: Int,
  val titleAr: String,
  val typeAr: String,
  val descriptionAr: String,
  val duaText: String,
  val reference: String,
)

data class CityCoordinate(
  val nameAr: String,
  val countryAr: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneHours: Double,
)

enum class BookmarkItemType(val labelAr: String) {
  DUA("دعاء"),
  AYAH("آية"),
  HADITH("حديث"),
  SEERAH("سيرة"),
}
