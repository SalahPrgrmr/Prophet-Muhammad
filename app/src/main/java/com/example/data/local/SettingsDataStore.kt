package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ArabicFontChoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

data class UserSettings(
  val themeMode: AppThemeMode = AppThemeMode.WARM_GRAY,
  val fontChoice: ArabicFontChoice = ArabicFontChoice.AMIRI,
  val fontSizeSp: Int = 18,
  val lineHeightMultiplier: Float = 1.65f,
  val compactReadingMode: Boolean = false,
  val keepScreenOn: Boolean = false,
  val blueLightEnabled: Boolean = false,
  val blueLightIntensity: Float = 0.35f,
  val blueLightAutoSchedule: Boolean = false,
  val selectedReciterId: String = "ar.alafasy",
  val offlinePreferredReciterId: String = "",
  val downloadQualityKbps: Int = 128,
  val customDownloadTreeUri: String = "",
  val permissionsPromptShown: Boolean = false,
  val selectedTafsirId: String = "ar-tafsir-ibn-kathir",
  val secondaryTafsirId: String = "ar-tafseer-al-saddi",
  val defaultQuranViewMode: String = "LIST",
  val repeatSurahEnabled: Boolean = false,
  val autoPlayNextSurah: Boolean = true,
  val ayahRepeatCount: Int = 1,
  val playbackSpeed: Float = 1.0f,
  val ttsSpeed: Float = 0.80f,
  val showDiacriticsInExplanations: Boolean = true,
  val ttsEngineTierId: String = "auto",
  val neuralVoiceId: String = "kareem_calm",
  val neuralDeepPitchEnabled: Boolean = true,
  val lastReadSurah: Int = 1,
  val lastReadAyah: Int = 1,
  val lastReadPage: Int = 1,
  val readingMarkerSurah: Int = 1,
  val readingMarkerAyah: Int = 1,
  val selectedCityIndex: Int = 0,
  val useGpsLocation: Boolean = false,
  val prayerMethodIndex: Int = 0, // 0: Umm al-Qura, 1: MWL, 2: Egyptian
  val dailyReminderEnabled: Boolean = true,
  val doNotDisturbEnabled: Boolean = false,
  val reminderIntervalMinutes: Int = 60,
  val reminderStartHour: Int = 7,
  val reminderEndHour: Int = 22,
  val reminderContentType: String = "ALL", // ALL, DUA, AYAH, HADITH, DHIKR, WIRD
  val adhkarPopupEnabled: Boolean = true,
  val adhkarEssentialOnly: Boolean = false,
  val adhkarPopupIntervalMinutes: Int = 90,
  val prePrayerAlertEnabled: Boolean = true,
  val prePrayerOffsetMinutes: Int = 15,
  val adhanEnabled: Boolean = true,
  val adhanSoundId: String = "makkah", // makkah, madinah, quds, custom
  val adhanCustomUri: String = "",
  val adhanCustomTitle: String = "",
  val adhanFallbackNotice: String = "",
  val misbahaTotalCount: Int = 0,
  val misbahaSessionCount: Int = 0,
  val misbahaPresetIndex: Int = 0,
  val misbahaTarget: Int = 33,
)

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val FONT_CHOICE = stringPreferencesKey("font_choice")
    val FONT_SIZE_SP = intPreferencesKey("font_size_sp")
    val LINE_HEIGHT = floatPreferencesKey("line_height")
    val COMPACT_MODE = booleanPreferencesKey("compact_mode")
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    val BLUE_LIGHT_ENABLED = booleanPreferencesKey("blue_light_enabled")
    val BLUE_LIGHT_INTENSITY = floatPreferencesKey("blue_light_intensity")
    val BLUE_LIGHT_AUTO = booleanPreferencesKey("blue_light_auto")
    val RECITER_ID = stringPreferencesKey("reciter_id")
    val OFFLINE_PREFERRED_RECITER_ID = stringPreferencesKey("offline_preferred_reciter_id")
    val DOWNLOAD_QUALITY_KBPS = intPreferencesKey("download_quality_kbps")
    val CUSTOM_DOWNLOAD_TREE_URI = stringPreferencesKey("custom_download_tree_uri")
    val PERMISSIONS_PROMPT_SHOWN = booleanPreferencesKey("permissions_prompt_shown")
    val TAFSIR_ID = stringPreferencesKey("tafsir_id")
    val SECONDARY_TAFSIR_ID = stringPreferencesKey("secondary_tafsir_id")
    val DEFAULT_QURAN_VIEW_MODE = stringPreferencesKey("default_quran_view_mode")
    val REPEAT_SURAH = booleanPreferencesKey("repeat_surah")
    val AUTO_NEXT_SURAH = booleanPreferencesKey("auto_next_surah")
    val AYAH_REPEAT_COUNT = intPreferencesKey("ayah_repeat_count")
    val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
    val TTS_SPEED = floatPreferencesKey("tts_speed")
    val SHOW_DIACRITICS_EXPLANATIONS = booleanPreferencesKey("show_diacritics_explanations")
    val TTS_ENGINE_TIER_ID = stringPreferencesKey("tts_engine_tier_id")
    val NEURAL_VOICE_ID = stringPreferencesKey("neural_voice_id")
    val NEURAL_DEEP_PITCH = booleanPreferencesKey("neural_deep_pitch")
    val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
    val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
    val LAST_READ_PAGE = intPreferencesKey("last_read_page")
    val READING_MARKER_SURAH = intPreferencesKey("reading_marker_surah")
    val READING_MARKER_AYAH = intPreferencesKey("reading_marker_ayah")
    val CITY_INDEX = intPreferencesKey("city_index")
    val USE_GPS = booleanPreferencesKey("use_gps")
    val PRAYER_METHOD = intPreferencesKey("prayer_method")
    val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
    val DO_NOT_DISTURB = booleanPreferencesKey("do_not_disturb")
    val REMINDER_INTERVAL_MIN = intPreferencesKey("reminder_interval_min")
    val REMINDER_START_HOUR = intPreferencesKey("reminder_start_hour")
    val REMINDER_END_HOUR = intPreferencesKey("reminder_end_hour")
    val REMINDER_CONTENT_TYPE = stringPreferencesKey("reminder_content_type")
    val ADHKAR_POPUP_ENABLED = booleanPreferencesKey("adhkar_popup_enabled")
    val ADHKAR_ESSENTIAL_ONLY = booleanPreferencesKey("adhkar_essential_only")
    val ADHKAR_POPUP_INTERVAL_MIN = intPreferencesKey("adhkar_popup_interval_min")
    val PRE_PRAYER_ALERT_ENABLED = booleanPreferencesKey("pre_prayer_alert_enabled")
    val PRE_PRAYER_OFFSET_MIN = intPreferencesKey("pre_prayer_offset_min")
    val ADHAN_ENABLED = booleanPreferencesKey("adhan_enabled")
    val ADHAN_SOUND_ID = stringPreferencesKey("adhan_sound_id")
    val ADHAN_CUSTOM_URI = stringPreferencesKey("adhan_custom_uri")
    val ADHAN_CUSTOM_TITLE = stringPreferencesKey("adhan_custom_title")
    val ADHAN_FALLBACK_NOTICE = stringPreferencesKey("adhan_fallback_notice")
    val MISBAHA_TOTAL = intPreferencesKey("misbaha_total")
    val MISBAHA_SESSION = intPreferencesKey("misbaha_session")
    val MISBAHA_PRESET = intPreferencesKey("misbaha_preset")
    val MISBAHA_TARGET = intPreferencesKey("misbaha_target")
  }

  private val internalScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private fun mapPrefsToUserSettings(prefs: Preferences): UserSettings =
    UserSettings(
      themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
        ?: AppThemeMode.WARM_GRAY,
      fontChoice = prefs[Keys.FONT_CHOICE]?.let { runCatching { ArabicFontChoice.valueOf(it) }.getOrNull() }
        ?: ArabicFontChoice.AMIRI,
      fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 18).coerceIn(13, 28),
      lineHeightMultiplier = prefs[Keys.LINE_HEIGHT] ?: 1.65f,
      compactReadingMode = prefs[Keys.COMPACT_MODE] ?: false,
      keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
      blueLightEnabled = prefs[Keys.BLUE_LIGHT_ENABLED] ?: false,
      blueLightIntensity = prefs[Keys.BLUE_LIGHT_INTENSITY] ?: 0.35f,
      blueLightAutoSchedule = prefs[Keys.BLUE_LIGHT_AUTO] ?: false,
      selectedReciterId = prefs[Keys.RECITER_ID] ?: "ar.alafasy",
      offlinePreferredReciterId = prefs[Keys.OFFLINE_PREFERRED_RECITER_ID] ?: "",
      downloadQualityKbps = (prefs[Keys.DOWNLOAD_QUALITY_KBPS] ?: 128).let {
        if (it in listOf(64, 128, 192, 320)) it else 128
      },
      customDownloadTreeUri = prefs[Keys.CUSTOM_DOWNLOAD_TREE_URI] ?: "",
      permissionsPromptShown = prefs[Keys.PERMISSIONS_PROMPT_SHOWN] ?: false,
      selectedTafsirId = prefs[Keys.TAFSIR_ID] ?: "ar-tafsir-ibn-kathir",
      secondaryTafsirId = prefs[Keys.SECONDARY_TAFSIR_ID] ?: "ar-tafseer-al-saddi",
      defaultQuranViewMode = prefs[Keys.DEFAULT_QURAN_VIEW_MODE] ?: "LIST",
      repeatSurahEnabled = prefs[Keys.REPEAT_SURAH] ?: false,
      autoPlayNextSurah = prefs[Keys.AUTO_NEXT_SURAH] ?: true,
      ayahRepeatCount = prefs[Keys.AYAH_REPEAT_COUNT] ?: 1,
      playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
      ttsSpeed = (prefs[Keys.TTS_SPEED] ?: 0.80f).coerceIn(0.5f, 2.0f),
      showDiacriticsInExplanations = prefs[Keys.SHOW_DIACRITICS_EXPLANATIONS] ?: true,
      ttsEngineTierId = prefs[Keys.TTS_ENGINE_TIER_ID] ?: "auto",
      neuralVoiceId = prefs[Keys.NEURAL_VOICE_ID] ?: "kareem_calm",
      neuralDeepPitchEnabled = prefs[Keys.NEURAL_DEEP_PITCH] ?: true,
      lastReadSurah = prefs[Keys.LAST_READ_SURAH] ?: 1,
      lastReadAyah = prefs[Keys.LAST_READ_AYAH] ?: 1,
      lastReadPage = prefs[Keys.LAST_READ_PAGE] ?: 1,
      readingMarkerSurah = prefs[Keys.READING_MARKER_SURAH] ?: 1,
      readingMarkerAyah = prefs[Keys.READING_MARKER_AYAH] ?: 1,
      selectedCityIndex = prefs[Keys.CITY_INDEX] ?: 0,
      useGpsLocation = prefs[Keys.USE_GPS] ?: false,
      prayerMethodIndex = prefs[Keys.PRAYER_METHOD] ?: 0,
      dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: true,
      doNotDisturbEnabled = prefs[Keys.DO_NOT_DISTURB] ?: false,
      reminderIntervalMinutes = prefs[Keys.REMINDER_INTERVAL_MIN] ?: 60,
      reminderStartHour = prefs[Keys.REMINDER_START_HOUR] ?: 7,
      reminderEndHour = prefs[Keys.REMINDER_END_HOUR] ?: 22,
      reminderContentType = prefs[Keys.REMINDER_CONTENT_TYPE] ?: "ALL",
      adhkarPopupEnabled = prefs[Keys.ADHKAR_POPUP_ENABLED] ?: true,
      adhkarEssentialOnly = prefs[Keys.ADHKAR_ESSENTIAL_ONLY] ?: false,
      adhkarPopupIntervalMinutes = (prefs[Keys.ADHKAR_POPUP_INTERVAL_MIN] ?: 90).coerceIn(15, 720),
      prePrayerAlertEnabled = prefs[Keys.PRE_PRAYER_ALERT_ENABLED] ?: true,
      prePrayerOffsetMinutes = (prefs[Keys.PRE_PRAYER_OFFSET_MIN] ?: 15).coerceIn(5, 45),
      adhanEnabled = prefs[Keys.ADHAN_ENABLED] ?: true,
      adhanSoundId = prefs[Keys.ADHAN_SOUND_ID] ?: "makkah",
      adhanCustomUri = prefs[Keys.ADHAN_CUSTOM_URI] ?: "",
      adhanCustomTitle = prefs[Keys.ADHAN_CUSTOM_TITLE] ?: "",
      adhanFallbackNotice = prefs[Keys.ADHAN_FALLBACK_NOTICE] ?: "",
      misbahaTotalCount = prefs[Keys.MISBAHA_TOTAL] ?: 0,
      misbahaSessionCount = prefs[Keys.MISBAHA_SESSION] ?: 0,
      misbahaPresetIndex = prefs[Keys.MISBAHA_PRESET] ?: 0,
      misbahaTarget = prefs[Keys.MISBAHA_TARGET] ?: 33,
    )

  val settingsFlow: Flow<UserSettings> = context.dataStore.data.map(::mapPrefsToUserSettings)

  val settingsState: StateFlow<UserSettings> by lazy {
    val initial = runBlocking(Dispatchers.IO) {
      runCatching { mapPrefsToUserSettings(context.dataStore.data.first()) }.getOrDefault(UserSettings())
    }
    settingsFlow.stateIn(internalScope, SharingStarted.Eagerly, initial)
  }

  suspend fun updateThemeMode(mode: AppThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun updateFontChoice(choice: ArabicFontChoice) {
    context.dataStore.edit { it[Keys.FONT_CHOICE] = choice.name }
  }

  suspend fun updateFontSize(sizeSp: Int) {
    context.dataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(13, 28) }
  }

  suspend fun updateLineHeight(multiplier: Float) {
    context.dataStore.edit { it[Keys.LINE_HEIGHT] = multiplier }
  }

  suspend fun updateCompactMode(compact: Boolean) {
    context.dataStore.edit { it[Keys.COMPACT_MODE] = compact }
  }

  suspend fun updateKeepScreenOn(enabled: Boolean) {
    context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
  }

  suspend fun updateBlueLightEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BLUE_LIGHT_ENABLED] = enabled }
  }

  suspend fun updateBlueLightIntensity(intensity: Float) {
    context.dataStore.edit { it[Keys.BLUE_LIGHT_INTENSITY] = intensity.coerceIn(0f, 1f) }
  }

  suspend fun updateBlueLightAutoSchedule(autoSchedule: Boolean) {
    context.dataStore.edit { it[Keys.BLUE_LIGHT_AUTO] = autoSchedule }
  }

  suspend fun updateBlueLightFilter(enabled: Boolean, intensity: Float, autoSchedule: Boolean) {
    context.dataStore.edit {
      it[Keys.BLUE_LIGHT_ENABLED] = enabled
      it[Keys.BLUE_LIGHT_INTENSITY] = intensity.coerceIn(0f, 1f)
      it[Keys.BLUE_LIGHT_AUTO] = autoSchedule
    }
  }

  suspend fun updateReciter(reciterId: String) {
    context.dataStore.edit { it[Keys.RECITER_ID] = reciterId }
  }

  suspend fun updateOfflinePreferredReciter(reciterId: String) {
    context.dataStore.edit { it[Keys.OFFLINE_PREFERRED_RECITER_ID] = reciterId }
  }

  suspend fun updateDownloadQualityKbps(kbps: Int) {
    val normalized = if (kbps in listOf(64, 128, 192, 320)) kbps else 128
    context.dataStore.edit { it[Keys.DOWNLOAD_QUALITY_KBPS] = normalized }
  }

  suspend fun updateCustomDownloadTreeUri(uri: String) {
    context.dataStore.edit { it[Keys.CUSTOM_DOWNLOAD_TREE_URI] = uri }
  }

  suspend fun updatePermissionsPromptShown(shown: Boolean) {
    context.dataStore.edit { it[Keys.PERMISSIONS_PROMPT_SHOWN] = shown }
  }

  suspend fun updateDefaultTafsir(primaryId: String) {
    context.dataStore.edit { it[Keys.TAFSIR_ID] = primaryId }
  }

  suspend fun updateTafsirs(primaryId: String, secondaryId: String) {
    context.dataStore.edit {
      it[Keys.TAFSIR_ID] = primaryId
      it[Keys.SECONDARY_TAFSIR_ID] = secondaryId
    }
  }

  suspend fun updateDefaultQuranViewMode(modeName: String) {
    context.dataStore.edit { it[Keys.DEFAULT_QURAN_VIEW_MODE] = modeName }
  }

  suspend fun updateRepeatSurah(repeatSurah: Boolean) {
    context.dataStore.edit { it[Keys.REPEAT_SURAH] = repeatSurah }
  }

  suspend fun updateAutoNextSurah(autoNextSurah: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_NEXT_SURAH] = autoNextSurah }
  }

  suspend fun updateAyahRepeatCount(ayahRepeatCount: Int) {
    context.dataStore.edit { it[Keys.AYAH_REPEAT_COUNT] = ayahRepeatCount.coerceIn(1, 7) }
  }

  suspend fun updatePlaybackSpeed(playbackSpeed: Float) {
    context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = playbackSpeed.coerceIn(0.75f, 1.5f) }
  }

  suspend fun updatePlayerSettings(
    repeatSurah: Boolean,
    autoNextSurah: Boolean,
    ayahRepeatCount: Int,
    playbackSpeed: Float,
  ) {
    context.dataStore.edit {
      it[Keys.REPEAT_SURAH] = repeatSurah
      it[Keys.AUTO_NEXT_SURAH] = autoNextSurah
      it[Keys.AYAH_REPEAT_COUNT] = ayahRepeatCount.coerceIn(1, 7)
      it[Keys.PLAYBACK_SPEED] = playbackSpeed.coerceIn(0.75f, 1.5f)
    }
  }

  suspend fun updateTtsSpeed(speed: Float) {
    context.dataStore.edit { it[Keys.TTS_SPEED] = speed.coerceIn(0.5f, 2.0f) }
  }

  suspend fun updateTtsEngineTier(tierId: String) {
    context.dataStore.edit { it[Keys.TTS_ENGINE_TIER_ID] = tierId }
  }

  suspend fun updateDiacriticsInExplanations(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SHOW_DIACRITICS_EXPLANATIONS] = enabled }
  }

  suspend fun updateNeuralVoiceId(voiceId: String) {
    context.dataStore.edit { it[Keys.NEURAL_VOICE_ID] = voiceId }
  }

  suspend fun updateNeuralDeepPitch(deepPitch: Boolean) {
    context.dataStore.edit { it[Keys.NEURAL_DEEP_PITCH] = deepPitch }
  }

  suspend fun updateNeuralVoice(voiceId: String, deepPitch: Boolean) {
    context.dataStore.edit {
      it[Keys.NEURAL_VOICE_ID] = voiceId
      it[Keys.NEURAL_DEEP_PITCH] = deepPitch
    }
  }

  suspend fun updateLastRead(surah: Int, ayah: Int, page: Int) {
    context.dataStore.edit {
      it[Keys.LAST_READ_SURAH] = surah
      it[Keys.LAST_READ_AYAH] = ayah
      it[Keys.LAST_READ_PAGE] = page
    }
  }

  suspend fun updateReadingMarker(surah: Int, ayah: Int) {
    context.dataStore.edit {
      it[Keys.READING_MARKER_SURAH] = surah
      it[Keys.READING_MARKER_AYAH] = ayah
    }
  }

  suspend fun updatePrayerSettings(cityIndex: Int, useGps: Boolean, methodIndex: Int) {
    context.dataStore.edit {
      it[Keys.CITY_INDEX] = cityIndex
      it[Keys.USE_GPS] = useGps
      it[Keys.PRAYER_METHOD] = methodIndex
    }
  }

  suspend fun updatePrayerMethodIndex(methodIndex: Int) {
    context.dataStore.edit { it[Keys.PRAYER_METHOD] = methodIndex }
  }

  suspend fun updateDailyReminder(enabled: Boolean): UserSettings {
    val updatedPrefs = context.dataStore.edit { it[Keys.DAILY_REMINDER] = enabled }
    return mapPrefsToUserSettings(updatedPrefs)
  }

  suspend fun updateReminderConfig(
    enabled: Boolean? = null,
    doNotDisturb: Boolean? = null,
    intervalMinutes: Int? = null,
    startHour: Int? = null,
    endHour: Int? = null,
    contentType: String? = null,
  ): UserSettings {
    val updatedPrefs = context.dataStore.edit { prefs ->
      enabled?.let { prefs[Keys.DAILY_REMINDER] = it }
      doNotDisturb?.let { prefs[Keys.DO_NOT_DISTURB] = it }
      intervalMinutes?.let { prefs[Keys.REMINDER_INTERVAL_MIN] = it }
      startHour?.let { prefs[Keys.REMINDER_START_HOUR] = it.coerceIn(0, 23) }
      endHour?.let { prefs[Keys.REMINDER_END_HOUR] = it.coerceIn(0, 23) }
      contentType?.let { prefs[Keys.REMINDER_CONTENT_TYPE] = it }
    }
    return mapPrefsToUserSettings(updatedPrefs)
  }

  suspend fun updateAdhkarPopupConfig(
    enabled: Boolean? = null,
    essentialOnly: Boolean? = null,
    intervalMinutes: Int? = null,
  ): UserSettings {
    val updated = context.dataStore.edit { prefs ->
      enabled?.let { prefs[Keys.ADHKAR_POPUP_ENABLED] = it }
      essentialOnly?.let { prefs[Keys.ADHKAR_ESSENTIAL_ONLY] = it }
      intervalMinutes?.let { prefs[Keys.ADHKAR_POPUP_INTERVAL_MIN] = it.coerceIn(15, 720) }
    }
    return mapPrefsToUserSettings(updated)
  }

  suspend fun updatePrayerAdhanConfig(
    prePrayerAlertEnabled: Boolean? = null,
    prePrayerOffsetMinutes: Int? = null,
    adhanEnabled: Boolean? = null,
    adhanSoundId: String? = null,
    adhanCustomUri: String? = null,
    adhanCustomTitle: String? = null,
    adhanFallbackNotice: String? = null,
  ): UserSettings {
    val updated = context.dataStore.edit { prefs ->
      prePrayerAlertEnabled?.let { prefs[Keys.PRE_PRAYER_ALERT_ENABLED] = it }
      prePrayerOffsetMinutes?.let { prefs[Keys.PRE_PRAYER_OFFSET_MIN] = it.coerceIn(5, 45) }
      adhanEnabled?.let { prefs[Keys.ADHAN_ENABLED] = it }
      adhanSoundId?.let { prefs[Keys.ADHAN_SOUND_ID] = it }
      adhanCustomUri?.let { prefs[Keys.ADHAN_CUSTOM_URI] = it }
      adhanCustomTitle?.let { prefs[Keys.ADHAN_CUSTOM_TITLE] = it }
      adhanFallbackNotice?.let { prefs[Keys.ADHAN_FALLBACK_NOTICE] = it }
    }
    return mapPrefsToUserSettings(updated)
  }

  suspend fun revertCustomAdhanToDefault(noticeMessage: String): UserSettings {
    val updated = context.dataStore.edit { prefs ->
      prefs[Keys.ADHAN_SOUND_ID] = "makkah"
      prefs[Keys.ADHAN_CUSTOM_URI] = ""
      prefs[Keys.ADHAN_CUSTOM_TITLE] = ""
      prefs[Keys.ADHAN_FALLBACK_NOTICE] = noticeMessage
    }
    return mapPrefsToUserSettings(updated)
  }

  suspend fun clearAdhanFallbackNotice() {
    context.dataStore.edit { it[Keys.ADHAN_FALLBACK_NOTICE] = "" }
  }

  suspend fun incrementMisbaha(sessionCount: Int, totalCount: Int) {
    context.dataStore.edit {
      it[Keys.MISBAHA_SESSION] = sessionCount
      it[Keys.MISBAHA_TOTAL] = totalCount
    }
  }

  suspend fun updateMisbahaPreset(presetIndex: Int, resetSession: Boolean = true) {
    context.dataStore.edit {
      it[Keys.MISBAHA_PRESET] = presetIndex
      if (resetSession) it[Keys.MISBAHA_SESSION] = 0
    }
  }

  suspend fun updateMisbahaTarget(target: Int) {
    context.dataStore.edit {
      it[Keys.MISBAHA_TARGET] = target
    }
  }

  suspend fun resetMisbahaSession() {
    context.dataStore.edit {
      it[Keys.MISBAHA_SESSION] = 0
    }
  }

  suspend fun updateMisbahaOptions(presetIndex: Int, target: Int, resetSession: Boolean = false) {
    context.dataStore.edit {
      it[Keys.MISBAHA_PRESET] = presetIndex
      it[Keys.MISBAHA_TARGET] = target
      if (resetSession) it[Keys.MISBAHA_SESSION] = 0
    }
  }

  suspend fun resetPreferencesToDefaults() {
    context.dataStore.edit { prefs ->
      val keepTotal = prefs[Keys.MISBAHA_TOTAL] ?: 0
      val keepSurah = prefs[Keys.LAST_READ_SURAH] ?: 1
      val keepAyah = prefs[Keys.LAST_READ_AYAH] ?: 1
      val keepPage = prefs[Keys.LAST_READ_PAGE] ?: 1
      val keepPromptShown = prefs[Keys.PERMISSIONS_PROMPT_SHOWN] ?: false
      prefs.clear()
      prefs[Keys.MISBAHA_TOTAL] = keepTotal
      prefs[Keys.LAST_READ_SURAH] = keepSurah
      prefs[Keys.LAST_READ_AYAH] = keepAyah
      prefs[Keys.LAST_READ_PAGE] = keepPage
      prefs[Keys.PERMISSIONS_PROMPT_SHOWN] = keepPromptShown
    }
  }
}
