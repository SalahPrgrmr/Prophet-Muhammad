package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
  @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumberInSurah ASC")
  fun observeSurahAyahs(surahNumber: Int): Flow<List<CachedAyahEntity>>

  @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumberInSurah ASC")
  suspend fun getSurahAyahsOnce(surahNumber: Int): List<CachedAyahEntity>

  @Query("SELECT * FROM cached_ayahs WHERE textSimple LIKE '%' || :query || '%' OR textUthmani LIKE '%' || :query || '%' LIMIT 60")
  suspend fun searchCachedAyahs(query: String): List<CachedAyahEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAyahs(ayahs: List<CachedAyahEntity>)

  @Query("SELECT * FROM cached_tafsirs WHERE editionId = :editionId AND surahNumber = :surahNumber ORDER BY ayahNumberInSurah ASC")
  fun observeSurahTafsir(editionId: String, surahNumber: Int): Flow<List<CachedTafsirEntity>>

  @Query("SELECT * FROM cached_tafsirs WHERE editionId = :editionId AND surahNumber = :surahNumber AND ayahNumberInSurah = :ayahNumber LIMIT 1")
  suspend fun getAyahTafsir(editionId: String, surahNumber: Int, ayahNumber: Int): CachedTafsirEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTafsirs(items: List<CachedTafsirEntity>)

  @Query("SELECT * FROM downloaded_audio ORDER BY downloadedAt DESC")
  fun observeDownloadedAudio(): Flow<List<DownloadedAudioEntity>>

  @Query("SELECT * FROM downloaded_audio WHERE surahNumber = :surahNumber ORDER BY downloadedAt DESC")
  suspend fun getDownloadedForSurah(surahNumber: Int): List<DownloadedAudioEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDownloadedAudio(entry: DownloadedAudioEntity)

  @Query("DELETE FROM downloaded_audio WHERE surahNumber = :surahNumber AND reciterId = :reciterId")
  suspend fun deleteDownloadedAudio(surahNumber: Int, reciterId: String)
}

@Dao
interface HadithDao {
  @Query("SELECT * FROM cached_hadiths WHERE bookId = :bookId ORDER BY hadithNumber ASC")
  fun observeBookHadiths(bookId: String): Flow<List<CachedHadithEntity>>

  @Query("SELECT * FROM cached_hadiths WHERE bookId = :bookId AND sectionNumber = :sectionNumber ORDER BY hadithNumber ASC")
  fun observeSectionHadiths(bookId: String, sectionNumber: Int): Flow<List<CachedHadithEntity>>

  @Query("SELECT * FROM cached_hadiths WHERE bookId = :bookId AND sectionNumber = :sectionNumber ORDER BY hadithNumber ASC")
  suspend fun getSectionHadithsOnce(bookId: String, sectionNumber: Int): List<CachedHadithEntity>

  @Query("SELECT * FROM cached_hadiths WHERE textAr LIKE '%' || :query || '%' OR narratorAr LIKE '%' || :query || '%' LIMIT 60")
  suspend fun searchHadiths(query: String): List<CachedHadithEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHadiths(items: List<CachedHadithEntity>)
}

@Dao
interface UserRecordsDao {
  @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
  fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

  @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE itemType = :itemType AND itemKey = :itemKey)")
  fun observeIsBookmarked(itemType: String, itemKey: String): Flow<Boolean>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmark(bookmark: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE itemType = :itemType AND itemKey = :itemKey")
  suspend fun deleteBookmarkByKey(itemType: String, itemKey: String)

  @Query("DELETE FROM bookmarks WHERE id = :id")
  suspend fun deleteBookmarkById(id: Long)

  @Query("SELECT * FROM personal_notes ORDER BY updatedAt DESC")
  fun observeAllNotes(): Flow<List<PersonalNoteEntity>>

  @Query("SELECT * FROM personal_notes WHERE itemType = :itemType AND itemKey = :itemKey LIMIT 1")
  suspend fun getNote(itemType: String, itemKey: String): PersonalNoteEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNote(note: PersonalNoteEntity)

  @Query("DELETE FROM personal_notes WHERE itemType = :itemType AND itemKey = :itemKey")
  suspend fun deleteNote(itemType: String, itemKey: String)

  @Query("SELECT * FROM memorization_progress ORDER BY updatedAt DESC")
  fun observeMemorizationProgress(): Flow<List<MemorizationProgressEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMemorizationProgress(progress: MemorizationProgressEntity)

  @Query("SELECT * FROM daily_wird WHERE dateKey = :dateKey LIMIT 1")
  fun observeDailyWird(dateKey: String): Flow<DailyWirdEntity?>

  @Query("SELECT * FROM daily_wird")
  suspend fun getAllWirdOnce(): List<DailyWirdEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyWird(wird: DailyWirdEntity)

  @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
  suspend fun getAllBookmarksOnce(): List<BookmarkEntity>

  @Query("SELECT * FROM personal_notes ORDER BY updatedAt DESC")
  suspend fun getAllNotesOnce(): List<PersonalNoteEntity>

  @Query("SELECT * FROM memorization_progress")
  suspend fun getAllMemorizationOnce(): List<MemorizationProgressEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmarks(items: List<BookmarkEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotes(items: List<PersonalNoteEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMemorizationList(items: List<MemorizationProgressEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDailyWirds(items: List<DailyWirdEntity>)
}

@Dao
interface DailyProgressDao {
  @Query("SELECT * FROM daily_progress WHERE dateKey = :dateKey LIMIT 1")
  fun observeByDate(dateKey: String): Flow<DailyProgress?>

  @Query("SELECT * FROM daily_progress WHERE dateKey = :dateKey LIMIT 1")
  suspend fun getByDateOnce(dateKey: String): DailyProgress?

  @Query("SELECT * FROM daily_progress WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey ORDER BY dateKey ASC")
  fun observeRange(startDateKey: String, endDateKey: String): Flow<List<DailyProgress>>

  @Query("SELECT * FROM daily_progress ORDER BY dateKey DESC")
  fun observeAll(): Flow<List<DailyProgress>>

  @Query("SELECT * FROM daily_progress ORDER BY dateKey DESC")
  suspend fun getAllOnce(): List<DailyProgress>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(progress: DailyProgress)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<DailyProgress>)
}

@Dao
interface SurahBenefitDao {
  @Query("SELECT * FROM cached_surah_benefits WHERE surahNumber = :surahNumber LIMIT 1")
  fun observeBySurah(surahNumber: Int): Flow<CachedSurahBenefitEntity?>

  @Query("SELECT * FROM cached_surah_benefits WHERE surahNumber = :surahNumber LIMIT 1")
  suspend fun getBySurahOnce(surahNumber: Int): CachedSurahBenefitEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: CachedSurahBenefitEntity)

  @Query("DELETE FROM cached_surah_benefits")
  suspend fun clearAll()
}

@Dao
interface CacheAdminDao {
  @Query("DELETE FROM cached_ayahs")
  suspend fun clearCachedAyahs()

  @Query("DELETE FROM cached_tafsirs")
  suspend fun clearCachedTafsirs()

  @Query("DELETE FROM cached_hadiths")
  suspend fun clearCachedHadiths()

  @Query("DELETE FROM cached_surah_benefits")
  suspend fun clearCachedSurahBenefits()
}

