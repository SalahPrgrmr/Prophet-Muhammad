package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.UserSettings
import com.example.data.seed.AdhkarSeedData
import com.example.data.seed.DhikrItem
import com.example.service.PrayerAlarmScheduler
import com.example.service.QuranPlayerState
import com.example.service.ReminderScheduler
import com.example.service.TtsUiState
import com.example.ui.components.AdhkarPopupDialog
import com.example.ui.components.IslamicIconBadge
import com.example.ui.components.IslamicIconKind
import com.example.ui.navigation.BookmarksAndNotesRoute
import com.example.ui.navigation.CompanionModulesRoute
import com.example.ui.navigation.DailyAdhkarRoute
import com.example.ui.navigation.DuasRoute
import com.example.ui.navigation.HadithRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.IbadatDashboardRoute
import com.example.ui.navigation.LegalGuideRoute
import com.example.ui.navigation.MisbahaRoute
import com.example.ui.navigation.PrayerQiblaRoute
import com.example.ui.navigation.QuranIndexRoute
import com.example.ui.navigation.QuranReaderRoute
import com.example.ui.navigation.SeerahRoute
import com.example.ui.navigation.SettingsAboutRoute
import com.example.ui.navigation.SettingsAppearanceRoute
import com.example.ui.navigation.SettingsAudioRoute
import com.example.ui.navigation.SettingsBackupRoute
import com.example.ui.navigation.SettingsNotificationsRoute
import com.example.ui.navigation.SettingsReadingRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.UnifiedSearchRoute
import com.example.ui.screens.BookmarksAndNotesScreen
import com.example.ui.screens.CompanionModulesScreen
import com.example.ui.screens.DailyAdhkarScreen
import com.example.ui.screens.DuasScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IbadatDashboardScreen
import com.example.ui.screens.LegalAndGuideScreen
import com.example.ui.screens.MisbahaScreen
import com.example.ui.screens.PrayerQiblaScreen
import com.example.ui.screens.QuranIndexScreen
import com.example.ui.screens.QuranReaderScreen
import com.example.ui.screens.SeerahScreen
import com.example.ui.screens.UnifiedSearchScreen
import com.example.ui.screens.settings.SettingsAboutSubScreen
import com.example.ui.screens.settings.SettingsAppearanceSubScreen
import com.example.ui.screens.settings.SettingsAudioSubScreen
import com.example.ui.screens.settings.SettingsBackupSubScreen
import com.example.ui.screens.settings.SettingsMenuScreen
import com.example.ui.screens.settings.SettingsNotificationsSubScreen
import com.example.ui.screens.settings.SettingsReadingSubScreen
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ProphetMuhammadTheme
import com.example.viewmodel.AppViewModelFactory
import com.example.viewmodel.DuasViewModel
import com.example.viewmodel.HadithViewModel
import com.example.viewmodel.HomeAndSearchViewModel
import com.example.viewmodel.IbadatViewModel
import com.example.viewmodel.QuranViewModel
import com.example.viewmodel.SeerahViewModel
import com.example.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
  private val pendingNotificationDhikrFlow = MutableStateFlow<DhikrItem?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val app = application as ProphetMuhammadApp
    val factory = AppViewModelFactory(app)
    handleAdhkarIntent(intent, app.settingsDataStore.settingsState.value.adhkarEssentialOnly)

    setContent {
      val settings by app.settingsDataStore.settingsState
        .collectAsStateWithLifecycle()
      val pendingNotificationDhikr by pendingNotificationDhikrFlow.collectAsStateWithLifecycle()
      val view = LocalView.current
      view.keepScreenOn = settings.keepScreenOn

      val ctx = LocalContext.current
      LaunchedEffect(
        settings.dailyReminderEnabled,
        settings.doNotDisturbEnabled,
        settings.reminderIntervalMinutes,
        settings.reminderStartHour,
        settings.reminderEndHour,
        settings.reminderContentType,
      ) {
        ReminderScheduler.scheduleReminders(ctx, settings)
      }

      LaunchedEffect(
        settings.selectedCityIndex,
        settings.prayerMethodIndex,
        settings.prePrayerAlertEnabled,
        settings.prePrayerOffsetMinutes,
        settings.adhanEnabled,
        settings.adhkarPopupEnabled,
        settings.adhkarPopupIntervalMinutes,
        settings.doNotDisturbEnabled,
      ) {
        PrayerAlarmScheduler.scheduleAll(ctx, settings)
      }

      LaunchedEffect(
        settings.ttsSpeed,
        settings.neuralVoiceId,
        settings.neuralDeepPitchEnabled,
        settings.ttsEngineTierId,
      ) {
        app.ttsManager.syncPreferences(
          speed = settings.ttsSpeed,
          voiceId = settings.neuralVoiceId,
          deepPitchEnabled = settings.neuralDeepPitchEnabled,
          engineTierId = settings.ttsEngineTierId,
        )
      }

      ProphetMuhammadTheme(
        themeMode = settings.themeMode,
        fontChoice = settings.fontChoice,
        fontSizeSp = settings.fontSizeSp,
        lineHeightMultiplier = settings.lineHeightMultiplier,
        blueLightFilterEnabled = settings.blueLightEnabled,
        blueLightFilterIntensity = settings.blueLightIntensity,
        blueLightAutoSchedule = settings.blueLightAutoSchedule,
      ) {
        ProphetMuhammadMainShell(
          app = app,
          factory = factory,
          settings = settings,
          pendingNotificationDhikr = pendingNotificationDhikr,
          onConsumedNotificationDhikr = { pendingNotificationDhikrFlow.value = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val app = application as ProphetMuhammadApp
    handleAdhkarIntent(intent, app.settingsDataStore.settingsState.value.adhkarEssentialOnly)
  }

  private fun handleAdhkarIntent(intent: Intent?, essentialOnly: Boolean) {
    if (intent?.getBooleanExtra(PrayerAlarmScheduler.EXTRA_SHOW_ADHKAR_POPUP, false) == true) {
      val dhikrId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_ADHKAR_ID)
      val matched = dhikrId?.let { id -> AdhkarSeedData.allAdhkar.firstOrNull { it.id == id } }
        ?: AdhkarSeedData.pickPopupDhikr(essentialOnly)
      pendingNotificationDhikrFlow.value = matched
      intent.removeExtra(PrayerAlarmScheduler.EXTRA_SHOW_ADHKAR_POPUP)
    }
  }
}

private data class TopNavItem<T : Any>(
  val route: T,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

@Composable
private fun ProphetMuhammadMainShell(
  app: ProphetMuhammadApp,
  factory: AppViewModelFactory,
  settings: UserSettings,
  pendingNotificationDhikr: DhikrItem?,
  onConsumedNotificationDhikr: () -> Unit,
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = backStackEntry?.destination
  val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

  val homeSearchVm: HomeAndSearchViewModel = viewModel(factory = factory)
  val duasVm: DuasViewModel = viewModel(factory = factory)
  val quranVm: QuranViewModel = viewModel(factory = factory)
  val hadithVm: HadithViewModel = viewModel(factory = factory)
  val seerahVm: SeerahViewModel = viewModel(factory = factory)
  val settingsVm: SettingsViewModel = viewModel(factory = factory)
  val ibadatVm: IbadatViewModel = viewModel(factory = factory)

  val playerState by quranVm.playerState.collectAsStateWithLifecycle()
  val ttsState by app.ttsManager.state.collectAsStateWithLifecycle()

  var activePopupDhikr by remember { mutableStateOf<DhikrItem?>(null) }

  LaunchedEffect(pendingNotificationDhikr) {
    if (pendingNotificationDhikr != null) {
      activePopupDhikr = pendingNotificationDhikr
      onConsumedNotificationDhikr()
    }
  }

  LaunchedEffect(
    settings.adhkarPopupEnabled,
    settings.adhkarPopupIntervalMinutes,
    settings.adhkarEssentialOnly,
    settings.doNotDisturbEnabled,
  ) {
    if (settings.adhkarPopupEnabled && !settings.doNotDisturbEnabled) {
      val waitMs = settings.adhkarPopupIntervalMinutes.coerceAtLeast(1) * 60_000L
      while (true) {
        delay(waitMs)
        if (activePopupDhikr == null) {
          activePopupDhikr = AdhkarSeedData.pickPopupDhikr(settings.adhkarEssentialOnly)
        }
      }
    }
  }

  var showSplash by remember { mutableStateOf(true) }
  LaunchedEffect(Unit) {
    delay(1100L)
    showSplash = false
  }

  val context = LocalContext.current
  val missingPermissions = remember(settings.permissionsPromptShown) {
    buildList {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
      ) {
        add(Manifest.permission.POST_NOTIFICATIONS)
      }
      val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
      if (!hasLoc) {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
      }
    }
  }
  var showPermissionsDialog by remember { mutableStateOf(false) }
  LaunchedEffect(showSplash, settings.permissionsPromptShown, missingPermissions.size) {
    if (!showSplash && !settings.permissionsPromptShown && missingPermissions.isNotEmpty()) {
      showPermissionsDialog = true
    }
  }
  val startupPermLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    showPermissionsDialog = false
    settingsVm.markPermissionsPromptShown()
  }

  val topNavItems = listOf(
    TopNavItem(HomeRoute, "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(DuasRoute(), "الأدعية", Icons.Filled.VolunteerActivism, Icons.Outlined.VolunteerActivism, "nav_duas"),
    TopNavItem(QuranIndexRoute, "القرآن", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_quran"),
    TopNavItem(HadithRoute, "الحديث", Icons.Filled.FormatQuote, Icons.Outlined.FormatQuote, "nav_hadith"),
    TopNavItem(SeerahRoute(), "السيرة", Icons.Filled.HistoryEdu, Icons.Outlined.HistoryEdu, "nav_seerah"),
    TopNavItem(SettingsRoute, "الإعدادات", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
  )

  fun isRouteSelected(item: TopNavItem<*>): Boolean = when (item.route) {
    is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
    is DuasRoute -> currentDest?.hasRoute<DuasRoute>() == true
    is QuranIndexRoute -> currentDest?.hasRoute<QuranIndexRoute>() == true || currentDest?.hasRoute<QuranReaderRoute>() == true
    is HadithRoute -> currentDest?.hasRoute<HadithRoute>() == true
    is SeerahRoute -> currentDest?.hasRoute<SeerahRoute>() == true
    is SettingsRoute -> currentDest?.hasRoute<SettingsRoute>() == true ||
      currentDest?.hasRoute<SettingsAppearanceRoute>() == true ||
      currentDest?.hasRoute<SettingsAudioRoute>() == true ||
      currentDest?.hasRoute<SettingsNotificationsRoute>() == true ||
      currentDest?.hasRoute<SettingsReadingRoute>() == true ||
      currentDest?.hasRoute<SettingsBackupRoute>() == true ||
      currentDest?.hasRoute<SettingsAboutRoute>() == true
    else -> false
  }

  fun navigateTopLevel(route: Any) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  val isOnQuranReader = currentDest?.hasRoute<QuranReaderRoute>() == true

  Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          Column(modifier = Modifier.fillMaxWidth()) {
            // Persistent Floating/Docked Mini-Player directly above bottom bar
            val showQuranMini = playerState.isMiniPlayerVisible && !isOnQuranReader
            val showTtsMini = ttsState.isMiniBarVisible && !showQuranMini
            if (showQuranMini || showTtsMini) {
              PersistentMiniPlayerBar(
                isQuranMode = showQuranMini,
                playerState = playerState,
                ttsState = ttsState,
                settings = settings,
                onOpenQuranReader = {
                  navController.navigate(
                    QuranReaderRoute(
                      surahNumber = playerState.surahNumber,
                      targetAyah = playerState.currentAyahInSurah.coerceAtLeast(1),
                    )
                  )
                },
                onToggleQuranPlayPause = { quranVm.audioPlayer.togglePlayPause() },
                onPrevAyah = { quranVm.audioPlayer.seekToPreviousAyah() },
                onNextAyah = { quranVm.audioPlayer.seekToNextAyah() },
                onPrevSurah = { quranVm.playPreviousSurah() },
                onNextSurah = { quranVm.playNextSurah() },
                onSeekTo = { quranVm.audioPlayer.seekTo(it) },
                onToggleRepeatSurah = { quranVm.toggleRepeatSurah() },
                onToggleAutoNextSurah = { quranVm.toggleAutoNextSurah() },
                onCycleAyahRepeat = {
                  val options = listOf(1, 2, 3, 5, 7)
                  val nextIdx = (options.indexOf(settings.ayahRepeatCount) + 1) % options.size
                  quranVm.setAyahRepeatCount(options[nextIdx])
                },
                onCycleSpeed = {
                  val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
                  val nextIdx = (speeds.indexOf(settings.playbackSpeed) + 1) % speeds.size
                  quranVm.setPlaybackSpeed(speeds[nextIdx])
                },
                onStopQuran = { quranVm.audioPlayer.stop() },
                onCloseQuran = { quranVm.audioPlayer.dismissMiniPlayer() },
                onReplayTts = { app.ttsManager.replay() },
                onStopTts = { app.ttsManager.stop() },
                onCloseTts = { app.ttsManager.dismissMiniBar() },
                onSwitchToSystemTts = { settingsVm.switchToSystemTtsEngine(replayLastIfErrored = true) },
              )
            }

            if (!useNavRail) {
              // Pinned, always-visible, icon-only Bottom Bar with Settings + Back
              PinnedIconOnlyBottomBar(
                items = topNavItems,
                isSelected = ::isRouteSelected,
                onNavigate = ::navigateTopLevel,
                onBackClick = { backDispatcher?.onBackPressed() },
              )
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useNavRail) {
            NavigationRail(modifier = Modifier.fillMaxHeight()) {
              topNavItems.forEach { item ->
                val selected = isRouteSelected(item)
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTopLevel(item.route) },
                  icon = {
                    Icon(
                      if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = item.label,
                    )
                  },
                  modifier = Modifier.testTag(item.testTag),
                )
              }
              Spacer(Modifier.weight(1f))
              NavigationRailItem(
                selected = false,
                onClick = { backDispatcher?.onBackPressed() },
                icon = {
                  Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع للخلف",
                  )
                },
                modifier = Modifier.testTag("nav_back"),
              )
            }
          }

          Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
          ) {
            NavHost(
              navController = navController,
              startDestination = HomeRoute,
              modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            ) {
              composable<HomeRoute> {
                HomeScreen(
                  viewModel = homeSearchVm,
                  ibadatViewModel = ibadatVm,
                  onOpenSearch = { navController.navigate(UnifiedSearchRoute) },
                  onOpenDua = { duaId -> navController.navigate(DuasRoute(selectedDuaId = duaId)) },
                  onOpenDuasList = { navigateTopLevel(DuasRoute()) },
                  onOpenAdhkar = { navController.navigate(DailyAdhkarRoute) },
                  onOpenIbadatDashboard = { navController.navigate(IbadatDashboardRoute) },
                  onOpenQuran = { navigateTopLevel(QuranIndexRoute) },
                  onOpenHadith = { navigateTopLevel(HadithRoute) },
                  onOpenSeerah = { navigateTopLevel(SeerahRoute()) },
                  onOpenPrayerQibla = { navController.navigate(PrayerQiblaRoute) },
                  onOpenBookmarks = { navController.navigate(BookmarksAndNotesRoute) },
                  onOpenCompanion = { tab -> navController.navigate(CompanionModulesRoute(initialTab = tab)) },
                  onOpenMisbaha = { navController.navigate(MisbahaRoute) },
                  onOpenLegalGuide = { tab -> navController.navigate(LegalGuideRoute(initialTab = tab)) },
                )
              }

              composable<DuasRoute> { entry ->
                val args = entry.toRoute<DuasRoute>()
                DuasScreen(
                  viewModel = duasVm,
                  initialDuaId = args.selectedDuaId,
                  initialQuery = args.initialQuery,
                  onOpenAyah = { surah, ayah ->
                    navController.navigate(QuranReaderRoute(surahNumber = surah, targetAyah = ayah))
                  },
                  onOpenSeerah = { slug ->
                    navController.navigate(SeerahRoute(targetSlug = slug))
                  },
                )
              }

              composable<QuranIndexRoute> {
                QuranIndexScreen(
                  viewModel = quranVm,
                  onOpenSurah = { surah, ayah ->
                    navController.navigate(QuranReaderRoute(surahNumber = surah, targetAyah = ayah))
                  },
                )
              }

              composable<QuranReaderRoute> { entry ->
                val args = entry.toRoute<QuranReaderRoute>()
                QuranReaderScreen(
                  viewModel = quranVm,
                  surahNumber = args.surahNumber,
                  targetAyah = args.targetAyah,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<HadithRoute> {
                HadithScreen(
                  viewModel = hadithVm,
                  onSearchDua = { q -> navController.navigate(DuasRoute(initialQuery = q)) },
                )
              }

              composable<SeerahRoute> { entry ->
                val args = entry.toRoute<SeerahRoute>()
                SeerahScreen(
                  viewModel = seerahVm,
                  initialSlug = args.targetSlug,
                  onOpenDua = { duaId -> navController.navigate(DuasRoute(selectedDuaId = duaId)) },
                )
              }

              composable<UnifiedSearchRoute> {
                UnifiedSearchScreen(
                  viewModel = homeSearchVm,
                  onBack = { navController.popBackStack() },
                  onOpenDua = { duaId -> navController.navigate(DuasRoute(selectedDuaId = duaId)) },
                  onOpenAyah = { surah, ayah ->
                    navController.navigate(QuranReaderRoute(surahNumber = surah, targetAyah = ayah))
                  },
                  onOpenHadith = { navigateTopLevel(HadithRoute) },
                  onOpenSeerah = { slug -> navController.navigate(SeerahRoute(targetSlug = slug)) },
                )
              }

              composable<PrayerQiblaRoute> {
                PrayerQiblaScreen(
                  settingsViewModel = settingsVm,
                  ibadatViewModel = ibadatVm,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<BookmarksAndNotesRoute> {
                BookmarksAndNotesScreen(
                  viewModel = homeSearchVm,
                  onBack = { navController.popBackStack() },
                  onOpenDua = { duaId -> navController.navigate(DuasRoute(selectedDuaId = duaId)) },
                  onOpenAyah = { surah, ayah ->
                    navController.navigate(QuranReaderRoute(surahNumber = surah, targetAyah = ayah))
                  },
                  onOpenSeerah = { slug -> navController.navigate(SeerahRoute(targetSlug = slug)) },
                )
              }

              composable<CompanionModulesRoute> { entry ->
                val args = entry.toRoute<CompanionModulesRoute>()
                CompanionModulesScreen(
                  initialTab = args.initialTab,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<MisbahaRoute> {
                MisbahaScreen(
                  settingsViewModel = settingsVm,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<LegalGuideRoute> { entry ->
                val args = entry.toRoute<LegalGuideRoute>()
                LegalAndGuideScreen(
                  initialTab = args.initialTab,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<DailyAdhkarRoute> {
                DailyAdhkarScreen(
                  ibadatViewModel = ibadatVm,
                  onPreviewPopup = { dhikr -> activePopupDhikr = dhikr },
                  onBack = { navController.popBackStack() },
                )
              }

              composable<IbadatDashboardRoute> {
                IbadatDashboardScreen(
                  ibadatViewModel = ibadatVm,
                  onOpenAdhkar = { navController.navigate(DailyAdhkarRoute) },
                  onOpenPrayerTimes = { navController.navigate(PrayerQiblaRoute) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable<SettingsRoute> {
                SettingsMenuScreen(
                  viewModel = settingsVm,
                  onOpenAppearance = { navController.navigate(SettingsAppearanceRoute) },
                  onOpenAudio = { navController.navigate(SettingsAudioRoute) },
                  onOpenNotifications = { navController.navigate(SettingsNotificationsRoute) },
                  onOpenReading = { navController.navigate(SettingsReadingRoute) },
                  onOpenBackup = { navController.navigate(SettingsBackupRoute) },
                  onOpenAbout = { navController.navigate(SettingsAboutRoute) },
                  onBack = { navigateTopLevel(HomeRoute) },
                )
              }

              composable<SettingsAppearanceRoute> {
                SettingsAppearanceSubScreen(
                  viewModel = settingsVm,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<SettingsAudioRoute> {
                SettingsAudioSubScreen(
                  viewModel = settingsVm,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<SettingsNotificationsRoute> {
                SettingsNotificationsSubScreen(
                  viewModel = settingsVm,
                  onPreviewAdhkarPopup = { dhikr -> activePopupDhikr = dhikr },
                  onBack = { navController.popBackStack() },
                )
              }

              composable<SettingsReadingRoute> {
                SettingsReadingSubScreen(
                  viewModel = settingsVm,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<SettingsBackupRoute> {
                SettingsBackupSubScreen(
                  viewModel = settingsVm,
                  onBack = { navController.popBackStack() },
                )
              }

              composable<SettingsAboutRoute> {
                SettingsAboutSubScreen(
                  viewModel = settingsVm,
                  onOpenLegalGuide = { tab -> navController.navigate(LegalGuideRoute(initialTab = tab)) },
                  onBack = { navController.popBackStack() },
                )
              }
            }
          }
        }
      }
    }

    // Gold Calligraphy Splash Overlay with Luminous Sky Blue Background
    AnimatedVisibility(
      visible = showSplash,
      exit = fadeOut(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFF075985), Color(0xFF0284C7), Color(0xFF0369A1))
            )
          )
          .clickable { showSplash = false },
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
          IslamicIconBadge(kind = IslamicIconKind.STAR, tint = Color(0xFFE7C25A))
          Spacer(Modifier.height(14.dp))
          Text(
            text = "محمد ﷺ",
            style = TextStyle(
              fontFamily = AmiriFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 48.sp,
              brush = Brush.linearGradient(
                listOf(Color(0xFFFCE7A2), Color(0xFFD6A839), Color(0xFFFFF1C1))
              ),
            ),
          )
          Spacer(Modifier.height(8.dp))
          Text(
            text = "أدعية المواقف • القرآن الكريم • الحديث • السيرة",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
          )
        }
      }
    }

    activePopupDhikr?.let { dhikr ->
      AdhkarPopupDialog(
        dhikr = dhikr,
        onMarkRead = {
          ibadatVm.markDhikrRead(dhikr)
          activePopupDhikr = null
          Toast.makeText(context, "تقبل الله، تم تسجيل إنجاز الذكر", Toast.LENGTH_SHORT).show()
        },
        onIgnore = { activePopupDhikr = null },
        onClose = { activePopupDhikr = null },
        onListen = {
          app.ttsManager.speakOrToggle(
            id = "popup_${dhikr.id}",
            text = dhikr.textAr,
            title = dhikr.titleAr,
          )
        },
      )
    }

    if (showPermissionsDialog && missingPermissions.isNotEmpty()) {
      AlertDialog(
        onDismissRequest = {
          showPermissionsDialog = false
          settingsVm.markPermissionsPromptShown()
        },
        title = { Text("تفعيل الأذونات الأساسية للتطبيق") },
        text = {
          Text(
            text = "للحصول على أفضل تجربة:\n• الإشعارات: لعرض مشغل التلاوة بالخلفية والتذكيرات الإيمانية.\n• الموقع الجغرافي: لحساب مواقيت الصلاة واتجاه القبلة بدقة.\n(تنزيل السور داخل مجلد Prophet-Mohammed يعمل دون الحاجة لأذونات تخزين إضافية).",
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        confirmButton = {
          Button(
            onClick = { startupPermLauncher.launch(missingPermissions.toTypedArray()) },
            modifier = Modifier.testTag("startup_allow_permissions_btn"),
          ) {
            Text("السماح بالأذونات")
          }
        },
        dismissButton = {
          TextButton(
            onClick = {
              showPermissionsDialog = false
              settingsVm.markPermissionsPromptShown()
            },
          ) {
            Text("لاحقاً")
          }
        },
      )
    }
  }
}

@Composable
private fun PinnedIconOnlyBottomBar(
  items: List<TopNavItem<*>>,
  isSelected: (TopNavItem<*>) -> Boolean,
  onNavigate: (Any) -> Unit,
  onBackClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 5.dp,
    shadowElevation = 6.dp,
    modifier = Modifier.fillMaxWidth().testTag("pinned_bottom_nav_bar"),
  ) {
    Column {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { item ->
          val selected = isSelected(item)
          Box(
            modifier = Modifier
              .size(width = 46.dp, height = 38.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else Color.Transparent
              )
              .clickable { onNavigate(item.route) }
              .testTag(item.testTag),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
              contentDescription = item.label,
              tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(21.dp),
            )
          }
        }

        // Dedicated Back Action Icon in Bottom Bar
        Box(
          modifier = Modifier
            .size(width = 42.dp, height = 38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .clickable(onClick = onBackClick)
            .testTag("nav_back"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "رجوع للخلف",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(19.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CompactMiniOptionPill(
  selected: Boolean,
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
) {
  Surface(
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun PersistentMiniPlayerBar(
  isQuranMode: Boolean,
  playerState: QuranPlayerState,
  ttsState: TtsUiState,
  settings: UserSettings,
  onOpenQuranReader: () -> Unit,
  onToggleQuranPlayPause: () -> Unit,
  onPrevAyah: () -> Unit,
  onNextAyah: () -> Unit,
  onPrevSurah: () -> Unit,
  onNextSurah: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleRepeatSurah: () -> Unit,
  onToggleAutoNextSurah: () -> Unit,
  onCycleAyahRepeat: () -> Unit,
  onCycleSpeed: () -> Unit,
  onStopQuran: () -> Unit,
  onCloseQuran: () -> Unit,
  onReplayTts: () -> Unit,
  onStopTts: () -> Unit,
  onCloseTts: () -> Unit,
  onSwitchToSystemTts: () -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }

  Surface(
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
    tonalElevation = 6.dp,
    shadowElevation = 4.dp,
    modifier = Modifier.fillMaxWidth().testTag("persistent_mini_player"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp)) {
      if (isQuranMode) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onOpenQuranReader)
              .padding(vertical = 2.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Default.RecordVoiceOver,
              contentDescription = "فتح السورة",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Column {
              val title = if (playerState.currentAyahInSurah > 0) {
                "سورة ${playerState.surahNameAr} • آية ${playerState.currentAyahInSurah}"
              } else {
                "سورة ${playerState.surahNameAr}"
              }
              Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${playerState.reciterNameAr}${if (playerState.isOfflinePlayback) " • دون إنترنت" else ""}${if (playerState.isBuffering) " • تحميل..." else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(34.dp)) {
              Icon(
                imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                contentDescription = "توسيع خيارات المشغل",
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(onClick = onToggleQuranPlayPause, modifier = Modifier.size(36.dp).testTag("mini_player_play_pause")) {
              Icon(
                imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "تشغيل أو إيقاف مؤقت",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
            }
            IconButton(onClick = onCloseQuran, modifier = Modifier.size(34.dp).testTag("mini_player_close")) {
              Icon(Icons.Default.Close, contentDescription = "إغلاق المشغل", modifier = Modifier.size(18.dp))
            }
          }
        }

        if (expanded) {
          if (playerState.durationMs > 0L) {
            val fraction = (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
            Slider(
              value = fraction,
              onValueChange = { f -> onSeekTo((f * playerState.durationMs).toLong()) },
              modifier = Modifier.fillMaxWidth().height(22.dp),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(onClick = onPrevSurah, modifier = Modifier.size(32.dp)) {
              Icon(Icons.Default.FastForward, contentDescription = "السورة السابقة", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onPrevAyah, modifier = Modifier.size(32.dp)) {
              Icon(Icons.Default.SkipNext, contentDescription = "الآية السابقة", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onNextAyah, modifier = Modifier.size(32.dp)) {
              Icon(Icons.Default.SkipPrevious, contentDescription = "الآية التالية", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onNextSurah, modifier = Modifier.size(32.dp)) {
              Icon(Icons.Default.FastRewind, contentDescription = "السورة التالية", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onStopQuran, modifier = Modifier.size(32.dp).testTag("mini_player_stop")) {
              Icon(Icons.Default.Stop, contentDescription = "إيقاف", modifier = Modifier.size(18.dp))
            }
          }
          LazyRow(
            modifier = Modifier.padding(top = 2.dp, bottom = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            item {
              CompactMiniOptionPill(
                selected = settings.repeatSurahEnabled,
                label = "تكرار السورة",
                icon = Icons.Default.Repeat,
                onClick = onToggleRepeatSurah,
              )
            }
            item {
              CompactMiniOptionPill(
                selected = settings.autoPlayNextSurah,
                label = "التالي تلقائياً",
                icon = Icons.Default.PlaylistPlay,
                onClick = onToggleAutoNextSurah,
              )
            }
            item {
              CompactMiniOptionPill(
                selected = settings.ayahRepeatCount > 1,
                label = "الآية: ${settings.ayahRepeatCount}×",
                icon = Icons.Default.RepeatOne,
                onClick = onCycleAyahRepeat,
              )
            }
            item {
              CompactMiniOptionPill(
                selected = settings.playbackSpeed != 1.0f,
                label = "${settings.playbackSpeed}x",
                icon = Icons.Default.Speed,
                onClick = onCycleSpeed,
              )
            }
          }
        }
      } else {
        // TTS Background Player Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (ttsState.isLoadingAudio) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(6.dp))
            Column {
              Text(
                text = ttsState.activeTitle.ifBlank { "القراءة الصوتية" },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = when {
                  ttsState.isLoadingAudio -> "جاري تحضير الصوت: ${ttsState.activeVoiceLabel}..."
                  ttsState.isSpeaking -> "بصوت ${ttsState.activeVoiceLabel} • يعمل في الخلفية"
                  else -> "متوقف مؤقتاً"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onReplayTts, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Default.Refresh, contentDescription = "إعادة التشغيل", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onStopTts, modifier = Modifier.size(34.dp).testTag("mini_tts_stop")) {
              Icon(Icons.Default.Stop, contentDescription = "إيقاف القراءة", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onCloseTts, modifier = Modifier.size(34.dp).testTag("mini_tts_close")) {
              Icon(Icons.Default.Close, contentDescription = "إغلاق المشغل", modifier = Modifier.size(18.dp))
            }
          }
        }
        val ttsAlert = ttsState.errorMessage ?: if (ttsState.piperFailed && !ttsState.isSpeaking) {
          "تعذر تشغيل صوت Piper."
        } else {
          null
        }
        if (ttsAlert != null) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = ttsAlert,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            TextButton(
              onClick = onSwitchToSystemTts,
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
              modifier = Modifier.testTag("mini_tts_switch_system"),
            ) {
              Text("التبديل إلى محرك النظام", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }
}
