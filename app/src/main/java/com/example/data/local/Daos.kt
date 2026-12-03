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

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyWird(wird: DailyWirdEntity)
}
