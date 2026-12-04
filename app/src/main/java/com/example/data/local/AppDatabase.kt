package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    DailyProgress::class,
    CachedSurahBenefitEntity::class,
  ],
  version = 4,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun quranDao(): QuranDao
  abstract fun hadithDao(): HadithDao
  abstract fun userRecordsDao(): UserRecordsDao
  abstract fun dailyProgressDao(): DailyProgressDao
  abstract fun surahBenefitDao(): SurahBenefitDao
  abstract fun cacheAdminDao(): CacheAdminDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE downloaded_audio ADD COLUMN qualityKbps INTEGER NOT NULL DEFAULT 128")
        db.execSQL("ALTER TABLE downloaded_audio ADD COLUMN storagePath TEXT NOT NULL DEFAULT ''")
      }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS daily_progress (
            dateKey TEXT NOT NULL PRIMARY KEY,
            fajrPrayed INTEGER NOT NULL DEFAULT 0,
            dhuhrPrayed INTEGER NOT NULL DEFAULT 0,
            asrPrayed INTEGER NOT NULL DEFAULT 0,
            maghribPrayed INTEGER NOT NULL DEFAULT 0,
            ishaPrayed INTEGER NOT NULL DEFAULT 0,
            adhkarCompletedCount INTEGER NOT NULL DEFAULT 0,
            duasReadCount INTEGER NOT NULL DEFAULT 0,
            hadithsReadCount INTEGER NOT NULL DEFAULT 0,
            updatedAt INTEGER NOT NULL DEFAULT 0
          )
          """.trimIndent(),
        )
      }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS cached_surah_benefits (
            surahNumber INTEGER NOT NULL PRIMARY KEY,
            revelationPlaceAr TEXT NOT NULL DEFAULT '',
            revelationDetailsAr TEXT NOT NULL DEFAULT '',
            surahIntroAr TEXT NOT NULL DEFAULT '',
            asbabAlNuzulJson TEXT NOT NULL DEFAULT '[]',
            fetchedAt INTEGER NOT NULL DEFAULT 0
          )
          """.trimIndent(),
        )
      }
    }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "prophet_muhammad_db",
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
          .fallbackToDestructiveMigration()
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
