package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable object HomeRoute

@Serializable
data class DuasRoute(
  val selectedDuaId: String? = null,
  val initialQuery: String? = null,
)

@Serializable object QuranIndexRoute

@Serializable
data class QuranReaderRoute(
  val surahNumber: Int = 1,
  val targetAyah: Int = 1,
)

@Serializable object HadithRoute

@Serializable
data class SeerahRoute(
  val targetSlug: String? = null,
)

@Serializable object UnifiedSearchRoute

@Serializable object PrayerQiblaRoute

@Serializable object BookmarksAndNotesRoute

@Serializable
data class CompanionModulesRoute(
  val initialTab: Int = 0, // 0 = Kids Stories, 1 = Hajj & Umrah Manasik
)

@Serializable object MisbahaRoute

@Serializable
data class LegalGuideRoute(
  val initialTab: Int = 0, // 0 = Guide, 1 = Terms, 2 = Privacy, 3 = Rights
)

@Serializable object DailyAdhkarRoute

@Serializable object IbadatDashboardRoute

@Serializable object SettingsRoute

@Serializable object SettingsAppearanceRoute

@Serializable object SettingsAudioRoute

@Serializable object SettingsNotificationsRoute

@Serializable object SettingsReadingRoute

@Serializable object SettingsBackupRoute

@Serializable object SettingsAboutRoute
