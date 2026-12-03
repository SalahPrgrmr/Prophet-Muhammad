package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    CachedAyahEntity::class,
    CachedTafsirEntity::class,
    DownloadedAudioEntity::class,
    CachedHadithEntity::class,
    BookmarkEntity::class,
    PersonalNoteEntity::class,
    MemorizationProgressEntity::class,
    DailyWirdEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun quranDao(): QuranDao
  abstract fun hadithDao(): HadithDao
  abstract fun userRecordsDao(): UserRecordsDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "prophet_muhammad_db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
