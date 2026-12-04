package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_ayahs", primaryKeys = ["surahNumber", "ayahNumberInSurah"])
data class CachedAyahEntity(
  val surahNumber: Int,
  val ayahNumberInSurah: Int,
  val globalNumber: Int,
  val textUthmani: String,
  val textSimple: String,
  val page: Int,
  val juz: Int,
  val hizbQuarter: Int,
  val hasSajdah: Boolean,
)

@Entity(tableName = "cached_tafsirs", primaryKeys = ["editionId", "surahNumber", "ayahNumberInSurah"])
data class CachedTafsirEntity(
  val editionId: String,
  val surahNumber: Int,
  val ayahNumberInSurah: Int,
  val textAr: String,
)

@Entity(tableName = "downloaded_audio", primaryKeys = ["surahNumber", "reciterId"])
data class DownloadedAudioEntity(
  val surahNumber: Int,
  val reciterId: String,
  val reciterNameAr: String,
  val surahNameAr: String,
  val totalBytes: Long,
  val ayahCount: Int,
  val qualityKbps: Int = 128,
  val storagePath: String = "",
  val downloadedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_hadiths", primaryKeys = ["bookId", "hadithNumber"])
data class CachedHadithEntity(
  val bookId: String,
  val bookTitleAr: String,
  val sectionNumber: Int,
  val sectionTitleAr: String,
  val hadithNumber: Int,
  val textAr: String,
  val narratorAr: String,
  val gradeAr: String,
  val extractedDua: String?,
  val fetchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val itemType: String, // DUA, AYAH, HADITH, SEERAH
  val itemKey: String,
  val folderName: String = "عام",
  val titleAr: String,
  val snippetAr: String,
  val referenceAr: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "personal_notes", primaryKeys = ["itemType", "itemKey"])
data class PersonalNoteEntity(
  val itemType: String, // AYAH, HADITH
  val itemKey: String,
  val titleAr: String,
  val noteText: String,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "memorization_progress")
data class MemorizationProgressEntity(
  @PrimaryKey val surahNumber: Int,
  val lastAyahMemorized: Int,
  val totalRepetitions: Int,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_wird")
data class DailyWirdEntity(
  @PrimaryKey val dateKey: String, // YYYY-MM-DD
  val ayahDone: Boolean = false,
  val hadithDone: Boolean = false,
  val duaDone: Boolean = false,
  val morningAdhkarDone: Boolean = false,
  val eveningAdhkarDone: Boolean = false,
  val pageReadDone: Boolean = false,
)

@Entity(tableName = "daily_progress")
data class DailyProgress(
  @PrimaryKey val dateKey: String, // YYYY-MM-DD
  val fajrPrayed: Boolean = false,
  val dhuhrPrayed: Boolean = false,
  val asrPrayed: Boolean = false,
  val maghribPrayed: Boolean = false,
  val ishaPrayed: Boolean = false,
  val adhkarCompletedCount: Int = 0,
  val duasReadCount: Int = 0,
  val hadithsReadCount: Int = 0,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_surah_benefits")
data class CachedSurahBenefitEntity(
  @PrimaryKey val surahNumber: Int,
  val revelationPlaceAr: String = "",
  val revelationDetailsAr: String = "",
  val surahIntroAr: String = "",
  val asbabAlNuzulJson: String = "[]",
  val fetchedAt: Long = System.currentTimeMillis(),
)

