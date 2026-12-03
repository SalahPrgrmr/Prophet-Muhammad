package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.HadithRepository
import com.example.data.repository.QuranRepository
import com.example.service.ArabicTtsManager
import com.example.service.QuranAudioPlayer

class ProphetMuhammadApp : Application() {
  val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
  val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
  val quranRepository: QuranRepository by lazy { QuranRepository(this, database.quranDao()) }
  val hadithRepository: HadithRepository by lazy { HadithRepository(database.hadithDao()) }
  val quranAudioPlayer: QuranAudioPlayer by lazy {
    QuranAudioPlayer(this, quranRepository).apply {
      onBeforeStartPlayback = {
        if (ttsManager.state.value.isSpeaking || ttsManager.state.value.isLoadingAudio) {
          ttsManager.stop()
        }
      }
    }
  }
  val ttsManager: ArabicTtsManager by lazy {
    ArabicTtsManager(this).apply {
      onBeforeStartPlayback = {
        if (quranAudioPlayer.state.value.isPlaying) {
          quranAudioPlayer.exoPlayer.pause()
        }
      }
    }
  }
}
